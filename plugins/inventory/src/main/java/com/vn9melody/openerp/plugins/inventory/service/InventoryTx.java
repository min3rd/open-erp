package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Single entry point for every inventory read/write: opens a JTA transaction and
 * binds the authenticated tenant into the persistence-unit schema resolver.
 * No request data can influence the routed schema.
 */
@ApplicationScoped
public class InventoryTx {

    public <T> T run(UUID tenantId, Supplier<T> work) {
        if (tenantId == null) {
            throw new IllegalStateException("Authenticated tenant context is required");
        }
        return QuarkusTransaction.requiringNew().call(() -> TenantContextBridge.withTenant(tenantId, work));
    }
}
