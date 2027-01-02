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

/** Accounting entity AccIfrsAdjustments -> acc_ifrs_adjustments. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_ifrs_adjustments")
@RegisterEntity(
    entityName = "AccIfrsAdjustments",
    moduleKey = "accounting",
    table = "acc_ifrs_adjustments",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccIfrsAdjustmentsRepository",
    fields = {"id", "tenantId", "periodKey", "adjCode", "standardCode", "linesJson", "totalAmount", "description", "status", "createdBy", "approvedBy", "isDemoData", "createdAt"}
)
public class AccIfrsAdjustments {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "period_key")
    public String periodKey;
    @Column(name = "adj_code")
    public String adjCode;
    @Column(name = "standard_code")
    public String standardCode;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "lines_json")
    public JsonNode linesJson;
    @Column(name = "total_amount")
    public BigDecimal totalAmount;
    @Column(name = "description")
    public String description;
    @Column(name = "status")
    public String status;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "approved_by")
    public UUID approvedBy;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccIfrsAdjustments() {
    }
}
