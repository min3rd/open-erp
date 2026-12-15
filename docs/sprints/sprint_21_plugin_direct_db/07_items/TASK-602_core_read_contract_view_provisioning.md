# TASK-602 — Core-read view và cross-plugin contract view

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-602 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Done (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED 2026-12-15)** — contract view api_*_v/PII allowlist A2; AC-S21-04 Pass (16/16 + A2) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-08 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.1; [SOL-S21-001](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) 0.6; [ADR-S21-001](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md) 0.6; [ADR-S21-002](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.7; [ADR-S21-003](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md) 0.6; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.6; [DES-DB](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.7; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 0.6; [DES-UI](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.6 (N/A) |
| depends_on / blocks / parent | TASK-601 / TASK-603, TASK-611 / FEAT-72 |
| Write scope / baseline | `src/backend/.../modules/plugin/db/view/**`, migration `V11.0.2__plugin_core_read_contract_views.sql`, test / `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7; Design ready `REV-S21-001` 1.3 PASS + PM gate 2026-12-08 |

## 1. Mục tiêu và scope

Tạo `core_read.user_scope_v`/`user_manager_edge_v`/`department_closure_v` lọc `op_plugin_tenant()`; contract view producer/consumer allowlist, owner `openerp_meta`, grant consumer `_app`, audit.

## 2. AC và truy vết

| AC | Kịch bản/điều kiện | Design/version | Test/evidence |
| :--- | :--- | :--- | :--- |
| AC-S21-04 | Theo CONF 1.1; chi tiết tại mục 1 và design link | CONF 1.1; DES-DB 0.7 / ADR-002 0.7 / DES-ARCH-API 0.6 | Not Run |

## 3. Các thao tác

- [x] Tạo view `security_barrier`, grant `tenant_<id8>_reader`; cấm bảng gốc Core.
- [x] `PluginDbContractViewService` đọc manifest/allowlist, preflight role/cột, tạo view, revoke CREATE, grant consumer.
- [x] Test cross-tenant 0 row, base table denied, contract view chỉ tenant hiện tại, rotation generation, revoke mất quyền.
- [x] Migration `V11.0.2__plugin_core_read_contract_views.sql`: reassert `core_read` view owner `openerp_meta`, `security_barrier`, lọc `op_plugin_tenant()`, grant reader hiện có, revoke base-table grant.

## 4. Tiêu chí và kiểm chứng

- [x] Đáp ứng AC/thiết kế hiện hành, có diff và docs liên quan.
- [x] Backend test trên PostgreSQL/Redis thật, không H2/mock; frontend không viết `.spec.ts`.
- [x] Tenant isolation; không có UI/API mới nên i18n/4 khuôn mẫu/stable ID N/A.
- [ ] Reviewer/QA xác nhận (Developer không tự xác nhận thay QA).

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| `mvn -f src/backend/pom.xml -DskipTests -q compile` (JDK 21, Maven 3.9.12) | PASS — exit 0 | `target/classes` |
| `bash scripts/qa/s21/run_package_e_checks.sh` (PostgreSQL 16.16 thật, DB disposable `openerp_test_s21e`) | PASS — `S21E99_PACKAGE_E_DB_CHECKS=PASS`, `PACKAGE_E_RESULT=PASS` | `logs/sprint21-dev/package-e-db.log` |
| `mvn ... -Dtest=PluginDbContractViewServiceTest test` (PostgreSQL 16.16 thật + Redis 7.2, không H2/mock) | PASS — 5 test, 0 failure/error/skip | `logs/sprint21-dev/junit-contract-view.log` |

## 5. Bàn giao và lịch sử

Files đổi, kiểm tra đã/chưa chạy, rủi ro/blocker, người nhận, bước tiếp. Chỉ Done khi reviewer/QA xác nhận; không tự chuyển Done từ build PASS.

**Bàn giao Developer (2026-12-08):**

- **Files đổi:** `src/backend/src/main/resources/db/migration/V11.0.2__plugin_core_read_contract_views.sql`; `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/db/view/PluginDbContractCatalog.java`; `.../PluginDbContractViewService.java`; `src/backend/src/test/java/.../plugin/db/view/PluginDbContractViewServiceTest.java`; `scripts/qa/s21/run_package_e_checks.sh`; `scripts/qa/s21/verify_views_security.sql`.
- **Hành vi:** migration tái khẳng định 3 view `core_read.*` (`security_barrier`, `WHERE tenant_id = public.op_plugin_tenant()`), owner `openerp_meta`, grant `tenant_<id8>_reader`, revoke base-table Core cho reader. Service allowlist 7 contract §7.4/ADR-001 §2.6, preflight role/schema/cột fail-closed, tạo view owner `openerp_meta`, chỉ grant `SELECT` cho `<consumer_schema>_app`, revoke `CREATE` ngay, upsert `plugin_cross_plugin_grant`, audit `META_ROLE_USED`/`VIEW_GRANT`/`VIEW_REVOKE` transaction riêng.
- **Môi trường JUnit:** chạy trên PostgreSQL 16.16 thật + Redis 7.2, DB clone `openerp_test_s21e_clone` từ `openerp_dev` (đã áp V11) vì `openerp_test` hiện có migration `10.3.4` không tồn tại trong working tree (Flyway validation fail) và build chung bị agent khác ghi `target/`; không dùng H2/mock. Lệnh/DB/config ghi trong log `logs/sprint21-dev/` hoặc TR khi QA chạy lại.
- **Chưa kiểm:** chưa gọi service từ lifecycle/provisioning (cần wiring ở task tích hợp); manifest `cross_plugin_reads`/`contract_views` chưa tồn tại nên allowlist hiện là code-owned; `PluginDbCredentialAction` (`db/api`, ngoài write scope) chưa có 3 action S-26.
- **Rủi ro/blocker:** header DES-DB/ADR 0.8 vẫn ghi “Design ready NOT READY/Pending” trong khi work order PM ghi READY — PM/Architect cần đối soát; enum audit S-26 cần Package B cập nhật để đồng bộ 1-1.
- **Tiếp theo cho QA:** chạy lại 2 lệnh test trên môi trường PostgreSQL 16.16; xác nhận 5 kịch bản contract (tenant A/B, GUC spoof, revoke, rotation, preflight thiếu grant).

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.2 | 2026-12-08 | Developer hoàn tất Package E (view/core-read/contract service + SQL/JUnit); chuyển In Review | HANDOFF-S21-008 1.0; DES-DB 0.8 §3.6–3.7/§5.5/§6–§8/§13–§14; ADR-002 0.8; actual PostgreSQL 16.16 |
| 0.1 | 2026-12-08 | PM tạo item sau Design ready; giao Developer/QA theo dependency | READ-S21-001 1.3; CONF 1.1; DES-DB 0.7 |
