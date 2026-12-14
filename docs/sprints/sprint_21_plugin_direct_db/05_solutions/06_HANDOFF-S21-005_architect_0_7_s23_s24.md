# HANDOFF-S21-005 — Architect 0.7 đóng S-23/S-24 sau 0.6

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-005 / Architect work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao Architect 0.7; 0.6 đã bàn giao M-08/M-09 + S-24, còn S-23** / 1.0 / 2026-12-08 |
| Owner / reviewer | `sdlc-pm` giao / `sdlc-architect` thực thi; reviewer độc lập re-check chung 0.6+0.7 |
| Baseline | `develop` `86198b68` + working tree Sprint 21 docs 0.6; PostgreSQL 16.16 thật |
| Input | [REV-S21-001 1.2](../09_review/01_REV-S21-001_independent_design_review.md) §0.8.6; [DES-DB 0.6](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md); [ADR-002 0.6](./03_ADR-S21-002_credential_migration_ownership.md); [DES-API 0.6](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md); [HANDOFF-S21-004 1.1](./05_HANDOFF-S21-004_architect_0_6_remediation.md); evidence 0.6 `06_designs/db/evidence_0_6/` |

## 1. Bối cảnh

`REV-S21-001` 1.2 chốt **FAIL trên 0.5** với M-08/M-09 High và S-23/S-24. Architect 0.6 đã sửa M-08/M-09 (`--role=<schema>_owner`, drop/reprovision contract view, post-restore re-grant, owner preflight, `DROP ROLE` rc=0) và đã xử lý S-24 bằng preflight catalog `pg_database` trước `has_database_privilege`, map DB thiếu → `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE` (V-API-32). **S-23 còn mở:** `openerp_verifier` có `INSERT` audit nhưng thiếu `USAGE, SELECT` trên `core_meta.plugin_db_audit_id_seq`, nên `VERIFIER_ROLE_USED` trực tiếp fail `permission denied for sequence`.

## 2. Phạm vi sửa (chỉ docs 05/06)

1. **S-23 — chọn một hướng và ghi rõ:**
   - (a) Grant `USAGE, SELECT` trên sequence audit cho `openerp_verifier` và cập nhật bảng grant/role; hoặc
   - (b) Không cho verifier insert audit trực tiếp; `VERIFIER_ROLE_USED` ghi qua function `SECURITY DEFINER`/app theo contract, bỏ yêu cầu grant trực tiếp.
2. Cập nhật nhất quán: DES-DB §5.1/§5.5/§14 (role/grant + audit), ADR-002 mục audit/role, DES-ARCH nếu luồng audit thay đổi; thêm V-S21/S-23 test vào §13.1 hoặc bảng verification.
3. **S-24:** xác nhận 0.6 đã đủ (catalog check + `_DRILL_UNAVAILABLE` + V-API-32); nếu còn câu/comment nói `has_database_privilege` trả `f` khi DB thiếu thì sửa thành raise `3D000`/catalog-first.
4. Ghi history **0.7** cho file đổi; không đổi mô hình Q1–Q14, không sửa M-08/M-09 đã đạt, không code/item/rule.

## 3. Output và kiểm chứng

- Cập nhật DES-DB/ADR-002 (và DES-ARCH nếu cần) lên **0.7**, nêu rõ hướng xử lý S-23, grant/role hoặc security-definer; S-24 closure.
- Test PostgreSQL 16.16 thật: nếu chọn (a), `SET ROLE`/login verifier rồi `INSERT INTO core_meta.plugin_db_audit ... RETURNING id` thành công, `UPDATE/DELETE` denied, app/migrator không bị ảnh hưởng; nếu chọn (b), verifier trực tiếp bị chặn nhưng luồng function/app ghi `VERIFIER_ROLE_USED` thành công. Lưu log ngắn trong `06_designs/db/evidence_0_7/`.
- Chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` exit 0.
- Trả PM: file/version, lựa chọn S-23, lệnh/test actual, phần Not Run. Không tuyên bố Design ready/Approved.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM tạo work order hẹp 0.7 đóng S-23 (verifier sequence/audit) và xác nhận S-24 đã xử lý trong 0.6; reviewer re-check chung 0.6+0.7 | PM; REV-S21-001 1.2 §0.8.6; HANDOFF-S21-004 1.1; evidence 0.6 |
