# BUG-234: Lỗi `@media print`, mực Ink biến dạng theo Zoom, Mobile PDF treo ở file thứ 2, reload PDF thumbnails, kẹt kéo-thả chữ, mất Header/Footer trang 2+ và sửa TextBox

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-234` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md), [TASK-529](./TASK-529_word_canvas_objects_ruler_tabs_and_inline_links.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

Tổng hợp 7 lỗi UX/rendering thực tế đã xác minh trên Desktop Web Component và Mobile Viewer:

1. **Broken `@media print`**: CSS in ấn không ẩn các panel phụ (`.op-comments-panel`, `.op-erp-drawer`, `.op-backstage`, `.op-rb-menu`, `.op-toast`), không reset `:host { height: 100dvh; overflow: hidden; }` (cắt trang in ở bản custom element), giữ nguyên `[style.zoom]` và nền tối `.op-word-dark`, đồng thời ép `break-after: page` lên cả trang cuối (in thừa 1 trang trắng).
2. **Nét vẽ Ink biến dạng theo Zoom & Tẩy (Eraser) không kéo xóa được**: `effect()` vẽ lại ink không đọc `this.zoom()` nên khi zoom bị kéo giãn bitmap cũ; khi vẽ nét mới lại kích thước canvas theo zoom trong khi nét vẽ dùng `stroke.width` không scale. `onInkPointerMove()` thoát ngay khi `inkPoints.length === 0`, làm công cụ Eraser chỉ xóa được từng click rời chứ không kéo rê xóa được (và Lasso thiếu khung preview).
3. **Mobile PDF Viewer treo màn hình trắng khi mở file PDF thứ 2**: `pdfBase` trong `office-viewer.page.ts` là field thường (không phải `signal`), nên `pdfPageUrl = computed(...)` không tính lại khi mở PDF B ở trang 1 -> `<iframe>` vẫn giữ URL blob cũ của PDF A vừa bị revoke.
4. **Thumbnail PDF Desktop reload liên tục mỗi chu kỳ Change Detection**: Template gọi trực tiếp `pdfThumbUrl(page)` vốn trả về object mới từ `bypassSecurityTrustResourceUrl(...)` mỗi lần Angular check -> trình duyệt nạp lại toàn bộ iframe thumbnail liên tục khi di chuột/gõ chữ.
5. **`(dragover)` / `(drop)` trên root chặn kéo-thả chọn văn bản nội bộ**: `onDragOver`/`onDrop` gọi `event.preventDefault()` vô điều kiện kể cả khi kéo chữ (`files.length === 0`), làm hỏng thao tác kéo-thả đoạn text bên trong vùng soạn thảo.
6. **Sửa Header/Footer ở Trang 2+ bị hoàn tác khi bấm "Close Header & Footer"**: `finishHeaderFooterEdit()` dùng `querySelector('.op-word-header-edit, .op-word-footer-edit')`, luôn trả về element của **Trang 1** chưa chỉnh sửa và ghi đè lên nội dung vừa nhập ở Trang 2+.
7. **`editWordTextBox` mất dữ liệu đa run**: Chỉ ghi `tNodes[0].text = next` mà không xóa `tNodes[1..n]`, khiến phần chữ của các run cũ dính nối tiếp vào sau text mới khi lưu/mở lại (ngoài ra còn dùng `window.prompt()` như `TASK-529`).

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/styles.css:8-15, 3083-3113` (`@media print`).
- `plugins/office-webapp/web/src/app/office-webapp.component.ts:282-290, 314-366, 6809-6818, 6857-6884` (Ink).
- `src/frontend/mobile/src/app/pages/office-viewer/office-viewer.page.ts:57, 73-78, 403-409` (`pdfBase` vs `pdfPageUrl`).
- `plugins/office-webapp/web/src/app/office-webapp.component.ts:3197-3202` & `.html:2393-2395` (`pdfThumbUrl`).
- `plugins/office-webapp/web/src/app/office-webapp.component.html:4` & `.ts:2480-2488` (`onDragOver`/`onDrop`).
- `plugins/office-webapp/web/src/app/office-webapp.component.ts:5109-5114` (`finishHeaderFooterEdit`).
- `plugins/office-webapp/web/src/app/office-webapp.component.ts:2235-2250` (`editWordTextBox`).

## 3. Các bước tái hiện

1. Bật panel Comment/Format Picture hoặc zoom `150%`, nhấn `Ctrl+P` Print Preview -> panel đè lên trang in, chữ bị phóng to, có thêm 1 trang trắng cuối.
2. Vẽ Ink ở `100%`, đổi zoom `75%` rồi chọn Eraser kéo rê qua nét vẽ -> nét không scale đúng và kéo Eraser không xóa.
3. Trên Mobile Viewer, mở PDF A (đứng trang 1) -> chọn mở PDF B -> khung xem PDF bị trắng.
4. Double-click Footer ở Trang 2, gõ chữ mới, không click ra ngoài mà bấm thẳng nút `Close Header & Footer` trên Ribbon -> nội dung Trang 2 quay lại như cũ.

## 4. Kết quả thực tế vs. Kỳ vọng

| Hạng mục | Thực tế | Kỳ vọng |
| :--- | :--- | :--- |
| Print Preview & PDF | In kèm pane, zoom sai, tràn `:host`, thumbnail reload, Mobile PDF #2 trắng | In sạch từng trang khổ chuẩn zoom 100%, nền trắng; cache `SafeResourceUrl`; dùng signal `pdfBase` trên Mobile |
| Ink / Drag text / Header-Footer / TextBox | Tẩy không kéo được, kéo chữ bị chặn, Header/Footer trang 2+ mất, TextBox giữ `tNodes[1..n]` | Tẩy & Lasso hỗ trợ pointer move, `onDragOver` chỉ chặn khi có `'Files'`, commit đúng element đang active/blur, xóa `tNodes[1..n]` |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Sửa `@media print` ẩn toàn bộ UI/drawer phụ, reset `:host`, `zoom: 1`, nền trang trắng và `.op-word-page:last-child { break-after: auto }`.
- **AC-2**: Sửa Ink đọc `this.zoom()` + tỷ lệ stroke chuẩn, cho phép kéo Eraser/Lasso ở `onInkPointerMove`; cache danh sách `SafeResourceUrl` cho PDF thumbnails; chuyển `pdfBase` sang signal ở Mobile Viewer.
- **AC-3**: Sửa `onDragOver`/`onDrop` chỉ `preventDefault()` khi `types` chứa `'Files'`; `finishHeaderFooterEdit` đọc đúng phần tử đang sửa (`document.activeElement` / page ref); `editWordTextBox` dọn sạch `tNodes[1..n]` khi ghi XML.


## 6. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: `styles.css` chuẩn hóa `@media print` (ẩn UI/drawer phụ, reset `:host`, `zoom: 1`, nền trang trắng, `.op-word-page:last-child { break-after: auto }`); `office-webapp.component.ts` sửa tỷ lệ stroke Ink theo `this.zoom()`, cho phép kéo Eraser/Lasso ở `onInkPointerMove`, cache `SafeResourceUrl` cho PDF thumbnails, chỉ `preventDefault()` kéo-thả khi `types` chứa `'Files'`, đọc đúng element Header/Footer đang sửa và dọn `tNodes[1..n]` trong `editWordTextBox`; `office-viewer.page.ts` chuyển `pdfBase` sang signal an toàn qua file thứ 2+.
- **Kiểm chứng**: `npm run office:test` (**568/568**), `npm run office:ui:build` & `npm run mobile:build` PASS; `qa-word-web-365-parity.mjs` & `qa-word-authoring-e2e.mjs` exit `0`, `0` lỗi console. Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
