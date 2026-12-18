package com.vn9melody.openerp.core.event;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.event.ModuleDomainEvent;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventHandler;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Test-only {ModuleEventHandler} for the Sprint 22 W5 outbox tests. It only
 * claims {@code s22.outbox.*} events so it never interferes with the production
 * workflow/attendance subscribers.
 */
@ApplicationScoped
public class OutboxTestHandler implements ModuleEventHandler {

    public static final String EVENT_OK = "s22.outbox.delivered";
    public static final String EVENT_FAIL = "s22.outbox.fail";

    public record Delivered(UUID eventId, UUID tenantId, UUID contextTenantId,
                            String sourceModule, String aggregateId, Map<String, Object> payload) {
    }

    public static final List<Delivered> DELIVERED = new CopyOnWriteArrayList<>();

    @Inject
    TenantContext tenantContext;

    public static void reset() {
        DELIVERED.clear();
    }

    @Override
    public boolean supports(ModuleDomainEvent event) {
        return event != null && event.eventType() != null && event.eventType().startsWith("s22.outbox.");
    }

    @Override
    public void handle(ModuleDomainEvent event) {
        if (EVENT_FAIL.equals(event.eventType())) {
            throw new ApiException(502, "TEST_HANDLER_BOOM", "Simulated handler failure");
        }
        DELIVERED.add(new Delivered(event.eventId(), event.tenantId(), tenantContext.tenantId(),
                event.sourceModule(), event.aggregateId(), event.payload()));
    }
}
