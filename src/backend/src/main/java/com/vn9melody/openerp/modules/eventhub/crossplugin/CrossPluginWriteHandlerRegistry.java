package com.vn9melody.openerp.modules.eventhub.crossplugin;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Resolves appliers by target plugin. CDI beans are discovered automatically;
 * the programmatic register/unregister pair lets the in-process distribution
 * adapter and integration tests attach handlers without a compile-time
 * dependency from Core to a plugin.
 */
@ApplicationScoped
public class CrossPluginWriteHandlerRegistry {

    @Inject
    Instance<CrossPluginWriteTargetHandler> discoveredHandlers;

    private final ConcurrentMap<String, CrossPluginWriteTargetHandler> registered =
            new ConcurrentHashMap<>();

    public Optional<CrossPluginWriteTargetHandler> find(String targetPlugin) {
        if (targetPlugin == null || targetPlugin.isBlank()) {
            return Optional.empty();
        }
        CrossPluginWriteTargetHandler registeredHandler = registered.get(targetPlugin);
        if (registeredHandler != null) {
            return Optional.of(registeredHandler);
        }
        for (CrossPluginWriteTargetHandler handler : discoveredHandlers) {
            if (targetPlugin.equals(handler.targetPlugin())) {
                return Optional.of(handler);
            }
        }
        return Optional.empty();
    }

    public void register(CrossPluginWriteTargetHandler handler) {
        if (handler == null || handler.targetPlugin() == null || handler.targetPlugin().isBlank()) {
            throw new IllegalArgumentException("Target handler requires a plugin key");
        }
        registered.put(handler.targetPlugin(), handler);
    }

    public void unregister(String targetPlugin) {
        if (targetPlugin != null) {
            registered.remove(targetPlugin);
        }
    }
}
