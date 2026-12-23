package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.event.ModuleEventPublisher;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.util.Map;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Best-effort CRM domain event publisher through the in-process outbox
 * ({@link ModuleEventPublisher}). Payloads contain only ids/codes/status and
 * never PII; failures are logged by event type only and never fail the business
 * transaction.
 */
@ApplicationScoped
public class CrmEventPublisher {

    private static final Logger LOG = Logger.getLogger(CrmEventPublisher.class);

    @Inject Instance<ModuleEventPublisher> publisher;

    public void publish(UUID tenantId, String eventType, String entity, String aggregateId,
                        Map<String, Object> payload, String idempotencyKey) {
        if (publisher == null || publisher.isUnsatisfied()) {
            return;
        }
        try {
            publisher.get().publish(tenantId, eventType, entity, aggregateId,
                payload == null ? Map.of() : payload, idempotencyKey);
        } catch (RuntimeException e) {
            LOG.warnf("CRM event publish failed: %s (%s)", eventType, e.getClass().getSimpleName());
        }
    }
}
