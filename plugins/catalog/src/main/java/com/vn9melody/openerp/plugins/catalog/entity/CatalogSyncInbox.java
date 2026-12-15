package com.vn9melody.openerp.plugins.catalog.entity;

import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Real framework entity for the catalog-sync Kafka inbox (ADR-S21-004 X13). */
@Entity
@Table(name = "plg_catalog_catalog_sync_inbox")
@RegisterEntity(
    entityName = "CatalogSyncInbox",
    pluginId = "catalog",
    table = "plg_catalog_catalog_sync_inbox",
    schemaPattern = "^tenant_[0-9a-f]{8}_catalog$",
    repositorySignature = "com.vn9melody.openerp.plugins.catalog.repository.CatalogSyncInboxRepository",
    fields = {"id", "eventId", "tenantId", "eventType", "snapshotVersion", "payload", "appliedAt"}
)
public class CatalogSyncInbox {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "event_id", nullable = false)
    public UUID eventId;

    @Column(name = "tenant_id", nullable = false)
    public UUID tenantId;

    @Column(name = "event_type", nullable = false)
    public String eventType;

    @Column(name = "snapshot_version", nullable = false)
    public String snapshotVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", columnDefinition = "jsonb")
    public String payload;

    @Column(name = "applied_at", nullable = false)
    public Instant appliedAt;

    public CatalogSyncInbox() {
    }
}
