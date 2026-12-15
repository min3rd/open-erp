package com.vn9melody.openerp.plugins.organization.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;

/** Real framework entity for the organization outbox (Kafka relay source). */
@Entity
@Table(name = "plg_organization_outbox")
@RegisterEntity(
    entityName = "OrgOutbox",
    pluginId = "org-structure",
    table = "plg_organization_outbox",
    schemaPattern = "^tenant_[0-9a-f]{8}_org-structure$",
    repositorySignature = "com.vn9melody.openerp.plugins.organization.repository.OrgOutboxRepository",
    fields = {"id", "tenantId", "eventType", "aggregateId", "payload", "status", "retryCount", "nextRetryAt", "createdAt", "sentAt"}
)
public class OrgOutbox {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "event_type", nullable = false)
    public String eventType;

    @Column(name = "aggregate_id", nullable = false)
    public UUID aggregateId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    public String payload;

    @Column(name = "status", nullable = false)
    public String status;

    @Column(name = "retry_count", nullable = false)
    public int retryCount;

    @Column(name = "next_retry_at")
    public Instant nextRetryAt;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "sent_at")
    public Instant sentAt;

    public OrgOutbox() {
    }
}
