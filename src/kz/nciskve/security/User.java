package kz.nciskve.security;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Индивидуальная учётная запись пользователя системы НЦИС-КВЭ.
 * Поддерживает проверку MFA для привилегированных ролей и срок действия аттестата эксперта.
 */
public final class User {

    private final String id;
    private final String fullName;
    private final String iin;
    private final String organizationId; // null допустим только для ролей оператора / аудитора СРО
    private final Role role;
    private final boolean mfaEnabled;
    private final String expertCertificateNumber;
    private final LocalDate certificateValidUntil;

    public User(
            String id,
            String fullName,
            String iin,
            String organizationId,
            Role role,
            boolean mfaEnabled,
            String expertCertificateNumber,
            LocalDate certificateValidUntil) {
        this.id = Objects.requireNonNull(id, "id");
        this.fullName = Objects.requireNonNull(fullName, "fullName");
        this.iin = Objects.requireNonNull(iin, "iin");
        this.organizationId = organizationId;
        this.role = Objects.requireNonNull(role, "role");
        this.mfaEnabled = mfaEnabled;
        this.expertCertificateNumber = expertCertificateNumber;
        this.certificateValidUntil = certificateValidUntil;
    }

    public String getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getIin() {
        return iin;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public Role getRole() {
        return role;
    }

    public boolean isMfaEnabled() {
        return mfaEnabled;
    }

    public String getExpertCertificateNumber() {
        return expertCertificateNumber;
    }

    public LocalDate getCertificateValidUntil() {
        return certificateValidUntil;
    }

    public boolean hasValidExpertCertificate(LocalDate onDate) {
        return expertCertificateNumber != null
                && !expertCertificateNumber.isBlank()
                && certificateValidUntil != null
                && !certificateValidUntil.isBefore(onDate);
    }
}
