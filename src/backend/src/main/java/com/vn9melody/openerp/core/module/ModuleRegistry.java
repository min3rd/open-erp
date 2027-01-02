package com.vn9melody.openerp.core.module;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Static source of truth for the 11 business modules (Sprint 22 /
 * ADR-S22-005 D-040; Sprint 14 / ADR-S14-001 1.1; DES-API-S22-001 §2–§4):
 * keys, names, versions, dependencies, permissions (157 module + 2 Core
 * module-admin), static UI screens/contributions and package ownership for
 * {@code ModuleAccessFilter}.
 *
 * <p>Every module has {@code defaultEnabled=true} (CONF Q-S22-05 / D-046) and
 * keeps the exact baseline dependency list and permission codes from the
 * Sprint 22 manifests. No database or filesystem manifest is consulted.</p>
 */
@ApplicationScoped
public class ModuleRegistry {

    public static final String UI_CONTRACT_VERSION = "1.0";

    /** Core module-admin permissions (domain {@code core}, resource {@code module}). */
    public static final String PERMISSION_CORE_MODULE_READ = "core:module:read";
    public static final String PERMISSION_CORE_MODULE_MANAGE = "core:module:manage";
    public static final List<String> CORE_PERMISSIONS = List.of(
            PERMISSION_CORE_MODULE_READ, PERMISSION_CORE_MODULE_MANAGE);

    private static final List<ModulePlatform> DESKTOP = List.of(ModulePlatform.DESKTOP);
    private static final List<ModulePlatform> MOBILE = List.of(ModulePlatform.MOBILE);
    private static final List<ModulePlatform> BOTH = List.of(ModulePlatform.DESKTOP, ModulePlatform.MOBILE);

    private static final List<ModuleDescriptor> MODULES = List.of(
            new ModuleDescriptor(
                    ModuleKey.CATALOG,
                    "MODULE_CATALOG_NAME",
                    "MODULE_CATALOG_DESCRIPTION",
                    "1.0.12",
                    List.of(),
                    List.of(
                            "catalog:type:manage",
                            "catalog:item:read",
                            "catalog:item:manage",
                            "catalog:item:inline-create",
                            "catalog:system:manage"),
                    BOTH,
                    true,
                    150,
                    List.of(
                            screen("/apps/catalog", "CATALOG_SECTION_TITLE", "catalog:item:read", 150,
                                    "op-catalog-app", BOTH, false, null, null, null, null),
                            screen("/platform/apps/catalog", "CATALOG_SECTION_TITLE",
                                    "catalog:system:manage", 200, "op-catalog-app", DESKTOP,
                                    false, null, null, null, null)),
                    List.of(),
                    List.of()),
            new ModuleDescriptor(
                    ModuleKey.ORG_STRUCTURE,
                    "MODULE_ORG_STRUCTURE_NAME",
                    "MODULE_ORG_STRUCTURE_DESCRIPTION",
                    "1.1.3",
                    List.of(),
                    List.of(
                            "organization:org:manage",
                            "organization:branch:read",
                            "organization:branch:manage",
                            "organization:department:read",
                            "organization:department:manage",
                            "organization:membership:read",
                            "organization:membership:manage",
                            "organization:branch-access:read",
                            "organization:branch-access:manage",
                            "organization:org-chart:read"),
                    BOTH,
                    true,
                    130,
                    List.of(screen("/apps/org-structure", "ORGANIZATION_STRUCTURE",
                            "organization:branch:read", 130, "op-org-structure-app", BOTH,
                            false, null, null, null, null)),
                    List.of(),
                    List.of()),
            new ModuleDescriptor(
                    ModuleKey.EMPLOYEE,
                    "MODULE_EMPLOYEE_NAME",
                    "MODULE_EMPLOYEE_DESCRIPTION",
                    "1.2.4",
                    List.of(ModuleKey.CATALOG, ModuleKey.ORG_STRUCTURE, ModuleKey.WORKFLOW),
                    List.of(
                            "employee:profile:read",
                            "employee:profile:create",
                            "employee:profile:update",
                            "employee:profile:archive",
                            "employee:profile:import",
                            "employee:profile:export",
                            "employee:assignment:manage",
                            "employee:reporting:manage",
                            "employee:contract:manage",
                            "employee:document:read",
                            "employee:document:manage",
                            "employee:sensitive:read",
                            "employee:change-request:read",
                            "employee:change-request:approve",
                            "employee:self:read",
                            "employee:self:update",
                            "employee:field-config:manage",
                            "employee:approval-config:manage",
                            "employee:onboarding:manage",
                            "employee:campaign:manage",
                            "employee:privacy:manage",
                            "employee:directory:read",
                            "employee:org-chart:read"),
                    BOTH,
                    true,
                    140,
                    List.of(screen("/apps/employee", "PLUGIN_EMPLOYEE_TITLE", null, 140,
                            "op-employee-app", BOTH, false, "shadow", null, null, null)),
                    List.of(new ModuleContributionDefinition(
                            "core.layout.user-menu.items",
                            "employee-menu-item",
                            "PLUGIN_EMPLOYEE_MY",
                            "employee:self:read",
                            10,
                            BOTH,
                            "op-employee-menu-item",
                            "user",
                            "shadow")),
                    List.of()),
            new ModuleDescriptor(
                    ModuleKey.FORM,
                    "MODULE_FORM_NAME",
                    "MODULE_FORM_DESCRIPTION",
                    "1.0.9",
                    List.of(ModuleKey.CATALOG),
                    List.of("form:definition:manage", "form:response:read", "form:response:export"),
                    BOTH,
                    true,
                    130,
                    List.of(screen("/apps/form", "PLUGIN_FORM_TITLE", null, 130,
                            "op-form-app", DESKTOP, false, null, null, null, null)),
                    List.of(),
                    List.of()),
            new ModuleDescriptor(
                    ModuleKey.WORKFLOW,
                    "MODULE_WORKFLOW_NAME",
                    "MODULE_WORKFLOW_DESCRIPTION",
                    "1.0.13",
                    List.of(ModuleKey.ORG_STRUCTURE),
                    List.of(
                            "workflow:definition:manage",
                            "workflow:instance:read",
                            "workflow:task:action",
                            "workflow:report:read"),
                    BOTH,
                    true,
                    131,
                    List.of(screen("/apps/workflow", "PLUGIN_WORKFLOW_TITLE", null, 131,
                            "op-workflow-app", BOTH, false, null, null, null, null)),
                    List.of(new ModuleContributionDefinition(
                            "core.layout.user-menu.items",
                            "workflow-my-tasks-item",
                            "PLUGIN_WORKFLOW_MY_TASKS",
                            "workflow:task:action",
                            20,
                            BOTH,
                            "op-workflow-menu-item",
                            "bell",
                            "light")),
                    List.of()),
            new ModuleDescriptor(
                    ModuleKey.ATTENDANCE,
                    "MODULE_ATTENDANCE_NAME",
                    "MODULE_ATTENDANCE_DESCRIPTION",
                    "1.0.2",
                    List.of(ModuleKey.CATALOG, ModuleKey.ORG_STRUCTURE, ModuleKey.EMPLOYEE,
                            ModuleKey.FORM, ModuleKey.WORKFLOW),
                    List.of(
                            "attendance:checkin:self",
                            "attendance:log:manage",
                            "attendance:kiosk:operate",
                            "attendance:shift:manage",
                            "attendance:record:read",
                            "attendance:record:override",
                            "attendance:request:submit",
                            "attendance:request:approve",
                            "attendance:leave:manage",
                            "attendance:timesheet:manage",
                            "attendance:timesheet:lock",
                            "attendance:timesheet:confirm",
                            "attendance:report:read",
                            "attendance:settings:manage"),
                    BOTH,
                    true,
                    140,
                    List.of(screen("/apps/attendance", "PLUGIN_ATTENDANCE_TITLE", null, 140,
                            "op-attendance-app", BOTH, false, null, null, null, null)),
                    List.of(new ModuleContributionDefinition(
                            "core.layout.user-menu.items",
                            "attendance-my-status-item",
                            "PLUGIN_ATTENDANCE_MY_ATTENDANCE",
                            "attendance:checkin:self",
                            25,
                            BOTH,
                            "op-attendance-menu-item",
                            null,
                            null)),
                    List.of()),
            new ModuleDescriptor(
                    ModuleKey.DOCUMENT_TEMPLATE,
                    "MODULE_DOCUMENT_TEMPLATE_NAME",
                    "MODULE_DOCUMENT_TEMPLATE_DESCRIPTION",
                    "1.0.0",
                    List.of(ModuleKey.ORG_STRUCTURE, ModuleKey.CATALOG, ModuleKey.FORM,
                            ModuleKey.WORKFLOW),
                    List.of(
                            "doctpl:template:read",
                            "doctpl:template:manage",
                            "doctpl:template:approve",
                            "doctpl:output:preview",
                            "doctpl:output:export",
                            "doctpl:output:print",
                            "doctpl:reprint:override",
                            "doctpl:email:send",
                            "doctpl:email:resend",
                            "doctpl:batch:run",
                            "doctpl:audit:read",
                            "doctpl:settings:manage",
                            "doctpl:sod:configure"),
                    BOTH,
                    true,
                    145,
                    List.of(screen("/apps/document-template", "PLUGIN_DOCTPL_TITLE",
                            "doctpl:template:read", 145, "op-document-template-app", BOTH,
                            false, null, null, null, null)),
                    List.of(new ModuleContributionDefinition(
                            "core.document.print-actions",
                            "doctpl-output-drawer",
                            "PLUGIN_DOCTPL_OUTPUT_DRAWER",
                            null,
                            10,
                            BOTH,
                            "op-doctpl-output-drawer",
                            null,
                            null)),
                    List.of()),
            new ModuleDescriptor(
                    ModuleKey.IN_APP_NOTIFICATION,
                    "MODULE_IN_APP_NOTIFICATION_NAME",
                    "MODULE_IN_APP_NOTIFICATION_DESCRIPTION",
                    "1.0.10",
                    List.of(),
                    List.of(
                            "in-app-notification:notification:read",
                            "in-app-notification:notification:manage",
                            "in-app-notification:settings:manage"),
                    BOTH,
                    true,
                    120,
                    List.of(screen("/apps/in-app-notification", "PLUGIN_IN_APP_NOTIFICATION_MENU",
                            "in-app-notification:notification:read", 120,
                            "op-in-app-notification-app", BOTH, false, null, null, null, null)),
                    List.of(
                            new ModuleContributionDefinition(
                                    "core.layout.header.actions",
                                    "notification-bell",
                                    "PLUGIN_IN_APP_NOTIFICATION_HEADER",
                                    "in-app-notification:notification:read",
                                    10,
                                    BOTH,
                                    "op-in-app-notification-bell",
                                    "bell",
                                    "light"),
                            new ModuleContributionDefinition(
                                    "core.settings.system.tabs",
                                    "notification-settings",
                                    "PLUGIN_IN_APP_NOTIFICATION_SETTINGS",
                                    "in-app-notification:settings:manage",
                                    20,
                                    DESKTOP,
                                    "op-in-app-notification-settings",
                                    "settings",
                                    "light")),
                    List.of()),
            new ModuleDescriptor(
                    ModuleKey.OFFICE_WEBAPP,
                    "MODULE_OFFICE_WEBAPP_NAME",
                    "MODULE_OFFICE_WEBAPP_DESCRIPTION",
                    "1.0.0",
                    List.of(),
                    List.of(
                            "office:document:read",
                            "office:document:write",
                            "office:document:delete"),
                    BOTH,
                    true,
                    130,
                    List.of(screen("/apps/office-webapp", "PLUGIN_OFFICE_WEBAPP_MENU",
                            "office:document:read", 130, "op-office-webapp-app", BOTH,
                            false, null, null, null, null)),
                    List.of(),
                    List.of()),
            new ModuleDescriptor(
                    ModuleKey.INVENTORY,
                    "MODULE_INVENTORY_NAME",
                    "MODULE_INVENTORY_DESCRIPTION",
                    "1.0.0",
                    List.of(),
                    List.of(
                            "inventory:warehouse:read",
                            "inventory:warehouse:manage",
                            "inventory:sku:read",
                            "inventory:sku:manage",
                            "inventory:stock:read",
                            "inventory:stock:write",
                            "inventory:reservation:manage",
                            "inventory:voucher:read",
                            "inventory:voucher:manage",
                            "inventory:voucher:post",
                            "inventory:voucher:approve",
                            "inventory:stocktake:manage",
                            "inventory:period:manage",
                            "inventory:cost:view",
                            "inventory:audit:read",
                            "inventory:config:manage"),
                    BOTH,
                    true,
                    160,
                    List.of(
                            screen("/apps/inventory", "PLUGIN_INVENTORY_TITLE",
                                    "inventory:stock:read", 160, "op-inventory-app", BOTH,
                                    false, null, List.of(
                                            child("/apps/inventory/warehouses",
                                                    "PLUGIN_INVENTORY_MENU_WAREHOUSES", "home",
                                                    "inventory:warehouse:read",
                                                    "inventory-menu-warehouses", 1),
                                            child("/apps/inventory/skus",
                                                    "PLUGIN_INVENTORY_MENU_SKUS", "tag",
                                                    "inventory:sku:read",
                                                    "inventory-menu-skus", 2),
                                            child("/apps/inventory/stock",
                                                    "PLUGIN_INVENTORY_MENU_STOCK", "layers",
                                                    "inventory:stock:read",
                                                    "inventory-menu-stock", 3),
                                            child("/apps/inventory/receipts",
                                                    "PLUGIN_INVENTORY_MENU_RECEIPTS", "file-plus",
                                                    "inventory:voucher:read",
                                                    "inventory-menu-receipts", 4),
                                            child("/apps/inventory/issues",
                                                    "PLUGIN_INVENTORY_MENU_ISSUES", "send",
                                                    "inventory:voucher:read",
                                                    "inventory-menu-issues", 5),
                                            child("/apps/inventory/transfers",
                                                    "PLUGIN_INVENTORY_MENU_TRANSFERS", "move",
                                                    "inventory:voucher:read",
                                                    "inventory-menu-transfers", 6),
                                            child("/apps/inventory/stocktakes",
                                                    "PLUGIN_INVENTORY_MENU_STOCKTAKES",
                                                    "check-square",
                                                    "inventory:voucher:read",
                                                    "inventory-menu-stocktakes", 7),
                                            child("/apps/inventory/stock-card",
                                                    "PLUGIN_INVENTORY_MENU_STOCK_CARD", "list",
                                                    "inventory:stock:read",
                                                    "inventory-menu-stock-card", 8),
                                            child("/apps/inventory/reports",
                                                    "PLUGIN_INVENTORY_MENU_REPORTS", "table",
                                                    "inventory:stock:read",
                                                    "inventory-menu-reports", 9),
                                            child("/apps/inventory/period-locks",
                                                    "PLUGIN_INVENTORY_MENU_PERIOD_LOCKS", "lock",
                                                    "inventory:period:manage",
                                                    "inventory-menu-period-locks", 10)),
                                    null, "inventory-menu-root"),
                            screen("/apps/inventory/m", "PLUGIN_INVENTORY_TITLE",
                                    "inventory:stock:read", 161, "op-inventory-app", MOBILE)),
                    List.of(),
                    List.of()),
            new ModuleDescriptor(
                    ModuleKey.CRM,
                    "MODULE_CRM_NAME",
                    "MODULE_CRM_DESCRIPTION",
                    "1.0.0",
                    List.of(ModuleKey.CATALOG, ModuleKey.ORG_STRUCTURE, ModuleKey.EMPLOYEE,
                            ModuleKey.FORM, ModuleKey.WORKFLOW, ModuleKey.DOCUMENT_TEMPLATE,
                            ModuleKey.IN_APP_NOTIFICATION, ModuleKey.INVENTORY),
                    List.of(
                            "crm:workspace:read",
                            "crm:lead:read",
                            "crm:lead:manage",
                            "crm:lead:assign",
                            "crm:lead:convert",
                            "crm:lead:import",
                            "crm:account:read",
                            "crm:account:manage",
                            "crm:account:merge",
                            "crm:account:reassign",
                            "crm:contact:read",
                            "crm:contact:manage",
                            "crm:opportunity:read",
                            "crm:opportunity:manage",
                            "crm:opportunity:stage-move",
                            "crm:pipeline:read",
                            "crm:pipeline:manage",
                            "crm:price-list:read",
                            "crm:price-list:manage",
                            "crm:quotation:read",
                            "crm:quotation:manage",
                            "crm:quotation:revise",
                            "crm:quotation:approve",
                            "crm:sales-order:read",
                            "crm:sales-order:manage",
                            "crm:sales-order:confirm",
                            "crm:sales-order:cancel",
                            "crm:sales-order:close-remaining",
                            "crm:contract:read",
                            "crm:contract:manage",
                            "crm:contract:approve",
                            "crm:payment:read",
                            "crm:payment:record",
                            "crm:payment:allocate",
                            "crm:payment:reverse",
                            "crm:receivable:read",
                            "crm:receivable:export",
                            "crm:credit-limit:read",
                            "crm:credit-limit:manage",
                            "crm:credit-override:approve",
                            "crm:rma:read",
                            "crm:rma:manage",
                            "crm:rma:approve",
                            "crm:rma:settle",
                            "crm:ticket:read",
                            "crm:ticket:manage",
                            "crm:ticket:assign",
                            "crm:ticket:close",
                            "crm:sla:read",
                            "crm:sla:manage",
                            "crm:csat:read",
                            "crm:csat:manage",
                            "crm:activity:read",
                            "crm:activity:manage",
                            "crm:task:read",
                            "crm:task:manage",
                            "crm:report:read",
                            "crm:report:export",
                            "crm:settings:read",
                            "crm:settings:manage",
                            "crm:audit:read",
                            "crm:document:read",
                            "crm:document:output"),
                    BOTH,
                    true,
                    165,
                    List.of(screen("/apps/crm", "CRM_SCREEN_TITLE", "crm:workspace:read", 165,
                            "op-crm-app", BOTH, false, null, List.of(
                                    child("/apps/crm/leads", "CRM_MENU_LEADS", "target",
                                            "crm:lead:read", "crm-menu-leads", 1),
                                    child("/apps/crm/customers", "CRM_MENU_CUSTOMERS", "users",
                                            "crm:account:read", "crm-menu-customers", 2),
                                    child("/apps/crm/opportunities", "CRM_MENU_OPPORTUNITIES",
                                            "trending-up", "crm:opportunity:read",
                                            "crm-menu-opportunities", 3),
                                    child("/apps/crm/quotations", "CRM_MENU_QUOTATIONS", "file-text",
                                            "crm:quotation:read", "crm-menu-quotations", 4),
                                    child("/apps/crm/orders", "CRM_MENU_ORDERS", "clipboard-list",
                                            "crm:sales-order:read", "crm-menu-orders", 5),
                                    child("/apps/crm/contracts", "CRM_MENU_CONTRACTS",
                                            "file-signature", "crm:contract:read",
                                            "crm-menu-contracts", 6),
                                    child("/apps/crm/receivables", "CRM_MENU_RECEIVABLES", "wallet",
                                            "crm:receivable:read", "crm-menu-receivables", 7),
                                    child("/apps/crm/returns", "CRM_MENU_RETURNS", "rotate-ccw",
                                            "crm:rma:read", "crm-menu-returns", 8),
                                    child("/apps/crm/tickets", "CRM_MENU_TICKETS", "life-buoy",
                                            "crm:ticket:read", "crm-menu-tickets", 9),
                                    child("/apps/crm/activities", "CRM_MENU_ACTIVITIES", "calendar",
                                            "crm:activity:read", "crm-menu-activities", 10),
                                    child("/apps/crm/reports", "CRM_MENU_REPORTS", "bar-chart",
                                            "crm:report:read", "crm-menu-reports", 11)),
                            "users", "crm-menu-root")),
                    List.of(new ModuleContributionDefinition(
                            "core.layout.user-menu.items",
                            "crm-my-tasks-item",
                            "CRM_MENU_MY_TASKS",
                            "crm:task:read",
                            30,
                            BOTH,
                            "op-crm-menu-item",
                            "check-square",
                            null)),
                    List.of(
                            "inventory.voucher.posted",
                            "inventory.voucher.reversed",
                            "inventory.reservation.created",
                            "inventory.reservation.released",
                            "workflow.instance.completed",
                            "doctpl.email.sent",
                            "doctpl.output.issued")),
            new ModuleDescriptor(
                    ModuleKey.PURCHASING,
                    "MODULE_PURCHASING_NAME",
                    "MODULE_PURCHASING_DESCRIPTION",
                    "1.0.0",
                    List.of(ModuleKey.CATALOG, ModuleKey.ORG_STRUCTURE, ModuleKey.EMPLOYEE,
                            ModuleKey.FORM, ModuleKey.WORKFLOW, ModuleKey.DOCUMENT_TEMPLATE,
                            ModuleKey.IN_APP_NOTIFICATION, ModuleKey.INVENTORY),
                    List.of(
                            "purchasing:workspace:read",
                            "purchasing:supplier:read",
                            "purchasing:supplier:manage",
                            "purchasing:supplier:approve",
                            "purchasing:supplier:blacklist",
                            "purchasing:avl:read",
                            "purchasing:avl:manage",
                            "purchasing:budget:read",
                            "purchasing:budget:manage",
                            "purchasing:pr:read",
                            "purchasing:pr:create",
                            "purchasing:pr:approve",
                            "purchasing:rfq:read",
                            "purchasing:rfq:manage",
                            "purchasing:rfq:approve",
                            "purchasing:po:read",
                            "purchasing:po:manage",
                            "purchasing:po:approve",
                            "purchasing:ses:read",
                            "purchasing:ses:create",
                            "purchasing:ses:approve",
                            "purchasing:cost:read",
                            "purchasing:cost:manage",
                            "purchasing:bill:read",
                            "purchasing:bill:manage",
                            "purchasing:bill:override",
                            "purchasing:payment:read",
                            "purchasing:payment:manage",
                            "purchasing:ap:read",
                            "purchasing:ap:approve",
                            "purchasing:return:read",
                            "purchasing:return:manage",
                            "purchasing:report:read",
                            "purchasing:audit:read",
                            "purchasing:settings:manage",
                            "purchasing:doc:output"),
                    BOTH,
                    true,
                    168,
                    List.of(screen("/apps/purchasing", "PUR_SCREEN_TITLE", "purchasing:workspace:read", 168,
                            "op-purchasing-app", BOTH, false, null, List.of(
                                    child("/apps/purchasing/suppliers", "PUR_MENU_SUPPLIERS", "user",
                                            "purchasing:supplier:read", "purchasing-menu-suppliers", 1),
                                    child("/apps/purchasing/avl", "PUR_MENU_AVL", "check-circle",
                                            "purchasing:avl:read", "purchasing-menu-avl", 2),
                                    child("/apps/purchasing/budgets", "PUR_MENU_BUDGETS", "dollar-sign",
                                            "purchasing:budget:read", "purchasing-menu-budgets", 3),
                                    child("/apps/purchasing/requisitions", "PUR_MENU_PR", "file-plus",
                                            "purchasing:pr:read", "purchasing-menu-pr", 4),
                                    child("/apps/purchasing/rfqs", "PUR_MENU_RFQ", "mail",
                                            "purchasing:rfq:read", "purchasing-menu-rfq", 5),
                                    child("/apps/purchasing/blanket-orders", "PUR_MENU_BLANKET", "layers",
                                            "purchasing:po:read", "purchasing-menu-blanket", 6),
                                    child("/apps/purchasing/orders", "PUR_MENU_PO", "list",
                                            "purchasing:po:read", "purchasing-menu-po", 7),
                                    child("/apps/purchasing/ses", "PUR_MENU_SES", "check-square",
                                            "purchasing:ses:read", "purchasing-menu-ses", 8),
                                    child("/apps/purchasing/landed-costs", "PUR_MENU_LANDED_COST", "grid",
                                            "purchasing:cost:read", "purchasing-menu-landed-cost", 9),
                                    child("/apps/purchasing/bills", "PUR_MENU_BILLS", "file-text",
                                            "purchasing:bill:read", "purchasing-menu-bills", 10),
                                    child("/apps/purchasing/ap", "PUR_MENU_AP", "dollar-sign",
                                            "purchasing:ap:read", "purchasing-menu-ap", 11),
                                    child("/apps/purchasing/returns", "PUR_MENU_RETURNS", "rotate-ccw",
                                            "purchasing:return:read", "purchasing-menu-returns", 12),
                                    child("/apps/purchasing/reports", "PUR_MENU_REPORTS", "table",
                                            "purchasing:report:read", "purchasing-menu-reports", 13),
                                    child("/apps/purchasing/settings", "PUR_MENU_SETTINGS", "settings",
                                            "purchasing:settings:manage", "purchasing-menu-settings", 14)),
                            "package", "purchasing-menu-root")),
                    List.of(),
                    List.of(
                            "inventory.voucher.posted",
                            "workflow.instance.completed",
                            "doctpl.email.sent")),
            new ModuleDescriptor(
                    ModuleKey.ACCOUNTING,
                    "MODULE_ACCOUNTING_NAME",
                    "MODULE_ACCOUNTING_DESCRIPTION",
                    "1.0.0",
                    List.of(ModuleKey.CATALOG, ModuleKey.ORG_STRUCTURE, ModuleKey.EMPLOYEE,
                            ModuleKey.FORM, ModuleKey.WORKFLOW, ModuleKey.DOCUMENT_TEMPLATE,
                            ModuleKey.IN_APP_NOTIFICATION),
                    List.of(
                            "accounting:workspace:read",
                            "accounting:settings:manage",
                            "accounting:coa:read",
                            "accounting:coa:manage",
                            "accounting:coa:approve",
                            "accounting:treasury:read",
                            "accounting:treasury:manage",
                            "accounting:treasury:execute",
                            "accounting:period:read",
                            "accounting:period:manage",
                            "accounting:period:approve",
                            "accounting:request:read",
                            "accounting:request:create",
                            "accounting:request:approve",
                            "accounting:voucher:read",
                            "accounting:voucher:create",
                            "accounting:voucher:approve",
                            "accounting:voucher:execute",
                            "accounting:advance:read",
                            "accounting:advance:create",
                            "accounting:advance:approve",
                            "accounting:claim:read",
                            "accounting:claim:create",
                            "accounting:claim:approve",
                            "accounting:bank:read",
                            "accounting:bank:manage",
                            "accounting:arap:read",
                            "accounting:arap:manage",
                            "accounting:arap:approve",
                            "accounting:paymentrun:read",
                            "accounting:paymentrun:manage",
                            "accounting:paymentrun:approve",
                            "accounting:matrix:read",
                            "accounting:matrix:manage",
                            "accounting:matrix:approve",
                            "accounting:gl:read",
                            "accounting:gl:create",
                            "accounting:gl:manage",
                            "accounting:gl:approve",
                            "accounting:cost:manage",
                            "accounting:asset:read",
                            "accounting:asset:manage",
                            "accounting:asset:approve",
                            "accounting:vat:read",
                            "accounting:vat:manage",
                            "accounting:closing:manage",
                            "accounting:fs:read",
                            "accounting:fs:manage",
                            "accounting:fs:approve",
                            "accounting:audit-adj:create",
                            "accounting:audit-adj:approve",
                            "accounting:ipo:read",
                            "accounting:ipo:manage",
                            "accounting:rpt:read",
                            "accounting:rpt:manage",
                            "accounting:consolidation:read",
                            "accounting:consolidation:manage",
                            "accounting:ifrs:read",
                            "accounting:ifrs:manage",
                            "accounting:audit:read",
                            "accounting:doc:output"),
                    BOTH,
                    true,
                    170,
                    List.of(screen("/apps/accounting", "ACC_SCREEN_TITLE", "accounting:workspace:read", 170,
                            "op-accounting-app", BOTH, false, null, List.of(
                                    child("/apps/accounting/home", "ACC_MENU_HOME", "home",
                                            "accounting:workspace:read", "accounting-menu-home", 1),
                                    child("/apps/accounting/setup", "ACC_MENU_SETUP", "layers",
                                            "accounting:coa:read", "accounting-menu-setup", 2),
                                    child("/apps/accounting/treasury-setup", "ACC_MENU_TREASURY_SETUP", "database",
                                            "accounting:treasury:read", "accounting-menu-treasury-setup", 3),
                                    child("/apps/accounting/requests", "ACC_MENU_REQUESTS", "file-plus",
                                            "accounting:request:read", "accounting-menu-requests", 4),
                                    child("/apps/accounting/cashbook", "ACC_MENU_CASHBOOK", "dollar-sign",
                                            "accounting:voucher:read", "accounting-menu-cashbook", 5),
                                    child("/apps/accounting/advances", "ACC_MENU_ADVANCES", "user",
                                            "accounting:advance:read", "accounting-menu-advances", 6),
                                    child("/apps/accounting/bank-recon", "ACC_MENU_BANK_RECON", "columns",
                                            "accounting:bank:read", "accounting-menu-bank-recon", 7),
                                    child("/apps/accounting/ar-ap", "ACC_MENU_AR_AP", "table",
                                            "accounting:arap:read", "accounting-menu-ar-ap", 8),
                                    child("/apps/accounting/payment-runs", "ACC_MENU_PAYMENT_RUNS", "send",
                                            "accounting:paymentrun:read", "accounting-menu-payment-runs", 9),
                                    child("/apps/accounting/posting-matrix", "ACC_MENU_POSTING_MATRIX", "grid",
                                            "accounting:matrix:read", "accounting-menu-posting-matrix", 10),
                                    child("/apps/accounting/gl", "ACC_MENU_GL", "list",
                                            "accounting:gl:read", "accounting-menu-gl", 11),
                                    child("/apps/accounting/assets", "ACC_MENU_ASSETS", "package",
                                            "accounting:asset:read", "accounting-menu-assets", 12),
                                    child("/apps/accounting/vat", "ACC_MENU_VAT", "tag",
                                            "accounting:vat:read", "accounting-menu-vat", 13),
                                    child("/apps/accounting/closing", "ACC_MENU_CLOSING", "lock",
                                            "accounting:closing:manage", "accounting-menu-closing", 14),
                                    child("/apps/accounting/fs-dossiers", "ACC_MENU_FS_DOSSIERS", "archive",
                                            "accounting:fs:read", "accounting-menu-fs-dossiers", 15),
                                    child("/apps/accounting/equity-ipo", "ACC_MENU_EQUITY_IPO", "shield",
                                            "accounting:ipo:read", "accounting-menu-equity-ipo", 16),
                                    child("/apps/accounting/rpt-disclosure", "ACC_MENU_RPT", "alert-circle",
                                            "accounting:rpt:read", "accounting-menu-rpt", 17),
                                    child("/apps/accounting/consolidation", "ACC_MENU_CONSOLIDATION", "git-branch",
                                            "accounting:consolidation:read", "accounting-menu-consolidation", 18),
                                    child("/apps/accounting/settings", "ACC_MENU_SETTINGS", "settings",
                                            "accounting:settings:manage", "accounting-menu-settings", 19)),
                            "dollar-sign", "accounting-menu-root")),
                    List.of(),
                    List.of(
                            "inventory.voucher.posted",
                            "crm.invoice.posted",
                            "crm.rma_credit.posted",
                            "purchasing.bill.posted",
                            "purchasing.debit_note.posted",
                            "purchasing.landed_cost.posted",
                            "payroll.run.locked",
                            "workflow.instance.decided",
                            "doctpl.email.sent")));

    private static final Map<ModuleKey, ModuleDescriptor> BY_KEY = MODULES.stream()
            .collect(Collectors.toUnmodifiableMap(ModuleDescriptor::key, Function.identity()));

    private static final Map<String, ModuleKey> BY_PACKAGE_PREFIX = Map.ofEntries(
            Map.entry("com.vn9melody.openerp.plugins.catalog.", ModuleKey.CATALOG),
            Map.entry("com.vn9melody.openerp.plugins.organization.", ModuleKey.ORG_STRUCTURE),
            Map.entry("com.vn9melody.openerp.plugins.employee.", ModuleKey.EMPLOYEE),
            Map.entry("com.vn9melody.openerp.plugins.form.", ModuleKey.FORM),
            Map.entry("com.vn9melody.openerp.plugins.workflow.", ModuleKey.WORKFLOW),
            Map.entry("com.vn9melody.openerp.plugins.attendance.", ModuleKey.ATTENDANCE),
            Map.entry("com.vn9melody.openerp.plugins.doctpl.", ModuleKey.DOCUMENT_TEMPLATE),
            Map.entry("com.vn9melody.openerp.plugins.inappnotification.", ModuleKey.IN_APP_NOTIFICATION),
            Map.entry("com.vn9melody.openerp.plugins.office.", ModuleKey.OFFICE_WEBAPP),
            Map.entry("com.vn9melody.openerp.plugins.inventory.", ModuleKey.INVENTORY),
            Map.entry("com.vn9melody.openerp.plugins.crm.", ModuleKey.CRM),
            Map.entry("com.vn9melody.openerp.plugins.purchasing.", ModuleKey.PURCHASING),
            Map.entry("com.vn9melody.openerp.plugins.accounting.", ModuleKey.ACCOUNTING));

    private static final Set<String> ALL_PERMISSIONS;

    static {
        LinkedHashSet<String> permissions = new LinkedHashSet<>();
        for (ModuleDescriptor descriptor : MODULES) {
            permissions.addAll(descriptor.permissions());
        }
        permissions.addAll(CORE_PERMISSIONS);
        ALL_PERMISSIONS = Set.copyOf(permissions);
    }

    public List<ModuleDescriptor> all() {
        return MODULES;
    }

    public Optional<ModuleDescriptor> find(ModuleKey key) {
        return key == null ? Optional.empty() : Optional.ofNullable(BY_KEY.get(key));
    }

    public Optional<ModuleDescriptor> find(String keyValue) {
        return ModuleKey.fromString(keyValue).flatMap(this::find);
    }

    /** Modules that directly depend on {@code key}, ordered by registry order. */
    public List<ModuleDescriptor> dependentsOf(ModuleKey key) {
        return MODULES.stream()
                .filter(descriptor -> descriptor.dependencies().contains(key))
                .sorted(Comparator.comparingInt(ModuleDescriptor::order))
                .toList();
    }

    public Set<String> allPermissions() {
        return ALL_PERMISSIONS;
    }

    public List<ModuleDescriptor> defaults() {
        return MODULES.stream()
                .filter(ModuleDescriptor::defaultEnabled)
                .sorted(Comparator.comparingInt(ModuleDescriptor::order))
                .toList();
    }

    /** Resolves the owning module from a legacy {@code plugins.<x>.*} class or sub-package. */
    public Optional<ModuleKey> moduleForPackage(String packageName) {
        if (packageName == null || packageName.isBlank()) {
            return Optional.empty();
        }
        for (Map.Entry<String, ModuleKey> entry : BY_PACKAGE_PREFIX.entrySet()) {
            if (packageName.startsWith(entry.getKey())) {
                return Optional.of(entry.getValue());
            }
        }
        return Optional.empty();
    }

    public Optional<ModuleKey> moduleForResourceClass(Class<?> resourceClass) {
        return resourceClass == null ? Optional.empty() : moduleForPackage(resourceClass.getPackageName());
    }

    /** Modules ordered for display (registry order, then key name for deterministic ties). */
    public List<ModuleDescriptor> ordered() {
        List<ModuleDescriptor> copy = new ArrayList<>(MODULES);
        copy.sort(Comparator.comparingInt(ModuleDescriptor::order)
                .thenComparing(descriptor -> descriptor.key().value()));
        return List.copyOf(copy);
    }

    private static ModuleScreenDefinition screen(String route, String titleKey, String permission,
                                                int order, String tagName, List<ModulePlatform> platforms) {
        return screen(route, titleKey, permission, order, tagName, platforms, false, null, null, null, null);
    }

    private static ModuleScreenDefinition screen(String route, String titleKey, String permission,
                                                int order, String tagName, List<ModulePlatform> platforms,
                                                boolean readOnly, String isolation,
                                                List<ModuleScreenDefinition.ModuleMenuChild> children,
                                                String icon, String itemId) {
        return new ModuleScreenDefinition(route, titleKey, permission, order, "WEB_COMPONENT",
                tagName, platforms, readOnly, isolation, children, icon, itemId);
    }

    private static ModuleScreenDefinition.ModuleMenuChild child(String route, String titleKey,
                                                               String icon, String permission,
                                                               String itemId, int order) {
        return new ModuleScreenDefinition.ModuleMenuChild(route, titleKey, icon, permission, itemId, order);
    }
}
