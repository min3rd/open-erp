# BUG-210: Trạng thái xem, Navigation, Zoom, Ruler và 25+ Drawer mất sạch khi F5 hoặc Back/Forward (vi phạm chuẩn Route-Driven State)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-210` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-523](./TASK-523_word_365_web_ui_and_interactions.md), [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Developer Agent |
| **Người báo cáo** | QA Audit (`2026-11-26`) |
| **Bằng chứng** | [word-365-gap-audit-report.json](../08_testing/evidence/word-365-gap-audit-report.json), [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/04_TR-S12-004_word_365_web_audit_and_tickets.md) |

## 1. Mô tả lỗi & Tác động

Trình soạn thảo Word Web (và Mobile Ionic Viewer) vi phạm trực tiếp ràng buộc nền tảng **Route-Driven State** của dự án (`AGENTS.md` quy chuẩn #31): gần như toàn bộ trạng thái UI đang được giữ thuần trong `signal()` cục bộ thay vì đồng bộ hai chiều lên URL Query Params. Chỉ riêng `?tab=` được ghi thủ công một chiều qua `history.replaceState`, nhưng hoàn toàn không lắng nghe `popstate` (Back/Forward bị gãy) và mọi trạng thái khác (`view`, `mode`, `nav`, `zoom`, `ruler`, `dark`, `ribbon`, 25+ `drawer`) đều biến mất hoàn toàn khi người dùng bấm F5 hoặc chia sẻ URL.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/office-webapp.component.ts:1-6, 193-200, 238-280, 667-675, 10310-10323`:
  - Không inject Angular `Router` và `ActivatedRoute`, không xử lý sự kiện `popstate`.
  - Hàm `setTab()` (`667-675`) chỉ cập nhật `?tab=` qua `window.history.replaceState`.
  - Tham số `?mode=view` chỉ được đọc một lần lúc khởi tạo (`line 272`), không cập nhật ngược lại khi đổi chế độ `Editing`/`Suggesting`/`Viewing`.
  - Hoàn toàn không ghi/đọc trên URL các trạng thái: `readingView`, `immersive`, `webLayout`, `separatePages`, `wordChromeDark`, `wordDark`, `ribbonMode`, `rulerOpen`, `zoom`, `navPaneOpen`, `navTab`, `findQuery`, và toàn bộ 25+ panel/drawer bên phải (`commentsOpen`, `revisionsOpen`, `infoOpen`, `erpOpen`, `shareOpen`, `settingsOpen`, `formatOpen`, `layoutOpen`, `pageSetupOpen`, `headerFooterOpen`, `notesPanelOpen`, `citationsOpen`, `tocOpen`, `equationOpen`, `inkOpen`, `mailMergeOpen`, `indexOpen`, `formatPictureOpen`, `spellOpen`, `wordCountOpen`, `accessOpen`, `helpOpen`).
- `src/frontend/mobile/src/app/pages/office-viewer/office-viewer.page.ts:53-56, 80-87`:
  - Chỉ đọc `docId` và `version` khi mở trang; các signal `zoom`, `sheetIndex`, `slideIndex`, `pdfPage` đều là state cục bộ, mất khi reload hoặc điều hướng.

## 3. Các bước tái hiện

1. Mở tài liệu Word, chuyển sang tab `Xem`, bật `Điều hướng` (tab Tìm kiếm + gõ `"Sprint"`), bật `Nền tối`, đổi Zoom sang `120%`, tắt `Thước`, hoặc mở drawer `Bình luận`.
2. Quan sát URL trên thanh địa chỉ: chỉ hiển thị `?tab=view` (`urlAfterDarkNavView: "?tab=view"`).
3. Nhấn **F5** hoặc bấm nút **Back/Forward** của trình duyệt.

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web & ERP

| Thao tác | Thực tế | Kỳ vọng |
| :--- | :--- | :--- |
| Chuyển tab + Back/Forward | URL đổi `?tab=...` nhưng nút Back/Forward của trình duyệt không chuyển lại tab/drawer | Đồng bộ 2 chiều với URL (`?tab=`, `?drawer=`, `?nav=`, `?q=`, `?view=`, `?mode=`, `?zoom=`, `?ruler=`, `?dark=`, `?ribbon=`) |
| F5 Reload khi đang mở Drawer / Nav / Dark / Zoom | Toàn bộ panel, chế độ xem, zoom, tìm kiếm và dark mode reset về mặc định | F5 khôi phục chính xác chế độ xem, zoom, drawer, navigation tab và trạng thái mở (trong khả năng tài liệu ERP hoặc URL params hiện tại) |
| Mobile Ionic Viewer | Mất `zoom`/`sheet`/`slide`/`pdfPage` khi F5 | Đồng bộ query params tương ứng của viewer trên URL |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Đồng bộ 2 chiều mọi trạng thái điều hướng/hiển thị (`tab`, `mode`, `view`, `nav`, `navTab`, `find`, `zoom`, `ruler`, `dark`, `bg`, `ribbon`, `drawer`) lên URL Query Params qua Router / `history` chuẩn (có `popstate` + hỗ trợ khi chạy độc lập lẫn nhúng shell).
- **AC-2**: Hỗ trợ khôi phục trạng thái cho cả `OfficeWebappComponent` và Mobile `OfficeViewerPage` khi reload (F5) và khi bấm Back/Forward.
- **AC-3**: Bổ sung kiểm thử E2E trình duyệt: bật các trạng thái trên → kiểm tra URL → F5 / Back / Forward → xác nhận khôi phục đúng.

## 6. Kết quả sửa (Developer Agent, 2026-11-27)

| AC | Cơ chế trong mã | Bằng chứng E2E |
| :--- | :--- | :--- |
| AC-1 | `applyUrlState(params)` + `syncUrlState()` (gọi trong `effect`) đồng bộ 2 chiều `tab`, `mode`, `nav`, `navTab`, `find`, `zoom`, `ruler`, `dark` (alias `bg`), `ribbon`, `drawer`; giá trị mặc định bị xoá khỏi URL, mọi thay đổi dùng `history.replaceState`; `@HostListener('window:popstate')` đọc lại toàn bộ params thay vì chỉ `tab` | `urlStateCheck.written`: `tab=view`, `nav=1`, `navTab=find`, `find=Sprint`, `zoom=120`, `ruler=0`, `dark=1`, `drawer=comments`; DOM: `darkClass/navOpen/commentsOpen=true`, `rulerVisible=false`, tab active `Xem` |
| AC-2 (web) | Tab/nav/drawer bị `resetView()` xoá khi mở tài liệu ERP; nay `pendingDeepLinkParams` được lưu lúc khởi tạo và **áp lại sau `applyDocument`**, nên F5 trên link `?docId=…&tab=…&zoom=…&drawer=…` khôi phục đúng; điều hướng local/new không bị kéo sang tab cũ | `urlHydrateCheck` (navigate lại kèm `?zoom=120&dark=1&ribbon=classic` rồi mở file): `stageZoom=1.2`, `dark=true`, `classic=true`; Back/Forward: `back.restoredUrl=true`, tab `Xem`, `dark/nav/comments` khôi phục |
| AC-2 (mobile) | `OfficeViewerPage` thêm `effect` + `applyViewParams`/`syncUrlState` + `popstate`: `zoom`, `sheet`, `slide`, `page` ghi/đọc query params; params được áp lại sau `applyBuffer` khi mở theo `docId` | `npm run mobile:build` → **build PASS** (office-viewer lazy chunk 230.44 kB); chưa có harness E2E mobile trong repo |
| AC-3 | Thêm `urlStateCheck` + `urlHydrateCheck` vào `qa-word-web-365-parity.mjs`, gắn vào điều kiện fail của gate | `pageErrors: []`, `consoleErrors: []`; script exit 0 |

Ghi chú: `drawer` là **một** tham số đại diện panel đang mở (22 panel được map), thay vì 22 param rời; `find` chỉ ghi khi có nội dung. Trạng thái `Resolved`, chờ QA xác nhận `Done`.

