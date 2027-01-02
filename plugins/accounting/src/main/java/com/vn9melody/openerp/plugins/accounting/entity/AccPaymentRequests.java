package com.vn9melody.openerp.plugins.accounting.entity;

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

/** Accounting entity AccPaymentRequests -> acc_payment_requests. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_payment_requests")
@RegisterEntity(
    entityName = "AccPaymentRequests",
    moduleKey = "accounting",
    table = "acc_payment_requests",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccPaymentRequestsRepository",
    fields = {"id", "tenantId", "requestCode", "direction", "partnerType", "partnerId", "partnerName", "currencyCode", "fxRate", "totalAmount", "baseAmount", "isRelatedParty", "rptResolutionNo", "rptResolutionFileId", "status", "reason", "rejectReason", "requesterUserId", "approverUserId", "workflowInstanceId", "formId", "formVersion", "customFieldsData", "isDemoData", "createdAt", "updatedAt"}
)
public class AccPaymentRequests {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "request_code")
    public String requestCode;
    @Column(name = "direction")
    public String direction;
    @Column(name = "partner_type")
    public String partnerType;
    @Column(name = "partner_id")
    public UUID partnerId;
    @Column(name = "partner_name")
    public String partnerName;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "fx_rate")
    public BigDecimal fxRate;
    @Column(name = "total_amount")
    public BigDecimal totalAmount;
    @Column(name = "base_amount")
    public BigDecimal baseAmount;
    @Column(name = "is_related_party")
    public Boolean isRelatedParty;
    @Column(name = "rpt_resolution_no")
    public String rptResolutionNo;
    @Column(name = "rpt_resolution_file_id")
    public UUID rptResolutionFileId;
    @Column(name = "status")
    public String status;
    @Column(name = "reason")
    public String reason;
    @Column(name = "reject_reason")
    public String rejectReason;
    @Column(name = "requester_user_id")
    public UUID requesterUserId;
    @Column(name = "approver_user_id")
    public UUID approverUserId;
    @Column(name = "workflow_instance_id")
    public UUID workflowInstanceId;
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
    @Column(name = "updated_at")
    public Instant updatedAt;

    public AccPaymentRequests() {
    }
}
