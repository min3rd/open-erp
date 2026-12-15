package com.vn9melody.openerp.plugins.doctpl.data;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Typed data-access statement for the document-template plugin (ADR-S21-004 1.5,
 * option (b)). A statement never carries a table name, a column name or SQL
 * text: reads carry an HQL/JPQL string built exclusively from {@code @Entity}
 * names and mapped field paths with named, bound parameters; inserts and
 * update-by-id carry the target entity type and a field-name/value map that the
 * executor applies to a real managed entity. Renaming a mapped field breaks the
 * builder/executor reference at compile time.
 */
public final class TypedStatement {

    public enum Kind { READ, VIEW_READ, INSERT, UPDATE_BY_ID, UPSERT, BULK }

    private final Kind kind;
    private final String jpql;
    private final Map<String, Object> params;
    private final String countJpql;
    private final Map<String, Object> countParams;
    private final Class<?> entityClass;
    private final Map<String, Object> fields;
    private final Object idValue;
    private final Map<String, Object> matchFields;
    private final String scopeField;
    private final UUID scopeTenantId;
    private final int limit;
    private final int offset;
    private final String viewSql;
    private final String countViewSql;
    private final java.util.List<Object> viewArgs;
    private final java.util.List<Object> countViewArgs;

    private TypedStatement(Kind kind, String jpql, Map<String, Object> params,
                           String countJpql, Map<String, Object> countParams,
                           Class<?> entityClass, Map<String, Object> fields, Object idValue,
                           Map<String, Object> matchFields, String scopeField, UUID scopeTenantId,
                           int limit, int offset, String viewSql, String countViewSql,
                           java.util.List<Object> viewArgs, java.util.List<Object> countViewArgs) {
        this.kind = kind;
        this.jpql = jpql;
        this.params = freeze(params);
        this.countJpql = countJpql;
        this.countParams = freeze(countParams);
        this.entityClass = entityClass;
        this.fields = freeze(fields);
        this.idValue = idValue;
        this.matchFields = freeze(matchFields);
        this.scopeField = scopeField;
        this.scopeTenantId = scopeTenantId;
        this.limit = limit;
        this.offset = offset;
        this.viewSql = viewSql;
        this.countViewSql = countViewSql;
        this.viewArgs = viewArgs;
        this.countViewArgs = countViewArgs;
    }

    public static TypedStatement read(String jpql, Map<String, Object> params) {
        return new TypedStatement(Kind.READ, jpql, params, null, null, null, null, null,
                null, null, null, 0, 0, null, null, null, null);
    }

    public static TypedStatement readOne(String jpql, Map<String, Object> params) {
        return new TypedStatement(Kind.READ, jpql, params, null, null, null, null, null,
                null, null, null, 1, 0, null, null, null, null);
    }

    public static TypedStatement readPage(String jpql, Map<String, Object> params,
                                          String countJpql, Map<String, Object> countParams,
                                          int limit, int offset) {
        return new TypedStatement(Kind.READ, jpql, params, countJpql, countParams, null, null, null,
                null, null, null, limit, offset, null, null, null, null);
    }

    public static TypedStatement insert(Class<?> entityClass, Map<String, Object> fields) {
        return new TypedStatement(Kind.INSERT, null, null, null, null, entityClass, fields, null,
                null, null, null, 0, 0, null, null, null, null);
    }

    public static TypedStatement updateById(Class<?> entityClass, Object idValue,
                                            Map<String, Object> fields, String scopeField,
                                            UUID scopeTenantId) {
        return new TypedStatement(Kind.UPDATE_BY_ID, null, null, null, null, entityClass, fields,
                idValue, null, scopeField, scopeTenantId, 0, 0, null, null, null, null);
    }

    /** Updates the single entity matching every field in {@code match} (including tenant). */
    public static TypedStatement update(Class<?> entityClass, Map<String, Object> match,
                                        Map<String, Object> fields) {
        Object id = match == null ? null : match.get("id");
        return new TypedStatement(Kind.UPDATE_BY_ID, null, null, null, null, entityClass, fields,
                id, match, null, null, 0, 0, null, null, null, null);
    }

    public static TypedStatement bulk(String jpql, Map<String, Object> params) {
        return new TypedStatement(Kind.BULK, jpql, params, null, null, null, null, null,
                null, null, null, 0, 0, null, null, null, null);
    }

    public Kind kind() { return kind; }
    public String jpql() { return jpql; }
    public Map<String, Object> params() { return params; }
    public String countJpql() { return countJpql; }
    public Map<String, Object> countParams() { return countParams; }
    public Class<?> entityClass() { return entityClass; }
    public Map<String, Object> fields() { return fields; }
    public Object idValue() { return idValue; }
    public Map<String, Object> matchFields() { return matchFields; }
    public String scopeField() { return scopeField; }
    public UUID scopeTenantId() { return scopeTenantId; }
    public int limit() { return limit; }
    public int offset() { return offset; }

    /** Finds the entity matching every field in {@code match}; updates it or inserts a new one. */
    public static TypedStatement upsert(Class<?> entityClass, Map<String, Object> match,
                                        Map<String, Object> fields) {
        return new TypedStatement(Kind.UPSERT, null, null, null, null, entityClass, fields,
                null, match, null, null, 0, 0, null, null, null, null);
    }

    /** A2 cross-plugin contract view read via the plugin credential (typed JDBC). */
    public static TypedStatement viewRead(String viewSql, java.util.List<Object> viewArgs,
                                          String countViewSql, java.util.List<Object> countViewArgs,
                                          int limit, int offset) {
        return new TypedStatement(Kind.VIEW_READ, null, null, null, null, null, null, null,
                null, null, null, limit, offset, viewSql, countViewSql, viewArgs, countViewArgs);
    }

    public String viewSql() { return viewSql; }
    public String countViewSql() { return countViewSql; }
    public java.util.List<Object> viewArgs() { return viewArgs; }
    public java.util.List<Object> countViewArgs() { return countViewArgs; }

    public boolean isWrite() {
        return kind == Kind.INSERT || kind == Kind.UPDATE_BY_ID || kind == Kind.UPSERT || kind == Kind.BULK;
    }

    public boolean returnsRows() {
        return kind == Kind.INSERT || kind == Kind.UPDATE_BY_ID || kind == Kind.UPSERT;
    }

    private static Map<String, Object> freeze(Map<String, Object> values) {
        return values == null || values.isEmpty()
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }
}
