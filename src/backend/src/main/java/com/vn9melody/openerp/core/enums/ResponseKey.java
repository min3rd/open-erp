package com.vn9melody.openerp.core.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum ResponseKey {
    // Identity & User
    USER_ID("user_id"),
    EMAIL("email"),
    FULL_NAME("full_name"),
    PHONE("phone"),
    STATUS("status"),
    SORT_ORDER("sort_order"),
    SORT("sort"),
    DIRECTION("direction"),

    // Tenant & Workspace
    IS_DEFAULT("is_default"),

    // Validation, Rate Limit & Availability
    FIELD("field"),
    SLUG("slug"),
    LOCKED_SECONDS("locked_seconds"),
    RETRY_AFTER("retry_after"),

    // Reference Entity & Data Permission Engine (FEAT-17, TASK-284)
    ID("id"),
    TITLE("title"),
    BRANCH_ID("branch_id"),
    BRANCH_NAME("branch_name"),
    DEPARTMENT_ID("department_id"),
    DEPARTMENT_NAME("department_name"),
    ASSIGNEE_ID("assignee_id"),

    // IAM Enforcement & Quota params
    PERMISSION("permission"),
    REQUIRED_PERMISSION("required_permission"),
    QUOTA("quota"),
    CURRENT("current"),
    RESOURCE("resource"),

    // IAM/Organization audit details (TASK-267/291)
    CODE("code"),
    NAME("name"),
    DESCRIPTION("description"),
    ROLE_ID("role_id"),
    ROLE_CODE("role_code"),
    ROLE_IDS("role_ids"),
    USER_IDS("user_ids"),
    PERMISSION_IDS("permission_ids"),
    ASSIGNED_USERS_COUNT("assigned_users_count"),
    ASSIGNED_ROLES_COUNT("assigned_roles_count"),
    UPDATED_COUNT("updated_count"),

    // Plugin allowlist (TASK-270 / BUG-53)
    PLUGIN("plugin"),
    ALLOWED_PLUGINS("allowed_plugins"),
    ACTION("action"),
    ADDRESS("address"),
    ASSIGNED_AT("assigned_at"),
    ASSIGNMENTS("assignments"),
    BRANCH_CODE("branch_code"),
    CAN_MANAGE("can_manage"),
    CHILDREN("children"),
    CREATE_SCOPE("create_scope"),
    DELETE_SCOPE("delete_scope"),
    DESCRIPTION_KEY("description_key"),
    DIRECT_MANAGER_NAME("direct_manager_name"),
    DIRECT_MANAGER_USER_ID("direct_manager_user_id"),
    DOMAIN("domain"),
    ENTITY_CLASS("entity_class"),
    EXPORT_SCOPE("export_scope"),
    IS_PRIMARY("is_primary"),
    IS_SYSTEM("is_system"),
    ITEMS("items"),
    JOINED_AT("joined_at"),
    MANAGER_NAME("manager_name"),
    MANAGER_USER_ID("manager_user_id"),
    NEW_PARENT_ID("new_parent_id"),
    OPERATION("operation"),
    PARENT_ID("parent_id"),
    POLICIES("policies"),
    READ_SCOPE("read_scope"),
    REASSIGN_MEMBERS_TO("reassign_members_to"),
    SCOPE("scope"),
    SCOPE_FIELDS("scope_fields"),
    SHARE_SCOPE("share_scope"),
    SUPPORTS_ASSIGNEE("supports_assignee"),
    TABLE_NAME("table_name"),
    TOTAL_PERMISSIONS_GRANTED("total_permissions_granted"),
    UPDATE_SCOPE("update_scope"),
    USER_EMAIL("user_email"),
    USER_FULL_NAME("user_full_name"),

    // Sprint 20 / DES-API-S20-001: deployment setup/context
    MODE("mode"),
    STATE("state"),
    INSTALLED("installed"),
    FIRST_RUN_COMPLETED("first_run_completed"),
    COMPANY_NAME("company_name"),
    COMPANY_SLUG("company_slug"),
    ADMIN_EMAIL("admin_email"),
    ADMIN_EMAIL_MASKED("admin_email_masked"),
    ADMIN_USER_ID("admin_user_id"),
    TENANT_ID("tenant_id"),
    TENANT_SLUG("tenant_slug"),
    NEXT_ACTION("next_action"),
    ALREADY_COMPLETED("already_completed"),
    PLUGINS_PENDING("plugins_pending"),
    PLUGINS("plugins"),
    TOTAL("total"),
    ACTIVE("active"),
    PENDING("pending"),
    FAILED("failed"),
    PLUGIN_KEY("plugin_key"),
    PLUGIN_VERSION("plugin_version"),
    PLUGIN_STATUS("plugin_status"),
    PLUGIN_HEALTH("plugin_health"),
    PLUGIN_SCOPE("plugin_scope"),
    ENTITIES_COUNT("entities_count"),
    MIGRATIONS_APPLIED("migrations_applied"),
    LAST_ERROR_CODE("last_error_code"),
    INSTALLED_AT("installed_at"),
    MIN("min"),
    MAX("max"),
    FAILED_PLUGINS("failed_plugins"),
    SUPPORT_MODE("support_mode"),
    SUPPORT_MODE_ENABLED("support_mode_enabled"),
    SUPPORT_SESSION_ID("support_session_id"),
    SUPPORT_SESSION_STATE("support_session_state"),
    ENABLED_BY("enabled_by"),
    REASON("reason"),
    EXPIRES_AT("expires_at"),
    SINGLE_COMPANY("single_company"),
    REGISTRATION_ENABLED("registration_enabled"),
    SHOW_TENANT_SWITCHER("show_tenant_switcher"),
    PLATFORM_PORTAL_ENABLED("platform_portal_enabled"),
    PRODUCT_NAME("product_name"),
    TLS_MODE("tls_mode"),
    TLS_DOMAIN("tls_domain"),
    TLS_EXPIRES_AT("tls_expires_at"),
    APP_VERSION("app_version"),
    BUNDLE_VERSION("bundle_version"),
    BUNDLE_DIGEST("bundle_digest"),
    SCHEMA_VERSION("schema_version"),
    FLYWAY_MAX_VERSION("flyway_max_version"),
    RETRY_AFTER_SECONDS("retry_after_seconds"),
    RUN_ID("run_id"),
    RUN_TYPE("run_type"),
    RUN_KIND("run_kind"),
    RUN_STATUS("run_status"),
    ARCHIVE_PATH("archive_path"),
    ARCHIVE_SHA256("archive_sha256"),
    ARCHIVE_SIZE_BYTES("archive_size_bytes"),
    FROM_VERSION("from_version"),
    TO_VERSION("to_version"),
    BACKUP_RUN_ID("backup_run_id"),
    INCIDENT_PATH("incident_path"),
    AUDIT_REF("audit_ref"),

    // Sprint 22 / DES-API-S22-001 §8.2: Module Registry, UI manifest & public session
    MODULE_KEY("module_key"),
    MODULE("module"),
    MODULES("modules"),
    NAME_KEY("name_key"),
    VERSION("version"),
    ENABLED("enabled"),
    DEFAULT_ENABLED("default_enabled"),
    DEPENDENCIES("dependencies"),
    DEPENDENTS("dependents"),
    PLATFORMS("platforms"),
    ORDER("order"),
    CAN_ENABLE("can_enable"),
    CAN_DISABLE("can_disable"),
    ROW_VERSION("row_version"),
    EXPECTED_VERSION("expected_version"),
    CURRENT_VERSION("current_version"),
    PREVIOUS_STATUS("previous_status"),
    NEW_STATUS("new_status"),
    MISSING("missing"),
    CONTRACT_VERSION("contract_version"),
    SCREENS("screens"),
    SLOTS("slots"),
    SLOT_CODE("slot_code"),
    HOST("host"),
    CONTRIBUTIONS("contributions"),
    CONTRIBUTION_ID("contribution_id"),
    ENTRY("entry"),
    TAG_NAME("tag_name"),
    TITLE_KEY("title_key"),
    RENDER_MODE("render_mode"),
    READ_ONLY("read_only"),
    ISOLATION("isolation"),
    TOKEN("token"),
    TOKEN_TYPE("token_type"),
    EXPIRES_IN_SECONDS("expires_in_seconds"),
    SCOPE_REF("scope_ref"),
    UPDATED_AT("updated_at"),
    FORM_SLUG("form_slug"),
    DEVICE_CODE("device_code"),
    DEVICE_TOKEN("device_token"),
    ALLOWED("allowed"),
    ROUTE("route"),
    TYPE("type"),
    ICON("icon"),
    ITEM_ID("itemId");

    /**
     * Compile-time JSON names for Jackson annotations: {@code @JsonProperty} requires
     * constant expressions, which enum constants are not. Values mirror the enum
     * constants 1:1 (guarded by a unit test).
     */
    public interface Json {
        String ACTION = "action";
        String ADDRESS = "address";
        String ASSIGNED_AT = "assigned_at";
        String ASSIGNED_ROLES_COUNT = "assigned_roles_count";
        String ASSIGNED_USERS_COUNT = "assigned_users_count";
        String ASSIGNMENTS = "assignments";
        String BRANCH_CODE = "branch_code";
        String BRANCH_ID = "branch_id";
        String BRANCH_NAME = "branch_name";
        String CAN_MANAGE = "can_manage";
        String CHILDREN = "children";
        String CODE = "code";
        String CREATE_SCOPE = "create_scope";
        String DELETE_SCOPE = "delete_scope";
        String DEPARTMENT_ID = "department_id";
        String DEPARTMENT_NAME = "department_name";
        String DESCRIPTION = "description";
        String DESCRIPTION_KEY = "description_key";
        String DIRECT_MANAGER_NAME = "direct_manager_name";
        String DIRECT_MANAGER_USER_ID = "direct_manager_user_id";
        String DOMAIN = "domain";
        String EMAIL = "email";
        String ENTITY_CLASS = "entity_class";
        String EXPORT_SCOPE = "export_scope";
        String FULL_NAME = "full_name";
        String ID = "id";
        String IS_DEFAULT = "is_default";
        String IS_PRIMARY = "is_primary";
        String IS_SYSTEM = "is_system";
        String ITEMS = "items";
        String JOINED_AT = "joined_at";
        String MANAGER_NAME = "manager_name";
        String MANAGER_USER_ID = "manager_user_id";
        String NAME = "name";
        String NEW_PARENT_ID = "new_parent_id";
        String OPERATION = "operation";
        String PARENT_ID = "parent_id";
        String PERMISSION = "permission";
        String PERMISSION_IDS = "permission_ids";
        String PHONE = "phone";
        String PLUGIN = "plugin";
        String POLICIES = "policies";
        String READ_SCOPE = "read_scope";
        String REASSIGN_MEMBERS_TO = "reassign_members_to";
        String RESOURCE = "resource";
        String ROLE_ID = "role_id";
        String ROLE_CODE = "role_code";
        String ROLE_IDS = "role_ids";
        String SCOPE = "scope";
        String SCOPE_FIELDS = "scope_fields";
        String SHARE_SCOPE = "share_scope";
        String STATUS = "status";
        String SORT_ORDER = "sort_order";
        String SORT = "sort";
        String DIRECTION = "direction";
        String SUPPORTS_ASSIGNEE = "supports_assignee";
        String TABLE_NAME = "table_name";
        String TITLE = "title";
        String TOTAL_PERMISSIONS_GRANTED = "total_permissions_granted";
        String UPDATED_COUNT = "updated_count";
        String UPDATE_SCOPE = "update_scope";
        String USER_EMAIL = "user_email";
        String USER_FULL_NAME = "user_full_name";
        String USER_ID = "user_id";
        String USER_IDS = "user_ids";
        // Sprint 20 deployment/setup/diagnostics keys.
        String MODE = "mode";
        String STATE = "state";
        String INSTALLED = "installed";
        String FIRST_RUN_COMPLETED = "first_run_completed";
        String COMPANY_NAME = "company_name";
        String COMPANY_SLUG = "company_slug";
        String ADMIN_EMAIL = "admin_email";
        String ADMIN_EMAIL_MASKED = "admin_email_masked";
        String ADMIN_USER_ID = "admin_user_id";
        String TENANT_ID = "tenant_id";
        String TENANT_SLUG = "tenant_slug";
        String NEXT_ACTION = "next_action";
        String ALREADY_COMPLETED = "already_completed";
        String PLUGINS_PENDING = "plugins_pending";
        String PLUGINS = "plugins";
        String TOTAL = "total";
        String ACTIVE = "active";
        String PENDING = "pending";
        String FAILED = "failed";
        String PLUGIN_KEY = "plugin_key";
        String PLUGIN_VERSION = "plugin_version";
        String PLUGIN_STATUS = "plugin_status";
        String PLUGIN_HEALTH = "plugin_health";
        String PLUGIN_SCOPE = "plugin_scope";
        String ENTITIES_COUNT = "entities_count";
        String MIGRATIONS_APPLIED = "migrations_applied";
        String LAST_ERROR_CODE = "last_error_code";
        String INSTALLED_AT = "installed_at";
        String MIN = "min";
        String MAX = "max";
        String FAILED_PLUGINS = "failed_plugins";
        String SUPPORT_MODE = "support_mode";
        String SUPPORT_MODE_ENABLED = "support_mode_enabled";
        String SUPPORT_SESSION_ID = "support_session_id";
        String SUPPORT_SESSION_STATE = "support_session_state";
        String ENABLED_BY = "enabled_by";
        String REASON = "reason";
        String EXPIRES_AT = "expires_at";
        String SINGLE_COMPANY = "single_company";
        String REGISTRATION_ENABLED = "registration_enabled";
        String SHOW_TENANT_SWITCHER = "show_tenant_switcher";
        String PLATFORM_PORTAL_ENABLED = "platform_portal_enabled";
        String PRODUCT_NAME = "product_name";
        String TLS_MODE = "tls_mode";
        String TLS_DOMAIN = "tls_domain";
        String TLS_EXPIRES_AT = "tls_expires_at";
        String APP_VERSION = "app_version";
        String BUNDLE_VERSION = "bundle_version";
        String BUNDLE_DIGEST = "bundle_digest";
        String SCHEMA_VERSION = "schema_version";
        String FLYWAY_MAX_VERSION = "flyway_max_version";
        String RETRY_AFTER_SECONDS = "retry_after_seconds";
        String RUN_ID = "run_id";
        String RUN_TYPE = "run_type";
        String RUN_KIND = "run_kind";
        String RUN_STATUS = "run_status";
        String ARCHIVE_PATH = "archive_path";
        String ARCHIVE_SHA256 = "archive_sha256";
        String ARCHIVE_SIZE_BYTES = "archive_size_bytes";
        String FROM_VERSION = "from_version";
        String TO_VERSION = "to_version";
        String BACKUP_RUN_ID = "backup_run_id";
        String INCIDENT_PATH = "incident_path";
        String AUDIT_REF = "audit_ref";
        // Sprint 22 / DES-API-S22-001 §8.2: Module Registry, UI manifest & public session.
        String MODULE_KEY = "module_key";
        String MODULE = "module";
        String MODULES = "modules";
        String NAME_KEY = "name_key";
        String VERSION = "version";
        String ENABLED = "enabled";
        String DEFAULT_ENABLED = "default_enabled";
        String DEPENDENCIES = "dependencies";
        String DEPENDENTS = "dependents";
        String PLATFORMS = "platforms";
        String ORDER = "order";
        String CAN_ENABLE = "can_enable";
        String CAN_DISABLE = "can_disable";
        String ROW_VERSION = "row_version";
        String EXPECTED_VERSION = "expected_version";
        String CURRENT_VERSION = "current_version";
        String PREVIOUS_STATUS = "previous_status";
        String NEW_STATUS = "new_status";
        String MISSING = "missing";
        String CONTRACT_VERSION = "contract_version";
        String SCREENS = "screens";
        String SLOTS = "slots";
        String SLOT_CODE = "slot_code";
        String HOST = "host";
        String CONTRIBUTIONS = "contributions";
        String CONTRIBUTION_ID = "contribution_id";
        String ENTRY = "entry";
        String TAG_NAME = "tag_name";
        String TITLE_KEY = "title_key";
        String RENDER_MODE = "render_mode";
        String READ_ONLY = "read_only";
        String ISOLATION = "isolation";
        String TOKEN = "token";
        String TOKEN_TYPE = "token_type";
        String EXPIRES_IN_SECONDS = "expires_in_seconds";
        String SCOPE_REF = "scope_ref";
        String UPDATED_AT = "updated_at";
        String FORM_SLUG = "form_slug";
        String DEVICE_CODE = "device_code";
        String DEVICE_TOKEN = "device_token";
        String ALLOWED = "allowed";
        String ROUTE = "route";
        String TYPE = "type";
        String ICON = "icon";
        String ITEM_ID = "itemId";
    }

    private final String key;

    ResponseKey(String key) {
        this.key = key;
    }

    @JsonValue
    public String getKey() {
        return key;
    }

    @Override
    public String toString() {
        return key;
    }
}
