package com.vn9melody.openerp.core.module.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;
import java.util.List;

/** Platform module registry summary (DES-API-S22-001 §5.3). */
public record PlatformModuleSummaryDto(
        @JsonProperty(ResponseKey.Json.MODULE_KEY) String moduleKey,
        @JsonProperty(ResponseKey.Json.NAME_KEY) String nameKey,
        @JsonProperty(ResponseKey.Json.DESCRIPTION_KEY) String descriptionKey,
        @JsonProperty(ResponseKey.Json.VERSION) String version,
        @JsonProperty(ResponseKey.Json.DEPENDENCIES) List<String> dependencies,
        @JsonProperty(ResponseKey.Json.PLATFORMS) List<String> platforms,
        @JsonProperty(ResponseKey.Json.ORDER) int order,
        @JsonProperty(ResponseKey.Json.DEFAULT_ENABLED) boolean defaultEnabled) {
}
