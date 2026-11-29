# BUG-249: Nút mở hộp thoại nhóm (Font/Paragraph) bị ẩn ở ribbon rút gọn — không có đường vào hộp thoại Font/Paragraph

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-249` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Ribbon / Khả năng truy cập) |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Open` (ghi nhận, chưa sửa — đợt QA chỉ ghi nhận lỗi) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (yêu cầu trực tiếp `2026-11-29`: "QA test lại toàn bộ chức năng của word ... phải test thao tác trực tiếp ... ghi lại các bug/task/feature chưa đạt") |
| **Bằng chứng** | `08_testing/evidence/word-full-qa-report.json` (đo trực tiếp trong trình duyệt: `.op-rb-launcher` có `display:none`, 0×0 ở 1440×900), CSS `plugins/office-webapp/web/src/styles.css:2246` |


## 1. Mô tả lỗi & Tác động

- Ở chế độ ribbon mặc định (rút gọn một dòng), cả 2 nút "Tuỳ chọn nhóm" (`.op-rb-launcher`, nhóm font và paragraph) đều `display:none`, kích thước 0×0.
- Vì vậy panel **Định dạng** (đổi style, cỡ chữ, màu chữ, tô sáng, căn lề, copy/cut/paste, xoá định dạng) không thể mở bằng chuột.
- Chuyển sang ribbon Cổ điển thì 2 nút xuất hiện (12×12 ở góc dưới-phải nhóm) và mở được panel.

## 2. Các bước tái hiện (thao tác thật trên UI)

1. Mở tài liệu Word ở giao diện 1440×900, ribbon ở trạng thái rút gọn.
2. Di chuột vào góc dưới-phải nhóm Font/Paragraph → không có nút nào.
3. Đọc `getComputedStyle(document.querySelector(".op-rb-launcher")).display` → `none`.

## 3. Kết quả mong đợi

Nút mở hộp thoại nhóm luôn tồn tại và bấm được ở mọi chế độ ribbon (như Word), tối thiểu 24×24 px vùng chạm.

## 4. Nguyên nhân gốc (điều tra)

Rule `.op-shell-word .op-ribbon-word.op-ribbon-single .op-rb-launcher { display: none; }` (styles.css:2246) ẩn toàn bộ launcher ở ribbon rút gọn, trong khi không có lối vào thay thế cho panel Định dạng.

## 5. Hướng sửa đề xuất

Giữ launcher ở ribbon rút gọn (thu nhỏ nhưng ≥ 20 px và có tooltip), hoặc thêm mục "Định dạng…" trong menu chuột phải/overflow để mở panel.

## 6. Acceptance Criteria

- [ ] Ở ribbon rút gọn vẫn mở được panel Định dạng bằng chuột.
- [ ] Launcher có `aria-label` và vùng chạm ≥ 20×20 px (mobile ≥ 40 px).

## 7. Kiểm chứng

Đo lại `display`/`getBoundingClientRect()` của `.op-rb-launcher` ở cả hai chế độ ribbon.

> Ghi nhận bởi đợt QA "Word toàn chức năng" ngày `2026-11-29` — phương pháp: mọi thao tác đều gửi qua CDP input (chuột/bàn phím/touch thật), **không** gọi hàm Angular và **không** chèn DOM để giả lập nội dung. Xem [06_TR-S12-006_word_full_ui_qa.md](../08_testing/06_TR-S12-006_word_full_ui_qa.md).
