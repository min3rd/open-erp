# HANDOFF-S21-003 — Work order reviewer kỹ thuật độc lập re-check 0.5

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-003 / Reviewer work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — reviewer nhận việc; chưa Accepted** / 1.0 / 2026-12-08 |
| Owner / reviewer | `sdlc-pm` giao / `sdlc-qa` thực thi độc lập (không phải Architect, PM, QA sign-off hay khách hàng) |
| Baseline | `develop` commit `86198b68` + working tree Sprint 21 (docs 0.5 chưa commit); PostgreSQL 16.16 + Redis 7.2 thật |
| Input | [REV-S21-001 1.1](./01_REV-S21-001_independent_design_review.md); [SOL 0.5](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md); [ADR-001 0.5](../05_solutions/02_ADR-S21-001_plugin_db_access_model.md); [ADR-002 0.5](../05_solutions/03_ADR-S21-002_credential_migration_ownership.md); [ADR-003 0.5](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md); [DES-ARCH 0.5](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md); [DES-DB 0.5](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md); [DES-API 0.5](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md); [DES-UI 0.5](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md); [CONF-S21-001 1.1](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md); [HANDOFF-S21-002 1.9](../05_solutions/00_HANDOFF-S21-002_sdlc_architect_work_order.md) |
| Đọc tiếp | `REV-S21-001` 1.2 (kết quả re-check) / PM gate Design ready |

## 1. Mục tiêu và phạm vi

Re-check độc lập bản **0.5** để xác định M-06/M-07 và S-11…S-22 đã đóng đủ chưa, có bằng chứng runtime trên PostgreSQL 16.16 thật, trước khi PM xét **Design ready**. Đây là review thiết kế/runtime proof, **không** phải QA sign-off, không thay PM gate/DoD/closure.

Trong phạm vi:

1. M-06: restore/drill command, pre-provision DB/schema/owner, `pg_restore --schema`, drill không `--clean`, production `--clean --if-exists` kèm `--schema`, `prs_*` không tạo DB/schema.
2. M-07: verifier HEAD artifact/manifest/size/checksum/key, attestation/token one-time/TTL/scope, gate 5 tham số, metadata giả/checksum/key/location không tồn tại, token expired/reused/mismatch, metadata mutation sau token.
3. S-11…S-22: disposition và bằng chứng hiện có; mục chưa chạy ghi `Blocked`/`Not Run`, không PASS khống.
4. Version/ID/link S-16: 0.5 là bản hiện hành, không còn trỏ 0.4/1.6; `check-docs` phải exit 0.
5. Regression tối thiểu các nhóm đã PASS ở 1.1 nếu cần để bảo đảm 0.5 không làm hỏng: provisioning contract view, `NOBYPASSRLS`, `openerp_control`, cross-tenant/plugin, DDL denial, rotation/revoke, audit sequence.

Ngoài phạm vi: sửa thiết kế/code/rule; QA sign-off; PM Design ready/Approval/Closure; Q14 E2E đầy đủ (bước 08).

## 2. Môi trường và dữ liệu

- PostgreSQL 16.16 thật (container `openerp-postgres-primary`), Redis 7.2 (`openerp-redis`) — không H2/mock.
- Tạo database disposable mới `s21_review_r3` (owner `openerp`); role prefix `s21r3_*`; tenant A/B riêng; **không** dùng/ghi `openerp_dev`, `openerp_test`, file Sprint 19/20.
- Có thể dùng `pg_dump`/`pg_restore` trong container; drill DB riêng (`s21r3_drill`), production test DB riêng; drop sau test.
- Không đưa secret thật/PII vào báo cáo/evidence; dùng placeholder.

## 3. Output bắt buộc

1. Cập nhật **cùng file** [01_REV-S21-001](./01_REV-S21-001_independent_design_review.md) lên **1.2**, giữ nguyên body/lịch sử 1.0/1.1; thêm mục `0.8. Re-review 0.5` với:
   - Verdict **PASS/FAIL**; nếu FAIL ghi Must-fix mới (ID, mức, vị trí, bằng chứng, yêu cầu).
   - Bảng đóng M-06/M-07 + S-11…S-22 (Fixed/Accepted residual/Blocked/Not Run).
   - Bảng regression nhóm 1.1.
   - Version/hash các tài liệu đã đọc, không PASS dựa trên bản đã đổi giữa review.
2. Evidence mới trong `09_review/evidence_rev_1_2/`: SQL/script, log, output, danh sách hash/version, `check-docs` log. Không tách ảnh khỏi TR; đây là review evidence, không phải TR.
3. Không tạo báo cáo thứ hai; không sửa `05_solutions/**`, `06_designs/**`, `src/**`, `plugins/**`, `AGENTS.md`, `.agents/rules/**`, index/task board/work log/changelog.

## 4. Điều kiện PASS

- M-06: lệnh drill/production chạy đúng trên PG16.16; `prs_*` không có `CREATE DATABASE`/`CREATE SCHEMA`; 4 row; production fingerprint trước/sau không đổi; drill DB drop; fail-closed khi thiếu pre-provision/owner/CONNECT.
- M-07: row `VERIFIED` giả + checksum 64 hex + key/location không tồn tại **không** phát được attestation và gate chặn; token valid cho DDL pass; token expired/reused/wrong scope bị chặn; metadata đổi sau token → `_CHECKSUM_MISMATCH`; key revoke → `_UNVERIFIABLE`.
- S-11…S-22: mỗi mục có disposition rõ; PgBouncer/API runtime chưa test ghi `Blocked`/`Not Run`.
- `check-docs` exit 0; không còn link/version drift chặn.
- Không còn Must-fix mức High/Critical.

## 5. Cách kiểm chứng và báo cáo

- Ghi rõ lệnh/role/DB/tenant, actual/expected từng test; evidence phải tái lập được.
- Kết luận cuối chỉ là khuyến nghị reviewer; PM quyết định Design ready. Không tuyên bố `Approved`/`Design ready`/`QA Pass`.
- Trả cho PM: verdict, Must-fix/Should-fix, evidence index, `check-docs`, giới hạn/blocker và việc PM cần làm tiếp.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM tạo work order reviewer re-check 0.5; input/output/write scope/điều kiện PASS | PM sau Architect 0.5; REV-S21-001 1.1 |
