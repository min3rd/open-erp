package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.TenantPluginStatus;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreMode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbRestoreStatus;
import java.util.UUID;

/**
 * Result of Core verifying a restore/drill
 * (DES-API-S21-001 section 11.2). {@code VERIFIED} is only returned after the
 * schema/entity verification and post-restore ACL/contract-view repair
 * succeed; a drill returns {@code credentialReissued=false}.
 */
public record PluginDbRestoreVerification(
        @JsonProperty(PluginResponseKey.Json.RESTORE_RUN_ID) UUID restoreRunId,
        @JsonProperty(PluginResponseKey.Json.BACKUP_ID) UUID backupId,
        @JsonProperty(PluginResponseKey.Json.MODE) PluginDbRestoreMode mode,
        @JsonProperty(PluginResponseKey.Json.STATUS) PluginDbRestoreStatus status,
        @JsonProperty(PluginResponseKey.Json.CREDENTIAL_REISSUED) boolean credentialReissued,
        @JsonProperty(PluginResponseKey.Json.PLUGIN_STATUS) TenantPluginStatus pluginStatus) {}
