package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.CsatChannel;
import com.vn9melody.openerp.plugins.crm.enums.CsatStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.Integer;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;

/** CRM entity CrmCsatResponse -> crm_csat_responses. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_csat_responses")
@RegisterEntity(
    entityName = "CrmCsatResponse",
    moduleKey = "crm",
    table = "crm_csat_responses",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmCsatResponseRepository",
    fields = {"id", "tenantId", "ticketId", "accountId", "contactId", "score", "status", "comment", "channel", "sentAt", "respondedAt", "formId", "formVersion", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmCsatResponse {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "ticket_id")
    public UUID ticketId;
    @Column(name = "account_id")
    public UUID accountId;
    @Column(name = "contact_id")
    public UUID contactId;
    @Column(name = "score")
    public Integer score;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public CsatStatus status;
    @Column(name = "comment")
    public String comment;
    @Enumerated(EnumType.STRING)
    @Column(name = "channel")
    public CsatChannel channel;
    @Column(name = "sent_at")
    public Instant sentAt;
    @Column(name = "responded_at")
    public Instant respondedAt;
    @Column(name = "form_id")
    public UUID formId;
    @Column(name = "form_version")
    public String formVersion;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmCsatResponse() {
    }
}
