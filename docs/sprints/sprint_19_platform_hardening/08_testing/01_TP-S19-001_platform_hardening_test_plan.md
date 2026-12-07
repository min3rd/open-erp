# TP-S19-001: Kế hoạch kiểm thử Sprint 19 — Gia cố nền tảng (G1–G8)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TP-S19-001 / Test Plan / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Active / 1.0 / 2026-12-07 |
| Owner / tester / reviewer | QA/QC Agent / QA/QC Agent / Chưa review độc lập |
| Baseline | `develop` commit `e6be3e9d5b255e504a0aa05199a613f5a5a18881` + working tree Sprint 19 chưa commit (snapshot 2026-12-07) |
| Môi trường | Windows 10, Node 24.15.0, PostgreSQL 16 primary + replica streaming, Redis 7.2, PgBouncer 1.23.1, Kafka 7.6.0, Chromium Playwright |
| Đầu vào | `CONF-S19-001` 1.0 (Owner-directed), `SOL/ADR/DES` + `IMP-S19-001` 1.0 (Implementation Baseline, Self-reviewed), 36 item `07_items/` |
| TR canonical | `02_TR-S19-001_platform_hardening_qa.md` — file duy nhất của sprint |
| Đọc trước / đọc tiếp | [00_READING_GUIDE](../00_READING_GUIDE.md) · [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) · [IMP-S19-001](../05_solutions/07_IMPLEMENTATION_BASELINE-S19-001.md) / TR-S19-001, REV-S19-001 |

> **Gate:** `CONF-S19-001` là Owner-directed implementation, **không phải chữ ký khách hàng**. QA chỉ kết luận trên bằng chứng chạy thật; phần thiếu môi trường ghi `Blocked`, không tô hồng. QA không ký thay khách hàng/PM.

## 1. Mục tiêu

1. Kiểm chứng 32 AC của Sprint 19 theo luồng nghiệp vụ end-to-end, không kiểm tra chức năng rời rạc.
2. Xác nhận backend trên PostgreSQL/Redis thật, không H2/mock DB; frontend dual-mode Desktop 1440×900 và Mobile 390×844; 0 `console.error`, 0 overflow, touch target ≥ 40 px.
3. Xác nhận bằng chứng hạ tầng: replica streaming, PgBouncer transaction pooling, OCI registry, K8s smoke, PDF worker, Playwright harness.
4. Ghi bug riêng cho từng lỗi thực tế; giữ một TR canonical duy nhất; không tạo report thứ hai.

## 2. Phạm vi

### 2.1. Trong phạm vi

| Nhóm | Nội dung | Item | Tranche |
| :--- | :--- | :--- | :--- |
| G1 | RLS, `TenantBaseEntity`, tenant GUC, cross-tenant | FEAT-54, TASK-554..556 | 1 |
| G2 | Read/Write datasource, PgBouncer, Database-per-Tenant | FEAT-55/56, TASK-557..560 | 1, 3 |
| G3 | Plugin Data Gateway độc lập | FEAT-57, TASK-561..562 | 2 |
| G4 | Outbox, Kafka retry/DLQ, cache invalidation | FEAT-58, TASK-563..565 | 2 |
| G5 | Shared singleton runtime, Open Shadow DOM | FEAT-59, TASK-566..567 | 3 |
| G6 | List State, `op:route-change`, ErrorCode, `#id`, Node, SDK | FEAT-60/61/62, REFACTOR-1..3, TASK-568..570 | 1, 2 |
| G7 | PDF Worker/OffscreenCanvas, mã hóa, tệp lớn | FEAT-63, TASK-571..572 | 3 |
| G8 | Playwright dual-mode, K8s/OCI smoke, OpenTelemetry | FEAT-64, TASK-573..575 | 3 |

### 2.2. Ngoài phạm vi

- Thay đổi scope/AC Sprint 17/18.
- Nghiệp vụ mới ngoài 8 nhóm G1–G8.
- Unit test frontend `.spec.ts` (dự án cấm).
- Tạo TR thứ hai hoặc tách ảnh nghiệm thu ra ngoài TR.
- Ký thay khách hàng/PM; tuyên bố PASS cho phần `Blocked`.

## 3. Môi trường và dữ liệu

| Hạng mục | Giá trị | Ghi chú |
| :--- | :--- | :--- |
| Baseline | `e6be3e9d` + working tree 357 file thay đổi | Không commit/push trong phiên QA |
| Backend DB | PostgreSQL 16 `openerp_test_s19` (primary), `openerp_read_s19`/`openerp_read` cho read tests | Dữ liệu migrate/seed thật; không H2 |
| Redis | `redis://:openerp_redis_password@localhost:6379/1` (test) | Session/cache thật |
| Replica | `openerp-postgres-replica` port 5433, streaming | Kiểm `pg_is_in_recovery=t` |
| PgBouncer | `openerp-pgbouncer` port 6432, transaction pooling | DB map `openerp_test_write/read` |
| Kafka | `openerp-kafka` 7.6.0 port 9092 | Dùng cho outbox/DLQ test |
| Browser | Chromium Playwright; Desktop 1440×900, Mobile 390×844 `isMobile/hasTouch` | Harness static `e2e/harness` |
| Tenant/tài khoản | Backend fixture tenant A/B; platform admin test `s2plat-*`; không dùng dữ liệu production | Ghi rõ trong TR |
| Công cụ | Maven Surefire, RestAssured, Playwright, Node scripts, Docker | Selector `#id` |

## 4. Luồng kiểm thử end-to-end

| Flow | Actor / mục tiêu | AC | Bề mặt | Bằng chứng dự kiến |
| :--- | :--- | :--- | :--- | :--- |
| F-01 | Backend tenant A/B: chứng minh RLS/GUC fail-closed, không đọc/ghi chéo | AC-S19-01..04 | PostgreSQL thật, JUnit 5 + RestAssured | `s19-targeted-fresh.log`, `s19-full-test.log` |
| F-02 | Backend vận hành: write primary, read replica, PgBouncer transaction, DBT resolver | AC-S19-05..08 | PostgreSQL primary/replica, PgBouncer | `s19-targeted-fresh.log`, smoke PgBouncer, work log |
| F-03 | Plugin gọi dữ liệu qua Gateway độc lập, token service, cross-tenant | AC-S19-09..12 | `src/plugin-gateway`, Core proxy | `s19-gateway-test.log`, `s19-g4-test.log` |
| F-04 | Nghiệp vụ commit/rollback: outbox đúng một event, retry/DLQ, cache invalidation 2 tenant | AC-S19-13..16 | PostgreSQL, Kafka, Redis | `s19-g4-test.log`, `s19-full-test.log` |
| F-05 | Host/plugin: shared runtime, Shadow DOM, Light DOM rollback | AC-S19-17..19 | Build Web/Mobile/Catalog/Employee; browser runtime | `s19-web-build.log`...; runtime `Blocked` nếu không có app |
| F-06 | Người dùng danh sách: filter/sort/page/context menu/drawer, list state, ErrorCode, `#id` | AC-S19-20..25 | Harness Desktop/Mobile + static checks | 9 ảnh harness, `s19-harness-measurements.json` |
| F-07 | Người dùng mở PDF lớn/mã hóa: worker, fallback, giới hạn tệp | AC-S19-26..28 | Office web + Chromium/CDP | `s19-pdf-worker.log` |
| F-08 | CI/E2E: Playwright dual-mode, OCI push/pull, K8s smoke, OTel | AC-S19-29..32 | Playwright, Docker registry, kubectl/OTel | `s19-e2e-harness.log`, `s19-oci-registry-smoke.log`, `s19-k8s-dry-run.log` |

Mỗi flow phải có happy path và nhánh lỗi/negative quan trọng (thiếu tenant, token sai, rollback, lỗi quyền, K8s thiếu cluster).

## 5. Truy vết AC → flow

| AC | Flow | Kịch bản chính | Kết quả dự kiến |
| :--- | :--- | :--- | :--- |
| AC-S19-01 | F-01 | Không GUC → 0 dòng; GUC A → chỉ A; INSERT B bị từ chối; coverage bảng tenant-scoped | Pass nếu RLS coverage 100%; `event_outbox` là gap |
| AC-S19-02 | F-01 | SET LOCAL GUC, commit/rollback, connection reuse, thiếu tenant 4xx | Pass |
| AC-S19-03 | F-01 | Architecture test entity/migration thiếu `tenant_id` fail build; whitelist review | Pass |
| AC-S19-04 | F-01 | Platform/auth exception; job/platform role tường minh; không đọc chéo | Partial nếu outbox chưa policy |
| AC-S19-05 | F-02 | Ghi write, đọc replica streaming; health riêng primary/replica | Pass |
| AC-S19-06 | F-02 | Read-your-writes sau ghi | Pass |
| AC-S19-07 | F-02 | PgBouncer transaction pooling 2 transaction/2 tenant | Pass |
| AC-S19-08 | F-02 | Tenant DEDICATED sample + route JPA + backup/health | Blocked nếu chưa route JPA |
| AC-S19-09 | F-03 | Gateway stateless, 2 replica, SDK config | Partial nếu chưa deploy 2 replica |
| AC-S19-10 | F-03 | Service token, từ chối tenant_id payload, token hết hạn/quyền descriptor | Pass |
| AC-S19-11 | F-03 | Dừng 1 replica, Core degrade/phục hồi | Blocked nếu chưa deploy |
| AC-S19-12 | F-03 | Proto tương thích 2 phiên bản SDK/Gateway | Partial |
| AC-S19-13 | F-04 | Outbox cùng transaction; rollback 0 event, commit 1 event | Pass |
| AC-S19-14 | F-04 | Retry/backoff, DLQ, consumer idempotent, metric backlog | Pass/Partial |
| AC-S19-15 | F-04 | OTP/email sau commit; rollback không gửi, commit đúng một lần | Pass |
| AC-S19-16 | F-04 | Cache invalidation 2 tenant không xóa chéo | Pass |
| AC-S19-17 | F-05 | 2 plugin cùng major không nạp runtime trùng; khác major bị từ chối | Partial nếu chỉ build |
| AC-S19-18 | F-05 | Open Shadow DOM, CSS/theme/slot/event; Desktop+Mobile; 0 console.error | Blocked nếu không có app runtime |
| AC-S19-19 | F-05 | Light DOM feature flag/rollback, route/dữ liệu giữ nguyên | Partial |
| AC-S19-20 | F-06 | List State URL source of truth; F5/Back/Forward; 0 console.error | Partial nếu harness không route thật |
| AC-S19-21 | F-06 | `op:route-change` v2 validate/sanitize; v1 tương thích | Partial/Not Run |
| AC-S19-22 | F-06 | ErrorCode enum Java/TS parity; 4 khuôn mẫu; không String literal | Pass |
| AC-S19-23 | F-06 | Shared component `buttonId/panelId/inputId`; QA chọn `#id` Desktop/Mobile | Fail nếu strict audit > 0 |
| AC-S19-24 | F-06 | `.nvmrc`/engines khớp; `npm ci` Web/Mobile/CLI; CI đúng Node | Partial |
| AC-S19-25 | F-06 | Publish private registry, cài/chạy CLI+SDK, tài liệu release | Fail/Blocked nếu chưa publish |
| AC-S19-26 | F-07 | Worker OffscreenCanvas, main thread không block, fallback | Pass |
| AC-S19-27 | F-07 | PDF mã hóa: nhập mật khẩu, giải mã, sai mật khẩu i18n, không lưu/log | Fail nếu decryptor absent |
| AC-S19-28 | F-07 | Ngưỡng tệp cấu hình, tiến trình/hủy, tệp vượt ngưỡng | Partial |
| AC-S19-29 | F-08 | Playwright Desktop+Mobile, `#id`, 0 console.error, ảnh trong TR | Pass |
| AC-S19-30 | F-08 | CI push/pull OCI thật, deploy K8s, rollout/health, fail pipeline | Partial/Blocked |
| AC-S19-31 | F-08 | OTel trace HTTP/gRPC/Kafka, `tenant_id`, không PII | Blocked nếu chưa collector |
| AC-S19-32 | F-08 | `%test` mailer mock, deployer/image-builder noop, smoke ngoài noop | Partial |

## 6. Loại kiểm thử và cách chạy

| Loại | Lệnh/cách chạy | Điều kiện |
| :--- | :--- | :--- |
| Backend targeted | `mvn -f src/backend/pom.xml test -Dtest=...` trên `openerp_test_s19` | PostgreSQL/Redis thật |
| Backend full | `mvn -f src/backend/pom.xml test` | Log `.s19-full-test.log` |
| Gateway module | `mvn -f src/plugin-gateway/pom.xml test` | Java 21 |
| SDK | `mvn -f <plugin-sdk>/pom.xml test` | Build |
| E2E harness | `npm --prefix e2e run test:harness` | Chromium |
| E2E typecheck | `npm --prefix e2e run typecheck` | TS |
| PDF worker | `node plugins/office-webapp/web/scripts/qa-pdf-worker.mjs` | Chromium/Edge, fixture |
| Office smoke | `npm run office:test` | Build Office |
| Static checks | `npm run i18n:check:strict`, `npm run error-code:check`, `node scripts/audit-shared-ids.mjs [--strict]` | Node |
| Hạ tầng | `docker compose ...`, `node scripts/smoke-k8s.mjs --dry-run/--registry-only/--cluster` | Docker/K8s |
| Ảnh nghiệm thu | Script `evidence/capture-harness-evidence.cjs` | Playwright; 1440×900/390×844 |

## 7. Quản lý bug và evidence

- Mỗi lỗi một file `07_items/BUG-<n>_<slug>.md`; severity `Critical/High/Medium/Low`; có bước tái hiện, expected/actual, môi trường, evidence.
- Bug dự kiến/đã tạo: `BUG-301`..`BUG-308`.
- Ảnh nghiệm thu lưu `08_testing/evidence/`, chụp full viewport, nhúng trong TR canonical với caption; không chụp chức năng rời rạc.
- Log lớn (backend, PDF, E2E) lưu `08_testing/evidence/`, link từ TR; không thay thế ảnh.
- Retest cập nhật cùng TR, tăng version, giữ lần Fail cũ.

## 8. Tiêu chí vào/ra

### 8.1. Entry

- `CONF-S19-001` owner-directed và `SOL/ADR/DES/IMP` baseline đã có.
- PostgreSQL/Redis thật chạy; test DB migrate được; browser Playwright sẵn sàng.
- Handoff/log của implementation có thể đọc lại.

### 8.2. Exit (QA gate)

- Mọi AC có flow/kịch bản hoặc lý do `Blocked`/`Not Run`.
- 0 `Critical`/`High` mở; full backend suite xanh; E2E dual-mode 0 console.error/0 overflow/touch ≥ 40 px.
- Ảnh nghiệm thu nhúng đầy đủ; một TR canonical; sign-off QA chỉ khi đủ evidence.
- PM DoD và customer acceptance là gate riêng; QA không tự ký thay.

## 9. Rủi ro và blocker dự kiến

| Mã | Rủi ro/blocker | Ảnh hưởng | Cách xử lý |
| :--- | :--- | :--- | :--- |
| P1 | Full suite backend có 16 failure (2026-12-07) | QA gate fail | Tách bug 302–305, retest sau fix |
| P2 | Không có K8s cluster/kind/k3d | AC-S19-30 blocked | Ghi `Blocked`; giữ manifest/script |
| P3 | Chưa có OTel collector thật | AC-S19-31 blocked | Ghi `Blocked`; cấu hình `quarkus.otel.*` đã có |
| P4 | Không có app web runtime đầy đủ cho Shadow DOM/route thật | AC-S19-18/20/21 blocked | Harness static; ghi limitation |
| P5 | Private registry npm chưa có credential | AC-S19-25 blocked | Bug 308; chỉ pack dry-run |
| P6 | 1.274 mount shared component thiếu `#id` | AC-S19-23 fail | Bug 306; REFACTOR-3 |
| P7 | WASM/server PDF decryptor chưa có | AC-S19-27 fail | Bug 307 |
| P8 | `event_outbox` ngoài RLS | AC-S19-01/04 gap | Bug 301 |

## 10. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-07 | QA lập test plan 8 flow G1–G8, 32 AC, môi trường thật, evidence policy | QA/QC |
