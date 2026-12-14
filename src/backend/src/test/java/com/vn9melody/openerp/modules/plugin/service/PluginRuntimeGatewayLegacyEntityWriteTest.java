package com.vn9melody.openerp.modules.plugin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.enums.TenantPluginStatus;
import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.modules.plugin.model.TenantPlugin;
import com.vn9melody.openerp.modules.plugin.repository.TenantPluginRepository;
import com.vn9melody.openerp.modules.plugin.runtime.PluginInternalCommandPaths;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * D-21 / T21-08 regression: the legacy entity-write proxy is a Core-owned
 * dispatch to the plugin-scoped path {@code /api/v1/{pluginId}/internal/entity-write}.
 * The public runtime gateway rejects that path shape as dispatch-only, so the
 * dedicated {@link PluginRuntimeGatewayService#forwardLegacyEntityWrite} must
 * build it directly and must not inherit the public path gate.
 *
 * <p>The HTTP transport and the tenant ledger are stubbed; no database is
 * involved because the subject under test is URL/header construction and the
 * path gate, not persistence.</p>
 */
class PluginRuntimeGatewayLegacyEntityWriteTest {

    private static final String TARGET_PLUGIN = "employee";

    private final ObjectMapper objectMapper = new ObjectMapper();

    private PluginRuntimeGatewayService gateway;
    private TenantPluginRepository repository;
    private JwtTokenService jwtTokenService;
    private HttpClient httpClient;
    private HttpResponse<byte[]> response;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() throws Exception {
        gateway = new PluginRuntimeGatewayService();
        repository = mock(TenantPluginRepository.class);
        jwtTokenService = mock(JwtTokenService.class);
        httpClient = mock(HttpClient.class);
        response = mock(HttpResponse.class);
        HttpHeaders responseHeaders = HttpHeaders.of(java.util.Map.of(), (key, value) -> true);
        when(response.headers()).thenReturn(responseHeaders);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("{\"success\":true}"
                .getBytes(StandardCharsets.UTF_8));

        TenantPlugin ledger = new TenantPlugin();
        ledger.tenantId = UUID.randomUUID();
        ledger.pluginKey = TARGET_PLUGIN;
        ledger.status = TenantPluginStatus.ACTIVE;
        ledger.deployRef = objectMapper.readTree(
                "{\"runtime\":\"docker\",\"deployment\":\"employee-svc\",\"service\":\"employee-svc\"}");
        when(repository.findByTenantAndKey(ledger.tenantId, TARGET_PLUGIN))
                .thenReturn(Optional.of(ledger));
        when(jwtTokenService.generatePluginServiceToken(any(), eq(TARGET_PLUGIN), eq("TENANT"),
                eq(Duration.ofMinutes(5)))).thenReturn("legacy-service-token");

        gateway.tenantPluginRepository = repository;
        gateway.jwtTokenService = jwtTokenService;
        gateway.httpClient = httpClient;
        gateway.timeoutSeconds = 5;
    }

    @Test
    @DisplayName("forwards to the plugin-scoped legacy path with a Core service token and no user headers")
    void forwardsToPluginScopedPathBypassingThePublicGate() throws Exception {
        UUID tenantId = UUID.randomUUID();
        TenantPlugin ledger = new TenantPlugin();
        ledger.tenantId = tenantId;
        ledger.pluginKey = TARGET_PLUGIN;
        ledger.status = TenantPluginStatus.ACTIVE;
        ledger.deployRef = objectMapper.readTree(
                "{\"runtime\":\"docker\",\"deployment\":\"employee-svc\",\"service\":\"employee-svc\"}");
        when(repository.findByTenantAndKey(tenantId, TARGET_PLUGIN))
                .thenReturn(Optional.of(ledger));

        AtomicReference<HttpRequest> captured = new AtomicReference<>();
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenAnswer(invocation -> {
                    captured.set(invocation.getArgument(0));
                    return response;
                });

        PluginRuntimeGatewayService.GatewayResponse result =
                gateway.forwardLegacyEntityWrite(tenantId, TARGET_PLUGIN,
                        "{\"entity_name\":\"Employee\"}".getBytes(StandardCharsets.UTF_8));

        assertEquals(200, result.status());
        HttpRequest request = captured.get();
        assertEquals("POST", request.method());
        assertEquals("http://employee-svc:8080/api/v1/employee/internal/entity-write",
                request.uri().toString());
        assertEquals(tenantId.toString(),
                request.headers().firstValue("X-Tenant-Id").orElse(null));
        assertEquals("legacy-service-token",
                request.headers().firstValue("X-Plugin-Service-Token").orElse(null));
        assertEquals(TARGET_PLUGIN,
                request.headers().firstValue("X-Plugin-Key").orElse(null));
        assertEquals("application/json",
                request.headers().firstValue("Content-Type").orElse(null));
        assertTrue(request.headers().firstValue("X-User-Id").isEmpty(),
                "the legacy proxy must not forward a user identity");
        assertTrue(request.headers().firstValue("Authorization").isEmpty(),
                "the legacy proxy must not forward user credentials");
        // The public forward() path is still blocked for this shape; the
        // dedicated dispatch is the only caller allowed to reach it.
        assertTrue(PluginInternalCommandPaths
                        .isForbidden(TARGET_PLUGIN, "/api/v1/employee/internal/entity-write"),
                "the public gate must keep rejecting internal/entity-write");
        verify(jwtTokenService).generatePluginServiceToken(tenantId, TARGET_PLUGIN, "TENANT",
                Duration.ofMinutes(5));
    }

    @Test
    @DisplayName("rejects a tenant plugin that is not ACTIVE without dialing the target")
    void inactiveLedgerIsRejected() throws Exception {
        UUID tenantId = UUID.randomUUID();
        TenantPlugin ledger = new TenantPlugin();
        ledger.tenantId = tenantId;
        ledger.pluginKey = TARGET_PLUGIN;
        ledger.status = TenantPluginStatus.INACTIVE;
        ledger.deployRef = objectMapper.readTree(
                "{\"runtime\":\"docker\",\"deployment\":\"employee-svc\",\"service\":\"employee-svc\"}");
        when(repository.findByTenantAndKey(tenantId, TARGET_PLUGIN))
                .thenReturn(Optional.of(ledger));

        ApiException error = assertThrows(ApiException.class, () ->
                gateway.forwardLegacyEntityWrite(tenantId, TARGET_PLUGIN, new byte[] {1}));

        assertEquals(403, error.getStatusCode());
    }

    @Test
    @DisplayName("rejects an invalid plugin key before reading the ledger")
    void invalidPluginKeyIsRejected() {
        ApiException error = assertThrows(ApiException.class, () ->
                gateway.forwardLegacyEntityWrite(UUID.randomUUID(), "../etc", new byte[] {1}));

        assertEquals(400, error.getStatusCode());
    }
}
