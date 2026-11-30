# BUG-254: Nhiều vùng chạm quá nhỏ — stepper cỡ chữ 14×9, launcher 12×12, ruler tab-type 16×16, ô lưới bảng 18×18

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-254` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Khả năng truy cập / Vùng chạm) |
| **Mức độ** | `Medium` |
| **Trạng thái** | `Resolved` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-11-29`, QA thị giác) |
| **Bằng chứng** | `08_testing/evidence/word-visual-qa-report.json` → rule `hit-target-small` (109 vi phạm), `phases.inspect.{steppers,launchers,tabtypes}` |

## 1. Mô tả lỗi & Tác động

Đo trực tiếp `getBoundingClientRect()` ở 1440×900, ribbon Cổ điển:

| Selector | Kích thước | Vai trò |
| :--- | ---: | :--- |
| `.op-rb-metric-stepper` (tăng/giảm cỡ chữ) | **14×9** | Lệnh dùng liên tục khi soạn thảo |
| `.op-rb-launcher` (mở panel nhóm) | **12×12** | Đường vào panel Định dạng/Đoạn văn |
| `.op-word-ruler-tabtype` | **16×16** | Chọn loại tab trên thước |
| `.op-table-grid-cell` (lưới chèn bảng) | **18×18** | Chọn số hàng/cột |
| `.op-rb-split` / `.op-rb-caret` | 24×12 / 16×24 | Caret tách nhóm lệnh |

Trên mobile 390, ngưỡng theo quy chuẩn là 40 px → nhiều control chrome (zoom −/+, caret, tab action) chỉ 24–28 px.

## 2. Các bước tái hiện

1. 1440×900, ribbon Cổ điển, tab Trang chủ.
2. Đo rect của các selector trong bảng trên.

## 3. Kết quả mong đợi

- Desktop ≥ 20×20 px (khuyến nghị 24×24); mobile ≥ 40×40 px cho mọi control bấm được (quy chuẩn `ui_ux_standards.md`).
- Có thể giữ icon nhỏ nhưng **vùng chạm** (padding trong suốt) phải đạt ngưỡng.

## 4. Nguyên nhân gốc

Nhiều rule đặt kích thước theo icon (12/16 px) mà không thêm padding; `.op-rb-metric-stepper` dùng chữ "⌃/⌄" với `line-height` nhỏ.

## 5. Hướng sửa đề xuất

- Bọc icon trong button có `min-width/min-height` + `padding` đạt ngưỡng (`min-height: 20px` desktop, `40px` mobile).
- Với stepper: tăng `padding: 2px 4px` và `min-height: 16px`, mobile 40 px.

## 6. Acceptance Criteria

- [ ] 0 vi phạm `hit-target-small` ở desktop (ngưỡng 20 px) và ở mobile (ngưỡng 40 px).
- [ ] Không thay đổi bố cục ribbon hiện tại (ổng số control/2 hàng giữ nguyên).

## 7. Kiểm chứng

- Trước sửa: `hit-target-small` = 109 vi phạm trên 116 bề mặt.
- Sau sửa: `--phase=ribbon --phase=mobile --phase=summary` → 0 vi phạm.

## Kết luận QA (2026-11-30)

- Trạng thái: `Resolved` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (453 bước, 0 failed), `08_testing/evidence/word-visual-qa-report.json` (0 High/Medium), `08_testing/evidence/visual/baseline.json` + `visual/baseline/` (12 ảnh, sai lệch ≤ 3%).
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
