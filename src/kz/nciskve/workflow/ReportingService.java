package kz.nciskve.workflow;

import kz.nciskve.security.AccessControlService;
import kz.nciskve.security.AuditLogService;
import kz.nciskve.security.Permission;
import kz.nciskve.security.User;

import java.util.List;

/**
 * Раздел 5.6. Отчётность и администрирование.
 * Формирует обезличенную агрегированную аналитику для Палаты (СРО) без раскрытия экспертной тайны
 * и конфиденциальных данных конкретных организаций.
 */
public final class ReportingService {

    public record ChamberAggregatedReport(
            int totalOrganizationsCount,
            int totalProjectsCount,
            int signedConclusionsCount,
            int deliveredToPortalCount,
            int portalErrorEventsCount) {}

    private final AccessControlService accessControl;
    private final AuditLogService auditLog;

    public ReportingService(AccessControlService accessControl, AuditLogService auditLog) {
        this.accessControl = accessControl;
        this.auditLog = auditLog;
    }

    public ChamberAggregatedReport buildChamberAnalytics(
            User actor,
            int activeOrganizationsCount,
            List<ProjectCard> projects,
            List<Conclusion> conclusions,
            PortalIntegrationService portalService) {

        accessControl.authorize(actor, Permission.VIEW_AGGREGATED_ANALYTICS, null, "CHAMBER_ANALYTICS");

        int signed = (int) conclusions.stream().filter(Conclusion::isSigned).count();
        int delivered = (int) portalService.getOutbox().stream()
                .filter(m -> m.getStatus() == PortalIntegrationService.DeliveryStatus.DELIVERED)
                .count();
        int errors = portalService.getErrorLog().size();

        auditLog.record(actor, "CHAMBER_ANALYTICS_GENERATED", "REPORT",
                "Обезличенный отчёт СРО: проектов=" + projects.size() + ", заключений=" + signed);

        return new ChamberAggregatedReport(
                activeOrganizationsCount,
                projects.size(),
                signed,
                delivered,
                errors
        );
    }
}
