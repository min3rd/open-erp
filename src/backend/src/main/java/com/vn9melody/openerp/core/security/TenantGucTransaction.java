package com.vn9melody.openerp.core.security;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.UUID;
import org.jboss.logging.Logger;

/**
 * Programmatic helper for opening a transaction that carries the tenant GUC
 * and runtime role (ADR-S19-001). HTTP requests use
 * {@link TenantGucFilter}; background jobs and tests can call this helper when
 * they need the same fail-closed tenant binding.
 *
 * <p>JTA transactions are thread-bound. Callers must execute their work on the
 * calling thread; work that hops threads must set the GUC inside its own
 * transaction through {@link TenantGucSupport}.</p>
 */
@ApplicationScoped
public class TenantGucTransaction {

    private static final Logger LOG = Logger.getLogger(TenantGucTransaction.class);

    @Inject
    EntityManager entityManager;

    @Transactional(rollbackOn = Exception.class)
    public <T> T execute(UUID tenantId, TenantAction<T> action) throws Exception {
        applyTenant(tenantId);
        applyRuntimeRole();
        return action.run();
    }

    private void applyTenant(UUID tenantId) {
        entityManager.createNativeQuery(
                "SELECT set_config('" + TenantGucSupport.CURRENT_TENANT_GUC + "', ?1, true), "
                    + "set_config('" + TenantGucSupport.LEGACY_TENANT_GUC + "', ?1, true)")
            .setParameter(1, tenantId.toString())
            .getSingleResult();
    }

    private void applyRuntimeRole() {
        try {
            Boolean canSetRole = (Boolean) entityManager.createNativeQuery(
                    "SELECT (r.rolsuper OR pg_has_role(current_user, 'openerp_app', 'MEMBER')) "
                        + "AND EXISTS (SELECT 1 FROM pg_roles app WHERE app.rolname = 'openerp_app') "
                        + "FROM pg_roles r WHERE r.rolname = current_user")
                .getSingleResult();
            if (Boolean.TRUE.equals(canSetRole)) {
                entityManager.createNativeQuery("SET LOCAL ROLE openerp_app").executeUpdate();
            }
        } catch (RuntimeException e) {
            // The connection may already be the runtime role, or the role may
            // not exist yet during a migration rollout. FORCE RLS still applies
            // to the owner, so this is a defense-in-depth downgrade and must
            // not fail the request.
            LOG.debugf("Tenant runtime role was not applied: %s", e.getMessage());
        }
    }

    @FunctionalInterface
    public interface TenantAction<T> {
        T run() throws Exception;
    }
}
