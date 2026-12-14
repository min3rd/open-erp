package com.vn9melody.openerp.plugin.sdk.data;

import java.util.Optional;

/** Optional SPI mapping legacy named-query ids to parameterized SQL. */
public interface PluginQueryRegistry {

    Optional<PluginQueryDefinition> find(String queryId);
}
