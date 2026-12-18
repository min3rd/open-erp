package com.vn9melody.openerp.plugins.employee.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.port.IamDirectoryPort;
import com.vn9melody.openerp.plugins.employee.api.EmployeeErrorCode;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Offboarding decision via the Core in-process directory port
 * (Sprint 22 / ADR-S22-002 §2.5.1 X12). Replaces the former canonical typed
 * gRPC {@code EmployeeQueryService.OffboardingCheck} client. Fail-closed: an
 * unavailable port never permits removing access.
 */
@ApplicationScoped
public class EmployeeGovernanceClient {

    @Inject
    Instance<IamDirectoryPort> directory;

    public record Decision(boolean lastOwner, boolean lastAdmin, boolean platformRole,
                           long ownerCount, long adminCount, List<String> platformRoles) {
    }

    static Decision fromPort(IamDirectoryPort.OffboardingDecision result) {
        if (result == null) {
            throw unavailable("Core governance check is unavailable");
        }
        return new Decision(result.lastOwner(), result.lastAdmin(), result.platformRole(),
                result.ownerCount(), result.adminCount(),
                result.platformRoles() == null ? List.of() : List.copyOf(result.platformRoles()));
    }

    public Decision check(UUID userId) {
        if (directory == null || directory.isUnsatisfied()) {
            throw unavailable("Core governance check is unavailable");
        }
        try {
            return fromPort(directory.get().offboardingCheck(userId));
        } catch (ApiException e) {
            throw e;
        } catch (RuntimeException e) {
            throw unavailable("Core governance check is unavailable");
        }
    }

    private static ApiException unavailable(String message) {
        return new ApiException(503, EmployeeErrorCode.EMPLOYEE_GOVERNANCE_CHECK_UNAVAILABLE,
                message, Map.of());
    }
}
