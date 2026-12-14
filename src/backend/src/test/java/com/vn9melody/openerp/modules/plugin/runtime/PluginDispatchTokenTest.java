package com.vn9melody.openerp.modules.plugin.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.security.JwtTokenService;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.time.Duration;
import java.util.UUID;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** HANDOFF-S21-026 M-10/S-33: Core minting and claims of the dispatch token. */
@QuarkusTest
class PluginDispatchTokenTest {

    @Inject
    JwtTokenService jwtTokenService;

    @Test
    @DisplayName("dispatch token carries the dispatch audience, scope and event binding")
    void dispatchTokenClaims() throws Exception {
        UUID tenantId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        String token = jwtTokenService.generatePluginDispatchToken(tenantId, "employee", eventId,
                Duration.ofSeconds(45));

        JsonWebToken jwt = jwtTokenService.parseToken(token);
        assertEquals("PLUGIN_SERVICE", jwt.getClaim("type"));
        assertEquals("core:cross-plugin-dispatcher", jwt.getSubject());
        assertEquals(tenantId.toString(), jwt.getClaim("tenant_id"));
        assertEquals("employee", jwt.getClaim("plugin_key"));
        assertTrue(jwt.getAudience().contains(JwtTokenService.AUD_PLUGIN_DISPATCH),
                "audience must be plugin-dispatch, was " + jwt.getAudience());
        assertEquals(JwtTokenService.DISPATCH_SCOPE_CROSS_PLUGIN_WRITE,
                jwt.getClaim("dispatch_scope"));
        assertEquals(eventId.toString(), jwt.getClaim("event_id"));
        long ttl = jwt.getExpirationTime() - (System.currentTimeMillis() / 1000);
        assertTrue(ttl > 0 && ttl <= 60, "dispatch token TTL must be <= 60s, was " + ttl);
    }

    @Test
    @DisplayName("S-33: TTL outside [30, 60] seconds is rejected fail-closed by token service and gateway")
    void ttlOutsideBoundsRejectedFailClosed() throws Exception {
        // Boundary values 30s and 60s are accepted.
        String minToken = jwtTokenService.generatePluginDispatchToken(UUID.randomUUID(), "employee",
                UUID.randomUUID(), Duration.ofSeconds(30));
        assertEquals("PLUGIN_SERVICE", jwtTokenService.parseToken(minToken).getClaim("type"));
        String maxToken = jwtTokenService.generatePluginDispatchToken(UUID.randomUUID(), "employee",
                UUID.randomUUID(), Duration.ofSeconds(60));
        assertEquals("PLUGIN_SERVICE", jwtTokenService.parseToken(maxToken).getClaim("type"));
        assertEquals(30L, com.vn9melody.openerp.modules.plugin.service.PluginRuntimeGatewayService
                .validateDispatchTokenTtl(30L));
        assertEquals(60L, com.vn9melody.openerp.modules.plugin.service.PluginRuntimeGatewayService
                .validateDispatchTokenTtl(60L));

        // Values below 30s or above 60s must fail closed (never warn-clamp).
        assertThrows(IllegalArgumentException.class, () ->
                jwtTokenService.generatePluginDispatchToken(UUID.randomUUID(), "employee",
                        UUID.randomUUID(), Duration.ofSeconds(29)));
        assertThrows(IllegalArgumentException.class, () ->
                jwtTokenService.generatePluginDispatchToken(UUID.randomUUID(), "employee",
                        UUID.randomUUID(), Duration.ofSeconds(61)));
        assertThrows(IllegalArgumentException.class, () ->
                jwtTokenService.generatePluginDispatchToken(UUID.randomUUID(), "employee",
                        UUID.randomUUID(), Duration.ZERO));
        assertThrows(IllegalStateException.class, () ->
                com.vn9melody.openerp.modules.plugin.service.PluginRuntimeGatewayService
                        .validateDispatchTokenTtl(29L));
        assertThrows(IllegalStateException.class, () ->
                com.vn9melody.openerp.modules.plugin.service.PluginRuntimeGatewayService
                        .validateDispatchTokenTtl(61L));
        assertThrows(IllegalStateException.class, () ->
                com.vn9melody.openerp.modules.plugin.service.PluginRuntimeGatewayService
                        .validateDispatchTokenTtl(0L));
    }
}
