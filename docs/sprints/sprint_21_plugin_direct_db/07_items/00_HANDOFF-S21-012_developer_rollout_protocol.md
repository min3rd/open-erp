# HANDOFF-S21-012 — Developer rollout/protocol retirement (TASK-609–612)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-012 / Developer work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao rollout sau khi nền 07 In Review; thứ tự 611/REFACTOR-8 → 610 → 609/612** / 1.0 / 2026-12-08 |
| Baseline | `develop` `86198b68` + working tree Sprint 21 docs 0.8 + Wave 1/2/3 code; PostgreSQL 16.16 thật, Redis 7.2; Kafka profile khi cần |
| Input | [DES-ARCH 0.8](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md); [DES-DB 0.8](../06_designs/db/01_DES-DB-S21-001_plugin_connection_schema_rls.md); [DES-API 0.8](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md); [ADR-003 0.8](../05_solutions/04_ADR-S21-003_protocol_disposition_rule_amendment.md); [SOL 0.8](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) §8; [REV-S21-001 1.3](../09_review/01_REV-S21-001_independent_design_review.md) PASS |
| Ràng buộc | Không bỏ gRPC/Proxy trước khi 9 plugin DIRECT/shadow có evidence; không sửa `AGENTS.md`/rules; tenant_id lấy context; 4 khuôn mẫu API; i18n/Zero-Emoji/stable ID nếu có UI; backend test PG/Redis thật, không H2/mock; không commit/push. |

## Package R1 — Manifest 2.1 + rollout 9 plugin (TASK-611, REFACTOR-8)

- **Write scope:** `plugins/*/plugin.json`, `plugins/*/src/main/resources/application.properties`, `src/backend/.../plugin/data/PluginManifest.java`, `PluginDescriptorRegistry.java`, `tools/open-erp-cli/**`, test manifest; cập nhật `TASK-611_*.md`, `REFACTOR-8_*.md`.
- **Không ghi:** `eventhub/**`, `PluginDataGrpcService.java`, `InternalEntityWriteProxyResource.java`, SDK, design/review.
- **Output:** schema 2.1 `database` (pool/quota/replica) + `cross_plugin_reads` (producer/contract/view/columns/version); validator allowlist fail-closed; 9 manifest cập nhật; config `plugin.data.mode`/`direct-enabled`/control URL per plugin, mặc định GATEWAY để rollback; direct/shadow rollout script/checklist theo SOL §8.
- **Kiểm chứng:** `mvn -f plugins/pom.xml -DskipTests -q package` PASS; test manifest thiếu/sai contract → `PLUGIN_CROSS_PLUGIN_CONTRACT_MISSING`; chạy ít nhất 1 plugin (catalog/employee) direct/shadow trên PG16.16 thật nếu control plane cấp được credential; ghi phần 9-plugin runtime Blocked nếu chưa đủ môi trường.

## Package R2 — Kafka form write/outbox (TASK-610)

- **Write scope:** `src/backend/.../eventhub/**`, `event_outbox` consumer/producer, test `.../eventhub/**`, config; cập nhật `TASK-610_*.md`.
- **Không ghi:** plugin manifests (R1), `PluginDataGrpcService`/Proxy (R3), SDK, migration V11 (trừ nếu cần migration outbox idempotent), design/review.
- **Output:** form write/cross-plugin ghi qua event/outbox transaction với direct DB; consumer idempotent/retry/DLQ; không gọi REST plugin khác; tenant isolation; metric.
- **Kiểm chứng:** test backend trên PG/Redis thật; nếu Kafka profile bật được (`docker compose --profile kafka up -d kafka`) test producer/consumer; nếu không, test outbox DB + relay stub và ghi Blocked Kafka runtime. Không H2/mock DB.

## Package R3 — Bỏ gRPC/Proxy + regression (TASK-609, TASK-612)

- **Chỉ sau khi R1/R2 bàn giao.** Write scope: `PluginDataGrpcService.java`, `InternalEntityWriteProxyResource.java`, gateway routes/config, `.../runtime/**`, test regression; cập nhật `TASK-609/612_*.md`.
- **Output:** inventory consumer gRPC/Proxy; tắt route mặc định/feature flag sau khi 9 plugin DIRECT/shadow; xóa code chết; regression 9 plugin + SaaS multi-tenant + SINGLE_COMPANY in-process + event/outbox.
- **Kiểm chứng:** compile/package; test PG/Redis thật; ghi rõ phần không chạy được (nếu thiếu runtime), không tuyên bố PASS khống.

## Bàn giao

- Task file `In Progress` → `In Review`; ghi file/lệnh/actual/blocker; không Done.
- Trả PM: task ID, file, build/test, actual, Blocked/Not Run. Không tuyên bố QA Pass/DoD.
- Thứ tự bắt buộc: R1/R2 trước R3; không xóa gateway khi rollout chưa có evidence.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM tạo work order rollout 609–612 sau khi 07 nền In Review; tách R1/R2/R3 để tránh xóa gateway sớm | READ 1.9; REV 1.3; DES/ADR 0.8 |
