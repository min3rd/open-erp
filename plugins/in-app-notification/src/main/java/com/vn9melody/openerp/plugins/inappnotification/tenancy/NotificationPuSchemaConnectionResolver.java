package com.vn9melody.openerp.plugins.inappnotification.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaConnectionResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * TASK-634 step 4 adapter: binds the Core-owned connection resolver to the
 * notification persistence unit. The plugin key is fixed by {@code super(...)}
 * and the PU configuration — never read from a request body or header.
 */
@ApplicationScoped
@PersistenceUnitExtension("pu-in-app-notification")
public class NotificationPuSchemaConnectionResolver extends AbstractPuSchemaConnectionResolver {

    public NotificationPuSchemaConnectionResolver() {
        super("in-app-notification");
    }
}
