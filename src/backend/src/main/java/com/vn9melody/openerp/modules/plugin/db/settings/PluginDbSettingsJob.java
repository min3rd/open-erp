package com.vn9melody.openerp.modules.plugin.db.settings;

import com.vn9melody.openerp.modules.plugin.db.metrics.PluginDbMetrics;
import io.quarkus.runtime.StartupEvent;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Periodic entry point for the DBA settings gate (TASK-619, OBS-02). Disabled
 * by default; a deployment that provisions the DBA identity enables it with
 * {@code openerp.plugin.db.settings.jobs-enabled=true}.
 *
 * <p>Fail-closed (OBS-02): when enabled, startup validates the configured DBA
 * identity (present and {@code SUPERUSER}). Sweep execution never swallows DBA
 * identity/privilege errors or silently returns 0 rows: it logs {@code ERROR},
 * increments {@code plugin_db_settings_job_errors_total} and fails explicitly.</p>
 */
@ApplicationScoped
public class PluginDbSettingsJob {

    private static final Logger LOG = Logger.getLogger(PluginDbSettingsJob.class);

    @Inject
    PluginDbSettingsGate settingsGate;

    @Inject
    PluginDbMetrics metrics;

    @Inject
    Vertx vertx;

    @ConfigProperty(name = "openerp.plugin.db.settings.jobs-enabled", defaultValue = "false")
    boolean enabled;

    @ConfigProperty(name = "openerp.plugin.db.settings.interval-seconds", defaultValue = "60")
    long intervalSeconds;

    void onStart(@Observes StartupEvent event) {
        if (!enabled) {
            return;
        }
        // OBS-02: fail-closed at startup if DBA identity is missing or lacks SUPERUSER.
        settingsGate.validateDbaIdentity();
        vertx.setPeriodic(Math.max(10L, intervalSeconds) * 1000L, id -> sweepNow());
        LOG.infof("Plugin DB settings job registered (interval=%ss)", intervalSeconds);
    }

    /**
     * Runs one synchronous settings sweep. Propagates {@link IllegalStateException}
     * / runtime failures after logging {@code ERROR} and incrementing error
     * metrics (never silently returns an empty result).
     */
    public PluginDbSettingsGate.SweepResult executeSweep() {
        try {
            PluginDbSettingsGate.SweepResult result = settingsGate.runOnce();
            if (result.applied() > 0 || result.dropped() > 0 || result.failed() > 0) {
                LOG.infof("Plugin DB settings pass: applied=%d dropped=%d failed=%d",
                        result.applied(), result.dropped(), result.failed());
            }
            if (result.failed() > 0 && metrics != null) {
                metrics.recordSettingsJobError("binding_apply_failed");
            }
            return result;
        } catch (IllegalStateException e) {
            // Gate already recorded the specific DBA identity error metric.
            LOG.errorf("Plugin DB settings pass aborted fail-closed (OBS-02): %s", e.getMessage());
            throw e;
        } catch (RuntimeException e) {
            if (metrics != null) {
                metrics.recordSettingsJobError("sweep_failed");
            }
            LOG.errorf("Plugin DB settings pass failed unexpectedly: %s", e.getMessage());
            throw e;
        }
    }

    public Future<PluginDbSettingsGate.SweepResult> sweepNow() {
        return vertx.executeBlocking(this::executeSweep);
    }
}
