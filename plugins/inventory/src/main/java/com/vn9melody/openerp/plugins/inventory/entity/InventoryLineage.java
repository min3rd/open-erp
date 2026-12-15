package com.vn9melody.openerp.plugins.inventory.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Sprint 13 entity: InventoryLineage -> inventory_lineage. Registered in Entity Registry. */
@Entity
@Table(name = "inventory_lineage")
@RegisterEntity(
    entityName = "InventoryLineage",
    pluginId = "inventory",
    table = "inventory_lineage",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.InventoryLineageRepository",
    fields = {"tenantId", "fromType", "fromId", "toType", "toId", "ledgerId", "voucherType", "createdAt"}
)
public class InventoryLineage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    public Long id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "from_type")
    public String fromType;

    @Column(name = "from_id")
    public UUID fromId;

    @Column(name = "to_type")
    public String toType;

    @Column(name = "to_id")
    public UUID toId;

    @Column(name = "ledger_id")
    public Long ledgerId;

    @Column(name = "voucher_type")
    public String voucherType;

    @Column(name = "created_at")
    public Instant createdAt;

    public InventoryLineage() {
    }
}
