package kz.nciskve.documents;

import kz.nciskve.security.AccessControlService;
import kz.nciskve.security.AuditLogService;
import kz.nciskve.security.Permission;
import kz.nciskve.security.User;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Разделы 5.1 и 6. Репозиторий документов с проверкой форматов, размера, антивирусной безопасности,
 * версионированием, защитой оригиналов и изоляцией по организациям.
 */
public final class DocumentRepository {

    private static final Set<String> ALLOWED_FORMATS = Set.of("pdf", "docx", "xlsx", "dwg", "ifc", "xml", "sig", "txt");
    private static final String EICAR_SIGNATURE = "EICAR-STANDARD-ANTIVIRUS-TEST-FILE";

    private final long maxFileSizeBytes;
    private final AccessControlService accessControl;
    private final AuditLogService auditLog;
    private final Map<String, List<DocumentVersion>> versionsByDocKey = new ConcurrentHashMap<>();

    public DocumentRepository(long maxFileSizeBytes, AccessControlService accessControl, AuditLogService auditLog) {
        this.maxFileSizeBytes = maxFileSizeBytes;
        this.accessControl = accessControl;
        this.auditLog = auditLog;
    }

    public DocumentVersion upload(
            User actor,
            String projectId,
            String organizationId,
            String sectionCode,
            String fileName,
            String format,
            byte[] content,
            DataClassification classification) {

        accessControl.authorize(actor, Permission.SUBMIT_MATERIALS, organizationId, "DOCUMENT:" + projectId + ":" + sectionCode);

        String normalizedFormat = format.toLowerCase();
        if (!ALLOWED_FORMATS.contains(normalizedFormat)) {
            auditLog.record(actor, "DOCUMENT_REJECTED_FORMAT", projectId, "Запрещённый формат: " + format);
            throw new IllegalArgumentException("Недопустимый формат файла: " + format);
        }
        if (content == null || content.length == 0 || content.length > maxFileSizeBytes) {
            auditLog.record(actor, "DOCUMENT_REJECTED_SIZE", projectId, "Нарушение лимита размера файла");
            throw new IllegalArgumentException("Размер файла выходит за пределы допустимого лимита (" + maxFileSizeBytes + " байт).");
        }
        if (containsMalwareSignature(content)) {
            auditLog.record(actor, "DOCUMENT_REJECTED_MALWARE", projectId, "Обнаружена вредоносная сигнатура в файле " + fileName);
            throw new SecurityException("Файл не прошёл антивирусную проверку: " + fileName);
        }

        String docKey = organizationId + "::" + projectId + "::" + sectionCode + "::" + fileName;
        List<DocumentVersion> history = versionsByDocKey.computeIfAbsent(docKey, k -> new ArrayList<>());
        int nextVersion = history.size() + 1;
        String docId = "DOC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        DocumentVersion version = new DocumentVersion(
                docId,
                projectId,
                organizationId,
                sectionCode,
                nextVersion,
                fileName,
                normalizedFormat,
                content,
                actor.getId(),
                classification,
                null
        );
        history.add(version);

        auditLog.record(actor, "DOCUMENT_UPLOADED", docId,
                "Проект=" + projectId + ", раздел=" + sectionCode + ", v" + nextVersion + ", sha256=" + version.getSha256Checksum());
        return version;
    }

    public DocumentVersion viewLatest(User actor, String organizationId, String projectId, String sectionCode, String fileName) {
        accessControl.authorize(actor, Permission.VIEW_ASSIGNED_MATERIALS, organizationId, "DOCUMENT:" + projectId);
        String docKey = organizationId + "::" + projectId + "::" + sectionCode + "::" + fileName;
        List<DocumentVersion> history = versionsByDocKey.get(docKey);
        if (history == null || history.isEmpty()) {
            throw new IllegalArgumentException("Документ не найден: " + fileName);
        }
        DocumentVersion latest = history.get(history.size() - 1);
        auditLog.record(actor, "DOCUMENT_VIEWED", latest.getDocumentId(), "Просмотр версии v" + latest.getVersionNumber());
        return latest;
    }

    public List<DocumentVersion> listVersionsForProject(User actor, String organizationId, String projectId) {
        accessControl.authorize(actor, Permission.VIEW_ASSIGNED_MATERIALS, organizationId, "PROJECT_DOCS:" + projectId);
        return versionsByDocKey.values().stream()
                .flatMap(List::stream)
                .filter(v -> v.getOrganizationId().equals(organizationId) && v.getProjectId().equals(projectId))
                .sorted(Comparator.comparing(DocumentVersion::getSectionCode).thenComparingInt(DocumentVersion::getVersionNumber))
                .toList();
    }

    public List<DocumentVersion> snapshotAllForBackup() {
        return versionsByDocKey.values().stream().flatMap(List::stream).toList();
    }

    private boolean containsMalwareSignature(byte[] content) {
        String text = new String(content, StandardCharsets.UTF_8);
        return text.contains(EICAR_SIGNATURE);
    }
}
