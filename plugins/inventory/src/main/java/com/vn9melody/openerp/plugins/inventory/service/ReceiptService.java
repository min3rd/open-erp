package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugins.inventory.api.InventoryCostStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryLotQcStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryMovementType;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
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
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.SkuUom;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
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
import java.util.Map;
import java.util.UUID;

/** AC-05 — goods receipt (4 sources), QC quarantine, partial receipt & backorder. */
@ApplicationScoped
public class ReceiptService {

    @Inject InventoryTx tx;
    @Inject InventoryPermissionGuard guard;
    @Inject InventoryPostingService posting;
    @Inject MasterDataService masterData;
    @Inject InventoryDtoEnricher enricher;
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

    private record Filter(String hql, Map<String, Object> params) {}

    private Filter receiptFilter(UUID tenantId, String status, String voucherType, UUID warehouseId,
                                 Instant from, Instant to) {
        StringBuilder hql = new StringBuilder("tenantId = :tenantId and voucherType in :types");
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("tenantId", tenantId);
        params.put("types", List.of(InventoryVoucherType.PURCHASE_IN, InventoryVoucherType.RETURN_IN,
            InventoryVoucherType.OPENING_BALANCE, InventoryVoucherType.OTHER_IN,
            InventoryVoucherType.STOCKTAKE_GAIN));
        if (status != null && !status.isBlank()) {
            hql.append(" and status = :status");
            params.put("status", InventoryVoucherStatus.valueOf(status.trim().toUpperCase()));
        }
        if (voucherType != null && !voucherType.isBlank()) {
            hql.append(" and voucherType = :voucherType");
            params.put("voucherType", InventoryVoucherType.valueOf(voucherType.trim().toUpperCase()));
        }
        if (warehouseId != null) {
            hql.append(" and (toWarehouseId = :warehouseId or fromWarehouseId = :warehouseId)");
            params.put("warehouseId", warehouseId);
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
                                 Instant from, Instant to, int page, int size) {
        Filter filter = receiptFilter(tenantId, status, voucherType, warehouseId, from, to);
        return tx.run(tenantId, () -> {
            List<InventoryVoucher> rows = vouchers.find(filter.hql(), filter.params())
                .page(InventorySupport.page(page), InventorySupport.size(size)).list();
            return enricher.voucherDtos(tenantId, rows);
        });
    }

    public long count(UUID tenantId, String status, String voucherType, UUID warehouseId,
                      Instant from, Instant to) {
        Filter filter = receiptFilter(tenantId, status, voucherType, warehouseId, from, to);
        return tx.run(tenantId, () -> vouchers.count(filter.hql(), filter.params()));
    }

    public VoucherDto get(UUID tenantId, UUID id) {
        return tx.run(tenantId, () -> enricher.voucherDto(tenantId, require(tenantId, id)));
    }

    public VoucherDto create(UUID tenantId, UUID actorId, CreateReceiptRequest req) {
        return tx.run(tenantId, () -> {
            Warehouse wh = guard.requireWarehouse(tenantId,
                InventorySupport.requireUuid(req.warehouseId(), "warehouse_id"));
            InventoryVoucherType type = InventorySupport.parseEnum(InventoryVoucherType.class,
                req.voucherType(), "voucher_type", InventoryVoucherType.PURCHASE_IN);
            if (req.lines() == null || req.lines().isEmpty()) {
                throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            InventoryVoucher v = new InventoryVoucher();
            v.id = UUID.randomUUID();
            v.tenantId = tenantId;
            v.voucherNo = wh.inboundPrefix + "-" + v.id.toString().substring(0, 8).toUpperCase();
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
            for (ReceiptLine line : req.lines()) {
                Sku sku = masterData.requireSkuEntity(tenantId,
                    InventorySupport.requireUuid(line.skuId(), "sku_id"));
                BigDecimal base = toBase(tenantId, sku, line.uomId(), line.expectedQty());
                InventoryVoucherLine l = new InventoryVoucherLine();
                l.id = UUID.randomUUID();
                l.tenantId = tenantId;
                l.voucherId = v.id;
                l.lineNo = ++lineNo;
                l.skuId = sku.id;
                l.uomId = line.uomId();
                l.qty = line.expectedQty();
                l.baseQty = base;
                l.expectedQty = base;
                l.unitCost = line.unitCost();
                l.lotNo = line.lotNo();
                l.expiryDate = line.expiryDate();
                l.customFieldsData = null;
                lines.persist(l);
                posting.adjustIncoming(tenantId, wh.id, sku.id, l.lotId, base);
                if (sku.trackingMode != null && sku.trackingMode.name().equals("SERIAL")
                    && line.serialIds() != null) {
                    for (UUID serialId : line.serialIds()) {
                        var serial = serials.findById(serialId);
                        if (serial == null || !tenantId.equals(serial.tenantId)) {
                            throw InventorySupport.notFound(InventoryErrorCode.INV_SERIAL_DUPLICATE,
                                Map.of(InventoryResponseKey.SERIAL_NO.getKey(), String.valueOf(serialId)));
                        }
                        if (serial.status != null && "IN_STOCK".equals(serial.status.name())) {
                            throw InventorySupport.conflict(InventoryErrorCode.INV_SERIAL_DUPLICATE,
                                Map.of(InventoryResponseKey.SERIAL_NO.getKey(), serial.serialNo));
                        }
                    }
                }
            }
            return enricher.voucherDto(tenantId, v);
        });
    }

    public VoucherDto submit(UUID tenantId, UUID id) {
        return tx.run(tenantId, () -> {
            InventoryVoucher v = require(tenantId, id);
            if (v.status != InventoryVoucherStatus.DRAFT) {
                throw InventorySupport.conflict(InventoryErrorCode.ERR_VOUCHER_INVALID_STATE,
                    Map.of(InventoryResponseKey.VOUCHER_ID.getKey(), id.toString(),
                        "current_status", v.status.name(),
                        "expected_status", InventoryVoucherStatus.DRAFT.name()));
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
                        "current_status", v.status.name()));
            }
            Warehouse wh = guard.requireWarehouse(tenantId, v.toWarehouseId);
            if (req.lines() == null || req.lines().isEmpty()) {
                throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            boolean anyQc = false;
            for (ReceiveLine received : req.lines()) {
                InventoryVoucherLine line = requireLine(tenantId, received.lineId());
                Sku sku = masterData.requireSkuEntity(tenantId, line.skuId);
                BigDecimal actual = toBase(tenantId, sku, line.uomId, received.actualQty());
                line.actualQty = actual;
                line.binId = received.binId();
                if (wh.requireQc && sku.trackingMode != null
                    && sku.trackingMode.name().equals("LOT_EXPIRY")) {
                    anyQc = true;
                    line.qcStatus = "PENDING";
                    v.status = InventoryVoucherStatus.IN_QC;
                    // AC-05: bind the quarantine lot to the line so qc() posts the passed
                    // quantity to this lot instead of the lot_id=NULL balance.
                    Lot lot = createLot(tenantId, line, received, InventoryLotQcStatus.PENDING);
                    line.lotId = lot.id;
                    continue;
                }
                UUID lotId = line.lotId;
                if (sku.trackingMode != null && sku.trackingMode.name().equals("LOT_EXPIRY")) {
                    Lot lot = createLot(tenantId, line, received, InventoryLotQcStatus.PASS);
                    lotId = lot.id;
                }
                line.lotId = lotId;
                // AC-12: a posted voucher must carry posting_at so reversal can do its
                // period-lock and post-dated-history checks without a null dereference.
                Instant postingAt = Instant.now();
                v.postingAt = postingAt;
                posting.post(tenantId, actorId, new InventoryPostingService.PostInput(
                    wh.id, received.binId(), sku.id, lotId, null, actual, line.unitCost,
                    InventoryMovementType.RECEIPT, v.voucherType, v.id, line.id,
                    postingAt, v.referenceType, v.referenceCode, v.referenceId, null,
                    "receipt:" + v.id + ":" + line.id));
                posting.adjustIncoming(tenantId, wh.id, sku.id, lotId, actual.negate());
                if (line.expectedQty != null && actual.compareTo(line.expectedQty) < 0
                    && "BACKORDER".equalsIgnoreCase(String.valueOf(req.partialAction()))) {
                    createBackorder(tenantId, actorId, v, line, line.expectedQty.subtract(actual));
                }
            }
            posting.checkPeriod(tenantId, Instant.now());
            if (!anyQc && v.status != InventoryVoucherStatus.PARTIAL_POSTED) {
                v.status = InventoryVoucherStatus.POSTED;
                if (v.postingAt == null) {
                    v.postingAt = Instant.now();
                }
                v.postedAt = Instant.now();
                v.postedBy = actorId;
            }
            return enricher.voucherDto(tenantId, v);
        });
    }

    public VoucherDto qc(UUID tenantId, UUID id, QcRequest req) {
        return tx.run(tenantId, () -> {
            InventoryVoucher v = require(tenantId, id);
            if (v.status != InventoryVoucherStatus.IN_QC) {
                throw InventorySupport.conflict(InventoryErrorCode.ERR_VOUCHER_INVALID_STATE,
                    Map.of(InventoryResponseKey.VOUCHER_ID.getKey(), id.toString()));
            }
            InventoryVoucherLine line = requireLine(tenantId, req.lineId());
            BigDecimal pass = req.passQty() == null ? BigDecimal.ZERO : req.passQty();
            BigDecimal fail = req.failQty() == null ? BigDecimal.ZERO : req.failQty();
            if (line.actualQty != null && pass.add(fail).compareTo(line.actualQty) != 0) {
                throw InventorySupport.unprocessable(InventoryErrorCode.INV_QC_SUM_MISMATCH,
                    Map.of("pass_qty", pass.toPlainString(), "fail_qty", fail.toPlainString(),
                        "inspected_qty", String.valueOf(line.actualQty)));
            }
            QcInspection inspection = new QcInspection();
            inspection.id = UUID.randomUUID();
            inspection.tenantId = tenantId;
            inspection.voucherId = v.id;
            inspection.lineId = line.id;
            inspection.lotId = line.lotId;
            inspection.inspectedQty = line.actualQty;
            inspection.passQty = pass;
            inspection.failQty = fail;
            inspection.result = fail.signum() == 0 ? "PASS" : pass.signum() == 0 ? "FAIL" : "PARTIAL";
            inspection.inspectorId = req.inspectorId();
            inspection.attachments = req.attachments();
            inspection.inspectedAt = Instant.now();
            qc.persist(inspection);
            if (line.lotId != null) {
                Lot lot = lots.findById(line.lotId);
                if (lot != null) {
                    lot.qcStatus = fail.signum() == 0 ? InventoryLotQcStatus.PASS : InventoryLotQcStatus.FAIL;
                }
            }
            // AC-12: QC pass posts the voucher; it must also carry posting_at.
            Instant postingAt = v.postingAt == null ? Instant.now() : v.postingAt;
            v.postingAt = postingAt;
            if (pass.signum() > 0) {
                posting.post(tenantId, req.inspectorId(), new InventoryPostingService.PostInput(
                    v.toWarehouseId, line.binId, line.skuId, line.lotId, null, pass, line.unitCost,
                    InventoryMovementType.RECEIPT, v.voucherType, v.id, line.id,
                    postingAt, v.referenceType, v.referenceCode, v.referenceId, null,
                    "qc-pass:" + line.id));
                posting.adjustIncoming(tenantId, v.toWarehouseId, line.skuId, line.lotId, pass.negate());
            }
            line.qcStatus = inspection.result;
            v.status = InventoryVoucherStatus.POSTED;
            v.postedAt = Instant.now();
            v.postedBy = req.inspectorId();
            return enricher.voucherDto(tenantId, v);
        });
    }

    public List<VoucherLineDto> lines(UUID tenantId, UUID voucherId) {
        return tx.run(tenantId, () -> {
            List<InventoryVoucherLine> rows = lines.find(
                "tenantId = ?1 and voucherId = ?2 order by lineNo asc", tenantId, voucherId).list();
            return enricher.lineDtos(tenantId, rows);
        });
    }

    private void createBackorder(UUID tenantId, UUID actorId, InventoryVoucher parent,
                                 InventoryVoucherLine source, BigDecimal missing) {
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
        bl.backorderVoucherId = parent.id;
        lines.persist(bl);
        posting.adjustIncoming(tenantId, parent.toWarehouseId, source.skuId, null, missing);
        source.backorderVoucherId = back.id;
    }

    private Lot createLot(UUID tenantId, InventoryVoucherLine line, ReceiveLine received,
                          InventoryLotQcStatus status) {
        String lotNo = received.lotNo() == null ? "DEFAULT" : received.lotNo();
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

    private BigDecimal toBase(UUID tenantId, Sku sku, UUID uomId, BigDecimal qty) {
        if (qty == null || qty.signum() <= 0) {
            throw InventorySupport.validation("qty", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        if (uomId == null || sku.baseUomId.equals(uomId)) {
            return qty.setScale(6, RoundingMode.HALF_UP);
        }
        SkuUom uom = skuUoms.find("tenantId = ?1 and skuId = ?2 and uomId = ?3", tenantId, sku.id, uomId)
            .firstResult();
        if (uom == null) {
            throw InventorySupport.validation(InventoryResponseKey.UOM_ID.getKey(),
                InventoryErrorCode.INV_UOM_CONVERSION_MISSING, Map.of());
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
