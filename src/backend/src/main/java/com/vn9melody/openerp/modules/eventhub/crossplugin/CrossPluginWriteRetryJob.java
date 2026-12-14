package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import io.quarkus.runtime.StartupEvent;
import io.vertx.core.Vertx;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Retry timer for failed cross-plugin write consumptions. Uses the same Vert.x
 * periodic pattern as the other Core jobs; each event is retried in its own
 * tenant-scoped transaction inside {@link CrossPluginWriteConsumerService}.
 */
@ApplicationScoped
public class CrossPluginWriteRetryJob {

    private static final Logger LOG = Logger.getLogger(CrossPluginWriteRetryJob.class);

    @Inject
    Vertx vertx;

    @Inject
    CrossPluginWriteConsumerService consumerService;

    @ConfigProperty(name = "openerp.cross-plugin-write.retry.enabled", defaultValue = "true")
    boolean enabled;

    @ConfigProperty(name = "openerp.cross-plugin-write.retry-interval-seconds", defaultValue = "10")
    long intervalSeconds;

    void onStart(@Observes StartupEvent event) {
        if (!enabled) {
            LOG.info("Cross-plugin write retry job disabled");
            return;
        }
        vertx.setPeriodic(Math.max(1, intervalSeconds) * 1000L, id -> vertx.executeBlocking(() ->
                TenantJpaContext.withPlatformContext(() -> {
                    try {
                        return consumerService.retryDue();
                    } catch (Exception e) {
                        LOG.errorf("Cross-plugin write retry pass failed: %s", e.getMessage());
                        return 0;
                    }
                })));
        LOG.infof("Cross-plugin write retry job registered (interval=%ss)", intervalSeconds);
    }
}
