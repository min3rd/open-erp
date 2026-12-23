package com.vn9melody.openerp.plugin.sdk.port;

import java.util.List;
import java.util.UUID;

/**
 * Core-provided in-process directory port consumed by modules (Sprint 22 /
 * ADR-S22-002 §2.5.1 X12; replaces the Core gRPC identity adapter). The tenant
 * is read from the authenticated request context, never from the caller.
 */
public interface IamDirectoryPort {

    OffboardingDecision offboardingCheck(UUID userId);

    List<String> listTenantAdmins();

    /**
     * Active user ids holding the given role code in the authenticated tenant
     * (tenant-scoped; TASK-817 / BUG-827 additive contract).
     */
    List<String> listUsersByRole(String roleCode);

    record OffboardingDecision(boolean lastOwner, boolean lastAdmin, boolean platformRole,
                               long ownerCount, long adminCount, List<String> platformRoles) {
    }
}
