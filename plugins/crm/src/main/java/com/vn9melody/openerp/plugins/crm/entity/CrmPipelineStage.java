package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.PipelineStageType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Boolean;
import java.lang.Integer;
import java.lang.String;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmPipelineStage -> crm_pipeline_stages. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_pipeline_stages")
@RegisterEntity(
    entityName = "CrmPipelineStage",
    moduleKey = "crm",
    table = "crm_pipeline_stages",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmPipelineStageRepository",
    fields = {"id", "tenantId", "pipelineId", "code", "name", "sortOrder", "winProbability", "stageType", "guardrails", "isActive", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmPipelineStage {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "pipeline_id")
    public UUID pipelineId;
    @Column(name = "code")
    public String code;
    @Column(name = "name")
    public String name;
    @Column(name = "sort_order")
    public Integer sortOrder;
    @Column(name = "win_probability")
    public BigDecimal winProbability;
    @Enumerated(EnumType.STRING)
    @Column(name = "stage_type")
    public PipelineStageType stageType;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "guardrails")
    public JsonNode guardrails;
    @Column(name = "is_active")
    public Boolean isActive;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmPipelineStage() {
    }
}
