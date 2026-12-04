# BUG-248: Change Case không mở menu khi đang chọn văn bản

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-248` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Home ribbon) |
| **Mức độ** | `High` |
| **Trạng thái** | `Resolved` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (yêu cầu trực tiếp `2026-11-29`: "QA test lại toàn bộ chức năng của word ... phải test thao tác trực tiếp ... ghi lại các bug/task/feature chưa đạt") |
| **Bằng chứng** | `08_testing/evidence/word-full-qa-report.json` (bước `verify-001`, sweep `p2` mục `home/changeCase`), `word-full-qa-verify-001.png` |


## 1. Mô tả lỗi & Tác động

- Chọn một đoạn văn, bấm mũi tên **Change Case** trên tab Trang chủ: không có popover/menu nào xuất hiện (`popover` 0 → 0).
- Sweep 182 lệnh cũng ghi nhận `home/changeCase` = `no-op`.

## 2. Các bước tái hiện (thao tác thật trên UI)

1. Mở `sample.docx`, bấm 3 lần chọn một đoạn.
2. Tab Trang chủ ▸ bấm **Change Case** (biểu tượng Aa có mũi tên).
3. Quan sát DOM: không có `.op-rb-menu`/popover; văn bản không đổi.

## 3. Kết quả mong đợi

Menu gồm 5 lựa chọn (Sentence case / lowercase / UPPERCASE / Capitalize Each Word / tOGGLE cASE) mở ra và áp dụng đúng cho vùng chọn.

## 4. Nguyên nhân gốc (điều tra)

Lệnh `changeCase` được khai báo `caret: true` nhưng không có nhánh xử lý trong `runWordCommand`/`openPopover` cho định danh này, nên click chỉ ghi nhận trạng thái active rồi bỏ qua.

## 5. Hướng sửa đề xuất

Bổ sung case `changeCase` trong xử lý popover + hàm biến đổi chữ cho vùng chọn; thêm i18n cho 5 nhãn.

## 6. Acceptance Criteria

- [ ] Bấm Change Case mở menu 5 mục.
- [ ] Mỗi mục biến đổi đúng vùng chọn và Ctrl+Z hoàn tác được.

## 7. Kiểm chứng

`--phase=verify` → `verify-001` phải PASS.

> Ghi nhận bởi đợt QA "Word toàn chức năng" ngày `2026-11-29` — phương pháp: mọi thao tác đều gửi qua CDP input (chuột/bàn phím/touch thật), **không** gọi hàm Angular và **không** chèn DOM để giả lập nội dung. Xem [06_TR-S12-006_word_full_ui_qa.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).

## Kết luận QA (2026-11-30)

- Trạng thái: `Resolved` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (453 bước, 0 failed), `08_testing/evidence/word-visual-qa-report.json` (0 High/Medium), `08_testing/evidence/visual/baseline.json` + `visual/baseline/` (12 ảnh, sai lệch ≤ 3%).
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
