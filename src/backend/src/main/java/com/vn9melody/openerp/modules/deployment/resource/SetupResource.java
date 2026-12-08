package com.vn9melody.openerp.modules.deployment.resource;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiResponse;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.enums.SetupState;
import com.vn9melody.openerp.modules.deployment.dto.FirstRunRequest;
import com.vn9melody.openerp.modules.deployment.dto.FirstRunResponse;
import com.vn9melody.openerp.modules.deployment.dto.SetupPluginRetryResponse;
import com.vn9melody.openerp.modules.deployment.dto.SetupStatusData;
import com.vn9melody.openerp.modules.deployment.service.DeploymentStateService;
import com.vn9melody.openerp.modules.deployment.service.FirstRunService;
import com.vn9melody.openerp.modules.iam.model.Tenant;
import com.vn9melody.openerp.modules.plugin.service.PluginProvisioningService;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.CacheControl;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Sprint 20 / DES-API-S20-001 §3.1-3.3: public setup status and first-run.
 *
 * <p>Both surfaces are allowlisted in TenantRequestPolicy and carry
 * {@code Cache-Control: no-store}. First-run requires the installer bootstrap
 * secret header (never a tenant Bearer token) or the one-time setup token.</p>
 */
@Blocking
@Path("/api/v1/setup")
@Produces(MediaType.APPLICATION_JSON)
public class SetupResource {

    private static final Logger LOG = Logger.getLogger(SetupResource.class);

    @Inject
    DeploymentStateService deploymentStateService;

    @Inject
    FirstRunService firstRunService;

    @Inject
    PluginProvisioningService pluginProvisioningService;

    @ConfigProperty(name = "openerp.bootstrap.secret")
    Optional<String> bootstrapSecret;

    @ConfigProperty(name = "openerp.bootstrap.secret-file")
    Optional<String> bootstrapSecretFile;

    @GET
    @Path("/status")
    public Response status() {
        return noStore(Response.ok(ApiResponse.success(ErrorCode.SETUP_STATUS_SUCCESS,
                "Setup status retrieved.", deploymentStateService.status())).build());
    }

    @POST
    @Path("/first-run")
    public Response firstRun(@Valid FirstRunRequest request,
                             @HeaderParam("X-OPENERP-BOOTSTRAP-SECRET") String secretHeader) {
        FirstRunResponse data = firstRunService.firstRun(request, resolveBootstrapSecret(secretHeader));
        return noStore(Response.ok(ApiResponse.success(ErrorCode.SETUP_FIRST_RUN_SUCCESS,
                "First run completed.", data)).build());
    }

    @POST
    @Path("/plugins/retry")
    public Response retryPlugins(@HeaderParam("X-OPENERP-BOOTSTRAP-SECRET") String secretHeader) {
        if (deploymentStateService.configuredMode()
                != com.vn9melody.openerp.core.enums.DeploymentMode.SINGLE_COMPANY) {
            throw new ApiException(403, ErrorCode.SETUP_MODE_NOT_SINGLE_COMPANY,
                    "Plugin retry is only available in SINGLE_COMPANY mode");
        }
        validateBootstrap(resolveBootstrapSecret(secretHeader));
        Tenant tenant = deploymentStateService.businessTenant();
        if (tenant == null) {
            throw new ApiException(409, ErrorCode.SETUP_NOT_INSTALLED,
                    "First run has not created a tenant yet");
        }
        try {
            pluginProvisioningService.provisionDefaults(tenant.id);
        } catch (RuntimeException e) {
            LOG.warnf("Plugin provisioning retry failed for tenant %s: %s", tenant.id, e.getMessage());
        }
        SetupStatusData status = deploymentStateService.status();
        boolean pending = !SetupState.READY.name().equals(status.state());
        SetupPluginRetryResponse data = new SetupPluginRetryResponse(
            status.state(), pending, pending ? 5 : 0);
        return noStore(Response.ok(ApiResponse.success(ErrorCode.SETUP_PLUGIN_RETRY_STARTED,
                "Plugin provisioning retry started.", data)).build());
    }

    /** Explicit header wins; otherwise the installer-mounted bootstrap secret. */
    private String resolveBootstrapSecret(String secretHeader) {
        if (secretHeader != null && !secretHeader.isBlank()) {
            return secretHeader.trim();
        }
        String secret = bootstrapSecret.orElse("");
        String secretFile = bootstrapSecretFile.orElse("");
        if (!secret.isBlank()) {
            return secret.trim();
        }
        if (!secretFile.isBlank()) {
            try {
                return Files.readString(java.nio.file.Path.of(secretFile), StandardCharsets.UTF_8).trim();
            } catch (Exception e) {
                LOG.warnf("Cannot read bootstrap secret file: %s", e.getMessage());
            }
        }
        return null;
    }

    private void validateBootstrap(String provided) {
        String expected = resolveBootstrapSecret(null);
        if (expected == null || provided == null
                || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(401, ErrorCode.SETUP_BOOTSTRAP_SECRET_INVALID,
                    "Bootstrap secret is invalid");
        }
    }

    private Response noStore(Response response) {
        CacheControl cache = new CacheControl();
        cache.setNoStore(true);
        cache.setNoCache(true);
        return Response.fromResponse(response).cacheControl(cache).build();
    }
}
