package com.vn9melody.openerp.plugins.inventory.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.inventory.api.InventoryAuditEvent;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import com.vn9melody.openerp.plugins.inventory.api.InventorySupport;
import com.vn9melody.openerp.plugins.inventory.api.InventoryTrackingMode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherApi;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucher;
import com.vn9melody.openerp.plugins.inventory.entity.InventoryVoucherLine;
import com.vn9melody.openerp.plugins.inventory.entity.Serial;
import com.vn9melody.openerp.plugins.inventory.entity.Sku;
import com.vn9melody.openerp.plugins.inventory.entity.Warehouse;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherLineRepository;
import com.vn9melody.openerp.plugins.inventory.repository.InventoryVoucherRepository;
import com.vn9melody.openerp.plugins.inventory.repository.SerialRepository;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * In-process {@link InventoryVoucherApi} implementation (Sprint 14 /
 * ADR-S14-002 §2.3). Creates the DRAFT {@code RETURN_IN} voucher for an
 * approved RMA inside the caller's existing JTA transaction and never posts it.
 */
@ApplicationScoped
public class InventoryVoucherApiImpl implements InventoryVoucherApi {

    public static final String REFERENCE_TYPE_SALES_RETURN = "SALES_RETURN";
    private static final String CONDITION_GOOD = "GOOD";
    private static final String CONDITION_QUARANTINE = "QUARANTINE";

    @Inject InventoryInProcessSupport support;
    @Inject InventoryPostingService posting;
    @Inject InventoryAuditTrail audit;
    @Inject ObjectMapper objectMapper;

    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryVoucherRepository vouchers;
    @Inject
    @PersistenceUnit("pu-inventory")
    InventoryVoucherLineRepository lines;
    @Inject
    @PersistenceUnit("pu-inventory")
    SerialRepository serials;

    @Override
    @Transactional(TxType.MANDATORY)
    public ReturnInResult createReturnIn(CreateReturnInRequest request) {
        support.requireActive();
        UUID tenantId = support.tenantId();
        UUID actorId = support.actorId();
        return TenantContextBridge.withTenant(tenantId, () -> create(tenantId, actorId, request));
    }

    private ReturnInResult create(UUID tenantId, UUID actorId, CreateReturnInRequest request) {
        if (request == null) {
            throw InventorySupport.validation("request", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        if (request.referenceId() == null) {
            throw InventorySupport.validation("reference_id",
                InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        if (request.referenceType() != null && !request.referenceType().isBlank()
            && !REFERENCE_TYPE_SALES_RETURN.equalsIgnoreCase(request.referenceType().trim())) {
            throw InventorySupport.validation("reference_type",
                InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        UUID referenceId = request.referenceId();
        String canonicalKey = "rma-return-in:" + referenceId;
        if (request.idempotencyKey() != null && !request.idempotencyKey().isBlank()
            && !canonicalKey.equals(request.idempotencyKey().trim())) {
            throw InventorySupport.conflict(InventoryErrorCode.INV_IDEMPOTENCY_CONFLICT,
                Map.of(InventoryResponseKey.IDEMPOTENCY_KEY.getKey(),
                    request.idempotencyKey().trim()));
        }
        if (request.warehouseId() == null) {
            throw InventorySupport.validation("warehouse_id",
                InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }
        Warehouse warehouse = support.requireWarehouse(tenantId, request.warehouseId());
        if (request.lines() == null || request.lines().isEmpty()) {
            throw InventorySupport.validation("lines", InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
        }

        List<NormalizedLine> normalized = new ArrayList<>();
        Set<String> seenSerials = new HashSet<>();
        int index = 0;
        for (ReturnInLine line : request.lines()) {
            if (line == null) {
                throw InventorySupport.validation("lines[" + index + "]",
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            UUID skuId = InventorySupport.requireUuid(line.skuId(), "lines[" + index + "].sku_id");
            BigDecimal qty = InventorySupport.requirePositive(line.qty(), "lines[" + index + "].qty");
            Sku sku = support.requireSku(tenantId, skuId);
            InventoryInProcessSupport.UomInfo uom = support.resolveUom(tenantId, sku,
                line.uomCode(), "lines[" + index + "].uom_code");
            BigDecimal baseQty = support.toBase(qty, uom.factor());
            String condition = line.condition() == null || line.condition().isBlank()
                ? CONDITION_GOOD : line.condition().trim().toUpperCase(Locale.ROOT);
            if (!CONDITION_GOOD.equals(condition) && !CONDITION_QUARANTINE.equals(condition)) {
                throw InventorySupport.validation("lines[" + index + "].condition",
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            if (warehouse.requireQc && CONDITION_GOOD.equals(condition)) {
                throw InventorySupport.unprocessable(InventoryErrorCode.INV_QC_REQUIRED,
                    Map.of(InventoryResponseKey.SKU_ID.getKey(), sku.id.toString(),
                        InventoryResponseKey.WAREHOUSE_ID.getKey(), warehouse.id.toString()));
            }
            if (line.lotId() != null) {
                support.requireLot(tenantId, line.lotId(), sku.id);
            }
            List<UUID> serialIds = new ArrayList<>();
            if (sku.trackingMode == InventoryTrackingMode.SERIAL) {
                if (line.serialNos() == null || line.serialNos().isEmpty()) {
                    throw InventorySupport.unprocessable(InventoryErrorCode.INV_SERIAL_DUPLICATE,
                        Map.of(InventoryResponseKey.SKU_ID.getKey(), sku.id.toString()));
                }
                for (String rawSerial : line.serialNos()) {
                    if (rawSerial == null || rawSerial.isBlank()) {
                        throw InventorySupport.unprocessable(InventoryErrorCode.INV_SERIAL_DUPLICATE,
                            Map.of(InventoryResponseKey.SKU_ID.getKey(), sku.id.toString()));
                    }
                    String serialNo = rawSerial.trim();
                    if (!seenSerials.add(sku.id + "|" + serialNo)) {
                        throw InventorySupport.unprocessable(InventoryErrorCode.INV_SERIAL_DUPLICATE,
                            Map.of(InventoryResponseKey.SKU_ID.getKey(), sku.id.toString(),
                                InventoryResponseKey.SERIAL_NO.getKey(), serialNo));
                    }
                    Serial serial = serials.find(
                            "tenantId = ?1 and skuId = ?2 and serialNo = ?3",
                            tenantId, sku.id, serialNo)
                        .firstResult();
                    if (serial == null) {
                        throw InventorySupport.unprocessable(InventoryErrorCode.INV_SERIAL_DUPLICATE,
                            Map.of(InventoryResponseKey.SKU_ID.getKey(), sku.id.toString(),
                                InventoryResponseKey.SERIAL_NO.getKey(), serialNo));
                    }
                    serialIds.add(serial.id);
                }
            } else if (line.serialNos() != null && !line.serialNos().isEmpty()) {
                throw InventorySupport.validation("lines[" + index + "].serial_nos",
                    InventoryErrorCode.INV_VALIDATION_REQUIRED, Map.of());
            }
            normalized.add(new NormalizedLine(index, line, sku, uom, baseQty, condition, serialIds));
            index++;
        }

        List<InventoryVoucher> existing = vouchers.find(
                "tenantId = ?1 and voucherType = ?2 and referenceType = ?3 and referenceId = ?4 "
                    + "order by createdAt asc",
                tenantId, InventoryVoucherType.RETURN_IN, REFERENCE_TYPE_SALES_RETURN, referenceId)
            .list();
        if (!existing.isEmpty()) {
            InventoryVoucher voucher = existing.get(0);
            List<InventoryVoucherLine> existingLines = lines.find(
                    "tenantId = ?1 and voucherId = ?2 order by lineNo asc",
                    tenantId, voucher.id)
                .list();
            if (samePayload(voucher, existingLines, warehouse, request, normalized)) {
                return new ReturnInResult(voucher.id, voucher.voucherNo,
                    voucher.voucherType.name(), voucher.status.name());
            }
            throw InventorySupport.conflict(InventoryErrorCode.INV_IDEMPOTENCY_CONFLICT,
                Map.of(InventoryResponseKey.IDEMPOTENCY_KEY.getKey(), canonicalKey,
                    InventoryResponseKey.REFERENCE_ID.getKey(), referenceId.toString()));
        }

        InventoryVoucher voucher = new InventoryVoucher();
        voucher.id = UUID.randomUUID();
        voucher.tenantId = tenantId;
        String prefix = warehouse.inboundPrefix == null || warehouse.inboundPrefix.isBlank()
            ? "PN" : warehouse.inboundPrefix;
        voucher.voucherNo = prefix + "-"
            + voucher.id.toString().substring(0, 8).toUpperCase(Locale.ROOT);
        voucher.voucherType = InventoryVoucherType.RETURN_IN;
        voucher.status = InventoryVoucherStatus.DRAFT;
        voucher.toWarehouseId = warehouse.id;
        voucher.referenceType = REFERENCE_TYPE_SALES_RETURN;
        voucher.referenceCode = request.referenceCode();
        voucher.referenceId = referenceId;
        voucher.createdBy = actorId;
        voucher.createdAt = Instant.now();
        vouchers.persist(voucher);

        int lineNo = 0;
        for (NormalizedLine n : normalized) {
            InventoryVoucherLine line = new InventoryVoucherLine();
            line.id = UUID.randomUUID();
            line.tenantId = tenantId;
            line.voucherId = voucher.id;
            line.lineNo = ++lineNo;
            line.skuId = n.sku.id;
            line.uomId = n.uom.uomId();
            line.qty = n.raw.qty();
            line.baseQty = n.baseQty;
            line.expectedQty = n.baseQty;
            line.lotId = n.raw.lotId();
            line.serialIds = n.serialIds.isEmpty() ? null
                : objectMapper.valueToTree(n.serialIds.stream().map(UUID::toString).toList());
            line.qcStatus = CONDITION_QUARANTINE.equals(n.condition) ? "PENDING" : null;
            line.costStatus = "FINAL";
            lines.persist(line);
            posting.adjustIncoming(tenantId, warehouse.id, n.sku.id, null, n.baseQty);
        }

        Map<String, Object> after = new LinkedHashMap<>();
        after.put(InventoryResponseKey.VOUCHER_NO.getKey(), voucher.voucherNo);
        after.put(InventoryResponseKey.VOUCHER_TYPE.getKey(), voucher.voucherType.name());
        after.put(InventoryResponseKey.WAREHOUSE_ID.getKey(), warehouse.id.toString());
        after.put(InventoryResponseKey.REFERENCE_TYPE.getKey(), voucher.referenceType);
        after.put(InventoryResponseKey.REFERENCE_CODE.getKey(), voucher.referenceCode);
        after.put(InventoryResponseKey.REFERENCE_ID.getKey(), voucher.referenceId.toString());
        after.put(InventoryResponseKey.IDEMPOTENCY_KEY.getKey(), canonicalKey);
        audit.record(tenantId, actorId, "VOUCHER", voucher.id, InventoryAuditEvent.CREATE,
            null, after, null);
        return new ReturnInResult(voucher.id, voucher.voucherNo,
            voucher.voucherType.name(), voucher.status.name());
    }

    private static boolean samePayload(InventoryVoucher voucher, List<InventoryVoucherLine> existingLines,
                                       Warehouse warehouse, CreateReturnInRequest request,
                                       List<NormalizedLine> normalized) {
        if (!Objects.equals(voucher.toWarehouseId, warehouse.id)) {
            return false;
        }
        if (!Objects.equals(voucher.referenceCode, request.referenceCode())) {
            return false;
        }
        if (existingLines.size() != normalized.size()) {
            return false;
        }
        boolean draft = voucher.status == InventoryVoucherStatus.DRAFT;
        for (int i = 0; i < normalized.size(); i++) {
            NormalizedLine n = normalized.get(i);
            InventoryVoucherLine line = existingLines.get(i);
            if (!Objects.equals(line.skuId, n.sku.id)
                || !Objects.equals(line.uomId, n.uom.uomId())
                || line.qty == null || line.qty.compareTo(n.raw.qty()) != 0
                || line.baseQty == null || line.baseQty.compareTo(n.baseQty) != 0
                || !Objects.equals(line.lotId, n.raw.lotId())
                || !sameSerialIds(line.serialIds, n.serialIds)) {
                return false;
            }
            if (draft) {
                String expectedQc = CONDITION_QUARANTINE.equals(n.condition) ? "PENDING" : null;
                if (!Objects.equals(line.qcStatus, expectedQc)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean sameSerialIds(JsonNode node, List<UUID> expected) {
        return InventorySupport.uuidList(node).equals(expected);
    }

    private record NormalizedLine(int index, ReturnInLine raw, Sku sku,
                                  InventoryInProcessSupport.UomInfo uom, BigDecimal baseQty,
                                  String condition, List<UUID> serialIds) {}
}
