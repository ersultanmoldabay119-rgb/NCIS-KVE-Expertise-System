package kz.nciskve.security;

import java.util.Objects;

/**
 * Аккредитованная экспертная организация (изолированный тенант в НЦИС-КВЭ).
 */
public final class Organization {

    private final String id;
    private final String bin;
    private final String name;
    private final String accreditationCertificate;
    private final boolean active;

    public Organization(String id, String bin, String name, String accreditationCertificate, boolean active) {
        this.id = Objects.requireNonNull(id, "id");
        this.bin = Objects.requireNonNull(bin, "bin");
        this.name = Objects.requireNonNull(name, "name");
        this.accreditationCertificate = Objects.requireNonNull(accreditationCertificate, "accreditationCertificate");
        this.active = active;
    }

    public String getId() {
        return id;
    }

    public String getBin() {
        return bin;
    }

    public String getName() {
        return name;
    }

    public String getAccreditationCertificate() {
        return accreditationCertificate;
    }

    public boolean isActive() {
        return active;
    }
}
