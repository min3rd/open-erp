package com.vn9melody.openerp.plugins.form.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.ContextNotActiveException;
import jakarta.inject.Inject;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * TASK-621 / DES-ARCH-S21-001 0.9 section 16.3: producer client for the Core
 * cross-plugin write command plane.
 *
 * <p>Only the request-scoped {@code PLUGIN_SERVICE} JWT minted by the Core
 * runtime gateway is sent. The plugin never sends the legacy fanout token or
 * self-declared tenant/plugin headers (BUG-326). The client never logs record
 * payloads, tokens or answers.</p>
 */
@ApplicationScoped
public class FormEntityWriteClient {

    private static final Logger LOG = Logger.getLogger(FormEntityWriteClient.class);

    static final String ENQUEUE_PATH = "/api/v1/internal/cross-plugin-writes";
    static final String STATUS_PATH = "/api/v1/internal/cross-plugin-writes/status";

    @Inject
    ObjectMapper objectMapper;

    @Inject
    TenantContext tenantContext;

    @ConfigProperty(name = "plugin.core.internal-url", defaultValue = "http://backend-dev:8080")
    String coreInternalUrl;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    /** Result of one enqueue attempt; {@code retryable} rows stay PENDING. */
    public record EnqueueResult(boolean accepted, String eventId, String errorCode,
                                boolean retryable) {
        static EnqueueResult accepted(String eventId) {
            return new EnqueueResult(true, eventId, null, false);
        }

        static EnqueueResult terminal(String errorCode) {
            return new EnqueueResult(false, null, errorCode, false);
        }

        static EnqueueResult pending(String errorCode) {
            return new EnqueueResult(false, null, errorCode, true);
        }
    }

    /** One settlement status item returned by the Core status API. */
    public record StatusItem(String idempotencyKey, String status, String errorCode,
                             String aggregateId) {
    }

    /** Status lookup result; {@code available=false} means "keep PENDING". */
    public record StatusResult(boolean available, Map<String, StatusItem> items) {
        static StatusResult unavailable() {
            return new StatusResult(false, Map.of());
        }
    }

    private record HttpResult(int status, JsonNode body, boolean transportFailure) {
        boolean success() {
            return !transportFailure && status >= 200 && status < 300;
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    private record EnqueueRequest(String targetPlugin, String targetEntity,
                                  Map<String, Object> record, String idempotencyKey) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    private record StatusRequest(List<String> idempotencyKeys) {
    }

    public EnqueueResult enqueue(String targetPlugin, String targetEntity,
                                 Map<String, Object> record, String idempotencyKey) {
        String token = currentServiceToken();
        if (token == null || token.isBlank()) {
            return EnqueueResult.terminal("UNAUTHORIZED");
        }
        EnqueueRequest body = new EnqueueRequest(targetPlugin, targetEntity,
                record == null ? Map.of() : record, idempotencyKey);
        HttpResult result = postJson(ENQUEUE_PATH, body, token);
        if (!result.transportFailure() && result.status() == 401) {
            // The request-scoped token may have expired between the gateway mint
            // and this call; one retry is allowed, never an unbounded loop.
            result = postJson(ENQUEUE_PATH, body, token);
        }
        return interpretEnqueue(result, targetPlugin, targetEntity);
    }

    public StatusResult status(List<String> idempotencyKeys) {
        if (idempotencyKeys == null || idempotencyKeys.isEmpty()) {
            return new StatusResult(true, Map.of());
        }
        String token = currentServiceToken();
        if (token == null || token.isBlank()) {
            return StatusResult.unavailable();
        }
        StatusRequest body = new StatusRequest(idempotencyKeys);
        HttpResult result = postJson(STATUS_PATH, body, token);
        if (!result.success()) {
            LOG.warnf("Cross-plugin status read failed status=%s transport=%s",
                    result.transportFailure() ? "-" : result.status(),
                    result.transportFailure());
            return StatusResult.unavailable();
        }
        JsonNode items = result.body() == null ? null : result.body().path("data").path("items");
        if (items == null || !items.isArray()) {
            LOG.warn("Cross-plugin status response has no data.items");
            return StatusResult.unavailable();
        }
        Map<String, StatusItem> byKey = new LinkedHashMap<>();
        for (JsonNode item : items) {
            String key = item.path("idempotency_key").asText(null);
            if (key == null || key.isBlank()) {
                continue;
            }
            byKey.put(key, new StatusItem(
                    key,
                    item.path("status").asText("PENDING"),
                    item.path("error_code").isNull() ? null : item.path("error_code").asText(null),
                    item.path("aggregate_id").isNull() ? null : item.path("aggregate_id").asText(null)));
        }
        return new StatusResult(true, byKey);
    }

    private EnqueueResult interpretEnqueue(HttpResult result, String targetPlugin,
                                           String targetEntity) {
        if (result.success()) {
            String eventId = result.body() == null ? null
                    : result.body().path("data").path("event_id").asText(null);
            return EnqueueResult.accepted(eventId);
        }
        if (result.transportFailure() || result.status() == 408 || result.status() == 429
                || result.status() >= 500) {
            LOG.warnf("Cross-plugin enqueue transient failure target=%s.%s status=%s transport=%s",
                    targetPlugin, targetEntity,
                    result.transportFailure() ? "-" : result.status(),
                    result.transportFailure());
            return EnqueueResult.pending("CROSS_PLUGIN_WRITE_ENQUEUE_RETRY");
        }
        String code = errorCode(result.body());
        if (result.status() == 401) {
            code = "UNAUTHORIZED";
        }
        if (code == null || code.isBlank()) {
            code = "CROSS_PLUGIN_WRITE_ENQUEUE_FAILED";
        }
        LOG.warnf("Cross-plugin enqueue rejected target=%s.%s status=%s code=%s",
                targetPlugin, targetEntity, result.status(), code);
        return EnqueueResult.terminal(code);
    }

    private String errorCode(JsonNode body) {
        if (body == null) {
            return null;
        }
        String code = body.path("code").asText(null);
        return code == null || code.isBlank() ? null : code;
    }

    private HttpResult postJson(String path, Object body, String token) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(coreInternalUrl + path))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .header("X-Plugin-Service-Token", token)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(
                            objectMapper.writeValueAsBytes(body)))
                    .build();
            HttpResponse<byte[]> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofByteArray());
            JsonNode parsed = null;
            if (response.body() != null && response.body().length > 0) {
                try {
                    parsed = objectMapper.readTree(response.body());
                } catch (Exception ignored) {
                    // Non-JSON error bodies are mapped by HTTP status only.
                }
            }
            return new HttpResult(response.statusCode(), parsed, false);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new HttpResult(0, null, true);
        } catch (Exception e) {
            return new HttpResult(0, null, true);
        }
    }

    private String currentServiceToken() {
        try {
            return tenantContext.serviceToken();
        } catch (ContextNotActiveException e) {
            return null;
        }
    }
}
