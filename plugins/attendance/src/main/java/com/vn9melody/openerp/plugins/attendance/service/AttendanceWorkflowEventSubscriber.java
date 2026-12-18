package com.vn9melody.openerp.plugins.attendance.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.event.ModuleDomainEvent;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventHandler;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.Map;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Attendance subscriber for {@code workflow.instance.completed} (Sprint 22 /
 * ADR-S22-002 §2.5.2 X3, X8). Replaces {@code AttendanceInternalResource}
 * ({@code POST /api/v1/attendance/internal/events}): the event payload carries
 * the business key ({@code request_id} / {@code source_ref.aggregate_id}) and
 * the workflow outcome, and the request transition keeps the same idempotent
 * logic in {@link RequestService#handleWorkflowCompletedEvent}.
 */
@ApplicationScoped
public class AttendanceWorkflowEventSubscriber implements ModuleEventHandler {

    private static final Logger LOG = Logger.getLogger(AttendanceWorkflowEventSubscriber.class);
    private static final String EVENT_INSTANCE_COMPLETED = "workflow.instance.completed";

    @Inject
    RequestService requestService;

    @Override
    public boolean supports(ModuleDomainEvent event) {
        return event != null && EVENT_INSTANCE_COMPLETED.equalsIgnoreCase(event.eventType());
    }

    @Override
    public void handle(ModuleDomainEvent event) {
        Map<String, Object> payload = event.payload();
        // workflow.instance.completed is shared by every module; only act on
        // instances triggered by attendance (source_ref.plugin=attendance) and
        // treat an unknown request id as an idempotent ignore rather than a
        // delivery failure that would retry forever.
        String sourcePlugin = sourcePluginOf(payload);
        if (sourcePlugin != null && !sourcePlugin.isBlank() && !"attendance".equals(sourcePlugin)) {
            LOG.debugf("Attendance workflow event skipped (source_plugin=%s) event_id=%s",
                    sourcePlugin, event.eventId());
            return;
        }
        UUID requestId = requestIdOf(payload);
        if (requestId == null) {
            LOG.debugf("Attendance workflow event ignored (no request id) event_id=%s", event.eventId());
            return;
        }
        String outcome = text(payload.get("outcome"));
        String comment = text(payload.get("comment"));
        try {
            requestService.handleWorkflowCompletedEvent(requestId, outcome, comment);
        } catch (ApiException e) {
            if (e.getStatusCode() == 404) {
                LOG.debugf("Attendance workflow event ignored (request not found) event_id=%s request_id=%s",
                        event.eventId(), requestId);
                return;
            }
            throw e;
        }
    }

    private static String sourcePluginOf(Map<String, Object> payload) {
        if (payload == null) {
            return null;
        }
        if (payload.get("source_ref") instanceof Map<?, ?> sourceRef && sourceRef.get("plugin") != null) {
            return String.valueOf(sourceRef.get("plugin"));
        }
        if (payload.get("context") instanceof Map<?, ?> context && context.get("plugin") != null) {
            return String.valueOf(context.get("plugin"));
        }
        if (payload.get("variables") instanceof Map<?, ?> variables) {
            Object plugin = variables.get("plugin");
            if (plugin != null) {
                return String.valueOf(plugin);
            }
        }
        return null;
    }

    private static UUID requestIdOf(Map<String, Object> payload) {
        UUID direct = uuid(payload.get("business_key"));
        if (direct == null) {
            direct = uuid(payload.get("businessKey"));
        }
        if (direct == null) {
            direct = uuid(payload.get("request_id"));
        }
        if (direct == null && payload.get("variables") instanceof Map<?, ?> variables) {
            direct = uuid(variables.get("request_id"));
        }
        if (direct == null && payload.get("context") instanceof Map<?, ?> context) {
            direct = uuid(context.get("request_id"));
        }
        if (direct == null && payload.get("source_ref") instanceof Map<?, ?> sourceRef) {
            direct = uuid(sourceRef.get("aggregate_id"));
        }
        return direct;
    }

    private static UUID uuid(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return UUID.fromString(String.valueOf(value).trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
