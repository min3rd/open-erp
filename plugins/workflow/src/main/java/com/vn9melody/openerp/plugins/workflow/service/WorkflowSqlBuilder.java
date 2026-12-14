package com.vn9melody.openerp.plugins.workflow.service;

import com.vn9melody.openerp.plugin.sdk.data.PluginSqlQuery;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Parameterized PostgreSQL builder matching every query descriptor in
 * {@code plugins/workflow/plugin.json} 1:1 (TASK-625 / TASK-626 / DES-ARCH 0.12 §17.5).
 *
 * <p>All bind values use positional {@code ?} placeholders; identifiers are
 * compile-time constants; tenant scoping comes strictly from the authenticated
 * {@code tenantId} parameter.</p>
 */
public final class WorkflowSqlBuilder {

    private static final String DEF_COLS =
            "t.id, t.key, t.version, t.status, t.document, t.created_by, t.created_at, t.published_at";
    private static final String DEF_LATEST_COLS =
            "t.id, t.key, t.version, t.status, t.document, t.created_at, t.published_at";
    private static final String INSTANCE_DETAIL_COLS =
            "t.id, t.definition_id, t.definition_version, t.status, t.outcome, t.trigger_type, "
            + "t.source_ref, t.context, t.initiated_by, t.created_at, t.completed_at";
    private static final String INSTANCE_LIST_COLS =
            "t.id, t.definition_id, t.definition_version, t.status, t.outcome, t.trigger_type, "
            + "t.source_ref, t.initiated_by, t.created_at, t.completed_at";
    private static final String TASK_DETAIL_COLS =
            "t.id, t.instance_id, t.node_id, t.node_type, t.status, t.approval_mode, t.vote_ratio, "
            + "t.assignees, t.candidates, t.claimed_by, t.action_votes, t.due_at, "
            + "t.remind_before_hours, t.reminder_slots, t.overdue_at, t.created_at, t.completed_at";
    private static final String TASK_INBOX_COLS =
            "t.id, t.instance_id, t.node_id, t.node_type, t.status, t.approval_mode, "
            + "t.assignees, t.candidates, t.claimed_by, t.due_at, t.overdue_at, t.created_at";
    private static final String TASK_BY_INSTANCE_COLS =
            "t.id, t.instance_id, t.node_id, t.node_type, t.status, t.approval_mode, "
            + "t.assignees, t.candidates, t.action_votes, t.due_at, t.overdue_at, "
            + "t.created_at, t.completed_at";
    private static final String EVENT_COLS =
            "t.id, t.instance_id, t.task_id, t.event, t.actor_user_id, t.payload, t.created_at";
    private static final String TRIGGER_COLS =
            "t.id, t.definition_id, t.source_plugin, t.entity, t.event_type, t.filter, "
            + "t.enabled, t.created_at";
    private static final String WEBHOOK_BY_PATH_COLS =
            "t.id, t.tenant_id, t.name, t.path_token, t.secret_hash, t.enabled, t.created_at";
    private static final String WEBHOOK_LIST_COLS =
            "t.id, t.name, t.path_token, t.enabled, t.created_at, t.rotated_at";

    private enum ValueKind {
        PLAIN,
        UUID,
        TIMESTAMPTZ,
        JSONB
    }

    private record FieldSpec(String column, String param, ValueKind kind,
                             boolean optional, boolean allowNull) {
    }

    private WorkflowSqlBuilder() {
    }

    public static PluginSqlQuery build(String queryId, Map<String, ?> rawParams, UUID tenantId) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Map<String, ?> params = rawParams == null ? Map.of() : rawParams;
        return switch (queryId) {
            // --- READ (13 manifest descriptors: 11 used + 2 webhook) ---
            case "definition.list" -> pagedList(
                    "plg_workflow_definitions", DEF_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.created_at DESC", 100);
            case "definition.get" -> pagedList(
                    "plg_workflow_definitions", DEF_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "t.id ASC", 1);
            case "definition.latest" -> pagedList(
                    "plg_workflow_definitions", DEF_LATEST_COLS,
                    List.of("t.tenant_id = ?", "t.key = ?", "t.status = ?"),
                    List.of(tenantId, requireParam(params, "key"), requireParam(params, "status")),
                    "t.version DESC", 1);
            case "instance.get" -> pagedList(
                    "plg_workflow_instances", INSTANCE_DETAIL_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "t.id ASC", 1);
            case "instance.by_idem" -> pagedList(
                    "plg_workflow_instances", INSTANCE_DETAIL_COLS,
                    List.of("t.tenant_id = ?", "t.idempotency_key = ?"),
                    List.of(tenantId, requireParam(params, "idempotency_key")),
                    "t.id ASC", 1);
            case "instance.list" -> pagedList(
                    "plg_workflow_instances", INSTANCE_LIST_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.created_at DESC", 100);
            case "task.get" -> pagedList(
                    "plg_workflow_tasks", TASK_DETAIL_COLS,
                    List.of("t.tenant_id = ?", "t.id = ?"),
                    List.of(tenantId, requireUuid(params, "id")),
                    "t.id ASC", 1);
            case "task.inbox" -> taskInbox(params, tenantId);
            case "task.list_by_instance" -> pagedList(
                    "plg_workflow_tasks", TASK_BY_INSTANCE_COLS,
                    List.of("t.tenant_id = ?", "t.instance_id = ?"),
                    List.of(tenantId, requireUuid(params, "instance_id")),
                    "t.created_at ASC", 200);
            case "event.list_by_instance" -> pagedList(
                    "plg_workflow_events", EVENT_COLS,
                    List.of("t.tenant_id = ?", "t.instance_id = ?"),
                    List.of(tenantId, requireUuid(params, "instance_id")),
                    "t.created_at ASC", 500);
            case "trigger.list" -> pagedList(
                    "plg_workflow_triggers", TRIGGER_COLS,
                    List.of("t.tenant_id = ?", "t.enabled = ?"),
                    List.of(tenantId, requireBool(params, "enabled")),
                    "t.id ASC", 200);
            case "webhook.get_by_path" -> pagedList(
                    "plg_workflow_webhook_endpoints", WEBHOOK_BY_PATH_COLS,
                    List.of("t.tenant_id = ?", "t.path_token = ?"),
                    List.of(tenantId, requireParam(params, "path_token")),
                    "t.id ASC", 1);
            case "webhook.list" -> pagedList(
                    "plg_workflow_webhook_endpoints", WEBHOOK_LIST_COLS,
                    List.of("t.tenant_id = ?"), List.of(tenantId),
                    "t.created_at DESC", 100);

            // --- WRITE (11 manifest descriptors: 8 used + 3 trigger.delete/webhook) ---
            case "definition.insert" -> insert(
                    "plg_workflow_definitions",
                    List.of(
                            new FieldSpec("key", "key", ValueKind.PLAIN, false, false),
                            new FieldSpec("version", "version", ValueKind.PLAIN, false, false),
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                            new FieldSpec("document", "document", ValueKind.JSONB, false, false),
                            new FieldSpec("created_by", "created_by", ValueKind.UUID, true, true)),
                    "id, key, version, status, created_at",
                    params, tenantId);
            case "definition.publish" -> updateById(
                    "plg_workflow_definitions",
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("published_at", "published_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, key, version, status, published_at",
                    params, tenantId);
            case "instance.insert" -> insert(
                    "plg_workflow_instances",
                    List.of(
                            new FieldSpec("definition_id", "definition_id", ValueKind.UUID, false, false),
                            new FieldSpec("definition_version", "definition_version", ValueKind.PLAIN, false, false),
                            new FieldSpec("trigger_type", "trigger_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("source_ref", "source_ref", ValueKind.JSONB, true, true),
                            new FieldSpec("context", "context", ValueKind.JSONB, true, true),
                            new FieldSpec("idempotency_key", "idempotency_key", ValueKind.PLAIN, false, false),
                            new FieldSpec("initiated_by", "initiated_by", ValueKind.UUID, true, true)),
                    "id, definition_id, definition_version, status, created_at",
                    params, tenantId);
            case "instance.complete" -> updateById(
                    "plg_workflow_instances",
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                            new FieldSpec("outcome", "outcome", ValueKind.PLAIN, false, false),
                            new FieldSpec("completed_at", "completed_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, status, outcome, completed_at",
                    params, tenantId);
            case "task.insert" -> insert(
                    "plg_workflow_tasks",
                    List.of(
                            new FieldSpec("instance_id", "instance_id", ValueKind.UUID, false, false),
                            new FieldSpec("node_id", "node_id", ValueKind.PLAIN, false, false),
                            new FieldSpec("node_type", "node_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("approval_mode", "approval_mode", ValueKind.PLAIN, true, false),
                            new FieldSpec("vote_ratio", "vote_ratio", ValueKind.PLAIN, true, true),
                            new FieldSpec("assignees", "assignees", ValueKind.JSONB, false, false),
                            new FieldSpec("candidates", "candidates", ValueKind.JSONB, false, false),
                            new FieldSpec("due_at", "due_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("remind_before_hours", "remind_before_hours", ValueKind.PLAIN, true, true)),
                    "id, instance_id, node_id, status, approval_mode, due_at, created_at",
                    params, tenantId);
            case "task.update" -> updateById(
                    "plg_workflow_tasks",
                    List.of(
                            new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                            new FieldSpec("claimed_by", "claimed_by", ValueKind.UUID, true, true),
                            new FieldSpec("action_votes", "action_votes", ValueKind.JSONB, true, false),
                            new FieldSpec("assignees", "assignees", ValueKind.JSONB, true, false),
                            new FieldSpec("overdue_at", "overdue_at", ValueKind.TIMESTAMPTZ, true, true),
                            new FieldSpec("reminder_slots", "reminder_slots", ValueKind.JSONB, true, false),
                            new FieldSpec("completed_at", "completed_at", ValueKind.TIMESTAMPTZ, true, true)),
                    "id, instance_id, node_id, status, claimed_by, completed_at",
                    params, tenantId);
            case "event.insert" -> insert(
                    "plg_workflow_events",
                    List.of(
                            new FieldSpec("instance_id", "instance_id", ValueKind.UUID, false, false),
                            new FieldSpec("task_id", "task_id", ValueKind.UUID, true, true),
                            new FieldSpec("event", "event", ValueKind.PLAIN, false, false),
                            new FieldSpec("actor_user_id", "actor_user_id", ValueKind.UUID, true, true),
                            new FieldSpec("payload", "payload", ValueKind.JSONB, true, true)),
                    "id, instance_id, event, created_at",
                    params, tenantId);
            case "trigger.insert" -> insert(
                    "plg_workflow_triggers",
                    List.of(
                            new FieldSpec("definition_id", "definition_id", ValueKind.UUID, false, false),
                            new FieldSpec("source_plugin", "source_plugin", ValueKind.PLAIN, false, false),
                            new FieldSpec("entity", "entity", ValueKind.PLAIN, false, false),
                            new FieldSpec("event_type", "event_type", ValueKind.PLAIN, false, false),
                            new FieldSpec("filter", "filter", ValueKind.JSONB, true, true),
                            new FieldSpec("enabled", "enabled", ValueKind.PLAIN, true, false)),
                    "id, definition_id, source_plugin, entity, event_type, created_at",
                    params, tenantId);
            case "trigger.delete" -> PluginSqlQuery.writeReturning(
                    "DELETE FROM plg_workflow_triggers t WHERE t.tenant_id = ? AND t.id = ? RETURNING id",
                    List.of(tenantId, requireUuid(params, "id")));
            case "webhook.insert" -> insert(
                    "plg_workflow_webhook_endpoints",
                    List.of(
                            new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                            new FieldSpec("path_token", "path_token", ValueKind.PLAIN, false, false),
                            new FieldSpec("secret_hash", "secret_hash", ValueKind.PLAIN, false, false),
                            new FieldSpec("enabled", "enabled", ValueKind.PLAIN, true, false)),
                    "id, name, path_token, created_at",
                    params, tenantId);
            case "webhook.rotate" -> updateById(
                    "plg_workflow_webhook_endpoints",
                    List.of(
                            new FieldSpec("secret_hash", "secret_hash", ValueKind.PLAIN, false, false),
                            new FieldSpec("rotated_at", "rotated_at", ValueKind.TIMESTAMPTZ, false, false)),
                    "id, rotated_at",
                    params, tenantId);

            default -> throw new IllegalArgumentException("Unsupported workflow queryId: " + queryId);
        };
    }

    private static PluginSqlQuery taskInbox(Map<String, ?> params, UUID tenantId) {
        Object raw = requireParam(params, "statuses");
        List<String> statuses = toStringList(raw);
        if (statuses.isEmpty()) {
            return pagedList(
                    "plg_workflow_tasks", TASK_INBOX_COLS,
                    List.of("t.tenant_id = ?", "1 = 0"), List.of(tenantId),
                    "t.due_at ASC", 100);
        }
        return pagedList(
                "plg_workflow_tasks", TASK_INBOX_COLS,
                List.of("t.tenant_id = ?", "t.status = ANY(?)"),
                List.of(tenantId, statuses),
                "t.due_at ASC", 100);
    }

    private static PluginSqlQuery pagedList(String table, String cols,
                                            List<String> where, List<Object> baseArgs,
                                            String orderBy, int maxRows) {
        // Matches PluginQueryCompiler.pageSlice when manifest omits "page":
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

    private static PluginSqlQuery updateById(String table, List<FieldSpec> specs,
                                             String returning, Map<String, ?> params, UUID tenantId) {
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
        args.add(tenantId);
        args.add(requireUuid(params, "id"));
        String sql = "UPDATE " + table + " t SET " + String.join(", ", assignments)
                + " WHERE t.tenant_id = ? AND t.id = ? RETURNING " + returning;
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

    private static Boolean requireBool(Map<String, ?> params, String key) {
        Object raw = requireParam(params, key);
        if (raw instanceof Boolean b) {
            return b;
        }
        return Boolean.parseBoolean(String.valueOf(raw));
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

    private static List<String> toStringList(Object value) {
        if (value instanceof Collection<?> col) {
            List<String> out = new ArrayList<>(col.size());
            for (Object item : col) {
                if (item != null) {
                    out.add(String.valueOf(item));
                }
            }
            return out;
        }
        return List.of(String.valueOf(value));
    }
}
