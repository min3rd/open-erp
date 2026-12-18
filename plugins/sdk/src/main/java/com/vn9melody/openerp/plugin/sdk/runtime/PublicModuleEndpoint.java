package com.vn9melody.openerp.plugin.sdk.runtime;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a module resource class or method that may be called with a
 * {@code PUBLIC_SURFACE} Bearer token (Sprint 22 / ADR-S22-005 D-043,
 * DES-API-S22-001 §7.4). Core's {@code ModuleAccessFilter} rejects public
 * tokens on any module endpoint that is not annotated.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface PublicModuleEndpoint {
}
