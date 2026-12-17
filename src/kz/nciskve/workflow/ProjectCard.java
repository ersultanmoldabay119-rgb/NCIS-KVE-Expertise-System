package kz.nciskve.workflow;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Раздел 5.1. Регистрация и приём проекта.
 * Карточка проекта с уникальным системным идентификатором, метаданными, проверкой комплектности и уведомлениями.
 */
public final class ProjectCard {

    public enum CompletenessStatus {
        DRAFT,
        ACCEPTED,
        RETURNED_FOR_COMPLETION,
        IN_EXPERTISE,
        COMPLETED
    }

    private final String projectId;
    private final String organizationId;
    private final String objectName;
    private final String customerName;
    private final String designerName;
    private final String location;
    private final String designStage;
    private final String expertiseType;
    private final Instant submittedAt;
    private final List<String> requiredSections;
    private final List<String> notifications = new ArrayList<>();
    private CompletenessStatus status;

    public ProjectCard(
            String organizationId,
            String objectName,
            String customerName,
            String designerName,
            String location,
            String designStage,
            String expertiseType,
            List<String> requiredSections) {
        this.projectId = "PRJ-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.organizationId = requireNonBlank(organizationId, "organizationId");
        this.objectName = requireNonBlank(objectName, "objectName");
        this.customerName = requireNonBlank(customerName, "customerName");
        this.designerName = requireNonBlank(designerName, "designerName");
        this.location = requireNonBlank(location, "location");
        this.designStage = requireNonBlank(designStage, "designStage");
        this.expertiseType = requireNonBlank(expertiseType, "expertiseType");
        this.requiredSections = List.copyOf(Objects.requireNonNull(requiredSections, "requiredSections"));
        this.submittedAt = Instant.now();
        this.status = CompletenessStatus.DRAFT;
    }

    /**
     * Проверяет наличие всех обязательных разделов пакета и формирует уведомление.
     */
    public boolean verifyCompleteness(List<String> uploadedSectionCodes) {
        List<String> missing = requiredSections.stream()
                .filter(req -> !uploadedSectionCodes.contains(req))
                .toList();
        if (missing.isEmpty()) {
            this.status = CompletenessStatus.ACCEPTED;
            notifications.add("Проект " + projectId + " принят к рассмотрению (" + Instant.now() + ").");
            return true;
        } else {
            this.status = CompletenessStatus.RETURNED_FOR_COMPLETION;
            notifications.add("Проект " + projectId + " возвращён на доукомплектование. Отсутствуют разделы: " + missing);
            return false;
        }
    }

    public void updateStatus(CompletenessStatus newStatus, String reason) {
        this.status = Objects.requireNonNull(newStatus, "newStatus");
        notifications.add("Статус проекта " + projectId + " изменён на " + newStatus + ": " + reason);
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Обязательный атрибут не заполнен: " + field);
        }
        return value;
    }

    public String getProjectId() {
        return projectId;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getObjectName() {
        return objectName;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getDesignerName() {
        return designerName;
    }

    public String getLocation() {
        return location;
    }

    public String getDesignStage() {
        return designStage;
    }

    public String getExpertiseType() {
        return expertiseType;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public List<String> getRequiredSections() {
        return requiredSections;
    }

    public CompletenessStatus getStatus() {
        return status;
    }

    public List<String> getNotifications() {
        return Collections.unmodifiableList(notifications);
    }
}
