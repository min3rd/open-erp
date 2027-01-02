package com.vn9melody.openerp.plugins.workflow.api;

import com.vn9melody.openerp.plugins.workflow.service.WorkflowAccountingDefinitionSeeder;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.List;

@ApplicationScoped
public class WorkflowAccountingBootstrapApiImpl implements WorkflowAccountingBootstrapApi {

    @Inject WorkflowAccountingDefinitionSeeder seeder;

    @Override
    public List<String> ensureForCurrentTenant() {
        return seeder.ensureForCurrentTenant();
    }
}
