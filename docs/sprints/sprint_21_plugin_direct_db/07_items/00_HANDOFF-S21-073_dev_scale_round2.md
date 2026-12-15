# HANDOFF-S21-073 — Developer bàn giao TASK-648 (scale proof round 2)

| Trường | Giá trị |
| :--- | :--- |
| ID / item | HANDOFF-S21-073 / TASK-648 (reserved, In Review) |
| Ngày / người gửi | 2026-12-14 / `sdlc-developer` (kiêm SRE) |
| Người nhận | `sdlc-pm` (không giao trực tiếp QA) |
| Input | `CONF-S21-001` 1.4 AC-S21-20; `ADR-S21-004` 1.4 §8/§8.2.1/§8.3; `TR-S21-001` 2.1 §2.1; `HANDOFF-S21-070` gói W3; `HANDOFF-S21-067`; `TASK-637` |
| Baseline | HEAD `931df4fd` + working tree (tranche A/B/C chỉnh sửa đồng thời). Không commit/push. |
| Ngưỡng | `N=2/4`, `lag 5s`, `TTL 2s` là **ĐỀ XUẤT chờ O-R21-05**; không số nào tự gán đã duyệt. |

## 1. Câu trả lời cho "auto scale nổi không?"

**KHÔNG — chưa chứng minh được scale-out ở N=4.** Business path đã được đo thật bằng client đồng thời đúng chuẩn (không còn lỗi TASK-642: health-probe + subprocess/request), throughput tăng được **1→2** nhưng **giảm rõ ở 4**, lặp lại ở 2 phép thử độc lập. Đây là kết quả trung thực; không ép PASS, không bịa số.

Phép thử **chuẩn** (warmup 12 req/worker ở mọi bước, không force-recreate, cùng concurrency 32, `S21-073_fair_*`):

| Replica | Throughput (rps) | p50 (ms) | p95 (ms) | p99 (ms) | Error | Leak |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| N=1 (đầu) | **25.24** | 358.99 | 2529.18 | 3118.50 | 0 | 0 |
| N=2 | **29.95** | 70.70 | 1914.98 | 2818.88 | 0 | 0 |
| N=4 | **14.38** | 91.17 | 5980.21 | 7383.28 | 0 | 0 |
| N=1 (bracket cuối) | **28.99** | 290.19 | 1967.95 | 3082.91 | 0 | 0 |

- Bracket N=1 đầu 25.24 ≈ N=1 cuối 28.99 → **không có xu hướng thời gian** giải thích được bước N=4.
- 1→2 = **1.03–1.19x** (tuỳ bracket); 2→4 = **0.48x**; 1→4 = **0.50–0.57x** → **không tăng theo replica**; harness tự ghi `scaling.verdict = REVIEW: throughput does NOT rise monotonically`.
- Phép thử **control scale-down** (`S21-073_control_*`, warmup 5, force chỉ bước đầu): N=4 **13.82** rps → N=1 **25.99** rps — cùng chiều với phép thử chuẩn (N=4 kém hơn N≈1).
- Phép thử **đầu** (`S21-073_business_*`, warmup 2, force chỉ bước đầu): 17.86 → 21.58 → 26.44 rps tưởng như tăng, nhưng **bị nhiễu bởi JVM lạnh ở N=1** (container dựng lại, p50 N1=619ms so với p50 N2=23ms) và container 1 được giữ ấm ở các bước sau. Không dùng để kết luận scale-out; đã ghi rõ trong evidence.

**Kết luận:** hệ thống xử lý đúng tải (0 lỗi, 0 leak, 0 REST data call-site) nhưng **không scale-out đơn điệu tới N=4** trong môi trường PostgreSQL primary dùng chung + 4 JVM cùng một host. Theo ADR-S21-004 §8.3, phải trả lời **KHÔNG + blocker/owner** (mục 6), không viết thành "có điều kiện".

## 2. Kafka consumer scale + idempotency (event thật)

- Topic `openerp.events` **4 partition >= N=4**; override bật consumer + (sau sửa) `OPENERP_OUTBOX_ENABLED=true`.
- Sự kiện ack thật dạng `EventDeliveryEnvelope`: header `event_type=form.entity.write.applied`, `event_id`, `tenant_id`, `idempotency_key`; mỗi bước phát 120 event_id duy nhất + 20 lần phát lại y hệt.
- N=1: members 2, lag 139 → 0 trong 34.3s, **4.08 events/s**, inbox `event_consumer_checkpoint` = **120 dòng / 120 id**.
- N=2: members 3, lag 117 → 0 trong 24.36s, **5.75 events/s**, inbox **120 / 120**.
- N=4: members 5, lag 115 → 0 trong 39.42s, **3.55 events/s**, inbox **120 / 120**.

**Idempotency đạt** (0 dòng duplicate dù có 20 lần re-delivery ở mọi N); **throughput consumer cũng không tăng đơn điệu** (4.08 → 5.75 → 3.55 events/s). `CrossPluginWriteKafkaConsumerJob.properties()` fix cứng `MAX_POLL_RECORDS=10`, 4 consumer cùng ghi checkpoint/audit vào một PG primary + rebalance churn. Không ép tuyên bố consumer scale-out đạt ở N=4.

## 3. Đã đổi (đúng write scope)

| Nhóm | File | Thay đổi |
| :--- | :--- | :--- |
| Harness business | `scripts/scale/s21r_business_scale_harness.py` (mới) | Concurrent `ThreadPoolExecutor` + keep-alive, warmup configurable, N-sequence tuỳ ý (có bracket 1→2→4→1), cross-tenant assert, p50/p95/p99/error, REST-grep, log `S21-073_*` |
| JWT fixture | `scripts/scale/s21r_mint_jwt.mjs` (mới) | Ký access token Core (no `type` claim) bằng private key repo, đúng issuer/claims |
| Seed | `scripts/scale/s21r_business_seed.sql` (mới) | 2 user + `user_tenants` + `user_roles` (TENANT_OWNER) + 10 bản ghi marker A/B; idempotent |
| Kafka | `scripts/scale/s21r_kafka_idempotency_scale.py` (mới) | Consumer scale 1→N với event thật + đếm checkpoint/inbox |
| Consumer override | `scripts/scale/docker-compose.consumer-scale.yml` | Thêm `OPENERP_OUTBOX_ENABLED=true` — nếu thiếu, consumer SKIPPED và không chạm inbox (log `S21-073_kafka_idempotency_attempt1_outbox_off.log`) |
| Compose | `docker-compose.yml` (chỉ khối `backend-scale`) | Mount `publicKey.pem`/`privateKey.pem` + `OPENERP_JWT_*`. Prod profile trước đó không có key → mọi request business trả 401 |
| Evidence | `08_testing/evidence/logs/S21-073_*` | 3 bộ số liệu business (initial/control/fair), Kafka logs, grep summary, attempt-1 log |
| Handoff | `07_items/00_HANDOFF-S21-073_dev_scale_round2.md` (mới) | Bàn giao này |

**Không đụng** plugin src (tranche agents), SPI/sdk/proto, docs design/rules/TR, `core/datasource/**` (mục 4), item/index của PM. Không `git commit/push`. Lưu ý: thư mục `08_testing/evidence/logs/` bị `.gitignore` (`logs/`), nên các file `S21-073_*` hiện diện trong working tree nhưng chưa được track — QA/PM cần `git add -f` nếu muốn đính kèm vào TR. Các file `core/datasource/*` đang modified/untracked là của tranche khác, developer **không sửa**.

## 4. Điều tra bottleneck

1. **Lỗi TASK-642 (client-bound):** health-probe + subprocess/request → 3.77/1.98/3.48 rps. Đã thay bằng business path có DB (`GET/POST /api/v1/core/sample-records`, 80% đọc/20% ghi) + client in-process keep-alive; mount JWT key để hết 401.
2. **Nhiễu đo lường:** vòng đầu tưởng tăng do JVM lạnh ở N=1 và container cũ được giữ ấm; control + fair (warmup đầy đủ, bracket N=1 đầu/cuối) cho thấy N=4 thực sự kém hơn. Không dùng số liệu bị nhiễu để tuyên bố CÓ.
3. **`core/datasource/** review (không sửa):** `TenantDatasourceResolver`, `ReadQueryExecutor`, `ReadWriteRoutingService`, `ReplicaLagProbe`, `ReplicaLagSampleStore` đều `@ApplicationScoped`/stateless, lag sample nằm Redis, `WriteTracker` là `@RequestScoped` → **không có static/ThreadLocal/lock process-local** trong phạm vi này. Không sửa pool vì nguyên nhân không nằm ở datasource.
4. **Bottleneck thực (ngoài write scope):** PostgreSQL **primary dùng chung** nhận toàn bộ 20% ghi + audit + checkpoint của 4 replica; 4 JVM + 32 thread client cùng một host gây contention CPU; `MAX_POLL_RECORDS=10` fix cứng. Muốn scale tuyến tính cần đưa read sang replica/pgbouncer thật, tách batch consumer, và/hoặc chạy client trên host riêng. Các thay đổi đó đụng `modules/eventhub/crossplugin/**`, hạ tầng DB hoặc design — **phải PM mở rộng scope/Architect cập nhật trước**.

## 5. Đề xuất ngưỡng O-R21-05 (từ số liệu đo được; PM/chủ sở hữu chốt)

| Ngưỡng | Đề xuất | Số liệu thực |
| :--- | :--- | :--- |
| Throughput scale | `rps(N=4) >= rps(N=2)` (tăng hoặc ít nhất không giảm) | **KHÔNG đạt**: 29.95 → 14.38 rps (N=1 bracket 25.24/28.99) |
| Error rate | `<= 1%` | đạt (0.0) |
| Cross-tenant leak | `= 0` dòng | đạt (0) |
| REST data call-site lúc scale | `= 0` | đạt (`DATA_CALLSITE_COUNT=0`) |
| Kafka idempotency | `0` dòng checkpoint thừa | đạt (120/120 dù 20 lần phát lại) |
| Kafka throughput | tăng theo N | **KHÔNG đạt**: 4.08/5.75/3.55 events/s |
| Kafka lag drain | `<= 5s` (đề xuất ADR) | **KHÔNG đạt**: 34.3/24.36/39.42s |
| Probe/TTL | 1s / 2s (giữ ADR) | không đổi |

Các giá trị trên là **đề xuất có cơ sở đo**, không tự ký là đã duyệt.

## 6. Blocker & owner

| Blocker | Owner | Việc cần làm |
| :--- | :--- | :--- |
| Throughput business path giảm ở N=4 | SRE/PM + hạ tầng | Tách read sang PostgreSQL replica/pgbouncer thật (overlay `scale21r` mới chỉ khai báo `replicas: 4`), chạy client trên host riêng; đo lại 1/2/4 sau khi sửa. Cần PM duyệt scope/hạ tầng |
| Consumer N=4 throughput giảm + lag vượt 5s | SRE/PM (mở rộng scope) | Sửa `CrossPluginWriteKafkaConsumerJob` (`MAX_POLL_RECORDS`, batch) hoặc tách DB checkpoint; hiện ngoài write scope TASK-648 |
| O-R21-05 chưa duyệt | PM/Khách hàng | Chốt ngưỡng mục 5 trước khi QA dùng làm tiêu chí |
| Inbox plugin-local (`plg_*_cross_plugin_inbox`, catalog sync) chưa assert trực tiếp | Plugin tranche owner / QA | Bằng chứng hiện tại dùng Core `event_consumer_checkpoint` |
| Membership>replica do stale member | SRE | Group member cũ hết hạn session; không ảnh hưởng lag/idempotency |
| Grep lần đầu UNKNOWN | SRE | Lỗi bash WSL relay + path Windows, không phải finding; chạy lại bằng Git Bash → `DATA_CALLSITE_COUNT=0` |

## 7. Việc tiếp theo cho QA (qua PM)

- Dùng **một** `TR-S21-001` canonical, tăng version; gắn `S21-073_*`; ghi AC-S21-20 = **KHÔNG (chưa chứng minh được)** kèm số liệu fair (25.24 / 29.95 / 14.38 / 28.99 rps với bracket N=1) và blocker mục 6. Không tự ký sign-off.
- Có thể tái kiểm chứng: `python -I scripts/scale/s21r_business_scale_harness.py --replicas 1 2 4 1 --requests 600 --concurrency 32 --warmup 12 --no-force --no-grep --prefix S21-073_fair` và `python -I scripts/scale/s21r_kafka_idempotency_scale.py --events 120 --duplicates 20 --prefix S21-073`.
- Không đánh Done/Fixed/Resolved thay QA; không tạo TR thứ hai. Cần Architect/BA cập nhật trước khi mở rộng scope hạ tầng/consumer.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | Developer/SRE bàn giao TASK-648: thay health-probe bằng business path thật + client đồng thời, 0 leak/0 REST, Kafka event thật + inbox idempotency; 3 vòng đo (initial/control/fair) chỉ ra N=4 giảm throughput → verdict KHÔNG + blocker/owner, đề xuất O-R21-05 từ số liệu | Work order TASK-648; evidence `S21-073_*` |
