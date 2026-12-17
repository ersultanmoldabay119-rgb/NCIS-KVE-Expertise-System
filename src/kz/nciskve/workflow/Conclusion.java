package kz.nciskve.workflow;

import kz.nciskve.security.AccessControlService;
import kz.nciskve.security.AuditLogService;
import kz.nciskve.security.Permission;
import kz.nciskve.security.User;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Раздел 5.4. Формирование и подписание экспертного заключения.
 * Подписание средствами ЭЦП, сохранение доказательств целостности и запрет незаметного изменения
 * (исправления выполняются только через выпуск новой версии).
 */
public final class Conclusion {

    public record DigitalSignatureMetadata(
            String signerUserId,
            String signerIin,
            String certificateSerial,
            Instant signedAt,
            String documentSha256,
            String cmsSignatureProof) {}

    private final String conclusionId;
    private final int version;
    private final String previousVersionId;
    private final String organizationId;
    private final String caseId;
    private final String summaryText;
    private final boolean positiveResult;
    private DigitalSignatureMetadata signature;

    public Conclusion(
            ExpertCase expertCase,
            String summaryText,
            boolean positiveResult,
            int version,
            String previousVersionId) {
        if (!expertCase.areAllSectionsClosed()) {
            throw new IllegalStateException("Невозможно сформировать сводное заключение: не все экспертные разделы закрыты.");
        }
        if (summaryText == null || summaryText.isBlank()) {
            throw new IllegalArgumentException("Отсутствуют обязательные реквизиты/содержание заключения.");
        }
        this.conclusionId = "CNC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.version = version;
        this.previousVersionId = previousVersionId;
        this.organizationId = expertCase.getOrganizationId();
        this.caseId = expertCase.getCaseId();
        this.summaryText = summaryText;
        this.positiveResult = positiveResult;
    }

    public void signWithEds(
            User signatory,
            String edsCertificateSerial,
            AccessControlService accessControl,
            AuditLogService auditLog) {
        accessControl.authorize(signatory, Permission.SIGN_CONCLUSION, organizationId, conclusionId);
        if (this.signature != null) {
            throw new IllegalStateException("Подписанное заключение нельзя изменять или переподписывать; создайте новую версию.");
        }
        Objects.requireNonNull(edsCertificateSerial, "edsCertificateSerial");

        String docHash = computeContentHash();
        Instant now = Instant.now();
        String sigProof = AuditLogService.sha256(
                docHash + "|" + signatory.getIin() + "|" + edsCertificateSerial + "|" + now
        );
        this.signature = new DigitalSignatureMetadata(
                signatory.getId(), signatory.getIin(), edsCertificateSerial, now, docHash, sigProof
        );
        auditLog.record(signatory, "CONCLUSION_SIGNED_EDS", conclusionId,
                "v" + version + ", cert=" + edsCertificateSerial + ", sha256=" + docHash);
    }

    /**
     * Создаёт новую версию заключения вместо несанкционированного изменения подписанного документа.
     */
    public Conclusion createCorrectedVersion(ExpertCase expertCase, String updatedSummary, boolean positiveResult) {
        return new Conclusion(expertCase, updatedSummary, positiveResult, this.version + 1, this.conclusionId);
    }

    public boolean verifySignatureIntegrity() {
        if (signature == null) {
            return false;
        }
        String currentHash = computeContentHash();
        if (!currentHash.equals(signature.documentSha256())) {
            return false;
        }
        String expectedProof = AuditLogService.sha256(
                currentHash + "|" + signature.signerIin() + "|" + signature.certificateSerial() + "|" + signature.signedAt()
        );
        return expectedProof.equals(signature.cmsSignatureProof());
    }

    private String computeContentHash() {
        return AuditLogService.sha256(
                conclusionId + "|" + version + "|" + organizationId + "|" + caseId + "|" + positiveResult + "|" + summaryText
        );
    }

    public String getConclusionId() {
        return conclusionId;
    }

    public int getVersion() {
        return version;
    }

    public String getPreviousVersionId() {
        return previousVersionId;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getCaseId() {
        return caseId;
    }

    public String getSummaryText() {
        return summaryText;
    }

    public boolean isPositiveResult() {
        return positiveResult;
    }

    public boolean isSigned() {
        return signature != null;
    }

    public DigitalSignatureMetadata getSignature() {
        return signature;
    }
}
