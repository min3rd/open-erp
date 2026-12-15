package com.vn9melody.openerp.plugins.employee.grpc;

import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.EventDeliveryEnvelope;
import com.vn9melody.openerp.plugins.employee.service.EmployeeService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.UUID;

/**
 * Typed Kafka consumer handler for {@code openerp.events} (ADR-S21-004 1.2
 * §4.2.2 X5, group K), replacing
 * {@code POST /api/v1/employee/internal-events}. On
 * {@code workflow.instance.completed} the change-request mirror syncs by
 * {@code change_request_id}; the mirror is best-effort and the next replay of
 * the same {@code event_delivery_id} re-syncs (idempotent, no auto FAILED→OK).
 */
@ApplicationScoped
public class EmployeeEventConsumer {

    @Inject
    EmployeeService employeeService;

    public int accept(EventDeliveryEnvelope envelope) {
        if (envelope == null || envelope.getEventDeliveryId().isBlank()) {
            throw new IllegalArgumentException("event_delivery_id is required");
        }
        if (!"workflow.instance.completed".equals(envelope.getEvent())
                || !envelope.hasWorkflowInstanceCompleted()) {
            return 0;
        }
        String requestId = envelope.getWorkflowInstanceCompleted().getChangeRequestId();
        if (requestId == null || requestId.isBlank()) {
            return 0;
        }
        try {
            employeeService.syncFromWorkflow(UUID.fromString(requestId));
            return 1;
        } catch (RuntimeException ignored) {
            // Best-effort mirror; the engine event log stays the source of truth.
            return 0;
        }
    }
}
