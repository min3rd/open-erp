# HANDOFF-S21-023 — Remediation REV-S21-001 1.4 (TASK-621/622/623)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-023 / Architect work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao Architect** / 1.0 / 2026-12-09 |
| Baseline | `develop` `86198b68` + working tree; `REV-S21-001` **1.4 FAIL**; DES-ARCH 0.9; DES-DB 0.9; DES-API 1.2; CONF-S21-001 1.2; TASK-621/622/623 In Progress |
| Write scope | `05_solutions/04_ADR-S21-003_*.md` (chỉ nếu cần), `06_designs/architecture/01_DES-ARCH-S21-001_*.md`, `06_designs/db/01_DES-DB-S21-001_*.md`, `06_designs/api/01_DES-API-S21-001_*.md`; không sửa code/test/TR/item/CONF/rules |
| Không thuộc scope | Implement code; QA sign-off; PM Design ready/Approval; commit/push |

## 1. Must-fix từ REV 1.4

1. **M-10 — Target applier exposure:** endpoint `POST /api/v1/{targetPlugin}/internal-entity-write` có thể bị gọi qua runtime gateway/in-process gate công khai. Thiết kế phải bảo đảm chỉ Core dispatcher gọi được: path nội bộ không route qua public gateway, service token Core-minted có audience/scope/tenant/plugin đích, target validate; in-process chỉ Core. Ghi rõ filter/allowlist/negative test.
2. **M-11 — Producer/field authorization:** mọi plugin ACTIVE hiện có thể ghi entity `TENANT` của plugin khác. Phải kiểm tra mapping form (`target_plugin`, `target_entity`, field allowlist) và quan hệ producer→target; từ chối/audit field ngoài mapping, target không thuộc plugin, producer không được phép. Nêu rõ nguồn mapping/manifest và test âm.
3. **M-12 — Late-success sau ack-timeout:** target ghi thành công sau khi form đã `FAILED` do timeout; cần reconcile/không để form `FAILED` vĩnh viễn. Đề xuất policy an toàn (ví dụ status `LATE_APPLIED`/reconcile job, hoặc không timeout terminal trước cửa sổ retry) và ghi rõ nếu đây là residual mới **phải người dùng duyệt**; không tự chấp nhận.
4. **M-13 — Duplicate settlement contract:** thống nhất 200 `_DUPLICATE` vs 409 `_ALREADY_SETTLED` trên DES-ARCH/DES-API/DES-DB; chọn một semantics, cập nhật test matrix.
5. **M-14 — Residual docs:** DES-ARCH/TASK-622 còn ghi residual atomicity “chưa được duyệt” trái CONF 1.2; cập nhật đúng “đã duyệt 2026-12-09” và không mở rộng residual sang M-12.
6. **S-27…S-32:** migration numbering, retry/backoff config, status mapping, rollback E2E target legacy, checkpoint semantics, PII at-rest — xử lý hoặc ghi lý do/owner.

## 2. Gate

- Cập nhật version/status DES; Design ready vẫn **NOT READY** đến khi reviewer re-check.
- `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` 0 lỗi.
- Không sửa code/test/TR/item; PM cập nhật item/DoD.
- Nếu M-12 cần quyết định người dùng, ghi rõ blocker và đề xuất; không tự duyệt.

## 3. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-09 | PM mở remediation sau REV-S21-001 1.4 FAIL (M-10/M-11/M-12 High; M-13/M-14 Medium; S-27…S-32) | REV-S21-001 1.4; HANDOFF-S21-022; CONF 1.2; DES-ARCH 0.9; DES-API 1.2; DES-DB 0.9 |
