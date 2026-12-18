package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugins.inventory.api.InventoryActiveStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryPeriodStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.BinDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.PickingSuggestionDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.PeriodLockDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.SkuDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.StockBalanceDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.StocktakeSessionDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.VoucherDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.VoucherLineDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.WarehouseDto;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucher;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucherLine;
import com.vn9melody.openerp.plugins.inventory.entity.Lot;
import com.vn9melody.openerp.plugins.inventory.entity.PeriodLock;
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.SkuUom;
import com.vn9melody.openerp.plugins.inventory.entity.StockBalance;
import com.vn9melody.openerp.plugins.inventory.entity.StocktakeSession;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseBin;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherLineRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseBinRepository;
import com.vn9melody.openerp.plugins.inventory.repository.LotRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuUomRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * DES-API-S13-001 §3.1 (BUG-354) — batch enrichment for additive DTO fields.
 * Every query is tenant-scoped and batched per page (no N+1, no cross-plugin REST).
 * Must be called inside an active tenant transaction (InventoryTx.run).
 */
@ApplicationScoped
public class InventoryDtoEnricher {

    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseRepository warehouses;
    @Inject
    @PersistenceUnit("pu-inventory")
    SkuRepository skus;
    @Inject
    @PersistenceUnit("pu-inventory")
    LotRepository lots;
    @Inject
    @PersistenceUnit("pu-inventory")
    SkuUomRepository skuUoms;
    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryVoucherLineRepository voucherLines;
    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseBinRepository bins;

    public WarehouseDto warehouseDto(Warehouse w) {
        return new WarehouseDto(w.id, w.branchId, w.code, w.name, w.warehouseType, w.binMode,
            w.isActive, w.allowNegativeStock, w.requireQc, w.formVersion, w.customFieldsData,
            null, activeStatus(w.isActive));
    }

    public List<WarehouseDto> warehouseDtos(List<Warehouse> rows) {
        return rows.stream().map(this::warehouseDto).toList();
    }

    public BinDto binDto(WarehouseBin b) {
        String name = b.name != null && !b.name.isBlank() ? b.name : b.code;
        return new BinDto(b.id, b.warehouseId, b.code, b.isFrozen, b.isDefault,
            name, b.zoneId, b.rackId);
    }

    public SkuDto skuDto(UUID tenantId, Sku sku) {
        return skuDtos(tenantId, List.of(sku)).get(0);
    }

    public List<SkuDto> skuDtos(UUID tenantId, List<Sku> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<UUID> ids = new HashSet<>();
        for (Sku s : rows) {
            ids.add(s.id);
        }
        List<SkuUom> uoms = skuUoms.find("tenantId = ?1 and skuId in ?2", tenantId, ids).list();
        Map<UUID, List<SkuUom>> bySku = new HashMap<>();
        for (SkuUom u : uoms) {
            bySku.computeIfAbsent(u.skuId, k -> new ArrayList<>()).add(u);
        }
        return rows.stream().map(s -> {
            List<SkuUom> list = bySku.getOrDefault(s.id, List.of());
            SkuUom chosen = null;
            for (SkuUom u : list) {
                if (u.isBase) {
                    chosen = u;
                    break;
                }
            }
            if (chosen == null) {
                for (SkuUom u : list) {
                    if (u.uomId != null && u.uomId.equals(s.baseUomId)) {
                        chosen = u;
                        break;
                    }
                }
            }
            String baseUom = chosen == null ? null : chosen.uomCode;
            return new SkuDto(s.id, s.skuCode, s.name, s.trackingMode, s.baseUomId, s.minQty,
                s.maxQty, s.safetyStock, s.isActive, s.formVersion, s.customFieldsData,
                baseUom, null, activeStatus(s.isActive));
        }).toList();
    }

    public StockBalanceDto balanceDto(UUID tenantId, StockBalance b, boolean cost) {
        return balanceDtos(tenantId, List.of(b), cost).get(0);
    }

    public List<StockBalanceDto> balanceDtos(UUID tenantId, List<StockBalance> rows, boolean cost) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<UUID> warehouseIds = new HashSet<>();
        Set<UUID> skuIds = new HashSet<>();
        Set<UUID> lotIds = new HashSet<>();
        for (StockBalance b : rows) {
            addIfPresent(warehouseIds, b.warehouseId);
            addIfPresent(skuIds, b.skuId);
            addIfPresent(lotIds, b.lotId);
        }
        Map<UUID, Warehouse> whMap = warehousesById(tenantId, warehouseIds);
        Map<UUID, Sku> skuMap = skusById(tenantId, skuIds);
        Map<UUID, Lot> lotMap = lotsById(tenantId, lotIds);
        return rows.stream().map(b -> {
            Warehouse wh = whMap.get(b.warehouseId);
            Sku sku = skuMap.get(b.skuId);
            Lot lot = b.lotId == null ? null : lotMap.get(b.lotId);
            return new StockBalanceDto(b.id, b.warehouseId, b.binId, b.skuId, b.lotId,
                nz(b.onHandQty), nz(b.reservedQty), nz(b.availableQty), nz(b.inTransitQty), nz(b.incomingQty),
                cost ? b.avcoCost : null, cost ? b.stockValue : null,
                wh == null ? null : wh.code,
                sku == null ? null : sku.skuCode,
                sku == null ? null : sku.name,
                lot == null ? null : lot.lotNo);
        }).toList();
    }

    public VoucherDto voucherDto(UUID tenantId, InventoryVoucher voucher) {
        return voucherDtos(tenantId, List.of(voucher)).get(0);
    }

    public List<VoucherDto> voucherDtos(UUID tenantId, List<InventoryVoucher> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<UUID> warehouseIds = new HashSet<>();
        Set<UUID> transferInTransitIds = new HashSet<>();
        for (InventoryVoucher v : rows) {
            addIfPresent(warehouseIds, v.fromWarehouseId);
            addIfPresent(warehouseIds, v.toWarehouseId);
            if (v.status == InventoryVoucherStatus.IN_TRANSIT
                && (v.voucherType == InventoryVoucherType.TRANSFER_IN
                    || v.voucherType == InventoryVoucherType.TRANSFER_OUT)) {
                addIfPresent(transferInTransitIds, v.id);
            }
        }
        Map<UUID, Warehouse> whMap = warehousesById(tenantId, warehouseIds);
        Map<UUID, BigDecimal> inTransit = new HashMap<>();
        if (!transferInTransitIds.isEmpty()) {
            List<InventoryVoucherLine> lines = voucherLines.find(
                "tenantId = ?1 and voucherId in ?2", tenantId, transferInTransitIds).list();
            for (InventoryVoucherLine l : lines) {
                BigDecimal base = nz(l.baseQty);
                BigDecimal received = l.receivedQty == null ? BigDecimal.ZERO : l.receivedQty;
                inTransit.merge(l.voucherId, base.subtract(received), BigDecimal::add);
            }
        }
        return rows.stream().map(v -> {
            UUID whId = warehouseIdOf(v);
            String whCode = whId == null || whMap.get(whId) == null ? null : whMap.get(whId).code;
            String fromCode = v.fromWarehouseId == null || whMap.get(v.fromWarehouseId) == null
                ? null : whMap.get(v.fromWarehouseId).code;
            String toCode = v.toWarehouseId == null || whMap.get(v.toWarehouseId) == null
                ? null : whMap.get(v.toWarehouseId).code;
            // DES-UI 0.6 §14.2 additive display names, tenant-scoped via whMap.
            String fromName = v.fromWarehouseId == null || whMap.get(v.fromWarehouseId) == null
                ? null : whMap.get(v.fromWarehouseId).name;
            String toName = v.toWarehouseId == null || whMap.get(v.toWarehouseId) == null
                ? null : whMap.get(v.toWarehouseId).name;
            BigDecimal transitQty = (v.status == InventoryVoucherStatus.IN_TRANSIT
                && (v.voucherType == InventoryVoucherType.TRANSFER_IN
                    || v.voucherType == InventoryVoucherType.TRANSFER_OUT))
                ? inTransit.getOrDefault(v.id, BigDecimal.ZERO)
                : BigDecimal.ZERO;
            String direction = v.voucherType == InventoryVoucherType.TRANSFER_IN ? "incoming"
                : v.voucherType == InventoryVoucherType.TRANSFER_OUT ? "outgoing" : null;
            return new VoucherDto(v.id, v.voucherNo, v.voucherType, v.status, v.postingAt,
                v.formVersion, v.customFieldsData, whId, whCode, v.referenceCode,
                v.fromWarehouseId, v.toWarehouseId, fromCode, toCode, transitQty, direction,
                toName, fromName);
        }).toList();
    }

    public VoucherLineDto lineDto(UUID tenantId, InventoryVoucherLine line) {
        return lineDtos(tenantId, List.of(line)).get(0);
    }

    public List<VoucherLineDto> lineDtos(UUID tenantId, List<InventoryVoucherLine> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<UUID> skuIds = new HashSet<>();
        Set<UUID> lotIds = new HashSet<>();
        for (InventoryVoucherLine l : rows) {
            addIfPresent(skuIds, l.skuId);
            addIfPresent(lotIds, l.lotId);
        }
        Map<UUID, Sku> skuMap = skusById(tenantId, skuIds);
        Map<UUID, Lot> lotMap = lotsById(tenantId, lotIds);
        return rows.stream().map(l -> {
            Sku sku = skuMap.get(l.skuId);
            String lotNo = l.lotNo;
            LocalDate expiryDate = l.expiryDate;
            if (l.lotId != null) {
                Lot lot = lotMap.get(l.lotId);
                if (lot != null) {
                    if (lotNo == null || lotNo.isBlank()) {
                        lotNo = lot.lotNo;
                    }
                    if (expiryDate == null) {
                        expiryDate = lot.expiryDate;
                    }
                }
            }
            return new VoucherLineDto(l.id, l.skuId, l.qty, l.baseQty, l.expectedQty, l.actualQty, l.receivedQty,
                l.voucherId, l.lineNo, l.uomId, sku == null ? null : sku.skuCode,
                l.lotId, lotNo, expiryDate, l.binId, l.serialIds);
        }).toList();
    }

    public StocktakeSessionDto stocktakeDto(UUID tenantId, StocktakeSession session) {
        return stocktakeDtos(tenantId, List.of(session)).get(0);
    }

    public List<StocktakeSessionDto> stocktakeDtos(UUID tenantId, List<StocktakeSession> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<UUID> whIds = new HashSet<>();
        for (StocktakeSession s : rows) {
            addIfPresent(whIds, s.warehouseId);
        }
        Map<UUID, Warehouse> whMap = warehousesById(tenantId, whIds);
        return rows.stream().map(s -> {
            Warehouse wh = whMap.get(s.warehouseId);
            return new StocktakeSessionDto(s.id, s.sessionNo, s.warehouseId, s.status, s.blindCount,
                s.snapshotAt, wh == null ? null : wh.name, wh == null ? null : wh.code);
        }).toList();
    }

    public PeriodLockDto periodLockDto(PeriodLock p) {
        return new PeriodLockDto(p.id, p.periodMonth, p.closedUntil, p.closedBy,
            p.unlockedAt == null ? InventoryPeriodStatus.ACTIVE : InventoryPeriodStatus.UNLOCKED,
            p.unlockedAt, p.unlockApproverId,
            // No Core user-directory is available inside the plugin schema; null keeps
            // the UUID out of the UI (frontend shows the i18n actor label instead).
            null);
    }

    public List<PeriodLockDto> periodLockDtos(List<PeriodLock> rows) {
        return rows.stream().map(this::periodLockDto).toList();
    }

    /**
     * DES-UI 0.6 §14.3.1 #3 — additive display enrichment for picking suggestions.
     * Reads only this plugin's tenant-scoped, typed repositories (no SQL strings,
     * no cross-plugin REST). Keeps every original record component untouched.
     */
    public List<PickingSuggestionDto> enrichSuggestions(UUID tenantId, List<PickingSuggestionDto> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<UUID> skuIds = new HashSet<>();
        Set<UUID> lotIds = new HashSet<>();
        Set<UUID> binIds = new HashSet<>();
        for (PickingSuggestionDto s : rows) {
            addIfPresent(skuIds, s.skuId());
            addIfPresent(lotIds, s.lotId());
            addIfPresent(binIds, s.binId());
        }
        Map<UUID, Sku> skuMap = skusById(tenantId, skuIds);
        Map<UUID, Lot> lotMap = lotsById(tenantId, lotIds);
        Map<UUID, WarehouseBin> binMap = binsById(tenantId, binIds);
        return rows.stream().map(s -> {
            Sku sku = skuMap.get(s.skuId());
            Lot lot = s.lotId() == null ? null : lotMap.get(s.lotId());
            WarehouseBin bin = s.binId() == null ? null : binMap.get(s.binId());
            return new PickingSuggestionDto(s.skuId(), s.lotId(), s.binId(), s.expiryDate(),
                s.suggestedQty(), sku == null ? null : sku.skuCode, sku == null ? null : sku.name,
                lot == null ? null : lot.lotNo, bin == null ? null : bin.code);
        }).toList();
    }

    public Map<UUID, String> skuCodes(UUID tenantId, Collection<UUID> ids) {
        Map<UUID, String> out = new HashMap<>();
        for (Map.Entry<UUID, Sku> e : skusById(tenantId, new HashSet<>(ids)).entrySet()) {
            out.put(e.getKey(), e.getValue().skuCode);
        }
        return out;
    }

    private static InventoryActiveStatus activeStatus(boolean active) {
        return active ? InventoryActiveStatus.ACTIVE : InventoryActiveStatus.INACTIVE;
    }

    private static UUID warehouseIdOf(InventoryVoucher v) {
        InventoryVoucherType type = v.voucherType;
        if (type == null) {
            return v.toWarehouseId != null ? v.toWarehouseId : v.fromWarehouseId;
        }
        return switch (type) {
            case TRANSFER_IN, TRANSFER_OUT -> null;
            case PURCHASE_IN, RETURN_IN, OPENING_BALANCE, OTHER_IN, STOCKTAKE_GAIN -> v.toWarehouseId;
            case DELIVERY_OUT, INTERNAL_ISSUE, SUPPLIER_RETURN, DISPOSAL_OUT, OTHER_OUT,
                 STOCKTAKE_LOSS -> v.fromWarehouseId;
            default -> v.toWarehouseId != null ? v.toWarehouseId : v.fromWarehouseId;
        };
    }

    private Map<UUID, Warehouse> warehousesById(UUID tenantId, Set<UUID> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<UUID, Warehouse> out = new HashMap<>();
        for (Warehouse w : warehouses.find("tenantId = ?1 and id in ?2", tenantId, ids).list()) {
            out.put(w.id, w);
        }
        return out;
    }

    private Map<UUID, Sku> skusById(UUID tenantId, Set<UUID> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<UUID, Sku> out = new HashMap<>();
        for (Sku s : skus.find("tenantId = ?1 and id in ?2", tenantId, ids).list()) {
            out.put(s.id, s);
        }
        return out;
    }

    private Map<UUID, Lot> lotsById(UUID tenantId, Set<UUID> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<UUID, Lot> out = new HashMap<>();
        for (Lot l : lots.find("tenantId = ?1 and id in ?2", tenantId, ids).list()) {
            out.put(l.id, l);
        }
        return out;
    }

    private Map<UUID, WarehouseBin> binsById(UUID tenantId, Set<UUID> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<UUID, WarehouseBin> out = new HashMap<>();
        for (WarehouseBin b : bins.find("tenantId = ?1 and id in ?2", tenantId, ids).list()) {
            out.put(b.id, b);
        }
        return out;
    }

    private static void addIfPresent(Set<UUID> set, UUID value) {
        if (value != null) {
            set.add(value);
        }
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
