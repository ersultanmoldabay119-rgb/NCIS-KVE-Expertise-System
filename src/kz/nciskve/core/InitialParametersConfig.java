package kz.nciskve.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Раздел 14. Исходные параметры, подлежащие заполнению перед утверждением ТЗ.
 * Содержит модель параметров из таблицы ТЗ и механизм проверки полноты заполнения.
 */
public final class InitialParametersConfig {

    private Integer connectedOrganizationsCount;
    private Integer firstPhaseUsersCount;
    private Integer expectedProjectsPerYear;
    private Integer maxSingleFileSizeMb;
    private List<String> interfaceLanguages = new ArrayList<>();
    private String targetSlaRpoRto;
    private String operatorAndHostingSite;
    private String portalTechnicalSpecsRef;

    public static InitialParametersConfig createBaselineProposal() {
        InitialParametersConfig cfg = new InitialParametersConfig();
        cfg.setConnectedOrganizationsCount(25);
        cfg.setFirstPhaseUsersCount(500);
        cfg.setExpectedProjectsPerYear(3000);
        cfg.setMaxSingleFileSizeMb(500);
        cfg.setInterfaceLanguages(List.of("Русский (ru)", "Казахский (kk)"));
        cfg.setTargetSlaRpoRto("SLA >= 99.5% / мес; RPO <= 15 мин; RTO <= 4 часа");
        cfg.setOperatorAndHostingSite("Оператор СРО РК; ЦОД на территории Республики Казахстан (Tier III)");
        cfg.setPortalTechnicalSpecsRef("Ожидается получение официальных ТУ и XSD/OpenAPI спецификации Портала");
        return cfg;
    }

    public Map<String, String> toParameterTable() {
        Map<String, String> table = new LinkedHashMap<>();
        table.put("Количество подключаемых организаций",
                connectedOrganizationsCount != null ? String.valueOf(connectedOrganizationsCount) : "[указать]");
        table.put("Количество пользователей в первой очереди",
                firstPhaseUsersCount != null ? String.valueOf(firstPhaseUsersCount) : "[указать]");
        table.put("Ожидаемое число проектов в год",
                expectedProjectsPerYear != null ? String.valueOf(expectedProjectsPerYear) : "[указать]");
        table.put("Максимальный размер одного файла",
                maxSingleFileSizeMb != null ? maxSingleFileSizeMb + " МБ" : "[указать после анализа ПСД]");
        table.put("Языки интерфейса",
                !interfaceLanguages.isEmpty() ? String.join(", ", interfaceLanguages) : "[казахский / русский / иные]");
        table.put("Целевой SLA / RPO / RTO",
                targetSlaRpoRto != null ? targetSlaRpoRto : "[утвердить после анализа критичности]");
        table.put("Оператор и площадка размещения",
                operatorAndHostingSite != null ? operatorAndHostingSite : "[определить и согласовать]");
        table.put("Технические условия Портала",
                portalTechnicalSpecsRef != null ? portalTechnicalSpecsRef : "[получить официально и приложить]");
        return table;
    }

    public List<String> validateForApproval() {
        List<String> missing = new ArrayList<>();
        if (connectedOrganizationsCount == null || connectedOrganizationsCount <= 0) {
            missing.add("Количество подключаемых организаций");
        }
        if (firstPhaseUsersCount == null || firstPhaseUsersCount <= 0) {
            missing.add("Количество пользователей в первой очереди");
        }
        if (expectedProjectsPerYear == null || expectedProjectsPerYear <= 0) {
            missing.add("Ожидаемое число проектов в год");
        }
        if (maxSingleFileSizeMb == null || maxSingleFileSizeMb <= 0) {
            missing.add("Максимальный размер одного файла");
        }
        if (interfaceLanguages == null || interfaceLanguages.isEmpty()) {
            missing.add("Языки интерфейса");
        }
        if (targetSlaRpoRto == null || targetSlaRpoRto.isBlank()) {
            missing.add("Целевой SLA / RPO / RTO");
        }
        if (operatorAndHostingSite == null || operatorAndHostingSite.isBlank()) {
            missing.add("Оператор и площадка размещения");
        }
        if (portalTechnicalSpecsRef == null || portalTechnicalSpecsRef.isBlank()) {
            missing.add("Технические условия Портала");
        }
        return missing;
    }

    public Integer getConnectedOrganizationsCount() {
        return connectedOrganizationsCount;
    }

    public void setConnectedOrganizationsCount(Integer connectedOrganizationsCount) {
        this.connectedOrganizationsCount = connectedOrganizationsCount;
    }

    public Integer getFirstPhaseUsersCount() {
        return firstPhaseUsersCount;
    }

    public void setFirstPhaseUsersCount(Integer firstPhaseUsersCount) {
        this.firstPhaseUsersCount = firstPhaseUsersCount;
    }

    public Integer getExpectedProjectsPerYear() {
        return expectedProjectsPerYear;
    }

    public void setExpectedProjectsPerYear(Integer expectedProjectsPerYear) {
        this.expectedProjectsPerYear = expectedProjectsPerYear;
    }

    public Integer getMaxSingleFileSizeMb() {
        return maxSingleFileSizeMb;
    }

    public void setMaxSingleFileSizeMb(Integer maxSingleFileSizeMb) {
        this.maxSingleFileSizeMb = maxSingleFileSizeMb;
    }

    public List<String> getInterfaceLanguages() {
        return List.copyOf(interfaceLanguages);
    }

    public void setInterfaceLanguages(List<String> interfaceLanguages) {
        this.interfaceLanguages = new ArrayList<>(interfaceLanguages);
    }

    public String getTargetSlaRpoRto() {
        return targetSlaRpoRto;
    }

    public void setTargetSlaRpoRto(String targetSlaRpoRto) {
        this.targetSlaRpoRto = targetSlaRpoRto;
    }

    public String getOperatorAndHostingSite() {
        return operatorAndHostingSite;
    }

    public void setOperatorAndHostingSite(String operatorAndHostingSite) {
        this.operatorAndHostingSite = operatorAndHostingSite;
    }

    public String getPortalTechnicalSpecsRef() {
        return portalTechnicalSpecsRef;
    }

    public void setPortalTechnicalSpecsRef(String portalTechnicalSpecsRef) {
        this.portalTechnicalSpecsRef = portalTechnicalSpecsRef;
    }
}
