# TASK-633 — Primary/replica routing + read-after-write fail-closed

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-633 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done 1.0 / High (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED)** — ghi primary/đọc replica, RYW, fail-closed lag/lỗi; HANDOFF-S21-047/075; replica 4/4 PASS; AC-S21-10 Pass |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Đầu vào | `CONF-S21-001` 1.4 (AC-S21-10); `ADR-S21-004` 1.2 §7.1.1; `ADR-S21-002` 1.0 §2.8.1; `DES-DB` 0.14 §17.2; `DES-API` 1.7 §20.4 |
| depends_on / blocks | Design ready PASS / blocks QA AC-S21-10 |

## Mục tiêu / AC
Ghi luôn primary; đọc replica chỉ khi flag `read.enabled` + chưa ghi trong request (L1 `WriteTracker`) + không có `ryw:` L2 (TTL 2s đề xuất) + không có header `strong` + lag đo được ≤ 5s (đề xuất, chờ O-R21-05) + replica healthy. Thiếu điều kiện → primary rõ ràng audited (`PRIMARY_FALLBACK`); lag vượt/không đo được/lỗi → **fail-closed** (`HARD_ERROR`: `PLUGIN_DB_READ_REPLICA_LAG`/`_UNAVAILABLE`/`_LAG_UNKNOWN`), **không âm thầm trả stale**. Dùng mã canonical 6 `PLUGIN_DB_READ_*` + `PLUGIN_DB_ROUTE_FAILED` (Java↔TS enum `PluginDbReadFailureCode`, i18n `plugin.db.read.*`, tên cũ làm alias). Probe `pg_stat_replication.replay_lag`/LSN 1s, `unknown`→fail-closed. Replica lỗi không mất ghi.

## Write scope (chỉ)
`src/backend/src/main/java/com/vn9melody/openerp/core/datasource/**`, `core/enums/**`, `core/observability/**`, `src/backend/src/main/resources/application.properties`, test tương ứng; KHÔNG sửa plugin/sdk/docs/rules.

## Output
Routing service + enum mã lỗi + probe lag + metric/alert; test injection lag/lỗi; handoff evidence.

## Kiểm chứng
PostgreSQL primary + `postgres-replica` thật + Redis thật: write→primary, read→replica, read-after-write within window, lag inject→fail-closed, no stale, write không mất; `mvn` targeted PASS; cấm H2.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo item theo reservation; ngưỡng 5s/2s đề xuất chờ O-R21-05 | Chỉ thị 2026-12-14; ADR-S21-004 1.2 |
