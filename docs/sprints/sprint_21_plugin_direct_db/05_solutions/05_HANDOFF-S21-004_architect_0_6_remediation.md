# HANDOFF-S21-004 — Architect 0.6 remediation cho M-06 production restore

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-004 / Architect work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **0.6 đã bàn giao: M-08/M-09 Fixed runtime + S-24 addressed; S-23 chuyển HANDOFF-S21-005 (Architect 0.7); chờ reviewer re-check 0.6+0.7** / 1.2 / 2026-12-08 |
| Owner / reviewer | `sdlc-pm` giao / `sdlc-architect` thực thi; reviewer độc lập re-check |
| Baseline | `develop` `86198b68` + working tree Sprint 21 docs 0.5; PostgreSQL 16.16 thật |
| Input | [REV-S21-001 1.2](../09_review/01_REV-S21-001_independent_design_review.md) (**FAIL trên 0.5: M-08/M-09 High; S-23/S-24 Should-fix; M-07 Fixed**); [DES-DB 0.5](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md); [ADR-002 0.5](./03_ADR-S21-002_credential_migration_ownership.md); [ADR-003 0.5](./04_ADR-S21-003_protocol_disposition_rule_amendment.md); [DES-ARCH 0.5](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md); [DES-API 0.5](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md); [HANDOFF-S21-002 1.9](./00_HANDOFF-S21-002_sdlc_architect_work_order.md) |

## 1. Bối cảnh và bằng chứng

Reviewer độc lập chạy `pg_restore` thật trên PostgreSQL 16.16 (`s21_review_r3`, role `s21r3_*`) và ghi nhận M-06 **chưa đóng** cho production restore/drill ownership:

1. Drill `pg_restore --no-owner --no-privileges --schema=<schema> -j 1` không `--clean`: exit 0, 4 row, production fingerprint không đổi; **nhưng table sau restore thuộc `prs_*`, không thuộc `<schema>_owner`** như DES-DB §11.3 yêu cầu.
2. Production `pg_restore ... --schema=<schema> --clean --if-exists`: exit 1 với `must be owner of table ...`; contract view `api_*_v` phụ thuộc bảng làm `DROP TABLE` fail; row không về 4; fingerprint production chưa xác minh.
3. Restore role `prs_*` không chạy với `--role=<schema>_owner` / `SET ROLE`; `--no-owner` tạo object thuộc `prs_*`; `--clean` không thể alter/drop object thuộc `<schema>_owner`/`openerp_meta`.
4. Cần khẳng định `prs_*` không `CREATE DATABASE`/`CREATE SCHEMA`, schema/object owner đúng, contract view được Core drop/reprovision trước/sau restore.

`REV-S21-001` 1.2 chốt chính thức hai Must-fix High **M-08** (production restore fail và ghi dở khi có contract view phụ thuộc) và **M-09** (object sau restore thuộc `prs_*`, `DROP ROLE` fail); M-06 drill/pre-provision/`--schema`/preflight đạt, M-07 **Fixed runtime** (harness lỗi trước đó đã sửa; không thiết kế lại M-07).

**Should-fix S-23/S-24 cũng phải đóng trong 0.6:**
- **S-23:** `openerp_verifier` có `INSERT` audit nhưng thiếu `USAGE, SELECT` trên `core_meta.plugin_db_audit_id_seq`; `VERIFIER_ROLE_USED` fail. Cấp sequence grant cho verifier hoặc ghi audit bằng security-definer function; test `INSERT ... RETURNING id`.
- **S-24:** Preflight `has_database_privilege(prs,'<missing_db>','CREATE')` raise `ERROR: database ... does not exist` (SQLSTATE `3D000`), không trả `f`; caller phải catch và map `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`; thêm negative test DB thiếu.

## 2. Phạm vi sửa (chỉ docs 05/06)

1. **Command restore:** thêm `--role=<schema>_owner` (hoặc lệnh `SET ROLE` tương đương đã test) cho cả drill và production; giữ `--no-owner --no-privileges --schema=<schema>`; drill không `--clean`; production `--clean --if-exists`; object sau restore thuộc `<schema>_owner`.
2. **Contract view:** trước production restore, Core drop/reprovision `api_*_v` (owner `openerp_meta`) hoặc dùng thứ tự restore đã test; test có view phụ thuộc; sau restore reprovision/grant.
3. **Preflight:** `has_database_privilege(prs, target_db, 'CREATE')=f`; `prs_*` `CREATE SCHEMA`/`CREATE DATABASE` fail; schema owner + toàn bộ object owner `<schema>_owner`; legacy owner → `PLUGIN_DB_RESTORE_OWNER_NOT_MIGRATED`; `REVOKE CREATE/CONNECT ON DATABASE ... FROM PUBLIC` trong pre-provision/runbook.
4. **S-23:** grant `USAGE, SELECT` trên `core_meta.plugin_db_audit_id_seq` cho `openerp_verifier` (hoặc security-definer audit function), test `VERIFIER_ROLE_USED` `INSERT ... RETURNING id`; cập nhật §5.1/§5.5/§14.
5. **S-24:** sửa preflight/comment/test: DB thiếu raise SQLSTATE `3D000`; caller catch và map `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`; thêm negative test.
6. **Tài liệu:** DES-DB §5.6/§11.3/§11.4/§13.1/§17; ADR-002 §2.11.2/§6; ADR-003 §2.1.1; DES-ARCH §6.4/§9.2/§13/§15; DES-API §11/§18; runbook; thêm V-S21-71… và history 0.6.
7. **Không đổi** mô hình Q1–Q14, M-07 (đã Fixed); không code/item/rule.

## 3. Output và kiểm chứng

- Cập nhật SOL/ADR-002/ADR-003/DES-ARCH/DES-DB/DES-API lên **0.6** (SOL/ADR-001/UI có thể giữ 0.5 nếu không nội dung; ghi history).
- Chạy PostgreSQL 16.16 thật: drill + production restore có contract view; log actual/expected; object owner; 4 row; fingerprint production trước/sau; drill DB drop; `check-docs` exit 0.
- Trả PM: file/version, lệnh test, kết quả, phần còn Blocked/Not Run. Không tuyên bố Design ready/Approved.

## 4. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | PM tạo work order remediation 0.6 từ evidence M-06 reviewer 1.2 (production restore/owner/contract view); chưa chốt verdict cuối | PM; REV-S21-001 1.2 evidence `09_review/evidence_rev_1_2/02_m06_restore_drill_output.log` |
| 1.0 | 2026-12-08 | PM chuyển Ready, giao Architect 0.6: `--role=<schema>_owner`, preflight owner, contract view drop/reprovision, test drill/production; M-07 chỉ rà consistency nếu reviewer chốt | PM; evidence M-06; reviewer 1.2 in progress |
| 1.1 | 2026-12-08 | PM bổ sung kết quả cuối `REV-S21-001` 1.2 (FAIL 0.5: **M-08/M-09 High**, S-23/S-24 Should-fix; M-06 drill/M-07 Fixed) và mở rộng phạm vi 0.6 đóng S-23 (sequence grant verifier) + S-24 (preflight `3D000`/map `_DRILL_UNAVAILABLE`); yêu cầu reviewer re-check 0.6 | PM; REV-S21-001 1.2 §0.8; evidence `evidence_rev_1_2/` |
| 1.2 | 2026-12-08 | PM đối soát 0.6: DES-DB/ADR-002/ADR-003/DES-ARCH/DES-API/SOL/ADR-001/UI 0.6; evidence `evidence_0_6/` đạt drill 4 row/owner/`--role`, production có view drop/reprovision, 4 row, owner, `DROP ROLE` rc=0, fingerprint unchanged; S-24 addressed bằng catalog check + `_DRILL_UNAVAILABLE`; **S-23 chuyển HANDOFF-S21-005** (Architect 0.7) trước re-check | PM; architect handoff 0.6; evidence `06_designs/db/evidence_0_6/` |
