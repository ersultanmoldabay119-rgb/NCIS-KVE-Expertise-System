package kz.nciskve.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;

/**
 * Раздел 8. Защищённый неизменяемый журнал аудита (hash-chained audit log).
 * Фиксирует просмотр, загрузку, изменение, подписание, отказ доступа и администрирование.
 */
public final class AuditLogService {

    public record AuditEntry(
            long sequenceNumber,
            Instant timestamp,
            String actorId,
            String organizationId,
            String action,
            String targetEntity,
            String details,
            String previousHash,
            String entryHash) {}

    private final List<AuditEntry> entries = new ArrayList<>();
    private String lastHash = "GENESIS";

    public synchronized AuditEntry record(
            User actor,
            String action,
            String targetEntity,
            String details) {
        long seq = entries.size() + 1L;
        Instant now = Instant.now();
        String actorId = actor != null ? actor.getId() : "SYSTEM";
        String orgId = actor != null && actor.getOrganizationId() != null ? actor.getOrganizationId() : "PLATFORM";
        String payload = seq + "|" + now + "|" + actorId + "|" + orgId + "|" + action + "|" + targetEntity + "|" + details + "|" + lastHash;
        String hash = sha256(payload);
        AuditEntry entry = new AuditEntry(seq, now, actorId, orgId, action, targetEntity, details, lastHash, hash);
        entries.add(entry);
        lastHash = hash;
        return entry;
    }

    public synchronized List<AuditEntry> getAllEntries() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }

    public synchronized List<AuditEntry> getEntriesForOrganization(String organizationId) {
        return entries.stream()
                .filter(e -> organizationId.equals(e.organizationId()))
                .toList();
    }

    /**
     * Проверяет криптографическую целостность всей цепочки записей журнала аудита.
     */
    public synchronized boolean verifyChainIntegrity() {
        String expectedPrev = "GENESIS";
        for (AuditEntry entry : entries) {
            if (!expectedPrev.equals(entry.previousHash())) {
                return false;
            }
            String payload = entry.sequenceNumber() + "|" + entry.timestamp() + "|" + entry.actorId()
                    + "|" + entry.organizationId() + "|" + entry.action() + "|" + entry.targetEntity()
                    + "|" + entry.details() + "|" + entry.previousHash();
            String recalculated = sha256(payload);
            if (!recalculated.equals(entry.entryHash())) {
                return false;
            }
            expectedPrev = entry.entryHash();
        }
        return true;
    }

    public static String sha256(String input) {
        return sha256(input.getBytes(StandardCharsets.UTF_8));
    }

    public static String sha256(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }
}
