# BUG-241: Gõ chữ bị nhân đôi và rò sang đoạn khác: 3 ký tự thành 6, gõ đoạn sau lại làm dài đoạn trước

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-241` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Editor — mất/hỏng dữ liệu) |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Resolved` (sửa `2026-11-30`, kiểm chứng `--phase=probe` bước `probe-003/009`) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (yêu cầu trực tiếp `2026-11-29`: "QA test lại toàn bộ chức năng của word ... phải test thao tác trực tiếp ... ghi lại các bug/task/feature chưa đạt") |
| **Bằng chứng** | `08_testing/evidence/word-full-qa-report.json` (bước `isolate-002`, `isolate-003`, `isolate-005`, `probe-009`), `word-full-qa-isolate-002.png`, `word-full-qa-isolate-003.png`, `word-full-qa-isolate-005.png` |


## 1. Mô tả lỗi & Tác động

- Mở `sample.docx`, đặt con trỏ cuối đoạn, nhấn Enter rồi gõ `ZZZ` bằng key event thật → nội dung đoạn mới là **`ZZZZZZ`** (6 ký tự).
- Gõ tiếp `QQQ` vào một đoạn khác → đoạn trước đó **tăng thêm 3 ký tự** (`ZZZZZZ` → `ZZZZZZZZZ`).
- Đối chứng trên một `contenteditable` trơn trong cùng trang: gõ `ZZZ` ra đúng `ZZZ` ⇒ lỗi thuộc về editor Word, không phải cách gửi phím của QA.

## 2. Các bước tái hiện (thao tác thật trên UI)

1. File ▸ Mở ▸ mở `web/samples/sample.docx`.
2. Bấm cuối đoạn 1, nhấn Enter, gõ `ZZZ` (mỗi ký tự một `keyDown`/`keyUp` thật).
3. Đọc `.op-word-body.innerText`: đoạn mới chứa `ZZZZZZ`.
4. Bấm sang đoạn 3, gõ `QQQ` → đoạn chứa `ZZZ` tăng thêm 3 ký tự.

## 3. Kết quả mong đợi

Mỗi lần gõ một ký tự thì văn bản tăng đúng một ký tự, chỉ ở đoạn đang có con trỏ.

## 4. Nguyên nhân gốc (điều tra)

- Nhánh đồng bộ DOM → model (`onWordPageInput` → `syncWordPageFromDom`) áp lại văn bản DOM như một **lần chèn mới** thay vì thay thế, nên lần đồng bộ kế tiếp cộng dồn nội dung vừa gõ.
- `syncWordPageFromDom()` đếm `totalFragments` theo toàn host nhưng thu thập fragment theo từng `article`, và nhánh fragment dùng `applyParagraphFragmentTexts` (chèn) thay vì ghi đè.
- Có thể liên quan tới `pendingRunFormat`/`typingSyncTimer` (250 ms) chạy lại sau mỗi lần gõ.

## 5. Hướng sửa đề xuất

Đồng bộ theo kiểu "replace runs từ DOM" một lần cho mỗi đoạn đang sửa (không áp delta hai lần), chỉ chạy cho article chứa con trỏ, và chặn timer 250 ms ghi đè lại nội dung vừa đồng bộ.

## 6. Acceptance Criteria

- [ ] Gõ 1 ký tự → chiều dài văn bản +1, không có ký tự lặp.
- [ ] Gõ vào đoạn thứ N không làm thay đổi bất kỳ đoạn nào khác.
- [ ] Sau 1,5 giây (qua timer đồng bộ) nội dung không đổi.

## 7. Kiểm chứng

Chạy `--phase=isolate`: các bước `isolate-002`, `isolate-003`, `isolate-005` phải PASS; chạy `--phase=probe`: `probe-009` phải PASS.

> Ghi nhận bởi đợt QA "Word toàn chức năng" ngày `2026-11-29` — phương pháp: mọi thao tác đều gửi qua CDP input (chuột/bàn phím/touch thật), **không** gọi hàm Angular và **không** chèn DOM để giả lập nội dung. Xem [06_TR-S12-006_word_full_ui_qa.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
