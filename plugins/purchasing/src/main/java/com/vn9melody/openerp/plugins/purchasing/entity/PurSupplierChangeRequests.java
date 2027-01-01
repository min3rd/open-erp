package com.vn9melody.openerp.plugins.purchasing.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Purchasing entity PurSupplierChangeRequests -> pur_supplier_change_requests. Registered in Entity Registry (moduleKey="purchasing"). */
@Entity
@Table(name = "pur_supplier_change_requests")
@RegisterEntity(
    entityName = "PurSupplierChangeRequests",
    moduleKey = "purchasing",
    table = "pur_supplier_change_requests",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.purchasing.repository.PurSupplierChangeRequestsRepository",
    fields = {"id", "tenantId", "supplierId", "changeType", "beforeSnapshot", "proposedSnapshot", "reason", "attachmentFileIds", "status", "makerUserId", "checkerUserId", "decisionComment", "decidedAt", "workflowInstanceId", "isDemoData", "createdAt", "updatedAt"}
)
public class PurSupplierChangeRequests {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "supplier_id")
    public UUID supplierId;
    @Column(name = "change_type")
    public String changeType;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "before_snapshot")
    public JsonNode beforeSnapshot;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "proposed_snapshot")
    public JsonNode proposedSnapshot;
    @Column(name = "reason")
    public String reason;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "attachment_file_ids")
    public JsonNode attachmentFileIds;
    @Column(name = "status")
    public String status;
    @Column(name = "maker_user_id")
    public UUID makerUserId;
    @Column(name = "checker_user_id")
    public UUID checkerUserId;
    @Column(name = "decision_comment")
    public String decisionComment;
    @Column(name = "decided_at")
    public Instant decidedAt;
    @Column(name = "workflow_instance_id")
    public UUID workflowInstanceId;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public PurSupplierChangeRequests() {
    }
}
