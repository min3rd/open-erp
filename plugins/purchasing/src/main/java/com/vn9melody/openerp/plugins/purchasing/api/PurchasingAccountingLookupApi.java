package com.vn9melody.openerp.plugins.purchasing.api;

import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * In-process read-only supplier and vendor-bill lookup contract published by
 * {@code purchasing} for {@code accounting} (Sprint 17 deep integration).
 * Exposes pure DTO records only; no JPA entity leaks across module boundaries.
 */
public interface PurchasingAccountingLookupApi {

    PageResult<SupplierRef> listSuppliers(String q, int page, int size);

    PageResult<VendorBillPayableRef> listPostedVendorBills(int page, int size);

    record SupplierRef(UUID id, String code, String name, String taxCode,
                       String currencyCode, String status) {}

    record VendorBillPayableRef(UUID id, String billCode, UUID supplierId, String supplierName,
                                String supplierTaxCode, String currencyCode,
                                BigDecimal subtotal, BigDecimal taxTotal, BigDecimal grandTotal,
                                BigDecimal paidAmount, LocalDate invoiceDate, LocalDate dueDate,
                                String status) {}
}
