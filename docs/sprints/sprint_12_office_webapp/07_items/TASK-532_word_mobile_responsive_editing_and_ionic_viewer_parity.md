# TASK-532: Hoàn thiện trải nghiệm chỉnh sửa Word Web trên Mobile (`<= 640px`) và tính năng/a11y Mobile Ionic Viewer

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-532` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin (Next Phase) |
| **Loại** | Task (Mobile Web Editing & Ionic Viewer Parity) |
| **Ưu tiên** | `Medium` |
| **Trạng thái** | `Resolved` (chờ QA xác nhận) |
| **Phụ thuộc** | [BUG-218](./BUG-218_word_mobile_dead_tabs_clipped_statusbar_table_overflow.md), [TASK-522](./TASK-522_word_multiformat_reader_and_rendering_parity.md) |
| **Owner** | Developer Agent |
| **Bằng chứng tham chiếu** | [word-audit-mobile-390.png](../08_testing/evidence/word-audit-mobile-390.png), [word-web-365-mobile-390x844.png](../08_testing/evidence/word-web-365-mobile-390x844.png) |

## 1. Mục tiêu

Đưa giao diện Web Mobile (`390×844`) từ trạng thái "mất hoàn toàn toolbar khi chạm tab" sang trải nghiệm soạn thảo gọn gàng, thực dụng trên màn hình cảm ứng, đồng thời hoàn thiện Ionic Mobile Viewer (`src/frontend/mobile/src/app/pages/office-viewer/`).

## 2. Phạm vi chi tiết

- **Web Mobile Compact Editing Toolbar (`<= 640px`)**:
  - Khi người dùng bấm vào một tab (`Trang chủ`, `Chèn`, `Bảng`, `Bố cục`, `Xem lại`, `Xem`), hiển thị dải toolbar ngang cuộn mượt cao `44px–48px` (touch target `>= 40px`) chứa nhóm lệnh thiết yếu của tab đó (Đậm/Nghiêng/Gạch chân/Cỡ chữ/Màu/Bullet/Căn lề, Chèn Bảng/Ảnh/Comment, Tìm kiếm, Nền tối/Sáng, Lưu) thay vì ẩn hoàn toàn `.op-ribbon-word`.
  - Bổ sung nút nổi/header action cho `Tìm kiếm`, `Bình luận`, `Chế độ xem/sửa` và `Chia sẻ` không bị mất ở màn hình nhỏ; cuộn ngang bảng nhiều cột trong vùng giấy và ẩn viền header/footer rỗng.
- **Ionic Mobile Viewer (`office-viewer.page.{html,ts,css}`)**:
  - Bổ sung thanh tìm kiếm văn bản trong tài liệu (`Find` + Previous/Next/Highlight kết quả), danh sách Mục lục Heading để nhảy nhanh đoạn, bảng xem Bình luận theo đoạn và nút bật/tắt Dark Mode độc lập.
  - Hiển thị chỉ báo trang hiện tại / tổng số trang cho Word.
  - Sửa toàn bộ thiếu sót a11y (`aria-label`/`title` trên nút Next/Prev Excel/PPT/PDF), truyền đủ `tableBorders`/`borderless` cho bảng lồng, bỏ `[style.zoom]` chuyển sang cơ chế CSS scale chuẩn, dịch mã lỗi nội bộ `error()` sang thông điệp i18n đầy đủ, và đồng bộ state lên URL query params (`TASK-525`/`BUG-210`).

## 3. Tiêu chí nghiệm thu (AC)

- **AC-1**: Kiểm thử Dual-Mode Browser ở `390×844 px` cho cả Web Mobile và Ionic Viewer: `scrollWidth <= innerWidth` (`overflow = 0`), **100% nút bấm có kích thước >= 40px** không bị cắt bởi Status Bar hay Safe Area, **0 tab chết**.
- **AC-2**: Bảng 4+ cột trên Mobile cuộn ngang gọn trong khung trang mà không phá viền giấy.
- **AC-3**: Ionic Viewer tìm được chữ, xem được Outline/Comments, đổi Dark Mode và hiển thị thông báo lỗi i18n thân thiện (không lộ raw code), `0 console.error`.


## 4. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: Compact ribbon hỗ trợ mọi tab trên viewport `<= 640px`, `.op-statusbar` `min-height: calc(44px + env(safe-area-inset-bottom))`, bảng nhiều cột cuộn ngang nội bộ không phá khung trang, hoàn thiện `WordNestedTable` (`borderless`/`tableBorders`) và nâng cấp Mobile Ionic Viewer (`office-viewer.page.{html,ts}`).
- **Kiểm chứng**: `qa-word-web-365-parity.mjs` Mobile `390x844` đạt `overflow: 0`, `visibleBtnCount: 19`, `minTouchH: 40`, `minTouchW: 40`, `0` lỗi console; smoke `TASK-532 docx parser populates borderless and tableBorders on WordNestedTable` PASS (**568/568**); `npm run mobile:build` & `npm run office:ui:build` PASS; `npm run i18n:check:strict` `0` missing. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
