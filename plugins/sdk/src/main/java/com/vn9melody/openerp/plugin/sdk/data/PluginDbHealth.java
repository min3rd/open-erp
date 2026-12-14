package com.vn9melody.openerp.plugin.sdk.data;

import java.time.Instant;

/**
 * Internal health snapshot of one {@code (tenant, plugin)} direct pool
 * (DES-ARCH-S21-001 section 3.2). {@link #summary(int)} converts it to the
 * Q13 object exposed by the data access facade.
 */
public record PluginDbHealth(
        PluginDbHealthStatus status,
        boolean dbReachable,
        int poolActive,
        int poolMax,
        Instant lastQueryAt,
        String lastErrorCode,
        Instant checkedAt) {

    public PluginDbHealth {
        if (status == null) {
            status = PluginDbHealthStatus.UNKNOWN;
        }
        if (checkedAt == null) {
            checkedAt = Instant.now();
        }
    }

    public PluginDbHealthSummary summary(int staleAfterSeconds) {
        Instant staleAfter = checkedAt.plusSeconds(Math.max(1, staleAfterSeconds));
        boolean stale = Instant.now().isAfter(staleAfter);
        PluginDbHealthStatus effective = stale ? PluginDbHealthStatus.UNKNOWN : status;
        return new PluginDbHealthSummary(effective, checkedAt, staleAfter, stale);
    }
}
