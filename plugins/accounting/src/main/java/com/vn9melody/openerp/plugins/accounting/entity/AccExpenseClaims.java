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

/** Accounting entity AccExpenseClaims -> acc_expense_claims. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_expense_claims")
@RegisterEntity(
    entityName = "AccExpenseClaims",
    moduleKey = "accounting",
    table = "acc_expense_claims",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccExpenseClaimsRepository",
    fields = {"id", "tenantId", "claimCode", "employeeId", "employeeName", "requesterUserId", "approverUserId", "advanceId", "totalClaimed", "totalApproved", "diffAmount", "settlementMode", "status", "settlementDocId", "proofPhotoData", "signatureData", "formId", "formVersion", "customFieldsData", "isDemoData", "createdAt", "updatedAt"}
)
public class AccExpenseClaims {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "claim_code")
    public String claimCode;
    @Column(name = "employee_id")
    public UUID employeeId;
    @Column(name = "employee_name")
    public String employeeName;
    @Column(name = "requester_user_id")
    public UUID requesterUserId;
    @Column(name = "approver_user_id")
    public UUID approverUserId;
    @Column(name = "advance_id")
    public UUID advanceId;
    @Column(name = "total_claimed")
    public BigDecimal totalClaimed;
    @Column(name = "total_approved")
    public BigDecimal totalApproved;
    @Column(name = "diff_amount")
    public BigDecimal diffAmount;
    @Column(name = "settlement_mode")
    public String settlementMode;
    @Column(name = "status")
    public String status;
    @Column(name = "settlement_doc_id")
    public UUID settlementDocId;
    @Column(name = "proof_photo_data")
    public String proofPhotoData;
    @Column(name = "signature_data")
    public String signatureData;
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

    public AccExpenseClaims() {
    }
}
