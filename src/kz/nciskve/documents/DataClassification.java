package kz.nciskve.documents;

/**
 * Раздел 6. Классификация данных и документов в системе НЦИС-КВЭ.
 */
public enum DataClassification {
    PUBLIC("Общедоступные"),
    INTERNAL("Внутренние"),
    CONFIDENTIAL("Конфиденциальные"),
    PERSONAL("Персональные данные"),
    EXPERT_SECRET("Экспертная тайна (ограниченный доступ организации)");

    private final String labelRu;

    DataClassification(String labelRu) {
        this.labelRu = labelRu;
    }

    public String getLabelRu() {
        return labelRu;
    }
}
