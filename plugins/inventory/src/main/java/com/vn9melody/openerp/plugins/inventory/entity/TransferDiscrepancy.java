package com.vn9melody.openerp.plugins.inventory.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.inventory.api.InventoryDiscrepancyResolution;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Sprint 13 entity: TransferDiscrepancy -> transfer_discrepancies. Registered in Entity Registry. */
@Entity
@Table(name = "transfer_discrepancies")
@RegisterEntity(
    entityName = "TransferDiscrepancy",
    pluginId = "inventory",
    table = "transfer_discrepancies",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.TransferDiscrepancyRepository",
    fields = {"tenantId", "voucherId", "lineId", "dispatchedQty", "receivedQty", "damagedQty", "discrepancyQty", "reasonCode", "resolutionStatus", "resolvedBy", "resolvedAt"}
)
public class TransferDiscrepancy {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "voucher_id")
    public UUID voucherId;

    @Column(name = "line_id")
    public UUID lineId;

    @Column(name = "dispatched_qty")
    public BigDecimal dispatchedQty;

    @Column(name = "received_qty")
    public BigDecimal receivedQty;

    @Column(name = "damaged_qty")
    public BigDecimal damagedQty;

    @Column(name = "discrepancy_qty")
    public BigDecimal discrepancyQty;

    @Column(name = "reason_code")
    public String reasonCode;

    @Enumerated(EnumType.STRING)
        @Column(name = "resolution_status")
    public InventoryDiscrepancyResolution resolutionStatus;

    @Column(name = "resolved_by")
    public UUID resolvedBy;

    @Column(name = "resolved_at")
    public Instant resolvedAt;

    public TransferDiscrepancy() {
    }
}
