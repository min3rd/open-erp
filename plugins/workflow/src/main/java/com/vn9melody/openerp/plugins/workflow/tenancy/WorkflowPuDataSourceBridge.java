package com.vn9melody.openerp.plugins.workflow.tenancy;

import io.agroal.api.AgroalDataSource;
import io.quarkus.agroal.DataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

/**
 * TASK-635 step 4 wiring: the plugin owns one named datasource (bound to
 * pu-workflow), while the shared SPI connection resolver injects
 * AgroalDataSource with the default qualifier. This bridge exposes that same
 * named datasource as the default bean so the PU adapter can resolve it.
 * No credential is created here; the datasource is provisioned by Core.
 */
@ApplicationScoped
public class WorkflowPuDataSourceBridge {

    @Produces
    AgroalDataSource defaultAgroalDatasource(@DataSource("workflow-ds") AgroalDataSource datasource) {
        return datasource;
    }
}
