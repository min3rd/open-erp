package com.vn9melody.openerp.plugins.accounting.bootstrap;

import java.util.List;
import java.util.Set;

/** Exact 1-1 mirror of ModuleRegistry accounting permissions (61 codes) and SME default roles. */
public final class AccountingRolePermissionMatrix {

    private AccountingRolePermissionMatrix() {}

    public static final String TENANT_OWNER = "TENANT_OWNER";
    public static final String TENANT_ADMIN = "TENANT_ADMIN";

    public static final List<String> PERMISSIONS = List.of(
            "accounting:workspace:read",
            "accounting:settings:manage",
            "accounting:coa:read", "accounting:coa:manage", "accounting:coa:approve",
            "accounting:treasury:read", "accounting:treasury:manage", "accounting:treasury:execute",
            "accounting:period:read", "accounting:period:manage", "accounting:period:approve",
            "accounting:request:read", "accounting:request:create", "accounting:request:approve",
            "accounting:voucher:read", "accounting:voucher:create", "accounting:voucher:approve", "accounting:voucher:execute",
            "accounting:advance:read", "accounting:advance:create", "accounting:advance:approve",
            "accounting:claim:read", "accounting:claim:create", "accounting:claim:approve",
            "accounting:bank:read", "accounting:bank:manage",
            "accounting:arap:read", "accounting:arap:manage", "accounting:arap:approve",
            "accounting:paymentrun:read", "accounting:paymentrun:manage", "accounting:paymentrun:approve",
            "accounting:matrix:read", "accounting:matrix:manage", "accounting:matrix:approve",
            "accounting:gl:read", "accounting:gl:create", "accounting:gl:manage", "accounting:gl:approve",
            "accounting:cost:manage",
            "accounting:asset:read", "accounting:asset:manage", "accounting:asset:approve",
            "accounting:vat:read", "accounting:vat:manage",
            "accounting:closing:manage",
            "accounting:fs:read", "accounting:fs:manage", "accounting:fs:approve",
            "accounting:audit-adj:create", "accounting:audit-adj:approve",
            "accounting:ipo:read", "accounting:ipo:manage",
            "accounting:rpt:read", "accounting:rpt:manage",
            "accounting:consolidation:read", "accounting:consolidation:manage",
            "accounting:ifrs:read", "accounting:ifrs:manage",
            "accounting:audit:read",
            "accounting:doc:output");

    public record RoleDefault(String roleCode, String displayName, String description,
                              Set<String> permissions) {}

    public static final List<RoleDefault> ROLE_DEFAULTS = List.of(
            new RoleDefault("ACC_EMPLOYEE", "Accounting Requester", "Submits payment requests, advances, and claims",
                    Set.of("accounting:workspace:read", "accounting:request:read", "accounting:request:create",
                            "accounting:advance:read", "accounting:advance:create",
                            "accounting:claim:read", "accounting:claim:create")),
            new RoleDefault("DEPT_MANAGER", "Department Manager", "Approves department payment requests and advances",
                    Set.of("accounting:workspace:read", "accounting:request:read", "accounting:request:approve",
                            "accounting:advance:read", "accounting:advance:approve",
                            "accounting:claim:read", "accounting:claim:approve")),
            new RoleDefault("ACC_AP_AR", "AP/AR Accountant", "Vouchers, bank recon, AR/AP, offsets, VAT",
                    Set.of("accounting:workspace:read", "accounting:coa:read", "accounting:treasury:read",
                            "accounting:request:read", "accounting:voucher:read", "accounting:voucher:create",
                            "accounting:advance:read", "accounting:claim:read", "accounting:claim:approve",
                            "accounting:bank:read", "accounting:bank:manage",
                            "accounting:arap:read", "accounting:arap:manage",
                            "accounting:paymentrun:read", "accounting:paymentrun:manage",
                            "accounting:vat:read", "accounting:vat:manage",
                            "accounting:audit:read", "accounting:doc:output")),
            new RoleDefault("ACC_CASHIER", "Cashier", "Executes approved cash receipts and disbursements",
                    Set.of("accounting:workspace:read", "accounting:treasury:read", "accounting:treasury:execute",
                            "accounting:voucher:read", "accounting:voucher:execute", "accounting:doc:output")),
            new RoleDefault("ACC_GL", "General Ledger Accountant", "Journals, cost 154, assets, VAT, FS drafts",
                    Set.of("accounting:workspace:read", "accounting:coa:read", "accounting:period:read",
                            "accounting:matrix:read", "accounting:gl:read", "accounting:gl:create", "accounting:gl:manage",
                            "accounting:cost:manage", "accounting:asset:read", "accounting:asset:manage",
                            "accounting:vat:read", "accounting:vat:manage", "accounting:fs:read", "accounting:fs:manage",
                            "accounting:audit:read", "accounting:doc:output")),
            new RoleDefault("CHIEF_ACCOUNTANT", "Chief Accountant", "Approves vouchers, GL, closing, FS level 2",
                    Set.copyOf(PERMISSIONS)),
            new RoleDefault("CFO", "Chief Financial Officer", "Executive finance, Maker-Checker, FS sign-off",
                    Set.copyOf(PERMISSIONS)),
            new RoleDefault("BOARD_IR", "Board / IR Committee", "RPT resolutions, TT96 disclosures, IPO proceeds",
                    Set.of("accounting:workspace:read", "accounting:fs:read", "accounting:ipo:read", "accounting:ipo:manage",
                            "accounting:rpt:read", "accounting:rpt:manage", "accounting:consolidation:read",
                            "accounting:audit:read", "accounting:doc:output")),
            new RoleDefault("AUDITOR", "External Auditor", "Read-only ledger and audit trail + AJE proposal",
                    Set.of("accounting:workspace:read", "accounting:coa:read", "accounting:period:read",
                            "accounting:treasury:read", "accounting:voucher:read", "accounting:bank:read",
                            "accounting:arap:read", "accounting:gl:read", "accounting:asset:read", "accounting:vat:read",
                            "accounting:fs:read", "accounting:audit-adj:create", "accounting:audit:read")));
}
