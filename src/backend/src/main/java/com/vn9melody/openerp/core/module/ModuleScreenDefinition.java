package com.vn9melody.openerp.core.module;

import java.util.List;

/**
 * Static UI screen definition declared in {@link ModuleRegistry}
 * (ADR-S22-005 §3.3). Entries always resolve to the same-origin static bundle
 * {@code /modules/<key>/main.js}; no runtime token or gateway URL.
 */
public record ModuleScreenDefinition(
        String route,
        String titleKey,
        String permission,
        int order,
        String renderMode,
        String tagName,
        List<ModulePlatform> platforms,
        boolean readOnly,
        String isolation,
        List<ModuleMenuChild> children,
        String icon,
        String itemId) {

    /** Grouped settings/menu child entry (additive manifest field, Sprint 13). */
    public record ModuleMenuChild(
            String route,
            String titleKey,
            String icon,
            String permission,
            String itemId,
            int order) {
    }
}
