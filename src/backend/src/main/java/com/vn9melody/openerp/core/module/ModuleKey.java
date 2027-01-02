package com.vn9melody.openerp.core.module;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Optional;

/**
 * Canonical module keys for the 11 in-process business modules
 * (Sprint 22 / ADR-S22-005 D-040; Sprint 14 / ADR-S14-001 D-140-01;
 * DES-API-S22-001 §2.1, §8.3).
 *
 * <p>Mirrors {@code ModuleKey} in the frontend {@code @shared/module-host}
 * enum 1-1. Each value also owns the legacy package prefix
 * {@code com.vn9melody.openerp.plugins.<pkg>.*} used by
 * {@code ModuleAccessFilter} to resolve the module of a JAX-RS resource.</p>
 */
public enum ModuleKey {

    CATALOG("catalog", "com.vn9melody.openerp.plugins.catalog."),
    ORG_STRUCTURE("org-structure", "com.vn9melody.openerp.plugins.organization."),
    EMPLOYEE("employee", "com.vn9melody.openerp.plugins.employee."),
    FORM("form", "com.vn9melody.openerp.plugins.form."),
    WORKFLOW("workflow", "com.vn9melody.openerp.plugins.workflow."),
    ATTENDANCE("attendance", "com.vn9melody.openerp.plugins.attendance."),
    DOCUMENT_TEMPLATE("document-template", "com.vn9melody.openerp.plugins.doctpl."),
    IN_APP_NOTIFICATION("in-app-notification", "com.vn9melody.openerp.plugins.inappnotification."),
    OFFICE_WEBAPP("office-webapp", "com.vn9melody.openerp.plugins.office."),
    INVENTORY("inventory", "com.vn9melody.openerp.plugins.inventory."),
    CRM("crm", "com.vn9melody.openerp.plugins.crm."),
    PURCHASING("purchasing", "com.vn9melody.openerp.plugins.purchasing."),
    ACCOUNTING("accounting", "com.vn9melody.openerp.plugins.accounting.");

    private final String value;
    private final String packagePrefix;

    ModuleKey(String value, String packagePrefix) {
        this.value = value;
        this.packagePrefix = packagePrefix;
    }

    @JsonValue
    public String value() {
        return value;
    }

    /** Legacy Java package prefix owned by this module (read-only source root name). */
    public String packagePrefix() {
        return packagePrefix;
    }

    public static Optional<ModuleKey> fromString(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        String normalized = value.trim();
        for (ModuleKey key : values()) {
            if (key.value.equals(normalized)) {
                return Optional.of(key);
            }
        }
        return Optional.empty();
    }
}
