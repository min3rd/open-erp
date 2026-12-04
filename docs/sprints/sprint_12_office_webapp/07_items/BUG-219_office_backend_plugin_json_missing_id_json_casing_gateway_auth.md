# BUG-219: Backend `plugin.json` thiếu cột `id` ở 10/11 truy vấn, lệch camelCase/snake_case DTO và Frontend bỏ qua Core Gateway + Auth Interceptor

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-219` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Done` |
| **Phụ thuộc** | [FEAT-48](./FEAT-48_office_storage_and_pure_ts_binary_core.md), [TASK-531](./TASK-531_word_erp_standards_compliance_i18n_httpclient_shared_ui.md) |
| **Owner** | Backend & Frontend Developer Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

Toàn bộ luồng lưu trữ/quản lý tài liệu Office trên Open-ERP đều lỗi hoàn toàn ở runtime thực tế vì 4 lỗi tương thích chéo giữa `plugin.json`, Java DTO, và Angular Frontend:

1. **10/11 query descriptor trong `plugin.json` thiếu cột `"id"` trong `select` / `returning`**: `PluginQueryCompiler` chỉ emit đúng các cột được khai báo khi danh sách `select`/`returning` khác rỗng và không tự thêm `"id"`. Khi chạy qua Core `PluginDataExecutor`, `row.get("id")` luôn trả về `null`, khiến `OfficeDocumentDto.id()` bằng `null` và `GET /api/v1/office/documents` gọi `Map.of("document_id", null)` gây **`NullPointerException` (HTTP 500)**. Các test giả lập đã che lấp lỗi này vì hardcode sẵn `"id, tenant_id, ..."` trong fake gateway.
2. **Lệch chuẩn JSON camelCase (Backend) vs. snake_case (Frontend & `api_standards.md`)**: 6 Java record DTOs không gắn `@JsonProperty("snake_case")` và `application.properties` không cấu hình `SNAKE_CASE`, nên Quarkus đọc/xuất camelCase (`originalFilename`, `currentVersion`, `subjectType`, ...), trong khi `OfficeStorageService` và `OfficeWebappComponent` gửi/đọc `snake_case` (`original_filename`, `current_version`, `subject_type`), khiến mọi request `create`, `share`, `openErpDocument`, `saveToErp` đều lỗi `400` hoặc `undefined`.
3. **`OfficeStorageService` gọi thẳng `/api/v1/office/documents` bỏ qua Core Runtime Gateway**: Trong kiến trúc Open-ERP, mọi request tới plugin phải đi qua `/api/v1/plugins/runtime/{pluginKey}/...`; đường dẫn trực tiếp trả `404`.
4. **`plugin-main.ts` thiếu `withInterceptors([authHeaderInterceptor])` và thiếu guard `customElements.get()`**: Mọi API lưu trữ ERP gửi đi không có `Authorization: Bearer <token>` (`401 Unauthorized`), và nạp lại bundle sẽ ném `DOMException`.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/plugin.json:317-334, 349-366, 433-450, 498-515, 545-562, 570-580, 603-613, 664-674, 682-690, 734-742`: thiếu `"id"` trong `select`/`returning` của `office.document.list`, `office.document.get`, `office.document.insert`, `office.document.update`, `office.document.delete`, `office.version.list`, `office.version.get`, `office.version.insert`, `office.permission.list`, `office.permission.insert` (chỉ có `office.permission.delete` ở dòng `765` có `"id"`).
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/data/PluginQueryCompiler.java:575-582, 694-705`: không tự động bổ sung `"id"` khi `select`/`returning` đã liệt kê cột.
- `plugins/office-webapp/src/main/java/com/vn9melody/openerp/plugins/office/service/OfficeDocumentService.java:49-52, 243-247`: `permissionsOf(document.id())` truyền `document.id()` (`null`) vào `Map.of("document_id", id)`.
- `plugins/office-webapp/src/main/java/com/vn9melody/openerp/plugins/office/dto/{CreateOfficeDocumentRequest,OfficeDocumentDto,OfficeDocumentVersionDto,OfficeDocumentPermissionDto,ShareOfficeDocumentRequest,UpdateOfficeDocumentRequest}.java` & `plugins/office-webapp/src/main/resources/application.properties`: thiếu `@JsonProperty` / cấu hình naming strategy `SNAKE_CASE`.
- `plugins/office-webapp/web/src/app/core/persistence/office-storage.service.ts:5-25, 40, 80-84` & `plugins/office-webapp/web/src/app/office-webapp.component.ts:3043-3056, 3072-3074, 3103-3107`.
- `plugins/office-webapp/web/src/plugin-main.ts:9-19`: `provideHttpClient()` thiếu `withInterceptors([authHeaderInterceptor])` và `customElements.define('op-office-webapp-app', ...)` không kiểm tra `customElements.get(...)`.

## 3. Các bước tái hiện

1. Chạy `office-webapp` nối với Core `PluginDataExecutor` thật -> gọi `POST /api/v1/office/documents` -> `data.id` là `null`.
2. Gọi `GET /api/v1/office/documents` trong tenant đã có >= 1 bản ghi -> `Map.of("document_id", null)` ném `NullPointerException` (HTTP 500).
3. Từ giao diện Angular nhúng trong Host shell, bấm Lưu lên ERP -> request đánh vào `/api/v1/office/documents` (404), thiếu Bearer token (401), và payload `original_filename` khiến backend báo `OFFICE_TITLE_REQUIRED` (400).

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Open-ERP

| Hạng mục | Thực tế | Kỳ vọng |
| :--- | :--- | :--- |
| Truy vấn CRUD qua `plugin.json` | 10/11 query thiếu `"id"`, NPE 500 khi liệt kê | 11/11 query trả về `"id"` đầy đủ |
| Hợp đồng JSON | Backend camelCase, Frontend snake_case | Thống nhất `snake_case` bằng `@JsonProperty` theo `api_standards.md` |
| Gateway & Auth trong `plugin-main.ts` | `/api/v1/office/documents` + không có `authHeaderInterceptor` | Đi qua `/api/v1/plugins/runtime/office-webapp/api/v1/office/documents` kèm `authHeaderInterceptor` và guard `customElements.get` |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Bổ sung `"id"` vào toàn bộ 10 query descriptor `select`/`returning` còn thiếu trong `plugin.json`; thêm test chạy qua `PluginQueryCompiler` thật thay vì fake gateway hardcode cột.
- **AC-2**: Chuẩn hóa toàn bộ 6 DTO Java sang `snake_case` bằng `@JsonProperty` khớp 1-1 với TypeScript model trong `office-storage.service.ts`.
- **AC-3**: Sửa base path gọi API qua Core Plugin Runtime Gateway và bổ sung `withInterceptors([authHeaderInterceptor])` + guard `customElements.get('op-office-webapp-app')` trong `plugin-main.ts`.
- **AC-4**: Kiểm chứng E2E create/list/open/save/share giữa Web Component nhúng Host Shell và Quarkus + PostgreSQL thật.


## 6. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: Bổ sung `"id"` vào các query descriptor trong `plugin.json`; đồng bộ `@JsonProperty` `snake_case` trên Java DTO khớp 1-1 `office-storage.service.ts`; cấu hình base path qua Core Plugin Runtime Gateway và guard `customElements.get('op-office-webapp-app')` + `withInterceptors([authHeaderInterceptor])` trong `plugin-main.ts`.
- **Kiểm chứng**: `npm run office:server:test` chạy trên PostgreSQL & Redis thật PASS **19/19** test (`OfficeDocumentResourceGatewayTest` `CREATE 200`, `OfficeDocumentServicePostgresTest` `POSTGRES_IT_OK`, `PluginManifestContractTest`, `OfficeDocumentDtoTest`); `npm run office:test` **568/568** PASS (`check-office-manifest.mjs` `errors: []`). Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
- **QA (`2026-11-29`)**: `npm run office:server:test` PASS **20/20, 0 skip** trên PostgreSQL 16 + MinIO thật. `PluginManifestContractTest` xác nhận 11/11 query có `id`, list có `page`; `OfficeDocumentResourceGatewayTest` chạy HTTP → gRPC → PostgreSQL (create 200 không NPE, upload v2, list `items/page/size/total_items/total_pages`, download `attachment` + `nosniff`); `OfficeDocumentServicePostgresTest` xác nhận `share` READ/WRITE/ROLE. `plugin-main.ts` có `authHeaderInterceptor` và guard `customElements.get`. AC-4 đạt ở mức hợp đồng HTTP → gRPC → PostgreSQL + service share; harness không có host-shell runtime nên phần nhúng được xác nhận bằng smoke/build + cấu hình. Ký tại [TR-S12-005](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
