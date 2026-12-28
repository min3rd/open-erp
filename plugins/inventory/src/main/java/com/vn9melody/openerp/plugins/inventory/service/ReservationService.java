package com.vn9melody.openerp.plugins.inventory.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAuditEvent;
import com.vn9melody.openerp.plugins.inventory.api.InventoryBinMode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationApi;
import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.api.InventoryTrackingMode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CancelRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateReservationLine;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateReservationRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ReleaseRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.ReservationDto;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryAuditLog;
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.SkuUom;
import com.vn9melody.openerp.plugins.inventory.entity.StockBalance;
import com.vn9melody.openerp.plugins.inventory.entity.StockReservation;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryAuditLogRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuUomRepository;
import com.vn9melody.openerp.plugins.inventory.repository.StockReservationRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Status;
import jakarta.transaction.Synchronization;
import jakarta.transaction.TransactionSynchronizationRegistry;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * AC-06/AC-07 — reservation with ordered pessimistic locks, Redis fast lock and
 * idempotency. Available = on_hand - reserved is the only allocation decision.
 */
@ApplicationScoped
public class ReservationService {

    @Inject InventoryTx tx;
    @Inject InventoryPermissionGuard guard;
    @Inject InventoryPostingService posting;
    @Inject InventoryLockService locks;
    @Inject InventoryOutboxPublisher outbox;
    @Inject InventoryInProcessSupport support;
    @Inject TransactionSynchronizationRegistry txSync;
    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryAuditLogRepository auditLogs;
    @Inject
    @PersistenceUnit("pu-inventory")
    StockReservationRepository reservations;
    @Inject
    @PersistenceUnit("pu-inventory")
    SkuRepository skus;
    @Inject
    @PersistenceUnit("pu-inventory")
    SkuUomRepository skuUoms;

    public ReservationDto create(UUID tenantId, UUID actorId, CreateReservationRequest req) {
        UUID warehouseId = InventorySupport.requireUuid(req.warehouseId(), "warehouse_id");
        if (req.lines() == null || req.lines().isEmpty()) {
            throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        String idem = req.idempotencyKey();
        List<InventoryLockService.LockHandle> handles = new ArrayList<>();
        try {
            // Fixed lock order (SKU UUID) prevents deadlocks across multi-line requests.
            req.lines().stream().map(CreateReservationLine::skuId).filter(java.util.Objects::nonNull)
                .distinct().sorted(Comparator.comparing(UUID::toString))
                .forEach(skuId -> handles.add(locks.acquire(tenantId, warehouseId, skuId)));
            return tx.run(tenantId, () -> {
                if (idem != null) {
                    StockReservation prior = reservations.find("tenantId = ?1 and idempotencyKey = ?2", tenantId, idem)
                        .firstResult();
                    if (prior != null) {
                        return toDto(prior);
                    }
                }
                guard.requireWarehouseScope(tenantId, warehouseId);
                for (CreateReservationLine line : req.lines()) {
                    UUID skuId = InventorySupport.requireUuid(line.skuId(), "sku_id");
                    BigDecimal qty = InventorySupport.requirePositive(line.qty(), "qty");
                    Sku sku = skus.findById(skuId);
                    if (sku == null || !tenantId.equals(sku.tenantId)) {
                        throw InventorySupport.notFound(InventoryErrorCode.INV_SKU_NOT_FOUND,
                            Map.of(InventoryResponseKey.SKU_ID.getKey(), skuId.toString()));
                    }
                    if (sku.trackingMode == InventoryTrackingMode.SERIAL) {
                        throw InventorySupport.unprocessable(InventoryErrorCode.INV_SERIAL_RESERVE_BLOCKED,
                            Map.of(InventoryResponseKey.SKU_ID.getKey(), skuId.toString()));
                    }
                    BigDecimal baseQty = toBase(tenantId, sku, line.uomId(), qty);
                    StockBalance balance = posting.lockBalance(tenantId, warehouseId, null, skuId, line.lotId());
                    BigDecimal available = balance.availableQty == null ? BigDecimal.ZERO : balance.availableQty;
                    if (available.compareTo(baseQty) < 0) {
                        throw new ApiException(422, InventoryErrorCode.ERR_INSUFFICIENT_AVAILABLE_STOCK,
                            "Available stock is less than the requested quantity", Map.of(
                                InventoryResponseKey.SKU_ID.getKey(), skuId.toString(),
                                InventoryResponseKey.WAREHOUSE_ID.getKey(), warehouseId.toString(),
                                "available", available.toPlainString(),
                                "requested", baseQty.toPlainString()));
                    }
                }
                StockReservation reservation = new StockReservation();
                reservation.id = UUID.randomUUID();
                reservation.tenantId = tenantId;
                reservation.reservationNo = "RES-" + reservation.id.toString().substring(0, 8).toUpperCase();
                reservation.warehouseId = warehouseId;
                reservation.skuId = req.lines().get(0).skuId();
                reservation.lotId = req.lines().get(0).lotId();
                reservation.qtyRequested = req.lines().stream()
                    .map(l -> toBase(tenantId, skus.findById(l.skuId()), l.uomId(), l.qty()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
                reservation.qtyReleased = BigDecimal.ZERO;
                reservation.qtyConsumed = BigDecimal.ZERO;
                reservation.referenceType = req.referenceType() == null ? "MANUAL" : req.referenceType();
                reservation.referenceCode = req.referenceCode();
                reservation.referenceId = req.referenceId();
                reservation.holdExpiresAt = req.holdExpiresAt();
                reservation.status = InventoryReservationStatus.ACTIVE;
                reservation.idempotencyKey = idem;
                reservation.createdBy = actorId;
                reservation.createdAt = java.time.Instant.now();
                reservations.persist(reservation);
                for (CreateReservationLine line : req.lines()) {
                    posting.adjustReservedOnly(tenantId, warehouseId, line.skuId(), line.lotId(),
                        toBase(tenantId, skus.findById(line.skuId()), line.uomId(), line.qty()));
                }
                outbox.publish(tenantId, InventoryOutboxPublisher.RESERVATION_CREATED, "RESERVATION",
                    reservation.id, "reservation-created:" + reservation.id,
                    InventoryOutboxPublisher.payload(tenantId, warehouseId, reservation.skuId));
                return toDto(reservation);
            });
        } finally {
            for (int i = handles.size() - 1; i >= 0; i--) {
                locks.release(handles.get(i));
            }
        }
    }

    public ReservationDto release(UUID tenantId, UUID actorId, UUID id, ReleaseRequest req) {
        return tx.run(tenantId, () -> {
            StockReservation res = require(tenantId, id);
            if (res.status == InventoryReservationStatus.CONSUMED
                || res.status == InventoryReservationStatus.RELEASED) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_RESERVATION_ALREADY_CONSUMED,
                    Map.of(InventoryResponseKey.RESERVATION_ID.getKey(), id.toString()));
            }
            BigDecimal qty = req.qty() == null
                ? res.qtyRequested.subtract(res.qtyReleased).subtract(res.qtyConsumed)
                : InventorySupport.requirePositive(req.qty(), "qty");
            if (qty.compareTo(res.qtyRequested.subtract(res.qtyReleased).subtract(res.qtyConsumed)) > 0) {
                throw InventorySupport.unprocessable(InventoryErrorCode.ERR_INSUFFICIENT_AVAILABLE_STOCK,
                    Map.of(InventoryResponseKey.RESERVATION_ID.getKey(), id.toString()));
            }
            releaseAllocatedQty(tenantId, actorId, res, qty, res.id,
                com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType.OTHER_OUT,
                "reservation-release:" + res.id + ":" + req.qty(), "reservation-release", true);
            res.qtyReleased = res.qtyReleased.add(qty);
            res.status = res.qtyReleased.add(res.qtyConsumed).compareTo(res.qtyRequested) >= 0
                ? InventoryReservationStatus.RELEASED : InventoryReservationStatus.PARTIAL;
            outbox.publish(tenantId, InventoryOutboxPublisher.RESERVATION_RELEASED, "RESERVATION", res.id,
                "reservation-released:" + res.id + ":" + req.qty(),
                InventoryOutboxPublisher.payload(tenantId, res.warehouseId, res.skuId));
            return toDto(res);
        });
    }

    public ReservationDto cancel(UUID tenantId, UUID actorId, UUID id, CancelRequest req) {
        return tx.run(tenantId, () -> {
            StockReservation res = require(tenantId, id);
            if (res.status == InventoryReservationStatus.CONSUMED) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_RESERVATION_ALREADY_CONSUMED,
                    Map.of(InventoryResponseKey.RESERVATION_ID.getKey(), id.toString()));
            }
            BigDecimal remaining = res.qtyRequested.subtract(res.qtyReleased).subtract(res.qtyConsumed);
            if (remaining.signum() > 0) {
                releaseAllocatedQty(tenantId, actorId, res, remaining, res.id,
                    com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType.OTHER_OUT,
                    "reservation-cancel:" + res.id, "reservation-release", true);
                res.qtyReleased = res.qtyReleased.add(remaining);
            }
            res.status = InventoryReservationStatus.RELEASED;
            outbox.publish(tenantId, InventoryOutboxPublisher.RESERVATION_RELEASED, "RESERVATION", res.id,
                "reservation-cancel:" + res.id,
                InventoryOutboxPublisher.payload(tenantId, res.warehouseId, res.skuId));
            return toDto(res);
        });
    }

    public List<ReservationDto> list(UUID tenantId, String status, String referenceType,
                                     UUID referenceId, UUID warehouseId, int page, int size) {
        return tx.run(tenantId, () -> reservations.find(
                "tenantId = ?1 and (?2 is null or status = ?2) and (?3 is null or referenceType = ?3) "
                + "and (?4 is null or referenceId = ?4) and (?5 is null or warehouseId = ?5)",
                tenantId, status == null ? null : InventoryReservationStatus.valueOf(status.toUpperCase()),
                referenceType, referenceId, warehouseId)
            .page(InventorySupport.page(page), InventorySupport.size(size)).list().stream()
            .map(ReservationService::toDto).toList());
    }

    public long count(UUID tenantId, String status, String referenceType,
                      UUID referenceId, UUID warehouseId) {
        return tx.run(tenantId, () -> reservations.count(
            "tenantId = ?1 and (?2 is null or status = ?2) and (?3 is null or referenceType = ?3) "
            + "and (?4 is null or referenceId = ?4) and (?5 is null or warehouseId = ?5)",
            tenantId, status == null ? null : InventoryReservationStatus.valueOf(status.toUpperCase()),
            referenceType, referenceId, warehouseId));
    }

    public ReservationDto get(UUID tenantId, UUID id) {
        return tx.run(tenantId, () -> toDto(require(tenantId, id)));
    }

    /** Scheduler hook: expire active holds past hold_expires_at (single leader outside). */
    public int releaseExpired(UUID tenantId) {
        return tx.run(tenantId, () -> {
            List<StockReservation> due = reservations.find(
                "tenantId = ?1 and status = ?2 and holdExpiresAt < ?3", tenantId,
                InventoryReservationStatus.ACTIVE, java.time.Instant.now()).list();
            for (StockReservation res : due) {
                BigDecimal remaining = res.qtyRequested.subtract(res.qtyReleased).subtract(res.qtyConsumed);
                if (remaining.signum() > 0) {
                    releaseAllocatedQty(tenantId, null, res, remaining, res.id,
                        InventoryVoucherType.OTHER_OUT, null, null, false);
                }
                res.qtyReleased = res.qtyReleased.add(remaining);
                res.status = InventoryReservationStatus.EXPIRED;
            }
            return due.size();
        });
    }

    /** Consume part of a reservation when an issue is posted. */
    public void consume(UUID tenantId, UUID reservationId, BigDecimal baseQty) {
        if (reservationId == null) {
            return;
        }
        StockReservation res = reservations.findById(reservationId);
        if (res == null || !tenantId.equals(res.tenantId)) {
            throw InventorySupport.notFound(InventoryErrorCode.INV_RESERVATION_NOT_FOUND,
                Map.of(InventoryResponseKey.RESERVATION_ID.getKey(), String.valueOf(reservationId)));
        }
        BigDecimal consumed = res.qtyConsumed.add(baseQty);
        if (consumed.compareTo(res.qtyRequested) > 0) {
            throw InventorySupport.conflict(InventoryErrorCode.INV_RESERVATION_ALREADY_CONSUMED,
                Map.of(InventoryResponseKey.RESERVATION_ID.getKey(), reservationId.toString()));
        }
        if (baseQty != null && baseQty.signum() > 0 && parseAllocations(res) != null) {
            consumeAllocations(tenantId, res, baseQty);
        }
        res.qtyConsumed = consumed;
        res.status = consumed.compareTo(res.qtyRequested) >= 0
            ? InventoryReservationStatus.CONSUMED : InventoryReservationStatus.PARTIAL;
    }

    // ------------------------------------------------------------------
    // Sprint 14 / ADR-S14-002 §2.2 — in-process contract (caller JTA tx)
    // ------------------------------------------------------------------

    /**
     * Reserves stock for each request line inside the caller's existing JTA
     * transaction (MANDATORY — never opens a new transaction). One
     * {@code stock_reservations} row is created per line so a later release can
     * address each line precisely; insufficient stock fails with 422
     * {@code ERR_INSUFFICIENT_AVAILABLE_STOCK} and rolls back the caller's
     * transaction.
     */
    @Transactional(TxType.MANDATORY)
    public InventoryReservationApi.ReservationResult reserveInCurrentTransaction(
            UUID tenantId, UUID actorId, InventoryReservationApi.ReserveRequest request) {
        if (request == null) {
            throw InventorySupport.validation("request", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        if (request.lines() == null || request.lines().isEmpty()) {
            throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        if (request.idempotencyKey() == null || request.idempotencyKey().isBlank()) {
            throw InventorySupport.validation("idempotency_key",
                InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        String idem = request.idempotencyKey().trim();
        String referenceType = request.referenceType() == null || request.referenceType().isBlank()
            ? "MANUAL" : request.referenceType().trim();
        String prefix = reserveKeyPrefix(idem);

        List<NormalizedReserveLine> normalized = new ArrayList<>();
        int index = 0;
        for (InventoryReservationApi.ReserveLine line : request.lines()) {
            if (line == null) {
                throw InventorySupport.validation("lines[" + index + "]",
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            UUID skuId = InventorySupport.requireUuid(line.skuId(), "lines[" + index + "].sku_id");
            UUID warehouseId = InventorySupport.requireUuid(line.warehouseId(),
                "lines[" + index + "].warehouse_id");
            BigDecimal qty = InventorySupport.requirePositive(line.qty(), "lines[" + index + "].qty");
            Sku sku = support.requireSku(tenantId, skuId);
            if (sku.trackingMode == InventoryTrackingMode.SERIAL) {
                throw InventorySupport.unprocessable(InventoryErrorCode.INV_SERIAL_RESERVE_BLOCKED,
                    Map.of(InventoryResponseKey.SKU_ID.getKey(), skuId.toString()));
            }
            Warehouse warehouse = support.requireWarehouse(tenantId, warehouseId);
            InventoryInProcessSupport.UomInfo uom = support.resolveUom(tenantId, sku,
                line.uomCode(), "lines[" + index + "].uom_code");
            if (line.lotId() != null) {
                support.requireLot(tenantId, line.lotId(), sku.id);
            }
            BigDecimal baseQty = support.toBase(qty, uom.factor());
            normalized.add(new NormalizedReserveLine(index, line, sku, warehouse, warehouseId, uom,
                baseQty));
            index++;
        }

        List<StockReservation> existing = reservations.find(
                "tenantId = ?1 and (idempotencyKey = ?2 or idempotencyKey like ?3) order by idempotencyKey asc",
                tenantId, idem, prefix + "%")
            .list();
        if (!existing.isEmpty()) {
            return replayReserve(tenantId, idem, prefix, referenceType, request, normalized, existing);
        }

        List<InventoryLockService.LockHandle> handles = acquireOrderedLocks(tenantId,
            normalized.stream().map(l -> new LockKey(l.warehouseId, l.sku.id)).toList());
        // ADR-S14-002 1.4 §2.2.1 — lock every balance bucket per (warehouse, sku,
        // lot) group in deterministic order (sku, warehouse, lot, bucket order)
        // and accumulate demand per group before checking availability.
        List<NormalizedReserveLine> ordered = new ArrayList<>(normalized);
        ordered.sort(Comparator
            .comparing((NormalizedReserveLine l) -> l.sku.id.toString())
            .thenComparing(l -> l.warehouseId.toString())
            .thenComparing(l -> l.raw.lotId() == null ? "" : l.raw.lotId().toString()));
        Map<BalanceKey, GroupState> groups = new LinkedHashMap<>();
        for (NormalizedReserveLine l : ordered) {
            BalanceKey key = new BalanceKey(l.warehouseId, l.sku.id, l.raw.lotId());
            GroupState group = groups.get(key);
            if (group == null) {
                group = lockGroup(tenantId, l.warehouse, l.warehouseId, l.sku.id, l.raw.lotId());
                groups.put(key, group);
            }
            group.requested = group.requested.add(l.baseQty);
        }
        for (GroupState group : groups.values()) {
            if (group.totalAvailable.compareTo(group.requested) < 0) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put(InventoryResponseKey.SKU_ID.getKey(), group.skuId.toString());
                params.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), group.warehouseId.toString());
                params.put(InventoryResponseKey.AVAILABLE.getKey(),
                    group.totalAvailable.toPlainString());
                params.put(InventoryResponseKey.REQUESTED.getKey(),
                    group.requested.toPlainString());
                params.put(InventoryResponseKey.ALTERNATIVES.getKey(),
                    support.alternatives(tenantId, group.skuId, group.warehouseId, group.lotId));
                throw new ApiException(422, InventoryErrorCode.ERR_INSUFFICIENT_AVAILABLE_STOCK,
                    "Available stock is less than the requested quantity", params);
            }
        }

        List<InventoryReservationApi.ReservedLine> resultLines = new ArrayList<>();
        Instant now = Instant.now();
        for (NormalizedReserveLine l : normalized) {
            GroupState group = groups.get(new BalanceKey(l.warehouseId, l.sku.id, l.raw.lotId()));
            List<BinAllocation> allocations = allocate(group, l.baseQty);
            StockReservation reservation = new StockReservation();
            reservation.id = UUID.randomUUID();
            reservation.tenantId = tenantId;
            reservation.reservationNo = "RES-"
                + reservation.id.toString().substring(0, 8).toUpperCase(java.util.Locale.ROOT);
            reservation.warehouseId = l.warehouseId;
            reservation.skuId = l.sku.id;
            reservation.lotId = l.raw.lotId();
            reservation.qtyRequested = l.baseQty;
            reservation.qtyReleased = BigDecimal.ZERO;
            reservation.qtyConsumed = BigDecimal.ZERO;
            reservation.referenceType = referenceType;
            reservation.referenceCode = request.referenceCode();
            reservation.referenceId = request.referenceId();
            reservation.holdExpiresAt = request.holdExpiresAt();
            reservation.status = InventoryReservationStatus.ACTIVE;
            reservation.idempotencyKey = prefix + l.index;
            reservation.createdBy = actorId;
            reservation.createdAt = now;
            reservation.binAllocations = group.binAware ? allocationNode(allocations) : null;
            reservations.persist(reservation);
            for (BinAllocation allocation : allocations) {
                posting.adjustReservedOnly(tenantId, l.warehouseId, allocation.binId(), l.sku.id,
                    l.raw.lotId(), allocation.qty());
            }
            outbox.publish(tenantId, InventoryOutboxPublisher.RESERVATION_CREATED, "RESERVATION",
                reservation.id, "reservation-created:" + reservation.id,
                InventoryOutboxPublisher.payload(tenantId, l.warehouseId, l.sku.id));
            resultLines.add(new InventoryReservationApi.ReservedLine(reservation.id, l.sku.id,
                l.warehouseId, l.raw.qty(), l.uom.uomCode(), reservation.status.name()));
        }
        return new InventoryReservationApi.ReservationResult(
            InventoryReservationStatus.ACTIVE.name(), List.copyOf(resultLines));
    }

    /**
     * Releases remaining held quantity inside the caller's existing JTA
     * transaction. Supports one reservation by id or every active reservation
     * of a source reference; idempotent per {@code idempotencyKey} through the
     * release audit trail.
     */
    @Transactional(TxType.MANDATORY)
    public InventoryReservationApi.ReleaseResult releaseInCurrentTransaction(
            UUID tenantId, UUID actorId, InventoryReservationApi.ReleaseRequest request) {
        if (request == null) {
            throw InventorySupport.validation("request", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        if (request.idempotencyKey() == null || request.idempotencyKey().isBlank()) {
            throw InventorySupport.validation("idempotency_key",
                InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        String idem = request.idempotencyKey().trim();
        String marker = "reservation-release:" + idem;
        List<InventoryAuditLog> prior = auditLogs.find(
                "tenantId = ?1 and entityType = ?2 and action = ?3 and reason = ?4",
                tenantId, "RESERVATION", InventoryAuditEvent.RELEASE.name(), marker)
            .list();

        if (request.reservationId() != null) {
            StockReservation res = require(tenantId, request.reservationId());
            if (!prior.isEmpty()) {
                InventoryAuditLog mine = prior.stream()
                    .filter(a -> res.id.equals(a.entityId)).findFirst().orElse(null);
                if (mine == null) {
                    throw idempotencyConflict(idem);
                }
                if (request.referenceType() != null && res.referenceType != null
                    && !request.referenceType().trim().equals(res.referenceType)) {
                    throw idempotencyConflict(idem);
                }
                if (request.referenceId() != null && !request.referenceId().equals(res.referenceId)) {
                    throw idempotencyConflict(idem);
                }
                BigDecimal released = releasedQtyFromAudit(prior.stream()
                    .filter(a -> res.id.equals(a.entityId)).toList());
                return new InventoryReservationApi.ReleaseResult(
                    res.status == null ? InventoryReservationStatus.RELEASED.name() : res.status.name(),
                    List.of(res.id), released);
            }
            if (res.status == InventoryReservationStatus.CONSUMED
                || res.status == InventoryReservationStatus.RELEASED
                || res.status == InventoryReservationStatus.EXPIRED) {
                throw InventorySupport.unprocessable(InventoryErrorCode.INV_RESERVATION_ALREADY_CONSUMED,
                    Map.of(InventoryResponseKey.RESERVATION_ID.getKey(), res.id.toString()));
            }
            BigDecimal remaining = remaining(res);
            if (remaining.signum() <= 0) {
                throw InventorySupport.unprocessable(InventoryErrorCode.INV_RESERVATION_ALREADY_CONSUMED,
                    Map.of(InventoryResponseKey.RESERVATION_ID.getKey(), res.id.toString()));
            }
            acquireOrderedLocks(tenantId, List.of(new LockKey(res.warehouseId, res.skuId)));
            releaseReservation(tenantId, actorId, res, remaining, idem, marker);
            return new InventoryReservationApi.ReleaseResult(
                InventoryReservationStatus.RELEASED.name(), List.of(res.id), remaining);
        }

        if (request.referenceType() == null || request.referenceType().isBlank()
            || request.referenceId() == null) {
            throw InventorySupport.validation("reservation_id",
                InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        String referenceType = request.referenceType().trim();
        List<StockReservation> all = reservations.find(
                "tenantId = ?1 and referenceType = ?2 and referenceId = ?3 "
                    + "order by skuId asc, warehouseId asc, id asc",
                tenantId, referenceType, request.referenceId())
            .list();
        if (!prior.isEmpty()) {
            Set<UUID> priorIds = prior.stream().map(a -> a.entityId).collect(Collectors.toSet());
            Set<UUID> allIds = all.stream().map(r -> r.id).collect(Collectors.toSet());
            if (all.isEmpty() || !allIds.containsAll(priorIds)) {
                throw idempotencyConflict(idem);
            }
            boolean otherActive = all.stream().anyMatch(r -> !priorIds.contains(r.id)
                && r.status != InventoryReservationStatus.CONSUMED
                && r.status != InventoryReservationStatus.RELEASED
                && r.status != InventoryReservationStatus.EXPIRED
                && remaining(r).signum() > 0);
            if (otherActive) {
                throw idempotencyConflict(idem);
            }
            List<StockReservation> releasedRows = all.stream()
                .filter(r -> priorIds.contains(r.id))
                .sorted(reservationOrder())
                .toList();
            List<UUID> ids = releasedRows.stream().map(r -> r.id).toList();
            return new InventoryReservationApi.ReleaseResult(
                InventoryReservationStatus.RELEASED.name(), ids, releasedQtyFromAudit(prior));
        }
        if (all.isEmpty()) {
            throw InventorySupport.notFound(InventoryErrorCode.INV_RESERVATION_NOT_FOUND,
                Map.of(InventoryResponseKey.REFERENCE_ID.getKey(), request.referenceId().toString()));
        }
        List<StockReservation> releasable = all.stream()
            .filter(r -> r.status != InventoryReservationStatus.CONSUMED
                && r.status != InventoryReservationStatus.RELEASED
                && r.status != InventoryReservationStatus.EXPIRED
                && remaining(r).signum() > 0)
            .sorted(reservationOrder())
            .toList();
        if (releasable.isEmpty()) {
            throw InventorySupport.unprocessable(InventoryErrorCode.INV_RESERVATION_ALREADY_CONSUMED,
                Map.of(InventoryResponseKey.RESERVATION_ID.getKey(), all.get(0).id.toString()));
        }
        acquireOrderedLocks(tenantId,
            releasable.stream().map(r -> new LockKey(r.warehouseId, r.skuId)).toList());
        BigDecimal total = BigDecimal.ZERO;
        List<UUID> ids = new ArrayList<>();
        for (StockReservation res : releasable) {
            BigDecimal remaining = remaining(res);
            releaseReservation(tenantId, actorId, res, remaining, idem, marker);
            total = total.add(remaining);
            ids.add(res.id);
        }
        return new InventoryReservationApi.ReleaseResult(
            InventoryReservationStatus.RELEASED.name(), List.copyOf(ids), total);
    }

    private void releaseReservation(UUID tenantId, UUID actorId, StockReservation res,
                                    BigDecimal remaining, String idem, String marker) {
        releaseAllocatedQty(tenantId, actorId, res, remaining, res.id,
            InventoryVoucherType.OTHER_OUT, idem, marker, true);
        res.qtyReleased = res.qtyReleased.add(remaining);
        res.status = InventoryReservationStatus.RELEASED;
        outbox.publish(tenantId, InventoryOutboxPublisher.RESERVATION_RELEASED, "RESERVATION", res.id,
            "reservation-released:" + res.id + ":" + idem,
            InventoryOutboxPublisher.payload(tenantId, res.warehouseId, res.skuId));
    }

    private InventoryReservationApi.ReservationResult replayReserve(
            UUID tenantId, String idem, String prefix, String referenceType,
            InventoryReservationApi.ReserveRequest request,
            List<NormalizedReserveLine> normalized, List<StockReservation> existing) {
        if (existing.size() != normalized.size()) {
            throw idempotencyConflict(idem);
        }
        Map<Integer, StockReservation> byIndex = new HashMap<>();
        for (StockReservation row : existing) {
            if (row.idempotencyKey == null || !row.idempotencyKey.startsWith(prefix)) {
                throw idempotencyConflict(idem);
            }
            int idx;
            try {
                idx = Integer.parseInt(row.idempotencyKey.substring(prefix.length()));
            } catch (NumberFormatException e) {
                throw idempotencyConflict(idem);
            }
            if (byIndex.put(idx, row) != null) {
                throw idempotencyConflict(idem);
            }
        }
        List<InventoryReservationApi.ReservedLine> lines = new ArrayList<>();
        String overall = null;
        for (NormalizedReserveLine l : normalized) {
            StockReservation row = byIndex.get(l.index);
            if (row == null
                || !Objects.equals(row.skuId, l.sku.id)
                || !Objects.equals(row.warehouseId, l.warehouseId)
                || !Objects.equals(row.lotId, l.raw.lotId())
                || row.qtyRequested == null || row.qtyRequested.compareTo(l.baseQty) != 0
                || !Objects.equals(row.referenceType, referenceType)
                || !Objects.equals(row.referenceId, request.referenceId())
                || !Objects.equals(row.referenceCode, request.referenceCode())
                || !sameInstant(row.holdExpiresAt, request.holdExpiresAt())) {
                throw idempotencyConflict(idem);
            }
            String status = row.status == null
                ? InventoryReservationStatus.ACTIVE.name() : row.status.name();
            if (overall == null) {
                overall = status;
            }
            lines.add(new InventoryReservationApi.ReservedLine(row.id, row.skuId, row.warehouseId,
                l.raw.qty(), l.uom.uomCode(), status));
        }
        return new InventoryReservationApi.ReservationResult(
            overall == null ? InventoryReservationStatus.ACTIVE.name() : overall,
            List.copyOf(lines));
    }

    private BigDecimal releasedQtyFromAudit(List<InventoryAuditLog> logs) {
        BigDecimal total = BigDecimal.ZERO;
        for (InventoryAuditLog log : logs) {
            if (log.afterData == null) {
                continue;
            }
            String raw = log.afterData.path("delta").asText(null);
            if (raw == null || raw.isBlank()) {
                continue;
            }
            try {
                total = total.add(new BigDecimal(raw).abs());
            } catch (NumberFormatException ignored) {
                // malformed legacy audit row — ignore its delta
            }
        }
        return total;
    }

    private static String reserveKeyPrefix(String idempotencyKey) {
        return "inv-res:" + InventorySupport.hash(idempotencyKey).substring(0, 32) + ":";
    }

    private static ApiException idempotencyConflict(String idempotencyKey) {
        return InventorySupport.conflict(InventoryErrorCode.INV_IDEMPOTENCY_CONFLICT,
            Map.of(InventoryResponseKey.IDEMPOTENCY_KEY.getKey(), idempotencyKey));
    }

    private static BigDecimal remaining(StockReservation res) {
        BigDecimal requested = res.qtyRequested == null ? BigDecimal.ZERO : res.qtyRequested;
        BigDecimal released = res.qtyReleased == null ? BigDecimal.ZERO : res.qtyReleased;
        BigDecimal consumed = res.qtyConsumed == null ? BigDecimal.ZERO : res.qtyConsumed;
        return requested.subtract(released).subtract(consumed);
    }

    private static boolean sameInstant(Instant a, Instant b) {
        if (a == null && b == null) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        // PostgreSQL timestamptz rounds nanoseconds to microseconds; allow a 1 ms window.
        return java.time.Duration.between(a, b).abs().toMillis() <= 1;
    }

    private static Comparator<StockReservation> reservationOrder() {
        return Comparator
            .comparing((StockReservation r) -> r.skuId == null ? "" : r.skuId.toString())
            .thenComparing(r -> r.warehouseId == null ? "" : r.warehouseId.toString())
            .thenComparing(r -> r.lotId == null ? "" : r.lotId.toString())
            .thenComparing(r -> r.id == null ? "" : r.id.toString());
    }

    private List<InventoryLockService.LockHandle> acquireOrderedLocks(UUID tenantId, List<LockKey> keys) {
        List<LockKey> distinct = keys.stream().distinct()
            .sorted(Comparator
                .comparing((LockKey k) -> k.skuId.toString())
                .thenComparing(k -> k.warehouseId.toString()))
            .toList();
        List<InventoryLockService.LockHandle> handles = new ArrayList<>();
        try {
            for (LockKey key : distinct) {
                handles.add(locks.acquire(tenantId, key.warehouseId, key.skuId));
            }
            registerLockRelease(handles);
            return handles;
        } catch (RuntimeException e) {
            releaseHandles(handles);
            throw e;
        }
    }

    private void registerLockRelease(List<InventoryLockService.LockHandle> handles) {
        if (handles.isEmpty()) {
            return;
        }
        try {
            if (txSync != null && txSync.getTransactionStatus() != Status.STATUS_NO_TRANSACTION) {
                txSync.registerInterposedSynchronization(new Synchronization() {
                    @Override
                    public void beforeCompletion() {
                    }

                    @Override
                    public void afterCompletion(int status) {
                        releaseHandles(handles);
                    }
                });
                return;
            }
        } catch (RuntimeException ignored) {
            // fall through to release immediately when no synchronization is available
        }
        releaseHandles(handles);
    }

    private void releaseHandles(List<InventoryLockService.LockHandle> handles) {
        for (int i = handles.size() - 1; i >= 0; i--) {
            locks.release(handles.get(i));
        }
    }

    private record NormalizedReserveLine(int index, InventoryReservationApi.ReserveLine raw, Sku sku,
                                         Warehouse warehouse, UUID warehouseId,
                                         InventoryInProcessSupport.UomInfo uom,
                                         BigDecimal baseQty) {}

    private record LockKey(UUID warehouseId, UUID skuId) {}

    private record BalanceKey(UUID warehouseId, UUID skuId, UUID lotId) {}

    private record BinAllocation(UUID binId, UUID skuId, UUID lotId, BigDecimal qty) {}

    private static final class BucketState {
        final UUID binId;
        BigDecimal remaining;

        BucketState(UUID binId, BigDecimal remaining) {
            this.binId = binId;
            this.remaining = remaining;
        }
    }

    private static final class GroupState {
        final UUID warehouseId;
        final UUID skuId;
        final UUID lotId;
        final boolean binAware;
        final List<BucketState> buckets;
        final BigDecimal totalAvailable;
        BigDecimal requested = BigDecimal.ZERO;

        GroupState(UUID warehouseId, UUID skuId, UUID lotId, boolean binAware,
                   List<BucketState> buckets, BigDecimal totalAvailable) {
            this.warehouseId = warehouseId;
            this.skuId = skuId;
            this.lotId = lotId;
            this.binAware = binAware;
            this.buckets = buckets;
            this.totalAvailable = totalAvailable;
        }
    }

    // ------------------------------------------------------------------
    // ADR-S14-002 1.4 §2.2.1 (BUG-815) — bin-aware allocation helpers
    // ------------------------------------------------------------------

    private GroupState lockGroup(UUID tenantId, Warehouse warehouse, UUID warehouseId, UUID skuId,
                                 UUID lotId) {
        boolean binAware = warehouse != null && warehouse.binMode != null
            && warehouse.binMode != InventoryBinMode.NONE;
        List<BucketState> buckets = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        if (binAware) {
            // Only existing buckets are locked; no phantom row is created.
            for (StockBalance balance : posting.lockBalanceBuckets(tenantId, warehouseId, skuId,
                lotId)) {
                BigDecimal available = balance.availableQty == null ? BigDecimal.ZERO
                    : balance.availableQty;
                buckets.add(new BucketState(balance.binId, available));
                total = total.add(available);
            }
        } else {
            // bin_mode=NONE keeps the legacy single bin_id NULL bucket (created on demand).
            StockBalance balance = posting.lockBalance(tenantId, warehouseId, null, skuId, lotId);
            BigDecimal available = balance.availableQty == null ? BigDecimal.ZERO
                : balance.availableQty;
            buckets.add(new BucketState(null, available));
            total = total.add(available);
        }
        return new GroupState(warehouseId, skuId, lotId, binAware, buckets, total);
    }

    private static List<BinAllocation> allocate(GroupState group, BigDecimal qty) {
        List<BinAllocation> allocations = new ArrayList<>();
        BigDecimal remaining = qty;
        for (BucketState bucket : group.buckets) {
            if (remaining.signum() <= 0) {
                break;
            }
            if (bucket.remaining.signum() <= 0) {
                continue;
            }
            BigDecimal take = bucket.remaining.min(remaining);
            if (take.signum() <= 0) {
                continue;
            }
            bucket.remaining = bucket.remaining.subtract(take);
            remaining = remaining.subtract(take);
            allocations.add(new BinAllocation(bucket.binId, group.skuId, group.lotId, take));
        }
        if (remaining.signum() > 0) {
            // Group availability was validated above; this is a defensive guard.
            throw new ApiException(422, InventoryErrorCode.ERR_INSUFFICIENT_AVAILABLE_STOCK,
                "Available stock is less than the requested quantity", Map.of(
                    InventoryResponseKey.SKU_ID.getKey(), group.skuId.toString(),
                    InventoryResponseKey.WAREHOUSE_ID.getKey(), group.warehouseId.toString()));
        }
        return allocations;
    }

    private static JsonNode allocationNode(List<BinAllocation> allocations) {
        ArrayNode array = JsonNodeFactory.instance.arrayNode();
        for (BinAllocation allocation : allocations) {
            ObjectNode node = array.addObject();
            if (allocation.binId() == null) {
                node.putNull(InventoryResponseKey.BIN_ID.getKey());
            } else {
                node.put(InventoryResponseKey.BIN_ID.getKey(), allocation.binId().toString());
            }
            node.put(InventoryResponseKey.SKU_ID.getKey(), allocation.skuId().toString());
            if (allocation.lotId() == null) {
                node.putNull(InventoryResponseKey.LOT_ID.getKey());
            } else {
                node.put(InventoryResponseKey.LOT_ID.getKey(), allocation.lotId().toString());
            }
            node.put(InventoryResponseKey.QTY.getKey(), allocation.qty().toPlainString());
        }
        return array;
    }

    private static List<BinAllocation> parseAllocations(StockReservation res) {
        JsonNode node = res.binAllocations;
        if (node == null || node.isNull() || !node.isArray()) {
            return null;
        }
        List<BinAllocation> out = new ArrayList<>();
        for (JsonNode entry : node) {
            UUID binId = uuidOrNull(entry.path(InventoryResponseKey.BIN_ID.getKey()));
            UUID skuId = uuidOrNull(entry.path(InventoryResponseKey.SKU_ID.getKey()));
            UUID lotId = uuidOrNull(entry.path(InventoryResponseKey.LOT_ID.getKey()));
            String qtyText = entry.path(InventoryResponseKey.QTY.getKey()).asText(null);
            BigDecimal qty = qtyText == null || qtyText.isBlank() ? BigDecimal.ZERO
                : new BigDecimal(qtyText);
            if (qty.signum() > 0) {
                out.add(new BinAllocation(binId, skuId == null ? res.skuId : skuId, lotId, qty));
            }
        }
        return out;
    }

    private static UUID uuidOrNull(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        String text = node.asText(null);
        if (text == null || text.isBlank()) {
            return null;
        }
        return UUID.fromString(text);
    }

    /**
     * Releases {@code qty} from the reservation's bin allocations in allocation
     * order (or the legacy bin_id NULL bucket when {@code bin_allocations} is
     * null), updating the stored remaining allocation array.
     */
    private void releaseAllocatedQty(UUID tenantId, UUID actorId, StockReservation res, BigDecimal qty,
                                     UUID voucherId, InventoryVoucherType voucherType,
                                     String idempotencyKey, String auditReason, boolean withAudit) {
        if (qty == null || qty.signum() <= 0) {
            return;
        }
        List<BinAllocation> allocations = parseAllocations(res);
        if (allocations == null) {
            applyReservedDelta(tenantId, actorId, res, null, qty.negate(), voucherId, voucherType,
                idempotencyKey, auditReason, withAudit);
            return;
        }
        BigDecimal toRelease = qty;
        List<BinAllocation> kept = new ArrayList<>();
        for (BinAllocation allocation : allocations) {
            if (toRelease.signum() <= 0) {
                kept.add(allocation);
                continue;
            }
            BigDecimal take = allocation.qty().min(toRelease);
            if (take.signum() > 0) {
                applyReservedDelta(tenantId, actorId, res, allocation.binId(), take.negate(),
                    voucherId, voucherType, idempotencyKey, auditReason, withAudit);
                toRelease = toRelease.subtract(take);
                BigDecimal left = allocation.qty().subtract(take);
                if (left.signum() > 0) {
                    kept.add(new BinAllocation(allocation.binId(), allocation.skuId(),
                        allocation.lotId(), left));
                }
            }
        }
        if (toRelease.signum() > 0) {
            // Defensive fallback for an allocation array shorter than the held qty.
            applyReservedDelta(tenantId, actorId, res, null, toRelease.negate(), voucherId,
                voucherType, idempotencyKey, auditReason, withAudit);
        }
        res.binAllocations = allocationNode(kept);
    }

    private void applyReservedDelta(UUID tenantId, UUID actorId, StockReservation res, UUID binId,
                                    BigDecimal delta, UUID voucherId, InventoryVoucherType voucherType,
                                    String idempotencyKey, String auditReason, boolean withAudit) {
        if (withAudit) {
            posting.adjustReserved(tenantId, actorId, res.warehouseId, binId, res.skuId, res.lotId,
                delta, voucherId, voucherType, idempotencyKey, auditReason);
        } else {
            posting.adjustReservedOnly(tenantId, res.warehouseId, binId, res.skuId, res.lotId,
                delta);
        }
    }

    private void consumeAllocations(UUID tenantId, StockReservation res, BigDecimal baseQty) {
        List<BinAllocation> allocations = parseAllocations(res);
        if (allocations == null) {
            return;
        }
        BigDecimal toConsume = baseQty;
        List<BinAllocation> kept = new ArrayList<>();
        for (BinAllocation allocation : allocations) {
            if (toConsume.signum() <= 0) {
                kept.add(allocation);
                continue;
            }
            BigDecimal take = allocation.qty().min(toConsume);
            if (take.signum() > 0) {
                posting.adjustReservedOnly(tenantId, res.warehouseId, allocation.binId(),
                    res.skuId, res.lotId, take.negate());
                toConsume = toConsume.subtract(take);
                BigDecimal left = allocation.qty().subtract(take);
                if (left.signum() > 0) {
                    kept.add(new BinAllocation(allocation.binId(), allocation.skuId(),
                        allocation.lotId(), left));
                }
            }
        }
        res.binAllocations = allocationNode(kept);
    }

    private StockReservation require(UUID tenantId, UUID id) {
        StockReservation res = reservations.findById(id);
        if (res == null || !tenantId.equals(res.tenantId)) {
            throw InventorySupport.notFound(InventoryErrorCode.INV_RESERVATION_NOT_FOUND,
                Map.of(InventoryResponseKey.RESERVATION_ID.getKey(), String.valueOf(id)));
        }
        return res;
    }

    private BigDecimal toBase(UUID tenantId, Sku sku, UUID uomId, BigDecimal qty) {
        if (sku == null) {
            throw InventorySupport.validation("sku_id", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        if (uomId == null || sku.baseUomId.equals(uomId)) {
            return qty.setScale(6, java.math.RoundingMode.HALF_UP);
        }
        SkuUom uom = skuUoms.find("tenantId = ?1 and skuId = ?2 and uomId = ?3", tenantId, sku.id, uomId)
            .firstResult();
        if (uom == null || uom.conversionFactor == null) {
            throw InventorySupport.validation(InventoryResponseKey.UOM_ID.getKey(),
                InventoryErrorCode.INV_UOM_CONVERSION_MISSING, Map.of());
        }
        return qty.multiply(uom.conversionFactor).setScale(6, java.math.RoundingMode.HALF_UP);
    }

    static ReservationDto toDto(StockReservation r) {
        return new ReservationDto(r.id, r.reservationNo, r.status, r.qtyRequested, r.qtyReleased,
            r.qtyConsumed, r.holdExpiresAt, r.referenceType, r.referenceId);
    }
}
