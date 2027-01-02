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

/** Accounting entity AccAuditAdjustments -> acc_audit_adjustments. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_audit_adjustments")
@RegisterEntity(
    entityName = "AccAuditAdjustments",
    moduleKey = "accounting",
    table = "acc_audit_adjustments",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccAuditAdjustmentsRepository",
    fields = {"id", "tenantId", "dossierId", "adjCode", "adjType", "linesJson", "totalAmount", "profitImpact", "reason", "status", "makerUserId", "checkerUserId", "isDemoData", "createdAt"}
)
public class AccAuditAdjustments {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "dossier_id")
    public UUID dossierId;
    @Column(name = "adj_code")
    public String adjCode;
    @Column(name = "adj_type")
    public String adjType;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "lines_json")
    public JsonNode linesJson;
    @Column(name = "total_amount")
    public BigDecimal totalAmount;
    @Column(name = "profit_impact")
    public BigDecimal profitImpact;
    @Column(name = "reason")
    public String reason;
    @Column(name = "status")
    public String status;
    @Column(name = "maker_user_id")
    public UUID makerUserId;
    @Column(name = "checker_user_id")
    public UUID checkerUserId;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccAuditAdjustments() {
    }
}
