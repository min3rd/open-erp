# BUG-218: Mobile `<= 640px` giữ tab chết không có công cụ sửa, Status Bar `32px` cắt nút `40px`, bảng 4 cột tràn viền trang; Ionic Viewer thiếu a11y & mất border bảng lồng

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-218` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-522](./TASK-522_word_multiformat_reader_and_rendering_parity.md), [TASK-523](./TASK-523_word_365_web_ui_and_interactions.md) |
| **Owner** | Developer Agent |
| **Người báo cáo** | QA Audit (`2026-11-26`) |
| **Bằng chứng** | [word-audit-mobile-390.png](../08_testing/evidence/word-audit-mobile-390.png), [word-web-365-mobile-390x844.png](../08_testing/evidence/word-web-365-mobile-390x844.png), [word-365-gap-audit-report.json](../08_testing/evidence/word-365-gap-audit-report.json) |

## 1. Mô tả lỗi & Tác động

Kiểm thử trực tiếp ở chế độ Mobile Web (`390×844 px`) và rà soát Ionic Mobile Viewer (`office-viewer.page.html`) phát hiện 5 lỗi thực tế:
1. **Tab Ribbon chết trên Web Mobile** ([word-audit-mobile-390.png](../08_testing/evidence/word-audit-mobile-390.png)): CSS ẩn toàn bộ `.op-ribbon-word` (`display: none`) cùng thanh tìm kiếm, bình luận, chế độ và chia sẻ, **nhưng vẫn để thanh tab 8 mục (`Tệp`, `Trang chủ`, `Chèn`, `Bảng`, `Bố cục`, `Tham chiếu`, `Xem`, `Trợ giúp`) hiển thị và bấm được**. Bấm bất kỳ tab nào (ngoài `Tệp`) chỉ chuyển gạch chân tab mà **không hiện công cụ nào**, khiến người dùng không thể Đậm/Nghiêng/Lưu/Xem bình luận trên Mobile Web.
2. **Status Bar Mobile bị cắt nút (`32px` chứa nút `40px`)**: `.op-shell-word .op-statusbar` đặt chiều cao cứng `height: 32px` trong khi các nút chạm `.op-status-btn` bắt buộc `height: 40px; min-height: 40px` (`mobileAudit.statusBtnClipped = true`).
3. **Bảng nhiều cột tràn viền trang & kẻ đầu/chân trang cắt ngang nội dung trên Mobile** ([word-web-365-mobile-390x844.png](../08_testing/evidence/word-web-365-mobile-390x844.png)): Khi chèn bảng 4 cột trên trang hẹp `390px`, bảng đâm xuyên qua viền phải khung giấy; hai đường kẻ đầu/chân trang (`margin/border` của header/footer rỗng) vắt ngang qua chữ của tiêu đề/nội dung.
4. **Title bar `48px` kết hợp `padding-top: env(safe-area-inset-top)` làm ép nén chiều cao trên thiết bị có notch/tai thỏ**.
5. **Ionic Mobile Viewer (`office-viewer.page.html`) còn thiếu sót chuẩn ERP & rendering**:
   - Nút Next/Prev của Excel/PPT/PDF thiếu `[attr.aria-label]` và `[title]`.
   - Ngõ xuất nested table bỏ sót truyền `borderless` và `tableBorders` → mất viền bảng lồng.
   - Dùng `[style.zoom]` không chuẩn trên `<article class="op-mv-word">` (kém tương thích WebKit/Firefox mobile).
   - Hiển thị thẳng mã lỗi nội bộ thô `<code>{{ error() }}</code>` ra giao diện người dùng.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/styles.css:3010-3022, 3059-3070`.
- `src/frontend/mobile/src/app/pages/office-viewer/office-viewer.page.html:24-28, 57-82, 165, 177`; `office-viewer.page.ts:80-87`.

## 3. Các bước tái hiện

1. Mở `sample.docx` ở viewport `390×844` (Chrome/Edge Device Emulation).
2. Chạm vào `Trang chủ`, `Chèn`, `Bảng` → quan sát thanh tab sáng chuyển đổi nhưng không hiện toolbar nào; kiểm tra chiều cao `.op-statusbar` (`32px`) vs `.op-status-btn` (`40px`).
3. Quan sát ảnh [word-web-365-mobile-390x844.png](../08_testing/evidence/word-web-365-mobile-390x844.png) để thấy bảng 4 cột tràn qua khung viền trang trắng và 2 đường kẻ đầu/chân trang đè ngang chữ.

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web & Mobile ERP

| Hạng mục | Thực tế | Kỳ vọng chuẩn |
| :--- | :--- | :--- |
| Tab & Ribbon trên Mobile Web | 8 tab bấm vào không hiện nút nào; mất hoàn toàn công cụ định dạng & bình luận | Hoặc mở compact toolbar cuộn ngang / drawer công cụ dưới tab vừa chạm, hoặc chỉ giữ các tab/nút có action thật |
| Status Bar Mobile | `32px` cắt xén nút `40px` | `min-height >= 44px` + safe-area bottom, không cắt vùng chạm |
| Bảng & Header/Footer hẹp | Bảng 4 cột tràn khỏi mép giấy; vạch header/footer cắt chữ | Wrapper bảng cuộn ngang gọn trong mép giấy; ẩn border header/footer rỗng trên màn hình nhỏ |
| Ionic Viewer | Thiếu aria-label, rớt `tableBorders` bảng lồng, dùng `style.zoom`, lộ raw error code | Đủ aria-label + title, truyền đủ context bảng lồng, dùng `transform: scale()`/`width`, hiện thông báo lỗi i18n |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Sửa `.op-statusbar` mobile đạt chiều cao `>= 44px` + `padding-top`/`min-height` với `env(safe-area-inset-top/bottom)` để không bao giờ cắt nút `40px`.
- **AC-2**: Bọc bảng trong container cuộn ngang nội bộ (`overflow-x: auto`) trên màn hình hẹp và ẩn vạch trang trí header/footer rỗng không có nội dung.
- **AC-3**: Giải quyết tab chết trên Web Mobile (hiển thị thanh công cụ nhanh / compact mobile ribbon khi chọn tab, hoặc chuyển sang thanh thao tác Mobile chuẩn Word Web).
- **AC-4**: Hoàn thiện a11y, context `tableBorders`/`borderless` của bảng lồng, thay `style.zoom`, và dịch mã lỗi i18n trong `office-viewer.page.html`.


## 6. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: Chuẩn hóa CSS mobile (`styles.css`: compact ribbon hỗ trợ mọi tab active trên `<= 640px`, `.op-statusbar` `min-height: calc(44px + env(safe-area-inset-bottom))`, bảng cuộn ngang nội bộ không phá khung trang) và hoàn thiện `office-viewer.page.{html,ts}` (signal cho `pdfBase`/outline/search, CSS transform thay `style.zoom`, i18n mã lỗi thân thiện, `tableBorders`/`borderless` trên `WordNestedTable`).
- **Kiểm chứng**: `qa-word-web-365-parity.mjs` trên viewport Mobile `390x844` đạt `overflow: 0`, `visibleBtnCount: 19`, `minTouchH: 40`, `minTouchW: 40`, `0` lỗi console; smoke `TASK-532 docx parser populates borderless and tableBorders on WordNestedTable` PASS (**568/568**); `npm run mobile:build` & `npm run office:ui:build` PASS; `npm run i18n:check:strict` `0` missing trên Web & Mobile. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
