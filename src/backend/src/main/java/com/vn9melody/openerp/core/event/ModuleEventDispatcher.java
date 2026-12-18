package com.vn9melody.openerp.core.event;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.module.ModuleKey;
import com.vn9melody.openerp.core.module.ModuleRegistry;
import com.vn9melody.openerp.core.module.TenantModuleService;
import com.vn9melody.openerp.core.security.TenantGucTransaction;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.plugin.sdk.event.ModuleDomainEvent;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventHandler;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * In-process dispatcher for {@code module_outbox_events} (Sprint 22 /
 * ADR-S22-002 §2.5.1, §2.8; DES-ARCH-S22-001 §4).
 *
 * <p>{@link #drainOnce()} scans tenants with due {@code PENDING} rows, loads
 * them inside a tenant GUC transaction ({@link TenantGucTransaction} +
 * {@link TenantJpaContext#withTenant}), invokes every CDI
 * {@link ModuleEventHandler} that supports the event and records the outcome:</p>
 * <ul>
 *   <li>all supporting handlers succeed → {@code DELIVERED} + {@code processed_at};</li>
 *   <li>source or all target modules are disabled for the tenant → {@code SKIPPED};</li>
 *   <li>no handler supports the event type → {@code SKIPPED} ({@code NO_HANDLER});</li>
 *   <li>handler throws → {@code attempts + 1}, exponential backoff on
 *       {@code available_at}, {@code FAILED} + {@code last_error_code} past
 *       {@code max-attempts}.</li>
 * </ul>
 * <p>Logs carry event type, event id, tenant id and error code only; payloads
 * may contain PII and are never logged.</p>
 */
@ApplicationScoped
public class ModuleEventDispatcher {

    private static final Logger LOG = Logger.getLogger(ModuleEventDispatcher.class);

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_DELIVERED = "DELIVERED";
    public static final String STATUS_FAILED = "FAILED";
    public static final String STATUS_SKIPPED = "SKIPPED";
    public static final String CODE_NO_HANDLER = "NO_HANDLER";
    public static final String CODE_SOURCE_MODULE_DISABLED = "SOURCE_MODULE_DISABLED";
    public static final String CODE_TARGET_MODULE_DISABLED = "TARGET_MODULE_DISABLED";
    public static final String CODE_HANDLER_ERROR = "HANDLER_ERROR";

    @Inject
    EntityManager entityManager;

    @Inject
    TenantContext tenantContext;

    @Inject
    TenantGucTransaction tenantGucTransaction;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    Instance<ModuleEventHandler> handlers;

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    ModuleRegistry moduleRegistry;

    @ConfigProperty(name = "openerp.module-events.enabled", defaultValue = "true")
    boolean enabled;

    @ConfigProperty(name = "openerp.module-events.batch-size", defaultValue = "50")
    int batchSize;

    @ConfigProperty(name = "openerp.module-events.max-attempts", defaultValue = "8")
    int maxAttempts;

    @ConfigProperty(name = "openerp.module-events.base-backoff-seconds", defaultValue = "5")
    long baseBackoffSeconds;

    @ConfigProperty(name = "openerp.module-events.max-backoff-seconds", defaultValue = "300")
    long maxBackoffSeconds;

    private enum OutcomeKind { DELIVERED, SKIPPED }

    private record Outcome(OutcomeKind kind, String code) {
        static Outcome delivered() {
            return new Outcome(OutcomeKind.DELIVERED, null);
        }

        static Outcome skipped(String code) {
            return new Outcome(OutcomeKind.SKIPPED, code);
        }
    }

    /**
     * Drains one batch of due events across all tenants and returns the number
     * of events that reached a terminal state (DELIVERED/SKIPPED) or failed an
     * attempt.
     */
    public int drainOnce() {
        if (!enabled) {
            return 0;
        }
        int processed = 0;
        for (UUID tenantId : candidateTenants()) {
            for (ModuleDomainEvent event : loadDue(tenantId)) {
                if (processEvent(event)) {
                    processed++;
                }
            }
        }
        return processed;
    }

    private List<UUID> candidateTenants() {
        try {
            return TenantJpaContext.withPlatformContext(() -> QuarkusTransaction.requiringNew().call(() -> {
                @SuppressWarnings("unchecked")
                List<UUID> ids = entityManager.createQuery("SELECT t.id FROM Tenant t ORDER BY t.id")
                        .getResultList();
                return List.copyOf(ids);
            }));
        } catch (RuntimeException e) {
            LOG.warnf("Module event dispatcher could not list tenants: %s", e.getClass().getSimpleName());
            return List.of();
        }
    }

    private List<ModuleDomainEvent> loadDue(UUID tenantId) {
        return TenantJpaContext.withTenant(tenantId, () -> {
            try {
                return tenantGucTransaction.execute(tenantId, () -> {
                    List<ModuleOutboxEvent> rows = entityManager.createQuery("""
                            SELECT e FROM ModuleOutboxEvent e
                             WHERE e.tenantId = :tenantId
                               AND e.status = 'PENDING'
                               AND e.availableAt <= :now
                             ORDER BY e.availableAt ASC, e.createdAt ASC
                            """, ModuleOutboxEvent.class)
                            .setParameter("tenantId", tenantId)
                            .setParameter("now", Instant.now())
                            .setMaxResults(Math.max(1, batchSize))
                            .getResultList();
                    List<ModuleDomainEvent> events = new ArrayList<>(rows.size());
                    for (ModuleOutboxEvent row : rows) {
                        events.add(toDomainEvent(row));
                    }
                    return events;
                });
            } catch (RuntimeException e) {
                LOG.warnf("Module event dispatcher could not read outbox for tenant=%s reason=%s",
                        tenantId, e.getClass().getSimpleName());
                return List.of();
            } catch (Exception e) {
                LOG.warnf("Module event dispatcher could not read outbox for tenant=%s reason=%s",
                        tenantId, e.getClass().getSimpleName());
                return List.of();
            }
        });
    }

    private ModuleDomainEvent toDomainEvent(ModuleOutboxEvent row) {
        return new ModuleDomainEvent(row.id, row.tenantId, row.eventId, row.eventType,
                row.sourceModule, row.aggregateType, row.aggregateId, parsePayload(row.payload),
                row.attempts);
    }

    private Map<String, Object> parsePayload(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            LOG.warnf("Module event payload could not be parsed; delivering empty map");
            return Map.of();
        }
    }

    private boolean processEvent(ModuleDomainEvent event) {
        List<ModuleEventHandler> matching = new ArrayList<>();
        if (handlers != null) {
            for (ModuleEventHandler handler : handlers) {
                if (handler.supports(event)) {
                    matching.add(handler);
                }
            }
        }
        if (matching.isEmpty()) {
            recordTerminal(event, STATUS_SKIPPED, CODE_NO_HANDLER, null);
            return true;
        }
        Outcome outcome;
        try {
            outcome = deliverInTenant(event, matching);
        } catch (RuntimeException e) {
            String code = errorCode(e);
            LOG.warnf("Module event handler failed event_type=%s event_id=%s tenant=%s code=%s attempts=%s",
                    event.eventType(), event.eventId(), event.tenantId(), code, event.attempts() + 1);
            recordFailure(event, code);
            return true;
        }
        if (outcome.kind() == OutcomeKind.DELIVERED) {
            recordTerminal(event, STATUS_DELIVERED, null, Instant.now());
            LOG.debugf("Module event delivered event_type=%s event_id=%s tenant=%s",
                    event.eventType(), event.eventId(), event.tenantId());
        } else {
            recordTerminal(event, STATUS_SKIPPED, outcome.code(), Instant.now());
            LOG.debugf("Module event skipped event_type=%s event_id=%s tenant=%s code=%s",
                    event.eventType(), event.eventId(), event.tenantId(), outcome.code());
        }
        return true;
    }

    private Outcome deliverInTenant(ModuleDomainEvent event, List<ModuleEventHandler> matching) {
        UUID tenantId = event.tenantId();
        return TenantJpaContext.withTenant(tenantId, () -> {
            try {
                return tenantGucTransaction.execute(tenantId, () -> {
                    // Handlers are module services that read the SDK TenantContext
                    // (HTTP filter is not on the dispatcher path): bind the event's
                    // tenant before invoking them.
                    tenantContext.set(tenantId, null, Set.of(), Set.of(), Set.of(), Set.of(), false);
                    tenantContext.setPublic(false);
                    tenantContext.setServiceToken(null);
                    if (!isModuleEnabled(tenantId, event.sourceModule())) {
                        return Outcome.skipped(CODE_SOURCE_MODULE_DISABLED);
                    }
                    List<ModuleEventHandler> active = new ArrayList<>();
                    for (ModuleEventHandler handler : matching) {
                        Optional<ModuleKey> target = moduleForHandler(handler);
                        if (target.isEmpty() || isModuleEnabled(tenantId, target.get().value())) {
                            active.add(handler);
                        }
                    }
                    if (active.isEmpty()) {
                        return Outcome.skipped(CODE_TARGET_MODULE_DISABLED);
                    }
                    for (ModuleEventHandler handler : active) {
                        handler.handle(event);
                    }
                    return Outcome.delivered();
                });
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException("Module event delivery failed", e);
            }
        });
    }

    /** Core/handler modules (no owning module key) are always considered enabled. */
    private boolean isModuleEnabled(UUID tenantId, String moduleKey) {
        if (moduleKey == null || moduleKey.isBlank() || "core".equals(moduleKey)) {
            return true;
        }
        Optional<ModuleKey> key = ModuleKey.fromString(moduleKey);
        if (key.isEmpty()) {
            return true;
        }
        return tenantModuleService.isEnabledInCurrentTransaction(tenantId, key.get());
    }

    private Optional<ModuleKey> moduleForHandler(ModuleEventHandler handler) {
        Class<?> type = handler.getClass();
        String name = type.getName();
        int proxy = name.indexOf("_ClientProxy");
        if (proxy > 0) {
            name = name.substring(0, proxy);
        }
        String packageName = name.contains(".") ? name.substring(0, name.lastIndexOf('.')) : name;
        return moduleRegistry.moduleForPackage(packageName);
    }

    private void recordTerminal(ModuleDomainEvent event, String status, String errorCode,
                                Instant processedAt) {
        Instant effective = processedAt != null ? processedAt : Instant.now();
        updateRow(event, status, event.attempts(), effective, errorCode, processedAt);
    }

    private void recordFailure(ModuleDomainEvent event, String errorCode) {
        int attempts = event.attempts() + 1;
        Instant now = Instant.now();
        if (attempts >= Math.max(1, maxAttempts)) {
            updateRow(event, STATUS_FAILED, attempts, now, errorCode, now);
            return;
        }
        long delay = backoffSeconds(attempts);
        updateRow(event, STATUS_PENDING, attempts, now.plus(Duration.ofSeconds(delay)),
                errorCode, null);
    }

    private long backoffSeconds(int attempts) {
        long base = Math.max(1L, baseBackoffSeconds);
        long max = Math.max(base, maxBackoffSeconds);
        int exponent = Math.max(0, attempts - 1);
        long multiplier = exponent >= 30 ? Long.MAX_VALUE : (1L << exponent);
        long computed;
        if (multiplier == Long.MAX_VALUE || base > max / multiplier) {
            computed = max;
        } else {
            computed = base * multiplier;
        }
        return Math.min(max, Math.max(base, computed));
    }

    private void updateRow(ModuleDomainEvent event, String status, int attempts,
                           Instant availableAt, String errorCode, Instant processedAt) {
        UUID tenantId = event.tenantId();
        TenantJpaContext.withTenant(tenantId, () -> {
            try {
                tenantGucTransaction.execute(tenantId, () -> {
                    ModuleOutboxEvent row = entityManager.find(ModuleOutboxEvent.class, event.id());
                    if (row == null || !STATUS_PENDING.equals(row.status)) {
                        return null;
                    }
                    row.status = status;
                    row.attempts = attempts;
                    row.availableAt = availableAt;
                    row.lastErrorCode = errorCode;
                    row.processedAt = processedAt;
                    entityManager.flush();
                    return null;
                });
            } catch (RuntimeException e) {
                LOG.warnf("Module event status update failed event_id=%s tenant=%s reason=%s",
                        event.eventId(), tenantId, e.getClass().getSimpleName());
            } catch (Exception e) {
                LOG.warnf("Module event status update failed event_id=%s tenant=%s reason=%s",
                        event.eventId(), tenantId, e.getClass().getSimpleName());
            }
            return null;
        });
    }

    private static String errorCode(RuntimeException e) {
        if (e instanceof ApiException api && api.getCode() != null && !api.getCode().isBlank()) {
            return truncate(api.getCode());
        }
        if (e instanceof com.vn9melody.openerp.plugin.sdk.api.ApiException sdk
                && sdk.getCode() != null && !sdk.getCode().isBlank()) {
            return truncate(sdk.getCode());
        }
        String simple = e.getClass().getSimpleName();
        String normalized = simple == null || simple.isBlank()
                ? CODE_HANDLER_ERROR
                : simple.replaceAll("[^A-Za-z0-9_]", "_").toUpperCase(Locale.ROOT);
        return truncate(normalized);
    }

    private static String truncate(String value) {
        return value.length() > 100 ? value.substring(0, 100) : value;
    }

    /** Distinct event types in a loaded batch (diagnostics/tests). */
    public Set<String> loadedEventTypes(List<ModuleDomainEvent> events) {
        Set<String> types = new LinkedHashSet<>();
        for (ModuleDomainEvent event : events) {
            types.add(event.eventType());
        }
        return types;
    }
}
