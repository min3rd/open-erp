package com.vn9melody.openerp.core.security;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Shared JDBC helpers for the transaction-local tenant GUC (ADR-S19-001).
 *
 * <p>The GUC is always set with {@code set_config(..., true)} / {@code SET LOCAL}
 * semantics so it disappears on commit/rollback. Session-level {@code SET} is
 * forbidden because the connection returns to the pool (and may travel through
 * PgBouncer transaction pooling).</p>
 */
public final class TenantGucSupport {

    public static final String CURRENT_TENANT_GUC = "app.current_tenant_id";
    public static final String LEGACY_TENANT_GUC = "app.tenant_id";

    /** ASCII PostgreSQL role identifier; prevents SQL injection when interpolated. */
    private static final Pattern ROLE_IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,62}");

    private TenantGucSupport() {
    }

    public static boolean isValidRoleIdentifier(String role) {
        return role != null && ROLE_IDENTIFIER.matcher(role).matches();
    }

    /**
     * Issues {@code SET LOCAL ROLE <role>} for the current transaction after
     * validating the identifier. Used by named platform jobs (for example the
     * outbox relay) that must run with narrower privileges than the session
     * user. Callers must already be inside a transaction.
     */
    public static void applyRole(Connection connection, String role) throws SQLException {
        if (!isValidRoleIdentifier(role)) {
            throw new SQLException("Invalid SQL role identifier: " + role);
        }
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET LOCAL ROLE \"" + role + "\"");
        }
    }

    /** Must run inside a transaction. */
    public static void applyTenant(Connection connection, UUID tenantId) throws SQLException {
        if (tenantId == null) {
            throw new SQLException("tenant_id is required to set the tenant GUC");
        }
        try (PreparedStatement statement = connection.prepareStatement(
            "SELECT set_config('" + CURRENT_TENANT_GUC + "', ?, true), "
                + "set_config('" + LEGACY_TENANT_GUC + "', ?, true)")) {
            String value = tenantId.toString();
            statement.setString(1, value);
            statement.setString(2, value);
            statement.execute();
        }
    }

    /**
     * Switches the current transaction to the non-owner runtime role when the
     * session is allowed to do so. Returns true when the role was applied.
     */
    public static boolean applyRuntimeRoleIfAvailable(Connection connection) throws SQLException {
        if (!canSetRuntimeRole(connection)) {
            return false;
        }
        try (var statement = connection.createStatement()) {
            statement.execute("SET LOCAL ROLE openerp_app");
        }
        return true;
    }

    public static boolean canSetRuntimeRole(Connection connection) throws SQLException {
        try (var statement = connection.createStatement();
             var result = statement.executeQuery(
                 "SELECT r.rolsuper, "
                     + "EXISTS (SELECT 1 FROM pg_roles app WHERE app.rolname = 'openerp_app') AS app_exists, "
                     + "pg_has_role(current_user, 'openerp_app', 'MEMBER') AS app_member "
                     + "FROM pg_roles r WHERE r.rolname = current_user")) {
            if (!result.next()) {
                return false;
            }
            boolean superuser = result.getBoolean("rolsuper");
            boolean appExists = result.getBoolean("app_exists");
            boolean member = result.getBoolean("app_member");
            return appExists && (superuser || member);
        }
    }

    /** Reads the transaction-local GUC; empty/NULL means no tenant bound. */
    public static String currentTenant(Connection connection) throws SQLException {
        try (var statement = connection.createStatement();
             var result = statement.executeQuery(
                 "SELECT current_setting('" + CURRENT_TENANT_GUC + "', true)")) {
            return result.next() ? result.getString(1) : null;
        }
    }
}
