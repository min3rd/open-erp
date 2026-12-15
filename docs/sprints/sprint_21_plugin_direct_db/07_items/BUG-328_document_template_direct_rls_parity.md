# BUG-328 — document-template DIRECT đọc 0 row do RLS legacy `app.tenant_id`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-328 / Bug / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **High** / **Resolved (QA TR-S21-001 1.6 PASS 2026-12-14; giữ qua TR 3.0 / REV 5.0 CLOSED)** — migration V1.0.2 + test PostgreSQL thật 16/16 policy op_plugin_tenant(); fresh install + upgrade parity PASS |
| Owner / phát hiện | `sdlc-developer` / W5-A local V11 rollout 2026-12-14 (`S21-034_03_w5a_direct_runtime.log`) |
| Môi trường / baseline | `feat/sprint-21-plugin-direct-db` working tree 2026-12-14; DB drill `openerp_s21v11r2`; 9 plugin runtime DIRECT thật (port 18201–18209); Core HTTP 18188 |
| Liên quan | TASK-611, TASK-625, AC-S21-13, AC-S21-04; DES-ARCH-S21-001 §17.6; DES-DB-S21-001 §4.1; `plugins/document-template/migrations/V1.0.0__document_template_schema.sql` §5 |

## 1. Tóm tắt

Khi `document-template` chạy `PLUGIN_DATA_MODE=DIRECT`, read `GET /api/v1/doctpl/templates?size=5` trả **200 `DOCTPL_TEMPLATE_LIST_SUCCESS` với `items=0`**, trong khi schema `tenant_815326cf_document_template.plg_doctpl_templates` có **6 row (3 ACTIVE)** và các plugin khác trả đúng số row. SQL thực thi thành công và không fallback gateway; dữ liệu bị **RLS lọc sạch** vì policy legacy đọc GUC `app.tenant_id` mà direct session (đúng thiết kế §17.6) không set.

## 2. Tái hiện

1. Dựng local V11 theo HANDOFF-S21-021/W5-A, tenant `815326cf-1a59-4c18-bb70-605399d6c6d8`, mode `DIRECT` cho `document-template`.
2. Chạy plugin runtime thật (`PLUGIN_DATA_MODE=DIRECT`, `plugin.data.direct-enabled=true`), gọi `GET /api/v1/doctpl/templates?size=5` với tenant + plugin service token.
3. Kỳ vọng: `items` khớp số row tenant trong bảng như GATEWAY. Thực tế: 200 nhưng `items=0`; log có `Plugin DB pool created ... generation=1`, không có `PLUGIN_DATA_PROTOCOL_RETIRED`/fallback.
4. Đối chiếu DB: `SELECT count(*)` = 6 row, 3 row `status='ACTIVE'`. Evidence `08_testing/evidence/logs/S21-034_03_w5a_direct_runtime.log`, mục `document-template`.

## 3. Nguyên nhân

`plugins/document-template/migrations/V1.0.0__document_template_schema.sql` §5 tạo policy cho 16 bảng:

```sql
USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
```

Direct pool không set `app.tenant_id` (DES-ARCH §17.6: "Không dựa GUC `app.tenant_id`/`app.current_tenant_id` cho direct read"), nên `current_setting(..., true)` trả NULL, `NULLIF(...)::uuid` = NULL và RLS lọc toàn bộ row. GATEWAY cũ set GUC qua session nên trước đây không lộ lỗi; đây là **regression parity khi chuyển DIRECT**, không phải lỗi fallback hay SQL.

## 4. Hướng xử lý

- Thêm migration additive `V1.0.2__tenant_rls_role_binding.sql`: `DROP POLICY` + `CREATE POLICY` lại 16 bảng với `tenant_id = public.op_plugin_tenant()`, giữ nguyên điều kiện phụ `WITH CHECK` (`scope_level <> 'SYSTEM'` cho `plg_doctpl_templates`; `NOT is_system_readonly` cho `plg_doctpl_template_versions`/`plg_doctpl_data_sources`).
- Rollback `V1.0.2__tenant_rls_role_binding.down.sql` khôi phục policy GUC cũ (không mất dữ liệu, không destructive).
- Cập nhật `plugins/document-template/plugin.json` migration entry + checksum/rollback checksum.
- Test trên PostgreSQL thật: role binding `op_plugin_tenant()` trả tenant A → thấy row tenant A; tenant B → 0 row; không set GUC.
- Không hạ AC-S21-13; QA retest `TR-S21-001` phải xác nhận DIRECT parity.

## 5. Kết quả xử lý (HANDOFF-S21-038, W8)

Đã triển khai trong working tree (chưa commit):

- `plugins/document-template/migrations/V1.0.2__tenant_rls_role_binding.sql` (mới): `DROP POLICY IF EXISTS` + `CREATE POLICY` lại 16 policy trên 16 bảng với `tenant_id = public.op_plugin_tenant()`; giữ `WITH CHECK` phụ `scope_level <> 'SYSTEM'` (`plg_doctpl_templates`) và `NOT is_system_readonly` (`plg_doctpl_template_versions`, `plg_doctpl_data_sources`); fail-fast `DOCTPL_RLS_BINDING_FUNCTION_MISSING` nếu Core chưa có hàm; đã test áp lại 2 lần không lỗi (idempotent).
- `plugins/document-template/migrations/V1.0.2__tenant_rls_role_binding.down.sql` (mới): khôi phục đúng policy GUC cũ, không drop bảng/index/dữ liệu.
- `plugins/document-template/plugin.json`: thêm migration `1.0.2` với `checksum`, `rollback_file`, `rollback_checksum`, `destructive=false`, `requires_backup=false`; không đổi version plugin.
  - Up sha256: `34eaa4925d8fc1be366690b5d3f12d764f1a5b10458f072cf70b60e3fd3dc764`
  - Down sha256: `aee03700d3f2c94829338c1ec2d7ff42f8618664822e2bcfc584100fd618ab4a`
- `DocumentTemplateTenantRlsRoleBindingPostgresTest` (mới) chạy PostgreSQL 16 thật: tạo database/schema tạm, áp `V1.0.0 -> V1.0.1 -> V1.0.2` theo đúng thứ tự Flyway, dựng `core_meta.plugin_db_role_binding` + `public.op_plugin_tenant()` thật và các LOGIN role (không `BYPASSRLS`, không set tenant GUC).
  - Tenant A ACTIVE: 3 template row (2 SYSTEM seed + 1 fixture); tenant B ACTIVE: 1 row; cùng một bảng vật lý nên chứng minh RLS chứ không chỉ schema isolation.
  - `PENDING` và không có binding: `op_plugin_tenant()` NULL, 0 row trên cả 16 bảng (fail-closed).
  - `WITH CHECK` chặn `scope_level='SYSTEM'`, `tenant_id` tenant khác và `is_system_readonly=true` (SQLSTATE 42501); insert TENANT hợp lệ vẫn thành công.
  - Down migration: 16 policy GUC được khôi phục; không set GUC đọc 0 row, set GUC đọc lại đủ row; dữ liệu không đổi.
  - Lệnh: `mvn -f plugins/pom.xml -B -ntp -pl document-template test` — exit 0, `Tests run: 16, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`.
  - Log: `docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs/S21-038_00_w8_document_template_rls.log` (`.gitignore` bỏ `logs/`, đã `git add -f`).
- Giới hạn kiểm chứng: plugin test không có `flyway-core` trên classpath (pom ngoài write scope) nên migration được áp bằng JDBC theo đúng thứ tự version; Core `PluginMigrationExecutor` vẫn xác minh checksum và áp cùng file khi nâng cấp thật. Chưa chạy lại runtime DIRECT 9 plugin/HTTP endpoint sau migration — QA retest `TR-S21-001` cần xác nhận `GET /api/v1/doctpl/templates` trả đúng row.
- Residual semantics: policy `USING` vẫn cho role đã bind đọc row `scope_level='SYSTEM'`/`is_system_readonly=true` của chính tenant (đây là dữ liệu seed cần render); cách ly cross-tenant và chặn ghi SYSTEM được giữ như `V1.0.0`. Không hạ AC-S21-13.

## 6. QA verdict

Chờ QA retest canonical `TR-S21-001` (HANDOFF-S21-035): xác nhận `GET /api/v1/doctpl/templates` dưới DIRECT trả đúng row tenant và GATEWAY parity, không tạo report riêng.

**Cập nhật W9 (2026-12-14):** đường **upgrade** đã được mở lại bằng BUG-329 fix (HANDOFF-S21-039): tenant có history `1.0.1 = sha256:28ef…` chạy `PluginMigrationExecutor` với manifest hiện hành áp đúng `V1.0.2` (không mismatch), 16 policy chuyển sang `public.op_plugin_tenant()`, role binding `ACTIVE` đọc 2 row seed / role không binding 0 row trên PostgreSQL 16 thật. Trạng thái vẫn giữ `Fixed — In Review`: chỉ QA `TR-S21-001` được chuyển Resolved/Pass sau retest end-to-end `GET /api/v1/doctpl/templates` dưới DIRECT. Bằng chứng: `S21-039_00_w9_upgrade_immutability.log`.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo bug từ W5-A DIRECT runtime; document-template 0/6 row, 3 ACTIVE, nguyên nhân RLS `app.tenant_id`; severity High (dữ liệu tenant vô hình khi DIRECT); giao W8 | `S21-034_03_w5a_direct_runtime.log`; TASK-611 0.8; DES-ARCH 0.12 §17.6 |
| 0.2 | 2026-12-14 | W8 hoàn tất migration `V1.0.2` (+ down), manifest checksum/rollback, test PostgreSQL thật 6 case mới (A=3, B=1, PENDING/MISSING=0, WITH CHECK chặn SYSTEM/cross-tenant/is_system_readonly, down khôi phục GUC); full module 16/16 PASS; trạng thái `Fixed — In Review`, chờ QA retest `TR-S21-001` | `S21-038_00_w8_document_template_rls.log`; HANDOFF-S21-038 |
| 0.3 | 2026-12-14 | W9 mở đường upgrade bị BUG-329 chặn: history `28ef…` → executor áp `V1.0.2`, 16 policy `op_plugin_tenant()`, DIRECT bound 2 row/unbound 0; giữ `Fixed — In Review`, chờ QA retest end-to-end | `S21-039_00_w9_upgrade_immutability.log`; HANDOFF-S21-039 |
