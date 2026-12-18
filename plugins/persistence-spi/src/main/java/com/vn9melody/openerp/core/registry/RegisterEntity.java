package com.vn9melody.openerp.core.registry;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Canonical Entity Registry marker owned by Core (ADR-S21-004 1.3 §14.1.5;
 * Sprint 22 / ADR-S22-003 §2.8: unified schema {@code public} and module key).
 *
 * <p>Published in the {@code plugin-persistence-spi} artifact so the backend and
 * all module sources consume one annotation instead of maintaining local copies.
 * {@code moduleKey} is the business module key ({@code catalog}, {@code inventory},
 * {@code org-structure}...) or a Core module key for Core-owned entities. Every
 * entity lives in the single {@code public} schema; isolation is enforced by
 * {@code tenant_id} + RLS, not by per-tenant schemas.</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface RegisterEntity {

    String entityName();

    /** Module that owns the entity (was {@code pluginId}). */
    String moduleKey() default "core-iam";

    String storage() default "postgres";

    String table();

    String[] publicFields() default {};

    String[] relations() default {};

    /** Unified schema that holds the table (always {@code public} in Sprint 22). */
    String schema() default "public";

    /** Fully qualified, compile-time checked repository signature. */
    String repositorySignature() default "";

    /** Field/column allowlist declared by the entity class, never by a manifest string. */
    String[] fields() default {};
}
