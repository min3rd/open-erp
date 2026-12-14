package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDataAccessMode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbHealthStatus;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbSettingsStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Tenant-visible plugin database status
 * (DES-API-S21-001 section 9). Never contains password, host/port,
 * {@code secret_ref} or storage credentials. The {@code health} field follows
 * the Q13 object form ({@code status/reported_at/stale_after/stale}); the
 * legacy scalar value is available to Java callers through
 * {@link #healthStatus()}.
 */
public record PluginDbConnectionStatus(
        @JsonProperty(PluginResponseKey.Json.TENANT_ID) UUID tenantId,
        @JsonProperty(PluginResponseKey.Json.PLUGIN_KEY) String pluginKey,
        @JsonProperty(PluginResponseKey.Json.MODE) PluginDataAccessMode mode,
        @JsonProperty(PluginResponseKey.Json.CREDENTIAL_STATUS) PluginDbCredentialStatus credentialStatus,
        @JsonProperty(PluginResponseKey.Json.SETTINGS_STATUS) PluginDbSettingsStatus settingsStatus,
        @JsonProperty(PluginResponseKey.Json.ROLE) String role,
        @JsonProperty(PluginResponseKey.Json.GENERATION) int generation,
        @JsonProperty(PluginResponseKey.Json.EXPIRES_AT) Instant expiresAt,
        @JsonProperty(PluginResponseKey.Json.HEALTH) PluginDbHealthSummary health,
        @JsonProperty(PluginResponseKey.Json.LAST_CHECKED_AT) Instant lastCheckedAt,
        @JsonProperty(PluginResponseKey.Json.LAST_ERROR_CODE) String lastErrorCode,
        @JsonProperty(PluginResponseKey.Json.BACKUP) PluginDbBackupSummary backup) {

    /** Convenience accessor for the aggregate status; not serialized separately. */
    @JsonIgnore
    public PluginDbHealthStatus healthStatus() {
        return health != null ? health.status() : PluginDbHealthStatus.UNKNOWN;
    }
}
