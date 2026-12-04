# BUG-226: Backend vượt quyền `office:document:delete` qua `PATCH`, cộng tác viên `WRITE` xóa/xem ACL của chủ sở hữu, rò rỉ file đã xóa và bỏ qua quyền `ROLE`

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-226` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Security / Authorization) |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Done` |
| **Phụ thuộc** | [FEAT-48](./FEAT-48_office_storage_and_pure_ts_binary_core.md) |
| **Owner** | Backend Developer Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

Phân quyền và vòng đời tài liệu trên Backend có 4 lỗ hổng bảo mật phân quyền (Broken Access Control):

1. **Vượt quyền `office:document:delete` qua `PATCH /{id}`**: `update()` chấp nhận `status: "DELETED"` dù endpoint này chỉ yêu cầu `@RequirePermission("office:document:write")`. Người dùng không có quyền xóa vẫn soft-delete được tài liệu, đồng thời để `deleted_at = NULL`, và có thể khôi phục tài liệu đã xóa về `ACTIVE` mà vẫn giữ `deleted_at` cũ.
2. **Cộng tác viên `WRITE` xóa được tài liệu của Owner và liệt kê toàn bộ ACL**: `delete()` và `permissions()` đều kiểm tra `requireWrite(id)` thay vì `requireOwner(id)` (`OfficeAccessPolicy.canManage`). Bất kỳ ai được chia sẻ quyền sửa đều có thể xóa vĩnh viễn tài liệu của chủ sở hữu và dò toàn bộ danh sách `subject_id`/`created_by` đã chia sẻ.
3. **Tài liệu đã soft-delete (`status = 'DELETED'`) vẫn rò rỉ ở mọi endpoint**: Cả `office.document.list` lẫn `loadDocument()` đều không lọc bỏ `status = 'DELETED'`. Người dùng vẫn có thể liệt kê, đọc metadata, tải nội dung, xem versions, upload version mới, sửa metadata và chia sẻ lại tài liệu đã xóa (cũng như không có cơ chế dọn blob).
4. **Chia sẻ theo `ROLE` được lưu vào DB nhưng hoàn toàn vô hiệu khi kiểm tra quyền**: `share()` chấp nhận `subject_type = "ROLE"`, bảng `V1.0.2` ràng buộc `('USER', 'ROLE')`, nhưng `OfficeAccessPolicy.canRead()`/`canWrite()` chỉ khớp `"USER"` và hoàn toàn bỏ qua quyền `"ROLE"` (do chỉ nhận `userId` và không đối chiếu tập role của người dùng). Chủ sở hữu thấy UI báo chia sẻ thành công nhưng toàn bộ user thuộc role đó nhận `403`.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/src/main/java/com/vn9melody/openerp/plugins/office/resource/OfficeDocumentResource.java:153-166`: `PATCH /{id}` chỉ có `@RequirePermission("office:document:write")`.
- `plugins/office-webapp/src/main/java/com/vn9melody/openerp/plugins/office/service/OfficeDocumentService.java:32, 46-57, 98-127, 199-239, 273-282`.
- `plugins/office-webapp/src/main/java/com/vn9melody/openerp/plugins/office/service/OfficeAccessPolicy.java:18-40`.
- `plugins/office-webapp/plugin.json:311-342` (`office.document.list`).
- `plugins/office-webapp/migrations/V1.0.2__office_document_permissions.sql:11`.

## 3. Các bước tái hiện

1. User chỉ có `office:document:write` (không có `office:document:delete`) gửi `PATCH /api/v1/office/documents/{id}` với `{"status":"DELETED"}` -> HTTP 200.
2. Owner chia sẻ tài liệu cho User B quyền `WRITE`; User B gọi `DELETE .../documents/{id}` và `GET .../documents/{id}/permissions` -> đều thành công 200.
3. Sau khi `DELETE`, gọi `GET .../content`, `PUT .../content`, `POST .../permissions` -> đều thành công thay vì `404`/`410`.
4. Owner `POST .../permissions` với `subject_type: "ROLE"` -> user thuộc role đó gọi `GET .../documents/{id}` -> HTTP 403 `OFFICE_FORBIDDEN`.

## 4. Kết quả thực tế vs. Kỳ vọng

| Hạng mục | Thực tế | Kỳ vọng |
| :--- | :--- | :--- |
| `PATCH` đặt `status = DELETED` | Cho phép xóa bỏ qua quyền `delete`, sai `deleted_at` | Không cho phép `status = DELETED` qua `PATCH` (chỉ chấp nhận `ACTIVE`/`ARCHIVED` trên doc chưa xóa) |
| Quyền `delete()` & `permissions()` | Chỉ check `requireWrite(id)` | Phải check `requireOwner(id)` (`canManage`) — chỉ chủ sở hữu hoặc quản trị viên platform được xóa và quản lý ACL |
| Truy cập tài liệu `DELETED` | Mọi API đọc/ghi/chia sẻ vẫn chạy | Mọi truy vấn liệt kê mặc định lọc `status != 'DELETED'`; mọi API thao tác trên doc `DELETED` trả `404` |
| Chia sẻ theo `ROLE` | Lưu DB nhưng `canRead`/`canWrite` luôn từ chối | Ánh xạ/đối chiếu đúng role của `TenantContext` để quyền `ROLE` thực sự có hiệu lực |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Chặn chuyển sang `DELETED` qua `PATCH /{id}` và chặn mọi thao tác trên tài liệu đã `DELETED` (trả `404 OFFICE_DOCUMENT_NOT_FOUND`), đồng thời lọc bỏ bản ghi `DELETED` ở `office.document.list`.
- **AC-2**: Chuyển guard của `delete()` và `permissions()` sang `requireOwner(id)` (giữ nguyên cho `share`/`revokePermission`).
- **AC-3**: Triển khai đầy đủ đánh giá quyền `ROLE` trong `OfficeAccessPolicy` (hoặc đồng bộ role IDs trong `TenantContext` / role lookup hợp lệ) kèm test Postgres/RestAssured chứng minh user theo `ROLE` đọc/ghi được và bị từ chối khi thu hồi.


## 6. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: Chặn gán `DELETED` qua `PATCH` và lọc bản ghi `DELETED` trong `list`; chuyển guard `delete()` & `permissions()` sang `requireOwner(id)`; triển khai kiểm tra quyền `ROLE` đầy đủ trong `OfficeAccessPolicy`.
- **Kiểm chứng**: `npm run office:server:test` **19/19** PASS trên PostgreSQL & Redis thật (`OfficeAccessPolicyTest` 6/6, `OfficeDocumentServicePostgresTest` 2/2, `OfficeDocumentResourceGatewayTest` 1/1). Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
- **QA (`2026-11-29`)**: `npm run office:server:test` **20/20, 0 skip** trên PostgreSQL 16 + MinIO thật. `OfficeDocumentServicePostgresTest` chứng minh collaborator có WRITE bị `403` khi `delete`/`permissions`, `PATCH status=DELETED` bị `400`, soft-delete trả `404` và bị loại khỏi `list`, chia sẻ `ROLE` cấp quyền đọc theo `roleId`; `OfficeAccessPolicyTest` 6/6. Ký tại [TR-S12-005](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
