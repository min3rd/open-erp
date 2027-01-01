package com.vn9melody.openerp.plugins.inventory.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Sprint 13 entity: StockReservation -> stock_reservations. Registered in Entity Registry. */
@Entity
@Table(name = "stock_reservations")
@RegisterEntity(
    entityName = "StockReservation",
    moduleKey = "inventory",
    table = "stock_reservations",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.StockReservationRepository",
    fields = {"tenantId", "reservationNo", "warehouseId", "skuId", "lotId", "qtyRequested", "qtyReleased", "qtyConsumed", "referenceType", "referenceCode", "referenceId", "holdExpiresAt", "status", "idempotencyKey", "createdBy", "createdAt", "binAllocations"}
)
public class StockReservation {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "reservation_no")
    public String reservationNo;

    @Column(name = "warehouse_id")
    public UUID warehouseId;

    @Column(name = "sku_id")
    public UUID skuId;

    @Column(name = "lot_id")
    public UUID lotId;

    @Column(name = "qty_requested")
    public BigDecimal qtyRequested;

    @Column(name = "qty_released")
    public BigDecimal qtyReleased;

    @Column(name = "qty_consumed")
    public BigDecimal qtyConsumed;

    @Column(name = "reference_type")
    public String referenceType;

    @Column(name = "reference_code")
    public String referenceCode;

    @Column(name = "reference_id")
    public UUID referenceId;

    @Column(name = "hold_expires_at")
    public Instant holdExpiresAt;

    @Enumerated(EnumType.STRING)
        @Column(name = "status")
    public InventoryReservationStatus status;

    @Column(name = "idempotency_key")
    public String idempotencyKey;

    @Column(name = "created_by")
    public UUID createdBy;

    @Column(name = "created_at")
    public Instant createdAt;

    /**
     * ADR-S14-002 1.4 §2.2.1 (BUG-815/TASK-824): current bin allocation array
     * {@code [{bin_id, sku_id, lot_id, qty}]}; null for bin_mode=NONE and legacy rows.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "bin_allocations")
    public JsonNode binAllocations;

    public StockReservation() {
    }
}
