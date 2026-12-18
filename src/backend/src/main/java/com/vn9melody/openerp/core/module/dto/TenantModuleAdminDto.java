package com.vn9melody.openerp.core.module.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;
import com.vn9melody.openerp.core.module.TenantModuleStatus;
import java.time.Instant;
import java.util.List;

/** Tenant module administration row (DES-API-S22-001 §5.1). */
public record TenantModuleAdminDto(
        @JsonProperty(ResponseKey.Json.MODULE_KEY) String moduleKey,
        @JsonProperty(ResponseKey.Json.NAME_KEY) String nameKey,
        @JsonProperty(ResponseKey.Json.DESCRIPTION_KEY) String descriptionKey,
        @JsonProperty(ResponseKey.Json.VERSION) String version,
        @JsonProperty(ResponseKey.Json.STATUS) TenantModuleStatus status,
        @JsonProperty(ResponseKey.Json.ENABLED) boolean enabled,
        @JsonProperty(ResponseKey.Json.DEFAULT_ENABLED) boolean defaultEnabled,
        @JsonProperty(ResponseKey.Json.DEPENDENCIES) List<String> dependencies,
        @JsonProperty(ResponseKey.Json.DEPENDENTS) List<String> dependents,
        @JsonProperty(ResponseKey.Json.PLATFORMS) List<String> platforms,
        @JsonProperty(ResponseKey.Json.CAN_ENABLE) boolean canEnable,
        @JsonProperty(ResponseKey.Json.CAN_DISABLE) boolean canDisable,
        @JsonProperty(ResponseKey.Json.UPDATED_AT) Instant updatedAt,
        @JsonProperty(ResponseKey.Json.ROW_VERSION) int rowVersion) {
}
