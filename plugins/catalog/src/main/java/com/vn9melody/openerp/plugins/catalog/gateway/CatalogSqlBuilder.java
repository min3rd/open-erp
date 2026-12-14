package com.vn9melody.openerp.plugins.catalog.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.data.PluginSqlQuery;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Parameterized PostgreSQL builder matching every query descriptor in
 * {@code plugins/catalog/plugin.json} 1:1 (TASK-625 / TASK-626 / DES-ARCH 0.12 §17.5).
 *
 * <p>All bind values use positional {@code ?} placeholders; identifiers come only
 * from compile-time constants/allowlists. Tenant scoping comes exclusively from
 * the authenticated {@code tenantId} parameter (never from request payloads and
 * never relying on {@code current_setting('app.tenant_id')}).</p>
 */
public final class CatalogSqlBuilder {

    private static final String TYPE_COLS =
            "t.id, t.tenant_id, t.code, t.name_key, t.description_key, t.hierarchy_mode, "
            + "t.allowed_relations, t.allowed_parent_types, t.max_depth, t.min_parents, "
            + "t.allow_free_text, t.versioned, t.effective_dated, t.status, t.created_at, "
            + "t.updated_at, t.attributes_schema, t.system_type_id";

    private static final String TYPE_RET_COLS =
            "id, tenant_id, code, name_key, description_key, hierarchy_mode, "
            + "allowed_relations, allowed_parent_types, max_depth, min_parents, "
            + "allow_free_text, versioned, effective_dated, status, created_at, "
            + "updated_at, attributes_schema";

    private static final String ITEM_COLS =
            "t.id, t.tenant_id, t.type_id, t.version_group_id, t.version, t.code, t.name, "
            + "t.name_en, t.description, t.sort_order, t.status, t.valid_from, t.valid_to, "
            + "t.supersedes_item_id, t.created_at, t.updated_at, t.attributes, t.created_by, "
            + "t.updated_by";

    private static final String ITEM_MERGED_COLS =
            "merged.id, merged.tenant_id, merged.type_id, merged.version_group_id, merged.version, "
            + "merged.code, merged.name, merged.name_en, merged.description, merged.sort_order, "
            + "merged.status, merged.valid_from, merged.valid_to, merged.supersedes_item_id, "
            + "merged.created_at, merged.updated_at, merged.attributes, merged.created_by, "
            + "merged.updated_by";

    private static final String ITEM_CLONE_COLS = ITEM_COLS + ", t.system_item_id";

    private static final String ITEM_RET_COLS =
            "id, tenant_id, type_id, version_group_id, version, code, name, name_en, "
            + "description, sort_order, status, valid_from, valid_to, supersedes_item_id, "
            + "created_at, updated_at, attributes, created_by, updated_by";

    private static final String EDGE_COLS =
            "t.id, t.tenant_id, t.parent_item_id, t.child_item_id, t.relation_type, "
            + "t.sort_order, t.status, t.valid_from, t.valid_to, t.created_at, t.created_by";

    private static final String EDGE_CLONE_COLS = EDGE_COLS + ", t.system_edge_id";

    private static final String EDGE_RET_COLS =
            "id, tenant_id, parent_item_id, child_item_id, relation_type, sort_order, "
            + "status, valid_from, valid_to, created_at, created_by";

    private static final String GRANT_COLS =
            "t.id, t.tenant_id, t.type_id, t.role_code, t.can_read, t.can_write, "
            + "t.created_at, t.updated_at";

    private static final String GRANT_RET_COLS =
            "id, tenant_id, type_id, role_code, can_read, can_write, created_at, updated_at";

    private static final String RELATION_COLS =
            "t.id, t.tenant_id, t.parent_type_id, t.child_type_id, t.relation_type, "
            + "t.sort_order, t.status, t.created_at, t.updated_at, t.system_relation_id";

    private static final String RELATION_RET_COLS =
            "id, tenant_id, parent_type_id, child_type_id, relation_type, sort_order, "
            + "status, created_at, updated_at";

    private static final String INBOX_COLS =
            "t.event_id, t.tenant_id, t.idempotency_key, t.target_entity, t.aggregate_id, t.applied_at";

    private static final Set<String> ADMIN_SORT_FIELDS = Set.of(
            "code", "name", "sort_order", "status", "valid_from", "version", "created_at");

    private enum Scope {
        TENANT,
        TENANT_OR_SYSTEM,
        SYSTEM,
        SYSTEM_ROW
    }

    private enum ValueKind {
        PLAIN,
        UUID,
        INSTANT,
        JSONB,
        VARCHAR_ARRAY
    }

    private record FieldSpec(String column, String param, ValueKind kind,
                             boolean optional, boolean allowNull) {
    }

    private CatalogSqlBuilder() {
    }

    public static PluginSqlQuery build(String queryId, Map<String, ?> rawParams, UUID tenantId) {
        Map<String, ?> params = rawParams == null ? Map.of() : rawParams;
        return switch (queryId) {
            // --- Types (READ) ---
            case "catalog.types.visible" -> listTypes(Scope.TENANT_OR_SYSTEM, false, false,
                    "t.code ASC", 500, 500, params, tenantId);
            case "catalog.types.system" -> listTypes(Scope.TENANT_OR_SYSTEM, true, false,
                    "t.code ASC", 500, 500, params, tenantId);
            case "catalog.types.by.code" -> listTypes(Scope.TENANT_OR_SYSTEM, false, true,
                    "t.tenant_id ASC", 10, 10, params, tenantId);
            case "catalog.types.by.id" -> getById("catalog_types", TYPE_COLS,
                    Scope.TENANT_OR_SYSTEM, params, tenantId);

            // --- Items (READ) ---
            case "catalog.items.by.type" -> itemsByType(params, tenantId);
            case "catalog.items.system.by.type" -> itemsSystemByType(params, tenantId);
            case "catalog.items.by.id" -> getById("catalog_items", ITEM_COLS,
                    Scope.TENANT_OR_SYSTEM, params, tenantId);
            case "catalog.items.by.ids" -> itemsByIds(500, 500, params, tenantId);
            case "catalog.items.by.ids.export" -> itemsByIds(20000, 20000, params, tenantId);
            case "catalog.items.by.code" -> itemsByCode(Scope.TENANT_OR_SYSTEM, "t.tenant_id ASC",
                    params, tenantId);
            case "catalog.items.system.code" -> itemsByCode(Scope.SYSTEM, "t.id ASC",
                    params, tenantId);
            case "catalog.items.by.version.group" -> itemsByVersionGroup(params, tenantId);
            case "catalog.item.current.by.code" -> currentItemByCode(Scope.TENANT, false,
                    params, tenantId);
            case "catalog.item.current.by.code.system" -> currentItemByCode(Scope.TENANT_OR_SYSTEM,
                    true, params, tenantId);
            case "catalog.item.visible.current.by.code" -> visibleCurrentByLowerField(
                    "code", "code", params, tenantId);
            case "catalog.item.visible.current.by.name" -> visibleCurrentByLowerField(
                    "name", "name", params, tenantId);
            case "catalog.items.admin" -> itemsAdminMerged(params, tenantId);
            case "catalog.items.merged.options" -> itemsMergedOptions(params, tenantId);
            case "catalog.items.system.codes" -> itemsSystemCodes(params, tenantId);
            case "catalog.items.export" -> itemsExport(params, tenantId);
            case "catalog.items.descendants" -> itemsDescendantsTree(params, tenantId);
            case "catalog.items.system.index" -> itemsSystemIndex(params, tenantId);
            case "catalog.clone.items.system" -> cloneItems(Scope.TENANT_OR_SYSTEM, params, tenantId);
            case "catalog.clone.items.tenant" -> cloneItems(Scope.TENANT, params, tenantId);

            // --- Edges (READ) ---
            case "catalog.edges.by.child" -> edgesBySingleSide("child_item_id", "child_item_id",
                    50, 100, params, tenantId);
            case "catalog.edges.by.parent" -> edgesBySingleSide("parent_item_id", "parent_item_id",
                    500, 500, params, tenantId);
            case "catalog.edges.by.children" -> edgesByIdList("child_item_id", "child_item_ids",
                    "t.sort_order ASC", 500, 500, params, tenantId);
            case "catalog.edges.by.children.export" -> edgesByIdList("child_item_id", "child_item_ids",
                    "t.id ASC", 20000, 20000, params, tenantId);
            case "catalog.edges.by.parents" -> edgesByIdList("parent_item_id", "parent_item_ids",
                    "t.sort_order ASC", 500, 500, params, tenantId);
            case "catalog.edges.parents.with.children" -> edgesParentsWithChildren(params, tenantId);
            case "catalog.edge.by.id" -> getById("catalog_item_edges", EDGE_COLS,
                    Scope.TENANT, params, tenantId);
            case "catalog.edge.by.id.system" -> getById("catalog_item_edges", EDGE_COLS,
                    Scope.SYSTEM, params, tenantId);
            case "catalog.edge.active" -> edgeActive(Scope.TENANT, params, tenantId);
            case "catalog.edge.active.system" -> edgeActive(Scope.SYSTEM, params, tenantId);
            case "catalog.edges.current.by.child" -> edgesCurrentByChild(params, tenantId);
            case "catalog.edges.system.index" -> edgesSystemIndex(params, tenantId);
            case "catalog.clone.edges.system" -> cloneEdges(Scope.TENANT_OR_SYSTEM, params, tenantId);
            case "catalog.clone.edges.tenant" -> cloneEdges(Scope.TENANT, params, tenantId);

            // --- Grants (READ) ---
            case "catalog.grants.by.type" -> grantsByType(params, tenantId);
            case "catalog.grants.by.id" -> getById("catalog_type_grants", GRANT_COLS,
                    Scope.TENANT, params, tenantId);
            case "catalog.grants.by.role" -> grantsByRole(params, tenantId);

            // --- Type relations (READ) ---
            case "catalog.type.relations.parents" -> typeRelationsBySide("child_type_id",
                    params, tenantId);
            case "catalog.type.relations.children" -> typeRelationsBySide("parent_type_id",
                    params, tenantId);
            case "catalog.type.relations.all" -> typeRelationsAll(params, tenantId);

            // --- Cross-plugin inbox (READ) ---
            case "catalog.cross_plugin_inbox.get" -> inboxGet("event_id", "event_id",
                    true, params, tenantId);
            case "catalog.cross_plugin_inbox.by_key" -> inboxGet("idempotency_key",
                    "idempotency_key", false, params, tenantId);

            // --- Types (WRITE) ---
            case "catalog.type.insert" -> insertType(Scope.TENANT, true, params, tenantId);
            case "catalog.type.insert.system" -> insertType(Scope.SYSTEM, false, params, tenantId);
            case "catalog.type.insert.mirror" -> insertType(Scope.SYSTEM_ROW, false, params, tenantId);
            case "catalog.type.update" -> updateType(Scope.TENANT, true, params, tenantId);
            case "catalog.type.update.system" -> updateType(Scope.SYSTEM, false, params, tenantId);
            case "catalog.type.update.mirror" -> updateType(Scope.SYSTEM_ROW, false, params, tenantId);
            case "catalog.clone.type.delete" -> deleteById("catalog_types", Scope.TENANT,
                    params, tenantId);

            // --- Grants (WRITE) ---
            case "catalog.grant.delete.by.type" -> deleteGrantByType(params, tenantId);
            case "catalog.grant.insert" -> insertGrant(params, tenantId);

            // --- Items (WRITE) ---
            case "catalog.item.insert" -> insertItem(Scope.TENANT, true, params, tenantId);
            case "catalog.item.insert.system" -> insertItem(Scope.SYSTEM, false, params, tenantId);
            case "catalog.item.insert.mirror" -> insertItem(Scope.SYSTEM_ROW, false, params, tenantId);
            case "catalog.item.close" -> closeItem(Scope.TENANT, params, tenantId);
            case "catalog.item.close.system" -> closeItem(Scope.SYSTEM, params, tenantId);
            case "catalog.item.update.mirror" -> updateItemFields(Scope.SYSTEM_ROW, ITEM_RET_COLS,
                    params, tenantId);
            case "catalog.sync.item.update" -> updateItemFields(Scope.TENANT, "id",
                    params, tenantId);
            case "catalog.clone.item.delete.by.type" -> deleteItemByType(params, tenantId);
            case "catalog.clone.item.move.type" -> moveItemType(params, tenantId);

            // --- Edges (WRITE) ---
            case "catalog.edge.insert" -> insertEdge(Scope.TENANT, true, params, tenantId);
            case "catalog.edge.insert.system" -> insertEdge(Scope.SYSTEM, false, params, tenantId);
            case "catalog.edge.insert.mirror" -> insertEdge(Scope.SYSTEM_ROW, false, params, tenantId);
            case "catalog.edge.close" -> closeEdge(Scope.TENANT, params, tenantId);
            case "catalog.edge.close.system" -> closeEdge(Scope.SYSTEM, params, tenantId);
            case "catalog.edge.update.mirror" -> updateEdgeFields(Scope.SYSTEM_ROW, EDGE_RET_COLS,
                    params, tenantId);
            case "catalog.sync.edge.update" -> updateEdgeFields(Scope.TENANT, "id",
                    params, tenantId);
            case "catalog.clone.edge.delete.by.parents" -> deleteEdgeByIdList("parent_item_id",
                    "parent_item_ids", params, tenantId);
            case "catalog.clone.edge.delete.by.children" -> deleteEdgeByIdList("child_item_id",
                    "child_item_ids", params, tenantId);

            // --- Type relations (WRITE) ---
            case "catalog.type.relation.delete.parents" -> deleteTypeRelations(
                    "child_type_id", Scope.TENANT, params, tenantId);
            case "catalog.type.relation.delete.children" -> deleteTypeRelations(
                    "parent_type_id", Scope.TENANT, params, tenantId);
            case "catalog.type.relation.delete.parents.system" -> deleteTypeRelations(
                    "child_type_id", Scope.SYSTEM, params, tenantId);
            case "catalog.type.relation.delete.children.system" -> deleteTypeRelations(
                    "parent_type_id", Scope.SYSTEM, params, tenantId);
            case "catalog.type.relation.insert" -> insertTypeRelation(Scope.TENANT, true,
                    params, tenantId);
            case "catalog.type.relation.insert.system" -> insertTypeRelation(Scope.SYSTEM, false,
                    params, tenantId);

            // --- Cross-plugin inbox & entity write (WRITE) ---
            case "catalog.cross_plugin_inbox.insert" -> insertInbox(params, tenantId);
            case "catalog.cross_plugin_write.insert" -> insertCrossPluginItem(params, tenantId);

            default -> throw new IllegalArgumentException("Unsupported catalog queryId: " + queryId);
        };
    }

    // ------------------------------------------------------------------
    // READ builders
    // ------------------------------------------------------------------

    private static PluginSqlQuery listTypes(Scope scope, boolean systemOnly, boolean filterCode,
                                            String orderBy, int defaultSize, int maxSize,
                                            Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> baseArgs = new ArrayList<>();
        addScopePredicate("t", scope, tenantId, where, baseArgs);
        if (systemOnly) {
            where.add("t.tenant_id IS NULL");
        }
        if (filterCode) {
            where.add("t.code = ?");
            baseArgs.add(params.get("code"));
        }
        return pagedSelect("catalog_types", TYPE_COLS, where, baseArgs, orderBy,
                defaultSize, maxSize, true, params);
    }

    private static PluginSqlQuery getById(String table, String cols, Scope scope,
                                          Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", scope, tenantId, where, args);
        where.add("t.id = ?");
        args.add(toUuid(params.get("id")));
        String sql = "SELECT " + cols + " FROM " + table + " t WHERE "
                + String.join(" AND ", where) + " LIMIT 1";
        return PluginSqlQuery.read(sql, args);
    }

    private static PluginSqlQuery itemsByType(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, where, args);
        where.add("t.type_id = ?");
        args.add(toUuid(params.get("type_id")));
        addOptionalEq("t.status", params.get("status"), where, args);
        addEffectiveAt("t", params.get("as_of"), where, args);
        addSearch(params.get("q"), where, args);
        return pagedSelect("catalog_items", ITEM_COLS, where, args,
                "t.sort_order ASC, t.code ASC", 50, 200, true, params);
    }

    private static PluginSqlQuery itemsSystemByType(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, where, args);
        where.add("t.tenant_id IS NULL");
        where.add("t.type_id = ?");
        args.add(toUuid(params.get("type_id")));
        addOptionalEq("t.status", params.get("status"), where, args);
        addEffectiveAt("t", params.get("as_of"), where, args);
        return pagedSelect("catalog_items", ITEM_COLS, where, args,
                "t.sort_order ASC, t.code ASC", 2000, 2000, true, params);
    }

    private static PluginSqlQuery itemsByIds(int defaultSize, int maxSize,
                                             Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, where, args);
        addUuidIn("t.id", params.get("ids"), where, args);
        return pagedSelect("catalog_items", ITEM_COLS, where, args,
                "t.id ASC", defaultSize, maxSize, true, params);
    }

    private static PluginSqlQuery itemsByCode(Scope scope, String orderBy,
                                              Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", scope, tenantId, where, args);
        where.add("t.type_id = ?");
        args.add(toUuid(params.get("type_id")));
        where.add("t.code = ?");
        args.add(params.get("code"));
        addEffectiveAt("t", params.get("as_of"), where, args);
        return pagedSelect("catalog_items", ITEM_COLS, where, args,
                orderBy, 10, 10, true, params);
    }

    private static PluginSqlQuery itemsByVersionGroup(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, where, args);
        where.add("t.version_group_id = ?");
        args.add(toUuid(params.get("version_group_id")));
        return pagedSelect("catalog_items", ITEM_COLS, where, args,
                "t.version DESC", 50, 50, true, params);
    }

    private static PluginSqlQuery currentItemByCode(Scope scope, boolean systemOnly,
                                                    Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", scope, tenantId, where, args);
        if (systemOnly) {
            where.add("t.tenant_id IS NULL");
        }
        where.add("t.type_id = ?");
        args.add(toUuid(params.get("type_id")));
        where.add("t.code = ?");
        args.add(params.get("code"));
        where.add("t.valid_to IS NULL");
        return pagedSelect("catalog_items", ITEM_COLS, where, args,
                "t.id ASC", 10, 10, true, params);
    }

    private static PluginSqlQuery visibleCurrentByLowerField(String column, String param,
                                                             Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, where, args);
        where.add("t.type_id = ?");
        args.add(toUuid(params.get("type_id")));
        where.add("LOWER(t." + column + ") = LOWER(?)");
        args.add(params.get(param));
        where.add("t.valid_to IS NULL");
        return pagedSelect("catalog_items", ITEM_COLS, where, args,
                "t.id ASC", 10, 10, true, params);
    }

    private static PluginSqlQuery itemsAdminMerged(Map<String, ?> params, UUID tenantId) {
        List<String> innerWhere = new ArrayList<>();
        List<Object> innerArgs = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, innerWhere, innerArgs);
        innerWhere.add("t.type_id = ?");
        innerArgs.add(toUuid(params.get("type_id")));
        addOptionalEq("t.status", params.get("status"), innerWhere, innerArgs);
        addEffectiveAt("t", params.get("as_of"), innerWhere, innerArgs);
        addSearch(params.get("q"), innerWhere, innerArgs);

        String inner = "SELECT DISTINCT ON (t.code) t.* FROM catalog_items t WHERE "
                + String.join(" AND ", innerWhere)
                + " ORDER BY t.code ASC, (t.tenant_id IS NULL) ASC";

        List<String> outerWhere = new ArrayList<>();
        List<Object> outerArgs = new ArrayList<>();
        if (params.get("parent_id") != null) {
            addEdgeExists("merged", "parent_item_id", toUuid(params.get("parent_id")),
                    params.get("as_of"), tenantId, outerWhere, outerArgs);
        }
        if (params.get("relation_type") != null && !String.valueOf(params.get("relation_type")).isBlank()) {
            addEdgeExists("merged", "relation_type", String.valueOf(params.get("relation_type")),
                    params.get("as_of"), tenantId, outerWhere, outerArgs);
        }

        String outerWhereClause = outerWhere.isEmpty() ? "" : " WHERE " + String.join(" AND ", outerWhere);
        String orderBy = adminDynamicOrder(params);
        int[] slice = pageSlice(params, 50, 200, true);

        List<Object> countArgs = new ArrayList<>(innerArgs);
        countArgs.addAll(outerArgs);
        List<Object> sqlArgs = new ArrayList<>(countArgs);
        sqlArgs.add(slice[0]);
        sqlArgs.add(slice[1]);

        String sql = "SELECT " + ITEM_MERGED_COLS + " FROM (" + inner + ") merged"
                + outerWhereClause + " ORDER BY " + orderBy + " LIMIT ? OFFSET ?";
        String countSql = "SELECT count(*) AS \"total\" FROM (" + inner + ") merged" + outerWhereClause;
        return PluginSqlQuery.readPage(sql, countSql, sqlArgs, countArgs);
    }

    private static PluginSqlQuery itemsMergedOptions(Map<String, ?> params, UUID tenantId) {
        List<String> innerWhere = new ArrayList<>();
        List<Object> innerArgs = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, innerWhere, innerArgs);
        innerWhere.add("t.type_id = ?");
        innerArgs.add(toUuid(params.get("type_id")));
        addEffectiveAt("t", params.get("as_of"), innerWhere, innerArgs);
        addSearch(params.get("q"), innerWhere, innerArgs);

        String inner = "SELECT DISTINCT ON (t.code) t.* FROM catalog_items t WHERE "
                + String.join(" AND ", innerWhere)
                + " ORDER BY t.code ASC, (t.tenant_id IS NULL) ASC";

        List<String> outerWhere = new ArrayList<>();
        List<Object> outerArgs = new ArrayList<>();
        outerWhere.add("merged.status = 'ACTIVE'");
        if (params.get("parent_id") != null) {
            addEdgeExists("merged", "parent_item_id", toUuid(params.get("parent_id")),
                    params.get("as_of"), tenantId, outerWhere, outerArgs);
        }

        String outerWhereClause = " WHERE " + String.join(" AND ", outerWhere);
        int[] slice = pageSlice(params, 20, 100, true);

        List<Object> countArgs = new ArrayList<>(innerArgs);
        countArgs.addAll(outerArgs);
        List<Object> sqlArgs = new ArrayList<>(countArgs);
        sqlArgs.add(slice[0]);
        sqlArgs.add(slice[1]);

        String sql = "SELECT " + ITEM_MERGED_COLS + " FROM (" + inner + ") merged"
                + outerWhereClause + " ORDER BY merged.code ASC LIMIT ? OFFSET ?";
        String countSql = "SELECT count(*) AS \"total\" FROM (" + inner + ") merged" + outerWhereClause;
        return PluginSqlQuery.readPage(sql, countSql, sqlArgs, countArgs);
    }

    private static PluginSqlQuery itemsSystemCodes(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, where, args);
        where.add("t.type_id = ?");
        args.add(toUuid(params.get("type_id")));
        addStringIn("t.code", params.get("codes"), where, args);
        where.add("t.tenant_id IS NULL");
        addEffectiveAt("t", params.get("as_of"), where, args);
        where.add("t.status = ?");
        args.add(params.get("status"));
        return pagedSelect("catalog_items", "t.code", where, args,
                "t.id ASC", 1000, 1000, true, params);
    }

    private static PluginSqlQuery itemsExport(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, where, args);
        where.add("t.type_id = ?");
        args.add(toUuid(params.get("type_id")));
        addOptionalEq("t.status", params.get("status"), where, args);
        addEffectiveAt("t", params.get("as_of"), where, args);
        addSearch(params.get("q"), where, args);
        if (params.get("parent_id") != null) {
            addEdgeExists("t", "parent_item_id", toUuid(params.get("parent_id")),
                    params.get("as_of"), tenantId, where, args);
        }
        if (params.get("relation_type") != null && !String.valueOf(params.get("relation_type")).isBlank()) {
            addEdgeExists("t", "relation_type", String.valueOf(params.get("relation_type")),
                    params.get("as_of"), tenantId, where, args);
        }
        return pagedSelect("catalog_items", ITEM_COLS, where, args,
                "t.code ASC, t.version DESC", 20000, 20000, true, params);
    }

    private static PluginSqlQuery itemsDescendantsTree(Map<String, ?> params, UUID tenantId) {
        UUID rootId = toUuid(params.get("root_id"));
        Instant asOf = toInstant(params.get("as_of"));
        int requestedDepth = intParam(params, "max_depth", 100);
        int maxDepth = Math.max(1, Math.min(1000, requestedDepth));

        List<Object> args = new ArrayList<>();
        StringBuilder inner = new StringBuilder(
                "SELECT e.child_item_id AS id, 1 AS depth FROM catalog_item_edges e "
                + "WHERE e.parent_item_id = ? AND e.valid_from <= ? "
                + "AND (e.valid_to IS NULL OR e.valid_to > ?) AND e.status = 'ACTIVE'");
        args.add(rootId);
        args.add(asOf);
        args.add(asOf);
        appendTenantOrSystemAnd("e", tenantId, inner, args);

        StringBuilder recursive = new StringBuilder(
                " UNION ALL SELECT e.child_item_id, s.depth + 1 FROM catalog_item_edges e "
                + "JOIN subtree s ON e.parent_item_id = s.id "
                + "WHERE e.valid_from <= ? AND (e.valid_to IS NULL OR e.valid_to > ?) "
                + "AND e.status = 'ACTIVE'");
        args.add(asOf);
        args.add(asOf);
        appendTenantOrSystemAnd("e", tenantId, recursive, args);
        recursive.append(" AND s.depth < ?");
        args.add(maxDepth);

        StringBuilder outer = new StringBuilder("WITH RECURSIVE subtree AS (")
                .append(inner).append(recursive).append(") SELECT ").append(ITEM_COLS)
                .append(" FROM catalog_items t JOIN subtree s ON s.id = t.id WHERE ");
        if (tenantId == null) {
            outer.append("t.tenant_id IS NULL");
        } else {
            outer.append("(t.tenant_id IS NULL OR t.tenant_id = ?)");
            args.add(tenantId);
        }
        outer.append(" ORDER BY t.id ASC");
        return PluginSqlQuery.read(outer.toString(), args);
    }

    private static PluginSqlQuery itemsSystemIndex(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, where, args);
        where.add("t.tenant_id IS NULL");
        where.add("t.valid_to IS NULL");
        return pagedSelect("catalog_items", "t.id, t.type_id, t.code", where, args,
                "t.id ASC", 20000, 20000, true, params);
    }

    private static PluginSqlQuery cloneItems(Scope scope, Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", scope, tenantId, where, args);
        where.add("t.type_id = ?");
        args.add(toUuid(params.get("type_id")));
        return pagedSelect("catalog_items", ITEM_CLONE_COLS, where, args,
                "t.version_group_id ASC, t.version ASC", 2000, 20000, true, params);
    }

    private static PluginSqlQuery edgesBySingleSide(String column, String param, int defaultSize,
                                                    int maxSize, Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, where, args);
        where.add("t." + column + " = ?");
        args.add(toUuid(params.get(param)));
        addOptionalEq("t.status", params.get("status"), where, args);
        addEffectiveAt("t", params.get("as_of"), where, args);
        return pagedSelect("catalog_item_edges", EDGE_COLS, where, args,
                "t.sort_order ASC", defaultSize, maxSize, true, params);
    }

    private static PluginSqlQuery edgesByIdList(String column, String param, String orderBy,
                                                int defaultSize, int maxSize,
                                                Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, where, args);
        addUuidIn("t." + column, params.get(param), where, args);
        addOptionalEq("t.status", params.get("status"), where, args);
        addEffectiveAt("t", params.get("as_of"), where, args);
        return pagedSelect("catalog_item_edges", EDGE_COLS, where, args,
                orderBy, defaultSize, maxSize, true, params);
    }

    private static PluginSqlQuery edgesParentsWithChildren(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, where, args);
        addUuidIn("t.parent_item_id", params.get("parent_item_ids"), where, args);
        where.add("t.status = ?");
        args.add(params.get("status"));
        addEffectiveAt("t", params.get("as_of"), where, args);
        String whereClause = " WHERE " + String.join(" AND ", where);
        int[] slice = pageSlice(params, 1000, 1000, true);
        List<Object> sqlArgs = new ArrayList<>(args);
        sqlArgs.add(slice[0]);
        sqlArgs.add(slice[1]);
        String sql = "SELECT DISTINCT t.parent_item_id FROM catalog_item_edges t"
                + whereClause + " LIMIT ? OFFSET ?";
        String countSql = "SELECT count(*) AS \"total\" FROM (SELECT DISTINCT t.parent_item_id "
                + "FROM catalog_item_edges t" + whereClause + ") d";
        return PluginSqlQuery.readPage(sql, countSql, sqlArgs, args);
    }

    private static PluginSqlQuery edgeActive(Scope scope, Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", scope, tenantId, where, args);
        where.add("t.parent_item_id = ?");
        args.add(toUuid(params.get("parent_item_id")));
        where.add("t.child_item_id = ?");
        args.add(toUuid(params.get("child_item_id")));
        where.add("t.relation_type = ?");
        args.add(params.get("relation_type"));
        where.add("t.valid_to IS NULL");
        return pagedSelect("catalog_item_edges", EDGE_COLS, where, args,
                "t.id ASC", 10, 10, true, params);
    }

    private static PluginSqlQuery edgesCurrentByChild(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, where, args);
        where.add("t.child_item_id = ?");
        args.add(toUuid(params.get("child_item_id")));
        where.add("t.status = ?");
        args.add(params.get("status"));
        where.add("t.valid_to IS NULL");
        return pagedSelect("catalog_item_edges", EDGE_COLS, where, args,
                "t.id ASC", 1000, 1000, true, params);
    }

    private static PluginSqlQuery edgesSystemIndex(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, where, args);
        where.add("t.tenant_id IS NULL");
        where.add("t.valid_to IS NULL");
        addOptionalEq("t.relation_type", params.get("relation_type"), where, args);
        return pagedSelect("catalog_item_edges",
                "t.id, t.parent_item_id, t.child_item_id, t.relation_type, t.sort_order, t.status",
                where, args, "t.id ASC", 20000, 20000, true, params);
    }

    private static PluginSqlQuery cloneEdges(Scope scope, Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", scope, tenantId, where, args);
        return pagedSelect("catalog_item_edges", EDGE_CLONE_COLS, where, args,
                "t.created_at ASC", 2000, 20000, true, params);
    }

    private static PluginSqlQuery grantsByType(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT, tenantId, where, args);
        where.add("t.type_id = ?");
        args.add(toUuid(params.get("type_id")));
        return pagedSelect("catalog_type_grants", GRANT_COLS, where, args,
                "t.role_code ASC", 100, 100, true, params);
    }

    private static PluginSqlQuery grantsByRole(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT, tenantId, where, args);
        where.add("t.type_id = ?");
        args.add(toUuid(params.get("type_id")));
        where.add("t.role_code = ?");
        args.add(params.get("role_code"));
        return pagedSelect("catalog_type_grants", GRANT_COLS, where, args,
                "t.id ASC", 10, 10, true, params);
    }

    private static PluginSqlQuery typeRelationsBySide(String column, Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, where, args);
        where.add("t." + column + " = ?");
        args.add(toUuid(params.get("type_id")));
        return pagedSelect("catalog_type_relations", RELATION_COLS, where, args,
                "t.relation_type ASC, t.sort_order ASC, t.created_at ASC", 20, 2000, false, params);
    }

    private static PluginSqlQuery typeRelationsAll(Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT_OR_SYSTEM, tenantId, where, args);
        return pagedSelect("catalog_type_relations", RELATION_COLS, where, args,
                "t.relation_type ASC", 20, 20000, false, params);
    }

    private static PluginSqlQuery inboxGet(String column, String param, boolean uuid,
                                           Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", Scope.TENANT, tenantId, where, args);
        where.add("t." + column + " = ?");
        args.add(uuid ? toUuid(params.get(param)) : params.get(param));
        return pagedSelect("plg_catalog_cross_plugin_inbox", INBOX_COLS, where, args,
                "t.event_id ASC", 1, 1, false, params);
    }

    // ------------------------------------------------------------------
    // WRITE builders
    // ------------------------------------------------------------------

    private static PluginSqlQuery insertType(Scope scope, boolean withSystemTypeId,
                                             Map<String, ?> params, UUID tenantId) {
        List<FieldSpec> specs = new ArrayList<>(List.of(
                new FieldSpec("code", "code", ValueKind.PLAIN, false, false),
                new FieldSpec("name_key", "name_key", ValueKind.PLAIN, false, false),
                new FieldSpec("description_key", "description_key", ValueKind.PLAIN, true, true),
                new FieldSpec("hierarchy_mode", "hierarchy_mode", ValueKind.PLAIN, true, false),
                new FieldSpec("allowed_relations", "allowed_relations", ValueKind.VARCHAR_ARRAY, true, false),
                new FieldSpec("allowed_parent_types", "allowed_parent_types", ValueKind.VARCHAR_ARRAY, true, true),
                new FieldSpec("max_depth", "max_depth", ValueKind.PLAIN, true, true),
                new FieldSpec("min_parents", "min_parents", ValueKind.PLAIN, true, false),
                new FieldSpec("allow_free_text", "allow_free_text", ValueKind.PLAIN, true, false),
                new FieldSpec("versioned", "versioned", ValueKind.PLAIN, true, false),
                new FieldSpec("effective_dated", "effective_dated", ValueKind.PLAIN, true, false),
                new FieldSpec("attributes_schema", "attributes_schema", ValueKind.JSONB, true, true),
                new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                new FieldSpec("updated_at", "updated_at", ValueKind.INSTANT, true, false)));
        if (withSystemTypeId) {
            specs.add(new FieldSpec("system_type_id", "system_type_id", ValueKind.UUID, true, true));
        }
        return buildInsert("catalog_types", scope, specs, TYPE_RET_COLS, params, tenantId);
    }

    private static PluginSqlQuery updateType(Scope scope, boolean withSystemTypeId,
                                             Map<String, ?> params, UUID tenantId) {
        List<FieldSpec> specs = new ArrayList<>(List.of(
                new FieldSpec("code", "code", ValueKind.PLAIN, false, false),
                new FieldSpec("name_key", "name_key", ValueKind.PLAIN, false, false),
                new FieldSpec("description_key", "description_key", ValueKind.PLAIN, true, true),
                new FieldSpec("hierarchy_mode", "hierarchy_mode", ValueKind.PLAIN, true, false),
                new FieldSpec("allowed_relations", "allowed_relations", ValueKind.VARCHAR_ARRAY, true, false),
                new FieldSpec("allowed_parent_types", "allowed_parent_types", ValueKind.VARCHAR_ARRAY, true, true),
                new FieldSpec("max_depth", "max_depth", ValueKind.PLAIN, true, true),
                new FieldSpec("min_parents", "min_parents", ValueKind.PLAIN, true, false),
                new FieldSpec("allow_free_text", "allow_free_text", ValueKind.PLAIN, true, false),
                new FieldSpec("versioned", "versioned", ValueKind.PLAIN, true, false),
                new FieldSpec("effective_dated", "effective_dated", ValueKind.PLAIN, true, false),
                new FieldSpec("attributes_schema", "attributes_schema", ValueKind.JSONB, true, true),
                new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                new FieldSpec("updated_at", "updated_at", ValueKind.INSTANT, true, false)));
        if (withSystemTypeId) {
            specs.add(new FieldSpec("system_type_id", "system_type_id", ValueKind.UUID, true, true));
        }
        return buildUpdateById("catalog_types", scope, specs, TYPE_RET_COLS, params, tenantId);
    }

    private static PluginSqlQuery insertItem(Scope scope, boolean withSystemItemId,
                                             Map<String, ?> params, UUID tenantId) {
        List<FieldSpec> specs = new ArrayList<>(List.of(
                new FieldSpec("type_id", "type_id", ValueKind.UUID, false, false),
                new FieldSpec("version_group_id", "version_group_id", ValueKind.UUID, false, false),
                new FieldSpec("version", "version", ValueKind.PLAIN, false, false),
                new FieldSpec("code", "code", ValueKind.PLAIN, false, false),
                new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                new FieldSpec("name_en", "name_en", ValueKind.PLAIN, true, true),
                new FieldSpec("description", "description", ValueKind.PLAIN, true, true),
                new FieldSpec("attributes", "attributes", ValueKind.JSONB, true, true),
                new FieldSpec("sort_order", "sort_order", ValueKind.PLAIN, false, false),
                new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                new FieldSpec("valid_from", "valid_from", ValueKind.INSTANT, false, false),
                new FieldSpec("valid_to", "valid_to", ValueKind.INSTANT, true, true),
                new FieldSpec("supersedes_item_id", "supersedes_item_id", ValueKind.UUID, true, true),
                new FieldSpec("created_by", "created_by", ValueKind.UUID, true, true),
                new FieldSpec("created_at", "created_at", ValueKind.INSTANT, false, false),
                new FieldSpec("updated_by", "updated_by", ValueKind.UUID, true, true),
                new FieldSpec("updated_at", "updated_at", ValueKind.INSTANT, false, false)));
        if (withSystemItemId) {
            specs.add(new FieldSpec("system_item_id", "system_item_id", ValueKind.UUID, true, true));
        }
        return buildInsert("catalog_items", scope, specs, ITEM_RET_COLS, params, tenantId);
    }

    private static PluginSqlQuery closeItem(Scope scope, Map<String, ?> params, UUID tenantId) {
        List<FieldSpec> specs = List.of(
                new FieldSpec("valid_to", "valid_to", ValueKind.INSTANT, false, false),
                new FieldSpec("updated_at", "updated_at", ValueKind.INSTANT, false, false),
                new FieldSpec("updated_by", "updated_by", ValueKind.UUID, true, true));
        return buildUpdateById("catalog_items", scope, specs, ITEM_RET_COLS, params, tenantId);
    }

    private static PluginSqlQuery updateItemFields(Scope scope, String returningCols,
                                                   Map<String, ?> params, UUID tenantId) {
        List<FieldSpec> specs = List.of(
                new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                new FieldSpec("name_en", "name_en", ValueKind.PLAIN, true, true),
                new FieldSpec("description", "description", ValueKind.PLAIN, true, true),
                new FieldSpec("attributes", "attributes", ValueKind.JSONB, true, true),
                new FieldSpec("sort_order", "sort_order", ValueKind.PLAIN, false, false),
                new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                new FieldSpec("updated_at", "updated_at", ValueKind.INSTANT, false, false));
        return buildUpdateById("catalog_items", scope, specs, returningCols, params, tenantId);
    }

    private static PluginSqlQuery deleteItemByType(Map<String, ?> params, UUID tenantId) {
        return PluginSqlQuery.write(
                "DELETE FROM catalog_items WHERE tenant_id = ? AND type_id = ?",
                Arrays.asList(tenantId, toUuid(params.get("type_id"))));
    }

    private static PluginSqlQuery moveItemType(Map<String, ?> params, UUID tenantId) {
        return PluginSqlQuery.write(
                "UPDATE catalog_items SET type_id = ? WHERE tenant_id = ? AND type_id = ?",
                Arrays.asList(toUuid(params.get("to_type_id")), tenantId,
                        toUuid(params.get("from_type_id"))));
    }

    private static PluginSqlQuery insertEdge(Scope scope, boolean withTenantExtras,
                                             Map<String, ?> params, UUID tenantId) {
        List<FieldSpec> specs = new ArrayList<>(List.of(
                new FieldSpec("parent_item_id", "parent_item_id", ValueKind.UUID, false, false),
                new FieldSpec("child_item_id", "child_item_id", ValueKind.UUID, false, false),
                new FieldSpec("relation_type", "relation_type", ValueKind.PLAIN, false, false),
                new FieldSpec("sort_order", "sort_order", ValueKind.PLAIN, false, false),
                new FieldSpec("status", "status", ValueKind.PLAIN, false, false),
                new FieldSpec("valid_from", "valid_from", ValueKind.INSTANT, false, false),
                new FieldSpec("created_by", "created_by", ValueKind.UUID, true, true),
                new FieldSpec("created_at", "created_at", ValueKind.INSTANT, false, false)));
        if (withTenantExtras) {
            specs.add(new FieldSpec("system_edge_id", "system_edge_id", ValueKind.UUID, true, true));
            specs.add(new FieldSpec("valid_to", "valid_to", ValueKind.INSTANT, true, true));
        }
        return buildInsert("catalog_item_edges", scope, specs, EDGE_RET_COLS, params, tenantId);
    }

    private static PluginSqlQuery closeEdge(Scope scope, Map<String, ?> params, UUID tenantId) {
        List<FieldSpec> specs = List.of(
                new FieldSpec("valid_to", "valid_to", ValueKind.INSTANT, false, false));
        return buildUpdateById("catalog_item_edges", scope, specs, EDGE_RET_COLS, params, tenantId);
    }

    private static PluginSqlQuery updateEdgeFields(Scope scope, String returningCols,
                                                   Map<String, ?> params, UUID tenantId) {
        List<FieldSpec> specs = List.of(
                new FieldSpec("sort_order", "sort_order", ValueKind.PLAIN, false, false),
                new FieldSpec("status", "status", ValueKind.PLAIN, false, false));
        return buildUpdateById("catalog_item_edges", scope, specs, returningCols, params, tenantId);
    }

    private static PluginSqlQuery deleteEdgeByIdList(String column, String param,
                                                     Map<String, ?> params, UUID tenantId) {
        List<UUID> ids = toUuidList(params.get(param));
        if (ids.isEmpty()) {
            return PluginSqlQuery.write("DELETE FROM catalog_item_edges WHERE 1 = 0");
        }
        return PluginSqlQuery.write(
                "DELETE FROM catalog_item_edges WHERE tenant_id = ? AND " + column + " = ANY(?)",
                Arrays.asList(tenantId, ids));
    }

    private static PluginSqlQuery deleteGrantByType(Map<String, ?> params, UUID tenantId) {
        return PluginSqlQuery.write(
                "DELETE FROM catalog_type_grants WHERE tenant_id = ? AND type_id = ?",
                Arrays.asList(tenantId, toUuid(params.get("type_id"))));
    }

    private static PluginSqlQuery insertGrant(Map<String, ?> params, UUID tenantId) {
        List<FieldSpec> specs = List.of(
                new FieldSpec("type_id", "type_id", ValueKind.UUID, false, false),
                new FieldSpec("role_code", "role_code", ValueKind.PLAIN, false, false),
                new FieldSpec("can_read", "can_read", ValueKind.PLAIN, false, false),
                new FieldSpec("can_write", "can_write", ValueKind.PLAIN, false, false),
                new FieldSpec("created_at", "created_at", ValueKind.INSTANT, false, false),
                new FieldSpec("updated_at", "updated_at", ValueKind.INSTANT, false, false));
        return buildInsert("catalog_type_grants", Scope.TENANT, specs, GRANT_RET_COLS, params, tenantId);
    }

    private static PluginSqlQuery deleteTypeRelations(String column, Scope scope,
                                                      Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", scope, tenantId, where, args);
        where.add("t." + column + " = ?");
        args.add(toUuid(params.get("type_id")));
        where.add("t.relation_type = ?");
        args.add(params.get("relation_type"));
        return PluginSqlQuery.write(
                "DELETE FROM catalog_type_relations t WHERE " + String.join(" AND ", where), args);
    }

    private static PluginSqlQuery insertTypeRelation(Scope scope, boolean withSystemRelationId,
                                                     Map<String, ?> params, UUID tenantId) {
        List<FieldSpec> specs = new ArrayList<>(List.of(
                new FieldSpec("parent_type_id", "parent_type_id", ValueKind.UUID, false, false),
                new FieldSpec("child_type_id", "child_type_id", ValueKind.UUID, false, false),
                new FieldSpec("relation_type", "relation_type", ValueKind.PLAIN, false, false),
                new FieldSpec("sort_order", "sort_order", ValueKind.PLAIN, true, false),
                new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                new FieldSpec("created_at", "created_at", ValueKind.INSTANT, true, false),
                new FieldSpec("updated_at", "updated_at", ValueKind.INSTANT, true, false)));
        if (withSystemRelationId) {
            specs.add(new FieldSpec("system_relation_id", "system_relation_id", ValueKind.UUID, true, true));
        }
        return buildInsert("catalog_type_relations", scope, specs, RELATION_RET_COLS, params, tenantId);
    }

    private static PluginSqlQuery insertInbox(Map<String, ?> params, UUID tenantId) {
        List<FieldSpec> specs = List.of(
                new FieldSpec("event_id", "event_id", ValueKind.UUID, false, false),
                new FieldSpec("idempotency_key", "idempotency_key", ValueKind.PLAIN, false, false),
                new FieldSpec("target_entity", "target_entity", ValueKind.PLAIN, false, false),
                new FieldSpec("aggregate_id", "aggregate_id", ValueKind.PLAIN, true, true));
        return buildInsert("plg_catalog_cross_plugin_inbox", Scope.TENANT, specs,
                "event_id, aggregate_id", params, tenantId);
    }

    private static PluginSqlQuery insertCrossPluginItem(Map<String, ?> params, UUID tenantId) {
        List<FieldSpec> specs = List.of(
                new FieldSpec("id", "aggregate_id", ValueKind.UUID, false, false),
                new FieldSpec("type_id", "type_id", ValueKind.UUID, false, false),
                new FieldSpec("version_group_id", "version_group_id", ValueKind.UUID, false, false),
                new FieldSpec("version", "version", ValueKind.PLAIN, false, false),
                new FieldSpec("code", "code", ValueKind.PLAIN, false, false),
                new FieldSpec("name", "name", ValueKind.PLAIN, false, false),
                new FieldSpec("name_en", "name_en", ValueKind.PLAIN, true, true),
                new FieldSpec("description", "description", ValueKind.PLAIN, true, true),
                new FieldSpec("attributes", "attributes", ValueKind.JSONB, true, true),
                new FieldSpec("sort_order", "sort_order", ValueKind.PLAIN, true, false),
                new FieldSpec("status", "status", ValueKind.PLAIN, true, false),
                new FieldSpec("valid_from", "valid_from", ValueKind.INSTANT, true, false),
                new FieldSpec("valid_to", "valid_to", ValueKind.INSTANT, true, true),
                new FieldSpec("supersedes_item_id", "supersedes_item_id", ValueKind.UUID, true, true));
        return buildInsert("catalog_items", Scope.TENANT, specs,
                "id, type_id, code, name, status", params, tenantId);
    }

    private static PluginSqlQuery deleteById(String table, Scope scope,
                                             Map<String, ?> params, UUID tenantId) {
        List<String> where = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        addScopePredicate("t", scope, tenantId, where, args);
        where.add("t.id = ?");
        args.add(toUuid(params.get("id")));
        return PluginSqlQuery.write(
                "DELETE FROM " + table + " t WHERE " + String.join(" AND ", where), args);
    }

    // ------------------------------------------------------------------
    // Shared SQL assembly helpers
    // ------------------------------------------------------------------

    private static PluginSqlQuery pagedSelect(String table, String cols, List<String> where,
                                              List<Object> baseArgs, String orderBy,
                                              int defaultSize, int maxSize, boolean hasPageSpec,
                                              Map<String, ?> params) {
        String whereClause = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        int[] slice = pageSlice(params, defaultSize, maxSize, hasPageSpec);
        List<Object> sqlArgs = new ArrayList<>(baseArgs);
        sqlArgs.add(slice[0]);
        sqlArgs.add(slice[1]);
        String sql = "SELECT " + cols + " FROM " + table + " t" + whereClause
                + " ORDER BY " + orderBy + " LIMIT ? OFFSET ?";
        String countSql = "SELECT count(*) AS \"total\" FROM " + table + " t" + whereClause;
        return PluginSqlQuery.readPage(sql, countSql, sqlArgs, baseArgs);
    }

    private static PluginSqlQuery buildInsert(String table, Scope scope, List<FieldSpec> specs,
                                              String returningCols, Map<String, ?> params, UUID tenantId) {
        List<String> columns = new ArrayList<>();
        List<String> placeholders = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        for (FieldSpec spec : specs) {
            if (!params.containsKey(spec.param())) {
                if (spec.optional()) {
                    continue;
                }
            }
            Object raw = params.get(spec.param());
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
            }
            columns.add(spec.column());
            placeholders.add(placeholder(spec.kind()));
            args.add(convert(raw, spec.kind()));
        }
        columns.add("tenant_id");
        if (scope == Scope.TENANT) {
            placeholders.add("?");
            args.add(tenantId);
        } else {
            placeholders.add("NULL");
        }
        String sql = "INSERT INTO " + table + " (" + String.join(", ", columns) + ") VALUES ("
                + String.join(", ", placeholders) + ") RETURNING " + returningCols;
        return PluginSqlQuery.writeReturning(sql, args);
    }

    private static PluginSqlQuery buildUpdateById(String table, Scope scope, List<FieldSpec> specs,
                                                  String returningCols, Map<String, ?> params, UUID tenantId) {
        List<String> assignments = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        for (FieldSpec spec : specs) {
            if (!params.containsKey(spec.param())) {
                if (spec.optional()) {
                    continue;
                }
            }
            Object raw = params.get(spec.param());
            if (raw == null) {
                if (spec.allowNull()) {
                    assignments.add(spec.column() + " = " + placeholder(spec.kind()));
                    args.add(null);
                    continue;
                }
                if (spec.optional()) {
                    continue;
                }
            }
            assignments.add(spec.column() + " = " + placeholder(spec.kind()));
            args.add(convert(raw, spec.kind()));
        }
        List<String> where = new ArrayList<>();
        addScopePredicate("t", scope, tenantId, where, args);
        where.add("t.id = ?");
        args.add(toUuid(params.get("id")));
        String sql = "UPDATE " + table + " t SET " + String.join(", ", assignments)
                + " WHERE " + String.join(" AND ", where)
                + " RETURNING " + returningCols;
        return PluginSqlQuery.writeReturning(sql, args);
    }

    private static void addScopePredicate(String alias, Scope scope, UUID tenantId,
                                          List<String> where, List<Object> args) {
        switch (scope) {
            case SYSTEM -> {
                // System scope executes inside the system schema without tenant_id predicate.
            }
            case SYSTEM_ROW -> where.add(alias + ".tenant_id IS NULL");
            case TENANT -> {
                where.add(alias + ".tenant_id = ?");
                args.add(tenantId);
            }
            case TENANT_OR_SYSTEM -> {
                if (tenantId == null) {
                    where.add(alias + ".tenant_id IS NULL");
                } else {
                    where.add("(" + alias + ".tenant_id IS NULL OR " + alias + ".tenant_id = ?)");
                    args.add(tenantId);
                }
            }
        }
    }

    private static void appendTenantOrSystemAnd(String alias, UUID tenantId,
                                                StringBuilder sql, List<Object> args) {
        if (tenantId == null) {
            sql.append(" AND ").append(alias).append(".tenant_id IS NULL");
        } else {
            sql.append(" AND (").append(alias).append(".tenant_id IS NULL OR ")
                    .append(alias).append(".tenant_id = ?)");
            args.add(tenantId);
        }
    }

    private static void addEdgeExists(String outerAlias, String filterColumn, Object filterValue,
                                      Object asOfParam, UUID tenantId,
                                      List<String> where, List<Object> args) {
        Instant asOf = toInstant(asOfParam);
        StringBuilder sb = new StringBuilder(
                "EXISTS (SELECT 1 FROM catalog_item_edges e WHERE e.child_item_id = ")
                .append(outerAlias).append(".id AND e.").append(filterColumn).append(" = ? "
                        + "AND e.valid_from <= ? AND (e.valid_to IS NULL OR e.valid_to > ?) "
                        + "AND e.status = 'ACTIVE'");
        args.add(filterValue);
        args.add(asOf);
        args.add(asOf);
        appendTenantOrSystemAnd("e", tenantId, sb, args);
        sb.append(")");
        where.add(sb.toString());
    }

    private static void addEffectiveAt(String alias, Object asOfParam,
                                       List<String> where, List<Object> args) {
        Instant asOf = toInstant(asOfParam);
        if (asOf == null) {
            return;
        }
        where.add("(" + alias + ".valid_from <= ? AND (" + alias + ".valid_to IS NULL OR "
                + alias + ".valid_to > ?))");
        args.add(asOf);
        args.add(asOf);
    }

    private static void addOptionalEq(String column, Object value,
                                      List<String> where, List<Object> args) {
        if (value == null) {
            return;
        }
        where.add(column + " = ?");
        args.add(value);
    }

    private static void addSearch(Object qParam, List<String> where, List<Object> args) {
        if (qParam == null) {
            return;
        }
        String text = String.valueOf(qParam);
        if (text.isEmpty()) {
            return;
        }
        String pattern = "%" + text + "%";
        where.add("(t.code ILIKE ? OR t.name ILIKE ?)");
        args.add(pattern);
        args.add(pattern);
    }

    private static void addUuidIn(String column, Object raw, List<String> where, List<Object> args) {
        List<UUID> ids = toUuidList(raw);
        if (ids.isEmpty()) {
            where.add("1 = 0");
        } else {
            where.add(column + " = ANY(?)");
            args.add(ids);
        }
    }

    private static void addStringIn(String column, Object raw, List<String> where, List<Object> args) {
        List<String> values = toStringList(raw);
        if (values.isEmpty()) {
            where.add("1 = 0");
        } else {
            where.add(column + " = ANY(?)");
            args.add(values);
        }
    }

    private static String adminDynamicOrder(Map<String, ?> params) {
        Object sortObj = params.get("sort");
        if (sortObj == null) {
            return "merged.code ASC";
        }
        String field = String.valueOf(sortObj).trim();
        if (field.isEmpty() || !ADMIN_SORT_FIELDS.contains(field)) {
            return "merged.code ASC";
        }
        Object dirObj = params.get("direction");
        String dir = dirObj != null && "desc".equalsIgnoreCase(String.valueOf(dirObj).trim())
                ? "DESC" : "ASC";
        return "merged." + field + " " + dir + ", merged.id ASC";
    }

    private static int[] pageSlice(Map<String, ?> params, int defaultSize, int maxSize,
                                   boolean hasPageSpec) {
        int size = hasPageSpec ? intParam(params, "size", defaultSize) : defaultSize;
        size = Math.max(1, Math.min(size, Math.max(1, maxSize)));
        int page = hasPageSpec ? Math.max(0, intParam(params, "page", 0)) : 0;
        return new int[] {size, page * size};
    }

    private static int intParam(Map<String, ?> params, String key, int fallback) {
        Object value = params.get(key);
        if (value == null) {
            return fallback;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static String placeholder(ValueKind kind) {
        return switch (kind) {
            case JSONB -> "CAST(? AS jsonb)";
            case VARCHAR_ARRAY -> "CAST(? AS varchar[])";
            default -> "?";
        };
    }

    private static Object convert(Object raw, ValueKind kind) {
        if (raw == null) {
            return null;
        }
        return switch (kind) {
            case UUID -> toUuid(raw);
            case INSTANT -> toInstant(raw);
            case JSONB -> raw instanceof JsonNode node ? node.toString() : String.valueOf(raw);
            case VARCHAR_ARRAY -> toStringList(raw);
            case PLAIN -> raw;
        };
    }

    private static UUID toUuid(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof UUID uuid) {
            return uuid;
        }
        return UUID.fromString(String.valueOf(value).trim());
    }

    private static Instant toInstant(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Instant instant) {
            return instant;
        }
        if (value instanceof OffsetDateTime odt) {
            return odt.toInstant();
        }
        String text = String.valueOf(value).trim();
        try {
            return Instant.parse(text);
        } catch (DateTimeParseException ignored) {
            return OffsetDateTime.parse(text).toInstant();
        }
    }

    private static List<UUID> toUuidList(Object raw) {
        if (raw == null) {
            return List.of();
        }
        List<UUID> out = new ArrayList<>();
        if (raw instanceof Collection<?> col) {
            for (Object item : col) {
                if (item != null) {
                    out.add(toUuid(item));
                }
            }
        } else if (raw instanceof Object[] arr) {
            for (Object item : arr) {
                if (item != null) {
                    out.add(toUuid(item));
                }
            }
        } else {
            out.add(toUuid(raw));
        }
        return out;
    }

    private static List<String> toStringList(Object raw) {
        if (raw == null) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        if (raw instanceof Collection<?> col) {
            for (Object item : col) {
                if (item != null) {
                    out.add(String.valueOf(item));
                }
            }
        } else if (raw instanceof String[] arr) {
            out.addAll(Arrays.asList(arr));
        } else if (raw instanceof Object[] arr) {
            for (Object item : arr) {
                if (item != null) {
                    out.add(String.valueOf(item));
                }
            }
        } else {
            out.add(String.valueOf(raw));
        }
        return out;
    }
}
