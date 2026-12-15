package com.vn9melody.openerp.plugins.doctpl.data;

import com.vn9melody.openerp.plugin.sdk.data.PluginDbClient;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.Column;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Executes {@link TypedStatement} through the plugin persistence unit's real
 * {@link EntityManager}. JPQL is used for every read and bulk write; inserts and
 * update-by-id target a managed {@code @Entity} instance. No SQL text, table
 * name, column name or a native-SQL query API is involved (ADR-S21-004 1.5
 * option (b)). The authenticated tenant is bound through {@link TenantContextBridge}
 * so the SPI connection provider pins {@code SET LOCAL search_path} inside the JTA
 * transaction and restores it in {@code finally}.
 */
@ApplicationScoped
public class TypedQueryExecutor {

    @Inject
    @PersistenceUnit("pu-document-template")
    EntityManager entityManager;

    /** A2 contract-view reads use the short-lived plugin credential, not the PU. */
    @Inject
    PluginDbClient contractDb;

    /** Direct test hook used by the live-PU integration test outside CDI. */
    public TypedQueryExecutor() {}

    public TypedQueryExecutor(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Transactional
    public PluginQueryResult execute(UUID tenantId, TypedStatement statement) {
        if (tenantId == null) {
            throw new IllegalStateException("tenant context required for typed data access");
        }
        return TenantContextBridge.withTenant(tenantId, () -> run(statement));
    }

    /** Runs a fixed batch inside one JTA transaction (same tenant for every statement). */
    @Transactional
    public List<PluginQueryResult> executeBatch(UUID tenantId, List<TypedStatement> statements) {
        if (tenantId == null) {
            throw new IllegalStateException("tenant context required for typed data access");
        }
        return TenantContextBridge.withTenant(tenantId, () -> {
            List<PluginQueryResult> results = new ArrayList<>(statements.size());
            for (TypedStatement statement : statements) {
                results.add(run(statement));
            }
            return results;
        });
    }

    private PluginQueryResult run(TypedStatement statement) {
        return switch (statement.kind()) {
            case READ -> read(statement);
            case INSERT -> insert(statement);
            case UPDATE_BY_ID -> updateById(statement);
            case BULK -> bulk(statement);
            case VIEW_READ -> viewRead(statement);
            case UPSERT -> upsert(statement);
        };
    }

    private PluginQueryResult upsert(TypedStatement statement) {
        String entity = statement.entityClass().getSimpleName();
        StringBuilder jpql = new StringBuilder("SELECT t FROM ").append(entity).append(" t WHERE");
        Map<String, Object> params = new LinkedHashMap<>();
        int i = 0;
        for (Map.Entry<String, Object> entry : statement.matchFields().entrySet()) {
            if (i++ > 0) jpql.append(" AND");
            String name = "m" + i;
            jpql.append(" t.").append(entry.getKey()).append(" = :").append(name);
            params.put(name, entry.getValue());
        }
        @SuppressWarnings("unchecked")
        List<Object> found = bind(entityManager.createQuery(jpql.toString()), params).getResultList();
        Object target;
        if (found.isEmpty()) {
            target = instantiate(statement.entityClass());
            applyFields(target, statement.matchFields());
            entityManager.persist(target);
        } else {
            target = found.get(0);
        }
        applyFields(target, statement.fields());
        entityManager.flush();
        return new PluginQueryResult(List.of(toRow(target)), 0, 1);
    }

    private PluginQueryResult viewRead(TypedStatement statement) {
        List<Map<String, Object>> rows = contractDb.queryMaps(
                statement.viewSql(), statement.viewArgs().toArray());
        long total = 0L;
        if (statement.countViewSql() != null) {
            List<Map<String, Object>> counted = contractDb.queryMaps(
                    statement.countViewSql(), statement.countViewArgs().toArray());
            if (!counted.isEmpty()) {
                Object value = counted.get(0).values().iterator().next();
                total = value instanceof Number number ? number.longValue() : 0L;
            }
        }
        return new PluginQueryResult(rows, total, 0);
    }

    private PluginQueryResult read(TypedStatement statement) {
        Query query = bind(entityManager.createQuery(statement.jpql()), statement.params());
        if (statement.limit() > 0) {
            query.setMaxResults(statement.limit());
        }
        if (statement.offset() > 0) {
            query.setFirstResult(statement.offset());
        }
        List<?> result = query.getResultList();
        List<Map<String, Object>> rows = new ArrayList<>(result.size());
        for (Object item : result) {
            rows.add(toRow(item));
        }
        long total = 0L;
        if (statement.countJpql() != null) {
            Query count = bind(entityManager.createQuery(statement.countJpql()), statement.countParams());
            Object value = count.getSingleResult();
            total = value instanceof Number number ? number.longValue() : 0L;
        }
        return new PluginQueryResult(rows, total, 0);
    }

    private PluginQueryResult insert(TypedStatement statement) {
        Object entity = instantiate(statement.entityClass());
        applyFields(entity, statement.fields());
        fillAuditDefaults(entity);
        entityManager.persist(entity);
        entityManager.flush();
        return new PluginQueryResult(List.of(toRow(entity)), 0, 1);
    }

    private PluginQueryResult updateById(TypedStatement statement) {
        Object entity = entityManager.find(statement.entityClass(), statement.idValue());
        if (entity == null || !matches(entity, statement)) {
            return new PluginQueryResult(List.of(), 0, 0);
        }
        applyFields(entity, statement.fields());
        entityManager.flush();
        return new PluginQueryResult(List.of(toRow(entity)), 0, 1);
    }

    private boolean matches(Object entity, TypedStatement statement) {
        if (!statement.matchFields().isEmpty()) {
            for (Map.Entry<String, Object> entry : statement.matchFields().entrySet()) {
                Object actual = readField(entity, entry.getKey());
                Object expected = coerce(entry.getValue(), actual == null ? Object.class : actual.getClass());
                if (!java.util.Objects.equals(expected, actual)) {
                    return false;
                }
            }
            return true;
        }
        return scopeMatches(entity, statement);
    }

    private PluginQueryResult bulk(TypedStatement statement) {
        int affected = bind(entityManager.createQuery(statement.jpql()), statement.params()).executeUpdate();
        return new PluginQueryResult(List.of(), 0, affected);
    }

    private boolean scopeMatches(Object entity, TypedStatement statement) {
        String scopeField = statement.scopeField();
        UUID expected = statement.scopeTenantId();
        if (scopeField == null || expected == null) {
            return true;
        }
        Object actual = readField(entity, scopeField);
        return expected.equals(actual);
    }

    private static Query bind(Query query, Map<String, Object> params) {
        if (params != null) {
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                query.setParameter(entry.getKey(), entry.getValue());
            }
        }
        return query;
    }

    /** honour DB-side DEFAULT(now()) semantics for audit columns on managed inserts. */
    private static void fillAuditDefaults(Object entity) {
        for (String name : new String[] {"createdAt", "updatedAt"}) {
            try {
                Field field = field(entity.getClass(), name);
                if (field.get(entity) == null && field.getType() == Instant.class) {
                    field.set(entity, Instant.now());
                }
            } catch (IllegalArgumentException missing) {
                // entity does not map this audit column; nothing to default
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("Cannot default audit field " + name, e);
            }
        }
    }

    private static Object instantiate(Class<?> type) {
        try {
            return type.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot instantiate entity " + type.getName(), e);
        }
    }

    private static void applyFields(Object entity, Map<String, Object> fields) {
        for (Map.Entry<String, Object> entry : fields.entrySet()) {
            Field field = field(entity.getClass(), entry.getKey());
            try {
                field.set(entity, coerce(entry.getValue(), field.getType()));
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("Cannot set field " + entry.getKey(), e);
            }
        }
    }

    private static Object readField(Object entity, String name) {
        Field field = field(entity.getClass(), name);
        try {
            return field.get(entity);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read field " + name, e);
        }
    }

    private static Field field(Class<?> type, String name) {
        Class<?> current = type;
        while (current != null) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new IllegalArgumentException("Unknown mapped field '" + name + "' on " + type.getName());
    }

    /**
     * Maps a managed entity to the column-keyed row shape consumed by the DTOs.
     * Column keys come from the compile-time {@code @Column} annotations on the
     * entity, never from caller input or a descriptor.
     */
    private static Map<String, Object> toRow(Object item) {
        Map<String, Object> row = new LinkedHashMap<>();
        if (item instanceof Object[] cells) {
            return row; // reserved for tuple projections; catalog uses entity reads
        }
        for (Field field : item.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            Column column = field.getAnnotation(Column.class);
            if (column == null || column.name() == null || column.name().isBlank()) {
                continue;
            }
            field.setAccessible(true);
            try {
                row.put(column.name(), field.get(item));
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("Cannot read column field " + field.getName(), e);
            }
        }
        return row;
    }

    private static Object coerce(Object value, Class<?> target) {
        if (value == null) {
            return null;
        }
        if (target.isInstance(value)) {
            return value;
        }
        String text = String.valueOf(value).trim();
        if (target == UUID.class) {
            return UUID.fromString(text);
        }
        if (target == Instant.class) {
            return value instanceof OffsetDateTime odt ? odt.toInstant() : Instant.parse(text);
        }
        if (target == java.sql.Timestamp.class) {
            return java.sql.Timestamp.from(((Instant) value));
        }
        if (target == LocalDate.class) {
            return LocalDate.parse(text.length() > 10 ? text.substring(0, 10) : text);
        }
        if (target == LocalTime.class) {
            return LocalTime.parse(text);
        }
        if (target == Long.class || target == long.class) {
            return value instanceof Number n ? n.longValue() : Long.parseLong(text);
        }
        if (target == Integer.class || target == int.class) {
            return value instanceof Number n ? n.intValue() : Integer.parseInt(text);
        }
        if (target == Boolean.class || target == boolean.class) {
            return Boolean.parseBoolean(text);
        }
        if (target == String.class) {
            return String.valueOf(value);
        }
        return value;
    }
}
