package com.vn9melody.openerp.plugins.inventory.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Sprint 13 entity: InventoryOutbox -> inventory_outbox. Registered in Entity Registry. */
@Entity
@Table(name = "inventory_outbox")
@RegisterEntity(
    entityName = "InventoryOutbox",
    pluginId = "inventory",
    table = "inventory_outbox",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.InventoryOutboxRepository",
    fields = {"tenantId", "eventId", "eventType", "aggregateType", "aggregateId", "idempotencyKey", "payload", "status", "attempts", "availableAt", "publishedAt", "createdAt"}
)
public class InventoryOutbox {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    public Long id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "event_id")
    public UUID eventId;

    @Column(name = "event_type")
    public String eventType;

    @Column(name = "aggregate_type")
    public String aggregateType;

    @Column(name = "aggregate_id")
    public UUID aggregateId;

    @Column(name = "idempotency_key")
    public String idempotencyKey;

    @JdbcTypeCode(SqlTypes.JSON)
        @Column(name = "payload")
    public JsonNode payload;

    @Column(name = "status")
    public String status;

    @Column(name = "attempts")
    public int attempts;

    @Column(name = "available_at")
    public Instant availableAt;

    @Column(name = "published_at")
    public Instant publishedAt;

    @Column(name = "created_at")
    public Instant createdAt;

    public InventoryOutbox() {
    }
}
