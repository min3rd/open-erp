package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

/** CRM entity CrmTenantSettings -> crm_tenant_settings. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_tenant_settings")
@RegisterEntity(
    entityName = "CrmTenantSettings",
    moduleKey = "crm",
    table = "crm_tenant_settings",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmTenantSettingsRepository",
    fields = {"id", "tenantId", "leadLayerEnabled", "discountApprovalThresholdPct", "discountApprovalThresholdAmount", "preorderBackorderEnabled", "csatEnabled", "creditOverrideEnabled", "leadSlaHours", "slaWorkHours", "workflowDefinitionMap", "currencyCode", "timezone", "settingsVersion", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmTenantSettings {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "lead_layer_enabled")
    public Boolean leadLayerEnabled;
    @Column(name = "discount_approval_threshold_pct")
    public BigDecimal discountApprovalThresholdPct;
    @Column(name = "discount_approval_threshold_amount")
    public BigDecimal discountApprovalThresholdAmount;
    @Column(name = "preorder_backorder_enabled")
    public Boolean preorderBackorderEnabled;
    @Column(name = "csat_enabled")
    public Boolean csatEnabled;
    @Column(name = "credit_override_enabled")
    public Boolean creditOverrideEnabled;
    @Column(name = "lead_sla_hours")
    public Integer leadSlaHours;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "sla_work_hours")
    public JsonNode slaWorkHours;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "workflow_definition_map")
    public JsonNode workflowDefinitionMap;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "timezone")
    public String timezone;
    @Column(name = "settings_version")
    public Integer settingsVersion;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmTenantSettings() {
    }
}
