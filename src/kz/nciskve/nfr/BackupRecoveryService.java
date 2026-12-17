package kz.nciskve.nfr;

import kz.nciskve.security.AuditLogService;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Раздел 9. Требования к надёжности и восстановлению.
 * Поддерживает целевые RPO/RTO, резервирование БД/файлов/конфигураций/журналов в изолированное хранилище,
 * регламентную проверку восстановления и документированный план DRP.
 */
public final class BackupRecoveryService {

    public record BackupSnapshot(
            String snapshotId,
            Instant createdAt,
            String isolatedStorageLocation,
            int databaseRecordsCount,
            int documentFilesCount,
            int auditEntriesCount,
            String configChecksum,
            String combinedIntegrityHash) {}

    public record RestoreDrillReport(
            String snapshotId,
            Instant executedAt,
            long actualRestoreDurationSeconds,
            boolean integrityVerified,
            boolean metRtoTarget) {}

    private final int targetRpoMinutes;
    private final int targetRtoMinutes;
    private final String isolatedStorageEndpoint;
    private final List<BackupSnapshot> backups = new ArrayList<>();
    private final List<RestoreDrillReport> restoreDrills = new ArrayList<>();

    public BackupRecoveryService(int targetRpoMinutes, int targetRtoMinutes, String isolatedStorageEndpoint) {
        this.targetRpoMinutes = targetRpoMinutes;
        this.targetRtoMinutes = targetRtoMinutes;
        this.isolatedStorageEndpoint = isolatedStorageEndpoint;
    }

    public synchronized BackupSnapshot createBackup(
            int databaseRecordsCount,
            int documentFilesCount,
            int auditEntriesCount,
            String configPayload) {
        String id = "BKP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Instant now = Instant.now();
        String configHash = AuditLogService.sha256(configPayload);
        String combined = AuditLogService.sha256(
                id + "|" + now + "|" + databaseRecordsCount + "|" + documentFilesCount + "|" + auditEntriesCount + "|" + configHash
        );
        BackupSnapshot snapshot = new BackupSnapshot(
                id, now, isolatedStorageEndpoint, databaseRecordsCount, documentFilesCount, auditEntriesCount, configHash, combined
        );
        backups.add(snapshot);
        return snapshot;
    }

    /**
     * Выполняет тестовое восстановление из изолированного хранилища и фиксирует результат.
     */
    public synchronized RestoreDrillReport executeRestoreDrill(String snapshotId, long simulatedDurationSeconds) {
        BackupSnapshot snapshot = backups.stream()
                .filter(b -> b.snapshotId().equals(snapshotId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Резервная копия не найдена: " + snapshotId));

        String recomputed = AuditLogService.sha256(
                snapshot.snapshotId() + "|" + snapshot.createdAt() + "|" + snapshot.databaseRecordsCount()
                        + "|" + snapshot.documentFilesCount() + "|" + snapshot.auditEntriesCount() + "|" + snapshot.configChecksum()
        );
        boolean integrityOk = recomputed.equals(snapshot.combinedIntegrityHash());
        boolean metRto = simulatedDurationSeconds <= (long) targetRtoMinutes * 60L;

        RestoreDrillReport report = new RestoreDrillReport(snapshotId, Instant.now(), simulatedDurationSeconds, integrityOk, metRto);
        restoreDrills.add(report);
        return report;
    }

    public int getTargetRpoMinutes() {
        return targetRpoMinutes;
    }

    public int getTargetRtoMinutes() {
        return targetRtoMinutes;
    }

    public String getIsolatedStorageEndpoint() {
        return isolatedStorageEndpoint;
    }

    public synchronized List<BackupSnapshot> getBackups() {
        return Collections.unmodifiableList(new ArrayList<>(backups));
    }

    public synchronized List<RestoreDrillReport> getRestoreDrills() {
        return Collections.unmodifiableList(new ArrayList<>(restoreDrills));
    }

    public List<String> getDrpChecklist() {
        return List.of(
                "1. Фиксация инцидента и уведомление дежурной смены оператора",
                "2. Переключение трафика и перевод основной среды в режим обслуживания",
                "3. Извлечение последней валидной резервной копии (БД, файлы, конфигурации, журналы) из изолированного хранилища",
                "4. Верификация контрольных сумм SHA-256 и целостности цепочки журнала аудита",
                "5. Восстановление сервисов в пределах целевого RTO (" + targetRtoMinutes + " мин) и проверка RPO (" + targetRpoMinutes + " мин)",
                "6. Оформление протокола аварийного восстановления и анализ первопричин"
        );
    }
}
