package com.vn9melody.openerp.plugins.inventory.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAuditEvent;
import com.vn9melody.openerp.plugins.inventory.api.InventoryCostStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryLotQcStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryMovementType;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySerialStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.api.InventoryTrackingMode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateReceiptRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.QcRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ReceiptLine;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ReceiveLine;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ReceiveRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.VoucherDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.VoucherLineDto;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucher;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucherLine;
import com.vn9melody.openerp.plugins.inventory.entity.Lot;
import com.vn9melody.openerp.plugins.inventory.entity.QcInspection;
import com.vn9melody.openerp.plugins.inventory.entity.Serial;
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.SkuUom;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseBin;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherLineRepository;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherRepository;
import com.vn9melody.openerp.plugins.inventory.repository.LotRepository;
import com.vn9melody.openerp.plugins.inventory.repository.QcInspectionRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SerialRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuUomRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** AC-05 / AC-07/08/09 — goods receipt (4 sources), QC quarantine, partial receipt & backorder. */
@ApplicationScoped
public class ReceiptService {

    private static final Set<InventoryVoucherType> IN_TYPES = Set.of(
        InventoryVoucherType.PURCHASE_IN, InventoryVoucherType.RETURN_IN,
        InventoryVoucherType.OPENING_BALANCE, InventoryVoucherType.OTHER_IN);

    @Inject InventoryTx tx;
    @Inject InventoryPermissionGuard guard;
    @Inject InventoryPostingService posting;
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
    LotRepository lots;
    @Inject
    @PersistenceUnit("pu-inventory")
    QcInspectionRepository qc;
    @Inject
    @PersistenceUnit("pu-inventory")
    SkuRepository skus;
    @Inject
    @PersistenceUnit("pu-inventory")
    SkuUomRepository skuUoms;
    @Inject
    @PersistenceUnit("pu-inventory")
    SerialRepository serials;
    @Inject ObjectMapper objectMapper;

    private record Filter(String hql, Map<String, Object> params) {}

    private Filter receiptFilter(UUID tenantId, String status, String voucherType, UUID warehouseId,
                                 Boolean parent, Instant from, Instant to) {
        StringBuilder hql = new StringBuilder("tenantId = :tenantId and voucherType in :types");
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("tenantId", tenantId);
        params.put("types", List.of(InventoryVoucherType.PURCHASE_IN, InventoryVoucherType.RETURN_IN,
            InventoryVoucherType.OPENING_BALANCE, InventoryVoucherType.OTHER_IN,
            InventoryVoucherType.STOCKTAKE_GAIN));
        if (status != null && !status.isBlank()) {
            hql.append(" and status = :status");
            params.put("status", InventoryVoucherStatus.valueOf(status.trim().toUpperCase(Locale.ROOT)));
        }
        if (voucherType != null && !voucherType.isBlank()) {
            hql.append(" and voucherType = :voucherType");
            params.put("voucherType", InventoryVoucherType.valueOf(voucherType.trim().toUpperCase(Locale.ROOT)));
        }
        if (warehouseId != null) {
            hql.append(" and (toWarehouseId = :warehouseId or fromWarehouseId = :warehouseId)");
            params.put("warehouseId", warehouseId);
        }
        if (parent != null) {
            hql.append(parent ? " and parentVoucherId is not null" : " and parentVoucherId is null");
        }
        if (from != null) {
            hql.append(" and postingAt >= :fromAt");
            params.put("fromAt", from);
        }
        if (to != null) {
            hql.append(" and postingAt <= :toAt");
            params.put("toAt", to);
        }
        return new Filter(hql.toString(), params);
    }

    public List<VoucherDto> list(UUID tenantId, String status, String voucherType, UUID warehouseId,
                                 Boolean parent, Instant from, Instant to, int page, int size) {
        Filter filter = receiptFilter(tenantId, status, voucherType, warehouseId, parent, from, to);
        return tx.run(tenantId, () -> {
            List<InventoryVoucher> rows = vouchers.find(filter.hql(), filter.params())
                .page(InventorySupport.page(page), InventorySupport.size(size)).list();
            return enricher.voucherDtos(tenantId, rows);
        });
    }

    public long count(UUID tenantId, String status, String voucherType, UUID warehouseId,
                      Boolean parent, Instant from, Instant to) {
        Filter filter = receiptFilter(tenantId, status, voucherType, warehouseId, parent, from, to);
        return tx.run(tenantId, () -> vouchers.count(filter.hql(), filter.params()));
    }

    public VoucherDto get(UUID tenantId, UUID id) {
        return tx.run(tenantId, () -> enricher.voucherDto(tenantId, require(tenantId, id)));
    }

    public VoucherDto create(UUID tenantId, UUID actorId, CreateReceiptRequest req) {
        return tx.run(tenantId, () -> {
            Warehouse wh = guard.requireWarehouse(tenantId,
                InventorySupport.requireUuid(req.warehouseId(), "warehouse_id"));
            InventoryVoucherType type = parseInType(req.voucherType());
            if (req.lines() == null || req.lines().isEmpty()) {
                throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            InventoryVoucher v = new InventoryVoucher();
            v.id = UUID.randomUUID();
            v.tenantId = tenantId;
            v.voucherNo = wh.inboundPrefix + "-" + v.id.toString().substring(0, 8).toUpperCase(Locale.ROOT);
            v.voucherType = type;
            v.status = InventoryVoucherStatus.DRAFT;
            v.toWarehouseId = wh.id;
            v.referenceType = req.referenceType();
            v.referenceCode = req.referenceCode();
            v.referenceId = req.referenceId();
            v.customFieldsData = req.customFieldsData();
            v.formVersion = req.formVersion();
            v.createdBy = actorId;
            v.createdAt = Instant.now();
            vouchers.persist(v);
            int lineNo = 0;
            int index = 0;
            for (ReceiptLine line : req.lines()) {
                if (line == null || line.skuId() == null) {
                    throw InventorySupport.validation("lines[" + index + "].sku_id",
                        InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
                }
                Sku sku = masterData.requireSkuEntity(tenantId, line.skuId());
                if (line.expectedQty() == null || line.expectedQty().signum() <= 0) {
                    throw InventorySupport.validation("lines[" + index + "].expected_qty",
                        InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
                }
                String qtyField = "lines[" + index + "].expected_qty";
                BigDecimal base = toBase(tenantId, sku, line.uomId(), line.expectedQty(), qtyField,
                    "lines[" + index + "].uom_id");
                InventoryVoucherLine l = new InventoryVoucherLine();
                l.id = UUID.randomUUID();
                l.tenantId = tenantId;
                l.voucherId = v.id;
                l.lineNo = ++lineNo;
                l.skuId = sku.id;
                l.uomId = line.uomId() == null ? sku.baseUomId : line.uomId();
                l.qty = line.expectedQty();
                l.baseQty = base;
                l.expectedQty = base;
                l.unitCost = line.unitCost();
                l.lotNo = line.lotNo();
                l.expiryDate = line.expiryDate();
                l.customFieldsData = null;
                lines.persist(l);
                posting.adjustIncoming(tenantId, wh.id, sku.id, l.lotId, base);
                if (sku.trackingMode == InventoryTrackingMode.SERIAL && line.serialIds() != null) {
                    for (UUID serialId : line.serialIds()) {
                        var serial = serials.findById(serialId);
                        if (serial == null || !tenantId.equals(serial.tenantId)) {
                            throw InventorySupport.notFound(InventoryErrorCode.INV_SERIAL_DUPLICATE,
                                Map.of(InventoryResponseKey.SERIAL_NO.getKey(), String.valueOf(serialId)));
                        }
                        if (serial.status == InventorySerialStatus.IN_STOCK) {
                            throw InventorySupport.conflict(InventoryErrorCode.INV_SERIAL_DUPLICATE,
                                Map.of(InventoryResponseKey.SERIAL_NO.getKey(), serial.serialNo));
                        }
                    }
                    l.serialIds = objectMapper.valueToTree(line.serialIds());
                }
                index++;
            }
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.VOUCHER_NO.getKey(), v.voucherNo);
            after.put(InventoryResponseKey.VOUCHER_TYPE.getKey(), v.voucherType.name());
            after.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), wh.id.toString());
            audit.record(tenantId, actorId, "VOUCHER", v.id, InventoryAuditEvent.CREATE,
                null, after, null);
            return enricher.voucherDto(tenantId, v);
        });
    }

    private static InventoryVoucherType parseInType(String raw) {
        InventoryVoucherType type;
        if (raw == null || raw.isBlank()) {
            type = InventoryVoucherType.PURCHASE_IN;
        } else {
            try {
                type = InventoryVoucherType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw InventorySupport.validation("voucher_type", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
        }
        if (!IN_TYPES.contains(type)) {
            throw InventorySupport.validation("voucher_type", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        return type;
    }

    public VoucherDto submit(UUID tenantId, UUID id) {
        return tx.run(tenantId, () -> {
            InventoryVoucher v = require(tenantId, id);
            if (v.status != InventoryVoucherStatus.DRAFT) {
                throw InventorySupport.conflict(InventoryErrorCode.ERR_VOUCHER_INVALID_STATE,
                    Map.of(InventoryResponseKey.VOUCHER_ID.getKey(), id.toString(),
                        InventoryResponseKey.CURRENT_STATUS.getKey(), v.status.name(),
                        InventoryResponseKey.EXPECTED_STATUS.getKey(), InventoryVoucherStatus.DRAFT.name()));
            }
            v.status = InventoryVoucherStatus.READY_TO_RECEIVE;
            return enricher.voucherDto(tenantId, v);
        });
    }

    public VoucherDto receive(UUID tenantId, UUID actorId, UUID id, ReceiveRequest req) {
        return tx.run(tenantId, () -> {
            InventoryVoucher v = require(tenantId, id);
            if (v.status != InventoryVoucherStatus.READY_TO_RECEIVE
                && v.status != InventoryVoucherStatus.PARTIAL_POSTED
                && v.status != InventoryVoucherStatus.IN_QC) {
                throw InventorySupport.conflict(InventoryErrorCode.ERR_VOUCHER_INVALID_STATE,
                    Map.of(InventoryResponseKey.VOUCHER_ID.getKey(), id.toString(),
                        InventoryResponseKey.CURRENT_STATUS.getKey(), v.status.name()));
            }
            Warehouse wh = guard.requireWarehouse(tenantId, v.toWarehouseId);
            if (req == null || req.lines() == null || req.lines().isEmpty()) {
                throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            InventoryVoucherStatus previousStatus = v.status;
            String partialAction = req.partialAction() == null ? "" : req.partialAction().trim().toUpperCase(Locale.ROOT);
            boolean anyQc = false;
            boolean partialSeen = false;
            for (ReceiveLine received : req.lines()) {
                if (received == null || received.lineId() == null) {
                    throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
                }
                InventoryVoucherLine line = requireLine(tenantId, received.lineId());
                if (!v.id.equals(line.voucherId)) {
                    throw InventorySupport.notFound(InventoryErrorCode.INV_VOUCHER_LINE_NOT_FOUND,
                        Map.of(InventoryResponseKey.LINE_ID.getKey(), received.lineId().toString()));
                }
                String lineField = "lines[" + line.id + "]";
                Sku sku = masterData.requireSkuEntity(tenantId, line.skuId);
                if (received.actualQty() == null || received.actualQty().signum() <= 0) {
                    throw InventorySupport.validation(lineField + ".actual_qty",
                        InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
                }
                BigDecimal actual = toBase(tenantId, sku, line.uomId, received.actualQty(),
                    lineField + ".actual_qty", lineField + ".uom_id");
                BigDecimal expected = line.expectedQty != null ? line.expectedQty : line.baseQty;
                if (expected != null && actual.compareTo(expected) < 0) {
                    if (!"COMPLETE_SHORT".equals(partialAction) && !"BACKORDER".equals(partialAction)) {
                        Map<String, Object> params = new LinkedHashMap<>();
                        params.put(InventoryResponseKey.LINE_NO.getKey(), line.lineNo);
                        params.put(InventoryResponseKey.EXPECTED_QTY.getKey(), expected.toPlainString());
                        params.put(InventoryResponseKey.ACTUAL_QTY.getKey(), actual.toPlainString());
                        throw InventorySupport.fieldError(400, InventoryErrorCode.INV_PARTIAL_ACTION_REQUIRED,
                            "Partial receipt requires an explicit partial action", "partial_action", params);
                    }
                    partialSeen = true;
                }
                WarehouseBin bin = guard.resolveBin(tenantId, wh, received.binId(), lineField + ".bin_id");
                line.actualQty = actual;
                line.binId = bin == null ? null : bin.id;
                if (received.serialIds() != null && !received.serialIds().isEmpty()) {
                    line.serialIds = objectMapper.valueToTree(received.serialIds());
                }
                boolean lotQc = wh.requireQc && sku.trackingMode == InventoryTrackingMode.LOT_EXPIRY;
                if (lotQc) {
                    anyQc = true;
                    line.qcStatus = "PENDING";
                    v.status = InventoryVoucherStatus.IN_QC;
                    Lot lot = createLot(tenantId, line, received, InventoryLotQcStatus.PENDING);
                    line.lotId = lot.id;
                    // BUG-733: QC lot lines still need the BACKORDER child (-BO DRAFT) and
                    // the missing incoming booking; the receipt posting itself stays deferred
                    // to POST /receipts/{id}/qc (IN_QC -> QC -> POSTED).
                    createBackorderIfPartial(tenantId, actorId, v, line, actual, partialAction, wh);
                    continue;
                }
                UUID lotId = line.lotId;
                if (sku.trackingMode == InventoryTrackingMode.LOT_EXPIRY) {
                    Lot lot = createLot(tenantId, line, received, InventoryLotQcStatus.PASS);
                    lotId = lot.id;
                }
                line.lotId = lotId;
                if (sku.trackingMode == InventoryTrackingMode.SERIAL && line.serialIds != null) {
                    applySerialsInStock(tenantId, line.serialIds, wh.id, line.binId, v.id, false);
                }
                Instant postingAt = Instant.now();
                v.postingAt = postingAt;
                posting.post(tenantId, actorId, new InventoryPostingService.PostInput(
                    wh.id, line.binId, sku.id, lotId, null, actual, line.unitCost,
                    InventoryMovementType.RECEIPT, v.voucherType, v.id, line.id,
                    postingAt, v.referenceType, v.referenceCode, v.referenceId, null,
                    "receipt:" + v.id + ":" + line.id));
                // Clear the incoming booked at create for this line; a BACKORDER
                // re-adds the missing quantity afterwards.
                BigDecimal booked = line.expectedQty != null ? line.expectedQty : actual;
                adjustIncomingBooked(tenantId, wh.id, sku.id, booked);
                createBackorderIfPartial(tenantId, actorId, v, line, actual, partialAction, wh);
            }
            posting.checkPeriod(tenantId, Instant.now());
            if (anyQc) {
                v.status = InventoryVoucherStatus.IN_QC;
                if (v.postingAt == null) {
                    v.postingAt = Instant.now();
                }
            } else {
                Instant now = Instant.now();
                v.status = InventoryVoucherStatus.POSTED;
                v.postingAt = v.postingAt == null ? now : v.postingAt;
                v.postedAt = now;
                v.postedBy = actorId;
                Map<String, Object> before = new LinkedHashMap<>();
                before.put(InventoryResponseKey.STATUS.getKey(), previousStatus.name());
                Map<String, Object> after = new LinkedHashMap<>();
                after.put(InventoryResponseKey.STATUS.getKey(), InventoryVoucherStatus.POSTED.name());
                after.put(InventoryResponseKey.POSTED_BY.getKey(), actorId.toString());
                after.put(InventoryResponseKey.POSTING_AT.getKey(), v.postingAt.toString());
                audit.record(tenantId, actorId, "VOUCHER", v.id, InventoryAuditEvent.POST,
                    before, after, null);
            }
            if (partialSeen) {
                // explicit partial_action already validated above
            }
            return enricher.voucherDto(tenantId, v);
        });
    }

    public VoucherDto qc(UUID tenantId, UUID actorId, UUID id, QcRequest req) {
        return tx.run(tenantId, () -> {
            InventoryVoucher v = require(tenantId, id);
            if (v.status != InventoryVoucherStatus.IN_QC) {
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
            // BUG-734 contract: QC only applies to lines still waiting for inspection
            // (qc_status = PENDING). Non-QC lines (qc_status null) and already inspected
            // lines are rejected with a controlled 409 and the voucher is left intact.
            if (!"PENDING".equals(line.qcStatus)) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put(InventoryResponseKey.VOUCHER_ID.getKey(), id.toString());
                params.put(InventoryResponseKey.CURRENT_STATUS.getKey(), v.status.name());
                params.put(InventoryResponseKey.LINE_ID.getKey(), line.id.toString());
                params.put(InventoryResponseKey.QC_STATUS.getKey(),
                    line.qcStatus == null ? "" : line.qcStatus);
                throw InventorySupport.conflict(InventoryErrorCode.ERR_VOUCHER_INVALID_STATE, params);
            }
            BigDecimal pass = req.passQty() == null ? BigDecimal.ZERO : req.passQty();
            BigDecimal fail = req.failQty() == null ? BigDecimal.ZERO : req.failQty();
            if (pass.signum() < 0) {
                throw InventorySupport.validation("pass_qty", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            if (fail.signum() < 0) {
                throw InventorySupport.validation("fail_qty", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            BigDecimal inspected = line.actualQty;
            if (inspected == null || pass.add(fail).compareTo(inspected) != 0) {
                throw InventorySupport.unprocessable(InventoryErrorCode.INV_QC_SUM_MISMATCH,
                    Map.of(InventoryResponseKey.PASS_QTY.getKey(), pass.toPlainString(),
                        InventoryResponseKey.FAIL_QTY.getKey(), fail.toPlainString(),
                        InventoryResponseKey.INSPECTED_QTY.getKey(),
                        inspected == null ? "0" : inspected.toPlainString()));
            }
            List<UUID> lineSerials = InventorySupport.uuidList(line.serialIds);
            if (!lineSerials.isEmpty() && fail.signum() > 0) {
                throw InventorySupport.validation("pass_qty", InventoryErrorCode.INV_VALIDATION_REQUIRED,
                    Map.of(InventoryResponseKey.FAIL_QTY.getKey(), fail.toPlainString()));
            }
            QcInspection inspection = new QcInspection();
            inspection.id = UUID.randomUUID();
            inspection.tenantId = tenantId;
            inspection.voucherId = v.id;
            inspection.lineId = line.id;
            inspection.lotId = line.lotId;
            inspection.inspectedQty = inspected;
            inspection.passQty = pass;
            inspection.failQty = fail;
            inspection.result = fail.signum() == 0 ? "PASS" : pass.signum() == 0 ? "FAIL" : "PARTIAL";
            // inspector_id stays from the request (independent QC SoD is P1); audit/post actor is from context.
            inspection.inspectorId = req.inspectorId() != null ? req.inspectorId() : actorId;
            inspection.attachments = req.attachments();
            inspection.inspectedAt = Instant.now();
            qc.persist(inspection);
            if (line.lotId != null) {
                Lot lot = lots.findById(line.lotId);
                if (lot != null) {
                    lot.qcStatus = fail.signum() == 0 ? InventoryLotQcStatus.PASS : InventoryLotQcStatus.FAIL;
                }
            }
            Instant postingAt = v.postingAt == null ? Instant.now() : v.postingAt;
            v.postingAt = postingAt;
            if (pass.signum() > 0) {
                posting.post(tenantId, actorId, new InventoryPostingService.PostInput(
                    v.toWarehouseId, line.binId, line.skuId, line.lotId, null, pass, line.unitCost,
                    InventoryMovementType.RECEIPT, v.voucherType, v.id, line.id,
                    postingAt, v.referenceType, v.referenceCode, v.referenceId, null,
                    "qc-pass:" + line.id));
                BigDecimal booked = line.expectedQty != null ? line.expectedQty : pass;
                adjustIncomingBooked(tenantId, v.toWarehouseId, line.skuId, booked);
                if (!lineSerials.isEmpty()) {
                    applySerialsInStock(tenantId, line.serialIds, v.toWarehouseId, line.binId, v.id, false);
                }
            }
            line.qcStatus = inspection.result;
            // BUG-734 contract: the voucher moves IN_QC -> POSTED only once every line
            // still waiting for QC has been inspected. Each line posts exactly once (the
            // PENDING guard above rejects repeats and the qc-pass idempotency key guards
            // the ledger). Covers multi-line and mixed (QC + non-QC) receipts.
            lines.flush();
            long remainingPending = lines.count("tenantId = ?1 and voucherId = ?2 and qcStatus = ?3",
                tenantId, v.id, "PENDING");
            if (remainingPending == 0) {
                v.status = InventoryVoucherStatus.POSTED;
                Instant now = Instant.now();
                v.postedAt = now;
                v.postedBy = actorId;
                Map<String, Object> before = new LinkedHashMap<>();
                before.put(InventoryResponseKey.STATUS.getKey(), InventoryVoucherStatus.IN_QC.name());
                Map<String, Object> after = new LinkedHashMap<>();
                after.put(InventoryResponseKey.STATUS.getKey(), InventoryVoucherStatus.POSTED.name());
                after.put(InventoryResponseKey.POSTED_BY.getKey(), actorId.toString());
                after.put(InventoryResponseKey.POSTING_AT.getKey(), postingAt.toString());
                audit.record(tenantId, actorId, "VOUCHER", v.id, InventoryAuditEvent.POST,
                    before, after, null);
            }
            return enricher.voucherDto(tenantId, v);
        });
    }

    public List<VoucherLineDto> lines(UUID tenantId, UUID voucherId) {
        return tx.run(tenantId, () -> {
            require(tenantId, voucherId);
            List<InventoryVoucherLine> rows = lines.find(
                "tenantId = ?1 and voucherId = ?2 order by lineNo asc", tenantId, voucherId).list();
            return enricher.lineDtos(tenantId, rows);
        });
    }

    private void applySerialsInStock(UUID tenantId, JsonNode serialJson, UUID warehouseId, UUID binId,
                                     UUID voucherId, boolean allowInTransit) {
        for (UUID serialId : InventorySupport.uuidList(serialJson)) {
            Serial serial = serials.findById(serialId);
            if (serial == null || !tenantId.equals(serial.tenantId)) {
                throw InventorySupport.notFound(InventoryErrorCode.ERR_SERIAL_NOT_IN_STOCK,
                    Map.of(InventoryResponseKey.SERIAL_NO.getKey(), serialId.toString()));
            }
            if (serial.status == InventorySerialStatus.IN_STOCK
                || serial.status == InventorySerialStatus.IN_TRANSIT
                || serial.status == InventorySerialStatus.ISSUED) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_SERIAL_DUPLICATE,
                    Map.of(InventoryResponseKey.SERIAL_NO.getKey(), serial.serialNo));
            }
            serial.status = InventorySerialStatus.IN_STOCK;
            serial.currentWarehouseId = warehouseId;
            serial.currentBinId = binId;
            serial.voucherId = voucherId;
        }
    }

    private void adjustIncomingBooked(UUID tenantId, UUID warehouseId, UUID skuId, BigDecimal qty) {
        // Incoming was booked at voucher create on the lot-less balance row.
        posting.adjustIncoming(tenantId, warehouseId, skuId, null, qty.negate());
    }

    private void createBackorderIfPartial(UUID tenantId, UUID actorId, InventoryVoucher v,
                                          InventoryVoucherLine line, BigDecimal actual,
                                          String partialAction, Warehouse wh) {
        if (line.expectedQty != null && actual.compareTo(line.expectedQty) < 0
            && "BACKORDER".equals(partialAction)) {
            createBackorder(tenantId, actorId, v, line, line.expectedQty.subtract(actual), wh);
        }
    }

    private void createBackorder(UUID tenantId, UUID actorId, InventoryVoucher parent,
                                 InventoryVoucherLine source, BigDecimal missing, Warehouse wh) {
        if (vouchers.count("tenantId = ?1 and parentVoucherId = ?2 and voucherType = ?3",
            tenantId, parent.id, InventoryVoucherType.PURCHASE_IN) > 0) {
            return;
        }
        InventoryVoucher back = new InventoryVoucher();
        back.id = UUID.randomUUID();
        back.tenantId = tenantId;
        back.voucherNo = parent.voucherNo + "-BO";
        back.voucherType = InventoryVoucherType.PURCHASE_IN;
        back.status = InventoryVoucherStatus.DRAFT;
        back.toWarehouseId = parent.toWarehouseId;
        back.parentVoucherId = parent.id;
        back.referenceType = "BACKORDER";
        back.referenceId = parent.id;
        back.createdBy = actorId;
        back.createdAt = Instant.now();
        vouchers.persist(back);
        InventoryVoucherLine bl = new InventoryVoucherLine();
        bl.id = UUID.randomUUID();
        bl.tenantId = tenantId;
        bl.voucherId = back.id;
        bl.lineNo = 1;
        bl.skuId = source.skuId;
        bl.uomId = source.uomId;
        bl.qty = missing;
        bl.baseQty = missing;
        bl.expectedQty = missing;
        bl.backorderVoucherId = null;
        lines.persist(bl);
        posting.adjustIncoming(tenantId, parent.toWarehouseId, source.skuId, null, missing);
        source.backorderVoucherId = back.id;
        Map<String, Object> after = new LinkedHashMap<>();
        after.put(InventoryResponseKey.VOUCHER_NO.getKey(), back.voucherNo);
        after.put(InventoryResponseKey.VOUCHER_TYPE.getKey(), back.voucherType.name());
        after.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), wh.id.toString());
        audit.record(tenantId, actorId, "VOUCHER", back.id, InventoryAuditEvent.CREATE,
            null, after, null);
    }

    private Lot createLot(UUID tenantId, InventoryVoucherLine line, ReceiveLine received,
                          InventoryLotQcStatus status) {
        String lotNo = received.lotNo() == null || received.lotNo().isBlank() ? "DEFAULT" : received.lotNo().trim();
        Lot existing = lots.find("tenantId = ?1 and skuId = ?2 and lotNo = ?3", tenantId, line.skuId, lotNo)
            .firstResult();
        if (existing != null) {
            return existing;
        }
        Lot lot = new Lot();
        lot.id = UUID.randomUUID();
        lot.tenantId = tenantId;
        lot.skuId = line.skuId;
        lot.lotNo = lotNo;
        lot.expiryDate = received.expiryDate() == null ? line.expiryDate : received.expiryDate();
        lot.unitCost = line.unitCost;
        lot.costStatus = InventoryCostStatus.FINAL;
        lot.qcStatus = status;
        lot.isActive = true;
        lot.createdAt = Instant.now();
        lots.persist(lot);
        return lot;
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
