# TASK-550: Component hiển thị tệp dùng chung + nút mở Office icon-only

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-550` |
| **Sprint** | Sprint 12 — `office-webapp` |
| **Loại** | Shared UI / Refactor |
| **Mức độ** | `High` (yêu cầu trực tiếp của chủ dự án) |
| **Trạng thái** | ✅ `Done` — `2026-12-04` |
| **Owner** | Developer Agent |
| **Bằng chứng** | `src/frontend/shared/components/file-row/`, `qa-plugin-office-integration.mjs` (PASS), `integration-employee-office-action-1440.png` |

---

## 1. Mục tiêu

- Mọi plugin hiển thị tệp qua **một component dùng chung**; component tự quyết định mở bằng Office khi plugin Office đang bật.
- Không plugin nào phải tự thêm nút “Mở bằng Office”, tự mở tab, tự resolve signed URL.
- Nút hành động **chỉ dùng icon + tooltip**, không label dài làm vỡ bố cục.

## 2. Thiết kế

`src/frontend/shared/components/file-row/file-row.component.*` (`<app-file-row>`):

| Input/Output | Ý nghĩa |
| :--- | :--- |
| `fileName` (required) | Tên tệp kèm phần mở rộng; dùng để quyết định Office. |
| `meta` | Dòng phụ (loại tài liệu · phiên bản). |
| `fileUrl` | URL tệp cùng origin (signed URL). |
| `docId` + `version` | Deep link `?docId/&version` của Office storage. |
| `downloadUrl` | URL tải trực tiếp. |
| `resolveUrl` | Hàm trả `Observable<string>` để lazy lấy signed URL sau click (giữ user-gesture cho popup). |
| `showDownload` | Hiện nút tải (icon-only). |
| `downloadRequested` | Phát khi không có URL tải; plugin xử lý. |
| `<ng-content>` | Chèn badge/trạng thái giữa tên tệp và cụm nút. |

Hành vi:
1. `PluginHostService.screens()` có `office-webapp` **và** đuôi tệp hỗ trợ → nút `external-link` mở Office tab mới (resolve URL sau click nếu cần).
2. Không có Office → tải tệp (nếu có URL) hoặc phát `downloadRequested`.
3. Nút `download` icon-only, tooltip `SHARED_FILE_DOWNLOAD`.

## 3. Áp dụng

- `plugins/employee` tab Tài liệu (drawer nhân viên + “Tài liệu của tôi”) thay toàn bộ card thủ công bằng `<app-file-row>`; hai nút chữ “Mở bằng Office”/“Tải xuống” được thay bằng icon + tooltip.
- Sửa luôn nhãn loại tài liệu sai namespace (`PLUGIN_EMPLOYEE_ENUM_CONTRACT` → `PLUGIN_EMPLOYEE_DOC_CONTRACT`).
- Thêm key i18n `SHARED_FILE_OPEN_IN_OFFICE`, `SHARED_FILE_DOWNLOAD` cho 13 ngôn ngữ Web + Mobile.

## 4. Kiểm chứng

- `employee-plugin` build PASS; Core Web + Mobile build PASS; `office:test` 659/659.
- `qa-plugin-office-integration.mjs`: nút icon-only vẫn mở Office tab mới, Word render đúng; `result=PASS`, `errors=0`.
- Ảnh: `integration-employee-office-action-1440.png` (icon 40px mobile/32px desktop, tooltip có nhãn i18n).

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-04 | Tạo từ yêu cầu chủ dự án | Người dùng |
| 1.0 | 2026-12-04 | Done: shared `<app-file-row>`, icon-only actions, Employee áp dụng, QA PASS | Developer / QA |
