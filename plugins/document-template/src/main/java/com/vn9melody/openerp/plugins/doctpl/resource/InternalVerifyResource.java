package com.vn9melody.openerp.plugins.doctpl.resource;

import com.vn9melody.openerp.plugin.sdk.api.ApiResponse;
import com.vn9melody.openerp.plugins.doctpl.api.DocumentTemplateErrorCode;
import com.vn9melody.openerp.plugins.doctpl.dto.DocumentTemplateDtos;
import com.vn9melody.openerp.plugins.doctpl.service.OutputService;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import io.smallrye.common.annotation.Blocking;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/**
 * Service-to-service QR verification entry used by the Core public route.
 * Tenant isolation comes from the core-forwarded X-Tenant-Id header, never
 * from the token payload.
 */
@Blocking
@Path("/api/v1/doctpl/internal")
@Produces(MediaType.APPLICATION_JSON)
public class InternalVerifyResource {

    @Inject
    OutputService outputs;

    @GET
    @Path("/verify/{token}")
    public ApiResponse<DocumentTemplateDtos.QrVerifyResultDto> verify(@PathParam("token") String token) {
        return ApiResponse.success(DocumentTemplateErrorCode.QR_VERIFY_SUCCESS,
                "QR token verified.", outputs.verify(token));
    }
}
