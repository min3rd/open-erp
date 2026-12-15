# TASK-636 — Plugin tranche C: Entity/Repository + bỏ string table/column

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-636 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done 1.0 / High (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED)** — tranche C (attendance/document-template/office-webapp) typed option (b); HANDOFF-S21-050/059/072; 169/169 test + live PU PoC PASS; AC-S21-19 Pass |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Plugin | **attendance, document-template, office-webapp** (3 plugin) |
| Đầu vào | `CONF-S21-001` 1.4 (AC-S21-08/19); `ADR-S21-004` 1.2 §3; `DES-DB` 0.14 §17.1.1; `REFACTOR-10`, `TASK-632` |
| depends_on / blocks | `REFACTOR-10` + `TASK-632` PoC + Design ready PASS / blocks `TASK-639`, QA |

## Mục tiêu / AC
Cho 3 plugin: chuyển 100% data access sang `@Entity` + typed Repository; bỏ string table/column/descriptor/`queryPage`/`PluginSqlQuery`; đăng ký entity Entity Registry; giữ A2 PII contract views (`api_employee_profile_v`, `api_form_response_v`) cho `document-template` bằng credential plugin; giữ RLS `op_plugin_tenant()` (BUG-328 fix cũ phải tiếp tục đúng sau migration). Ước tính: attendance 70 descriptor/21 table, document-template 51/16, office-webapp 11/3. Giữ injection test, pageThrough, i18n/Stable ID/Zero-Emoji.

## Write scope (chỉ)
`plugins/{attendance,document-template,office-webapp}/src/main/**`, migrations, `plugin.json`, test tương ứng. KHÔNG sửa sdk/backend/tranche khác/docs/rules.

## Output
Entity + repository typed cho 3 plugin, manifest sạch, migration checked, test PASS, danh mục entity/repository.

## Kiểm chứng
`mvn -pl plugins/attendance,plugins/document-template,plugins/office-webapp clean verify` PASS trên PostgreSQL thật; grep string-based = 0; document-template DIRECT 6 row/3 ACTIVE + RLS parity; cấm H2, cấm `.spec.ts`.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo item theo reservation | Chỉ thị 2026-12-14; ADR-S21-004 1.2 |
