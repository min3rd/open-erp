# HANDOFF-S21-065 — QA: final retest scope mở lại vào MỘT TR canonical (2.0)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-065 / Work order output (QA → PM) / Sprint 21 rework |
| Trạng thái / phiên bản / cập nhật | **Prepared 1.0 / 2026-12-14** — đã cập nhật TR canonical, chờ PM đối soát |
| Owner / reviewer | `sdlc-qa` / `sdlc-pm` |
| Input | [HANDOFF-S21-055](./00_HANDOFF-S21-055_qa_canonical_retest.md) (work order); [TR-S21-001 2.0](./02_TR-S21-001_plugin_direct_db_qa.md); [TP-S21-001](./01_TP-S21-001_plugin_direct_db_qa_plan.md) 1.1; CONF-S21-001 1.4; REV-S21-003 1.4 PASS; ADR-S21-004 1.4 |

## 1. TR + baseline + môi trường

- **TR:** `08_testing/02_TR-S21-001_plugin_direct_db_qa.md` — **1.6 → 2.0**, **một file duy nhất**, lịch sử 1.0–1.6 giữ nguyên. Không TR/report thứ hai.
- **Baseline:** HEAD `931df4fdbd8f46582dd3b85e5920e3b513b9a410`, nhánh `feat/sprint-21-plugin-direct-db`, working tree reopen chưa commit.
- **Hạ tầng thật:** PostgreSQL 16.16 primary + **replica thật do QA dựng lại** (profile `replica`, rebuild volume, `pg_basebackup`; `pg_is_in_recovery()=t`, `state=streaming`, `replay_lag≈12ms`); Redis 7.2 (idx 9); Kafka 7.6; MinIO. Vault Exited (không dùng). Không H2, không `.spec.ts`.
- **DB/port:** `openerp_test_s21qafinal` (tạo/xoá trong lượt này — **không** dùng `openerp_test`/`openerp_dev` dùng chung); dev dùng `openerp_test_s21ra/rb/rc/scale/spi`; port test `0` (random, tránh 9001/8081 bị chiếm).
- **Lệnh đã chạy (QA trực tiếp):** `bash scripts/qa/s21/s21_grep_evidence.sh`; `mvn -f src/backend/pom.xml -Dtest=ReplicaFailClosedRoutingTest,RemovedRestDataEndpointsTest test`; `...ReplicaLagProbeIntegrationTest` (với `OPENERP_TEST_REPLICA_JDBC_URL`, probe bật); `...CrossPluginGrpcDualModeGuardTest,CrossPluginWriteAckTimeoutTest,CrossPluginWriteOutboxTest,CrossPluginWriteSaasDispatchTest,CrossPluginWriteSettlementTest,GrpcDispatchTransportTest test`; `node .../check-docs.mjs <TR>`.
- **Lưu ý evidence:** 8 file log mới (`S21-063_20261214T142708Z_*`, `S21-065_01/02/03`) nằm trong `08_testing/evidence/logs/`. Rule `logs/` trong `.gitignore` sẽ ẩn chúng — PM cần `git add -f` nếu muốn đưa vào commit (cùng cách HANDOFF-063b đã làm với bộ 135504Z). QA **không commit/push**.

## 2. Số flow / AC đã kiểm

10 flow (F-01…F-07 lịch sử + F-08 ZERO-REST/Entity, F-09 primary/replica, F-10 scale). AC-S21-01…20 đều có ô kết quả + evidence. Ma trận AC → flow → TC → actual/expected → result → evidence ở mục 2.0 của TR.

## 3. Kết quả Pass/Fail/Blocked/Not Run

| AC | Kết quả |
| :--- | :--- |
| AC-S21-01…07, 09, 11, 12, 14, 15, 17 | **Pass** (regression/ cited; check-docs exit 0) |
| AC-S21-08 (viết lại) | **Blocked** (phụ thuộc AC-S21-19 PoC; injection/param giữ nguyên) |
| AC-S21-10 (siết) | **Blocked** — sample-driven 9/9 Pass, 6 code/TS/i18n 6/6, replica streaming; **V-S21-88(a) real WAL-pause Fail** (harness insert trước pause) |
| AC-S21-13 (viết lại) | core **Pass** / **Blocked** bởi negative 405 |
| AC-S21-16 | **Not Run (N/A)** — DES-UI 0.9.1, không UI mới |
| AC-S21-18 (mới) | **Blocked** — grep call-site=0/semantic đạt; **negative 14 case 405≠404/410** |
| AC-S21-19 (mới) | **Blocked** — 82/59/82/0 + string-based 0 + build cited; **live PU PoC V-S21-98/99 chưa qua `EntityManager`/Panache `pu-<plugin>`** |
| AC-S21-20 (mới) | **Blocked (KHÔNG)** — interleave PASS, grep 0, Kafka partitions 4; load N>1 + consumer scale Not Run; 2 cache process-local |

Tổng test QA trực tiếp: **47 PASS / 15 Fail / 0 error / 0 skip** (fail-closed 9, regression 28, replica 3, negative 7). Build/grep cited từ dev handoffs 054/057/058/059/060/061/062/064.

## 4. Ba con số (theo brief)

- `DATA_CALLSITE_COUNT=0`, `LOGICAL_DATA_GROUP_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0` — **tự re-run** `S21-063_20261214T142708Z` (log PM `135504Z` = 4 trước TASK-645; HANDOFF-064 đóng 3 nhóm D1/D2/D3).
- `STRING_BASED_HIT_COUNT=0` (11 exemption có tên), entity **82 `@Entity` / 59 `PanacheRepositoryBase` / 82 `@RegisterEntity` / 0 `@PluginEntity`** — khớp PM grep.

## 5. Câu trả lời scale-out (AC-S21-20)

**KHÔNG — chưa chứng minh được.** Có: interleave 2×2 PASS (120 vòng), static grep REST=0, Kafka partitions=4. Chưa có: load N=1→2→4 (image `open-erp/backend:scale` chưa build, `compose.up` Not Run), consumer scale/group absent, số liệu throughput/latency/error-rate ở N>1; 2 cache plugin-local (`KioskSecurityService`, `OrgDirectoryService`) vẫn process-local. Ngưỡng O-R21-05 chờ. **Không viết "có điều kiện", không bịa số.** Blocker/owner: TASK-642 (image/harness + Redis client POM + O-R21-05), SRE (broker/consumer group), plugin owner (2 cache).

## 6. Bug / blocker mở

- **Không có bug sản phẩm Critical/High mới.** BUG-326/327/328/329 giữ Resolved từ 1.3–1.6; QA **không tự tạo BUG file** (PM cấp ID).
- **6 blocker (mục 6.0 TR), có owner:** B1 doc-template thiếu `quarkus-grpc`/`@GrpcService` server (High); B2 in-app-notification thiếu receiver `NotificationCommandService` (High); B3 public verify đổi shape response (Medium); B4 gRPC `usePlaintext()` chưa mTLS (Medium); B5 replica lag harness insert-trước-pause (Medium); B6 negative 405 thay 404/410 (Medium). B1/B2 → Core verify/onboarding client **không có receiver production** (test dùng in-process server).
- Nếu PM xác nhận blocker là defect sản phẩm → cấp `BUG-330+`, QA tách file riêng.

## 7. check-docs

`node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_21_plugin_direct_db/08_testing/02_TR-S21-001_plugin_direct_db_qa.md` → **exit 0, errors []** (sau khi tạo handoff này; 43 link / 681 item / 1 document ID).

## 8. Verdict + rủi ro/giới hạn + việc tiếp theo

- **Verdict: FAIL — Blocked, KHÔNG QA sign-off.** Không ký thay PM DoD/khách hàng; scope CONF 1.4 vẫn `Reopened — pending re-approval`.
- **Rủi ro chưa kiểm:** live PU PoC (V-S21-98/99); load/consumer scale thật; receiver gRPC production B1/B2; public verify shape B3; mTLS B4; ngưỡng O-R21-05; PgBouncer/DEDICATED/HPA/encryption at-rest (residual lịch sử).
- **Việc tiếp theo (PM):** đối soát 6 blocker + phán quyết B1/B2/B6; xác nhận amendment (a) ADR 1.4; giữ AC-S21-19 Blocked tới V-S21-98/99; chốt O-R21-05 + TASK-642 scale; xác nhận scope re-approval; quyết BUG ID nếu blocker là defect. QA retest cùng TR (tăng version) khi có fix — không tạo TR thứ hai.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | QA final retest scope mở lại; TR 1.6 → 2.0; verdict FAIL/Blocked; 6 blocker có owner; check-docs exit 0 | `sdlc-qa` theo HANDOFF-S21-055; baseline `931df4fd` |
