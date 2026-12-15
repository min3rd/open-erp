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

/** Sprint 13 entity: InventoryInbox -> inventory_inbox. Registered in Entity Registry. */
@Entity
@Table(name = "inventory_inbox")
@RegisterEntity(
    entityName = "InventoryInbox",
    pluginId = "inventory",
    table = "inventory_inbox",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.InventoryInboxRepository",
    fields = {"tenantId", "eventId", "sourcePlugin", "eventType", "idempotencyKey", "payload", "status", "processedAt"}
)
public class InventoryInbox {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    public Long id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "event_id")
    public UUID eventId;

    @Column(name = "source_plugin")
    public String sourcePlugin;

    @Column(name = "event_type")
    public String eventType;

    @Column(name = "idempotency_key")
    public String idempotencyKey;

    @JdbcTypeCode(SqlTypes.JSON)
        @Column(name = "payload")
    public JsonNode payload;

    @Column(name = "status")
    public String status;

    @Column(name = "processed_at")
    public Instant processedAt;

    public InventoryInbox() {
    }
}
