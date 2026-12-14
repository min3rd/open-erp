package com.vn9melody.openerp.plugins.office.service;

import com.vn9melody.openerp.plugin.sdk.data.PluginSqlQuery;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Parameterized PostgreSQL builder matching every one of the 11 query
 * descriptors in {@code plugins/office-webapp/plugin.json} 1:1
 * (TASK-625 / TASK-626 / DES-ARCH 0.12 §17.5).
 *
 * <p>All bind values use positional {@code ?} placeholders; identifiers are
 * compile-time constants; tenant scoping comes strictly from the authenticated
 * {@code tenantId} parameter.</p>
 */
public final class OfficeSqlBuilder {

    private static final String DOC_COLS =
            "t.id, t.tenant_id, t.title, t.original_filename, t.file_extension, t.doc_type, "
            + "t.mime_type, t.size_bytes, t.storage_key, t.checksum_sha256, t.current_version, "
            + "t.status, t.created_by, t.updated_by, t.created_at, t.updated_at, t.deleted_at";
    private static final String DOC_RET =
            "id, tenant_id, title, original_filename, file_extension, doc_type, mime_type, "
            + "size_bytes, storage_key, checksum_sha256, current_version, status, created_by, "
            + "updated_by, created_at, updated_at, deleted_at";
    private static final String VERSION_COLS =
            "t.id, t.tenant_id, t.document_id, t.version_number, t.size_bytes, t.storage_key, "
            + "t.checksum_sha256, t.change_note, t.created_by, t.created_at";
    private static final String VERSION_RET =
            "id, tenant_id, document_id, version_number, size_bytes, storage_key, "
            + "checksum_sha256, change_note, created_by, created_at";
    private static final String PERMISSION_COLS =
            "t.id, t.tenant_id, t.document_id, t.subject_type, t.subject_id, t.permission, "
            + "t.created_by, t.created_at";
    private static final String PERMISSION_RET =
            "id, tenant_id, document_id, subject_type, subject_id, permission, created_by, created_at";

    private enum ValueKind {
        PLAIN,
        UUID,
        TIMESTAMPTZ
    }

    private record FieldSpec(String column, String param, ValueKind kind,
                             boolean optional, boolean allowNull) {
    }

    private OfficeSqlBuilder() {
    }

    public static String producerSchema(UUID tenantId, String pluginKey) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        String suffix = tenantId.toString().replace("-", "").substring(0, 8)
                .toLowerCase(Locale.ROOT);
        String sanitized = pluginKey == null ? ""
                : pluginKey.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "_");
        if (sanitized.isEmpty()) {
            throw new IllegalArgumentException("pluginKey is required");
        }
        return "tenant_" + suffix + "_" + sanitized;
    }

    public static PluginSqlQuery build(String queryId, Map<String, ?> rawParams, UUID tenantId) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Map<String, ?> params = rawParams == null ? Map.of() : rawParams;
        return switch (queryId) {
            // --- READS (5 descriptors) ---
            case "office.document.list" -> documentList(params, tenantId);
            case "office.document.get" -> singleRow(
                    "plg_office_documents", DOC_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")));
            case "office.version.list" -> pagedList(
                    "plg_office_document_versions", VERSION_COLS,
                    List.of("t.tenant_id = ?", "t.document_id = ?"),
                    List.of(tenantId, requireUuid(params, "document_id")),
                    "t.version_number DESC", params, 100, 100);
            case "office.version.get" -> singleRow(
                    "plg_office_document_versions", VERSION_COLS,
                    List.of("t.tenant_id = ?", "t.document_id = ?", "t.version_number = ?"),
                    List.of(tenantId, requireUuid(params, "document_id"),
                            requireInt(params, "version_number")));
            case "office.permission.list" -> pagedList(
                    "plg_office_document_permissions", PERMISSION_COLS,
                    List.of("t.tenant_id = ?", "t.document_id = ?"),
                    List.of(tenantId, requireUuid(params, "document_id")),
                    "t.created_at ASC", params, 100, 100);

            // --- WRITES (6 descriptors) ---
            case "office.document.insert" -> insert(
                    "plg_office_documents",
                    List.of(
                            new FieldSpec("title", "title", ValueKind.PLAIN, false, false),
                            new FieldSpec("original_filename", "original_filename", ValueKind.PLAIN, false, false),
                            new FieldSpec("file_extension", "file_extension", ValueKind.PLAIN, false, false),
                            new FieldSpec("doc_type", "doc_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("mime_type", "mime_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("size_bytes", "size_bytes", ValueKind.PLAIN, true, false),
                            new FieldSpec("storage_key", "storage_key", ValueKind.PLAIN, true, false),
                            new FieldSpec("checksum_sha256", "checksum_sha256", ValueKind.PLAIN, true, false),
                            new FieldSpec("current_version", "current_version", ValueKind.PLAIN, true, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, false, false),
                            new FieldSpec("updated_by", "updated_by", ValueKind.UUID, false, false),
                            new FieldSpec("created_at", "created_at", ValueKind.TIMESTAMPTZ, true, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, true, false)),
                    DOC_RET, params, tenantId);
            case "office.document.update" -> documentUpdate(params, tenantId);
            case "office.document.delete" -> update(
                    "plg_office_documents",
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("deleted_at", "deleted_at", ValueKind.TIMESTAMPTZ, false, false),
                            new FieldSpec("updated_by", "updated_by", ValueKind.UUID, false, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    DOC_RET, params);
            case "office.version.insert" -> insert(
                    "plg_office_document_versions",
                    List.of(
                            new FieldSpec("document_id", "document_id", ValueKind.UUID, false, false),
                            new FieldSpec("version_number", "version_number", ValueKind.PLAIN, false, false),
                            new FieldSpec("size_bytes", "size_bytes", ValueKind.PLAIN, false, false),
                            new FieldSpec("storage_key", "storage_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("checksum_sha256", "checksum_sha256", ValueKind.PLAIN, false, false),
                            new FieldSpec("change_note", "change_note", ValueKind.PLAIN, true, true),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, false, false),
                            new FieldSpec("created_at", "created_at", ValueKind.TIMESTAMPTZ, true, false)),
                    VERSION_RET, params, tenantId);
            case "office.permission.insert" -> insert(
                    "plg_office_document_permissions",
                    List.of(
                            new FieldSpec("document_id", "document_id", ValueKind.UUID, false, false),
                            new FieldSpec("subject_type", "subject_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("subject_id", "subject_id", ValueKind.UUID, false, false),
                            new FieldSpec("permission", "permission", ValueKind.PLAIN, false, false),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, false, false),
                            new FieldSpec("created_at", "created_at", ValueKind.TIMESTAMPTZ, true, false)),
                    PERMISSION_RET, params, tenantId);
            case "office.permission.delete" -> PluginSqlQuery.writeReturning(
                    "DELETE FROM plg_office_document_permissions t "
                    + "WHERE t.tenant_id = ? AND t.id = ? AND t.document_id = ? RETURNING id",
                    List.of(tenantId, requireUuid(params, "id"), requireUuid(params, "document_id")));
            default -> throw new IllegalArgumentException("Unsupported office-webapp queryId: " + queryId);
        };
    }

    private static PluginSqlQuery documentList(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("t.tenant_id = ?");
        args.add(tenantId);

        Object excludeStatus = params.get("exclude_status");
        if (excludeStatus != null && !String.valueOf(excludeStatus).isBlank()) {
            where.add("t.status <> ?");
            args.add(String.valueOf(excludeStatus));
        }

        Object docType = params.get("doc_type");
        if (docType != null && !String.valueOf(docType).isBlank()) {
            where.add("t.doc_type = ?");
            args.add(String.valueOf(docType));
        }

        Object search = params.get("search");
        if (search != null && !String.valueOf(search).isBlank()) {
            String pattern = "%" + String.valueOf(search).trim() + "%";
            where.add("(t.title ILIKE ? OR t.original_filename ILIKE ?)");
            args.add(pattern);
            args.add(pattern);
        }

        return pagedList("plg_office_documents", DOC_COLS, where, args,
                "t.updated_at DESC", params, 50, 100);
    }

    private static PluginSqlQuery documentUpdate(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> whereArgs = new ArrayList<>();
        where.add("t.tenant_id = ?");
        whereArgs.add(tenantId);
        where.add("t.id = ?");
        whereArgs.add(requireUuid(params, "id"));

        Object expectedVersion = params.get("expected_version");
        if (expectedVersion != null) {
            where.add("t.current_version = ?");
            whereArgs.add(toInt(expectedVersion));
        }

        return update(
                "plg_office_documents",
                List.of(
                        new FieldSpec("title", "title", ValueKind.PLAIN, true, false),
                        new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                        new FieldSpec("size_bytes", "size_bytes", ValueKind.PLAIN, true, false),
                        new FieldSpec("storage_key", "storage_key", ValueKind.PLAIN, true, false),
                        new FieldSpec("checksum_sha256", "checksum_sha256", ValueKind.PLAIN, true, false),
                        new FieldSpec("current_version", "current_version", ValueKind.PLAIN, true, false),
                        new FieldSpec("updated_by", "updated_by", ValueKind.UUID, false, false),
                        new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                where, whereArgs, DOC_RET, params);
    }

    private static PluginSqlQuery singleRow(String table, String cols,
                                            List<String> where, List<Object> baseArgs) {
        String whereClause = " WHERE " + String.join(" AND ", where);
        String sql = "SELECT " + cols + " FROM " + table + " t" + whereClause + " LIMIT 1";
        String countSql = "SELECT count(*) AS total FROM " + table + " t" + whereClause;
        return PluginSqlQuery.readPage(sql, countSql, baseArgs, baseArgs);
    }

    private static PluginSqlQuery pagedList(String table, String cols,
                                            List<String> where, List<Object> baseArgs,
                                            String orderBy, Map<String, ?> params,
                                            int defaultSize, int maxSize) {
        int requestedSize = intParam(params, "size", defaultSize);
        int size = Math.max(1, Math.min(requestedSize, Math.max(1, maxSize)));
        int page = Math.max(0, intParam(params, "page", 0));
        int offset = page * size;
        String whereClause = " WHERE " + String.join(" AND ", where);
        String sql = "SELECT " + cols + " FROM " + table + " t" + whereClause
                + " ORDER BY " + orderBy + " LIMIT ? OFFSET ?";
        String countSql = "SELECT count(*) AS total FROM " + table + " t" + whereClause;
        List<Object> pageArgs = new ArrayList<>(baseArgs.size() + 2);
        pageArgs.addAll(baseArgs);
        pageArgs.add(size);
        pageArgs.add(offset);
        return PluginSqlQuery.readPage(sql, countSql, pageArgs, baseArgs);
    }

    private static PluginSqlQuery insert(String table, List<FieldSpec> specs,
                                         String returning, Map<String, ?> params, UUID tenantId) {
        List<String> columns = new ArrayList<>();
        List<String> placeholders = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        for (FieldSpec spec : specs) {
            boolean present = params.containsKey(spec.param());
            Object raw = params.get(spec.param());
            if (!present) {
                if (spec.optional()) {
                    continue;
                }
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            if (raw == null) {
                if (spec.allowNull()) {
                    columns.add(spec.column());
                    placeholders.add("?");
                    args.add(null);
                    continue;
                }
                if (spec.optional()) {
                    continue;
                }
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            columns.add(spec.column());
            placeholders.add("?");
            args.add(convertValue(raw, spec.kind()));
        }
        columns.add("tenant_id");
        placeholders.add("?");
        args.add(tenantId);
        String sql = "INSERT INTO " + table + " (" + String.join(", ", columns) + ") VALUES ("
                + String.join(", ", placeholders) + ") RETURNING " + returning;
        return PluginSqlQuery.writeReturning(sql, args);
    }

    private static PluginSqlQuery update(String table, List<FieldSpec> specs,
                                         List<String> where, List<Object> whereArgs,
                                         String returning, Map<String, ?> params) {
        List<String> assignments = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        for (FieldSpec spec : specs) {
            boolean present = params.containsKey(spec.param());
            Object raw = params.get(spec.param());
            if (!present) {
                if (spec.optional()) {
                    continue;
                }
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            if (raw == null) {
                if (spec.allowNull()) {
                    assignments.add(spec.column() + " = ?");
                    args.add(null);
                    continue;
                }
                if (spec.optional()) {
                    continue;
                }
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            assignments.add(spec.column() + " = ?");
            args.add(convertValue(raw, spec.kind()));
        }
        if (assignments.isEmpty()) {
            throw new IllegalArgumentException("UPDATE has no bound values for table " + table);
        }
        args.addAll(whereArgs);
        String sql = "UPDATE " + table + " t SET " + String.join(", ", assignments)
                + " WHERE " + String.join(" AND ", where) + " RETURNING " + returning;
        return PluginSqlQuery.writeReturning(sql, args);
    }

    private static Object convertValue(Object raw, ValueKind kind) {
        if (raw == null) {
            return null;
        }
        return switch (kind) {
            case UUID -> toUuid(raw);
            case TIMESTAMPTZ -> toTimestamp(raw);
            case PLAIN -> raw;
        };
    }

    private static int intParam(Map<String, ?> params, String key, int fallback) {
        Object value = params.get(key);
        if (value == null) {
            return fallback;
        }
        if (value instanceof Number n) {
            return n.intValue();
        }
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
        if (value instanceof Number n) {
            return n.intValue();
        }
        return Integer.parseInt(String.valueOf(value).trim());
    }

    private static Object requireParam(Map<String, ?> params, String key) {
        Object value = params.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing required parameter: " + key);
        }
        return value;
    }

    private static UUID requireUuid(Map<String, ?> params, String key) {
        return toUuid(requireParam(params, key));
    }

    private static UUID toUuid(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof UUID u) {
            return u;
        }
        return UUID.fromString(String.valueOf(value).trim());
    }

    private static Object toTimestamp(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof OffsetDateTime || value instanceof Instant) {
            return value;
        }
        String text = String.valueOf(value).trim();
        try {
            return OffsetDateTime.parse(text);
        } catch (DateTimeParseException ignored) {
            return Instant.parse(text);
        }
    }
}
