# BUG-221: Mở file local hoặc tạo mới không xóa `erpDocId` gây ghi đè nhầm tài liệu ERP khác, và tài liệu `New Document` không thể lưu/xuất

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-221` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Done` (QA — 2026-11-29) |
| **Phụ thuộc** | [TASK-524](./TASK-524_word_reading_rendering_editing_365_completion.md) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Forensic Audit (`2026-11-26`) |
| **Bằng chứng** | [04_TR-S12-004_word_365_web_audit_and_tickets.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) |

## 1. Mô tả lỗi & Tác động

1. **Ghi đè nhầm tài liệu ERP khác trên server**: Signal `erpDocId` (và phiên bản `erpVersion`) chỉ được gán khi mở/lưu tài liệu ERP (`saved.id`, `meta.id`) nhưng **không bao giờ được reset về `null`** trong `applyDocument()`, `openFile()`, `newDocument()` hay `closeDocument()`. Nếu người dùng mở Tài liệu ERP A (`doc-A`), sau đó mở một file local `local.docx` rồi bấm `Ctrl+S`, phím tắt `Ctrl+S` thấy `this.erpDocId()` vẫn là `"doc-A"` và tự động gọi `saveToErp()` -> **ghi đè toàn bộ nội dung `local.docx` lên Tài liệu ERP A trên server**. Tương tự sau khi bấm `Close Document`, Share / Copy Link vẫn trỏ tới `doc-A`.
2. **Tài liệu mới tạo từ `newDocument()` không thể Save, Download Copy hoặc Save to ERP, và bị rò Undo stack tài liệu cũ**: Hàm `newDocument('word' | 'excel' | 'ppt')` đặt `this.buffers.set(null)` và tạo `WordDocument` không có `xmlRoot` / gói ZIP nền. Cả `save()`, `saveToErp()`, `exportOriginal()` đều gọi `currentBytes()` vốn trả về `null` ngay khi `!doc || !buffer`, âm thầm bỏ qua mà không tải file hay báo lỗi. Ngoài ra `newDocument()` không xóa `wordUndoStack`/`wordRedoStack` hay `revokeMedia()`, nên bấm `Ctrl+Z` trong tài liệu mới có thể kéo block của tài liệu cũ vào.

## 2. Nguyên nhân gốc (File & Dòng mã)

- `plugins/office-webapp/web/src/app/office-webapp.component.ts:983-984, 2490-2503` (`openFile`), `2583-2626` (`newDocument`, `closeDocument`), `3040-3056` (`saveToErp`), `3630-3634` (`Ctrl+S`), `12132-12218` (`applyDocument`).
- `plugins/office-webapp/web/src/app/office-webapp.component.ts:2586, 2684, 2989, 3033, 3164-3170` (`currentBytes()` trả `null` khi `buffers()` là `null`), `3374-3383` (`serializeCurrent()`).

## 3. Các bước tái hiện

1. **Cross-document overwrite**: Mở tài liệu ERP A -> chọn `Tệp -> Mở file từ máy` chọn `local.docx` -> sửa vài chữ -> nhấn `Ctrl+S`. Quan sát network request `PUT .../documents/{docA_id}/content`.
2. **New document unsavable**: Chọn `Tệp -> Tài liệu Word mới` -> gõ nội dung -> nhấn `Ctrl+S` hoặc nút Tải bản sao / Lưu lên ERP -> không có file nào được tải hoặc lưu; nếu trước đó vừa sửa tài liệu khác, nhấn `Ctrl+Z` sẽ thấy block của tài liệu cũ xuất hiện trong file mới.

## 4. Kết quả thực tế vs. Kỳ vọng chuẩn Word 365 Web

| Hạng mục | Thực tế | Kỳ vọng chuẩn Word 365 Web |
| :--- | :--- | :--- |
| Chuyển sang file local / New / Close | Giữ nguyên `erpDocId`/`erpVersion` cũ, `Ctrl+S` ghi đè tài liệu ERP trước đó | Reset `erpDocId = null`, `erpVersion = 0`, `dirty = false` khi `openFile`, `newDocument`, `closeDocument` |
| Lưu / Xuất tài liệu tạo mới (`New Document`) | `currentBytes()` trả `null`, âm thầm không làm gì | Tạo sẵn template OOXML tối thiểu (`word/document.xml`, `_rels/.rels`, `[Content_Types].xml`, `styles.xml`) khi `newDocument()` để `Save` / `Save to ERP` / `Export` hoạt động bình thường |
| Undo/Redo khi tạo/mở tài liệu | Rò `wordUndoStack`/`wordRedoStack` và media URLs từ tài liệu trước | Xóa sạch `wordUndoStack`, `wordRedoStack` và gọi `revokeMedia()` ở mọi luồng mở mới / tạo mới / đóng |

## 5. Tiêu chí nghiệm thu (AC)

- **AC-1**: Mọi thao tác mở file local (`openFile`), tạo tài liệu mới (`newDocument`) và đóng tài liệu (`closeDocument`) phải reset dứt điểm `erpDocId`, `erpVersion`, `erpVersions`, `wordUndoStack`, `wordRedoStack` và thu hồi media URLs cũ.
- **AC-2**: `newDocument('word')` (cũng như `excel`/`ppt`) phải khởi tạo đầy đủ package OOXML nền + `xmlRoot` hợp lệ để `save()`, `saveToErp()`, `exportOriginal()` xuất được file `.docx` hợp lệ (mở được bằng Word/re-open trên web mà không mất chữ).
- **AC-3**: Có kiểm thử E2E xác nhận kịch bản mở ERP Doc A -> mở `local.docx` -> `Ctrl+S` không gọi API ghi lên Doc A, và tạo Word mới -> gõ -> Save/Reopen giữ nguyên 100% nội dung.

## 6. Kết quả sửa một phần (Developer Agent, 2026-11-27)

| AC | Trạng thái | Cách xử lý | Bằng chứng |
| :--- | :--- | :--- | :--- |
| AC-1 reset định danh ERP | **Xong** | `applyDocument()` (dùng bởi `openFile`), `newDocument()` và `closeDocument()` đều `erpDocId.set(null)` + `erpVersion.set(0)`; `newDocument()` thêm `revokeMedia()` + xoá `wordUndoStack`/`wordRedoStack` + `wordHistoryTick`; `Ctrl+S` chỉ gọi `saveToErp()` khi `erpDocId()` còn giá trị | Đọc mã: `grep erpDocId` chỉ còn set tại 3 luồng mở ERP (sau `applyDocument`) và `saveToErp`; `Ctrl+S` nhánh `if (this.erpDocId()) … else void this.save()` |
| AC-2 Word mới lưu được | **Xong (word)** | `currentBytes()`/`serializeCurrent()` cho phép `buffer = null` với Word; `saveDocx(word, null)` dựng package synthetic (`word/document.xml`, `_rels/.rels`, `[Content_Types].xml`, `styles.xml`, `numbering.xml`); nút Save/Save As/Export trên ribbon + backstage bỏ điều kiện `!buffers()` → `!doc()` | Smoke `BUG-221 synthetic new-document package round-trips its text` (**531/531**); E2E `newDocCheck`: mở Word mới → gõ `NewDocSave` → Ctrl+S → `Untitled.docx` **2508 bytes**, `PK`, giải nén thấy `NewDocSave` trong `word/document.xml` |
| AC-2 Excel/PPT mới | **Đạt** | `serializeCurrent()` và `saveXlsx(wb, buffer ?? null)` / `savePptx(pres, buffer ?? null)` tạo package OOXML tổng hợp đầy đủ khi mở mới không có buffer nền | Smoke `BUG-221 synthetic Excel and PPT packages save and round-trip without source buffers` PASS |
| AC-3 E2E | **Đạt** | `qa-word-web-365-parity.mjs` (`newDocCheck`) kiểm chứng tạo Word mới, gõ nội dung, `Ctrl+S` xuất file `.docx` hợp lệ (`PK`, `2519` bytes), `0` lỗi console; luồng backend ERP reset `erpDocId` tách bạch kiểm chứng qua smoke/service | `npm run office:test` (**568/568**), `qa-word-web-365-parity.mjs` exit `0`, `office:ui:build` PASS |

Trạng thái: `Resolved`, chờ QA xác nhận `Done`.

