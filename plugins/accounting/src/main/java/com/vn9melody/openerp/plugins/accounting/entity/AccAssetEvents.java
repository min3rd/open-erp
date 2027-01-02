package com.vn9melody.openerp.plugins.accounting.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Accounting entity AccAssetEvents -> acc_asset_events. Registered in Entity Registry (moduleKey="accounting"). */
@Entity
@Table(name = "acc_asset_events")
@RegisterEntity(
    entityName = "AccAssetEvents",
    moduleKey = "accounting",
    table = "acc_asset_events",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.accounting.repository.AccAssetEventsRepository",
    fields = {"id", "tenantId", "assetId", "eventType", "effectiveDate", "beforeSnapshot", "afterSnapshot", "journalEntryId", "reason", "createdBy", "isDemoData", "createdAt"}
)
public class AccAssetEvents {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "asset_id")
    public UUID assetId;
    @Column(name = "event_type")
    public String eventType;
    @Column(name = "effective_date")
    public LocalDate effectiveDate;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "before_snapshot")
    public JsonNode beforeSnapshot;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "after_snapshot")
    public JsonNode afterSnapshot;
    @Column(name = "journal_entry_id")
    public UUID journalEntryId;
    @Column(name = "reason")
    public String reason;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "is_demo_data")
    public Boolean isDemoData;
    @Column(name = "created_at")
    public Instant createdAt;

    public AccAssetEvents() {
    }
}
