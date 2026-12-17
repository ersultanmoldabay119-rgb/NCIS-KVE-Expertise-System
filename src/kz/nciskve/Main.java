package kz.nciskve;

import kz.nciskve.core.AutomationScope;
import kz.nciskve.core.InitialParametersConfig;
import kz.nciskve.core.ProjectAssumptions;
import kz.nciskve.core.SystemGoals;
import kz.nciskve.core.SystemPassport;
import kz.nciskve.delivery.AcceptanceCriteriaValidator;
import kz.nciskve.delivery.ProjectPhaseTracker;
import kz.nciskve.documents.DataClassification;
import kz.nciskve.documents.DocumentRepository;
import kz.nciskve.documents.DocumentVersion;
import kz.nciskve.nfr.BackupRecoveryService;
import kz.nciskve.nfr.SlaMonitor;
import kz.nciskve.security.AccessControlService;
import kz.nciskve.security.AuditLogService;
import kz.nciskve.security.Organization;
import kz.nciskve.security.Role;
import kz.nciskve.security.ThreatModel;
import kz.nciskve.security.User;
import kz.nciskve.workflow.Conclusion;
import kz.nciskve.workflow.ExpertCase;
import kz.nciskve.workflow.PortalIntegrationService;
import kz.nciskve.workflow.ProjectCard;
import kz.nciskve.workflow.Remark;
import kz.nciskve.workflow.ReportingService;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Точка входа демонстрационного прототипа НЦИС-КВЭ.
 * Проходит сквозной сценарий по всем 13 активным разделам ТЗ (1–11, 13–14).
 */
public final class Main {

    public static void main(String[] args) {
        // Раздел 1–3: Паспорт, цели, границы
        SystemPassport passport = SystemPassport.createDefault();
        SystemGoals goals = SystemGoals.createDefault();
        AutomationScope scope = AutomationScope.createDefault();
        System.out.println(passport.formatSummary());
        System.out.println("Целей системы: " + goals.getGoals().size()
                + " | Элементов границ: " + scope.getItems().size());

        // Разделы 4 и 8: Организации, роли, RBAC, MFA, аудит, модель угроз
        AuditLogService auditLog = new AuditLogService();
        AccessControlService accessControl = new AccessControlService(auditLog);
        ThreatModel threatModel = ThreatModel.createDefault();

        Organization orgAlpha = new Organization("ORG-ALPHA", "190540012345", "ТОО «Альфа-Эксперт»", "ACC-001", true);
        Organization orgBeta = new Organization("ORG-BETA", "200840098765", "ТОО «Бета-СтройЭкспертиза»", "ACC-002", true);

        User designerA = new User("USR-DES-A", "Ахметов Б.С.", "950101300111", orgAlpha.getId(), Role.CUSTOMER_DESIGNER, false, null, null);
        User leadA = new User("USR-LEAD-A", "Сериков Д.К.", "850202300222", orgAlpha.getId(), Role.EXPERT_GROUP_LEAD, true, "EXP-LEAD-01", LocalDate.of(2028, 12, 31));
        User expertArA = new User("USR-EXP-A", "Иванова Е.А.", "880303400333", orgAlpha.getId(), Role.SECTION_EXPERT, false, "EXP-AR-102", LocalDate.of(2027, 6, 30));
        User directorA = new User("USR-DIR-A", "Нурланов Т.М.", "800404300444", orgAlpha.getId(), Role.SIGNATORY_DIRECTOR, true, null, null);
        User auditorSro = new User("USR-AUD-SRO", "Касымова А.Р.", "820505400555", null, Role.AUDITOR_CONTROLLER, true, null, null);

        // Раздел 6 и 5.1: Документы и регистрация проекта
        DocumentRepository docRepo = new DocumentRepository(500L * 1024 * 1024, accessControl, auditLog);
        ProjectCard project = new ProjectCard(
                orgAlpha.getId(),
                "Жилой комплекс «Астана-Парк», 2 очередь",
                "ТОО «СтройИнвест-Астана»",
                "ТОО «ПроектГрупп КЗ»",
                "г. Астана, район Есиль",
                "Рабочий проект",
                "Комплексная вневедомственная экспертиза",
                List.of("АР")
        );

        DocumentVersion v1 = docRepo.upload(
                designerA, project.getProjectId(), orgAlpha.getId(), "АР",
                "AR_Plan_v1.pdf", "pdf", "PDF-v1-Architecture-Blueprint".getBytes(StandardCharsets.UTF_8),
                DataClassification.CONFIDENTIAL
        );
        project.verifyCompleteness(List.of("АР"));
        project.updateStatus(ProjectCard.CompletenessStatus.IN_EXPERTISE, "Передано экспертной группе");

        // Раздел 5.2: Управление экспертным делом
        ExpertCase expertCase = new ExpertCase(project, leadA, LocalDate.of(2026, 12, 30), Set.of("USR-CONFLICT"));
        expertCase.assignExpert(leadA, "АР", expertArA, "Приказ №45-Э от 17.12.2026", LocalDate.of(2026, 12, 17), accessControl, auditLog);

        // Раздел 5.3: Замечание, загрузка v2, повторная проверка и закрытие
        Remark remark = new Remark(
                expertArA, orgAlpha.getId(), project.getProjectId(), "АР",
                "AR_Plan_v1.pdf", v1.getVersionNumber(), "Лист 4, Узел Б",
                "Не указана ширина эвакуационного выхода согласно нормам пожарной безопасности",
                "СН РК 2.02-01-2023 п. 4.3", "Пожарная безопасность", LocalDate.of(2026, 12, 22),
                accessControl, auditLog
        );
        remark.sendToDesigner(expertArA, accessControl, auditLog);

        DocumentVersion v2 = docRepo.upload(
                designerA, project.getProjectId(), orgAlpha.getId(), "АР",
                "AR_Plan_v1.pdf", "pdf", "PDF-v2-Architecture-Blueprint-Fixed-Exit".getBytes(StandardCharsets.UTF_8),
                DataClassification.CONFIDENTIAL
        );
        remark.submitDesignerResponse(designerA, v2.getVersionNumber(), "Ширина эвакуационного выхода откорректирована до 1.2 м.", accessControl, auditLog);
        remark.reviewResponse(expertArA, v2.getVersionNumber(), true, "Исправление подтверждено по актуальной версии v2.", accessControl, auditLog);
        expertCase.closeSection(expertArA, "АР", accessControl, auditLog);

        // Раздел 5.4: Формирование и подписание заключения ЭЦП
        Conclusion conclusion = new Conclusion(expertCase, "Положительное заключение КВЭ по объекту «Астана-Парк»", true, 1, null);
        conclusion.signWithEds(directorA, "NCA-RK-2026-88412", accessControl, auditLog);

        // Раздел 5.5: Интеграция с государственным Порталом (с 1 временным сбоем и повторной доставкой)
        AtomicInteger callCounter = new AtomicInteger(0);
        PortalIntegrationService portal = new PortalIntegrationService(
                (corrId, portalId, json) -> {
                    if (callCounter.incrementAndGet() == 1) {
                        throw new RuntimeException("Таймаут шлюза Портала (временный сбой)");
                    }
                    return new PortalIntegrationService.PortalReceipt("RCPT-" + portalId, true, "Принято Порталом", Instant.now());
                },
                accessControl, auditLog
        );
        portal.enqueueConclusionTransfer(directorA, conclusion, "GOV-PRJ-2026-771");
        portal.processOutbox(directorA); // 1-я попытка -> ошибка в журнал
        portal.processOutbox(directorA); // 2-я попытка -> успешная доставка и квитанция

        // Раздел 5.6: Обезличенная аналитика Палаты (СРО)
        ReportingService reporting = new ReportingService(accessControl, auditLog);
        ReportingService.ChamberAggregatedReport chamberReport = reporting.buildChamberAnalytics(
                auditorSro, List.of(orgAlpha, orgBeta).size(), List.of(project), List.of(conclusion), portal
        );

        // Раздел 7 и 9: SLA-мониторинг и резервное копирование / проверка восстановления
        SlaMonitor slaMonitor = new SlaMonitor();
        slaMonitor.recordOperation("openProjectCard", 420, true, "ru-KZ");
        slaMonitor.recordOperation("submitRemark", 610, true, "kk-KZ");

        BackupRecoveryService backupService = new BackupRecoveryService(15, 240, "s3://kz-isolated-dr-vault/ncis-kve");
        BackupRecoveryService.BackupSnapshot snapshot = backupService.createBackup(
                1, docRepo.snapshotAllForBackup().size(), auditLog.getAllEntries().size(), "prod-config-v1"
        );
        BackupRecoveryService.RestoreDrillReport drill = backupService.executeRestoreDrill(snapshot.snapshotId(), 950);

        // Раздел 10, 11, 13, 14: Этапы, приёмка, открытые вопросы и исходные параметры
        ProjectPhaseTracker tracker = new ProjectPhaseTracker();
        ProjectAssumptions assumptions = ProjectAssumptions.createDefault();
        InitialParametersConfig initialParams = InitialParametersConfig.createBaselineProposal();
        AcceptanceCriteriaValidator validator = new AcceptanceCriteriaValidator();
        AcceptanceCriteriaValidator.AcceptanceReport acceptance = validator.evaluate(
                true, true, true, true,
                auditLog.verifyChainIntegrity() && drill.integrityVerified() && drill.metRtoTarget(),
                true, true
        );

        System.out.println("\n=== Результаты сквозного сценария НЦИС-КВЭ ===");
        System.out.println("Проект: " + project.getProjectId() + " | Версий документа: " + docRepo.snapshotAllForBackup().size());
        System.out.println("Статус замечания: " + remark.getStatus().getLabelRu() + " (история: " + remark.getImmutableHistory().size() + " записей)");
        System.out.println("Заключение подписано ЭЦП: " + conclusion.isSigned() + " | Целостность подписи: " + conclusion.verifySignatureIntegrity());
        System.out.println("Портал: доставлено=" + chamberReport.deliveredToPortalCount() + ", зафиксировано ошибок при ретрае=" + chamberReport.portalErrorEventsCount());
        System.out.println("Целостность журнала аудита (" + auditLog.getAllEntries().size() + " записей): " + auditLog.verifyChainIntegrity());
        System.out.println("Модель угроз (сценариев): " + threatModel.getScenarios().size() + " | SLA соблюдён: " + slaMonitor.isMeetingSla());
        System.out.println("Резервное копирование + Restore Drill: ok=" + drill.integrityVerified() + ", RTO соблюдён=" + drill.metRtoTarget());
        System.out.println("Этапов работ: " + tracker.getPhases().size() + " | Открытых вопросов (разд. 13): " + assumptions.countUnresolved());
        System.out.println("Незаполненных параметров (разд. 14): " + initialParams.validateForApproval().size());
        System.out.println("Приёмка (разд. 11) пройдена: " + acceptance.passed());
    }
}
