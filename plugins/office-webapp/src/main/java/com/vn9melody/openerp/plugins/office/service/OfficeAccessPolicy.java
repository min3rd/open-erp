package com.vn9melody.openerp.plugins.office.service;

import com.vn9melody.openerp.plugins.office.dto.OfficeDocumentDto;
import com.vn9melody.openerp.plugins.office.dto.OfficeDocumentPermissionDto;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Pure ACL policy so access rules are testable without the data gateway. */
public final class OfficeAccessPolicy {

    private OfficeAccessPolicy() {}

    public static boolean isOwner(OfficeDocumentDto document, UUID userId) {
        return document != null && userId != null && userId.equals(document.createdBy());
    }

    public static boolean canRead(OfficeDocumentDto document, UUID userId, boolean platform,
                                  List<OfficeDocumentPermissionDto> permissions) {
        return canRead(document, userId, Set.of(), platform, permissions);
    }

    public static boolean canRead(OfficeDocumentDto document, UUID userId, Set<UUID> roleIds,
                                  boolean platform, List<OfficeDocumentPermissionDto> permissions) {
        if (platform || isOwner(document, userId)) return true;
        return permissions.stream().anyMatch(permission -> matchesSubject(permission, userId, roleIds)
                && ("READ".equalsIgnoreCase(permission.permission())
                        || "WRITE".equalsIgnoreCase(permission.permission())));
    }

    public static boolean canWrite(OfficeDocumentDto document, UUID userId, boolean platform,
                                   List<OfficeDocumentPermissionDto> permissions) {
        return canWrite(document, userId, Set.of(), platform, permissions);
    }

    public static boolean canWrite(OfficeDocumentDto document, UUID userId, Set<UUID> roleIds,
                                   boolean platform, List<OfficeDocumentPermissionDto> permissions) {
        if (platform || isOwner(document, userId)) return true;
        return permissions.stream().anyMatch(permission -> matchesSubject(permission, userId, roleIds)
                && "WRITE".equalsIgnoreCase(permission.permission()));
    }

    public static boolean canManage(OfficeDocumentDto document, UUID userId, boolean platform) {
        return platform || isOwner(document, userId);
    }

    private static boolean matchesSubject(OfficeDocumentPermissionDto permission, UUID userId, Set<UUID> roleIds) {
        if (permission.subjectId() == null) return false;
        if ("USER".equalsIgnoreCase(permission.subjectType())) {
            return userId != null && userId.equals(permission.subjectId());
        }
        if ("ROLE".equalsIgnoreCase(permission.subjectType())) {
            return roleIds != null && roleIds.contains(permission.subjectId());
        }
        return false;
    }
}
