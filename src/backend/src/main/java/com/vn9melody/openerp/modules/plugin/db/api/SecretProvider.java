package com.vn9melody.openerp.modules.plugin.db.api;

/** Secret store implementation family (ADR-S21-002 section 2.3). */
public enum SecretProvider {
    VAULT,
    ENCRYPTED_DATABASE
}
