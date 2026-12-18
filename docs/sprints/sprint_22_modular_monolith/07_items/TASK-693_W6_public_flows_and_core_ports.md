# TASK-693 — W6 — Luồng public form/kiosk/document verify trên Public surface Bearer; xóa plugin public-session/plugin_token cũ

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-693 / Task / Sprint 22 (`sprint_22_modular_monolith`) |
| Trạng thái / phiên bản / severity | **Done** — QA TR-S22-001 1.3 PASS (2026-12-18); PM DoD REV-S22-001 1.1 PASS — đủ điều kiện đóng Sprint theo DoD gate (Customer acceptance/A-S22/Q-S22 Pending; còn BUG-712 Low Reopened → Sprint 23) / 0.3 / **High** |
| Owner / reviewer | `sdlc-developer` / `sdlc-architect` (design), `sdlc-qa` (kiểm chứng sản phẩm), `sdlc-pm` (index/gate) |
| Đầu vào | [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; [SOL-S22-001](../05_solutions/01_SOL-S22-001_modular_monolith_solution.md) 1.0; [ADR-S22-001](../05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0; [ADR-S22-002](../05_solutions/03_ADR-S22-002_module_structure_and_inprocess_boundaries.md) 1.0; [ADR-S22-003](../05_solutions/04_ADR-S22-003_unified_schema_rls_and_legacy_migration.md) 1.0; [ADR-S22-004](../05_solutions/05_ADR-S22-004_single_web_app_and_module_ui.md) 1.0; [ADR-S22-005](../05_solutions/06_ADR-S22-005_module_registry_toggle_and_permissions.md) 1.0; [DELIVERY-S22-001](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) 1.0; DES-ARCH/DB/API/UI-S22-001 1.0 |
| AC liên quan | AC-S22-05, AC-S22-09 |
| depends_on / blocks | TASK-691, TASK-692 / TASK-694, TASK-697 |
| Write scope | `plugins/form/**/FormPublicResource`, `plugins/attendance/**/KioskResource`, `plugins/document-template/**/SignedDocumentResource`, `core/security/PublicSurface*`, `core/publicapi/**`, `core/storage/**`, test public flow |
| Baseline | HEAD `453e9017` + working tree 111 file Sprint 13 chưa commit — **không revert/ghi đè**; không commit/push |

## 1. Mục tiêu và phạm vi

W6 — Luồng public form/kiosk/document verify trên Public surface Bearer; xóa plugin public-session/plugin_token cũ

Chi tiết cách triển khai/kiểm chứng: xem work package tương ứng tại [DELIVERY-S22-001 §4](../05_solutions/07_DELIVERY-S22-001_architect_delivery.md) và các DES/ADR liên quan. Không tự mở rộng scope hoặc đổi contract dùng chung; nếu phát hiện sai lệch contract báo PM trước khi tích hợp.

## 2. Bàn giao / bằng chứng cần có

| Hạng mục | Yêu cầu |
| :--- | :--- |
| Code/docs | Trong write scope; không chạm file ngoài scope; không revert thay đổi Sprint 13 |
| Kiểm chứng | Lệnh build/test đã chạy + kết quả thật (PostgreSQL + Redis thật, không H2; không `.spec.ts`); lỗi/blocker ghi rõ, không báo PASS khống |
| Handoff | Ghi file đã sửa/tạo, lệnh đã/chưa chạy, rủi ro, việc tiếp; item chuyển In Review/Testing kèm bằng chứng |

## 3.1 Kết quả triển khai (W6 — Developer bàn giao 2026-12-17)

### Luồng public trên Public surface Bearer (AC-S22-05, AC-S22-09)
- **`PublicSurfaceSessionResource` (`src/backend/.../core/publicapi/PublicSurfaceSessionResource.java`):** giữ contract DES-API §7.2–7.3 (`POST /api/v1/public/session/form` + `/kiosk` → `{ success, code, message, params, data: { token, token_type, expires_in, module_key, scope_ref } }`); giữ kiểm tra tenant/module ACTIVE → 404 `PUBLIC_MODULE_TARGET_NOT_AVAILABLE` (module tắt hoặc không tồn tại); bổ sung rate limit Redis theo IP + scope (`tenantSlug:formSlug` / `tenantSlug:deviceCode`) sau khi validate request → 429 `PUBLIC_RATE_LIMITED` kèm `retry_after` từ `PublicSurfaceRateLimiter`; token là JWT `PUBLIC_SURFACE` stateless TTL 900s (`scope_ref` = form slug / device code) theo D-S22-PM-01; không log token.
- **`PublicDocumentVerifyResource` (`src/backend/.../core/publicapi/PublicDocumentVerifyResource.java`):** parse token `dtv1` lấy tenant; rate limit IP; mở `TenantJpaContext.withTenant` + `TenantGucTransaction` (RLS); kiểm `tenant_modules` document-template ACTIVE trước khi verify → tắt trả 404 `PUBLIC_MODULE_TARGET_NOT_AVAILABLE` (params `module=document-template`); gọi `DocumentVerifyPort` in-process; token hỏng/không đủ tenant → 404 `DOCTPL_QR_TOKEN_INVALID`; kết quả hợp lệ 200 `DOCTPL_QR_VERIFY_SUCCESS` + `valid/document_id/status/...`; lỗi hạ tầng → 503 `DOCTPL_VERIFY_UNAVAILABLE`.
- **`FormPublicResource` (`plugins/form/.../resource/FormPublicResource.java`):** cập nhật JavaDoc sang PUBLIC_SURFACE (bỏ mô tả PLUGIN_RUNTIME/plugin_token); thêm `requireScope(slug)` cho view/submit/upload: nếu `TenantContext.publicSurface()` và `scope_ref` khác form slug → 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN` (params `module=form`); giữ nguyên luồng form public hiện có (kể cả catalogOptions/download).
- **`KioskResource` (`plugins/attendance/.../resource/KioskResource.java`):** thêm `requireScope(deviceCode)` cho listEmployees/authenticate/punch: token public có `scope_ref` khác deviceCode → 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN` (params `module=attendance`).
- **`SignedDocumentResource` (`plugins/document-template/.../resource/SignedDocumentResource.java`):** lấy tenant từ `TenantContext.tenantId()` (bỏ query param `tenant_id`), thiếu tenant → 401 `TENANT_CONTEXT_REQUIRED`; nếu token `publicSurface()` thì `scope_ref` phải bằng path token, khác → 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN`; giữ `@PublicModuleEndpoint` và path `/api/v1/doctpl/signed-documents/{token}`; JavaDoc cập nhật ngữ nghĩa PUBLIC_SURFACE.
- **Signed URL/BlobStore:** rà soát `BlobStore` đã dùng hằng `SIGNED_PATH`/`SIGNED_URL_BASE = /api/v1/doctpl/signed-documents/` (không còn `/api/v1/plugins/runtime`); không phát hiện call-site `/api/v1/plugins/runtime` trong Core/Java chính (xem §3.2 về 2 file META-INF legacy ngoài write scope).
- **`PublicFormPageResource` (`src/backend/.../core/publicapi/PublicFormPageResource.java`):** rà soát HTML bootstrap chỉ gọi `POST /api/v1/public/session/form`, nạp `/modules/form/styles.css` + `/modules/form/main.js` (cùng origin), không có `plugin_token`/URL runtime/plugin; token truyền qua thuộc tính element, không lên URL.
- **`JwtTokenService` (`src/backend/.../core/security/JwtTokenService.java`):** xóa code chết token legacy `TYPE_PLUGIN_RUNTIME`, `TYPE_PLUGIN_SERVICE`, `AUD_PLUGIN_DATA`, `AUD_PLUGIN_DISPATCH`, `DISPATCH_*`, `generatePluginRuntimeToken`, `generatePluginKioskToken`, `validateDispatchTokenTtlSeconds`, `generatePluginDispatchToken`, `generatePluginServiceToken` (không còn caller); giữ `TYPE_PUBLIC_SURFACE`/`generatePublicSurfaceToken`/`PUBLIC_SURFACE_TTL_SECONDS` và luồng access/refresh/pre-auth.
- **Không sửa V12 migration, frontend (`src/frontend/**`, `plugins/*/web/**`), `plugins/*/src/main/resources/META-INF/**`** theo ràng buộc work order.

### Bằng chứng kiểm chứng thật (PostgreSQL 16 + Redis thật, không H2/mock DB)
- `mvn -o -f plugins/pom.xml install -DskipTests` → **BUILD SUCCESS** (03:23 min).
- `mvn -o -f src/backend/pom.xml -DskipTests package` → **BUILD SUCCESS** (53.106 s).
- DB sạch `openerp_test_s22_w5` tạo lại từ đầu (Flyway tự chạy V1..V12) rồi chạy:
  `QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_w5 QUARKUS_DATASOURCE_READ_JDBC_URL=jdbc:postgresql://localhost:5432/openerp_test_s22_w5 OPENERP_DATASOURCE_READ_ENABLED=false OPENERP_DATASOURCE_DEDICATED_ENABLED=false mvn -o -f src/backend/pom.xml test -Dtest='ModuleRegistryTest,ModuleOutboxDispatcherTest,ModuleEventIdempotencyTest,ModuleEventFlowIntegrationTest,CrossModulePortIntegrationTest,PublicSurfaceFlowIntegrationTest,ModuleFoundationIntegrationTest'` → **Tests run: 21, Failures: 0, Errors: 0, Skipped: 0; BUILD SUCCESS** (01:57 min), trong đó `PublicSurfaceFlowIntegrationTest` **4/4 PASS**:
  - `formPublicSessionScopeAndModuleGate`: `POST /api/v1/public/session/form` 200 token; `GET /api/v1/form/public/forms/{slug}` Bearer token 200 với form PUBLISHED seed; sai slug → 403 `PUBLIC_SURFACE_SCOPE_FORBIDDEN`; token sai → 401; token hết hạn → 401; submit public 200; module `form` chuyển INACTIVE (SQL test) → session mới 404 `PUBLIC_MODULE_TARGET_NOT_AVAILABLE`, gọi API public bằng token cũ → 403 `MODULE_DISABLED_FOR_TENANT`.
  - `kioskPublicFlow`: `POST /api/v1/public/session/kiosk` 200 token scope deviceCode; seed org/employee/device/employee_ref (secret hash `salt$sha256(salt+":"+deviceToken)`) → `GET /api/v1/attendance/kiosks/{deviceCode}/employees` 200 đúng `code`/`department` nhờ port in-process; thiết bị khác → 403; form token dùng cho kiosk → 403.
  - `publicDocumentVerify`: seed snapshot + QR token HMAC `dtv1` (secret `openerp-doctpl-dev-qr-verify-secret`) → `GET /api/v1/public/document-verify/{token}` 200 `valid=true`, `document_id`, `status=VALID`, `code=DOCTPL_QR_VERIFY_SUCCESS`; token hỏng → 404 `DOCTPL_QR_TOKEN_INVALID`; module `document-template` INACTIVE → 404 `PUBLIC_MODULE_TARGET_NOT_AVAILABLE`.
  - `publicRateLimit`: seed Redis key `public:ratelimit:198.51.100.10=10000` + `X-Forwarded-For` → 429 `PUBLIC_RATE_LIMITED` với `params.retry_after=60`; cleanup key/module status trong `finally`.
- Grep bằng chứng: `PublicFormPageResource`/`PublicSurfaceSessionResource`/`PublicDocumentVerifyResource` không còn `plugin_token`/`PLUGIN_RUNTIME`/`plugins/runtime`; `JwtTokenService` không còn `generatePlugin*`/`TYPE_PLUGIN_*`; `BlobStore`/`SignedDocumentResource` dùng `/api/v1/doctpl/signed-documents/`.

## 3.2 Chưa làm / chưa test / rủi ro / việc tiếp
- **Chưa chạy full `mvn test`** toàn backend/plugin (mới chạy 21 test nền W4/W5/W6); W10/QA cần chạy full regression và browser E2E.
- **Chưa test riêng trong W6:** tải file bằng `GET /api/v1/doctpl/signed-documents/{token}` (cả tenant Bearer và PUBLIC_SURFACE scope khớp/khác), token QR hết hạn (mới test token hỏng), `PublicFormPageResource` hiển thị form thật trên trình duyệt, rate limit cho kiosk/document-verify (mới test rate limit form), các nhánh lỗi `tenant_modules` thiếu hẳn.
- **Blocker legacy ngoài write scope:** `plugins/catalog/src/main/resources/META-INF/resources/index.html` và `plugins/inventory/src/main/resources/META-INF/resources/index.html` vẫn chứa `plugin_token` + cookie `/api/v1/plugins/runtime/...`; gói việc **cấm sửa `plugins/*/src/main/resources/META-INF/**`**, nên chưa thể xóa trong W6. Đây là trang standalone cũ, không phải unified static host `/modules/*`; cần PM/Architect quyết định xóa/sửa ở wave khác. W10/QA lưu ý khi grep toàn repo vẫn thấy 2 file này.
- **Public session stateless:** không có bảng `public_surface_sessions` (theo D-S22-PM-01), không revoke tức thời ngoài TTL/secret rotate; rủi ro đã ghi nhận từ W4.
- **`PublicSurfaceSessionResource`/`PublicDocumentVerifyResource`/`PublicFormPageResource`** nằm trong `core/publicapi/` (untracked trong working tree cùng các wave trước); W6 chỉ sửa bổ sung rate limit/error code và rà soát, không đổi API contract.
- **Việc tiếp W10/QA:** bổ sung test signed document download + QR expired + rate limit kiosk/verify; xác nhận HTML bootstrap và public flows trên browser (Web/Mobile) theo Dual-Mode Testing; rà soát toàn repo để xóa 2 file legacy META-INF sau khi PM/Architect cho phép.

## 3.3 Sai lệch thiết kế / ghi chú kỹ thuật + lý do
1. **Public session giữ JWT stateless `PUBLIC_SURFACE` 15 phút** theo quyết định D-S22-PM-01 (V12 freeze, không thêm bảng `public_surface_sessions`); rate limit Redis theo IP + scope bổ sung ở session/form, session/kiosk và document-verify.
2. **Rate limit scoped key cho form/kiosk** đặt sau validate request (IP + `tenantSlug:formSlug` / `tenantSlug:deviceCode`) để không chặn oan tenant/form khác cùng IP; giữ rate limit IP toàn cục hiện có của `PublicSurfaceRateLimiter`; trả 429 `PUBLIC_RATE_LIMITED` với `params.retry_after`.
3. **`SignedDocumentResource` giữ `@PublicModuleEndpoint` + kiểm `publicSurface()` scope_ref** để không phá luồng tenant Bearer nội bộ hiện có; tenant luôn lấy từ `TenantContext` đã xác thực, bỏ query `tenant_id`.
4. **`PublicDocumentVerifyResource` dùng `DocumentVerifyPort` in-process** (sdks/doctpl) trên tenant GUC transaction và kiểm `tenant_modules` trước khi gọi port; token sai/hỏng trả 404 `DOCTPL_QR_TOKEN_INVALID`, module tắt trả 404 `PUBLIC_MODULE_TARGET_NOT_AVAILABLE`.
5. **Xóa code chết JWT plugin runtime/dispatch/service** khỏi `JwtTokenService` sau khi grep toàn bộ code cho thấy không còn caller (các luồng plugin runtime/gateway đã bị gỡ ở W3); giữ `TYPE_PRE_AUTH`/`TYPE_REFRESH`/`TYPE_PUBLIC_SURFACE`.
6. **Không sửa `plugins/*/src/main/resources/META-INF/**`** theo ràng buộc gói việc; tồn tại 2 file legacy `index.html` được ghi ở §3.2 làm việc tiếp W10/PM/Architect.

## 3. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | PM tạo file item từ reservation Sprint 22 + work package của DELIVERY-S22-001; giao Developer/BA/QA | DELIVERY-S22-001 §4; READ-S22-001 1.1 |
| 0.2 | 2026-12-17 | Developer bàn giao W6 (In Review): scope_ref check form/kiosk/signed document, rate limit public session + document verify, module gate 404/403, xóa code chết JWT plugin runtime; build/package + 21 test PASS (PublicSurfaceFlowIntegrationTest 4/4) trên DB sạch; ghi blocker META-INF legacy + việc còn lại W10/QA | Work order W5+W6; log build/test 2026-12-17 |

## Cập nhật trạng thái (PM, 2026-12-18)

- QA `TR-S22-001` 1.3 **PASS** (0 Critical/High; AC-S22-01…10 10/10 Pass; còn `BUG-712` Low Reopened → Sprint 23/backlog; F-09 Blocked baseline BUG-186; QR valid Not Run browser) và PM DoD `REV-S22-001` 1.1 **PASS — đủ điều kiện đóng Sprint theo DoD gate**; chuyển trạng thái item sang **Done**. Nghiệm thu người dùng/khách hàng và xác nhận `A-S22-01…10`/`Q-S22-01…13` vẫn **Pending** (PM không tự ký thay); chưa commit/push (HEAD `453e9017`).
