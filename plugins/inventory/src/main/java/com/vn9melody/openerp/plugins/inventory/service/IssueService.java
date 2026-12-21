package com.vn9melody.openerp.plugins.inventory.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAuditEvent;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryLotQcStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryMovementType;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySerialStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.api.InventoryTrackingMode;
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
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseBin;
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
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** AC-08/AC-09/AC-10/AC-21 — outbound FEFO/FIFO/serial, negative-stock block, SoD. */
@ApplicationScoped
public class IssueService {

    private static final Set<InventoryVoucherType> OUT_TYPES = Set.of(
        InventoryVoucherType.DELIVERY_OUT, InventoryVoucherType.INTERNAL_ISSUE,
        InventoryVoucherType.SUPPLIER_RETURN, InventoryVoucherType.DISPOSAL_OUT,
        InventoryVoucherType.OTHER_OUT);

    @Inject InventoryTx tx;
    @Inject InventoryPermissionGuard guard;
    @Inject SodGuard sod;
    @Inject InventoryPostingService posting;
    @Inject ReservationService reservations;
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
            params.put("status", InventoryVoucherStatus.valueOf(status.trim().toUpperCase(Locale.ROOT)));
        }
        if (voucherType != null && !voucherType.isBlank()) {
            hql.append(" and voucherType = :voucherType");
            params.put("voucherType", InventoryVoucherType.valueOf(voucherType.trim().toUpperCase(Locale.ROOT)));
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
            InventoryVoucherType type = parseOutType(req.voucherType());
            if (req.lines() == null || req.lines().isEmpty()) {
                throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            InventoryVoucher v = new InventoryVoucher();
            v.id = UUID.randomUUID();
            v.tenantId = tenantId;
            v.voucherNo = wh.outboundPrefix + "-" + v.id.toString().substring(0, 8).toUpperCase(Locale.ROOT);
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
            int index = 0;
            for (IssueLine line : req.lines()) {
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
                WarehouseBin bin = null;
                if (line.binId() != null) {
                    bin = guard.validateBin(tenantId, wh.id, line.binId(), "lines[" + index + "].bin_id");
                }
                InventoryVoucherLine l = new InventoryVoucherLine();
                l.id = UUID.randomUUID();
                l.tenantId = tenantId;
                l.voucherId = v.id;
                l.lineNo = ++lineNo;
                l.skuId = sku.id;
                l.uomId = line.uomId() == null ? sku.baseUomId : line.uomId();
                l.qty = line.qty();
                l.baseQty = base;
                l.lotId = line.lotId();
                l.binId = bin == null ? null : bin.id;
                l.serialIds = line.serialIds() == null ? null : objectMapper.valueToTree(line.serialIds());
                lines.persist(l);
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

    private static InventoryVoucherType parseOutType(String raw) {
        InventoryVoucherType type;
        if (raw == null || raw.isBlank()) {
            type = InventoryVoucherType.DELIVERY_OUT;
        } else {
            try {
                type = InventoryVoucherType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw InventorySupport.validation("voucher_type", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
        }
        if (!OUT_TYPES.contains(type)) {
            throw InventorySupport.validation("voucher_type", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        return type;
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
                            null, null, null, null, null));
                        continue;
                    }
                    Lot lot = lots.findById(b.lotId);
                    if (lot == null || lot.qcStatus == null
                        || lot.qcStatus != InventoryLotQcStatus.PASS
                        || (lot.expiryDate != null && lot.expiryDate.isBefore(LocalDate.now()))) {
                        continue;
                    }
                    out.add(new PickingSuggestionDto(line.skuId, lot.id, b.binId, lot.expiryDate, b.availableQty,
                        null, null, null, null, null));
                }
            }
            return enricher.enrichSuggestions(tenantId, out);
        });
    }

    public VoucherDto pick(UUID tenantId, UUID id, PickRequest req) {
        return tx.run(tenantId, () -> {
            InventoryVoucher v = require(tenantId, id);
            if (v.status != InventoryVoucherStatus.DRAFT) {
                throw InventorySupport.conflict(InventoryErrorCode.ERR_VOUCHER_INVALID_STATE,
                    Map.of(InventoryResponseKey.VOUCHER_ID.getKey(), id.toString(),
                        InventoryResponseKey.CURRENT_STATUS.getKey(), v.status.name()));
            }
            if (req == null || req.lines() == null || req.lines().isEmpty()) {
                throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            Warehouse fromWarehouse = guard.requireWarehouse(tenantId, v.fromWarehouseId);
            for (PickLine picked : req.lines()) {
                if (picked == null || picked.lineId() == null) {
                    throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
                }
                InventoryVoucherLine line = requireLine(tenantId, picked.lineId());
                if (!v.id.equals(line.voucherId)) {
                    throw InventorySupport.notFound(InventoryErrorCode.INV_VOUCHER_LINE_NOT_FOUND,
                        Map.of(InventoryResponseKey.LINE_ID.getKey(), picked.lineId().toString()));
                }
                String lineField = "lines[" + line.id + "]";
                Sku sku = masterData.requireSkuEntity(tenantId, line.skuId);
                if (picked.pickedQty() == null || picked.pickedQty().signum() <= 0) {
                    throw InventorySupport.validation(lineField + ".picked_qty",
                        InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
                }
                BigDecimal qty = toBase(tenantId, sku, line.uomId, picked.pickedQty(),
                    lineField + ".picked_qty", lineField + ".uom_id");
                UUID lotId = picked.lotId() == null ? line.lotId : picked.lotId();
                if (sku.trackingMode == InventoryTrackingMode.LOT_EXPIRY && lotId == null) {
                    List<PickingSuggestionDto> suggested = suggestionsInternal(tenantId, id, "FEFO");
                    PickingSuggestionDto best = suggested.stream()
                        .filter(s -> line.skuId.equals(s.skuId()) && s.expiryDate() != null)
                        .findFirst().orElse(null);
                    if (best == null || best.lotId() == null) {
                        throw InventorySupport.unprocessable(InventoryErrorCode.INV_LOT_EXPIRED,
                            Map.of(InventoryResponseKey.SKU_ID.getKey(), sku.id.toString()));
                    }
                    lotId = best.lotId();
                }
                if (lotId != null) {
                    Lot lot = lots.findById(lotId);
                    if (lot == null || !tenantId.equals(lot.tenantId)) {
                        throw InventorySupport.notFound(InventoryErrorCode.INV_LOT_NOT_FOUND,
                            Map.of(InventoryResponseKey.LOT_ID.getKey(), lotId.toString()));
                    }
                    if (lot.qcStatus != InventoryLotQcStatus.PASS) {
                        Map<String, Object> params = new LinkedHashMap<>();
                        params.put(InventoryResponseKey.LOT_ID.getKey(), lot.id.toString());
                        params.put(InventoryResponseKey.QC_STATUS.getKey(),
                            lot.qcStatus == null ? "" : lot.qcStatus.name());
                        params.put(InventoryResponseKey.SKU_ID.getKey(), sku.id.toString());
                        throw InventorySupport.unprocessable(InventoryErrorCode.INV_LOT_BLOCKED, params);
                    }
                    if (lot.expiryDate != null && lot.expiryDate.isBefore(LocalDate.now())) {
                        Map<String, Object> params = new LinkedHashMap<>();
                        params.put(InventoryResponseKey.LOT_ID.getKey(), lot.id.toString());
                        params.put(InventoryResponseKey.EXPIRY_DATE.getKey(), lot.expiryDate.toString());
                        params.put(InventoryResponseKey.SKU_ID.getKey(), sku.id.toString());
                        throw InventorySupport.unprocessable(InventoryErrorCode.INV_LOT_EXPIRED, params);
                    }
                }
                UUID requestedBin = picked.binId() != null ? picked.binId() : line.binId;
                WarehouseBin bin = guard.resolveBin(tenantId, fromWarehouse, requestedBin, lineField + ".bin_id");
                UUID binId = bin == null ? null : bin.id;
                if (sku.trackingMode == InventoryTrackingMode.SERIAL) {
                    List<UUID> serialIds = picked.serialIds() != null ? picked.serialIds()
                        : InventorySupport.uuidList(line.serialIds);
                    if (serialIds.isEmpty()) {
                        throw InventorySupport.unprocessable(InventoryErrorCode.ERR_SERIAL_NOT_IN_STOCK,
                            Map.of(InventoryResponseKey.SKU_ID.getKey(), sku.id.toString()));
                    }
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
                                    InventoryResponseKey.EXPECTED_WAREHOUSE_ID.getKey(), v.fromWarehouseId.toString(),
                                    InventoryResponseKey.ACTUAL_WAREHOUSE_ID.getKey(),
                                    serial.currentWarehouseId.toString()));
                        }
                    }
                    line.serialIds = objectMapper.valueToTree(serialIds);
                }
                StockBalance balance = posting.lockBalance(tenantId, v.fromWarehouseId,
                    binId, line.skuId, lotId);
                BigDecimal available = balance.availableQty == null ? BigDecimal.ZERO : balance.availableQty;
                if (available.compareTo(qty) < 0) {
                    Map<String, Object> params = new LinkedHashMap<>();
                    params.put(InventoryResponseKey.SKU_ID.getKey(), sku.id.toString());
                    params.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), v.fromWarehouseId.toString());
                    params.put(InventoryResponseKey.AVAILABLE.getKey(), available.toPlainString());
                    params.put(InventoryResponseKey.REQUESTED.getKey(), qty.toPlainString());
                    if (lotId != null) {
                        params.put(InventoryResponseKey.LOT_ID.getKey(), lotId.toString());
                    }
                    throw new ApiException(422, InventoryErrorCode.ERR_INSUFFICIENT_AVAILABLE_STOCK,
                        "Available stock is less than the requested quantity", params,
                        List.of(new ApiFieldError(lineField + ".picked_qty",
                            InventoryErrorCode.ERR_INSUFFICIENT_AVAILABLE_STOCK, params)));
                }
                line.actualQty = qty;
                line.baseQty = qty;
                line.lotId = lotId;
                line.binId = binId;
            }
            v.status = InventoryVoucherStatus.READY_TO_DISPATCH;
            return enricher.voucherDto(tenantId, v);
        });
    }

    private List<PickingSuggestionDto> suggestionsInternal(UUID tenantId, UUID voucherId, String strategy) {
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
                        null, null, null, null, null));
                    continue;
                }
                Lot lot = lots.findById(b.lotId);
                if (lot == null || lot.qcStatus == null
                    || lot.qcStatus != InventoryLotQcStatus.PASS
                    || (lot.expiryDate != null && lot.expiryDate.isBefore(LocalDate.now()))) {
                    continue;
                }
                out.add(new PickingSuggestionDto(line.skuId, lot.id, b.binId, lot.expiryDate, b.availableQty,
                    null, null, null, null, null));
            }
        }
        return enricher.enrichSuggestions(tenantId, out);
    }

    public VoucherDto post(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            InventoryVoucher v = require(tenantId, id);
            if (v.status != InventoryVoucherStatus.READY_TO_DISPATCH) {
                throw InventorySupport.conflict(InventoryErrorCode.ERR_VOUCHER_INVALID_STATE,
                    Map.of(InventoryResponseKey.VOUCHER_ID.getKey(), id.toString(),
                        InventoryResponseKey.CURRENT_STATUS.getKey(), v.status.name()));
            }
            if ((v.voucherType == InventoryVoucherType.DISPOSAL_OUT
                || v.voucherType == InventoryVoucherType.OPENING_BALANCE)
                && actorId.equals(v.createdBy)) {
                throw InventorySupport.sod(actorId, v.createdBy, actorId, "POST_" + v.voucherType.name());
            }
            Instant now = Instant.now();
            posting.checkPeriod(tenantId, now);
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
                    now, v.referenceType, v.referenceCode, v.referenceId, null,
                    "issue-post:" + line.id));
                if (v.referenceType != null && v.referenceType.contains("RESERVATION")) {
                    reservations.consume(tenantId, v.referenceId, line.actualQty);
                }
                if (line.serialIds != null) {
                    markSerials(tenantId, line, v.id, InventorySerialStatus.ISSUED);
                }
            }
            v.status = InventoryVoucherStatus.POSTED;
            v.postingAt = now;
            v.postedAt = now;
            v.postedBy = actorId;
            Map<String, Object> before = new LinkedHashMap<>();
            before.put(InventoryResponseKey.STATUS.getKey(), InventoryVoucherStatus.READY_TO_DISPATCH.name());
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.STATUS.getKey(), InventoryVoucherStatus.POSTED.name());
            after.put(InventoryResponseKey.POSTED_BY.getKey(), actorId.toString());
            after.put(InventoryResponseKey.POSTING_AT.getKey(), now.toString());
            audit.record(tenantId, actorId, "VOUCHER", v.id, InventoryAuditEvent.POST,
                before, after, null);
            return enricher.voucherDto(tenantId, v);
        });
    }

    private void markSerials(UUID tenantId, InventoryVoucherLine line, UUID voucherId,
                             InventorySerialStatus status) {
        for (UUID id : InventorySupport.uuidList(line.serialIds)) {
            Serial serial = serials.findById(id);
            if (serial != null && tenantId.equals(serial.tenantId)) {
                serial.status = status;
                serial.voucherId = voucherId;
            }
        }
    }

    private LocalDate expiry(StockBalance b) {
        if (b.lotId == null) {
            return null;
        }
        Lot lot = lots.findById(b.lotId);
        return lot == null ? null : lot.expiryDate;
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
