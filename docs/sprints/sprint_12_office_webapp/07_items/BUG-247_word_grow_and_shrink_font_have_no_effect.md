# BUG-247: Tăng/Giảm cỡ chữ trên ribbon không có tác dụng với đoạn đang chọn

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-247` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Home ribbon) |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Resolved` (sửa `2026-11-30`, kiểm chứng `--phase=probe`/`--phase=p1`) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (yêu cầu trực tiếp `2026-11-29`: "QA test lại toàn bộ chức năng của word ... phải test thao tác trực tiếp ... ghi lại các bug/task/feature chưa đạt") |
| **Bằng chứng** | `08_testing/evidence/word-full-qa-report.json` (bước `p1-009`, `verify-004`, sweep `p2` mục `home/shrinkFont`), `word-full-qa-p1-009.png`, `word-full-qa-verify-004.png` |


## 1. Mô tả lỗi & Tác động

- Chọn đoạn tiêu đề (28 px) → bấm **Tăng cỡ chữ** 2 lần: `font-size` vẫn 28 px.
- Chọn đoạn thân (12 px) → bấm **Giảm cỡ chữ**: vẫn 12 px.
- Nút không bị disable, bấm có phản hồi trực quan nhưng model cỡ chữ không đổi.

## 2. Các bước tái hiện (thao tác thật trên UI)

1. Mở `sample.docx`, chọn một đoạn (bấm 3 lần).
2. Tab Trang chủ ▸ bấm **Tăng cỡ chữ** (A^) hai lần.
3. Đọc `getComputedStyle(paragraph).fontSize` → không đổi.

## 3. Kết quả mong đợi

Mỗi lần bấm phải tăng/giảm cỡ chữ theo bậc thang của Word (8, 9, 10, 11, 12, 14, 16, 18, 20, 22, 24, 26, 28…) và cập nhật ô cỡ chữ.

## 4. Nguyên nhân gốc (điều tra)

`growWordFont(±1)` không tìm thấy run nào để đổi (đoạn chỉ có style/markup) hoặc ghi vào `pendingRunFormat` rồi bị vòng đồng bộ DOM xoá; ô cỡ chữ và model không đồng bộ.

## 5. Hướng sửa đề xuất

Áp cỡ chữ vào toàn bộ run của vùng chọn (tạo run mới nếu đoạn chưa có run) và cập nhật `currentWordFontSize()` ngay sau đó.

## 6. Acceptance Criteria

- [ ] Bấm Tăng cỡ chữ trên đoạn 12 px → 14 px; Giảm → 12 px; ô cỡ chữ hiển thị đúng.
- [ ] Áp dụng được cho cả đoạn không có run (đoạn trống).

## 7. Kiểm chứng

`--phase=verify` → `verify-004` phải PASS; `--phase=p1` → `p1-009` phải PASS.

> Ghi nhận bởi đợt QA "Word toàn chức năng" ngày `2026-11-29` — phương pháp: mọi thao tác đều gửi qua CDP input (chuột/bàn phím/touch thật), **không** gọi hàm Angular và **không** chèn DOM để giả lập nội dung. Xem [06_TR-S12-006_word_full_ui_qa.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
