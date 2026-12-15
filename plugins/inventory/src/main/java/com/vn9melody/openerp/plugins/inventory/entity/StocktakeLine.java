package com.vn9melody.openerp.plugins.inventory.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Sprint 13 entity: StocktakeLine -> stocktake_lines. Registered in Entity Registry. */
@Entity
@Table(name = "stocktake_lines")
@RegisterEntity(
    entityName = "StocktakeLine",
    pluginId = "inventory",
    table = "stocktake_lines",
    schemaPattern = "^tenant_[0-9a-f]{8}_inventory$",
    repositorySignature = "com.vn9melody.openerp.plugins.inventory.repository.StocktakeLineRepository",
    fields = {"tenantId", "sessionId", "skuId", "lotId", "binId", "systemQty", "countedQty", "varianceQty", "counterIds", "recountCount", "status", "countedAt"}
)
public class StocktakeLine {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;

    @Column(name = "tenant_id")
    public UUID tenantId;

    @Column(name = "session_id")
    public UUID sessionId;

    @Column(name = "sku_id")
    public UUID skuId;

    @Column(name = "lot_id")
    public UUID lotId;

    @Column(name = "bin_id")
    public UUID binId;

    @Column(name = "system_qty")
    public BigDecimal systemQty;

    @Column(name = "counted_qty")
    public BigDecimal countedQty;

    @Column(name = "variance_qty", insertable = false, updatable = false)
    
    public BigDecimal varianceQty;

    @JdbcTypeCode(SqlTypes.JSON)
        @Column(name = "counter_ids")
    public JsonNode counterIds;

    @Column(name = "recount_count")
    public int recountCount;

    @Column(name = "status")
    public String status;

    @Column(name = "counted_at")
    public Instant countedAt;

    public StocktakeLine() {
    }
}
