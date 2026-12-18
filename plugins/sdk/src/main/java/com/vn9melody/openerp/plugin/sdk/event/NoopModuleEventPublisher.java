package com.vn9melody.openerp.plugin.sdk.event;

import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

/**
 * Default no-op {@link ModuleEventPublisher} used when a module is built or
 * tested in isolation. Core registers its own {@code ModuleEventPublisherImpl}
 * (outbox writer) which takes precedence over this {@link DefaultBean}.
 */
@ApplicationScoped
@DefaultBean
public class NoopModuleEventPublisher implements ModuleEventPublisher {

    private static final Logger LOG = Logger.getLogger(NoopModuleEventPublisher.class);

    @Override
    public boolean publish(String eventType, String entity, String aggregateId,
                           Object payload, String idempotencyKey) {
        LOG.debugf("Module event %s skipped: no Core event publisher configured", eventType);
        return false;
    }
}
