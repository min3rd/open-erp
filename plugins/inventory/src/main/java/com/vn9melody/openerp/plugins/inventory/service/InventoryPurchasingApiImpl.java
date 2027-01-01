package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryPurchasingApi;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucher;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucherLine;
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.StockBalance;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherLineRepository;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuRepository;
import com.vn9melody.openerp.plugins.inventory.repository.StockBalanceRepository;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * In-process implementation of {@link InventoryPurchasingApi} (Sprint 15 / TASK-831).
 */
@ApplicationScoped
public class InventoryPurchasingApiImpl implements InventoryPurchasingApi {

    private static final String REF_PURCHASE_ORDER = "PURCHASE_ORDER";
    private static final String REF_PURCHASE_RETURN = "PURCHASE_RETURN";
    private static final Set<Integer> ALLOWED_SIZES = Set.of(20, 50, 100, 200);

    @Inject InventoryInProcessSupport support;
    @Inject @PersistenceUnit("pu-inventory") SkuRepository skus;
    @Inject @PersistenceUnit("pu-inventory") StockBalanceRepository balances;
    @Inject @PersistenceUnit("pu-inventory") InventoryVoucherRepository vouchers;
    @Inject @PersistenceUnit("pu-inventory") InventoryVoucherLineRepository voucherLines;

    @Override
    @Transactional(TxType.MANDATORY)
    public PageResult<BelowMinSkuItem> listBelowMinSkus(UUID warehouseId, int page, int size) {
        support.requireActive();
        UUID tenantId = support.tenantId();
        int safePage = Math.max(0, page);
        int safeSize = ALLOWED_SIZES.contains(size) ? size : 100;
        return TenantContextBridge.withTenant(tenantId, () -> {
            List<Warehouse> scoped = warehouseId != null
                    ? List.of(support.requireWarehouse(tenantId, warehouseId))
                    : support.scopeWarehouses(tenantId);
            if (scoped.isEmpty()) {
                return PageResult.empty(safePage, safeSize);
            }
            List<Sku> activeSkus = skus.list("tenantId = ?1 and isActive = true", tenantId);
            List<BelowMinSkuItem> hits = new ArrayList<>();
            for (Warehouse wh : scoped) {
                Map<UUID, BigDecimal> availBySku = new HashMap<>();
                Map<UUID, BigDecimal> incomingBySku = new HashMap<>();
                List<StockBalance> whBalances = balances.list(
                        "tenantId = ?1 and warehouseId = ?2", tenantId, wh.id);
                for (StockBalance bal : whBalances) {
                    availBySku.merge(bal.skuId, nz(bal.availableQty), BigDecimal::add);
                    incomingBySku.merge(bal.skuId, nz(bal.incomingQty), BigDecimal::add);
                }
                for (Sku sku : activeSkus) {
                    BigDecimal minQty = nz(sku.minQty);
                    if (minQty.compareTo(BigDecimal.ZERO) <= 0) {
                        continue;
                    }
                    BigDecimal avail = availBySku.getOrDefault(sku.id, BigDecimal.ZERO);
                    BigDecimal incoming = incomingBySku.getOrDefault(sku.id, BigDecimal.ZERO);
                    if (avail.add(incoming).compareTo(minQty) < 0) {
                        BigDecimal target = nz(sku.maxQty).compareTo(minQty) > 0 ? sku.maxQty : minQty;
                        BigDecimal suggested = target.subtract(avail.add(incoming)).max(BigDecimal.ONE);
                        hits.add(new BelowMinSkuItem(
                                sku.id, sku.skuCode, sku.name, "UNIT",
                                wh.id, wh.code, avail, incoming, minQty, target, suggested));
                    }
                }
            }
            hits.sort(Comparator.comparing(BelowMinSkuItem::skuCode)
                    .thenComparing(BelowMinSkuItem::warehouseCode));
            int total = hits.size();
            int from = Math.min(safePage * safeSize, total);
            int to = Math.min(from + safeSize, total);
            return PageResult.of(hits.subList(from, to), safePage, safeSize, total);
        });
    }

    @Override
    @Transactional(TxType.MANDATORY)
    public IncomingSyncResult syncPurchaseIncoming(PurchaseIncomingCommand command) {
        support.requireActive();
        UUID tenantId = support.tenantId();
        UUID actorId = support.actorId();
        if (command == null || command.poId() == null) {
            throw InventorySupport.validation("po_id", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        return TenantContextBridge.withTenant(tenantId, () -> {
            UUID voucherId = UUID.nameUUIDFromBytes(
                    ("pur-incoming:" + tenantId + ":" + command.poId()).getBytes(StandardCharsets.UTF_8));
            InventoryVoucher existing = vouchers.findById(voucherId);
            if (existing != null) {
                return new IncomingSyncResult(existing.id, existing.status.name());
            }
            InventoryVoucher voucher = new InventoryVoucher();
            voucher.id = voucherId;
            voucher.tenantId = tenantId;
            voucher.voucherNo = "GR-" + command.poCode();
            voucher.voucherType = InventoryVoucherType.PURCHASE_IN;
            voucher.status = InventoryVoucherStatus.DRAFT;
            voucher.toWarehouseId = command.warehouseId();
            voucher.referenceType = REF_PURCHASE_ORDER;
            voucher.referenceCode = command.poCode();
            voucher.referenceId = command.poId();
            voucher.createdBy = actorId;
            voucher.createdAt = Instant.now();
            vouchers.persist(voucher);
            int lineNo = 1;
            if (command.lines() != null) {
                for (IncomingLine line : command.lines()) {
                    InventoryVoucherLine vl = new InventoryVoucherLine();
                    vl.id = UUID.randomUUID();
                    vl.tenantId = tenantId;
                    vl.voucherId = voucher.id;
                    vl.lineNo = lineNo++;
                    vl.skuId = line.skuId();
                    vl.qty = line.qty();
                    vl.baseQty = line.qty();
                    vl.expectedQty = line.qty();
                    vl.unitCost = BigDecimal.ZERO;
                    voucherLines.persist(vl);
                }
            }
            return new IncomingSyncResult(voucher.id, voucher.status.name());
        });
    }

    @Override
    @Transactional(TxType.MANDATORY)
    public void cancelPurchaseIncoming(UUID poId, String reason) {
        support.requireActive();
        UUID tenantId = support.tenantId();
        if (poId == null) {
            return;
        }
        TenantContextBridge.withTenant(tenantId, () -> {
            UUID voucherId = UUID.nameUUIDFromBytes(
                    ("pur-incoming:" + tenantId + ":" + poId).getBytes(StandardCharsets.UTF_8));
            InventoryVoucher existing = vouchers.findById(voucherId);
            if (existing != null && existing.status == InventoryVoucherStatus.DRAFT) {
                existing.status = InventoryVoucherStatus.CANCELLED;
            }
            return null;
        });
    }

    @Override
    @Transactional(TxType.MANDATORY)
    public SupplierReturnVoucherResult createSupplierReturn(SupplierReturnCommand command) {
        support.requireActive();
        UUID tenantId = support.tenantId();
        UUID actorId = support.actorId();
        if (command == null || command.returnId() == null) {
            throw InventorySupport.validation("return_id", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        return TenantContextBridge.withTenant(tenantId, () -> {
            UUID voucherId = UUID.nameUUIDFromBytes(
                    ("pur-return:" + tenantId + ":" + command.returnId()).getBytes(StandardCharsets.UTF_8));
            InventoryVoucher existing = vouchers.findById(voucherId);
            if (existing != null) {
                return new SupplierReturnVoucherResult(existing.id, existing.voucherNo, existing.status.name());
            }
            InventoryVoucher voucher = new InventoryVoucher();
            voucher.id = voucherId;
            voucher.tenantId = tenantId;
            voucher.voucherNo = "SR-" + command.returnCode();
            voucher.voucherType = InventoryVoucherType.SUPPLIER_RETURN;
            voucher.status = InventoryVoucherStatus.DRAFT;
            voucher.fromWarehouseId = command.warehouseId();
            voucher.referenceType = REF_PURCHASE_RETURN;
            voucher.referenceCode = command.returnCode();
            voucher.referenceId = command.returnId();
            voucher.parentVoucherId = command.grVoucherId();
            voucher.createdBy = actorId;
            voucher.createdAt = Instant.now();
            vouchers.persist(voucher);
            int lineNo = 1;
            if (command.lines() != null) {
                for (SupplierReturnLine line : command.lines()) {
                    InventoryVoucherLine vl = new InventoryVoucherLine();
                    vl.id = UUID.randomUUID();
                    vl.tenantId = tenantId;
                    vl.voucherId = voucher.id;
                    vl.lineNo = lineNo++;
                    vl.skuId = line.skuId();
                    vl.qty = line.qty();
                    vl.baseQty = line.qty();
                    vl.unitCost = BigDecimal.ZERO;
                    vl.note = line.conditionCode();
                    voucherLines.persist(vl);
                }
            }
            return new SupplierReturnVoucherResult(voucher.id, voucher.voucherNo, voucher.status.name());
        });
    }

    @Override
    @Transactional(TxType.MANDATORY)
    public LandedCostApplyResult applyLandedCost(LandedCostApplyCommand command) {
        support.requireActive();
        UUID tenantId = support.tenantId();
        if (command == null || command.lines() == null || command.lines().isEmpty()) {
            return new LandedCostApplyResult(true, 0, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        return TenantContextBridge.withTenant(tenantId, () -> {
            BigDecimal totalStock = BigDecimal.ZERO;
            BigDecimal totalCogs = BigDecimal.ZERO;
            int updated = 0;
            for (LandedCostLine line : command.lines()) {
                BigDecimal amount = nz(line.allocatedAmount());
                List<StockBalance> skuBalances = line.skuId() == null ? List.of()
                        : balances.list("tenantId = ?1 and skuId = ?2", tenantId, line.skuId());
                BigDecimal onHand = skuBalances.stream()
                        .map(b -> nz(b.onHandQty))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                if (onHand.compareTo(BigDecimal.ZERO) > 0) {
                    totalStock = totalStock.add(amount);
                    StockBalance first = skuBalances.get(0);
                    first.stockValue = nz(first.stockValue).add(amount).setScale(2, RoundingMode.HALF_UP);
                    if (nz(first.onHandQty).compareTo(BigDecimal.ZERO) > 0) {
                        first.avcoCost = first.stockValue.divide(first.onHandQty, 4, RoundingMode.HALF_UP);
                    }
                    first.updatedAt = Instant.now();
                    updated++;
                } else {
                    totalCogs = totalCogs.add(amount);
                }
            }
            return new LandedCostApplyResult(true, updated,
                    totalStock.setScale(2, RoundingMode.HALF_UP),
                    totalCogs.setScale(2, RoundingMode.HALF_UP));
        });
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
