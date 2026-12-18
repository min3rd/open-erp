package com.vn9melody.openerp.core.module.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;
import com.vn9melody.openerp.core.module.TenantModuleStatus;
import java.time.Instant;

/** Result of a module toggle (DES-API-S22-001 §8.4). */
public record TenantModuleStatusDto(
        @JsonProperty(ResponseKey.Json.MODULE_KEY) String moduleKey,
        @JsonProperty(ResponseKey.Json.STATUS) TenantModuleStatus status,
        @JsonProperty(ResponseKey.Json.PREVIOUS_STATUS) TenantModuleStatus previousStatus,
        @JsonProperty(ResponseKey.Json.ROW_VERSION) int rowVersion,
        @JsonProperty(ResponseKey.Json.UPDATED_AT) Instant updatedAt) {
}
