package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAuditEvent;
import com.vn9melody.openerp.plugins.inventory.api.InventoryCostStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryMovementType;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType;
import com.vn9melody.openerp.plugins.inventory.entity.AvcoCostHistory;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryLineage;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucher;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucherLine;
import com.vn9melody.openerp.plugins.inventory.entity.Lot;
import com.vn9melody.openerp.plugins.inventory.entity.PeriodLock;
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.StockBalance;
import com.vn9melody.openerp.plugins.inventory.entity.StockLedgerEntry;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseBin;
import com.vn9melody.openerp.plugins.inventory.repository.AvcoCostHistoryRepository;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryLineageRepository;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherLineRepository;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherRepository;
import com.vn9melody.openerp.plugins.inventory.repository.LotRepository;
import com.vn9melody.openerp.plugins.inventory.repository.PeriodLockRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuRepository;
import com.vn9melody.openerp.plugins.inventory.repository.StockBalanceRepository;
import com.vn9melody.openerp.plugins.inventory.repository.StockLedgerEntryRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseBinRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The ONLY writer of stock_balances / stock_ledger_entries (ADR-S13-002 D2.1).
 * All mutations run inside the caller's JTA transaction and take a pessimistic
 * lock on the balance row in a fixed order — no resource updates balances.
 */
@ApplicationScoped
public class InventoryPostingService {

    @Inject @PersistenceUnit("pu-inventory") EntityManager em;
    @Inject
    @PersistenceUnit("pu-inventory")
    StockBalanceRepository balances;
    @Inject
    @PersistenceUnit("pu-inventory")
    StockLedgerEntryRepository ledger;
    @Inject
    @PersistenceUnit("pu-inventory")
    AvcoCostHistoryRepository avcoHistory;
    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryLineageRepository lineage;
    @Inject
    @PersistenceUnit("pu-inventory")
    PeriodLockRepository periodLocks;
    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseRepository warehouses;
    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseBinRepository bins;
    @Inject
    @PersistenceUnit("pu-inventory")
    SkuRepository skus;
    @Inject
    @PersistenceUnit("pu-inventory")
    LotRepository lots;
    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryVoucherRepository vouchers;
    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryVoucherLineRepository voucherLines;
    @Inject InventoryOutboxPublisher outbox;
    @Inject InventoryAuditTrail auditTrail;

    public record PostInput(
        UUID warehouseId, UUID binId, UUID skuId, UUID lotId, UUID serialId,
        BigDecimal qtyDelta, BigDecimal unitCost, InventoryMovementType movementType,
        InventoryVoucherType voucherType, UUID voucherId, UUID voucherLineId,
        Instant postingAt, String referenceType, String referenceCode, UUID referenceId,
        UUID reversalOfId, String idempotencyKey) {}

    /** Locked balance lookup; fixed key order (tenant, warehouse, sku, lot, bin). */
    public StockBalance lockBalance(UUID tenantId, UUID warehouseId, UUID binId, UUID skuId, UUID lotId) {
        List<StockBalance> found = em.createQuery(
                "select b from StockBalance b where b.tenantId = :t and b.warehouseId = :w "
                + "and b.skuId = :s and ((:bin is null and b.binId is null) or b.binId = :bin) "
                + "and ((:lot is null and b.lotId is null) or b.lotId = :lot)", StockBalance.class)
            .setParameter("t", tenantId)
            .setParameter("w", warehouseId)
            .setParameter("s", skuId)
            .setParameter("bin", binId)
            .setParameter("lot", lotId)
            .getResultList();
        StockBalance balance;
        if (found.isEmpty()) {
            balance = new StockBalance();
            balance.id = UUID.randomUUID();
            balance.tenantId = tenantId;
            balance.warehouseId = warehouseId;
            balance.binId = binId;
            balance.skuId = skuId;
            balance.lotId = lotId;
            balance.onHandQty = BigDecimal.ZERO;
            balance.reservedQty = BigDecimal.ZERO;
            balance.availableQty = BigDecimal.ZERO;
            balance.inTransitQty = BigDecimal.ZERO;
            balance.incomingQty = BigDecimal.ZERO;
            balance.updatedAt = Instant.now();
            balances.persist(balance);
            balances.flush();
        } else {
            balance = found.get(0);
        }
        em.lock(balance, LockModeType.PESSIMISTIC_WRITE);
        return balance;
    }

    /**
     * ADR-S14-002 1.4 §2.2.1 (BUG-815/TASK-824): locks every existing balance
     * bucket of a (tenant, warehouse, sku, lot) group in the deterministic
     * allocation order — default bin (created_at asc, id asc), other bins
     * (code asc, id asc), legacy {@code bin_id IS NULL} bucket last. Never
     * creates a phantom row (callers use {@link #lockBalance} for bin_mode=NONE).
     */
    public List<StockBalance> lockBalanceBuckets(UUID tenantId, UUID warehouseId, UUID skuId,
                                                 UUID lotId) {
        List<StockBalance> found = em.createQuery(
                "select b from StockBalance b where b.tenantId = :t and b.warehouseId = :w "
                + "and b.skuId = :s and ((:lot is null and b.lotId is null) or b.lotId = :lot)",
                StockBalance.class)
            .setParameter("t", tenantId)
            .setParameter("w", warehouseId)
            .setParameter("s", skuId)
            .setParameter("lot", lotId)
            .getResultList();
        if (found.isEmpty()) {
            return List.of();
        }
        Map<UUID, WarehouseBin> binById = new HashMap<>();
        for (WarehouseBin bin : bins.find("tenantId = ?1 and warehouseId = ?2", tenantId, warehouseId)
            .list()) {
            binById.put(bin.id, bin);
        }
        List<StockBalance> ordered = new ArrayList<>(found);
        ordered.sort(bucketOrder(binById));
        for (StockBalance balance : ordered) {
            em.lock(balance, LockModeType.PESSIMISTIC_WRITE);
        }
        return ordered;
    }

    private static Comparator<StockBalance> bucketOrder(Map<UUID, WarehouseBin> binById) {
        return (a, b) -> {
            int rankA = bucketRank(a, binById);
            int rankB = bucketRank(b, binById);
            if (rankA != rankB) {
                return Integer.compare(rankA, rankB);
            }
            if (rankA == 0) {
                WarehouseBin binA = binById.get(a.binId);
                WarehouseBin binB = binById.get(b.binId);
                Instant ca = binA == null ? null : binA.createdAt;
                Instant cb = binB == null ? null : binB.createdAt;
                if (ca != null && cb != null) {
                    int cmp = ca.compareTo(cb);
                    if (cmp != 0) {
                        return cmp;
                    }
                } else if (ca != null) {
                    return -1;
                } else if (cb != null) {
                    return 1;
                }
                return nullSafe(a.binId).compareTo(nullSafe(b.binId));
            }
            if (rankA == 1) {
                WarehouseBin binA = binById.get(a.binId);
                WarehouseBin binB = binById.get(b.binId);
                String codeA = binA == null || binA.code == null ? "" : binA.code;
                String codeB = binB == null || binB.code == null ? "" : binB.code;
                int cmp = codeA.compareTo(codeB);
                if (cmp != 0) {
                    return cmp;
                }
                return nullSafe(a.binId).compareTo(nullSafe(b.binId));
            }
            return nullSafe(a.binId).compareTo(nullSafe(b.binId));
        };
    }

    private static int bucketRank(StockBalance balance, Map<UUID, WarehouseBin> binById) {
        if (balance.binId == null) {
            return 2;
        }
        WarehouseBin bin = binById.get(balance.binId);
        return bin != null && bin.isDefault ? 0 : 1;
    }

    private static String nullSafe(UUID id) {
        return id == null ? "" : id.toString();
    }

    /** Append a ledger line, update the 5 indicators and AVCO atomically. */
    public StockLedgerEntry post(UUID tenantId, UUID actorId, PostInput in) {
        if (in.idempotencyKey() != null) {
            Long seen = ledger.count("tenantId = ?1 and idempotencyKey = ?2", tenantId, in.idempotencyKey());
            if (seen != null && seen > 0) {
                StockLedgerEntry existing = ledger.find("tenantId = ?1 and idempotencyKey = ?2",
                    tenantId, in.idempotencyKey()).firstResult();
                return existing;
            }
        }
        requireOpenPeriod(tenantId, in.postingAt());

        Warehouse wh = warehouses.findById(in.warehouseId());
        if (wh == null || !tenantId.equals(wh.tenantId)) {
            throw InventorySupport.notFound(InventoryErrorCode.INV_WAREHOUSE_NOT_FOUND,
                Map.of(InventoryResponseKey.WAREHOUSE_ID.getKey(), String.valueOf(in.warehouseId())));
        }
        StockBalance balance = lockBalance(tenantId, in.warehouseId(), in.binId(), in.skuId(), in.lotId());
        BigDecimal before = nz(balance.onHandQty);
        BigDecimal after = before.add(in.qtyDelta());
        boolean virtualTransit = wh.warehouseType != null
            && wh.warehouseType.name().equals("VIRTUAL_TRANSIT");
        if (after.signum() < 0 && !virtualTransit && !Boolean.TRUE.equals(wh.allowNegativeStock)) {
            throw new ApiException(422, InventoryErrorCode.ERR_NEGATIVE_STOCK_BLOCKED,
                "Negative stock is blocked for this warehouse", Map.of(
                    InventoryResponseKey.SKU_ID.getKey(), in.skuId().toString(),
                    InventoryResponseKey.WAREHOUSE_ID.getKey(), in.warehouseId().toString(),
                    "on_hand", before.toPlainString(),
                    "requested", in.qtyDelta().toPlainString()));
        }
        if (after.signum() < 0 && in.serialId() != null) {
            throw new ApiException(422, InventoryErrorCode.ERR_SERIAL_NOT_IN_STOCK,
                "Serial stock may never go negative", Map.of(
                    InventoryResponseKey.SERIAL_NO.getKey(), String.valueOf(in.serialId()),
                    InventoryResponseKey.WAREHOUSE_ID.getKey(), in.warehouseId().toString()));
        }

        BigDecimal costBefore = balance.avcoCost;
        BigDecimal avcoAfter = costBefore;
        BigDecimal valueDelta = BigDecimal.ZERO;
        if (in.qtyDelta().signum() > 0 && in.unitCost() != null) {
            BigDecimal costIn = in.unitCost().setScale(6, RoundingMode.HALF_UP);
            avcoAfter = before.multiply(nz(costBefore)).add(in.qtyDelta().multiply(costIn))
                .divide(before.add(in.qtyDelta()), 6, RoundingMode.HALF_UP);
            valueDelta = in.qtyDelta().multiply(costIn);
        } else if (costBefore != null) {
            valueDelta = in.qtyDelta().multiply(costBefore).setScale(6, RoundingMode.HALF_UP);
        }
        if (in.qtyDelta().signum() < 0 && !Boolean.TRUE.equals(wh.allowNegativeStock)
            && !virtualTransit && nz(balance.availableQty).compareTo(in.qtyDelta().negate()) < 0) {
            // STRICT_BLOCK also rejects consuming quantities held by other reservations.
            throw InventorySupport.unprocessable(InventoryErrorCode.ERR_INSUFFICIENT_AVAILABLE_STOCK,
                Map.of(InventoryResponseKey.SKU_ID.getKey(), in.skuId().toString(),
                    InventoryResponseKey.WAREHOUSE_ID.getKey(), in.warehouseId().toString(),
                    "available", nz(balance.availableQty).toPlainString(),
                    "requested", in.qtyDelta().negate().toPlainString()));
        }

        StockLedgerEntry previous = ledger.find("tenantId = ?1 and skuId = ?2 order by id desc", tenantId, in.skuId())
            .firstResult();
        String hashSeed = previous == null ? "GENESIS" : previous.lineageHash;
        StockLedgerEntry entry = new StockLedgerEntry();
        entry.tenantId = tenantId;
        entry.postingAt = in.postingAt();
        entry.postedAt = Instant.now();
        entry.warehouseId = in.warehouseId();
        entry.binId = in.binId();
        entry.skuId = in.skuId();
        entry.lotId = in.lotId();
        entry.serialId = in.serialId();
        entry.qtyDelta = in.qtyDelta();
        entry.qtyAfter = after;
        entry.unitCost = in.unitCost();
        entry.valueDelta = valueDelta;
        entry.movementType = in.movementType();
        entry.voucherType = in.voucherType();
        entry.voucherId = in.voucherId();
        entry.voucherLineId = in.voucherLineId();
        entry.referenceType = in.referenceType();
        entry.referenceCode = in.referenceCode();
        entry.referenceId = in.referenceId();
        entry.reversalOfId = in.reversalOfId();
        entry.lineageHash = InventorySupport.hash(hashSeed, in.voucherId(), in.qtyDelta(), after);
        entry.idempotencyKey = in.idempotencyKey();
        entry.createdBy = actorId;
        ledger.persist(entry);

        balance.onHandQty = after;
        balance.reservedQty = nz(balance.reservedQty).max(BigDecimal.ZERO);
        balance.availableQty = after.subtract(balance.reservedQty);
        balance.avcoCost = avcoAfter;
        balance.stockValue = avcoAfter == null ? null : after.multiply(avcoAfter).setScale(6, RoundingMode.HALF_UP);
        balance.updatedAt = Instant.now();

        AvcoCostHistory history = new AvcoCostHistory();
        history.tenantId = tenantId;
        history.skuId = in.skuId();
        history.ledgerId = entry.id;
        history.voucherId = in.voucherId();
        history.movementAt = in.postingAt();
        history.qtyBefore = before;
        history.costBefore = costBefore;
        history.qtyDelta = in.qtyDelta();
        history.costIn = in.unitCost();
        history.avcoAfter = avcoAfter == null ? BigDecimal.ZERO : avcoAfter;
        history.valueAfter = balance.stockValue == null ? BigDecimal.ZERO : balance.stockValue;
        history.createdAt = Instant.now();
        avcoHistory.persist(history);

        InventoryLineage link = new InventoryLineage();
        link.tenantId = tenantId;
        link.fromType = "VOUCHER";
        link.fromId = in.voucherId();
        link.toType = "LEDGER";
        link.toId = in.voucherId();
        link.ledgerId = entry.id;
        link.voucherType = in.voucherType().name();
        link.createdAt = Instant.now();
        lineage.persist(link);

        emitEvents(tenantId, balance, in);
        return entry;
    }

    /** Reserved-only adjustment without a ledger line (legacy reservation create → bin_id NULL). */
    public void adjustReservedOnly(UUID tenantId, UUID warehouseId, UUID skuId, UUID lotId, BigDecimal delta) {
        adjustReservedOnly(tenantId, warehouseId, null, skuId, lotId, delta);
    }

    /**
     * ADR-S14-002 1.4 §2.2.1 — reserved-only adjustment on one concrete
     * (warehouse, bin, sku, lot) bucket (bin-aware reservation reserve/release).
     */
    public void adjustReservedOnly(UUID tenantId, UUID warehouseId, UUID binId, UUID skuId, UUID lotId,
                                   BigDecimal delta) {
        if (delta.signum() == 0) {
            return;
        }
        StockBalance balance = lockBalance(tenantId, warehouseId, binId, skuId, lotId);
        BigDecimal reserved = nz(balance.reservedQty).add(delta);
        if (reserved.signum() < 0) {
            throw InventorySupport.unprocessable(InventoryErrorCode.ERR_INSUFFICIENT_AVAILABLE_STOCK,
                Map.of(InventoryResponseKey.SKU_ID.getKey(), skuId.toString()));
        }
        balance.reservedQty = reserved;
        balance.availableQty = nz(balance.onHandQty).subtract(reserved);
        balance.updatedAt = Instant.now();
    }

    /**
     * Reserved-only adjustment for reservation release/cancel with the same balance lock.
     * No ledger line is appended: {@code chk_ledger_qty_nonzero} forbids qty_delta = 0 and
     * a release must not change on_hand. The balance update, tier-2 audit diff and the
     * caller's transactional outbox (keyed by idempotencyKey) carry the evidence;
     * ADR-S13-004 D4.2 forbids a lineage row for a pure release/cancel.
     */
    public void adjustReserved(UUID tenantId, UUID actorId, UUID warehouseId, UUID binId, UUID skuId,
                               UUID lotId, BigDecimal delta, UUID voucherId, InventoryVoucherType voucherType,
                               String idempotencyKey) {
        adjustReserved(tenantId, actorId, warehouseId, binId, skuId, lotId, delta, voucherId,
            voucherType, idempotencyKey, "reservation-release");
    }

    /**
     * Same balance lock/audit path as {@link #adjustReserved(UUID, UUID, UUID, UUID, UUID, UUID,
     * BigDecimal, UUID, InventoryVoucherType, String)} with an explicit audit reason marker
     * (used by the in-process API to look up release idempotency by key).
     */
    public void adjustReserved(UUID tenantId, UUID actorId, UUID warehouseId, UUID binId, UUID skuId,
                               UUID lotId, BigDecimal delta, UUID voucherId, InventoryVoucherType voucherType,
                               String idempotencyKey, String auditReason) {
        if (delta.signum() == 0) {
            return;
        }
        StockBalance balance = lockBalance(tenantId, warehouseId, binId, skuId, lotId);
        BigDecimal reservedBefore = nz(balance.reservedQty);
        BigDecimal availableBefore = nz(balance.onHandQty).subtract(reservedBefore);
        BigDecimal reserved = reservedBefore.add(delta);
        if (reserved.signum() < 0) {
            throw InventorySupport.unprocessable(InventoryErrorCode.ERR_INSUFFICIENT_AVAILABLE_STOCK,
                Map.of(InventoryResponseKey.SKU_ID.getKey(), skuId.toString()));
        }
        balance.reservedQty = reserved;
        balance.availableQty = nz(balance.onHandQty).subtract(reserved);
        balance.updatedAt = Instant.now();

        // Audit diff (tier 2) replaces the former zero-qty ledger line as release evidence.
        auditTrail.record(tenantId, actorId, "RESERVATION", voucherId, InventoryAuditEvent.RELEASE,
            Map.of("reserved_qty", reservedBefore.toPlainString(),
                "available_qty", availableBefore.toPlainString()),
            Map.of("reserved_qty", reserved.toPlainString(),
                "available_qty", balance.availableQty.toPlainString(),
                "delta", delta.toPlainString(),
                "idempotency_key", String.valueOf(idempotencyKey)),
            auditReason == null ? "reservation-release" : auditReason);
        // No inventory_lineage row here: ADR-S13-004 D4.2 — a pure release has no
        // voucher/ledger target; the outbox event is the cross-plugin evidence.
    }

    /** In-transit lives on the destination warehouse balance row (DES-DB §2.2). */
    public void adjustInTransit(UUID tenantId, UUID destinationWarehouseId, UUID skuId, UUID lotId,
                                BigDecimal delta) {
        if (delta.signum() == 0) {
            return;
        }
        StockBalance balance = lockBalance(tenantId, destinationWarehouseId, null, skuId, lotId);
        BigDecimal transit = nz(balance.inTransitQty).add(delta);
        if (transit.signum() < 0) {
            throw InventorySupport.conflict(InventoryErrorCode.INV_TRANSIT_NOT_ZERO,
                Map.of(InventoryResponseKey.WAREHOUSE_ID.getKey(), destinationWarehouseId.toString(),
                    InventoryResponseKey.IN_TRANSIT_QTY.getKey(), nz(balance.inTransitQty).toPlainString()));
        }
        balance.inTransitQty = transit;
        balance.updatedAt = Instant.now();
    }

    /** Incoming quantity grows when a purchase voucher is opened but not yet posted. */
    public void adjustIncoming(UUID tenantId, UUID warehouseId, UUID skuId, UUID lotId, BigDecimal delta) {
        if (delta.signum() == 0) {
            return;
        }
        StockBalance balance = lockBalance(tenantId, warehouseId, null, skuId, lotId);
        balance.incomingQty = nz(balance.incomingQty).add(delta).max(BigDecimal.ZERO);
        balance.updatedAt = Instant.now();
        // Incoming-only placeholder rows are removed once every indicator is zero so
        // lot/bin stocktake lines and balance lists never show phantom 0 rows.
        if (nz(balance.onHandQty).signum() == 0 && nz(balance.reservedQty).signum() == 0
            && nz(balance.availableQty).signum() == 0 && nz(balance.inTransitQty).signum() == 0
            && nz(balance.incomingQty).signum() == 0) {
            balances.delete(balance);
        }
    }

    public void checkPeriod(UUID tenantId, Instant postingAt) {
        requireOpenPeriod(tenantId, postingAt);
    }

    public StockLedgerEntry latestLedger(UUID tenantId, UUID voucherId) {
        return ledger.find("tenantId = ?1 and voucherId = ?2 order by id desc", tenantId, voucherId)
            .firstResult();
    }

    public List<StockLedgerEntry> ledgerForVoucher(UUID tenantId, UUID voucherId) {
        return ledger.find("tenantId = ?1 and voucherId = ?2", tenantId, voucherId).list();
    }

    /** Ledger entries created by one voucher line (used to mirror reversals exactly). */
    public List<StockLedgerEntry> ledgerForVoucherLine(UUID tenantId, UUID voucherId, UUID voucherLineId) {
        return ledger.find("tenantId = ?1 and voucherId = ?2 and voucherLineId = ?3",
            tenantId, voucherId, voucherLineId).list();
    }

    /**
     * BUG-736 — reject a reversal whose ledger delta would make the running balance of
     * the affected (warehouse, bin, sku, lot) key negative at any point from {@code postingAt}
     * onwards (ADR-S13-002 D2.5 / AC-13 ERR_REVERSAL_WOULD_NEGATIVE). Positive deltas can
     * never create a negative running balance and are skipped.
     */
    public void checkReversalWouldNotNegative(UUID tenantId, UUID voucherId, UUID warehouseId,
                                              UUID binId, UUID skuId, UUID lotId,
                                              BigDecimal reversalDelta, Instant postingAt) {
        if (reversalDelta == null || reversalDelta.signum() >= 0) {
            return;
        }
        List<StockLedgerEntry> entries = em.createQuery(
                "select e from StockLedgerEntry e where e.tenantId = :t and e.warehouseId = :w "
                + "and e.skuId = :s and ((:bin is null and e.binId is null) or e.binId = :bin) "
                + "and ((:lot is null and e.lotId is null) or e.lotId = :lot) "
                + "order by e.postingAt asc, e.id asc", StockLedgerEntry.class)
            .setParameter("t", tenantId)
            .setParameter("w", warehouseId)
            .setParameter("s", skuId)
            .setParameter("bin", binId)
            .setParameter("lot", lotId)
            .getResultList();
        BigDecimal running = BigDecimal.ZERO;
        boolean inserted = false;
        for (StockLedgerEntry entry : entries) {
            Instant entryAt = entry.postingAt == null ? postingAt : entry.postingAt;
            if (!inserted && !entryAt.isAfter(postingAt)) {
                running = running.add(nz(entry.qtyDelta));
                continue;
            }
            if (!inserted) {
                running = running.add(reversalDelta);
                inserted = true;
                if (running.signum() < 0) {
                    throw reversalWouldNegative(voucherId, postingAt, postingAt);
                }
            }
            running = running.add(nz(entry.qtyDelta));
            if (running.signum() < 0) {
                throw reversalWouldNegative(voucherId, postingAt, entryAt);
            }
        }
        if (!inserted) {
            running = running.add(reversalDelta);
            if (running.signum() < 0) {
                throw reversalWouldNegative(voucherId, postingAt, postingAt);
            }
        }
    }

    private static ApiException reversalWouldNegative(UUID voucherId, Instant postingAt,
                                                      Instant firstNegativeAt) {
        Map<String, Object> params = new java.util.LinkedHashMap<>();
        params.put(InventoryResponseKey.VOUCHER_ID.getKey(), voucherId.toString());
        params.put(InventoryResponseKey.POSTING_AT.getKey(),
            postingAt == null ? "" : postingAt.toString());
        params.put(InventoryResponseKey.FIRST_NEGATIVE_AT.getKey(),
            firstNegativeAt == null ? "" : firstNegativeAt.toString());
        return InventorySupport.unprocessable(InventoryErrorCode.ERR_REVERSAL_WOULD_NEGATIVE, params);
    }

    private void requireOpenPeriod(UUID tenantId, Instant postingAt) {
        if (postingAt == null) {
            return;
        }
        List<PeriodLock> locks = periodLocks.find(
                "tenantId = ?1 and unlockedAt is null and closedUntil >= ?2", tenantId, postingAt).list();
        if (!locks.isEmpty()) {
            throw InventorySupport.periodClosed(locks.get(0).closedUntil, postingAt);
        }
    }

    private void emitEvents(UUID tenantId, StockBalance balance, PostInput in) {
        if (in.voucherId() != null) {
            InventoryVoucher voucher = vouchers.findById(in.voucherId());
            List<InventoryVoucherLine> lines = voucherLines.find(
                "tenantId = ?1 and voucherId = ?2 order by lineNo asc",
                tenantId, in.voucherId()).list();
            outbox.publish(tenantId, InventoryOutboxPublisher.VOUCHER_POSTED, "VOUCHER", in.voucherId(),
                "voucher-posted:" + in.voucherId(),
                InventoryOutboxPublisher.voucherPostedPayload(tenantId, in, voucher, lines));
        }
        Sku sku = skus.findById(in.skuId());
        if (sku != null && sku.minQty != null && nz(balance.availableQty).compareTo(sku.minQty) <= 0) {
            outbox.publish(tenantId, InventoryOutboxPublisher.LOW_STOCK, "STOCK_BALANCE", balance.id,
                "low-stock:" + balance.id + ":" + in.voucherId(),
                InventoryOutboxPublisher.payload(tenantId, in.warehouseId(), in.skuId()));
        }
        if (in.lotId() != null) {
            Lot lot = lots.findById(in.lotId());
            if (lot != null && lot.expiryDate != null) {
                outbox.publish(tenantId, InventoryOutboxPublisher.LOT_NEAR_EXPIRY, "LOT", lot.id,
                    "near-expiry:" + lot.id + ":" + in.voucherId(),
                    InventoryOutboxPublisher.payload(tenantId, in.warehouseId(), in.skuId()));
            }
        }
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
