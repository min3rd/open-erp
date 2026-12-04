# BUG-243: Chèn ảnh làm mất toàn bộ nội dung tài liệu: 285 ký tự còn 17

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-243` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Insert — mất dữ liệu) |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Resolved` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (yêu cầu trực tiếp `2026-11-29`: "QA test lại toàn bộ chức năng của word ... phải test thao tác trực tiếp ... ghi lại các bug/task/feature chưa đạt") |
| **Bằng chứng** | `08_testing/evidence/word-full-qa-report.json` (bước `isolate-001`), `word-full-qa-isolate-001.png` |


## 1. Mô tả lỗi & Tác động

- Mở `sample.docx` (285 ký tự, 4 đoạn) → tab Chèn ▸ Ảnh ▸ chọn `word-panels-dock-1440.png` qua hộp chọn tệp thật.
- Sau khi ảnh xuất hiện: nội dung trang chỉ còn **17 ký tự**, số đoạn 4 → 5, ảnh = 1.
- Trong đợt soạn tài liệu đầy đủ (P1) cùng hiện tượng: 1013 ký tự → 200 ký tự ngay sau bước chèn ảnh.

## 2. Các bước tái hiện (thao tác thật trên UI)

1. File ▸ Mở ▸ `web/samples/sample.docx`.
2. Tab **Chèn** ▸ **Ảnh** ▸ **Thiết bị này** (hộp chọn tệp của OS được QA thay bằng gán tệp qua CDP).
3. Chọn một ảnh PNG, chờ ảnh render.
4. Đọc lại `.op-word-body.innerText` → chỉ còn một phần nội dung cũ.

## 3. Kết quả mong đợi

Chèn ảnh phải thêm ảnh tại vị trí con trỏ và giữ nguyên toàn bộ văn bản hiện có.

## 4. Nguyên nhân gốc (điều tra)

Sau khi ảnh được thêm vào model, đường đồng bộ DOM → model (`syncWordPageFromDom`/`applyParagraphFragmentTexts`) ghi lại nội dung trang từ DOM đã bị thay thế bởi node ảnh, nên các run văn bản bị xoá.

## 5. Hướng sửa đề xuất

Khi chèn ảnh, chèn run ảnh vào đúng paragraph/offset và **không** đồng bộ lại toàn trang từ DOM; đánh dấu paragraph chứa ảnh là "vừa sửa bởi model" để bỏ qua một vòng đồng bộ DOM.

## 6. Acceptance Criteria

- [ ] Chèn ảnh vào tài liệu có 285 ký tự → văn bản vẫn đủ 285 ký tự + ảnh.
- [ ] Ctrl+Z sau khi chèn ảnh trả lại đúng trạng thái trước đó.
- [ ] Xuất .docx rồi mở lại vẫn còn ảnh và đủ văn bản.

## 7. Kiểm chứng

Chạy `--phase=isolate` → `isolate-001` phải PASS (before = after về số ký tự).

> Ghi nhận bởi đợt QA "Word toàn chức năng" ngày `2026-11-29` — phương pháp: mọi thao tác đều gửi qua CDP input (chuột/bàn phím/touch thật), **không** gọi hàm Angular và **không** chèn DOM để giả lập nội dung. Xem [06_TR-S12-006_word_full_ui_qa.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).

## Kết luận QA (2026-11-30)

- Trạng thái: `Resolved` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (453 bước, 0 failed), `08_testing/evidence/word-visual-qa-report.json` (0 High/Medium), `08_testing/evidence/visual/baseline.json` + `visual/baseline/` (12 ảnh, sai lệch ≤ 3%).
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
