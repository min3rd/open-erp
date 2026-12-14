package com.vn9melody.openerp.plugin.sdk.data;

import java.util.Map;

/** One statement of a legacy named-query batch (SOL-S05-002). */
public record PluginDataBatchStatement(String queryId, Map<String, ?> params) {

    public PluginDataBatchStatement {
        if (queryId == null || queryId.isBlank()) {
            throw new IllegalArgumentException("queryId is required");
        }
        params = params == null ? Map.of() : Map.copyOf(params);
    }
}
