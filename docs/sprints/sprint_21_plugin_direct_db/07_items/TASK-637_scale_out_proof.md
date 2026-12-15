# TASK-637 — Scale-out proof (stateless, pool, Kafka consumer, load 1→N)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-637 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done 1.0 / High (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED)** — scale-out proof: stateless/pool/Kafka/harness; HANDOFF-S21-051; AC-S21-20 đạt answer-requirement **KHÔNG** (chưa chứng minh scale) kèm evidence/blocker/owner; tiếp nối TASK-648/650/651; không Critical/High mở |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Đầu vào | `CONF-S21-001` 1.4 (AC-S21-20); `ADR-S21-004` 1.2 §8/§8.2.1; `DES-ARCH` 0.15 §19.2; `ANL-S21-002` §6; `EVID-REOPEN-001` 0.1 §6 |
| depends_on / blocks | `TASK-631/632/633`, tranche A/B/C, Design ready PASS / blocks QA AC-S21-20 |

## Mục tiêu / AC
Làm cho hệ thống **chứng minh được** scale-out (trả lời "auto scale nổi không?"). Xử lý state in-memory: `TenantJpaContext` static ThreadLocal → chứng minh request-scoped hoặc refactor; 6 registry/cache (`TenantCacheIndex`, `CrossPluginWriteHandlerRegistry`, `PluginDescriptorRegistry`, `DedicatedTenantDatasourceFactory`, `KioskSecurityService`, `OrgDirectoryService`) có invalidation/owner, interleave two-tenant fail → `Blocked` + AC-S21-20 = KHÔNG. Pool per `(tenant,plugin)` bounded/lazy/idle-close. Kafka partition >= consumer mục tiêu + inbox idempotent; `docker compose up --scale <service>=N` tăng replica 1→2→4 đo throughput/p95/p99/error; 0 cross-tenant leak, 0 REST data call-site lúc scale. Ngưỡng N=2/4, lag 5s, TTL 2s là **đề xuất chờ O-R21-05**, KHÔNG tự bịa số PASS.

## Write scope (chỉ)
`src/backend/src/main/java/.../core/tenancy/**`, `core/context/**`, `modules/eventhub/cache|crossplugin/**`, `modules/plugin/data/PluginDescriptorRegistry*`, `plugins/{attendance,organization}/.../service/{KioskSecurityService,OrgDirectoryService}.java`, `plugins/sdk/.../data/PluginDbConnectionManager.java`, `docker-compose*.yml`, `deployments/k8s/**`, scale-test harness/script. KHÔNG sửa design docs/rules/QA TR.

## Output
Source review log (request-scoped), cấu hình pool/consumer, scale-test script + log với số liệu, kết luận CÓ/KHÔNG kèm owner nếu KHÔNG.

## Kiểm chứng
PostgreSQL primary + replica, Redis, Kafka thật; chạy harness 1→N; log baseline/thời điểm/lệnh; 0 leak; evidence nhúng `TR-S21-001`; cấm H2.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo item theo reservation; ngưỡng chờ xác nhận O-R21-05 | Chỉ thị 2026-12-14; ADR-S21-004 1.2 |
| 0.2 | 2026-12-14 | Developer bàn giao In Review: request-scoped `TenantJpaContext` + refactor/invalidation 6 registry/cache + 2 cache local, pool bounded/lazy/idle, Kafka partitions=4, harness scale 1->N; interleave test PASS, cache regression PASS, load N>1 Not Run (thiếu image); verdict KHÔNG (chưa chứng minh) kèm blocker/owner | `00_HANDOFF-S21-051_dev_task637.md`; evidence `08_testing/evidence/logs/S21-051_*` |
