# BUG-244: Chèn Ngắt trang / Trang trống xoá gần hết nội dung tài liệu

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-244` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Insert — mất dữ liệu) |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Resolved` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (yêu cầu trực tiếp `2026-11-29`: "QA test lại toàn bộ chức năng của word ... phải test thao tác trực tiếp ... ghi lại các bug/task/feature chưa đạt") |
| **Bằng chứng** | `08_testing/evidence/word-full-qa-report.json` (bước `verify-005`, `verify-006`, sweep `p2` mục `insert/pageBreak`, `insert/blankPage`), `word-full-qa-verify-005.png`, `word-full-qa-verify-006.png` |


## 1. Mô tả lỗi & Tác động

- Tài liệu 285 ký tự → tab Chèn ▸ **Ngắt trang**: còn **105 ký tự** (có lần chỉ còn 17).
- Tài liệu 285 ký tự → tab Chèn ▸ **Trang trống**: còn **105 ký tự** (có lần chỉ còn 2).
- Sweep tự động trên 182 lệnh ribbon ghi nhận cùng hiện tượng: `insert/blankPage` 287 → 17, `insert/pageBreak` 285 → 17.

## 2. Các bước tái hiện (thao tác thật trên UI)

1. Mở `sample.docx`.
2. Tab Chèn ▸ **Ngắt trang** → đọc lại số ký tự trong `.op-word-body`.
3. Lặp lại với **Trang trống**.

## 3. Kết quả mong đợi

Ngắt trang chỉ thêm một điểm ngắt; Trang trống chỉ thêm một trang mới; văn bản cũ phải giữ nguyên.

## 4. Nguyên nhân gốc (điều tra)

Lệnh ngắt trang/trang trống sửa model rồi để vòng đồng bộ DOM → model ghi đè lại nội dung trang từ DOM đã bị dựng lại, làm mất các đoạn không còn trong DOM tại thời điểm đó.

## 5. Hướng sửa đề xuất

Đánh dấu thao tác là "model-first" và bỏ qua một vòng `flushPendingWordDomSync` sau đó; đồng thời không xoá run của các đoạn không đổi.

## 6. Acceptance Criteria

- [ ] Ngắt trang: số ký tự không đổi, số trang tăng theo điểm ngắt.
- [ ] Trang trống: số ký tự không đổi, số trang +1.
- [ ] Ctrl+Z phục hồi đúng trạng thái trước khi chèn.

## 7. Kiểm chứng

`--phase=verify` → `verify-005`, `verify-006` phải PASS.

> Ghi nhận bởi đợt QA "Word toàn chức năng" ngày `2026-11-29` — phương pháp: mọi thao tác đều gửi qua CDP input (chuột/bàn phím/touch thật), **không** gọi hàm Angular và **không** chèn DOM để giả lập nội dung. Xem [06_TR-S12-006_word_full_ui_qa.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).

## Kết luận QA (2026-11-30)

- Trạng thái: `Resolved` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (453 bước, 0 failed), `08_testing/evidence/word-visual-qa-report.json` (0 High/Medium), `08_testing/evidence/visual/baseline.json` + `visual/baseline/` (12 ảnh, sai lệch ≤ 3%).
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
