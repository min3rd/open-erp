package com.vn9melody.openerp.modules.plugin.db.health;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiResponse;
import com.vn9melody.openerp.core.enums.PlatformAdminRole;
import com.vn9melody.openerp.modules.platform.api.PlatformErrorCode;
import com.vn9melody.openerp.modules.platform.resource.BasePlatformResource;
import com.vn9melody.openerp.modules.platform.service.PlatformActor;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbApiException;
import com.vn9melody.openerp.modules.plugin.db.backup.PluginDbInternalAuth;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbHealthRecorded;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbHealthReportRequest;
import com.vn9melody.openerp.modules.plugin.db.metrics.PluginDbPlatformAccessAudit;
import io.smallrye.common.annotation.Blocking;
import io.vertx.core.http.HttpServerRequest;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Map;
import java.util.UUID;

/**
 * Plugin DB health API (DES-API-S21-001 0.8 section 12). The internal push
 * takes the tenant from the authenticated service token; the platform list
 * aggregates the latest report and marks stale rows {@code UNKNOWN}.
 *
 * <p>Internal and platform surfaces use distinct class-level paths matching
 * {@code PluginDbConnectionResource} so JAX-RS routing never shadows
 * {@code /api/v1/platform/plugins/*} or {@code /api/v1/internal/plugin-db/*}.</p>
 */
@Path("/api/v1/internal/plugin-db")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
public class PluginDbHealthResource {

    @Inject
    PluginDbInternalAuth internalAuth;

    @Inject
    PluginDbHealthService healthService;

    @PUT
    @Path("/{pluginKey}/health")
    public Response push(@PathParam("pluginKey") String pluginKey,
                         @HeaderParam(HttpHeaders.AUTHORIZATION) String authorization,
                         @HeaderParam("X-Plugin-Service-Token") String serviceToken,
                         PluginDbHealthReportRequest request) {
        PluginDbInternalAuth.ServiceIdentity identity =
                internalAuth.require(pluginKey, authorization, serviceToken);
        PluginDbHealthRecorded recorded = healthService.push(identity.tenantId(),
                identity.pluginKey(), request, identity.actor());
        return Response.ok(ApiResponse.success(
                PluginErrorCode.PLUGIN_DB_HEALTH_RECORDED,
                "Health recorded.", recorded)).build();
    }
}

@Path("/api/v1/platform/plugins")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
class PluginDbPlatformHealthResource extends BasePlatformResource {

    @Inject
    PluginDbHealthService healthService;

    @Inject
    PluginDbPlatformAccessAudit platformAccessAudit;

    @Context
    ContainerRequestContext requestContext;

    @Context
    HttpServerRequest serverRequest;

    @Context
    HttpHeaders headers;

    @GET
    @Path("/{pluginKey}/db-health")
    public Response list(@PathParam("pluginKey") String pluginKey,
                         @QueryParam("tenant_id") UUID tenantId,
                         @QueryParam("status") String status,
                         @QueryParam("stale") Boolean stale,
                         @QueryParam("page") @DefaultValue("0") int page,
                         @QueryParam("size") @DefaultValue("20") int size,
                         @QueryParam("sort") String sort) {
        PlatformActor actor = platformActor();
        requireReadRole(actor);
        if (tenantId == null) {
            throw new PluginDbApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "tenant_id is required", Map.of("field", "tenant_id"));
        }
        PluginDbHealthService.HealthPage result = healthService.list(tenantId, pluginKey, status,
                stale, page, size, sort);
        platformAccessAudit.recordAccess(actor, tenantId, pluginKey,
                "GET /api/v1/platform/plugins/{pluginKey}/db-health",
                "LIST_HEALTH", headers);
        return Response.ok(ApiResponse.successPaged(
                PluginErrorCode.PLUGIN_DB_HEALTH_LIST_SUCCESS,
                "Plugin database health retrieved.", result.items(), result.page(),
                result.size(), result.totalItems())).build();
    }

    private PlatformActor platformActor() {
        return actor(requestContext, serverRequest, headers);
    }

    private void requireReadRole(PlatformActor actor) {
        if (actor.role != PlatformAdminRole.SUPER_ADMIN
                && actor.role != PlatformAdminRole.SUPPORT_ENGINEER) {
            throw new ApiException(403, PlatformErrorCode.PLATFORM_ACCESS_DENIED,
                    "Platform role is required");
        }
    }
}
