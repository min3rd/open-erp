package com.vn9melody.openerp.modules.plugin.db.api;

import com.vn9melody.openerp.core.api.ApiErrorResponse;
import com.vn9melody.openerp.core.api.ApiFieldError;
import com.vn9melody.openerp.core.api.ApiResponse;
import com.vn9melody.openerp.core.api.ListData;
import com.vn9melody.openerp.core.api.PagedData;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Builders for the four canonical API response archetypes required by
 * {@code api_standards.md}. Plugin database endpoints must use these helpers
 * instead of assembling envelopes ad hoc, and must pass English technical
 * messages only; user-facing text is resolved by the frontend from
 * {@code code}/{@code params}.
 */
public final class PluginDbApiTemplates {

    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z][A-Z0-9_]*$");

    private PluginDbApiTemplates() {}

    /** Archetype 1: single resource ({@code success/code/message/params/data}). */
    public static <T> ApiResponse<T> single(String code, String message, T data) {
        return single(code, message, Map.of(), data);
    }

    /** Archetype 1: single resource ({@code success/code/message/params/data}). */
    public static <T> ApiResponse<T> single(String code, String message, Map<String, Object> params, T data) {
        return ApiResponse.success(requireCode(code), requireMessage(message), requireParams(params), data);
    }

    /** Archetype 2: paginated list ({@code items/page/size/total_items/total_pages}). */
    public static <T> ApiResponse<PagedData<T>> paged(String code, String message, List<T> items,
                                                      int page, int size, long totalItems) {
        if (page < 0) {
            throw new IllegalArgumentException("page must be >= 0");
        }
        if (size <= 0) {
            throw new IllegalArgumentException("size must be > 0");
        }
        if (totalItems < 0) {
            throw new IllegalArgumentException("totalItems must be >= 0");
        }
        return ApiResponse.successPaged(requireCode(code), requireMessage(message),
                items != null ? items : List.of(), page, size, totalItems);
    }

    /** Archetype 3: non-paginated list wrapped in {@code data.items}. */
    public static <T> ApiResponse<ListData<T>> list(String code, String message, List<T> items) {
        return ApiResponse.successList(requireCode(code), requireMessage(message),
                items != null ? items : List.of());
    }

    /** Archetype 4: normalized error ({@code success=false/errors[]/timestamp}). */
    public static ApiErrorResponse error(String code, String message, Map<String, Object> params,
                                         List<ApiFieldError> errors) {
        return new ApiErrorResponse(requireCode(code), requireMessage(message),
                requireParams(params), errors != null ? errors : List.of());
    }

    /** Archetype 4: normalized error with one or more field details. */
    public static ApiErrorResponse error(String code, String message, Map<String, Object> params,
                                         ApiFieldError... errors) {
        return error(code, message, params, errors != null ? List.of(errors) : List.of());
    }

    /** Detail entry for {@code errors[]}; {@code field} may be null for business errors. */
    public static ApiFieldError fieldError(String field, String code, Map<String, Object> params) {
        return new ApiFieldError(field, requireCode(code), requireParams(params));
    }

    private static String requireCode(String code) {
        if (code == null || !CODE_PATTERN.matcher(code).matches()) {
            throw new IllegalArgumentException("code must be UPPER_SNAKE_CASE");
        }
        return code;
    }

    private static String requireMessage(String message) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("message must not be blank");
        }
        return message;
    }

    private static Map<String, Object> requireParams(Map<String, Object> params) {
        return params != null ? params : Map.of();
    }
}
