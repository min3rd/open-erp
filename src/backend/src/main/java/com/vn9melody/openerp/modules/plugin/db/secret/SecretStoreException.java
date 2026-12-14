package com.vn9melody.openerp.modules.plugin.db.secret;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.modules.plugin.api.PluginErrorCode;
import java.util.Map;

/**
 * Fail-closed secret-store failure mapped to HTTP 503
 * {@code PLUGIN_DB_SECRET_UNAVAILABLE} (DES-API-S21-001 section 4.3). Messages
 * must never contain a plaintext secret, ciphertext or key material.
 */
public class SecretStoreException extends ApiException {

    public SecretStoreException(String message) {
        super(503, PluginErrorCode.PLUGIN_DB_SECRET_UNAVAILABLE, message, Map.of());
    }

    public SecretStoreException(String message, Throwable cause) {
        this(message);
        initCause(cause);
    }
}
