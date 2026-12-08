package com.vn9melody.openerp.modules.plugin.runtime;

import com.vn9melody.openerp.core.api.ApiResponse;
import com.vn9melody.openerp.core.context.SecurityContextService;
import com.vn9melody.openerp.core.context.UserSecurityContext;
import com.vn9melody.openerp.core.security.RequirePermission;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import com.vn9melody.openerp.modules.plugin.model.TenantPlugin;
import com.vn9melody.openerp.modules.plugin.repository.TenantPluginRepository;
import jakarta.inject.Inject;
import io.smallrye.common.annotation.Blocking;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Sprint 20 / FEAT-68 (TASK-591): tenant-visible inventory of the plugins that
 * are running in-process. No secrets or host paths are returned.
 */
@Blocking
@Path("/api/v1/plugins/inprocess/inventory")
@Produces(MediaType.APPLICATION_JSON)
public class PluginInProcessInventoryResource {

    @Inject
    TenantPluginRepository tenantPluginRepository;

    @Inject
    SecurityContextService securityContextService;

    @ConfigProperty(name = "openerp.plugin.runtime.mode", defaultValue = "container")
    String runtimeMode;

    @GET
    @RequirePermission("core:plugin:read")
    public Response inventory() {
        UserSecurityContext context = securityContextService.getCurrentContext();
        List<InventoryItem> items = tenantPluginRepository.listByTenant(context.tenantId()).stream()
                .filter(ledger -> "inprocess".equalsIgnoreCase(runtimeMode)
                        || "inprocess".equalsIgnoreCase(ledger.deployRef.path("runtime").asText("")))
                .map(this::item)
                .toList();
        return Response.ok(ApiResponse.successList(PluginErrorCode.PLUGIN_INPROCESS_INVENTORY_SUCCESS,
                "In-process plugin inventory retrieved.", items)).build();
    }

    private InventoryItem item(TenantPlugin ledger) {
        String runtime = "inprocess".equalsIgnoreCase(runtimeMode)
                ? "inprocess"
                : (ledger.deployRef == null ? "" : ledger.deployRef.path("runtime").asText(""));
        String health = switch (ledger.status) {
            case ACTIVE -> "UP";
            case INACTIVE, NOT_INSTALLED, UNINSTALLED -> "DISABLED";
            case INSTALL_FAILED, ROLLBACK_FAILED -> "DOWN";
            default -> "DEGRADED";
        };
        return new InventoryItem(ledger.pluginKey, ledger.installedVersion, ledger.status.name(),
                health, runtime.isBlank() ? "inprocess" : runtime, ledger.lastErrorCode,
                ledger.installedAt == null ? null : ledger.installedAt.toString());
    }

    public record InventoryItem(String plugin_key, String version, String status, String health,
                                String runtime, String last_error_code, String installed_at) {}
}
