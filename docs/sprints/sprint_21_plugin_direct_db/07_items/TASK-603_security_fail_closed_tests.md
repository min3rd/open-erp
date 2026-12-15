# TASK-603 — Security/fail-closed tests cross-tenant/plugin

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-603 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — security fail-closed tests (cross-tenant/GUC/DDL/leak); AC-S21-02/03 Pass |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-599, TASK-601, TASK-602 / TASK-618 / FEAT-72 |
| Write scope / baseline | `src/backend/src/test/java/.../plugin/db/**`, `scripts/qa/s21/**` / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Bộ test chứng minh tenant A không đọc/ghi tenant B, GUC spoof vô hiệu, SET ROLE/SESSION AUTHORIZATION fail, DDL runtime denied, credential revoke/expiry, audit append-only; không H2/mock.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-02, AC-S21-03, AC-S21-04, AC-S21-07 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.7 / ADR-002 0.7 / DES-ARCH-API 0.6 | Not Run |

## 3. Các thao tác

- [x] Viết JUnit 5 + script SQL trên PostgreSQL/Redis thật, role thật.
- [x] Bao phủ AC-S21-02/03/04/07; ghi residual `USAGE public`/TEMP/PgBouncer.
- [x] Chạy targeted test; lưu log evidence (`logs/sprint21-dev/` gitignored; QA chép vào TR).

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Backend test trên PostgreSQL/Redis thật, không H2/mock; frontend không viết `.spec.ts`.
- [x] Tenant isolation; không có UI/API mới nên i18n/4 khuôn mẫu/stable ID N/A.
- [ ] Reviewer/QA xác nhận (Developer không tự xác nhận thay QA).

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `bash scripts/qa/s21/run_package_e_checks.sh` (PostgreSQL 16.16 thật, DB disposable) | PASS — `S21E99_PACKAGE_E_DB_CHECKS=PASS`, `PACKAGE_E_RESULT=PASS` | `logs/sprint21-dev/package-e-db.log` |
| `mvn ... -Dtest=PluginDbSecurityFailClosedTest test` (PostgreSQL 16.16 thật + Redis 7.2) | PASS — 8 test, 0 failure/error/skip | `logs/sprint21-dev/junit-security-audit.log` |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` | PASS — exit 0 | `target/classes` |

## 5. Bàn giao và lịch sử

Files đổi, kiểm tra đã/chưa chạy, rủi ro/blocker, người nhận, bước tiếp. Chỉ Done khi reviewer/QA xác nhận; không tự chuyển Done từ build PASS.

**Bàn giao Developer (2026-12-08):**

- **Files đổi:** `src/backend/src/test/java/.../plugin/db/security/PluginDbSecurityFailClosedTest.java`; `scripts/qa/s21/run_package_e_checks.sh`; `scripts/qa/s21/verify_views_security.sql`; migration `V11.0.2__plugin_core_read_contract_views.sql` (invariant checks).
- **Bao phủ:** cross-tenant Core-read 0 row/tenant khác; GUC `app.current_tenant_id` spoof vô hiệu; base table Core + control-plane + tenant schema khác denied; DDL/`DROP`/`Create schema` denied; `SET ROLE`/`SET SESSION AUTHORIZATION` denied (test bằng login role thật); mapping `REVOKED` → 0 row; rotation generation giữ quyền; audit append-only (app/migrator insert, update/delete denied), action S-26 dài 41 ký tự, action lạ vi phạm CHECK; platform không đọc secret/key/attestation, không `BYPASSRLS`, không `SET ROLE` tenant; leak scan contract allowlist.
- **Môi trường JUnit:** PostgreSQL 16.16 thật + Redis 7.2, DB clone `openerp_test_s21e_clone` từ `openerp_dev` (đã áp V11) vì `openerp_test` có migration `10.3.4` không tồn tại trong working tree và build chung bị agent khác ghi `target/`; không H2/mock.
- **Residual đã ghi:** `USAGE public`/`TEMP` là residual chấp nhận (S-02); PgBouncer session pooling chưa test (S-03) — QA/TR; test dùng login role thật cho `SET SESSION AUTHORIZATION`, không dùng superuser giả lập.
- **Chưa kiểm:** API/platform runtime (`PLATFORM_ACCESS` app-layer cho endpoint platform) thuộc Package API/TASK-618; Core-read access audit dựa `log_statement='all'` của DBA (DES-DB §14) chưa test log sink.
- **Tiếp theo cho QA:** chạy lại script/JUnit trên PostgreSQL 16.16; đưa log vào `TR-S21-001`; kiểm residual PgBouncer nếu dùng.

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.2 | 2026-12-08 | Developer hoàn tất bộ test fail-closed + audit/platform boundary; chuyển In Review | HANDOFF-S21-008 1.0; DES-DB 0.8 §13–§14; ADR-002 0.8; actual PostgreSQL 16.16 |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
