package com.vn9melody.openerp.plugins.inventory.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryActiveStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryBinMode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryDiscrepancyResolution;
import com.vn9melody.openerp.plugins.inventory.api.InventoryLotQcStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryPeriodStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryReservationStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryScanMatchType;
import com.vn9melody.openerp.plugins.inventory.api.InventorySerialStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryStocktakeStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryTrackingMode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherStatus;
import com.vn9melody.openerp.plugins.inventory.api.InventoryVoucherType;
import com.vn9melody.openerp.plugins.inventory.api.InventoryWarehouseType;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey.Json;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * DES-API-S13-003 0.3 — strictly typed response DTO records (no Map&lt;String,Object&gt;).
 * Additive Rework 4 fields are optional; legacy fields stay untouched for backward compatibility.
 */
public final class InventoryResponseDtos {
    private InventoryResponseDtos() {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record WarehouseDto(
        @JsonProperty(Json.ID) UUID id,
        @JsonProperty(Json.BRANCH_ID) UUID branchId,
        @JsonProperty(Json.CODE) String code,
        @JsonProperty(Json.NAME) String name,
        @JsonProperty(Json.WAREHOUSE_TYPE) InventoryWarehouseType warehouseType,
        @JsonProperty(Json.BIN_MODE) InventoryBinMode binMode,
        @JsonProperty(Json.IS_ACTIVE) boolean isActive,
        @JsonProperty(Json.ALLOW_NEGATIVE_STOCK_NAME) Boolean allowNegativeStock,
        @JsonProperty(Json.REQUIRE_QC_NAME) Boolean requireQc,
        @JsonProperty(Json.FORM_VERSION) String formVersion,
        @JsonProperty(Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
        @JsonProperty(Json.BRANCH_NAME) String branchName,
        @JsonProperty(Json.STATUS) InventoryActiveStatus status,
        @JsonProperty(Json.BRANCH_CODE) String branchCode,
        @JsonProperty(Json.LATITUDE) BigDecimal latitude,
        @JsonProperty(Json.LONGITUDE) BigDecimal longitude,
        @JsonProperty(Json.ADDRESS) String address) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ZoneDto(@JsonProperty(Json.ID) UUID id, @JsonProperty(Json.CODE) String code,
        @JsonProperty(Json.NAME) String name, @JsonProperty(Json.SORT_ORDER_NAME) Integer sortOrder) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record RackDto(@JsonProperty(Json.ID) UUID id, @JsonProperty(Json.ZONE_ID_NAME) UUID zoneId,
        @JsonProperty(Json.CODE) String code, @JsonProperty(Json.NAME) String name,
        @JsonProperty(Json.SORT_ORDER_NAME) Integer sortOrder,
        @JsonProperty(Json.GRID_ROW) Integer gridRow) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record BinDto(@JsonProperty(Json.ID) UUID id, @JsonProperty(Json.WAREHOUSE_ID) UUID warehouseId,
        @JsonProperty(Json.CODE) String code, @JsonProperty(Json.IS_FROZEN) Boolean isFrozen,
        @JsonProperty(Json.IS_DEFAULT) Boolean isDefault,
        @JsonProperty(Json.NAME) String name,
        @JsonProperty(Json.ZONE_ID_NAME) UUID zoneId,
        @JsonProperty(Json.RACK_ID) UUID rackId,
        @JsonProperty(Json.ZONE_CODE) String zoneCode,
        @JsonProperty(Json.RACK_CODE) String rackCode,
        @JsonProperty(Json.FREEZE_REASON) String freezeReason,
        @JsonProperty(Json.FROZEN_AT) Instant frozenAt,
        @JsonProperty(Json.ZONE_NAME) String zoneName,
        @JsonProperty(Json.RACK_NAME) String rackName,
        @JsonProperty(Json.IS_ACTIVE) Boolean isActive,
        @JsonProperty(Json.GRID_ROW) Integer gridRow,
        @JsonProperty(Json.GRID_COL) Integer gridCol,
        @JsonProperty(Json.GRID_LEVEL) Integer gridLevel) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record SkuDto(
        @JsonProperty(Json.ID) UUID id,
        @JsonProperty(Json.SKU_CODE) String skuCode,
        @JsonProperty(Json.NAME) String name,
        @JsonProperty(Json.TRACKING_MODE) InventoryTrackingMode trackingMode,
        @JsonProperty(Json.BASE_UOM_ID) UUID baseUomId,
        @JsonProperty(Json.MIN_QTY) BigDecimal minQty,
        @JsonProperty(Json.MAX_QTY) BigDecimal maxQty,
        @JsonProperty(Json.SAFETY_STOCK) BigDecimal safetyStock,
        @JsonProperty(Json.IS_ACTIVE) boolean isActive,
        @JsonProperty(Json.FORM_VERSION) String formVersion,
        @JsonProperty(Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
        @JsonProperty(Json.BASE_UOM) String baseUom,
        @JsonProperty(Json.CATEGORY_NAME) String categoryName,
        @JsonProperty(Json.STATUS) InventoryActiveStatus status,
        @JsonProperty(Json.BARCODE) String barcode,
        @JsonProperty(Json.NAME_EN) String nameEn) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record SkuUomDto(@JsonProperty(Json.ID) UUID id, @JsonProperty(Json.UOM_ID) UUID uomId,
        @JsonProperty(Json.UOM_CODE) String uomCode, @JsonProperty(Json.CONVERSION_FACTOR) BigDecimal conversionFactor,
        @JsonProperty(Json.IS_BASE) Boolean isBase) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record LotDto(@JsonProperty(Json.ID) UUID id, @JsonProperty(Json.SKU_ID) UUID skuId,
        @JsonProperty(Json.LOT_NO) String lotNo, @JsonProperty(Json.EXPIRY_DATE) LocalDate expiryDate,
        @JsonProperty(Json.QC_STATUS) InventoryLotQcStatus qcStatus,
        @JsonProperty(Json.UNIT_COST) BigDecimal unitCost,
        @JsonProperty(Json.SKU_CODE) String skuCode,
        @JsonProperty(Json.SKU_NAME) String skuName) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record SerialDto(@JsonProperty(Json.ID) UUID id, @JsonProperty(Json.SKU_ID) UUID skuId,
        @JsonProperty(Json.SERIAL_NO) String serialNo, @JsonProperty(Json.STATUS) InventorySerialStatus status,
        @JsonProperty(Json.WAREHOUSE_ID) UUID currentWarehouseId,
        @JsonProperty(Json.SKU_CODE) String skuCode,
        @JsonProperty(Json.SKU_NAME) String skuName,
        @JsonProperty(Json.CURRENT_WAREHOUSE_CODE) String currentWarehouseCode,
        @JsonProperty(Json.CURRENT_WAREHOUSE_NAME) String currentWarehouseName) {}

    /** 5 stock indicators. Cost fields are null (omitted) without INVENTORY_VIEW_COST. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record StockBalanceDto(
        @JsonProperty(Json.ID) UUID id,
        @JsonProperty(Json.WAREHOUSE_ID) UUID warehouseId,
        @JsonProperty(Json.BIN_ID) UUID binId,
        @JsonProperty(Json.SKU_ID) UUID skuId,
        @JsonProperty(Json.LOT_ID) UUID lotId,
        @JsonProperty(Json.ON_HAND_QTY) BigDecimal onHandQty,
        @JsonProperty(Json.RESERVED_QTY) BigDecimal reservedQty,
        @JsonProperty(Json.AVAILABLE_QTY) BigDecimal availableQty,
        @JsonProperty(Json.IN_TRANSIT_QTY) BigDecimal inTransitQty,
        @JsonProperty(Json.INCOMING_QTY) BigDecimal incomingQty,
        @JsonProperty(Json.UNIT_COST) BigDecimal unitCost,
        @JsonProperty(Json.STOCK_VALUE) BigDecimal stockValue,
        @JsonProperty(Json.WAREHOUSE_CODE) String warehouseCode,
        @JsonProperty(Json.SKU_CODE) String skuCode,
        @JsonProperty(Json.SKU_NAME) String skuName,
        @JsonProperty(Json.LOT_NO) String lotNo,
        @JsonProperty(Json.BIN_CODE) String binCode,
        @JsonProperty(Json.WAREHOUSE_NAME) String warehouseName,
        @JsonProperty(Json.BIN_NAME) String binName) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AvailableStockDto(
        @JsonProperty(Json.WAREHOUSE_ID) UUID warehouseId,
        @JsonProperty(Json.SKU_ID) UUID skuId,
        @JsonProperty(Json.LOT_ID) UUID lotId,
        @JsonProperty(Json.ON_HAND_QTY) BigDecimal onHandQty,
        @JsonProperty(Json.RESERVED_QTY) BigDecimal reservedQty,
        @JsonProperty(Json.AVAILABLE_QTY) BigDecimal availableQty,
        @JsonProperty(Json.IN_TRANSIT_QTY) BigDecimal inTransitQty,
        @JsonProperty(Json.INCOMING_QTY) BigDecimal incomingQty) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record StockCardEntryDto(
        @JsonProperty(Json.ID) Long id,
        @JsonProperty(Json.POSTING_AT) Instant postingAt,
        @JsonProperty(Json.MOVEMENT_TYPE) String movementType,
        @JsonProperty(Json.VOUCHER_NO) String voucherNo,
        @JsonProperty(Json.QTY_DELTA) BigDecimal qtyDelta,
        @JsonProperty(Json.ON_HAND_QTY) BigDecimal qtyAfter,
        @JsonProperty(Json.UNIT_COST) BigDecimal unitCost,
        @JsonProperty(Json.BALANCE_BEFORE) BigDecimal balanceBefore,
        @JsonProperty(Json.BALANCE_AFTER) BigDecimal balanceAfter,
        @JsonProperty(Json.SKU_CODE) String skuCode,
        @JsonProperty(Json.SKU_NAME) String skuName,
        @JsonProperty(Json.WAREHOUSE_CODE) String warehouseCode,
        @JsonProperty(Json.WAREHOUSE_NAME) String warehouseName,
        @JsonProperty(Json.BIN_CODE) String binCode,
        @JsonProperty(Json.BIN_NAME) String binName,
        @JsonProperty(Json.LOT_NO) String lotNo) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record XntRowDto(
        @JsonProperty(Json.SKU_ID) UUID skuId,
        @JsonProperty(Json.OPENING_QTY_NAME) BigDecimal openingQty,
        @JsonProperty(Json.RECEIVED_QTY_NAME) BigDecimal receivedQty,
        @JsonProperty(Json.ISSUED_QTY_NAME) BigDecimal issuedQty,
        @JsonProperty(Json.CLOSING_QTY_NAME) BigDecimal closingQty,
        @JsonProperty(Json.SKU_CODE) String skuCode,
        @JsonProperty(Json.SKU_NAME) String skuName) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AgingRowDto(@JsonProperty(Json.SKU_ID) UUID skuId, @JsonProperty(Json.LOT_ID) UUID lotId,
        @JsonProperty(Json.SKU_CODE) String skuCode, @JsonProperty(Json.LOT_NO) String lotNo,
        @JsonProperty(Json.ON_HAND_QTY) BigDecimal onHandQty, @JsonProperty(Json.BUCKET_NAME) String bucket,
        @JsonProperty(Json.SKU_NAME) String skuName) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ReservationDto(
        @JsonProperty(Json.ID) UUID id,
        @JsonProperty(Json.RESERVATION_NO) String reservationNo,
        @JsonProperty(Json.STATUS) InventoryReservationStatus status,
        @JsonProperty(Json.QTY_REQUESTED) BigDecimal qtyRequested,
        @JsonProperty(Json.QTY_RELEASED) BigDecimal qtyReleased,
        @JsonProperty(Json.QTY_CONSUMED) BigDecimal qtyConsumed,
        @JsonProperty(Json.HOLD_EXPIRES_AT) Instant holdExpiresAt,
        @JsonProperty(Json.REFERENCE_TYPE) String referenceType,
        @JsonProperty(Json.REFERENCE_ID) UUID referenceId) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PickingSuggestionDto(
        @JsonProperty(Json.SKU_ID) UUID skuId,
        @JsonProperty(Json.LOT_ID) UUID lotId,
        @JsonProperty(Json.BIN_ID) UUID binId,
        @JsonProperty(Json.EXPIRY_DATE) LocalDate expiryDate,
        @JsonProperty(Json.SUGGESTED_QTY) BigDecimal suggestedQty,
        // DES-UI 0.6 §14.3.1 #3 additive: display fields instead of raw UUIDs.
        @JsonProperty(Json.SKU_CODE) String skuCode,
        @JsonProperty(Json.SKU_NAME) String skuName,
        @JsonProperty(Json.LOT_NO) String lotNo,
        @JsonProperty(Json.BIN_CODE) String binCode,
        @JsonProperty(Json.BIN_NAME) String binName) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record VoucherDto(
        @JsonProperty(Json.ID) UUID id,
        @JsonProperty(Json.VOUCHER_NO) String voucherNo,
        @JsonProperty(Json.VOUCHER_TYPE) InventoryVoucherType voucherType,
        @JsonProperty(Json.STATUS) InventoryVoucherStatus status,
        @JsonProperty(Json.POSTING_AT) Instant postingAt,
        @JsonProperty(Json.FORM_VERSION) String formVersion,
        @JsonProperty(Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
        @JsonProperty(Json.WAREHOUSE_ID) UUID warehouseId,
        @JsonProperty(Json.WAREHOUSE_CODE) String warehouseCode,
        @JsonProperty(Json.REFERENCE_CODE) String referenceCode,
        @JsonProperty(Json.FROM_WAREHOUSE_ID) UUID fromWarehouseId,
        @JsonProperty(Json.TO_WAREHOUSE_ID) UUID toWarehouseId,
        @JsonProperty(Json.FROM_WAREHOUSE_CODE) String fromWarehouseCode,
        @JsonProperty(Json.TO_WAREHOUSE_CODE) String toWarehouseCode,
        @JsonProperty(Json.IN_TRANSIT_QTY) BigDecimal inTransitQty,
        @JsonProperty(Json.DIRECTION) String direction,
        // DES-UI 0.6 §14.2 additive: warehouse display names (never render a UUID as a name).
        @JsonProperty(Json.TO_WAREHOUSE_NAME) String toWarehouseName,
        @JsonProperty(Json.FROM_WAREHOUSE_NAME) String fromWarehouseName,
        // DES-API 0.3 §14 A1 additive.
        @JsonProperty(Json.PARENT_VOUCHER_ID) UUID parentVoucherId,
        @JsonProperty(Json.REVERSAL_OF_ID) UUID reversalOfId,
        @JsonProperty(Json.REVERSAL_VOUCHER_ID) UUID reversalVoucherId,
        @JsonProperty(Json.WAREHOUSE_NAME) String warehouseName) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record VoucherLineDto(
        @JsonProperty(Json.ID) UUID id,
        @JsonProperty(Json.SKU_ID) UUID skuId,
        @JsonProperty(Json.QTY) BigDecimal qty,
        @JsonProperty(Json.BASE_QTY_NAME) BigDecimal baseQty,
        @JsonProperty(Json.EXPECTED_QTY) BigDecimal expectedQty,
        @JsonProperty(Json.ACTUAL_QTY) BigDecimal actualQty,
        @JsonProperty(Json.RECEIVED_QTY) BigDecimal receivedQty,
        @JsonProperty(Json.VOUCHER_ID) UUID voucherId,
        @JsonProperty(Json.LINE_NO) Integer lineNo,
        @JsonProperty(Json.UOM_ID) UUID uomId,
        @JsonProperty(Json.SKU_CODE) String skuCode,
        @JsonProperty(Json.LOT_ID) UUID lotId,
        @JsonProperty(Json.LOT_NO) String lotNo,
        @JsonProperty(Json.EXPIRY_DATE) LocalDate expiryDate,
        @JsonProperty(Json.BIN_ID) UUID binId,
        @JsonProperty(Json.SERIAL_IDS) JsonNode serialIds,
        // DES-API 0.3 §4.2 + §14 A1/A8 additive.
        @JsonProperty(Json.UOM_CODE) String uomCode,
        @JsonProperty(Json.BIN_CODE) String binCode,
        @JsonProperty(Json.SKU_NAME) String skuName,
        @JsonProperty(Json.QC_STATUS) String qcStatus,
        @JsonProperty(Json.BACKORDER_VOUCHER_ID) UUID backorderVoucherId,
        @JsonProperty(Json.TRACKING_MODE) InventoryTrackingMode trackingMode,
        @JsonProperty(Json.BIN_NAME) String binName) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record StocktakeSessionDto(
        @JsonProperty(Json.ID) UUID id,
        @JsonProperty(Json.SESSION_NO) String sessionNo,
        @JsonProperty(Json.WAREHOUSE_ID) UUID warehouseId,
        @JsonProperty(Json.STATUS) InventoryStocktakeStatus status,
        @JsonProperty(Json.BLIND_COUNT) boolean blindCount,
        @JsonProperty(Json.SNAPSHOT_AT_NAME) Instant snapshotAt,
        @JsonProperty(Json.WAREHOUSE_NAME) String warehouseName,
        // DES-UI 0.6 §14.2 additive: session DTO had a name but no human-readable code.
        @JsonProperty(Json.WAREHOUSE_CODE) String warehouseCode,
        @JsonProperty(Json.SCOPE_TYPE) String scopeType) {}

    /** Blind-count payload has NO system_qty / variance keys at all (AC-11). */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record StocktakeLineDto(
        @JsonProperty(Json.ID) UUID id,
        @JsonProperty(Json.SKU_ID) UUID skuId,
        @JsonProperty(Json.SKU_CODE) String skuCode,
        @JsonProperty(Json.SKU_NAME) String skuName,
        @JsonProperty(Json.UOM_CODE) String uomCode,
        @JsonProperty(Json.LOT_ID) UUID lotId,
        @JsonProperty(Json.LOT_NO) String lotNo,
        @JsonProperty(Json.BIN_ID) UUID binId,
        @JsonProperty(Json.BIN_CODE) String binCode,
        @JsonProperty(Json.SYSTEM_QTY) BigDecimal systemQty,
        @JsonProperty(Json.COUNTED_QTY) BigDecimal countedQty,
        @JsonProperty(Json.VARIANCE_QTY) BigDecimal varianceQty,
        @JsonProperty(Json.BIN_NAME) String binName) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AuditLogDto(
        @JsonProperty(Json.ID) Long id,
        @JsonProperty(Json.ENTITY_TYPE) String entityType,
        @JsonProperty(Json.ENTITY_ID) UUID entityId,
        @JsonProperty(Json.ACTION) String action,
        @JsonProperty(Json.BEFORE_DATA) JsonNode beforeData,
        @JsonProperty(Json.AFTER_DATA) JsonNode afterData,
        @JsonProperty(Json.ACTOR_ID) UUID actorId,
        @JsonProperty(Json.EVENT_ID) String eventId,
        /** Display name or null (never a raw UUID) — AC-30 / DES-API §5.10. */
        @JsonProperty(Json.ACTOR) String actor,
        @JsonProperty(Json.CREATED_AT) Instant createdAt,
        @JsonProperty(Json.REASON) String reason,
        @JsonProperty(Json.FIELD) String field,
        @JsonProperty(Json.BEFORE_VALUE) String beforeValue,
        @JsonProperty(Json.AFTER_VALUE) String afterValue,
        @JsonProperty(Json.LINEAGE) String lineage) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PeriodLockDto(@JsonProperty(Json.ID) UUID id,
        @JsonProperty(Json.PERIOD_MONTH) LocalDate periodMonth,
        @JsonProperty(Json.CLOSED_UNTIL) Instant closedUntil,
        @JsonProperty(Json.CLOSED_BY) UUID closedBy,
        @JsonProperty(Json.STATUS) InventoryPeriodStatus status,
        @JsonProperty(Json.UNLOCKED_AT) Instant unlockedAt,
        @JsonProperty(Json.UNLOCK_APPROVER_ID) UUID unlockApproverId,
        @JsonProperty(Json.UNLOCK_APPROVER_NAME) String unlockApproverName,
        // DES-API 0.3 §4.2 additive.
        @JsonProperty(Json.CLOSED_AT) Instant closedAt,
        @JsonProperty(Json.UNLOCK_REASON) String unlockReason,
        @JsonProperty(Json.CLOSED_BY_NAME) String closedByName) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ConfigDto(
        @JsonProperty(Json.COSTING_METHOD_NAME) String costingMethod,
        @JsonProperty(Json.ALLOW_NEGATIVE_DEFAULT_NAME) Boolean allowNegativeDefault,
        @JsonProperty(Json.REQUIRE_QC_DEFAULT_NAME) Boolean requireQcDefault,
        @JsonProperty(Json.NEAR_EXPIRY_DAYS_NAME) Integer nearExpiryDays,
        @JsonProperty(Json.STALE_TRANSIT_DAYS_NAME) Integer staleTransitDays) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record MutationDto(@JsonProperty(Json.ID) UUID id, @JsonProperty(Json.STATUS) String status) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ManifestDto(
        @JsonProperty(Json.ID) String pluginId,
        @JsonProperty(Json.FORM_VERSION) String schemaVersion,
        @JsonProperty(Json.SCOPE_NAME) String schemaPattern) {}

    // ---------------------------------------------------------------------
    // DES-API-S13-003 0.3 §4.1 — new Rework 4 records (all NON_NULL)
    // ---------------------------------------------------------------------

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record WorkspaceOverviewDto(
        @JsonProperty(Json.GENERATED_AT) Instant generatedAt,
        @JsonProperty(Json.PERMISSIONS) List<String> permissions,
        @JsonProperty(Json.WAREHOUSE) WarehouseRefDto warehouse,
        @JsonProperty(Json.RECEIPTS) ReceiptQueueDto receipts,
        @JsonProperty(Json.ISSUES) IssueQueueDto issues,
        @JsonProperty(Json.TRANSFERS) TransferQueueDto transfers,
        @JsonProperty(Json.STOCKTAKES) StocktakeQueueDto stocktakes,
        @JsonProperty(Json.MASTER_DATA) MasterDataChecklistDto masterData,
        @JsonProperty(Json.POLICY) PolicySummaryDto policy,
        @JsonProperty(Json.CONTROLS) ControlSummaryDto controls,
        @JsonProperty(Json.RECENT_AUDIT) List<AuditLogDto> recentAudit) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record WarehouseRefDto(
        @JsonProperty(Json.ID) UUID id,
        @JsonProperty(Json.CODE) String code,
        @JsonProperty(Json.NAME) String name) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ReceiptQueueDto(
        @JsonProperty(Json.READY_TO_RECEIVE) int readyToReceive,
        @JsonProperty(Json.IN_QC) int inQc,
        @JsonProperty(Json.DRAFT) int draft,
        @JsonProperty(Json.BACKORDER_DRAFT) int backorderDraft) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record IssueQueueDto(
        @JsonProperty(Json.DRAFT) int draft,
        @JsonProperty(Json.READY_TO_DISPATCH) int readyToDispatch) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record TransferQueueDto(
        @JsonProperty(Json.READY_TO_DISPATCH) int readyToDispatch,
        @JsonProperty(Json.IN_TRANSIT_INCOMING) int inTransitIncoming,
        @JsonProperty(Json.OPEN_DISCREPANCIES) int openDiscrepancies) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record StocktakeQueueDto(
        @JsonProperty(Json.DRAFT) int draft,
        @JsonProperty(Json.COUNTING) int counting,
        @JsonProperty(Json.REVIEWING) int reviewing) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record MasterDataChecklistDto(
        @JsonProperty(Json.WAREHOUSES) int warehouses,
        @JsonProperty(Json.WAREHOUSES_WITHOUT_BINS) int warehousesWithoutBins,
        @JsonProperty(Json.BINS) int bins,
        @JsonProperty(Json.FROZEN_BINS) int frozenBins,
        @JsonProperty(Json.SKUS) int skus,
        @JsonProperty(Json.INACTIVE_SKUS) int inactiveSkus,
        @JsonProperty(Json.LOTS) int lots,
        @JsonProperty(Json.BLOCKED_LOTS) int blockedLots) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PolicySummaryDto(
        @JsonProperty(Json.COSTING_METHOD_NAME) String costingMethod,
        @JsonProperty(Json.ALLOW_NEGATIVE_DEFAULT_NAME) Boolean allowNegativeDefault,
        @JsonProperty(Json.REQUIRE_QC_DEFAULT_NAME) Boolean requireQcDefault,
        @JsonProperty(Json.NEAR_EXPIRY_DAYS_NAME) Integer nearExpiryDays,
        @JsonProperty(Json.STALE_TRANSIT_DAYS_NAME) Integer staleTransitDays,
        @JsonProperty(Json.CONFIGURED) boolean configured) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ControlSummaryDto(
        @JsonProperty(Json.ACTIVE_PERIODS) int activePeriods,
        @JsonProperty(Json.NEAREST_CLOSED_UNTIL) Instant nearestClosedUntil) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record BranchOptionsDto(
        @JsonProperty(Json.AVAILABLE) boolean available,
        @JsonProperty(Json.ITEMS) List<BranchOptionDto> items) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record BranchOptionDto(
        @JsonProperty(Json.ID) UUID id,
        @JsonProperty(Json.CODE) String code,
        @JsonProperty(Json.NAME) String name) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ScanResultDto(
        @JsonProperty(Json.QUERY) String query,
        @JsonProperty(Json.ITEMS) List<ScanMatchDto> items) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ScanMatchDto(
        @JsonProperty(Json.MATCH_TYPE) InventoryScanMatchType matchType,
        @JsonProperty(Json.SKU_ID) UUID skuId,
        @JsonProperty(Json.SKU_CODE) String skuCode,
        @JsonProperty(Json.SKU_NAME) String skuName,
        @JsonProperty(Json.LOT_ID) UUID lotId,
        @JsonProperty(Json.LOT_NO) String lotNo,
        @JsonProperty(Json.SERIAL_ID) UUID serialId,
        @JsonProperty(Json.SERIAL_NO) String serialNo,
        @JsonProperty(Json.BIN_ID) UUID binId,
        @JsonProperty(Json.BIN_CODE) String binCode,
        @JsonProperty(Json.WAREHOUSE_ID) UUID warehouseId,
        @JsonProperty(Json.WAREHOUSE_CODE) String warehouseCode,
        @JsonProperty(Json.WAREHOUSE_NAME) String warehouseName,
        @JsonProperty(Json.BIN_NAME) String binName) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record TransferDiscrepancyDto(
        @JsonProperty(Json.ID) UUID id,
        @JsonProperty(Json.VOUCHER_ID) UUID voucherId,
        @JsonProperty(Json.LINE_ID) UUID lineId,
        @JsonProperty(Json.LINE_NO) Integer lineNo,
        @JsonProperty(Json.SKU_ID) UUID skuId,
        @JsonProperty(Json.SKU_CODE) String skuCode,
        @JsonProperty(Json.LOT_ID) UUID lotId,
        @JsonProperty(Json.LOT_NO) String lotNo,
        @JsonProperty(Json.DISPATCHED_QTY) BigDecimal dispatchedQty,
        @JsonProperty(Json.RECEIVED_QTY) BigDecimal receivedQty,
        @JsonProperty(Json.DAMAGED_QTY) BigDecimal damagedQty,
        @JsonProperty(Json.DISCREPANCY_QTY) BigDecimal discrepancyQty,
        @JsonProperty(Json.REASON_CODE) String reasonCode,
        @JsonProperty(Json.RESOLUTION_STATUS) InventoryDiscrepancyResolution resolutionStatus,
        @JsonProperty(Json.RESOLVED_AT) Instant resolvedAt,
        @JsonProperty(Json.RESOLVED_BY_NAME) String resolvedByName,
        @JsonProperty(Json.SKU_NAME) String skuName) {}

    // ---------------------------------------------------------------------
    // DES-API-S13-004 §3/§4.2 — Rework 5 records (additive)
    // ---------------------------------------------------------------------

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record MapConfigDto(
        @JsonProperty(Json.TILE_URL_TEMPLATE) String tileUrlTemplate,
        @JsonProperty(Json.TILE_ATTRIBUTION) String tileAttribution,
        @JsonProperty(Json.TILE_ATTRIBUTION_URL) String tileAttributionUrl,
        @JsonProperty(Json.MAX_ZOOM) Integer maxZoom,
        @JsonProperty(Json.GEOCODER_URL) String geocoderUrl,
        @JsonProperty(Json.GEOCODER_ENABLED) Boolean geocoderEnabled) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record BulkLocationResultDto(
        @JsonProperty(Json.ZONE) ZoneDto zone,
        @JsonProperty(Json.RACKS) List<RackDto> racks,
        @JsonProperty(Json.RACKS_CREATED) int racksCreated,
        @JsonProperty(Json.BINS_CREATED) int binsCreated) {}
}
