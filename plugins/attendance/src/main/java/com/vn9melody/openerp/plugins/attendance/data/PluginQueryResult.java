package com.vn9melody.openerp.plugins.attendance.data;

import java.util.List;
import java.util.Map;

/** Typed result of one plugin data operation: rows, total and affected rows. */
public record PluginQueryResult(List<Map<String, Object>> rows, long totalRows, long affectedRows) {

    public PluginQueryResult {
        rows = rows == null ? List.of() : List.copyOf(rows);
    }

    public boolean isEmpty() { return rows.isEmpty(); }

    public Map<String, Object> first() { return rows.isEmpty() ? Map.of() : rows.get(0); }
}
