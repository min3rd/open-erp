package com.vn9melody.openerp.modules.eventhub.resource;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiResponse;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteCode;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteService;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteStatusItem;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteStatusResult;
import com.vn9melody.openerp.modules.eventhub.crossplugin.CrossPluginWriteStatusService;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import java.util.UUID;
import org.eclipse.microprofile.jwt.JsonWebToken;

/**
 * Internal command endpoint for asynchronous cross-plugin writes (TASK-610).
 *
 * <p>This is a control-plane enqueue endpoint: it writes an outbox event and
 * never calls the target plugin over REST. The only accepted caller identity is
 * a {@code PLUGIN_SERVICE} JWT in {@code X-Plugin-Service-Token}; the tenant and
 * source plugin always come from the signed token claims, never from the
 * request body or headers.</p>
 *
 * <p>BUG-326 hardening: the shared fanout token is not accepted
 * plugin-to-core, and {@code X-Tenant-Id}/{@code X-Plugin-Key} are kept only to
 * detect a spoof and are answered with 403 plus a durable audit DENY row.</p>
 */
@Path("/api/v1/internal/cross-plugin-writes")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class InternalCrossPluginWriteResource {

    private static final String SERVICE_TOKEN_HEADER = "X-Plugin-Service-Token";
    private static final String FANOUT_TOKEN_HEADER = "X-Plugin-Fanout-Token";
    private static final String PLUGIN_KEY_HEADER = "X-Plugin-Key";
    private static final String TENANT_HEADER = "X-Tenant-Id";

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    CrossPluginWriteService writeService;

    @Inject
    CrossPluginWriteStatusService statusService;

    @Inject
    EntityManager entityManager;

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WriteRequest(String targetPlugin, String targetEntity, JsonNode record,
            String idempotencyKey) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AppliedRequest(String aggregateId) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FailedRequest(String errorCode) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record AcceptedResult(UUID eventId, boolean created) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StatusRequest(List<String> idempotencyKeys) {
    }

    @POST
    @Transactional
    public ApiResponse<AcceptedResult> request(
            @HeaderParam(SERVICE_TOKEN_HEADER) String token,
            @HeaderParam(FANOUT_TOKEN_HEADER) String fanoutToken,
            @HeaderParam(PLUGIN_KEY_HEADER) String pluginKeyHeader,
            @HeaderParam(TENANT_HEADER) String tenantHeader,
            WriteRequest request) {
        Caller caller = authenticate(token, fanoutToken, tenantHeader, pluginKeyHeader);
        applyTenantGuc(caller.tenantId());
        if (request == null) {
            throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_INVALID_REQUEST,
                    "request body is required");
        }
        CrossPluginWriteService.Accepted accepted = writeService.request(caller.tenantId(),
                caller.pluginKey(), request.targetPlugin(), request.targetEntity(),
                request.record(), request.idempotencyKey());
        String code = accepted.created()
                ? CrossPluginWriteCode.CROSS_PLUGIN_WRITE_ACCEPTED
                : CrossPluginWriteCode.CROSS_PLUGIN_WRITE_DUPLICATE;
        return ApiResponse.success(code,
                accepted.created() ? "Cross-plugin write event accepted."
                        : "Cross-plugin write event already accepted (idempotent).",
                new AcceptedResult(accepted.eventId(), accepted.created()));
    }

    /**
     * Producer settlement view (DES-API 1.2 §3.2). Tenant and plugin always
     * come from the signed service token; the request body only carries keys.
     */
    @POST
    @Path("/status")
    @Transactional
    public ApiResponse<CrossPluginWriteStatusResult> status(
            @HeaderParam(SERVICE_TOKEN_HEADER) String token,
            @HeaderParam(FANOUT_TOKEN_HEADER) String fanoutToken,
            @HeaderParam(PLUGIN_KEY_HEADER) String pluginKeyHeader,
            @HeaderParam(TENANT_HEADER) String tenantHeader,
            StatusRequest request) {
        Caller caller = authenticate(token, fanoutToken, tenantHeader, pluginKeyHeader);
        List<CrossPluginWriteStatusItem> items = statusService.status(caller.tenantId(),
                caller.pluginKey(), request == null ? null : request.idempotencyKeys());
        return ApiResponse.success(CrossPluginWriteCode.CROSS_PLUGIN_WRITE_STATUS_SUCCESS,
                "Cross-plugin write status retrieved.", new CrossPluginWriteStatusResult(items));
    }

    @POST
    @Path("/{eventId}/applied")
    @Transactional
    public ApiResponse<AcceptedResult> applied(
            @HeaderParam(SERVICE_TOKEN_HEADER) String token,
            @HeaderParam(FANOUT_TOKEN_HEADER) String fanoutToken,
            @HeaderParam(PLUGIN_KEY_HEADER) String pluginKeyHeader,
            @HeaderParam(TENANT_HEADER) String tenantHeader,
            @PathParam("eventId") UUID eventId,
            AppliedRequest request) {
        Caller caller = authenticate(token, fanoutToken, tenantHeader, pluginKeyHeader);
        applyTenantGuc(caller.tenantId());
        CrossPluginWriteService.Accepted accepted = writeService.applied(caller.tenantId(),
                caller.pluginKey(), eventId, request == null ? null : request.aggregateId());
        return ApiResponse.success(accepted.created()
                        ? CrossPluginWriteCode.CROSS_PLUGIN_WRITE_APPLIED
                        : CrossPluginWriteCode.CROSS_PLUGIN_WRITE_DUPLICATE,
                accepted.created() ? "Cross-plugin write applied." : "Already settled (idempotent).",
                new AcceptedResult(accepted.eventId(), accepted.created()));
    }

    @POST
    @Path("/{eventId}/failed")
    @Transactional
    public ApiResponse<AcceptedResult> failed(
            @HeaderParam(SERVICE_TOKEN_HEADER) String token,
            @HeaderParam(FANOUT_TOKEN_HEADER) String fanoutToken,
            @HeaderParam(PLUGIN_KEY_HEADER) String pluginKeyHeader,
            @HeaderParam(TENANT_HEADER) String tenantHeader,
            @PathParam("eventId") UUID eventId,
            FailedRequest request) {
        Caller caller = authenticate(token, fanoutToken, tenantHeader, pluginKeyHeader);
        applyTenantGuc(caller.tenantId());
        CrossPluginWriteService.Accepted accepted = writeService.failed(caller.tenantId(),
                caller.pluginKey(), eventId, request == null ? null : request.errorCode());
        return ApiResponse.success(accepted.created()
                        ? CrossPluginWriteCode.CROSS_PLUGIN_WRITE_FAILED_REPORTED
                        : CrossPluginWriteCode.CROSS_PLUGIN_WRITE_DUPLICATE,
                accepted.created() ? "Cross-plugin write failure reported."
                        : "Already settled (idempotent).",
                new AcceptedResult(accepted.eventId(), accepted.created()));
    }

    /**
     * Resolves the caller from the signed service token only. The fanout token
     * is rejected for this direction (BUG-326), and any header that disagrees
     * with the token claims is treated as an identity-spoof attempt: 403, no
     * enqueue and a durable audit DENY row.
     */
    private Caller authenticate(String token, String fanoutToken, String tenantHeader,
            String pluginKeyHeader) {
        if (fanoutToken != null && !fanoutToken.isBlank()) {
            ServiceIdentity identity = tryServiceIdentity(token);
            deny(identity == null ? null : identity.tenantId(),
                    identity == null ? null : identity.pluginKey(),
                    CrossPluginWriteService.DENY_REASON_FANOUT_TOKEN,
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN,
                    "The fanout token is not accepted for plugin-to-core cross-plugin writes");
        }

        JsonWebToken jwt = parseServiceToken(token);
        UUID tenantId = requireTenantClaim(jwt);
        String pluginKey = requirePluginClaim(jwt);

        if (tenantHeader != null && !tenantHeader.isBlank()
                && !tenantId.equals(parseUuidOrNull(tenantHeader.trim()))) {
            deny(tenantId, pluginKey,
                    CrossPluginWriteService.DENY_REASON_TENANT_HEADER_MISMATCH,
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_TENANT_MISMATCH,
                    "X-Tenant-Id does not match the authenticated service identity");
        }
        if (pluginKeyHeader != null && !pluginKeyHeader.isBlank()
                && !pluginKey.equals(pluginKeyHeader.trim())) {
            deny(tenantId, pluginKey,
                    CrossPluginWriteService.DENY_REASON_SOURCE_HEADER_MISMATCH,
                    CrossPluginWriteCode.CROSS_PLUGIN_WRITE_SOURCE_MISMATCH,
                    "X-Plugin-Key does not match the authenticated service identity");
        }
        return new Caller(tenantId, pluginKey);
    }

    /**
     * Best-effort identity for the audit trail of a rejected fanout call. It
     * never authorizes the request; only the main service-token path does.
     */
    private ServiceIdentity tryServiceIdentity(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            JsonWebToken jwt = jwtTokenService.parseToken(token);
            if (!JwtTokenService.TYPE_PLUGIN_SERVICE.equals(jwt.getClaim("type"))) {
                return null;
            }
            Object tenantClaim = jwt.getClaim("tenant_id");
            Object pluginClaim = jwt.getClaim("plugin_key");
            UUID tenantId = tenantClaim == null ? null : parseUuidOrNull(tenantClaim.toString());
            String pluginKey = pluginClaim == null ? null : pluginClaim.toString();
            if (tenantId == null && (pluginKey == null || pluginKey.isBlank())) {
                return null;
            }
            return new ServiceIdentity(tenantId, pluginKey);
        } catch (Exception e) {
            return null;
        }
    }

    private void deny(UUID tenantId, String pluginKey, String reason, String code, String message) {
        writeService.auditRequestDenied(tenantId, pluginKey, reason, code);
        throw new ApiException(403, code, message);
    }

    private JsonWebToken parseServiceToken(String token) {
        if (token == null || token.isBlank()) {
            throw new ApiException(401, ErrorCode.UNAUTHORIZED.name(), "Service token is required");
        }
        try {
            JsonWebToken jwt = jwtTokenService.parseToken(token);
            if (!JwtTokenService.TYPE_PLUGIN_SERVICE.equals(jwt.getClaim("type"))) {
                throw new ApiException(401, ErrorCode.UNAUTHORIZED.name(), "Invalid service token");
            }
            return jwt;
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(401, ErrorCode.UNAUTHORIZED.name(), "Invalid service token");
        }
    }

    private UUID requireTenantClaim(JsonWebToken jwt) {
        Object tenantId = jwt.getClaim("tenant_id");
        if (tenantId == null) {
            throw new ApiException(401, ErrorCode.TENANT_CONTEXT_REQUIRED.name(),
                    "Service token tenant is missing");
        }
        return parseUuid(tenantId.toString());
    }

    private String requirePluginClaim(JsonWebToken jwt) {
        Object pluginKey = jwt.getClaim("plugin_key");
        if (pluginKey == null || pluginKey.toString().isBlank()) {
            throw new ApiException(401, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_SOURCE_REQUIRED,
                    "Service token plugin key is missing");
        }
        return pluginKey.toString();
    }

    private void applyTenantGuc(UUID tenantId) {
        entityManager.createNativeQuery(
                        "SELECT set_config('app.current_tenant_id', ?1, true), "
                                + "set_config('app.tenant_id', ?1, true)")
                .setParameter(1, tenantId.toString())
                .getSingleResult();
    }

    private static UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new ApiException(401, ErrorCode.UNAUTHORIZED.name(), "Invalid tenant identity");
        }
    }

    private static UUID parseUuidOrNull(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException | NullPointerException e) {
            return null;
        }
    }

    private record Caller(UUID tenantId, String pluginKey) {
    }

    private record ServiceIdentity(UUID tenantId, String pluginKey) {
    }
}
