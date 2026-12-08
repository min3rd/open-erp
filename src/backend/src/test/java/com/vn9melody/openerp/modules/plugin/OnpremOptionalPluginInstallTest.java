package com.vn9melody.openerp.modules.plugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.enums.TenantPluginStatus;
import com.vn9melody.openerp.core.security.TenantGucTransaction;
import com.vn9melody.openerp.modules.plugin.dto.PluginResponses;
import com.vn9melody.openerp.modules.plugin.service.PluginEntitlementService;
import com.vn9melody.openerp.modules.plugin.service.PluginLifecycleService;
import com.vn9melody.openerp.modules.plugin.service.PluginProvisioningService;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sprint 20 / BUG-321 regression on real PostgreSQL + Redis.
 *
 * <p>Ad-hoc installs from the tenant API run inside the request transaction,
 * where {@code TenantGucFilter} has already executed {@code SET LOCAL ROLE
 * openerp_app}. Before the fix the migration executor reused that enlisted
 * connection and every optional plugin (attendance, document-template,
 * in-app-notification, office-webapp) failed with "permission denied for
 * schema tenant_<id8>_<plugin>". The executor now opens its own owner
 * connection, so all four install and create tables.</p>
 */
@QuarkusTest
public class OnpremOptionalPluginInstallTest {

    private static final List<String> OPTIONAL_PLUGINS = List.of(
            "attendance", "document-template", "in-app-notification", "office-webapp");
    private static final List<String> LOCKED_DEFAULT_PLUGINS = List.of(
            "catalog", "org-structure", "employee", "form", "workflow");
    private static final Map<String, String> PLUGIN_MODULES = new LinkedHashMap<>();

    static {
        PLUGIN_MODULES.put("catalog", "catalog");
        PLUGIN_MODULES.put("org-structure", "organization");
        PLUGIN_MODULES.put("employee", "employee");
        PLUGIN_MODULES.put("form", "form");
        PLUGIN_MODULES.put("workflow", "workflow");
        PLUGIN_MODULES.put("attendance", "attendance");
        PLUGIN_MODULES.put("document-template", "document-template");
        PLUGIN_MODULES.put("in-app-notification", "in-app-notification");
        PLUGIN_MODULES.put("office-webapp", "office-webapp");
    }

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    PluginEntitlementService entitlementService;

    @Inject
    PluginLifecycleService lifecycleService;

    @Inject
    PluginProvisioningService provisioningService;

    @Inject
    TenantGucTransaction tenantGucTransaction;

    private UUID tenantId;
    private String suffix;
    private final List<String> insertedCatalogs = new ArrayList<>();
    private final List<String[]> insertedVersions = new ArrayList<>();
    private final List<String[]> updatedVersions = new ArrayList<>();

    /**
     * The executor reads `<migrations-dir>/<pluginKey>`; the repository uses
     * the module name (`organization` vs `org-structure`). Build the same
     * layout the on-prem image ships so the regression exercises real SQL.
     */
    @BeforeAll
    static void prepareMigrations() throws IOException {
        Path pluginsRoot = Files.isDirectory(Path.of("plugins", "catalog", "migrations"))
                ? Path.of("plugins") : Path.of("..", "..", "plugins");
        Path targetRoot = Path.of("target", "test-migrations");
        for (Map.Entry<String, String> entry : PLUGIN_MODULES.entrySet()) {
            Path source = pluginsRoot.resolve(entry.getValue()).resolve("migrations");
            Path target = targetRoot.resolve(entry.getKey());
            Files.createDirectories(target);
            try (var stream = Files.list(source)) {
                for (Path file : stream.toList()) {
                    Files.copy(file, target.resolve(file.getFileName()),
                            StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    @BeforeEach
    void setUp() {
        suffix = Long.toHexString(System.nanoTime()).substring(0, 8);
        tenantId = UUID.randomUUID();
        QuarkusTransaction.requiringNew().run(() -> {
            entityManager.createNativeQuery("""
                    INSERT INTO tenants (id, slug, name, type, status, created_at, updated_at)
                    VALUES (?1, ?2, ?3, 'BUSINESS', 'ACTIVE', now(), now())
                    """)
                .setParameter(1, tenantId)
                .setParameter(2, "d3-" + suffix)
                .setParameter(3, "D3 plugin regression " + suffix)
                .executeUpdate();
            for (String pluginKey : PLUGIN_MODULES.keySet()) {
                seedCatalogIfMissing(pluginKey);
            }
            for (String pluginKey : OPTIONAL_PLUGINS) {
                assertTrue(entitlementService.grantIfExists(tenantId, pluginKey),
                        "catalog entry must exist for " + pluginKey);
            }
        });
        // Same order as the real first-run onboarding: the tenant/entitlements
        // are committed and only then do the five locked defaults install. This
        // also keeps the provisioning installs outside the test transaction.
        provisioningService.provisionDefaults(tenantId);
        for (String pluginKey : LOCKED_DEFAULT_PLUGINS) {
            String state = (String) QuarkusTransaction.requiringNew().call(() ->
                    entityManager.createNativeQuery(
                            "SELECT COALESCE(string_agg(status || ':' || COALESCE(last_error_code, ''), ','), 'MISSING')"
                                + " FROM tenant_plugins WHERE tenant_id = ?1 AND plugin_key = ?2")
                        .setParameter(1, tenantId)
                        .setParameter(2, pluginKey)
                        .getSingleResult());
            assertEquals("ACTIVE:", state, "locked default " + pluginKey + " must be ACTIVE");
        }
    }

    @AfterEach
    void tearDown() {
        QuarkusTransaction.requiringNew().run(() -> {
            for (String pluginKey : OPTIONAL_PLUGINS) {
                entityManager.createNativeQuery("DROP SCHEMA IF EXISTS " + schemaFor(pluginKey) + " CASCADE")
                    .executeUpdate();
            }
            for (String pluginKey : LOCKED_DEFAULT_PLUGINS) {
                entityManager.createNativeQuery("DROP SCHEMA IF EXISTS " + schemaFor(pluginKey) + " CASCADE")
                    .executeUpdate();
            }
            entityManager.createNativeQuery("DELETE FROM plugin_operation_logs WHERE tenant_id = ?1")
                .setParameter(1, tenantId).executeUpdate();
            entityManager.createNativeQuery("DELETE FROM tenant_plugins WHERE tenant_id = ?1")
                .setParameter(1, tenantId).executeUpdate();
            for (String[] pair : insertedVersions) {
                entityManager.createNativeQuery("""
                        DELETE FROM plugin_versions
                        WHERE version = ?2
                          AND catalog_id IN (SELECT id FROM plugin_catalog WHERE plugin_key = ?1)
                        """)
                    .setParameter(1, pair[0])
                    .setParameter(2, pair[1])
                    .executeUpdate();
            }
            for (String[] row : updatedVersions) {
                entityManager.createNativeQuery("""
                        UPDATE plugin_versions SET manifest = CAST(?3 AS jsonb),
                            distribution = CAST(?4 AS jsonb), release_status = ?5
                        WHERE version = ?2
                          AND catalog_id IN (SELECT id FROM plugin_catalog WHERE plugin_key = ?1)
                        """)
                    .setParameter(1, row[0])
                    .setParameter(2, row[1])
                    .setParameter(3, row[2])
                    .setParameter(4, row[3])
                    .setParameter(5, row[4])
                    .executeUpdate();
            }
            for (String pluginKey : insertedCatalogs) {
                entityManager.createNativeQuery("""
                        DELETE FROM plugin_versions
                        WHERE catalog_id IN (SELECT id FROM plugin_catalog WHERE plugin_key = ?1)
                        """).setParameter(1, pluginKey).executeUpdate();
                entityManager.createNativeQuery("DELETE FROM plugin_catalog WHERE plugin_key = ?1")
                    .setParameter(1, pluginKey).executeUpdate();
            }
            entityManager.createNativeQuery("DELETE FROM tenants WHERE id = ?1")
                .setParameter(1, tenantId).executeUpdate();
        });
    }

    @Test
    @DisplayName("install all four optional bundled plugins as the tenant runtime role")
    void installsAllOptionalPluginsUnderTenantRuntimeRole() throws Exception {
        for (String pluginKey : OPTIONAL_PLUGINS) {
            PluginResponses.OperationStatus result = tenantGucTransaction.execute(tenantId,
                    () -> lifecycleService.install(tenantId, pluginKey, null, null));
            assertEquals(TenantPluginStatus.ACTIVE.name(), result.status,
                    "plugin " + pluginKey + " must become ACTIVE: " + result.steps);
            assertEquals(pluginKey, result.pluginKey);

            String schema = schemaFor(pluginKey);
            Number tables = (Number) QuarkusTransaction.requiringNew().call(() ->
                    entityManager.createNativeQuery(
                            "SELECT count(*) FROM information_schema.tables WHERE table_schema = ?1")
                        .setParameter(1, schema)
                        .getSingleResult());
            assertTrue(tables.longValue() > 0, "schema " + schema + " must contain tables");
        }

        Number active = (Number) QuarkusTransaction.requiringNew().call(() ->
                entityManager.createNativeQuery(
                        "SELECT count(*) FROM tenant_plugins WHERE tenant_id = ?1 AND status = 'ACTIVE'")
                    .setParameter(1, tenantId)
                    .getSingleResult());
        assertEquals(LOCKED_DEFAULT_PLUGINS.size() + OPTIONAL_PLUGINS.size(), active.intValue());
    }

    /**
     * `in-app-notification` and `office-webapp` are seeded from the on-prem
     * bundle at startup, not by a Flyway migration. The default test profile
     * runs the container runtime, so insert their catalog rows from the real
     * plugin.json manifests to exercise the same install path.
     */
    /**
     * Ensures the local plugin.json manifest (the same one the on-prem bundle
     * ships) is the installable version. The shared test database is reused
     * across many suites, so older seeded manifests can drift from the files on
     * disk; this aligns them for the duration of the test and restores them
     * afterwards.
     */
    private void seedCatalogIfMissing(String pluginKey) {
        Number catalogCount = (Number) entityManager.createNativeQuery(
                "SELECT count(*) FROM plugin_catalog WHERE plugin_key = ?1")
            .setParameter(1, pluginKey)
            .getSingleResult();
        try {
            // Surefire runs with the backend module as working directory; Maven
            // from the repository root has plugins/ directly below. The module
            // directory may differ from the plugin key (org-structure ->
            // organization).
            String module = PLUGIN_MODULES.getOrDefault(pluginKey, pluginKey);
            Path manifestPath = Path.of("plugins", module, "plugin.json");
            if (!Files.isRegularFile(manifestPath)) {
                manifestPath = Path.of("..", "..", "plugins", module, "plugin.json");
            }
            JsonNode manifest = objectMapper.readTree(
                Files.readString(manifestPath, StandardCharsets.UTF_8));
            if (catalogCount.longValue() == 0) {
                String nameKey = "PLUGIN_" + pluginKey.toUpperCase(java.util.Locale.ROOT)
                    .replace('-', '_') + "_NAME";
                String descriptionKey = nameKey.replace("_NAME", "_DESCRIPTION");
                boolean locked = LOCKED_DEFAULT_PLUGINS.contains(pluginKey);
                entityManager.createNativeQuery("""
                        INSERT INTO plugin_catalog (plugin_key, name_key, description_key, visibility,
                            default_install, locked, is_core, catalog_status, entitlement_plans,
                            created_at, updated_at)
                        VALUES (?1, ?2, ?3, 'PLATFORM', ?4, ?4, FALSE, 'ACTIVE', '{}'::jsonb,
                            now(), now())
                        """)
                    .setParameter(1, pluginKey)
                    .setParameter(2, nameKey)
                    .setParameter(3, descriptionKey)
                    .setParameter(4, locked)
                    .executeUpdate();
                insertedCatalogs.add(pluginKey);
            }
            String version = manifest.path("version").asText();
            String distribution = "{\"type\":\"IMAGE_REGISTRY\",\"registry_url\":\"\","
                + "\"repository\":\"open-erp/" + pluginKey + "\",\"tag\":\"" + version + "\"}";
            @SuppressWarnings("unchecked")
            List<Object[]> existing = entityManager.createNativeQuery("""
                    SELECT v.manifest::text, v.distribution::text, v.release_status
                    FROM plugin_versions v
                    JOIN plugin_catalog c ON c.id = v.catalog_id
                    WHERE c.plugin_key = ?1 AND v.version = ?2
                    """)
                .setParameter(1, pluginKey)
                .setParameter(2, version)
                .getResultList();
            if (!existing.isEmpty()) {
                Object[] row = existing.get(0);
                updatedVersions.add(new String[] {pluginKey, version,
                    String.valueOf(row[0]), String.valueOf(row[1]), String.valueOf(row[2])});
                entityManager.createNativeQuery("""
                        UPDATE plugin_versions SET manifest = CAST(?3 AS jsonb),
                            distribution = CAST(?4 AS jsonb), release_status = 'PUBLISHED'
                        WHERE version = ?2
                          AND catalog_id IN (SELECT id FROM plugin_catalog WHERE plugin_key = ?1)
                        """)
                    .setParameter(1, pluginKey)
                    .setParameter(2, version)
                    .setParameter(3, manifest.toString())
                    .setParameter(4, distribution)
                    .executeUpdate();
                return;
            }
            int inserted = entityManager.createNativeQuery("""
                    INSERT INTO plugin_versions (catalog_id, version, release_status,
                        core_compatibility, dependencies, platforms, permissions, entities,
                        ui_manifest, distribution, manifest, migration_policy, rollback_strategy,
                        template_version, created_at, published_at, publish_reason)
                    SELECT c.id, ?2, 'PUBLISHED', ?3,
                        CAST(?4 AS jsonb), CAST(?5 AS jsonb), CAST(?6 AS jsonb),
                        CAST(?7 AS jsonb), CAST(?8 AS jsonb), CAST(?9 AS jsonb),
                        CAST(?10 AS jsonb), ?11, ?12, ?13, now(), now(), 'onprem-test'
                    FROM plugin_catalog c WHERE c.plugin_key = ?1
                    """)
                .setParameter(1, pluginKey)
                .setParameter(2, version)
                .setParameter(3, manifest.path("core_version_compatibility")
                    .asText(">=1.0.0 <2.0.0"))
                .setParameter(4, jsonField(manifest, "dependencies", true))
                .setParameter(5, jsonField(manifest, "platforms", false))
                .setParameter(6, jsonField(manifest, "permissions", true))
                .setParameter(7, jsonField(manifest, "entities", true))
                .setParameter(8, jsonField(manifest, "ui_manifest", false))
                .setParameter(9, distribution)
                .setParameter(10, manifest.toString())
                .setParameter(11, manifest.path("migration_policy").asText("COMPATIBLE"))
                .setParameter(12, manifest.path("rollback_strategy").asText("SNAPSHOT_RESTORE"))
                .setParameter(13, manifest.path("template_version").asText(null))
                .executeUpdate();
            if (inserted > 0) {
                insertedVersions.add(new String[] {pluginKey, version});
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot read plugin manifest for " + pluginKey, e);
        }
    }

    private String jsonField(JsonNode manifest, String field, boolean array) {
        JsonNode node = manifest.path(field);
        if (node.isMissingNode() || node.isNull()) {
            return array ? "[]" : "{}";
        }
        return node.toString();
    }

    /** Mirrors TenantDatasourceService schema naming. */
    private String schemaFor(String pluginKey) {
        String sanitized = pluginKey.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]", "_");
        if (sanitized.length() > 40) {
            sanitized = sanitized.substring(0, 40);
        }
        String tenantSuffix = tenantId.toString().replace("-", "").substring(0, 8);
        return "tenant_" + tenantSuffix + "_" + sanitized;
    }
}
