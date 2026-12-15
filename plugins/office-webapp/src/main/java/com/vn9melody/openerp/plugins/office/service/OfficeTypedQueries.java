package com.vn9melody.openerp.plugins.office.service;

import com.vn9melody.openerp.plugins.office.data.TypedStatement;
import com.vn9melody.openerp.plugins.office.entity.OfficeDocumentPermissionsEntity;
import com.vn9melody.openerp.plugins.office.entity.OfficeDocumentVersionsEntity;
import com.vn9melody.openerp.plugins.office.entity.OfficeDocumentsEntity;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Compile-time typed query catalogue for office-webapp (ADR-S21-004 1.5 option (b)).
 * Every statement is built exclusively from {@code @Entity} names and their mapped
 * field paths with named, bound parameters. No table name, column name, SQL text,
 * descriptor or caller-supplied identifier is present.
 */
public final class OfficeTypedQueries {

    private static final String DOC = OfficeDocumentsEntity.class.getSimpleName();
    private static final String VERSION = OfficeDocumentVersionsEntity.class.getSimpleName();
    private static final String PERMISSION = OfficeDocumentPermissionsEntity.class.getSimpleName();

    private OfficeTypedQueries() {}

    public static TypedStatement build(String queryId, Map<String, ?> rawParams, UUID tenantId) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Map<String, ?> params = rawParams == null ? Map.of() : rawParams;
        return switch (queryId) {
            // --- reads ---
            case "office.document.list" -> documentList(params, tenantId);
            case "office.document.get" -> readOne(DOC,
                    eq("tenantId", tenantId), eq("id", requireUuid(params, "id")));
            case "office.version.list" -> readPage(VERSION,
                    List.of(eq("tenantId", tenantId), eq("documentId", requireUuid(params, "document_id"))),
                    "versionNumber", true, params, 100, 100);
            case "office.version.get" -> readOne(VERSION,
                    eq("tenantId", tenantId), eq("documentId", requireUuid(params, "document_id")),
                    eq("versionNumber", requireInt(params, "version_number")));
            case "office.permission.list" -> readPage(PERMISSION,
                    List.of(eq("tenantId", tenantId), eq("documentId", requireUuid(params, "document_id"))),
                    "createdAt", false, params, 100, 100);

            // --- writes ---
            case "office.document.insert" -> insert(OfficeDocumentsEntity.class, tenantId, fields(
                    "id", UUID.randomUUID(),
                    "tenantId", tenantId,
                    "title", requireParam(params, "title"),
                    "originalFilename", requireParam(params, "original_filename"),
                    "fileExtension", requireParam(params, "file_extension"),
                    "docType", requireParam(params, "doc_type"),
                    "mimeType", params.get("mime_type"),
                    "sizeBytes", params.get("size_bytes"),
                    "storageKey", params.get("storage_key"),
                    "checksumSha256", params.get("checksum_sha256"),
                    "currentVersion", params.get("current_version"),
                    "status", params.get("status"),
                    "createdBy", params.get("created_by"),
                    "updatedBy", params.get("updated_by"),
                    "createdAt", params.get("created_at"),
                    "updatedAt", params.get("updated_at")));
            case "office.document.update" -> {
                LinkedHashMap<String, Object> match = new LinkedHashMap<>();
                match.put("id", requireUuid(params, "id"));
                match.put("tenantId", tenantId);
                if (params.get("expected_version") != null) {
                    match.put("currentVersion", toInt(params.get("expected_version")));
                }
                yield update(OfficeDocumentsEntity.class, match, fields(
                        "title", params.get("title"),
                        "status", params.get("status"),
                        "sizeBytes", params.get("size_bytes"),
                        "storageKey", params.get("storage_key"),
                        "checksumSha256", params.get("checksum_sha256"),
                        "currentVersion", params.get("current_version"),
                        "updatedBy", requireParam(params, "updated_by"),
                        "updatedAt", requireParam(params, "updated_at")));
            }
            case "office.document.delete" -> update(OfficeDocumentsEntity.class,
                    match(requireUuid(params, "id"), tenantId), present(fields(
                            "status", requireParam(params, "status"),
                            "deletedAt", requireParam(params, "deleted_at"),
                            "updatedBy", requireParam(params, "updated_by"),
                            "updatedAt", requireParam(params, "updated_at"))));
            case "office.version.insert" -> insert(OfficeDocumentVersionsEntity.class, tenantId, fields(
                    "id", UUID.randomUUID(),
                    "tenantId", tenantId,
                    "documentId", requireUuid(params, "document_id"),
                    "versionNumber", requireInt(params, "version_number"),
                    "sizeBytes", requireParam(params, "size_bytes"),
                    "storageKey", params.get("storage_key"),
                    "checksumSha256", params.get("checksum_sha256"),
                    "changeNote", params.get("change_note"),
                    "createdBy", requireParam(params, "created_by"),
                    "createdAt", params.get("created_at")));
            case "office.permission.insert" -> insert(OfficeDocumentPermissionsEntity.class, tenantId, fields(
                    "id", UUID.randomUUID(),
                    "tenantId", tenantId,
                    "documentId", requireUuid(params, "document_id"),
                    "subjectType", requireParam(params, "subject_type"),
                    "subjectId", requireUuid(params, "subject_id"),
                    "permission", requireParam(params, "permission"),
                    "createdBy", requireParam(params, "created_by"),
                    "createdAt", params.get("created_at")));
            case "office.permission.delete" -> delete(OfficeDocumentPermissionsEntity.class,
                    match(requireUuid(params, "id"), tenantId));
            default -> throw new IllegalArgumentException("Unsupported office-webapp queryId: " + queryId);
        };
    }

    // ---- typed builder helpers (entity names + field paths only) ----

    private record Pred(String field, String op, Object value) {}

    private static Pred eq(String field, Object value) { return new Pred(field, "=", value); }
    private static Pred ne(String field, Object value) { return new Pred(field, "<>", value); }
    private static Pred like(String field, Object value) { return new Pred(field, "LIKE", value); }

    private static TypedStatement readOne(String entity, Pred... predicates) {
        return readPage(entity, List.of(predicates), null, false, Map.of(), 1, 0);
    }

    private static TypedStatement readPage(String entity, List<Pred> predicates, String orderField,
                                           boolean descending, Map<String, ?> params,
                                           int defaultSize, int maxSize) {
        Map<String, Object> bound = new LinkedHashMap<>();
        List<String> clauses = new ArrayList<>();
        for (Pred pred : predicates) {
            String name = "p" + (bound.size() + 1);
            clauses.add("t." + pred.field() + " " + pred.op() + " :" + name);
            bound.put(name, pred.value());
        }
        String where = clauses.isEmpty() ? "" : " WHERE " + String.join(" AND ", clauses);
        String jpql = "SELECT t FROM " + entity + " t" + where;
        String countJpql = "SELECT count(t) FROM " + entity + " t" + where;
        if (orderField != null) {
            jpql += " ORDER BY t." + orderField + (descending ? " DESC" : " ASC");
        }
        int requestedSize = intParam(params, "size", defaultSize);
        int size = Math.max(1, Math.min(requestedSize, Math.max(1, maxSize)));
        int page = Math.max(0, intParam(params, "page", 0));
        return TypedStatement.readPage(jpql, bound, countJpql, bound, size, page * size);
    }

    private static TypedStatement documentList(Map<String, ?> params, UUID tenantId) {
        Object excludeStatus = params.get("exclude_status");
        Object docType = params.get("doc_type");
        Object search = params.get("search");
        Map<String, Object> bound = new LinkedHashMap<>();
        List<String> clauses = new ArrayList<>();
        clauses.add("t.tenantId = :p1");
        bound.put("p1", tenantId);
        if (excludeStatus != null && !String.valueOf(excludeStatus).isBlank()) {
            clauses.add("t.status <> :p2");
            bound.put("p2", String.valueOf(excludeStatus));
        }
        if (docType != null && !String.valueOf(docType).isBlank()) {
            clauses.add("t.docType = :p" + (bound.size() + 1));
            bound.put("p" + bound.size(), String.valueOf(docType));
        }
        if (search != null && !String.valueOf(search).isBlank()) {
            String pattern = "%" + String.valueOf(search).trim().toLowerCase(Locale.ROOT) + "%";
            String a = "p" + (bound.size() + 1);
            String b = "p" + (bound.size() + 2);
            clauses.add("(lower(t.title) LIKE :" + a + " OR lower(t.originalFilename) LIKE :" + b + ")");
            bound.put(a, pattern);
            bound.put(b, pattern);
        }
        String where = " WHERE " + String.join(" AND ", clauses);
        String jpql = "SELECT t FROM " + DOC + " t" + where + " ORDER BY t.updatedAt DESC";
        String countJpql = "SELECT count(t) FROM " + DOC + " t" + where;
        int requestedSize = intParam(params, "size", 50);
        int size = Math.max(1, Math.min(requestedSize, 100));
        int page = Math.max(0, intParam(params, "page", 0));
        return TypedStatement.readPage(jpql, bound, countJpql, bound, size, page * size);
    }

    private static TypedStatement insert(Class<?> entity, UUID tenantId, Map<String, Object> fields) {
        return TypedStatement.insert(entity, fields);
    }

    private static TypedStatement update(Class<?> entity, Map<String, Object> match, Map<String, Object> fields) {
        return TypedStatement.update(entity, match, present(fields));
    }

    private static TypedStatement delete(Class<?> entity, Map<String, Object> match) {
        return TypedStatement.update(entity, match, Map.of("deletedAt", Instant.now()));
    }

    private static Map<String, Object> match(UUID id, UUID tenantId) {
        LinkedHashMap<String, Object> match = new LinkedHashMap<>();
        match.put("id", id);
        match.put("tenantId", tenantId);
        return match;
    }

    /** Drops absent optional values so an update never overwrites a field with null. */
    private static Map<String, Object> present(Map<String, Object> fields) {
        LinkedHashMap<String, Object> out = new LinkedHashMap<>();
        fields.forEach((key, value) -> {
            if (value != null) {
                out.put(key, value);
            }
        });
        return out;
    }

    private static Map<String, Object> fields(Object... pairs) {
        LinkedHashMap<String, Object> out = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            out.put((String) pairs[i], pairs[i + 1]);
        }
        return out;
    }

    private static int intParam(Map<String, ?> params, String key, int fallback) {
        Object value = params.get(key);
        if (value == null) return fallback;
        if (value instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static int requireInt(Map<String, ?> params, String key) {
        return toInt(requireParam(params, key));
    }

    private static int toInt(Object value) {
        return value instanceof Number n ? n.intValue() : Integer.parseInt(String.valueOf(value).trim());
    }

    private static Object requireParam(Map<String, ?> params, String key) {
        Object value = params.get(key);
        if (value == null) throw new IllegalArgumentException("Missing required parameter: " + key);
        return value;
    }

    private static UUID requireUuid(Map<String, ?> params, String key) {
        Object value = requireParam(params, key);
        return value instanceof UUID uuid ? uuid : UUID.fromString(String.valueOf(value).trim());
    }
}
