# BUG-242: Con trỏ bị mất sau mỗi lần editor render lại: Enter và chữ gõ tiếp bị bỏ qua cho tới khi bấm chuột lại

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-242` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Editor) |
| **Mức độ** | `High` |
| **Trạng thái** | `Resolved` (sửa `2026-11-30`, kiểm chứng `--phase=probe`/`--phase=p1`) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (yêu cầu trực tiếp `2026-11-29`: "QA test lại toàn bộ chức năng của word ... phải test thao tác trực tiếp ... ghi lại các bug/task/feature chưa đạt") |
| **Bằng chứng** | `08_testing/evidence/word-full-qa-report.json` (bước `probe-007`, `probe-008`), `word-full-qa-probe-007.png`, `word-full-qa-probe-008.png` |


## 1. Mô tả lỗi & Tác động

- Sau khi gõ xong một đoạn và chờ ~0,5 giây, `window.getSelection().rangeCount` = **0** (không còn selection).
- Nhấn Enter lúc này: không tạo đoạn mới; gõ tiếp: không có ký tự nào được thêm.
- Bấm chuột vào trang một lần nữa (`rangeCount` = 1) thì Enter và gõ lại hoạt động bình thường.

## 2. Các bước tái hiện (thao tác thật trên UI)

1. Mở `sample.docx`, Ctrl+A rồi gõ một câu bằng phím thật.
2. Chờ 0,5 giây (editor đồng bộ lại), nhấn Enter rồi gõ tiếp.
3. Quan sát: không có đoạn mới, không có chữ mới; selection rỗng.
4. Bấm chuột vào đoạn rồi lặp lại Enter → đoạn mới được tạo.

## 3. Kết quả mong đợi

Con trỏ và vùng chọn phải được giữ sau mỗi lần render lại; Enter/gõ tiếp phải có tác dụng ngay.

## 4. Nguyên nhân gốc (điều tra)

Mỗi lần render lại (đổi `wordRenderKey`/`wordDomVersion`) Angular thay lại DOM của `.op-word-p` nhưng không khôi phục `Selection` đã lưu trong model (`wordCaretOffset()`), nên selection của trình duyệt bị rơi.

## 5. Hướng sửa đề xuất

Sau mỗi lần render, khôi phục selection từ `wordCaretOffset()` (đã có hàm `syncDomSelectionCaret`) hoặc dùng `ChangeDetectorRef` + `afterNextRender` để đặt lại caret đúng vị trí offset.

## 6. Acceptance Criteria

- [ ] Sau khi gõ và chờ đồng bộ, `rangeCount` vẫn = 1 và con trỏ nằm đúng chỗ.
- [ ] Enter ngay sau khi gõ tạo đoạn mới; gõ tiếp không bị mất ký tự.
- [ ] Không làm nhảy con trỏ khi người dùng đang bôi đen vùng chọn.

## 7. Kiểm chứng

Chạy `--phase=probe` → `probe-007` (Enter tạo đoạn) phải PASS mà không cần click lại.

> Ghi nhận bởi đợt QA "Word toàn chức năng" ngày `2026-11-29` — phương pháp: mọi thao tác đều gửi qua CDP input (chuột/bàn phím/touch thật), **không** gọi hàm Angular và **không** chèn DOM để giả lập nội dung. Xem [06_TR-S12-006_word_full_ui_qa.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
