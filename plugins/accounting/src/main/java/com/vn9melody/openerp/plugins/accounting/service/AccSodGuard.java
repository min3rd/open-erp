package com.vn9melody.openerp.plugins.accounting.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.accounting.api.AccountingErrorCode;
import com.vn9melody.openerp.plugins.accounting.api.AccountingResponseKey;
import com.vn9melody.openerp.plugins.accounting.entity.AccTenantPolicies;
import com.vn9melody.openerp.plugins.accounting.repository.AccTenantPoliciesRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Separation-of-Duties guard for Accounting (DEC-S17-04; AC-19).
 * Compares normalized userIds (never confusing userId vs employeeId).
 * Blocks AUDITOR role on all mutating actions.
 */
@ApplicationScoped
public class AccSodGuard {

    @Inject AccountingContextSupport ctx;
    @Inject @PersistenceUnit("pu-accounting") AccTenantPoliciesRepository policies;

    public void requireNotAuditor(String action) {
        if (ctx.roles().contains("AUDITOR") && !"CREATE_AUDIT_ADJ".equals(action)) {
            throw sod(action, "AUDITOR");
        }
    }

    public void requireDifferentUser(UUID actorUserId, UUID forbiddenUserId, String action,
                                     boolean allowSmallTeamRelax) {
        requireNotAuditor(action);
        if (actorUserId == null || forbiddenUserId == null) {
            return;
        }
        if (allowSmallTeamRelax && isSmallTeamRelaxed(ctx.tenantId())) {
            return;
        }
        if (actorUserId.equals(forbiddenUserId)) {
            throw sod(action, ctx.primaryRole());
        }
    }

    public void requireDifferentUserStrict(UUID actorUserId, UUID forbiddenUserId, String action) {
        requireDifferentUser(actorUserId, forbiddenUserId, action, false);
    }

    private boolean isSmallTeamRelaxed(UUID tenantId) {
        AccTenantPolicies p = policies.find("tenantId", tenantId).firstResult();
        return p != null && Boolean.TRUE.equals(p.sodRelaxedSmallTeam);
    }

    private static ApiException sod(String action, String role) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(AccountingResponseKey.ACTION, action);
        params.put(AccountingResponseKey.ACTOR_ROLE, role == null ? "UNKNOWN" : role);
        return new ApiException(403, AccountingErrorCode.SOD_VIOLATION,
                "Separation of duties violation", params);
    }
}
