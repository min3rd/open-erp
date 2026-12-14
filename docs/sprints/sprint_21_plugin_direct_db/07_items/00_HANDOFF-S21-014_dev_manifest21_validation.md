# HANDOFF-S21-014 — Developer sửa validation manifest 2.1 tại install/upgrade

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-014 / Developer work order / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Ready — PM giao follow-up R1b sau phát hiện của R1** / 1.0 / 2026-12-08 |
| Baseline | `develop` `86198b68` + working tree Sprint 21 (manifest 2.1 R1 In Review) |
| Input | [TASK-611](../07_items/TASK-611_rollout_9_plugins.md), [REFACTOR-8](../07_items/REFACTOR-8_manifest_schema_2_1_database_cross_plugin.md), [SOL 0.8](../05_solutions/01_SOL-S21-001_plugin_direct_db_solution.md) §7.4, [DES-API 0.8](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md), code `PluginAdminService.validateManifest2`, `PluginManifest`, `PluginDescriptorRegistry` |
| Phạm vi | `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/service/PluginAdminService.java`, test `PluginAdminService*`/manifest; cập nhật `TASK-611`/`REFACTOR-8` note. Không sửa plugin JSON/SDK/eventhub/design/review; không commit. |

## Vấn đề

`validateManifest2` chỉ chạy khi `schema_version=2.0`; manifest 2.1 (9 plugin R1) bỏ qua validation install/upgrade. Cần:

1. Chấp nhận `2.0` và `2.1`; gọi validator manifest 2.1 (`PluginManifest`/`PluginDescriptorRegistry`) cho `database` và `cross_plugin_reads` (producer/contract/view/columns/version), fail-closed `PLUGIN_CROSS_PLUGIN_CONTRACT_MISSING`.
2. Bổ sung field type đang dùng bởi 9 plugin 2.1 (kiểm tra thực tế: `integer`, `time`, `number`, …) vào `fieldTypes`; không nới type tùy tiện ngoài manifest hiện có.
3. Giữ backward-compatible 2.0; không đổi API contract.

## Kiểm chứng

- `mvn -f src/backend/pom.xml -DskipTests -q compile` PASS.
- Test manifest 2.1 hợp lệ/thiếu contract/sai view/sai version fail-closed; parse 9 manifest thật; 2.0 vẫn pass.
- Chạy targeted test PG/Redis thật nếu test cần DB; không H2/mock.
- Trả PM file/lệnh/actual/blocker; task note In Review, không Done/QA Pass.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM tạo follow-up từ phát hiện R1: validateManifest2 bỏ qua 2.1 | R1 handoff; TASK-611/REFACTOR-8 |
