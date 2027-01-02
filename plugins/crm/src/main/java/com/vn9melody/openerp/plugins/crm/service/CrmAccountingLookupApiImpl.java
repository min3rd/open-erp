package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.port.ModuleStatusPort;
import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmAccountingLookupApi;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrder;
import com.vn9melody.openerp.plugins.crm.enums.SalesOrderStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderRepository;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@ApplicationScoped
public class CrmAccountingLookupApiImpl implements CrmAccountingLookupApi {

    private static final Set<SalesOrderStatus> RECEIVABLE_STATUSES = Set.of(
            SalesOrderStatus.CONFIRMED, SalesOrderStatus.CONFIRMED_BACKORDER);

    @Inject CrmContextSupport ctx;
    @Inject Instance<ModuleStatusPort> moduleStatus;
    @Inject @PersistenceUnit("pu-crm") CrmAccountRepository accounts;
    @Inject @PersistenceUnit("pu-crm") CrmSalesOrderRepository orders;

    private boolean isCrmActive() {
        return moduleStatus == null || moduleStatus.isUnsatisfied() || moduleStatus.get().isActive("crm");
    }

    @Override
    @Transactional
    public PageResult<CustomerRef> listCustomers(String q, int page, int size) {
        if (!isCrmActive()) {
            return PageResult.of(List.of(), Math.max(0, page), Math.max(1, size), 0);
        }
        UUID tenantId = ctx.tenantId();
        String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 200));
        return TenantContextBridge.withTenant(tenantId, () -> {
            List<CustomerRef> all = accounts.list("tenantId = ?1 and archivedAt is null", tenantId).stream()
                    .filter(a -> needle.isEmpty()
                            || (a.accountCode != null && a.accountCode.toLowerCase(Locale.ROOT).contains(needle))
                            || (a.name != null && a.name.toLowerCase(Locale.ROOT).contains(needle))
                            || (a.taxCode != null && a.taxCode.toLowerCase(Locale.ROOT).contains(needle)))
                    .sorted(Comparator.comparing(a -> a.accountCode == null ? "" : a.accountCode))
                    .map(a -> new CustomerRef(
                            a.id, a.accountCode, a.name, a.taxCode,
                            a.currencyCode == null ? "VND" : a.currencyCode,
                            a.status == null ? "ACTIVE" : a.status.name()))
                    .toList();
            int from = Math.min(all.size(), safePage * safeSize);
            int to = Math.min(all.size(), from + safeSize);
            return PageResult.of(all.subList(from, to), safePage, safeSize, all.size());
        });
    }

    @Override
    @Transactional
    public PageResult<SalesOrderReceivableRef> listConfirmedSalesOrders(int page, int size) {
        if (!isCrmActive()) {
            return PageResult.of(List.of(), Math.max(0, page), Math.max(1, size), 0);
        }
        UUID tenantId = ctx.tenantId();
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 200));
        return TenantContextBridge.withTenant(tenantId, () -> {
            Map<UUID, CrmAccount> acctMap = new HashMap<>();
            for (CrmAccount a : accounts.list("tenantId = ?1", tenantId)) {
                acctMap.put(a.id, a);
            }
            List<SalesOrderReceivableRef> all = orders.list("tenantId = ?1 and archivedAt is null", tenantId).stream()
                    .filter(o -> o.status != null && RECEIVABLE_STATUSES.contains(o.status))
                    .sorted(Comparator.comparing((CrmSalesOrder o) -> o.confirmedAt == null ? java.time.Instant.EPOCH : o.confirmedAt).reversed())
                    .map(o -> {
                        CrmAccount a = o.accountId == null ? null : acctMap.get(o.accountId);
                        LocalDate orderDate = o.confirmedAt != null
                                ? o.confirmedAt.atZone(ZoneOffset.UTC).toLocalDate()
                                : (o.createdAt != null ? o.createdAt.atZone(ZoneOffset.UTC).toLocalDate() : LocalDate.now());
                        LocalDate dueDate = o.expectedDeliveryDate != null ? o.expectedDeliveryDate : orderDate.plusDays(30);
                        return new SalesOrderReceivableRef(
                                o.id, o.orderNo, o.accountId,
                                a == null ? "" : a.name,
                                a == null ? null : a.taxCode,
                                o.currencyCode == null ? "VND" : o.currencyCode,
                                o.grandTotal == null ? BigDecimal.ZERO : o.grandTotal,
                                orderDate, dueDate, o.status.name());
                    }).toList();
            int from = Math.min(all.size(), safePage * safeSize);
            int to = Math.min(all.size(), from + safeSize);
            return PageResult.of(all.subList(from, to), safePage, safeSize, all.size());
        });
    }
}
