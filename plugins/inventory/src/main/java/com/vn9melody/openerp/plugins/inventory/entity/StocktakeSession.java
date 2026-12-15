package com.vn9melody.openerp.plugins.inventory.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.inventory.api.InventoryStocktakeStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Sprint 13 entity: StocktakeSession -> stocktake_sessions. Registered in Entity Registry. */
@Entity
@Table(name = "stocktake_sessions")
@RegisterEntity(
    entityName = "StocktakeSession",
    pluginId = "inventory",
    table = "stocktake_sessions",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.StocktakeSessionRepository",
    fields = {"tenantId", "sessionNo", "warehouseId", "scopeType", "binIds", "categoryIds", "status", "blindCount", "snapshotAt", "freezeBins", "workflowInstanceId", "employeeIds", "customFieldsData", "formVersion", "createdBy", "createdAt"}
)
public class StocktakeSession {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "session_no")
    public String sessionNo;

    @Column(name = "warehouse_id")
    public UUID warehouseId;

    @Column(name = "scope_type")
    public String scopeType;

    @JdbcTypeCode(SqlTypes.JSON)
        @Column(name = "bin_ids")
    public JsonNode binIds;

    @JdbcTypeCode(SqlTypes.JSON)
        @Column(name = "category_ids")
    public JsonNode categoryIds;

    @Enumerated(EnumType.STRING)
        @Column(name = "status")
    public InventoryStocktakeStatus status;

    @Column(name = "blind_count")
    public boolean blindCount;

    @Column(name = "snapshot_at")
    public Instant snapshotAt;

    @Column(name = "freeze_bins")
    public boolean freezeBins;

    @Column(name = "workflow_instance_id")
    public UUID workflowInstanceId;

    @JdbcTypeCode(SqlTypes.JSON)
        @Column(name = "employee_ids")
    public JsonNode employeeIds;

    @JdbcTypeCode(SqlTypes.JSON)
        @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;

    @Column(name = "form_version")
    public String formVersion;

    @Column(name = "created_by")
    public UUID createdBy;

    @Column(name = "created_at")
    public Instant createdAt;

    public StocktakeSession() {
    }
}
