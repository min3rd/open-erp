package com.vn9melody.openerp.plugins.crm.bootstrap;

import io.agroal.api.AgroalDataSource;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.List;
import org.jboss.logging.Logger;

/**
 * Idempotent startup seed of the CRM permission codes and business role
 * defaults (ADR-S14-001 1.1 D-140-03/D-140-15; DES-API-S14-001 1.1 §1.5;
 * TASK-804).
 *
 * <p>Runs after Flyway has created the Core RBAC tables. It:</p>
 * <ol>
 *   <li>upserts the 63 {@code crm:*} permission codes (same row shape as
 *       {@code ModulePermissionSeeder});</li>
 *   <li>ensures the 3 new global system roles {@code CFO}/{@code BRANCH_MANAGER}/
 *       {@code AUDITOR} and the 6 CRM business role codes exist
 *       ({@code tenant_id IS NULL}, {@code is_system = true});</li>
 *   <li>grants all 63 CRM permissions to {@code TENANT_OWNER}/{@code TENANT_ADMIN}
 *       and applies the 9-role default matrix without touching any other
 *       system role;</li>
 *   <li>ensures {@code workflow:task:action} exists and grants it idempotently
 *       to the CRM business approver roles plus {@code TENANT_OWNER}/
 *       {@code TENANT_ADMIN} (BUG-828 / Finding A), independent of startup
 *       order relative to {@code ModulePermissionSeeder}, and clears cached
 *       {@code sec:ctx:*} Redis entries when those grants change.</li>
 * </ol>
 *
 * <p>Repeated boots are no-ops: every insert uses {@code ON CONFLICT DO NOTHING}
 * and the method returns the number of newly inserted rows.</p>
 */
@ApplicationScoped
public class CrmRolePermissionSeeder {

    private static final Logger LOG = Logger.getLogger(CrmRolePermissionSeeder.class);

    private static final String INSERT_PERMISSION = """
            INSERT INTO permissions
                (id, code, domain, resource, action, description_key, is_system, created_at)
            VALUES (gen_random_uuid(), ?, ?, ?, ?, ?, false, NOW())
            ON CONFLICT (code) DO NOTHING
            """;

    private static final String INSERT_ROLE = """
            INSERT INTO roles (tenant_id, code, name, description, is_system)
            VALUES (NULL, ?, ?, ?, TRUE)
            ON CONFLICT (code) WHERE tenant_id IS NULL DO NOTHING
            """;

    private static final String GRANT_ROLE_PERMISSIONS = """
            INSERT INTO role_permissions (role_id, permission_id, granted_at)
            SELECT r.id, p.id, NOW()
            FROM roles r JOIN permissions p ON p.code = ANY(?)
            WHERE r.tenant_id IS NULL AND r.code = ?
            ON CONFLICT (role_id, permission_id) DO NOTHING
            """;

    private static final String ENSURE_WORKFLOW_TASK_ACTION = """
            INSERT INTO permissions
                (id, code, domain, resource, action, description_key, is_system, created_at)
            VALUES (gen_random_uuid(), ?, 'workflow', 'task', 'action',
                    'PERM_WORKFLOW_TASK_ACTION', false, NOW())
            ON CONFLICT (code) DO NOTHING
            """;

    private static final String SECURITY_CONTEXT_KEY_PATTERN = "sec:ctx:*";

    @Inject
    AgroalDataSource dataSource;

    @Inject
    RedisDataSource redis;

    void onStart(@Observes StartupEvent event) {
        int changed = seed();
        if (changed > 0) {
            LOG.infof("CRM role/permission seed applied: %d row(s) inserted", changed);
        } else {
            LOG.debugf("CRM role/permission seed up to date (%d permissions, %d roles)",
                    CrmRolePermissionMatrix.PERMISSIONS.size(),
                    CrmRolePermissionMatrix.ROLE_DEFAULTS.size());
        }
    }

    /** Idempotent seed entry point; returns the number of inserted rows. */
    public int seed() {
        int inserted = 0;
        int workflowActionChanged = 0;
        try (Connection connection = dataSource.getConnection()) {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                inserted += upsertPermissions(connection);
                inserted += upsertRoles(connection);
                inserted += grantTenantAdmins(connection);
                inserted += grantRoleDefaults(connection);
                workflowActionChanged += ensureWorkflowTaskActionPermission(connection);
                workflowActionChanged += grantWorkflowTaskActionRoles(connection);
                inserted += workflowActionChanged;
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    e.addSuppressed(rollbackFailure);
                }
                throw e;
            } finally {
                try {
                    connection.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // connection is closing; no further work uses it
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("CRM role/permission seeding failed", e);
        }
        if (workflowActionChanged > 0) {
            // Existing sessions cache sec:ctx:{tenant}:{user} in Redis for 15
            // minutes; drop those entries so users already holding an approver
            // role pick up workflow:task:action without waiting for TTL.
            invalidateCachedSecurityContexts();
        }
        return inserted;
    }

    private int ensureWorkflowTaskActionPermission(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(ENSURE_WORKFLOW_TASK_ACTION)) {
            statement.setString(1, CrmRolePermissionMatrix.WORKFLOW_TASK_ACTION);
            return statement.executeUpdate();
        }
    }

    /**
     * Grants {@code workflow:task:action} to the CRM business approver roles
     * (BUG-828 / Finding A) plus the tenant owner/admin fallback roles. Runs
     * idempotently and ensures the permission row exists first so startup
     * order relative to {@code ModulePermissionSeeder} does not matter.
     */
    private int grantWorkflowTaskActionRoles(Connection connection) throws SQLException {
        LinkedHashSet<String> roles = new LinkedHashSet<>(
                CrmRolePermissionMatrix.WORKFLOW_TASK_ACTION_ROLES);
        roles.add(CrmRolePermissionMatrix.TENANT_OWNER);
        roles.add(CrmRolePermissionMatrix.TENANT_ADMIN);
        int inserted = 0;
        try (PreparedStatement statement = connection.prepareStatement(GRANT_ROLE_PERMISSIONS)) {
            Array codes = connection.createArrayOf("text",
                    new String[]{CrmRolePermissionMatrix.WORKFLOW_TASK_ACTION});
            try {
                for (String roleCode : roles) {
                    statement.setArray(1, codes);
                    statement.setString(2, roleCode);
                    inserted += statement.executeUpdate();
                }
            } finally {
                codes.free();
            }
        }
        return inserted;
    }

    private void invalidateCachedSecurityContexts() {
        if (redis == null) {
            return;
        }
        try {
            List<String> keys = redis.key(String.class).keys(SECURITY_CONTEXT_KEY_PATTERN);
            if (keys == null || keys.isEmpty()) {
                return;
            }
            redis.key(String.class).del(keys.toArray(String[]::new));
            LOG.infof("CRM role seed invalidated %d cached security context(s)", keys.size());
        } catch (RuntimeException e) {
            LOG.warnf("CRM role seed could not invalidate cached security contexts: %s",
                    e.getClass().getSimpleName());
        }
    }

    private int upsertPermissions(Connection connection) throws SQLException {
        int inserted = 0;
        try (PreparedStatement statement = connection.prepareStatement(INSERT_PERMISSION)) {
            for (String code : CrmRolePermissionMatrix.PERMISSIONS) {
                String[] parts = code.split(":");
                statement.setString(1, code);
                statement.setString(2, parts[0]);
                statement.setString(3, parts[1]);
                statement.setString(4, parts[2]);
                statement.setString(5, descriptionKey(code));
                statement.addBatch();
            }
            inserted += sum(statement.executeBatch());
        }
        return inserted;
    }

    private int upsertRoles(Connection connection) throws SQLException {
        int inserted = 0;
        try (PreparedStatement statement = connection.prepareStatement(INSERT_ROLE)) {
            for (CrmRolePermissionMatrix.RoleDefault defaultRole : CrmRolePermissionMatrix.ROLE_DEFAULTS) {
                statement.setString(1, defaultRole.roleCode());
                statement.setString(2, defaultRole.displayName());
                statement.setString(3, defaultRole.description());
                statement.addBatch();
            }
            inserted += sum(statement.executeBatch());
        }
        return inserted;
    }

    private int grantTenantAdmins(Connection connection) throws SQLException {
        int inserted = 0;
        try (PreparedStatement statement = connection.prepareStatement(GRANT_ROLE_PERMISSIONS)) {
            Array codes = connection.createArrayOf("text", CrmRolePermissionMatrix.PERMISSIONS.toArray());
            try {
                for (String roleCode : List.of(CrmRolePermissionMatrix.TENANT_OWNER,
                        CrmRolePermissionMatrix.TENANT_ADMIN)) {
                    statement.setArray(1, codes);
                    statement.setString(2, roleCode);
                    inserted += statement.executeUpdate();
                }
            } finally {
                codes.free();
            }
        }
        return inserted;
    }

    private int grantRoleDefaults(Connection connection) throws SQLException {
        int inserted = 0;
        try (PreparedStatement statement = connection.prepareStatement(GRANT_ROLE_PERMISSIONS)) {
            for (CrmRolePermissionMatrix.RoleDefault defaultRole : CrmRolePermissionMatrix.ROLE_DEFAULTS) {
                Array codes = connection.createArrayOf("text", defaultRole.permissions().toArray());
                try {
                    statement.setArray(1, codes);
                    statement.setString(2, defaultRole.roleCode());
                    inserted += statement.executeUpdate();
                } finally {
                    codes.free();
                }
            }
        }
        return inserted;
    }

    private static String descriptionKey(String code) {
        return "PERM_" + code.toUpperCase().replace(':', '_').replace('-', '_');
    }

    private static int sum(int[] counts) {
        int total = 0;
        for (int count : counts) {
            if (count > 0) {
                total += count;
            }
        }
        return total;
    }
}
