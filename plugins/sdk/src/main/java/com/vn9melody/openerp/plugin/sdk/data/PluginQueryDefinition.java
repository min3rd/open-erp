package com.vn9melody.openerp.plugin.sdk.data;

import java.util.List;

/**
 * Optional direct-mode translation of one legacy named query. Direct mode is
 * specified as SQL/ORM (ADR-S21-003 section 2.2.1); a plugin that still calls
 * {@link PluginDataClient} during shadow/rollout can register its descriptors
 * here until P4 retires them.
 *
 * @param sql            parameterized SQL using {@code ?} placeholders
 * @param parameterOrder parameter names in placeholder order
 * @param write          true for INSERT/UPDATE/DELETE, false for SELECT
 */
public record PluginQueryDefinition(String sql, List<String> parameterOrder, boolean write) {

    public PluginQueryDefinition {
        if (sql == null || sql.isBlank()) {
            throw new IllegalArgumentException("sql is required");
        }
        parameterOrder = parameterOrder == null ? List.of() : List.copyOf(parameterOrder);
    }
}
