package com.vn9melody.openerp.core.registry;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Canonical Entity Registry marker owned by Core (ADR-S21-004 1.3 §14.1.5).
 *
 * <p>Published in the {@code plugin-persistence-spi} artifact so the backend and
 * all 9 plugins consume one annotation instead of maintaining local copies
 * (R-S21-28 drift guard). Field/column names are declared on the entity class
 * itself; {@code fields}/{@code schemaPattern} are registry metadata, never a
 * data-access string descriptor.</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface RegisterEntity {

    String entityName();

    String pluginId() default "core-iam";

    String storage() default "postgres";

    String table();

    String[] publicFields() default {};

    String[] relations() default {};

    /** Regex the routed {@code tenant_<id8>_<plugin>} schema must match; empty for legacy core entities. */
    String schemaPattern() default "";

    /** Fully qualified, compile-time checked repository signature. */
    String repositorySignature() default "";

    /** Field/column allowlist declared by the entity class, never by a manifest string. */
    String[] fields() default {};
}
