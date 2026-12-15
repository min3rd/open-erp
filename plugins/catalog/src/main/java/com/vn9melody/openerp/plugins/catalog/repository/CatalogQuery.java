package com.vn9melody.openerp.plugins.catalog.repository;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Typed data-access statement for the catalog plugin (ADR-S21-004 1.5 option (b)).
 *
 * <p>A statement never carries a table name, a column name or SQL text. Reads and
 * bulk writes carry an HQL/JPQL string built exclusively from {@code @Entity}
 * names and mapped field paths with named, bound parameters; inserts and
 * update-by-id carry the target entity type and a field-name/value map that the
 * executor applies to a real managed entity. Renaming a mapped field breaks the
 * builder/executor reference at compile time.</p>
 */
public final class CatalogQuery {

    public enum Kind {
        READ, INSERT, UPDATE_BY_ID, BULK, DESCENDANTS, MERGED, MERGED_OPTIONS, PARENTS_WITH_CHILDREN
    }

    private final Kind kind;
    private final String jpql;
    private final Map<String, Object> params;
    private final String countJpql;
    private final Map<String, Object> countParams;
    private final Class<?> entityClass;
    private final Map<String, Object> fields;
    private final Object idValue;
    private final int limit;
    private final int offset;
    private final String orderByField;
    private final boolean descending;
    private final String scope;
    private final UUID scopeTenantId;

    private CatalogQuery(Kind kind, String jpql, Map<String, Object> params,
                         String countJpql, Map<String, Object> countParams,
                         Class<?> entityClass, Map<String, Object> fields, Object idValue,
                         int limit, int offset, String orderByField, boolean descending,
                         String scope, UUID scopeTenantId) {
        this.kind = kind;
        this.jpql = jpql;
        this.params = freeze(params);
        this.countJpql = countJpql;
        this.countParams = freeze(countParams);
        this.entityClass = entityClass;
        this.fields = freeze(fields);
        this.idValue = idValue;
        this.limit = limit;
        this.offset = offset;
        this.orderByField = orderByField;
        this.descending = descending;
        this.scope = scope;
        this.scopeTenantId = scopeTenantId;
    }

    public static CatalogQuery read(String jpql, Map<String, Object> params) {
        return new CatalogQuery(Kind.READ, jpql, params, null, null, null, null, null,
                0, 0, null, false, null, null);
    }

    public static CatalogQuery readOne(String jpql, Map<String, Object> params) {
        return new CatalogQuery(Kind.READ, jpql, params, null, null, null, null, null,
                1, 0, null, false, null, null);
    }

    public static CatalogQuery readPage(String jpql, Map<String, Object> params,
                                        String countJpql, Map<String, Object> countParams,
                                        int limit, int offset) {
        return new CatalogQuery(Kind.READ, jpql, params, countJpql, countParams, null, null, null,
                limit, offset, null, false, null, null);
    }

    public static CatalogQuery insert(Class<?> entityClass, Map<String, Object> fields) {
        return new CatalogQuery(Kind.INSERT, null, null, null, null, entityClass, fields, null,
                0, 0, null, false, null, null);
    }

    public static CatalogQuery updateById(Class<?> entityClass, Object idValue,
                                          Map<String, Object> fields, String scope,
                                          UUID scopeTenantId) {
        return new CatalogQuery(Kind.UPDATE_BY_ID, null, null, null, null, entityClass, fields, idValue,
                0, 0, null, false, scope, scopeTenantId);
    }

    public static CatalogQuery bulk(String jpql, Map<String, Object> params) {
        return new CatalogQuery(Kind.BULK, jpql, params, null, null, null, null, null,
                0, 0, null, false, null, null);
    }

    public static CatalogQuery special(Kind kind, String jpql, Map<String, Object> params,
                                       int limit, int offset) {
        return new CatalogQuery(kind, jpql, params, null, null, null, null, null,
                limit, offset, null, false, null, null);
    }

    public static CatalogQuery merged(String jpql, Map<String, Object> params, int limit, int offset,
                                      boolean options, String orderByField, boolean descending) {
        return new CatalogQuery(options ? Kind.MERGED_OPTIONS : Kind.MERGED, jpql, params,
                null, null, null, null, null, limit, offset, orderByField, descending, null, null);
    }

    public Kind kind() {
        return kind;
    }

    public String jpql() {
        return jpql;
    }

    public Map<String, Object> params() {
        return params;
    }

    public String countJpql() {
        return countJpql;
    }

    public Map<String, Object> countParams() {
        return countParams;
    }

    public Class<?> entityClass() {
        return entityClass;
    }

    public Map<String, Object> fields() {
        return fields;
    }

    public Object idValue() {
        return idValue;
    }

    public int limit() {
        return limit;
    }

    public int offset() {
        return offset;
    }

    public String orderByField() {
        return orderByField;
    }

    public boolean descending() {
        return descending;
    }

    public String scope() {
        return scope;
    }

    public UUID scopeTenantId() {
        return scopeTenantId;
    }

    public boolean isWrite() {
        return kind == Kind.INSERT || kind == Kind.UPDATE_BY_ID || kind == Kind.BULK;
    }

    public boolean returnsRows() {
        return kind == Kind.INSERT || kind == Kind.UPDATE_BY_ID;
    }

    private static Map<String, Object> freeze(Map<String, Object> values) {
        return values == null || values.isEmpty()
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }
}
