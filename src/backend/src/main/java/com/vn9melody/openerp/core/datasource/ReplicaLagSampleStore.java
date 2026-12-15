package com.vn9melody.openerp.core.datasource;

import io.quarkus.redis.datasource.RedisDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Redis-backed latest-sample store for the replica lag probe
 * (ADR-S21-004 §7.1.1: key {@code db:replica-lag:<dbKey>}, TTL 2s proposed).
 *
 * <p>The router is a reader only. A Redis/read failure yields {@code null},
 * which the router maps to {@code LAG_UNKNOWN -> fail-closed}; it never
 * degrades to "lag = 0".</p>
 */
@ApplicationScoped
public class ReplicaLagSampleStore {

    private static final Logger LOG = Logger.getLogger(ReplicaLagSampleStore.class);
    public static final String LAG_KEY_PREFIX = "db:replica-lag:";

    @Inject
    RedisDataSource redis;

    @ConfigProperty(name = "openerp.datasource.replica-lag-ttl-seconds", defaultValue = "2")
    long ttlSeconds;

    public String key(String dbKey) {
        return LAG_KEY_PREFIX + dbKey;
    }

    /** Publishes (or refreshes) the newest sample with the configured TTL. */
    public void publish(ReplicaLagSample sample) {
        if (sample == null) {
            return;
        }
        try {
            redis.value(String.class).setex(key(sample.dbKey()), Math.max(1, ttlSeconds), sample.encode());
        } catch (RuntimeException e) {
            // The probe is best-effort; absence of a fresh sample fails closed.
            LOG.debugf("Replica lag sample publish failed: %s", e.getMessage());
        }
    }

    /** Returns the latest sample, or {@code null} when absent/corrupt/unreadable. */
    public ReplicaLagSample readLatest(String dbKey) {
        if (dbKey == null || dbKey.isBlank()) {
            return null;
        }
        try {
            String raw = redis.value(String.class).get(key(dbKey));
            return ReplicaLagSample.decode(raw, dbKey);
        } catch (RuntimeException e) {
            LOG.debugf("Replica lag sample read failed: %s", e.getMessage());
            return null;
        }
    }

    public long ttlSeconds() {
        return ttlSeconds;
    }
}
