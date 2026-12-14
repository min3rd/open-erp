package com.vn9melody.openerp.modules.plugin.resource;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.context.SecurityContextService;
import com.vn9melody.openerp.core.context.UserSecurityContext;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.runtime.PluginInternalCommandPaths;
import com.vn9melody.openerp.modules.plugin.service.PluginRuntimeGatewayService;
import jakarta.inject.Inject;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriBuilder;
import jakarta.ws.rs.core.UriInfo;
import java.util.UUID;

/**
 * Tenant runtime gateway (TASK-340): forwards requests to the plugin container
 * bound to an ACTIVE installation. Access is gated by the tenant ledger
 * (entitlement + lifecycle state), not by core permissions, so every tenant
 * user reaching an embedded plugin UI can call it.
 */
@Path("/api/v1/plugins/runtime/{pluginKey}")
public class PluginRuntimeGatewayResource {

    @Inject
    SecurityContextService securityContextService;

    @Inject
    PluginRuntimeGatewayService gatewayService;

    @Context
    UriInfo uriInfo;

    @Context
    HttpHeaders httpHeaders;

    @GET
    @Path("/{path:.*}")
    public Response get(@PathParam("pluginKey") String pluginKey) {
        return forward(pluginKey, "GET", uriInfo.getPathParameters().getFirst("path"), null, null);
    }

    @POST
    @Path("/{path:.*}")
    public Response post(@PathParam("pluginKey") String pluginKey, byte[] body,
                         @HeaderParam("Content-Type") String contentType) {
        return forward(pluginKey, "POST", uriInfo.getPathParameters().getFirst("path"), contentType, body);
    }

    @PUT
    @Path("/{path:.*}")
    public Response put(@PathParam("pluginKey") String pluginKey, byte[] body,
                        @HeaderParam("Content-Type") String contentType) {
        return forward(pluginKey, "PUT", uriInfo.getPathParameters().getFirst("path"), contentType, body);
    }

    @PATCH
    @Path("/{path:.*}")
    public Response patch(@PathParam("pluginKey") String pluginKey, byte[] body,
                          @HeaderParam("Content-Type") String contentType) {
        return forward(pluginKey, "PATCH", uriInfo.getPathParameters().getFirst("path"), contentType, body);
    }

    @DELETE
    @Path("/{path:.*}")
    public Response delete(@PathParam("pluginKey") String pluginKey) {
        return forward(pluginKey, "DELETE", uriInfo.getPathParameters().getFirst("path"), null, null);
    }

    private Response forward(String pluginKey, String method, String path, String contentType, byte[] body) {
        // HANDOFF-S21-026 M-10: dispatch-only command paths (and unsafe
        // traversal/double-slash shapes) are rejected before any auth, token
        // lookup, asset shortcut or ledger access. Only the Core dispatcher may
        // reach the target applier, through forwardInternalCommand.
        if (PluginInternalCommandPaths.isForbidden(pluginKey, path)) {
            throw new ApiException(403, PluginErrorCode.PLUGIN_RUNTIME_PATH_FORBIDDEN,
                    "The internal command path is dispatch-only");
        }
        String pluginToken = uriInfo.getQueryParameters().getFirst("plugin_token");
        if (pluginToken == null || pluginToken.isBlank()) {
            pluginToken = httpHeaders.getHeaderString("X-Plugin-Token");
        }
        if (pluginToken == null || pluginToken.isBlank()) {
            String referer = httpHeaders.getHeaderString("Referer");
            if (referer != null) {
                int index = referer.indexOf("plugin_token=");
                if (index >= 0) {
                    String value = referer.substring(index + "plugin_token=".length());
                    int amp = value.indexOf('&');
                    if (amp >= 0) {
                        value = value.substring(0, amp);
                    }
                    pluginToken = java.net.URLDecoder.decode(value, java.nio.charset.StandardCharsets.UTF_8);
                }
            }
        }
        if (pluginToken == null || pluginToken.isBlank()) {
            var cookie = httpHeaders.getCookies().get("plugin_token");
            if (cookie != null) {
                pluginToken = cookie.getValue();
            }
        }
        UUID tenantId = null;
        UUID userId = null;
        java.util.Set<String> permissions = java.util.Set.of();
        java.util.Set<String> roles = java.util.Set.of();
        java.util.Set<UUID> roleIds = java.util.Set.of();
        java.util.Set<UUID> branchIds = java.util.Set.of();
        // TASK-433: pre-signed downloads bypass the bearer gate. The plugin itself
        // verifies the HMAC signature + TTL against its own secret and resolves the
        // document strictly inside the tenant context sent below, so a leaked link
        // cannot cross tenants or outlive its short expiry.
        String signedTenantId = uriInfo.getQueryParameters().getFirst("tenant_id");
        String signedPath = path == null ? "" : path;
        boolean signedPassthrough = "GET".equals(method)
            && signedTenantId != null && !signedTenantId.isBlank()
            && uriInfo.getQueryParameters().containsKey("sig")
            && signedPath.contains("/signed-documents/");
        if (signedPassthrough) {
            try {
                tenantId = UUID.fromString(signedTenantId);
            } catch (IllegalArgumentException e) {
                return Response.status(Response.Status.UNAUTHORIZED)
                    .type(MediaType.APPLICATION_JSON)
                    .entity("{\"success\":false,\"code\":\"PLUGIN_RUNTIME_TOKEN_INVALID\"}").build();
            }
        } else if (pluginToken == null || pluginToken.isBlank()) {
            UserSecurityContext context = securityContextService.getCurrentContext();
            tenantId = context.tenantId();
            userId = context.userId();
            permissions = context.functionalPermissions();
            roles = context.roleCodes();
            roleIds = context.roleIds();
            branchIds = context.effectiveBranchIds();
        }
        PluginRuntimeGatewayService.GatewayResponse result = gatewayService.forward(
                tenantId, userId, permissions, roles, roleIds, branchIds, pluginKey, pluginToken, method, path,
                UriBuilder.fromUri(uriInfo.getRequestUri()).replaceQueryParam("plugin_token")
                        .build().getRawQuery(),
                contentType, body);
        Response.ResponseBuilder builder = Response.status(result.status());
        if (result.contentType() != null && !result.contentType().isBlank()) {
            builder.type(result.contentType());
        }
        if (result.headers() != null) {
            result.headers().forEach(builder::header);
        }
        if (result.contentType() != null && result.contentType().toLowerCase().startsWith("text/html")) {
            builder.header("Cache-Control", "no-store, no-cache, must-revalidate");
            builder.header("Pragma", "no-cache");
        }
        return builder.entity(result.body() == null ? new byte[0] : result.body()).build();
    }
}
