package com.vn9melody.openerp.plugins.crm.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.EmployeeDirectoryPort.EmployeeIdentityView;
import com.vn9melody.openerp.plugins.crm.api.CrmErrorCode;
import com.vn9melody.openerp.plugins.crm.api.CrmResponseKey;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Separation-of-Duties guard (DES-ARCH §5.1; AC-21): the actor may never
 * approve/reassign their own maker/owner record; the Auditor role is read-only
 * even if a permission were mis-projected.
 *
 * <p>BUG-821: {@code ownerId} and {@code otherEmployeeId} are employee ids while
 * {@code actorId}/{@code createdBy}/{@code makerId} are user ids. Owner and
 * reassign checks compare the caller's resolved employee id (fallback to the
 * user id when the caller has no employee profile); maker checks keep comparing
 * user ids.</p>
 */
@ApplicationScoped
public class CrmSodGuard {

    @Inject CrmContextSupport ctx;

    public void requireNotAuditor(String action) {
        if (ctx.roles().contains("AUDITOR")) {
            throw sod(action, "AUDITOR");
        }
    }

    public void requireActorNotOwner(UUID actorId, UUID ownerId, UUID createdBy, String action) {
        if (actorId == null) {
            return;
        }
        if (callerEmployeeId(actorId).equals(ownerId) || actorId.equals(createdBy)) {
            throw sod(action, ctx.primaryRole());
        }
    }

    public void requireActorNotMaker(UUID actorId, UUID makerId, String action) {
        if (actorId != null && actorId.equals(makerId)) {
            throw sod(action, ctx.primaryRole());
        }
    }

    public void requireActorDifferent(UUID actorId, UUID otherEmployeeId, String action) {
        if (actorId != null && callerEmployeeId(actorId).equals(otherEmployeeId)) {
            throw sod(action, ctx.primaryRole());
        }
    }

    /**
     * Employee id of the authenticated caller; falls back to the user id when the
     * caller has no employee profile (keeps the previous comparison semantics).
     */
    private UUID callerEmployeeId(UUID actorId) {
        return ctx.findEmployeeByUserId(actorId)
            .map(EmployeeIdentityView::employeeId)
            .orElse(actorId);
    }

    private static ApiException sod(String action, String actorRole) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put(CrmResponseKey.Json.ACTION, action);
        params.put(CrmResponseKey.Json.ACTOR_ROLE, actorRole == null ? "UNKNOWN" : actorRole);
        return new ApiException(403, CrmErrorCode.SOD_VIOLATION,
            "Separation of duties violation", params);
    }
}
