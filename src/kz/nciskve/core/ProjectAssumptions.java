package kz.nciskve.core;

import java.util.List;

/**
 * Раздел 13. Допущения, ограничения и открытые вопросы.
 */
public final class ProjectAssumptions {

    public enum Status {
        OPEN("Открыт"),
        PENDING_CUSTOMER("Ожидает решения Заказчика"),
        PENDING_REGULATOR("Ожидает официальных ТУ / консультации");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public record OpenQuestion(String id, String category, String description, Status status, String owner) {}

    private final List<OpenQuestion> questions;

    public ProjectAssumptions(List<OpenQuestion> questions) {
        this.questions = List.copyOf(questions);
    }

    public static ProjectAssumptions createDefault() {
        return new ProjectAssumptions(List.of(
                new OpenQuestion(
                        "OQ-01",
                        "Интеграция",
                        "Официальные API, форматы и технические условия государственного Портала на дату подготовки ТЗ не приложены",
                        Status.PENDING_REGULATOR,
                        "Заказчик / Уполномоченный орган"
                ),
                new OpenQuestion(
                        "OQ-02",
                        "Правовая модель",
                        "Правовая модель оператора и права на программный код/данные подлежат утверждению",
                        Status.PENDING_CUSTOMER,
                        "Палата экспертных организаций (СРО)"
                ),
                new OpenQuestion(
                        "OQ-03",
                        "Информационная безопасность",
                        "Точные требования по ИБ, категория/класс системы, обязательность аттестации и место размещения определяются после классификации и консультаций с уполномоченными субъектами",
                        Status.PENDING_REGULATOR,
                        "Подразделение ИБ / Заказчик"
                ),
                new OpenQuestion(
                        "OQ-04",
                        "Нагрузочный профиль",
                        "Количество организаций, пользователей, проектов в год, средний/максимальный размер файла и пиковая нагрузка должны быть заполнены Заказчиком",
                        Status.PENDING_CUSTOMER,
                        "Заказчик"
                ),
                new OpenQuestion(
                        "OQ-05",
                        "Сроки, бюджет и SLA",
                        "Точные сроки, бюджет и SLA определяются после обследования и закупочной процедуры",
                        Status.OPEN,
                        "Заказчик / Подрядчик"
                )
        ));
    }

    public List<OpenQuestion> getQuestions() {
        return questions;
    }

    public long countUnresolved() {
        return questions.size();
    }
}
