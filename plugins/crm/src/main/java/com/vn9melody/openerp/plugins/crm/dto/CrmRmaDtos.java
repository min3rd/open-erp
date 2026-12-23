package com.vn9melody.openerp.plugins.crm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** CRM Sales Return (RMA) DTO records (DES-API-S14-001 §5.10, TASK-809). */
public final class CrmRmaDtos {
    private CrmRmaDtos() {}

    public record SalesReturnLineInput(
            @JsonProperty(CrmResponseKey.Json.ORDER_LINE_ID) UUID orderLineId,
            @JsonProperty(CrmResponseKey.Json.QTY) BigDecimal qty,
            @JsonProperty(CrmResponseKey.Json.CONDITION) String condition,
            @JsonProperty(CrmResponseKey.Json.LOT_ID) UUID lotId,
            @JsonProperty(CrmResponseKey.Json.SERIAL_NOS) List<String> serialNos,
            @JsonProperty(CrmResponseKey.Json.RESTOCKING_FEE) BigDecimal restockingFee) {}

    public record CreateSalesReturnRequest(
            @JsonProperty(CrmResponseKey.Json.ORDER_ID) UUID orderId,
            @JsonProperty(CrmResponseKey.Json.METHOD) String method,
            @JsonProperty(CrmResponseKey.Json.REASON_CODE) String reasonCode,
            @JsonProperty(CrmResponseKey.Json.REASON_NOTE) String reasonNote,
            @JsonProperty(CrmResponseKey.Json.RESTOCKING_FEE) BigDecimal restockingFee,
            @JsonProperty(CrmResponseKey.Json.WAREHOUSE_ID) UUID warehouseId,
            @JsonProperty(CrmResponseKey.Json.LINES) List<SalesReturnLineInput> lines,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record UpdateSalesReturnRequest(
            @JsonProperty(CrmResponseKey.Json.METHOD) String method,
            @JsonProperty(CrmResponseKey.Json.REASON_CODE) String reasonCode,
            @JsonProperty(CrmResponseKey.Json.REASON_NOTE) String reasonNote,
            @JsonProperty(CrmResponseKey.Json.RESTOCKING_FEE) BigDecimal restockingFee,
            @JsonProperty(CrmResponseKey.Json.LINES) List<SalesReturnLineInput> lines) {}

    public record SubmitSalesReturnRequest(
            @JsonProperty(CrmResponseKey.Json.NOTE) String note,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record CancelSalesReturnRequest(
            @JsonProperty(CrmResponseKey.Json.REASON) String reason) {}

    public record SettleSalesReturnRequest(
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record SalesReturnLineDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.RMA_ID) UUID rmaId,
            @JsonProperty(CrmResponseKey.Json.ORDER_LINE_ID) UUID orderLineId,
            @JsonProperty(CrmResponseKey.Json.LINE_NO) Integer lineNo,
            @JsonProperty(CrmResponseKey.Json.SKU_ID) UUID skuId,
            @JsonProperty(CrmResponseKey.Json.UOM_CODE) String uomCode,
            @JsonProperty(CrmResponseKey.Json.QTY) BigDecimal qty,
            @JsonProperty(CrmResponseKey.Json.UNIT_PRICE) BigDecimal unitPrice,
            @JsonProperty(CrmResponseKey.Json.ACCEPTED_AMOUNT) BigDecimal acceptedAmount,
            @JsonProperty(CrmResponseKey.Json.RESTOCKING_FEE) BigDecimal restockingFee,
            @JsonProperty(CrmResponseKey.Json.CONDITION) String condition,
            @JsonProperty(CrmResponseKey.Json.LOT_ID) UUID lotId,
            @JsonProperty(CrmResponseKey.Json.SERIAL_NOS) JsonNode serialNos) {}

    public record SalesReturnListItemDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.RMA_NO) String rmaNo,
            @JsonProperty(CrmResponseKey.Json.ORDER_ID) UUID orderId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_DISPLAY) String accountDisplay,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.METHOD) String method,
            @JsonProperty(CrmResponseKey.Json.REASON_CODE) String reasonCode,
            @JsonProperty(CrmResponseKey.Json.RESTOCKING_FEE) BigDecimal restockingFee,
            @JsonProperty(CrmResponseKey.Json.ACCEPTED_RETURN_AMOUNT) BigDecimal acceptedReturnAmount,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record SalesReturnDetailDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.RMA_NO) String rmaNo,
            @JsonProperty(CrmResponseKey.Json.ORDER_ID) UUID orderId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_DISPLAY) String accountDisplay,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.METHOD) String method,
            @JsonProperty(CrmResponseKey.Json.REASON_CODE) String reasonCode,
            @JsonProperty(CrmResponseKey.Json.REASON_NOTE) String reasonNote,
            @JsonProperty(CrmResponseKey.Json.RESTOCKING_FEE) BigDecimal restockingFee,
            @JsonProperty(CrmResponseKey.Json.ACCEPTED_RETURN_AMOUNT) BigDecimal acceptedReturnAmount,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.INVENTORY_VOUCHER_ID) UUID inventoryVoucherId,
            @JsonProperty(CrmResponseKey.Json.INVENTORY_VOUCHER_NO) String inventoryVoucherNo,
            @JsonProperty(CrmResponseKey.Json.STOCK_RECEIVED_AT) Instant stockReceivedAt,
            @JsonProperty(CrmResponseKey.Json.EXCHANGE_ORDER_ID) UUID exchangeOrderId,
            @JsonProperty(CrmResponseKey.Json.REQUESTED_BY) UUID requestedBy,
            @JsonProperty(CrmResponseKey.Json.APPROVED_BY) UUID approvedBy,
            @JsonProperty(CrmResponseKey.Json.APPROVED_AT) Instant approvedAt,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt,
            @JsonProperty(CrmResponseKey.Json.LINES) List<SalesReturnLineDto> lines,
            @JsonProperty(CrmResponseKey.Json.APPROVAL_TASK_ID) UUID approvalTaskId) {}

    public record ReturnSettlementDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.RMA_ID) UUID rmaId,
            @JsonProperty(CrmResponseKey.Json.METHOD) String method,
            @JsonProperty(CrmResponseKey.Json.LEDGER_ENTRY_ID) UUID ledgerEntryId,
            @JsonProperty(CrmResponseKey.Json.REFUND_RECEIPT_ID) UUID refundReceiptId,
            @JsonProperty(CrmResponseKey.Json.EXCHANGE_ORDER_ID) UUID exchangeOrderId,
            @JsonProperty(CrmResponseKey.Json.AMOUNT) BigDecimal amount,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt) {}
}
