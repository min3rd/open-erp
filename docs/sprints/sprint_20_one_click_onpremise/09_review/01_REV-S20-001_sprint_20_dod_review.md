# REV-S20-001 — Review và quyết định đóng Sprint 20 (One-click On-Premise)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / trạng thái / phiên bản | REV-S20-001 / Sprint 20 / **CLOSED — LOCAL ACCEPTANCE SCOPE (D4); PR #170 MERGED (ac04433e); CUSTOMER ACCEPTED** / **1.6** |
| Cập nhật / owner / reviewer | 2026-12-09 / `sdlc-pm` / PR #170 merged by `min3rd`; QA retest D4 `TR-S20-001` 1.3 |
| Input / đọc trước / đọc tiếp | `CONF-S20-001` 1.2 §4.3; `TP-S20-001` 1.2; `TR-S20-001` 1.2; `ADR/DES` 1.1; items `FEAT-65…70`, `TASK-576…595`, `BUG-311…323` / [TR-S20-001](../08_testing/02_TR-S20-001_sprint_20_qa.md) / backlog production hardening tại mục 3 |

## 1. Mục tiêu và kết quả

Sprint 20 bàn giao gói on-premise một lệnh cho một công ty, plugin in-process trong một backend runner, `SINGLE_COMPANY`, backup/restore/doctor và tài liệu vận hành, đồng thời giữ SaaS multi-tenant.

Kết quả sau D3 + QA retest 1.2: **đạt phạm vi nghiệm thu local** theo điều chỉnh của người dùng phiên chính ngày 2026-12-08 (`CONF-S20-001` 1.2 §4.3). QA canonical `TR-S20-001` **1.2 PASS — local acceptance scope**, **LAS-01…LAS-08 đều Pass**, **0 Critical/High/Medium/Low mở**, 5 bug `BUG-316/320/321/322/323` **Done (QA)**. Một lệnh cài chạy thật trên Windows 10 + Docker Desktop hiện tại, exit 0 trong **454 giây**, web `http://localhost:8080` 200, 4/4 container healthy, first-run 1 tenant `BUSINESS` + 1 `TENANT_ADMIN`, login admin 200, 9/9 plugin ACTIVE, chặn tenant thứ hai 403 + audit trước/sau first-run, backup/restore/doctor/compose smoke Pass; rerun idempotent 16 giây, secret không đổi. Backend test **7/7** trên PostgreSQL 16.16 + Redis 7.2 thật, không H2.

**Không tuyên bố production Pass.** Các AC phụ thuộc VM Linux 8 vCPU/16 GiB, HTTPS/domain/cert thật, air-gap, upgrade/rollback N-1→N, restore máy sạch, SaaS 2-tenant/9-plugin container, browser Desktop/Mobile và full backend suite vẫn **Not Run** theo `CONF-S20-001` 1.2 §4.3; đây là **backlog production hardening**, không phải blocker của phạm vi local đã chốt.

**Đóng Sprint:** người dùng phiên chính đã xác nhận ngày 2026-12-08 (nguyên văn qua điều phối: *"ok commit và push rồi tạo pull request trên github đi nhé"*), chấp thuận phạm vi nghiệm thu local D3 sau khi xem QA/PM report. **Sprint 20 CLOSED — local acceptance scope**; các mục production `Not Run` chuyển backlog hardening, không mở lại Sprint và không phải Critical/High.

**REOPENED — 2026-12-08 (hậu kiểm sau nghiệm thu):** người dùng test giao diện sau cài local và báo **"vào các plugin đều báo lỗi plugin không khả dụng"**. PM/QA xác minh: asset plugin runtime trả **414 Request-URI Too Large** vì `plugin_token` JWT dài 4.307 ký tự làm URI 4.381 ký tự, vượt mặc định 4.096 của Vert.x `max-initial-line-length`; `application.properties` chưa set giới hạn này. Backend inventory/health/API vẫn 200 nên QA 1.2 đã Pass oan phần UI (chỉ test API, chưa browser navigation). Mở **BUG-324 (High)**; Sprint 20 **REOPENED**, PR #170 giữ mở, chỉ đóng lại khi BUG-324 `Done (QA)` và 0 Critical/High.

**D4 FIXED — 2026-12-08:** Developer thêm `quarkus.http.limits.max-initial-line-length=16384` (Core + bundle), nginx `client_header_buffer_size 16k`/`large_client_header_buffers 4 16k`, `log_format` dùng `$uri` + bỏ Referer, `proxy_max_temp_file_size 0`; rebuild backend/web image, redeploy local. QA retest độc lập `TR-S20-001` **1.3**: cài sạch lại bằng một lệnh exit 0/**73 s**, rerun **5 s**, 4/4 container healthy, 1 BUSINESS + 1 TENANT_ADMIN, login 200, 9/9 plugin ACTIVE; **browser Chromium thật mở 9/9 plugin**, asset `main.js` **200** (không còn 414), 9/9 màn hình render, **0 `PLUGIN_HOST_UNAVAILABLE`, 0 console.error**, mobile 390×844 overflow 0; log web/backend **0 `plugin_token=`/`eyJ`**; backend 7/7 test PostgreSQL/Redis thật; 11 ảnh nhúng TR §7.3. **BUG-324 Done (QA)**; **0 Critical/High/Medium/Low mở**. Sprint 20 **CLOSED lại — local acceptance scope (D4)**; PR #170 cập nhật, không merge/không đóng.

**MERGED — 2026-12-09:** người dùng xác nhận đã merge và yêu cầu đóng Sprint tại đây. GitHub xác minh **PR #170** `state=closed`, `merged=true`, `merged_at=2026-12-09T00:19:59Z`, `merged_by=min3rd`, merge commit **`ac04433ee482bff325b9cabc386cbd485f5bbae9`**; head `0a5924fd`. `origin/develop` chứa `001dc489` (D3), `b2a2e8cb` (closure docs), `ac04433e` (D4); remote branch `feature/sprint-20-one-click-onprem` đã xoá. **Sprint 20 CLOSED hoàn toàn — local acceptance scope (D4)**; không còn việc mở, không merge thêm. Các mục production `Not Run` vẫn là backlog hardening độc lập, không mở lại Sprint.

## 2. DoD có bằng chứng

| Điều kiện | Số/kết quả thực tế | Bằng chứng/baseline | Đánh giá |
| :--- | :--- | :--- | :--- |
| Critical chưa Done | **0 mở** — `BUG-311`/`BUG-314` Done từ 1.1; không bug Critical mới | `TR-S20-001` 1.2 §1, §5 | **Đạt** |
| High chưa Done (kể cả task con) | **0 mở** — `BUG-324` (High) **Done (QA)** sau D4: asset 9/9 200, browser 9/9 render, 0 console.error; các bug High cũ `BUG-316/320/321` Done (QA) | `TR-S20-001` 1.3; BUG-324; QA retest 2026-12-08 | **Đạt** |
| Medium/Low | **0 mở** — `BUG-322` Medium, `BUG-323` Low **Done (QA)**; `BUG-322` ghi giới hạn ca âm disk/clock chưa mô phỏng | `TR-S20-001` 1.2 §5 | **Đạt** |
| Một lệnh cài local | `node scripts/onprem/install.mjs --local --email=admin@example.com --company="Open ERP"` → D4 cài sạch **exit 0, 73 s**; rerun **5 s**, `SECRETS_UNCHANGED=YES` (D3: 454 s/16 s, giữ lịch sử) | `logs/s20qa4/install-local.log`, `install-rerun.log` | **Đạt (LAS-01/03)** |
| Topology/health | 4/4 container healthy (`openerp-onprem-{postgres,redis,backend,web}`); backend health 200 (DB/Redis/gRPC UP); web 200; quan sát ~30 phút, `RestartCount=0`; 0 dịch vụ nặng/plugin container | `docker-ps.txt`, `health-ready.json`, `stability.txt` | **Đạt (LAS-02)** |
| First-run/single-company | 1 `BUSINESS` ACTIVE + 1 `TENANT_ADMIN`; login 200; business/personal 403 + audit trước/sau first-run; setup/context 200; support mode Pass | `sql-*.txt`, `login.json`, `register-*.json`, `prefirst-audit.txt`, `support-*.json` | **Đạt (LAS-03/04)** |
| Plugin in-process | Inventory 9/9, ledger 9 ACTIVE, 9 schema có 3–22 bảng; ad-hoc uninstall/install `in-app-notification` 200/ACTIVE; **browser 9/9 plugin render**, asset `main.js` 200, 0 `PLUGIN_HOST_UNAVAILABLE`, 0 console.error | `inventory.json`, `sql-plugin-*.txt`, `browser-retest.json`, TR §7.3 | **Đạt (LAS-05/D4)** |
| Preflight | Local không chặn nhầm dev 5432/6379; thiếu email/port bận/DNS sai exit 10 đúng mã; clock thật +0,894 s; code `DISK_LOW`/`CLOCK_SKEW` có thật; ca âm disk/clock **Not Run** | `preflight-*.log`, `clock-w32tm.txt`, `preflight-code-checks.txt` | **Đạt có giới hạn (LAS-06)** |
| Ops smoke | Backup `.enc` 132.464 B, verify `files=3 app=1.0.0 flyway=10.3.4`; tamper fail trước ghi đè; restore DB tách đúng 1/1/10.3.4; doctor 41.957 B che secret; compose 4 service + TLS 5 service exit 0 | `backup*.log`, `sql-restore-counts.txt`, `doctor.json`, `compose-*.txt` | **Đạt (LAS-07)** |
| Backend tests PostgreSQL/Redis thật | **7/7 Pass** (0 fail/error/skip): `AccountTenantIsolationApiTest` 4, `PluginMigrationExecutorTest` 2, `OnpremOptionalPluginInstallTest` 1; không H2 | `logs/s20qa4/backend-test-*.log` | **Đạt** |
| Một TR canonical, version hiện hành, ảnh luồng nhúng đủ | Đúng **một** `TR-S20-001` **1.3**, giữ lịch sử 1.0/1.1/1.2; **11 ảnh browser/mobile nhúng TR §7.3**; không ảnh giả | `08_testing/02_TR-S20-001_sprint_20_qa.md` | **Đạt** |
| AC coverage, guides, docs/link | AC local: 8 Pass/4 Not Run (03/08/10/11); deployment guide + operator runbook + user guide first-run + developer guide; `check-docs` exit 0 (57 file/261 link/620 item); i18n/error-code OK | `TR-S20-001` 1.3 §2, §7; `check-docs-final.log` | **Đạt local** |
| Residual production hardening có owner/đích | VM Linux 8 vCPU/16 GiB & 25 phiên, HTTPS thật, air-gap, upgrade/rollback, clean-VM restore, SaaS 9-plugin/2-tenant, full backend suite, Linux file mode/rotate, UI touch target/F5 sâu — xem mục 3 | `TR-S20-001` 1.3 §8; `CONF-S20-001` 1.2 §4.3 | **Đạt** (không chặn local) |

**Kết luận DoD:** **MET — local acceptance scope (D4)**; `BUG-324` High đã **Done (QA)**, browser 9/9 plugin Pass, 0 Critical/High/Medium/Low mở. Sprint 20 **CLOSED lại — local acceptance scope (D4)**; Customer acceptance trước đó cho phạm vi local vẫn giữ, PR #170 được cập nhật nhưng **không merge/không đóng**. Các mục production `Not Run` vẫn là backlog hardening, không mở lại Sprint.

## 3. Backlog production hardening (giữ nguyên ID/không tái sử dụng)

| Hạng mục | Lý do | Owner/đích | Trạng thái |
| :--- | :--- | :--- | :--- |
| `TASK-560` (S19) dashboard/staging restore | Carry-over Sprint 19, ngoài phạm vi local D3 | `sdlc-developer` / Sprint 20 follow-up hoặc sprint hardening | Backlog |
| VM Linux sạch 8 vCPU/16 GiB/160 GB, cài ≤15 phút, đo idle ≤4 GiB/peak ≤10 GiB/25 phiên | Không có VM theo chỉ thị người dùng 2026-12-08 | QA + vận hành / production hardening | Not Run |
| HTTPS/domain/cert/renew thật, redirect, cookie, TLS ≥1.2 | Chỉ yêu cầu docs + `--profile tls config` trong D3 | Vận hành / production hardening | Not Run |
| Air-gapped install ≤20 phút | Cơ chế bundle đã verify; không có máy air-gap | QA / production hardening | Not Run |
| Upgrade N-1→N, rollback, RTO ≤30 phút, clean-VM restore | Không có bundle N-1/VM; user không yêu cầu D3 | `sdlc-developer` + QA / production hardening | Not Run |
| SaaS 2-tenant/9-plugin container regression | Stack SaaS không chạy trong phiên local | QA / regression sprint | Not Run |
| Browser Desktop 1280px+/Mobile 390×844, F5/Back/Forward, 0 console.error, ảnh nghiệm thu, stable ID runtime | Không có browser automation/VM | QA / UI hardening | Not Run |
| Full backend suite (toàn bộ test) | D3 chạy targeted 7/7; full suite chưa chạy | QA / hardening | Not Run |
| Linux file mode 0600/owner root, rotate rehearsal; ca âm `DISK_LOW`/`CLOCK_SKEW` | Host Windows không mô phỏng được | QA + vận hành / production hardening | Not Run |

Không mục Critical/High nào bị `Deferred`. Backlog trên là phần **ngoài phạm vi bằng chứng local** đã được người dùng chốt, không phải lỗi bị che giấu.

## 4. Quyết định và xác nhận

| Quyết định | Trạng thái | Người/ngày/nguồn |
| :--- | :--- | :--- |
| Scope approval | Approved 1.1; **điều chỉnh nghiệm thu local 1.2** | Người dùng phiên chính, 2026-12-07/2026-12-08; `CONF-S20-001` 1.2 §4.3 (nguồn tin nhắn trực tiếp) |
| Design ready | Ready for implementation (conditional) | PM, 2026-12-07; ADR/DES 1.1; B-02/B-06 vẫn ghi nhận |
| QA sign-off | **PASS — local acceptance scope (D3)** | `sdlc-qa`, 2026-12-08; `TR-S20-001` 1.2; LAS 8/8 Pass; 0 Critical/High |
| PM DoD | **MET — local acceptance scope (D3)** | PM, 2026-12-08; `TR-S20-001` 1.2; 0 Critical/High/Medium/Low mở |
| Customer acceptance | **Approved — local acceptance scope (D3); giữ lịch sử** | Người dùng phiên chính, 2026-12-08 (nguyên văn qua điều phối: "ok commit và push rồi tạo pull request trên github đi nhé"), sau khi xem `TR-S20-001` 1.2 và `REV-S20-001` 1.2; PM ghi nhận, không tự ký |
| Sprint closure | **CLOSED — local acceptance scope (D4)** | PM, 2026-12-08; QA `TR-S20-001` 1.3 Pass; `BUG-324` Done; 0 Critical/High |
| PR #170 | **MERGED** — merge commit `ac04433e`, merged by `min3rd`, 2026-12-09T00:19:59Z | GitHub PR #170; `origin/develop`; remote feature branch deleted |
| Việc mở còn lại | **Không** — Sprint 20 đóng hoàn toàn; production hardening là backlog riêng | PM, 2026-12-09 |

> **Nguồn điều chỉnh:** người dùng phiên chính yêu cầu ngày 2026-12-08 hoàn thiện Sprint 20 với kết quả "1-click install ra port chạy local", không test VM/HTTPS/ngoài; hướng dẫn reverse proxy qua docs. Đây là điều chỉnh **phạm vi bằng chứng**, không phải QA tự Pass và không thay thế nghiệm thu khách hàng.

## 5. Điểm tốt, vấn đề và hành động

**Điểm tốt có bằng chứng:** một lệnh cài local hoàn chỉnh (preflight → secret → render → image → start → health → first-run → plugin → summary) chạy 454 giây, rerun 16 giây; first-run tự động 1 BUSINESS + 1 TENANT_ADMIN và login được; single-company chặn tenant thứ hai 403 + audit cả trước first-run (actor SYSTEM); 9/9 plugin in-process ACTIVE với schema/migration thật; sửa gốc `PluginMigrationExecutor` (connection owner riêng, RESET ROLE, transaction riêng) và seed catalog bundle trước first-run; preflight local Windows không chặn nhầm dev infra; backup/restore/doctor/compose config Pass; docs reverse proxy/TLS/domain + operator runbook đầy đủ, ghi rõ HTTPS chưa test; 7/7 backend test trên PostgreSQL/Redis thật.

**Vấn đề/giới hạn đã ghi rõ:** (1) web image dùng lại D3 do `npm ci` treo >15 phút, frontend không đổi; (2) ca âm `DISK_LOW`/`CLOCK_SKEW` chưa mô phỏng được; (3) lần test backend đầu bị port 8081/9001 do tiến trình Maven khác, đã rerun với PG/Redis và port riêng — giữ log, không tính lỗi sản phẩm; (4) các mục VM/HTTPS/air-gap/upgrade/SaaS/browser/ảnh vẫn `Not Run` theo phạm vi local.

**Hành động tiếp theo:** **không còn việc mở cho Sprint 20.** PR #170 đã merge (`ac04433e`), `origin/develop` chứa toàn bộ D3/D4 + closure docs, remote feature branch đã xoá, Sprint 20 **CLOSED hoàn toàn — local acceptance scope (D4)**. Các mục production `Not Run` (VM Linux, HTTPS thật, air-gap, upgrade/rollback, clean-VM restore, SaaS container, full backend suite, UI touch target/F5 sâu) là backlog hardening độc lập; không mở lại Sprint, không merge thêm.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | Đối soát DoD sau `TR-S20-001` 1.0: QA FAIL, 0/12 AC Pass, 2 Critical + 6 High + 1 Medium mở; không đóng Sprint | PM |
| 1.1 | 2026-12-08 | Sau D2 + QA retest `TR-S20-001` **1.1**: 8/9 bug cũ Done (0 Critical mở), còn 3 High (`BUG-316` In Review, `BUG-320`, `BUG-321`), `BUG-322` Medium, `BUG-323` Low; AC 0 Pass/4 Fail/6 Blocked/2 Not Run; DoD vẫn **NOT MET**, Sprint **chưa đóng** | PM |
| 1.2 | 2026-12-08 | Sau D3 + QA retest `TR-S20-001` **1.2**: **PASS — local acceptance scope**; LAS-01…LAS-08 Pass; 0 Critical/High/Medium/Low mở; `BUG-316/320/321/322/323` Done (QA); một lệnh cài local 454 s, rerun idempotent, 9/9 plugin ACTIVE, 7/7 backend test PG/Redis thật; PM DoD **MET local**, **Ready for Owner Acceptance**; VM/HTTPS/air-gap/upgrade/SaaS/browser chuyển backlog production hardening; customer acceptance Pending | PM |
| 1.3 | 2026-12-08 | **Đóng Sprint 20 — local acceptance scope.** Customer acceptance **Approved** theo xác nhận người dùng phiên chính 2026-12-08 (nguyên văn qua điều phối: "ok commit và push rồi tạo pull request trên github đi nhé"); Sprint closure **CLOSED**; DoD MET local; các mục production `Not Run` giữ nguyên là backlog hardening, không phải Critical/High, không mở lại Sprint. Commit docs đóng sprint + push nhánh + PR theo yêu cầu | PM |
| 1.4 | 2026-12-08 | **REOPENED — High `BUG-324`.** Người dùng test UI sau cài local báo mọi plugin `PLUGIN_HOST_UNAVAILABLE`; PM/QA tái hiện asset runtime **414** do `plugin_token` JWT 4.307 ký tự > `max-initial-line-length` 4.096. QA 1.2 Pass oan phần UI vì chỉ test API; Sprint 20 **REOPENED**, PR #170 giữ mở; giao Developer D4 + QA retest `TR-S20-001` 1.3 (browser 9/9 plugin, 0 console.error). Chỉ đóng lại khi BUG-324 Done + 0 Critical/High | PM, từ báo cáo người dùng + tái hiện thực tế |
| 1.5 | 2026-12-08 | **CLOSED lại — local acceptance scope (D4); `BUG-324` Done (QA).** Developer thêm `max-initial-line-length=16384`, nginx buffer 16k, log redaction `$uri`, rebuild/redeploy. QA `TR-S20-001` 1.3: cài sạch 73 s, rerun 5 s, 4/4 healthy, first-run/login 1/1, 9/9 plugin ACTIVE; browser 9/9 plugin render, asset 200, 0 `PLUGIN_HOST_UNAVAILABLE`/console.error, mobile overflow 0; log 0 token; backend 7/7 PG/Redis thật; 11 ảnh nhúng. 0 Critical/High/Medium/Low; PR #170 cập nhật, không merge | QA `TR-S20-001` 1.3; Developer D4; PM gate |
| 1.6 | 2026-12-09 | **PR #170 MERGED — Sprint 20 CLOSED hoàn toàn.** Người dùng xác nhận đã merge và yêu cầu đóng Sprint tại đây; GitHub xác minh `merged=true`, `merged_by=min3rd`, `merged_at=2026-12-09T00:19:59Z`, merge commit `ac04433e`; head `0a5924fd`; `origin/develop` chứa `001dc489`/`b2a2e8cb`/`ac04433e`; remote feature branch đã xoá. Không còn việc mở; production hardening là backlog riêng | PM; nguồn người dùng qua điều phối + GitHub API |
