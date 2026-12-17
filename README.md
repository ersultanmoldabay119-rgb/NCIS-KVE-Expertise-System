# НЦИС-КВЭ — Негосударственная цифровая информационная система проведения комплексной вневедомственной экспертизы

Учебный программно-архитектурный проект на **Java (JDK 21)** с применением принципов **ООП** (инкапсуляция, интерфейсы, неизменяемые объекты, ролевая модель доступа RBAC, мультитенантная изоляция, криптографическая целостность SHA-256).

Реализация покрывает **все 13 активных разделов Технического задания (1–11, 13–14)** по модулю **ПМ06 «Разработка и отладка программного кода»** (`Учебная практика: ООП` и `Учебная практика: Программирование на Java`).

---

## Карта соответствия заданий и реализации

| № | Задание (раздел ТЗ) | Предмет | Документация раздела | Реализация на Java (ООП) |
|---|---|---|---|---|
| 1 | 1. Общие сведения | ООП (`ПП 07-26-PO`) | [sections/01_general_info](sections/01_general_info/README.md) | [SystemPassport.java](src/kz/nciskve/core/SystemPassport.java) |
| 2 | 2. Цели и назначение | Java (`ПП 07-27-PO`) | [sections/02_goals_and_purpose](sections/02_goals_and_purpose/README.md) | [SystemGoals.java](src/kz/nciskve/core/SystemGoals.java) |
| 3 | 3. Объект автоматизации и границы Системы | ООП (`ПП 07-26-PO`) | [sections/03_automation_scope](sections/03_automation_scope/README.md) | [AutomationScope.java](src/kz/nciskve/core/AutomationScope.java) |
| 4 | 4. Пользователи и роли | Java (`ПП 07-27-PO`) | [sections/04_users_and_roles](sections/04_users_and_roles/README.md) | [Role.java](src/kz/nciskve/security/Role.java), [Permission.java](src/kz/nciskve/security/Permission.java), [User.java](src/kz/nciskve/security/User.java), [AccessControlService.java](src/kz/nciskve/security/AccessControlService.java) |
| 5 | 5. Функциональные требования (5.1–5.6) | Java (`ПП 07-27-PO`) | [sections/05_functional_requirements](sections/05_functional_requirements/README.md) | [workflow/](src/kz/nciskve/workflow/) (`ProjectCard`, `ExpertCase`, `Remark`, `Conclusion`, `PortalIntegrationService`, `ReportingService`) |
| 6 | 6. Требования к данным и документам | ООП (`ПП 07-26-PO`) | [sections/06_data_and_documents](sections/06_data_and_documents/README.md) | [DataClassification.java](src/kz/nciskve/documents/DataClassification.java), [DocumentVersion.java](src/kz/nciskve/documents/DocumentVersion.java), [DocumentRepository.java](src/kz/nciskve/documents/DocumentRepository.java) |
| 7 | 7. Нефункциональные требования | ООП (`ПП 07-26-PO`) | [sections/07_non_functional_requirements](sections/07_non_functional_requirements/README.md) | [SlaMonitor.java](src/kz/nciskve/nfr/SlaMonitor.java) |
| 8 | 8. Требования к информационной безопасности | Java (`ПП 07-27-PO`) | [sections/08_information_security](sections/08_information_security/README.md) | [AccessControlService.java](src/kz/nciskve/security/AccessControlService.java), [AuditLogService.java](src/kz/nciskve/security/AuditLogService.java), [ThreatModel.java](src/kz/nciskve/security/ThreatModel.java) |
| 9 | 9. Требования к надёжности и восстановлению | ООП (`ПП 07-26-PO`) | [sections/09_reliability_and_recovery](sections/09_reliability_and_recovery/README.md) | [BackupRecoveryService.java](src/kz/nciskve/nfr/BackupRecoveryService.java) |
| 10 | 10. Этапы и результаты работ | Java (`ПП 07-27-PO`) | [sections/10_stages_and_deliverables](sections/10_stages_and_deliverables/README.md) | [ProjectPhaseTracker.java](src/kz/nciskve/delivery/ProjectPhaseTracker.java) |
| 11 | 11. Приёмка и критерии качества | ООП (`ПП 07-26-PO`) | [sections/11_acceptance_and_quality](sections/11_acceptance_and_quality/README.md) | [AcceptanceCriteriaValidator.java](src/kz/nciskve/delivery/AcceptanceCriteriaValidator.java), [AcceptanceTestSuite.java](test/kz/nciskve/AcceptanceTestSuite.java) |
| 13 | 13. Допущения, ограничения и открытые вопросы | ООП (`ПП 07-26-PO`) | [sections/13_assumptions_and_open_questions](sections/13_assumptions_and_open_questions/README.md) | [ProjectAssumptions.java](src/kz/nciskve/core/ProjectAssumptions.java) |
| 14 | 14. Исходные параметры перед утверждением | Java (`ПП 07-27-PO`) | [sections/14_initial_parameters](sections/14_initial_parameters/README.md) | [InitialParametersConfig.java](src/kz/nciskve/core/InitialParametersConfig.java) |

---

## Быстрый запуск сборки и тестов

Требуется **JDK 17+** (проверено на **JDK 21**). Внешние зависимости не требуются.

### Windows (PowerShell)
```powershell
powershell -ExecutionPolicy Bypass -File .\build-and-test.ps1
```

### Linux / macOS
```bash
mkdir -p out
javac -encoding UTF-8 -d out $(find src test -name "*.java")
java -cp out kz.nciskve.AcceptanceTestSuite
java -cp out kz.nciskve.Main
```

---

## Что проверяют тесты (`AcceptanceTestSuite`)

1. Паспорт, цели и границы Системы (разделы 1–3).
2. Строгая изоляция данных между двумя экспертными организациями (разделы 4, 8, 11).
3. Обязательная MFA для привилегированных ролей и запрет изменения экспертных данных системным администратором оператора (разделы 4, 8).
4. Неизменяемость оригиналов файлов, проверка форматов, лимитов размера, SHA-256 и антивирусная фильтрация (разделы 5.1, 6).
5. Запрет назначения эксперта при конфликте интересов или просроченном аттестате (раздел 5.2).
6. Полный сквозной сценарий: регистрация → замечания с неизменяемой историей → повторная проверка по актуальной версии → подписание ЭЦП → очередь Портала с повторной доставкой → обезличенная аналитика Палаты (разделы 5.1–5.6).
7. SLA-мониторинг (99,5%, <3 с, RU/KZ), резервное копирование в изолированное хранилище, тестовое восстановление и целостность хеш-цепочки аудита (разделы 7, 8, 9).
8. Этапы работ, матрица приёмки (7 критериев), открытые вопросы и валидация исходных параметров (разделы 10, 11, 13, 14).
