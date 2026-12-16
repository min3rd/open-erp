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
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryAuditLogRepository;
import com.vn9melody.openerp.plugins.inventory.repository.LotRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuRepository;
import com.vn9melody.openerp.plugins.inventory.repository.StockBalanceRepository;
import com.vn9melody.openerp.plugins.inventory.repository.StockLedgerEntryRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.redis.datasource.RedisDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** AC-04/AC-14/AC-15/AC-17/§2.9 — balances, stock card, XNT, aging, audit, config. */
@ApplicationScoped
public class ReportService {

    @Inject InventoryTx tx;
    @Inject InventoryPermissionGuard guard;
    @Inject InventoryDtoEnricher enricher;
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
    WarehouseRepository warehouses;
    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryAuditLogRepository auditLogs;
    @Inject RedisDataSource redis;
    @Inject ObjectMapper objectMapper;

    @ConfigProperty(name = "inventory.export.max-rows", defaultValue = "20000")
    int maxExportRows;

    // ---------------------------------------------------------------------
    // Stock balances
    // ---------------------------------------------------------------------

    public InventoryPage<StockBalanceDto> balances(UUID tenantId, String view, UUID warehouseId, UUID skuId,
                                                   UUID lotId, Boolean belowMin, Boolean nearExpiry, String q,
                                                   int page, int size) {
        return tx.run(tenantId, () -> {
            boolean cost = guard.canViewCost();
            String needle = q == null || q.isBlank() ? null : q.trim().toLowerCase(Locale.ROOT);
            List<StockBalance> rows = balances.find(
                    "tenantId = ?1 and (?2 is null or warehouseId = ?2) and (?3 is null or skuId = ?3) "
                    + "and (?4 is null or lotId = ?4) order by id",
                    tenantId, warehouseId, skuId, lotId).list();
            // Post-query filters must run BEFORE pagination so total_items matches items.
            Set<UUID> skuIds = new HashSet<>();
            Set<UUID> lotIds = new HashSet<>();
            for (StockBalance b : rows) {
                if (b.skuId != null) skuIds.add(b.skuId);
                if (b.lotId != null) lotIds.add(b.lotId);
            }
            Map<UUID, Sku> skuMap = new HashMap<>();
            if (!skuIds.isEmpty()) {
                for (Sku s : skus.find("tenantId = ?1 and id in ?2", tenantId, skuIds).list()) {
                    skuMap.put(s.id, s);
                }
            }
            Map<UUID, Lot> lotMap = new HashMap<>();
            if (!lotIds.isEmpty()) {
                for (Lot l : lots.find("tenantId = ?1 and id in ?2", tenantId, lotIds).list()) {
                    lotMap.put(l.id, l);
                }
            }
            Map<UUID, Warehouse> warehouseMap = new HashMap<>();
            if (needle != null) {
                Set<UUID> warehouseIds = new HashSet<>();
                for (StockBalance b : rows) {
                    if (b.warehouseId != null) warehouseIds.add(b.warehouseId);
                }
                if (!warehouseIds.isEmpty()) {
                    for (Warehouse w : warehouses.find("tenantId = ?1 and id in ?2", tenantId, warehouseIds).list()) {
                        warehouseMap.put(w.id, w);
                    }
                }
            }
            List<StockBalance> filtered = new ArrayList<>();
            for (StockBalance b : rows) {
                if (needle != null && !matchesBalanceQuery(b, skuMap.get(b.skuId),
                    lotMap.get(b.lotId), warehouseMap.get(b.warehouseId), needle)) {
                    continue;
                }
                if (Boolean.TRUE.equals(belowMin)) {
                    Sku sku = skuMap.get(b.skuId);
                    if (sku == null || sku.minQty == null
                        || nz(b.availableQty).compareTo(sku.minQty) > 0) {
                        continue;
                    }
                }
                if (Boolean.TRUE.equals(nearExpiry)) {
                    Lot lot = b.lotId == null ? null : lotMap.get(b.lotId);
                    if (lot == null || lot.expiryDate == null
                        || !lot.expiryDate.isBefore(LocalDate.now().plusDays(7))) {
                        continue;
                    }
                }
                filtered.add(b);
            }
            int p = InventorySupport.page(page);
            int s = InventorySupport.size(size);
            int fromIndex = Math.min(p * s, filtered.size());
            List<StockBalance> pageRows = filtered.subList(fromIndex, Math.min(fromIndex + s, filtered.size()));
            return new InventoryPage<>(enricher.balanceDtos(tenantId, pageRows, cost), filtered.size());
        });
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

    // ---------------------------------------------------------------------
    // Stock card
    // ---------------------------------------------------------------------

    private record QueryFilter(String hql, Map<String, Object> params) {}

    private QueryFilter stockCardFilter(UUID tenantId, UUID skuId, UUID warehouseId, UUID lotId,
                                        Instant from, Instant to) {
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
        return new QueryFilter(hql.toString(), params);
    }

    public List<StockCardEntryDto> stockCard(UUID tenantId, UUID skuId, UUID warehouseId, UUID lotId,
                                             Instant from, Instant to, int page, int size) {
        QueryFilter filter = stockCardFilter(tenantId, skuId, warehouseId, lotId, from, to);
        return tx.run(tenantId, () -> {
            boolean cost = guard.canViewCost();
            return ledger.find(filter.hql() + " order by postingAt, id", filter.params())
                .page(InventorySupport.page(page), InventorySupport.size(size)).list().stream()
                .map(e -> {
                    BigDecimal after = e.qtyAfter;
                    BigDecimal before = nz(after).subtract(nz(e.qtyDelta));
                    return new StockCardEntryDto(e.id, e.postingAt,
                        e.movementType == null ? null : e.movementType.name(),
                        e.referenceCode, e.qtyDelta, after, cost ? e.unitCost : null,
                        before, after);
                }).toList();
        });
    }

    public long countStockCard(UUID tenantId, UUID skuId, UUID warehouseId, UUID lotId,
                               Instant from, Instant to) {
        QueryFilter filter = stockCardFilter(tenantId, skuId, warehouseId, lotId, from, to);
        return tx.run(tenantId, () -> ledger.count(filter.hql(), filter.params()));
    }

    // ---------------------------------------------------------------------
    // XNT report
    // ---------------------------------------------------------------------

    public InventoryPage<XntRowDto> xnt(UUID tenantId, Instant from, Instant to, UUID warehouseId,
                                        UUID branchId, UUID categoryId, UUID skuId, UUID lotId,
                                        int page, int size) {
        if (from == null || to == null || from.isAfter(to)) {
            throw InventorySupport.validation(InventoryResponseKey.FROM_NAME.getKey(),
                InventoryErrorCode.INV_DATE_RANGE_INVALID, Map.of());
        }
        return tx.run(tenantId, () -> {
            List<Sku> skuRows = categoryId != null
                ? skus.find("tenantId = ?1 and categoryId = ?2", tenantId, categoryId).list()
                : skus.find("tenantId", tenantId).list();
            if (skuId != null) {
                skuRows = skuRows.stream().filter(s -> skuId.equals(s.id)).toList();
            }
            Set<UUID> branchWarehouseIds = null;
            if (branchId != null) {
                branchWarehouseIds = warehouses.find("tenantId = ?1 and branchId = ?2", tenantId, branchId)
                    .list().stream().map(w -> w.id).collect(Collectors.toSet());
            }
            Set<UUID> finalBranchWarehouseIds = branchWarehouseIds;
            List<XntRowDto> rows = new ArrayList<>();
            for (Sku sku : skuRows) {
                BigDecimal opening = BigDecimal.ZERO;
                BigDecimal received = BigDecimal.ZERO;
                BigDecimal issued = BigDecimal.ZERO;
                for (StockLedgerEntry e : ledger.find(
                    "tenantId = ?1 and skuId = ?2 and postingAt <= ?3", tenantId, sku.id, to).list()) {
                    if (warehouseId != null && !warehouseId.equals(e.warehouseId)) continue;
                    if (finalBranchWarehouseIds != null
                        && (e.warehouseId == null || !finalBranchWarehouseIds.contains(e.warehouseId))) continue;
                    if (lotId != null && !lotId.equals(e.lotId)) continue;
                    if (e.postingAt.isBefore(from)) {
                        opening = opening.add(nz(e.qtyDelta));
                    } else {
                        if (nz(e.qtyDelta).signum() > 0) received = received.add(e.qtyDelta);
                        else issued = issued.add(nz(e.qtyDelta).negate());
                    }
                }
                rows.add(new XntRowDto(sku.id, opening.setScale(6, RoundingMode.HALF_UP),
                    received.setScale(6, RoundingMode.HALF_UP), issued.setScale(6, RoundingMode.HALF_UP),
                    opening.add(received).subtract(issued).setScale(6, RoundingMode.HALF_UP),
                    sku.skuCode));
            }
            rows.sort(Comparator.comparing(XntRowDto::skuId, Comparator.comparing(UUID::toString)));
            int p = InventorySupport.page(page);
            int s = InventorySupport.size(size);
            int fromIndex = Math.min(p * s, rows.size());
            List<XntRowDto> pageRows = rows.subList(fromIndex, Math.min(fromIndex + s, rows.size()));
            return new InventoryPage<>(pageRows, rows.size());
        });
    }

    public byte[] exportXnt(UUID tenantId, Instant from, Instant to, UUID warehouseId,
                            UUID categoryId, UUID skuId, UUID lotId, String format) {
        List<XntRowDto> rows = xnt(tenantId, from, to, warehouseId, null, categoryId, skuId, lotId, 0,
            maxExportRows).items();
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

    // ---------------------------------------------------------------------
    // Aging report
    // ---------------------------------------------------------------------

    public InventoryPage<AgingRowDto> aging(UUID tenantId, UUID warehouseId, String bucket,
                                            int page, int size) {
        return tx.run(tenantId, () -> {
            List<StockBalance> all = balances.find(
                    "tenantId = ?1 and (?2 is null or warehouseId = ?2) and onHandQty > 0 order by id",
                    tenantId, warehouseId).list();
            Set<UUID> lotIds = new HashSet<>();
            Set<UUID> skuIds = new HashSet<>();
            for (StockBalance b : all) {
                if (b.lotId != null) lotIds.add(b.lotId);
                if (b.skuId != null) skuIds.add(b.skuId);
            }
            Map<UUID, Lot> lotMap = new HashMap<>();
            if (!lotIds.isEmpty()) {
                for (Lot l : lots.find("tenantId = ?1 and id in ?2", tenantId, lotIds).list()) {
                    lotMap.put(l.id, l);
                }
            }
            Map<UUID, Sku> skuMap = new HashMap<>();
            if (!skuIds.isEmpty()) {
                for (Sku s : skus.find("tenantId = ?1 and id in ?2", tenantId, skuIds).list()) {
                    skuMap.put(s.id, s);
                }
            }
            List<AgingRowDto> rows = new ArrayList<>();
            for (StockBalance b : all) {
                Lot lot = lotMap.get(b.lotId);
                String computed = bucketOf(lot, b);
                if (bucket != null && !bucket.isBlank() && !bucket.equalsIgnoreCase(computed)) {
                    continue;
                }
                Sku sku = skuMap.get(b.skuId);
                rows.add(new AgingRowDto(b.skuId, b.lotId,
                    sku == null ? null : sku.skuCode, lot == null ? null : lot.lotNo,
                    b.onHandQty, computed));
            }
            int p = InventorySupport.page(page);
            int s = InventorySupport.size(size);
            int fromIndex = Math.min(p * s, rows.size());
            List<AgingRowDto> pageRows = rows.subList(fromIndex, Math.min(fromIndex + s, rows.size()));
            return new InventoryPage<>(pageRows, rows.size());
        });
    }

    // ---------------------------------------------------------------------
    // Audit & lineage (BUG-354)
    // ---------------------------------------------------------------------

    public InventoryPage<AuditLogDto> audit(UUID tenantId, String entityType, UUID entityId,
                                            String auditTab, int page, int size) {
        String normalizedType = normalizeEntityType(entityType);
        normalizeAuditTab(auditTab);
        return tx.run(tenantId, () -> {
            StringBuilder hql = new StringBuilder("tenantId = :tenantId");
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("tenantId", tenantId);
            if (normalizedType != null) {
                hql.append(" and entityType = :entityType");
                params.put("entityType", normalizedType);
            }
            if (entityId != null) {
                hql.append(" and entityId = :entityId");
                params.put("entityId", entityId);
            }
            String base = hql.toString();
            long total = auditLogs.count(base, params);
            List<InventoryAuditLog> rows = auditLogs.find(
                    base + " order by createdAt desc, id desc", params)
                .page(InventorySupport.page(page), InventorySupport.size(size)).list();
            return new InventoryPage<>(rows.stream().map(this::auditDto).toList(), total);
        });
    }

    public AuditLogDto auditForEntity(UUID tenantId, String entityType, UUID entityId) {
        String normalizedType = normalizeEntityType(entityType);
        return tx.run(tenantId, () -> {
            List<InventoryAuditLog> rows = auditLogs.find(
                    "tenantId = ?1 and entityType = ?2 and entityId = ?3 order by createdAt desc, id desc",
                    tenantId, normalizedType, entityId).page(0, 1).list();
            if (rows.isEmpty()) {
                throw InventorySupport.notFound(InventoryErrorCode.INV_AUDIT_NOT_FOUND,
                    Map.of(InventoryResponseKey.ENTITY_TYPE.getKey(),
                            normalizedType == null ? "" : normalizedType,
                        InventoryResponseKey.ENTITY_ID.getKey(), String.valueOf(entityId)));
            }
            return auditDto(rows.get(0));
        });
    }

    private AuditLogDto auditDto(InventoryAuditLog a) {
        Diff diff = diff(a.beforeData, a.afterData);
        String lineage = String.valueOf(a.entityType) + ":" + String.valueOf(a.entityId)
            + ":" + String.valueOf(a.action);
        if (a.reason != null && !a.reason.isBlank()) {
            lineage += "|reason=" + a.reason;
        }
        return new AuditLogDto(a.id, a.entityType, a.entityId, a.action, a.beforeData, a.afterData,
            a.actorId, String.valueOf(a.id), a.actorId == null ? null : a.actorId.toString(),
            a.createdAt, a.reason, diff.field(), diff.beforeValue(), diff.afterValue(), lineage);
    }

    private record Diff(String field, String beforeValue, String afterValue) {}

    private Diff diff(JsonNode before, JsonNode after) {
        boolean beforeAbsent = absent(before);
        boolean afterAbsent = absent(after);
        if (beforeAbsent && afterAbsent) {
            return new Diff(null, null, null);
        }
        boolean beforeObject = before != null && before.isObject();
        boolean afterObject = after != null && after.isObject();
        if (beforeObject && afterObject) {
            Set<String> keys = new TreeSet<>();
            before.fieldNames().forEachRemaining(keys::add);
            after.fieldNames().forEachRemaining(keys::add);
            List<String> changed = new ArrayList<>();
            for (String key : keys) {
                if (!sameNode(before.get(key), after.get(key))) {
                    changed.add(key);
                }
            }
            if (changed.isEmpty()) {
                return new Diff(null, null, null);
            }
            if (changed.size() == 1) {
                String key = changed.get(0);
                return new Diff(key, scalarOrCompact(before.get(key)), scalarOrCompact(after.get(key)));
            }
            return new Diff(String.join(",", changed), compact(before), compact(after));
        }
        if (beforeAbsent || afterAbsent) {
            return new Diff("value", beforeAbsent ? null : scalarOrCompact(before),
                afterAbsent ? null : scalarOrCompact(after));
        }
        if (sameNode(before, after)) {
            return new Diff(null, null, null);
        }
        return new Diff("value", scalarOrCompact(before), scalarOrCompact(after));
    }

    private static boolean absent(JsonNode node) {
        return node == null || node.isNull() || node.isMissingNode();
    }

    private static boolean sameNode(JsonNode a, JsonNode b) {
        boolean aAbsent = absent(a);
        boolean bAbsent = absent(b);
        if (aAbsent && bAbsent) {
            return true;
        }
        if (aAbsent || bAbsent) {
            return false;
        }
        return a.equals(b);
    }

    private String scalarOrCompact(JsonNode node) {
        if (absent(node)) {
            return null;
        }
        if (node.isValueNode()) {
            return node.asText();
        }
        return compact(node);
    }

    private String compact(JsonNode node) {
        if (node == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(node);
        } catch (Exception e) {
            return node.toString();
        }
    }

    private static String normalizeEntityType(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private static String normalizeAuditTab(String tab) {
        if (tab == null) {
            return "approval";
        }
        String value = tab.trim().toLowerCase(Locale.ROOT);
        return ("approval".equals(value) || "diff".equals(value) || "lineage".equals(value))
            ? value : "approval";
    }

    // ---------------------------------------------------------------------
    // Config / manifest
    // ---------------------------------------------------------------------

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

    private static String bucketOf(Lot lot, StockBalance b) {
        if (b.lotId == null || lot == null || lot.expiryDate == null) {
            return "NO_EXPIRY";
        }
        long days = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), lot.expiryDate);
        return days < 0 ? "EXPIRED" : days <= 30 ? "0_30" : days <= 90 ? "31_90" : "OVER_90";
    }

    /** `q` is a tenant-scoped text search over code/name fields already loaded for the page. */
    private static boolean matchesBalanceQuery(StockBalance b, Sku sku, Lot lot, Warehouse warehouse,
                                               String needle) {
        return (sku != null && (contains(needle, sku.skuCode) || contains(needle, sku.name)))
            || (lot != null && contains(needle, lot.lotNo))
            || (warehouse != null && (contains(needle, warehouse.code) || contains(needle, warehouse.name)));
    }

    private static boolean contains(String needle, String value) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
