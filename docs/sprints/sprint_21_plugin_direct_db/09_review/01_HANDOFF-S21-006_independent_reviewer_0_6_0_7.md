# HANDOFF-S21-006 — Reviewer độc lập re-check 0.6 + 0.7 (Sprint 21)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-006 / Reviewer work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao reviewer độc lập re-check 0.6+0.7 sau M-08/M-09/S-23/S-24** / 1.0 / 2026-12-08 |
| Owner / reviewer | `sdlc-pm` giao / reviewer kỹ thuật độc lập `sdlc-qa` (không phải Architect/PM/QA sign-off/khách hàng) |
| Baseline | `develop` `86198b68` + working tree Sprint 21 docs 0.6/0.7 chưa commit; PostgreSQL 16.16 thật; DB/role disposable |
| Input | [REV-S21-001 1.2](./01_REV-S21-001_independent_design_review.md); [DES-DB 0.7](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md); [ADR-002 0.7](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md); [ADR-001 0.6](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md); [ADR-003 0.6](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md); [SOL 0.6](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md); [DES-ARCH 0.6](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md); [DES-API 0.6](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md); [DES-UI 0.6](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md); [HANDOFF-S21-004 1.2](../05_solutions/05_HANDOFF-S21-004_architect_0_6_remediation.md); [HANDOFF-S21-005 1.0](../05_solutions/06_HANDOFF-S21-005_architect_0_7_s23_s24.md); evidence 0.6 `06_designs/db/evidence_0_6/`; evidence 0.7 `06_designs/db/evidence_0_7/` |

## 1. Mục tiêu

Re-check độc lập **0.6 + 0.7** để xác nhận đóng **M-08/M-09 High**, **S-23/S-24**, không tái phát M-06/M-07; đủ điều kiện để PM xét Design ready. Không thay QA sign-off/Q14.

## 2. Phạm vi kiểm

1. **M-08 production restore có contract view:** tạo schema pre-provisioned + bảng + dữ liệu + contract view `api_*_v` owner `openerp_meta` phụ thuộc; Core drop view; `pg_restore --role=<schema>_owner --no-owner --no-privileges --schema=<schema> --clean --if-exists -j 1` exit 0; schema OID không đổi; 4 row; view reprovision owner `openerp_meta`, 4 row; re-grant `openerp_meta` SELECT + `<schema>_app` DML/sequence; fail-closed nếu thiếu.
2. **M-09 owner/cleanup:** drill + production object (table/sequence/index/function) thuộc `<schema>_owner`; `REVOKE ALL ON DATABASE` + `DROP ROLE prs_*` rc=0; tái hiện lệnh thiếu `--role` cho thấy owner `prs_*`/DROP ROLE fail (negative).
3. **S-23:** grant `USAGE, SELECT` sequence audit + policy audit INSERT/SELECT cho `openerp_verifier`; `INSERT ... RETURNING id` action `VERIFIER_ROLE_USED` rc=0; thiếu sequence/policy fail; `UPDATE/DELETE` denied; app/migrator không ảnh hưởng.
4. **S-24:** catalog `pg_database` trước `has_database_privilege`; DB thiếu `SQLSTATE 3D000` → `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`, không cấp role/key.
5. **M-06/M-07 regression:** drill pre-provisioned `--schema` không `--clean` 4 row/fingerprint; proof gate fake metadata/checksum/key/location bị chặn, token required/expired/reused/mismatch, mutation/key revoke/fingerprint/stale/retention; nếu không chạy lại toàn bộ, ghi rõ phần kế thừa 1.2 và lý do.
6. **Version/hash/consistency:** 05/06 đúng 0.6/0.7, history đầy đủ; không còn câu 0.5 mâu thuẫn M-08/M-09/S-23/S-24; link/anchor; `check-docs` exit 0.
7. **Regression tối thiểu:** role `NOBYPASSRLS`, provisioner chain, contract view grant/revoke, cross-tenant/plugin, GUC spoof, DDL denial, rotation/revoke, audit append-only; ghi Pass/Fail/Not Run.

## 3. Write scope và ràng buộc

- Chỉ ghi `docs/sprints/sprint_21_plugin_direct_db/09_review/**`: cập nhật `01_REV-S21-001_independent_design_review.md` lên **1.3** (giữ body 1.0/1.1/1.2, thêm mục 0.9 + history 1.3) và evidence `09_review/evidence_rev_1_3/`.
- Không sửa `04_confirmation/**`, `05_solutions/**`, `06_designs/**`, `src/**`, `plugins/**`, `AGENTS.md`, `.agents/rules/**`, item/TR.
- Không tuyên bố Design ready/Approved/Closed/QA Pass; không thay PM gate.
- DB/role disposable prefix riêng (gợi ý `s21_review_r4`/`s21r4_*`); không dùng/ghi `openerp_dev`/`openerp_test`; drop sau test. PostgreSQL 16.16 thật; không H2/mock.
- Q14 E2E/TR là bước 08, không thuộc re-check này; UI Sprint 21 N/A.

## 4. Output và điều kiện hoàn thành

- `REV-S21-001` **1.3**: verdict PASS/FAIL; bảng M-08/M-09/S-23/S-24 actual/expected; kết quả M-06/M-07 regression; new findings (nếu có) với severity; Blocked/Not Run.
- Evidence `evidence_rev_1_3/`: baseline/version hash, setup script/output, M-08/M-09 script/output, S-23/S-24 script/output, regression, check-docs, cleanup, evidence hash.
- Kết luận rõ: PASS chỉ khi **0 Critical/High mở** và S-23/S-24 đóng/được disposition; nếu FAIL phải nêu Must-fix cụ thể.
- Trả PM: file/version, lệnh test, actual, phần Not Run, việc PM cần làm.

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM tạo work order re-check 0.6+0.7 sau khi Architect bàn giao M-08/M-09/S-24 (0.6) và S-23 (0.7); reviewer độc lập chạy PostgreSQL 16.16 thật, cập nhật REV 1.3 | PM; HANDOFF-S21-004 1.2; HANDOFF-S21-005; REV 1.2; evidence 0.6/0.7 |
