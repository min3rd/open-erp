package com.vn9melody.openerp.plugins.purchasing.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Purchasing entity PurPoDeliverySchedules -> pur_po_delivery_schedules. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_po_delivery_schedules")
@RegisterEntity(
    entityName = "PurPoDeliverySchedules",
    moduleKey = "purchasing",
    table = "pur_po_delivery_schedules",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurPoDeliverySchedulesRepository",
    fields = {"id", "tenantId", "poId", "poLineId", "batchNo", "expectedDate", "scheduledQty", "receivedQty", "note", "isDemoData"}
)
public class PurPoDeliverySchedules {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "po_id")
    public UUID poId;
    @Column(name = "po_line_id")
    public UUID poLineId;
    @Column(name = "batch_no")
    public Integer batchNo;
    @Column(name = "expected_date")
    public LocalDate expectedDate;
    @Column(name = "scheduled_qty")
    public BigDecimal scheduledQty;
    @Column(name = "received_qty")
    public BigDecimal receivedQty;
    @Column(name = "note")
    public String note;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;

    public PurPoDeliverySchedules() {
    }
}
