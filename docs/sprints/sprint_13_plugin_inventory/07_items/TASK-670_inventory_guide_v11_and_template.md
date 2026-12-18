# [TASK-670] Cập nhật guide Sprint 13 v1.1 + TEMPLATE multi-role/UX checklist

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-670 / Sprint 13 — scope delta 2026-12-16 |
| Severity / trạng thái | **Medium** / **Done (Self-reviewed)** — guide v1.1 (68 ảnh chú thích) + TEMPLATE 1.1; reviewer độc lập Pending. Gap: ảnh §3 của 10 luồng vẫn baseline TR 4.4, chờ QA chụp lại trên UI mới (backlog) |
| Reporter / owner-agent | PM (`Self-reviewed`) / block bởi QA evidence |
| AC / dependency | `CONF-S13-002` AC-24..AC-28 · `TASK-668` · TR canonical bản mới |

## 1. Nhiệm vụ
- `docs/06_user_guides/sprint_13_inventory_user_guide.md` → **v1.1**: giữ lịch sử v1.0 (ghi rõ bản cũ thay thế), ảnh mới lấy từ evidence TR bản mới copy sang `assets/sprint_13_inventory/`, bôi đỏ đúng vùng (kể cả stepper/picker/toast/warehouse context); mỗi luồng thêm cột/đoạn "vai người thực hiện"; phản ánh 0 UUID/ngày `dd/MM/yyyy HH:mm`.
- `docs/06_user_guides/TEMPLATE.md` → bổ sung yêu cầu "vai người thực hiện" cho mỗi luồng + checklist UX (ngữ cảnh kho, không UUID, format ngày, stepper, toast, picker, multi-role).
- Chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs`; không sửa TR/evidence/code.

## 2. Điều kiện Done
- Guide v1.1 có ít nhất ảnh của luồng do Checker và do Thủ kho; template cập nhật; 0 link gãy; báo cáo PM nêu rõ reviewer độc lập Pending.
