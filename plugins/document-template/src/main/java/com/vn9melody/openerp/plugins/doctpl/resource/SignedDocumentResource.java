package com.vn9melody.openerp.plugins.doctpl.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.api.ErrorCode;
import com.vn9melody.openerp.plugin.sdk.runtime.PublicModuleEndpoint;
import com.vn9melody.openerp.plugin.sdk.runtime.TenantContext;
import com.vn9melody.openerp.plugins.doctpl.service.OutputService;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import io.smallrye.common.annotation.Blocking;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Map;
import java.util.UUID;

/**
 * Signed download passthrough owned by the plugin (Sprint 22 / DES-API-S22-001
 * §7.1). The tenant is taken from the authenticated {@link TenantContext}
 * (never from a query parameter); when the caller holds a PUBLIC_SURFACE
 * Bearer token its {@code scope_ref} must match the signed path token. The
 * resource verifies the canonical HMAC + TTL + tenant before streaming the blob.
 */
@PublicModuleEndpoint
@Blocking
@Path("/api/v1/doctpl/signed-documents")
public class SignedDocumentResource {

    @Inject
    OutputService outputs;

    @Inject
    TenantContext context;

    @GET
    @Path("/{token}")
    @Produces(MediaType.APPLICATION_OCTET_STREAM)
    public Response download(@PathParam("token") String token,
                             @QueryParam("sig") String signature, @QueryParam("exp") String expires) {
        UUID tenantId = context.tenantId();
        if (tenantId == null) {
            throw new ApiException(401, ErrorCode.TENANT_CONTEXT_REQUIRED,
                    "Tenant context is required");
        }
        if (context.publicSurface()) {
            String scope = context.publicScopeRef();
            if (scope == null || !scope.equals(token)) {
                throw new ApiException(403, ErrorCode.PUBLIC_SURFACE_SCOPE_FORBIDDEN,
                        "Public surface scope does not match the requested document",
                        Map.of("module", "document-template"));
            }
        }
        OutputService.DownloadResult result =
                outputs.downloadSigned(tenantId.toString(), token, signature, expires);
        return Response.ok(result.bytes())
                .type(MediaType.APPLICATION_OCTET_STREAM)
                .header("Content-Disposition", "attachment; filename*=UTF-8''" + encode(result.fileName()))
                .header("X-Content-Type-Options", "nosniff")
                .header("Cache-Control", "private, no-store")
                .build();
    }

    private static String encode(String value) {
        return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8)
                .replace("+", "%20");
    }
}
