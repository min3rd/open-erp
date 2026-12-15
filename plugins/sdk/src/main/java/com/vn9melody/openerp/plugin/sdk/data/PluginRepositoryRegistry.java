package com.vn9melody.openerp.plugin.sdk.data;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.ContextNotActiveException;
import jakarta.inject.Inject;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry of typed {@link PluginRepository} implementations (ADR-S21-004 E1/E2).
 *
 * <p>Repositories are keyed by the owning plugin key and the Entity Registry
 * name, both declared on {@link PluginEntity}. The tenant is never a caller
 * argument: it is read from the request-scoped {@link TenantContext} populated
 * by the authenticated mTLS/service-token filter. A missing identity fails
 * closed.</p>
 */
@ApplicationScoped
public class PluginRepositoryRegistry {

    private final Map<Key, PluginRepository<?, ?>> repositories = new ConcurrentHashMap<>();
    private final TenantContext tenantContext;

    @Inject
    public PluginRepositoryRegistry(TenantContext tenantContext) {
        this.tenantContext = tenantContext;
    }

    /** Constructor for tests that drive the registry without a CDI request. */
    public PluginRepositoryRegistry() {
        this(null);
    }

    /** Registers a typed repository; entity metadata must declare its owner. */
    public <E, ID> void register(Class<E> entityType, PluginRepository<E, ID> repository) {
        Objects.requireNonNull(entityType, "entityType");
        Objects.requireNonNull(repository, "repository");
        PluginEntity metadata = metadata(entityType);
        Key key = new Key(metadata.pluginKey(), metadata.entityName());
        PluginRepository<?, ?> previous = repositories.putIfAbsent(key, repository);
        if (previous != null) {
            throw new ApiException(409, PluginDbErrorCode.PLUGIN_ENTITY_TYPE_MISMATCH,
                    "Entity Registry key is already bound",
                    Map.of("entity_type", entityType.getSimpleName()));
        }
    }

    /**
     * Resolves the typed repository for an entity in the authenticated tenant.
     * The tenant/owner identity comes from the service-token context only.
     */
    public <E, ID> PluginRepository<E, ID> repository(Class<E> entityType) {
        Objects.requireNonNull(entityType, "entityType");
        PluginEntity metadata = metadata(entityType);
        requireAuthenticatedTenant();
        PluginRepository<?, ?> repository = repositories.get(new Key(metadata.pluginKey(), metadata.entityName()));
        if (repository == null) {
            throw new ApiException(404, PluginDbErrorCode.PLUGIN_ENTITY_TYPE_MISMATCH,
                    "No typed repository is registered for this entity",
                    Map.of("entity_type", entityType.getSimpleName()));
        }
        return cast(repository);
    }

    /** True when a typed repository is bound for the given entity metadata. */
    public boolean isRegistered(Class<?> entityType) {
        PluginEntity metadata = entityType == null ? null : entityType.getAnnotation(PluginEntity.class);
        return metadata != null
                && repositories.containsKey(new Key(metadata.pluginKey(), metadata.entityName()));
    }

    private static PluginEntity metadata(Class<?> entityType) {
        PluginEntity metadata = entityType.getAnnotation(PluginEntity.class);
        if (metadata == null) {
            throw new ApiException(400, PluginDbErrorCode.PLUGIN_ENTITY_TYPE_MISMATCH,
                    "Entity type is not registered with @PluginEntity",
                    Map.of("entity_type", entityType.getSimpleName()));
        }
        return metadata;
    }

    private void requireAuthenticatedTenant() {
        if (currentTenant() == null) {
            throw new ApiException(401, PluginDbErrorCode.PLUGIN_DB_TENANT_CONTEXT_REQUIRED,
                    "Typed data access requires an authenticated tenant context", Map.of());
        }
    }

    /** Tenant identity is sourced only from the authenticated request context. */
    UUID currentTenant() {
        if (tenantContext != null) {
            try {
                return tenantContext.tenantId();
            } catch (ContextNotActiveException ignored) {
                // No request scope: background work must be explicitly provisioned.
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static <E, ID> PluginRepository<E, ID> cast(PluginRepository<?, ?> repository) {
        return (PluginRepository<E, ID>) repository;
    }

    private record Key(String pluginKey, String entityName) {}
}
