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
import kz.nciskve.security.Permission;
import kz.nciskve.security.Role;
import kz.nciskve.security.ThreatModel;
import kz.nciskve.security.User;
import kz.nciskve.workflow.Conclusion;
import kz.nciskve.workflow.ExpertCase;
import kz.nciskve.workflow.PortalIntegrationService;
import kz.nciskve.workflow.ProjectCard;
import kz.nciskve.workflow.Remark;
import kz.nciskve.workflow.RemarkStatus;
import kz.nciskve.workflow.ReportingService;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Модульные и приёмочные тесты системы НЦИС-КВЭ (покрывают разделы 1–11, 13–14).
 */
public final class AcceptanceTestSuite {

    private static int passed = 0;

    public static void main(String[] args) {
        testCorePassportGoalsAndScope();
        testTenantIsolationBetweenTwoOrganizations();
        testMfaAndSysadminExpertContentBoundary();
        testDocumentValidationImmutabilityAndAntivirus();
        testConflictOfInterestAndExpiredCertificateChecks();
        testEndToEndRemarkEdsAndPortalRetryFlow();
        testSlaBackupRestoreAndAuditIntegrity();
        testPhasesAcceptanceAssumptionsAndInitialParameters();

        System.out.println("==========================================");
        System.out.println("ВСЕ ТЕСТЫ УСПЕШНО ПРОЙДЕНЫ: " + passed + " / " + passed);
        System.out.println("==========================================");
    }

    private static void testCorePassportGoalsAndScope() {
        SystemPassport passport = SystemPassport.createDefault();
        assertTrue("НЦИС-КВЭ".equals(passport.getShortName()), "Краткое имя должно быть НЦИС-КВЭ");
        assertTrue(SystemGoals.createDefault().getGoals().size() == 5, "Должно быть 5 целей системы");
        AutomationScope scope = AutomationScope.createDefault();
        assertTrue(scope.getItemsByType(AutomationScope.BoundaryType.IN_SCOPE).size() >= 5, "Должен быть описан внутренний контур");
        assertTrue(scope.getItemsByType(AutomationScope.BoundaryType.OUT_OF_SCOPE).size() >= 3, "Должны быть описаны исключения границ");
        pass("testCorePassportGoalsAndScope (Разделы 1, 2, 3)");
    }

    private static void testTenantIsolationBetweenTwoOrganizations() {
        AuditLogService audit = new AuditLogService();
        AccessControlService ac = new AccessControlService(audit);
        DocumentRepository repo = new DocumentRepository(10_000_000, ac, audit);

        Organization org1 = new Organization("ORG-1", "111111111111", "Организация 1", "A-1", true);
        Organization org2 = new Organization("ORG-2", "222222222222", "Организация 2", "A-2", true);

        User designerOrg1 = new User("U1", "Проектировщик 1", "900101300001", org1.getId(), Role.CUSTOMER_DESIGNER, false, null, null);
        User expertOrg2 = new User("U2", "Эксперт 2", "900101300002", org2.getId(), Role.SECTION_EXPERT, false, "CERT-2", LocalDate.of(2028, 1, 1));

        repo.upload(designerOrg1, "PRJ-1", org1.getId(), "КР", "KR.pdf", "pdf", "Secret-Org1-Data".getBytes(StandardCharsets.UTF_8), DataClassification.EXPERT_SECRET);

        assertThrows(SecurityException.class, () ->
                repo.viewLatest(expertOrg2, org1.getId(), "PRJ-1", "КР", "KR.pdf"),
                "Эксперт организации 2 не должен иметь доступ к документам организации 1"
        );
        assertTrue(audit.verifyChainIntegrity(), "Журнал аудита должен сохранить отказ доступа без нарушения целостности");
        pass("testTenantIsolationBetweenTwoOrganizations (Разделы 4, 8, 11)");
    }

    private static void testMfaAndSysadminExpertContentBoundary() {
        AuditLogService audit = new AuditLogService();
        AccessControlService ac = new AccessControlService(audit);

        User directorNoMfa = new User("DIR-NOMFA", "Директор без MFA", "800101300001", "ORG-1", Role.SIGNATORY_DIRECTOR, false, null, null);
        assertThrows(SecurityException.class, () ->
                ac.authorize(directorNoMfa, Permission.SIGN_CONCLUSION, "ORG-1", "CNC-1"),
                "Привилегированная роль без MFA должна блокироваться"
        );

        User sysadmin = new User("SYS-1", "Админ оператора", "810101300002", null, Role.OPERATOR_SYSADMIN, true, null, null);
        assertThrows(SecurityException.class, () ->
                ac.authorize(sysadmin, Permission.CREATE_REMARK, "ORG-1", "RMK-1"),
                "Системный администратор оператора не должен менять экспертное содержание"
        );
        assertTrue(ThreatModel.createDefault().isAttestationRequiredBeforeProd(), "Аттестация ИБ должна учитываться до ввода в промэксплуатацию");
        pass("testMfaAndSysadminExpertContentBoundary (Разделы 4, 8)");
    }

    private static void testDocumentValidationImmutabilityAndAntivirus() {
        AuditLogService audit = new AuditLogService();
        AccessControlService ac = new AccessControlService(audit);
        DocumentRepository repo = new DocumentRepository(1024, ac, audit);
        User designer = new User("D-1", "Проектировщик", "910101300001", "ORG-1", Role.CUSTOMER_DESIGNER, false, null, null);

        byte[] raw = "Original-Drawing-Bytes".getBytes(StandardCharsets.UTF_8);
        DocumentVersion doc = repo.upload(designer, "PRJ-9", "ORG-1", "ОВ", "OV.pdf", "pdf", raw, DataClassification.CONFIDENTIAL);

        // Изменение внешнего массива не должно изменять сохранённый оригинал
        raw[0] = 'X';
        byte[] copy = doc.readOriginalContentCopy();
        assertTrue(copy[0] == 'O' && doc.verifyIntegrity(), "Оригинал файла должен оставаться неизменяемым");

        assertThrows(IllegalArgumentException.class, () ->
                repo.upload(designer, "PRJ-9", "ORG-1", "ОВ", "bad.exe", "exe", "123".getBytes(StandardCharsets.UTF_8), DataClassification.INTERNAL),
                "Запрещённый формат .exe должен отклоняться"
        );

        assertThrows(SecurityException.class, () ->
                repo.upload(designer, "PRJ-9", "ORG-1", "ОВ", "virus.pdf", "pdf",
                        "EICAR-STANDARD-ANTIVIRUS-TEST-FILE".getBytes(StandardCharsets.UTF_8), DataClassification.INTERNAL),
                "Файл с вредоносной сигнатурой должен блокироваться антивирусом"
        );
        pass("testDocumentValidationImmutabilityAndAntivirus (Разделы 5.1, 6)");
    }

    private static void testConflictOfInterestAndExpiredCertificateChecks() {
        AuditLogService audit = new AuditLogService();
        AccessControlService ac = new AccessControlService(audit);
        User lead = new User("LEAD-1", "Руководитель группы", "850101300001", "ORG-1", Role.EXPERT_GROUP_LEAD, true, "L-1", LocalDate.of(2028, 1, 1));
        User conflicted = new User("EXP-CONF", "Эксперт с конфликтом", "860101300002", "ORG-1", Role.SECTION_EXPERT, false, "E-1", LocalDate.of(2028, 1, 1));
        User expired = new User("EXP-OLD", "Эксперт с просроченным аттестатом", "870101300003", "ORG-1", Role.SECTION_EXPERT, false, "E-2", LocalDate.of(2025, 1, 1));

        ProjectCard card = new ProjectCard("ORG-1", "Школа №10", "ГУ Акимат", "ТОО Проект", "г. Астана", "РП", "КВЭ", List.of("АР"));
        ExpertCase expertCase = new ExpertCase(card, lead, LocalDate.of(2026, 12, 31), Set.of(conflicted.getId()));

        assertThrows(IllegalStateException.class, () ->
                expertCase.assignExpert(lead, "АР", conflicted, "Приказ", LocalDate.of(2026, 12, 17), ac, audit),
                "Назначение при конфликте интересов должно запрещаться"
        );
        assertThrows(IllegalStateException.class, () ->
                expertCase.assignExpert(lead, "АР", expired, "Приказ", LocalDate.of(2026, 12, 17), ac, audit),
                "Назначение с просроченным аттестатом должно запрещаться"
        );
        pass("testConflictOfInterestAndExpiredCertificateChecks (Раздел 5.2)");
    }

    private static void testEndToEndRemarkEdsAndPortalRetryFlow() {
        AuditLogService audit = new AuditLogService();
        AccessControlService ac = new AccessControlService(audit);

        User designer = new User("D1", "Проектировщик", "950101300001", "ORG-1", Role.CUSTOMER_DESIGNER, false, null, null);
        User lead = new User("L1", "Руководитель", "850101300002", "ORG-1", Role.EXPERT_GROUP_LEAD, true, "C-L1", LocalDate.of(2028, 1, 1));
        User expert = new User("E1", "Эксперт", "880101300003", "ORG-1", Role.SECTION_EXPERT, false, "C-E1", LocalDate.of(2028, 1, 1));
        User director = new User("S1", "Подписант", "800101300004", "ORG-1", Role.SIGNATORY_DIRECTOR, true, null, null);
        User auditor = new User("A1", "Аудитор СРО", "820101300005", null, Role.AUDITOR_CONTROLLER, true, null, null);

        ProjectCard project = new ProjectCard("ORG-1", "Больница", "МЗ РК", "Проектировщик", "г. Алматы", "ТЭО", "КВЭ", List.of("КР"));
        assertTrue(project.verifyCompleteness(List.of("КР")), "Полный пакет должен приниматься");

        ExpertCase expertCase = new ExpertCase(project, lead, LocalDate.of(2026, 12, 30), Set.of());
        expertCase.assignExpert(lead, "КР", expert, "Приказ №1", LocalDate.of(2026, 12, 17), ac, audit);

        Remark remark = new Remark(expert, "ORG-1", project.getProjectId(), "КР", "KR.pdf", 1, "Лист 2",
                "Уточнить расчёт фундамента", "СП РК 5.01", "Конструктив", LocalDate.of(2026, 12, 20), ac, audit);
        remark.sendToDesigner(expert, ac, audit);
        remark.submitDesignerResponse(designer, 2, "Расчёт приложен в v2", ac, audit);
        remark.reviewResponse(expert, 2, true, "Принято", ac, audit);
        assertTrue(remark.getStatus() == RemarkStatus.CLOSED, "Замечание должно быть закрыто");
        assertTrue(remark.getImmutableHistory().size() == 5, "История переписки должна сохранять все переходы");

        expertCase.closeSection(expert, "КР", ac, audit);

        Conclusion c1 = new Conclusion(expertCase, "Положительное заключение", true, 1, null);
        c1.signWithEds(director, "EDS-2026-01", ac, audit);
        assertTrue(c1.verifySignatureIntegrity(), "ЭЦП должна проходить проверку целостности");
        assertThrows(IllegalStateException.class, () -> c1.signWithEds(director, "EDS-2026-02", ac, audit),
                "Повторное изменение подписанного заключения запрещено");

        Conclusion c2 = c1.createCorrectedVersion(expertCase, "Уточнённое положительное заключение", true);
        assertTrue(c2.getVersion() == 2 && c1.getConclusionId().equals(c2.getPreviousVersionId()), "Исправление идёт через новую версию");

        AtomicInteger attempts = new AtomicInteger(0);
        PortalIntegrationService portal = new PortalIntegrationService(
                (corr, pId, payload) -> {
                    if (attempts.incrementAndGet() == 1) {
                        throw new RuntimeException("503 Service Unavailable");
                    }
                    return new PortalIntegrationService.PortalReceipt("RCPT-OK", true, "OK", Instant.now());
                },
                ac, audit
        );
        PortalIntegrationService.OutboxMessage msg = portal.enqueueConclusionTransfer(director, c1, "GOV-999");
        portal.processOutbox(director);
        assertTrue(msg.getStatus() == PortalIntegrationService.DeliveryStatus.FAILED_RETRYABLE, "Первый сбой должен ставиться на повтор");
        portal.processOutbox(director);
        assertTrue(msg.getStatus() == PortalIntegrationService.DeliveryStatus.DELIVERED, "Повторная отправка должна доставить сообщение");

        ReportingService reporting = new ReportingService(ac, audit);
        ReportingService.ChamberAggregatedReport report = reporting.buildChamberAnalytics(auditor, 2, List.of(project), List.of(c1), portal);
        assertTrue(report.deliveredToPortalCount() == 1 && report.portalErrorEventsCount() == 1, "Отчётность СРО должна агрегировать показатели");
        pass("testEndToEndRemarkEdsAndPortalRetryFlow (Разделы 5.1–5.6)");
    }

    private static void testSlaBackupRestoreAndAuditIntegrity() {
        SlaMonitor sla = new SlaMonitor();
        sla.recordOperation("loadDashboard", 350, true, "ru-KZ");
        sla.recordOperation("loadDashboard", 480, true, "kk-KZ");
        assertTrue(sla.isMeetingSla() && sla.isLocaleSupported("kk-KZ"), "SLA и локализация RU/KZ должны выполняться");

        BackupRecoveryService backup = new BackupRecoveryService(15, 240, "s3://isolated-dr/ncis-kve");
        BackupRecoveryService.BackupSnapshot snap = backup.createBackup(10, 25, 100, "cfg-v1");
        BackupRecoveryService.RestoreDrillReport drill = backup.executeRestoreDrill(snap.snapshotId(), 1200);
        assertTrue(drill.integrityVerified() && drill.metRtoTarget(), "Тестовое восстановление должно подтвердить целостность и RTO");
        assertTrue(backup.getDrpChecklist().size() >= 5, "План DRP должен быть документирован");
        pass("testSlaBackupRestoreAndAuditIntegrity (Разделы 7, 9)");
    }

    private static void testPhasesAcceptanceAssumptionsAndInitialParameters() {
        ProjectPhaseTracker phases = new ProjectPhaseTracker();
        assertTrue(phases.getPhases().size() == 5, "Должно быть ровно 5 этапов из таблицы ТЗ");

        ProjectAssumptions assumptions = ProjectAssumptions.createDefault();
        assertTrue(assumptions.countUnresolved() == 5, "Должны быть зафиксированы все 5 открытых вопросов ТЗ");

        InitialParametersConfig empty = new InitialParametersConfig();
        assertTrue(empty.validateForApproval().size() == 8, "Пустая форма параметров должна сообщать о 8 незаполненных полях");

        InitialParametersConfig filled = InitialParametersConfig.createBaselineProposal();
        assertTrue(filled.validateForApproval().isEmpty(), "Заполненный профиль исходных параметров должен проходить валидацию");

        AcceptanceCriteriaValidator validator = new AcceptanceCriteriaValidator();
        AcceptanceCriteriaValidator.AcceptanceReport rep = validator.evaluate(true, true, true, true, true, true, true);
        assertTrue(rep.passed() && rep.criteriaResults().size() == 7, "Приёмочный отчёт должен проверять все 7 критериев");
        pass("testPhasesAcceptanceAssumptionsAndInitialParameters (Разделы 10, 11, 13, 14)");
    }

    private static void pass(String name) {
        passed++;
        System.out.println("[PASS] " + name);
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + message);
        }
    }

    private static void assertThrows(Class<? extends Throwable> expectedType, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expectedType.isInstance(t)) {
                return;
            }
            throw new AssertionError("Expected " + expectedType.getSimpleName() + " but got " + t.getClass().getSimpleName() + ": " + message, t);
        }
        throw new AssertionError("Expected exception " + expectedType.getSimpleName() + " was not thrown: " + message);
    }
}
