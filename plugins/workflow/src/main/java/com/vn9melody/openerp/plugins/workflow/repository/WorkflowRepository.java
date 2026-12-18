package com.vn9melody.openerp.plugins.workflow.repository;

import com.vn9melody.openerp.plugins.workflow.entity.WorkflowDefinitionEntity;
import com.vn9melody.openerp.plugins.workflow.repository.TypedStore.Read;
import com.vn9melody.openerp.plugins.workflow.repository.TypedStore.Write;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Default;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Framework {@link PanacheRepositoryBase} for the workflow plugin.
 *
 * <p>Every read is a JPQL query on a real {@code @Entity}; every write is a
 * persist/merge/remove on the same framework persistence context. The physical
 * schema is resolved by the Core-owned connection provider from the
 * authenticated {@code (tenant, plugin)} pair; no table or column identifier is
 * accepted from a caller, a request body, a header or a manifest.</p>
 */
@ApplicationScoped
@Default
@PersistenceUnit("pu-workflow")
public class WorkflowRepository implements PanacheRepositoryBase<WorkflowDefinitionEntity, UUID> {

    /** Paginated typed read; the count runs on the same persistence context. */
    @Transactional
    public TypedPage<Map<String, Object>> query(WorkflowOperation op, Map<String, ?> params, UUID tenantId) {
        if (WorkflowQueries.isWrite(op)) {
            return new TypedPage<>(write(op, params, tenantId), 0, 0);
        }
        Read read = WorkflowQueries.read(op, params == null ? Map.of() : params, tenantId);
        Query query = getEntityManager().createQuery(read.jpql());
        bind(query, read.params());
        query.setFirstResult(read.offset());
        query.setMaxResults(read.limit());
        List<?> entities = query.getResultList();
        List<Map<String, Object>> rows = new ArrayList<>(entities.size());
        for (Object entity : entities) {
            rows.add(TypedStore.row(entity));
        }
        Query count = getEntityManager().createQuery(read.countJpql(), Long.class);
        bind(count, read.params());
        Object total = count.getSingleResult();
        long totalRows = total instanceof Number number ? number.longValue() : rows.size();
        return new TypedPage<>(rows, totalRows, 0);
    }

    /**
     * Strongly consistent read. The named persistence unit routes reads in the
     * read-after-write window to the primary and fails closed on lag/error;
     * this method reuses exactly that routing context.
     */
    public TypedPage<Map<String, Object>> queryPrimary(WorkflowOperation op, Map<String, ?> params, UUID tenantId) {
        return query(op, params, tenantId);
    }

    /** Write through the framework entity lifecycle, returning typed row maps. */
    @Transactional
    public List<Map<String, Object>> write(WorkflowOperation op, Map<String, ?> params, UUID tenantId) {
        return applyWrite(WorkflowQueries.write(op, params == null ? Map.of() : params, tenantId));
    }

    /** Applies several typed writes atomically on one persistence context. */
    @Transactional
    public List<TypedPage<Map<String, Object>>> writeAtomic(
            List<Map.Entry<WorkflowOperation, Map<String, Object>>> operations, UUID tenantId) {
        List<TypedPage<Map<String, Object>>> results = new ArrayList<>(operations.size());
        for (Map.Entry<WorkflowOperation, Map<String, Object>> entry : operations) {
            results.add(new TypedPage<>(
                    applyWrite(WorkflowQueries.write(entry.getKey(), entry.getValue(), tenantId)), 0, 0));
        }
        return results;
    }

    private List<Map<String, Object>> applyWrite(Write write) {
        return switch (write.kind()) {
            case INSERT -> insert(write);
            case UPDATE -> update(write);
            case BULK -> bulk(write);
            case DELETE -> delete(write);
        };
    }

    private List<Map<String, Object>> insert(Write write) {
        Map<String, Object> values = new LinkedHashMap<>(write.values());
        UUID id = values.containsKey("id") ? TypedStore.uuid(values.get("id")) : UUID.randomUUID();
        values.remove("id");
        values.put("id", id);
        Object entity = TypedStore.entity(write.type(), write.tenantId(), values);
        getEntityManager().persist(entity);
        getEntityManager().flush();
        return List.of(TypedStore.projected(entity, write.fields()));
    }

    private List<Map<String, Object>> update(Write write) {
        return applyBulkUpdate(write, true);
    }

    private List<Map<String, Object>> bulk(Write write) {
        return applyBulkUpdate(write, false);
    }

    /**
     * Quarkus enhances entities with Hibernate dirty tracking, so mutating
     * managed entities through reflection is not detected on flush. Writes are
     * executed as typed JPQL bulk updates built from the compile-time entity
     * field map, then the affected rows are re-read inside the same transaction.
     */
    private List<Map<String, Object>> applyBulkUpdate(Write write, boolean checkGuard) {
        if (write.values().isEmpty()) {
            return List.of();
        }
        List<Object> candidates = find(write);
        List<UUID> ids = new ArrayList<>(candidates.size());
        for (Object entity : candidates) {
            if (checkGuard && !guardPassed(entity, write.expected())) {
                continue;
            }
            ids.add(TypedStore.uuid(TypedStore.get(entity, "id")));
        }
        if (ids.isEmpty()) {
            return List.of();
        }
        StringBuilder jpql = new StringBuilder("UPDATE ")
                .append(write.type().getSimpleName()).append(" e SET ");
        Map<String, Object> params = new LinkedHashMap<>();
        int i = 0;
        for (Map.Entry<String, Object> value : write.values().entrySet()) {
            if (i > 0) {
                jpql.append(", ");
            }
            String name = "v" + i++;
            jpql.append("e.").append(TypedStore.camel(value.getKey())).append(" = :").append(name);
            params.put(name, TypedStore.convertForField(write.type(), value.getKey(), value.getValue()));
        }
        jpql.append(" WHERE e.tenantId = :tenantId AND e.id IN :ids");
        params.put("tenantId", write.tenantId());
        params.put("ids", ids);
        Query query = getEntityManager().createQuery(jpql.toString());
        bind(query, params);
        int updated = query.executeUpdate();
        if (updated == 0) {
            return List.of();
        }
        getEntityManager().flush();
        getEntityManager().clear();
        List<Map<String, Object>> rows = new ArrayList<>(ids.size());
        for (UUID id : ids) {
            Object fresh = getEntityManager().find(write.type(), id);
            if (fresh != null) {
                rows.add(TypedStore.projected(fresh, write.fields()));
            }
        }
        return rows;
    }

    private List<Map<String, Object>> delete(Write write) {
        List<Object> matches = find(write);
        List<Map<String, Object>> rows = new ArrayList<>(matches.size());
        for (Object entity : matches) {
            rows.add(TypedStore.projected(entity, write.fields()));
            getEntityManager().remove(entity);
        }
        getEntityManager().flush();
        return rows;
    }

    private List<Object> find(Write write) {
        Query query = getEntityManager().createQuery(
                TypedStore.findJpql(write.type(), write.where()));
        bind(query, write.where());
        return new ArrayList<>(query.getResultList());
    }

    private static boolean guardPassed(Object entity, Map<String, Object> expected) {
        for (Map.Entry<String, Object> guard : expected.entrySet()) {
            Object actual = TypedStore.get(entity, guard.getKey());
            if (actual == null ? guard.getValue() != null : !String.valueOf(actual).equals(String.valueOf(guard.getValue()))) {
                return false;
            }
        }
        return true;
    }

    private static void bind(Query query, Map<String, Object> params) {
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            query.setParameter(entry.getKey(), entry.getValue());
        }
    }
}
