package com.vn9melody.openerp.plugin.sdk.data;

import java.util.List;

/**
 * Typed page query contract for the SDK data facade (ADR-S21-004 E2).
 *
 * <p>The SDK owns pagination mechanics (one connection, row/count parity, row
 * limit, timeout, primary/replica routing); the plugin supplies a typed
 * implementation that binds its own entity fields through the session. No SQL
 * string, table name, column name, query id or {@code ResponseKey} map is part
 * of this contract.</p>
 */
public interface TypedQuery<E> {

    /** Fetches one page of at most {@code maxRows} typed entities. */
    List<E> fetch(PluginDbSession session, int maxRows);

    /** Returns the total number of matching rows for the same typed filter. */
    long count(PluginDbSession session);
}
