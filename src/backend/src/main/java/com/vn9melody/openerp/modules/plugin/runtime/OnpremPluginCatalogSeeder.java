package com.vn9melody.openerp.modules.plugin.runtime;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.enums.PluginCatalogStatus;
import com.vn9melody.openerp.core.enums.PluginDistributionType;
import com.vn9melody.openerp.core.enums.PluginMigrationPolicy;
import com.vn9melody.openerp.core.enums.PluginReleaseStatus;
import com.vn9melody.openerp.core.enums.PluginRollbackStrategy;
import com.vn9melody.openerp.core.enums.PluginVisibility;
import com.vn9melody.openerp.modules.plugin.model.PluginCatalog;
import com.vn9melody.openerp.modules.plugin.model.PluginVersion;
import com.vn9melody.openerp.modules.plugin.repository.PluginCatalogRepository;
import com.vn9melody.openerp.modules.plugin.repository.PluginVersionRepository;
import com.vn9melody.openerp.modules.plugin.service.PluginSemver;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.runtime.StartupEvent;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Sprint 20 / FEAT-68 D-05: seeds {@code plugin_catalog} + {@code plugin_versions}
 * from the verified on-premise bundle before tenant provisioning. This replaces
 * the SaaS upload/publish path for employee/attendance and every bundled plugin.
 * Idempotent and fail-closed on checksum errors.
 */
@ApplicationScoped
public class OnpremPluginCatalogSeeder {

    private static final Logger LOG = Logger.getLogger(OnpremPluginCatalogSeeder.class);

    @Inject
    OnpremBundleRegistry bundleRegistry;

    @Inject
    PluginCatalogRepository catalogRepository;

    @Inject
    PluginVersionRepository versionRepository;

    @Inject
    ObjectMapper objectMapper;

    @ConfigProperty(name = "openerp.plugin.runtime.mode", defaultValue = "container")
    String runtimeMode;

    @ConfigProperty(name = "openerp.core.version", defaultValue = "1.0.0")
    String coreVersion;

    @ConfigProperty(name = "openerp.platform.system-tenant-id",
            defaultValue = "00000000-0000-0000-0000-000000000001")
    String systemTenantId;

    private volatile boolean seeded;

    @Priority(10)
    void onStart(@Observes StartupEvent event) {
        ensureSeeded();
    }

    /**
     * Idempotent and safe to call from startup observers in any order. The
     * single-company first-run must see the bundle versions before it provisions
     * the default plugins; relying on observer ordering alone installed the
     * stale Flyway-seeded versions (catalog 1.0.0 instead of the bundled
     * 1.0.10) on a fresh database.
     */
    public synchronized void ensureSeeded() {
        if (seeded || !"inprocess".equalsIgnoreCase(runtimeMode)) {
            return;
        }
        OnpremBundleRegistry.Bundle bundle = bundleRegistry.load()
                .orElseThrow(() -> new IllegalStateException(
                        "PLUGIN_CATALOG_SEED_FAILED: onprem-bundle.json not found"));
        if (bundle.plugins().isEmpty()) {
            throw new IllegalStateException("PLUGIN_CATALOG_SEED_FAILED: bundle has no plugins");
        }
        UUID systemTenant = UUID.fromString(systemTenantId);
        for (OnpremBundleRegistry.BundlePlugin plugin : bundle.plugins()) {
            QuarkusTransaction.requiringNew().run(() -> seed(plugin, systemTenant));
        }
        seeded = true;
        LOG.infof("PLUGIN_CATALOG_SEED_OK bundle=%s plugins=%d core=%s",
                bundle.bundleVersion(), bundle.plugins().size(), coreVersion);
    }

    private void seed(OnpremBundleRegistry.BundlePlugin plugin, UUID systemTenant) {
        JsonNode manifest = plugin.manifest();
        String key = plugin.key();
        String version = plugin.version().isBlank()
                ? manifest.path("version").asText("") : plugin.version();
        if (version.isBlank()) {
            throw new IllegalStateException("PLUGIN_CATALOG_SEED_FAILED: missing version for " + key);
        }
        String compatibility = manifest.path("core_version_compatibility").asText("");
        if (!compatibility.isBlank() && !PluginSemver.satisfies(coreVersion, compatibility)) {
            throw new IllegalStateException("PLUGIN_CORE_VERSION_INCOMPATIBLE: " + key + " " + version
                    + " requires " + compatibility + " (core " + coreVersion + ")");
        }
        boolean defaultInstall = plugin.bundleEntry().path("default").asBoolean(false);
        boolean locked = plugin.bundleEntry().path("locked").asBoolean(false);

        PluginCatalog catalog = catalogRepository.findByPluginKey(key);
        if (catalog == null) {
            catalog = new PluginCatalog();
            catalog.pluginKey = key;
            catalog.nameKey = i18nKey(key, "NAME");
            catalog.descriptionKey = i18nKey(key, "DESCRIPTION");
            catalog.visibility = PluginVisibility.PLATFORM;
            catalog.catalogStatus = PluginCatalogStatus.ACTIVE;
            catalog.entitlementPlans = objectMapper.createObjectNode();
            catalog.createdAt = Instant.now();
            catalog.updatedAt = catalog.createdAt;
            catalog.defaultInstall = defaultInstall;
            catalog.locked = locked;
            catalogRepository.persist(catalog);
        } else if (catalog.catalogStatus != PluginCatalogStatus.BLOCKED) {
            catalog.nameKey = i18nKey(key, "NAME");
            catalog.descriptionKey = i18nKey(key, "DESCRIPTION");
            catalog.visibility = PluginVisibility.PLATFORM;
            catalog.defaultInstall = defaultInstall;
            catalog.locked = locked;
            catalog.updatedAt = Instant.now();
        }
        if (catalog.id == null) {
            catalogRepository.flush();
        }
        var distribution = objectMapper.createObjectNode();
        distribution.put("type", PluginDistributionType.IN_PROCESS.name());
        distribution.put("artifact_ref", "");
        distribution.put("image_ref", "");
        PluginVersion existing = versionRepository.findByCatalogAndVersion(catalog.id, version)
                .orElse(null);
        if (existing != null) {
            // BUG-321 follow-up: the bundle is the source of truth on-prem.
            // Flyway seeds can carry stale manifest checksums for a version that
            // the bundle rebuilt (document-template 1.0.0 was the observed
            // case); refreshing here keeps the migration executor and the files
            // in the image consistent without a new Flyway release per plugin.
            applyManifest(existing, manifest, compatibility, distribution);
            existing.publishedAt = existing.publishedAt != null ? existing.publishedAt : Instant.now();
            return;
        }
        PluginVersion row = new PluginVersion();
        row.catalogId = catalog.id;
        row.version = version;
        applyManifest(row, manifest, compatibility, distribution);
        row.createdAt = Instant.now();
        row.publishedAt = row.createdAt;
        row.publishReason = "onprem-bundle";
        versionRepository.persist(row);
    }

    private void applyManifest(PluginVersion row, JsonNode manifest, String compatibility,
                               JsonNode distribution) {
        row.releaseStatus = PluginReleaseStatus.PUBLISHED;
        row.coreCompatibility = compatibility.isBlank() ? ">=1.0.0 <2.0.0" : compatibility;
        row.dependencies = json(manifest, "dependencies");
        row.platforms = json(manifest, "platforms");
        row.permissions = json(manifest, "permissions");
        row.entities = json(manifest, "entities");
        row.uiManifest = json(manifest, "ui_manifest");
        row.manifest = manifest;
        row.distribution = distribution;
        row.migrationPolicy = enumValue(PluginMigrationPolicy.class,
                manifest.path("migration_policy").asText(""), PluginMigrationPolicy.COMPATIBLE);
        row.rollbackStrategy = enumValue(PluginRollbackStrategy.class,
                manifest.path("rollback_strategy").asText(""), PluginRollbackStrategy.SNAPSHOT_RESTORE);
        row.templateVersion = manifest.path("template_version").asText(null);
    }

    private JsonNode json(JsonNode manifest, String field) {
        JsonNode node = manifest.path(field);
        if (node == null || node.isMissingNode() || node.isNull()) {
            return field.equals("entities") || field.equals("permissions")
                    ? objectMapper.createArrayNode() : objectMapper.createObjectNode();
        }
        return node;
    }

    private String i18nKey(String pluginKey, String suffix) {
        return "PLUGIN_" + pluginKey.toUpperCase(Locale.ROOT).replace('-', '_') + "_" + suffix;
    }

    private static <E extends Enum<E>> E enumValue(Class<E> type, String value, E fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
