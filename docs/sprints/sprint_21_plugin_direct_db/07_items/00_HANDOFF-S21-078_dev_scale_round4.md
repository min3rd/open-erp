# HANDOFF-S21-078 — Developer/SRE bàn giao TASK-651 (scale round 4: read-routing thật)

| Trường | Giá trị |
| :--- | :--- |
| ID / item | HANDOFF-S21-078 / TASK-651 (scale round 4, work order coordinator 2026-12-15) |
| Ngày / người gửi | 2026-12-15 (UTC) / `sdlc-developer` kiêm SRE |
| Người nhận | `sdlc-pm` (không giao trực tiếp QA) |
| Input | `HANDOFF-S21-070` W3; `HANDOFF-S21-074` (round-3 data + blocker #1); `ADR-S21-004` 1.5 §8/§7.1.1; `CONF-S21-001` 1.4 AC-S21-20; `AGENTS.md` #24; `HANDOFF-S21-056` (executor residual) |
| Baseline | HEAD `931df4fd` + working tree hiện tại (nhiều agent cùng sửa; **không commit/push**). Ảnh `open-erp/backend:scale` rebuild từ working tree lúc UTC 00:46 và 00:56 (`S21-078_backend_build.log`, `_backend_rebuild.log`, `_image_build.log`, `_image_rebuild.log`). |

## 1. Câu trả lời AC-S21-20: **KHÔNG** — read-routing đã chạy thật, nhưng vẫn không scale được

**Không ép PASS.** Lần này bottleneck #1 của round 3 đã được sửa thật: business GET đi qua `ReadQueryExecutor` → `ReadWriteRoutingService.routeDecision()` → replica thật khi `REPLICA_OK`; auditor `DB_READ_ROUTE_DECISION` và `pg_stat_database.xact_commit` trên replica chứng minh điều đó. Tuy throughput **giảm** khi tăng N và error rate 14–21% do fail-closed `lag_sample_missing`. Đây là blocker thật, có owner, không phải số liệu giả.

### 1.1. Phép thử chính — `S21-078_final3` (600 req/step, 32-thread keep-alive, warmup 16/worker, bracket `1 2 4 1`)

| Replica | rps | p50 (ms) | p95 (ms) | p99 (ms) | Error | Cross-tenant leak |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| N=1 (đầu) | **36.99** | 264.32 | 713.54 | 890.38 | 86 (14.14%) | 0 |
| N=2 | **28.48** | 204.37 | 495.35 | 1018.45 | 128 (21.05%) | 0 |
| N=4 | **20.10** | 267.93 | 2324.18 | 3179.34 | 123 (20.23%) | 0 |
| N=1 (bracket cuối) | **35.69** | 346.54 | 980.44 | 1219.16 | 82 (13.49%) | 0 |

Tất cả 503 là `PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN / reason=lag_sample_missing` (auditor). Gain 1→2 = 0.8x, 2→4 = 0.71x (theo harness, lấy bracket N1=35.69) — **không đơn điệu, ngược chiều**.

### 1.2. Các phép thử đối chứng

| Prefix | N1 / N2 / N4 (rps) | Ghi chú |
| :--- | :--- | :--- |
| `S21-078_final` (probe 1s) | 19.59 / 29.21 / 18.36, bracket N1 **50.28** | 12%/3%/0% error do probe miss sample; grep REST = 0 |
| `S21-078_final2` (probe 250ms, pool 48) | 20.67 / 43.14 / 18.32, bracket N1 **36.23** | 0%/5.9%/19.6% error; grep REST = 0 |
| `S21-078_final3` (thêm lag-sample gate) | bảng 1.1 | vẫn 14–21% error (sample mất *trong* lúc tải) |

So với round 3 (`S21-074`: 19–67 rps tùy bracket, 0 error): read-routing có tác dụng thật (GET ra replica) **nhưng không cứu được scale-out**; error xuất hiện mới do phụ thuộc lag sample.

### 1.3. Bằng chứng routing (đây là thay đổi cốt lõi)

- `S21-078_smoke3_routing_N1.log`: `audit_lines=172 replica_ok_route_read=152 primary_fallback=0 hard_error=0 write_primary=20 probe_started=1`. Mẫu dòng: `decision=REPLICA_OK code=NONE route=READ lag_ms=12 lag_state=OK lag_source=pg_stat_replication+lsn_diff` và `decision=WRITE_PRIMARY code=NONE route=WRITE reason=mutation_in_request`.
- `S21-078_final*_routing_N*.log`: cùng action, có thêm `HARD_ERROR / lag_sample_missing` (xem blocker).
- `pg_stat_database.xact_commit` delta trong load: replica **+1308**, primary +992 (N=1 `final`); smoke sạch replica +146 / primary +143 → read commits thực sự xảy ra trên replica.
- `pg_stat_replication` trên primary: `walreceiver|streaming|lag≈12ms`; replica `transaction_read_only=on`; lag sample `db:replica-lag:shared` trong Redis DB 2.

## 2. Đã sửa (đúng write scope)

| File | Thay đổi |
| :--- | :--- |
| `src/backend/src/main/java/com/vn9melody/openerp/modules/core/service/SampleRecordService.java` | `list()` dùng `ReadQueryExecutor` thay Panache write DS. Predicate `tenant_id = ?` lấy từ `UserSecurityContext` đã xác thực; scope predicate biên dịch từ `DataScopePredicate.filterFor()` (cùng nguồn với `@Filter` Panache) cho ALL/BRANCH/DEPARTMENT/OWN/OWN_AND_SUBORDINATES, deny → empty page. Bound params cho status/keyword/limit/offset; row mapper kiểu mạnh. `get/update/delete/export` giữ nguyên (không phải đường harness đo). |
| `src/backend/src/main/java/com/vn9melody/openerp/core/datasource/ReadQueryExecutor.java` | Thêm `@Transactional(TxType.NOT_SUPPORTED)` trên `query()`: Agroal/Narayana từng chối enlist connection của read DS vào JTA transaction của request (`XAER_RMERR`) → 100% GET 503. Suspend transaction, connection tự commit/rollback local; GUC tenant vẫn áp dụng. |
| `src/backend/src/main/java/com/vn9melody/openerp/core/datasource/ReadWriteRoutingService.java` | `markMutationInCurrentRequest()` emit thêm dòng `DB_READ_ROUTE_DECISION ... decision=WRITE_PRIMARY route=WRITE` làm bằng chứng write đi primary. Không đổi decision logic/fail-closed. |
| `scripts/scale/docker-compose.scale21r.yml` | `OPENERP_DATASOURCE_REPLICA_PROBE_ENABLED=true`, probe 250ms (từ 1s), read pool min 0/max 48, log DEBUG probe, token gRPC dev-only cho code B4 mới build (empty → startup fail). |
| `scripts/scale/s21r_business_scale_harness.py` | Reader JWT riêng/tenant (tránh ryw marker của writer dập route replica), routing-evidence capture (`DB_READ_ROUTE_DECISION`), `pg_stat_database.xact_commit` delta, `wait_lag_sample()` gate, prefix `S21-078`. Config string trong log của `final3` ghi `max=32` (giá trị cũ); giá trị thực **48/250ms** được xác nhận bằng `docker compose config`. |
| `scripts/scale/s21r_business_seed.sql` | Thêm 2 user reader (`...a002`/`...b002`) cùng tenant + role TENANT_OWNER. |
| `scripts/scale/s21r_kafka_idempotency_scale.py` | prefix `S21-078`, nhãn harness round 4. |
| `08_testing/evidence/logs/S21-078_*` | build, smoke 1–3, 3 lần business + routing + JSON, CPU snapshot, grep summary. |

**Không đụng** plugin src, SPI/sdk/proto, design/CONF/rules/TR, item/index PM. Không `git commit/push`.

## 3. Blocker còn lại + owner (không tự sửa)

| Blocker | Owner | Bằng chứng |
| :--- | :--- | :--- |
| **Lag sample intermittently unavailable under load → HARD_ERROR 503 (14–21%)** | Architect (chọn `PRIMARY_FALLBACK` cho `lag_sample_missing` thay `HARD_ERROR`) + SRE (probe/Redis pool) | Auditor `reason=lag_sample_missing` trong `S21-078_final*_routing_N*.log`; test `ReplicaFailClosedRoutingTest:141` pin HARD_ERROR, nên dev **không đổi** trong scope này. Probe 250ms + pool 48 vẫn không triệt tiêu. |
| **Một host 8 vCPU cho 4 JVM + client + PG primary + PG replica** | SRE/PM + hạ tầng | `S21-078_cpu_N4.log`: JVM 101–255% CPU, replica 115%, primary 61–119%, pgbouncer 32–41%, `host_cpus=8`. Tách client/JVM/replica sang host riêng mới đo được scale thật. |
| **GET vẫn resolve display name trên write DS** (`UserProfile.findByUserId`) | Architect/Core | `toResponses()` chạy sau `ReadQueryExecutor`; primary_delta ~1000/step dù list query đã sang replica. Chuyển_name lookup sang read path cần design duyệt. |
| **Nhiễu thời gian JIT/cache vẫn lấn át** | SRE/PM | Cùng N=1: 19.59 / 36.99 / 50.28 rps tùy vị trí trong bracket. |
| O-R21-05 chưa duyệt | PM/Khách hàng | Các ngưỡng dưới đây là đề xuất có số liệu, không tự ký. |

## 4. Đề xuất O-R21-05 (cơ sở số liệu round 4, PM/chủ sở hữu chốt)

| Ngưỡng | Đề xuất | Số liệu round 4 |
| :--- | :--- | :--- |
| Business throughput `rps(N=4)>rps(N=2)>rps(N=1)` | Giữ ngưỡng, **KHÔNG đạt** | 36.99 / 28.48 / 20.10 rps (`final3`) |
| Error rate `<=1%` | Giữ, **KHÔNG đạt** | 14.14% / 21.05% / 20.23% (lag_sample_missing) |
| Cross-tenant leak `=0` | Đạt | 0 ở mọi bước, mọi prefix |
| REST data call-site lúc scale `=0` | Đạt | `DATA_CALLSITE_COUNT=0` (`S21-078_final`, `_final2`) |
| Kafka idempotency 0 dòng thừa | **Đạt** | 20 phát lại/step, inbox 120/120 id ở cả N=1/2/4 (`S21-078_kafka_*`) |
| Kafka throughput tăng theo N | **KHÔNG đơn điệu** | 6.87 / 14.60 / 12.93 events/s (N=2 cao hơn N=4; members = N+1 do stale member) |
| Kafka lag drain `<=5s` | **KHÔNG đạt** (đã cải thiện) | 20.38 / 9.59 / 10.83s (round 3: 18.95/27.95/11.56s) |
| Probe interval / lag TTL | Đề xuất 250ms / 2s (thay 1s / 2s) | `OPENERP_DATASOURCE_REPLICA_PROBE_INTERVAL_MS=250`, TTL giữ 2s — **không nới stale** |

## 5. Lệnh đã chạy + kết quả thật

| Lệnh | Kết quả |
| :--- | :--- |
| `cd src/backend && mvn -o -B package -DskipTests -Dquarkus.package.type=fast-jar` | **PASS** rc 0 (`S21-078_backend_build.log`, `_backend_rebuild.log`) |
| `docker build -f scripts/scale/Dockerfile.backend-scale-app -t open-erp/backend:scale src/backend/target/quarkus-app` | **PASS** (`_image_build.log`, `_image_rebuild.log`) |
| `python -I scripts/scale/s21r_business_scale_harness.py --replicas 1 --requests 60 --concurrency 8 --warmup 4 --no-grep --prefix S21-078_smoke3` | **PASS**, 0 error, routing READ/WRITE rõ (`_smoke3_*`) |
| `python -I scripts/scale/s21r_business_scale_harness.py --replicas 1 2 4 1 --requests 600 --concurrency 32 --warmup 16 --prefix S21-078_final\|final2\|final3` | **PASS** đo lường, verdict `REVIEW`; số liệu mục 1.1/1.2 |
| `bash scripts/qa/s21/s21_grep_evidence.sh <outdir>` (trong harness) | **PASS** `DATA_CALLSITE_COUNT=0` (`S21-078_final_rest_grep_summary.log`, `_final2_...`, `_final3_...`) |
| Backend JUnit/RestAssured suite | **CHƯA CHẠY** trong round này: các harness scale đang chiếm cùng PostgreSQL/Redis/Kafka; build + testCompile PASS là bằng chứng biên dịch. QA chạy regression riêng theo TP. |
| `docker compose ... config \| grep OPENERP_DATASOURCE_REPLICA_PROBE...` | **PASS**, probe=true interval=250ms read max=48 |
| `python -I scripts/scale/s21r_kafka_idempotency_scale.py --events 120 --duplicates 20 --prefix S21-078_kafka --event-namespace s21-078-r4` | **PASS** `consumer.scale.*` + `idempotency.*` ở N=1/2/4; 6.87/14.60/12.93 events/s, drain 20.38/9.59/10.83s, 0 duplicate (`S21-078_kafka_kafka_idempotency_scale.log`) |

Lần smoke đầu (`S21-078_smoke`) thất bại do image mới cần `OPENERP_CROSSPLUGIN_GRPC_SERVICE_TOKEN` (code B4 của agent khác); đã thêm token dev-only trong override compose; giữ log làm bằng chứng quá trình sửa. `08_testing/evidence/logs/` bị `.gitignore` (`logs/`) — QA/PM cần `git add -f` nếu muốn đính kèm evidence vào TR. Không `git commit/push`.

## 6. Việc tiếp theo cho QA (qua PM)

- Giữ **một** `TR-S21-001` canonical, tăng version; gắn `S21-078_*`; ghi AC-S21-20 = **KHÔNG** kèm bảng 1.1/1.2, bằng chứng routing 1.3 và blocker mục 3. Không tự ký sign-off, không TR thứ hai.
- Cần **Architect/PM** quyết định fail-mode `lag_sample_missing` (`PRIMARY_FALLBACK` audited vs `HARD_ERROR`) trước khi đo lại; cần **SRE/hạ tầng** tách host để loại nhiễu CPU.
- Không đánh Done/Fixed/Resolved thay QA; không commit/push.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-15 | Wire read-routing thật vào business GET; bằng chứng replica route; đo lại N=1/2/4 với 3 bracket + Kafka; verdict KHÔNG kèm blocker/owner | Coordinator 2026-12-15; evidence `S21-078_*` |
