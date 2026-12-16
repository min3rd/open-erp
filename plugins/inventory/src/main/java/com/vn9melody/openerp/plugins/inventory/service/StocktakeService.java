package com.vn9melody.openerp.plugins.inventory.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryMovementType;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventoryStocktakeStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CountLine;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CountRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryRequestDtos.CreateStocktakeRequest;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.StocktakeLineDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.StocktakeSessionDto;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.VoucherDto;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucher;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucherLine;
import com.vn9melody.openerp.plugins.inventory.entity.StockBalance;
import com.vn9melody.openerp.plugins.inventory.entity.StocktakeLine;
import com.vn9melody.openerp.plugins.inventory.entity.StocktakeSession;
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.repository.SkuRepository;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherLineRepository;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherRepository;
import com.vn9melody.openerp.plugins.inventory.repository.StockBalanceRepository;
import com.vn9melody.openerp.plugins.inventory.repository.StocktakeLineRepository;
import com.vn9melody.openerp.plugins.inventory.repository.StocktakeSessionRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** AC-11 — stocktake snapshot, blind count (no system_qty field), gain/loss posting. */
@ApplicationScoped
public class StocktakeService {

    @Inject InventoryTx tx;
    @Inject InventoryPermissionGuard guard;
    @Inject SodGuard sod;
    @Inject InventoryPostingService posting;
    @Inject InventoryDtoEnricher enricher;
    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryVoucherRepository vouchers;
    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryVoucherLineRepository voucherLines;
    @Inject
    @PersistenceUnit("pu-inventory")
    StocktakeSessionRepository sessions;
    @Inject
    @PersistenceUnit("pu-inventory")
    StocktakeLineRepository stocktakeLines;
    @Inject
    @PersistenceUnit("pu-inventory")
    StockBalanceRepository balances;
    @Inject
    @PersistenceUnit("pu-inventory")
    SkuRepository skus;
    @Inject ObjectMapper objectMapper;

    public List<StocktakeSessionDto> list(UUID tenantId, String status, UUID warehouseId, int page, int size) {
        return tx.run(tenantId, () -> {
            List<StocktakeSession> rows = sessions.find(
                    "tenantId = ?1 and (?2 is null or status = ?2) and (?3 is null or warehouseId = ?3)",
                    tenantId, status == null ? null : InventoryStocktakeStatus.valueOf(status.toUpperCase()),
                    warehouseId)
                .page(InventorySupport.page(page), InventorySupport.size(size)).list();
            return enricher.stocktakeDtos(tenantId, rows);
        });
    }

    public long count(UUID tenantId, String status, UUID warehouseId) {
        return tx.run(tenantId, () -> sessions.count(
            "tenantId = ?1 and (?2 is null or status = ?2) and (?3 is null or warehouseId = ?3)",
            tenantId, status == null ? null : InventoryStocktakeStatus.valueOf(status.toUpperCase()),
            warehouseId));
    }

    public StocktakeSessionDto create(UUID tenantId, UUID actorId, CreateStocktakeRequest req) {
        return tx.run(tenantId, () -> {
            Warehouse wh = guard.requireWarehouse(tenantId,
                InventorySupport.requireUuid(req.warehouseId(), "warehouse_id"));
            StocktakeSession session = new StocktakeSession();
            session.id = UUID.randomUUID();
            session.tenantId = tenantId;
            session.sessionNo = wh.stocktakePrefix + "-" + session.id.toString().substring(0, 8).toUpperCase();
            session.warehouseId = wh.id;
            session.scopeType = req.scopeType() == null ? "FULL" : req.scopeType().toUpperCase();
            session.binIds = req.binIds() == null ? null : objectMapper.valueToTree(req.binIds());
            session.categoryIds = req.categoryIds() == null ? null : objectMapper.valueToTree(req.categoryIds());
            session.status = InventoryStocktakeStatus.DRAFT;
            session.blindCount = Boolean.TRUE.equals(req.blindCount());
            session.freezeBins = Boolean.TRUE.equals(req.freezeBins());
            session.employeeIds = req.employeeIds() == null ? null : objectMapper.valueToTree(req.employeeIds());
            session.createdBy = actorId;
            session.createdAt = Instant.now();
            sessions.persist(session);
            return enricher.stocktakeDto(tenantId, session);
        });
    }

    public StocktakeSessionDto start(UUID tenantId, UUID id) {
        return tx.run(tenantId, () -> {
            StocktakeSession session = require(tenantId, id);
            if (session.status != InventoryStocktakeStatus.DRAFT) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_STOCKTAKE_INVALID_STATE,
                    Map.of(InventoryResponseKey.SESSION_ID.getKey(), id.toString()));
            }
            Instant snapshotAt = Instant.now();
            session.snapshotAt = snapshotAt;
            session.status = InventoryStocktakeStatus.COUNTING;
            for (StockBalance balance : balances.find("tenantId = ?1 and warehouseId = ?2",
                tenantId, session.warehouseId).list()) {
                StocktakeLine line = new StocktakeLine();
                line.id = UUID.randomUUID();
                line.tenantId = tenantId;
                line.sessionId = session.id;
                line.skuId = balance.skuId;
                line.lotId = balance.lotId;
                line.binId = balance.binId;
                line.systemQty = balance.onHandQty == null ? BigDecimal.ZERO : balance.onHandQty;
                line.countedQty = BigDecimal.ZERO;
                line.recountCount = 0;
                line.status = "COUNTING";
                stocktakeLines.persist(line);
            }
            return enricher.stocktakeDto(tenantId, session);
        });
    }

    public List<StocktakeLineDto> lines(UUID tenantId, UUID id, int page, int size) {
        return tx.run(tenantId, () -> {
            StocktakeSession session = require(tenantId, id);
            boolean blind = session.blindCount && session.status == InventoryStocktakeStatus.COUNTING;
            List<StocktakeLine> pageRows = stocktakeLines
                .find("tenantId = ?1 and sessionId = ?2", tenantId, session.id)
                .page(InventorySupport.page(page), InventorySupport.size(size)).list();
            // DEF-RW-09: show a readable SKU code instead of a bare UUID in blind-count UI.
            java.util.Set<UUID> skuIds = pageRows.stream().map(l -> l.skuId)
                .filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toSet());
            java.util.Map<UUID, String> codes = new java.util.HashMap<>();
            if (!skuIds.isEmpty()) {
                for (Sku s : skus.find("tenantId = ?1 and id in ?2", tenantId, skuIds).list()) {
                    codes.put(s.id, s.skuCode);
                }
            }
            return pageRows.stream()
                .map(line -> new StocktakeLineDto(line.id, line.skuId, codes.get(line.skuId),
                    line.lotId, line.binId,
                    blind ? null : line.systemQty, line.countedQty,
                    blind ? null : line.countedQty.subtract(line.systemQty)))
                .toList();
        });
    }

    public long countLines(UUID tenantId, UUID id) {
        return tx.run(tenantId, () -> {
            StocktakeSession session = require(tenantId, id);
            return stocktakeLines.count("tenantId = ?1 and sessionId = ?2", tenantId, session.id);
        });
    }

    public StocktakeSessionDto count(UUID tenantId, UUID id, CountRequest req) {
        return tx.run(tenantId, () -> {
            StocktakeSession session = require(tenantId, id);
            if (session.status != InventoryStocktakeStatus.COUNTING) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_STOCKTAKE_NOT_COUNTING,
                    Map.of(InventoryResponseKey.SESSION_ID.getKey(), id.toString()));
            }
            if (req.lines() == null || req.lines().isEmpty()) {
                throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            for (CountLine line : req.lines()) {
                StocktakeLine target = requireLine(tenantId, line.lineId());
                target.countedQty = line.countedQty() == null ? BigDecimal.ZERO : line.countedQty();
                target.recountCount = target.recountCount + 1;
                target.countedAt = Instant.now();
                target.status = "RECOUNT";
            }
            return enricher.stocktakeDto(tenantId, session);
        });
    }

    public StocktakeSessionDto review(UUID tenantId, UUID id) {
        return tx.run(tenantId, () -> {
            StocktakeSession session = require(tenantId, id);
            if (session.status != InventoryStocktakeStatus.COUNTING) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_STOCKTAKE_INVALID_STATE,
                    Map.of(InventoryResponseKey.SESSION_ID.getKey(), id.toString()));
            }
            session.status = InventoryStocktakeStatus.REVIEWING;
            for (StocktakeLine line : stocktakeLines.find("tenantId = ?1 and sessionId = ?2",
                tenantId, session.id).list()) {
                line.status = "REVIEWED";
            }
            return enricher.stocktakeDto(tenantId, session);
        });
    }

    public StocktakeSessionDto approve(UUID tenantId, UUID actorId, UUID id, Boolean thresholdCheck) {
        return tx.run(tenantId, () -> {
            StocktakeSession session = require(tenantId, id);
            if (session.status != InventoryStocktakeStatus.REVIEWING) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_STOCKTAKE_INVALID_STATE,
                    Map.of(InventoryResponseKey.SESSION_ID.getKey(), id.toString()));
            }
            sod.requireDistinct(session.createdBy, actorId, actorId, "APPROVE_STOCKTAKE");
            posting.checkPeriod(tenantId, Instant.now());
            for (StocktakeLine line : stocktakeLines.find("tenantId = ?1 and sessionId = ?2",
                tenantId, session.id).list()) {
                BigDecimal variance = line.countedQty.subtract(line.systemQty);
                if (variance.signum() == 0) {
                    line.status = "RECONCILED";
                    continue;
                }
                if (Boolean.TRUE.equals(thresholdCheck) && variance.abs().compareTo(BigDecimal.ONE) > 0) {
                    throw InventorySupport.unprocessable(InventoryErrorCode.INV_VARIANCE_THRESHOLD,
                        Map.of(InventoryResponseKey.VARIANCE_QTY.getKey(), variance.toPlainString(),
                            InventoryResponseKey.LINE_ID.getKey(), line.id.toString()));
                }
                InventoryVoucherType type = variance.signum() > 0
                    ? InventoryVoucherType.STOCKTAKE_GAIN : InventoryVoucherType.STOCKTAKE_LOSS;
                InventoryVoucher v = new InventoryVoucher();
                v.id = UUID.randomUUID();
                v.tenantId = tenantId;
                v.voucherNo = type.name() + "-" + v.id.toString().substring(0, 8).toUpperCase();
                v.voucherType = type;
                v.status = InventoryVoucherStatus.POSTED;
                v.fromWarehouseId = session.warehouseId;
                v.referenceType = "STOCKTAKE";
                v.referenceId = session.id;
                v.createdBy = actorId;
                v.createdAt = Instant.now();
                v.postedAt = Instant.now();
                v.postedBy = actorId;
                v.postingAt = Instant.now();
                vouchers.persist(v);
                InventoryVoucherLine vl = new InventoryVoucherLine();
                vl.id = UUID.randomUUID();
                vl.tenantId = tenantId;
                vl.voucherId = v.id;
                vl.lineNo = 1;
                vl.skuId = line.skuId;
                vl.uomId = new UUID(0L, 0L);
                vl.qty = variance.abs();
                vl.baseQty = variance.abs().setScale(6, RoundingMode.HALF_UP);
                vl.lotId = line.lotId;
                vl.binId = line.binId;
                voucherLines.persist(vl);
                posting.post(tenantId, actorId, new InventoryPostingService.PostInput(
                    session.warehouseId, line.binId, line.skuId, line.lotId, null, variance,
                    null, variance.signum() > 0 ? InventoryMovementType.STOCKTAKE_GAIN
                        : InventoryMovementType.STOCKTAKE_LOSS,
                    type, v.id, vl.id, Instant.now(), "STOCKTAKE", session.sessionNo, session.id, null,
                    "stocktake:" + line.id));
                line.status = "RECONCILED";
            }
            session.status = InventoryStocktakeStatus.POSTED;
            return enricher.stocktakeDto(tenantId, session);
        });
    }

    public List<VoucherDto> vouchers(UUID tenantId, UUID sessionId) {
        return tx.run(tenantId, () -> {
            List<InventoryVoucher> rows = vouchers.find(
                "tenantId = ?1 and referenceId = ?2", tenantId, sessionId).list();
            return enricher.voucherDtos(tenantId, rows);
        });
    }

    private StocktakeSession require(UUID tenantId, UUID id) {
        StocktakeSession session = sessions.findById(id);
        if (session == null || !tenantId.equals(session.tenantId)) {
            throw InventorySupport.notFound(InventoryErrorCode.INV_STOCKTAKE_NOT_FOUND,
                Map.of(InventoryResponseKey.SESSION_ID.getKey(), String.valueOf(id)));
        }
        return session;
    }

    private StocktakeLine requireLine(UUID tenantId, UUID id) {
        StocktakeLine line = stocktakeLines.findById(id);
        if (line == null || !tenantId.equals(line.tenantId)) {
            throw InventorySupport.notFound(InventoryErrorCode.INV_STOCKTAKE_LINE_NOT_FOUND,
                Map.of(InventoryResponseKey.LINE_ID.getKey(), String.valueOf(id)));
        }
        return line;
    }

}
