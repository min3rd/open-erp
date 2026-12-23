package com.vn9melody.openerp.plugins.crm.support;

import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Test-only {@link ModuleStatusPort}: every module active by default, toggleable
 * per module key to exercise the fail-closed 403 {@code MODULE_DISABLED_FOR_TENANT}
 * paths (CRM guard filter, workflow/form/inventory contracts).
 */
@ApplicationScoped
public class CrmTestModuleStatusPort implements ModuleStatusPort {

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
