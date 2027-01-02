package com.vn9melody.openerp.plugins.workflow.api;

import java.util.List;

/**
 * In-process bootstrap API published by {@code workflow} for {@code accounting}
 * so all 10 {@code accounting.*} approval definitions are guaranteed to be
 * {@code PUBLISHED} for the authenticated tenant.
 */
public interface WorkflowAccountingBootstrapApi {

    List<String> ensureForCurrentTenant();
}
