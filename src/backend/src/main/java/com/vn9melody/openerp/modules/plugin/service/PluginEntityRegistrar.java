package com.vn9melody.openerp.modules.plugin.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.datasource.TenantDatasourceService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Registers a packaged plugin's manifest entities in the shared Entity Registry
 * at install time (ADR-S05-001 A9). Container plugins cannot be scanned by the
 * core's Jandex index, so the manifest is the source of truth.
 *
 * <p>Sprint 21 / TASK-607: before a plugin becomes ACTIVE the same manifest is
 * verified against the real tenant schema. Missing tables/columns, missing
 * migration history rows, non-APPLIED versions or checksum drift fail closed
 * with {@code PLUGIN_SCHEMA_VERIFY_FAILED}; the lifecycle then compensates
 * instead of activating the plugin.</p>
 */
@ApplicationScoped
public class PluginEntityRegistrar {

    private static final Logger LOG = Logger.getLogger(PluginEntityRegistrar.class);

    public static final String CODE_SCHEMA_VERIFY_FAILED = "PLUGIN_SCHEMA_VERIFY_FAILED";

    @Inject
    EntityManager entityManager;

    @Inject
    TenantDatasourceService datasourceService;

    @ConfigProperty(name = "openerp.plugin.db.migrator.role", defaultValue = "openerp_migrator")
    String migratorRole = "openerp_migrator";

    @Transactional
    public int register(String pluginKey, JsonNode entities) {
        if (pluginKey == null || entities == null || !entities.isArray()) {
            return 0;
        }
        int registered = 0;
        for (JsonNode entity : entities) {
            String name = entity.path("name").asText(null);
            String table = entity.path("table").asText(null);
            if (name == null || name.isBlank() || table == null || table.isBlank()) {
                continue;
            }
            JsonNode publicFields = entity.path("public_fields");
            String fieldsJson = publicFields.isArray() ? publicFields.toString() : "[]";
            String storageScope = entity.path("storage_scope").asText("TENANT");
            JsonNode relationsNode = entity.path("relations");
            String relationsJson = relationsNode.isArray() ? relationsNode.toString() : "[]";
            String schemaJson = "{\"storage_scope\":\"" + storageScope + "\",\"fields\":" + fieldsJson + "}";
            entityManager.createNativeQuery("""
                    INSERT INTO sys_entity_registry
                        (id, plugin_id, entity_name, storage_type, table_or_collection,
                         schema_definition, exported_relations)
                    VALUES (gen_random_uuid(), ?1, ?2, 'postgres', ?3,
                            CAST(?4 AS jsonb), CAST(?5 AS jsonb))
                    ON CONFLICT (plugin_id, entity_name) DO UPDATE
                    SET storage_type = EXCLUDED.storage_type,
                        table_or_collection = EXCLUDED.table_or_collection,
                        schema_definition = EXCLUDED.schema_definition,
                        exported_relations = EXCLUDED.exported_relations
                    """)
                .setParameter(1, pluginKey)
                .setParameter(2, name)
                .setParameter(3, table)
                .setParameter(4, schemaJson)
                .setParameter(5, relationsJson)
                .executeUpdate();
            registered++;
        }
        LOG.infof("Entity Registry: registered %d entities for plugin %s", registered, pluginKey);
        return registered;
    }

    /**
     * Fail-closed schema verification. Compares the manifest entity tables and
     * fields with {@code information_schema} and the declared migrations with
     * {@code plugin_schema_history}. The method is read-only and idempotent.
     */
    @Transactional
    public void verify(String pluginKey, JsonNode entities, JsonNode migrations, String schema) {
        if (schema == null || schema.isBlank()) {
            return;
        }
        if (!schema.matches("[A-Za-z0-9_]+")) {
            throw verifyFailed("invalid schema name");
        }
        List<String> problems = new ArrayList<>();
        if (canInspectWithEntityManager(schema) || datasourceService == null) {
            verifyEntities(schema, entities, problems);
            verifyMigrations(schema, migrations, problems);
        } else {
            verifyViaProvisioner(schema, entities, migrations, problems);
        }
        if (!problems.isEmpty()) {
            String detail = String.join("; ", problems);
            LOG.errorf("Entity Registry: schema verification failed plugin=%s schema=%s: %s",
                    pluginKey, schema, detail);
            throw verifyFailed(detail);
        }
        LOG.debugf("Entity Registry: schema verified plugin=%s schema=%s", pluginKey, schema);
    }

    private void verifyEntities(String schema, JsonNode entities, List<String> problems) {
        if (entities == null || !entities.isArray()) {
            return;
        }
        Set<String> tables = new HashSet<>();
        Map<String, Set<String>> columns = new HashMap<>();
        List<?> rows = entityManager.createNativeQuery(
                        "SELECT table_name, column_name FROM information_schema.columns"
                                + " WHERE table_schema = ?1")
                .setParameter(1, schema)
                .getResultList();
        for (Object rowObject : rows) {
            Object[] row = (Object[]) rowObject;
            String table = String.valueOf(row[0]);
            tables.add(table);
            columns.computeIfAbsent(table, key -> new HashSet<>()).add(String.valueOf(row[1]));
        }
        checkEntityManifest(schema, entities, tables, columns, problems);
    }

    private void checkEntityManifest(String schema, JsonNode entities, Set<String> tables,
                                     Map<String, Set<String>> columns, List<String> problems) {
        for (JsonNode entity : entities) {
            String storageType = entity.path("storage_type").asText("postgres");
            if (!"postgres".equalsIgnoreCase(storageType)) {
                continue;
            }
            String table = entity.path("table").asText("");
            if (table.isBlank()) {
                problems.add("entity " + entity.path("name").asText("?") + " has no table");
                continue;
            }
            if (!tables.contains(table)) {
                problems.add("table missing: " + schema + "." + table);
                continue;
            }
            JsonNode fields = entity.path("fields");
            if (!fields.isArray()) {
                fields = entity.path("public_fields");
            }
            if (!fields.isArray()) {
                continue;
            }
            Set<String> actualColumns = columns.getOrDefault(table, Set.of());
            for (JsonNode field : fields) {
                String name = field.path("name").asText("");
                if (!name.isBlank() && !actualColumns.contains(name)) {
                    problems.add("column missing: " + schema + "." + table + "." + name);
                }
            }
        }
    }

    private void verifyMigrations(String schema, JsonNode migrations, List<String> problems) {
        if (migrations == null || !migrations.isArray() || migrations.isEmpty()) {
            return;
        }
        Object history = entityManager.createNativeQuery("SELECT to_regclass(?1)")
                .setParameter(1, schema + ".plugin_schema_history")
                .getSingleResult();
        if (history == null) {
            problems.add("migration history missing: " + schema + ".plugin_schema_history");
            return;
        }
        Map<String, String[]> applied = new HashMap<>();
        List<?> rows = entityManager.createNativeQuery(
                        "SELECT version, checksum, status FROM " + quote(schema)
                                + ".plugin_schema_history")
                .getResultList();
        for (Object rowObject : rows) {
            Object[] row = (Object[]) rowObject;
            applied.put(String.valueOf(row[0]),
                    new String[] {String.valueOf(row[1]), String.valueOf(row[2])});
        }
        checkMigrationManifest(migrations, applied, problems);
    }

    private void checkMigrationManifest(JsonNode migrations, Map<String, String[]> applied,
                                        List<String> problems) {
        for (JsonNode migration : migrations) {
            String version = migration.path("version").asText("");
            String checksum = migration.path("checksum").asText("");
            if (version.isBlank() || checksum.isBlank()) {
                continue;
            }
            String[] current = applied.get(version);
            if (current == null) {
                problems.add("migration not applied: " + version);
                continue;
            }
            if (!"APPLIED".equals(current[1])) {
                problems.add("migration not in APPLIED state: " + version + " (" + current[1] + ")");
            }
            if (!checksum.equals(current[0])) {
                problems.add("migration checksum mismatch: " + version);
            }
        }
    }

    private boolean canInspectWithEntityManager(String schema) {
        try {
            Boolean hasUsage = (Boolean) entityManager.createNativeQuery(
                            "SELECT has_schema_privilege(current_user, ?1, 'USAGE')")
                    .setParameter(1, schema)
                    .getSingleResult();
            return Boolean.TRUE.equals(hasUsage);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private void verifyViaProvisioner(String schema, JsonNode entities, JsonNode migrations,
                                      List<String> problems) {
        try (Connection connection = datasourceService.openProvisionerConnection()) {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                datasourceService.assertProvisionerReady(connection);
                try (Statement stmt = connection.createStatement()) {
                    stmt.execute("SET LOCAL ROLE " + quote(migratorRole));
                    stmt.execute("SET LOCAL ROLE " + quote(schema + "_owner"));
                }
                if (entities != null && entities.isArray()) {
                    Set<String> tables = new HashSet<>();
                    Map<String, Set<String>> columns = new HashMap<>();
                    try (PreparedStatement ps = connection.prepareStatement(
                            "SELECT table_name, column_name FROM information_schema.columns"
                                    + " WHERE table_schema = ?")) {
                        ps.setString(1, schema);
                        try (ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                String table = rs.getString(1);
                                tables.add(table);
                                columns.computeIfAbsent(table, k -> new HashSet<>()).add(rs.getString(2));
                            }
                        }
                    }
                    checkEntityManifest(schema, entities, tables, columns, problems);
                }
                if (migrations != null && migrations.isArray() && !migrations.isEmpty()) {
                    boolean historyExists = false;
                    try (PreparedStatement ps = connection.prepareStatement("SELECT to_regclass(?)")) {
                        ps.setString(1, schema + ".plugin_schema_history");
                        try (ResultSet rs = ps.executeQuery()) {
                            historyExists = rs.next() && rs.getObject(1) != null;
                        }
                    }
                    if (!historyExists) {
                        problems.add("migration history missing: " + schema + ".plugin_schema_history");
                    } else {
                        Map<String, String[]> applied = new HashMap<>();
                        try (PreparedStatement ps = connection.prepareStatement(
                                "SELECT version, checksum, status FROM " + quote(schema)
                                        + ".plugin_schema_history");
                             ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                applied.put(rs.getString(1),
                                        new String[] {rs.getString(2), rs.getString(3)});
                            }
                        }
                        checkMigrationManifest(migrations, applied, problems);
                    }
                }
                connection.rollback();
            } finally {
                try {
                    connection.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // closing connection
                }
            }
        } catch (SQLException e) {
            throw verifyFailed("cannot inspect schema via provisioner: " + e.getMessage());
        }
    }

    private ApiException verifyFailed(String detail) {
        return new ApiException(500, CODE_SCHEMA_VERIFY_FAILED,
                "Plugin schema verification failed: " + detail);
    }

    private String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
