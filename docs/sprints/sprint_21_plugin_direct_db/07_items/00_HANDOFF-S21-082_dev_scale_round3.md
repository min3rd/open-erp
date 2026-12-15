# HANDOFF-S21-082 — Developer/SRE bàn giao TASK-650 (scale round 3)

| Trường | Giá trị |
| :--- | :--- |
| ID / item | HANDOFF-S21-082 / TASK-650 (scale round 3, trong scope mở rộng của coordinator 2026-12-14) |
| Ngày / người gửi | 2026-12-15 (UTC) / `sdlc-developer` kiêm SRE |
| Người nhận | `sdlc-pm` (không giao trực tiếp QA) |
| Input | `HANDOFF-S21-070` gói W3; `HANDOFF-S21-073` (round-2 data); `CONF-S21-001` 1.4 AC-S21-20; `ADR-S21-004` 1.5 §8/§8.3; `TR-S21-001` 2.1 §2.1 |
| Baseline | HEAD `931df4fd` + working tree (tranche A/B/C chỉnh sửa đồng thời). **Không commit/push.** Ảnh `open-erp/backend:scale` build lúc UTC 2026-12-14T23:59+07 từ working tree có code của mình; các agent khác sửa `application.properties` sau đó (key của mình vẫn nguyên vẹn, đã kiểm tra). |

## 1. Câu trả lời AC-S21-20: **KHÔNG** — vẫn không chứng minh được scale-out đáng tin cậy

Đã sửa **thật** 3 bottleneck trong scope (max-poll, pgbouncher session pool, heap) + cấu hình replica/read, và đo lại bằng **cùng business harness** với warmup đầy đủ, bracket N=1 đầu/cuối và phép thử đảo chiều (warm N=1 → warm N=4 → warm N=1). Kết quả: throughput **tăng rõ so với round 2 nhưng không tăng đơn điệu theo replica**; warm N=4 chỉ ngang warm N=1, còn bracket N=1 cuối cao hơn N=4. Không ép PASS, không bịa số.

### 1.1. Phép thử chính (`S21-074_final`, 600 req/step, concurrency 32, warmup 16/worker, pgbouncer 64-server pool)

| Replica | Throughput (rps) | p50 (ms) | p95 (ms) | p99 (ms) | Error | Cross-tenant leak |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| N=1 (đầu, JVM lạnh) | **16.92** | 451.77 | 1767.44 | 2881.72 | 0 | 0 |
| N=2 | **29.70** | 110.97 | 1664.84 | 3981.86 | 0 | 0 |
| N=4 | **41.28** | 92.00 | 745.29 | 944.94 | 0 | 0 |
| N=1 (bracket cuối, ấm) | **43.02** | 162.57 | 1406.40 | 2179.64 | 0 | 0 |

Harness tự ghi `scaling.numbers = REVIEW` (N1=43.02/N2=29.70/N4=41.28; gain 1→2 = 0.69x, 2→4 = 1.39x). REST grep sau scale: `DATA_CALLSITE_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0`, `STRING_BASED_HIT_COUNT=0`.

### 1.2. Phép thử tất cả replica đều ấm (`S21-074_warm`, cùng harness, `--replicas 4 4 2 1 1`)

| Bước | rps | Ghi chú |
| :--- | :--- | :--- |
| N=4 lần 1 | 23.42 | 3 JVM mới dựng lại (lạnh) |
| N=4 lần 2 | **50.35** | cả 4 JVM ấm |
| N=2 | 46.60 | 2 JVM ấm |
| N=1 | 47.73 | 1 JVM ấm |
| N=1 lần 2 | **67.76** | 1 JVM ấm, cuối chuỗi |

### 1.3. Bracket đảo chiều (`S21-074_bracket`, `--replicas 1 1 4 4 1`) — kiểm soát xu hướng thời gian

| Bước | rps |
| :--- | :--- |
| N=1 (ấm, đầu) | 64.30 |
| N=1 (ấm, lần 2) | **63.20** |
| N=4 (mới scale lên) | 33.23 |
| N=4 (ấm) | **65.78** |
| N=1 (ấm, cuối) | **91.01** |

Warm N=4 (65.78) chỉ hơn mỗi N=1 đầu (63.20) khoảng 4%, nhưng **thua N=1 cuối (91.01)**. Xu hướng thời gian (JIT/cache/host) vẫn lấn át lợi ích replica → **không kết luận được CÓ**. So sánh round 2 (fair 25.24/29.95/14.38 rps): N=4 cải thiện 14.38 → 41.28–65.78 rps là **có thật**, nhưng là nhờ bỏ connection churn + batch consumer + heap, **không phải scale-out theo số replica**.

### 1.4. Kafka consumer scale + idempotency (`S21-074_kafka`, event thật `form.entity.write.applied`, namespace `s21-074` mới, 120 id + 20 phát lại/step)

| Replica | Members | Lag đỉnh → cuối | Drain | Throughput (events/s) | Checkpoint inbox |
| :--- | :--- | :--- | :--- | :--- | :--- |
| N=1 | 2 | 140 → 0 | 18.95s | **7.39** | 120 dòng / 120 id |
| N=2 | 3 | 140 → 0 | 27.95s | **5.01** | 120 / 120 |
| N=4 | 5 | 140 → 0 | 11.56s | **12.11** | 120 / 120 |

0 duplicate dù 20 lần phát lại ở mọi N. So với round 2 (4.08/5.75/3.55 events/s, drain 34.3/24.36/39.42s): N=1 tăng 1.8x, N=4 tăng 3.4x — **max-poll có tác dụng thật**. Vẫn không đơn điệu ở N=2 (stale member/group churn: members = N+1). Drain 11.56–27.95s **chưa đạt ngưỡng đề xuất 5s**. `max_poll_records=500` được xác nhận trực tiếp trong log của cả 4 JVM: `Cross-plugin write Kafka consumer registered (... max_poll_records=500)`.

## 2. Đã sửa (đúng write scope)

| File | Thay đổi |
| :--- | :--- |
| `src/backend/.../modules/eventhub/crossplugin/CrossPluginWriteKafkaConsumerJob.java` | `MAX_POLL_RECORDS=10` hard-coded → `@ConfigProperty(name="openerp.crossplugin-write.kafka.max-poll-records", defaultValue="500")`; log startup kèm giá trị để QA verify |
| `src/backend/src/main/resources/application.properties` | **Key mới duy nhất**: `openerp.crossplugin-write.kafka.max-poll-records=${OPENERP_CROSSPLUGIN_WRITE_KAFKA_MAX_POLL_RECORDS:500}` |
| `docker-compose.yml` (chỉ `backend-scale`) | write DS → `jdbc:postgresql://pgbouncer:6432/...` (session pooling); read DS → `postgres-replica:5432`; `OPENERP_DATASOURCE_READ_ENABLED=true`; `OPENERP_CROSSPLUGIN_WRITE_KAFKA_MAX_POLL_RECORDS=500`; `JAVA_OPTS=-Xms64m -Xmx256m` |
| `scripts/scale/s21r_business_scale_harness.py` | seed primary + chờ replica replay marker; bật `--profile pgbouncer` + override; log cấu hình; prefix/compose files mới |
| `scripts/scale/s21r_kafka_idempotency_scale.py` | `--profile pgbouncer` + override; `--event-namespace` (event_id mới, tránh đọc checkpoint cũ); log cấu hình |
| `scripts/scale/Dockerfile.backend-scale-app` (mới) | Build ảnh từ context `src/backend/target/quarkus-app` — root `.dockerignore` loại `**/target` |
| `scripts/scale/pgbouncer-scale21r.ini`, `scripts/scale/docker-compose.scale21r.yml` (mới) | Pool server 64 + reserve 8 (4 JVM × agroal 16 = 64 client) thay vì 20 mặc định |
| `08_testing/evidence/logs/S21-074_*` | Build, smoke, 3 lần business, Kafka, 2 lần grep, JSON kết quả |
| `07_items/00_HANDOFF-S21-082_dev_scale_round3.md` | Bàn giao này |

**Không đụng** plugin src (tranche owner), SPI/sdk/proto, design/CONF/rules/TR, item/index của PM. Không `git commit/push`. `deployments/k8s/overlays/scale21r/**` **không cần sửa** (chưa có overlay; không tạo mới vì không đụng K8s trong phép thử này). Lưu ý `scripts/scale/**` hiện là untracked và thư mục `08_testing/evidence/logs/` bị `.gitignore` (`logs/`) — QA/PM cần `git add -f` nếu muốn đính kèm evidence vào TR.

## 3. Lệnh đã chạy + kết quả thật

| Lệnh | Kết quả |
| :--- | :--- |
| `cd src/backend && mvn -o -B package -DskipTests -Dquarkus.package.type=fast-jar` | **PASS** (rc 0, `S21-074_backend_build.log`); rebuild sau khi thêm log **PASS** (`S21-074_backend_rebuild.log`) |
| `docker build -f scripts/scale/Dockerfile.backend-scale-app -t open-erp/backend:scale src/backend/target/quarkus-app` | **PASS** (`S21-074_image_build.log`, `_image_rebuild.log`) |
| `docker compose --profile pgbouncer up -d pgbouncer` | **PASS**, container healthy |
| `python -I scripts/scale/s21r_business_scale_harness.py --replicas 1 2 4 1 --requests 600 --concurrency 32 --warmup 16 --prefix S21-074_final` | **PASS** đo lường, verdict `REVIEW` (`S21-074_final_business_harness.log/.json`) |
| `... --replicas 4 4 2 1 1 --warmup 16 --no-grep --prefix S21-074_warm` | **PASS** (`S21-074_warm_*`) |
| `... --replicas 1 1 4 4 1 --warmup 16 --no-grep --prefix S21-074_bracket` | **PASS** (`S21-074_bracket_*`) |
| `python -I scripts/scale/s21r_kafka_idempotency_scale.py --events 120 --duplicates 20 --prefix S21-074_kafka --event-namespace s21-074` | **PASS** (`S21-074_kafka_kafka_idempotency_scale.log`) |
| `bash scripts/qa/s21/s21_grep_evidence.sh <outdir>` lúc 4 replica đang chạy | **PASS**: `DATA_CALLSITE_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0`, `STRING_BASED_HIT_COUNT=0` (`S21-074_scale_grep.log`) |
| Cross-tenant SQL trên primary + replica | marker A=5/B=5 trên cả hai; 33/33 lần assert harness `cross_tenant_leak_rows=0` |

Lần chạy đầu (`S21-074_round3_*`) **bị loại**: dùng pool pgbouncer mặc định 20 cho 4 JVM → `FATAL: query_wait_timeout`, N=4 không lên được health. Đã sửa bằng `pgbouncer-scale21r.ini`; giữ log làm bằng chứng quá trình sửa, không dùng số liệu đó để kết luận.

## 4. Blocker còn lại + owner (không tự sửa vì ngoài scope)

| Blocker | Owner | Chi tiết |
| :--- | :--- | :--- |
| **Core business GET không đi qua replica** | PM/Architect (`SampleRecordService` nằm ngoài write scope TASK-650) | `SampleRecordService.list()` dùng Panache `CoreSampleRecordRepository.find()` trên **write datasource**. `ReadQueryExecutor` (đường duy nhất route sang `quarkus.datasource.read`) **không có caller production** (chỉ test). Vì vậy `OPENERP_DATASOURCE_READ_ENABLED=true` + read JDBC URL **không offload được 80% GET** khỏi primary — dù cấu hình đã đúng. Log startup còn ghi `Replica lag probe disabled; router will fail closed when no fresh sample exists`. Muốn offload thật phải đổi call-site sang read DS có kiểm soát RYW/lag — cần PM/Architect quyết định. |
| **Một PG primary duy nhất** nhận 100% read + 20% write + audit + checkpoint | SRE/PM + hạ tầng | `max_connections=100`; pgbouncer session pooling giảm churn nhưng **không tăng công suất ghi**. Đây là giới hạn vật lý giải thích N=4 không vượt N=1 ấm. |
| **4 JVM + client 32 thread cùng 1 host (8 vCPU)** | SRE/PM | Đã hạ heap xuống 256m; client chưa tách host riêng. Xu hướng thời gian trong bracket (63 → 91 rps cho cùng N=1) cho thấy nhiễu host vẫn lớn hơn lợi ích replica. |
| Kafka N=2 dip + drain > 5s | SRE/PM | 7.39 → 5.01 → 12.11 events/s; members = N+1 do stale member; checkpoint vẫn ghi chung một PG primary. Idempotency đạt 120/120. |
| O-R21-05 chưa duyệt | PM/Khách hàng | Các ngưỡng dưới đây là đề xuất có số liệu, không tự ký. |

## 5. Đề xuất O-R21-05 (cơ sở từ số liệu round 3, PM/chủ sở hữu chốt)

| Ngưỡng | Đề xuất | Số liệu round 3 |
| :--- | :--- | :--- |
| Business throughput | `rps(N=4) > rps(N=2) > rps(N=1)` trên bracket JVM ấm | **KHÔNG đạt**: warm N4 50.35/65.78, warm N2 46.60, warm N1 47.73/63.20/91.01 |
| Error rate | `<= 1%` | đạt (0.0 ở mọi step) |
| Cross-tenant leak | `= 0` | đạt (33/33 assert) |
| REST data call-site lúc scale | `= 0` | đạt (`DATA_CALLSITE_COUNT=0`) |
| Kafka idempotency | 0 dòng checkpoint thừa | đạt (120/120 dù 20 phát lại) |
| Kafka throughput | tăng theo N | **KHÔNG đạt đơn điệu**: 7.39/5.01/12.11 events/s (N=4 cải thiện 3.4x vs round 2) |
| Kafka lag drain | `<= 5s` | **KHÔNG đạt**: 18.95/27.95/11.56s (đã cải thiện từ 34.3/24.36/39.42s) |
| Probe/TTL | 1s / 2s | không đổi |

## 6. Việc tiếp theo cho QA (qua PM)

- Giữ **một** `TR-S21-001` canonical, tăng version; gắn `S21-074_*`; ghi AC-S21-20 = **KHÔNG (chưa chứng minh được scale-out)** kèm bảng 1.1/1.2/1.3 và blocker mục 4. Không tự ký sign-off.
- Có thể tái kiểm chứng bằng đúng 3 lệnh harness ở mục 3 (đã có `--event-namespace s21-074`; prefix mới nếu chạy lại để tránh ghi đè evidence).
- Cần **Architect/PM xử lý blocker "Core GET dùng Panache trên write DS"** trước khi hỏi lại câu "auto scale nổi không". Không mở rộng scope dev lần nếu chưa có work order.
- Không đánh Done/Fixed/Resolved thay QA; không tạo TR thứ hai; không commit/push.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-15 | Developer/SRE bàn giao TASK-650: sửa max-poll, pgbouncer pool, heap, cấu hình replica; đo lại business 3 phép thử + Kafka + grep/cross-tenant; verdict KHÔNG kèm blocker/owner, đề xuất O-R21-05 | Coordinator 2026-12-14 (scope mở rộng); evidence `S21-074_*` |
