package com.vn9melody.openerp.plugins.workflow.grpc;

import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.EventDeliveryEnvelope;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.PluginBusinessEvent;
import com.vn9melody.openerp.plugins.workflow.service.WorkflowTriggerService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Typed Kafka consumer handler for {@code openerp.events} event deliveries
 * (ADR-S21-004 1.2 §4.2.2 X4, group K). The former
 * {@code POST /api/v1/workflow/internal/events} and
 * {@code POST /api/v1/workflow/internal-events} REST receivers are removed.
 *
 * <p>Idempotency is keyed by {@code event_delivery_id}: the trigger service
 * opens instances idempotently by the same key, so rebalance/replay cannot
 * duplicate business side effects (A1 M-12 option B). Kafka transport binding
 * is owned by the runtime; this class is the typed consumer endpoint.</p>
 */
@ApplicationScoped
public class WorkflowEventConsumer {

    @Inject
    WorkflowTriggerService triggerService;

    /** Handles one typed envelope decoded from the Kafka topic. */
    public int accept(EventDeliveryEnvelope envelope) {
        if (envelope == null || envelope.getEventDeliveryId().isBlank()) {
            throw new IllegalArgumentException("event_delivery_id is required");
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        if (envelope.hasWorkflowInstanceCompleted()) {
            payload.put("change_request_id",
                    envelope.getWorkflowInstanceCompleted().getChangeRequestId());
            payload.put("outcome", envelope.getWorkflowInstanceCompleted().getOutcome());
        } else if (envelope.hasPluginBusinessEvent()) {
            PluginBusinessEvent event = envelope.getPluginBusinessEvent();
            payload.put("event_type", event.getEventType());
            payload.put("aggregate_id", event.getAggregateId());
        }
        return triggerService.handle(envelope.getEventDeliveryId(), envelope.getEvent(),
                envelope.getSourcePlugin(), envelope.getEntity(), envelope.getAggregateId(), payload);
    }
}
