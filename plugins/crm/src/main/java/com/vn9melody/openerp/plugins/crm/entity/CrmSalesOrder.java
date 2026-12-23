package com.vn9melody.openerp.plugins.crm.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.registry.RegisterEntity;
import com.vn9melody.openerp.plugins.crm.enums.ConfirmationMode;
import com.vn9melody.openerp.plugins.crm.enums.QuotationSourceType;
import com.vn9melody.openerp.plugins.crm.enums.SalesOrderStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.lang.String;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** CRM entity CrmSalesOrder -> crm_sales_orders. Registered in Entity Registry (moduleKey="crm"). */
@Entity
@Table(name = "crm_sales_orders")
@RegisterEntity(
    entityName = "CrmSalesOrder",
    moduleKey = "crm",
    table = "crm_sales_orders",
    schema = "public",
    repositorySignature = "com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderRepository",
    fields = {"id", "tenantId", "orderNo", "accountId", "opportunityId", "quotationId", "quotationVersionId", "contractId", "priceListId", "status", "confirmationMode", "currencyCode", "subtotal", "discountTotal", "taxTotal", "grandTotal", "deliveredAmount", "ownerEmployeeId", "branchId", "teamId", "sourceType", "sourceRefId", "expectedDeliveryDate", "confirmedAt", "confirmedBy", "cancelledAt", "cancelledBy", "closeRemainingReason", "customFieldsData", "formVersion", "archivedAt", "createdBy", "createdAt", "updatedBy", "updatedAt"}
)
public class CrmSalesOrder {

    @Id
    @Column(name = "id", nullable = false)
    public UUID id;
    @Column(name = "tenant_id")
    public UUID tenantId;
    @Column(name = "order_no")
    public String orderNo;
    @Column(name = "account_id")
    public UUID accountId;
    @Column(name = "opportunity_id")
    public UUID opportunityId;
    @Column(name = "quotation_id")
    public UUID quotationId;
    @Column(name = "quotation_version_id")
    public UUID quotationVersionId;
    @Column(name = "contract_id")
    public UUID contractId;
    @Column(name = "price_list_id")
    public UUID priceListId;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    public SalesOrderStatus status;
    @Enumerated(EnumType.STRING)
    @Column(name = "confirmation_mode")
    public ConfirmationMode confirmationMode;
    @Column(name = "currency_code")
    public String currencyCode;
    @Column(name = "subtotal")
    public BigDecimal subtotal;
    @Column(name = "discount_total")
    public BigDecimal discountTotal;
    @Column(name = "tax_total")
    public BigDecimal taxTotal;
    @Column(name = "grand_total")
    public BigDecimal grandTotal;
    @Column(name = "delivered_amount")
    public BigDecimal deliveredAmount;
    @Column(name = "owner_employee_id")
    public UUID ownerEmployeeId;
    @Column(name = "branch_id")
    public UUID branchId;
    @Column(name = "team_id")
    public UUID teamId;
    @Enumerated(EnumType.STRING)
    @Column(name = "source_type")
    public QuotationSourceType sourceType;
    @Column(name = "source_ref_id")
    public UUID sourceRefId;
    @Column(name = "expected_delivery_date")
    public LocalDate expectedDeliveryDate;
    @Column(name = "confirmed_at")
    public Instant confirmedAt;
    @Column(name = "confirmed_by")
    public UUID confirmedBy;
    @Column(name = "cancelled_at")
    public Instant cancelledAt;
    @Column(name = "cancelled_by")
    public UUID cancelledBy;
    @Column(name = "close_remaining_reason")
    public String closeRemainingReason;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_fields_data")
    public JsonNode customFieldsData;
    @Column(name = "form_version")
    public String formVersion;
    @Column(name = "archived_at")
    public Instant archivedAt;
    @Column(name = "created_by")
    public UUID createdBy;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_by")
    public UUID updatedBy;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public CrmSalesOrder() {
    }
}
