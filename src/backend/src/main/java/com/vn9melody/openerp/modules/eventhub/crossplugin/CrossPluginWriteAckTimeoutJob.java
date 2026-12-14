package com.vn9melody.openerp.modules.eventhub.crossplugin;

import io.quarkus.runtime.StartupEvent;
import io.vertx.core.Vertx;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Periodic ack-timeout sweep (TASK-622). The service owns the platform/relay
 * scan and the per-tenant settlement; the job only schedules it.
 */
@ApplicationScoped
public class CrossPluginWriteAckTimeoutJob {

    private static final Logger LOG = Logger.getLogger(CrossPluginWriteAckTimeoutJob.class);

    @Inject
    Vertx vertx;

    @Inject
    CrossPluginWriteAckTimeoutService timeoutService;

    @ConfigProperty(name = "openerp.cross-plugin-write.ack-timeout.enabled", defaultValue = "true")
    boolean enabled;

    @ConfigProperty(name = "openerp.cross-plugin-write.ack-timeout-interval-seconds", defaultValue = "60")
    long intervalSeconds;

    void onStart(@Observes StartupEvent event) {
        if (!enabled) {
            LOG.info("Cross-plugin write ack-timeout job disabled");
            return;
        }
        vertx.setPeriodic(Math.max(1, intervalSeconds) * 1000L, id -> vertx.executeBlocking(() -> {
            try {
                return timeoutService.settleDue();
            } catch (Exception e) {
                LOG.errorf("Cross-plugin write ack-timeout pass failed: %s", e.getMessage());
                return 0;
            }
        }));
        LOG.infof("Cross-plugin write ack-timeout job registered (interval=%ss)", intervalSeconds);
    }
}
