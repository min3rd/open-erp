# BUG-257: Bo góc vượt chuẩn "Sharp theme" — ribbon 8px, badge 10px, thẻ kiểu 6px, thẻ start 10px

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-257` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Bug (Design token / Hình dạng) |
| **Mức độ** | `Low` |
| **Trạng thái** | `Resolved` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | — |
| **Owner** | Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-11-29`, QA thị giác) |
| **Bằng chứng** | `08_testing/evidence/word-visual-qa-report.json` → rule `radius-too-large` (92 vi phạm; giá trị `8px` ×58, `10px` ×34) |

## 1. Mô tả lỗi & Tác động

Quy chuẩn dự án (`ui_ux_standards.md` §2) yêu cầu theme mặc định **SHARP** (`rounded-none` / `rounded-sm` ≤ 2 px). Thực tế đo được:

| Selector | Bo góc | Ghi chú |
| :--- | ---: | :--- |
| `.op-ribbon` (khung ribbon) | 8px | viền ngoài ribbon classic |
| `.op-comment-badge` | 10px | badge số bình luận |
| `.op-rb-style-card` | 6px | 5 thẻ kiểu trong gallery |
| `.op-app-card` (start screen) | 10px | 4 thẻ ứng dụng |
| `.op-word-file-dropdown` | 8px | menu Tệp |

Hệ quả thẩm mỹ: giao diện mang cảm giác "bo tròn consumer" không đồng nhất với các panel/drawer vuông vắn → nhìn thiếu chuyên nghiệp ở màn hình ERP.

## 2. Các bước tái hiện

1. 1440×900, mở tài liệu.
2. Đọc `getComputedStyle(el).borderTopLeftRadius` cho các selector trong bảng.

## 3. Kết quả mong đợi

- Mọi bề mặt chrome dùng token bo góc của theme (0 hoặc 2 px); badge/pill được phép `9999px` (hình viên thuốc) nhưng phải khai báo rõ.
- Không có giá trị 6/8/10 px rời rạc.

## 4. Nguyên nhân gốc

Nhiều rule hard-code `border-radius: 6px/8px/10px` trong `styles.css` thay vì dùng token `--op-radius*`.

## 5. Hướng sửa đề xuất

Thay bằng `var(--op-radius)` (0) / `var(--op-radius-sm)` (2px); riêng badge dùng `border-radius: 999px` có chú thích.

## 6. Acceptance Criteria

- [ ] `radius-too-large` = 0 ở mọi bề mặt (trừ pill/circle có khai báo).
- [ ] Ảnh chụp ribbon/menu/start screen không đổi bố cục, chỉ đổi góc.

## 7. Kiểm chứng

- Trước sửa: 92 vi phạm (`8px` 58, `10px` 34).
- Sau sửa: `--phase=ribbon --phase=shell --phase=summary` → 0.

## Kết luận QA (2026-11-30)

- Trạng thái: `Resolved` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (453 bước, 0 failed), `08_testing/evidence/word-visual-qa-report.json` (0 High/Medium), `08_testing/evidence/visual/baseline.json` + `visual/baseline/` (12 ảnh, sai lệch ≤ 3%).
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
