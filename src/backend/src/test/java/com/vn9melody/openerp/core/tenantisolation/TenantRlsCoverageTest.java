package com.vn9melody.openerp.core.tenantisolation;

import com.vn9melody.openerp.core.persistence.TenantBaseEntity;
import com.vn9melody.openerp.modules.iam.model.Role;
import com.vn9melody.openerp.modules.iam.model.RoleDataPolicy;
import io.agroal.api.AgroalDataSource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** AC-S19-03/04: reviewed RLS coverage and TenantBaseEntity wiring. */
@QuarkusTest
class TenantRlsCoverageTest {

    @Inject
    AgroalDataSource dataSource;

    @Test
    @DisplayName("AC-S19-03: every non-allowlisted public tenant_id table has ENABLE+FORCE RLS and a policy")
    void everyTenantTableIsProtected() throws SQLException {
        List<String> failures = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("""
                 SELECT c.relname, c.relrowsecurity, c.relforcerowsecurity,
                        (SELECT count(*) FROM pg_policies p
                          WHERE p.schemaname = 'public' AND p.tablename = c.relname) AS policy_count
                 FROM pg_class c
                 JOIN pg_namespace n ON n.oid = c.relnamespace
                 WHERE n.nspname = 'public'
                   AND c.relkind = 'r'
                   AND EXISTS (
                       SELECT 1 FROM information_schema.columns col
                       WHERE col.table_schema = 'public'
                         AND col.table_name = c.relname
                         AND col.column_name = 'tenant_id'
                   )
                   AND c.relname NOT IN (
                       'tenants', 'users', 'user_tenants', 'plugin_catalog', 'plugin_versions',
                       'plugin_ui_slots', 'plugin_credentials', 'plugin_operation_logs',
                       'plugin_events', 'plugin_event_deliveries', 'plugin_public_sessions',
                       'tenant_database_registry', 'flyway_schema_history'
                   )
                   AND c.relname NOT LIKE 'platform_audit_logs%'
                   AND c.relname NOT LIKE 'plg\\_%' ESCAPE '\\'
                 ORDER BY c.relname
                 """)) {
            while (result.next()) {
                String table = result.getString("relname");
                boolean enabled = result.getBoolean("relrowsecurity");
                boolean forced = result.getBoolean("relforcerowsecurity");
                long policies = result.getLong("policy_count");
                if (!enabled || !forced || policies == 0) {
                    failures.add(table + "(enabled=" + enabled + ", forced=" + forced
                        + ", policies=" + policies + ")");
                }
            }
        }
        Assertions.assertTrue(failures.isEmpty(), "Tenant tables missing FORCE RLS/policy: " + failures);
    }

    @Test
    @DisplayName("AC-S19-03: the reviewed platform/plugin allowlist stays outside tenant RLS")
    void platformAllowlistIsExplicit() throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("""
                 SELECT c.relname, c.relrowsecurity
                 FROM pg_class c
                 JOIN pg_namespace n ON n.oid = c.relnamespace
                 WHERE n.nspname = 'public'
                   AND c.relkind = 'r'
                   AND c.relname IN ('platform_audit_logs', 'plugin_events', 'plugin_event_deliveries',
                                     'plugin_public_sessions', 'plugin_credentials', 'plugin_operation_logs',
                                     'user_tenants')
                 ORDER BY c.relname
                 """)) {
            while (result.next()) {
                Assertions.assertFalse(result.getBoolean("relrowsecurity"),
                    result.getString("relname") + " is allowlisted and must not receive tenant RLS");
            }
        }
    }

    @Test
    @DisplayName("BUG-301: event_outbox is FORCE-RLS protected with exactly the 6 canonical policies (upgrade-path cleanup)")
    void eventOutboxIsTenantIsolated() throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("""
                 SELECT c.relrowsecurity, c.relforcerowsecurity,
                        (SELECT count(*) FROM pg_policies p
                          WHERE p.schemaname = 'public' AND p.tablename = c.relname) AS total_policies,
                        (SELECT count(*) FROM pg_policies p
                          WHERE p.schemaname = 'public' AND p.tablename = c.relname
                            AND 'public' = ANY (p.roles::text[])) AS public_policies,
                        (SELECT count(*) FROM pg_policies p
                          WHERE p.schemaname = 'public' AND p.tablename = c.relname
                            AND 'openerp_app' = ANY (p.roles::text[])) AS app_policies,
                        (SELECT count(*) FROM pg_policies p
                          WHERE p.schemaname = 'public' AND p.tablename = c.relname
                            AND 'openerp_outbox_relay' = ANY (p.roles::text[])) AS relay_policies
                 FROM pg_class c
                 JOIN pg_namespace n ON n.oid = c.relnamespace
                 WHERE n.nspname = 'public' AND c.relname = 'event_outbox'
                 """)) {
            Assertions.assertTrue(result.next(), "event_outbox must exist");
            Assertions.assertTrue(result.getBoolean("relrowsecurity"),
                "event_outbox must ENABLE ROW LEVEL SECURITY");
            Assertions.assertTrue(result.getBoolean("relforcerowsecurity"),
                "event_outbox must FORCE ROW LEVEL SECURITY");
            Assertions.assertEquals(6L, result.getLong("total_policies"),
                "event_outbox must have exactly the 6 canonical policies; "
                    + "V10.2.1 must remove legacy non-canonical policies on upgraded databases");
            Assertions.assertEquals(0L, result.getLong("public_policies"),
                "event_outbox must not keep any PUBLIC policy: a permissive PUBLIC policy "
                    + "re-opens NULL-tenant platform events to tenant sessions");
            Assertions.assertEquals(4L, result.getLong("app_policies"),
                "event_outbox needs SELECT/INSERT/UPDATE/DELETE policies for openerp_app");
            Assertions.assertEquals(2L, result.getLong("relay_policies"),
                "event_outbox needs SELECT/UPDATE policies for openerp_outbox_relay");
        }
    }

    @Test
    @DisplayName("BUG-301: openerp_outbox_relay is NOLOGIN/NOBYPASSRLS with SELECT+UPDATE only")
    void outboxRelayRoleIsLeastPrivilege() throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("""
                 SELECT r.rolcanlogin, r.rolsuper, r.rolbypassrls, r.rolcreatedb, r.rolcreaterole,
                        has_schema_privilege('openerp_outbox_relay', 'public', 'USAGE') AS schema_usage,
                        has_table_privilege('openerp_outbox_relay', 'public.event_outbox', 'SELECT') AS can_select,
                        has_table_privilege('openerp_outbox_relay', 'public.event_outbox', 'UPDATE') AS can_update,
                        has_table_privilege('openerp_outbox_relay', 'public.event_outbox', 'INSERT') AS can_insert,
                        has_table_privilege('openerp_outbox_relay', 'public.event_outbox', 'DELETE') AS can_delete,
                        pg_has_role('openerp_app', 'openerp_outbox_relay', 'MEMBER') AS app_is_member
                 FROM pg_roles r
                 WHERE r.rolname = 'openerp_outbox_relay'
                 """)) {
            Assertions.assertTrue(result.next(), "openerp_outbox_relay must exist");
            Assertions.assertFalse(result.getBoolean("rolcanlogin"), "relay role must be NOLOGIN");
            Assertions.assertFalse(result.getBoolean("rolsuper"), "relay role must not be superuser");
            Assertions.assertFalse(result.getBoolean("rolbypassrls"), "relay role must not bypass RLS");
            Assertions.assertFalse(result.getBoolean("rolcreatedb"), "relay role must not create databases");
            Assertions.assertFalse(result.getBoolean("rolcreaterole"), "relay role must not create roles");
            Assertions.assertTrue(result.getBoolean("schema_usage"), "relay role needs USAGE on public");
            Assertions.assertTrue(result.getBoolean("can_select"), "relay role needs SELECT on event_outbox");
            Assertions.assertTrue(result.getBoolean("can_update"), "relay role needs UPDATE on event_outbox");
            Assertions.assertFalse(result.getBoolean("can_insert"), "relay role must not INSERT event_outbox");
            Assertions.assertFalse(result.getBoolean("can_delete"), "relay role must not DELETE event_outbox");
            Assertions.assertFalse(result.getBoolean("app_is_member"),
                "openerp_app must not be able to SET ROLE to the cross-tenant relay role");
        }
    }

    @Test
    @DisplayName("AC-S19-03: tenant-scoped entities inherit TenantBaseEntity")
    void tenantEntitiesUseBaseClass() {
        Assertions.assertTrue(TenantBaseEntity.class.isAssignableFrom(RoleDataPolicy.class));
        Assertions.assertTrue(TenantBaseEntity.class.isAssignableFrom(Role.class));
    }
}
