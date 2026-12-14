package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Storage handoff descriptor for a backup upload (DES-API-S21-001 section 10.2).
 * {@code uploadCredential} is redacted in {@link #toString()}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PluginDbStorageDescriptor(
        @JsonProperty(PluginDataJson.PROVIDER) PluginDbStorageProvider provider,
        @JsonProperty(PluginDataJson.LOCATION_URI) String locationUri,
        @JsonProperty(PluginDataJson.UPLOAD_CREDENTIAL) SecretString uploadCredential) {

    @Override
    public String toString() {
        return "PluginDbStorageDescriptor[provider=" + provider
                + ", locationUri=" + locationUri
                + ", uploadCredential=<redacted>]";
    }
}
