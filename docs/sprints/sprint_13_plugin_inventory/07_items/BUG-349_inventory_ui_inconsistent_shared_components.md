# [BUG-349] Giao diện plugin inventory không đồng nhất với các sprint khác

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / sprint nguồn | BUG-349 / Sprint 13 (reopen 2026-12-15) / Sprint 13 (`feat/sprint-13-plugin-inventory`) |
| Severity / trạng thái | **High** (giao diện lệch chuẩn hệ thống, người dùng từ chối nghiệm thu) / **Done — QA retest Pass tại TR-S13-001 3.1; PM đối soát 2026-12-16** |
| Reporter / owner-agent | `sdlc-pm` (suspect từ yêu cầu người dùng, đối chiếu code/DES/screens) / `sdlc-developer` |
| AC / dependency | AC-18, AC-19, AC-20 / DES-UI-S13-001 0.2, REFACTOR-12, BUG-351 |
| Môi trường | So sánh code + runtime với `plugins/catalog`, `plugins/employee`, `plugins/workflow`, `plugins/attendance`, `src/frontend/shared/**`; baseline `e1b88749` + working tree |

## 1. Hiện tượng và bằng chứng

So sánh `plugins/inventory/web/**` với các plugin sprint trước (catalog 05, employee 07, attendance 09, workflow, office-webapp 12) và `@shared`:

1. **Không dùng bộ component dùng chung bắt buộc** trong khi DES-UI-S13-001 §5 và các sprint khác dùng:
   - Inventory dùng `<input>`, `<select>`, `<button>` native + class rời trong `inventory-data-view.component.html`, `inventory-list-screen.component.html`, `inventory-audit-drawer.component.html`; **không** dùng `app-sharp-input` (`inputId`), `app-sharp-select` (`inputId`), `app-sharp-button` (`buttonId`, `shape="sharp"`, `size="sm"`), `app-sharp-toggle`, `app-tab-strip`, `app-filter-strip`.
   - Ví dụ: catalog dùng `app-sharp-input/select/button`, header + filter grid; employee/workflow dùng `app-sharp-button`, `app-sharp-input`, `app-sharp-select`, `app-sharp-toggle`, `app-badge`, `app-drawer`; inventory dùng control thô không đồng nhất token/theme/shape.
2. **Chrome trùng lặp, khác các plugin khác:**
   - `inventory-plugin-shell.component.html` render thêm `inventory-topbar` + `app-language-switcher` và `app-section-nav` bên trong plugin, trong khi Core host `settings-layout` đã có `app-topbar` (ngôn ngữ/theme/user menu) + sidebar menu. Các plugin catalog/employee/attendance/organization/workflow chỉ render nội dung + `app-context-menu`.
   - Hậu quả trên ảnh cũ: 2 bộ chuyển ngôn ngữ trên cùng màn hình (Core topbar + plugin topbar), sidebar hiển thị raw key `inventory.section.title`.
3. **CSS override phá mật độ/khả dụng:** `plugins/inventory/web/src/styles.css` đặt `.inventory-embed button/input/select/a { min-height:2.5rem; min-width:2.5rem }` cho **mọi viewport**, khiến checkbox lọc (`h-4 w-4`) phình thành ô vuông lớn, toolbar/header cao bất thường trên Desktop, lệch mật độ `text-xs`/`p-1`/`p-2` của các sprint khác. Trên Mobile ảnh cũ vẫn bố cục kiểu desktop bị ép nhỏ, không tối ưu 390×844.
4. **Layout/màn hình không theo pattern chung:** không có header màn hình thống nhất (tiêu đề + icon tooltip + action buttons) như employee/workflow/catalog; toolbar trộn tiêu đề + filter + action không phân vùng rõ; bảng dùng `app-table` nhưng footer tự dựng và hiển thị `{count}`/`{total}` thô (xem BUG-351); drawer form dùng control thô; tab thường không dùng `app-tab-strip`.
5. **Khác biệt trạng thái/visual:** badge/status, khoảng cách form, kích thước nút, kiểu viền/bo góc cạnh không đồng nhất với theme mặc định `SHARP` và chuẩn `@shared`; người dùng phản ánh giao diện "chưa đồng nhất với các sprint khác".

## 2. Expected / Actual

- **Expected:** Toàn bộ màn hình inventory dùng chung design system/component `@shared`, bố cục và mật độ nhất quán với các plugin sprint 05/07/09/12; không chrome trùng lặp; responsive Desktop/Mobile đạt `overflow=0`, touch ≥40px trên mobile, 0 `console.error`.
- **Actual:** Control native tự dựng, chrome trùng lặp, CSS override làm lệch mật độ, bố cục không đồng nhất với các sprint khác.

## 3. Phạm vi sửa (write scope)

- `plugins/inventory/web/src/app/inventory-plugin-shell.component.{ts,html}`, `plugins/inventory/web/src/styles.css`.
- `plugins/inventory/web/src/app/components/**`, `screens/**`, `core/**` (UI/template/state).
- Cập nhật DES-UI 0.2 trước khi code (Architect) cho pattern component/layout/ID; giữ route-driven state + stable ID.
- Không sửa shared ngoài nhu cầu thực sự được Architect/PM duyệt; không dùng thư viện ngoài; không `.spec.ts`.

## 4. Cách kiểm chứng / điều kiện Done

- Không còn control native tự dựng cho form/filter/action trong inventory UI (trừ trường hợp được DES-UI 0.2 miễn trừ có lý do).
- Shell không còn topbar/language switcher trùng Core; nav nội bộ hoạt động và có nhãn tiếng Việt có dấu.
- QA Dual-Mode trên dữ liệu thật: ảnh từng bước các luồng; `overflow=0`; touch ≥40px trên mobile; 0 `console.error`; so sánh trực quan với catalog/employee/workflow.
- QA retest Pass trong `TR-S13-001` canonical, PM đối soát gate 09.
