# BUG-258: Thang typography lệch chuẩn — nhãn tab/Tệp 12.5px, tên kiểu 11.5px, nhãn phụ kiểu 9px, thời gian bình luận 9px

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-258` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Design token / Typography) |
| **Mức độ** | `Low` |
| **Trạng thái** | `Resolved` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | `BUG-253` (nhãn phụ 9px cùng selector `.op-rb-style-sub`) |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-11-29`, QA thị giác) |
| **Bằng chứng** | `word-visual-qa-report.json` → rule `font-size-off-scale` (267 vi phạm; `12.5px` ×244), `phases.inspect.styleCards` |

## 1. Mô tả lỗi & Tác động

Quy chuẩn mật độ cao dùng thang **11 / 12 / 13 px**. Đo thực tế:

| Vùng | Cỡ chữ | Số lần |
| :--- | ---: | ---: |
| `.op-file-tab`, `.op-tab` (nhãn tab + Tệp) | **12.5px** | 244 |
| `.op-rb-style-name` (tên kiểu trong gallery) | 11.5px | — |
| `.op-rb-style-sub` (nhãn phụ kiểu) | 9px | 25 |
| `.op-style-row`, nhãn phụ panel | 10.5px | 3 |

Hệ quả: chữ 12.5px gây nhấp nháy giữa các bề mặt (12px ở status bar, 12.5px ở tab), 9px quá nhỏ để đọc trên màn hình 100%.

## 2. Các bước tái hiện

1. 1440×900, mở tài liệu.
2. Đọc `getComputedStyle` của `.op-tab`, `.op-file-tab`, `.op-rb-style-sub`.

## 3. Kết quả mong đợi

Mọi nhãn chrome nằm trong thang 11/12/13 px; không có giá trị lẻ 9/9.5/10.5/11.5/12.5.

## 4. Nguyên nhân gốc

`styles.css` hard-code nhiều cỡ chữ rời rạc (12.5px cho tab, 9px/9.5px cho gallery) thay vì token chung (`--op-text-xs`, `--op-text-sm`).

## 5. Hướng sửa đề xuất

Đưa về token: tab/Tệp = 13px, nhãn phụ gallery = 11px, thời gian bình luận = 11px.

## 6. Acceptance Criteria

- [ ] `font-size-off-scale` = 0.
- [ ] Không nhãn chrome nào < 11px.
- [ ] Bố cục ribbon/tab strip không nhảy (kiểm bằng so sánh ảnh trước/sau).

## 7. Kiểm chứng

- Trước sửa: 267 vi phạm `font-size-off-scale`.
- Sau sửa: `--phase=ribbon --phase=panels --phase=summary` → 0.

## Kết luận QA (2026-11-30)

- Trạng thái: `Resolved` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (453 bước, 0 failed), `08_testing/evidence/word-visual-qa-report.json` (0 High/Medium), `08_testing/evidence/visual/baseline.json` + `visual/baseline/` (12 ảnh, sai lệch ≤ 3%).
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
