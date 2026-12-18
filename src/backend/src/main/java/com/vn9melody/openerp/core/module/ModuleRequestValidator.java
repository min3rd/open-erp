package com.vn9melody.openerp.core.module;

import com.vn9melody.openerp.core.api.ApiException;
import com.vn9melody.openerp.core.api.ApiFieldError;
import com.vn9melody.openerp.core.api.ErrorCode;
import com.vn9melody.openerp.core.enums.ResponseKey;
import com.vn9melody.openerp.core.module.dto.UpdateModuleStatusRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Shared body validation for the tenant/platform module toggle PUTs (DES-API-S22-001 §5.2). */
public final class ModuleRequestValidator {

    static final String STATUS_FIELD = ResponseKey.STATUS.getKey();
    static final String EXPECTED_VERSION_FIELD = ResponseKey.EXPECTED_VERSION.getKey();
    private static final List<String> ALLOWED_STATUSES = List.of(
            TenantModuleStatus.ACTIVE.name(), TenantModuleStatus.INACTIVE.name());

    private ModuleRequestValidator() {
    }

    public static TenantModuleStatus validateStatus(UpdateModuleStatusRequest request) {
        List<ApiFieldError> errors = new ArrayList<>();
        TenantModuleStatus parsed = null;
        String rawStatus = request != null ? request.status() : null;
        if (rawStatus == null || rawStatus.isBlank()) {
            errors.add(new ApiFieldError(STATUS_FIELD, ErrorCode.VALIDATION_REQUIRED, new HashMap<>()));
        } else {
            parsed = TenantModuleStatus.fromString(rawStatus);
            if (parsed == null) {
                Map<String, Object> params = new LinkedHashMap<>();
                params.put(ResponseKey.ALLOWED.getKey(), ALLOWED_STATUSES);
                errors.add(new ApiFieldError(STATUS_FIELD, ErrorCode.VALIDATION_INVALID_ENUM, params));
            }
        }
        Integer expectedVersion = request != null ? request.expectedVersion() : null;
        if (expectedVersion != null && expectedVersion < 0) {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put(ResponseKey.MIN.getKey(), 0);
            errors.add(new ApiFieldError(EXPECTED_VERSION_FIELD, ErrorCode.VALIDATION_MIN, params));
        }
        if (!errors.isEmpty()) {
            throw new ApiException(400, ErrorCode.VALIDATION_FAILED, "Validation failed",
                    Map.of(), errors);
        }
        return parsed;
    }
}
