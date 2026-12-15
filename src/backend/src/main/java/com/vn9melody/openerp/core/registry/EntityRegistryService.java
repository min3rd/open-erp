package com.vn9melody.openerp.core.registry;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import org.jboss.jandex.AnnotationInstance;
import org.jboss.jandex.AnnotationTarget;
import org.jboss.jandex.AnnotationValue;
import org.jboss.jandex.ClassInfo;
import org.jboss.jandex.DotName;
import org.jboss.jandex.IndexView;
import org.jboss.logging.Logger;

@ApplicationScoped
public class EntityRegistryService {

    private static final Logger LOG = Logger.getLogger(EntityRegistryService.class);

    @Inject
    IndexView index;

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    TenantSchemaRegistryValidator schemaValidator;

    void onStart(@Observes StartupEvent event) {
        registerAnnotatedEntities();
    }

    public void registerAnnotatedEntities() {
        var annotations = index.getAnnotations(DotName.createSimple(RegisterEntity.class.getName()));
        if (annotations.isEmpty()) {
            LOG.info("Entity Registry: no @RegisterEntity annotation found");
            return;
        }

        QuarkusTransaction.requiringNew().run(() -> {
            for (AnnotationInstance instance : annotations) {
                if (instance.target() == null || instance.target().kind() != AnnotationTarget.Kind.CLASS) {
                    continue;
                }
                upsert(instance, instance.target().asClass());
            }
        });
    }

    /**
     * Resolves a CLI/plugin entity reference such as {@code core.user} or
     * {@code plugin:catalog.CatalogItem}. Returns empty when the registry has
     * no matching public entity.
     */
    public Optional<Lookup> lookup(String entityKey) {
        if (entityKey == null || entityKey.isBlank()) {
            return Optional.empty();
        }
        String pluginId = null;
        String entityName = entityKey.trim();
        if (entityName.startsWith("core.")) {
            pluginId = "core-iam";
            entityName = entityName.substring("core.".length());
        } else if (entityName.startsWith("plugin:")) {
            String value = entityName.substring("plugin:".length());
            int dot = value.indexOf('.');
            if (dot <= 0) {
                return Optional.empty();
            }
            pluginId = value.substring(0, dot);
            entityName = value.substring(dot + 1);
        }
        Object[] row = (Object[]) entityManager.createNativeQuery("""
                SELECT plugin_id, entity_name, table_or_collection, storage_type, schema_definition::text
                FROM sys_entity_registry
                WHERE lower(entity_name) = lower(?1)
                  AND (CAST(?2 AS text) IS NULL OR plugin_id = CAST(?2 AS text))
                ORDER BY plugin_id
                LIMIT 1
                """)
                .setParameter(1, entityName)
                .setParameter(2, pluginId)
                .getResultList().stream().findFirst().orElse(null);
        if (row == null) {
            return Optional.empty();
        }
        JsonNode schema = null;
        try {
            schema = objectMapper.readTree(String.valueOf(row[4]));
        } catch (Exception ignored) {
            // Keep the lookup useful even when legacy schema metadata is malformed.
        }
        return Optional.of(new Lookup(String.valueOf(row[0]), String.valueOf(row[1]),
                String.valueOf(row[2]), String.valueOf(row[3]), schema));
    }

    public java.util.List<Lookup> listAll() {
        @SuppressWarnings("unchecked")
        java.util.List<Object[]> rows = entityManager.createNativeQuery("""
                SELECT plugin_id, entity_name, table_or_collection, storage_type, schema_definition::text
                FROM sys_entity_registry
                ORDER BY plugin_id, entity_name
                """).getResultList();
        return rows.stream().map(row -> {
            JsonNode schema = null;
            try {
                schema = objectMapper.readTree(String.valueOf(row[4]));
            } catch (Exception ignored) {
            }
            return new Lookup(String.valueOf(row[0]), String.valueOf(row[1]),
                    String.valueOf(row[2]), String.valueOf(row[3]), schema);
        }).toList();
    }

    public record Lookup(String pluginId, String entityName, String table,
                         String storageType, JsonNode schemaDefinition) {}

    private void upsert(AnnotationInstance instance, ClassInfo classInfo) {
        AnnotationValue entityNameValue = instance.value("entityName");
        AnnotationValue tableValue = instance.value("table");
        if (entityNameValue == null || tableValue == null) {
            LOG.warnf("Entity Registry: skipping %s because entityName/table is missing", classInfo.name());
            return;
        }

        String entityName = entityNameValue.asString();
        String pluginId = stringValue(instance, "pluginId", "core-iam");
        String storage = stringValue(instance, "storage", "postgres");
        String table = tableValue.asString();
        String[] publicFields = stringArray(instance, "publicFields");
        String[] declaredFields = stringArray(instance, "fields");
        String[] relations = stringArray(instance, "relations");
        String schemaPattern = stringValue(instance, "schemaPattern", "");
        String repositorySignature = stringValue(instance, "repositorySignature", "");

        // Keep the legacy "fields" key (consumers/tests rely on it) and add the
        // Sprint 21 typed metadata. No table/column string is introduced for
        // data access: the pattern only validates the Core-computed schema id.
        LinkedHashSet<String> fields = new LinkedHashSet<>();
        for (String field : publicFields) {
            fields.add(field);
        }
        for (String field : declaredFields) {
            fields.add(field);
        }
        Map<String, Object> schemaDefinition = new LinkedHashMap<>();
        schemaDefinition.put("fields", fields.toArray(String[]::new));
        schemaDefinition.put("schema_pattern", schemaPattern);
        schemaDefinition.put("repository_signature", repositorySignature);

        entityManager.createNativeQuery(
                "INSERT INTO sys_entity_registry "
                    + "(id, plugin_id, entity_name, storage_type, table_or_collection, schema_definition, exported_relations) "
                    + "VALUES (gen_random_uuid(), ?1, ?2, ?3, ?4, CAST(?5 AS jsonb), CAST(?6 AS jsonb)) "
                    + "ON CONFLICT (plugin_id, entity_name) DO UPDATE SET "
                    + "storage_type = EXCLUDED.storage_type, "
                    + "table_or_collection = EXCLUDED.table_or_collection, "
                    + "schema_definition = EXCLUDED.schema_definition, "
                    + "exported_relations = EXCLUDED.exported_relations")
            .setParameter(1, pluginId)
            .setParameter(2, entityName)
            .setParameter(3, storage)
            .setParameter(4, table)
            .setParameter(5, toJson(schemaDefinition))
            .setParameter(6, toJson(relations))
            .executeUpdate();

        LOG.debugf("Entity Registry: registered %s.%s -> %s (%s)", pluginId, entityName, table, storage);
    }

    /** True when a registered entity declares a schema pattern matching the routed schema. */
    public boolean validateSchemaPattern(String pluginKey, String schema) {
        return schemaValidator.hasRegisteredEntity(pluginKey, schema);
    }

    private String stringValue(AnnotationInstance instance, String name, String defaultValue) {
        AnnotationValue value = instance.value(name);
        return value != null && value.asString() != null ? value.asString() : defaultValue;
    }

    private String[] stringArray(AnnotationInstance instance, String name) {
        AnnotationValue value = instance.value(name);
        return value != null ? value.asStringArray() : new String[0];
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            LOG.warnf("Entity Registry: unable to serialize schema metadata: %s", e.getMessage());
            return "{}";
        }
    }
}
