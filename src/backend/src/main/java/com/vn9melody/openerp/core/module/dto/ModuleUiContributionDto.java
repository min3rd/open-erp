package com.vn9melody.openerp.core.module.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;
import java.util.List;

/** A module contribution rendered into a Core slot. */
public record ModuleUiContributionDto(
        @JsonProperty(ResponseKey.Json.CONTRIBUTION_ID) String contributionId,
        @JsonProperty(ResponseKey.Json.MODULE_KEY) String moduleKey,
        @JsonProperty(ResponseKey.Json.TITLE_KEY) String titleKey,
        @JsonProperty(ResponseKey.Json.PERMISSION) String permission,
        @JsonProperty(ResponseKey.Json.ORDER) int order,
        @JsonProperty(ResponseKey.Json.RENDER_MODE) String renderMode,
        @JsonProperty(ResponseKey.Json.ENTRY) String entry,
        @JsonProperty(ResponseKey.Json.TAG_NAME) String tagName,
        @JsonProperty(ResponseKey.Json.PLATFORMS) List<String> platforms,
        @JsonProperty(ResponseKey.Json.ISOLATION) String isolation,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonProperty(ResponseKey.Json.ICON) String icon,
        @JsonProperty(ResponseKey.Json.CONTRACT_VERSION) String contractVersion) {
}
