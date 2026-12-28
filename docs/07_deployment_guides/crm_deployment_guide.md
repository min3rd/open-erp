# Hướng Dẫn Triển Khai — Module CRM (`plugins/crm`, Module #11 In-Process) — Sprint 14

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / phạm vi | `DEP-CRM-001` / Sprint 14 — `sprint_14_plugin_crm` (module #11 in-process trong Modular Monolith SME; legacy path `plugins/crm`) |
| Trạng thái / phiên bản / cập nhật | **Final (QA Pass phạm vi Sprint 14)** — **1.4** / 2026-12-28 — đồng bộ `TR-S14-001` **1.9** (QA retest vòng 8, QA sign-off PASS phạm vi Sprint 14 ngày 2026-12-28, baseline `a4a98b5f`: 0 Critical/High mở, AC 34/34 Pass, `BUG-840` Medium Verified; `BUG-838`/`BUG-839`/`BUG-833`/`BUG-834` Verified; `TASK-820`/`TASK-821`/`TASK-822` QA verified; `TASK-813` QA sign-off r8; `BUG-815`/`BUG-832` Medium + `BUG-835`/`BUG-836`/`BUG-837` Low Open-Deferred theo PM decision 2026-12-28; baseline/container r8: backend `15de0cfab7e3` digest `sha256:15de0cfab7e32ef01031d226ab84e9692802b34e3117c937e7681c095bab8059`, web `100523df1343` digest `sha256:100523df1343d9e9cebd10b4b23bdb47c229371db65bc758013fcbe9ad8e2793`, token served `c7c511cb9cb9192e`, served==image 100% (71/71), giữ PostgreSQL 16 + Redis 7.2 + volume không reset; host dist chưa rebuild r8 (deviation `IR-06`/`BUG-837` Low Deferred, token host r6 `87d8c2df8df42cf7`); 28 ảnh r8 mới trong `evidence/qa-2026-12-28-r8/`; lịch sử retest 1.7 FAIL do `BUG-838`/`BUG-839`, 1.8 FAIL do `BUG-840`); Owner acceptance đã ghi nhận từ Chủ dự án ngày 2026-12-28 ("ok đóng được sprint 14 rồi"); Sprint 14 **CHƯA Closed**: independent reviewer post-fix `REV-S14-006` Pending (`REV-S14-005` 1.0 FAIL với `IR-07`/`IR-08` đã fix + QA verified r6–r8), PM Gate DoD `REV-S14-003` 2.0 CHƯA ĐỦ ĐIỀU KIỆN ĐÓNG; PR #192 đã merge tại `bf1133d2` (2026-12-28); follow-up PR #194 open chưa merge — **không tự ghi Sprint Closed** |
| Owner / reviewer | `sdlc-developer` (1.0) / `sdlc-qa` (QA `TASK-813`, TR 1.2–1.9) / `sdlc-pm` (Gate DoD); independent reviewer `REV-S14-005` 1.0 **FAIL** (2026-12-28: `IR-07` High/`IR-08` Medium — đã fix + QA verified r6–r8; `REV-S14-006` post-fix Pending) |
| Đầu vào | [CONF-S14-001 3.0](../sprints/sprint_14_plugin_crm/04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) · [DES-DB-S14-001](../sprints/sprint_14_plugin_crm/06_designs/db/01_DES-DB-S14-001_crm_database_design.md) 1.2 · [DES-ARCH-S14-001](../sprints/sprint_14_plugin_crm/06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) 1.2 · [DES-UI-S14-001](../sprints/sprint_14_plugin_crm/06_designs/ui/01_DES-UI-S14-001_crm_ui_design.md) 1.2 §7 · [ADR-S14-003](../sprints/sprint_14_plugin_crm/05_solutions/04_ADR-S14-003_workflow_actor_scope_contract.md) 1.0 · [DES-API-S08-001](../sprints/sprint_08_plugin_form_workflow/06_designs/api/01_DES-API-S08-001_form_workflow_api.md) 0.3 §4.1 · [TP-S14-001](../sprints/sprint_14_plugin_crm/08_testing/01_TP-S14-001_crm_module_test_plan.md) 1.4 · [TR-S14-001 canonical](../sprints/sprint_14_plugin_crm/08_testing/01_TR-S14-001_crm_module_acceptance.md) **1.9** · [TASK-805](../sprints/sprint_14_plugin_crm/07_items/TASK-805_crm_database_migrations_rls_seed.md) · [TASK-812](../sprints/sprint_14_plugin_crm/07_items/TASK-812_crm_build_docs_i18n_handoff.md) · [TASK-820](../sprints/sprint_14_plugin_crm/07_items/TASK-820_workflow_actor_binding_inbox_scope_fix.md) · [TASK-821](../sprints/sprint_14_plugin_crm/07_items/TASK-821_fix_qa_retest_round5_iam_role_and_inbox_403.md) · [TASK-822](../sprints/sprint_14_plugin_crm/07_items/TASK-822_fix_workflow_banner_close_touch_target_id.md) · [local_setup_guide.md](local_setup_guide.md) |
| Đọc trước / đọc tiếp | [00_READING_GUIDE.md](../08_developer_guides/00_READING_GUIDE.md) → [Reading Guide Sprint 14](../sprints/sprint_14_plugin_crm/00_READING_GUIDE.md) → [Developer Guide CRM](../08_developer_guides/crm_developer_guide.md) → [User Guide CRM](../06_user_guides/sprint_14_crm_user_guide.md) |

> **Phạm vi triển khai:** CRM là module thứ 11 in-process trong **một backend Quarkus fast-jar** (`Core + 11 module`), **một web dist same-origin** (`/modules/crm/main.js`), **một PostgreSQL schema `public`** (`tenant_id` + RLS fail-closed dưới `openerp_app`), **một Redis**. Không có container/plugin runtime/gRPC/Kafka/`tenant_<id8>_crm` schema riêng. `TASK-812` **không** rebuild/restart container dùng chung; QA `TASK-813` đã rebuild/redeploy qua các vòng: r2 (`openerp-backend` `d5e1542ae1a9` + `openerp-web` `8b7d34223576`), r4 (`openerp-backend` `552c856d2e11`; Java không đổi từ `a275a6cd`), r5 (web `a11a8a7c188c` rebuild từ baseline `origin/develop` `71fb4c78` = local `82a09249`; backend giữ `552c856d2e11`; token served `c7c511cb9cb9192e`), r6 (`openerp-backend` `32e393e3c814` + `openerp-web` `e478fb3fdb43` từ baseline `aaeca824`), r7 (`openerp-backend` `801d7391a029` + `openerp-web` `2c16545223f1` từ baseline `1a831c67`), **r8 (TR 1.9): `openerp/openerp-backend:sme-local` `15de0cfab7e3` (digest `sha256:15de0cfab7e32ef01031d226ab84e9692802b34e3117c937e7681c095bab8059`) + `openerp/openerp-web:sme-local` `100523df1343` (digest `sha256:100523df1343d9e9cebd10b4b23bdb47c229371db65bc758013fcbe9ad8e2793`) từ baseline `a4a98b5f`; token served `c7c511cb9cb9192e`; served==image 100% (71/71); host dist không rebuild r8 (stale r6 `87d8c2df8df42cf7`)** — giữ nguyên PostgreSQL/Redis/volume, verify served==image/cache header/PDF tiếng Việt (xem §5/§6).

---

## 1. Yêu cầu trước khi triển khai

- **PostgreSQL 16** (`openerp-postgres-primary`, port `5432`) — schema `public`, role runtime `openerp_app` (NOSUPERUSER, NOBYPASSRLS, không sở hữu bảng); credentials inject qua env/secret manager, không ghi vào source/log.
- **Redis 7** (`openerp-redis`, port `6379`) — session/cache/lock/pub-sub; export CRM lưu Redis TTL 900s.
- **Backend artifact** chứa Core + 11 module lib (`plugin-crm`, `plugin-inventory`, `plugin-form`, `plugin-document-template`, `plugin-persistence-spi`, `plugin-sdk`, các module còn lại); cấu hình runtime nằm ở `src/backend/src/main/resources/application.properties` (lib jar loại trừ `application.properties`).
- **Core**: `ModuleRegistry` 11 module/157 module permission/159 tổng permission, `ModuleKey.CRM` + 8 dependency, Entity Registry 149 module entity (41 CRM), `tenant_modules` có row `crm` cho tenant (default ACTIVE qua backfill V12.15.0), 3 system role `CFO`/`BRANCH_MANAGER`/`AUDITOR` + mapping 6 role nghiệp vụ seeded idempotent.
- **Web dist** same-origin đủ 11 module (`/modules/<key>/main.js`), manifest `GET /api/v1/modules/ui-manifest` lọc module ACTIVE + permission.
- **Backup bắt buộc trước nâng cấp:** `npm run sme:backup` (hoặc `pg_dump` logical DB) — xem mục 3.
- **Không bật** dịch vụ nặng (Kafka/MongoDB/MinIO/PgBouncer/ClamAV/Vault/registry) cho luồng CRM mặc định; PDF dùng font DejaVuSans trong image backend, không cần MinIO.

---

## 2. Build & đóng gói (fast-jar)

```bash
# 1) Plugin libs (classifier lib) — gồm plugin-crm + dependency compile
mvn -f plugins/pom.xml -DskipTests install

# 2) Backend fast-jar duy nhất (Core + 11 module)
mvn -f src/backend/pom.xml -DskipTests package -Dquarkus.package.type=fast-jar

# 3) Web dist same-origin đủ 11 module + i18n
npm --prefix src/frontend/web exec -- ng build crm-plugin
node scripts/build-web-sme.mjs
npm run i18n:check
```

Kiểm tra đóng gói sau build:

```bash
# Tên artifact fast-jar có groupId prefix com.vn9melody.openerp.plugins.
ls src/backend/target/quarkus-app/lib/main/com.vn9melody.openerp.plugins.plugin-crm-1.0.0-lib.jar
ls src/backend/target/quarkus-app/lib/main/com.vn9melody.openerp.plugins.plugin-document-template-1.0.0-lib.jar
ls src/backend/target/quarkus-app/lib/main/com.vn9melody.openerp.plugins.plugin-inventory-1.0.0-lib.jar
ls src/backend/target/quarkus-app/lib/main/com.vn9melody.openerp.plugins.plugin-form-1.0.0-lib.jar
ls src/backend/target/quarkus-app/lib/main/com.vn9melody.openerp.plugins.plugin-persistence-spi-1.0.0.jar
ls src/backend/target/quarkus-app/lib/main/com.vn9melody.openerp.plugins.plugin-sdk-1.0.0.jar
# plugin-crm-1.0.0-lib.jar: 41 entity + 17 JAX-RS @Path resource (+ CrmModuleGuardFilter); plugin-document-template: DocumentOutputApi/DocumentEmailApi
```

`plugin-workflow` là dependency lib riêng của backend; trong `plugins/crm/pom.xml` chỉ là **test-scope** (CRM gọi workflow qua SDK `WorkflowCommandPort`, không import `plugins.workflow.*`). `plugins/crm/pom.xml` khai báo 3 dependency compile `plugin-inventory`/`plugin-form`/`plugin-document-template` với `<classifier>lib</classifier>` để fast-jar không kéo transitive default jar chứa `application.properties`/`META-INF/resources` legacy. `plugins/crm/src/main/resources/application.properties` chỉ phục vụ standalone augmentation và bị loại khỏi `-lib.jar`; runtime dùng cấu hình backend (đã có `pu-crm`, `pu-*` cho 11 module).

---

## 3. Migration, backup, restore & rollback

### 3.1. Migration Flyway (một nguồn, additive)

- `src/backend/src/main/resources/db/migration/V12.14.0__crm_module_schema.sql`: tạo **41 bảng `crm_*`** (không bảng hoa hồng), cột Referral 6 trường trên `crm_leads`/`crm_accounts` + constraint/index/FK, 7 bảng append-only + trigger `crm_block_append_only_mutation`, RLS `ENABLE`+`FORCE` + policy `pol_<table>_tenant` (`op_current_tenant()`), grant `SELECT/INSERT(/UPDATE/DELETE theo thiết kế)` cho `openerp_app`, invariant checks.
- `src/backend/src/main/resources/db/migration/V12.15.0__crm_module_seed.sql`: backfill `tenant_modules` **11 module/tenant** (10 cũ + `crm`), trừ system tenant `00000000-0000-0000-0000-000000000001`, giữ nguyên row CRM đã tắt (source `PLATFORM`), idempotent.
- **Không sửa** migration đã áp dụng (`V12.0.0..V12.13.0`); Flyway `migrate-at-start=true` tự áp dụng khi backend khởi động trên DB đã có schema (nâng cấp) hoặc DB mới.
- Kiểm sau migration:
  - `SELECT count(*) FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace WHERE n.nspname='public' AND c.relkind='r' AND c.relname LIKE 'crm\_%'` = **41**.
  - Mọi bảng `crm_*` có `relrowsecurity` + `relforcerowsecurity` = true, policy `pol_<table>_tenant`, `tenant_id NOT NULL`.
  - 7 bảng append-only có trigger `trg_<table>_append_only`; `openerp_app` không phải owner/superuser/bypassrls.
  - `tenant_modules` mỗi tenant (trừ system tenant) có 11 row; row `crm` đã tắt trước nâng cấp vẫn `INACTIVE`.
  - `sys_entity_registry` có 41 entity `module_key='crm'` (tổng 149 module entity).
- **Không** tạo DDL runtime theo tenant, không xóa/di chuyển dữ liệu tenant, không drop schema cũ (nếu có dữ liệu legacy `tenant_<id8>_*`, dùng `npm run sme:migrate-legacy` theo runbook Sprint 22 — không thuộc luồng CRM mặc định).

### 3.2. Backup / restore / rollback

```bash
# Trước nâng cấp (bắt buộc)
npm run sme:backup
# hoặc logical dump riêng DB
pg_dump -h localhost -U <user> -d <db> -Fc -f backup-pre-s14.dump

# Restore khi cần
npm run sme:restore
# hoặc
pg_restore -h localhost -U <user> -d <db> --clean --if-exists backup-pre-s14.dump
```

- **Rollback:** Flyway forward-only (không có down migration); rollback = khôi phục backup trước nâng cấp + deploy lại artifact backend/web trước đó. Không sửa `flyway_schema_history` để ép chạy lại; không xóa bảng `crm_*` thủ công khi còn dữ liệu tenant.
- **Tắt CRM không mất dữ liệu:** chuyển `tenant_modules.crm.status='INACTIVE'` giữ nguyên 41 bảng + dữ liệu; bật lại còn nguyên dữ liệu cũ.
- Redis không nằm trong `pg_dump`/`sme:backup`: export CRM (`crm:report:export:*`, aging/audit export) có TTL 900s nên chỉ là artifact tạm; không cần backup Redis cho CRM.

---

## 4. Bật/tắt module CRM theo tenant

- UI: `/settings/modules` (tenant) hoặc `/platform/modules` (platform) — bật/tắt `crm`.
- API tenant: `PUT /api/v1/tenant/modules/crm` body `{"status":"ACTIVE"|"INACTIVE"}` (cần quyền module-admin; `expected_version` khi áp dụng cho platform).
- API platform: `PUT /api/v1/platform/tenants/{tenantId}/modules/crm` body `{"status":..., "expected_version":...}` (audit `PLATFORM_MODULE_ENABLE`/`DISABLE`).
- **Dependency:** CRM phụ thuộc `catalog`, `org-structure`, `employee`, `form`, `workflow`, `document-template`, `in-app-notification`, `inventory`. Tắt `inventory` khi CRM đang ACTIVE → `409 MODULE_DEPENDENCY_CONFLICT` (`params.dependents` có `crm`); bật CRM khi thiếu dependency → `409 MODULE_DEPENDENCY_NOT_ENABLED` (`params.missing`).
- **Hiệu lực:** CRM `INACTIVE` → ẩn khỏi `GET /api/v1/modules/ui-manifest` + menu; mọi API `/api/v1/crm/**` trả `403 MODULE_DISABLED_FOR_TENANT` (`params.module="crm"`, `errors[0].params.module="crm"`), fail-closed trước service, không lộ dữ liệu. Tương tự module đích tắt: `document-template` tắt → render/email/download-url CRM trả `403 MODULE_DISABLED_FOR_TENANT` (`params.module="document-template"`); `inventory` tắt → RMA approve rollback `403`; `workflow`/`form` tắt → fail-closed theo contract.
- Bật lại: dữ liệu CRM giữ nguyên; audit ghi nhận ai/khi nào/trước-sau.

---

## 5. Static cache, build-token & served == local

Cấu hình đích (`deployments/docker/web/nginx.conf` + `deployments/k8s/smoke/images/nginx.conf`):

- `/index.html` + mọi SPA fallback/deep link → `Cache-Control: no-cache`.
- Asset root có hash (`main-*.js`, `styles-*.css`, `chunk-*.js`, `polyfills-*.js`) → `public, max-age=31536000, immutable`.
- `/modules/**` (kể cả `/modules/crm/main.js`, `styles.css`, `i18n/{vi,en}.json`, chunk, media) → `no-cache` — **cấm** `immutable`/`max-age` dài cho URL không hash.
- `styles.css` module nạp động có cache-bust `?v=<meta openerp-build-token>` khớp meta trong `index.html`.
- Đúng 1 header `Cache-Control`; 404 module không SPA fallback.

Lệnh verify sau khi rebuild/redeploy web container:

```bash
# 1) index + SPA fallback no-cache, 1 header
curl -sI http://localhost:8080/index.html | grep -i cache-control
curl -sI http://localhost:8080/apps/crm/leads | grep -i cache-control

# 2) 11/11 module main.js served == local dist (md5) + no-cache
for m in catalog org-structure employee form workflow attendance document-template \
         in-app-notification office-webapp inventory crm; do
  curl -s "http://localhost:8080/modules/$m/main.js" -o "/tmp/$m.served.js"
  md5sum "/tmp/$m.served.js" "src/frontend/web/dist/web/browser/modules/$m/main.js"
done
curl -sI http://localhost:8080/modules/crm/main.js | grep -i cache-control

# 3) build token khớp meta + styles.css?v=
grep -o 'openerp-build-token" content="[^"]*' src/frontend/web/dist/web/browser/index.html
```

- **Kết quả QA `TASK-813` (TR-S14-001 1.9 — QA retest vòng 8, QA sign-off 2026-12-28; baseline `a4a98b5f`, image backend `15de0cfab7e3` / web `100523df1343`, token served `c7c511cb9cb9192e`, served==image 100%):** `static-check-r8.mjs` **71/71 Pass** — served==image dist md5 `index.html` `394ed13d97d929b11b5bc646ec35cf36`, **11/11** module `main.js` + 11 `styles.css` + crm/workflow i18n (workflow `main.js` `389d1de811e0832b034040d13dd0bef3` 387446B, crm `main.js` `759465b1e8358d94e46bee895f8376a0` 263085B; workflow `styles.css` `d4aa74c6ddf93047d1807a110822fcc9`, crm `styles.css` `9f1e7df1d11a3b664b0d6ecb69e0444c`); build-token served `c7c511cb9cb9192e` == sha256(11 module styles) == meta/`?v=`; đúng **1** header `Cache-Control`; `index.html`/SPA fallback `no-cache`, asset hash `immutable`, `/modules/**` `no-cache` (không `immutable`); 404 module không SPA fallback; old-cache/ETag revalidate Pass; cache browser fresh/warm/old-token/persistent **6/6** Pass; bundle workflow chứa `workflow-screen-btn-close-error`/`-success` (mỗi ID đúng 1 lần), 0 assignment `actor_user_id`; host dist **không rebuild r8** — stale r6 token `87d8c2df8df42cf7`, host workflow `main.js` `6ae46a3e716306906a219acdb2403131` chưa có fix `BUG-839`/`BUG-840` (`hostMatch=false`), crm `main.js` `hostMatch=true`, `hostOnlySelectors=80`/`imageOnlySelectors=0` (`BUG-837`/`IR-06` Low Deferred); **cần rebuild host dist trước commit/PR**. **Lịch sử r7/r6/r5/r2/r4:** r7 `static-check-r7` **71/71** (image `801d7391a029`/`2c16545223f1`, token `c7c511cb9cb9192e`, cache 6/6); r6 **71/71** (image `32e393e3c814`/`e478fb3fdb43`, host dist rebuild `HOST_WEB_BUILD_EXIT=0`, cache 6/6); r5 **67/67** (image `a11a8a7c188c`, cache 5/5, host dist rebuild khớp `workflow`/`crm` `main.js` + i18n); r2/r4 **58/58**. Client đã cache `index.html`/asset cũ có thể cần hard-refresh 1 lần sau đổi policy.

---

## 6. Font PDF tiếng Việt (`document-template`)

- Default font path đã sửa từ `/usr/share/fonts/dejavu/DejaVuSans.ttf` → **`/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf`** (font có thật trong image `openerp-backend`) tại:
  - `plugins/document-template/src/main/resources/application.properties` (`doctpl.pdf.font-path`, `doctpl.pdf.fallback-font-path`);
  - `plugins/document-template/src/main/java/com/vn9melody/openerp/plugins/doctpl/render/PdfLayoutEngine.java` (default value);
  - `src/backend/src/main/resources/application.properties` (cấu hình runtime fast-jar).
- Giữ nguyên env override `DOCTPL_PDF_FONT_PATH` / `DOCTPL_PDF_FALLBACK_FONT_PATH`; nếu mount font khác, set env tới file TTF có glyph tiếng Việt.
- **Giới hạn host Windows test:** không có font DejaVu → test CRM dùng layout ASCII (không assert glyph tiếng Việt). **QA `TASK-813` đã kiểm trên backend container rebuild (TR 1.2/r4; r5–r8 backend không đổi pipeline document-template/PDF, giữ kết quả lịch sử 1.2–1.4):** PDF 4 loại (Báo giá/Đơn hàng/Hợp đồng/RMA) glyph tiếng Việt **11/11**, font `DejaVuSans` Type0; signed URL 200/401/403/404/**410 expired** Pass.

---

## 7. Cấu hình & vận hành liên quan

- **Export CRM:** chỉ `CSV` (`POST /api/v1/crm/reports/export`, `/receivables/aging/export`, `/audit/export`); lưu Redis token `crm:report:export:<tenantId>:<token>` (và token aging/audit) **TTL 900s**; tải qua `GET .../export/{token}` (`text/csv`, `Cache-Control: no-store`); vượt `crm.export.max-rows` (mặc định 20000) → `422 CRM_EXPORT_TOO_LARGE` (không cắt im lặng). XLSX → `400 CRM_INVALID_ENUM` (deviation/backlog Architect/BA — DES-API §5.13 ghi `XLSX/CSV`).
- **Settings tenant US-24:** lưu DB `crm_tenant_settings` (không Redis), validate quyền `crm:settings:manage`, audit Before/After; có hiệu lực cho thao tác mới, không sửa dữ liệu đã ghi. Cấu hình gồm: `lead_layer_enabled`, `currency_code`, `timezone`, `lead_sla_hours`, `preorder_backorder`, `csat_enabled`, `credit_override_enabled`, `discount_approval_threshold_pct/amount`, `sla_work_hours`, `workflow_definition_map`; quản lý rule phân phối Lead, duplicate rule, SLA policy.
- **In-process contracts:** không có REST nội bộ `/api/v1/internal/*`; inventory 3 API công bố, form `FormDefinitionQueryApi`, document-template `DocumentOutputApi` (`render`/`downloadUrl`) + `DocumentEmailApi` (`send`), workflow 8 definition key `crm.*`; outbox `module_outbox_events` idempotent `event_id` (`crm_processed_events`).
- **IAM global role guard (`BUG-838` Verified r7):** tenant-scoped caller không sửa được permission global system role (`roles.tenant_id IS NULL`) qua `PUT /api/v1/iam/roles/{id}/permissions` → `409 IAM_SYSTEM_ROLE_IMMUTABLE`; `role_permissions`/audit SUCCESS không đổi; live global `AR_ACCOUNTANT` đã khôi phục về seed 27 permission (26 `crm:*` + `workflow:task:action`); tenant-owned role vẫn cập nhật được; global role đọc được để hiển thị/gán. Nếu nâng cấp từ DB từng bị drift, kiểm `role_permissions` global role khớp seed trước khi mở traffic (chi tiết `TR-S14-001` 1.9 §4.19–§4.20).
- **Route deviation `DEV-S14-ROUTE-01`:** Core `legacyModuleRedirectGuard` rewrite `/apps/crm*` → `/settings/apps/crm*`; root hydrate `/home` bằng `replaceUrl`; Settings tại `/settings/apps/crm/settings` (alias `/apps/crm/settings`). Không sửa Core trong Sprint 14; owner Architect/Core guard (backlog).
- **Health/verify nhanh:** `/q/health/ready` 200; `/api/v1/modules` có `crm` enabled; `/api/v1/modules/ui-manifest` có `/modules/crm/main.js` + screen `/apps/crm`; `GET /api/v1/crm/overview` trả đúng 4 khuôn mẫu; `POST /api/v1/crm/documents/{id}/download-url` trả `SignedUrlDto(url, expires_at)` (URL `/api/v1/doctpl/signed-documents/...`); khi tắt `crm` API trả 403 `MODULE_DISABLED_FOR_TENANT`.

---

## 8. Giới hạn / Not Run (sau QA sign-off `TR-S14-001` 1.9, 2026-12-28)

- **Đã rebuild/redeploy bởi QA `TASK-813`:** lịch sử r2 `openerp-backend` `d5e1542ae1a9` + `openerp-web` `8b7d34223576`; r4 backend `552c856d2e11` (Java diff từ `a275a6cd` rỗng); r5 (TR 1.6) `openerp-web` **`a11a8a7c188c`** rebuild từ baseline `origin/develop` `71fb4c78` (local `82a09249`, tree trùng `fcd2ad9b`), backend giữ **`552c856d2e11`**; r6 (TR 1.7, baseline `aaeca824`) backend `32e393e3c814` / web `e478fb3fdb43`; r7 (TR 1.8, baseline `1a831c67`) backend `801d7391a029` / web `2c16545223f1`; **r8 (TR 1.9, baseline `a4a98b5f`):** `openerp/openerp-backend:sme-local` **`15de0cfab7e3`** (digest `sha256:15de0cfab7e32ef01031d226ab84e9692802b34e3117c937e7681c095bab8059`, created 2026-12-28T07:13:07Z, container start 07:15:36Z) + `openerp/openerp-web:sme-local` **`100523df1343`** (digest `sha256:100523df1343d9e9cebd10b4b23bdb47c229371db65bc758013fcbe9ad8e2793`, created 07:14:56Z, start 07:15:59Z), token served `c7c511cb9cb9192e`, served==image 100% (71/71) — trên stack local 4 container (PostgreSQL 16 + Redis 7.2 giữ nguyên volume `openerp-pgdata`/`openerp-storage`, 4 container healthy); diff `1a831c67..a4a98b5f` chỉ `plugins/workflow/web/src/app/workflow-screen.component.html` + docs QA/evidence r7 → **backend source giống hệt `1a831c67`**; host dist **không rebuild r8** (còn từ r6, token `87d8c2df8df42cf7` — deviation `IR-06`/`BUG-837` Low Deferred). Không reset/xóa volume PostgreSQL/Redis; lịch sử PDF tiếng Việt container **Pass** (chi tiết §5/§6).
- **B3/B4/B5 Pending Owner/Architect:** (B3) form `SYSTEM` tier chưa có global cross-tenant row; (B4) `POST /api/v1/crm/settings/duplicate-rules` additive ngoài DES-API §5.14; (B5) Core `ModuleAccessFilter`/`tenant_modules` thật + RLS seeder global role (production cần owner/BYPASSRLS hoặc phương án migration/DBA). **Đã đóng:** Core `source_module` `doctpl.*` → `document-template` (sửa `TASK-816`, `BUG-824` Verified) — outbox `doctpl.email.sent`/`doctpl.output.issued` ghi đúng `source_module='document-template'`, timeline CRM ghi email tự động.
- **`BUG-830` (Medium) + `BUG-831` (Low) Verified r5 (`TR-S14-001` 1.9 §4.17–§4.20, lịch sử r5 + regression r8):** [`BUG-830`](../sprints/sprint_14_plugin_crm/07_items/BUG-830_workflow_inbox_403_console_errors_for_role_holders.md) — role holder `CFO`/`CRM_ADMIN` mở `/apps/workflow` chỉ gọi `GET /api/v1/workflow/tasks/inbox?scope=MINE` (+ `POST /api/v1/workflow/tasks/{id}/actions` khi duyệt/từ chối), 0 request admin-only, 0 HTTP 403, 0 `console.error`/pageerror, 0 banner lỗi, chỉ tab `inbox`; admin `TENANT_ADMIN` giữ đủ 5 tab (inbox/flows/builder/runs/reports); role holder vẫn 403 5 endpoint admin (không nới quyền). [`BUG-831`](../sprints/sprint_14_plugin_crm/07_items/BUG-831_topbar_role_badge_raw_code.md) — TopBar desktop (`#core-topbar-role-badge`) + mobile nav drawer (`#core-mobile-nav-role-badge`) hiển thị nhãn i18n `vi/en` cho 5 role có dấu `_` (17 key `ROLE_*` vi/en parity web/mobile, chuyển ngôn ngữ cập nhật ngay). Fix nằm trong web image **`a11a8a7c188c`** (r5) và các image sau đó; bằng chứng `TR-S14-001` 1.9 §4.17 + [evidence r5](../sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-23-r5/) (`r5-01`–`r5-24`).
- **`BUG-833` (High) + `BUG-834` (Medium) Verified r6 (`TR-S14-001` 1.7; regression r8):** [`BUG-833`](../sprints/sprint_14_plugin_crm/07_items/BUG-833_workflow_task_action_actor_user_id_spoofing.md) — `POST /api/v1/workflow/tasks/{id}/actions` lấy actor từ `TenantContext.userId()`; `actor_user_id` client optional/deprecated, khác caller → 403 `WORKFLOW_ACTOR_MISMATCH` (task không đổi trạng thái/event); kiểm assignee/candidate/self-approval và `REASSIGN`/`CLAIM`/`RETURN` theo actor xác thực; UI workflow/CRM bỏ `actor_user_id` khỏi payload; `CrmWorkflowActorScopeIntegrationTest` 4/4 + regression 13/13 + workflow contracts 8/8. [`BUG-834`](../sprints/sprint_14_plugin_crm/07_items/BUG-834_workflow_inbox_scope_all_role_holder.md) — `WorkflowInboxScope` `MINE`/`CANDIDATE`/`ALL`; scope lạ 400 `WORKFLOW_SCOPE_INVALID`; `ALL` yêu cầu `workflow:instance:read`/`workflow:*`/`*`/platform, thiếu → 403 `WORKFLOW_SCOPE_FORBIDDEN`; `pageThrough`; UI ẩn nút "Tất cả" fail-closed, không gọi `scope=ALL` (kể cả `loadReports`). Bằng chứng `TR-S14-001` 1.9 §4.18/§4.20, evidence r6 `r6-01`–`r6-19`, r8 API 124/124 + backend smoke 15/15.
- **`BUG-838` (High) Verified r7 (regression r8):** [`BUG-838`](../sprints/sprint_14_plugin_crm/07_items/BUG-838_cross_tenant_global_role_permission_mutation.md) — `IamRoleService.updateRolePermissions` dùng `requireTenantRole`; tenant-scoped caller sửa global system role → 409 `IAM_SYSTEM_ROLE_IMMUTABLE`, không đổi `role_permissions`/không audit SUCCESS; live global `AR_ACCOUNTANT` khôi phục 30→27 (26 `crm:*` + `workflow:task:action`); `GlobalRolePermissionIsolationApiTest` 3/3 + IAM regression 16/16; cross-tenant live 409, global role 27→27, tenant-owned role 201/PUT 200/delete 200. Bằng chứng `TR-S14-001` 1.9 §4.19/§4.20, r8 API 124/124.
- **`BUG-839` (Medium) Verified r7 (regression r8):** [`BUG-839`](../sprints/sprint_14_plugin_crm/07_items/BUG-839_workflow_inbox_403_generic_message_no_mine_fallback.md) — `WorkflowScreenComponent.loadInbox`/`loadReports` đọc `err?.code ?? err?.error?.code`; 403 `WORKFLOW_SCOPE_FORBIDDEN` khi scope `ALL` → reset `MINE` + reload 200 + i18n "Bạn không có quyền xem toàn bộ công việc." / "You do not have permission to view all tasks."; mock vi/en + real API 403 (role tạm thu hồi `workflow:instance:read`); 0 raw key/app `console.error`. Bằng chứng `TR-S14-001` 1.9 §4.19/§4.20, r7 `r7-17`, `r7-19`, `r7-23`–`r7-25`.
- **`BUG-840` (Medium) Verified r8:** [`BUG-840`](../sprints/sprint_14_plugin_crm/07_items/BUG-840_workflow_banner_close_button_mobile_touch_target_missing_id.md) — nút đóng banner error/success có `id` ổn định `#workflow-screen-btn-close-error`/`#workflow-screen-btn-close-success` (banner `#workflow-screen-banner-error`/`-success`); mobile `390×844` 67.8×40 px (≥40×40, `touchAudit` 0 bad toàn bộ), desktop 67.8×32/67.3×32 px (32±1), click đóng xóa banner; i18n `Đóng (Esc)`/`Close (Esc)`; mock 403 vi/en, fallback admin, real API 403 desktop+mobile, success banner en mock + thật vi; 0 raw key/app `console.error`; browser 156/156; evidence r8 `r8-17`–`r8-19`, `r8-23`–`r8-28` + `TR-S14-001` 1.9 §4.20 R-16.
- **`BUG-835`/`BUG-836`/`BUG-837` (Low) Open — Deferred theo PM decision 2026-12-28:** [`BUG-835`](../sprints/sprint_14_plugin_crm/07_items/BUG-835_page_header_mobile_h1_truncated.md) — PageHeader `<h1>` mobile `390×844` bị `truncate` (`IR-04`), owner `sdlc-developer`; [`BUG-836`](../sprints/sprint_14_plugin_crm/07_items/BUG-836_ac21_account_merge_wording_reconciliation.md) — AC-21/DES-API wording account merge chỉ vào SoD/workflow khi có công nợ mở (`IR-05`), owner `sdlc-ba` + `sdlc-architect`; [`BUG-837`](../sprints/sprint_14_plugin_crm/07_items/BUG-837_host_dist_tailwind_deviation.md) — host dist `index.html`/`styles.css` khác image/served do phạm vi Tailwind (`IR-06`/deviation), owner `sdlc-developer` + `sdlc-architect`; đích Sprint 15 backlog; không chặn QA Pass/closure theo DoD.
- **`BUG-815` (Medium) Open — Deferred:** kho `bin_mode=SIMPLE` không trừ bin khi reserve; workaround `bin_mode=NONE`; owner `sdlc-developer`, đích Sprint 15 backlog + Architect; không chặn QA Pass.
- **`BUG-832` (Medium) Open — Deferred theo PM decision 2026-12-28:** [`BUG-832`](../sprints/sprint_14_plugin_crm/07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md) — race `CrmSlaService.evaluateReceivables` ghi trùng `crm_processed_events` (`uq_crm_processed_events`) khi UI mở `/settings/apps/crm/receivables` lần đầu gọi song song `aging/summary` + `aging/customers` trên tenant có khoản quá hạn → `aging/customers` HTTP 500 + 1 `console.error`; workaround **reload** (lần 2 trả 200); backend log `duplicate key value violates unique constraint "uq_crm_processed_events"`; không mất dữ liệu, không rò rỉ tenant/scope; owner `sdlc-developer`, đích Sprint 15 backlog + Architect; không chặn QA Pass/closure theo DoD; vẫn Open-Deferred tại `TR-S14-001` 1.9 (không retest sửa; không thuộc phạm vi các fix r6–r8).
- **Contract notes:** `GET /price-lists` chưa có `q`; `/reports/receivables-aging` bỏ qua `aging_bucket`; `note` chỉ có ở submit/accept/convert quotation; `UpdateLeadRequest` không đổi `status`; export CSV-only (`XLSX` 400 `CRM_INVALID_ENUM`); bundle CRM còn warning `900 kB` (error `1.5 MB` đạt).
- **QA sign-off & Not Run (`TR-S14-001` 1.9 — 2026-12-28, baseline `a4a98b5f`):** QA sign-off **PASS phạm vi Sprint 14** (QA retest vòng 8) — AC 34/34 Pass, 0 Critical/High mở, 0 check r8 Fail, `BUG-840` Medium Verified, `BUG-838`/`BUG-839`/`BUG-833`/`BUG-834` Verified, `TASK-820`/`TASK-821`/`TASK-822` QA verified, `TASK-813` QA sign-off r8; `BUG-815`/`BUG-832` Medium + `BUG-835`/`BUG-836`/`BUG-837` Low Open-Deferred; r8: backend smoke 15/15 (`GlobalRolePermissionIsolationApiTest` 3/3 + `CrmWorkflowActorScopeIntegrationTest` 4/4 + `WorkflowCrmContractsIntegrationTest` 8/8 trên DB/Redis QA8 mới) + reference r7 full CRM suite 25 class / 93 test Pass (backend source `1a831c67` == `a4a98b5f`), API 124/124 (PostgreSQL/Redis thật), browser 156/156 (0 app `console.error`), static 71/71 (served==image 100%), cache 6/6, fixtures 8/8, evidence r8 28 ảnh mới (28/28 md5 duy nhất, cross-dir overlap 0, nhúng đủ trong TR 1.9 §4.20); lịch sử kiểm thử 1.0 Fail → 1.1 Fail → 1.2 Pass → 1.3 Fail → 1.4 CONDITIONAL → 1.5 CONDITIONAL → 1.6 PASS → 1.7 FAIL (`BUG-838`/`BUG-839`) → 1.8 FAIL (`BUG-840`) → 1.9 PASS; quyền hiệu lực đo bằng JWT + SQL (`GET /api/v1/auth/me` 404 trên baseline — đính chính nhãn cũ). **Not Run:** F-01…F-10, 4.11–4.19, R-01…R-15 không chạy lại ở r8; full CRM suite không chạy lại r8 (reference r7 cùng backend source); PDF/signed URL/410 expired không chạy lại r8; XLSX export (PM CSV-only), DOCX/HTML & VietQR visual, deep browser regression 10 module cũ, cross-tenant UI browser, real Ionic device, real SMTP (mail mock), locale ngoài `vi`/`en`, host dist r8 stale (`BUG-837` Low Deferred). **Blocked:** 0.
- **Closure:** `TASK-813` QA sign-off Pass (`TR-S14-001` 1.9, 2026-12-28); `TASK-804..822` QA verified/QA Pass; `BUG-810..840` Verified (trừ `BUG-815`/`BUG-832` Medium Open-Deferred và `BUG-835`/`BUG-836`/`BUG-837` Low Open-Deferred — PM decision 2026-12-28); **Owner acceptance đã ghi nhận từ Chủ dự án ngày 2026-12-28 ("ok đóng được sprint 14 rồi")**; Sprint 14 **CHƯA Closed**: independent reviewer post-fix `REV-S14-006` Pending (`REV-S14-005` 1.0 FAIL với `IR-07`/`IR-08` đã fix + QA verified r6–r8), PM Gate DoD `REV-S14-003` 2.0 CHƯA ĐỦ ĐIỀU KIỆN ĐÓNG; PR #192 đã merge tại `bf1133d2` (2026-12-28); follow-up PR #194 open chưa merge; `FEAT-88` chưa Done — guide **không tự ghi Sprint Closed**; giữ điều kiện Gate DES `C-01..C-06`; PM không ký thay Owner/reviewer.

---

## 9. Lịch sử phiên bản

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-developer` | Khung deployment guide Dev handoff (`TASK-812`): yêu cầu, build/đóng gói, migration/backup/rollback |
| 1.1 | 2026-12-23 | `sdlc-pm` / `sdlc-qa` | Đồng bộ `TR-S14-001` 1.2 (QA Retest vòng 2 Pass): served==local/cache/build-token, PDF tiếng Việt trên container, `BUG-815`, Not Run |
| 1.2 | 2026-12-23 | `sdlc-developer` | Sửa `IR-03` cùng `REV-S14-004`: tên event `doctpl.output.issued`, bỏ câu lặp; bump version |
| 1.3 | 2026-12-28 | `sdlc-developer` | Đồng bộ `TR-S14-001` 1.6 (QA sign-off phạm vi Sprint 14, 2026-12-28), `TP-S14-001` 1.1, baseline `71fb4c78`/image `a11a8a7c188c`/`552c856d2e11`/token `c7c511cb9cb9192e`, evidence r5 37 ảnh, `BUG-830`/`BUG-831` Verified + `BUG-832` Open-Deferred; Owner acceptance ghi nhận 2026-12-28; closure **BLOCKED** do `REV-S14-005` 1.0 FAIL (2026-12-28: `IR-07` High/`IR-08` Medium) — PM Gate DoD `REV-S14-003` 1.8 CHƯA ĐỦ ĐIỀU KIỆN ĐÓNG (không ghi Sprint Closed) |
| 1.4 | 2026-12-28 | `sdlc-pm` / `sdlc-ba` | Đồng bộ `TR-S14-001` 1.9 (QA retest vòng 8, QA sign-off PASS phạm vi Sprint 14, 2026-12-28, baseline `a4a98b5f`), `TP-S14-001` 1.4, `DES-API-S08-001` 0.3 §4.1 + `ADR-S14-003` 1.0; baseline/container r8 backend `15de0cfab7e3` + web `100523df1343` (digest đầy đủ), token `c7c511cb9cb9192e`, served==image 100% (71/71), host dist r8 stale (r6 token `87d8c2df8df42cf7`); lịch sử r6/r7/r8 rebuild; `BUG-840` Medium Verified; `BUG-838`/`BUG-839`/`BUG-833`/`BUG-834` Verified; `TASK-820`/`TASK-821`/`TASK-822` QA verified; IAM global role guard; `BUG-815`/`BUG-832` Medium + `BUG-835`/`BUG-836`/`BUG-837` Low Open-Deferred; evidence r8 28 ảnh mới; Owner acceptance ghi nhận 2026-12-28; Sprint 14 CHƯA Closed: independent reviewer post-fix `REV-S14-006` Pending, PM Gate DoD `REV-S14-003` 2.0 CHƯA ĐỦ ĐIỀU KIỆN ĐÓNG, PR #194 open — không ghi Sprint Closed |
