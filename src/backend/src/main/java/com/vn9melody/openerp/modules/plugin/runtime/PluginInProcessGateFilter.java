package com.vn9melody.openerp.modules.plugin.runtime;

import com.vn9melody.openerp.core.api.ApiErrorResponse;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.context.TenantRequestContext;
import com.vn9melody.openerp.core.security.AccessTokenVerifier;
import com.vn9melody.openerp.core.security.JwtTokenService;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.gateway.PluginDataProtocolRetirement;
import com.vn9melody.openerp.modules.plugin.runtime.PluginInternalCommandPaths.RetiredDataPath;
import io.smallrye.common.annotation.Blocking;
import io.smallrye.jwt.auth.principal.ParseException;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriBuilder;
import jakarta.ws.rs.ext.Provider;
import java.time.Duration;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.jboss.logging.Logger;

/**
 * Sprint 20 / FEAT-68 (TASK-591, D-01/D-03): single authentication point for
 * in-process plugin requests.
 *
 * <p>Matches {@code /api/v1/plugins/runtime/{pluginKey}/...}, verifies the
 * Core tenant JWT, plugin runtime token or plugin service token, checks the
 * tenant plugin ledger, then rewrites the URI to the plugin's own JAX-RS path
 * inside the same JVM. {@code TenantGucFilter} sees the immutable dispatch
 * property and returns early; the SDK in-process context filter populates the
 * plugin {@code TenantContext} from the properties set here. The gate never
 * trusts {@code X-Tenant-Id}/{@code X-User-Id}/{@code X-Permission} headers.</p>
 */
@Provider
@PreMatching
@ApplicationScoped
@Blocking
@Priority(Priorities.AUTHENTICATION)
public class PluginInProcessGateFilter implements ContainerRequestFilter {

    private static final Logger LOG = Logger.getLogger(PluginInProcessGateFilter.class);
    private static final String PREFIX = "api/v1/plugins/runtime/";

    public static final String DISPATCH_PROPERTY = "openerp.plugin.inprocess.dispatch";
    public static final String KEY_PROPERTY = "openerp.plugin.inprocess.key";
    public static final String TENANT_PROPERTY = "openerp.plugin.inprocess.tenant-id";
    public static final String USER_PROPERTY = "openerp.plugin.inprocess.user-id";
    public static final String ROLES_PROPERTY = "openerp.plugin.inprocess.roles";
    public static final String ROLE_IDS_PROPERTY = "openerp.plugin.inprocess.role-ids";
    public static final String PERMISSIONS_PROPERTY = "openerp.plugin.inprocess.permissions";
    public static final String BRANCH_IDS_PROPERTY = "openerp.plugin.inprocess.branch-ids";
    public static final String PLATFORM_PROPERTY = "openerp.plugin.inprocess.platform";
    public static final String SERVICE_TOKEN_PROPERTY = "openerp.plugin.inprocess.service-token";
    public static final String BOOTSTRAP_PROPERTY = "openerp.plugin.inprocess.bootstrap";

    @Inject
    AccessTokenVerifier accessTokenVerifier;

    @Inject
    JwtTokenService jwtTokenService;

    @Inject
    TenantRequestContext tenantRequestContext;

    @ConfigProperty(name = "openerp.plugin.runtime.mode", defaultValue = "container")
    String runtimeMode;

    @ConfigProperty(name = "openerp.platform.system-tenant-id",
            defaultValue = "00000000-0000-0000-0000-000000000001")
    String systemTenantId;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String path = stripLeading(requestContext.getUriInfo().getPath());
        // B6: retired/deleted REST data endpoints are rejected before JAX-RS
        // method matching. An unmatched POST/PUT would otherwise degrade into
        // a misleading 405 instead of an explicit 410/404. This runs in every
        // runtime mode; the A1–A9 control-plane paths are not matched by the
        // retired patterns and keep their existing behaviour.
        RetiredDataPath retired = PluginInternalCommandPaths.retiredDataDisposition(path);
        if (retired == RetiredDataPath.ENTITY_WRITE_PROXY_RETIRED) {
            abort(requestContext, 410, PluginDataProtocolRetirement.ENTITY_WRITE_PROXY_RETIRED,
                "The internal entity-write proxy has been retired; use gRPC or Kafka for cross-plugin data");
            return;
        }
        if (retired == RetiredDataPath.REMOVED_ENDPOINT) {
            abort(requestContext, 404, ErrorCode.NOT_FOUND.name(),
                "The requested REST data endpoint has been removed");
            return;
        }
        if (!"inprocess".equalsIgnoreCase(runtimeMode)) {
            return;
        }
        if (!path.startsWith(PREFIX)) {
            return;
        }
        String remainder = path.substring(PREFIX.length());
        int slash = remainder.indexOf('/');
        String pluginKey = slash < 0 ? remainder : remainder.substring(0, slash);
        String rest = slash < 0 ? "" : remainder.substring(slash + 1);
        if (pluginKey.isBlank() || !pluginKey.matches("[a-z0-9-]+")) {
            abort(requestContext, 404, PluginErrorCode.PLUGIN_INPROCESS_NOT_BUNDLED,
                    "Plugin is not part of the on-premise bundle");
            return;
        }

        // HANDOFF-S21-026 M-10/S-35: the dispatch-only command path is rejected
        // before the public-asset shortcut and before authentication, so a
        // user/runtime token can never reach the target applier through the
        // in-process gate. Traversal/double-slash shapes fail closed too.
        if (PluginInternalCommandPaths.isForbidden(pluginKey, rest)) {
            abort(requestContext, 403, PluginErrorCode.PLUGIN_RUNTIME_PATH_FORBIDDEN,
                    "The internal command path is dispatch-only");
            return;
        }

        boolean asset = !rest.isBlank() && !rest.startsWith("api/") && !rest.startsWith("internal/");
        // Static UI assets are public code, not tenant data. API/internal paths
        // always require an authenticated identity (D-03).
        if (asset) {
            rewrite(requestContext, "plugins-runtime/" + pluginKey + "/" + rest, false);
            return;
        }

        Identity identity;
        try {
            identity = authenticate(requestContext, pluginKey);
        } catch (ApiException e) {
            abort(requestContext, e.getStatusCode(), e.getCode(), e.getMessage(), e.getParams());
            return;
        }

        boolean bootstrap = rest.startsWith("internal/tenant/bootstrap")
                || rest.startsWith("internal/plugins/" + pluginKey + "/tenant/bootstrap");
        // The ledger check is blocking and therefore runs in
        // PluginInProcessLedgerFilter on a worker thread. This pre-matching
        // filter must stay non-blocking (it runs on the IO thread).
        requestContext.setProperty(BOOTSTRAP_PROPERTY, bootstrap);

        boolean platform = identity.tenantId().toString().equals(systemTenantId) || identity.platform();
        tenantRequestContext.setTenantId(identity.tenantId());
        tenantRequestContext.setUserId(identity.userId());
        tenantRequestContext.setPlatformToken(platform);
        String serviceToken = jwtTokenService.generatePluginServiceToken(identity.tenantId(), pluginKey,
                platform ? "SYSTEM" : "TENANT", Duration.ofMinutes(5));
        requestContext.setProperty(DISPATCH_PROPERTY, Boolean.TRUE);
        requestContext.setProperty(KEY_PROPERTY, pluginKey);
        requestContext.setProperty(TENANT_PROPERTY, identity.tenantId().toString());
        requestContext.setProperty(USER_PROPERTY, identity.userId() == null ? "" : identity.userId().toString());
        requestContext.setProperty(ROLES_PROPERTY, csv(identity.roles()));
        requestContext.setProperty(ROLE_IDS_PROPERTY, uuidCsv(identity.roleIds()));
        requestContext.setProperty(PERMISSIONS_PROPERTY, csv(identity.permissions()));
        requestContext.setProperty(BRANCH_IDS_PROPERTY, uuidCsv(identity.branchIds()));
        requestContext.setProperty(PLATFORM_PROPERTY, platform || identity.platform());
        requestContext.setProperty(SERVICE_TOKEN_PROPERTY, serviceToken);

        String target;
        if (bootstrap) {
            // D-01: canonical path owned by the plugin. The external in-process
            // shape is /api/v1/plugins/runtime/{key}/internal/tenant/bootstrap.
            target = "internal/plugins/" + pluginKey + "/tenant/bootstrap";
        } else {
            target = rest;
        }
        rewrite(requestContext, target, true);
        LOG.debugf("INPROCESS_GATE plugin=%s tenant=%s target=%s", pluginKey, identity.tenantId(), target);
    }

    private Identity authenticate(ContainerRequestContext requestContext, String pluginKey) {
        String serviceToken = requestContext.getHeaderString("X-Plugin-Service-Token");
        if (serviceToken != null && !serviceToken.isBlank()) {
            return fromServiceToken(serviceToken, pluginKey);
        }
        String pluginToken = requestContext.getUriInfo().getQueryParameters().getFirst("plugin_token");
        if (pluginToken == null || pluginToken.isBlank()) {
            pluginToken = requestContext.getHeaderString("X-Plugin-Token");
        }
        if (pluginToken != null && !pluginToken.isBlank()) {
            return fromRuntimeToken(pluginToken, pluginKey);
        }
        String authorization = requestContext.getHeaderString(HttpHeaders.AUTHORIZATION);
        if (authorization != null && !authorization.isBlank()) {
            AccessTokenVerifier.VerifiedAccessToken token = accessTokenVerifier.verifyBearer(authorization);
            if (token.isPlatformToken()) {
                throw new ApiException(403, PluginErrorCode.PLUGIN_RUNTIME_TOKEN_INVALID,
                        "Platform tokens cannot access tenant plugin endpoints");
            }
            if (token.tenantId() == null) {
                throw new ApiException(401, "TENANT_CONTEXT_REQUIRED",
                        "Tenant context is required for this operation");
            }
            // BUG-317: preserve the verified access-token roles and functional
            // permissions. Dropping them made every Bearer plugin call 403 even
            // when the token carried the required permission. The plugin still
            // authorizes against these permissions only; the token signature and
            // tenant claim were verified above.
            Set<String> roles = token.role() == null || token.role().isBlank()
                    ? Set.of() : Set.of(token.role());
            return new Identity(token.tenantId(), token.userId(), roles, Set.of(),
                    token.permissions(), Set.of(), false);
        }
        throw new ApiException(401, "UNAUTHORIZED", "Plugin request requires a valid tenant or service token");
    }

    private Identity fromServiceToken(String token, String pluginKey) {
        try {
            JsonWebToken jwt = jwtTokenService.parseToken(token);
            if (!JwtTokenService.TYPE_PLUGIN_SERVICE.equals(jwt.getClaim("type"))) {
                throw new ApiException(401, "UNAUTHORIZED", "Invalid plugin service token");
            }
            // HANDOFF-S21-026 S-35: a dispatch token is valid only on the
            // dispatch-only path, which this gate rejects above. Rejecting the
            // audience here prevents replaying it against other internal paths.
            if (claimContains(jwt.getClaim("aud"), JwtTokenService.AUD_PLUGIN_DISPATCH)
                    || jwt.getClaim("dispatch_scope") != null) {
                throw new ApiException(401, "UNAUTHORIZED",
                        "Dispatch tokens are not accepted by the in-process gate");
            }
            String tokenKey = jwt.getClaim("plugin_key");
            String tenant = jwt.getClaim("tenant_id");
            if (tokenKey == null || !tokenKey.equals(pluginKey) || tenant == null) {
                throw new ApiException(401, "UNAUTHORIZED", "Plugin service token does not match this plugin");
            }
            Object scopeClaim = jwt.getClaim("scope");
            return new Identity(UUID.fromString(tenant), null, Set.of(), Set.of(), Set.of(), Set.of(),
                    "SYSTEM".equalsIgnoreCase(String.valueOf(scopeClaim)));
        } catch (ParseException e) {
            throw new ApiException(401, "UNAUTHORIZED", "Plugin service token is expired or invalid");
        } catch (IllegalArgumentException e) {
            throw new ApiException(401, "UNAUTHORIZED", "Plugin service token tenant is invalid");
        }
    }

    private Identity fromRuntimeToken(String token, String pluginKey) {
        try {
            JsonWebToken jwt = jwtTokenService.parseToken(token);
            if (!JwtTokenService.TYPE_PLUGIN_RUNTIME.equals(jwt.getClaim("type"))) {
                throw new ApiException(401, PluginErrorCode.PLUGIN_RUNTIME_TOKEN_INVALID,
                        "Invalid plugin runtime token");
            }
            String tokenKey = jwt.getClaim("plugin_key");
            String tenant = jwt.getClaim("tenant_id");
            if (tokenKey == null || !tokenKey.equals(pluginKey) || tenant == null) {
                throw new ApiException(401, PluginErrorCode.PLUGIN_RUNTIME_TOKEN_INVALID,
                        "Plugin runtime token does not match this plugin");
            }
            String subject = jwt.getSubject();
            UUID userId = subject == null || subject.isBlank() ? null : UUID.fromString(subject);
            return new Identity(UUID.fromString(tenant), userId,
                    stringSet(jwt.getClaim("roles")), Set.of(),
                    stringSet(jwt.getClaim("permissions")), Set.of(), false);
        } catch (ParseException e) {
            throw new ApiException(401, PluginErrorCode.PLUGIN_RUNTIME_TOKEN_INVALID,
                    "Plugin runtime token is expired or invalid");
        } catch (IllegalArgumentException e) {
            throw new ApiException(401, PluginErrorCode.PLUGIN_RUNTIME_TOKEN_INVALID,
                    "Plugin runtime token is invalid");
        }
    }

    private void rewrite(ContainerRequestContext requestContext, String target, boolean stripPluginToken) {
        UriBuilder builder = UriBuilder.fromUri(requestContext.getUriInfo().getBaseUri())
                .path(target)
                .replaceQuery(requestContext.getUriInfo().getRequestUri().getRawQuery());
        if (stripPluginToken) {
            builder.replaceQueryParam("plugin_token");
        }
        requestContext.setRequestUri(requestContext.getUriInfo().getBaseUri(), builder.build());
    }

    private void abort(ContainerRequestContext requestContext, int status, String code, String message) {
        abort(requestContext, status, code, message, null);
    }

    private void abort(ContainerRequestContext requestContext, int status, String code, String message,
                       java.util.Map<String, Object> params) {
        requestContext.abortWith(Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ApiErrorResponse(code, message, params))
                .build());
    }

    private static String stripLeading(String path) {
        int index = 0;
        while (index < path.length() && path.charAt(index) == '/') {
            index++;
        }
        return path.substring(index);
    }

    private static String csv(Set<String> values) {
        return values == null ? "" : String.join(",", values);
    }

    private static String uuidCsv(Set<UUID> values) {
        return values == null ? "" : values.stream().map(UUID::toString).sorted()
                .collect(Collectors.joining(","));
    }

    private static boolean claimContains(Object claim, String expected) {
        if (claim == null) {
            return false;
        }
        if (claim instanceof jakarta.json.JsonString json) {
            return expected.equals(json.getString());
        }
        if (claim instanceof Collection<?> values) {
            return values.stream().anyMatch(value -> expected.equals(
                    value instanceof jakarta.json.JsonString json ? json.getString()
                            : String.valueOf(value)));
        }
        if (claim instanceof String text) {
            return java.util.Arrays.stream(text.split(","))
                    .map(String::trim)
                    .anyMatch(expected::equals);
        }
        return expected.equals(String.valueOf(claim));
    }

    private static Set<String> stringSet(Object claim) {
        if (claim instanceof jakarta.json.JsonString json) {
            return Set.of(json.getString());
        }
        if (claim instanceof Collection<?> values) {
            return values.stream()
                    .map(value -> value instanceof jakarta.json.JsonString json
                            ? json.getString() : String.valueOf(value))
                    .map(String::trim)
                    .filter(item -> !item.isEmpty())
                    .collect(Collectors.toUnmodifiableSet());
        }
        if (claim instanceof String text && !text.isBlank()) {
            return java.util.Arrays.stream(text.split(","))
                    .map(String::trim)
                    .filter(item -> !item.isEmpty())
                    .collect(Collectors.toUnmodifiableSet());
        }
        return Set.of();
    }

    private record Identity(UUID tenantId, UUID userId, Set<String> roles, Set<UUID> roleIds,
                            Set<String> permissions, Set<UUID> branchIds, boolean platform) {}
}
