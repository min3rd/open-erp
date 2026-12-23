package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Status;
import jakarta.transaction.TransactionManager;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Single entry point for CRM reads/writes: joins the caller's active JTA
 * transaction (same tenant) or opens a new one, and binds the authenticated
 * tenant into the persistence-unit resolver. No request data can influence the
 * routed schema or tenant GUC.
 */
@ApplicationScoped
public class CrmTx {

    @Inject
    TransactionManager transactionManager;

    public <T> T run(UUID tenantId, Supplier<T> work) {
        if (tenantId == null) {
            throw new IllegalStateException("Authenticated tenant context is required");
        }
        if (isActiveTransaction()) {
            UUID current = TenantContextBridge.currentTenantId();
            if (current != null && !current.equals(tenantId)) {
                throw new IllegalStateException("Tenant context mismatch inside an active transaction");
            }
            return TenantContextBridge.withTenant(tenantId, work);
        }
        return QuarkusTransaction.requiringNew()
            .call(() -> TenantContextBridge.withTenant(tenantId, work));
    }

    private boolean isActiveTransaction() {
        try {
            int status = transactionManager.getStatus();
            return status == Status.STATUS_ACTIVE || status == Status.STATUS_MARKED_ROLLBACK;
        } catch (Exception e) {
            return false;
        }
    }
}
