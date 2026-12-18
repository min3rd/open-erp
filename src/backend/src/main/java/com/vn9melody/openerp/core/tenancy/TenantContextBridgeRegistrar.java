package com.vn9melody.openerp.core.tenancy;

import com.vn9melody.openerp.plugins.spi.TenantContextBridge;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;

/**
 * Registers Core's request-scoped tenant reader with the plugin persistence
 * SPI bridge at startup. The SPI jar is loaded by a parent class loader in the
 * Quarkus runtime, so its reflective lookup of {@link TenantJpaContext} alone
 * cannot see application classes; this direct registration makes module
 * persistence units (typed Panache/JPQL) resolve the same authenticated tenant
 * as Core inside HTTP requests, background jobs and tests.
 */
@ApplicationScoped
public class TenantContextBridgeRegistrar {

    void onStart(@Observes StartupEvent event) {
        TenantContextBridge.setTenantProvider(TenantJpaContext::currentTenantId);
    }
}
