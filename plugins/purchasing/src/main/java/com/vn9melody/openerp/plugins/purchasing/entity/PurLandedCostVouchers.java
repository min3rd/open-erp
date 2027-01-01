package com.vn9melody.openerp.plugins.purchasing.entity;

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

/** Purchasing entity PurLandedCostVouchers -> pur_landed_cost_vouchers. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_landed_cost_vouchers")
@RegisterEntity(
    entityName = "PurLandedCostVouchers",
    moduleKey = "purchasing",
    table = "pur_landed_cost_vouchers",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurLandedCostVouchersRepository",
    fields = {"id", "tenantId", "lcvCode", "allocationMethod", "totalChargeAmount", "chargesJson", "status", "postedAt", "postedBy", "note", "isDemoData", "createdBy", "createdAt", "updatedAt"}
)
public class PurLandedCostVouchers {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "lcv_code")
    public String lcvCode;
    @Column(name = "allocation_method")
    public String allocationMethod;
    @Column(name = "total_charge_amount")
    public BigDecimal totalChargeAmount;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "charges_json")
    public JsonNode chargesJson;
    @Column(name = "status")
    public String status;
    @Column(name = "posted_at")
    public Instant postedAt;
    @Column(name = "posted_by")
    public UUID postedBy;
    @Column(name = "note")
    public String note;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public PurLandedCostVouchers() {
    }
}
