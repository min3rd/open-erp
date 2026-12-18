# Deployment Guide — Document Template Plugin (Sprint 16)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / phiên bản | DEP-S16-001 / 1.0 |
| Ngày | 2026-12-05 |
| Phạm vi | Plugin `document-template` 1.0.0, Core migration `V9.1.0` |

> **Cập nhật Sprint 22 (2026-12-17 — Modular Monolith SME, ADR-S22-001 1.0):** `document-template` là module in-process `ModuleKey=document-template`, 16 bảng trong schema thống nhất `public` + `tenant_id` + RLS fail-closed (V12.7.0 + V12.11.0), PU `pu-document-template` trỏ `<default>` + GUC/role transaction-local, API trực tiếp `/api/v1/doctpl/**`, UI một web dist tại `/modules/document-template/main.js`. Public verify không còn plugin runtime: `GET /api/v1/public/document-verify/{token}` (anonymous, rate limit) đi qua Core port `DocumentVerifyPort`; public form session dùng `POST /api/v1/public/session/form` (JWT `PUBLIC_SURFACE` 15 phút). Không còn plugin container, Plugin Manager/Runtime Gateway, `plugin.json`/`META-INF/resources` runtime, mTLS/gRPC, schema `tenant_<id8>_document_template`; MinIO/ClamAV là extras tùy chọn, mặc định lưu tệp local. Build: `npm run web:build` + backend một artifact (`mvn -f plugins/pom.xml -pl document-template -am -DskipTests package` rồi backend). Backup/restore/doctor: `npm run sme:backup`/`sme:restore`/`sme:doctor`. Dữ liệu legacy chuyển bằng `npm run sme:migrate-legacy`. Xem [SYSTEM_BLUEPRINT.md](../system/architecture/SYSTEM_BLUEPRINT.md) 2.0, [DES-DB-S22-001](../sprints/sprint_22_modular_monolith/06_designs/db/01_DES-DB-S22-001_unified_schema_rls_legacy_migration.md), [DES-API-S22-001](../sprints/sprint_22_modular_monolith/06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md). Các mục 1–9 dưới đây giữ nội dung Sprint 16 làm lịch sử; code chuyển đổi Sprint 22 đã QA Pass/kiểm chứng thật tại `TR-S22-001` 1.3 (PM DoD `REV-S22-001` 1.1 PASS — đủ điều kiện đóng Sprint; nghiệm thu người dùng Pending; container SME dùng `DOCTPL_STORAGE_DIR=/var/lib/openerp/object-storage/doctpl` trên volume `openerp-storage` — `BUG-711` Verified, render + signed download Pass).

## 1. Thành phần (LỊCH SỬ Sprint 16 — Superseded cho triển khai mới)

---

## 1. Thành phần

| Thành phần | Đường dẫn |
| :--- | :--- |
| Manifest | `plugins/document-template/plugin.json` |
| Backend Quarkus | `plugins/document-template` |
| Frontend component | `plugins/document-template/web` → build vào `src/main/resources/META-INF/resources` |
| Migration tenant | `plugins/document-template/migrations/V1.0.0`, `V1.0.1` |
| Container image | `plugins/document-template/deploy/Dockerfile` |
| Core migration | `src/backend/src/main/resources/db/migration/V9.1.0__document_template_slot.sql` |

## 2. Điều kiện tiên quyết

- Core Open-ERP đã chạy (Quarkus, PostgreSQL, Redis).
- Plugin `org-structure ≥1.1.0`, `catalog ≥1.0.0`, `form ≥1.0.8`, `workflow ≥1.0.13` đã cài/active.
- MinIO/Object Storage profile nếu cần lưu file tập trung (mặc định local fallback `data/document-template-files`).
- TTF Unicode cho PDF tiếng Việt (khuyến nghị Noto Sans hoặc DejaVu Sans).

## 3. Build

```bash
npm run document-template:ui:build
mvn -f plugins/pom.xml -pl document-template -am -DskipTests package
# container image
docker build -f plugins/document-template/deploy/Dockerfile -t open-erp/document-template:1.0.0 .
```

Kiểm tra manifest/checksum:

```bash
cd plugins/document-template
node ../../tools/open-erp-cli/bin/open-erp.js validate
node -e "const fs=require('fs'),c=require('crypto'); const j=require('./plugin.json'); for (const m of j.migrations) console.log(m.file, m.checksum === 'sha256:'+c.createHash('sha256').update(fs.readFileSync('migrations/'+m.file)).digest('hex'))"
```

## 4. Cài đặt

1. Chạy Core migration `V9.1.0__document_template_slot.sql` (tự động khi backend khởi động):
   - seed slot `core.document.print-actions`;
   - đăng ký `plugin_catalog`/`plugin_versions` 1.0.0;
   - seed 13 permission + gán role hệ thống;
   - bổ sung `tenants.allowed_plugins`.
2. Cài plugin vào từng tenant qua Plugin Manager (hoặc API install) để Core tạo schema `tenant_<id8>_document_template` + role `<schema>_app`.
3. `PluginMigrationExecutor` chạy `V1.0.0` (16 bảng/RLS/trigger) và `V1.0.1` (2 seed + tenant policy).
4. Xác nhận `tenant_plugins.status = ACTIVE` và runtime deployment healthy.

### 4.1. Biến môi trường backend plugin

| Biến | Mặc định | Mô tả |
| :--- | :--- | :--- |
| `PLUGIN_DATA_GATEWAY_URL` | — | gRPC Core gateway (`https://backend-dev:9090`) |
| `PLUGIN_DATA_TLS_CA/CERT/KEY` | — | mTLS files |
| `PLUGIN_SERVICE_TOKEN` | — | service token (nếu không dùng tenant header) |
| `DOCTPL_STORAGE_DIR` | `data/document-template-files` | local blob fallback |
| `DOCTPL_SIGNED_SECRET` | dev secret | HMAC signed URL |
| `DOCTPL_VERIFY_SECRET` | dev secret | HMAC QR token |
| `DOCTPL_SECRET_KEY` | dev key | AES-GCM cho SMTP/API secret |
| `DOCTPL_PDF_FONT_PATH` | — | đường dẫn TTF Unicode |
| `DOCTPL_PDF_FALLBACK_FONT_PATH` | `C:/Windows/Fonts/arial.ttf` | fallback dev; container dùng DejaVu |
| `DOCTPL_FRONTEND_URL` | `https://openerp.9ms.io.vn` | tạo webhook URL |
| `QUARKUS_MAILER_HOST/PORT/USERNAME/PASSWORD` | — | SMTP cho kênh `SYSTEM_DEFAULT` |
| `DOCTPL_BATCH_MAX` | `500` | giới hạn bản ghi/lô |
| `DOCTPL_SOD_ACTIVE_APPROVER_COUNT` | `1` | số approver dùng cho policy guard (thay bằng query Core khi có) |

> Đổi secret mặc định ở production. Các secret phải đồng bộ với Core signed passthrough nếu Core xác thực; hiện Core chỉ kiểm tra path marker, plugin kiểm tra HMAC/TTL.

## 5. Lưu trữ & backup

- Object key: `<tenantId>/document-template/<uuid>.<ext>`; local fallback nằm dưới `DOCTPL_STORAGE_DIR`.
- Backup định kỳ:
  ```bash
  pg_dump -Fc -n "tenant_<id8>_document_template" -f doctpl_<id8>_<date>.dump
  ```
- Khôi phục: dừng plugin → `pg_restore --clean --if-exists` → set `tenant_plugins.installed_version` cũ → ACTIVE.
- Không `DROP SCHEMA` khi uninstall; audit/snapshot phải giữ theo thời hạn lưu trữ.

## 6. Health & giám sát

- `GET /q/health` trên container plugin.
- Log lỗi render/PDFBox, gateway timeout, mail failure.
- Ledger append-only ghi `DOWNLOAD/PRINT/EMAIL_*/QR_VERIFIED/BATCH_GENERATED`.
- Kiểm tra dung lượng `/tmp`/volume storage và font PDF.

## 7. Rollback

1. Dừng plugin/tenant.
2. Restore dump schema tenant.
3. Hạ `installed_version` về bản cũ trong `tenant_plugins`.
4. Nếu Core migration `V9.1.0` cần rollback: chỉ disable plugin, không xóa slot/permission (an toàn cho tenant khác); dọn dữ liệu theo runbook.
MD
cat > docs/08_developer_guides/document_template_developer_guide.md <<'MD'
# Developer Guide — Document Template Plugin (Sprint 16)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / phiên bản | DEV-S16-001 / 1.0 |
| Ngày | 2026-12-05 |
| Đọc trước | [Reading Guide Sprint 16](../sprints/sprint_16_plugin_document_template/00_READING_GUIDE.md) |

---

## 1. Bản đồ mã nguồn

```
plugins/document-template/
├── plugin.json                  # manifest 16 entity, 51 query, UI manifest
├── migrations/                  # V1.0.0 schema, V1.0.1 seed
├── deploy/Dockerfile
├── src/main/java/.../doctpl/
│   ├── api/                     # DocumentTemplateErrorCode
│   ├── dto/                     # DocumentTemplateDtos (records)
│   ├── enums/                   # 23 enum đồng bộ TS
│   ├── resource/                # REST + signed download + internal verify
│   ├── service/                 # registry, data source, merge context, output, email, batch, settings, audit
│   └── render/                  # PdfLayoutEngine + DocumentRenderService
└── web/src/
    ├── plugin-main.ts           # <op-document-template-app>, <op-doctpl-output-drawer>
    ├── app/pages/               # registry, studio, outputs, emails, batches, settings, verify
    ├── app/studio/              # source-editor (5 bước)
    ├── app/components/          # visual-canvas, preview-renderer
    ├── app/drawers/             # output-drawer
    ├── app/services/            # api, route, ui, merge.util
    └── i18n/{vi,en}.json
```

## 2. Luồng dữ liệu

```
UI → ApiService → Core Gateway /api/v1/plugins/runtime/document-template/api/v1/doctpl/**
   → DocumentTemplateResource → Service → PluginDataClient (gRPC named queries)
                                      → docLayout → PdfLayoutEngine/DOCX/XLSX/HTML
                                      → BlobStore (local/MinIO) + snapshot + ledger
```

- Mọi query DB đi qua `plugin.json.queries[]` (không SQL trong plugin container).
- Cross-plugin chỉ dùng `PluginDataClient.query("<pluginQueryId>", params)`, không REST chéo.
- Tenant luôn lấy từ `TenantContext`; signed URL là ngoại lệ duy nhất vì tenant nằm trong HMAC.

## 3. Visual Layout JSON

Xem `DocumentTemplateDtos`/`doctpl.model.ts`. Tóm tắt:

```json
{
  "version": 1,
  "page": { "preset": "A4", "widthMm": 210, "heightMm": 297, "marginMm": {...} },
  "bands": [
    { "type": "HEADER", "heightMm": 30, "elements": [ ... ] },
    { "type": "BODY", "elements": [ ... ] },
    { "type": "FOOTER", "elements": [ ... ] }
  ]
}
```

Element types: `TEXT`, `FIELD`, `TABLE`, `IMAGE`, `SIGNATURE`, `BARCODE`, `LINE`, `BOX`, `PAGE_NUMBER`, `PAGE_BREAK`.

## 4. Merge expressions

- `{{employee.full_name}}`, `{{doc.code}}`, `{{params.note}}`.
- Formatter: `{{amount | formatCurrency}}`, `{{date | formatDate}}`, `{{amount | num2words_vi}}`.
- Loop: `{{#each lines}}{{this.item}} - {{this.amount | formatCurrency}}{{/each}}`.
- Condition: `{{#if approval}}...{{/if}}`.
- Aggregate: `{{sum lines.amount | formatCurrency}}`, `{{count lines}}`.
- Missing path render rỗng (không lộ `{{tag}}`/`null`).

## 5. Thêm nguồn dữ liệu mới

1. Xác nhận plugin nguồn có named query `READ` và query nằm trong allowlist (ví dụ `employee.get`).
2. Thêm mục vào `MergeContextService.catalog()` với `fieldSchema` (fieldId/sourceKey/alias/fieldPath/type/cardinality/sensitivity/permission).
3. Nếu dữ liệu mẫu cần, bổ sung `sampleRows()`.
4. Thêm mapping params trong `fetchSource` nếu query cần filter bắt buộc.
5. Nếu là seed SYSTEM, thêm data source trong `V1.0.1` và tính lại `schema_hash = sha256(canonical(fieldSchema))`, cập nhật checksum `plugin.json`.
6. Chạy `open-erp validate` + unit test.

## 6. Renderer

- `PdfLayoutEngine`: PDFBox; font Unicode load từ `doctpl.pdf.font-path` → fallback → classpath `/fonts/NotoSans-Regular.ttf` → Helvetica (mất dấu).
- Table: repeat header khi sang trang; signature `keepTogether`; footer `{{page}}/{{pages}}`.
- DOCX: POI XWPF; XLSX: POI XSSF; HTML: CSS page mm.
- Ảnh QR/Barcode: ZXing → PNG → PDFBox image.

## 7. API contract

- Base path `/api/v1/doctpl`; 4 archetype `ApiResponse`; JSON snake_case (`quarkus.jackson.property-naming-strategy=SNAKE_CASE`).
- Error code UPPER_SNAKE trong `DocumentTemplateErrorCode`; params map dùng key cố định.
- Idempotency: `idempotency_key` cho render/email/batch; data source `row_version`; signed URL TTL.

## 8. Frontend conventions

- 100% component tách `.html`; không `.spec.ts`.
- `@shared` Table/Drawer/Badge/Select/Input/Icon/Tabs; URL state qua `DoctplRouteService` (`op:route-change`).
- Zero emoji; 100% i18n `vi/en` (đồng bộ sang 13 locale core).
- Sticky table: wrapper `overflow-auto`, `thead` sticky, footer ngoài; context menu desktop + action sheet mobile ≥40px.

## 9. Build & test

```bash
npm run document-template:ui:build
mvn -f plugins/pom.xml -pl document-template -am test
mvn -f plugins/pom.xml -pl document-template -am -DskipTests package
npm run i18n:check:strict
cd plugins/document-template && node ../../tools/open-erp-cli/bin/open-erp.js validate
```

Integration test thật cần PostgreSQL/Redis/MinIO/Mailpit: xem `TASK-S16-008` trong `07_items/`.
MD
echo guides written