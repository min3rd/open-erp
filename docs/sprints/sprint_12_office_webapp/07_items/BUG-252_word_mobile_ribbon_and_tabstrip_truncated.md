# BUG-252: Mobile 390×844 — ribbon cắt cụt control ở mép phải và thanh tab cắt giữa từ, không có dấu hiệu cuộn

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-252` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Hiển thị / Responsive — Ribbon & tab strip) |
| **Mức độ** | `High` |
| **Trạng thái** | `Resolved` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-11-29`, QA thị giác) |
| **Bằng chứng** | `08_testing/evidence/visual/mobile/ribbon-home-390.png`, `.../mobile/word-home-390.png` |

## 1. Mô tả lỗi & Tác động

- Ribbon ở 390 px: ô chọn phông chữ ("Calibri") bị **cắt dọc ở mép phải viewport**, nửa control nằm ngoài màn hình; hàng thứ hai gần như trống; **không thấy nút overflow "…"** để với tới các lệnh còn lại.
- Thanh tab: nhãn **"Tham chiếu" bị cắt còn "Tham"** ngay giữa từ, không có ellipsis, không có affordance cuộn ngang → người dùng không biết còn tab phía sau.
- Hai lỗi này khiến ~2/3 lệnh ribbon không tiếp cận được trên mobile dù vùng chạm hợp lệ.

## 2. Các bước tái hiện (thao tác thật)

1. Viewport 390×844, mở tài liệu Word, ribbon classic.
2. Quan sát ribbon: control cuối cùng bị cắt tại x = 390.
3. Quan sát tab strip: nhãn "Tham" kết thúc đúng tại mép.

## 3. Kết quả mong đợi

- Ribbon mobile hiển thị số control vừa đủ, control cuối **trọn vẹn** + nút "…" mở danh sách lệnh còn lại (như Word mobile).
- Tab strip cuộn được với affordance (gradient/chevron) hoặc gộp vào menu "…"; nhãn không bị cắt giữa từ.

## 4. Nguyên nhân gốc (điều tra)

`.op-ribbon-word` ở mobile dùng `flex-wrap`/`overflow: hidden` với bề rộng cố định của ô font (≈120 px) nên phần dư bị cắt; tab strip dùng `overflow: hidden` (không phải `auto`) và không có nút overflow.

## 5. Hướng sửa đề xuất

- Bọc ribbon trong container `overflow-x: auto` có snap, hoặc tính số control theo bề rộng và đẩy phần dư vào popover "…" (rule `data-id` → `op-rb-overflow`).
- Tab strip: `overflow-x: auto` + `scroll-snap` + mask gradient hai đầu; thêm nút chevron khi `scrollWidth > clientWidth`.

## 6. Acceptance Criteria

- [ ] 390×844: không control nào của ribbon có `right > 390` (không bị cắt).
- [ ] Tồn tại nút overflow hoặc cuộn được tới mọi tab; nhãn tab không bị cắt giữa từ.
- [ ] `overflowX` của document vẫn = 0.

## 7. Kiểm chứng

- Trước sửa: `mobile/ribbon-home-390.png` cho thấy ô "Calibri" bị cắt tại mép; tab "Tham chiếu" hiển thị "Tham".
- Sau sửa: chạy `--phase=mobile`, kiểm tra ảnh `mobile/ribbon-home-390.png` + phép đo `rect.right ≤ 390`.

## Kết luận QA (2026-11-30)

- Trạng thái: `Resolved` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (453 bước, 0 failed), `08_testing/evidence/word-visual-qa-report.json` (0 High/Medium), `08_testing/evidence/visual/baseline.json` + `visual/baseline/` (12 ảnh, sai lệch ≤ 3%).
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
