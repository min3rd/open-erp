# REV-S14-003 — Biên Bản PM Gate DoD (Bước 09) Sprint 14 — Module `crm` (Module Thứ 11 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `REV-S14-003` / PM Gate DoD (Step 09 — QA/DoD Gate; **không phải** Sprint Closed/Owner acceptance) / Sprint 14 — `sprint_14_plugin_crm` |
| Trạng thái / phiên bản / ngày | **CHƯA ĐỦ ĐIỀU KIỆN ĐÓNG — BLOCKED (Owner acceptance "Chưa nghiệm thu" lần 2 2026-12-23; independent reviewer xác nhận lại Pending; TR 1.5/1.6 + evidence r5 + tài liệu reconciliation chưa commit/PR merge; 3 bộ guides chưa đồng bộ TR 1.6); QA sign-off `TR-S14-001` 1.6 PASS phạm vi Sprint 14 (0 Critical/High mở; `BUG-815`/`BUG-832` Medium Open-Deferred)** / `1.7` / `2026-12-28` |
| Owner / reviewer | `sdlc-pm` (kiểm gate theo quy trình) / `sdlc-qa` (TR-S14-001 1.2) / Chủ dự án — **Owner: "Chưa nghiệm thu" lần 2 (AskUserQuestion phiên chính 2026-12-23, sau khi đã xem tóm tắt `TR-S14-001` 1.2 + User Guide 1.1)**; independent reviewer **Pending** (PM không ký thay) |
| Đầu vào chính | [READ-S14-001](../00_READING_GUIDE.md) 3.7 · [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0 (34 AC) · [TP-S14-001](../08_testing/01_TP-S14-001_crm_module_test_plan.md) 1.0 · [TR-S14-001](../08_testing/01_TR-S14-001_crm_module_acceptance.md) **1.2** (Pass) · [FEAT-88](../07_items/FEAT-88_crm_module_11_inprocess.md) 1.14 · `TASK-804..816` · `BUG-810..825` · [REV-S14-002](./02_REV-S14-002_design_gate.md) 1.0 · 3 bộ docs CRM |
| Baseline | Nhánh `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb6ab0f1c474667f99cd3f981122a8c735` + working tree (Phase 1/2A/2B/2C + QA + `TASK-814`/`TASK-815`/`TASK-816` + cập nhật tài liệu PM) → đã commit `9acd2a79`/`193da3b5`/`d0c92c61`/`53f2edb0`/`6997d64f` và **merge PR #180 vào `develop` tại `aa3b08fb8af183334b4947ef2f748e22bf4b019b`** (2026-12-23); follow-up status docs trên nhánh `docs/sprint-14-post-merge-status`; stack local 4 container `openerp-postgres-primary`/`openerp-redis`/`openerp-backend`/`openerp-web`; QA rebuild image backend `d5e1542ae1a9`, web `8b7d34223576`, giữ nguyên PostgreSQL/Redis/volume |
| Đầu ra / liên kết | Trạng thái item `TASK-804..816`, `BUG-810..825`, `FEAT-88`; [Reading Guide](../00_READING_GUIDE.md) 3.7; User Guide `UG-S14-CRM-001` 1.1; Deployment Guide `DEP-CRM-001` 1.1; Developer Guide `DEV-CRM-001` 1.1; `docs/project_management/{task_board,work_log,changelog}.md` |

---

## 1. Mục Tiêu & Phạm Vi Gate

Kiểm tra điều kiện **Gate DoD chất lượng (QA)** của Sprint 14 sau khi QA Retest vòng 2 hoàn tất `TR-S14-001` **1.2 — Pass**, trước khi đề nghị Chủ dự án quyết định closure:

1. Đúng **một** TR canonical trong `08_testing/`, verdict Pass, 34/34 AC Pass, 0 Critical/High mở.
2. Mỗi AC truy vết được tới thiết kế, item, test/TR; ảnh nghiệm thu mới 100% nhúng trong TR.
3. Bug `BUG-810..825`: 15 Verified; `BUG-815` (Medium) Open-Deferred có owner/đích backlog/lý do.
4. 3 bộ tài liệu (User/Deployment/Developer Guide) đồng bộ với QA Pass; `check-docs.mjs` 0 lỗi; link ảnh tồn tại.
5. Item/trạng thái/severity/lịch sử nhất quán; baseline và việc tiếp theo ghi rõ; không commit/push.

**Không thuộc phạm vi gate này:** Owner acceptance, PR merge, independent reviewer (cả ba **Pending** — PM không ký thay); closure Sprint; triển khai production.

---

## 2. Kết Quả Kiểm Tra Gate (Checklist)

| # | Tiêu chí Gate DoD | Kết quả | Bằng chứng / ghi chú |
| :---: | :--- | :---: | :--- |
| 1 | Đúng một TR canonical trong `08_testing/` | **ĐẠT** | `08_testing/` chỉ có `01_TP-S14-001` + `01_TR-S14-001` (1 file TR duy nhất) + `evidence/`; TR cập nhật tại chỗ 1.0 → 1.1 → **1.2**, giữ lịch sử §10 |
| 2 | Verdict QA Pass, 34/34 AC Pass, 0 Fail/Blocked/Not Run | **ĐẠT** | TR 1.2 §1/§2: 34/34 AC Pass; `AC-18`, `AC-23` chuyển Fail → Pass; 10/10 flow Pass; 0 Blocked |
| 3 | 0 Critical/High mở | **ĐẠT** | TR §2: Critical 0, High 0, Medium 1 (`BUG-815` Open-Deferred), Low 0 |
| 4 | Bug `BUG-810..825` có trạng thái/severity/owner rõ | **ĐẠT** | 16 file `BUG-*`: **15 Verified** (11 bug cũ `BUG-810..814`/`BUG-816..821` + 4 bug mới `BUG-822..825`); `BUG-815` Medium **Open — Deferred** (Sprint 15 backlog + Architect, workaround `bin_mode=NONE`, owner `sdlc-developer`, không chặn QA Pass) |
| 5 | Mỗi AC truy vết thiết kế ↔ item ↔ test/TR | **ĐẠT** | TR §2 bảng 34 AC (test class/số test/flow/evidence); `TRACE-S14-001` 1.1; `TASK-804..816`; `BUG-*` link AC |
| 6 | Ảnh nghiệm thu mới 100%, nhúng trong TR, không trùng ảnh cũ | **ĐẠT** | `evidence/qa-2026-12-23-r2/`: **83 ảnh**, 83/83 md5 duy nhất; cross-dir md5 overlap **0** với 4963 ảnh docs khác; 83 ảnh tham chiếu/nhúng trong TR; 35 ảnh tiêu biểu copy sang `docs/06_user_guides/assets/sprint_14_crm/` (35/35 md5 duy nhất) |
| 7 | Test backend trên PostgreSQL 16 + Redis 7 thật, không H2/mock | **ĐẠT** | TR §5/§9: **143/143 Pass** (CRM 22 class/78 test + inventory 5 + doctpl 9 + form 5 + workflow 8 + notification 5 + boundary/registry 12 + foundation 4 + `UnifiedSchemaRlsTest` 11 + Core event 6) trên DB/Redis QA riêng `openerp_test_s14_qa3_*` + Redis `/3`,`/4`,`/5`,`/10`; 0 Fail/Error/Skipped |
| 8 | Static cache / served==local / build-token | **ĐẠT** | TR §6: **58/58 Pass** — served == image dist md5 `index.html` `da61048471c7987d2db93934045b845e` + 11/11 `main.js` + 11 styles + CRM i18n; token `c7c511cb9cb9192e`; 1 `Cache-Control`; `no-cache`/`immutable` đúng; 404 module không SPA; fresh/warm/persistent/old-cache đạt |
| 9 | PDF tiếng Việt + signed URL + 410 expired | **ĐẠT** | TR §7: 4 loại chứng từ glyph dấu **11/11**, DejaVuSans Type0; signed URL 200/401/403/404/**410 expired** Pass |
| 10 | Dual-Mode E2E Desktop/Mobile/compact, 0 `console.error` | **ĐẠT** | TR §8: 6 viewport matrix **169/169** (overflow 0, touch ≥40, footer trong viewport); flows 84/84; routes 38/38; API 136/136; ID scan 22 màn/9076 ID (0 trùng/raw key); module toggle 8/8; smoke 13 màn cũ |
| 11 | Item có file riêng, trạng thái/severity hiện hành, dependency rõ | **ĐẠT** | `TASK-804..816` cập nhật **QA verified — TR-S14-001 1.2 Pass**; `TASK-813` **QA Pass — PM Gate DoD PASS; closure Pending**; `FEAT-88` 1.14 **QA Pass — PM Gate DoD PASS; closure Pending**; lịch sử bổ sung, không ghi đè |
| 12 | 3 bộ tài liệu đồng bộ QA Pass | **ĐẠT** | `docs/06_user_guides/sprint_14_crm_user_guide.md` **1.1** (35 ảnh thật, bỏ toàn bộ placeholder); `docs/07_deployment_guides/crm_deployment_guide.md` **1.1**; `docs/08_developer_guides/crm_developer_guide.md` **1.1**; đồng bộ TR 1.2, BUG-815, Not Run, B3/B4/B5, `source_module` đã đóng |
| 13 | `check-docs.mjs` 0 lỗi; link ảnh tồn tại | **ĐẠT** | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_14_plugin_crm docs/project_management docs/06_user_guides docs/07_deployment_guides docs/08_developer_guides` → EXIT 0: 97 file, 2116 link, 952 item, 50 doc ID, **0 lỗi** |
| 14 | Không còn item stale/severity rỗng; baseline/lịch sử rõ | **ĐẠT** | Working tree đã commit/push/merge PR #180 (`aa3b08fb`) + PR #181 (`6cbe1b16`); `origin/develop` = `6cbe1b16`, local `develop` đồng bộ, `git status` sạch; `git diff --check` EXIT 0; không có item Done/Closed khống; `TASK-802` PR #178 docs-only `2c987253` |
| 15 | Điều kiện Gate DES `C-01..C-06` (`REV-S14-002` 1.0) | **ĐẠT (giữ nguyên)** | C-01..C-06 vẫn hiệu lực; **Phase 4 design sync 05–06 (2026-12-23)**: `ADR-S14-002`/`DES-API`/`DES-UI`/`DES-ARCH`/`DES-DB`/`TRACE` **1.2** đồng bộ thực tế + TR 1.2 (không tạo approval mới): additive `downloadUrl`/`templateCode`/`POST /settings/duplicate-rules` (B4), deviation CSV-only, contract assumptions, route `DEV-S14-ROUTE-01`, B3/B5 semantics, `BUG-815`, `source_module` `doctpl.*` đã đóng; các mục B3/B4/B5, route deviation, XLSX deviation/backlog, `BUG-815` vẫn ghi rõ owner/đích **Pending quyết định Owner/Architect** (không còn thiếu trong thiết kế) |
| 16 | Owner acceptance | **PENDING — Chủ dự án: "Chưa nghiệm thu" lần 2 (2026-12-23)** | Lần 1: muốn xem `TR-S14-001` 1.2 + User Guide 1.1 trước; lần 2 (sau khi đã xem tóm tắt TR 1.2 + UG 1.1): vẫn **"Chưa nghiệm thu"** (AskUserQuestion phiên chính 2026-12-23). **Không ghi Owner acceptance, không đóng Sprint/Closed**; PM không ký thay |
| 17 | PR merge / trạng thái merge | **ĐẠT — đã merge (2026-12-23)** | Theo chỉ thị Owner "Commit + push + merge PR": PR #178 docs-only merged `2c987253` (2026-12-22); **PR #180 merged `aa3b08fb8af183334b4947ef2f748e22bf4b019b`** (head `6997d64f`, base `2c987253`, 714 files); **PR #181 merged `6cbe1b16552f309b29295bb32e69258bda39a0b6`** (head `b7220f2b`, base `aa3b08fb`); **PR #182 merged `f5f8eeb50ff84afef9a9fd2e8ef8b6660bc959bf`** (head `5fda1970`, base `6cbe1b16`); `origin/develop` = `f5f8eeb5`; không force-push; không bỏ qua bảo vệ nhánh |
| 18 | Independent reviewer | **FAIL — `REV-S14-004` 1.0 (2026-12-23)** | Independent reviewer là agent `general-purpose` mới, không tham gia Sprint 14, không phải Owner/khách hàng: **FAIL** — 0 Critical, **1 High `IR-01`** (`CrmAuditQueryService` không áp data scope cho 6 endpoint audit/export; `BUG-826`), **1 Medium `IR-02`** (workflow role users không tới CFO/AR/CRM_ADMIN/BRANCH_MANAGER; `BUG-827`), 4 Low (`IR-03` docs đã sửa; `IR-04`/`IR-05`/`IR-06` backlog). PM dispatch `sdlc-developer` fix → QA retest `TR-S14-001` 1.3 → independent reviewer xác nhận lại. Không thay thế Owner acceptance |

---

## 3. Lệnh Kiểm Chứng PM Đã Chạy

| Kiểm chứng | Lệnh / cách kiểm | Kết quả |
| :--- | :--- | :--- |
| Link/anchor/ID tài liệu | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_14_plugin_crm docs/project_management docs/06_user_guides docs/07_deployment_guides docs/08_developer_guides` | EXIT 0 — 97 file, 2116 link, 952 item, 50 doc ID, 0 lỗi |
| Ảnh QA mới | `ls evidence/qa-2026-12-23-r2/*.png` + `md5sum` | 83 ảnh, 83 md5 duy nhất; cross-dir overlap 0 (đối chiếu 4963 ảnh docs khác) |
| Ảnh nhúng TR | `grep -o 'evidence/qa-2026-12-23-r2/[^)]*' TR-S14-001` | 83/83 ảnh được tham chiếu trong TR (169 refs gồm bảng phụ lục) |
| Ảnh User Guide | `ls docs/06_user_guides/assets/sprint_14_crm/*.png` + `md5sum` | 35 ảnh, 0 trùng md5; link ảnh trong guide hợp lệ (check-docs EXIT 0) |
| Một TR canonical | `ls docs/sprints/sprint_14_plugin_crm/08_testing/` | Chỉ 1 file `TR-S14-001` + `TP-S14-001` + `evidence/` |
| Bug | `grep -l Verified 07_items/BUG-8*.md` | 15/16 Verified; `BUG-815` Open-Deferred |
| Trạng thái item | Kiểm header `Severity / trạng thái` + lịch sử `TASK-804..816`, `FEAT-88` | Nhất quán QA verified/QA Pass; lịch sử bổ sung 2026-12-23 |
| Whitespace | `git diff --check` | EXIT 0 (chỉ cảnh báo LF/CRLF của Git trên Windows) |

---

## 4. Deviation, Not Run & Mục Còn Mở (Không Chặn QA Pass)

- **`BUG-815` (Medium) Open — Deferred:** kho `bin_mode=SIMPLE` không trừ bin khi reserve; workaround `bin_mode=NONE`; owner `sdlc-developer`; đích Sprint 15 backlog + Architect; không chặn QA Pass.
- **Route deviation `DEV-S14-ROUTE-01`:** Core `legacyModuleRedirectGuard` rewrite `/apps/crm*` → `/settings/apps/crm*`; Settings tại `/settings/apps/crm/settings` (alias `/apps/crm/settings`); owner Architect/Core guard (backlog); QA kiểm AC-31 Pass.
- **Export CSV-only:** `XLSX` → 400 `CRM_INVALID_ENUM` (DES-API §5.13 ghi `XLSX/CSV` → deviation/backlog Architect/BA); QA test CSV Pass, XLSX `Not Run/Deviation`.
- **B3/B4/B5 Pending Owner/Architect:** (B3) form `SYSTEM` tier chưa có global cross-tenant row; (B4) `POST /api/v1/crm/settings/duplicate-rules` additive ngoài DES-API §5.14; (B5) Core `ModuleAccessFilter`/`tenant_modules` thật + RLS seeder global role. **Đã đóng:** Core `source_module` `doctpl.*` → `document-template` (`TASK-816`, `BUG-824` Verified).
- **Not Run (TR 1.2):** XLSX export (PM CSV-only); DOCX/HTML & VietQR visual; deep browser regression 10 module cũ (chỉ smoke 13 màn); cross-tenant UI browser; real Ionic device; real SMTP (mail mock). **Blocked:** 0.
- **Deviation ảnh/guide:** ảnh QA thực tế không có khung đỏ chú thích (không vẽ thêm để giữ bằng chứng); User Guide 3 bước dùng ảnh trạng thái gần nhất QA chụp được (ghi rõ caption: 3.5.2, 3.6.3, 3.7.1); AC-32 còn quan sát snake_case cột/UUID cell (ghi nhận, không chặn Pass).
- **Contract notes:** `GET /price-lists` chưa có `q`; `/reports/receivables-aging` bỏ qua `aging_bucket`; `note` chỉ có ở submit/accept/convert quotation; `UpdateLeadRequest` không đổi `status`; bundle CRM warning `900 kB` (error `1.5 MB` đạt).

---

## 5. Kết Luận Gate

**PM Gate DoD (QA) — PASS ngày 2026-12-23:** Sprint 14 đạt đầy đủ điều kiện chất lượng QA để trình Chủ dự án quyết định closure:

- `TR-S14-001` **1.2 Pass** — 34/34 AC, 0 Critical/High mở, 10/10 luồng, 143/143 backend, 58/58 static, PDF 11/11, 83 ảnh mới 100% unique nhúng TR.
- 15/16 bug Verified; `BUG-815` Medium Open-Deferred có owner/đích backlog; 3 bộ tài liệu đồng bộ; `check-docs.mjs` 0 lỗi; item/severity/lịch sử nhất quán.
- **Sprint 14 CHƯA Closed** và `FEAT-88` chưa Done: **Owner: "Chưa nghiệm thu" lần 2 (AskUserQuestion phiên chính 2026-12-23, sau khi đã xem tóm tắt `TR-S14-001` 1.2 + User Guide 1.1)**; independent reviewer **Pending**. PM không ký thay Chủ dự án/reviewer.
- **Git theo chỉ thị rõ ràng của Chủ dự án 2026-12-23 (AskUserQuestion phiên chính): "Commit + push + merge PR":** PM đã commit `9acd2a79` (code/migrations/UI/tests), `193da3b5` (sprint pack/QA evidence/TR), `d0c92c61` (guides), `53f2edb0` (Owner decision/git directive) + merge `6997d64f` (sync develop PR #178/#179 docs) trên nhánh `docs/sprint-14-crm-monolith-rework`; push nhánh và tạo **PR #180** (`https://github.com/min3rd/open-erp/pull/180`). **PR #180 đã merge vào `develop` ngày 2026-12-23 (merge commit `aa3b08fb8af183334b4947ef2f748e22bf4b019b`)** — `develop` HEAD `aa3b08fb`; PR #178 trước đó đã merge docs-only 2026-12-22 tại `2c987253`. Trạng thái merge được ghi trong commit tài liệu trạng thái trên nhánh follow-up `docs/sprint-14-post-merge-status` (base `develop`).

- **Phase 4 — đồng bộ thiết kế 05–06 với triển khai thực tế (2026-12-23, không cần Owner):** `sdlc-architect` cập nhật `ADR-S14-002`, `DES-API-S14-001`, `DES-UI-S14-001`, `DES-ARCH-S14-001`, `DES-DB-S14-001`, `TRACE-S14-001` lên **1.2** (giữ lịch sử 1.0/1.1, giữ Gate DES `REV-S14-002` 1.0, không tạo approval mới, không sửa code): additive `DocumentOutputApi.downloadUrl`/`templateCode`/`POST /api/v1/crm/settings/duplicate-rules` (B4), deviation CSV-only (§5.13), contract assumptions (`price-lists` không `q`, `receivables-aging` bỏ `aging_bucket`, `UpdateLeadRequest` không `status`, `note` chỉ submit/accept/convert quotation), route `DEV-S14-ROUTE-01` (DES-UI §2.4), B3/B5 semantics, `BUG-815` bin-aware reservation, `source_module` `doctpl.*` → `document-template`; TRACE vẫn **34 AC/32 US/24 BR/13 EC, 0 mồ côi**; `check-docs.mjs` EXIT 0 (97 file/2163 link/0 lỗi). Các mục B3/B4/B5/route/XLSX vẫn **Pending Owner/Architect** (đã có mô tả thiết kế + owner/đích).

- **Phase 5 — Independent Review (`REV-S14-004` 1.0, 2026-12-23, baseline `b9c00a03`):** Independent review `REV-S14-004` 1.0 (agent `general-purpose` mới, không tham gia Sprint 14; baseline `b9c00a03`): **FAIL** — 0 Critical, **1 High (`IR-01`)**, **1 Medium (`IR-02`)**, 4 Low (`IR-03`–`IR-06`); đã tạo `BUG-826` (High, IR-01 audit API thiếu data scope) + `BUG-827` (Medium, IR-02 workflow role users) và dispatch `sdlc-developer` fix; `IR-03` (docs guide) đã sửa bởi PM (guide 1.2); `IR-04`/`IR-05`/`IR-06` Low ghi owner/đích backlog. Owner acceptance vẫn **"Chưa nghiệm thu" lần 2**; independent reviewer chưa PASS; Sprint 14 chưa Closed. File: [`04_REV-S14-004_independent_review.md`](./04_REV-S14-004_independent_review.md).

**Việc Chủ dự án cần làm để đóng Sprint:**
1. **Xem `TR-S14-001` 1.2 + User Guide 1.1** (`docs/sprints/sprint_14_plugin_crm/08_testing/01_TR-S14-001_crm_module_acceptance.md`, `docs/06_user_guides/sprint_14_crm_user_guide.md`) rồi **xác nhận nghiệm thu (Owner acceptance)** — hiện ghi "Chưa nghiệm thu".
2. **PR merge / trạng thái merge:** PR #178 đã merge docs-only (`2c987253`); **PR #180 đã merge vào `develop` tại merge commit `aa3b08fb8af183334b4947ef2f748e22bf4b019b` (2026-12-23)**; **PR #181 (post-merge status docs) đã merge tại `6cbe1b16552f309b29295bb32e69258bda39a0b6`** — `origin/develop` = `6cbe1b16`; **PR #182 (Phase 4 design sync) đã merge tại `f5f8eeb5`** — `origin/develop` = `f5f8eeb5`.
3. **Independent reviewer:** đã thực hiện `REV-S14-004` 1.0 — **FAIL** (1 High `IR-01`/1 Medium `IR-02`/4 Low); đang fix `BUG-826`/`BUG-827` + QA retest + independent reviewer xác nhận lại trước khi closure.
4. Các mục Pending: B3/B4/B5 (Owner/Architect), route deviation `DEV-S14-ROUTE-01` (Architect/Core guard), XLSX export deviation/backlog (Architect/BA), `BUG-815` bin-aware reservation (Sprint 15 backlog + Architect).

## 5.1. Tái thẩm định điều kiện đóng Sprint — 2026-12-28 (KHÔNG ĐỦ ĐIỀU KIỆN ĐÓNG)

> **Yêu cầu:** người dùng "đóng sprint 14". PM rà soát lại toàn bộ Sprint-Pack trên nhánh `fix/sprint-14-r4-830-831` (HEAD `82a09249`; `origin/develop` `71fb4c78` = PR #190 merged), working tree có `TR-S14-001` modified (1.5 → 1.6), `BUG-832` untracked và `evidence/qa-2026-12-23-r5/` untracked. **Kết luận: KHÔNG ghi `Closed`; `FEAT-88` không `Done`; không commit/push/merge (chưa có chỉ thị).**

| # | Điều kiện đóng Sprint (core_sdlc §4 / agent_pm §2 / điều 36–44) | Kết quả | Bằng chứng / ghi chú |
| :---: | :--- | :---: | :--- |
| 1 | Không còn item `Critical`/`High` mở (kể cả Deferred/Blocked) | **ĐẠT** | `TR-S14-001` 1.6 §1/§5: 0 Critical/High mở; `BUG-810`–`BUG-831` (trừ `BUG-815`) Verified; chỉ còn `BUG-815` + `BUG-832` Medium **Open — Deferred** có owner/đích/workaround |
| 2 | Một TR canonical duy nhất, version/lịch sử đầy đủ, verdict QA hiện hành, ảnh nhúng đủ/mới/không trùng | **ĐẠT phần QA — PENDING commit/merge** | `08_testing/` chỉ 1 TR `TR-S14-001` (1.0→1.6, giữ lịch sử Fail/Blocked cũ); QA sign-off 1.6 **PASS** (2026-12-28) sau PM decision `BUG-832`; r5 evidence 37 ảnh, 37/37 md5 duy nhất, 37/37 được tham chiếu, cross-dir md5 overlap **0**; nhưng TR 1.6 + evidence r5 **chưa commit/push/PR merge** |
| 3 | AC cam kết QA Pass: backend PostgreSQL/Redis thật, Dual-Mode Desktop/Mobile, static cache/served==local | **ĐẠT** | TR 1.6: AC 34/34 Pass; r5 API 123/123 trên PostgreSQL 16 + Redis 7 thật; static/served==local 67/67 (image web `a11a8a7c188c`, backend `552c856d2e11`, token `c7c511cb9cb9192e`); browser 117/117 + cache 5/5; backend CRM suite lịch sử r4 89/89 (Java không đổi) |
| 4 | Medium/Low còn lại có lý do, owner, đích backlog cụ thể | **ĐẠT** | `BUG-815` Medium Open-Deferred (Sprint 15 backlog + Architect; workaround `bin_mode=NONE`; owner `sdlc-developer`); `BUG-832` Medium Open-Deferred (PM decision 2026-12-28: Sprint 15 backlog + Architect; workaround reload; owner `sdlc-developer`) |
| 5 | Quét toàn bộ item: severity + trạng thái hiện hành, không stale/`****`, FEAT dẫn task con | **ĐẠT một phần — hoàn tất reconciliation 2026-12-28** | PM reconciled `TASK-802` (Done docs-only, PR #178 merged), `TASK-804..812` (QA verified 1.2–1.6), `TASK-817` (1.3/1.4), `TASK-818` (1.4), `TASK-819` (1.5), `FEAT-88` (bảng task/defect/§3); QA cập nhật `BUG-830`/`BUG-831` Verified; `FEAT-88` vẫn **chưa Done** (closure Pending) |
| 6 | 3 bộ tài liệu User/Deployment/Developer đồng bộ TR hiện hành; Test Plan cập nhật theo TR | **CHƯA ĐẠT một phần** | `TP-S14-001` **1.1** đã được QA cập nhật theo `TR-S14-001` 1.6 (2026-12-28); **còn lại:** `UG-S14-CRM-001` 1.1, `DEP-CRM-001` 1.2, `DEV-CRM-001` 1.2 vẫn mô tả `TR-S14-001` 1.2, chưa cập nhật TR 1.6/`BUG-830..832` |
| 7 | `check-docs.mjs` 0 lỗi; link/asset hợp lệ | **ĐẠT (kiểm lại sau cập nhật 2026-12-28)** | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_14_plugin_crm docs/project_management docs/06_user_guides docs/07_deployment_guides docs/08_developer_guides` → EXIT 0, 0 lỗi (xem lệnh PM chạy cuối phiên) |
| 8 | **Owner/customer acceptance** (nguồn/ngày/nguyên văn; PM không ký thay) | **PENDING — BLOCKER** | Lần cuối Chủ dự án trả lời AskUserQuestion phiên chính 2026-12-23: **"Chưa nghiệm thu" lần 2**; không có xác nhận mới đến 2026-12-28. Không ghi acceptance, không đóng Sprint |
| 9 | **Independent reviewer** xác nhận lại/PASS (không phải PM/QA tự thay) | **PENDING — BLOCKER** | `REV-S14-004` 1.0 (2026-12-23, baseline `b9c00a03`) **FAIL** — `IR-01` High/`BUG-826` (Verified TR 1.3), `IR-02` Medium/`BUG-827` (Verified TR 1.4), `IR-03` Low đã sửa, `IR-04`/`IR-05`/`IR-06` Low backlog; reviewer độc lập mới chưa review lại IR-01/IR-02 trên TR 1.6 |
| 10 | **PR merge/trạng thái merge**, remote==local, working tree sạch | **PENDING — BLOCKER** | PR #190 đã merge `fix BUG-830/831/TASK-819` vào `origin/develop` `71fb4c78` (local HEAD `82a09249` tree trùng); **nhưng** `TR-S14-001` 1.5→1.6, `evidence/qa-2026-12-23-r5/` (37 ảnh), `BUG-832`, các item/reading guide/review/work log/changelog/task board cập nhật 2026-12-28 đang ở working tree **chưa commit/chưa push/chưa PR/merge**; `develop` local `84e51fb7` behind `origin/develop` 2; không tự commit/merge theo điều 27 |
| 11 | Deviations/Not Run not masquerading as Pass | **ĐẠT** | TR 1.6 §8 giữ nguyên `DEV-S14-ROUTE-01`, CSV-only/XLSX Not Run, DOCX/HTML & VietQR visual Not Run, Ionic thật/SMTP thật Not Run, B3/B4/B5 Pending Owner/Architect; `BUG-832` tách riêng không Pass khống |

**Việc còn lại để có thể đóng Sprint 14 (theo thứ tự):**
1. **Owner acceptance:** Chủ dự án xem `TR-S14-001` 1.6 + User Guide (và xác nhận phạm vi deviations/Not Run) rồi ghi nhận nghiệm thu (nguồn/ngày/nguyên văn) — nếu còn "Chưa nghiệm thu" thì Sprint tiếp tục mở.
2. **Chỉ thị Git:** người dùng/Owner cho phép commit + push + PR/merge cho working tree hiện tại (`TR-S14-001` 1.6, evidence r5, `BUG-832`, item reconciliation, reading guide/review/work_log/changelog/task_board) — PM không tự commit.
3. **Independent reviewer:** giao reviewer độc lập mới (không tham gia Sprint 14) review lại `IR-01`/`IR-02` + TR 1.6 → PASS độc lập hoặc finding mới.
4. **Đồng bộ tài liệu:** QA cập nhật `TP-S14-001` theo TR 1.6; cập nhật 3 bộ guide CRM (UG/DEP/DEV) với TR 1.6 + `BUG-830`/`831`/`832`; sau đó PM chạy lại `check-docs.mjs` và ghi Gate DoD cập nhật.
5. **Backlog Sprint 15:** đưa `BUG-815` (bin-aware reservation) và `BUG-832` (receivables aging race idempotency) vào Sprint 15 backlog + Architect, owner `sdlc-developer`; giữ liên kết Sprint 14.

**Ghi chú kiểm chứng PM 2026-12-28:** `git status` ghi nhận working tree bẩn (nhiều file docs modified + `BUG-832`/evidence r5 untracked); md5 evidence r5 37/37 duy nhất + 0 overlap với ảnh docs khác; QA sign-off 1.6 PASS theo `TR-S14-001` §1/§9 (QA owner `sdlc-qa`); PM **không** ghi Closed/Done thay Owner/reviewer.

---

## 6. Lịch Sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-23 | `sdlc-pm` | Lập biên bản PM Gate DoD sau `TR-S14-001` 1.2 Pass; 18 mục checklist; PASS QA — chờ closure | **PASS QA — CHỜ CLOSURE (Owner acceptance/PR merge/independent reviewer Pending)** |
| 1.1 | 2026-12-23 | `sdlc-pm` | Ghi nhận Chủ dự án trả lời AskUserQuestion phiên chính 2026-12-23: **Owner acceptance "Chưa nghiệm thu" — muốn xem `TR-S14-001` 1.2 + User Guide 1.1 trước**; chỉ thị git **"Commit + push + merge PR"**; ghi commit `9acd2a79`/`193da3b5`/`d0c92c61` + trạng thái PR #178 đã merge docs-only (`2c987253`); giữ closure Pending | **PASS QA — CHỜ CLOSURE (Owner: chưa nghiệm thu — chờ xem TR/UG; independent reviewer Pending; PR implementation mới chờ merge)** |

| 1.2 | 2026-12-23 | `sdlc-pm` | Ghi nhận **PR #180 đã merge vào `develop`** (merge commit `aa3b08fb8af183334b4947ef2f748e22bf4b019b`, head `6997d64f`, base `2c987253`); PR #178 docs-only đã merge `2c987253`; commit `9acd2a79`/`193da3b5`/`d0c92c61`/`53f2edb0`/`6997d64f`; Owner acceptance **Pending — "Chưa nghiệm thu" (chờ xem TR 1.2 + UG 1.1)**; independent reviewer **Pending**; Sprint 14 **chưa Closed**; follow-up status docs trên nhánh `docs/sprint-14-post-merge-status` | **PASS QA — CHỜ CLOSURE (Owner: chưa nghiệm thu; independent reviewer Pending; PR #180 merged `aa3b08fb`)** |
| 1.3 | 2026-12-23 | `sdlc-pm` | Chủ dự án trả lời **"Chưa nghiệm thu" lần 2** (AskUserQuestion phiên chính 2026-12-23, sau khi đã xem tóm tắt `TR-S14-001` 1.2 + User Guide 1.1); cập nhật checklist #17 PR merge = ĐẠT: PR #180 merged `aa3b08fb`, PR #181 merged `6cbe1b16`; vẫn không ghi Owner acceptance, không đóng Sprint; independent reviewer Pending | **PASS QA — CHỜ CLOSURE (Owner: "Chưa nghiệm thu" lần 2; independent reviewer Pending; PR #180/#181 merged)** |

| 1.4 | 2026-12-23 | `sdlc-pm` | **Phase 4 design sync 05–06 hoàn tất:** `sdlc-architect` cập nhật `ADR-S14-002`/`DES-API`/`DES-UI`/`DES-ARCH`/`DES-DB`/`TRACE` 1.1 → **1.2** (giữ lịch sử, không tạo approval mới, không sửa code); nội dung additive contracts/B4/CSV-only/route deviation/B3/B5/BUG-815/`source_module`; TRACE 34/32/24/13, 0 mồ côi; `check-docs.mjs` EXIT 0 (97 file/2163 link/0 lỗi); `git diff --check` EXIT 0; các mục B3/B4/B5/route/XLSX vẫn Pending Owner/Architect; Owner acceptance vẫn **"Chưa nghiệm thu" lần 2**; không đóng Sprint | **PASS QA — CHỜ CLOSURE (Owner: "Chưa nghiệm thu" lần 2; independent reviewer Pending; design 05–06 đã đồng bộ 1.2)** |

| 1.5 | 2026-12-23 | `sdlc-pm` | Ghi nhận **PR #182 (Phase 4 design sync 05–06 1.2) đã merge vào `develop`** tại merge commit `f5f8eeb50ff84afef9a9fd2e8ef8b6660bc959bf` (head `5fda1970`, base `6cbe1b16`); `origin/develop` = `f5f8eeb5`; Owner acceptance vẫn **"Chưa nghiệm thu" lần 2**; independent reviewer Pending; follow-up status docs trên nhánh `docs/sprint-14-design-sync-status`; **Sprint 14 chưa Closed** | **PASS QA — CHỜ CLOSURE (Owner: "Chưa nghiệm thu" lần 2; independent reviewer Pending; PR #180/#181/#182 merged)** |

| 1.6 | 2026-12-23 | `sdlc-pm` | **Phase 5 Independent Review `REV-S14-004` 1.0 — FAIL** (agent `general-purpose` mới, không tham gia Sprint 14; baseline `b9c00a03`): 0 Critical, 1 High `IR-01` (audit API thiếu data scope — `BUG-826`), 1 Medium `IR-02` (workflow role users — `BUG-827`), 4 Low (`IR-03` docs đã sửa guide 1.2; `IR-04`/`IR-05`/`IR-06` backlog); dispatch `sdlc-developer` fix `BUG-826`/`BUG-827` → QA retest `TR-S14-001` 1.3 → independent reviewer xác nhận lại; Owner acceptance vẫn "Chưa nghiệm thu" lần 2; không đóng Sprint | **PASS QA — CHỜ CLOSURE + INDEPENDENT REVIEW FAIL (1 High/1 Medium mở; fix/retest/re-review in progress)** |
| 1.7 | 2026-12-28 | `sdlc-pm` | Rà soát yêu cầu "đóng sprint 14": QA retest vòng 3–5 (`TR-S14-001` 1.3 Fail → 1.4 CONDITIONAL → 1.5 CONDITIONAL → QA sign-off 1.6 **PASS** sau PM cấp `BUG-832` OBS-03 Medium Open-Deferred, PM decision 2026-12-28); `BUG-826`/`827`/`828`/`829` Verified r3/r4; `BUG-830`/`831` Verified r5; `TASK-817`/`818`/`819` + `TASK-802`/`804..812`/`FEAT-88` reconciled; `BUG-832` tạo mới Medium Open-Deferred (Sprint 15 backlog + Architect); evidence r5 37 ảnh md5 duy nhất/embedded/cross-dir overlap 0; **KHÔNG ghi Closed** — blocker: Owner acceptance Pending ("Chưa nghiệm thu" lần 2 2026-12-23), independent reviewer `REV-S14-004` 1.0 FAIL chưa xác nhận lại, TR 1.6 + evidence r5 + tài liệu chưa commit/push/merge, 3 bộ guide chưa đồng bộ TR 1.6 (`TP-S14-001` đã cập nhật 1.1); không commit/push/merge | **CHƯA ĐỦ ĐIỀU KIỆN ĐÓNG — BLOCKED (Owner acceptance/independent reviewer/commit-merge/guides sync Pending); QA sign-off TR 1.6 PASS** |
