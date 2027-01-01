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

/** Purchasing entity PurPoRevisions -> pur_po_revisions. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_po_revisions")
@RegisterEntity(
    entityName = "PurPoRevisions",
    moduleKey = "purchasing",
    table = "pur_po_revisions",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurPoRevisionsRepository",
    fields = {"id", "tenantId", "poId", "revisionNo", "changeReason", "beforeSnapshot", "afterSnapshot", "deltaAmount", "requiresReapproval", "isDemoData", "changedBy", "createdAt"}
)
public class PurPoRevisions {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "po_id")
    public UUID poId;
    @Column(name = "revision_no")
    public Integer revisionNo;
    @Column(name = "change_reason")
    public String changeReason;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "before_snapshot")
    public JsonNode beforeSnapshot;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "after_snapshot")
    public JsonNode afterSnapshot;
    @Column(name = "delta_amount")
    public BigDecimal deltaAmount;
    @Column(name = "requires_reapproval")
    public Boolean requiresReapproval;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "changed_by")
    public UUID changedBy;
    @Column(name = "created_at")
    public Instant createdAt;

    public PurPoRevisions() {
    }
}
