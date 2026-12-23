package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAuditEvent;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryMovementType;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.PeriodLockRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.ReverseRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.UnlockRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.PeriodLockDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.VoucherDto;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucher;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucherLine;
import com.vn9melody.openerp.plugins.inventory.entity.PeriodLock;
import com.vn9melody.openerp.plugins.inventory.entity.StockLedgerEntry;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherLineRepository;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherRepository;
import com.vn9melody.openerp.plugins.inventory.repository.PeriodLockRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** AC-12/AC-13/AC-14 — immutable posted vouchers, reversal with history check, period lock. */
@ApplicationScoped
public class ReversalService {

    private static final Set<InventoryVoucherType> OUTBOUND_VOUCHER_TYPES = Set.of(
        InventoryVoucherType.DELIVERY_OUT, InventoryVoucherType.INTERNAL_ISSUE,
        InventoryVoucherType.SUPPLIER_RETURN, InventoryVoucherType.DISPOSAL_OUT,
        InventoryVoucherType.OTHER_OUT, InventoryVoucherType.STOCKTAKE_LOSS,
        InventoryVoucherType.TRANSFER_OUT);

    @Inject InventoryTx tx;
    @Inject InventoryPermissionGuard guard;
    @Inject SodGuard sod;
    @Inject InventoryPostingService posting;
    @Inject InventoryOutboxPublisher outbox;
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
    PeriodLockRepository periodLocks;

    public VoucherDto reverse(UUID tenantId, UUID actorId, UUID id, ReverseRequest req) {
        if (req == null || req.reason() == null || req.reason().isBlank()) {
            throw InventorySupport.validation("reason", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        return tx.run(tenantId, () -> {
            InventoryVoucher original = require(tenantId, id);
            if (original.status != InventoryVoucherStatus.POSTED) {
                throw InventorySupport.conflict(InventoryErrorCode.ERR_VOUCHER_IMMUTABLE,
                    Map.of(InventoryResponseKey.VOUCHER_ID.getKey(), id.toString(),
                        InventoryResponseKey.STATUS.getKey(), original.status.name()));
            }
            Instant postingAt = req.postingAt() == null ? Instant.now() : req.postingAt();
            // Period lock: posting_at <= closed_until is rejected (DES-DB §2.4).
            posting.checkPeriod(tenantId, postingAt);
            sod.requireDistinct(original.createdBy, actorId, actorId, "REVERSE_VOUCHER");
            List<InventoryVoucherLine> originalLines = lines.find("tenantId = ?1 and voucherId = ?2",
                tenantId, original.id).list();
            UUID reversalWarehouseId = original.toWarehouseId != null
                ? original.toWarehouseId : original.fromWarehouseId;
            // BUG-736: the reversal sign follows the original voucher direction, not the
            // always-positive line base_qty. Inbound vouchers reverse with a negative
            // delta; outbound vouchers (issues, stocktake loss, transfer out) reverse with
            // a positive delta so stock is restored. The exact per-line delta mirrors the
            // original ledger entries (partial/QC receipts, multi-leg transfers). The
            // historical running-balance check (ERR_REVERSAL_WOULD_NEGATIVE) runs before
            // anything is persisted.
            boolean outbound = OUTBOUND_VOUCHER_TYPES.contains(original.voucherType);
            Map<UUID, List<StockLedgerEntry>> sourceEntriesByLine = new LinkedHashMap<>();
            for (InventoryVoucherLine line : originalLines) {
                List<StockLedgerEntry> sourceEntries =
                    posting.ledgerForVoucherLine(tenantId, original.id, line.id);
                sourceEntriesByLine.put(line.id, sourceEntries);
                for (StockLedgerEntry sourceEntry : sourceEntries) {
                    BigDecimal reversalDelta = nz(sourceEntry.qtyDelta).negate();
                    UUID entryWarehouse = sourceEntry.warehouseId != null
                        ? sourceEntry.warehouseId : reversalWarehouseId;
                    posting.checkReversalWouldNotNegative(tenantId, original.id, entryWarehouse,
                        sourceEntry.binId, sourceEntry.skuId, sourceEntry.lotId,
                        reversalDelta, postingAt);
                }
            }
            InventoryVoucher reversal = new InventoryVoucher();
            reversal.id = UUID.randomUUID();
            reversal.tenantId = tenantId;
            reversal.voucherNo = "REV-" + reversal.id.toString().substring(0, 8).toUpperCase(java.util.Locale.ROOT);
            reversal.voucherType = InventoryVoucherType.REVERSAL;
            reversal.status = InventoryVoucherStatus.POSTED;
            reversal.fromWarehouseId = original.fromWarehouseId;
            reversal.toWarehouseId = original.toWarehouseId;
            reversal.reversalOfId = original.id;
            reversal.referenceType = "REVERSAL";
            reversal.referenceId = original.id;
            reversal.createdBy = actorId;
            reversal.createdAt = Instant.now();
            reversal.postingAt = postingAt;
            reversal.postedAt = Instant.now();
            reversal.postedBy = actorId;
            vouchers.persist(reversal);
            int lineNo = 0;
            for (InventoryVoucherLine source : originalLines) {
                List<StockLedgerEntry> sourceEntries =
                    sourceEntriesByLine.getOrDefault(source.id, List.of());
                InventoryVoucherLine l = new InventoryVoucherLine();
                l.id = UUID.randomUUID();
                l.tenantId = tenantId;
                l.voucherId = reversal.id;
                l.lineNo = ++lineNo;
                l.skuId = source.skuId;
                l.uomId = source.uomId;
                BigDecimal sourceQty = source.qty == null ? BigDecimal.ZERO : source.qty.abs();
                BigDecimal sourceBase = source.baseQty == null ? BigDecimal.ZERO : source.baseQty.abs();
                l.qty = outbound ? sourceQty : sourceQty.negate();
                l.baseQty = outbound ? sourceBase : sourceBase.negate();
                l.lotId = source.lotId;
                l.binId = source.binId;
                lines.persist(l);
                int entryNo = 0;
                for (StockLedgerEntry sourceEntry : sourceEntries) {
                    entryNo++;
                    String idempotencyKey = sourceEntries.size() == 1
                        ? "reversal:" + l.id : "reversal:" + l.id + ":" + entryNo;
                    BigDecimal reversalDelta = nz(sourceEntry.qtyDelta).negate();
                    UUID entryWarehouse = sourceEntry.warehouseId != null
                        ? sourceEntry.warehouseId : reversalWarehouseId;
                    BigDecimal unitCost = sourceEntry.unitCost != null
                        ? sourceEntry.unitCost : source.unitCost;
                    posting.post(tenantId, actorId, new InventoryPostingService.PostInput(
                        entryWarehouse, sourceEntry.binId, sourceEntry.skuId, sourceEntry.lotId,
                        sourceEntry.serialId, reversalDelta, unitCost,
                        InventoryMovementType.REVERSAL, InventoryVoucherType.REVERSAL, reversal.id, l.id,
                        postingAt, "REVERSAL", original.voucherNo, original.id, source.id,
                        idempotencyKey));
                }
            }
            original.status = InventoryVoucherStatus.REVERSED;
            outbox.publish(tenantId, InventoryOutboxPublisher.VOUCHER_REVERSED, "VOUCHER", reversal.id,
                "voucher-reversed:" + reversal.id,
                InventoryOutboxPublisher.voucherReversedPayload(tenantId, reversal, original,
                    originalLines, reversal.postedAt));
            Map<String, Object> before = new LinkedHashMap<>();
            before.put(InventoryResponseKey.STATUS.getKey(), InventoryVoucherStatus.POSTED.name());
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.STATUS.getKey(), InventoryVoucherStatus.REVERSED.name());
            after.put(InventoryResponseKey.REVERSAL_ID.getKey(), reversal.id.toString());
            audit.record(tenantId, actorId, "VOUCHER", original.id, InventoryAuditEvent.REVERSE,
                before, after, req.reason().trim());
            return enricher.voucherDto(tenantId, reversal);
        });
    }

    public List<PeriodLockDto> listPeriods(UUID tenantId, int page, int size) {
        return tx.run(tenantId, () -> {
            List<PeriodLock> rows = periodLocks.find("tenantId = ?1 order by periodMonth desc", tenantId)
                .page(InventorySupport.page(page), InventorySupport.size(size)).list();
            return enricher.periodLockDtos(tenantId, rows);
        });
    }

    public long countPeriods(UUID tenantId) {
        return tx.run(tenantId, () -> periodLocks.count("tenantId", tenantId));
    }

    public PeriodLockDto closePeriod(UUID tenantId, UUID actorId, PeriodLockRequest req) {
        if (req == null || req.periodMonth() == null) {
            throw InventorySupport.validation(InventoryResponseKey.PERIOD_MONTH.getKey(),
                InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        if (req.closedUntil() == null) {
            throw InventorySupport.validation(InventoryResponseKey.CLOSED_UNTIL.getKey(),
                InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        return tx.run(tenantId, () -> {
            if (periodLocks.count("tenantId = ?1 and periodMonth = ?2", tenantId, req.periodMonth()) > 0) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_PERIOD_OVERLAP,
                    Map.of(InventoryResponseKey.PERIOD_MONTH.getKey(), req.periodMonth().toString()));
            }
            PeriodLock lock = new PeriodLock();
            lock.id = UUID.randomUUID();
            lock.tenantId = tenantId;
            lock.periodMonth = req.periodMonth();
            lock.closedUntil = req.closedUntil();
            lock.closedBy = actorId;
            lock.closedAt = Instant.now();
            periodLocks.persist(lock);
            outbox.publish(tenantId, InventoryOutboxPublisher.PERIOD_CLOSED, "PERIOD", lock.id,
                "period-closed:" + lock.id,
                Map.of(InventoryResponseKey.TENANT_ID.getKey(), tenantId.toString(),
                    InventoryResponseKey.PERIOD_MONTH.getKey(), lock.periodMonth.toString()));
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.PERIOD_MONTH.getKey(), lock.periodMonth.toString());
            after.put(InventoryResponseKey.CLOSED_UNTIL.getKey(), lock.closedUntil.toString());
            audit.record(tenantId, actorId, "PERIOD_LOCK", lock.id,
                InventoryAuditEvent.PERIOD_CLOSE, null, after, null);
            return enricher.periodLockDto(tenantId, lock);
        });
    }

    public PeriodLockDto unlockPeriod(UUID tenantId, UUID actorId, UUID id, UnlockRequest req) {
        // BUG-355: validate request before mutating so missing/invalid reason or checker
        // always returns the canonical error envelope (never 500 or a silent SoD bypass).
        String reason = req == null ? null : req.reason();
        if (reason == null || reason.isBlank()) {
            throw new ApiException(400, InventoryErrorCode.INV_PERIOD_UNLOCK_REASON_REQUIRED,
                "Unlock reason is required", Map.of(),
                List.of(new ApiFieldError(InventoryResponseKey.REASON.getKey(),
                    InventoryErrorCode.INV_PERIOD_UNLOCK_REASON_REQUIRED, Map.of())));
        }
        String rawChecker = req.checkerUserId();
        if (rawChecker == null || rawChecker.isBlank()) {
            throw InventorySupport.validation(InventoryResponseKey.CHECKER_USER_ID.getKey(),
                InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        UUID checker;
        try {
            checker = UUID.fromString(rawChecker.trim());
        } catch (IllegalArgumentException e) {
            throw InventorySupport.validation(InventoryResponseKey.CHECKER_USER_ID.getKey(),
                InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        UUID checkerUser = checker;
        return tx.run(tenantId, () -> {
            PeriodLock lock = periodLocks.findById(id);
            if (lock == null || !tenantId.equals(lock.tenantId)) {
                throw InventorySupport.notFound(InventoryErrorCode.INV_PERIOD_NOT_FOUND,
                    Map.of(InventoryResponseKey.ID.getKey(), String.valueOf(id)));
            }
            // SoD: checker must differ from closed_by (maker) AND from the caller (actor).
            if (checkerUser.equals(lock.closedBy) || checkerUser.equals(actorId)) {
                throw InventorySupport.sod(actorId, lock.closedBy, checkerUser, "UNLOCK_PERIOD");
            }
            Instant now = Instant.now();
            lock.unlockedAt = now;
            lock.unlockReason = reason.trim();
            lock.unlockApproverId = checkerUser;
            Map<String, Object> before = new LinkedHashMap<>();
            before.put(InventoryResponseKey.UNLOCKED_AT.getKey(), null);
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.UNLOCKED_AT.getKey(), now.toString());
            after.put(InventoryResponseKey.UNLOCK_APPROVER_ID.getKey(), checkerUser.toString());
            audit.record(tenantId, actorId, "PERIOD_LOCK", lock.id,
                InventoryAuditEvent.PERIOD_UNLOCK, before, after, reason.trim());
            return enricher.periodLockDto(tenantId, lock);
        });
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private InventoryVoucher require(UUID tenantId, UUID id) {
        InventoryVoucher v = vouchers.findById(id);
        if (v == null || !tenantId.equals(v.tenantId)) {
            throw InventorySupport.notFound(InventoryErrorCode.ERR_VOUCHER_NOT_FOUND,
                Map.of(InventoryResponseKey.VOUCHER_ID.getKey(), String.valueOf(id)));
        }
        return v;
    }
}
