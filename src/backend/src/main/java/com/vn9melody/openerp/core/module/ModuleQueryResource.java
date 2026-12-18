package com.vn9melody.openerp.core.module;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiFieldError;
import com.vn9melody.openerp.core.api.ApiResponse;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.context.SecurityContextService;
import com.vn9melody.openerp.core.context.TenantRequestContext;
import com.vn9melody.openerp.core.context.UserSecurityContext;
import com.vn9melody.openerp.core.enums.ResponseKey;
import com.vn9melody.openerp.core.module.dto.ModuleSummaryDto;
import com.vn9melody.openerp.core.module.dto.ModuleUiContributionDto;
import com.vn9melody.openerp.core.module.dto.ModuleUiManifestDto;
import com.vn9melody.openerp.core.module.dto.ModuleUiModuleDto;
import com.vn9melody.openerp.core.module.dto.ModuleUiScreenDto;
import com.vn9melody.openerp.core.module.dto.ModuleUiSlotDto;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.CacheControl;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tenant discovery + static UI manifest endpoints (DES-API-S22-001 §3–§4).
 * Both endpoints are Core routes (not mapped to a module) and use the tenant
 * token verified by {@code TenantGucFilter}.
 */
@Path("/api/v1/modules")
@Produces(MediaType.APPLICATION_JSON)
public class ModuleQueryResource {

    private static final List<String> CORE_SLOT_ORDER = List.of(
            "core.layout.header.actions",
            "core.layout.user-menu.items",
            "core.document.print-actions",
            "core.settings.system.tabs",
            "core.settings.sections",
            "core.dashboard.widgets");
    private static final String RENDER_MODE = "WEB_COMPONENT";

    @Inject
    ModuleRegistry moduleRegistry;

    @Inject
    TenantModuleService tenantModuleService;

    @Inject
    TenantRequestContext tenantRequestContext;

    @Inject
    SecurityContextService securityContextService;

    @GET
    public Response listModules() {
        UUID tenantId = requireTenantId();
        List<ModuleSummaryDto> items = tenantModuleService.listModules(tenantId);
        return Response.ok(ApiResponse.successList(
                ErrorCode.MODULE_LIST_SUCCESS,
                "Modules retrieved successfully.",
                items)).build();
    }

    @GET
    @Path("/ui-manifest")
    public Response uiManifest(@QueryParam("platform") String platform) {
        UUID tenantId = requireTenantId();
        UUID userId = tenantRequestContext.getUserId();
        if (userId == null) {
            throw new ApiException(401, ErrorCode.UNAUTHORIZED, "Unauthorized access: valid token required");
        }
        ModulePlatform requestedPlatform = null;
        if (platform != null && !platform.isBlank()) {
            requestedPlatform = ModulePlatform.fromString(platform);
            if (requestedPlatform == null) {
                Map<String, Object> errorParams = new LinkedHashMap<>();
                errorParams.put(ResponseKey.ALLOWED.getKey(), List.of("desktop", "mobile"));
                throw new ApiException(400, ErrorCode.VALIDATION_FAILED, "Validation failed",
                        Map.of(), List.of(new ApiFieldError("platform",
                                ErrorCode.VALIDATION_INVALID_ENUM, errorParams)));
            }
        }

        UserSecurityContext context = securityContextService.getContext(tenantId, userId);
        Map<String, TenantModuleStatus> statuses = tenantModuleService.statusMapInCurrentTransaction(tenantId);

        List<ModuleUiModuleDto> modules = new ArrayList<>();
        List<ModuleUiScreenDto> screens = new ArrayList<>();
        Map<String, List<ModuleUiContributionDto>> contributionsBySlot = new LinkedHashMap<>();

        for (ModuleDescriptor descriptor : moduleRegistry.ordered()) {
            if (statuses.get(descriptor.key().value()) != TenantModuleStatus.ACTIVE) {
                continue;
            }
            if (requestedPlatform != null && !descriptor.platforms().contains(requestedPlatform)) {
                continue;
            }
            List<String> platforms = descriptor.platforms().stream().map(ModulePlatform::value).toList();
            modules.add(new ModuleUiModuleDto(
                    descriptor.key().value(),
                    descriptor.nameKey(),
                    descriptor.descriptionKey(),
                    descriptor.version(),
                    descriptor.entry(),
                    platforms,
                    descriptor.order()));

            for (ModuleScreenDefinition screen : descriptor.screens()) {
                if (requestedPlatform != null && !screen.platforms().contains(requestedPlatform)) {
                    continue;
                }
                if (!permitted(context, screen.permission())) {
                    continue;
                }
                List<ModuleUiScreenDto.Child> children = null;
                if (screen.children() != null && !screen.children().isEmpty()) {
                    children = screen.children().stream()
                            .filter(child -> permitted(context, child.permission()))
                            .sorted(Comparator.comparingInt(ModuleScreenDefinition.ModuleMenuChild::order))
                            .map(child -> new ModuleUiScreenDto.Child(
                                    child.route(), child.titleKey(), child.icon(), child.permission(),
                                    child.itemId(), child.order()))
                            .toList();
                }
                screens.add(new ModuleUiScreenDto(
                        descriptor.key().value(),
                        screen.route(),
                        screen.titleKey(),
                        screen.permission(),
                        screen.order(),
                        screen.renderMode(),
                        descriptor.screenEntry(),
                        screen.tagName(),
                        screen.platforms().stream().map(ModulePlatform::value).toList(),
                        screen.readOnly(),
                        screen.isolation(),
                        children,
                        screen.icon(),
                        screen.itemId()));
            }

            for (ModuleContributionDefinition contribution : descriptor.contributions()) {
                if (requestedPlatform != null && !contribution.platforms().contains(requestedPlatform)) {
                    continue;
                }
                if (!permitted(context, contribution.permission())) {
                    continue;
                }
                ModuleUiContributionDto dto = new ModuleUiContributionDto(
                        contribution.contributionId(),
                        descriptor.key().value(),
                        contribution.titleKey(),
                        contribution.permission(),
                        contribution.order(),
                        RENDER_MODE,
                        descriptor.screenEntry(),
                        contribution.tagName(),
                        contribution.platforms().stream().map(ModulePlatform::value).toList(),
                        contribution.isolation(),
                        contribution.icon(),
                        ModuleRegistry.UI_CONTRACT_VERSION);
                contributionsBySlot.computeIfAbsent(contribution.slotCode(), key -> new ArrayList<>()).add(dto);
            }
        }

        screens.sort(Comparator.comparingInt(ModuleUiScreenDto::order)
                .thenComparing(ModuleUiScreenDto::moduleKey)
                .thenComparing(screen -> screen.route() == null ? "" : screen.route()));

        List<ModuleUiSlotDto> slots = new ArrayList<>();
        List<String> slotCodes = new ArrayList<>(CORE_SLOT_ORDER);
        slotCodes.retainAll(contributionsBySlot.keySet());
        for (String slotCode : contributionsBySlot.keySet()) {
            if (!slotCodes.contains(slotCode)) {
                slotCodes.add(slotCode);
            }
        }
        for (String slotCode : slotCodes) {
            List<ModuleUiContributionDto> items = new ArrayList<>(contributionsBySlot.get(slotCode));
            items.sort(Comparator.comparingInt(ModuleUiContributionDto::order)
                    .thenComparing(ModuleUiContributionDto::moduleKey)
                    .thenComparing(ModuleUiContributionDto::contributionId));
            slots.add(new ModuleUiSlotDto(slotCode,
                    new ModuleUiSlotDto.Host("CORE", ModuleRegistry.UI_CONTRACT_VERSION),
                    items));
        }

        ModuleUiManifestDto manifest = new ModuleUiManifestDto(
                ModuleRegistry.UI_CONTRACT_VERSION, modules, screens, slots);

        CacheControl noStore = new CacheControl();
        noStore.setNoStore(true);
        noStore.setNoCache(true);
        return Response.ok(ApiResponse.success(
                ErrorCode.MODULE_UI_MANIFEST_SUCCESS,
                "Module UI manifest retrieved successfully.",
                manifest))
                .cacheControl(noStore)
                .header("Pragma", "no-cache")
                .build();
    }

    private UUID requireTenantId() {
        UUID tenantId = tenantRequestContext.getTenantId();
        if (tenantId == null) {
            throw new ApiException(401, ErrorCode.TENANT_CONTEXT_REQUIRED,
                    "Tenant context is required for this operation");
        }
        return tenantId;
    }

    private boolean permitted(UserSecurityContext context, String permission) {
        return permission == null || permission.isBlank() || context.hasPermission(permission);
    }
}
