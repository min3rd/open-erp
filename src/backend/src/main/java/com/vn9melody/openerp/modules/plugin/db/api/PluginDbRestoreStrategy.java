package com.vn9melody.openerp.modules.plugin.db.api;

/**
 * Restore command strategy decided by Core (M-06): drill restores into a
 * pre-provisioned empty schema without {@code --clean}; production restores in
 * place with {@code --clean --if-exists}, both scoped by {@code --schema}.
 */
public enum PluginDbRestoreStrategy {
    RESTORE_IN_PLACE,
    DRILL_EMPTY_SCHEMA
}
