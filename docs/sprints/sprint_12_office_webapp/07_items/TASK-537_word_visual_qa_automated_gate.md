# TASK-537: Đưa QA thị giác vào gate tự động (ngưỡng đo + so ảnh nền) để chặn hồi quy giao diện

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-537` |
| **Sprint** | Sprint 12 — `office-webapp` Plugin |
| **Loại** | Task (QA tooling / Quality gate) |
| **Mức độ** | `Low` |
| **Trạng thái** | `Done` (QA ký `2026-11-30`, xem kết luận cuối tài liệu) |
| **Phụ thuộc** | `TR-S12-007` |
| **Owner** | QA Agent + Frontend Developer Agent |
| **Người báo cáo** | QA Agent (`2026-11-29`) |
| **Bằng chứng** | Driver `plugins/office-webapp/web/scripts/qa-word-visual-audit.mjs`, report `08_testing/evidence/word-visual-qa-report.json` |

## 1. Vấn đề

Đợt này QA thị giác chạy thủ công: chụp 116 ảnh + 676 phép đo, nhưng chưa có **ngưỡng chặn** trong gate. Nếu không đưa vào CI, các lỗi đã ghi (BUG-250…259) rất dễ tái phát mà không ai biết.

## 2. Phạm vi công việc

1. Thêm `--fail-on=high` cho `qa-word-visual-audit.mjs`: thoát mã 1 khi có vi phạm mức `High` (mặc định hiện chỉ in ra).
2. Thêm script npm `office:ui:visual` chạy `--phase=summary` + so sánh số vi phạm với baseline JSON đã commit.
3. So ảnh nền (baseline) cho ~12 bề mặt ổn định (`shell/word-home-1440`, `ribbon/home-classic-1440`, `panels/comments-1440`, `dialogs/file-menu-1440`, `mobile/word-home-390`, `dark/word-home-1440`…) bằng `qa-pixel-diff.mjs` với ngưỡng cảnh báo (ví dụ > 3% pixel khác).

## 3. Acceptance Criteria

- [ ] `npm run office:ui:visual` chạy được trên máy sạch, exit 0 khi baseline đạt.
- [ ] Cố tình đổi `--op-word-surface` sang màu lạ → gate fail (chứng minh ngưỡng có tác dụng).
- [ ] Baseline nằm trong `08_testing/evidence/visual/baseline/` và có tài liệu cách cập nhật.

## 4. Kiểm chứng

Chạy 2 lần: lần 1 với code hiện tại (kỳ vọng fail do BUG-250…259 – chấp nhận, ghi rõ trong gate), lần 2 sau khi sửa các lỗi `High` (kỳ vọng pass).

## Kết luận QA (2026-11-30)

- Trạng thái: `Done` — QA chạy lại toàn bộ ma trận Word trên bundle mới nhất.
- Bằng chứng: `08_testing/evidence/word-full-qa-report.json` (p6 14/14, p3 65/65), `08_testing/evidence/word-visual-qa-report.json`, `plugins/office-webapp/web/scripts/qa-word-visual-regression.mjs`.
- Ghi chú: các vi phạm còn lại chỉ ở mức `Low` do mật độ ribbon bám Word (nút 20×12, hàng Arrange 18 px) và đã ghi trong baseline thị giác; không còn `Critical`/`High`/`Medium`.
