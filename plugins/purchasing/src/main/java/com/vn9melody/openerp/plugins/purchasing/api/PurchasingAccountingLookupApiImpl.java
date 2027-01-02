package com.vn9melody.openerp.plugins.purchasing.api;

import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.purchasing.entity.PurSuppliers;
import com.vn9melody.openerp.plugins.purchasing.entity.PurVendorBills;
import com.vn9melody.openerp.plugins.purchasing.repository.PurSuppliersRepository;
import com.vn9melody.openerp.plugins.purchasing.repository.PurVendorBillsRepository;
import com.vn9melody.openerp.plugins.purchasing.service.PurchasingContextSupport;
import com.vn9melody.openerp.plugins.purchasing.service.PurchasingTx;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@ApplicationScoped
public class PurchasingAccountingLookupApiImpl implements PurchasingAccountingLookupApi {

    private static final Set<String> POSTED_BILL_STATUSES =
            Set.of("READY_FOR_PAYMENT", "PARTIALLY_PAID", "PAID");

    @Inject PurchasingContextSupport ctx;
    @Inject PurchasingTx tx;
    @Inject @PersistenceUnit("pu-purchasing") PurSuppliersRepository suppliers;
    @Inject @PersistenceUnit("pu-purchasing") PurVendorBillsRepository bills;

    @Override
    public PageResult<SupplierRef> listSuppliers(String q, int page, int size) {
        if (!ctx.isModuleActive("purchasing")) {
            return PageResult.of(List.of(), Math.max(0, page), Math.max(1, size), 0);
        }
        UUID tenantId = ctx.tenantId();
        String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 200));
        return tx.run(tenantId, () -> {
            List<SupplierRef> all = suppliers.list("tenantId = ?1", tenantId).stream()
                    .filter(s -> needle.isEmpty()
                            || (s.supplierCode != null && s.supplierCode.toLowerCase(Locale.ROOT).contains(needle))
                            || (s.name != null && s.name.toLowerCase(Locale.ROOT).contains(needle))
                            || (s.taxCode != null && s.taxCode.toLowerCase(Locale.ROOT).contains(needle)))
                    .sorted(Comparator.comparing(s -> s.supplierCode == null ? "" : s.supplierCode))
                    .map(s -> new SupplierRef(
                            s.id, s.supplierCode, s.name, s.taxCode,
                            s.currencyCode == null ? "VND" : s.currencyCode,
                            s.lifecycleStatus == null ? "ACTIVE" : s.lifecycleStatus))
                    .toList();
            int from = Math.min(all.size(), safePage * safeSize);
            int to = Math.min(all.size(), from + safeSize);
            return PageResult.of(all.subList(from, to), safePage, safeSize, all.size());
        });
    }

    @Override
    public PageResult<VendorBillPayableRef> listPostedVendorBills(int page, int size) {
        if (!ctx.isModuleActive("purchasing")) {
            return PageResult.of(List.of(), Math.max(0, page), Math.max(1, size), 0);
        }
        UUID tenantId = ctx.tenantId();
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 200));
        return tx.run(tenantId, () -> {
            Map<UUID, PurSuppliers> supMap = new HashMap<>();
            for (PurSuppliers s : suppliers.list("tenantId = ?1", tenantId)) {
                supMap.put(s.id, s);
            }
            List<VendorBillPayableRef> all = bills.list("tenantId = ?1", tenantId).stream()
                    .filter(b -> b.status != null && POSTED_BILL_STATUSES.contains(b.status))
                    .sorted(Comparator.comparing((PurVendorBills b) -> b.invoiceDate == null ? java.time.LocalDate.MIN : b.invoiceDate).reversed())
                    .map(b -> {
                        PurSuppliers s = b.supplierId == null ? null : supMap.get(b.supplierId);
                        return new VendorBillPayableRef(
                                b.id, b.billCode, b.supplierId,
                                s == null ? "" : s.name,
                                s == null ? null : s.taxCode,
                                s != null && s.currencyCode != null ? s.currencyCode : "VND",
                                nz(b.subtotal), nz(b.taxTotal), nz(b.grandTotal), nz(b.paidAmount),
                                b.invoiceDate, b.dueDate, b.status);
                    }).toList();
            int from = Math.min(all.size(), safePage * safeSize);
            int to = Math.min(all.size(), from + safeSize);
            return PageResult.of(all.subList(from, to), safePage, safeSize, all.size());
        });
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
