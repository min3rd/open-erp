package com.vn9melody.openerp.core.module.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;
import com.vn9melody.openerp.core.module.TenantModuleStatus;
import java.util.List;

/** Module summary returned by {@code GET /api/v1/modules} (DES-API-S22-001 §3). */
public record ModuleSummaryDto(
        @JsonProperty(ResponseKey.Json.MODULE_KEY) String moduleKey,
        @JsonProperty(ResponseKey.Json.NAME_KEY) String nameKey,
        @JsonProperty(ResponseKey.Json.DESCRIPTION_KEY) String descriptionKey,
        @JsonProperty(ResponseKey.Json.VERSION) String version,
        @JsonProperty(ResponseKey.Json.STATUS) TenantModuleStatus status,
        @JsonProperty(ResponseKey.Json.ENABLED) boolean enabled,
        @JsonProperty(ResponseKey.Json.DEFAULT_ENABLED) boolean defaultEnabled,
        @JsonProperty(ResponseKey.Json.DEPENDENCIES) List<String> dependencies,
        @JsonProperty(ResponseKey.Json.PLATFORMS) List<String> platforms,
        @JsonProperty(ResponseKey.Json.ORDER) int order) {
}
