package com.vn9melody.openerp.modules.plugin.data;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.artifact.ArtifactStorage;
import com.vn9melody.openerp.modules.plugin.datasource.TenantDatasourceService;
import com.vn9melody.openerp.modules.plugin.service.PluginEntityRegistrar;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Sprint 21 / TASK-607: Entity Registry schema verification is fail-closed on
 * missing tables/columns, missing history and non-APPLIED/checksum-drifted
 * migrations. Runs against the real PostgreSQL test database.
 */
@QuarkusTest
public class PluginEntityRegistrarVerifyTest {

    @Inject
    PluginEntityRegistrar registrar;

    @Inject
    PluginMigrationExecutor executor;

    @Inject
    TenantDatasourceService datasourceService;

    @Inject
    EntityManager em;

    @Inject
    ObjectMapper objectMapper;

    @InjectMock
    ArtifactStorage artifactStorage;

    private String schema;
    private String pluginKey;
    private UUID tenantId;
    private byte[] migrationSql;
    private JsonNode manifest;
    private JsonNode entities;

    @BeforeEach
    @Transactional
    void setUp() throws Exception {
        String suffix = Long.toHexString(System.nanoTime());
        tenantId = UUID.randomUUID();
        pluginKey = "mig-verify-" + suffix;
        schema = datasourceService.ensureDatasource(tenantId, pluginKey).schema();
        migrationSql = "CREATE TABLE verify_item (id uuid PRIMARY KEY, name text NOT NULL);"
                .getBytes(StandardCharsets.UTF_8);
        manifest = objectMapper.readTree(objectMapper.writeValueAsString(Map.of(
                "migrations", List.of(migration("1.0.0", "db/V1.0.0__verify.sql", migrationSql)))));
        entities = objectMapper.readTree(objectMapper.writeValueAsString(List.of(Map.of(
                "name", "VerifyItem",
                "table", "verify_item",
                "fields", List.of(Map.of("name", "id"), Map.of("name", "name"))))));
        byte[] bundle = zip(Map.of("db/V1.0.0__verify.sql", migrationSql));
        when(artifactStorage.open("bundle/verify.zip"))
                .thenAnswer(invocation -> new ByteArrayInputStream(bundle));
    }

    @AfterEach
    @Transactional
    void tearDown() {
        em.createNativeQuery("DROP SCHEMA IF EXISTS " + schema + " CASCADE").executeUpdate();
        Number ownerExists = (Number) em.createNativeQuery(
                        "SELECT count(*) FROM pg_roles WHERE rolname = ?1")
                .setParameter(1, schema + "_owner").getSingleResult();
        if (ownerExists.intValue() > 0) {
            em.createNativeQuery("REVOKE " + schema + "_owner FROM openerp_migrator").executeUpdate();
            em.createNativeQuery("DROP OWNED BY " + schema + "_owner CASCADE").executeUpdate();
            em.createNativeQuery("DROP ROLE " + schema + "_owner").executeUpdate();
        }
        dropRole(schema + "_backup");
        dropRole(schema + "_app");
        dropRole(readerRole());
    }

    @Test
    void verifiesManifestTablesColumnsAndVersions() {
        executor.migrate(tenantId, pluginKey, "1.0.0", manifest, distribution("bundle/verify.zip"),
                schema);
        assertDoesNotThrow(() -> registrar.verify(pluginKey, entities,
                manifest.path("migrations"), schema));
    }

    @Test
    void failsClosedWhenManifestColumnIsMissing() throws Exception {
        executor.migrate(tenantId, pluginKey, "1.0.0", manifest, distribution("bundle/verify.zip"),
                schema);
        JsonNode drifted = objectMapper.readTree(objectMapper.writeValueAsString(List.of(Map.of(
                "name", "VerifyItem",
                "table", "verify_item",
                "fields", List.of(Map.of("name", "id"), Map.of("name", "renamed_name"))))));
        ApiException error = assertThrows(ApiException.class,
                () -> registrar.verify(pluginKey, drifted, manifest.path("migrations"), schema));
        assertEquals(PluginEntityRegistrar.CODE_SCHEMA_VERIFY_FAILED, error.getCode());
    }

    @Test
    void failsClosedWhenTableIsMissing() throws Exception {
        executor.migrate(tenantId, pluginKey, "1.0.0", manifest, distribution("bundle/verify.zip"),
                schema);
        JsonNode drifted = objectMapper.readTree(objectMapper.writeValueAsString(List.of(Map.of(
                "name", "Ghost",
                "table", "ghost_table",
                "fields", List.of(Map.of("name", "id"))))));
        ApiException error = assertThrows(ApiException.class,
                () -> registrar.verify(pluginKey, drifted, manifest.path("migrations"), schema));
        assertEquals(PluginEntityRegistrar.CODE_SCHEMA_VERIFY_FAILED, error.getCode());
    }

    @Test
    void failsClosedWhenMigrationIsNotApplied() {
        ApiException error = assertThrows(ApiException.class,
                () -> registrar.verify(pluginKey, entities, manifest.path("migrations"), schema));
        assertEquals(PluginEntityRegistrar.CODE_SCHEMA_VERIFY_FAILED, error.getCode());
    }

    @Test
    @Transactional
    void failsClosedWhenMigrationWasRolledBack() {
        executor.migrate(tenantId, pluginKey, "1.0.0", manifest, distribution("bundle/verify.zip"),
                schema);
        em.createNativeQuery("UPDATE " + schema + ".plugin_schema_history"
                + " SET status = 'ROLLED_BACK' WHERE version = '1.0.0'").executeUpdate();
        em.flush();
        em.clear();
        ApiException error = assertThrows(ApiException.class,
                () -> registrar.verify(pluginKey, entities, manifest.path("migrations"), schema));
        assertEquals(PluginEntityRegistrar.CODE_SCHEMA_VERIFY_FAILED, error.getCode());
    }

    private JsonNode distribution(String ref) {
        try {
            return objectMapper.readTree("{\"artifact_ref\":\"" + ref + "\"}");
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private Map<String, String> migration(String version, String file, byte[] sql) {
        Map<String, String> entry = new LinkedHashMap<>();
        entry.put("version", version);
        entry.put("file", file);
        entry.put("checksum", PluginMigrationExecutor.checksum(sql));
        entry.put("description", "test " + version);
        return entry;
    }

    private String readerRole() {
        String rest = schema.substring("tenant_".length());
        int separator = rest.indexOf('_');
        return "tenant_" + (separator > 0 ? rest.substring(0, separator) : rest) + "_reader";
    }

    private void dropRole(String role) {
        Number exists = (Number) em.createNativeQuery(
                        "SELECT count(*) FROM pg_roles WHERE rolname = ?1")
                .setParameter(1, role).getSingleResult();
        if (exists.intValue() == 0) {
            return;
        }
        em.createNativeQuery("DROP OWNED BY " + role + " CASCADE").executeUpdate();
        em.createNativeQuery("DROP ROLE " + role).executeUpdate();
    }

    private static byte[] zip(Map<String, byte[]> entries) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(output)) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
        return output.toByteArray();
    }
}
