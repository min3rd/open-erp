package com.vn9melody.openerp.core.module.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;
import java.util.List;

/** One ACTIVE module entry of the UI manifest. */
public record ModuleUiModuleDto(
        @JsonProperty(ResponseKey.Json.MODULE_KEY) String moduleKey,
        @JsonProperty(ResponseKey.Json.NAME_KEY) String nameKey,
        @JsonProperty(ResponseKey.Json.DESCRIPTION_KEY) String descriptionKey,
        @JsonProperty(ResponseKey.Json.VERSION) String version,
        @JsonProperty(ResponseKey.Json.ENTRY) String entry,
        @JsonProperty(ResponseKey.Json.PLATFORMS) List<String> platforms,
        @JsonProperty(ResponseKey.Json.ORDER) int order) {
}
