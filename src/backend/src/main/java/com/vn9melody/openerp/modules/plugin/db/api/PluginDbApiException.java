package com.vn9melody.openerp.modules.plugin.db.api;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiFieldError;
import java.util.List;
import java.util.Map;

/**
 * Typed contract failure for plugin database endpoints. Carries a normalized
 * {@code PLUGIN_DB_*} code and parameter map; the global exception mapper turns
 * it into archetype 4 without ever embedding localized text.
 */
public class PluginDbApiException extends ApiException {

    public PluginDbApiException(int statusCode, String code, String message, Map<String, Object> params) {
        super(statusCode, code, message, params);
    }

    public PluginDbApiException(int statusCode, String code, String message, Map<String, Object> params,
                                List<ApiFieldError> errors) {
        super(statusCode, code, message, params, errors);
    }
}
