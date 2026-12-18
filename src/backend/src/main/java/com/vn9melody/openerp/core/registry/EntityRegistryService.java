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
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jboss.jandex.AnnotationInstance;
import org.jboss.jandex.AnnotationTarget;
import org.jboss.jandex.AnnotationValue;
import org.jboss.jandex.ClassInfo;
import org.jboss.jandex.DotName;
import org.jboss.jandex.IndexView;
import org.jboss.logging.Logger;

/**
 * Entity Registry of the modular monolith (Sprint 22 / ADR-S22-003 §2.8,
 * DES-DB-S22-001 §7): scans {@link RegisterEntity} annotations across Core and
 * the 10 in-process module jars at startup and upserts them into
 * {@code sys_entity_registry} keyed by {@code (module_key, entity_name)}.
 *
 * <p>Every entity lives in the unified {@code public} schema; the registry
 * records the module key, table name, storage type, public field allowlist,
 * relations and typed repository signature. No per-tenant schema validation is
 * performed.</p>
 */
@ApplicationScoped
public class EntityRegistryService {

    private static final Logger LOG = Logger.getLogger(EntityRegistryService.class);
    private static final List<String> CORE_MODULE_KEYS = List.of(
            "core", "core-iam", "core-platform", "core-plugin");

    @Inject
    IndexView index;

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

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
     * Resolves an entity reference such as {@code core.User},
     * {@code module:catalog.CatalogItem} or the legacy alias
     * {@code plugin:catalog.CatalogItem}. Returns empty when the registry has
     * no matching public entity.
     */
    public Optional<Lookup> lookup(String entityKey) {
        if (entityKey == null || entityKey.isBlank()) {
            return Optional.empty();
        }
        String moduleKey = null;
        boolean coreScope = false;
        String entityName = entityKey.trim();
        if (entityName.startsWith("core.")) {
            coreScope = true;
            entityName = entityName.substring("core.".length());
        } else if (entityName.startsWith("module:") || entityName.startsWith("plugin:")) {
            String value = entityName.substring(entityName.indexOf(':') + 1);
            int dot = value.indexOf('.');
            if (dot <= 0) {
                return Optional.empty();
            }
            moduleKey = value.substring(0, dot);
            entityName = value.substring(dot + 1);
        }
        String sql = coreScope
                ? """
                  SELECT module_key, entity_name, table_or_collection, storage_type, schema_definition::text
                  FROM sys_entity_registry
                  WHERE lower(entity_name) = lower(?1)
                    AND module_key IN (?2, ?3, ?4, ?5)
                  ORDER BY module_key
                  LIMIT 1
                  """
                : """
                  SELECT module_key, entity_name, table_or_collection, storage_type, schema_definition::text
                  FROM sys_entity_registry
                  WHERE lower(entity_name) = lower(?1)
                    AND (CAST(?2 AS text) IS NULL OR module_key = CAST(?2 AS text))
                  ORDER BY module_key
                  LIMIT 1
                  """;
        var query = entityManager.createNativeQuery(sql).setParameter(1, entityName);
        if (coreScope) {
            query.setParameter(2, CORE_MODULE_KEYS.get(0));
            query.setParameter(3, CORE_MODULE_KEYS.get(1));
            query.setParameter(4, CORE_MODULE_KEYS.get(2));
            query.setParameter(5, CORE_MODULE_KEYS.get(3));
        } else {
            query.setParameter(2, moduleKey);
        }
        Object[] row = (Object[]) query.getResultList().stream().findFirst().orElse(null);
        return row == null ? Optional.empty() : Optional.of(toLookup(row));
    }

    public List<Lookup> listAll() {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager.createNativeQuery("""
                SELECT module_key, entity_name, table_or_collection, storage_type, schema_definition::text
                FROM sys_entity_registry
                ORDER BY module_key, entity_name
                """).getResultList();
        return rows.stream().map(this::toLookup).toList();
    }

    public record Lookup(String moduleKey, String entityName, String table,
                         String storageType, JsonNode schemaDefinition) {
    }

    private Lookup toLookup(Object[] row) {
        JsonNode schema = null;
        try {
            schema = objectMapper.readTree(String.valueOf(row[4]));
        } catch (Exception ignored) {
            // Keep the lookup useful even when schema metadata is malformed.
        }
        return new Lookup(String.valueOf(row[0]), String.valueOf(row[1]),
                String.valueOf(row[2]), String.valueOf(row[3]), schema);
    }

    private void upsert(AnnotationInstance instance, ClassInfo classInfo) {
        AnnotationValue entityNameValue = instance.value("entityName");
        AnnotationValue tableValue = instance.value("table");
        if (entityNameValue == null || tableValue == null) {
            LOG.warnf("Entity Registry: skipping %s because entityName/table is missing", classInfo.name());
            return;
        }

        String entityName = entityNameValue.asString();
        String moduleKey = stringValue(instance, "moduleKey", "core-iam");
        String storage = stringValue(instance, "storage", "postgres");
        String table = tableValue.asString();
        String[] publicFields = stringArray(instance, "publicFields");
        String[] declaredFields = stringArray(instance, "fields");
        String[] relations = stringArray(instance, "relations");
        String schema = stringValue(instance, "schema", "public");
        String repositorySignature = stringValue(instance, "repositorySignature", "");

        LinkedHashSet<String> fields = new LinkedHashSet<>();
        for (String field : publicFields) {
            fields.add(field);
        }
        for (String field : declaredFields) {
            fields.add(field);
        }
        Map<String, Object> schemaDefinition = new LinkedHashMap<>();
        schemaDefinition.put("fields", fields.toArray(String[]::new));
        schemaDefinition.put("schema", schema);
        schemaDefinition.put("schema_pattern", schema);
        schemaDefinition.put("repository_signature", repositorySignature);

        entityManager.createNativeQuery(
                "INSERT INTO sys_entity_registry "
                    + "(id, plugin_id, module_key, entity_name, storage_type, table_or_collection, "
                    + "schema_definition, exported_relations) "
                    + "VALUES (gen_random_uuid(), ?1, ?1, ?2, ?3, ?4, CAST(?5 AS jsonb), CAST(?6 AS jsonb)) "
                    + "ON CONFLICT (module_key, entity_name) DO UPDATE SET "
                    + "plugin_id = EXCLUDED.plugin_id, "
                    + "storage_type = EXCLUDED.storage_type, "
                    + "table_or_collection = EXCLUDED.table_or_collection, "
                    + "schema_definition = EXCLUDED.schema_definition, "
                    + "exported_relations = EXCLUDED.exported_relations")
            .setParameter(1, moduleKey)
            .setParameter(2, entityName)
            .setParameter(3, storage)
            .setParameter(4, table)
            .setParameter(5, toJson(schemaDefinition))
            .setParameter(6, toJson(relations))
            .executeUpdate();

        LOG.debugf("Entity Registry: registered %s.%s -> %s (%s)", moduleKey, entityName, table, storage);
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
