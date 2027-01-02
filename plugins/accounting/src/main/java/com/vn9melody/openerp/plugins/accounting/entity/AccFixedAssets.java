package com.vn9melody.openerp.plugins.accounting.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Accounting entity AccFixedAssets -> acc_fixed_assets. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_fixed_assets")
@RegisterEntity(
    entityName = "AccFixedAssets",
    moduleKey = "accounting",
    table = "acc_fixed_assets",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccFixedAssetsRepository",
    fields = {"id", "tenantId", "assetCode", "name", "assetType", "vendorBillId", "originalCost", "salvageValue", "accumulatedDepr", "usefulLifeMonths", "startDate", "departmentId", "costAccountCode", "deprAccountCode", "status", "formId", "formVersion", "customFieldsData", "isDemoData", "createdAt"}
)
public class AccFixedAssets {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "asset_code")
    public String assetCode;
    @Column(name = "name")
    public String name;
    @Column(name = "asset_type")
    public String assetType;
    @Column(name = "vendor_bill_id")
    public UUID vendorBillId;
    @Column(name = "original_cost")
    public BigDecimal originalCost;
    @Column(name = "salvage_value")
    public BigDecimal salvageValue;
    @Column(name = "accumulated_depr")
    public BigDecimal accumulatedDepr;
    @Column(name = "useful_life_months")
    public Integer usefulLifeMonths;
    @Column(name = "start_date")
    public LocalDate startDate;
    @Column(name = "department_id")
    public UUID departmentId;
    @Column(name = "cost_account_code")
    public String costAccountCode;
    @Column(name = "depr_account_code")
    public String deprAccountCode;
    @Column(name = "status")
    public String status;
    @Column(name = "form_id")
    public UUID formId;
    @Column(name = "form_version")
    public Integer formVersion;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccFixedAssets() {
    }
}
