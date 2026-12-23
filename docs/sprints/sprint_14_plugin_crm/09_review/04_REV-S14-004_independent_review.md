# REV-S14-004 — Biên Bản Independent Review (Thiết Kế + Sản Phẩm) Sprint 14 — Module `crm` (Module Thứ 11 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `REV-S14-004` / **Independent Review** (thiết kế + sản phẩm; không phải PM Gate DoD, không phải QA sign-off, không phải Owner acceptance) / Sprint 14 — `sprint_14_plugin_crm` |
| Trạng thái / phiên bản / ngày | **FAIL independent review** — 0 Critical, **1 High mở (`IR-01`)**, 1 Medium (`IR-02`), 4 Low (`IR-03`–`IR-06`); các nội dung còn lại đạt / đạt có ghi chú / Not Run theo TR 1.2 / `1.0` / `2026-12-23` |
| Owner / reviewer | Reviewer độc lập: **agent `general-purpose` mới**, khởi tạo riêng cho review này, không thuộc nhóm tác giả Sprint 14 (không phải BA/Architect/Developer/QA/PM), không phải Chủ dự án/khách hàng / Chủ dự án — Owner acceptance vẫn **Pending: "Chưa nghiệm thu" lần 2** (2026-12-23); PM Gate DoD [`REV-S14-003`](./03_REV-S14-003_dod_gate.md) 1.5 PASS QA — chờ closure |
| Đầu vào chính | [`READ-S14-001`](../00_READING_GUIDE.md) 4.1 · [`CONF-S14-001`](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0 (34 AC, Q1–Q14) · [`SOL-S14-001`](../05_solutions/01_SOL-S14-001_crm_module_solution.md) 1.1 · `ADR-S14-001` 1.1 · `ADR-S14-002` 1.2 · [`TRACE-S14-001`](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.2 · [`DES-ARCH-S14-001`](../06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) 1.2 · [`DES-DB-S14-001`](../06_designs/db/01_DES-DB-S14-001_crm_database_design.md) 1.2 · [`DES-API-S14-001`](../06_designs/api/01_DES-API-S14-001_crm_api_design.md) 1.2 · [`DES-UI-S14-001`](../06_designs/ui/01_DES-UI-S14-001_crm_ui_design.md) 1.2 · [`TP-S14-001`](../08_testing/01_TP-S14-001_crm_module_test_plan.md) 1.0 · [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) **1.2** (Pass) · [`REV-S14-003`](./03_REV-S14-003_dod_gate.md) 1.5 · [`FEAT-88`](../07_items/FEAT-88_crm_module_11_inprocess.md) 1.18 · `TASK-804..816` · `BUG-810..825` · 3 bộ docs CRM (`UG-S14-CRM-001` 1.1, `DEP-CRM-001` 1.1, `DEV-CRM-001` 1.1) · mã nguồn, migration, test, UI, evidence `evidence/qa-2026-12-23-r2/` |
| Baseline | Nhánh `docs/sprint-14-independent-review`; `HEAD` = `origin/develop` = **`b9c00a03bba454c7c9bcda6fcd022489858792ca`** (PR #183, đã gồm PR #180 `aa3b08fb` + #181 `6cbe1b16` + #182 `f5f8eeb5`); working tree sạch trước khi tạo file này; stack local 4 container `openerp-postgres-primary` / `openerp-redis` / `openerp-backend` / `openerp-web` (healthy, web `:8080`, backend `:8088`); image web đang phục vụ token `c7c511cb9cb9192e` |
| Đầu ra / liên kết | Chỉ file này được tạo (không sửa file nào khác); kết luận **FAIL independent review**; Owner acceptance **Pending — "Chưa nghiệm thu" lần 2**; Sprint 14 **chưa Closed**; `FEAT-88` chưa Done |

---

## 1. Tuyên Bố Độc Lập & Phạm Vi Review

1. **Tính độc lập:** reviewer là một agent `general-purpose` mới, không tham gia bất kỳ bước nào của Sprint 14 (không phải tác giả RAW/ANL/CONF/SOL/ADR/DES/TRACE, không viết code/migration/UI/test, không chạy QA, không làm PM Gate). Reviewer không phải Chủ dự án/khách hàng và **không ký thay Owner acceptance**.
2. **Nguyên tắc:** không mặc định tin kết luận của PM (`REV-S14-003` 1.5) hay QA (`TR-S14-001` 1.2); mỗi nhận định trong biên bản này đều được đối chiếu lại với file nguồn, dòng mã, số liệu đếm được, header HTTP hoặc file bằng chứng thực tế.
3. **Phạm vi review:**
   - (A) Đối soát `AC-01..AC-34` ↔ `TR-S14-001` 1.2 ↔ code/test/evidence; tính trung thực của evidence; test backend trên PostgreSQL/Redis thật; một TR canonical; 3 bộ tài liệu.
   - (B) Ràng buộc kiến trúc & kỹ thuật nền tảng (module #11 in-process, giao tiếp CDI/outbox, Entity Registry, 41 bảng `crm_*`, RLS fail-closed, không DDL runtime, không `size=100`, phân quyền/data scope/SoD/audit 4 tầng, API 4 khuôn mẫu, `ResponseKey`, DTO, enum, UI i18n/Zero-Emoji/ID ổn định/URL-state/context/shared/table/static cache, không `.spec.ts`).
   - (C) Chất lượng code/UI, rủi ro bảo mật và sai lệch thiết kế 05–06 1.2 so với code; đánh giá điểm yếu evidence/QA (Not Run, không khung đỏ, ảnh trạng thái gần nhất, AC-32 snake_case/UUID cell, timezone).
   - (D) Kết luận rõ ràng **PASS/FAIL independent review**.
4. **Phạm vi ghi:** chỉ ghi đúng **1 file** `docs/sprints/sprint_14_plugin_crm/09_review/04_REV-S14-004_independent_review.md`. Không sửa code/test/migration/docs/guide/status/item; không commit/push; không reset DB/Redis/container/volume; không chạy `docker compose down -v`; không in credential/token/mật khẩu từ `.env` vào file/log.
5. **Quan hệ với các gate khác:** biên bản này **không thay thế Owner acceptance** và **không thay thế PM Gate DoD**; không đổi trạng thái `FEAT-88`/`TASK-*`/`BUG-*`/`TR-S14-001`. Owner acceptance vẫn **Pending — "Chưa nghiệm thu" lần 2**; Sprint 14 **chưa Closed**.
6. **Giới hạn:** review này **không chạy lại** 143 test backend, không chạy lại Playwright/browser flow, không đăng nhập API bằng credential, không truy vấn trực tiếp DB/Redis dùng chung, không rebuild/redeploy. Vì vậy các kết luận về hành vi runtime dựa trên: (i) đọc mã nguồn + test hiện có; (ii) đối chiếu `TR-S14-001` 1.2 và artifact QA (`.tmp/qa-s14-r2/*.json`, script QA) ở chế độ chỉ đọc; (iii) kiểm chứng trực tiếp phần phục vụ HTTP tĩnh (curl + md5 + header) và tính toàn vẹn evidence (md5). Các giới hạn được ghi rõ tại §2.3 và §7.

---

## 2. Phương Pháp & Lệnh Đã Chạy

### 2.1. Lệnh / kiểm chứng đã thực sự chạy (read-only)

| # | Lệnh / cách kiểm | Kết quả thực tế |
| :---: | :--- | :--- |
| 1 | `git status --short`; `git branch --show-current`; `git rev-parse HEAD origin/develop`; `git log --oneline -5` | Working tree sạch; nhánh `docs/sprint-14-independent-review`; `HEAD` = `origin/develop` = `b9c00a03bba454c7c9bcda6fcd022489858792ca`; log gồm `b9c00a03` (PR #183), `acdc2ff5`, `f5f8eeb5` (PR #182) |
| 2 | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_14_plugin_crm docs/project_management docs/06_user_guides docs/07_deployment_guides docs/08_developer_guides` | **EXIT 0** — `markdownFiles: 97`, `checkedLinks: 2163`, `checkedItems: 952`, `checkedDocumentIds: 50`, `errors: []` |
| 3 | `git diff --check` | EXIT 0 (chỉ cảnh báo LF/CRLF của Git trên Windows) |
| 4 | Đếm + `md5sum` toàn bộ `evidence/qa-2026-12-23-r2/*.png`; so với tham chiếu trong `TR-S14-001` 1.2; so md5 với ảnh khác trong `docs/` và 2 thư mục evidence trước (`qa-2026-12-22`, `qa-2026-12-23`) | **83 ảnh**, 83/83 md5 duy nhất (0 trùng); **83/83 ảnh được tham chiếu trong TR** (166 lượt ref gồm bảng phụ lục); md5 overlap **0** với 5040 ảnh khác trong `docs/` (đã trừ 35 ảnh UG copy từ chính 83 ảnh này) và **0** với `qa-2026-12-22` (60 ảnh) / `qa-2026-12-23` (75 ảnh) |
| 5 | Đếm + `md5sum` `docs/06_user_guides/assets/sprint_14_crm/*.png`; đối chiếu 35 ảnh UG với 83 ảnh nguồn | **35 ảnh**, 0 trùng md5; **35/35** là bản copy của 83 ảnh `qa-2026-12-23-r2`; link ảnh trong guide hợp lệ (check-docs EXIT 0) |
| 6 | `ls docs/sprints/sprint_14_plugin_crm/08_testing/` và `.../08_testing/evidence/` | Chỉ có `01_TP-S14-001`, **1 file TR duy nhất** `01_TR-S14-001` + 3 thư mục evidence (`qa-2026-12-22`, `qa-2026-12-23`, `qa-2026-12-23-r2`); lịch sử TR §10 giữ 1.0 Fail / 1.1 Fail / **1.2 Pass** |
| 7 | `curl -sS -D - http://localhost:8080/...` + `md5sum` cho `/index.html`, `/modules/crm/main.js`, `/modules/crm/styles.css`, `/modules/crm/i18n/vi.json`, `/modules/crm/i18n/en.json`; so với `.tmp/qa-s14-r2/image-dist` và `src/frontend/web/dist/web/browser` | Served == image dist: `index.html` `da61048471c7987d2db93934045b845e`; `modules/crm/main.js` `4ef308c2d58b83d1d9ecfa5da7fac4e0`; `modules/crm/styles.css` `9f1e7df1d11a3b664b0d6ecb69e0444c`; `i18n/vi.json` `9ff707cfc2913f68d5eaf1c3c9e0f476`; `i18n/en.json` `43d4706465ba157b2c5186f3349e69a2`; token served `c7c511cb9cb9192e`; host dist: 11/11 `modules/*/main.js` và CRM i18n **trùng** image, nhưng `index.html` (token `87d8c2df8df42cf7`, md5 `357baee8475cf57386d0a38baaa3dca1`) và `modules/crm/styles.css` (`fe230d5f521301d02223a3533d35b1bf`) **khác** (ghi nhận `IR-06`) |
| 8 | `curl -sS -D - -o /dev/null` kiểm header + `curl -o /dev/null -w '%{http_code}'` cho `/modules/not-found/main.js` | `/index.html`: `Cache-Control: no-cache`, `Content-Type: text/html`, đúng 1 header `Cache-Control`; `/modules/crm/main.js`: `Cache-Control: no-cache`, `application/javascript`; `/modules/not-found/main.js` → **404** (không SPA fallback) |
| 9 | `docker ps --format '{{.Names}}\t{{.Status}}\t{{.Ports}}'` | 4 container healthy: `openerp-web` (6 giờ, `:8080`), `openerp-backend` (6 giờ, `:8088`), `openerp-postgres-primary` (36 giờ, `:5432`), `openerp-redis` (36 giờ, `:6379`) |
| 10 | Script Node (read-only): đối chiếu parity key i18n CRM `vi.json` ↔ `en.json`; quét literal tiếng Việt trong `plugins/crm/web/src/**/*.ts|html`; đếm import `@shared`; quét `@RequirePermission` trên resource CRM | Key CRM vi/en cân bằng (không thiếu/thừa); literal tiếng Việt trong CRM UI: **0**; 45 import `@shared` + 23 import `@shared/enums/crm.enum`; mọi endpoint CRM có `@RequirePermission` trừ các endpoint chủ đích công khai/health |
| 11 | Đọc + grep mã nguồn (không sửa): `CrmAuditQueryService`, `CrmAuditResource`, `CrmRolePermissionMatrix`, `CrmWorkflowSupport`, `CrmContextSupport`, `CrmSodGuard`, `CrmDataScopeService`, `CrmCreditSupport`, `CrmSalesOrderService`, `CrmRmaService`, `CrmDocumentService`, `CrmAccountService`, `CrmLeadService`, `CrmReferrerService`, `CrmSettingsService`, `CrmQuotationService`, `CrmReceivableService`, `CrmTicketService`, `CrmSlaService`, `CrmOpportunityService`, `CrmReportService`, `CrmInventorySupport`, `CrmModuleGuardFilter`, `CrmDoctplEventHandler`, `CrmInventoryEventHandler`, `CrmWorkflowEventHandler`, `CrmEventPublisher`, `IamDirectoryPortImpl`, `WorkflowEngineService`, `WorkflowCrmDefinitions`, `ModuleRegistry`, `ModuleKey`, `ModuleAccessFilter`, `ModuleEventPublisherImpl`, `V12.14.0__crm_module_schema.sql`, `V12.15.0__crm_module_seed.sql`, các file test CRM, UI `crm-working-context.ts`, `crm-list-state.service.ts`, `crm-data-view.component.*`, `crm-plugin-shell.component.ts`, `crm-doc-output-drawer.component.ts`, `crm-api.service.ts`, `crm-ui.util.ts`, `page-header.component.html`, `legacy-module-redirect.guard.ts`, `app.routes.ts`, `deployments/docker/web/nginx.conf`, `scripts/build-web-sme.mjs` | Phục vụ đối chiếu tại §3–§5; các phát hiện `IR-01`–`IR-06` dẫn file/dòng cụ thể |
| 12 | Đọc tài liệu: `CONF-S14-001` 3.0, `TRACE-S14-001` 1.2, `DES-API`/`DES-UI`/`DES-ARCH`/`DES-DB` 1.2, `ADR-S14-002` 1.2, `TR-S14-001` 1.2, `REV-S14-003` 1.5, `FEAT-88` 1.18, `TASK-804..816`, `BUG-810..825`, `UG-S14-CRM-001` 1.1, `DEP-CRM-001` 1.1, `DEV-CRM-001` 1.1 | Phục vụ đối chiếu AC, deviation, trạng thái item và phát hiện `IR-03` |
| 13 | Đọc (read-only) script/artifact QA `.tmp/qa-s14-r2/api-retest.mjs`, `browser-flows.mjs`, `static-check-v2.mjs`, `results-*.json`, `logs/`, `image-dist/` và `.tmp/qa-s14/setup-tenant.mjs` | Xác định phạm vi thực tế QA đã kiểm (user/role nào được dùng cho audit và cho workflow approval); phát hiện khoảng trống dẫn tới `IR-01`, `IR-02` |

### 2.2. Số liệu QA trong `TR-S14-001` 1.2 được reviewer đối chiếu lại (không chạy lại)

| Hạng mục | TR 1.2 ghi | Reviewer kiểm chứng được |
| :--- | :--- | :--- |
| AC | 34/34 Pass, 0 Fail/Blocked/Not Run | 34 dòng AC có trong TR §2; đối chiếu lại code/evidence → 32 đạt, `AC-01` **không đạt** (`IR-01`), `AC-21`/`AC-30`/`AC-33` đạt có ghi chú (`IR-02`/`IR-04`/`IR-06`) |
| Backend test | 143/143 Pass (CRM 78, inventory 5, doctpl 9, form 5, workflow 8, notification 5, boundary/registry 12, foundation 4, `UnifiedSchemaRlsTest` 11, Core event 6); DB/Redis QA riêng `openerp_test_s14_qa3_*` + Redis `/3`,`/10`,`/4`,`/5`; 4 harness `_807_*`; `-Duser.timezone=UTC` | Không chạy lại. Đọc cấu hình test: `plugins/crm/src/test/resources/application.properties` trỏ PostgreSQL/Redis thật (`openerp_test_s14_808`, Redis `/8`), `devservices` tắt, **không H2/in-memory**; `CrmTestEnv` recreate/migrate DB riêng từ Flyway; có `CrmCreditConcurrencyIntegrationTest` (5 confirm đồng thời → 1 thành công / 4 lỗi 422, pending 600000, remaining 400000), `CrmSodGuardIntegrationTest`, `CrmAuditApiIntegrationTest` (chỉ `allPerms()` + `AUDITOR`) |
| Static/served | 58/58 Pass; served == image dist; token `c7c511cb9cb9192e`; 1 `Cache-Control`; 404 module không SPA | **Đã kiểm lại trực tiếp** bằng curl + md5: khớp `image-dist`; khớp header; token khớp; 404 đúng; host dist khác ở `index.html`/`styles.css` (TR §8 đã ghi deviation, xem `IR-06`) |
| Browser Dual-Mode | flows 84/84, viewports 169/169, routes 38/38, ID scan 22 màn/9076 ID, module toggle 8/8, smoke 13 màn; 0 `console.error` | Không chạy lại browser. Đối chiếu ảnh evidence (83 ảnh, md5, refs) và đọc `browser-flows.mjs`/kết quả `.tmp/qa-s14-r2/results-*.json`; ghi nhận ảnh `vp-390x844-leads.png`/`vp-390x844-filters-open.png` có tiêu đề `<h1>` bị cắt (`IR-04`) |
| PDF/signed URL | PDF 4 loại glyph 11/11, DejaVuSans Type0; signed 200/401/403/404/410 | Không chạy lại; đối chiếu code `CrmDocumentService` (gọi `DocumentOutputApi.render`/`downloadUrl`, watermark server-side DRAFT/PENDING_APPROVAL) và evidence `pdf-*-page1.png`, `signed-*.png` có trong TR |
| Evidence | 83 ảnh mới 100%, 83 md5 duy nhất, cross-dir overlap 0, nhúng đủ TR; 35 ảnh UG | **Đã kiểm lại bằng md5**: 83/83 unique, 0 overlap với 5040 ảnh khác trong docs, 0 overlap 2 thư mục cũ, 83/83 có ref trong TR, 35/35 ảnh UG là copy của 83 ảnh này |
| Bug/Item | 15/16 bug Verified; `BUG-815` Medium Open-Deferred; `TASK-804..816` QA verified/QA Pass; `FEAT-88` QA Pass — PM Gate DoD PASS; closure Pending | Đọc header/lịch sử các file item: nhất quán; không có item nào ghi Done/Closed khống; `BUG-815` Open — Deferred có owner `sdlc-developer`, đích Sprint 15 backlog + Architect, workaround `bin_mode=NONE` |

### 2.3. Không chạy trong review này

- Không chạy lại 143 test backend (JUnit/RestAssured) hay bất kỳ `mvn test` nào.
- Không chạy lại Playwright/browser flow, không chụp ảnh mới, không tạo evidence mới.
- Không đăng nhập API bằng credential QA, không gọi endpoint mutation, không truy vấn trực tiếp PostgreSQL/Redis dùng chung.
- Không rebuild/redeploy container, không restart, không reset DB/Redis/volume, không chạy `docker compose down -v`.
- Không đọc/in credential, token, mật khẩu từ `.env`; không in ra file/log.

---

## 3. Checklist Kiểm Chứng Độc Lập

Ký hiệu: **ĐẠT** = đối chiếu đạt; **ĐẠT CÓ GHI CHÚ** = đạt nhưng có quan sát/deviation; **KHÔNG ĐẠT** = có lỗi mở.

### 3.1. Nhóm A — AC ↔ TR ↔ Code/Test/Evidence & Tính Trung Thực Evidence

| # | Tiêu chí | Kết quả | Bằng chứng / ghi chú |
| :---: | :--- | :---: | :--- |
| A1 | 34 AC đều có dòng trong `TR-S14-001` 1.2 với test/evidence; không AC nào Pass khống | **ĐẠT** (trừ `AC-01`, xem A2) | TR §2 dòng 107–140: mỗi AC có test class/số test/flow/evidence; 10 flow E2E F-01..F-10; `TRACE-S14-001` 1.2: 34 AC/32 US/24 BR/13 EC/10 flow, 0 mồ côi; **33/34 AC đạt** (22 đạt thuần + 11 đạt có ghi chú); `AC-01` không đạt (`IR-01`) |
| A2 | `AC-01` "0 rò rỉ dữ liệu chéo tenant/scope" | **KHÔNG ĐẠT** | **`IR-01` (High):** `CrmAuditQueryService` inject `CrmDataScopeService` tại dòng 84 nhưng **không dùng**; 6 phương thức audit (dòng 143/185/224/232/253/321) chỉ lọc `tenantId`; vai trò `SALES_MANAGER` (TEAM), `BRANCH_MANAGER` (BRANCH), `AR_ACCOUNTANT` (BRANCH) đều có `crm:audit:read` (`CrmRolePermissionMatrix.java:192,194-200,225`) → đọc/export được approval history, field diffs, lineage, entity bundle ngoài team/branch. QA chỉ test audit bằng admin/auditor (`CrmAuditApiIntegrationTest`; `.tmp/qa-s14-r2/api-retest.mjs:147-148,366-368`) |
| A3 | Evidence mới 100%, md5 duy nhất, không trùng ảnh cũ, nhúng đủ trong TR | **ĐẠT** | 83 ảnh `evidence/qa-2026-12-23-r2/`, 83/83 md5 duy nhất, 83/83 ref trong TR (166 refs), overlap 0 với 5040 ảnh khác trong docs + 2 thư mục evidence cũ (60, 75 ảnh); bảng md5 trong TR §7 khớp ảnh thật; 35 ảnh UG copy nguyên bản |
| A4 | Ảnh có nội dung thật, luồng end-to-end (không chức năng rời rạc) | **ĐẠT CÓ GHI CHÚ** | Ảnh desktop `1440×1000`, mobile `390×844`, compact `840×700/560`, `911×433`; 10 flow F-01..F-10 có ảnh màn hình + drawer; **không có khung đỏ chú thích** (QA ghi rõ §7; không vẽ thêm để giữ bằng chứng); 3 bước UG (3.5.2, 3.6.3, 3.7.1) dùng ảnh trạng thái gần nhất, ghi rõ caption; 15 ảnh chụp lại từ build mới với hover/focus trung tính để bảo đảm overlap 0 (TR §8) |
| A5 | Một TR canonical duy nhất, giữ lịch sử version | **ĐẠT** | `08_testing/` chỉ 1 file TR `01_TR-S14-001`; §10 giữ 1.0 Fail (4 High, 6 Medium, 1 Low), 1.1 Fail (1 High mới + 2 AC Fail), **1.2 Pass**; không tạo report thứ hai |
| A6 | Test backend trên PostgreSQL 16 + Redis 7 thật; không H2/mock DB; không `.spec.ts`; không `fetch()` native trong Angular | **ĐẠT** (đối chiếu nguồn, không chạy lại) | `plugins/crm/src/test/resources/application.properties`: PostgreSQL/Redis thật, devservices disabled; `CrmTestEnv` migrate Flyway DB riêng; TR §6.1 ghi 143/143 trên DB/Redis QA riêng; không tìm thấy `.spec.ts` trong CRM/web; UI dùng `HttpClient`/`ApiService` (`crm-api.service.ts`), `downloadSignedDocument`/`downloadExport` dùng `HttpClient` blob + Bearer |
| A7 | 3 bộ tài liệu đồng bộ `TR 1.2` (User 35 ảnh, Deployment, Developer); `check-docs.mjs` 0 lỗi | **ĐẠT CÓ GHI CHÚ** | `UG-S14-CRM-001` 1.1 (459 dòng, 35 ảnh thật), `DEP-CRM-001` 1.1, `DEV-CRM-001` 1.1; check-docs 97 file/2163 link/952 item/50 doc ID/0 lỗi; **còn sót** tên event cũ `doctpl.output.rendered` ở 3 dòng (`crm_deployment_guide.md:162`, `crm_developer_guide.md:145,154`) và 1 câu lặp lỗi ở `crm_deployment_guide.md:134` (`IR-03`, Low) |
| A8 | Không có item stale/severity rỗng; trạng thái nhất quán nguồn TR/REV | **ĐẠT** | 16 file `BUG-*`: 15 Verified + `BUG-815` Open-Deferred; `TASK-804..816` QA verified/QA Pass; `FEAT-88` 1.18 QA Pass — PM Gate DoD PASS, closure Pending; `REV-S14-003` 1.5 nhất quán; không file nào ghi Closed |

### 3.2. Nhóm B — Kiến Trúc & Ràng Buộc Kỹ Thuật Nền Tảng

| # | Tiêu chí | Kết quả | Bằng chứng / ghi chú |
| :---: | :--- | :---: | :--- |
| B1 | CRM là module thứ 11 in-process; `ModuleKey.CRM`, `ModuleRegistry` 11 module; package `plugins.crm.*`; classifier `lib` trong fast-jar | **ĐẠT** | `ModuleKey.java:28` (`CRM("crm", "com.vn9melody.openerp.plugins.crm.")`); `ModuleRegistry.java:385-500` (descriptor CRM: 63 permission, 8 dependency, order 165, `/apps/crm` + 11 child, contribution `crm-my-tasks-item`, 7 event subscription, `/modules/crm/main.js` + `styles.css` + i18n); `BY_PACKAGE_PREFIX` dòng 519; 11 module build bởi `scripts/build-web-sme.mjs` |
| B2 | Module #11 có đủ 63 permission `crm:*` (157 module permission = 94 + 63; +2 Core = 159); 9 role nghiệp vụ seed idempotent | **ĐẠT** | `CrmRolePermissionMatrix.PERMISSIONS` 63 mã; `CrmRolePermissionMatrix.java:185-309` 9 role `SALES_REP`, `TELESALES`, `SALES_MANAGER`, `BRANCH_MANAGER`, `AR_ACCOUNTANT`, `CFO`, `CS_STAFF`, `AUDITOR`, `CRM_ADMIN`; TR §0 ghi 11/11 user QA có permission đúng |
| B3 | Không REST/gRPC/Kafka nội bộ; không import `entity`/`repository`/`service`/`resource` nội bộ module khác; giao tiếp qua CDI `api/` hoặc outbox `module_outbox_events` | **ĐẠT** | `ModuleBoundaryArchitectureTest` allowlist chỉ package `api`; CRM gọi `InventoryAvailabilityApi`, `InventoryReservationApi`, `InventoryVoucherApi`, `FormDefinitionQueryApi`, `DocumentOutputApi`, `DocumentEmailApi`, `WorkflowCommandPort`, `IamDirectoryPort`, `EmployeeDirectoryPort`; outbox qua `ModuleEventPublisher`; không có `@GrpcService`/`KafkaProducer`/`/api/v1/internal/*` trong CRM |
| B4 | Outbox idempotent (`crm_processed_events (tenant_id, event_id)`); event names đúng; `source_module` `doctpl.*` → `document-template` | **ĐẠT** | `CrmInventoryEventHandler`, `CrmWorkflowEventHandler`, `CrmDoctplEventHandler` (`OUTPUT_ISSUED="doctpl.output.issued"`, `EMAIL_SENT="doctpl.email.sent"`); `ModuleEventPublisherImpl.sourceModule` dòng 143–154 map `doctpl.` → `document-template`; `crm_processed_events` unique `(tenant_id, event_id)` + append-only; `CrmOutboxIdempotencyIntegrationTest` 4/4, `ModuleOutboxDispatcherTest` 3/3 |
| B5 | Entity Registry `@RegisterEntity(moduleKey="crm")`; 41 bảng `crm_*`; schema `public`; migration Flyway tập trung; không DDL runtime | **ĐẠT** | `V12.14.0__crm_module_schema.sql` (41 bảng `crm_*`, 7 bảng append-only + trigger, RLS ENABLE+FORCE, policy `tenant_id = public.op_current_tenant()`, grant `openerp_app` SELECT/INSERT trên bảng append-only, invariant `openerp_app` NOSUPERUSER NOBYPASSRLS/not owner); `V12.15.0__crm_module_seed.sql` backfill `tenant_modules` CRM ACTIVE DEFAULT trừ tenant system, `ON CONFLICT DO NOTHING`; không có DDL runtime trong code CRM |
| B6 | RLS fail-closed dưới role `openerp_app`; GUC tenant transaction-local; thiếu tenant context 0 dòng/không ghi được | **ĐẠT** | 41/41 bảng `ENABLE` + `FORCE ROW LEVEL SECURITY` + policy tenant; `TenantGucTransaction`/connection provider; `CrmRlsIntegrationTest` 6/6 + `UnifiedSchemaRlsTest` 11/11 (TR §6); không có query nào trong CRM thiếu `tenantId` (đã grep các repository call — mọi `find`/`query` có `tenantId`) |
| B7 | Không fix cứng `size = 100` / chỉ đọc trang 1 khi nạp liên module | **ĐẠT** | `CrmInventorySupport.pageThrough` dùng `PAGE_SIZE = 200`, `MAX_SKU_IDS = 100`, `MAX_PAGES = 1000`; export vượt giới hạn → 422 `CRM_EXPORT_TOO_LARGE` (không cắt im lặng); UI mặc định `size = 100` là mặc định hiển thị theo AC-18, gửi `size` tường minh |
| B8 | 9 vai trò data scope `OWN/TEAM/BRANCH/ALL`; `CrmDataScopeService` áp cho list/detail/mutation | **ĐẠT CÓ GHI CHÚ** | `CrmDataScopeService.java` (208 dòng): `currentScope`, `callerEmployeeId`, `inScope`, `isOwned`, `isEmployeeInScope`; dùng tại lead/account/opportunity/quotation/SO/contract/receivable/report/document/ticket/activity; **trừ nhóm endpoint audit** (`IR-01`) |
| B9 | SoD: chặn tự duyệt/maker-checker/self-reassign/merge có AR mở; workflow self-approval chặn; 403 `SOD_VIOLATION` | **ĐẠT CÓ GHI CHÚ** | `CrmSodGuard.java:1-73` (`requireNotAuditor`, `requireActorNotOwner`, `requireActorNotMaker`, `requireActorDifferent`); `WorkflowEngineService.java:164-167` chặn initiator tự duyệt `WORKFLOW_SELF_APPROVAL_FORBIDDEN`; `CrmQuotationService`/`CrmContractService`/`CrmAccountService`/`CrmReceivableService`/`CrmRmaService` gọi SoD; `CrmSodGuardIntegrationTest` 5/5; quan sát merge không AR mở đi thẳng không qua SoD/workflow (`IR-05`, Low — đúng thiết kế DES-API dòng 288) |
| B10 | Audit 4 tầng append-only (`crm_approval_history`, `crm_field_diffs`, `crm_lineage_edges`, `crm_receivable_ledger`) + 7 bảng append-only | **ĐẠT** | 7 bảng append-only trong `V12.14.0`: `crm_receivable_ledger`, `crm_approval_history`, `crm_field_diffs`, `crm_lineage_edges`, `crm_form_snapshots`, `crm_ticket_sla_events`, `crm_processed_events` — trigger chặn UPDATE/DELETE + grant chỉ SELECT/INSERT cho `openerp_app`; `CrmAppendOnlyIntegrationTest` 3/3 |
| B11 | Credit concurrency: khóa dòng + snapshot, không oversell hạn mức | **ĐẠT** | `CrmCreditSupport.java`: `lockForAccount` `PESSIMISTIC_WRITE` trên account rồi `crm_credit_snapshots` (unique `(tenant_id, account_id)`); `CrmSalesOrderService.confirm` kiểm `remainingCredit` + pending exposure; `CrmCreditConcurrencyIntegrationTest` 5 confirm đồng thời → 1 thành công/4 lỗi 422, pending 600000, remaining 400000 |
| B12 | RMA state machine + variants (Credit Note/Refund/Exchange), cap `delivered - returned`, hoàn kho `RETURN_IN`, đảo `RETURN_IN` | **ĐẠT** | `CrmRmaService.java` (1272 dòng): `DRAFT → PENDING_APPROVAL → REJECTED | APPROVED_WAIT_INVENTORY → STOCK_RECEIVED → COMPLETED`; validate cap trừ `CANCELLED/REJECTED`; `handleStockReceived` → `settleInternal` (RETURN_CREDIT + phiếu hoàn tiền; EXCHANGE tạo đơn thay thế); `handleReturnReversed` bút toán ADJUSTMENT; `CrmRmaApiIntegrationTest` 2/2 (TR §2 AC-26) |
| B13 | AR aging 5 rổ, phiếu thu/phân bổ/đảo, CSAT, SLA pause/resume, referral chỉ lưu (không hoa hồng) | **ĐẠT** | `CrmReceivableService` (`computeAging` 5 rổ, đảo phiếu thu qua approval + SoD, append-only ADJUSTMENT); `CrmTicketService` (SLA pause/resume WAITING_CUSTOMER, close → CSAT pending, không double submit); `CrmSlaService` (lead/contract/receivable/ticket 75%/100% qua event); `CrmReferrerService` (validate NONE/EMPLOYEE/CUSTOMER/OTHER, self-ref 422, out-of-scope 403, fallback "Không còn hiệu lực", không commission/ledger); 6 cột `referrer_*` trên `crm_leads`/`crm_accounts` |
| B14 | Không phát PII người giới thiệu vào payload outbox | **ĐẠT** | `CrmEventPublisher` và các handler chỉ đưa `id`/`code`/`entity_type`/`business_key` vào payload; referral chỉ nằm trong DB/audit diff, không có trong event payload (đã grep `referrer` trong `CrmEventPublisher`/handler = 0) |

### 3.3. Nhóm C — API, UI/UX & Chuẩn Nền Tảng

| # | Tiêu chí | Kết quả | Bằng chứng / ghi chú |
| :---: | :--- | :---: | :--- |
| C1 | API đúng 4 khuôn mẫu (`ApiResponse.success`, `successPaged`), `code` UPPER_SNAKE_CASE, `ResponseKey`, DTO record, `@JsonProperty` snake_case | **ĐẠT** | Resource CRM trả `ApiResponse`/`PageResult`; `CrmResponseKey` dùng cho key map; DTO là record; `CrmApiContractIntegrationTest` + TR §6 API 136/136; `CrmAuditQueryService` DTO record snake_case (`entity_type`, `changed_at`...) |
| C2 | Enum Java ↔ TS đồng bộ 1-1; filter enum sai → 400 `CRM_INVALID_ENUM` | **ĐẠT** | `crm.enum.ts` ↔ `CrmEnums`/`CrmErrorCode`/`ReferrerType`...; TR §6 ghi 400 cho enum sai (export XLSX → 400 `CRM_INVALID_ENUM`); `CrmSupport.parseEnum` |
| C3 | `@ConfigProperty` cho cấu hình (không hardcode URL frontend); permission annotation trên mọi endpoint | **ĐẠT** | `@ConfigProperty(name = "crm.export.max-rows", defaultValue = "20000")` tại `CrmAuditQueryService.java:130`, `CrmReceivableService.java:121`, `CrmReportService.java:97`; không có URL frontend hardcode trong `plugins/crm/src/main/java`; mọi method resource CRM có `@RequirePermission`; `CrmModuleGuardFilter` fail-closed 403 `MODULE_DISABLED_FOR_TENANT` cho `/api/v1/crm` khi module tắt |
| C4 | UI 100% i18n (`vi.json`/`en.json`), 0 literal tiếng Việt trong code UI, Zero-Emoji | **ĐẠT** | Key vi/en cân bằng; quét literal tiếng Việt trong `plugins/crm/web/src/**/*.ts|html`: 0; không emoji trong template/nhãn; TR §6.5 ID/i18n host 5028/5028, CRM served 6614/6614 |
| C5 | Stable Element ID (`crm-*`, `inputId`/`buttonId`/`panelId`/`hostId`, không trùng, không raw key) | **ĐẠT CÓ GHI CHÚ** | TR §6.5: 22 màn/9076 ID (7646 `crm-*`), 0 trùng, 0 raw key; `crm-data-view` sinh ID theo prefix; quan sát: một số ID chứa khóa cột snake_case / UUID cell (TR §6.5, §8 — ổn định, duy nhất, ASCII, QA chọn `#id` được; không thuần kebab-case ở phần key) |
| C6 | URL-driven state (filter/sort/page/size/columns/view/tab/drawer/auditTab), alias/root hydrate `replace`, không push thừa, Back/Forward | **ĐẠT** | `crm-list-state.service.ts` đọc/ghi URL query; `crm-plugin-shell.component.ts` hydrate root `/home` bằng `replace`, normalize route; `legacy-module-redirect.guard.ts` rewrite `/apps/*` → `/settings/apps/*` (alias `organization`→`org-structure`, `office`→`office-webapp`, inventory mặc định `/home`); `app.routes.ts:146-157,263-276`; QA routes 38/38 (TR §4.12); deviation `DEV-S14-ROUTE-01` được ghi rõ trong DES-UI §2.4 + TR §8 |
| C7 | Context continuity: key `openerp.ctx.v1.crm.<tenantId>.<userId>`, ≤2048 bytes, whitelist, không PII/q, dọn khi forget | **ĐẠT** | `crm-working-context.ts`: key theo tenant+user, envelope `{v:1, schema:'crm.context.v1', updated_at, sections}`, whitelist key, giới hạn 2048 byte, không lưu `q`/PII; TR §4.12 `ctx.*` Pass; `CrmWorkingContextService` reset đúng URL + `context` + `filters.branch_id` |
| C8 | Anti-Modal: Nested Routes (Customer 360 tabs), stacked drawers `?drawer=...`, Split-View; không lạm dụng modal | **ĐẠT** | `crm-customer-detail-screen` 6 tab con qua nested child routes (`overview/orders/debt/tickets/contacts/activities`), `activeTab` đọc từ URL; drawer dùng `?drawer=...&id=...&tab=...`; stacked `doc-output`, `audit`; `Esc` đóng (TR §4.12) |
| C9 | Shared UI `@shared/*` (không thư viện UI ngoài), page-header/filter/table/drawer dùng chung, `<h1>` duy nhất | **ĐẠT CÓ GHI CHÚ** | 45 import `@shared` + 23 `@shared/enums/crm.enum`; `crm-data-view` dùng `app-page-header`, `app-table`, `app-table-columns`, `app-filter-toolbar`, `app-pagination`, `app-context-menu`; TR §4.11: 0 màn >1 `<h1>`; **mobile `390×844` `<h1>` bị cắt "KHÁCH H..."** do `truncate` trong `page-header.component.html:10` (`IR-04`, Low) |
| C10 | Data View: filter/sort/ẩn-hiện cột/đổi thứ tự cột/số hàng/trang; sticky header + footer chỉ scroll tbody; mặc định 100; context menu chuột phải + fallback mobile | **ĐẠT** | `crm-data-view.component.ts:140` `size = input(100)`, options 20/50/100/200 (TR §4.1 dòng 528); `crm-data-view.component.html:295-400` `<app-table>` với `table-footer` slot, comment "Only the tbody scrolls; thead sticks and the footer slot stays fixed"; `crm-table-scroll`/`crm-dv-footer` trong `plugins/crm/web/src/styles.css:73-111,196,282-370`; context menu `[contextMenuResolver]`/`[contextMenuItems]`/`contextMenuPanelId`; TR viewports 169/169 (overflow 0, footer trong viewport, touch ≥40) |
| C11 | Static cache: `index.html`/SPA `no-cache`, asset hash `immutable`, `/modules/**` + i18n `no-cache`, `styles.css?v=<build-token>` khớp meta, đúng 1 `Cache-Control`, 404 module không SPA | **ĐẠT CÓ GHI CHÚ** | Kiểm trực tiếp bằng curl: `no-cache` đúng, 404 module đúng, token `c7c511cb9cb9192e`; `deployments/docker/web/nginx.conf` có policy hash immutable / `/modules/` no-cache / `/modules/` `try_files =404`; **served == image dist** 100% (index + 11/11 main.js + styles + i18n); host dist khác `index.html`/`styles.css` do Tailwind quét từ git root (`hostOnlySelectors=80`, `imageOnlySelectors=0`) — đã ghi deviation TR §8 (`IR-06`, Low) |
| C12 | Dual-Mode Desktop `1440×1000` + Mobile `390×844` (overflow 0, touch ≥40, safe-area, menu off-canvas), 0 `console.error` | **ĐẠT CÓ GHI CHÚ** | TR §4.11: 6 viewport matrix 169/169, flows 84/84, 0 `console.error`; ảnh `vp-390x844-*` có thật; ghi nhận tiêu đề `<h1>` bị cắt ở 2 ảnh mobile (`IR-04`, Low) |
| C13 | Không `.spec.ts`; không native `fetch()` trong Angular | **ĐẠT** | Không tìm thấy `.spec.ts` trong `plugins/crm/web` và `src/frontend`; `crm-api.service.ts` dùng `HttpClient` + `SESSION_TOKEN_KEY`; `downloadSignedDocument`/`downloadExport` dùng blob + Authorization |
| C14 | Không hardcode URL frontend; `@ConfigProperty`; module tắt ẩn manifest/menu + 403 `MODULE_DISABLED_FOR_TENANT` | **ĐẠT** | `ModuleAccessFilter` map package → module, fail-closed 403; `CrmModuleGuardFilter` 403; TR module toggle 8/8; `ModuleRegistry` manifest lọc ACTIVE + permission |

### 3.4. Nhóm D — Bảo Mật, Phân Quyền, Workflow & Audit (trọng tâm)

| # | Tiêu chí | Kết quả | Bằng chứng / ghi chú |
| :---: | :--- | :---: | :--- |
| D1 | Mọi truy vấn dữ liệu CRM lọc `tenant_id` từ phiên + RLS | **ĐẠT** | 41 bảng RLS FORCE + policy `op_current_tenant()`; repository call đều có `tenantId`; `CrmRlsIntegrationTest` 6/6 + `UnifiedSchemaRlsTest` 11/11 |
| D2 | Data scope áp cho mọi endpoint đọc/ghi dữ liệu nghiệp vụ | **KHÔNG ĐẠT** | **`IR-01` (High):** `/api/v1/crm/audit/approvals`, `/field-diffs`, `/lineage`, `/entities/{type}/{id}`, `/export`, `/export/{token}` không áp data scope (`CrmAuditQueryService.java:84` inject `dataScope` không dùng; dòng 143–400 chỉ `tenantId`); vai trò `SALES_MANAGER`/`BRANCH_MANAGER`/`AR_ACCOUNTANT` có `crm:audit:read` (`CrmRolePermissionMatrix.java:192,194-200,225`; `CrmAuditResource.java:43,69,95,106,116,124`) |
| D3 | Workflow DOA/SoD gán task cho đúng vai trò trong ma trận (CFO/AR_ACCOUNTANT/CRM_ADMIN/BRANCH_MANAGER/SALES_MANAGER) | **KHÔNG ĐẠT** | **`IR-02` (Medium):** `CrmWorkflowSupport.APPROVER_ROLES` (dòng 43–51) map CREDIT_OVERRIDE/CREDIT_LIMIT_CHANGE/CONTRACT_APPROVAL/PAYMENT_REVERSAL→CFO, CUSTOMER_MERGE→CRM_ADMIN, RMA_APPROVAL→BRANCH_MANAGER, DISCOUNT_APPROVAL/OWNER_REASSIGN→SALES_MANAGER; nhưng `CrmContextSupport.roleUsers` (dòng 301–316) chỉ lấy manager trực tiếp của owner cho SALES_MANAGER/BRANCH_MANAGER, còn CFO/CRM_ADMIN/AR_ACCOUNTANT hoặc rỗng → `tenantAdminUserIds()` = chỉ user role `TENANT_ADMIN` (`IamDirectoryPortImpl.java:73-85`); `WorkflowEngineService.act` (dòng 156–167) từ chối 403 `WORKFLOW_TASK_NOT_ASSIGNEE` nếu actor không nằm trong assignees/candidates → user giữ role CFO/CRM_ADMIN/AR_ACCOUNTANT/BRANCH_MANAGER thực tế không duyệt được task |
| D4 | SoD chặn tự duyệt/maker-checker | **ĐẠT** | `CrmSodGuard` 4 hàm + gọi tại quotation/contract/receivable/RMA/account merge (có AR mở)/reassign/credit limit; `WorkflowEngineService.java:164-167` chặn initiator; TR §6.2 SoD 18/18; `CrmSodGuardIntegrationTest` 5/5 |
| D5 | Audit 4 tầng bất biến + hiển thị Drawer Audit & Lineage | **ĐẠT CÓ GHI CHÚ** | 7 bảng append-only trigger + grant; `CrmAuditApiIntegrationTest` 3/3; drawer `?drawer=audit&auditTab=approval|diff|lineage`; **nhưng** dữ liệu audit trả cho role scoped đang vượt scope (`IR-01`) |
| D6 | Kiểm toán viên (AUDITOR) chỉ đọc/export, không tạo/sửa/xóa | **ĐẠT** | `CrmSodGuard.requireNotAuditor`; `CrmRolePermissionMatrix` AUDITOR chỉ có `:read` + `receivable:export`/`report:export`; QA `perm.auditor.create-lead` 403, `document.render.auditor-blocked` 403 (`.tmp/qa-s14-r2/api-retest.mjs:143,606-608`); `CrmAuditApiIntegrationTest` kiểm auditor write 403 |

### 3.5. Nhóm E — Deviation, Trạng Thái, Owner & Đóng Sprint

| # | Tiêu chí | Kết quả | Bằng chứng / ghi chú |
| :---: | :--- | :---: | :--- |
| E1 | Sai lệch thiết kế 05–06 1.2 vs code được ghi rõ, có owner/đích | **ĐẠT** | DES-API §5.17, DES-ARCH §11, DES-DB, DES-UI §2.4/§8.3, TRACE §7 ghi: additive `downloadUrl`/`templateCode`/`POST /settings/duplicate-rules` (B4), CSV-only export, contract assumptions (`price-lists` không `q`, `receivables-aging` bỏ `aging_bucket`, `UpdateLeadRequest` không `status`, `note` chỉ submit/accept/convert quotation), route `DEV-S14-ROUTE-01`, B3/B5, `BUG-815`, `source_module` `doctpl.*`; các mục B3/B4/B5/route/XLSX vẫn Pending Owner/Architect; `TASK-816`/`BUG-824` đã đóng |
| E2 | Not Run được ghi trung thực, không Pass khống | **ĐẠT CÓ GHI CHÚ** | TR §8: XLSX export (deviation CSV-only), DOCX/HTML & VietQR visual, browser regression sâu 10 module cũ (chỉ smoke 13 màn), cross-tenant UI browser, thiết bị Ionic thật, SMTP thật (mail mock); TR ghi `Not Run` rõ, không gán Pass cho Not Run; **tuy nhiên** QA không ghi nhận lỗi truncate `<h1>` mobile (`IR-04`) |
| E3 | Owner acceptance | **PENDING — "Chưa nghiệm thu" lần 2** | `REV-S14-003` 1.5 (lần 2, AskUserQuestion phiên chính 2026-12-23, sau khi xem tóm tắt TR 1.2 + UG 1.1); reviewer không ký thay; **không ghi Owner acceptance** |
| E4 | Sprint 14 chưa Closed; `FEAT-88` chưa Done | **ĐẠT** | `FEAT-88` 1.18 ghi "QA Pass — PM Gate DoD PASS; closure Pending"; `REV-S14-003` 1.5 "PASS QA — CHỜ CLOSURE"; không có file nào ghi Closed |

---

## 4. Findings (Phân Loại Critical / High / Medium / Low)

### 4.1. Tổng hợp

| Mức độ | Số lượng | ID |
| :--- | :---: | :--- |
| Critical | **0** | — |
| High | **1** | `IR-01` |
| Medium | **1** | `IR-02` |
| Low | **4** | `IR-03`, `IR-04`, `IR-05`, `IR-06` |

### 4.2. Chi tiết

#### IR-01 — [High] API Audit không áp Data Scope: vai trò scoped đọc/export được audit ngoài team/branch

- **Vùng:** Bảo mật / Data scope / Audit — `AC-01`, `AC-16` (tinh thần "tôn trọng Data Scope"), `AC-21` (Drawer Audit & Lineage), `DES-API-S14-001` §1.5, `ADR-S14-001` §4.
- **File / dòng:**
  - `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/CrmAuditQueryService.java:84` — `@Inject CrmDataScopeService dataScope;` **không được tham chiếu ở bất kỳ dòng nào khác** trong file (grep `dataScope` chỉ ra dòng 84).
  - Cùng file: `approvalHistory` dòng 143 (query `approvals.find("tenantId = ?1", tenantId)` dòng 158), `fieldDiffs` dòng 185 (dòng 197), `lineage` dòng 224 (`buildLineage` dòng 340 `lineageEdges.find("tenantId = ?1", tenantId)`), `entityBundle` dòng 232 (dòng 238–246), `export` dòng 253 (dòng 267, 277, 286), `download` dòng 321 (trả nội dung token không kiểm tra scope/actor).
  - `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/resource/CrmAuditResource.java:43,69,95,106,116,124` — cả 6 endpoint chỉ có `@RequirePermission("crm:audit:read")`, không có kiểm tra scope.
  - `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/bootstrap/CrmRolePermissionMatrix.java:192` (`SALES_MANAGER` có `crm:audit:read`, scope `TEAM`), `194-200` (`BRANCH_MANAGER` kế thừa, scope `BRANCH`), `225` (`AR_ACCOUNTANT` có `crm:audit:read`, scope `BRANCH` mặc định).
  - `docs/sprints/sprint_14_plugin_crm/06_designs/api/01_DES-API-S14-001_crm_api_design.md:126-128` — `SALES_MANAGER` "TEAM (... không xuyên chi nhánh)", `BRANCH_MANAGER` "BRANCH (... không xuyên chi nhánh)", `AR_ACCOUNTANT` "BRANCH mặc định".
  - `docs/sprints/sprint_14_plugin_crm/04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md:104` — AC-01: "0 rò rỉ dữ liệu chéo tenant/scope".
- **Mô tả:** Toàn bộ 6 phương thức truy vấn/export audit chỉ lọc theo `tenantId` (và filter tùy chọn của người gọi). `CrmDataScopeService` đã được inject vào `CrmAuditQueryService` nhưng là dead code — cho thấy ý định áp scope đã có nhưng chưa triển khai. Hệ quả: người dùng có `crm:audit:read` nhưng scope hẹp (`SALES_MANAGER` TEAM, `BRANCH_MANAGER` BRANCH, `AR_ACCOUNTANT` BRANCH) có thể:
  1. Liệt kê approval history và field diffs của mọi thực thể trong tenant (kể cả ngoài team/branch) qua `GET /api/v1/crm/audit/approvals`, `/field-diffs`.
  2. Xem lineage graph và entity bundle (`/lineage`, `/entities/{type}/{id}`) của bản ghi ngoài scope — kể cả tên/mã khách hàng, giá trị diff nhạy cảm (hạn mức, giá, owner, referrer).
  3. Export CSV toàn bộ audit (tối đa `crm.export.max-rows`, mặc định 20000 dòng) và tải lại qua token (`/export`, `/export/{token}`); token lưu Redis theo `tenantId:token` không gắn `actorId`/scope, nên bất kỳ ai có token trong cùng tenant đều tải được.
  Đây là rò rỉ dữ liệu chéo scope trong nội bộ tenant, vi phạm trực tiếp AC-01 và ma trận phân quyền §1.5; chỉ không vượt được ranh giới tenant nhờ RLS.
- **Bằng chứng QA bỏ sót:** `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/CrmAuditApiIntegrationTest.java` chỉ dùng `allPerms()` (admin) và `asRole(auditor, "AUDITOR")` (scope ALL) cho các test audit/export (dòng 34–206, 271–300); không có test nào gọi `/crm/audit/*` bằng `SALES_MANAGER`/`BRANCH_MANAGER`/`AR_ACCOUNTANT`. `.tmp/qa-s14-r2/api-retest.mjs:147-148` chỉ export bằng `tokens.auditor`; `:366-368` gọi `/crm/audit/field-diffs` bằng `A` (admin). TR §6.2 dòng 795 ghi data scope 15/15 nhưng chỉ cho lead/account/order/ticket; TR §2 dòng 107 (AC-01) ghi "API scope 11 user/9 role" không bao gồm `/crm/audit/*`.
- **Đề xuất:**
  1. Áp `dataScope` trong cả 6 phương thức: với approval/diff/lineage/entity bundle phải xác định thực thể thuộc scope của caller (owner/branch/team của entity tương ứng) trước khi trả dữ liệu — ngoài scope trả 404/403 theo chuẩn (hoặc lọc 0 dòng); với `export` lọc ngay khi sinh CSV; với `download` lưu kèm `actorId` + scope snapshot và kiểm tra lại khi tải (hoặc chỉ cho chính actor đã tạo token tải).
  2. Thêm integration test trên PostgreSQL/Redis thật cho `SALES_MANAGER`, `BRANCH_MANAGER`, `AR_ACCOUNTANT`: đọc/export audit ngoài scope phải bị chặn/lọc; trong scope vẫn 200.
  3. Cập nhật `TR-S14-001` (version mới, giữ lịch sử) + `AC-01` evidence; xác nhận với Architect scope mong đợi cho `AR_ACCOUNTANT` (BRANCH mặc định nhưng có thể được cấp ALL) và `CFO`/`AUDITOR` (ALL).
- **Owner / đích:** `sdlc-developer` (fix) + `sdlc-architect` (chốt semantics scope cho audit theo role) + `sdlc-qa` (retest + cập nhật TR canonical). **Đích: bắt buộc xử lý trước khi đóng Sprint 14 / trước khi independent review có thể PASS.**

#### IR-02 — [Medium] Gán người duyệt workflow theo vai trò không tới được user giữ role thực tế (CFO, AR_ACCOUNTANT, CRM_ADMIN, BRANCH_MANAGER)

- **Vùng:** Workflow / DOA / Ma trận vai trò — `AC-21` ("ma trận DOA/SoD phản ánh đủ vai trò CFO/Kế toán trưởng, Quản lý Chi nhánh, Kiểm toán"), `AC-28`, `DES-API-S14-001` §1.5, `UG-S14-CRM-001` §2/§3.4/§3.6.
- **File / dòng:**
  - `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/CrmWorkflowSupport.java:43-51` — `APPROVER_ROLES`: `DISCOUNT_APPROVAL→SALES_MANAGER`, `CREDIT_OVERRIDE→CFO`, `RMA_APPROVAL→BRANCH_MANAGER`, `CONTRACT_APPROVAL→CFO`, `PAYMENT_REVERSAL→CFO`, `CUSTOMER_MERGE→CRM_ADMIN`, `CREDIT_LIMIT_CHANGE→CFO`, `OWNER_REASSIGN→SALES_MANAGER`; dòng 94–97 `ctx.roleUsers(role, ownerEmployeeId)` → context key `role_users_<ROLE>`.
  - `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/CrmContextSupport.java:301-316` — `roleUsers`: chỉ thêm manager trực tiếp của owner khi role là `SALES_MANAGER` hoặc `BRANCH_MANAGER`; nếu `out.isEmpty()` **hoặc** role là `CFO`/`CRM_ADMIN` thì thêm `tenantAdminUserIds()`; các role khác (kể cả `AR_ACCOUNTANT`) không có nhánh nào thêm user giữ role.
  - `src/backend/src/main/java/com/vn9melody/openerp/core/security/IamDirectoryPortImpl.java:73-85` — `listTenantAdmins()` chỉ chọn `r.code = 'TENANT_ADMIN' AND u.status = 'ACTIVE'`.
  - `plugins/workflow/src/main/java/com/vn9melody/openerp/plugins/workflow/service/WorkflowEngineService.java:156-167` — `act()` yêu cầu actor nằm trong `task.assignees()` hoặc `task.candidates()`, nếu không → 403 `WORKFLOW_TASK_NOT_ASSIGNEE`.
  - `plugins/workflow/src/main/java/com/vn9melody/openerp/plugins/workflow/api/WorkflowCrmDefinitions.java:39-44` — 8 định nghĩa dùng `assignment.kind = ROLE` theo đúng map trên; `resolveAssignees` đọc `role_users_<ROLE>` từ context (dòng 376–379).
- **Mô tả:** Task duyệt được giao qua danh sách `role_users_<ROLE>`. Với `CFO`, `CRM_ADMIN`, `AR_ACCOUNTANT` (và mọi role không có manager trực tiếp), danh sách này chỉ gồm user giữ role hệ thống `TENANT_ADMIN`; user thật giữ role nghiệp vụ `CFO`/`CRM_ADMIN`/`AR_ACCOUNTANT`/`BRANCH_MANAGER` (được seed trong `CrmRolePermissionMatrix`) không phải assignee/candidate nên khi bấm duyệt nhận 403 `WORKFLOW_TASK_NOT_ASSIGNEE`, dù ma trận phân quyền và User Guide ghi rõ:
  - `CFO` duyệt cuối chiết khấu, hợp đồng, Credit Override, RMA, hoàn tiền (`UG` dòng 62, 148, 192, 221);
  - `AR_ACCOUNTANT` duyệt Credit Override (`UG` dòng 61, 170);
  - `BRANCH_MANAGER` duyệt hợp đồng/RMA (`UG` dòng 81, 221; DES-API dòng 127);
  - `CRM_ADMIN` xử lý `CUSTOMER_MERGE` (DES-API dòng 132; `APPROVER_ROLES` dòng 47).
  - Ngoài ra `SALES_MANAGER`/`BRANCH_MANAGER` chỉ resolve theo `managerEmployeeId` của owner; nếu owner không có manager hoặc manager không giữ permission duyệt, task rơi về `TENANT_ADMIN` chứ không tìm các user giữ role trong team/branch. `TENANT_OWNER` (nếu khác `TENANT_ADMIN`) cũng không nằm trong `listTenantAdmins()`.
  Hệ quả: trong tenant thật nơi CFO/CRM_ADMIN/AR_ACCOUNTANT/BRANCH_MANAGER là user riêng (không phải TENANT_ADMIN), các luồng duyệt không thể hoàn tất bởi đúng vai trò được ma trận chỉ định; việc duyệt dồn về tenant admin, làm suy yếu ma trận DOA và có thể chặn nghiệp vụ nếu tenant admin là maker/owner hoặc không có mặt. Đây không phải lỗ hổng bypass (SoD/self-approval vẫn chặn), mà là lỗi ánh xạ vai trò chức năng.
- **Bằng chứng QA bỏ sót:** QA chỉ duyệt thành công bằng `salesmgr` (owner emp14 có manager là empSalesMgr — `.tmp/qa-s14-r2/api-retest.mjs:157-188`) và bằng `admin2` (`TENANT_ADMIN`, dòng 234–238); user `qa-s14-cfo@example.com` (role `CFO`, tenant role `MEMBER`) và `qa-s14-crmadmin@example.com` (role `CRM_ADMIN`, `MEMBER`) chưa bao giờ được dùng làm người duyệt (`.tmp/qa-s14/setup-tenant.mjs:23,26`; TR §0 dòng 39, 42; TR §6.2 dòng 795). Không có test nào cho thấy `cfo`/`crmadmin`/`ar` duyệt được task.
- **Đề xuất:**
  1. Bổ sung vào Core IAM directory port một truy vấn tenant-scoped `listUsersByRole(roleCode)` (hoặc tương đương) để `roleUsers` lấy đúng user đang giữ role `CFO`/`AR_ACCOUNTANT`/`CRM_ADMIN`/`BRANCH_MANAGER`/`SALES_MANAGER`; với `SALES_MANAGER`/`BRANCH_MANAGER` hợp nhất thêm manager của owner và (tùy thiết kế) manager trong branch/team; fallback `TENANT_ADMIN`/`TENANT_OWNER` chỉ khi không có user giữ role.
  2. Test trên PostgreSQL/Redis thật: mỗi định nghĩa trong 8 workflow CRM được duyệt bởi user giữ đúng role (CFO, AR_ACCOUNTANT, BRANCH_MANAGER, CRM_ADMIN, SALES_MANAGER); kiểm cả trường hợp owner không có manager.
  3. Nếu Architect/Owner muốn giữ thiết kế "chỉ tenant admin duyệt thay", phải ghi thành deviation rõ ràng trong `DES-API`/`DES-ARCH`/`UG`/TR — hiện tài liệu đang ghi ngược lại.
- **Owner / đích:** `sdlc-developer` + `sdlc-architect` (contract Core IAM) + `sdlc-qa`; **đích: trước khi đóng Sprint 14** (hoặc deviation có văn bản Owner/Architect).

#### IR-03 — [Low] Tài liệu guide 1.1 còn tên event cũ `doctpl.output.rendered` và 1 câu lặp lỗi

- **Vùng:** Đồng bộ tài liệu (3 bộ guide vs code/TR 1.2).
- **File / dòng:**
  - `docs/07_deployment_guides/crm_deployment_guide.md:162` — "outbox `doctpl.email.sent`/`doctpl.output.rendered` ghi đúng `source_module='document-template'`".
  - `docs/08_developer_guides/crm_developer_guide.md:145` — "`CrmOutboxIdempotencyIntegrationTest` 4/4 (`supports()`/`handle()` event `doctpl.email.sent`/`doctpl.output.rendered` idempotent...)".
  - `docs/08_developer_guides/crm_developer_guide.md:154` — lặp lại `doctpl.output.rendered`.
  - `docs/07_deployment_guides/crm_deployment_guide.md:134` — cuối dòng bị lặp/lỗi: "...policy.sset cũ có thể cần hard-refresh 1 lần sau đổi policy."
- **Mô tả:** Tên event thật trong code và TR 1.2 là **`doctpl.output.issued`** (`CrmDoctplEventHandler.java:25`, `OutputService.java:245`, `ModuleRegistry.java:503`; `CrmOutboxIdempotencyIntegrationTest.java:32,311`); chính `ADR-S14-002` 1.2 (dòng 443) và `DES-API` 1.2 (dòng 581) đã ghi chú "tên thật ... là `doctpl.output.issued` (không phải `doctpl.output.rendered`)". Các dòng guide trên là văn bản sót lại từ bản trước, gây sai lệch cho người vận hành/dev khi tra event; câu ở dòng 134 là lỗi biên tập.
- **Đề xuất:** sửa 3 dòng thành `doctpl.output.issued`, xóa câu lặp dòng 134; ghi update version guide (1.1 → 1.2 hoặc update nhỏ, giữ lịch sử); chạy lại `check-docs.mjs`.
- **Owner / đích:** `sdlc-pm`/docs owner; Low, không chặn.

#### IR-04 — [Low] Tiêu đề `<h1>` trên mobile `390×844` bị cắt "KHÁCH H..." trong evidence; QA chưa ghi nhận

- **Vùng:** UI/UX mobile (`AC-30` Screen Header, `ui_ux_standards` — header không cắt nội dung khi không có affordance).
- **File / dòng:**
  - `src/frontend/shared/components/page-header/page-header.component.html:10` — `<h1 ... class="min-w-0 truncate text-sm font-semibold uppercase tracking-wider leading-5 text-ink">`.
  - Evidence: `docs/sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-23-r2/vp-390x844-leads.png` và `vp-390x844-filters-open.png` — tiêu đề hiển thị "KHÁCH H..." (bị cắt bằng ellipsis).
  - TR §4.11 (dòng 171) chỉ kiểm `h1=1`, không ghi nhận truncate; TR §8 không có mục này.
- **Mô tả:** Ở viewport `390×844`, khi filter/actions chiếm chỗ, `<h1>` "Khách hàng" (uppercase + tracking-wider) bị `truncate` cắt còn "KHÁCH H...". Ảnh evidence chứng minh điều này nhưng TR/QA không ghi nhận. Ảnh hưởng thấp (không ảnh hưởng chức năng, không `console.error`, touch target vẫn đạt), nhưng là lỗi hiển thị tiêu đề màn trên mobile và lệch kỳ vọng "header/filter/form căn chỉnh trên mobile" của AC-30.
- **Đề xuất:** trên mobile cho phép wrap hoặc giảm `tracking`/dùng `line-clamp` có chủ đích, hoặc rút gọn nhãn theo i18n; ghi nhận vào TR §8/§4.11 và chụp lại 2 ảnh khi retest.
- **Owner / đích:** `sdlc-developer`/shared UI owner + `sdlc-qa`; Low.

#### IR-05 — [Low — quan sát] Account merge chỉ áp SoD/workflow khi nguồn có công nợ mở; AC-21 diễn đạt rộng hơn thiết kế

- **Vùng:** SoD / `AC-21` / `DES-API` dòng 288.
- **File / dòng:**
  - `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/CrmAccountService.java:700-724` — chỉ khi `sourceOpen.signum() > 0 && approvedLink == null` mới gọi `sod.requireActorNotOwner(...)` (owner/creator của source và target) và mở workflow `crm.customer_merge`; nếu không có công nợ mở thì gọi thẳng `performMerge(...)` (dòng 726–727).
  - `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/CrmAccountApiIntegrationTest.java:364-455` — test ghi nhận "immediate merge" và "merge with open receivable -> SoD then workflow".
  - `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/bootstrap/CrmRolePermissionMatrix.java:80` — `crm:account:merge` chỉ nằm trong danh sách all-permissions (không có trong role list của SALES_REP/SALES_MANAGER/BRANCH_MANAGER/AR_ACCOUNTANT; chỉ `CRM_ADMIN`/`TENANT_ADMIN`/`TENANT_OWNER` có qua all-63).
  - `docs/sprints/sprint_14_plugin_crm/06_designs/api/01_DES-API-S14-001_crm_api_design.md:288` — "không tự gộp nếu có công nợ mở khi chưa duyệt".
  - `docs/sprints/sprint_14_plugin_crm/04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md:124` — AC-21: "chặn `Sales Rep` tự duyệt chiết khấu vượt khung, `Credit Override`, `Customer Merge/Reassign` và thay đổi `Credit Limit` / Đảo Phiếu Thu một mắt với `403 SOD_VIOLATION`".
- **Mô tả:** Code khớp thiết kế DES-API (chỉ bắt workflow/SoD khi có công nợ mở), nhưng AC-21 diễn đạt "Customer Merge/Reassign" không kèm điều kiện công nợ mở; với quyền `crm:account:merge` chỉ thuộc nhóm admin/CRM_ADMIN nên rủi ro thấp. Đây là quan sát về tính nhất quán văn bản AC/design, không phải lỗi chức năng.
- **Đề xuất:** Architect/BA ghi rõ điều kiện "có công nợ mở" vào AC-21/TRACE/UG, hoặc cân nhắc luôn yêu cầu SoD/workflow cho mọi lần merge để khớp câu chữ AC-21; nếu đổi code thì bổ sung test.
- **Owner / đích:** `sdlc-architect`/`sdlc-ba` (quyết định văn bản) + `sdlc-developer` nếu đổi hành vi; Low.

#### IR-06 — [Low — quan sát/deviation] `index.html` + `styles.css` của host dist khác image/served dist (served == image 100%)

- **Vùng:** `AC-33` Static Cache, Build-Token & Served==Local.
- **File / dòng / số liệu:**
  - Host working-tree `src/frontend/web/dist/web/browser/index.html`: md5 `357baee8475cf57386d0a38baaa3dca1`, build-token `87d8c2df8df42cf7`.
  - Served/image `.tmp/qa-s14-r2/image-dist/index.html`: md5 `da61048471c7987d2db93934045b845e`, build-token `c7c511cb9cb9192e`.
  - `modules/crm/styles.css`: host `fe230d5f521301d02223a3533d35b1bf` vs served/image `9f1e7df1d11a3b664b0d6ecb69e0444c`.
  - 11/11 `modules/*/main.js` + CRM `i18n/{vi,en}.json`: host == image == served (ví dụ `crm/main.js` `4ef308c2d58b83d1d9ecfa5da7fac4e0`).
  - TR §8 ghi: host token `87d8c2df8df42cf7` khác image/served `c7c511cb9cb9192e` do Tailwind quét từ git root (`hostOnlySelectors=80`, `imageOnlySelectors=0`); served == image 100%.
- **Mô tả:** AC-33 nói "md5 `/index.html` served == local dist". Thực tế served khớp **image dist** (bản build trong container) nhưng không khớp `dist` trên host working tree. QA đã ghi deviation; không có ảnh hưởng chức năng (bundle served tự nhất quán, token khớp meta/`?v=`, không có selector chỉ có trong image). Rủi ro là gây nhầm lẫn khi đối chiếu host dist trực tiếp.
- **Đề xuất:** cố định phạm vi quét Tailwind trong `scripts/build-web-sme.mjs` để host dist == image dist, hoặc ghi chú rõ trong TR/UG rằng "local dist" trong AC-33 được hiểu là dist của image build; giữ bằng chứng served == image.
- **Owner / đích:** `sdlc-developer` (build script) / `sdlc-qa`; Low.

---

## 5. Đối Soát 34 AC (`CONF-S14-001` 3.0 ↔ `TR-S14-001` 1.2 ↔ Code/Evidence)

Cột "Đối chiếu độc lập": **ĐẠT** = reviewer xác nhận; **KHÔNG ĐẠT** = có lỗi mở; **ĐẠT CÓ GHI CHÚ** = đạt nhưng có finding/deviation/Not Run.

| AC | Chủ đề | TR 1.2 | Đối chiếu độc lập | Ghi chú của reviewer |
| :--- | :--- | :---: | :---: | :--- |
| AC-01 | Multi-Tenant & Data Scope | Pass | **KHÔNG ĐẠT** | `IR-01` (High): audit API không lọc data scope cho `SALES_MANAGER`/`BRANCH_MANAGER`/`AR_ACCOUNTANT`; các mảng khác (RLS, lead/account/order/ticket/report) đạt |
| AC-02 | Ranh giới & Entity Registry | Pass | ĐẠT | Module #11 `com.vn9melody.openerp.plugins.crm.`, `@RegisterEntity(moduleKey="crm")`, 41 bảng; boundary test pass |
| AC-03 | Lead & Duplicate Guard | Pass | ĐẠT | `CrmLeadService` (validate, duplicate WARN/BLOCK, routing); `CrmLeadApiIntegrationTest`; TR §2 |
| AC-04 | Convert Lead 3-trong-1 | Pass | ĐẠT | `CrmLeadService.convert` tạo/gộp Account + Contact + Opportunity trong transaction, chuyển activity, lead `CONVERTED`, lineage |
| AC-05 | Customer 360 & Contacts | Pass | ĐẠT | `CrmCustomerDetailService` + 6 tab nested route; `CrmAccountService` contacts/addresses; TR F-02 |
| AC-06 | Pipeline Kanban & Guardrails | Pass | ĐẠT | `CrmOpportunityService` guardrails, lost reason bắt buộc, weighted amount; kanban board + context menu; TR F-03 |
| AC-07 | Bảng giá & Báo giá Versioning | Pass | ĐẠT | `CrmQuotationService` versioning (revise → version mới, bản cũ `SUPERSEDED`); `CrmQuotationApiIntegrationTest` |
| AC-08 | Duyệt Chiết khấu `workflow` | Pass | ĐẠT CÓ GHI CHÚ | Luồng duyệt + SoD chạy; nhưng gán người duyệt theo role CFO/AR_ACCOUNTANT chưa tới user giữ role (`IR-02`) |
| AC-09 | Sales Order & Kho (`inventory`) | Pass | ĐẠT CÓ GHI CHÚ | Reserve/confirm/delivery in-process JTA; `BUG-815` Medium Open-Deferred (kho `bin_mode=SIMPLE`, workaround `NONE`); `CrmSalesOrderApiIntegrationTest`, `InventoryInProcessApiIntegrationTest` |
| AC-10 | Hạn mức Công nợ & Concurrency | Pass | ĐẠT | `CrmCreditSupport` khóa dòng + snapshot; `CrmCreditConcurrencyIntegrationTest` 5 đồng thời → 1 thành công/4 lỗi 422, pending 600000, remaining 400000 |
| AC-11 | Hủy Đơn Nhả Giữ Hàng An Toàn | Pass | ĐẠT | `CrmSalesOrderService.cancel` chặn đơn đã giao, nhả reservation, giảm pending; backorder không giữ ảo |
| AC-12 | Hợp đồng & Milestones | Pass | ĐẠT | `CrmContractService` + milestones/orders subresource; TR F-04 |
| AC-13 | Phiếu Thu, AR Ledger & Tuổi nợ | Pass | ĐẠT | `CrmReceivableService` receipts/allocation/reversal, append-only ADJUSTMENT, aging 5 rổ; `CrmContractArApiIntegrationTest`, `CrmAppendOnlyIntegrationTest` |
| AC-14 | Đổi / Trả Hàng (`RMA`) Khép Kín | Pass | ĐẠT | `CrmRmaService` cap, state machine, `RETURN_IN` qua `InventoryVoucherApi`, settle; `CrmRmaApiIntegrationTest` |
| AC-15 | Ticket `SLA` & Tạm Dừng | Pass | ĐẠT | `CrmTicketService` SLA pause/resume `WAITING_CUSTOMER`; `CrmSlaService` cảnh báo 75%/100% qua event |
| AC-16 | Báo cáo & Thống kê Kinh doanh | Pass | ĐẠT | `CrmReportService` funnel/forecast/win-loss/sales/aging/CSAT/tickets-SLA đều dùng `dataScope.inScope`; export CSV scope-respecting; `CrmReportApiIntegrationTest`; lưu ý: audit export không thuộc báo cáo KD nhưng vẫn hở scope (`IR-01`) |
| AC-17 | API Contract & Code Quality | Pass | ĐẠT | 4 khuôn mẫu, `code` UPPER_SNAKE_CASE, `ResponseKey`, DTO record, `@JsonProperty`, 400 enum sai, không 500; `CrmApiContractIntegrationTest` |
| AC-18 | Data View, Sticky Table & Context Menu | Pass | ĐẠT | `crm-data-view`: filter/sort/columns/order/size (mặc định 100, options 20/50/100/200), sticky thead + footer cố định, context menu chuột phải + fallback mobile; TR viewports 169/169 |
| AC-19 | Anti-Modal, Route-State, i18n & Zero-Emoji | Pass | ĐẠT | Nested routes, stacked drawers `?drawer=`, i18n vi/en cân bằng, 0 literal tiếng Việt, 0 emoji; TR §6.5 |
| AC-20 | Kiểm thử Thực dụng & Dual-Mode QA | Pass | ĐẠT CÓ GHI CHÚ | 143 test PostgreSQL/Redis thật (không H2/mock), browser Dual-Mode 84/84, 83 ảnh mới unique; Not Run: XLSX, DOCX/HTML & VietQR visual, regression sâu 10 module cũ, cross-tenant UI browser, Ionic thật, SMTP thật (TR §8) |
| AC-21 | Phê duyệt `SoD` & Lưu vết CRM 4 Tầng | Pass | ĐẠT CÓ GHI CHÚ | SoD + audit 4 tầng bất biến đạt; **`IR-02`** (workflow role assignment không tới CFO/AR_ACCOUNTANT/CRM_ADMIN/BRANCH_MANAGER), **`IR-01`** (audit drawer đọc vượt scope), **`IR-05`** (merge không AR mở đi thẳng — đúng DES-API nhưng AC-21 chữ rộng hơn) |
| AC-22 | Tích hợp Dynamic Form Builder (module `form`) | Pass | ĐẠT CÓ GHI CHÚ | `FormDefinitionQueryApi` 3-tier; B3: `SYSTEM` tier chưa có global cross-tenant row (Pending Owner/Architect, đạt qua TENANT/BRANCH + system locked fields + snapshot) |
| AC-23 | Kết xuất Báo giá, Hợp đồng, `VietQR` & Email | Pass | ĐẠT CÓ GHI CHÚ | PDF 4 loại glyph 11/11 + watermark server-side + signed URL 200/401/403/404/410 + email/outbox/timeline idempotent; Not Run: DOCX/HTML & VietQR visual; `downloadUrl`/`templateCode` additive đã đồng bộ DES-API 1.2 |
| AC-24 | Module #11 in-process & Lifecycle | Pass | ĐẠT | `ModuleKey.CRM`, `ModuleRegistry` 11 module, 157 module permission (94+63), `/modules/crm/main.js`, manifest lọc ACTIVE + permission, tắt module → 403 `MODULE_DISABLED_FOR_TENANT`, bật lại còn dữ liệu; toggle 8/8 |
| AC-25 | Direct Sales Path (Q1) & Pre-order/Backorder (Q5) | Pass | ĐẠT | Q1: direct path Opportunity/Quotation/SO + audit `DIRECT_SALES_Q1`; Q5: backorder không reserve/không pending ảo, chờ hàng, giữ thật khi hàng về; TR F-03 `SO-00004` |
| AC-26 | RMA Variants (Credit Note / Refund / Exchange / Restocking Fee) | Pass | ĐẠT | 3 hình thức + restocking fee; `CrmRmaApiIntegrationTest` 2/2; RMA-00001/2/3 |
| AC-27 | CSAT Sau Đóng Ticket | Pass | ĐẠT | `CrmTicketService.sendCsat`/`submitCsat` (không double submit, audit), tenant tắt CSAT không gửi/không chặn đóng; TR F-07 |
| AC-28 | Tenant Configuration (US-24) | Pass | ĐẠT CÓ GHI CHÚ | `CrmSettingsService` validate range/enum/json, audit diff, `settings_version`++; `POST /settings/duplicate-rules` additive (B4, Pending Owner/Architect); QA settings 9/9 |
| AC-29 | Context Continuity & Minimal Actions | Pass | ĐẠT | Key `openerp.ctx.v1.crm.<tenantId>.<userId>`, ≤2048 bytes, whitelist, no PII/q; forget dọn URL + memory; TR §4.12 `ctx.*` |
| AC-30 | Screen Header, Info Copy, Filter/Toolbar & Form/Drawer | Pass | ĐẠT CÓ GHI CHÚ | 1 `<h1>`/màn, filter/toolbar/form shared, mobile off-canvas; **`IR-04`** (Low): `<h1>` mobile `390×844` bị cắt "KHÁCH H..." do `truncate` |
| AC-31 | URL-Driven State & Route Alias | Pass | ĐẠT CÓ GHI CHÚ | URL query-driven; route alias `legacyModuleRedirectGuard` rewrite `/apps/*` → `/settings/apps/*` (`DEV-S14-ROUTE-01`, Pending Architect/Core guard); QA routes 38/38 |
| AC-32 | Stable Element ID | Pass | ĐẠT CÓ GHI CHÚ | 22 màn/9076 ID (7646 `crm-*`), 0 trùng, 0 raw key; quan sát snake_case cột/UUID cell (TR §6.5/§8) — ổn định, duy nhất, QA chọn `#id` được |
| AC-33 | Static Cache, Build-Token & Served==Local | Pass | ĐẠT CÓ GHI CHÚ | served == image dist 100%, no-cache/immutable đúng, 1 `Cache-Control`, token `c7c511cb9cb9192e`, 404 module đúng; **`IR-06`** (Low): host dist khác image/served ở `index.html`/`styles.css` (đã ghi deviation TR §8) |
| AC-34 | Referral — Lưu Người Giới Thiệu (chỉ lưu thông tin) | Pass | ĐẠT | `CrmReferrerService` 4 loại, inactive/not-found 422, self-ref 422, out-of-scope 403, fallback "Không còn hiệu lực", audit diff, không bảng/endpoint/công thức hoa hồng, không PII trong outbox; API 14/14 |

**Tổng hợp đối soát độc lập (34 AC):**
- **ĐẠT thuần (22):** `AC-02`, `AC-03`, `AC-04`, `AC-05`, `AC-06`, `AC-07`, `AC-10`, `AC-11`, `AC-12`, `AC-13`, `AC-14`, `AC-15`, `AC-16`, `AC-17`, `AC-18`, `AC-19`, `AC-24`, `AC-25`, `AC-26`, `AC-27`, `AC-29`, `AC-34`.
- **ĐẠT CÓ GHI CHÚ (11):** `AC-08`, `AC-09`, `AC-20`, `AC-21`, `AC-22`, `AC-23`, `AC-28`, `AC-30`, `AC-31`, `AC-32`, `AC-33`.
- **KHÔNG ĐẠT (1):** `AC-01` (`IR-01`, High).

---

## 6. Đánh Giá Bằng Chứng & Chất Lượng QA

### 6.1. Điểm mạnh (đã kiểm chứng lại)

- **Evidence toàn vẹn:** 83 ảnh mới trong `evidence/qa-2026-12-23-r2/`, 83/83 md5 duy nhất, 83/83 được tham chiếu trong `TR-S14-001` 1.2 (166 refs), 0 trùng với 5040 ảnh khác trong `docs/` và 0 trùng với 2 thư mục evidence trước (60 ảnh, 75 ảnh); 35 ảnh User Guide là bản copy nguyên bản của 83 ảnh này; bảng md5 trong TR khớp ảnh thật. Không phát hiện tái sử dụng ảnh cũ.
- **Một TR canonical, lịch sử trung thực:** 1.0 Fail (4 High, 6 Medium, 1 Low) → 1.1 Fail (1 High mới `BUG-823` + 2 AC Fail) → 1.2 Pass (34/34); không xóa/viết đè lịch sử; các bug `BUG-810..825` có file riêng, severity/trạng thái rõ.
- **Backend test thực dụng:** cấu hình test trỏ PostgreSQL/Redis thật, không H2/mock; `CrmTestEnv` migrate Flyway DB riêng; có test concurrency thật (`CrmCreditConcurrencyIntegrationTest`), SoD, append-only, RLS, outbox idempotency, contract in-process với inventory/doctpl/form/workflow/notification.
- **Tài liệu thiết kế 1.2 đồng bộ thực tế:** các điểm additive (`downloadUrl`, `templateCode`, B4), deviation CSV-only, contract assumptions, route `DEV-S14-ROUTE-01`, B3/B5, `BUG-815`, `source_module` `doctpl.*` được ghi rõ ở `DES-API` §5.17, `DES-ARCH` §11, `DES-UI` §2.4/§8.3, `TRACE` §7, `TR` §8; không có "thiết kế ngầm" nào bị bỏ sót lớn.
- **Static cache kiểm chứng trực tiếp được:** served == image dist cho `index.html`, 11/11 `main.js`, `styles.css`, CRM i18n; header `no-cache` đúng, 404 module không SPA fallback, token khớp meta/`?v=`.

### 6.2. Điểm yếu / khoảng trống QA (không nhất thiết là lỗi sản phẩm, nhưng giới hạn độ tin cậy của "Pass")

1. **Khoảng trống phân quyền trong test:** QA test data scope cho lead/account/order/ticket (15/15) và audit chỉ với admin/auditor; **không** test `/crm/audit/*` bằng `SALES_MANAGER`/`BRANCH_MANAGER`/`AR_ACCOUNTANT` → bỏ sót `IR-01` (High). Tương tự, QA duyệt workflow chỉ bằng `salesmgr` (manager của owner) và `admin2` (TENANT_ADMIN); user `cfo`, `crmadmin`, `ar`, `branchmgr` không được test ở vai trò người duyệt → bỏ sót `IR-02` (Medium). Đây là hệ quả của việc test theo "role có quyền" (permission) mà chưa test theo "role thực thi luồng" (assignee/scope).
2. **Not Run (TR §8):** XLSX export (deviation CSV-only, 400 `CRM_INVALID_ENUM`), DOCX/HTML & VietQR visual của AC-23, browser regression sâu 10 module cũ (chỉ smoke 13 màn), cross-tenant UI/RLS trên browser với tenant thứ 2, thiết bị Ionic thật (chỉ emulation Chromium), email SMTP thật (chỉ mail mock `OPENERP_MAIL_MOCK=true`). Các mục này được ghi trung thực là `Not Run`, không gán Pass, nhưng nghĩa là "Pass" hiện chỉ phủ phần đã chạy.
3. **Chất lượng ảnh:** ảnh không có khung đỏ chú thích (QA ghi rõ, không vẽ thêm để giữ bằng chứng thật) — người đọc phải đối chiếu caption; 3 bước User Guide (3.5.2, 3.6.3, 3.7.1) dùng ảnh trạng thái gần nhất, có ghi rõ caption; 15 ảnh thuộc màn không đổi UI được chụp lại từ build mới với hover/focus trung tính để bảo đảm overlap 0 (TR §8) — hợp lệ nhưng cần biết khi đối chiếu.
4. **AC-32:** quan sát snake_case cột/UUID cell trong ID (`crm-lead-list-col-lead_code`, `crm-lead-list-cell-<uuid>-<col>`) — QA đã ghi ở §6.5/§8, không tạo bug; đạt tiêu chí "ổn định, duy nhất, ASCII, chọn bằng `#id`" nhưng không thuần kebab-case ở phần key.
5. **Test timezone:** CRM suite + Core event chạy `-Duser.timezone=UTC` để tránh flake `CrmAuditApiIntegrationTest` (`LocalDate.now()` local vs ngày UTC) — đã ghi rõ TR §6.1/§8; đây là giới hạn của test (test chưa độc lập timezone), không phải lỗi sản phẩm.
6. **Deviation môi trường:** 4 contract harness hardcode và recreate `openerp_test_s14_807_{doctpl,form,workflow,notification}`; Redis `/6`/`/15` bận nên dùng `/4`/`/5`; các DB protected khác không bị drop/migrate lại (TR §6.1/§8). Chấp nhận được nhưng là deviation so với work order.
7. **Mobile title truncation:** ảnh `vp-390x844-leads.png`/`vp-390x844-filters-open.png` cho thấy `<h1>` bị cắt nhưng TR không ghi → QA chưa quét đủ tiêu chí "title không bị cắt" (`IR-04`).
8. **Giới hạn của reviewer:** reviewer không chạy lại test/browser/API nên không thể xác nhận độc lập các con số 143/143, 84/84, 169/169, 9076 ID, 136/136 API; các con số này được đối chiếu chéo với log/artifact QA ở chế độ chỉ đọc và với mã nguồn, không phải chạy lại.

---

## 7. Deviation, Not Run & Rủi Ro Còn Lại

### 7.1. Deviation / Not Run đã ghi nhận (giữ nguyên từ TR 1.2 + REV-S14-003 1.5)

- **`BUG-815` (Medium) Open — Deferred:** kho `bin_mode=SIMPLE` không trừ bin khi reserve; workaround `bin_mode=NONE`; owner `sdlc-developer`; đích Sprint 15 backlog + Architect.
- **`DEV-S14-ROUTE-01`:** Core `legacyModuleRedirectGuard` rewrite `/apps/crm*` → `/settings/apps/crm*`; Settings `/settings/apps/crm/settings` (alias `/apps/crm/settings`); owner Architect/Core guard (backlog).
- **Export CSV-only:** `XLSX` → 400 `CRM_INVALID_ENUM` (DES-API §5.13 ghi `XLSX/CSV` → deviation/backlog Architect/BA).
- **B3/B4/B5 Pending Owner/Architect:** (B3) form `SYSTEM` tier chưa có global cross-tenant row; (B4) `POST /api/v1/crm/settings/duplicate-rules` additive ngoài DES-API §5.14; (B5) Core `ModuleAccessFilter`/`tenant_modules` thật + RLS seeder global role. Đã đóng: `source_module` `doctpl.*` → `document-template` (`TASK-816`, `BUG-824` Verified).
- **Contract assumptions:** `GET /price-lists` chưa có `q`; `/reports/receivables-aging` bỏ qua `aging_bucket`; `note` chỉ có ở submit/accept/convert quotation; `UpdateLeadRequest` không đổi `status`; bundle CRM warning `900 kB` (error `1.5 MB` đạt).
- **Not Run:** XLSX export; DOCX/HTML & VietQR visual; deep browser regression 10 module cũ (chỉ smoke 13 màn); cross-tenant UI browser; real Ionic device; real SMTP (mail mock).
- **Deviation ảnh/guide:** không khung đỏ; 3 bước UG dùng ảnh trạng thái gần nhất; AC-32 snake_case cột/UUID cell; 15 ảnh chụp lại từ build mới.
- **Môi trường test:** 4 harness `_807_*` recreate; Redis `/3`,`/10`,`/4`,`/5`; `-Duser.timezone=UTC`; 7 outbox `doctpl.email.sent` + 42 `doctpl.output.issued` lịch sử vẫn `source_module='core'` (không backfill).

### 7.2. Rủi ro còn lại (sau khi cân nhắc findings)

| Rủi ro | Mức | Ghi chú |
| :--- | :---: | :--- |
| Rò rỉ audit chéo scope trong tenant (`IR-01`) | **Cao** | Chặn PASS; cần fix + test trước khi đóng Sprint |
| Workflow không duyệt được bởi đúng role nghiệp vụ (`IR-02`) | **Trung bình** | Ảnh hưởng vận hành DOA; chưa bypass SoD nhưng sai ma trận role; cần fix hoặc deviation có văn bản |
| `BUG-815` bin-aware reservation | Trung bình | Đã defer Sprint 15, workaround `NONE` |
| Hồi quy UI 10 module cũ do sửa shared components | Thấp–trung bình | Chỉ smoke 13 màn; chưa chạy matrix UI đầy đủ |
| Host dist ≠ image dist (`IR-06`) | Thấp | Đã ghi deviation; served == image 100% |
| Tài liệu guide còn tên event cũ (`IR-03`) | Thấp | Chỉ ảnh hưởng người đọc tài liệu |
| Truncate tiêu đề mobile (`IR-04`) | Thấp | Hiển thị, không chức năng |
| DOCX/HTML, VietQR visual, XLSX chưa kiểm | Thấp | Not Run / deviation; cần Owner/Architect chấp nhận phạm vi |
| Timezone-dependent test | Thấp | Đã chạy UTC; nên sửa test dùng clock cố định trong backlog |

---

## 8. Kết Luận

### 8.1. Verdict

**Kết luận: FAIL independent review.**

- **Lý do:** còn **1 finding High mở (`IR-01`)** — API audit (`/api/v1/crm/audit/*`) không áp Data Scope, cho phép `SALES_MANAGER` (TEAM), `BRANCH_MANAGER` (BRANCH), `AR_ACCOUNTANT` (BRANCH) đọc/export approval history, field diffs, lineage, entity bundle ngoài team/branch trong tenant, vi phạm `AC-01` ("0 rò rỉ dữ liệu chéo tenant/scope") và `DES-API-S14-001` §1.5. Theo quy tắc review, còn Critical/High mở → **FAIL**.
- **Ngoài ra:** `IR-02` (Medium — workflow approver resolution không tới CFO/AR_ACCOUNTANT/CRM_ADMIN/BRANCH_MANAGER), `IR-03`/`IR-04`/`IR-05`/`IR-06` (Low — tài liệu, truncate tiêu đề mobile, quan sát merge/AC-21, host dist khác image dist).
- **Critical:** 0.
- **Phần đã đạt (không phủ nhận kết quả QA):** phần lớn ràng buộc kiến trúc, RLS, outbox/idempotency, append-only audit, credit concurrency, SoD, API contract, UI i18n/ID/URL-state/context/table, static cache served==image, evidence 83 ảnh unique/embedded, một TR canonical và 3 bộ guide đã được reviewer đối chiếu đạt (hoặc đạt có ghi chú); không có dấu hiệu làm giả evidence hay Pass khống.

### 8.2. Điều kiện để independent review chuyển PASS (đề xuất)

1. **Bắt buộc:** sửa `IR-01` — áp data scope cho 6 phương thức audit + `download` gắn actor/scope; thêm test PostgreSQL/Redis thật cho `SALES_MANAGER`/`BRANCH_MANAGER`/`AR_ACCOUNTANT` đọc/export audit ngoài scope (bị chặn/lọc) và trong scope (200); cập nhật `TR-S14-001` version mới (giữ lịch sử 1.0/1.1/1.2) + evidence AC-01.
2. **Nên xử lý trước khi đóng Sprint:** `IR-02` — resolve `role_users_<ROLE>` từ user giữ role thực tế (Core IAM directory port) + test duyệt bằng `cfo`/`ar`/`branchmgr`/`crmadmin`/`salesmgr`; hoặc ghi deviation được Owner/Architect chấp thuận bằng văn bản.
3. **Không chặn:** `IR-03` (sửa 3 dòng guide + câu lặp), `IR-04` (mobile `<h1>` + ghi TR), `IR-05` (làm rõ AC-21/TRACE), `IR-06` (ghi rõ "local dist" = image dist hoặc cố định Tailwind scan scope).

### 8.3. Ghi chú bắt buộc về Owner acceptance & trạng thái Sprint

- **Biên bản này không thay thế Owner acceptance.** Chủ dự án vẫn là người quyết định nghiệm thu; trạng thái hiện tại vẫn là **Pending — "Chưa nghiệm thu" lần 2** (2026-12-23, sau khi đã xem tóm tắt `TR-S14-001` 1.2 + User Guide 1.1); reviewer không ký thay.
- **Sprint 14 chưa Closed**; `FEAT-88` chưa Done; `REV-S14-003` 1.5 là "PASS QA — CHỜ CLOSURE", không phải closure.
- Verdict **FAIL independent review** không làm thay đổi trạng thái QA/PM đã ghi; nó là ý kiến độc lập để PM/Chủ dự án quyết định: fix `IR-01` (+ `IR-02` hoặc deviation có văn bản) → QA retest cập nhật `TR-S14-001` → independent review xem lại → Owner acceptance → closure.
- Reviewer không sửa bất kỳ file nào khác ngoài file này; không commit/push; không reset DB/Redis/container/volume; không in credential.

---

## 9. Lịch Sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-23 | Reviewer độc lập (agent `general-purpose` mới) | Lập biên bản independent review thiết kế + sản phẩm Sprint 14 trên baseline `b9c00a03`; kiểm chứng read-only (check-docs, md5 evidence, curl served==image, đọc mã nguồn/test/tài liệu/artifact QA); 6 findings (`IR-01` High, `IR-02` Medium, `IR-03`–`IR-06` Low; 0 Critical); đối soát 34 AC: 22 ĐẠT / 11 ĐẠT CÓ GHI CHÚ / 1 KHÔNG ĐẠT (`AC-01`); kết luận **FAIL independent review**; giữ nguyên Owner acceptance Pending ("Chưa nghiệm thu" lần 2), Sprint 14 chưa Closed | **FAIL independent review — chờ Dev/Architect fix `IR-01` (+ `IR-02`), QA retest, Owner acceptance** |
