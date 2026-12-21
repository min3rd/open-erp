package com.vn9melody.openerp.plugins.inventory.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugins.inventory.dto.InventoryResponseDtos.BulkLocationResultDto;
import io.quarkus.redis.datasource.RedisDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Rework 5 / DES-API-S13-004 §4.2 — Redis idempotency store for the bulk location
 * grid endpoint. Best-effort only: Redis failures/missing keys never create
 * duplicates because the DB unique constraints remain the source of truth.
 */
@ApplicationScoped
public class InventoryLocationGridIdempotency {

    private static final String KEY_PREFIX = "inv:bulk-loc:";

    @Inject RedisDataSource redis;
    @Inject ObjectMapper objectMapper;

    @ConfigProperty(name = "inventory.bulk-location.idempotency-ttl-seconds", defaultValue = "86400")
    long ttlSeconds;

    public record StoredResult(String requestHash, BulkLocationResultDto response) {}

    public record Lookup(boolean found, String requestHash, BulkLocationResultDto response) {}

    public Lookup find(UUID tenantId, UUID warehouseId, String idempotencyKey) {
        try {
            String json = redis.value(String.class).get(redisKey(tenantId, warehouseId, idempotencyKey));
            if (json == null) {
                return new Lookup(false, null, null);
            }
            StoredResult stored = objectMapper.readValue(json, StoredResult.class);
            if (stored == null) {
                return new Lookup(false, null, null);
            }
            return new Lookup(true, stored.requestHash(), stored.response());
        } catch (RuntimeException | JsonProcessingException e) {
            return new Lookup(false, null, null);
        }
    }

    public void store(UUID tenantId, UUID warehouseId, String idempotencyKey, String requestHash,
                      BulkLocationResultDto response) {
        try {
            StoredResult stored = new StoredResult(requestHash, response);
            String json = objectMapper.writeValueAsString(stored);
            long ttl = Math.max(1L, ttlSeconds);
            redis.value(String.class).setex(redisKey(tenantId, warehouseId, idempotencyKey), ttl, json);
        } catch (RuntimeException | JsonProcessingException ignored) {
            // Best-effort cache; DB unique constraints still reject duplicate retries.
        }
    }

    private static String redisKey(UUID tenantId, UUID warehouseId, String idempotencyKey) {
        return KEY_PREFIX + tenantId + ":" + warehouseId + ":" + idempotencyKey;
    }
}
