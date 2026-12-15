package com.vn9melody.openerp.modules.plugin.data;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.modules.plugin.model.PluginCatalog;
import com.vn9melody.openerp.modules.plugin.model.PluginVersion;
import com.vn9melody.openerp.modules.plugin.repository.PluginCatalogRepository;
import com.vn9melody.openerp.modules.plugin.repository.PluginVersionRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Loads and validates the published query descriptors of a plugin version.
 * Validation happens once per (plugin, version); runtime calls only carry a
 * query id and parameters.
 */
@ApplicationScoped
public class PluginDescriptorRegistry {

    private static final Logger LOG = Logger.getLogger(PluginDescriptorRegistry.class);

    @Inject
    PluginCatalogRepository catalogRepository;

    @Inject
    PluginVersionRepository versionRepository;

    /**
     * Immutable, copy-on-write snapshot keyed by {@code (plugin_key, descriptor_version)}.
     * A manifest contains plugin metadata only — never a tenant id, credential or
     * connection — so a descriptor refresh on one replica cannot leak state into
     * a request on another (ADR-S21-004 §8.2.1, V-S21-89).
     */
    private volatile Map<String, PluginManifest> snapshot = Map.of();

    /** Bounded snapshot size; O-R21-05 may tune it. */
    @ConfigProperty(name = "openerp.plugin.descriptor.cache-max", defaultValue = "512")
    int cacheMax;

    @Transactional
    public PluginManifest manifest(String pluginKey, String version) {
        String key = pluginKey + "@" + version;
        PluginManifest cached = snapshot.get(key);
        if (cached != null) {
            return cached;
        }
        PluginManifest loaded = load(pluginKey, version);
        putSnapshot(key, loaded);
        return loaded;
    }

    public void evict(String pluginKey) {
        if (pluginKey == null) {
            return;
        }
        Map<String, PluginManifest> next = new HashMap<>(snapshot);
        next.keySet().removeIf(key -> key.startsWith(pluginKey + "@"));
        snapshot = Map.copyOf(next);
    }

    private synchronized void putSnapshot(String key, PluginManifest manifest) {
        Map<String, PluginManifest> next = new HashMap<>(snapshot);
        next.put(key, manifest);
        int limit = Math.max(1, cacheMax);
        while (next.size() > limit) {
            String oldest = next.keySet().iterator().next();
            next.remove(oldest);
        }
        snapshot = Map.copyOf(next);
    }

    private PluginManifest load(String pluginKey, String version) {
        PluginCatalog catalog = catalogRepository.findByPluginKey(pluginKey);
        if (catalog == null) {
            throw new PluginDataException(PluginDataException.Code.PLUGIN_NOT_ACTIVE,
                    "PLUGIN_DATA_PLUGIN_NOT_FOUND");
        }
        PluginVersion published = versionRepository.findByCatalogAndVersion(catalog.id, version)
                .orElseThrow(() -> new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                        "PLUGIN_DATA_VERSION_NOT_FOUND"));
        JsonNode manifestNode = published.manifest;
        PluginManifest manifest = PluginManifest.parse(pluginKey, version, manifestNode);
        validate(manifest);
        LOG.infof("Plugin data descriptors: loaded %d queries for %s@%s",
                manifest.queries().size(), pluginKey, version);
        return manifest;
    }

    private void validate(PluginManifest manifest) {
        validateCrossPluginAllowlist(manifest);
        for (PluginQueryDescriptor query : manifest.queries().values()) {
            PluginManifest.Entity entity = manifest.entities().get(query.entity());
            if (entity == null) {
                fail(query, "unknown entity " + query.entity());
            }
            if (query.mode() == PluginQueryDescriptor.Mode.READ
                    && (query.operation() == PluginQueryDescriptor.Operation.INSERT
                    || query.operation() == PluginQueryDescriptor.Operation.UPDATE
                    || query.operation() == PluginQueryDescriptor.Operation.DELETE)) {
                fail(query, "write operation on READ descriptor");
            }
            if (query.mode() == PluginQueryDescriptor.Mode.WRITE
                    && (query.operation() == PluginQueryDescriptor.Operation.LIST
                    || query.operation() == PluginQueryDescriptor.Operation.GET)) {
                fail(query, "read operation on WRITE descriptor");
            }
            if (query.mode() == PluginQueryDescriptor.Mode.WRITE
                    && query.scope() == PluginQueryDescriptor.Scope.TENANT_OR_SYSTEM) {
                fail(query, "write descriptor cannot use TENANT_OR_SYSTEM");
            }
            if (query.systemRow()) {
                if (query.mode() != PluginQueryDescriptor.Mode.WRITE) {
                    fail(query, "system_row is only valid on WRITE descriptors");
                }
                if (query.scope() != PluginQueryDescriptor.Scope.TENANT) {
                    fail(query, "system_row requires TENANT scope");
                }
                if (!entity.fields().contains("tenant_id")) {
                    fail(query, "system_row requires a tenant-scoped entity");
                }
                if (!query.joins().isEmpty()) {
                    fail(query, "system_row does not support joins");
                }
            }
            if (query.operation() == PluginQueryDescriptor.Operation.MERGED_LIST) {
                if (query.mode() != PluginQueryDescriptor.Mode.READ) {
                    fail(query, "MERGED_LIST must be READ");
                }
                if (query.scope() != PluginQueryDescriptor.Scope.TENANT_OR_SYSTEM) {
                    fail(query, "MERGED_LIST requires TENANT_OR_SYSTEM");
                }
                if (query.mergeKey() == null || !entity.fields().contains(query.mergeKey())) {
                    fail(query, "MERGED_LIST requires a public merge_key");
                }
                if (!query.joins().isEmpty()) {
                    fail(query, "MERGED_LIST does not support joins");
                }
            } else if (!query.postFilters().isEmpty()) {
                fail(query, "post_filters are only valid on MERGED_LIST");
            }
            if (query.distinct() && query.operation() != PluginQueryDescriptor.Operation.LIST) {
                fail(query, "distinct is only valid on LIST");
            }
            if (query.sortParam() != null && !query.sortParam().isBlank()) {
                if (query.sortFields().isEmpty()) {
                    fail(query, "sort_param requires sort_fields");
                }
                for (String sortField : query.sortFields()) {
                    field(entity, query, sortField);
                }
            }
            if (query.operation() == PluginQueryDescriptor.Operation.TREE) {
                if (query.mode() != PluginQueryDescriptor.Mode.READ || query.tree() == null) {
                    fail(query, "TREE requires READ and a tree block");
                }
                PluginManifest.Entity edge = manifest.entities().get(query.tree().edgeEntity());
                if (edge == null) {
                    fail(query, "unknown tree edge entity " + query.tree().edgeEntity());
                }
                field(edge, query, query.tree().parentField());
                field(edge, query, query.tree().childField());
                if (query.tree().effectiveParam() != null) {
                    field(edge, query, "valid_from");
                    field(edge, query, "valid_to");
                }
            }
            for (PluginQueryDescriptor.PostFilter post : query.postFilters()) {
                field(entity, query, post.field());
                if (!List.of("EQ", "NE", "IS_NULL", "IS_NOT_NULL").contains(post.op())) {
                    fail(query, "unsupported post filter operator " + post.op());
                }
            }
            for (PluginQueryDescriptor.Exists exists : query.exists()) {
                field(entity, query, exists.localField());
                PluginManifest.Entity target = manifest.entities().get(exists.entity());
                if (target == null) {
                    fail(query, "unknown exists entity " + exists.entity());
                }
                field(target, query, exists.remoteField());
                field(target, query, exists.filterField());
                if (exists.effectiveParam() != null) {
                    field(target, query, "valid_from");
                    field(target, query, "valid_to");
                }
                if (exists.status() != null) {
                    field(target, query, "status");
                }
            }
            query.select().forEach(field -> field(entity, query, field));
            query.filters().forEach(filter -> field(entity, query, filter.field()));
            query.search().forEach(search -> search.fields()
                    .forEach(field -> field(entity, query, field)));
            query.sort().forEach(sort -> field(entity, query, sort.field()));
            query.values().forEach((field, spec) -> {
                field(entity, query, field);
                if (spec.type() != null && !spec.type().isBlank()
                        && !List.of("json", "jsonb", "text[]", "varchar[]", "uuid[]",
                                    "time", "date", "timestamp", "timestamptz",
                                    "uuid", "integer", "bigint", "numeric", "boolean")
                        .contains(spec.type())) {
                    fail(query, "unsupported value type " + spec.type());
                }
            });
            query.returning().forEach(field -> field(entity, query, field));
            for (PluginQueryDescriptor.Join join : query.joins()) {
                PluginManifest.Relation relation = entity.relations().get(join.relation());
                if (relation == null) {
                    fail(query, "unknown relation " + join.relation());
                }
                PluginManifest.Entity target = manifest.entities().get(relation.targetEntity());
                if (target == null) {
                    fail(query, "cross-plugin relation " + join.relation()
                            + " is not available in this version");
                }
                join.select().forEach(field -> field(target, query, field));
            }
        }
    }

    /**
     * Manifest 2.1 allowlist: a relation that targets another plugin is only
     * legal when {@code cross_plugin_reads} declares a contract with that
     * producer. Core-readable relations are governed by their own
     * {@code core_read} matrix. Legacy 2.0 manifests keep the old gateway
     * behaviour and are not checked here.
     */
    static void validateCrossPluginAllowlist(PluginManifest manifest) {
        if (!PluginManifest.SCHEMA_VERSION_CURRENT.equals(manifest.schemaVersion())) {
            return;
        }
        Set<String> declaredProducers = manifest.crossPluginReads().stream()
                .filter(read -> !read.export(manifest.pluginKey()))
                .map(PluginManifest.CrossPluginRead::producer)
                .collect(Collectors.toSet());
        for (PluginManifest.Entity entity : manifest.entities().values()) {
            for (PluginManifest.Relation relation : entity.relations().values()) {
                String targetPlugin = relation.targetPlugin();
                if (targetPlugin == null || targetPlugin.isBlank()
                        || targetPlugin.equals(manifest.pluginKey())
                        || "core".equals(targetPlugin)) {
                    continue;
                }
                if (!declaredProducers.contains(targetPlugin)) {
                    LOG.errorf("Plugin %s relation %s targets %s without cross_plugin_reads",
                            manifest.pluginKey(), relation.name(), targetPlugin);
                    throw new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                            PluginManifest.CROSS_PLUGIN_CONTRACT_MISSING + ": relation "
                                    + relation.name() + " reads plugin " + targetPlugin
                                    + " but no contract is declared");
                }
            }
        }
    }

    private void field(PluginManifest.Entity entity, PluginQueryDescriptor query, String field) {
        if (field == null || field.isBlank()) {
            fail(query, "blank field");
        }
        if (!entity.fields().contains(field)) {
            fail(query, "field " + field + " is not public on " + entity.name());
        }
    }

    private void fail(PluginQueryDescriptor query, String detail) {
        LOG.errorf("Invalid plugin query descriptor %s: %s", query.id(), detail);
        throw new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                "PLUGIN_DATA_QUERY_INVALID");
    }
}
