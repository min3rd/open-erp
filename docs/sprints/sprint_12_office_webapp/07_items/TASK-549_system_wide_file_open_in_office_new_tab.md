# TASK-549: Deep-link mở tệp, File Hub & Tab mới cho mọi tệp trong hệ thống

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-549` |
| **Thuộc Feature** | [FEAT-53](./FEAT-53_system_wide_file_open_in_office_new_tab.md) |
| **Loại** | Frontend integration (Office WebApp + shared + Employee) |
| **Ưu tiên** | High |
| **Trạng thái** | ✅ `Done` — QA `2026-12-03` ([TR-S12-013](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md)) |
| **Phụ thuộc** | `TASK-473`, `TASK-477` |
| **Owner** | Developer Agent / QA Agent |

> **Cập nhật 2026-12-04:** nút “Mở bằng Office” riêng trong Employee đã được thay bằng component dùng chung `<app-file-row>` (`TASK-550`) với hành động icon-only + tooltip; File Hub mở tại chỗ thay vì tab mới (`BUG-278`).

---

## 1. Kết quả bàn giao

1. Hợp đồng deep-link dùng chung trong `@shared/office`:
   - `?docId=<office-doc-id>&version=<n>` — tài liệu trong kho Office.
   - `?fileUrl=<same-origin-url>&fileName=<name>` — tệp từ plugin khác (Employee Documents).
   - Giữ router base (ví dụ `/erp/settings/apps/office-webapp`).
2. Office WebApp:
   - File Hub (`drawer=erp`) liệt kê toàn bộ tài liệu tenant (filter/sort/column/page trên URL).
   - Nhấn dòng hoặc nút “mở tab mới” gọi `window.open` tới deep-link; tab hiện tại giữ nguyên bản nháp.
   - `?fileUrl` tải tệp cùng origin bằng `HttpClient` với phiên người dùng, kiểm tra allowlist phần mở rộng và giới hạn 25 MB.
3. Employee Documents:
   - Nút **Mở bằng Office** cho tệp Word/Excel/PDF, chỉ hiện khi `ui-manifest` có screen `office-webapp`.
   - Lấy signed URL hiện có rồi mở tab mới; không gọi REST API Office.
4. i18n 13 locale cho nhãn File Hub, tab mới, Employee action.

## 2. FR

| Mã | Yêu cầu |
| :--- | :--- |
| 549-F01 | `buildOfficeOpenUrl` hỗ trợ `docId`/`version` và `fileUrl`/`fileName`, giữ base path. |
| 549-F02 | `openOfficeTarget` mở `_blank` với `noopener`; trả `false` khi popup bị chặn. |
| 549-F03 | File Hub nhấn dòng mở tab mới; context menu có “Mở tại đây” và “Mở trong tab mới”. |
| 549-F04 | Recent ERP item mở tab mới; item local giữ hành vi chọn tệp. |
| 549-F05 | `?drawer=erp` khôi phục File Hub sau F5/Back/Forward. |
| 549-F06 | `?fileUrl` chỉ chấp nhận `http/https` cùng origin; chặn file ngoài allowlist; giới hạn 25 MB. |
| 549-F07 | Employee Documents chỉ hiện nút khi plugin Office active và tệp thuộc allowlist. |
| 549-F08 | Không thay đổi dữ liệu/draft của tab hiện tại khi mở tab mới. |
| 549-F09 | Core bắt click link tệp Office cùng origin (`App.onFileLinkClick`), bỏ qua `download`/modifier/custom element `op-*`, hỗ trợ `data-office-ignore`. |

## 3. Acceptance checklist

- [x] AC-549-01 File Hub hiển thị tài liệu tenant (mock API QA) và URL `drawer=erp`.
- [x] AC-549-02 Click dòng File Hub tạo URL `…?docId=doc-1&version=2` trong tab mới.
- [x] AC-549-03 Deep-link `?docId` mở đúng 2 trang PDF trong tab mới.
- [x] AC-549-04 Deep-link `?fileUrl` mở đúng tệp cùng origin.
- [x] AC-549-05 Allowlist chặn ảnh/zip; 7 ca unit test shared PASS.
- [x] AC-549-06 0 `console.error`; Office/Employee build PASS.
- [x] AC-549-07 Nút Employee ẩn/hiện theo `ui-manifest` (code + build; xem TR-S12-013 mục 3).
- [x] AC-549-08 Link tệp Office trong Core được intercept; helper `officeTargetFromLink` 1 ca unit test; Core build PASS.

## 4. Bằng chứng

| File | Nội dung |
| :--- | :--- |
| [`qa-office-open.mjs`](../../../../plugins/office-webapp/web/scripts/qa-office-open.mjs) | QA deep-link, File Hub, tab mới |
| [`office-open-in-new-tab.json`](../08_testing/evidence/office-open-in-new-tab.json) | Kết quả đo |
| `office-open-linked-file-1440.png` | Mở tệp bằng `fileUrl` |
| `office-file-hub-1440.png` | File Hub toàn hệ thống |
| `office-open-docid-tab-1440.png` | Deep-link `docId` trong tab mới |
| `src/frontend/shared/office/office-open.ts` | Hợp đồng URL dùng chung |
| `plugins/employee/web/src/app/employee-screen.component.*` | Nút “Mở bằng Office” |

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-03 | Triển khai deep-link, File Hub tab mới, tích hợp Employee Documents | Chủ dự án; TR-S12-013 |
