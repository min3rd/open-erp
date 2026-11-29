# BUG-248: Change Case không mở menu khi đang chọn văn bản

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-248` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Home ribbon) |
| **Mức độ** | `High` |
| **Trạng thái** | `Open` (ghi nhận, chưa sửa — đợt QA chỉ ghi nhận lỗi) |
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

> Ghi nhận bởi đợt QA "Word toàn chức năng" ngày `2026-11-29` — phương pháp: mọi thao tác đều gửi qua CDP input (chuột/bàn phím/touch thật), **không** gọi hàm Angular và **không** chèn DOM để giả lập nội dung. Xem [06_TR-S12-006_word_full_ui_qa.md](../08_testing/06_TR-S12-006_word_full_ui_qa.md).
