package com.vn9melody.openerp.core.module.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;
import java.util.List;

/** Static UI manifest returned by {@code GET /api/v1/modules/ui-manifest} (DES-API-S22-001 §4). */
public record ModuleUiManifestDto(
        @JsonProperty(ResponseKey.Json.CONTRACT_VERSION) String contractVersion,
        @JsonProperty(ResponseKey.Json.MODULES) List<ModuleUiModuleDto> modules,
        @JsonProperty(ResponseKey.Json.SCREENS) List<ModuleUiScreenDto> screens,
        @JsonProperty(ResponseKey.Json.SLOTS) List<ModuleUiSlotDto> slots) {
}
