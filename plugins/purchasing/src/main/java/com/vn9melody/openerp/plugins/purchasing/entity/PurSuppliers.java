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

/** Purchasing entity PurSuppliers -> pur_suppliers. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_suppliers")
@RegisterEntity(
    entityName = "PurSuppliers",
    moduleKey = "purchasing",
    table = "pur_suppliers",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurSuppliersRepository",
    fields = {"id", "tenantId", "supplierCode", "name", "taxCode", "taxCodeNormalized", "groupCode", "currencyCode", "paymentTermCode", "address", "lifecycleStatus", "paymentHoldPendingBank", "blacklistReason", "latestScore", "scoreGrade", "isDemoData", "formId", "formVersion", "customFieldsData", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class PurSuppliers {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "supplier_code")
    public String supplierCode;
    @Column(name = "name")
    public String name;
    @Column(name = "tax_code")
    public String taxCode;
    @Column(name = "tax_code_normalized")
    public String taxCodeNormalized;
    @Column(name = "group_code")
    public String groupCode;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "payment_term_code")
    public String paymentTermCode;
    @Column(name = "address")
    public String address;
    @Column(name = "lifecycle_status")
    public String lifecycleStatus;
    @Column(name = "payment_hold_pending_bank")
    public Boolean paymentHoldPendingBank;
    @Column(name = "blacklist_reason")
    public String blacklistReason;
    @Column(name = "latest_score")
    public BigDecimal latestScore;
    @Column(name = "score_grade")
    public String scoreGrade;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "form_id")
    public UUID formId;
    @Column(name = "form_version")
    public Integer formVersion;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public PurSuppliers() {
    }
}
