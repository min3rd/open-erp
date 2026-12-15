# HANDOFF-S21-052 — Work order Wave 2B: proto cleanup, legacy dispatch, docs, grep evidence

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-052 / Work order (PM → Developer) / Sprint 21 |
| Trạng thái / phiên bản / cập nhật | **Prepared 0.1 / 2026-12-14 — dispatch sau Wave 2A** |
| Owner / reviewer | `sdlc-pm` giao / `sdlc-developer` nhận; `sdlc-qa` + `sdlc-pm` review |
| Baseline |Working tree sau Stage 1 + Wave 2A (bàn giao xong), chưa commit |

## 1. Gói Wave 2B (chỉ mở sau khi 2A xong — dependency code)

| Gói | Item | Write scope | Output |
| :--- | :--- | :--- | :--- |
| B1 | `TASK-640` | `src/backend/src/main/proto/**`, `src/backend/pom.xml`, `modules/plugin/data/**`, `modules/eventhub/grpc/**`, `src/plugin-gateway/src/main/proto|pom|java/**` | Xóa 2 proto trùng; wire `plugin-sdk` dependency; adapter gRPC stub → `@GrpcService`; grep `plugin_data.proto\|Execute(query_id)\|ExecuteBatch` = 0 |
| B2 | `TASK-641` | `modules/plugin/service/PluginRuntimeGatewayService.java`, `modules/eventhub/crossplugin/CrossPluginWriteTargetDispatcher.java`, `plugins/sdk/.../sdk/event/**` | Xóa legacy dispatch; `PluginEventPublisher` → Kafka; grep REST data = 0 |
| B3 | `TASK-638` | `docs/06_user_guides/**`, `docs/07_deployment_guides/**`, `docs/08_developer_guides/**` + TS enum `PluginDbReadFailureCode` + `vi.json`/`en.json` `plugin.db.read.*` | Guides đồng bộ; enum/i18n sync (gap TASK-633); user guide N/A có lý do; check-docs 0 error |
| B4 | `TASK-639` | `scripts/**`, `08_testing/evidence/logs/**` (log `S21-053_*`), `07_items/00_HANDOFF-S21-053_*` | Script + log grep REST data = 0 (`@Path` + path-string), string-based = 0, danh mục entity/repository 9 plugin, handoff QA |

## 2. Điều kiện mở
- Wave 2A (tranche A/B/C + scale-out) đã bàn giao; full backend suite chạy **tuần tự** (không song song) để tránh contamination `target`/DB như Stage 1.
- `check-docs` trên PM indexes = 0 error; mọi item In Review có handoff baseline/file/lệnh/kết quả.

## 3. Kiểm chứng chung
Tests trên PostgreSQL/Redis/Kafka thật; cấm H2, cấm `.spec.ts`; NO git commit/push/PR; mỗi gói write scope riêng, đọc `git status` trước sửa. Không tự sửa TR (QA owner) hoặc rules (PM owner).

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM chuẩn bị work order Wave 2B, chờ Wave 2A | Chỉ thị 2026-12-14; handoff Stage 1/2A |
