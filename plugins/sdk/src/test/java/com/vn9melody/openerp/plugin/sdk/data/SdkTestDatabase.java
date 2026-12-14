package com.vn9melody.openerp.plugin.sdk.data;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.UUID;

/**
 * Creates isolated PostgreSQL 16 databases/roles/schemas for the SDK direct
 * tests. Tests run against the real PostgreSQL from {@code docker-compose}
 * (no H2/mocks); every object is namespaced with a random suffix and removed
 * in {@link #close()}.
 */
final class SdkTestDatabase implements AutoCloseable {

    static final String HOST = "localhost";
    static final int PORT = 5432;
    static final String ADMIN_DB = "openerp_dev";
    static final String ADMIN_USER = System.getenv().getOrDefault("OPENERP_SDK_TEST_USER", "openerp");
    static final String ADMIN_PASSWORD =
            System.getenv().getOrDefault("OPENERP_SDK_TEST_PASSWORD", "openerp_dev_password");

    final String suffix;
    final UUID tenantA;
    final UUID tenantB;
    final String pluginKey = "sdk_test";
    final String schemaA;
    final String schemaB;
    final String appRoleA;
    final String appRoleB;
    final String loginRoleA;
    final String loginRoleB;
    final String password;
    final String primaryDb;
    final String replicaDb;
    final String primaryUrl;
    final String replicaUrl;

    private SdkTestDatabase(String suffix) {
        this.suffix = suffix;
        String tail = (suffix + suffix + "0000").substring(0, 12);
        this.tenantA = UUID.fromString("a1a1a1a1-1111-4111-8111-" + tail);
        this.tenantB = UUID.fromString("b2b2b2b2-2222-4222-8222-" + tail);
        String tenantA8 = id8(tenantA);
        String tenantB8 = id8(tenantB);
        this.schemaA = "tenant_" + tenantA8 + "_" + pluginKey;
        this.schemaB = "tenant_" + tenantB8 + "_" + pluginKey;
        this.appRoleA = schemaA + "_app";
        this.appRoleB = schemaB + "_app";
        this.loginRoleA = "pdb_" + tenantA8 + "_" + suffix + "_g00000001";
        this.loginRoleB = "pdb_" + tenantB8 + "_" + suffix + "_g00000001";
        this.password = "SdkTest-" + suffix + "!";
        this.primaryDb = "sdk_s21_" + suffix + "_p";
        this.replicaDb = "sdk_s21_" + suffix + "_r";
        this.primaryUrl = url(primaryDb);
        this.replicaUrl = url(replicaDb);
    }

    static SdkTestDatabase create() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        SdkTestDatabase database = new SdkTestDatabase(suffix);
        database.provision();
        return database;
    }

    String adminUrl() {
        return url(ADMIN_DB);
    }

    String jdbcUrl(String database) {
        return url(database);
    }

    static String url(String database) {
        return "jdbc:postgresql://" + HOST + ":" + PORT + "/" + database;
    }

    Connection adminConnection(String database) throws SQLException {
        return DriverManager.getConnection(url(database), ADMIN_USER, ADMIN_PASSWORD);
    }

    PluginDbConnectionDescriptor descriptor(UUID tenantId, String role, String schema,
                                            PluginDbLimits limits, boolean withReplica) {
        return descriptor(tenantId, role, schema, limits, withReplica, 3000);
    }

    PluginDbConnectionDescriptor descriptor(UUID tenantId, String role, String schema,
                                            PluginDbLimits limits, boolean withReplica,
                                            int statementTimeoutMs) {
        return new PluginDbConnectionDescriptor(
                "1.0",
                UUID.randomUUID(),
                tenantId,
                pluginKey,
                schema,
                role,
                1,
                PluginDbSettingsStatus.APPLIED,
                Instant.now().plusSeconds(3600),
                new PluginDbEndpoint(HOST, PORT, primaryDb, "disable", role,
                        SecretString.of(password), null),
                withReplica
                        ? new PluginDbEndpoint(HOST, PORT, replicaDb, "disable", role,
                                SecretString.of(password), null)
                        : null,
                new PluginDbSessionSettings(schema + ", pg_catalog", statementTimeoutMs, 10000, 2000,
                        "openerp:sdk-test:" + suffix),
                limits);
    }

    PluginDbConnectionDescriptor descriptorA(PluginDbLimits limits, boolean withReplica) {
        return descriptor(tenantA, loginRoleA, schemaA, limits, withReplica);
    }

    PluginDbConnectionDescriptor descriptorA(PluginDbLimits limits, boolean withReplica,
                                             int statementTimeoutMs) {
        return descriptor(tenantA, loginRoleA, schemaA, limits, withReplica, statementTimeoutMs);
    }

    void resetBindings() {
        try (Connection connection = adminConnection(primaryDb);
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE public.sdk_role_binding SET tenant_id = '"
                    + tenantA + "' WHERE role_name = '" + loginRoleA + "'");
            statement.executeUpdate("UPDATE public.sdk_role_binding SET tenant_id = '"
                    + tenantB + "' WHERE role_name = '" + loginRoleB + "'");
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot reset SDK test bindings", e);
        }
        try (Connection connection = adminConnection(primaryDb);
             Statement statement = connection.createStatement()) {
            statement.execute("ALTER ROLE " + loginRoleA + " LOGIN");
            statement.execute("ALTER ROLE " + loginRoleB + " LOGIN");
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot reset SDK test roles", e);
        }
    }

    void resetPrimaryItems() {
        try (Connection connection = adminConnection(primaryDb);
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("TRUNCATE " + schemaA + ".items");
            statement.executeUpdate("INSERT INTO " + schemaA + ".items (id, name) VALUES (1, 'primary')");
            statement.executeUpdate("TRUNCATE " + schemaA + ".typed_records");
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot reset SDK test items", e);
        }
        try (Connection connection = adminConnection(replicaDb);
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("TRUNCATE " + schemaA + ".items");
            statement.executeUpdate("INSERT INTO " + schemaA + ".items (id, name) VALUES (1, 'replica')");
            statement.executeUpdate("TRUNCATE " + schemaA + ".typed_records");
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot reset SDK replica items", e);
        }
    }

    void setBinding(UUID tenantId, String role) {
        try (Connection connection = adminConnection(primaryDb);
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE public.sdk_role_binding SET tenant_id = '"
                    + tenantId + "' WHERE role_name = '" + role + "'");
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot update SDK test binding", e);
        }
    }

    void disableRole(String role) {
        try (Connection connection = adminConnection(primaryDb);
             Statement statement = connection.createStatement()) {
            statement.execute("ALTER ROLE " + role + " NOLOGIN");
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot disable SDK test role", e);
        }
        terminateBackends(role);
    }

    void terminateBackends(String role) {
        for (String database : new String[] {primaryDb, replicaDb}) {
            try (Connection connection = adminConnection(database);
                 Statement statement = connection.createStatement()) {
                statement.execute("SELECT pg_terminate_backend(pid) FROM pg_stat_activity "
                        + "WHERE usename = '" + role + "' AND pid <> pg_backend_pid()");
            } catch (SQLException e) {
                throw new IllegalStateException("Cannot terminate SDK test backends", e);
            }
        }
    }

    private void provision() {
        try (Connection connection = adminConnection(ADMIN_DB);
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + primaryDb);
            statement.execute("CREATE DATABASE " + replicaDb);
            statement.execute("CREATE ROLE " + appRoleA + " NOLOGIN");
            statement.execute("CREATE ROLE " + appRoleB + " NOLOGIN");
            statement.execute("CREATE ROLE " + loginRoleA + " LOGIN PASSWORD '"
                    + escape(password) + "' INHERIT CONNECTION LIMIT 10");
            statement.execute("CREATE ROLE " + loginRoleB + " LOGIN PASSWORD '"
                    + escape(password) + "' INHERIT CONNECTION LIMIT 10");
            statement.execute("GRANT " + appRoleA + " TO " + loginRoleA);
            statement.execute("GRANT " + appRoleB + " TO " + loginRoleB);
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot provision SDK test databases", e);
        }
        provisionDatabase(primaryDb, true);
        provisionDatabase(replicaDb, false);
    }

    private void provisionDatabase(String database, boolean primary) {
        try (Connection connection = adminConnection(database);
             Statement statement = connection.createStatement()) {
            statement.execute("REVOKE CONNECT ON DATABASE " + database + " FROM PUBLIC");
            statement.execute("REVOKE CREATE ON DATABASE " + database + " FROM PUBLIC");
            statement.execute("GRANT CONNECT ON DATABASE " + database + " TO "
                    + loginRoleA + ", " + appRoleA + ", " + loginRoleB + ", " + appRoleB);
            statement.execute("CREATE SCHEMA " + schemaA);
            statement.execute("CREATE SCHEMA " + schemaB);
            statement.execute("REVOKE CREATE ON SCHEMA " + schemaA + " FROM PUBLIC");
            statement.execute("REVOKE CREATE ON SCHEMA " + schemaB + " FROM PUBLIC");
            statement.execute("GRANT USAGE ON SCHEMA " + schemaA + " TO " + appRoleA);
            statement.execute("GRANT USAGE ON SCHEMA " + schemaB + " TO " + appRoleB);
            statement.execute("CREATE TABLE " + schemaA
                    + ".items (id integer PRIMARY KEY, name text NOT NULL)");
            statement.execute("CREATE TABLE " + schemaA + ".typed_records ("
                    + "id uuid PRIMARY KEY, "
                    + "ts_naive timestamp without time zone, "
                    + "ts_tz timestamp with time zone, "
                    + "d date, "
                    + "t time without time zone, "
                    + "raw bytea, "
                    + "tags text[], "
                    + "meta jsonb, "
                    + "amount numeric(12, 2), "
                    + "ratio double precision, "
                    + "flag boolean, "
                    + "label text, "
                    + "nullable_col text)");
            statement.execute("CREATE TABLE " + schemaB
                    + ".secrets (id integer PRIMARY KEY, secret text NOT NULL)");
            statement.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON " + schemaA
                    + ".items TO " + appRoleA);
            statement.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON " + schemaA
                    + ".typed_records TO " + appRoleA);
            statement.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON " + schemaB
                    + ".secrets TO " + appRoleB);
            statement.execute("CREATE TABLE IF NOT EXISTS public.sdk_role_binding ("
                    + "role_name text PRIMARY KEY, tenant_id uuid NOT NULL)");
            statement.executeUpdate("INSERT INTO public.sdk_role_binding (role_name, tenant_id) VALUES ('"
                    + loginRoleA + "', '" + tenantA + "')");
            statement.executeUpdate("INSERT INTO public.sdk_role_binding (role_name, tenant_id) VALUES ('"
                    + loginRoleB + "', '" + tenantB + "')");
            statement.execute("CREATE OR REPLACE FUNCTION public.op_plugin_tenant() RETURNS uuid "
                    + "LANGUAGE sql STABLE SECURITY DEFINER "
                    + "SET search_path = pg_catalog, public AS $$ "
                    + "SELECT b.tenant_id FROM public.sdk_role_binding b "
                    + "WHERE b.role_name = session_user::text $$");
            statement.execute("GRANT EXECUTE ON FUNCTION public.op_plugin_tenant() TO "
                    + loginRoleA + ", " + loginRoleB);
            if (primary) {
                statement.executeUpdate("INSERT INTO " + schemaA
                        + ".items (id, name) VALUES (1, 'primary')");
            } else {
                statement.executeUpdate("INSERT INTO " + schemaA
                        + ".items (id, name) VALUES (1, 'replica')");
            }
            statement.executeUpdate("INSERT INTO " + schemaB
                    + ".secrets (id, secret) VALUES (1, 'tenant-b')");
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot provision SDK test database " + database, e);
        }
    }

    @Override
    public void close() {
        for (String database : new String[] {primaryDb, replicaDb}) {
            try (Connection connection = adminConnection(ADMIN_DB);
                 Statement statement = connection.createStatement()) {
                statement.execute("DROP DATABASE IF EXISTS " + database + " WITH (FORCE)");
            } catch (SQLException ignored) {
                // Best-effort cleanup for a disposable test namespace.
            }
        }
        try (Connection connection = adminConnection(ADMIN_DB);
             Statement statement = connection.createStatement()) {
            statement.execute("DROP ROLE IF EXISTS " + loginRoleA);
            statement.execute("DROP ROLE IF EXISTS " + loginRoleB);
            statement.execute("DROP ROLE IF EXISTS " + appRoleA);
            statement.execute("DROP ROLE IF EXISTS " + appRoleB);
        } catch (SQLException ignored) {
            // Best-effort cleanup for a disposable test namespace.
        }
    }

    private static String id8(UUID tenantId) {
        return tenantId.toString().replace("-", "").substring(0, 8);
    }

    private static String escape(String value) {
        return value.replace("'", "''");
    }
}
