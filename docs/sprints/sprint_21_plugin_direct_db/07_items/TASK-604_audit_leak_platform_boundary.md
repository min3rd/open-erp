# TASK-604 — Audit/leak và platform boundary

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-604 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — audit/leak/platform boundary; AC-S21-12 Pass, secret/PII scan 0 |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-601, TASK-603 / TASK-618 / FEAT-72 |
| Write scope / baseline | `src/backend/.../db/audit/**`, test log/audit, `scripts/qa/s21/**` / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Audit DDL/credential/Core-read/cross-plugin/platform; log không secret/PII; platform không đọc attestation/key/secret; `PLATFORM_ACCESS` audit/metric.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-12 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.7 / ADR-002 0.7 / DES-ARCH-API 0.6 | Not Run |

## 3. Các thao tác

- [x] Bổ sung audit action S-26 (`RESTORE_CONTRACT_VIEW_*`) + `action varchar(64)` theo DES-DB §14; grant chỉ role cần. (DES-DB §14 không quy định partition cụ thể → không thêm partitioning ngoài thiết kế.)
- [x] Scan contract/view/audit cho secret/PII; platform boundary test.
- [x] Test audit append-only, denial audit transaction riêng, platform không đọc secret/key/attestation.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Backend test trên PostgreSQL/Redis thật, không H2/mock; frontend không viết `.spec.ts`.
- [x] Tenant isolation; không có UI/API mới nên i18n/4 khuôn mẫu/stable ID N/A.
- [ ] Reviewer/QA xác nhận (Developer không tự xác nhận thay QA).

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `bash scripts/qa/s21/run_package_e_checks.sh` (PostgreSQL 16.16 thật) | PASS — action S-26 insert rc=0, action lạ vi phạm CHECK, audit append-only, platform boundary | `logs/sprint21-dev/package-e-db.log` |
| `mvn ... -Dtest=PluginDbSecurityFailClosedTest test` | PASS — audit/leak/platform tests | `logs/sprint21-dev/junit-security-audit.log` |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` | PASS — exit 0 | `target/classes` |

## 5. Bàn giao và lịch sử

Files đổi, kiểm tra đã/chưa chạy, rủi ro/blocker, người nhận, bước tiếp. Chỉ Done khi reviewer/QA xác nhận; không tự chuyển Done từ build PASS.

**Bàn giao Developer (2026-12-08):**

- **Files đổi:** migration `V11.0.2__plugin_core_read_contract_views.sql` (S-26 action widening/CHECK + invariant platform/audit); `PluginDbContractViewService` audit `META_ROLE_USED`/`VIEW_GRANT`/`VIEW_REVOKE` transaction riêng; `PluginDbSecurityFailClosedTest`; `scripts/qa/s21/verify_views_security.sql` (audit append-only, S-26, leak scan, platform boundary).
- **Đã chứng minh:** `plugin_db_audit.action varchar(64)`; CHECK có 3 action `RESTORE_CONTRACT_VIEW_DROP/_REPROVISION/_REPROVISION_SKIPPED` (41 ký tự); app/migrator INSERT nhưng UPDATE/DELETE denied; audit detail không chứa marker secret/PII; `openerp_platform` không `BYPASSRLS`, không đọc `plugin_db_secret`/`plugin_db_backup_key`/`plugin_db_backup_attestation`, không `SET ROLE` tenant.
- **Môi trường JUnit:** PostgreSQL 16.16 thật, DB clone `openerp_test_s21e_clone` từ `openerp_dev` (đã áp V11) do `openerp_test` có migration `10.3.4` không tồn tại trong working tree và build chung bị agent khác ghi `target/`; không H2/mock.
- **Chưa kiểm / residual:** Core-read access audit dùng PostgreSQL `log_statement='all'` + retention/redaction do DBA (DES-DB §14) — QA grep log sink trong TR; `PLATFORM_ACCESS` application-layer cho endpoint platform thuộc Package API/TASK-618 (chỉ test action DB + app-role insert); `PluginDbCredentialAction` (`db/api`, ngoài write scope) chưa thêm 3 action S-26 → Package B cần đồng bộ enum 1-1; DES-DB §14 không quy định partition nên không triển khai.
- **Tiếp theo cho QA:** chạy script/JUnit, kiểm log sink thật và TR canonical.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.2 | 2026-12-08 | Developer bổ sung audit S-26/append-only/platform boundary/leak scan; chuyển In Review | HANDOFF-S21-008 1.0; DES-DB 0.8 §3.5/§8/§13–§14; ADR-002 0.8 §2.10 |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
