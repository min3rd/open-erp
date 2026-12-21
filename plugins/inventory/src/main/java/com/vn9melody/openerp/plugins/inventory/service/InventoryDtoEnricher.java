package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.OrganizationDirectoryPort;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.inventory.api.InventoryActiveStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryPeriodStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.BinDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.BranchOptionDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.BranchOptionsDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.LotDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.PeriodLockDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.PickingSuggestionDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.SerialDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.SkuDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.StockBalanceDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.StockCardEntryDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.StocktakeLineDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.StocktakeSessionDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.TransferDiscrepancyDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.VoucherDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.VoucherLineDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.WarehouseDto;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryAuditLog;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucher;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucherLine;
import com.vn9melody.openerp.plugins.inventory.entity.Lot;
import com.vn9melody.openerp.plugins.inventory.entity.PeriodLock;
import com.vn9melody.openerp.plugins.inventory.entity.Serial;
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.SkuUom;
import com.vn9melody.openerp.plugins.inventory.entity.StockBalance;
import com.vn9melody.openerp.plugins.inventory.entity.StockLedgerEntry;
import com.vn9melody.openerp.plugins.inventory.entity.StocktakeLine;
import com.vn9melody.openerp.plugins.inventory.entity.StocktakeSession;
import com.vn9melody.openerp.plugins.inventory.entity.TransferDiscrepancy;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseBin;
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseRack;
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseZone;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryAuditLogRepository;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherLineRepository;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherRepository;
import com.vn9melody.openerp.plugins.inventory.repository.LotRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuUomRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseBinRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseRackRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseZoneRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * DES-API-S13-003 0.3 — batch enrichment for additive DTO fields.
 * Every query is tenant-scoped and batched per page (no N+1, no cross-plugin REST).
 * Optional SDK ports enrich branch/user display names with a null fallback.
 * Must be called inside an active tenant transaction (InventoryTx.run), except
 * port-only methods ({@link #activeBranchOptions()}).
 */
@ApplicationScoped
public class InventoryDtoEnricher {

    private static final int PORT_PAGE_SIZE = 200;
    private static final int PORT_MAX_PAGES = 50;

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
    InventoryVoucherRepository vouchers;
    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseBinRepository bins;
    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseZoneRepository zones;
    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseRackRepository racks;
    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryAuditLogRepository auditLogs;
    @Inject
    Instance<OrganizationDirectoryPort> organization;
    @Inject
    Instance<EmployeeDirectoryPort> employees;

    public record BranchInfo(UUID id, String code, String name) {}

    // ---------------------------------------------------------------------
    // Optional SDK ports (fallback null / available=false, never 5xx)
    // ---------------------------------------------------------------------

    private OrganizationDirectoryPort organizationPort() {
        try {
            return organization == null || organization.isUnsatisfied() ? null : organization.get();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private EmployeeDirectoryPort employeePort() {
        try {
            return employees == null || employees.isUnsatisfied() ? null : employees.get();
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** PageThrough all branch rows; null when the port is unavailable or fails. */
    public List<OrganizationDirectoryPort.BranchView> branchRows() {
        return branchRows(null);
    }

    private List<OrganizationDirectoryPort.BranchView> branchRows(String status) {
        OrganizationDirectoryPort port = organizationPort();
        if (port == null) {
            return null;
        }
        try {
            List<OrganizationDirectoryPort.BranchView> out = new ArrayList<>();
            for (int page = 0; page < PORT_MAX_PAGES; page++) {
                PageResult<OrganizationDirectoryPort.BranchView> result =
                    port.listBranches(status, page, PORT_PAGE_SIZE);
                if (result == null) {
                    break;
                }
                if (result.items() != null) {
                    out.addAll(result.items());
                }
                int totalPages = result.totalPages();
                if (result.items() == null || result.items().isEmpty()
                    || page + 1 >= totalPages) {
                    break;
                }
            }
            return out;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Display branch map; empty when the port is unavailable (fallback null). */
    public Map<UUID, BranchInfo> branchMap() {
        List<OrganizationDirectoryPort.BranchView> rows = branchRows();
        if (rows == null) {
            return Map.of();
        }
        Map<UUID, BranchInfo> out = new LinkedHashMap<>();
        for (OrganizationDirectoryPort.BranchView row : rows) {
            if (row != null && row.id() != null) {
                out.put(row.id(), new BranchInfo(row.id(), row.code(), row.name()));
            }
        }
        return out;
    }

    /** DES-API §5.11 branches options — ACTIVE branches sorted by code; unavailable → available=false. */
    public BranchOptionsDto activeBranchOptions() {
        List<OrganizationDirectoryPort.BranchView> rows = branchRows("ACTIVE");
        if (rows == null) {
            return new BranchOptionsDto(false, List.of());
        }
        Map<UUID, BranchOptionDto> unique = new LinkedHashMap<>();
        for (OrganizationDirectoryPort.BranchView row : rows) {
            if (row == null || row.id() == null) {
                continue;
            }
            if (row.status() != null && !"ACTIVE".equalsIgnoreCase(row.status())) {
                continue;
            }
            unique.putIfAbsent(row.id(), new BranchOptionDto(row.id(), row.code(), row.name()));
        }
        List<BranchOptionDto> items = new ArrayList<>(unique.values());
        items.sort(Comparator.comparing(BranchOptionDto::code,
            Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(BranchOptionDto::id, Comparator.nullsLast(Comparator.naturalOrder())));
        return new BranchOptionsDto(true, items);
    }

    /** Display name lookup for actors/checkers; missing port or errors fall back to null. */
    public Map<UUID, String> employeeNames(Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        Set<UUID> wanted = new LinkedHashSet<>();
        for (UUID id : ids) {
            if (id != null) {
                wanted.add(id);
            }
        }
        if (wanted.isEmpty()) {
            return Map.of();
        }
        Map<UUID, String> out = new HashMap<>();
        EmployeeDirectoryPort port = employeePort();
        if (port == null) {
            return out;
        }
        try {
            for (int page = 0; page < PORT_MAX_PAGES && out.size() < wanted.size(); page++) {
                PageResult<EmployeeDirectoryPort.EmployeeIdentityView> result =
                    port.listIdentities(null, page, PORT_PAGE_SIZE);
                if (result == null || result.items() == null || result.items().isEmpty()) {
                    break;
                }
                for (EmployeeDirectoryPort.EmployeeIdentityView row : result.items()) {
                    if (row != null && row.userId() != null && wanted.contains(row.userId())
                        && row.fullName() != null && !row.fullName().isBlank()) {
                        out.put(row.userId(), row.fullName());
                    }
                }
                if (page + 1 >= result.totalPages()) {
                    break;
                }
            }
        } catch (RuntimeException ignored) {
            // fall through to direct lookups
        }
        for (UUID id : wanted) {
            if (out.containsKey(id)) {
                continue;
            }
            try {
                port.findIdentityByUserId(id).ifPresent(identity -> {
                    if (identity != null && identity.fullName() != null
                        && !identity.fullName().isBlank()) {
                        out.put(id, identity.fullName());
                    }
                });
            } catch (RuntimeException ignored) {
                // fallback null
            }
        }
        return out;
    }

    // ---------------------------------------------------------------------
    // Warehouse / Bin / SKU / Lot / Serial
    // ---------------------------------------------------------------------

    public WarehouseDto warehouseDto(UUID tenantId, Warehouse w) {
        return warehouseDtos(tenantId, List.of(w)).get(0);
    }

    public List<WarehouseDto> warehouseDtos(UUID tenantId, List<Warehouse> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<UUID, BranchInfo> branchMap = branchMap();
        return rows.stream().map(w -> {
            BranchInfo branch = w.branchId == null ? null : branchMap.get(w.branchId);
            return new WarehouseDto(w.id, w.branchId, w.code, w.name, w.warehouseType, w.binMode,
                w.isActive, w.allowNegativeStock, w.requireQc, w.formVersion, w.customFieldsData,
                branch == null ? null : branch.name(), activeStatus(w.isActive),
                branch == null ? null : branch.code(), w.latitude, w.longitude, w.address);
        }).toList();
    }

    public BinDto binDto(UUID tenantId, WarehouseBin b) {
        return binDtos(tenantId, List.of(b)).get(0);
    }

    public List<BinDto> binDtos(UUID tenantId, List<WarehouseBin> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<UUID> zoneIds = new HashSet<>();
        Set<UUID> rackIds = new HashSet<>();
        Set<UUID> binIds = new HashSet<>();
        for (WarehouseBin b : rows) {
            addIfPresent(zoneIds, b.zoneId);
            addIfPresent(rackIds, b.rackId);
            addIfPresent(binIds, b.id);
        }
        Map<UUID, WarehouseZone> zoneMap = new HashMap<>();
        if (!zoneIds.isEmpty()) {
            for (WarehouseZone z : zones.find("tenantId = ?1 and id in ?2", tenantId, zoneIds).list()) {
                zoneMap.put(z.id, z);
            }
        }
        Map<UUID, WarehouseRack> rackMap = new HashMap<>();
        if (!rackIds.isEmpty()) {
            for (WarehouseRack r : racks.find("tenantId = ?1 and id in ?2", tenantId, rackIds).list()) {
                rackMap.put(r.id, r);
            }
        }
        Map<UUID, InventoryAuditLog> latest = latestBinAudits(tenantId, binIds);
        return rows.stream().map(b -> {
            WarehouseZone z = b.zoneId == null ? null : zoneMap.get(b.zoneId);
            WarehouseRack r = b.rackId == null ? null : rackMap.get(b.rackId);
            InventoryAuditLog audit = latest.get(b.id);
            String name = b.name != null && !b.name.isBlank() ? b.name : b.code;
            return new BinDto(b.id, b.warehouseId, b.code, b.isFrozen, b.isDefault,
                name, b.zoneId, b.rackId,
                z == null ? null : z.code, r == null ? null : r.code,
                audit == null ? null : audit.reason,
                audit == null ? null : audit.createdAt,
                z == null ? null : z.name, r == null ? null : r.name,
                b.isActive, b.gridRow, b.gridCol, b.gridLevel);
        }).toList();
    }

    /** Latest STATUS_CHANGE audit with a reason for each bin (DES-DB §3.1). */
    private Map<UUID, InventoryAuditLog> latestBinAudits(UUID tenantId, Set<UUID> binIds) {
        if (binIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, InventoryAuditLog> out = new HashMap<>();
        List<InventoryAuditLog> rows = auditLogs.find(
                "tenantId = ?1 and entityType = ?2 and action = ?3 and entityId in ?4 "
                + "and reason is not null order by createdAt desc, id desc",
                tenantId, "WAREHOUSE_BIN", "STATUS_CHANGE", binIds).list();
        for (InventoryAuditLog row : rows) {
            out.putIfAbsent(row.entityId, row);
        }
        return out;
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
                baseUom, null, activeStatus(s.isActive), s.barcode, s.nameEn);
        }).toList();
    }

    public List<LotDto> lotDtos(UUID tenantId, List<Lot> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<UUID> skuIds = new HashSet<>();
        for (Lot l : rows) {
            addIfPresent(skuIds, l.skuId);
        }
        Map<UUID, Sku> skuMap = skusById(tenantId, skuIds);
        return rows.stream().map(l -> {
            Sku sku = skuMap.get(l.skuId);
            return new LotDto(l.id, l.skuId, l.lotNo, l.expiryDate, l.qcStatus, l.unitCost,
                sku == null ? null : sku.skuCode, sku == null ? null : sku.name);
        }).toList();
    }

    public List<SerialDto> serialDtos(UUID tenantId, List<Serial> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<UUID> skuIds = new HashSet<>();
        Set<UUID> warehouseIds = new HashSet<>();
        for (Serial s : rows) {
            addIfPresent(skuIds, s.skuId);
            addIfPresent(warehouseIds, s.currentWarehouseId);
        }
        Map<UUID, Sku> skuMap = skusById(tenantId, skuIds);
        Map<UUID, Warehouse> whMap = warehousesById(tenantId, warehouseIds);
        return rows.stream().map(s -> {
            Sku sku = skuMap.get(s.skuId);
            Warehouse wh = s.currentWarehouseId == null ? null : whMap.get(s.currentWarehouseId);
            return new SerialDto(s.id, s.skuId, s.serialNo, s.status, s.currentWarehouseId,
                sku == null ? null : sku.skuCode, sku == null ? null : sku.name,
                wh == null ? null : wh.code, wh == null ? null : wh.name);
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
        Set<UUID> binIds = new HashSet<>();
        for (StockBalance b : rows) {
            addIfPresent(warehouseIds, b.warehouseId);
            addIfPresent(skuIds, b.skuId);
            addIfPresent(lotIds, b.lotId);
            addIfPresent(binIds, b.binId);
        }
        Map<UUID, Warehouse> whMap = warehousesById(tenantId, warehouseIds);
        Map<UUID, Sku> skuMap = skusById(tenantId, skuIds);
        Map<UUID, Lot> lotMap = lotsById(tenantId, lotIds);
        Map<UUID, WarehouseBin> binMap = binsById(tenantId, binIds);
        return rows.stream().map(b -> {
            Warehouse wh = whMap.get(b.warehouseId);
            Sku sku = skuMap.get(b.skuId);
            Lot lot = b.lotId == null ? null : lotMap.get(b.lotId);
            WarehouseBin bin = b.binId == null ? null : binMap.get(b.binId);
            return new StockBalanceDto(b.id, b.warehouseId, b.binId, b.skuId, b.lotId,
                nz(b.onHandQty), nz(b.reservedQty), nz(b.availableQty), nz(b.inTransitQty), nz(b.incomingQty),
                cost ? b.avcoCost : null, cost ? b.stockValue : null,
                wh == null ? null : wh.code,
                sku == null ? null : sku.skuCode,
                sku == null ? null : sku.name,
                lot == null ? null : lot.lotNo,
                bin == null ? null : bin.code,
                wh == null ? null : wh.name,
                bin == null ? null : displayName(bin.name, bin.code));
        }).toList();
    }

    // ---------------------------------------------------------------------
    // Vouchers & lines
    // ---------------------------------------------------------------------

    public VoucherDto voucherDto(UUID tenantId, InventoryVoucher voucher) {
        return voucherDtos(tenantId, List.of(voucher)).get(0);
    }

    public List<VoucherDto> voucherDtos(UUID tenantId, List<InventoryVoucher> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<UUID> warehouseIds = new HashSet<>();
        Set<UUID> transferInTransitIds = new HashSet<>();
        Set<UUID> voucherIds = new HashSet<>();
        for (InventoryVoucher v : rows) {
            addIfPresent(warehouseIds, v.fromWarehouseId);
            addIfPresent(warehouseIds, v.toWarehouseId);
            addIfPresent(voucherIds, v.id);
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
        // DES-API §14 A1 — reversal_voucher_id computed from reversalOfId (no new column).
        Map<UUID, UUID> reversalByOriginal = new HashMap<>();
        if (!voucherIds.isEmpty()) {
            List<InventoryVoucher> reversals = vouchers.find(
                    "tenantId = ?1 and reversalOfId in ?2 order by createdAt asc, id asc",
                    tenantId, voucherIds).list();
            for (InventoryVoucher r : reversals) {
                reversalByOriginal.putIfAbsent(r.reversalOfId, r.id);
            }
        }
        return rows.stream().map(v -> {
            UUID whId = warehouseIdOf(v);
            String whCode = whId == null || whMap.get(whId) == null ? null : whMap.get(whId).code;
            String fromCode = v.fromWarehouseId == null || whMap.get(v.fromWarehouseId) == null
                ? null : whMap.get(v.fromWarehouseId).code;
            String toCode = v.toWarehouseId == null || whMap.get(v.toWarehouseId) == null
                ? null : whMap.get(v.toWarehouseId).code;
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
            String whName = whId == null || whMap.get(whId) == null ? null : whMap.get(whId).name;
            return new VoucherDto(v.id, v.voucherNo, v.voucherType, v.status, v.postingAt,
                v.formVersion, v.customFieldsData, whId, whCode, v.referenceCode,
                v.fromWarehouseId, v.toWarehouseId, fromCode, toCode, transitQty, direction,
                toName, fromName, v.parentVoucherId, v.reversalOfId,
                reversalByOriginal.get(v.id), whName);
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
        Set<UUID> binIds = new HashSet<>();
        for (InventoryVoucherLine l : rows) {
            addIfPresent(skuIds, l.skuId);
            addIfPresent(lotIds, l.lotId);
            addIfPresent(binIds, l.binId);
        }
        Map<UUID, Sku> skuMap = skusById(tenantId, skuIds);
        Map<UUID, Lot> lotMap = lotsById(tenantId, lotIds);
        Map<UUID, WarehouseBin> binMap = binsById(tenantId, binIds);
        Map<UomKey, String> uomCodes = new HashMap<>();
        if (!skuIds.isEmpty()) {
            for (SkuUom u : skuUoms.find("tenantId = ?1 and skuId in ?2", tenantId, skuIds).list()) {
                if (u.uomId != null) {
                    uomCodes.put(new UomKey(u.skuId, u.uomId), u.uomCode);
                }
            }
        }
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
            WarehouseBin bin = l.binId == null ? null : binMap.get(l.binId);
            String uomCode = l.uomId == null ? null : uomCodes.get(new UomKey(l.skuId, l.uomId));
            return new VoucherLineDto(l.id, l.skuId, l.qty, l.baseQty, l.expectedQty, l.actualQty, l.receivedQty,
                l.voucherId, l.lineNo, l.uomId, sku == null ? null : sku.skuCode,
                l.lotId, lotNo, expiryDate, l.binId, l.serialIds,
                uomCode, bin == null ? null : bin.code,
                sku == null ? null : sku.name, l.qcStatus, l.backorderVoucherId,
                sku == null ? null : sku.trackingMode,
                bin == null ? null : displayName(bin.name, bin.code));
        }).toList();
    }

    // ---------------------------------------------------------------------
    // Stocktakes
    // ---------------------------------------------------------------------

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
                s.snapshotAt, wh == null ? null : wh.name, wh == null ? null : wh.code,
                s.scopeType);
        }).toList();
    }

    public List<StocktakeLineDto> stocktakeLineDtos(UUID tenantId, List<StocktakeLine> rows,
                                                    boolean blind) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<UUID> skuIds = new HashSet<>();
        Set<UUID> lotIds = new HashSet<>();
        Set<UUID> binIds = new HashSet<>();
        for (StocktakeLine l : rows) {
            addIfPresent(skuIds, l.skuId);
            addIfPresent(lotIds, l.lotId);
            addIfPresent(binIds, l.binId);
        }
        Map<UUID, Sku> skuMap = skusById(tenantId, skuIds);
        Map<UUID, Lot> lotMap = lotsById(tenantId, lotIds);
        Map<UUID, WarehouseBin> binMap = binsById(tenantId, binIds);
        Map<UUID, String> baseUomCode = new HashMap<>();
        if (!skuIds.isEmpty()) {
            for (SkuUom u : skuUoms.find("tenantId = ?1 and skuId in ?2", tenantId, skuIds).list()) {
                Sku sku = skuMap.get(u.skuId);
                if (sku == null) {
                    continue;
                }
                boolean isBaseRow = u.isBase || (u.uomId != null && u.uomId.equals(sku.baseUomId));
                if (isBaseRow) {
                    baseUomCode.putIfAbsent(u.skuId, u.uomCode);
                }
            }
        }
        return rows.stream().map(l -> {
            Sku sku = skuMap.get(l.skuId);
            Lot lot = l.lotId == null ? null : lotMap.get(l.lotId);
            WarehouseBin bin = l.binId == null ? null : binMap.get(l.binId);
            BigDecimal system = blind ? null : l.systemQty;
            BigDecimal counted = l.countedQty == null ? BigDecimal.ZERO : l.countedQty;
            BigDecimal variance = blind ? null
                : counted.subtract(l.systemQty == null ? BigDecimal.ZERO : l.systemQty);
            return new StocktakeLineDto(l.id, l.skuId,
                sku == null ? null : sku.skuCode,
                sku == null ? null : sku.name,
                sku == null ? null : baseUomCode.get(sku.id),
                l.lotId, lot == null ? null : lot.lotNo,
                l.binId, bin == null ? null : bin.code,
                system, counted, variance,
                bin == null ? null : displayName(bin.name, bin.code));
        }).toList();
    }

    // ---------------------------------------------------------------------
    // Period locks
    // ---------------------------------------------------------------------

    public PeriodLockDto periodLockDto(UUID tenantId, PeriodLock p) {
        return periodLockDtos(tenantId, List.of(p)).get(0);
    }

    public List<PeriodLockDto> periodLockDtos(UUID tenantId, List<PeriodLock> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<UUID> userIds = new LinkedHashSet<>();
        for (PeriodLock p : rows) {
            addIfPresent(userIds, p.closedBy);
            addIfPresent(userIds, p.unlockApproverId);
        }
        Map<UUID, String> names = employeeNames(userIds);
        return rows.stream().map(p -> new PeriodLockDto(p.id, p.periodMonth, p.closedUntil, p.closedBy,
            p.unlockedAt == null ? InventoryPeriodStatus.ACTIVE : InventoryPeriodStatus.UNLOCKED,
            p.unlockedAt, p.unlockApproverId,
            p.unlockApproverId == null ? null : names.get(p.unlockApproverId),
            p.closedAt, p.unlockReason,
            p.closedBy == null ? null : names.get(p.closedBy))).toList();
    }

    // ---------------------------------------------------------------------
    // Transfer discrepancies
    // ---------------------------------------------------------------------

    public List<TransferDiscrepancyDto> discrepancyDtos(UUID tenantId, List<TransferDiscrepancy> rows) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<UUID> lineIds = new HashSet<>();
        Set<UUID> skuIds = new HashSet<>();
        Set<UUID> lotIds = new HashSet<>();
        Set<UUID> actorIds = new LinkedHashSet<>();
        for (TransferDiscrepancy d : rows) {
            addIfPresent(lineIds, d.lineId);
            addIfPresent(actorIds, d.resolvedBy);
        }
        Map<UUID, InventoryVoucherLine> lineMap = new HashMap<>();
        if (!lineIds.isEmpty()) {
            for (InventoryVoucherLine l : voucherLines.find(
                    "tenantId = ?1 and id in ?2", tenantId, lineIds).list()) {
                lineMap.put(l.id, l);
                addIfPresent(skuIds, l.skuId);
                addIfPresent(lotIds, l.lotId);
            }
        }
        Map<UUID, Sku> skuMap = skusById(tenantId, skuIds);
        Map<UUID, Lot> lotMap = lotsById(tenantId, lotIds);
        Map<UUID, String> names = employeeNames(actorIds);
        return rows.stream().map(d -> {
            InventoryVoucherLine line = d.lineId == null ? null : lineMap.get(d.lineId);
            UUID skuId = line == null ? null : line.skuId;
            Sku sku = skuId == null ? null : skuMap.get(skuId);
            UUID lotId = line == null ? null : line.lotId;
            Lot lot = lotId == null ? null : lotMap.get(lotId);
            return new TransferDiscrepancyDto(d.id, d.voucherId, d.lineId,
                line == null ? null : line.lineNo, skuId,
                sku == null ? null : sku.skuCode, lotId, lot == null ? null : lot.lotNo,
                d.dispatchedQty, d.receivedQty, d.damagedQty, d.discrepancyQty,
                d.reasonCode, d.resolutionStatus, d.resolvedAt,
                d.resolvedBy == null ? null : names.get(d.resolvedBy),
                sku == null ? null : sku.name);
        }).toList();
    }

    // ---------------------------------------------------------------------
    // Picking suggestions (DES-UI 0.6 §14.3.1 #3)
    // ---------------------------------------------------------------------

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
                lot == null ? null : lot.lotNo, bin == null ? null : bin.code,
                bin == null ? null : displayName(bin.name, bin.code));
        }).toList();
    }

    public Map<UUID, String> skuCodes(UUID tenantId, Collection<UUID> ids) {
        Map<UUID, String> out = new HashMap<>();
        for (Map.Entry<UUID, Sku> e : skusById(tenantId, new HashSet<>(ids)).entrySet()) {
            out.put(e.getKey(), e.getValue().skuCode);
        }
        return out;
    }

    /**
     * Rework 5 / DES-API-S13-004 §5.1 — batch-enrich stock card rows (no N+1):
     * 4 id-set queries per page (skus, warehouses, bins, lots).
     */
    public List<StockCardEntryDto> stockCardDtos(UUID tenantId, List<StockLedgerEntry> rows,
                                                 boolean cost) {
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<UUID> skuIds = new HashSet<>();
        Set<UUID> warehouseIds = new HashSet<>();
        Set<UUID> binIds = new HashSet<>();
        Set<UUID> lotIds = new HashSet<>();
        for (StockLedgerEntry e : rows) {
            addIfPresent(skuIds, e.skuId);
            addIfPresent(warehouseIds, e.warehouseId);
            addIfPresent(binIds, e.binId);
            addIfPresent(lotIds, e.lotId);
        }
        Map<UUID, Sku> skuMap = skusById(tenantId, skuIds);
        Map<UUID, Warehouse> whMap = warehousesById(tenantId, warehouseIds);
        Map<UUID, WarehouseBin> binMap = binsById(tenantId, binIds);
        Map<UUID, Lot> lotMap = lotsById(tenantId, lotIds);
        return rows.stream().map(e -> {
            Sku sku = e.skuId == null ? null : skuMap.get(e.skuId);
            Warehouse wh = e.warehouseId == null ? null : whMap.get(e.warehouseId);
            WarehouseBin bin = e.binId == null ? null : binMap.get(e.binId);
            Lot lot = e.lotId == null ? null : lotMap.get(e.lotId);
            BigDecimal after = e.qtyAfter;
            BigDecimal before = nz(after).subtract(nz(e.qtyDelta));
            return new StockCardEntryDto(e.id, e.postingAt,
                e.movementType == null ? null : e.movementType.name(),
                e.referenceCode, e.qtyDelta, after, cost ? e.unitCost : null,
                before, after,
                sku == null ? null : sku.skuCode,
                sku == null ? null : sku.name,
                wh == null ? null : wh.code,
                wh == null ? null : wh.name,
                bin == null ? null : bin.code,
                bin == null ? null : displayName(bin.name, bin.code),
                lot == null ? null : lot.lotNo);
        }).toList();
    }

    private static String displayName(String name, String code) {
        return name != null && !name.isBlank() ? name : code;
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

    private record UomKey(UUID skuId, UUID uomId) {}
}
