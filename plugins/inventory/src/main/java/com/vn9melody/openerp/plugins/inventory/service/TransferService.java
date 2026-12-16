package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugins.inventory.api.InventoryDiscrepancyResolution;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryMovementType;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateTransferRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.DispatchRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ReceiveTransferLine;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ReceiveTransferRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ResolveDiscrepancyRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.TransferLine;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.VoucherDto;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucher;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucherLine;
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.StockBalance;
import com.vn9melody.openerp.plugins.inventory.entity.TransferDiscrepancy;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherLineRepository;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherRepository;
import com.vn9melody.openerp.plugins.inventory.repository.TransferDiscrepancyRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** AC-10 — one-step bin transfer and two-step in-transit transfer with conservation. */
@ApplicationScoped
public class TransferService {

    @Inject InventoryTx tx;
    @Inject InventoryPermissionGuard guard;
    @Inject SodGuard sod;
    @Inject InventoryPostingService posting;
    @Inject InventoryOutboxPublisher outbox;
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
    TransferDiscrepancyRepository discrepancies;

    private record Filter(String hql, Map<String, Object> params) {}

    private Filter transferFilter(UUID tenantId, String direction, String status) {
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
            params.put("status", InventoryVoucherStatus.valueOf(status.trim().toUpperCase()));
        }
        return new Filter(hql.toString(), params);
    }

    public List<VoucherDto> list(UUID tenantId, String direction, String status, int page, int size) {
        Filter filter = transferFilter(tenantId, direction, status);
        return tx.run(tenantId, () -> {
            List<InventoryVoucher> rows = vouchers.find(filter.hql(), filter.params())
                .page(InventorySupport.page(page), InventorySupport.size(size)).list();
            return enricher.voucherDtos(tenantId, rows);
        });
    }

    public long count(UUID tenantId, String direction, String status) {
        Filter filter = transferFilter(tenantId, direction, status);
        return tx.run(tenantId, () -> vouchers.count(filter.hql(), filter.params()));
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
            if (req.lines() == null || req.lines().isEmpty()) {
                throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            InventoryVoucher v = new InventoryVoucher();
            v.id = UUID.randomUUID();
            v.tenantId = tenantId;
            v.voucherNo = from.transferPrefix + "-" + v.id.toString().substring(0, 8).toUpperCase();
            v.voucherType = InventoryVoucherType.TRANSFER_OUT;
            v.status = InventoryVoucherStatus.READY_TO_DISPATCH;
            v.fromWarehouseId = from.id;
            v.toWarehouseId = to.id;
            v.createdBy = actorId;
            v.createdAt = Instant.now();
            vouchers.persist(v);
            int lineNo = 0;
            for (TransferLine line : req.lines()) {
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
                l.baseQty = line.qty().setScale(6, java.math.RoundingMode.HALF_UP);
                l.lotId = line.lotId();
                l.expectedQty = l.baseQty;
                lines.persist(l);
            }
            return enricher.voucherDto(tenantId, v);
        });
    }

    public VoucherDto dispatch(UUID tenantId, UUID actorId, UUID id, DispatchRequest req) {
        return tx.run(tenantId, () -> {
            InventoryVoucher v = require(tenantId, id);
            if (v.status != InventoryVoucherStatus.READY_TO_DISPATCH) {
                throw InventorySupport.conflict(InventoryErrorCode.ERR_VOUCHER_INVALID_STATE,
                    Map.of(InventoryResponseKey.VOUCHER_ID.getKey(), id.toString()));
            }
            for (InventoryVoucherLine line : lines.find("tenantId = ?1 and voucherId = ?2", tenantId, v.id).list()) {
                StockBalance source = posting.lockBalance(tenantId, v.fromWarehouseId, line.binId,
                    line.skuId, line.lotId);
                if (nz(source.availableQty).compareTo(line.baseQty) < 0) {
                    throw new com.vn9melody.openerp.plugin.sdk.api.ApiException(422,
                        InventoryErrorCode.ERR_INSUFFICIENT_AVAILABLE_STOCK,
                        "Available stock is less than the dispatched quantity", Map.of(
                            InventoryResponseKey.SKU_ID.getKey(), line.skuId.toString(),
                            "available", nz(source.availableQty).toPlainString(),
                            "requested", line.baseQty.toPlainString()));
                }
                posting.post(tenantId, actorId, new InventoryPostingService.PostInput(
                    v.fromWarehouseId, line.binId, line.skuId, line.lotId, null,
                    line.baseQty.negate(), source.avcoCost, InventoryMovementType.TRANSFER_OUT,
                    v.voucherType, v.id, line.id, Instant.now(), "TRANSFER", v.voucherNo, v.id, null,
                    "transfer-dispatch:" + line.id));
                posting.adjustInTransit(tenantId, v.toWarehouseId, line.skuId, line.lotId, line.baseQty);
                line.receivedQty = BigDecimal.ZERO;
            }
            v.status = InventoryVoucherStatus.IN_TRANSIT;
            outbox.publish(tenantId, InventoryOutboxPublisher.TRANSFER_IN_TRANSIT, "VOUCHER", v.id,
                "transfer-in-transit:" + v.id,
                InventoryOutboxPublisher.payload(tenantId, v.toWarehouseId, null));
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
            List<ReceiveTransferLine> effective = req.lines();
            if (effective == null || effective.isEmpty()) {
                // Empty payload means "receive everything dispatched in full".
                effective = lines.find("tenantId = ?1 and voucherId = ?2", tenantId, v.id).list().stream()
                    .map(l -> new ReceiveTransferLine(l.id, l.baseQty, BigDecimal.ZERO, null))
                    .toList();
            }
            for (ReceiveTransferLine received : effective) {
                InventoryVoucherLine line = requireLine(tenantId, received.lineId());
                BigDecimal dispatched = line.baseQty;
                BigDecimal got = received.receivedQty() == null ? BigDecimal.ZERO : received.receivedQty();
                BigDecimal damaged = received.damagedQty() == null ? BigDecimal.ZERO : received.damagedQty();
                BigDecimal gap = dispatched.subtract(got).setScale(6, java.math.RoundingMode.HALF_UP);
                posting.adjustInTransit(tenantId, v.toWarehouseId, line.skuId, line.lotId, dispatched.negate());
                if (got.signum() > 0) {
                    StockBalance target = posting.lockBalance(tenantId, v.toWarehouseId, null,
                        line.skuId, line.lotId);
                    posting.post(tenantId, actorId, new InventoryPostingService.PostInput(
                        v.toWarehouseId, null, line.skuId, line.lotId, null, got, target.avcoCost,
                        InventoryMovementType.TRANSFER_IN, InventoryVoucherType.TRANSFER_IN, v.id, line.id,
                        Instant.now(), "TRANSFER", v.voucherNo, v.id, null,
                        "transfer-receive:" + line.id));
                }
                line.receivedQty = got;
                if (gap.signum() != 0) {
                    TransferDiscrepancy disc = new TransferDiscrepancy();
                    disc.id = UUID.randomUUID();
                    disc.tenantId = tenantId;
                    disc.voucherId = v.id;
                    disc.lineId = line.id;
                    disc.dispatchedQty = dispatched;
                    disc.receivedQty = got;
                    disc.damagedQty = damaged;
                    disc.discrepancyQty = gap;
                    disc.reasonCode = received.reasonCode();
                    disc.resolutionStatus = InventoryDiscrepancyResolution.OPEN;
                    discrepancies.persist(disc);
                    v.status = InventoryVoucherStatus.RECEIVED_WITH_DISCREPANCY;
                }
            }
            if (v.status != InventoryVoucherStatus.RECEIVED_WITH_DISCREPANCY) {
                v.status = InventoryVoucherStatus.POSTED;
                v.postedAt = Instant.now();
                v.postedBy = actorId;
            }
            return enricher.voucherDto(tenantId, v);
        });
    }

    public VoucherDto resolveDiscrepancy(UUID tenantId, UUID actorId, UUID id,
                                         ResolveDiscrepancyRequest req) {
        return tx.run(tenantId, () -> {
            InventoryVoucher v = require(tenantId, id);
            InventoryVoucherLine line = requireLine(tenantId, req.lineId());
            TransferDiscrepancy disc = discrepancies.find("tenantId = ?1 and voucherId = ?2 and lineId = ?3",
                tenantId, v.id, line.id).firstResult();
            if (disc == null) {
                throw InventorySupport.notFound(InventoryErrorCode.INV_DISCREPANCY_REQUIRED,
                    Map.of(InventoryResponseKey.LINE_ID.getKey(), line.id.toString()));
            }
            sod.requireDistinct(v.createdBy, actorId, actorId, "RESOLVE_DISCREPANCY");
            if (req.resolution() == null || req.resolution().isBlank()) {
                throw InventorySupport.validation("resolution", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            disc.resolutionStatus = InventoryDiscrepancyResolution.valueOf(req.resolution().toUpperCase());
            disc.resolvedBy = actorId;
            disc.resolvedAt = Instant.now();
            StockBalance target = posting.lockBalance(tenantId, v.toWarehouseId, null, line.skuId, line.lotId);
            if (nz(target.inTransitQty).signum() != 0) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_TRANSIT_NOT_ZERO,
                    Map.of(InventoryResponseKey.IN_TRANSIT_QTY.getKey(), target.inTransitQty.toPlainString()));
            }
            v.status = InventoryVoucherStatus.POSTED;
            v.postedAt = Instant.now();
            v.postedBy = actorId;
            return enricher.voucherDto(tenantId, v);
        });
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

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
