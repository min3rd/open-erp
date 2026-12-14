package com.vn9melody.openerp.modules.plugin.api;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Type-safe payload keys for the Plugin Manager APIs (DES-03-API section 2).
 * All fields returned under the {@code data} map must use these constants
 * (AGENTS.md: zero hardcoded payload keys).
 */
public enum PluginResponseKey {
    // Shared
    PLUGIN_KEY("plugin_key"),
    TENANT_ID("tenant_id"),
    NAME_KEY("name_key"),
    DESCRIPTION_KEY("description_key"),
    VISIBILITY("visibility"),
    CATALOG_STATUS("catalog_status"),
    DEFAULT_INSTALL("default_install"),
    LOCKED("locked"),
    ENTITLEMENT_PLANS("entitlement_plans"),
    CREATED_AT("created_at"),
    UPDATED_AT("updated_at"),

    // Versions
    VERSION("version"),
    RELEASE_STATUS("release_status"),
    CORE_COMPATIBILITY("core_compatibility"),
    MIGRATION_POLICY("migration_policy"),
    ROLLBACK_STRATEGY("rollback_strategy"),
    DISTRIBUTION_TYPE("distribution_type"),
    IMAGE_REF("image_ref"),
    DIGEST("digest"),
    CHECKSUM("checksum"),
    ARTIFACT_REF("artifact_ref"),

    // Tenant ledger / lifecycle
    STATUS("status"),
    INSTALLED_VERSION("installed_version"),
    LATEST_VERSION("latest_version"),
    TARGET_VERSION("target_version"),
    UPDATE_AVAILABLE("update_available"),
    IS_CUSTOM("is_custom"),
    OWNER_TENANT_ID("owner_tenant_id"),
    FORCE_UNINSTALL("force_uninstall"),
    CONFIRM_TEXT("confirm_text"),
    PUBLISHED_AT("published_at"),
    BLOCK_REASON("block_reason"),
    BLOCKED_AT("blocked_at"),
    SIZE_BYTES("size_bytes"),
    FILE_NAME("file_name"),
    TENANT_IDS("tenant_ids"),
    REQUESTED("requested"),
    SUCCEEDED("succeeded"),
    FAILED("failed"),
    ERRORS("errors"),
    TOTAL("total"),
    STORAGE_SCHEMA("storage_schema"),
    OPERATION_ID("operation_id"),
    STEPS("steps"),
    AFFECTED_TENANTS("affected_tenants"),
    REASON("reason"),
    REMOVAL_PLAN("removal_plan"),

    // UI host
    RENDER_MODE("render_mode"),
    SLOT_CODE("slot_code"),
    CONTRACT_VERSION("contract_version"),
    HOST("host"),
    CONTRIBUTIONS("contributions"),
    SCREENS("screens"),
    SLOTS("slots"),
    ENTRY("entry"),
    ORDER("order"),
    PERMISSION("permission"),
    TITLE_KEY("title_key"),
    ROUTE("route"),
    TAG_NAME("tag_name"),
    EXPOSED_MODULE("exposed_module"),
    PLATFORMS("platforms"),
    READ_ONLY("read_only"),
    ISOLATION("isolation"),
    ICON("icon"),
    CONSTRAINTS("constraints"),
    TABLE_NAME("table"),
    ENTITY_NAME("entity_name"),
    PLUGIN_ID("plugin_id"),
    STORAGE_TYPE("storage_type"),
    SCHEMA_DEFINITION("schema_definition"),

    // Credentials / notifications
    SCOPE("scope"),
    ID("id"),
    REGISTRY_HOST("registry_host"),
    USERNAME("username"),
    NAME("name"),
    LAST_USED_AT("last_used_at"),
    CONNECTED("connected"),
    TEMPLATE_VERSION("template_version"),

    // Runtime session
    TOKEN("token"),
    EXPIRES_IN_SECONDS("expires_in_seconds"),
    CREDENTIAL_ID("credential_id"),

    // Tenant labels (kept in sync with the Json constants below)
    TENANT_SLUG("tenant_slug"),
    TENANT_NAME("tenant_name"),

    // Plugin direct DB contract (Sprint 21 / DES-API-S21-001 section 14.1)
    PURPOSE("purpose"),
    MODE("mode"),
    DATA_ACCESS_MODE("data_access_mode"),
    CREDENTIAL_STATUS("credential_status"),
    SETTINGS_STATUS("settings_status"),
    SCHEMA("schema"),
    ROLE("role"),
    GENERATION("generation"),
    HEALTH("health"),
    ISSUED_AT("issued_at"),
    EXPIRES_AT("expires_at"),
    REVOKED_AT("revoked_at"),
    REVOKE_REASON("revoke_reason"),
    LAST_CHECKED_AT("last_checked_at"),
    LAST_ERROR_CODE("last_error_code"),
    ERROR_CODE("error_code"),
    RETRYABLE("retryable"),
    PREVIOUS_MODE("previous_mode"),
    PREVIOUS_CREDENTIAL_ID("previous_credential_id"),
    UPDATED_BY("updated_by"),
    GRACE_UNTIL("grace_until"),
    CREDENTIAL("credential"),
    CREDENTIALS("credentials"),
    PRIMARY("primary"),
    REPLICA("replica"),
    PORT("port"),
    DATABASE("database"),
    SSLMODE("sslmode"),
    PASSWORD("password"),
    OPTIONS("options"),
    SESSION("session"),
    SEARCH_PATH("search_path"),
    STATEMENT_TIMEOUT_MS("statement_timeout_ms"),
    IDLE_IN_TRANSACTION_TIMEOUT_MS("idle_in_transaction_timeout_ms"),
    LOCK_TIMEOUT_MS("lock_timeout_ms"),
    APPLICATION_NAME("application_name"),
    LIMITS("limits"),
    MAX_POOL_SIZE("max_pool_size"),
    MAX_ROWS("max_rows"),
    READ_AFTER_WRITE_WINDOW_MS("read_after_write_window_ms"),
    TOTAL_ITEMS("total_items"),
    TOTAL_PAGES("total_pages"),
    SUPPORTED("supported"),
    RECEIVED("received"),
    PROVIDER("provider"),
    CHECK("check"),
    MAX_AGE_HOURS("max_age_hours"),
    SETTINGS_DEADLINE("settings_deadline"),
    BACKUP("backup"),
    BACKUP_ID("backup_id"),
    BACKUP_RUN_ID("backup_run_id"),
    BACKUP_STATUS("backup_status"),
    BACKUP_TAKEN_AT("backup_taken_at"),
    TAKEN_AT("taken_at"),
    BACKUP_AGE_HOURS("backup_age_hours"),
    ARTIFACT_SHA256("artifact_sha256"),
    MANIFEST_SHA256("manifest_sha256"),
    ARTIFACT_SIZE_BYTES("artifact_size_bytes"),
    FORMAT("format"),
    COMPRESSION("compression"),
    ENCRYPTION("encryption"),
    KEY_ID("key_id"),
    PUBLIC_KEY("public_key"),
    LOCATION_URI("location_uri"),
    STORAGE("storage"),
    UPLOAD_CREDENTIAL("upload_credential"),
    RETENTION_UNTIL("retention_until"),
    SCHEMA_FINGERPRINT("schema_fingerprint"),
    SCHEMA_FINGERPRINT_BEFORE("schema_fingerprint_before"),
    SCHEMA_FINGERPRINT_AFTER("schema_fingerprint_after"),
    TABLE_COUNT("table_count"),
    DEADLINE_AT("deadline_at"),
    VERIFICATION("verification"),
    VERIFICATION_METHOD("verification_method"),
    VERIFIED_AT("verified_at"),
    TOOL("tool"),
    TOOL_VERSION("tool_version"),
    PG_VERSION("pg_version"),
    RESTORE_RUN_ID("restore_run_id"),
    RESTORE_MODE("restore_mode"),
    RESTORE_STRATEGY("restore_strategy"),
    TARGET_PREPROVISIONED("target_preprovisioned"),
    RESTORE_STATUS("restore_status"),
    RESTORED_AT("restored_at"),
    RESTORE_TEST_STATUS("restore_test_status"),
    TARGET_DATABASE("target_database"),
    TARGET_SCHEMA("target_schema"),
    DECRYPTION_KEY("decryption_key"),
    CREDENTIAL_REISSUED("credential_reissued"),
    PLUGIN_STATUS("plugin_status"),
    REQUESTED_AT("requested_at"),
    FINISHED_AT("finished_at"),
    DB_REACHABLE("db_reachable"),
    POOL_ACTIVE("pool_active"),
    POOL_MAX("pool_max"),
    LAST_QUERY_AT("last_query_at"),
    REPORTED_AT("reported_at"),
    STALE_AFTER("stale_after"),
    STALE("stale"),
    CHECKED_AT("checked_at"),
    LAST_BACKUP_ID("last_backup_id"),
    LAST_BACKUP_AT("last_backup_at"),
    LAST_BACKUP_STATUS("last_backup_status"),
    LAST_RESTORE_DRILL_AT("last_restore_drill_at"),
    RESTORE_DRILL_STATUS("restore_drill_status"),
    OPERATION("operation"),
    TOKEN_HASH("token_hash"),
    STORAGE_ETAG("storage_etag"),
    STORAGE_VERSION_ID("storage_version_id"),
    TTL_SECONDS("ttl_seconds"),
    ISSUED_BY("issued_by"),
    TRACE_ID("trace_id"),
    ATTESTATION_ID("attestation_id"),
    CONNECTION("connection");

    public interface Json {
        String PLUGIN_KEY = "plugin_key";
        String TENANT_ID = "tenant_id";
        String NAME_KEY = "name_key";
        String DESCRIPTION_KEY = "description_key";
        String VISIBILITY = "visibility";
        String CATALOG_STATUS = "catalog_status";
        String DEFAULT_INSTALL = "default_install";
        String LOCKED = "locked";
        String ENTITLEMENT_PLANS = "entitlement_plans";
        String CREATED_AT = "created_at";
        String UPDATED_AT = "updated_at";
        String VERSION = "version";
        String RELEASE_STATUS = "release_status";
        String CORE_COMPATIBILITY = "core_compatibility";
        String MIGRATION_POLICY = "migration_policy";
        String ROLLBACK_STRATEGY = "rollback_strategy";
        String DISTRIBUTION_TYPE = "distribution_type";
        String IMAGE_REF = "image_ref";
        String DIGEST = "digest";
        String CHECKSUM = "checksum";
        String ARTIFACT_REF = "artifact_ref";
        String STATUS = "status";
        String INSTALLED_VERSION = "installed_version";
        String LATEST_VERSION = "latest_version";
        String TARGET_VERSION = "target_version";
        String UPDATE_AVAILABLE = "update_available";
        String IS_CUSTOM = "is_custom";
        String OWNER_TENANT_ID = "owner_tenant_id";
        String FORCE_UNINSTALL = "force_uninstall";
        String CONFIRM_TEXT = "confirm_text";
        String PUBLISHED_AT = "published_at";
        String BLOCK_REASON = "block_reason";
        String BLOCKED_AT = "blocked_at";
        String SIZE_BYTES = "size_bytes";
        String FILE_NAME = "file_name";
        String TENANT_IDS = "tenant_ids";
        String REQUESTED = "requested";
        String SUCCEEDED = "succeeded";
        String FAILED = "failed";
        String ERRORS = "errors";
        String TOTAL = "total";
        String STORAGE_SCHEMA = "storage_schema";
        String OPERATION_ID = "operation_id";
        String STEPS = "steps";
        String AFFECTED_TENANTS = "affected_tenants";
        String REASON = "reason";
        String REMOVAL_PLAN = "removal_plan";
        String RENDER_MODE = "render_mode";
        String SLOT_CODE = "slot_code";
        String CONTRACT_VERSION = "contract_version";
        String HOST = "host";
        String CONTRIBUTIONS = "contributions";
        String SCREENS = "screens";
        String SLOTS = "slots";
        String ENTRY = "entry";
        String ORDER = "order";
        String PERMISSION = "permission";
        String TITLE_KEY = "title_key";
        String ROUTE = "route";
        String TAG_NAME = "tag_name";
        String EXPOSED_MODULE = "exposed_module";
        String PLATFORMS = "platforms";
        String READ_ONLY = "read_only";
        String ISOLATION = "isolation";
        String ICON = "icon";
        String CONSTRAINTS = "constraints";
        String TABLE_NAME = "table";
        String ENTITY_NAME = "entity_name";
        String PLUGIN_ID = "plugin_id";
        String STORAGE_TYPE = "storage_type";
        String SCHEMA_DEFINITION = "schema_definition";
        String SCOPE = "scope";
        String ID = "id";
        String REGISTRY_HOST = "registry_host";
        String USERNAME = "username";
        String NAME = "name";
        String LAST_USED_AT = "last_used_at";
        String CONNECTED = "connected";
        String TEMPLATE_VERSION = "template_version";
        String TOKEN = "token";
        String EXPIRES_IN_SECONDS = "expires_in_seconds";
        String CREDENTIAL_ID = "credential_id";
        String TENANT_SLUG = "tenant_slug";
        String TENANT_NAME = "tenant_name";
        String LAST_ERROR_CODE = "last_error_code";
        // Plugin direct DB contract (Sprint 21 / DES-API-S21-001 section 14.1)
        String PURPOSE = "purpose";
        String MODE = "mode";
        String DATA_ACCESS_MODE = "data_access_mode";
        String CREDENTIAL_STATUS = "credential_status";
        String SETTINGS_STATUS = "settings_status";
        String SCHEMA = "schema";
        String ROLE = "role";
        String GENERATION = "generation";
        String HEALTH = "health";
        String ISSUED_AT = "issued_at";
        String EXPIRES_AT = "expires_at";
        String REVOKED_AT = "revoked_at";
        String REVOKE_REASON = "revoke_reason";
        String LAST_CHECKED_AT = "last_checked_at";
        String ERROR_CODE = "error_code";
        String RETRYABLE = "retryable";
        String PREVIOUS_MODE = "previous_mode";
        String PREVIOUS_CREDENTIAL_ID = "previous_credential_id";
        String UPDATED_BY = "updated_by";
        String GRACE_UNTIL = "grace_until";
        String CREDENTIAL = "credential";
        String CREDENTIALS = "credentials";
        String PRIMARY = "primary";
        String REPLICA = "replica";
        String PORT = "port";
        String DATABASE = "database";
        String SSLMODE = "sslmode";
        String PASSWORD = "password";
        String OPTIONS = "options";
        String SESSION = "session";
        String SEARCH_PATH = "search_path";
        String STATEMENT_TIMEOUT_MS = "statement_timeout_ms";
        String IDLE_IN_TRANSACTION_TIMEOUT_MS = "idle_in_transaction_timeout_ms";
        String LOCK_TIMEOUT_MS = "lock_timeout_ms";
        String APPLICATION_NAME = "application_name";
        String LIMITS = "limits";
        String MAX_POOL_SIZE = "max_pool_size";
        String MAX_ROWS = "max_rows";
        String READ_AFTER_WRITE_WINDOW_MS = "read_after_write_window_ms";
        String TOTAL_ITEMS = "total_items";
        String TOTAL_PAGES = "total_pages";
        String SUPPORTED = "supported";
        String RECEIVED = "received";
        String PROVIDER = "provider";
        String CHECK = "check";
        String MAX_AGE_HOURS = "max_age_hours";
        String SETTINGS_DEADLINE = "settings_deadline";
        String BACKUP = "backup";
        String BACKUP_ID = "backup_id";
        String BACKUP_RUN_ID = "backup_run_id";
        String BACKUP_STATUS = "backup_status";
        String BACKUP_TAKEN_AT = "backup_taken_at";
        String TAKEN_AT = "taken_at";
        String BACKUP_AGE_HOURS = "backup_age_hours";
        String ARTIFACT_SHA256 = "artifact_sha256";
        String MANIFEST_SHA256 = "manifest_sha256";
        String ARTIFACT_SIZE_BYTES = "artifact_size_bytes";
        String FORMAT = "format";
        String COMPRESSION = "compression";
        String ENCRYPTION = "encryption";
        String KEY_ID = "key_id";
        String PUBLIC_KEY = "public_key";
        String LOCATION_URI = "location_uri";
        String STORAGE = "storage";
        String UPLOAD_CREDENTIAL = "upload_credential";
        String RETENTION_UNTIL = "retention_until";
        String SCHEMA_FINGERPRINT = "schema_fingerprint";
        String SCHEMA_FINGERPRINT_BEFORE = "schema_fingerprint_before";
        String SCHEMA_FINGERPRINT_AFTER = "schema_fingerprint_after";
        String TABLE_COUNT = "table_count";
        String DEADLINE_AT = "deadline_at";
        String VERIFICATION = "verification";
        String VERIFICATION_METHOD = "verification_method";
        String VERIFIED_AT = "verified_at";
        String TOOL = "tool";
        String TOOL_VERSION = "tool_version";
        String PG_VERSION = "pg_version";
        String RESTORE_RUN_ID = "restore_run_id";
        String RESTORE_MODE = "restore_mode";
        String RESTORE_STRATEGY = "restore_strategy";
        String TARGET_PREPROVISIONED = "target_preprovisioned";
        String RESTORE_STATUS = "restore_status";
        String RESTORED_AT = "restored_at";
        String RESTORE_TEST_STATUS = "restore_test_status";
        String TARGET_DATABASE = "target_database";
        String TARGET_SCHEMA = "target_schema";
        String DECRYPTION_KEY = "decryption_key";
        String CREDENTIAL_REISSUED = "credential_reissued";
        String PLUGIN_STATUS = "plugin_status";
        String REQUESTED_AT = "requested_at";
        String FINISHED_AT = "finished_at";
        String DB_REACHABLE = "db_reachable";
        String POOL_ACTIVE = "pool_active";
        String POOL_MAX = "pool_max";
        String LAST_QUERY_AT = "last_query_at";
        String REPORTED_AT = "reported_at";
        String STALE_AFTER = "stale_after";
        String STALE = "stale";
        String CHECKED_AT = "checked_at";
        String LAST_BACKUP_ID = "last_backup_id";
        String LAST_BACKUP_AT = "last_backup_at";
        String LAST_BACKUP_STATUS = "last_backup_status";
        String LAST_RESTORE_DRILL_AT = "last_restore_drill_at";
        String RESTORE_DRILL_STATUS = "restore_drill_status";
        String OPERATION = "operation";
        String TOKEN_HASH = "token_hash";
        String STORAGE_ETAG = "storage_etag";
        String STORAGE_VERSION_ID = "storage_version_id";
        String TTL_SECONDS = "ttl_seconds";
        String ISSUED_BY = "issued_by";
        String TRACE_ID = "trace_id";
        String ATTESTATION_ID = "attestation_id";
        String CONNECTION = "connection";
    }

    private final String key;

    PluginResponseKey(String key) {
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
