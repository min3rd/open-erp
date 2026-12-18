package com.vn9melody.openerp.core.module;

/** Per-tenant module enablement status (ADR-S22-005 D-041; DB check ACTIVE/INACTIVE). */
public enum TenantModuleStatus {
    ACTIVE,
    INACTIVE;

    public static TenantModuleStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
