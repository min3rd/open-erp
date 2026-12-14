package com.vn9melody.openerp.modules.eventhub.crossplugin;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiResponse;
import com.vn9melody.openerp.core.enums.PlatformAdminRole;
import com.vn9melody.openerp.modules.platform.api.PlatformErrorCode;
import com.vn9melody.openerp.modules.platform.resource.BasePlatformResource;
import com.vn9melody.openerp.modules.platform.service.PlatformActor;
import io.smallrye.common.annotation.Blocking;
import io.vertx.core.http.HttpServerRequest;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.UUID;

/**
 * Platform administration endpoint for controlled cross-plugin write ops replay
 * / reconciliation (CONF-S21-001 1.3 M-12 Option B / DES-ARCH 0.12 §16.11).
 *
 * <p>Restricted strictly to {@link PlatformAdminRole#SUPER_ADMIN}. Returns the
 * standard Single Resource Response envelope (Archetype 1).</p>
 */
@Path("/api/v1/platform/cross-plugin-writes")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
public class PlatformCrossPluginWriteReplayResource extends BasePlatformResource {

    @Inject
    CrossPluginWriteOpsReplayService replayService;

    @Context
    ContainerRequestContext requestContext;

    @Context
    HttpServerRequest serverRequest;

    @Context
    HttpHeaders headers;

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record OpsReplayRequest(
            UUID tenantId,
            boolean inboxAlreadyApplied,
            String existingAggregateId,
            String reason) {
    }

    @POST
    @Path("/{eventId}/replay")
    public Response replay(@PathParam("eventId") UUID eventId,
                           @HeaderParam("X-Request-Id") String requestId,
                           @HeaderParam("X-Trace-Id") String traceHeader,
                           OpsReplayRequest request) {
        PlatformActor actor = actor(requestContext, serverRequest, headers);
        if (actor.role != PlatformAdminRole.SUPER_ADMIN) {
            throw new ApiException(403, PlatformErrorCode.PLATFORM_ACCESS_DENIED,
                    "Cross-plugin write ops replay requires SUPER_ADMIN");
        }
        if (request == null || request.tenantId() == null) {
            throw new ApiException(400, CrossPluginWriteCode.CROSS_PLUGIN_WRITE_INVALID_REQUEST,
                    "tenant_id is required in request body");
        }
        String actorId = actor.email != null && !actor.email.isBlank()
                ? actor.email.trim() : "platform:" + actor.userId;
        String traceId = requestId != null && !requestId.isBlank() ? requestId : traceHeader;
        CrossPluginWriteOpsReplayService.OpsReplayResult result = replayService.replay(
                request.tenantId(), eventId, request.inboxAlreadyApplied(),
                request.existingAggregateId(), request.reason(), actorId, traceId);
        return Response.ok(ApiResponse.success(
                CrossPluginWriteCode.CROSS_PLUGIN_WRITE_OPS_REPLAY_COMPLETED,
                "Cross-plugin write ops replay completed.", result)).build();
    }
}
