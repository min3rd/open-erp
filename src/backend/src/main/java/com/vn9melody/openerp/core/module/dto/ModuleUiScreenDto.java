package com.vn9melody.openerp.core.module.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;
import java.util.List;

/**
 * One screen of an ACTIVE module. {@code children}, {@code icon} and
 * {@code itemId} are additive baseline fields (Sprint 13 inventory menu).
 */
public record ModuleUiScreenDto(
        @JsonProperty(ResponseKey.Json.MODULE_KEY) String moduleKey,
        @JsonProperty(ResponseKey.Json.ROUTE) String route,
        @JsonProperty(ResponseKey.Json.TITLE_KEY) String titleKey,
        @JsonProperty(ResponseKey.Json.PERMISSION) String permission,
        @JsonProperty(ResponseKey.Json.ORDER) int order,
        @JsonProperty(ResponseKey.Json.RENDER_MODE) String renderMode,
        @JsonProperty(ResponseKey.Json.ENTRY) String entry,
        @JsonProperty(ResponseKey.Json.TAG_NAME) String tagName,
        @JsonProperty(ResponseKey.Json.PLATFORMS) List<String> platforms,
        @JsonProperty(ResponseKey.Json.READ_ONLY) boolean readOnly,
        @JsonProperty(ResponseKey.Json.ISOLATION) String isolation,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonProperty(ResponseKey.Json.CHILDREN) List<Child> children,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonProperty(ResponseKey.Json.ICON) String icon,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @JsonProperty(ResponseKey.Json.ITEM_ID) String itemId) {

    /** Grouped menu child (additive baseline manifest field). */
    public record Child(
            @JsonProperty(ResponseKey.Json.ROUTE) String route,
            @JsonProperty(ResponseKey.Json.TITLE_KEY) String titleKey,
            @JsonProperty(ResponseKey.Json.ICON) String icon,
            @JsonProperty(ResponseKey.Json.PERMISSION) String permission,
            @JsonProperty(ResponseKey.Json.ITEM_ID) String itemId,
            @JsonProperty(ResponseKey.Json.ORDER) int order) {
    }
}
