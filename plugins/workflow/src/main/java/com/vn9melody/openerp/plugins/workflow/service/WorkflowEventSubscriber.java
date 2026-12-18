package com.vn9melody.openerp.plugins.workflow.service;

import com.vn9melody.openerp.plugin.sdk.event.ModuleDomainEvent;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventHandler;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

/**
 * In-process workflow event subscriber (Sprint 22 / ADR-S22-002 §2.5.2 X8).
 * Replaces the removed Kafka {@code WorkflowEventConsumer}: every domain event
 * drained from {@code module_outbox_events} (except workflow's own events, to
 * avoid feedback loops) is matched against the tenant's
 * {@code plg_workflow_triggers} rows by {@link WorkflowTriggerService}.
 *
 * <p>The workflow idempotency key includes the trigger id and delivery id
 * ({@code eventId}), so re-draining the same outbox row never opens a second
 * instance.</p>
 */
@ApplicationScoped
public class WorkflowEventSubscriber implements ModuleEventHandler {

    private static final Logger LOG = Logger.getLogger(WorkflowEventSubscriber.class);

    @Inject
    WorkflowTriggerService triggerService;

    @Override
    public boolean supports(ModuleDomainEvent event) {
        if (event == null || event.eventType() == null || event.eventType().isBlank()) {
            return false;
        }
        return !event.eventType().startsWith("workflow.");
    }

    @Override
    public void handle(ModuleDomainEvent event) {
        int opened = triggerService.handle(
                event.eventId().toString(),
                event.eventType(),
                event.sourceModule(),
                cleanEntity(event.aggregateType()),
                event.aggregateId(),
                event.payload());
        if (opened > 0) {
            LOG.debugf("Workflow trigger subscriber opened instances event_type=%s event_id=%s count=%d",
                    event.eventType(), event.eventId(), opened);
        }
    }

    private static String cleanEntity(String aggregateType) {
        if (aggregateType == null || aggregateType.isBlank() || "null".equalsIgnoreCase(aggregateType)) {
            return null;
        }
        return aggregateType;
    }
}
