package com.vn9melody.openerp.modules.plugin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.data.PluginManifest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/** HANDOFF-S21-014: install/upgrade validation for manifest 2.0 and 2.1. */
public class PluginAdminServiceManifestValidationTest {

    private static final List<String> PLUGINS = List.of(
            "catalog", "organization", "in-app-notification", "employee", "workflow",
            "form", "attendance", "document-template", "office-webapp");

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    public void manifest21WithContractPasses() throws Exception {
        PluginAdminService.validateManifest2("attendance", "1.0.0", mapper.readTree("""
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
                      "columns": ["employee_id", "full_name"],
                      "version": "1.0",
                      "purpose": "attendance_identity",
                      "data_classification": "INTERNAL"
                    }
                  ],
                  "entities": [
                    {
                      "name": "AttendanceRecord",
                      "table": "plg_attendance_records",
                      "fields": [
                        { "name": "employee_id", "type": "uuid" },
                        { "name": "minutes", "type": "integer" },
                        { "name": "start_time", "type": "time" },
                        { "name": "coefficient", "type": "number" }
                      ]
                    }
                  ],
                  "migrations": [],
                  "ui_manifest": { "slots": [] }
                }
                """));
    }

    @Test
    public void manifest21MissingContractVersionFailsClosed() throws Exception {
        ApiException error = assertThrows(ApiException.class, () ->
                PluginAdminService.validateManifest2("attendance", "1.0.0", mapper.readTree("""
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
                          "entities": []
                        }
                        """)));

        assertEquals(400, error.getStatusCode());
        assertEquals(PluginManifest.CROSS_PLUGIN_CONTRACT_MISSING, error.getCode());
        assertTrue(error.getMessage().startsWith(PluginManifest.CROSS_PLUGIN_CONTRACT_MISSING));
    }

    @Test
    public void manifest21InvalidViewFailsClosed() throws Exception {
        ApiException error = assertThrows(ApiException.class, () ->
                PluginAdminService.validateManifest2("attendance", "1.0.0", mapper.readTree("""
                        {
                          "schema_version": "2.1",
                          "cross_plugin_reads": [
                            {
                              "producer": "employee",
                              "contract": "employee_identity",
                              "view": "employee_identity",
                              "columns": ["employee_id"],
                              "version": "1.0"
                            }
                          ],
                          "entities": []
                        }
                        """)));

        assertEquals(PluginManifest.CROSS_PLUGIN_CONTRACT_MISSING, error.getCode());
    }

    @Test
    public void manifest21UnsupportedCrossPluginVersionFailsClosed() throws Exception {
        ApiException error = assertThrows(ApiException.class, () ->
                PluginAdminService.validateManifest2("attendance", "1.0.0", mapper.readTree("""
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
                          "entities": []
                        }
                        """)));

        assertEquals(PluginManifest.CROSS_PLUGIN_CONTRACT_MISSING, error.getCode());
    }

    @Test
    public void manifest21UnsupportedDatabaseContractVersionFailsClosed() throws Exception {
        ApiException error = assertThrows(ApiException.class, () ->
                PluginAdminService.validateManifest2("catalog", "1.0.0", mapper.readTree("""
                        {
                          "schema_version": "2.1",
                          "database": { "access": "DIRECT", "contract_version": "9.9" },
                          "entities": []
                        }
                        """)));

        assertEquals(400, error.getStatusCode());
        assertEquals(PluginErrorCode.PLUGIN_DB_CONTRACT_UNSUPPORTED, error.getCode());
    }

    @Test
    public void manifest21CrossPluginRelationWithoutContractFailsClosed() throws Exception {
        ApiException error = assertThrows(ApiException.class, () ->
                PluginAdminService.validateManifest2("attendance", "1.0.0", mapper.readTree("""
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
                          ]
                        }
                        """)));

        assertEquals(PluginManifest.CROSS_PLUGIN_CONTRACT_MISSING, error.getCode());
    }

    @Test
    public void manifest21CrossPluginRelationWithContractPasses() throws Exception {
        PluginAdminService.validateManifest2("attendance", "1.0.0", mapper.readTree("""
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
                  ]
                }
                """));
    }

    @Test
    public void legacyManifest20StillPasses() throws Exception {
        PluginAdminService.validateManifest2("in-app-notification", "1.0.0", mapper.readTree("""
                {
                  "schema_version": "2.0",
                  "entities": [
                    {
                      "name": "Notification",
                      "table": "plg_in_app_notification_notifications",
                      "fields": [
                        { "name": "title", "type": "string" },
                        { "name": "attempts", "type": "int" },
                        { "name": "created_count", "type": "long" },
                        { "name": "payload", "type": "json" }
                      ]
                    }
                  ],
                  "relations": [
                    {
                      "name": "recipient",
                      "target": "core.user",
                      "storage": "SOFT_REF"
                    }
                  ],
                  "migrations": [
                    {
                      "version": "1.0.0",
                      "checksum": "sha256:aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
                    }
                  ]
                }
                """));
    }

    @Test
    public void allNinePluginManifestsPassInstallValidation() throws Exception {
        Path located = locatePluginsDirectory();
        Assumptions.assumeTrue(located != null,
                "plugins directory not available from test working dir");
        for (String plugin : PLUGINS) {
            Path file = located.resolve(plugin).resolve("plugin.json");
            assertTrue(Files.isRegularFile(file), "missing " + file);
            JsonNode manifest = mapper.readTree(Files.readString(file));
            assertEquals(PluginManifest.SCHEMA_VERSION_CURRENT,
                    manifest.path("schema_version").asText(), plugin + " must use schema 2.1");
            PluginAdminService.validateManifest2(plugin, "test", manifest);
        }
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
