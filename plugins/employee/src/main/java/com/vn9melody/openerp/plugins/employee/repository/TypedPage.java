package com.vn9melody.openerp.plugins.employee.repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Typed page result produced by the employee typed repository. */
public record TypedPage<T>(List<T> rows, long totalRows, int affectedRows) {
    public TypedPage {
        rows = rows == null || rows.isEmpty() ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(rows));
    }
    public T first() { return rows.isEmpty() ? null : rows.get(0); }
    public boolean isEmpty() { return rows.isEmpty(); }
}
