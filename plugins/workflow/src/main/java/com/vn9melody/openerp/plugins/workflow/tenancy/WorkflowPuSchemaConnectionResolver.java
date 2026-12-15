package com.vn9melody.openerp.plugins.workflow.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaConnectionResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * TASK-635 step 4: binds the shared Core connection resolver to the
 * workflow persistence unit. The plugin key is fixed by {@code super("workflow")}
 * and the PU configuration; it is never read from a request body or header.
 */
@ApplicationScoped
@PersistenceUnitExtension("pu-workflow")
public class WorkflowPuSchemaConnectionResolver extends AbstractPuSchemaConnectionResolver {

    public WorkflowPuSchemaConnectionResolver() {
        super("workflow");
    }
}
