package com.vn9melody.openerp.plugins.inventory.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Sprint 13 entity: QcInspection -> qc_inspections. Registered in Entity Registry. */
@Entity
@Table(name = "qc_inspections")
@RegisterEntity(
    entityName = "QcInspection",
    pluginId = "inventory",
    table = "qc_inspections",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.QcInspectionRepository",
    fields = {"tenantId", "voucherId", "lineId", "lotId", "inspectedQty", "passQty", "failQty", "result", "inspectorId", "attachments", "inspectedAt"}
)
public class QcInspection {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "voucher_id")
    public UUID voucherId;

    @Column(name = "line_id")
    public UUID lineId;

    @Column(name = "lot_id")
    public UUID lotId;

    @Column(name = "inspected_qty")
    public BigDecimal inspectedQty;

    @Column(name = "pass_qty")
    public BigDecimal passQty;

    @Column(name = "fail_qty")
    public BigDecimal failQty;

    @Column(name = "result")
    public String result;

    @Column(name = "inspector_id")
    public UUID inspectorId;

    @JdbcTypeCode(SqlTypes.JSON)
        @Column(name = "attachments")
    public JsonNode attachments;

    @Column(name = "inspected_at")
    public Instant inspectedAt;

    public QcInspection() {
    }
}
