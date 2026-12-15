package com.vn9melody.openerp.plugins.inventory.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** DES-API §2 — strictly typed request records (snake_case via Jackson naming strategy). */
public final class InventoryRequestDtos {
    private InventoryRequestDtos() {}

    public record CreateWarehouseRequest(String code, String name, String nameEn, UUID branchId,
        String warehouseType, String binMode, Boolean allowNegativeStock, Boolean requireQc,
        JsonNode customFieldsData, String formVersion) {}

    public record UpdateWarehouseRequest(String name, String nameEn, UUID branchId,
        Boolean requireQc, Boolean allowNegativeStock, JsonNode customFieldsData, String formVersion) {}

    public record StatusRequest(String status) {}
    public record FreezeRequest(Boolean frozen, String reason) {}
    public record CreateZoneRequest(String code, String name, Integer sortOrder) {}
    public record CreateRackRequest(String code, String name, Integer sortOrder) {}
    public record CreateBinRequest(UUID zoneId, UUID rackId, String code, String name) {}

    public record SkuUomRequest(UUID uomId, String uomCode, BigDecimal conversionFactor,
        Boolean isBase, String barcode) {}

    public record CreateSkuRequest(String skuCode, String barcode, String name, String nameEn,
        UUID categoryId, String trackingMode, UUID baseUomId, BigDecimal minQty, BigDecimal maxQty,
        BigDecimal safetyStock, JsonNode customFieldsData, String formVersion, List<SkuUomRequest> uoms) {}

    public record UpdateSkuRequest(String name, String nameEn, UUID categoryId,
        BigDecimal minQty, BigDecimal maxQty, BigDecimal safetyStock,
        JsonNode customFieldsData, String formVersion) {}

    public record LotQcHoldRequest(Boolean hold, String reason) {}

    public record CreateReservationLine(UUID skuId, BigDecimal qty, UUID uomId, UUID lotId) {}
    public record CreateReservationRequest(UUID warehouseId, List<CreateReservationLine> lines,
        String referenceType, String referenceCode, UUID referenceId,
        Instant holdExpiresAt, String idempotencyKey) {}
    public record ReleaseRequest(BigDecimal qty, String reason) {}
    public record CancelRequest(String reason) {}

    public record ReceiptLine(UUID skuId, UUID uomId, BigDecimal expectedQty, BigDecimal unitCost,
        String lotNo, LocalDate expiryDate, List<UUID> serialIds) {}
    public record CreateReceiptRequest(String voucherType, UUID warehouseId, List<ReceiptLine> lines,
        String referenceType, String referenceCode, UUID referenceId,
        JsonNode customFieldsData, String formVersion) {}

    public record ReceiveLine(UUID lineId, BigDecimal actualQty, String lotNo, LocalDate expiryDate,
        List<UUID> serialIds, UUID binId) {}
    public record ReceiveRequest(List<ReceiveLine> lines, String partialAction, String idempotencyKey) {}
    public record QcRequest(UUID lineId, BigDecimal passQty, BigDecimal failQty,
        UUID inspectorId, JsonNode attachments) {}

    public record IssueLine(UUID skuId, UUID uomId, BigDecimal qty, UUID lotId,
        List<UUID> serialIds, UUID binId) {}
    public record CreateIssueRequest(String voucherType, UUID fromWarehouseId, UUID employeeId,
        UUID departmentId, List<IssueLine> lines, UUID reservationId,
        String referenceType, String referenceCode, UUID referenceId) {}
    public record PickLine(UUID lineId, BigDecimal pickedQty, UUID lotId,
        List<UUID> serialIds, UUID binId) {}
    public record PickRequest(List<PickLine> lines, String idempotencyKey) {}

    public record TransferLine(UUID skuId, UUID uomId, BigDecimal qty,
        UUID lotId, List<UUID> serialIds) {}
    public record CreateTransferRequest(UUID fromWarehouseId, UUID toWarehouseId,
        String mode, List<TransferLine> lines) {}
    public record DispatchLine(UUID lineId, UUID lotId, List<UUID> serialIds) {}
    public record DispatchRequest(List<DispatchLine> lines, String idempotencyKey) {}
    public record ReceiveTransferLine(UUID lineId, BigDecimal receivedQty,
        BigDecimal damagedQty, String reasonCode) {}
    public record ReceiveTransferRequest(List<ReceiveTransferLine> lines, String idempotencyKey) {}
    public record ResolveDiscrepancyRequest(UUID lineId, String resolution, String reason) {}

    public record CreateStocktakeRequest(UUID warehouseId, String scopeType, List<UUID> binIds,
        List<UUID> categoryIds, Boolean blindCount, List<UUID> employeeIds, Boolean freezeBins) {}
    public record CountLine(UUID lineId, BigDecimal countedQty) {}
    public record CountRequest(List<CountLine> lines, String idempotencyKey) {}

    public record ReverseRequest(String reason, Instant postingAt, UUID checkerUserId) {}
    public record PeriodLockRequest(LocalDate periodMonth, Instant closedUntil) {}
    public record UnlockRequest(String reason, UUID checkerUserId) {}
    public record ConfigUpdateRequest(String costingMethod, Boolean allowNegativeDefault,
        Boolean requireQcDefault, JsonNode nearExpiryDays, Integer staleTransitDays) {}
}
