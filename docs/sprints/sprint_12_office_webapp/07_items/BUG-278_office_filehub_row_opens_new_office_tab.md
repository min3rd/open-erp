# BUG-278: File Hub mở tài liệu bằng tab Office mới thay vì mở tại chỗ

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-278` |
| **Sprint** | Sprint 12 — `office-webapp` |
| **Loại** | UI / Navigation |
| **Mức độ** | `High` |
| **Trạng thái** | ✅ `Resolved` — QA `2026-12-04` (`qa-office-filehub-inplace.mjs` PASS) |
| **Owner** | Developer Agent |
| **Bằng chứng** | `evidence/office-filehub-inplace-report.json`, `evidence/integration-office-filehub-before-open-1440.png`, `evidence/integration-office-filehub-opened-in-place-1440.png`, `scripts/qa-office-filehub-inplace.mjs` |

---

## 1. Các bước tái lập

1. Mở Office WebApp (`/settings/apps/office-webapp?drawer=erp`).
2. Trong File Hub, bấm một dòng tài liệu.

## 2. Kết quả thực tế

- Dòng tài liệu gọi `openErpDocumentInNewTab` → `window.open('/settings/apps/office-webapp?docId=...')`.
- Trình duyệt mở **tab Office WebApp mới**, nhảy khỏi editor hiện tại dù người dùng đang ở trong chính Office.
- Danh sách “Gần đây” cũng mở tab mới khi bấm dòng.

## 3. Kỳ vọng

- Bấm dòng/Enter hoặc nút mở ở File Hub phải **nạp tài liệu vào editor hiện tại** và đóng drawer.
- Mở tab mới chỉ là hành động tường minh trong Context Menu (chuột phải) như chuẩn dữ liệu bảng.

## 4. Cách sửa

- `office-webapp.component.html`: dòng File Hub và nút hành động đổi sang `openErpDocument(item)`; `aria-label`/tooltip dùng `office.action.open`.
- `office-webapp.component.ts`: `openRecentItem` mở tại chỗ bằng `openErpById`; giữ `openRecentInNewTab` cho Context Menu.
- Bổ sung bảo vệ ở Core: `App.onFileLinkClick` bỏ qua anchor nằm trong mọi plugin host (`app-plugin-web-component-loader`, `app-plugin-module-federation-loader`, `app-plugin-contribution-outlet`, `app-plugin-slot`), không chỉ thẻ `op-*`.

## 5. Xác nhận

`qa-office-filehub-inplace.mjs` (seed tài liệu thật, mở `?drawer=erp`):
- Bấm dòng → `opens = 0` (không `window.open`), drawer đóng, `.op-word-page` xuất hiện, URL chỉ bỏ `drawer=erp`.
- Context Menu → “Mở trong tab mới” → tạo đúng 1 tab `?docId=...&version=2`.
- `result = PASS`, `errors = []`.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-04 | Ghi nhận từ phản hồi người dùng | Người dùng / QA |
| 1.0 | 2026-12-04 | Resolved: mở tại chỗ, context menu giữ tab mới; QA PASS | Developer / QA |
