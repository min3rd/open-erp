package com.vn9melody.openerp.plugins.inappnotification.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaTenantResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/** Tenant id for the notification PU comes from the authenticated request context. */
@ApplicationScoped
@PersistenceUnitExtension("pu-in-app-notification")
public class NotificationPuSchemaTenantResolver extends AbstractPuSchemaTenantResolver {
}
