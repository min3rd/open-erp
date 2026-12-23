package com.vn9melody.openerp.plugins.crm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** CRM Sales Order DTO records (DES-API-S14-001 §5.7, TASK-809). */
public final class CrmSalesOrderDtos {
    private CrmSalesOrderDtos() {}

    public record SalesOrderLineInput(
            @JsonProperty(CrmResponseKey.Json.SKU_ID) UUID skuId,
            @JsonProperty(CrmResponseKey.Json.SKU_CODE) String skuCode,
            @JsonProperty(CrmResponseKey.Json.DESCRIPTION) String description,
            @JsonProperty(CrmResponseKey.Json.UOM_CODE) String uomCode,
            @JsonProperty(CrmResponseKey.Json.QTY) BigDecimal qty,
            @JsonProperty(CrmResponseKey.Json.UNIT_PRICE) BigDecimal unitPrice,
            @JsonProperty(CrmResponseKey.Json.DISCOUNT_PCT) BigDecimal discountPct,
            @JsonProperty(CrmResponseKey.Json.TAX_RATE) BigDecimal taxRate,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion) {}

    public record CreateSalesOrderRequest(
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.OPPORTUNITY_ID) UUID opportunityId,
            @JsonProperty(CrmResponseKey.Json.QUOTATION_ID) UUID quotationId,
            @JsonProperty(CrmResponseKey.Json.CONTRACT_ID) UUID contractId,
            @JsonProperty(CrmResponseKey.Json.PRICE_LIST_ID) UUID priceListId,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.EXPECTED_DELIVERY_DATE) LocalDate expectedDeliveryDate,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.SOURCE_TYPE) String sourceType,
            @JsonProperty(CrmResponseKey.Json.SOURCE_REF_ID) UUID sourceRefId,
            @JsonProperty(CrmResponseKey.Json.LINES) List<SalesOrderLineInput> lines,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record UpdateSalesOrderRequest(
            @JsonProperty(CrmResponseKey.Json.EXPECTED_DELIVERY_DATE) LocalDate expectedDeliveryDate,
            @JsonProperty(CrmResponseKey.Json.LINES) List<SalesOrderLineInput> lines,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion) {}

    public record ConfirmSalesOrderRequest(
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey,
            @JsonProperty(CrmResponseKey.Json.NOTE) String note) {}

    public record ReserveBackorderRequest(
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey,
            @JsonProperty(CrmResponseKey.Json.WAREHOUSE_ID) UUID warehouseId,
            @JsonProperty(CrmResponseKey.Json.LINES) List<SalesOrderLineInput> lines) {}

    public record CancelSalesOrderRequest(
            @JsonProperty(CrmResponseKey.Json.REASON) String reason,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record CloseRemainingRequest(
            @JsonProperty(CrmResponseKey.Json.REASON) String reason) {}

    public record SalesOrderLineDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.LINE_NO) Integer lineNo,
            @JsonProperty(CrmResponseKey.Json.SKU_ID) UUID skuId,
            @JsonProperty(CrmResponseKey.Json.SKU_CODE) String skuCode,
            @JsonProperty(CrmResponseKey.Json.DESCRIPTION) String description,
            @JsonProperty(CrmResponseKey.Json.UOM_CODE) String uomCode,
            @JsonProperty(CrmResponseKey.Json.QTY) BigDecimal qty,
            @JsonProperty(CrmResponseKey.Json.DELIVERED_QTY) BigDecimal deliveredQty,
            @JsonProperty(CrmResponseKey.Json.CLOSED_REMAINING_QTY) BigDecimal closedRemainingQty,
            @JsonProperty(CrmResponseKey.Json.RESERVED_QTY) BigDecimal reservedQty,
            @JsonProperty(CrmResponseKey.Json.UNIT_PRICE) BigDecimal unitPrice,
            @JsonProperty(CrmResponseKey.Json.DISCOUNT_PCT) BigDecimal discountPct,
            @JsonProperty(CrmResponseKey.Json.DISCOUNT_AMOUNT) BigDecimal discountAmount,
            @JsonProperty(CrmResponseKey.Json.TAX_RATE) BigDecimal taxRate,
            @JsonProperty(CrmResponseKey.Json.LINE_SUBTOTAL) BigDecimal lineSubtotal,
            @JsonProperty(CrmResponseKey.Json.LINE_TOTAL) BigDecimal lineTotal,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion) {}

    public record SalesOrderListItemDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.ORDER_NO) String orderNo,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_DISPLAY) String accountDisplay,
            @JsonProperty(CrmResponseKey.Json.QUOTATION_ID) UUID quotationId,
            @JsonProperty(CrmResponseKey.Json.CONTRACT_ID) UUID contractId,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.CONFIRMATION_MODE) String confirmationMode,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.GRAND_TOTAL) BigDecimal grandTotal,
            @JsonProperty(CrmResponseKey.Json.DELIVERED_AMOUNT) BigDecimal deliveredAmount,
            @JsonProperty(CrmResponseKey.Json.EXPECTED_DELIVERY_DATE) LocalDate expectedDeliveryDate,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.OWNER_DISPLAY) String ownerDisplay,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record SalesOrderDetailDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.ORDER_NO) String orderNo,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_DISPLAY) String accountDisplay,
            @JsonProperty(CrmResponseKey.Json.OPPORTUNITY_ID) UUID opportunityId,
            @JsonProperty(CrmResponseKey.Json.QUOTATION_ID) UUID quotationId,
            @JsonProperty(CrmResponseKey.Json.QUOTATION_VERSION_ID) UUID quotationVersionId,
            @JsonProperty(CrmResponseKey.Json.CONTRACT_ID) UUID contractId,
            @JsonProperty(CrmResponseKey.Json.PRICE_LIST_ID) UUID priceListId,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.CONFIRMATION_MODE) String confirmationMode,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.SUBTOTAL) BigDecimal subtotal,
            @JsonProperty(CrmResponseKey.Json.DISCOUNT_TOTAL) BigDecimal discountTotal,
            @JsonProperty(CrmResponseKey.Json.TAX_TOTAL) BigDecimal taxTotal,
            @JsonProperty(CrmResponseKey.Json.GRAND_TOTAL) BigDecimal grandTotal,
            @JsonProperty(CrmResponseKey.Json.DELIVERED_AMOUNT) BigDecimal deliveredAmount,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.OWNER_DISPLAY) String ownerDisplay,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.SOURCE_TYPE) String sourceType,
            @JsonProperty(CrmResponseKey.Json.SOURCE_REF_ID) UUID sourceRefId,
            @JsonProperty(CrmResponseKey.Json.EXPECTED_DELIVERY_DATE) LocalDate expectedDeliveryDate,
            @JsonProperty(CrmResponseKey.Json.CONFIRMED_AT) Instant confirmedAt,
            @JsonProperty(CrmResponseKey.Json.CONFIRMED_BY) UUID confirmedBy,
            @JsonProperty(CrmResponseKey.Json.CANCELLED_AT) Instant cancelledAt,
            @JsonProperty(CrmResponseKey.Json.CANCELLED_BY) UUID cancelledBy,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.ARCHIVED_AT) Instant archivedAt,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt,
            @JsonProperty(CrmResponseKey.Json.LINES) List<SalesOrderLineDto> lines,
            @JsonProperty(CrmResponseKey.Json.APPROVAL_TASK_ID) UUID approvalTaskId) {}

    public record CreditCheckResultDto(
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.CREDIT_LIMIT) BigDecimal creditLimit,
            @JsonProperty(CrmResponseKey.Json.CREDIT_LIMIT_UNLIMITED) Boolean creditLimitUnlimited,
            @JsonProperty(CrmResponseKey.Json.OPEN_RECEIVABLE) BigDecimal openReceivable,
            @JsonProperty(CrmResponseKey.Json.PENDING_EXPOSURE) BigDecimal pendingExposure,
            @JsonProperty(CrmResponseKey.Json.REMAINING_CREDIT) BigDecimal remainingCredit,
            @JsonProperty(CrmResponseKey.Json.REQUIRED_AMOUNT) BigDecimal requiredAmount,
            @JsonProperty(CrmResponseKey.Json.ALLOWED) Boolean allowed,
            @JsonProperty(CrmResponseKey.Json.OVERRIDE_NEEDED) Boolean overrideNeeded) {}

    public record ReservationLineDto(
            @JsonProperty(CrmResponseKey.Json.RESERVATION_ID) UUID reservationId,
            @JsonProperty(CrmResponseKey.Json.SKU_ID) UUID skuId,
            @JsonProperty(CrmResponseKey.Json.WAREHOUSE_ID) UUID warehouseId,
            @JsonProperty(CrmResponseKey.Json.QTY) BigDecimal qty,
            @JsonProperty(CrmResponseKey.Json.UOM_CODE) String uomCode,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status) {}

    public record SalesOrderConfirmResultDto(
            @JsonProperty(CrmResponseKey.Json.SALES_ORDER_ID) UUID salesOrderId,
            @JsonProperty(CrmResponseKey.Json.ORDER_NO) String orderNo,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.CONFIRMATION_MODE) String confirmationMode,
            @JsonProperty(CrmResponseKey.Json.RESERVATION_LINES) List<ReservationLineDto> reservationLines,
            @JsonProperty(CrmResponseKey.Json.PENDING_EXPOSURE) BigDecimal pendingExposure,
            @JsonProperty(CrmResponseKey.Json.REQUIRED_AMOUNT) BigDecimal requiredAmount,
            @JsonProperty(CrmResponseKey.Json.OVERRIDE_NEEDED) Boolean overrideNeeded,
            @JsonProperty(CrmResponseKey.Json.WORKFLOW_INSTANCE_ID) UUID workflowInstanceId) {}

    public record DeliveryProgressDto(
            @JsonProperty(CrmResponseKey.Json.VOUCHER_ID) UUID voucherId,
            @JsonProperty(CrmResponseKey.Json.VOUCHER_NO) String voucherNo,
            @JsonProperty(CrmResponseKey.Json.POSTED_AT) Instant postedAt,
            @JsonProperty(CrmResponseKey.Json.QUANTITY) BigDecimal quantity,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status) {}

    public record ReservationRefDto(
            @JsonProperty(CrmResponseKey.Json.RESERVATION_ID) UUID reservationId,
            @JsonProperty(CrmResponseKey.Json.SKU_ID) UUID skuId,
            @JsonProperty(CrmResponseKey.Json.WAREHOUSE_ID) UUID warehouseId,
            @JsonProperty(CrmResponseKey.Json.QTY) BigDecimal qty,
            @JsonProperty(CrmResponseKey.Json.UOM_CODE) String uomCode,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status) {}
}
