package com.vn9melody.openerp.plugins.inventory.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.inventory.api.InventoryBinMode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryCostStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAuditEvent;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryLotQcStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySerialStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.api.InventoryTrackingMode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryWarehouseType;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateBinRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateRackRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateSkuRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateWarehouseRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.LotQcHoldRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.SkuUomRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.UpdateSkuRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.UpdateWarehouseRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.BinDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.LotDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.RackDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.SerialDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.SkuDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.SkuUomDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.WarehouseDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.ZoneDto;
import com.vn9melody.openerp.plugins.inventory.entity.Lot;
import com.vn9melody.openerp.plugins.inventory.entity.Serial;
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.SkuUom;
import com.vn9melody.openerp.plugins.inventory.entity.StockBalance;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseBin;
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseRack;
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseZone;
import com.vn9melody.openerp.plugins.inventory.repository.LotRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SerialRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuUomRepository;
import com.vn9melody.openerp.plugins.inventory.repository.StockBalanceRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseBinRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseRackRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseZoneRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** AC-01/AC-03 — warehouse topology, SKU/UoM, lot and serial master data. */
@ApplicationScoped
public class MasterDataService {

    @Inject InventoryTx tx;
    @Inject InventoryPermissionGuard guard;
    @Inject InventoryAuditTrail audit;
    @Inject InventoryDtoEnricher enricher;
    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseRepository warehouses;
    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseZoneRepository zones;
    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseRackRepository racks;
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
    StockBalanceRepository balances;

    public List<WarehouseDto> listWarehouses(UUID tenantId, String q, Boolean active,
                                              UUID branchId, int page, int size) {
        return tx.run(tenantId, () -> warehouses.find(
                "tenantId = ?1 and (?2 is null or upper(code) like ?3) "
                + "and (?4 is null or isActive = ?4) and (?5 is null or branchId = ?5)",
                tenantId, q, q == null ? null : "%" + q.toUpperCase() + "%", active, branchId)
            .page(InventorySupport.page(page), InventorySupport.size(size)).list().stream()
            .map(enricher::warehouseDto).toList());
    }

    public long countWarehouses(UUID tenantId, String q, Boolean active, UUID branchId) {
        return tx.run(tenantId, () -> warehouses.count(
            "tenantId = ?1 and (?2 is null or upper(code) like ?3) "
            + "and (?4 is null or isActive = ?4) and (?5 is null or branchId = ?5)",
            tenantId, q, q == null ? null : "%" + q.toUpperCase() + "%", active, branchId));
    }

    public WarehouseDto getWarehouse(UUID tenantId, UUID id) {
        return tx.run(tenantId, () -> enricher.warehouseDto(guard.requireWarehouse(tenantId, id)));
    }

    public WarehouseDto createWarehouse(UUID tenantId, UUID actorId, CreateWarehouseRequest req) {
        return tx.run(tenantId, () -> {
            String code = InventorySupport.requireText(req.code(), "code");
            if (warehouses.count("tenantId = ?1 and code = ?2", tenantId, code) > 0) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_WAREHOUSE_CODE_EXISTS,
                    Map.of(InventoryResponseKey.CODE.getKey(), code));
            }
            Warehouse wh = new Warehouse();
            wh.id = UUID.randomUUID();
            wh.tenantId = tenantId;
            wh.branchId = req.branchId();
            wh.code = code;
            wh.name = InventorySupport.requireText(req.name(), "name");
            wh.nameEn = req.nameEn();
            wh.warehouseType = InventorySupport.parseEnum(InventoryWarehouseType.class,
                req.warehouseType(), "warehouse_type", InventoryWarehouseType.PHYSICAL);
            wh.binMode = InventorySupport.parseEnum(InventoryBinMode.class,
                req.binMode(), "bin_mode", InventoryBinMode.NONE);
            wh.isActive = true;
            wh.allowNegativeStock = Boolean.TRUE.equals(req.allowNegativeStock());
            wh.requireQc = Boolean.TRUE.equals(req.requireQc());
            wh.inboundPrefix = "PN";
            wh.outboundPrefix = "PX";
            wh.transferPrefix = "PC";
            wh.stocktakePrefix = "KK";
            wh.customFieldsData = req.customFieldsData();
            wh.formVersion = req.formVersion();
            wh.createdBy = actorId;
            wh.createdAt = Instant.now();
            wh.updatedAt = wh.createdAt;
            warehouses.persist(wh);
            if (wh.binMode == InventoryBinMode.NONE) {
                createDefaultBin(tenantId, wh);
            }
            return enricher.warehouseDto(wh);
        });
    }

    public WarehouseDto updateWarehouse(UUID tenantId, UUID id, UpdateWarehouseRequest req) {
        return tx.run(tenantId, () -> {
            Warehouse wh = guard.requireWarehouse(tenantId, id);
            String before = wh.name + "|" + wh.branchId + "|" + wh.requireQc + "|" + wh.allowNegativeStock;
            if (req.name() != null) wh.name = req.name();
            if (req.nameEn() != null) wh.nameEn = req.nameEn();
            if (req.branchId() != null) wh.branchId = req.branchId();
            if (req.requireQc() != null) wh.requireQc = req.requireQc();
            if (req.allowNegativeStock() != null) wh.allowNegativeStock = req.allowNegativeStock();
            if (req.customFieldsData() != null) wh.customFieldsData = req.customFieldsData();
            if (req.formVersion() != null) wh.formVersion = req.formVersion();
            wh.updatedAt = Instant.now();
            audit.record(tenantId, guard.actorId(), "WAREHOUSE", id, InventoryAuditEvent.UPDATE,
                before, wh.name + "|" + wh.branchId + "|" + wh.requireQc + "|" + wh.allowNegativeStock,
                req.formVersion());
            return enricher.warehouseDto(wh);
        });
    }

    public WarehouseDto setWarehouseStatus(UUID tenantId, UUID id, boolean active) {
        return tx.run(tenantId, () -> {
            Warehouse wh = guard.requireWarehouse(tenantId, id);
            if (!active) {
                List<StockBalance> rows = balances.find(
                    "tenantId = ?1 and warehouseId = ?2 and (onHandQty <> 0 or reservedQty <> 0 or inTransitQty <> 0)",
                    tenantId, id).list();
                if (!rows.isEmpty()) {
                    throw InventorySupport.conflict(InventoryErrorCode.INV_WAREHOUSE_HAS_STOCK,
                        Map.of(InventoryResponseKey.WAREHOUSE_ID.getKey(), id.toString()));
                }
            }
            audit.record(tenantId, guard.actorId(), "WAREHOUSE", id, InventoryAuditEvent.STATUS_CHANGE,
                String.valueOf(!active), String.valueOf(active), "warehouse status change");
            wh.isActive = active;
            wh.updatedAt = Instant.now();
            return enricher.warehouseDto(wh);
        });
    }

    public List<ZoneDto> listZones(UUID tenantId, UUID warehouseId) {
        return tx.run(tenantId, () -> zones.find("tenantId = ?1 and warehouseId = ?2", tenantId, warehouseId)
            .list().stream().map(MasterDataService::zoneDto).toList());
    }

    public ZoneDto createZone(UUID tenantId, String code, String name, Integer sortOrder, UUID warehouseId) {
        return tx.run(tenantId, () -> {
            guard.requireWarehouse(tenantId, warehouseId);
            String value = InventorySupport.requireText(code, "code");
            if (zones.count("tenantId = ?1 and warehouseId = ?2 and code = ?3", tenantId, warehouseId, value) > 0) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_ZONE_CODE_EXISTS, Map.of(InventoryResponseKey.CODE.getKey(), value));
            }
            WarehouseZone zone = new WarehouseZone();
            zone.id = UUID.randomUUID();
            zone.tenantId = tenantId;
            zone.warehouseId = warehouseId;
            zone.code = value;
            zone.name = InventorySupport.requireText(name, "name");
            zone.sortOrder = sortOrder == null ? 0 : sortOrder;
            zone.createdAt = Instant.now();
            zones.persist(zone);
            return zoneDto(zone);
        });
    }

    public RackDto createRack(UUID tenantId, UUID zoneId, CreateRackRequest req) {
        return tx.run(tenantId, () -> {
            WarehouseZone zone = zones.findById(zoneId);
            if (zone == null || !tenantId.equals(zone.tenantId)) {
                throw InventorySupport.notFound(InventoryErrorCode.INV_ZONE_NOT_FOUND, Map.of("zone_id", String.valueOf(zoneId)));
            }
            String code = InventorySupport.requireText(req.code(), "code");
            if (racks.count("tenantId = ?1 and zoneId = ?2 and code = ?3", tenantId, zoneId, code) > 0) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_RACK_CODE_EXISTS, Map.of(InventoryResponseKey.CODE.getKey(), code));
            }
            WarehouseRack rack = new WarehouseRack();
            rack.id = UUID.randomUUID();
            rack.tenantId = tenantId;
            rack.warehouseId = zone.warehouseId;
            rack.zoneId = zoneId;
            rack.code = code;
            rack.name = req.name();
            rack.sortOrder = 0;
            rack.createdAt = Instant.now();
            racks.persist(rack);
            return rackDto(rack);
        });
    }

    public List<BinDto> listBins(UUID tenantId, UUID warehouseId, UUID zoneId, UUID rackId, Boolean frozen,
                                 int page, int size) {
        return tx.run(tenantId, () -> bins.find(
                "tenantId = ?1 and warehouseId = ?2 and (?3 is null or zoneId = ?3) "
                + "and (?4 is null or rackId = ?4) and (?5 is null or isFrozen = ?5)",
                tenantId, warehouseId, zoneId, rackId, frozen)
            .page(InventorySupport.page(page), InventorySupport.size(size)).list().stream()
            .map(enricher::binDto).toList());
    }

    public long countBins(UUID tenantId, UUID warehouseId, UUID zoneId, UUID rackId, Boolean frozen) {
        return tx.run(tenantId, () -> bins.count(
            "tenantId = ?1 and warehouseId = ?2 and (?3 is null or zoneId = ?3) "
            + "and (?4 is null or rackId = ?4) and (?5 is null or isFrozen = ?5)",
            tenantId, warehouseId, zoneId, rackId, frozen));
    }

    public BinDto createBin(UUID tenantId, UUID warehouseId, CreateBinRequest req) {
        return tx.run(tenantId, () -> {
            guard.requireWarehouse(tenantId, warehouseId);
            String code = InventorySupport.requireText(req.code(), "code");
            if (bins.count("tenantId = ?1 and warehouseId = ?2 and code = ?3", tenantId, warehouseId, code) > 0) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_BIN_CODE_EXISTS, Map.of(InventoryResponseKey.CODE.getKey(), code));
            }
            WarehouseBin bin = new WarehouseBin();
            bin.id = UUID.randomUUID();
            bin.tenantId = tenantId;
            bin.warehouseId = warehouseId;
            bin.zoneId = req.zoneId();
            bin.rackId = req.rackId();
            bin.code = code;
            bin.name = req.name();
            bin.isActive = true;
            bin.isFrozen = false;
            bin.isDefault = false;
            bin.createdAt = Instant.now();
            bins.persist(bin);
            return enricher.binDto(bin);
        });
    }

    public BinDto freezeBin(UUID tenantId, UUID binId, boolean frozen, String reason) {
        return tx.run(tenantId, () -> {
            WarehouseBin bin = bins.findById(binId);
            if (bin == null || !tenantId.equals(bin.tenantId)) {
                throw InventorySupport.notFound(InventoryErrorCode.INV_BIN_NOT_FOUND,
                    Map.of(InventoryResponseKey.BIN_ID.getKey(), String.valueOf(binId)));
            }
            bin.isFrozen = frozen;
            return enricher.binDto(bin);
        });
    }

    public List<SkuDto> listSkus(UUID tenantId, UUID categoryId, String trackingMode, String q,
                                 int page, int size) {
        return tx.run(tenantId, () -> {
            var rows = skus.find(
                "tenantId = ?1 and (?2 is null or categoryId = ?2) "
                + "and (?3 is null or trackingMode = ?3) and (?4 is null or upper(skuCode) like ?4)",
                tenantId, categoryId,
                trackingMode == null ? null : InventoryTrackingMode.valueOf(trackingMode.toUpperCase()),
                q == null ? null : "%" + q.toUpperCase() + "%")
                .page(InventorySupport.page(page), InventorySupport.size(size)).list();
            return enricher.skuDtos(tenantId, rows);
        });
    }

    public long countSkus(UUID tenantId, UUID categoryId, String trackingMode, String q) {
        return tx.run(tenantId, () -> skus.count(
            "tenantId = ?1 and (?2 is null or categoryId = ?2) "
            + "and (?3 is null or trackingMode = ?3) and (?4 is null or upper(skuCode) like ?4)",
            tenantId, categoryId,
            trackingMode == null ? null : InventoryTrackingMode.valueOf(trackingMode.toUpperCase()),
            q == null ? null : "%" + q.toUpperCase() + "%"));
    }

    public SkuDto getSku(UUID tenantId, UUID id) {
        return tx.run(tenantId, () -> enricher.skuDto(tenantId, requireSku(tenantId, id)));
    }

    public SkuDto createSku(UUID tenantId, UUID actorId, CreateSkuRequest req) {
        return tx.run(tenantId, () -> {
            String code = InventorySupport.requireText(req.skuCode(), "sku_code");
            if (skus.count("tenantId = ?1 and skuCode = ?2", tenantId, code) > 0) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_SKU_CODE_EXISTS,
                    Map.of(InventoryResponseKey.SKU_CODE.getKey(), code));
            }
            UUID baseUom = InventorySupport.requireUuid(req.baseUomId(), "base_uom_id");
            boolean hasBase = req.uoms() != null && req.uoms().stream()
                .anyMatch(u -> Boolean.TRUE.equals(u.isBase()) && baseUom.equals(u.uomId()));
            if (!hasBase) {
                throw InventorySupport.unprocessable(InventoryErrorCode.INV_UOM_CONVERSION_MISSING,
                    Map.of(InventoryResponseKey.BASE_UOM_ID.getKey(), baseUom.toString()));
            }
            Sku sku = new Sku();
            sku.id = UUID.randomUUID();
            sku.tenantId = tenantId;
            sku.skuCode = code;
            sku.barcode = req.barcode();
            sku.name = InventorySupport.requireText(req.name(), "name");
            sku.nameEn = req.nameEn();
            sku.categoryId = req.categoryId();
            sku.trackingMode = InventorySupport.parseEnum(InventoryTrackingMode.class,
                req.trackingMode(), "tracking_mode", InventoryTrackingMode.NONE);
            sku.baseUomId = baseUom;
            sku.minQty = req.minQty() == null ? BigDecimal.ZERO : req.minQty();
            sku.maxQty = req.maxQty();
            sku.safetyStock = req.safetyStock() == null ? BigDecimal.ZERO : req.safetyStock();
            sku.isActive = true;
            sku.customFieldsData = req.customFieldsData();
            sku.formVersion = req.formVersion();
            sku.createdBy = actorId;
            sku.createdAt = Instant.now();
            sku.updatedAt = sku.createdAt;
            skus.persist(sku);
            for (SkuUomRequest u : req.uoms()) {
                persistUom(tenantId, sku, u);
            }
            return enricher.skuDto(tenantId, sku);
        });
    }

    public SkuDto updateSku(UUID tenantId, UUID id, UpdateSkuRequest req) {
        return tx.run(tenantId, () -> {
            Sku sku = requireSku(tenantId, id);
            String before = sku.name + "|" + sku.minQty + "|" + sku.maxQty + "|" + sku.safetyStock;
            if (req.name() != null) sku.name = req.name();
            if (req.nameEn() != null) sku.nameEn = req.nameEn();
            if (req.categoryId() != null) sku.categoryId = req.categoryId();
            if (req.minQty() != null) sku.minQty = req.minQty();
            if (req.maxQty() != null) sku.maxQty = req.maxQty();
            if (req.safetyStock() != null) sku.safetyStock = req.safetyStock();
            if (req.customFieldsData() != null) sku.customFieldsData = req.customFieldsData();
            if (req.formVersion() != null) sku.formVersion = req.formVersion();
            sku.updatedAt = Instant.now();
            audit.record(tenantId, guard.actorId(), "SKU", id, InventoryAuditEvent.UPDATE,
                before, sku.name + "|" + sku.minQty + "|" + sku.maxQty + "|" + sku.safetyStock,
                req.formVersion());
            return enricher.skuDto(tenantId, sku);
        });
    }

    public SkuDto setSkuStatus(UUID tenantId, UUID id, boolean active) {
        return tx.run(tenantId, () -> {
            Sku sku = requireSku(tenantId, id);
            if (!active && balances.count("tenantId = ?1 and skuId = ?2 and onHandQty <> 0", tenantId, id) > 0) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_SKU_HAS_STOCK,
                    Map.of(InventoryResponseKey.SKU_ID.getKey(), id.toString()));
            }
            boolean before = sku.isActive;
            sku.isActive = active;
            sku.updatedAt = Instant.now();
            // DEF-RW-08: a policy change is an auditable event, not just an UPDATE.
            audit.record(tenantId, guard.actorId(), "SKU", id,
                com.vn9melody.openerp.plugins.inventory.api.InventoryAuditEvent.STATUS_CHANGE,
                java.util.Map.of("status", before ? "ACTIVE" : "INACTIVE"),
                java.util.Map.of("status", active ? "ACTIVE" : "INACTIVE"),
                "SKU status change");
            return enricher.skuDto(tenantId, sku);
        });
    }

    public List<SkuUomDto> listUoms(UUID tenantId, UUID skuId) {
        return tx.run(tenantId, () -> skuUoms.find("tenantId = ?1 and skuId = ?2", tenantId, skuId)
            .list().stream().map(MasterDataService::uomDto).toList());
    }

    public SkuUomDto createUom(UUID tenantId, UUID skuId, SkuUomRequest req) {
        return tx.run(tenantId, () -> {
            Sku sku = requireSku(tenantId, skuId);
            if (Boolean.TRUE.equals(req.isBase())) {
                if (!sku.baseUomId.equals(req.uomId())) {
                    throw InventorySupport.conflict(InventoryErrorCode.INV_BASE_UOM_CONFLICT,
                        Map.of(InventoryResponseKey.BASE_UOM_ID.getKey(), sku.baseUomId.toString()));
                }
                if (skuUoms.count("tenantId = ?1 and skuId = ?2 and isBase = true", tenantId, skuId) > 0) {
                    throw InventorySupport.conflict(InventoryErrorCode.INV_BASE_UOM_CONFLICT,
                        Map.of(InventoryResponseKey.BASE_UOM_ID.getKey(), sku.baseUomId.toString()));
                }
            }
            if (skuUoms.count("tenantId = ?1 and skuId = ?2 and uomId = ?3", tenantId, skuId, req.uomId()) > 0) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_UOM_DUPLICATE,
                    Map.of(InventoryResponseKey.UOM_ID.getKey(), req.uomId().toString()));
            }
            return uomDto(persistUom(tenantId, sku, req));
        });
    }

    public List<LotDto> listLots(UUID tenantId, UUID skuId, String qcStatus, int page, int size) {
        return tx.run(tenantId, () -> lots.find(
                "tenantId = ?1 and (?2 is null or skuId = ?2) and (?3 is null or qcStatus = ?3)",
                tenantId, skuId, qcStatus == null ? null : InventoryLotQcStatus.valueOf(qcStatus.toUpperCase()))
            .page(InventorySupport.page(page), InventorySupport.size(size)).list().stream()
            .map(MasterDataService::lotDto).toList());
    }

    public long countLots(UUID tenantId, UUID skuId, String qcStatus) {
        return tx.run(tenantId, () -> lots.count(
            "tenantId = ?1 and (?2 is null or skuId = ?2) and (?3 is null or qcStatus = ?3)",
            tenantId, skuId, qcStatus == null ? null : InventoryLotQcStatus.valueOf(qcStatus.toUpperCase())));
    }

    public LotDto qcHoldLot(UUID tenantId, UUID lotId, LotQcHoldRequest req) {
        return tx.run(tenantId, () -> {
            var lot = lots.findById(lotId);
            if (lot == null || !tenantId.equals(lot.tenantId)) {
                throw InventorySupport.notFound(InventoryErrorCode.INV_LOT_NOT_FOUND,
                    Map.of(InventoryResponseKey.LOT_ID.getKey(), String.valueOf(lotId)));
            }
            InventoryLotQcStatus beforeQc = lot.qcStatus;
            lot.qcStatus = Boolean.TRUE.equals(req.hold())
                ? InventoryLotQcStatus.BLOCKED : InventoryLotQcStatus.PASS;
            audit.record(tenantId, guard.actorId(), "LOT", lotId, InventoryAuditEvent.QC,
                String.valueOf(beforeQc), String.valueOf(lot.qcStatus), req.reason());
            return lotDto(lot);
        });
    }

    public List<SerialDto> listSerials(UUID tenantId, UUID skuId, String status, String serialNo,
                                       int page, int size) {
        return tx.run(tenantId, () -> serials.find(
                "tenantId = ?1 and (?2 is null or skuId = ?2) and (?3 is null or status = ?3) "
                + "and (?4 is null or serialNo = ?4)",
                tenantId, skuId,
                status == null ? null : InventorySerialStatus.valueOf(status.toUpperCase()), serialNo)
            .page(InventorySupport.page(page), InventorySupport.size(size)).list().stream()
            .map(MasterDataService::serialDto).toList());
    }

    public long countSerials(UUID tenantId, UUID skuId, String status, String serialNo) {
        return tx.run(tenantId, () -> serials.count(
            "tenantId = ?1 and (?2 is null or skuId = ?2) and (?3 is null or status = ?3) "
            + "and (?4 is null or serialNo = ?4)",
            tenantId, skuId,
            status == null ? null : InventorySerialStatus.valueOf(status.toUpperCase()), serialNo));
    }

    public Sku requireSkuEntity(UUID tenantId, UUID skuId) {
        return requireSku(tenantId, skuId);
    }

    private SkuUom persistUom(UUID tenantId, Sku sku, SkuUomRequest req) {
        if (req.conversionFactor() == null || req.conversionFactor().signum() <= 0) {
            throw InventorySupport.validation(InventoryResponseKey.CONVERSION_FACTOR.getKey(),
                InventoryErrorCode.INV_UOM_CONVERSION_MISSING, Map.of());
        }
        SkuUom uom = new SkuUom();
        uom.id = UUID.randomUUID();
        uom.tenantId = tenantId;
        uom.skuId = sku.id;
        uom.uomId = req.uomId();
        uom.uomCode = req.uomCode() == null ? req.uomId().toString() : req.uomCode();
        uom.conversionFactor = req.conversionFactor();
        uom.barcode = req.barcode();
        uom.isBase = Boolean.TRUE.equals(req.isBase());
        skuUoms.persist(uom);
        return uom;
    }

    private Sku requireSku(UUID tenantId, UUID id) {
        Sku sku = skus.findById(id);
        if (sku == null || !tenantId.equals(sku.tenantId)) {
            throw InventorySupport.notFound(InventoryErrorCode.INV_SKU_NOT_FOUND,
                Map.of(InventoryResponseKey.SKU_ID.getKey(), String.valueOf(id)));
        }
        return sku;
    }

    private void createDefaultBin(UUID tenantId, Warehouse wh) {
        WarehouseBin bin = new WarehouseBin();
        bin.id = UUID.randomUUID();
        bin.tenantId = tenantId;
        bin.warehouseId = wh.id;
        bin.code = "DEFAULT";
        bin.name = "Default bin";
        bin.isDefault = true;
        bin.isFrozen = false;
        bin.isActive = true;
        bin.createdAt = Instant.now();
        bins.persist(bin);
    }

    static ZoneDto zoneDto(WarehouseZone z) {
        return new ZoneDto(z.id, z.code, z.name, z.sortOrder);
    }

    static RackDto rackDto(WarehouseRack r) {
        return new RackDto(r.id, r.zoneId, r.code, r.name);
    }

    static SkuUomDto uomDto(SkuUom u) {
        return new SkuUomDto(u.id, u.uomId, u.uomCode, u.conversionFactor, u.isBase);
    }

    static LotDto lotDto(Lot lot) {
        return new LotDto(lot.id, lot.skuId, lot.lotNo, lot.expiryDate, lot.qcStatus, lot.unitCost);
    }

    static SerialDto serialDto(Serial serial) {
        return new SerialDto(serial.id, serial.skuId, serial.serialNo, serial.status, serial.currentWarehouseId);
    }
}
