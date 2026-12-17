package kz.nciskve.workflow;

/**
 * Раздел 5.3. Статусная модель экспертного замечания согласно ТЗ.
 */
public enum RemarkStatus {
    PREPARED("Подготовлено"),
    SENT("Направлено"),
    RESPONSE_RECEIVED("Ответ получен"),
    ACCEPTED("Принято"),
    REJECTED("Не принято"),
    CLOSED("Закрыто");

    private final String labelRu;

    RemarkStatus(String labelRu) {
        this.labelRu = labelRu;
    }

    public String getLabelRu() {
        return labelRu;
    }
}
