package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** AC-12/AC-13 — immutable posted vouchers, reversal with history check, period lock. */
@ApplicationScoped
public class ReversalService {

    @Inject InventoryTx tx;
    @Inject InventoryPermissionGuard guard;
    @Inject SodGuard sod;
    @Inject InventoryPostingService posting;
    @Inject InventoryOutboxPublisher outbox;
    @Inject InventoryDtoEnricher enricher;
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
            // A legacy voucher may have posting_at = null. Fall back to posted_at, then
            // to Instant.MIN so every linked movement stays inside the history check.
            Instant originalPostingAt = original.postingAt != null ? original.postingAt
                : original.postedAt != null ? original.postedAt : Instant.MIN;
            sod.requireDistinct(original.createdBy, actorId, actorId, "REVERSE_VOUCHER");
            List<InventoryVoucherLine> originalLines = lines.find("tenantId = ?1 and voucherId = ?2",
                tenantId, original.id).list();
            for (InventoryVoucherLine line : originalLines) {
                BigDecimal reversalQty = line.baseQty.negate();
                BigDecimal running = line.baseQty;
                List<StockLedgerEntry> after = posting.ledgerForVoucher(tenantId, original.id).stream()
                    .filter(e -> line.skuId.equals(e.skuId) && e.postingAt != null
                        && e.postingAt.isAfter(originalPostingAt))
                    .toList();
                for (StockLedgerEntry entry : after) {
                    running = running.add(entry.qtyDelta);
                    if (running.signum() < 0) {
                        throw InventorySupport.unprocessable(InventoryErrorCode.ERR_REVERSAL_WOULD_NEGATIVE,
                            Map.of(InventoryResponseKey.VOUCHER_ID.getKey(), id.toString(),
                                InventoryResponseKey.POSTING_AT.getKey(), postingAt.toString(),
                                "first_negative_at", entry.postingAt.toString()));
                    }
                }
                if (reversalQty.signum() == 0) {
                    continue;
                }
            }
            InventoryVoucher reversal = new InventoryVoucher();
            reversal.id = UUID.randomUUID();
            reversal.tenantId = tenantId;
            reversal.voucherNo = "REV-" + reversal.id.toString().substring(0, 8).toUpperCase();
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
                InventoryVoucherLine l = new InventoryVoucherLine();
                l.id = UUID.randomUUID();
                l.tenantId = tenantId;
                l.voucherId = reversal.id;
                l.lineNo = ++lineNo;
                l.skuId = source.skuId;
                l.uomId = source.uomId;
                l.qty = source.qty.negate();
                l.baseQty = source.baseQty.negate();
                l.lotId = source.lotId;
                l.binId = source.binId;
                lines.persist(l);
                posting.post(tenantId, actorId, new InventoryPostingService.PostInput(
                    original.toWarehouseId != null ? original.toWarehouseId : original.fromWarehouseId,
                    source.binId, source.skuId, source.lotId, null, l.baseQty, source.unitCost,
                    InventoryMovementType.REVERSAL, InventoryVoucherType.REVERSAL, reversal.id, l.id,
                    postingAt, "REVERSAL", original.voucherNo, original.id, source.id,
                    "reversal:" + l.id));
            }
            original.status = InventoryVoucherStatus.REVERSED;
            outbox.publish(tenantId, InventoryOutboxPublisher.VOUCHER_REVERSED, "VOUCHER", reversal.id,
                "voucher-reversed:" + reversal.id,
                InventoryOutboxPublisher.payload(tenantId, original.toWarehouseId, null));
            return enricher.voucherDto(tenantId, reversal);
        });
    }

    public List<PeriodLockDto> listPeriods(UUID tenantId, int page, int size) {
        return tx.run(tenantId, () -> enricher.periodLockDtos(periodLocks.find("tenantId", tenantId)
            .page(InventorySupport.page(page), InventorySupport.size(size)).list()));
    }

    public long countPeriods(UUID tenantId) {
        return tx.run(tenantId, () -> periodLocks.count("tenantId", tenantId));
    }

    public PeriodLockDto closePeriod(UUID tenantId, UUID actorId, PeriodLockRequest req) {
        return tx.run(tenantId, () -> {
            if (req.periodMonth() == null || req.closedUntil() == null) {
                throw InventorySupport.validation(InventoryResponseKey.PERIOD_MONTH.getKey(),
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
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
            return enricher.periodLockDto(lock);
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
            // The actor is allowed to be the maker (maker requests, another user approves).
            if (checkerUser.equals(lock.closedBy) || checkerUser.equals(actorId)) {
                throw InventorySupport.sod(actorId, lock.closedBy, checkerUser, "UNLOCK_PERIOD");
            }
            lock.unlockedAt = Instant.now();
            lock.unlockReason = reason;
            lock.unlockApproverId = checkerUser;
            return enricher.periodLockDto(lock);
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

}
