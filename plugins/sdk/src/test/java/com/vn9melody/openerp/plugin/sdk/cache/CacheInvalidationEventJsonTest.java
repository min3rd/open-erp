package com.vn9melody.openerp.plugin.sdk.cache;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

/** Parses the exact snake_case payload published by Core/Gateway. */
class CacheInvalidationEventJsonTest {

    @Test
    void parsesSnakeCasePayloadAndKeepsTenant() throws Exception {
        String payload = """
                {"tenant_id":"11111111-1111-1111-1111-111111111111",
                 "namespace":"plugin:catalog","key":"items","version":"1.0.0",
                 "idempotency_key":"idem-1","occurred_at":"2026-12-06T00:00:00Z"}
                """;

        CacheInvalidationEvent event = new ObjectMapper()
                .readValue(payload, CacheInvalidationEvent.class);

        assertTrue(event.valid());
        assertEquals("11111111-1111-1111-1111-111111111111", event.tenantId());
        assertEquals("plugin:catalog", event.namespace());
        assertEquals("items", event.key());
        assertEquals("1.0.0", event.version());
        assertEquals("idem-1", event.idempotencyKey());
    }
}
