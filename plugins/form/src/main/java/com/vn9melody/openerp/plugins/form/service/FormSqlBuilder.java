package com.vn9melody.openerp.plugins.form.service;

import com.vn9melody.openerp.plugin.sdk.data.PluginSqlQuery;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Parameterized PostgreSQL builder matching every query descriptor in
 * {@code plugins/form/plugin.json} 1:1 plus cross-plugin reads to {@code catalog}
 * via approved contract views {@code tenant_<id8>_catalog.api_catalog_type_v}
 * and {@code tenant_<id8>_catalog.api_catalog_item_v} (TASK-625 / TASK-626 /
 * DES-ARCH 0.12 §17.5 / DES-DB 0.12 §7.4).
 *
 * <p>All bind values use positional {@code ?} placeholders; identifiers are
 * compile-time constants or strictly validated {@code tenant_<id8>_catalog};
 * cross-plugin reads select only allowlisted contract view columns (never base
 * tables {@code catalog_types}/{@code catalog_items}).</p>
 */
public final class FormSqlBuilder {

    private static final String FORM_LIST_COLS =
            "t.id, t.slug, t.title_text, t.description, t.publish_status, t.captcha, "
            + "t.close_at, t.response_limit, t.accept_responses, t.latest_version, "
            + "t.created_by, t.created_at, t.updated_at";
    private static final String FORM_GET_COLS =
            "t.id, t.slug, t.title_text, t.description, t.document, t.entity_mapping, "
            + "t.publish_status, t.captcha, t.close_at, t.response_limit, t.accept_responses, "
            + "t.latest_version, t.created_by, t.created_at, t.updated_at";
    private static final String FORM_BY_SLUG_COLS =
            "t.id, t.slug, t.title_text, t.description, t.document, t.entity_mapping, "
            + "t.publish_status, t.captcha, t.close_at, t.response_limit, t.accept_responses, "
            + "t.latest_version";
    private static final String FORM_VERSION_COLS =
            "t.id, t.definition_id, t.version, t.document, t.entity_mapping, t.created_at";
    private static final String RESPONSE_COLS =
            "t.id, t.form_id, t.form_version, t.answers, t.responder_email, "
            + "t.submitted_by_user_id, t.entity_write_status, t.entity_write_error, "
            + "t.entity_write_event_id, t.submitted_at";
    private static final String RESPONSE_BY_KEY_COLS =
            "t.id, t.form_id, t.form_version, t.answers, t.responder_email, "
            + "t.entity_write_status, t.entity_write_error, t.entity_write_event_id, t.submitted_at";
    private static final String FILE_COLS =
            "t.id, t.form_id, t.response_id, t.storage_key, t.original_name, "
            + "t.content_type, t.size_bytes, t.scan_status, t.created_at";

    // Allowlisted columns of catalog.type@1.0 (PluginDbContractCatalog / DES-DB 0.12 §7.4).
    private static final String CATALOG_TYPE_VIEW_COLS =
            "t.id, t.tenant_id, t.code, t.name_key, t.description_key, t.hierarchy_mode, "
            + "t.allowed_relations, t.allowed_parent_types, t.max_depth, t.min_parents, "
            + "t.allow_free_text, t.versioned, t.effective_dated, t.attributes_schema, "
            + "t.status, t.created_at, t.updated_at, t.system_type_id";

    // Allowlisted columns of catalog.item@1.0 (PluginDbContractCatalog / DES-DB 0.12 §7.4).
    // Never selects denied columns (created_by, updated_by).
    private static final String CATALOG_ITEM_VIEW_COLS =
            "t.id, t.tenant_id, t.type_id, t.version_group_id, t.version, t.code, t.name, "
            + "t.name_en, t.description, t.attributes, t.sort_order, t.status, t.valid_from, "
            + "t.valid_to, t.supersedes_item_id, t.system_item_id, t.created_at, t.updated_at";

    private enum ValueKind {
        PLAIN,
        UUID,
        TIMESTAMPTZ,
        JSONB
    }

    private record FieldSpec(String column, String param, ValueKind kind,
                             boolean optional, boolean allowNull) {
    }

    private FormSqlBuilder() {
    }

    /**
     * Resolves the producer schema name following Core's {@code PluginDbContractViewService}
     * naming rule: {@code tenant_<id8>_<plugin>}.
     */
    public static String producerSchema(UUID tenantId, String producerPlugin) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        String suffix = tenantId.toString().replace("-", "").substring(0, 8)
                .toLowerCase(Locale.ROOT);
        String sanitized = producerPlugin == null ? ""
                : producerPlugin.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "_");
        if (sanitized.isEmpty()) {
            throw new IllegalArgumentException("producerPlugin is required");
        }
        return "tenant_" + suffix + "_" + sanitized;
    }

    public static PluginSqlQuery build(String queryId, Map<String, ?> rawParams, UUID tenantId) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Map<String, ?> params = rawParams == null ? Map.of() : rawParams;
        return switch (queryId) {
            // --- OWN-SCHEMA READS (9 descriptors) ---
            case "form.list" -> unpagedList(
                    "plg_form_definitions", FORM_LIST_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.updated_at DESC", 100);
            case "form.get" -> unpagedList(
                    "plg_form_definitions", FORM_GET_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "t.id ASC", 1);
            case "form.get_by_slug" -> unpagedList(
                    "plg_form_definitions", FORM_BY_SLUG_COLS,
                    List.of("t.tenant_id = ?", "t.slug = ?"),
                    List.of(tenantId, requireParam(params, "slug")),
                    "t.id ASC", 1);
            case "form.version.list" -> unpagedList(
                    "plg_form_definitions_versions", FORM_VERSION_COLS,
                    List.of("t.tenant_id = ?", "t.definition_id = ?"),
                    List.of(tenantId, requireUuid(params, "definition_id")),
                    "t.version DESC", 200);
            case "form.response.list" -> unpagedList(
                    "plg_form_responses", RESPONSE_COLS,
                    List.of("t.tenant_id = ?", "t.form_id = ?"),
                    List.of(tenantId, requireUuid(params, "form_id")),
                    "t.submitted_at DESC", 200);
            case "form.response.get" -> unpagedList(
                    "plg_form_responses", RESPONSE_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "t.id ASC", 1);
            case "form.response.by_key" -> unpagedList(
                    "plg_form_responses", RESPONSE_BY_KEY_COLS,
                    List.of("t.tenant_id = ?", "t.idempotency_key = ?"),
                    List.of(tenantId, requireParam(params, "idempotency_key")),
                    "t.id ASC", 1);
            case "form.response.count" -> unpagedList(
                    "plg_form_responses", "t.id",
                    List.of("t.tenant_id = ?", "t.form_id = ?"),
                    List.of(tenantId, requireUuid(params, "form_id")),
                    "t.id ASC", 1000);
            case "form.file.get" -> unpagedList(
                    "plg_form_files", FILE_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "t.id ASC", 1);

            // --- CROSS-PLUGIN CONTRACT VIEW READS (form -> catalog, DES-DB 0.12 §7.4) ---
            case "catalog.types.visible" -> catalogTypesVisible(params, tenantId);
            case "catalog.types.by.code" -> catalogTypesByCode(params, tenantId);
            case "catalog.items.by.type" -> catalogItemsByType(params, tenantId);

            // --- OWN-SCHEMA WRITES (7 descriptors) ---
            case "form.insert" -> insert(
                    "plg_form_definitions",
                    List.of(
                            new FieldSpec("slug", "slug", ValueKind.PLAIN, false, false),
                            new FieldSpec("title_text", "title_text", ValueKind.PLAIN, false, false),
                            new FieldSpec("description", "description", ValueKind.PLAIN, true, true),
                            new FieldSpec("document", "document", ValueKind.JSONB, false, false),
                            new FieldSpec("entity_mapping", "entity_mapping", ValueKind.JSONB, true, true),
                            new FieldSpec("publish_status", "publish_status", ValueKind.PLAIN, true, false),
                            new FieldSpec("latest_version", "latest_version", ValueKind.PLAIN, true, false),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, true, true),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, slug, title_text, publish_status, latest_version, created_at",
                    params, tenantId);
            case "form.update" -> update(
                    "plg_form_definitions",
                    List.of(
                            new FieldSpec("title_text", "title_text", ValueKind.PLAIN, false, false),
                            new FieldSpec("description", "description", ValueKind.PLAIN, true, true),
                            new FieldSpec("document", "document", ValueKind.JSONB, false, false),
                            new FieldSpec("entity_mapping", "entity_mapping", ValueKind.JSONB, true, true),
                            new FieldSpec("latest_version", "latest_version", ValueKind.PLAIN, false, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, slug, latest_version, updated_at",
                    params);
            case "form.publish" -> update(
                    "plg_form_definitions",
                    List.of(
                            new FieldSpec("publish_status", "publish_status", ValueKind.PLAIN, false, false),
                            new FieldSpec("captcha", "captcha", ValueKind.PLAIN, true, false),
                            new FieldSpec("close_at", "close_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("response_limit", "response_limit", ValueKind.PLAIN, true, true),
                            new FieldSpec("accept_responses", "accept_responses", ValueKind.PLAIN, true, false),
                            new FieldSpec("updated_at", "updated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "id, slug, publish_status, captcha, close_at, response_limit, accept_responses",
                    params);
            case "form.version.insert" -> insert(
                    "plg_form_definitions_versions",
                    List.of(
                            new FieldSpec("definition_id", "definition_id", ValueKind.UUID, false, false),
                            new FieldSpec("version", "version", ValueKind.PLAIN, false, false),
                            new FieldSpec("document", "document", ValueKind.JSONB, false, false),
                            new FieldSpec("entity_mapping", "entity_mapping", ValueKind.JSONB, true, true)),
                    "id, definition_id, version, created_at",
                    params, tenantId);
            case "form.response.insert" -> insert(
                    "plg_form_responses",
                    List.of(
                            new FieldSpec("form_id", "form_id", ValueKind.UUID, false, false),
                            new FieldSpec("form_version", "form_version", ValueKind.PLAIN, false, false),
                            new FieldSpec("answers", "answers", ValueKind.JSONB, false, false),
                            new FieldSpec("responder_email", "responder_email", ValueKind.PLAIN, true, true),
                            new FieldSpec("submitted_by_user_id", "submitted_by_user_id", ValueKind.UUID, true, true),
                            new FieldSpec("entity_write_status", "entity_write_status", ValueKind.PLAIN, true, false),
                            new FieldSpec("entity_write_error", "entity_write_error", ValueKind.PLAIN, true, true),
                            new FieldSpec("entity_write_event_id", "entity_write_event_id", ValueKind.UUID, true, true),
                            new FieldSpec("ip_hash", "ip_hash", ValueKind.PLAIN, true, true),
                            new FieldSpec("idempotency_key", "idempotency_key", ValueKind.PLAIN, false, false)),
                    "id, form_id, form_version, entity_write_status, entity_write_error, "
                    + "entity_write_event_id, submitted_at",
                    params, tenantId);
            case "form.response.entity_write_update" -> update(
                    "plg_form_responses",
                    List.of(
                            new FieldSpec("entity_write_status", "entity_write_status", ValueKind.PLAIN, false, false),
                            new FieldSpec("entity_write_error", "entity_write_error", ValueKind.PLAIN, true, true),
                            new FieldSpec("entity_write_event_id", "entity_write_event_id", ValueKind.UUID, true, true)),
                    List.of("t.tenant_id = ?", "t.id = ?", "t.entity_write_status = ?"),
                    List.of(tenantId, requireUuid(params, "response_id"), requireParam(params, "expected_status")),
                    "id, entity_write_status, entity_write_error, entity_write_event_id, submitted_at",
                    params);
            case "form.file.insert" -> insert(
                    "plg_form_files",
                    List.of(
                            new FieldSpec("form_id", "form_id", ValueKind.UUID, false, false),
                            new FieldSpec("response_id", "response_id", ValueKind.UUID, true, true),
                            new FieldSpec("storage_key", "storage_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("original_name", "original_name", ValueKind.PLAIN, false, false),
                            new FieldSpec("content_type", "content_type", ValueKind.PLAIN, true, true),
                            new FieldSpec("size_bytes", "size_bytes", ValueKind.PLAIN, true, true),
                            new FieldSpec("scan_status", "scan_status", ValueKind.PLAIN, true, false)),
                    "id, form_id, storage_key, scan_status, created_at",
                    params, tenantId);

            default -> throw new IllegalArgumentException("Unsupported form queryId: " + queryId);
        };
    }

    private static PluginSqlQuery catalogTypesVisible(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "catalog") + ".api_catalog_type_v";
        return pagedList(
                view, CATALOG_TYPE_VIEW_COLS,
                List.of("(t.tenant_id IS NULL OR t.tenant_id = ?)"),
                List.of(tenantId),
                "t.code ASC",
                params, 500, 500);
    }

    private static PluginSqlQuery catalogTypesByCode(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "catalog") + ".api_catalog_type_v";
        return pagedList(
                view, CATALOG_TYPE_VIEW_COLS,
                List.of("(t.tenant_id IS NULL OR t.tenant_id = ?)", "t.code = ?"),
                List.of(tenantId, requireParam(params, "code")),
                "t.tenant_id ASC",
                params, 10, 10);
    }

    private static PluginSqlQuery catalogItemsByType(Map<String, ?> params, UUID tenantId) {
        String view = producerSchema(tenantId, "catalog") + ".api_catalog_item_v";
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        where.add("(t.tenant_id IS NULL OR t.tenant_id = ?)");
        args.add(tenantId);
        where.add("t.type_id = ?");
        args.add(requireUuid(params, "type_id"));

        Object status = params.get("status");
        if (status != null && !String.valueOf(status).isBlank()) {
            where.add("t.status = ?");
            args.add(String.valueOf(status));
        }

        Object asOfRaw = params.get("as_of");
        if (asOfRaw != null) {
            Object asOf = toTimestamp(asOfRaw);
            where.add("(t.valid_from <= ? AND (t.valid_to IS NULL OR t.valid_to > ?))");
            args.add(asOf);
            args.add(asOf);
        }

        Object qRaw = params.get("q");
        if (qRaw != null && !String.valueOf(qRaw).isBlank()) {
            String pattern = "%" + String.valueOf(qRaw).trim() + "%";
            where.add("(t.code ILIKE ? OR t.name ILIKE ?)");
            args.add(pattern);
            args.add(pattern);
        }

        return pagedList(
                view, CATALOG_ITEM_VIEW_COLS,
                where, args,
                "t.sort_order ASC, t.code ASC",
                params, 50, 200);
    }

    private static PluginSqlQuery unpagedList(String table, String cols,
                                              List<String> where, List<Object> baseArgs,
                                              String orderBy, int maxRows) {
        // Matches PluginQueryCompiler.pageSlice when descriptor omits "page":
        // defaultSize = 20 clamped by maxRows, offset = 0.
        int size = Math.max(1, Math.min(20, Math.max(1, maxRows)));
        String whereClause = " WHERE " + String.join(" AND ", where);
        String sql = "SELECT " + cols + " FROM " + table + " t" + whereClause
                + " ORDER BY " + orderBy + " LIMIT ? OFFSET ?";
        String countSql = "SELECT count(*) AS total FROM " + table + " t" + whereClause;
        List<Object> pageArgs = new ArrayList<>(baseArgs.size() + 2);
        pageArgs.addAll(baseArgs);
        pageArgs.add(size);
        pageArgs.add(0);
        return PluginSqlQuery.readPage(sql, countSql, pageArgs, baseArgs);
    }

    private static PluginSqlQuery pagedList(String tableOrView, String cols,
                                            List<String> where, List<Object> baseArgs,
                                            String orderBy, Map<String, ?> params,
                                            int defaultSize, int maxSize) {
        int requestedSize = intParam(params, "size", defaultSize);
        int size = Math.max(1, Math.min(requestedSize, Math.max(1, maxSize)));
        int page = Math.max(0, intParam(params, "page", 0));
        int offset = page * size;
        String whereClause = " WHERE " + String.join(" AND ", where);
        String sql = "SELECT " + cols + " FROM " + tableOrView + " t" + whereClause
                + " ORDER BY " + orderBy + " LIMIT ? OFFSET ?";
        String countSql = "SELECT count(*) AS total FROM " + tableOrView + " t" + whereClause;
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
                    placeholders.add(placeholder(spec.kind()));
                    args.add(null);
                    continue;
                }
                if (spec.optional()) {
                    continue;
                }
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            columns.add(spec.column());
            placeholders.add(placeholder(spec.kind()));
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
                    assignments.add(spec.column() + " = " + placeholder(spec.kind()));
                    args.add(null);
                    continue;
                }
                if (spec.optional()) {
                    continue;
                }
                throw new IllegalArgumentException("Missing required parameter: " + spec.param());
            }
            assignments.add(spec.column() + " = " + placeholder(spec.kind()));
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

    private static String placeholder(ValueKind kind) {
        return kind == ValueKind.JSONB ? "CAST(? AS jsonb)" : "?";
    }

    private static Object convertValue(Object raw, ValueKind kind) {
        if (raw == null) {
            return null;
        }
        return switch (kind) {
            case UUID -> toUuid(raw);
            case TIMESTAMPTZ -> toTimestamp(raw);
            case JSONB -> raw instanceof String s ? s : String.valueOf(raw);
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
            try {
                return Instant.parse(text);
            } catch (DateTimeParseException ignoredAgain) {
                return LocalDate.parse(text);
            }
        }
    }
}
