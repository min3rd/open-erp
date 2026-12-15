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

/** Sprint 13 entity: InventoryAuditLog -> inventory_audit_logs. Registered in Entity Registry. */
@Entity
@Table(name = "inventory_audit_logs")
@RegisterEntity(
    entityName = "InventoryAuditLog",
    pluginId = "inventory",
    table = "inventory_audit_logs",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.InventoryAuditLogRepository",
    fields = {"tenantId", "entityType", "entityId", "action", "beforeData", "afterData", "reason", "actorId", "createdAt"}
)
public class InventoryAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    public Long id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "entity_type")
    public String entityType;

    @Column(name = "entity_id")
    public UUID entityId;

    @Column(name = "action")
    public String action;

    @JdbcTypeCode(SqlTypes.JSON)
        @Column(name = "before_data")
    public JsonNode beforeData;

    @JdbcTypeCode(SqlTypes.JSON)
        @Column(name = "after_data")
    public JsonNode afterData;

    @Column(name = "reason")
    public String reason;

    @Column(name = "actor_id")
    public UUID actorId;

    @Column(name = "created_at")
    public Instant createdAt;

    public InventoryAuditLog() {
    }
}
