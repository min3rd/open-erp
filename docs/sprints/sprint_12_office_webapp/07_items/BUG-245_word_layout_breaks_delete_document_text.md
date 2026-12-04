# BUG-245: Bố cục ▸ Ngắt (trang/cột/phần) xoá gần hết nội dung tài liệu

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-245` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Layout — mất dữ liệu) |
| **Mức độ** | `Critical` |
| **Trạng thái** | `Resolved` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (yêu cầu trực tiếp `2026-11-29`: "QA test lại toàn bộ chức năng của word ... phải test thao tác trực tiếp ... ghi lại các bug/task/feature chưa đạt") |
| **Bằng chứng** | `08_testing/evidence/word-full-qa-report.json` (bước `verify-007`, sweep `p2` mục `layout/breakPage`, `layout/breakColumn`, `layout/breakSection`), `word-full-qa-verify-007.png` |


## 1. Mô tả lỗi & Tác động

- Tab **Bố cục** ▸ **Ngắt** ▸ *Ngắt trang*: 285 → 105 ký tự (sweep ghi nhận 314 → 17).
- Cùng hiện tượng với *Ngắt cột* và *Ngắt phần*.

## 2. Các bước tái hiện (thao tác thật trên UI)

1. Mở `sample.docx`.
2. Tab Bố cục ▸ Ngắt ▸ chọn lần lượt Ngắt trang / Ngắt cột / Ngắt phần.
3. Đọc `.op-word-body.innerText` sau mỗi lần → nội dung bị rút gọn còn ~1/3.

## 3. Kết quả mong đợi

Ba loại ngắt chỉ thêm điểm ngắt tương ứng, không thay đổi văn bản.

## 4. Nguyên nhân gốc (điều tra)

Chia sẻ nguyên nhân với `BUG-244`: sau thao tác model, vòng đồng bộ DOM → model dựng lại trang và ghi đè nội dung.

## 5. Hướng sửa đề xuất

Sửa cùng đợt với `BUG-244` (cờ model-first cho các lệnh chèn ngắt) và thêm test hồi quy cho cả 3 loại ngắt.

## 6. Acceptance Criteria

- [ ] Cả 3 lệnh ngắt giữ nguyên số ký tự.
- [ ] Số trang/cột thay đổi đúng theo loại ngắt.

## 7. Kiểm chứng

`--phase=verify` → `verify-007` phải PASS.

> Ghi nhận bởi đợt QA "Word toàn chức năng" ngày `2026-11-29` — phương pháp: mọi thao tác đều gửi qua CDP input (chuột/bàn phím/touch thật), **không** gọi hàm Angular và **không** chèn DOM để giả lập nội dung. Xem [06_TR-S12-006_word_full_ui_qa.md](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).

## Kết luận QA (2026-11-30)

- Trạng thái: `Resolved` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (453 bước, 0 failed), `08_testing/evidence/word-visual-qa-report.json` (0 High/Medium), `08_testing/evidence/visual/baseline.json` + `visual/baseline/` (12 ảnh, sai lệch ≤ 3%).
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
