package com.vn9melody.openerp.plugins.workflow.repository;

import jakarta.persistence.Column;
import jakarta.persistence.Transient;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Framework-typed bridge between the operation catalogue and real JPA
 * entities (ADR-S21-004 1.5 option b).
 *
 * <p>Every predicate and projection is expressed as a JPQL path over a real
 * {@code @Entity}; no physical identifier is ever read from this class. Row
 * keys are derived from the Java field names via the deterministic
 * camelCase-to-snake_case convention the service DTOs already use.</p>
 */
final class TypedStore {

    private TypedStore() {
    }

    /** A read executed through {@code EntityManager.createQuery} (JPQL, not native SQL). */
    record Read(Class<?> type, String jpql, String countJpql,
                Map<String, Object> params, int offset, int limit) {
    }

    /** A write executed through the framework persistence context. */
    record Write(Class<?> type, Kind kind, UUID tenantId,
                 Map<String, Object> values, Map<String, Object> where,
                 Map<String, Object> expected, List<String> fields) {
        enum Kind { INSERT, UPDATE, DELETE, BULK }
    }

    private static final Map<Class<?>, Map<String, Field>> FIELDS = new ConcurrentHashMap<>();

    private static Map<String, Field> fields(Class<?> type) {
        return FIELDS.computeIfAbsent(type, t -> {
            Map<String, Field> byKey = new LinkedHashMap<>();
            for (Field field : t.getDeclaredFields()) {
                if (!isBusinessField(field)) {
                    continue;
                }
                field.setAccessible(true);
                byKey.put(snake(field.getName()), field);
            }
            return Collections.unmodifiableMap(byKey);
        });
    }

    /**
     * Only real business fields are exposed to the typed catalogue. Hibernate
     * bytecode enhancement injects synthetic tracking fields (for example
     * {@code $$_hibernate_entity_entry_holder}) and helper maps; leaking them
     * into row maps breaks JSON serialization (BUG-704).
     */
    private static boolean isBusinessField(Field field) {
        int modifiers = field.getModifiers();
        if (Modifier.isStatic(modifiers)
                || Modifier.isTransient(modifiers)
                || field.isSynthetic()
                || field.isAnnotationPresent(Transient.class)) {
            return false;
        }
        String name = field.getName();
        String lower = name.toLowerCase(Locale.ROOT);
        return !"fields".equals(name)
                && !name.startsWith("$$_")
                && !name.startsWith("$Hibernate")
                && !lower.contains("hibernate");
    }

    static boolean supports(Class<?> type, String key) {
        return fields(type).containsKey(key);
    }

    /** Materialises a framework entity from typed values keyed by snake_case field name. */
    static Object entity(Class<?> type, UUID tenantId, Map<String, Object> values) {
        Object entity = instantiate(type);
        set(entity, "tenant_id", tenantId);
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            set(entity, entry.getKey(), entry.getValue());
        }
        return entity;
    }

    static Object instantiate(Class<?> type) {
        try {
            return type.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot instantiate entity " + type.getName(), e);
        }
    }

    static void set(Object entity, String key, Object raw) {
        Field field = fields(entity.getClass()).get(key);
        if (field == null) {
            throw new IllegalArgumentException("Unknown entity field: " + key
                    + " on " + entity.getClass().getName()
                    + " available=" + fields(entity.getClass()).keySet());
        }
        try {
            field.set(entity, convert(raw, field.getType()));
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot set entity field: " + key, e);
        }
    }

    static Object get(Object entity, String key) {
        Field field = fields(entity.getClass()).get(key);
        if (field == null) {
            return null;
        }
        try {
            return field.get(entity);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read entity field: " + key, e);
        }
    }

    /** Snake_case row map for the tolerant service readers; keys come from Java fields. */
    static Map<String, Object> row(Object entity) {
        Map<String, Object> row = new LinkedHashMap<>();
        for (String key : fields(entity.getClass()).keySet()) {
            row.put(key, get(entity, key));
        }
        return row;
    }

    static Map<String, Object> projected(Object entity, List<String> keys) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", get(entity, "id"));
        row.put("tenant_id", get(entity, "tenant_id"));
        if (keys == null || keys.isEmpty()) {
            row.putAll(row(entity));
            return row;
        }
        for (String key : keys) {
            row.put(key, get(entity, key));
        }
        return row;
    }

    static Map<String, Object> values(Map<String, ?> params, List<String> keys,
                                      List<String> requiredKeys) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (String key : keys) {
            Object value = params.get(key);
            if (value == null && requiredKeys.contains(key)) {
                throw new IllegalArgumentException("Missing required parameter: " + key);
            }
            if (value != null) {
                values.put(key, value);
            }
        }
        return values;
    }

    static UUID uuidOrNull(Object value) {
        return value == null ? null : uuid(value);
    }

    static List<UUID> uuidsOrEmpty(Object value) {
        return value == null ? List.of() : uuids(value);
    }

    static Map<String, Object> where(UUID tenantId, Map<String, ?> params, List<String> keys) {
        Map<String, Object> where = new LinkedHashMap<>();
        where.put("tenant_id", tenantId);
        for (String key : keys) {
            Object value = params.get(key);
            if (value != null) {
                where.put(key, value);
            }
        }
        return where;
    }

    static Map<String, Object> expected(Map<String, ?> params) {
        Object value = params.get("expected_status");
        return value == null ? Map.of() : Map.of("status", value);
    }

    /** Typed JPQL predicate for entity lookup; keys are entity field names. */
    static String findJpql(Class<?> type, Map<String, Object> where) {
        StringBuilder jpql = new StringBuilder("SELECT e FROM ")
                .append(type.getSimpleName()).append(" e WHERE ");
        boolean first = true;
        for (String key : where.keySet()) {
            if (!first) {
                jpql.append(" AND ");
            }
            first = false;
            jpql.append("e.").append(camel(key)).append(" = :").append(key);
        }
        return jpql.toString();
    }

    static String camel(String snake) {
        StringBuilder out = new StringBuilder();
        boolean upper = false;
        for (int i = 0; i < snake.length(); i++) {
            char ch = snake.charAt(i);
            if (ch == '_') {
                upper = true;
            } else if (upper) {
                out.append(Character.toUpperCase(ch));
                upper = false;
            } else {
                out.append(ch);
            }
        }
        return out.toString();
    }

    static String snake(String camel) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < camel.length(); i++) {
            char ch = camel.charAt(i);
            if (Character.isUpperCase(ch) && i > 0) {
                out.append('_');
            }
            out.append(Character.toLowerCase(ch));
        }
        return out.toString();
    }

    /** Converts a raw snake_case column value to the mapped Java field type. */
    static Object convertForField(Class<?> type, String snakeKey, Object raw) {
        Field field = fields(type).get(snakeKey);
        if (field == null) {
            throw new IllegalArgumentException("Unknown entity field: " + snakeKey
                    + " on " + type.getName());
        }
        return convert(raw, field.getType());
    }

    private static Object convert(Object raw, Class<?> target) {
        if (raw == null) {
            return null;
        }
        if (target.isInstance(raw)) {
            return raw;
        }
        if (target == UUID.class) {
            return raw instanceof UUID uuid ? uuid : UUID.fromString(String.valueOf(raw).trim());
        }
        if (target == String.class) {
            return String.valueOf(raw);
        }
        if (target == LocalDate.class) {
            return raw instanceof LocalDate date ? date : LocalDate.parse(String.valueOf(raw).trim());
        }
        if (target == Instant.class) {
            return instant(raw);
        }
        if (target == Integer.class || target == int.class) {
            return raw instanceof Number number ? number.intValue() : Integer.parseInt(String.valueOf(raw).trim());
        }
        if (target == Long.class || target == long.class) {
            return raw instanceof Number number ? number.longValue() : Long.parseLong(String.valueOf(raw).trim());
        }
        if (target == Boolean.class || target == boolean.class) {
            return raw instanceof Boolean bool ? bool : Boolean.parseBoolean(String.valueOf(raw).trim());
        }
        return raw;
    }

    static Object instant(Object raw) {
        if (raw instanceof Instant instant) {
            return instant;
        }
        if (raw instanceof Number number) {
            return Instant.ofEpochMilli(number.longValue());
        }
        String text = String.valueOf(raw).trim();
        try {
            return OffsetDateTime.parse(text).toInstant();
        } catch (DateTimeParseException ignored) {
            try {
                return Instant.parse(text);
            } catch (DateTimeParseException again) {
                return LocalDate.parse(text).atStartOfDay().toInstant(ZoneOffset.UTC);
            }
        }
    }

    /** Compact JPQL predicate builder over entity field paths. */
    static final class Predicates {
        private final List<String> clauses = new ArrayList<>();
        private final Map<String, Object> params = new LinkedHashMap<>();

        Predicates tenant(UUID tenantId) {
            return eq("tenantId", "tenantId", tenantId);
        }

        Predicates eq(String path, String param, Object value) {
            if (value != null) {
                clauses.add("e." + path + " = :" + param);
                params.put(param, value);
            }
            return this;
        }

        Predicates lowerEq(String path, String param, Object value) {
            if (value != null) {
                clauses.add("LOWER(e." + path + ") = LOWER(:" + param + ")");
                params.put(param, value);
            }
            return this;
        }

        Predicates like(String path, String param, Object value) {
            if (value != null && !String.valueOf(value).isEmpty()) {
                clauses.add("LOWER(e." + path + ") LIKE LOWER(:" + param + ")");
                params.put(param, "%" + value + "%");
            }
            return this;
        }

        Predicates existsIn(String entityPath, String fieldPath, String param,
                            Object value, UUID tenantId) {
            if (value == null) {
                return this;
            }
            params.put(param, value);
            params.put(param + "Tenant", tenantId);
            clauses.add("EXISTS (SELECT 1 FROM " + entityPath + " sub WHERE sub."
                    + fieldPath + " = :" + param + " AND sub.tenantId = :" + param + "Tenant)");
            return this;
        }

        Predicates raw(String clause, Map<String, Object> values) {
            clauses.add(clause);
            params.putAll(values);
            return this;
        }

        String where() {
            return clauses.isEmpty() ? "" : " WHERE " + String.join(" AND ", clauses);
        }

        Map<String, Object> params() {
            return Map.copyOf(params);
        }
    }

    static Read read(Class<?> type, Predicates where, String order, Map<String, ?> params,
                     int defaultSize, int maxSize) {
        int requested = intParam(params, "size", defaultSize);
        int size = Math.max(1, Math.min(requested, Math.max(1, maxSize)));
        int page = Math.max(0, intParam(params, "page", 0));
        String clause = where.where();
        String jpql = "SELECT e FROM " + type.getSimpleName() + " e" + clause
                + (order == null ? "" : " ORDER BY " + order);
        String countJpql = "SELECT COUNT(e) FROM " + type.getSimpleName() + " e" + clause;
        return new Read(type, jpql, countJpql, where.params(), page * size, size);
    }

    static int intParam(Map<String, ?> params, String key, int fallback) {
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

    static Object require(Map<String, ?> params, String key) {
        Object value = params.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing required parameter: " + key);
        }
        return value;
    }

    static UUID uuid(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        return UUID.fromString(String.valueOf(value).trim());
    }

    static List<UUID> uuids(Object value) {
        List<UUID> out = new ArrayList<>();
        if (value instanceof Iterable<?> items) {
            for (Object item : items) {
                if (item != null) {
                    out.add(uuid(item));
                }
            }
        } else if (value != null) {
            out.add(uuid(value));
        }
        return out;
    }

    static String lower(String value) {
        return value == null ? null : value.toLowerCase(Locale.ROOT);
    }
}
