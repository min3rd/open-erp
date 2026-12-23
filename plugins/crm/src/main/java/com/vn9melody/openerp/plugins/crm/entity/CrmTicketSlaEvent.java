package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.SlaEventType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmTicketSlaEvent -> crm_ticket_sla_events. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Immutable
@Table(name = "crm_ticket_sla_events")
@RegisterEntity(
    entityName = "CrmTicketSlaEvent",
    moduleKey = "crm",
    table = "crm_ticket_sla_events",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmTicketSlaEventRepository",
    fields = {"id", "tenantId", "ticketId", "eventType", "occurredAt", "actorId", "detail", "createdAt"}
)
public class CrmTicketSlaEvent {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "ticket_id")
    public UUID ticketId;
    @Enumerated(EnumType.STRING)
    @Column(name = "event_type")
    public SlaEventType eventType;
    @Column(name = "occurred_at")
    public Instant occurredAt;
    @Column(name = "actor_id")
    public UUID actorId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "detail")
    public JsonNode detail;
    @Column(name = "created_at")
    public Instant createdAt;

    public CrmTicketSlaEvent() {
    }
}
