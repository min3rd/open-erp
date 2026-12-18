package com.vn9melody.openerp.core.event;

import io.quarkus.runtime.StartupEvent;
import io.vertx.core.Future;
import io.vertx.core.Vertx;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Scheduled in-process relay that periodically drains
 * {@code module_outbox_events} via {@link ModuleEventDispatcher#drainOnce()}
 * (Sprint 22 / DES-ARCH-S22-001 §4, §6).
 *
 * <p>Uses Vert.x {@code setPeriodic} (same pattern as the platform jobs) so it
 * runs on worker threads and never depends on the HTTP event loop. Disabled in
 * {@code %test} via {@code openerp.module-events.relay.enabled=false}; tests
 * call {@link ModuleEventDispatcher#drainOnce()} directly.</p>
 */
@ApplicationScoped
public class ModuleEventRelayJob {

    private static final Logger LOG = Logger.getLogger(ModuleEventRelayJob.class);

    @Inject
    ModuleEventDispatcher dispatcher;

    @Inject
    Vertx vertx;

    @ConfigProperty(name = "openerp.module-events.relay.enabled", defaultValue = "true")
    boolean relayEnabled;

    @ConfigProperty(name = "openerp.module-events.relay-interval-seconds", defaultValue = "5")
    long intervalSeconds;

    void onStart(@Observes StartupEvent event) {
        if (!relayEnabled) {
            LOG.infof("Module event relay job disabled by configuration");
            return;
        }
        long intervalMs = Math.max(1L, intervalSeconds) * 1000L;
        vertx.setPeriodic(intervalMs, id -> runOnce());
        LOG.infof("Module event relay job scheduled every %d ms", intervalMs);
    }

    /** Runs one tick on a worker thread; failures are logged as codes only. */
    public Future<Integer> runOnce() {
        return vertx.executeBlocking(() -> {
            try {
                return dispatcher.drainOnce();
            } catch (RuntimeException e) {
                LOG.warnf("Module event relay tick failed: %s", e.getClass().getSimpleName());
                return 0;
            }
        });
    }
}
