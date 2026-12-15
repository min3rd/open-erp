# HANDOFF-S21-067 — Developer bàn giao TASK-642 (scale-out proof re-attempt)

| Trường | Giá trị |
| :--- | :--- |
| ID / item | HANDOFF-S21-067 / `TASK-642` (reserved, In Review) |
| Ngày / người gửi | 2026-12-14 / `sdlc-developer` (kiêm SRE) |
| Người nhận | `sdlc-pm` (không giao trực tiếp QA) |
| Input | `TASK-637`; `HANDOFF-S21-051`; `TR-S21-001` 2.0 §AC-S21-20; `EVID-REOPEN-001` §6; `ADR-S21-004` 1.4 §8/§8.2.1/§8.3 |
| Baseline | HEAD `931df4fd`, working tree 408 file modified (tranche A/B/C đồng thời). Không commit/push. |
| Ngưỡng | `N=2/4`, `lag 5s`, `TTL 2s` là **ĐỀ XUẤT chờ O-R21-05**; không có số nào bị gán là đã duyệt. |

## 1. Câu trả lời cuối cho "auto scale nổi không?"

**KHÔNG — vẫn chưa chứng minh được theo ADR-S21-004 §8.3.** Tiến bộ rõ rệt so với TASK-637: image `open-erp/backend:scale` đã build, tải N=1/2/4 đã đo số liệu thật, 2 cache plugin-local đã chuyển sang Redis. Nhưng chưa đủ để đổi verdict:

1. **Số liệu tải là health-probe, không phải business path.** `/q/health` chỉ là liveness/readiness proxy; throughput đo được **không tăng theo N** (3.77 → 1.98 → 3.48 rps). Bộ tạo tải spawn một tiến trình Python cho mỗi request nên bị client-bound. Không có số liệu throughput/p95/p99 của luồng nghiệp vụ thực.
2. **0 cross-tenant leak chưa được assert bằng dữ liệu.** Harness chỉ gắn header `X-Tenant-Id`; không có phép thử đọc chéo tenant trên 4 replica.
3. **Consumer scale/idempotency chưa đầy đủ:** membership/lag/throughput đã đo (1→2 tăng 53.25 → 90.42 events/s), nhưng record synthetic nên **không** chạm idempotency inbox; duplicate check trên event thật chưa có (xem mục 3).
4. **Ngưỡng chưa được duyệt** (O-R21-05); QA/TR vẫn giữ `KHÔNG`.

## 2. Đã đổi (đúng write scope)

| Nhóm | File | Thay đổi |
| :--- | :--- | :--- |
| Kiosk state | `plugins/attendance/src/main/java/com/vn9melody/openerp/plugins/attendance/service/KioskSecurityService.java` | failed-attempts / lockout / session ghi Redis key `kiosk:auth:<tenant>:<kind>:<device\|token>`, TTL (lockout 15m, session 5m), SCAN xóa theo tenant; local L1 chỉ là fallback khi `new` trong unit test. `@JsonIgnore` trên `isExpired()` để JSON session round-trip. |
| Org cache | `plugins/attendance/src/main/java/com/vn9melody/openerp/plugins/attendance/service/OrgDirectoryService.java` | org cache ghi Redis `plugin:attendance:orgdir:<tenant>:<orgKey>`, TTL 60s (≤60s theo ADR §8.2.1), invalidate theo tenant/orgKey bằng SCAN. |
| POM | `plugins/attendance/pom.xml` | thêm `io.quarkus:quarkus-redis-client` (chưa có trước đó). |
| Test | `plugins/attendance/src/test/java/com/vn9melody/openerp/plugins/attendance/service/ScaleRedisSharedStateTest.java` (mới) | 4 test JUnit 5 trên **Redis thật** (db 9): 2 instance chia sẻ lockout; chia sẻ session + invalidate chéo; 2 tenant cùng device độc lập; org cache chia sẻ + invalidate + TTL. Không H2, không mock DB, không `.spec.ts`. |
| Harness | `scripts/scale/s21r_scale_harness.py` | thêm `--prefix`; discovery cổng publish thật (Docker gán 18082-18085, không phải 18080+i); round-robin tải qua **mọi** replica; `wait_ready` trước khi đo; sửa lỗi `curl -o /dev/null` trên Windows (rc=23). |
| Scale image | `scripts/scale/Dockerfile.backend-scale`, `scripts/scale/.dockerignore.scale` (mới) | build runtime image từ fast-jar build trên host (xem mục 3). |
| Consumer | `scripts/scale/docker-compose.consumer-scale.yml`, `scripts/scale/s21r_consumer_scale.py` (mới) | bật consumer + đo consumer-group/membership/lag 1→N. |
| Compose | `docker-compose.yml` (chỉ khối `backend-scale`) | thêm `QUARKUS_DATASOURCE_READ_JDBC_URL`, `OPENERP_SECURITY_AES_KEY` (dev-only), `OPENERP_PLUGIN_DB_BACKUP_ROOT`, `OPENERP_PLUGIN_DB_RESTORE_DRILL_DATABASE` — thiếu các giá trị này container exits trước khi health lên. |
| Evidence | `08_testing/evidence/logs/S21-067_*` | baseline, build logs, harness log/JSON, test logs, consumer log. |
| K8s | `deployments/k8s/overlays/scale21r/**` | giữ nguyên từ TASK-637 (replicas=4, replicas pgbouncer=4, đã ghi nhãn đề xuất O-R21-05); không sửa thêm. |

**Lưu ý path:** work order ghi `plugins/organization/.../OrgDirectoryService.java`, nhưng file thực tế nằm ở `plugins/attendance/.../OrgDirectoryService.java` (đúng với TASK-637/ADR). Không có class nào tên `OrgDirectoryService` trong `plugins/organization`; do đó chỉ sửa POM attendance (phục vụ cả hai service). Không đụng `plugins/organization/pom.xml`.

## 3. Kiểm chứng thật

| Lệnh | Môi trường | Kết quả |
| :--- | :--- | :--- |
| `docker compose --profile scale --profile kafka build backend-scale` | Docker 29.6.2 | **FAIL** — `plugin-sdk:1.0.0` / `plugin-persistence-spi:1.0.0` không có trên Maven Central, build container dùng local repo trống. Log `S21-067_..._02_image_build_retry.log`. |
| `mvn -o package -DskipTests -Dquarkus.package.type=fast-jar` (trong `src/backend`, host ~/.m2 có artifact) + `docker build -f scripts/scale/Dockerfile.backend-scale -t open-erp/backend:scale /tmp/s21r-scale-ctx` | host Maven 3.9.12 / Temurin 21 / Docker | **PASS** — image `open-erp/backend:scale` (`3df59a3a752b`) tồn tại. Log `..._03`, `..._06`. |
| `mvn -o -q test-compile -DskipTests` (plugins/attendance) | host | **PASS** (RC=0). |
| `mvn -o -q -Dtest=ScaleRedisSharedStateTest,KioskSecurityServiceTest test` | Redis 7.2 thật db9, không H2 | **PASS** — 4/4 + 5/5 tests, 0 failures. Log `..._12`. (Lần đầu 3/4, đã sửa `@JsonIgnore` cho `expired`.) |
| `python -I scripts/scale/s21r_scale_harness.py --requests 40 --prefix S21-067` | 4 backend container thật + PostgreSQL primary/replica + Redis + Kafka; `openerp_test_s21rscale` | **PASS harness, 4 replica health 200, 0 error.** Số liệu thực đo trong `S21-067_scale_harness.log`: N=1 3.77 rps / p95 74ms / p99 75ms; N=2 1.98 rps / p95 180ms / p99 358ms; N=4 3.48 rps / p95 87ms / p99 122ms; 40 request/step, error_rate 0.0. **Không có tăng throughput theo N** → không phải bằng chứng scale-out. |
| Static grep trong harness (`entity-write`/`cross-plugin-writes`, static credential map) | source tree | REST data call-site = **0 hits**; static credential map = 0 hits; static ThreadLocal UUID = 2 hits (đều comment fallback: `TenantJpaContext.java:43`, `TenantContextBridge.java:23`) → REVIEW, không phải blocker mới. |
| `kafka-topics --alter --topic openerp.events --partitions 4` | Kafka 7.6 thật | **PASS** — partitions=4 ≥ N=4 (ngưỡng đề xuất). |
| `python -I scripts/scale/s21r_consumer_scale.py --events 500 --prefix S21-067` | Kafka 7.6 thật, topic `openerp.events` 4 partitions, consumer group `openerp-cross-plugin-write-core` bật qua override | **PASS đo lường (REVIEW verdict):** N=1 members 2 (rebalance), lag đỉnh **354 → 0 trong 9.39s**, **53.25 events/s**; N=2 members 3 (rebalance transient), lag đỉnh 0 (đã tiêu thụ trước lần sample 0.4s), **90.42 events/s** (500 events / 5.53s). Xem `S21-067_consumer_scale.log`. Lần đầu (`..._14a_consumer_stale_group.log`) đo nhầm group cũ → đã thay bằng stop/delete/readiness/peak-sampler. Group delete trả `GroupNotEmptyException` (session chưa hết hạn) nhưng không ảnh hưởng số liệu produce/consume. |

Chưa chạy: business-path load (chỉ health probe), cross-tenant data assertion trên 4 replica, HPA/k8s apply, full backend suite, plugin attendance toàn bộ suite (tranche SDK concurrent), idempotency-inbox duplicate check với event thật (CROSS_PLUGIN event-type header + `event_consumer_checkpoint`).

## 4. Rủi ro / blocker & owner

| Blocker | Owner | Việc cần làm |
| :--- | :--- | :--- |
| Health-probe không phải business path; throughput không tăng theo N | SRE/PM | Cần harness tải luồng nghiệp vụ thật (tenant-scoped read/write) trước khi nói CÓ. |
| 0 cross-tenant leak chưa assert bằng dữ liệu | QA | Thêm kịch bản đọc chéo tenant trên 4 replica. |
| Consumer/idempotency chưa đầy đủ | SRE/PM | Lag/throughput 1→2 đã đo; cần chạy với event thật (`FORM_ENTITY_WRITE_REQUESTED`, event-id header) và đếm `event_consumer_checkpoint` khi rebalance để chứng minh 0 duplicate. Group delete cần đợi session timeout. |
| Ngưỡng O-R21-05 chưa duyệt | PM/Khách hàng | Xác nhận N=2/4, lag 5s, TTL 2s trước khi QA dùng làm tiêu chí Pass. |
| Redis fail-open khi broker lỗi | Plugin owner | Hiện lockout/session cache fail-open (giữ request không crash); cần policy fail-closed nếu yêu cầu bảo mật. |
| `quarkus.redis.hosts` plugin mặc định `localhost:6379` | Plugin owner/deploy | Cần đặt qua env khi deploy plugin container (ngoài write scope). |
| Image build của `src/backend/Dockerfile` phụ thuộc artifact nội bộ chưa install | SRE | Dùng runtime Dockerfile trong `scripts/scale/` hoặc install SDK/persistence-spi vào build context; không sửa Dockerfile ngoài scope. |

## 5. Việc tiếp theo cho QA (qua PM)

- Dùng **một** `TR-S21-001` canonical, tăng version; gắn evidence `S21-067_*`; ghi AC-S21-20 = **KHÔNG (chưa chứng minh được)** kèm số liệu thật và blocker mục 4.
- Không tự đánh Done/Fixed/Resolved; Không ký sign-off khi AC-S21-19/20 còn Blocked.
- Nếu O-R21-05 được duyệt và SRE bổ sung business-path load + cross-tenant assert + consumer idempotency, mới xem xét đổi verdict.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | Developer thử lại TASK-642: build image, đo tải N=1/2/4, chuyển 2 cache sang Redis, attempt consumer scale; verdict giữ KHÔNG | Work order TASK-642; evidence `S21-067_*` |
