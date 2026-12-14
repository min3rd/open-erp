package com.vn9melody.openerp.modules.plugin.data;

import com.vn9melody.openerp.core.enums.TenantPluginStatus;
import com.vn9melody.openerp.modules.plugin.model.PluginCatalog;
import com.vn9melody.openerp.modules.plugin.model.PluginVersion;
import com.vn9melody.openerp.modules.plugin.model.TenantPlugin;
import com.vn9melody.openerp.modules.plugin.repository.PluginCatalogRepository;
import com.vn9melody.openerp.modules.plugin.repository.PluginVersionRepository;
import com.vn9melody.openerp.modules.plugin.repository.TenantPluginRepository;
import com.vn9melody.openerp.modules.plugin.datasource.TenantDatasourceService;
import com.vn9melody.openerp.modules.plugin.service.PluginEntityRegistrar;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

/**
 * P5: the core owns every plugin schema. On startup it ensures each active
 * plugin's schema exists and applies the migrations declared by the published
 * manifest (bundle from artifact storage or the mounted migration directory).
 * Plugin containers no longer run Flyway or hold database credentials.
 *
 * <p>Sprint 21 / TASK-605-607: schema/ownership/ACL provisioning goes through
 * {@link TenantDatasourceService} (provisioner identity, {@code <schema>_owner},
 * {@code openerp_migrator} membership) and the migration executor uses the
 * provisioner -> migrator -> owner chain. After migrating, the manifest is
 * verified against the real schema; a mismatch is logged and the startup path
 * stays fail-closed instead of silently repairing it.</p>
 */
@ApplicationScoped
public class PluginSchemaBootstrap {

    private static final Logger LOG = Logger.getLogger(PluginSchemaBootstrap.class);

    @Inject
    TenantPluginRepository tenantPluginRepository;

    @Inject
    PluginCatalogRepository catalogRepository;

    @Inject
    PluginVersionRepository versionRepository;

    @Inject
    PluginMigrationExecutor migrationExecutor;

    @Inject
    TenantDatasourceService datasourceService;

    @Inject
    PluginEntityRegistrar entityRegistrar;

    void onStart(@Observes StartupEvent event) {
        for (TenantPlugin ledger : tenantPluginRepository.list("status", TenantPluginStatus.ACTIVE)) {
            if (ledger.storageSchema == null || ledger.storageSchema.isBlank()
                    || ledger.installedVersion == null || ledger.installedVersion.isBlank()) {
                continue;
            }
            if (!datasourceService.isManagedSchema(ledger.storageSchema)) {
                // Legacy/corrupt ledger rows (for example storage_schema=public)
                // must never trigger ownership/DDL against a shared schema.
                LOG.warnf("Plugin schema bootstrap skipped %s/%s: unmanaged schema %s",
                        ledger.pluginKey, ledger.tenantId, ledger.storageSchema);
                continue;
            }
            PluginCatalog catalog = catalogRepository.findById(ledger.catalogId);
            if (catalog == null) {
                continue;
            }
            PluginVersion version = versionRepository
                    .findByCatalogAndVersion(catalog.id, ledger.installedVersion)
                    .orElse(null);
            if (version == null) {
                continue;
            }
            try {
                datasourceService.ensureSchemaOwnership(ledger.storageSchema);
                int applied = migrationExecutor.migrate(ledger.tenantId, ledger.pluginKey,
                        version.version, version.manifest, version.distribution, ledger.storageSchema);
                entityRegistrar.verify(ledger.pluginKey, version.entities,
                        version.manifest.path("migrations"), ledger.storageSchema);
                if (applied > 0) {
                    LOG.infof("Plugin schema ready: %s@%s tenant=%s schema=%s (%d migration(s))",
                            ledger.pluginKey, ledger.installedVersion, ledger.tenantId,
                            ledger.storageSchema, applied);
                }
            } catch (RuntimeException e) {
                LOG.warnf("Plugin schema bootstrap skipped %s/%s: %s",
                        ledger.pluginKey, ledger.tenantId, e.getMessage());
            }
        }
    }
}
