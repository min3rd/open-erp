package com.vn9melody.openerp.plugins.inventory.entity;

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

/** Sprint 13 entity: InventoryFormSnapshot -> inventory_form_snapshots. Registered in Entity Registry. */
@Entity
@Table(name = "inventory_form_snapshots")
@RegisterEntity(
    entityName = "InventoryFormSnapshot",
    pluginId = "inventory",
    table = "inventory_form_snapshots",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.InventoryFormSnapshotRepository",
    fields = {"tenantId", "entityType", "entityId", "formKey", "formVersion", "schemaSnapshot", "dataSnapshot", "createdAt"}
)
public class InventoryFormSnapshot {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "entity_type")
    public String entityType;

    @Column(name = "entity_id")
    public UUID entityId;

    @Column(name = "form_key")
    public String formKey;

    @Column(name = "form_version")
    public String formVersion;

    @JdbcTypeCode(SqlTypes.JSON)
        @Column(name = "schema_snapshot")
    public JsonNode schemaSnapshot;

    @JdbcTypeCode(SqlTypes.JSON)
        @Column(name = "data_snapshot")
    public JsonNode dataSnapshot;

    @Column(name = "created_at")
    public Instant createdAt;

    public InventoryFormSnapshot() {
    }
}
