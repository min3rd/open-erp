package com.vn9melody.openerp.plugins.workflow.repository;

/**
 * Compile-time typed catalogue of this plugin's data operations (ADR-S21-004 E1/E2).
 * Each constant replaces a former free-form query descriptor string: the compiler
 * checks every call site and no runtime string is accepted as a data-access key.
 */
public enum WorkflowOperation {
    /** Former descriptor definition.list. */
    DEFINITION_LIST,
    /** Former descriptor definition.get. */
    DEFINITION_GET,
    /** Former descriptor definition.latest. */
    DEFINITION_LATEST,
    /** Former descriptor instance.get. */
    INSTANCE_GET,
    /** Former descriptor instance.by_idem. */
    INSTANCE_BY_IDEM,
    /** Former descriptor instance.list. */
    INSTANCE_LIST,
    /** Former descriptor task.get. */
    TASK_GET,
    /** Former descriptor task.inbox. */
    TASK_INBOX,
    /** Former descriptor task.list_by_instance. */
    TASK_LIST_BY_INSTANCE,
    /** Former descriptor event.list_by_instance. */
    EVENT_LIST_BY_INSTANCE,
    /** Former descriptor trigger.list. */
    TRIGGER_LIST,
    /** Former descriptor webhook.get_by_path. */
    WEBHOOK_GET_BY_PATH,
    /** Former descriptor webhook.list. */
    WEBHOOK_LIST,
    /** Former descriptor definition.insert. */
    DEFINITION_INSERT,
    /** Former descriptor definition.publish. */
    DEFINITION_PUBLISH,
    /** Former descriptor instance.insert. */
    INSTANCE_INSERT,
    /** Former descriptor instance.complete. */
    INSTANCE_COMPLETE,
    /** Former descriptor task.insert. */
    TASK_INSERT,
    /** Former descriptor task.update. */
    TASK_UPDATE,
    /** Former descriptor event.insert. */
    EVENT_INSERT,
    /** Former descriptor trigger.insert. */
    TRIGGER_INSERT,
    /** Former descriptor trigger.delete. */
    TRIGGER_DELETE,
    /** Former descriptor webhook.insert. */
    WEBHOOK_INSERT,
    /** Former descriptor webhook.rotate. */
    WEBHOOK_ROTATE,
}
