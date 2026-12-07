# Thiết Kế API — `ErrorCode` Enum và 4 Khuôn Mẫu Response

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-API-S19-001 / Design (API) / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Implementation Baseline (Self-reviewed) / 1.0 / 2026-12-06 |
| Owner / reviewer | `sdlc-architect` / Reviewer kỹ thuật + plugin owner chưa review; phụ thuộc `CONF-S19-001` |
| Đầu vào | [ADR-S19-003](../../05_solutions/05_ADR-S19-003_error_code_enum.md); [CONF-S19-001](../../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) AC-S19-22; [api_standards.md](../../../../../.agents/rules/api_standards.md); baseline `e6be3e9d` |
| Đọc trước / đọc tiếp | [ADR-S19-003](../../05_solutions/05_ADR-S19-003_error_code_enum.md) / [DES-ARCH-S19-001](../architecture/01_DES-ARCH-S19-001_tranche_1_runtime_and_dataflow.md) · [DES-UI-S19-001](../ui/01_DES-UI-S19-001_shared_list_state_route_change.md) |

> [!IMPORTANT]
> **Lịch sử 0.1 — Draft (Provisional), không phải Design ready.** `CONF-S19-001` chưa được ký; AC-22 chưa được xác nhận. Tài liệu không dùng để mở code. Ví dụ JSON là contract mẫu, không phải response đã chạy.

> Implementation baseline: [IMP-S19-001](../../05_solutions/07_IMPLEMENTATION_BASELINE-S19-001.md)
> Bản 1.0 chuyển theo owner direction 2026-12-06; các mục "điều kiện chuyển Accepted"/"gate" bên dưới giữ làm lịch sử 0.1; reviewer độc lập vẫn Pending.

## 1. Mục đích và phạm vi

Chốt contract cho:

1. Enum `ErrorCode` Java ở Core và plugin-sdk;
2. Cách serialize `code` và tương thích `ApiException`/`ApiResponse`;
3. 4 khuôn mẫu response bắt buộc;
4. Enum TypeScript parity và test build;
5. HTTP status, validation, unknown code, migration/deprecation.

Ngoài phạm vi: đổi đường dẫn API, đổi tên code hiện có, thêm endpoint mới.

## 2. Enum Java

### 2.1. Định nghĩa

```java
package com.vn9melody.openerp.core.api;

import com.fasterxml.jackson.annotation.JsonValue;

public enum ErrorCode {
    // Auth success
    AUTH_REGISTER_SUCCESS,
    AUTH_LOGIN_SUCCESS,
    AUTH_LOGOUT_SUCCESS,
    AUTH_TOKEN_REFRESH_SUCCESS,
    // Account
    ACCOUNT_PROFILE_FETCH_SUCCESS,
    ACCOUNT_PASSWORD_CHANGE_SUCCESS,
    // Validation & system
    VALIDATION_FAILED,
    VALIDATION_REQUIRED,
    VALIDATION_MIN,
    VALIDATION_MAX,
    VALIDATION_PATTERN,
    BAD_REQUEST,
    UNAUTHORIZED,
    FORBIDDEN,
    NOT_FOUND,
    INTERNAL_SERVER_ERROR,
    // Tenant
    TENANT_NOT_FOUND,
    TENANT_LOCKED,
    TENANT_SUSPENDED,
    TENANT_CONTEXT_REQUIRED,   // Đề xuất bổ sung
    TENANT_CONTEXT_INVALID,    // Đề xuất bổ sung
    // Plugin route (Đề xuất)
    PLUGIN_ROUTE_PAYLOAD_INVALID,
    PLUGIN_ROUTE_PAYLOAD_UNSUPPORTED,
    PLUGIN_ROUTE_PLUGIN_MISMATCH,
    PLUGIN_ROUTE_PATH_FORBIDDEN
    // Các hằng còn lại giữ nguyên tên theo ErrorCode hiện hữu.
    ;

    @JsonValue
    public String code() {
        return name();
    }

    public static ErrorCode fromCode(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return valueOf(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
```

| Quy tắc | Nội dung |
| :--- | :--- |
| Tên hằng | `UPPER_SNAKE_CASE`, bắt đầu bằng chữ cái, chỉ `[A-Z0-9_]` |
| Giá trị wire | `name()` — không khai báo chuỗi riêng để tránh lệch |
| Serialize | `@JsonValue` trên `code()`; Jackson trả chuỗi, không object |
| Deserialize | Không cần cho response; nếu cần dùng `fromCode` |
| Success + error | Chung một enum như hiện trạng; `success` quyết định ngữ nghĩa |
| Phạm vi | Code Core-owned + code dùng chung trong SDK; code plugin-defined giữ String |

### 2.2. `ApiException` tương thích

```java
public class ApiException extends RuntimeException {
    private final int statusCode;
    private final String code;

    public ApiException(int status, ErrorCode code, String message) {
        this(status, code.name(), message);
    }

    public ApiException(int status, ErrorCode code, String message, Map<String, Object> params) {
        this(status, code.name(), message, params);
    }

    // Giữ cho plugin-defined code (PluginErrorCode, CatalogErrorCode, ...).
    public ApiException(int status, String code, String message) {
        super(message);
        this.statusCode = status;
        this.code = code;
    }
}
```

- Overload enum **không** thay đổi payload; chỉ là kiểu an toàn cho call site.
- Overload `String` **giữ nguyên** cho `PluginErrorCode`, `PluginDataException.Code`, `CatalogErrorCode` và code riêng của từng plugin.
- Code review/test chặn literal Core-owned trong `ApiException`/`ApiResponse` (ví dụ `"AUTH_LOGIN_SUCCESS"`).

### 2.3. `ApiResponse`

```java
public static <T> ApiResponse<T> success(ErrorCode code, String message, T data);
public static <T> ApiResponse<T> success(ErrorCode code, String message, Map<String, Object> params, T data);
public static <T> ApiResponse<PagedData<T>> successPaged(ErrorCode code, String message,
        List<T> items, int page, int size, long totalItems);
public static <T> ApiResponse<ListData<T>> successList(ErrorCode code, String message, List<T> items);
```

- Giữ overload `String` cho plugin-defined code.
- `message` tiếng Anh kỹ thuật; không dùng làm nguồn hiển thị.
- `params` mặc định `{}`.

### 2.4. Unknown code

| Tình huống | Backend | Frontend |
| :--- | :--- | :--- |
| Code không có trong enum Core | Không xảy ra với code Core; nếu có, log WARN và trả nguyên chuỗi | Fallback `COMMON_ERROR_UNKNOWN` |
| Code do plugin định nghĩa | Trả nguyên chuỗi; log DEBUG | Tra i18n; thiếu key → fallback |
| Code không tồn tại trong enum TS | Không ảnh hưởng backend | Fallback, không `console.error` |

## 3. Bốn khuôn mẫu response

Nguồn chuẩn: [api_standards.md](../../../../../.agents/rules/api_standards.md) mục 2. Tuyệt đối không sáng tác biến thể.

### 3.1. Single resource

```json
{
  "success": true,
  "code": "ACCOUNT_PROFILE_FETCH_SUCCESS",
  "message": "Profile retrieved successfully.",
  "params": {},
  "data": {
    "user_id": "b2c9a101-0000-4000-a000-000000000001",
    "full_name": "Nguyen Van A",
    "status": "ACTIVE"
  }
}
```

- Áp dụng: chi tiết, tạo, cập nhật, thao tác trạng thái.
- `data: null` cho thao tác không có dữ liệu (logout, đổi mật khẩu).

### 3.2. Paginated list

```json
{
  "success": true,
  "code": "CORE_SAMPLE_RECORD_LIST_SUCCESS",
  "message": "Records retrieved successfully.",
  "params": {},
  "data": {
    "items": [
      {
        "id": "0f6b7c1e-0000-4000-a000-000000000001",
        "code": "REC-001",
        "status": "ACTIVE"
      }
    ],
    "page": 0,
    "size": 20,
    "total_items": 142,
    "total_pages": 8
  }
}
```

- Bắt buộc đúng tên `items`, `page`, `size`, `total_items`, `total_pages`.
- `page` 0-based; URL List State dùng 1-based (xem DES-UI mục 2.2).
- Cấm `content`, `records`, `total_elements`, `total`.

### 3.3. Non-paginated list

```json
{
  "success": true,
  "code": "ACCOUNT_SESSIONS_FETCH_SUCCESS",
  "message": "Sessions retrieved successfully.",
  "params": {},
  "data": {
    "items": [
      {
        "session_id": "s-001",
        "status": "ACTIVE"
      }
    ]
  }
}
```

- Danh sách luôn bọc trong `data.items`; không trả mảng trần.

### 3.4. Error

```json
{
  "success": false,
  "code": "TENANT_LOCKED",
  "message": "Tenant is locked.",
  "params": {
    "tenant_id": "e5b30000-0000-4000-a000-000000000001"
  },
  "errors": [
    {
      "field": "tenant_id",
      "code": "VALIDATION_REQUIRED",
      "params": {}
    }
  ],
  "timestamp": "2026-12-06T10:30:00Z"
}
```

- `success: false`; `code` tổng quát; `params` nội suy; `errors[]` gồm `field`/`code`/`params`.
- `field` có thể `null` cho lỗi nghiệp vụ chung.
- **Cấm** message tiếng Việt trong envelope hoặc `errors[]`.
- `timestamp` ISO-8601 UTC.

### 3.5. Bảng kiểm nhanh

| Khuôn mẫu | Trường bắt buộc | Cấm |
| :--- | :--- | :--- |
| Single | `success`, `code`, `message`, `params`, `data` | `data` là mảng trần; thiếu `code` |
| Paginated | `data.items`, `data.page`, `data.size`, `data.total_items`, `data.total_pages` | `content`, `records`, `total_elements` |
| List | `data.items` | `data` là mảng trần |
| Error | `success=false`, `code`, `params`, `errors[]`, `timestamp` | Text tiếng Việt trong `errors`; thiếu `field`/`code` |

## 4. Enum TypeScript parity

### 4.1. Định nghĩa

```ts
// src/frontend/shared/enums/error-code.enum.ts
export enum ErrorCode {
  AUTH_LOGIN_SUCCESS = 'AUTH_LOGIN_SUCCESS',
  ACCOUNT_PROFILE_FETCH_SUCCESS = 'ACCOUNT_PROFILE_FETCH_SUCCESS',
  VALIDATION_FAILED = 'VALIDATION_FAILED',
  VALIDATION_REQUIRED = 'VALIDATION_REQUIRED',
  FORBIDDEN = 'FORBIDDEN',
  TENANT_LOCKED = 'TENANT_LOCKED',
  TENANT_CONTEXT_REQUIRED = 'TENANT_CONTEXT_REQUIRED',
  TENANT_CONTEXT_INVALID = 'TENANT_CONTEXT_INVALID',
  PLUGIN_ROUTE_PAYLOAD_INVALID = 'PLUGIN_ROUTE_PAYLOAD_INVALID',
  PLUGIN_ROUTE_PAYLOAD_UNSUPPORTED = 'PLUGIN_ROUTE_PAYLOAD_UNSUPPORTED',
  PLUGIN_ROUTE_PLUGIN_MISMATCH = 'PLUGIN_ROUTE_PLUGIN_MISMATCH',
  PLUGIN_ROUTE_PATH_FORBIDDEN = 'PLUGIN_ROUTE_PATH_FORBIDDEN',
  // Các hằng còn lại giữ nguyên tên theo enum Java.
}
```

- Export qua `src/frontend/shared/enums/index.ts` và `@shared/enums` (theo tiền lệ `ResponseKey`).
- Tên hằng và giá trị trùng enum Java; không dùng enum variant riêng cho từng component.
- Không thêm code chỉ có ở frontend (fallback là key i18n, không phải `ErrorCode`).

### 4.2. Build/test parity

| Kiểm tra | Công cụ | Kết quả |
| :--- | :--- | :--- |
| Java Core ↔ Java SDK | `tools/scripts/check-error-code-parity.mjs` parse 2 file | Exit ≠ 0 khi lệch ngoài allowlist |
| Java Core ↔ TS | Cùng script parse `error-code.enum.ts` | Exit ≠ 0 khi lệch |
| Hằng hợp lệ | JUnit từng module: regex + không trùng + `fromCode(name())` | Fail build |
| Contract response | JUnit serialize 4 khuôn mẫu | Fail build |

- Allowlist ngoại lệ đặt trong `tools/scripts/error-code-parity.allowlist.json` kèm lý do; không hardcode trong script.
- Script chạy trong CI và có thể chạy local `npm run check:error-codes`.
- Không sinh code tự động trong Tranche 1.

## 5. HTTP status, validation

### 5.1. Mapping đề xuất

| HTTP | Nhóm code | Ví dụ |
| :--- | :--- | :--- |
| 200 | Success | `ACCOUNT_PROFILE_FETCH_SUCCESS`, `CORE_SAMPLE_RECORD_LIST_SUCCESS` |
| 201 | Tạo mới | `CORE_SAMPLE_RECORD_CREATED` |
| 400 | Request sai/validation | `VALIDATION_FAILED`, `VALIDATION_REQUIRED`, `BAD_REQUEST` |
| 401 | Chưa xác thực | `UNAUTHORIZED` |
| 403 | Không có quyền/tenant bị khóa | `FORBIDDEN`, `TENANT_LOCKED`, `IAM_PERMISSION_DENIED_*` |
| 404 | Không tìm thấy | `NOT_FOUND`, `TENANT_NOT_FOUND` |
| 409 | Xung đột trạng thái | Code nghiệp vụ hiện có (giữ nguyên) |
| 429 | Rate limit | Code hiện có |
| 500 | Lỗi hệ thống | `INTERNAL_SERVER_ERROR` |
| 503 | Phụ thuộc không sẵn sàng | Code hiện có/đề xuất |

- Tranche 1 **không** gắn status vào enum; status vẫn do nơi ném quyết định (tránh đổi hành vi).
- Test đảm bảo mọi error response có `success=false`, `code`, `errors[]`, `timestamp`.

### 5.2. Validation

- `ValidationExceptionMapper` map lỗi Bean Validation thành `errors[]`:
  - `field` = tên trường;
  - `code` = `VALIDATION_REQUIRED`/`VALIDATION_MIN`/`VALIDATION_MAX`/`VALIDATION_PATTERN`/`VALIDATION_SIZE`/`VALIDATION_INVALID`;
  - `params` = `{ "min": 8 }` cho `VALIDATION_MIN`, `{ "max": 255 }` cho `VALIDATION_MAX`; không đưa pattern thô vào envelope.
- Không đưa message mặc định của thư viện (có thể tiếng Anh) vào `errors`; chỉ `code` + `params`.
- `VALIDATION_MALFORMED_JSON` cho JSON hỏng.

### 5.3. `ResponseKey`

- Key payload dùng `ResponseKey` enum; không string literal.
- Response DTO là class/record định kiểu mạnh; cấm `Map<String, Object>` cho dữ liệu nghiệp vụ.
- `@JsonProperty` snake_case đồng bộ `ResponseKey`.

## 6. Plugin compatibility

| Đối tượng | Ảnh hưởng | Cách xử lý |
| :--- | :--- | :--- |
| Plugin dùng SDK cũ | Runtime vẫn nhận chuỗi code | Không phá; chỉ cần build lại khi nâng SDK |
| Plugin dùng `ErrorCode.X` của SDK | Enum overload giữ compile | Thêm overload trước khi đổi kiểu |
| Plugin dùng code riêng (`CatalogErrorCode`) | Vẫn String | Giữ overload String; không ép vào enum Core |
| Gateway/proxy trả lỗi | Chuỗi `UPPER_SNAKE_CASE` | Frontend fallback nếu chưa có key |
| Frontend cũ | Tra i18n theo chuỗi | Không đổi payload; hành vi giữ nguyên |

- SDK và Core có enum riêng; parity kiểm bằng script. Chênh lệch 2 hằng hiện tại phải xử lý ở REFACTOR-1 (bổ sung hoặc allowlist có lý do).
- Không đổi tên code hiện có; nếu buộc phải đổi, thêm alias trong giai đoạn chuyển tiếp và ghi lịch sử.

## 7. Test cases

| ID | Kịch bản | Kỳ vọng |
| :--- | :--- | :--- |
| E01 | Serialize `ErrorCode.AUTH_LOGIN_SUCCESS` | `"AUTH_LOGIN_SUCCESS"` |
| E02 | Single response | Đúng 5 trường; `data` object |
| E03 | Paginated response | Đúng `items/page/size/total_items/total_pages` |
| E04 | Non-paginated list | `data.items` là mảng |
| E05 | Error response | `success=false`, `errors[]` đúng, `timestamp` ISO |
| E06 | Validation nhiều field | Mỗi lỗi có `field`/`code`/`params`; không tiếng Việt |
| E07 | Code lạ trên frontend | Fallback i18n, không `console.error` |
| E08 | Java–SDK–TS parity | Script pass; sửa lệch → fail |
| E09 | Enum naming | Regex + không trùng |
| E10 | Status mapping | 4xx/5xx đúng nhóm; `success=false` |

## 8. Migration và deprecation

| Bước | Hành động | Rollback |
| :--- | :--- | :--- |
| 1 | Đổi `ErrorCode` class → enum, giữ nguyên tên hằng | Revert file |
| 2 | Thêm overload enum cho `ApiException`/`ApiResponse` (Core + SDK) | Revert overload |
| 3 | Cập nhật call site Core sang enum (compiler hỗ trợ) | Revert từng file |
| 4 | Thêm enum TS + script parity + CI | Xóa script/enum |
| 5 | Xử lý chênh lệch 2 hằng Core/SDK | Allowlist tạm |
| 6 | Deprecate dần literal Core (không deprecate overload String cho plugin) | — |

- Không xóa overload `String` khi còn plugin-defined code.
- Deprecation ghi trong changelog/developer guide khi triển khai.

## 9. Truy vết AC

| AC | Mục thiết kế | Test |
| :--- | :--- | :--- |
| AC-S19-22 | Mục 2–6 | E01–E10 |

## 10. Điểm mở

| Mã | Điểm mở | Điều kiện chốt |
| :--- | :--- | :--- |
| O1 | Hai hằng lệch Core/SDK | REFACTOR-1 xác định và bổ sung/allowlist |
| O2 | Bộ code mới `TENANT_CONTEXT_*`, `PLUGIN_ROUTE_*` | Review cùng REFACTOR-1/ADR-004 |
| O3 | Có cần `ErrorCode` cho SDK thành enum ngay hay giữ String | Plugin owner xác nhận; đề xuất enum + overload |
| O4 | `defaultStatus()` trên enum | Không làm Tranche 1; xem xét sau |

## 11. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Khởi tạo thiết kế API: enum, overload tương thích, 4 khuôn mẫu, TS parity, status/validation, test | `sdlc-architect` soạn từ ADR-003/api_standards; chưa review độc lập; gate Pending |
| 1.0 | 2026-12-06 | Chuyển sang Implementation Baseline (Self-reviewed) theo owner direction 2026-12-06; tham chiếu IMP-S19-001; reviewer độc lập/QA vẫn Pending | `sdlc-architect` self-review; không phải chữ ký khách hàng |
