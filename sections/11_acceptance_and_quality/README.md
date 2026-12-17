# Раздел 11. Приёмка и критерии качества

## 1. Чек-лист приёмочных критериев (по ТЗ)

| № | Критерий приёмки ТЗ | Автоматическая проверка в проекте |
|---|---|---|
| 1 | Все функции, обозначенные как обязательные в согласованной матрице требований, реализованы | Покрытие пакетов `core`, `security`, `documents`, `workflow`, `nfr`, `delivery` |
| 2 | Проверена изоляция данных между двумя и более тестовыми организациями | Тест `testTenantIsolationBetweenTwoOrganizations` (`ORG-1` vs `ORG-2`) |
| 3 | Пройден сквозной сценарий от регистрации проекта до подписания тестового заключения | Тест `testEndToEndRemarkEdsAndPortalRetryFlow` и демонстрация `Main` |
| 4 | Интеграция проверена в тестовой среде Портала по предоставленной спецификации | Проверка `PortalIntegrationService` с очередью, квитанцией и ретраем при сбое |
| 5 | Подтверждены журналы аудита, восстановление из резервной копии и корректная обработка ошибок | `AuditLogService.verifyChainIntegrity()` + `BackupRecoveryService.executeRestoreDrill()` |
| 6 | Устранены дефекты критического и высокого уровня, согласован план устранения остальных | 100% успешное прохождение `AcceptanceTestSuite` без критических ошибок |
| 7 | Переданы эксплуатационная документация, исходный код/условия доступа к репозиторию, инструкции и перечень компонентов | Репозиторий GitHub с исходным кодом, `README.md`, `sections/` и `build-and-test.ps1` |

## 2. Реализация на Java (ООП)

- Валидатор критериев приёмки: [`src/kz/nciskve/delivery/AcceptanceCriteriaValidator.java`](../../src/kz/nciskve/delivery/AcceptanceCriteriaValidator.java)
- Комплексный набор приёмочных тестов: [`test/kz/nciskve/AcceptanceTestSuite.java`](../../test/kz/nciskve/AcceptanceTestSuite.java)
