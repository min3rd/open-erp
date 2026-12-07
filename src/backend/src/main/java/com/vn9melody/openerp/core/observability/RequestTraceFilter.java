package com.vn9melody.openerp.core.observability;

import com.vn9melody.openerp.core.context.SecurityContextService;
import com.vn9melody.openerp.core.context.TenantRequestContext;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.ext.Provider;
import java.util.UUID;
import org.jboss.logging.Logger;
import org.jboss.logging.MDC;

/**
 * Adds non-PII correlation fields to the logging MDC (Sprint 19 / G8).
 *
 * <p>Fields: {@code trace_id} (OpenTelemetry span when valid),
 * {@code tenant_id}, {@code plugin_key} and {@code query_id}. Tokens, emails,
 * document content and other personal data are never placed in MDC.</p>
 */
@Provider
@ApplicationScoped
@Priority(Priorities.AUTHENTICATION + 20)
public class RequestTraceFilter implements ContainerRequestFilter, ContainerResponseFilter {

    public static final String MDC_TRACE_ID = "trace_id";
    public static final String MDC_TENANT_ID = "tenant_id";
    public static final String MDC_PLUGIN_KEY = "plugin_key";
    public static final String MDC_QUERY_ID = "query_id";

    private static final Logger LOG = Logger.getLogger(RequestTraceFilter.class);
    private static final String PLUGIN_KEY_HEADER = "X-Plugin-Key";
    private static final String QUERY_ID_HEADER = "X-Query-Id";

    @Inject
    SecurityContextService securityContextService;

    @Inject
    TenantRequestContext tenantRequestContext;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        try {
            String traceId = currentTraceId();
            if (traceId != null) {
                MDC.put(MDC_TRACE_ID, traceId);
            }
            UUID tenantId = tenantRequestContext.getTenantId();
            if (tenantId == null) {
                tenantId = securityContextService.currentClaims().tenantId();
            }
            if (tenantId != null) {
                MDC.put(MDC_TENANT_ID, tenantId.toString());
            }
            String pluginKey = firstNonBlank(
                requestContext.getHeaderString(PLUGIN_KEY_HEADER),
                pluginKeyFromPath(requestContext.getUriInfo().getPath()));
            if (pluginKey != null) {
                MDC.put(MDC_PLUGIN_KEY, pluginKey);
            }
            String queryId = firstNonBlank(
                requestContext.getHeaderString(QUERY_ID_HEADER),
                requestContext.getUriInfo().getQueryParameters().getFirst("query_id"));
            if (queryId != null) {
                MDC.put(MDC_QUERY_ID, queryId);
            }
            annotateSpan(tenantId, pluginKey, queryId);
        } catch (RuntimeException e) {
            // Observability must never break a business request.
            LOG.debugf("Trace MDC setup skipped: %s", e.getMessage());
        }
    }

    /**
     * Copies the non-PII correlation fields onto the active OpenTelemetry span so
     * trace backends can filter by tenant/plugin/query without reading logs.
     */
    private void annotateSpan(UUID tenantId, String pluginKey, String queryId) {
        Span span = Span.current();
        if (!span.getSpanContext().isValid()) {
            return;
        }
        if (tenantId != null) {
            span.setAttribute(MDC_TENANT_ID, tenantId.toString());
        }
        if (pluginKey != null) {
            span.setAttribute(MDC_PLUGIN_KEY, pluginKey);
        }
        if (queryId != null) {
            span.setAttribute(MDC_QUERY_ID, queryId);
        }
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) {
        MDC.remove(MDC_TRACE_ID);
        MDC.remove(MDC_TENANT_ID);
        MDC.remove(MDC_PLUGIN_KEY);
        MDC.remove(MDC_QUERY_ID);
    }

    private String currentTraceId() {
        SpanContext spanContext = Span.current().getSpanContext();
        return spanContext.isValid() ? spanContext.getTraceId() : null;
    }

    private String pluginKeyFromPath(String path) {
        String normalized = path == null ? "" : path;
        int marker = normalized.indexOf("plugins/runtime/");
        if (marker < 0) {
            return null;
        }
        String remainder = normalized.substring(marker + "plugins/runtime/".length());
        int slash = remainder.indexOf('/');
        return slash > 0 ? remainder.substring(0, slash) : (remainder.isBlank() ? null : remainder);
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first.trim();
        }
        return second != null && !second.isBlank() ? second.trim() : null;
    }
}
