package com.vn9melody.openerp.plugins.employee.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaTenantResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/** TASK-635 step 4: tenant id comes from the authenticated request context. */
@ApplicationScoped
@PersistenceUnitExtension("pu-employee")
public class EmployeePuSchemaTenantResolver extends AbstractPuSchemaTenantResolver {
}
