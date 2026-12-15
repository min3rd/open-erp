# HANDOFF-S21-075 — Dev rework B5/B6 (backend only)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-075 / Dev handoff (Developer → PM/QA) / Sprint 21 |
| Trạng thái / phiên bản / cập nhật | **Delivered for QA verify / 0.1 / 2026-12-15** — không `Done`, không `Pass`, không ký thay khách hàng |
| Owner / reviewer | `sdlc-developer` thực hiện / `sdlc-qa` verify trong `TR-S21-001` canonical / `sdlc-pm` đối soát |
| Item / work order | `TASK-649`, [HANDOFF-S21-074](./00_HANDOFF-S21-074_dev_medium_blockers.md) §4 (B5) + §5 (B6) |
| Baseline | HEAD `931df4fdbd8f46582dd3b85e5920e3b513b9a410`, nhánh `feat/sprint-21-plugin-direct-db`, working tree reopen chưa commit (không commit/push) |

## 1. Phạm vi

Chỉ B5 + B6 backend. **Không** đụng B3/B4 (document-template / in-app-notification do tranche agent khác sở hữu), không Sprint 22, không plugin src, SPI/sdk/proto, rules, TR hay index/ID của PM.

## 2. B5 — V-S21-88a replica lag harness (sửa thứ tự injection)

`ReplicaLagProbeIntegrationTest.pausedReplicaFailsClosedOnLag` trước đây insert 200 row **trước** `pg_wal_replay_pause()` → replica replay sub-second nên `replay_lag≈0`, assertion vượt ngưỡng Fail. Đổi thành đúng chiều:

1. `SELECT pg_wal_replay_pause()` trên **standby** trước.
2. Sinh WAL trên primary (400 row + `CHECKPOINT`) trong lúc replay bị dừng.
3. Poll probe thật (`probe.probe()` đọc `pg_stat_replication` + LSN diff) tới khi lag vượt ngưỡng (tối đa 30s) rồi assert `OK`, `lagMs > threshold`, replica vẫn reachable.
4. Assert `HARD_ERROR` `PLUGIN_DB_READ_REPLICA_LAG`, `route=WRITE` (không stale read), `route(null)` ném `ApiException` 503; nhánh measure-unknown assert riêng `PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN`.
5. `finally`: luôn `pg_wal_replay_resume()`.
6. Sau resume: sinh 1 write nhỏ để refresh feedback (`replay_lag` NULL khi cluster idle), poll tới khi lag giảm lại, assert `REPLICA_OK` / `route=READ` → recovery.

Test vẫn gate ở `OPENERP_TEST_REPLICA_JDBC_URL` và thêm `assumeTrue(pg_is_in_recovery())` trên read datasource: thiếu replica thật → **SKIP/Not Run**, không bao giờ báo PASS. Không giả lag.

## 3. B6 — retired REST data path → 410/404 thay vì 405

- `PluginInternalCommandPaths`: thêm `retiredDataDisposition()` + `RetiredDataPath` enum. Dùng chính chuỗi decode/normalize của denylist 403 để chặn cả biến thể percent-encoded/backslash/matrix-param. Pattern **cụ thể** cho:
  - **410 `ENTITY_WRITE_PROXY_RETIRED`**: `/api/v1/internal/entity-write`, `/api/v1/{pluginId}/internal/entity-write`, `/api/v1/internal/cross-plugin-writes` (+ status/applied/failed/replay) và `/api/v1/platform/cross-plugin-writes/**`.
  - **404 `NOT_FOUND`**: các endpoint data đã xóa còn lại trong deletion list (workflow instances/tasks-actions, tenants, plugin-events, tenant-admins, employee offboarding-check, scope-projections, department-closure, system-catalog trigger, catalog fanout/tenant-sync).
  - `NONE` cho mọi path khác, kể cả unsafe shape (vẫn do `isForbidden()` trả 403) và toàn bộ allowlist A1–A9 (`plugin-db/**`, `support/sessions`, `*/tenant/bootstrap`, `workflow/sla-scan`, runtime gateway...).
- `PluginInProcessGateFilter`: xử lý retired disposition **trước** JAX-RS method matching và trước cổng `inprocess`, abort 410 hoặc 404 bằng `ApiErrorResponse` (`code` UPPER_SNAKE_CASE, `success:false`). Không đổi `WebApplicationExceptionMapper`, không đổi luồng 403 dispatch-only.
- `RemovedRestDataEndpointsTest`: giữ 21 case cũ, bổ sung 9 case retired-proxy (gồm plugin-scoped `{pluginId}` và applied/failed/replay) assert đúng **410 + code `ENTITY_WRITE_PROXY_RETIRED` + `success:false`**.

## 4. File đã đổi

- `src/backend/src/test/java/com/vn9melody/openerp/core/readwrite/ReplicaLagProbeIntegrationTest.java` (untracked trong working tree — PM cần `git add`)
- `src/backend/src/test/java/com/vn9melody/openerp/modules/eventhub/grpc/RemovedRestDataEndpointsTest.java` (untracked — PM cần `git add`)
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/runtime/PluginInternalCommandPaths.java` (modified)
- `src/backend/src/main/java/com/vn9melody/openerp/modules/plugin/runtime/PluginInProcessGateFilter.java` (modified)
- Evidence: `../08_testing/evidence/logs/S21-075_20261214T170422Z_*` (01 removed-rest, 02 replica-state, 03 replica-lag-injection, 04 allowlist-regression)

## 5. Kiểm chứng (lệnh thật, kết quả thật)

Môi trường: PostgreSQL 16.16 primary `openerp-postgres-primary` `:5432` + **replica thật `openerp-postgres-replica`** `:5433` (`pg_is_in_recovery()=t`, user `openerp` có `rolsuper=t`, streaming), Redis `:6379` index 9, JDK 21.0.12.1, Maven 3.9.12. DB dedicated `openerp_test_s21med` tạo mới trên primary và replicated sang replica. Port test `0` (random). Không H2, không `.spec.ts`.

| Lệnh | Kết quả |
| :--- | :--- |
| `mvn -q -f src/backend/pom.xml -DskipTests test-compile` | **PASS** (exit 0) |
| `mvn -f src/backend/pom.xml -Dtest=RemovedRestDataEndpointsTest -DfailIfNoTests=false <DB/Redis/port overrides> test` | **30/30 PASS** (0 failure, 0 error). 21 case cũ + 9 case mới; retired path trả 410/404, **không còn 405** |
| `OPENERP_TEST_REPLICA_JDBC_URL=jdbc:postgresql://localhost:5433/openerp_test_s21med mvn -f src/backend/pom.xml -Dtest=ReplicaLagProbeIntegrationTest -DfailIfNoTests=false <DB/Redis/port overrides> test` | **4/4 PASS** — V-S21-88a chạy trên replica thật, replay pause/login đo được ~22.8s > ngưỡng 5s |
| `mvn -f src/backend/pom.xml -Dtest=PluginInternalCommandPathsTest,PluginInProcessDispatchOnlyHttpTest,PluginDbCredentialLifecycleTest -DfailIfNoTests=false <DB/Redis/port overrides> test` (allowlist A1–A9 regression) | **16/16 PASS** — `PluginDbCredentialLifecycleTest` 7/7 (A1/A6 control-plane), `PluginInProcessDispatchOnlyHttpTest` 3/3 (403 dispatch-only vẫn đúng), `PluginInternalCommandPathsTest` 6/6; BUILD SUCCESS. Log `S21-075_..._04_allowlist_regression.log` |
| Re-verify sau dọn constant unused: `mvn -q -f src/backend/pom.xml -DskipTests test-compile` + `-Dtest=PluginInternalCommandPathsTest` | **PASS** (exit 0 cả hai) |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_21_plugin_direct_db/07_items/00_HANDOFF-S21-075_dev_b5_b6.md` | **PASS** — `errors: []`, `checkedLinks: 1`, `checkedDocumentIds: 1`, exit 0 |

Audit thật trích từ log injection (`S21-075_..._03`):

- `decision=HARD_ERROR code=PLUGIN_DB_READ_REPLICA_LAG route=WRITE lag_ms=22871 lag_source=pg_stat_replication+lsn_diff reason=lag_exceeds_threshold` (2 lần: `routeDecision` + `route`)
- `decision=HARD_ERROR code=PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN route=WRITE lag_state=UNKNOWN reason=lag_measurement_unknown`
- Sau resume: `decision=REPLICA_OK route=READ lag_ms=79 reason=all_replica_conditions_met`
- Trạng thái cluster sau test: `pg_is_in_recovery()=t`, `pg_is_wal_replay_paused()=f`, `state=streaming`, lag≈35ms → replica sạch, resume đúng.

## 6. Chưa chạy / rủi ro

- **Không** chạy full backend suite (agent khác đang build chung `src/backend/target`); chỉ chạy các test đích ở trên. Full regression cho PM/QA quyết định.
- B3/B4, AC-S21-19 (live PU PoC), AC-S21-20 (scale-out) **không** thuộc write scope này, giữ nguyên trạng thái Blocked/KHÔNG trong TR.
- Ngưỡng TTL 2s / lag 5s / probe 1s vẫn là giá trị đề xuất O-R21-05; test dùng cấu hình hiện hành, **không** trình bày là số đã duyệt.
- Hai file test + file handoff này là untracked trong working tree; evidence log nằm dưới rule `logs/` của `.gitignore` nên cần `git add -f` (cùng cách bộ `S21-063`/`S21-067`). Nếu PM quên `git add/-f`, thay đổi và bằng chứng sẽ không vào PR.
- Không commit/push; Không tự sửa TR hay đánh Done/Pass.

## 7. Việc tiếp theo

1. QA verify trong `TR-S21-001` canonical (tăng version, giữ lịch sử): đối chiếu log `S21-075_*`, tự re-run 2 test đích trên replica thật nếu cần.
2. PM đối soát baseline + write scope, `git add` 2 file test untracked, quyết định full-suite regression.
3. B3/B4 chờ tranche agent khác; AC-S21-19/20 giữ gate riêng. Không mở DoD khi còn AC Blocked/KHÔNG.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-15 | Dev rework B5 (đúng chiều pause→insert→observe→fail-closed→resume) + B6 (410/404 cho retired data path, giữ allowlist A1–A9) | HANDOFF-S21-074 §4/§5; TR-S21-001 2.1 §6.0 B5/B6 |
