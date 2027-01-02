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

/** Accounting entity AccFsDossiers -> acc_fs_dossiers. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_fs_dossiers")
@RegisterEntity(
    entityName = "AccFsDossiers",
    moduleKey = "accounting",
    table = "acc_fs_dossiers",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccFsDossiersRepository",
    fields = {"id", "tenantId", "dossierCode", "periodType", "periodKey", "status", "reclassifyShortLong", "b01Json", "b02Json", "b03DirectJson", "b03IndirectJson", "balanceDiff", "cfDiff", "preAuditSnapshot", "approvalsJson", "isDemoData", "createdAt", "updatedAt"}
)
public class AccFsDossiers {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "dossier_code")
    public String dossierCode;
    @Column(name = "period_type")
    public String periodType;
    @Column(name = "period_key")
    public String periodKey;
    @Column(name = "status")
    public String status;
    @Column(name = "reclassify_short_long")
    public Boolean reclassifyShortLong;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "b01_json")
    public JsonNode b01Json;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "b02_json")
    public JsonNode b02Json;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "b03_direct_json")
    public JsonNode b03DirectJson;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "b03_indirect_json")
    public JsonNode b03IndirectJson;
    @Column(name = "balance_diff")
    public BigDecimal balanceDiff;
    @Column(name = "cf_diff")
    public BigDecimal cfDiff;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "pre_audit_snapshot")
    public JsonNode preAuditSnapshot;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "approvals_json")
    public JsonNode approvalsJson;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public AccFsDossiers() {
    }
}
