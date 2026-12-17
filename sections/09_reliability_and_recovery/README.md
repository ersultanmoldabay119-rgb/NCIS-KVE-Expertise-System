# Раздел 9. Требования к надёжности и восстановлению

## 1. Механизмы отказоустойчивости и аварийного восстановления

| Требование ТЗ | Проектное решение и реализация в Java |
|---|---|
| Определение целевых **RPO** и **RTO** после анализа критичности | Параметризуемые пороги `targetRpoMinutes` (ориентир: 15 мин) и `targetRtoMinutes` (ориентир: 240 мин / 4 часа) в `BackupRecoveryService` |
| Резервирование БД, файлового хранилища, конфигураций и журналов | Снимок `BackupSnapshot` охватывает все 4 компонента и рассчитывает комбинированную контрольную сумму SHA-256 |
| Хранение резервных копий отдельно от основной среды с ограниченным доступом | Атрибут изолированного хранилища `isolatedStorageEndpoint` (например, `s3://kz-isolated-dr-vault/ncis-kve`) |
| Проверка восстановления по утверждённому графику с фиксацией результатов | Метод `executeRestoreDrill(...)` формирует протокол `RestoreDrillReport` с проверкой целостности и соблюдения RTO |
| Документированный план аварийного восстановления и непрерывности (DRP) | Регламент из 6 шагов `getDrpChecklist()` |

## 2. Реализация на Java (ООП)

- Класс: [`src/kz/nciskve/nfr/BackupRecoveryService.java`](../../src/kz/nciskve/nfr/BackupRecoveryService.java)
- Тест: `testSlaBackupRestoreAndAuditIntegrity` в [`AcceptanceTestSuite.java`](../../test/kz/nciskve/AcceptanceTestSuite.java).
