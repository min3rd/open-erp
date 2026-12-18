package com.vn9melody.openerp.plugin.sdk.port;

/**
 * Core-provided port that lets module-owned cross-module ports fail closed when
 * the target module is disabled for the current tenant (Sprint 22 /
 * ADR-S22-002 §2.5.1: module đích tắt → {@code MODULE_DISABLED_FOR_TENANT}).
 *
 * <p>Implemented by Core over {@code tenant_modules} and evaluated inside the
 * caller's tenant GUC transaction. When no Core implementation is present
 * (module built/tested in isolation) consumers treat the module as available.</p>
 */
public interface ModuleStatusPort {

    /** True when {@code moduleKey} is ACTIVE for the authenticated tenant. */
    boolean isActive(String moduleKey);
}
