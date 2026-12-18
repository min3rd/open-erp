package com.vn9melody.openerp.core.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.enums.ResponseKey;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Sprint 22 / W4-base: static ModuleRegistry contract (ADR-S22-005 D-040, DES-API §2–§4, §8). */
class ModuleRegistryTest {

    private final ModuleRegistry registry = new ModuleRegistry();

    @Test
    @DisplayName("Registry exposes exactly the 10 Sprint 22 modules with baseline versions, order and default-enabled")
    void tenModulesWithBaselineMetadata() {
        List<ModuleDescriptor> all = registry.all();
        assertEquals(10, all.size());
        assertEquals(Set.of("catalog", "org-structure", "employee", "form", "workflow", "attendance",
                        "document-template", "in-app-notification", "office-webapp", "inventory"),
                all.stream().map(d -> d.key().value()).collect(Collectors.toSet()));
        assertTrue(all.stream().allMatch(ModuleDescriptor::defaultEnabled));
        assertEquals("1.0.12", registry.find("catalog").orElseThrow().version());
        assertEquals("1.1.3", registry.find("org-structure").orElseThrow().version());
        assertEquals("1.2.4", registry.find("employee").orElseThrow().version());
        assertEquals("1.0.9", registry.find("form").orElseThrow().version());
        assertEquals("1.0.13", registry.find("workflow").orElseThrow().version());
        assertEquals("1.0.2", registry.find("attendance").orElseThrow().version());
        assertEquals("1.0.0", registry.find("document-template").orElseThrow().version());
        assertEquals("1.0.10", registry.find("in-app-notification").orElseThrow().version());
        assertEquals("1.0.0", registry.find("office-webapp").orElseThrow().version());
        assertEquals("1.0.0", registry.find("inventory").orElseThrow().version());
        assertEquals(94, all.stream().mapToInt(d -> d.permissions().size()).sum() + 0);
    }

    @Test
    @DisplayName("Permissions: 94 module + 2 Core module-admin = 96 unique codes")
    void permissionsCountAndUniqueness() {
        Set<String> seen = new HashSet<>();
        int modulePermissions = 0;
        for (ModuleDescriptor descriptor : registry.all()) {
            for (String permission : descriptor.permissions()) {
                assertTrue(permission.matches("^[a-z0-9-]+:[a-z0-9-]+:[a-z0-9-]+$"), permission);
                assertTrue(seen.add(permission), "duplicate permission " + permission);
                modulePermissions++;
            }
        }
        assertEquals(94, modulePermissions);
        assertEquals(96, registry.allPermissions().size());
        assertTrue(registry.allPermissions().containsAll(ModuleRegistry.CORE_PERMISSIONS));
        assertEquals(Set.of("core:module:read", "core:module:manage"), Set.copyOf(ModuleRegistry.CORE_PERMISSIONS));
    }

    @Test
    @DisplayName("Dependencies match the baseline plugin.json manifests")
    void baselineDependencies() {
        Map<String, List<String>> expected = Map.ofEntries(
                Map.entry("catalog", List.of()),
                Map.entry("org-structure", List.of()),
                Map.entry("employee", List.of("catalog", "org-structure", "workflow")),
                Map.entry("form", List.of("catalog")),
                Map.entry("workflow", List.of("org-structure")),
                Map.entry("attendance", List.of("catalog", "org-structure", "employee", "form", "workflow")),
                Map.entry("document-template", List.of("org-structure", "catalog", "form", "workflow")),
                Map.entry("in-app-notification", List.of()),
                Map.entry("office-webapp", List.of()),
                Map.entry("inventory", List.of()));
        for (ModuleDescriptor descriptor : registry.all()) {
            assertEquals(expected.get(descriptor.key().value()),
                    descriptor.dependencies().stream().map(ModuleKey::value).toList(),
                    descriptor.key().value());
        }
        assertEquals(Set.of(ModuleKey.EMPLOYEE, ModuleKey.ATTENDANCE, ModuleKey.DOCUMENT_TEMPLATE),
                registry.dependentsOf(ModuleKey.WORKFLOW).stream().map(ModuleDescriptor::key)
                        .collect(Collectors.toSet()));
        assertTrue(registry.dependentsOf(ModuleKey.CATALOG).stream()
                .map(d -> d.key()).toList().containsAll(List.of(ModuleKey.EMPLOYEE, ModuleKey.FORM,
                        ModuleKey.ATTENDANCE, ModuleKey.DOCUMENT_TEMPLATE)));
        assertEquals(ModuleKey.CATALOG, registry.moduleForPackage(
                "com.vn9melody.openerp.plugins.catalog.resource").orElseThrow());
        assertEquals(ModuleKey.ORG_STRUCTURE, registry.moduleForPackage(
                "com.vn9melody.openerp.plugins.organization.service").orElseThrow());
        assertEquals(ModuleKey.DOCUMENT_TEMPLATE, registry.moduleForPackage(
                "com.vn9melody.openerp.plugins.doctpl.api").orElseThrow());
        assertEquals(ModuleKey.IN_APP_NOTIFICATION, registry.moduleForPackage(
                "com.vn9melody.openerp.plugins.inappnotification.resource").orElseThrow());
        assertTrue(registry.moduleForPackage("com.vn9melody.openerp.core.module").isEmpty());
    }

    @Test
    @DisplayName("UI manifest definitions use static /modules/<key>/main.js entries and preserve baseline screens")
    void staticEntriesAndScreens() {
        for (ModuleDescriptor descriptor : registry.all()) {
            assertTrue(descriptor.entry().equals("/modules/" + descriptor.key().value() + "/main.js"));
            assertFalse(descriptor.entry().contains("token"));
            assertFalse(descriptor.screens().isEmpty(), descriptor.key().value());
            assertFalse(descriptor.platforms().isEmpty());
        }
        ModuleDescriptor employee = registry.find("employee").orElseThrow();
        assertEquals("/modules/employee/main.js?isolation=shadow", employee.screenEntry());
        assertEquals("shadow", employee.screens().get(0).isolation());
        ModuleDescriptor inventory = registry.find("inventory").orElseThrow();
        ModuleScreenDefinition desktop = inventory.screens().get(0);
        assertEquals("/apps/inventory", desktop.route());
        assertEquals("inventory-menu-root", desktop.itemId());
        assertEquals(10, desktop.children().size());
        assertEquals("/apps/inventory/m", inventory.screens().get(1).route());
        assertEquals(List.of(ModulePlatform.MOBILE), inventory.screens().get(1).platforms());
        assertEquals("/apps/org-structure",
                registry.find("org-structure").orElseThrow().screens().get(0).route());
        assertEquals("/apps/office-webapp",
                registry.find("office-webapp").orElseThrow().screens().get(0).route());

        Set<String> slotCodes = registry.all().stream()
                .flatMap(d -> d.contributions().stream())
                .map(ModuleContributionDefinition::slotCode)
                .collect(Collectors.toSet());
        assertTrue(slotCodes.containsAll(List.of("core.layout.header.actions", "core.layout.user-menu.items",
                "core.document.print-actions", "core.settings.system.tabs")));
        Set<String> contributionIds = registry.all().stream()
                .flatMap(d -> d.contributions().stream())
                .map(ModuleContributionDefinition::contributionId)
                .collect(Collectors.toSet());
        assertTrue(contributionIds.containsAll(List.of("employee-menu-item", "workflow-my-tasks-item",
                "attendance-my-status-item", "doctpl-output-drawer", "notification-bell",
                "notification-settings")));
    }

    @Test
    @DisplayName("Sprint 22 ErrorCode and ResponseKey contracts exist for every module/public API code")
    void errorCodesAndResponseKeysExist() {
        for (String code : List.of("MODULE_LIST_SUCCESS", "MODULE_UI_MANIFEST_SUCCESS",
                "TENANT_MODULE_LIST_SUCCESS", "MODULE_ENABLED_SUCCESS", "MODULE_DISABLED_SUCCESS",
                "PLATFORM_MODULE_LIST_SUCCESS", "PLATFORM_TENANT_MODULE_LIST_SUCCESS",
                "PLATFORM_MODULE_UPDATED_SUCCESS", "PUBLIC_SESSION_ISSUED", "MODULE_DISABLED_FOR_TENANT",
                "MODULE_NOT_FOUND", "MODULE_DEPENDENCY_NOT_ENABLED", "MODULE_DEPENDENCY_CONFLICT",
                "MODULE_STATUS_CONFLICT", "MODULE_STATUS_INVALID", "PUBLIC_TENANT_NOT_FOUND",
                "PUBLIC_MODULE_TARGET_NOT_AVAILABLE", "PUBLIC_SURFACE_SCOPE_FORBIDDEN",
                "PUBLIC_RATE_LIMITED", "DOCTPL_VERIFY_UNAVAILABLE")) {
            assertNotNull(ErrorCode.fromCode(code), "missing ErrorCode " + code);
        }
        for (String key : List.of("MODULE_KEY", "MODULES", "NAME_KEY", "DESCRIPTION_KEY", "VERSION",
                "ENABLED", "DEFAULT_ENABLED", "DEPENDENCIES", "DEPENDENTS", "PLATFORMS", "ORDER",
                "CAN_ENABLE", "CAN_DISABLE", "ROW_VERSION", "EXPECTED_VERSION", "CURRENT_VERSION",
                "PREVIOUS_STATUS", "NEW_STATUS", "MISSING", "CONTRACT_VERSION", "SCREENS", "SLOTS",
                "SLOT_CODE", "HOST", "CONTRIBUTIONS", "CONTRIBUTION_ID", "ENTRY", "TAG_NAME", "TITLE_KEY",
                "RENDER_MODE", "READ_ONLY", "ISOLATION", "TOKEN", "TOKEN_TYPE", "EXPIRES_IN_SECONDS",
                "SCOPE_REF", "UPDATED_AT")) {
            assertNotNull(ResponseKey.valueOf(key), "missing ResponseKey " + key);
        }
        assertEquals(ModuleRegistry.UI_CONTRACT_VERSION, "1.0");
    }
}
