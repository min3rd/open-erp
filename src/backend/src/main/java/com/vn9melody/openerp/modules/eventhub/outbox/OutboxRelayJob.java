package com.vn9melody.openerp.modules.eventhub.outbox;

import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.runtime.StartupEvent;
import io.vertx.core.Vertx;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Relay timer. Same Vert.x periodic pattern as the other core jobs; opt-in via
 * {@code openerp.outbox.enabled} so local dev without Kafka stays quiet.
 */
@ApplicationScoped
public class OutboxRelayJob {

    private static final Logger LOG = Logger.getLogger(OutboxRelayJob.class);

    @Inject
    Vertx vertx;

    @Inject
    OutboxRelayService relayService;

    @ConfigProperty(name = "openerp.outbox.enabled", defaultValue = "false")
    boolean enabled;

    @ConfigProperty(name = "openerp.outbox.relay-interval-seconds", defaultValue = "5")
    long intervalSeconds;

    void onStart(@Observes StartupEvent event) {
        if (!enabled) {
            LOG.info("Outbox relay disabled (openerp.outbox.enabled=false)");
            return;
        }
        vertx.setPeriodic(Math.max(1, intervalSeconds) * 1000L, id -> vertx.executeBlocking(() ->
            // Background worker threads have no HTTP request context; the
            // platform context makes Hibernate resolve the shared sentinel.
            TenantJpaContext.withPlatformContext(() -> {
                try {
                    return QuarkusTransaction.requiringNew().call(() -> relayService.relayBatch());
                } catch (Exception e) {
                    LOG.errorf("Outbox relay pass failed: %s", e.getMessage());
                    return 0;
                }
            })));
        LOG.infof("Outbox relay timer registered (interval=%ss)", intervalSeconds);
    }
}
