package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.OrganizationDirectoryPort;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAuditEvent;
import com.vn9melody.openerp.plugins.inventory.api.InventoryBinMode;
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
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** AC-01/AC-03/AC-05/AC-06 — warehouse topology, SKU/UoM, lot and serial master data. */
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

    // ---------------------------------------------------------------------
    // Warehouses (AC-05)
    // ---------------------------------------------------------------------

    public List<WarehouseDto> listWarehouses(UUID tenantId, String q, Boolean active,
                                             UUID branchId, Boolean missingBins, Boolean hasFrozenBins,
                                             int page, int size) {
        return tx.run(tenantId, () -> {
            List<Warehouse> filtered = filteredWarehouses(tenantId, q, active, branchId,
                missingBins, hasFrozenBins);
            int p = InventorySupport.page(page);
            int s = InventorySupport.size(size);
            int from = Math.min(p * s, filtered.size());
            List<Warehouse> pageRows = filtered.subList(from, Math.min(from + s, filtered.size()));
            return enricher.warehouseDtos(tenantId, pageRows);
        });
    }

    public long countWarehouses(UUID tenantId, String q, Boolean active, UUID branchId,
                                Boolean missingBins, Boolean hasFrozenBins) {
        return tx.run(tenantId, () -> (long) filteredWarehouses(tenantId, q, active, branchId,
            missingBins, hasFrozenBins).size());
    }

    private List<Warehouse> filteredWarehouses(UUID tenantId, String q, Boolean active, UUID branchId,
                                               Boolean missingBins, Boolean hasFrozenBins) {
        String needle = q == null || q.isBlank() ? null : q.trim().toLowerCase(Locale.ROOT);
        List<Warehouse> all = warehouses.find("tenantId = ?1 order by code", tenantId).list();
        List<Warehouse> out = new ArrayList<>();
        for (Warehouse w : all) {
            if (active != null && w.isActive != active) {
                continue;
            }
            if (branchId != null && !branchId.equals(w.branchId)) {
                continue;
            }
            if (needle != null && !(contains(needle, w.code) || contains(needle, w.name))) {
                continue;
            }
            if (Boolean.TRUE.equals(missingBins)) {
                if (w.binMode == null || w.binMode == InventoryBinMode.NONE) {
                    continue;
                }
                if (bins.count("tenantId = ?1 and warehouseId = ?2", tenantId, w.id) > 0) {
                    continue;
                }
            }
            if (Boolean.TRUE.equals(hasFrozenBins)) {
                if (bins.count("tenantId = ?1 and warehouseId = ?2 and isFrozen = true",
                    tenantId, w.id) == 0) {
                    continue;
                }
            }
            out.add(w);
        }
        return out;
    }

    public WarehouseDto getWarehouse(UUID tenantId, UUID id) {
        return tx.run(tenantId, () -> enricher.warehouseDto(tenantId, guard.requireWarehouse(tenantId, id)));
    }

    public WarehouseDto createWarehouse(UUID tenantId, UUID actorId, CreateWarehouseRequest req) {
        return tx.run(tenantId, () -> {
            String code = InventorySupport.requireText(req.code(), "code");
            if (warehouses.count("tenantId = ?1 and code = ?2", tenantId, code) > 0) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_WAREHOUSE_CODE_EXISTS,
                    Map.of(InventoryResponseKey.CODE.getKey(), code));
            }
            validateBranch(req.branchId());
            LocationValues location = validateCreateLocation(req.latitude(), req.longitude(), req.address());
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
            wh.latitude = location.latitude();
            wh.longitude = location.longitude();
            wh.address = location.address();
            wh.createdBy = actorId;
            wh.createdAt = Instant.now();
            wh.updatedAt = wh.createdAt;
            warehouses.persist(wh);
            if (wh.binMode == InventoryBinMode.NONE) {
                createDefaultBin(tenantId, wh);
            }
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.CODE.getKey(), wh.code);
            after.put(InventoryResponseKey.NAME.getKey(), wh.name);
            after.put(InventoryResponseKey.BRANCH_ID.getKey(), wh.branchId == null ? null : wh.branchId.toString());
            after.put(InventoryResponseKey.WAREHOUSE_TYPE.getKey(), wh.warehouseType.name());
            after.put(InventoryResponseKey.BIN_MODE.getKey(), wh.binMode.name());
            after.put(InventoryResponseKey.REQUIRE_QC_NAME.getKey(), wh.requireQc);
            after.put(InventoryResponseKey.ALLOW_NEGATIVE_STOCK_NAME.getKey(), wh.allowNegativeStock);
            putLocationAudit(after, wh);
            audit.record(tenantId, actorId, "WAREHOUSE", wh.id, InventoryAuditEvent.CREATE,
                null, after, null);
            return enricher.warehouseDto(tenantId, wh);
        });
    }

    public WarehouseDto updateWarehouse(UUID tenantId, UUID id, UpdateWarehouseRequest req) {
        return tx.run(tenantId, () -> {
            Warehouse wh = guard.requireWarehouse(tenantId, id);
            if (req.branchId() != null) {
                validateBranch(req.branchId());
            }
            Map<String, Object> before = warehouseAuditMap(wh);
            applyUpdateLocation(wh, req);
            if (req.name() != null) wh.name = req.name();
            if (req.nameEn() != null) wh.nameEn = req.nameEn();
            if (req.branchId() != null) wh.branchId = req.branchId();
            if (req.requireQc() != null) wh.requireQc = req.requireQc();
            if (req.allowNegativeStock() != null) wh.allowNegativeStock = req.allowNegativeStock();
            if (req.customFieldsData() != null) wh.customFieldsData = req.customFieldsData();
            if (req.formVersion() != null) wh.formVersion = req.formVersion();
            wh.updatedAt = Instant.now();
            audit.record(tenantId, guard.actorId(), "WAREHOUSE", id, InventoryAuditEvent.UPDATE,
                before, warehouseAuditMap(wh), req.formVersion());
            return enricher.warehouseDto(tenantId, wh);
        });
    }

    private static Map<String, Object> warehouseAuditMap(Warehouse wh) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put(InventoryResponseKey.NAME.getKey(), wh.name);
        out.put(InventoryResponseKey.NAME_EN.getKey(), wh.nameEn);
        out.put(InventoryResponseKey.BRANCH_ID.getKey(), wh.branchId == null ? null : wh.branchId.toString());
        out.put(InventoryResponseKey.REQUIRE_QC_NAME.getKey(), wh.requireQc);
        out.put(InventoryResponseKey.ALLOW_NEGATIVE_STOCK_NAME.getKey(), wh.allowNegativeStock);
        out.put(InventoryResponseKey.FORM_VERSION.getKey(), wh.formVersion);
        putLocationAudit(out, wh);
        return out;
    }

    private static void putLocationAudit(Map<String, Object> out, Warehouse wh) {
        out.put(InventoryResponseKey.LATITUDE.getKey(),
            wh.latitude == null ? null : wh.latitude.toPlainString());
        out.put(InventoryResponseKey.LONGITUDE.getKey(),
            wh.longitude == null ? null : wh.longitude.toPlainString());
        out.put(InventoryResponseKey.ADDRESS.getKey(), wh.address);
    }

    // ---------------------------------------------------------------------
    // Rework 5 / DES-API-S13-004 §2 — warehouse map location validation
    // ---------------------------------------------------------------------

    private record LocationValues(BigDecimal latitude, BigDecimal longitude, String address) {}

    private static final BigDecimal LAT_MIN = new BigDecimal("-90");
    private static final BigDecimal LAT_MAX = new BigDecimal("90");
    private static final BigDecimal LNG_MIN = new BigDecimal("-180");
    private static final BigDecimal LNG_MAX = new BigDecimal("180");
    private static final int ADDRESS_MAX = 512;

    private static LocationValues validateCreateLocation(BigDecimal latitude, BigDecimal longitude,
                                                        String address) {
        String normalizedAddress = normalizeAddress(address);
        validateAddressLength(normalizedAddress);
        boolean hasLat = latitude != null;
        boolean hasLng = longitude != null;
        if (hasLat != hasLng) {
            String missing = hasLat ? InventoryResponseKey.LONGITUDE.getKey()
                : InventoryResponseKey.LATITUDE.getKey();
            throw coordinatesPairRequired(missing, missing);
        }
        if (!hasLat) {
            if (normalizedAddress != null) {
                throw coordinatesPairRequired(InventoryResponseKey.ADDRESS.getKey(),
                    "latitude,longitude");
            }
            return new LocationValues(null, null, null);
        }
        return new LocationValues(
            scaleCoordinate(latitude, InventoryResponseKey.LATITUDE.getKey(), LAT_MIN, LAT_MAX),
            scaleCoordinate(longitude, InventoryResponseKey.LONGITUDE.getKey(), LNG_MIN, LNG_MAX),
            normalizedAddress);
    }

    private static void applyUpdateLocation(Warehouse wh, UpdateWarehouseRequest req) {
        boolean clear = Boolean.TRUE.equals(req.clearLocation());
        BigDecimal latitude = req.latitude();
        BigDecimal longitude = req.longitude();
        String rawAddress = req.address();
        String normalizedAddress = normalizeAddress(rawAddress);
        if (clear) {
            if (latitude != null || longitude != null || rawAddress != null) {
                throw InventorySupport.fieldError(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    "clear_location cannot be combined with coordinates or address",
                    InventoryResponseKey.CLEAR_LOCATION.getKey(),
                    Map.of(InventoryResponseKey.CONFLICT.getKey(), "coordinates"));
            }
            wh.latitude = null;
            wh.longitude = null;
            wh.address = null;
            return;
        }
        validateAddressLength(normalizedAddress);
        boolean hasLat = latitude != null;
        boolean hasLng = longitude != null;
        if (hasLat != hasLng) {
            String missing = hasLat ? InventoryResponseKey.LONGITUDE.getKey()
                : InventoryResponseKey.LATITUDE.getKey();
            throw coordinatesPairRequired(missing, missing);
        }
        if (hasLat) {
            wh.latitude = scaleCoordinate(latitude, InventoryResponseKey.LATITUDE.getKey(), LAT_MIN, LAT_MAX);
            wh.longitude = scaleCoordinate(longitude, InventoryResponseKey.LONGITUDE.getKey(), LNG_MIN, LNG_MAX);
            if (rawAddress != null) {
                wh.address = normalizedAddress;
            }
            return;
        }
        if (rawAddress != null) {
            if (wh.latitude == null || wh.longitude == null) {
                throw coordinatesPairRequired(InventoryResponseKey.ADDRESS.getKey(), "latitude,longitude");
            }
            wh.address = normalizedAddress;
        }
    }

    private static String normalizeAddress(String address) {
        if (address == null) {
            return null;
        }
        String trimmed = address.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static void validateAddressLength(String normalizedAddress) {
        if (normalizedAddress != null && normalizedAddress.length() > ADDRESS_MAX) {
            throw InventorySupport.fieldError(400, InventoryErrorCode.INV_ADDRESS_TOO_LONG,
                "Address exceeds the maximum length", InventoryResponseKey.ADDRESS.getKey(),
                Map.of(InventoryResponseKey.MAX.getKey(), ADDRESS_MAX));
        }
    }

    private static BigDecimal scaleCoordinate(BigDecimal value, String field, BigDecimal min,
                                              BigDecimal max) {
        if (value.compareTo(min) < 0 || value.compareTo(max) > 0) {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put(InventoryResponseKey.MIN.getKey(), min);
            params.put(InventoryResponseKey.MAX.getKey(), max);
            params.put(InventoryResponseKey.VALUE.getKey(), value.toPlainString());
            throw InventorySupport.fieldError(400, InventoryErrorCode.INV_COORDINATES_OUT_OF_RANGE,
                "Coordinate is outside the allowed range", field, params);
        }
        return value.setScale(6, RoundingMode.HALF_UP);
    }

    private static ApiException coordinatesPairRequired(String field, String missing) {
        return InventorySupport.fieldError(400, InventoryErrorCode.INV_COORDINATES_PAIR_REQUIRED,
            "Latitude and longitude must be provided together.", field,
            Map.of(InventoryResponseKey.MISSING.getKey(), missing));
    }

    private static ApiException gridPositionDuplicate(String field, String zoneCode, Integer row,
                                                      Integer col, Integer level) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(InventoryResponseKey.GRID_ROW.getKey(), row);
        params.put(InventoryResponseKey.GRID_COL.getKey(), col);
        params.put(InventoryResponseKey.GRID_LEVEL.getKey(), level);
        params.put(InventoryResponseKey.ZONE_CODE.getKey(), zoneCode);
        return InventorySupport.fieldError(409, InventoryErrorCode.INV_LOCATION_GRID_POSITION_DUPLICATE,
            "Grid position already exists", field, params);
    }

    private static void validateGridPositive(Integer value, String field, int max) {
        if (value == null) {
            return;
        }
        if (value < 1 || value > max) {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put(InventoryResponseKey.MIN.getKey(), 1);
            if (max != Integer.MAX_VALUE) {
                params.put(InventoryResponseKey.MAX.getKey(), max);
            }
            throw InventorySupport.fieldError(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                "Grid coordinate must be a positive integer", field, params);
        }
    }

    private static void validateRackGridRow(Integer gridRow) {
        validateGridPositive(gridRow, InventoryResponseKey.GRID_ROW.getKey(), 1000);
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
            boolean before = wh.isActive;
            wh.isActive = active;
            wh.updatedAt = Instant.now();
            audit.record(tenantId, guard.actorId(), "WAREHOUSE", id, InventoryAuditEvent.STATUS_CHANGE,
                Map.of(InventoryResponseKey.IS_ACTIVE.getKey(), before),
                Map.of(InventoryResponseKey.IS_ACTIVE.getKey(), active),
                "warehouse status change");
            return enricher.warehouseDto(tenantId, wh);
        });
    }

    private void validateBranch(UUID branchId) {
        if (branchId == null) {
            return;
        }
        List<OrganizationDirectoryPort.BranchView> rows = enricher.branchRows();
        if (rows == null) {
            // Port unavailable: documented fallback, keep the client-supplied branch_id.
            return;
        }
        boolean found = rows.stream().anyMatch(b -> b != null && branchId.equals(b.id())
            && (b.status() == null || "ACTIVE".equalsIgnoreCase(b.status())));
        if (!found) {
            throw InventorySupport.fieldError(400, InventoryErrorCode.INV_BRANCH_NOT_FOUND,
                "Branch does not exist or is inactive", InventoryResponseKey.BRANCH_ID.getKey(),
                Map.of(InventoryResponseKey.BRANCH_ID.getKey(), branchId.toString()));
        }
    }

    // ---------------------------------------------------------------------
    // Zones / Racks / Bins (AC-05)
    // ---------------------------------------------------------------------

    public List<ZoneDto> listZones(UUID tenantId, UUID warehouseId) {
        return tx.run(tenantId, () -> {
            guard.requireWarehouse(tenantId, warehouseId);
            return zones.find("tenantId = ?1 and warehouseId = ?2 order by sortOrder, code",
                    tenantId, warehouseId).list().stream().map(MasterDataService::zoneDto).toList();
        });
    }

    public ZoneDto createZone(UUID tenantId, String code, String name, Integer sortOrder, UUID warehouseId) {
        return tx.run(tenantId, () -> {
            Warehouse wh = guard.requireWarehouse(tenantId, warehouseId);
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
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.CODE.getKey(), zone.code);
            after.put(InventoryResponseKey.NAME.getKey(), zone.name);
            after.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), wh.id.toString());
            after.put(InventoryResponseKey.ZONE_ID_NAME.getKey(), zone.id.toString());
            after.put(InventoryResponseKey.RACK_ID.getKey(), null);
            audit.record(tenantId, guard.actorId(), "WAREHOUSE_ZONE", zone.id,
                InventoryAuditEvent.CREATE, null, after, null);
            return zoneDto(zone);
        });
    }

    public RackDto createRack(UUID tenantId, UUID zoneId, CreateRackRequest req) {
        return tx.run(tenantId, () -> {
            WarehouseZone zone = zones.findById(zoneId);
            if (zone == null || !tenantId.equals(zone.tenantId)) {
                throw InventorySupport.notFound(InventoryErrorCode.INV_ZONE_NOT_FOUND,
                    Map.of(InventoryResponseKey.ZONE_ID_NAME.getKey(), String.valueOf(zoneId)));
            }
            String code = InventorySupport.requireText(req.code(), "code");
            if (racks.count("tenantId = ?1 and zoneId = ?2 and code = ?3", tenantId, zoneId, code) > 0) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_RACK_CODE_EXISTS, Map.of(InventoryResponseKey.CODE.getKey(), code));
            }
            validateRackGridRow(req.gridRow());
            if (req.gridRow() != null && racks.count(
                    "tenantId = ?1 and zoneId = ?2 and gridRow = ?3", tenantId, zoneId, req.gridRow()) > 0) {
                throw gridPositionDuplicate(InventoryResponseKey.GRID_ROW.getKey(), zone.code,
                    req.gridRow(), null, null);
            }
            WarehouseRack rack = new WarehouseRack();
            rack.id = UUID.randomUUID();
            rack.tenantId = tenantId;
            rack.warehouseId = zone.warehouseId;
            rack.zoneId = zoneId;
            rack.code = code;
            rack.name = req.name();
            rack.sortOrder = req.sortOrder() == null ? 0 : req.sortOrder();
            rack.gridRow = req.gridRow();
            rack.createdAt = Instant.now();
            racks.persist(rack);
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.CODE.getKey(), rack.code);
            after.put(InventoryResponseKey.NAME.getKey(), rack.name);
            after.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), rack.warehouseId.toString());
            after.put(InventoryResponseKey.ZONE_ID_NAME.getKey(), rack.zoneId.toString());
            after.put(InventoryResponseKey.RACK_ID.getKey(), rack.id.toString());
            after.put(InventoryResponseKey.SORT_ORDER_NAME.getKey(), rack.sortOrder);
            after.put(InventoryResponseKey.GRID_ROW.getKey(), rack.gridRow);
            audit.record(tenantId, guard.actorId(), "WAREHOUSE_RACK", rack.id,
                InventoryAuditEvent.CREATE, null, after, null);
            return rackDto(rack);
        });
    }

    public List<RackDto> listRacks(UUID tenantId, UUID warehouseId, UUID zoneId) {
        return tx.run(tenantId, () -> {
            guard.requireWarehouse(tenantId, warehouseId);
            return racks.find(
                    "tenantId = ?1 and warehouseId = ?2 and (?3 is null or zoneId = ?3) order by code",
                    tenantId, warehouseId, zoneId).list().stream()
                .map(MasterDataService::rackDto).toList();
        });
    }

    public List<BinDto> listBins(UUID tenantId, UUID warehouseId, UUID zoneId, UUID rackId, Boolean frozen,
                                 int page, int size) {
        return tx.run(tenantId, () -> {
            guard.requireWarehouse(tenantId, warehouseId);
            List<WarehouseBin> pageRows = bins.find(
                    "tenantId = ?1 and warehouseId = ?2 and (?3 is null or zoneId = ?3) "
                    + "and (?4 is null or rackId = ?4) and (?5 is null or isFrozen = ?5) order by code",
                    tenantId, warehouseId, zoneId, rackId, frozen)
                .page(InventorySupport.page(page), InventorySupport.size(size)).list();
            return enricher.binDtos(tenantId, pageRows);
        });
    }

    public long countBins(UUID tenantId, UUID warehouseId, UUID zoneId, UUID rackId, Boolean frozen) {
        return tx.run(tenantId, () -> {
            guard.requireWarehouse(tenantId, warehouseId);
            return bins.count(
                "tenantId = ?1 and warehouseId = ?2 and (?3 is null or zoneId = ?3) "
                + "and (?4 is null or rackId = ?4) and (?5 is null or isFrozen = ?5)",
                tenantId, warehouseId, zoneId, rackId, frozen);
        });
    }

    public BinDto createBin(UUID tenantId, UUID warehouseId, CreateBinRequest req) {
        return tx.run(tenantId, () -> {
            Warehouse wh = guard.requireWarehouse(tenantId, warehouseId);
            WarehouseZone zone = null;
            if (req.zoneId() != null) {
                zone = zones.findById(req.zoneId());
                if (zone == null || !tenantId.equals(zone.tenantId)) {
                    throw InventorySupport.notFound(InventoryErrorCode.INV_ZONE_NOT_FOUND,
                        Map.of(InventoryResponseKey.ZONE_ID_NAME.getKey(), req.zoneId().toString()));
                }
                if (!warehouseId.equals(zone.warehouseId)) {
                    throw InventorySupport.fieldError(400, InventoryErrorCode.INV_ZONE_WAREHOUSE_MISMATCH,
                        "Zone does not belong to the warehouse", InventoryResponseKey.ZONE_ID_NAME.getKey(),
                        Map.of(InventoryResponseKey.ZONE_ID_NAME.getKey(), zone.id.toString(),
                            InventoryResponseKey.WAREHOUSE_ID.getKey(), warehouseId.toString()));
                }
            }
            WarehouseRack rack = null;
            if (req.rackId() != null) {
                rack = racks.findById(req.rackId());
                if (rack == null || !tenantId.equals(rack.tenantId)) {
                    throw InventorySupport.notFound(InventoryErrorCode.INV_BIN_NOT_FOUND,
                        Map.of(InventoryResponseKey.RACK_ID.getKey(), req.rackId().toString()));
                }
                if (!warehouseId.equals(rack.warehouseId)) {
                    throw InventorySupport.fieldError(400, InventoryErrorCode.INV_RACK_WAREHOUSE_MISMATCH,
                        "Rack does not belong to the warehouse", InventoryResponseKey.RACK_ID.getKey(),
                        Map.of(InventoryResponseKey.RACK_ID.getKey(), rack.id.toString(),
                            InventoryResponseKey.WAREHOUSE_ID.getKey(), warehouseId.toString()));
                }
                if (req.zoneId() != null && !req.zoneId().equals(rack.zoneId)) {
                    throw InventorySupport.fieldError(400, InventoryErrorCode.INV_RACK_ZONE_MISMATCH,
                        "Rack does not belong to the zone", InventoryResponseKey.RACK_ID.getKey(),
                        Map.of(InventoryResponseKey.ZONE_ID_NAME.getKey(), req.zoneId().toString(),
                            "actual_zone_id", rack.zoneId.toString()));
                }
            }
            String code = InventorySupport.requireText(req.code(), "code");
            if (bins.count("tenantId = ?1 and warehouseId = ?2 and code = ?3", tenantId, warehouseId, code) > 0) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_BIN_CODE_EXISTS, Map.of(InventoryResponseKey.CODE.getKey(), code));
            }
            validateBinGridForSingle(req, tenantId);
            UUID effectiveZoneId = req.zoneId() != null ? req.zoneId() : (rack != null ? rack.zoneId : null);
            WarehouseZone effectiveZone = zone;
            if (effectiveZone == null && effectiveZoneId != null) {
                effectiveZone = zones.findById(effectiveZoneId);
            }
            if (req.gridRow() != null && effectiveZoneId == null) {
                throw InventorySupport.fieldError(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    "A zone is required to assign a grid slot",
                    InventoryResponseKey.ZONE_ID_NAME.getKey(),
                    Map.of(InventoryResponseKey.MISSING.getKey(), "zone_id"));
            }
            if (rack != null && rack.gridRow != null && req.gridRow() != null
                && !rack.gridRow.equals(req.gridRow())) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put(InventoryResponseKey.EXPECTED_RACK_ROW.getKey(), rack.gridRow);
                throw InventorySupport.fieldError(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    "Bin grid row does not match the rack grid row",
                    InventoryResponseKey.GRID_ROW.getKey(), params);
            }
            if (req.gridRow() != null && req.gridCol() != null && effectiveZoneId != null) {
                int levelKey = req.gridLevel() == null ? 0 : req.gridLevel();
                boolean duplicate = bins.find(
                        "tenantId = ?1 and zoneId = ?2 and gridRow = ?3 and gridCol = ?4",
                        tenantId, effectiveZoneId, req.gridRow(), req.gridCol()).list().stream()
                    .anyMatch(b -> (b.gridLevel == null ? 0 : b.gridLevel) == levelKey);
                if (duplicate) {
                    throw gridPositionDuplicate(InventoryResponseKey.GRID_COL.getKey(),
                        effectiveZone == null ? null : effectiveZone.code,
                        req.gridRow(), req.gridCol(), req.gridLevel());
                }
            }
            WarehouseBin bin = new WarehouseBin();
            bin.id = UUID.randomUUID();
            bin.tenantId = tenantId;
            bin.warehouseId = warehouseId;
            bin.zoneId = effectiveZoneId;
            bin.rackId = req.rackId();
            bin.code = code;
            bin.name = req.name();
            bin.isActive = true;
            bin.isFrozen = false;
            bin.isDefault = false;
            bin.gridRow = req.gridRow();
            bin.gridCol = req.gridCol();
            bin.gridLevel = req.gridLevel();
            bin.createdAt = Instant.now();
            bins.persist(bin);
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.CODE.getKey(), bin.code);
            after.put(InventoryResponseKey.NAME.getKey(), bin.name);
            after.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), wh.id.toString());
            after.put(InventoryResponseKey.ZONE_ID_NAME.getKey(), bin.zoneId == null ? null : bin.zoneId.toString());
            after.put(InventoryResponseKey.RACK_ID.getKey(), bin.rackId == null ? null : bin.rackId.toString());
            after.put(InventoryResponseKey.GRID_ROW.getKey(), bin.gridRow);
            after.put(InventoryResponseKey.GRID_COL.getKey(), bin.gridCol);
            after.put(InventoryResponseKey.GRID_LEVEL.getKey(), bin.gridLevel);
            audit.record(tenantId, guard.actorId(), "WAREHOUSE_BIN", bin.id,
                InventoryAuditEvent.CREATE, null, after, null);
            return enricher.binDto(tenantId, bin);
        });
    }

    public BinDto freezeBin(UUID tenantId, UUID binId, boolean frozen, String reason) {
        return tx.run(tenantId, () -> {
            WarehouseBin bin = guard.requireBin(tenantId, binId);
            if (reason == null || reason.isBlank()) {
                throw InventorySupport.validation(InventoryResponseKey.REASON.getKey(),
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            boolean before = bin.isFrozen;
            bin.isFrozen = frozen;
            Map<String, Object> beforeMap = new LinkedHashMap<>();
            beforeMap.put(InventoryResponseKey.IS_FROZEN.getKey(), before);
            Map<String, Object> afterMap = new LinkedHashMap<>();
            afterMap.put(InventoryResponseKey.IS_FROZEN.getKey(), frozen);
            audit.record(tenantId, guard.actorId(), "WAREHOUSE_BIN", bin.id,
                InventoryAuditEvent.STATUS_CHANGE, beforeMap, afterMap, reason.trim());
            return enricher.binDto(tenantId, bin);
        });
    }

    public BinDto setDefaultBin(UUID tenantId, UUID binId) {
        return tx.run(tenantId, () -> {
            WarehouseBin bin = guard.requireBin(tenantId, binId);
            guard.requireWarehouse(tenantId, bin.warehouseId);
            boolean before = bin.isDefault;
            for (WarehouseBin other : bins.find(
                    "tenantId = ?1 and warehouseId = ?2 and id <> ?3 and isDefault = true",
                    tenantId, bin.warehouseId, bin.id).list()) {
                other.isDefault = false;
            }
            bin.isDefault = true;
            Map<String, Object> beforeMap = new LinkedHashMap<>();
            beforeMap.put(InventoryResponseKey.IS_DEFAULT.getKey(), before);
            Map<String, Object> afterMap = new LinkedHashMap<>();
            afterMap.put(InventoryResponseKey.IS_DEFAULT.getKey(), true);
            afterMap.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), bin.warehouseId.toString());
            audit.record(tenantId, guard.actorId(), "WAREHOUSE_BIN", bin.id,
                InventoryAuditEvent.STATUS_CHANGE, beforeMap, afterMap, "set default bin");
            return enricher.binDto(tenantId, bin);
        });
    }

    // ---------------------------------------------------------------------
    // SKU / UoM (AC-06)
    // ---------------------------------------------------------------------

    public List<SkuDto> listSkus(UUID tenantId, UUID categoryId, String trackingMode, String status,
                                 String q, int page, int size) {
        return tx.run(tenantId, () -> {
            List<Sku> filtered = filteredSkus(tenantId, categoryId, trackingMode, status, q);
            int p = InventorySupport.page(page);
            int s = InventorySupport.size(size);
            int from = Math.min(p * s, filtered.size());
            List<Sku> pageRows = filtered.subList(from, Math.min(from + s, filtered.size()));
            return enricher.skuDtos(tenantId, pageRows);
        });
    }

    public long countSkus(UUID tenantId, UUID categoryId, String trackingMode, String status, String q) {
        return tx.run(tenantId, () -> (long) filteredSkus(tenantId, categoryId, trackingMode, status, q).size());
    }

    private List<Sku> filteredSkus(UUID tenantId, UUID categoryId, String trackingMode, String status,
                                   String q) {
        InventoryTrackingMode modeValue = null;
        if (trackingMode != null && !trackingMode.isBlank()) {
            try {
                modeValue = InventoryTrackingMode.valueOf(trackingMode.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw InventorySupport.validation("tracking_mode",
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
        }
        Boolean active = null;
        if (status != null && !status.isBlank()) {
            String normalized = status.trim().toUpperCase(Locale.ROOT);
            if ("ACTIVE".equals(normalized)) {
                active = true;
            } else if ("INACTIVE".equals(normalized)) {
                active = false;
            } else {
                throw InventorySupport.validation("status",
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
        }
        String needle = q == null || q.isBlank() ? null : q.trim().toLowerCase(Locale.ROOT);
        List<Sku> all = skus.find("tenantId = ?1 order by skuCode", tenantId).list();
        List<Sku> out = new ArrayList<>();
        for (Sku s : all) {
            if (categoryId != null && !categoryId.equals(s.categoryId)) {
                continue;
            }
            if (modeValue != null && s.trackingMode != modeValue) {
                continue;
            }
            if (active != null && s.isActive != active) {
                continue;
            }
            if (needle != null && !(contains(needle, s.skuCode) || contains(needle, s.barcode)
                || contains(needle, s.name))) {
                continue;
            }
            out.add(s);
        }
        return out;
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
            String name = InventorySupport.requireText(req.name(), "name");
            InventoryTrackingMode tracking = InventorySupport.parseEnum(InventoryTrackingMode.class,
                req.trackingMode(), "tracking_mode", InventoryTrackingMode.NONE);
            BigDecimal minQty = req.minQty() == null ? BigDecimal.ZERO : req.minQty();
            if (minQty.signum() < 0) {
                throw InventorySupport.validation(InventoryResponseKey.MIN_QTY.getKey(),
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            BigDecimal safetyStock = req.safetyStock() == null ? BigDecimal.ZERO : req.safetyStock();
            if (safetyStock.signum() < 0) {
                throw InventorySupport.validation(InventoryResponseKey.SAFETY_STOCK.getKey(),
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            BigDecimal maxQty = req.maxQty();
            if (maxQty != null && maxQty.signum() < 0) {
                throw InventorySupport.validation(InventoryResponseKey.MAX_QTY.getKey(),
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            if (maxQty != null && maxQty.compareTo(minQty) < 0) {
                throw InventorySupport.validation(InventoryResponseKey.MAX_QTY.getKey(),
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            List<UomRow> uomRows = validateCreateUoms(tenantId, req);
            UomRow baseRow = uomRows.stream().filter(r -> r.isBase).findFirst().orElseThrow();
            if (req.baseUomId() != null && !req.baseUomId().equals(baseRow.uomId)) {
                throw InventorySupport.fieldError(409, InventoryErrorCode.INV_BASE_UOM_CONFLICT,
                    "Base UoM does not match the is_base row", InventoryResponseKey.BASE_UOM_ID.getKey(),
                    Map.of(InventoryResponseKey.BASE_UOM_ID.getKey(), req.baseUomId().toString()));
            }
            Sku sku = new Sku();
            sku.id = UUID.randomUUID();
            sku.tenantId = tenantId;
            sku.skuCode = code;
            sku.barcode = req.barcode();
            sku.name = name;
            sku.nameEn = req.nameEn();
            sku.categoryId = req.categoryId();
            sku.trackingMode = tracking;
            sku.baseUomId = baseRow.uomId;
            sku.minQty = minQty;
            sku.maxQty = maxQty;
            sku.safetyStock = safetyStock;
            sku.isActive = true;
            sku.customFieldsData = req.customFieldsData();
            sku.formVersion = req.formVersion();
            sku.createdBy = actorId;
            sku.createdAt = Instant.now();
            sku.updatedAt = sku.createdAt;
            skus.persist(sku);
            for (UomRow row : uomRows) {
                persistUom(tenantId, sku, row);
            }
            Map<String, Object> after = skuAuditMap(sku);
            audit.record(tenantId, actorId, "SKU", sku.id, InventoryAuditEvent.CREATE,
                null, after, null);
            return enricher.skuDto(tenantId, sku);
        });
    }

    private record UomRow(UUID uomId, String uomCode, BigDecimal conversionFactor, boolean isBase,
                          String barcode) {}

    private List<UomRow> validateCreateUoms(UUID tenantId, CreateSkuRequest req) {
        List<SkuUomRequest> list = req.uoms();
        if (list == null || list.isEmpty()) {
            throw InventorySupport.fieldError(422, InventoryErrorCode.INV_UOM_CONVERSION_MISSING,
                "At least one UoM row with is_base=true is required", "uoms", Map.of());
        }
        List<UomRow> rows = new ArrayList<>();
        Set<UUID> usedIds = new HashSet<>();
        int baseCount = 0;
        for (int i = 0; i < list.size(); i++) {
            SkuUomRequest u = list.get(i);
            if (u == null) {
                throw InventorySupport.validation("uoms[" + i + "]", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            if (u.uomCode() == null || u.uomCode().isBlank()) {
                throw InventorySupport.validation("uoms[" + i + "].uom_code",
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            if (u.conversionFactor() == null || u.conversionFactor().signum() <= 0) {
                throw InventorySupport.validation("uoms[" + i + "].conversion_factor",
                    InventoryErrorCode.INV_UOM_CONVERSION_MISSING, Map.of());
            }
            boolean base = Boolean.TRUE.equals(u.isBase());
            UUID uomId = u.uomId() == null ? UUID.randomUUID() : u.uomId();
            if (u.uomId() != null && !usedIds.add(uomId)) {
                throw InventorySupport.fieldError(409, InventoryErrorCode.INV_UOM_DUPLICATE,
                    "Duplicate UoM id", "uoms[" + i + "].uom_id",
                    Map.of(InventoryResponseKey.UOM_ID.getKey(), uomId.toString()));
            }
            if (base) {
                baseCount++;
                if (u.conversionFactor().compareTo(BigDecimal.ONE) != 0) {
                    throw InventorySupport.fieldError(409, InventoryErrorCode.INV_BASE_UOM_CONFLICT,
                        "Base UoM conversion factor must be 1", "uoms[" + i + "].conversion_factor",
                        Map.of(InventoryResponseKey.CONVERSION_FACTOR.getKey(),
                            u.conversionFactor().toPlainString()));
                }
            }
            rows.add(new UomRow(uomId, u.uomCode().trim(), u.conversionFactor(), base, u.barcode()));
        }
        if (baseCount == 0) {
            throw InventorySupport.fieldError(422, InventoryErrorCode.INV_UOM_CONVERSION_MISSING,
                "At least one UoM row with is_base=true is required", "uoms", Map.of());
        }
        if (baseCount > 1) {
            throw InventorySupport.fieldError(409, InventoryErrorCode.INV_BASE_UOM_CONFLICT,
                "Exactly one UoM row may be the base UoM", "uoms", Map.of());
        }
        return rows;
    }

    public SkuDto updateSku(UUID tenantId, UUID id, UpdateSkuRequest req) {
        return tx.run(tenantId, () -> {
            Sku sku = requireSku(tenantId, id);
            if (req.minQty() != null && req.minQty().signum() < 0) {
                throw InventorySupport.validation(InventoryResponseKey.MIN_QTY.getKey(),
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            if (req.safetyStock() != null && req.safetyStock().signum() < 0) {
                throw InventorySupport.validation(InventoryResponseKey.SAFETY_STOCK.getKey(),
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            if (req.maxQty() != null && req.maxQty().signum() < 0) {
                throw InventorySupport.validation(InventoryResponseKey.MAX_QTY.getKey(),
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            BigDecimal nextMin = req.minQty() != null ? req.minQty() : sku.minQty;
            BigDecimal nextMax = req.maxQty() != null ? req.maxQty() : sku.maxQty;
            if (nextMax != null && nextMin != null && nextMax.compareTo(nextMin) < 0) {
                throw InventorySupport.validation(InventoryResponseKey.MAX_QTY.getKey(),
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            Map<String, Object> before = skuAuditMap(sku);
            if (req.name() != null) sku.name = req.name();
            if (req.nameEn() != null) sku.nameEn = req.nameEn();
            if (req.categoryId() != null) sku.categoryId = req.categoryId();
            if (req.minQty() != null) sku.minQty = req.minQty();
            if (req.maxQty() != null) sku.maxQty = req.maxQty();
            if (req.safetyStock() != null) sku.safetyStock = req.safetyStock();
            if (req.barcode() != null) sku.barcode = req.barcode();
            if (req.customFieldsData() != null) sku.customFieldsData = req.customFieldsData();
            if (req.formVersion() != null) sku.formVersion = req.formVersion();
            sku.updatedAt = Instant.now();
            audit.record(tenantId, guard.actorId(), "SKU", id, InventoryAuditEvent.UPDATE,
                before, skuAuditMap(sku), req.formVersion());
            return enricher.skuDto(tenantId, sku);
        });
    }

    private static Map<String, Object> skuAuditMap(Sku sku) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put(InventoryResponseKey.SKU_CODE.getKey(), sku.skuCode);
        out.put(InventoryResponseKey.NAME.getKey(), sku.name);
        out.put(InventoryResponseKey.BARCODE.getKey(), sku.barcode);
        out.put(InventoryResponseKey.MIN_QTY.getKey(), sku.minQty == null ? null : sku.minQty.toPlainString());
        out.put(InventoryResponseKey.MAX_QTY.getKey(), sku.maxQty == null ? null : sku.maxQty.toPlainString());
        out.put(InventoryResponseKey.SAFETY_STOCK.getKey(), sku.safetyStock == null ? null : sku.safetyStock.toPlainString());
        out.put(InventoryResponseKey.CATEGORY_ID.getKey(), sku.categoryId == null ? null : sku.categoryId.toString());
        return out;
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
            audit.record(tenantId, guard.actorId(), "SKU", id,
                InventoryAuditEvent.STATUS_CHANGE,
                Map.of(InventoryResponseKey.STATUS.getKey(), before ? "ACTIVE" : "INACTIVE"),
                Map.of(InventoryResponseKey.STATUS.getKey(), active ? "ACTIVE" : "INACTIVE"),
                "SKU status change");
            return enricher.skuDto(tenantId, sku);
        });
    }

    public List<SkuUomDto> listUoms(UUID tenantId, UUID skuId) {
        return tx.run(tenantId, () -> {
            requireSku(tenantId, skuId);
            return skuUoms.find("tenantId = ?1 and skuId = ?2 order by isBase desc, id", tenantId, skuId)
                .list().stream().map(MasterDataService::uomDto).toList();
        });
    }

    public SkuUomDto createUom(UUID tenantId, UUID skuId, SkuUomRequest req) {
        return tx.run(tenantId, () -> {
            Sku sku = requireSku(tenantId, skuId);
            if (req == null) {
                throw InventorySupport.validation("uom_code", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            if (req.uomCode() == null || req.uomCode().isBlank()) {
                throw InventorySupport.validation(InventoryResponseKey.UOM_CODE.getKey(),
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            if (req.conversionFactor() == null || req.conversionFactor().signum() <= 0) {
                throw InventorySupport.validation(InventoryResponseKey.CONVERSION_FACTOR.getKey(),
                    InventoryErrorCode.INV_UOM_CONVERSION_MISSING, Map.of());
            }
            boolean isBase = Boolean.TRUE.equals(req.isBase());
            UUID resolvedUomId = req.uomId() != null ? req.uomId()
                : (isBase ? sku.baseUomId : UUID.randomUUID());
            if (resolvedUomId == null) {
                resolvedUomId = UUID.randomUUID();
            }
            if (isBase) {
                if (req.uomId() != null && !req.uomId().equals(sku.baseUomId)) {
                    throw InventorySupport.fieldError(409, InventoryErrorCode.INV_BASE_UOM_CONFLICT,
                        "Base UoM must match the SKU base UoM", InventoryResponseKey.BASE_UOM_ID.getKey(),
                        Map.of(InventoryResponseKey.BASE_UOM_ID.getKey(), sku.baseUomId.toString()));
                }
                if (skuUoms.count("tenantId = ?1 and skuId = ?2 and isBase = true", tenantId, skuId) > 0) {
                    throw InventorySupport.fieldError(409, InventoryErrorCode.INV_BASE_UOM_CONFLICT,
                        "SKU already declares a base UoM", InventoryResponseKey.BASE_UOM_ID.getKey(),
                        Map.of(InventoryResponseKey.BASE_UOM_ID.getKey(), sku.baseUomId.toString()));
                }
                if (req.conversionFactor().compareTo(BigDecimal.ONE) != 0) {
                    throw InventorySupport.fieldError(409, InventoryErrorCode.INV_BASE_UOM_CONFLICT,
                        "Base UoM conversion factor must be 1", InventoryResponseKey.CONVERSION_FACTOR.getKey(),
                        Map.of(InventoryResponseKey.CONVERSION_FACTOR.getKey(),
                            req.conversionFactor().toPlainString()));
                }
            }
            if (skuUoms.count("tenantId = ?1 and skuId = ?2 and uomId = ?3", tenantId, skuId, resolvedUomId) > 0) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_UOM_DUPLICATE,
                    Map.of(InventoryResponseKey.UOM_ID.getKey(), resolvedUomId.toString()));
            }
            SkuUom uom = persistUom(tenantId, sku,
                new UomRow(resolvedUomId, req.uomCode().trim(), req.conversionFactor(), isBase, req.barcode()));
            return uomDto(uom);
        });
    }

    public List<LotDto> listLots(UUID tenantId, UUID skuId, String qcStatus, String q, int page, int size) {
        return tx.run(tenantId, () -> {
            InventoryLotQcStatus qc = parseQcStatus(qcStatus);
            String needle = q == null || q.isBlank() ? null : q.trim().toLowerCase(Locale.ROOT);
            List<Lot> filtered = new ArrayList<>();
            for (Lot lot : lots.find("tenantId = ?1 order by lotNo", tenantId).list()) {
                if (skuId != null && !skuId.equals(lot.skuId)) {
                    continue;
                }
                if (qc != null && lot.qcStatus != qc) {
                    continue;
                }
                if (needle != null && !contains(needle, lot.lotNo)) {
                    continue;
                }
                filtered.add(lot);
            }
            int p = InventorySupport.page(page);
            int s = InventorySupport.size(size);
            int from = Math.min(p * s, filtered.size());
            List<Lot> pageRows = filtered.subList(from, Math.min(from + s, filtered.size()));
            return enricher.lotDtos(tenantId, pageRows);
        });
    }

    public long countLots(UUID tenantId, UUID skuId, String qcStatus, String q) {
        return tx.run(tenantId, () -> {
            InventoryLotQcStatus qc = parseQcStatus(qcStatus);
            String needle = q == null || q.isBlank() ? null : q.trim().toLowerCase(Locale.ROOT);
            long count = 0;
            for (Lot lot : lots.find("tenantId = ?1", tenantId).list()) {
                if (skuId != null && !skuId.equals(lot.skuId)) {
                    continue;
                }
                if (qc != null && lot.qcStatus != qc) {
                    continue;
                }
                if (needle != null && !contains(needle, lot.lotNo)) {
                    continue;
                }
                count++;
            }
            return count;
        });
    }

    private static InventoryLotQcStatus parseQcStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return InventoryLotQcStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw InventorySupport.validation("qc_status",
                InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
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
                Map.of(InventoryResponseKey.QC_STATUS.getKey(), String.valueOf(beforeQc)),
                Map.of(InventoryResponseKey.QC_STATUS.getKey(), String.valueOf(lot.qcStatus)),
                req.reason());
            return enricher.lotDtos(tenantId, List.of(lot)).get(0);
        });
    }

    public List<SerialDto> listSerials(UUID tenantId, UUID skuId, String status, String serialNo,
                                       int page, int size) {
        return tx.run(tenantId, () -> {
            InventorySerialStatus statusValue = parseSerialStatus(status);
            List<Serial> filtered = new ArrayList<>();
            for (Serial serial : serials.find("tenantId = ?1 order by serialNo", tenantId).list()) {
                if (skuId != null && !skuId.equals(serial.skuId)) {
                    continue;
                }
                if (statusValue != null && serial.status != statusValue) {
                    continue;
                }
                if (serialNo != null && !serialNo.isBlank()
                    && !serialNo.equals(serial.serialNo)) {
                    continue;
                }
                filtered.add(serial);
            }
            int p = InventorySupport.page(page);
            int s = InventorySupport.size(size);
            int from = Math.min(p * s, filtered.size());
            List<Serial> pageRows = filtered.subList(from, Math.min(from + s, filtered.size()));
            return enricher.serialDtos(tenantId, pageRows);
        });
    }

    public long countSerials(UUID tenantId, UUID skuId, String status, String serialNo) {
        return tx.run(tenantId, () -> {
            InventorySerialStatus statusValue = parseSerialStatus(status);
            long count = 0;
            for (Serial serial : serials.find("tenantId = ?1", tenantId).list()) {
                if (skuId != null && !skuId.equals(serial.skuId)) {
                    continue;
                }
                if (statusValue != null && serial.status != statusValue) {
                    continue;
                }
                if (serialNo != null && !serialNo.isBlank()
                    && !serialNo.equals(serial.serialNo)) {
                    continue;
                }
                count++;
            }
            return count;
        });
    }

    private static InventorySerialStatus parseSerialStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return InventorySerialStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw InventorySupport.validation("status",
                InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
    }

    public Sku requireSkuEntity(UUID tenantId, UUID skuId) {
        return requireSku(tenantId, skuId);
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private SkuUom persistUom(UUID tenantId, Sku sku, UomRow row) {
        SkuUom uom = new SkuUom();
        uom.id = UUID.randomUUID();
        uom.tenantId = tenantId;
        uom.skuId = sku.id;
        uom.uomId = row.uomId;
        uom.uomCode = row.uomCode;
        uom.conversionFactor = row.conversionFactor;
        uom.barcode = row.barcode;
        uom.isBase = row.isBase;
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

    private static boolean contains(String needle, String value) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    static ZoneDto zoneDto(WarehouseZone z) {
        return new ZoneDto(z.id, z.code, z.name, z.sortOrder);
    }

    static RackDto rackDto(WarehouseRack r) {
        return new RackDto(r.id, r.zoneId, r.code, r.name, r.sortOrder, r.gridRow);
    }

    private static void validateBinGridForSingle(CreateBinRequest req, UUID tenantId) {
        Integer row = req.gridRow();
        Integer col = req.gridCol();
        Integer level = req.gridLevel();
        if (level != null && (row == null || col == null)) {
            throw InventorySupport.fieldError(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                "grid_level requires grid_row and grid_col",
                InventoryResponseKey.GRID_LEVEL.getKey(),
                Map.of(InventoryResponseKey.MISSING.getKey(), "grid_row,grid_col"));
        }
        if (row != null && col == null) {
            throw InventorySupport.fieldError(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                "grid_row and grid_col must be provided together",
                InventoryResponseKey.GRID_COL.getKey(),
                Map.of(InventoryResponseKey.MISSING.getKey(), InventoryResponseKey.GRID_COL.getKey()));
        }
        if (row == null && col != null) {
            throw InventorySupport.fieldError(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                "grid_row and grid_col must be provided together",
                InventoryResponseKey.GRID_ROW.getKey(),
                Map.of(InventoryResponseKey.MISSING.getKey(), InventoryResponseKey.GRID_ROW.getKey()));
        }
        validateGridPositive(row, InventoryResponseKey.GRID_ROW.getKey(), Integer.MAX_VALUE);
        validateGridPositive(col, InventoryResponseKey.GRID_COL.getKey(), Integer.MAX_VALUE);
        validateGridPositive(level, InventoryResponseKey.GRID_LEVEL.getKey(), Integer.MAX_VALUE);
    }

    static SkuUomDto uomDto(SkuUom u) {
        return new SkuUomDto(u.id, u.uomId, u.uomCode, u.conversionFactor, u.isBase);
    }
}
