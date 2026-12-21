# Lịch Sử Thay Đổi Dự Án (Changelog)

Tất cả các thay đổi quan trọng trong dự án sẽ được ghi nhận tại file này theo định dạng chuẩn [Keep a Changelog](https://keepachangelog.com/). Phụ trách: **PM Agent**.

---

## [Unreleased]

### Sprint 13 — REWORK 5 hoàn tất + follow-up 2026-12-21 (footer bảng, TR 8.2, rule QA tài khoản/dữ liệu test, commit/push/PR #176)

- **Nguồn**: 10 yêu cầu trực tiếp Chủ dự án 2026-12-19 (Rework 5 — `RAW/BENCH-S13-003`, `ANL-S13-007..009`, `CONF-S13-005`, `SOL-S13-003`, `ADR-S13-008..010`, `DES-ARCH/DB/API/UI` Rework 5; `FEAT-86`, `TASK-772..783`, `BUG-761..779`, `REFACTOR-31`) và phản hồi trực tiếp Chủ dự án 2026-12-21 (follow-up: footer bảng, TR lỗi định dạng/thiếu tài khoản-dữ liệu test ở đầu, rule QA, commit/PR) — **Owner-directed**; nghiệm thu khách hàng/reviewer độc lập **Pending**.
- **Rework 5 (2026-12-19)**: QA `TR-S13-001` 8.0 Fail (13 bug `BUG-767..779`) → FIX1 2 gói → QA retest **8.1 Pass** (12/12 `AC-S13-005`, 13/13 bug Verified — Done, 0 Critical/High/Medium mở; 12 flow/183 bước 179 Pass/0 Fail/2 Blocked/2 Not Run; backend 93 test PG/Redis thật; API 47/47; 149 PNG evidence); PM gate `REV-S13-006` 1.0 **PASS phạm vi Rework 5 (Owner-directed)**; guides 3.1/0.5/0.4; đóng `FEAT-86`, `TASK-772..783`, `BUG-761..779`, `REFACTOR-31`.
- **Follow-up 2026-12-21**: `BUG-781` Medium footer bảng inventory dồn trái — sửa `PaginationComponent` host `block w-full min-w-0` + wrapper footer inventory `w-full min-w-0` (build `inventory:ui:build`/`web:build` EXIT 0; browser retest **Blocked do Docker Desktop STOPPED** — chưa Verified/Done); `TR-S13-001` **8.2** (sửa dòng 6 metadata + quét toàn bộ bảng 0 lệch cột, thêm `## 0 Tài khoản test và dữ liệu test` đầu TR); rule `.agents/rules/agent_qa.md` §2.3/§2.6 + `docs/system/templates/TEST_REPORT_TEMPLATE.md` bắt buộc mục `0` đầu mọi TR canonical; `TASK-784..786`, `HANDOFF-S13-REWORK5-FOLLOWUP-DEV/-QA`, `REV-S13-007`; reading guide **3.3**.
- **Kiểm chứng**: xem `REV-S13-007` §6 + `TR-S13-001` 8.2 §21; `check-docs` 0 lỗi; secret scan 0 secret mới (ngoại lệ Owner-directed QA local §17/§0; 3 JWT lịch sử đã redact); commit/push + PR #176 cập nhật theo chỉ thị Chủ dự án (chi tiết `REV-S13-007` §6).

### Sprint 13 — REWORK 4 mở: làm lại toàn bộ Sprint 13 theo nghiệp vụ thực tế 4 vai nhân sự & UI hoàn thiện/thân thiện (2026-12-18)

- **Nguồn**: yêu cầu trực tiếp Chủ dự án trong phiên chính 2026-12-18 (nguyên văn tại [READ-S13-001 1.6](../sprints/sprint_13_plugin_inventory/00_READING_GUIDE.md) §10.1); Owner-directed — khách hàng/reviewer độc lập Pending.
- **PM đã làm**: phân loại scope/AC re-baseline + UX/UI rework toàn bộ Sprint 13 trên Modular Monolith SME; tạo `FEAT-85`, `TASK-761..771`, work order [00_HANDOFF-S13-REWORK4.md](../sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK4.md) 0.1 (PM → `sdlc-ba`); reserve `RAW/BENCH-S13-002`, `ANL-S13-002..006`, `CONF-S13-004`, `SOL-S13-002`, `ADR-S13-005..007`, `DES-UI-S13-002`, `DES-API/DB/ARCH` mới, `BUG-731..750`, `REFACTOR-26..30`, `REV-S13-005`; cập nhật `READ-S13-001` 1.6 (§5.1, §10), task board/work log. Giữ một `TR-S13-001` canonical (hiện 4.7, cập nhật bản mới khi QA chạy).
- **Gate**: BA/Architect/Dev/QA/REVIEW vòng 4 chưa đạt; giữ nguyên trạng thái/lịch sử item cũ & cách ly `FEAT-76`/Blocked; không commit/push; không restart/xoá DB.

### Sprint 19 CLOSED — Platform Hardening nghiệm thu & đóng Sprint (2026-12-15)

- **Nguồn đóng:** yêu cầu trực tiếp của người dùng phiên chính 2026-12-15 *"hoàn thành sprint 19 đi nhé và tạo PR đóng sprint đi"* (chuyển tiếp qua điều phối); PM ghi nhận nghiệm thu và đóng Sprint cho phạm vi `CONF-S19-001` đã triển khai, không tự ký thay khách hàng (owner-directed acceptance cho customer acceptance + closure còn treo).
- **Gate cuối:** QA `TR-S19-001` **1.7 PASS sign-off** (một TR canonical duy nhất; 32/32 AC Pass; 0 Critical/High/Medium/Low mở; `BUG-301`–`BUG-310` Resolved; ảnh nhúng trong TR) + PM `REV-S19-001` **1.6 CLOSED** (§6 closure; 1.5 ĐẠT kỹ thuật giữ lịch sử).
- **Đối soát:** 36 FEAT/TASK/REFACTOR + 10 BUG item file `Done (QA)`/`Resolved`, không item treo; `TASK-560` backlog carry-over có owner/đích (ghi tại `REV-S20-001`); xác minh code Sprint 19 đã commit `8281238e` trong `origin/develop` — **closure docs-only**; Deployment Guide cập nhật từ 1.5, User Guide N/A có lý do (không tính năng người dùng mới), Developer Guide qua Reading Guide + item pack.
- **Git/PR:** branch `docs/sprint-19-closure` (HEAD `87fb8bf1`, stacked trên `feat/sprint-21-plugin-direct-db` của PR #172 chưa merge); commit/push/PR theo chỉ thị người dùng; không merge. `check-docs` chạy sau cập nhật.

### Sprint 21 CLOSED — scope mở lại nghiệm thu & đóng Sprint (2026-12-15)

- **Nguồn đóng:** yêu cầu trực tiếp của người dùng phiên chính 2026-12-15 *"đóng sprint 21 đi nhé"* (chuyển tiếp qua điều phối); PM ghi nhận nghiệm thu và đóng Sprint cho phạm vi `CONF-S21-001` 1.4, không tự ký thay khách hàng.
- **Gate cuối:** QA `TR-S21-001` **3.0 PASS sign-off** (một TR canonical duy nhất; 19 AC Pass / 0 Fail / 0 Blocked / 1 N-A AC-S21-16; 0 Critical/High; BUG-326…329 Resolved; evidence `S21-080_*`) + PM `REV-S21-002` **5.0 CLOSED** (§8 closure). Baseline `20dbe9d6`; `REV-S21-003` 1.5 PASS; `ADR-S21-004` 1.6.
- **Item reconciliation:** 68 item file (4 FEAT, 56 TASK, 4 REFACTOR, 4 BUG) cập nhật trạng thái Done/Resolved/Deferred theo TR 3.0 + handoff/evidence; 0 Critical/High mở; `TASK-624` Low Deferred backlog Sprint 22 (owner `sdlc-developer`/Frontend); tạo bổ sung 6 file `TASK-642/647/648/649/650/651` từ reservation + handoff/TR (không đổi ID lịch sử).
- **Docs 3 bộ:** User Guide Sprint 21 **N/A có lý do** (không UI mới, DES-UI 0.9.1; 24 ảnh lịch sử trong TR canonical); Deployment Guide/runbook + Developer Guide + `create_new_plugin_guide` đồng bộ scope mở lại; `README.md`, Developer Reading Guide, task board, work log cập nhật; `check-docs` 0 error.
- **Giới hạn ghi rõ:** "auto scale nổi không?" = **KHÔNG** trên host đơn 8-vCPU (4 vòng đo thật; blocker+owner; AC-S21-20 đạt answer-requirement, KHÔNG phải đã scale); B4 service-token **KHÔNG mTLS** (backlog PM/SRE); OBS-01…13/D-16 backlog Sprint 22. Không commit/push/PR/tag/release; PR #171 giữ nguyên.

### Sprint 21 REWORK COMPLETE — QA TR 3.0 PASS, PM DoD 4.0 PASS, DONE/CLOSED (technical) (2026-12-15)

- **Scope mới (chỉ thị 2026-12-14 đảo Q6/Q7)** hoàn tất option (b): 9/9 plugin dùng `@Entity` + `EntityManager.createQuery`/Panache typed, `createNativeQuery`/SqlBuilder/string table-column = **0**; grep `REST data / string-based / unclassified / exempt / logical-group = 0/0/0/0/0`; live PU PoC V-S21-98/99 (2×2 interleave, JTA search_path, cross-tenant/DDL denial); 241 test typed PASS trên PG thật.
- Cross-plugin data chỉ gRPC (`cross_plugin_v1.proto` canonical) / Kafka; REST data = 0, retired path 410/404; B1–B6 đóng (B4 service-token, **KHÔNG mTLS**, backlog có owner). ADR-S21-004 1.6 / REV-S21-003 1.5 PASS.
- QA `TR-S21-001` **3.0 PASS sign-off**: 19 AC Pass/0 Fail/0 Blocked/1 N-A; 0 Critical/High. PM `REV-S21-002` **4.0 PASS — DONE/CLOSED (technical)**.
- **"auto scale nổi không?" = KHÔNG, chưa chứng minh được trên host đơn 8-vCPU** (4 vòng đo thật: 36.99/28.48/20.10 rps N=1/2/4, 0 leak/0 REST, Kafka 0 dup; blocker+owner: SRE tách host, Architect fail-mode lag, O-R21-05). AC-S21-20 đạt ở mức "trả lời kèm evidence", KHÔNG phải hệ thống đã scale.
- Không commit/push/PR/merge; PR #171 giữ nguyên; khách hàng nghiệm thu Pending.

### Sprint 21 REOPEN — chỉ thị mới đảo Q6/Q7, sửa toàn bộ (2026-12-14)

- **Nguồn:** người dùng hủy Sprint 22, yêu cầu sửa toàn bộ Sprint 21: cross-plugin data chỉ gRPC/Kafka (xóa hết REST) + trả lời "auto scale nổi không?" kèm bằng chứng; bỏ string table/column → Entity/Repository + primary/replica + read-after-write.
- **Closure 1.24 bị supersede** bởi scope mới; `READ-S21-001` → 1.25 (§0, reservation `TASK-631+`/`REFACTOR-10+`/`BUG-330+`/`ADR-S21-004`). CONF/TR/REV cũ giữ làm lịch sử, không dùng làm bằng chứng scope mới. Không commit/push/PR.

### Sprint 21 — QA TR 1.6 PASS, PM DoD 2.0 PASS, Sprint 21 DONE/CLOSED (technical) (2026-12-14)

- **QA `TR-S21-001` 1.6 PASS sign-off:** 16 AC Pass / 0 Fail / 0 Blocked / 1 N/A (`AC-S21-16` N/A theo DES-UI); 7/7 flow Pass; T21-01…15 Pass; BUG-326/327/328/329 **Resolved**; 0 Critical/High.
- **Test:** retest 1.6 **57 test PASS** (document-template 16, Core targeted 41) + `T21_3CONTAINER_E2E_RESULT=PASS`; giữ bằng chứng 1.5 **427 test PASS** (SDK 58, 9 plugin 282, Core 84, observability 3); `Q13_E2E_RESULT=PASS`; browser 11 ảnh desktop/mobile 0 console.error; secret/PII scan 0.
- **Hotfix cuối:** **D-20** legacy endpoint plugin-scoped; **D-21** inbox system columns `id`/`created_at` + Core `forwardLegacyEntityWrite` (T21-11/T21-08 PASS); **BUG-328** `V1.0.2` RLS `op_plugin_tenant()`; **BUG-329** revert `V1.0.1` checksum `28ef…`, Core `V11.0.5` grant column-level `SELECT (id)` trên `public.tenants`, upgrade/fresh install PASS.
- **PM DoD `REV-S21-002` 2.0 PASS:** Sprint 21 **DONE/CLOSED (technical)**; residual OBS-01…09/D-16 (cold-start, UI nền, plugin.key static, PgBouncer transaction pooling, container-mode manifest refresh) → backlog Sprint 22; commit/push/PR theo chỉ thị người dùng.

### Sprint 21 — Chốt Design ready = READY cho 100% phạm vi (`CONF 1.3`, `REV 1.6 PASS`, 44 items) (2026-12-12)

- **Scope & Design (`CONF 1.3`, `SOL 1.0`, `ADR-001 0.9`, `ADR-003 1.2`, `DES 0.12/0.12/1.4`):** chốt A1 `M-12` Phương án B (`ack-timeout` 1800s > ~1055s + ops replay), A2 `TASK-627` 10 contract views + PII allowlists (`api_employee_profile_v`, `api_form_response_v`), A3 100% phạm vi (`S-30` legacy target `T21-08`, `S-33` TTL max 60s, `S-35` gate ordering, `OBS-05/06`, `PgBouncer` `session`+`auth_query`, `MinIO`, `Vault`, `postgres-replica`, Prometheus, plugin health/backup/restore client, E2E 3 container `T21-11`).
- **Independent Design Review (`REV-S21-001` 1.6):** **PASS** (0 Critical/High/Medium; 4 Low `S-36`..`S-39` khóa vào `TASK-627/628`).
- **PM Gate (`00_READING_GUIDE.md` 1.19):** **Design ready = READY**; mở rộng **44 item** (`TASK-596..630`, `TASK-624` active To Do) chuẩn bị Chặng 07–08.

### Sprint 21 — QA TR 1.4 FAIL/Blocked, BUG-327 Resolved, DIRECT vẫn Blocked (2026-12-09)

- **QA retest 1.4:** 161 lượt PASS (79 Core + 2 Kafka + 39 employee + 18 catalog + 23 form), M-10/M-11 Pass, BUG-327 Resolved; 9 AC Pass/7 Blocked/1 N/A; QA không sign-off.
- **Còn Blocked:** T21-08/T21-11/T21-15, DIRECT 9/9 (TASK-625/626/627), M-12 late-success chờ người dùng.
- **PM DoD `REV-S21-002` 1.6 NOT PASS**; Sprint 21 chưa đóng; không commit/push.

### Sprint 21 — Local V11 8/9, TASK-622/621/623 In Review, BUG-327/TASK-625 (2026-12-09)

- **Local V11 từ source:** DB 11.0.4, 9/9 credential/binding APPLIED; mode API 8/9 + rollback GATEWAY, audit 26; catalog 404 (`BUG-327` High); DIRECT read 0/9 (`TASK-625` High, thiếu `PluginQueryRegistry`).
- **TASK-622:** 52 core + 2 Kafka test PASS; **TASK-621:** 23 form test PASS; **TASK-623:** 29 employee + 9 catalog PASS; package PASS; E2E QA còn Pending.
- **Reviewer:** `REV-S21-001` 1.5 FAIL — M-12 High pending user, M-14 TASK refs, S-33/S-34/S-35; Design ready NOT READY.
- **PM:** mở `HANDOFF-S21-026` (dispatch security + catalog route) và `HANDOFF-S21-027` (TASK-625 direction); DoD 1.5 NOT PASS; không commit/push.

### Sprint 21 — Reviewer 1.4 FAIL addendum TASK-621; mở Architect remediation (2026-12-09)

- **`REV-S21-001` 1.4 FAIL**: M-10 target applier exposure, M-11 producer/field authorization, M-12 late-success High; M-13 duplicate settlement/M-14 residual docs Medium; S-27…S-32. **Design ready NOT READY**.
- **PM**: mở `HANDOFF-S21-023` giao Architect sửa M-10…M-14 + rà S-27…S-32; M-12 là **residual mới cần người dùng quyết định**, không tự chấp nhận.
- **Gate**: `REV-S21-002` **1.4 NOT PASS**; Sprint 21 chưa đóng; không commit/push.

### Sprint 20 — PR #170 merged, Sprint CLOSED hoàn toàn (local acceptance scope D4) (2026-12-09)

- **PR #170 MERGED** bởi `min3rd` lúc `2026-12-09T00:19:59Z`; merge commit **`ac04433ee482bff325b9cabc386cbd485f5bbae9`**; head `0a5924fd`; base `develop`.
- `origin/develop` chứa `001dc489` (D3), `b2a2e8cb` (closure docs), `ac04433e` (D4); remote branch `feature/sprint-20-one-click-onprem` đã xoá.
- **`REV-S20-001` 1.6**: Sprint 20 **CLOSED hoàn toàn — local acceptance scope (D4)**; Customer acceptance Approved; **không còn việc mở**. Reading guide 2.2, changelog/task board/work log/docs README đồng bộ.
- **Bằng chứng giữ nguyên**: `TR-S20-001` 1.3 PASS, browser 9/9 plugin render/asset 200/0 console.error, 11 ảnh nhúng, backend 7/7 PostgreSQL/Redis thật, `BUG-324` Done (QA), 0 Critical/High/Medium/Low.
- **Backlog hardening độc lập** (không mở lại Sprint): VM Linux 8 vCPU/16 GiB/25 phiên, HTTPS/domain thật, air-gap, upgrade/rollback N-1→N, clean-VM restore, SaaS 2-tenant/9-plugin container, full backend suite, UI touch target/F5 sâu.
- **Gate**: Sprint closure hoàn tất; docs-only closure commit trên `develop`; không merge thêm, không đóng stack local.

### Sprint 20 — D4: sửa BUG-324 plugin runtime 414, browser 9/9 plugin, Sprint CLOSED lại (local scope) (2026-12-08)

- **Báo lỗi sau nghiệm thu**: người dùng mở plugin sau cài local thấy `PLUGIN_HOST_UNAVAILABLE` cho mọi plugin. PM/QA tái hiện: asset runtime `main.js?plugin_token=<JWT>` trả **414 Request-URI Too Large**; `plugin_token` JWT **4.303–4.323** ký tự, URI **4.374–4.409** > mặc định Vert.x `max-initial-line-length` **4.096**; config chưa set giới hạn. QA 1.2 Pass oan phần UI vì chỉ test API. Mở `BUG-324` High; Sprint 20 **REOPENED** (`REV-S20-001` 1.4).
- **D4 fix**: `quarkus.http.limits.max-initial-line-length=16384` (Core + bundle); nginx `client_header_buffer_size 16k` + `large_client_header_buffers 4 16k`; `log_format` dùng `$uri` + bỏ Referer; `proxy_max_temp_file_size 0`; rebuild backend/web image, redeploy local. Không chọn token opaque trong hotfix (JWT stateless giữ nguyên; đề xuất backlog giảm token/opaque nếu cần).
- **QA `TR-S20-001` 1.3 PASS — local acceptance scope (D4)**: cài sạch lại **73 s**, rerun **5 s**, 4/4 container healthy, 1 BUSINESS + 1 TENANT_ADMIN, login 200, 9/9 plugin ACTIVE; browser Chromium **9/9 plugin render**, asset `main.js` **200** (không 414), **0 `PLUGIN_HOST_UNAVAILABLE`, 0 console.error**, mobile 390×844 overflow 0; log web/backend **0 `plugin_token=`/`eyJ`**; backend **7/7** test PostgreSQL/Redis thật; **11 ảnh nhúng TR §7.3**. `BUG-324` **Done (QA)**; 0 Critical/High/Medium/Low.
- **PM `REV-S20-001` 1.5**: **CLOSED — local acceptance scope (D4)**; Customer acceptance Approved giữ lịch sử; PR #170 cập nhật, không merge/không đóng. Production/VM/HTTPS/air-gap/upgrade/SaaS/full suite/UI touch target vẫn backlog hardening.
- **Gate**: QA PASS D4; PM DoD MET local; 0 Critical/High; `check-docs` Sprint 20 exit 0 (57 file/261 link/620 item); commit/push + cập nhật PR #170.

### Sprint 20 — D3 + QA 1.2: một lệnh cài local PASS, Customer Accepted, Sprint CLOSED (local scope) (2026-12-08)

- **Chỉ thị người dùng 2026-12-08**: hoàn thiện Sprint 20 với kết quả **một lệnh cài chạy trên Windows 10 + Docker Desktop, mở port web local**; không test VM Linux/HTTPS/air-gap/môi trường ngoài; reverse proxy/TLS chỉ hướng dẫn trong docs. Ghi tại `CONF-S20-001` **1.2 §4.3** (LAS-01…LAS-08), không phải QA tự Pass.
- **D3**: installer một lệnh local (preflight disk/port/clock/DNS + `--local`, password policy, image check/build/load, compose up, health-gate, first-run, auto-install optional plugin, summary/đổi mật khẩu); sửa gốc `PluginMigrationExecutor` (connection owner, RESET ROLE, transaction riêng) + grant schema; seed catalog bundle trước first-run; audit SYSTEM trước first-run; docs reverse proxy/TLS/domain + operator runbook + user guide.
- **QA canonical `TR-S20-001` 1.2**: **PASS — local acceptance scope**; LAS-01…LAS-08 Pass; **0 Critical/High/Medium/Low mở**; `BUG-316/320/321/322/323` **Done (QA)**. Một lệnh cài `node scripts/onprem/install.mjs --local --email=admin@example.com --company="Open ERP"` exit 0/**454 s**, rerun **16 s**, web 8080 200, 4/4 container healthy, 1 BUSINESS + 1 TENANT_ADMIN, login 200, 9/9 plugin ACTIVE, backup/restore/doctor/compose smoke Pass, 7/7 backend test PostgreSQL/Redis thật, `check-docs` exit 0.
- **PM `REV-S20-001` 1.2 → 1.3**: **DoD MET local**; người dùng phiên chính xác nhận phạm vi local ngày 2026-12-08 → **Customer acceptance Approved**, **Sprint 20 CLOSED — local acceptance scope**. VM Linux/HTTPS thật/air-gap/upgrade/rollback/clean-VM restore/SaaS container/browser/ảnh/full suite là backlog production hardening (REV §3), không phải Critical/High, không mở lại Sprint; không tuyên bố production Pass.
- **Item**: `FEAT-65…70`, `TASK-576…595` `Done (QA — 1.2)`; `BUG-311…323` `Done (QA)`; reading guide 1.8 → 1.9, task board/changelog/work log/docs/README đồng bộ.
- **Gate**: QA PASS local; PM DoD MET local; customer acceptance Approved; closure **CLOSED — local acceptance scope**. Commit code/docs `f10ff6ed` + commit docs đóng sprint trên nhánh `feature/sprint-20-one-click-onprem`; push nhánh và tạo PR theo yêu cầu người dùng.

### Sprint 20 — QA retest 1.1: 8/9 bug cũ Done, 3 High mới, Sprint chưa đóng (2026-12-08)

- **QA canonical `TR-S20-001` 1.1** (giữ 1.0 FAIL): **FAIL**, sign-off withheld; AC **0 Pass/4 Fail/6 Blocked/2 Not Run**.
- **Đã đóng**: `BUG-311/312/313/314/315/317/318/319` → **Done (QA)**; 0 Critical mở.
- **Còn mở**: `BUG-316` High In Review; `BUG-320` High (installer admin password policy → first-run fail); `BUG-321` High (4/9 plugin `NOT_INSTALLED`, install 500); `BUG-322` Medium; `BUG-323` Low.
- **PM `REV-S20-001` 1.1**: DoD **NOT MET**; Sprint **chưa đóng**; item sync `In Progress/Blocked — QA Fail 1.1`.
- **Còn Blocked/Not Run**: VM Linux 8 vCPU/16 GiB, air-gap, HTTPS/domain, upgrade N-1→N/rollback, clean-VM restore, browser Desktop/Mobile, SaaS 9-plugin/2-tenant E2E, 25-session RAM.
- **Gate**: QA FAIL 1.1; DoD NOT MET; customer acceptance Pending; closure Not closed. `check-docs` exit 0; không commit/push.

### Sprint 20 — D2 sửa Critical/High + first-run/docs, QA retest pending (2026-12-08)

- **D2**: bỏ private key/default secret khỏi bundle + `check-distribution.mjs`; entrypoint đọc `*_FILE`; base image `eclipse-temurin:21-jre-jammy`; read datasource `postgres`; migrations `V10.3.0…V10.3.3` + setup/first-run/context/support API + UI `/setup`, `/forbidden`, guards; doctor/migration version; restore DB tách; deployment/operator/user guide + developer guide.
- **Trạng thái item**: `BUG-311…319`, `TASK-584…595`, `FEAT-65…70` chuyển `In Review — D2`; chưa có QA xác nhận, không đánh Done.
- **Gate**: QA canonical vẫn `TR-S20-001` 1.0 **FAIL**; QA retest Q2 chưa xuất 1.1 trong lượt; PM DoD **NOT MET**; Sprint **chưa đóng**. `check-docs` exit 0; không commit/push.

### Sprint 21 — Reviewer 1.1 FAIL M-06/M-07; Architect 0.5 required (2026-12-08)

- **REV-S21-001 1.1 FAIL**: M-01…M-05 Fixed; **M-06** restore drill command fail (`pg_restore --clean --if-exists` permission denied; workaround pre-create schema + `--schema`); **M-07** proof gate không xác minh artifact/checksum/key.
- **Should-fix S-11…S-22**: PgBouncer Blocked, API runtime Not Run, version/index drift, retention CHECK, audit point, log PII, platform audit, pg_dump tooling.
- **Gate**: Design ready NOT READY; Q14 chưa có TR; QA/PM DoD/customer acceptance/closure Pending; chưa có item/code.
- **HANDOFF-S21-002 1.8** giao Architect 0.5; `check-docs` exit 0; không commit/push.

### Sprint 21 — Architect 0.4 delivered; reviewer re-check 0.4 (2026-12-08)

- **SOL/ADR/DES 0.4**: đóng M-01…M-05 (log_statement hợp lệ, DBA settings job/SUSET fail-closed, search_path unquoted, sequence grant audit, `openerp_provisioner`); rà S-01…S-10 + Q13/Q14 proof gate/role backup/restore/health.
- **PM**: `READ-S21-001` 0.8 §10.6; `HANDOFF-S21-002` 1.7; reviewer độc lập re-check 0.4 đang chạy; **Design ready NOT READY**, chưa có PASS.
- **Gate**: QA/PM DoD/customer acceptance/closure Pending; chưa có item/code. `check-docs` exit 0; không commit/push.

### Sprint 21 — Reviewer độc lập FAIL 5 Must-fix; Architect 0.4 remediation (2026-12-08)

- **REV-S21-001 1.0 FAIL**: PASS provisioning contract view §7.5, `NOBYPASSRLS`, `openerp_control`/`SET LOCAL ROLE`, cô lập tenant/plugin/GUC spoof, DDL denial, rotation ổn định. FAIL 5 Must-fix: M-01 `log_statement='ddl,mod'` invalid; M-02 control không set GUC SUSET; M-03 `search_path` quote; M-04 thiếu sequence grant audit; M-05 `openerp_migrator` NOLOGIN connection. PgBouncer/API/Q13-Q14 0.3 Not Run.
- **HANDOFF-S21-002 1.6**: Architect 0.4 sửa M-01…M-05 + rà S-01/S-02/S-03/S-08/Q13-Q14; reviewer re-check 0.4.
- **Gate**: **Design ready NOT READY**; QA/PM DoD/customer acceptance/closure Pending; chưa có item/code.
- **Index**: READ 0.7, docs/README, task board, work log, changelog, developer reading guide; `check-docs` exit 0. Không commit/push.

### Sprint 21 — Q13–Q14 approved; Architect 0.3 + reviewer độc lập (2026-12-08)

- **CONF-S21-001 1.1 Approved Q1–Q14**: Q13 plugin tự backup/restore/health + Core backup proof gate/audit + residual risk accepted; Q14 E2E + chứng minh bảo mật runtime + một TR canonical. AC-S21-17 bổ sung; AC-S21-06/07/11/14/15/16 cập nhật.
- **HANDOFF-S21-002 1.5**: yêu cầu Architect cập nhật SOL/ADR/DES lên 0.3 cho Q13/Q14, giữ baseline 0.2.
- **Reviewer độc lập**: `sdlc-qa` nhận kiểm runtime PostgreSQL thật (contract view §7.5, `NOBYPASSRLS`, `openerp_control`, `SET LOCAL ROLE`, PgBouncer, cross-tenant/plugin, DDL denial, credential leak) và ghi `REV-S21-001`.
- **Gate**: Scope Approved Q1–Q14; Design ready Pending Architect 0.3 + reviewer PASS + PM gate; chưa có item/code.
- **Index**: READ 0.6, CONF 1.1, HANDOFF 1.5, docs/README, task board, work log, changelog, developer reading guide; `check-docs` exit 0. Không commit/push.

### Sprint 21 — Architect 0.2; PM đối soát ĐẠT 0 Must-fix, Design ready Pending reviewer (2026-12-08)

- **Architect 0.2**: `SOL/ADR/DES` 0.2 Draft/Proposed; xử lý đủ 8 mục PM review 0.1 — platform/meta `NOBYPASSRLS` + policy tên; `openerp_control` (`CREATEROLE`, `pg_signal_backend`, `SET LOCAL ROLE` ngắn + audit); SQL provisioning contract view; grant contract role ổn định `<consumer_schema>_app`; log `ddl,mod` + residual PII; partial unique policy.
- **PM đối soát 0.2**: **0 Must-fix, 0 Should-fix mở**; D06 accepted condition. Điều kiện: PostgreSQL 16, DBA tạo `openerp_control`, audit membership `openerp_app`, PgBouncer session/direct endpoint.
- **Gate**: Scope Approved Q1–Q12; **Design ready Pending reviewer kỹ thuật độc lập + Q13/Q14**; chưa có item/code.
- **Index**: READ 0.5, HANDOFF-S21-002 1.4, docs/README, task board, work log, changelog, developer reading guide; `check-docs` exit 0. Không commit/push.

### Sprint 21 — Architect bàn giao Draft 0.1; PM review 4 Must-fix, Design ready NOT READY (2026-12-08)

- **Architect**: `SOL-S21-001`, `ADR-S21-001…003`, `DES-ARCH/DB/API/UI-S21-001` 0.1 — **Draft/Proposed**, Self-reviewed; `ADR-S21-003` đề xuất text sửa AGENTS #24 + `agent_architect.md` 2.7 (chưa áp dụng); `DES-UI` N/A có lý do.
- **PM đối soát**: 4 Must-fix — platform `BYPASSRLS` trái baseline Sprint 19; thiếu role `CREATEROLE`/`pg_signal_backend`; contract view owner/grant thiếu; grant contract view theo generation `pdb_*` gãy sau rotation. 4 Should-fix: `openerp_meta BYPASSRLS`, `READ_ONLY` không enforce, log SQL literal/PII, unique policy global nullable.
- **Gate**: Scope Approved Q1–Q12; **Design ready NOT READY** — cần Architect revision + reviewer; Q13–Q14 Pending chặn 07/08. Chưa có item/code.
- **Index**: READ 0.4, HANDOFF-S21-002 1.3, docs/README, task board, work log, changelog, developer reading guide; `check-docs` exit 0. Không commit/push.

### Sprint 21 — Scope Approved Q1–Q12, giao Architect (2026-12-08)

- **CONF-S21-001 1.0**: người dùng chốt Q1–Q12 qua `AskUserQuestion` 2026-12-08. Q1 đọc bảng Core read-only cùng tenant qua role/view/RLS; Q2 Schema-per-(Tenant,Plugin); Q3 credential per (tenant,plugin); Q4 Core + secret manager; Q5 Core sở hữu schema/migration, plugin cung cấp migration/checksum; Q6 SQL/ORM tự do, cấm DDL; Q7 bỏ gRPC/Internal Write Proxy, giữ Kafka; Q8 event/outbox; Q9 primary/replica; Q10 audit+quota+timeout; Q11 từng plugin dual-mode; Q12 SaaS multi-tenant + in-process.
- **Gate**: Scope Approved Q1–Q12; Q13–Q14 Pending (backup/health, bằng chứng nghiệm thu) chặn bước 07/08. PM giữ nguyên AGENTS #24 và `agent_architect.md` 2.7; Architect soạn ADR sửa/thay thế, người dùng duyệt sau.
- **Architect**: giao `HANDOFF-S21-002` 1.2; output SOL, ADR-001 (Core/Plugin + Core-table matrix), ADR-002 (datasource/credential/runtime), ADR-003 (migration/rollout/rule amendment), DES ARCH/DB/API/UI. Chưa có item/code.
- **Index**: READ 0.3, CONF 1.0, docs/README, task board, work log, changelog, developer reading guide. Không commit/push.

### Sprint 21 — BA bàn giao 02–04, CONF vẫn Pending (2026-12-08)

- **BA**: `RAW-S21-001` 0.2; `ANL-S21-001` 0.1 (5 phương án DB A–E, rủi ro tenant isolation từng phương án, 9 plugin/cross-plugin read, threat model 12 mục, 16 AC nháp, 12 risk); `BENCH-S21-001` 0.1 (6 nguồn thật, URL + ngày truy cập); `CONF-S21-001` 0.1 (AC-S21-01…16 đề xuất, Q1–Q14 có trade-off, gate Pending, không tự ký).
- **Phát hiện**: GUC `app.tenant_id` không đủ chống plugin có SQL tự do; phải dùng role/schema/database isolation hoặc policy theo `current_user`; đa số schema plugin chưa bật RLS.
- **PM**: giữ Scope approval Pending; chưa mở SOL/ADR/DES, chưa tạo item/code; `HANDOFF-S21-002` sẵn sàng nhưng chưa giao Architect do cần phê duyệt khách hàng.
- **Index**: READ 0.2, docs/README, task board, work log, changelog, developer reading guide; `check-docs` exit 0. Không commit/push.

### Sprint 21 — Tiếp nhận yêu cầu plugin tự kết nối CSDL trực tiếp (2026-12-08)

- **Yêu cầu người dùng**: chuyển plugin sang tự nhận connection info và kết nối/xử lý trực tiếp PostgreSQL; bỏ giao thức trung gian/giao tiếp liên plugin để lấy dữ liệu.
- **Phân loại**: architecture refactor cấp nền tảng; mở `sprint_21_plugin_direct_db` với đầy đủ 00–09, không trộn Sprint 19/20.
- **Xung đột rule**: AGENTS.md điều cấm #24 và `agent_architect.md` mục 2.7; cần ADR thay thế/sửa đổi và người dùng duyệt trước khi cập nhật rule.
- **Đã tạo**: `READ-S21-001` 0.1, `RAW-S21-001` 0.1 (Q1–Q14), `HANDOFF-S21-001` (work order BA); reserve `FEAT-71…74`, `TASK-596…615`, `REFACTOR-7…9`, `BUG-326…340`.
- **Gate**: Scope approval/Design/QA/PM DoD/customer acceptance/closure Pending; chưa có CONF/SOL/DES/item/code. Không commit/push.

### Sprint 20 — QA FAIL 1.0, PM DoD NOT MET, Sprint không đóng (2026-12-08)

- **Developer D1 (partial)**: production backend bundle Core + 9 plugin in-process + `fast-jar`; build guard plugin JAR; gate/ledger/role/seeder; installer dry-run; compose/profile; proxy template; offline bundle 5 image 361 MB; backup/verify/tamper; doctor; targeted backend isolation 4/4 trên PostgreSQL/Redis thật.
- **Security defects**: `BUG-311` Critical (private JWT key dev trong bundle/app jar) và `BUG-312` High (DB/Redis default credential trong artifact). PM đã xóa key khỏi source bundle, `target/` và image local; bug vẫn Open chờ guard + secret mount.
- **QA canonical**: `TP-S20-001` 1.0 + duy nhất `TR-S20-001` 1.0 — **FAIL**, sign-off withheld: **0/12 AC Pass** (7 Fail/3 Blocked/2 Not Run); 2 Critical, 6 High, 1 Medium mở (`BUG-311…319`).
- **PM**: `REV-S20-001` 1.0 **DoD NOT MET**; Sprint 20 **không đóng**; item sync `In Progress/Blocked — QA Fail 1.0`; `FEAT-70` giữ High (không hạ Medium).
- **Chưa làm**: first-run/single-company UI (`TASK-588/589`), restore/upgrade N-1→N thực tế, deployment/operator/user guide (`TASK-595`), VM Linux 8 vCPU/16 GiB, air-gap, HTTPS/browser, SaaS 9-plugin/2-tenant E2E.
- **Gate**: Scope Approved 1.1; Design ready conditional; QA FAIL; PM DoD NOT MET; customer acceptance Pending; closure Not closed. `check-docs` exit 0; không commit/push.

### Sprint 20 — Design ready có điều kiện, tạo FEAT-65…70 + TASK-584…595 (2026-12-07)

- **Định tuyến**: GOAL dual-deployment được xác nhận thuộc Sprint 20; Sprint 12 (Office WebApp, đã đóng) chỉ thêm pointer, không đổi nội dung.
- **Architect**: `ADR-S20-002` + `DES-ARCH-S20-002` **1.1** hợp nhất D-01…D-07 (bootstrap canonical/alias, cô lập config JAR + build guard, gate single-auth/early-return, tenant role `SET LOCAL ROLE` + backfill, catalog seeder/checksum, RAM đo sau, fanout token Optional fail-closed); §10 cập nhật theo evidence spike; Self-reviewed.
- **PM**: chốt **Design ready có điều kiện**; B-02/AC-S20-03 `Not Run` (QA đo 8 vCPU/16 GiB); B-06 reviewer độc lập Pending; không phải QA Pass.
- **Item**: tạo 6 `FEAT-65…70` + 12 `TASK-584…595` (G1–G6); giao `sdlc-developer` theo thứ tự FEAT-68 → 65 → 66 → 67 → 69 → 70.
- **Index**: sửa `TASK-576` In Review, `TASK-577…583` In Review; `docs/README.md` Sprint 20 scope 1.1/design reconciled; AC trong reading guide trỏ `CONF-S20-001` §5.
- **Gate**: Scope Approved 1.1; Design ready conditional; QA/PM DoD/customer acceptance/closure Pending. `check-docs` exit 0; không commit/push.

### Sprint 20 — B-01…B-05 resolved, cấp TASK-576…583 (2026-12-07)

- **B-01**: cho phép spike S1–S7; tạo `TASK-576` (spike build-time composition + RAM + SaaS regression), giao `sdlc-developer`; Design ready chờ Pass + reviewer.
- **B-02**: đo RAM trên 8 vCPU/16 GiB, giữ ngưỡng idle ≤4 GiB / peak ≤10 GiB.
- **B-03**: mở scope Dockerfile/pipeline 6 plugin (`TASK-577…583`); AC-S20-12 phủ đủ 9 plugin.
- **B-04**: chấp nhận bundle/version; plugin ngoài bundle phát hành bundle mới; ghi vào `CONF-S20-001` 1.1 và `DES-ARCH-S20-002`.
- **B-05**: `TASK-560` giữ Sprint 19.
- **Gate**: Scope Approved 1.0; Design ready Pending; QA Pending; chưa có `FEAT-65…70`, chưa code. Không commit/push.

### Sprint 20 — Architect bàn giao SOL/ADR/DES, Design ready Pending (2026-12-07)

- **Architect**: `SOL-S20-001`, `ADR-S20-001..003`, `DES-ARCH-S20-001/002`, `DES-DB-S20-001`, `DES-API-S20-001`, `DES-UI-S20-001` 1.0 Draft/Proposed, Self-reviewed; không tuyên bố Design ready.
- **Topology**: 4 container bắt buộc + proxy tùy chọn; PostgreSQL 2 GiB, Redis 384 MiB, backend 5,5 GiB, web 192 MiB, proxy 128 MiB; không container plugin/dịch vụ nặng.
- **Q3**: build-time composition plugin in-process, không dynamic classloader; `PluginDataTransport` in-process/gRPC; Entity Registry/RLS/SAAS path giữ nguyên.
- **Gate**: Scope Approved 1.0; **Design ready Pending** vì B-01 spike S1–S7, B-02 RAM; B-03 SaaS plugin Dockerfile, B-04 plugin ngoài bundle cần quyết. Chưa tạo item, chưa code. `check-docs` exit 0; không commit/push.

### Sprint 20 — Scope approved, mở bước 05 (2026-12-07)

- **Scope approval Approved 1.0** theo quyết định người dùng phiên chính ngày 2026-12-07: Q1 8 vCPU/16 GB/160 GB; Q3 plugin **in-process cùng Core** cho `SINGLE_COMPANY` (SaaS giữ plugin-container); Q6 offline ngay; Q10 ≤100 user/≤25 đồng thời; các câu còn lại dùng đề xuất mặc định.
- **Thay đổi AC**: topology `SINGLE_COMPANY` 4–5 container (PostgreSQL + Redis + backend Core nạp plugin in-process + web/proxy), không container plugin; AC-S20-01/02/03/05/06/11/12 cập nhật; ràng buộc kiến trúc mục 4.2 (Core/Plugin, Entity Registry, tenant isolation, classloading).
- **Mở bước 05**: giao `sdlc-architect` tạo `SOL-S20-001`, `ADR-S20-001..003`, `DES-ARCH/DB/API/UI`. Design/QA vẫn Pending; chưa tạo item file, chưa code. Không commit/push.

### Sprint 20 — Kickoff One-click On-Premise cho công ty nhỏ (2026-12-07)

- **Mở Sprint-Pack 20** `docs/sprints/sprint_20_one_click_onpremise/`: reading guide READ-S20-001, RAW-S20-001 nguyên văn, khung bước 02–09; reserve `FEAT-65…70`, `TASK-576…595`, `BUG-311…325`, `REFACTOR-4…6`.
- **BA bàn giao 01–04**: `RAW-S20-001` 0.2, `ANL-S20-001` 0.1 (P1–P8, 11 US, 16 BR, 18 edge case, 14 AC nháp, 15 risk), `BENCH-S20-001` 0.1 (6 hệ thống, 16 bài học), `CONF-S20-001` (12 AC, Q1–Q14). Phát hiện: prod compose thiếu DB/Redis/Kafka; K8s production 7 GiB limit; plugin runtime cần socket/builder/registry; chưa có `SINGLE_COMPANY`; chưa có migration guard/backup tổng hợp.

### Sprint 19 — TR 1.7: đóng 5 AC Partial, 32/32 AC Pass, 0 bug mở (2026-12-07)

- **AC-S19-12**: gateway proto compat **2/2** (legacy v1 + unknown fields → gateway hiện tại; v2 client → legacy v1 in-process) + gRPC **5/5**, module **7/7** sau test-isolation fix; giới hạn legacy binary mô phỏng.
- **AC-S19-19**: Light DOM rollback **12/12**, route/query/data/marker giữ nguyên, `reloadCount=0`, 0 console desktop+mobile.
- **AC-S19-21**: `op:route-change` v2/v1 trên app thật **2/2**; chặn `javascript:`/traversal/query key xấu, URL/rows không đổi; fix `plugin-route.ts` xác nhận.
- **AC-S19-24**: Node **24.15.0** pins/engines/lockfile/CI khớp; `npm ci` CLI/web/mobile exit 0; CLI 11/11; web/mobile build exit 0.
- **AC-S19-28**: office **679/0**; PDF E2E **8/8** (progress/cancel/recovery, oversize i18n, decrypt abort), 10 ảnh.
- **Regression**: full suite **323/0/0/0 — BUILD SUCCESS** (15m39s, PostgreSQL/Redis thật, OCI 4/4); build **11/11**; strict ID **1.398/0**; DOM 8+3 **0 trùng**; OTel tái sử dụng.
- **Gate**: QA `TR-S19-001` 1.7 **PASS 32/32 AC**, 0 Critical/High/Medium/Low; PM `REV-S19-001` 1.5 **ĐẠT kỹ thuật**; `TASK-560` backlog Sprint 20; customer acceptance Pending; không commit/push.

### Sprint 19 — TR 1.6: BUG-306 Resolved, OTel full-chain + Kafka tenant PASS, 0 open (2026-12-07)

- **BUG-306/AC-S19-23**: codemod 98 template/1.205 mount/1.212 attribute, strict audit **1.220→0** (1.398 mount), idempotent; build web/mobile/9 plugin **11/11**; DOM 8 web + 3 Ionic **0 trùng ID/0 console**; `BUG-306` Resolved.
- **OTel/AC-S19-31/32**: web trace `c8a40e…` **72 span/10 check** (browser→Core→plugin→gRPC→PostgreSQL/Redis) + QA rerun `12c8d437…` **98 span**; Kafka tenant `6b1d9e…` **14/14** với producer/consumer `tenant_id/plugin_key/query_id`; `TASK-575` Done.
- **Full suite**: 1.5 đỏ 323/1 do `OutboxRelayDlqTest` test-config; fix một dòng, `BUG-310` Resolved; retest 1.6 **323/0/0/0 — BUILD SUCCESS** (15m51s, PostgreSQL/Redis thật, OCI 4/4).
- **Gate**: QA `TR-S19-001` 1.6 **PASS**; PM `REV-S19-001` 1.4 **ĐẠT kỹ thuật**; 0 Critical/High/Medium/Low; `TASK-560` backlog Sprint 20; customer acceptance Pending; không commit/push.

### Sprint 19 — TR 1.4: G2 job tenancy PASS, OTel 7 span plugin→gateway→DB/Redis, Kafka Partial (2026-12-07)

- **G2**: 5 job nền bọc `TenantJpaContext` (platform `__shared__`, workflow từng tenant, fail-closed); `BackgroundJobTenantContextTest` 7/7 + job tests 7/7 — **14/14 PASS**. `%dedicated-jpa` vẫn opt-in; dashboard/restore staging backlog Sprint 20.
- **OTel fallback**: trace `c1b2c3d4e5f60718293a4b5c6d7e8f90` — **7 span** plugin HTTP server → Redis `get` x2 + `setex` + plugin gRPC client → gateway gRPC server → gateway PostgreSQL; QA rerun `e1b2c3d4…` 7 span. **Kafka producer span chưa có runtime evidence**, Web/Core full causal chưa chạy lại → AC-S19-31/32 Partial; `TASK-575` chưa đóng.
- **Full suite**: **323 tests / 0 failures / 0 errors / 0 skipped — BUILD SUCCESS** (18:34) trên `openerp_test` drop/recreate, PostgreSQL/Redis thật, OCI **4/4**; lần clean đầu có 1 flake `OutboxRlsIsolationTest`, targeted 5/5 hai lần.
- **Gate**: QA `TR-S19-001` 1.4 **PASS (có ngoại lệ)**; PM `REV-S19-001` 1.3 **ĐẠT kỹ thuật có ngoại lệ**; 0 Critical/High; Medium `BUG-306`; customer acceptance Pending; không commit/push.

### Sprint 19 — TR 1.3: G2/G3/G4/G6/G7 PASS, OTel full-chain Partial (2026-12-07)

- **Kết quả**: full backend suite **316 tests / 0 failures / 0 errors / 1 skipped — BUILD SUCCESS** (31:01, PostgreSQL/Redis thật, không H2); skip có điều kiện `OciRegistryClientTest`, retest riêng **4/4 PASS** khi bật registry.
- **G2**: JPA/EntityManager Database-per-Tenant opt-in `%dedicated-jpa`; resolver/connection provider, dedicated pool, provisioning Flyway, health, backup/restore, fail-closed; `TenantJpaRoutingTest` 5/5 + `TenantDatabaseProvisioningTest` 1/1.
- **G3**: gateway 2 replica + PDB; kill pod thật trên kind, Service còn 1 endpoint, pod còn lại phục vụ health/ping/execute, recovery 2/2 — **FAILOVER_PASS**.
- **G4**: Kafka production acks/idempotence/retry/DLQ/retention + Micrometer; `OutboxKafkaProductionTest` 1/1, `OutboxKafkaRelayTest` 1/1, `OutboxRelayDlqTest` 1/1.
- **G6/G7**: `BUG-309` fixed, catalog journey **2/2**; PDF AES-128 Playwright **2/2** desktop/mobile correct/wrong password, 6 ảnh, 0 application console/overflow.
- **BUG-301 upgrade path**: `V10.2.1` dọn policy non-canonical trên DB đã migrate; 8→6 policy/0 PUBLIC; probe leak 1→0; test fresh + upgrade **10/10 PASS** hai lần; `BUG-301` Resolved.
- **OTel**: Core → Gateway cùng trace id `d6f70f6a...`, parent-child, attributes tenant/plugin/query; **plugin container + Kafka span chưa có** → AC-S19-31 Partial; `TASK-575` giữ In Progress.
- **Tồn đọng**: `BUG-306` Medium (ID backlog Sprint 20, owner `REFACTOR-3`); `BUG-307`/`BUG-309` Resolved; `TASK-560` ops dashboard/staging restore để Sprint 20; 5 job nền cần bọc request context trước khi bật `dedicated-jpa` production.
- **Gate**: QA `TR-S19-001` 1.3 **PASS (có ngoại lệ)**; PM `REV-S19-001` 1.2 **ĐẠT kỹ thuật có ngoại lệ**; customer acceptance Pending; không commit/push.

### Sprint 19 — Close-out kỹ thuật: QA 1.2 PASS có ngoại lệ, PM DoD ĐẠT kỹ thuật (2026-12-07)

- **Kết quả**: full backend suite **308/308 PASS** (PostgreSQL/Redis thật, không H2); G5 runtime **10/10**; G8 Playwright harness 10/10 + login 6/6 + catalog journey 2/2; K8s kind smoke **PASS** (đã teardown); OCI local PASS; OTel trace HTTP/Core/Redis có `trace_id`/`tenant_id`/`plugin_key`/`query_id` (partial); PDFBox backend 25/25 + office 679/679 + PDF worker PASS; Verdaccio publish/install PASS, CLI 0.1.1.
- **Bug**: `BUG-301` High **Resolved**; 0 Critical/High. Medium backlog `BUG-306` (1.220 IDs), `BUG-307` (browser PDF E2E), `BUG-309` (catalog sort UI). `BUG-302/303/304/305/308` Resolved.
- **Gate**: QA `TR-S19-001` 1.2 **PASS (có ngoại lệ)**; PM `REV-S19-001` 1.1 **ĐẠT kỹ thuật**; customer acceptance Pending; không commit/push.
- **Giới hạn**: DBT JPA route chưa triển khai; OTel chưa full Web/Gateway/Plugin/DB/Kafka; gateway 2-replica failover chưa deploy; browser E2E PDF mã hóa chưa chạy; 1.220 consumer ID còn thiếu.

### Sprint 19 — Thực thi 8 nhóm Platform Hardening (Owner-directed, 2026-12-07)

- **Trạng thái**: code + cấu hình + test hiện thực trong working tree; `CONF-S19-001` **Owner-directed implementation**, `SOL/ADR/DES` + `IMP-S19-001` **Implementation Baseline (Self-reviewed) 1.0**; QA/PM DoD/customer acceptance **Pending**.
- **G1**: `TenantBaseEntity`, RLS generic `V10.0.0`, role `openerp_app` NOBYPASSRLS, `TenantGucFilter`/`TenantGucSupport`; 24/24 test targeted PASS trên DB fresh.
- **G2**: read/write datasource, `ReadQueryExecutor`, replica streaming, PgBouncer transaction pooling, `tenant_database_registry`; `ReadWriteRoutingTest`/`TenantDatasourceResolverTest` PASS.
- **G3**: module `src/plugin-gateway` + Core proxy; gRPC tests **5/5** PASS.
- **G4**: `event_outbox`/checkpoint, relay Kafka retry/DLQ, OTP/welcome after commit, cache invalidation `plugin-sdk`; 12/12 outbox tests + SDK 4/4 PASS.
- **G5/G6**: shared singleton runtime + Open Shadow DOM (feature flag), List State/route-change v2, `ErrorCode` enum TS parity 99 mã, stable ID API, Node 24.15.0, `npm pack` CLI/UI SDK; Web/Mobile/Catalog/Employee build PASS, i18n strict 100%.
- **G7**: PDF worker/OffscreenCanvas + main-thread fallback + WASM/server adapter, configurable file limit, controlled encrypted PDF error; office 679/679, PDF worker QA PASS.
- **G8**: Playwright dual-mode 12 PASS/2 skipped, OCI push/pull PASS; K8s deploy BLOCKED (không cluster), OTel collector thật chưa kiểm, WASM decryptor thật chưa có.
- **Backend full suite**: **299/299 PASS, 0 failure/0 error** trên PostgreSQL/Redis thật (`openerp_test_s19_fix`, không H2); fix audit DENIED rollback, platform account allowlist, plugin provisioning role riêng, bundle transaction suspend, test-resource isolation.
- **QA/DoD**: `TR-S19-001` 1.1 **FAIL/Withheld** (9 ảnh, full suite PASS nhưng còn `BUG-301` High + `BUG-306/307/308` Medium, K8s/OTel Blocked); `REV-S19-001` 1.0 **KHÔNG ĐẠT DoD**; Sprint 19 chưa đóng, chưa có customer acceptance. BUG-302/303/304/305 đã `Resolved (QA retest)`.
- **Không commit/push**. Chi tiết item/handoff: `docs/sprints/sprint_19_platform_hardening/07_items/`; QA canonical `TR-S19-001` chưa ban hành.

### Sprint 19 — Khởi tạo Platform Hardening: Pack 00–07 draft, gate Pending (2026-12-06)

- **Mở Sprint 19** `sprint_19_platform_hardening` theo goal trực tiếp của Chủ dự án ngày 2026-12-06, baseline `develop` commit `e6be3e9d`; 8 nhóm cải tiến nền tảng: RLS + `TenantBaseEntity` + tenant GUC; Read/Write datasource + PgBouncer + Database-per-Tenant; Plugin Data Gateway độc lập; Outbox/Kafka/cache invalidation; shared MFE runtime + Open Shadow DOM; List State/route-change/`ErrorCode`/`#id`/Node/SDK; PDF Worker/WASM; Playwright/K8s smoke/OTel.
- **BA**: [RAW-S19-001](../sprints/sprint_19_platform_hardening/01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md), [ANL-S19-001](../sprints/sprint_19_platform_hardening/02_analysis/01_ANL-S19-001_platform_hardening_analysis.md), [BENCH-S19-001](../sprints/sprint_19_platform_hardening/03_benchmarks/01_BENCH-S19-001_platform_hardening_benchmarks.md), [CONF-S19-001](../sprints/sprint_19_platform_hardening/04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) 0.9 Draft — Pending owner sign-off; 32 AC, 14 câu hỏi owner.
- **Architect**: [SOL-S19-001](../sprints/sprint_19_platform_hardening/05_solutions/01_SOL-S19-001_platform_hardening_solution.md), [SOL-S19-002](../sprints/sprint_19_platform_hardening/05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md), ADR-S19-001…004, DES-ARCH/DB/API/UI Tranche 1 — tất cả Draft (Provisional) 0.1, chưa Design ready.
- **PM**: cấp 36 item (`FEAT-54`…`FEAT-64`, `TASK-554`…`TASK-575`, `REFACTOR-1`…`REFACTOR-3`); Tranche 1 Blocked chờ CONF/design review; cập nhật reading guide, task board, docs/README, developer reading guide, work log.
- **Kiểm chứng**: `check-docs` Sprint 19 PASS (51 file, 284 link, 0 lỗi); repo-wide PASS (49 entrypoint, 1.718 link, 0 lỗi).
- **Gate**: Scope approval, Design ready, QA, PM DoD, Customer acceptance, Closure đều Pending; không code/không TR, không tuyên bố Done/PASS/Approved. Không commit/push.

### Sprint 16 — UI remediation hoàn tất: QA 4.3 PASS, PM DoD 2.0 (2026-12-06)

- **Kết quả**: [`TR-S16-001` 4.3](../sprints/sprint_16_plugin_document_template/08_testing/01_TR-S16-001_sprint_16_qa.md) **PASS**, 0 `Critical`/`High`/`Medium`/`Low` mở; [`REV-S16-001` 2.0](../sprints/sprint_16_plugin_document_template/09_review/01_REV-S16-001_sprint_16_dod_review.md) **PM DoD PASS — Ready for Owner Acceptance**; Sprint 16 chưa đóng, chờ Chủ dự án nghiệm thu.
- **ID đã đóng**: [`TASK-551`](../sprints/sprint_16_plugin_document_template/07_items/TASK-551_ui_readability_density_and_interaction_remediation.md) và `BUG-292`…`BUG-300` (`Done (QA)`), gồm `BUG-297` mobile touch target (7 checkbox `h-10 w-10 sm:h-4 sm:w-4`, 19 màn/trạng thái 0 control `< 40×40`) và `BUG-298` cột "CHỨNG TỪ" (mask + copy, mã lỗi chỉ ở cột chi tiết); `TASK-S16-011` Merged.
- **Readable content**: 0 khóa i18n thô/enum thô/UUID thô trong text/title/aria; `en.json` sạch tiếng Việt; mask 8 ký tự + nút copy ID kỹ thuật; Stable ID slug; Sticky Table + URL/F5 + Context Menu giữ nguyên; 0 `console.error`.
- **Kiểm chứng**: backend 8/8; UI build `main 745.24 kB`/`styles 118.53 kB`; UI audit 0 lỗi; `i18n:check` + strict 100%; validate PASS; `check-docs` 0 lỗi; image `a93f8af1`, container `ad702fbf` ACTIVE.
- **Gate**: `DES-UI-S16-001` 0.5 trước code; TR canonical cập nhật 4.0 → 4.3; `TRACE-S16-001` 1.1 (Addendum 1f); tồn đọng ngoài phạm vi `TASK-S16-008` (Medium), `TASK-S16-010` (Low), `TASK-552`/`TASK-553` (Medium backlog).

### Quy trình QA — Một Test Report canonical (2026-12-06)

- **Ban hành quy tắc theo yêu cầu Chủ dự án**: mỗi sprint chỉ có **một Test Report duy nhất**; mọi lần chạy lại/retest/sửa UI cập nhật cùng file, tăng version và giữ lịch sử. TR phải đủ baseline/môi trường/dữ liệu, truy vết AC, test theo luồng nghiệp vụ end-to-end và **nhúng toàn bộ ảnh nghiệm thu** trong report; cấm report thứ hai và ảnh chức năng rời rạc.
- **Quy tắc**: [agent_qa.md](../../.agents/rules/agent_qa.md) §2; đồng bộ [core_sdlc.md](../../.agents/rules/core_sdlc.md), [documentation_standards.md](../../.agents/rules/documentation_standards.md), [agent_collaboration.md](../../.agents/rules/agent_collaboration.md), [sdlc_process.md](../../.agents/rules/sdlc_process.md), [AGENTS.md](../../AGENTS.md) (điều cấm 34) và [sdlc-workflow SKILL](../../.agents/skills/sdlc-workflow/SKILL.md).
- **Template**: [TEST_REPORT_TEMPLATE.md](../system/templates/TEST_REPORT_TEMPLATE.md); cập nhật [SPRINT_REVIEW_TEMPLATE.md](../system/templates/SPRINT_REVIEW_TEMPLATE.md) và [READING_GUIDE_TEMPLATE.md](../system/templates/READING_GUIDE_TEMPLATE.md). Sprint legacy giữ nguyên lịch sử; không tạo thêm report.

### Sprint 16 — PASS LIVE — DELIVERED 2026-12-06: Plugin Document Template

- **Triển khai hoàn thiện theo yêu cầu Chủ dự án 2026-12-05** — [REV-S16-001 1.4](../sprints/sprint_16_plugin_document_template/09_review/01_REV-S16-001_sprint_16_dod_review.md), [TR-S16-001 3.0](../sprints/sprint_16_plugin_document_template/08_testing/01_TR-S16-001_sprint_16_qa.md): QA live trên Docker + UI redesign (PostgreSQL/Redis/MinIO/Mailpit), plugin cài **ACTIVE**, **0 bug `Critical`/`High` mở**; 16 lỗi QA đã sửa (gồm 2 High `BUG-287` revocation, `BUG-288` storage); hardening còn lại tại `TASK-S16-008` (Medium), `TASK-S16-010` (Low) & `TASK-S16-011` (route-state Medium/Low Backlog).
- **Bàn giao**: plugin `document-template` 1.0.0 (manifest 16 entity/51 query, 13 permission, Core slot `core.document.print-actions`); migration 16 bảng + RLS + append-only + 2 seed (`HR_LABOR_CONTRACT`, `FORM_DYNAMIC_REQUEST`); backend Quarkus registry/merge context/render PDF-DOCX-XLSX-HTML/email/batch/audit/settings; Studio kéo-thả/vẽ 3 vùng, Data Source Designer 5 bước đa nguồn, Live Preview + QR/watermark; 4 Sticky Table + Context Menu + Mobile read-only.
- **Kiểm chứng live**: plugin install `ACTIVE`; 2 seed; 35 outputs PDF/DOCX/XLSX/HTML; 8 email `SENT` (Mailpit 8); 12 batch (MERGED_PDF + ZIP); QR public `VALID`; backend 8/8 unit; build/i18n PASS; CDP 0 console error.
- **Deviation**: permission `doctpl:reprint:override` (thay mã 4-segment trong design để pass manifest validator); Office delegation fallback `DIRECT_UPLOAD_ONLY`; batch >20 xử lý khi poll tenant context.
- **UI redesign 2026-12-06**: nav ngang gọn, Kho mẫu có drawer chi tiết/cột và nút Thiết kế từng dòng, Studio 3 vùng (Thành phần/Lớp – Canvas – Xem trước/Thuộc tính), palette nhấn-để-thêm, Data Source Designer có nút Tiếp tục; sửa route F5 và proxy `/plugins-runtime`; bổ sung ẩn/hiện panel trái-phải + chế độ tập trung (zoom 75%, URL `left=0`/`right=0`); QA lại 1440/390, 0 `console.error`.
- **QA 3.0 theo template**: 6 flow end-to-end, 22 ảnh nhúng, ma trận 22 AC; phát hiện/sửa revocation list + storage container; backlog `BUG-289/290/291` tại `TASK-S16-011`.
- **Tài liệu**: [UG-S16-001](../06_user_guides/sprint_16_document_template_user_guide.md), [DEP-S16-001](../07_deployment_guides/document_template_deployment_guide.md), [DEV-S16-001](../08_developer_guides/document_template_developer_guide.md), [TR-S16-001 3.0](../sprints/sprint_16_plugin_document_template/08_testing/01_TR-S16-001_sprint_16_qa.md).

### Sprint 12 — ĐÓNG SPRINT (2026-12-05): Plugin Office WebApp

- **Sprint 12 CLOSED 2026-12-05** — [REV-S12-001 2.0](../sprints/sprint_12_office_webapp/09_review/01_REV-S12-001_sprint_12_dod_review.md): PM DoD PASS theo chỉ đạo Chủ dự án, **0 `Critical`/`High` mở**; F2/F3 Medium accepted backlog; PowerPoint ngoài phạm vi (`TASK-476`/`TASK-548` backlog). Baseline commit `1db1609b`.
- **F1 Resolved 2026-12-05**: nháp IndexedDB lưu binary + autosave + drawer `?drawer=drafts` khôi phục/xóa; PDF shell M365 (toolbar icon, thumbnail rail, zoom/fit/rotate, text layer tiếng Việt, search, annotation, mobile) PASS.
- Bàn giao: plugin `office-webapp` mở/xem/sửa `.docx`/`.xlsx` và xem PDF ngay trên trình duyệt; Office Shell + File menu + Share ACL; lưu trữ phiên bản theo tenant qua ERP Storage (MinIO); IndexedDB draft; mở mọi tệp hệ thống bằng Office trong tab mới (`FEAT-53`/`TASK-549`); Word 47/47 item (546 trang parity, bodyDice 0,9759), Excel 26/26 item (505 hàm, 155 case kỳ vọng độc lập PASS), PDF 13/13 AC.
- Kiểm chứng: smoke **679/679**; `office:server:test` **20/20, 0 skip** trên PostgreSQL 16 + MinIO thật; `office:ui:build`/`mobile:build`/`employee-plugin` PASS; i18n 0 missing; 0 `console.error` luồng chính; User/Deployment/Developer Guide đầy đủ. QA [TR-S12-017 2.1](../sprints/sprint_12_office_webapp/08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- Deviation công bố: AC-10 PARTIAL (Share chưa có role picker/E2E 2 tài khoản), AC-14 NOT PROVEN (`part-coverage.json` chưa có); không quảng cáo đạt đủ hai AC này.

### Sprint 07 — ĐÓNG SPRINT (2026-11-02): Plugin Employee

- **Sprint 07 CLOSED 2026-11-02** — [REV-S07-001 1.3](../sprints/sprint_07_plugin_employee/09_review/01_REV-S07-001_sprint_07_dod_review.md): PM DoD PASS + khách hàng nghiệm thu trực tiếp ("ok đóng sprint 7 tại đây"), **0 Critical/High, 0 item deferred còn mở**.
- **TASK-442** (hạng mục deferred cuối): WC employee **1.1.23** tải tài liệu qua **signed URL** thay blob + JWT (cả nhánh HR và self-service, không Bearer); DES-API-S07-001 **1.1** bổ sung 3 endpoint signed-url vào mục 4.4; plugin README bỏ ghi chú stale.
- Bàn giao Sprint 07: plugin `employee` (hồ sơ, phân công effective-dated, hợp đồng, self-service allowlist, duyệt nhiều cấp dạng node, tài liệu + ClamAV scan + signed URL, org chart/danh bạ, self-onboarding + notification, campaign, privacy consent/DSAR), plugin `org-structure` 1.1.3 always-on, tenant switcher web/mobile, **cutover C6** (Core projection-only, `V7.0.7` drop legacy), catalog `EMPLOYEE_DOCUMENT_TYPE` 1.0.10.
- Kiểm chứng: backend **254/254 PASS** (PostgreSQL + Redis thật), signed URL E2E **9/9**, plugin employee 18/18; browser desktop 12/12 + Ionic 7/7 + 64 ảnh 4 role; WC signed URL download PASS 2026-11-02 (TR-S07-001 **1.19** mục 2.7); BUG-161…176 Resolved.
- Ghi chú production: cấu hình `EMPLOYEE_DOCUMENT_SIGNED_URL_SECRET` riêng; staging chạy `org-cutover.mjs backup/copy/verify` + rollback drill trước deploy.

### Sprint 07 — KHỞI TẠO DISCOVERY (2026-10-29): Plugin Employee

- Tạo Sprint-Pack [sprint_07_plugin_employee](../sprints/sprint_07_plugin_employee/00_READING_GUIDE.md) bước 00–04: RAW, 2 ANL, BENCH, CONF.
- Phạm vi đã chọn (54/54 câu): hồ sơ nhân viên theo tenant, **đa phân công + effective-dated**, always-on, quản trị tenant/chi nhánh, self-service allowlist tenant, duyệt nhiều cấp, self-onboarding, chiến dịch cập nhật, org chart/danh bạ, tài liệu, privacy đầy đủ.
- Bổ sung **plugin `organization`** tách branch/department khỏi Core: organization giữ master data + access membership; employee giữ HR assignment; Core projection merge; big-bang migration; đổi namespace API/quyền/entity.
- Bổ sung **tenant switcher** trên header: UI trong employee header contribution, auth endpoint Core, revoke session cũ, clear tenant state.
- Chốt **offboarding guard**: chặn last owner/admin/platform role; chuyển quyền trước.
- [CONF-S07-001](../sprints/sprint_07_plugin_employee/04_confirmation/01_CONF-S07-001_sprint_07_scope_and_questions.md) **APPROVED 1.0** — 55/55 câu; chủ dự án duyệt scope/AC.
- Design **APPROVED 0.2** sau UI U1–U8; cấp **FEAT-36…38 / TASK-426…438**; Implementation To Do.
- **TASK-426 In Progress**: `plugins/organization` (key `org-structure`) scaffold + schema 5 bảng + model/DTO/service/resource + bootstrap endpoint; CLI validate PASS, Maven test PASS. Seed runtime pending TASK-427/428.
- **TASK-427 In Progress**: CRUD branch/department/membership/branch-access, validation/cycle/primary, outbox rows; CLI validate + Maven test PASS; projection sender TASK-428.
- **Vertical slice**: org CRUD/UI, Core projection + auth switch, employee backend (16 entities/23 permissions) + WC list/me, shared tenant switcher; plugins tests/backend/web/mobile/i18n/WC build PASS.
- **HANDOFF-S07-001**: QA partial; full scope chưa xong (cutover, permission/entity migration, employee offboard/contract/reporting, multi-level approval, onboarding/campaign/privacy, binary docs, admin UI/mobile).
- **Runtime 2026-10-30**: Docker Postgres/Redis chạy; backend `mvn test` PASS (migration V7.0.0); plugins tests PASS; employee link/unlink user endpoints added.
- **QA lần 3 (TR-S07-001 1.4)**: app thật Docker E2E desktop 12/12 + mobile Ionic 7/7 + tenant `minhvv` 4/4 (employee 1.0.4 + org-structure 1.0.0 ACTIVE), tenant switch 2 chiều, last-admin guard 409, cutover dev copy/verify PASS. 301 test Java; **BUG-164…173** resolved (tenant switcher, last-admin bypass Critical, plugin admin grant, missing slot, Docker Argon2 crash Critical, cutover conflict, self 404, mobile manifest 401, mobile route, artifact storage). `drop-legacy` deferred; QA PASS implementation.
- **UI thân thiện (TR-S07-001 1.5)**: thiết kế lại Employee WC + Công cụ HR (KPI, filter, section, mô tả, empty state), nhãn field đa ngôn ngữ, tự seed 15 field config, onboarding copy link; `employee` **1.0.6** ACTIVE trên QA + minhvv, 0 console error, desktop + mobile build PASS, i18n 1366/1055.
- **Phân công/hợp đồng + role (TR-S07-001 1.6)**: sub-tab hồ sơ có màn phân công (chi nhánh/phòng ban/quản lý/thời gian/primary) và hợp đồng (tạo/sửa trạng thái); **BUG-174** cấp quyền mặc định cho GENERAL_MANAGER/STAFF/VIEWER bằng V7.0.5 + `PluginPermissionSeeder`; role matrix 4 role PASS; `employee` **1.0.8**, 302 test Java, i18n 1383/1072, 0 console error.
- **Org UI parity + notification (TR-S07-001 1.7)**: copy màn organization từ Core sang plugin (sơ đồ, branch/department, member, branch access), bỏ menu/màn hình Core + redirect; **BUG-175** outbox JSON; onboarding invite gửi in-app notification cho email đã đăng ký (V7.0.6 + Core internal bridge); 59 ảnh 4 role; `employee` **1.1.0**, `org-structure` **1.1.3**, `in-app-notification` **1.0.9**; 302 test Java; i18n 1452/1141.
- **Catalog + tenant defaults (TR-S07-001 1.8)**: catalog `EMPLOYEE_DOCUMENT_TYPE` 9 loại; employee document select; bảng diff đề xuất; tenant mới có 8 phòng ban + luồng duyệt MANAGER → ROLE; `catalog` 1.0.9 ACTIVE QA + minhvv.
- **Approval UX + paging (TR-S07-001 1.9)**: cấu hình duyệt dạng card từng bước; paging server-side cho nhân viên/onboarding/đề xuất/chiến dịch/quyền riêng tư và client-side cho hợp đồng/phân công; bảng danh mục hiển thị text thay mã; employee 1.1.3.
- **Approval node flow (TR-S07-001 1.10)**: cấu hình duyệt thành sơ đồ node Đề xuất → bước → Hoàn tất có mũi tên, canvas chấm, chọn node + panel chi tiết, phạm vi chọn từ chi nhánh/phòng ban; ảnh desktop/mobile/minhvv; `employee` **1.1.8** ACTIVE QA + minhvv; 0 console error, overflow mobile 0.
- **Approval order fix (TR-S07-001 1.11)**: **BUG-176** — node sắp theo step_no và chọn theo object identity; backend two-phase park step để swap/reorder không vi phạm unique key; regression PASS, `employee` **1.1.11** ACTIVE QA + minhvv.
- **Role chip + notification link (TR-S07-001 1.12)**: `AuthUserInfo.rbac_role` lấy từ user_roles; topbar/dashboard hiển thị `GENERAL_MANAGER` thay vì `MEMBER`; notification drawer nhận diện URL trong body và mở link onboarding; `in-app-notification` **1.0.10** ACTIVE QA + minhvv.
- **Unsaved guard tenant switch (TR-S07-001 1.13)**: event `op:before-tenant-switch` cancelable; employee drawer mở chặn switch và hiện banner nhắc đóng biểu mẫu; `employee` **1.1.12** ACTIVE QA + minhvv.
- **Branch scope + DSAR + drop-legacy (TR-S07-001 1.14)**: gateway forward `X-User-Branch-Ids`; employee list `EXISTS branch_id IN` cho non-admin; DSAR export JSON + anonymize PII; drop legacy org tables QA sau backup/verify; `employee` **1.1.17**.
- **ClamAV scan (TR-S07-001 1.15)**: thêm ClamAV INSTREAM scan + compose profile `av`; image chỉ mở local socket nên chưa verify end-to-end; `employee` **1.1.18**.
- **Deferred closure hoàn tất (2026-11-01, chỉ đạo "hoàn tất tất cả, không đẩy sprint sau")**:
  - **Cutover C6 (ADR-S07-002)**: migration `V7.0.7__organization_cutover_drop_legacy.sql` — drop 4 bảng legacy `branches`/`departments`/`user_department_memberships`/`user_branch_assignments` + xóa permission `core:*` cũ + seed `org-structure` **locked default-install** (always-on Q44); xóa toàn bộ `modules/organization` (REST/entity/service); `SecurityContextService` **projection-only**; `AuthService` bỏ provisioning legacy (org plugin bootstrap đảm nhận); `TenantQuotaService` + `SampleRecordService` đọc projection; test fixtures chuyển projection; **backend suite 254/254 PASS** trên PostgreSQL thật.
  - **Signed URL tài liệu (TASK-433 0.3)**: `POST /documents/{id}/signed-url` + `POST /me/documents/{id}/signed-url` + `GET /signed-documents/{id}` — HMAC-SHA256 + TTL ngắn hạn (mặc định 300s); plugin 18/18 PASS; production cần cấu hình `EMPLOYEE_DOCUMENT_SIGNED_URL_SECRET` riêng.
  - **Catalog 1.0.10 manifest sync**: root + resource `plugin.json` đồng bộ (version/ui/tag); `open-erp validate` PASS; runtime rebuild chờ QA.
  - Items đồng bộ: FEAT-36…38 + TASK-426…438 **Done (QA)**; TR-S07-001 **1.17**; **[REV-S07-001 1.0](../sprints/sprint_07_plugin_employee/09_review/01_REV-S07-001_sprint_07_dod_review.md)** Draft ready — chờ chủ dự án duyệt để đóng Sprint.
- **Commit `52fee05c` + runtime E2E PASS (TR 1.18 / REV 1.1, 2026-11-01)**:
  - Commit toàn bộ Sprint 07 (464 file, +74.081/−5.449); backend mới deploy với **V7.0.7 apply thật** trên dev DB.
  - **employee 1.1.22** (signed URL trả gateway prefix + `tenant_id`), **catalog 1.0.10** (bundle JAR + UI document types) — publish/upgrade tenant QA ACTIVE, lifecycle 7 bước OK.
  - **Signed URL E2E 9/9**: tải tài liệu KHÔNG cần Bearer qua gateway signed passthrough (`PluginRuntimeGatewayResource` — GET `…/signed-documents/**` với `sig`+`tenant_id`); tampered/forged/expired đều 403, replay trong TTL 200; browser employee/catalog **0 console error**.
  - TR-S07-001 **1.18** (mục 2.6 runtime E2E), REV-S07-001 **1.1** Ready for review.

### Sprint 06 — ĐÃ ĐÓNG (2026-10-29): Nền tảng phát triển plugin

- Template 2.0 zero-DB + CLI tương tác: `create`, `generate entity|field|relation|crud|menu|ui-contribution`, `validate`, `upgrade`, `package`, `publish`, `dev`; CLI tests 11/11 ([FEAT-33](../sprints/sprint_06_plugin_dev_platform/07_items/FEAT-33_plugin_template_and_cli.md)).
- Core render UI extension: slot/contribution runtime, WC/MF loaders, plugin-hosted slots, `/settings/system`; bỏ `PluginRenderMode.IFRAME` ([FEAT-34](../sprints/sprint_06_plugin_dev_platform/07_items/FEAT-34_core_rendered_ui_and_iframe_removal.md)).
- Catalog migrate iframe → Web Component **1.0.9**, desktop + mobile read-only; `in-app-notification` **1.0.7** thay bell Core, bell drawer, platform defaults + tenant override; drop bảng `tenant_notifications` ([FEAT-35](../sprints/sprint_06_plugin_dev_platform/07_items/FEAT-35_in_app_notification_plugin.md), [TASK-424](../sprints/sprint_06_plugin_dev_platform/07_items/TASK-424_complete_in_app_notification.md)).
- QA: [TR-S06-001](../sprints/sprint_06_plugin_dev_platform/08_testing/02_TR-S06-001_sprint_06_test_report.md) 1.5 — **22/22 AC PASS**, 7 bug Resolved (BUG-154…160), backend 32/32, CLI 11/11, web/mobile build PASS, i18n 13/13, desktop + mobile 0 console error/overflow 0.
- Đóng gói: [REV-S06-001](../sprints/sprint_06_plugin_dev_platform/09_review/01_REV-S06-001_sprint_06_dod_review.md) — PM DoD PASS + khách hàng nghiệm thu, **Sprint 06 CLOSED 2026-10-29**; 0 Critical/High mở.
- Docs: UG-S06-001 1.4 + 13 ảnh; create plugin/web packaging/shared UI/deployment/CLI guides đồng bộ; bỏ hướng dẫn iframe/CORE_IN_PROCESS.

### Sprint 05 — ĐÃ ĐÓNG (2026-10-29): Catalog plugin

- Plugin catalog độc lập `plugins/catalog`: zero-DB + gRPC data gateway/mTLS, core-owned migrations, UI iframe desktop/mobile, shared runtime **1 container/version/scope** ([TASK-406](../sprints/sprint_05_catalog_plugin/07_items/TASK-406_plugin_runtime_per_version.md)).
- Quan hệ loại + workspace cha/con trong item drawer; clone/sync system type; bỏ action inline ở type list ([FEAT-31](../sprints/sprint_05_catalog_plugin/07_items/FEAT-31_catalog_type_relations_child_picker.md), [FEAT-32](../sprints/sprint_05_catalog_plugin/07_items/FEAT-32_catalog_tenant_system_type_clone_sync.md), [TASK-404](../sprints/sprint_05_catalog_plugin/07_items/TASK-404_catalog_item_relation_workspace_ux.md), [TASK-405](../sprints/sprint_05_catalog_plugin/07_items/TASK-405_catalog_type_list_remove_inline_actions.md)).
- QA: [TR-S05-002](../sprints/sprint_05_catalog_plugin/08_testing/03_TR-S05-002_plugin_architecture_test_report.md) PASS kiến trúc; [TR-S05-003](../sprints/sprint_05_catalog_plugin/08_testing/04_TR-S05-003_feat31_32_test_report.md) PASS FEAT-31/32; [TR-S05-004](../sprints/sprint_05_catalog_plugin/08_testing/05_TR-S05-004_task404_task406_test_report.md) PASS TASK-404/406. Backend 268 PASS/0 fail/1 skip; i18n 13/13; desktop + mobile 390×844 0 console error.
- Đóng gói: [REV-S05-001](../sprints/sprint_05_catalog_plugin/09_review/01_REV-S05-001_sprint_05_dod_review.md) — PM DoD PASS + khách hàng nghiệm thu, **Sprint 05 CLOSED 2026-10-29**; 0 Critical/High mở. Backlog Medium: [TASK-407](../sprints/sprint_05_catalog_plugin/07_items/TASK-407_cli_scaffold_zero_db.md) (CLI scaffold zero-DB) — **Done (QA) trong Sprint 06**.

### Sprint 03 — ĐÃ ĐÓNG (2026-10-05)

- Code: BUG-117 (data policy tenant-unique + backfill admin), BUG-118 (org mặc định khi đăng ký), BUG-119/120 (route-state + drawer flush), TASK-354 (avatar qua `TenantFileStorage`), BUG-98 (notification bell + banner), TASK-346 (cycle detection + recovery job), TASK-347 (CLI `publish`).
- [QA-03](../sprints/sprint_03_plugin_manager/08_testing/QA-03_qa_verification_2026-10-05.md) xác nhận **8/8 item PASS**; phát hiện + sửa 2 lỗi Medium (envelope lỗi endpoint binary; deep-link drawer organization).
- Đóng theo chỉ đạo chủ dự án; chữ ký độc lập/khách hàng ghi rõ tại mục 5/9 [biên bản Sprint 03](../sprints/sprint_03_plugin_manager/09_review/sprint_review.md).

### Sprint 04 — KHỞI TẠO TÀI LIỆU (Discovery, 2026-10-05)

- Tạo Sprint-Pack `sprint_04_ui_ux_experience` bước 00–07 cho 6 mảng: theme/design tokens, motion & animation, icon Feather, context menu danh sách, loading bar & skeleton theo vùng, mở rộng đa ngôn ngữ.
- Trạng thái: RAW/ANL/BENCH/CONF/SOL/DES/FEAT đều **Draft/To Do**; **CONF-S04-001 Pending** (scope chờ khách xác nhận). Chưa có mã nguồn Sprint 04.
- Quyết định khách đã chốt: theme **theo tenant** (≥3 theme), context menu **chỉ Desktop**, **top progress bar** + skeleton theo vùng, **13 locale** (gồm `ar` ⇒ cần khung RTL), animation nhanh/ưu tiên hiệu năng; **vuông vắn chỉ bắt buộc theme mặc định** (đã cập nhật [ui_ux_standards](../../.agents/rules/ui_ux_standards.md) + [AGENTS.md](../../AGENTS.md)).

### Quy trình & tài liệu — 2026-10-05

- [TASK-349](../sprints/sprint_03_plugin_manager/07_items/TASK-349_standardize_sdlc_and_developer_documentation.md): thống nhất phối hợp AI, quyền ghi, dependency/handoff, ID/phiên bản/thứ tự đọc và nguồn gate.
- Bổ sung onboarding developer, sửa hướng dẫn coding/shared UI, bổ sung lộ trình đọc cho Sprint 01–03, chuẩn hóa templates và checker tài liệu.
- [Review workflow](../sprints/sprint_03_plugin_manager/09_review/04_REV-S03-004_sdlc_workflow_review.md) ghi kiểm chứng/giới hạn; đây là thay đổi tài liệu, không công bố release hoặc nghiệm thu sản phẩm.

### Sprint 01 - ĐÃ ĐÓNG (2026-09-18)
- Core IAM hoàn chỉnh: Đăng ký cá nhân/doanh nghiệp, Đăng nhập & chọn Workspace, Quên mật khẩu, 2FA TOTP, Quản lý tài khoản trên Web (Angular 22) + Mobile (Ionic 8).
- Chất lượng: 46/46 BUG Done; backend 30/30 test PASS; Web/Mobile build PASS; Theme Sáng/Tối/Hệ thống; responsive điện thoại.
- Tài liệu: UG-01 User Guide (25 ảnh), TR-01 Test Report, Entity Registry.

### Sprint 02 - CONFIRMATION GATE ĐÃ ĐƯỢC PHÊ DUYỆT (2026-09-18) - SẴN SÀNG LẬP TRÌNH
- Khách hàng đã ký duyệt `CONF-01` + toàn bộ **9 mục Phụ lục rà soát**; Confirmation Gate chính thức ĐÓNG, Sprint 02 chuyển sang Bước 7 (Lập trình).
- Tài liệu đã rà soát & đồng bộ: 22+ tài liệu BA/PM + Kiến trúc (7 Data Scopes, RBAC runtime `@RequirePermission`, quota enforcement, Break-Glass APIs, role-source migration, Tenant state machine + EXPIRED, Multi-Branch Manager, Audit Log Storage hash chain/partition, Super Admin Lifecycle + CLI, endpoint/i18n mapping/test cases, Flyway V2 + integrity constraints, guard FE/Mobile).
- Backlog: **65 item** trong `07_items/` (`BUG-49→73`, `TASK-267→297`, `FEAT-10→18`) — TASK-297 (guard SUPPORT_ENGINEER) bổ sung đầu Wave 3.
- **Wave 1 (Foundation) hoàn tất 2026-09-18**: Flyway `V2.0.0` + `V2.0.1` (13 bảng mới + partition audit tháng; seed 24 permissions, 5 system roles, 16 user_roles, 14 primary branch assignments); Entity Registry 20 entity; `/q/health` UP (Database + Redis); backend `mvn test` 51/51 PASS; Web + Mobile build PASS (i18n 578/316 key parity).
- **Wave 2 (Backend APIs + Enforcement Engine) hoàn tất 2026-09-18**: Enforcement Engine (`UserSecurityContext` Redis `sec:ctx` TTL 15 phút, `@RequirePermission` + `PermissionEnforcementFilter`, 7 Data Scope, `TenantQuotaService`, Reference Entity `/api/v1/core/sample-records`); Platform APIs (login `platform_role`, impersonation ≤30 phút, tenants/users/health, audit hash chain SHA-256 + verifier + partition/retention, admins lifecycle + CLI, tenant lifecycle job); Organization/IAM APIs (cây tổ chức, memberships/branch assignments, roles CRUD, role-permissions, user-role, data-resources/data-policies, cross-tenant guards). Full `mvn test` **157/157 PASS** (PostgreSQL + Redis thật); Web + Mobile build PASS; **48/64 item Done** (12 In Progress, 4 To Do).
- **Wave 3 (Tích hợp enforcement + sửa vòng lặp mật khẩu + guard SUPPORT_ENGINEER) hoàn tất 2026-09-18**: retrofit `@RequirePermission` toàn bộ IAM/Organization + API legacy (`PermissionRetrofitApiTest`, `AuditWiringTest`); quota call site thật `AuthService.registerBusiness/verifyEmail/resolveTenantAndIssueToken` → `AccountService.enforceUserQuota` (409 `PLATFORM_TENANT_QUOTA_EXCEEDED`); guard `@BlockDuringImpersonation` (403 `SUPERADMIN_IMPERSONATION_SECRET_EXPORT_FORBIDDEN`) cho export/change-password/2FA; plugin allowlist `TenantPluginAllowlistService` (403 canonical `PLATFORM_PLUGIN_NOT_ALLOWED`); fix vòng lặp `PLATFORM_PASSWORD_CHANGE_REQUIRED` (clear cờ + allowlist + audit `PLATFORM_ADMIN_PASSWORD_CHANGED`); guard SUPPORT_ENGINEER đồng bộ Web/Mobile; FE role matrix dùng GET thật, user picker `GET /iam/users`, guard đọc claim `permissions`, trang must-change-password. Full `mvn test` **178/178 PASS** (PostgreSQL + Redis thật); Web + Mobile build PASS; **55/65 item Done** (10 In Progress, 0 To Do).

### Sprint 02 - ĐÃ ĐÓNG (2026-09-19) - DoD Gate PASS
- **Nghiệm thu cuối (TR-02)**: fix & xác nhận PASS toàn bộ bug High còn lại — **BUG-78/82** (job sweeper impersonation chạy worker thread, phiên quá hạn tự đóng `TIMEOUT` + audit, 0 lỗi JTA/IO thread), **BUG-80** (catalog plugin tùy chọn + switch sales/unknown-x, không mất dữ liệu khi lưu), **BUG-81** (Web Platform hết tràn ngang 54px, Drawer full-width 390); nâng cấp **FEAT-19** (Canvas graph ~60 FPS, cây 405 node, zoom/pan/F5), **FEAT-20** (plugin list dọc + search + đếm X/Y), **TASK-298** (13 màn × 390/768 overflow 0) → Done. Phát sinh **BUG-83** (Medium, touch target shared topbar/nav) — FE đã fix + build PASS.
- **Kiểm chứng**: full `mvn test` **193/193 PASS** (PostgreSQL + Redis thật, không H2); Web + Mobile build PASS; **239 ảnh QA**, **0 console error**, overflow 0 toàn bộ; **0 Critical/High** mở.
- **Đóng gói tài liệu**: **REV-02** sprint review (demo checklist, retrospective, tồn đọng); **UG-02** User Guide kèm **27 ảnh** (`docs/06_user_guides/sprint_02_superadmin_rbac_user_guide.md`); cập nhật deployment guide (bootstrap secret/emails, plugin catalog, TTL impersonation, jobs nền, CLI `admin-cli`, timezone UTC); chuyển FEAT-10→18 sang `Done`, TASK-293 → `Deferred`.
- **Kết quả item**: **77/78 Done** (BUG-49→83: 35; FEAT-10→20: 11; TASK-267→298: 31), **1 Deferred** (TASK-293 Medium), 0 `To Do`/`In Progress`.

### Sprint 03 - Code hoàn tất & QA Dual-mode (2026-10-04) — `[ ]` CHƯA ĐÓNG (chờ ký duyệt)
- **Tính năng**: FEAT-21 (Plugin Manager — danh mục/phiên bản, một bảng `tenant_plugins`, vòng đời cài/gỡ/bật/tắt/nâng cấp/rollback, soft uninstall giữ dữ liệu, khóa khẩn cấp + cưỡng chế gỡ + thông báo, plugin riêng tenant, Marketplace Web + Mobile read-only); FEAT-22 (`@open-erp/cli` zero-dependency: `create`, `generate entity|menu|ui-contribution`, `validate`, `package` checksum SHA-256, `link`, `inspect`, `dev`); FEAT-23 (3 kênh phân phối Docker Hub / Image Registry / JAR + Web bundle, MinIO, image builder Docker/Kaniko, Deployer container-per-tenant Docker/K8s, Tenant Datasource Router schema riêng + DB role least privilege, Plugin Host WC/MF/iframe).
- **Kiểm thử**: backend full suite **211/211 PASS** trên PostgreSQL + Redis thật (không H2; bổ sung sau → **220/220 PASS**); Web/Mobile `ng build` PASS; CLI smoke 3/3; i18n parity Web 864/864 · Mobile 535/535. **QA dual-mode browser thật 40/40 PASS, 0 console error** (tenant 18/18, route-state 8/8, platform 6/6, Ionic 390×844 8/8) + các vòng bổ sung 4/4, 9/9, 5/5; ảnh tại `08_testing/evidence/screenshots/`.
- **E2E**: `npm run e2e:plugin` (CLI create → package → cài lên dev local → container/schema/ledger `ACTIVE`) PASS 2026-10-04; fix BUG-109/110/112/113/115/116/99 kèm bằng chứng.
- **Item**: **174 tổng** — **167 `Done`/`Resolved`**; **7 chưa hoàn tất** gồm 4 BUG `In Review` (**BUG-86, BUG-92, BUG-93, BUG-94** — chờ Reviewer ký) và 3 `Deferred → Sprint 04` (**BUG-98, TASK-346, TASK-347**); **TASK-348** `In Review` (7/7 màn chính Done); **TASK-331/TASK-337** `In Progress` (cần hạ tầng registry thật).
- **Tài liệu**: [REV-03 sprint_review.md](../sprints/sprint_03_plugin_manager/09_review/sprint_review.md) trạng thái **CHƯA ĐÓNG — CHỜ KÝ DUYỆT**; cập nhật `task_board.md`, `work_log.md`. **User Guide UG-03 đang được soạn song song**, chưa ban hành.
- **Trạng thái**: **KHÔNG tuyên bố đã đóng Sprint**. Còn 4 điều kiện: Reviewer ký 4 BUG + TASK-348; ban hành UG-03 kèm ảnh; PM ban hành `sprint_review.md`; Khách hàng sign-off Bước 7/8/9.

### Known Issues
- Không còn issue mở cho Sprint 01 (đã đóng 2026-09-18).
- Sprint 02: **77/78 item Done**; **1 `Deferred`** (TASK-293 — cold archive audit MongoDB/S3 WORM + legal hold, Medium, cần Docker Compose profile `mongo`/`storage`); **0 `To Do`/`In Progress`**; **0 bug mở mức Critical/High** (toàn bộ BUG-49→83 đã Done). Sprint 02 đã **ĐÓNG theo DoD Gate ngày 2026-09-19**, chờ chữ ký nghiệm thu khách hàng tại REV-02.
- Tồn đọng chuyển Sprint 03: TASK-293 (cold archive); API mời/thêm thành viên (quota hiện enforce ở luồng đăng ký); storage quota (chờ module upload); Remote CLI script + subcommand mở rộng; QA re-measure BUG-83 runtime.

### Fixed
- BUG-51/TASK-267: Enforce quyền chức năng runtime toàn bộ IAM/Organization + API legacy (403 `IAM_PERMISSION_DENIED_FUNCTIONAL`); self-profile `GET/PUT /account/profile` default-allow có chủ đích.
- BUG-53: Wire quota call site thật trong luồng đăng ký (409 `PLATFORM_TENANT_QUOTA_EXCEEDED`, params `{limit, current}`).
- BUG-68: Chặn export secret/đổi mật khẩu/2FA trong phiên impersonation (403 `SUPERADMIN_IMPERSONATION_SECRET_EXPORT_FORBIDDEN`).
- TASK-270: Enforce plugin allowlist (403 canonical `PLATFORM_PLUGIN_NOT_ALLOWED`, audit `PLUGIN_ACCESS_DENIED`).
- Sửa vòng lặp `PLATFORM_PASSWORD_CHANGE_REQUIRED`: clear cờ sau đổi mật khẩu + allowlist `POST /account/change-password`/`GET /account/profile`, audit `PLATFORM_ADMIN_PASSWORD_CHANGED`.
- TASK-297: Đồng bộ guard platform Web/Mobile cho SUPPORT_ENGINEER (read-only, `/platform/admins` chỉ SUPER_ADMIN).
- BUG-74: Bổ sung `allowed_plugins` vào danh sách tenant để Drawer Hạn mức không ghi đè mất plugin.
- BUG-75: Impersonation token mang `session_id`, gọi được API org/iam trong phiên.
- BUG-76: Token cũ bị chặn sau đổi mật khẩu bắt buộc + tự điều hướng về `/login`.
- BUG-77: Toggle mobile đạt touch target ≥40px (44×40).
- BUG-78: Sửa vòng lặp phiên impersonation quá hạn chặn khóa tenant (đóng lại sau fix BUG-82).
- BUG-79: Timestamp hiển thị theo timezone/locale người dùng (+7h với `Asia/Ho_Chi_Minh`, null `—`).
- BUG-80: Catalog plugin config-driven `openerp.platform.plugin-catalog` + merge catalog, switch tùy chọn hoạt động.
- BUG-81: Web Platform hết tràn ngang tại 390×844 (+54px → 0), Drawer full-width.
- BUG-82: `ImpersonationTimeoutJob` chạy worker thread, phiên quá hạn tự đóng `TIMEOUT` + audit, hết lỗi JTA IO thread.
- BUG-83: Shared topbar hamburger + nav Settings đạt touch target ≥40px tại ≤639px (FE fix, build PASS; QA re-measure runtime Sprint 03).
- BUG-48: Enforce độ phức tạp mật khẩu (hoa+thường+số+đặc biệt) cho đăng ký cá nhân/doanh nghiệp và đặt lại mật khẩu; trả VALIDATION_PASSWORD_TOO_WEAK.
- BUG-47: Chuẩn hóa API contract 4 khuôn mẫu - validation errors[{field,code,params}], sessions data.items, envelope luôn có data (null), malformed JSON code.
- Sửa toàn bộ liên kết hỏng và chuẩn hóa đường dẫn theo cấu trúc Sprint-Pack (00-09) trong `docs/`, templates, changelog, work log và file quy tắc `.agents/`.
- Đồng bộ thiết kế 2FA (nơi lưu Backup Codes, endpoint, thời điểm trả mã dự phòng, khóa sau 3 lần nhập sai) giữa ANL-01, DES-01, DES-02 và FEAT-05.
- Bổ sung thiết kế Personal Workspace, dữ liệu tạm thời trong Redis và các endpoint auth còn thiếu (`refresh`, `logout`, `resend-verification`).

### Added
- Khởi tạo quy trình phát triển phần mềm chuẩn mực 9 bước Docs-driven Multi-Agent SDLC.
- Cấu hình quy tắc dự án trong `.agents/rules/sdlc_process.md` và `AGENTS.md`.
- Playbook kỹ năng đa vai trò trong `.agents/skills/sdlc-workflow/SKILL.md`.
- Bộ khung tài liệu giao tiếp và biểu mẫu trong thư mục `docs/`.
- Tích hợp mô hình Agile Sprints: Quản lý task, bug, feature, refactor dưới dạng từng file độc lập.
- Thiết lập quy tắc đóng Sprint nghiêm ngặt (Không còn item > Medium).
- Bộ biểu mẫu Agile trong `docs/system/templates/`.
- Ban hành quy chuẩn Kiến trúc Microservices và Multi-Tenant SaaS.
- Thiết lập ranh giới Core tối giản (Auth, Account, RBAC, Data RBAC, Plugin Manager) và hệ sinh thái Plugin nghiệp vụ độc lập.
- Thiết lập cơ chế Semantic Versioning và Data Migration hai chiều (`up`/`down`) an toàn theo từng Tenant.
- Ban hành bản thiết kế kiến trúc [SYSTEM_BLUEPRINT.md](../system/architecture/SYSTEM_BLUEPRINT.md) và mẫu [PLUGIN_SPEC_TEMPLATE.md](../system/templates/PLUGIN_SPEC_TEMPLATE.md).
- Ban hành Tech Stack chuẩn mực: Backend **Quarkus (Java)**, Web **Angular >= 22 + Tailwind CSS v4**, Mobile **Ionic 8 + Angular**.
- Ban hành quy tắc Component-First cho Thư viện giao diện dùng chung (Shared UI Library) và hạn chế tối đa thư viện bên thứ 3.
- Ban hành cơ chế Entity Registry cho các thực thể CSDL của module/plugin.
- Tích hợp hạ tầng lưu trữ & messaging quy mô lớn: PostgreSQL (hỗ trợ Shared DB, Database-per-Tenant, Master - Slave / Read-Replicas), MongoDB Replica-Set, Redis và Apache Kafka.
- Ban hành ma trận phân định tính năng Desktop (đầy đủ) vs Mobile (tối giản).
- Tích hợp `docker-compose.yml` cho toàn bộ hệ sinh thái dịch vụ Local Dev (PostgreSQL Primary/Replica, MongoDB, Redis, Kafka, Kafka UI, MinIO, Mailpit).
- Cung cấp bộ công cụ điều phối tập trung đa nền tảng (`Makefile`, `scripts/dev/*.sh`, `scripts/dev/*.bat`) cho Backend Quarkus, Web Angular và Mobile Ionic.
- Xây dựng cấu hình đóng gói & triển khai Staging/Production (`deployments/docker/` và `deployments/k8s/` qua Kustomize) kèm script tự động (`scripts/deploy/`).
- Bổ sung 3 bộ tài liệu cốt lõi vào hệ thống tài liệu dự án:
  - `docs/06_user_guides/`: Hướng dẫn sử dụng phần mềm chuẩn mực, bắt buộc có hình ảnh trực quan (`assets/`).
  - `docs/07_deployment_guides/`: Hướng dẫn cài đặt & triển khai (Local, Docker Staging, K8s Production).
  - `docs/08_developer_guides/`: Hướng dẫn phát triển phần mềm (Coding standards Quarkus/Angular, Plugin guide, Shared UI guide).
- Tối ưu hóa tài nguyên Local Dev: Chuyển đổi `docker-compose.yml` sang cơ chế phân tầng Profiles. Mặc định chỉ chạy tối thiểu PostgreSQL Primary + Redis (~300MB RAM); các dịch vụ nặng (Kafka, MongoDB, Read-Replica, MinIO, Mailpit) chạy on-demand theo từng module. Bổ sung giới hạn memory cho toàn bộ local containers.
- Ban hành Chính Sách Kiểm Thử Thực Dụng: Bãi bỏ viết Unit Test cho Frontend (Angular/Ionic), chuyển sang Kiểm thử thủ công trên Trình duyệt (Browser Manual Testing) cho QA/QC; tập trung Unit Test tự động cho 100% logic Backend Quarkus Java.
- Ban hành Quy Chuẩn UI/UX ERP Hiện Đại: Mật độ thông tin cao (font chữ nhỏ `text-xs`/`text-sm`, đệm hẹp `p-1`/`p-2`), thiết kế vuông vắn sắc nét (`rounded-none`/`rounded-sm`), và triết lý Anti-Modal (thay thế Modal bằng Angular Router, Drawer trượt từ cạnh phải hỗ trợ xếp chồng, và Chia màn hình đa cột).
- Khởi động Sprint 01: Core Identity, Access & Account Management:
  - Thiết lập kế hoạch Sprint 01 (`sprint_plan.md`) và 6 Feature tracking files (FEAT-01 đến FEAT-06).
  - Hoàn tất tài liệu phân tích nghiệp vụ (RAW-01, ANL-01, BENCH-01, CONF-01).
  - Ban hành bản thiết kế giải pháp và chi tiết kỹ thuật (SOL-01, CORE_IAM_DATABASE_SCHEMA, CORE_IAM_API_SPEC, CORE_IAM_UI_SPEC).
- Ban hành Quy Chuẩn API Contract Đa Ngôn Ngữ (i18n Code-Driven): Bãi bỏ hardcode message văn bản trong API responses, chuẩn hóa envelope bằng mã định danh `code` và `params` nội suy cho Frontend tự chủ chuyển ngữ.
- Khách hàng phê duyệt xác nhận bổ sung tài liệu Sprint 01 sau rà soát nhất quán (CONF-01 Mục 3), chính thức chuyển sang Bước 7 - Lập trình.
- FEAT-07: Web responsive cho điện thoại + Mobile Navigation Drawer (menu/language/theme/logout) và Theme Switcher System/Light/Dark (class-based dark mode, persist localStorage).
- FEAT-08: Ionic Mobile Side Menu (thông tin tài khoản, menu, ngôn ngữ, theme, đăng xuất) + Theme Switcher class-based Sáng/Tối/Hệ thống (Ionic dark.class.css + Tailwind class strategy, persist localStorage).
- FEAT-09: Ionic Mobile - tối ưu màn hình Auth cho điện thoại (touch target, safe-area) và chuẩn hóa điều hướng NavController (forward/back/root, replaceUrl) cho back/forward mượt mà.
- **UG-02**: Hướng dẫn sử dụng Sprint 02 (Super Admin, RBAC & phân quyền dữ liệu) kèm **27 ảnh chụp thật** tại `docs/06_user_guides/sprint_02_superadmin_rbac_user_guide.md` + `assets/sprint_02_superadmin_rbac/`.
- **REV-02**: Biên bản nghiệm thu & đóng Sprint 02 với demo checklist, bài học kinh nghiệm và danh sách tồn đọng chuyển Sprint 03 (`docs/sprints/sprint_02_superadmin_rbac/09_review/sprint_review.md`).
- **Deployment config Sprint 02**: tài liệu hóa `OPENERP_ADMIN_BOOTSTRAP_SECRET`, `openerp.platform.bootstrap-emails`, `openerp.platform.plugin-catalog`, TTL impersonation, các job nền (partition/retention/lifecycle/impersonation-timeout), CLI `admin-cli` (bootstrap/list-admins/grant-admin/revoke-admin) và lưu ý timezone UTC trong bộ tài liệu `docs/07_deployment_guides/`.

- **Sprint 21 (Plugin Direct DB Access)**: Design ready READY sau `REV-S21-001` 1.3 PASS (0 Critical/High; M-08/M-09/S-23/S-24 closed, regression 72/72); Architect 0.6/0.7/0.8; tạo 32 item (`FEAT-71…74`, `TASK-596…620`, `REFACTOR-7…9`). Triển khai nền: DB control plane/provisioner (601/620), contract DTO/error code (596), migration executor/provisioner chain (605–607), credential/secret/DBA settings (597/598/619), Core-read/contract views/security (602–604), SDK direct pool/dual-mode (599/600/REFACTOR-7), developer/deployment guides (613/614); S-26 audit action fix. `TASK-608/616/617` (backup/restore/health/proof) đã bàn giao In Review, test PG16.16 13/13; runbook bổ sung lọc TOC view (D-19). Còn `TASK-609–612` rollout/bỏ gRPC, `TASK-615` rule chờ duyệt, `TASK-618` QA/TR canonical. PM DoD **chưa đạt** do High mở và chưa có TR.

- **Sprint 21 — TASK-615 rule amendment:** người dùng duyệt nguyên văn rule #24/§2.7 ngày 2026-12-08; PM cập nhật `AGENTS.md` và `.agents/rules/agent_architect.md`; ADR-S21-003 chuyển 0.9 Accepted/Approved; `TASK-615` Done; `check-docs` exit 0.

- **Sprint 21 — QA `TR-S21-001` 1.2 FAIL/Blocked; PM DoD NOT PASS:** QA chạy 227 lượt test PASS (202 unique; 154 backend/SDK/CLI lần đầu + 57 R3 + 16 migration), 3 bộ SQL assertion PASS, 7 flow E2E (5 Pass/2 Blocked), browser desktop/mobile 0 page error, một TR canonical với 13 ảnh nhúng; **9 AC Pass/7 Blocked/1 N/A**. Phát hiện **BUG-326 High** (cross-plugin write tin fanout token + header tự khai, giả tenant/plugin nguồn). R3 bàn giao TASK-609/612 In Review (57 test PASS, 9 plugin package). PM tạo TASK-621 cho form outbox/target consumer; `REV-S21-002` 1.1 **NOT PASS** — Sprint 21 chưa đóng, cần fix BUG-326, mở runtime 9 plugin/TASK-611, QA retest cùng TR canonical.

- **Sprint 21 — BUG-326 Resolved; QA TR 1.3; PM DoD 1.2 vẫn NOT PASS:** Developer hotfix service JWT/mTLS cho `/api/v1/internal/cross-plugin-writes`, bỏ fanout/header identity, 403 + audit DENY; 32/32 test PASS trên PostgreSQL/Redis/Kafka thật. Architect chốt ADR-S21-003 1.1, DES-API 1.2 (fanout luôn 403, 401 mã hiện hữu, audit wire key; §3.2 status API/§3.3 target applier/§3.4 event envelope TASK-621) và DES-ARCH 0.9/DES-DB 0.9. QA retest độc lập 30/30 core + 2/2 Kafka/OutboxDisabled PASS, cập nhật **một** TR-S21-001 1.3 (259 lượt test/202 unique; 9 AC Pass/7 Blocked/1 N/A; 13 ảnh), **BUG-326 Resolved — 0 Critical/High bug**, nhưng QA vẫn FAIL/Blocked vì 7 AC Blocked. `TASK-611`: mode API 5/5 + regression 29/29 PASS, runtime 9 plugin Blocked — environment prerequisite; `TASK-621`: Core command plane design, residual strict atomicity cần người dùng quyết định; PM tách `TASK-622` Core companion, `TASK-623` target applier, `TASK-624` UI PENDING backlog. PM `REV-S21-002` 1.3 **NOT PASS**: TASK-611/621 và runtime TASK-609/612 High-scope chưa Done, DES-API 1.2 chưa Design ready; Sprint 21 chưa đóng.

- **Sprint 13 — CLOSED 2026-12-15 (Plugin Quản lý Kho `plugins/inventory`)**: hoàn tất bước 05–09 từ `CONF-S13-001` 1.0 (23 AC); 4 ADR + DES DB/API/UI, 25 entity `@RegisterEntity`, 7 migration, `ADR-S13-004` (release không ghi ledger 0-qty). Code backend P0 + UI Web 10 route; QA `TR-S13-001` 2.1: **21 test / 0 fail** trên PostgreSQL/Redis thật, Dual-Mode desktop/mobile có ảnh nhúng, 44 dòng AC Pass 31 / Not Run 13 / 0 Fail / 0 Blocked, BUG-341…347 retest Pass, 0 Critical/High. PM `REV-S13-001` 1.0 CLOSED; nghiệm thu ghi nhận từ yêu cầu trực tiếp Chủ dự án 2026-12-15 (PM không tự ký); carry-over P1/C1–C3/Not Run có owner/đích; user/deployment/developer guide đồng bộ; PR #174 lên `develop` từ `feat/sprint-13-plugin-inventory`.

- **Sprint 13 — REOPENED 2026-12-15 (rework UI/i18n/QA theo yêu cầu Chủ dự án)**: người dùng đánh giá Sprint 13 chưa đạt (giao diện chưa đồng nhất với các sprint khác, tiếng Việt không có dấu, TR thiếu ảnh từng bước cho mọi luồng). PM chẩn đoán baseline: `vi.json` web 316/320 + backend resource 316/321 giá trị ASCII mất dấu; UI dùng control native thay `@shared/app-sharp-*`, shell trùng topbar/language switcher Core, `.inventory-embed` phình control, footer/sidebar raw `{count}`/`{total}`/`inventory.section.title`; `TR-S13-001` 2.1 chỉ 2 ảnh rỗng dữ liệu. PM cập nhật `READ-S13-001` 1.2 + tạo `BUG-348/349/350/351`, `REFACTOR-12`, `TASK-664`; giao Architect cập nhật `DES-UI-S13-001` 0.2, Developer rework UI/i18n, QA chạy lại toàn bộ luồng Dual-Mode có ảnh từng bước trên dữ liệu thật, cập nhật duy nhất `TR-S13-001` version mới. `REV-S13-001` 1.0 chỉ còn lịch sử; chờ `REV-S13-002` sau QA; scope/AC `CONF-S13-001` 1.0 không đổi; chưa commit/push.

- **Sprint 13 — REWORK PASS 2026-12-16 (Plugin Quản lý Kho)**: theo yêu cầu làm lại của Chủ dự án, UI inventory chuẩn hóa theo `@shared/*` (drawer/detail route-driven, bảng sticky/context menu, cột/filter/sort trên URL), tiếng Việt có dấu 334/334 key vi/en (web=backend, 0 ASCII-loss/emoji); sửa 9 defect QA (BUG-356..364) gồm pick/ghi sổ xuất kho, aging, q tồn kho, filter enum, audit PATCH SKU, sku_code kiểm kê. `TR-S13-001` **3.1** (một TR duy nhất): 12 luồng Dual-Mode, **196/196 bước Pass, 196 ảnh từng bước nhúng TR**, backend 25/0/0 trên PostgreSQL/Redis thật, API 0 fail; `REV-S13-002` 1.0 **PASS — 0 Critical/High**. Không commit/push tự ý; nghiệm thu Chủ dự án Pending.

- **Sprint 13 — REWORK 2 (2026-12-16): Chủ dự án ghi đè PASS, yêu cầu "giao diện hoàn toàn chưa đạt, test và làm lại cho kỹ"**: PM coi TR-S13-001 3.1 (196 ảnh)/REV-S13-002 1.0 là bằng chứng vô hiệu về trải nghiệm thực tế, giữ trong lịch sử để đối chiếu. Chẩn đoán browser thật HEAD f5bbe582 (Desktop 1440x1000/Mobile 390x844) tìm ra: bảng chỉ 218px trong viewport 1000px (trống ~478px), mobile header cuộn đi -206px, tab strip cắt 972/374, bảng 679px vượt khung, ô/badge gập dòng, safe-area 0px; nguyên nhân code là host app-inventory-data-view thiếu flex-1 min-h-0 và td thiếu whitespace-nowrap. PM mở BUG-365..372, REFACTOR-13, TASK-665/666; reserve REV-S13-003; DES-UI 0.5 (gồm §11.9 ngôn ngữ thị giác) được thiết kế trước code, DES-API 0.4 giữ nguyên. Scope/AC CONF-S13-001 1.0 giữ nguyên; chưa commit/push; gate mới chưa đạt.

- **Sprint 13 rework 2 — TR-S13-001 4.0 FAIL / REV-S13-003 NOT PASS (2026-12-16)**: sau chẩn đoán browser thật + đối chứng, DES-UI 0.5, Developer sửa/build (EXIT 0, i18n 338 key) và QA chạy lại 13 luồng trên PG/Redis thật: **198 bước/198 ảnh, Pass 183 / Fail 15**, backend 25/0/0, API 46/0. Giao diện cải thiện đo được (badge 1 dòng, th 12px, sticky thật, stat cards, footer dính) nhưng mobile row-menu/row-action, lưu đếm kiểm kê và một số tiêu chí đo FL-13 còn Fail; `TASK-666` High/Blocked (plugin vắng mặt trong `openerp_dev`). PM gate `REV-S13-003` 0.1 **NOT PASS**, không tự ký khách hàng, không commit/push; các item BUG-365..372/REFACTOR-13 ở In Review.

- **Sprint 13 — REWORK 3/4 PASS (2026-12-16)**: sau 4 vòng lặp (TR 4.0 Fail 15 → 4.1 Fail 20 → 4.2 Fail 34 do harness → 4.3 **Pass 198/198**), giao diện inventory đạt chuẩn người dùng: desktop breadcrumb/stat cards/sticky thật `scrollTop=220`, mobile viewport `390×844` (`innerWidth=scrollWidth=390` nhờ `contain:paint`), vùng cuộn `344→220px`, nút drawer bấm được, kiểm kê 37/37 dòng, badge/font/tab đúng. `TR-S13-001` **4.4 Pass**, 13 luồng/198 ảnh, backend 25/0/0, API 46/0; `REV-S13-004` 1.0 **PASS cho P0** (đã đính chính NO-GO wf_5c6e898a-960); BUG-365..376/REFACTOR-13/TASK-665 Done; BUG-377 Medium Deferred (C1); TASK-666 Blocked/environment ngoài P0. Không commit/push; nghiệm thu Chủ dự án Pending.

- **Sprint 22 — Modular Monolith cho SME (2026-12-17/18)**: theo chỉ thị người dùng *"loại bỏ dạng microservice và plugin hiện tại đi, chuyển về làm monolothic phù hợp cho doanh nghiệp vừa và nhỏ"*. Hoàn tất 00–08: RAW/ANL/BENCH/CONF, SOL/ADR-S22-001…005, DES-ARCH/DB/API/UI, **W-DOC** (AGENTS/rules/SYSTEM_BLUEPRINT 2.0/developer+deployment guides + user guide Sprint 22 16 ảnh), **W1–W10**: một backend Quarkus gồm Core + 10 module lib in-process (bỏ plugin-gateway/plugin runtime/gRPC/Kafka), một schema `public` + `tenant_id` + RLS fail-closed + V12.0.0–V12.12.0 + LegacySchemaMigrator, ModuleRegistry/tenant_modules/toggle API/public surface Bearer, outbox in-process + port SDK thay đọc chéo cũ, một web dist `/modules/<key>/` + module admin UI, hạ tầng SME 4 container + `scripts/sme/*`. Kiểm thử thật PostgreSQL+Redis: backend **298 PASS**/0 fail/4 skipped, plugin **195 PASS**, arch test **5/5**, fix round **25/25**; package + web build PASS; boot smoke DB sạch health UP + first-run 10/10 module. **QA TR-S22-001 canonical**: 1.0 **FAIL** (9 High + 5 Medium + 1 Low) → Developer fix 15 bug → retest **1.1 PASS** (flow 12 Pass/0 Fail/4 Blocked; TC 17 Pass/0 Fail/4 Blocked; AC-S22-01…06,08,09,10 Pass; **AC-S22-07 Blocked**; 15 bug `BUG-689…703` Verified/Done; còn `BUG-704` Medium, `BUG-705` Medium, `BUG-706` Low Open; 93 ảnh nhúng TR). **PM DoD `REV-S22-001` 1.0 NOT PASS — chưa đủ điều kiện đóng Sprint** (AC-07 Blocked + 4 TC Blocked + 2 Medium/1 Low mở + giả định A/Q & nghiệm thu người dùng Pending; điều kiện tại REV §6); 0 Critical/High mở. Baseline Sprint 13 giữ 97/107 hash, 9 file đổi có chủ đích, 1 test cũ bị xóa có ghi rõ; `check-docs` sprint 22 + mặc định 0 lỗi; không commit/push; HEAD `453e9017`.

- **Sprint 22 — Modular Monolith SME: fix vòng 2–3, QA TR-S22-001 1.3 PASS, PM DoD REV-S22-001 1.1 PASS (đủ điều kiện đóng Sprint; 2026-12-18)**: tiếp tục theo chỉ thị người dùng *"loại bỏ dạng microservice và plugin hiện tại đi, chuyển về làm monolothic phù hợp cho doanh nghiệp vừa và nhỏ"*. Fix vòng 2: `BUG-704` TypedStore lọc field nghiệp vụ (hết `$$_hibernate_*`; test 2/2, regression 27/27), `BUG-705` đồng bộ 13 key form vào 14 dictionary public + pipeline build (dist 5006 key), `BUG-706` stable ID topbar/drawer/workflow tabs/form rows; bổ sung `BUG-707` (compose thiếu `OPENERP_DEPLOYMENT_MODE`/`OPENERP_BOOTSTRAP_SECRET`, `%prod.openerp.frontend.url` bỏ qua env, healthcheck `start_period` ngắn) — QA retest 1.2 xác nhận Verified/Done. QA TR 1.2 FAIL khi chạy thật `npm run sme:up` trên môi trường sạch: phát hiện 5 High (`BUG-708` web image build fail 482 lỗi `@angular/core`; `BUG-709` DB sạch thiếu 5 role control-plane do thiếu mount `04-create-plugin-db-roles.sql`; `BUG-710` read datasource readiness 503; `BUG-711` storage dir doctpl/form không ghi được trong container; `BUG-713` platform tenant modules API 404 do JAX-RS shadowing) + Low `BUG-712` (workflow row duplicate id). Fix vòng 3: symlink root node_modules trong `Dockerfile.web` + `ensureRootNodeModules()`; mount `04-create-plugin-db-roles.sql`; read URL/user/password fallback về env primary; `DOCTPL_STORAGE_DIR`/`FORM_FILES_STORAGE_DIR` trên volume `openerp-storage` + tạo thư mục Dockerfile.backend; gộp route tenant-modules vào `PlatformTenantResource` + test `PlatformTenantModuleApiTest` 4/4, regression 25/25 trên DB sạch `openerp_test_s22_fix3`; workflow ids keyed UUID (còn residual `workflow-screen-icon-13` ×2 tab Luồng → `BUG-712` Low Reopened). **QA TR-S22-001 1.3 PASS**: `npm run sme:up` thật trên volume Postgres sạch **exit 0/218s, 4/4 container healthy, `sme:doctor` 13/13 PASS**, Flyway 79 → `v12.12.0` + 5 role, `/q/health/ready` 200 UP (read+default+Redis), first-run 16/16 → READY 10/10, smoke 7/7, backup→restore drift-free (155 bảng/818 dòng + negative `TARGET_NOT_EMPTY`), RAM limit 3,375 GiB ≤ 4 GB / RSS steady ~581,4 MiB, cold boot app 134,280s (advisory > 60s) / warm 9,874s; seed 42/42, API 61/61, browser 12/13 (fail residual BUG-712); F-05 Pass 25/25; F-13 permission-negative Pass 17/17 qua backend SAAS tạm cô lập; F-09 Blocked baseline BUG-186; QR valid Not Run browser; **AC-S22-01…10 10/10 Pass**, Flow 15 Pass/0 Fail/1 Blocked, TC 20 Pass/0 Fail/1 Blocked; **24 bug `BUG-689…713` Verified/Done**, còn `BUG-712` Low Reopened → Sprint 23/backlog; **0 Critical/High**; 146 ảnh nhúng TR canonical (54+39+21+32), 3 thư mục evidence, script `scripts/qa/s22-*.mjs`. **PM DoD `REV-S22-001` 1.1 PASS — đủ điều kiện đóng Sprint theo DoD gate (Ready for Closure)**: AC-S22-07 Pass; giả định `A-S22-01…10`/`Q-S22-01…13` và **Customer acceptance Pending** (PM không tự ký thay); **không commit/push/merge/tag/PR** (HEAD `453e9017`). PM cập nhật `READ-S22-001` 1.9, user guide Sprint 22 1.1 + README, 4 deployment guide với số liệu thật + hướng dẫn first-run/bootstrap secret, 20 item FEAT/TASK Done, sửa 3 anchor link có sẵn trong Sprint 13 user guide (`check-docs` sprint 22 + `docs/06_user_guides` + mặc định 0 lỗi; `docs` toàn bộ còn lỗi link evidence Sprint 6 tồn từ trước); baseline Sprint 13 85/107 hash giữ nguyên, 21 file đổi có chủ đích, 1 test cũ bị xóa; 4 container SME running healthy, volumes/backups giữ nguyên.

- **Sprint 13 — REWORK 4: PM gate `CONF-S13-004` Accepted (Owner-directed) & handoff Architect (2026-12-18)**: Chủ dự án trực tiếp 2026-12-18 yêu cầu làm lại Sprint 13 theo nghiệp vụ thực tế 4 vai + UI hoàn thiện/thân thiện. BA bàn giao 8 tài liệu 0.1 (`RAW-S13-002`, `BENCH-S13-002` — 12 sản phẩm/33 URL/20 bài học, `ANL-S13-002..005` 4 vai, `ANL-S13-006` 12 CJ/state machine/RACI/`GAP-R4-01..24`/`UXP-R4-01..20`, `CONF-S13-004` 24 AC = 20 P0 + 4 P1, truy vết 24/24); `TASK-761..764` Done — Verified tại PM gate `TASK-765`; **tạo handoff `00_HANDOFF-S13-REWORK4-ARCH.md` 0.1** (Issued → `sdlc-architect`, `TASK-766`) với write scope `SOL-S13-002`/`ADR-S13-005..007`/`DES-UI/API/DB/ARCH-S13-002/003`/`TRACE-S13-001` mới + `TASK-766/767`; chốt phạm vi 20 P0 + 4 P1, landing/task inbox theo permission (không hardcode role; `Q-R4-01/25` Pending không chặn), fallback `CONF-S13-004` §6.2, ưu tiên UX/UI 4 vai, không dịch vụ nặng/không đổi kiến trúc/không sửa shared; đối soát code F-01/F-02/policy Redis/UI gaps; `READ-S13-001` 1.7; `check-docs` 134 file/1189 link/829 item/116 ID/0 lỗi; khách hàng/reviewer độc lập Pending; không commit/push; gate DES `TASK-767` Pending.

- **Sprint 13 — REWORK 4: PM gate DES `TASK-767` Accepted (Owner-directed) — Ready for Dev (2026-12-18)**: Chủ dự án trực tiếp 2026-12-18. Architect bàn giao `SOL-S13-002` 0.2, `ADR-S13-005..007` 0.2, `DES-ARCH-S13-002` 0.2, `DES-API-S13-003` 0.3, `DES-DB-S13-003` 0.2 (không migration), `DES-UI-S13-002` 0.2, `TRACE-S13-001` 0.2 (24/24 AC: 20 P0 + 4 P1 khung/fallback); PM đối soát đạt, `TASK-766` Done — Verified. Phê chuẩn 12 quyết định (15 permission hiệu lực/`stock:write` legacy unenforced/F-02 giữ manage cho đọc; additive API N1–N8/§2.2/A1–A8; near-expiry/export CSV/audit; không migration; policy Redis + rủi ro backup; idempotency server-side; code/ResponseKey; transfer/bin frozen; stocktake; fallback shared/Core/catalog/IAM ngoài scope; test harness bổ sung; web scope bám DES-UI §10). Tạo handoff `00_HANDOFF-S13-REWORK4-DEV.md` 0.1 (Issued → `sdlc-developer`); `TASK-767` Done — Verified; `TASK-768` (backend) / `TASK-769` (web) To Do — Ready tuần tự (769 `blocked_by 768`); `TASK-770/771` To Do; `READ-S13-001` 1.8; `check-docs` `143 file/1455 link/829 item/124 ID/0 lỗi`; khách hàng/reviewer Pending; không commit/push; không reset DB/Redis/container.

- **Sprint 13 — REWORK 4: PM gate Dev `TASK-768/769` Accepted (Owner-directed) — Ready for QA & handoff QA (2026-12-18)**: Chủ dự án trực tiếp 2026-12-18. Dev bàn giao gói 1 backend [00_HANDOFF-S13-REWORK4-BE.md](../sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK4-BE.md) 0.1 + gói 2 web/UI [00_HANDOFF-S13-REWORK4-WEB.md](../sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK4-WEB.md) 0.1; PM đối soát độc lập log/scope/container/endpoint — backend plugin build BUILD SUCCESS, `inventory test` **35/0/0/0** trên PostgreSQL `openerp_test_s13_r4` + Redis thật, backend package BUILD SUCCESS, 4 Core test class liên quan 22/0/0/0, `openerp-backend` healthy/ready 200/overview no-token 401; i18n 4 file plugin **996 key/file parity** (0 emoji), `InventoryContractTest` 4/0/0/0, `inventory:ui:build`/`web:build` EXIT 0 (`modules/inventory/main.js` 890.4 kB), `openerp-web` healthy, `/i18n-inventory/*.json` serve 996 key, smoke Desktop 1440×1000 + Mobile 390×844 0 console error/overflow; static check sạch; 0 migration mới (`V12.12.0` giữ), 0 sửa `plugin.json`/`src/backend/**`/`src/frontend/shared/**`/module khác; 15 permission hiệu lực, 0 `@RequirePermission("inventory:stock:write")`; endpoint N1–N8 có; DTO response `record`. Chấp nhận quyết định local/giới hạn test kèm ghi chú QA (receipts.draft loại backorder; cân đối incoming_qty/xoá balance 0; thiếu rack 404 `INV_BIN_NOT_FOUND`; fallback branch/employee directory; Redis 503 chưa test; 413 test-profile cap 5; stocktake approve period-lock chưa test riêng; full backend suite không chạy/22 Core test liên quan; harness `X-Test-*`; backend container build lúc gói 1 trước i18n resource gói 2; strict i18n FAIL baseline ngoài scope; policy Redis rủi ro backup; fixture `.tmp/qa-s22-r3-creds.json`). **Gate: `TASK-768/769` In Review — PM review OK (Ready for QA)** (không Done/QA Pass); **tạo `00_HANDOFF-S13-REWORK4-QA.md` 0.1 Issued — Ready for `sdlc-qa`** (20 AC P0 + 4 P1 khung/Not Run; seed 4 vai V1–V4 + vai phủ định F-01; luồng end-to-end; một `TR-S13-001` canonical bản mới dự kiến 5.0 giữ lịch sử 1.0–4.7, ảnh nhúng TR; bug `BUG-731..750` reserved chưa dùng; script/log `.tmp/s13-qa-rework4-*` không commit); `TASK-770` **To Do — Ready for QA**, `TASK-771` chờ QA; `READ-S13-001` **1.9** (§10.9); `check-docs` `146 file/1530 link/829 item/124 ID/0 lỗi` (EXIT 0); khách hàng/reviewer độc lập Pending; không commit/push; không reset DB/Redis/container; chưa có QA Rework 4/PASS/Closed.

- **Sprint 13 — REWORK 4: QA `TR-S13-001` 5.0 Fail; PM gate QA Not Accepted — Fail; FIX1 0.1 Issued (Owner-directed) (2026-12-18)**: Chủ dự án trực tiếp 2026-12-18 (Owner-directed); nghiệm thu khách hàng/reviewer độc lập **Pending** (PM không tự ký thay). QA `TASK-770` chạy full-flow 4 vai trên baseline `develop` `4b4bdda6` + working tree Rework 4 chưa commit: backend 35/0/0/0 (PostgreSQL `openerp_test_s13_r4` + Redis thật), setup 77/77 + matrix 265/265, static 13/13, 24 flow/177 bước (165 Pass / 11 Fail / 1 Not Run / 0 Blocked), 220 ảnh (156 desktop 1440×1000 + 64 mobile 390×844) nhúng đủ `TR-S13-001` 5.0 §12; P0 10 Pass / 10 Fail; P1 4 Not Run khung; phát hiện **13 defect `BUG-731..743` (7 High `731..737`, 5 Medium `738..742`, 1 Low `743` — Open)** → QA verdict **Fail**, không sign-off. PM gate QA **Not Accepted — Fail**; lập [00_HANDOFF-S13-REWORK4-FIX1.md](../sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK4-FIX1.md) 0.1 **Issued — Ready for `sdlc-developer`** (BE `TASK-768` sửa `BUG-733`, `BUG-734` phần BE, `BUG-736` trước → `TASK-769` web sửa 11 bug còn lại, parity i18n 4 file, rebuild bundle/container app nếu cần, smoke) rồi QA retest `TASK-770` toàn bộ 13 bug + regression 20 AC P0, cập nhật **cùng một `TR-S13-001` canonical lên 6.0** (evidence mới `retest1/`, giữ lịch sử 1.0–5.0), bug mới dùng dải còn trống `BUG-744..750` (7 số). `TASK-761..767` Done — Verified; `TASK-768/769` In Review — fix round 1 (Owner-directed); `TASK-770` In Review — QA Lượt 4 verdict Fail; `TASK-771` To Do — chờ QA retest; `FEAT-85` Open; `REV-S13-005` chưa lập; `UG-S13-INV-001` 1.2 / `TEMPLATE.md` 1.2 giữ nguyên. `READ-S13-001` **2.0** (§10.10) + đối soát trạng thái item; `check-docs` `160 file/1991 link/842 item/137 ID/0 lỗi`; 4 container lúc tiếp nhận phiên đã Exited, PM `docker start` lại (không tạo lại/reset volume/DB) → healthy, backend ready 200; evidence 228 file = 220 PNG + 8 dữ liệu, lưu ý QA đối chiếu số ảnh admin (JSON ghi 82 vs thực tế 111 PNG) và câu "204+16" khi cập nhật 6.0; không commit/push; không reset DB/Redis/container.

- **Sprint 13 — REWORK 4: QA retest FIX1 `TR-S13-001` 6.0 Fail; PM gate QA Not Accepted — Fail; FIX2 0.1 Issued (Owner-directed) (2026-12-18/19)**: tiếp nối yêu cầu Chủ dự án 2026-12-18 (Owner-directed); nghiệm thu khách hàng/reviewer độc lập **Pending** (PM không tự ký thay). FIX1 (`HANDOFF-S13-REWORK4-FIX1` 0.1): Dev bàn giao `-FIX1-BE` 0.1 (`TASK-768`: `BUG-733`, `BUG-734` phần BE, `BUG-736`; test PG/Redis thật **39/0/0/0**; chỉ rebuild `openerp-backend`) + `-FIX1-WEB` 0.1 (`TASK-769`: 11 bug web; build EXIT 0, i18n 6 file 996 parity, contract 4/0, browser Dev 224/224 + smoke 14/14; chỉ rebuild `openerp-web`), PM kiểm chứng độc lập và chấp nhận (PM review OK). QA retest `TASK-770` cập nhật **cùng một `TR-S13-001` canonical lên 6.0** (giữ lịch sử 1.0–5.0, thêm §13 + 215 PNG mới nhúng đủ trong `08_testing/evidence/rework4-2026-12-18/retest1/` 221 file; đối soát evidence 5.0: admin JSON 82 là chỉ đếm `step.screenshot` chính, thực tế 111 PNG; tổng 220 PNG), `TP-S13-001` 4.1: **13/13 bug `BUG-731..743` Verified — Done**; **2 defect mới `BUG-744` High** (Aging trùng `#id` dòng khi nhiều kho cùng SKU/lô/bucket/số lượng — `inventory-data-view.component.ts` `compositeRowKeys`/`rowFingerprint`; AC-19/20/24) + **`BUG-745` Medium** (drawer tạo kho Save rỗng không focus trường lỗi đầu `inventory-warehouse-drawer-input-code`; AC-18) Open; 27 flow/155 bước = 152 Pass/2 Fail/1 Not Run; AC P0 **16 Pass / 4 Fail** (`18,19,20,24`), P1 4 Not Run khung; backend 39/0/0/0; static 15/15; 0 app console.error/overflow/touch<40/secret; `check-docs` + scope sạch → **verdict Fail** (còn High mở). PM gate QA retest FIX1 **Not Accepted — Fail (Owner-directed)** → mở fix round 2 web-only [00_HANDOFF-S13-REWORK4-FIX2.md](../sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK4-FIX2.md) 0.1 **Issued — Ready for `sdlc-developer` (`TASK-769`, `BUG-744` + `BUG-745`)** → QA retest `TASK-770` cập nhật `TR-S13-001` lên **7.0** (evidence `retest2/`, bug mới `BUG-746..760`). `TASK-768` In Review (BE FIX1); `TASK-769` In Review — fix round 2; `TASK-770` In Review — TR 6.0 Fail, chờ FIX2; `TASK-771` To Do; `FEAT-85` Open; `BUG-731..743` Verified — Done; `BUG-744/745` Open; `REV-S13-005` chưa lập; không commit/push; không reset DB/Redis/volume/container.

- **Sprint 13 — REWORK 4: QA retest FIX2 `TR-S13-001` 7.0 Pass; PM gate DoD `REV-S13-005` 1.0 PASS phạm vi P0 (Owner-directed); đóng `FEAT-85`/`TASK-761..771`; `UG-S13-INV-001` 2.0 (2026-12-19)**: tiếp nối yêu cầu trực tiếp Chủ dự án 2026-12-18 (Owner-directed); nghiệm thu khách hàng/reviewer độc lập **Pending** (PM không tự ký thay). FIX2 web-only (`HANDOFF-S13-REWORK4-FIX2` 0.1; Dev handoff `-FIX2-WEB` 0.1: 12 file web sửa `BUG-744` High Aging trùng `#id` dòng — `compositeRowKeys` unique tuyệt đối giữ canonical ID — + `BUG-745` Medium focus trường lỗi đầu warehouse drawer — `focusFirstInventoryField` + rà nhanh 9 form; build EXIT 0, main.js 924,650 B md5 `6c3802a4…` local==served, contract 4/0, i18n 6 file 996 parity, chỉ rebuild `openerp-web` `5db707c7…`, browser Dev 132/132, static sạch) → PM kiểm chứng độc lập **PM review OK**, tạo work order `-FIX2-QA` 0.1. QA retest FIX2 cập nhật **cùng một `TR-S13-001` canonical 6.0 → 7.0** (giữ lịch sử 1.0–6.0 + §1–§14; thêm §15; lịch sử §16; `TP-S13-001` 4.2): **`BUG-744` 8/8 + `BUG-745` 8/8 Pass → Verified — Done**; kiểm nhanh 13 bug FIX1 52/52 bước giữ Verified — Done; **20/20 AC P0 Pass**, P1 4 Not Run khung; 29 flow/171 bước (170 Pass/1 Not Run); evidence mới `retest2/` **250 file = 243 PNG** + 7 dữ liệu (228 file cũ + 221 file `retest1/` intact); backend **39/0/0/0** PG/Redis thật; static **18/18**; 0 defect mới (`BUG-746..760` chưa dùng); 0 app console.error/overflow/touch<40/raw key/UUID/ISO/emoji/secret → **QA verdict Pass** (không sign-off thay PM/khách hàng); PM gate QA **Accepted — Pass (Owner-directed)**. Rà soát BA bước 6: 4 tài liệu luồng 4 vai + benchmark (`BENCH-S13-002` 12 sản phẩm/33 URL/20 bài học; `ANL-S13-002..006`) đầy đủ, nhất quán, không cần sửa. `TASK-771`: `UG-S13-INV-001` **2.0** (10 luồng V1–V4 + NEG, 81 ảnh chú thích đỏ `assets/sprint_13_inventory/r4/` từ `retest2/`, 11 ảnh mobile, §4A before/after, §5 giới hạn, checklist 20/20; giữ ảnh cũ `v2/`), `TEMPLATE.md` **1.3** (checklist 23 mục), developer guide **0.3** (mục 7 Rework 4), deployment guide **0.4** (mục 7 Rework 4; không migration, 4 container, policy Redis note), [REV-S13-005](../sprints/sprint_13_plugin_inventory/09_review/05_REV-S13-005_inventory_rework4_gate.md) 1.0 **PASS DoD phạm vi P0 Rework 4 (Owner-directed; khách hàng/reviewer Pending)**; đóng `FEAT-85` **Done — Verified — phạm vi P0 Rework 4**, `TASK-761..771` **Done — Verified**; `BUG-731..745` **Verified — Done (15/15)**; `BUG-746..760` Reserved; `REV-S13-005` 1.0; reading guide **2.4** §10.14; `check-docs` 0 lỗi (`169 file / 2833 link / 844 item / 140 ID`); baseline `develop` HEAD `4b4bdda6` + working tree Rework 4 + FIX1 + FIX2 + guide/review **chưa commit** — không commit/push; không reset DB/Redis/volume/container. Pending/backlog: nghiệm thu khách hàng/reviewer độc lập; P1 `AC-S13-004-15,21,22,23` Not Run khung; cải thiện UX/API vòng sau (Aging API thêm trường kho, `period_month` date-only, `unlock_approver_name` P1/TASK-685, disable Xuất CSV khi range sai); dependency ngoài scope giữ nguyên (`TASK-666`, `BUG-377`, `FEAT-76`).

- **Sprint 13 — REWORK 4: `TR-S13-001` 7.1 phụ lục tài khoản manual test QA local (Owner-directed) + commit/PR theo chỉ thị Chủ dự án (2026-12-19)**: Chủ dự án trực tiếp yêu cầu *"commit và tạo PR đi nhé. để cả thông tin tài khoản test vào TR để mình manual test"* — **Owner-directed**; ghi nhận **ngoại lệ có chủ đích** cho phép đưa 6 tài khoản QA local vào TR (repo `min3rd/open-erp` **public** — chỉ local QA, không dùng production, nên đổi/xoá sau manual test; không ghi JWT/refresh token/hash/mật khẩu DB). `sdlc-qa` thực hiện TR 7.0 → **7.1** (thêm §17 Phụ lục tài khoản test manual QA local: `qa-admin@example.com` TENANT_ADMIN + V1 `qa4-v1@example.com` 7 inventory+6 core + V2 `qa4-v2@example.com` 10 + V3 `qa4-v3@example.com` 11 + V4 `qa4-v4@example.com` 8 + NEG `qa4-neg@example.com` 1 legacy `inventory:stock:write`, đầy đủ roleId/userId/permissions lấy từ `.tmp/s13-qa-rework4-state.json`/`.tmp/qa-s22-r3-creds.json`, bảng fixture kho/SKU/branch, hướng dẫn `http://localhost:8080/login` + User Guide 2.0; xác minh đăng nhập thật 6/6 HTTP 200 `AUTH_LOGIN_SUCCESS`; ghi chú secret-scan "0 secret ngoài block QA credentials Owner-directed §17"; thêm dòng lịch sử 7.1; giữ nguyên verdict Pass/evidence/số liệu §15 và lịch sử 1.0–7.0). Cập nhật nhất quán `READ-S13-001` **2.5** (§10.15), `REV-S13-005` addendum §8 (kết luận **PASS phạm vi P0 Rework 4 (Owner-directed)** không đổi; khách hàng/reviewer Pending), `work_log`. Theo chỉ thị, tạo nhánh `feat/sprint-13-rework4-inventory` từ `develop` `4b4bdda6`, commit toàn bộ thay đổi Rework 4 + FIX1/FIX2 + docs/evidence/guide/ảnh (message tiếng Anh kết thúc `Co-Authored-By: Claude Code <noreply@anthropic.com>`), push `origin` và tạo PR tới `develop` qua GitHub REST API (không in token; không commit lên `develop`, không force push, không merge/đóng PR, không reset DB/container). `check-docs` 0 lỗi sau cập nhật.

- **Sprint 13 — FOLLOW-UP 2 (2026-12-21, Owner-directed): menu layout 768–1023px, footer viewport thấp, map Leaflet trực tiếp (Esri/Photon, bỏ OSM), zero-reload drawer/tab, context menu `...`, scroll toàn màn module; QA TR 8.3→8.5 + 179 ảnh mới; `BUG-781..787` Verified — Done; `BUG-788` Medium backlog; `REV-S13-008` PASS phạm vi follow-up 2:** 6 gói sửa frontend/backend (`BUG-782..787`) theo phản hồi trực tiếp Chủ dự án; QA retest thật Dual-Mode trên bundle cuối (`index.html` `ba0f7cc0…`, `inventory/main.js` `e402d8f6…`, `workflow/main.js` `05a8d322…`, `form/main.js` `f6166014…`), `TR-S13-001` 8.5 §24/§22.9 với 179 PNG `followup2-2026-12-21/` (157 ảnh 8.4 + 22 ảnh f08; cross-dir md5 0); matrix 28 màn × 5 viewport 139 Pass/0 Fail/1 N/A; 7/7 bug Verified — Done, 0 Critical/High mở; cập nhật `ADR-S13-008` 0.2, `CONF-S13-005` 0.2, guides 3.2/0.6/0.6, rule scroll reachability (`ui_ux_standards.md` §7.3 + `agent_qa.md` §2.6), reading guide 3.4 + §13, `TASK-787/788`, `REV-S13-008`; `check-docs` 0 lỗi; commit/push/PR #176 theo chỉ thị Chủ dự án (chi tiết `REV-S13-008` §6).

- **Sprint 13 — FOLLOW-UP 2 delivery (2026-12-21, Owner-directed):** ghi nhận commit `8e23f4185b345c1ed960521b77e00ae8ffaefaf2` (250 file, +3501/-204, trailer `Co-Authored-By: Claude Code <noreply@anthropic.com>`), push `feat/sprint-13-rework4-inventory` `a68f7244..8e23f418` EXIT 0, PATCH PR #176 qua GitHub REST API HTTP 200 (title `feat(sprint-13): Rework 5 + follow-up 2 (7 bug Verified) — layout/footer, map Esri+Photon, zero reload, full scroll; TR 8.5`, body mới 6731 ký tự kết thúc `🤖 Generated with [Claude Code](https://claude.com/claude-code)`, state open, base develop, head sha `8e23f418…`), `REV-S13-008` 1.0 → **1.1**, reading guide 3.4 → **3.5**, `check-docs` 0 lỗi; không force-push; khách hàng/reviewer độc lập Pending, `BUG-788` Medium backlog.
