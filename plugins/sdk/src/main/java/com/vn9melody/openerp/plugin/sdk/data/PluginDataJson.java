package com.vn9melody.openerp.plugin.sdk.data;

/**
 * Wire field names of the plugin DB connection contract
 * (DES-API-S21-001 sections 4.2 and 14.2). Kept in one place so the SDK DTOs
 * never drift from the Core payload.
 */
final class PluginDataJson {

    static final String CONTRACT_VERSION = "contract_version";
    static final String CREDENTIAL_ID = "credential_id";
    static final String TENANT_ID = "tenant_id";
    static final String PLUGIN_KEY = "plugin_key";
    static final String SCHEMA = "schema";
    static final String ROLE = "role";
    static final String GENERATION = "generation";
    static final String SETTINGS_STATUS = "settings_status";
    static final String EXPIRES_AT = "expires_at";
    static final String PRIMARY = "primary";
    static final String REPLICA = "replica";
    static final String SESSION = "session";
    static final String LIMITS = "limits";
    static final String HOST = "host";
    static final String PORT = "port";
    static final String DATABASE = "database";
    static final String SSLMODE = "sslmode";
    static final String USERNAME = "username";
    static final String PASSWORD = "password";
    static final String OPTIONS = "options";
    static final String SEARCH_PATH = "search_path";
    static final String STATEMENT_TIMEOUT_MS = "statement_timeout_ms";
    static final String IDLE_IN_TRANSACTION_TIMEOUT_MS = "idle_in_transaction_timeout_ms";
    static final String LOCK_TIMEOUT_MS = "lock_timeout_ms";
    static final String APPLICATION_NAME = "application_name";
    static final String MAX_POOL_SIZE = "max_pool_size";
    static final String MAX_ROWS = "max_rows";
    static final String READ_AFTER_WRITE_WINDOW_MS = "read_after_write_window_ms";
    static final String STATUS = "status";
    static final String REPORTED_AT = "reported_at";
    static final String STALE_AFTER = "stale_after";
    static final String STALE = "stale";
    static final String PURPOSE = "purpose";
    static final String SUCCESS = "success";
    static final String CODE = "code";
    static final String MESSAGE = "message";
    static final String PARAMS = "params";
    static final String DATA = "data";

    // Health report fields (DES-API-S21-001 section 12.1)
    static final String MODE = "mode";
    static final String DB_REACHABLE = "db_reachable";
    static final String POOL_ACTIVE = "pool_active";
    static final String POOL_MAX = "pool_max";
    static final String LAST_QUERY_AT = "last_query_at";
    static final String LAST_ERROR_CODE = "last_error_code";
    static final String LAST_BACKUP_ID = "last_backup_id";
    static final String LAST_BACKUP_AT = "last_backup_at";
    static final String LAST_BACKUP_STATUS = "last_backup_status";
    static final String BACKUP_AGE_HOURS = "backup_age_hours";
    static final String LAST_RESTORE_DRILL_AT = "last_restore_drill_at";
    static final String RESTORE_DRILL_STATUS = "restore_drill_status";
    static final String SCHEMA_FINGERPRINT = "schema_fingerprint";
    static final String CHECKED_AT = "checked_at";

    // Backup run / proof / manifest fields (DES-API-S21-001 section 10)
    static final String REASON = "reason";
    static final String BACKUP_RUN_ID = "backup_run_id";
    static final String BACKUP_ID = "backup_id";
    static final String SCOPE = "scope";
    static final String FORMAT = "format";
    static final String COMPRESSION = "compression";
    static final String ENCRYPTION = "encryption";
    static final String KEY_ID = "key_id";
    static final String PUBLIC_KEY = "public_key";
    static final String CONNECTION = "connection";
    static final String STORAGE = "storage";
    static final String PROVIDER = "provider";
    static final String LOCATION_URI = "location_uri";
    static final String UPLOAD_CREDENTIAL = "upload_credential";
    static final String DEADLINE_AT = "deadline_at";
    static final String RETENTION_UNTIL = "retention_until";
    static final String ARTIFACT_SHA256 = "artifact_sha256";
    static final String MANIFEST_SHA256 = "manifest_sha256";
    static final String ARTIFACT_SIZE_BYTES = "artifact_size_bytes";
    static final String TAKEN_AT = "taken_at";
    static final String TABLE_COUNT = "table_count";
    static final String TOOL = "tool";
    static final String TOOL_VERSION = "tool_version";
    static final String PG_VERSION = "pg_version";
    static final String VERIFICATION = "verification";
    static final String ERROR_CODE = "error_code";
    static final String RETRYABLE = "retryable";
    static final String TOC_FILTERED = "toc_filtered";
    static final String EXCLUDED_CONTRACT_VIEWS = "excluded_contract_views";

    // Restore run / result fields (DES-API-S21-001 section 11)
    static final String RESTORE_RUN_ID = "restore_run_id";
    static final String RESTORE_STRATEGY = "restore_strategy";
    static final String TARGET_DATABASE = "target_database";
    static final String TARGET_SCHEMA = "target_schema";
    static final String TARGET_PREPROVISIONED = "target_preprovisioned";
    static final String DECRYPTION_KEY = "decryption_key";
    static final String SCHEMA_FINGERPRINT_BEFORE = "schema_fingerprint_before";
    static final String SCHEMA_FINGERPRINT_AFTER = "schema_fingerprint_after";
    static final String RESTORED_AT = "restored_at";
    static final String CREDENTIAL_REISSUED = "credential_reissued";
    static final String PLUGIN_STATUS = "plugin_status";

    private PluginDataJson() {}
}
