package com.vn9melody.openerp.plugin.sdk.port;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * In-process catalog query port implemented by {@code catalog} and consumed by
 * {@code form} (Sprint 22 / ADR-S22-002 §2.5.2 X4). Replaces the
 * {@code api_catalog_type_v} / {@code api_catalog_item_v} view reads for form
 * renderer options. Tenant rows win over system rows (tenant_id NULL) per
 * baseline lookup semantics.
 */
public interface CatalogQueryPort {

    /** Visible types (tenant rows + system rows) ordered by {@code code ASC}. */
    List<CatalogTypeRef> listVisibleTypes();

    /** Resolves one visible type by code; a tenant row wins over the system row. */
    Optional<CatalogTypeRef> findVisibleTypeByCode(String code);

    /** Visible items of one type ordered by {@code sort_order ASC, code ASC}. */
    PageResult<CatalogItemOption> listItemsByType(UUID typeId, String status, Instant asOf,
                                                  String q, int page, int size);

    record CatalogTypeRef(UUID id, UUID tenantId, String code, String nameKey, String status) {
        public Map<String, Object> toRow() {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", id);
            row.put("tenant_id", tenantId);
            row.put("code", code);
            row.put("name_key", nameKey);
            row.put("status", status);
            return row;
        }
    }

    record CatalogItemOption(UUID id, UUID tenantId, UUID typeId, String code, String name,
                             String nameEn, String status, int sortOrder, Instant validFrom,
                             Instant validTo) {
        public Map<String, Object> toRow() {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", id);
            row.put("tenant_id", tenantId);
            row.put("type_id", typeId);
            row.put("code", code);
            row.put("name", name);
            row.put("name_en", nameEn);
            row.put("status", status);
            row.put("sort_order", sortOrder);
            row.put("valid_from", validFrom);
            row.put("valid_to", validTo);
            return row;
        }
    }
}
