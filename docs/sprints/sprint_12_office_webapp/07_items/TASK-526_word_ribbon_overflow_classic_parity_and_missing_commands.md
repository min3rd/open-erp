# TASK-526: Ribbon Responsive Overflow (`...`), đồng bộ Classic vs. Single-Line & khôi phục các lệnh/gallery còn thiếu

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-526` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin (Next Phase) |
| **Loại** | Task (Ribbon Architecture & Command Completeness) |
| **Ưu tiên** | `High` |
| **Trạng thái** | `Resolved` (chờ QA xác nhận) |
| **Phụ thuộc** | [BUG-209](./BUG-209_word_table_ribbon_split_buttons_noop_and_drawing_dump.md), [BUG-212](./BUG-212_word_ribbon_overflow_clipping_and_missing_home_controls.md) |
| **Owner** | Developer Agent |
| **Bằng chứng tham chiếu** | [word-audit-1280-home-light.png](../08_testing/evidence/word-audit-1280-home-light.png), [word-web-365-classic-ribbon.png](../08_testing/evidence/word-web-365-classic-ribbon.png), [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/04_TR-S12-004_word_365_web_audit_and_tickets.md) |

## 1. Mục tiêu

Xây dựng Ribbon Responsive chuẩn Office 365 Web (không cắt xén ở `1280px` hay khi mở panel trái/phải), đồng bộ đầy đủ tập lệnh Classic Ribbon cho mọi tab (kể cả `Table Layout` và `Insert > Online Video`), và hoàn chỉnh các gallery/dropdown đang thiếu hụt.

## 2. Phạm vi chi tiết

- **Responsive Overflow `...`**: Tự động tính chiều rộng khả dụng của `.op-ribbon-word` (dùng `ResizeObserver`), dồn các nút/nhóm thừa vào nút overflow `...` ở cuối Ribbon thay vì cắt tràn ngang âm thầm; luôn giữ cố định nút `Ribbon Display Options` ở mép phải.
- **Khôi phục `Insert > Online Video` (`W-A12`) & nút `Header & Footer` hợp nhất**: Thêm `video` vào `WORD_RIBBON.insert` và `WORD_SINGLE_LINE_RIBBON.insert` để hiển thị trực tiếp và tra cứu qua `Alt+Q`; thay nút `Header` đơn (ẩn `Footer` qua CSS) ở Single-Line Insert bằng menu gộp `Đầu trang & chân trang`.
- **Classic Ribbon đầy đủ & `tableLayout` & Ribbon Options**: Mở đầy đủ nhóm/lệnh `WORD_RIBBON` cho tất cả các tab khi chuyển sang Classic Ribbon (`Cover Page`, `Blank Page`, `Shapes`, `Icons`, `SmartArt`, `Chart`, `Text Box`, `Cross-Reference`, `Hyphenation`, `Bibliography`, `Captions`, `Index`, `Thesaurus`, `Restrict Editing`, `Print/Web Layout`, `Fullscreen`, v.v.); hỗ trợ `Table` ở cả mật độ Single-Line lẫn Classic và expose các lệnh sắp xếp/công thức `tableLayout` hoặc tích hợp vào menu bảng; bổ sung tùy chọn `Tự động điều chỉnh` (`Adjust automatically`) trong `ribbonOptions`.
- **Tách `Màu bảng (Table Color)` khỏi `Tô màu ô (Cell Shading)`**: Nút `tableColor` đổi màu Accent chủ đề cho các style bảng thay vì trùng hành vi với `cellShading`.
- **Làm giàu Gallery Caret**:
  - `Bullets` caret: Thư viện kiểu ký hiệu (chấm tròn đặc, tròn rỗng, vuông, kim cương, dấu tích) + `Checklist`.
  - `Numbering` caret: Thư viện định dạng (`1.`, `a.`, `A.`, `i.`, `I.`) + `Checklist`.
  - `Accept` / `Reject` caret: Bổ sung `Chấp nhận thay đổi này` / `Từ chối thay đổi này` bên cạnh `Tất cả` và xác nhận khi reject/accept all nếu cần.
  - `Select All` caret: Mở rộng `Chọn tất cả`, `Chọn văn bản có định dạng tương tự`.
- **Dọn mã chết & CSS offset cứng**: Loại bỏ dead `@case` / popover (`spacingMenu` hoặc hợp nhất khi kích hoạt trở lại, `stylePicker`, `tableStyleOptions`, `moreHome` sau khi hợp nhất), xóa các offset âm cứng cho nhãn tiếng Việt.

## 3. Tiêu chí nghiệm thu (AC)

- **AC-1**: Kiểm thử ở cả `1280×800`, `1440×900` và khi mở cả Nav Pane + Comment Pane cho kết quả `scrollWidth <= clientWidth` trên 100% tab (các nút tràn gom sạch vào menu `...`).
- **AC-2**: `Online Video`, `Line Spacing` (Single-Line Home), `More (...)` (Single-Line Home), `Header & Footer` hợp nhất, `Table Color` (đổi palette style bảng) và thư viện Bullet/Numbering hoạt động thực tế, có test E2E.
- **AC-3**: Sửa/xóa `hidden` CSS hacks và đảm bảo cả `vi` và `en` không bị rớt chữ/chồng lấn nút ở cả Light & Dark mode.


## 4. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: Responsive Ribbon Overflow (`scheduleRibbonOverflowMeasure` + nút `...`), Classic vs Single-Line parity (`Online Video`, `Line Spacing`, `More (...)`, `headerFooterMenu`, `Table Color`, Bullet/Numbering gallery và `applyTableStyle` giữ style ô tùy chỉnh, sửa CSS `hidden`).
- **Kiểm chứng**: Smoke tests `TASK-526` PASS (`npm run office:test` **568/568**); `qa-word-web-365-parity.mjs` (`ribbonOverflowCheck` `overflow: 0`, `classicOverflow: 0`, `spacingMenu: true`, `moreHome: true`, `overflowBtn: true`; `ribbonCommandCheck`) exit `0`; `office:ui:build` PASS. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
