# Hướng Dẫn Triển Khai — Module CRM (`plugins/crm`, Module #11 In-Process) — Sprint 14

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / phạm vi | `DEP-CRM-001` / Sprint 14 — `sprint_14_plugin_crm` (module #11 in-process trong Modular Monolith SME; legacy path `plugins/crm`) |
| Trạng thái / phiên bản / cập nhật | **Final (QA Pass)** — **1.2** / 2026-12-23 — đồng bộ `TR-S14-001` **1.2** (QA Pass, 34/34 AC, 0 Critical/High mở; QA đã rebuild/redeploy `openerp-backend`/`openerp-web` và verify served==local/cache/PDF tiếng Việt); independent reviewer / Owner acceptance / PR merge **Pending**; chưa phải Sprint Closed/Approved |
| Owner / reviewer | `sdlc-developer` (1.0) / `sdlc-qa` (QA `TASK-813`, TR 1.2) / `sdlc-pm` (Gate DoD); independent reviewer **Pending** |
| Đầu vào | [CONF-S14-001 3.0](../sprints/sprint_14_plugin_crm/04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) · [DES-DB-S14-001](../sprints/sprint_14_plugin_crm/06_designs/db/01_DES-DB-S14-001_crm_database_design.md) 1.1 · [DES-ARCH-S14-001](../sprints/sprint_14_plugin_crm/06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) 1.1 · [DES-UI-S14-001](../sprints/sprint_14_plugin_crm/06_designs/ui/01_DES-UI-S14-001_crm_ui_design.md) §7 · [TASK-805](../sprints/sprint_14_plugin_crm/07_items/TASK-805_crm_database_migrations_rls_seed.md) · [TASK-812](../sprints/sprint_14_plugin_crm/07_items/TASK-812_crm_build_docs_i18n_handoff.md) · [local_setup_guide.md](local_setup_guide.md) |
| Đọc trước / đọc tiếp | [00_READING_GUIDE.md](../08_developer_guides/00_READING_GUIDE.md) → [Reading Guide Sprint 14](../sprints/sprint_14_plugin_crm/00_READING_GUIDE.md) → [Developer Guide CRM](../08_developer_guides/crm_developer_guide.md) → [User Guide CRM](../06_user_guides/sprint_14_crm_user_guide.md) |

> **Phạm vi triển khai:** CRM là module thứ 11 in-process trong **một backend Quarkus fast-jar** (`Core + 11 module`), **một web dist same-origin** (`/modules/crm/main.js`), **một PostgreSQL schema `public`** (`tenant_id` + RLS fail-closed dưới `openerp_app`), **một Redis**. Không có container/plugin runtime/gRPC/Kafka/`tenant_<id8>_crm` schema riêng. `TASK-812` **không** rebuild/restart container dùng chung; QA `TASK-813` (Retest vòng 2) đã rebuild/redeploy `openerp-backend` (`d5e1542ae1a9`) + `openerp-web` (`8b7d34223576`) từ working tree, giữ nguyên PostgreSQL/Redis/volume, và verify served==local/cache header/PDF tiếng Việt (xem §5/§6).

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

- **Kết quả QA `TASK-813` (TR-S14-001 1.2 — Pass):** đã rebuild/redeploy `openerp-backend` (`d5e1542ae1a9`) + `openerp-web` (`8b7d34223576`) từ working tree (giữ nguyên PostgreSQL/Redis/volume). Static 58/58 Pass: served==local `index.html` md5 `da61048471c7987d2db93934045b845e` + **11/11** `main.js` + 11 `styles.css` + CRM i18n; build-token served `c7c511cb9cb9192e` khớp meta/`?v=`; đúng **1** `Cache-Control`; `index.html`/SPA fallback `no-cache`, asset hash `immutable`, `/modules/**` `no-cache` (không `immutable`); 404 module không SPA fallback; fresh DCL 57ms/load 122ms, warm 50/51ms, persistent 114/116ms. Client đã cache `index.html`/asset cũ có thể cần hard-refresh 1 lần sau đổi policy. Client đã cache `index.html`/asset cũ có thể cần hard-refresh 1 lần sau đổi policy.

---

## 6. Font PDF tiếng Việt (`document-template`)

- Default font path đã sửa từ `/usr/share/fonts/dejavu/DejaVuSans.ttf` → **`/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf`** (font có thật trong image `openerp-backend`) tại:
  - `plugins/document-template/src/main/resources/application.properties` (`doctpl.pdf.font-path`, `doctpl.pdf.fallback-font-path`);
  - `plugins/document-template/src/main/java/com/vn9melody/openerp/plugins/doctpl/render/PdfLayoutEngine.java` (default value);
  - `src/backend/src/main/resources/application.properties` (cấu hình runtime fast-jar).
- Giữ nguyên env override `DOCTPL_PDF_FONT_PATH` / `DOCTPL_PDF_FALLBACK_FONT_PATH`; nếu mount font khác, set env tới file TTF có glyph tiếng Việt.
- **Giới hạn host Windows test:** không có font DejaVu → test CRM dùng layout ASCII (không assert glyph tiếng Việt). **QA `TASK-813` đã kiểm trên backend container rebuild (TR 1.2):** PDF 4 loại (Báo giá/Đơn hàng/Hợp đồng/RMA) glyph tiếng Việt **11/11**, font `DejaVuSans` Type0; signed URL 200/401/403/404/**410 expired** Pass.

---

## 7. Cấu hình & vận hành liên quan

- **Export CRM:** chỉ `CSV` (`POST /api/v1/crm/reports/export`, `/receivables/aging/export`, `/audit/export`); lưu Redis token `crm:report:export:<tenantId>:<token>` (và token aging/audit) **TTL 900s**; tải qua `GET .../export/{token}` (`text/csv`, `Cache-Control: no-store`); vượt `crm.export.max-rows` (mặc định 20000) → `422 CRM_EXPORT_TOO_LARGE` (không cắt im lặng). XLSX → `400 CRM_INVALID_ENUM` (deviation/backlog Architect/BA — DES-API §5.13 ghi `XLSX/CSV`).
- **Settings tenant US-24:** lưu DB `crm_tenant_settings` (không Redis), validate quyền `crm:settings:manage`, audit Before/After; có hiệu lực cho thao tác mới, không sửa dữ liệu đã ghi. Cấu hình gồm: `lead_layer_enabled`, `currency_code`, `timezone`, `lead_sla_hours`, `preorder_backorder`, `csat_enabled`, `credit_override_enabled`, `discount_approval_threshold_pct/amount`, `sla_work_hours`, `workflow_definition_map`; quản lý rule phân phối Lead, duplicate rule, SLA policy.
- **In-process contracts:** không có REST nội bộ `/api/v1/internal/*`; inventory 3 API công bố, form `FormDefinitionQueryApi`, document-template `DocumentOutputApi` (`render`/`downloadUrl`) + `DocumentEmailApi` (`send`), workflow 8 definition key `crm.*`; outbox `module_outbox_events` idempotent `event_id` (`crm_processed_events`).
- **Route deviation `DEV-S14-ROUTE-01`:** Core `legacyModuleRedirectGuard` rewrite `/apps/crm*` → `/settings/apps/crm*`; root hydrate `/home` bằng `replaceUrl`; Settings tại `/settings/apps/crm/settings` (alias `/apps/crm/settings`). Không sửa Core trong Sprint 14; owner Architect/Core guard (backlog).
- **Health/verify nhanh:** `/q/health/ready` 200; `/api/v1/modules` có `crm` enabled; `/api/v1/modules/ui-manifest` có `/modules/crm/main.js` + screen `/apps/crm`; `GET /api/v1/crm/overview` trả đúng 4 khuôn mẫu; `POST /api/v1/crm/documents/{id}/download-url` trả `SignedUrlDto(url, expires_at)` (URL `/api/v1/doctpl/signed-documents/...`); khi tắt `crm` API trả 403 `MODULE_DISABLED_FOR_TENANT`.

---

## 8. Giới hạn / Not Run (sau QA Pass `TR-S14-001` 1.2)

- **Đã rebuild/redeploy bởi QA `TASK-813`:** `openerp-backend` (`d5e1542ae1a9`) + `openerp-web` (`8b7d34223576`) từ working tree trên stack local 4 container (PostgreSQL 16 + Redis 7.2 giữ nguyên volume); served==local/header/md5, build-token `c7c511cb9cb9192e`, PDF tiếng Việt container **Pass** (chi tiết §5/§6). Không reset/xóa volume PostgreSQL/Redis.
- **B3/B4/B5 Pending Owner/Architect:** (B3) form `SYSTEM` tier chưa có global cross-tenant row; (B4) `POST /api/v1/crm/settings/duplicate-rules` additive ngoài DES-API §5.14; (B5) Core `ModuleAccessFilter`/`tenant_modules` thật + RLS seeder global role (production cần owner/BYPASSRLS hoặc phương án migration/DBA). **Đã đóng:** Core `source_module` `doctpl.*` → `document-template` (sửa `TASK-816`, `BUG-824` Verified) — outbox `doctpl.email.sent`/`doctpl.output.issued` ghi đúng `source_module='document-template'`, timeline CRM ghi email tự động.
- **`BUG-815` (Medium) Open — Deferred:** kho `bin_mode=SIMPLE` không trừ bin khi reserve; workaround `bin_mode=NONE`; owner `sdlc-developer`, đích Sprint 15 backlog + Architect; không chặn QA Pass.
- **Contract notes:** `GET /price-lists` chưa có `q`; `/reports/receivables-aging` bỏ qua `aging_bucket`; `note` chỉ có ở submit/accept/convert quotation; `UpdateLeadRequest` không đổi `status`; export CSV-only (`XLSX` 400 `CRM_INVALID_ENUM`); bundle CRM còn warning `900 kB` (error `1.5 MB` đạt).
- **QA Pass & Not Run (`TR-S14-001` 1.2):** 34/34 AC Pass, 0 Critical/High mở, 143/143 backend, 58/58 static, 10/10 luồng, 6 viewport 169/169, API 136/136, 83 ảnh mới unique/cross-dir overlap 0. **Not Run:** XLSX export (PM CSV-only), DOCX/HTML & VietQR visual, deep browser regression 10 module cũ, cross-tenant UI browser, real Ionic device, real SMTP (mail mock). **Blocked:** 0.
- **Closure:** `TASK-813` QA Pass; `TASK-804..816` QA verified — **Sprint 14 chưa Closed**: Owner acceptance, PR merge, independent reviewer **Pending**; giữ điều kiện Gate DES `C-01..C-06`; không commit/push; PM không ký thay Owner.
