package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.modules.eventhub.outbox.EventOutbox;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/** Shared real-PostgreSQL fixtures for the cross-plugin write tests. */
final class CrossPluginWriteTestSupport {

    static final UUID TENANT_A = UUID.fromString("aaaaaaaa-1111-4111-8111-111111111111");
    static final UUID TENANT_B = UUID.fromString("bbbbbbbb-2222-4222-8222-222222222222");
    static final String TARGET_PLUGIN = "s21write";
    static final String TARGET_ENTITY = "S21WriteTarget";
    static final String TARGET_ENTITY_ALT = "S21WriteTargetAlt";
    static final String TARGET_TABLE = "s21_cross_plugin_write_target";
    static final String PRODUCER_PLUGIN = "form";
    static final String TARGET_VERSION = "1.0.0";

    private CrossPluginWriteTestSupport() {
    }

    static void seedRegistry(EntityManager entityManager, String entityName) {
        seedRegistry(entityManager, TARGET_PLUGIN, entityName);
    }

    /**
     * Seeds the target plugin ledger + published manifest so the M-11
     * producer/field authorization has a real allowlist to consult. Both target
     * entities accept {@code form} writing {@code code}/{@code name}; anything
     * else is denied by default.
     */
    static void seedTargetManifest(EntityManager entityManager, String pluginId, UUID catalogId) {
        entityManager.createNativeQuery("""
                        INSERT INTO tenants (id, slug, name, status)
                        VALUES (?1, ?2, ?3, 'ACTIVE'), (?4, ?5, ?6, 'ACTIVE')
                        ON CONFLICT (id) DO NOTHING
                        """)
                .setParameter(1, TENANT_A).setParameter(2, "s21-write-a")
                .setParameter(3, "S21 Write A")
                .setParameter(4, TENANT_B).setParameter(5, "s21-write-b")
                .setParameter(6, "S21 Write B")
                .executeUpdate();
        entityManager.createNativeQuery("""
                        INSERT INTO plugin_catalog
                            (id, plugin_key, name_key, description_key, visibility, catalog_status)
                        VALUES (?1, ?2, 'S21_WRITE_NAME', 'S21_WRITE_DESCRIPTION', 'PLATFORM', 'ACTIVE')
                        """)
                .setParameter(1, catalogId)
                .setParameter(2, pluginId)
                .executeUpdate();
        entityManager.createNativeQuery("""
                        INSERT INTO plugin_versions
                            (id, catalog_id, version, release_status, core_compatibility, manifest,
                             published_at)
                        VALUES (gen_random_uuid(), ?1, ?2, 'PUBLISHED', '>=1.0.0 <2.0.0',
                                CAST(?3 AS jsonb), now())
                        """)
                .setParameter(1, catalogId)
                .setParameter(2, TARGET_VERSION)
                .setParameter(3, """
                        {
                          "schema_version": "2.1",
                          "database": { "access": "DIRECT" },
                          "cross_plugin_writes": [
                            {"producer": "form", "entity": "S21WriteTarget",
                             "fields": ["code", "name", "note"], "version": "1.0", "purpose": "test"},
                            {"producer": "form", "entity": "S21WriteTargetAlt",
                             "fields": ["code", "name", "note"], "version": "1.0", "purpose": "test"}
                          ],
                          "entities": [
                            {"name": "S21WriteTarget", "table": "s21_cross_plugin_write_target",
                             "storage_scope": "TENANT",
                             "public_fields": ["id", "tenant_id", "code", "name", "note"]},
                            {"name": "S21WriteTargetAlt", "table": "s21_cross_plugin_write_target_alt",
                             "storage_scope": "TENANT",
                             "public_fields": ["id", "tenant_id", "code", "name", "note"]}
                          ],
                          "queries": []
                        }
                        """)
                .executeUpdate();
        for (UUID tenantId : List.of(TENANT_A, TENANT_B)) {
            entityManager.createNativeQuery("""
                            INSERT INTO tenant_plugins
                                (id, tenant_id, catalog_id, plugin_key, status, installed_version)
                            VALUES (gen_random_uuid(), ?1, ?2, ?3, 'ACTIVE', ?4)
                            """)
                    .setParameter(1, tenantId)
                    .setParameter(2, catalogId)
                    .setParameter(3, pluginId)
                    .setParameter(4, TARGET_VERSION)
                    .executeUpdate();
        }
    }

    static void seedRegistry(EntityManager entityManager, String pluginId, String entityName) {
        if (!pluginCatalogExists(entityManager, pluginId)) {
            seedTargetManifest(entityManager, pluginId, UUID.randomUUID());
        }
        entityManager.createNativeQuery("""
                        INSERT INTO sys_entity_registry
                            (id, plugin_id, entity_name, storage_type, table_or_collection,
                             schema_definition, exported_relations)
                        VALUES (gen_random_uuid(), ?1, ?2, 'TENANT', ?3,
                                CAST(?4 AS jsonb), CAST('[]' AS jsonb))
                        ON CONFLICT (plugin_id, entity_name) DO UPDATE
                           SET storage_type = EXCLUDED.storage_type,
                               table_or_collection = EXCLUDED.table_or_collection,
                               schema_definition = EXCLUDED.schema_definition
                        """)
                .setParameter(1, pluginId)
                .setParameter(2, entityName)
                .setParameter(3, TARGET_TABLE)
                .setParameter(4, "{\"fields\":[\"id\",\"code\"]}")
                .executeUpdate();
    }

    static void createTargetTable(EntityManager entityManager) {
        entityManager.createNativeQuery("""
                        CREATE TABLE IF NOT EXISTS s21_cross_plugin_write_target (
                            id BIGSERIAL PRIMARY KEY,
                            tenant_id UUID NOT NULL,
                            event_id UUID NOT NULL UNIQUE,
                            target_entity VARCHAR(100) NOT NULL,
                            idempotency_key VARCHAR(160) NOT NULL,
                            applied_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
                        )
                        """).executeUpdate();
    }

    static boolean pluginCatalogExists(EntityManager entityManager, String pluginId) {
        Number count = (Number) entityManager.createNativeQuery(
                        "SELECT count(*) FROM plugin_catalog WHERE plugin_key = ?1")
                .setParameter(1, pluginId)
                .getSingleResult();
        return count.intValue() > 0;
    }

    static void cleanup(EntityManager entityManager) {
        for (String pattern : List.of(TARGET_PLUGIN, "s21kafka%")) {
            entityManager.createNativeQuery(
                            "DELETE FROM tenant_plugins WHERE plugin_key LIKE ?1")
                    .setParameter(1, pattern).executeUpdate();
            entityManager.createNativeQuery("""
                    DELETE FROM plugin_versions WHERE catalog_id IN
                        (SELECT id FROM plugin_catalog WHERE plugin_key LIKE ?1)
                    """).setParameter(1, pattern).executeUpdate();
            entityManager.createNativeQuery("DELETE FROM plugin_catalog WHERE plugin_key LIKE ?1")
                    .setParameter(1, pattern).executeUpdate();
        }
        entityManager.createNativeQuery("DELETE FROM event_consumer_retry").executeUpdate();
        entityManager.createNativeQuery("DELETE FROM event_consumer_checkpoint").executeUpdate();
        entityManager.createNativeQuery("DELETE FROM event_outbox").executeUpdate();
        entityManager.createNativeQuery(
                "DELETE FROM plugin_operation_logs WHERE operation = 'CROSS_PLUGIN_WRITE'").executeUpdate();
        entityManager.createNativeQuery(
                "DELETE FROM sys_entity_registry WHERE plugin_id = ?1")
                .setParameter(1, TARGET_PLUGIN).executeUpdate();
        entityManager.createNativeQuery("DELETE FROM s21_cross_plugin_write_target").executeUpdate();
    }

    static JsonNode record(ObjectMapper objectMapper) {
        return objectMapper.createObjectNode().put("code", "S21-001").put("name", "Cross plugin write");
    }

    static EventOutbox findOutbox(EntityManager entityManager, String idempotencyKey) {
        @SuppressWarnings("unchecked")
        java.util.List<EventOutbox> rows = entityManager.createNativeQuery(
                        "SELECT * FROM event_outbox WHERE idempotency_key = ?1", EventOutbox.class)
                .setParameter(1, idempotencyKey)
                .getResultList();
        return rows.isEmpty() ? null : rows.get(0);
    }

    /**
     * Test applier that writes a real row into PostgreSQL. It is registered
     * programmatically so Core never depends on a plugin at compile time.
     */
    static final class RecordingHandler implements CrossPluginWriteTargetHandler {

        private final EntityManager entityManager;
        final AtomicInteger calls = new AtomicInteger();
        final AtomicInteger failuresRemaining = new AtomicInteger();
        volatile boolean permanentFailure;
        volatile String errorCode = "TARGET_TEMPORARY";

        RecordingHandler(EntityManager entityManager) {
            this.entityManager = entityManager;
        }

        @Override
        public String targetPlugin() {
            return TARGET_PLUGIN;
        }

        @Override
        public Optional<String> apply(CrossPluginWriteCommand command) throws CrossPluginWriteException {
            calls.incrementAndGet();
            if (permanentFailure) {
                throw new CrossPluginWriteException(errorCode, "permanent target validation failure", false);
            }
            if (failuresRemaining.getAndDecrement() > 0) {
                throw new CrossPluginWriteException(errorCode, "temporary target failure", true);
            }
            entityManager.createNativeQuery("""
                            INSERT INTO s21_cross_plugin_write_target
                                (tenant_id, event_id, target_entity, idempotency_key)
                            VALUES (?1, ?2, ?3, ?4)
                            ON CONFLICT (event_id) DO NOTHING
                            """)
                    .setParameter(1, command.tenantId())
                    .setParameter(2, command.eventId())
                    .setParameter(3, command.targetEntity())
                    .setParameter(4, command.idempotencyKey())
                    .executeUpdate();
            return Optional.of("target-" + command.eventId());
        }
    }
}
