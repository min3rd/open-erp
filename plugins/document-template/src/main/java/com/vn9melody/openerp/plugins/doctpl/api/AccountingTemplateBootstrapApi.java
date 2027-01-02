package com.vn9melody.openerp.plugins.doctpl.api;

/**
 * In-process idempotent template bootstrap API published by {@code document-template}
 * for {@code accounting} (Sprint 17 deep integration). Ensures all 10 standard
 * {@code ACC_TPL_*} templates exist with a {@code PUBLISHED} active version for
 * the authenticated tenant so PDF/DOCX/XLSX rendering and Office WebApp direct
 * preview work out of the box.
 */
public interface AccountingTemplateBootstrapApi {

    /**
     * Ensures all 10 {@code ACC_TPL_*} templates are created and published for
     * the authenticated tenant. Returns the number of templates newly created
     * or published during this call.
     */
    int ensureAccountingTemplatesForCurrentTenant();
}
