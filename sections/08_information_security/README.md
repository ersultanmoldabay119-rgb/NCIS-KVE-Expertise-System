# Раздел 8. Требования к информационной безопасности

## 1. Реализованные меры информационной безопасности (по ТЗ)

1. **Классификация объекта информатизации и аттестация:** зафиксированы в `ThreatModel` (`classificationStatus`, `attestationRequiredBeforeProd = true`) — до промышленной эксплуатации проводятся предусмотренные законодательством РК испытания/оценка/аттестация.
2. **Модель угроз и нарушителя (`ThreatModel`):** описаны сценарии угроз `TH-01..TH-04` (кросс-тенантный доступ, злоупотребление привилегиями администратора, компрометация учётной записи, загрузка вредоносных файлов) и контрмеры.
3. **Ролевое разграничение (RBAC) и изоляция данных организаций (`AccessControlService`):** каждая операция проверяется по правам роли и принадлежности ресурса к `organizationId`; попытки кросс-тенантного доступа блокируются (`SecurityException`) и фиксируются в аудите (`ACCESS_DENIED_TENANT_ISOLATION`).
4. **Индивидуальные учётные записи и MFA:** для привилегированных ролей (`OPERATOR_SYSADMIN`, `ORG_ADMIN`, `EXPERT_GROUP_LEAD`, `SIGNATORY_DIRECTOR`, `AUDITOR_CONTROLLER`) обязательна включённая многофакторная аутентификация (`ACCESS_DENIED_MFA`).
5. **Защищённый журнал аудита (`AuditLogService`):** все события просмотра, загрузки, изменения, подписания, отказов доступа и администрирования связываются в криптографическую **хеш-цепочку SHA-256** с проверкой целостности `verifyChainIntegrity()`.
6. **Резервное копирование, восстановление и реагирование на инциденты:** реализованы совместно с `BackupRecoveryService` и `SlaMonitor`.

## 2. Реализация на Java (ООП)

- [`src/kz/nciskve/security/AccessControlService.java`](../../src/kz/nciskve/security/AccessControlService.java)
- [`src/kz/nciskve/security/AuditLogService.java`](../../src/kz/nciskve/security/AuditLogService.java)
- [`src/kz/nciskve/security/ThreatModel.java`](../../src/kz/nciskve/security/ThreatModel.java)
- Тесты: `testTenantIsolationBetweenTwoOrganizations` и `testMfaAndSysadminExpertContentBoundary` в [`AcceptanceTestSuite.java`](../../test/kz/nciskve/AcceptanceTestSuite.java).
