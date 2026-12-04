# BUG-229: Lưu ERP/Xuất file mất 250ms gõ cuối, chuyển tài liệu âm thầm hủy sửa đổi chưa lưu, race condition tải bất đồng bộ và rò rỉ bộ nhớ

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-229` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `High` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

1. **Mất chữ vừa gõ trong 250ms cuối khi `saveToErp()`, `exportOriginal()`, `exportMarkdown()`, `exportOdt()`**: Khác với `save()` (có gọi `this.flushPendingWordDomSync(true)`), cả 4 hàm lưu ERP và xuất file trên đều **không flush DOM trước khi serialize**. Người dùng gõ xong bấm `Ctrl+S` ngay (khi đang mở tài liệu ERP) hoặc xuất ODT/Markdown sẽ tải bản cũ thiếu vài chữ cuối và bị gán `dirty.set(false)`.
2. **Mất trắng sửa đổi chưa lưu khi chuyển/đóng tài liệu**: `openFile()`, `openErpById()`, `openErpDocument()`, `newDocument()` và `closeDocument()` đều không kiểm tra `this.dirty()` để hỏi xác nhận hay tự lưu trước khi nạp tài liệu mới.
3. **Async Race Condition khi chuyển tài liệu nhanh (Desktop & Mobile)**: Không có token hủy/kiểm tra thứ tự request cho `openFile`, `openErpById`, `openErpDocument`, `loadDocumentCalibration` và mobile `openFromErp`/`open`. Mở Doc A (mạng chậm) rồi bấm mở Doc B (nhanh) -> kết quả Doc A về sau đè mất Doc B hoặc áp nhầm calibration của Doc A lên Doc B.
4. **Rò rỉ bộ nhớ `ngOnDestroy` & thu hồi `blob:` URL quá sớm**:
   - `ngOnDestroy()` chỉ disconnect `rulerResizeObserver`, bỏ quên listener ẩn danh `narrowQuery.addEventListener`, không gọi `revokePdf()`/`revokeMedia()`, và không dọn `typingSyncTimer`, `typingUndoTimer`, `legacyToastTimer`.
   - `downloadBytes()` (desktop) và `download()` (mobile) gọi `URL.revokeObjectURL(url)` **đồng bộ ngay sau `anchor.click()`**, dễ hủy tải file trên Safari/iOS WebView.
5. **Native `fetch(?rowFloors=...)` và nội suy `docId` thô không `encodeURIComponent`**: `?rowFloors=` gọi thẳng `fetch()` tới URL bất kỳ từ query string (vi phạm Rule #23 và cho phép SSRF phía client / tiêm dữ liệu calibration); `docId` nối thẳng vào URL path không qua `encodeURIComponent(docId)`.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/office-webapp.component.ts:261-267` (`rowFloors`), `271` (`narrowQuery`), `766, 1259-1260` (timers), `2142-2144` (`ngOnDestroy`), `2490-2503` (`openFile`), `2554-2626` (`loadDocumentCalibration`, `newDocument`, `closeDocument`), `2673-2721` (exports), `2973-2978` (`downloadBytes`), `3031-3114` (`saveToErp`, `openErpById`, `openErpDocument`).
- `plugins/office-webapp/web/src/app/core/persistence/office-storage.service.ts:48, 55, 70, 75, 80, 89`.
- `src/frontend/mobile/src/app/pages/office-viewer/office-viewer.page.ts:81, 89-111, 134-145, 196-201`.

## 3. Các bước tái hiện

1. Mở tài liệu ERP -> gõ chữ `"Cuối cùng"` -> bấm `Ctrl+S` ngay trong vòng < 250ms -> tải lại trang: thiếu `"Cuối cùng"`.
2. Sửa tài liệu đang mở -> bấm mở tài liệu khác -> dữ liệu cũ mất ngay không hỏi.
3. Gắn `?docId=../../other` hoặc `?rowFloors=https://...` lên URL trình duyệt.

## 4. Kết quả thực tế vs. Kỳ vọng

| Hạng mục | Thực tế | Kỳ vọng |
| :--- | :--- | :--- |
| Flush trước khi lưu/xuất | Chỉ `save()` gọi `flushPendingWordDomSync(true)` | Mọi hàm lưu ERP, xuất bản gốc, xuất ODT/Markdown/PDF phải flush DOM trước khi đọc model |
| Bảo vệ `dirty()` & Async Race | Hủy ngang dữ liệu chưa lưu; request về trễ đè doc mới | Kiểm tra `dirty()` / hủy hoặc bỏ qua response cũ qua `loadSeq` |
| Cleanup & URL safety | Rò listener/blob/timer; thu hồi `objectURL` đồng bộ; không encode `docId`; `fetch(rowFloors)` | Dọn sạch trong `ngOnDestroy`, trì hoãn `revokeObjectURL`, `encodeURIComponent(docId)`, khóa `rowFloors` |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Gọi `this.flushPendingWordDomSync(true)` ở đầu `saveToErp()`, `exportOriginal()`, `exportMarkdown()`, `exportOdt()`, `exportPdf()`.
- **AC-2**: Thêm cơ chế `loadSeq` chống async race condition trên cả Desktop và Mobile Viewer; bổ sung guard xác nhận trước khi hủy tài liệu đang `dirty()`.
- **AC-3**: Dọn đầy đủ listener (`narrowQuery`), timers, `revokePdf()`, `revokeMedia()` trong `ngOnDestroy()`, trì hoãn `revokeObjectURL` (`setTimeout(..., 1000)`), encode `docId` bằng `encodeURIComponent`, và loại bỏ `fetch(floorsUrl)` tùy ý (chỉ chấp nhận tài nguyên nội bộ an toàn qua `HttpClient`).


## 6. Ghi nhận xử lý & Kiểm chứng (Developer — 2026-11-27)

- **Cách xử lý**: Gọi `flushPendingWordDomSync(true)` trước `saveToErp()`, `exportOriginal()`, `exportMarkdown()`, `exportOdt()`, `exportPdf()`; bổ sung `loadSeq` chống race condition tải tài liệu bất đồng bộ ở Web & Mobile Viewer, guard xác nhận trước khi hủy tài liệu đang `dirty()`, dọn tài nguyên/timer/`revokePdf()`/`revokeMedia()` trong `ngOnDestroy()`, và `encodeURIComponent(docId)`.
- **Kiểm chứng**: `npm run office:test` (**568/568**), `npm run office:ui:build` & `npm run mobile:build` PASS; `qa-word-web-365-parity.mjs` & `qa-word-authoring-e2e.mjs` exit `0` (`0` page/console error). Trạng thái: `Resolved`, chờ QA xác nhận `Done`.
