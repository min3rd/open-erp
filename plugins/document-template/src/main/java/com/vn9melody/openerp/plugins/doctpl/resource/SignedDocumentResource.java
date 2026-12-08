package com.vn9melody.openerp.plugins.doctpl.resource;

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

/**
 * Signed download passthrough owned by the plugin. Core only checks the
 * {@code /signed-documents/} path marker; this resource verifies the canonical
 * HMAC + TTL and tenant before streaming the blob.
 */
@Blocking
@Path("/api/v1/doctpl/signed-documents")
public class SignedDocumentResource {

    @Inject
    OutputService outputs;

    @GET
    @Path("/{token}")
    @Produces(MediaType.APPLICATION_OCTET_STREAM)
    public Response download(@PathParam("token") String token, @QueryParam("tenant_id") String tenantId,
                             @QueryParam("sig") String signature, @QueryParam("exp") String expires) {
        OutputService.DownloadResult result = outputs.downloadSigned(tenantId, token, signature, expires);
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
