package com.vn9melody.openerp.plugins.employee.repository;

/**
 * Compile-time typed catalogue of this plugin's data operations (ADR-S21-004 E1/E2).
 * Each constant replaces a former free-form query descriptor string: the compiler
 * checks every call site and no runtime string is accepted as a data-access key.
 */
public enum EmployeeOperation {
    /** Former descriptor employee.list. */
    EMPLOYEE_LIST,
    /** Former descriptor employee.get. */
    EMPLOYEE_GET,
    /** Former descriptor employee.get_by_code. */
    EMPLOYEE_GET_BY_CODE,
    /** Former descriptor employee.get_by_user. */
    EMPLOYEE_GET_BY_USER,
    /** Former descriptor employee.insert. */
    EMPLOYEE_INSERT,
    /** Former descriptor employee.anonymize. */
    EMPLOYEE_ANONYMIZE,
    /** Former descriptor employee.update. */
    EMPLOYEE_UPDATE,
    /** Former descriptor employee.mark_scope_sync. */
    EMPLOYEE_MARK_SCOPE_SYNC,
    /** Former descriptor employee.link_user. */
    EMPLOYEE_LINK_USER,
    /** Former descriptor directory.list. */
    DIRECTORY_LIST,
    /** Former descriptor assignment.list. */
    ASSIGNMENT_LIST,
    /** Former descriptor employee.assignment.list. */
    EMPLOYEE_ASSIGNMENT_LIST,
    /** Former descriptor assignment.list_by_manager. */
    ASSIGNMENT_LIST_BY_MANAGER,
    /** Former descriptor assignment.insert. */
    ASSIGNMENT_INSERT,
    /** Former descriptor change_request.list. */
    CHANGE_REQUEST_LIST,
    /** Former descriptor change_request.get. */
    CHANGE_REQUEST_GET,
    /** Former descriptor change_request.insert. */
    CHANGE_REQUEST_INSERT,
    /** Former descriptor change_request.update_status. */
    CHANGE_REQUEST_UPDATE_STATUS,
    /** Former descriptor change_request.set_workflow. */
    CHANGE_REQUEST_SET_WORKFLOW,
    /** Former descriptor change_request_step.list. */
    CHANGE_REQUEST_STEP_LIST,
    /** Former descriptor change_request_step.insert. */
    CHANGE_REQUEST_STEP_INSERT,
    /** Former descriptor change_request_step.update. */
    CHANGE_REQUEST_STEP_UPDATE,
    /** Former descriptor field_config.list. */
    FIELD_CONFIG_LIST,
    /** Former descriptor field_config.insert. */
    FIELD_CONFIG_INSERT,
    /** Former descriptor field_config.update. */
    FIELD_CONFIG_UPDATE,
    /** Former descriptor document.list. */
    DOCUMENT_LIST,
    /** Former descriptor document.get. */
    DOCUMENT_GET,
    /** Former descriptor document.insert. */
    DOCUMENT_INSERT,
    /** Former descriptor document.update_scan. */
    DOCUMENT_UPDATE_SCAN,
    /** Former descriptor outbox.insert. */
    OUTBOX_INSERT,
    /** Former descriptor contract.list. */
    CONTRACT_LIST,
    /** Former descriptor contract.insert. */
    CONTRACT_INSERT,
    /** Former descriptor contract.update. */
    CONTRACT_UPDATE,
    /** Former descriptor reporting.list. */
    REPORTING_LIST,
    /** Former descriptor reporting.list_all. */
    REPORTING_LIST_ALL,
    /** Former descriptor reporting.insert. */
    REPORTING_INSERT,
    /** Former descriptor reporting.delete. */
    REPORTING_DELETE,
    /** Former descriptor approval_config.list. */
    APPROVAL_CONFIG_LIST,
    /** Former descriptor approval_config.insert. */
    APPROVAL_CONFIG_INSERT,
    /** Former descriptor approval_config.update. */
    APPROVAL_CONFIG_UPDATE,
    /** Former descriptor approval_config.delete. */
    APPROVAL_CONFIG_DELETE,
    /** Former descriptor onboarding.list. */
    ONBOARDING_LIST,
    /** Former descriptor onboarding.get. */
    ONBOARDING_GET,
    /** Former descriptor onboarding.get_by_token. */
    ONBOARDING_GET_BY_TOKEN,
    /** Former descriptor onboarding.insert. */
    ONBOARDING_INSERT,
    /** Former descriptor onboarding.update_status. */
    ONBOARDING_UPDATE_STATUS,
    /** Former descriptor campaign.list. */
    CAMPAIGN_LIST,
    /** Former descriptor campaign.get. */
    CAMPAIGN_GET,
    /** Former descriptor campaign.insert. */
    CAMPAIGN_INSERT,
    /** Former descriptor campaign.update_status. */
    CAMPAIGN_UPDATE_STATUS,
    /** Former descriptor campaign_recipient.list. */
    CAMPAIGN_RECIPIENT_LIST,
    /** Former descriptor campaign_recipient.insert. */
    CAMPAIGN_RECIPIENT_INSERT,
    /** Former descriptor campaign_recipient.skip_pending. */
    CAMPAIGN_RECIPIENT_SKIP_PENDING,
    /** Former descriptor privacy.list. */
    PRIVACY_LIST,
    /** Former descriptor privacy.get. */
    PRIVACY_GET,
    /** Former descriptor privacy.insert. */
    PRIVACY_INSERT,
    /** Former descriptor privacy.update_status. */
    PRIVACY_UPDATE_STATUS,
    /** Former descriptor consent.list. */
    CONSENT_LIST,
    /** Former descriptor consent.get_by_key. */
    CONSENT_GET_BY_KEY,
    /** Former descriptor consent.insert. */
    CONSENT_INSERT,
    /** Former descriptor consent.update. */
    CONSENT_UPDATE,
    /** Former descriptor employee.cross_plugin_inbox.get. */
    EMPLOYEE_CROSS_PLUGIN_INBOX_GET,
    /** Former descriptor employee.cross_plugin_inbox.by_key. */
    EMPLOYEE_CROSS_PLUGIN_INBOX_BY_KEY,
    /** Former descriptor employee.cross_plugin_inbox.insert. */
    EMPLOYEE_CROSS_PLUGIN_INBOX_INSERT,
    /** Former descriptor employee.cross_plugin_write.insert. */
    EMPLOYEE_CROSS_PLUGIN_WRITE_INSERT,
}
