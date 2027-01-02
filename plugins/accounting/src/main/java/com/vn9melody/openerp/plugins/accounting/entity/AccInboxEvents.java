package com.vn9melody.openerp.plugins.accounting.entity;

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

/** Accounting entity AccInboxEvents -> acc_inbox_events. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_inbox_events")
@RegisterEntity(
    entityName = "AccInboxEvents",
    moduleKey = "accounting",
    table = "acc_inbox_events",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccInboxEventsRepository",
    fields = {"eventId", "tenantId", "eventType", "sourceModule", "payloadJson", "status", "errorCode", "isDemoData", "processedAt"}
)
public class AccInboxEvents {

    @Id
    @Column(name = "event_id", nullable = false)
    public String eventId;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "event_type")
    public String eventType;
    @Column(name = "source_module")
    public String sourceModule;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload_json")
    public JsonNode payloadJson;
    @Column(name = "status")
    public String status;
    @Column(name = "error_code")
    public String errorCode;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "processed_at")
    public Instant processedAt;

    public AccInboxEvents() {
    }
}
