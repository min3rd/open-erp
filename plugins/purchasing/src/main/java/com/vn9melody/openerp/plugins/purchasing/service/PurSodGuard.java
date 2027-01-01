package com.vn9melody.openerp.plugins.purchasing.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingErrorCode;
import com.vn9melody.openerp.plugins.purchasing.api.PurchasingResponseKey;
import com.vn9melody.openerp.plugins.purchasing.entity.PurTenantPolicies;
import com.vn9melody.openerp.plugins.purchasing.repository.PurTenantPoliciesRepository;
import io.quarkus.hibernate.orm.PersistenceUnit;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Separation-of-Duties guard for Purchasing (DEC-S15-04; AC-21).
 * Compares normalized userIds (never confusing userId vs employeeId).
 * Respects optional sod_relaxed_small_team only when tenant explicitly enables it.
 */
@ApplicationScoped
public class PurSodGuard {

    @Inject PurchasingContextSupport ctx;
    @Inject @PersistenceUnit("pu-purchasing") PurTenantPoliciesRepository policies;

    public void requireNotAuditor(String action) {
        if (ctx.roles().contains("AUDITOR")) {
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
        PurTenantPolicies p = policies.find("tenantId", tenantId).firstResult();
        return p != null && Boolean.TRUE.equals(p.sodRelaxedSmallTeam);
    }

    private static ApiException sod(String action, String role) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(PurchasingResponseKey.ACTION, action);
        params.put(PurchasingResponseKey.ACTOR_ROLE, role == null ? "UNKNOWN" : role);
        return new ApiException(403, PurchasingErrorCode.PUR_SOD_VIOLATION,
                "Separation of duties violation", params);
    }
}
