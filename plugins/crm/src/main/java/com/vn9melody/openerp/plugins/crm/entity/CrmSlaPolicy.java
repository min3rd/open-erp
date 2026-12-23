package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.TicketPriority;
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

/** CRM entity CrmSlaPolicy -> crm_sla_policies. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_sla_policies")
@RegisterEntity(
    entityName = "CrmSlaPolicy",
    moduleKey = "crm",
    table = "crm_sla_policies",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmSlaPolicyRepository",
    fields = {"id", "tenantId", "code", "name", "priority", "firstResponseHours", "resolutionHours", "workHours", "pauseOnWaitingCustomer", "warningPct", "escalationUserIds", "isActive", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmSlaPolicy {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "code")
    public String code;
    @Column(name = "name")
    public String name;
    @Enumerated(EnumType.STRING)
    @Column(name = "priority")
    public TicketPriority priority;
    @Column(name = "first_response_hours")
    public BigDecimal firstResponseHours;
    @Column(name = "resolution_hours")
    public BigDecimal resolutionHours;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "work_hours")
    public JsonNode workHours;
    @Column(name = "pause_on_waiting_customer")
    public Boolean pauseOnWaitingCustomer;
    @Column(name = "warning_pct")
    public Integer warningPct;
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "escalation_user_ids")
    public UUID[] escalationUserIds;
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

    public CrmSlaPolicy() {
    }
}
