# TASK-635 — Plugin tranche B: Entity/Repository + bỏ string table/column

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-635 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done 1.0 / High (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED)** — tranche B (employee/workflow/form) typed option (b); HANDOFF-S21-049/058/071; 52/52 test + live PU PoC PASS; AC-S21-19 Pass |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Plugin | **employee, workflow, form** (3 plugin) |
| Đầu vào | `CONF-S21-001` 1.4 (AC-S21-08/19); `ADR-S21-004` 1.2 §3/§4; `DES-DB` 0.14 §17.1.1; `REFACTOR-10`, `TASK-632` |
| depends_on / blocks | `REFACTOR-10` + `TASK-632` PoC + Design ready PASS / blocks `TASK-639`, QA |

## Mục tiêu / AC
Cho 3 plugin: chuyển 100% data access sang `@Entity` + typed Repository; bỏ string table/column/descriptor/`queryPage`/`PluginSqlQuery` trong code + manifest; đăng ký entity Entity Registry. Đồng thời chuyển cross-plugin write/form của `form` sang Kafka/outbox + gRPC theo `cross_plugin_v1.proto` (bỏ `EntityWriteProxyClient`, `FormEntityWriteClient` REST); giữ A1 M-12 B/idempotency/DLQ. Đọc contract view A2 bằng credential plugin. Ước tính: employee 65 descriptor/17 table, workflow 24/6, form 16/4.

## Write scope (chỉ)
`plugins/{employee,workflow,form}/src/main/**`, `plugins/{employee,workflow,form}/migrations/**`, `plugin.json` 3 plugin, test tương ứng. KHÔNG sửa sdk/backend/tranche khác/docs/rules.

## Output
Entity + repository typed, cross-plugin write qua gRPC/Kafka, manifest sạch string descriptor, test PASS, danh mục entity/repository.

## Kiểm chứng
`mvn -pl plugins/employee,plugins/workflow,plugins/form clean verify` PASS trên PostgreSQL/Redis/Kafka thật; grep string-based = 0; grep REST data call-site = 0; idempotency/replay PASS; cấm H2, cấm `.spec.ts`.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo item theo reservation | Chỉ thị 2026-12-14; ADR-S21-004 1.2 |
