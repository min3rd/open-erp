package com.vn9melody.openerp.plugin.sdk.data;

/**
 * Restore command strategy decided by Core (M-06): drill restores into a
 * pre-provisioned empty schema without {@code --clean}; production restores in
 * place with {@code --clean --if-exists --single-transaction --exit-on-error},
 * both scoped by {@code --schema} and {@code --role=<schema>_owner}.
 */
public enum PluginDbRestoreStrategy {
    RESTORE_IN_PLACE,
    DRILL_EMPTY_SCHEMA
}
