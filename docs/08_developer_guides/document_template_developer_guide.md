# Developer Guide — Document Template Plugin (Sprint 16)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / phiên bản | DEV-S16-001 / 1.2 |
| Ngày | 2026-12-06 |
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

## 1a. Kiến trúc UI sau thiết kế lại

- `document-template-app.component.*`: nav ngang route-driven (`templates|outputs|emails|batch-jobs|settings`); Studio/Verify là view riêng. `route` property được ưu tiên hơn attribute trong `ngOnInit` để không xoá query khi plugin host tạo lại element.
- `template-registry.component.*`: toolbar tìm/lọc có nhãn; `drawer=columns|detail|create|clone|audit` sống trên URL; bảng composite **Mẫu** (tên + mã), nút **Thiết kế** từng dòng, bấm dòng mở chi tiết.
- `studio.component.*`: 3 vùng. Panel trái `leftPanel=blocks|data` (palette + `layerBands`, hoặc nguồn + trường); panel phải `rightPanel=preview|properties` (mặc định preview, chọn phần tử tự chuyển properties); palette click gọi `addElement(type)` hoặc kéo-thả. Panel trái/phải có `leftOpen`/`rightOpen` đọc từ `left=0`/`right=0`; `focusMode` ẩn cả hai và tạm nâng canvas zoom 75%, thoát thì trả zoom cũ. Dải mở lại ở mép khi panel ẩn.
- `source-editor.component.*`: stepper 5 bước, chọn catalog chỉ đặt `form()`, không tự nhảy bước; footer Tiếp tục/Quay lại/Lưu.
- `DoctplRouteService.navigate` thêm `?` khi path không có query để Core host biết query được xoá có chủ đích; nếu không host sẽ giữ query cũ khi plugin điều hướng.
- Dev web phải proxy `/plugins-runtime` (xem `proxy.conf.json`, `proxy.docker.conf.json`) vì `environment.apiBaseUrl=''`.
- Plugin build image: `deploy/Dockerfile` copy đủ POM các module trong reactor trước khi `mvn -pl document-template -am package`.

## 2. Luồng dữ liệu

```
UI → ApiService → Core Gateway /api/v1/plugins/runtime/document-template/api/v1/doctpl/**
   → DocumentTemplateResource → Service → PluginDataClient (gRPC named queries)
                                      → DocLayout AST → PdfLayoutEngine / DOCX / XLSX / HTML
                                      → BlobStore (local/MinIO) + snapshot + ledger
```

- Mọi query DB đi qua `plugin.json.queries[]` (không SQL trong plugin container).
- Cross-plugin chỉ dùng `PluginDataClient.query("<pluginQueryId>", params)`, không REST chéo.
- Tenant luôn lấy từ `TenantContext`; signed URL là ngoại lệ duy nhất vì tenant nằm trong HMAC.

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

1. Xác nhận plugin nguồn có named query `READ` và query nằm trong allowlist (ví dụ `employee.get`).
2. Thêm mục vào `MergeContextService.catalog()` với `fieldSchema` (fieldId/sourceKey/alias/fieldPath/type/cardinality/sensitivity/permission).
3. Nếu dữ liệu mẫu cần, bổ sung `sampleRows()`.
4. Thêm mapping params trong `fetchSource` nếu query cần filter bắt buộc.
5. Nếu là seed SYSTEM, thêm data source trong `V1.0.1`, tính lại `schema_hash = sha256(canonical(fieldSchema))`, cập nhật checksum `plugin.json`.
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
- `app-table` phải là block-level; `min-w-[...]` wrapper trong scroll container để cột không bị ép.

## 9. Build & test

```bash
npm run document-template:ui:build
mvn -f plugins/pom.xml -pl document-template -am test
mvn -f plugins/pom.xml -pl document-template -am -DskipTests package
npm run i18n:check:strict
cd plugins/document-template && node ../../tools/open-erp-cli/bin/open-erp.js validate
```

Integration test thật cần PostgreSQL/Redis/MinIO/Mailpit: xem `TASK-S16-008` trong `07_items/`.
