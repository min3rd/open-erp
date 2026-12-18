package com.vn9melody.openerp.plugin.sdk.port;

import java.util.List;

/**
 * Explicit pagination contract for in-process cross-module ports
 * (Sprint 22 / ADR-S22-002 §2.5.1, §2.9 — anti-truncation). Callers that need
 * every row must page through until {@code items.size() < size} or
 * {@code fetched >= totalItems}; never read only the first page or hard-code
 * {@code size = 100}.
 */
public record PageResult<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

    public PageResult {
        items = items == null ? List.of() : List.copyOf(items);
        page = Math.max(0, page);
        size = size <= 0 ? 1 : size;
        totalItems = Math.max(0L, totalItems);
        totalPages = totalItems == 0 ? 0 : (int) ((totalItems + size - 1) / size);
    }

    public static <T> PageResult<T> of(List<T> items, int page, int size, long totalItems) {
        return new PageResult<>(items, page, size, totalItems, 0);
    }

    public static <T> PageResult<T> empty(int page, int size) {
        return new PageResult<>(List.of(), page, size, 0L, 0);
    }

    public boolean hasNext() {
        return page + 1 < totalPages;
    }
}
