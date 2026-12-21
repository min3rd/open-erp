package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugins.inventory.api.InventoryDiscrepancyResolution;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryLotQcStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryScanMatchType;
import com.vn9melody.openerp.plugins.inventory.api.InventoryStocktakeStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.BranchOptionsDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.ConfigDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.ControlSummaryDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.IssueQueueDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.MapConfigDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.MasterDataChecklistDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.PolicySummaryDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.ReceiptQueueDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.ScanMatchDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.ScanResultDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.StocktakeQueueDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.TransferQueueDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.WarehouseRefDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.WorkspaceOverviewDto;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryAuditLog;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucher;
import com.vn9melody.openerp.plugins.inventory.entity.Lot;
import com.vn9melody.openerp.plugins.inventory.entity.PeriodLock;
import com.vn9melody.openerp.plugins.inventory.entity.Serial;
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.SkuUom;
import com.vn9melody.openerp.plugins.inventory.entity.StocktakeSession;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseBin;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryAuditLogRepository;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherRepository;
import com.vn9melody.openerp.plugins.inventory.repository.LotRepository;
import com.vn9melody.openerp.plugins.inventory.repository.PeriodLockRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SerialRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuUomRepository;
import com.vn9melody.openerp.plugins.inventory.repository.StocktakeSessionRepository;
import com.vn9melody.openerp.plugins.inventory.repository.TransferDiscrepancyRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseBinRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * DES-API-S13-003 0.3 §5.11 + ADR-S13-005 D4/D5 — landing overview, branch options and scan.
 * Read-only; no audit rows are written.
 */
@ApplicationScoped
public class InventoryWorkspaceService {

    /** ADR-S13-005 D3 — the 15 effective inventory permissions (legacy stock:write excluded). */
    public static final List<String> EFFECTIVE_PERMISSIONS = List.of(
        "inventory:warehouse:read",
        "inventory:warehouse:manage",
        "inventory:sku:read",
        "inventory:sku:manage",
        "inventory:stock:read",
        "inventory:reservation:manage",
        "inventory:voucher:read",
        "inventory:voucher:manage",
        "inventory:voucher:post",
        "inventory:voucher:approve",
        "inventory:stocktake:manage",
        "inventory:period:manage",
        "inventory:cost:view",
        "inventory:audit:read",
        "inventory:config:manage");

    private static final List<InventoryVoucherType> RECEIPT_TYPES = List.of(
        InventoryVoucherType.PURCHASE_IN, InventoryVoucherType.RETURN_IN,
        InventoryVoucherType.OPENING_BALANCE, InventoryVoucherType.OTHER_IN,
        InventoryVoucherType.STOCKTAKE_GAIN);

    private static final List<InventoryVoucherType> ISSUE_TYPES = List.of(
        InventoryVoucherType.DELIVERY_OUT, InventoryVoucherType.INTERNAL_ISSUE,
        InventoryVoucherType.SUPPLIER_RETURN, InventoryVoucherType.DISPOSAL_OUT,
        InventoryVoucherType.OTHER_OUT, InventoryVoucherType.STOCKTAKE_LOSS);

    private static final int RECENT_AUDIT_LIMIT = 5;
    private static final int SCAN_LIMIT = 20;
    private static final int SCAN_QUERY_MAX_LENGTH = 128;

    @Inject InventoryTx tx;
    @Inject InventoryPermissionGuard guard;
    @Inject InventoryDtoEnricher enricher;
    @Inject ReportService report;

    // Rework 5 / DES-ARCH-S13-003 §7.1 + BUG-784 — map provider configuration (env-overridable).
    // Default provider: Esri ArcGIS World Street Map raster tiles (ArcGIS REST cache order {z}/{y}/{x})
    // + Photon geocoder (GeoJSON FeatureCollection). Both hosts are reachable without OSM/Nominatim DNS.
    private static final String DEFAULT_TILE_URL =
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}";

    @ConfigProperty(name = "openerp.inventory.map.tile-url-template",
        defaultValue = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}")
    String mapTileUrlTemplate;

    @ConfigProperty(name = "openerp.inventory.map.tile-attribution",
        defaultValue = "Tiles © Esri — Esri, HERE, Garmin, USGS, Intermap, INCREMENT P, NRCan, "
            + "Esri Japan, METI, Esri China (Hong Kong), Esri Korea, Esri (Thailand), NGCC, "
            + "OpenStreetMap contributors, and the GIS User Community")
    String mapTileAttribution;

    @ConfigProperty(name = "openerp.inventory.map.tile-attribution-url",
        defaultValue = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer")
    String mapTileAttributionUrl;

    @ConfigProperty(name = "openerp.inventory.map.max-zoom", defaultValue = "19")
    int mapMaxZoom;

    @ConfigProperty(name = "openerp.inventory.map.geocoder-url",
        defaultValue = "https://photon.komoot.io/api/")
    String mapGeocoderUrl;

    @ConfigProperty(name = "openerp.inventory.map.geocoder-enabled", defaultValue = "true")
    boolean mapGeocoderEnabled;

    /** DES-API-S13-004 §3 — global map config, no tenant data, no audit. */
    public MapConfigDto mapConfig() {
        String tileUrl = blankToNull(mapTileUrlTemplate);
        return new MapConfigDto(tileUrl == null ? DEFAULT_TILE_URL : tileUrl,
            blankToNull(mapTileAttribution), blankToNull(mapTileAttributionUrl), mapMaxZoom,
            mapGeocoderEnabled ? blankToNull(mapGeocoderUrl) : null, mapGeocoderEnabled);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryVoucherRepository vouchers;
    @Inject
    @PersistenceUnit("pu-inventory")
    StocktakeSessionRepository stocktakes;
    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseRepository warehouses;
    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseBinRepository bins;
    @Inject
    @PersistenceUnit("pu-inventory")
    SkuRepository skus;
    @Inject
    @PersistenceUnit("pu-inventory")
    SkuUomRepository skuUoms;
    @Inject
    @PersistenceUnit("pu-inventory")
    LotRepository lots;
    @Inject
    @PersistenceUnit("pu-inventory")
    SerialRepository serials;
    @Inject
    @PersistenceUnit("pu-inventory")
    TransferDiscrepancyRepository discrepancies;
    @Inject
    @PersistenceUnit("pu-inventory")
    PeriodLockRepository periodLocks;
    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryAuditLogRepository auditLogs;

    // ---------------------------------------------------------------------
    // N1 — workspace overview
    // ---------------------------------------------------------------------

    public WorkspaceOverviewDto overview(UUID tenantId, UUID warehouseId) {
        return tx.run(tenantId, () -> {
            WarehouseRefDto warehouseRef = null;
            Set<UUID> scope;
            if (warehouseId != null) {
                Warehouse wh = guard.requireWarehouse(tenantId, warehouseId);
                warehouseRef = new WarehouseRefDto(wh.id, wh.code, wh.name);
                scope = Set.of(wh.id);
            } else {
                scope = guard.warehouseScopeIds(tenantId);
            }
            List<String> permissions = effectivePermissions();
            boolean voucherRead = permissions.contains("inventory:voucher:read");
            boolean warehouseRead = permissions.contains("inventory:warehouse:read");
            boolean skuRead = permissions.contains("inventory:sku:read");
            boolean configManage = permissions.contains("inventory:config:manage");
            boolean periodManage = permissions.contains("inventory:period:manage");
            boolean auditRead = permissions.contains("inventory:audit:read");

            ReceiptQueueDto receipts = voucherRead ? receiptQueue(tenantId, scope) : null;
            IssueQueueDto issues = voucherRead ? issueQueue(tenantId, scope) : null;
            TransferQueueDto transfers = voucherRead ? transferQueue(tenantId, scope) : null;
            StocktakeQueueDto stocktakeQueue = voucherRead ? stocktakeQueue(tenantId, scope) : null;
            MasterDataChecklistDto masterData = (warehouseRead && skuRead)
                ? masterDataChecklist(tenantId, scope) : null;
            PolicySummaryDto policy = configManage ? policySummary(tenantId) : null;
            ControlSummaryDto controls = periodManage ? controlSummary(tenantId) : null;
            List<InventoryAuditLog> auditRows = auditRead
                ? auditLogs.find("tenantId = ?1 order by createdAt desc, id desc", tenantId)
                    .page(0, RECENT_AUDIT_LIMIT).list()
                : null;
            List<com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.AuditLogDto>
                recentAudit = auditRows == null ? null : report.auditDtos(tenantId, auditRows);

            return new WorkspaceOverviewDto(Instant.now(), permissions, warehouseRef, receipts, issues,
                transfers, stocktakeQueue, masterData, policy, controls, recentAudit);
        });
    }

    private List<String> effectivePermissions() {
        Set<String> granted = guard.context().permissions();
        List<String> out = new ArrayList<>();
        if (granted == null) {
            return out;
        }
        for (String permission : EFFECTIVE_PERMISSIONS) {
            if (granted.contains(permission)) {
                out.add(permission);
            }
        }
        return out;
    }

    private ReceiptQueueDto receiptQueue(UUID tenantId, Set<UUID> scope) {
        if (scope.isEmpty()) {
            return new ReceiptQueueDto(0, 0, 0, 0);
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("tenantId", tenantId);
        params.put("scope", scope);
        params.put("types", RECEIPT_TYPES);
        String base = "tenantId = :tenantId and voucherType in :types and toWarehouseId in :scope";
        int ready = countVouchers(base + " and status = :status",
            with(params, "status", InventoryVoucherStatus.READY_TO_RECEIVE));
        int inQc = countVouchers(base + " and status = :status",
            with(params, "status", InventoryVoucherStatus.IN_QC));
        // DES-API §11 example: draft excludes backorder drafts (backorder_draft counted separately).
        int draft = countVouchers(base + " and status = :status and parentVoucherId is null",
            with(params, "status", InventoryVoucherStatus.DRAFT));
        Map<String, Object> backorderParams = new LinkedHashMap<>();
        backorderParams.put("tenantId", tenantId);
        backorderParams.put("scope", scope);
        backorderParams.put("purchaseIn", List.of(InventoryVoucherType.PURCHASE_IN));
        backorderParams.put("status", InventoryVoucherStatus.DRAFT);
        int backorderDraft = countVouchers(
            "tenantId = :tenantId and voucherType in :purchaseIn and toWarehouseId in :scope "
            + "and status = :status and parentVoucherId is not null", backorderParams);
        return new ReceiptQueueDto(ready, inQc, draft, backorderDraft);
    }

    private IssueQueueDto issueQueue(UUID tenantId, Set<UUID> scope) {
        if (scope.isEmpty()) {
            return new IssueQueueDto(0, 0);
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("tenantId", tenantId);
        params.put("scope", scope);
        params.put("types", ISSUE_TYPES);
        String base = "tenantId = :tenantId and voucherType in :types and fromWarehouseId in :scope";
        int draft = countVouchers(base + " and status = :status",
            with(params, "status", InventoryVoucherStatus.DRAFT));
        int ready = countVouchers(base + " and status = :status",
            with(params, "status", InventoryVoucherStatus.READY_TO_DISPATCH));
        return new IssueQueueDto(draft, ready);
    }

    private TransferQueueDto transferQueue(UUID tenantId, Set<UUID> scope) {
        if (scope.isEmpty()) {
            return new TransferQueueDto(0, 0, 0);
        }
        int ready;
        int inTransit;
        Map<String, Object> readyParams = new LinkedHashMap<>();
        readyParams.put("tenantId", tenantId);
        readyParams.put("scope", scope);
        readyParams.put("transferOut", InventoryVoucherType.TRANSFER_OUT);
        readyParams.put("ready", InventoryVoucherStatus.READY_TO_DISPATCH);
        ready = (int) vouchers.count(
            "tenantId = :tenantId and voucherType = :transferOut and status = :ready "
            + "and fromWarehouseId in :scope", readyParams);
        Map<String, Object> transitParams = new LinkedHashMap<>();
        transitParams.put("tenantId", tenantId);
        transitParams.put("scope", scope);
        transitParams.put("transferOut", InventoryVoucherType.TRANSFER_OUT);
        transitParams.put("inTransit", InventoryVoucherStatus.IN_TRANSIT);
        inTransit = (int) vouchers.count(
            "tenantId = :tenantId and voucherType = :transferOut and status = :inTransit "
            + "and toWarehouseId in :scope", transitParams);
        Map<String, Object> voucherParams = new LinkedHashMap<>();
        voucherParams.put("tenantId", tenantId);
        voucherParams.put("scope", scope);
        voucherParams.put("transferOut", InventoryVoucherType.TRANSFER_OUT);
        List<UUID> voucherIds = vouchers.find(
            "select v.id from InventoryVoucher v where v.tenantId = :tenantId "
            + "and v.voucherType = :transferOut and v.toWarehouseId in :scope", voucherParams)
            .project(UUID.class).list();
        long open = 0;
        if (!voucherIds.isEmpty()) {
            Map<String, Object> discParams = new LinkedHashMap<>();
            discParams.put("tenantId", tenantId);
            discParams.put("voucherIds", voucherIds);
            discParams.put("open", InventoryDiscrepancyResolution.OPEN);
            open = discrepancies.count(
                "tenantId = :tenantId and voucherId in :voucherIds and resolutionStatus = :open",
                discParams);
        }
        return new TransferQueueDto(ready, inTransit, (int) open);
    }

    private StocktakeQueueDto stocktakeQueue(UUID tenantId, Set<UUID> scope) {
        if (scope.isEmpty()) {
            return new StocktakeQueueDto(0, 0, 0);
        }
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("tenantId", tenantId);
        params.put("scope", scope);
        String base = "tenantId = :tenantId and warehouseId in :scope";
        int draft = (int) stocktakes.count(base + " and status = :status",
            with(params, "status", InventoryStocktakeStatus.DRAFT));
        int counting = (int) stocktakes.count(base + " and status = :status",
            with(params, "status", InventoryStocktakeStatus.COUNTING));
        int reviewing = (int) stocktakes.count(base + " and status = :status",
            with(params, "status", InventoryStocktakeStatus.REVIEWING));
        return new StocktakeQueueDto(draft, counting, reviewing);
    }

    private MasterDataChecklistDto masterDataChecklist(UUID tenantId, Set<UUID> scope) {
        int warehouseCount = 0;
        int warehousesWithoutBins = 0;
        int binCount = 0;
        int frozenBins = 0;
        if (!scope.isEmpty()) {
            List<Warehouse> scopeRows = warehouses.find(
                "tenantId = ?1 and id in ?2", tenantId, scope).list();
            warehouseCount = scopeRows.size();
            for (Warehouse w : scopeRows) {
                if (w.binMode != null
                    && w.binMode != com.vn9melody.openerp.plugins.inventory.api.InventoryBinMode.NONE
                    && bins.count("tenantId = ?1 and warehouseId = ?2", tenantId, w.id) == 0) {
                    warehousesWithoutBins++;
                }
            }
            binCount = (int) bins.count("tenantId = ?1 and warehouseId in ?2", tenantId, scope);
            frozenBins = (int) bins.count(
                "tenantId = ?1 and warehouseId in ?2 and isFrozen = true", tenantId, scope);
        }
        int skuCount = (int) skus.count("tenantId = ?1", tenantId);
        int inactiveSkus = (int) skus.count("tenantId = ?1 and isActive = false", tenantId);
        int lotCount = (int) lots.count("tenantId = ?1", tenantId);
        int blockedLots = (int) lots.count("tenantId = ?1 and qcStatus = ?2", tenantId,
            InventoryLotQcStatus.BLOCKED);
        return new MasterDataChecklistDto(warehouseCount, warehousesWithoutBins, binCount, frozenBins,
            skuCount, inactiveSkus, lotCount, blockedLots);
    }

    private PolicySummaryDto policySummary(UUID tenantId) {
        ReportService.ConfigSnapshot snapshot = report.readConfig(tenantId);
        ConfigDto config = snapshot.dto();
        return new PolicySummaryDto(config.costingMethod(), config.allowNegativeDefault(),
            config.requireQcDefault(), config.nearExpiryDays(), config.staleTransitDays(),
            snapshot.configured());
    }

    private ControlSummaryDto controlSummary(UUID tenantId) {
        List<PeriodLock> active = periodLocks.find(
            "tenantId = ?1 and unlockedAt is null", tenantId).list();
        Instant nearest = null;
        for (PeriodLock lock : active) {
            if (lock.closedUntil != null
                && (nearest == null || lock.closedUntil.isBefore(nearest))) {
                nearest = lock.closedUntil;
            }
        }
        return new ControlSummaryDto(active.size(), nearest);
    }

    private int countVouchers(String hql, Map<String, Object> params) {
        return (int) vouchers.count(hql, params);
    }

    private static Map<String, Object> with(Map<String, Object> base, String key, Object value) {
        Map<String, Object> copy = new LinkedHashMap<>(base);
        copy.put(key, value);
        return copy;
    }

    // ---------------------------------------------------------------------
    // N2 — branch options
    // ---------------------------------------------------------------------

    public BranchOptionsDto branches(UUID tenantId) {
        return enricher.activeBranchOptions();
    }

    // ---------------------------------------------------------------------
    // N3 — scan
    // ---------------------------------------------------------------------

    public ScanResultDto scan(UUID tenantId, String q, UUID warehouseId) {
        if (q == null || q.trim().isEmpty() || q.trim().length() > SCAN_QUERY_MAX_LENGTH) {
            throw InventorySupport.validation("q", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        String trimmed = q.trim();
        String needle = trimmed.toLowerCase(Locale.ROOT);
        return tx.run(tenantId, () -> {
            Set<UUID> scope;
            if (warehouseId != null) {
                guard.requireWarehouse(tenantId, warehouseId);
                scope = Set.of(warehouseId);
            } else {
                scope = guard.warehouseScopeIds(tenantId);
            }
            List<ScanMatchDto> matches = new ArrayList<>();
            Set<UUID> seenSkuMatches = new HashSet<>();

            // 1. SKU_CODE
            for (Sku sku : skus.find(
                    "tenantId = ?1 and lower(skuCode) = ?2 order by skuCode, id", tenantId, needle)
                .page(0, remaining(matches)).list()) {
                if (matches.size() >= SCAN_LIMIT) break;
                seenSkuMatches.add(sku.id);
                matches.add(new ScanMatchDto(InventoryScanMatchType.SKU_CODE, sku.id, sku.skuCode,
                    sku.name, null, null, null, null, null, null, null, null, null, null));
            }

            // 2. BARCODE (sku.barcode then sku_uoms.barcode)
            if (matches.size() < SCAN_LIMIT) {
                for (Sku sku : skus.find(
                        "tenantId = ?1 and lower(barcode) = ?2 order by skuCode, id", tenantId, needle)
                    .page(0, remaining(matches)).list()) {
                    if (matches.size() >= SCAN_LIMIT) break;
                    if (!seenSkuMatches.add(sku.id)) continue;
                    matches.add(new ScanMatchDto(InventoryScanMatchType.BARCODE, sku.id, sku.skuCode,
                        sku.name, null, null, null, null, null, null, null, null, null, null));
                }
                if (matches.size() < SCAN_LIMIT) {
                    List<SkuUom> uomRows = skuUoms.find(
                            "tenantId = ?1 and lower(barcode) = ?2 order by uomCode, id",
                            tenantId, needle)
                        .page(0, SCAN_LIMIT).list();
                    Set<UUID> uomSkuIds = new HashSet<>();
                    for (SkuUom u : uomRows) {
                        if (u.skuId != null && seenSkuMatches.add(u.skuId)) {
                            uomSkuIds.add(u.skuId);
                        }
                    }
                    if (!uomSkuIds.isEmpty()) {
                        Map<UUID, Sku> byId = new HashMap<>();
                        for (Sku s : skus.find("tenantId = ?1 and id in ?2", tenantId, uomSkuIds).list()) {
                            byId.put(s.id, s);
                        }
                        for (SkuUom u : uomRows) {
                            if (matches.size() >= SCAN_LIMIT) break;
                            Sku s = byId.get(u.skuId);
                            if (s == null) continue;
                            matches.add(new ScanMatchDto(InventoryScanMatchType.BARCODE, s.id, s.skuCode,
                                s.name, null, null, null, null, null, null, null, null, null, null));
                        }
                    }
                }
            }

            // 3. LOT_NO
            if (matches.size() < SCAN_LIMIT) {
                List<Lot> lotRows = lots.find(
                        "tenantId = ?1 and lower(lotNo) = ?2 order by lotNo, id", tenantId, needle)
                    .page(0, remaining(matches)).list();
                Map<UUID, Sku> skuMap = loadSkus(tenantId, lotRows.stream()
                    .map(l -> l.skuId).filter(java.util.Objects::nonNull).toList());
                for (Lot lot : lotRows) {
                    if (matches.size() >= SCAN_LIMIT) break;
                    Sku s = lot.skuId == null ? null : skuMap.get(lot.skuId);
                    matches.add(new ScanMatchDto(InventoryScanMatchType.LOT_NO,
                        lot.skuId, s == null ? null : s.skuCode, s == null ? null : s.name,
                        lot.id, lot.lotNo, null, null, null, null, null, null, null, null));
                }
            }

            // 4. SERIAL_NO
            if (matches.size() < SCAN_LIMIT) {
                List<Serial> serialRows = serials.find(
                        "tenantId = ?1 and lower(serialNo) = ?2 order by serialNo, id", tenantId, needle)
                    .page(0, remaining(matches)).list();
                Map<UUID, Sku> skuMap = loadSkus(tenantId, serialRows.stream()
                    .map(s -> s.skuId).filter(java.util.Objects::nonNull).toList());
                Set<UUID> whIds = new HashSet<>();
                Set<UUID> binIds = new HashSet<>();
                for (Serial serial : serialRows) {
                    if (serial.currentWarehouseId != null) whIds.add(serial.currentWarehouseId);
                    if (serial.currentBinId != null) binIds.add(serial.currentBinId);
                }
                Map<UUID, Warehouse> whMap = loadWarehouses(tenantId, whIds);
                Map<UUID, WarehouseBin> binMap = loadBins(tenantId, binIds);
                for (Serial serial : serialRows) {
                    if (matches.size() >= SCAN_LIMIT) break;
                    Sku s = serial.skuId == null ? null : skuMap.get(serial.skuId);
                    Warehouse wh = serial.currentWarehouseId == null ? null
                        : whMap.get(serial.currentWarehouseId);
                    WarehouseBin bin = serial.currentBinId == null ? null : binMap.get(serial.currentBinId);
                    matches.add(new ScanMatchDto(InventoryScanMatchType.SERIAL_NO,
                        serial.skuId, s == null ? null : s.skuCode, s == null ? null : s.name,
                        serial.lotId, null, serial.id, serial.serialNo,
                        serial.currentBinId, bin == null ? null : bin.code,
                        serial.currentWarehouseId, wh == null ? null : wh.code,
                        wh == null ? null : wh.name,
                        bin == null ? null : (bin.name != null && !bin.name.isBlank() ? bin.name : bin.code)));
                }
            }

            // 5. BIN_CODE (within caller warehouse scope)
            if (matches.size() < SCAN_LIMIT && !scope.isEmpty()) {
                List<WarehouseBin> binRows = bins.find(
                        "tenantId = ?1 and warehouseId in ?2 and lower(code) = ?3 order by code, id",
                        tenantId, scope, needle)
                    .page(0, remaining(matches)).list();
                Map<UUID, Warehouse> whMap = loadWarehouses(tenantId, binRows.stream()
                    .map(b -> b.warehouseId).filter(java.util.Objects::nonNull).toList());
                for (WarehouseBin bin : binRows) {
                    if (matches.size() >= SCAN_LIMIT) break;
                    Warehouse wh = bin.warehouseId == null ? null : whMap.get(bin.warehouseId);
                    matches.add(new ScanMatchDto(InventoryScanMatchType.BIN_CODE,
                        null, null, null, null, null, null, null,
                        bin.id, bin.code, bin.warehouseId, wh == null ? null : wh.code,
                        wh == null ? null : wh.name,
                        bin.name != null && !bin.name.isBlank() ? bin.name : bin.code));
                }
            }
            return new ScanResultDto(trimmed, matches);
        });
    }

    private static int remaining(List<?> matches) {
        return Math.max(0, SCAN_LIMIT - matches.size());
    }

    private Map<UUID, Sku> loadSkus(UUID tenantId, Collection<UUID> ids) {
        Set<UUID> wanted = new LinkedHashSet<>(ids);
        Map<UUID, Sku> out = new HashMap<>();
        if (wanted.isEmpty()) {
            return out;
        }
        for (Sku s : skus.find("tenantId = ?1 and id in ?2", tenantId, wanted).list()) {
            out.put(s.id, s);
        }
        return out;
    }

    private Map<UUID, Warehouse> loadWarehouses(UUID tenantId, Collection<UUID> ids) {
        Set<UUID> wanted = new LinkedHashSet<>(ids);
        Map<UUID, Warehouse> out = new HashMap<>();
        if (wanted.isEmpty()) {
            return out;
        }
        for (Warehouse w : warehouses.find("tenantId = ?1 and id in ?2", tenantId, wanted).list()) {
            out.put(w.id, w);
        }
        return out;
    }

    private Map<UUID, WarehouseBin> loadBins(UUID tenantId, Collection<UUID> ids) {
        Set<UUID> wanted = new LinkedHashSet<>(ids);
        Map<UUID, WarehouseBin> out = new HashMap<>();
        if (wanted.isEmpty()) {
            return out;
        }
        for (WarehouseBin b : bins.find("tenantId = ?1 and id in ?2", tenantId, wanted).list()) {
            out.put(b.id, b);
        }
        return out;
    }
}
