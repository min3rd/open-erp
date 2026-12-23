package com.vn9melody.openerp.plugins.inventory.support;

import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Test-only {@link ModuleStatusPort}: active by default (matching the SDK
 * contract when a module runs without Core), toggleable per module key to
 * exercise the fail-closed 403 {@code MODULE_DISABLED_FOR_TENANT} paths.
 */
@ApplicationScoped
public class TestModuleStatusPort implements ModuleStatusPort {

    private static final Set<String> DISABLED = ConcurrentHashMap.newKeySet();

    public static void disable(String moduleKey) {
        DISABLED.add(moduleKey);
    }

    public static void enable(String moduleKey) {
        DISABLED.remove(moduleKey);
    }

    public static void reset() {
        DISABLED.clear();
    }

    @Override
    public boolean isActive(String moduleKey) {
        return moduleKey != null && !DISABLED.contains(moduleKey);
    }
}
