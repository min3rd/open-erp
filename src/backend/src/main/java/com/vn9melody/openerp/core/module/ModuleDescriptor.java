package com.vn9melody.openerp.core.module;

import java.util.List;

/**
 * Immutable metadata of one business module (ADR-S22-005 D-040). The registry
 * is the single runtime source of truth: no {@code plugin_versions} rows or
 * {@code plugin.json} files are read at runtime.
 */
public record ModuleDescriptor(
        ModuleKey key,
        String nameKey,
        String descriptionKey,
        String version,
        List<ModuleKey> dependencies,
        List<String> permissions,
        List<ModulePlatform> platforms,
        boolean defaultEnabled,
        int order,
        List<ModuleScreenDefinition> screens,
        List<ModuleContributionDefinition> contributions,
        List<String> eventSubscriptions) {

    /** Same-origin static bundle path for this module. */
    public String entry() {
        return "/modules/" + key.value() + "/main.js";
    }

    /** Entry used by screens/contributions (preserves employee shadow isolation). */
    public String screenEntry() {
        return key == ModuleKey.EMPLOYEE ? entry() + "?isolation=shadow" : entry();
    }
}
