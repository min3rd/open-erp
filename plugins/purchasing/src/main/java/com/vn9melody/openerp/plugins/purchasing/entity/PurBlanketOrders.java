package com.vn9melody.openerp.plugins.purchasing.entity;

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

/** Purchasing entity PurBlanketOrders -> pur_blanket_orders. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_blanket_orders")
@RegisterEntity(
    entityName = "PurBlanketOrders",
    moduleKey = "purchasing",
    table = "pur_blanket_orders",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurBlanketOrdersRepository",
    fields = {"id", "tenantId", "blanketCode", "supplierId", "capType", "maxAmount", "usedAmount", "validFrom", "validTo", "status", "threshold85Notified", "workflowInstanceId", "note", "isDemoData", "formId", "formVersion", "customFieldsData", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class PurBlanketOrders {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "blanket_code")
    public String blanketCode;
    @Column(name = "supplier_id")
    public UUID supplierId;
    @Column(name = "cap_type")
    public String capType;
    @Column(name = "max_amount")
    public BigDecimal maxAmount;
    @Column(name = "used_amount")
    public BigDecimal usedAmount;
    @Column(name = "valid_from")
    public LocalDate validFrom;
    @Column(name = "valid_to")
    public LocalDate validTo;
    @Column(name = "status")
    public String status;
    @Column(name = "threshold_85_notified")
    public Boolean threshold85Notified;
    @Column(name = "workflow_instance_id")
    public UUID workflowInstanceId;
    @Column(name = "note")
    public String note;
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

    public PurBlanketOrders() {
    }
}
