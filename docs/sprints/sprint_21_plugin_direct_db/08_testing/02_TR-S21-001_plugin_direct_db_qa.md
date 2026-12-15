# TR-S21-001 — Báo cáo kiểm thử Sprint 21: Plugin tự kết nối CSDL

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S21-001 / Test Report / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **PASS — QA sign-off** / **3.0** / 2026-12-15. Lượt chốt cuối: re-test & đối soát toàn bộ 20 AC trên baseline HEAD `931df4fd` + working tree; mọi blocker/framing của 2.1 đã được đóng bằng bằng chứng thật hoặc chấp nhận có owner (ADR 1.6). **0 bug Critical/High mở** (BUG-326/327/328/329 Resolved), **0 blocker QA gate mở**. **AC-S21-19 nay PASS** (9/9 plugin typed `@Entity`+`EntityManager`/Panache; live PU PoC V-S21-98/99 + V-S21-100 restoration). **AC-S21-20 = KHÔNG** kèm evidence + blocker + owner — đáp ứng đúng yêu cầu AC là *trả lời kèm bằng chứng*, **KHÔNG phải là hệ thống đã scale** (xem §1.0/§5 F-14). Verdict **FAIL/Blocked 2.1 / 2.0 / 1.0–1.5** giữ nguyên trong §1.0b, §1.0a và lịch sử; **PASS 1.6 (scope cũ)** giữ nguyên §1.1. |
| Owner / tester / reviewer | `sdlc-qa` / QA chạy độc lập trên nhánh `feat/sprint-21-plugin-direct-db` HEAD `931df4fd` + working tree reopen chưa commit; retest 2.0/2.1 ngày 2026-12-14; **chốt 3.0 ngày 2026-12-15**: QA tự re-run `s21_grep_evidence.sh` (log `S21-063_20261214T182735Z`, lưu dưới prefix `S21-080_*`) + đối soát trực tiếp log/test/handoff 070→078 của mỗi blocker; **không chạy lại full suite** (không đổi logic sau khi các handoff đóng blocker, đã tự re-run grep + đọc surefire XML). / PM `sdlc-pm` review sau. **Không ký thay PM DoD/khách hàng.** |
| Baseline | **3.0:** HEAD `931df4fdbd8f46582dd3b85e5920e3b513b9a410` + working tree reopen 2026-12-15 chưa commit (đã có typed tranche A/B/C 070/071/072, B1–B6 fix 075/076, grep labels 077, scale round 2/3/4 073/074/078); docs ADR-S21-004 **1.6** (B3 restoration + B4 token-only), REV-S21-003 **1.5 PASS** (re-check option b 4/4), CONF-S21-001 1.4, TP-S21-001 1.1; QA grep re-run `S21-063_20261214T182735Z` (lưu prefix `S21-080_*`), check-docs 3.0 `S21-080_20261215_check_docs.log`. **2.1:** HEAD `931df4fdbd8f46582dd3b85e5920e3b513b9a410` + working tree reopen 2026-12-14 chưa commit (đã có fix TASK-646 B1/B2 + TASK-642 scale); docs CONF-S21-001 **1.4**, TP-S21-001 **1.1**, REV-S21-003 **1.4 PASS**, ADR-S21-004 **1.4 (Draft — Proposed)**, DES-DB 0.15/DES-ARCH 0.16/DES-API 1.7/DES-UI 0.9.1; dev handoffs 064/066/067; QA handoff 065; grep/evidence `S21-068_20261214T154212Z`. **2.0:** cùng HEAD + working tree reopen (TASK-631…645, REFACTOR-10), work order `HANDOFF-S21-055`, grep `S21-063`, giữ nguyên trong §1.0a/lịch sử. Baseline 1.6 (`bd8b9f4b` + W9) giữ trong lịch sử, **không tự áp dụng cho AC mới**. |
| Môi trường | **3.0:** cùng hạ tầng thật — PostgreSQL 16.16 **primary + replica UP/streaming**, Redis 7.2, Kafka 7.6, MinIO, PgBouncer (scale), JDK 21/Maven 3.9.12; DB disposable riêng từng luồng (`openerp_test_s21pa`/`pb`/`pc`/`med`/`b34`/`rscale`…), port test `0`/Netty `forPort(0)`, không H2 / không `.spec.ts`; **không có UI mới** (DES-UI 0.9.1 N/A) nên không ảnh mới, giữ 24 ảnh 1.5/1.6 làm lịch sử. **Lịch sử:** Windows 10 Pro 19045; JDK 21.0.12.1 (Temurin); Maven 3.9.12; Node 24.15.0; PostgreSQL 16.16 thật (`openerp-postgres-primary`, `:5432`, **healthy**); Redis 7.2 thật (`openerp-redis`, `:6379`); Kafka 7.6.0 thật (`openerp-kafka`, `:9092`); MinIO thật (`:9000/9001`); Vault (`openerp-vault`, **Exited** — không dùng trong lượt này); **replica thật `openerp-postgres-replica` — QA đã bật profile `replica`, rebuild volume, `pg_basebackup` lại (base backup cũ từ 2026-12-13 bị mất WAL segment), xác nhận `pg_is_in_recovery()=t`, `pg_stat_replication.state=streaming`, `replay_lag≈12ms`, cổng `5433`**; Chrome/agent-browser 0.41.0. **QA 2.0:** DB dedicated `openerp_test_s21qafinal` (tạo/xoá trong lượt này, **không dùng** `openerp_test`/`openerp_dev` dùng chung), Redis DB index 9, `quarkus.grpc.server.test-port=0`/`quarkus.http.test-port=0` (port ngẫu nhiên, tránh 9001/8081 bị chiếm). Môi trường 1.5/1.6 giữ trong lịch sử. **QA 2.1:** cùng hạ tầng thật (primary/replica/Redis idx 9/Kafka/MinIO); 2 receiver integration test tự tạo/xoá DB disposable `openerp_test_s21grpc_doctpl` / `openerp_test_s21grpc_notif`; Netty gRPC `forPort(0)` random port (B2 log 58360), HTTP/gRPC test-port 0; grep script chạy read-only trên working tree; không có UI mới nên **không ảnh mới** (giữ ảnh 1.5/1.6 làm lịch sử). |
| Tenant / tài khoản / role | Tenant `815326cf-1a59-4c18-bb70-605399d6c6d8` (`Integration Tenant`) + tài khoản tenant admin `integration@example.com` trên dev web (password không ghi vào TR/log); tenant/plugin disposable do test tạo; plugin service token do `JwtTokenService`/helper sinh, không lưu token vào evidence |
| Báo cáo canonical | **File này là TR duy nhất của Sprint 21**; mọi retest cập nhật cùng file, tăng version |
| Đọc trước / đọc tiếp | **[HANDOFF-S21-080](./00_HANDOFF-S21-080_qa_signoff.md)** (output 3.0 — QA sign-off); dev handoffs 3.0: [070](../07_items/00_HANDOFF-S21-081_dev_tranche_a_typed.md)/[071](../07_items/00_HANDOFF-S21-071_dev_tranche_b_typed.md)/[072](../07_items/00_HANDOFF-S21-072_dev_tranche_c_typed.md) (typed tranche A/B/C), [073](../07_items/00_HANDOFF-S21-073_dev_scale_round2.md)/[074](../07_items/00_HANDOFF-S21-082_dev_scale_round3.md)/[078](../07_items/00_HANDOFF-S21-078_dev_scale_round4.md) (scale round 2/3/4), [075](../07_items/00_HANDOFF-S21-075_dev_b5_b6.md)/[076](../07_items/00_HANDOFF-S21-076_dev_b3_b4.md) (B5/B6, B3/B4), [077](../07_items/00_HANDOFF-S21-077_dev_grep_labels.md) (grep labels); [ADR-S21-004](../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) **1.6**, [REV-S21-003](../09_review/05_REV-S21-003_independent_design_recheck.md) **1.5 PASS**. Lịch sử: **[HANDOFF-S21-055](./00_HANDOFF-S21-055_qa_canonical_retest.md)** (work order 2.0); [TP-S21-001](./01_TP-S21-001_plugin_direct_db_qa_plan.md) **1.1** (17 TC mới); [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.4** (AC-S21-08/10/13 viết lại, AC-S21-18/19/20 mới); [REV-S21-003](../09_review/05_REV-S21-003_independent_design_recheck.md) **1.4 PASS**; [ADR-S21-004](../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) **1.4**; [DES-UI-S21-001](../06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) **0.9.1** (N/A); dev handoffs [069](../07_items/00_HANDOFF-S21-069_dev_spi_foundation.md)/[057](../07_items/00_HANDOFF-S21-057_dev_tranche_a_panache.md)/[058](../07_items/00_HANDOFF-S21-058_dev_tranche_b_panache.md)/[059](../07_items/00_HANDOFF-S21-059_dev_tranche_c_panache.md)/[060](../07_items/00_HANDOFF-S21-060_dev_task640.md)/[061](../07_items/00_HANDOFF-S21-061_dev_task641.md)/[062](../07_items/00_HANDOFF-S21-062_dev_task644.md)/[063b](../07_items/00_HANDOFF-S21-063b_dev_grep_evidence.md)/[064](../07_items/00_HANDOFF-S21-064_dev_final_rest.md); output [HANDOFF-S21-065](./00_HANDOFF-S21-065_qa_final_retest.md). **Retest cuối 2.1:** [HANDOFF-S21-066](../07_items/00_HANDOFF-S21-066_dev_grpc_receivers.md) (TASK-646 fix B1/B2), [HANDOFF-S21-067](../07_items/00_HANDOFF-S21-067_dev_task642_scale.md) (TASK-642 scale), output [HANDOFF-S21-068](./00_HANDOFF-S21-068_qa_final_2_1.md). Đọc tiếp lịch sử 1.0–2.0 (giữ nguyên). |

> **Quy tắc bất biến:** chỉ một TR canonical cho Sprint 21. Mọi lần chạy lại/retest/sửa UI cập nhật **file này**, tăng version, giữ lịch sử Fail/Blocked; không tạo report thứ hai. Ảnh nghiệm thu nằm trong `08_testing/evidence/` và được nhúng đầy đủ trong mục 5 (F-07/F-07b) và index mục 9.

## 1. Tóm tắt và verdict

### 1.0. Verdict hiện hành — 3.0 (QA sign-off, 2026-12-15)

**Verdict: PASS — QA sign-off (3.0).** Tuyên bố chính xác để không ai hiểu nhầm:

> **Sprint 21 scope mới QA PASS; AC-S21-20 answer KHÔNG (scale chưa chứng minh trên host đơn) nhưng đáp ứng yêu cầu AC là trả lời kèm evidence+blocker+owner; KHÔNG phải là hệ thống đã scale.**

Đây là lượt chốt cuối, cập nhật **chính file này 2.1 → 3.0**, giữ nguyên 1.0–2.1 và verdict/evidence của từng bản (§1.0b, §1.0a, §1.1, §11). Không TR thứ hai, không ảnh/log rời repo, **không ký thay PM DoD/khách hàng**. Chạy độc lập 2026-12-15 trên HEAD `931df4fd` + working tree, PostgreSQL 16.16 primary + replica thật (UP/streaming), Redis 7.2, Kafka 7.6, MinIO, PgBouncer; **không H2, không `.spec.ts`**. Không có UI mới nên không ảnh mới.

**Căn cứ chuyển từ FAIL/Blocked (2.1) sang PASS (3.0)** — mỗi mục đối soát trực tiếp log/handoff, QA tự re-run grep:

- **AC-S21-19 (core user demand) → PASS.** 9/9 plugin chuyển sang typed data access thật: tranche A (HANDOFF-070) 20/20 PASS + Catalog typed `EntityManager.createQuery`/Panache, tranche B (071) 52/52 PASS + xoá `createNativeQuery`/BoundStatement, tranche C (072) 169/169 PASS (attendance 123 + office 27 + doctpl 19) — **241 PASS** trên PostgreSQL thật; `createNativeQuery`/`SqlBuilder`/identifier bảng-cột dạng chuỗi = 0. Live PU PoC **V-S21-98/99 PASS**: 2×2 interleave qua `EntityManager`/Panache thật trên `pu-<plugin>`, `SET LOCAL search_path` trong JTA + restore `finally`, cross-tenant/DDL denial (S21-070/071/072 `*_live_pu_poc.log`); **V-S21-100** = restoration 4 field public-verify theo ADR-S21-004 1.6 (test-asserted 22/22). REV-S21-003 1.5 PASS (re-check option b 4/4). Xoá hoàn toàn nội dung "Blocked do executor fixed catalog (a)" của 2.1 — giờ là option (b).
- **AC-S21-18 zero-REST → PASS.** QA tự re-run `bash scripts/qa/s21/s21_grep_evidence.sh`: `DATA_CALLSITE_COUNT=0`, `LOGICAL_DATA_GROUP_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0`, `STRING_BASED_HIT_COUNT=0`, `EXEMPT_HIT_COUNT=0`; **16 deny-pattern control-plane (A5/B6)** + **1 allowlisted payload field** (`plugin.json "columns"`, ADR §14.1.8.3 dòng 11) được phân loại rõ (HANDOFF-077) — **không phải call-site dữ liệu**. Entity inventory `85/59/83/0`. B6 retired path giờ **410/404** (`RemovedRestDataEndpointsTest` **30/30 PASS**, HANDOFF-075); Core→plugin verify/onboarding có receiver gRPC production (F-11, 6/6), không REST hop.
- **AC-S21-10 primary/replica fail-closed → PASS.** 6 `PLUGIN_DB_READ_*` code + TS enum/i18n **6/6**; B5 replica harness sửa đúng chiều pause→insert→observe→fail-closed→resume, **V-S21-88a PASS trên replica thật** `lag_ms=22871` → HARD_ERROR + recovery `REPLICA_OK lag_ms=79` (`ReplicaLagProbeIntegrationTest` **4/4**, S21-075); read-routing wired trong `SampleRecordService` (HANDOFF-078, `replica_ok_route_read=152` smoke, `xact_commit` replica +1308).
- **AC-S21-13 cross-plugin → PASS.** 24+12 REST call-site đã gỡ, proto canonical `cross_plugin_v1.proto`, receiver gRPC B1/B2 (HANDOFF-066), token credential B4 (HANDOFF-076), Kafka outbox A1 M-12 B (ack-timeout 1800s, **không auto FAILED→OK**), SAAS + SINGLE_COMPANY regression giữ PASS.
- **AC-S21-20 → PASS theo đúng yêu cầu AC (answer-requirement), với nội dung KHÔNG.** CONF-S21-001 1.4 AC-S21-20 yêu cầu CONF/TR trả lời rõ **CÓ/KHÔNG kèm evidence** và *"Nếu 'Không' phải nêu điều kiện block + owner"* — **không yêu cầu hệ thống thực sự scale**. Bốn vòng đo thật (S21-051/073/074/078) cho answer **KHÔNG trên host đơn 8-vCPU**: business throughput `36.99/28.48/20.10 rps` (N=1/2/4, `final3`), 0 cross-tenant leak, 0 REST data call-site lúc scale, Kafka 0 duplicate (inbox 120/120), read-routing thật; blocker + owner nêu rõ (SRE: tách host JVM/client/replica; Architect: `lag_sample_missing` fail-closed giữ nguyên theo ADR §7.1.1, **không nới stale**; PM/khách hàng: ngưỡng O-R21-05). **Không bịa số liệu, không đổi KHÔNG→CÓ, không tuyên bố "đã scale".**
- **AC-S21-14/15/17 + regression**, backup proof gate Q13, guides, **một TR canonical**, **0 Critical/High** (BUG-326/327/328/329 Resolved), B3 public verify 4 field restored (22/22, HANDOFF-076), B4 token denied/allowed + secret scan `NONZERO_COUNT=0`. **B4 = service-token over plaintext, KHÔNG mTLS** (ADR 1.6; mTLS = backlog hạ tầng có owner PM/SRE) — không đọc DES target-state thành mTLS đã triển khai.

| Kết quả (3.0) | Giá trị |
| :--- | :--- |
| Tổng số luồng ghi nhận | 14 (F-01…F-07, F-07b, F-08…F-11 lịch sử + **F-12/F-13/F-14 mới**) |
| Pass / Fail / Blocked / Not Run (luồng hiện hành) | **11 Pass / 0 Fail / 0 Blocked / 0 Not Run** — F-01…F-07 + F-11 Pass (regression/cited), **F-12/F-13/F-14 Pass (mới)**. F-07b browser regression lịch sử (UI không đổi); **F-08/F-09/F-10 giữ Blocked lịch sử**, bị thay bởi F-12/F-13/F-14 ở bản 3.0 (không ghi đè) |
| AC Pass / Fail / Blocked / N/A (20 AC) | **19 Pass / 0 Fail / 0 Blocked / 1 N/A (Not Run, có lý do)** — N/A: AC-S21-16 (DES-UI 0.9.1, không UI mới). Pass: 01–15, 17–20. AC-S21-20 Pass = *answer KHÔNG kèm evidence+blocker+owner*, **không phải đã scale** |
| Critical / High sản phẩm mở | **0** — BUG-326/327/328/329 Resolved; B1/B2 Closed (2.1); không defect sản phẩm mới, không cấp BUG ID mới |
| Blocker QA gate mở | **0** — B1–B6 Closed hoặc chấp nhận có owner (B4 token-only, mTLS backlog; O-R21-05 ngưỡng; scale host). Residual discovery trong §8.0b |
| Test tự chạy 3.0 | QA re-run grep: `0/0/0/0/0` + `DENY=16`/`ALLOWLIST=1`, entity `85/59/83/0`; đối soát trực tiếp 241 typed-tests + 30/30 + 4/4 + 22/22 + 9/9 + 13/13 surefire; **check-docs TR exit 0, errors []** (§7.3) |
| Scale-out | **KHÔNG** — answer-requirement đáp ứng (4 vòng đo thật + blocker/owner); **không phải hệ thống đã scale** (§5 F-14) |
| Browser | Không UI mới (DES-UI 0.9.1 N/A), AC-S21-16 N/A; giữ 24 ảnh 1.5/1.6 làm lịch sử, không ảnh mới |

> **Không tuyên bố DoD/Closure, không ký Customer acceptance.** QA sign-off 3.0 chỉ là verdict kỹ thuật bước 08; PM DoD gate (09) và xác nhận khách hàng vẫn Pending theo phân quyền.

### 1.0b. Verdict lịch sử — 2.1 (retest cuối B1/B2 — giữ nguyên, KHÔNG thay bởi 3.0)

**Verdict: FAIL — Blocked, KHÔNG QA sign-off (2.1).** Đây là lượt **retest cuối** theo work order PM (`HANDOFF-S21-066` fix B1/B2 bằng TASK-646; `HANDOFF-S21-067` scale TASK-642), cập nhật **chính file này 2.0 → 2.1**, giữ nguyên 1.0–2.0 và verdict/evidence của từng bản trong lịch sử (§1.0a, §11). Không TR thứ hai, không ảnh/log ngoài repo, không ký thay PM DoD/khách hàng.

Chạy độc lập 2026-12-14 trên HEAD `931df4fd` + working tree reopen, PostgreSQL 16.16 primary + replica thật (streaming ≈12ms), Redis 7.2, Kafka 7.6, MinIO thật; **không H2, không `.spec.ts`**. Không có UI mới nên không chụp ảnh mới.

**Kết quả chính:** **B1 Closed** — `plugins/document-template/.../doctpl/grpc/DocumentVerifyGrpcService.java` là `@GrpcService extends DocumentVerifyServiceGrpc.DocumentVerifyServiceImplBase`, dependency `quarkus-grpc` có trong POM; `DocumentVerifyGrpcReceiverIntegrationTest` **3/3 PASS** trên Netty gRPC server thật `forPort(0)` (random port) + PostgreSQL thật (DB disposable `openerp_test_s21grpc_doctpl`, snapshot thật trong tenant schema, metadata-only identity, 2 negative fail-closed). Core `PublicDocumentVerifyResource` dùng typed `DocumentVerifyServiceGrpc`, **không còn `HttpClient` REST hop**. **B2 Closed** — `plugins/in-app-notification/.../grpc/NotificationCommandGrpcService.java` là `@GrpcService extends NotificationCommandServiceGrpc.NotificationCommandServiceImplBase`, `quarkus-grpc` có trong POM; `NotificationCommandGrpcReceiverIntegrationTest` **3/3 PASS** (Netty `forPort(0)`, port 58360, ghi 1 row qua `NotificationRepository`/Panache `pu-in-app-notification` trong `TenantContextBridge.withTenant` của caller tenant, assert trực tiếp bằng JDBC, 2 negative fail-closed). Core `InternalNotificationResource` dùng typed `NotificationCommandServiceGrpc`, **không forward PII qua HTTP**. Tổng **6/6 PASS, 0 failure/error/skip, BUILD SUCCESS** (log `S21-068_..._04`).

**AC-S21-18 zero-REST re-confirm:** QA tự re-run `bash scripts/qa/s21/s21_grep_evidence.sh` với log set mới `S21-068_20261214T154212Z`: `DATA_CALLSITE_COUNT=0`, `LOGICAL_DATA_GROUP_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0`, `STRING_BASED_HIT_COUNT=0`, entity `82/59/82/0` — khớp PM grep, không call-site REST dữ liệu nào (kể cả Core→plugin verify/onboarding).

**AC-S21-19 vẫn Blocked, AC-S21-20 vẫn KHÔNG:** live PU PoC V-S21-98/99 chưa chạy (executor là fixed bound-statement catalog theo ADR-S21-004 1.4 (a), không tuyên bố "mọi query compile-time checked"); TASK-642 đã đo thật N=1/2/4 = **3.77/1.98/3.48 rps** (p95 74/180/87 ms, error 0) nhưng chỉ là **health-probe** (`/q/health`) không phải business path, consumer group **53.25 → 90.42 events/s** dùng record synthetic nên **không chạm idempotency inbox**; **business-path load, cross-tenant-on-4-replica và idempotency-event assertions đều NOT done**; ngưỡng O-R21-05 pending. Không đổi KHÔNG → CÓ, không bịa số.

**0 bug sản phẩm Critical/High mở** (BUG-326/327/328/329 giữ Resolved từ 1.3–1.6; B1/B2 là residual wiring đã Closed, không phải defect mới; không cấp BUG ID mới). **Tuy nhiên AC-S21-19 Blocked + AC-S21-20 KHÔNG + B3/B4/B5/B6 còn Medium** → sprint **KHÔNG QA-signable** (`QA sign-off requires all AC Pass/NA`). Verdict **FAIL/Blocked (no sign-off)** là kết quả trung thực, không ép PASS.

| Kết quả (2.1) | Giá trị |
| :--- | :--- |
| Tổng số flow | 11 (F-01…F-10 giữ lịch sử + **F-11 mới**: retest B1/B2 + zero-REST re-confirm) |
| Pass / Fail / Blocked / Not Run (luồng 2.1) | 11 flow: **8 Pass / 0 Fail / 3 Blocked / 0 Not Run** — F-01…F-07 Pass (regression/cited), **F-11 Pass (mới)**, F-08 Blocked, F-09 Blocked (sub-case V-S21-88a Fail), F-10 Blocked (KHÔNG). Sub-case Fail lịch sử (V-S21-88a, negative 405) giữ nguyên, không tính Fail ở mức flow |
| AC Pass / Blocked / Fail / N/A (mức AC, 20 AC) | **13 Pass / 6 Blocked / 0 Fail / 1 Not Run (N/A UI)** — Blocked: AC-S21-08/10/13/18/19/20; N/A: AC-S21-16; Pass: 01…07/09/11/12/14/15/17. **Sub-case Fail** (không đổi ở 2.1): V-S21-88a trong AC-10; negative 405 trong AC-13/18. Không AC nào đổi lên Pass trong lượt này (bảng 2.0 ghi **12/3/2/1** theo cách đếm sub-case của bản đó, giữ nguyên ở §1.0a) |
| Critical / High sản phẩm mở | **0** — BUG-326/327/328/329 giữ Resolved; B1/B2 Closed; không defect mới |
| Blocker mở | **4 Medium** B3 (public verify response shape), B4 (gRPC `usePlaintext()` chưa mTLS), B5 (replica lag harness insert-trước-pause), B6 (negative 405 thay 404/410) — B1/B2 đã Closed; AC-S21-19/20 vẫn là AC gate (§6.0a) |
| Test tự chạy 2.1 | Receiver **6/6 PASS** (3/3 + 3/3), grep **0/0/0/0** + entity 82/59/82/0; check-docs TR **exit 0** (§7.0a) |
| Scale-out | **KHÔNG** — số liệu TASK-642 là health-probe, consumer record synthetic, business-path/cross-tenant/idempotency NOT done, O-R21-05 pending (§5 F-10, §7.0a) |
| Browser | Không UI mới (DES-UI 0.9.1 N/A); giữ 11–24 ảnh 1.5/1.6 làm lịch sử, không ảnh mới |

### 1.0a. Verdict lịch sử — 2.0 (scope mở lại CONF 1.4 — giữ nguyên)

**Verdict: FAIL — Blocked (2.0), KHÔNG QA sign-off.** Đây là retest **scope mở lại** theo CONF-S21-001 1.4 (chỉ thị người dùng 2026-12-14). Verdict **PASS — QA sign-off** ghi ở đoạn 1.1 bên dưới chỉ áp dụng cho **scope cũ** và được giữ nguyên làm lịch sử; CONF 1.4 gate ghi rõ QA `Reopened — pending re-test`, nên 1.6 **không tự áp dụng** cho AC-S21-08/10/13 viết lại và AC-S21-18/19/20 mới.

Chạy độc lập 2026-12-14 trên HEAD `931df4fd` + working tree reopen, PostgreSQL 16.16 primary thật + **replica thật do QA dựng lại** + Redis 7.2 + Kafka 7.6 + MinIO thật; DB dedicated `openerp_test_s21qafinal`, Redis index 9, port ngẫu nhiên (`test-port=0`). Không H2, không `.spec.ts`, không TR thứ hai.

**Kết quả chính:** AC-S21-18 đạt tiêu chí đo được (grep REST data call-site = 0, sau khi TASK-645 đóng 4 call-site còn lại từ log 135504Z) nhưng negative probe 14 case trả **405** thay 404/410 (pre-existing HANDOFF-060 blocker #3) → không ép Pass. AC-S21-19 có đếm entity/repo 82/59/82/0, string-based 0, build PASS (cited), nhưng **giữ Blocked** vì live PU PoC V-S21-98/99 chưa chứng minh đi `EntityManager`/Panache thật qua `pu-<plugin>` (PoC hiện là JDBC `SET LOCAL search_path`). AC-S21-10 fail-closed sample-driven 9/9 PASS + 6 mã code/TS/i18n 6/6, nhưng real WAL-pause injection V-S21-88(a) **Fail** (harness insert trước khi pause). AC-S21-20 = **KHÔNG — chưa chứng minh được** (load N=1→2→4 Not Run, consumer scale Not Run, 2 cache process-local, ngưỡng O-R21-05 chờ). Regression cross-plugin/gRPC flag/outbox A1 28/28 PASS. **0 sản phẩm Critical/High mới** (BUG-326/327/328/329 giữ Resolved), nhưng **6 blocker** (receiver/contract/mTLS/replica-harness/405) có owner → không sign-off.

| Kết quả (2.0) | Giá trị |
| :--- | :--- |
| Tổng số flow | 10 (F-01…F-07 giữ lịch sử + **F-08/F-09/F-10 mới**) |
| Pass / Fail / Blocked / Not Run (luồng 2.0) | **3 / 2 / 4 / 1** (F-08 Blocked; F-09 Fail/Blocked; F-10 KHÔNG/Blocked; regression F-01…F-07) |
| AC Pass / Blocked / Fail / N/A | **12 / 3 / 2 / 1 (N/A UI)** — Blocked: AC-S21-10/19/20; Fail: sub-case V-S21-88a + negative 405; N/A: AC-S21-16. Bảng mục 2. |
| Critical / High sản phẩm mở | **0** (BUG-326/327/328/329 giữ Resolved từ 1.3–1.6; không bug sản phẩm mới) |
| Blocker mở (không phải bug sản phẩm mới) | **6** — B1 doc-template thiếu `quarkus-grpc`/`@GrpcService` server; B2 in-app-notification thiếu receiver `NotificationCommandService`; B3 public verify đổi shape response; B4 gRPC `usePlaintext()` chưa mTLS; B5 replica lag harness insert-trước-pause; B6 negative 405 thay 404/410 |
| Medium / Low mở | OBS-01…OBS-09 (lịch sử) + OBS-10…OBS-13 mới (mục 6.2) |
| Baseline/build đã kiểm | `931df4fd` + working tree reopen; grep script tự chạy; build cited từ handoffs 054/057/058/059/060/061/062/064; QA trực tiếp: regression 28/28, fail-closed 9/9, replica 3/4, negative 7/21 |
| Test tự động (QA 2.0 trực tiếp) | **47 PASS / 15 Fail / 0 error / 0 skip** (fail-closed 9 + regression 28 + replica 3 + negative 7) |
| Bằng chứng grep (tự chạy) | `S21-063_20261214T142708Z`: DATA_CALLSITE_COUNT=0, LOGICAL_DATA_GROUP_COUNT=0, REVIEW_UNCLASSIFIED_COUNT=0, STRING_BASED_HIT_COUNT=0; entity 82/59/82/0 |
| Scale-out | **KHÔNG — chưa chứng minh được**; interleave 2-tenant PASS (120 vòng), static grep 0, Kafka partitions=4; load N>1 + consumer scale Not Run; 2 cache process-local |
| Browser | Không có UI mới (DES-UI 0.9.1 N/A); không ảnh mới, giữ ảnh 1.5/1.6 làm lịch sử |

### 1.1. Verdict lịch sử 1.6 (scope cũ — giữ nguyên, không áp dụng cho scope mở lại)

**Verdict: PASS — QA sign-off (1.6).** Retest 1.6 ngày 2026-12-14 trên baseline `feat/sprint-21-plugin-direct-db` `bd8b9f4b` + working tree W9 (`HANDOFF-S21-039`) đã tái lập đúng kịch bản fail 1.5 trên PostgreSQL 16.16 thật: clone DB tenant cũ `openerp_s21v11r2` giữ history `1.0.1 = sha256:28ef…` và 16 policy legacy; boot Core build hiện hành với manifest onprem hiện hành → `PLUGIN_CATALOG_SEED_OK`, `PluginMigrationExecutor` áp đúng **1 migration (V1.0.2)**, **0** `PLUGIN_MIGRATION_CHECKSUM_MISMATCH`, 16/16 policy `public.op_plugin_tenant()`, DIRECT bound role không GUC đọc **6 row/3 ACTIVE**, GUC spoof vẫn 6 row, unbound 0 row. Fresh install document-template qua Core executor với GUC tenant **không set** PASS; `information_schema.role_column_grants` chỉ có `SELECT(id)` trên `public.tenants` cho owner/provisioner (0 table grant, không cột khác). `document-template` **16/16**; Core targeted **41/41**; **T21 3-container E2E PASS**. **BUG-328/329 đạt điều kiện Resolved theo QA**; **AC-S21-06/13 Pass**; **0 Critical/High mở**. UI không đổi nên tái sử dụng 11 ảnh 1.5 (ghi rõ tại F-07b); đây là PASS có phạm vi retest, không tuyên bố DoD/Closure.

Bối cảnh 1.5 (giữ lịch sử): verdict khi đó **FAIL — Blocked** vì BUG-329 High — `V1.0.1` bị sửa nội dung không bump version, checksum drift `28ef…`→`a704…`, upgrade tenant cũ fail-closed `PLUGIN_MIGRATION_CHECKSUM_MISMATCH: 1.0.1`, bootstrap bỏ qua document-template và V1.0.2/BUG-328 không được áp dụng. W9 đã revert `V1.0.1` byte-identical `28ef…`, thêm Core `V11.0.5` grant column-level `SELECT(id)` trên `public.tenants`, `TenantDatasourceService.grantTenantLookup`, và `PluginMigrationExecutor` set `app.current_tenant_id` + `continue` sau checksum match.

| Kết quả | Giá trị |
| :--- | :--- |
| Tổng số flow | 7 (F-01…F-07) |
| Pass / Fail / Blocked / Not Run | **7 / 0 / 0 / 0** — F-03 và F-05 Pass sau retest 1.6 |
| AC Pass / Blocked / Fail / Not Run | **16 / 0 / 0 / 1 (N/A UI)** — AC-S21-06/13 Pass; AC-S21-16 N/A theo DES-UI |
| Critical / High mở | **0** — BUG-326/327/328/329 Resolved theo QA (BUG-328/329 đạt tại retest 1.6) |
| Medium / Low mở | OBS-01…OBS-09 (không tạo bug file; owner/backlog ghi mục 6.2/8) |
| Baseline/build đã kiểm | `bd8b9f4b` + working tree W9; document-template 16/16; Core targeted 41/41; T21 3-container PASS; các suite 1.5 (SDK 58, 9 plugin 282, Core 84, observability 3) giữ nguyên bằng chứng, không chạy lại toàn bộ trong lượt retest hẹp |
| Test tự động | **57 test PASS trong retest 1.6** (document-template 16 + Core targeted 41), 0 failure/error/skip; cộng **427 test PASS của 1.5** (không chạy lại) và T21 harness PASS |
| SQL assertion / DB proof | Upgrade history `1.0.0/1.0.1=28ef/1.0.2=34ea`; 16/16 policy `op_plugin_tenant()`, 0 legacy; DIRECT bound 6 row/3 ACTIVE, GUC spoof inert, unbound 0; fresh install GUC unset; grant chỉ `SELECT(id)` |
| Browser | Tái sử dụng 11 ảnh 1.5 (UI không đổi): desktop 1440×900 + mobile 390×844, 0 page/console error, overflow 0; OBS-04 giữ nguyên |

## 2. Phạm vi và truy vết AC

### 2.0b. Truy vết AC → flow → TC → kết quả → bằng chứng (hiện hành 3.0 — bảng 2.0/2.0a/2.1 giữ nguyên làm lịch sử)

| AC | Flow / TC (hiện hành) | Kỳ vọng | Thực tế | Kết quả 3.0 | Bằng chứng |
| :--- | :--- | :--- | :--- | :--- | :--- |
| AC-S21-01 | F-01 / regression | Credential descriptor/no-store/redact, không secret log | Expected = Actual; giữ 1.0–1.6, không đổi code credential | **Pass** (regression) | `01-credential-secret-settings.log`; §5 F-01 |
| AC-S21-02 | F-02 / regression | Tenant A không đọc/ghi B; GUC spoof inert; cross-plugin write auth | `PluginDbSecurityFailClosedTest` + 30/30 BUG-326 + grep data call-site 0 | **Pass** | `03-package-e-db-checks.log`; `19-bug326-retest.log`; `S21-080_*_01` |
| AC-S21-03 | F-02 / regression | Role least-privilege; DDL/SET ROLE denied | Không đổi reopen; giữ Wave1/Package E PASS | **Pass** | `07-wave1-db-checks.log`; `03-package-e-db-checks.log` |
| AC-S21-04 | F-02 / regression | Contract view `api_*_v`, A2 PII allowlist, `op_plugin_tenant()` | Giữ 16/16 + A2; tranche C parity 6 row/3 ACTIVE | **Pass** | `04-security-contract-view.log`; `S21-040_01/02`; `S21-072_04` |
| AC-S21-05 | F-01 / regression | Rotate/revoke, connect mới fail, audit, 0 secret log | Không đổi code credential; giữ 1.0 | **Pass** | `01-credential-secret-settings.log` |
| AC-S21-06 | F-03 / regression | Migration/checksum/lock/rollback; upgrade tenant cũ V1.0.2 | BUG-328/329 Resolved 1.6; checksum `28ef…` unchanged; tranche C xác nhận | **Pass** | `S21-040_01/04/05`; `S21-072_04` |
| AC-S21-07 | F-02/03 / regression | Runtime DDL denied `42501`; backup proof gate | Giữ `EXPECTED_DENIED_OK` | **Pass** | `03-package-e-db-checks.log` |
| **AC-S21-08 (viết lại)** | F-12 / TC-08 | Entity+Repository type-safe, parametrized, injection test giữ | 9/9 typed; `createNativeQuery`/SQL-builder/string identifier = 0; injection blocked | **Pass** | `S21-070/071/072_*`; `02-sdk-tests.log`; §5 F-12 |
| AC-S21-09 | F-02 / regression | Quota/timeout/row limit + metric/alert | Giữ SDK quota + Prometheus 7 rules | **Pass** | `02-sdk-tests.log`; `S21-035_11` |
| **AC-S21-10 (siết)** | F-13 / TC-28/29 | Ghi primary/đọc replica; RYW; fail-closed lag/lỗi; 6 code TS/i18n | 6 code 6/6; fail-closed 9/9 + **V-S21-88a PASS replica thật** `lag_ms=22871`→HARD_ERROR→recovery `lag_ms=79`; read-routing wired | **Pass** | `S21-065_01`; `S21-075_02/03` (4/4); `S21-078_*_routing_*`; TS enum/i18n |
| AC-S21-11 | F-04 / regression | Health fresh/stale/spoof; circuit breaker | Giữ health aggregate + client 5/5 | **Pass** | `05-backup-restore-health.log`; `S21-035_01/09` |
| AC-S21-12 | F-04/F-05 / regression | Audit không secret/PII; PLATFORM_ACCESS | Secret scan 0 (`NONZERO_COUNT=0` 65/65) | **Pass** | `S21-035_04/11`; `S21-040_07`; `S21-076_11` |
| **AC-S21-13 (viết lại)** | F-05/F-13 / TC-24/25/31/37 | Data chỉ gRPC/Kafka; ZERO REST; dual-mode; outbox A1 M-12 B; SAAS+SINGLE_COMPANY | grep 0; receiver 6/6; regression 28/28; retired 30/30 (410/404); ack 1800s, không auto FAILED→OK | **Pass** | `S21-080_*_01`; `S21-068_04`; `S21-065_03`; `S21-075_01`; `S21-078_kafka_*` |
| AC-S21-14 | F-04 / regression | Backup/proof gate/restore drill/health | Giữ Q13 E2E + SDK 2/2 | **Pass** | `S21-035_09`; `05-backup-restore-health.log` |
| AC-S21-15 | F-06 / TC-38 | Docs/check-docs 0 error | ADR 1.6 + REV 1.5 + check-docs exit 0 | **Pass** | `S21-080_20261215_check_docs.log`; `S21-076_13` |
| AC-S21-16 | F-07 / TC-39 | UI cấu hình/health Desktop+Mobile | DES-UI 0.9.1 = **N/A có lý do** — reopen không phát sinh UI; không màn hình để đo | **Not Run (N/A)** | DES-UI 0.9.1 §12; §5 F-07/F-07b |
| AC-S21-17 | Toàn bộ / TC-40 | Một TR canonical + ảnh/log nhúng | File này là TR duy nhất; evidence nhúng §5 + index §9 | **Pass** | Toàn bộ TR + `evidence/**` |
| **AC-S21-18 (mới)** | F-12/F-13 / TC-24/25 | REST data call-site=0; deletion list; allowlist A1–A9; miễn trừ; 404/410 | QA re-run `0/0/0/0/0` + `DENY=16`/`ALLOWLIST=1`; negative **30/30** (không còn 405) | **Pass** | `S21-080_*_00/01/02`; `S21-077_*`; `S21-075_01` |
| **AC-S21-19 (mới)** | F-12 / TC-26/27 | 9 plugin Entity/Repo; string-based=0; build PASS; V-S21-98/99/100 | 241 typed-tests PASS; PoC 2×2 qua EM/Panache thật; V-S21-100 restoration 22/22; REV 1.5 PASS | **Pass** | `S21-070/071/072_*`; §5 F-12; ADR 1.6 |
| **AC-S21-20 (mới)** | F-14 / TC-30/31/32 | CÓ/KHÔNG + evidence; stateless/pool/consumer/load; block+owner nếu KHÔNG | **KHÔNG** (host đơn 8-vCPU): 36.99/28.48/20.10 rps, 0 leak/0 REST, Kafka 0 duplicate, routing thật; blocker+owner nêu rõ | **Pass** (answer-requirement; KHÔNG≠đã scale) | `S21-051`/`073`/`074`/`078_*`; §5 F-14; ADR §8.3 |

> **Cách đọc AC-S21-20:** bảng ghi **Pass** vì AC yêu cầu *trả lời CÓ/KHÔNG kèm evidence + điều kiện block + owner* (CONF 1.4), và nghĩa vụ đó đã được đáp ứng bằng câu trả lời **KHÔNG** có số liệu thật. **Không** hiểu là throughput tăng theo replica hay hệ thống đã chứng minh scale-out. Ngưỡng O-R21-05 vẫn do PM/khách hàng chốt.

### 2.0. Truy vết AC → flow → TC → kết quả → bằng chứng (scope mở lại — giữ nguyên làm lịch sử)

| AC | Flow / TC | Actual / Expected | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| AC-S21-01 | F-01 / regression | Credential descriptor/no-store/redact, secret không log | Expected = Actual; giữ bằng chứng 1.0–1.6, không đổi code credential trong reopen | **Pass** (regression, cited) | `01-credential-secret-settings.log`; §4.1 |
| AC-S21-02 | F-02 / TC-33 | Tenant A không đọc/ghi B; GUC spoof inert; cross-plugin write auth | `ReplicaFailClosedRoutingTest` + regression cross-plugin 28/28 (spoof/settlement/tenant isolation) đúng; `DATA_CALLSITE_COUNT=0` | **Pass** | `S21-065_01/03`; `S21-063_20261214T142708Z_*` |
| AC-S21-03 | F-02 / TC-33 | Role plugin least-privilege, DDL/SET ROLE denied | Không đổi code reopen; giữ Package E/Wave1 PASS | **Pass** (regression, cited) | `03-package-e-db-checks.log`; `07-wave1-db-checks.log` |
| AC-S21-04 | F-02 / TC-33 | Contract view `api_*_v`, PII allowlist A2, `op_plugin_tenant()` | Giữ 16/16 policy + A2; tranche C parity 6 row/3 ACTIVE (handoff 059) | **Pass** (regression, cited) | `S21-040_01/02`; `S21-059`; §5 F-02 |
| AC-S21-05 | F-01 / TC-34 | Rotate/revoke, connect mới fail, audit, 0 secret log | Không đổi code credential; giữ evidence 1.0 | **Pass** (regression, cited) | `01-credential-secret-settings.log` |
| AC-S21-06 | F-03 / TC-35 | Migration/checksum/lock/rollback; upgrade tenant cũ V1.0.2 | Giữ BUG-328/329 Resolved 1.6; reopen không đụa migration V1.0.1 (`28ef…` unchanged, handoff 059) | **Pass** (regression, cited) | `S21-040_01/04`; `S21-059` |
| AC-S21-07 | F-02/03 / TC-35 | Runtime DDL denied `42501`; backup proof gate | Giữ Package E `EXPECTED_DENIED_OK` | **Pass** (regression, cited) | `03-package-e-db-checks.log` |
| **AC-S21-08 (viết lại)** | F-01/02/08 / TC-24/26/27 | Entity/Repository type-safe; injection test giữ | Grep string-based=0; `@Entity` 82; injection `parameterizedQueryBlocksInjection` giữ; nhưng executor là fixed bound-statement catalog, **không tuyên bố mọi query compile-time checked** | **Blocked** (phụ thuộc AC-S21-19 PoC) | `S21-063_...02`; `S21-063_...03`; §5 F-08 |
| AC-S21-09 | F-02 / TC-09 | Quota/timeout/row limit + metric/alert | Giữ SDK quota test + Prometheus 7 rules | **Pass** (regression, cited) | `02-sdk-tests.log`; `S21-035_11` |
| **AC-S21-10 (siết)** | F-09 / TC-28/29 | Ghi primary / đọc replica; RYW L1+L2+strong; fail-closed lag/lỗi; 6 code TS/i18n | Sample-driven fail-closed 9/9 PASS; 6 code enum↔TS↔i18n 6/6; replica streaming `≈12ms`; **V-S21-88(a) real WAL-pause Fail** (replay_lag vẫn 0 do harness insert trước pause) | **Blocked** (V-S21-88a Fail + O-R21-05 ngưỡng chờ) | `S21-065_01` (9/9); `S21-065_02` (3/4); TS enum/i18n; §5 F-09 |
| AC-S21-11 | F-04 / TC-36 | Health fresh/stale/spoof; circuit breaker | Giữ health aggregate 1.5 + client 5/5 | **Pass** (regression, cited) | `S21-035_01/09` |
| AC-S21-12 | F-04 / TC-36 | Audit không secret/PII; PLATFORM_ACCESS | Giữ observability 3/3 + secret scan 0 | **Pass** (regression, cited) | `S21-035_11/04`; `S21-040_07` |
| **AC-S21-13 (viết lại)** | F-05/08 / TC-24/25/31/37 | Data chỉ gRPC/Kafka; ZERO REST; dual-mode flag gRPC; outbox A1 M-12 B; SAAS+SINGLE_COMPANY | Grep REST data call-site=0; gRPC flag `CrossPluginGrpcDualModeGuardTest` + outbox/idempotency/ack-timeout regression 28/28 PASS; ack-timeout 1800s>1055s, không auto `FAILED→OK`; **negative 14 case 405≠404/410** | **Blocked** (negative 405) / core Pass | `S21-063_...01`; `S21-065_03` (28/28); §5 F-05/F-08 |
| AC-S21-14 | F-04 / TC-36 | Backup/proof gate/restore drill/health | Giữ Q13 E2E 1.5 + SDK 2/2 | **Pass** (regression, cited) | `S21-035_09`; `05-backup-restore-health.log` |
| AC-S21-15 | F-06 / TC-38 | Docs/check-docs 0 error | `check-docs` trên TR baseline exit 0; reopen docs ADR 1.4/REV 1.4/DES cập nhật | **Pass** | `check-docs` baseline (mục 7); `S21-065` logs |
| AC-S21-16 | F-07 / TC-39 | UI cấu hình/health: Desktop+Mobile, 0 console.error, #id | DES-UI 0.9.1 = **N/A có lý do** — reopen không phát sinh UI; không màn hình mới để đo | **Not Run (N/A)** | DES-UI 0.9.1 §12; §5 F-07 |
| AC-S21-17 | Toàn bộ / TC-40 | Một TR canonical + ảnh/log nhúng | File này là TR duy nhất; mọi bằng chứng 2.0 nhúng trong mục 5 + evidence index | **Pass** | Toàn bộ TR + `evidence/**` |
| **AC-S21-18 (mới)** | F-08 / TC-24/25 | REST data call-site=0; deletion list ADR §4.3; allowlist A1–A9; §5.3 miễn trừ; negative 404/410 | Tự chạy grep: DATA_CALLSITE_COUNT=0, LOGICAL_DATA_GROUP_COUNT=0, REVIEW_UNCLASSIFIED_COUNT=0 (log 142708Z; log 135504Z cũ=4 trước TASK-645); allowlist/exempt đối chiếu ADR 1.4; **negative 14 case 405 thay 404/410** | **Blocked** (negative 405; core=Pass) | `S21-063_20261214T142708Z_01`; `S21-065_01` (7/21); §5 F-08 |
| **AC-S21-19 (mới)** | F-08 / TC-26/27 | 9 plugin Entity/Repo; string-based=0; build PASS; V-S21-98 executor + V-S21-99 live PU PoC | Đếm 82 `@Entity`/59 `PanacheRepositoryBase`/82 `@RegisterEntity`/0 `@PluginEntity`; string-based 0 (11 exemption); build SUBSTANTIATED (handoffs 054/057–064); **live PU PoC chưa đi EntityManager/Panache thật qua `pu-<plugin>`** | **Blocked** | `S21-063_...02/03`; `S21-054_01`; handoffs; §5 F-08 |
| **AC-S21-20 (mới)** | F-10 / TC-30/31/32 | CÓ/KHÔNG tự scale + evidence; load 1→N, consumer scale, 0 leak/0 REST lúc scale | **KHÔNG — chưa chứng minh được**: interleave 2×2 PASS (120 vòng), static grep 0, Kafka partitions=4; compose.up N=2/4 + consumer group **Not Run** (image `backend:scale` chưa build); 2 cache process-local; ngưỡng O-R21-05 chờ | **Blocked (KHÔNG)** | `S21-051_scale_harness.log/.json`; `S21-051`; §5 F-10 |

### 2.0a. Truy vết AC — cập nhật retest 2.1 (bảng 2.0 ở trên giữ nguyên làm lịch sử)

Chỉ các ô dưới đây đổi ở bản 2.1; mọi ô khác của bảng 2.0 vẫn có hiệu lực và bằng chứng 2.0 không bị ghi đè.

| AC | Thay đổi ở 2.1 | Kết quả 2.1 | Bằng chứng 2.1 |
| :--- | :--- | :--- | :--- |
| AC-S21-18 (zero-REST) | Re-run grep trên working tree hiện hành (sau TASK-646/666 receiver): REST data call-site vẫn 0; Core→plugin verify/onboarding nay có receiver gRPC production, không còn REST hop. Negative 14 case **405** không đổi | **core Pass / Blocked bởi negative 405** (giữ 2.0, không ép Pass) | `S21-068_20261214T154212Z_01`; `S21-068_..._04`; §5 F-11 |
| AC-S21-19 (Entity/Repo) | Đếm 82/59/82/0 + string-based 0 giữ nguyên; **live PU PoC V-S21-98/99 vẫn chưa chạy** (ADR 1.4 (a) fixed bound-statement, executor không qua `EntityManager`/Panache `pu-<plugin>`); receiver B1/B2 dùng Panache nhưng không thay PoC executor | **Blocked** (giữ 2.0) | `S21-068_..._00_summary`, `_02`, `_03`; §5 F-11 |
| AC-S21-20 (scale) | TASK-642 build được image + đo N=1/2/4 (3.77/1.98/3.48 rps, health-probe) + consumer 53→90 events/s (synthetic) + 2 cache sang Redis; nhưng business-path load / cross-tenant-on-4-replica / idempotency-event assertions **NOT done**, O-R21-05 pending | **Blocked (KHÔNG)** — giữ KHÔNG, có thêm số liệu thật | `S21-067_scale_harness.log/.json`, `S21-067_consumer_scale.log`, HANDOFF-067; §5 F-10, §7.0a |
| B1 / B2 (§6.0 blocker) | Cả hai **Closed** tại 2.1: receiver production `@GrpcService` + quarkus-grpc + integration test 3/3+3/3 trên Netty/random port/PG thật; Core client typed gRPC | **Closed** (không còn High blocker) | `S21-068_..._04_grpc_receiver_tests.log`; §5 F-11; §6.0a |

### 2.1. Truy vết AC lịch sử 1.6 (scope cũ — giữ nguyên)

| AC | Business flow | Kịch bản/TC | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| AC-S21-01 | F-01 | TC-01/02/03: contract 1.0, secret store, no-store, redaction, no hardcode | **Pass** | `evidence/logs/01-credential-secret-settings.log`; §5.1 |
| AC-S21-02 | F-02 | TC-06: cross-tenant đọc/ghi, GUC spoof, connection reuse; retest BUG-326 xác nhận không ghi chéo tenant qua cross-plugin write | **Pass** | `03-package-e-db-checks.log`; `04-security-contract-view.log`; `19-bug326-retest.log`; §5.2/§4.3 |
| AC-S21-03 | F-02 | TC-07: role attributes, base table/Core/plugin khác denied, SET ROLE denied | **Pass** | `07-wave1-db-checks.log` S21A01/A07/A08; §5.2 |
| AC-S21-04 | F-02 | TC-10/19: 10 contract view `api_*_v` (catalog 2, employee 3, org 2, form 2, workflow 1) trong 9 manifest 2.1; A2 PII allowlist `api_employee_profile_v`/`api_form_response_v`; plugin tests dual-mode/contract view PASS | **Pass** | 9 `plugin.json`; `S21-035_02_plugin_tests.log`; `S21-038_00`; §4.5 |
| AC-S21-05 | F-01 | TC-04/05: issue/rotate/revoke, new connection fail, audit, secret delete | **Pass** | `01-credential-secret-settings.log`; §5.1; residual expiry job mục 8 |
| AC-S21-06 | F-03 | TC-11/12 migration/checksum/lock/rollback Pass; **upgrade tenant cũ retest 1.6 Pass**: clone history `1.0.1=28ef…` boot Core hiện hành → áp đúng V1.0.2, 0 `PLUGIN_MIGRATION_CHECKSUM_MISMATCH`, 16/16 policy `op_plugin_tenant()`; fresh install GUC unset + grant tối thiểu | **Pass** | `S21-040_01_upgrade_checksum.log`; `S21-040_04_core_targeted.log`; `S21-040_05_fresh_install_grants.log`; §4.6 |
| AC-S21-07 | F-02/03 | TC-08/11/12: runtime DDL denied; DDL chỉ migration Core | **Pass** | `03-package-e-db-checks.log`; `04-security-contract-view.log`; §5.2/5.3 |
| AC-S21-08 | F-01/02 | TC-03/09: SQL/ORM parameterized, injection bind, allowlist identifier | **Pass** | `02-sdk-tests.log` (16 direct case); §5.1/5.2 |
| AC-S21-09 | F-02 | TC-09: quota/timeout/row limit Pass; Prometheus metric `/q/metrics` + 7 alert rules `prometheus-plugin-db-alerts.yml`; `PluginDbObservabilityAndPlatformAuditTest` PASS (1.5) | **Pass** | `02-sdk-tests.log`; `S21-035_11_observability.log`; `deployments/observability/prometheus-plugin-db-alerts.yml`; §4.5 |
| AC-S21-10 | F-01/02 | TC-03/09: primary write, replica read, read-after-write, replica fallback, strict replica | **Pass** | `02-sdk-tests.log`; §5.2 (DEDICATED Not Run) |
| AC-S21-11 | F-04 | TC-16: Core aggregate/stale/spoof Pass; plugin-side health client SDK `PluginDbHealthReporterIntegrationTest` 5/5; Q13 health push → aggregate UP → stale UNKNOWN PASS | **Pass** | `05-backup-restore-health.log`; `S21-035_01_sdk_tests.log`; `S21-035_09_q13_e2e.log`; §4.5 |
| AC-S21-12 | F-01…F-04 | TC-01/04/05/10/13: audit append-only, credential/DDL/contract actions Pass; BUG-326 audit DENY Pass; M-11 audit DENY producer/field không value/PII; **1.5** `PluginDbObservabilityAndPlatformAuditTest` xác nhận `PLATFORM_ACCESS` app-layer audit + metric, Core-read log sink `log_statement='all'`/`application_name`; secret/PII scan mới 0 match | **Pass** | `04-security-contract-view.log`; `19-bug326-retest.log`; `S21-035_11_observability.log`; `S21-035_04_secret_scan.log`; §4.5 |
| AC-S21-13 | F-05 | TC-17/18/19: 9/9 manifest 2.1 `DIRECT`, T21-01…15 Pass; **1.6** upgrade tenant cũ áp V1.0.2 → document-template DIRECT parity 6 row/3 ACTIVE, unbound 0; T21 3-container E2E PASS; retirement switch/regression giữ 1.5 | **Pass** | `S21-040_01`; `S21-040_02_bug328_direct_parity.log`; `S21-040_06_t21_e2e.log`; `S21-035_10d`; §4.6/§5.3 |
| AC-S21-14 | F-04 | TC-13/14/15/16: Core backup/restore/proof/drill/production/health Pass; plugin-side client SDK MinIO `PluginDbBackupRestoreMinioIntegrationTest` 2/2 + health 5/5; **Q13 E2E 1.5 PASS** (MinIO upload/verify, drill, production restore + contract view) | **Pass** | `S21-035_09_q13_e2e.log`; `S21-035_01_sdk_tests.log`; `05-backup-restore-health.log`; §4.5 |
| AC-S21-15 | F-06 | TC-20: ADR-003 Accepted, AGENTS #24/§2.7, guides, check-docs; 1.6 `check-docs` PASS 51 file/1885 link/666 item/0 error | **Pass** | `10-check-docs.log`; `14-check-docs-after-trtp.log`; `S21-035_12_check_docs.log`; `S21-040_08_check_docs.log`; §5.6 |
| AC-S21-16 | F-07 | TC-21/22/23: **N/A** — Sprint 21 không có UI plugin DB (DES-UI 0.8); browser regression UI hiện hữu ghi F-07 | **Not Run** (N/A theo DES-UI) | F-07; DES-UI 0.8 N/A |
| AC-S21-17 | Toàn bộ | TR canonical 1.6, ảnh 14–24 giữ nguyên (UI không đổi), E2E PG/Redis/Kafka/MinIO thật, upgrade/DIRECT/no-leak, secret/PII scan mới 0 | **Pass** | Toàn bộ TR + `evidence/**`; `S21-040_07_secret_scan.log` |

## 3. Môi trường, baseline và dữ liệu

### 3.0. Bổ sung baseline/môi trường bản 3.0 (các mục 1.0–2.1 lịch sử giữ nguyên bên dưới)

- **Baseline 3.0:** HEAD `931df4fdbd8f46582dd3b85e5920e3b513b9a410` (nhánh `feat/sprint-21-plugin-direct-db`) + working tree reopen 2026-12-15 **chưa commit** (QA không commit/push); docs ADR-S21-004 **1.6**, REV-S21-003 **1.5 PASS**, CONF-S21-001 **1.4**, TP-S21-001 **1.1**.
- **Hạ tầng thật 3.0:** PostgreSQL 16.16 **primary + replica UP/streaming**, Redis 7.2, Kafka 7.6, MinIO, PgBouncer (profile scale); DB disposable riêng từng luồng (`openerp_test_s21pa`/`pb`/`pc`/`med`/`b34`/`rscale`), HTTP/gRPC test-port `0`, Netty `forPort(0)`. Không H2, không mock DB, không `.spec.ts`.
- **Dữ liệu 3.0:** tenant/plugin/schema disposable do test tự tạo/xoá; service-token gRPC env-driven (không ghi giá trị vào log/evidence); seed scale A/B marker + 2 reader user.
- **Công cụ/lệnh 3.0:** `bash scripts/qa/s21/s21_grep_evidence.sh` (QA tự re-run → `S21-080_*`); surefire XML của 241 typed-tests + `RemovedRestDataEndpointsTest` 30/30 + `ReplicaLagProbeIntegrationTest` 4/4 + `DocumentVerifyGrpcReceiverIntegrationTest`/`NotificationCommandGrpcReceiverIntegrationTest` + B3/B4 backend 13/13; `python -I scripts/scale/s21r_*_harness.py`; `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs <TR>`.
- **Giới hạn 3.0:** không có UI mới (DES-UI 0.9.1 N/A) → AC-S21-16 Not Run/N/A, không ảnh mới; QA **không tự chạy lại full 427-suite** (không đổi logic credential/migration/backup sau 1.6), dùng evidence 1.5/1.6 giữ lịch sử + regression QA riêng; scale chỉ đo trên **host đơn 8-vCPU** (xem §8.0b).

- **Baseline git (lịch sử 1.0):** `86198b68da7e709cc3ff4e999d365e0403bba03c` (develop) + working tree Sprint 21 chưa commit; không commit trong lượt QA. Docs: READ 1.10, CONF 1.1, SOL/ADR/DES 0.8, **ADR-S21-003 1.0**, **DES-API 1.0**, REV 1.3; `BUG-326` 0.3; HANDOFF-S21-015/017/018 1.0.
- **Retest BUG-326 (1.3):** code `InternalCrossPluginWriteResource`, `CrossPluginWriteService`, `CrossPluginWriteCode`, `CrossPluginWritePayloadKey`, test `CrossPluginWriteInternalResourceTest` trên working tree chưa commit; Kafka topic `openerp.events` được xóa/tạo lại (1 partition) trước lần chạy sạch để loại backlog test cũ — xem OBS-07.
- **Retest 1.4 (2026-12-09):** baseline `86198b68` + working tree; code TASK-621/622/623 + HANDOFF-S21-026 chưa commit; DB disposable `openerp_qa_s21_14`, Redis DB index 3, HTTP test port 18098/18096; plugin tests dùng `openerp_dev` schema tạm random. Một tiến trình Maven khác đang chạy trên `openerp_test`/Kafka mặc định khi bắt đầu; QA dùng DB/Redis index riêng và làm sạch `openerp.events`/`openerp.events.dlq` trước Kafka test. Không H2/mock.
- **Retest 1.5 (2026-12-14):** nhánh `feat/sprint-21-plugin-direct-db` `bd8b9f4b` + working tree (D-20/D-21 + BUG-328, chưa commit). SDK/9 plugin/Core targeted/observability chạy trên PostgreSQL 16.16 + Redis 7.2 thật; Core targeted dùng HTTP `18081`, gRPC `19001`, Redis DB index 4; observability dùng `18082`/`19002`, Redis index 6; Q13 dùng `18180/19190` + MinIO `9000`; T21 dùng `18280/18291/18292` + Kafka `9092`; DB clone disposable `openerp_qa_s21_15_v11b` (V1.0.2 áp thủ công để đối chứng parity) và `openerp_qa_s21_15_upgrade` (giữ history cũ để tái hiện lỗi upgrade). Browser dùng dev web `localhost:4200` + backend `localhost:8088` (DB `openerp_dev`, tenant `815326cf`).
- **Retest 1.6 (2026-12-14):** nhánh `feat/sprint-21-plugin-direct-db` `bd8b9f4b` + working tree W9 (`HANDOFF-S21-039`, chưa commit). Clone DB disposable `openerp_qa_s21_16_upgrade` từ `openerp_s21v11r2` (0 connection), giữ nguyên history `1.0.0`/`1.0.1 = sha256:28ef…` và 16 policy legacy `app.tenant_id` trước khi boot. Core build hiện hành `src/backend/target/quarkus-app` (W9 rebuild 12:35) boot với `QUARKUS_PROFILE=dev`, `QUARKUS_FLYWAY_OUT_OF_ORDER=true`, HTTP `18091`, gRPC `19091`, Redis DB index 5, `OPENERP_PLUGIN_RUNTIME_MODE=inprocess` + bundle manifest hiện hành `08_testing/evidence/S21-040_onprem-bundle.json` (sinh từ `plugins/*/plugin.json` bằng cùng thuật toán `scripts/onprem/build-backend-bundle.mjs`, để mô phỏng `OnpremPluginCatalogSeeder` refresh manifest trên image nâng cấp); DB disposable, dọn sau. Lần boot đầu QA thiếu `OPENERP_SECURITY_AES_KEY`/`OPENERP_PLUGIN_DB_BACKUP_ROOT`/`OPENERP_PLUGIN_DB_RESTORE_DRILL_DATABASE` nên Quarkus dừng trước khi start — lỗi môi trường QA, không phải sản phẩm; lần chạy đúng có đủ 3 giá trị. Plugin tests dùng PostgreSQL `openerp_test` + `openerp_dev` schema tạm; Core targeted HTTP `18081`/gRPC `19001`, Redis DB 4; T21 dùng `18280/18291/18292` + Kafka thật.
- **Hạ tầng thật:** PostgreSQL `postgres:16-alpine` server 16.16 (container `openerp-postgres-primary`, `localhost:5432`); Redis `redis:7.2-alpine` (`openerp-redis`, `localhost:6379`); Kafka `confluentinc/cp-kafka:7.6.0` (`openerp-kafka`, `localhost:9092`); MinIO/Vault thật cho Q13/secret storage.
- **DB dùng kiểm thử:** `openerp_test` (shared test DB, Flyway V11.0.3); các DB disposable `openerp_test_s21`, `openerp_test_s21e`, `openerp_test_s21f`, `s21_dev_g`, `s21_dev_s26`, `sdk_s21_*` do test/harness tạo và cleanup. **Không dùng H2/mock DB.**
- **Dữ liệu:** tenant/plugin disposable với schema `tenant_<id8>_<plugin>`, role `_app/_owner/_backup`, reader, login `pdb_*`; fixture migration `plugin_schema_history`/`plugin_migration_run`; artifact backup filesystem `backup.dump` + `manifest.json`, key/attestation; outbox `event_outbox`/`event_consumer_retry`; 9 plugin onprem tenant `Open ERP`.
- **Công cụ:** Maven/JUnit 5 + RestAssured + QuarkusTest; SDK Hikari/JDBC; SQL harness `scripts/qa/s21/run_package_e_checks.sh`, `src/backend/src/test/resources/s21/run_wave1_db_checks.sh`, `run_s26_db_checks.sh`; Chrome qua `agent-browser` (CDP), viewport desktop 1440×900, mobile 390×844; `agent-browser errors/console` để đếm lỗi.
- **Giới hạn 1.5:** MinIO/Vault/Kafka/Redis thật đã dùng cho Q13/T21; **PgBouncer transaction pooling**, **postgres-replica routing**, **DEDICATED DB runtime** và **9/9 plugin HTTP runtime đầy đủ** chưa chạy lại trong lượt này — chỉ đối soát `S21-034_03` (8/9 HTTP + document-template 0 row pre-fix) và chứng minh RLS document-template ở DB/test. HTTP DIRECT parity sau fix bị chặn bởi fixture credential hết hạn/clone control-plane, không dùng làm Pass; ghi Blocked/Not Run, không suy diễn.

## 4. Kết quả kiểm thử tự động (backend/SDK/CLI thật)

### 4.1. Ma trận lệnh và kết quả

| # | Lệnh | Kết quả | Log |
| :--- | :--- | :--- | :--- |
| 1 | `mvn -f src/backend/pom.xml -DskipTests -q compile` | exit 0, BUILD SUCCESS | `evidence/logs/00-compile.log` |
| 2 | `mvn -f src/backend/pom.xml test -Dtest=PluginDbSecretStoreTest,PluginDbSettingsGateTest,PluginDbCredentialLifecycleTest` | **15/15 PASS**, 0 skip | `evidence/logs/01-credential-secret-settings.log` |
| 3 | `mvn -f plugins/sdk/pom.xml test` | **35/35 PASS**, gồm direct suite 16/16 trên PostgreSQL thật | `evidence/logs/02-sdk-tests.log` |
| 4 | `bash scripts/qa/s21/run_package_e_checks.sh` | **PACKAGE_E_RESULT=PASS** | `evidence/logs/03-package-e-db-checks.log` |
| 5 | `mvn ... -Dtest=PluginDbSecurityFailClosedTest,PluginDbContractViewServiceTest` | **13/13 PASS** | `evidence/logs/04-security-contract-view.log` |
| 6 | `mvn ... -Dtest=PluginDbRestorePgTest,PluginDbBackupProofPgTest,PluginDbHealthPgTest` | **13/13 PASS** | `evidence/logs/05-backup-restore-health.log` |
| 7 | `mvn ... -Dtest=PluginDbDtoSerializationTest,PluginDbApiTemplateTest,PluginDbContractCatalogTest` | **18/18 PASS** | `evidence/logs/06-dto-contract.log` |
| 8 | `bash src/backend/src/test/resources/s21/run_wave1_db_checks.sh` | **WAVE1_RESULT=PASS** S21A01–A16 | `evidence/logs/07-wave1-db-checks.log` |
| 9 | `bash src/backend/src/test/resources/s21/run_s26_db_checks.sh` | **S26_RESULT=PASS** | `evidence/logs/08-s26-audit-action.log` |
| 10 | `mvn ... -Dtest=CrossPluginWriteOutboxTest,CrossPluginWriteOutboxDisabledTest,CrossPluginWriteConsumerTest,CrossPluginWriteInternalResourceTest,CrossPluginWriteKafkaTest` | **27/27 PASS**, Kafka thật | `evidence/logs/09-eventhub-kafka.log` |
| 11 | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` | **PASS** 51 file, 1852 link, 0 error | `evidence/logs/10-check-docs.log` |
| 12 | `mvn -f plugins/pom.xml -DskipTests -q package` | **PASS** 9/9 `quarkus-run.jar` | `evidence/logs/11-plugin-package.log` |
| 13 | `npm --prefix tools/open-erp-cli test` | **15/15 PASS** | `evidence/logs/12-cli-tests.log` |
| 14 | `mvn ... -Dtest=PluginManifestSchema21Test,PluginAdminServiceManifestValidationTest` | **18/18 PASS** | `evidence/logs/13-manifest-tests.log` |

Tổng: **139 JUnit backend/SDK + 15 CLI = 154 test PASS**, 0 failure/error/skip.

### 4.2. Trích log then chốt

```text
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- PluginDbCredentialLifecycleTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- PluginDbSecretStoreTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0 -- PluginDbSettingsGateTest
[INFO] Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

```text
[INFO] Tests run: 16, Failures: 0, Errors: 0, Skipped: 0 -- PluginDbDirectIntegrationTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- PluginDataFacadeTest
[INFO] Tests run: 35, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

```text
S21A01_ROLE_ATTRIBUTES=PASS
S21A06_RLS_TENANT_ISOLATION=PASS
S21A07_PLUGIN_ROLE_DENIAL=PASS
S21A08_CONTROL_ROLE_BOUNDARY=PASS
S21A09_AUDIT_APPEND_ONLY=PASS
S21A13_PROVISIONER_LOGIN_CHAIN=PASS
S21A15_DDL_AND_ROLE_DENIAL=PASS
S21A99_WAVE1_DB_CHECKS=PASS
WAVE1_RESULT=PASS
```

```text
S21E_VIEWS_SECURITY_AUDIT=PASS
EXPECTED_DENIED_OK: plugin DDL in producer schema (rc=1)
EXPECTED_DENIED_OK: plugin SET ROLE other tenant reader (rc=1)
EXPECTED_DENIED_OK: plugin SET SESSION AUTHORIZATION (rc=1)
EXPECTED_DENIED_OK: plugin audit UPDATE (rc=1)
S21E99_PACKAGE_E_DB_CHECKS=PASS
PACKAGE_E_RESULT=PASS
```

```text
[INFO] Tests run: 27, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
2026-12-08 ... CrossPluginWriteKafkaTest ... dlq_published=true
```

> Các dòng `ERROR ... moved to DLQ` trong log eventhub là **test case DLQ chủ đích**, không phải test fail; JUnit 27/27 PASS và BUILD SUCCESS.

### 4.3. Retest BUG-326 — 2026-12-09 (TR 1.3)

**Mục tiêu:** kiểm chứng độc lập hotfix BUG-326 sau `HANDOFF-S21-015` và đối soát `HANDOFF-S21-017` / ADR-S21-003 1.0 §2.2.4 / DES-API 1.0 §3.1; không sửa code/design. Chạy trên PostgreSQL 16.16, Redis 7.2, Kafka 7.6.0 thật; không H2/mock. Baseline `develop` `86198b68` + working tree Sprint 21 chưa commit.

| # | Lệnh | Kết quả | Log |
| :--- | :--- | :--- | :--- |
| 1 | `mvn -f src/backend/pom.xml -Dtest='CrossPluginWriteInternalResourceTest,CrossPluginWriteOutboxTest,CrossPluginWriteConsumerTest' test` | **30/30 PASS**, exit 0 (Internal 14, Outbox 7, Consumer 9) | `evidence/logs/19-bug326-retest.log` |
| 2 | `mvn -f src/backend/pom.xml -Dtest='CrossPluginWriteKafkaTest,CrossPluginWriteOutboxDisabledTest' test` (lần đầu) | **Fail 1/2** — Kafka `expected: <1> but was: <3>` do backlog topic cũ; OutboxDisabled 1/1 PASS; exit 1 | `evidence/logs/20-bug326-kafka-retest.log` |
| 3 | Xóa/tạo lại topic `openerp.events` (1 partition) rồi chạy lại lệnh 2 | **2/2 PASS**, exit 0 (Kafka 1/1, OutboxDisabled 1/1) | `evidence/logs/21-bug326-kafka-retest-clean.log` |

**Kiểm chứng hành vi (JUnit/RestAssured gọi endpoint thật; assert trực tiếp PostgreSQL):**

| Tình huống | Kỳ vọng | Thực tế / test | Kết quả |
| :--- | :--- | :--- | :--- |
| JWT tenant A/plugin `form` + `X-Tenant-Id` tenant B | 403 `CROSS_PLUGIN_WRITE_TENANT_MISMATCH`; audit tenant A/plugin form; không outbox tenant B | `tenantHeaderSpoofRejected`: 403 đúng mã; `singleDeniedAudit()` tenant A/plugin form, `step=REQUEST_DENIED`, `result=FAILED`, `decision=DENY`, reason `TENANT_HEADER_MISMATCH`; `outboxCount()=0`, `outboxCountForTenant(B)=0` | **Pass** |
| JWT plugin `form` + `X-Plugin-Key` plugin khác (`employee`) | 403 `CROSS_PLUGIN_WRITE_SOURCE_MISMATCH`; audit identity JWT; không outbox | `sourceHeaderSpoofRejected`: 403 đúng mã; audit tenant A/plugin form, reason `SOURCE_HEADER_MISMATCH`; không outbox tenant A | **Pass** |
| Fanout token, không JWT | 403 `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN`; audit `tenant_id=null`/`plugin_key=unauthenticated`; không outbox | `fanoutTokenRejected`: 403 đúng mã; audit null/`unauthenticated`, reason `FANOUT_TOKEN_FORBIDDEN`; không outbox tenant B | **Pass** |
| Fanout token kèm JWT hợp lệ | 403 `CROSS_PLUGIN_WRITE_FANOUT_FORBIDDEN`; audit identity JWT; không outbox | `fanoutTokenRejectedWithServiceJwt`: 403 đúng mã; audit tenant A/plugin form, không dùng header giả; không outbox tenant B | **Pass** |
| `applied`/`failed` có fanout token | 403, không ghi acknowledgement | `settlementRejectsFanoutToken`: cả hai 403 `_FANOUT_FORBIDDEN`; ack applied/failed = 0; 2 audit DENY | **Pass** |
| Thiếu token | 401 envelope chuẩn | `missingTokenRejected`: 401 `UNAUTHORIZED` (lệch DES `_SERVICE_TOKEN_REQUIRED` — OBS-05) | **Pass (mã lệch DES)** |
| Token sai/không phải `PLUGIN_SERVICE` | 401 | Code review `parseServiceToken`: 401 `UNAUTHORIZED` (lệch DES `_SERVICE_TOKEN_INVALID` — OBS-05); **không có test runtime riêng** | **Not Run (code review)** |
| JWT thiếu claim tenant/plugin | 401 | Code review: thiếu tenant → 401 `TENANT_CONTEXT_REQUIRED` (lệch DES `_TENANT_REQUIRED`); thiếu plugin → 401 `CROSS_PLUGIN_WRITE_SOURCE_REQUIRED` (khớp DES); **không có test runtime riêng** | **Not Run (code review)** |
| Header khớp JWT, body có `tenant_id` tenant B | 200; identity lấy từ JWT, body bị bỏ qua | `matchingIdentityHeadersAccepted`: 200; `serviceTokenEnqueuesOnce`: outbox tenant A, body tenant B bị bỏ qua; duplicate idempotent `created=false` | **Pass** |
| Settlement/tenant isolation/non-target | applied/failed đúng; cross-tenant 404; non-target 403 | `settlesAppliedOnce`, `failureSettlement`, `unknownEventAndCrossTenantRejected`, `nonTargetCannotSettle`, `samePluginRejected`, `unknownTargetRejected` | **Pass** |

**Ghi chú Kafka lần đầu:** test profile dùng consumer group ngẫu nhiên + `auto-offset-reset=earliest`; topic `openerp.events` còn message từ lượt QA trước, consumer xử lý và ghi 2 outbox ack thất bại (target cũ không còn registry), nên `relayBatch()` trả 3 thay vì 1. Không phải lỗi bảo mật/hành vi sản phẩm; `setUp` chỉ dọn DB, không dọn topic. Sau khi xóa/tạo lại topic, test 2/2 PASS. Ghi OBS-07; đề nghị test harness dọn topic hoặc dùng topic riêng.

**Ghi chú DB evidence:** các assert audit/outbox chạy trực tiếp trong JUnit (`PluginOperationLog.find`, `EventOutbox.count`, `outboxCountForTenant`) trên `openerp_test`; QA không dùng snapshot psql rời vì một tiến trình test của Developer chạy song song trên cùng DB có thể làm nhiễu trạng thái. Bằng chứng là assertion PASS trong log `19-bug326-retest.log` và test source `CrossPluginWriteInternalResourceTest`.

**Kết luận BUG-326:** hành vi lỗ hổng đã được đóng — không còn nhánh fanout/header identity; fanout bị 403; header spoof bị 403 + audit DENY dùng identity JWT; không outbox/settlement cho tenant giả; success response giữ 4 khuôn mẫu và không lộ token/record. **BUG-326 → Resolved** ngày 2026-12-09. Hai lệch hợp đồng còn lại (mã 401 và thứ tự fanout/JWT) ghi OBS-05/OBS-06, không tự sửa design.

### 4.4. QA retest 1.4 — T21-01…15, M-10/M-11 và BUG-327 (2026-12-09)

**Mục tiêu:** retest độc lập TASK-622/621/623 + BUG-327 sau HANDOFF-S21-026 và đối soát M-10/M-11 của REV-S21-001 1.5; không sửa code/design. Chạy trên PostgreSQL 16.16, Redis 7.2, Kafka 7.6.0 thật; không H2/mock. Để tránh nhiễu với tiến trình Maven khác đang dùng `openerp_test`, QA dùng DB disposable `openerp_qa_s21_14`, Redis DB index 3, HTTP test port 18098/18096 và làm sạch topic Kafka trước lần chạy; plugin tests dùng PostgreSQL `openerp_dev` schema tạm.

| # | Lệnh | Kết quả | Log |
| :--- | :--- | :--- | :--- |
| 1 | `mvn -f src/backend/pom.xml -Dtest='PlatformCatalogRouteTest,CrossPluginWriteInternalResourceTest,CrossPluginWriteOutboxTest,CrossPluginWriteConsumerTest,CrossPluginWriteStatusApiTest,CrossPluginWriteSettlementTest,CrossPluginWriteAckTimeoutTest,CrossPluginWriteSaasDispatchTest,CrossPluginWriteInProcessMissingHandlerTest,CrossPluginWriteOutboxDisabledTest,PluginDispatchTokenTest,PluginInProcessDispatchOnlyHttpTest,PluginRuntimeDispatchOnlyHttpTest,PluginInternalCommandPathsTest,PluginManifestParsingTest,PluginManifestSchema21Test' test` | **79/79 PASS**, 0 failure/error/skip, exit 0 | `35-qa-s21-1.4-core-crossplugin.log` |
| 2 | `mvn ... -Dtest=CrossPluginWriteKafkaTest test` (topic mặc định được làm sạch) | **2/2 PASS**, exit 0 | `36b-qa-s21-1.4-kafka-dlq-clean.log` (lần đầu `36-` fail do QA override topic không khớp assertion hardcode `openerp.events.dlq` — OBS-07) |
| 3 | `mvn -f plugins/pom.xml -pl employee test` | **39/39 PASS** (16 applier/allowlist/auth) | `32-qa-s21-1.4-employee-applier.log` |
| 4 | `mvn -f plugins/pom.xml -pl catalog test` | **18/18 PASS** (13 applier/allowlist/auth) | `33-qa-s21-1.4-catalog-applier.log` |
| 5 | `mvn -f plugins/pom.xml -pl form test` | **23/23 PASS** (9 producer/outbox/status) | `34-qa-s21-1.4-form-producer.log` |
| 6 | `mvn ... -Dtest=PlatformCatalogRouteTest test` (focused BUG-327) | **4/4 PASS**, exit 0 | `37-qa-s21-1.4-bug327.log` |
| 7 | `mvn -f plugins/pom.xml -pl sdk -DskipTests install` | **PASS**, exit 0 | `31-qa-s21-1.4-sdk-install.log` |

Tổng 1.4: **161 lượt PASS** (81 Core + 80 plugin), 0 failure/error/skip ở lần chạy hợp lệ.

**T21-01…15 — kết quả retest:**

| T21 | Kịch bản | Test đã chạy | Kết quả |
| :--- | :--- | :--- | :--- |
| T21-01 | Form submit happy path, target row một lần | `FormResponseOutboxTest.outboxSubmitCommitsPendingThenStatusRefreshApplies`; `CrossPluginWriteOutboxTest` 7/7; `CrossPluginWriteConsumerTest` 9/9; employee/catalog apply+inbox | **Pass** |
| T21-02 | Duplicate submit/event/redelivery | `CrossPluginWriteSettlementTest` 6/6; `CrossPluginWriteKafkaTest` duplicate suppression; form duplicate/transient retry; employee/catalog duplicate | **Pass** |
| T21-03 | Target validation 422 | `CrossPluginWriteSaasDispatchTest.businessRejectionIsTerminal`; form `terminalEnqueueFailureMarksFailedWithCoreCode` | **Pass** |
| T21-04 | Target 5xx/timeout retry/backoff/DLQ | `CrossPluginWriteSaasDispatchTest.temporaryFailureSchedulesRetry`; consumer DLQ sau max attempts; Kafka DLQ | **Pass** |
| T21-05 | Không handler/không active | `CrossPluginWriteInProcessMissingHandlerTest` 1/1 | **Pass** |
| T21-06 | Ack timeout, một settlement, late 409 | `CrossPluginWriteAckTimeoutTest` 3/3 | **Pass** (settlement; M-12 tách T21-15, Blocked) |
| T21-07 | Tenant A/B, key isolation | `CrossPluginWriteStatusApiTest.tenantAndProducerIsolation`; ack timeout hai tenant; internal resource spoof | **Pass** |
| T21-08 | Proxy rollback `PROXY`, target legacy | `FormResponseOutboxTest.proxyModeUsesLegacyProxyAndDoesNotEnqueue` Pass; **target legacy `/api/v1/internal/entity-write` chưa có implementation** | **Blocked** (S-30) |
| T21-09 | PII/log/at-rest | status không trả record; M-11 audit không chứa value; scan log 0 match; grant outbox chỉ Core/relay/owner; 3 audit row, 0 PII value | **Pass** (log/audit; residual encryption/retention S-32) |
| T21-10 | Status API PENDING/APPLIED/FAILED/NOT_FOUND/DLQ | `CrossPluginWriteStatusApiTest` 6/6 | **Pass** |
| T21-11 | SaaS target container applier | `CrossPluginWriteSaasDispatchTest` 5/5 dùng mock `PluginRuntimeGatewayService`; **chưa có container Core→target** | **Blocked** |
| T21-12 | DLQ topic thật | `CrossPluginWriteKafkaTest` 2/2 trên Kafka `localhost:9092`, DLQ `openerp.events.dlq` | **Pass** |
| T21-13 | M-10 negative exposure | gateway 403 trước auth 2/2; in-process gate 403 + dispatch token ngoài path 401 2/2; path variants 5/5; token claims/TTL 2/2; employee/catalog applier suites gồm token sai chữ ký/aud/scope/event/tenant/plugin (39/39, 18/18) | **Pass** (HTTP/service; container E2E chưa chạy) |
| T21-14 | M-11 producer/field authorization | `producerWithoutManifestGrantRejected`, `fieldOutsideManifestAllowlistRejected` 2/2; employee/catalog allowlist + no silent-skip | **Pass** |
| T21-15 | M-12 late success | Chưa có policy được người dùng duyệt (§16.11) | **Blocked** |

Kết quả: **12 Pass / 0 Fail / 3 Blocked** (T21-08, T21-11, T21-15). Không tuyên bố AC-S21-13 Pass.

**M-10/M-11 negative — kiểm chứng độc lập:**

| Tình huống | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- |
| `POST /api/v1/plugins/runtime/employee/internal-entity-write` không token | 403 trước auth | 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN` | **Pass** |
| Percent-encoded/legacy `api/v1/internal/entity-write` | 403 | 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN` | **Pass** |
| In-process gate, path dispatch-only, không identity | 403 trước auth/asset | 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN` | **Pass** |
| Dispatch token gửi tới internal path khác | 401 | 401 `UNAUTHORIZED`, không rewrite | **Pass** |
| Dispatch token claims/audience/scope/event/TTL | Đủ claim; TTL >60s bị từ chối | `PluginDispatchTokenTest` 2/2 | **Pass** |
| Target token sai chữ ký/aud/scope/event/tenant/plugin | 401/403 | employee 39/39, catalog 18/18 fail-closed | **Pass** |
| Producer không có `cross_plugin_writes` | 403 + audit DENY + không outbox | 403 `_PRODUCER_FORBIDDEN`; audit `PRODUCER_NOT_ALLOWED`; outbox 0 | **Pass** |
| Field ngoài manifest (`national_id`) | 403 + audit DENY, không value/PII, không ghi | 403 `_FIELD_FORBIDDEN`; audit chỉ tên field; value `012345678901` không có trong audit; outbox 0 | **Pass** |
| Target applier producer/field lạ | 403, rollback inbox/entity, không silent-skip | employee/catalog service tests Pass | **Pass** |
| Token hết hạn | 401 | **Không có test riêng** — JWT parser kiểm `exp`, ghi Not Run | **Not Run** (không claim) |

**BUG-327 — retest route catalog:**

| Tình huống | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- |
| Catalog `data-access-mode` body GATEWAY | 200, mode GATEWAY | 200 `PLUGIN_DB_MODE_UPDATED`, `data.mode=GATEWAY` | **Pass** |
| Employee `data-access-mode` | 200 (không regression) | 200 | **Pass** |
| Catalog detail/installations | 200 | 200, đúng plugin catalog/items | **Pass** |
| Catalog fanout giữ URL | Tới service, không routing 404 | 404 `PLUGIN_NOT_INSTALLED` (mã nghiệp vụ) | **Pass** |
| Catalog sync giữ URL | Route tồn tại, không shadow | `@Path("/catalog/tenants/{tenantId}/sync")` trong `PlatformPluginAdminResource`; không chạy HTTP riêng | **Pass** (tĩnh) |
| Rollback GATEWAY | 200 | 200 | **Pass** |

**Kết luận BUG-327:** route literal shadow đã được loại bỏ; catalog/employee mode API, detail/installations và fanout URL hoạt động đúng; sync URL giữ nguyên. **BUG-327 → Resolved** ngày 2026-12-09. Full local V11 rollout catalog chưa chạy lại; TASK-611/AC-S21-13 vẫn Blocked bởi TASK-625/626/627, không phải lỗi route.

**Giới hạn 1.4:** T21-11 container thật, T21-08 target legacy write, T21-15/M-12 và DIRECT 9/9 runtime (TASK-625/626/627) chưa chạy; token hết hạn chưa có test riêng; sync endpoint chỉ kiểm tĩnh; retention/encryption at-rest (S-32) chưa chứng minh đầy đủ.

### 4.5. QA retest 1.5 — 9/9 DIRECT, D-20/D-21, BUG-328, Q13/T21 (2026-12-14)

**Mục tiêu:** retest độc lập baseline `feat/sprint-21-plugin-direct-db` `bd8b9f4b` + working tree (D-20/D-21 + BUG-328), không dùng log PASS cũ thay retest. PostgreSQL 16.16/Redis 7.2/Kafka 7.6.0/MinIO thật; không H2/mock. DB/Redis/port riêng như mục 3.

| # | Lệnh | Kết quả | Log |
| :--- | :--- | :--- | :--- |
| 1 | `mvn -f plugins/sdk/pom.xml test` | **58/58 PASS**, 0 fail/error/skip; gồm Direct 16/16, MinIO backup/restore 2/2, health 5/5, dual-mode 8/8 | `S21-035_01_sdk_tests.log` |
| 2 | `mvn -f plugins/pom.xml -B -ntp -pl catalog,organization,in-app-notification,employee,workflow,form,attendance,document-template,office-webapp test` | **282/282 PASS**: catalog 28, in-app-notification 3, organization 5, employee 48, form 25, workflow 8, attendance 120, office-webapp 29, document-template 16 | `S21-035_02_plugin_tests.log` |
| 3 | Core targeted 13 lớp (`PluginDataGatewayTest`, `PluginDataProtocolRetirementTest`, `PluginDataProtocolRetiredSwitchTest`, `OnpremInProcessRegressionTest`, `PluginDbDataAccessModeApiTest`, `CrossPluginWriteOutboxTest`, `CrossPluginWriteConsumerTest`, `CrossPluginWriteInternalResourceTest`, `PluginRuntimeGatewayLegacyEntityWriteTest`, `PluginInternalCommandPathsTest`, `PluginRuntimeDispatchOnlyHttpTest`, `PluginInProcessDispatchOnlyHttpTest`, `CrossPluginWriteAckTimeoutTest`) — HTTP 18081/gRPC 19001/Redis index 4 | **84/84 PASS**, 0 fail/error/skip | `S21-035_03_core_targeted.log` |
| 4 | `PluginDbObservabilityAndPlatformAuditTest` — HTTP 18082/19002/Redis index 6 | **3/3 PASS** (Prometheus metric, `PLATFORM_ACCESS` audit + metric, Core-read log sink) | `S21-035_11_observability.log` |
| 5 | `powershell -File scripts/qa/s21/run_q13_backup_restore_health_e2e.ps1` | **Q13_E2E_RESULT=PASS**, exit 0: health push/stale, backup DBA gate → MinIO → verify, drill restore, production restore + contract view reprovision | `S21-035_09_q13_e2e.log` |
| 6 | `powershell -File scripts/qa/s21/run_t21_3container_e2e.ps1` | **T21_3CONTAINER_E2E_RESULT=PASS**, exit 0 (lần chạy sạch sau 2 lần cold-start timeout `form.insert` — OBS-08): T21-11 outbox→Kafka→dispatch→employee DB/settlement/replay; T21-08(a/b/c); M-10/M-11 | `S21-035_10d_t21_clean.log`; lần fail `S21-035_10`/`10b`/`10c` |
| 7 | BUG-328: `DocumentTemplateTenantRlsRoleBindingPostgresTest` + probe DB clone | **6/6 PASS** trong module run; V1.0.2 checksum khớp `plugin.json`; 16/16 policy `public.op_plugin_tenant()`; DIRECT bound role không GUC = **6 row (3 ACTIVE)**, GUC spoof vẫn 6 row, unbound role 0 row | `S21-035_02_plugin_tests.log`; `S21-035_05_bug328_direct_parity.log` |
| 8 | BUG-329: Core boot trên clone tenant cũ (`openerp_qa_s21_15_upgrade`) | **FAIL upgrade**: `PLUGIN_MIGRATION_CHECKSUM_MISMATCH: 1.0.1`; `PluginSchemaBootstrap skipped document-template`; V1.0.2 không áp dụng; policy vẫn legacy GUC | `S21-035_07_upgrade_checksum.log`; `BUG-329` |
| 9 | Manifest/contract/legacy call-site audit | 9/9 `plugin.json` schema 2.1 `database.access=DIRECT`; 10 contract view `api_*_v`; `LEGACY_NAMED_QUERY_CALL_SITES=0` trên 9 plugin; PII allowlist A2 có trong manifest | §4.5 (script QA) |
| 10 | T21-15/M-12 Phương án B | `ack-timeout-seconds=1800` > budget `1055s`; startup fail-closed `validateBudgetOrThrow`; `CrossPluginWriteAckTimeoutTest` 5/5 (budget fail-closed, late conflict, fresh not settled, DLQ code); residual hẹp CONF 1.3 A1, không mở `LATE_APPLIED` | `S21-035_03_core_targeted.log`; `src/backend/.../CrossPluginWriteAckTimeoutService.java` |
| 11 | Browser dual-mode | Desktop 1440×900 + Mobile 390×844; 0 page/console error; overflow 0; ảnh 14–24 nhúng §5 F-07b | `S21-035_00…10_*.png` |

Tổng automated 1.5: **427 test PASS** (58 SDK + 282 plugin + 84 Core + 3 observability), 0 failure/error/skip, cộng Q13 + T21 harness PASS.

**T21-01…15 — retest 1.5:**

| T21 | Kịch bản | Test đã chạy (1.5) | Kết quả |
| :--- | :--- | :--- | :--- |
| T21-01 | Form submit happy path, target row một lần | T21 harness T21-11: employee_rows=1, inbox=1, settlement=1; form read-repair OK | **Pass** |
| T21-02 | Duplicate submit/event/redelivery | T21-11 replay 0 duplicate; T21-08(b) PROXY↔OUTBOX cùng `(tenant,idempotency_key)` 0 trùng; `CrossPluginWriteOutboxTest` 7/7, `CrossPluginWriteConsumerTest` 9/9 | **Pass** |
| T21-03 | Target validation 422 | `CrossPluginWriteConsumerTest` terminal business rejection; employee/catalog applier 422/rollback | **Pass** |
| T21-04 | Target 5xx/timeout retry/backoff/DLQ | `CrossPluginWriteConsumerTest` retry/DLQ; `CrossPluginWriteAckTimeoutTest` DLQ code | **Pass** |
| T21-05 | Không handler/không active | `CrossPluginWriteConsumerTest`; `PluginInProcessDispatchOnlyHttpTest` | **Pass** |
| T21-06 | Ack timeout, một settlement, late 409 | `CrossPluginWriteAckTimeoutTest` 5/5 (expired settle once, applied not timed out, late conflict) | **Pass** |
| T21-07 | Tenant A/B, key isolation | `CrossPluginWriteInternalResourceTest` 16/16 (spoof/settlement); harness tenant B | **Pass** |
| T21-08 | Proxy rollback `PROXY`, target legacy | T21 harness (a) Core proxy → `/api/v1/employee/internal/entity-write` 200 + row; (b) idempotent PROXY↔OUTBOX; (c) retired=true → 410 cả Core + employee | **Pass** |
| T21-09 | PII/log/at-rest | Secret/PII scan 1.5: 0 match; audit không value; T21-11 response không lộ record | **Pass** (residual encryption/retention S-32) |
| T21-10 | Status API PENDING/APPLIED/FAILED/NOT_FOUND/DLQ | `CrossPluginWriteInternalResourceTest`/`CrossPluginWriteStatusApiTest` (1.4) + T21-11 status OK | **Pass** |
| T21-11 | SaaS target container applier | **T21-11 container thật**: form OUTBOX → Kafka → Core dispatch RS256 `aud=plugin-dispatch` → employee container → DB + settlement + replay | **Pass** |
| T21-12 | DLQ topic thật | T21 harness Kafka thật + `CrossPluginWriteAckTimeoutTest` DLQ code; S21-034 `CrossPluginWriteKafkaTest` 2/2 (đối soát) | **Pass** |
| T21-13 | M-10 negative exposure | T21 harness M-10: public runtime → 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN`; Core targeted `PluginInternalCommandPathsTest` 6/6 + dispatch-only 2/2 + in-process 3/3 | **Pass** |
| T21-14 | M-11 producer/field authorization | T21 harness M-11: field ngoài allowlist → 403 `CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN`, 0 write; employee/catalog 48/48 + 28/28 | **Pass** |
| T21-15 | M-12 late success | `ack-timeout=1800s` > budget 1055s, startup fail-closed, test 5/5; residual hẹp CONF 1.3 A1 (ops replay, không `LATE_APPLIED`) | **Pass (residual hẹp A1)** |

Kết quả: **15 Pass / 0 Fail / 0 Blocked**. Tuy nhiên AC-S21-13 vẫn **Blocked** vì đường upgrade tenant cũ không áp V1.0.2 (BUG-329), không phải vì T21.

**BUG-328 — kết luận 1.5:** cơ chế V1.0.2 đúng trên fresh DB/test và DB parity (6 row/3 ACTIVE, GUC inert, unbound fail-closed). Trạng thái **Fixed — In Review**, **chưa Resolved toàn phần** vì upgrade tenant cũ bị BUG-329 chặn; QA không tuyên bố Pass cho AC-S21-13/06.

### 4.6. QA retest 1.6 — BUG-329 upgrade, BUG-328 DIRECT parity, fresh install, Core targeted, T21 (2026-12-14)

**Mục tiêu:** retest độc lập đúng điểm FAIL của 1.5 sau W9 (`HANDOFF-S21-039`), không dùng log PASS cũ thay retest. PostgreSQL 16.16/Redis 7.2/Kafka 7.6.0 thật; không H2/mock. Baseline `feat/sprint-21-plugin-direct-db` `bd8b9f4b` + working tree W9.

| # | Lệnh/kiểm chứng | Kết quả | Log |
| :--- | :--- | :--- | :--- |
| 1 | Clone DB tenant cũ: `CREATE DATABASE openerp_qa_s21_16_upgrade TEMPLATE openerp_s21v11r2`; xác nhận pre-state | **PASS** — history `1.0.0`, `1.0.1 = sha256:28ef…`; 16 policy total / **0** `op_plugin_tenant` / **16** legacy `current_setting`; 6 template row (3 ACTIVE) | `S21-040_01` |
| 2 | Boot Core hiện hành trên clone (`QUARKUS_FLYWAY_OUT_OF_ORDER=true`, HTTP 18091/gRPC 19091, Redis 5, `OPENERP_PLUGIN_RUNTIME_MODE=inprocess` + current bundle manifest) | **PASS** — Flyway áp V11.0.5; `PLUGIN_CATALOG_SEED_OK bundle=1.0.0 plugins=9`; `Plugin migrations: document-template@1.0.0 applied 1 migration(s)`; `Plugin schema ready`; **0** `PLUGIN_MIGRATION_CHECKSUM_MISMATCH`; không skip document-template | `S21-040_01` |
| 3 | Post-state upgrade | **PASS** — history `1.0.0/1.0.1=28ef/1.0.2=34ea`; **16/16** policy `public.op_plugin_tenant()`, **0** legacy GUC; manifest `plugin_versions` 1.0.0 refresh có đủ `1.0.0/1.0.1/1.0.2` đúng checksum | `S21-040_01` |
| 4 | DIRECT parity trên tenant upgrade: role binding ACTIVE (`pdb_815326cf_f820cca3_g00000001`, LOGIN/INHERIT/NOBYPASSRLS) không set GUC | **PASS** — 6 row/3 ACTIVE; `plg_doctpl_template_versions` 8 row; GUC spoof `app.tenant_id`/`app.current_tenant_id` vẫn 6 row/3 ACTIVE; chỉ thấy tenant `815326cf`; unbound role (cùng `_app` grant, không binding) **0 row** kể cả khi spoof GUC. Lưu ý: binding kế thừa từ W5-A đã hết `valid_until` (10:42 local) nên QA refresh TTL trên clone disposable; trước refresh hàm trả NULL/fail-closed đúng thiết kế | `S21-040_02` |
| 5 | Fresh install document-template qua Core executor, GUC tenant **không set** + grant tối thiểu | **PASS** — `[S21-039] fresh install PASS … guc=<unset>`; seed 2 template/2 version; 16 policy `op_plugin_tenant()`; provisioner login chain PASS; `information_schema.role_column_grants` chỉ `id|SELECT` cho `openerp_migrator`/`openerp_provisioner`/owner (provisioner grantable YES), **0** table grant, không cột khác | `S21-040_04`, `S21-040_05` |
| 6 | `mvn -f plugins/pom.xml -B -ntp -pl document-template test` | **PASS** — 16/16, 0 failure/error/skip, exit 0 | `S21-040_03` |
| 7 | Core targeted 8 lớp: `PluginMigrationExecutorTest`, `DocumentTemplateUpgradeImmutableMigrationPgTest`, `PluginDataGatewayTest`, `PluginDataProtocolRetiredSwitchTest`, `OnpremInProcessRegressionTest`, `PluginRuntimeGatewayLegacyEntityWriteTest`, `PluginMigrationLifecycleTest`, `PluginProvisionerChainPgTest` | **PASS** — 41/41, 0 failure/error/skip, exit 0 (PostgreSQL/Redis thật, HTTP 18081/gRPC 19001/Redis 4) | `S21-040_04` |
| 8 | `powershell -File scripts/qa/s21/run_t21_3container_e2e.ps1` | **PASS** — `T21_3CONTAINER_E2E_RESULT=PASS`, exit 0; cleanup 3 container + DB disposable | `S21-040_06` |
| 9 | Secret/PII scan log mới | **PASS** — 0 match trên 8 log + bundle manifest (chỉ in số đếm) | `S21-040_07` |
| 10 | UI/browser | **Giữ nguyên bằng chứng 1.5** — UI không đổi trong W9 (chỉ migration/manifest/Core DB grant + executor); 11 ảnh 1.5 vẫn là bằng chứng hiện hành, không chụp lại | Ảnh 14–24 |

**T21-01…15 — retest 1.6:**

| T21 | Kịch bản | Bằng chứng 1.6 / trạng thái | Kết quả |
| :--- | :--- | :--- | :--- |
| T21-01 | Form submit happy path, target row một lần | T21 harness 1.6: form OUTBOX → Kafka → employee, `employee_rows=1`, inbox=1, settlement=1 | **Pass** |
| T21-02 | Duplicate submit/event/redelivery | T21 harness replay vẫn 1 row; T21-08(b) PROXY↔OUTBOX 0 trùng; `PluginDataGatewayTest` PASS | **Pass** |
| T21-03 | Target validation 422 | Không đổi code W9; giữ 1.5 `CrossPluginWriteConsumerTest` terminal rejection | **Pass** |
| T21-04 | Target 5xx/timeout retry/backoff/DLQ | Không đổi code W9; giữ 1.5 consumer retry/DLQ + `CrossPluginWriteAckTimeoutTest` | **Pass** |
| T21-05 | Không handler/không active | Không đổi code W9; giữ 1.5 consumer/in-process evidence | **Pass** |
| T21-06 | Ack timeout, một settlement, late 409 | Không đổi code W9; giữ 1.5 `CrossPluginWriteAckTimeoutTest` 5/5 | **Pass** |
| T21-07 | Tenant A/B, key isolation | T21 harness cross-tenant path + `PluginDataGatewayTest` 1.6 | **Pass** |
| T21-08 | Proxy rollback `PROXY`, target legacy | T21 harness 1.6 (a) PROXY 200 + row; (b) PROXY↔OUTBOX idempotent; (c) retired=true → Core/employee 410 | **Pass** |
| T21-09 | PII/log/at-rest | Secret/PII scan 1.6 = 0; response không lộ record; giữ residual encryption/retention S-32 | **Pass** |
| T21-10 | Status API PENDING/APPLIED/FAILED/NOT_FOUND/DLQ | T21 harness 1.6 settlement/status OK; giữ 1.5 status API evidence | **Pass** |
| T21-11 | SaaS target container applier | T21 harness 1.6 container thật end-to-end PASS | **Pass** |
| T21-12 | DLQ topic thật | T21 harness 1.6 Kafka thật; giữ 1.5 `CrossPluginWriteKafkaTest` 2/2 | **Pass** |
| T21-13 | M-10 negative exposure | T21 harness 1.6: public runtime → 403 `PLUGIN_RUNTIME_PATH_FORBIDDEN`; `PluginRuntimeGatewayLegacyEntityWriteTest` PASS | **Pass** |
| T21-14 | M-11 producer/field authorization | T21 harness 1.6: field ngoài allowlist → 403 `CROSS_PLUGIN_WRITE_FIELD_FORBIDDEN`, 0 write | **Pass** |
| T21-15 | M-12 late success | Không đổi code W9; giữ 1.5 `ack-timeout=1800s` > budget, startup fail-closed, 5/5 | **Pass (residual hẹp A1)** |

Kết quả: **15 Pass / 0 Fail / 0 Blocked**.

**BUG-328 — kết luận 1.6:** trên tenant nâng cấp thật, V1.0.2 đã áp dụng; 16/16 policy `op_plugin_tenant()`; bound role không GUC đọc 6 row/3 ACTIVE, GUC spoof inert, unbound 0 row. Fresh install 16/16. **QA verdict: Resolved** (đề nghị PM/Dev cập nhật trạng thái file bug; QA không sửa `07_items`).

**BUG-329 — kết luận 1.6:** `V1.0.1` byte-identical `28ef…`; clone tenant cũ boot Core hiện hành áp đúng V1.0.2, **0 checksum mismatch**, bootstrap không skip; V11.0.5 grant chỉ `SELECT(id)`. **QA verdict: Resolved**.

**Ghi chú manifest refresh (OBS-09):** clone DB kế thừa `plugin_versions.manifest` cũ còn checksum `a704…`; nếu boot ở `runtime.mode=container` (không chạy `OnpremPluginCatalogSeeder`) thì executor vẫn fail-closed vì manifest DB chưa refresh. Trong mô hình onprem (`runtime.mode=inprocess`, `application.properties` của backend-bundle) seeder refresh manifest từ bundle trước bootstrap — đã chứng minh bằng `PLUGIN_CATALOG_SEED_OK` rồi mới áp V1.0.2. Đây là điều kiện vận hành cần giữ, không phải lỗi sản phẩm; ghi OBS-09.

**Giới hạn 1.6:** không chạy lại toàn bộ 427 test của 1.5 (SDK/9 plugin/Core đầy đủ/observability) vì W9 chỉ đổi document-template migration/manifest + Core grant/executor; đã chạy document-template 16/16 + Core targeted 41/41 + T21. HTTP DIRECT endpoint `GET /api/v1/doctpl/templates` trên cụm 9 plugin chưa chạy lại (parity chứng minh ở DB/role thật); PgBouncer/replica/DEDICATED/encryption at-rest vẫn residual như 1.5.

## 5. Kiểm thử theo luồng sử dụng

### F-01 — Plugin nhận credential, DIRECT đọc/ghi, bị thu hồi

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Plugin runtime / lấy credential đúng `(tenant, plugin)`, đọc-ghi schema của mình, bị revoke thì không kết nối mới |
| Tiền điều kiện | Tenant/plugin `ACTIVE`; role `_app/_owner`; DBA settings gate; PostgreSQL 16.16 |
| AC liên quan | AC-S21-01, 05, 08, 10, 17 |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế |
| :--- | :--- | :--- | :--- |
| 1 | Issue trước DBA settings | 503 `PLUGIN_DB_LOG_SETTINGS_PENDING`; role NOLOGIN; binding PENDING; audit | Đúng; `PluginDbCredentialLifecycleTest.issueWaitsForDbaSettingsThenActivates` PASS |
| 2 | DBA settings APPLIED rồi issue | Descriptor 1.0; role LOGIN; `no-store`; secret redacted | Đúng; `issueEndpointIsNoStore` PASS |
| 3 | Kết nối thật bằng credential | `current_user` = role; `search_path` bắt đầu schema plugin; SELECT/INSERT schema mình | Đúng; direct suite `directQueryAndWriteStayInOwnSchema` + lifecycle SELECT PASS |
| 4 | Rotate | Generation mới; cũ ROTATING/grace; secret khác; audit ROTATE | Đúng; `rotationCreatesNewGeneration` PASS |
| 5 | Revoke | Secret xóa; role NOLOGIN/terminate; kết nối mới SQLException; cross-tenant 404 | Đúng; `revokeDeletesSecretAndBlocksNewConnections` PASS |
| 6 | TTL expiry | `expireDue` → EXPIRED, secret xóa, role chặn login; audit EXPIRE | Đúng ở mức service/test; **chưa có scheduler production** — xem OBS-01 mục 8 |

**Bằng chứng:** `evidence/logs/01-credential-secret-settings.log`; `evidence/logs/02-sdk-tests.log`.

### F-02 — Cô lập tenant/plugin, GUC spoof, DDL, injection, quota/timeout

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Plugin tenant A / không đọc-ghi tenant B, không DDL, không injection, không vượt quota |
| Tiền điều kiện | Tenant A/B, schema plugin A/B, role login thật, core_read view, contract view |
| AC liên quan | AC-S21-02, 03, 04, 07, 08, 09, 10 |
| Kết quả | **Pass** — DB/security; AC-S21-04/09 đã Pass tại 1.5 (contract view + observability) và không đổi trong 1.6 |

| # | Thao tác | Kỳ vọng | Thực tế |
| :--- | :--- | :--- | :--- |
| 1 | Role A đọc `core_read.user_scope_v` | Chỉ row tenant A | Đúng; `PluginDbSecurityFailClosedTest.coreReadIsSessionUserScopedAndGucSpoofIsInert` PASS |
| 2 | `SET app.current_tenant_id = B` rồi đọc view | Vẫn chỉ A | Đúng; GUC spoof inert (S21A06) |
| 3 | Role A đọc base table Core/control plane/schema B | `permission denied`/0 row | Đúng; `coreBaseTablesControlPlaneAndOtherTenantAreDenied` + S21A07 PASS |
| 4 | DDL/CREATE SCHEMA/CREATE DATABASE/SET ROLE/SET SESSION AUTHORIZATION | `42501`/denied | Đúng; Package E `EXPECTED_DENIED_OK` + S21A15 |
| 5 | Injection `' OR 1=1 --` qua prepared statement | Không đổi kết quả; update 0 row | Đúng; direct suite `parameterizedQueryBlocksInjection` PASS |
| 6 | max_rows=1, statement timeout 200ms, pool max 1 | `ROW_LIMIT_EXCEEDED`, `TIMEOUT`, `QUOTA_EXCEEDED` | Đúng; `02-sdk-tests.log` |
| 7 | Primary/replica/read-after-write | Ghi primary; đọc primary trong cửa sổ; sau cửa sổ replica; replica fail fallback | Đúng; direct suite 16/16 |
| 8 | Contract view | `security_barrier`, owner `openerp_meta`, consumer `_app`, revoke, rotation stable | Đúng; `PluginDbContractViewServiceTest` 5/5 PASS |
| 9 | Retest BUG-326: tenant/plugin spoof qua cross-plugin write | 403 + audit DENY + không outbox/settlement cho tenant giả | Đúng; `CrossPluginWriteInternalResourceTest` 14/14 PASS, `19-bug326-retest.log`; §4.3 |

**Bằng chứng:** `evidence/logs/03-package-e-db-checks.log`, `04-security-contract-view.log`, `07-wave1-db-checks.log`, `02-sdk-tests.log`, `19-bug326-retest.log`.

### F-03 — Migration ownership, checksum, lock, rollback, proof gate

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Core/Platform / tạo schema/role/history, chạy migration một writer, chặn checksum sai/destructive thiếu proof |
| Tiền điều kiện | `openerp_provisioner`, `openerp_migrator`, `<schema>_owner`, V10.0.0 + V11.0.0–3 |
| AC liên quan | AC-S21-06, 07, 12 |
| Kết quả | **Pass** — cơ chế migration/checksum/lock/rollback Pass; retest 1.6 upgrade tenant cũ Pass (V1.0.2 áp dụng, 0 mismatch, 16/16 policy), fresh install GUC unset + grant tối thiểu |

| # | Thao tác | Kỳ vọng | Thực tế |
| :--- | :--- | :--- | :--- |
| 1 | Provisioner login thật (host scram) + `SET LOCAL ROLE migrator → owner` | DDL thành công, owner đúng, `search_path=pg_catalog`, audit `MIGRATION_ROLE_USED` | Đúng; S21A13 + `PluginProvisionerChainPgTest` PASS |
| 2 | Role attributes | meta/migrator/control/verifier NOLOGIN; provisioner LOGIN; không super/bypass/createdb | Đúng; S21A01 |
| 3 | Checksum/version trùng; advisory lock | `PLUGIN_MIGRATION_CHECKSUM_MISMATCH`; `LOCK_TIMEOUT` một writer | Đúng; QA rerun 16/16 (`18-migration-lifecycle.log`) |
| 4 | Rollback file/checksum | Bảng drop; history ROLLED_BACK; rollback lần 2 UNAPPLIED | Đúng; `rollbackUsesDeclaredFileChecksumAndKeepsHistory` PASS |
| 5 | Destructive thiếu proof | `PLUGIN_DB_BACKUP_PROOF_REQUIRED`; không DDL; audit | Đúng; `destructiveMigrationFailsClosedWithoutBackupProofGate` PASS |
| 6 | Install/upgrade 9 plugin qua API + backup plugin cung cấp | E2E đầy đủ; migration đã áp không đổi checksum | **Pass (1.6)** — fresh install document-template GUC unset PASS; upgrade tenant cũ history `28ef…` áp V1.0.2, 0 mismatch, 16/16 policy `op_plugin_tenant()`, DIRECT 6 row/3 ACTIVE; grant chỉ `SELECT(id)` (`S21-040_01/02/04/05`) |

**Bằng chứng:** `evidence/logs/07-wave1-db-checks.log`, `evidence/logs/13-manifest-tests.log`, `evidence/logs/18-migration-lifecycle.log`, `evidence/logs/01-credential-secret-settings.log`.

### F-04 — Backup, proof gate, restore drill/production, health

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Plugin team + Core ops / backup → verify → proof token → restore drill/production; health aggregate |
| Tiền điều kiện | Backup run, artifact filesystem, key/attestation, drill DB pre-provisioned, contract view `api_*_v` |
| AC liên quan | AC-S21-11, 12, 14 |
| Kết quả | **Pass** — Q13 E2E 1.5 (Core container + PG16 + MinIO) và SDK plugin-side client Pass |

| # | Thao tác | Kỳ vọng | Thực tế |
| :--- | :--- | :--- | :--- |
| 1 | Backup complete + verifier HEAD/checksum/size/key | `VERIFIED`; fake checksum/metadata bị chặn; không token | Đúng; `PluginDbBackupProofPgTest` 7/7 PASS |
| 2 | Proof token one-time/TTL/scope; mutation/key revoke/fingerprint/stale/retention | `_TOKEN_*`, `_CHECKSUM_MISMATCH`, `_UNVERIFIABLE`, `_STALE`, `_EXPIRED`; DDL blocked | Đúng; cùng test |
| 3 | Drill pre-provisioned `--role=<owner> --schema` không `--clean` | 4 row; owner `_owner`; fingerprint; `DROP ROLE prs_*` rc=0; drill DB drop | Đúng; `PluginDbRestorePgTest#drillRestoresAndCleansUp` PASS |
| 4 | Production có contract view: drop `api_*_v` → restore `--clean --if-exists --schema` → reprovision/re-grant | exit 0; schema OID unchanged; 4 row; view owner `openerp_meta`; consumer 4 row; audit | Đúng; `productionRestoreReprovisionsContractViewAndGrants` PASS |
| 5 | DB drill thiếu | 503 `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`, không mở run | Đúng; `missingDrillDatabaseFailsClosed` PASS |
| 6 | Health fresh/stale/spoof | UP/UNKNOWN; tenant A không ghi B; stale report 409 | Đúng; `PluginDbHealthPgTest` 3/3 PASS |
| 7 | Plugin runtime tự chạy `pg_dump`/`pg_restore`/health; 9 plugin thật | Có client plugin + evidence runtime | **Pass (Q13)** — SDK `PluginDbBackupRestoreMinioIntegrationTest` 2/2 + health 5/5; Q13 E2E MinIO S3 + drill/production restore + contract view reprovision PASS; retention/rotation do ops (residual) |

**Bằng chứng:** `evidence/logs/05-backup-restore-health.log` (13/13 PASS).

Trích log:

```text
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0 -- PluginDbRestorePgTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0 -- PluginDbBackupProofPgTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0 -- PluginDbHealthPgTest
[INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

### F-05 — Dual-mode, rollout 9 plugin, event/outbox Kafka

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Ops/plugin / chuyển từng plugin GATEWAY→DIRECT/SHADOW_READ, rollback; cross-plugin write qua Kafka, không ghi trực tiếp |
| Tiền điều kiện | SDK facade, `plugin.data.mode`, kill switch, outbox/retry, Kafka thật, 9 manifest 2.1 |
| AC liên quan | AC-S21-13, 17 |
| Kết quả | **Pass (1.6)** — T21-01…15 Pass; T21-11 container thật + T21-08 S-30/410 PASS; retirement/regression Pass; upgrade tenant cũ áp V1.0.2 → document-template DIRECT parity 6 row/3 ACTIVE, unbound 0 row; **9/9 DIRECT đạt trên cả fresh install và đường nâng cấp** |

| # | Thao tác | Kỳ vọng | Thực tế |
| :--- | :--- | :--- | :--- |
| 1 | Facade GATEWAY/DIRECT/SHADOW_READ, kill switch, invalid mode | Chọn đúng; kill switch ép GATEWAY; shadow luôn trả gateway; write chỉ gateway | Đúng; `PluginDataFacadeTest` 7/7 PASS |
| 2 | Shadow mismatch/fallback | Log count/hash, không row value/secret; fallback gateway | Đúng ở unit; **E2E Core gateway thật Not Run** |
| 3 | 9 plugin manifest 2.1 + package | 9/9 `quarkus-run.jar`; validator fail-closed contract thiếu | Đúng; `11-plugin-package.log` + 18/18 manifest test |
| 4 | CLI rollout dry-run/preflight | Chặn SHADOW_READ/DIRECT thiếu evidence | Đúng; CLI 15/15 PASS |
| 5 | Outbox → Kafka → consumer applied/failed, duplicate suppression, retry/DLQ | 27/27 test PG/Redis/Kafka thật; duplicate suppressed; DLQ state; tenant isolation | Đúng; `09-eventhub-kafka.log` |
| 6 | R3 retirement gate + inventory | DIRECT bị chặn gRPC `PLUGIN_DATA_PROTOCOL_RETIRED`/410 `ENTITY_WRITE_PROXY_RETIRED`; GATEWAY không bị chặn nhầm; global switch; kill switch rollback | Đúng; QA rerun 27/27 PASS (`16-r3-retirement-regression.log`) |
| 7 | R3 regression SaaS/in-process/outbox/RLS | Tenant A/B, in-process token tenant, spoof header không ghi đè, outbox RLS/retry/DLQ, duplicate | Đúng; QA rerun 30/30 PASS (`17-r3-outbox-rls.log`) |
| 8 | Bật DIRECT 9 plugin thật + bỏ gRPC/Proxy + form outbox | 9 plugin DIRECT/shadow, gRPC/Proxy retired, form không còn phụ thuộc proxy | **Pass (1.6)** — 9/9 manifest `DIRECT`; W5-A control plane 9/9 + DIRECT runtime 8/9 (`S21-034_03`); T21-11/08 PASS (`S21-040_06`); retirement switch 410/PROTOCOL_RETIRED Pass; **document-template DIRECT trên tenant upgrade đã 6 row/3 ACTIVE** (`S21-040_02`); switch mặc định `false`, rollback đã test |
| 9 | Retest BUG-326: outbox/Kafka/consumer regression | Outbox/Kafka/ack/duplicate/DLQ giữ đúng sau hotfix auth | Đúng; 30/30 core + 2/2 Kafka/OutboxDisabled PASS (`19-`/`21-bug326-*`); §4.3 |
| 10 | Retest 1.4 — T21-13 M-10 dispatch-only | Path `internal-entity-write` 403 trước auth qua gateway/in-process gate; dispatch token đúng claim/TTL | Đúng; 79/79 Core + 2/2 Kafka + 80 plugin PASS; gateway 2/2, in-process 2/2, path 5/5, token 2/2; §4.4 |
| 11 | Retest 1.4 — T21-14 M-11 producer/field | Producer/field ngoài `cross_plugin_writes` 403 + audit DENY; target không silent-skip | Đúng; `producerWithoutManifestGrantRejected`, `fieldOutsideManifestAllowlistRejected`; audit không chứa value; employee 39/39, catalog 18/18; §4.4 |
| 12 | Retest 1.4 — BUG-327 route catalog | Catalog/employee mode 200, detail/installations 200, fanout/sync giữ URL | Đúng; `PlatformCatalogRouteTest` 4/4 PASS; **BUG-327 Resolved**; §4.4 |
| 13 | Retest 1.5 — T21 3-container thật | T21-11 outbox→Kafka→dispatch→employee DB/settlement/replay; T21-08 PROXY/OUTBOX idempotent/410; M-10/M-11 | Đúng; `T21_3CONTAINER_E2E_RESULT=PASS` (`S21-035_10d_t21_clean.log`); §4.5 |
| 14 | Retest 1.5 — retirement/protocol | `protocol-retired=true` → `PLUGIN_DATA_PROTOCOL_RETIRED`; `entity-write-proxy-retired=true` → 410; rollback `false` hoạt động; default `false` | Đúng; Core targeted `PluginDataProtocolRetiredSwitchTest` 3/3 + `PluginDataProtocolRetirementTest` 3/3; T21-08(c) 410; §4.5 |
| 15 | Retest 1.6 — upgrade tenant cũ + DIRECT + T21 | Tenant history `28ef…` boot Core hiện hành → V1.0.2, 16/16 policy, DIRECT 6/3; T21 3-container end-to-end | Đúng; `S21-040_01`/`S21-040_02`/`S21-040_06`; §4.6 |

**Bằng chứng:** `evidence/logs/02-sdk-tests.log`, `09-eventhub-kafka.log`, `11-plugin-package.log`, `12-cli-tests.log`, `16-r3-retirement-regression.log`, `17-r3-outbox-rls.log`, `19-bug326-retest.log`, `21-bug326-kafka-retest-clean.log`, `32-qa-s21-1.4-employee-applier.log`, `33-qa-s21-1.4-catalog-applier.log`, `34-qa-s21-1.4-form-producer.log`, `35-qa-s21-1.4-core-crossplugin.log`, `36b-qa-s21-1.4-kafka-dlq-clean.log`, `37-qa-s21-1.4-bug327.log`, `38-qa-s21-1.4-pii-log-scan.log`.

### F-06 — Tài liệu, ADR và rule amendment

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | PM/Dev/QA / docs và rule khớp ADR-003 đã duyệt |
| Tiền điều kiện | ADR-S21-003 0.9 Accepted; AGENTS #24 và `agent_architect.md` §2.7 đã cập nhật; guides mới |
| AC liên quan | AC-S21-15 |
| Kết quả | **Pass** |

| # | Thao tác | Kỳ vọng | Thực tế |
| :--- | :--- | :--- | :--- |
| 1 | Đọc AGENTS #24 | Plugin chỉ direct own schema, Core-read view, Kafka; cấm gRPC/Proxy sau Sprint 21 | Đúng text; `AGENTS.md` dòng 24 |
| 2 | Đọc `agent_architect.md` mục ràng buộc dữ liệu | Khớp ADR-003, không mở quyền tenant | Đúng; mục 2.7 (guardrail 7) |
| 3 | `check-docs` | 0 link gãy, 0 error | Đúng; 51 file, 1860 link, 653 item, 0 error (sau khi thêm TP/TR/BUG) |
| 4 | Guide developer/deployment | Có descriptor/pool/DDL/backup/restore/PgBouncer/residual; UI N/A có lý do | Đúng; file mới trong `docs/08_developer_guides/` và `docs/07_deployment_guides/` |

**Bằng chứng:** `evidence/logs/10-check-docs.log`, `evidence/logs/14-check-docs-after-trtp.log`.

### F-07 — Browser regression Web desktop + Mobile emulation

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Tenant admin / đăng nhập, quản lý plugin, kiểm tra route state, theme, i18n, mobile menu |
| Tiền điều kiện | `openerp-onprem-web` port 8080 healthy; tài khoản admin; 9 plugin đã cài |
| AC liên quan | AC-S21-16 (N/A cho UI Sprint 21); regression UI hiện hữu |
| Kết quả | **Pass (1.5, giữ nguyên bằng chứng 1.6)** — dev web + backend thật; desktop 1440×900 + mobile 390×844; 0 page/console error, overflow 0; 2 touch target <40px, filter không sync URL, i18n key thô ghi OBS-04. W9 không đổi UI (chỉ migration/manifest/Core DB grant + executor) nên 11 ảnh 1.5 tiếp tục là bằng chứng hiện hành; QA không chạy lại browser trong 1.6 |

| # | Thao tác | Kỳ vọng | Thực tế |
| :--- | :--- | :--- | :--- |
| 1 | Login `/login` → dashboard | Vào dashboard, không lỗi trang | Đúng; URL `/dashboard`; `errors` rỗng |
| 2 | `/settings/plugins` + filter "employee" | Lọc còn 1 plugin | Đúng; 1 card; URL **không** đổi filter (OBS-04) |
| 3 | Click employee → detail | URL `/settings/plugins/all/-/20/1/employee/detail`; panel chi tiết | Đúng |
| 4 | F5 | Giữ URL/trạng thái detail | Đúng; URL sau F5 không đổi |
| 5 | Back/Forward | Back về list; Forward về detail | Đúng; URL list ↔ detail |
| 6 | Theme light/dark/system | `html` class đổi; render đúng; không lỗi | Đúng; LIGHT → class ""; DARK → `dark ion-palette-dark`; SYSTEM → "" |
| 7 | i18n vi/en | Nhãn đổi ngôn ngữ | Đúng; H1 "Plugin management" khi EN; quay lại VI |
| 8 | Mobile 390×844 | `scrollWidth <= innerWidth`; menu drawer; touch ≥40px | Overflow 390=390; menu mở; 2 phần tử 26/28px (OBS-04) |
| 9 | `console.error` | 0 | `agent-browser errors` rỗng; console có 11 `[warning]` plugin-host notification-bell, **0 `[error]`** (OBS-04) |

**Bằng chứng ảnh (nhúng đầy đủ):**

![Hình 1 — F-07 — Đăng nhập desktop 1440×900](evidence/screens/10-desktop-login.png)

*Hình 1 — F-07 — Trang đăng nhập desktop 1440×900 trên onprem web; không có page error.*

![Hình 2 — F-07 — Dashboard sau đăng nhập desktop](evidence/screens/01-desktop-dashboard.png)

*Hình 2 — F-07 — Dashboard sau đăng nhập; `scrollWidth=1440`, không overflow.*

![Hình 3 — F-07 — Danh sách plugin, lọc "employee"](evidence/screens/02-desktop-plugin-list-filter.png)

*Hình 3 — F-07 — Lọc còn 1 plugin `employee`; ghi nhận filter không đồng bộ URL (OBS-04).*

![Hình 4 — F-07 — Plugin list light theme](evidence/screens/04-desktop-plugin-list-light.png)

*Hình 4 — F-07 — Plugin list ở theme sáng, desktop 1440×900.*

![Hình 5 — F-07 — Chi tiết plugin light theme](evidence/screens/11-desktop-plugin-detail-light.png)

*Hình 5 — F-07 — Detail panel `employee`, URL giữ trạng thái sau Back/Forward; theme sáng.*

![Hình 6 — F-07 — Chi tiết plugin dark theme](evidence/screens/03-desktop-plugin-detail-route.png)

*Hình 6 — F-07 — Detail panel ở theme tối; ảnh full viewport 1440×900.*

![Hình 7 — F-07 — Đăng nhập mobile 390×844](evidence/screens/12-mobile-login.png)

*Hình 7 — F-07 — Login mobile 390×844; không overflow.*

![Hình 8 — F-07 — Danh sách plugin mobile](evidence/screens/09-mobile-plugin-list.png)

*Hình 8 — F-07 — Plugin list mobile; `scrollWidth=390`; search input 26px (OBS-04).*

![Hình 9 — F-07 — Menu mobile mở](evidence/screens/05-mobile-plugin-list-menu.png)

*Hình 9 — F-07 — Menu mobile mở; có theme/language controls.*

![Hình 10 — F-07 — Mobile theme sáng](evidence/screens/06-mobile-theme-light-menu.png)

*Hình 10 — F-07 — Mobile chọn theme Sáng; `localStorage=openerp_theme=LIGHT`.*

![Hình 11 — F-07 — Mobile theme tối](evidence/screens/07-mobile-theme-dark-menu.png)

*Hình 11 — F-07 — Mobile chọn theme Tối; `html class="dark ion-palette-dark"`.*

![Hình 12 — F-07 — Mobile i18n English](evidence/screens/08-mobile-menu-i18n-en.png)

*Hình 12 — F-07 — Đổi ngôn ngữ sang English; H1 "Plugin management"; quay lại VI sau đó.*

![Hình 13 — F-07 — Chi tiết plugin mobile](evidence/screens/13-mobile-plugin-detail.png)

*Hình 13 — F-07 — Detail plugin mobile 390×844; không overflow.*

### F-07b — Browser regression 1.5 (giữ nguyên bằng chứng 1.6; dev web + backend thật, 2026-12-14)

> **1.6:** W9 không thay đổi UI/frontend (chỉ migration `V1.0.1`/manifest, Core `V11.0.5` grant + `PluginMigrationExecutor`). QA giữ nguyên 11 ảnh desktop/mobile và kết quả console/overflow của 1.5 làm bằng chứng hiện hành; không chạy lại browser trong 1.6.

**Kịch bản:** đăng nhập tenant `Integration Tenant` → dashboard → `/settings/plugins` → lọc `employee` → mở detail drawer → F5/Back/Forward → Escape → theme Sáng/Tối/System → i18n vi/en → viewport mobile 390×844 → menu/drawer/detail.

| Kiểm tra | Kết quả |
| :--- | :--- |
| Desktop 1440×900, overflow | `scrollWidth=1440`, `innerWidth=1440` — Pass |
| Mobile 390×844, overflow | `scrollWidth=390`, `innerWidth=390` — Pass |
| Route state F5/Back/Forward | `/settings/plugins/all/-/20/1/employee/detail` giữ sau F5; Back → list; Forward → detail — Pass |
| Drawer + Escape | Escape đóng drawer, URL về `.../-/list` — Pass |
| Theme | Tối `html.dark ion-palette-dark`/`localStorage=DARK`; Sáng class rỗng/`LIGHT` — Pass |
| i18n | EN → H1 "Plugin management", `html lang=en`; VI quay lại — Pass |
| Console | `agent-browser errors` rỗng; `[error]` = 0; 6 `[warning]` `PLUGIN_HOST_RENDER_ERROR` notification-bell (OBS-04) |
| Touch target mobile | 2 phần tử <40px: nút "Thu gọn menu" 28×28, search input cao 26px (OBS-04) |
| Stable ID | Card/action plugin có `settings-plugins-plugin-marketplace-*`; search input/theme/language chưa có `id` (OBS-04) |
| Zero-Emoji / i18n thô | 0 emoji; nhiều key `PLUGIN_*_NAME/DESCRIPTION` hiển thị thô (OBS-04, UI hiện hữu) |

![Hình 14 — 1.5 — Đăng nhập desktop 1440×900](evidence/screens/S21-035_00_desktop_login.png)

*Hình 14 — 1.5 — Đăng nhập desktop 1440×900 trên dev web; form có `#auth-login-email`/`#auth-login-password`/`#auth-login-submit`.*

![Hình 15 — 1.5 — Dashboard sau đăng nhập](evidence/screens/S21-035_01_desktop_dashboard.png)

*Hình 15 — 1.5 — Dashboard tenant `Integration Tenant`; không page error, `scrollWidth=1440`.*

![Hình 16 — 1.5 — Danh sách 9 plugin desktop](evidence/screens/S21-035_02_desktop_plugin_list.png)

*Hình 16 — 1.5 — Danh sách 9 plugin đã cài; card/action có stable ID.*

![Hình 17 — 1.5 — Lọc employee desktop](evidence/screens/S21-035_03_desktop_plugin_filter_employee.png)

*Hình 17 — 1.5 — Lọc còn 1 card `employee`; URL không đổi (OBS-04).*

![Hình 18 — 1.5 — Drawer detail employee desktop](evidence/screens/S21-035_04_desktop_plugin_detail_employee.png)

*Hình 18 — 1.5 — Drawer detail `employee`, URL `.../employee/detail`; giữ sau F5/Back/Forward.*

![Hình 19 — 1.5 — Theme tối desktop](evidence/screens/S21-035_05_desktop_theme_dark.png)

*Hình 19 — 1.5 — Theme Tối; `html class="dark ion-palette-dark"`.*

![Hình 20 — 1.5 — Theme sáng desktop](evidence/screens/S21-035_06_desktop_theme_light.png)

*Hình 20 — 1.5 — Theme Sáng; `html` class rỗng, `localStorage=DARK→LIGHT`.*

![Hình 21 — 1.5 — i18n English desktop](evidence/screens/S21-035_07_desktop_i18n_en.png)

*Hình 21 — 1.5 — Chuyển English; H1 "Plugin management", `html lang=en`.*

![Hình 22 — 1.5 — Danh sách plugin mobile 390×844](evidence/screens/S21-035_08_mobile_plugin_list.png)

*Hình 22 — 1.5 — Mobile 390×844; `scrollWidth=390`, không overflow.*

![Hình 23 — 1.5 — Menu mobile mở](evidence/screens/S21-035_09_mobile_menu.png)

*Hình 23 — 1.5 — Menu mobile mở; điều hướng + theme/language controls.*

![Hình 24 — 1.5 — Detail plugin mobile](evidence/screens/S21-035_10_mobile_plugin_detail.png)

*Hình 24 — 1.5 — Detail plugin mobile 390×844; không overflow.*

### F-08 (mới 2.0) — Chứng minh ZERO-REST & Entity/Repository type-safe toàn source tree

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Architect + QA / chứng minh không còn kênh REST dữ liệu liên plugin & 100% data access qua Entity/Repository |
| Tiền điều kiện | HEAD `931df4fd` + working tree reopen; source 4 root đầy đủ; script `s21_grep_evidence.sh`; build đã chạy ở dev handoffs |
| AC liên quan | AC-S21-08 (viết lại), AC-S21-13 (viết lại), AC-S21-18, AC-S21-19 |
| Kết quả | **Blocked** (grep/build đạt; live PU PoC V-S21-99 + negative 404/410 chưa) |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | QA tự chạy `bash scripts/qa/s21/s21_grep_evidence.sh` trên working tree | REST data call-site = 0, string-based = 0 | `S21-063_20261214T142708Z`: `DATA_CALLSITE_COUNT=0`, `LOGICAL_DATA_GROUP_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0`, `STRING_BASED_HIT_COUNT=0`. Log 135504Z (trước TASK-645) = 4 call-site → TASK-645 (HANDOFF-064) đã đóng D1/D2/D3 | **Pass** |
| 2 | Đối chiếu deletion list ADR §4.3 + allowlist A1–A9 §5.2 + miễn trừ §5.3 | Mọi `@Path`/path-string nằm đúng nhóm G/K/C/O | classify bucket A1–A9 control, §5.3 infra (MinIO/Vault/OCI/Captcha/S3), A9 device/public/UI edge, deny-pattern constants — `REVIEW_UNCLASSIFIED_COUNT=0` | **Pass** |
| 3 | Negative probe endpoint đã xóa | `404`/`410` | `RemovedRestDataEndpointsTest` 21 case: **14 Fail = 405** (`METHOD_NOT_ALLOWED` từ `WebApplicationExceptionMapper`, áp cho mọi POST/PUT không khớp route kể cả `/this/path/does/not/exist`), 7 Pass. Pre-existing HANDOFF-060 blocker #3 | **Fail** (không ép Pass) |
| 4 | Đếm Entity/Repository 9 plugin | 9/9 có `@Entity`+`PanacheRepositoryBase`, `@PluginEntity`=0 | Tổng **82 @Entity / 59 PanacheRepositoryBase / 82 @RegisterEntity / 0 @PluginEntity**; mỗi plugin >0 entity | **Pass** (đếm) |
| 5 | Build/compile-time proof | build PASS, typed field/signature, registry | Cited: SPI install 3/3 + PoC interleave 3/3 (`S21-054`), tranche A 20 test, B 50 test, C 118+15+26 (`S21-057/058/059`), TASK-640 22 test, TASK-644 5+4 (`S21-060/062`). QA không tự build lại toàn bộ (đã chạy regression 28/28 riêng) | **Pass** (cited) |
| 6 | V-S21-98 executor + V-S21-99 live PU PoC | `TenantContextBridge.withTenant` → đúng `pu-<plugin>`, `SET LOCAL search_path` trong JTA + restore `finally`, interleave 2×2 qua EntityManager/Panache thật, cross-tenant/DDL denial | PoC `PluginSchemaInterleavePostgresTest` dùng **JDBC `DriverManager` + `SET LOCAL`**, KHÔNG qua EntityManager/Panache/`pu-<plugin>`; handoff 058 rủi ro #3 xác nhận "đường EM production chưa chạy"; ADR 1.4 chọn (a) fixed bound-statement catalog, **không tuyên bố mọi query compile-time checked** | **Not Run → Blocked** (owner PM/Dev/QA) |

**Bằng chứng:** `evidence/logs/S21-063_20261214T142708Z_00_baseline.log`, `_00_summary.log`, `_01_rest_data_callsites.log`, `_02_string_based_data_access.log`, `_03_entity_repository_inventory.log`; `evidence/logs/S21-065_01_failclosed_negative.log`; `evidence/logs/S21-054_01_spi_poc_interleave.log`; `S21-046_02_grep_string_based.log`.

> **Ghi chú trung thực ADR 1.4 (a):** executor là fixed bound-statement catalog (tranche A), tranche B dùng `EntityManager.createNativeQuery` với bound param, tranche C dùng SDK `PluginDbClient` typed-JDBC — **không** phải "mọi query compile-time checked" (HQL động vẫn là chuỗi). Entity/repository/PU là framework type thật (`@Entity`/`PanacheRepositoryBase`/`@RegisterEntity`); reviewer `REV-S21-003` 1.4 PASS ở mức design, **không** cấp QA runtime Pass.

### F-09 (mới 2.0) — Ghi primary / đọc replica / fail-closed khi lag lỗi

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Plugin runtime + ops / không âm thầm trả stale, không mất ghi khi replica hỏng |
| Tiền điều kiện | PostgreSQL primary + **replica thật streaming** (QA rebuild volume + pg_basebackup), Redis, cấu hình probe bật |
| AC liên quan | AC-S21-10 (siết) |
| Kết quả | **Blocked** (sample-driven Pass; real WAL-pause injection Fail; ngưỡng O-R21-05 chờ) |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Replica thật | `pg_is_in_recovery()=t`, streaming | QA bật profile `replica`, rebuild volume (base backup cũ mất WAL segment `000000010000000000000092`), `pg_basebackup` lại → `state=streaming`, `replay_lag≈12ms`, `5433` mở, WAL pause/resume hoạt động, resume sạch sau test | **Pass** |
| 2 | Ghi primary / đọc replica / RYW L1+L2+strong | Write→primary, read→replica, trong window đọc primary | `ReplicaFailClosedRoutingTest.cleanReadUsesReplica` + `eligibilityMissesFallBackToPrimary` PASS; L1 `WriteTracker`, L2 `ryw:` Redis, strong header → primary | **Pass** (decision-level) |
| 3 | Fail-closed lag/unknown/stale/missing/unhealthy + 6 code + primary write không mất | HARD_ERROR code đúng, 0 stale, write vẫn commit | `ReplicaFailClosedRoutingTest` **9/9 PASS** (lag>ngưỡng→`PLUGIN_DB_READ_REPLICA_LAG`, UNKNOWN/stale/missing→`_LAG_UNKNOWN`, unhealthy→`_UNAVAILABLE`, eligibility→`_FALLBACK_PRIMARY`, `replicaFailureDoesNotLoseWrites`, `canonicalCodesAndAliases`) | **Pass** |
| 4 | 6 code Java↔TypeScript↔i18n | 6/6 khớp | `PluginDbReadFailureCode.java` 6 code; `shared/enums/plugin-db-read-failure-code.enum.ts` 6 code + i18n map; `web/mobile` `en.json`/`vi.json` 6 key mỗi bản | **Pass** |
| 5 | V-S21-88(a) real WAL pause → lag vượt ngưỡng | `replay_lag > 5s` → `PLUGIN_DB_READ_REPLICA_LAG` | `ReplicaLagProbeIntegrationTest` 4 case: 3 PASS (`primaryExposesReplicationStats`, `unavailableAndRouteFailedCodesAreDistinct`, `missingSampleFailsClosed`), **1 Fail**: `pausedReplicaFailsClosedOnLag` — test insert 200 row **trước** `pg_wal_replay_pause()`, replication sub-second nên mọi row đã replay trước khi pause → `replay_lag` vẫn ~0, assertion `>threshold` fail. Lỗi harness (thứ tự pause/insert), không phải product fail-closed (đã chứng minh ở bước 3) | **Fail** (owner Dev/QA harness) |

**Bằng chứng:** `evidence/logs/S21-065_01_failclosed_negative.log`; `evidence/logs/S21-065_02_replica_lag_injection.log`; `src/backend/target/surefire-reports/TEST-*ReplicaFailClosedRoutingTest.xml`, `TEST-*ReplicaLagProbeIntegrationTest.xml`. Ngưỡng 5s/TTL 2s/probe 1s là **đề xuất chờ O-R21-05**, không dùng làm ngưỡng Pass cuối.

### F-10 (mới 2.0) — Trả lời CÓ/KHÔNG tự scale out

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | SRE / trả lời CÓ/KHÔNG kèm số liệu thật, không bịa |
| Tiền điều kiện | Source review + Kafka thật + workload 2 tenant; ngưỡng O-R21-05 (chưa duyệt) |
| AC liên quan | AC-S21-20 |
| Kết quả | **KHÔNG — chưa chứng minh được (Blocked)** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Stateless + pool per (tenant,plugin) + interleave 2 tenant | 0 tenant state trong singleton; pool bounded/lazy; 0 cross-tenant | `ScaleOutTwoTenantInterleaveTest` **PASS** (120 vòng xen kẽ 2 tenant + platform-scope, `openerp_test_s21rscale`); `TenantJpaContext` chuyển `@RequestScoped` + fallback ThreadLocal restore `finally`; static credential map=0, REST data path=0 | **Pass** |
| 2 | Kafka consumer scale-out 1→N | partitions ≥ consumer, lag giảm/throughput tăng, 0 duplicate | `kafka-topics --describe`: partitions=4; **consumer group `openerp-cross-plugin-write-core` absent → scale 1→N lag/throughput Not Run** | **Not Run** |
| 3 | Load test replica 1→2→4 + số liệu throughput/p95/error-rate + 0 leak + 0 REST lúc scale | Có số liệu thật đối chiếu O-R21-05 | `compose.up.1/2/4` = **NOT RUN** (`--no-compose` / không có image `open-erp/backend:scale`); không có throughput/latency/error-rate thực đo ở N>1; 2 cache plugin-local (`KioskSecurityService`, `OrgDirectoryService`) vẫn **process-local** (cần `quarkus-redis-client` trong `plugins/attendance/pom.xml`, ngoài scope) | **Not Run / Blocked** |
| 4 | Kết luận CÓ/KHÔNG | Một từ + evidence + blocker/owner | **KHÔNG — chưa chứng minh được.** Blocker/owner: (TASK-642) build image `backend:scale` + harness compose + Redis client POM + O-R21-05 ngưỡng; SRE consumer group broker thật; plugin owner 2 cache process-local | **Blocked (KHÔNG)** |

**Bằng chứng:** `evidence/logs/S21-051_scale_harness.log`, `S21-051_scale_harness_result.json`, `S21-051_targeted_test.log` (trong handoff 051); `00_HANDOFF-S21-051_dev_task637.md`. Không có số liệu bịa; ngưỡng N=2/4/lag 5s/TTL 2s đề xuất chờ O-R21-05.

### F-11 (mới 2.1) — Retest cuối B1/B2: Core → plugin receiver gRPC production + zero-REST re-confirm

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA + plugin runtime / chứng minh Core verify & onboarding có receiver gRPC production thật (không in-process stub), luồng dữ liệu đi typed gRPC, không REST hop, trên PostgreSQL thật |
| Tiền điều kiện | HEAD `931df4fd` + working tree có fix TASK-646; `quarkus-grpc` trong POM 2 plugin; PG primary healthy; port random (`forPort(0)`/`test-port=0`); DB disposable do test tạo/xoá |
| AC liên quan | AC-S21-18 (core), B1/B2 (§6.0); không làm thay AC-S21-19/20 |
| Kết quả | **Pass** — 6/6 integration test PASS, grep 0/0/0; **không** kéo AC-19/20 lên Pass |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Kiểm chứng nguồn B1 | `DocumentVerifyGrpcService` = `@GrpcService extends DocumentVerifyServiceImplBase`, `quarkus-grpc` trong `pom.xml`; Core `PublicDocumentVerifyResource` gọi stub typed, không `HttpClient` REST | Có đúng annotation/extends/dep (`pom.xml:72`); Core import `DocumentVerifyServiceGrpc`, `HttpClient` chỉ còn trong Javadoc mô tả đã bỏ; grep REST data call-site=0 | **Pass** |
| 2 | Chạy `DocumentVerifyGrpcReceiverIntegrationTest` trên Netty thật + PG thật | verify token đã ký đọc snapshot trong tenant schema → `valid=true`, `DOCTPL_QR_VERIFY_SUCCESS`; thiếu tenant → `UNAUTHENTICATED`; plugin lạ → `PERMISSION_DENIED` | **3/3 PASS**, 0 fail/error/skip, 29.22s; server Netty `forPort(0)` random port, DB `openerp_test_s21grpc_doctpl` tạo/xoá sạch; log `ERROR ... JTA`/JUL là negative case & harness warning, **không phải test fail** | **Pass** |
| 3 | Kiểm chứng nguồn B2 | `NotificationCommandGrpcService` = `@GrpcService extends NotificationCommandServiceImplBase`, `quarkus-grpc` trong POM; Core `InternalNotificationResource` gọi stub typed, không `gatewayService.forward`/PII HTTP | Có đúng annotation/extends/dep (`pom.xml:62`); Core import `NotificationCommandServiceGrpc`, không path `/onboarding-invite`, `gatewayService.forward`, `HttpClient` trong file | **Pass** |
| 4 | Chạy `NotificationCommandGrpcReceiverIntegrationTest` trên Netty thật + PG thật | `notifyOnboarding` ghi 1 row đúng caller tenant qua Panache `pu-in-app-notification`; assert JDBC trực tiếp; thiếu tenant → `UNAUTHENTICATED`; plugin lạ → `PERMISSION_DENIED` | **3/3 PASS**, 0 fail/error/skip, 22.96s; server Netty `forPort(0)` port 58360; DB `openerp_test_s21grpc_notif` tạo/xoá sạch; tenant schema `tenant_<id8>_in-app-notification` | **Pass** |
| 5 | Re-confirm zero-REST (AC-18) | grep REST data call-site = 0, logical group = 0, unclassified = 0 | `S21-068_20261214T154212Z`: `DATA_CALLSITE_COUNT=0`, `LOGICAL_DATA_GROUP_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0` (+ `STRING_BASED_HIT_COUNT=0`, entity 82/59/82/0) | **Pass** |
| 6 | Kết luận B1/B2 | Không còn High blocker receiver | **B1 Closed, B2 Closed**; 0 Critical/High sản phẩm mở. B3/B4/B5/B6 vẫn Medium (§6.0a). **AC-S21-19/20 không đổi** | **Pass** |

**Bằng chứng:** `evidence/logs/S21-068_20261214T154212Z_00_baseline.log`, `_00_summary.log`, `_01_rest_data_callsites.log`, `_02_string_based_data_access.log`, `_03_entity_repository_inventory.log`, `_04_grpc_receiver_tests.log`; surefire `TEST-*DocumentVerifyGrpcReceiverIntegrationTest.xml` (3/0/0/0) + `TEST-*NotificationCommandGrpcReceiverIntegrationTest.xml` (3/0/0/0); nguồn `plugins/.../grpc/*GrpcService.java`, 2 `pom.xml`, 2 Core resource. **Không ảnh mới** (backend-only, không UI đổi).

### F-12 (mới 3.0) — Chuyển 9 plugin sang typed Entity/Repository + live PU PoC + zero-REST re-confirm

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Architect + 9 plugin + QA / chứng minh mọi data access đi qua `@Entity` + `EntityManager.createQuery`/Panache, không chuỗi bảng-cột, không REST data call-site, live PU PoC thật |
| Tiền điều kiện | HEAD `931df4fd` + working tree có tranche A/B/C typed + B6 + grep labels; PG primary/replica thật, Redis/Kafka; `test-port=0` |
| AC liên quan | AC-S21-08 (viết lại), AC-S21-18, AC-S21-19, V-S21-98/99/100 |
| Kết quả | **Pass** — 241 typed-tests PASS, grep 0/0/0/0/0, PoC 2×2 thật, V-S21-100 restoration |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Tranche A (catalog/organization/in-app-notification) typed | Xoá `CatalogSqlBuilder`/`createNativeQuery`, JPQL field path + bound param | 20/20 PASS; grep 0; `CatalogTypedQueries` 77 query id; `CrossPluginInbox` `@RegisterEntity` (`S21-070_*`) | **Pass** |
| 2 | Tranche B (employee/workflow/form) typed | Xoá `BoundStatement`/`*Statements`, mọi đọc `EntityManager.createQuery`, ghi `persist/flush` | 52/52 PASS, BUILD SUCCESS; grep `createNativeQuery`/`"table"`/`"columns"` = 0/0/0 (`S21-071_00/02`) | **Pass** |
| 3 | Tranche C (attendance/document-template/office-webapp) typed | 77/60/11 operation sang `TypedStatement`/`TypedQueryExecutor`, giữ A2 view + RLS/checksum | 169/169 PASS (123+27+19); grep 0/0/0/0; checksum `28ef…` unchanged; parity 6 row/3 ACTIVE (`S21-072_01/02/03/04`) | **Pass** |
| 4 | Live PU PoC V-S21-98/99 trên 9 PU | `TenantContextBridge.withTenant` → đúng `pu-<plugin>`, `SET LOCAL search_path` trong JTA + restore `finally`, interleave 2×2 qua EM/Panache thật, cross-tenant/DDL denial | **PASS cho cả 3 tranche**: `crossTenantRows=0`, `replayRejected=true failedNotResurrected=true`, `search_path="tenant_<id8>_<plugin>"`, context=null; log `S21-070_*catalog/org/notif_live_pu_poc.log`, `S21-071_01`, `S21-072_03` | **Pass** |
| 5 | Entity Registry / inventory | 9/9 `@Entity`+Repository, `@RegisterEntity`>0, `@PluginEntity`=0 | QA re-run grep: **85 @Entity / 59 PanacheRepositoryBase / 83 @RegisterEntity / 0 @PluginEntity** (`S21-080_*_03`) | **Pass** |
| 6 | V-S21-100 contract restoration (B3) | 4 field public verify restored, test-asserted, không object/endpoint mới | proto `cross_plugin_v1.proto` field 6–9; doctpl **22/22 PASS** gồm `DOCTPL_QR_SOURCE_CANCELLED`/`STALE_MODIFIED`; ADR 1.6 xác nhận restoration (S16 `QrVerifyResultDto`) (`S21-076_09`; ADR §14.1.9.1) | **Pass** |
| 7 | QA tự re-run zero-REST grep (AC-18) | DATA/LOGICAL/UNCLASSIFIED/STRING/EXEMPT = 0 | `S21-063_20261214T182735Z` (file `S21-080_*`): `DATA_CALLSITE_COUNT=0`, `LOGICAL_DATA_GROUP_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0`, `STRING_BASED_HIT_COUNT=0`, `EXEMPT_HIT_COUNT=0`; `DENY_PATTERN_CONTROL_COUNT=16`, `ALLOWLIST_PAYLOAD_FIELD_COUNT=1` (HANDOFF-077) | **Pass** |
| 8 | Đối chiếu retention/deviation | ADR 1.6 option (b) thay (a); REV 1.5 PASS 4/4; không tự tuyên bố "mọi query compile-time checked" | ADR §14.1.8 + §15 row 1.5/1.6; REV-S21-003 1.5; OBS-12 (HQL động vẫn là chuỗi, dùng bound param) | **Pass** |

**Bằng chứng:** `evidence/logs/S21-070_20261214T163352Z_catalog_live_pu_poc.log`, `S21-070_20261214T164429Z_organization_live_pu_poc.log`, `S21-070_20261214T163856Z_in-app-notification_live_pu_poc.log`, `S21-071_20261214T163132Z_00_typed_query_grep.log`, `S21-071_20261214T165426Z_01_live_pu_poc.log`, `S21-071_20261214T170148Z_02_build_verify.log`, `S21-072_20261214T163027Z_{01,02,03,04}*.log`, `S21-076_20261214T173910Z_09_doctpl_verify.log`, `S21-080_20261214T182735Z_{00,01,02,03}*.log`; handoffs 070/071/072/076/077. **Không ảnh mới** (backend-only).

> **Ghi chú trung thực option (b):** không còn "fixed bound-statement catalog" của (a); HQL/JPQL dùng field path + named bound param, input không nối vào query. ADR 1.6/REV 1.5 chốt ở mức design; QA chốt runtime Pass tại bản 3.0 nhờ PoC + 241 test + grep. Không dùng `@Column(name=...)` annotation framework làm bằng chứng vi phạm (ADR §14.1.8.4).

### F-13 (mới 3.0) — Fail-closed primary/replica thật + retired-path 410/404 + contract restoration/token

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Plugin runtime + ops + QA / replica lag fail-closed cóRecovery, retired data path rõ 410/404, public verify shape restored, gRPC service-token fail-closed |
| Tiền điều kiện | PG primary + replica thật (QA rebuild pg_basebackup, streaming), Redis/Kafka, B5/B6/B3/B4 fix, port 0 |
| AC liên quan | AC-S21-10 (siết), AC-S21-13/18 (negative), B3/B4 |
| Kết quả | **Pass** — V-S21-88a 4/4 trên replica thật, retired 30/30, B3 22/22, B4 13/13 + secret 0 |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | 6 code Java↔TS↔i18n | 6/6 khớp | `PluginDbReadFailureCode` 6 code + `plugin-db-read-failure-code.enum.ts` + `en/vi.json` 6 key (HANDOFF-063) | **Pass** |
| 2 | Fail-closed sample-driven | lag/unknown/stale/missing/unhealthy → HARD_ERROR, write không mất | `ReplicaFailClosedRoutingTest` **9/9 PASS** (`S21-065_01`) | **Pass** |
| 3 | V-S21-88a real WAL pause (B5) | pause→insert→observe `lag>5s`→HARD_ERROR `PLUGIN_DB_READ_REPLICA_LAG`→resume→REPLICA_OK | `ReplicaLagProbeIntegrationTest` **4/4 PASS** trên replica thật: `lag_ms=22871`→HARD_ERROR route=WRITE; `lag_ms=79`→REPLICA_OK route=READ; cluster sạch `pg_is_wal_replay_paused()=f` (`S21-075_02/03`) | **Pass** |
| 4 | Read-routing wired (HANDOFF-078) | business GET đọc replica, write primary | `SampleRecordService.list()` qua `ReadQueryExecutor`; smoke `replica_ok_route_read=152`, `primary_fallback=0`; `pg_stat_database.xact_commit` replica +1308 (`S21-078_smoke3_routing_N1.log`) | **Pass** |
| 5 | Retired REST data path (B6) | 410 `ENTITY_WRITE_PROXY_RETIRED` / 404 thay 405 | `RemovedRestDataEndpointsTest` **30/30 PASS** (21 case cũ + 9 retired, không còn 405); allowlist A1–A9 regression 16/16 (`S21-075_01/04`) | **Pass** |
| 6 | B3 public verify shape restored | 4 field đi từ entity thật, warning code không localized text | doctpl 22/22 + backend `PublicDocumentVerifyGrpcTest` 13/13; ADR 1.6 restoration (`S21-076_09/12`) | **Pass** |
| 7 | B4 service-token (KHÔNG mTLS) | no/wrong token denied, valid allowed, log không secret | receiver doctpl 6/6 + notification 5/5; Core blank-token fail-closed 3 ca; secret scan `SCAN_COUNT=65 NONZERO_COUNT=0` (`S21-076_07/09/11/12`); `usePlaintext()` vẫn còn, **không tuyên bố mTLS** (ADR 1.6) | **Pass** |
| 8 | Cross-plugin gRPC/Kafka regression | 0 REST data, outbox A1 M-12 B, SAAS+SINGLE_COMPANY | regression 28/28 + receiver 6/6 + Kafka idempotency 120/120, ack 1800s không auto FAILED→OK (`S21-065_03`; `S21-068_04`; `S21-078_kafka_*`) | **Pass** |

**Bằng chứng:** `evidence/logs/S21-065_01_failclosed_negative.log`, `S21-065_02`, `S21-075_20261214T170422Z_{01,02,03,04}.log`, `S21-076_20261214T173910Z_{07,09,11,12}.log`, `S21-078_smoke3_routing_N1.log`; TS enum/i18n; handoffs 063/075/076/078. **Không ảnh mới.**

### F-14 (mới 3.0) — Trả lời CÓ/KHÔNG tự scale-out (AC-S21-20) — KHÔNG kèm evidence + blocker + owner

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | SRE + QA / trả lời đúng yêu cầu AC: **CÓ/KHÔNG kèm evidence**, nếu KHÔNG nêu điều kiện block + owner; **không bịa số, không ép PASS-vì-scale** |
| Tiền điều kiện | 4 vòng đo thật (S21-051/073/074/078) trên host đơn 8-vCPU; image `backend:scale`; PG primary + replica + PgBouncer + Kafka thật; ngưỡng O-R21-05 chưa duyệt |
| AC liên quan | AC-S21-20 |
| Kết quả | **Pass (answer-requirement đáp ứng)** — câu trả lời là **KHÔNG**, kèm số liệu thật + blocker + owner. **KHÔNG phải hệ thống đã scale** |

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Stateless + pool per (tenant,plugin) + interleave | 0 tenant state trong singleton; pool bounded/lazy; 0 cross-tenant | `ScaleOutTwoTenantInterleaveTest` PASS 120 vòng; static credential map=0, REST data=0 (`S21-051`) | **Pass** |
| 2 | Business-path load 1→N (round 2/3/4) | throughput/p95/error thật, không dùng health-probe | Round 4 `final3`: **36.99 / 28.48 / 20.10 rps** (N=1/2/4), bracket N=1 cuối 35.69; p95 713/495/2324ms; error 14–21% do `lag_sample_missing`; **gain 1→2=0.8x, 2→4=0.71x (ngược chiều)** (`S21-078_final3_business_harness_result.json`) | **Pass** (đo thật; KHÔNG scale) |
| 3 | 0 leak + 0 REST lúc scale | cross_tenant_leak_rows=0, DATA_CALLSITE_COUNT=0 | 0 leak mọi bước/mọi prefix; grep `0/0/0` khi 4 replica chạy (`S21-078_final3_*_rest_grep_summary.log`) | **Pass** |
| 4 | Kafka consumer scale + idempotency | partition ≥ consumer, 0 duplicate | 4 partition; inbox **120/120 id**, 20 phát lại/step → 0 duplicate; throughput 6.87/14.60/12.93 events/s (không đơn điệu) (`S21-078_kafka_*`) | **Pass** |
| 5 | Read-routing thật khi scale | GET ra replica, write primary, auditor | `replica_ok_route_read=1388` (N=1 final3), `xact_commit` replica +1308; HARD_ERROR `lag_sample_missing` vẫn fail-closed (`S21-078_final3_routing_N*.log`) | **Pass** |
| 6 | Kết luận CÓ/KHÔNG + block/owner | 1 từ + evidence + điều kiện block + owner | **KHÔNG trên host đơn 8-vCPU.** Blocker/owner: SRE/PM tách JVM/client/replica sang host riêng + probe/Redis pool; Architect giữ fail-closed `lag_sample_missing` (ADR §7.1.1, **không nới stale/thêm PRIMARY_FALLBACK khi chưa duyệt**); PM/khách hàng chốt O-R21-05 (`S21-078` §3/§4) | **Pass** (answer đầy đủ) |

**Bằng chứng:** `evidence/logs/S21-051_scale_harness.log/.json`, `S21-073_fair_business_harness_result.json`, `S21-074_final_business_harness_result.json`, `S21-078_final3_business_harness_result.json`, `S21-078_final3_business_N{1,2,4}.json`, `S21-078_final3_routing_N*.log`, `S21-078_kafka_kafka_idempotency_scale.log`, `S21-078_cpu_N4.log`; handoffs 051/073/074/078. **Không ảnh mới.**

> **Đọc đúng verdict:** bảng Pass là Pass của **nghĩa vụ trả lời kèm chứng cứ** (CONF 1.4 AC-S21-20), không phải Pass của khả năng scale. Kết quả nghiệp vụ vẫn là **KHÔNG**; không đổi thành CÓ, không bịa throughput, không dùng O-R21-05 làm ngưỡng đã duyệt.

## 6. Defect và ghi nhận

### 6.0. Blocker scope mở lại 2.0 (có owner, không phải bug sản phẩm mới — không tự tạo BUG file)

QA **không tự cấp ID BUG** (PM cấp). Các mục dưới là blocker/ghi nhận cần PM phán quyết; nếu PM xác nhận là defect sản phẩm, PM cấp `BUG-330+` rồi QA tách file riêng. Trạng thái hiện tại: **Open/Blocked**, owner ghi rõ.

| ID | Mức | Blocker | Expected / Actual | Owner / việc tiếp theo |
| :--- | :--- | :--- | :--- | :--- |
| B1 | **High** (runtime luồng verify/onboarding) | `plugins/document-template` **thiếu dependency `quarkus-grpc` và `@GrpcService`** cho `DocumentVerifyServiceImplBase`. `InternalVerifyResource extends DocumentVerifyServiceImplBase` nhưng POM không có `quarkus-grpc`, không có annotation stereotype | Expected: server gRPC production nhận `DocumentVerifyService.Verify`. Actual: Core client (`PublicDocumentVerifyResource`, `localhost:9093` default) **không có receiver production**; test dùng in-process stub | PM giao owner đổi POM + annotate (ngoài write scope HANDOFF-064); QA retest luồng Core→plugin thật |
| B2 | **High** (runtime luồng onboarding) | `plugins/in-app-notification` **không có implementation/receiver `NotificationCommandService`** (`NotifyOnboarding`) | Expected: receiver gRPC production. Actual: employee `OnboardingNotificationClient` có client nhưng head Core-side chưa có server; test dùng in-process | Architect/PM xác nhận item hosting receiver hoặc dùng chung server employee; QA retest |
| B3 | **Medium** (contract) | Public verify response shape đổi theo proto canonical: `VerifyView(valid, document_id, status, code, verified_at_epoch_ms, verified_at)` — **mất** `source_status`, `issued_at`, `masked_fields`, `warnings` | Expected: frontend/contract confirm shape mới. Actual: shape cũ không còn | PM/Architect/frontend xác nhận; QA chốt regression public edge |
| B4 | **Medium** (bảo mật transport) | 3 gRPC client mới dùng `ManagedChannelBuilder.usePlaintext()` (`GrpcDispatchTransport`, `PublicDocumentVerifyResource`, `InternalNotificationResource`) | Expected: mTLS production. Actual: plaintext, chưa cấu hình trust-store/sidecar | PM/Architect: terminate mTLS qua mesh/ingress hoặc cấp config; không tự sửa hạ tầng |
| B5 | **Medium** (test harness QA) | `ReplicaLagProbeIntegrationTest.pausedReplicaFailsClosedOnLag` insert 200 row **trước** `pg_wal_replay_pause()` → replication sub-second replay hết trước khi pause → `replay_lag≈0`, assertion fail | Expected: lag > 5s → fail-closed code. Actual: 1/4 Fail (3 Pass); fail-closed product đã Pass ở `ReplicaFailClosedRoutingTest` 9/9 | Dev/QA sửa thứ tự pause→insert→sleep rồi re-run; không ép Pass |
| B6 | **Medium** (negative endpoint) | 14/21 `RemovedRestDataEndpointsTest` trả **405** thay 404/410 — `WebApplicationExceptionMapper` áp cho mọi POST/PUT không khớp route (pre-existing HANDOFF-060 blocker #3, KẺ CẢ path không tồn tại) | Expected 404/410; Actual 405, nhưng **không có 2xx fallback** (`noSuccessFallback` Pass) → không rò data | PM/Dev quyết map 405→404/410 cho path retired hay chấp nhận 405; QA không tự sửa filter |

> Không có blocker nào ở mức **Critical**. B1/B2 là High nhưng là **residual runtime wiring có owner**, không phải lỗi QA phát hiện mới trong code đã review; theo lệnh work order, QA ghi blocker + báo PM, không tự tạo BUG file khi chưa có ID. Không sign-off khi B1/B2 còn mở. *(Ghi chú này đúng tại bản 2.0; ở 2.1 B1/B2 đã Closed — xem §6.0a.)*

### 6.0a. Trạng thái blocker — cập nhật 2.1 (bảng 6.0 ở trên giữ nguyên)

| ID | Mức (2.0) | Trạng thái 2.1 | Evidence / owner tiếp theo |
| :--- | :--- | :--- | :--- |
| **B1** doc-template receiver | High | **Closed** — `@GrpcService extends DocumentVerifyServiceImplBase`, `quarkus-grpc` có trong POM; test Netty/random port + PG thật **3/3 PASS**; Core client typed gRPC, **không HttpClient REST hop** | `S21-068_..._04`; `DocumentVerifyGrpcReceiverIntegrationTest.xml`; §5 F-11. Owner PM/Architect: xác nhận deviation `exclude-types` legacy class (HANDOFF-066 §3.1) — không chặn QA closure |
| **B2** in-app-notification receiver | High | **Closed** — `@GrpcService extends NotificationCommandServiceImplBase`, `quarkus-grpc` có trong POM; ghi qua Panache `pu-in-app-notification` trong caller tenant, **3/3 PASS**; Core client typed gRPC, **không PII HTTP forward** | `S21-068_..._04`; `NotificationCommandGrpcReceiverIntegrationTest.xml`; §5 F-11 |
| B3 public verify response shape | Medium | **Open (Medium)** — shape `VerifyView` vẫn thiếu `source_status`/`issued_at`/`masked_fields`/`warnings`; không tự đóng | PM/Architect/frontend xác nhận contract; QA chốt regression public edge |
| B4 gRPC `usePlaintext()` chưa mTLS | Medium | **Open (Medium)** — receiver + 3 Core client vẫn plaintext; optional shared-secret token config có sẵn nhưng chưa bật; **không tuyên bố mTLS production** | PM/Architect terminate mTLS qua mesh/ingress hoặc cấp config |
| B5 replica lag harness | Medium | **Open (Medium)** — `pausedReplicaFailsClosedOnLag` vẫn insert trước `pg_wal_replay_pause()` (1/4 Fail); fail-closed product đã Pass 9/9 | Dev/QA sửa thứ tự pause→insert→sleep rồi rerun; không ép Pass |
| B6 negative 405 thay 404/410 | Medium | **Open (Medium)** — 14/21 vẫn 405; `noSuccessFallback` Pass nên không rò data | PM/Dev map 405→404/410 cho path retired hay chấp nhận 405 |

> **Xác nhận 0 Critical/High:** B1/B2 (High) đã Closed ở 2.1; B3–B6 chỉ Medium. BUG-326/327/328/329 giữ **Resolved**; QA **không cấp BUG ID mới**, không có defect sản phẩm Critical/High mới. Dù vậy sprint **vẫn không signable** vì AC-S21-19 `Blocked` và AC-S21-20 `KHÔNG` — hai AC gate này không phải bug nhưng là điều kiện nghiệm thu chưa đạt (xem §10.0).

### 6.0b. Trạng thái blocker/ghi nhận — chốt 3.0 (bảng 6.0/6.0a giữ nguyên)

| ID | Mức (2.0) | Trạng thái chốt 3.0 | Evidence /owner tiếp theo |
| :--- | :--- | :--- | :--- |
| B1 doc-template receiver | High | **Closed** (2.1, giữ) — receiver gRPC production + 6/6 integration test | `S21-068_..._04`; §5 F-11 |
| B2 in-app-notification receiver | High | **Closed** (2.1, giữ) — receiver + Panache ghi caller tenant + 6/6 | `S21-068_..._04`; §5 F-11 |
| B3 public verify response shape | Medium | **Closed — restoration** — 4 field `source_status`/`issued_at`/`masked_fields`/`warnings` khôi phục từ proto canonical, map entity thật, doctpl 22/22 + backend 13/13; ADR 1.6 xác nhận **restoration không phải contract mới** | `S21-076_09/12`; ADR §14.1.9.1; §5 F-12/F-13 |
| B4 gRPC `usePlaintext()` | Medium | **Accepted (có owner)** — service-token `x-service-token` constant-time, fail-closed 2 chiều, secret scan 0; **KHÔNG mTLS**. ADR 1.6 chấp nhận token-only cho scope; **mTLS = backlog hạ tầng có owner PM/SRE**, production phải set 3 env cùng secret | `S21-076_07/09/11/12`; ADR §14.1.9.2; §8.0b |
| B5 replica lag harness | Medium | **Closed** — đúng chiều pause→insert→observe→fail-closed→resume; `ReplicaLagProbeIntegrationTest` **4/4 PASS** trên replica thật, `lag_ms=22871`→HARD_ERROR→`lag_ms=79` recovery | `S21-075_02/03`; §5 F-13 step 3 |
| B6 negative 405 thay 404/410 | Medium | **Closed** — retired data path → `410 ENTITY_WRITE_PROXY_RETIRED`/`404`; `RemovedRestDataEndpointsTest` **30/30 PASS**, allowlist A1–A9 regression 16/16 | `S21-075_01/04`; §5 F-13 step 5 |
| O-R21-05 (ngưỡng scale) | gate ngoài QA | **Pending có owner** PM/khách hàng — QA dùng số liệu thật 4 vòng nhưng **không tự ký ngưỡng**; AC-S21-20 đáp ứng nghĩa vụ trả lời KHÔNG kèm blocker/owner | ADR §8.3; `S21-073/074/078` §5; §5 F-14 |

> **Xác nhận 0 Critical/High và 0 blocker QA gate mở:** BUG-326/327/328/329 giữ **Resolved**; B1/B2/B3/B5/B6 **Closed**; B4 **Accepted có owner** (không còn là blocker QA gate); O-R21-05 là gate PM/khách hàng ngoài thẩm quyền QA. QA **không cấp BUG ID mới**, không có defect sản phẩm Critical/High phát hiện ở 3.0. Các residual/rủi ro vận hành ghi §8.0b (OBS-01…13 lịch sử giữ nguyên).

### 6.1. Bug phải tách file (lịch sử)

| ID | Severity | Mô tả | Expected / Actual | Trạng thái | Owner |
| :--- | :--- | :--- | :--- | :--- | :--- |
| [BUG-326](../07_items/BUG-326_cross_plugin_write_fanout_identity_spoof.md) | **High** | `/api/v1/internal/cross-plugin-writes` tin shared fanout token + header `X-Tenant-Id`/`X-Plugin-Key`; mọi plugin container có token nên giả tenant/plugin nguồn, enqueue ghi chéo tenant | Kỳ vọng: identity từ service JWT/mTLS, không từ header; **thực tế sau hotfix:** chỉ `PLUGIN_SERVICE` JWT là identity; fanout/header spoof → 403 + audit DENY; không outbox tenant giả | **Resolved** — QA retest 2026-12-09 (30/30 core, gồm 14/14 resource; 2/2 Kafka/OutboxDisabled); xem §4.3 | Developer/Architect (TASK-610) |
| [BUG-327](../07_items/BUG-327_platform_catalog_route_shadow.md) | **High** | `PlatformCatalogFanoutResource` literal `/api/v1/platform/plugins/catalog` chiếm subtree, mọi mode/credential/detail/installations của catalog trả 404 | Kỳ vọng: catalog route match như plugin khác; fanout/sync giữ URL. **Thực tế sau fix:** catalog + employee mode 200; detail/installations 200; fanout URL tới service; sync route giữ URL | **Resolved** — QA retest 2026-12-09 (`PlatformCatalogRouteTest` 4/4; §4.4) | Developer (HANDOFF-S21-026) / QA |
| [BUG-328](../07_items/BUG-328_document_template_direct_rls_parity.md) | **High** | document-template DIRECT đọc 0 row do RLS legacy `app.tenant_id`; fix V1.0.2 dùng `public.op_plugin_tenant()` | Kỳ vọng: DIRECT/GATEWAY parity. **Thực tế 1.6:** trên tenant nâng cấp, V1.0.2 áp dụng; 16/16 policy `op_plugin_tenant()`; bound role không GUC 6 row/3 ACTIVE, GUC spoof inert, unbound 0 row; fresh install 16/16 | **Resolved theo QA retest 1.6** — `S21-040_01/02/03/04`; §4.6 (đề nghị PM/Dev cập nhật file bug) | Developer W8 / PM |
| [BUG-329](../07_items/BUG-329_document_template_v101_checksum_upgrade_block.md) | **High** | `V1.0.1__system_seeded_templates.sql` bị sửa nội dung không bump version; checksum `28ef…`→`a704…`; tenant cũ fail `PLUGIN_MIGRATION_CHECKSUM_MISMATCH: 1.0.1`, `PluginSchemaBootstrap` skip document-template, V1.0.2/BUG-328 không áp dụng; policy legacy GUC, DIRECT 0 row | Kỳ vọng: upgrade tenant cũ áp V1.0.2, policy 16 bảng `op_plugin_tenant()`, DIRECT parity. **Thực tế 1.6:** clone history `28ef…` boot Core hiện hành → V1.0.2 áp dụng 1 migration, **0 mismatch**, không skip, 16/16 policy, DIRECT 6/3 | **Resolved theo QA retest 1.6** — `S21-040_01/02/05`; §4.6 (đề nghị PM/Dev cập nhật file bug) | Developer (W9) / PM |

### 6.2. Ghi nhận Medium/Low (không tạo bug file; PM quyết định backlog)

| ID | Mức | Mô tả | Ảnh hưởng / owner |
| :--- | :--- | :--- | :--- |
| OBS-01 | Medium | Không có scheduler production gọi `PluginDbCredentialService.expireDue`/rotation job; `expireDue` chỉ được test gọi. Role hết hạn không được terminate/drop tự động, credential có thể còn `ACTIVE` trong DB; runbook mô tả job không tồn tại | Rủi ro vận hành/role accumulation; owner `sdlc-developer` (TASK-598/619); QA không nâng High vì `VALID UNTIL` vẫn chặn login mới và SDK renew trước hạn |
| OBS-02 | Medium | `PluginDbSettingsJob` khi thiếu DBA identity fallback datasource `openerp_app`; `pendingBindings()` bị RLS trả 0 row nên job **im lặng không làm gì**, không fail-closed/alert | Role PENDING tồn đọng; owner Developer/ops (TASK-619) |
| OBS-03 | Medium | Platform list/rotate/revoke credential chưa ghi audit `PLATFORM_ACCESS`/metric ở application layer (S-20) | Thiếu audit truy cập platform; owner Developer (TASK-604/598); TASK-604 đã ghi Not Run |
| OBS-04 | Medium/Low | UI hiện hữu (ngoài Sprint 21): filter plugin không sync URL; search input/theme/language thiếu `id` ổn định; touch target 26–28px tại mobile; console warning `PLUGIN_HOST_RENDER_ERROR` notification-bell lặp lại; nhiều key `PLUGIN_*_NAME/DESCRIPTION` hiển thị thô, banner "Không thể hiển thị plugin này" | Không thuộc AC-S21-16 (không có UI Sprint 21); owner Frontend/backlog; browser regression 1.5 vẫn Pass với 0 `console.error` |
| OBS-05 | Medium | **`HANDOFF-S21-017` contract alignment chưa có trong working tree:** 401 vẫn trả `UNAUTHORIZED` (thiếu/sai token) và `TENANT_CONTEXT_REQUIRED` (thiếu claim tenant), chưa có `CROSS_PLUGIN_WRITE_SERVICE_TOKEN_REQUIRED`/`_INVALID`/`_TENANT_REQUIRED`; audit DENY vẫn dùng hằng `AUDIT_*_KEY` trong `CrossPluginWriteService`, `CrossPluginWritePayloadKey` chưa có `DECISION`/`REASON`/`CODE`. DES-API 1.0 §3.1 là Draft/NOT READY nên không dùng làm oracle chặn BUG-326; hành vi bảo mật vẫn fail-closed | Lệch hợp đồng/mã lỗi; owner Developer/TASK-610; PM cần reissue/kiểm tra HANDOFF-S21-017 trước khi coi contract aligned; không nâng High vì không tạo lỗ hổng |
| OBS-06 | Medium | **Thứ tự kiểm fanout vs JWT lệch ADR/DES:** ADR-S21-003 1.0 §2.2.4 và DES-API 1.0 §3.1 ghi fanout token **không kèm JWT hợp lệ → 401**, kèm JWT hợp lệ → 403; code kiểm fanout trước khi parse JWT nên mọi request có `X-Plugin-Fanout-Token` (không JWT) trả 403 `_FANOUT_FORBIDDEN` (đúng `HANDOFF-S21-015` và test hiện hành). Bảo mật fail-closed nhưng contract chưa đồng bộ | PM/Architect chốt một thứ tự và cập nhật ADR/DES hoặc work order; QA không tự sửa design |
| OBS-07 | Low | **Test harness Kafka chưa cô lập topic:** lần chạy đầu `CrossPluginWriteKafkaTest` fail `expected: <1> but was: <3>` vì `openerp.events` còn message từ lượt QA trước, consumer `auto-offset-reset=earliest` ghi 2 outbox ack thất bại; `setUp` chỉ dọn DB. Sau khi xóa/tạo lại topic, 2/2 PASS. **1.4 lặp lại:** QA override sang topic `openerp.events.qa14` nhưng assertion DLQ hardcode `openerp.events.dlq` nên fail 1/2; làm sạch topic mặc định rồi chạy lại **2/2 PASS**. Không phải lỗi sản phẩm/BUG-326/327 | Test isolation; owner QA/Dev test; đề nghị dùng topic riêng hoặc dọn topic trước test |
| OBS-08 | Low | **T21 harness cold-start timeout (1.5):** hai lần chạy đầu fail ở `Created form definition via Core Runtime Gateway` do form container gọi Core gRPC `form.insert` trả `DEADLINE_EXCEEDED code=PLUGIN_DATA_GATEWAY_UNAVAILABLE` khi máy đang tải (Core cold start + dev backend/observability). Gọi lại warm thủ công cùng payload trả **200 `FORM_CREATED` trong 4.6s** (`S21-035_10c`); **clean rerun sau khi giải phóng tài nguyên `T21_3CONTAINER_E2E_RESULT=PASS`** (`S21-035_10d`). Không phải lỗi nghiệp vụ đã chứng minh | Test harness readiness/timeout; owner QA/Dev test; đề nghị warm-up hoặc tăng `openerp.plugin.gateway.timeout-seconds` cho harness |
| OBS-09 | Low | **Upgrade cần refresh `plugin_versions.manifest` từ onprem bundle:** clone DB tenant cũ kế thừa manifest `1.0.1` checksum cũ `a704…`; nếu boot Core ở `runtime.mode=container` (không chạy `OnpremPluginCatalogSeeder`) thì executor fail-closed vì manifest DB lệch file `28ef…`. Trong mô hình onprem (`runtime.mode=inprocess` của backend-bundle) seeder refresh manifest trước bootstrap — 1.6 chứng minh `PLUGIN_CATALOG_SEED_OK` rồi mới áp V1.0.2. Không phải lỗi sản phẩm nhưng là điều kiện vận hành/upgrade cần giữ | Owner PM/Dev/ops; ghi runbook nâng cấp: bundle manifest phải là nguồn sự thật và seeder phải chạy trước bootstrap |
| OBS-10 | Medium | **Log PM grep 135504Z vs QA re-run 142708Z:** log grep đầu PM (`S21-063_20261214T135504Z`) ghi `DATA_CALLSITE_COUNT=4` (D1 X8 verify / D2 internal-events / D3 onboarding-invite) — phản ánh working tree **trước** TASK-645. HANDOFF-064 đóng 3 nhóm này sang gRPC/Kafka; QA tự re-run cùng script trên working tree hiện hành → `DATA_CALLSITE_COUNT=0`. Không có mâu thuẫn, chỉ là mốc thời gian | Owner QA/PM; dùng log 142708Z làm bằng chứng hiện hành, giữ 135504Z làm lịch sử |
| OBS-11 | Low | **Script grep quét trên Git Bash in cảnh báo** `sort: cannot read: 197609` / `cut: 197609` do path conversion; log/count/classification vẫn đầy đủ (HANDOFF-064 đã ghi nhận). Không ảnh hưởng số liệu | Owner QA; chạy script trên môi trường chuẩn nếu cần loại cảnh báo |
| OBS-12 | Medium | **Executor ADR 1.4 (a) là bước trung gian:** `@Entity`/`PanacheRepositoryBase`/`@RegisterEntity` là framework type thật, nhưng runtime path của tranche A dùng fixed bound-statement catalog (`CatalogSqlBuilder`/`CatalogPanacheExecutor`), tranche B `EntityManager.createNativeQuery` bound param, tranche C SDK `PluginDbClient` typed-JDBC — chưa phải 100% HQL/Criteria. ADR chọn (a) ACCEPT INTERMEDIATE, **không hạ AC nhưng cũng không tuyên bố "mọi query compile-time checked"** | Owner Architect/PM; nếu siết (b) cần xác nhận người dùng + item/re-issue mới; QA giữ AC-S21-19 Blocked tới V-S21-99 PoC |
| OBS-13 | Low | **Replica environment do QA dựng lại:** base backup cũ (`openerp-postgres-replica`, volume anonymous từ 2026-12-13) mất WAL segment → streaming fail; QA stop/rm -v/re-up profile `replica`, pg_basebackup lại → streaming OK. Đây là thiết lập môi trường QA, không phải lỗi sản phẩm; ghi rõ để tái hiện | Owner QA/SRE; dùng profile `replica` + rebuild volume khi cần đo lag thật |

## 7. Kiểm chứng bổ trợ

### 7.0b. Kiểm chứng bổ trợ bản 3.0 (bảng 7.0/7.0a giữ nguyên làm lịch sử)

| Hạng mục | Lệnh/cách chạy | Kết quả 3.0 | Log/bằng chứng |
| :--- | :--- | :--- | :--- |
| Grep zero-REST + string-based (AC-18/19) | `bash scripts/qa/s21/s21_grep_evidence.sh /tmp/s21-080-grep` → lưu prefix `S21-080_*` | **0 / 0 / 0 / 0 / 0** (`DATA`/`LOGICAL`/`UNCLASSIFIED`/`STRING`/`EXEMPT`), `DENY=16`, `ALLOWLIST=1`, entity **85/59/83/0** | `S21-080_20261214T182735Z_{00,01,02,03}.log` |
| Typed tranche A (AC-19) | `mvn -pl catalog,organization,in-app-notification ... verify` (PG thật) | **20/20 PASS**, grep 0, live PU PoC PASS | `S21-070_*` |
| Typed tranche B (AC-19) | `mvn -pl employee,workflow,form ... verify` (PG thật) | **52/52 PASS**, grep 0, live PU PoC 4/4 mỗi plugin | `S21-071_00/01/02` |
| Typed tranche C (AC-19) | `mvn -pl attendance,document-template,office-webapp clean verify` | **169/169 PASS**, grep 0, checksum `28ef…`, parity 6/3, PoC 3/3 | `S21-072_01/02/03/04` |
| Live PU PoC V-S21-98/99 (AC-19) | `@QuarkusTest` + `TenantContextBridge.withTenant` + EM/Panache thật | 2×2 interleave PASS trên mọi PU, cross=0, DDL denied, restore finally | `S21-070/071/072_*live_pu_poc.log` |
| V-S21-100 contract restoration (B3) | doctpl verify + backend targeted + grep proto | **22/22 + 13/13 PASS**, 4 field assert, không object/endpoint mới | `S21-076_09/12`; ADR 1.6 |
| Replica fail-closed (AC-10, B5) | `-Dtest=ReplicaLagProbeIntegrationTest` + `OPENERP_TEST_REPLICA_JDBC_URL` (5433) | **4/4 PASS**, `lag_ms=22871`→HARD_ERROR→recovery; sample-driven 9/9 | `S21-075_02/03`; `S21-065_01` |
| Retired endpoints (AC-18/13, B6) | `-Dtest=RemovedRestDataEndpointsTest` | **30/30 PASS**, 410/404 (không còn 405); allowlist 16/16 | `S21-075_01/04` |
| B4 token + secret scan | doctpl 6/6 + notif 5/5 + backend 13/13 + `grep -c` token | **PASS**; `SCAN_COUNT=65 NONZERO_COUNT=0`; **KHÔNG mTLS** | `S21-076_07/09/11/12` |
| Scale-out 4 vòng (AC-20) | `python -I scripts/scale/s21r_business_scale_harness.py` + kafka + grep | **KHÔNG**: 36.99/28.48/20.10 rps, 0 leak/0 REST, Kafka 120/120 id, routing thật; blocker+owner | `S21-051/073/074/078_*` |
| check-docs (AC-15) | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs <TR>` | **exit 0, errors []** | §7.3; `S21-080_20261215_check_docs.log` |
| Một TR / không H2 / không `.spec.ts` | rà thư mục + lệnh + source | **Tuân thủ** — chỉ `02_TR-S21-001...` được cập nhật; mọi test trên PG thật | toàn TR + `S21-080_*` |

### 7.3. check-docs sau khi ghi 3.0

Lệnh: `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_21_plugin_direct_db/08_testing/02_TR-S21-001_plugin_direct_db_qa.md` → **exit 0, `errors: []`** (0 link gãy / 0 document-ID trùng). Kết quả chi tiết lưu tại `evidence/logs/S21-080_20261215_check_docs.log` và handoff [HANDOFF-S21-080](./00_HANDOFF-S21-080_qa_signoff.md).

### 7.0. Kiểm chứng bổ trợ scope 2.0 (giữ nguyên làm lịch sử)

| Hạng mục | Lệnh/cách chạy | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- |
| Grep REST data (AC-18) | `bash scripts/qa/s21/s21_grep_evidence.sh` (QA tự chạy) | **0 / 0 / 0 / 0** | `S21-063_20261214T142708Z_*`; DB/replica không dính |
| Grep string-based + entity inventory (AC-19) | cùng script scan 2+3 | **0 string hit; 82/59/82/0** | 11 exemption có tên |
| Build/verify (AC-19) | cited từ handoffs 054/057/058/059/060/061/062/064 | **PASS** (SPI 3/3, tranche A 20, B 50, C 159, proto 22, transport 9) | QA không tự build lại toàn bộ; regression QA riêng 28/28 |
| Fail-closed sample-driven (AC-10) | `mvn -f src/backend/pom.xml -Dtest=ReplicaFailClosedRoutingTest test` (DB `openerp_test_s21qafinal`, Redis 9) | **9/9 PASS** | `S21-065_01` |
| Replica thật + lag injection (AC-10) | bật profile `replica`, rebuild pg_basebackup; `-Dtest=ReplicaLagProbeIntegrationTest` + `OPENERP_TEST_REPLICA_JDBC_URL` | **3/4 PASS**, V-S21-88a Fail | `S21-065_02`; streaming ≈12ms |
| Regression cross-plugin (AC-13) | `-Dtest=CrossPluginGrpcDualModeGuardTest,CrossPluginWriteAckTimeoutTest,CrossPluginWriteOutboxTest,CrossPluginWriteSaasDispatchTest,CrossPluginWriteSettlementTest,GrpcDispatchTransportTest`, port 0 | **28/28 PASS** | `S21-065_03`; Kafka DLQ log là test case chủ đích |
| Negative REST (AC-18) | `-Dtest=RemovedRestDataEndpointsTest` | **7/21 PASS, 14 Fail = 405** | HANDOFF-060 blocker #3; noSuccessFallback Pass |
| TS enum/i18n 6 code (AC-10) | grep `plugin-db-read-failure-code.enum.ts` + `i18n/{en,vi}.json` | **6/6 khớp** | web + mobile |
| Blockers receiver/contract/mTLS | grep source: doc-template POM/annotation, in-app-notification receiver, `usePlaintext()` | **B1–B4 xác nhận còn mở** | mục 6.0 |
| Scale-out (AC-20) | cited `S21-051_*` + docker ps | **KHÔNG/chưa chứng minh** | image `backend:scale` chưa build, consumer group absent |
| check-docs (AC-15) | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs <TR>` | **exit 0** (baseline trước ghi 2.0) | chạy lại sau khi ghi TR → mục 7.1 |
| Stable ID / UI (AC-16) | DES-UI 0.9.1 N/A | **Not Run/N/A** | không UI mới; ảnh 1.5/1.6 giữ lịch sử |
| Không H2 / không .spec.ts | rà lệnh + source | **Tuân thủ** | mọi test trên PG/Redis/Kafka thật |

### 7.0a. Kiểm chứng bổ trợ retest 2.1 (bảng 7.0 ở trên giữ nguyên)

| Hạng mục | Lệnh/cách chạy | Kết quả | Log/bằng chứng |
| :--- | :--- | :--- | :--- |
| Grep zero-REST (AC-18) | `bash scripts/qa/s21/s21_grep_evidence.sh /tmp/s21-068-grep` → copy prefix `S21-068_` | **0 / 0 / 0** (`DATA_CALLSITE_COUNT=0`, `LOGICAL_DATA_GROUP_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0`); `STRING_BASED_HIT_COUNT=0`, entity 82/59/82/0 | `S21-068_..._01`, `_00_summary`, `_02`, `_03` |
| B1 receiver integration test | `mvn -o -f plugins/pom.xml -pl document-template ... -Dtest=DocumentVerifyGrpcReceiverIntegrationTest test` (Netty `forPort(0)`, PG thật) | **3/3 PASS**, 0 fail/error/skip, BUILD SUCCESS, 29.22s | `S21-068_..._04`; surefire XML 3/0/0/0 |
| B2 receiver integration test | `mvn ... -pl in-app-notification ... -Dtest=NotificationCommandGrpcReceiverIntegrationTest test` (Netty port 58360, PG thật) | **3/3 PASS**, 0 fail/error/skip, BUILD SUCCESS, 22.96s | `S21-068_..._04`; surefire XML 3/0/0/0 |
| Core client typed gRPC / không REST hop | grep nguồn `PublicDocumentVerifyResource`/`InternalNotificationResource` | Có `DocumentVerifyServiceGrpc`/`NotificationCommandServiceGrpc`; không `HttpClient`/`gatewayService.forward`/path data literal (chỉ Javadoc) | §5 F-11 steps 1/3 |
| Scale-out TASK-642 (AC-20) | cited HANDOFF-067 + `S21-067_*` | N=1 3.77 rps/p95 74ms, N=2 1.98/180ms, N=4 3.48/87ms (error 0) — **health-probe, không tăng theo N**; consumer 53.25→90.42 events/s (record synthetic, idempotency **NOT exercised**); 2 cache → Redis (`ScaleRedisSharedStateTest` 4/4, `KioskSecurityServiceTest` 5/5); static REST data 0, credential map 0, ThreadLocal 2 (comment) | `S21-067_scale_harness.log/.json`; `S21-067_consumer_scale.log`; HANDOFF-067 |
| Live PU PoC (AC-19) | — | **Not Run** — V-S21-98/99 chưa có bằng chứng `EntityManager`/Panache `pu-<plugin>`; ADR 1.4 (a) là intermediate | §8.0a; giữ Blocked |
| Negative REST 405 (AC-18/13) | giữ evidence 2.0 | **7/21 PASS, 14 Fail = 405** — không đổi ở 2.1 | `S21-065_01` (2.0); §6.0a B6 |
| Replica lag harness (AC-10) | giữ evidence 2.0 | **3/4 PASS**, V-S21-88a Fail — không đổi ở 2.1 | `S21-065_02`; §6.0a B5 |
| check-docs (AC-15) | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs <TR>` | **exit 0, errors []** | mục 7.2 (chạy sau khi ghi 2.1) |
| Không H2 / không `.spec.ts` / một TR | rà lệnh + source + thư mục | **Tuân thủ** — mọi test trên PG thật; chỉ `02_TR-S21-001...` được cập nhật | toàn TR + `S21-068_*` |

### 7.2. check-docs sau khi ghi 2.1

Lệnh: `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_21_plugin_direct_db/08_testing/02_TR-S21-001_plugin_direct_db_qa.md` → **exit 0, `errors: []`** (0 link gãy / 0 document-ID trùng). Kết quả chi tiết ghi tại handoff [HANDOFF-S21-068](./00_HANDOFF-S21-068_qa_final_2_1.md).

### 7.1. Kiểm chứng bổ trợ lịch sử 1.0–1.6 (giữ nguyên)

| Hạng mục | Lệnh/cách chạy | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- |
| Backend compile | `mvn -f src/backend/pom.xml -DskipTests -q compile` | PASS exit 0 | `00-compile.log` |
| Backend JUnit PostgreSQL/Redis thật | 6 nhóm test ở mục 4.1 | 139/139 PASS | Không H2/mock |
| SDK JUnit + direct PostgreSQL | `mvn -f plugins/sdk/pom.xml test` | 35/35 PASS | Direct 16/16, replica 2 DB thật |
| Eventhub/Kafka thật | 5 class TASK-610 | 27/27 PASS | Kafka `localhost:9092` |
| R3 retirement/in-process | `PluginDataProtocolRetirementTest,PluginDataProtocolRetiredSwitchTest,OnpremInProcessRegressionTest,PluginDataGatewayTest` | 27/27 PASS | QA rerun working tree; `16-r3-retirement-regression.log` |
| R3 outbox/RLS | `CrossPluginWriteOutboxTest,CrossPluginWriteConsumerTest,CrossPluginWriteInternalResourceTest,OutboxRlsIsolationTest` | 30/30 PASS | QA rerun; `17-r3-outbox-rls.log` |
| Migration lifecycle | `PluginMigrationExecutorTest,PluginMigrationLifecycleTest,PluginEntityRegistrarVerifyTest,PluginMigrationSchemaGuardTest,PluginProvisionerChainPgTest` | 16/16 PASS | DB `openerp_test_s21f`; `18-migration-lifecycle.log` |
| SQL harness Wave1 | `run_wave1_db_checks.sh` | PASS | S21A01–A16 |
| SQL harness Package E | `run_package_e_checks.sh` | PASS | View/security/audit/platform |
| SQL harness S-26 | `run_s26_db_checks.sh` | PASS | varchar(64) + 3 action |
| Plugin package | `mvn -f plugins/pom.xml -DskipTests -q package` | PASS | 9/9 `quarkus-run.jar` |
| CLI rollout/manifest | `npm --prefix tools/open-erp-cli test` | 15/15 PASS | validate 2.1 + dry-run |
| Docs check (1.0–1.2) | `check-docs.mjs` (trước và sau khi thêm TP/TR) | PASS 1860 link/0 error; 653 item | AC-S21-15; `10-`/`14-check-docs` |
| Stable ID coverage | Rà `#id` UI hiện hữu | Not Run/N/A | Sprint 21 không có UI; OBS-04 |
| Secret/PII log scan | `docker logs openerp-postgres-primary` + grep log test | PASS — không thấy password/secret literal; chỉ có `password authentication failed`/role name | `openerp_app` không set `log_statement=all`; residual D07 ghi mục 8 |
| Retest BUG-326 core | `CrossPluginWriteInternalResourceTest,CrossPluginWriteOutboxTest,CrossPluginWriteConsumerTest` | **30/30 PASS**, exit 0 | PostgreSQL/Redis thật; `19-bug326-retest.log` |
| Retest BUG-326 Kafka | `CrossPluginWriteKafkaTest,CrossPluginWriteOutboxDisabledTest` | **2/2 PASS**, exit 0 sau khi làm sạch topic | Kafka 7.6.0 thật; `20-` (lần đầu fail do backlog)/`21-bug326-kafka-retest-clean.log` |
| QA 1.4 Core cross-plugin | 16 lớp test (mục 4.4 #1) trên DB `openerp_qa_s21_14`, Redis index 3, port 18098 | **79/79 PASS**, exit 0 | `35-qa-s21-1.4-core-crossplugin.log` |
| QA 1.4 Kafka DLQ | `CrossPluginWriteKafkaTest` trên topic mặc định đã làm sạch | **2/2 PASS**, exit 0 | `36b-qa-s21-1.4-kafka-dlq-clean.log`; lần đầu `36-` fail do QA override topic/OBS-07 |
| QA 1.4 plugin applier/producer | `mvn -f plugins/pom.xml -pl employee/catalog/form test` | **39/39 + 18/18 + 23/23 PASS**, exit 0 | `32-`/`33-`/`34-qa-s21-1.4-*`; PostgreSQL `openerp_dev` schema tạm |
| QA 1.4 BUG-327 route | `PlatformCatalogRouteTest` focused | **4/4 PASS**, exit 0 | `37-qa-s21-1.4-bug327.log` |
| QA 1.4 PII/log/role scan | Pattern scan log + grant outbox/retry + audit detail | **0 match PII/secret; plugin role không grant `event_outbox`/`event_consumer_retry`; 0 PII value trong audit** | `38-qa-s21-1.4-pii-log-scan.log` |
| Docs check (1.4) | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` | **PASS** (xem lịch sử 1.4) | `39-qa-s21-1.4-check-docs.log` |
| QA 1.5 SDK | `mvn -f plugins/sdk/pom.xml test` | **58/58 PASS**, exit 0 | `S21-035_01_sdk_tests.log` |
| QA 1.5 9 plugin | `mvn -f plugins/pom.xml -pl catalog,organization,in-app-notification,employee,workflow,form,attendance,document-template,office-webapp test` | **282/282 PASS**, exit 0 | `S21-035_02_plugin_tests.log` |
| QA 1.5 Core targeted | 13 lớp, HTTP 18081/gRPC 19001/Redis 4 | **84/84 PASS**, exit 0 | `S21-035_03_core_targeted.log` |
| QA 1.5 Observability/audit | `PluginDbObservabilityAndPlatformAuditTest`, 18082/19002/Redis 6 | **3/3 PASS**, exit 0 | `S21-035_11_observability.log` |
| QA 1.5 Q13 E2E | `run_q13_backup_restore_health_e2e.ps1` | **Q13_E2E_RESULT=PASS**, exit 0 | `S21-035_09_q13_e2e.log` |
| QA 1.5 T21 E2E | `run_t21_3container_e2e.ps1` | **T21_3CONTAINER_E2E_RESULT=PASS**, exit 0 | `S21-035_10d_t21_clean.log` |
| QA 1.5 BUG-328 | `DocumentTemplateTenantRlsRoleBindingPostgresTest` + DB clone probe | **6/6 PASS**; 16/16 policy; 6 row/3 ACTIVE; unbound 0 | `S21-035_02`; `S21-035_05` |
| QA 1.5 BUG-329 upgrade | Core boot trên `openerp_qa_s21_15_upgrade` | **FAIL** checksum 1.0.1, V1.0.2 không áp dụng | `S21-035_07_upgrade_checksum.log` |
| QA 1.5 Secret/PII scan | Pattern scan log mới (P1–P9) | **0 match** (không in giá trị) | `S21-035_04_secret_scan.log` |
| QA 1.5 Browser | agent-browser desktop 1440×900 + mobile 390×844 | 0 page/console error; overflow 0; ảnh 14–24 | `S21-035_00…10_*.png` |
| Docs check (1.5) | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` | **PASS** (chạy sau cập nhật TR 1.5) | `S21-035_12_check_docs.log` |
| QA 1.6 upgrade clone | Clone `openerp_s21v11r2` + boot Core hiện hành (HTTP 18091/gRPC 19091/Redis 5) | **PASS** — V1.0.2 áp dụng, 0 mismatch, 16/16 `op_plugin_tenant()` | `S21-040_01_upgrade_checksum.log` |
| QA 1.6 DIRECT parity | Bound role ACTIVE không GUC / GUC spoof / unbound role trên clone upgrade | **PASS** — 6 row/3 ACTIVE, spoof inert, unbound 0 | `S21-040_02_bug328_direct_parity.log` |
| QA 1.6 document-template | `mvn -f plugins/pom.xml -B -ntp -pl document-template test` | **16/16 PASS**, exit 0 | `S21-040_03_document_template_tests.log` |
| QA 1.6 Core targeted | 8 lớp migration/gateway/onprem (mục 4.6 #7) | **41/41 PASS**, exit 0 | `S21-040_04_core_targeted.log` |
| QA 1.6 fresh install/grants | `DocumentTemplateUpgradeImmutableMigrationPgTest` + `information_schema.role_column_grants` | **PASS** — GUC unset, chỉ `id|SELECT`, 0 table grant | `S21-040_05_fresh_install_grants.log` |
| QA 1.6 T21 E2E | `run_t21_3container_e2e.ps1` | **T21_3CONTAINER_E2E_RESULT=PASS**, exit 0 | `S21-040_06_t21_e2e.log` |
| QA 1.6 Secret/PII scan | Pattern scan 6 log + bundle manifest | **0 match** | `S21-040_07_secret_scan.log` |
| QA 1.6 Docs check | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` | **PASS** — 51 file, 1885 link, 666 item, 0 error | `S21-040_08_check_docs.log` |

Trích log `check-docs`:

```json
{
  "markdownFiles": 51,
  "checkedLinks": 1865,
  "checkedItems": 653,
  "checkedDocumentIds": 22,
  "errors": []
}
```

## 8. Rủi ro tồn đọng và giới hạn

### 8.0b. Rủi ro/giới hạn bản 3.0 (danh sách 8.0/8.0a lịch sử giữ nguyên)

1. **AC-S21-20 = KHÔNG (không phải đã scale).** Trên **host đơn 8-vCPU**, throughput không tăng đơn điệu (36.99/28.48/20.10 rps), error 14–21% do `lag_sample_missing` fail-closed, Kafka throughput không đơn điệu. Blocker + owner: SRE/PM tách JVM/client/replica sang host riêng + probe/Redis pool; Architect giữ fail-closed ADR §7.1.1, **không nới stale/thêm PRIMARY_FALLBACK khi chưa duyệt**; PM/khách hàng chốt O-R21-05. QA trả lời KHÔNG kèm chứng cứ — **không ép CÓ, không bịa số**. Không chặn QA sign-off vì AC yêu cầu *trả lời kèm evidence*, không yêu cầu hệ thống đã scale.
2. **B4 = service-token over plaintext, KHÔNG mTLS.** ADR 1.6 chấp nhận token-only cho scope; `usePlaintext()` vẫn còn, repo không có cert/trust-store/mesh. **mTLS = backlog hạ tầng có owner PM/SRE**; production phải set 3 biến env cùng secret, unset/empty → receiver fail-closed. Deployment manifest/CI secret chưa cập nhật trong write scope (risk #3 HANDOFF-076) — chuyển PM. Không đọc DES target-state thành mTLS đã triển khai.
3. **Contract restoration B3 (V-S21-100).** Proto thêm field 6–9 là restoration của public contract S16 (không phải contract nghiệp vụ mới) theo ADR 1.6; **không có consumer TS** của `masked_fields`/`source_status` trong frontend hiện hữu, chưa làm browser public edge (UI Sprint 21 N/A). Nếu production có consumer mới cần đối soát shape; QA ghi nhận, không nâng High.
4. **Không chạy lại full 427-suite ở 3.0.** Không đổi logic credential/migration/backup sau 1.6; dùng evidence 1.5/1.6 giữ lịch sử + regression QA riêng + 241 typed test + blocker-closure test. Receiver/typed tranche đã được integration test + grep覆盖; full-suite regression cho PM quyết định (HANDOFF-075 §6).
5. **Regression scope / tranche risk chuyển tiếp.** HANDOFF-070 §4 rủi ro #3 (dispatch/token validation gap của `CrossPluginEntityWriteService` bị xoá ở re-issue trước) chưa dựng lại — đề nghị PM item riêng nếu QA yêu cầu; không chặn AC-S21-08/19 đã chứng minh typed + injection. A2 view wiring cho `pu-form` (HANDOFF-071 #1) cần Architect/PM đối soát deployment; tranche C A2 dùng SDK typed-JDBC fixed statement (ngoại lệ CONF 1.4 A2).
6. **UI/Stable ID (AC-S21-16 N/A).** DES-UI 0.9.1, không có UI Sprint 21 → không ảnh mới, không đo `scrollWidth`/touch/`#id` ở bản 3.0; 24 ảnh 1.5/1.6 giữ lịch sử. OBS-04 (UI hiện hữu: filter không sync URL, search/theme/language thiếu id, touch 26–28px) là ngoài scope, owner Frontend/backlog.
7. **Scope re-approval / DoD / khách hàng Pending.** CONF 1.4 `Reopened — pending re-approval`; ADR 1.6 `Draft/Proposed`; QA **không ký thay PM DoD/khách hàng**. QA sign-off 3.0 là verdict kỹ thuật bước 08, không tự DoD/Closure.

### 8.0. Rủi ro/giới hạn scope 2.0 (giữ nguyên làm lịch sử)

1. **AC-S21-19 Blocked** — live PU PoC V-S21-98/99 chưa có bằng chứng `TenantContextBridge.withTenant` → `pu-<plugin>` với `SET LOCAL search_path` trong JTA + restore `finally`, interleave 2×2 qua EntityManager/Panache thật, cross-tenant/DDL denial. PoC hiện là JDBC; ADR 1.4 chọn (a) fixed bound-statement catalog, **không tuyên bố mọi query compile-time checked**. Owner PM/Dev/QA.
2. **AC-S21-20 = KHÔNG, chưa chứng minh được** — load N=1→2→4 + consumer scale Not Run (image `backend:scale` chưa build, consumer group absent); 2 cache process-local; ngưỡng O-R21-05 chờ. Owner TASK-642/PM/SRE/plugin owner. Không có số liệu bịa.
3. **AC-S21-18 negative 405** — 14 case trả 405 thay 404/410; no 2xx fallback nên không rò data, nhưng không ép Pass. Owner PM/Dev.
4. **AC-S21-10 V-S21-88(a) Fail** — harness insert trước pause; fail-closed product đã Pass 9/9 + 3/4 real; ngưỡng 5s/TTL 2s chờ O-R21-05. Owner Dev/QA.
5. **B1/B2 High receiver wiring** — document-template thiếu `quarkus-grpc`/`@GrpcService`; in-app-notification thiếu `NotificationCommandService` receiver → Core verify/onboarding clients không có production receiver (test dùng in-process server). Owner PM/Architect. **Không sign-off khi còn mở.**
6. **B3 public verify shape** — mất `source_status`/`issued_at`/`masked_fields`/`warnings`; cần frontend/contract confirm. **B4 mTLS** — 3 client `usePlaintext()`. Owner PM/Architect/frontend.
7. **Replica env** — QA rebuild pg_basebackup từ base backup cũ mất WAL; stream ≈12ms. Nếu replica/profile không dựng được ở lần sau → V-S21-88a/b/c = Not Run/Blocked có owner, không suy Pass.
8. **Scope re-approval Pending** — CONF 1.4 = `Reopened — pending re-approval`; ADR 1.4 `Draft — Proposed`; QA **không ký thay khách hàng/PM DoD**.
9. **Regression scope** — F-01…F-07 (AC-01…07/09/11/12/14…17) dùng lại evidence 1.5/1.6 + regression QA trực tiếp 28/28; không chạy lại full 427 suite trong lượt 2.0 (không đổi code credential/migration/backup).
10. **DB/v interleaving** — QA dùng DB dedicated `openerp_test_s21qafinal` + Redis index 9 + port 0; dev handoffs chạy `openerp_test_s21ra/rb/rc/scale/spi`; **không dùng** `openerp_test`/`openerp_dev` dùng chung.

### 8.0a. Rủi ro/giới hạn retest 2.1 (danh sách 8.0 ở trên giữ nguyên, trừ B1/B2 nay Closed)

1. **AC-S21-19 vẫn Blocked** — live PU PoC V-S21-98/99 chưa chạy: chưa có bằng chứng `TenantContextBridge.withTenant` → `pu-<plugin>`, `SET LOCAL search_path` trong JTA + restore `finally`, interleave 2×2 qua `EntityManager`/Panache thật, cross-tenant/DDL denial. ADR-S21-004 1.4 (a) chọn fixed bound-statement catalog; **không tuyên bố "mọi query compile-time checked"**. Receiver B1/B2 dùng Panache nhưng **không** thay thế PoC executor. Owner PM/Dev/QA.
2. **AC-S21-20 vẫn KHÔNG** — TASK-642 có số liệu thật nhưng là health-probe `/q/health` (3.77/1.98/3.48 rps không tăng theo N, client-bound) và consumer 53→90 events/s với record synthetic; **business-path load, cross-tenant-on-4-replica, idempotency-event assertions NOT done**; ngưỡng O-R21-05 chưa duyệt. Không đổi KHÔNG → CÓ, không có số liệu bịa. Owner SRE/PM/QA.
3. **B3/B4/B5/B6 còn Medium** — public verify response shape (cần frontend/contract confirm), gRPC `usePlaintext()` chưa mTLS, replica lag harness insert-trước-pause, negative 405 thay 404/410. Không tự đóng, owner ghi §6.0a.
4. **Deviation TASK-646 §3.1** — receiver dùng `quarkus.arc.exclude-types` để loại legacy `InternalVerifyResource` (class của agent khác, không xoá); PM/Architect cần xác nhận đây là cách xử lý chấp nhận được. Không phải defect, không chặn QA closure B1/B2 nhưng cần đối soát design.
5. **Ledger side-effect (HANDOFF-066 §3.3)** — assertion ledger row trong test verify bỏ do `OutputService.insertLedger` swallow exception trên fixture SDK-direct; response verify vẫn đọc snapshot thật → bằng chứng luồng DB thật, không phải product fail-closed.
6. **Regression scope** — F-01…F-07 dùng lại evidence 1.5/1.6 + QA regression 28/28 (2.0); lượt 2.1 **không chạy lại** full 427 suite vì không đổi credential/migration/backup/UI. Receiver fix chỉ đụng 2 plugin + 2 Core resource, đã覆盖 bằng integration test + grep.
7. **Không có UI mới** — DES-UI 0.9.1 N/A, AC-S21-16 Not Run; 2.1 không ảnh mới, giữ ảnh 1.5/1.6 làm lịch sử; không chụp chức năng rời rạc.
8. **Scope re-approval Pending** — CONF 1.4 `Reopened — pending re-approval`; ADR 1.4 `Draft — Proposed`. QA **không ký thay khách hàng/PM DoD**; verdict 2.1 là FAIL/Blocked có chủ đích, không phải từ chối sản phẩm.

### 8.1. Rủi ro lịch sử 1.0–1.6 (giữ nguyên)

1. **BUG-329/328 Resolved tại retest 1.6** — clone tenant cũ history `28ef…` boot Core hiện hành áp V1.0.2, 0 checksum mismatch, 16/16 policy `op_plugin_tenant()`; DIRECT parity 6/3; fresh install GUC unset. Không còn Critical/High mở. OBS-05/OBS-06 vẫn cần PM/Architect chốt hợp đồng (không chặn sign-off kỹ thuật Sprint 21).
2. **AC-S21-13 Pass** — T21-01…15 Pass, T21-11 container thật, T21-08 S-30/410, retirement/regression Pass, upgrade tenant cũ áp V1.0.2 và document-template DIRECT parity 6/3; 9/9 DIRECT đạt trên fresh install + upgrade. TASK-611/621/622/623/629 chờ PM chuyển trạng thái sau DoD.
3. **T21-15/M-12 đã có quyết định A1 (CONF 1.3, 2026-12-12) và Pass 1.5** — `ack-timeout=1800s` > budget 1055s, startup fail-closed, `CrossPluginWriteAckTimeoutTest` 5/5; residual hẹp (target có data trong khi form `FAILED`, ops replay có kiểm soát, không `LATE_APPLIED`) đã được chấp nhận, không mở trạng thái mới.
4. **AC-S21-14/11 Pass (1.5)** — SDK backup/restore MinIO 2/2 + health 5/5; Q13 E2E thật (Core container + PG16 + MinIO) PASS. Residual: retention/rotation/encryption at-rest thuộc ops (S-32); PgBouncer/replica chưa chạy lại.
5. **AC-S21-04 Pass (1.5)** — 10 contract view `api_*_v` trong 9 manifest 2.1; A2 PII allowlist (`api_employee_profile_v`, `api_form_response_v`) có trong manifest; plugin dual-mode/contract tests Pass. Residual: audit truy cập view ở mức DB/log sink, không có runtime 9/9 đầy đủ trong lượt này.
6. **AC-S21-06 Pass (1.6)** — migration/checksum/lock/rollback Pass; upgrade tenant cũ history `28ef…` → V1.0.2, 0 mismatch; fresh install GUC unset + grant tối thiểu `SELECT(id)`. Residual: PgBouncer/replica/DEDICATED và encryption at-rest vẫn chưa chạy lại (mục 8.8–8.10).
7. **AC-S21-09/12 Pass (1.5)** — quota/timeout/row Pass; Prometheus `/q/metrics` + 7 alert rules; `PLATFORM_ACCESS` audit + metric + Core-read log sink test 3/3 Pass. Residual: alert rules chưa deploy vào Prometheus server thật (chỉ YAML + metric endpoint).
8. **PgBouncer** — Blocked; transaction pooling không dùng `session_user`, chưa có môi trường test.
9. **DEDICATED DB, read replica Core routing** — DEDICATED descriptor/restore chưa route; SDK replica test dùng 2 DB thật nhưng Core descriptor DEDICATED Not Run.
10. **Shadow E2E** — facade unit Pass; shadow read với Core gateway + credential thật Not Run.
11. **Kafka DLQ topic thật** — 1.4 đã chạy `CrossPluginWriteKafkaTest` 2/2 trên Kafka thật, gồm DLQ `openerp.events.dlq`; replay DLQ có kiểm soát quy mô production chưa chạy.
12. **Residual log/PII D07/S-19** — `log_statement='all'` có thể ghi literal SQL; scan 1.4 không thấy PII/secret trong log QA, 0 PII value trong audit; không tuyên bố tuyệt đối, retention/redaction/encryption at-rest (S-32) thuộc ops.
13. **UI regression baseline** — onprem image `1.0.0` (Sprint 20 build) có cảnh báo notification-bell/i18n thô; ghi OBS-04, không dùng làm Pass cho AC-S21-16 (N/A).
14. **Không tuyên bố DoD/Closure** — QA chỉ báo verdict; PM/khách hàng quyết định.

## 9. Evidence index

### 9.0b. Evidence bản 3.0 (`S21-080_*` — QA tự re-run + đối soát; bảng 9.0/9.0a/9.1 giữ nguyên)

| File | Flow / AC | Kết quả | Ngày / version |
| :--- | :--- | :--- | :--- |
| `evidence/logs/S21-080_20261214T182735Z_00_baseline.log` | F-12 / AC-18/19 | HEAD `931df4fd` + working tree, run_id gốc `S21-063_20261214T182735Z` | 2026-12-15 / 3.0 |
| `evidence/logs/S21-080_20261214T182735Z_00_summary.log` | F-12 | 0/0/0/0/0, DENY=16, ALLOWLIST=1, entity 85/59/83/0 | 2026-12-15 / 3.0 |
| `evidence/logs/S21-080_20261214T182735Z_01_rest_data_callsites.log` | F-12 / AC-18 | `DATA_CALLSITE_COUNT=0`, `LOGICAL_DATA_GROUP_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0`, `DENY=16`, infra 10 | 2026-12-15 / 3.0 |
| `evidence/logs/S21-080_20261214T182735Z_02_string_based_data_access.log` | F-12 / AC-19 | `STRING_BASED_HIT_COUNT=0`, `EXEMPT_HIT_COUNT=0`, `ALLOWLIST_PAYLOAD_FIELD=1` | 2026-12-15 / 3.0 |
| `evidence/logs/S21-080_20261214T182735Z_03_entity_repository_inventory.log` | F-12 / AC-19 | 85 `@Entity` / 59 `PanacheRepositoryBase` / 83 `@RegisterEntity` / 0 `@PluginEntity` | 2026-12-15 / 3.0 |
| `evidence/logs/S21-080_20261215_check_docs.log` | AC-15 | `check-docs` TR exit 0, `errors: []` | 2026-12-15 / 3.0 |
| `evidence/logs/S21-070_*_live_pu_poc.log` (3) | F-12 / AC-19 tranche A | 2×2 interleave EM/Panache, cross/DDL denial, `pu-<plugin>` | 2026-12-14 / 3.0 (dev) |
| `evidence/logs/S21-071_20261214T163132Z_00_typed_query_grep.log`, `_01_live_pu_poc.log`, `_02_build_verify.log` | F-12 / AC-19 tranche B | grep 0, PoC 4/4×3, build 52/52 | 2026-12-14 / 3.0 (dev) |
| `evidence/logs/S21-072_20261214T163027Z_{01,02,03,04}*.log` | F-12 / AC-19 tranche C | grep 0, typed evidence, build 169/169, checksum `28ef…`, parity 6/3 | 2026-12-14 / 3.0 (dev) |
| `evidence/logs/S21-075_20261214T170422Z_{01,02,03,04}.log` | F-13 / AC-10/18, B5/B6 | retired 30/30 (410/404), replica 4/4 (`lag_ms=22871`), allowlist 16/16 | 2026-12-15 / 3.0 (dev) |
| `evidence/logs/S21-076_20261214T173910Z_{07,09,11,12}.log` | F-13 / B3/B4 | notif 9/9, doctpl 22/22 (4 field), secret 65/65=0, backend 13/13 | 2026-12-15 / 3.0 (dev) |
| `evidence/logs/S21-077_20261214T173116Z_{00,01,02,03}.log` | F-12 / AC-18 | reclassify A5/B6 deny 16 + allowlist payload 1, 4 count=0 | 2026-12-15 / 3.0 (dev) |
| `evidence/logs/S21-078_final3_business_harness_result.json` + `S21-078_final3_business_N{1,2,4}.json` | F-14 / AC-20 | 36.99/28.48/20.10 rps, p95 713/495/2324ms, error 14–21%, leak 0 | 2026-12-15 / 3.0 (dev) |
| `evidence/logs/S21-078_final3_routing_N{1,2,4}.log` + `S21-078_smoke3_routing_N1.log` | F-14 / AC-10/20 | `replica_ok_route_read=152` smoke, HARD_ERROR `lag_sample_missing`, write primary | 2026-12-15 / 3.0 (dev) |
| `evidence/logs/S21-078_kafka_kafka_idempotency_scale.log` | F-14 / AC-20 | inbox 120/120, 0 duplicate, 6.87/14.60/12.93 events/s | 2026-12-15 / 3.0 (dev) |
| `evidence/logs/S21-073_fair_business_harness_result.json`, `S21-074_final_business_harness_result.json` (cited) | F-14 / AC-20 | round 2/3: 25.24/29.95/14.38; 16.92/29.70/41.28 rps | 2026-12-14/15 / 3.0 (cited) |
| [HANDOFF-S21-080](./00_HANDOFF-S21-080_qa_signoff.md) | Output | QA sign-off 3.0 (PASS, AC-S21-20 KHÔNG-answer) | 2026-12-15 / 3.0 |

> **Lưu ý git:** `evidence/logs/` bị `.gitignore` (`logs/`); PM cần `git add -f` nếu muốn đưa bộ `S21-080_*` và các log dev 070–078 vào commit. QA **không commit/push**. Không có ảnh mới (backend-only); 24 ảnh 1.5/1.6 giữ nguyên ở §9.1.

### 9.0. Evidence scope mở lại 2.0 (giữ nguyên làm lịch sử, tự QA chạy / PP grep re-run)

| File | Flow / AC | Kết quả | Ngày / version |
| :--- | :--- | :--- | :--- |
| `evidence/logs/S21-063_20261214T142708Z_00_baseline.log` | F-08 / AC-18/19 | HEAD `931df4fd` + `git status --short` đầy đủ | 2026-12-14 / 2.0 (QA re-run) |
| `evidence/logs/S21-063_20261214T142708Z_00_summary.log` | F-08 | DATA_CALLSITE_COUNT=0, LOGICAL_DATA_GROUP_COUNT=0, REVIEW_UNCLASSIFIED_COUNT=0, STRING_BASED_HIT_COUNT=0, TOTAL 82/59/82/0 | 2026-12-14 / 2.0 |
| `evidence/logs/S21-063_20261214T142708Z_01_rest_data_callsites.log` | F-08 / AC-18 | broad=52/outbound=23, 0 data call-site, bucket A1–A9/§5.3/deny/A9 | 2026-12-14 / 2.0 |
| `evidence/logs/S21-063_20261214T142708Z_02_string_based_data_access.log` | F-08 / AC-19 | STRING_BASED_HIT_COUNT=0, EXEMPT=11 | 2026-12-14 / 2.0 |
| `evidence/logs/S21-063_20261214T142708Z_03_entity_repository_inventory.log` | F-08 / AC-19 | 82 @Entity / 59 PanacheRepoBase / 82 @RegisterEntity / 0 @PluginEntity | 2026-12-14 / 2.0 |
| `evidence/logs/S21-065_01_failclosed_negative.log` | F-09/F-08 / AC-10/18 | ReplicaFailClosedRoutingTest 9/9 PASS; RemovedRestDataEndpointsTest 7/21 (14 Fail 405) | 2026-12-14 / 2.0 |
| `evidence/logs/S21-065_02_replica_lag_injection.log` | F-09 / AC-10 | ReplicaLagProbeIntegrationTest 3/4 (V-S21-88a Fail) | 2026-12-14 / 2.0 |
| `evidence/logs/S21-065_03_regression.log` | F-05 / AC-13 regression | 28/28 PASS (dual-mode guard, ack-timeout, outbox, SaaS, settlement, grpc transport) | 2026-12-14 / 2.0 |
| `evidence/logs/S21-063_20261214T135504Z_00_summary.log` (lịch sử) | F-08 | Log PM trước TASK-645: DATA_CALLSITE_COUNT=4 — giữ đối chiếu, **không dùng làm bằng chứng hiện hành** | 2026-12-14 / 2.0 |
| `evidence/logs/S21-051_scale_harness.log` + `.json` (cited) | F-10 / AC-20 | load N=2/4 + consumer scale Not Run; interleave PASS; partitions=4 | 2026-12-14 / 2.0 |
| `evidence/logs/S21-054_01_spi_poc_interleave.log` (cited) | F-08 / AC-19 | SPI PoC interleave 3/3 (JDBC `SET LOCAL`, **không** qua EM/Panache) | 2026-12-14 / 2.0 |
| `src/frontend/shared/enums/plugin-db-read-failure-code.enum.ts` + `web|mobile/public/i18n/{en,vi}.json` | F-09 / AC-10 | 6 code Java↔TS↔i18n 6/6 | 2026-12-14 / 2.0 |

### 9.0a. Evidence retest 2.1 (mới — `S21-068_*`, nhúng index; bảng 9.0 ở trên giữ nguyên)

| File | Flow / AC | Kết quả | Ngày / version |
| :--- | :--- | :--- | :--- |
| `evidence/logs/S21-068_20261214T154212Z_00_baseline.log` | F-11 / B1/B2 | HEAD `931df4fd` + `git status --short` đầy đủ | 2026-12-14 / 2.1 |
| `evidence/logs/S21-068_20261214T154212Z_00_summary.log` | F-11 / AC-18/19 | `DATA_CALLSITE_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0`, `STRING_BASED_HIT_COUNT=0`, entity 82/59/82/0 | 2026-12-14 / 2.1 |
| `evidence/logs/S21-068_20261214T154212Z_01_rest_data_callsites.log` | F-11 / AC-18 | broad/outbound inventory; **`LOGICAL_DATA_GROUP_COUNT=0`**, `DATA_CALLSITE_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0`; bucket A1–A9/§5.3/deny/A9 | 2026-12-14 / 2.1 |
| `evidence/logs/S21-068_20261214T154212Z_02_string_based_data_access.log` | F-11 / AC-19 | `STRING_BASED_HIT_COUNT=0`, 11 exemption | 2026-12-14 / 2.1 |
| `evidence/logs/S21-068_20261214T154212Z_03_entity_repository_inventory.log` | F-11 / AC-19 | 82 `@Entity` / 59 `PanacheRepositoryBase` / 82 `@RegisterEntity` / 0 `@PluginEntity` | 2026-12-14 / 2.1 |
| `evidence/logs/S21-068_20261214T154212Z_04_grpc_receiver_tests.log` | F-11 / B1/B2 | `DocumentVerifyGrpcReceiverIntegrationTest` 3/3 + `NotificationCommandGrpcReceiverIntegrationTest` 3/3, 0 fail/error/skip, BUILD SUCCESS, Netty random port, PG thật; lệnh + baseline + infra trong log | 2026-12-14 / 2.1 |
| `plugins/document-template/target/surefire-reports/TEST-*DocumentVerifyGrpcReceiverIntegrationTest.xml` | F-11 / B1 | tests=3 errors=0 skipped=0 failures=0 | 2026-12-14 / 2.1 |
| `plugins/in-app-notification/target/surefire-reports/TEST-*NotificationCommandGrpcReceiverIntegrationTest.xml` | F-11 / B2 | tests=3 errors=0 skipped=0 failures=0 | 2026-12-14 / 2.1 |
| `evidence/logs/S21-067_scale_harness.log` + `S21-067_scale_harness_result.json` (cited, HANDOFF-067) | F-10 / AC-20 | N=1/2/4 health-probe 3.77/1.98/3.48 rps, p95 74/180/87ms, error 0; **business-path NOT done** | 2026-12-14 / 2.1 (cited) |
| `evidence/logs/S21-067_consumer_scale.log` (cited) | F-10 / AC-20 | consumer 53.25→90.42 events/s, record synthetic, **idempotency NOT exercised** | 2026-12-14 / 2.1 (cited) |
| [HANDOFF-S21-066](../07_items/00_HANDOFF-S21-066_dev_grpc_receivers.md) / [067](../07_items/00_HANDOFF-S21-067_dev_task642_scale.md) / [068](./00_HANDOFF-S21-068_qa_final_2_1.md) | Work order / output | Fix B1/B2, scale attempt, QA final handoff | 2026-12-14 / 2.1 |

> **Lưu ý git:** thư mục `evidence/logs/` bị rule `.gitignore` ẩn; PM cần `git add -f` nếu muốn đưa bộ `S21-068_*` vào commit (cùng cách HANDOFF-063b với bộ `135504Z`). QA **không commit/push**. Không có ảnh mới vì backend-only; 24 ảnh cũ giữ nguyên ở §9.1.

### 9.1. Evidence lịch sử 1.0–1.6 (giữ nguyên)

| Hình | File | Flow | Viewport | Ngày / version |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `evidence/screens/10-desktop-login.png` | F-07 | 1440×900 | 2026-12-08 / 1.0 |
| 2 | `evidence/screens/01-desktop-dashboard.png` | F-07 | 1440×900 | 2026-12-08 / 1.0 |
| 3 | `evidence/screens/02-desktop-plugin-list-filter.png` | F-07 | 1440×900 | 2026-12-08 / 1.0 |
| 4 | `evidence/screens/04-desktop-plugin-list-light.png` | F-07 | 1440×900 | 2026-12-08 / 1.0 |
| 5 | `evidence/screens/11-desktop-plugin-detail-light.png` | F-07 | 1440×900 | 2026-12-08 / 1.0 |
| 6 | `evidence/screens/03-desktop-plugin-detail-route.png` | F-07 | 1440×900 | 2026-12-08 / 1.0 |
| 7 | `evidence/screens/12-mobile-login.png` | F-07 | 390×844 | 2026-12-08 / 1.0 |
| 8 | `evidence/screens/09-mobile-plugin-list.png` | F-07 | 390×844 | 2026-12-08 / 1.0 |
| 9 | `evidence/screens/05-mobile-plugin-list-menu.png` | F-07 | 390×844 | 2026-12-08 / 1.0 |
| 10 | `evidence/screens/06-mobile-theme-light-menu.png` | F-07 | 390×844 | 2026-12-08 / 1.0 |
| 11 | `evidence/screens/07-mobile-theme-dark-menu.png` | F-07 | 390×844 | 2026-12-08 / 1.0 |
| 12 | `evidence/screens/08-mobile-menu-i18n-en.png` | F-07 | 390×844 | 2026-12-08 / 1.0 |
| 13 | `evidence/screens/13-mobile-plugin-detail.png` | F-07 | 390×844 | 2026-12-08 / 1.0 |
| — | `evidence/logs/00-compile.log` | build | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/01-credential-secret-settings.log` | F-01 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/02-sdk-tests.log` | F-01/02/05 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/03-package-e-db-checks.log` | F-02 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/04-security-contract-view.log` | F-02 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/05-backup-restore-health.log` | F-04 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/06-dto-contract.log` | F-01/02 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/07-wave1-db-checks.log` | F-03 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/08-s26-audit-action.log` | F-03 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/09-eventhub-kafka.log` | F-05 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/10-check-docs.log` | F-06 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/11-plugin-package.log` | F-05 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/12-cli-tests.log` | F-05 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/13-manifest-tests.log` | F-03/05 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/14-check-docs-after-trtp.log` | F-06 | — | 2026-12-08 / 1.0 |
| — | `evidence/logs/15-browser-metrics-console.log` | F-07 | 1440×900 + 390×844 | 2026-12-08 / 1.0 |
| — | `evidence/logs/16-r3-retirement-regression.log` | F-05 | — | 2026-12-08 / 1.1 |
| — | `evidence/logs/17-r3-outbox-rls.log` | F-05 | — | 2026-12-08 / 1.1 |
| — | `evidence/logs/18-migration-lifecycle.log` | F-03 | — | 2026-12-08 / 1.2 |
| — | `evidence/logs/19-bug326-retest.log` | F-02/F-05 | — | 2026-12-09 / 1.3 |
| — | `evidence/logs/20-bug326-kafka-retest.log` | F-05 | — | 2026-12-09 / 1.3 (lần đầu fail do backlog topic — OBS-07; không dùng làm PASS) |
| — | `evidence/logs/21-bug326-kafka-retest-clean.log` | F-05 | — | 2026-12-09 / 1.3 (rerun sạch 2/2 PASS) |
| — | `evidence/logs/23-check-docs-after-bug326-retest.log` | F-06 | — | 2026-12-09 / 1.3 |
| — | `evidence/logs/31-qa-s21-1.4-sdk-install.log` | F-05 | — | 2026-12-09 / 1.4 |
| — | `evidence/logs/32-qa-s21-1.4-employee-applier.log` | F-05 | — | 2026-12-09 / 1.4 |
| — | `evidence/logs/33-qa-s21-1.4-catalog-applier.log` | F-05 | — | 2026-12-09 / 1.4 |
| — | `evidence/logs/34-qa-s21-1.4-form-producer.log` | F-05 | — | 2026-12-09 / 1.4 |
| — | `evidence/logs/35-qa-s21-1.4-core-crossplugin.log` | F-05 | — | 2026-12-09 / 1.4 |
| — | `evidence/logs/36-qa-s21-1.4-kafka-dlq.log` | F-05 | — | 2026-12-09 / 1.4 (lần đầu fail do QA override topic — OBS-07; không dùng làm PASS) |
| — | `evidence/logs/36b-qa-s21-1.4-kafka-dlq-clean.log` | F-05 | — | 2026-12-09 / 1.4 (rerun sạch 2/2 PASS) |
| — | `evidence/logs/37-qa-s21-1.4-bug327.log` | F-05 | — | 2026-12-09 / 1.4 |
| — | `evidence/logs/38-qa-s21-1.4-pii-log-scan.log` | F-05 | — | 2026-12-09 / 1.4 |
| — | `evidence/logs/39-qa-s21-1.4-check-docs.log` | F-06 | — | 2026-12-09 / 1.4 |
| 14 | `evidence/screens/S21-035_00_desktop_login.png` | F-07b | 1440×900 | 2026-12-14 / 1.5 |
| 15 | `evidence/screens/S21-035_01_desktop_dashboard.png` | F-07b | 1440×900 | 2026-12-14 / 1.5 |
| 16 | `evidence/screens/S21-035_02_desktop_plugin_list.png` | F-07b | 1440×900 | 2026-12-14 / 1.5 |
| 17 | `evidence/screens/S21-035_03_desktop_plugin_filter_employee.png` | F-07b | 1440×900 | 2026-12-14 / 1.5 |
| 18 | `evidence/screens/S21-035_04_desktop_plugin_detail_employee.png` | F-07b | 1440×900 | 2026-12-14 / 1.5 |
| 19 | `evidence/screens/S21-035_05_desktop_theme_dark.png` | F-07b | 1440×900 | 2026-12-14 / 1.5 |
| 20 | `evidence/screens/S21-035_06_desktop_theme_light.png` | F-07b | 1440×900 | 2026-12-14 / 1.5 |
| 21 | `evidence/screens/S21-035_07_desktop_i18n_en.png` | F-07b | 1440×900 | 2026-12-14 / 1.5 |
| 22 | `evidence/screens/S21-035_08_mobile_plugin_list.png` | F-07b | 390×844 | 2026-12-14 / 1.5 |
| 23 | `evidence/screens/S21-035_09_mobile_menu.png` | F-07b | 390×844 | 2026-12-14 / 1.5 |
| 24 | `evidence/screens/S21-035_10_mobile_plugin_detail.png` | F-07b | 390×844 | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_01_sdk_tests.log` | F-01/02/04/05 | — | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_02_plugin_tests.log` | F-01/02/04/05 | — | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_03_core_targeted.log` | F-05 | — | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_04_secret_scan.log` | Bảo mật | — | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_05_bug328_direct_parity.log` | BUG-328 | — | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_07_upgrade_checksum.log` | BUG-329 | — | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_09_q13_e2e.log` | F-04 | — | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_10_t21_e2e.log` | F-05 | — | 2026-12-14 / 1.5 (fail cold-start `form.insert`, OBS-08; không dùng làm PASS) |
| — | `evidence/logs/S21-035_10b_t21_e2e_rerun.log` | F-05 | — | 2026-12-14 / 1.5 (fail lặp lại cold-start, OBS-08; không dùng làm PASS) |
| — | `evidence/logs/S21-035_10c_t21_instrumented.log` | F-05 | — | 2026-12-14 / 1.5 (instrumented: 503 `PLUGIN_DATA_GATEWAY_UNAVAILABLE`, warm call 200; OBS-08) |
| — | `evidence/logs/S21-035_10d_t21_clean.log` | F-05 | — | 2026-12-14 / 1.5 (clean rerun **PASS**) |
| — | `evidence/logs/S21-035_06_backend_dev.log` | F-07 | — | 2026-12-14 / 1.5 (dev backend 8088; không chứa secret) |
| — | `evidence/logs/S21-035_08_web_dev.log` | F-07 | — | 2026-12-14 / 1.5 (dev web 4200) |
| — | `evidence/logs/S21-035_11_observability.log` | F-02 | — | 2026-12-14 / 1.5 |
| — | `evidence/logs/S21-035_12_check_docs.log` | F-06 | — | 2026-12-14 / 1.5 |
| — | `evidence/S21-040_onprem-bundle.json` | Upgrade | — | 2026-12-14 / 1.6 (bundle manifest hiện hành sinh từ `plugins/*/plugin.json`) |
| — | `evidence/logs/S21-040_01_upgrade_checksum.log` | F-03 | — | 2026-12-14 / 1.6 |
| — | `evidence/logs/S21-040_02_bug328_direct_parity.log` | F-03/05 | — | 2026-12-14 / 1.6 |
| — | `evidence/logs/S21-040_03_document_template_tests.log` | F-01/02/05 | — | 2026-12-14 / 1.6 |
| — | `evidence/logs/S21-040_04_core_targeted.log` | F-03/05 | — | 2026-12-14 / 1.6 |
| — | `evidence/logs/S21-040_05_fresh_install_grants.log` | F-03 | — | 2026-12-14 / 1.6 |
| — | `evidence/logs/S21-040_06_t21_e2e.log` | F-05 | — | 2026-12-14 / 1.6 |
| — | `evidence/logs/S21-040_07_secret_scan.log` | Bảo mật | — | 2026-12-14 / 1.6 |
| — | `evidence/logs/S21-040_08_check_docs.log` | F-06 | — | 2026-12-14 / 1.6 |

## 10. Sign-off

### 10.0. Sign-off hiện hành 3.0 (chốt cuối — QA PASS)

| Vai trò | Kết quả | Người/ngày | Nguồn/baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | **PASS — QA sign-off (3.0)** | `sdlc-qa` / 2026-12-15 | TR-S21-001 3.0; HEAD `931df4fd` + working tree; **19 AC Pass / 0 Fail / 0 Blocked / 1 N/A** (AC-16, DES-UI 0.9.1). AC-S21-19 PASS (typed 9/9 + 241 test + V-S21-98/99/100 + REV 1.5); AC-S21-18 PASS (grep 0/0/0/0/0 + 410/404 30/30); AC-S21-10 PASS (6 code + V-S21-88a 4/4 replica thật + routing); AC-S21-13 PASS (gRPC/Kafka, outbox A1); **AC-S21-20 PASS theo answer-requirement với nội dung KHÔNG** (4 vòng đo thật + blocker/owner, KHÔNG phải đã scale). **0 Critical/High mở**, B1–B6 Closed/Accepted có owner, 0 blocker QA gate; QA tự re-run grep, check-docs exit 0, không H2/.spec.ts, một TR canonical, ảnh/log nhúng. |
| PM DoD | **Pending** | `sdlc-pm` / — | PM đối soát: scope re-approval CONF 1.4, ADR 1.6 B3 restoration + B4 token-only (mTLS backlog owner PM/SRE), AC-S21-20 verdict KHÔNG + O-R21-05, B4 ops 3 env cùng secret, deviation exclude-types (HANDOFF-066 §3.1), OBS-05/06/12. QA không mở/ký DoD thay PM. |
| Customer acceptance | **Pending** | Người dùng/khách hàng / — | Chưa nghiệm thu scope mở lại (CONF 1.4 `Reopened — pending re-approval`); QA không ký thay. |

> QA tuyên bố đúng: **Sprint 21 scope mới QA PASS; AC-S21-20 answer KHÔNG (scale chưa chứng minh trên host đơn) nhưng đáp ứng yêu cầu AC là trả lời kèm evidence+blocker+owner; KHÔNG phải là hệ thống đã scale.** Không tuyên bố DoD/Closure, không ký thay PM/khách hàng. Verdict 2.1/2.0/1.0–1.6 bên dưới là lịch sử, **không** làm bằng chứng thay thế cho lượt chốt 3.0. Ảnh 1.5/1.6 giữ lịch sử (không có UI mới); evidence 3.0 nhúng §5 F-12/13/14 + index §9.0b.

### 10.0b. Sign-off lịch sử 2.1 (retest cuối B1/B2 — giữ nguyên, KHÔNG thay bởi 3.0)

| Vai trò | Kết quả | Người/ngày | Nguồn/baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | **KHÔNG — FAIL/Blocked (2.1), no sign-off** | `sdlc-qa` / 2026-12-14 | TR-S21-001 2.1; B1/B2 **Closed** (receiver gRPC production, 6/6 integration test Netty+PG thật), grep 0/0/0, entity 82/59/82/0, check-docs exit 0. **0 Critical/High sản phẩm mở** (BUG-326/327/328/329 Resolved, không defect mới). Nhưng **AC-S21-19 Blocked** (live PU PoC V-S21-98/99 chưa chạy), **AC-S21-20 KHÔNG** (TASK-642 health-probe + synthetic consumer; business-path/cross-tenant/idempotency NOT done; O-R21-05 pending), B3/B4/B5/B6 Medium → **sprint KHÔNG QA-signable** (`all AC Pass/NA` không thỏa). Không ký. |
| PM DoD | **Pending** | `sdlc-pm` / — | PM đối soát: B1/B2 Closed + deviation exclude-types (HANDOFF-066 §3.1), TASK-642 verdict KHÔNG + O-R21-05, B3/B4/B5/B6 owner, giữ AC-S21-19 Blocked tới V-S21-98/99, xác nhận scope re-approval CONF 1.4. **Không mở DoD khi còn AC Blocked/KHÔNG.** |
| Customer acceptance | **Pending** | Người dùng/khách hàng / — | Chưa nghiệm thu scope mở lại (CONF 1.4 `Reopened — pending re-approval`); QA không ký thay. |

> QA tuyên bố rõ: **0 bug Critical/High mở nhưng 2 AC chưa thỏa mãn (19 Blocked, 20 KHÔNG) → không signable**. Không tuyên bố DoD/Closure, không ký thay PM/khách hàng. 2.1 cập nhật **cùng file này**; verdict 2.0/1.6 bên dưới là lịch sử, không làm bằng chứng cho lượt retest cuối.

### 10.0a. Sign-off lịch sử 2.0 (scope mở lại — giữ nguyên)

| Vai trò | Kết quả | Người/ngày | Nguồn/baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | **KHÔNG — FAIL/Blocked (2.0)** | `sdlc-qa` / 2026-12-14 | TR-S21-001 2.0; grep 0/0/0/0 + entity 82/59/82/0; fail-closed 9/9, regression 28/28, TS/i18n 6/6; **AC-S21-19 Blocked** (live PU PoC), **AC-S21-20 KHÔNG** (không có load data), AC-S21-18 negative 405, AC-S21-10 V-S21-88a Fail; 6 blocker (B1–B6) có owner; scope re-approval Pending. Không ký. |
| PM DoD | **Pending** | `sdlc-pm` / — | PM phán quyết B1–B6, xác nhận amendment (a) ADR 1.4, giữ AC-S21-19 Blocked tới V-S21-98/99, chốt O-R21-05 + TASK-642 scale, xác nhận scope re-approval; **không mở DoD khi còn AC Blocked/B1-B2 High** |
| Customer acceptance | **Pending** | Người dùng/khách hàng / — | Chưa nghiệm thu scope mở lại (CONF 1.4 `Reopened — pending re-approval`) |

> QA không tuyên bố DoD/Closure, không ký thay PM/khách hàng. Chỉ retest & cập nhật **cùng file này**; verdict 1.6 bên dưới là lịch sử scope cũ, **không** làm bằng chứng cho scope mở lại.

### 10.1. Sign-off lịch sử 1.6 (scope cũ — giữ nguyên)

| Vai trò | Kết quả | Người/ngày | Nguồn/baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off | **PASS — QA sign-off (1.6)** | `sdlc-qa` / 2026-12-14 | TR-S21-001 1.6; upgrade 28ef→V1.0.2, 0 mismatch, 16/16 policy, DIRECT 6/3, fresh install GUC unset + grant `SELECT(id)`, document-template 16/16, Core targeted 41/41, T21 PASS, secret/PII 0; 0 Critical/High; AC 16 Pass/0 Fail/0 Blocked/1 N/A |
| PM DoD | **Pending** | `sdlc-pm` / — | QA đề nghị PM xác nhận DoD/Closure, cập nhật `BUG-328/329` Resolved trong `07_items`, chuyển TASK-611/621/622/623/629 theo gate; đối soát OBS-04/05/06/09 |
| Customer acceptance | **Pending** | Người dùng/khách hàng / — | Chưa nghiệm thu |

> QA không tuyên bố DoD/Closure và không thay PM/khách hàng. Chỉ retest và cập nhật **cùng file này** khi Dev/PM xử lý xong; giữ nguyên lịch sử Fail/Blocked.

## 11. Lịch sử phiên bản

| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | `sdlc-qa` | `86198b68` + working tree | Lần chạy đầu: 154 test PASS; SQL Wave1/Package E/S-26 PASS; 7 flow; browser desktop/mobile; phát hiện BUG-326 High; AC 9 Pass/7 Blocked/1 N/A | **FAIL — Blocked** |
| 1.1 | 2026-12-08 | `sdlc-qa` | `86198b68` + working tree (R3 landed 23:16–23:22) | R3 TASK-609/612 chuyển In Review; QA rerun 27 retirement/in-process + 30 outbox/RLS PASS; cập nhật AC-S21-13/F-05/risks; TASK-611/621 vẫn Blocked; giữ BUG-326 High Open | **FAIL — Blocked** |
| 1.2 | 2026-12-08 | `sdlc-qa` | `86198b68` + working tree; DB `openerp_test_s21f` | QA rerun migration lifecycle 16/16 PASS trên PostgreSQL 16.16 thật; cập nhật AC-S21-06/F-03; tổng 227 lượt test PASS; giữ BUG-326 High Open và verdict FAIL/Blocked | **FAIL — Blocked** |
| 1.3 | 2026-12-09 | `sdlc-qa` | `86198b68` + working tree; PostgreSQL 16.16/Redis 7.2/Kafka 7.6.0 thật; DB `openerp_test` | Retest BUG-326 độc lập: 30/30 core + 2/2 Kafka/OutboxDisabled PASS (sau khi làm sạch topic); xác nhận fanout/tenant/source spoof → 403 + audit DENY + không outbox; 401 thực tế `UNAUTHORIZED`/`TENANT_CONTEXT_REQUIRED`/`_SOURCE_REQUIRED` (OBS-05), thứ tự fanout lệch ADR/DES (OBS-06); **BUG-326 Resolved**, vẫn 7 AC Blocked và verdict FAIL/Blocked | **FAIL — Blocked** |
| 1.4 | 2026-12-09 | `sdlc-qa` | `86198b68` + working tree; PostgreSQL 16.16/Redis 7.2/Kafka 7.6.0 thật; DB disposable `openerp_qa_s21_14`, Redis index 3, Kafka topic sạch | QA retest độc lập T21-01…15/M-10/M-11/BUG-327: **79/79 Core non-Kafka + 2/2 Kafka + 39/39 employee + 18/18 catalog + 23/23 form PASS** (161 lượt); M-10 gateway/in-process 403 trước auth; M-11 producer/field 403 + audit DENY không value/PII; T21-12/13/14 Pass; **BUG-327 Resolved** (catalog/employee mode 200, fanout/sync giữ URL); T21-08/11/15 Blocked; **AC-S21-13 vẫn Blocked** vì 9/9 DIRECT runtime (TASK-625/626/627) + M-12 Pending user decision; TASK-611/621/622/623 In Review, không Done/QA Pass | **FAIL — Blocked** |
| 1.5 | 2026-12-14 | `sdlc-qa` | `feat/sprint-21-plugin-direct-db` `bd8b9f4b` + working tree (D-20/D-21 + BUG-328); PostgreSQL 16.16/Redis 7.2/Kafka 7.6.0/MinIO thật; Core targeted 18081/19001/Redis 4; observability 18082/19002/Redis 6; Q13 18180; T21 18280–18292; DB clone `openerp_qa_s21_15_v11b`/`openerp_qa_s21_15_upgrade`; dev web 4200 + backend 8088 | Retest độc lập: **SDK 58/58 + 9 plugin 282/282 + Core targeted 84/84 + observability 3/3 PASS** (427 test); **Q13_E2E_RESULT=PASS**; **T21_3CONTAINER_E2E_RESULT=PASS**; BUG-328 fresh DB/test 6/6 + parity 6 row/3 ACTIVE; browser desktop/mobile 0 `console.error`, overflow 0, ảnh 14–24; **phát hiện BUG-329 High**: V1.0.1 sửa nội dung không bump version → `PLUGIN_MIGRATION_CHECKSUM_MISMATCH: 1.0.1`, bootstrap skip, V1.0.2/BUG-328 không áp dụng trên tenant cũ; AC-S21-06 Fail, AC-S21-13 Blocked; T21-01…15 Pass; không sign-off | **FAIL — Blocked** |
| 1.6 | 2026-12-14 | `sdlc-qa` | `feat/sprint-21-plugin-direct-db` `bd8b9f4b` + working tree W9 (`HANDOFF-S21-039`); PostgreSQL 16.16/Redis 7.2/Kafka 7.6.0 thật; clone `openerp_qa_s21_16_upgrade` từ `openerp_s21v11r2`; Core boot 18091/19091/Redis 5; Core targeted 18081/19001/Redis 4; T21 18280–18292; DB `openerp_test` | Retest độc lập BUG-329/BUG-328: clone history `28ef…` → Core hiện hành áp **V1.0.2**, **0 mismatch**, 16/16 policy `op_plugin_tenant()`; DIRECT bound role không GUC **6 row/3 ACTIVE**, GUC spoof inert, unbound **0**; fresh install GUC unset + grant chỉ `SELECT(id)`; **document-template 16/16 + Core targeted 41/41** (57 test), **T21_3CONTAINER_E2E_RESULT=PASS**, secret/PII scan 0; UI không đổi nên giữ 11 ảnh 1.5; **BUG-328/329 Resolved theo QA**, AC-S21-06/13 Pass, 0 Critical/High; QA sign-off 1.6 | **PASS — QA sign-off** (scope cũ) |
| **2.0** | **2026-12-14** | `sdlc-qa` | HEAD `931df4fd` + working tree reopen (CONF 1.4/TP 1.1/ADR-S21-004 1.4/REV-S21-003 1.4); PostgreSQL 16.16 primary + **replica thật do QA rebuild pg_basebackup** (streaming ≈12ms); Redis 7.2 idx 9; Kafka 7.6; MinIO; DB dedicated `openerp_test_s21qafinal`; port test 0; work order HANDOFF-S21-055 | **Retest scope mở lại, KHÔNG tạo TR thứ hai, giữ 1.0–1.6:** QA tự re-run `s21_grep_evidence.sh` → 0/0/0/0, entity 82/59/82/0 (log 142708Z; log PM 135504Z=4 trước TASK-645); fail-closed sample-driven 9/9 + replica 3/4 (V-S21-88a Fail do harness insert-trước-pause), replica streaming thật; negative REST 7/21 (14 Fail 405, pre-existing); regression gRPC/outbox/SAAS 28/28; TS/i18n 6/6; **AC-S21-19 Blocked** (live PU PoC V-S21-98/99 chưa qua EntityManager/Panache `pu-<plugin>`), **AC-S21-20 KHÔNG** (load N>1 + consumer scale Not Run, 2 cache process-local, O-R21-05 chờ); 6 blocker B1–B6 có owner (receiver/contract/mTLS/harness/405); 0 sản phẩm Critical/High mới; scope re-approval Pending. Không sign-off | **FAIL — Blocked** |
| **2.1** | **2026-12-14** | `sdlc-qa` | HEAD `931df4fd` + working tree reopen (đã có fix TASK-646 B1/B2 + TASK-642 scale); PostgreSQL 16.16 primary + replica thật, Redis 7.2, Kafka 7.6, MinIO; Netty gRPC `forPort(0)` random port, DB disposable `openerp_test_s21grpc_doctpl`/`_notif`; grep log `S21-068_20261214T154212Z_*`; work order HANDOFF-066/067 | **Retest cuối B1/B2, KHÔNG tạo TR thứ hai, giữ 1.0–2.0:** QA tự re-run grep → 0/0/0 (+ string 0, entity 82/59/82/0); `DocumentVerifyGrpcReceiverIntegrationTest` **3/3 PASS** + `NotificationCommandGrpcReceiverIntegrationTest` **3/3 PASS** trên Netty/random port + PG thật (6/6, BUILD SUCCESS); Core client typed gRPC, không REST hop → **B1/B2 Closed**. Scale TASK-642 cited: N=1/2/4 3.77/1.98/3.48 rps health-probe, consumer 53→90 events/s synthetic; business-path/cross-tenant/idempotency NOT done, O-R21-05 pending → **AC-S21-20 KHÔNG** giữ nguyên. **AC-S21-19 Blocked** (live PU PoC V-S21-98/99 chưa chạy). B3/B4/B5/B6 Medium còn mở. **0 Critical/High sản phẩm mở** (BUG-326/327/328/329 Resolved, không defect mới); check-docs exit 0; không ảnh mới (backend-only). **FAIL/Blocked — không sign-off** vì 2 AC chưa thỏa | **FAIL — Blocked (no sign-off)** |
| **3.0** | **2026-12-15** | `sdlc-qa` | HEAD `931df4fd` + working tree reopen 2026-12-15 (typed tranche A/B/C 070/071/072, B1–B6 fix 075/076, grep labels 077, scale round 2/3/4 073/074/078); ADR-S21-004 1.6, REV-S21-003 1.5 PASS; PG primary + replica UP/streaming, Redis 7.2, Kafka 7.6, MinIO, PgBouncer; grep re-run `S21-063_20261214T182735Z` lưu prefix `S21-080_*`; QA handoff 080 | **Chốt cuối — KHÔNG tạo TR thứ hai, giữ 1.0–2.1:** QA tự re-run grep → `0/0/0/0/0`, DENY=16/ALLOWLIST=1, entity 85/59/83/0; đối soát **241 typed-tests** (20+52+169) + live PU PoC V-S21-98/99 2×2 qua EM/Panache thật + V-S21-100 restoration (22/22), REV 1.5 PASS → **AC-S21-19 PASS** (thay Blocked); B5 replica 4/4 (`lag_ms=22871`→HARD_ERROR→recovery) + B6 retired 30/30 (410/404) + B3 4-field restored + B4 token secret scan 0 → **AC-S21-10/13/18 PASS**; scale 4 vòng (S21-051/073/074/078) → **AC-S21-20 PASS theo answer-requirement với nội dung KHÔNG** (36.99/28.48/20.10 rps, 0 leak/0 REST, Kafka 120/120, blocker+owner; KHÔNG phải đã scale). 0 Critical/High, BUG-326…329 Resolved, 0 blocker QA gate; check-docs exit 0 errors[]; một TR, không ảnh mới (backend-only). **QA PASS — sign-off** | **PASS — QA sign-off** |
