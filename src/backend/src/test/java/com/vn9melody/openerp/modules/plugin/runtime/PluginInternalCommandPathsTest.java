package com.vn9melody.openerp.modules.plugin.runtime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** HANDOFF-S21-026 M-10/S-35: dispatch-only path normalisation. */
class PluginInternalCommandPathsTest {

    @Test
    void directCommandPathIsBlocked() {
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "api/v1/employee/internal-entity-write"));
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "/internal-entity-write"));
        assertTrue(PluginInternalCommandPaths.isForbidden("employee", "internal-entity-write"));
    }

    @Test
    void percentEncodedAndCaseVariantsAreBlocked() {
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "api/v1/employee/internal%2Dentity-write"));
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "api/v1/employee/internal%2dentity-write"));
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "api/v1/employee/internal%252Dentity-write"));
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "api/v1/employee/Internal-Entity-Write"));
    }

    @Test
    void legacyPairAndTraversalAreBlocked() {
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "api/v1/internal/entity-write"));
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "api/v1/employee/../internal-entity-write"));
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "api/v1/employee/%2e%2e/internal-entity-write"));
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "api/v1/employee//internal-entity-write"));
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "api\\v1\\employee\\internal-entity-write"));
    }

    @Test
    void pluginScopedLegacyPairIsBlocked() {
        // D-20: the S-30 target moved from the fixed /api/v1/internal/entity-write
        // to /api/v1/{pluginId}/internal/entity-write. Both shapes stay
        // dispatch-only, including percent-encoded and matrix-param variants.
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "api/v1/employee/internal/entity-write"));
        assertTrue(PluginInternalCommandPaths.isForbidden("catalog",
                "api/v1/catalog/internal/entity-write"));
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "api/v1/employee/internal%2Fentity-write"));
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "api/v1/employee/internal/entity-write;jsessionid=1"));
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "api/v1/employee/internal/../internal/entity-write"));
    }

    @Test
    void normalPluginPathsAreAllowed() {
        assertFalse(PluginInternalCommandPaths.isForbidden("employee", "api/v1/employee/employees"));
        assertFalse(PluginInternalCommandPaths.isForbidden("employee",
                "api/v1/employee/internal-events"));
        assertFalse(PluginInternalCommandPaths.isForbidden("employee", "main.js"));
        assertFalse(PluginInternalCommandPaths.isForbidden("employee", ""));
        assertFalse(PluginInternalCommandPaths.isForbidden("employee", null));
    }

    @Test
    void matrixParametersDoNotBypassTheSegmentCheck() {
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "api/v1/employee/internal-entity-write;jsessionid=1"));
        assertTrue(PluginInternalCommandPaths.isForbidden("employee",
                "api/v1/internal;x=1/entity-write"));
    }
}
