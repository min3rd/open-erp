package com.vn9melody.openerp.plugins.inventory.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAuditEvent;
import com.vn9melody.openerp.plugins.inventory.api.InventoryDiscrepancyResolution;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryMovementType;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySerialStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.api.InventoryTrackingMode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateTransferRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.DispatchLine;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.DispatchRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ReceiveTransferLine;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ReceiveTransferRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ResolveDiscrepancyRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.TransferLine;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.TransferDiscrepancyDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.VoucherDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.VoucherLineDto;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucher;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucherLine;
import com.vn9melody.openerp.plugins.inventory.entity.Serial;
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.SkuUom;
import com.vn9melody.openerp.plugins.inventory.entity.StockBalance;
import com.vn9melody.openerp.plugins.inventory.entity.TransferDiscrepancy;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseBin;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherLineRepository;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SerialRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuUomRepository;
import com.vn9melody.openerp.plugins.inventory.repository.TransferDiscrepancyRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** AC-10 / AC-11 — one/two-step transfer, in-transit, discrepancies and read contracts. */
@ApplicationScoped
public class TransferService {

    @Inject InventoryTx tx;
    @Inject InventoryPermissionGuard guard;
    @Inject SodGuard sod;
    @Inject InventoryPostingService posting;
    @Inject InventoryOutboxPublisher outbox;
    @Inject MasterDataService masterData;
    @Inject InventoryDtoEnricher enricher;
    @Inject InventoryAuditTrail audit;
    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryVoucherRepository vouchers;
    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryVoucherLineRepository lines;
    @Inject
    @PersistenceUnit("pu-inventory")
    TransferDiscrepancyRepository discrepancies;
    @Inject
    @PersistenceUnit("pu-inventory")
    SerialRepository serials;
    @Inject
    @PersistenceUnit("pu-inventory")
    SkuUomRepository skuUoms;
    @Inject ObjectMapper objectMapper;

    private record Filter(String hql, Map<String, Object> params) {}

    private Filter transferFilter(UUID tenantId, String direction, String status, UUID warehouseId) {
        StringBuilder hql = new StringBuilder("tenantId = :tenantId and voucherType in :types");
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("tenantId", tenantId);
        params.put("types", "incoming".equalsIgnoreCase(String.valueOf(direction))
            ? List.of(InventoryVoucherType.TRANSFER_IN)
            : "outgoing".equalsIgnoreCase(String.valueOf(direction))
                ? List.of(InventoryVoucherType.TRANSFER_OUT)
                : List.of(InventoryVoucherType.TRANSFER_IN, InventoryVoucherType.TRANSFER_OUT));
        if (status != null && !status.isBlank()) {
            hql.append(" and status = :status");
            params.put("status", InventoryVoucherStatus.valueOf(status.trim().toUpperCase(Locale.ROOT)));
        }
        if (warehouseId != null) {
            hql.append(" and (fromWarehouseId = :warehouseId or toWarehouseId = :warehouseId)");
            params.put("warehouseId", warehouseId);
        }
        return new Filter(hql.toString(), params);
    }

    public List<VoucherDto> list(UUID tenantId, String direction, String status, UUID warehouseId,
                                 int page, int size) {
        Filter filter = transferFilter(tenantId, direction, status, warehouseId);
        return tx.run(tenantId, () -> {
            List<InventoryVoucher> rows = vouchers.find(filter.hql(), filter.params())
                .page(InventorySupport.page(page), InventorySupport.size(size)).list();
            return enricher.voucherDtos(tenantId, rows);
        });
    }

    public long count(UUID tenantId, String direction, String status, UUID warehouseId) {
        Filter filter = transferFilter(tenantId, direction, status, warehouseId);
        return tx.run(tenantId, () -> vouchers.count(filter.hql(), filter.params()));
    }

    public VoucherDto get(UUID tenantId, UUID id) {
        return tx.run(tenantId, () -> enricher.voucherDto(tenantId, require(tenantId, id)));
    }

    public List<VoucherLineDto> lines(UUID tenantId, UUID voucherId) {
        return tx.run(tenantId, () -> {
            require(tenantId, voucherId);
            List<InventoryVoucherLine> rows = lines.find(
                "tenantId = ?1 and voucherId = ?2 order by lineNo asc", tenantId, voucherId).list();
            return enricher.lineDtos(tenantId, rows);
        });
    }

    public List<TransferDiscrepancyDto> discrepancies(UUID tenantId, UUID voucherId) {
        return tx.run(tenantId, () -> {
            require(tenantId, voucherId);
            List<TransferDiscrepancy> rows = discrepancies.find(
                "tenantId = ?1 and voucherId = ?2", tenantId, voucherId).list();
            Map<UUID, Integer> lineNo = new HashMap<>();
            for (InventoryVoucherLine l : lines.find(
                    "tenantId = ?1 and voucherId = ?2", tenantId, voucherId).list()) {
                lineNo.put(l.id, l.lineNo);
            }
            rows.sort(Comparator.comparing((TransferDiscrepancy d) ->
                    lineNo.getOrDefault(d.lineId, Integer.MAX_VALUE))
                .thenComparing(d -> d.id == null ? "" : d.id.toString()));
            return enricher.discrepancyDtos(tenantId, rows);
        });
    }

    public VoucherDto create(UUID tenantId, UUID actorId, CreateTransferRequest req) {
        return tx.run(tenantId, () -> {
            Warehouse from = guard.requireWarehouse(tenantId,
                InventorySupport.requireUuid(req.fromWarehouseId(), "from_warehouse_id"));
            Warehouse to = guard.requireWarehouse(tenantId,
                InventorySupport.requireUuid(req.toWarehouseId(), "to_warehouse_id"));
            if (from.id.equals(to.id)) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_SAME_WAREHOUSE_ONE_STEP,
                    Map.of(InventoryResponseKey.WAREHOUSE_ID.getKey(), from.id.toString()));
            }
            if (req.mode() != null && !req.mode().isBlank()
                && !"TWO_STEP".equalsIgnoreCase(req.mode().trim())) {
                throw InventorySupport.validation("mode", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            if (req.lines() == null || req.lines().isEmpty()) {
                throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            InventoryVoucher v = new InventoryVoucher();
            v.id = UUID.randomUUID();
            v.tenantId = tenantId;
            v.voucherNo = from.transferPrefix + "-" + v.id.toString().substring(0, 8).toUpperCase(Locale.ROOT);
            v.voucherType = InventoryVoucherType.TRANSFER_OUT;
            v.status = InventoryVoucherStatus.READY_TO_DISPATCH;
            v.fromWarehouseId = from.id;
            v.toWarehouseId = to.id;
            v.createdBy = actorId;
            v.createdAt = Instant.now();
            vouchers.persist(v);
            int lineNo = 0;
            int index = 0;
            for (TransferLine line : req.lines()) {
                if (line == null || line.skuId() == null) {
                    throw InventorySupport.validation("lines[" + index + "].sku_id",
                        InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
                }
                Sku sku = masterData.requireSkuEntity(tenantId, line.skuId());
                if (line.qty() == null || line.qty().signum() <= 0) {
                    throw InventorySupport.validation("lines[" + index + "].qty",
                        InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
                }
                BigDecimal base = toBase(tenantId, sku, line.uomId(), line.qty(),
                    "lines[" + index + "].qty", "lines[" + index + "].uom_id");
                WarehouseBin bin = guard.resolveBin(tenantId, from, line.binId(),
                    "lines[" + index + "].bin_id");
                InventoryVoucherLine l = new InventoryVoucherLine();
                l.id = UUID.randomUUID();
                l.tenantId = tenantId;
                l.voucherId = v.id;
                l.lineNo = ++lineNo;
                l.skuId = sku.id;
                l.uomId = line.uomId() == null ? sku.baseUomId : line.uomId();
                l.qty = line.qty();
                l.baseQty = base;
                l.expectedQty = base;
                l.lotId = line.lotId();
                l.binId = bin == null ? null : bin.id;
                l.serialIds = line.serialIds() == null ? null : objectMapper.valueToTree(line.serialIds());
                lines.persist(l);
                index++;
            }
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.VOUCHER_NO.getKey(), v.voucherNo);
            after.put(InventoryResponseKey.VOUCHER_TYPE.getKey(), v.voucherType.name());
            after.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), from.id.toString());
            audit.record(tenantId, actorId, "VOUCHER", v.id, InventoryAuditEvent.CREATE,
                null, after, null);
            return enricher.voucherDto(tenantId, v);
        });
    }

    public VoucherDto dispatch(UUID tenantId, UUID actorId, UUID id, DispatchRequest req) {
        return tx.run(tenantId, () -> {
            InventoryVoucher v = require(tenantId, id);
            if (v.status != InventoryVoucherStatus.READY_TO_DISPATCH) {
                throw InventorySupport.conflict(InventoryErrorCode.ERR_VOUCHER_INVALID_STATE,
                    Map.of(InventoryResponseKey.VOUCHER_ID.getKey(), id.toString(),
                        InventoryResponseKey.CURRENT_STATUS.getKey(), v.status.name()));
            }
            Warehouse from = guard.requireWarehouse(tenantId, v.fromWarehouseId);
            Map<UUID, DispatchLine> dispatchByLine = new HashMap<>();
            if (req != null && req.lines() != null) {
                for (DispatchLine dl : req.lines()) {
                    if (dl == null || dl.lineId() == null) {
                        throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
                    }
                    InventoryVoucherLine line = requireLine(tenantId, dl.lineId());
                    if (!v.id.equals(line.voucherId)) {
                        throw InventorySupport.notFound(InventoryErrorCode.INV_VOUCHER_LINE_NOT_FOUND,
                            Map.of(InventoryResponseKey.LINE_ID.getKey(), dl.lineId().toString()));
                    }
                    dispatchByLine.put(dl.lineId(), dl);
                }
            }
            Instant now = Instant.now();
            for (InventoryVoucherLine line : lines.find(
                    "tenantId = ?1 and voucherId = ?2 order by lineNo asc", tenantId, v.id).list()) {
                String lineField = "lines[" + line.id + "]";
                Sku sku = masterData.requireSkuEntity(tenantId, line.skuId);
                DispatchLine dl = dispatchByLine.get(line.id);
                UUID requestedBin = dl != null && dl.binId() != null ? dl.binId() : line.binId;
                WarehouseBin bin = guard.resolveBin(tenantId, from, requestedBin, lineField + ".bin_id");
                UUID binId = bin == null ? null : bin.id;
                line.binId = binId;
                if (sku.trackingMode == InventoryTrackingMode.SERIAL) {
                    List<UUID> serialIds = dl != null && dl.serialIds() != null ? dl.serialIds()
                        : InventorySupport.uuidList(line.serialIds);
                    if (serialIds != null && !serialIds.isEmpty()) {
                        for (UUID serialId : serialIds) {
                            Serial serial = serials.findById(serialId);
                            if (serial == null || !tenantId.equals(serial.tenantId)) {
                                throw InventorySupport.notFound(InventoryErrorCode.ERR_SERIAL_NOT_IN_STOCK,
                                    Map.of(InventoryResponseKey.SERIAL_NO.getKey(), String.valueOf(serialId)));
                            }
                            if (serial.status != InventorySerialStatus.IN_STOCK) {
                                throw InventorySupport.unprocessable(InventoryErrorCode.ERR_SERIAL_NOT_IN_STOCK,
                                    Map.of(InventoryResponseKey.SERIAL_NO.getKey(), serial.serialNo,
                                        InventoryResponseKey.CURRENT_STATUS.getKey(),
                                        String.valueOf(serial.status)));
                            }
                            if (serial.currentWarehouseId != null
                                && !v.fromWarehouseId.equals(serial.currentWarehouseId)) {
                                throw InventorySupport.unprocessable(InventoryErrorCode.ERR_SERIAL_WRONG_WAREHOUSE,
                                    Map.of(InventoryResponseKey.SERIAL_NO.getKey(), serial.serialNo,
                                        InventoryResponseKey.EXPECTED_WAREHOUSE_ID.getKey(),
                                        v.fromWarehouseId.toString(),
                                        InventoryResponseKey.ACTUAL_WAREHOUSE_ID.getKey(),
                                        serial.currentWarehouseId.toString()));
                            }
                            serial.status = InventorySerialStatus.IN_TRANSIT;
                        }
                        line.serialIds = objectMapper.valueToTree(serialIds);
                    }
                }
                StockBalance source = posting.lockBalance(tenantId, v.fromWarehouseId, binId,
                    line.skuId, line.lotId);
                BigDecimal available = source.availableQty == null ? BigDecimal.ZERO : source.availableQty;
                if (available.compareTo(line.baseQty) < 0) {
                    Map<String, Object> params = new LinkedHashMap<>();
                    params.put(InventoryResponseKey.SKU_ID.getKey(), line.skuId.toString());
                    params.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), v.fromWarehouseId.toString());
                    params.put(InventoryResponseKey.AVAILABLE.getKey(), available.toPlainString());
                    params.put(InventoryResponseKey.REQUESTED.getKey(), line.baseQty.toPlainString());
                    if (line.lotId != null) {
                        params.put(InventoryResponseKey.LOT_ID.getKey(), line.lotId.toString());
                    }
                    throw new ApiException(422, InventoryErrorCode.ERR_INSUFFICIENT_AVAILABLE_STOCK,
                        "Available stock is less than the dispatched quantity", params,
                        List.of(new ApiFieldError(lineField + ".qty",
                            InventoryErrorCode.ERR_INSUFFICIENT_AVAILABLE_STOCK, params)));
                }
                posting.post(tenantId, actorId, new InventoryPostingService.PostInput(
                    v.fromWarehouseId, binId, line.skuId, line.lotId, null,
                    line.baseQty.negate(), source.avcoCost, InventoryMovementType.TRANSFER_OUT,
                    v.voucherType, v.id, line.id, now, "TRANSFER", v.voucherNo, v.id, null,
                    "transfer-dispatch:" + line.id));
                posting.adjustInTransit(tenantId, v.toWarehouseId, line.skuId, line.lotId, line.baseQty);
                line.receivedQty = BigDecimal.ZERO;
            }
            v.status = InventoryVoucherStatus.IN_TRANSIT;
            outbox.publish(tenantId, InventoryOutboxPublisher.TRANSFER_IN_TRANSIT, "VOUCHER", v.id,
                "transfer-in-transit:" + v.id,
                InventoryOutboxPublisher.payload(tenantId, v.toWarehouseId, null));
            audit.record(tenantId, actorId, "VOUCHER", v.id, InventoryAuditEvent.STATUS_CHANGE,
                Map.of(InventoryResponseKey.STATUS.getKey(), InventoryVoucherStatus.READY_TO_DISPATCH.name()),
                Map.of(InventoryResponseKey.STATUS.getKey(), InventoryVoucherStatus.IN_TRANSIT.name()),
                null);
            return enricher.voucherDto(tenantId, v);
        });
    }

    public VoucherDto receive(UUID tenantId, UUID actorId, UUID id, ReceiveTransferRequest req) {
        return tx.run(tenantId, () -> {
            InventoryVoucher v = require(tenantId, id);
            if (v.status != InventoryVoucherStatus.IN_TRANSIT) {
                throw InventorySupport.notFound(InventoryErrorCode.INV_TRANSIT_NOT_FOUND,
                    Map.of(InventoryResponseKey.VOUCHER_ID.getKey(), id.toString()));
            }
            List<InventoryVoucherLine> voucherLines = lines.find(
                "tenantId = ?1 and voucherId = ?2 order by lineNo asc", tenantId, v.id).list();
            Map<UUID, InventoryVoucherLine> lineById = new LinkedHashMap<>();
            for (InventoryVoucherLine line : voucherLines) {
                lineById.put(line.id, line);
            }
            List<UUID> requestLineIds = new ArrayList<>();
            Map<UUID, ReceiveTransferLine> requestByLine = new LinkedHashMap<>();
            if (req != null && req.lines() != null) {
                for (ReceiveTransferLine rl : req.lines()) {
                    if (rl == null || rl.lineId() == null) {
                        throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
                    }
                    requestLineIds.add(rl.lineId());
                    requestByLine.putIfAbsent(rl.lineId(), rl);
                }
            }
            Set<UUID> missing = new LinkedHashSet<>(lineById.keySet());
            missing.removeAll(requestLineIds);
            Set<UUID> unexpected = new LinkedHashSet<>();
            Set<UUID> duplicate = new LinkedHashSet<>();
            Set<UUID> seenRequest = new HashSet<>();
            for (UUID requestLineId : requestLineIds) {
                if (!seenRequest.add(requestLineId)) {
                    duplicate.add(requestLineId);
                }
                if (!lineById.containsKey(requestLineId)) {
                    unexpected.add(requestLineId);
                }
            }
            if (requestLineIds.isEmpty() || !missing.isEmpty() || !unexpected.isEmpty() || !duplicate.isEmpty()) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put(InventoryResponseKey.MISSING.getKey(), missing.stream().map(UUID::toString).toList());
                params.put(InventoryResponseKey.UNEXPECTED.getKey(), unexpected.stream().map(UUID::toString).toList());
                params.put(InventoryResponseKey.DUPLICATE.getKey(), duplicate.stream().map(UUID::toString).toList());
                throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, params);
            }
            Warehouse to = guard.requireWarehouse(tenantId, v.toWarehouseId);
            Instant now = Instant.now();
            boolean hasDiscrepancy = false;
            for (InventoryVoucherLine line : voucherLines) {
                ReceiveTransferLine rl = requestByLine.get(line.id);
                String lineField = "lines[" + line.id + "]";
                Sku sku = masterData.requireSkuEntity(tenantId, line.skuId);
                BigDecimal received = rl.receivedQty() == null ? BigDecimal.ZERO : rl.receivedQty();
                BigDecimal damaged = rl.damagedQty() == null ? BigDecimal.ZERO : rl.damagedQty();
                if (received.signum() < 0) {
                    throw InventorySupport.validation(lineField + ".received_qty",
                        InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
                }
                if (damaged.signum() < 0) {
                    throw InventorySupport.validation(lineField + ".damaged_qty",
                        InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
                }
                BigDecimal dispatched = line.baseQty == null ? BigDecimal.ZERO : line.baseQty;
                if (received.add(damaged).compareTo(dispatched) > 0) {
                    Map<String, Object> params = new LinkedHashMap<>();
                    params.put(InventoryResponseKey.DISPATCHED_QTY.getKey(), dispatched.toPlainString());
                    params.put(InventoryResponseKey.RECEIVED_QTY.getKey(), received.toPlainString());
                    params.put(InventoryResponseKey.DAMAGED_QTY.getKey(), damaged.toPlainString());
                    throw InventorySupport.validation(lineField + ".damaged_qty",
                        InventoryErrorCode.INV_VALIDATION_REQUIRED, params);
                }
                BigDecimal gap = dispatched.subtract(received).setScale(6, RoundingMode.HALF_UP);
                String reasonCode = rl.reasonCode() == null ? null : rl.reasonCode().trim();
                if (gap.signum() > 0 && (reasonCode == null || reasonCode.isBlank())) {
                    throw InventorySupport.fieldError(400, InventoryErrorCode.INV_DISCREPANCY_REASON_REQUIRED,
                        "A discrepancy reason is required", lineField + ".reason_code",
                        Map.of(InventoryResponseKey.LINE_ID.getKey(), line.id.toString()));
                }
                WarehouseBin bin = guard.resolveBin(tenantId, to, rl.binId(), lineField + ".bin_id");
                UUID binId = bin == null ? null : bin.id;
                posting.adjustInTransit(tenantId, v.toWarehouseId, line.skuId, line.lotId, dispatched.negate());
                if (received.signum() > 0) {
                    StockBalance target = posting.lockBalance(tenantId, v.toWarehouseId, binId,
                        line.skuId, line.lotId);
                    posting.post(tenantId, actorId, new InventoryPostingService.PostInput(
                        v.toWarehouseId, binId, line.skuId, line.lotId, null, received, target.avcoCost,
                        InventoryMovementType.TRANSFER_IN, InventoryVoucherType.TRANSFER_IN, v.id, line.id,
                        now, "TRANSFER", v.voucherNo, v.id, null,
                        "transfer-receive:" + line.id));
                    if (line.serialIds != null) {
                        for (UUID serialId : InventorySupport.uuidList(line.serialIds)) {
                            Serial serial = serials.findById(serialId);
                            if (serial != null && tenantId.equals(serial.tenantId)) {
                                serial.status = InventorySerialStatus.IN_STOCK;
                                serial.currentWarehouseId = v.toWarehouseId;
                                serial.currentBinId = binId;
                            }
                        }
                    }
                }
                line.receivedQty = received;
                line.binId = binId;
                if (gap.signum() != 0) {
                    TransferDiscrepancy disc = new TransferDiscrepancy();
                    disc.id = UUID.randomUUID();
                    disc.tenantId = tenantId;
                    disc.voucherId = v.id;
                    disc.lineId = line.id;
                    disc.dispatchedQty = dispatched;
                    disc.receivedQty = received;
                    disc.damagedQty = damaged;
                    disc.discrepancyQty = gap;
                    disc.reasonCode = reasonCode;
                    disc.resolutionStatus = InventoryDiscrepancyResolution.OPEN;
                    discrepancies.persist(disc);
                    v.status = InventoryVoucherStatus.RECEIVED_WITH_DISCREPANCY;
                    hasDiscrepancy = true;
                    Map<String, Object> after = new LinkedHashMap<>();
                    after.put(InventoryResponseKey.VOUCHER_ID.getKey(), v.id.toString());
                    after.put(InventoryResponseKey.LINE_ID.getKey(), line.id.toString());
                    after.put(InventoryResponseKey.DISPATCHED_QTY.getKey(), dispatched.toPlainString());
                    after.put(InventoryResponseKey.RECEIVED_QTY.getKey(), received.toPlainString());
                    after.put(InventoryResponseKey.DAMAGED_QTY.getKey(), damaged.toPlainString());
                    after.put(InventoryResponseKey.DISCREPANCY_QTY.getKey(), gap.toPlainString());
                    after.put(InventoryResponseKey.REASON_CODE.getKey(), reasonCode);
                    audit.record(tenantId, actorId, "TRANSFER_DISCREPANCY", disc.id,
                        InventoryAuditEvent.CREATE, null, after, null);
                }
            }
            if (!hasDiscrepancy) {
                v.status = InventoryVoucherStatus.POSTED;
                v.postingAt = v.postingAt == null ? now : v.postingAt;
                v.postedAt = now;
                v.postedBy = actorId;
                Map<String, Object> before = new LinkedHashMap<>();
                before.put(InventoryResponseKey.STATUS.getKey(), InventoryVoucherStatus.IN_TRANSIT.name());
                Map<String, Object> after = new LinkedHashMap<>();
                after.put(InventoryResponseKey.STATUS.getKey(), InventoryVoucherStatus.POSTED.name());
                after.put(InventoryResponseKey.POSTED_BY.getKey(), actorId.toString());
                after.put(InventoryResponseKey.POSTING_AT.getKey(), v.postingAt.toString());
                audit.record(tenantId, actorId, "VOUCHER", v.id, InventoryAuditEvent.POST,
                    before, after, null);
            }
            return enricher.voucherDto(tenantId, v);
        });
    }

    public VoucherDto resolveDiscrepancy(UUID tenantId, UUID actorId, UUID id,
                                         ResolveDiscrepancyRequest req) {
        return tx.run(tenantId, () -> {
            InventoryVoucher v = require(tenantId, id);
            if (v.status != InventoryVoucherStatus.RECEIVED_WITH_DISCREPANCY) {
                throw InventorySupport.conflict(InventoryErrorCode.ERR_VOUCHER_INVALID_STATE,
                    Map.of(InventoryResponseKey.VOUCHER_ID.getKey(), id.toString(),
                        InventoryResponseKey.CURRENT_STATUS.getKey(), v.status.name()));
            }
            if (req == null || req.lineId() == null) {
                throw InventorySupport.validation("line_id", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            InventoryVoucherLine line = requireLine(tenantId, req.lineId());
            if (!v.id.equals(line.voucherId)) {
                throw InventorySupport.notFound(InventoryErrorCode.INV_VOUCHER_LINE_NOT_FOUND,
                    Map.of(InventoryResponseKey.LINE_ID.getKey(), req.lineId().toString()));
            }
            TransferDiscrepancy disc = discrepancies.find(
                    "tenantId = ?1 and voucherId = ?2 and lineId = ?3 and resolutionStatus = ?4",
                    tenantId, v.id, line.id, InventoryDiscrepancyResolution.OPEN).firstResult();
            if (disc == null) {
                throw InventorySupport.notFound(InventoryErrorCode.INV_DISCREPANCY_REQUIRED,
                    Map.of(InventoryResponseKey.LINE_ID.getKey(), line.id.toString()));
            }
            sod.requireDistinct(v.createdBy, actorId, actorId, "RESOLVE_DISCREPANCY");
            InventoryDiscrepancyResolution resolution = parseResolution(req.resolution());
            if (req.reason() == null || req.reason().isBlank()) {
                throw InventorySupport.fieldError(400, InventoryErrorCode.INV_DISCREPANCY_REASON_REQUIRED,
                    "A discrepancy reason is required", InventoryResponseKey.REASON.getKey(),
                    Map.of(InventoryResponseKey.LINE_ID.getKey(), line.id.toString()));
            }
            StockBalance target = posting.lockBalance(tenantId, v.toWarehouseId, null, line.skuId, line.lotId);
            if ((target.inTransitQty == null ? BigDecimal.ZERO : target.inTransitQty).signum() != 0) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_TRANSIT_NOT_ZERO,
                    Map.of(InventoryResponseKey.IN_TRANSIT_QTY.getKey(),
                        (target.inTransitQty == null ? BigDecimal.ZERO : target.inTransitQty).toPlainString()));
            }
            Instant now = Instant.now();
            disc.resolutionStatus = resolution;
            disc.resolvedBy = actorId;
            disc.resolvedAt = now;
            v.status = InventoryVoucherStatus.POSTED;
            v.postingAt = v.postingAt == null ? now : v.postingAt;
            v.postedAt = now;
            v.postedBy = actorId;
            Map<String, Object> discBefore = new LinkedHashMap<>();
            discBefore.put(InventoryResponseKey.RESOLUTION_STATUS.getKey(),
                InventoryDiscrepancyResolution.OPEN.name());
            Map<String, Object> discAfter = new LinkedHashMap<>();
            discAfter.put(InventoryResponseKey.RESOLUTION_STATUS.getKey(), resolution.name());
            discAfter.put(InventoryResponseKey.RESOLVED_BY.getKey(), actorId.toString());
            discAfter.put(InventoryResponseKey.RESOLVED_AT.getKey(), now.toString());
            audit.record(tenantId, actorId, "TRANSFER_DISCREPANCY", disc.id,
                InventoryAuditEvent.UPDATE, discBefore, discAfter, req.reason().trim());
            Map<String, Object> voucherBefore = new LinkedHashMap<>();
            voucherBefore.put(InventoryResponseKey.STATUS.getKey(),
                InventoryVoucherStatus.RECEIVED_WITH_DISCREPANCY.name());
            Map<String, Object> voucherAfter = new LinkedHashMap<>();
            voucherAfter.put(InventoryResponseKey.STATUS.getKey(), InventoryVoucherStatus.POSTED.name());
            voucherAfter.put(InventoryResponseKey.POSTED_BY.getKey(), actorId.toString());
            voucherAfter.put(InventoryResponseKey.POSTING_AT.getKey(), v.postingAt.toString());
            audit.record(tenantId, actorId, "VOUCHER", v.id, InventoryAuditEvent.POST,
                voucherBefore, voucherAfter, null);
            return enricher.voucherDto(tenantId, v);
        });
    }

    private static InventoryDiscrepancyResolution parseResolution(String raw) {
        if (raw == null || raw.isBlank()) {
            throw InventorySupport.validation("resolution", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        try {
            InventoryDiscrepancyResolution value =
                InventoryDiscrepancyResolution.valueOf(raw.trim().toUpperCase(Locale.ROOT));
            if (value == InventoryDiscrepancyResolution.OPEN) {
                throw InventorySupport.validation("resolution",
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            return value;
        } catch (IllegalArgumentException e) {
            throw InventorySupport.validation("resolution", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
    }

    private BigDecimal toBase(UUID tenantId, Sku sku, UUID uomId, BigDecimal qty,
                              String qtyField, String uomField) {
        if (qty == null || qty.signum() <= 0) {
            throw InventorySupport.validation(qtyField, InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        if (uomId == null || sku.baseUomId.equals(uomId)) {
            return qty.setScale(6, RoundingMode.HALF_UP);
        }
        SkuUom uom = skuUoms.find("tenantId = ?1 and skuId = ?2 and uomId = ?3", tenantId, sku.id, uomId)
            .firstResult();
        if (uom == null) {
            throw InventorySupport.validation(uomField, InventoryErrorCode.INV_UOM_CONVERSION_MISSING, Map.of());
        }
        return qty.multiply(uom.conversionFactor).setScale(6, RoundingMode.HALF_UP);
    }

    private InventoryVoucher require(UUID tenantId, UUID id) {
        InventoryVoucher v = vouchers.findById(id);
        if (v == null || !tenantId.equals(v.tenantId)) {
            throw InventorySupport.notFound(InventoryErrorCode.ERR_VOUCHER_NOT_FOUND,
                Map.of(InventoryResponseKey.VOUCHER_ID.getKey(), String.valueOf(id)));
        }
        return v;
    }

    private InventoryVoucherLine requireLine(UUID tenantId, UUID id) {
        InventoryVoucherLine l = lines.findById(id);
        if (l == null || !tenantId.equals(l.tenantId)) {
            throw InventorySupport.notFound(InventoryErrorCode.INV_VOUCHER_LINE_NOT_FOUND,
                Map.of(InventoryResponseKey.LINE_ID.getKey(), String.valueOf(id)));
        }
        return l;
    }
}
