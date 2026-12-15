package com.vn9melody.openerp.plugins.inventory.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.inventory.api.InventoryErrorCode;
import com.vn9melody.openerp.plugins.inventory.api.InventoryResponseKey;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.value.SetArgs;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Fast-fail Redis lock on (tenant, warehouse, sku). PostgreSQL remains the
 * source of truth; a Redis timeout fails closed (ADR-S13-002 D2.2).
 */
@ApplicationScoped
public class InventoryLockService {

    @Inject
    RedisDataSource redis;

    @ConfigProperty(name = "inventory.lock.ttl-ms", defaultValue = "5000")
    long ttlMs;

    @ConfigProperty(name = "inventory.lock.wait-ms", defaultValue = "2000")
    long waitMs;

    public record LockHandle(String key, String token) {}

    public LockHandle acquire(UUID tenantId, UUID warehouseId, UUID skuId) {
        String key = "inv:" + tenantId + ":" + warehouseId + ":" + skuId;
        String token = UUID.randomUUID().toString();
        long deadline = System.currentTimeMillis() + Math.max(0, waitMs);
        while (true) {
            try {
                redis.value(String.class).set(key, token, new SetArgs().nx().px(ttlMs));
                if (token.equals(redis.value(String.class).get(key))) {
                    return new LockHandle(key, token);
                }
            } catch (RuntimeException e) {
                throw lockUnavailable(tenantId, warehouseId, skuId);
            }
            if (System.currentTimeMillis() >= deadline) {
                throw lockUnavailable(tenantId, warehouseId, skuId);
            }
            try {
                Thread.sleep(25);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw lockUnavailable(tenantId, warehouseId, skuId);
            }
        }
    }

    public void release(LockHandle handle) {
        if (handle == null) {
            return;
        }
        try {
            if (handle.token().equals(redis.value(String.class).get(handle.key()))) {
                redis.key().del(handle.key());
            }
        } catch (RuntimeException ignored) {
            // Lock TTL is bounded; never mask the business outcome on release.
        }
    }

    private ApiException lockUnavailable(UUID tenantId, UUID warehouseId, UUID skuId) {
        return new ApiException(503, InventoryErrorCode.INV_LOCK_UNAVAILABLE,
            "Stock lock could not be acquired", Map.of(
                InventoryResponseKey.TENANT_ID.getKey(), tenantId.toString(),
                InventoryResponseKey.WAREHOUSE_ID.getKey(), warehouseId.toString(),
                InventoryResponseKey.SKU_ID.getKey(), skuId.toString()));
    }
}
