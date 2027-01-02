package com.vn9melody.openerp.plugins.crm.api;

import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * In-process read-only customer and sales-order lookup contract published by
 * {@code crm} for {@code accounting} (Sprint 17 deep integration).
 * Exposes pure DTO records only; no JPA entity leaks across module boundaries.
 */
public interface CrmAccountingLookupApi {

    PageResult<CustomerRef> listCustomers(String q, int page, int size);

    PageResult<SalesOrderReceivableRef> listConfirmedSalesOrders(int page, int size);

    record CustomerRef(UUID id, String code, String name, String taxCode,
                       String currencyCode, String status) {}

    record SalesOrderReceivableRef(UUID id, String orderNo, UUID customerId, String customerName,
                                   String customerTaxCode, String currencyCode,
                                   BigDecimal grandTotal, LocalDate orderDate,
                                   LocalDate dueDate, String status) {}
}
