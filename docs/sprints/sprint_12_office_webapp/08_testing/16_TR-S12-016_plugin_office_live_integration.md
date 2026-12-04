# [TR-S12-016] Live Integration QA — Bật toàn bộ plugin & Office WebApp

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S12-016 / Live integration test / Sprint 12 |
| Trạng thái / phiên bản / ngày | ✅ **PASS** / 1.0 / 2026-12-04 |
| Môi trường | Docker backend `openerp-backend-dev` :8088, PostgreSQL 16, Redis 7, MinIO; Core Web dev :4200; 8 plugin containers |
| Tenant thử | `integration-office` / `integration@example.com` |
| Bằng chứng | [`plugin-office-integration-report.json`](evidence/plugin-office-integration-report.json), `integration-*.png` |
| Script | [`qa-plugin-office-integration.mjs`](../../../../plugins/office-webapp/web/scripts/qa-plugin-office-integration.mjs) |

---

## 1. Kết quả

### 1.1. Bật tất cả plugin

| Plugin | Version | Ledger | UI screen |
| :--- | :--- | :--- | :--- |
| `catalog` | 1.0.0 | **ACTIVE** | (không có screen; quản trị core) |
| `org-structure` | 1.1.3 | **ACTIVE** | `/apps/organization` |
| `employee` | 1.2.2 | **ACTIVE** | `/apps/employee` |
| `form` | 1.0.8 | **ACTIVE** | `/apps/form` |
| `workflow` | 1.0.13 | **ACTIVE** | `/apps/workflow` |
| `attendance` | 1.0.0 | **ACTIVE** | `/apps/attendance` |
| `in-app-notification` | 1.0.10 | **ACTIVE** | `/apps/in-app-notification` |
| `office-webapp` | 1.0.0 | **ACTIVE** | `/apps/office` |

`GET /api/v1/plugins/ui-manifest` trả **7 screen** cho tenant (tất cả plugin có UI), gồm `office-webapp`.

### 1.2. Office Storage qua Core Runtime Gateway

- `POST /api/v1/plugins/runtime/office-webapp/api/v1/office/documents` → tạo tài liệu.
- `PUT .../{id}/content` (multipart `sample.docx`, 895 B) → **version 2**, checksum `5b425e77…e62d75`.
- `GET .../documents` → danh sách đúng.
- `GET .../{id}/content` → tải lại **895 B**, SHA-256 trùng bản gốc.

### 1.3. Employee → Office (live browser)

1. Upload `sample.docx` (895 B) vào hồ sơ nhân viên `INT-001` qua Employee plugin.
2. Employee API tạo signed URL (TTL ngắn), tải trực tiếp 200, bytes 895.
3. Mở `/settings/apps/employee`, mở hồ sơ → tab **Tài liệu** → nút **Mở bằng Office**.
4. Nút mở tab trống và điều hướng tới:
   `/settings/apps/office-webapp?fileUrl=<signed-url>&fileName=sample.docx`
5. Office tab hiển thị đúng nội dung Word: `Báo cáo Sprint 12`, tiếng Việt, bảng `Hạng mục/Trạng thái`.

### 1.4. Các screen plugin còn lại

`form`, `workflow`, `attendance`, `org-structure`, `in-app-notification` mount thành công trên Core Web; **0 console error**.

## 2. Lỗi tích hợp phát hiện & đã sửa

| # | Vấn đề | Sửa |
| :--- | :--- | :--- |
| I1 | Office plugin container không khởi động được khi `office.document.storage-dir`/MinIO rỗng (`Failed to load config value`) | Đổi 4 cấu hình sang `Optional<String>` + null-safe; test backend 20/20 |
| I2 | Employee UI hiện key thô `PLUGIN_EMPLOYEE_OPEN_IN_OFFICE` | Thêm key vào 13 dictionary Core Web/Mobile; employee bundle lấy từ Core public/i18n |
| I3 | Signed URL trả absolute API origin (`:8088`) trong khi editor chạy `:4200`, Office từ chối vì khác origin | Office chuẩn hóa URL `/api/...` về path tương đối (giữ host hiện tại), không forward host lạ |

## 3. Giới hạn

- Form public upload cần cấu hình form + file item và captcha/public token; trong đợt này xác nhận form screen mount và hợp đồng `fileUrl` dùng chung (đã test qua Employee).
- Catalog plugin không có UI screen riêng (chỉ quản trị core).
- Plugin containers chạy local từ image build `open-erp/*`; không dùng registry công khai.

## 4. Kết luận

**ĐẠT**: tất cả plugin phát triển được bật/ACTIVE, UI manifest đầy đủ, Office mở được tài liệu từ Employee trong tab mới và Office Storage hoạt động end-to-end; 0 console error.

QA/QC Agent — 2026-12-04.
