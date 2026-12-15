package com.vn9melody.openerp.core.observability;

import com.vn9melody.openerp.core.datasource.RoutingDecision;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.UUID;
import org.jboss.logging.Logger;
import org.jboss.logging.MDC;

/**
 * Audits every read-routing decision as {@code DB_READ_ROUTE_DECISION}
 * (ADR-S21-004 §7.1.1, DES-DB §17.2, REV-S21-003 §6) and exposes Prometheus
 * counters for alerting.
 *
 * <p>Only non-PII correlation fields are emitted: tenant/plugin/trace from the
 * validated request context plus decision/code/route/lag metadata. No record,
 * email, token or credential material is logged.</p>
 */
@ApplicationScoped
public class DbReadRouteDecisionAuditor {

    private static final Logger LOG = Logger.getLogger(DbReadRouteDecisionAuditor.class);
    public static final String ACTION = "DB_READ_ROUTE_DECISION";
    public static final String METRIC = "openerp.plugin_db.read_route_decision_total";

    @Inject
    MeterRegistry meterRegistry;

    public void record(RoutingDecision decision, UUID tenantId, UUID userId, String pluginKey, String queryId) {
        if (decision == null) {
            return;
        }
        Object traceValue = MDC.get(RequestTraceFilter.MDC_TRACE_ID);
        String traceId = traceValue == null ? null : String.valueOf(traceValue);
        String code = decision.code() == null ? "NONE" : decision.code().code();
        try {
            LOG.infof(
                "action=%s tenant=%s plugin=%s trace=%s query=%s decision=%s code=%s route=%s lag_ms=%s lag_state=%s lag_source=%s reason=%s",
                ACTION,
                tenantId == null ? "-" : tenantId,
                pluginKey == null || pluginKey.isBlank() ? "-" : pluginKey,
                traceId == null || traceId.isBlank() ? "-" : traceId,
                queryId == null || queryId.isBlank() ? "-" : queryId,
                decision.decision(), code, decision.datasource().name(),
                decision.lagMs() == null ? "-" : decision.lagMs(),
                decision.lagState() == null ? "-" : decision.lagState(),
                decision.lagSource() == null ? "-" : decision.lagSource(),
                decision.reason() == null ? "-" : decision.reason());

            Counter.builder(METRIC)
                .tag("decision", decision.decision())
                .tag("code", code)
                .tag("route", decision.datasource().name())
                .register(meterRegistry)
                .increment();
        } catch (RuntimeException e) {
            // Observability must never break a business request.
            LOG.debugf("Route decision audit skipped: %s", e.getMessage());
        }
    }
}
