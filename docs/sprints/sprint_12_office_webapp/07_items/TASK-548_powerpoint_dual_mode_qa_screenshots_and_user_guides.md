# TASK-548: QA Dual-Mode, Ảnh Minh chứng & Tài liệu PowerPoint (Backlog)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-548` |
| **Thuộc Feature** | [FEAT-50](./FEAT-50_word_excel_powerpoint_editors.md) |
| **Loại** | QA Verification & Documentation |
| **Ưu tiên** | Medium (backlog) |
| **Trạng thái** | `Open` — **backlog, ngoài phạm vi đóng Sprint 12** (PowerPoint tạm dừng 2026-12-03) |
| **Phụ thuộc** | [`TASK-476`](./TASK-476_powerpoint_stage_svg_overlay_slideshow.md) |
| **Owner** | QA Agent / Developer Agent |
| **Nguồn** | Tách từ phần PowerPoint của [`TASK-478`](./TASK-478_dual_mode_qa_screenshots_and_user_guides.md) theo chỉ đạo chủ dự án 2026-12-03 |

---

> **Cập nhật 2026-12-04:** Chủ dự án chốt mở **đợt triển khai riêng cho PowerPoint** sau khi các tồn đọng BUG-276/hiệu năng file lớn đã xong; item tiếp tục giữ trong backlog, không tính vào phạm vi đóng Sprint 12 hiện tại.

## 1. Mục tiêu

Khi `TASK-476` được mở lại, hoàn tất phần QA và tài liệu còn lại cho PowerPoint:

1. Desktop 1440×900 / 1280×800 + Mobile 390×844 / 844×390 cho `.pptx`: stage, thumbnail, slide sorter, slideshow, transition/animation/Morph, comments, export.
2. Ảnh minh chứng thật + JSON đo `scrollWidth/innerWidth`, touch target ≥ 40 px, 0 `console.error`.
3. Bổ sung User Guide PowerPoint (ảnh), Deployment/Developer Guide và đối chiếu `AUDIT-S12-001` cho các nhóm client PPT.

## 2. Acceptance checklist

- [ ] AC-548-01 Ảnh Desktop + Mobile cho PowerPoint, đủ trạng thái stage/slideshow/panel.
- [ ] AC-548-02 0 `console.error`; mobile overflow 0; touch ≥ 40 px.
- [ ] AC-548-03 User Guide PowerPoint có ảnh; Developer Guide cập nhật lệnh test PPT.
- [ ] AC-548-04 Đối chiếu AUDIT-S12-001: các nhóm client PPT có ca PASS hoặc ghi rõ ngoài khả năng client.
- [ ] AC-548-05 `check-docs.mjs` 0 lỗi; báo cáo QA có baseline + ngày.

## 3. Ngoài phạm vi

- Không thay đổi FR/AC của `TASK-476`.
- Không đóng Sprint 12; item này thuộc backlog sau khi chủ dự án mở lại PowerPoint.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-03 | Tách phần PowerPoint khỏi `TASK-478` để đóng Sprint 12 với phạm vi Word/Excel/PDF | PM Agent; chỉ đạo chủ dự án |
