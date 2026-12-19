package com.vn9melody.openerp.plugins.inventory.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ApiFieldError;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAuditEvent;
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
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.StockBalance;
import com.vn9melody.openerp.plugins.inventory.entity.StocktakeLine;
import com.vn9melody.openerp.plugins.inventory.entity.StocktakeSession;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.entity.WarehouseBin;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherLineRepository;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SkuRepository;
import com.vn9melody.openerp.plugins.inventory.repository.StockBalanceRepository;
import com.vn9melody.openerp.plugins.inventory.repository.StocktakeLineRepository;
import com.vn9melody.openerp.plugins.inventory.repository.StocktakeSessionRepository;
import com.vn9melody.openerp.plugins.inventory.repository.WarehouseBinRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** AC-11 / AC-12 — stocktake snapshot, blind count (no system_qty/variance), gain/loss posting. */
@ApplicationScoped
public class StocktakeService {

    @Inject InventoryTx tx;
    @Inject InventoryPermissionGuard guard;
    @Inject SodGuard sod;
    @Inject InventoryPostingService posting;
    @Inject InventoryDtoEnricher enricher;
    @Inject InventoryAuditTrail audit;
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
    @Inject
    @PersistenceUnit("pu-inventory")
    WarehouseBinRepository bins;
    @Inject ObjectMapper objectMapper;

    public List<StocktakeSessionDto> list(UUID tenantId, String status, UUID warehouseId, int page, int size) {
        return tx.run(tenantId, () -> {
            List<StocktakeSession> rows = sessions.find(
                    "tenantId = ?1 and (?2 is null or status = ?2) and (?3 is null or warehouseId = ?3)",
                    tenantId, parseStatus(status), warehouseId)
                .page(InventorySupport.page(page), InventorySupport.size(size)).list();
            return enricher.stocktakeDtos(tenantId, rows);
        });
    }

    public long count(UUID tenantId, String status, UUID warehouseId) {
        return tx.run(tenantId, () -> sessions.count(
            "tenantId = ?1 and (?2 is null or status = ?2) and (?3 is null or warehouseId = ?3)",
            tenantId, parseStatus(status), warehouseId));
    }

    private static InventoryStocktakeStatus parseStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return InventoryStocktakeStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw InventorySupport.validation("status",
                InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
    }

    public StocktakeSessionDto create(UUID tenantId, UUID actorId, CreateStocktakeRequest req) {
        return tx.run(tenantId, () -> {
            Warehouse wh = guard.requireWarehouse(tenantId,
                InventorySupport.requireUuid(req.warehouseId(), "warehouse_id"));
            String scopeType = req.scopeType() == null || req.scopeType().isBlank()
                ? "FULL" : req.scopeType().trim().toUpperCase(Locale.ROOT);
            if (!"FULL".equals(scopeType) && !"CYCLE".equals(scopeType)) {
                throw InventorySupport.validation("scope_type",
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            if (req.binIds() != null) {
                for (UUID binId : req.binIds()) {
                    WarehouseBin bin = binId == null ? null : bins.findById(binId);
                    if (bin == null || !tenantId.equals(bin.tenantId)
                        || !wh.id.equals(bin.warehouseId)) {
                        Map<String, Object> params = new LinkedHashMap<>();
                        params.put(InventoryResponseKey.BIN_ID.getKey(), String.valueOf(binId));
                        params.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), wh.id.toString());
                        throw InventorySupport.fieldError(400, InventoryErrorCode.INV_BIN_WAREHOUSE_MISMATCH,
                            "Bin does not belong to the warehouse", "bin_ids", params);
                    }
                    if (bin.isFrozen) {
                        Map<String, Object> params = new LinkedHashMap<>();
                        params.put(InventoryResponseKey.BIN_ID.getKey(), bin.id.toString());
                        params.put(InventoryResponseKey.BIN_CODE.getKey(), bin.code == null ? "" : bin.code);
                        params.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), wh.id.toString());
                        throw InventorySupport.fieldError(409, InventoryErrorCode.INV_BIN_FROZEN,
                            "The bin is frozen and cannot be used", "bin_ids", params);
                    }
                }
            }
            StocktakeSession session = new StocktakeSession();
            session.id = UUID.randomUUID();
            session.tenantId = tenantId;
            session.sessionNo = wh.stocktakePrefix + "-" + session.id.toString().substring(0, 8).toUpperCase(Locale.ROOT);
            session.warehouseId = wh.id;
            session.scopeType = scopeType;
            session.binIds = req.binIds() == null ? null : objectMapper.valueToTree(req.binIds());
            session.categoryIds = req.categoryIds() == null ? null : objectMapper.valueToTree(req.categoryIds());
            session.status = InventoryStocktakeStatus.DRAFT;
            session.blindCount = Boolean.TRUE.equals(req.blindCount());
            session.freezeBins = Boolean.TRUE.equals(req.freezeBins());
            session.employeeIds = req.employeeIds() == null ? null : objectMapper.valueToTree(req.employeeIds());
            session.createdBy = actorId;
            session.createdAt = Instant.now();
            sessions.persist(session);
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.SESSION_NO.getKey(), session.sessionNo);
            after.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), wh.id.toString());
            after.put(InventoryResponseKey.SCOPE_TYPE.getKey(), scopeType);
            audit.record(tenantId, actorId, "STOCKTAKE_SESSION", session.id,
                InventoryAuditEvent.CREATE, null, after, null);
            return enricher.stocktakeDto(tenantId, session);
        });
    }

    public StocktakeSessionDto start(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            StocktakeSession session = require(tenantId, id);
            if (session.status != InventoryStocktakeStatus.DRAFT) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_STOCKTAKE_INVALID_STATE,
                    Map.of(InventoryResponseKey.SESSION_ID.getKey(), id.toString(),
                        InventoryResponseKey.CURRENT_STATUS.getKey(), session.status.name()));
            }
            guard.requireWarehouse(tenantId, session.warehouseId);
            Instant snapshotAt = Instant.now();
            List<UUID> binFilter = InventorySupport.uuidList(session.binIds);
            List<UUID> categoryFilter = InventorySupport.uuidList(session.categoryIds);
            Set<UUID> categorySkuIds = new HashSet<>();
            if (!categoryFilter.isEmpty()) {
                for (Sku sku : skus.find("tenantId = ?1 and categoryId in ?2", tenantId, categoryFilter).list()) {
                    categorySkuIds.add(sku.id);
                }
            }
            List<StockBalance> warehouseBalances = balances.find(
                "tenantId = ?1 and warehouseId = ?2 order by id", tenantId, session.warehouseId).list();
            Set<UUID> balanceBinIds = new HashSet<>();
            for (StockBalance balance : warehouseBalances) {
                if (balance.binId != null) {
                    balanceBinIds.add(balance.binId);
                }
            }
            Map<UUID, WarehouseBin> binMap = new HashMap<>();
            if (!balanceBinIds.isEmpty()) {
                for (WarehouseBin bin : bins.find("tenantId = ?1 and id in ?2", tenantId, balanceBinIds).list()) {
                    binMap.put(bin.id, bin);
                }
            }
            int lineCount = 0;
            for (StockBalance balance : warehouseBalances) {
                if (!binFilter.isEmpty()
                    && (balance.binId == null || !binFilter.contains(balance.binId))) {
                    continue;
                }
                if (!categoryFilter.isEmpty()
                    && (balance.skuId == null || !categorySkuIds.contains(balance.skuId))) {
                    continue;
                }
                WarehouseBin bin = balance.binId == null ? null : binMap.get(balance.binId);
                if (bin != null && bin.isFrozen) {
                    continue;
                }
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
                lineCount++;
            }
            session.snapshotAt = snapshotAt;
            session.status = InventoryStocktakeStatus.COUNTING;
            Map<String, Object> before = new LinkedHashMap<>();
            before.put(InventoryResponseKey.STATUS.getKey(), InventoryStocktakeStatus.DRAFT.name());
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.STATUS.getKey(), InventoryStocktakeStatus.COUNTING.name());
            after.put(InventoryResponseKey.SNAPSHOT_AT_NAME.getKey(), snapshotAt.toString());
            after.put(InventoryResponseKey.LINES.getKey(), lineCount);
            audit.record(tenantId, actorId, "STOCKTAKE_SESSION", session.id,
                InventoryAuditEvent.UPDATE, before, after, null);
            return enricher.stocktakeDto(tenantId, session);
        });
    }

    public List<StocktakeLineDto> lines(UUID tenantId, UUID id, int page, int size) {
        return tx.run(tenantId, () -> {
            StocktakeSession session = require(tenantId, id);
            boolean blind = session.blindCount && session.status == InventoryStocktakeStatus.COUNTING;
            List<StocktakeLine> pageRows = stocktakeLines
                .find("tenantId = ?1 and sessionId = ?2 order by id", tenantId, session.id)
                .page(InventorySupport.page(page), InventorySupport.size(size)).list();
            return enricher.stocktakeLineDtos(tenantId, pageRows, blind);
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
            if (req == null || req.lines() == null || req.lines().isEmpty()) {
                throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            for (CountLine line : req.lines()) {
                if (line == null || line.lineId() == null) {
                    throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
                }
                StocktakeLine target = requireLine(tenantId, line.lineId());
                if (!session.id.equals(target.sessionId)) {
                    throw InventorySupport.notFound(InventoryErrorCode.INV_STOCKTAKE_LINE_NOT_FOUND,
                        Map.of(InventoryResponseKey.LINE_ID.getKey(), line.lineId().toString()));
                }
                if (line.countedQty() == null || line.countedQty().signum() < 0) {
                    throw InventorySupport.validation("lines[" + target.id + "].counted_qty",
                        InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
                }
                target.countedQty = line.countedQty();
                target.recountCount = target.recountCount + 1;
                target.countedAt = Instant.now();
                target.status = "RECOUNT";
            }
            return enricher.stocktakeDto(tenantId, session);
        });
    }

    public StocktakeSessionDto review(UUID tenantId, UUID actorId, UUID id) {
        return tx.run(tenantId, () -> {
            StocktakeSession session = require(tenantId, id);
            if (session.status != InventoryStocktakeStatus.COUNTING) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_STOCKTAKE_INVALID_STATE,
                    Map.of(InventoryResponseKey.SESSION_ID.getKey(), id.toString(),
                        InventoryResponseKey.CURRENT_STATUS.getKey(), session.status.name()));
            }
            session.status = InventoryStocktakeStatus.REVIEWING;
            for (StocktakeLine line : stocktakeLines.find("tenantId = ?1 and sessionId = ?2",
                tenantId, session.id).list()) {
                line.status = "REVIEWED";
            }
            Map<String, Object> before = new LinkedHashMap<>();
            before.put(InventoryResponseKey.STATUS.getKey(), InventoryStocktakeStatus.COUNTING.name());
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.STATUS.getKey(), InventoryStocktakeStatus.REVIEWING.name());
            audit.record(tenantId, actorId, "STOCKTAKE_SESSION", session.id,
                InventoryAuditEvent.UPDATE, before, after, null);
            return enricher.stocktakeDto(tenantId, session);
        });
    }

    public StocktakeSessionDto approve(UUID tenantId, UUID actorId, UUID id, Boolean thresholdCheck) {
        return tx.run(tenantId, () -> {
            StocktakeSession session = require(tenantId, id);
            if (session.status != InventoryStocktakeStatus.REVIEWING) {
                throw InventorySupport.conflict(InventoryErrorCode.INV_STOCKTAKE_INVALID_STATE,
                    Map.of(InventoryResponseKey.SESSION_ID.getKey(), id.toString(),
                        InventoryResponseKey.CURRENT_STATUS.getKey(), session.status.name()));
            }
            sod.requireDistinct(session.createdBy, actorId, actorId, "APPROVE_STOCKTAKE");
            Instant now = Instant.now();
            posting.checkPeriod(tenantId, now);
            for (StocktakeLine line : stocktakeLines.find("tenantId = ?1 and sessionId = ?2",
                tenantId, session.id).list()) {
                BigDecimal systemQty = line.systemQty == null ? BigDecimal.ZERO : line.systemQty;
                BigDecimal countedQty = line.countedQty == null ? BigDecimal.ZERO : line.countedQty;
                BigDecimal variance = countedQty.subtract(systemQty);
                if (Boolean.TRUE.equals(thresholdCheck)
                    && variance.abs().compareTo(BigDecimal.ONE) > 0) {
                    Map<String, Object> params = new LinkedHashMap<>();
                    params.put(InventoryResponseKey.VARIANCE_QTY.getKey(), variance.toPlainString());
                    params.put(InventoryResponseKey.LINE_ID.getKey(), line.id.toString());
                    throw new ApiException(422, InventoryErrorCode.INV_VARIANCE_THRESHOLD,
                        "Stocktake variance exceeds the approval threshold", params,
                        List.of(new ApiFieldError("lines[" + line.id + "].variance_qty",
                            InventoryErrorCode.INV_VARIANCE_THRESHOLD, params)));
                }
                if (variance.signum() == 0) {
                    line.status = "RECONCILED";
                    continue;
                }
                InventoryVoucherType type = variance.signum() > 0
                    ? InventoryVoucherType.STOCKTAKE_GAIN : InventoryVoucherType.STOCKTAKE_LOSS;
                InventoryVoucher v = new InventoryVoucher();
                v.id = UUID.randomUUID();
                v.tenantId = tenantId;
                v.voucherNo = type.name() + "-" + v.id.toString().substring(0, 8).toUpperCase(Locale.ROOT);
                v.voucherType = type;
                v.status = InventoryVoucherStatus.POSTED;
                v.fromWarehouseId = session.warehouseId;
                v.referenceType = "STOCKTAKE";
                v.referenceId = session.id;
                v.createdBy = actorId;
                v.createdAt = now;
                v.postedAt = now;
                v.postedBy = actorId;
                v.postingAt = now;
                vouchers.persist(v);
                InventoryVoucherLine vl = new InventoryVoucherLine();
                vl.id = UUID.randomUUID();
                vl.tenantId = tenantId;
                vl.voucherId = v.id;
                vl.lineNo = 1;
                vl.skuId = line.skuId;
                Sku sku = line.skuId == null ? null : skus.findById(line.skuId);
                vl.uomId = sku != null && sku.baseUomId != null ? sku.baseUomId : new UUID(0L, 0L);
                vl.qty = variance.abs();
                vl.baseQty = variance.abs().setScale(6, RoundingMode.HALF_UP);
                vl.lotId = line.lotId;
                vl.binId = line.binId;
                voucherLines.persist(vl);
                posting.post(tenantId, actorId, new InventoryPostingService.PostInput(
                    session.warehouseId, line.binId, line.skuId, line.lotId, null, variance,
                    null, variance.signum() > 0 ? InventoryMovementType.STOCKTAKE_GAIN
                        : InventoryMovementType.STOCKTAKE_LOSS,
                    type, v.id, vl.id, now, "STOCKTAKE", session.sessionNo, session.id, null,
                    "stocktake:" + line.id));
                Map<String, Object> voucherAfter = new LinkedHashMap<>();
                voucherAfter.put(InventoryResponseKey.STATUS.getKey(), InventoryVoucherStatus.POSTED.name());
                voucherAfter.put(InventoryResponseKey.POSTED_BY.getKey(), actorId.toString());
                voucherAfter.put(InventoryResponseKey.POSTING_AT.getKey(), now.toString());
                audit.record(tenantId, actorId, "VOUCHER", v.id, InventoryAuditEvent.POST,
                    null, voucherAfter, null);
                line.status = "RECONCILED";
            }
            session.status = InventoryStocktakeStatus.POSTED;
            Map<String, Object> before = new LinkedHashMap<>();
            before.put(InventoryResponseKey.STATUS.getKey(), InventoryStocktakeStatus.REVIEWING.name());
            Map<String, Object> after = new LinkedHashMap<>();
            after.put(InventoryResponseKey.STATUS.getKey(), InventoryStocktakeStatus.POSTED.name());
            audit.record(tenantId, actorId, "STOCKTAKE_SESSION", session.id,
                InventoryAuditEvent.POST, before, after, null);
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
