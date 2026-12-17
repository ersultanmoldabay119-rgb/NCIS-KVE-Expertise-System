package kz.nciskve.documents;

import kz.nciskve.security.AuditLogService;

import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;

/**
 * Раздел 6. Неизменяемая версия документа.
 * Хранит оригинальный бинарный файл (защищённый копированием массива), метаданные,
 * автора, дату, версию, размер, формат, классификацию и контрольную сумму SHA-256.
 */
public final class DocumentVersion {

    private final String documentId;
    private final String projectId;
    private final String organizationId;
    private final String sectionCode;
    private final int versionNumber;
    private final String fileName;
    private final String format;
    private final long sizeBytes;
    private final String sha256Checksum;
    private final String authorUserId;
    private final Instant uploadedAt;
    private final DataClassification classification;
    private final String retentionPolicy;
    private final byte[] originalContent;

    public DocumentVersion(
            String documentId,
            String projectId,
            String organizationId,
            String sectionCode,
            int versionNumber,
            String fileName,
            String format,
            byte[] content,
            String authorUserId,
            DataClassification classification,
            String retentionPolicy) {
        this.documentId = Objects.requireNonNull(documentId, "documentId");
        this.projectId = Objects.requireNonNull(projectId, "projectId");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.sectionCode = Objects.requireNonNull(sectionCode, "sectionCode");
        this.versionNumber = versionNumber;
        this.fileName = Objects.requireNonNull(fileName, "fileName");
        this.format = Objects.requireNonNull(format, "format").toLowerCase();
        this.originalContent = Arrays.copyOf(Objects.requireNonNull(content, "content"), content.length);
        this.sizeBytes = this.originalContent.length;
        this.sha256Checksum = AuditLogService.sha256(this.originalContent);
        this.authorUserId = Objects.requireNonNull(authorUserId, "authorUserId");
        this.uploadedAt = Instant.now();
        this.classification = Objects.requireNonNull(classification, "classification");
        this.retentionPolicy = retentionPolicy != null
                ? retentionPolicy
                : "Определяется после правовой экспертизы и согласования с нормативными требованиями РК";
    }

    /**
     * Возвращает защитную копию содержимого, чтобы просмотр никогда не изменял исходный файл.
     */
    public byte[] readOriginalContentCopy() {
        return Arrays.copyOf(originalContent, originalContent.length);
    }

    public boolean verifyIntegrity() {
        return sha256Checksum.equals(AuditLogService.sha256(originalContent));
    }

    public String getDocumentId() {
        return documentId;
    }

    public String getProjectId() {
        return projectId;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getSectionCode() {
        return sectionCode;
    }

    public int getVersionNumber() {
        return versionNumber;
    }

    public String getFileName() {
        return fileName;
    }

    public String getFormat() {
        return format;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getSha256Checksum() {
        return sha256Checksum;
    }

    public String getAuthorUserId() {
        return authorUserId;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }

    public DataClassification getClassification() {
        return classification;
    }

    public String getRetentionPolicy() {
        return retentionPolicy;
    }
}
