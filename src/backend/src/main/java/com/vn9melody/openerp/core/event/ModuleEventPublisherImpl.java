package com.vn9melody.openerp.core.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.module.ModuleKey;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.plugin.sdk.event.ModuleEventPublisher;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Core implementation of the SDK {@link ModuleEventPublisher} (Sprint 22 /
 * ADR-S22-002 §2.5.1, DES-ARCH-S22-001 §4): writes one row into
 * {@code module_outbox_events} inside the caller's transaction. No broker hop;
 * the in-process {@link ModuleEventDispatcher}/{@link ModuleEventRelayJob}
 * delivers the event to module {@code ModuleEventHandler} beans.
 *
 * <p>Publishing is best-effort: failures are logged as codes without payload
 * and never propagate into the business action. The transaction-local tenant
 * GUC is applied before the insert so FORCE RLS's WITH CHECK is satisfied even
 * when the caller opened its own transaction (e.g. module-level tx helpers).</p>
 */
@ApplicationScoped
public class ModuleEventPublisherImpl implements ModuleEventPublisher {

    private static final Logger LOG = Logger.getLogger(ModuleEventPublisherImpl.class);

    @Inject
    EntityManager entityManager;

    @Inject
    ObjectMapper objectMapper;

    @Inject
    TenantContext tenantContext;

    @Override
    public boolean publish(String eventType, String entity, String aggregateId, Object payload,
                           String idempotencyKey) {
        return publish(null, eventType, entity, aggregateId, payload, idempotencyKey);
    }

    @Override
    @Transactional
    public boolean publish(UUID explicitTenantId, String eventType, String entity, String aggregateId,
                           Object payload, String idempotencyKey) {
        if (eventType == null || eventType.isBlank()) {
            return false;
        }
        UUID tenantId = resolveTenant(explicitTenantId);
        if (tenantId == null) {
            LOG.warnf("Module event skipped (no tenant context): type=%s", eventType);
            return false;
        }
        UUID eventId = eventIdFor(eventType, idempotencyKey);
        String jsonPayload;
        try {
            jsonPayload = payload == null ? "{}" : objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            LOG.warnf("Module event skipped (payload serialization failed): type=%s", eventType);
            return false;
        }
        try {
            applyTenantGuc(tenantId);
            int inserted = entityManager.createNativeQuery("""
                    INSERT INTO public.module_outbox_events
                        (tenant_id, event_id, event_type, source_module, aggregate_type, aggregate_id,
                         payload, status, attempts, available_at, created_at)
                    VALUES (?1, ?2, ?3, ?4, ?5, ?6, CAST(?7 AS jsonb), 'PENDING', 0, NOW(), NOW())
                    ON CONFLICT (tenant_id, event_id) DO NOTHING
                    """)
                    .setParameter(1, tenantId)
                    .setParameter(2, eventId)
                    .setParameter(3, eventType)
                    .setParameter(4, sourceModule(eventType))
                    .setParameter(5, entity)
                    .setParameter(6, aggregateId)
                    .setParameter(7, jsonPayload)
                    .executeUpdate();
            if (inserted == 0) {
                LOG.debugf("Module event duplicate skipped: type=%s event_id=%s", eventType, eventId);
                return false;
            }
            LOG.debugf("Module event accepted: type=%s event_id=%s", eventType, eventId);
            return true;
        } catch (RuntimeException e) {
            LOG.warnf("Module event publish failed: type=%s event_id=%s reason=%s",
                    eventType, eventId, e.getClass().getSimpleName());
            return false;
        }
    }

    private UUID resolveTenant(UUID explicitTenantId) {
        if (explicitTenantId != null) {
            return explicitTenantId;
        }
        try {
            if (tenantContext != null) {
                UUID contextTenant = tenantContext.tenantId();
                if (contextTenant != null) {
                    return contextTenant;
                }
            }
        } catch (RuntimeException ignored) {
            // No active request context (background/job call path).
        }
        return TenantJpaContext.currentTenantId();
    }

    private void applyTenantGuc(UUID tenantId) {
        entityManager.createNativeQuery(
                "SELECT set_config('app.current_tenant_id', ?1, true), "
                    + "set_config('app.tenant_id', ?1, true)")
            .setParameter(1, tenantId.toString())
            .getSingleResult();
    }

    private UUID eventIdFor(String eventType, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return UUID.randomUUID();
        }
        String trimmed = idempotencyKey.trim();
        try {
            return UUID.fromString(trimmed);
        } catch (IllegalArgumentException e) {
            return UUID.nameUUIDFromBytes((eventType + ":" + trimmed).getBytes(StandardCharsets.UTF_8));
        }
    }

    /**
     * Derives the owning module key from the event-type prefix. Legacy
     * {@code doctpl.*} events (document-template output/email lifecycle) use a
     * short prefix that does not match {@link ModuleKey#DOCUMENT_TEMPLATE}
     * ({@code document-template}), so they are mapped explicitly; every other
     * event keeps the canonical {@code <module-key>.*} convention and events
     * outside any module fall back to {@code core}.
     */
    private String sourceModule(String eventType) {
        if (eventType.startsWith("doctpl.")) {
            return ModuleKey.DOCUMENT_TEMPLATE.value();
        }
        for (ModuleKey key : ModuleKey.values()) {
            if (eventType.startsWith(key.value() + ".")) {
                return key.value();
            }
        }
        return "core";
    }
}
