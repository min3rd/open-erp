# Developer Guide — Document Template Plugin (Sprint 16)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / phiên bản | DEV-S16-001 / 1.3 |
| Ngày | 2026-12-17 (bổ sung ghi chú Modular Monolith SME theo ADR-S22-001 1.0; lịch sử Sprint 16 giữ nguyên) |
| Đọc trước | [Reading Guide Sprint 16](../sprints/sprint_16_plugin_document_template/00_READING_GUIDE.md) |

> **Cập nhật Sprint 22 (2026-12-17 — Modular Monolith SME):** `document-template` là module in-process (`ModuleKey = document-template`), schema thống nhất `public` + `tenant_id` + RLS fail-closed (V12.7.0 gộp 16 bảng + seed 2 system template; V12.11.0 RLS/grant; policy riêng cho bảng có `scope_level='SYSTEM'`/`is_system_readonly`), PU `pu-document-template` trỏ `<default>` + GUC/role, API trực tiếp `/api/v1/doctpl/**`, cross-module in-process qua `api/`/outbox, public verify qua `DocumentVerifyPort` + `/api/v1/document-verify/{token}` + Public surface Bearer thay `plugin_token`. `plugin.json`, `migrations/`, `deploy/Dockerfile`, `web` build cũ là lịch sử — không dùng runtime. Kiến trúc đích: [SYSTEM_BLUEPRINT.md](../system/architecture/SYSTEM_BLUEPRINT.md) 2.0, [create_new_module_guide.md](create_new_module_guide.md). Code chuyển đổi Sprint 22 đang triển khai — chưa QA Pass.

---

## 1. Bản đồ mã nguồn

```
plugins/document-template/
├── plugin.json                  # manifest 16 entity/51 query — LỊCH SỬ, không đọc runtime trong monolith
├── migrations/                  # V1.0.0 schema, V1.0.1 seed — gộp vào backend V12.7.0 + V12.11.0
├── deploy/Dockerfile            # LỊCH SỬ — module in-process, không container riêng
├── src/main/java/.../doctpl/
│   ├── api/                     # DocumentTemplateErrorCode + interface/port công bố (DocumentVerifyPort impl…)
│   ├── dto/                     # DocumentTemplateDtos (records)
│   ├── enums/                   # 23 enum đồng bộ TS
│   ├── resource/                # REST /api/v1/doctpl/** + signed download; public verify qua Core port
│   ├── service/                 # registry, data source, merge context, output, email, batch, settings, audit
│   ├── entity/ + repository/    # @Entity + @RegisterEntity(moduleKey="document-template") + PanacheRepositoryBase @PersistenceUnit("pu-document-template")
│   └── render/                  # PdfLayoutEngine + DocumentRenderService
└── web/src/
    ├── plugin-main.ts           # <op-document-template-app>, <op-doctpl-output-drawer> (build ra dist/modules/document-template)
    ├── app/pages/               # registry, studio, outputs, emails, batches, settings, verify
    ├── app/studio/              # source-editor (5 bước)
    ├── app/components/          # visual-canvas, preview-renderer
    ├── app/drawers/             # output-drawer
    ├── app/services/            # api, route, ui, merge.util
    └── i18n/{vi,en}.json
```

## 1a. Kiến trúc UI sau thiết kế lại

- `document-template-app.component.*`: nav ngang route-driven (`templates|outputs|emails|batch-jobs|settings`); Studio/Verify là view riêng. `route` property được ưu tiên hơn attribute trong `ngOnInit` để không xoá query khi plugin host tạo lại element.
- `template-registry.component.*`: toolbar tìm/lọc có nhãn; `drawer=columns|detail|create|clone|audit` sống trên URL; bảng composite **Mẫu** (tên + mã), nút **Thiết kế** từng dòng, bấm dòng mở chi tiết.
- `studio.component.*`: 3 vùng. Panel trái `leftPanel=blocks|data` (palette + `layerBands`, hoặc nguồn + trường); panel phải `rightPanel=preview|properties` (mặc định preview, chọn phần tử tự chuyển properties); palette click gọi `addElement(type)` hoặc kéo-thả. Panel trái/phải có `leftOpen`/`rightOpen` đọc từ `left=0`/`right=0`; `focusMode` ẩn cả hai và tạm nâng canvas zoom 75%, thoát thì trả zoom cũ. Dải mở lại ở mép khi panel ẩn.
- `source-editor.component.*`: stepper 5 bước, chọn catalog chỉ đặt `form()`, không tự nhảy bước; footer Tiếp tục/Quay lại/Lưu.
- `DoctplRouteService.navigate` thêm `?` khi path không có query để Core host biết query được xoá có chủ đích; nếu không host sẽ giữ query cũ khi module điều hướng. Trong monolith, `@shared/module-host` thay `@shared/plugin-host`; route `/apps/document-template` giữ deep link, bundle tĩnh `/modules/document-template/main.js`.
- Dev web proxy `/api` (không còn `/plugins-runtime`); `environment.apiBaseUrl=''` same-origin; `DoctplService` dùng base `/api/v1/doctpl` (bỏ `RUNTIME_PREFIX`).
- Module build trong `scripts/build-web-sme.mjs` ra `dist/modules/document-template` (không ghi `META-INF/resources`); backend build một artifact từ `plugins/pom.xml` + `src/backend/pom.xml`.

## 2. Luồng dữ liệu

```
UI → ApiService → /api/v1/doctpl/** (same-origin, Bearer)
   → DocumentTemplateResource → Service → in-process module API (EmployeeDirectoryApi, FormResponseQueryApi,
        WorkflowInstanceQueryApi, OrgDirectoryApi…) / typed repository pu-document-template (schema public + RLS)
                                      → DocLayout AST → PdfLayoutEngine / DOCX / XLSX / HTML
                                      → BlobStore (local/MinIO) + snapshot + ledger
```

- Dữ liệu của module đọc/ghi qua `@Entity`/`PanacheRepositoryBase` trong schema `public` + RLS fail-closed (PU `pu-document-template`, GUC/role trong JTA transaction); không còn `plugin.json.queries[]` runtime hay `PluginDbClient`.
- Cross-module in-process: inject interface trong package `api/` của module sản xuất (DTO record, cùng transaction) hoặc `ModuleEventPublisher`/outbox `module_outbox_events`; không REST/gRPC/Kafka nội bộ, không REST chéo.
- Tenant luôn lấy từ `TenantContext` (token đã xác thực); `PublicDocumentVerifyResource` (`/api/v1/public/document-verify/{token}` anonymous + rate limit) gọi `DocumentVerifyPort` trong `TenantGucTransaction` sau khi kiểm `tenant_modules` document-template ACTIVE; `SignedDocumentResource` dùng tenant Bearer/Public surface theo DES-API §7; signed URL là ngoại lệ capability vì tenant nằm trong HMAC.

## 3. Visual Layout JSON

```json
{
  "version": 1,
  "page": { "preset": "A4", "widthMm": 210, "heightMm": 297, "marginMm": {"top":14,"right":14,"bottom":14,"left":14} },
  "bands": [
    { "type": "HEADER", "heightMm": 30, "elements": [ ... ] },
    { "type": "BODY", "elements": [ ... ] },
    { "type": "FOOTER", "elements": [ ... ] }
  ]
}
```

Element types: `TEXT`, `FIELD`, `TABLE`, `IMAGE`, `SIGNATURE`, `BARCODE`, `LINE`, `BOX`, `PAGE_NUMBER`, `PAGE_BREAK`.
Mỗi element dùng toạ độ mm (`xMm`, `yMm`, `widthMm`, `heightMm`), `fontSizePt`, `bold`, `align`, `binding`/`text`, `columns` cho TABLE/SIGNATURE.

## 4. Merge expressions

- `{{employee.full_name}}`, `{{doc.code}}`, `{{params.note}}`.
- Formatter: `{{amount | formatCurrency}}`, `{{date | formatDate}}`, `{{amount | num2words_vi}}`.
- Loop: `{{#each lines}}{{this.item}} - {{this.amount | formatCurrency}}{{/each}}`.
- Condition: `{{#if approval}}...{{/if}}`.
- Aggregate: `{{sum lines.amount | formatCurrency}}`, `{{count lines}}`.
- Missing path render rỗng (không lộ `{{tag}}`/`null`).

## 5. Thêm nguồn dữ liệu mới

1. Xác nhận module nguồn công bố interface đọc trong package `api/` (ví dụ `EmployeeDirectoryApi`, `FormResponseQueryApi`, `WorkflowInstanceQueryApi`, `OrgDirectoryApi`) hoặc dùng entity/repository của chính module; nếu cần API mới, thêm vào `api/` của module nguồn (không import entity/repository nội bộ module khác).
2. Thêm mục vào `MergeContextService.catalog()` với `fieldSchema` (fieldId/sourceKey/alias/fieldPath/type/cardinality/sensitivity/permission).
3. Nếu dữ liệu mẫu cần, bổ sung `sampleRows()`.
4. Thêm mapping params trong `fetchSource` sang method `api` của module nguồn (phân trang/`pageThrough` nếu cần toàn bộ; module nguồn tắt → xử lý theo DES-API).
5. Nếu là seed SYSTEM, thêm data source trong migration backend (V12.7.0/V12.x), tính lại `schema_hash = sha256(canonical(fieldSchema))` nếu contract còn dùng `/api/v1/doctpl/settings` tương ứng; không sửa migration đã áp dụng.
6. Chạy test backend trên PostgreSQL + Redis thật và kiểm tra module boundary.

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
- `app-table` phải là block-level; `min-w-[...]` wrapper trong scroll container để cột không bị ép.

## 9. Build & test

```bash
# Sprint 22 — module in-process trong một artifact:
mvn -f plugins/pom.xml -pl document-template -am test
mvn -f plugins/pom.xml -DskipTests install
mvn -f src/backend/pom.xml test
npm run web:build            # scripts/build-web-sme.mjs -> dist/modules/document-template/main.js
npm run i18n:check:strict
```

Integration test thật cần PostgreSQL/Redis (MinIO/Mailpit chỉ khi bật extras profile): xem `TASK-S16-008` trong `07_items/`; `@RegisterEntity` phải chuyển `moduleKey="document-template"`, `schema="public"`. Các lệnh CLI `open-erp validate`/`npm run document-template:ui:build` là lịch sử Sprint 16 (Superseded).
