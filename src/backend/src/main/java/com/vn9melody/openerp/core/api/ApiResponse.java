package com.vn9melody.openerp.core.api;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ApiResponse<T> {
    private boolean success;
    private String code;
    private String message;
    private Map<String, Object> params;
    private T data;

    public ApiResponse() {
    }

    public ApiResponse(boolean success, String code, String message, Map<String, Object> params, T data) {
        this.success = success;
        this.code = code;
        this.message = message;
        this.params = params != null ? params : new HashMap<>();
        this.data = data;
    }

    public static <T> ApiResponse<T> success(ErrorCode code, String message, T data) {
        return success(code.name(), message, data);
    }

    public static <T> ApiResponse<T> success(ErrorCode code, String message, Map<String, Object> params, T data) {
        return success(code.name(), message, params, data);
    }

    public static <T> ApiResponse<PagedData<T>> successPaged(ErrorCode code, String message, List<T> items,
                                                             int page, int size, long totalItems) {
        return successPaged(code.name(), message, items, page, size, totalItems);
    }

    public static <T> ApiResponse<ListData<T>> successList(ErrorCode code, String message, List<T> items) {
        return successList(code.name(), message, items);
    }

    /**
     * Legacy overload for plugin-defined codes (kept until plugins move to
     * their own enums in a later tranche).
     */
    public static <T> ApiResponse<T> success(String code, String message, T data) {
        return new ApiResponse<>(true, code, message, new HashMap<>(), data);
    }

    public static <T> ApiResponse<T> success(String code, String message, Map<String, Object> params, T data) {
        return new ApiResponse<>(true, code, message, params, data);
    }

    public static <T> ApiResponse<PagedData<T>> successPaged(String code, String message, List<T> items,
                                                             int page, int size, long totalItems) {
        return new ApiResponse<>(true, code, message, new HashMap<>(), PagedData.of(items, page, size, totalItems));
    }

    public static <T> ApiResponse<ListData<T>> successList(String code, String message, List<T> items) {
        return new ApiResponse<>(true, code, message, new HashMap<>(), ListData.of(items));
    }

    public boolean isSuccess() {
        return success;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public Map<String, Object> getParams() {
        return params;
    }

    public T getData() {
        return data;
    }
}
