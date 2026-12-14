package com.vn9melody.openerp.modules.plugin.db.credential;

import io.quarkus.runtime.StartupEvent;
import io.vertx.core.Vertx;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Production periodic sweeper for expired plugin direct-DB credentials
 * (TASK-630 / OBS-01, DES-DB-S21-001 §12).
 *
 * <p>Uses the same Vert.x periodic worker pattern as all Open-ERP background
 * jobs. Enabled in production by default ({@code true}) and disabled in the
 * {@code %test} profile so tests invoke {@link #sweepDue()} deterministically
 * against PostgreSQL 16.</p>
 */
@ApplicationScoped
public class PluginDbCredentialExpirationJob {

    private static final Logger LOG = Logger.getLogger(PluginDbCredentialExpirationJob.class);

    @Inject
    Vertx vertx;

    @Inject
    PluginDbCredentialService credentialService;

    @ConfigProperty(name = "openerp.plugin.db.credential.expire-job.enabled", defaultValue = "true")
    boolean enabled;

    @ConfigProperty(name = "openerp.plugin.db.credential.expire-job.interval-seconds",
            defaultValue = "60")
    long intervalSeconds;

    void onStart(@Observes StartupEvent event) {
        if (!enabled) {
            LOG.info("Plugin DB credential expiration job disabled");
            return;
        }
        long periodMs = Math.max(10L, intervalSeconds) * 1000L;
        vertx.setPeriodic(periodMs, id -> vertx.executeBlocking(this::sweepDue));
        LOG.infof("Plugin DB credential expiration job registered (interval=%ss)", intervalSeconds);
    }

    /**
     * Sweeps all due ({@code ACTIVE}/{@code ROTATING} with {@code expires_at <= now()})
     * credentials across all tenants, revoking their PostgreSQL roles,
     * terminating live sessions, deleting secrets and writing {@code EXPIRE}
     * audit rows.
     *
     * @return total number of credentials expired in this pass
     */
    public int sweepDue() {
        try {
            int expired = credentialService.expireAllDue();
            if (expired > 0) {
                LOG.infof("Plugin DB credential expiration sweep expired %d credential(s)", expired);
            }
            return expired;
        } catch (RuntimeException e) {
            LOG.errorf("Plugin DB credential expiration sweep failed: %s", e.getMessage());
            throw e;
        }
    }
}
