package kz.nciskve.workflow;

import kz.nciskve.security.AccessControlService;
import kz.nciskve.security.AuditLogService;
import kz.nciskve.security.Permission;
import kz.nciskve.security.User;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Раздел 5.3. Экспертное рассмотрение и замечания.
 * Привязка к проекту, разделу, файлу, версии и листу/узлу; неизменяемая история переписки;
 * повторная проверка строго по актуальной версии документа с сохранением связи с предыдущими версиями.
 */
public final class Remark {

    public record CorrespondenceEntry(
            int revisionNumber,
            Instant timestamp,
            String authorUserId,
            RemarkStatus statusAfter,
            int referencedDocumentVersion,
            String message) {}

    private final String remarkId;
    private final String organizationId;
    private final String projectId;
    private final String sectionCode;
    private final String fileName;
    private final String sheetOrNodeRef;
    private final String normativeBasis;
    private final String category;
    private final LocalDate responseDueDate;
    private int currentDocumentVersion;
    private RemarkStatus status;
    private final List<CorrespondenceEntry> immutableHistory = new ArrayList<>();

    public Remark(
            User expert,
            String organizationId,
            String projectId,
            String sectionCode,
            String fileName,
            int initialDocumentVersion,
            String sheetOrNodeRef,
            String essence,
            String normativeBasis,
            String category,
            LocalDate responseDueDate,
            AccessControlService accessControl,
            AuditLogService auditLog) {

        accessControl.authorize(expert, Permission.CREATE_REMARK, organizationId, "REMARK:" + projectId);

        this.remarkId = "RMK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.organizationId = organizationId;
        this.projectId = projectId;
        this.sectionCode = sectionCode;
        this.fileName = fileName;
        this.currentDocumentVersion = initialDocumentVersion;
        this.sheetOrNodeRef = sheetOrNodeRef;
        this.normativeBasis = normativeBasis;
        this.category = category;
        this.responseDueDate = responseDueDate;
        this.status = RemarkStatus.PREPARED;

        appendHistory(expert.getId(), RemarkStatus.PREPARED, initialDocumentVersion,
                "Суть замечания: " + essence + " (основание: " + normativeBasis + ")");
        auditLog.record(expert, "REMARK_CREATED", remarkId, "Раздел=" + sectionCode + ", v" + initialDocumentVersion);
    }

    public void sendToDesigner(User actor, AccessControlService accessControl, AuditLogService auditLog) {
        accessControl.authorize(actor, Permission.CREATE_REMARK, organizationId, remarkId);
        this.status = RemarkStatus.SENT;
        appendHistory(actor.getId(), RemarkStatus.SENT, currentDocumentVersion, "Замечание направлено проектировщику.");
        auditLog.record(actor, "REMARK_SENT", remarkId, "Направлено заказчику/проектировщику");
    }

    public void submitDesignerResponse(
            User designer,
            int newDocumentVersion,
            String responseText,
            AccessControlService accessControl,
            AuditLogService auditLog) {
        accessControl.authorize(designer, Permission.RESPOND_TO_REMARK, organizationId, remarkId);
        if (newDocumentVersion < currentDocumentVersion) {
            throw new IllegalArgumentException("Повторная проверка возможна только по актуальной версии документа (>= v"
                    + currentDocumentVersion + ").");
        }
        this.currentDocumentVersion = newDocumentVersion;
        this.status = RemarkStatus.RESPONSE_RECEIVED;
        appendHistory(designer.getId(), RemarkStatus.RESPONSE_RECEIVED, newDocumentVersion, responseText);
        auditLog.record(designer, "REMARK_RESPONSE_SUBMITTED", remarkId, "Новая версия документа: v" + newDocumentVersion);
    }

    public void reviewResponse(
            User expert,
            int latestAvailableVersion,
            boolean accepted,
            String comment,
            AccessControlService accessControl,
            AuditLogService auditLog) {
        accessControl.authorize(expert, Permission.REVIEW_REMARK_RESPONSE, organizationId, remarkId);
        if (latestAvailableVersion > currentDocumentVersion) {
            throw new IllegalStateException("Нельзя рассматривать устаревшую версию v" + currentDocumentVersion
                    + " при наличии актуальной v" + latestAvailableVersion + ".");
        }
        if (accepted) {
            this.status = RemarkStatus.ACCEPTED;
            appendHistory(expert.getId(), RemarkStatus.ACCEPTED, currentDocumentVersion, comment);
            this.status = RemarkStatus.CLOSED;
            appendHistory(expert.getId(), RemarkStatus.CLOSED, currentDocumentVersion, "Замечание снято и закрыто.");
            auditLog.record(expert, "REMARK_CLOSED", remarkId, "Принято и закрыто по версии v" + currentDocumentVersion);
        } else {
            this.status = RemarkStatus.REJECTED;
            appendHistory(expert.getId(), RemarkStatus.REJECTED, currentDocumentVersion, comment);
            auditLog.record(expert, "REMARK_REJECTED", remarkId, "Ответ не принят, требуется доработка");
        }
    }

    private void appendHistory(String actorId, RemarkStatus statusAfter, int docVersion, String text) {
        immutableHistory.add(new CorrespondenceEntry(
                immutableHistory.size() + 1, Instant.now(), actorId, statusAfter, docVersion, text
        ));
    }

    public String getRemarkId() {
        return remarkId;
    }

    public String getProjectId() {
        return projectId;
    }

    public String getSectionCode() {
        return sectionCode;
    }

    public String getFileName() {
        return fileName;
    }

    public String getSheetOrNodeRef() {
        return sheetOrNodeRef;
    }

    public String getNormativeBasis() {
        return normativeBasis;
    }

    public String getCategory() {
        return category;
    }

    public LocalDate getResponseDueDate() {
        return responseDueDate;
    }

    public int getCurrentDocumentVersion() {
        return currentDocumentVersion;
    }

    public RemarkStatus getStatus() {
        return status;
    }

    public List<CorrespondenceEntry> getImmutableHistory() {
        return Collections.unmodifiableList(immutableHistory);
    }
}
