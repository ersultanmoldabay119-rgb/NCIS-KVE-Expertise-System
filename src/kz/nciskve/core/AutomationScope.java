package kz.nciskve.core;

import java.util.List;

/**
 * Раздел 3. Объект автоматизации и границы Системы НЦИС-КВЭ.
 * Определяет процессы внутри контура Системы (in-scope) и внешние системы / ограничения границ (out-of-scope).
 */
public final class AutomationScope {

    public enum BoundaryType {
        IN_SCOPE("В границах НЦИС-КВЭ"),
        EXTERNAL_INTEGRATION("Внешнее взаимодействие по официальным интерфейсам"),
        OUT_OF_SCOPE("Вне границ НЦИС-КВЭ");

        private final String label;

        BoundaryType(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public record ScopeItem(String id, BoundaryType type, String name, String description) {}

    private final String automationObject;
    private final List<ScopeItem> items;

    public AutomationScope(String automationObject, List<ScopeItem> items) {
        this.automationObject = automationObject;
        this.items = List.copyOf(items);
    }

    public static AutomationScope createDefault() {
        return new AutomationScope(
                "Деятельность независимых аккредитованных экспертных организаций по проведению комплексной вневедомственной экспертизы (КВЭ) проектов строительства",
                List.of(
                        new ScopeItem("SC-01", BoundaryType.IN_SCOPE, "Регистрация и приём проектов",
                                "Приём ПСД, метаданных, проверка комплектности, версионирование файлов"),
                        new ScopeItem("SC-02", BoundaryType.IN_SCOPE, "Управление экспертным делом",
                                "Формирование экспертной группы, распределение разделов, контроль сроков и конфликта интересов"),
                        new ScopeItem("SC-03", BoundaryType.IN_SCOPE, "Экспертное рассмотрение и замечания",
                                "Выставление замечаний, переписка с проектировщиком, повторные проверки новых версий"),
                        new ScopeItem("SC-04", BoundaryType.IN_SCOPE, "Формирование и подписание заключений",
                                "Свод разделов, проверка полномочий подписантов, подписание ЭЦП и хранение доказательств целостности"),
                        new ScopeItem("SC-05", BoundaryType.IN_SCOPE, "Администрирование и агрегированная аналитика",
                                "Управление тенантами, ролями, аудит действий, обезличенная статистика для Палаты (СРО)"),
                        new ScopeItem("EX-01", BoundaryType.EXTERNAL_INTEGRATION, "Государственный Портал экспертизы",
                                "Передача сведений, статусов и результатов строго по официальному API и квитанциям"),
                        new ScopeItem("EX-02", BoundaryType.EXTERNAL_INTEGRATION, "Инфраструктура ЭЦП (НУЦ РК)",
                                "Проверка сертификатов, штампов времени и валидация электронных подписей"),
                        new ScopeItem("EX-03", BoundaryType.EXTERNAL_INTEGRATION, "Реестр аттестатов экспертов",
                                "Проверка действительности аттестатов при наличии официального источника"),
                        new ScopeItem("OS-01", BoundaryType.OUT_OF_SCOPE, "Замена государственного Портала",
                                "Система не подменяет государственную ИС и не обходит официальный регламент"),
                        new ScopeItem("OS-02", BoundaryType.OUT_OF_SCOPE, "САПР / BIM-редактирование чертежей",
                                "Редактирование проектной документации осуществляется проектировщиками во внешних САПР"),
                        new ScopeItem("OS-03", BoundaryType.OUT_OF_SCOPE, "Бухгалтерский и финансовый биллинг",
                                "Взаиморасчёты и бухгалтерский учёт экспертных организаций выполняются во внешних учётных системах")
                )
        );
    }

    public String getAutomationObject() {
        return automationObject;
    }

    public List<ScopeItem> getItems() {
        return items;
    }

    public List<ScopeItem> getItemsByType(BoundaryType type) {
        return items.stream().filter(i -> i.type() == type).toList();
    }
}
