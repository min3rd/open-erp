package com.vn9melody.openerp.plugins.form.repository;

/**
 * Compile-time typed catalogue of this plugin's data operations (ADR-S21-004 E1/E2).
 * Each constant replaces a former free-form query descriptor string: the compiler
 * checks every call site and no runtime string is accepted as a data-access key.
 */
public enum FormOperation {
    /** Former descriptor form.list. */
    FORM_LIST,
    /** Former descriptor form.get. */
    FORM_GET,
    /** Former descriptor form.get_by_slug. */
    FORM_GET_BY_SLUG,
    /** Former descriptor form.version.list. */
    FORM_VERSION_LIST,
    /** Former descriptor form.response.list. */
    FORM_RESPONSE_LIST,
    /** Former descriptor form.response.get. */
    FORM_RESPONSE_GET,
    /** Former descriptor form.response.by_key. */
    FORM_RESPONSE_BY_KEY,
    /** Former descriptor form.response.count. */
    FORM_RESPONSE_COUNT,
    /** Former descriptor form.file.get. */
    FORM_FILE_GET,
    /** Former descriptor catalog.types.visible. */
    CATALOG_TYPES_VISIBLE,
    /** Former descriptor catalog.types.by.code. */
    CATALOG_TYPES_BY_CODE,
    /** Former descriptor catalog.items.by.type. */
    CATALOG_ITEMS_BY_TYPE,
    /** Former descriptor form.insert. */
    FORM_INSERT,
    /** Former descriptor form.update. */
    FORM_UPDATE,
    /** Former descriptor form.publish. */
    FORM_PUBLISH,
    /** Former descriptor form.version.insert. */
    FORM_VERSION_INSERT,
    /** Former descriptor form.response.insert. */
    FORM_RESPONSE_INSERT,
    /** Former descriptor form.response.entity_write_update. */
    FORM_RESPONSE_ENTITY_WRITE_UPDATE,
    /** Former descriptor form.file.insert. */
    FORM_FILE_INSERT,
}
