package com.vn9melody.openerp.core.api;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ApiErrorResponse {
    private boolean success = false;
    private String code;
    private String message;
    private Map<String, Object> params = new HashMap<>();
    private List<ApiFieldError> errors = new ArrayList<>();
    private Instant timestamp = Instant.now();

    public ApiErrorResponse() {
    }

    public ApiErrorResponse(ErrorCode code, String message) {
        this(code.name(), message);
    }

    public ApiErrorResponse(ErrorCode code, String message, Map<String, Object> params) {
        this(code.name(), message, params);
    }

    public ApiErrorResponse(ErrorCode code, String message, Map<String, Object> params, List<ApiFieldError> errors) {
        this(code.name(), message, params, errors);
    }

    public ApiErrorResponse(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public ApiErrorResponse(String code, String message, Map<String, Object> params) {
        this.code = code;
        this.message = message;
        if (params != null) {
            this.params = params;
        }
    }

    public ApiErrorResponse(String code, String message, Map<String, Object> params, List<ApiFieldError> errors) {
        this.code = code;
        this.message = message;
        if (params != null) {
            this.params = params;
        }
        if (errors != null) {
            this.errors = errors;
        }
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

    public List<ApiFieldError> getErrors() {
        return errors;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
