# Bảng Theo Dõi Nhiệm Vụ (Task Board)

Bảng này phản ánh tiến độ thực hiện các đầu việc theo quy trình SDLC 9 bước và mô hình Agile Sprint. Phụ trách quản lý: **PM Agent**.

## Trạng thái điều hướng — cập nhật 2026-12-18

Sprint 22 (Modular Monolith cho SME) — **QA `TR-S22-001` 1.3 PASS; PM DoD `REV-S22-001` 1.1 PASS — đủ điều kiện đóng Sprint theo DoD gate (Ready for Closure); Customer acceptance/A-S22/Q-S22 Pending; chưa commit/push**: nguồn = chỉ thị người dùng phiên chính 2026-12-17 *"loại bỏ dạng microservice và plugin hiện tại đi, chuyển về làm monolothic phù hợp cho doanh nghiệp vừa và nhỏ"* + chỉ thị tiếp tục fix vòng 2–3. Hoàn tất 00–09: một backend Quarkus duy nhất (Core + 10 module lib in-process, bỏ plugin-gateway/plugin runtime/gRPC/Kafka), một schema `public` + `tenant_id` + RLS fail-closed + Flyway V12.0.0–V12.12.0, ModuleRegistry/`tenant_modules`/toggle API/public surface Bearer, outbox in-process + SDK port, một web dist `/modules/<key>/` + module admin UI, hạ tầng SME 4 container + `scripts/sme/*`. **Kiểm thử thật PostgreSQL+Redis**: backend full **298 PASS**/0 fail/4 skipped, plugin **195 PASS**, arch 5/5, fix round 1 **25/25**, fix round 2 **27/27**, fix round 3 **25/25** (test mới `PlatformTenantModuleApiTest` 4/4); image backend/web build thật exit 0. **QA TR-S22-001 canonical**: 1.0 FAIL → 1.1 PASS → 1.2 FAIL (phát hiện 5 High: `BUG-708/709/710/711/713` + Low `BUG-712` khi chạy thật `npm run sme:up`) → fix vòng 3 → **1.3 PASS** (2026-12-18): `npm run sme:up` thật trên volume sạch **exit 0/218s, 4/4 healthy**, `sme:doctor` **13/13 PASS**, Flyway 79 → `v12.12.0` + 5 role, readiness 200 UP, first-run READY 10/10, backup→restore 155 bảng/818 dòng drift-free, RAM limit 3,375 GiB ≤ 4 GB / RSS steady ~581,4 MiB, cold boot 134,28s advisory (warm 9,874s); **AC-S22-01…10 10/10 Pass**; Flow 15 Pass/0 Fail/1 Blocked (F-09 baseline BUG-186); TC 20 Pass/0 Fail/1 Blocked (TC-S22-013); QR valid Not Run browser; F-05 Pass 25/25, F-13 Pass 17/17; **24 bug `BUG-689…713` Verified/Done**, còn **`BUG-712` Low Reopened → Sprint 23/backlog**; **0 Critical/High**; 146 ảnh nhúng TR (54+39+21+32). **PM DoD `REV-S22-001` 1.1 PASS** (0 Critical/High, AC-07 Pass) nhưng **Customer acceptance/A-S22/Q-S22 vẫn Pending** (PM không tự ký thay) và **chưa commit/push**; điều kiện còn lại tại REV §6. `check-docs` sprint 22 + `docs/06_user_guides` + mặc định toàn repo 0 lỗi (docs toàn bộ còn lỗi link evidence Sprint 6 tồn từ trước); baseline Sprint 13 85/107 hash giữ nguyên, 21 file đổi có chủ đích, 1 test cũ bị xóa. HEAD `453e9017`, working tree chưa commit; 4 container SME đang running healthy (bàn giao PM), volumes/backups giữ nguyên.

*(Lịch sử quá trình 1.1/1.0 — giữ nguyên đoạn dưới đây)*

Sprint 22 (Modular Monolith cho SME) — **OPEN 2026-12-17 (Implementation: W1–W4-base/W7/W8/W9/W-DOC In Review; W5+W6 In Progress)**: nguồn = chỉ thị người dùng phiên chính 2026-12-17 *"loại bỏ dạng microservice và plugin hiện tại đi, chuyển về làm monolothic phù hợp cho doanh nghiệp vừa và nhỏ"* ([READ-S22-001](../sprints/sprint_22_modular_monolith/00_READING_GUIDE.md) 1.3; [RAW-S22-001](../sprints/sprint_22_modular_monolith/01_raw_notes/01_RAW-S22-001_modular_monolith_requirements.md) 0.2; [ANL-S22-001](../sprints/sprint_22_modular_monolith/02_analysis/01_ANL-S22-001_modular_monolith_analysis.md) 1.0; [BENCH-S22-001](../sprints/sprint_22_modular_monolith/03_benchmarks/01_BENCH-S22-001_modular_monolith_benchmarks.md) 1.0; [CONF-S22-001](../sprints/sprint_22_modular_monolith/04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) 1.0; SOL/ADR/DES/DELIVERY 1.0). Scope: một backend Quarkus duy nhất (Core + 10 module in-process), một web app (module UI same-origin), một PostgreSQL schema thống nhất + `tenant_id`/RLS, module registry/toggle thay plugin lifecycle, bỏ `src/plugin-gateway`/gRPC data plane/Kafka bắt buộc/plugin container/image builder/mTLS/schema `tenant_<id8>_<plugin>`, hạ tầng SME 4 container; giữ nghiệp vụ 10 module, i18n/shared UI/stable ID, RBAC/audit/backup. Reserve `FEAT-77…84`, `TASK-688…760`, `REFACTOR-14…25`, `BUG-689…730`. Scope gate: nguồn chỉ thị người dùng 2026-12-17 + D1–D7 (RAW §2); các giả định A-S22-01…10/Q-S22-01…13 **Pending chờ người dùng xác nhận sau**; PM không tự ký thay khách hàng. Baseline HEAD `453e9017` + 111 file Sprint 13 chưa commit (không revert/ghi đè); không commit/push. Tiến độ 2026-12-17/18: 00–08 hoàn tất — W1–W10/W-DOC In Review (DB V12 + migrator 30/30; backend một artifact + ModuleRegistry/public session; web một dist + mobile; module admin UI; SME compose/scripts/kustomize; rules/blueprint/guides + user guide Sprint 22); backend full **298 PASS**/0 fail/4 skipped, plugin **195 PASS**, arch test 5/5, fix round **25/25 PASS**; package + web build PASS; boot smoke DB sạch `openerp_qa_s22` health UP + first-run/login/modules 200; **QA TR-S22-001 1.0 FAIL → fix 15 bug → retest 1.1 PASS** (flow 12 Pass/0 Fail/4 Blocked; TC 17 Pass/0 Fail/4 Blocked; AC 01–06,08,09,10 Pass, AC-07 Blocked; 15 bug `BUG-689…703` Verified/Done; mở `BUG-704` Medium, `BUG-705` Medium, `BUG-706` Low; 93 ảnh trong TR canonical); **PM DoD `REV-S22-001` 1.0 NOT PASS — chưa đủ điều kiện đóng Sprint** (AC-07 Blocked + 4 TC Blocked + 2 Medium/1 Low mở + A/Q & customer acceptance Pending; điều kiện tại REV §6); `check-docs` sprint 22 + mặc định toàn repo 0 lỗi (docs toàn bộ còn 10 lỗi có sẵn sprint 6/13); baseline Sprint 13 97/107 hash giữ nguyên; **không commit/push**; HEAD `453e9017`, working tree ~1105 mục chưa commit.

Sprint 21 (Plugin Direct DB Access) — **CLOSED 2026-12-15 (scope mở lại) — QA `TR-S21-001` 3.0 PASS sign-off, PM DoD `REV-S21-002` 5.0 CLOSED**: 19 AC Pass/0 Fail/0 Blocked/1 N-A; 0 Critical/High; 68 item file đối soát Done/Resolved/Deferred (`TASK-624` Low Deferred backlog Sprint 22; 6 file `TASK-642/647/648/649/650/651` tạo bổ sung khi đối soát closure từ reservation + handoff/TR); B1–B6 đóng; option (b) 9/9 plugin typed Entity/Repository (`createNativeQuery`=0, grep 0/0/0/0/0), live PU PoC V-S21-98/99/100, 241 test PASS; zero-REST cross-plugin gRPC/Kafka; primary/replica fail-closed; ADR-S21-004 1.6 / REV-S21-003 1.5 PASS. "auto scale nổi không?" = **KHÔNG, chưa chứng minh được trên host đơn 8-vCPU** (4 vòng đo thật, blocker+owner; AC-S21-20 đạt ở mức trả lời kèm evidence, KHÔNG phải đã scale); B4 service-token **KHÔNG mTLS** (backlog PM/SRE). Baseline HEAD `20dbe9d6`; uỷ quyền đóng: yêu cầu trực tiếp người dùng phiên chính 2026-12-15 ("đóng sprint 21 đi nhé", chuyển tiếp qua điều phối) — PM ghi nhận nghiệm thu, không tự ký thay khách hàng; không commit/push/PR/tag/release; PR #171 giữ nguyên; `check-docs` 0 error. *(Dòng NOT PASS bên dưới là lịch sử quá trình.)* — **REWORK COMPLETED — NOT PASS / KHÔNG đóng (2026-12-14)**: QA `TR-S21-001` **2.1 FAIL/Blocked** (REST data=0, string-based=0, entity 82/59/82/0, B1/B2 High đóng; AC-S21-19 Blocked live PU PoC, AC-S21-20 **KHÔNG** scale chưa chứng minh; 0 Critical/High bug); PM DoD `REV-S21-002` **3.0 NOT PASS** — 2 AC chưa đạt nên Ready for Closure = KHÔNG, không DONE/CLOSED; scope re-approval + khách hàng Pending; HEAD `931df4fd`, working tree chưa commit, PR #171 giữ nguyên. Câu trả lời "auto scale nổi không?" = **KHÔNG, chưa chứng minh được**. *(Dòng REOPEN bên dưới là lịch sử quá trình.)* — **REOPENED FOR FULL REWORK 2026-12-14 (chỉ thị mới, KHÔNG tạo Sprint 22)**:Closure technical 1.24 bị supersede; đảo Q6 (Entity/Repository, bỏ string table/column) & Q7 (cross-plugin data gRPC/Kafka, xóa hết REST) + yêu cầu bằng chứng "auto scale nổi không?". `READ-S21-001` 1.25 §0; reservation mới `TASK-631+`/`REFACTOR-10+`/`BUG-330+`/`ADR-S21-004`. CONF 1.3/TR 1.6/REV 2.0 cũ chỉ là lịch sử. *(Dưới đây là trạng thái cũ trước khi mở lại — giữ làm lịch sử.)* — QA `TR-S21-001` **1.6 PASS sign-off** (16 AC Pass/0 Fail/0 Blocked/1 N/A; 57 test retest + 427 test 1.5 PASS; T21 3-container PASS; Q13 PASS; browser 11 ảnh 0 console.error; BUG-326/327/328/329 Resolved; 0 Critical/High) và PM DoD `REV-S21-002` **2.0 PASS**. 9/9 plugin DIRECT runtime (mode 9/9, 36/36 HTTP 200, DIRECT pool 9/9, regression 65/65, retirement switch 410/rolled back); DECISIONS D-19 TOC filter, D-20 legacy endpoint plugin-scoped, D-21 inbox system columns + Core legacy dispatch, D-22 migration immutability/quyền `SELECT(id)`. Residual OBS-01…09/D-16 (plugin.key static, cold-start, UI nền, PgBouncer transaction pooling, container-mode manifest refresh) → backlog Sprint 22. Chi tiết: [READ-S21-001](../sprints/sprint_21_plugin_direct_db/00_READING_GUIDE.md) 1.24; [TR-S21-001 1.6](../sprints/sprint_21_plugin_direct_db/08_testing/02_TR-S21-001_plugin_direct_db_qa.md); [REV-S21-002 2.0](../sprints/sprint_21_plugin_direct_db/09_review/02_REV-S21-002_pm_dod_gate.md).

Sprint 22 — Modular Monolith cho SME: **PM DoD `REV-S22-001` 1.1 PASS (đủ điều kiện đóng Sprint theo DoD gate, Ready for Closure)**; QA `TR-S22-001` 1.3 PASS; chờ người dùng xác nhận A-S22/Q-S22 + nghiệm thu khách hàng (Customer acceptance Pending) và chỉ thị commit/push; residual `BUG-712` Low → Sprint 23, F-09 Blocked baseline BUG-186, QR valid Not Run browser, cold boot advisory. Chi tiết: [READ-S22-001](../sprints/sprint_22_modular_monolith/00_READING_GUIDE.md) 1.9, [TR-S22-001 1.3](../sprints/sprint_22_modular_monolith/08_testing/02_TR-S22-001_modular_monolith_acceptance.md), [REV-S22-001 1.1](../sprints/sprint_22_modular_monolith/09_review/01_REV-S22-001_modular_monolith_dod_review.md).

Sprint đã đóng gần nhất: **Sprint 21 — Plugin Direct DB Access** ([Index 21](../sprints/sprint_21_plugin_direct_db/00_READING_GUIDE.md) 1.28) — **CLOSED 2026-12-15 (scope mở lại)**: QA `TR-S21-001` 3.0 PASS sign-off, PM DoD `REV-S21-002` 5.0, 0 Critical/High, nghiệm thu người dùng ghi nhận từ yêu cầu đóng Sprint ("đóng sprint 21 đi nhé"); giới hạn: scale chưa chứng minh (KHÔNG theo AC-S21-20 answer-requirement), B4 token-only không mTLS, residual backlog Sprint 22. Trước đó: [Sprint 20 — One-click On-Premise](../sprints/sprint_20_one_click_onpremise/00_READING_GUIDE.md) **CLOSED hoàn toàn — PR #170 merged `ac04433e` (2026-12-09)**; [Sprint 12 — Plugin Office WebApp](../sprints/sprint_12_office_webapp/00_READING_GUIDE.md) — ✅ **CLOSED 2026-12-05** ([REV-S12-001 2.0](../sprints/sprint_12_office_webapp/09_review/01_REV-S12-001_sprint_12_dod_review.md)): PM DoD PASS theo chỉ đạo Chủ dự án, **0 `Critical`/`High` mở**; F2/F3 Medium accepted backlog; PowerPoint ngoài phạm vi đóng (`TASK-476`/`TASK-548` giữ backlog). Scope: plugin `office-webapp` (Word/Excel/PDF + Office Shell, lưu trữ phiên bản theo tenant qua ERP Storage, cảnh báo nháp IndexedDB/drawer, mở tệp toàn hệ thống trong tab mới); smoke **679/679**; backend **20/20** trên PostgreSQL + MinIO thật; Web/Mobile build PASS; i18n 0 missing; QA [TR-S12-017 2.1](../sprints/sprint_12_office_webapp/08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md). Trước đó: Sprint 07 đóng 2026-11-02; Sprint 06 và 05 đóng 2026-10-29.

Sprint 16 (Document Template) — **READY FOR OWNER ACCEPTANCE 2026-12-06**: UI remediation theo yêu cầu Chủ dự án đã hoàn tất; [`TASK-551`](../sprints/sprint_16_plugin_document_template/07_items/TASK-551_ui_readability_density_and_interaction_remediation.md) và `BUG-292`…`BUG-300` đều `Done (QA)`. QA canonical [`TR-S16-001` 4.3](../sprints/sprint_16_plugin_document_template/08_testing/01_TR-S16-001_sprint_16_qa.md) **PASS**, 0 `Critical`/`High`/`Medium`/`Low` mở; PM DoD [`REV-S16-001` 2.0](../sprints/sprint_16_plugin_document_template/09_review/01_REV-S16-001_sprint_16_dod_review.md) PASS. Kết quả: 0 khóa i18n/enum/UUID thô trong text-title-aria, Sticky Table + URL state + Context Menu, mobile 19 màn/trạng thái 0 control `< 40×40`, 0 `console.error`; backend 8/8, UI audit 0 lỗi. Hardening ngoài phạm vi: `TASK-S16-008` (Medium), `TASK-S16-010` (Low), `TASK-552`/`TASK-553` (Medium backlog). **Sprint 16 chưa đóng**, chờ Chủ dự án nghiệm thu.

Sprint 21 (Plugin Direct DB Access) — **SCOPE APPROVED Q1–Q14 + A1/A2/A3 (`CONF 1.3` 2026-12-12); `REV-S21-001` 1.6 PASS (0 Critical/High/Medium; 4 Low `S-36`..`S-39`); DESIGN READY = READY (`SOL 1.0`, `ADR-001 0.9`, `ADR-003 1.2`, `DES-ARCH 0.12`, `DES-DB 0.12`, `DES-API 1.4`); 44 ITEMS (`FEAT-71…74`, `TASK-596…630`, `REFACTOR-7…9`, `BUG-326/327` Resolved); ĐANG MỞ STAGE 07–08 TRIỂN KHAI 100% PHẠM VI (`TASK-621…630`, `TASK-609/611/612`)**: [READ-S21-001](../sprints/sprint_21_plugin_direct_db/00_READING_GUIDE.md) 1.19; trên nhánh `feat/sprint-21-plugin-direct-db` (đồng bộ `origin/develop` `bd8b9f4b` + fix conflict `PluginMigrationExecutor`/`V1.0.1`), người dùng đã chốt **A1** (`M-12` Phương án B: `ack-timeout` 1800s > ~1055s + ops replay có kiểm soát), **A2** (`TASK-627` 10 contract views `api_*_v` gồm PII allowlist `api_employee_profile_v` 32 cột & `api_form_response_v` 11 cột) và **A3** (100% phạm vi gồm legacy S-30 target & PgBouncer/MinIO/Vault/Replica/Prometheus/plugin clients/E2E 3 container). BA hoàn tất `CONF 1.3`; Architect (`HANDOFF-S21-028`) bàn giao `SOL 1.0`/`ADR-001 0.9`/`ADR-003 1.2`/`DES 0.12/0.12/1.4`; reviewer độc lập (`HANDOFF-S21-029`) ký **`REV-S21-001` 1.6 PASS**; PM chốt **Design ready = READY** (gắn `S-36`..`S-39` vào `TASK-627/628`) và mở rộng **44 item** (`TASK-628..630` + `TASK-624` active To Do). Kết quả QA trước Stage 07 (`TR-S21-001` 1.4) vẫn `FAIL/Blocked` (9 AC Pass/7 Blocked/1 N/A; `BUG-326/327` Resolved) và PM DoD `REV-S21-002` 1.6 `NOT PASS` chờ hoàn tất `TASK-621..630` + QA retest & `check-docs` PASS. Không commit/push khi chưa hoàn tất Sprint 21. *(Lịch sử các vòng trước xem tại [READ-S21-001](../sprints/sprint_21_plugin_direct_db/00_READING_GUIDE.md) §10/§13.)*

Sprint 20 (One-click On-Premise) — **QA PASS LOCAL D4/1.3; BUG-324 FIXED; PR #170 MERGED (ac04433e); CLOSED HOÀN TOÀN 2026-12-09**: [READ-S20-001](../sprints/sprint_20_one_click_onpremise/00_READING_GUIDE.md) 1.8 mở pack `sprint_20_one_click_onpremise` theo yêu cầu trực tiếp của người dùng: gói cài một lệnh cho công ty nhỏ on-premise, topology 4–5 container, single-company, backup/restore/doctor, giữ tương thích multi-tenant SaaS. Người dùng chốt Q1 8 vCPU/16 GB/160 GB, Q3 plugin in-process cho `SINGLE_COMPANY` (SaaS giữ plugin-container), Q6 offline ngay, Q10 ≤100 user/≤25 đồng thời. Ngày **2026-12-08** người dùng điều chỉnh phạm vi bằng chứng: **một lệnh cài local Windows 10 + Docker Desktop mở `http://localhost:8080`**, không test VM/HTTPS/air-gap/ngoài; reverse proxy/TLS chỉ hướng dẫn docs (`CONF-S20-001` 1.2 §4.3). D3 hoàn thiện installer local + sửa `BUG-316/320/321/322/323`; QA canonical [`TR-S20-001` 1.2](../sprints/sprint_20_one_click_onpremise/08_testing/02_TR-S20-001_sprint_20_qa.md) **PASS — local acceptance scope**: LAS-01…LAS-08 Pass, **0 Critical/High/Medium/Low mở**, 5 bug **Done (QA)**; một lệnh cài exit 0/454 s, rerun 16 s, 4/4 container healthy, first-run 1 BUSINESS + 1 TENANT_ADMIN, login 200, 9/9 plugin ACTIVE, tenant thứ hai 403 + audit trước/sau first-run, backup/restore/doctor/compose smoke Pass, 7/7 backend test PostgreSQL/Redis thật, `check-docs` exit 0. PM [`REV-S20-001` 1.6](../sprints/sprint_20_one_click_onpremise/09_review/01_REV-S20-001_sprint_20_dod_review.md) **DoD MET local**, **Customer acceptance Approved**, Sprint **CLOSED hoàn toàn — local acceptance scope (D4)**; **PR #170 đã merge** bởi `min3rd` ngày 2026-12-09, merge commit **`ac04433e`**; `origin/develop` chứa `001dc489`/`b2a2e8cb`/`ac04433e`, remote feature branch đã xoá. D4 sửa `BUG-324` High (plugin runtime asset 414 do `plugin_token` JWT 4,3 KB > `max-initial-line-length` 4.096): thêm giới hạn 16 KiB + nginx buffer/log redaction, rebuild/redeploy; `TR-S20-001` 1.3 browser **9/9 plugin** render, asset 200, 0 `console.error`, 11 ảnh nhúng, backend 7/7 PostgreSQL/Redis thật. `FEAT-65…70`/`TASK-576…595`/`BUG-311…324` **Done**; **không còn việc mở**. VM Linux/HTTPS thật/air-gap/upgrade/rollback/SaaS container/full suite/UI touch target là **backlog production hardening** tại REV §3; không tuyên bố production Pass, không mở lại Sprint.

Sprint 19 (Platform Hardening) — **CLOSED 2026-12-15; QA PASS 32/32 AC; `REV-S19-001` 1.6 CLOSED; nghiệm thu người dùng ghi nhận từ yêu cầu trực tiếp phiên chính 2026-12-15** (*"hoàn thành sprint 19 đi nhé và tạo PR đóng sprint đi"*, chuyển tiếp qua điều phối; PM ghi nhận, không tự ký thay khách hàng): [READ-S19-001](../sprints/sprint_19_platform_hardening/00_READING_GUIDE.md) 1.8, `CONF-S19-001` **Owner-directed implementation** (không phải chữ ký khách hàng). Kết quả: full backend suite **323 tests / 0 failures / 0 errors / 0 skipped, BUILD SUCCESS** (15m39s; PostgreSQL/Redis thật, không H2; OCI **4/4**); gateway module **7/7**, proto compat **2/2 + 5/5**; **G2** JPA/EntityManager Database-per-Tenant + provisioning/backup/health + **5 job tenant context 14/14 PASS**; **G3** gateway 2 replica + kill pod thật **FAILOVER_PASS**, recovery 2/2; **G4** Kafka production/DLQ/retention/metrics PASS; G5 runtime **12/12** + route/data rollback; G6 catalog 2/2 + route-change **2/2** + stable ID **1.398/0**, build **11/11**, DOM 8+3 màn 0 trùng, `npm ci` CLI/web/mobile exit 0; G7 PDF **679/0** office + Playwright **8/8** desktop/mobile (progress/cancel/oversize/decrypt), 10 ảnh; G8 login 6/6 + K8s/OCI PASS + **OTel full-chain web `c8a40e…` 72 span/10 check + Kafka tenant `6b1d9e…` 14/14** (AC-S19-31/32 Pass). `BUG-301`–`BUG-310` **Resolved**; **0 mọi mức mở**; `TASK-560` backlog carry-over có owner/đích (ghi tại REV-S20-001). QA canonical [`TR-S19-001` 1.7](../sprints/sprint_19_platform_hardening/08_testing/02_TR-S19-001_platform_hardening_qa.md) **PASS**; PM [`REV-S19-001` 1.6](../sprints/sprint_19_platform_hardening/09_review/01_REV-S19-001_sprint_19_dod_review.md) **CLOSED**; code Sprint 19 đã commit `8281238e` trong `origin/develop` — closure 2026-12-15 là docs-only, commit/push/PR theo chỉ thị người dùng (branch `docs/sprint-19-closure`).

Trạng thái thực tế các sprint gần: **Sprint 13–18 chỉ có bước 00–04** (RAW/ANL/BENCH/CONF); Sprint 17 `CONF-S17-001` và Sprint 18 `CONF-S18-001` đã Approved 2026-11-15 nhưng **chưa có `05_solutions/`/`06_designs/`/item**. Sprint 10 (Payroll) và Sprint 11 (KPI) đang thực hiện. Trạng thái chuẩn lấy từ từng Sprint-Pack, không suy từ cây thư mục.

[TASK-349](../sprints/sprint_03_plugin_manager/07_items/TASK-349_standardize_sdlc_and_developer_documentation.md) — chuẩn hóa phối hợp agent, đánh số/viết docs và onboarding dev; trạng thái xem tại item. [REV-S03-004](../sprints/sprint_03_plugin_manager/09_review/04_REV-S03-004_sdlc_workflow_review.md) chứa review/kiểm chứng của thay đổi tài liệu, không là QA sản phẩm.

**2026-11-02 (SPRINT 07 CLOSED): chủ dự án duyệt PM DoD + nghiệm thu trực tiếp ("ok đóng sprint 7 tại đây, commit sạch sẽ nhé") — [REV-S07-001](../sprints/sprint_07_plugin_employee/09_review/01_REV-S07-001_sprint_07_dod_review.md) **1.3 CLOSED**, Sprint 07 **CLOSED 2026-11-02**. Trước đó cùng ngày: hoàn tất hạng mục deferred cuối **[TASK-442](../sprints/sprint_07_plugin_employee/07_items/TASK-442_employee_wc_signed_url_download.md)** — WC employee **1.1.23** tải tài liệu qua **signed URL** (thay blob + JWT), QA runtime PASS cả 2 nhánh HR + self-service, 0 console error (TR-S07-001 **1.19** mục 2.7); DES-API **1.1** bổ sung 3 endpoint signed-url; TASK-430/432 đồng bộ Done (QA); REV **1.2** xác nhận **0 item deferred còn mở**. Kiểm chứng 2026-11-01: backend **254/254 PASS**, signed URL E2E **9/9**, employee 1.1.22 + catalog 1.0.10 ACTIVE. **0 Critical/High; 0 Medium/Low chuyển tiếp.**

**2026-10-29 — Sprint 07 kickoff (Draft/Pending):**

- Chủ dự án yêu cầu plugin `employee`: định nghĩa thân phận nhân viên của một tài khoản trong tenant; quản lý thông tin nhân viên; hai chế độ **HR Admin quản lý tenant/chi nhánh** và **nhân viên tự quản lý hồ sơ cá nhân**; tham khảo phần mềm khác và đặt câu hỏi làm rõ.
- Tạo [READ-S07-001](../sprints/sprint_07_plugin_employee/00_READING_GUIDE.md), [RAW-S07-001](../sprints/sprint_07_plugin_employee/01_raw_notes/01_RAW-S07-001_employee_plugin_requirements.md), [ANL-S07-001](../sprints/sprint_07_plugin_employee/02_analysis/01_ANL-S07-001_employee_identity_and_data_model.md), [ANL-S07-002](../sprints/sprint_07_plugin_employee/02_analysis/02_ANL-S07-002_admin_management_and_self_service.md), [BENCH-S07-001](../sprints/sprint_07_plugin_employee/03_benchmarks/01_BENCH-S07-001_employee_profile_and_self_service.md), [CONF-S07-001](../sprints/sprint_07_plugin_employee/04_confirmation/01_CONF-S07-001_sprint_07_scope_and_questions.md).
- **CONF-S07-001 Draft 0.6**: **55/55 câu đã trả lời**; 37 AC nháp; scope gồm employee + **organization plugin tách khỏi Core** + **tenant switcher header**; **2 lớp assignment** (org access + employee HR) + offboarding guard. **Chưa duyệt scope/AC, chưa cấp task, chưa code**.
- **Design APPROVED 1.0** (2026-10-30); cấp **FEAT-36** (TASK-426…429), **FEAT-37** (TASK-430…436), **FEAT-38** (TASK-437…438).
- **TASK-426 In Progress**: scaffold `plugins/organization` (key `org-structure`), schema 5 bảng, model/DTO/service/resource, bootstrap endpoint; `plugin.json` validate PASS, Maven tests PASS; seed runtime pending.
- **TASK-427 In Progress**: CRUD branch/department/membership/branch-access, validation/cycle/primary, outbox rows; validate/test PASS; projection sender TASK-428.
- **TASK-428 In Progress**: Core projection migration/service/internal API + SecurityContext fallback; backend package PASS; cutover pending.
- **TASK-437 In Progress**: switch-tenant + me/tenants endpoint; backend package PASS; tests/audit pending.
- **Vertical slice build**: plugins tests PASS (notification/org/employee), backend package PASS, web/mobile build PASS, i18n 13 locale PASS, org/employee WC build PASS.
- **HANDOFF-S07-001**: QA partial; chưa cutover, chưa binary docs/approval nhiều cấp/onboarding/campaign/privacy, chưa employee admin UI/mobile plugin screen.
- **Runtime**: Docker Postgres/Redis chạy; backend `mvn test` PASS; plugins tests PASS; employee link/unlink endpoints added.
- **QA lần 4 (2026-10-30)**: cài `org-structure` 1.0.0 + `employee` 1.0.4 cho tenant `minhvv`; browser tenant minhvv employee/organization **4/4 PASS**, 0 console error. BUG-173 artifact storage volume resolved; ảnh inline trong TR.
- Quyết định lớn: organization giữ branch/department + access membership; employee giữ HR assignment; Core projection merge; big-bang migration; đổi namespace/entity; switcher trong employee header dùng auth Core. Cập nhật docs/README + developer reading guide + work log + changelog.

2026-10-05: TASK-349 và các finding [TASK-351](../sprints/sprint_03_plugin_manager/07_items/TASK-351_clarify_tenant_scope_in_documentation.md)/[TASK-352](../sprints/sprint_03_plugin_manager/07_items/TASK-352_clarify_mobile_list_route_rollout.md) Done sau document review độc lập.

2026-10-27 (RE-CHECK): chủ dự án yêu cầu kiểm tra lại Sprint 05 — phát hiện **catalog đang là module core in-process**, trái mô hình plugin độc lập Sprint 03. Tạo [BUG-135](../sprints/sprint_05_catalog_plugin/07_items/BUG-135_catalog_not_independent_plugin.md) (High) + [BUG-136](../sprints/sprint_05_catalog_plugin/07_items/BUG-136_locked_plugin_uninstall_not_blocked.md) (High); bác D1 của SOL-S05-001; đánh dấu FEAT-30 **Blocked**; QA sign-off cũ bị thu hồi. Chủ dự án chọn **hướng B** — plugin package trong monorepo: [ADR-S05-001](../sprints/sprint_05_catalog_plugin/05_solutions/02_ADR-S05-001_catalog_independent_plugin.md) + [TASK-394…398](../sprints/sprint_05_catalog_plugin/07_items/).

2026-10-27 (P4.1): thêm [TASK-399](../sprints/sprint_05_catalog_plugin/07_items/TASK-399_plugin_ui_registry_dynamic_host.md) — menu lấy từ `/api/v1/plugins/ui-manifest`, host cố định `/apps/:pluginKey`, bỏ import/native route catalog khỏi core; [TASK-400](../sprints/sprint_05_catalog_plugin/07_items/TASK-400_docker_only_local_environment.md) — web/backend/plugin/UI build chạy 100% Docker. Browser xác nhận menu + iframe; tắt plugin ⇒ menu mất, bật lại ⇒ trở lại. QA/closure vẫn chờ TASK-398.

2026-10-28 (BUG-149): [BUG-149](../sprints/sprint_05_catalog_plugin/07_items/BUG-149_catalog_admin_duplicate_override.md) Resolved — admin list dùng `MERGED_LIST` theo code, chỉ hiện bản tenant khi có ghi đè; migration V5.3.1. Browser COMMUNE `q=10003` → 1 dòng tenant, badge Ghi đè.

2026-10-28 (BUG-150): [BUG-150](../sprints/sprint_05_catalog_plugin/07_items/BUG-150_plugin_enable_runtime_not_ready.md) Resolved — Docker health poll `/q/health/ready`; disable 2s, enable 23s rồi runtime trả 200 ngay, không còn 503.

2026-10-29 (SPRINT 06 KICKOFF): khởi tạo Sprint-Pack 06 — [READ-S06-001](../sprints/sprint_06_plugin_dev_platform/00_READING_GUIDE.md), [RAW-S06-001](../sprints/sprint_06_plugin_dev_platform/01_raw_notes/01_RAW-S06-001_plugin_dev_platform_requirements.md), [ANL-S06-001](../sprints/sprint_06_plugin_dev_platform/02_analysis/01_ANL-S06-001_template_and_cli_interactive.md), [ANL-S06-002](../sprints/sprint_06_plugin_dev_platform/02_analysis/02_ANL-S06-002_core_rendered_ui_slots.md), [CONF-S06-001](../sprints/sprint_06_plugin_dev_platform/04_confirmation/01_CONF-S06-001_sprint_06_scope_and_questions.md). 3 luồng: template zero-DB, CLI interact, Core render slot/contribution. **Chờ chủ dự án trả lời Q1–Q16**; chưa cấp task/bug.

2026-10-29 (QA SPRINT 06): [TR-S06-001](../sprints/sprint_06_plugin_dev_platform/08_testing/02_TR-S06-001_sprint_06_test_report.md) 1.3 — **QA PASSED/SIGN-OFF + final re-check 11/11**. Fix 7 bug BUG-154…160; AC-05/11/16 PASS. Backend 32/32, CLI 11/11, web/mobile build PASS, i18n 13 locale; desktop + mobile 0 console error/overflow 0. Ảnh `evidence/sprint_06_final/`; user guide UG-S06-001 1.2 (9 ảnh). Còn PM DoD/customer acceptance.

2026-10-29 (POST-CLOSURE): [TASK-425](../sprints/sprint_06_plugin_dev_platform/07_items/TASK-425_remove_plugin_screen_host_header.md) **Done (QA)** — bỏ header Core “tên screen + pluginKey + Về danh sách plugin” khỏi mọi màn hình plugin; web build + browser PASS, 0 console error. Sprint 06 vẫn CLOSED.

2026-10-29 (SPRINT 06 CLOSED): [REV-S06-001](../sprints/sprint_06_plugin_dev_platform/09_review/01_REV-S06-001_sprint_06_dod_review.md) **PM DoD PASS + khách hàng nghiệm thu** — Sprint 06 **CLOSED 2026-10-29**. 22/22 AC, 0 Critical/High; backend 32/32, CLI 11/11, web/mobile build PASS; Q20 bell drawer 19/19. Rà developer/deployment/CLI docs; bỏ bảng `tenant_notifications`; plugin `in-app-notification` 1.0.7, catalog 1.0.9.

2026-10-29 (SPRINT CLOSED): [REV-S05-001](../sprints/sprint_05_catalog_plugin/09_review/01_REV-S05-001_sprint_05_dod_review.md) **PM DoD PASS + khách hàng nghiệm thu** — Sprint 05 **CLOSED**. Chủ dự án chỉ đạo trực tiếp “ok chốt xong sprint 5”. Backlog Medium: [TASK-407](../sprints/sprint_05_catalog_plugin/07_items/TASK-407_cli_scaffold_zero_db.md).

2026-10-29 (CLOSURE PREP): chốt [TASK-394](../sprints/sprint_05_catalog_plugin/07_items/TASK-394_scaffold_catalog_plugin_package.md)/[TASK-395](../sprints/sprint_05_catalog_plugin/07_items/TASK-395_catalog_schema_tenant_system_migration.md) **Done (QA)**; [FEAT-30](../sprints/sprint_05_catalog_plugin/07_items/FEAT-30_catalog_core_plugin.md) **Done (QA)**; TASK-375…393 đánh dấu superseded; tạo [REV-S05-001](../sprints/sprint_05_catalog_plugin/09_review/01_REV-S05-001_sprint_05_dod_review.md) (Ready for PM/customer). Cập nhật deployment/developer guides + e2e script shared runtime; tạo [TASK-407](../sprints/sprint_05_catalog_plugin/07_items/TASK-407_cli_scaffold_zero_db.md) (Medium backlog: CLI scaffold zero-DB).

2026-10-28 (TASK-406): [TASK-406](../sprints/sprint_05_catalog_plugin/07_items/TASK-406_plugin_runtime_per_version.md) **Done (QA)** 2026-10-29 — runtime dùng chung **1 container/version** thay vì mỗi tenant; deployer idempotent, gateway mint service token theo request, bootstrap tenant sau commit, disable không undeploy, uninstall/upgrade dọn theo ref-count cùng scope. Dừng `catalog-dev`/`catalog-e2e-dev` (chuyển profile test). Backend 268 test PASS; QA desktop/mobile PASS (TR-S05-004).

2026-10-28 (TASK-404): [TASK-404](../sprints/sprint_05_catalog_plugin/07_items/TASK-404_catalog_item_relation_workspace_ux.md) **Done (QA)** 2026-10-29 — item drawer tab theo quan hệ, vùng Cha/Con nhóm `Quan hệ · Loại con`, thêm/gỡ edge, tạo nhanh con, tạo loại con inline; lưu xong giữ drawer để thao tác quan hệ. QA: Hà Nội 126 con COMMUNE/13 trang, tạo nhanh QA406T → 127 và giữ form, i18n 13 locale, desktop + mobile 390×844 0 console error (TR-S05-004).

2026-10-28 (TASK-405): [TASK-405](../sprints/sprint_05_catalog_plugin/07_items/TASK-405_catalog_type_list_remove_inline_actions.md) Done (dev) — bỏ cụm nút Sửa/Quyền/Sync inline dưới loại đang chọn; thao tác qua menu ⋮/context menu, thêm `Sync từ hệ thống` cho loại clone.

2026-10-28 (UX backlog): thêm [TASK-404](../sprints/sprint_05_catalog_plugin/07_items/TASK-404_catalog_item_relation_workspace_ux.md) — **Approved scope**: màn thêm/sửa bản ghi danh mục cho phép tạo quan hệ cha/con với loại khác và khai báo con theo từng loại/quan hệ; 1 tab/quan hệ + nhóm loại con có badge/filter, tách vùng Là cha/Là con, + tạo loại con, + tạo nhanh con, cập nhật tại chỗ, lỗi inline, unsaved-item disabled. High, Sprint 05.

2026-10-28 (QA FEAT-31/32): [TR-S05-003](../sprints/sprint_05_catalog_plugin/08_testing/04_TR-S05-003_feat31_32_test_report.md) **PASS** — [FEAT-31](../sprints/sprint_05_catalog_plugin/07_items/FEAT-31_catalog_type_relations_child_picker.md) Done (QA): relations + backfill + cycle + type/edge drawer. [FEAT-32](../sprints/sprint_05_catalog_plugin/07_items/FEAT-32_catalog_tenant_system_type_clone_sync.md) Done (QA): clone 3.355 item/3.319 edge, preview 0, sync OVERRIDE, platform sync + audit. BUG-152/153 fixed. Còn User Guide + PM DoD.

2026-10-28 (FEAT-31/32 dev): [FEAT-31](../sprints/sprint_05_catalog_plugin/07_items/FEAT-31_catalog_type_relations_child_picker.md) — bảng `catalog_type_relations`, API `GET/PUT /types/{code}/relations`, type drawer chọn loại cha/con, edge drawer thêm con; migration `V5.4.0` + plugin `V1.0.1`. [FEAT-32](../sprints/sprint_05_catalog_plugin/07_items/FEAT-32_catalog_tenant_system_type_clone_sync.md) — cột `system_*_id`, clone cụm loại system + item/edge/relation, xoá clone, tenant sửa system type tự clone khi Lưu; migration `V5.5.0` + plugin `V1.1.0`. Sync preview/apply còn lại.

2026-10-28 (BUG-151): [BUG-151](../sprints/sprint_05_catalog_plugin/07_items/BUG-151_plugin_host_duplicate_header.md) Resolved — ẩn header host khi plugin dùng iframe (hết lặp tiêu đề), iframe lấp đúng chiều cao; tiêu đề plugin có margin.

2026-10-28 (UI fixes): [BUG-146](../sprints/sprint_05_catalog_plugin/07_items/BUG-146_catalog_column_sort_missing.md) Resolved — sort động allowlist, header click + URL; [BUG-147](../sprints/sprint_05_catalog_plugin/07_items/BUG-147_catalog_page_size_missing.md) Resolved; [BUG-148](../sprints/sprint_05_catalog_plugin/07_items/BUG-148_catalog_fixed_header_footer.md) Resolved — flex layout cố định header/sidebar/footer, chỉ bảng cuộn.

2026-10-28 (FEAT-32 decisions): chốt clone khi Lưu, clone **toàn bộ cụm quan hệ** + metadata/item/edge, sync tất cả kèm preview xung đột (`OVERRIDE/SKIP/MERGE`), sync item/edge mới ngoài fan-out, platform sync hộ tenant có audit. Chưa code; cần design DB/API/UI.

2026-10-28 (backlog UI/type): thêm [BUG-146](../sprints/sprint_05_catalog_plugin/07_items/BUG-146_catalog_column_sort_missing.md) (thiếu sort cột), [BUG-147](../sprints/sprint_05_catalog_plugin/07_items/BUG-147_catalog_page_size_missing.md) (thiếu chọn số dòng/trang), [BUG-148](../sprints/sprint_05_catalog_plugin/07_items/BUG-148_catalog_fixed_header_footer.md) (header/footer cuộn theo nội dung), [FEAT-32](../sprints/sprint_05_catalog_plugin/07_items/FEAT-32_catalog_tenant_system_type_clone_sync.md) (tenant clone/sync system type). FEAT-32 High, dự kiến Sprint 06; chưa code.

2026-10-28 (BUG-145 + FEAT-31): [BUG-145](../sprints/sprint_05_catalog_plugin/07_items/BUG-145_catalog_pagination_page2_repeats.md) Resolved — gateway page 0-based, trang 2 hiển thị đúng. [FEAT-31](../sprints/sprint_05_catalog_plugin/07_items/FEAT-31_catalog_type_relations_child_picker.md) Approved scope (quan hệ cha/con loại + picker dữ liệu con); chưa code, dự kiến Sprint 06.

2026-10-28 (TASK-403): mobile plugin host Done — iframe plugin + `readonly=1`, token refresh; plugin UI ẩn write actions/menus, CSS touch ≥40px. QA 390×844: 20 rows, overflow 0, 0 console error. [BUG-135](../sprints/sprint_05_catalog_plugin/07_items/BUG-135_catalog_not_independent_plugin.md) Resolved (dev+QA). TASK-398 còn ảnh EVD/User Guide + PM DoD.

2026-10-28 (QA P5): [TASK-402](../sprints/sprint_05_catalog_plugin/07_items/TASK-402_plugin_data_gateway_grpc.md) **Done (dev)** — zero-DB, core-owned migrations, mTLS + cert/scope identity, seeders/fan-out qua gRPC; backend **266 PASS/0 fail/1 skip**, web catalog 20 rows/0 console error. [TR-S05-002](../sprints/sprint_05_catalog_plugin/08_testing/03_TR-S05-002_plugin_architecture_test_report.md) ghi nhận mobile vẫn dùng page native → tạo [TASK-403](../sprints/sprint_05_catalog_plugin/07_items/TASK-403_mobile_plugin_screen_host.md) (High) chặn [TASK-398](../sprints/sprint_05_catalog_plugin/07_items/TASK-398_catalog_retest_qa_docs_closure.md).

2026-10-27 (UI fix): [BUG-137](../sprints/sprint_05_catalog_plugin/07_items/BUG-137_catalog_desktop_grid_missing.md) — Tailwind không scan plugin source làm mất grid 2 cột desktop; thêm `@source`, computed grid PASS. [BUG-138](../sprints/sprint_05_catalog_plugin/07_items/BUG-138_mobile_login_shape_layout_i18n.md) — mobile login thiếu key shape/layout; bổ sung 13 locale + căn giữa form. [BUG-139](../sprints/sprint_05_catalog_plugin/07_items/BUG-139_plugin_host_route_state_missing.md) — host không lưu route-state; mirror core URL ↔ iframe hash, reload/bookmark PASS. [BUG-140](../sprints/sprint_05_catalog_plugin/07_items/BUG-140_catalog_context_menu_missing.md) — thiếu context-menu host trong plugin shell. [BUG-141](../sprints/sprint_05_catalog_plugin/07_items/BUG-141_catalog_host_layout_and_sizing.md) — host vào settings layout, breakpoint/form sizing. [BUG-142](../sprints/sprint_05_catalog_plugin/07_items/BUG-142_mobile_drawer_side_ignored.md) — mobile drawer theo layout trái/phải. [TASK-401](../sprints/sprint_05_catalog_plugin/07_items/TASK-401_shared_runtime_and_plugin_styles.md) — gom shared runtime + Tailwind entry + SDK API/security; backend manifest khai báo entity/relations/repos/API (Done dev, Flyway DDL follow-up). [SOL-S05-002](../sprints/sprint_05_catalog_plugin/05_solutions/04_SOL-S05-002_plugin_data_gateway_grpc.md) — Approved giải pháp gRPC data gateway/query DSL; [TASK-402](../sprints/sprint_05_catalog_plugin/07_items/TASK-402_plugin_data_gateway_grpc.md) **Done (dev)** — P1→P5: 57 descriptors, zero-DB plugin, core-owned schema migrations, mTLS + cert/scope identity, seeders/fan-out qua gRPC. QA [TASK-398](../sprints/sprint_05_catalog_plugin/07_items/TASK-398_catalog_retest_qa_docs_closure.md) verify trước khi đóng Sprint.

2026-10-05 (bổ sung): Sprint 03 **đóng** (QA-03 8/8 PASS; BUG-98/TASK-346/TASK-347 làm luôn; TASK-353 đối soát Done). Khởi tạo tài liệu Sprint 04: RAW → ANL-S04-001…006 → BENCH-S04-001 → CONF-S04-001 → SOL-S04-001 → DES-UI/API → FEAT-24…29 (tất cả **Draft/To Do**, scope Pending).

2026-10-06: Sprint 04 **đóng** (DoD 11/11 Đạt; 34/34 item Done; baseline `772a211`; dọn code theo ponytail-review + vendor icon: bundle web 640→558 kB, build 0 cảnh báo). Khởi tạo tài liệu Sprint 05 (plugin core Danh mục): RAW-S05-001 → ANL-S05-001…002 → BENCH-S05-001 → CONF-S05-001 (Pending) → SOL-S05-001 → DES-DB/API/UI-S05-001 → FEAT-30 + TASK-375…389 (Blocked — chờ gate scope) → TP-S05-001. `check-docs` 0 lỗi.

2026-10-06 (bổ sung 3): chốt tiếp **N6** (fetch một lần từ `provinces.open-api.vn` → CSV commit, runtime không gọi mạng) và **N7** (Apache POI cho `.xlsx`, ngoại lệ có kiểm soát) ⇒ **25/25 câu đã trả lời**, không còn câu hỏi mở.
2026-10-06 (GATE): chủ dự án **chốt scope** ("ok chốt scope và lập trình đi nhé") — CONF-S05-001 lên **1.0 Approved** (22 AC); **19 task TASK-375…393 + FEAT-30 chuyển Blocked → To Do**; **bắt đầu lập trình Sprint 05** (migration V4.0.0 trước).
2026-10-06 (CODE 2 + QA): hoàn tất code Sprint 05 (**19/19 task**) + QA: backend **287 test PASS**; QA browser **18 PASS/4 PARTIAL/3 NOT RUN** với **10 ảnh minh chứng**; phát hiện và sửa **5 lỗi** (`d507e07` backend versions/parents; `050a3bc` bảng admin + **interceptor Mobile — lỗi Critical**). Còn lại trước nghiệm thu: QA lại **390×844 + ≥1280px** (TC-17) và ảnh màn Platform (TC-25).
2026-10-06 (CODE 1): lập trình Sprint 05 chạy — dữ liệu địa giới thật **34 tỉnh / 3.321 xã-phường** sinh một lần + script kiểm tra (`a11b8fc`); migration `V4.0.0` apply sạch (**60/60 tenant** backfill, **600 grant mặc định**, 4 entity vào registry, EXCLUDE bắn `23P01`); recursive CTE + options gộp tenant thắng; seeder idempotent; `catalog-picker` dùng chung (i18n 13×2 = 100%, build web/mobile 0 lỗi) — **49 test backend PASS**; `btree_gist`/`pg_trgm` kiểm chứng trên PostgreSQL dev. Đang làm: API/service (378–383, 391) + màn quản trị Web (385, 392).

---

## Hồ Sơ Sprint 02 - Super Admin & Phân Quyền Toàn Diện (RBAC & Multi-Scope Data Access)
- **Bản đồ đọc tuần tự**: [00_READING_GUIDE.md](../sprints/sprint_02_superadmin_rbac/00_READING_GUIDE.md)
- Kế hoạch Sprint: [sprint_plan.md](../sprints/sprint_02_superadmin_rbac/sprint_plan.md)
- Thời gian: 2026-10-05 đến 2026-10-19
- **Trạng thái**: [x] **ĐÃ NGHIỆM THU & ĐÓNG SPRINT (2026-09-19) — DoD Gate PASS** (0 Critical/High; 77/78 item Done, TASK-293 Deferred)

---

## Các Sprint Đã Hoàn Thành
- **Sprint 01 - Core Identity, Access & Account Management**: [00_READING_GUIDE.md](../sprints/sprint_01_core_iam/00_READING_GUIDE.md) — [x] ĐÃ ĐÓNG (2026-09-18).

---

## Trạng Thái Các Nhiệm Vụ Sprint 02

### 📥 1. Yêu Cầu Mới / Đang Tiếp Nhận (01_raw_notes)
> Nhận yêu cầu truyền miệng từ khách hàng (BA Agent)
- [x] **RAW-01**: Yêu cầu cơ chế Super Admin quản lý toàn bộ hệ thống ([Chi tiết](../sprints/sprint_02_superadmin_rbac/01_raw_notes/RAW-01_superadmin_platform_management.md)).
- [x] **RAW-02**: Yêu cầu phân quyền chức năng, cơ cấu tổ chức và phân quyền dữ liệu đa phạm vi ([Chi tiết](../sprints/sprint_02_superadmin_rbac/01_raw_notes/RAW-02_functional_rbac_and_data_scopes.md)).

---

### 🔍 2. Đang Phân Tích & Khảo Sát (02_analysis & 03_benchmarks)
> BA Agent lập phân tích nghiệp vụ & khảo sát các hệ thống ERP tương tự
- [x] **ANL-01**: Phân tích nghiệp vụ Super Admin, Tenant Quotas, Impersonation có kiểm toán ([Chi tiết](../sprints/sprint_02_superadmin_rbac/02_analysis/ANL-01_superadmin_platform_management.md)).
- [x] **ANL-02**: Phân tích nghiệp vụ Phân quyền chức năng, 7 phạm vi dữ liệu và 6 thao tác dữ liệu ([Chi tiết](../sprints/sprint_02_superadmin_rbac/02_analysis/ANL-02_functional_rbac_and_data_scope_permissions.md)).
- [x] **BENCH-01**: Khảo sát đối chuẩn Odoo Record Rules, Salesforce Sharing Model, SAP Authorization Objects ([Chi tiết](../sprints/sprint_02_superadmin_rbac/03_benchmarks/BENCH-01_superadmin_and_multi_scope_rbac.md)).

---

### 🤝 3. Chờ Khách Hàng Xác Nhận (04_confirmation)
> Đang chờ khách hàng xem xét và phê duyệt phạm vi / tiêu chí nghiệm thu
- [x] **CONF-01**: Biên bản xác nhận phạm vi & tiêu chí nghiệm thu Sprint 02 ([Chi tiết](../sprints/sprint_02_superadmin_rbac/04_confirmation/CONF-01_sprint_02_scope.md)) — *Đang mở chờ khách hàng ký duyệt (Confirmation Gate)*.

---

### 📐 4. Nghiên Cứu & Thiết Kế Giải Pháp (05_solutions & 06_designs)
> Solution Architect thiết kế DB, API, Architecture, UI
- [x] **SOL-01**: Nghiên cứu kiến trúc Super Admin, an toàn Impersonation và Audit Trail bất biến ([Chi tiết](../sprints/sprint_02_superadmin_rbac/05_solutions/SOL-01_superadmin_architecture_and_security.md)).
- [x] **SOL-02**: Nghiên cứu giải pháp Enforcement Engine tự động lọc dữ liệu trong Quarkus Java ([Chi tiết](../sprints/sprint_02_superadmin_rbac/05_solutions/SOL-02_rbac_and_data_scope_enforcement_engine.md)).
- [x] **DES-02-DB**: Thiết kế CSDL PostgreSQL 10 bảng mới cho Super Admin, Cơ cấu tổ chức & Phân quyền ([Chi tiết](../sprints/sprint_02_superadmin_rbac/06_designs/database/SUPERADMIN_RBAC_DATABASE_SCHEMA.md)).
- [x] **DES-02-API**: Đặc tả REST API chuẩn hóa 100% Code-based i18n contract ([Chi tiết](../sprints/sprint_02_superadmin_rbac/06_designs/api/SUPERADMIN_RBAC_API_SPEC.md)).
- [x] **DES-02-UI**: Thiết kế UI/UX Industrial Sharp, Ma trận phân quyền Split-Screen & Anti-Modal Drawer ([Chi tiết](../sprints/sprint_02_superadmin_rbac/06_designs/ui_ux/SUPERADMIN_RBAC_UI_SPEC.md)).

---

### 💻 5. Phân Rã Nhiệm Vụ Triển Khai (07_items)
- [x] **FEAT-10**: Quản trị Tenant & Hạn mức nền tảng ([Chi tiết](../sprints/sprint_02_superadmin_rbac/07_items/FEAT-10_superadmin_tenant_management.md)).
- [x] **FEAT-11**: Quản lý User toàn cầu & Đăng nhập đại diện Impersonation ([Chi tiết](../sprints/sprint_02_superadmin_rbac/07_items/FEAT-11_superadmin_global_user_and_impersonation.md)).
- [x] **FEAT-12**: Giám sát hạ tầng & Nhật ký nền tảng ([Chi tiết](../sprints/sprint_02_superadmin_rbac/07_items/FEAT-12_superadmin_system_health_and_audit.md)).
- [x] **FEAT-13**: Cơ cấu tổ chức doanh nghiệp ([Chi tiết](../sprints/sprint_02_superadmin_rbac/07_items/FEAT-13_organization_hierarchy_structure.md)).
- [x] **FEAT-14**: Ma trận Phân quyền chức năng ([Chi tiết](../sprints/sprint_02_superadmin_rbac/07_items/FEAT-14_functional_rbac_matrix.md)).
- [x] **FEAT-15**: Phân quyền dữ liệu đa phạm vi & 6 thao tác ([Chi tiết](../sprints/sprint_02_superadmin_rbac/07_items/FEAT-15_multi_scope_data_access_control.md)).
- [x] **FEAT-16**: Engine thực thi phân quyền dữ liệu tự động Backend ([Chi tiết](../sprints/sprint_02_superadmin_rbac/07_items/FEAT-16_data_permission_enforcement_engine.md)).
- [x] **FEAT-17**: Reference Entity `core_sample_records` ([Chi tiết](../sprints/sprint_02_superadmin_rbac/07_items/FEAT-17_core_reference_entity.md)).
- [x] **FEAT-18**: Vòng đời tài khoản Super Admin & CLI quản trị ([Chi tiết](../sprints/sprint_02_superadmin_rbac/07_items/FEAT-18_superadmin_account_lifecycle_and_cli.md)).
- [x] **FEAT-19**: Department Tree 2 view (list ⇄ Canvas graph) ([Chi tiết](../sprints/sprint_02_superadmin_rbac/07_items/FEAT-19_department_tree_dual_view.md)).
- [x] **FEAT-20**: Plugin switch list dọc + tìm kiếm ([Chi tiết](../sprints/sprint_02_superadmin_rbac/07_items/FEAT-20_plugin_config_list_switches.md)).

---

### 💻 5. Đang Lập Trình (07_items & src/)
> Developer Agent lập trình theo đúng bản thiết kế đã duyệt (Backend Quarkus Java + Angular 22 / Ionic 8)
- [x] **FEAT-01**: Đăng ký tài khoản cá nhân ([Chi tiết](../sprints/sprint_01_core_iam/07_items/FEAT-01_personal_registration.md)).
- [x] **FEAT-02**: Đăng ký tài khoản quản trị doanh nghiệp (Tạo Tenant) ([Chi tiết](../sprints/sprint_01_core_iam/07_items/FEAT-02_business_registration.md)).
- [x] **FEAT-03**: Đăng nhập & Xác định ngữ cảnh Tenant ([Chi tiết](../sprints/sprint_01_core_iam/07_items/FEAT-03_authentication_login.md)).
- [x] **FEAT-04**: Quên mật khẩu & Khôi phục tài khoản ([Chi tiết](../sprints/sprint_01_core_iam/07_items/FEAT-04_forgot_password.md)).
- [x] **FEAT-05**: Xác thực 2 yếu tố (2FA - TOTP RFC 6238) ([Chi tiết](../sprints/sprint_01_core_iam/07_items/FEAT-05_two_factor_auth.md)).
- [x] **FEAT-06**: Quản lý tài khoản (Profile, 2FA Management, Sessions qua Drawer Anti-Modal) ([Chi tiết](../sprints/sprint_01_core_iam/07_items/FEAT-06_account_management.md)).

---

### 🧪 6. Đang Kiểm Thử (Testing & QA)
> QA/QC Agent thực hiện kiểm thử tự động Backend và kiểm thử thủ công Browser cho Frontend
- [x] Kế hoạch kiểm thử Sprint 01 ([test_plan.md](../sprints/sprint_01_core_iam/08_testing/test_plan.md)).
- [x] **Code Review Sprint 01 (REV-02)**: [Báo cáo review mã nguồn](../sprints/sprint_01_core_iam/09_review/CODE_REVIEW_SPRINT_01.md) — kết quả `mvn test` PASS 10/10 (PostgreSQL thật), `ng build` PASS; phát hiện **9 Critical + 14 High + 8 Medium**.
- [x] **Xử lý BUG-01 → BUG-23 (Critical/High)**: đã sửa toàn bộ; backend 22/22 automated test PASS, Web + Mobile build PASS ([QA_RETEST_SPRINT_01.md](../sprints/sprint_01_core_iam/09_review/QA_RETEST_SPRINT_01.md)).
- [x] **BUG-32, BUG-33 (High phát sinh khi QA)**: sửa hủy session chéo người dùng + lỗi 4xx thành 500; test TC-14b/TC-16 PASS.
- [x] **Triển khai môi trường Local cho QA**: Backend 8088 + Web 4200 + Mobile 8100 + Mailpit 8025 đang chạy; smoke E2E PASS (đăng ký → OTP Mailpit → xác thực → login → profile → refresh → logout). Hướng dẫn: [manual_test_guide.md](../sprints/sprint_01_core_iam/08_testing/manual_test_guide.md).
- [x] **BUG-35 → BUG-37 (từ manual test khách hàng)**: thiếu `@source` Tailwind cho thư viện shared (BUG-35), dark mode chưa đồng nhất (BUG-36), trạng thái UI chưa route hóa (BUG-37) - đã sửa + browser verify (Web 7/7, Mobile 18/18). Chi tiết: [manual_test_guide.md](../sprints/sprint_01_core_iam/08_testing/manual_test_guide.md).
- [x] **BUG-38 → BUG-40 (sự cố môi trường dev)**: test tách DB `openerp_test` (không còn xóa dữ liệu dev), script `.bat` không tạo file rác, login với token cũ hiển thị đúng lỗi i18n; thêm `dev.bat`/`stop-dev.bat`. Chi tiết: [work_log.md](work_log.md).
- [x] **Xử lý toàn bộ tồn đọng Medium/Low (BUG-24→31, 34, 42→45)**: chuẩn hóa TenantType, ResponseKey, Entity Registry, schema JSONB V1.0.3, 401 envelope, CORS prod, i18n mã lỗi, test 30/30, form 2 bước + live slug check; browser verify 6/6.
- [x] **QA Browser Manual Testing (Web + Mobile)**: bám theo [manual_test_guide.md](../sprints/sprint_01_core_iam/08_testing/manual_test_guide.md), kiểm tra Drawer/QR/i18n/Anti-Modal/Routing/Dark mode, không lỗi console; chuyển 13 item `In Review` sang `Done`; khách hàng nghiệm thu (2026-09-18).
- [x] **Tài liệu `docs/06_user_guides/`**: đã ban hành UG-01 Core IAM kèm 20 ảnh minh họa (Web light/dark + Mobile).
- [x] **FEAT-07 (yêu cầu bổ sung khi QA)**: tối ưu Web cho điện thoại (390px không tràn ngang), hamburger + Mobile Nav Drawer (tài khoản/menu/language/theme/logout), theme System/Light/Dark persist; puppeteer 40/40 + 11/11 PASS ([FEAT-07](../sprints/sprint_01_core_iam/07_items/FEAT-07_responsive_phone_and_mobile_nav.md)).
- [x] **FEAT-08 (yêu cầu bổ sung)**: Ionic Mobile side menu (tài khoản/menu/language/theme/logout), theme class-based Sáng/Tối/Hệ thống persist, toolbar gọn, auth pages có switcher; puppeteer 42/42 + 22/22 PASS ([FEAT-08](../sprints/sprint_01_core_iam/07_items/FEAT-08_ionic_mobile_menu_theme.md)).
- [x] **FEAT-09 (yêu cầu bổ sung)**: tối ưu 8 màn auth Ionic cho phone (touch target ≥40px, safe-area, không tràn ngang) + chuyển toàn bộ điều hướng sang NavController (forward/back/root, replaceUrl) để back/forward mượt; puppeteer 34/34 PASS ([FEAT-09](../sprints/sprint_01_core_iam/07_items/FEAT-09_ionic_auth_ux_and_navigation.md)).
- [x] **BUG-47 (hậu kiểm API)**: chuẩn hóa 4 khuôn mẫu API (validation errors, sessions items, data:null, errors typed); backend 34/34 test PASS, curl verify PASS ([BUG-47](../sprints/sprint_01_core_iam/07_items/BUG-47_api_contract_violations.md)).
- [x] **BUG-48 (hậu kiểm bảo mật)**: enforce mật khẩu mạnh (@Pattern) + VALIDATION_PASSWORD_TOO_WEAK; backend 36/36 test PASS ([BUG-48](../sprints/sprint_01_core_iam/07_items/BUG-48_password_complexity_not_enforced.md)).

---

### ✅ 7. Hoàn Thành & Đã Nghiệm Thu (Done)
- [x] **INIT-001**: Khởi tạo quy trình phát triển phần mềm chuẩn mực 9 bước và hệ thống tài liệu Docs-driven Multi-Agent SDLC.
- [x] **INIT-002**: Thiết lập môi trường Local Dev tối giản tài nguyên (Minimal Footprint Postgres Primary + Redis), bộ scripts điều phối tập trung và các tài liệu hướng dẫn bắt buộc.
- [x] **INIT-003**: Ban hành Chính Sách Kiểm Thử Thực Dụng (Zero-Unit-Test Frontend, Browser Manual QA) và Bộ Quy Chuẩn UI/UX ERP Hiện Đại (Nhỏ gọn, vuông vắn, ít margin, Anti-Modal).

---

## Sprint 01 - Kết Quả Đóng Sprint (2026-09-18)
- 46/46 BUG Done; FEAT-01 → FEAT-09 Done.
- `mvn test` 30/30 PASS (PostgreSQL + Redis thật); Web + Mobile build PASS.
- QA browser/mobile automation PASS; khách hàng nghiệm thu.
- Tài liệu: UG-01 (25 ảnh), TR-01 Test Report, Entity Registry Core IAM.
- **Sprint 02**: sẽ khởi tạo Sprint-Pack mới theo cùng quy trình.

---

## Sprint 02 - Super Admin & Phân Quyền Toàn Diện (2026-10-05 → 2026-10-19) - SẴN SÀNG LẬP TRÌNH
- **Bản đồ đọc tuần tự**: [00_READING_GUIDE.md](../sprints/sprint_02_superadmin_rbac/00_READING_GUIDE.md)
- **Kế hoạch Sprint**: [sprint_plan.md](../sprints/sprint_02_superadmin_rbac/sprint_plan.md)
- **Confirmation Gate**: [x] **ĐÃ ĐƯỢC KHÁCH HÀNG PHÊ DUYỆT ngày 2026-09-18** (gồm 9 mục Phụ lục rà soát) — [CONF-01](../sprints/sprint_02_superadmin_rbac/04_confirmation/CONF-01_sprint_02_scope.md)
- **Backlog**: **64 item** trong [07_items/](../sprints/sprint_02_superadmin_rbac/07_items/) — FEAT-10 → FEAT-18; BUG-49 → BUG-73; TASK-267 → TASK-296.
- **Ưu tiên triển khai**: Critical trước (FEAT-11 Impersonation, FEAT-15 Data Scopes, FEAT-16 Enforcement Engine + Reference Entity FEAT-17, RBAC runtime TASK-267) → High → Medium.
- **Trạng thái**: [x] Gate đã duyệt → **chuyển sang Bước 7 (Lập trình)**; 0 bug mở mức Critical/High trước khi bắt đầu (backlog hiện là các item cần thực thi, không phải bug tồn đọng).
- **DoD Gate Sprint 02**: 0 bug Critical/High; backend tests 100% PASS trên PostgreSQL + Redis thật; Dual-mode Browser QA 0 console error; UG-02 kèm ảnh; khách hàng ký `sprint_review.md`.

---

## Sprint 02 - Tiến Độ Wave 1 (2026-09-18)
- **Nền tảng CSDL**: Flyway `V2.0.0__superadmin_rbac_schema.sql` + `V2.0.1__backfill_existing_tenants.sql` — 13 bảng mới + partition audit tháng; seed 24 permissions, 5 system roles, 16 user_roles, 14 primary branch assignments trên `openerp_dev`.
- **Backend**: `mvn test` 51/51 PASS (PostgreSQL thật, không H2); Entity Registry 20 entity; `quarkus-smallrye-health` + `/q/health` UP (Database + Redis).
- **Web**: toàn bộ màn `/platform/*` + `/settings/*` Sprint 02 dựng xong (UI skeleton), build PASS, i18n 578 key parity.
- **Mobile**: 4 màn Sprint 02 + menu, build PASS, i18n 316 key parity.
- **Wave 2 đang chạy**: Enforcement Engine, Platform APIs, Organization/IAM APIs.

---

## Sprint 02 - Tiến Độ Wave 2 (2026-09-18)
- **Backend APIs + Enforcement Engine hoàn tất**: `UserSecurityContext`/`SecurityContextService` (Redis `sec:ctx`, TTL 15 phút, invalidation), `@RequirePermission` + `PermissionEnforcementFilter`, `DataScopeResolver/Predicate/Engine/FilterEnabler` (7 scope), `TenantQuotaService`, Reference Entity API `/api/v1/core/sample-records` (CRUD/share/export + scope filter), `AuditRecorder`.
- **Platform APIs**: platform login JWT `platform_role`, impersonation (≤30 phút, `act_sub`, log/exit/logs), tenants (list/detail/quota/lock/unlock), users (lock/unlock/force-reset/break-glass), health (Kafka UNKNOWN → DEGRADED), audit hash chain SHA-256 + `AuditChainVerifier` + partition/retention, admins lifecycle + `PlatformAdminCli`, tenant lifecycle job (TRIAL→EXPIRED, PENDING_DELETION→DELETED).
- **Organization/IAM APIs**: cây chi nhánh/phòng ban (depth 5, cycle), memberships + branch assignments, roles CRUD (system immutable), role-permissions, user-role, `GET /iam/users`, data-resources/data-policies, cross-tenant guards.
- **Kiểm chứng**: full `mvn test` **157/157 PASS** (PostgreSQL + Redis thật, không H2); Web + Mobile `npm run build` PASS.
- **Item**: 48/64 Done (12 In Progress, 4 To Do); giữ `In Progress`: FEAT-10→18, TASK-267, TASK-293, BUG-68.
- **Wave 3 (đang chuẩn bị)**: tích hợp enforcement legacy, QA dual-mode, user guide, sprint review.

---

## Sprint 02 - Tiến Độ Wave 3 (2026-09-18)
- **Enforcement retrofit hoàn tất**: `@RequirePermission` phủ toàn bộ IAM/Organization + API legacy Sprint 01 (`PermissionRetrofitApiTest`, `AuditWiringTest`); self-profile `GET/PUT /account/profile` giữ default-allow có chủ đích.
- **Quota call site thật (BUG-53)**: `AuthService.registerBusiness/verifyEmail/resolveTenantAndIssueToken` → `AccountService.enforceUserQuota` (409 `PLATFORM_TENANT_QUOTA_EXCEEDED`, params `{limit, current}`); chưa có API invite user nên entry point hiện tại là luồng đăng ký.
- **Impersonation guard (BUG-68/BR-SA-04)**: `@BlockDuringImpersonation` + 403 `SUPERADMIN_IMPERSONATION_SECRET_EXPORT_FORBIDDEN` cho export/change-password/2FA.
- **Plugin allowlist (TASK-270)**: `TenantPluginAllowlistService` + hook `SampleRecordService`; mã canonical `PLATFORM_PLUGIN_NOT_ALLOWED`; audit `PLUGIN_ACCESS_DENIED`.
- **Sửa vòng lặp must-change-password**: `AccountService` clear cờ sau đổi mật khẩu + allowlist `POST /account/change-password`/`GET /account/profile`; audit `PLATFORM_ADMIN_PASSWORD_CHANGED`; test `PlatformPasswordChangeFlowTest`.
- **Guard SUPPORT_ENGINEER (TASK-297)**: Web/Mobile guard nhận 2 platform roles, ẩn action nhạy cảm, `/platform/admins` chỉ SUPER_ADMIN; i18n parity Web 634 / Mobile 441.
- **Kiểm chứng**: full `mvn test` **178/178 PASS** (PostgreSQL + Redis thật, không H2); Web + Mobile `npm run build` PASS.
- **FE**: role matrix dùng GET thật; user picker `GET /iam/users`; guard đọc claim `permissions`; trang must-change-password Web + Mobile.
- **Item**: 55/65 Done (10 In Progress, 0 To Do); giữ `In Progress`: FEAT-10→18 (tích hợp xong, chờ QA dual-mode + sprint review) và TASK-293 (cold archive MongoDB/S3).
- **Tiếp theo**: QA dual-mode browser (Web + Mobile), UG-02, sprint review đóng Sprint 02.

---

## Sprint 02 - NGHIỆM THU & ĐÓNG (2026-09-19)
- **QA nghiệm thu cuối (TR-02 mục 11)**: **ĐẠT** — 0 Critical, 0 High; 61 ảnh mới (kho tổng 239 ảnh); 0 console error; overflow 0 toàn bộ (Web 390/768: 13/13 màn; Mobile Ionic 390: 5/5 màn); Canvas graph 405 node ~60 FPS; plugin list search/đếm OK; timezone +7h đúng.
- **Backend**: full `mvn test` **193/193 PASS** (PostgreSQL + Redis thật, không H2); Web/Mobile `npm run build` PASS.
- **Item cuối Sprint**: **77/78 Done** — BUG-49→83 (35), FEAT-10→20 (11), TASK-267→298 (31); **TASK-293 Deferred** (Medium — cold archive cần profile `mongo`/`storage`); 0 item `To Do`/`In Progress`; 0 bug Critical/High.
- **Bug High đã xác nhận PASS đợt cuối**: BUG-78/80/81/82; phát sinh mới BUG-83 (Medium) → FE Agent đã fix + build PASS (chờ QA re-measure runtime tại Sprint 03, không chặn DoD).
- **DoD Gate**: [x] **PASS** — điều kiện "0 item > Medium chưa hoàn tất" thỏa mãn; biên bản [REV-02](../sprints/sprint_02_superadmin_rbac/09_review/sprint_review.md) đã lập.
- **Tài liệu**: [UG-02](../06_user_guides/sprint_02_superadmin_rbac_user_guide.md) kèm 27 ảnh; deployment guide cập nhật (bootstrap secret/emails, plugin catalog, TTL impersonation, jobs, CLI `admin-cli`, timezone UTC).
- **Sprint 02 ĐÓNG** (chờ chữ ký nghiệm thu khách hàng tại REV-02 mục 8).

---

## Backlog Chuyển Sang Sprint 03
| Mã | Hạng Mục | Mức Độ | Lý Do / Ghi Chú |
| :--- | :--- | :---: | :--- |
| **TASK-293** | Cold archive audit log > 24 tháng (MongoDB/S3 WORM) + legal hold | Medium | Cần Docker Compose profile `mongo`/`storage`; hot storage + hash chain + retention 24 tháng đã hoạt động |
| (Follow-up) | API mời/thêm thành viên (invite user) | — | Quota user hiện enforce tại luồng đăng ký; mọi entry point mới phải dùng chung single entry point |
| (Follow-up) | Storage quota enforcement | — | Cần module upload/Storage (MinIO) để đếm dung lượng thực tế |
| (Follow-up) | Remote CLI script + subcommand mở rộng | Low/Medium | Sprint 02 mới có Offline CLI 4 lệnh trên server |
| (QA follow-up) | Re-measure BUG-83 trên app thật (`resp2.mjs`) | Low | FE đã fix + build PASS; QA chốt `sharedTopbarSmall=[]`, `navSmall=[]` |

---

## Sprint 03 - Khởi Động & Confirmation Gate (2026-09-19)
- **Bước 1-3 hoàn tất**: RAW-01→03; ANL-01→03 (v1.4/v1.3/v1.4); BENCH-01/02 (plugin manager, phân phối, container-per-tenant, UI extension, CLI hệ thống & CLI/DX phát triển plugin).
- **Confirmation Gate ĐÓNG (2026-09-19)**: khách hàng ký [CONF-01](../sprints/sprint_03_plugin_manager/04_confirmation/CONF-01_sprint_03_scope.md); 10/10 câu hỏi chốt cuối đã trả lời. 2 điểm điều chỉnh so với đề xuất BA: **MinIO là lưu trữ chính toàn hệ thống**; **plugin riêng của tenant được phép nhúng trực tiếp WC/MF**; xác nhận **lệnh `dev` thuộc Sprint 03**.
- **Phạm vi Sprint 03**: FEAT-21 (Plugin Manager & vòng đời), FEAT-22 (Plugin CLI Node/npm + `dev`), FEAT-23 (Phân phối 3 kênh, Deployer container-per-tenant, Tenant Datasource Router, UI 2 chế độ WC/MF).
- **Tiếp theo**: Bước 5-6 (SOL/DES) → Bước 7 (FEAT-21→23, dải TASK-301+; BUG tiếp nối từ BUG-84).

## Sprint 03 - Lập Trình Hoàn Tất (2026-09-20)
- **Backend**: module `modules/plugin` đầy đủ (catalog/version P1–P8 + P24–P26, tenant T1–T18, governance/entitlement P9–P23, UI Manifest S1, Operations S2, gateway S3 + session token iframe, credentials AES-GCM, upload MinIO/local, image builder Docker/Kaniko, deployer Docker/K8s, snapshot + upgrade/rollback an toàn, notification, artifact verifier allowlist + checksum). Flyway `V3.0.0–V3.0.2` đã verify trên PostgreSQL thật.
- **Kiểm thử**: full backend suite **210/210 PASS** trên PostgreSQL + Redis thật (0 H2); gồm lifecycle E2E, custom plugin T8–T18, gateway guards, credentials/upload, artifact verifier, bundle image builder.
- **CLI**: `tools/open-erp-cli` (`@open-erp/cli`) 10 lệnh + smoke test 3/3 PASS (commit `d46d7be`).
- **Web**: Portal Super Admin (catalog 3 tầng, block/bulk, credentials, tenant-private), Marketplace tenant + Drawer đăng ký plugin riêng (3 kênh) + credentials, route động `/apps/:pluginKey/**` với WC/MF/iframe; `ng build` PASS.
- **Shared UI**: 6 component plugin-manager + thư viện `shared/plugin-host` (slot/outlet/3 loader, service manifest/token); `tsc strict` PASS.
- **Mobile**: `/settings/plugins` read-only + menu + banner; `ng build` PASS.
- **Docs**: `plugin_manager_infrastructure_guide.md` (07) + `plugin_web_packaging_guide.md` (08) + cập nhật `docs/README.md`.
- **Còn lại để đóng Sprint (DoD)**: Bước 8 QA dual-mode (Web ≥1280, Mobile 390×844, 0 console error, ảnh minh chứng) + Reviewer ký **BUG-86/88/89/90/91/92/93/94** (BUG-87 đã xác nhận triển khai). *(Cập nhật trạng thái mới nhất ở khối bên dưới — 2026-10-04.)*

---

## Sprint 03 - Trạng Thái Hiện Tại (2026-10-04) — CHƯA ĐÓNG, CHỜ KÝ DUYỆT
- **Bản đồ đọc tuần tự**: [00_READING_GUIDE.md](../sprints/sprint_03_plugin_manager/00_READING_GUIDE.md)
- **Kế hoạch Sprint**: [sprint_plan.md](../sprints/sprint_03_plugin_manager/sprint_plan.md)
- **Trạng thái**: `[ ]` **CHƯA ĐÓNG — CHỜ KÝ DUYỆT** (DoD Gate CHƯA PASS). Biên bản: [REV-03 sprint_review.md](../sprints/sprint_03_plugin_manager/09_review/sprint_review.md).
- **Item**: **174 tổng** — **167 `Done`/`Resolved`**; **7 chưa hoàn tất** (4 `In Review` + 3 `Deferred`); **TASK-348** `In Review` (7/7 màn chính Done).
  - `In Review` (chờ Reviewer ký): **BUG-86, BUG-92, BUG-93, BUG-94**; **TASK-348**.
  - `Deferred → Sprint 04`: **BUG-98, TASK-346, TASK-347** (Medium).
  - `In Progress`: **TASK-331, TASK-337** (FEAT-23 — phần cần hạ tầng registry thật).
- **QA Bước 8**: **ĐÃ CHẠY** — browser thật **40/40 PASS, 0 console error** (tenant 18/18, route-state 8/8, platform 6/6, Ionic 390×844 8/8); bổ sung 4/4 + 9/9 + 5/5; ảnh tại `08_testing/evidence/screenshots/`.
- **Backend**: full suite **211/211 PASS** (bổ sung 2 test class → **220/220 PASS**) trên PostgreSQL + Redis thật, không H2; Web/Mobile build PASS; CLI smoke 3/3; i18n parity Web 864/864 · Mobile 535/535.
- **E2E**: `npm run e2e:plugin` (CLI create → package → cài dev local → container/schema/ledger ACTIVE) PASS 2026-10-04; BUG-109/110/112/113/115/116/99 đã fix 2026-10-04 kèm bằng chứng.
- **Điều kiện còn lại để đóng Sprint**: (1) Reviewer ký 4 BUG + TASK-348; (2) ban hành User Guide UG-03 kèm ảnh (đang soạn); (3) PM ban hành `sprint_review.md` (đang lập); (4) Khách hàng sign-off Bước 7/8/9.
- **KHÔNG tuyên bố đã đóng Sprint** cho tới khi đủ 4 điều kiện trên.

---

## Sprint 13 — Inventory Plugin: REOPENED (2026-12-15, Chủ dự án yêu cầu làm lại)
- **Bản đồ đọc**: [READ-S13-001 1.2](../sprints/sprint_13_plugin_inventory/00_READING_GUIDE.md) · [REV-S13-001 1.0](../sprints/sprint_13_plugin_inventory/09_review/01_REV-S13-001_inventory_closure.md) chỉ còn là lịch sử; rework chờ `REV-S13-002`.
- **Lý do mở lại (nguồn: yêu cầu trực tiếp của người dùng/Chủ dự án trong phiên chính 2026-12-15)**: giao diện inventory chưa đồng nhất với các sprint khác; tiếng Việt đang không có dấu; TR phải đủ tất cả các luồng, mỗi luồng đủ ảnh từng bước test.
- **Chẩn đoán PM & item mới**: `BUG-348` (vi i18n ASCII mất dấu, High), `BUG-349` (UI control native/chrome trùng/CSS override/layout lệch, High), `BUG-351` (raw `{count}`/`{total}` ở pagination + raw key `inventory.section.title` sidebar, High), `REFACTOR-12` (chuẩn hóa UI theo `@shared`/pattern các sprint, High), `BUG-350` (TR v2.1 chỉ 2 ảnh rỗng, thiếu ảnh từng bước mọi luồng, High), `TASK-664` (QA lại toàn bộ luồng Dual-Mode có ảnh từng bước, dữ liệu thật); bổ sung blocker backend phát hiện khi rà code/handoff: `BUG-352` (issue picking thiếu `line_id`/endpoint lines, High), `BUG-353` (nhiều endpoint trả `total_items=0`, High), `BUG-354` (DTO thiếu field UI hiển thị/audit rỗng, High), `BUG-355` (unlock kỳ thiếu `checker_user_id`, SoD bị bỏ qua khi null, High).
- **Gate hiện hành (2026-12-16)**: rework hoàn tất; `TR-S13-001` **3.1 Pass** (12 flow, 196/196 bước, 196 ảnh từng bước nhúng TR); backend 25/0/0 + API 0 fail; `REV-S13-002` 1.0 **PASS — DoD đạt**, 0 Critical/High; BUG-348..355, BUG-356..364, REFACTOR-12, TASK-664 Done/Resolved; nghiệm thu Chủ dự án Pending, không tự ký thay khách hàng.
- **Lịch sử (giữ nguyên)**: `FEAT-75`, `TASK-652..663`, `BUG-341..347`; `TR-S13-001` 2.1 và `REV-S13-001` 1.0 CLOSED 2026-12-15 trước yêu cầu mở lại — không hồi tố chữ ký/chứng cứ, ghi khác biệt tại `REV-S13-002`.

## Sprint 13 — REWORK 2 (2026-12-16, Chủ dự án ghi đè PASS)
- **Nguồn**: "giao diện sprint 13 hoàn toàn chưa đạt. test và làm lại cho kỹ vào" — ghi đè `TR-S13-001` 3.1 / `REV-S13-002` 1.0; các bằng chứng cũ bị coi là vô hiệu về trải nghiệm thực tế, giữ trong lịch sử để đối chiếu.
- **Trạng thái**: `REWORK 2 — IN PROGRESS`. Chẩn đoán browser thật (Desktop 1440×1000 / Mobile 390×844) + đối chứng ≥2 sprint chuẩn đang chạy; chưa có item kết luận, chưa sửa code.
- **Reservation PM**: `BUG-365..372`, `REFACTOR-13`, `TASK-665`, `REV-S13-003`; TR canonical vẫn là `TR-S13-001` (bản mới 4.0). `CONF-S13-001` 1.0 không đổi.
- **Thiết kế/code (10:28)**: `DES-UI` **0.5** (§11.1–§11.9) Design Ready — Self-reviewed; Developer đã sửa 9 item + build `inventory:ui:build` EXIT 0, i18n 338 key/6 file parity, static 0 lỗi; `BUG-365..372`/`REFACTOR-13` **In Review**, handoff `00_HANDOFF-S13-REWORK2.md`.
- **QA**: backend **25/0/0** BUILD SUCCESS, API **46 PASS/0 FAIL**, TP **3.0**, evidence đối chứng `rework2-2026-12-16/` (11 ảnh + manifest). Lần chạy browser đầu bị vô hiệu do backend còn serve bundle cũ; PM rebuild/restart backend 10:44 (asset md5 khớp bundle mới), QA đang chạy lại sạch 12 luồng + FL-13, cập nhật TR **4.0**.
- **Gate cuối (2026-12-16 13:06)**: sau 4 vòng lặp, `TR-S13-001` **4.4 Pass** — 13 luồng/198 bước/198 ảnh, **Pass 198 / Fail 0**, backend 25/0/0, API 46/0; md5 bundle served=source (`main.js 511eaf…`, `styles.css 503db0f…`); PM sửa viewport mobile bằng `contain:paint` (probe 1047→390). `REV-S13-004` 1.0 **PASS cho P0** (đã đính chính NO-GO wf_5c6e898a-960); `BUG-365..376`/`REFACTOR-13`/`TASK-665` Verified/Done; `BUG-377` Medium Deferred (C1, có owner/đích); `TASK-666` High/Blocked environment **không tính gate P0**. `REV-S13-001/002/003` + TR 4.0/4.1/4.2 Fail giữ lịch sử. User guide ảnh mới, check-docs 0 error. Không commit/push; khách hàng Pending. Xem [REV-S13-004](../sprints/sprint_13_plugin_inventory/09_review/04_REV-S13-004_inventory_rework4_gate.md).
