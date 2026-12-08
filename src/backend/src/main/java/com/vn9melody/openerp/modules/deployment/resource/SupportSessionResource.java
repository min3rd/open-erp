package com.vn9melody.openerp.modules.deployment.resource;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiResponse;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.modules.deployment.dto.SupportSessionData;
import com.vn9melody.openerp.modules.deployment.dto.SupportSessionRequest;
import com.vn9melody.openerp.modules.deployment.service.SupportSessionService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Sprint 20 / TASK-589: support session CLI/internal API. Caddy blocks this
 * path from the public Internet; the bootstrap secret is mandatory.
 */
@Blocking
@Path("/api/v1/internal/support/sessions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SupportSessionResource {

    @Inject
    SupportSessionService supportSessionService;

    @ConfigProperty(name = "openerp.bootstrap.secret")
    Optional<String> bootstrapSecret;

    @ConfigProperty(name = "openerp.bootstrap.secret-file")
    Optional<String> bootstrapSecretFile;

    @POST
    public Response enable(SupportSessionRequest request,
                           @HeaderParam("X-OPENERP-BOOTSTRAP-SECRET") String secretHeader) {
        validate(secretHeader);
        SupportSessionData data = supportSessionService.enable(
            request == null ? null : request.ttlSeconds(),
            request == null ? null : request.reason(),
            request == null ? null : request.operator());
        return Response.ok(ApiResponse.success(ErrorCode.SUPPORT_SESSION_ENABLED,
            "Support session enabled.", data)).build();
    }

    @DELETE
    @Path("/current")
    public Response disable(@HeaderParam("X-OPENERP-BOOTSTRAP-SECRET") String secretHeader) {
        validate(secretHeader);
        supportSessionService.disable();
        return Response.ok(ApiResponse.success(ErrorCode.SUPPORT_SESSION_DISABLED,
            "Support session disabled.", null)).build();
    }

    @GET
    @Path("/current")
    public Response current(@HeaderParam("X-OPENERP-BOOTSTRAP-SECRET") String secretHeader) {
        validate(secretHeader);
        SupportSessionData data = supportSessionService.current();
        return Response.ok(ApiResponse.success(ErrorCode.SUPPORT_SESSION_STATUS_SUCCESS,
            "Support session status retrieved.", data)).build();
    }

    private void validate(String provided) {
        String expected = resolve();
        if (expected == null || provided == null
                || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                provided.trim().getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(401, ErrorCode.SETUP_BOOTSTRAP_SECRET_INVALID,
                "Bootstrap secret is invalid");
        }
    }

    private String resolve() {
        String secret = bootstrapSecret.orElse("");
        String secretFile = bootstrapSecretFile.orElse("");
        if (!secret.isBlank()) {
            return secret.trim();
        }
        if (!secretFile.isBlank()) {
            try {
                return Files.readString(java.nio.file.Path.of(secretFile),
                    StandardCharsets.UTF_8).trim();
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }
}
