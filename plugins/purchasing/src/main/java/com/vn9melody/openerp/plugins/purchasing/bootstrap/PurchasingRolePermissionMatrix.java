package com.vn9melody.openerp.plugins.purchasing.bootstrap;

import java.util.List;
import java.util.Set;

/** Exact 1-1 mirror of ModuleRegistry purchasing permissions and SME default roles. */
public final class PurchasingRolePermissionMatrix {

    private PurchasingRolePermissionMatrix() {}

    public static final String TENANT_OWNER = "TENANT_OWNER";
    public static final String TENANT_ADMIN = "TENANT_ADMIN";
    public static final String WORKFLOW_TASK_ACTION = "workflow:task:action";

    public static final List<String> PERMISSIONS = List.of(
            "purchasing:workspace:read",
            "purchasing:supplier:read", "purchasing:supplier:manage",
            "purchasing:supplier:approve", "purchasing:supplier:blacklist",
            "purchasing:avl:read", "purchasing:avl:manage",
            "purchasing:budget:read", "purchasing:budget:manage",
            "purchasing:pr:read", "purchasing:pr:create", "purchasing:pr:approve",
            "purchasing:rfq:read", "purchasing:rfq:manage", "purchasing:rfq:approve",
            "purchasing:po:read", "purchasing:po:manage", "purchasing:po:approve",
            "purchasing:ses:read", "purchasing:ses:create", "purchasing:ses:approve",
            "purchasing:cost:read", "purchasing:cost:manage",
            "purchasing:bill:read", "purchasing:bill:manage", "purchasing:bill:override",
            "purchasing:payment:read", "purchasing:payment:manage",
            "purchasing:ap:read", "purchasing:ap:approve",
            "purchasing:return:read", "purchasing:return:manage",
            "purchasing:report:read", "purchasing:audit:read",
            "purchasing:settings:manage", "purchasing:doc:output");

    public record RoleDefault(String roleCode, String displayName, String description,
                              Set<String> permissions) {}

    public static final List<RoleDefault> ROLE_DEFAULTS = List.of(
            new RoleDefault("PUR_REQUESTER", "Purchasing Requester", "Creates purchase requisitions",
                    Set.of("purchasing:workspace:read", "purchasing:pr:read", "purchasing:pr:create",
                            "purchasing:budget:read")),
            new RoleDefault("PUR_BUYER", "Purchasing Buyer", "Manages suppliers, RFQs, and POs",
                    Set.of("purchasing:workspace:read", "purchasing:supplier:read", "purchasing:supplier:manage",
                            "purchasing:avl:read", "purchasing:avl:manage", "purchasing:budget:read",
                            "purchasing:pr:read", "purchasing:pr:create",
                            "purchasing:rfq:read", "purchasing:rfq:manage",
                            "purchasing:po:read", "purchasing:po:manage",
                            "purchasing:return:read", "purchasing:return:manage",
                            "purchasing:doc:output", "purchasing:report:read")),
            new RoleDefault("PUR_MANAGER", "Purchasing Manager", "Approves PRs, RFQs, POs, and returns",
                    Set.of("purchasing:workspace:read", "purchasing:supplier:read", "purchasing:supplier:manage",
                            "purchasing:supplier:blacklist", "purchasing:avl:read", "purchasing:avl:manage",
                            "purchasing:budget:read", "purchasing:pr:read", "purchasing:pr:approve",
                            "purchasing:rfq:read", "purchasing:rfq:approve",
                            "purchasing:po:read", "purchasing:po:approve",
                            "purchasing:return:read", "purchasing:return:manage",
                            "purchasing:report:read", "purchasing:audit:read", "purchasing:doc:output")),
            new RoleDefault("DEPT_MANAGER", "Department Manager", "Approves department PRs and SES",
                    Set.of("purchasing:workspace:read", "purchasing:budget:read",
                            "purchasing:pr:read", "purchasing:pr:approve",
                            "purchasing:ses:read", "purchasing:ses:create", "purchasing:ses:approve")),
            new RoleDefault("AP_ACCOUNTANT", "Accounts Payable Accountant", "Bills, 3-way match, payments",
                    Set.of("purchasing:workspace:read", "purchasing:supplier:read", "purchasing:supplier:manage",
                            "purchasing:po:read", "purchasing:cost:read", "purchasing:cost:manage",
                            "purchasing:bill:read", "purchasing:bill:manage",
                            "purchasing:payment:read", "purchasing:payment:manage",
                            "purchasing:ap:read", "purchasing:return:read",
                            "purchasing:report:read", "purchasing:audit:read", "purchasing:doc:output")),
            new RoleDefault("CFO", "Chief Financial Officer", "Approves bank changes, overrides, budgets",
                    Set.copyOf(PERMISSIONS)),
            new RoleDefault("AUDITOR", "Internal Auditor", "Read-only purchasing audit",
                    Set.of("purchasing:workspace:read", "purchasing:supplier:read", "purchasing:avl:read",
                            "purchasing:budget:read", "purchasing:pr:read", "purchasing:rfq:read",
                            "purchasing:po:read", "purchasing:ses:read", "purchasing:cost:read",
                            "purchasing:bill:read", "purchasing:payment:read", "purchasing:ap:read",
                            "purchasing:return:read", "purchasing:report:read", "purchasing:audit:read")));
}
