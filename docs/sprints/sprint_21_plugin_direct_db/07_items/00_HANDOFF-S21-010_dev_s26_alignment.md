# HANDOFF-S21-010 — Developer sửa S-26 (audit action) theo Architect 0.8

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-010 / Developer work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao Developer cập nhật V11.0.0/enum theo DES-DB/DES-API 0.8** / 1.0 / 2026-12-08 |
| Baseline | `develop` `86198b68` + working tree Sprint 21 Wave 1 code (V11.0.0 đang `varchar(40)`, enum 38 action) |
| Input | [DES-DB 0.8](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) §3.5/§10.3/§13.1; [DES-API 0.8](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) §14.3/V-API-33; [ADR-002 0.8](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) §2.10; evidence `06_designs/db/evidence_0_8/01_s26_audit_action.log`; [REV-S21-001 1.3](../09_review/01_REV-S21-001_independent_design_review.md) §0.9.8 |

## Phạm vi

- `src/backend/src/main/resources/db/migration/V11.0.0__plugin_direct_db_control_plane.sql` (hoặc thêm `V11.0.5__plugin_db_audit_action_s26.sql` idempotent nếu V11.0.0 đã phát hành): `action varchar(64)`, CHECK đầy đủ 3 action `RESTORE_CONTRACT_VIEW_DROP`, `RESTORE_CONTRACT_VIEW_REPROVISION`, `RESTORE_CONTRACT_VIEW_REPROVISION_SKIPPED`; migration idempotent/rollback forward-only.
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/api/PluginDbCredentialAction.java`: thêm 3 enum value đúng tên.
- Test SQL/Java: insert 3 action (đặc biệt `_REPROVISION_SKIPPED` 41 ký tự) rc=0; action lạ vẫn vi phạm CHECK; app/migrator/verifier insert rc=0, UPDATE/DELETE denied; migration chạy 2 lần rc=0.
- Cập nhật `07_items/TASK-601_*.md` hoặc `TASK-596_*.md` (S-26 note) nếu cần; không tạo TR.

## Không ghi

`06_designs/**`, `05_solutions/**`, `09_review/**`, `04_confirmation/**`, `plugins/**`, rules; không commit/push.

## Kiểm chứng

- `mvn -f src/backend/pom.xml -DskipTests -q compile` exit 0.
- Chạy migration/test trên PostgreSQL 16.16 thật (`s21_dev_s26`/role `s21s26_*`, không dùng `openerp_dev`/`openerp_test`), lưu log ngắn; drop DB/role.
- Ghi actual/blocker vào task file; trả PM file đổi, lệnh/test, kết quả. Không tuyên bố Done/QA Pass.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM tạo work order hẹp S-26 code alignment sau Architect 0.8; Wave 1 Package A/B chưa có 3 action/varchar(64) | PM; REV 1.3 S-26; DES-DB/DES-API 0.8; evidence 0.8 |
