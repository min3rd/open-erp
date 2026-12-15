package com.vn9melody.openerp.plugins.form.repository;

import com.vn9melody.openerp.plugins.form.entity.CatalogItemViewEntity;
import com.vn9melody.openerp.plugins.form.entity.CatalogTypeViewEntity;
import com.vn9melody.openerp.plugins.form.entity.FormDefinitionEntity;
import com.vn9melody.openerp.plugins.form.entity.FormDefinitionVersionEntity;
import com.vn9melody.openerp.plugins.form.entity.FormFileEntity;
import com.vn9melody.openerp.plugins.form.entity.FormResponseEntity;
import com.vn9melody.openerp.plugins.form.repository.TypedStore.Predicates;
import com.vn9melody.openerp.plugins.form.repository.TypedStore.Read;
import com.vn9melody.openerp.plugins.form.repository.TypedStore.Write;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Typed JPQL/entity operation catalogue for the form plugin (A2 views included). */
final class FormQueries {

    private FormQueries() {
    }

    static boolean isWrite(FormOperation operation) {
        return switch (operation) {
            case FORM_INSERT, FORM_UPDATE, FORM_PUBLISH, FORM_VERSION_INSERT, FORM_RESPONSE_INSERT,
                 FORM_RESPONSE_ENTITY_WRITE_UPDATE, FORM_FILE_INSERT -> true;
            default -> false;
        };
    }

    static Read read(FormOperation operation, Map<String, ?> params, UUID tenantId) {
        Predicates tenant = new Predicates().tenant(tenantId);
        return switch (operation) {
            case FORM_LIST -> paged(FormDefinitionEntity.class, tenant,
                    "e.updatedAt DESC", params, 100, 100);
            case FORM_GET -> paged(FormDefinitionEntity.class,
                    tenant.eq("id", "id", TypedStore.uuidOrNull(params.get("id"))),
                    "e.id ASC", params, 20, 1);
            case FORM_GET_BY_SLUG -> paged(FormDefinitionEntity.class,
                    tenant.eq("slug", "slug", params.get("slug")),
                    "e.id ASC", params, 20, 1);
            case FORM_VERSION_LIST -> paged(FormDefinitionVersionEntity.class,
                    tenant.eq("definitionId", "definitionId",
                            TypedStore.uuidOrNull(params.get("definition_id"))),
                    "e.version DESC", params, 200, 200);
            case FORM_RESPONSE_LIST -> paged(FormResponseEntity.class,
                    tenant.eq("formId", "formId", TypedStore.uuidOrNull(params.get("form_id"))),
                    "e.submittedAt DESC", params, 200, 200);
            case FORM_RESPONSE_GET -> paged(FormResponseEntity.class,
                    tenant.eq("id", "id", TypedStore.uuidOrNull(params.get("id"))),
                    "e.id ASC", params, 20, 1);
            case FORM_RESPONSE_BY_KEY -> paged(FormResponseEntity.class,
                    tenant.eq("idempotencyKey", "idempotencyKey", params.get("idempotency_key")),
                    "e.id ASC", params, 20, 1);
            case FORM_RESPONSE_COUNT -> paged(FormResponseEntity.class,
                    tenant.eq("formId", "formId", TypedStore.uuidOrNull(params.get("form_id"))),
                    "e.id ASC", params, 1000, 1000);
            case FORM_FILE_GET -> paged(FormFileEntity.class,
                    tenant.eq("id", "id", TypedStore.uuidOrNull(params.get("id"))),
                    "e.id ASC", params, 20, 1);
            case CATALOG_TYPES_VISIBLE -> paged(CatalogTypeViewEntity.class,
                    new Predicates().raw("(e.tenantId IS NULL OR e.tenantId = :tenantId)",
                            Map.of("tenantId", tenantId)),
                    "e.code ASC", params, 500, 500);
            case CATALOG_TYPES_BY_CODE -> paged(CatalogTypeViewEntity.class,
                    new Predicates()
                            .raw("(e.tenantId IS NULL OR e.tenantId = :tenantId)",
                                    Map.of("tenantId", tenantId))
                            .eq("code", "code", params.get("code")),
                    "e.tenantId ASC", params, 10, 10);
            case CATALOG_ITEMS_BY_TYPE -> catalogItems(params, tenantId);
            default -> throw new IllegalArgumentException("Not a read operation: " + operation);
        };
    }

    static Write write(FormOperation operation, Map<String, ?> params, UUID tenantId) {
        return switch (operation) {
            case FORM_INSERT -> insert(FormDefinitionEntity.class, tenantId, params,
                    List.of("slug", "title_text", "description", "document", "entity_mapping",
                            "publish_status", "latest_version", "created_by", "updated_at"),
                    List.of("slug", "title_text", "document", "updated_at"),
                    List.of("slug", "title_text", "publish_status", "latest_version", "created_at"));
            case FORM_UPDATE -> update(FormDefinitionEntity.class, tenantId, params,
                    List.of("title_text", "description", "document", "entity_mapping",
                            "latest_version", "updated_at"), List.of("id"),
                    List.of("slug", "latest_version", "updated_at"), Map.of());
            case FORM_PUBLISH -> update(FormDefinitionEntity.class, tenantId, params,
                    List.of("publish_status", "captcha", "close_at", "response_limit",
                            "accept_responses", "updated_at"), List.of("id"),
                    List.of("slug", "publish_status", "captcha", "close_at", "response_limit",
                            "accept_responses"), Map.of());
            case FORM_VERSION_INSERT -> insert(FormDefinitionVersionEntity.class, tenantId, params,
                    List.of("definition_id", "version", "document", "entity_mapping"),
                    List.of("definition_id", "version", "document"),
                    List.of("definition_id", "version", "created_at"));
            case FORM_RESPONSE_INSERT -> insert(FormResponseEntity.class, tenantId, params,
                    List.of("form_id", "form_version", "answers", "responder_email",
                            "submitted_by_user_id", "entity_write_status", "entity_write_error",
                            "entity_write_event_id", "ip_hash", "idempotency_key"),
                    List.of("form_id", "form_version", "answers", "idempotency_key"),
                    List.of("form_id", "form_version", "entity_write_status", "entity_write_error",
                            "entity_write_event_id", "submitted_at"));
            case FORM_RESPONSE_ENTITY_WRITE_UPDATE -> update(FormResponseEntity.class, tenantId,
                    withAlias(params, "response_id", "id"),
                    List.of("entity_write_status", "entity_write_error", "entity_write_event_id"),
                    List.of("id"),
                    List.of("entity_write_status", "entity_write_error", "entity_write_event_id",
                            "submitted_at"),
                    params.get("expected_status") == null ? Map.of()
                            : Map.of("entity_write_status", params.get("expected_status")));
            case FORM_FILE_INSERT -> insert(FormFileEntity.class, tenantId, params,
                    List.of("form_id", "response_id", "storage_key", "original_name",
                            "content_type", "size_bytes", "scan_status"),
                    List.of("form_id", "storage_key", "original_name"),
                    List.of("form_id", "storage_key", "scan_status", "created_at"));
            default -> throw new IllegalArgumentException("Not a write operation: " + operation);
        };
    }

    private static Read catalogItems(Map<String, ?> params, UUID tenantId) {
        Predicates where = new Predicates()
                .raw("(e.tenantId IS NULL OR e.tenantId = :tenantId)", Map.of("tenantId", tenantId))
                .eq("typeId", "typeId", TypedStore.uuidOrNull(params.get("type_id")))
                .eq("status", "status", params.get("status"));
        Object asOf = params.get("as_of");
        if (asOf != null) {
            Object value = asOf instanceof LocalDate date ? date
                    : TypedStore.instant(asOf) != null
                            ? ((java.time.Instant) TypedStore.instant(asOf)).atZone(java.time.ZoneOffset.UTC).toLocalDate()
                            : LocalDate.parse(String.valueOf(asOf).substring(0, 10));
            where.raw("(e.validFrom <= :asOf AND (e.validTo IS NULL OR e.validTo > :asOf))",
                    Map.of("asOf", value));
        }
        where.like("code", "qCode", params.get("q"))
                .like("name", "qName", params.get("q"));
        return paged(CatalogItemViewEntity.class, where, "e.sortOrder ASC, e.code ASC",
                params, 50, 200);
    }

    private static Read paged(Class<?> type, Predicates where, String order,
                              Map<String, ?> params, int defaultSize, int maxSize) {
        return TypedStore.read(type, where, order, params, defaultSize, maxSize);
    }

    private static Map<String, Object> withAlias(Map<String, ?> params, String from, String to) {
        Map<String, Object> copy = new LinkedHashMap<>(params);
        if (copy.get(to) == null && copy.get(from) != null) {
            copy.put(to, copy.get(from));
        }
        return copy;
    }

    private static Write insert(Class<?> type, UUID tenantId, Map<String, ?> params,
                                List<String> fields, List<String> required, List<String> returning) {
        return new Write(type, Write.Kind.INSERT, tenantId,
                TypedStore.values(params, fields, required), Map.of(), Map.of(), returning);
    }

    private static Write update(Class<?> type, UUID tenantId, Map<String, ?> params,
                                List<String> fields, List<String> whereKeys, List<String> returning,
                                Map<String, Object> expected) {
        Map<String, Object> values = TypedStore.values(params, fields, List.of());
        if (values.isEmpty()) {
            throw new IllegalArgumentException("Update has no typed values");
        }
        return new Write(type, Write.Kind.UPDATE, tenantId, values,
                TypedStore.where(tenantId, params, whereKeys), expected, returning);
    }
}
