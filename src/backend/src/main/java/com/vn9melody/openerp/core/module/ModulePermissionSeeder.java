package com.vn9melody.openerp.core.module;

import com.vn9melody.openerp.modules.iam.repository.PermissionRepository;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.jboss.logging.Logger;

/**
 * Idempotent startup seed of the module permission catalog (ADR-S22-005
 * D-044; ADR-S14-001 D-140-03/D-140-15): every permission in
 * {@link ModuleRegistry} (157 module + 2 Core module-admin = 159) is upserted
 * into {@code permissions} and granted to the system roles
 * {@code TENANT_OWNER}/{@code TENANT_ADMIN}, plus the existing Sprint 07 role
 * defaults for {@code GENERAL_MANAGER}/{@code STAFF}/{@code VIEWER}.
 *
 * <p>The CRM business role matrix (3 new system roles {@code CFO}/
 * {@code BRANCH_MANAGER}/{@code AUDITOR} plus the 9-role default mapping from
 * DES-API-S14-001 §1.5) is seeded idempotently by the CRM module's
 * {@code CrmRolePermissionSeeder} at startup; it never widens the permissions
 * of any other system role.</p>
 *
 * <p>Runs once per boot before requests are served; no permission code is
 * deleted. Repeated boots are no-ops.</p>
 */
@ApplicationScoped
public class ModulePermissionSeeder {

    private static final Logger LOG = Logger.getLogger(ModulePermissionSeeder.class);

    @Inject
    ModuleRegistry moduleRegistry;

    @Inject
    PermissionRepository permissionRepository;

    @Inject
    EntityManager entityManager;

    void onStart(@Observes StartupEvent event) {
        try {
            QuarkusTransaction.requiringNew().run(this::seedInternal);
        } catch (RuntimeException e) {
            LOG.errorf(e, "Module permission seeding failed");
            throw e;
        }
    }

    int seedInternal() {
        int inserted = 0;
        for (String code : moduleRegistry.allPermissions()) {
            String[] parts = code.split(":");
            if (parts.length != 3) {
                LOG.warnf("Module permission seeder skipped malformed code %s", code);
                continue;
            }
            String descriptionKey = "PERM_" + code.toUpperCase().replace(':', '_').replace('-', '_');
            inserted += entityManager.createNativeQuery("""
                    INSERT INTO permissions
                        (id, code, domain, resource, action, description_key, is_system, created_at)
                    VALUES (gen_random_uuid(), ?1, ?2, ?3, ?4, ?5, false, NOW())
                    ON CONFLICT (code) DO NOTHING
                    """)
                    .setParameter(1, code)
                    .setParameter(2, parts[0])
                    .setParameter(3, parts[1])
                    .setParameter(4, parts[2])
                    .setParameter(5, descriptionKey)
                    .executeUpdate();
        }
        int granted = 0;
        for (String code : moduleRegistry.allPermissions()) {
            var permission = permissionRepository.findByCode(code);
            if (permission == null) {
                continue;
            }
            granted += entityManager.createNativeQuery("""
                    INSERT INTO role_permissions (role_id, permission_id, granted_at)
                    SELECT r.id, ?1, NOW() FROM roles r
                    WHERE r.tenant_id IS NULL AND r.code IN ('TENANT_OWNER', 'TENANT_ADMIN')
                    ON CONFLICT (role_id, permission_id) DO NOTHING
                    """)
                    .setParameter(1, permission.id)
                    .executeUpdate();
        }
        int roleDefaults = seedRoleDefaults();
        if (inserted > 0 || granted > 0 || roleDefaults > 0) {
            LOG.infof("Module permission seed applied: %d permission(s) inserted, %d role grant(s), %d default grant(s)",
                    inserted, granted, roleDefaults);
        } else {
            LOG.debugf("Module permission seed up to date (%d permission codes)", moduleRegistry.allPermissions().size());
        }
        return inserted + granted + roleDefaults;
    }

    /** Kept from PluginPermissionSeeder.seedPluginRoleDefaults (D-044). */
    private int seedRoleDefaults() {
        return entityManager.createNativeQuery("""
                INSERT INTO role_permissions (role_id, permission_id, granted_at)
                SELECT r.id, p.id, NOW()
                FROM roles r CROSS JOIN permissions p
                WHERE r.tenant_id IS NULL AND (
                    (r.code = 'GENERAL_MANAGER' AND p.code IN (
                        'employee:profile:read', 'employee:self:read', 'employee:self:update',
                        'employee:document:read', 'employee:directory:read', 'employee:org-chart:read',
                        'form:response:read', 'form:response:export',
                        'workflow:task:action', 'workflow:instance:read', 'workflow:report:read'))
                    OR (r.code = 'STAFF' AND p.code IN (
                        'employee:self:read', 'employee:self:update', 'employee:document:read',
                        'employee:directory:read', 'employee:org-chart:read',
                        'form:response:read', 'workflow:task:action', 'workflow:instance:read'))
                    OR (r.code = 'VIEWER' AND p.code IN (
                        'employee:profile:read', 'employee:directory:read', 'employee:org-chart:read',
                        'form:response:read', 'workflow:instance:read', 'workflow:report:read'))
                    OR (r.code IN ('GENERAL_MANAGER', 'STAFF', 'VIEWER')
                        AND p.code = 'in-app-notification:notification:read')
                )
                ON CONFLICT (role_id, permission_id) DO NOTHING
                """)
                .executeUpdate();
    }
}
