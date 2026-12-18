package com.vn9melody.openerp.core.security;

import com.vn9melody.openerp.core.api.ApiErrorResponse;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.context.TenantRequestContext;
import com.vn9melody.openerp.core.datasource.ReadWriteRoutingService;
import com.vn9melody.openerp.core.enums.ResponseKey;
import io.smallrye.common.annotation.Blocking;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.UserTransaction;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Binds the authenticated tenant to the request transaction (ADR-S19-001;
 * Sprint 22 / DES-ARCH-S22-001 §3.1).
 *
 * <p>Mechanism A implemented as a request/response filter pair: the request
 * filter validates the bearer token, starts the JTA transaction, applies the
 * tenant GUC and the non-owner runtime role before any resource code runs.
 * Blocking resource methods (the supported path in this codebase) execute on
 * the same worker thread and join that transaction. The response filter
 * commits on success and rolls back on errors; both paths clear the
 * transaction-local GUC.</p>
 *
 * <p>Three authenticated shapes are handled:</p>
 * <ul>
 *   <li>Tenant bearer tokens → tenant GUC from the token's {@code tenant_id}.</li>
 *   <li>PUBLIC_SURFACE tokens on public module paths → tenant GUC from the
 *       token, request properties {@link RequestProperties#PUBLIC_MODULE_KEY}
 *       and {@link RequestProperties#PUBLIC_SCOPE_REF}.</li>
 *   <li>Platform tokens on {@code /api/v1/catalog/system/**} → system-tenant
 *       GUC + {@link RequestProperties#PLATFORM_MODULE_ADMIN}.</li>
 * </ul>
 *
 * <p>Platform/auth/public/internal/setup surfaces remain allowlisted and never
 * receive a tenant GUC from a tenant token. A tenant request without a tenant
 * claim fails closed with {@code TENANT_CONTEXT_REQUIRED} before a query can
 * run.</p>
 */
@Provider
@ApplicationScoped
@Blocking
@Priority(Priorities.AUTHENTICATION + 5)
public class TenantGucFilter implements ContainerRequestFilter, ContainerResponseFilter {

    private static final Logger LOG = Logger.getLogger(TenantGucFilter.class);
    private static final String TX_TENANT_PROPERTY = RequestProperties.TX_TENANT;
    private static final String TX_MUTATION_PROPERTY = RequestProperties.TX_MUTATION;

    @Inject
    AccessTokenVerifier accessTokenVerifier;

    @Inject
    TenantRequestContext tenantRequestContext;

    @Inject
    EntityManager entityManager;

    @Inject
    UserTransaction userTransaction;

    @Inject
    ReadWriteRoutingService routing;

    @ConfigProperty(name = "openerp.platform.system-tenant-id",
            defaultValue = "00000000-0000-0000-0000-000000000001")
    String systemTenantId;

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(requestContext.getMethod())) {
            return;
        }
        String path = TenantRequestPolicy.normalize(requestContext.getUriInfo().getPath());
        String authorization = requestContext.getHeaderString(HttpHeaders.AUTHORIZATION);

        Optional<AccessTokenVerifier.VerifiedPublicSurfaceToken> publicToken;
        try {
            publicToken = accessTokenVerifier.tryVerifyPublicSurface(authorization);
        } catch (ApiException e) {
            abort(requestContext, e.getStatusCode(), e.getCode(), e.getMessage(), e.getParams());
            return;
        } catch (RuntimeException e) {
            LOG.debugf("Public surface token verification failed for %s: %s", path, e.getMessage());
            abort(requestContext, 401, ErrorCode.UNAUTHORIZED.name(),
                    "Unauthorized access: valid token required", null);
            return;
        }
        if (publicToken.isPresent()) {
            handlePublicSurface(requestContext, path, publicToken.get());
            return;
        }

        if (TenantRequestPolicy.isWhitelisted(path, requestContext.getMethod())) {
            return;
        }

        AccessTokenVerifier.VerifiedAccessToken token;
        try {
            token = accessTokenVerifier.verifyBearer(authorization);
        } catch (ApiException e) {
            abort(requestContext, e.getStatusCode(), e.getCode(), e.getMessage(), e.getParams());
            return;
        } catch (RuntimeException e) {
            LOG.debugf("Tenant token verification failed for %s: %s", path, e.getMessage());
            abort(requestContext, 401, ErrorCode.UNAUTHORIZED.name(),
                    "Unauthorized access: valid token required", null);
            return;
        }

        if (token.isPlatformToken()) {
            if (TenantRequestPolicy.isPlatformModulePath(path)) {
                handlePlatformModuleAdmin(requestContext, token);
                return;
            }
            // TASK-294 / BUG-77: a platform admin confined by must_change_password
            // may read the profile and change the password. These two endpoints
            // run without a tenant transaction or GUC; every other tenant endpoint
            // still rejects platform tokens with 403.
            if (TenantRequestPolicy.isPlatformSelfService(path, requestContext.getMethod())) {
                return;
            }
            abort(requestContext, 403, ErrorCode.FORBIDDEN.name(),
                    "Platform tokens cannot access tenant endpoints", null);
            return;
        }
        if (token.tenantId() == null) {
            abort(requestContext, 401, ErrorCode.TENANT_CONTEXT_REQUIRED.name(),
                    "Tenant context is required for this operation", null);
            return;
        }

        UUID tenantId = token.tenantId();
        tenantRequestContext.setTenantId(tenantId);
        tenantRequestContext.setUserId(token.userId());
        tenantRequestContext.setPlatformToken(false);
        tenantRequestContext.setPublicSurface(false);
        beginTenantTransaction(requestContext, tenantId);
    }

    private void handlePublicSurface(ContainerRequestContext requestContext, String path,
                                     AccessTokenVerifier.VerifiedPublicSurfaceToken token) {
        if (!TenantRequestPolicy.isPublicModulePath(path)) {
            abort(requestContext, 403, ErrorCode.PUBLIC_SURFACE_SCOPE_FORBIDDEN.name(),
                    "Public session token is not valid for this endpoint.",
                    Map.of(ResponseKey.MODULE.getKey(), token.moduleKey()));
            return;
        }
        tenantRequestContext.setTenantId(token.tenantId());
        tenantRequestContext.setUserId(null);
        tenantRequestContext.setPlatformToken(false);
        tenantRequestContext.setPublicSurface(true);
        requestContext.setProperty(RequestProperties.PUBLIC_MODULE_KEY, token.moduleKey());
        if (token.scopeRef() != null) {
            requestContext.setProperty(RequestProperties.PUBLIC_SCOPE_REF, token.scopeRef());
        }
        requestContext.setProperty(RequestProperties.PUBLIC_SURFACE, Boolean.TRUE);
        beginTenantTransaction(requestContext, token.tenantId());
    }

    private void handlePlatformModuleAdmin(ContainerRequestContext requestContext,
                                           AccessTokenVerifier.VerifiedAccessToken token) {
        UUID systemTenant;
        try {
            systemTenant = UUID.fromString(systemTenantId.trim());
        } catch (RuntimeException e) {
            LOG.errorf("Invalid openerp.platform.system-tenant-id configuration");
            abort(requestContext, 500, ErrorCode.INTERNAL_SERVER_ERROR.name(),
                    "Could not establish the platform database context", null);
            return;
        }
        tenantRequestContext.setTenantId(systemTenant);
        tenantRequestContext.setUserId(token.userId());
        tenantRequestContext.setPlatformToken(true);
        tenantRequestContext.setPublicSurface(false);
        requestContext.setProperty(RequestProperties.PLATFORM_MODULE_ADMIN, Boolean.TRUE);
        beginTenantTransaction(requestContext, systemTenant);
    }

    private void beginTenantTransaction(ContainerRequestContext requestContext, UUID tenantId) {
        boolean mutation = isMutation(requestContext.getMethod());
        if (mutation) {
            routing.markMutationInCurrentRequest();
        }
        boolean started = false;
        try {
            userTransaction.begin();
            started = true;
            applyTenantGuc(tenantId);
            applyRuntimeRole();
            requestContext.setProperty(TX_TENANT_PROPERTY, tenantId.toString());
            if (mutation) {
                requestContext.setProperty(TX_MUTATION_PROPERTY, Boolean.TRUE);
            }
        } catch (Exception e) {
            if (started) {
                rollbackQuietly();
            } else {
                LOG.debugf("Tenant transaction was already active or could not start: %s", e.getMessage());
            }
            LOG.errorf(e, "Could not bind tenant %s to the request transaction", tenantId);
            abort(requestContext, 500, ErrorCode.INTERNAL_SERVER_ERROR.name(),
                    "Could not establish the tenant database context", null);
        }
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) {
        Object tenantProperty = requestContext.getProperty(TX_TENANT_PROPERTY);
        if (!(tenantProperty instanceof String tenantIdValue)) {
            return;
        }
        int status = responseContext.getStatus();
        try {
            if (status >= 400) {
                userTransaction.rollback();
            } else {
                userTransaction.commit();
            }
        } catch (Exception e) {
            rollbackQuietly();
            LOG.errorf(e, "Could not finish the tenant request transaction for %s", tenantIdValue);
        } finally {
            requestContext.removeProperty(TX_TENANT_PROPERTY);
            try {
                tenantRequestContext.setPublicSurface(false);
            } catch (RuntimeException ignored) {
                // Request context already terminated.
            }
            if (status < 400 && Boolean.TRUE.equals(requestContext.getProperty(TX_MUTATION_PROPERTY))) {
                try {
                    UUID tenantId = UUID.fromString(tenantIdValue);
                    routing.recordMutation(tenantId, tenantRequestContext.getUserId());
                } catch (RuntimeException e) {
                    LOG.debugf("Could not record the mutation for read-your-writes: %s", e.getMessage());
                }
            }
            requestContext.removeProperty(TX_MUTATION_PROPERTY);
        }
    }

    private void applyTenantGuc(UUID tenantId) {
        entityManager.createNativeQuery(
                "SELECT set_config('" + TenantGucSupport.CURRENT_TENANT_GUC + "', ?1, true), "
                    + "set_config('" + TenantGucSupport.LEGACY_TENANT_GUC + "', ?1, true)")
            .setParameter(1, tenantId.toString())
            .getSingleResult();
    }

    private void applyRuntimeRole() {
        try {
            Boolean canSetRole = (Boolean) entityManager.createNativeQuery(
                    "SELECT (r.rolsuper OR pg_has_role(current_user, 'openerp_app', 'MEMBER')) "
                        + "AND EXISTS (SELECT 1 FROM pg_roles app WHERE app.rolname = 'openerp_app') "
                        + "FROM pg_roles r WHERE r.rolname = current_user")
                .getSingleResult();
            if (Boolean.TRUE.equals(canSetRole)) {
                entityManager.createNativeQuery("SET LOCAL ROLE openerp_app").executeUpdate();
            }
        } catch (RuntimeException e) {
            // FORCE RLS still applies to the owner; failing to switch roles is a
            // defense-in-depth downgrade, not a request failure.
            LOG.debugf("Tenant runtime role was not applied: %s", e.getMessage());
        }
    }

    private void rollbackQuietly() {
        try {
            userTransaction.rollback();
        } catch (Exception ignored) {
            // No active transaction.
        }
    }

    private boolean isMutation(String method) {
        return "POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method)
            || "PATCH".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method);
    }

    private void abort(ContainerRequestContext requestContext, int status, String code, String message,
                       Map<String, Object> params) {
        requestContext.abortWith(Response.status(status)
            .type(MediaType.APPLICATION_JSON)
            .entity(new ApiErrorResponse(code, message, params))
            .build());
    }
}
