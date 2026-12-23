# [HANDOFF-S14-DEV] Bàn giao Dev `TASK-812` Phase 2C — build 11 module, i18n, test baseline, đóng C-04/template_code/PDF, 3 bộ tài liệu CRM

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S14-DEV / Sprint 14 — `TASK-812` Phase 2C / **1.0** |
| Trạng thái tài liệu | Delivered (Dev handoff) — Draft cho PM/QA review; **không phải** QA Pass, `TR-S14-001`, approval hay closure |
| Trạng thái handoff | **Delivered** — chờ PM/QA `TASK-813` nhận; Accepted/Returned **Pending** |
| Cập nhật / người giao / người nhận | 2026-12-22 / `sdlc-developer` / `sdlc-pm` (điều phối) → `sdlc-qa` (`TASK-813`) |
| Item / input / đọc tiếp | [TASK-812](./TASK-812_crm_build_docs_i18n_handoff.md) · [CONF-S14-001 3.0](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) · [DES-API-S14-001 1.1](../06_designs/api/01_DES-API-S14-001_crm_api_design.md) · [DES-DB-S14-001 1.1](../06_designs/db/01_DES-DB-S14-001_crm_database_design.md) · [DES-UI-S14-001 1.1](../06_designs/ui/01_DES-UI-S14-001_crm_ui_design.md) · [REV-S14-002 1.0](../09_review/02_REV-S14-002_design_gate.md) · đọc tiếp: [TASK-813](./TASK-813_crm_qa_dual_mode_tr_canonical.md) |
| Baseline / môi trường | Nhánh `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb` + working tree Phase 1/2A/2B/2C (**chưa commit/push/PR**); 4 container healthy (`openerp-postgres-primary` PostgreSQL 16, `openerp-redis` Redis 7, `openerp-backend`, `openerp-web`) — **không** reset/rebuild/restart container, DB, Redis hay volume dùng chung; Java 21, Maven 3.9.12, Node 24; credentials đọc từ env/`.env`, không ghi log/tài liệu |

> **Giữ điều kiện Gate DES `REV-S14-002`:** `C-01..C-06` vẫn hiệu lực; independent reviewer **Pending**; `TASK-813` **chưa dispatch**; chưa có `TR-S14-001`/evidence QA. Mọi kết quả "PASS" dưới đây chỉ là lệnh Dev chạy thật trên PostgreSQL 16 + Redis 7 (DB riêng), **không** thay thế QA/independent reviewer/Owner acceptance và **không** đánh Done/Closed thay QA/PM.

---

## 1. Mục tiêu và phạm vi

Thực hiện work order Phase 2C tại [TASK-812 §4A](./TASK-812_crm_build_docs_i18n_handoff.md#4a-work-order-phase-2c--dispatched-sdlc-developer-2026-12-22):

1. **Build/test baseline:** build web 11/11 module; cập nhật test counts 11 module / 157 module permission / 159 tổng permission / 149 module entity (CRM 41) / 11 module resource (CRM 17 JAX-RS resource); `ModuleBoundaryArchitectureTest` allowlist cross-module **theo reference cụ thể**; `ModuleFoundationIntegrationTest` CRM 41 entity/tổng 149; rà `src/backend/src/test` không còn assertion cũ 10/94/96/108/110; xác nhận fast-jar; regression backend/frontend trên DB riêng.
2. **Đóng blocker Phase 2B:** C-04 `DocumentOutputApi.downloadUrl` + impl doctpl + `CrmDocumentService.downloadUrl` + UI tải blob có xác thực; `template_code` additive trên `RenderRequest`/`SendEmailCommand` + resolve trong doctpl + CRM truyền `template_code`; sửa default font PDF tiếng Việt `/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf`.
3. **Tài liệu & handoff:** 3 bộ tài liệu CRM (User/Deployment/Developer), cập nhật index additive (`docs/06_user_guides/README.md`, `docs/08_developer_guides/00_READING_GUIDE.md`, `docs/README.md`), tạo file handoff này và cập nhật `TASK-812` (`In Review` + §4B + lịch sử 1.2).
4. **Quyết định PM (không code):** route deviation `DEV-S14-ROUTE-01` giữ nguyên (không sửa Core); export CSV-only đáp ứng `AC-16` (XLSX deviation/backlog Architect/BA); B3/B4/B5 giữ **Pending Owner/Architect**.

**Không làm:** không sửa migration `V12.x`; không sửa `src/frontend/web/src/app/**` Core; không sửa `src/frontend/shared/**`; không sửa AGENTS/rules; không sửa `00_READING_GUIDE.md`/`FEAT-88`/item khác (PM sở hữu); không viết `.spec.ts`; không tạo TR/evidence QA; không rebuild/restart container dùng chung; không commit/push/PR; không giao `TASK-813`.

**Write scope:** đúng danh sách tại [TASK-812 §4A mục 3](./TASK-812_crm_build_docs_i18n_handoff.md#4a-work-order-phase-2c--dispatched-sdlc-developer-2026-12-22), kèm **3 file companion** ngoài danh sách tường minh cần PM xác nhận (mục 2.1): `src/backend/src/main/resources/application.properties` (2 dòng font default runtime fast-jar), `plugins/crm/src/main/resources/application.properties` (mới — cấu hình augmentation standalone cho module), `plugins/crm/pom.xml` (`<classifier>lib</classifier>` cho 3 compile dependency để fast-jar không kéo default jar chứa config/static legacy).

---

## 2. Đầu ra — file đã thay đổi (working tree, chưa commit)

### 2.1. Backend — contracts, impl, PDF font, CRM document service

| File | Thay đổi | Consumer |
| :--- | :--- | :--- |
| `plugins/document-template/src/main/java/com/vn9melody/openerp/plugins/doctpl/api/DocumentOutputApi.java` | Additive `SignedUrl downloadUrl(UUID snapshotId, String reason)`; record `SignedUrl(url, expiresAt, expiresInSeconds, sha256Hash)`; additive `templateCode` trên `RenderRequest` + giữ constructor 10 tham số delegating `templateCode=null` | CRM (`CrmDocumentService`), doctpl impl, test |
| `plugins/document-template/src/main/java/com/vn9melody/openerp/plugins/doctpl/api/DocumentOutputApiImpl.java` | `downloadUrl` sau `requireActive()`/`requireTenant()` gọi `OutputService.downloadUrl(snapshotId, reason)` (signed URL HMAC/TTL + distribution ledger `DOWNLOAD`); `render` truyền `templateCode` vào `RenderDocumentRequest` | CRM, doctpl |
| `plugins/document-template/src/main/java/com/vn9melody/openerp/plugins/doctpl/api/DocumentEmailApi.java` | Additive `templateCode` trên `SendEmailCommand` + giữ constructor 10 tham số delegating `null` | CRM, doctpl |
| `plugins/document-template/src/main/java/com/vn9melody/openerp/plugins/doctpl/api/DocumentEmailApiImpl.java` | Khi không có `snapshotId`/`templateId` và có `templateCode` → `registry.resolve(entityType, templateCode, null, language)` | CRM, doctpl |
| `plugins/document-template/src/main/java/com/vn9melody/openerp/plugins/doctpl/render/PdfLayoutEngine.java` | Default `doctpl.pdf.font-path`/`fallback-font-path` đổi sang `/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf` | PDF render |
| `plugins/document-template/src/main/resources/application.properties` | Default font path tương ứng, giữ env override `DOCTPL_PDF_FONT_PATH`/`DOCTPL_PDF_FALLBACK_FONT_PATH` | doctpl runtime |
| `src/backend/src/main/resources/application.properties` | **Companion (ngoài danh sách tường minh):** 2 dòng font default runtime fast-jar cùng giá trị `/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf` | backend fast-jar runtime |
| `plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/CrmDocumentService.java` | `downloadUrl` bỏ 503 fail-closed → gọi `DocumentOutputApi.downloadUrl`, giữ 403 `MODULE_DISABLED_FOR_TENANT`, snapshot thiếu/404 → 404 `CRM_DOCUMENT_NOT_FOUND`, trả `SignedUrlDto(url, expires_at)`; `render`/`sendEmail`/`resendEmail` truyền `template_code`; recipients JSON lưu `template_code` | CRM API `/api/v1/crm/documents/**` |
| `plugins/crm/src/main/resources/application.properties` | **Companion mới (ngoài danh sách tường minh):** cấu hình augmentation standalone cho `plugin-crm` (`pu-crm` + `pu-inventory`/`pu-form`/`pu-document-template`, index-dependency, Redis/datasource placeholder); bị loại khỏi `-lib.jar` bởi parent POM; runtime dùng cấu hình backend | `mvn -f plugins/pom.xml ... install` / test module |
| `plugins/crm/pom.xml` | **Companion (ngoài danh sách tường minh):** thêm `<classifier>lib</classifier>` cho 3 compile dependency `plugin-inventory`, `plugin-form`, `plugin-document-template` để backend fast-jar chỉ nhận lib jar (không kéo transitive default jar có `application.properties`/`META-INF/resources` legacy) | build plugins/backend |

### 2.2. Backend — test

| File | Thay đổi | Consumer |
| :--- | :--- | :--- |
| `src/backend/src/test/java/com/vn9melody/openerp/arch/ModuleBoundaryArchitectureTest.java` | Counts 11 module / 149 entity (CRM 41) / 157 module permission / 159 tổng / 11 module resource (CRM 17 `@Path`); allowlist cross-module theo reference cụ thể (`plugins.inventory.api.InventoryAvailabilityApi/InventoryReservationApi/InventoryVoucherApi`, `plugins.form.api.FormDefinitionQueryApi`, `plugins.doctpl.api.DocumentOutputApi/DocumentEmailApi` kể nested `$...`); test mới `crmCrossModuleAllowlistIsReferenceSpecific` chứng minh internal package fail | boundary gate |
| `src/backend/src/test/java/com/vn9melody/openerp/core/module/ModuleFoundationIntegrationTest.java` | Bỏ assertion "CRM 0 entity"; assert CRM 41 entity, tổng module entity 149, 11 module ACTIVE, 159 permission | foundation gate |
| `plugins/document-template/src/test/java/com/vn9melody/openerp/plugins/doctpl/DocumentTemplateContractsIntegrationTest.java` | Test mới `downloadUrl` 200 (URL `/api/v1/doctpl/signed-documents/`, `sig=`, `exp=`, expiry, sha256, ledger `DOWNLOAD`), snapshot lạ 404 `DOCTPL_SNAPSHOT_NOT_FOUND`, module tắt 403; test mới render/email chỉ `templateCode` resolve đúng template (10-arg ctor cũ vẫn dùng) | doctpl contract |
| `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/CrmDocumentApiIntegrationTest.java` | `download-url` 200 (`url` chứa `/api/v1/doctpl/signed-documents/`, `sig=`, `exp=`, `expires_at`), 404 id lạ; test mới `templateCodeOnlyAndDownloadUrlGuards`: render/email chỉ `template_code` → 200 đúng template, 403 module `document-template` tắt (`params.module=document-template`), 404 cross-tenant, 404 ngoài OWN scope; fixture template sanitize ASCII cho host Windows (không assert glyph tiếng Việt) | CRM document API |
| `plugins/crm/src/test/java/com/vn9melody/openerp/plugins/crm/db/CrmAppendOnlyIntegrationTest.java`, `CrmMigrationBackfillIntegrationTest.java`, `CrmRlsIntegrationTest.java` | Chỉ thêm system property override DB name (`crm.db.append`/`crm.db.backfill`/`crm.db.rls`), **mặc định giữ nguyên** `openerp_test_s14_805_*` | chạy `db/*` trên DB riêng |
| `plugins/inventory/src/test/java/com/vn9melody/openerp/plugins/inventory/InventoryTestEnv.java` | Chỉ thêm system property override `inv.test.db` (default `openerp_test_s13_r4`) và `inv.test.redis.index` (default `1`) | chạy inventory test trên DB riêng |

### 2.3. Frontend CRM

| File | Thay đổi | Consumer |
| :--- | :--- | :--- |
| `plugins/crm/web/src/app/core/crm-api.service.ts` | Thêm `downloadSignedDocument(downloadUrl): Observable<Blob>` dùng `HttpClient.get(..., { responseType: 'blob', headers: { Authorization: 'Bearer <token>' } })`; token lấy từ `localStorage.getItem(SESSION_TOKEN_KEY)` của `@shared` (không log/lưu URL ký) | `crm-doc-output-drawer` |
| `plugins/crm/web/src/app/components/crm-doc-output-drawer.component.ts` | Tải chứng từ qua `documentDownloadUrl(id)` → `downloadSignedDocument(url)` → `downloadCrmBlob`; map lỗi 401/403/404/410 sang i18n chuẩn; bỏ signal `downloadUrl`/anchor | UI DocOutput drawer |
| `plugins/crm/web/src/app/components/crm-doc-output-drawer.component.html` | Bỏ block anchor `downloadUrl`; nút download gọi `download()` | UI DocOutput drawer |
| `plugins/crm/web/src/i18n/vi.json`, `en.json` | Thêm đồng thời 2 key `crm.error.signed_url_expired`, `crm.error.signed_url_invalid`; parity CRM **1617/1617** | i18n |

### 2.4. Tài liệu

| File | Trạng thái | Nội dung |
| :--- | :--- | :--- |
| [docs/06_user_guides/sprint_14_crm_user_guide.md](../../../06_user_guides/sprint_14_crm_user_guide.md) | Mới — `UG-S14-CRM-001` 1.0 (Draft Dev handoff) | Theo `TEMPLATE.md`; 10 luồng, 9 vai trò, US-24, Referral chỉ lưu người giới thiệu, route/ID ổn định, sơ đồ Mermaid + ASCII, **không bịa ảnh** — placeholder `[Ảnh: chờ QA TASK-813 / TR-S14-001]`, giới hạn/Not Run |
| [docs/07_deployment_guides/crm_deployment_guide.md](../../../07_deployment_guides/crm_deployment_guide.md) | Mới — `DEP-CRM-001` 1.0 | Prerequisites, build fast-jar (tên jar thật có groupId prefix), migration V12.14/V12.15, backup/restore/rollback, toggle CRM + 403 `MODULE_DISABLED_FOR_TENANT`, static cache `/modules/crm/**` no-cache + build-token + `styles.css?v=`, lệnh served==local (Not Run trên container), font PDF, export Redis TTL 900s, giới hạn |
| [docs/08_developer_guides/crm_developer_guide.md](../../../08_developer_guides/crm_developer_guide.md) | Mới — `DEV-CRM-001` 1.0 | Kiến trúc module #11 in-process, 41 bảng/41 entity, contracts `api/` inventory/form/doctpl + workflow SDK + outbox, role matrix 9 vai trò/63 permission, build/test commands + DB riêng, harness isolation, boundary allowlist, i18n/UI/stable ID, deviation/giới hạn |
| [docs/06_user_guides/README.md](../../../06_user_guides/README.md) | Sửa additive | Thêm dòng Sprint 14 `UG-S14-CRM-001` (ghi rõ chưa có ảnh, chờ QA `TASK-813`) |
| [docs/08_developer_guides/00_READING_GUIDE.md](../../../08_developer_guides/00_READING_GUIDE.md) | Sửa additive | Thêm nhánh đọc CRM (Sprint 14) + dòng trạng thái Sprint 14 (Open/Implementation, QA Pending) |
| [docs/README.md](../../../README.md) | Sửa additive | Thêm dòng trạng thái Sprint 14 + link 3 guide/reading guide; bổ sung tên file guide vào cây thư mục |
| [docs/sprints/sprint_14_plugin_crm/07_items/TASK-812_crm_build_docs_i18n_handoff.md](./TASK-812_crm_build_docs_i18n_handoff.md) | Sửa | Thêm §4B Dev handoff + lịch sử 1.2; giữ nguyên header/§4A; trạng thái `In Review`; giữ `C-01..C-06` |
| File này (`00_HANDOFF-S14-DEV.md`) | Mới | Handoff Dev cho PM/QA |

---

## 3. Kiểm tra và kết quả thực tế

Môi trường: PostgreSQL 16 (`openerp-postgres-primary`) + Redis 7 (`openerp-redis`) thật; không H2/mock DB; credentials đọc từ `.env`/env, không in log. Các DB riêng dùng trong đợt này: `openerp_test_s14_812_be` + Redis `/11`; `openerp_test_s14_809` + Redis `/9` (CRM API + `db/*`); `openerp_test_s14_812_append`/`_backfill`/`_rls`; `openerp_test_s14_812_inv` + Redis `/10`; `openerp_test_s14_807_doctpl` (recreate theo harness); `openerp_test_s22_w1_rls`/`_backfill` (test riêng, tự drop). Lưu ý: `UnifiedSchemaRlsTest` theo harness hiện hữu đặt password test cho role `openerp_app` trên cluster (phục vụ kiểm RLS fail-closed dưới kết nối trực tiếp); không sửa schema/bảng/dữ liệu tenant hay DB dùng chung, không đụng container.

| # | Lệnh / bước | Môi trường / DB / Redis | Kết quả thực tế |
| :---: | :--- | :--- | :--- |
| 1 | `mvn -f plugins/pom.xml -DskipTests install` | Toàn bộ reactor plugins (14 module gồm parent + spi/sdk + 11 module); không DB | **PASS — EXIT 0 / BUILD SUCCESS** (04:09 min; `plugin-crm` SUCCESS 27.129s; 3 compile dependency dùng classifier `lib`) |
| 2 | `mvn -f src/backend/pom.xml test -Dtest=ModuleBoundaryArchitectureTest,ModuleRegistryTest -DfailIfNoTests=false` | Plain JUnit, không DB/Redis | **PASS — 12 tests (Boundary 6 + Registry 6), 0 failures/0 errors/0 skipped, BUILD SUCCESS** (22.712s); CRM 41 entity/149 tổng/11 module resource/CRM 17 `@Path`; allowlist reference-specific + test internal package fail |
| 3 | `ModuleFoundationIntegrationTest` | DB riêng `openerp_test_s14_812_be`, Redis `/11`; `-Dquarkus.datasource.jdbc.url=.../openerp_test_s14_812_be`, username/password từ `.env`, `OPENERP_TEST_REDIS_HOSTS=.../11` | **PASS — 4 tests, 0 failures/0 errors/0 skipped, BUILD SUCCESS** (116.5s); CRM 41 entity, tổng 149, 11 module ACTIVE, 159 permission |
| 4 | CRM suite đầy đủ: `mvn -f plugins/pom.xml -pl crm -Dtest='Crm*IntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Dcrm.test.db=openerp_test_s14_809 -Dcrm.test.redis.index=9 -Dcrm.db.append=openerp_test_s14_812_append -Dcrm.db.backfill=openerp_test_s14_812_backfill -Dcrm.db.rls=openerp_test_s14_812_rls test` | 17 class `@QuarkusTest` API + 3 class `db/*` = 20 class; DB riêng `openerp_test_s14_809` (recreate + Flyway mỗi class) + Redis `/9`; `db/*` dùng `openerp_test_s14_812_append`/`_backfill`/`_rls` | **PASS — 20 class, 69 tests, 0 failures/0 errors/0 skipped, BUILD SUCCESS** (33:07 min, EXIT 0); log có cảnh báo `SqlExceptionHelper Tenant-scoped connection requires an active JTA transaction` lúc boot harness (không fail assertion nào); chạy trước khi đổi POM classifier `lib`, sau đó re-run đại diện ở dòng 17 |
| 5 | `mvn -f plugins/pom.xml -pl inventory -Dtest=InventoryInProcessApiIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test -Dinv.test.db=openerp_test_s14_812_inv -Dinv.test.redis.index=10` | DB riêng `openerp_test_s14_812_inv`, Redis `/10` | **PASS — 5 tests, 0 failures/0 errors/0 skipped, BUILD SUCCESS** (111.6s); không đụng `openerp_test_s13_r4`/Redis `/1` |
| 6 | `mvn -f plugins/pom.xml -pl document-template -Dtest=DocumentTemplateContractsIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test` | DB riêng `openerp_test_s14_807_doctpl` (recreate theo `DoctplTestEnv`, Flyway ≤ V12.13.0) | **PASS — 9 tests, 0 failures/0 errors/0 skipped, BUILD SUCCESS** (74.2s); gồm `downloadUrl` 200/404/403, `templateCode` render/email, 10-arg ctor |
| 7 | `mvn -f src/backend/pom.xml test -Dtest=UnifiedSchemaRlsTest -DfailIfNoTests=false` (env `OPENERP_TEST_PG_USER`/`OPENERP_TEST_PG_PASSWORD` từ `.env`) | DB riêng của test `openerp_test_s22_w1_rls`/`_backfill` (test tự drop sau khi xong) | **PASS — 11 tests, 0 failures/0 errors/0 skipped, BUILD SUCCESS** (223.5s); 151 bảng (149 module + `tenant_modules` + `module_outbox_events`), 41 bảng `crm_*`, V12.12+V12.15 backfill 11 `tenant_modules`/tenant (giữ CRM đã tắt), RLS fail-closed dưới `openerp_app` |
| 8 | `npm --prefix src/frontend/web exec -- ng build crm-plugin` | Node 24, Angular 22; không DB | **PASS — EXIT 0**; initial 1.18 MB (268.32 kB transfer); warning budget `900 kB` không đạt (vượt 278.54 kB), error budget `1.5 MB` đạt; output `src/frontend/web/dist/modules/crm` |
| 9 | `node scripts/build-web-sme.mjs` | Node 24; không DB | **PASS — EXIT 0**; 11 module bundles merged (`catalog`…`crm`), `modules/crm/main.js` 253.1 kB; inject `openerp-build-token=e46b7781024be3a4`; dist `src/frontend/web/dist/web/browser` (269.7s) |
| 10 | `npm run i18n:check` | — | **PASS — EXIT 0**; `vi` 100% missing=0; CRM parity **1617/1617** key (vi/en, 0 missing/extra/empty); locale khác giữ `[INCOMPLETE]` baseline có sẵn (98.2%, 69 missing) không thuộc phạm vi CRM |
| 11 | `npm run audit:shared-ids` | — | **PASS — EXIT 0** (`Shared-ID audit PASS (component API level)`) |
| 12 | Static scan CRM web (`plugins/crm/web/src`) | — | **PASS** — 0 `.spec.ts`, 0 inline template, 0 native `fetch(`, 0 `console.error`, 0 emoji; i18n CRM 0 missing/empty; không ID tĩnh trùng theo `audit:shared-ids` |
| 13 | `mvn -f src/backend/pom.xml -DskipTests package -Dquarkus.package.type=fast-jar` | Backend fast-jar (Core + 11 module lib) | **PASS — EXIT 0 / BUILD SUCCESS** (56.799s); `lib/main` 275 jar; chỉ còn 11 module `-lib.jar` + `plugin-persistence-spi-1.0.0.jar` + `plugin-sdk-1.0.0.jar` + `plugin-workflow-1.0.0-lib.jar`; **không còn** default jar trùng của document-template/inventory/form/crm; `plugin-crm-1.0.0-lib.jar` 41 entity + 17 `@Path` resource (+ `CrmModuleGuardFilter`), doctpl lib có `DocumentOutputApi`/`DocumentEmailApi`/`PdfLayoutEngine` |
| 14 | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_14_plugin_crm docs/06_user_guides docs/07_deployment_guides docs/08_developer_guides docs/project_management docs/README.md` | — | **PASS — EXIT 0, 0 errors** (76 markdownFiles, 2000 checkedLinks, 933 checkedItems, 34 checkedDocumentIds) |
| 15 | `git diff --check` | — | **PASS — EXIT 0**; chỉ có cảnh báo LF→CRLF của Git cho file pre-existing, không có lỗi whitespace/conflict |
| 16 | Secret scan file thay đổi/mới (so giá trị secret trong `.env`, JWT-like pattern, email trong docs mới) | — | **PASS — 0 secret hits** (433 file quét, 0 hit); 3 tài liệu mới 0 JWT-like, 0 email/PII; không ghi token/mật khẩu vào docs/handoff/log |
| 17 | Targeted re-run sau khi đổi `plugins/crm/pom.xml` classifier `lib` (`CrmDocumentApiIntegrationTest`, `CrmFormIntegrationTest`, `CrmSalesOrderApiIntegrationTest`) | DB riêng `openerp_test_s14_809`, Redis `/9` | **PASS — 3 class, 8 tests (Document 3 + Form 2 + SalesOrder 3), 0 failures/0 errors/0 skipped, BUILD SUCCESS** (04:55 min, EXIT 0); xác nhận test classpath dùng lib jar sau classifier fix |
| 18 | `git status --short` | — | Chỉ file trong scope Phase 2C + baseline Phase 1/2A/2B (working tree chưa commit); **không** commit/push/PR; không có `.tmp`/dist/secret được thêm vào tracked |

---

## 4. Build artifact, fast-jar & web dist (không commit dist)

### 4.1. Backend fast-jar

- Lệnh: `mvn -f src/backend/pom.xml -DskipTests package -Dquarkus.package.type=fast-jar` → **EXIT 0 / BUILD SUCCESS**; artifact `src/backend/target/quarkus-app/`.
- `src/backend/target/quarkus-app/lib/main/` (tên thật có groupId prefix `com.vn9melody.openerp.plugins.`):
  - `com.vn9melody.openerp.plugins.plugin-crm-1.0.0-lib.jar` — **41 entity class**, **17 JAX-RS `@Path` resource class** (+ `CrmModuleGuardFilter` trong cùng package `crm.resource` = 18 class package), chứa `CrmDocumentService`; **không** chứa `application.properties` (bị loại khỏi lib jar theo parent POM).
  - `com.vn9melody.openerp.plugins.plugin-document-template-1.0.0-lib.jar` — chứa `DocumentOutputApi`/`DocumentOutputApiImpl`/`DocumentEmailApi`/`DocumentEmailApiImpl`/`PdfLayoutEngine`; không chứa `application.properties`/`META-INF/resources`.
  - `com.vn9melody.openerp.plugins.plugin-inventory-1.0.0-lib.jar`, `...plugin-form-1.0.0-lib.jar`; `...plugin-persistence-spi-1.0.0.jar`, `...plugin-sdk-1.0.0.jar` (plain jar); `...plugin-workflow-1.0.0-lib.jar` là dependency lib riêng của backend — trong `plugins/crm/pom.xml` `plugin-workflow` chỉ **test-scope** (CRM gọi workflow qua SDK `WorkflowCommandPort`).
  - Fast-jar cuối: **275 jar** trong `lib/main`; không còn `com.vn9melody.openerp.plugins.plugin-{document-template,inventory,form,crm}-1.0.0.jar` (default) — chỉ còn bản `-lib.jar`; `plugin-workflow-1.0.0-lib.jar` + `plugin-persistence-spi-1.0.0.jar` + `plugin-sdk-1.0.0.jar` hiện diện.
- Đối chiếu default vs lib jar của `plugin-inventory`/`plugin-form`/`plugin-document-template`: class bytecode giống hệt (230/45/178 class, 0 khác hash); default jar chỉ thêm `application.properties` + `META-INF/resources` legacy (18/29/15 resource) → classifier `lib` không đổi classpath class cho test, chỉ loại leak config/static khỏi fast-jar.
- Không rebuild/restart `openerp-backend`/`openerp-web`/`openerp-postgres-primary`/`openerp-redis`; không deploy artifact lên container dùng chung.

### 4.2. Web dist local (`src/frontend/web/dist/web/browser`, không commit)

- 11/11 module `modules/<key>/main.js` tồn tại; build token `e46b7781024be3a4` trong `index.html`; `styles.css` CRM hash không đổi nên token giữ nguyên.
- md5 local: `modules/crm/main.js` `48f2e687bb037037626c6e905f133615`; `modules/crm/styles.css` `f6a30124be92cbb114a49a8df0c25219`; `index.html` `870869cae42184c88769ad7a2dedd961`.
- 11 module `main.js` md5: catalog `2a67c59f0968d9667ece09b17bf77769`, org-structure `5fd986b5b25dc569098e94095978ed7b`, employee `ead9f40b2732d4c80413ba37ad30e22b`, form `0991e06b97b90cec024a8aebc655e1d5`, workflow `b2b3cb56ba648f4d33513fed5214db6e`, attendance `372c57cebf716cce301dc67262e8d020`, document-template `6db3f218aa0fccfebb01b65baddf9ea8`, in-app-notification `79871f7fdc866762ab75f4ae5e36ac11`, office-webapp `ac58974ab1131045eff69479ceb9933d`, inventory `09ec893b8d9f87dbda2fa940adf315c0`, crm `48f2e687bb037037626c6e905f133615`.
- **Chưa** kiểm served==local/header cache thực tế qua container (không rebuild/redeploy container dùng chung) — xem mục 5.

---

## 5. Giới hạn / Not Run

- **Served == local / cache headers / build-token trên container:** **Not Run** — `TASK-812` không rebuild/restart `openerp-web`/`openerp-backend` dùng chung. Chỉ kiểm local dist (md5/token/11 module) và đọc cấu hình nginx; QA `TASK-813` rebuild/redeploy web container rồi kiểm 11/11 module md5, `Cache-Control: no-cache` cho `index.html`/SPA fallback/`/modules/**`, `immutable` cho asset root có hash, token khớp meta.
- **PDF tiếng Việt trên backend container:** **Not Run** — default font path đã sửa về `/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf` (font có trong image `openerp-backend`), nhưng host Windows test không có font DejaVu nên test CRM dùng layout ASCII (không assert glyph tiếng Việt). QA `TASK-813` rebuild backend container và kiểm PDF Hợp đồng/Báo giá/Phiếu RMA có dấu tiếng Việt.
- **QA Dual-Mode browser / ảnh nghiệm thu / `TR-S14-001`:** **Not Run** — `TASK-813` chưa dispatch; chưa có `TR-S14-001`, evidence hay ảnh mới. User Guide chỉ là khung luồng + placeholder ảnh, không bịa ảnh.
- **Full `src/backend` suite trên `openerp_test` dùng chung:** **Not Run có chủ ý** (work order cấm); chỉ chạy các nhóm test liên quan trên DB riêng như bảng mục 3.
- **XLSX export:** không implement theo quyết định PM (CSV-only đáp ứng `AC-16`); QA test CSV, ghi XLSX `Not Run/Deviation`; DES-API §5.13 ghi `XLSX/CSV` → deviation/backlog Architect/BA.
- **Route deviation `DEV-S14-ROUTE-01`:** không sửa Core (`src/frontend/web/src/app/**`); giữ `/settings/apps/crm/settings` + alias `/apps/crm/settings`, root `/apps/crm*` → `/home` replace; owner Architect/Core guard.
- **B3/B4/B5:** giữ **Pending Owner/Architect** (form `SYSTEM` tier chưa có global cross-tenant row; `POST /api/v1/crm/settings/duplicate-rules` additive ngoài DES-API §5.14; Core `source_module` `doctpl.*` = `core`, `ModuleAccessFilter`/`tenant_modules` thật + RLS seeder global role).
- **E2E event in-process thật inventory/workflow qua Core dispatcher đầy đủ, Owner acceptance, independent reviewer:** **Pending/Not Run** (QA `TASK-813` + PM/Owner).
- **Contract notes có sẵn từ Phase 2B:** `GET /price-lists` chưa có `q`; `/reports/receivables-aging` bỏ qua `aging_bucket`; `note` chỉ có ở submit/accept/convert quotation; `UpdateLeadRequest` không đổi `status`; bundle CRM còn warning budget `900 kB` (error `1.5 MB` đạt).

---

## 6. Quyết định PM & blocker còn lại

- **C-04 (`B-809-1`) — đã đóng ở mức Dev:** `DocumentOutputApi.downloadUrl` additive + impl doctpl + `CrmDocumentService.downloadUrl` trả signed URL `/api/v1/doctpl/signed-documents/...` + `expires_at`; UI tải qua `HttpClient` blob kèm Bearer từ `SESSION_TOKEN_KEY` (do `auth-header.interceptor` coi signed-documents là public path) và map lỗi 401/403/404/410. Test: doctpl 9 tests, CRM document 3 tests PASS.
- **`template_code` (`B-809-2`) — đã đóng ở mức Dev:** additive `templateCode` trên `RenderRequest`/`SendEmailCommand` (giữ constructor 10 tham số); doctpl resolve theo `templateCode` khi không có `snapshotId`/`templateId`; CRM truyền `req.templateCode()`; test render/email chỉ gửi `template_code` → 200 đúng template PASS.
- **PDF tiếng Việt (`B-809-4`) — đã sửa default font path ở mức Dev:** `plugins/document-template/.../application.properties`, `PdfLayoutEngine`, `src/backend/.../application.properties`; verify glyph thật chuyển QA trên container rebuild (không đụng container dùng chung).
- **Companion ngoài write scope tường minh cần PM xác nhận:** (1) `src/backend/src/main/resources/application.properties` — 2 dòng default font PDF runtime fast-jar; (2) `plugins/crm/src/main/resources/application.properties` — mới, cấu hình augmentation standalone cho module, bị loại khỏi lib jar; (3) `plugins/crm/pom.xml` — classifier `lib` cho 3 compile dependency để fast-jar không kéo default jar có `application.properties`/`META-INF/resources` legacy. Lý do kỹ thuật: nếu không có (1)+(2) `mvn -f plugins/pom.xml ... install` fail augmentation `pu-crm`/runtime font; nếu không có (3) fast-jar chứa trùng default + lib jar (leak config/static legacy, trái invariant parent POM ADR-S22-002). Không thay đổi contract/behavior nghiệp vụ.
- **Quyết định PM đã ghi nhận:** route deviation `DEV-S14-ROUTE-01` giữ nguyên (không sửa Core; QA dùng `/settings/apps/crm/settings` + alias `/apps/crm/settings`); export CSV-only đáp ứng `AC-16`, XLSX `Not Run/Deviation` + backlog Architect/BA; B3/B4/B5 Pending Owner/Architect.
- **Giữ nguyên:** điều kiện Gate DES `REV-S14-002` `C-01..C-06`; QA/independent reviewer **Pending**; không tuyên bố QA Pass/Done/Closed.

---

## 7. Hướng dẫn QA `TASK-813` chạy lại

> Chạy sau khi nhận handoff; **không** dùng DB dùng chung `openerp_test`; không reset/rebuild container dùng chung ngoài phạm vi QA được giao; không in credentials.

```bash
# 1) Build lại plugin libs + fast-jar + web dist (nếu cần)
mvn -f plugins/pom.xml -DskipTests install
mvn -f src/backend/pom.xml -DskipTests package -Dquarkus.package.type=fast-jar
npm --prefix src/frontend/web exec -- ng build crm-plugin
node scripts/build-web-sme.mjs
npm run i18n:check
npm run audit:shared-ids

# 2) Boundary/Registry (plain JUnit)
mvn -f src/backend/pom.xml test -Dtest=ModuleBoundaryArchitectureTest,ModuleRegistryTest -DfailIfNoTests=false

# 3) CRM suite đầy đủ trên DB riêng (17 class API + 3 class db/*)
mvn -f plugins/pom.xml -pl crm -Dtest='Crm*IntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false \
  -Dcrm.test.db=openerp_test_s14_809 -Dcrm.test.redis.index=9 \
  -Dcrm.db.append=openerp_test_s14_812_append -Dcrm.db.backfill=openerp_test_s14_812_backfill \
  -Dcrm.db.rls=openerp_test_s14_812_rls test

# 4) Inventory in-process API (DB riêng + Redis /10)
mvn -f plugins/pom.xml -pl inventory -Dtest=InventoryInProcessApiIntegrationTest \
  -Dsurefire.failIfNoSpecifiedTests=false -Dinv.test.db=openerp_test_s14_812_inv -Dinv.test.redis.index=10 test

# 5) Document-template contracts (DB riêng doctpl recreate theo harness)
mvn -f plugins/pom.xml -pl document-template -Dtest=DocumentTemplateContractsIntegrationTest \
  -Dsurefire.failIfNoSpecifiedTests=false test

# 6) ModuleFoundation (DB riêng + Redis /11; username/password lấy từ .env, không echo)
mvn -f src/backend/pom.xml test -Dtest=ModuleFoundationIntegrationTest -DfailIfNoTests=false \
  -Dquarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/openerp_test_s14_812_be \
  -Dquarkus.datasource.username=<from .env> -Dquarkus.datasource.password=<from .env>
# kèm OPENERP_TEST_REDIS_HOSTS=localhost:6379/11 trong môi trường

# 7) Unified schema RLS (DB riêng của test, tự drop)
# set OPENERP_TEST_PG_USER/OPENERP_TEST_PG_PASSWORD từ .env (không in log)
mvn -f src/backend/pom.xml test -Dtest=UnifiedSchemaRlsTest -DfailIfNoTests=false

# 8) Docs check
node .agents/skills/sdlc-workflow/scripts/check-docs.mjs \
  docs/sprints/sprint_14_plugin_crm docs/06_user_guides docs/07_deployment_guides \
  docs/08_developer_guides docs/project_management docs/README.md
```

**QA cần làm thêm (Not Run của Dev):**
- Rebuild/redeploy `openerp-backend` + `openerp-web` (giữ PostgreSQL/Redis/volume), verify 4 container healthy, served==local 11/11 module md5 + `Cache-Control` (`index.html`/SPA fallback/`/modules/**` no-cache; asset root hash immutable; đúng 1 header; 404 module không SPA fallback), build token `styles.css?v=`.
- Verify PDF tiếng Việt thật trên backend container rebuild (Hợp đồng/Báo giá/Phiếu RMA có dấu); download-url qua UI với Bearer token và lỗi 401/403/404/410.
- Dual-Mode browser Desktop `1440×1000` + Mobile `390×844`: 10 luồng E2E, 9 vai trò, Referral/EC-13, US-24, 0 `console.error`, `overflow=0`, touch ≥40px; ảnh mới 100% nhúng **một** `TR-S14-001` canonical; cập nhật ảnh + caption vào `sprint_14_crm_user_guide.md` (thay placeholder).
- Không Pass cho Not Run/Blocked; không tự sửa code/DB/rule ngoài scope QA; giữ `C-01..C-06`; báo PM nếu phát hiện defect thật (`BUG-810..820`).

---

## 8. Phản hồi người nhận

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| Chưa nhận (PM/QA `TASK-813`) | — | **Pending** | — |
