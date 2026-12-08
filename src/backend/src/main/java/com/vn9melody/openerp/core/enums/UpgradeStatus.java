package com.vn9melody.openerp.core.enums;

/** Sprint 20 / DES-DB-S20-001 §3.4. */
public enum UpgradeStatus {
    PREFLIGHT,
    BACKUP,
    MAINTENANCE,
    MIGRATE,
    HEALTH,
    SMOKE,
    SUCCESS,
    ROLLED_BACK,
    FAILED
}
