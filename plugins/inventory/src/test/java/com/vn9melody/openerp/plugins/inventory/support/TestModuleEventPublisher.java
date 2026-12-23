package com.vn9melody.openerp.plugins.inventory.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventPublisher;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Status;
import jakarta.transaction.Synchronization;
import jakarta.transaction.TransactionSynchronizationRegistry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Test-only {@link ModuleEventPublisher} replacing the SDK no-op bean for the
 * inventory module tests. It mirrors Core's outbox semantics: payloads are
 * JSON-serialized (proving they are serializable and capturing the exact
 * persisted shape), duplicates by {@code (tenant, eventType, idempotencyKey)}
 * are skipped, and events only become visible after the caller's JTA
 * transaction commits (rolled-back events are discarded).
 */
@ApplicationScoped
public class TestModuleEventPublisher implements ModuleEventPublisher {

    private static final String RESOURCE_KEY = TestModuleEventPublisher.class.getName() + ".pending";
    private static final Object LOCK = new Object();
    private static final List<Event> COMMITTED = new ArrayList<>();
    private static final Set<String> COMMITTED_KEYS = new HashSet<>();
    private static final Set<String> PENDING_KEYS = new HashSet<>();

    public record Event(UUID tenantId, String eventType, String entity, String aggregateId,
                        Map<String, Object> payload, String idempotencyKey) {}

    private record Pending(Event event, String dedupeKey) {}

    @Inject ObjectMapper mapper;
    @Inject TransactionSynchronizationRegistry txSync;

    public static void reset() {
        synchronized (LOCK) {
            COMMITTED.clear();
            COMMITTED_KEYS.clear();
            PENDING_KEYS.clear();
        }
    }

    public static List<Event> events() {
        synchronized (LOCK) {
            return List.copyOf(COMMITTED);
        }
    }

    public static List<Event> events(String eventType) {
        synchronized (LOCK) {
            return COMMITTED.stream().filter(e -> eventType.equals(e.eventType())).toList();
        }
    }

    public static List<Event> events(UUID tenantId, String eventType) {
        synchronized (LOCK) {
            return COMMITTED.stream()
                .filter(e -> eventType.equals(e.eventType()) && tenantId.equals(e.tenantId()))
                .toList();
        }
    }

    @Override
    public boolean publish(String eventType, String entity, String aggregateId, Object payload,
                           String idempotencyKey) {
        return publish(TenantContextBridge.currentTenantId(), eventType, entity, aggregateId,
            payload, idempotencyKey);
    }

    @Override
    public boolean publish(UUID tenantId, String eventType, String entity, String aggregateId,
                           Object payload, String idempotencyKey) {
        Map<String, Object> snapshot = snapshot(payload);
        Event event = new Event(tenantId, eventType, entity, aggregateId, snapshot, idempotencyKey);
        String dedupeKey = idempotencyKey == null ? null
            : tenantId + "|" + eventType + "|" + idempotencyKey;
        List<Pending> pending = pendingForCurrentTx();
        synchronized (LOCK) {
            if (dedupeKey != null
                && (COMMITTED_KEYS.contains(dedupeKey) || PENDING_KEYS.contains(dedupeKey))) {
                return false;
            }
            if (dedupeKey != null) {
                PENDING_KEYS.add(dedupeKey);
            }
            if (pending == null) {
                if (dedupeKey != null) {
                    COMMITTED_KEYS.add(dedupeKey);
                }
                COMMITTED.add(event);
                return true;
            }
            pending.add(new Pending(event, dedupeKey));
            return true;
        }
    }

    private Map<String, Object> snapshot(Object payload) {
        if (payload == null) {
            return Map.of();
        }
        try {
            String json = mapper.writeValueAsString(payload);
            return mapper.readValue(json, new TypeReference<LinkedHashMap<String, Object>>() {});
        } catch (Exception e) {
            throw new IllegalStateException("Event payload is not JSON-serializable", e);
        }
    }

    private List<Pending> pendingForCurrentTx() {
        try {
            if (txSync == null) {
                return null;
            }
            int status = txSync.getTransactionStatus();
            if (status == Status.STATUS_NO_TRANSACTION || status == Status.STATUS_COMMITTED
                || status == Status.STATUS_ROLLEDBACK) {
                return null;
            }
            Object resource = txSync.getResource(RESOURCE_KEY);
            if (resource instanceof List<?>) {
                @SuppressWarnings("unchecked")
                List<Pending> existing = (List<Pending>) resource;
                return existing;
            }
            List<Pending> created = new ArrayList<>();
            txSync.putResource(RESOURCE_KEY, created);
            txSync.registerInterposedSynchronization(new Synchronization() {
                @Override
                public void beforeCompletion() {
                }

                @Override
                public void afterCompletion(int completionStatus) {
                    synchronized (LOCK) {
                        for (Pending p : created) {
                            if (p.dedupeKey() != null) {
                                PENDING_KEYS.remove(p.dedupeKey());
                            }
                        }
                        if (completionStatus == Status.STATUS_COMMITTED) {
                            for (Pending p : created) {
                                if (p.dedupeKey() != null) {
                                    COMMITTED_KEYS.add(p.dedupeKey());
                                }
                                COMMITTED.add(p.event());
                            }
                        }
                    }
                }
            });
            return created;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
