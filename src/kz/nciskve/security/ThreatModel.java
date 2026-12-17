package kz.nciskve.security;

import java.util.List;

/**
 * Раздел 8. Требования к информационной безопасности:
 * классификация объекта информатизации, модель угроз и нарушителя, меры защиты и аттестация.
 */
public final class ThreatModel {

    public record ThreatScenario(String code, String actorProfile, String threatDescription, String mitigation) {}

    private final String classificationStatus;
    private final boolean attestationRequiredBeforeProd;
    private final List<ThreatScenario> scenarios;

    public ThreatModel(String classificationStatus, boolean attestationRequiredBeforeProd, List<ThreatScenario> scenarios) {
        this.classificationStatus = classificationStatus;
        this.attestationRequiredBeforeProd = attestationRequiredBeforeProd;
        this.scenarios = List.copyOf(scenarios);
    }

    public static ThreatModel createDefault() {
        return new ThreatModel(
                "Подлежит официальной классификации объекта информатизации согласно законодательству РК",
                true,
                List.of(
                        new ThreatScenario(
                                "TH-01",
                                "Внутренний нарушитель из другой экспертной организации",
                                "Несанкционированный просмотр или выгрузка ПСД и замечаний конкурирующей организации",
                                "Строгая изоляция тенантов на уровне сервисов и БД (tenant_id), проверка в AccessControlService и аудит"
                        ),
                        new ThreatScenario(
                                "TH-02",
                                "Привилегированный администратор",
                                "Незаметная подмена подписанного заключения или редактирование экспертных замечаний",
                                "Запрет изменения экспертного содержания для OPERATOR_SYSADMIN, ЭЦП с проверкой целостности и hash-chained журнал аудита"
                        ),
                        new ThreatScenario(
                                "TH-03",
                                "Внешний злоумышленник",
                                "Компрометация учётной записи руководителя или подписанта, перехват трафика",
                                "Индивидуальные учётные записи, обязательная MFA для привилегированных ролей, TLS 1.3 и управление уязвимостями"
                        ),
                        new ThreatScenario(
                                "TH-04",
                                "Вредоносные файлы в пакете ПСД",
                                "Загрузка инфицированного документа или файла запрещённого формата",
                                "Проверка MIME/расширения, лимитов размера, антивирусная проверка и вычисление SHA-256 при приёме"
                        )
                )
        );
    }

    public String getClassificationStatus() {
        return classificationStatus;
    }

    public boolean isAttestationRequiredBeforeProd() {
        return attestationRequiredBeforeProd;
    }

    public List<ThreatScenario> getScenarios() {
        return scenarios;
    }
}
