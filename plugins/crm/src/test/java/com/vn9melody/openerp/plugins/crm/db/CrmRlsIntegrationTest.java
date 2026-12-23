package com.vn9melody.openerp.plugins.crm.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.vn9melody.openerp.plugins.crm.support.CrmDbTestSupport;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.util.List;
import java.util.TreeSet;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-805 integration test on real PostgreSQL 16: the 41 CRM tables from
 * DES-DB-S14-001 1.1, ENABLE+FORCE RLS and tenant policy, grants for the
 * {@code openerp_app} runtime role, fail-closed behaviour without a tenant GUC,
 * tenant isolation under {@code openerp_app}, and the Referral columns /
 * constraints / indexes on {@code crm_accounts} and {@code crm_leads}.
 *
 * <p>Uses the dedicated database {@code openerp_test_s14_805_rls}; no H2, no
 * mocks, no shared database.</p>
 */
class CrmRlsIntegrationTest {

    private static final String DB =
            System.getProperty("crm.db.rls", "openerp_test_s14_805_rls");
    private static final List<String> CRM_TABLES = CrmDbTestSupport.CRM_TABLES;
    private static final List<String> APPEND_ONLY = CrmDbTestSupport.APPEND_ONLY_TABLES;
    private static final List<String> NORMAL_TABLES = CRM_TABLES.stream()
            .filter(table -> !APPEND_ONLY.contains(table))
            .toList();

    @BeforeAll
    static void prepareDatabase() throws Exception {
        CrmDbTestSupport.recreateDatabase(DB);
        CrmDbTestSupport.migrate(DB, null);
        CrmDbTestSupport.ensureAppPassword(DB);
    }

    @AfterAll
    static void cleanup() {
        CrmDbTestSupport.dropDatabaseQuietly(DB);
    }

    // -----------------------------------------------------------------
    // Schema, RLS, grants
    // -----------------------------------------------------------------

    @Test
    @DisplayName("41 bảng crm_* tồn tại, ENABLE+FORCE RLS + policy pol_<table>_tenant, tenant_id NOT NULL, không bảng hoa hồng")
    void all41CrmTablesHaveRlsForceAndTenantPolicy() throws SQLException {
        try (Connection connection = CrmDbTestSupport.ownerConnection(DB)) {
            List<String> actual = CrmDbTestSupport.strings(connection,
                    "SELECT c.relname FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                            + "WHERE n.nspname = 'public' AND c.relkind = 'r' "
                            + "AND c.relname LIKE 'crm\\_%' ORDER BY c.relname");
            assertEquals(new TreeSet<>(CRM_TABLES), new TreeSet<>(actual),
                    "Public schema must contain exactly the 41 designed crm_* tables");
            assertEquals(41, actual.size(), "Exactly 41 crm_* tables (no commission/extra tables)");
            for (String table : actual) {
                assertFalse(table.toLowerCase().contains("commission"),
                        "No commission table is allowed: " + table);
            }

            for (String table : CRM_TABLES) {
                assertEquals(1L, CrmDbTestSupport.count(connection,
                        "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                                + "WHERE n.nspname = 'public' AND c.relname = ? "
                                + "AND c.relrowsecurity AND c.relforcerowsecurity", table),
                        table + " must have ENABLE + FORCE ROW LEVEL SECURITY");
                assertEquals(1L, CrmDbTestSupport.count(connection,
                        "SELECT count(*) FROM pg_policies WHERE schemaname = 'public' AND tablename = ? "
                                + "AND policyname = ? AND qual LIKE '%op_current_tenant%' "
                                + "AND with_check LIKE '%op_current_tenant%'",
                        table, "pol_" + table + "_tenant"),
                        table + " must have policy pol_" + table + "_tenant using op_current_tenant()");
                assertEquals(1L, CrmDbTestSupport.count(connection,
                        "SELECT count(*) FROM information_schema.columns WHERE table_schema = 'public' "
                                + "AND table_name = ? AND column_name = 'tenant_id' AND is_nullable = 'NO'",
                        table), table + " must have tenant_id UUID NOT NULL");
            }
        }
    }

    @Test
    @DisplayName("openerp_app không superuser/bypass/owner; grant đúng bảng thường vs append-only; trigger append-only tồn tại")
    void runtimeRoleGrantsAndAppendOnlyTriggersMatchDesign() throws SQLException {
        try (Connection connection = CrmDbTestSupport.ownerConnection(DB)) {
            try (PreparedStatement ps = connection.prepareStatement(
                    "SELECT rolsuper, rolbypassrls FROM pg_roles WHERE rolname = 'openerp_app'");
                 ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next(), "openerp_app role must exist");
                assertFalse(rs.getBoolean(1), "openerp_app must be NOSUPERUSER");
                assertFalse(rs.getBoolean(2), "openerp_app must be NOBYPASSRLS");
            }
            assertEquals(0L, CrmDbTestSupport.count(connection,
                    "SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace "
                            + "JOIN pg_roles r ON r.oid = c.relowner "
                            + "WHERE n.nspname = 'public' AND r.rolname = 'openerp_app'"),
                    "openerp_app must not own public relations");
            assertTrue(CrmDbTestSupport.count(connection,
                    "SELECT count(*) FROM pg_roles WHERE rolname = 'openerp_app' "
                            + "AND has_function_privilege('openerp_app', 'public.op_current_tenant()', 'EXECUTE')") == 1L,
                    "openerp_app must execute op_current_tenant()");

            for (String table : CRM_TABLES) {
                assertTrue(hasTablePrivilege(connection, table, "SELECT"),
                        "openerp_app needs SELECT on " + table);
                assertTrue(hasTablePrivilege(connection, table, "INSERT"),
                        "openerp_app needs INSERT on " + table);
                boolean appendOnly = APPEND_ONLY.contains(table);
                assertEquals(!appendOnly, hasTablePrivilege(connection, table, "UPDATE"),
                        table + " UPDATE privilege must match the design");
                assertEquals(!appendOnly, hasTablePrivilege(connection, table, "DELETE"),
                        table + " DELETE privilege must match the design");
            }

            for (String table : APPEND_ONLY) {
                assertEquals(1L, CrmDbTestSupport.count(connection,
                        "SELECT count(*) FROM pg_trigger tg JOIN pg_class c ON c.oid = tg.tgrelid "
                                + "JOIN pg_namespace n ON n.oid = c.relnamespace "
                                + "WHERE n.nspname = 'public' AND c.relname = ? "
                                + "AND NOT tg.tgisinternal AND tg.tgname = ?",
                        table, "trg_" + table + "_append_only"),
                        table + " must have the append-only trigger");
            }
            for (String table : NORMAL_TABLES) {
                assertEquals(0L, CrmDbTestSupport.count(connection,
                        "SELECT count(*) FROM pg_trigger tg JOIN pg_class c ON c.oid = tg.tgrelid "
                                + "JOIN pg_namespace n ON n.oid = c.relnamespace "
                                + "WHERE n.nspname = 'public' AND c.relname = ? "
                                + "AND NOT tg.tgisinternal AND tg.tgname = ?",
                        table, "trg_" + table + "_append_only"),
                        table + " is not append-only and must not carry the append-only trigger");
            }
        }
    }

    // -----------------------------------------------------------------
    // Fail-closed & tenant isolation
    // -----------------------------------------------------------------

    @Test
    @DisplayName("Thiếu GUC: cả 41 bảng trả 0 dòng, INSERT bị RLS chặn, UPDATE/DELETE 0 dòng dưới openerp_app")
    void missingGucIsFailClosedForAllTablesAndWrites() throws SQLException {
        UUID tenant = CrmDbTestSupport.createTenant(DB, "rls-noguc");
        UUID accountId = UUID.randomUUID();
        UUID leadId = UUID.randomUUID();
        try (Connection owner = CrmDbTestSupport.ownerConnection(DB)) {
            insertAccount(owner, accountId, tenant, "NOGUC-ACC", "NONE", null, null, null, null, null);
            insertLead(owner, leadId, tenant, "NOGUC-LEAD", "NONE", null, null, null, null, null);
        }

        try (Connection connection = CrmDbTestSupport.appConnection(DB)) {
            for (String table : CRM_TABLES) {
                assertEquals(0L, CrmDbTestSupport.count(connection,
                        "SELECT count(*) FROM public." + table),
                        "Without GUC, " + table + " must return 0 rows (RLS fail-closed)");
            }

            SQLException accountFailure = assertThrows(SQLException.class,
                    () -> execute(connection,
                            "INSERT INTO public.crm_accounts (tenant_id, account_code, name) VALUES (?, ?, ?)",
                            tenant, "NOGUC-NEW-ACC", "No GUC"),
                    "INSERT into crm_accounts without GUC must be rejected");
            assertTrue(accountFailure.getMessage().toLowerCase().contains("row-level security"),
                    "Unexpected error: " + accountFailure.getMessage());

            SQLException leadFailure = assertThrows(SQLException.class,
                    () -> execute(connection,
                            "INSERT INTO public.crm_leads (tenant_id, lead_code, name) VALUES (?, ?, ?)",
                            tenant, "NOGUC-NEW-LEAD", "No GUC"),
                    "INSERT into crm_leads without GUC must be rejected");
            assertTrue(leadFailure.getMessage().toLowerCase().contains("row-level security"),
                    "Unexpected error: " + leadFailure.getMessage());

            SQLException diffFailure = assertThrows(SQLException.class,
                    () -> execute(connection,
                            "INSERT INTO public.crm_field_diffs (tenant_id, entity_type, entity_id, field_name) "
                                    + "VALUES (?, 'LEAD', ?, 'name')",
                            tenant, leadId),
                    "INSERT into an append-only table without GUC must be rejected");
            assertTrue(diffFailure.getMessage().toLowerCase().contains("row-level security"),
                    "Unexpected error: " + diffFailure.getMessage());

            assertEquals(0, execute(connection,
                    "UPDATE public.crm_accounts SET name = 'HACK' WHERE tenant_id = ?", tenant),
                    "UPDATE without GUC must affect 0 rows");
            assertEquals(0, execute(connection,
                    "DELETE FROM public.crm_leads WHERE tenant_id = ?", tenant),
                    "DELETE without GUC must affect 0 rows");
        }
    }

    @Test
    @DisplayName("Tenant A không thấy/ghi/sửa/xóa dữ liệu Tenant B dưới openerp_app; WITH CHECK chặn ghi chéo tenant")
    void tenantAIsIsolatedFromTenantBUnderOpenerpApp() throws SQLException {
        UUID tenantA = CrmDbTestSupport.createTenant(DB, "rls-a");
        UUID tenantB = CrmDbTestSupport.createTenant(DB, "rls-b");
        UUID accountA = UUID.randomUUID();
        UUID accountB = UUID.randomUUID();
        UUID leadA = UUID.randomUUID();
        UUID leadB = UUID.randomUUID();

        inAppTransaction(tenantA, connection -> {
            insertAccount(connection, accountA, tenantA, "ISO-ACC-A", "NONE", null, null, null, null, null);
            insertLead(connection, leadA, tenantA, "ISO-LEAD-A", "NONE", null, null, null, null, null);
            return null;
        });
        inAppTransaction(tenantB, connection -> {
            insertAccount(connection, accountB, tenantB, "ISO-ACC-B", "NONE", null, null, null, null, null);
            insertLead(connection, leadB, tenantB, "ISO-LEAD-B", "NONE", null, null, null, null, null);
            return null;
        });

        inAppTransaction(tenantA, connection -> {
            assertEquals(1L, CrmDbTestSupport.count(connection,
                    "SELECT count(*) FROM public.crm_accounts WHERE tenant_id = ?", tenantA));
            assertEquals(1L, CrmDbTestSupport.count(connection,
                    "SELECT count(*) FROM public.crm_accounts WHERE id = ?", accountA));
            assertEquals(0L, CrmDbTestSupport.count(connection,
                    "SELECT count(*) FROM public.crm_accounts WHERE id = ?", accountB),
                    "Tenant A must not read tenant B account");
            assertEquals(0L, CrmDbTestSupport.count(connection,
                    "SELECT count(*) FROM public.crm_accounts WHERE tenant_id = ?", tenantB));
            assertEquals(1L, CrmDbTestSupport.count(connection,
                    "SELECT count(*) FROM public.crm_leads WHERE tenant_id = ?", tenantA));
            assertEquals(0L, CrmDbTestSupport.count(connection,
                    "SELECT count(*) FROM public.crm_leads WHERE id = ?", leadB));

            assertEquals(0, execute(connection,
                    "UPDATE public.crm_accounts SET name = 'HACK' WHERE id = ?", accountB),
                    "Tenant A must not update tenant B rows");
            assertEquals(0, execute(connection,
                    "DELETE FROM public.crm_leads WHERE id = ?", leadB),
                    "Tenant A must not delete tenant B rows");

            SQLException crossAccount = expectFailure(connection,
                    "INSERT INTO public.crm_accounts (tenant_id, account_code, name) VALUES (?, ?, ?)",
                    tenantB, "CROSS-ACC", "Cross");
            assertTrue(crossAccount.getMessage().toLowerCase().contains("row-level security"),
                    "Unexpected error: " + crossAccount.getMessage());

            SQLException crossLead = expectFailure(connection,
                    "INSERT INTO public.crm_leads (tenant_id, lead_code, name) VALUES (?, ?, ?)",
                    tenantB, "CROSS-LEAD", "Cross");
            assertTrue(crossLead.getMessage().toLowerCase().contains("row-level security"),
                    "Unexpected error: " + crossLead.getMessage());

            SQLException crossDiff = expectFailure(connection,
                    "INSERT INTO public.crm_field_diffs (tenant_id, entity_type, entity_id, field_name) "
                            + "VALUES (?, 'LEAD', ?, 'name')",
                    tenantB, leadA);
            assertTrue(crossDiff.getMessage().toLowerCase().contains("row-level security"),
                    "Unexpected error: " + crossDiff.getMessage());

            SQLException moveRow = expectFailure(connection,
                    "UPDATE public.crm_accounts SET tenant_id = ? WHERE id = ?", tenantB, accountA);
            assertTrue(moveRow.getMessage().toLowerCase().contains("row-level security"),
                    "WITH CHECK must reject moving a row to another tenant: " + moveRow.getMessage());
            return null;
        });

        inAppTransaction(tenantB, connection -> {
            assertEquals(1L, CrmDbTestSupport.count(connection,
                    "SELECT count(*) FROM public.crm_accounts WHERE tenant_id = ?", tenantB));
            assertEquals(0L, CrmDbTestSupport.count(connection,
                    "SELECT count(*) FROM public.crm_accounts WHERE id = ?", accountA));
            assertEquals(1L, CrmDbTestSupport.count(connection,
                    "SELECT count(*) FROM public.crm_leads WHERE tenant_id = ?", tenantB));
            return null;
        });
    }

    // -----------------------------------------------------------------
    // Referral columns, constraints, indexes
    // -----------------------------------------------------------------

    @Test
    @DisplayName("Referral 6 cột + 3 index/bảng + FK; shape NONE/EMPLOYEE/CUSTOMER/OTHER; self-reference bị chặn")
    void referralColumnsConstraintsAndIndexesOnAccountsAndLeads() throws SQLException {
        UUID tenant = CrmDbTestSupport.createTenant(DB, "ref-shape");
        UUID baseAccount = UUID.randomUUID();

        try (Connection connection = CrmDbTestSupport.appConnection(DB)) {
            connection.setAutoCommit(false);
            CrmDbTestSupport.setTenant(connection, tenant);
            try {
                List<String> columns = CrmDbTestSupport.strings(connection,
                        "SELECT column_name FROM information_schema.columns "
                                + "WHERE table_schema = 'public' "
                                + "AND table_name IN ('crm_accounts','crm_leads') "
                                + "AND column_name LIKE 'referrer\\_%' "
                                + "GROUP BY column_name ORDER BY column_name");
                assertEquals(List.of("referrer_account_id", "referrer_employee_id",
                                "referrer_name", "referrer_note", "referrer_phone", "referrer_type"),
                        columns, "Both crm_accounts and crm_leads must store the 6 Referral columns");

                for (String table : List.of("crm_accounts", "crm_leads")) {
                    for (String suffix : List.of("referrer_type", "referrer_employee_id",
                            "referrer_account_id")) {
                        assertEquals(1L, CrmDbTestSupport.count(connection,
                                "SELECT count(*) FROM pg_indexes WHERE schemaname = 'public' "
                                        + "AND tablename = ? AND indexname = ?",
                                table, "idx_" + table + "_" + suffix),
                                table + " must index " + suffix);
                    }
                }
                assertEquals(1L, CrmDbTestSupport.count(connection,
                        "SELECT count(*) FROM pg_constraint WHERE conname = 'fk_crm_accounts_referrer_account' "
                                + "AND contype = 'f' AND conrelid = 'public.crm_accounts'::regclass "
                                + "AND confrelid = 'public.crm_accounts'::regclass"),
                        "crm_accounts.referrer_account_id FK must reference crm_accounts");
                assertEquals(1L, CrmDbTestSupport.count(connection,
                        "SELECT count(*) FROM pg_constraint WHERE conname = 'fk_crm_lead_referrer_account' "
                                + "AND contype = 'f' AND conrelid = 'public.crm_leads'::regclass "
                                + "AND confrelid = 'public.crm_accounts'::regclass"),
                        "crm_leads.referrer_account_id FK must reference crm_accounts");

                // ---- crm_accounts ----
                execute(connection,
                        "INSERT INTO public.crm_accounts (id, tenant_id, account_code, name) "
                                + "VALUES (?, ?, 'REF-BASE', 'Base Account')",
                        baseAccount, tenant);
                assertEquals("NONE", CrmDbTestSupport.stringValue(connection,
                        "SELECT referrer_type FROM public.crm_accounts WHERE id = ?", baseAccount),
                        "Default referrer_type must be NONE");
                assertEquals(1L, CrmDbTestSupport.count(connection,
                        "SELECT count(*) FROM public.crm_accounts WHERE id = ? "
                                + "AND referrer_employee_id IS NULL AND referrer_account_id IS NULL "
                                + "AND referrer_name IS NULL AND referrer_phone IS NULL "
                                + "AND referrer_note IS NULL", baseAccount),
                        "Default NONE must leave all other referrer columns NULL");

                // NONE clear
                insertAccount(connection, UUID.randomUUID(), tenant, "ACC-NONE", "NONE",
                        null, null, null, null, null);
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_accounts (tenant_id, account_code, name, referrer_type, "
                                        + "referrer_name) VALUES (?, 'ACC-NONE-BAD', 'Bad', 'NONE', 'X')",
                                tenant),
                        "chk_crm_accounts_referrer_shape", "NONE with referrer_name");
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_accounts (tenant_id, account_code, name, referrer_type, "
                                        + "referrer_phone) VALUES (?, 'ACC-NONE-BAD2', 'Bad', 'NONE', '090')",
                                tenant),
                        "chk_crm_accounts_referrer_shape", "NONE with referrer_phone");

                // EMPLOYEE shape
                insertAccount(connection, UUID.randomUUID(), tenant, "ACC-EMP", "EMPLOYEE",
                        UUID.randomUUID(), null, null, null, null);
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_accounts (tenant_id, account_code, name, referrer_type) "
                                        + "VALUES (?, 'ACC-EMP-BAD', 'Bad', 'EMPLOYEE')", tenant),
                        "chk_crm_accounts_referrer_shape", "EMPLOYEE without referrer_employee_id");
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_accounts (tenant_id, account_code, name, referrer_type, "
                                        + "referrer_employee_id, referrer_account_id) "
                                        + "VALUES (?, 'ACC-EMP-BAD2', 'Bad', 'EMPLOYEE', ?, ?)",
                                tenant, UUID.randomUUID(), baseAccount),
                        "chk_crm_accounts_referrer_shape", "EMPLOYEE with referrer_account_id");

                // CUSTOMER shape
                insertAccount(connection, UUID.randomUUID(), tenant, "ACC-CUS", "CUSTOMER",
                        null, baseAccount, null, null, null);
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_accounts (tenant_id, account_code, name, referrer_type) "
                                        + "VALUES (?, 'ACC-CUS-BAD', 'Bad', 'CUSTOMER')", tenant),
                        "chk_crm_accounts_referrer_shape", "CUSTOMER without referrer_account_id");
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_accounts (tenant_id, account_code, name, referrer_type, "
                                        + "referrer_employee_id, referrer_account_id) "
                                        + "VALUES (?, 'ACC-CUS-BAD2', 'Bad', 'CUSTOMER', ?, ?)",
                                tenant, UUID.randomUUID(), baseAccount),
                        "chk_crm_accounts_referrer_shape", "CUSTOMER with referrer_employee_id");

                // OTHER shape
                insertAccount(connection, UUID.randomUUID(), tenant, "ACC-OTH", "OTHER",
                        null, null, "Partner Name", "0912", "note");
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_accounts (tenant_id, account_code, name, referrer_type) "
                                        + "VALUES (?, 'ACC-OTH-BAD', 'Bad', 'OTHER')", tenant),
                        "chk_crm_accounts_referrer_shape", "OTHER without referrer_name");
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_accounts (tenant_id, account_code, name, referrer_type, "
                                        + "referrer_account_id) VALUES (?, 'ACC-OTH-BAD2', 'Bad', 'OTHER', ?)",
                                tenant, baseAccount),
                        "chk_crm_accounts_referrer_shape", "OTHER with referrer_account_id");

                // invalid type (shape check also rejects an unknown type)
                assertAnyConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_accounts (tenant_id, account_code, name, referrer_type) "
                                        + "VALUES (?, 'ACC-TYPE-BAD', 'Bad', 'BOGUS')", tenant),
                        "invalid account referrer_type",
                        "chk_crm_accounts_referrer_type", "chk_crm_accounts_referrer_shape");

                // self-reference guard (crm_accounts.referrer_account_id <> id)
                UUID selfId = UUID.randomUUID();
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_accounts (id, tenant_id, account_code, name, referrer_type, "
                                        + "referrer_account_id) VALUES (?, ?, 'ACC-SELF', 'Self', 'CUSTOMER', ?)",
                                selfId, tenant, selfId),
                        "chk_crm_accounts_referrer_not_self", "CUSTOMER self-reference");

                // FK to a non-existent account
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_accounts (tenant_id, account_code, name, referrer_type, "
                                        + "referrer_account_id) VALUES (?, 'ACC-FK-BAD', 'Bad', 'CUSTOMER', ?)",
                                tenant, UUID.randomUUID()),
                        "fk_crm_accounts_referrer_account", "CUSTOMER referrer account must exist");

                // ---- crm_leads ----
                execute(connection,
                        "INSERT INTO public.crm_leads (id, tenant_id, lead_code, name) VALUES (?, ?, 'LEAD-DEFAULT', 'Lead')",
                        UUID.randomUUID(), tenant);
                assertEquals("NONE", CrmDbTestSupport.stringValue(connection,
                        "SELECT referrer_type FROM public.crm_leads WHERE lead_code = 'LEAD-DEFAULT'"),
                        "Default lead referrer_type must be NONE");

                insertLead(connection, UUID.randomUUID(), tenant, "LEAD-NONE", "NONE",
                        null, null, null, null, null);
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_leads (tenant_id, lead_code, name, referrer_type, "
                                        + "referrer_name) VALUES (?, 'LEAD-NONE-BAD', 'Bad', 'NONE', 'X')",
                                tenant),
                        "chk_crm_lead_referrer_shape", "lead NONE with referrer_name");

                insertLead(connection, UUID.randomUUID(), tenant, "LEAD-EMP", "EMPLOYEE",
                        UUID.randomUUID(), null, null, null, null);
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_leads (tenant_id, lead_code, name, referrer_type) "
                                        + "VALUES (?, 'LEAD-EMP-BAD', 'Bad', 'EMPLOYEE')", tenant),
                        "chk_crm_lead_referrer_shape", "lead EMPLOYEE without referrer_employee_id");
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_leads (tenant_id, lead_code, name, referrer_type, "
                                        + "referrer_employee_id, referrer_account_id) "
                                        + "VALUES (?, 'LEAD-EMP-BAD2', 'Bad', 'EMPLOYEE', ?, ?)",
                                tenant, UUID.randomUUID(), baseAccount),
                        "chk_crm_lead_referrer_shape", "lead EMPLOYEE with referrer_account_id");

                insertLead(connection, UUID.randomUUID(), tenant, "LEAD-CUS", "CUSTOMER",
                        null, baseAccount, null, null, null);
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_leads (tenant_id, lead_code, name, referrer_type) "
                                        + "VALUES (?, 'LEAD-CUS-BAD', 'Bad', 'CUSTOMER')", tenant),
                        "chk_crm_lead_referrer_shape", "lead CUSTOMER without referrer_account_id");
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_leads (tenant_id, lead_code, name, referrer_type, "
                                        + "referrer_employee_id, referrer_account_id) "
                                        + "VALUES (?, 'LEAD-CUS-BAD2', 'Bad', 'CUSTOMER', ?, ?)",
                                tenant, UUID.randomUUID(), baseAccount),
                        "chk_crm_lead_referrer_shape", "lead CUSTOMER with referrer_employee_id");

                insertLead(connection, UUID.randomUUID(), tenant, "LEAD-OTH", "OTHER",
                        null, null, "Partner Name", null, null);
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_leads (tenant_id, lead_code, name, referrer_type) "
                                        + "VALUES (?, 'LEAD-OTH-BAD', 'Bad', 'OTHER')", tenant),
                        "chk_crm_lead_referrer_shape", "lead OTHER without referrer_name");
                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_leads (tenant_id, lead_code, name, referrer_type, "
                                        + "referrer_account_id) VALUES (?, 'LEAD-OTH-BAD2', 'Bad', 'OTHER', ?)",
                                tenant, baseAccount),
                        "chk_crm_lead_referrer_shape", "lead OTHER with referrer_account_id");

                assertAnyConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_leads (tenant_id, lead_code, name, referrer_type) "
                                        + "VALUES (?, 'LEAD-TYPE-BAD', 'Bad', 'BOGUS')", tenant),
                        "invalid lead referrer_type",
                        "chk_crm_lead_referrer_type", "chk_crm_lead_referrer_shape");

                assertConstraint(expectFailure(connection,
                                "INSERT INTO public.crm_leads (tenant_id, lead_code, name, referrer_type, "
                                        + "referrer_account_id) VALUES (?, 'LEAD-FK-BAD', 'Bad', 'CUSTOMER', ?)",
                                tenant, UUID.randomUUID()),
                        "fk_crm_lead_referrer_account", "lead CUSTOMER referrer account must exist");

                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    @Test
    @DisplayName("Referrer account khác tenant không đọc được dưới RLS (join trả 0) dù FK DB tồn tại")
    void crossTenantReferrerAccountIsInvisibleUnderRls() throws SQLException {
        UUID tenantA = CrmDbTestSupport.createTenant(DB, "ref-xa");
        UUID tenantB = CrmDbTestSupport.createTenant(DB, "ref-xb");
        UUID accountB = UUID.randomUUID();
        inAppTransaction(tenantB, connection -> {
            insertAccount(connection, accountB, tenantB, "X-ACC-B", "NONE", null, null, null, null, null);
            return null;
        });

        try (Connection connection = CrmDbTestSupport.appConnection(DB)) {
            connection.setAutoCommit(false);
            CrmDbTestSupport.setTenant(connection, tenantA);
            try {
                assertEquals(0L, CrmDbTestSupport.count(connection,
                        "SELECT count(*) FROM public.crm_accounts WHERE id = ?", accountB),
                        "Tenant A must not read tenant B referrer account");
                assertEquals(0L, CrmDbTestSupport.count(connection,
                        "SELECT count(*) FROM public.crm_accounts WHERE tenant_id = ?", tenantB),
                        "Tenant A must not read any tenant B account");

                // PostgreSQL FK checks bypass RLS (DES-DB §2.2 requires the service to
                // validate the referrer through an RLS-scoped query). The referrer row
                // stays invisible to tenant A even when referenced by a lead.
                UUID leadId = UUID.randomUUID();
                insertLead(connection, leadId, tenantA, "X-LEAD", "CUSTOMER",
                        null, accountB, null, null, null);
                assertEquals(0L, CrmDbTestSupport.count(connection,
                        "SELECT count(*) FROM public.crm_leads l "
                                + "JOIN public.crm_accounts a ON a.id = l.referrer_account_id "
                                + "WHERE l.id = ?", leadId),
                        "Cross-tenant referrer must not be resolvable/readable under tenant A RLS");
            } finally {
                connection.rollback();
            }
        }
    }

    // -----------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------

    private interface SqlWork<T> {
        T apply(Connection connection) throws SQLException;
    }

    private static <T> T inAppTransaction(UUID tenantId, SqlWork<T> work) throws SQLException {
        try (Connection connection = CrmDbTestSupport.appConnection(DB)) {
            connection.setAutoCommit(false);
            CrmDbTestSupport.setTenant(connection, tenantId);
            try {
                T result = work.apply(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    private static boolean hasTablePrivilege(Connection connection, String table, String privilege)
            throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT has_table_privilege('openerp_app', 'public.' || ?, ?)")) {
            ps.setString(1, table);
            ps.setString(2, privilege);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    private static int execute(Connection connection, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = prepare(connection, sql, params)) {
            return ps.executeUpdate();
        }
    }

    private static SQLException expectFailure(Connection connection, String sql, Object... params)
            throws SQLException {
        Savepoint savepoint = connection.setSavepoint();
        try {
            execute(connection, sql, params);
            fail("Expected SQLException for: " + sql);
            return null;
        } catch (SQLException e) {
            connection.rollback(savepoint);
            return e;
        }
    }

    private static void assertConstraint(SQLException error, String constraintName, String scenario) {
        assertNotNull(error);
        String message = String.valueOf(error.getMessage());
        assertTrue(message.contains(constraintName),
                scenario + " must fail on " + constraintName + " but got: " + message);
    }

    private static void assertAnyConstraint(SQLException error, String scenario,
            String... constraintNames) {
        assertNotNull(error);
        String message = String.valueOf(error.getMessage());
        for (String constraintName : constraintNames) {
            if (message.contains(constraintName)) {
                return;
            }
        }
        fail(scenario + " must fail on one of " + List.of(constraintNames) + " but got: " + message);
    }

    private static void insertAccount(Connection connection, UUID id, UUID tenantId, String code,
            String referrerType, UUID referrerEmployeeId, UUID referrerAccountId,
            String referrerName, String referrerPhone, String referrerNote) throws SQLException {
        execute(connection,
                "INSERT INTO public.crm_accounts (id, tenant_id, account_code, name, referrer_type, "
                        + "referrer_employee_id, referrer_account_id, referrer_name, referrer_phone, "
                        + "referrer_note) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id, tenantId, code, "Account " + code, referrerType, referrerEmployeeId,
                referrerAccountId, referrerName, referrerPhone, referrerNote);
    }

    private static void insertLead(Connection connection, UUID id, UUID tenantId, String code,
            String referrerType, UUID referrerEmployeeId, UUID referrerAccountId,
            String referrerName, String referrerPhone, String referrerNote) throws SQLException {
        execute(connection,
                "INSERT INTO public.crm_leads (id, tenant_id, lead_code, name, referrer_type, "
                        + "referrer_employee_id, referrer_account_id, referrer_name, referrer_phone, "
                        + "referrer_note) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id, tenantId, code, "Lead " + code, referrerType, referrerEmployeeId,
                referrerAccountId, referrerName, referrerPhone, referrerNote);
    }

    private static PreparedStatement prepare(Connection connection, String sql, Object... params)
            throws SQLException {
        PreparedStatement ps = connection.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
        return ps;
    }
}
