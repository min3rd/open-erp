package com.vn9melody.openerp.modules.plugin.db.backup;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiResponse;
import com.vn9melody.openerp.core.enums.PlatformAdminRole;
import com.vn9melody.openerp.modules.platform.api.PlatformErrorCode;
import com.vn9melody.openerp.modules.platform.resource.BasePlatformResource;
import com.vn9melody.openerp.modules.platform.service.PlatformActor;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.db.api.PluginDbApiException;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupCompletion;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupFailRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupFailure;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupProofRequest;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupRunDescriptor;
import com.vn9melody.openerp.modules.plugin.db.dto.PluginDbBackupRunRequest;
import com.vn9melody.openerp.modules.plugin.db.metrics.PluginDbPlatformAccessAudit;
import io.smallrye.common.annotation.Blocking;
import io.vertx.core.http.HttpServerRequest;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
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
 * Backup control API (DES-API-S21-001 0.8 sections 10 and 12.3).
 *
 * <p>Internal run calls use the plugin service token (tenant/plugin from the
 * token); platform metadata reads use the platform guard. Descriptor
 * responses are {@code Cache-Control: no-store} because they carry one-time
 * login/storage material; no token/password is ever logged.</p>
 *
 * <p>Internal and platform surfaces use distinct class-level paths matching
 * {@code PluginDbConnectionResource} so JAX-RS routing never shadows
 * {@code /api/v1/platform/plugins/*} or {@code /api/v1/internal/plugin-db/*}.</p>
 */
@Path("/api/v1/internal/plugin-db")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
public class PluginDbBackupResource {

    @Inject
    PluginDbInternalAuth internalAuth;

    @Inject
    PluginDbBackupService backupService;

    @POST
    @Path("/{pluginKey}/backup-runs")
    public Response start(@PathParam("pluginKey") String pluginKey,
                          @HeaderParam(HttpHeaders.AUTHORIZATION) String authorization,
                          @HeaderParam("X-Plugin-Service-Token") String serviceToken,
                          PluginDbBackupRunRequest request) {
        PluginDbInternalAuth.ServiceIdentity identity =
                internalAuth.require(pluginKey, authorization, serviceToken);
        if (request == null || request.contractVersion() == null
                || !"1.0".equals(request.contractVersion())) {
            throw new PluginDbApiException(400,
                    PluginErrorCode.PLUGIN_DB_CONTRACT_UNSUPPORTED,
                    "Unsupported contract version", Map.of("supported", "1.0"));
        }
        PluginDbBackupRunDescriptor descriptor = backupService.issue(identity.tenantId(),
                identity.pluginKey(), identity.actor(), request.contractVersion(),
                request.reason());
        return noStore(Response.ok(ApiResponse.success(
                PluginErrorCode.PLUGIN_DB_BACKUP_RUN_STARTED,
                "Backup run started.", descriptor)));
    }

    @POST
    @Path("/{pluginKey}/backup-runs/{backupRunId}/complete")
    public Response complete(@PathParam("pluginKey") String pluginKey,
                             @PathParam("backupRunId") UUID backupRunId,
                             @HeaderParam(HttpHeaders.AUTHORIZATION) String authorization,
                             @HeaderParam("X-Plugin-Service-Token") String serviceToken,
                             PluginDbBackupProofRequest request) {
        PluginDbInternalAuth.ServiceIdentity identity =
                internalAuth.require(pluginKey, authorization, serviceToken);
        PluginDbBackupCompletion completion = backupService.complete(identity.tenantId(),
                identity.pluginKey(), backupRunId, request, identity.actor());
        return Response.ok(ApiResponse.success(
                PluginErrorCode.PLUGIN_DB_BACKUP_PROOF_RECORDED,
                "Backup proof recorded.", completion)).build();
    }

    @POST
    @Path("/{pluginKey}/backup-runs/{backupRunId}/fail")
    public Response fail(@PathParam("pluginKey") String pluginKey,
                         @PathParam("backupRunId") UUID backupRunId,
                         @HeaderParam(HttpHeaders.AUTHORIZATION) String authorization,
                         @HeaderParam("X-Plugin-Service-Token") String serviceToken,
                         PluginDbBackupFailRequest request) {
        PluginDbInternalAuth.ServiceIdentity identity =
                internalAuth.require(pluginKey, authorization, serviceToken);
        String errorCode = request == null ? null : request.errorCode();
        boolean retryable = request != null && request.retryable();
        PluginDbBackupFailure failure = backupService.fail(identity.tenantId(),
                identity.pluginKey(), backupRunId, errorCode, retryable, identity.actor());
        return Response.ok(ApiResponse.success(
                PluginErrorCode.PLUGIN_DB_BACKUP_RUN_FAILED,
                "Backup run failed.", failure)).build();
    }

    private Response noStore(Response.ResponseBuilder builder) {
        return builder.header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("Pragma", "no-cache")
                .header("X-Content-Type-Options", "nosniff")
                .build();
    }
}

@Path("/api/v1/platform/plugins")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Blocking
class PluginDbPlatformBackupResource extends BasePlatformResource {

    @Inject
    PluginDbBackupService backupService;

    @Inject
    PluginDbPlatformAccessAudit platformAccessAudit;

    @Context
    ContainerRequestContext requestContext;

    @Context
    HttpServerRequest serverRequest;

    @Context
    HttpHeaders headers;

    @GET
    @Path("/{pluginKey}/db-backups")
    public Response list(@PathParam("pluginKey") String pluginKey,
                         @QueryParam("tenant_id") UUID tenantId,
                         @QueryParam("status") String status,
                         @QueryParam("page") @DefaultValue("0") int page,
                         @QueryParam("size") @DefaultValue("20") int size,
                         @QueryParam("sort") String sort) {
        PlatformActor actor = platformActor();
        requireReadRole(actor);
        if (tenantId == null) {
            throw new PluginDbApiException(400, PluginErrorCode.PLUGIN_DB_REQUEST_INVALID,
                    "tenant_id is required", Map.of("field", "tenant_id"));
        }
        PluginDbBackupService.BackupPage result = backupService.list(tenantId, pluginKey, status,
                page, size, sort);
        platformAccessAudit.recordAccess(actor, tenantId, pluginKey,
                "GET /api/v1/platform/plugins/{pluginKey}/db-backups",
                "LIST_BACKUPS", headers);
        return Response.ok(ApiResponse.successPaged(
                PluginErrorCode.PLUGIN_DB_BACKUP_LIST_SUCCESS,
                "Plugin backups retrieved.", result.items(), result.page(), result.size(),
                result.totalItems())).build();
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
