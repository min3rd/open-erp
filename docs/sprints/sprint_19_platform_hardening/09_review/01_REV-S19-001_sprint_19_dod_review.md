# [REV-S19-001] Nghiệm thu Sprint 19 — Platform Hardening (G1–G8)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | REV-S19-001 / Sprint review & DoD / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái | **CLOSED — PM DoD ĐẠT + nghiệm thu người dùng ghi nhận; Sprint 19 CLOSED (1.6, 2026-12-15)** |
| Người quyết định | PM Agent (DoD gate); QA/QC `TR-S19-001` 1.7 PASS; Chủ dự án (nghiệm thu ghi nhận từ yêu cầu trực tiếp phiên chính 2026-12-15 — PM ghi nhận, không tự ký thay) |
| Baseline | `develop` commit `e6be3e9d` + working tree Sprint 19 chưa commit (tại 1.5); code Sprint 19 đã commit tại `8281238e` "feat(platform-hardening): implement Sprint 19 G1-G8" — đã xác minh là ancestor của cả `origin/develop` và HEAD closure 2026-12-15. Closure baseline HEAD `87fb8bf1`. Full suite `openerp_test` reset **323/0/0/0** (1.7, 15m39s); gateway module **7/7**; build **11/11**; probe upgrade `openerp_test_upgradefix`; OTel Docker local (không kind) |
| Bằng chứng | [TR-S19-001 1.7](../08_testing/02_TR-S19-001_platform_hardening_qa.md) — một TR canonical, 18 ảnh mới Hình 33–50 nhúng; `s19-tr17-qa-full-suite-20261207-1402.log`; `s19-tr17-qa-gateway-suite-rerun-20261207-1402.log`; `s19-tr17-qa-gateway-suite-20261207-134831.log` (lịch sử 7/1); `s19-tr17-qa-ac19-lightdom-20261207-1410.log`; `s19-tr17-qa-ac21-route-change-20261207-1420.log`; `s19-tr17-qa-ac28-office-test-20261207-1412.log`; `s19-tr17-qa-ac28-pdf-e2e-20261207-1415.log`; `s19-ac24-verification-summary-20261207-130829.log`; `s19-tr17-qa-strict-id-20261207-1425.log`; `s19-tr17-qa-dom-web-rerun-20261207-1432.log`; `s19-tr17-qa-dom-mobile-20261207-1402.log`; `trace-spans-web-core.json`/`.log`; `s19-tr15-otel-kafka-tenant-20261207-044053.json`/`.log`; `s19-tr13-g3-gateway-failover-manual-20261207-070744.log`; [TP-S19-001](../08_testing/01_TP-S19-001_platform_hardening_test_plan.md) |
| Gate scope | `CONF-S19-001` **Owner-directed implementation**, không phải chữ ký khách hàng |
| Gate design | `SOL/ADR/DES` + `IMP-S19-001` 1.0 **Implementation Baseline (Self-reviewed)**; reviewer độc lập Pending |

---

## 1. Tóm tắt điều hành

Sprint 19 đã triển khai và kiểm chứng 8 nhóm G1–G8 trong working tree. Kết quả close-out 1.7:

- **Full backend suite cuối: 323 tests, 0 failures, 0 errors, 0 skipped — BUILD SUCCESS** (15m39s, kết thúc 14:18:02), PostgreSQL/Redis thật, DB `openerp_test` drop/recreate sạch + `V10.2.1`; registry bật nên `OciRegistryClientTest` **4/4**, không skip. Không H2. Lịch sử giữ: 1.5 đỏ **323/1** ở `OutboxRelayDlqTest` do test profile override sai property bootstrap; Developer sửa **một dòng test-config**, targeted outbox batch **8/8**, QA retest 1.6 xanh; `BUG-310` Resolved. Các flake cũ `OutboxRlsIsolationTest` có targeted/log lịch sử.
- **`BUG-301` High đã đóng**: `V10.2.0` ENABLE/FORCE RLS + 4 policy app + 2 policy relay; `V10.2.1` dọn policy legacy TO PUBLIC trên DB upgrade (8→6/0 PUBLIC, probe leak 1→0, idempotent); `OutboxRlsIsolationTest` 5/5, `TenantRlsCoverageTest` 5/5 trên fresh + upgrade probe.
- **G2 PASS**: JPA/EntityManager Database-per-Tenant opt-in `%dedicated-jpa`, resolver/connection provider, dedicated pool, Flyway provisioning, health group, backup/restore, fail-closed; `TenantJpaRoutingTest` 5/5 + `TenantDatabaseProvisioningTest` 1/1. **5 job nền đã bọc tenant context** (`AuditMaintenance`, `ImpersonationTimeout`, `TenantLifecycle`, `PluginOperationRecovery`, `WorkflowSlaScan`) — `BackgroundJobTenantContextTest` 7/7 + job tests 7/7, tổng **14/14**. `%dedicated-jpa` vẫn opt-in; dashboard/restore staging là backlog Sprint 20.
- **G3 PASS**: gateway 2 replica + PDB; kill thật pod `pn68r`, Service còn 1 endpoint, pod còn lại phục vụ 4 health + gRPC ping + execute; recovery 2/2 — **RESULT=FAILOVER_PASS**. **AC-S19-12 Pass**: `PluginDataGatewayCompatibilityTest` **2/2** (legacy v1 payload field 1/2/5 + unknown 999/1000 → gateway hiện tại; v2 client → legacy v1 gateway in-process), `PluginDataGatewayGrpcTest` **5/5**, gateway module **7/7** sau fix test-isolation; lần đầu module **7/1** do cache descriptor dùng chung key `gateway-demo@1.0.0`, giữ log lịch sử. Giới hạn: legacy binary mô phỏng in-process, không phải container binary phát hành cũ.
- **G4 PASS**: Kafka `acks=all`/idempotence/retries/retention/DLQ/Micrometer; `OutboxKafkaProductionTest` 1/1, `OutboxKafkaRelayTest` 1/1, `OutboxRelayDlqTest` 1/1.
- **G5 PASS**: harness **12/12**, Shadow DOM/CSS vars/Light DOM rollback; **AC-S19-19 Pass**: route/query `?filter=active&sort=name&page=2&drawer=details`, data `3 rows`/3 rows, marker, `reloadCount=0`, flag `openerp.feature.shadowDom=off`, light/shadow root 0/1/0, 0 console/overflow desktop+mobile.
- **G6 PASS**: `BUG-309` fixed; catalog journey **2/2** desktop/mobile `aria-sort`/F5/Back/Forward/filter/drawer; 0 console/overflow. **`BUG-306` Resolved (QA retest)**: codemod 98 template/1.205 mount/1.212 attribute, strict audit **1.398 mount / 0 thiếu ID**, idempotent 0/0/0; web/mobile/9 plugin build **11/11**; DOM **8 màn web + 3 màn Ionic 0 trùng ID**, 0 console. **AC-S19-21 Pass**: `route-change.e2e.ts` **2/2** trên app thật — v2 valid prefix đúng một lần, `javascript:`/traversal bị `PLUGIN_ROUTE_PATH_FORBIDDEN`, query key xấu bị `PLUGIN_ROUTE_PAYLOAD_INVALID`, v1 legacy chuẩn hóa; URL/rows không đổi, không reload, 0 console. **AC-S19-24 Pass**: `.nvmrc`/`.node-version` **24.15.0**, engines/lockfile khớp, `npm ci` CLI/web/mobile **exit 0**, CLI **11/11**, web/mobile build exit 0, CI 2 job pin **24.15.0**.
- **G7 PASS**: PDF AES-128 thật; PDFBox decrypt + office **679/679**; Playwright **8/8** desktop/mobile (large progress/cancel/recovery, oversize `OFFICE_FILE_TOO_LARGE` i18n, decrypt progress/cancel ABORTED), 10 ảnh, 0 application console/overflow. **AC-S19-28 Pass**.
- **G8 PASS**: Playwright login 6/6 + K8s/OCI PASS. **OTel full-chain thật** (Docker local, không kind): web trace `c8a40e39f1ecc8d61b883e972d756ca0` **72 span, 10/10 check** — browser W3C `traceparent` `4ff971f7adc6cac0` là parent Core HTTP `410fe4a658e2f25f` → plugin HTTP `d2eaf6a9fddf5710` → plugin gRPC `ae8ad791b56f88cf` → gateway server `4d3c1fe6be8a61b5` → gateway PostgreSQL `26c830dff3c4007c`, Redis `711214ab45b3a5b6` cùng trace; QA rerun `12c8d437f8aa60f6ba1ab08ffa83c90d` **98 span/10 check**. **Kafka tenant canonical** `6b1d9e3f5a7c4b208d4e6f8a0b2c4d6e` **14/14 check**: producer `ce645b8181f7b946` → consumer `ead48ad195d452ae`, cả 2 span đủ `tenant_id=815326cf…`, `plugin_key=catalog`, `query_id=catalog.types.visible`; header `traceparent` đúng producer; không PII. AC-S19-31/32 Pass.
- **`BUG-306`/`BUG-310` Resolved**: strict ID 1.398/0 và test-config DLQ; product DLQ vẫn được `OutboxKafkaProductionTest` chứng minh. `TASK-560` dashboard/staging restore còn backlog Sprint 20; 5 job `dedicated-jpa` wrapping đã hoàn tất.

**0 Critical/High/Medium/Low mở; 32/32 AC Pass.** QA `TR-S19-001` 1.7 sign-off **PASS**. PM DoD **ĐẠT kỹ thuật**, không phải nghiệm thu khách hàng.

| Nhóm | Kết quả | Bằng chứng chính |
| :--- | :--- | :--- |
| G1 RLS/tenant GUC | **PASS** — RLS/outbox/relay role + upgrade cleanup | `OutboxRlsIsolationTest` 5/5, `TenantRlsCoverageTest` 5/5, `V10.2.1`, full suite |
| G2 Datasource/PgBouncer/DBT | **PASS** — read/write, replica, PgBouncer, JPA/EntityManager DBT, provisioning/backup/health, 5 job tenant context | `TenantJpaRoutingTest` 5/5, `TenantDatabaseProvisioningTest` 1/1, job 14/14, ADR-S19-005 |
| G3 Gateway | **PASS** — 2 replica, PDB, kill-pod failover; proto 2 phiên bản 2/2 + 5/5, module 7/7 | `s19-tr13-g3-gateway-failover-manual-20261207-070744.log`; `s19-tr17-qa-gateway-suite-rerun-20261207-1402.log` |
| G4 Outbox/Kafka/cache | **PASS** — Kafka production/retention/DLQ/metrics | outbox suite, `OutboxKafkaProductionTest` 1/1 |
| G5 MFE/Shadow DOM | **PASS** — 2 plugin, 1 runtime, Shadow DOM/CSS vars/flag, route/data rollback 12/12 | `s19-tr17-qa-ac19-lightdom-20261207-1410.log`; 2 ảnh Hình 33–34 |
| G6 List State/ID/SDK | **PASS** — catalog 2/2, route-change 2/2, strict ID 1.398/0, DOM 8+3, build 11/11, npm ci/CI | `s19-tr17-qa-ac21-route-change-20261207-1420.log`; `s19-ac24-verification-summary-20261207-130829.log`; `s19-tr17-qa-strict-id-20261207-1425.log` |
| G7 PDF worker/decrypt | **PASS** — PDFBox backend + browser password/progress/cancel/oversize 8/8 dual-mode | `s19-tr17-qa-ac28-pdf-e2e-20261207-1415.log`; 10 ảnh Hình 41–50 |
| G8 E2E/K8s/OTel | **PASS** — E2E/K8s/OCI PASS; OTel web `c8a40e…` 72 span/10 check + Kafka `6b1d9e…` 14/14 (tái sử dụng) | `trace-spans-web-core.json`; `s19-tr15-otel-kafka-tenant-20261207-044053.json` |

## 2. Điều kiện DoD

| Điều kiện | Kết quả |
| :--- | :--- |
| 0 item `Critical`/`High` mở | **ĐẠT** — `BUG-301` Resolved; BUG-306/310 Resolved; 0 mở mọi mức |
| QA canonical duy nhất, ảnh nhúng, test E2E | **ĐẠT** — TR 1.7, 32/32 AC Pass, 18 ảnh mới Hình 33–50 nhúng; QA PASS |
| Backend test trên PostgreSQL/Redis thật | **ĐẠT** — full suite **323/0/0/0 BUILD SUCCESS** (15m39s); OCI 4/4, không skip; gateway module **7/7** |
| Frontend build + dual-mode browser | **ĐẠT** — 11/11 build; harness 12/12; login 6/6; catalog 2/2; route-change 2/2; PDF 8/8; DOM 8+3 màn 0 trùng |
| K8s/OCI smoke + failover | **ĐẠT (kind single-node)** — 2 replica, kill pod thật, FAILOVER_PASS; OCI local PASS |
| Tài liệu User/Deployment/Developer | **ĐẠT một phần** — deployment guide cập nhật failover/OTel build-time/RLS V10.2.1; platform hardening không có tính năng người dùng mới nên user guide N/A; catalog/PDF dùng guide Sprint 05/12 |
| Customer acceptance | **GHI NHẬN cho đóng Sprint (1.6, 2026-12-15)** — nguồn: yêu cầu trực tiếp của Chủ dự án phiên chính ngày 2026-12-15 (*"hoàn thành sprint 19 đi nhé và tạo PR đóng sprint đi"*, chuyển tiếp qua điều phối); PM ghi nhận là owner-directed acceptance cho phần còn treo, **không tự ký thay khách hàng** |

## 3. Bug/backlog sau close-out

| ID | Mức | Nội dung | Điều kiện đóng |
| :--- | :--- | :--- | :--- |
| `BUG-301` | High | `event_outbox` không RLS; relay cross-tenant; upgrade path còn policy PUBLIC | **Resolved (QA retest)** — V10.2.0 + V10.2.1 + relay role + tests |
| `BUG-306` | Medium | 1.220 mount shared component thiếu `#id` ngoài luồng S19 | **Resolved (QA retest)** — codemod 1.220→0; strict 1.398/0; DOM 8+3 màn 0 trùng |
| `BUG-307` | Medium | PDF mã hóa: backend PDFBox + browser E2E | **Resolved (QA retest)** — Playwright 2/2 desktop/mobile, 6 ảnh |
| `BUG-308` | Medium | Publish/cài registry | **Resolved (QA retest)** — Verdaccio, CLI 0.1.1; UI SDK Node ESM limitation |
| `BUG-309` | Medium | Catalog sort URL; `aria-sort`/F5 state | **Resolved (QA retest)** — E2E 2/2, `SORT_PATTERN` + host route convergence |
| `BUG-310` | Medium | `OutboxRelayDlqTest` override sai property bootstrap, full suite 1.5 đỏ | **Resolved (QA retest)** — một dòng test-config; targeted 8/8; full suite 1.6/1.7 323/0/0/0 |

`BUG-301`–`BUG-310` đều `Resolved (QA retest)`. Không có bug mới mở ở 1.7. Hai defect phát hiện trong lúc bổ sung test được ghi lịch sử tại TR mục 8: (a) `plugin-route.ts` chưa chặn `javascript:` sau chuẩn hóa path — đã fix trước QA handoff, QA xác nhận 2/2; (b) gateway module lần đầu 7/1 do hai `@QuarkusTest` dùng chung manifest cache — test-isolation, đã fix test fixture, rerun 7/7.

## 4. Điều kiện chuyển sang nghiệm thu khách hàng

1. ~~Chủ dự án đọc TR 1.7 + REV 1.5 và chấp thuận backlog còn lại: `TASK-560` dashboard/staging restore.~~ **Đã đáp ứng 2026-12-15** — Chủ dự án ra yêu cầu trực tiếp trong phiên chính: *"hoàn thành sprint 19 đi nhé và tạo PR đóng sprint đi"*; PM ghi nhận là owner-directed acceptance cho scope `CONF-S19-001` đã triển khai, không tự ký thay khách hàng.
2. ~~Chốt kế hoạch Sprint 20 cho `TASK-560` và các hạng mục hardening ngoài phạm vi.~~ **Đã đáp ứng** — Sprint 20 đã đóng; `TASK-560` (dashboard/staging restore production) được `REV-S20-001` ghi nhận là carry-over ngoài phạm vi local D3, giữ nguyên ID/file tại Sprint 19, owner `sdlc-developer`/sprint hardening tương lai — backlog có owner và đích rõ, không phải lỗi sản phẩm mở.
3. Không cần chữ ký giả; nghiệm thu được ghi nhận trung thực theo nguồn yêu cầu trực tiếp nêu trên (cùng pattern đã dùng khi đóng Sprint 21 ngày 2026-12-15).

## 5. Kết luận

Sprint 19 **đạt DoD kỹ thuật** với **0 Critical/High/Medium/Low mở**, **32/32 AC Pass** và đầy đủ evidence; G1–G8 đã đóng, gồm G3 proto compatibility, G5 route/data rollback, G6 route-change/Node/CI, G7 PDF progress/cancel, stable ID (BUG-306) và G8 OTel full-chain Web→Core→plugin→gRPC gateway→PostgreSQL/Redis + Kafka tenant. `TASK-560` dashboard/staging restore là backlog Sprint 20 (carry-over đã ghi tại `REV-S20-001`, owner/đích rõ), không phải lỗi sản phẩm. Kết luận 1.5 ghi *"Chưa phải nghiệm thu khách hàng; không commit/push trong phiên này"* — tại 1.6 (2026-12-15), nghiệm thu người dùng đã được ghi nhận từ yêu cầu trực tiếp của Chủ dự án (xem §6) và code Sprint 19 đã commit tại `8281238e`, có mặt trong `origin/develop`. Các giới hạn kỹ thuật được ghi trung thực trong TR 1.7: AC-S19-12 legacy binary mô phỏng in-process, AC-S19-24 CI template chưa chạy GitHub Actions thật và npm audit còn advisory upstream, AC-S19-28 progress decrypt phản ánh upload bytes (server compute không stream), browser không có OTel SDK, Kafka producer parent synthetic, consumer in-process, OTel bật lúc build, catalog container alias.

## 6. Closure — Sprint 19 CLOSED (1.6, 2026-12-15)

- **Nguồn đóng:** yêu cầu trực tiếp của Chủ dự án (người dùng phiên chính) ngày 2026-12-15: *"hoàn thành sprint 19 đi nhé và tạo PR đóng sprint đi"*, chuyển tiếp qua điều phối. PM ghi nhận đây là owner-directed acceptance cho phần còn treo (customer acceptance + closure); **PM không tự ký thay khách hàng** — cùng pattern đã dùng khi đóng Sprint 21 cùng ngày 2026-12-15.
- **Đối soát trước khi đóng (PM, 2026-12-15):**
  - Một TR canonical duy nhất `TR-S19-001` 1.7 **PASS sign-off**, 32/32 AC Pass, ảnh nghiệm thu nhúng trong report (Hình 33–50 cho 1.7); không có TR thứ hai trong `08_testing/`.
  - 0 item `Critical`/`High` mở; `BUG-301`…`BUG-310` đều **Resolved (QA retest)**; 36 FEAT/TASK/REFACTOR + BUG item có file riêng tại `07_items/`, trạng thái `Done (QA)`/`Resolved`.
  - `TASK-560` (Medium) là backlog carry-over có owner (`sdlc-developer`) và đích (sprint hardening tương lai, đã ghi tại `REV-S20-001` §backlog) — lý do: dashboard/restore staging production ngoài phạm vi local D3 của Sprint 20.
  - Code Sprint 19 đã commit tại `8281238e` ("feat(platform-hardening): implement Sprint 19 G1-G8"), xác minh là ancestor của `origin/develop` và HEAD closure — closure này là **docs-only**, không đổi code.
  - Bộ tài liệu: Deployment Guide cập nhật failover/OTel build-time/RLS `V10.2.1`; User Guide **N/A có lý do** (platform hardening không có tính năng người dùng mới; catalog/PDF dùng guide Sprint 05/12); Developer Guide dùng [Developer Reading Guide](../../../08_developer_guides/00_READING_GUIDE.md) + item pack Sprint 19.
- **Kết quả gate:** Customer acceptance **GHI NHẬN** (nguồn yêu cầu trực tiếp 2026-12-15, không phải chữ ký độc lập); Closure **CLOSED 2026-12-15**; baseline closure HEAD `87fb8bf1`, branch `docs/sprint-19-closure`, PR stacked lên `feat/sprint-21-plugin-direct-db` (PR #172 chưa merge tại thời điểm tạo; sau khi #172 merge, base tự retarget sang `develop`).
- **Giới hạn giữ nguyên từ 1.5/trễ hơn trong TR 1.7:** legacy binary mô phỏng in-process (AC-S19-12); CI template chưa chạy GitHub Actions thật + npm audit advisory upstream (AC-S19-24); progress decrypt phản ánh upload bytes, browser chưa có OTel SDK, Kafka producer parent synthetic, OTel bật lúc build (TR 1.7); `TASK-560` backlog có owner.
- PM chỉ thực hiện verification/đối soát trong closure này (Self-reviewed đúng thực tế); không có reviewer/QA độc lập mới.

## 7. Lịch sử phiên bản

| Version | Ngày | Người | Kết quả |
| :--- | :--- | :--- | :--- |
| 1.4 | 2026-12-07 | PM | **PASS kỹ thuật** — TR 1.6; full suite 323/0/0/0; G1–G8 PASS trừ các AC Partial 1.6; customer acceptance Pending |
| 1.5 | 2026-12-07 | PM | **PASS kỹ thuật** — TR 1.7; 32/32 AC Pass; full suite 323/0/0/0 (15m39s); gateway 7/7; build 11/11; strict ID 1.398/0; DOM 8+3 0 trùng; 0 bug mở; customer acceptance Pending |
| 1.6 | 2026-12-15 | PM | **CLOSED** — đối soát lại toàn pack (1 TR canonical 1.7 PASS; 0 Critical/High/Medium/Low mở; TASK-560 backlog có owner/đích); xác minh code Sprint 19 đã commit `8281238e` trong `origin/develop`; ghi nhận nghiệm thu người dùng từ yêu cầu trực tiếp phiên chính 2026-12-15 (*"hoàn thành sprint 19 đi nhé và tạo PR đóng sprint đi"*), không tự ký thay khách hàng; closure docs-only, baseline HEAD `87fb8bf1` branch `docs/sprint-19-closure` |
