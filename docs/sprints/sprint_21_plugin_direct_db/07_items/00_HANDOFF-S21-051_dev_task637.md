# HANDOFF-S21-051 — Developer bàn giao TASK-637 (scale-out proof)

| Trường | Giá trị |
| :--- | :--- |
| ID / item | HANDOFF-S21-051 / `TASK-637` (To Do 0.1 -> In Review 0.2) |
| Ngày / người gửi | 2026-12-14 / `sdlc-developer` |
| Người nhận | `sdlc-pm` (không giao trực tiếp QA) |
| Input | `CONF-S21-001` 1.4 AC-S21-20; `ADR-S21-004` 1.2 §8/§8.2.1/§8.3; `DES-ARCH` 0.15 §19.2/§19.3/§19.5/§19.6; `ANL-S21-002` §6; `EVID-REOPEN-001` 0.1 §6 |
| Baseline | Working tree tại phiên 2026-12-14 (có tranche A/B/C chỉnh sửa đồng thời ở `plugins/*`, `plugins/sdk`) |

## 1. Câu trả lời cho "auto scale nổi không?"

**KHÔNG — chưa chứng minh được (Blocked/Not Run một phần).** Không phải vì phép thử interleave fail (interleave **PASS**), mà vì:

1. Phép thử tải N=1->2->4 **Not Run** (không có image `open-erp/backend:scale`; cố tình không build để tránh contention build với tranche A/B/C). Không có throughput/p95/p99/error rate thực đo tại N>1.
2. Hai cache plugin-local (`KioskSecurityService`, `OrgDirectoryService`) vẫn **process-local** khi chạy nhiều replica. Chuyển sang Redis cần thêm `quarkus-redis-client` vào `plugins/attendance/pom.xml` — **ngoài write scope** của item này. Owner: plugin owner + PM (mở rộng scope).
3. Consumer group `openerp-cross-plugin-write-core` không hiện diện trên broker local lúc đo -> scale consumer 1->N với lag/duplicate **Not Run**.

Ngưỡng `N=2/4`, `lag 5s`, `TTL 2s`, `max-pools 256`, `idle 120s` đều là **đề xuất chờ O-R21-05**; không có số nào bị bịa là đã duyệt/đo được.

## 2. Đã đổi (trong write scope)

| Nhóm | File |
| :--- | :--- |
| Tenant state | `src/backend/src/main/java/com/vn9melody/openerp/core/tenancy/TenantJpaContext.java` — CDI `@RequestScoped` `TenantRequestContext` là nguồn duy nhất; ThreadLocal chỉ còn fallback no-CDI; activate/terminate + restore trong `finally` |
| Pool/registry | `core/tenancy/DedicatedTenantDatasourceFactory.java` — key `(tenant,plugin,role,generation)`, LRU bounded, lazy, idle-close, generation evict; `core/tenancy/TenantDatabaseRegistryReader.java` — negative cache bounded + TTL |
| Cache/registry | `modules/eventhub/cache/TenantCacheIndex.java` (Redis `(tenant,plugin)` + TTL + bounded L1 + tombstone), `modules/eventhub/cache/TenantCacheRedisBridge.java` (mới), `modules/eventhub/crossplugin/CrossPluginWriteHandlerRegistry.java` (immutable copy-on-write), `modules/plugin/data/PluginDescriptorRegistry.java` (immutable snapshot bounded) |
| Plugin-local | `plugins/attendance/.../KioskSecurityService.java` (key `(tenant,device|token)`, TTL, bounded, token-prefix tenant), `plugins/attendance/.../OrgDirectoryService.java` (key `(tenant,org_key)`, TTL<=60s, bounded, invalidate) |
| SDK pool | `plugins/sdk/.../data/PluginDbConnectionManager.java` — max-pools/idle-close, LRU evict, touch/lastUsedAt |
| Scale config | `docker-compose.yml` (`backend-scale`, profile `scale`, port range, no `container_name`), `deployments/k8s/overlays/scale21r/{kustomization,backend-replicas,pgbouncer-replicas}.yaml` |
| Harness/test | `scripts/scale/s21r_scale_harness.py`, `src/backend/src/test/java/com/vn9melody/openerp/core/tenancy/ScaleOutTwoTenantInterleaveTest.java` |
| Evidence | `08_testing/evidence/logs/S21-051_*` (6 log files) + handoff này |

Không đụng design docs, rules, TR, item khác, gRPC adapters (TASK-640), file plugin khác hoặc pom.

## 3. Kiểm chứng thật

| Lệnh | Môi trường | Kết quả |
| :--- | :--- | :--- |
| `mvn -o -Dtest=ScaleOutTwoTenantInterleaveTest test` | isolated `/tmp/s21r-backend-build`, PostgreSQL thật `openerp_test_s21rscale`, Redis idx 2, Kafka local | **PASS** — 2 tests, 0 failures (120 vòng xen kẽ 2 tenant + platform-scope) |
| `mvn -o -Dtest=BackgroundJobTenantContextTest,CacheInvalidationIsolationTest,CrossPluginWriteInProcessMissingHandlerTest,TenantJpaRoutingTest test` | cùng môi trường | 16 tests: 15 PASS, 1 FAIL (cache invalidation) -> đã sửa bridge + tombstone |
| `mvn -o -Dtest=CacheInvalidationIsolationTest test` (retest) | cùng môi trường | **PASS** — 3 tests, 0 failures |
| `mvn -o -pl sdk,attendance -am test-compile` | isolated `/tmp/s21r-plugins-build` | SDK **SUCCESS** (gồm `PluginDbConnectionManager`); attendance FAIL do tranche agent xoá `PluginSqlQuery`/`PluginDataClient`/`PluginQueryResult` khỏi SDK trong lúc chạy — không phải lỗi TASK-637; `KioskSecurityService` không có lỗi compile |
| `python -I scripts/scale/s21r_scale_harness.py --no-compose` | Docker Postgres/Redis/Kafka thật | Kafka partitions ALTER -> 4; static grep REST data call-site = 0; consumer group absent -> Not Run |
| `docker compose --profile scale --profile kafka config --services` | local | PASS (services hợp lệ) |
| `docker compose ... up -d --no-build --scale backend-scale=2` | local | FAIL: `No such image: open-erp/backend:scale` -> load test **Not Run** |

Log đầy đủ: `S21-051_targeted_test.log`, `S21-051_regression_tests.log`, `S21-051_cache_invalidation_retest.log`, `S21-051_plugin_compile.log`, `S21-051_scale_harness.log`, `S21-051_pool_config.log`, `S21-051_source_review.log`, `S21-051_load_test.log`.

`node .agents/skills/sdlc-workflow/scripts/check-docs.mjs <2 file đã đổi>` | local | PASS — 2 markdown files, 0 errors (0 link checked vì 2 file dùng path tương đối tới file có sẵn; document IDs 2)

Chưa chạy: full backend suite, plugin attendance suite (do concurrent SDK deletions), k8s apply, HPA, production load. Không có H2, không có `.spec.ts`, không `git commit/push`.

## 4. Rủi ro / blocker & owner

| Blocker | Owner | Việc cần làm |
| :--- | :--- | :--- |
| 2 cache plugin-local vẫn process-local trên nhiều replica | plugin owner + PM | Cho phép sửa `plugins/attendance/pom.xml` để thêm `quarkus-redis-client`, chuyển state sang Redis key `(tenant,user/org)` |
| Load test N=1->2->4 chưa chạy | PM/SRE | Build image `open-erp/backend:scale` sau khi tranche A/B/C ổn định, chạy harness không `--no-compose`, lưu số liệu thực |
| Consumer group absent | SRE | Chạy CrossPluginWriteKafkaConsumerJob có cấu hình broker thật, đo lag/duplicate khi scale 1->N |
| Ngưỡng chưa duyệt | PM/Khách hàng | Xác nhận O-R21-05 trước khi QA dùng làm tiêu chí Pass |
| Port 9001 bị chiếm trong log test | môi trường | Race với test agent khác; không ảnh hưởng kết quả interleave (test vẫn PASS) |

## 5. Việc tiếp theo cho QA (qua PM)

- Dùng **một** `TR-S21-001` canonical, tăng version; gắn evidence `S21-051_*`; ghi rõ AC-S21-20 = **KHÔNG (chưa chứng minh)** kèm blocker/owner ở mục 4.
- Khi blocker được mở: chạy lại interleave + load 1->2->4 + consumer scale; chỉ đổi verdict sau có số liệu thật.
- Regression: `BackgroundJobTenantContextTest`, `CacheInvalidationIsolationTest`, `TenantJpaRoutingTest`, `CrossPluginWriteInProcessMissingHandlerTest` đã chạy; không tự đánh Done/Fixed/Resolved thay QA.
