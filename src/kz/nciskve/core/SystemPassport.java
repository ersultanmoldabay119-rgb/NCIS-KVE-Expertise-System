package kz.nciskve.core;

import java.util.List;

/**
 * Раздел 1. Общие сведения о системе НЦИС-КВЭ.
 * Хранит официальные реквизиты, заказчика, оператора, правовые основания и назначение Системы.
 */
public final class SystemPassport {

    private final String fullName;
    private final String shortName;
    private final String customer;
    private final String operator;
    private final List<String> legalBasis;
    private final String purpose;

    public SystemPassport(
            String fullName,
            String shortName,
            String customer,
            String operator,
            List<String> legalBasis,
            String purpose) {
        this.fullName = fullName;
        this.shortName = shortName;
        this.customer = customer;
        this.operator = operator;
        this.legalBasis = List.copyOf(legalBasis);
        this.purpose = purpose;
    }

    public static SystemPassport createDefault() {
        return new SystemPassport(
                "Негосударственная цифровая информационная система проведения комплексной вневедомственной экспертизы",
                "НЦИС-КВЭ",
                "Палата экспертных организаций (СРО) либо определённое ею юридическое лицо",
                "Юридическое лицо, определённое в соответствии с подтверждённой правовой моделью и договорными документами",
                List.of(
                        "Решение уполномоченного органа управления Заказчика",
                        "Концепция создания НЦИС-КВЭ",
                        "Применимые нормы законодательства Республики Казахстан",
                        "Официальные требования к взаимодействию с государственным Порталом (получаемые до завершения проектирования интеграции)"
                ),
                "Цифровизация внутренних процессов независимых аккредитованных экспертных организаций "
                        + "и передача в государственный Портал предусмотренных сведений и результатов экспертизы в установленном порядке."
        );
    }

    public String getFullName() {
        return fullName;
    }

    public String getShortName() {
        return shortName;
    }

    public String getCustomer() {
        return customer;
    }

    public String getOperator() {
        return operator;
    }

    public List<String> getLegalBasis() {
        return legalBasis;
    }

    public String getPurpose() {
        return purpose;
    }

    public String formatSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Паспорт системы ").append(shortName).append(" ===\n");
        sb.append("Полное наименование: ").append(fullName).append("\n");
        sb.append("Заказчик: ").append(customer).append("\n");
        sb.append("Оператор: ").append(operator).append("\n");
        sb.append("Назначение: ").append(purpose).append("\n");
        sb.append("Основания разработки:\n");
        for (String item : legalBasis) {
            sb.append("  - ").append(item).append("\n");
        }
        return sb.toString();
    }
}
