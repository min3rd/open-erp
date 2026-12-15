package com.vn9melody.openerp.plugins.attendance.tenancy;

import com.vn9melody.openerp.plugins.spi.AbstractPuSchemaConnectionResolver;
import io.quarkus.hibernate.orm.PersistenceUnitExtension;
import jakarta.enterprise.context.ApplicationScoped;

/** Binds the shared SPI schema connection resolver to this plugin's persistence unit. */
@ApplicationScoped
@PersistenceUnitExtension("pu-attendance")
public class AttendancePuSchemaConnectionResolver extends AbstractPuSchemaConnectionResolver {
    public AttendancePuSchemaConnectionResolver() { super("attendance"); }
}
