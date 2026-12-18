package com.vn9melody.openerp.core.module.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.vn9melody.openerp.core.enums.ResponseKey;
import java.util.List;

/** One UI slot with its visible contributions (DES-API-S22-001 §4.2). */
public record ModuleUiSlotDto(
        @JsonProperty(ResponseKey.Json.SLOT_CODE) String slotCode,
        @JsonProperty(ResponseKey.Json.HOST) Host host,
        @JsonProperty(ResponseKey.Json.CONTRIBUTIONS) List<ModuleUiContributionDto> contributions) {

    /** Static Core slot host metadata kept from the baseline manifest shape. */
    public record Host(
            @JsonProperty(ResponseKey.Json.TYPE) String type,
            @JsonProperty(ResponseKey.Json.CONTRACT_VERSION) String contractVersion) {
    }
}
