package com.vn9melody.openerp.plugins.inventory.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ConfigUpdateRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.AgingRowDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.AuditLogDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.AvailableStockDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.ConfigDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.ManifestDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.StockBalanceDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.StockCardEntryDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.XntRowDto;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryAuditLog;
import com.vn9melody.openerp.plugins.inventory.entity.Lot;
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.StockBalance;
import com.vn9melody.openerp.plugins.inventory.entity.StockLedgerEntry;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryAuditLogRepository;
import com.vn9melody.openerp.plugins.inventory.repository.LotRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuRepository;
import com.vn9melody.openerp.plugins.inventory.repository.StockBalanceRepository;
import com.vn9melody.openerp.plugins.inventory.repository.StockLedgerEntryRepository;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** AC-04/AC-14/AC-15/AC-17/§2.9 — balances, stock card, XNT, aging, audit, config. */
@ApplicationScoped
public class ReportService {

    @Inject InventoryTx tx;
    @Inject InventoryPermissionGuard guard;
    @Inject
    @PersistenceUnit("pu-inventory")
    StockBalanceRepository balances;
    @Inject
    @PersistenceUnit("pu-inventory")
    StockLedgerEntryRepository ledger;
    @Inject
    @PersistenceUnit("pu-inventory")
    SkuRepository skus;
    @Inject
    @PersistenceUnit("pu-inventory")
    LotRepository lots;
    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryAuditLogRepository auditLogs;
    @Inject RedisDataSource redis;
    @Inject ObjectMapper objectMapper;

    @ConfigProperty(name = "inventory.export.max-rows", defaultValue = "20000")
    int maxExportRows;

    public List<StockBalanceDto> balances(UUID tenantId, String view, UUID warehouseId, UUID skuId,
                                          UUID lotId, Boolean belowMin, Boolean nearExpiry,
                                          int page, int size) {
        return tx.run(tenantId, () -> {
            boolean cost = guard.canViewCost();
            return balances.find(
                    "tenantId = ?1 and (?2 is null or warehouseId = ?2) and (?3 is null or skuId = ?3) "
                    + "and (?4 is null or lotId = ?4)",
                    tenantId, warehouseId, skuId, lotId)
                .page(InventorySupport.page(page), InventorySupport.size(size)).list().stream()
                .filter(b -> !Boolean.TRUE.equals(belowMin) || isBelowMin(tenantId, b))
                .filter(b -> !Boolean.TRUE.equals(nearExpiry) || isNearExpiry(b))
                .map(b -> balanceDto(b, cost)).toList();
        });
    }

    public long countBalances(UUID tenantId, UUID warehouseId, UUID skuId, UUID lotId) {
        return tx.run(tenantId, () -> balances.count(
            "tenantId = ?1 and (?2 is null or warehouseId = ?2) and (?3 is null or skuId = ?3) "
            + "and (?4 is null or lotId = ?4)", tenantId, warehouseId, skuId, lotId));
    }

    public AvailableStockDto available(UUID tenantId, UUID warehouseId, UUID skuId, UUID lotId) {
        return tx.run(tenantId, () -> {
            guard.requireWarehouseScope(tenantId, warehouseId);
            if (lotId != null) {
                StockBalance b = balances.find(
                        "tenantId = ?1 and warehouseId = ?2 and skuId = ?3 and lotId = ?4",
                        tenantId, warehouseId, skuId, lotId).firstResult();
                return new AvailableStockDto(warehouseId, skuId, lotId,
                    nz(b == null ? null : b.onHandQty), nz(b == null ? null : b.reservedQty),
                    nz(b == null ? null : b.availableQty), nz(b == null ? null : b.inTransitQty),
                    nz(b == null ? null : b.incomingQty));
            }
            // No lot filter = SKU-level view (DES-API §4.1): sum every lot/bin balance.
            // Reading only the lot_id=NULL row hides QC/FEFO lots after BUG-345 binds the
            // quarantine lot to the received line.
            List<StockBalance> rows = balances.find(
                    "tenantId = ?1 and warehouseId = ?2 and skuId = ?3",
                    tenantId, warehouseId, skuId).list();
            return new AvailableStockDto(warehouseId, skuId, null,
                sumBalances(rows, b -> b.onHandQty), sumBalances(rows, b -> b.reservedQty),
                sumBalances(rows, b -> b.availableQty), sumBalances(rows, b -> b.inTransitQty),
                sumBalances(rows, b -> b.incomingQty));
        });
    }

    private static BigDecimal sumBalances(List<StockBalance> rows,
                                          java.util.function.Function<StockBalance, BigDecimal> field) {
        return rows.stream().map(field).map(ReportService::nz).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public List<StockCardEntryDto> stockCard(UUID tenantId, UUID skuId, UUID warehouseId, UUID lotId,
                                             Instant from, Instant to, int page, int size) {
        return tx.run(tenantId, () -> {
            boolean cost = guard.canViewCost();
            // Build the optional predicates explicitly: binding a null Instant through
            // "(?n is null or postingAt >= ?n)" makes PostgreSQL unable to infer the
            // parameter type (could not determine data type of parameter $7).
            StringBuilder hql = new StringBuilder("tenantId = :tenantId and skuId = :skuId");
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("tenantId", tenantId);
            params.put("skuId", skuId);
            if (warehouseId != null) {
                hql.append(" and warehouseId = :warehouseId");
                params.put("warehouseId", warehouseId);
            }
            if (lotId != null) {
                hql.append(" and lotId = :lotId");
                params.put("lotId", lotId);
            }
            if (from != null) {
                hql.append(" and postingAt >= :fromAt");
                params.put("fromAt", from);
            }
            if (to != null) {
                hql.append(" and postingAt <= :toAt");
                params.put("toAt", to);
            }
            hql.append(" order by postingAt, id");
            return ledger.find(hql.toString(), params)
                .page(InventorySupport.page(page), InventorySupport.size(size)).list().stream()
                .map(e -> new StockCardEntryDto(e.id, e.postingAt, e.movementType == null ? null : e.movementType.name(),
                    e.referenceCode, e.qtyDelta, e.qtyAfter, cost ? e.unitCost : null))
                .toList();
        });
    }

    public List<XntRowDto> xnt(UUID tenantId, Instant from, Instant to, UUID warehouseId,
                               UUID branchId, UUID categoryId, UUID skuId, UUID lotId,
                               int page, int size) {
        if (from == null || to == null || from.isAfter(to)) {
            throw InventorySupport.validation(InventoryResponseKey.FROM_NAME.getKey(),
                InventoryErrorCode.INV_DATE_RANGE_INVALID, Map.of());
        }
        return tx.run(tenantId, () -> {
            List<UUID> skuIds = skuId != null ? List.of(skuId) : skus.find("tenantId", tenantId)
                .list().stream().map(s -> s.id).toList();
            List<XntRowDto> rows = new ArrayList<>();
            for (UUID id : skuIds) {
                BigDecimal opening = BigDecimal.ZERO;
                BigDecimal received = BigDecimal.ZERO;
                BigDecimal issued = BigDecimal.ZERO;
                for (StockLedgerEntry e : ledger.find(
                    "tenantId = ?1 and skuId = ?2 and postingAt <= ?3", tenantId, id, to).list()) {
                    if (warehouseId != null && !warehouseId.equals(e.warehouseId)) continue;
                    if (lotId != null && !lotId.equals(e.lotId)) continue;
                    if (e.postingAt.isBefore(from)) {
                        opening = opening.add(e.qtyDelta);
                    } else {
                        if (e.qtyDelta.signum() > 0) received = received.add(e.qtyDelta);
                        else issued = issued.add(e.qtyDelta.negate());
                    }
                }
                rows.add(new XntRowDto(id, opening.setScale(6, RoundingMode.HALF_UP),
                    received.setScale(6, RoundingMode.HALF_UP), issued.setScale(6, RoundingMode.HALF_UP),
                    opening.add(received).subtract(issued).setScale(6, RoundingMode.HALF_UP)));
            }
            rows.sort(Comparator.comparing(XntRowDto::skuId, Comparator.comparing(UUID::toString)));
            int p = InventorySupport.page(page);
            int s = InventorySupport.size(size);
            int fromIndex = Math.min(p * s, rows.size());
            return rows.subList(fromIndex, Math.min(fromIndex + s, rows.size()));
        });
    }

    public byte[] exportXnt(UUID tenantId, Instant from, Instant to, UUID warehouseId,
                            UUID categoryId, UUID skuId, UUID lotId, String format) {
        List<XntRowDto> rows = xnt(tenantId, from, to, warehouseId, null, categoryId, skuId, lotId, 0,
            maxExportRows);
        if (rows.size() >= maxExportRows) {
            throw new ApiException(413, InventoryErrorCode.INV_EXPORT_TOO_LARGE,
                "Export exceeds the configured row limit", Map.of(
                    InventoryResponseKey.MAX_ROWS_NAME.getKey(), maxExportRows));
        }
        StringBuilder csv = new StringBuilder("sku_id,opening_qty,received_qty,issued_qty,closing_qty\n");
        for (XntRowDto r : rows) {
            csv.append(r.skuId()).append(',').append(r.openingQty()).append(',')
                .append(r.receivedQty()).append(',').append(r.issuedQty()).append(',')
                .append(r.closingQty()).append('\n');
        }
        return csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    public List<AgingRowDto> aging(UUID tenantId, UUID warehouseId, String bucket, int page, int size) {
        return tx.run(tenantId, () -> balances.find(
                "tenantId = ?1 and (?2 is null or warehouseId = ?2) and onHandQty > 0",
                tenantId, warehouseId)
            .page(InventorySupport.page(page), InventorySupport.size(size)).list().stream()
            .map(b -> new AgingRowDto(b.skuId, b.lotId, b.onHandQty, bucketOf(tenantId, b))).toList());
    }

    public List<AuditLogDto> audit(UUID tenantId, String entityType, UUID entityId, String auditTab,
                                   int page, int size) {
        return tx.run(tenantId, () -> auditLogs.find(
                "tenantId = ?1 and (?2 is null or entityType = ?2) and (?3 is null or entityId = ?3)",
                tenantId, entityType, entityId)
            .page(InventorySupport.page(page), InventorySupport.size(size)).list().stream()
            .map(a -> new AuditLogDto(a.id, a.entityType, a.entityId, a.action,
                a.beforeData, a.afterData, a.actorId)).toList());
    }

    public ConfigDto getConfig(UUID tenantId) {
        return tx.run(tenantId, () -> config(tenantId));
    }

    public ConfigDto putConfig(UUID tenantId, UUID actorId, ConfigUpdateRequest req) {
        return tx.run(tenantId, () -> {
            ConfigDto current = config(tenantId);
            if (req.costingMethod() != null && !req.costingMethod().equals(current.costingMethod())) {
                throw InventorySupport.sod(actorId, actorId, actorId, "CHANGE_COSTING_METHOD");
            }
            ConfigDto updated = new ConfigDto(
                req.costingMethod() == null ? current.costingMethod() : req.costingMethod(),
                req.allowNegativeDefault() == null ? current.allowNegativeDefault() : req.allowNegativeDefault(),
                req.requireQcDefault() == null ? current.requireQcDefault() : req.requireQcDefault(),
                req.nearExpiryDays() == null ? current.nearExpiryDays() : req.nearExpiryDays(),
                req.staleTransitDays() == null ? current.staleTransitDays() : req.staleTransitDays());
            try {
                redis.value(String.class).set("inventory:config:" + tenantId,
                    objectMapper.writeValueAsString(updated));
            } catch (Exception e) {
                throw new ApiException(503, InventoryErrorCode.INV_CROSS_PLUGIN_UNAVAILABLE,
                    "Config store unavailable", Map.of(InventoryResponseKey.RETRY_AFTER.getKey(), 1));
            }
            return updated;
        });
    }

    public ManifestDto manifest() {
        return new ManifestDto("inventory", "2.2", "^tenant_[0-9a-f]{8}_inventory$");
    }

    private ConfigDto config(UUID tenantId) {
        try {
            String raw = redis.value(String.class).get("inventory:config:" + tenantId);
            if (raw != null && !raw.isBlank()) {
                JsonNode node = objectMapper.readTree(raw);
                return new ConfigDto(
                    node.path("costing_method").asText("AVCO"),
                    node.path("allow_negative_default").asBoolean(false),
                    node.path("require_qc_default").asBoolean(false),
                    node.path("near_expiry_days").isMissingNode() ? objectMapper.createArrayNode()
                        : node.path("near_expiry_days"),
                    node.path("stale_transit_days").isMissingNode() ? 3
                        : node.path("stale_transit_days").asInt(3));
            }
        } catch (Exception ignored) {
            // Fail-open to safe defaults for read-only config display.
        }
        return new ConfigDto("AVCO", false, false, objectMapper.createArrayNode(), 3);
    }

    private boolean isBelowMin(UUID tenantId, StockBalance b) {
        Sku sku = skus.findById(b.skuId);
        return sku != null && sku.minQty != null && nz(b.availableQty).compareTo(sku.minQty) <= 0;
    }

    private boolean isNearExpiry(StockBalance b) {
        if (b.lotId == null) {
            return false;
        }
        Lot lot = lots.findById(b.lotId);
        return lot != null && lot.expiryDate != null
            && lot.expiryDate.isBefore(LocalDate.now().plusDays(7));
    }

    private String bucketOf(UUID tenantId, StockBalance b) {
        if (b.lotId == null) {
            return "NO_EXPIRY";
        }
        Lot lot = lots.findById(b.lotId);
        if (lot == null || lot.expiryDate == null) {
            return "NO_EXPIRY";
        }
        long days = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), lot.expiryDate);
        return days < 0 ? "EXPIRED" : days <= 30 ? "0_30" : days <= 90 ? "31_90" : "OVER_90";
    }

    static StockBalanceDto balanceDto(StockBalance b, boolean cost) {
        return new StockBalanceDto(b.id, b.warehouseId, b.binId, b.skuId, b.lotId,
            nz(b.onHandQty), nz(b.reservedQty), nz(b.availableQty), nz(b.inTransitQty), nz(b.incomingQty),
            cost ? b.avcoCost : null, cost ? b.stockValue : null);
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
