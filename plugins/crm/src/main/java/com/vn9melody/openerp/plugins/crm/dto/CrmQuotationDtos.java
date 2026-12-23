package com.vn9melody.openerp.plugins.crm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** CRM Price List / Quotation DTO records (DES-API §5.5–§5.6). */
public final class CrmQuotationDtos {
    private CrmQuotationDtos() {}

    public record CreatePriceListRequest(
            @JsonProperty(CrmResponseKey.Json.CODE) String code,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.APPLIES_TO) String appliesTo,
            @JsonProperty(CrmResponseKey.Json.CUSTOMER_ID) UUID customerId,
            @JsonProperty(CrmResponseKey.Json.TIER) String tier,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.VALID_FROM) LocalDate validFrom,
            @JsonProperty(CrmResponseKey.Json.VALID_TO) LocalDate validTo,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) Integer priority,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive) {}

    public record UpdatePriceListRequest(
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.APPLIES_TO) String appliesTo,
            @JsonProperty(CrmResponseKey.Json.CUSTOMER_ID) UUID customerId,
            @JsonProperty(CrmResponseKey.Json.TIER) String tier,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.VALID_FROM) LocalDate validFrom,
            @JsonProperty(CrmResponseKey.Json.VALID_TO) LocalDate validTo,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) Integer priority,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive) {}

    public record PriceListDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.CODE) String code,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.APPLIES_TO) String appliesTo,
            @JsonProperty(CrmResponseKey.Json.CUSTOMER_ID) UUID customerId,
            @JsonProperty(CrmResponseKey.Json.TIER) String tier,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.VALID_FROM) LocalDate validFrom,
            @JsonProperty(CrmResponseKey.Json.VALID_TO) LocalDate validTo,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) Integer priority,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record PriceListDetailDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.CODE) String code,
            @JsonProperty(CrmResponseKey.Json.NAME) String name,
            @JsonProperty(CrmResponseKey.Json.APPLIES_TO) String appliesTo,
            @JsonProperty(CrmResponseKey.Json.CUSTOMER_ID) UUID customerId,
            @JsonProperty(CrmResponseKey.Json.TIER) String tier,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.VALID_FROM) LocalDate validFrom,
            @JsonProperty(CrmResponseKey.Json.VALID_TO) LocalDate validTo,
            @JsonProperty(CrmResponseKey.Json.PRIORITY) Integer priority,
            @JsonProperty(CrmResponseKey.Json.IS_ACTIVE) Boolean isActive,
            @JsonProperty(CrmResponseKey.Json.ITEMS_COUNT) long itemsCount,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record CreatePriceListItemRequest(
            @JsonProperty(CrmResponseKey.Json.SKU_ID) UUID skuId,
            @JsonProperty(CrmResponseKey.Json.UOM_CODE) String uomCode,
            @JsonProperty(CrmResponseKey.Json.UNIT_PRICE) BigDecimal unitPrice,
            @JsonProperty(CrmResponseKey.Json.MIN_QTY) BigDecimal minQty,
            @JsonProperty(CrmResponseKey.Json.DISCOUNT_PCT) BigDecimal discountPct) {}

    public record UpdatePriceListItemRequest(
            @JsonProperty(CrmResponseKey.Json.UOM_CODE) String uomCode,
            @JsonProperty(CrmResponseKey.Json.UNIT_PRICE) BigDecimal unitPrice,
            @JsonProperty(CrmResponseKey.Json.MIN_QTY) BigDecimal minQty,
            @JsonProperty(CrmResponseKey.Json.DISCOUNT_PCT) BigDecimal discountPct) {}

    public record PriceListItemDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.PRICE_LIST_ID) UUID priceListId,
            @JsonProperty(CrmResponseKey.Json.SKU_ID) UUID skuId,
            @JsonProperty(CrmResponseKey.Json.SKU_CODE) String skuCode,
            @JsonProperty(CrmResponseKey.Json.SKU_NAME) String skuName,
            @JsonProperty(CrmResponseKey.Json.UOM_CODE) String uomCode,
            @JsonProperty(CrmResponseKey.Json.UNIT_PRICE) BigDecimal unitPrice,
            @JsonProperty(CrmResponseKey.Json.MIN_QTY) BigDecimal minQty,
            @JsonProperty(CrmResponseKey.Json.DISCOUNT_PCT) BigDecimal discountPct,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record QuotationLineInput(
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

    public record CreateQuotationRequest(
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.OPPORTUNITY_ID) UUID opportunityId,
            @JsonProperty(CrmResponseKey.Json.CONTACT_ID) UUID contactId,
            @JsonProperty(CrmResponseKey.Json.PRICE_LIST_ID) UUID priceListId,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.VALID_UNTIL) LocalDate validUntil,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.SOURCE_TYPE) String sourceType,
            @JsonProperty(CrmResponseKey.Json.SOURCE_REF_ID) UUID sourceRefId,
            @JsonProperty(CrmResponseKey.Json.LINES) List<QuotationLineInput> lines,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record UpdateQuotationRequest(
            @JsonProperty(CrmResponseKey.Json.CONTACT_ID) UUID contactId,
            @JsonProperty(CrmResponseKey.Json.PRICE_LIST_ID) UUID priceListId,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.VALID_UNTIL) LocalDate validUntil,
            @JsonProperty(CrmResponseKey.Json.LINES) List<QuotationLineInput> lines,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion) {}

    public record CreateRevisionRequest(
            @JsonProperty(CrmResponseKey.Json.REVISION_REASON) String revisionReason,
            @JsonProperty(CrmResponseKey.Json.LINES) List<QuotationLineInput> lines,
            @JsonProperty(CrmResponseKey.Json.VALID_UNTIL) LocalDate validUntil,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record ReplaceQuotationLinesRequest(
            @JsonProperty(CrmResponseKey.Json.LINES) List<QuotationLineInput> lines) {}

    public record SubmitQuotationRequest(
            @JsonProperty(CrmResponseKey.Json.NOTE) String note,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record ApprovalActionRequest(
            @JsonProperty(CrmResponseKey.Json.TASK_ID) UUID taskId,
            @JsonProperty(CrmResponseKey.Json.ACTION) String action,
            @JsonProperty(CrmResponseKey.Json.COMMENT) String comment,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record AcceptQuotationRequest(
            @JsonProperty(CrmResponseKey.Json.NOTE) String note,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record ConvertQuotationRequest(
            @JsonProperty(CrmResponseKey.Json.EXPECTED_DELIVERY_DATE) LocalDate expectedDeliveryDate,
            @JsonProperty(CrmResponseKey.Json.NOTE) String note,
            @JsonProperty(CrmResponseKey.Json.IDEMPOTENCY_KEY) String idempotencyKey) {}

    public record QuotationLineDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.LINE_NO) Integer lineNo,
            @JsonProperty(CrmResponseKey.Json.SKU_ID) UUID skuId,
            @JsonProperty(CrmResponseKey.Json.SKU_CODE) String skuCode,
            @JsonProperty(CrmResponseKey.Json.DESCRIPTION) String description,
            @JsonProperty(CrmResponseKey.Json.UOM_CODE) String uomCode,
            @JsonProperty(CrmResponseKey.Json.QTY) BigDecimal qty,
            @JsonProperty(CrmResponseKey.Json.UNIT_PRICE) BigDecimal unitPrice,
            @JsonProperty(CrmResponseKey.Json.DISCOUNT_PCT) BigDecimal discountPct,
            @JsonProperty(CrmResponseKey.Json.DISCOUNT_AMOUNT) BigDecimal discountAmount,
            @JsonProperty(CrmResponseKey.Json.TAX_RATE) BigDecimal taxRate,
            @JsonProperty(CrmResponseKey.Json.LINE_SUBTOTAL) BigDecimal lineSubtotal,
            @JsonProperty(CrmResponseKey.Json.LINE_TOTAL) BigDecimal lineTotal,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.AVAILABLE_QTY) BigDecimal availableQty) {}

    public record QuotationVersionSummaryDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.VERSION_NO) Integer versionNo,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.SUBTOTAL) BigDecimal subtotal,
            @JsonProperty(CrmResponseKey.Json.DISCOUNT_TOTAL) BigDecimal discountTotal,
            @JsonProperty(CrmResponseKey.Json.TAX_TOTAL) BigDecimal taxTotal,
            @JsonProperty(CrmResponseKey.Json.GRAND_TOTAL) BigDecimal grandTotal,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.VALID_UNTIL) LocalDate validUntil,
            @JsonProperty(CrmResponseKey.Json.REVISION_REASON) String revisionReason,
            @JsonProperty(CrmResponseKey.Json.IS_CURRENT) Boolean isCurrent,
            @JsonProperty(CrmResponseKey.Json.APPROVED_AT) Instant approvedAt,
            @JsonProperty(CrmResponseKey.Json.APPROVED_BY) UUID approvedBy,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt) {}

    public record QuotationVersionDetailDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.QUOTATION_ID) UUID quotationId,
            @JsonProperty(CrmResponseKey.Json.VERSION_NO) Integer versionNo,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.SUBTOTAL) BigDecimal subtotal,
            @JsonProperty(CrmResponseKey.Json.DISCOUNT_TOTAL) BigDecimal discountTotal,
            @JsonProperty(CrmResponseKey.Json.TAX_TOTAL) BigDecimal taxTotal,
            @JsonProperty(CrmResponseKey.Json.GRAND_TOTAL) BigDecimal grandTotal,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.VALID_UNTIL) LocalDate validUntil,
            @JsonProperty(CrmResponseKey.Json.REVISION_REASON) String revisionReason,
            @JsonProperty(CrmResponseKey.Json.IS_CURRENT) Boolean isCurrent,
            @JsonProperty(CrmResponseKey.Json.APPROVED_AT) Instant approvedAt,
            @JsonProperty(CrmResponseKey.Json.APPROVED_BY) UUID approvedBy,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.LINES) List<QuotationLineDto> lines) {}

    public record QuotationListItemDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.QUOTATION_NO) String quotationNo,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_DISPLAY) String accountDisplay,
            @JsonProperty(CrmResponseKey.Json.OPPORTUNITY_ID) UUID opportunityId,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.GRAND_TOTAL) BigDecimal grandTotal,
            @JsonProperty(CrmResponseKey.Json.VALID_UNTIL) LocalDate validUntil,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.OWNER_DISPLAY) String ownerDisplay,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.SOURCE_TYPE) String sourceType,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt) {}

    public record QuotationDetailDto(
            @JsonProperty(CrmResponseKey.Json.ID) UUID id,
            @JsonProperty(CrmResponseKey.Json.QUOTATION_NO) String quotationNo,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_ID) UUID accountId,
            @JsonProperty(CrmResponseKey.Json.ACCOUNT_DISPLAY) String accountDisplay,
            @JsonProperty(CrmResponseKey.Json.OPPORTUNITY_ID) UUID opportunityId,
            @JsonProperty(CrmResponseKey.Json.CONTACT_ID) UUID contactId,
            @JsonProperty(CrmResponseKey.Json.PRICE_LIST_ID) UUID priceListId,
            @JsonProperty(CrmResponseKey.Json.STATUS) String status,
            @JsonProperty(CrmResponseKey.Json.CURRENT_VERSION_ID) UUID currentVersionId,
            @JsonProperty(CrmResponseKey.Json.CURRENCY_CODE) String currencyCode,
            @JsonProperty(CrmResponseKey.Json.SUBTOTAL) BigDecimal subtotal,
            @JsonProperty(CrmResponseKey.Json.DISCOUNT_TOTAL) BigDecimal discountTotal,
            @JsonProperty(CrmResponseKey.Json.TAX_TOTAL) BigDecimal taxTotal,
            @JsonProperty(CrmResponseKey.Json.GRAND_TOTAL) BigDecimal grandTotal,
            @JsonProperty(CrmResponseKey.Json.VALID_UNTIL) LocalDate validUntil,
            @JsonProperty(CrmResponseKey.Json.OWNER_EMPLOYEE_ID) UUID ownerEmployeeId,
            @JsonProperty(CrmResponseKey.Json.OWNER_DISPLAY) String ownerDisplay,
            @JsonProperty(CrmResponseKey.Json.BRANCH_ID) UUID branchId,
            @JsonProperty(CrmResponseKey.Json.TEAM_ID) UUID teamId,
            @JsonProperty(CrmResponseKey.Json.SOURCE_TYPE) String sourceType,
            @JsonProperty(CrmResponseKey.Json.SOURCE_REF_ID) UUID sourceRefId,
            @JsonProperty(CrmResponseKey.Json.CUSTOM_FIELDS_DATA) JsonNode customFieldsData,
            @JsonProperty(CrmResponseKey.Json.FORM_VERSION) String formVersion,
            @JsonProperty(CrmResponseKey.Json.ARCHIVED_AT) Instant archivedAt,
            @JsonProperty(CrmResponseKey.Json.CREATED_AT) Instant createdAt,
            @JsonProperty(CrmResponseKey.Json.UPDATED_AT) Instant updatedAt,
            @JsonProperty(CrmResponseKey.Json.VERSIONS) List<QuotationVersionSummaryDto> versions,
            @JsonProperty(CrmResponseKey.Json.LINES) List<QuotationLineDto> lines,
            @JsonProperty(CrmResponseKey.Json.APPROVAL_TASK_ID) UUID approvalTaskId) {}
}
