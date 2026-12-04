# [TR-S12-016] Live Integration QA — Bật toàn bộ plugin & Office WebApp

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S12-016 / Live integration test / Sprint 12 |
| Trạng thái / phiên bản / ngày | ✅ **PASS** / 1.0 / 2026-12-04 |
| Môi trường | Docker backend `openerp-backend-dev` :8088, PostgreSQL 16, Redis 7, MinIO; Core Web dev :4200; 8 plugin containers |
| Tenant thử | `integration-office` / `integration@example.com` |
| Bằng chứng | [`plugin-office-integration-report.json`](evidence/plugin-office-integration-report.json), [`plugin-office-theme-report.json`](evidence/plugin-office-theme-report.json), `integration-*.png` |
| Script | [`qa-plugin-office-integration.mjs`](../../../../plugins/office-webapp/web/scripts/qa-plugin-office-integration.mjs), [`qa-plugin-office-theme.mjs`](../../../../plugins/office-webapp/web/scripts/qa-plugin-office-theme.mjs) |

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
3. Mở `/settings/apps/employee`, mở hồ sơ → tab **Tài liệu** → nút icon **Mở bằng Office** (tooltip, component `app-file-row` dùng chung).
4. Nút mở tab trống và điều hướng tới:
   `/settings/apps/office-webapp?fileUrl=<signed-url>&fileName=sample.docx`
5. Office tab hiển thị đúng nội dung Word: `Báo cáo Sprint 12`, tiếng Việt, bảng `Hạng mục/Trạng thái`.

### 1.4. Các screen plugin còn lại

`form`, `workflow`, `attendance`, `org-structure`, `in-app-notification` mount thành công trên Core Web. Luồng Office **0 console error**; các truy vấn dữ liệu của `attendance`/`in-app-notification` bị gateway từ chối do lệch manifest (xem mục 4).

## 2. Lỗi tích hợp phát hiện & đã sửa

| # | Vấn đề | Sửa |
| :--- | :--- | :--- |
| I1 | Office plugin container không khởi động được khi `office.document.storage-dir`/MinIO rỗng (`Failed to load config value`) | Đổi 4 cấu hình sang `Optional<String>` + null-safe; test backend 20/20 |
| I2 | Employee UI hiện key thô `PLUGIN_EMPLOYEE_OPEN_IN_OFFICE` | Thêm key vào 13 dictionary Core Web/Mobile; employee bundle lấy từ Core public/i18n |
| I3 | Signed URL trả absolute API origin (`:8088`) trong khi editor chạy `:4200`, Office từ chối vì khác origin | Office chuẩn hóa URL `/api/...` về path tương đối (giữ host hiện tại), không forward host lạ |
| I4 | Theme Office plugin không theo theme Core: plugin nhận `theme` lúc mount nhưng không dùng, chrome/start/File Hub luôn sáng | Thêm input `theme` + signal `hostTheme`, class `op-host-dark` trên root, bộ rule dark cho titlebar/start/table/File Hub; Core Mobile/Web truyền theme phản ứng qua `ThemeService.isDark` để đổi live không reload |
| I5 | Bấm tài liệu trong File Hub lại mở **tab Office mới** (nhảy khỏi editor đang mở) | Dòng/nút hành động chuyển sang `openErpDocument` (mở tại chỗ, đóng drawer); tab mới chỉ còn trong Context Menu (`BUG-278`) |
| I6 | Mỗi plugin tự thêm nút “Mở bằng Office” với label dài, dễ vỡ bố cục | Component dùng chung `<app-file-row>` tự kiểm tra Office active, render nút icon-only + tooltip, hỗ trợ lazy signed URL; Employee đã chuyển sang dùng (`TASK-550`) |

### 2.1. Kiểm chứng theme (qa-plugin-office-theme.mjs)

| Bước | Kết quả |
| :--- | :--- |
| Core light → Office start | `hostDark = false`, titlebar sáng, surface `#f3f2f1`; ảnh `integration-office-theme-start-light-1440.png` |
| Core dark → Office start | `hostDark = true`, titlebar `rgb(27,26,25)`, surface `rgb(20,20,20)`; ảnh `integration-office-theme-start-dark-1440.png` |
| Core dark → File Hub drawer | nền `rgb(37,36,35)`, chữ `rgb(230,230,230)`; ảnh `integration-office-theme-file-hub-dark-1440.png` |
| Word đang mở, đổi dark → light → dark (không reload) | `sameDocument = true`; page `rgb(41,41,41)` → `rgb(255,255,255)` → `rgb(41,41,41)`; ảnh `integration-office-theme-word-{dark,light,dark-again}-1440.png` |

**0 console error** trong toàn bộ lượt theme; kết quả `PASS`.

### 2.2. Mở tài liệu tại chỗ trong Office + component tệp dùng chung

| Bước | Kết quả |
| :--- | :--- |
| File Hub (`?drawer=erp`) → bấm dòng tài liệu | Nạp vào editor hiện tại, đóng drawer, `window.open = 0`, URL chỉ bỏ `drawer=erp`; ảnh `integration-office-filehub-opened-in-place-1440.png` |
| Context Menu → “Mở trong tab mới” | Tạo đúng 1 tab `?docId=…&version=…` (hành động tường minh) |
| Employee tab Tài liệu | Dùng `<app-file-row>`: nút mở Office và tải xuống **chỉ icon + tooltip**, không label dài; meta `Hợp đồng lao động · vN` |

Script [`qa-office-filehub-inplace.mjs`](../../../../plugins/office-webapp/web/scripts/qa-office-filehub-inplace.mjs) → `result = PASS`, `errors = []`.


## 3. Ảnh preview đầy đủ các màn hình

Ảnh chụp Desktop `1440×1000` từ build Core + plugin runtime đang chạy. Bộ ảnh này bổ sung cho kết quả live integration ở mục 1.

### 3.1. Dashboard & các plugin screen

| Màn hình | Preview |
| :--- | :--- |
| Dashboard sau đăng nhập | ![Dashboard](evidence/integration-screen-dashboard-1440.png) |
| Employee — danh sách nhân viên | ![Employee](evidence/integration-screen-employee-1440.png) |
| Form Builder | ![Form](evidence/integration-screen-form-1440.png) |
| Workflow | ![Workflow](evidence/integration-screen-workflow-1440.png) |
| Attendance & Timesheet | ![Attendance](evidence/integration-screen-attendance-1440.png) |
| Organization Structure | ![Organization](evidence/integration-screen-org-structure-1440.png) |
| In-app Notification | ![Notification](evidence/integration-screen-in-app-notification-1440.png) |

### 3.2. Office WebApp

| Màn hình | Preview |
| :--- | :--- |
| Office — màn hình bắt đầu | ![Office start](evidence/integration-screen-office-start-1440.png) |
| Office — File Hub toàn hệ thống | ![Office file hub](evidence/integration-screen-office-file-hub-1440.png) |
| Employee — tab Tài liệu + nút icon Mở bằng Office (tooltip) | ![Employee documents](evidence/integration-screen-employee-documents-1440.png) |
| Office mở tài liệu Employee trong tab mới | ![Office employee doc](evidence/integration-screen-office-employee-doc-1440.png) |

> Bộ ảnh được tạo bởi `qa-plugin-office-screenshots.mjs`; danh sách file lưu tại `evidence/plugin-office-screenshots.json`. Harness ảnh dùng bundle Core production nên Attendance/Org có thể phát console noise từ API nền; luồng live integration ở mục 1 (ng-serve) ghi nhận **0 console error**.

Ảnh Mobile `390×844` cho 9 màn hình top-level được lưu tại `evidence/integration-screen-*-390.png` (danh mục `plugin-office-screenshots-mobile.json`); sidebar Cài đặt chiếm phần lớn viewport trong harness này nên bộ Desktop là preview chính.

### 3.3. Theme Office theo theme Core

| Trạng thái | Preview |
| :--- | :--- |
| Core light — Office start | ![Office light](evidence/integration-office-theme-start-light-1440.png) |
| Core dark — Office start | ![Office dark](evidence/integration-office-theme-start-dark-1440.png) |
| Core dark — File Hub | ![File hub dark](evidence/integration-office-theme-file-hub-dark-1440.png) |
| Word đang mở — dark | ![Word dark](evidence/integration-office-theme-word-dark-1440.png) |
| Word đang mở — light | ![Word light](evidence/integration-office-theme-word-light-1440.png) |

### 3.4. File Hub mở tại chỗ

| Màn hình | Preview |
| :--- | :--- |
| File Hub trước khi mở | ![File hub](evidence/integration-office-filehub-before-open-1440.png) |
| Tài liệu nạp vào editor hiện tại (không tab mới) | ![Opened in place](evidence/integration-office-filehub-opened-in-place-1440.png) |

## 4. Giới hạn

- Form public upload cần cấu hình form + file item và captcha/public token; trong đợt này xác nhận form screen mount và hợp đồng `fileUrl` dùng chung (đã test qua Employee).
- Catalog plugin không có UI screen riêng (chỉ quản trị core).
- Plugin containers chạy local từ image build `open-erp/*`; không dùng registry công khai.
- **Lệch phiên bản manifest (không thuộc Office):** tenant đang cài `attendance` 1.0.0 và `in-app-notification` 1.0.10 từ image cũ; manifest đã publish của `attendance` không có `queries`, nên các truy vấn `attendance.*` bị gateway trả `PLUGIN_DATA_QUERY_NOT_ALLOWED`. Báo cáo JSON tách riêng `pluginDataWarnings` (57) khỏi `errors` (0) của luồng Office; cần build/publish lại 2 plugin này ở đợt cài đặt kế tiếp.

## 5. Kết luận

**ĐẠT**: tất cả plugin phát triển được bật/ACTIVE, UI manifest đầy đủ, Office mở được tài liệu từ Employee trong tab mới và Office Storage hoạt động end-to-end; Office plugin theo đúng theme light/dark của Core (kể cả khi đổi theme lúc tài liệu đang mở); 0 console error thuộc luồng Office.

QA/QC Agent — 2026-12-04.
