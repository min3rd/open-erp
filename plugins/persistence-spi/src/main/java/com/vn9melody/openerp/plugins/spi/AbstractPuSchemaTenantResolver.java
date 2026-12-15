package com.vn9melody.openerp.plugins.spi;

import io.quarkus.hibernate.orm.PersistenceUnitExtension;

/**
 * CDI adapter base for a plugin persistence unit's tenant resolver.
 *
 * <p>This class is deliberately NOT a bean: a bean without a
 * {@link PersistenceUnitExtension} value would bind to the default persistence
 * unit and collide with {@code HibernateTenantResolver}. Plugin tranches add a
 * one-line subclass annotated {@code @ApplicationScoped} and
 * {@code @PersistenceUnitExtension("pu-<plugin>")}; the six configuration
 * steps are recorded in the TASK-632 handoff.</p>
 */
public abstract class AbstractPuSchemaTenantResolver extends TenantSchemaTenantResolver {
}
