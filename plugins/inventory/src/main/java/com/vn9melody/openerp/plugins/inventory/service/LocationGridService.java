package com.vn9melody.openerp.plugins.inventory.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAuditEvent;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.BulkBinRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.BulkLocationRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.BulkRackRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.BulkZoneRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.BulkLocationResultDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.RackDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.ZoneDto;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseBin;
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseRack;
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseZone;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseBinRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseRackRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseZoneRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Rework 5 / DES-API-S13-004 §4.2 — bulk location grid (zones / racks / bins).
 * All-or-nothing validation before any persist, server-generated UUIDs, per-entity
 * audit rows and Redis idempotency (same key + same payload replays the stored result).
 */
@ApplicationScoped
public class LocationGridService {

    public static final int MAX_RACKS = 100;
    public static final int MAX_BINS = 2000;
    private static final int CODE_MAX = 64;
    private static final int NAME_MAX = 255;
    private static final int KEY_MAX = 120;
    private static final int MAX_ERRORS = 50;

    @Inject InventoryTx tx;
    @Inject InventoryPermissionGuard guard;
    @Inject InventoryAuditTrail audit;
    @Inject InventoryLocationGridIdempotency idempotency;
    @Inject ObjectMapper objectMapper;
    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseZoneRepository zones;
    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseRackRepository racks;
    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseBinRepository bins;

    public record BulkOutcome(BulkLocationResultDto result, boolean replay) {}

    public BulkOutcome createBulk(UUID tenantId, UUID warehouseId, BulkLocationRequest req) {
        if (req == null) {
            throw InventorySupport.validation(InventoryResponseKey.IDEMPOTENCY_KEY.getKey(),
                InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        String idempotencyKey = trimToNull(req.idempotencyKey());
        if (idempotencyKey == null) {
            throw InventorySupport.validation(InventoryResponseKey.IDEMPOTENCY_KEY.getKey(),
                InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        if (idempotencyKey.length() > KEY_MAX) {
            throw InventorySupport.fieldError(400, InventoryErrorCode.INV_VALIDATION_MAX_LENGTH,
                "idempotency_key exceeds the maximum length",
                InventoryResponseKey.IDEMPOTENCY_KEY.getKey(),
                Map.of(InventoryResponseKey.MAX.getKey(), KEY_MAX));
        }
        if ((req.zoneId() == null) == (req.zone() == null)) {
            Map<String, Object> params = new LinkedHashMap<>();
            if (req.zoneId() != null) {
                params.put(InventoryResponseKey.CONFLICT.getKey(), "zone");
            } else {
                params.put(InventoryResponseKey.MISSING.getKey(), "zone_id,zone");
            }
            throw InventorySupport.fieldError(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                "Exactly one of zone_id or zone must be provided",
                InventoryResponseKey.ZONE.getKey(), params);
        }
        List<BulkRackRequest> rackList = req.racks() == null ? List.of() : req.racks();
        List<BulkBinRequest> binList = req.bins() == null ? List.of() : req.bins();
        if (rackList.isEmpty() && binList.isEmpty()) {
            throw InventorySupport.fieldError(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                "At least one rack or bin is required", "racks", Map.of());
        }
        if (rackList.size() > MAX_RACKS || binList.size() > MAX_BINS) {
            List<ApiFieldError> errors = new ArrayList<>();
            Map<String, Object> limitParams = new LinkedHashMap<>();
            limitParams.put(InventoryResponseKey.MAX_RACKS.getKey(), MAX_RACKS);
            limitParams.put(InventoryResponseKey.MAX_BINS.getKey(), MAX_BINS);
            if (rackList.size() > MAX_RACKS) {
                Map<String, Object> params = new LinkedHashMap<>(limitParams);
                params.put(InventoryResponseKey.VALUE.getKey(), rackList.size());
                errors.add(new ApiFieldError("racks", InventoryErrorCode.INV_LOCATION_BULK_LIMIT_EXCEEDED,
                    params));
            }
            if (binList.size() > MAX_BINS) {
                Map<String, Object> params = new LinkedHashMap<>(limitParams);
                params.put(InventoryResponseKey.VALUE.getKey(), binList.size());
                errors.add(new ApiFieldError("bins", InventoryErrorCode.INV_LOCATION_BULK_LIMIT_EXCEEDED,
                    params));
            }
            throw new ApiException(400, InventoryErrorCode.INV_LOCATION_BULK_LIMIT_EXCEEDED,
                "Location bulk request exceeds the allowed limits", limitParams, errors);
        }

        String requestHash = requestHash(req, idempotencyKey);
        InventoryLocationGridIdempotency.Lookup lookup =
            idempotency.find(tenantId, warehouseId, idempotencyKey);
        if (lookup.found()) {
            if (requestHash.equals(lookup.requestHash()) && lookup.response() != null) {
                return new BulkOutcome(lookup.response(), true);
            }
            throw new ApiException(409, InventoryErrorCode.INV_IDEMPOTENCY_CONFLICT,
                "Idempotency key was already used with a different payload",
                Map.of(InventoryResponseKey.IDEMPOTENCY_KEY.getKey(), idempotencyKey));
        }

        BulkLocationResultDto result = tx.run(tenantId, () -> persistBulk(
            tenantId, warehouseId, req, rackList, binList));
        idempotency.store(tenantId, warehouseId, idempotencyKey, requestHash, result);
        return new BulkOutcome(result, false);
    }

    private String requestHash(BulkLocationRequest req, String idempotencyKey) {
        try {
            String json = objectMapper.writeValueAsString(req);
            return InventorySupport.hash(idempotencyKey, json);
        } catch (JsonProcessingException | RuntimeException e) {
            return InventorySupport.hash(idempotencyKey, String.valueOf(req));
        }
    }

    // ---------------------------------------------------------------------
    // Validation + persistence (single JTA transaction, all-or-nothing)
    // ---------------------------------------------------------------------

    private BulkLocationResultDto persistBulk(UUID tenantId, UUID warehouseId, BulkLocationRequest req,
                                              List<BulkRackRequest> rackList,
                                              List<BulkBinRequest> binList) {
        Warehouse warehouse = guard.requireWarehouse(tenantId, warehouseId);
        UUID actorId = guard.actorId();
        Instant now = Instant.now();
        Issues issues = new Issues();

        WarehouseZone existingZone = null;
        String newZoneCode = null;
        String newZoneName = null;
        int newZoneSortOrder = 0;
        UUID newZoneId = null;
        String zoneCodeForParams;

        if (req.zoneId() != null) {
            existingZone = zones.findById(req.zoneId());
            if (existingZone == null || !tenantId.equals(existingZone.tenantId)) {
                throw InventorySupport.fieldError(404, InventoryErrorCode.INV_ZONE_NOT_FOUND,
                    "Zone not found", InventoryResponseKey.ZONE_ID_NAME.getKey(),
                    Map.of(InventoryResponseKey.ZONE_ID_NAME.getKey(), req.zoneId().toString()));
            }
            if (!warehouseId.equals(existingZone.warehouseId)) {
                throw InventorySupport.fieldError(400, InventoryErrorCode.INV_ZONE_WAREHOUSE_MISMATCH,
                    "Zone does not belong to the warehouse", InventoryResponseKey.ZONE_ID_NAME.getKey(),
                    Map.of(InventoryResponseKey.ZONE_ID_NAME.getKey(), existingZone.id.toString(),
                        InventoryResponseKey.WAREHOUSE_ID.getKey(), warehouseId.toString()));
            }
            zoneCodeForParams = existingZone.code;
        } else {
            newZoneId = UUID.randomUUID();
            BulkZoneRequest zr = req.zone();
            newZoneCode = trimToNull(zr.code());
            newZoneName = zr.name() == null ? null : zr.name().trim();
            newZoneSortOrder = zr.sortOrder() == null ? 0 : zr.sortOrder();
            if (newZoneCode == null) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    "Zone code is required", "zone.code", Map.of());
            } else if (newZoneCode.length() > CODE_MAX) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_MAX_LENGTH,
                    "Zone code exceeds the maximum length", "zone.code",
                    Map.of(InventoryResponseKey.MAX.getKey(), CODE_MAX));
            } else if (zones.count("tenantId = ?1 and warehouseId = ?2 and code = ?3",
                    tenantId, warehouseId, newZoneCode) > 0) {
                issues.add(409, InventoryErrorCode.INV_ZONE_CODE_EXISTS,
                    "Zone code already exists", "zone.code",
                    Map.of(InventoryResponseKey.CODE.getKey(), newZoneCode));
            }
            if (newZoneName == null || newZoneName.isEmpty()) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    "Zone name is required", "zone.name", Map.of());
            } else if (newZoneName.length() > NAME_MAX) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_MAX_LENGTH,
                    "Zone name exceeds the maximum length", "zone.name",
                    Map.of(InventoryResponseKey.MAX.getKey(), NAME_MAX));
            }
            zoneCodeForParams = newZoneCode;
        }

        // Preload existing racks / bins once per request (no N+1).
        Map<String, WarehouseRack> existingRacksByCode = new HashMap<>();
        Set<Integer> existingRackRows = new HashSet<>();
        Map<UUID, WarehouseRack> loadedRacksById = new HashMap<>();
        if (existingZone != null) {
            for (WarehouseRack r : racks.find("tenantId = ?1 and zoneId = ?2",
                    tenantId, existingZone.id).list()) {
                existingRacksByCode.put(r.code, r);
                if (r.gridRow != null) {
                    existingRackRows.add(r.gridRow);
                }
                loadedRacksById.put(r.id, r);
            }
        }
        Set<UUID> requestedRackIds = new HashSet<>();
        for (BulkBinRequest br : binList) {
            if (br != null && br.rackId() != null) {
                requestedRackIds.add(br.rackId());
            }
        }
        requestedRackIds.removeAll(loadedRacksById.keySet());
        if (!requestedRackIds.isEmpty()) {
            for (WarehouseRack r : racks.find("tenantId = ?1 and id in ?2", tenantId, requestedRackIds)
                    .list()) {
                loadedRacksById.put(r.id, r);
            }
        }
        Set<String> requestedRackCodes = new HashSet<>();
        for (BulkBinRequest br : binList) {
            if (br != null) {
                String rc = trimToNull(br.rackCode());
                if (rc != null) {
                    requestedRackCodes.add(rc);
                }
            }
        }
        Map<String, WarehouseRack> loadedRacksByCodeInWarehouse = new HashMap<>();
        if (existingZone != null && !requestedRackCodes.isEmpty()) {
            for (WarehouseRack r : racks.find(
                    "tenantId = ?1 and warehouseId = ?2 and code in ?3",
                    tenantId, warehouseId, requestedRackCodes).list()) {
                if (existingZone.id.equals(r.zoneId)) {
                    loadedRacksByCodeInWarehouse.put(r.code, r);
                }
            }
        }

        List<WarehouseBin> existingBins = bins.find(
            "tenantId = ?1 and warehouseId = ?2", tenantId, warehouseId).list();
        Set<String> existingBinCodes = new HashSet<>();
        Set<String> existingBinSlots = new HashSet<>();
        for (WarehouseBin b : existingBins) {
            existingBinCodes.add(b.code);
            if (existingZone != null && existingZone.id.equals(b.zoneId)
                && b.gridRow != null && b.gridCol != null) {
                existingBinSlots.add(slotKey(existingZone.id, b.gridRow, b.gridCol, b.gridLevel));
            }
        }

        // ---- racks validation ----
        Map<String, Integer> rackCodeSeen = new HashMap<>();
        Map<Integer, Integer> rackRowSeen = new HashMap<>();
        Map<String, WarehouseRack> plannedRacksByCode = new LinkedHashMap<>();
        List<WarehouseRack> plannedRacks = new ArrayList<>();
        for (int i = 0; i < rackList.size(); i++) {
            BulkRackRequest rr = rackList.get(i);
            String prefix = "racks[" + i + "]";
            if (rr == null) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    "Rack item is required", prefix, Map.of());
                continue;
            }
            String code = trimToNull(rr.code());
            boolean codeValid = true;
            if (code == null) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    "Rack code is required", prefix + ".code", Map.of());
                codeValid = false;
            } else if (code.length() > CODE_MAX) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_MAX_LENGTH,
                    "Rack code exceeds the maximum length", prefix + ".code",
                    Map.of(InventoryResponseKey.MAX.getKey(), CODE_MAX));
                codeValid = false;
            } else {
                int seen = rackCodeSeen.merge(code, 1, Integer::sum);
                if (seen > 1) {
                    issues.add(409, InventoryErrorCode.INV_RACK_CODE_EXISTS,
                        "Rack code already exists", prefix + ".code",
                        Map.of(InventoryResponseKey.CODE.getKey(), code));
                } else if (existingRacksByCode.containsKey(code)) {
                    issues.add(409, InventoryErrorCode.INV_RACK_CODE_EXISTS,
                        "Rack code already exists", prefix + ".code",
                        Map.of(InventoryResponseKey.CODE.getKey(), code));
                }
            }
            String name = rr.name() == null ? null : rr.name().trim();
            if (name != null && name.length() > NAME_MAX) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_MAX_LENGTH,
                    "Rack name exceeds the maximum length", prefix + ".name",
                    Map.of(InventoryResponseKey.MAX.getKey(), NAME_MAX));
            }
            Integer gridRow = rr.gridRow();
            if (gridRow != null) {
                if (gridRow < 1 || gridRow > 1000) {
                    Map<String, Object> params = new LinkedHashMap<>();
                    params.put(InventoryResponseKey.MIN.getKey(), 1);
                    params.put(InventoryResponseKey.MAX.getKey(), 1000);
                    issues.add(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                        "Rack grid_row must be between 1 and 1000", prefix + ".grid_row", params);
                } else {
                    boolean duplicated = rackRowSeen.merge(gridRow, 1, Integer::sum) > 1
                        || existingRackRows.contains(gridRow);
                    if (duplicated) {
                        issues.add(409, InventoryErrorCode.INV_LOCATION_GRID_POSITION_DUPLICATE,
                            "Grid position already exists", prefix + ".grid_row",
                            slotParams(gridRow, null, null, zoneCodeForParams));
                    }
                }
            }
            if (codeValid && code != null) {
                WarehouseRack rack = new WarehouseRack();
                rack.id = UUID.randomUUID();
                rack.tenantId = tenantId;
                rack.warehouseId = warehouseId;
                rack.zoneId = existingZone != null ? existingZone.id : newZoneId;
                rack.code = code;
                rack.name = name;
                rack.sortOrder = rr.sortOrder() == null ? 0 : rr.sortOrder();
                rack.gridRow = gridRow;
                rack.createdAt = now;
                plannedRacks.add(rack);
                plannedRacksByCode.putIfAbsent(code, rack);
            }
        }

        // ---- bins validation ----
        Map<String, Integer> binCodeSeen = new HashMap<>();
        Map<String, Integer> binSlotSeen = new HashMap<>();
        List<WarehouseBin> plannedBins = new ArrayList<>();
        for (int j = 0; j < binList.size(); j++) {
            BulkBinRequest br = binList.get(j);
            String prefix = "bins[" + j + "]";
            if (br == null) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    "Bin item is required", prefix, Map.of());
                continue;
            }
            String code = trimToNull(br.code());
            boolean codeValid = true;
            if (code == null) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    "Bin code is required", prefix + ".code", Map.of());
                codeValid = false;
            } else if (code.length() > CODE_MAX) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_MAX_LENGTH,
                    "Bin code exceeds the maximum length", prefix + ".code",
                    Map.of(InventoryResponseKey.MAX.getKey(), CODE_MAX));
                codeValid = false;
            } else {
                int seen = binCodeSeen.merge(code, 1, Integer::sum);
                if (seen > 1) {
                    issues.add(409, InventoryErrorCode.INV_BIN_CODE_EXISTS,
                        "Bin code already exists", prefix + ".code",
                        Map.of(InventoryResponseKey.CODE.getKey(), code));
                } else if (existingBinCodes.contains(code)) {
                    issues.add(409, InventoryErrorCode.INV_BIN_CODE_EXISTS,
                        "Bin code already exists", prefix + ".code",
                        Map.of(InventoryResponseKey.CODE.getKey(), code));
                }
            }
            String name = br.name() == null ? null : br.name().trim();
            if (name != null && name.length() > NAME_MAX) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_MAX_LENGTH,
                    "Bin name exceeds the maximum length", prefix + ".name",
                    Map.of(InventoryResponseKey.MAX.getKey(), NAME_MAX));
            }
            Integer gridRow = br.gridRow();
            Integer gridCol = br.gridCol();
            Integer gridLevel = br.gridLevel();
            boolean gridValid = true;
            if (gridLevel != null && (gridRow == null || gridCol == null)) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    "grid_level requires grid_row and grid_col", prefix + ".grid_level",
                    Map.of(InventoryResponseKey.MISSING.getKey(), "grid_row,grid_col"));
                gridValid = false;
            } else if ((gridRow == null) != (gridCol == null)) {
                String missing = gridRow == null
                    ? InventoryResponseKey.GRID_ROW.getKey() : InventoryResponseKey.GRID_COL.getKey();
                issues.add(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    "grid_row and grid_col must be provided together", prefix + "." + missing,
                    Map.of(InventoryResponseKey.MISSING.getKey(), missing));
                gridValid = false;
            }
            if (gridRow != null && gridRow < 1) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    "grid_row must be a positive integer", prefix + ".grid_row",
                    Map.of(InventoryResponseKey.MIN.getKey(), 1));
                gridValid = false;
            }
            if (gridCol != null && gridCol < 1) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    "grid_col must be a positive integer", prefix + ".grid_col",
                    Map.of(InventoryResponseKey.MIN.getKey(), 1));
                gridValid = false;
            }
            if (gridLevel != null && gridLevel < 1) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    "grid_level must be a positive integer", prefix + ".grid_level",
                    Map.of(InventoryResponseKey.MIN.getKey(), 1));
                gridValid = false;
            }

            // Rack resolution (rack_id existing or rack_code in request/existing zone).
            UUID rackId = br.rackId();
            String rackCode = trimToNull(br.rackCode());
            WarehouseRack resolvedRack = null;
            boolean rackResolved = false;
            if (rackId == null && rackCode == null) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    "rack_id or rack_code is required", prefix + ".rack_code", Map.of());
            } else if (rackId != null) {
                WarehouseRack r = loadedRacksById.get(rackId);
                if (r == null || !tenantId.equals(r.tenantId)) {
                    issues.add(400, InventoryErrorCode.INV_RACK_WAREHOUSE_MISMATCH,
                        "Rack does not belong to the warehouse", prefix + ".rack_id",
                        Map.of(InventoryResponseKey.RACK_ID.getKey(), rackId.toString(),
                            InventoryResponseKey.WAREHOUSE_ID.getKey(), warehouseId.toString()));
                } else if (!warehouseId.equals(r.warehouseId)) {
                    issues.add(400, InventoryErrorCode.INV_RACK_WAREHOUSE_MISMATCH,
                        "Rack does not belong to the warehouse", prefix + ".rack_id",
                        Map.of(InventoryResponseKey.RACK_ID.getKey(), rackId.toString(),
                            InventoryResponseKey.WAREHOUSE_ID.getKey(), warehouseId.toString()));
                } else if (existingZone == null || !existingZone.id.equals(r.zoneId)) {
                    Map<String, Object> params = new LinkedHashMap<>();
                    params.put(InventoryResponseKey.ZONE_ID_NAME.getKey(),
                        existingZone == null ? null : existingZone.id.toString());
                    params.put("actual_zone_id", r.zoneId == null ? null : r.zoneId.toString());
                    issues.add(400, InventoryErrorCode.INV_RACK_ZONE_MISMATCH,
                        "Rack does not belong to the zone", prefix + ".rack_id", params);
                } else {
                    resolvedRack = r;
                    rackResolved = true;
                }
            } else {
                WarehouseRack planned = plannedRacksByCode.get(rackCode);
                if (planned != null) {
                    resolvedRack = planned;
                    rackResolved = true;
                } else if (existingZone != null
                    && loadedRacksByCodeInWarehouse.containsKey(rackCode)) {
                    resolvedRack = loadedRacksByCodeInWarehouse.get(rackCode);
                    rackResolved = true;
                } else {
                    issues.add(400, InventoryErrorCode.INV_RACK_WAREHOUSE_MISMATCH,
                        "Rack does not exist in the zone/warehouse", prefix + ".rack_code",
                        Map.of(InventoryResponseKey.RACK_CODE.getKey(), rackCode,
                            InventoryResponseKey.ZONE_CODE.getKey(),
                            zoneCodeForParams == null ? "" : zoneCodeForParams));
                }
            }
            if (rackResolved && resolvedRack.gridRow != null && gridRow != null
                && !resolvedRack.gridRow.equals(gridRow)) {
                issues.add(400, InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    "Bin grid_row does not match the rack grid_row", prefix + ".grid_row",
                    Map.of(InventoryResponseKey.EXPECTED_RACK_ROW.getKey(), resolvedRack.gridRow));
            }
            if (gridValid && gridRow != null && gridCol != null && gridRow >= 1 && gridCol >= 1) {
                UUID zoneKeyId = existingZone != null ? existingZone.id : newZoneId;
                String slot = slotKey(zoneKeyId, gridRow, gridCol, gridLevel);
                boolean duplicated = binSlotSeen.merge(slot, 1, Integer::sum) > 1
                    || existingBinSlots.contains(slot);
                if (duplicated) {
                    issues.add(409, InventoryErrorCode.INV_LOCATION_GRID_POSITION_DUPLICATE,
                        "Grid position already exists", prefix + ".grid_col",
                        slotParams(gridRow, gridCol, gridLevel, zoneCodeForParams));
                }
            }
            if (codeValid && code != null) {
                WarehouseBin bin = new WarehouseBin();
                bin.id = UUID.randomUUID();
                bin.tenantId = tenantId;
                bin.warehouseId = warehouseId;
                bin.zoneId = existingZone != null ? existingZone.id : newZoneId;
                bin.rackId = resolvedRack == null ? null : resolvedRack.id;
                bin.code = code;
                bin.name = name;
                bin.isActive = true;
                bin.isFrozen = false;
                bin.isDefault = false;
                bin.gridRow = gridRow;
                bin.gridCol = gridCol;
                bin.gridLevel = gridLevel;
                bin.createdAt = now;
                plannedBins.add(bin);
            }
        }

        if (!issues.isEmpty()) {
            throw issues.toException();
        }

        // ---- persist + audit ----
        WarehouseZone zoneEntity;
        if (existingZone == null) {
            zoneEntity = new WarehouseZone();
            zoneEntity.id = newZoneId;
            zoneEntity.tenantId = tenantId;
            zoneEntity.warehouseId = warehouseId;
            zoneEntity.code = newZoneCode;
            zoneEntity.name = newZoneName;
            zoneEntity.sortOrder = newZoneSortOrder;
            zoneEntity.createdAt = now;
            zones.persist(zoneEntity);
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.CODE.getKey(), zoneEntity.code);
            after.put(InventoryResponseKey.NAME.getKey(), zoneEntity.name);
            after.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), warehouse.id.toString());
            after.put(InventoryResponseKey.ZONE_ID_NAME.getKey(), zoneEntity.id.toString());
            after.put(InventoryResponseKey.RACK_ID.getKey(), null);
            after.put(InventoryResponseKey.SORT_ORDER_NAME.getKey(), zoneEntity.sortOrder);
            audit.record(tenantId, actorId, "WAREHOUSE_ZONE", zoneEntity.id,
                InventoryAuditEvent.CREATE, null, after, null);
        } else {
            zoneEntity = existingZone;
        }
        ZoneDto zoneDto = new ZoneDto(zoneEntity.id, zoneEntity.code, zoneEntity.name,
            zoneEntity.sortOrder);
        List<RackDto> rackDtos = new ArrayList<>();
        for (WarehouseRack rack : plannedRacks) {
            racks.persist(rack);
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.CODE.getKey(), rack.code);
            after.put(InventoryResponseKey.NAME.getKey(), rack.name);
            after.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), rack.warehouseId.toString());
            after.put(InventoryResponseKey.ZONE_ID_NAME.getKey(), rack.zoneId.toString());
            after.put(InventoryResponseKey.RACK_ID.getKey(), rack.id.toString());
            after.put(InventoryResponseKey.SORT_ORDER_NAME.getKey(), rack.sortOrder);
            after.put(InventoryResponseKey.GRID_ROW.getKey(), rack.gridRow);
            audit.record(tenantId, actorId, "WAREHOUSE_RACK", rack.id,
                InventoryAuditEvent.CREATE, null, after, null);
            rackDtos.add(new RackDto(rack.id, rack.zoneId, rack.code, rack.name, rack.sortOrder,
                rack.gridRow));
        }
        for (WarehouseBin bin : plannedBins) {
            bins.persist(bin);
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.CODE.getKey(), bin.code);
            after.put(InventoryResponseKey.NAME.getKey(), bin.name);
            after.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), bin.warehouseId.toString());
            after.put(InventoryResponseKey.ZONE_ID_NAME.getKey(),
                bin.zoneId == null ? null : bin.zoneId.toString());
            after.put(InventoryResponseKey.RACK_ID.getKey(),
                bin.rackId == null ? null : bin.rackId.toString());
            after.put(InventoryResponseKey.GRID_ROW.getKey(), bin.gridRow);
            after.put(InventoryResponseKey.GRID_COL.getKey(), bin.gridCol);
            after.put(InventoryResponseKey.GRID_LEVEL.getKey(), bin.gridLevel);
            audit.record(tenantId, actorId, "WAREHOUSE_BIN", bin.id,
                InventoryAuditEvent.CREATE, null, after, null);
        }
        return new BulkLocationResultDto(zoneDto, rackDtos, plannedRacks.size(), plannedBins.size());
    }

    private static String slotKey(UUID zoneId, Integer row, Integer col, Integer level) {
        return (zoneId == null ? "new" : zoneId.toString()) + ":" + row + ":" + col + ":"
            + (level == null ? 0 : level);
    }

    private static Map<String, Object> slotParams(Integer row, Integer col, Integer level,
                                                  String zoneCode) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(InventoryResponseKey.GRID_ROW.getKey(), row);
        params.put(InventoryResponseKey.GRID_COL.getKey(), col);
        params.put(InventoryResponseKey.GRID_LEVEL.getKey(), level);
        params.put(InventoryResponseKey.ZONE_CODE.getKey(), zoneCode);
        return params;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static final class Issues {
        private record Issue(int status, String code, String message, String field,
                             Map<String, Object> params) {}

        private final List<Issue> items = new ArrayList<>();

        void add(int status, String code, String message, String field, Map<String, Object> params) {
            items.add(new Issue(status, code, message, field, params));
        }

        boolean isEmpty() {
            return items.isEmpty();
        }

        ApiException toException() {
            int total = items.size();
            List<ApiFieldError> errors = new ArrayList<>();
            for (Issue issue : items.subList(0, Math.min(total, MAX_ERRORS))) {
                errors.add(new ApiFieldError(issue.field(), issue.code(), issue.params()));
            }
            Issue first = items.get(0);
            Map<String, Object> params = new LinkedHashMap<>(first.params());
            if (total > MAX_ERRORS) {
                params.put(InventoryResponseKey.TOTAL_ERRORS.getKey(), total);
            }
            return new ApiException(first.status(), first.code(), "Location grid bulk validation failed",
                params, errors);
        }
    }
}
