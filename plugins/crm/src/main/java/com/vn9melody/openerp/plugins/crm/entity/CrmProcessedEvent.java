package com.vn9melody.openerp.plugins.crm.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import java.lang.String;
import java.time.Instant;
import java.util.UUID;

/** CRM entity CrmProcessedEvent -> crm_processed_events. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Immutable
@Table(name = "crm_processed_events")
@RegisterEntity(
    entityName = "CrmProcessedEvent",
    moduleKey = "crm",
    table = "crm_processed_events",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmProcessedEventRepository",
    fields = {"id", "tenantId", "eventId", "eventType", "sourceModule", "aggregateId", "processedAt", "resultCode"}
)
public class CrmProcessedEvent {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "event_id")
    public UUID eventId;
    @Column(name = "event_type")
    public String eventType;
    @Column(name = "source_module")
    public String sourceModule;
    @Column(name = "aggregate_id")
    public String aggregateId;
    @Column(name = "processed_at")
    public Instant processedAt;
    @Column(name = "result_code")
    public String resultCode;

    public CrmProcessedEvent() {
    }
}
