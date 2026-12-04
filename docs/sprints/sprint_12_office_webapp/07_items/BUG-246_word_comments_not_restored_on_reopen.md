# BUG-246: Bình luận được ghi vào gói .docx nhưng không hiện lại khi mở tài liệu

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-246` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Comments / Round-trip) |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Resolved` (sửa `2026-11-30`, kiểm chứng `--phase=comments` 4/4 PASS) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (yêu cầu trực tiếp `2026-11-29`: "QA test lại toàn bộ chức năng của word ... phải test thao tác trực tiếp ... ghi lại các bug/task/feature chưa đạt") |
| **Bằng chứng** | `08_testing/evidence/word-full-qa-report.json` (bước `persist-013`, `verify-008`), `word-full-qa-persist-013.png`, `word-full-qa-verify-008.png`; gói `plugins/office-webapp/web/samples/qa-word-full-feature.docx` có `word/comments.xml` (464 B) |


## 1. Mô tả lỗi & Tác động

- Soạn tài liệu, thêm bình luận "Bình luận kiểm thử…" qua tab Xem lại → bình luận hiện trong panel.
- Tải bản sao .docx: gói chứa `word/comments.xml` + `word/commentsExtended.xml`.
- Mở lại chính tệp đó: panel Bình luận rỗng, không có nội dung bình luận; chỉ có 1 dấu neo bình luận trên trang.

## 2. Các bước tái hiện (thao tác thật trên UI)

1. Mở `qa-word-full-feature.docx` (hoặc tự thêm bình luận rồi tải bản sao).
2. Tab Xem lại ▸ bật panel Bình luận.
3. Quan sát: không có bình luận nào trong danh sách dù XML trong gói có dữ liệu.

## 3. Kết quả mong đợi

Bình luận đã lưu phải được đọc lại và hiển thị đúng vị trí/neo khi mở tài liệu.

## 4. Nguyên nhân gốc (điều tra)

Luồng đọc .docx bỏ qua `word/comments.xml` (chỉ ghi khi xuất); phần render chỉ tạo dấu neo nên panel luôn rỗng sau khi mở lại.

## 5. Hướng sửa đề xuất

Đọc `comments.xml` + `commentsExtended.xml` khi parse và map `w:commentRangeStart/End` sang neo bình luận; thêm kiểm thử round-trip.

## 6. Acceptance Criteria

- [x] Bình luận tạo trước khi lưu xuất hiện lại đầy đủ nội dung và tác giả sau khi mở — `comments-001/002` PASS (`2026-11-30`).
- [x] Trả lời/giải quyết bình luận giữ đúng trạng thái — `comments-003/004` PASS.

## 7. Kiểm chứng

`--phase=persist` → `persist-013` phải PASS; `--phase=verify` → `verify-008` phải PASS.

> Ghi nhận bởi đợt QA "Word toàn chức năng" ngày `2026-11-29`.
>
> **Cập nhật `2026-11-30`**: parser `parseWordComments()` vốn đã đọc đúng `word/comments.xml` + `word/commentsExtended.xml` (đã kiểm chứng bằng cách parse trực tiếp gói `qa-word-full-feature.docx`: 1 bình luận, `paragraphIndex = 3`). Nguyên nhân hai bước QA fail là **driver** bấm vào nút đóng/mở panel bị ẩn (nút `[data-id="toggleComments"]` đầu tiên nằm trong nhóm quick-action chỉ hiện trên mobile), nên panel chưa từng mở. Đã gắn `data-id="toggleComments"` cho cả hai nút thật và thêm phase `comments` kiểm thử đúng luồng người dùng: **4/4 PASS**. Xem [08_TR-S12-008](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
