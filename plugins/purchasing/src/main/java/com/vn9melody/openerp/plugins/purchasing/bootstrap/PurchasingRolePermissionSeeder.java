package com.vn9melody.openerp.plugins.purchasing.bootstrap;

import io.agroal.api.AgroalDataSource;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import org.jboss.logging.Logger;

/** Idempotent startup seed for Purchasing permissions and SME default roles. */
@ApplicationScoped
public class PurchasingRolePermissionSeeder {

    private static final Logger LOG = Logger.getLogger(PurchasingRolePermissionSeeder.class);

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

    @Inject AgroalDataSource dataSource;

    void onStart(@Observes StartupEvent event) {
        int inserted = seed();
        if (inserted > 0) {
            LOG.infof("Purchasing role/permission seed applied: %d row(s)", inserted);
        }
    }

    public int seed() {
        int inserted = 0;
        try (Connection c = dataSource.getConnection()) {
            boolean prev = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(INSERT_PERMISSION)) {
                    for (String code : PurchasingRolePermissionMatrix.PERMISSIONS) {
                        String[] parts = code.split(":");
                        ps.setString(1, code);
                        ps.setString(2, parts[0]);
                        ps.setString(3, parts[1]);
                        ps.setString(4, parts[2]);
                        ps.setString(5, "PERM_" + code.toUpperCase().replace(':', '_').replace('-', '_'));
                        ps.addBatch();
                    }
                    for (int n : ps.executeBatch()) if (n > 0) inserted += n;
                }
                try (PreparedStatement ps = c.prepareStatement(INSERT_ROLE)) {
                    for (var role : PurchasingRolePermissionMatrix.ROLE_DEFAULTS) {
                        ps.setString(1, role.roleCode());
                        ps.setString(2, role.displayName());
                        ps.setString(3, role.description());
                        ps.addBatch();
                    }
                    for (int n : ps.executeBatch()) if (n > 0) inserted += n;
                }
                try (PreparedStatement ps = c.prepareStatement(GRANT_ROLE_PERMISSIONS)) {
                    Array all = c.createArrayOf("text", PurchasingRolePermissionMatrix.PERMISSIONS.toArray());
                    try {
                        for (String admin : List.of(PurchasingRolePermissionMatrix.TENANT_OWNER,
                                PurchasingRolePermissionMatrix.TENANT_ADMIN)) {
                            ps.setArray(1, all);
                            ps.setString(2, admin);
                            inserted += ps.executeUpdate();
                        }
                    } finally {
                        all.free();
                    }
                    for (var role : PurchasingRolePermissionMatrix.ROLE_DEFAULTS) {
                        Array codes = c.createArrayOf("text", role.permissions().toArray());
                        try {
                            ps.setArray(1, codes);
                            ps.setString(2, role.roleCode());
                            inserted += ps.executeUpdate();
                        } finally {
                            codes.free();
                        }
                    }
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException ex) { e.addSuppressed(ex); }
                throw e;
            } finally {
                try { c.setAutoCommit(prev); } catch (SQLException ignored) {}
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Purchasing role/permission seeding failed", e);
        }
        return inserted;
    }
}
