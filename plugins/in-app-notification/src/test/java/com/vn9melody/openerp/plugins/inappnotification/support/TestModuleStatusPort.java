package com.vn9melody.openerp.plugins.inappnotification.support;

import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Test-only {@link ModuleStatusPort} for standalone module tests. */
@ApplicationScoped
public class TestModuleStatusPort implements ModuleStatusPort {

    private static final Set<String> DISABLED = ConcurrentHashMap.newKeySet();

    public static void disable(String moduleKey) {
        DISABLED.add(moduleKey);
    }

    public static void enableAll() {
        DISABLED.clear();
    }

    @Override
    public boolean isActive(String moduleKey) {
        return moduleKey != null && !DISABLED.contains(moduleKey);
    }
}
