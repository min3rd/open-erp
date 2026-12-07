# ADR-S19-003 — `ErrorCode` từ Hằng String sang Enum

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S19-003 / Architecture Decision Record / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Accepted (Self-reviewed, owner-directed) / 1.0 / 2026-12-06 |
| Owner / reviewer | `sdlc-architect` / Reviewer kỹ thuật + plugin owner chưa xác nhận |
| Đầu vào | [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md) mục 2.6; [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md) US-S19-06/BR-S19-15; [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) AC-S19-22; baseline `e6be3e9d` |
| Đọc trước / đọc tiếp | [SOL-S19-001](./01_SOL-S19-001_platform_hardening_solution.md) / [DES-API-S19-001](../06_designs/api/01_DES-API-S19-001_error_code_enum_contract.md) |

> [!IMPORTANT]
> **Lịch sử 0.1 — Proposed, không phải quyết định đã duyệt.** Chờ `CONF-S19-001` được ký và reviewer kỹ thuật chấp thuận. Nội dung là **Đề xuất**; phần **Chưa kiểm chứng** được đánh dấu rõ.

> Implementation baseline: [IMP-S19-001](./07_IMPLEMENTATION_BASELINE-S19-001.md)
> Bản 1.0 chuyển theo owner direction 2026-12-06; các mục "điều kiện chuyển Accepted"/"gate" bên dưới giữ làm lịch sử 0.1; reviewer độc lập vẫn Pending.

## 1. Bối cảnh

### 1.1. Hiện trạng

`ErrorCode` tồn tại **hai bản** dưới dạng class hằng `public static final String`:

| Vị trí | Số hằng | Đặc điểm |
| :--- | :--- | :--- |
| `src/backend/src/main/java/com/vn9melody/openerp/core/api/ErrorCode.java` | 93 | Dùng cho Core; gồm cả success và error code |
| `plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/api/ErrorCode.java` | 91 | Bản sao cho plugin; đã lệch 2 hằng so với Core |

Ngoài ra còn các lớp code riêng của plugin: `PluginErrorCode`, `PluginDataException.Code`, `CatalogErrorCode` và các lớp tương tự. `ApiException` nhận `String code`; `ApiResponse.success(String code, String message, T data)`.

### 1.2. Vấn đề

- Hai bản sao lệch nhau: frontend/plugin có thể hiển thị sai thông điệp hoặc thiếu key i18n.
- String literal không được compiler kiểm tra: gõ sai `AUTH_LOGIN_SUCESS` vẫn build được, chỉ lỗi khi chạy.
- Không có nguồn duy nhất để sinh/đối soát enum TypeScript.
- API contract yêu cầu `code` `UPPER_SNAKE_CASE` đúng 4 khuôn mẫu; string rời rạc khó chứng minh.

### 1.3. Ràng buộc

- **Quy định:** mọi response có `code` `UPPER_SNAKE_CASE`; 4 khuôn mẫu tại [api_standards](../../../../.agents/rules/api_standards.md); frontend tra i18n theo `code`, `message` chỉ là mô tả kỹ thuật tiếng Anh.
- **Quy định:** enum Java đồng bộ 1-1 enum TypeScript; dùng `ResponseKey` cho key payload.
- **Ràng buộc tương thích:** plugin đang chạy dùng SDK cũ; không được phá build/plugin ngay lập tức.
- **Ràng buộc:** code do plugin tự định nghĩa (`CatalogErrorCode`, `PluginErrorCode`) không thể nằm trong enum Core; cần cơ chế cho phép.

## 2. Quyết định

### 2.1. Enum Java là nguồn duy nhất cho code Core/SDK

```java
public enum ErrorCode {
    AUTH_LOGIN_SUCCESS,
    AUTH_INVALID_CREDENTIALS,
    ACCOUNT_PROFILE_FETCH_SUCCESS,
    VALIDATION_REQUIRED
    // Các hằng còn lại giữ nguyên tên theo ErrorCode hiện hữu.
    ;

    @JsonValue
    public String code() {
        return name();
    }

    /** Tra cứu code cũ/đến từ nguồn ngoài; trả null nếu không có. */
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

- Không khai báo chuỗi riêng cho từng hằng: `name()` chính là code, tránh lệch giữa tên và giá trị.
- `@JsonValue` bảo đảm Jackson serialize thành chuỗi `UPPER_SNAKE_CASE`, không thành object.
- Enum chứa **cả success và error code** như hiện trạng; không tách đôi để tránh đổi toàn bộ call site và i18n key.
- Core và SDK có enum riêng (hai module không phụ thuộc nhau), nhưng **tập code dùng chung phải trùng khớp**; chênh lệch phải nằm trong danh sách ngoại lệ có lý do.

### 2.2. Tương thích `ApiException`/`ApiResponse`

- Thêm overload nhận enum, **giữ** overload nhận `String` cho code do plugin định nghĩa:

```java
public ApiException(int status, ErrorCode code, String message) {
    this(status, code.name(), message);
}

public ApiException(int status, ErrorCode code, String message, Map<String, Object> params) {
    this(status, code.name(), message, params);
}

// Giữ cho plugin-defined code.
public ApiException(int status, String code, String message) {
    super(message);
    this.statusCode = status;
    this.code = code;
}
```

- `ApiResponse.success(ErrorCode, String, T)`, `successPaged(ErrorCode, String, List<T>, int, int, long)`, `successList(ErrorCode, String, List<T>)`; giữ overload `String`.
- Không dùng `String` cho code **Core-owned** nữa; Code review/test kiểm tra không còn `ApiException(400, "CORE_CODE", ...)` với literal Core.
- `ApiFieldError` nhận `ErrorCode` hoặc `String` (field error do validation có thể phát sinh từ thư viện); ưu tiên enum.

### 2.3. Enum TypeScript parity

```ts
export enum ErrorCode {
  AUTH_LOGIN_SUCCESS = 'AUTH_LOGIN_SUCCESS',
  AUTH_INVALID_CREDENTIALS = 'AUTH_INVALID_CREDENTIALS',
  // Các hằng còn lại giữ nguyên tên theo enum Java.
}
```

- Đặt tại `src/frontend/shared/enums/error-code.enum.ts`, export qua `@shared/enums` (theo tiền lệ `ResponseKey`).
- Frontend dùng enum để tra i18n/so sánh; nhận code lạ từ API vẫn phải fallback, không crash.
- Không tự sinh enum TS trong Tranche 1; dùng kiểm tra parity ở build/CI (Mục 2.4). Codegen là lựa chọn sau nếu enum tăng nhanh.

### 2.4. Build/test parity

| Kiểm tra | Cách làm | Nơi chạy |
| :--- | :--- | :--- |
| Java–Java (Core vs SDK) | Script Node parse hai file `ErrorCode.java`, so sánh tập hằng; chênh lệch phải nằm trong danh sách ngoại lệ có lý do | CI + local `npm run check:error-codes` |
| Java–TS | Cùng script so enum Java (Core) với `error-code.enum.ts` | CI + local |
| Hợp lệ từng enum | JUnit test: `name()` khớp regex `^[A-Z][A-Z0-9_]*$`, không trùng, `fromCode(name()) == value` | Mỗi module |
| Contract 4 khuôn mẫu | Test serialize `ApiResponse`/`ApiErrorResponse`, kiểm `success/code/message/params/data/errors/timestamp` | Backend test |

- Script đặt tại `tools/scripts/check-error-code-parity.mjs`; trả exit code khác 0 khi lệch.
- Ngoại lệ phải khai báo trong file cấu hình cạnh script (ví dụ `error-code-parity.allowlist.json`) kèm lý do; không hardcode trong script.
- Không dùng test phụ thuộc đường dẫn máy cá nhân; đường dẫn tính từ repo root.

### 2.5. Code do plugin định nghĩa

- `PluginErrorCode`, `PluginDataException.Code`, `CatalogErrorCode` và code riêng của từng plugin **tiếp tục là String** trong Tranche 1; vẫn phải `UPPER_SNAKE_CASE` và có i18n key.
- Lý do: code plugin không thuộc Core/SDK enum; ép vào enum sẽ tạo phụ thuộc ngược và phá build plugin.
- Giai đoạn sau (Tranche 2/3) có thể chuyển từng plugin sang enum riêng của plugin, có parity riêng.

### 2.6. Unknown code và fallback

- Backend: `ApiException` với code lạ vẫn trả nguyên chuỗi (không tự đổi thành `INTERNAL_SERVER_ERROR`); log mức WARN kèm `code` để phát hiện code chưa khai báo.
- Frontend: `ErrorCode.fromCode`/`translateError(code)` tra i18n; không có key → dùng `COMMON_ERROR_UNKNOWN`, không hiển thị chuỗi kỹ thuật.
- Test: gửi code không tồn tại trong enum TS → UI hiển thị fallback, không `console.error`.

## 3. Phương án đã cân nhắc

| Phương án | Mô tả | Ưu điểm | Nhược điểm | Kết luận |
| :--- | :--- | :--- | :--- | :--- |
| **A. Enum Java là nguồn, TS parity, overload tương thích** | Như Mục 2 | Compiler kiểm tra; một nguồn; migration theo bước | Phải sửa 2 enum + script parity; plugin-defined code vẫn String | **Chọn** |
| B. Giữ String | Không đổi | Không rủi ro | Tiếp tục lệch; không kiểm tra được; không đạt AC-22 | Loại |
| C. Sinh code tự động (annotation processor/codegen) | Sinh enum TS từ Java | Không lệch | Thêm toolchain/build step; chưa cần ở quy mô hiện tại | Để sau |
| D. Chỉ đổi frontend sang enum TS | Frontend có enum, backend giữ String | Ít sửa backend | Vẫn lệch nguồn; backend gõ sai không bị chặn | Loại |

## 4. Hệ quả

### 4.1. Migration 93 hằng

- Đổi class `ErrorCode` thành enum với đúng tên hằng hiện có; call site `ErrorCode.X` chuyển sang enum overload (không đổi tên).
- Loại bỏ dần literal Core trong `ApiException`/`ApiResponse`; test/review chặn literal mới.
- Chênh lệch 2 hằng Core/SDK phải được xử lý: bổ sung vào SDK hoặc ghi ngoại lệ có lý do (quyết định tại REFACTOR-1).

### 4.2. Plugin SDK và plugin cũ

- SDK đổi `ErrorCode` sang enum; thêm overload enum cho `ApiException`/`ApiResponse` để plugin dùng `ErrorCode.X` vẫn compile.
- Plugin dùng code riêng (`CatalogErrorCode`) vẫn dùng overload String; không phải sửa ngay.
- Plugin build bằng SDK cũ chạy với Core mới: API vẫn trả chuỗi, nên tương thích runtime; chỉ cần build lại khi nâng SDK.

### 4.3. Contract test

- Test 4 khuôn mẫu phải chạy cho cả success và error; kiểm `code` khớp enum, `errors[]` có `field/code/params`, không có tiếng Việt trong envelope.
- Test serialization: `ObjectMapper.writeValueAsString(ErrorCode.AUTH_LOGIN_SUCCESS)` trả `"AUTH_LOGIN_SUCCESS"`.
- Test parity chạy trong CI; fail build khi lệch.

### 4.4. Rủi ro

| Rủi ro | Giảm thiểu |
| :--- | :--- |
| Enum Java–TS lệch do sửa tay | Script parity + CI bắt buộc |
| Plugin build fail do đổi kiểu | Overload tương thích; migration theo bước; test plugin mẫu |
| Code plugin-defined bị ép vào enum Core | Giữ String cho plugin; ghi rõ phạm vi |
| i18n thiếu key mới | Test/QA kiểm key; fallback `COMMON_ERROR_UNKNOWN` |

## 5. Verification và truy vết AC

| AC | Kịch bản kiểm | Kỳ vọng |
| :--- | :--- | :--- |
| AC-S19-22 | Enum Java ở Core và SDK; enum TS parity; API trả 4 khuôn mẫu | Build fail khi lệch; response đúng khuôn mẫu; `code` `UPPER_SNAKE_CASE`; không còn hằng String làm `ErrorCode` Core |
| AC-S19-22 (serialization) | Serialize success/error | `code` là chuỗi, không phải object; `errors[]` đúng cấu trúc |
| AC-S19-22 (unknown) | API trả code lạ | Frontend fallback i18n, không crash/console.error |

## 6. Điều kiện chuyển Accepted

1. `CONF-S19-001` được ký; AC-22 được xác nhận.
2. Reviewer kỹ thuật và plugin owner chấp thuận hướng overload tương thích.
3. REFACTOR-1 xử lý xong chênh lệch 2 hằng Core/SDK và có script parity chạy trong CI.

## 7. Tham chiếu

- [api_standards.md](../../../../.agents/rules/api_standards.md) mục 1–4.
- [DES-API-S19-001](../06_designs/api/01_DES-API-S19-001_error_code_enum_contract.md).
- [BENCH-S19-001](../03_benchmarks/01_BENCH-S19-001_platform_hardening_benchmarks.md) (không có mục riêng cho enum; dùng chuẩn API nội bộ).

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Khởi tạo ADR Proposed: enum Java là nguồn, TS parity, overload tương thích, plugin-defined code giữ String | `sdlc-architect` soạn; chưa review độc lập; chưa Accepted |
| 1.0 | 2026-12-06 | Chuyển sang Accepted (Self-reviewed, owner-directed) theo owner direction 2026-12-06; tham chiếu IMP-S19-001; reviewer độc lập/QA vẫn Pending | `sdlc-architect` self-review; không phải chữ ký khách hàng |
