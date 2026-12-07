package com.vn9melody.openerp.gateway.data;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.sql.DataSource;
import org.jboss.logging.Logger;

/**
 * Loads the published plugin descriptors directly from the shared PostgreSQL
 * catalog. The gateway is stateless: this cache is only a per-process
 * optimisation and never a source of truth.
 */
@ApplicationScoped
public class GatewayDescriptorRegistry {

    private static final Logger LOG = Logger.getLogger(GatewayDescriptorRegistry.class);

    @Inject
    DataSource dataSource;

    @Inject
    ObjectMapper objectMapper;

    private final Map<String, PluginManifest> cache = new ConcurrentHashMap<>();

    /** Tenant plugin ledger projection needed to resolve a schema/version. */
    public record Ledger(String pluginKey, UUID tenantId, String schema, String version, String status) {
        public boolean active() {
            return "ACTIVE".equals(status);
        }
    }

    public Ledger findLedger(UUID tenantId, String pluginKey) {
        if (tenantId == null || pluginKey == null || pluginKey.isBlank()) {
            return null;
        }
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT storage_schema, installed_version, status
                       FROM tenant_plugins
                      WHERE tenant_id = ? AND plugin_key = ?
                     """)) {
            statement.setObject(1, tenantId);
            statement.setString(2, pluginKey);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                return new Ledger(pluginKey, tenantId, result.getString("storage_schema"),
                        result.getString("installed_version"), result.getString("status"));
            }
        } catch (SQLException e) {
            LOG.errorf("Gateway ledger lookup failed tenant=%s plugin=%s: %s",
                    tenantId, pluginKey, e.getMessage());
            throw new PluginDataException(PluginDataException.Code.UNAVAILABLE,
                    "PLUGIN_DATA_GATEWAY_DATABASE_UNAVAILABLE", e);
        }
    }

    public PluginManifest manifest(String pluginKey, String version) {
        if (pluginKey == null || pluginKey.isBlank() || version == null || version.isBlank()) {
            throw new PluginDataException(PluginDataException.Code.PLUGIN_NOT_ACTIVE,
                    "PLUGIN_DATA_VERSION_MISSING");
        }
        String key = pluginKey + "@" + version;
        PluginManifest cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        PluginManifest loaded = load(pluginKey, version);
        cache.put(key, loaded);
        return loaded;
    }

    public void evict(String pluginKey) {
        cache.keySet().removeIf(key -> key.startsWith(pluginKey + "@"));
    }

    private PluginManifest load(String pluginKey, String version) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT v.manifest::text AS manifest
                       FROM plugin_versions v
                       JOIN plugin_catalog c ON c.id = v.catalog_id
                      WHERE c.plugin_key = ? AND v.version = ?
                     """)) {
            statement.setString(1, pluginKey);
            statement.setString(2, version);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new PluginDataException(PluginDataException.Code.INVALID_QUERY,
                            "PLUGIN_DATA_VERSION_NOT_FOUND");
                }
                JsonNode manifestNode = objectMapper.readTree(result.getString("manifest"));
                PluginManifest manifest = PluginManifest.parse(pluginKey, version, manifestNode);
                validate(manifest);
                LOG.infof("Gateway descriptors loaded: %d queries for %s@%s",
                        manifest.queries().size(), pluginKey, version);
                return manifest;
            }
        } catch (PluginDataException e) {
            throw e;
        } catch (Exception e) {
            LOG.errorf("Gateway manifest load failed plugin=%s version=%s: %s",
                    pluginKey, version, e.getMessage());
            throw new PluginDataException(PluginDataException.Code.UNAVAILABLE,
                    "PLUGIN_DATA_GATEWAY_MANIFEST_UNAVAILABLE", e);
        }
    }

    /** Same manifest validation rules as Core; the gateway must never compile an unvalidated query. */
    private void validate(PluginManifest manifest) {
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
