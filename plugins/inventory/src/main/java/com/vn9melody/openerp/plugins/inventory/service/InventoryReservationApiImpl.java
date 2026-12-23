package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationApi;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;
import java.util.UUID;

/**
 * In-process {@link InventoryReservationApi} facade (Sprint 14 /
 * ADR-S14-002 §2.2). Runs strictly inside the caller's JTA transaction
 * (MANDATORY) — no {@code InventoryTx.requiringNew()} / new transaction is
 * opened, so an insufficient-stock failure rolls back the whole caller
 * transaction (e.g. CRM sales-order confirmation).
 */
@ApplicationScoped
public class InventoryReservationApiImpl implements InventoryReservationApi {

    @Inject InventoryInProcessSupport support;
    @Inject ReservationService reservations;

    @Override
    @Transactional(TxType.MANDATORY)
    public ReservationResult reserve(ReserveRequest request) {
        support.requireActive();
        UUID tenantId = support.tenantId();
        UUID actorId = support.actorId();
        return TenantContextBridge.withTenant(tenantId,
            () -> reservations.reserveInCurrentTransaction(tenantId, actorId, request));
    }

    @Override
    @Transactional(TxType.MANDATORY)
    public ReleaseResult release(ReleaseRequest request) {
        support.requireActive();
        UUID tenantId = support.tenantId();
        UUID actorId = support.actorId();
        return TenantContextBridge.withTenant(tenantId,
            () -> reservations.releaseInCurrentTransaction(tenantId, actorId, request));
    }
}
