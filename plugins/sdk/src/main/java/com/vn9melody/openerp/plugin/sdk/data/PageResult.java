package com.vn9melody.openerp.plugin.sdk.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Paginated result returned by {@link PluginDbClient#queryPage} and
 * {@link PluginDbSession#queryPage} (DES-ARCH-S21-001 section 17.5).
 *
 * @param <T>       mapped row type
 * @param rows      rows for the requested page (unmodifiable)
 * @param totalRows total matching row count from the paired count query
 */
public record PageResult<T>(List<T> rows, long totalRows) {

    public PageResult {
        rows = rows == null || rows.isEmpty()
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(rows));
        if (totalRows < 0) {
            throw new IllegalArgumentException("totalRows must be >= 0");
        }
    }

    public boolean isEmpty() {
        return rows.isEmpty();
    }
}
