package com.vn9melody.openerp.plugins.purchasing.service;

import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Status;
import jakarta.transaction.TransactionManager;
import java.util.UUID;
import java.util.function.Supplier;

/** Single JTA + TenantGUC transaction entry point for Purchasing. */
@ApplicationScoped
public class PurchasingTx {

    @Inject TransactionManager transactionManager;

    public <T> T run(UUID tenantId, Supplier<T> work) {
        if (tenantId == null) {
            throw new IllegalStateException("Authenticated tenant context is required");
        }
        if (isActiveTransaction()) {
            UUID current = TenantContextBridge.currentTenantId();
            if (current != null && !current.equals(tenantId)) {
                throw new IllegalStateException("Tenant mismatch in active transaction");
            }
            return TenantContextBridge.withTenant(tenantId, work);
        }
        return TenantContextBridge.withTenant(tenantId, () -> QuarkusTransaction.requiringNew()
                .call(() -> TenantContextBridge.withTenant(tenantId, work)));
    }

    private boolean isActiveTransaction() {
        try {
            int s = transactionManager.getStatus();
            return s == Status.STATUS_ACTIVE || s == Status.STATUS_MARKED_ROLLBACK;
        } catch (Exception e) {
            return false;
        }
    }
}
