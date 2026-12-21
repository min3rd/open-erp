package com.vn9melody.openerp.plugins.inventory.dto;

import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** DES-API §2 — strictly typed request records (snake_case via Jackson naming strategy). */
public final class InventoryRequestDtos {
    private InventoryRequestDtos() {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CreateWarehouseRequest(String code, String name, String nameEn, UUID branchId,
        String warehouseType, String binMode, Boolean allowNegativeStock, Boolean requireQc,
        JsonNode customFieldsData, String formVersion,
        BigDecimal latitude, BigDecimal longitude, String address) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record UpdateWarehouseRequest(String name, String nameEn, UUID branchId,
        Boolean requireQc, Boolean allowNegativeStock, JsonNode customFieldsData, String formVersion,
        BigDecimal latitude, BigDecimal longitude, String address, Boolean clearLocation) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record StatusRequest(String status) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record FreezeRequest(Boolean frozen, String reason) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CreateZoneRequest(String code, String name, Integer sortOrder) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CreateRackRequest(String code, String name, Integer sortOrder, Integer gridRow) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CreateBinRequest(UUID zoneId, UUID rackId, String code, String name,
        Integer gridRow, Integer gridCol, Integer gridLevel) {}

    // DES-API-S13-004 §4.2 — bulk location grid (all-or-nothing + Redis idempotency).
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BulkLocationRequest(String idempotencyKey, UUID zoneId, BulkZoneRequest zone,
        List<BulkRackRequest> racks, List<BulkBinRequest> bins) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BulkZoneRequest(String code, String name, Integer sortOrder) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BulkRackRequest(String code, String name, Integer sortOrder, Integer gridRow) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BulkBinRequest(UUID rackId, String rackCode, String code, String name,
        Integer gridRow, Integer gridCol, Integer gridLevel) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SkuUomRequest(UUID uomId, String uomCode, BigDecimal conversionFactor,
        Boolean isBase, String barcode) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CreateSkuRequest(String skuCode, String barcode, String name, String nameEn,
        UUID categoryId, String trackingMode, UUID baseUomId, BigDecimal minQty, BigDecimal maxQty,
        BigDecimal safetyStock, JsonNode customFieldsData, String formVersion, List<SkuUomRequest> uoms) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record UpdateSkuRequest(String name, String nameEn, UUID categoryId,
        BigDecimal minQty, BigDecimal maxQty, BigDecimal safetyStock,
        JsonNode customFieldsData, String formVersion, String barcode) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record LotQcHoldRequest(Boolean hold, String reason) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CreateReservationLine(UUID skuId, BigDecimal qty, UUID uomId, UUID lotId) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CreateReservationRequest(UUID warehouseId, List<CreateReservationLine> lines,
        String referenceType, String referenceCode, UUID referenceId,
        Instant holdExpiresAt, String idempotencyKey) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ReleaseRequest(BigDecimal qty, String reason) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CancelRequest(String reason) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ReceiptLine(UUID skuId, UUID uomId, BigDecimal expectedQty, BigDecimal unitCost,
        String lotNo, LocalDate expiryDate, List<UUID> serialIds) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CreateReceiptRequest(String voucherType, UUID warehouseId, List<ReceiptLine> lines,
        String referenceType, String referenceCode, UUID referenceId,
        JsonNode customFieldsData, String formVersion) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ReceiveLine(UUID lineId, BigDecimal actualQty, String lotNo, LocalDate expiryDate,
        List<UUID> serialIds, UUID binId) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ReceiveRequest(List<ReceiveLine> lines, String partialAction, String idempotencyKey) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record QcRequest(UUID lineId, BigDecimal passQty, BigDecimal failQty,
        UUID inspectorId, JsonNode attachments) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record IssueLine(UUID skuId, UUID uomId, BigDecimal qty, UUID lotId,
        List<UUID> serialIds, UUID binId) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CreateIssueRequest(String voucherType, UUID fromWarehouseId, UUID employeeId,
        UUID departmentId, List<IssueLine> lines, UUID reservationId,
        String referenceType, String referenceCode, UUID referenceId) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PickLine(UUID lineId, BigDecimal pickedQty, UUID lotId,
        List<UUID> serialIds, UUID binId) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PickRequest(List<PickLine> lines, String idempotencyKey) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TransferLine(UUID skuId, UUID uomId, BigDecimal qty,
        UUID lotId, List<UUID> serialIds, UUID binId) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CreateTransferRequest(UUID fromWarehouseId, UUID toWarehouseId,
        String mode, List<TransferLine> lines) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record DispatchLine(UUID lineId, UUID lotId, List<UUID> serialIds, UUID binId) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record DispatchRequest(List<DispatchLine> lines, String idempotencyKey) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ReceiveTransferLine(UUID lineId, BigDecimal receivedQty,
        BigDecimal damagedQty, String reasonCode, UUID binId) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ReceiveTransferRequest(List<ReceiveTransferLine> lines, String idempotencyKey) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ResolveDiscrepancyRequest(UUID lineId, String resolution, String reason) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CreateStocktakeRequest(UUID warehouseId, String scopeType, List<UUID> binIds,
        List<UUID> categoryIds, Boolean blindCount, List<UUID> employeeIds, Boolean freezeBins) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CountLine(UUID lineId, BigDecimal countedQty) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CountRequest(List<CountLine> lines, String idempotencyKey) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ReverseRequest(String reason, Instant postingAt, UUID checkerUserId) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PeriodLockRequest(LocalDate periodMonth, Instant closedUntil) {}
    /**
     * BUG-355: checker_user_id is parsed manually so a missing/malformed UUID returns the
     * canonical INV_VALIDATION_REQUIRED envelope (field checker_user_id) instead of a
     * deserialization error/500.
     */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record UnlockRequest(String reason, String checkerUserId) {}
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ConfigUpdateRequest(String costingMethod, Boolean allowNegativeDefault,
        Boolean requireQcDefault, Integer nearExpiryDays, Integer staleTransitDays) {}
}
