package com.vn9melody.openerp.modules.plugin.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.modules.plugin.db.view.PluginDbContractCatalog;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/** Sprint 21 / REFACTOR-8: manifest 2.1 database + cross_plugin_reads contract. */
public class PluginManifestSchema21Test {

    private static final List<String> PLUGINS = List.of(
            "catalog", "organization", "in-app-notification", "employee", "workflow",
            "form", "attendance", "document-template", "office-webapp");

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    public void parsesDatabaseAndCrossPluginContract() throws Exception {
        PluginManifest manifest = parse("""
                {
                  "schema_version": "2.1",
                  "database": {
                    "access": "DIRECT",
                    "schema": "TENANT_PLUGIN",
                    "runtime_role": "TENANT_PLUGIN",
                    "contract_version": "1.0",
                    "max_pool_size": 4,
                    "statement_timeout_ms": 2500,
                    "max_rows": 500,
                    "read_replica": "CONTROLLED"
                  },
                  "cross_plugin_reads": [
                    {
                      "producer": "employee",
                      "contract": "employee_identity",
                      "view": "api_employee_identity_v",
                      "columns": ["employee_id", "employee_code", "full_name"],
                      "version": "1.0",
                      "purpose": "attendance_identity",
                      "data_classification": "INTERNAL"
                    }
                  ],
                  "entities": [],
                  "queries": []
                }
                """);

        assertEquals(PluginManifest.SCHEMA_VERSION_CURRENT, manifest.schemaVersion());
        assertTrue(manifest.database().direct());
        assertEquals(4, manifest.database().maxPoolSize());
        assertEquals(2500, manifest.database().statementTimeoutMs());
        assertEquals(500, manifest.database().maxRows());
        assertEquals(1, manifest.crossPluginReads().size());
        PluginManifest.CrossPluginRead contract = manifest.requireCrossPluginRead(
                "employee", "employee_identity", "1.0");
        assertEquals("api_employee_identity_v", contract.view());
        assertEquals(List.of("employee_id", "employee_code", "full_name"), contract.columns());
        assertFalse(contract.export("attendance"));
    }

    @Test
    public void legacyManifest2_0DefaultsToGatewayAndNoContracts() throws Exception {
        PluginManifest manifest = parse("""
                {
                  "schema_version": "2.0",
                  "entities": [],
                  "queries": []
                }
                """);

        assertEquals(PluginManifest.SCHEMA_VERSION_LEGACY, manifest.schemaVersion());
        assertEquals("GATEWAY", manifest.database().access());
        assertTrue(manifest.crossPluginReads().isEmpty());
    }

    @Test
    public void missingContractVersionFailsClosed() throws Exception {
        JsonNode node = mapper.readTree("""
                {
                  "schema_version": "2.1",
                  "cross_plugin_reads": [
                    {
                      "producer": "employee",
                      "contract": "employee_identity",
                      "view": "api_employee_identity_v",
                      "columns": ["employee_id"]
                    }
                  ],
                  "entities": [],
                  "queries": []
                }
                """);

        PluginDataException error = assertThrows(PluginDataException.class,
                () -> PluginManifest.parse("attendance", "1.0.0", node));
        assertTrue(error.getMessage().startsWith(
                PluginManifest.CROSS_PLUGIN_CONTRACT_MISSING));
    }

    @Test
    public void unsupportedContractVersionFailsClosed() throws Exception {
        JsonNode node = mapper.readTree("""
                {
                  "schema_version": "2.1",
                  "cross_plugin_reads": [
                    {
                      "producer": "employee",
                      "contract": "employee_identity",
                      "view": "api_employee_identity_v",
                      "columns": ["employee_id"],
                      "version": "2.0"
                    }
                  ],
                  "entities": [],
                  "queries": []
                }
                """);

        PluginDataException error = assertThrows(PluginDataException.class,
                () -> PluginManifest.parse("attendance", "1.0.0", node));
        assertTrue(error.getMessage().startsWith(
                PluginManifest.CROSS_PLUGIN_CONTRACT_MISSING));
    }

    @Test
    public void rawTableWildcardIsRejected() throws Exception {
        JsonNode node = mapper.readTree("""
                {
                  "schema_version": "2.1",
                  "cross_plugin_reads": [
                    {
                      "producer": "employee",
                      "contract": "employee_identity",
                      "view": "api_employee_identity_v",
                      "columns": ["*"],
                      "version": "1.0"
                    }
                  ],
                  "entities": [],
                  "queries": []
                }
                """);

        PluginDataException error = assertThrows(PluginDataException.class,
                () -> PluginManifest.parse("attendance", "1.0.0", node));
        assertTrue(error.getMessage().startsWith(
                PluginManifest.CROSS_PLUGIN_CONTRACT_MISSING));
    }

    @Test
    public void invalidDatabaseAccessFailsClosed() throws Exception {
        JsonNode node = mapper.readTree("""
                {
                  "schema_version": "2.1",
                  "database": { "access": "SUPERUSER" },
                  "entities": [],
                  "queries": []
                }
                """);

        PluginDataException error = assertThrows(PluginDataException.class,
                () -> PluginManifest.parse("catalog", "1.0.0", node));
        assertTrue(error.getMessage().startsWith("PLUGIN_DATA_MANIFEST_INVALID"));
    }

    @Test
    public void crossPluginRelationRequiresContractAllowlist() throws Exception {
        PluginManifest manifest = parse("""
                {
                  "schema_version": "2.1",
                  "database": { "access": "DIRECT" },
                  "cross_plugin_reads": [],
                  "entities": [
                    {
                      "name": "AttendanceRecord",
                      "table": "plg_attendance_records",
                      "fields": [{ "name": "employee_id", "type": "uuid" }],
                      "relations": [
                        {
                          "name": "employee",
                          "target": "plugin:employee.Employee",
                          "type": "MANY_TO_ONE",
                          "storage": "SOFT_REF"
                        }
                      ]
                    }
                  ],
                  "queries": []
                }
                """);

        PluginDataException error = assertThrows(PluginDataException.class,
                () -> PluginDescriptorRegistry.validateCrossPluginAllowlist(manifest));
        assertTrue(error.getMessage().startsWith(
                PluginManifest.CROSS_PLUGIN_CONTRACT_MISSING));
    }

    @Test
    public void crossPluginRelationPassesWithDeclaredContract() throws Exception {
        PluginManifest manifest = parse("""
                {
                  "schema_version": "2.1",
                  "database": { "access": "DIRECT" },
                  "cross_plugin_reads": [
                    {
                      "producer": "employee",
                      "contract": "employee_identity",
                      "view": "api_employee_identity_v",
                      "columns": ["employee_id", "full_name"],
                      "version": "1.0"
                    }
                  ],
                  "entities": [
                    {
                      "name": "AttendanceRecord",
                      "table": "plg_attendance_records",
                      "fields": [{ "name": "employee_id", "type": "uuid" }],
                      "relations": [
                        {
                          "name": "employee",
                          "target": "plugin:employee.Employee",
                          "type": "MANY_TO_ONE",
                          "storage": "SOFT_REF"
                        }
                      ]
                    }
                  ],
                  "queries": []
                }
                """);

        PluginDescriptorRegistry.validateCrossPluginAllowlist(manifest);
    }

    @Test
    public void allNinePluginManifestsParseAsSchema21() throws Exception {
        Path located = locatePluginsDirectory();
        Assumptions.assumeTrue(located != null,
                "plugins directory not available from test working dir");
        Path plugins = located;
        for (String plugin : PLUGINS) {
            Path file = plugins.resolve(plugin).resolve("plugin.json");
            assertTrue(Files.isRegularFile(file), "missing " + file);
            PluginManifest manifest = PluginManifest.parse(plugin, "test",
                    mapper.readTree(Files.readString(file)));
            assertEquals(PluginManifest.SCHEMA_VERSION_CURRENT, manifest.schemaVersion(),
                    plugin + " must use schema 2.1");
            assertEquals("DIRECT", manifest.database().access(),
                    plugin + " declares direct capability");
            assertTrue(manifest.database().maxPoolSize() > 0, plugin + " pool demand");
            assertTrue(manifest.database().maxRows() > 0, plugin + " row quota demand");
        }
    }

    @Test
    public void crossPluginReadsMatchTenContractViewsAndS38UnderscorePattern() throws Exception {
        Path located = locatePluginsDirectory();
        Assumptions.assumeTrue(located != null,
                "plugins directory not available from test working dir");
        Set<String> seenViews = new HashSet<>();
        for (String plugin : PLUGINS) {
            Path file = located.resolve(plugin).resolve("plugin.json");
            JsonNode raw = mapper.readTree(Files.readString(file));
            String pluginId = raw.path("id").asText(plugin);
            PluginManifest manifest = PluginManifest.parse(pluginId, "test", raw);
            for (PluginManifest.CrossPluginRead read : manifest.crossPluginReads()) {
                assertFalse("api_employee_document_v".equals(read.view()),
                        plugin + " must not reference retired draft api_employee_document_v");
                assertFalse(read.contract().contains("."),
                        plugin + " contract must use underscores (S-38): " + read.contract());
                PluginDbContractCatalog.ContractSpec spec = PluginDbContractCatalog
                        .findByViewName(read.view())
                        .orElseThrow(() -> new AssertionError(
                                plugin + " references unallowlisted view " + read.view()));
                assertEquals(spec.producerPlugin(), read.producer(),
                        plugin + " producer mismatch for " + read.view());
                assertEquals(spec.viewColumns(), read.columns(),
                        plugin + " column allowlist mismatch for " + read.view());
                assertEquals(spec.contractVersion(), read.version(),
                        plugin + " version mismatch for " + read.view());
                if (!read.export(pluginId)) {
                    assertTrue(spec.allowsConsumer(pluginId),
                            pluginId + " is not an allowlisted consumer of " + read.view());
                }
                seenViews.add(read.view());
            }
        }
        assertEquals(10, seenViews.size(),
                "All 10 contract views from PluginDbContractCatalog must be declared in plugin manifests");
    }

    private PluginManifest parse(String json) throws Exception {
        return PluginManifest.parse("attendance", "1.0.0", mapper.readTree(json));
    }

    private Path locatePluginsDirectory() {
        Path moduleRelative = Path.of("..", "..", "plugins");
        if (Files.isDirectory(moduleRelative)) {
            return moduleRelative;
        }
        Path repoRelative = Path.of("plugins");
        return Files.isDirectory(repoRelative) ? repoRelative : null;
    }
}
