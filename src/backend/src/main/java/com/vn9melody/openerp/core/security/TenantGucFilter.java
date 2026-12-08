package com.vn9melody.openerp.core.security;

import com.vn9melody.openerp.core.api.ApiErrorResponse;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.context.TenantRequestContext;
import com.vn9melody.openerp.core.datasource.ReadWriteRoutingService;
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
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Binds the authenticated tenant to the request transaction (ADR-S19-001).
 *
 * <p>Mechanism A implemented as a request/response filter pair: the request
 * filter validates the bearer token, starts the JTA transaction, applies the
 * tenant GUC and the non-owner runtime role before any resource code runs.
 * Blocking resource methods (the supported path in this codebase) execute on
 * the same worker thread and join that transaction. The response filter
 * commits on success and rolls back on errors; both paths clear the
 * transaction-local GUC.</p>
 *
 * <p>Platform/auth/public/internal/plugin-runtime surfaces are allowlisted and
 * never receive a tenant GUC. A tenant request without a tenant claim fails
 * closed with {@code TENANT_CONTEXT_REQUIRED} before a query can run.</p>
 */
@Provider
@ApplicationScoped
@Blocking
@Priority(Priorities.AUTHENTICATION + 5)
public class TenantGucFilter implements ContainerRequestFilter, ContainerResponseFilter {

    private static final Logger LOG = Logger.getLogger(TenantGucFilter.class);
    private static final String TX_TENANT_PROPERTY = "openerp.tenant.guc.tx.tenant";
    private static final String TX_MUTATION_PROPERTY = "openerp.tenant.guc.tx.mutation";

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

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(requestContext.getMethod())) {
            return;
        }
        // Sprint 20 / FEAT-68 D-03: PluginInProcessGateFilter is the single
        // authentication point for in-process plugin requests. It sets the
        // immutable dispatch property after verifying the token and ledger.
        // This filter must not demand a second Bearer token or open a request
        // transaction/GUC; the plugin data executor owns its own connection,
        // tenant GUC and tenant role. Fail closed when the property exists but
        // the verified identity is incomplete.
        Object dispatch = requestContext.getProperty("openerp.plugin.inprocess.dispatch");
        if (Boolean.TRUE.equals(dispatch)) {
            String tenantProperty = stringProperty(requestContext, "openerp.plugin.inprocess.tenant-id");
            if (tenantProperty == null || tenantProperty.isBlank()) {
                abort(requestContext, 401, ErrorCode.UNAUTHORIZED.name(),
                    "In-process plugin identity is missing", null);
                return;
            }
            return;
        }
        String path = TenantRequestPolicy.normalize(requestContext.getUriInfo().getPath());
        if (TenantRequestPolicy.isWhitelisted(path, requestContext.getMethod())) {
            return;
        }

        AccessTokenVerifier.VerifiedAccessToken token;
        try {
            token = accessTokenVerifier.verifyBearer(requestContext.getHeaderString(HttpHeaders.AUTHORIZATION));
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

    private String stringProperty(ContainerRequestContext requestContext, String name) {
        Object value = requestContext.getProperty(name);
        return value instanceof String text ? text : null;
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
                       java.util.Map<String, Object> params) {
        requestContext.abortWith(Response.status(status)
            .type(MediaType.APPLICATION_JSON)
            .entity(new ApiErrorResponse(code, message, params))
            .build());
    }
}
