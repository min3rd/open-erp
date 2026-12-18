package com.vn9melody.openerp.plugins.inventory.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryLotQcStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryMovementType;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateIssueRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.IssueLine;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.PickLine;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.PickRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.PickingSuggestionDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.VoucherDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.VoucherLineDto;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucher;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucherLine;
import com.vn9melody.openerp.plugins.inventory.entity.Lot;
import com.vn9melody.openerp.plugins.inventory.entity.Serial;
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.SkuUom;
import com.vn9melody.openerp.plugins.inventory.entity.StockBalance;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherLineRepository;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherRepository;
import com.vn9melody.openerp.plugins.inventory.repository.LotRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SerialRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuUomRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** AC-08/AC-09/AC-21 — outbound FEFO/FIFO/serial, negative-stock block, SoD. */
@ApplicationScoped
public class IssueService {

    @Inject InventoryTx tx;
    @Inject InventoryPermissionGuard guard;
    @Inject SodGuard sod;
    @Inject InventoryPostingService posting;
    @Inject ReservationService reservations;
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
    @Inject ObjectMapper objectMapper;
    @Inject @PersistenceUnit("pu-inventory") EntityManager em;

    private record Filter(String hql, Map<String, Object> params) {}

    private Filter issueFilter(UUID tenantId, String status, String voucherType, UUID warehouseId) {
        StringBuilder hql = new StringBuilder("tenantId = :tenantId and voucherType in :types");
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("tenantId", tenantId);
        params.put("types", List.of(InventoryVoucherType.DELIVERY_OUT, InventoryVoucherType.INTERNAL_ISSUE,
            InventoryVoucherType.SUPPLIER_RETURN, InventoryVoucherType.DISPOSAL_OUT,
            InventoryVoucherType.OTHER_OUT, InventoryVoucherType.STOCKTAKE_LOSS));
        if (status != null && !status.isBlank()) {
            hql.append(" and status = :status");
            params.put("status", InventoryVoucherStatus.valueOf(status.trim().toUpperCase()));
        }
        if (voucherType != null && !voucherType.isBlank()) {
            hql.append(" and voucherType = :voucherType");
            params.put("voucherType", InventoryVoucherType.valueOf(voucherType.trim().toUpperCase()));
        }
        if (warehouseId != null) {
            hql.append(" and fromWarehouseId = :warehouseId");
            params.put("warehouseId", warehouseId);
        }
        return new Filter(hql.toString(), params);
    }

    public List<VoucherDto> list(UUID tenantId, String status, String voucherType, UUID warehouseId,
                                 int page, int size) {
        Filter filter = issueFilter(tenantId, status, voucherType, warehouseId);
        return tx.run(tenantId, () -> {
            List<InventoryVoucher> rows = vouchers.find(filter.hql(), filter.params())
                .page(InventorySupport.page(page), InventorySupport.size(size)).list();
            return enricher.voucherDtos(tenantId, rows);
        });
    }

    public long count(UUID tenantId, String status, String voucherType, UUID warehouseId) {
        Filter filter = issueFilter(tenantId, status, voucherType, warehouseId);
        return tx.run(tenantId, () -> vouchers.count(filter.hql(), filter.params()));
    }

    public VoucherDto get(UUID tenantId, UUID id) {
        return tx.run(tenantId, () -> enricher.voucherDto(tenantId, require(tenantId, id)));
    }

    /** BUG-352 — issue lines (ordered by line_no) so UI can send real line_id to /pick. */
    public List<VoucherLineDto> lines(UUID tenantId, UUID voucherId) {
        return tx.run(tenantId, () -> {
            require(tenantId, voucherId);
            List<InventoryVoucherLine> rows = lines.find(
                "tenantId = ?1 and voucherId = ?2 order by lineNo asc", tenantId, voucherId).list();
            return enricher.lineDtos(tenantId, rows);
        });
    }

    public VoucherDto create(UUID tenantId, UUID actorId, CreateIssueRequest req) {
        return tx.run(tenantId, () -> {
            Warehouse wh = guard.requireWarehouse(tenantId,
                InventorySupport.requireUuid(req.fromWarehouseId(), "from_warehouse_id"));
            InventoryVoucherType type = InventorySupport.parseEnum(InventoryVoucherType.class,
                req.voucherType(), "voucher_type", InventoryVoucherType.DELIVERY_OUT);
            if (req.lines() == null || req.lines().isEmpty()) {
                throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            InventoryVoucher v = new InventoryVoucher();
            v.id = UUID.randomUUID();
            v.tenantId = tenantId;
            v.voucherNo = wh.outboundPrefix + "-" + v.id.toString().substring(0, 8).toUpperCase();
            v.voucherType = type;
            v.status = InventoryVoucherStatus.DRAFT;
            v.fromWarehouseId = wh.id;
            v.employeeId = req.employeeId();
            v.departmentId = req.departmentId();
            v.referenceType = req.referenceType();
            v.referenceCode = req.referenceCode();
            v.referenceId = req.referenceId();
            v.createdBy = actorId;
            v.createdAt = Instant.now();
            vouchers.persist(v);
            int lineNo = 0;
            for (IssueLine line : req.lines()) {
                Sku sku = masterData.requireSkuEntity(tenantId,
                    InventorySupport.requireUuid(line.skuId(), "sku_id"));
                InventoryVoucherLine l = new InventoryVoucherLine();
                l.id = UUID.randomUUID();
                l.tenantId = tenantId;
                l.voucherId = v.id;
                l.lineNo = ++lineNo;
                l.skuId = sku.id;
                l.uomId = line.uomId();
                l.qty = line.qty();
                l.baseQty = toBase(tenantId, sku, line.uomId(), line.qty());
                l.lotId = line.lotId();
                l.binId = line.binId();
                l.serialIds = line.serialIds() == null ? null : objectMapper.valueToTree(line.serialIds());
                lines.persist(l);
            }
            return enricher.voucherDto(tenantId, v);
        });
    }

    public List<PickingSuggestionDto> suggestions(UUID tenantId, UUID voucherId, String strategy) {
        return tx.run(tenantId, () -> {
            InventoryVoucher v = require(tenantId, voucherId);
            List<PickingSuggestionDto> out = new ArrayList<>();
            for (InventoryVoucherLine line : lines.find("tenantId = ?1 and voucherId = ?2", tenantId, v.id).list()) {
                List<StockBalance> rows = em.createQuery(
                        "select b from StockBalance b where b.tenantId = :t and b.warehouseId = :w "
                        + "and b.skuId = :s and b.onHandQty > 0", StockBalance.class)
                    .setParameter("t", tenantId).setParameter("w", v.fromWarehouseId)
                    .setParameter("s", line.skuId).getResultList();
                List<StockBalance> ordered = new ArrayList<>(rows);
                if ("FEFO".equalsIgnoreCase(String.valueOf(strategy))) {
                    ordered.sort(Comparator.comparing(this::expiry, Comparator.nullsLast(Comparator.naturalOrder())));
                } else {
                    ordered.sort(Comparator.comparing(b -> b.id == null ? "" : b.id.toString()));
                }
                for (StockBalance b : ordered) {
                    if (b.lotId == null) {
                        out.add(new PickingSuggestionDto(line.skuId, null, b.binId, null, b.availableQty,
                            null, null, null, null));
                        continue;
                    }
                    Lot lot = lots.findById(b.lotId);
                    if (lot == null || lot.qcStatus == null
                        || lot.qcStatus != InventoryLotQcStatus.PASS
                        || (lot.expiryDate != null && lot.expiryDate.isBefore(LocalDate.now()))) {
                        continue;
                    }
                    out.add(new PickingSuggestionDto(line.skuId, lot.id, b.binId, lot.expiryDate, b.availableQty,
                        null, null, null, null));
                }
            }
            // DES-UI 0.6 §14.3.1 #3: return code/name/lot/bin display fields (additive),
            // never raw UUIDs to the picking UI.
            return enricher.enrichSuggestions(tenantId, out);
        });
    }

    public VoucherDto pick(UUID tenantId, UUID id, PickRequest req) {
        return tx.run(tenantId, () -> {
            InventoryVoucher v = require(tenantId, id);
            if (v.status != InventoryVoucherStatus.DRAFT) {
                throw InventorySupport.conflict(InventoryErrorCode.ERR_VOUCHER_INVALID_STATE,
                    Map.of(InventoryResponseKey.VOUCHER_ID.getKey(), id.toString()));
            }
            for (PickLine picked : req.lines()) {
                InventoryVoucherLine line = requireLine(tenantId, picked.lineId());
                Sku sku = masterData.requireSkuEntity(tenantId, line.skuId);
                BigDecimal qty = toBase(tenantId, sku, line.uomId, picked.pickedQty());
                UUID lotId = picked.lotId() == null ? line.lotId : picked.lotId();
                if (sku.trackingMode != null && sku.trackingMode.name().equals("LOT_EXPIRY")
                    && lotId == null) {
                    List<PickingSuggestionDto> suggested = suggestions(tenantId, id, "FEFO");
                    PickingSuggestionDto best = suggested.stream()
                        .filter(s -> line.skuId.equals(s.skuId()) && s.expiryDate() != null)
                        .findFirst().orElse(null);
                    if (best == null) {
                        throw InventorySupport.unprocessable(InventoryErrorCode.INV_LOT_EXPIRED,
                            Map.of(InventoryResponseKey.SKU_ID.getKey(), sku.id.toString()));
                    }
                    lotId = best.lotId();
                }
                if (sku.trackingMode != null && sku.trackingMode.name().equals("SERIAL")) {
                    if (picked.serialIds() == null || picked.serialIds().isEmpty()) {
                        throw InventorySupport.unprocessable(InventoryErrorCode.ERR_SERIAL_NOT_IN_STOCK,
                            Map.of(InventoryResponseKey.SKU_ID.getKey(), sku.id.toString()));
                    }
                    for (UUID serialId : picked.serialIds()) {
                        Serial serial = serials.findById(serialId);
                        if (serial == null || !tenantId.equals(serial.tenantId)) {
                            throw InventorySupport.notFound(InventoryErrorCode.ERR_SERIAL_NOT_IN_STOCK,
                                Map.of(InventoryResponseKey.SERIAL_NO.getKey(), String.valueOf(serialId)));
                        }
                        if (serial.status == null || !serial.status.name().equals("IN_STOCK")) {
                            throw InventorySupport.unprocessable(InventoryErrorCode.ERR_SERIAL_NOT_IN_STOCK,
                                Map.of(InventoryResponseKey.SERIAL_NO.getKey(), serial.serialNo,
                                    "current_status", String.valueOf(serial.status)));
                        }
                        if (serial.currentWarehouseId != null
                            && !v.fromWarehouseId.equals(serial.currentWarehouseId)) {
                            throw InventorySupport.unprocessable(InventoryErrorCode.ERR_SERIAL_WRONG_WAREHOUSE,
                                Map.of(InventoryResponseKey.SERIAL_NO.getKey(), serial.serialNo,
                                    "expected_warehouse_id", v.fromWarehouseId.toString(),
                                    "actual_warehouse_id", serial.currentWarehouseId.toString()));
                        }
                    }
                    line.serialIds = objectMapper.valueToTree(picked.serialIds());
                }
                StockBalance balance = posting.lockBalance(tenantId, v.fromWarehouseId,
                    picked.binId(), line.skuId, lotId);
                BigDecimal available = balance.availableQty == null ? BigDecimal.ZERO : balance.availableQty;
                if (available.compareTo(qty) < 0) {
                    throw new ApiException(422, InventoryErrorCode.ERR_INSUFFICIENT_AVAILABLE_STOCK,
                        "Available stock is less than the requested quantity", Map.of(
                            InventoryResponseKey.SKU_ID.getKey(), sku.id.toString(),
                            InventoryResponseKey.WAREHOUSE_ID.getKey(), v.fromWarehouseId.toString(),
                            "available", available.toPlainString(), "requested", qty.toPlainString()));
                }
                line.actualQty = qty;
                line.baseQty = qty;
                line.lotId = lotId;
                line.binId = picked.binId();
            }
            v.status = InventoryVoucherStatus.READY_TO_DISPATCH;
            return enricher.voucherDto(tenantId, v);
        });
    }

    public VoucherDto post(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            InventoryVoucher v = require(tenantId, id);
            if (v.status != InventoryVoucherStatus.READY_TO_DISPATCH) {
                throw InventorySupport.conflict(InventoryErrorCode.ERR_VOUCHER_INVALID_STATE,
                    Map.of(InventoryResponseKey.VOUCHER_ID.getKey(), id.toString()));
            }
            if ((v.voucherType == InventoryVoucherType.DISPOSAL_OUT
                || v.voucherType == InventoryVoucherType.OPENING_BALANCE)
                && actorId.equals(v.createdBy)) {
                throw InventorySupport.sod(actorId, v.createdBy, actorId, "POST_" + v.voucherType.name());
            }
            posting.checkPeriod(tenantId, Instant.now());
            for (InventoryVoucherLine line : lines.find("tenantId = ?1 and voucherId = ?2", tenantId, v.id).list()) {
                if (line.actualQty == null || line.actualQty.signum() == 0) {
                    continue;
                }
                StockBalance balance = posting.lockBalance(tenantId, v.fromWarehouseId, line.binId,
                    line.skuId, line.lotId);
                BigDecimal cost = balance.avcoCost;
                posting.post(tenantId, actorId, new InventoryPostingService.PostInput(
                    v.fromWarehouseId, line.binId, line.skuId, line.lotId, null,
                    line.actualQty.negate(), cost, InventoryMovementType.ISSUE, v.voucherType, v.id, line.id,
                    Instant.now(), v.referenceType, v.referenceCode, v.referenceId, null,
                    "issue-post:" + line.id));
                if (v.referenceType != null && v.referenceType.contains("RESERVATION")) {
                    reservations.consume(tenantId, v.referenceId, line.actualQty);
                }
                if (line.serialIds != null) {
                    markSerials(tenantId, line, v.id, "ISSUED");
                }
            }
            v.status = InventoryVoucherStatus.POSTED;
            v.postingAt = Instant.now();
            v.postedAt = v.postingAt;
            v.postedBy = actorId;
            return enricher.voucherDto(tenantId, v);
        });
    }

    private void markSerials(UUID tenantId, InventoryVoucherLine line, UUID voucherId, String status) {
        try {
            List<UUID> ids = objectMapper.readerForListOf(UUID.class).readValue(line.serialIds);
            for (UUID id : ids) {
                Serial serial = serials.findById(id);
                if (serial != null && tenantId.equals(serial.tenantId)) {
                    serial.status = com.vn9melody.openerp.plugins.inventory.api.InventorySerialStatus
                        .valueOf(status);
                    serial.voucherId = voucherId;
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Serial payload is malformed", e);
        }
    }

    private LocalDate expiry(StockBalance b) {
        if (b.lotId == null) {
            return null;
        }
        Lot lot = lots.findById(b.lotId);
        return lot == null ? null : lot.expiryDate;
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
