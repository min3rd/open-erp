package com.vn9melody.openerp.modules.plugin.db.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbStorageProvider;

/**
 * Storage handoff for a backup upload
 * (DES-API-S21-001 section 10.2). {@code uploadCredential} is create-only,
 * scoped to the backup prefix, expires with the run and is never logged.
 */
public record PluginDbStorageDescriptor(
        @JsonProperty(PluginResponseKey.Json.PROVIDER) PluginDbStorageProvider provider,
        @JsonProperty(PluginResponseKey.Json.LOCATION_URI) String locationUri,
        @JsonProperty(PluginResponseKey.Json.UPLOAD_CREDENTIAL) SecretString uploadCredential) {}
