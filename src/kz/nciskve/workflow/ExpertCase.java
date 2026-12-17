package kz.nciskve.workflow;

import kz.nciskve.security.AccessControlService;
import kz.nciskve.security.AuditLogService;
import kz.nciskve.security.Permission;
import kz.nciskve.security.User;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Раздел 5.2. Управление экспертным делом.
 * Назначение руководителя группы и экспертов по разделам, контроль сроков, замен,
 * конфликта интересов и действительности аттестатов экспертов.
 */
public final class ExpertCase {

    public record AssignmentRecord(
            String sectionCode,
            String expertUserId,
            String basis,
            Instant assignedAt,
            String assignedByUserId) {}

    private final String caseId;
    private final ProjectCard project;
    private final String organizationId;
    private final User groupLead;
    private final LocalDate deadline;
    private final Set<String> conflictedExpertIds;
    private final Map<String, User> activeExpertBySection = new LinkedHashMap<>();
    private final List<AssignmentRecord> assignmentHistory = new ArrayList<>();
    private final Map<String, Boolean> sectionClosedStatus = new LinkedHashMap<>();

    public ExpertCase(
            ProjectCard project,
            User groupLead,
            LocalDate deadline,
            Set<String> conflictedExpertIds) {
        this.caseId = "CASE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.project = project;
        this.organizationId = project.getOrganizationId();
        this.groupLead = groupLead;
        this.deadline = deadline;
        this.conflictedExpertIds = Set.copyOf(conflictedExpertIds);
        for (String sec : project.getRequiredSections()) {
            sectionClosedStatus.put(sec, false);
        }
    }

    public void assignExpert(
            User actor,
            String sectionCode,
            User expert,
            String basis,
            LocalDate currentDate,
            AccessControlService accessControl,
            AuditLogService auditLog) {

        accessControl.authorize(actor, Permission.ASSIGN_EXPERTS, organizationId, caseId);

        // Проверка изоляции: эксперт должен относиться к той же экспертной организации
        if (!organizationId.equals(expert.getOrganizationId())) {
            auditLog.record(actor, "EXPERT_ASSIGNMENT_DENIED_ORG", caseId,
                    "Попытка назначить эксперта чужой организации: " + expert.getId());
            throw new SecurityException("Эксперт принадлежит другой организации.");
        }

        // Проверка конфликта интересов
        if (conflictedExpertIds.contains(expert.getId())) {
            auditLog.record(actor, "CONFLICT_OF_INTEREST_BLOCKED", caseId,
                    "Запрещено назначение эксперта " + expert.getId() + " на раздел " + sectionCode);
            throw new IllegalStateException("Запрет назначения: выявлен конфликт интересов для эксперта " + expert.getFullName());
        }

        // Контроль действительности аттестата
        if (!expert.hasValidExpertCertificate(currentDate)) {
            auditLog.record(actor, "EXPIRED_CERTIFICATE_BLOCKED", caseId,
                    "Недействительный или просроченный аттестат у эксперта " + expert.getId());
            throw new IllegalStateException("Запрет назначения: аттестат эксперта " + expert.getFullName() + " недействителен.");
        }

        activeExpertBySection.put(sectionCode, expert);
        assignmentHistory.add(new AssignmentRecord(sectionCode, expert.getId(), basis, Instant.now(), actor.getId()));
        auditLog.record(actor, "EXPERT_ASSIGNED", caseId,
                "Раздел=" + sectionCode + ", эксперт=" + expert.getId() + ", основание=" + basis);
    }

    public void closeSection(User actor, String sectionCode, AccessControlService accessControl, AuditLogService auditLog) {
        accessControl.authorize(actor, Permission.REVIEW_REMARK_RESPONSE, organizationId, caseId + ":" + sectionCode);
        if (!sectionClosedStatus.containsKey(sectionCode)) {
            throw new IllegalArgumentException("Неизвестный раздел проекта: " + sectionCode);
        }
        sectionClosedStatus.put(sectionCode, true);
        auditLog.record(actor, "SECTION_CLOSED", caseId, "Раздел " + sectionCode + " закрыт с положительным результатом");
    }

    public boolean areAllSectionsClosed() {
        return !sectionClosedStatus.isEmpty() && sectionClosedStatus.values().stream().allMatch(Boolean::booleanValue);
    }

    public String getCaseId() {
        return caseId;
    }

    public ProjectCard getProject() {
        return project;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public User getGroupLead() {
        return groupLead;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public Map<String, User> getActiveExpertBySection() {
        return Collections.unmodifiableMap(activeExpertBySection);
    }

    public List<AssignmentRecord> getAssignmentHistory() {
        return Collections.unmodifiableList(assignmentHistory);
    }
}
