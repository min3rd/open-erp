package com.vn9melody.openerp.plugins.crm.bootstrap;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * CRM permission catalog and default role matrix
 * (Sprint 14 / ADR-S14-001 1.1 §4; DES-API-S14-001 1.1 §1.5,
 * Owner-confirmed 2026-12-22).
 *
 * <p>This is the single source of truth used by
 * {@link CrmRolePermissionSeeder}; it never widens the permissions of any
 * other system role and contains no commission logic.</p>
 */
public final class CrmRolePermissionMatrix {

    public static final String PERMISSION_PREFIX = "crm:";
    public static final String WORKSPACE_READ = "crm:workspace:read";

    /**
     * Workflow task action permission required by {@code POST
     * /api/v1/workflow/tasks/{id}/actions} (BUG-828 / Finding A). It belongs to
     * the workflow module catalog and is granted to the CRM business approver
     * roles below (and to {@code TENANT_OWNER}/{@code TENANT_ADMIN}) by
     * {@link CrmRolePermissionSeeder} idempotently at startup; it is never
     * added to the 63 {@code crm:*} codes or to non-approver roles.
     */
    public static final String WORKFLOW_TASK_ACTION = "workflow:task:action";

    public static final String TENANT_OWNER = "TENANT_OWNER";
    public static final String TENANT_ADMIN = "TENANT_ADMIN";
    public static final String TELESALES = "TELESALES";
    public static final String SALES_REP = "SALES_REP";
    public static final String SALES_MANAGER = "SALES_MANAGER";
    public static final String BRANCH_MANAGER = "BRANCH_MANAGER";
    public static final String AR_ACCOUNTANT = "AR_ACCOUNTANT";
    public static final String CFO = "CFO";
    public static final String CS_STAFF = "CS_STAFF";
    public static final String AUDITOR = "AUDITOR";
    public static final String CRM_ADMIN = "CRM_ADMIN";

    /** CRM business approver roles allowed to act on assigned workflow tasks. */
    public static final List<String> WORKFLOW_TASK_ACTION_ROLES = List.of(
            SALES_MANAGER, BRANCH_MANAGER, AR_ACCOUNTANT, CFO, CRM_ADMIN);

    /** The 3 new global system roles required by ADR-S14-001 D-140-15. */
    public static final List<String> NEW_SYSTEM_ROLES = List.of(CFO, BRANCH_MANAGER, AUDITOR);

    /** Default CRM data scope per role (DES-API-S14-001 §1.5); enforced in TASK-808. */
    public enum DefaultDataScope {
        OWN,
        TEAM,
        BRANCH,
        ALL
    }

    public record RoleDefault(
            String roleCode,
            String displayName,
            String description,
            DefaultDataScope dataScope,
            List<String> permissions) {

        public RoleDefault {
            permissions = List.copyOf(permissions);
            if (permissions.isEmpty()) {
                throw new IllegalArgumentException("Role " + roleCode + " has no CRM permissions");
            }
            if (!permissions.contains(WORKSPACE_READ)) {
                throw new IllegalArgumentException("Role " + roleCode + " must include " + WORKSPACE_READ);
            }
            for (String permission : permissions) {
                if (!PERMISSIONS.contains(permission)) {
                    throw new IllegalArgumentException(
                            "Role " + roleCode + " references unknown CRM permission " + permission);
                }
            }
        }
    }

    /** The 63 {@code crm:*} permission codes (ADR-S14-001 §4). */
    public static final List<String> PERMISSIONS = List.of(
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
            "crm:document:output");

    private static final List<String> WORKSPACE = List.of(WORKSPACE_READ);

    private static final List<String> TELESALES_PERMISSIONS = combine(WORKSPACE, List.of(
            "crm:lead:read",
            "crm:lead:manage",
            "crm:lead:import",
            "crm:account:read",
            "crm:contact:read",
            "crm:activity:read",
            "crm:activity:manage",
            "crm:task:read",
            "crm:task:manage"));

    private static final List<String> SALES_REP_PERMISSIONS = combine(WORKSPACE, List.of(
            "crm:lead:read",
            "crm:lead:manage",
            "crm:lead:convert",
            "crm:account:read",
            "crm:account:manage",
            "crm:contact:read",
            "crm:contact:manage",
            "crm:opportunity:read",
            "crm:opportunity:manage",
            "crm:opportunity:stage-move",
            "crm:pipeline:read",
            "crm:price-list:read",
            "crm:quotation:read",
            "crm:quotation:manage",
            "crm:quotation:revise",
            "crm:sales-order:read",
            "crm:sales-order:manage",
            "crm:sales-order:confirm",
            "crm:sales-order:cancel",
            "crm:contract:read",
            "crm:payment:read",
            "crm:receivable:read",
            "crm:credit-limit:read",
            "crm:rma:read",
            "crm:rma:manage",
            "crm:ticket:read",
            "crm:ticket:manage",
            "crm:activity:read",
            "crm:activity:manage",
            "crm:task:read",
            "crm:task:manage",
            "crm:report:read",
            "crm:document:read",
            "crm:document:output"));

    private static final List<String> SALES_MANAGER_PERMISSIONS = combine(SALES_REP_PERMISSIONS, List.of(
            "crm:lead:assign",
            "crm:account:reassign",
            "crm:quotation:approve",
            "crm:credit-override:approve",
            "crm:sales-order:close-remaining",
            "crm:report:export",
            "crm:audit:read"));

    private static final List<String> BRANCH_MANAGER_PERMISSIONS = combine(SALES_MANAGER_PERMISSIONS, List.of(
            "crm:contract:approve",
            "crm:rma:approve",
            "crm:ticket:assign",
            "crm:ticket:close",
            "crm:settings:read",
            "crm:sla:read"));

    private static final List<String> AR_ACCOUNTANT_PERMISSIONS = combine(WORKSPACE, List.of(
            "crm:account:read",
            "crm:contact:read",
            "crm:opportunity:read",
            "crm:quotation:read",
            "crm:sales-order:read",
            "crm:contract:read",
            "crm:payment:read",
            "crm:payment:record",
            "crm:payment:allocate",
            "crm:receivable:read",
            "crm:receivable:export",
            "crm:credit-limit:read",
            "crm:credit-limit:manage",
            "crm:credit-override:approve",
            "crm:rma:read",
            "crm:rma:settle",
            "crm:ticket:read",
            "crm:csat:read",
            "crm:activity:read",
            "crm:task:read",
            "crm:report:read",
            "crm:report:export",
            "crm:audit:read",
            "crm:document:read",
            "crm:settings:read"));

    private static final List<String> CFO_PERMISSIONS = combine(WORKSPACE, List.of(
            "crm:lead:read",
            "crm:account:read",
            "crm:contact:read",
            "crm:opportunity:read",
            "crm:pipeline:read",
            "crm:price-list:read",
            "crm:quotation:read",
            "crm:sales-order:read",
            "crm:contract:read",
            "crm:payment:read",
            "crm:receivable:read",
            "crm:receivable:export",
            "crm:credit-limit:read",
            "crm:credit-limit:manage",
            "crm:rma:read",
            "crm:ticket:read",
            "crm:sla:read",
            "crm:csat:read",
            "crm:activity:read",
            "crm:task:read",
            "crm:report:read",
            "crm:report:export",
            "crm:settings:read",
            "crm:audit:read",
            "crm:document:read",
            "crm:document:output",
            "crm:quotation:approve",
            "crm:contract:approve",
            "crm:credit-override:approve",
            "crm:rma:approve",
            "crm:rma:settle",
            "crm:payment:reverse"));

    private static final List<String> CS_STAFF_PERMISSIONS = combine(WORKSPACE, List.of(
            "crm:account:read",
            "crm:contact:read",
            "crm:sales-order:read",
            "crm:contract:read",
            "crm:rma:read",
            "crm:rma:manage",
            "crm:ticket:read",
            "crm:ticket:manage",
            "crm:ticket:close",
            "crm:csat:read",
            "crm:csat:manage",
            "crm:sla:read",
            "crm:activity:read",
            "crm:activity:manage",
            "crm:task:read",
            "crm:task:manage",
            "crm:report:read",
            "crm:document:read"));

    private static final List<String> AUDITOR_PERMISSIONS = combine(WORKSPACE, List.of(
            "crm:lead:read",
            "crm:account:read",
            "crm:contact:read",
            "crm:opportunity:read",
            "crm:pipeline:read",
            "crm:price-list:read",
            "crm:quotation:read",
            "crm:sales-order:read",
            "crm:contract:read",
            "crm:payment:read",
            "crm:receivable:read",
            "crm:credit-limit:read",
            "crm:rma:read",
            "crm:ticket:read",
            "crm:sla:read",
            "crm:csat:read",
            "crm:activity:read",
            "crm:task:read",
            "crm:report:read",
            "crm:settings:read",
            "crm:audit:read",
            "crm:document:read",
            "crm:receivable:export",
            "crm:report:export"));

    /** Default mapping for the 9 CRM business roles (DES-API-S14-001 §1.5). */
    public static final List<RoleDefault> ROLE_DEFAULTS = List.of(
            new RoleDefault(TELESALES, "Telesales / Marketing",
                    "Lead capture and follow-up within own scope",
                    DefaultDataScope.OWN, TELESALES_PERMISSIONS),
            new RoleDefault(SALES_REP, "Sales Representative",
                    "Own-scope lead-to-order sales operations",
                    DefaultDataScope.OWN, SALES_REP_PERMISSIONS),
            new RoleDefault(SALES_MANAGER, "Sales Manager",
                    "Team-scope sales management and approvals",
                    DefaultDataScope.TEAM, SALES_MANAGER_PERMISSIONS),
            new RoleDefault(BRANCH_MANAGER, "Branch Manager",
                    "Branch-scope sales, contract and RMA approvals",
                    DefaultDataScope.BRANCH, BRANCH_MANAGER_PERMISSIONS),
            new RoleDefault(AR_ACCOUNTANT, "AR Accountant",
                    "Branch-scope receivables, payments and credit maker",
                    DefaultDataScope.BRANCH, AR_ACCOUNTANT_PERMISSIONS),
            new RoleDefault(CFO, "Chief Financial Officer",
                    "Tenant-wide read, approval and reversal authority",
                    DefaultDataScope.ALL, CFO_PERMISSIONS),
            new RoleDefault(CS_STAFF, "Customer Service Staff",
                    "Own-scope tickets, RMA intake and CSAT",
                    DefaultDataScope.OWN, CS_STAFF_PERMISSIONS),
            new RoleDefault(AUDITOR, "Auditor",
                    "Tenant-wide read-only audit and export access",
                    DefaultDataScope.ALL, AUDITOR_PERMISSIONS),
            new RoleDefault(CRM_ADMIN, "CRM Administrator",
                    "Full CRM module configuration and operations",
                    DefaultDataScope.ALL, PERMISSIONS));

    private CrmRolePermissionMatrix() {
    }

    public static Optional<RoleDefault> findRoleDefault(String roleCode) {
        if (roleCode == null) {
            return Optional.empty();
        }
        return ROLE_DEFAULTS.stream()
                .filter(defaultRole -> defaultRole.roleCode().equals(roleCode))
                .findFirst();
    }

    /**
     * True when the role receives {@link #WORKFLOW_TASK_ACTION} (BUG-828):
     * the 5 CRM business approver roles plus the tenant owner/admin fallback
     * roles (the latter also receive it from {@code ModulePermissionSeeder}).
     */
    public static boolean grantsWorkflowTaskAction(String roleCode) {
        if (roleCode == null) {
            return false;
        }
        String normalized = roleCode.trim().toUpperCase(java.util.Locale.ROOT);
        return WORKFLOW_TASK_ACTION_ROLES.contains(normalized)
                || TENANT_OWNER.equals(normalized)
                || TENANT_ADMIN.equals(normalized);
    }

    /** Effective permission codes granted by {@code roleCode} for HTTP test headers. */
    public static List<String> permissionsWithWorkflowAction(String roleCode) {
        List<String> permissions = new ArrayList<>(findRoleDefault(roleCode)
                .map(RoleDefault::permissions)
                .orElse(List.of()));
        if (grantsWorkflowTaskAction(roleCode) && !permissions.contains(WORKFLOW_TASK_ACTION)) {
            permissions.add(WORKFLOW_TASK_ACTION);
        }
        return List.copyOf(permissions);
    }

    private static List<String> combine(List<String> first, List<String> second) {
        Set<String> merged = new LinkedHashSet<>(first);
        merged.addAll(second);
        return List.copyOf(new ArrayList<>(merged));
    }
}
