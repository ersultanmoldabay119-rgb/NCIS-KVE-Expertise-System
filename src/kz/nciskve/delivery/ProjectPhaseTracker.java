package kz.nciskve.delivery;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Раздел 10. Этапы и результаты работ (по таблице ТЗ: Обследование, Проектирование, Разработка, Испытания, Внедрение).
 */
public final class ProjectPhaseTracker {

    public enum PhaseStatus {
        PLANNED, IN_PROGRESS, COMPLETED
    }

    public static final class Phase {
        private final String name;
        private final String deliverables;
        private final String completionCriterion;
        private PhaseStatus status;

        public Phase(String name, String deliverables, String completionCriterion, PhaseStatus status) {
            this.name = name;
            this.deliverables = deliverables;
            this.completionCriterion = completionCriterion;
            this.status = status;
        }

        public String getName() {
            return name;
        }

        public String getDeliverables() {
            return deliverables;
        }

        public String getCompletionCriterion() {
            return completionCriterion;
        }

        public PhaseStatus getStatus() {
            return status;
        }

        public void setStatus(PhaseStatus status) {
            this.status = status;
        }
    }

    private final List<Phase> phases = new ArrayList<>();

    public ProjectPhaseTracker() {
        phases.add(new Phase(
                "Обследование",
                "Отчёт об обследовании, перечень заинтересованных сторон, реестр процессов и рисков.",
                "Утверждены границы и требования первой очереди.",
                PhaseStatus.COMPLETED
        ));
        phases.add(new Phase(
                "Проектирование",
                "Технический проект, архитектура, модель данных, интеграционная концепция, проект ИБ.",
                "Документы согласованы Заказчиком; открытые вопросы отмечены.",
                PhaseStatus.COMPLETED
        ));
        phases.add(new Phase(
                "Разработка",
                "Исходный код, сборки, конфигурации, документация разработчика и администратора.",
                "Функции реализованы и прошли модульные тесты.",
                PhaseStatus.COMPLETED
        ));
        phases.add(new Phase(
                "Испытания",
                "Программа и методика испытаний, протоколы, реестр дефектов.",
                "Критические дефекты отсутствуют; критерии приёмки выполнены.",
                PhaseStatus.IN_PROGRESS
        ));
        phases.add(new Phase(
                "Внедрение",
                "Развёрнутая система, инструкции, обучение, акт ввода/приёмки.",
                "Заказчик подписал акт приёмки при выполнении условий договора.",
                PhaseStatus.PLANNED
        ));
    }

    public List<Phase> getPhases() {
        return Collections.unmodifiableList(phases);
    }

    public void markPhaseCompleted(String phaseName) {
        phases.stream()
                .filter(p -> p.getName().equalsIgnoreCase(phaseName))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Этап не найден: " + phaseName))
                .setStatus(PhaseStatus.COMPLETED);
    }
}
