# TASK-634 — Plugin tranche A: Entity/Repository + bỏ string table/column

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-634 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done 1.0 / High (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED)** — tranche A (catalog/organization/in-app-notification) typed option (b); HANDOFF-S21-048/057/081; 20/20 test + live PU PoC PASS; AC-S21-19 Pass |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Plugin | **catalog, organization, in-app-notification** (3 plugin) |
| Đầu vào | `CONF-S21-001` 1.4 (AC-S21-08/19); `ADR-S21-004` 1.2 §3.1/§3.2; `DES-DB` 0.14 §17.1.1; `REFACTOR-10`, `TASK-632` (schema resolver PoC) |
| depends_on / blocks | `REFACTOR-10` + `TASK-632` PoC + Design ready PASS / blocks `TASK-639`, QA AC-S21-19 |

## Mục tiêu / AC
Cho 3 plugin: chuyển 100% truy cập dữ liệu sang `@Entity` + `PanacheRepositoryBase`/Repository typed; bỏ khai báo `table`/`columns`/`queries` descriptor string trong `plugin.json` (manifest 2.2), bỏ SQL builder/`PluginSqlQuery`/`queryPage` string. Đăng ký mọi entity vào Entity Registry. Đọc contract view `api_*_v` bằng credential plugin (DB-level, không REST/gRPC) theo A2. Giữ injection test AC-S21-08, pageThrough (không fix size=100), i18n/Stable ID/Zero-Emoji nếu có UI. Ước tính khối lượng từ inventory: catalog 81 descriptor/6 table, organization 23/5, in-app-notification 10/2.

## Write scope (chỉ)
`plugins/{catalog,organization,in-app-notification}/src/main/**`, `plugins/{catalog,organization,in-app-notification}/migrations/**`, `plugin.json` của 3 plugin, test tương ứng. KHÔNG sửa sdk/backend/plugin tranche khác/docs/rules.

## Output
Entity + repository typed cho 3 plugin, manifest bỏ string descriptor, migration checked, test PASS, danh mục entity/repository đã chuyển.

## Kiểm chứng
`mvn -pl plugins/catalog,plugins/organization,plugins/in-app-notification clean verify` PASS trên PostgreSQL thật; grep `PluginSqlQuery|queryPage\(|"table"|"columns"|"operation"` trong 3 plugin = 0 (theo miễn trừ DES-DB); schema resolver `(tenant,plugin)` đúng; cấm H2, cấm `.spec.ts`.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo item theo reservation, chia 9 plugin thành 3 tranche | Chỉ thị 2026-12-14; ADR-S21-004 1.2 |
