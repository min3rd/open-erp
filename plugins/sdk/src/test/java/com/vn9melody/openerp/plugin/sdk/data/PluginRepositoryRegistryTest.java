package com.vn9melody.openerp.plugin.sdk.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Typed entity/repository facade contract (ADR-S21-004 E1/E2). */
class PluginRepositoryRegistryTest {

    @PluginEntity(pluginKey = "sdk_test", entityName = "item", allowedFields = {"id", "name"})
    static final class Item {
        final UUID id;
        final String name;

        Item(UUID id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    static final class ItemRepository implements PluginRepository<Item, UUID> {
        @Override public Optional<Item> findById(UUID id) { return Optional.empty(); }
        @Override public List<Item> findAll() { return List.of(); }
        @Override public PageResult<Item> findPage(TypedQuery<Item> query) { return new PageResult<>(List.of(), 0); }
        @Override public Item save(Item entity) { return entity; }
        @Override public void deleteById(UUID id) { }
        @Override public long count() { return 0; }
    }

    static final class AuthenticatedRegistry extends PluginRepositoryRegistry {
        private UUID tenant;
        AuthenticatedRegistry(UUID tenant) { this.tenant = tenant; }
        @Override UUID currentTenant() { return tenant; }
    }

    @Test
    void resolvesRegisteredTypedRepositoryForAuthenticatedTenant() {
        UUID tenant = UUID.randomUUID();
        AuthenticatedRegistry registry = new AuthenticatedRegistry(tenant);
        ItemRepository repository = new ItemRepository();
        registry.register(Item.class, repository);

        assertTrue(registry.isRegistered(Item.class));
        assertSame(repository, registry.repository(Item.class));
    }

    @Test
    void missingTenantFailsClosed() {
        PluginRepositoryRegistry registry = new PluginRepositoryRegistry();
        registry.register(Item.class, new ItemRepository());
        ApiException error = assertThrows(ApiException.class, () -> registry.repository(Item.class));
        assertEquals(401, error.getStatusCode());
        assertEquals("PLUGIN_DB_TENANT_CONTEXT_REQUIRED", error.getCode());
    }

    @Test
    void unregisteredEntityFailsClosed() {
        AuthenticatedRegistry registry = new AuthenticatedRegistry(UUID.randomUUID());
        ApiException error = assertThrows(ApiException.class, () -> registry.repository(Item.class));
        assertEquals(404, error.getStatusCode());
        assertEquals("PLUGIN_ENTITY_TYPE_MISMATCH", error.getCode());
    }

    @Test
    void duplicateRegistryKeyIsRejected() {
        AuthenticatedRegistry registry = new AuthenticatedRegistry(UUID.randomUUID());
        registry.register(Item.class, new ItemRepository());
        ApiException error = assertThrows(ApiException.class,
                () -> registry.register(Item.class, new ItemRepository()));
        assertEquals(409, error.getStatusCode());
    }

    @Test
    void entityWithoutMetadataIsRejected() {
        AuthenticatedRegistry registry = new AuthenticatedRegistry(UUID.randomUUID());
        ApiException error = assertThrows(ApiException.class,
                () -> registry.register(String.class, new PluginRepository<String, UUID>() {
                    @Override public Optional<String> findById(UUID id) { return Optional.empty(); }
                    @Override public List<String> findAll() { return List.of(); }
                    @Override public PageResult<String> findPage(TypedQuery<String> q) {
                        return new PageResult<>(List.of(), 0);
                    }
                    @Override public String save(String entity) { return entity; }
                    @Override public void deleteById(UUID id) { }
                    @Override public long count() { return 0; }
                }));
        assertEquals(400, error.getStatusCode());
        assertFalse(registry.isRegistered(String.class));
    }
}
