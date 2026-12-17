package kz.nciskve.workflow;

import kz.nciskve.security.AccessControlService;
import kz.nciskve.security.AuditLogService;
import kz.nciskve.security.Permission;
import kz.nciskve.security.User;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Раздел 5.5. Интеграция с государственным Порталом.
 * Очередь исходящих сообщений, корреляционный ID, контроль доставки, повторная отправка,
 * квитанции Портала и журнал ошибок (исключительно по официальному API, без обходного парсинга).
 */
public final class PortalIntegrationService {

    public enum DeliveryStatus {
        QUEUED, DELIVERED, FAILED_RETRYABLE
    }

    public interface OfficialPortalGateway {
        PortalReceipt sendOfficialApiRequest(String correlationId, String portalProjectId, String payloadJson);
    }

    public record PortalReceipt(String receiptId, boolean accepted, String message, Instant receivedAt) {}

    public static final class OutboxMessage {
        private final String correlationId;
        private final String organizationId;
        private final String portalProjectId;
        private final String payloadJson;
        private final Instant createdAt;
        private DeliveryStatus status;
        private int attempts;
        private PortalReceipt lastReceipt;
        private String lastError;

        public OutboxMessage(String organizationId, String portalProjectId, String payloadJson) {
            this.correlationId = "CORR-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
            this.organizationId = organizationId;
            this.portalProjectId = portalProjectId;
            this.payloadJson = payloadJson;
            this.createdAt = Instant.now();
            this.status = DeliveryStatus.QUEUED;
        }

        public String getCorrelationId() {
            return correlationId;
        }

        public String getOrganizationId() {
            return organizationId;
        }

        public String getPortalProjectId() {
            return portalProjectId;
        }

        public DeliveryStatus getStatus() {
            return status;
        }

        public int getAttempts() {
            return attempts;
        }

        public PortalReceipt getLastReceipt() {
            return lastReceipt;
        }

        public String getLastError() {
            return lastError;
        }

        public Instant getCreatedAt() {
            return createdAt;
        }
    }

    private final OfficialPortalGateway gateway;
    private final AccessControlService accessControl;
    private final AuditLogService auditLog;
    private final List<OutboxMessage> outbox = new ArrayList<>();
    private final List<String> errorLog = new ArrayList<>();

    public PortalIntegrationService(
            OfficialPortalGateway gateway,
            AccessControlService accessControl,
            AuditLogService auditLog) {
        this.gateway = gateway;
        this.accessControl = accessControl;
        this.auditLog = auditLog;
    }

    public OutboxMessage enqueueConclusionTransfer(User actor, Conclusion conclusion, String portalProjectId) {
        accessControl.authorize(actor, Permission.SYNC_PORTAL, conclusion.getOrganizationId(), conclusion.getConclusionId());
        if (!conclusion.isSigned() || !conclusion.verifySignatureIntegrity()) {
            throw new IllegalStateException("Передача в Портал разрешена только для заключения с валидной ЭЦП.");
        }
        String payload = "{\"conclusionId\":\"" + conclusion.getConclusionId()
                + "\",\"caseId\":\"" + conclusion.getCaseId()
                + "\",\"positive\":" + conclusion.isPositiveResult()
                + ",\"sha256\":\"" + conclusion.getSignature().documentSha256() + "\"}";

        OutboxMessage msg = new OutboxMessage(conclusion.getOrganizationId(), portalProjectId, payload);
        outbox.add(msg);
        auditLog.record(actor, "PORTAL_MESSAGE_QUEUED", msg.getCorrelationId(), "Портал ID=" + portalProjectId);
        return msg;
    }

    public void processOutbox(User actor) {
        for (OutboxMessage msg : outbox) {
            if (msg.status == DeliveryStatus.DELIVERED) {
                continue;
            }
            msg.attempts++;
            try {
                PortalReceipt receipt = gateway.sendOfficialApiRequest(msg.correlationId, msg.portalProjectId, msg.payloadJson);
                msg.lastReceipt = receipt;
                if (receipt.accepted()) {
                    msg.status = DeliveryStatus.DELIVERED;
                    msg.lastError = null;
                    auditLog.record(actor, "PORTAL_DELIVERED", msg.correlationId, "Квитанция=" + receipt.receiptId());
                } else {
                    msg.status = DeliveryStatus.FAILED_RETRYABLE;
                    msg.lastError = receipt.message();
                    errorLog.add("[" + Instant.now() + "] " + msg.correlationId + " отклонён: " + receipt.message());
                    auditLog.record(actor, "PORTAL_REJECTED", msg.correlationId, receipt.message());
                }
            } catch (RuntimeException ex) {
                msg.status = DeliveryStatus.FAILED_RETRYABLE;
                msg.lastError = ex.getMessage();
                errorLog.add("[" + Instant.now() + "] " + msg.correlationId + " ошибка транспорта: " + ex.getMessage());
                auditLog.record(actor, "PORTAL_ERROR", msg.correlationId, ex.getMessage());
            }
        }
    }

    public List<OutboxMessage> getOutbox() {
        return Collections.unmodifiableList(outbox);
    }

    public List<String> getErrorLog() {
        return Collections.unmodifiableList(errorLog);
    }
}
