package com.vn9melody.openerp.plugin.sdk.data;

import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import org.jboss.logging.Logger;

/**
 * Facade that selects GATEWAY/DIRECT/SHADOW_READ from
 * {@code plugin.data.mode}. The global kill switch
 * {@code plugin.data.direct-enabled=false} always forces GATEWAY (fail-safe),
 * so rollback never requires a code change.
 */
@ApplicationScoped
public class PluginDataAccessRouter implements PluginDataAccess {

    private static final Logger LOG = Logger.getLogger(PluginDataAccessRouter.class);

    private final PluginDataSettings settings;
    private final GatewayPluginDataAccess gateway;
    private final DirectPluginDataAccess direct;
    private final ShadowPluginDataAccess shadow;
    private final TenantContext tenantContext;

    @Inject
    public PluginDataAccessRouter(PluginDataSettings settings, GatewayPluginDataAccess gateway,
                                  DirectPluginDataAccess direct, ShadowPluginDataAccess shadow,
                                  TenantContext tenantContext) {
        this.settings = settings;
        this.gateway = gateway;
        this.direct = direct;
        this.shadow = shadow;
        this.tenantContext = tenantContext;
    }

    public PluginDataAccessRouter(PluginDataSettings settings, GatewayPluginDataAccess gateway,
                                  DirectPluginDataAccess direct, ShadowPluginDataAccess shadow) {
        this(settings, gateway, direct, shadow, null);
    }

    /** Effective mode after applying the global kill switch. */
    public PluginDataAccessMode mode() {
        if (!settings.directEnabled()) {
            return PluginDataAccessMode.GATEWAY;
        }
        return settings.mode() == null ? PluginDataAccessMode.GATEWAY : settings.mode();
    }

    @Override
    public PluginQueryResult query(String queryId, Map<String, ?> params) {
        return current().query(queryId, params);
    }

    @Override
    public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary) {
        return current().query(queryId, params, primary);
    }

    @Override
    public PluginQueryResult write(String queryId, Map<String, ?> params) {
        return current().write(queryId, params);
    }

    @Override
    public PluginQueryResult query(String queryId, Map<String, ?> params, boolean primary, String idempotencyKey) {
        return current().query(queryId, params, primary, idempotencyKey);
    }

    @Override
    public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
        return current().query(queryId, sql, gatewayParams);
    }

    @Override
    public PluginQueryResult query(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams,
                                   boolean primary) {
        return current().query(queryId, sql, gatewayParams, primary);
    }

    @Override
    public PluginQueryResult write(String queryId, PluginSqlQuery sql, Map<String, ?> gatewayParams) {
        return current().write(queryId, sql, gatewayParams);
    }

    @Override
    public List<PluginQueryResult> executeBatch(List<PluginDataBatchStatement> statements) {
        return current().executeBatch(statements);
    }

    @Override
    public List<PluginQueryResult> executeBatch(List<PluginDataBatchStatement> statements, String idempotencyKey) {
        return current().executeBatch(statements, idempotencyKey);
    }

    @Override
    public PluginDbHealthSummary health() {
        PluginDataAccessMode effective = mode();
        if (effective == PluginDataAccessMode.GATEWAY) {
            return gateway.health();
        }
        return direct.health();
    }

    private PluginDataAccess current() {
        PluginDataAccessMode effective = mode();
        LOG.debugf("Plugin data access tenant=%s plugin=%s mode=%s",
                tenantLabel(), settings.pluginKey(), effective);
        return switch (effective) {
            case DIRECT -> direct;
            case SHADOW_READ -> shadow;
            case GATEWAY -> gateway;
        };
    }

    private String tenantLabel() {
        if (tenantContext != null) {
            try {
                if (tenantContext.tenantId() != null) {
                    return tenantContext.tenantId().toString();
                }
            } catch (RuntimeException ignored) {
                // No request scope for background work.
            }
        }
        return settings.tenantId() == null ? "-" : settings.tenantId().toString();
    }
}
