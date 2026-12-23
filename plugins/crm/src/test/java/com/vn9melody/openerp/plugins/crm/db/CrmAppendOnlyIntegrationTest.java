package com.vn9melody.openerp.plugins.crm.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * TASK-805 integration test on real PostgreSQL 16: the 7 append-only CRM tables
 * (crm_receivable_ledger, crm_approval_history, crm_field_diffs,
 * crm_lineage_edges, crm_form_snapshots, crm_ticket_sla_events,
 * crm_processed_events) must reject UPDATE and DELETE through both the
 * database trigger and the openerp_app grants (SELECT/INSERT only).
 *
 * <p>Uses the dedicated database {@code openerp_test_s14_805_append}; no H2, no
 * mocks, no shared database.</p>
 */
class CrmAppendOnlyIntegrationTest {

    private static final String DB =
            System.getProperty("crm.db.append", "openerp_test_s14_805_append");
    private static final List<String> APPEND_ONLY = CrmDbTestSupport.APPEND_ONLY_TABLES;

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

    @Test
    @DisplayName("7 bảng append-only có trigger BEFORE UPDATE OR DELETE gọi crm_block_append_only_mutation")
    void appendOnlyTablesCarryBlockingTriggers() throws SQLException {
        try (Connection owner = CrmDbTestSupport.ownerConnection(DB)) {
            for (String table : APPEND_ONLY) {
                String definition = CrmDbTestSupport.stringValue(owner,
                        "SELECT pg_get_triggerdef(tg.oid) FROM pg_trigger tg "
                                + "JOIN pg_class c ON c.oid = tg.tgrelid "
                                + "JOIN pg_namespace n ON n.oid = c.relnamespace "
                                + "WHERE n.nspname = 'public' AND c.relname = ? "
                                + "AND NOT tg.tgisinternal AND tg.tgname = ?",
                        table, "trg_" + table + "_append_only");
                assertNotNull(definition, table + " must have its append-only trigger");
                assertTrue(definition.contains("BEFORE"), table + " trigger must be BEFORE");
                assertTrue(definition.contains("UPDATE"), table + " trigger must cover UPDATE");
                assertTrue(definition.contains("DELETE"), table + " trigger must cover DELETE");
                assertTrue(definition.contains("crm_block_append_only_mutation"),
                        table + " trigger must call crm_block_append_only_mutation()");
            }
        }
    }

    @Test
    @DisplayName("Trigger chặn UPDATE/DELETE trên 7 bảng append-only (kể cả owner) và dữ liệu giữ nguyên")
    void triggerBlocksUpdateAndDeleteOnAllSevenAppendOnlyTables() throws SQLException {
        UUID tenant = CrmDbTestSupport.createTenant(DB, "ao-owner");
        UUID accountId = insertAccount(tenant, "AO-OWNER-ACC");
        UUID ticketId = insertTicket(tenant, accountId, "AO-OWNER-TKT");

        try (Connection owner = CrmDbTestSupport.ownerConnection(DB)) {
            for (String table : APPEND_ONLY) {
                UUID rowId = insertRow(owner, table, tenant, accountId, ticketId);
                SQLException update = assertThrows(SQLException.class,
                        () -> execute(owner,
                                "UPDATE public." + table + " SET tenant_id = tenant_id WHERE id = ?", rowId),
                        table + " must reject UPDATE");
                assertTrue(update.getMessage().contains("append-only table"),
                        "Unexpected UPDATE error for " + table + ": " + update.getMessage());
                assertTrue(update.getMessage().contains(table),
                        "Trigger error must name the table: " + update.getMessage());

                SQLException delete = assertThrows(SQLException.class,
                        () -> execute(owner, "DELETE FROM public." + table + " WHERE id = ?", rowId),
                        table + " must reject DELETE");
                assertTrue(delete.getMessage().contains("append-only table"),
                        "Unexpected DELETE error for " + table + ": " + delete.getMessage());
                assertTrue(delete.getMessage().contains(table),
                        "Trigger error must name the table: " + delete.getMessage());

                assertEquals(1L, CrmDbTestSupport.count(owner,
                        "SELECT count(*) FROM public." + table + " WHERE id = ?", rowId),
                        table + " row must remain intact after blocked UPDATE/DELETE");
            }
        }
    }

    @Test
    @DisplayName("openerp_app chỉ SELECT/INSERT trên 7 bảng append-only; UPDATE/DELETE bị từ chối permission denied")
    void openerpAppCanSelectAndInsertButCannotUpdateOrDeleteAppendOnly() throws SQLException {
        UUID tenant = CrmDbTestSupport.createTenant(DB, "ao-app");
        UUID accountId = insertAccount(tenant, "AO-APP-ACC");
        UUID ticketId = insertTicket(tenant, accountId, "AO-APP-TKT");

        try (Connection owner = CrmDbTestSupport.ownerConnection(DB)) {
            for (String table : APPEND_ONLY) {
                assertTrue(hasTablePrivilege(owner, table, "SELECT"),
                        "openerp_app must have SELECT on " + table);
                assertTrue(hasTablePrivilege(owner, table, "INSERT"),
                        "openerp_app must have INSERT on " + table);
                assertEquals(false, hasTablePrivilege(owner, table, "UPDATE"),
                        "openerp_app must not have UPDATE on " + table);
                assertEquals(false, hasTablePrivilege(owner, table, "DELETE"),
                        "openerp_app must not have DELETE on " + table);
                // Seed one row so the grant check is exercised on real data.
                insertRow(owner, table, tenant, accountId, ticketId);
            }
        }

        try (Connection app = CrmDbTestSupport.appConnection(DB)) {
            app.setAutoCommit(false);
            CrmDbTestSupport.setTenant(app, tenant);
            try {
                for (String table : APPEND_ONLY) {
                    assertTrue(CrmDbTestSupport.count(app,
                            "SELECT count(*) FROM public." + table) >= 1L,
                            "openerp_app must read own tenant rows from " + table);
                    // INSERT is allowed for the tenant (RLS WITH CHECK satisfied).
                    insertRow(app, table, tenant, accountId, ticketId);
                    assertEquals(2L, CrmDbTestSupport.count(app,
                            "SELECT count(*) FROM public." + table),
                            table + " must accept a second INSERT under the same tenant");

                    SQLException update = expectFailure(app,
                            "UPDATE public." + table + " SET tenant_id = tenant_id");
                    assertTrue(update.getMessage().toLowerCase().contains("permission denied"),
                            table + " UPDATE must be denied by grant, got: " + update.getMessage());

                    SQLException delete = expectFailure(app, "DELETE FROM public." + table);
                    assertTrue(delete.getMessage().toLowerCase().contains("permission denied"),
                            table + " DELETE must be denied by grant, got: " + delete.getMessage());
                }
                app.commit();
            } catch (SQLException | RuntimeException e) {
                app.rollback();
                throw e;
            }
        }
    }

    // -----------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------

    private static UUID insertAccount(UUID tenant, String code) throws SQLException {
        UUID id = UUID.randomUUID();
        try (Connection owner = CrmDbTestSupport.ownerConnection(DB)) {
            execute(owner,
                    "INSERT INTO public.crm_accounts (id, tenant_id, account_code, name) VALUES (?, ?, ?, ?)",
                    id, tenant, code, "Account " + code);
        }
        return id;
    }

    private static UUID insertTicket(UUID tenant, UUID accountId, String code) throws SQLException {
        UUID id = UUID.randomUUID();
        try (Connection owner = CrmDbTestSupport.ownerConnection(DB)) {
            execute(owner,
                    "INSERT INTO public.crm_support_tickets (id, tenant_id, ticket_code, account_id) "
                            + "VALUES (?, ?, ?, ?)",
                    id, tenant, code, accountId);
        }
        return id;
    }

    /** Inserts one valid row into the given append-only table and returns its id. */
    private static UUID insertRow(Connection connection, String table, UUID tenantId,
            UUID accountId, UUID ticketId) throws SQLException {
        UUID id = UUID.randomUUID();
        switch (table) {
            case "crm_receivable_ledger" -> execute(connection,
                    "INSERT INTO public.crm_receivable_ledger (id, tenant_id, account_id, entry_type, "
                            + "entry_date, debit_amount, credit_amount) "
                            + "VALUES (?, ?, ?, 'OPENING', CURRENT_DATE, 10, 0)",
                    id, tenantId, accountId);
            case "crm_approval_history" -> execute(connection,
                    "INSERT INTO public.crm_approval_history (id, tenant_id, entity_type, entity_id, "
                            + "decision, decided_at) VALUES (?, ?, 'LEAD', ?, 'SUBMIT', now())",
                    id, tenantId, UUID.randomUUID());
            case "crm_field_diffs" -> execute(connection,
                    "INSERT INTO public.crm_field_diffs (id, tenant_id, entity_type, entity_id, field_name) "
                            + "VALUES (?, ?, 'LEAD', ?, 'name')",
                    id, tenantId, UUID.randomUUID());
            case "crm_lineage_edges" -> execute(connection,
                    "INSERT INTO public.crm_lineage_edges (id, tenant_id, from_type, from_id, to_type, "
                            + "to_id, relation) VALUES (?, ?, 'LEAD', ?, 'ACCOUNT', ?, 'CONVERTED_TO')",
                    id, tenantId, UUID.randomUUID(), UUID.randomUUID());
            case "crm_form_snapshots" -> execute(connection,
                    "INSERT INTO public.crm_form_snapshots (id, tenant_id, entity_type, entity_id, "
                            + "form_id, form_version) VALUES (?, ?, 'LEAD', ?, ?, '1')",
                    id, tenantId, UUID.randomUUID(), UUID.randomUUID());
            case "crm_ticket_sla_events" -> execute(connection,
                    "INSERT INTO public.crm_ticket_sla_events (id, tenant_id, ticket_id, event_type, "
                            + "occurred_at) VALUES (?, ?, ?, 'PAUSE', now())",
                    id, tenantId, ticketId);
            case "crm_processed_events" -> execute(connection,
                    "INSERT INTO public.crm_processed_events (id, tenant_id, event_id, event_type, "
                            + "source_module) VALUES (?, ?, ?, 'test.event', 'inventory')",
                    id, tenantId, UUID.randomUUID());
            default -> fail("Unexpected append-only table: " + table);
        }
        return id;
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
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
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
}
