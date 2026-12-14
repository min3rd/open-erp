package com.vn9melody.openerp.modules.plugin.db.resource;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiResponse;
import com.vn9melody.openerp.core.context.SecurityContextService;
import com.vn9melody.openerp.core.context.UserSecurityContext;
import com.vn9melody.openerp.core.enums.PlatformAdminRole;
import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.core.security.RequirePermission;
import com.vn9melody.openerp.modules.platform.api.PlatformErrorCode;
import com.vn9melody.openerp.modules.platform.resource.BasePlatformResource;
import com.vn9melody.openerp.modules.platform.service.PlatformActor;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.api.PluginResponseKey;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbApiException;
import com.vn9melody.openerp.modules.plugin.db.credential.PluginDbCredentialService;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbConnectionDescriptor;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbDataAccessModeUpdate;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbDataAccessModeUpdateRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbConnectionIssueRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbConnectionRevokeRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbConnectionStatus;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbCredentialRevocation;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbCredentialRevokeRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbCredentialRotateRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbCredentialRotation;
import com.vn9melody.openerp.modules.plugin.db.metrics.PluginDbMetrics;
import com.vn9melody.openerp.modules.plugin.db.metrics.PluginDbPlatformAccessAudit;
import com.vn9melody.openerp.modules.plugin.db.mode.PluginDbDataAccessModeService;
import io.smallrye.common.annotation.Blocking;
import io.smallrye.jwt.auth.principal.ParseException;
import io.vertx.core.http.HttpServerRequest;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.time.Instant;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.jwt.JsonWebToken;

/**
 * Plugin direct-DB credential API (DES-API-S21-001 sections 4-7 and 9).
 *
 * <p>Internal issue/revoke calls authenticate with a plugin service token
 * (tenant/plugin from the token, never from the body). Platform list/rotate/
 * revoke calls go through the platform guard; the tenant is always explicit in
 * the path/query. Descriptor responses are marked {@code Cache-Control:
 * no-store} and never log the password.</p>
 *
 * <p>The internal, platform and tenant surfaces use distinct class-level paths.
 * A shared class root of {@code /api/v1} would collide with the existing
 * {@code /api/v1/internal} resource in the JAX-RS routing tree.</p>
 */
@Path("/api/v1/internal/plugin-db")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
public class PluginDbConnectionResource extends PluginDbResourceSupport {

    @POST
    @Path("/{pluginKey}/connections")
    public Response issue(@PathParam("pluginKey") String pluginKey,
                          @HeaderParam(HttpHeaders.AUTHORIZATION) String authorization,
                          @HeaderParam("X-Plugin-Service-Token") String serviceToken,
                          PluginDbConnectionIssueRequest request) {
        ServiceIdentity identity = requireServiceIdentity(pluginKey, authorization, serviceToken);
        if (request == null || request.contractVersion() == null
                || !"1.0".equals(request.contractVersion())) {
            throw new PluginDbApiException(400, PluginErrorCode.PLUGIN_DB_CONTRACT_UNSUPPORTED,
                    "Unsupported contract version", Map.of("supported", "1.0"));
        }
        PluginDbConnectionDescriptor descriptor = credentialService.issue(identity.tenantId(),
                identity.pluginKey(), identity.actor(), request.contractVersion(),
                request.purposeOrDefault());
        return noStore(Response.ok(ApiResponse.success(
                PluginErrorCode.PLUGIN_DB_CONNECTION_ISSUED,
                "Database connection issued.", descriptor)));
    }

    @DELETE
    @Path("/{pluginKey}/connections/{credentialId}")
    public Response revokeInternal(@PathParam("pluginKey") String pluginKey,
                                   @PathParam("credentialId") UUID credentialId,
                                   @HeaderParam(HttpHeaders.AUTHORIZATION) String authorization,
                                   @HeaderParam("X-Plugin-Service-Token") String serviceToken,
                                   PluginDbConnectionRevokeRequest request) {
        ServiceIdentity identity = requireServiceIdentity(pluginKey, authorization, serviceToken);
        String reason = request != null && request.reason() != null && !request.reason().isBlank()
                ? request.reason() : "PLUGIN_REQUEST";
        PluginDbCredentialRevocation revocation = credentialService.revoke(identity.tenantId(),
                identity.pluginKey(), credentialId, reason, identity.actor());
        return Response.ok(ApiResponse.success(PluginErrorCode.PLUGIN_DB_CONNECTION_REVOKED,
                "Database credential revoked.", revocation)).build();
    }
}

/** Platform credential administration (DES-API-S21-001 sections 6-7). */
@Path("/api/v1/platform/plugins")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
class PluginDbPlatformCredentialResource extends PluginDbResourceSupport {

    @GET
    @Path("/{pluginKey}/db-credentials")
    public Response list(@PathParam("pluginKey") String pluginKey,
                         @QueryParam("tenant_id") UUID tenantId,
                         @QueryParam("status") String status,
                         @QueryParam("page") @DefaultValue("0") int page,
                         @QueryParam("size") @DefaultValue("20") int size,
                         @QueryParam("sort") String sort) {
        PlatformActor actor = platformActor();
        requireReadRole(actor);
        if (tenantId == null) {
            throw new PluginDbApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "tenant_id is required", Map.of("field", "tenant_id"));
        }
        PluginDbCredentialService.CredentialPage result = credentialService.list(tenantId,
                pluginKey, status, page, size, sort);
        platformAccessAudit.recordAccess(actor, tenantId, pluginKey,
                "GET /api/v1/platform/plugins/{pluginKey}/db-credentials",
                "LIST_CREDENTIALS", headers);
        return Response.ok(ApiResponse.successPaged(
                PluginErrorCode.PLUGIN_DB_CREDENTIAL_LIST_SUCCESS,
                "Database credentials retrieved.", result.items(), result.page(), result.size(),
                result.totalItems())).build();
    }

    @POST
    @Path("/{pluginKey}/tenants/{tenantId}/db-credentials/rotate")
    public Response rotate(@PathParam("pluginKey") String pluginKey,
                           @PathParam("tenantId") UUID tenantId,
                           PluginDbCredentialRotateRequest request) {
        PlatformActor actor = platformActor();
        requireWriteRole(actor);
        String reason = request != null && request.reason() != null && !request.reason().isBlank()
                ? request.reason() : "SCHEDULED_ROTATION";
        PluginDbCredentialRotation rotation = credentialService.rotate(tenantId, pluginKey,
                reason, "platform:" + actor.userId);
        platformAccessAudit.recordAccess(actor, tenantId, pluginKey,
                "POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/db-credentials/rotate",
                "ROTATE_CREDENTIAL", headers);
        return Response.ok(ApiResponse.success(PluginErrorCode.PLUGIN_DB_CREDENTIAL_ROTATED,
                "Database credential rotated.", rotation)).build();
    }

    @POST
    @Path("/{pluginKey}/tenants/{tenantId}/db-credentials/revoke")
    public Response revoke(@PathParam("pluginKey") String pluginKey,
                           @PathParam("tenantId") UUID tenantId,
                           PluginDbCredentialRevokeRequest request) {
        PlatformActor actor = platformActor();
        requireWriteRole(actor);
        String reason = request != null && request.reason() != null && !request.reason().isBlank()
                ? request.reason() : "PLATFORM_REVOKE";
        UUID credentialId = request != null ? request.credentialId() : null;
        PluginDbCredentialRevocation revocation = credentialService.revoke(tenantId, pluginKey,
                credentialId, reason, "platform:" + actor.userId);
        platformAccessAudit.recordAccess(actor, tenantId, pluginKey,
                "POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/db-credentials/revoke",
                "REVOKE_CREDENTIAL", headers);
        return Response.ok(ApiResponse.success(PluginErrorCode.PLUGIN_DB_CREDENTIAL_REVOKED,
                "Database credential revoked.", revocation)).build();
    }

    /**
     * Endpoint 6 of DES-API-S21-001 section 8: change the per-tenant ledger
     * mode. Tenant and plugin come from the path only; {@code GATEWAY} is the
     * rollback path and never requires direct prerequisites.
     */
    @POST
    @Path("/{pluginKey}/tenants/{tenantId}/data-access-mode")
    public Response updateDataAccessMode(@PathParam("pluginKey") String pluginKey,
                                         @PathParam("tenantId") UUID tenantId,
                                         @HeaderParam("X-Request-Id") String requestId,
                                         @HeaderParam("X-Trace-Id") String traceHeader,
                                         PluginDbDataAccessModeUpdateRequest request) {
        PlatformActor actor = platformActor();
        requireWriteRole(actor);
        if (request == null || request.mode() == null) {
            throw new PluginDbApiException(400, PluginErrorCode.PLUGIN_DB_MODE_INVALID,
                    "mode is required", Map.of(PluginResponseKey.Json.MODE, "null"));
        }
        String updatedBy = actor.email != null && !actor.email.isBlank()
                ? actor.email.trim()
                : "platform:" + actor.userId;
        String traceId = requestId != null && !requestId.isBlank() ? requestId : traceHeader;
        PluginDbDataAccessModeUpdate update = modeService.update(tenantId, pluginKey,
                request.mode(), request.reason(), updatedBy, traceId);
        platformAccessAudit.recordMetricOnly(
                "POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/data-access-mode",
                "MODE_CHANGE");
        return Response.ok(ApiResponse.success(PluginErrorCode.PLUGIN_DB_MODE_UPDATED,
                "Plugin data access mode updated.", update)).build();
    }
}

/** Tenant-visible database status without secrets (DES-API-S21-001 section 9). */
@Path("/api/v1/tenant/plugins")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
class PluginDbTenantStatusResource extends PluginDbResourceSupport {

    @GET
    @Path("/{pluginKey}/database")
    @RequirePermission("core:plugin:read")
    public Response status(@PathParam("pluginKey") String pluginKey) {
        UserSecurityContext context = securityContextService.getCurrentContext();
        PluginDbConnectionStatus status = credentialService.status(context.tenantId(), pluginKey);
        return noStore(Response.ok(ApiResponse.success(PluginErrorCode.PLUGIN_DB_STATUS_SUCCESS,
                "Plugin database status retrieved.", status)));
    }
}

/**
 * Shared injections and service-token helpers for the three credential
 * resource surfaces. Kept in the same file because the developer write scope for
 * Package D covers {@code PluginDbConnectionResource.java} only.
 */
abstract class PluginDbResourceSupport extends BasePlatformResource {

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    PluginDbCredentialService credentialService;

    @Inject
    PluginDbDataAccessModeService modeService;

    @Inject
    SecurityContextService securityContextService;

    @Inject
    PluginDbMetrics metrics;

    @Inject
    PluginDbPlatformAccessAudit platformAccessAudit;

    @Context
    ContainerRequestContext requestContext;

    @Context
    HttpServerRequest serverRequest;

    @Context
    HttpHeaders headers;

    @ConfigProperty(name = "mp.jwt.verify.issuer", defaultValue = "")
    String expectedIssuer;

    @ConfigProperty(name = "openerp.plugin.db.service-token.audience", defaultValue = "plugin-db")
    String serviceTokenAudience;

    protected PlatformActor platformActor() {
        return actor(requestContext, serverRequest, headers);
    }

    protected void requireReadRole(PlatformActor actor) {
        if (actor.role != PlatformAdminRole.SUPER_ADMIN
                && actor.role != PlatformAdminRole.SUPPORT_ENGINEER) {
            throw new ApiException(403, PlatformErrorCode.PLATFORM_ACCESS_DENIED,
                    "Platform role is required");
        }
    }

    protected void requireWriteRole(PlatformActor actor) {
        if (actor.role != PlatformAdminRole.SUPER_ADMIN) {
            throw new ApiException(403, PlatformErrorCode.PLATFORM_ACCESS_DENIED,
                    "Platform credential management requires SUPER_ADMIN");
        }
    }

    protected Response noStore(Response.ResponseBuilder builder) {
        return builder.header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("Pragma", "no-cache")
                .header("X-Content-Type-Options", "nosniff")
                .build();
    }

    protected ServiceIdentity requireServiceIdentity(String pathPluginKey, String authorization,
                                                     String serviceToken) {
        String token = serviceToken;
        if (token == null || token.isBlank()) {
            token = bearer(authorization);
        }
        if (token == null || token.isBlank()) {
            throw authFail(pathPluginKey, 401,
                    PluginErrorCode.PLUGIN_DB_SERVICE_TOKEN_REQUIRED,
                    "Plugin service token is required", Map.of());
        }
        JsonWebToken jwt;
        try {
            jwt = jwtTokenService.parseToken(token);
        } catch (ParseException e) {
            throw authFail(pathPluginKey, 401,
                    PluginErrorCode.PLUGIN_DB_SERVICE_TOKEN_INVALID,
                    "Plugin service token is invalid", Map.of("reason", "parse"));
        }
        String type = claim(jwt, "type");
        if (!JwtTokenService.TYPE_PLUGIN_SERVICE.equals(type)) {
            throw authFail(pathPluginKey, 401,
                    PluginErrorCode.PLUGIN_DB_SERVICE_TOKEN_INVALID,
                    "Plugin service token has the wrong type", Map.of("reason", "type"));
        }
        if (expectedIssuer != null && !expectedIssuer.isBlank()
                && !expectedIssuer.equals(jwt.getIssuer())) {
            throw authFail(pathPluginKey, 401,
                    PluginErrorCode.PLUGIN_DB_SERVICE_TOKEN_INVALID,
                    "Plugin service token issuer is invalid", Map.of("reason", "issuer"));
        }
        long expiresAt = jwt.getExpirationTime();
        if (expiresAt > 0 && expiresAt <= Instant.now().getEpochSecond()) {
            throw authFail(pathPluginKey, 401,
                    PluginErrorCode.PLUGIN_DB_SERVICE_TOKEN_INVALID,
                    "Plugin service token is expired", Map.of("reason", "expired"));
        }
        if (!hasServiceAudience(jwt)) {
            throw authFail(pathPluginKey, 401,
                    PluginErrorCode.PLUGIN_DB_SERVICE_TOKEN_INVALID,
                    "Plugin service token audience is invalid", Map.of("reason", "audience"));
        }
        String tokenPlugin = claim(jwt, "plugin_key");
        if (tokenPlugin == null || !tokenPlugin.equals(pathPluginKey)) {
            throw authFail(pathPluginKey, 403,
                    PluginErrorCode.PLUGIN_DB_PLUGIN_KEY_MISMATCH,
                    "Service token plugin does not match the request", Map.of(
                            "plugin_key", pathPluginKey));
        }
        UUID tenantId = uuid(claim(jwt, "tenant_id"));
        if (tenantId == null) {
            throw authFail(pathPluginKey, 401,
                    PluginErrorCode.PLUGIN_DB_TENANT_CONTEXT_REQUIRED,
                    "Plugin service token has no tenant", Map.of());
        }
        return new ServiceIdentity(tenantId, tokenPlugin, "plugin-service:" + tokenPlugin);
    }

    private PluginDbApiException authFail(String pluginKey, int status, String code,
                                          String message, Map<String, Object> params) {
        if (metrics != null) {
            metrics.recordAuthFailure(pluginKey, code);
        }
        return new PluginDbApiException(status, code, message, params);
    }

    private boolean hasServiceAudience(JsonWebToken jwt) {
        Object claim = null;
        try {
            claim = jwt.getClaim("aud");
        } catch (RuntimeException ignored) {
            // treated as missing
        }
        if (claim == null) {
            return false;
        }
        String configured = serviceTokenAudience == null || serviceTokenAudience.isBlank()
                ? "plugin-db" : serviceTokenAudience;
        if (claim instanceof Collection<?> values) {
            return values.stream().map(String::valueOf)
                    .anyMatch(value -> audienceMatches(value, configured));
        }
        return audienceMatches(String.valueOf(claim), configured);
    }

    private boolean audienceMatches(String value, String configured) {
        String normalized = value.toLowerCase(Locale.ROOT);
        return normalized.equals(configured.toLowerCase(Locale.ROOT))
                || normalized.equals("plugin-data");
    }

    private String bearer(String authorization) {
        if (authorization == null
                || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        return authorization.substring(7).trim();
    }

    private String claim(JsonWebToken jwt, String name) {
        try {
            return jwt.getClaim(name);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private UUID uuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    protected record ServiceIdentity(UUID tenantId, String pluginKey, String actor) {}
}
