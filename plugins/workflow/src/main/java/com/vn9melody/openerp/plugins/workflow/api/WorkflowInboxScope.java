package com.vn9melody.openerp.plugins.workflow.api;

/**
 * Task inbox scope enum (DES-API-S08-001 0.3 §4.1.2, TASK-820).
 * Mirrors the TypeScript {@code WorkflowInboxScope} union in
 * {@code plugins/workflow/web/src/app/workflow.service.ts}.
 */
public enum WorkflowInboxScope {
    MINE,
    CANDIDATE,
    ALL
}
