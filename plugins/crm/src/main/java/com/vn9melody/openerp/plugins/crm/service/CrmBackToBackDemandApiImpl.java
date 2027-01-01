package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.port.PageResult;
import com.vn9melody.openerp.plugins.crm.api.CrmBackToBackDemandApi;
import com.vn9melody.openerp.plugins.crm.entity.CrmAccount;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrder;
import com.vn9melody.openerp.plugins.crm.entity.CrmSalesOrderLine;
import com.vn9melody.openerp.plugins.crm.enums.SalesOrderStatus;
import com.vn9melody.openerp.plugins.crm.repository.CrmAccountRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderLineRepository;
import com.vn9melody.openerp.plugins.crm.repository.CrmSalesOrderRepository;
import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * In-process implementation of {@link CrmBackToBackDemandApi} (Sprint 15 / TASK-831).
 */
@ApplicationScoped
public class CrmBackToBackDemandApiImpl implements CrmBackToBackDemandApi {

    private static final Set<Integer> ALLOWED_SIZES = Set.of(20, 50, 100, 200);

    @Inject CrmContextSupport ctx;
    @Inject @PersistenceUnit("pu-crm") CrmSalesOrderRepository orders;
    @Inject @PersistenceUnit("pu-crm") CrmSalesOrderLineRepository orderLines;
    @Inject @PersistenceUnit("pu-crm") CrmAccountRepository accounts;

    @Override
    @Transactional(TxType.MANDATORY)
    public PageResult<PendingPurchaseDemand> listPendingPurchaseDemands(int page, int size) {
        UUID tenantId = ctx.tenantId();
        int safePage = Math.max(0, page);
        int safeSize = ALLOWED_SIZES.contains(size) ? size : 100;
        return TenantContextBridge.withTenant(tenantId, () -> {
            List<CrmSalesOrder> pendingOrders = orders.list(
                    "tenantId = ?1 and status in (?2, ?3)",
                    tenantId, SalesOrderStatus.CONFIRMED_BACKORDER, SalesOrderStatus.CONFIRMED);
            List<PendingPurchaseDemand> items = new ArrayList<>();
            for (CrmSalesOrder order : pendingOrders) {
                CrmAccount account = order.accountId == null ? null : accounts.findById(order.accountId);
                String customerName = account == null ? null : account.name;
                List<CrmSalesOrderLine> lines = orderLines.list(
                        "tenantId = ?1 and orderId = ?2", tenantId, order.id);
                for (CrmSalesOrderLine line : lines) {
                    BigDecimal ordered = nz(line.qty);
                    BigDecimal delivered = nz(line.deliveredQty);
                    BigDecimal reserved = nz(line.reservedQty);
                    BigDecimal shortage = ordered.subtract(delivered).subtract(reserved);
                    if (shortage.compareTo(BigDecimal.ZERO) > 0 && line.skuId != null) {
                        items.add(new PendingPurchaseDemand(
                                order.id, order.orderNo, line.id, line.skuId, line.skuCode,
                                line.description, line.uomCode == null ? "UNIT" : line.uomCode,
                                shortage, order.expectedDeliveryDate, order.branchId, customerName));
                    }
                }
            }
            int total = items.size();
            int from = Math.min(safePage * safeSize, total);
            int to = Math.min(from + safeSize, total);
            return PageResult.of(items.subList(from, to), safePage, safeSize, total);
        });
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
