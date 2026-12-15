package com.vn9melody.openerp.modules.eventhub.crossplugin;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Resolves appliers by {@code (target_plugin, target_entity)} from an
 * <em>immutable snapshot</em> (ADR-S21-004 §8.2.1 / V-S21-89).
 *
 * <p>The registry never stores a tenant id, credential, connection or any
 * per-request state: it only maps a plugin/entity key to a stateless handler
 * class (a CDI {@code @ApplicationScoped} bean). Refreshes are copy-on-write —
 * a request never observes a half-built map and a handler registered for tenant
 * A cannot be selected while applying an event of tenant B. A wildcard entity
 * ({@code "*"}) preserves the legacy plugin-wide registration used by the
 * in-process adapter and tests.</p>
 */
@ApplicationScoped
public class CrossPluginWriteHandlerRegistry {

    @Inject
    Instance<CrossPluginWriteTargetHandler> discoveredHandlers;

    private volatile Map<HandlerKey, CrossPluginWriteTargetHandler> snapshot = Map.of();

    public Optional<CrossPluginWriteTargetHandler> find(String targetPlugin) {
        return find(targetPlugin, "*");
    }

    /** Exact {@code (plugin, entity)} lookup with a plugin-wide wildcard fallback. */
    public Optional<CrossPluginWriteTargetHandler> find(String targetPlugin, String targetEntity) {
        if (targetPlugin == null || targetPlugin.isBlank()) {
            return Optional.empty();
        }
        Map<HandlerKey, CrossPluginWriteTargetHandler> current = snapshot();
        CrossPluginWriteTargetHandler handler = current.get(
                new HandlerKey(targetPlugin, targetEntity == null || targetEntity.isBlank() ? "*" : targetEntity));
        if (handler == null) {
            handler = current.get(new HandlerKey(targetPlugin, "*"));
        }
        return Optional.ofNullable(handler);
    }

    /** Registers a handler for every entity of its target plugin (legacy behaviour). */
    public void register(CrossPluginWriteTargetHandler handler) {
        register(handler, Set.of("*"));
    }

    /** Copy-on-write registration for a bounded set of entities. */
    public synchronized void register(CrossPluginWriteTargetHandler handler, Set<String> entities) {
        if (handler == null || handler.targetPlugin() == null || handler.targetPlugin().isBlank()) {
            throw new IllegalArgumentException("Target handler requires a plugin key");
        }
        if (entities == null || entities.isEmpty()) {
            throw new IllegalArgumentException("Target handler requires at least one entity key");
        }
        Map<HandlerKey, CrossPluginWriteTargetHandler> next = new HashMap<>(snapshot());
        for (String entity : entities) {
            next.put(new HandlerKey(handler.targetPlugin(),
                    entity == null || entity.isBlank() ? "*" : entity), handler);
        }
        snapshot = Map.copyOf(next);
    }

    public synchronized void unregister(String targetPlugin) {
        if (targetPlugin == null) {
            return;
        }
        Map<HandlerKey, CrossPluginWriteTargetHandler> next = new HashMap<>(snapshot());
        next.keySet().removeIf(key -> key.plugin().equals(targetPlugin));
        snapshot = Map.copyOf(next);
    }

    /** Rebuilds the immutable snapshot from the discovered CDI beans (no request state). */
    public synchronized void refreshDiscovered() {
        Map<HandlerKey, CrossPluginWriteTargetHandler> discovered = new HashMap<>();
        if (discoveredHandlers != null) {
            for (CrossPluginWriteTargetHandler handler : discoveredHandlers) {
                if (handler != null && handler.targetPlugin() != null && !handler.targetPlugin().isBlank()) {
                    discovered.put(new HandlerKey(handler.targetPlugin(), "*"), handler);
                }
            }
        }
        // Explicit registrations win over discovery after a rebuild.
        Map<HandlerKey, CrossPluginWriteTargetHandler> next = new HashMap<>(discovered);
        snapshot.entrySet().stream()
                .filter(entry -> entry.getKey().entity().equals("*"))
                .forEach(entry -> next.put(entry.getKey(), entry.getValue()));
        snapshot = Map.copyOf(next);
    }

    private Map<HandlerKey, CrossPluginWriteTargetHandler> snapshot() {
        Map<HandlerKey, CrossPluginWriteTargetHandler> current = snapshot;
        if (current.isEmpty()) {
            refreshDiscovered();
            current = snapshot;
        }
        return current;
    }

    private record HandlerKey(String plugin, String entity) {
    }
}
