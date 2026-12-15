package com.vn9melody.openerp.plugins.catalog.repository;

import java.util.List;
import java.util.Map;

/** Typed query outcome: rows, paired count and affected-row count. */
public record CatalogResult(List<Map<String, Object>> rows, long totalRows, long affectedRows) {

    public CatalogResult {
        rows = rows == null ? List.of() : List.copyOf(rows);
    }

    public boolean isEmpty() {
        return rows.isEmpty();
    }

    public Map<String, Object> first() {
        return rows.isEmpty() ? Map.of() : rows.get(0);
    }
}
