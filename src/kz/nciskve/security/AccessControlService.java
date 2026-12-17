package kz.nciskve.security;

import java.util.Objects;

/**
 * Разделы 4 и 8. Сервис ролевого разграничения доступа (RBAC),
 * обязательной MFA для привилегированных ролей и строгой изоляции данных организаций.
 */
public final class AccessControlService {

    private final AuditLogService auditLog;

    public AccessControlService(AuditLogService auditLog) {
        this.auditLog = Objects.requireNonNull(auditLog, "auditLog");
    }

    /**
     * Проверяет полномочие пользователя, наличие MFA (для привилегированных ролей)
     * и принадлежность ресурса к той же экспертной организации (изоляция тенантов).
     */
    public void authorize(User actor, Permission requiredPermission, String targetOrganizationId, String targetEntity) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(requiredPermission, "requiredPermission");

        // 1. Проверка MFA для привилегированных ролей
        if (actor.getRole().isPrivilegedMfaRequired() && !actor.isMfaEnabled()) {
            auditLog.record(actor, "ACCESS_DENIED_MFA", targetEntity,
                    "Привилегированная роль " + actor.getRole() + " требует MFA");
            throw new SecurityException("Доступ запрещён: для роли '" + actor.getRole().getTitleRu()
                    + "' обязательна многофакторная аутентификация (MFA).");
        }

        // 2. Проверка наличия права в ролевой матрице
        if (!actor.getRole().hasPermission(requiredPermission)) {
            auditLog.record(actor, "ACCESS_DENIED_RBAC", targetEntity,
                    "Отсутствует право " + requiredPermission + " у роли " + actor.getRole());
            throw new SecurityException("Доступ запрещён: роль '" + actor.getRole().getTitleRu()
                    + "' не имеет права " + requiredPermission + ".");
        }

        // 3. Проверка изоляции данных экспертных организаций (multi-tenant isolation)
        if (targetOrganizationId != null) {
            boolean isPlatformRole = actor.getRole() == Role.OPERATOR_SYSADMIN
                    || actor.getRole() == Role.AUDITOR_CONTROLLER;

            // Системный администратор оператора и аудитор НЕ могут изменять экспертное содержание организаций
            if (isPlatformRole && isExpertContentMutation(requiredPermission)) {
                auditLog.record(actor, "ACCESS_DENIED_EXPERT_BOUNDARY", targetEntity,
                        "Запрет изменения экспертного содержания платформенной ролью");
                throw new SecurityException("Доступ запрещён: роль '" + actor.getRole().getTitleRu()
                        + "' не имеет штатного права изменять экспертное содержание.");
            }

            if (!isPlatformRole && !targetOrganizationId.equals(actor.getOrganizationId())) {
                auditLog.record(actor, "ACCESS_DENIED_TENANT_ISOLATION", targetEntity,
                        "Попытка кросс-тенантного доступа к организации " + targetOrganizationId);
                throw new SecurityException("Доступ запрещён: нарушена изоляция данных организации (пользователь из "
                        + actor.getOrganizationId() + ", ресурс принадлежит " + targetOrganizationId + ").");
            }
        }
    }

    private boolean isExpertContentMutation(Permission permission) {
        return permission == Permission.CREATE_REMARK
                || permission == Permission.REVIEW_REMARK_RESPONSE
                || permission == Permission.SIGN_CONCLUSION
                || permission == Permission.ASSIGN_EXPERTS;
    }
}
