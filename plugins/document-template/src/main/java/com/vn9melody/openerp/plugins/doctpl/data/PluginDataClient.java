package com.vn9melody.openerp.plugins.doctpl.data;

import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.doctpl.service.DocumentTemplateTypedQueries;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Typed data access for the document-template plugin. Callers supply only a
 * compile-time operation id and bound parameter values; the plugin-owned typed
 * catalogue ({@link DocumentTemplateTypedQueries}) resolves fixed {@code @Entity} names and
 * mapped field paths. Execution goes through {@link TypedQueryExecutor} on the
 * plugin persistence unit's real EntityManager — no SQL text, descriptor,
 * a native-SQL query API or interpolated input.
 */
@ApplicationScoped
public class PluginDataClient {

    @Inject
    TypedQueryExecutor executor;

    @Inject
    TenantContext context;

    PluginDataClientExecutorOverride executorOverride;

    public PluginDataClient() {}

    /** Test hook: bypass CDI while keeping the same operation-id contract. */
    public PluginDataClient(TypedQueryExecutor executor, TenantContext context) {
        this.executor = executor;
        this.context = context;
    }

    /** Functional seam for unit tests that drive the catalogue without a database. */
    public interface PluginDataClientExecutorOverride {
        PluginQueryResult query(String queryId, Map<String, ?> params);
        PluginQueryResult write(String queryId, Map<String, ?> params);
        List<PluginQueryResult> batch(List<BatchStatement> statements);
    }

    public PluginQueryResult query(String queryId, Map<String, ?> params) {
        if (executorOverride != null) {
            return executorOverride.query(queryId, params);
        }
        UUID tenant = tenant();
        return executor().execute(tenant, DocumentTemplateTypedQueries.build(queryId, params, tenant));
    }

    public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary) {
        return query(queryId, params);
    }

    public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary, String idempotencyKey) {
        return query(queryId, params);
    }

    /**
     * Kept as an overridable seam for callers/tests that pre-resolve the
     * statement; the descriptor is resolved again by operation id so no SQL or
     * caller-supplied identifier crosses this boundary.
     */
    public PluginQueryResult query(String queryId, TypedStatement statement, Map<String, ?> params) {
        return query(queryId, params);
    }

    public PluginQueryResult query(String queryId, TypedStatement statement, Map<String, ?> params,
                                   boolean primary, String idempotencyKey) {
        return query(queryId, params);
    }

    public PluginQueryResult write(String queryId, Map<String, ?> params) {
        if (executorOverride != null) {
            return executorOverride.write(queryId, params);
        }
        UUID tenant = tenant();
        return executor().execute(tenant, DocumentTemplateTypedQueries.build(queryId, params, tenant));
    }

    public PluginQueryResult write(String queryId, TypedStatement statement, Map<String, ?> params) {
        return write(queryId, params);
    }

    public record BatchStatement(String queryId, Map<String, ?> params) {}

    public List<PluginQueryResult> executeBatch(List<BatchStatement> statements, String idempotencyKey) {
        if (executorOverride != null) {
            return executorOverride.batch(statements);
        }
        UUID tenant = tenant();
        List<TypedStatement> resolved = new ArrayList<>(statements.size());
        for (BatchStatement statement : statements) {
            resolved.add(DocumentTemplateTypedQueries.build(statement.queryId(), statement.params(), tenant));
        }
        return executor().executeBatch(tenant, resolved);
    }

    private TypedQueryExecutor executor() {
        if (executor == null) {
            throw new IllegalStateException("TypedQueryExecutor is required for typed data access");
        }
        return executor;
    }

    private UUID tenant() {
        UUID tenant = context == null ? null : context.tenantId();
        if (tenant == null) {
            throw new IllegalStateException("tenant context required for typed data access");
        }
        return tenant;
    }
}
