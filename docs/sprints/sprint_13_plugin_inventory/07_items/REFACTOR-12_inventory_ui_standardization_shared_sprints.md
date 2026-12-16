# [REFACTOR-12] Chuẩn hóa toàn bộ giao diện plugin inventory theo `@shared` và pattern các sprint

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / sprint nguồn | REFACTOR-12 / Sprint 13 (reopen 2026-12-15) / Sprint 13 (`feat/sprint-13-plugin-inventory`) |
| Severity / trạng thái | **High** (scope rework bắt buộc của yêu cầu người dùng; chặn nghiệm thu) / **Done — QA retest Pass tại TR-S13-001 3.1; PM đối soát 2026-12-16** |
| Reporter / owner-agent | `sdlc-pm` / `sdlc-developer` (design bởi `sdlc-architect` DES-UI 0.2) |
| AC / dependency | AC-03, AC-04, AC-05, AC-06, AC-07, AC-08, AC-10, AC-11, AC-15, AC-18, AC-19, AC-20 / BUG-348, BUG-349, BUG-351 |
| Môi trường | Baseline `e1b88749` + working tree; rebuild Angular bundle + backend inprocess QA, PG/Redis thật |

## 1. Mục tiêu refactor

Làm lại giao diện `plugins/inventory/web/**` cho đồng nhất với các sprint trước (catalog/employee/attendance/workflow/office-webapp) và DES-UI-S13-001 0.2, **không đổi scope/AC** `CONF-S13-001` 1.0:

1. **Shell:** bỏ `inventory-topbar` + `app-language-switcher` trùng Core host; giữ điều hướng nội bộ dạng thanh/tab nhất quán (dùng `app-section-nav`/`app-tab-strip`/`app-filter-strip` theo DES-UI 0.2), responsive cuộn ngang không tràn; không render trùng chrome; context menu dùng `app-context-menu`.
2. **Bộ control dùng chung:** chuyển toàn bộ input/select/textarea/button/toggle sang `app-sharp-input`, `app-sharp-select`, `app-sharp-textarea`, `app-sharp-button`, `app-sharp-toggle` (truyền `inputId`/`buttonId`/`label`/`placeholder` rõ ràng, `shape="sharp"`, `size="sm"`); tab dùng `app-tab-strip`/`app-filter-strip`; bảng dùng `app-table`, `app-table-columns`, `app-pagination`, `app-badge`, `app-skeleton`, `app-icon`; giữ sticky header/footer chỉ scroll tbody.
3. **Layout nhất quán:** header màn hình gọn (tiêu đề + icon tooltip + action buttons), filter row dạng grid/wrap như catalog/employee, vùng bảng `min-h-0 flex-1`, footer dính; mật độ `text-xs`, `p-1.5`/`p-2`, `gap-1`/`gap-2`, không banner/subtitle dài; theme mặc định sharp; responsive Desktop ≥1280 và Mobile 390×844; touch target plugin-owned ≥40px trên mobile; bỏ CSS override toàn cục gây phình checkbox/control trên desktop.
4. **Drawer/route state:** giữ 100% route-driven state (filter/sort/page/size/drawer/tab/order/hidden), drawer xếp chồng, footer drawer chỉ layout; mọi form trong drawer dùng shared control và stable `inputId`/`buttonId`; không Modal.
5. **i18n/Zero-Emoji/stable ID:** mọi nhãn/placeholder/tooltip/aria-label/badge enum dùng `TranslatePipe`/`I18nService` với key `vi/en` parity; tiếng Việt có dấu đầy đủ; 0 emoji; giữ/đặt `id` ASCII kebab-case ổn định cho mọi phần tử tương tác/dữ liệu theo DES-UI §4.
6. **Không mở scope ngoài P0** trừ khi DES-UI 0.2/PM chốt: không tự thêm thư viện, không `.spec.ts`, không gọi native `fetch()`, không đổi endpoint/DTO backend trái DES-API; nếu phát hiện lỗi backend thật trong lúc test thì tạo BUG riêng cho PM.

## 2. Gói việc & write scope

- Owner: `sdlc-developer`; design input: DES-UI-S13-001 0.2 (Architect cập nhật trước khi code).
- Files: `plugins/inventory/web/src/**` (template/TS/CSS/i18n), `plugins/inventory/plugin.json` (title key theo DES-UI 0.2), Core dictionaries `src/frontend/web/public/i18n/**`, `src/frontend/mobile/public/i18n/**` cho title key, và rebuild `plugins/inventory/src/main/resources/META-INF/resources/**` (artifact sinh ra, không sửa tay ngoài i18n sync cần thiết).
- Không sửa `src/frontend/shared/**` trừ khi Architect cập nhật thiết kế/chấp thuận bằng văn bản trong item; không commit/push.

## 3. Điều kiện bàn giao / kiểm chứng

- `npm run inventory:ui:build` BUILD SUCCESS, không vượt budget; `find plugins/inventory/web -name '*.spec.ts'` rỗng; grep 0 `fetch(`, `template:`, `console.error`, emoji.
- Backend suite vẫn Pass trên PostgreSQL/Redis thật: `mvn -f plugins/pom.xml -pl inventory -Dtest=... test` hoặc lệnh module-only phù hợp (ghi log); rebuild bundle backend QA chứa bundle UI mới; chạy được web + backend để QA test.
- Handoff qua PM ghi baseline/commit/working tree, file đổi, lệnh đã chạy/chưa chạy, giới hạn; QA chỉ bắt đầu khi có bundle mới thực sự được phục vụ.
