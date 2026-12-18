package com.vn9melody.openerp.core.module;

import java.util.List;

/**
 * Static UI slot contribution declared in {@link ModuleRegistry}
 * (ADR-S22-005 §3.3; DES-API-S22-001 §4.2). Contribution ids and title keys
 * keep the baseline manifest values so existing i18n and UI tests stay stable.
 */
public record ModuleContributionDefinition(
        String slotCode,
        String contributionId,
        String titleKey,
        String permission,
        int order,
        List<ModulePlatform> platforms,
        String tagName,
        String icon,
        String isolation) {
}
