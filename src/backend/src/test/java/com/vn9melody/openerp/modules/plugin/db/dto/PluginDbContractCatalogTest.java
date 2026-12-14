package com.vn9melody.openerp.modules.plugin.db.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDataAccessMode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbAttestationVerificationMethod;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupCompression;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupEncryption;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupFormat;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupScope;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbBackupVerificationMethod;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbConnectionPurpose;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbContract;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbHealthStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbProofOperation;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreMode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreStrategy;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreTestStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRoleSettingsStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbSettingsStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbStorageProvider;
import com.vn9melody.openerp.modules.plugin.db.api.SecretProvider;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** TASK-596: normalized code catalog, enum parity and payload-key parity guards. */
class PluginDbContractCatalogTest {

    private static final Pattern UPPER_SNAKE = Pattern.compile("^[A-Z][A-Z0-9_]*$");
    private static final Pattern SNAKE = Pattern.compile("^[a-z][a-z0-9_]*$");

    @Test
    @DisplayName("PLUGIN_DB_* codes are complete, unique and UPPER_SNAKE_CASE")
    void pluginDbErrorCodes() {
        Set<String> expected = Set.of(
                // Success
                "PLUGIN_DB_CONNECTION_ISSUED", "PLUGIN_DB_CONNECTION_REVOKED",
                "PLUGIN_DB_CREDENTIAL_ROTATED", "PLUGIN_DB_CREDENTIAL_REVOKED",
                "PLUGIN_DB_CREDENTIAL_LIST_SUCCESS", "PLUGIN_DB_STATUS_SUCCESS", "PLUGIN_DB_MODE_UPDATED",
                "PLUGIN_DB_BACKUP_RUN_STARTED", "PLUGIN_DB_BACKUP_PROOF_RECORDED",
                "PLUGIN_DB_BACKUP_RUN_FAILED", "PLUGIN_DB_BACKUP_LIST_SUCCESS",
                "PLUGIN_DB_RESTORE_RUN_STARTED", "PLUGIN_DB_RESTORE_VERIFIED",
                "PLUGIN_DB_RESTORE_RUN_LIST_SUCCESS", "PLUGIN_DB_HEALTH_RECORDED",
                "PLUGIN_DB_HEALTH_LIST_SUCCESS",
                // Connection / credential errors
                "PLUGIN_DB_CONTRACT_UNSUPPORTED", "PLUGIN_DB_REQUEST_INVALID", "PLUGIN_DB_MODE_INVALID",
                "PLUGIN_DB_SERVICE_TOKEN_REQUIRED", "PLUGIN_DB_SERVICE_TOKEN_INVALID", "PLUGIN_DB_MTLS_REQUIRED",
                "PLUGIN_DB_TENANT_CONTEXT_REQUIRED", "PLUGIN_DB_PLUGIN_KEY_MISMATCH",
                "PLUGIN_DB_PLUGIN_NOT_ACTIVE", "PLUGIN_DB_POLICY_DENIED", "PLUGIN_DB_CREDENTIAL_NOT_FOUND",
                "PLUGIN_DB_CREDENTIAL_CONFLICT", "PLUGIN_DB_CREDENTIAL_EXPIRED",
                "PLUGIN_DB_IDEMPOTENCY_CONFLICT", "PLUGIN_DB_ROTATION_IN_PROGRESS",
                "PLUGIN_DB_PREFLIGHT_FAILED", "PLUGIN_DB_MODE_CONFLICT", "PLUGIN_DB_QUOTA_EXCEEDED",
                "PLUGIN_DB_RATE_LIMITED", "PLUGIN_DB_SECRET_UNAVAILABLE", "PLUGIN_DB_CONNECTION_UNAVAILABLE",
                "PLUGIN_DB_LOG_SETTINGS_PENDING", "PLUGIN_DB_PROVISIONER_NOT_READY", "PLUGIN_DB_TIMEOUT",
                "PLUGIN_DB_REPLICA_UNAVAILABLE", "PLUGIN_DB_IDENTITY_MISMATCH",
                "PLUGIN_DB_ROW_LIMIT_EXCEEDED",
                // Backup errors
                "PLUGIN_DB_BACKUP_REQUEST_INVALID", "PLUGIN_DB_BACKUP_SCOPE_MISMATCH",
                "PLUGIN_DB_BACKUP_RUN_NOT_FOUND", "PLUGIN_DB_BACKUP_ALREADY_COMPLETED",
                "PLUGIN_DB_BACKUP_DEADLINE_EXCEEDED", "PLUGIN_DB_BACKUP_LOCATION_INVALID",
                "PLUGIN_DB_BACKUP_RETENTION_INVALID", "PLUGIN_DB_BACKUP_VERIFY_FAILED",
                "PLUGIN_DB_BACKUP_STORAGE_UNAVAILABLE", "PLUGIN_DB_BACKUP_KEY_UNAVAILABLE",
                "PLUGIN_DB_BACKUP_ROLE_UNAVAILABLE", "PLUGIN_DB_BACKUP_TIMEOUT",
                // Restore errors
                "PLUGIN_DB_RESTORE_REQUEST_INVALID", "PLUGIN_DB_RESTORE_SOURCE_NOT_FOUND",
                "PLUGIN_DB_RESTORE_SOURCE_INVALID", "PLUGIN_DB_RESTORE_SOURCE_EXPIRED",
                "PLUGIN_DB_RESTORE_ACTIVE_WRITERS", "PLUGIN_DB_RESTORE_ALREADY_COMPLETED",
                "PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE", "PLUGIN_DB_RESTORE_SCHEMA_NOT_READY",
                "PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED", "PLUGIN_DB_RESTORE_ROLE_UNAVAILABLE",
                "PLUGIN_DB_RESTORE_KEY_UNAVAILABLE", "PLUGIN_DB_RESTORE_VERIFY_FAILED",
                // Health / proof errors
                "PLUGIN_DB_HEALTH_REQUEST_INVALID", "PLUGIN_DB_HEALTH_TENANT_MISMATCH",
                "PLUGIN_DB_HEALTH_STALE_REPORT", "PLUGIN_DB_BACKUP_PROOF_REQUIRED",
                "PLUGIN_DB_BACKUP_PROOF_STALE", "PLUGIN_DB_BACKUP_PROOF_MISMATCH",
                "PLUGIN_DB_BACKUP_PROOF_CHECKSUM_MISMATCH", "PLUGIN_DB_BACKUP_PROOF_UNVERIFIABLE",
                "PLUGIN_DB_BACKUP_PROOF_EXPIRED", "PLUGIN_DB_BACKUP_PROOF_TOKEN_REQUIRED",
                "PLUGIN_DB_BACKUP_PROOF_TOKEN_CONSUMED", "PLUGIN_DB_BACKUP_PROOF_TOKEN_EXPIRED",
                "PLUGIN_DB_BACKUP_PROOF_TOKEN_MISMATCH", "PLUGIN_DB_BACKUP_PROOF_TOKEN_INVALID",
                "PLUGIN_DB_INTERNAL_ERROR");

        Set<String> actual = new LinkedHashSet<>();
        for (Field field : PluginErrorCode.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) && field.getType() == String.class
                    && field.getName().startsWith("PLUGIN_DB_")) {
                String value = fieldValue(field);
                assertTrue(UPPER_SNAKE.matcher(field.getName()).matches(),
                        "invalid PLUGIN_DB code name: " + field.getName());
                assertEquals(field.getName(), value, "constant value must equal its name");
                assertTrue(actual.add(value), "duplicate PLUGIN_DB code: " + value);
                assertTrue(value.chars().allMatch(c -> c < 128), "code must be ASCII");
            }
        }
        assertEquals(expected, actual, "PLUGIN_DB_* catalog diverged from DES-API-S21-001 section 16");
    }

    @Test
    @DisplayName("Action enum matches the core_meta.plugin_db_audit CHECK list exactly")
    void credentialActionEnum() {
        Set<String> expected = Set.of(
                "ISSUE", "ROTATE", "REVOKE", "DENY", "EXPIRE", "LEAK_DETECTED", "POLICY_VIOLATION",
                "MODE_CHANGE", "VIEW_GRANT", "VIEW_REVOKE", "BACKUP_STARTED", "BACKUP_COMPLETED",
                "BACKUP_VERIFIED", "BACKUP_FAILED", "BACKUP_EXPIRED", "BACKUP_PROOF_CHECK",
                "BACKUP_PROOF_DENIED", "BACKUP_PROOF_ATTESTED", "BACKUP_PROOF_TOKEN_REJECTED",
                "BACKUP_ROLE_ISSUED", "BACKUP_ROLE_REVOKED", "RESTORE_STARTED", "RESTORE_SUCCEEDED",
                "RESTORE_FAILED", "RESTORE_DRILL_SUCCEEDED", "RESTORE_DRILL_FAILED", "RESTORE_ROLE_ISSUED",
                "RESTORE_ROLE_REVOKED", "RESTORE_CONTRACT_VIEW_DROP", "RESTORE_CONTRACT_VIEW_REPROVISION",
                "RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED", "HEALTH_REPORT", "HEALTH_STALE",
                "CONTROL_ROLE_USED",
                "MIGRATION_ROLE_USED", "META_ROLE_USED", "VERIFIER_ROLE_USED", "LOG_SETTINGS_APPLIED",
                "LOG_SETTINGS_PENDING", "PROVISIONER_NOT_READY", "PLATFORM_ACCESS");
        assertEquals(expected, enumNames(PluginDbCredentialAction.values()));
    }

    @Test
    @DisplayName("Contract enums match DES-API-S21-001 section 14.3 values")
    void contractEnums() {
        assertEquals(Set.of("GATEWAY", "DIRECT", "SHADOW_READ"), enumNames(PluginDataAccessMode.values()));
        assertEquals(Set.of("ACTIVE", "ROTATING", "REVOKED", "EXPIRED"),
                enumNames(PluginDbCredentialStatus.values()));
        assertEquals(Set.of("PENDING_DBA", "APPLIED"), enumNames(PluginDbSettingsStatus.values()));
        assertEquals(Set.of("PENDING_DBA", "APPLIED", "FAILED"), enumNames(PluginDbRoleSettingsStatus.values()));
        assertEquals(Set.of("READ_WRITE", "READ_ONLY"), enumNames(PluginDbConnectionPurpose.values()));
        assertEquals(Set.of("UP", "DEGRADED", "DOWN", "UNKNOWN"), enumNames(PluginDbHealthStatus.values()));
        assertEquals(Set.of("REQUESTED", "RUNNING", "VERIFIED", "FAILED", "EXPIRED", "RESTORED"),
                enumNames(PluginDbBackupStatus.values()));
        assertEquals(Set.of("RESTORE", "DRILL"), enumNames(PluginDbRestoreMode.values()));
        assertEquals(Set.of("RESTORE_IN_PLACE", "DRILL_EMPTY_SCHEMA"),
                enumNames(PluginDbRestoreStrategy.values()));
        assertEquals(Set.of("REQUESTED", "RUNNING", "SUCCEEDED", "FAILED", "ABORTED", "VERIFIED"),
                enumNames(PluginDbRestoreStatus.values()));
        assertEquals(Set.of("CHECKSUM_RECOMPUTE", "STORAGE_DIGEST"),
                enumNames(PluginDbBackupVerificationMethod.values()));
        assertEquals(Set.of("STORAGE_HEAD_SHA256", "STORAGE_DIGEST_HEAD"),
                enumNames(PluginDbAttestationVerificationMethod.values()));
        assertEquals(Set.of("VAULT", "ENCRYPTED_DATABASE"), enumNames(SecretProvider.values()));
        assertEquals(Set.of("SCHEMA"), enumNames(PluginDbBackupScope.values()));
        assertEquals(Set.of("PG_DUMP_CUSTOM"), enumNames(PluginDbBackupFormat.values()));
        assertEquals(Set.of("ZSTD", "GZIP", "NONE"), enumNames(PluginDbBackupCompression.values()));
        assertEquals(Set.of("AGE_X25519", "AES_256_GCM"), enumNames(PluginDbBackupEncryption.values()));
        assertEquals(Set.of("S3", "MINIO", "FILESYSTEM"), enumNames(PluginDbStorageProvider.values()));
        assertEquals(Set.of("PASS", "FAIL", "SKIPPED"), enumNames(PluginDbRestoreTestStatus.values()));
        assertEquals(Set.of("DROP_SCHEMA", "ALTER_SCHEMA", "UNINSTALL", "MIGRATION_DESTRUCTIVE"),
                enumNames(PluginDbProofOperation.values()));
    }

    @Test
    @DisplayName("Every PluginResponseKey.Json constant mirrors its enum key and stays snake_case")
    void responseKeyParity() throws Exception {
        Set<String> values = new HashSet<>();
        for (Field field : PluginResponseKey.Json.class.getFields()) {
            String literal = (String) field.get(null);
            PluginResponseKey key = PluginResponseKey.valueOf(field.getName());
            assertEquals(literal, key.getKey(), "Json constant diverged for " + field.getName());
            assertTrue(SNAKE.matcher(literal).matches(), "invalid payload key: " + literal);
            assertTrue(values.add(literal), "duplicate payload key: " + literal);
        }
    }

    @Test
    @DisplayName("Contract constants expose version 1.0, required headers and no-store directives")
    void contractConstants() {
        assertEquals("1.0", PluginDbContract.VERSION);
        assertTrue(PluginDbContract.SUPPORTED_VERSIONS.contains("1.0"));
        assertTrue(PluginDbContract.isSupported("1.0"));
        assertFalse(PluginDbContract.isSupported(null));
        assertFalse(PluginDbContract.isSupported("2.0"));
        assertEquals("X-Plugin-DB-Contract", PluginDbContract.HEADER_CONTRACT);
        assertEquals("Idempotency-Key", PluginDbContract.HEADER_IDEMPOTENCY_KEY);
        assertEquals("Cache-Control", PluginDbContract.HEADER_CACHE_CONTROL);
        assertEquals("Pragma", PluginDbContract.HEADER_PRAGMA);
        assertEquals("no-store", PluginDbContract.CACHE_CONTROL_NO_STORE);
        assertEquals("no-cache", PluginDbContract.PRAGMA_NO_CACHE);
        assertEquals("nosniff", PluginDbContract.CONTENT_TYPE_OPTIONS_NOSNIFF);
    }

    private static Set<String> enumNames(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static String fieldValue(Field field) {
        try {
            return (String) field.get(null);
        } catch (IllegalAccessException exception) {
            throw new AssertionError(exception);
        }
    }
}
