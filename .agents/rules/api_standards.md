# Quy Chuẩn Thiết Kế API Contract & Đa Ngôn Ngữ Code-Driven

Tài liệu này quy định **chuẩn mực bất biến bắt buộc** cho toàn bộ API trong dự án Open-ERP, áp dụng cho cả tài liệu thiết kế (`06_designs/api/`), mã nguồn Backend Quarkus Java và mã nguồn Frontend Angular/Ionic.

---

## 1. Triết Lý Code-Driven i18n
- **Cấm hardcode message văn bản địa phương trong API response**:
  Backend không bao giờ trả về thông điệp tiếng Việt tĩnh để làm nguồn hiển thị duy nhất cho người dùng.
- **Mã hóa kết quả bằng thuộc tính `code` chuẩn hóa**:
  Mọi response bắt buộc có trường `code` viết theo định dạng hằng số `UPPER_SNAKE_CASE` (ví dụ: `AUTH_LOGIN_SUCCESS`, `AUTH_EMAIL_ALREADY_EXISTS`, `ORGANIZATION_BRANCH_CREATED_SUCCESS`).
- **Nội suy tham số linh hoạt (`params`)**:
  Backend trả về các tham số động qua object `params` (ví dụ: `{"field": "email", "retry_after": 900}`).
- **Frontend làm chủ hiển thị**:
  Frontend tự tra cứu từ điển `i18n/{lang}.json` theo `code` và nội suy `params`. Thuộc tính `message` của response chỉ mang tính chất mô tả kỹ thuật / server log bằng tiếng Anh.

---

## 2. Bốn Khuôn Mẫu Phản Hồi Chuẩn Bắt Buộc (The 4 Standard Response Archetypes)

Mọi API trong toàn bộ hệ thống bắt buộc phải thuộc về đúng 1 trong 4 khuôn mẫu sau, **tuyệt đối không được sáng tác thêm bất kỳ biến thể hay cấu trúc ad-hoc nào**:

### 2.1. Khuôn Mẫu 1: Dữ Liệu Đơn Lẻ (Single Resource Response)
Áp dụng cho: Lấy chi tiết 1 bản ghi, Tạo mới 1 bản ghi, Cập nhật 1 bản ghi, Thao tác trạng thái.
```json
{
  "success": true,
  "code": "AUTH_LOGIN_SUCCESS",
  "message": "Authenticated successfully.",
  "params": {},
  "data": {
    "user_id": "b2c9a101-0000-4000-a000-000000000001",
    "status": "ACTIVE"
  }
}
```
*Quy chuẩn*:
- `success`: Bắt buộc `true` đối với HTTP 2xx.
- `code`: Mã kết quả `UPPER_SNAKE_CASE`.
- `message`: Chuỗi tiếng Anh mô tả ngắn (kỹ thuật/log).
- `params`: Object chứa tham số động (nếu không có thì trả về `{}`).
- `data`: Object cụ thể của bản ghi/kết quả. Khi thao tác không có dữ liệu trả về (ví dụ logout, đổi mật khẩu), `data: null`.

### 2.2. Khuôn Mẫu 2: Danh Sách Phân Trang (Standard Paginated List Response)
Áp dụng cho: **100% API truy vấn danh sách có phân trang** (tìm kiếm, bảng dữ liệu, lịch sử, audit log).
```json
{
  "success": true,
  "code": "PLATFORM_TENANT_LIST_SUCCESS",
  "message": "Tenant list retrieved successfully.",
  "params": {},
  "data": {
    "items": [
      {
        "tenant_id": "e5b30000-0000-4000-a000-000000000001",
        "slug": "acme-corp",
        "name": "Tập Đoàn Acme"
      }
    ],
    "page": 0,
    "size": 20,
    "total_items": 142,
    "total_pages": 8
  }
}
```
*Ràng buộc danh tính các trường phân trang*:
- **`items`**: Mảng chứa các bản ghi trang hiện tại. **Nghiêm cấm** dùng `content`, `data`, `records`, `list`.
- **`page`**: Chỉ số trang hiện tại (bắt đầu từ 0 - 0-indexed integer).
- **`size`**: Kích thước số lượng bản ghi trên một trang (integer).
- **`total_items`**: Tổng số lượng bản ghi toàn bộ (integer). **Nghiêm cấm** dùng `total_elements`, `totalCount`, `total`.
- **`total_pages`**: Tổng số trang (integer).

### 2.3. Khuôn Mẫu 3: Danh Sách Không Phân Trang (Standard Non-Paginated List Response)
Áp dụng cho: Các danh mục cấu hình hoặc danh sách nhỏ nạp toàn bộ (danh mục quyền, danh mục chi nhánh của tenant, danh sách vai trò).
```json
{
  "success": true,
  "code": "IAM_PERMISSION_LIST_SUCCESS",
  "message": "Permissions retrieved successfully.",
  "params": {},
  "data": {
    "items": [
      {
        "code": "core:user:create",
        "domain": "core"
      }
    ]
  }
}
```
*Ràng buộc*:
- Dữ liệu danh sách luôn luôn được bọc trong object có thuộc tính **`items: [...]`**. Không trả về mảng trần `data: [...]` để giữ tính nhất quán về kiểu dữ liệu object của `data` và dễ mở rộng metadata khi cần.

### 2.4. Khuôn Mẫu 4: Phản Hồi Lỗi Chuẩn Hóa (Standard Error Response)
Áp dụng cho: **100% phản hồi lỗi (HTTP 4xx và HTTP 5xx)**.
```json
{
  "success": false,
  "code": "ORGANIZATION_REPORTING_CYCLE_DETECTED",
  "message": "A circular reporting loop was detected in the management hierarchy.",
  "params": {
    "employee_id": "user-a-uuid",
    "proposed_manager_id": "user-c-uuid"
  },
  "errors": [
    {
      "field": "direct_manager_user_id",
      "code": "VALIDATION_MANAGEMENT_CYCLE_FORBIDDEN",
      "params": {
        "cycle_with": "user-c-uuid"
      }
    }
  ],
  "timestamp": "2026-09-18T10:30:00Z"
}
```
*Ràng buộc chi tiết lỗi*:
- `success`: Bắt buộc `false`.
- `code`: Mã lỗi tổng quát `UPPER_SNAKE_CASE`.
- `params`: Tham số nội suy tổng quát.
- `errors`: Mảng chứa các chi tiết lỗi thành phần. Mỗi phần tử bắt buộc gồm:
  - `field`: Tên trường bị lỗi (hoặc `null` nếu là lỗi nghiệp vụ chung).
  - `code`: Mã lỗi chi tiết `UPPER_SNAKE_CASE` (ví dụ: `VALIDATION_REQUIRED`, `VALIDATION_MIN_LENGTH`).
  - `params`: Tham số nội suy cho trường lỗi đó (ví dụ: `{"min": 8}`).
- **TUYỆT ĐỐI CẤM** nhét message văn bản tiếng Việt hardcode vào trong mảng `errors` hay bất kỳ đâu trong API envelope.
- `timestamp`: Chuỗi thời gian chuẩn ISO 8601 UTC.

---

## 3. Chuẩn Hóa ResponseKey Enum (Zero-Hardcode Payload Keys)
- **Bắt buộc sử dụng Enum `ResponseKey`**:
  Mọi key trong `data` map của Backend hoặc DTO payload của Frontend bắt buộc phải dùng enum `ResponseKey` (ví dụ: `ResponseKey.TENANT_ID.getKey()`, `ResponseKey.USER_ID.getKey()`).
- Tuyệt đối nghiêm cấm gõ chuỗi tự do (string literal) cho các thuộc tính payload trả về.

---

## 4. Định Kiểu Mạnh Payload Phản Hồi (Strict Response DTO Pattern)
- **Cấm trả về Map<String, Object> cho dữ liệu nghiệp vụ**: Mọi phương thức trong service backend và payload trả về của API Resource bắt buộc phải định nghĩa class Response DTO cụ thể với các thuộc tính rõ ràng.
- **Ánh xạ thuộc tính bằng Jackson `@JsonProperty`**: Sử dụng `@JsonProperty("key_name")` theo chuẩn snake_case đồng bộ với `ResponseKey` để đảm bảo API contract không bị thay đổi và tương thích tuyệt đối với Frontend.

---

## 5. Quy Ước API Modular Monolith SME (Cập nhật theo ADR-S22-001 1.0, áp dụng từ 2026-12-17)

Bốn khuôn mẫu phản hồi tại Mục 2 và nguyên tắc i18n tại Mục 1 **giữ nguyên 100%**. Các quy ước bổ sung cho kiến trúc monolith:

1. **Prefix API module trực tiếp:** API của 10 module giữ contract method/path hiện có dưới `/api/v1/<module-path>` (ví dụ `/api/v1/catalog`, `/api/v1/inventory`, `/api/v1/attendance`, `/api/v1/form`, `/api/v1/doctpl`, `/api/v1/office`, `/api/v1/workflow`); bỏ hoàn toàn prefix `/api/v1/plugins/runtime/<key>/...`, route `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/session-token`, `/api/v1/plugins/public-session/**`. Frontend/module UI gọi trực tiếp API same-origin qua `ApiService`/`HttpClient` của `@shared`.
2. **Endpoint Core quản trị module:** `GET /api/v1/modules`, `GET /api/v1/modules/ui-manifest`, `GET/PUT /api/v1/tenant/modules[/{moduleKey}]` (`core:module:read`/`core:module:manage`), `GET/PUT /api/v1/platform/modules` và `/api/v1/platform/tenants/{tenantId}/modules[/{moduleKey}]` (platform token) — tất cả đúng 4 khuôn mẫu; `PUT` idempotent, kiểm dependency 409, audit, `Cache-Control: no-store`.
3. **Module tắt & lỗi chuẩn hóa:** mọi request tới resource thuộc module đang `INACTIVE`/thiếu row trong `tenant_modules` trả HTTP 403 `{ success: false, code: "MODULE_DISABLED_FOR_TENANT", params: { module: "<module_key>" }, errors: [...], timestamp }` — không lộ dữ liệu, không chạy service. Thiếu `core:module:manage` → 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` (`params.permission`). Module lạ/không map được → 403 `MODULE_NOT_FOUND`. Bật thiếu dependency → 409 `MODULE_DEPENDENCY_NOT_ENABLED` (`params.module`, `params.missing`); tắt còn dependent ACTIVE → 409 `MODULE_DEPENDENCY_CONFLICT` (`params.module`, `params.dependents`); `expected_version` lệch → 409 `MODULE_STATUS_CONFLICT`. Mã mới thêm vào Core `ErrorCode` (và SDK nếu module ném), đồng bộ key i18n `vi.json`/`en.json` trên web + mobile.
4. **Public surface thay `plugin_token`:** form/kiosk/verify dùng `POST /api/v1/public/session/form` và `POST /api/v1/public/session/kiosk` (anonymous + rate limit) trả token Bearer `type=PUBLIC_SURFACE` sống 15 phút (`PUBLIC_SESSION_ISSUED`, params `expires_in_seconds`); endpoint public module (`/api/v1/form/public/**`, `/api/v1/attendance/kiosks/**`) nhận `Authorization: Bearer` + annotation `@PublicModuleEndpoint`. Cấm `plugin_token`/token trong query string hoặc URL asset. Token module sai scope → 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN`; module tắt → 404 `PUBLIC_MODULE_TARGET_NOT_AVAILABLE` (khi cấp session) hoặc 403 `MODULE_DISABLED_FOR_TENANT`; rate limit → 429 `PUBLIC_RATE_LIMITED` (`params.retry_after`); token hết hạn → 401 `UNAUTHORIZED`. `GET /api/v1/public/document-verify/{token}` giữ anonymous + rate limit, gọi `DocumentVerifyPort` in-process; lỗi hạ tầng → 503 `DOCTPL_VERIFY_UNAVAILABLE`.
5. **Giao tiếp liên module in-process:** không có REST nội bộ giữa module/Core; module gọi interface CDI trong package `api/` (DTO record) hoặc outbox in-process `module_outbox_events`; Core gọi port `core.api.port.*`. Mọi API module vẫn bắt buộc DTO record định kiểu mạnh + `@JsonProperty` snake_case + `ResponseKey` cho payload key; `ResponseKey` **không** dùng làm key map cho data access.
6. **ResponseKey/Enum/ErrorCode đồng bộ:** enum Java ↔ TypeScript 1-1 (`ModuleKey`, `TenantModuleStatus`, `ModuleSource`, `ModulePlatform`); mã lỗi mới `UPPER_SNAKE_CASE` có key i18n tương ứng; `message` tiếng Anh kỹ thuật, không tiếng Việt/PII trong `errors`/log.

## 6. API↔UI Contract & Backend Robustness (bổ sung 2026-12-22 — Sprint 13 lessons)

1. **DTO JSON naming khớp UI (BUG-795):** mọi field response DTO dùng `@JsonProperty("snake_case")` tường minh (kể cả nested/subresource như `documents`, `created_at`, `updated_at`); rà contract response thực tế đối chiếu model/interface frontend — cấm để lọt camelCase/snake_case mismatch giữa backend và UI.
2. **Đủ integration test cho mọi endpoint list/detail (BUG-797):** mọi endpoint list/detail, kể cả subresource (`GET /.../{id}/documents`), phải có test/integration trên PostgreSQL/Redis thật với dữ liệu seeded/migrated; trả 200 đúng 4 khuôn mẫu hoặc 4xx chuẩn hóa, không 500 do thiếu mapping cột/DTO/serialize; ghi test file/kết quả vào handoff/evidence.
3. **Enum/query filter hai chiều API↔UI (BUG-806):** parse và validate enum từ query/path; giá trị hợp lệ trả 200 envelope đúng, giá trị sai trả 400 theo khuôn mẫu lỗi (không 500, không chuỗi bản địa); đồng bộ Java enum ↔ TypeScript enum ↔ key i18n; test cả valid/invalid trên CSDL thật.
4. **UI contract trên dữ liệu thật:** QA/Dev kiểm UI hiển thị đúng response thật (key khớp, cột/field không trắng, tab/subresource như `documents` có dữ liệu/empty state, 0 raw key/field lạ); không chỉ kiểm mock/fixture giả lập cho luồng chính.
