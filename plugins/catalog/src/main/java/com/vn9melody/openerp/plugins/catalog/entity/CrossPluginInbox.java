package com.vn9melody.openerp.plugins.catalog.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Framework entity for the catalog target-applier idempotency inbox
 * (ADR-S21-004 X13 / DES-DB §10.7). The ledger is owned by this plugin; the
 * schema is provisioned by {@code V1.1.1/V1.1.2}, never by a string statement.
 */
@Entity
@Table(name = "plg_catalog_cross_plugin_inbox")
@RegisterEntity(
    entityName = "CrossPluginInbox",
    pluginId = "catalog",
    table = "plg_catalog_cross_plugin_inbox",
    schemaPattern = "^tenant_[0-9a-f]{8}_catalog$",
    repositorySignature = "com.vn9melody.openerp.plugins.catalog.repository.CatalogPanacheExecutor",
    fields = {"id", "eventId", "tenantId", "idempotencyKey", "targetEntity", "aggregateId", "appliedAt"}
)
public class CrossPluginInbox {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "event_id", nullable = false)
    public UUID eventId;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "idempotency_key", nullable = false)
    public String idempotencyKey;

    @Column(name = "target_entity", nullable = false)
    public String targetEntity;

    @Column(name = "aggregate_id")
    public String aggregateId;

    @Column(name = "applied_at", nullable = false)
    public Instant appliedAt;

    public CrossPluginInbox() {
    }
}
