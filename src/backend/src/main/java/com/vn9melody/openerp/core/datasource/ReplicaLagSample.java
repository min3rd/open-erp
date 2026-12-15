package com.vn9melody.openerp.core.datasource;

import java.time.Instant;

/**
 * Strongly typed lag sample published by {@link ReplicaLagProbe} to Redis and
 * consumed by {@link ReadWriteRoutingService} (ADR-S21-004 §7.1.1 / DES-DB §17.2).
 *
 * <p>Wire form (Redis value, UTF-8, no secrets/PII):
 * {@code v1|<epochMillis>|<OK|UNKNOWN>|<lagMs|->|<healthy true|false>|<source>}.
 * A missing or malformed value decodes to {@code null}, which the router treats
 * as {@code unknown -> fail-closed}. {@code lagMs == null} together with
 * {@link LagState#OK} is likewise rejected by the router.</p>
 */
public record ReplicaLagSample(
    String dbKey,
    Instant sampledAt,
    LagState lagState,
    Long lagMs,
    boolean healthy,
    String lagSource
) {

    public enum LagState { OK, UNKNOWN }

    public static final String VERSION = "v1";
    private static final String SEPARATOR = "\\|";

    public ReplicaLagSample {
        if (dbKey == null || dbKey.isBlank()) {
            throw new IllegalArgumentException("dbKey is required");
        }
        if (sampledAt == null) {
            throw new IllegalArgumentException("sampledAt is required");
        }
        lagState = lagState == null ? LagState.UNKNOWN : lagState;
        lagSource = lagSource == null || lagSource.isBlank() ? "unspecified" : sanitize(lagSource);
    }

    /** True when the sample is older than the configured freshness window. */
    public boolean isStale(long ttlSeconds, Instant now) {
        long ageMillis = now.toEpochMilli() - sampledAt.toEpochMilli();
        return ageMillis > Math.max(0, ttlSeconds) * 1000L;
    }

    public String encode() {
        String lag = lagMs == null ? "-" : Long.toString(lagMs);
        return String.join("|",
            VERSION,
            Long.toString(sampledAt.toEpochMilli()),
            lagState.name(),
            lag,
            Boolean.toString(healthy),
            lagSource);
    }

    /** Decodes a stored sample; returns {@code null} for absent/corrupt values. */
    public static ReplicaLagSample decode(String raw, String dbKey) {
        if (raw == null || raw.isBlank() || dbKey == null) {
            return null;
        }
        try {
            String[] parts = raw.split(SEPARATOR, -1);
            if (parts.length != 6 || !VERSION.equals(parts[0])) {
                return null;
            }
            Instant sampledAt = Instant.ofEpochMilli(Long.parseLong(parts[1]));
            LagState state = LagState.valueOf(parts[2]);
            Long lagMs = "-".equals(parts[3]) ? null : Long.parseLong(parts[3]);
            boolean healthy = Boolean.parseBoolean(parts[4]);
            return new ReplicaLagSample(dbKey, sampledAt, state, lagMs, healthy, parts[5]);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String sanitize(String value) {
        return value.replace('|', '/').replace('\n', ' ').replace('\r', ' ');
    }
}
