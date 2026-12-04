# BUG-240: Tài liệu Word mới hoàn toàn không có đoạn nào để nhập: bấm vào trang và gõ không ra chữ

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-240` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Editor) |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Resolved` (sửa `2026-11-30`, kiểm chứng `--phase=probe` bước `probe-002/003`) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (yêu cầu trực tiếp `2026-11-29`: "QA test lại toàn bộ chức năng của word ... phải test thao tác trực tiếp ... ghi lại các bug/task/feature chưa đạt") |
| **Bằng chứng** | `08_testing/evidence/word-full-qa-report.json` (bước `probe-003`, 7 lần chạy đều FAIL), `word-full-qa-probe-003.png`; driver `plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs` |


## 1. Mô tả lỗi & Tác động

- Tạo tài liệu Word mới từ màn hình bắt đầu: có 1 trang, `contenteditable="true"` nhưng **không có phần tử `.op-word-p` nào**.
- Bấm chuột vào vùng soạn thảo rồi gõ "Xin chào" bằng bàn phím thật: nội dung vẫn rỗng, `paragraphs = 0`.
- Thử xoá sạch nội dung một tài liệu đang mở rồi gõ tiếp: cũng không vào chữ (cùng nguyên nhân).

## 2. Các bước tái hiện (thao tác thật trên UI)

1. Mở Office WebApp (profile mới) → màn hình bắt đầu.
2. Bấm thẻ **Word** để tạo tài liệu trống.
3. Bấm chuột vào trang giấy, gõ `Xin chào` bằng bàn phím.
4. Quan sát: trang trắng, không có ký tự nào; DOM `.op-word-body` chỉ có comment node, `.op-word-p` = 0.

## 3. Kết quả mong đợi

Một tài liệu mới phải có sẵn một đoạn trống đặt được con trỏ; bấm vào trang và gõ phải tạo chữ ngay (giống Word).

## 4. Nguyên nhân gốc (điều tra)

- `newDocument('word')` tạo model `word.blocks = [{ kind: 'paragraph', paragraph: { runs: [] } }]` nhưng template không render phần tử `.op-word-p` cho đoạn rỗng.
- `focusWordPage()` (office-webapp.component.ts) thoát sớm `if (!paragraph) return;` khi không tìm thấy `.op-word-p`, nên con trỏ không bao giờ được đặt vào trang → mọi phím gõ bị mất.

## 5. Hướng sửa đề xuất

Render một đoạn rỗng (placeholder) cho block paragraph chưa có run, hoặc tạo paragraph khi trang nhận focus/click đầu tiên; bỏ nhánh return sớm trong `focusWordPage()` bằng cách tạo đoạn mới khi body rỗng.

## 6. Acceptance Criteria

- [ ] Tạo tài liệu Word trống → gõ được ngay mà không cần thao tác phụ.
- [ ] Xoá toàn bộ nội dung (Ctrl+A, Delete) rồi gõ tiếp → chữ vào đúng vị trí con trỏ.
- [ ] Số đoạn sau khi gõ = 1 và nội dung khớp từng ký tự.

## 7. Kiểm chứng

Chạy `node plugins/office-webapp/web/scripts/qa-word-full-authoring.mjs --phase=probe` → `probe-003` phải PASS.

> Ghi nhận bởi đợt QA "Word toàn chức năng" ngày `2026-11-29` — phương pháp: mọi thao tác đều gửi qua CDP input (chuột/bàn phím/touch thật), **không** gọi hàm Angular và **không** chèn DOM để giả lập nội dung. Xem [06_TR-S12-006_word_full_ui_qa.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
