package com.vn9melody.openerp.plugins.office.api;

public final class OfficeErrorCode {

    private OfficeErrorCode() {}

    // Error codes
    public static final String OFFICE_DOCUMENT_NOT_FOUND = "OFFICE_DOCUMENT_NOT_FOUND";
    public static final String OFFICE_TITLE_REQUIRED = "OFFICE_TITLE_REQUIRED";
    public static final String OFFICE_FILENAME_REQUIRED = "OFFICE_FILENAME_REQUIRED";
    public static final String OFFICE_UNSUPPORTED_EXTENSION = "OFFICE_UNSUPPORTED_EXTENSION";
    public static final String OFFICE_DOC_EXTENSION_MISMATCH = "OFFICE_DOC_EXTENSION_MISMATCH";
    public static final String OFFICE_DOC_TYPE_INVALID = "OFFICE_DOC_TYPE_INVALID";
    public static final String OFFICE_STATUS_INVALID = "OFFICE_STATUS_INVALID";
    public static final String OFFICE_FIELD_TOO_LONG = "OFFICE_FIELD_TOO_LONG";
    public static final String OFFICE_FORBIDDEN = "OFFICE_FORBIDDEN";
    public static final String OFFICE_VERSION_CONFLICT = "OFFICE_VERSION_CONFLICT";
    public static final String OFFICE_VERSION_INVALID = "OFFICE_VERSION_INVALID";
    public static final String OFFICE_FILE_REQUIRED = "OFFICE_FILE_REQUIRED";
    public static final String OFFICE_FILE_TOO_LARGE = "OFFICE_FILE_TOO_LARGE";
    public static final String OFFICE_INVALID_MAGIC_BYTES = "OFFICE_INVALID_MAGIC_BYTES";
    public static final String OFFICE_PDF_PASSWORD_REQUIRED = "OFFICE_PDF_PASSWORD_REQUIRED";
    public static final String OFFICE_PDF_INVALID_PASSWORD = "OFFICE_PDF_INVALID_PASSWORD";
    public static final String OFFICE_PDF_DECRYPT_FAILED = "OFFICE_PDF_DECRYPT_FAILED";
    public static final String OFFICE_MACRO_FILE_UNSUPPORTED = "OFFICE_MACRO_FILE_UNSUPPORTED";
    public static final String OFFICE_SUBJECT_TYPE_INVALID = "OFFICE_SUBJECT_TYPE_INVALID";
    public static final String OFFICE_SUBJECT_ID_REQUIRED = "OFFICE_SUBJECT_ID_REQUIRED";
    public static final String OFFICE_PERMISSION_INVALID = "OFFICE_PERMISSION_INVALID";
    public static final String OFFICE_PERMISSION_DUPLICATE = "OFFICE_PERMISSION_DUPLICATE";
    public static final String OFFICE_OWNER_SHARE_REDUNDANT = "OFFICE_OWNER_SHARE_REDUNDANT";
    public static final String OFFICE_BLOB_NOT_FOUND = "OFFICE_BLOB_NOT_FOUND";
    public static final String OFFICE_BLOB_WRITE_FAILED = "OFFICE_BLOB_WRITE_FAILED";
    public static final String OFFICE_BLOB_READ_FAILED = "OFFICE_BLOB_READ_FAILED";
    public static final String OFFICE_BLOB_UNSAFE_PATH = "OFFICE_BLOB_UNSAFE_PATH";
    public static final String OFFICE_BLOB_STORAGE_FAILED = "OFFICE_BLOB_STORAGE_FAILED";

    // Success codes
    public static final String OFFICE_DOCUMENTS_FETCH_SUCCESS = "OFFICE_DOCUMENTS_FETCH_SUCCESS";
    public static final String OFFICE_DOCUMENT_FETCH_SUCCESS = "OFFICE_DOCUMENT_FETCH_SUCCESS";
    public static final String OFFICE_DOCUMENT_CREATED = "OFFICE_DOCUMENT_CREATED";
    public static final String OFFICE_DOCUMENT_SAVED = "OFFICE_DOCUMENT_SAVED";
    public static final String OFFICE_DOCUMENT_DELETED = "OFFICE_DOCUMENT_DELETED";
    public static final String OFFICE_DOCUMENT_VERSIONS_FETCH_SUCCESS = "OFFICE_DOCUMENT_VERSIONS_FETCH_SUCCESS";
    public static final String OFFICE_DOCUMENT_PERMISSIONS_FETCH_SUCCESS = "OFFICE_DOCUMENT_PERMISSIONS_FETCH_SUCCESS";
    public static final String OFFICE_DOCUMENT_SHARED = "OFFICE_DOCUMENT_SHARED";
    public static final String OFFICE_PERMISSION_REVOKED = "OFFICE_PERMISSION_REVOKED";
}
