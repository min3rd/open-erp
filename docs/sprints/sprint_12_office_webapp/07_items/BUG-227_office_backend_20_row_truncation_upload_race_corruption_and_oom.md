# BUG-227: Backend cắt ngầm 20 dòng khi list, race condition ghi đè/hỏng phiên bản khi upload, OOM 25MB vs Gateway 10MB, rò rỉ `HttpClient` và vi phạm API Contract / SQL Schema

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-227` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` |
| **Phụ thuộc** | [FEAT-48](./FEAT-48_office_storage_and_pure_ts_binary_core.md) |
| **Owner** | Backend Developer Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

1. **Cắt ngầm ở 20 dòng (`LIMIT 20`) & N+1 Query**: `office.document.list`, `office.version.list` và `office.permission.list` chỉ khai báo `"maxRows": 100` mà thiếu block `"page"`, nên `PluginQueryCompiler` ép `LIMIT 20 OFFSET 0`:
   - Tài liệu chia sẻ cho >= 21 người: người thứ 21 bị `403 OFFICE_FORBIDDEN` oan vì `permissionsOf()` chỉ tải 20 dòng đầu.
   - Tenant có >= 20 file của User B -> User A nhận danh sách rỗng `[]` do DB trả 20 dòng của B rồi Java lọc bỏ hết.
   - `list()` phát 1 query `permissions` cho mỗi tài liệu (kể cả doc của chính owner/platform).
2. **Race condition, hỏng checksum/binary, brick vĩnh viễn & vượt khóa lạc quan ở `uploadContent()`**:
   - `blobStore.put()` ghi lên khóa xác định `{tenantId}/office/{id}/v{nextVersion}_{fileName}` TRƯỚC khi giữ chỗ `nextVersion` trong Postgres, rồi `office.version.insert` và `office.document.update` chạy 2 transaction riêng (không `executeBatch`, không kiểm tra CAS `current_version = :expected`). Hai upload đồng thời ở bản V ghi đè binary lên cùng path (sai checksum), trả HTTP `500` thay vì `409`, để lại orphan blob, hoặc làm document kẹt vĩnh viễn ở lỗi trùng `version_number` nếu `document.update` fail sau `version.insert`.
   - `intValue()` nuốt `NumberFormatException` trả `null`, làm client gửi `"undefined"` hoặc bỏ trống `expected_version` vượt qua khóa lạc quan.
3. **Upload OOM & Lệch giới hạn Gateway 10 MB vs Plugin 25 MB**: `OfficeDocumentResource.uploadContent()` đọc toàn bộ stream bằng `content.readAllBytes()` lên heap trước khi kiểm tra `MAX_CONTENT_BYTES` (25 MB) và thiếu `quarkus.http.limits.max-body-size`; trong khi Core `PluginRuntimeGatewayService` chặn cứng `10 MB` (413) khiến mọi file `10-25 MB` không qua được Gateway. Ngoài ra `create()` gán `current_version = 1` không tạo dòng version đầu tiên (tải file vừa tạo bị `404`, upload lần đầu nhảy lên v2, bỏ qua v1).
4. **Rò rỉ tài nguyên `OfficeBlobStore` & SQL/API Contract**:
   - Tạo `HttpClient.newHttpClient()` mới không đóng/không timeout ở mỗi S3 `PUT`/`GET`; mặc định lưu `/tmp` (mất trắng dữ liệu khi restart container); hardcode thông tin MinIO mặc định; `storageKey` dài > 512 ký tự lỗi 500 PG; MinIO 404 trả 500; thiếu `delete()` dọn orphan blob.
   - Trùng permission hoặc `title`/`original_filename`/`change_note` vượt `VARCHAR(255)` ném HTTP 500 thay vì 409/400.
   - Thiếu `FOREIGN KEY` và index `(tenant_id, document_id, created_at)` ở `V1.0.1`/`V1.0.2`.
   - Sai mã lỗi (`OFFICE_DOCUMENT_NOT_FOUND` cho lỗi input share), sai mã thành công (`OFFICE_DOCUMENT_SHARED` khi xóa permission), thiếu phân trang Archetype 2 (`PagedData`), dùng string literal thay `ResponseKey`, lộ `storageKey` trong `OfficeDocumentVersionDto`, và `OfficeWebappComponent.describeError()` đọc `error.code` thay vì `error.error?.code` của Angular `HttpErrorResponse`.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/plugin.json:311-342, 453-516, 565-596, 677-706`; `PluginQueryCompiler.java:391-400`; `PluginDataExecutor.java:180-185`; `PluginRuntimeGatewayService.java:35, 102-105`.
- `plugins/office-webapp/src/main/java/com/vn9melody/openerp/plugins/office/service/OfficeDocumentService.java:46-53, 60-114, 136-230`; `resource/OfficeDocumentResource.java:111, 120-129, 176-202`; `service/OfficeBlobStore.java:41-45, 73-112, 148-159`; `dto/OfficeDocumentVersionDto.java:12`.
- `plugins/office-webapp/migrations/V1.0.0__office_documents.sql`, `V1.0.1__office_document_versions.sql`, `V1.0.2__office_document_permissions.sql`; `application.properties`.
- `plugins/office-webapp/web/src/app/office-webapp.component.ts:12283-12288` (`describeError`).

## 3. Các bước tái hiện

1. Chia sẻ 1 tài liệu cho 21 user -> user #21 gọi `GET .../documents/{id}` -> HTTP 403.
2. Gửi đồng thời 2 request `PUT .../content` cùng `expected_version=1` với cùng tên file -> 1 request 500 và file trả về bị lệch SHA-256 `ETag`.
3. Gửi request upload file 15 MB qua Core Gateway -> HTTP 413; gửi `title` 300 ký tự hoặc share trùng 2 lần -> HTTP 500.

## 4. Kết quả thực tế vs. Kỳ vọng

| Hạng mục | Thực tế | Kỳ vọng |
| :--- | :--- | :--- |
| Truy vấn danh sách & ACL | Cắt ngầm ở 20 dòng, N+1 query | Khai báo phân trang chuẩn (`PagedData` cho `document.list`, duyệt/tải đủ permission & version), query tối ưu có index |
| Upload concurrent & blob store | Ghi đè blob, không CAS batch, OOM `readAllBytes`, rò `HttpClient` | Dùng batch + CAS `expected_version` (`409` khi xung đột), đặt UUID/nonce trong storage key + rollback xóa blob khi DB fail, dùng chung singleton `HttpClient` có timeout |
| Contract & Schema | Lộ `storageKey`, `HTTP 500` cho constraint/404, thiếu FK/index | Chuẩn `api_standards.md` + `ResponseKey`, 400/409 đúng nghĩa, ẩn `storageKey`, bổ sung FK + index |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Khai báo `"page"` chuẩn và `PagedData` cho `GET /api/v1/office/documents`; đảm bảo `permissionsOf()` và `versions()` không bị cắt ở 20 bản ghi; thêm SQL FK và index `(tenant_id, document_id, created_at)`.
- **AC-2**: Biến `uploadContent()` thành atomic qua `executeBatch` với CAS `current_version`, đặt unique token vào `storageKey`, có rollback xóa blob khi lỗi DB, và xử lý `NumberFormatException` trên `expected_version` thành `400`.
- **AC-3**: Dùng singleton `HttpClient` có timeout trong `OfficeBlobStore`, cấu hình `max-body-size` đồng nhất giữa Gateway và Plugin, validate độ dài chuỗi và conflict `409`/`400`, chuẩn hóa mã code/`ResponseKey`, ẩn `storageKey` khỏi Version DTO, và sửa `describeError()` đọc `error.error?.code`.


## 6. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: Hỗ trợ phân trang đầy đủ chuẩn `PagedData` cho danh sách tài liệu, bỏ cắt ngầm 20 dòng trên `permissionsOf()`/`versions()`; dùng atomic CAS `current_version` + `storageKey` duy nhất + rollback blob khi lỗi DB; dùng singleton `HttpClient` có timeout trong `OfficeBlobStore` và ẩn `storageKey` khỏi DTO phiên bản.
- **Kiểm chứng**: `npm run office:server:test` **19/19** PASS trên PostgreSQL + Redis thật (`OfficeDocumentServicePostgresTest`, `OfficeBlobStoreTest`, `OfficeDocumentDtoTest`, `OfficeDocumentResourceGatewayTest`); `npm run office:ui:build` PASS. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
- **QA (`2026-11-29`)**: `npm run office:server:test` **20/20, 0 skip** trên PostgreSQL 16 + MinIO thật. `PluginManifestContractTest` xác nhận list khai báo `page`; `OfficeDocumentServicePostgresTest` tạo **21 ACL row** và user thứ 21 vẫn đọc được (không cắt 20), upload sai `expected_version` trả `409 OFFICE_VERSION_CONFLICT`; `OfficeDocumentResourceGatewayTest` trả `items/page/size/total_items/total_pages`; `OfficeBlobStoreMinioTest` xác nhận `storageKey` duy nhất theo version và v1/v2 đọc lại đúng bytes. Ký tại [TR-S12-005](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
