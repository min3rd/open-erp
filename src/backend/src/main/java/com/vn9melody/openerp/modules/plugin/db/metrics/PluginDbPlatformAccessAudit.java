package com.vn9melody.openerp.modules.plugin.db.metrics;

import com.vn9melody.openerp.modules.platform.service.PlatformActor;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbCredentialAction;
import com.vn9melody.openerp.modules.plugin.db.backup.PluginDbControlSupport;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.HttpHeaders;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Application-layer {@code PLATFORM_ACCESS} audit & metric helper for all
 * platform plugin-DB control-plane endpoints (DES-DB-S21-001 0.12 §8 S-20,
 * DES-ARCH-S21-001 0.12 §11.2, AC-S21-12, OBS-03).
 *
 * <p>Writes an append-only row to {@code core_meta.plugin_db_audit} with
 * {@link PluginDbCredentialAction#PLATFORM_ACCESS} in an independent
 * transaction (under the authenticated tenant GUC so FORCE RLS is satisfied)
 * and increments {@code plugin_db_platform_access_total{endpoint,action}}.
 * Never writes secrets, tokens or PII into the audit detail.</p>
 */
@ApplicationScoped
public class PluginDbPlatformAccessAudit {

    @Inject
    PluginDbControlSupport support;

    @Inject
    PluginDbMetrics metrics;

    /**
     * Records a {@code PLATFORM_ACCESS} audit row and Prometheus counter for a
     * platform control-plane endpoint.
     */
    public void recordAccess(PlatformActor actor, UUID tenantId, String pluginKey,
                             String endpoint, String action, HttpHeaders headers) {
        String traceId = resolveTraceId(headers);
        String actorId = actor == null ? "platform:unknown"
                : (actor.userId != null ? actor.userId.toString()
                        : (actor.email != null ? actor.email : "platform:unknown"));
        String actorLabel = actor != null && actor.email != null && !actor.email.isBlank()
                ? actor.email.trim() : "platform:" + actorId;
        String role = actor != null && actor.role != null ? actor.role.name() : "UNKNOWN";

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("actor_id", actorId);
        detail.put("role", role);
        detail.put("endpoint", endpoint == null ? "" : endpoint);
        detail.put("action", action == null ? "" : action);
        detail.put("plugin_key", pluginKey == null ? "" : pluginKey);
        if (tenantId != null) {
            detail.put("tenant_id", tenantId.toString());
        }
        detail.put("trace_id", traceId == null ? "" : traceId);

        if (tenantId != null && pluginKey != null && !pluginKey.isBlank()) {
            support.auditInNewTransaction(tenantId, pluginKey,
                    PluginDbCredentialAction.PLATFORM_ACCESS.name(),
                    actorLabel, traceId, detail);
        }
        metrics.recordPlatformAccess(endpoint, action);
    }

    /** Records only the metric for endpoints that emit their own dedicated action (e.g. MODE_CHANGE). */
    public void recordMetricOnly(String endpoint, String action) {
        metrics.recordPlatformAccess(endpoint, action);
    }

    public static String resolveTraceId(HttpHeaders headers) {
        if (headers != null) {
            String requestId = headers.getHeaderString("X-Request-Id");
            if (requestId != null && !requestId.isBlank()) {
                return requestId.trim();
            }
            String traceHeader = headers.getHeaderString("X-Trace-Id");
            if (traceHeader != null && !traceHeader.isBlank()) {
                return traceHeader.trim();
            }
        }
        SpanContext ctx = Span.current().getSpanContext();
        if (ctx != null && ctx.isValid() && ctx.getTraceId() != null && !ctx.getTraceId().isBlank()) {
            return ctx.getTraceId();
        }
        return null;
    }
}
