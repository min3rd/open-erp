package com.vn9melody.openerp.modules.plugin.runtime;

import com.vn9melody.openerp.modules.plugin.datasource.TenantDatasourceService;
import com.vn9melody.openerp.modules.plugin.model.TenantPlugin;
import com.vn9melody.openerp.modules.plugin.repository.TenantPluginRepository;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.util.List;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Sprint 20 / FEAT-68 D-04: idempotent backfill of tenant plugin role grants
 * for installations created before the in-process runtime. Only runs in
 * SINGLE_COMPANY; SaaS installs keep their existing lifecycle.
 */
@ApplicationScoped
public class PluginRoleBackfillJob {

    private static final Logger LOG = Logger.getLogger(PluginRoleBackfillJob.class);

    @Inject
    TenantDatasourceService datasourceService;

    @Inject
    TenantPluginRepository tenantPluginRepository;

    @ConfigProperty(name = "openerp.plugin.runtime.mode", defaultValue = "container")
    String runtimeMode;

    void onStart(@Observes StartupEvent event) {
        if (!"inprocess".equalsIgnoreCase(runtimeMode)) {
            return;
        }
        try {
            List<TenantPlugin> ledgers = QuarkusTransaction.requiringNew().call(() ->
                    tenantPluginRepository.list("storageSchema is not null"));
            int granted = 0;
            for (TenantPlugin ledger : ledgers) {
                if (ledger.storageSchema == null || ledger.storageSchema.isBlank()) {
                    continue;
                }
                datasourceService.grantRoleToOwner(ledger.storageSchema);
                granted++;
            }
            LOG.infof("PLUGIN_ROLE_BACKFILL tenants=%d", granted);
        } catch (RuntimeException e) {
            LOG.warnf("Plugin role backfill skipped: %s", e.getMessage());
        }
    }
}
