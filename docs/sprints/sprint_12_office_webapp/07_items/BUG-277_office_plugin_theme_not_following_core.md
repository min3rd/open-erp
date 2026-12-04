# BUG-277: Office plugin không theo theme light/dark của Core layout

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-277` |
| **Sprint** | Sprint 12 — `office-webapp` |
| **Loại** | UI / Theme integration |
| **Mức độ** | `High` |
| **Trạng thái** | ✅ `Resolved` — QA xác nhận `2026-12-04` (`qa-plugin-office-theme.mjs` PASS, 0 console error) |
| **Owner** | Developer Agent |
| **Bằng chứng** | [TR-S12-016](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md), `evidence/plugin-office-theme-report.json`, `evidence/integration-office-theme-*.png`, `scripts/qa-plugin-office-theme.mjs` |

---

## 1. Môi trường

- Core Web đang ở theme **dark**; plugin Office mở trong Core shell (`/settings/apps/office-webapp`) qua Web Component host.
- Edge headless CDP, viewport `1440×1000`; tenant `integration-office`.
- Plugin runtime `office-webapp` 1.0.0 (Docker), backend `:8088`, web `:4200`.

## 2. Các bước tái lập

1. Đăng nhập Core, bật theme **Tối** ở user menu.
2. Mở `/settings/apps/office-webapp`.
3. Quan sát titlebar, màn hình bắt đầu, File Hub và tài liệu Word.

## 3. Kết quả thực tế

- Host có truyền thuộc tính `theme` nhưng component Office không khai báo `@Input() theme`, nên bỏ qua.
- Titlebar, màn hình bắt đầu, card ứng dụng, File Hub và khung tài liệu vẫn dùng nền sáng (`#fff`, `#f3f2f1`) trong khi Core layout tối.
- Đổi theme khi plugin đang mở không có tác dụng vì `PluginContextService` đọc `document.documentElement.classList` trong `computed()` (không reactive).

## 4. Kỳ vọng

- Office plugin phản chiếu theme Core ở mọi bề mặt: titlebar, start, File Hub/drawer, Word/Excel chrome và trang tài liệu.
- Đổi light/dark khi tài liệu đang mở phải cập nhật ngay, không reload và không mất nội dung.
- Không đổi màu nội dung tài liệu theo cách phá fidelity: Word page dùng nền tối `#292929` với chữ đã tăng tương phản, light trả lại `#fff`.

## 5. Phạm vi ảnh hưởng

- `plugins/office-webapp` (component + styles) và host contract `theme` dùng chung cho mọi plugin.
- Core Web và Core Mobile `PluginContextService` (theme truyền cho plugin).

## 6. Nguyên nhân & cách sửa

- **Nguyên nhân 1:** Office component thiếu input `theme`; asset CSS chỉ có rule host-dark cho root, thiếu rule cho titlebar/start/table/File Hub.
- **Nguyên nhân 2:** `PluginContextService.context` là `computed()` nhưng đọc DOM class trực tiếp, không phụ thuộc signal nào của theme nên không phát lại khi người dùng đổi theme.
- **Sửa:**
  - `ThemeService`: thêm signal `systemDarkSignal` + `computed isDark` (resolve `SYSTEM` theo OS), dùng cho `applyTheme`.
  - Core Web/Mobile `PluginContextService`: lấy `theme` từ `ThemeService.isDark()` để context phát lại khi đổi theme; loader set lại thuộc tính `theme` trên custom element.
  - Office component: thêm `@Input() set theme`, signal `hostTheme`, effect đồng bộ `wordChromeDark`/`wordDark`, class `op-host-dark` trên root.
  - `styles.css`: bổ sung rule dark cho titlebar/command search, start header/emblem/drop hint, bảng recent, File Hub drawer/input/item.
- **Xác nhận:** `qa-plugin-office-theme.mjs` → start light/dark, File Hub dark `rgb(37,36,35)`, Word page `rgb(41,41,41)` ↔ `rgb(255,255,255)` khi toggle live, `sameDocument=true`, `result=PASS`, `errors=[]`.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-04 | Ghi nhận từ phản hồi người dùng trong live integration | Người dùng / QA |
| 1.0 | 2026-12-04 | Resolved: host-dark theme + theme reactive ở Core Web/Mobile, QA PASS | Developer / QA |
