package com.vn9melody.openerp.plugins.catalog.repository;

import com.vn9melody.openerp.plugins.catalog.api.CatalogStatus;
import com.vn9melody.openerp.plugins.catalog.entity.CatalogItem;
import com.vn9melody.openerp.plugins.catalog.entity.CatalogItemEdge;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.Column;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

/**
 * Typed executor for the catalog data layer (ADR-S21-004 1.5 option (b)).
 *
 * <p>This is a real framework {@code PanacheRepositoryBase<CatalogItem, UUID>}
 * bound to {@code pu-catalog}. Reads run as JPQL/HQL over {@code @Entity} field
 * paths, inserts/updates apply field maps to managed entities, and bulk writes
 * use JPQL DML. There is no SQL text, no table/column identifier and no native
 * query: the Core-owned {@code SET LOCAL search_path} resolver still pins every
 * statement to the authenticated tenant schema inside the active JTA
 * transaction.</p>
 */
@ApplicationScoped
@PersistenceUnit("pu-catalog")
public class CatalogPanacheExecutor implements PanacheRepositoryBase<CatalogItem, UUID> {

    @Inject
    @PersistenceUnit("pu-catalog")
    EntityManager entityManager;

    /** Session-shaped view used by batch callers; all work runs in the current JTA transaction. */
    public interface Session {
        CatalogResult execute(CatalogQuery statement);
    }

    public CatalogResult execute(CatalogQuery statement) {
        return switch (statement.kind()) {
            case READ -> read(statement);
            case INSERT -> insert(statement);
            case UPDATE_BY_ID -> updateById(statement);
            case BULK -> bulk(statement);
            case DESCENDANTS -> descendants(statement);
            case MERGED, MERGED_OPTIONS -> merged(statement);
            case PARENTS_WITH_CHILDREN -> parentsWithChildren(statement);
        };
    }

    /** Runs work inside the current JTA transaction (the PU resolver requires one). */
    public <T> T transaction(Function<Session, T> work) {
        return work.apply(this::execute);
    }

    // ------------------------------------------------------------------
    // Typed statement execution
    // ------------------------------------------------------------------

    private CatalogResult read(CatalogQuery statement) {
        List<?> entities = selectEntities(statement.jpql(),
                statement.params(), statement.limit(), statement.offset());
        long total = statement.countJpql() == null ? 0 : count(statement);
        return new CatalogResult(toRows(entities), total, 0);
    }

    /**
     * Read statements are entity selects; the row alias map is taken from the
     * entities themselves, so no entity class needs to be carried in the query.
     */
    private Class<?> entityTypeForRead(CatalogQuery statement) {
        String jpql = statement.jpql();
        int from = jpql.indexOf(" FROM ");
        String entityName = jpql.substring(from + 6).trim().split("[ \\n]", 2)[0];
        return switch (entityName) {
            case "CatalogType" -> com.vn9melody.openerp.plugins.catalog.entity.CatalogType.class;
            case "CatalogItem" -> CatalogItem.class;
            case "CatalogItemEdge" -> CatalogItemEdge.class;
            case "CatalogTypeGrant" -> com.vn9melody.openerp.plugins.catalog.entity.CatalogTypeGrant.class;
            case "CatalogTypeRelation" -> com.vn9melody.openerp.plugins.catalog.entity.CatalogTypeRelation.class;
            case "CrossPluginInbox" -> com.vn9melody.openerp.plugins.catalog.entity.CrossPluginInbox.class;
            default -> throw new IllegalArgumentException("Unregistered catalog entity: " + entityName);
        };
    }

    private CatalogResult insert(CatalogQuery statement) {
        Object entity = newEntity(statement.entityClass());
        applyFields(entity, statement.fields());
        entityManager.persist(entity);
        entityManager.flush();
        return new CatalogResult(List.of(toRow(entity)), 0, 1);
    }

    private CatalogResult updateById(CatalogQuery statement) {
        Map<String, Object> fields = statement.fields();
        if (fields == null || fields.isEmpty()) {
            throw new IllegalArgumentException("Catalog update requires fields");
        }
        StringBuilder jpql = new StringBuilder("UPDATE ")
                .append(statement.entityClass().getSimpleName()).append(" t SET ");
        Map<String, Object> params = new LinkedHashMap<>();
        int i = 0;
        for (Map.Entry<String, Object> entry : fields.entrySet()) {
            // Fail at compile/runtime on unknown mapped field, never emit raw identifiers.
            field(statement.entityClass(), entry.getKey());
            if (i > 0) {
                jpql.append(", ");
            }
            if (entry.getValue() == null) {
                jpql.append("t.").append(entry.getKey()).append(" = NULL");
                i++;
                continue;
            }
            String name = "f" + i++;
            jpql.append("t.").append(entry.getKey()).append(" = :").append(name);
            params.put(name, entry.getValue());
        }
        jpql.append(" WHERE t.id = :id");
        params.put("id", statement.idValue());
        jpql.append(scopePredicate(statement, params));
        Query query = bind(entityManager.createQuery(jpql.toString()), params);
        // Quarkus enhances entities with dirty tracking; a JPQL bulk update is
        // the only write path that reliably persists reflection-set values and
        // executes immediately so a following versioned INSERT sees the closed row.
        int updated = query.executeUpdate();
        if (updated == 0) {
            return new CatalogResult(List.of(), 0, 0);
        }
        entityManager.flush();
        entityManager.clear();
        Object fresh = entityManager.find(statement.entityClass(), statement.idValue());
        if (fresh == null) {
            return new CatalogResult(List.of(), 0, updated);
        }
        return new CatalogResult(List.of(toRow(fresh)), 0, updated);
    }

    private String scopePredicate(CatalogQuery statement, Map<String, Object> params) {
        String scope = statement.scope();
        if (scope == null) {
            return "";
        }
        UUID scopeTenant = statement.scopeTenantId();
        return switch (scope) {
            case "TENANT" -> {
                if (scopeTenant == null) {
                    yield " AND t.tenantId IS NULL";
                }
                params.put("scopeTenantId", scopeTenant);
                yield " AND t.tenantId = :scopeTenantId";
            }
            case "SYSTEM_ROW" -> " AND t.tenantId IS NULL";
            case "TENANT_OR_SYSTEM" -> {
                if (scopeTenant == null) {
                    yield " AND t.tenantId IS NULL";
                }
                params.put("scopeTenantId", scopeTenant);
                yield " AND (t.tenantId IS NULL OR t.tenantId = :scopeTenantId)";
            }
            default -> "";
        };
    }

    private static Field field(Class<?> entityClass, String fieldName) {
        try {
            return entityClass.getDeclaredField(fieldName);
        } catch (NoSuchFieldException e) {
            throw new IllegalArgumentException("Unknown catalog entity field: " + fieldName, e);
        }
    }

    private boolean inScope(Object entity, CatalogQuery statement) {
        String scope = statement.scope();
        if (scope == null) {
            return true;
        }
        UUID tenantId = (UUID) readField(entity, "tenantId");
        return switch (scope) {
            case "TENANT" -> Objects.equals(statement.scopeTenantId(), tenantId);
            case "SYSTEM_ROW" -> tenantId == null;
            case "TENANT_OR_SYSTEM" -> tenantId == null || Objects.equals(statement.scopeTenantId(), tenantId);
            default -> true;
        };
    }

    private CatalogResult bulk(CatalogQuery statement) {
        int affected = bind(entityManager.createQuery(statement.jpql()), statement.params())
                .executeUpdate();
        return new CatalogResult(List.of(), 0, affected);
    }

    private CatalogResult descendants(CatalogQuery statement) {
        UUID rootId = (UUID) statement.params().get("rootId");
        Object asOfRaw = statement.params().get("asOf");
        if (rootId == null || !(asOfRaw instanceof Instant asOf)) {
            return new CatalogResult(List.of(), 0, 0);
        }
        int maxDepth = (Integer) statement.params().get("maxDepth");
        UUID tenantId = (UUID) statement.params().get("tenantId");
        String scope = tenantId == null
                ? "e.tenantId IS NULL"
                : "(e.tenantId IS NULL OR e.tenantId = :tenantId)";

        List<UUID> found = new ArrayList<>();
        List<UUID> frontier = List.of(rootId);
        for (int depth = 0; depth < maxDepth && !frontier.isEmpty(); depth++) {
            String jpql = "SELECT e.childItemId FROM CatalogItemEdge e WHERE e.parentItemId IN :ids"
                    + " AND e.validFrom <= :asOf AND (e.validTo IS NULL OR e.validTo > :asOf)"
                    + " AND e.status = :status AND " + scope;
            Query query = entityManager.createQuery(jpql, UUID.class)
                    .setParameter("ids", frontier)
                    .setParameter("asOf", asOf)
                    .setParameter("status", CatalogStatus.ACTIVE);
            if (tenantId != null) {
                query.setParameter("tenantId", tenantId);
            }
            @SuppressWarnings("unchecked")
            List<UUID> children = (List<UUID>) query.getResultList();
            List<UUID> next = new ArrayList<>();
            for (UUID child : children) {
                if (!found.contains(child) && !rootId.equals(child)) {
                    found.add(child);
                    next.add(child);
                }
            }
            frontier = next;
        }
        if (found.isEmpty()) {
            return new CatalogResult(List.of(), 0, 0);
        }
        String itemScope = tenantId == null
                ? "t.tenantId IS NULL"
                : "(t.tenantId IS NULL OR t.tenantId = :tenantId)";
        Query items = entityManager.createQuery(
                "SELECT t FROM CatalogItem t WHERE t.id IN :ids AND " + itemScope + " ORDER BY t.id ASC",
                CatalogItem.class)
                .setParameter("ids", found);
        if (tenantId != null) {
            items.setParameter("tenantId", tenantId);
        }
        @SuppressWarnings("unchecked")
        List<CatalogItem> rows = (List<CatalogItem>) items.getResultList();
        return new CatalogResult(toRows(rows), rows.size(), 0);
    }

    private CatalogResult merged(CatalogQuery statement) {
        List<?> all = selectEntities(statement.jpql(), statement.params(), 0, 0);
        Comparator<Object> comparator = comparing(statement.orderByField(), statement.descending());
        List<Object> sorted = new ArrayList<>(all);
        sorted.sort(comparator);

        // DISTINCT ON (code) semantics: one row per code, tenant row preferred.
        Map<String, Object> unique = new LinkedHashMap<>();
        for (Object entity : sorted) {
            String code = String.valueOf(readField(entity, "code"));
            Object current = unique.get(code);
            if (current == null || (readField(current, "tenantId") != null
                    && readField(entity, "tenantId") == null)) {
                unique.put(code, entity);
            }
        }
        long total = unique.size();
        List<Object> ordered = new ArrayList<>(unique.values());
        ordered.sort(comparator);
        int from = Math.min(statement.offset(), ordered.size());
        int to = Math.min(from + statement.limit(), ordered.size());
        return new CatalogResult(toRows(ordered.subList(from, to)), total, 0);
    }

    private Comparator<Object> comparing(String fieldName, boolean descending) {
        Comparator<Object> natural = (left, right) -> {
            Object a = readField(left, fieldName);
            Object b = readField(right, fieldName);
            if (a == b) {
                return 0;
            }
            if (a == null) {
                return 1;
            }
            if (b == null) {
                return -1;
            }
            if (a instanceof Comparable<?> ca && b instanceof Comparable<?> cb) {
                @SuppressWarnings({"unchecked", "rawtypes"})
                int result = ((Comparable) ca).compareTo(cb);
                return result;
            }
            return String.valueOf(a).compareTo(String.valueOf(b));
        };
        Comparator<Object> tenantFirst = (left, right) -> {
            Object a = readField(left, "tenantId");
            Object b = readField(right, "tenantId");
            if (a == null && b != null) {
                return 1;
            }
            if (a != null && b == null) {
                return -1;
            }
            return 0;
        };
        Comparator<Object> result = tenantFirst.thenComparing(natural)
                .thenComparing(entity -> String.valueOf(readField(entity, "code")));
        return descending ? result.reversed() : result;
    }

    private CatalogResult parentsWithChildren(CatalogQuery statement) {
        @SuppressWarnings("unchecked")
        List<UUID> ids = (List<UUID>) bind(entityManager.createQuery(statement.jpql(), UUID.class),
                statement.params()).getResultList();
        List<UUID> distinct = new ArrayList<>(ids.stream().distinct().toList());
        long total = distinct.size();
        int from = Math.min(statement.offset(), distinct.size());
        int to = Math.min(from + statement.limit(), distinct.size());
        String alias = columnName(CatalogItemEdge.class, "parentItemId");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (UUID id : distinct.subList(from, to)) {
            rows.add(Map.of(alias, id));
        }
        return new CatalogResult(rows, total, 0);
    }

    // ------------------------------------------------------------------
    // ORM helpers — no SQL text anywhere below this line
    // ------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    private List<?> selectEntities(String jpql, Map<String, Object> params,
                                   int limit, int offset) {
        Query query = bind(entityManager.createQuery(jpql), params);
        if (offset > 0) {
            query.setFirstResult(offset);
        }
        if (limit > 0) {
            query.setMaxResults(limit);
        }
        return query.getResultList();
    }

    private long count(CatalogQuery statement) {
        Object value = bind(entityManager.createQuery(statement.countJpql(), Long.class),
                statement.countParams()).getSingleResult();
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private Query bind(Query query, Map<String, Object> params) {
        if (params != null) {
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                query.setParameter(entry.getKey(), entry.getValue());
            }
        }
        return query;
    }

    private static Object newEntity(Class<?> entityClass) {
        try {
            return entityClass.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot instantiate catalog entity " + entityClass, e);
        }
    }

    private static void applyFields(Object entity, Map<String, Object> fields) {
        for (Map.Entry<String, Object> entry : fields.entrySet()) {
            try {
                Field field = entity.getClass().getDeclaredField(entry.getKey());
                field.setAccessible(true);
                field.set(entity, entry.getValue());
            } catch (NoSuchFieldException | IllegalAccessException e) {
                throw new IllegalArgumentException("Unknown catalog entity field: " + entry.getKey(), e);
            }
        }
    }

    private static Object readField(Object entity, String fieldName) {
        try {
            Field field = entity.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(entity);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new IllegalArgumentException("Unknown catalog entity field: " + fieldName, e);
        }
    }

    private static List<Map<String, Object>> toRows(List<?> entities) {
        List<Map<String, Object>> rows = new ArrayList<>(entities.size());
        for (Object entity : entities) {
            rows.add(toRow(entity));
        }
        return rows;
    }

    private static Map<String, Object> toRow(Object entity) {
        Map<String, Object> row = new LinkedHashMap<>();
        for (Field field : entity.getClass().getDeclaredFields()) {
            if (!isBusinessField(field)) {
                continue;
            }
            field.setAccessible(true);
            Column column = field.getAnnotation(Column.class);
            String alias = column != null && !column.name().isBlank()
                    ? column.name() : snake(field.getName());
            try {
                row.put(alias, field.get(entity));
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("Cannot read catalog entity field " + field.getName(), e);
            }
        }
        return row;
    }

    /** Excludes Hibernate enhancement fields so row maps stay JSON-serializable (BUG-704). */
    private static boolean isBusinessField(Field field) {
        int modifiers = field.getModifiers();
        if (java.lang.reflect.Modifier.isStatic(modifiers)
                || java.lang.reflect.Modifier.isTransient(modifiers)
                || field.isSynthetic()
                || field.isAnnotationPresent(jakarta.persistence.Transient.class)) {
            return false;
        }
        String name = field.getName();
        String lower = name.toLowerCase(java.util.Locale.ROOT);
        return !name.startsWith("$$_")
                && !name.startsWith("$Hibernate")
                && !lower.contains("hibernate");
    }

    private static String columnName(Class<?> entityClass, String fieldName) {
        try {
            Column column = entityClass.getDeclaredField(fieldName).getAnnotation(Column.class);
            return column != null && !column.name().isBlank() ? column.name() : snake(fieldName);
        } catch (NoSuchFieldException e) {
            throw new IllegalArgumentException("Unknown catalog entity field: " + fieldName, e);
        }
    }

    private static String snake(String name) {
        StringBuilder out = new StringBuilder();
        for (char c : name.toCharArray()) {
            if (Character.isUpperCase(c)) {
                out.append('_').append(Character.toLowerCase(c));
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
