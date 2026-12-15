package com.vn9melody.openerp.plugins.employee.service;

import com.vn9melody.openerp.plugin.sdk.api.ApiException;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.EmployeeQueryServiceGrpc;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.OffboardingQuery;
import com.vn9melody.openerp.plugin.sdk.crossplugin.v1.OffboardingResult;
import com.vn9melody.openerp.plugins.employee.api.EmployeeErrorCode;
import io.grpc.stub.MetadataUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Offboarding decision via the canonical typed gRPC contract
 * (ADR-S21-004 1.2 §4.2 #19), replacing the former REST
 * the former Core offboarding-check REST path. Fail-closed: an
 * unavailable gRPC channel never permits removing access.
 */
@ApplicationScoped
public class EmployeeGovernanceClient {

    @Inject
    EmployeeGrpcSupport transport;

    public record Decision(boolean lastOwner, boolean lastAdmin, boolean platformRole,
                           long ownerCount, long adminCount, List<String> platformRoles) {
    }

    /** Typed mapping from the canonical proto response (no JSON payload parsing). */
    static Decision fromProto(OffboardingResult result) {
        if (result == null || (result.getCode() != null && !result.getCode().isBlank()
                && !"OK".equals(result.getCode()))) {
            throw unavailable("Core governance check is unavailable");
        }
        return new Decision(result.getLastOwner(), result.getLastAdmin(),
                result.getPlatformRole(), result.getOwnerCount(), result.getAdminCount(),
                List.copyOf(result.getPlatformRolesList()));
    }

    public Decision check(UUID userId) {
        OffboardingResult result = transport.call(
                channel -> EmployeeQueryServiceGrpc.newBlockingStub(channel)
                        .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(
                                transport.metadata()))
                        .withDeadlineAfter(Math.max(1, transport.deadlineSeconds),
                                java.util.concurrent.TimeUnit.SECONDS),
                stub -> stub.offboardingCheck(OffboardingQuery.newBuilder()
                        .setUserId(String.valueOf(userId)).build()));
        return fromProto(result);
    }

    private static ApiException unavailable(String message) {
        return new ApiException(503, EmployeeErrorCode.EMPLOYEE_GOVERNANCE_CHECK_UNAVAILABLE,
                message, Map.of());
    }
}
