package com.vn9melody.openerp.plugin.sdk.data;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.ContextNotActiveException;
import jakarta.inject.Inject;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import org.jboss.logging.Logger;

/**
 * HTTP adapter for the Core internal plugin DB control plane
 * (DES-API-S21-001 section 4). Secrets are never logged: only the plugin key,
 * HTTP status and normalized error code are emitted.
 */
@ApplicationScoped
public class HttpPluginDbCredentialProvider implements PluginDbCredentialProvider {

    private static final Logger LOG = Logger.getLogger(HttpPluginDbCredentialProvider.class);
    private static final Pattern PLUGIN_KEY = Pattern.compile("[a-z0-9_-]{1,100}");
    private static final String CONNECTIONS_PATH = "/api/v1/internal/plugin-db/";

    private final PluginDataSettings settings;
    private final TenantContext tenantContext;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Inject
    public HttpPluginDbCredentialProvider(PluginDataSettings settings, TenantContext tenantContext) {
        this(settings, tenantContext, new ObjectMapper().findAndRegisterModules());
    }

    public HttpPluginDbCredentialProvider(PluginDataSettings settings) {
        this(settings, null, new ObjectMapper().findAndRegisterModules());
    }

    public HttpPluginDbCredentialProvider(PluginDataSettings settings, TenantContext tenantContext,
                                          ObjectMapper objectMapper) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.tenantContext = tenantContext;
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(Math.max(250, settings.requestTimeoutMs())))
                .build();
    }

    @Override
    public PluginDbConnectionDescriptor issue(UUID tenantId, String pluginKey, PluginDbCredentialPurpose purpose) {
        String key = requirePluginKey(pluginKey);
        String body = writeJson(Map.of(
                PluginDataJson.CONTRACT_VERSION, settings.contractVersion(),
                PluginDataJson.PURPOSE, (purpose == null ? PluginDbCredentialPurpose.READ_WRITE : purpose).name()));
        HttpRequest request = requestBuilder(connectionsUri(key))
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = send(request, key);
        JsonNode root = parseBody(response, key);
        requireSuccess(root, response.statusCode(), key);
        JsonNode data = root.get(PluginDataJson.DATA);
        if (data == null || data.isNull()) {
            throw new ApiException(502, PluginDbErrorCode.PLUGIN_DB_INVALID_RESPONSE,
                    "Connection descriptor is missing", Map.of(PluginDataJson.PLUGIN_KEY, key));
        }
        try {
            return objectMapper.treeToValue(data, PluginDbConnectionDescriptor.class);
        } catch (IOException e) {
            throw new ApiException(502, PluginDbErrorCode.PLUGIN_DB_INVALID_RESPONSE,
                    "Connection descriptor is invalid", Map.of(PluginDataJson.PLUGIN_KEY, key));
        }
    }

    @Override
    public void revoke(UUID tenantId, String pluginKey, UUID credentialId, String reason) {
        String key = requirePluginKey(pluginKey);
        Objects.requireNonNull(credentialId, "credentialId");
        String body = writeJson(Map.of("reason", reason == null ? "PLUGIN_REQUEST" : reason));
        HttpRequest request = requestBuilder(revokeUri(key, credentialId))
                .method("DELETE", HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = send(request, key);
        JsonNode root = parseBody(response, key);
        requireSuccess(root, response.statusCode(), key);
    }

    private HttpRequest.Builder requestBuilder(URI uri) {
        String token = serviceToken();
        if (token == null || token.isBlank()) {
            throw new ApiException(401, PluginDbErrorCode.PLUGIN_DB_SERVICE_TOKEN_REQUIRED,
                    "Plugin DB service token is required", Map.of());
        }
        return HttpRequest.newBuilder(uri)
                .timeout(Duration.ofMillis(Math.max(250, settings.requestTimeoutMs())))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("X-Plugin-DB-Contract", settings.contractVersion());
    }

    private HttpResponse<String> send(HttpRequest request, String pluginKey) {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin DB control-plane request was interrupted",
                    Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
        } catch (IOException e) {
            LOG.warnf("Plugin DB control-plane request failed plugin=%s", pluginKey);
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin DB control plane is unavailable",
                    Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
        }
    }

    private JsonNode parseBody(HttpResponse<String> response, String pluginKey) {
        try {
            return objectMapper.readTree(response.body());
        } catch (IOException e) {
            int status = response.statusCode();
            String code = status >= 500
                    ? PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE
                    : PluginDbErrorCode.PLUGIN_DB_INVALID_RESPONSE;
            throw new ApiException(status >= 400 ? status : 502, code,
                    "Plugin DB control plane returned an invalid response",
                    Map.of(PluginDataJson.PLUGIN_KEY, pluginKey));
        }
    }

    private void requireSuccess(JsonNode root, int status, String pluginKey) {
        if (root.path(PluginDataJson.SUCCESS).asBoolean(false)) {
            return;
        }
        String code = root.path(PluginDataJson.CODE).asText(PluginDbErrorCode.PLUGIN_DB_REQUEST_INVALID);
        String message = root.path(PluginDataJson.MESSAGE).asText("Plugin DB request failed");
        Map<String, Object> params = Map.of(PluginDataJson.PLUGIN_KEY, pluginKey);
        JsonNode remoteParams = root.get(PluginDataJson.PARAMS);
        if (remoteParams != null && remoteParams.isObject()) {
            params = objectMapper.convertValue(remoteParams, new TypeReference<Map<String, Object>>() {});
            if (!params.isEmpty() && !params.containsKey(PluginDataJson.PLUGIN_KEY)) {
                params = new java.util.LinkedHashMap<>(params);
                params.put(PluginDataJson.PLUGIN_KEY, pluginKey);
            }
        }
        int httpStatus = status >= 400 && status <= 599 ? status : 502;
        throw new ApiException(httpStatus, code, message, params);
    }

    private String serviceToken() {
        if (tenantContext != null) {
            try {
                String token = tenantContext.serviceToken();
                if (token != null && !token.isBlank()
                        && !PluginDataTokenSelector.isDispatchToken(token)) {
                    return token;
                }
            } catch (ContextNotActiveException ignored) {
                // Background jobs fall back to the configured service token.
            }
        }
        return settings.serviceToken();
    }

    private String requirePluginKey(String pluginKey) {
        if (pluginKey == null || !PLUGIN_KEY.matcher(pluginKey).matches()) {
            throw new ApiException(400, PluginDbErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Plugin key is invalid", Map.of(PluginDataJson.PLUGIN_KEY, String.valueOf(pluginKey)));
        }
        return pluginKey;
    }

    private URI connectionsUri(String pluginKey) {
        return uri(CONNECTIONS_PATH + pluginKey + "/connections");
    }

    private URI revokeUri(String pluginKey, UUID credentialId) {
        return uri(CONNECTIONS_PATH + pluginKey + "/connections/" + credentialId);
    }

    private URI uri(String path) {
        String base = settings.controlUrl();
        if (base == null || base.isBlank()) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin DB control URL is not configured", Map.of());
        }
        base = base.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        URI uri = URI.create(base + path);
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            throw new ApiException(503, PluginDbErrorCode.PLUGIN_DB_CONNECTION_UNAVAILABLE,
                    "Plugin DB control URL is invalid", Map.of());
        }
        return uri;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (IOException e) {
            throw new ApiException(500, PluginDbErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "Cannot encode plugin DB request", Map.of());
        }
    }

    @PreDestroy
    void close() {
        // java.net.http.HttpClient has no close(); the bean is bound to the
        // application lifecycle so no connection state outlives it.
    }
}
