# REV-S14-003 — Biên Bản PM Gate DoD (Bước 09) Sprint 14 — Module `crm` (Module Thứ 11 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `REV-S14-003` / PM Gate DoD (Step 09 — QA/DoD Gate; **không phải** Sprint Closed/Owner acceptance) / Sprint 14 — `sprint_14_plugin_crm` |
| Trạng thái / phiên bản / ngày | **PASS QA — CHỜ CLOSURE (Owner: chưa nghiệm thu — chờ xem TR/UG; independent reviewer Pending; PR #180 đã merge `aa3b08fb`)** / `1.2` / `2026-12-23` |
| Owner / reviewer | `sdlc-pm` (kiểm gate theo quy trình) / `sdlc-qa` (TR-S14-001 1.2) / Chủ dự án — **Owner: chưa nghiệm thu — chờ xem `TR-S14-001` 1.2 + User Guide 1.1 trước khi nghiệm thu (AskUserQuestion phiên chính 2026-12-23)**; independent reviewer **Pending** (PM không ký thay) |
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
| 13 | `check-docs.mjs` 0 lỗi; link ảnh tồn tại | **ĐẠT** | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_14_plugin_crm docs/project_management docs/06_user_guides docs/07_deployment_guides docs/08_developer_guides` → EXIT 0: 96 file, 2116 link, 952 item, 50 doc ID, **0 lỗi** |
| 14 | Không còn item stale/severity rỗng; baseline/lịch sử rõ | **ĐẠT** | `git status` 123 dòng (working tree chưa commit/push); `git diff --check` EXIT 0 (chỉ cảnh báo LF/CRLF); không có item Done/Closed khống; `TASK-802` PR #178 docs-only riêng |
| 15 | Điều kiện Gate DES `C-01..C-06` (`REV-S14-002` 1.0) | **ĐẠT (giữ nguyên)** | C-01..C-06 vẫn hiệu lực; các mục mở B3/B4/B5, route deviation `DEV-S14-ROUTE-01`, XLSX deviation/backlog, `BUG-815` ghi rõ owner/đích |
| 16 | Owner acceptance | **PENDING — Chủ dự án: "Chưa nghiệm thu" (2026-12-23)** | Chủ dự án muốn xem `TR-S14-001` 1.2 + User Guide 1.1 trước khi nghiệm thu (AskUserQuestion phiên chính 2026-12-23); **không ghi Owner acceptance**, không đóng Sprint; PM không ký thay |
| 17 | PR merge / trạng thái merge | **PENDING** | Working tree chưa commit/push; PR #178 hiện docs-only chưa merge; không tự merge/force-push |
| 18 | Independent reviewer | **PENDING** | Chưa có reviewer độc lập; PM Gate không thay thế |

---

## 3. Lệnh Kiểm Chứng PM Đã Chạy

| Kiểm chứng | Lệnh / cách kiểm | Kết quả |
| :--- | :--- | :--- |
| Link/anchor/ID tài liệu | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_14_plugin_crm docs/project_management docs/06_user_guides docs/07_deployment_guides docs/08_developer_guides` | EXIT 0 — 96 file, 2116 link, 952 item, 50 doc ID, 0 lỗi |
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
- **Sprint 14 CHƯA Closed** và `FEAT-88` chưa Done: **Owner: chưa nghiệm thu — chờ xem `TR-S14-001` 1.2 + User Guide 1.1 (AskUserQuestion phiên chính 2026-12-23)**; independent reviewer **Pending**. PM không ký thay Chủ dự án/reviewer.
- **Git theo chỉ thị rõ ràng của Chủ dự án 2026-12-23 (AskUserQuestion phiên chính): "Commit + push + merge PR":** PM đã commit `9acd2a79` (code/migrations/UI/tests), `193da3b5` (sprint pack/QA evidence/TR), `d0c92c61` (guides), `53f2edb0` (Owner decision/git directive) + merge `6997d64f` (sync develop PR #178/#179 docs) trên nhánh `docs/sprint-14-crm-monolith-rework`; push nhánh và tạo **PR #180** (`https://github.com/min3rd/open-erp/pull/180`). **PR #180 đã merge vào `develop` ngày 2026-12-23 (merge commit `aa3b08fb8af183334b4947ef2f748e22bf4b019b`)** — `develop` HEAD `aa3b08fb`; PR #178 trước đó đã merge docs-only 2026-12-22 tại `2c987253`. Trạng thái merge được ghi trong commit tài liệu trạng thái trên nhánh follow-up `docs/sprint-14-post-merge-status` (base `develop`).

**Việc Chủ dự án cần làm để đóng Sprint:**
1. **Xem `TR-S14-001` 1.2 + User Guide 1.1** (`docs/sprints/sprint_14_plugin_crm/08_testing/01_TR-S14-001_crm_module_acceptance.md`, `docs/06_user_guides/sprint_14_crm_user_guide.md`) rồi **xác nhận nghiệm thu (Owner acceptance)** — hiện ghi "Chưa nghiệm thu".
2. **PR merge / trạng thái merge:** PR #178 đã merge docs-only (`2c987253`); **PR #180 đã merge vào `develop` tại merge commit `aa3b08fb8af183334b4947ef2f748e22bf4b019b` (2026-12-23)**; follow-up docs trạng thái trên nhánh `docs/sprint-14-post-merge-status`.
3. **Independent reviewer** cho thiết kế + sản phẩm.
4. Các mục Pending: B3/B4/B5 (Owner/Architect), route deviation `DEV-S14-ROUTE-01` (Architect/Core guard), XLSX export deviation/backlog (Architect/BA), `BUG-815` bin-aware reservation (Sprint 15 backlog + Architect).

---

## 6. Lịch Sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-23 | `sdlc-pm` | Lập biên bản PM Gate DoD sau `TR-S14-001` 1.2 Pass; 18 mục checklist; PASS QA — chờ closure | **PASS QA — CHỜ CLOSURE (Owner acceptance/PR merge/independent reviewer Pending)** |
| 1.1 | 2026-12-23 | `sdlc-pm` | Ghi nhận Chủ dự án trả lời AskUserQuestion phiên chính 2026-12-23: **Owner acceptance "Chưa nghiệm thu" — muốn xem `TR-S14-001` 1.2 + User Guide 1.1 trước**; chỉ thị git **"Commit + push + merge PR"**; ghi commit `9acd2a79`/`193da3b5`/`d0c92c61` + trạng thái PR #178 đã merge docs-only (`2c987253`); giữ closure Pending | **PASS QA — CHỜ CLOSURE (Owner: chưa nghiệm thu — chờ xem TR/UG; independent reviewer Pending; PR implementation mới chờ merge)** |

| 1.2 | 2026-12-23 | `sdlc-pm` | Ghi nhận **PR #180 đã merge vào `develop`** (merge commit `aa3b08fb8af183334b4947ef2f748e22bf4b019b`, head `6997d64f`, base `2c987253`); PR #178 docs-only đã merge `2c987253`; commit `9acd2a79`/`193da3b5`/`d0c92c61`/`53f2edb0`/`6997d64f`; Owner acceptance **Pending — "Chưa nghiệm thu" (chờ xem TR 1.2 + UG 1.1)**; independent reviewer **Pending**; Sprint 14 **chưa Closed**; follow-up status docs trên nhánh `docs/sprint-14-post-merge-status` | **PASS QA — CHỜ CLOSURE (Owner: chưa nghiệm thu; independent reviewer Pending; PR #180 merged `aa3b08fb`)** |
