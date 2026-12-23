package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.SlaState;
import com.vn9melody.openerp.plugins.crm.enums.TicketPriority;
import com.vn9melody.openerp.plugins.crm.enums.TicketStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Long;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmSupportTicket -> crm_support_tickets. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_support_tickets")
@RegisterEntity(
    entityName = "CrmSupportTicket",
    moduleKey = "crm",
    table = "crm_support_tickets",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmSupportTicketRepository",
    fields = {"id", "tenantId", "ticketCode", "accountId", "orderId", "contactId", "serialNo", "subject", "description", "priority", "categoryCode", "status", "assigneeEmployeeId", "branchId", "teamId", "slaPolicyId", "firstResponseDueAt", "resolutionDueAt", "firstRespondedAt", "pausedAt", "pausedTotalSeconds", "slaState", "closedAt", "closedBy", "customFieldsData", "formVersion", "archivedAt", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmSupportTicket {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "ticket_code")
    public String ticketCode;
    @Column(name = "account_id")
    public UUID accountId;
    @Column(name = "order_id")
    public UUID orderId;
    @Column(name = "contact_id")
    public UUID contactId;
    @Column(name = "serial_no")
    public String serialNo;
    @Column(name = "subject")
    public String subject;
    @Column(name = "description")
    public String description;
    @Enumerated(EnumType.STRING)
    @Column(name = "priority")
    public TicketPriority priority;
    @Column(name = "category_code")
    public String categoryCode;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public TicketStatus status;
    @Column(name = "assignee_employee_id")
    public UUID assigneeEmployeeId;
    @Column(name = "branch_id")
    public UUID branchId;
    @Column(name = "team_id")
    public UUID teamId;
    @Column(name = "sla_policy_id")
    public UUID slaPolicyId;
    @Column(name = "first_response_due_at")
    public Instant firstResponseDueAt;
    @Column(name = "resolution_due_at")
    public Instant resolutionDueAt;
    @Column(name = "first_responded_at")
    public Instant firstRespondedAt;
    @Column(name = "paused_at")
    public Instant pausedAt;
    @Column(name = "paused_total_seconds")
    public Long pausedTotalSeconds;
    @Enumerated(EnumType.STRING)
    @Column(name = "sla_state")
    public SlaState slaState;
    @Column(name = "closed_at")
    public Instant closedAt;
    @Column(name = "closed_by")
    public UUID closedBy;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;
    @Column(name = "form_version")
    public String formVersion;
    @Column(name = "archived_at")
    public Instant archivedAt;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmSupportTicket() {
    }
}
