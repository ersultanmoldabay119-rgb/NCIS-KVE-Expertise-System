package kz.nciskve.security;

import java.util.EnumSet;
import java.util.Set;

/**
 * Раздел 4. Пользователи и роли НЦИС-КВЭ.
 * Полное соответствие таблице ролей и полномочий из ТЗ.
 */
public enum Role {

    OPERATOR_SYSADMIN(
            "Системный администратор оператора",
            "Управление техническими настройками, доступностью и учётными записями; без штатного права менять экспертное содержание.",
            true,
            EnumSet.of(
                    Permission.MANAGE_PLATFORM_SETTINGS,
                    Permission.MANAGE_ALL_ACCOUNTS,
                    Permission.VIEW_AUDIT_LOGS,
                    Permission.VIEW_AGGREGATED_ANALYTICS,
                    Permission.SYNC_PORTAL
            )
    ),

    ORG_ADMIN(
            "Администратор экспертной организации",
            "Управление сотрудниками своей организации, ролями, реквизитами и настройками в пределах разрешённых функций.",
            true,
            EnumSet.of(
                    Permission.MANAGE_ORG_USERS,
                    Permission.MANAGE_ORG_SETTINGS,
                    Permission.REGISTER_PROJECT,
                    Permission.VIEW_AUDIT_LOGS
            )
    ),

    EXPERT_GROUP_LEAD(
            "Руководитель экспертной группы",
            "Назначение экспертов, распределение разделов, контроль сроков и свод результатов.",
            true,
            EnumSet.of(
                    Permission.REGISTER_PROJECT,
                    Permission.ASSIGN_EXPERTS,
                    Permission.VIEW_ASSIGNED_MATERIALS,
                    Permission.REVIEW_REMARK_RESPONSE,
                    Permission.SYNC_PORTAL
            )
    ),

    SECTION_EXPERT(
            "Эксперт по разделу",
            "Просмотр назначенных материалов, формирование замечаний, проверка ответов, подготовка экспертного результата.",
            false,
            EnumSet.of(
                    Permission.VIEW_ASSIGNED_MATERIALS,
                    Permission.CREATE_REMARK,
                    Permission.REVIEW_REMARK_RESPONSE
            )
    ),

    SIGNATORY_DIRECTOR(
            "Подписант / руководитель организации",
            "Проверка итогового пакета и подписание документов при наличии полномочий.",
            true,
            EnumSet.of(
                    Permission.VIEW_ASSIGNED_MATERIALS,
                    Permission.SIGN_CONCLUSION,
                    Permission.VIEW_AUDIT_LOGS,
                    Permission.SYNC_PORTAL
            )
    ),

    CUSTOMER_DESIGNER(
            "Заказчик / проектировщик",
            "Подача материалов, получение замечаний, загрузка ответов и новых версий.",
            false,
            EnumSet.of(
                    Permission.REGISTER_PROJECT,
                    Permission.SUBMIT_MATERIALS,
                    Permission.VIEW_ASSIGNED_MATERIALS,
                    Permission.RESPOND_TO_REMARK
            )
    ),

    AUDITOR_CONTROLLER(
            "Аудитор / контролёр",
            "Просмотр разрешённых журналов и статусов без изменения экспертных данных.",
            true,
            EnumSet.of(
                    Permission.VIEW_AUDIT_LOGS,
                    Permission.VIEW_AGGREGATED_ANALYTICS
            )
    );

    private final String titleRu;
    private final String authoritiesDescription;
    private final boolean privilegedMfaRequired;
    private final Set<Permission> permissions;

    Role(String titleRu, String authoritiesDescription, boolean privilegedMfaRequired, Set<Permission> permissions) {
        this.titleRu = titleRu;
        this.authoritiesDescription = authoritiesDescription;
        this.privilegedMfaRequired = privilegedMfaRequired;
        this.permissions = Set.copyOf(permissions);
    }

    public String getTitleRu() {
        return titleRu;
    }

    public String getAuthoritiesDescription() {
        return authoritiesDescription;
    }

    public boolean isPrivilegedMfaRequired() {
        return privilegedMfaRequired;
    }

    public boolean hasPermission(Permission permission) {
        return permissions.contains(permission);
    }

    public Set<Permission> getPermissions() {
        return permissions;
    }
}
