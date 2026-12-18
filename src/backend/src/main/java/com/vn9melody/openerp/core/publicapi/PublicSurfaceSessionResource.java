package com.vn9melody.openerp.core.publicapi;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiFieldError;
import com.vn9melody.openerp.core.api.ApiResponse;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.enums.ResponseKey;
import com.vn9melody.openerp.core.enums.TenantStatus;
import com.vn9melody.openerp.core.module.ModuleKey;
import com.vn9melody.openerp.core.module.TenantModuleService;
import com.vn9melody.openerp.core.module.TenantModuleStatus;
import com.vn9melody.openerp.core.module.dto.PublicFormSessionRequest;
import com.vn9melody.openerp.core.module.dto.PublicKioskSessionRequest;
import com.vn9melody.openerp.core.module.dto.PublicSessionDto;
import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.core.security.PublicSurfaceRateLimiter;
import com.vn9melody.openerp.core.tenancy.TenantJpaContext;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.vertx.ext.web.RoutingContext;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Anonymous PUBLIC_SURFACE session issuance for module public surfaces
 * (DES-API-S22-001 §7.2–§7.3):
 * {@code POST /api/v1/public/session/form} and
 * {@code POST /api/v1/public/session/kiosk}.
 *
 * <p>Tokens are stateless 15-minute JWTs bound to {@code (tenant_id,
 * module_key, scope_ref)}. Persisting {@code public_surface_sessions} rows is
 * deferred to W6 (no V12 table exists yet); the JWT signature/expiry and the
 * {@code tenant_modules} ACTIVE check on every module request keep the flow
 * fail-closed.</p>
 */
@Path("/api/v1/public/session")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PublicSurfaceSessionResource {

    public static final long TTL_SECONDS = JwtTokenService.PUBLIC_SURFACE_TTL_SECONDS;
    public static final long TTL_MINUTES = TTL_SECONDS / 60;

    private static final Pattern TENANT_SLUG_PATTERN = Pattern.compile("^[a-z0-9-]{1,100}$");
    private static final Pattern FORM_SLUG_PATTERN = Pattern.compile("^[a-z0-9-]{1,150}$");
    private static final Pattern DEVICE_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{1,100}$");

    @Inject
    PublicSurfaceRateLimiter rateLimiter;

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    TenantModuleService tenantModuleService;

    @POST
    @Path("/form")
    public Response issueFormSession(@Context RoutingContext routingContext, PublicFormSessionRequest request) {
        rateLimiter.check(clientIp(routingContext));
        List<ApiFieldError> errors = new ArrayList<>();
        String tenantSlug = normalizeTenantSlug(request == null ? null : request.tenantSlug());
        if (tenantSlug == null) {
            errors.add(fieldError(ResponseKey.TENANT_SLUG.getKey(), ErrorCode.VALIDATION_REQUIRED));
        } else if (!TENANT_SLUG_PATTERN.matcher(tenantSlug).matches()) {
            errors.add(fieldError(ResponseKey.TENANT_SLUG.getKey(), ErrorCode.VALIDATION_PATTERN));
        }
        String formSlug = request == null || request.formSlug() == null ? null : request.formSlug().trim();
        if (formSlug == null || formSlug.isBlank()) {
            errors.add(fieldError(ResponseKey.FORM_SLUG.getKey(), ErrorCode.VALIDATION_REQUIRED));
        } else if (!FORM_SLUG_PATTERN.matcher(formSlug).matches()) {
            errors.add(fieldError(ResponseKey.FORM_SLUG.getKey(), ErrorCode.VALIDATION_PATTERN));
        }
        throwIfErrors(errors);
        rateLimiter.check(clientIp(routingContext), tenantSlug + ":" + formSlug);

        Tenant tenant = requireActiveTenant(tenantSlug);
        requireModuleActive(tenant.id, ModuleKey.FORM);
        String token = jwtTokenService.generatePublicSurfaceToken(
                tenant.id, ModuleKey.FORM.value(), formSlug, TTL_MINUTES);
        return sessionResponse(token, ModuleKey.FORM.value(), formSlug);
    }

    @POST
    @Path("/kiosk")
    public Response issueKioskSession(@Context RoutingContext routingContext, PublicKioskSessionRequest request) {
        rateLimiter.check(clientIp(routingContext));
        List<ApiFieldError> errors = new ArrayList<>();
        String tenantSlug = normalizeTenantSlug(request == null ? null : request.tenantSlug());
        if (tenantSlug == null) {
            errors.add(fieldError(ResponseKey.TENANT_SLUG.getKey(), ErrorCode.VALIDATION_REQUIRED));
        } else if (!TENANT_SLUG_PATTERN.matcher(tenantSlug).matches()) {
            errors.add(fieldError(ResponseKey.TENANT_SLUG.getKey(), ErrorCode.VALIDATION_PATTERN));
        }
        String deviceCode = request == null || request.deviceCode() == null ? null : request.deviceCode().trim();
        if (deviceCode == null || deviceCode.isBlank()) {
            errors.add(fieldError(ResponseKey.DEVICE_CODE.getKey(), ErrorCode.VALIDATION_REQUIRED));
        } else if (!DEVICE_CODE_PATTERN.matcher(deviceCode).matches()) {
            errors.add(fieldError(ResponseKey.DEVICE_CODE.getKey(), ErrorCode.VALIDATION_PATTERN));
        }
        String deviceToken = request == null || request.deviceToken() == null ? null : request.deviceToken().trim();
        if (deviceToken == null || deviceToken.isBlank()) {
            errors.add(fieldError(ResponseKey.DEVICE_TOKEN.getKey(), ErrorCode.VALIDATION_REQUIRED));
        } else if (deviceToken.length() > 2000) {
            errors.add(fieldError(ResponseKey.DEVICE_TOKEN.getKey(), ErrorCode.VALIDATION_SIZE));
        }
        throwIfErrors(errors);
        rateLimiter.check(clientIp(routingContext), tenantSlug + ":" + deviceCode);

        Tenant tenant = requireActiveTenant(tenantSlug);
        requireModuleActive(tenant.id, ModuleKey.ATTENDANCE);
        String token = jwtTokenService.generatePublicSurfaceToken(
                tenant.id, ModuleKey.ATTENDANCE.value(), deviceCode, TTL_MINUTES);
        return sessionResponse(token, ModuleKey.ATTENDANCE.value(), deviceCode);
    }

    private Response sessionResponse(String token, String moduleKey, String scopeRef) {
        PublicSessionDto data = new PublicSessionDto(token, "Bearer", TTL_SECONDS, moduleKey, scopeRef);
        Map<String, Object> params = new HashMap<>();
        params.put(ResponseKey.EXPIRES_IN_SECONDS.getKey(), TTL_SECONDS);
        return Response.ok(ApiResponse.success(
                ErrorCode.PUBLIC_SESSION_ISSUED,
                "Public session issued successfully.",
                params,
                data)).build();
    }

    private Tenant requireActiveTenant(String tenantSlug) {
        Tenant tenant = TenantJpaContext.withPlatformContext(() ->
                QuarkusTransaction.requiringNew().call(() -> Tenant.findBySlug(tenantSlug)));
        if (tenant == null || tenant.status != TenantStatus.ACTIVE || Boolean.TRUE.equals(tenant.isLocked)) {
            throw new ApiException(404, ErrorCode.PUBLIC_TENANT_NOT_FOUND, "Workspace is not available");
        }
        return tenant;
    }

    private void requireModuleActive(java.util.UUID tenantId, ModuleKey moduleKey) {
        TenantModuleStatus status;
        try {
            status = tenantModuleService.statusOf(tenantId, moduleKey);
        } catch (RuntimeException e) {
            throw new ApiException(404, ErrorCode.PUBLIC_MODULE_TARGET_NOT_AVAILABLE,
                    "This surface is not available",
                    Map.of(ResponseKey.MODULE.getKey(), moduleKey.value()));
        }
        if (status != TenantModuleStatus.ACTIVE) {
            throw new ApiException(404, ErrorCode.PUBLIC_MODULE_TARGET_NOT_AVAILABLE,
                    "This surface is not available",
                    Map.of(ResponseKey.MODULE.getKey(), moduleKey.value()));
        }
    }

    private static String normalizeTenantSlug(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private static ApiFieldError fieldError(String field, ErrorCode code) {
        return new ApiFieldError(field, code, new HashMap<>());
    }

    private static void throwIfErrors(List<ApiFieldError> errors) {
        if (!errors.isEmpty()) {
            throw new ApiException(400, ErrorCode.VALIDATION_FAILED, "Validation failed",
                    Map.of(), errors);
        }
    }

    private static String clientIp(RoutingContext routingContext) {
        if (routingContext == null || routingContext.request() == null) {
            return null;
        }
        String forwarded = routingContext.request().getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return routingContext.request().remoteAddress() == null
                ? null
                : routingContext.request().remoteAddress().hostAddress();
    }
}
