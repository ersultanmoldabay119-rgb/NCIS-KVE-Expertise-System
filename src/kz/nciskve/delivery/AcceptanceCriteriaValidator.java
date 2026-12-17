package kz.nciskve.delivery;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Раздел 11. Приёмка и критерии качества системы НЦИС-КВЭ.
 * Проверяет выполнение всех 7 обязательных приёмочных критериев ТЗ.
 */
public final class AcceptanceCriteriaValidator {

    public record AcceptanceReport(Map<String, Boolean> criteriaResults, boolean passed) {}

    public AcceptanceReport evaluate(
            boolean mandatoryRequirementsImplemented,
            boolean tenantIsolationVerified,
            boolean endToEndScenarioPassed,
            boolean portalIntegrationTested,
            boolean auditBackupAndErrorHandlingVerified,
            boolean noCriticalOrHighDefects,
            boolean documentationAndCodeDelivered) {

        Map<String, Boolean> map = new LinkedHashMap<>();
        map.put("1. Реализованы все обязательные функции матрицы требований", mandatoryRequirementsImplemented);
        map.put("2. Проверена изоляция данных между >= 2 тестовыми организациями", tenantIsolationVerified);
        map.put("3. Пройден сквозной сценарий от регистрации проекта до подписания заключения", endToEndScenarioPassed);
        map.put("4. Интеграция проверена в тестовой среде Портала по спецификации", portalIntegrationTested);
        map.put("5. Подтверждены журналы аудита, восстановление из резервной копии и обработка ошибок", auditBackupAndErrorHandlingVerified);
        map.put("6. Устранены дефекты критического и высокого уровня", noCriticalOrHighDefects);
        map.put("7. Переданы эксплуатационная документация, исходный код и перечень компонентов", documentationAndCodeDelivered);

        boolean allPassed = map.values().stream().allMatch(Boolean::booleanValue);
        return new AcceptanceReport(map, allPassed);
    }
}
