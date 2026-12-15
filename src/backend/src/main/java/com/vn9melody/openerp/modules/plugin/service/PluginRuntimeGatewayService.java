package com.vn9melody.openerp.modules.plugin.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.context.SecurityContextService;
import com.vn9melody.openerp.core.context.UserSecurityContext;
import com.vn9melody.openerp.core.enums.TenantPluginStatus;
import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.model.TenantPlugin;
import com.vn9melody.openerp.modules.plugin.runtime.PluginInternalCommandPaths;
import com.vn9melody.openerp.modules.plugin.repository.TenantPluginRepository;
import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.propagation.TextMapSetter;
import io.quarkus.runtime.StartupEvent;
import io.smallrye.jwt.auth.principal.ParseException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.jboss.logging.Logger;

/**
 * Runtime gateway (TASK-340): proxies tenant requests to the plugin container
 * of an ACTIVE installation. Only internal network URLs are produced by the
 * deployer, so no user-supplied URL is ever dialed.
 */
@ApplicationScoped
public class PluginRuntimeGatewayService {

    private static final Logger LOG = Logger.getLogger(PluginRuntimeGatewayService.class);
    private static final int MAX_BODY_BYTES = 26 * 1024 * 1024;
    private static final TextMapSetter<HttpRequest.Builder> HTTP_REQUEST_SETTER =
            (builder, key, value) -> {
                if (builder != null && key != null && value != null) {
                    builder.header(key, value);
                }
            };

    @Inject
    TenantPluginRepository tenantPluginRepository;

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    SecurityContextService securityContextService;

    @ConfigProperty(name = "openerp.plugin.deployer.namespace", defaultValue = "default")
    String namespace;

    @ConfigProperty(name = "openerp.plugin.gateway.timeout-seconds", defaultValue = "30")
    int timeoutSeconds;

    /**
     * TTL of the dispatch-only token (DES-ARCH 0.12 §13.3 / §16.4.1 / S-33).
     * Strictly bounded between 30 and 60 seconds; fail-closed at startup and
     * mint time (never silently clamped).
     */
    @ConfigProperty(name = "openerp.cross-plugin-write.dispatch-token-ttl-seconds",
            defaultValue = "30")
    long dispatchTokenTtlSeconds;

    void onStart(@Observes StartupEvent event) {
        validateDispatchTokenTtl();
    }

    /** Fail-closed S-33 check: throws IllegalStateException outside [30, 60] seconds. */
    public long validateDispatchTokenTtl() {
        return validateDispatchTokenTtl(dispatchTokenTtlSeconds);
    }

    public static long validateDispatchTokenTtl(long ttlSeconds) {
        try {
            return JwtTokenService.validateDispatchTokenTtlSeconds(ttlSeconds);
        } catch (IllegalStateException e) {
            LOG.errorf("Cross-plugin dispatch token TTL configuration invalid (S-33 fail-closed): %s",
                    e.getMessage());
            throw e;
        }
    }

    @ConfigProperty(name = "openerp.platform.system-tenant-id",
            defaultValue = "00000000-0000-0000-0000-000000000001")
    String systemTenantId;

    /**
     * Package-private so transport tests can substitute a stub without opening
     * a real socket. Production always uses the configured JDK client.
     */
    HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    public record GatewayResponse(int status, String contentType, byte[] body, java.util.Map<String, String> headers) {
        public GatewayResponse(int status, String contentType, byte[] body) {
            this(status, contentType, body, java.util.Map.of());
        }
    }

    private record PluginTokenPrincipal(UUID tenantId, UUID userId, java.util.Set<String> permissions,
                                        java.util.Set<String> roles, String kioskDevice) {}

    public GatewayResponse forward(UUID tenantId, UUID userId, java.util.Set<String> permissions,
                                   java.util.Set<String> roles, java.util.Set<UUID> branchIds,
                                   String pluginKey, String pluginToken,
                                   String method, String path, String query, String contentType, byte[] body) {
        return forward(tenantId, userId, permissions, roles, java.util.Set.of(), branchIds,
                pluginKey, pluginToken, method, path, query, contentType, body);
    }

    public GatewayResponse forward(UUID tenantId, UUID userId, java.util.Set<String> permissions,
                                   java.util.Set<String> roles, java.util.Set<UUID> roleIds,
                                   java.util.Set<UUID> branchIds,
                                   String pluginKey, String pluginToken,
                                   String method, String path, String query, String contentType, byte[] body) {
        // Defense in depth for HANDOFF-S21-026 M-10: the resource checks before
        // touching the request, and the service refuses to forward the
        // dispatch-only path from the public entry point as well.
        if (PluginInternalCommandPaths.isForbidden(pluginKey, path)) {
            throw new ApiException(403, PluginErrorCode.PLUGIN_RUNTIME_PATH_FORBIDDEN,
                    "The internal command path is dispatch-only");
        }
        String kioskDevice = null;
        if (pluginToken != null && !pluginToken.isBlank()) {
            PluginTokenPrincipal principal = verifyPluginToken(pluginToken, pluginKey);
            tenantId = principal.tenantId();
            userId = principal.userId();
            permissions = principal.permissions();
            roles = principal.roles();
            kioskDevice = principal.kioskDevice();
            try {
                UserSecurityContext context = securityContextService.getContext(tenantId, userId);
                roleIds = context.roleIds();
                branchIds = context.effectiveBranchIds();
            } catch (Exception e) {
                roleIds = java.util.Set.of();
                branchIds = java.util.Set.of();
            }
        }
        if (kioskDevice != null) {
            String normalized = normalizePath(path);
            boolean deviceScoped = normalized.contains("/kiosks/" + kioskDevice + "/");
            boolean staticAsset = !normalized.startsWith("/api/")
                    && normalized.lastIndexOf('.') > normalized.lastIndexOf('/');
            if (normalized.contains("..") || (!deviceScoped && !staticAsset)) {
                throw new ApiException(403, PluginErrorCode.PLUGIN_RUNTIME_TOKEN_INVALID,
                        "Kiosk token is scoped to device " + kioskDevice);
            }
        }
        TenantPlugin ledger = tenantPluginRepository.findByTenantAndKey(tenantId, pluginKey)
                .orElseThrow(() -> new ApiException(403, PluginErrorCode.PLUGIN_DISABLED_FOR_TENANT,
                        "Plugin is not enabled for this tenant"));
        if (ledger.status != TenantPluginStatus.ACTIVE) {
            throw new ApiException(403, PluginErrorCode.PLUGIN_DISABLED_FOR_TENANT,
                    "Plugin is not active for this tenant");
        }
        if (body != null && body.length > MAX_BODY_BYTES) {
            throw new ApiException(413, PluginErrorCode.PLUGIN_RUNTIME_REQUEST_TOO_LARGE,
                    "Request body exceeds the gateway limit");
        }
        String target = baseUrl(ledger) + normalizePath(path)
                + (query == null || query.isBlank() ? "" : "?" + query);
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(target))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("X-Tenant-Id", tenantId.toString())
                .header("X-User-Id", userId == null ? "" : userId.toString())
                .header("X-User-Permissions", String.join(",", permissions))
                .header("X-User-Roles", String.join(",", roles))
                .header("X-User-Role-Ids", roleIds == null ? "" : roleIds.stream()
                        .map(UUID::toString).sorted().collect(java.util.stream.Collectors.joining(",")))
                .header("X-User-Branch-Ids", branchIds == null ? "" : branchIds.stream()
                        .map(UUID::toString).sorted().collect(java.util.stream.Collectors.joining(",")))
                .header("X-Plugin-Key", pluginKey)
                .header("X-Plugin-Service-Token", jwtTokenService.generatePluginServiceToken(
                        tenantId, pluginKey,
                        tenantId.toString().equals(systemTenantId) ? "SYSTEM" : "TENANT",
                        Duration.ofMinutes(5)));
        if (contentType != null && !contentType.isBlank()) {
            builder.header("Content-Type", contentType);
        }
        builder.method(method, body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofByteArray(body));
        // Continue the caller's W3C trace across the runtime hop (AC-S19-31):
        // the current context is the Core HTTP server span, so injecting here
        // makes the plugin HTTP server span its child instead of a new root.
        GlobalOpenTelemetry.get().getPropagators().getTextMapPropagator()
                .inject(Context.current(), builder, HTTP_REQUEST_SETTER);
        try {
            HttpResponse<byte[]> response = httpClient.send(builder.build(),
                    HttpResponse.BodyHandlers.ofByteArray());
            String responseType = response.headers().firstValue("Content-Type").orElse(null);
            java.util.Map<String, String> forwardedHeaders = new java.util.LinkedHashMap<>();
            for (String headerName : java.util.List.of(
                    "Content-Disposition", "X-Content-Type-Options", "ETag", "X-Document-Version")) {
                response.headers().firstValue(headerName)
                        .filter(v -> !v.isBlank())
                        .ifPresent(v -> forwardedHeaders.put(headerName, v));
            }
            return new GatewayResponse(response.statusCode(), responseType, response.body(),
                    java.util.Collections.unmodifiableMap(forwardedHeaders));
        } catch (IOException e) {
            LOG.warnf("Plugin runtime unreachable for %s/%s: %s", tenantId, pluginKey, e.getMessage());
            throw new ApiException(503, PluginErrorCode.PLUGIN_RUNTIME_UNAVAILABLE,
                    "Plugin runtime is unavailable");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(503, PluginErrorCode.PLUGIN_RUNTIME_UNAVAILABLE,
                    "Plugin runtime request interrupted");
        }
    }

    // TASK-641: the dispatch-only HTTP data channel (the old method minted an
    // aud=plugin-dispatch token and POSTed to the retired internal entity-write
    // path) is removed with the REST data plane.
    // Cross-plugin write dispatch now goes through the typed gRPC contract in
    // CrossPluginWriteTargetDispatcher (tenant/target/event from verified
    // metadata, never from a self-declared header); GATEWAY rollback uses gRPC,
    // not REST. The remaining forward() path is the A5 browser-to-UI reverse
    // proxy only, and PluginInternalCommandPaths.isForbidden still rejects the
    // retired internal command path before auth as defense in depth.

    private PluginTokenPrincipal verifyPluginToken(String token, String pluginKey) {
        try {
            JsonWebToken jwt = jwtTokenService.parseToken(token);
            String type = jwt.getClaim("type");
            String claimKey = jwt.getClaim("plugin_key");
            String tenantId = jwt.getClaim("tenant_id");
            if (!JwtTokenService.TYPE_PLUGIN_RUNTIME.equals(type) || claimKey == null
                    || !claimKey.equals(pluginKey) || tenantId == null) {
                throw new ApiException(401, PluginErrorCode.PLUGIN_RUNTIME_TOKEN_INVALID,
                        "Plugin runtime token does not match this plugin");
            }
            String subject = jwt.getSubject();
            UUID userId = subject == null || subject.isBlank() ? null : UUID.fromString(subject);
            String kioskDevice = jwt.getClaim("kiosk_device");
            return new PluginTokenPrincipal(UUID.fromString(tenantId), userId,
                    stringSet(jwt.getClaim("permissions")), stringSet(jwt.getClaim("roles")),
                    kioskDevice == null || kioskDevice.isBlank() ? null : kioskDevice);
        } catch (ParseException e) {
            throw new ApiException(401, PluginErrorCode.PLUGIN_RUNTIME_TOKEN_INVALID,
                    "Plugin runtime token is expired or invalid");
        }
    }

    @SuppressWarnings("unchecked")
    private java.util.Set<String> stringSet(Object claim) {
        if (claim instanceof jakarta.json.JsonString json) {
            return java.util.Set.of(json.getString());
        }
        if (claim instanceof java.util.Collection<?> values) {
            return values.stream()
                    .map(value -> value instanceof jakarta.json.JsonString json
                            ? json.getString() : String.valueOf(value))
                    .map(String::trim)
                    .filter(item -> !item.isEmpty())
                    .collect(java.util.stream.Collectors.toUnmodifiableSet());
        }
        if (claim instanceof String text && !text.isBlank()) {
            return java.util.Arrays.stream(text.split(","))
                    .map(String::trim)
                    .filter(item -> !item.isEmpty())
                    .collect(java.util.stream.Collectors.toUnmodifiableSet());
        }
        return java.util.Set.of();
    }

    public String baseUrl(TenantPlugin ledger) {
        JsonNode ref = ledger.deployRef;
        if (ref == null || ref.isMissingNode() || ref.path("deployment").asText("").isBlank()) {
            throw new ApiException(503, PluginErrorCode.PLUGIN_RUNTIME_UNAVAILABLE,
                    "Plugin runtime has no deployment reference");
        }
        String runtime = ref.path("runtime").asText("docker");
        String service = ref.path("service").asText(ref.path("deployment").asText());
        if ("docker".equalsIgnoreCase(runtime)) {
            return "http://" + service + ":8080";
        }
        if ("kubernetes".equalsIgnoreCase(runtime)) {
            return "http://" + service + "." + namespace + ".svc.cluster.local:8080";
        }
        throw new ApiException(503, PluginErrorCode.PLUGIN_RUNTIME_UNAVAILABLE,
                "Runtime '" + runtime + "' cannot be proxied");
    }

    private String normalizePath(String path) {
        if (path == null || path.isBlank()) {
            return "/";
        }
        return path.startsWith("/") ? path : "/" + path;
    }
}
