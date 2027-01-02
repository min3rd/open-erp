# TASK-548: QA Dual-Mode, Ảnh Minh chứng & Tài liệu PowerPoint (Backlog)

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-548` |
| **Thuộc Feature** | [FEAT-50](./FEAT-50_word_excel_powerpoint_editors.md) |
| **Loại** | QA Verification & Documentation |
| **Ưu tiên** | Medium (backlog) |
| **Trạng thái** | `Done (QA)` — hoàn tất khi mở lại Sprint 12 ngày `2027-01-02` ([TR-S12-017](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) 3.0) |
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

- [x] AC-548-01 Ảnh Desktop (`1440×900`) + Mobile (`390×844`) cho PowerPoint, đủ trạng thái `stage`, `selection`, `effects`, `sorter`, `slideshow`, `mobile-390` (`08_testing/evidence/task-476-*.png`, nhúng trong [TR-S12-017](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) 3.0 §14).
- [x] AC-548-02 `0` `console.error`; `mobile390 overflow = 0`, `mobile844 overflow = 0`; `0` upload request (`task-476-ppt-qa.json`). Nút điều khiển mobile ≥ `40px`; 9 handle vector resize/rotate cố ý giữ `10×10px` để không che nội dung slide trên màn `390px`.
- [x] AC-548-03 User Guide PowerPoint có ảnh ([UG-S12-001](../../../06_user_guides/sprint_12_office_webapp_user_guide.md) 2.0); Deployment & Developer Guide cập nhật lệnh test PPT, `verify-part-coverage.mjs` và thư viện độc lập `open-office-webapp@1.1.0` ([DEP-S12-001](../../../07_deployment_guides/office_webapp_deployment_guide.md) 1.1, [DEV-S12-001](../../../08_developer_guides/office_webapp_developer_guide.md) 1.2).
- [x] AC-548-04 Đối chiếu `AUDIT-S12-001`: các nhóm client PPT có bằng chứng trong `smoke.mts` (`720/720`), `part-coverage.json` (`100/100`), và `qa-ppt-full.mjs` (`PASS`); ghi rõ phần ngoài khả năng client/môi trường (desktop PowerPoint/LibreOffice binary không cài local, Cameo cần camera thật).
- [x] AC-548-05 `check-docs.mjs` `0` lỗi; báo cáo QA tổng hợp duy nhất [TR-S12-017](../08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) 3.0 có baseline & ngày `2027-01-02`.

## 3. Ngoài phạm vi

- Không thay đổi FR/AC của `TASK-476`.
- Không đóng Sprint 12; item này thuộc backlog sau khi chủ dự án mở lại PowerPoint.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-03 | Tách phần PowerPoint khỏi `TASK-478` để đóng Sprint 12 với phạm vi Word/Excel/PDF | PM Agent; chỉ đạo chủ dự án |
| 1.0 | 2027-01-02 | Hoàn tất QA Dual-Mode PowerPoint (`qa-ppt-full.mjs`), chụp 6 ảnh nghiệm thu mới + JSON hình học, cập nhật `TR-S12-017` 3.0 và bộ 3 tài liệu hướng dẫn (`UG-S12-001` 2.0, `DEP-S12-001` 1.1, `DEV-S12-001` 1.2) | QA / Developer Agent |
