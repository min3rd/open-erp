package com.vn9melody.openerp.plugins.catalog.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.catalog.api.CatalogHierarchyMode;
import com.vn9melody.openerp.plugins.catalog.api.CatalogRelationType;
import com.vn9melody.openerp.plugins.catalog.api.CatalogStatus;
import com.vn9melody.openerp.plugins.catalog.entity.CatalogItem;
import com.vn9melody.openerp.plugins.catalog.entity.CatalogItemEdge;
import com.vn9melody.openerp.plugins.catalog.entity.CatalogType;
import com.vn9melody.openerp.plugins.catalog.entity.CatalogTypeGrant;
import com.vn9melody.openerp.plugins.catalog.entity.CatalogTypeRelation;
import com.vn9melody.openerp.plugins.catalog.entity.CrossPluginInbox;
import com.vn9melody.openerp.plugins.catalog.repository.CatalogQuery;
import java.lang.reflect.Field;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Builds typed {@link CatalogQuery} statements for the catalog's query ids.
 *
 * <p>Every identifier in an HQL/JPQL string is an {@code @Entity} name or a
 * mapped field path. Every caller value is a named, bound parameter. No table
 * name, column name or SQL text is produced (ADR-S21-004 1.5 option (b),
 * AC-S21-08/19, AGENTS.md #24). Writes carry the entity class and a field-name
 * map; the executor applies them to real managed entities.</p>
 */
public final class CatalogTypedQueries {

    private static final String ITEM = "CatalogItem";
    private static final String TYPE = "CatalogType";
    private static final String EDGE = "CatalogItemEdge";
    private static final String GRANT = "CatalogTypeGrant";
    private static final String RELATION = "CatalogTypeRelation";
    private static final String INBOX = "CrossPluginInbox";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final Set<String> ADMIN_SORT_FIELDS = Set.of(
            "code", "name", "sortOrder", "status", "validFrom", "version", "createdAt");

    private enum Scope { TENANT, TENANT_OR_SYSTEM, SYSTEM, SYSTEM_ROW }

    private static final class B {
        final Map<String, Object> values = new LinkedHashMap<>();

        String bind(Object value) {
            String key = "p" + values.size();
            values.put(key, value);
            return ":" + key;
        }
    }

    private CatalogTypedQueries() {
    }

    public static CatalogQuery build(String queryId, Map<String, ?> rawParams, UUID tenantId) {
        Map<String, ?> params = rawParams == null ? Map.of() : rawParams;
        return switch (queryId) {
            // --- Types (READ) ---
            case "catalog.types.visible" -> listTypes(Scope.TENANT_OR_SYSTEM, false, false,
                    "t.code ASC", 500, 500, params, tenantId);
            case "catalog.types.system" -> listTypes(Scope.TENANT_OR_SYSTEM, true, false,
                    "t.code ASC", 500, 500, params, tenantId);
            case "catalog.types.by.code" -> listTypes(Scope.TENANT_OR_SYSTEM, false, true,
                    "t.tenantId ASC", 10, 10, params, tenantId);
            case "catalog.types.by.id" -> getById(TYPE, CatalogType.class, Scope.TENANT_OR_SYSTEM,
                    params, tenantId);

            // --- Items (READ) ---
            case "catalog.items.by.type" -> itemsByType(params, tenantId);
            case "catalog.items.system.by.type" -> itemsSystemByType(params, tenantId);
            case "catalog.items.by.id" -> getById(ITEM, CatalogItem.class, Scope.TENANT_OR_SYSTEM,
                    params, tenantId);
            case "catalog.items.by.ids" -> itemsByIds(500, 500, params, tenantId);
            case "catalog.items.by.ids.export" -> itemsByIds(20000, 20000, params, tenantId);
            case "catalog.items.by.code" -> itemsByCode(Scope.TENANT_OR_SYSTEM, "t.tenantId ASC",
                    params, tenantId);
            case "catalog.items.system.code" -> itemsByCode(Scope.SYSTEM, "t.id ASC", params, tenantId);
            case "catalog.items.by.version.group" -> itemsByVersionGroup(params, tenantId);
            case "catalog.item.current.by.code" -> currentItemByCode(Scope.TENANT, false, params, tenantId);
            case "catalog.item.current.by.code.system" ->
                    currentItemByCode(Scope.TENANT_OR_SYSTEM, true, params, tenantId);
            case "catalog.item.visible.current.by.code" -> visibleCurrentByField("code", "code", params, tenantId);
            case "catalog.item.visible.current.by.name" -> visibleCurrentByField("name", "name", params, tenantId);
            case "catalog.items.admin" -> itemsMerged(params, tenantId, false);
            case "catalog.items.merged.options" -> itemsMerged(params, tenantId, true);
            case "catalog.items.system.codes" -> itemsSystemCodes(params, tenantId);
            case "catalog.items.export" -> itemsExport(params, tenantId);
            case "catalog.items.descendants" -> itemsDescendants(params, tenantId);
            case "catalog.items.system.index" -> itemsSystemIndex(params, tenantId);
            case "catalog.clone.items.system" -> cloneItems(Scope.TENANT_OR_SYSTEM, params, tenantId);
            case "catalog.clone.items.tenant" -> cloneItems(Scope.TENANT, params, tenantId);

            // --- Edges (READ) ---
            case "catalog.edges.by.child" -> edgesBySingleSide("childItemId", "child_item_id",
                    50, 100, params, tenantId);
            case "catalog.edges.by.parent" -> edgesBySingleSide("parentItemId", "parent_item_id",
                    500, 500, params, tenantId);
            case "catalog.edges.by.children" -> edgesByIdList("childItemId", "child_item_ids",
                    "t.sortOrder ASC", 500, 500, params, tenantId);
            case "catalog.edges.by.children.export" -> edgesByIdList("childItemId", "child_item_ids",
                    "t.id ASC", 20000, 20000, params, tenantId);
            case "catalog.edges.by.parents" -> edgesByIdList("parentItemId", "parent_item_ids",
                    "t.sortOrder ASC", 500, 500, params, tenantId);
            case "catalog.edges.parents.with.children" -> edgesParentsWithChildren(params, tenantId);
            case "catalog.edge.by.id" -> getById(EDGE, CatalogItemEdge.class, Scope.TENANT, params, tenantId);
            case "catalog.edge.by.id.system" -> getById(EDGE, CatalogItemEdge.class, Scope.SYSTEM, params, tenantId);
            case "catalog.edge.active" -> edgeActive(Scope.TENANT, params, tenantId);
            case "catalog.edge.active.system" -> edgeActive(Scope.SYSTEM, params, tenantId);
            case "catalog.edges.current.by.child" -> edgesCurrentByChild(params, tenantId);
            case "catalog.edges.system.index" -> edgesSystemIndex(params, tenantId);
            case "catalog.clone.edges.system" -> cloneEdges(Scope.TENANT_OR_SYSTEM, params, tenantId);
            case "catalog.clone.edges.tenant" -> cloneEdges(Scope.TENANT, params, tenantId);

            // --- Grants (READ) ---
            case "catalog.grants.by.type" -> grantsByType(params, tenantId);
            case "catalog.grants.by.id" -> getById(GRANT, CatalogTypeGrant.class, Scope.TENANT, params, tenantId);
            case "catalog.grants.by.role" -> grantsByRole(params, tenantId);

            // --- Type relations (READ) ---
            case "catalog.type.relations.parents" -> typeRelationsBySide("childTypeId", params, tenantId);
            case "catalog.type.relations.children" -> typeRelationsBySide("parentTypeId", params, tenantId);
            case "catalog.type.relations.all" -> typeRelationsAll(params, tenantId);

            // --- Cross-plugin inbox (READ) ---
            case "catalog.cross_plugin_inbox.get" -> inboxGet("eventId", "event_id", params, tenantId);
            case "catalog.cross_plugin_inbox.by_key" -> inboxGet("idempotencyKey", "idempotency_key",
                    params, tenantId);

            // --- Types (WRITE) ---
            case "catalog.type.insert" -> insertType(Scope.TENANT, true, params, tenantId);
            case "catalog.type.insert.system" -> insertType(Scope.SYSTEM, false, params, tenantId);
            case "catalog.type.insert.mirror" -> insertType(Scope.SYSTEM_ROW, false, params, tenantId);
            case "catalog.type.update" -> updateType(Scope.TENANT, true, params, tenantId);
            case "catalog.type.update.system" -> updateType(Scope.SYSTEM, false, params, tenantId);
            case "catalog.type.update.mirror" -> updateType(Scope.SYSTEM_ROW, false, params, tenantId);
            case "catalog.clone.type.delete" -> deleteById(TYPE, Scope.TENANT, params, tenantId);

            // --- Grants (WRITE) ---
            case "catalog.grant.delete.by.type" -> deleteGrantByType(params, tenantId);
            case "catalog.grant.insert" -> insertGrant(params, tenantId);

            // --- Items (WRITE) ---
            case "catalog.item.insert" -> insertItem(Scope.TENANT, true, params, tenantId);
            case "catalog.item.insert.system" -> insertItem(Scope.SYSTEM, false, params, tenantId);
            case "catalog.item.insert.mirror" -> insertItem(Scope.SYSTEM_ROW, false, params, tenantId);
            case "catalog.item.close" -> closeItem(Scope.TENANT, params, tenantId);
            case "catalog.item.close.system" -> closeItem(Scope.SYSTEM, params, tenantId);
            case "catalog.item.update.mirror" -> updateItemFields(Scope.SYSTEM_ROW, params, tenantId);
            case "catalog.sync.item.update" -> updateItemFields(Scope.TENANT, params, tenantId);
            case "catalog.clone.item.delete.by.type" -> deleteItemByType(params, tenantId);
            case "catalog.clone.item.move.type" -> moveItemType(params, tenantId);

            // --- Edges (WRITE) ---
            case "catalog.edge.insert" -> insertEdge(Scope.TENANT, true, params, tenantId);
            case "catalog.edge.insert.system" -> insertEdge(Scope.SYSTEM, false, params, tenantId);
            case "catalog.edge.insert.mirror" -> insertEdge(Scope.SYSTEM_ROW, false, params, tenantId);
            case "catalog.edge.close" -> closeEdge(Scope.TENANT, params, tenantId);
            case "catalog.edge.close.system" -> closeEdge(Scope.SYSTEM, params, tenantId);
            case "catalog.edge.update.mirror" -> updateEdgeFields(Scope.SYSTEM_ROW, params, tenantId);
            case "catalog.sync.edge.update" -> updateEdgeFields(Scope.TENANT, params, tenantId);
            case "catalog.clone.edge.delete.by.parents" -> deleteEdgeByIdList("parentItemId",
                    "parent_item_ids", params, tenantId);
            case "catalog.clone.edge.delete.by.children" -> deleteEdgeByIdList("childItemId",
                    "child_item_ids", params, tenantId);

            // --- Type relations (WRITE) ---
            case "catalog.type.relation.delete.parents" -> deleteTypeRelations("childTypeId",
                    Scope.TENANT, params, tenantId);
            case "catalog.type.relation.delete.children" -> deleteTypeRelations("parentTypeId",
                    Scope.TENANT, params, tenantId);
            case "catalog.type.relation.delete.parents.system" -> deleteTypeRelations("childTypeId",
                    Scope.SYSTEM, params, tenantId);
            case "catalog.type.relation.delete.children.system" -> deleteTypeRelations("parentTypeId",
                    Scope.SYSTEM, params, tenantId);
            case "catalog.type.relation.insert" -> insertTypeRelation(Scope.TENANT, true, params, tenantId);
            case "catalog.type.relation.insert.system" -> insertTypeRelation(Scope.SYSTEM, false, params, tenantId);

            // --- Cross-plugin inbox & entity write (WRITE) ---
            case "catalog.cross_plugin_inbox.insert" -> insertInbox(params, tenantId);
            case "catalog.cross_plugin_write.insert" -> insertCrossPluginItem(params, tenantId);

            default -> throw new IllegalArgumentException("Unsupported catalog queryId: " + queryId);
        };
    }

    // ------------------------------------------------------------------
    // READ builders — every identifier is an entity name or mapped field path
    // ------------------------------------------------------------------

    private static CatalogQuery listTypes(Scope scope, boolean systemOnly, boolean filterCode,
                                          String orderBy, int defaultSize, int maxSize,
                                          Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", scope, tenantId, where, b);
        if (systemOnly) {
            where.add("t.tenantId IS NULL");
        }
        if (filterCode) {
            where.add("t.code = " + b.bind(params.get("code")));
        }
        return pagedSelect(TYPE, where, b, orderBy, defaultSize, maxSize, true, params);
    }

    private static CatalogQuery getById(String entity, Class<?> entityClass, Scope scope,
                                        Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", scope, tenantId, where, b);
        where.add("t.id = " + b.bind(toUuid(params.get("id"))));
        String jpql = "SELECT t FROM " + entity + " t WHERE " + String.join(" AND ", where);
        return CatalogQuery.readOne(jpql, b.values);
    }

    private static CatalogQuery itemsByType(Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT_OR_SYSTEM, tenantId, where, b);
        where.add("t.typeId = " + b.bind(toUuid(params.get("type_id"))));
        optionalEq("t.status", params.get("status"), where, b);
        effectiveAt("t", params.get("as_of"), where, b);
        search("t", params.get("q"), where, b);
        return pagedSelect(ITEM, where, b, "t.sortOrder ASC, t.code ASC", 50, 200, true, params);
    }

    private static CatalogQuery itemsSystemByType(Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT_OR_SYSTEM, tenantId, where, b);
        where.add("t.tenantId IS NULL");
        where.add("t.typeId = " + b.bind(toUuid(params.get("type_id"))));
        optionalEq("t.status", params.get("status"), where, b);
        effectiveAt("t", params.get("as_of"), where, b);
        return pagedSelect(ITEM, where, b, "t.sortOrder ASC, t.code ASC", 2000, 2000, true, params);
    }

    private static CatalogQuery itemsByIds(int defaultSize, int maxSize,
                                           Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT_OR_SYSTEM, tenantId, where, b);
        uuidIn("t.id", params.get("ids"), where, b);
        return pagedSelect(ITEM, where, b, "t.id ASC", defaultSize, maxSize, true, params);
    }

    private static CatalogQuery itemsByCode(Scope scope, String orderBy,
                                            Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", scope, tenantId, where, b);
        where.add("t.typeId = " + b.bind(toUuid(params.get("type_id"))));
        where.add("t.code = " + b.bind(params.get("code")));
        effectiveAt("t", params.get("as_of"), where, b);
        return pagedSelect(ITEM, where, b, orderBy, 10, 10, true, params);
    }

    private static CatalogQuery itemsByVersionGroup(Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT_OR_SYSTEM, tenantId, where, b);
        where.add("t.versionGroupId = " + b.bind(toUuid(params.get("version_group_id"))));
        return pagedSelect(ITEM, where, b, "t.version DESC", 50, 50, true, params);
    }

    private static CatalogQuery currentItemByCode(Scope scope, boolean systemOnly,
                                                   Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", scope, tenantId, where, b);
        if (systemOnly) {
            where.add("t.tenantId IS NULL");
        }
        where.add("t.typeId = " + b.bind(toUuid(params.get("type_id"))));
        where.add("t.code = " + b.bind(params.get("code")));
        where.add("t.validTo IS NULL");
        return pagedSelect(ITEM, where, b, "t.id ASC", 10, 10, true, params);
    }

    private static CatalogQuery visibleCurrentByField(String field, String param,
                                                       Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT_OR_SYSTEM, tenantId, where, b);
        where.add("t.typeId = " + b.bind(toUuid(params.get("type_id"))));
        where.add("lower(t." + field + ") = lower(" + b.bind(params.get(param)) + ")");
        where.add("t.validTo IS NULL");
        return pagedSelect(ITEM, where, b, "t.id ASC", 10, 10, true, params);
    }

    private static CatalogQuery itemsMerged(Map<String, ?> params, UUID tenantId, boolean options) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT_OR_SYSTEM, tenantId, where, b);
        where.add("t.typeId = " + b.bind(toUuid(params.get("type_id"))));
        if (!options) {
            optionalEq("t.status", params.get("status"), where, b);
        }
        effectiveAt("t", params.get("as_of"), where, b);
        search("t", params.get("q"), where, b);
        if (options) {
            where.add("t.status = " + b.bind(CatalogStatus.ACTIVE));
        }
        if (params.get("parent_id") != null) {
            edgeExists("t", "parentItemId", toUuid(params.get("parent_id")),
                    params.get("as_of"), tenantId, where, b);
        }
        if (!options && params.get("relation_type") != null
                && !String.valueOf(params.get("relation_type")).isBlank()) {
            edgeExists("t", "relationType", String.valueOf(params.get("relation_type")),
                    params.get("as_of"), tenantId, where, b);
        }
        String orderBy = options ? "t.code ASC" : adminOrder(params, b);
        int[] slice = pageSlice(params, options ? 20 : 50, options ? 100 : 200, true);
        String jpql = "SELECT t FROM " + ITEM + " t WHERE " + String.join(" AND ", where)
                + " ORDER BY " + orderBy;
        return CatalogQuery.merged(jpql, b.values, slice[0], slice[1], options,
                options ? "code" : adminSortField(params), adminDescending(params));
    }

    private static CatalogQuery itemsSystemCodes(Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT_OR_SYSTEM, tenantId, where, b);
        where.add("t.typeId = " + b.bind(toUuid(params.get("type_id"))));
        stringIn("t.code", params.get("codes"), where, b);
        where.add("t.tenantId IS NULL");
        effectiveAt("t", params.get("as_of"), where, b);
        where.add("t.status = " + b.bind(asStatus(params.get("status"))));
        return pagedSelect(ITEM, where, b, "t.id ASC", 1000, 1000, true, params);
    }

    private static CatalogQuery itemsExport(Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT_OR_SYSTEM, tenantId, where, b);
        where.add("t.typeId = " + b.bind(toUuid(params.get("type_id"))));
        optionalEq("t.status", params.get("status"), where, b);
        effectiveAt("t", params.get("as_of"), where, b);
        search("t", params.get("q"), where, b);
        if (params.get("parent_id") != null) {
            edgeExists("t", "parentItemId", toUuid(params.get("parent_id")),
                    params.get("as_of"), tenantId, where, b);
        }
        if (params.get("relation_type") != null && !String.valueOf(params.get("relation_type")).isBlank()) {
            edgeExists("t", "relationType", String.valueOf(params.get("relation_type")),
                    params.get("as_of"), tenantId, where, b);
        }
        return pagedSelect(ITEM, where, b, "t.code ASC, t.version DESC", 20000, 20000, true, params);
    }

    private static CatalogQuery itemsDescendants(Map<String, ?> params, UUID tenantId) {
        B b = new B();
        b.values.put("rootId", toUuid(params.get("root_id")));
        b.values.put("asOf", toInstant(params.get("as_of")));
        b.values.put("maxDepth", Math.max(1, Math.min(1000, intParam(params, "max_depth", 100))));
        b.values.put("tenantId", tenantId);
        return CatalogQuery.special(CatalogQuery.Kind.DESCENDANTS, null, b.values, 0, 0);
    }

    private static CatalogQuery itemsSystemIndex(Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT_OR_SYSTEM, tenantId, where, b);
        where.add("t.tenantId IS NULL");
        where.add("t.validTo IS NULL");
        return pagedSelect(ITEM, where, b, "t.id ASC", 20000, 20000, true, params);
    }

    private static CatalogQuery cloneItems(Scope scope, Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", scope, tenantId, where, b);
        where.add("t.typeId = " + b.bind(toUuid(params.get("type_id"))));
        return pagedSelect(ITEM, where, b, "t.versionGroupId ASC, t.version ASC", 2000, 20000, true, params);
    }

    private static CatalogQuery edgesBySingleSide(String field, String param, int defaultSize,
                                                  int maxSize, Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT_OR_SYSTEM, tenantId, where, b);
        where.add("t." + field + " = " + b.bind(toUuid(params.get(param))));
        optionalEq("t.status", params.get("status"), where, b);
        effectiveAt("t", params.get("as_of"), where, b);
        return pagedSelect(EDGE, where, b, "t.sortOrder ASC", defaultSize, maxSize, true, params);
    }

    private static CatalogQuery edgesByIdList(String field, String param, String orderBy,
                                              int defaultSize, int maxSize,
                                              Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT_OR_SYSTEM, tenantId, where, b);
        uuidIn("t." + field, params.get(param), where, b);
        optionalEq("t.status", params.get("status"), where, b);
        effectiveAt("t", params.get("as_of"), where, b);
        return pagedSelect(EDGE, where, b, orderBy, defaultSize, maxSize, true, params);
    }

    private static CatalogQuery edgesParentsWithChildren(Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT_OR_SYSTEM, tenantId, where, b);
        uuidIn("t.parentItemId", params.get("parent_item_ids"), where, b);
        where.add("t.status = " + b.bind(asStatus(params.get("status"))));
        effectiveAt("t", params.get("as_of"), where, b);
        String jpql = "SELECT DISTINCT t.parentItemId FROM " + EDGE + " t WHERE "
                + String.join(" AND ", where);
        int[] slice = pageSlice(params, 1000, 1000, true);
        return CatalogQuery.special(CatalogQuery.Kind.PARENTS_WITH_CHILDREN, jpql, b.values,
                slice[0], slice[1]);
    }

    private static CatalogQuery edgeActive(Scope scope, Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", scope, tenantId, where, b);
        where.add("t.parentItemId = " + b.bind(toUuid(params.get("parent_item_id"))));
        where.add("t.childItemId = " + b.bind(toUuid(params.get("child_item_id"))));
        where.add("t.relationType = " + b.bind(asRelationType(params.get("relation_type"))));
        where.add("t.validTo IS NULL");
        return pagedSelect(EDGE, where, b, "t.id ASC", 10, 10, true, params);
    }

    private static CatalogQuery edgesCurrentByChild(Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT_OR_SYSTEM, tenantId, where, b);
        where.add("t.childItemId = " + b.bind(toUuid(params.get("child_item_id"))));
        where.add("t.status = " + b.bind(asStatus(params.get("status"))));
        where.add("t.validTo IS NULL");
        return pagedSelect(EDGE, where, b, "t.id ASC", 1000, 1000, true, params);
    }

    private static CatalogQuery edgesSystemIndex(Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT_OR_SYSTEM, tenantId, where, b);
        where.add("t.tenantId IS NULL");
        where.add("t.validTo IS NULL");
        optionalEq("t.relationType", params.get("relation_type"), where, b);
        return pagedSelect(EDGE, where, b, "t.id ASC", 20000, 20000, true, params);
    }

    private static CatalogQuery cloneEdges(Scope scope, Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", scope, tenantId, where, b);
        return pagedSelect(EDGE, where, b, "t.createdAt ASC", 2000, 20000, true, params);
    }

    private static CatalogQuery grantsByType(Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT, tenantId, where, b);
        where.add("t.typeId = " + b.bind(toUuid(params.get("type_id"))));
        return pagedSelect(GRANT, where, b, "t.roleCode ASC", 100, 100, true, params);
    }

    private static CatalogQuery grantsByRole(Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT, tenantId, where, b);
        where.add("t.typeId = " + b.bind(toUuid(params.get("type_id"))));
        where.add("t.roleCode = " + b.bind(params.get("role_code")));
        return pagedSelect(GRANT, where, b, "t.id ASC", 10, 10, true, params);
    }

    private static CatalogQuery typeRelationsBySide(String field, Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT_OR_SYSTEM, tenantId, where, b);
        where.add("t." + field + " = " + b.bind(toUuid(params.get("type_id"))));
        return pagedSelect(RELATION, where, b,
                "t.relationType ASC, t.sortOrder ASC, t.createdAt ASC", 20, 2000, false, params);
    }

    private static CatalogQuery typeRelationsAll(Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT_OR_SYSTEM, tenantId, where, b);
        return pagedSelect(RELATION, where, b, "t.relationType ASC", 20, 20000, false, params);
    }

    private static CatalogQuery inboxGet(String field, String param,
                                         Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", Scope.TENANT, tenantId, where, b);
        where.add("t." + field + " = " + b.bind(params.get(param)));
        String jpql = "SELECT t FROM " + INBOX + " t WHERE " + String.join(" AND ", where)
                + " ORDER BY t.id ASC";
        return CatalogQuery.readOne(jpql, b.values);
    }

    // ------------------------------------------------------------------
    // WRITE builders — entity class + field-name map, no SQL text
    // ------------------------------------------------------------------

    private static CatalogQuery insertType(Scope scope, boolean withSystemTypeId,
                                           Map<String, ?> params, UUID tenantId) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("hierarchyMode", CatalogHierarchyMode.TREE);
        fields.put("allowedRelations", new String[] {"HIERARCHY"});
        fields.put("minParents", (short) 0);
        fields.put("allowFreeText", false);
        fields.put("versioned", true);
        fields.put("effectiveDated", true);
        fields.put("status", CatalogStatus.ACTIVE);
        Instant now = Instant.now();
        fields.put("createdAt", now);
        fields.put("updatedAt", now);
        fields.put("id", UUID.randomUUID());
        copy(fields, CatalogType.class, params, keys(
                "code", "code", "name_key", "nameKey", "description_key", "descriptionKey",
                "hierarchy_mode", "hierarchyMode", "allowed_relations", "allowedRelations",
                "allowed_parent_types", "allowedParentTypes", "max_depth", "maxDepth",
                "min_parents", "minParents", "allow_free_text", "allowFreeText",
                "versioned", "versioned", "effective_dated", "effectiveDated",
                "attributes_schema", "attributesSchema", "status", "status",
                "updated_at", "updatedAt", "id", "id"));
        if (withSystemTypeId) {
            fields.put("systemTypeId", params.get("system_type_id") == null ? null
                    : toUuid(params.get("system_type_id")));
        }
        return buildInsert(CatalogType.class, scope, fields, tenantId);
    }

    private static CatalogQuery updateType(Scope scope, boolean withSystemTypeId,
                                           Map<String, ?> params, UUID tenantId) {
        Map<String, Object> fields = new LinkedHashMap<>();
        copy(fields, CatalogType.class, params, keys(
                "code", "code", "name_key", "nameKey", "description_key", "descriptionKey",
                "hierarchy_mode", "hierarchyMode", "allowed_relations", "allowedRelations",
                "allowed_parent_types", "allowedParentTypes", "max_depth", "maxDepth",
                "min_parents", "minParents", "allow_free_text", "allowFreeText",
                "versioned", "versioned", "effective_dated", "effectiveDated",
                "attributes_schema", "attributesSchema", "status", "status",
                "updated_at", "updatedAt"));
        if (withSystemTypeId && params.containsKey("system_type_id")) {
            fields.put("systemTypeId", params.get("system_type_id") == null ? null
                    : toUuid(params.get("system_type_id")));
        }
        return CatalogQuery.updateById(CatalogType.class, toUuid(params.get("id")), fields,
                scope.name(), scope == Scope.TENANT ? tenantId : null);
    }

    private static CatalogQuery insertItem(Scope scope, boolean withSystemItemId,
                                           Map<String, ?> params, UUID tenantId) {
        Instant now = Instant.now();
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("version", 1);
        fields.put("sortOrder", 0);
        fields.put("status", CatalogStatus.ACTIVE);
        fields.put("validFrom", now);
        fields.put("createdAt", now);
        fields.put("updatedAt", now);
        fields.put("id", UUID.randomUUID());
        copy(fields, CatalogItem.class, params, itemKeys());
        if (withSystemItemId) {
            fields.put("systemItemId", params.get("system_item_id") == null ? null
                    : toUuid(params.get("system_item_id")));
        }
        return buildInsert(CatalogItem.class, scope, fields, tenantId);
    }

    private static CatalogQuery closeItem(Scope scope, Map<String, ?> params, UUID tenantId) {
        Map<String, Object> fields = new LinkedHashMap<>();
        copy(fields, CatalogItem.class, params, Map.of(
                "valid_to", "validTo", "updated_at", "updatedAt", "updated_by", "updatedBy"));
        return CatalogQuery.updateById(CatalogItem.class, toUuid(params.get("id")), fields,
                scope.name(), scope == Scope.TENANT ? tenantId : null);
    }

    private static CatalogQuery updateItemFields(Scope scope, Map<String, ?> params, UUID tenantId) {
        Map<String, Object> fields = new LinkedHashMap<>();
        copy(fields, CatalogItem.class, params, Map.of(
                "name", "name", "name_en", "nameEn", "description", "description",
                "attributes", "attributes", "sort_order", "sortOrder", "status", "status",
                "updated_at", "updatedAt"));
        return CatalogQuery.updateById(CatalogItem.class, toUuid(params.get("id")), fields,
                scope.name(), scope == Scope.TENANT ? tenantId : null);
    }

    private static CatalogQuery deleteItemByType(Map<String, ?> params, UUID tenantId) {
        B b = new B();
        String jpql = "DELETE FROM " + ITEM + " t WHERE t.tenantId = "
                + b.bind(tenantId) + " AND t.typeId = " + b.bind(toUuid(params.get("type_id")));
        return CatalogQuery.bulk(jpql, b.values);
    }

    private static CatalogQuery moveItemType(Map<String, ?> params, UUID tenantId) {
        B b = new B();
        String jpql = "UPDATE " + ITEM + " t SET t.typeId = " + b.bind(toUuid(params.get("to_type_id")))
                + " WHERE t.tenantId = " + b.bind(tenantId)
                + " AND t.typeId = " + b.bind(toUuid(params.get("from_type_id")));
        return CatalogQuery.bulk(jpql, b.values);
    }

    private static CatalogQuery insertEdge(Scope scope, boolean withTenantExtras,
                                           Map<String, ?> params, UUID tenantId) {
        Instant now = Instant.now();
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("relationType", CatalogRelationType.HIERARCHY);
        fields.put("sortOrder", 0);
        fields.put("status", CatalogStatus.ACTIVE);
        fields.put("validFrom", now);
        fields.put("createdAt", now);
        fields.put("id", UUID.randomUUID());
        copy(fields, CatalogItemEdge.class, params, Map.of(
                "parent_item_id", "parentItemId", "child_item_id", "childItemId",
                "relation_type", "relationType", "sort_order", "sortOrder", "status", "status",
                "valid_from", "validFrom", "valid_to", "validTo", "created_by", "createdBy",
                "created_at", "createdAt", "id", "id"));
        if (withTenantExtras) {
            fields.put("systemEdgeId", params.get("system_edge_id") == null ? null
                    : toUuid(params.get("system_edge_id")));
        }
        return buildInsert(CatalogItemEdge.class, scope, fields, tenantId);
    }

    private static CatalogQuery closeEdge(Scope scope, Map<String, ?> params, UUID tenantId) {
        Map<String, Object> fields = new LinkedHashMap<>();
        copy(fields, CatalogItemEdge.class, params, Map.of("valid_to", "validTo"));
        return CatalogQuery.updateById(CatalogItemEdge.class, toUuid(params.get("id")), fields,
                scope.name(), scope == Scope.TENANT ? tenantId : null);
    }

    private static CatalogQuery updateEdgeFields(Scope scope, Map<String, ?> params, UUID tenantId) {
        Map<String, Object> fields = new LinkedHashMap<>();
        copy(fields, CatalogItemEdge.class, params, Map.of(
                "sort_order", "sortOrder", "status", "status"));
        return CatalogQuery.updateById(CatalogItemEdge.class, toUuid(params.get("id")), fields,
                scope.name(), scope == Scope.TENANT ? tenantId : null);
    }

    private static CatalogQuery deleteEdgeByIdList(String field, String param,
                                                   Map<String, ?> params, UUID tenantId) {
        List<UUID> ids = toUuidList(params.get(param));
        B b = new B();
        String jpql = ids.isEmpty()
                ? "DELETE FROM " + EDGE + " t WHERE t.id IS NULL"
                : "DELETE FROM " + EDGE + " t WHERE t.tenantId = " + b.bind(tenantId)
                        + " AND t." + field + " IN " + b.bind(ids);
        return CatalogQuery.bulk(jpql, b.values);
    }

    private static CatalogQuery deleteGrantByType(Map<String, ?> params, UUID tenantId) {
        B b = new B();
        String jpql = "DELETE FROM " + GRANT + " t WHERE t.tenantId = " + b.bind(tenantId)
                + " AND t.typeId = " + b.bind(toUuid(params.get("type_id")));
        return CatalogQuery.bulk(jpql, b.values);
    }

    private static CatalogQuery insertGrant(Map<String, ?> params, UUID tenantId) {
        Instant now = Instant.now();
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("canRead", true);
        fields.put("canWrite", false);
        fields.put("createdAt", now);
        fields.put("updatedAt", now);
        fields.put("id", UUID.randomUUID());
        copy(fields, CatalogTypeGrant.class, params, Map.of(
                "type_id", "typeId", "role_code", "roleCode", "can_read", "canRead",
                "can_write", "canWrite", "created_at", "createdAt", "updated_at", "updatedAt"));
        return buildInsert(CatalogTypeGrant.class, Scope.TENANT, fields, tenantId);
    }

    private static CatalogQuery deleteTypeRelations(String field, Scope scope,
                                                    Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", scope, tenantId, where, b);
        where.add("t." + field + " = " + b.bind(toUuid(params.get("type_id"))));
        where.add("t.relationType = " + b.bind(asRelationType(params.get("relation_type"))));
        String jpql = "DELETE FROM " + RELATION + " t WHERE " + String.join(" AND ", where);
        return CatalogQuery.bulk(jpql, b.values);
    }

    private static CatalogQuery insertTypeRelation(Scope scope, boolean withSystemRelationId,
                                                   Map<String, ?> params, UUID tenantId) {
        Instant now = Instant.now();
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("sortOrder", 0);
        fields.put("status", CatalogStatus.ACTIVE);
        fields.put("createdAt", now);
        fields.put("updatedAt", now);
        fields.put("id", UUID.randomUUID());
        copy(fields, CatalogTypeRelation.class, params, Map.of(
                "parent_type_id", "parentTypeId", "child_type_id", "childTypeId",
                "relation_type", "relationType", "sort_order", "sortOrder", "status", "status",
                "created_at", "createdAt", "updated_at", "updatedAt", "id", "id"));
        if (withSystemRelationId) {
            fields.put("systemRelationId", params.get("system_relation_id") == null ? null
                    : toUuid(params.get("system_relation_id")));
        }
        return buildInsert(CatalogTypeRelation.class, scope, fields, tenantId);
    }

    private static CatalogQuery insertInbox(Map<String, ?> params, UUID tenantId) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("appliedAt", Instant.now());
        fields.put("id", UUID.randomUUID());
        copy(fields, CrossPluginInbox.class, params, Map.of(
                "event_id", "eventId", "idempotency_key", "idempotencyKey",
                "target_entity", "targetEntity", "aggregate_id", "aggregateId"));
        return buildInsert(CrossPluginInbox.class, Scope.TENANT, fields, tenantId);
    }

    private static CatalogQuery insertCrossPluginItem(Map<String, ?> params, UUID tenantId) {
        Instant now = Instant.now();
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("version", 1);
        fields.put("sortOrder", 0);
        fields.put("status", CatalogStatus.ACTIVE);
        fields.put("validFrom", now);
        fields.put("createdAt", now);
        fields.put("updatedAt", now);
        copy(fields, CatalogItem.class, params, keys(
                "aggregate_id", "id", "type_id", "typeId", "version_group_id", "versionGroupId",
                "version", "version", "code", "code", "name", "name", "name_en", "nameEn",
                "description", "description", "attributes", "attributes", "sort_order", "sortOrder",
                "status", "status", "valid_from", "validFrom", "valid_to", "validTo",
                "supersedes_item_id", "supersedesItemId"));
        fields.putIfAbsent("id", UUID.randomUUID());
        return buildInsert(CatalogItem.class, Scope.TENANT, fields, tenantId);
    }

    private static CatalogQuery deleteById(String entity, Scope scope,
                                           Map<String, ?> params, UUID tenantId) {
        B b = new B();
        List<String> where = new ArrayList<>();
        scope("t", scope, tenantId, where, b);
        where.add("t.id = " + b.bind(toUuid(params.get("id"))));
        return CatalogQuery.bulk("DELETE FROM " + entity + " t WHERE " + String.join(" AND ", where),
                b.values);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static Map<String, String> itemKeys() {
        return keys(
                "type_id", "typeId", "version_group_id", "versionGroupId", "version", "version",
                "code", "code", "name", "name", "name_en", "nameEn", "description", "description",
                "attributes", "attributes", "sort_order", "sortOrder", "status", "status",
                "valid_from", "validFrom", "valid_to", "validTo",
                "supersedes_item_id", "supersedesItemId", "created_by", "createdBy",
                "created_at", "createdAt", "updated_by", "updatedBy", "updated_at", "updatedAt",
                "id", "id");
    }

    private static CatalogQuery buildInsert(Class<?> entityClass, Scope scope,
                                            Map<String, Object> fields, UUID tenantId) {
        Map<String, Object> values = new LinkedHashMap<>(fields);
        values.put("tenantId", scope == Scope.TENANT ? tenantId : null);
        values.putIfAbsent("id", UUID.randomUUID());
        return CatalogQuery.insert(entityClass, values);
    }

    private static Map<String, String> keys(String... pairs) {
        Map<String, String> out = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            out.put(pairs[i], pairs[i + 1]);
        }
        return out;
    }

    private static void copy(Map<String, Object> target, Class<?> entityClass,
                             Map<String, ?> params, Map<String, String> keyToField) {
        for (Map.Entry<String, String> entry : keyToField.entrySet()) {
            if (!params.containsKey(entry.getKey())) {
                continue;
            }
            Object raw = params.get(entry.getKey());
            target.put(entry.getValue(), coerce(fieldType(entityClass, entry.getValue()), raw));
        }
    }

    private static Class<?> fieldType(Class<?> entityClass, String fieldName) {
        try {
            Field field = entityClass.getDeclaredField(fieldName);
            return field.getType();
        } catch (NoSuchFieldException e) {
            throw new IllegalArgumentException("Unknown mapped field: " + fieldName, e);
        }
    }

    private static Object coerce(Class<?> type, Object raw) {
        if (raw == null || type.isInstance(raw)) {
            return raw;
        }
        if (type.isEnum()) {
            @SuppressWarnings({"unchecked", "rawtypes"})
            Object value = Enum.valueOf((Class<? extends Enum>) type, String.valueOf(raw));
            return value;
        }
        if (type == UUID.class) {
            return toUuid(raw);
        }
        if (type == Instant.class) {
            return toInstant(raw);
        }
        if (type == String[].class) {
            return toStringArray(raw);
        }
        if (type == JsonNode.class) {
            return jsonNode(raw);
        }
        if (type == boolean.class || type == Boolean.class) {
            return Boolean.parseBoolean(String.valueOf(raw));
        }
        if (type == int.class || type == Integer.class) {
            return Integer.parseInt(String.valueOf(raw));
        }
        if (type == short.class || type == Short.class) {
            return Short.parseShort(String.valueOf(raw));
        }
        if (type == String.class) {
            return String.valueOf(raw);
        }
        return raw;
    }

    private static JsonNode jsonNode(Object raw) {
        if (raw instanceof JsonNode node) {
            return node;
        }
        try {
            return MAPPER.readTree(String.valueOf(raw));
        } catch (Exception e) {
            return MAPPER.getNodeFactory().textNode(String.valueOf(raw));
        }
    }

    private static void scope(String alias, Scope scope, UUID tenantId,
                              List<String> where, B b) {
        switch (scope) {
            case SYSTEM -> {
                // The schema itself is system-scoped; no discriminator predicate.
            }
            case SYSTEM_ROW -> where.add(alias + ".tenantId IS NULL");
            case TENANT -> {
                if (tenantId == null) {
                    where.add("1 = 0");
                } else {
                    where.add(alias + ".tenantId = " + b.bind(tenantId));
                }
            }
            case TENANT_OR_SYSTEM -> {
                if (tenantId == null) {
                    where.add(alias + ".tenantId IS NULL");
                } else {
                    where.add("(" + alias + ".tenantId IS NULL OR " + alias + ".tenantId = "
                            + b.bind(tenantId) + ")");
                }
            }
        }
    }

    private static void effectiveAt(String alias, Object asOfParam, List<String> where, B b) {
        Instant asOf = toInstant(asOfParam);
        if (asOf == null) {
            return;
        }
        where.add("(" + alias + ".validFrom <= " + b.bind(asOf)
                + " AND (" + alias + ".validTo IS NULL OR " + alias + ".validTo > "
                + b.bind(asOf) + "))");
    }

    private static void optionalEq(String field, Object value, List<String> where, B b) {
        if (value == null) {
            return;
        }
        where.add(field + " = " + b.bind(enumValue(field, value)));
    }

    private static Object enumValue(String field, Object value) {
        if (value == null) {
            return null;
        }
        if (field.endsWith("status")) {
            return asStatus(value);
        }
        if (field.endsWith("relationType")) {
            return asRelationType(value);
        }
        if (field.endsWith("hierarchyMode")) {
            return value instanceof CatalogHierarchyMode mode ? mode
                    : CatalogHierarchyMode.valueOf(String.valueOf(value));
        }
        return value;
    }

    private static CatalogStatus asStatus(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof CatalogStatus status ? status
                : CatalogStatus.valueOf(String.valueOf(value));
    }

    private static CatalogRelationType asRelationType(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof CatalogRelationType type ? type
                : CatalogRelationType.valueOf(String.valueOf(value));
    }

    private static void search(String alias, Object qParam, List<String> where, B b) {
        if (qParam == null) {
            return;
        }
        String text = String.valueOf(qParam).toLowerCase(Locale.ROOT);
        if (text.isEmpty()) {
            return;
        }
        String pattern = "%" + text + "%";
        where.add("(lower(" + alias + ".code) LIKE " + b.bind(pattern)
                + " OR lower(" + alias + ".name) LIKE " + b.bind(pattern) + ")");
    }

    private static void uuidIn(String field, Object raw, List<String> where, B b) {
        List<UUID> ids = toUuidList(raw);
        if (ids.isEmpty()) {
            where.add("1 = 0");
        } else {
            where.add(field + " IN " + b.bind(ids));
        }
    }

    private static void stringIn(String field, Object raw, List<String> where, B b) {
        List<String> values = toStringList(raw);
        if (values.isEmpty()) {
            where.add("1 = 0");
        } else {
            where.add(field + " IN " + b.bind(values));
        }
    }

    private static void edgeExists(String outerAlias, String edgeField, Object filterValue,
                                   Object asOfParam, UUID tenantId,
                                   List<String> where, B b) {
        Instant asOf = toInstant(asOfParam);
        if (asOf == null) {
            where.add("1 = 0");
            return;
        }
        StringBuilder jpql = new StringBuilder("EXISTS (SELECT e FROM " + EDGE
                + " e WHERE e.childItemId = ").append(outerAlias).append(".id AND e.")
                .append(edgeField).append(" = ").append(b.bind(filterValue))
                .append(" AND e.validFrom <= ").append(b.bind(asOf))
                .append(" AND (e.validTo IS NULL OR e.validTo > ").append(b.bind(asOf))
                .append(") AND e.status = ").append(b.bind(CatalogStatus.ACTIVE));
        if (tenantId == null) {
            jpql.append(" AND e.tenantId IS NULL");
        } else {
            jpql.append(" AND (e.tenantId IS NULL OR e.tenantId = ")
                    .append(b.bind(tenantId)).append(")");
        }
        where.add(jpql.append(")").toString());
    }

    private static String adminOrder(Map<String, ?> params, B b) {
        String field = adminSortField(params);
        return "t." + field + (adminDescending(params) ? " DESC" : " ASC") + ", t.id ASC";
    }

    private static String adminSortField(Map<String, ?> params) {
        Object value = params.get("sort");
        String field = value == null ? "code" : String.valueOf(value).trim();
        return ADMIN_SORT_FIELDS.contains(field) ? field : "code";
    }

    private static boolean adminDescending(Map<String, ?> params) {
        Object value = params.get("direction");
        return value != null && "desc".equalsIgnoreCase(String.valueOf(value).trim());
    }

    private static CatalogQuery pagedSelect(String entity, List<String> where, B b,
                                            String orderBy, int defaultSize, int maxSize,
                                            boolean hasPageSpec, Map<String, ?> params) {
        String clause = where.isEmpty() ? "" : " WHERE " + String.join(" AND ", where);
        String jpql = "SELECT t FROM " + entity + " t" + clause + " ORDER BY " + orderBy;
        String countJpql = "SELECT COUNT(t) FROM " + entity + " t" + clause;
        int[] slice = pageSlice(params, defaultSize, maxSize, hasPageSpec);
        return CatalogQuery.readPage(jpql, b.values, countJpql, b.values, slice[0], slice[1]);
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
        if (raw instanceof Collection<?> collection) {
            for (Object item : collection) {
                if (item != null) {
                    out.add(toUuid(item));
                }
            }
        } else if (raw instanceof Object[] array) {
            for (Object item : array) {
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
        if (raw instanceof Collection<?> collection) {
            for (Object item : collection) {
                if (item != null) {
                    out.add(String.valueOf(item));
                }
            }
        } else if (raw instanceof String[] array) {
            out.addAll(Arrays.asList(array));
        } else if (raw instanceof Object[] array) {
            for (Object item : array) {
                if (item != null) {
                    out.add(String.valueOf(item));
                }
            }
        } else {
            out.add(String.valueOf(raw));
        }
        return out;
    }

    private static String[] toStringArray(Object raw) {
        List<String> values = toStringList(raw);
        return values.toArray(String[]::new);
    }
}
