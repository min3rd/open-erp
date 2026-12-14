package com.vn9melody.openerp.plugin.sdk.data;

/** Backup artifact storage provider (DES-DB-S21-001 section 3.4.1). */
public enum PluginDbStorageProvider {
    S3,
    MINIO,
    FILESYSTEM
}
