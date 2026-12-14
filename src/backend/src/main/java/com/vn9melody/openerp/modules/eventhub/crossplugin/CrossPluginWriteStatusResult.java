package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** Non-paginated list payload of the producer status API (DES-API 1.2 §3.2). */
public record CrossPluginWriteStatusResult(
        @JsonProperty("items") List<CrossPluginWriteStatusItem> items) {
}
