# Developer Guide — Plugin `office-webapp` & PDF Canvas Renderer

| Trường | Giá trị |
| :--- | :--- |
| Mã tài liệu | DEV-S12-001 |
| Phạm vi | Kiến trúc core Office, PDF renderer thuần TypeScript, build/test/debug (cập nhật Modular Monolith SME Sprint 22 — 2026-12-17) |
| Phiên bản / ngày | 1.2 / 2027-01-02 (bổ sung PowerPoint, `verify-part-coverage.mjs` & thư viện độc lập `open-office-webapp@1.1.0`) |
| Liên quan | [UG-S12-001](../06_user_guides/sprint_12_office_webapp_user_guide.md), [DEP-S12-001](../07_deployment_guides/office_webapp_deployment_guide.md) |

> **Cập nhật Sprint 22 (2026-12-17 — Modular Monolith SME):** `office-webapp` là module in-process (`ModuleKey = office-webapp`), dữ liệu 3 bảng `plg_office_*` trong schema thống nhất `public` + `tenant_id` + RLS fail-closed (gộp V12.9.0 + V12.11.0), PU `pu-office-webapp` trỏ `<default>` + GUC/role, API trực tiếp `/api/v1/office/documents/**` (bỏ prefix runtime), UI build vào `dist/modules/office-webapp/main.js`; lưu tệp mặc định `LocalObjectStorage` + volume (MinIO chỉ khi extras profile). `plugin.json`/`migrations/`/`deploy/Dockerfile`/`META-INF/resources` là lịch sử — không dùng runtime. Xem [SYSTEM_BLUEPRINT.md](../system/architecture/SYSTEM_BLUEPRINT.md) 2.0 và [create_new_module_guide.md](create_new_module_guide.md). Code chuyển đổi Sprint 22 đang triển khai — chưa QA Pass.

---

## 1. Cấu trúc module

```
plugins/office-webapp/web/src/app/
├── office-webapp.component.ts/.html/.css   # Shell Word/Excel/PPT/PDF + ribbon + panel
└── core/
    ├── binary/                              # ZIP, XML, OLE2, CRC, magic bytes
    └── office/
        ├── parser.ts                        # Phát hiện định dạng và parse
        ├── pdf-objects.ts                   # PDF object model/parser/filters/page tree
        ├── pdf-fonts.ts                     # Type1/TrueType/Type0 + ToUnicode CMap
        ├── pdf-render.ts                    # Interpreter content stream → canvas + text runs
        ├── pdf.ts                           # ClientPdfReader façade
        ├── pdf-text.ts                      # Search hit model dùng chung
        ├── pdf-annotations.ts               # Highlight/ink/note + serialize
        ├── ppt.ts                           # Reader .ppt legacy (OLE2 CFBF, readOnlyLegacy)
        ├── pptx.ts / pptx-save.ts           # Parse & serialize .pptx (diagrams/charts/media/ink/notes/comments)
        ├── ppt-geometry.ts                  # toStagePoint, resizeBoxByHandle, computeRotationDeg, EMU helpers
        ├── ppt-history.ts                   # Undo/Redo stack (max 50)
        ├── ppt-edit.ts / ppt-objects.ts     # 9 layout, shape CRUD, SmartArt/Chart/Icon/Theme/CustomShow/Ink/Find
        ├── ppt-effects.ts                   # Transitions, Morph pairs, Animation Pane
        └── ppt-export.ts                    # Canvas JPEG >= 1280×720 & PDF export
    └── ui/
        ├── excel/excel-grid.component.*     # Virtual canvas grid Excel
        └── ppt/
            ├── ppt-stage.component.*        # Thumbnails 256px, Stage 16:9/4:3, SVG overlay, Sorter/Master, HUD
            └── ppt-panels.component.*       # Drawers Layouts/Insert/Design/Effects/Comments/Review/CustomShow
```

Mobile dùng lại core qua alias `@plugins/office-webapp/office/*`; **không copy** parser/renderer sang `src/frontend/mobile`.

---

## 2. Luồng PDF

1. `openOfficeFile()` nhận diện `%PDF-` và trả `app: 'pdf'`.
2. `ClientPdfReader.open(bytes)`:
   - `PdfDocument.open` quét object, mở object stream, đọc trailer/catalog, dựng page tree kế thừa `MediaBox`/`CropBox`/`Resources`/`Rotate`.
   - Từ chối `/Encrypt` bằng `OFFICE_ENCRYPTED_FILE_UNSUPPORTED`.
3. `reader.renderPage(index, canvas, cssWidth, dpr, rotation)`:
   - Tính ma trận nền theo `/Rotate` + rotation người dùng.
   - `PdfPageRenderer` đọc content stream (`pageContent`), giải nén Flate/LZW/ASCIIHex/ASCII85/RunLength kèm predictor.
   - Interpreter xử lý path/fill/stroke/clip, text, ảnh, form XObject, inline image, ExtGState alpha.
   - Trả `PdfTextRun[]` (toạ độ chuẩn hoá 0..1, cỡ chữ, góc xoay, font) cho text layer.
4. UI dựng `<canvas>` + lớp `<span>` trong suốt; mỗi lần đổi trang/zoom/xoay đều render lại ở `cssWidth × dpr` để không mờ.
5. Search dùng `reader.textPages()` (trích từ ToUnicode/encoding), không đọc DOM.

### 2.1. Font

- Simple font: `/Widths`, `/FirstChar`, `/MissingWidth`, `/Encoding /Differences`.
- Composite: `/DescendantFonts`, `/W`, `/DW`, `/ToUnicode` (`beginbfchar`/`beginbfrange`).
- Text được vẽ bằng font hệ thống theo Unicode; độ rộng glyph lấy từ PDF metrics. Đây là lựa chọn có chủ đích: không nhúng glyph outline, phù hợp phạm vi “text run cơ bản + ảnh”.

### 2.2. Ảnh

- JPEG (`DCTDecode`) → `createImageBitmap`.
- Flate/RunLength/ASCII → giải mã samples, hỗ trợ 1/2/4/8/16 bpc, DeviceGray/RGB/CMYK, Indexed, ICCBased (N), ImageMask, SMask.
- Ảnh được cache theo `PdfStream` để tránh giải mã lại khi đổi zoom.

### 2.3. Text layer & copy tiếng Việt

- Mỗi text-showing operation tạo một run; run kề nhau cùng style/baseline được gộp để selection tự nhiên.
- Toạ độ lưu dạng phân số nên không phụ thuộc zoom; `font-size` tính theo chiều cao trang.
- `color: transparent` + `user-select: text`; `mark` chỉ đổi nền khi search.

## 2.4. Mở tệp từ module khác trong tab mới

Hợp đồng dùng chung: `src/frontend/shared/office/office-open.ts`.

| Tham số | Ý nghĩa |
| :--- | :--- |
| `docId`, `version` | Tài liệu trong `plg_office_documents`; Office tự gọi storage API. |
| `fileUrl`, `fileName` | Tệp cùng origin (ví dụ signed URL của Employee Documents); Office tải bằng `HttpClient` với phiên người dùng, kiểm tra allowlist và giới hạn 25 MB. |

```ts
import { openOfficeTarget, isOfficeFileName } from '@shared';

if (isOfficeFileName(item.file_name)) {
  openOfficeTarget({ fileUrl: signedUrl, fileName: item.file_name });
}
```

- URL giữ router base (ví dụ `/erp/settings/apps/office-webapp`; route `/apps/office` trong monolith).
- Chỉ mở khi module active: kiểm tra `ModuleHostService.screens()` (manifest `/api/v1/modules/ui-manifest`) có `module_key === 'office-webapp'`; module tắt → ẩn/không mở, empty `MODULE_SCREEN_DISABLED`.
- Không gọi REST API nội bộ của module Office từ module khác (trình duyệt); chỉ mở tab và để Office tải nội dung; tích hợp dữ liệu liên module ở backend in-process qua `api/`/outbox (không REST/gRPC/Kafka nội bộ).
- File Hub trong Office dùng `?drawer=erp`, nhấn dòng gọi `openErpDocumentInNewTab()`.
- Core bắt click link tệp Office cùng origin tại `App.onFileLinkClick`; dùng `officeTargetFromLink()` để lấy URL/tên tệp (fallback `download`/text cho signed URL không có đuôi). Thêm `data-office-ignore` để opt-out; link trong custom element `op-*` được bỏ qua.

---

## 3. Chạy & kiểm thử

```bash
npm run office:test                     # 720 smoke (Word/Excel/PDF/PowerPoint)
npm run office:ui:build                 # Build module -> src/frontend/web/dist/modules/office-webapp
npm run web:build                       # Sprint 22: build 1 web dist + dist/modules/office-webapp/main.js (scripts/build-web-sme.mjs)
npm run mobile:build                    # Ionic
npm run qa:pdf                          # Edge CDP PDF QA (11 desktop + 9 mobile, gradient sh)
node plugins/office-webapp/web/scripts/qa-ppt-full.mjs        # Edge CDP PowerPoint QA (desktop/mobile/geometry/slideshow)
node plugins/office-webapp/web/scripts/verify-part-coverage.mjs # Kiểm chứng bảo toàn 100/100 part trên 11 fixture
node plugins/office-webapp/web/scripts/qa-i18n-keys.mjs       # Kiểm tra 1584 khóa office.* trên 13 locale + standalone
```

> Lưu ý: `office:ui:build` xuất bundle ra `src/frontend/web/dist/modules/office-webapp` với `baseHref` `/modules/office-webapp/`. Script QA tĩnh (`qa-pdf-viewer.mjs`, `qa-ppt-full.mjs`) strip tiền tố `/modules/office-webapp/` khi serve từ thư mục này.

### 3.1. Repo độc lập `open-office-webapp@1.1.0`

- Repository: [`https://github.com/min3rd/open-office-webapp.git`](https://github.com/min3rd/open-office-webapp.git) (nhánh `main`, commit `074292a`).
- **0 import `@shared/*`** (dùng native HTML controls thay thế component host).
- Lưu ý khi đồng bộ file giữa hai repo: `open-erp` dùng `strictNullChecks: true` nên luôn guard `XmlNode | undefined` bằng `?? null`; không ghi đè các file đánh dấu thương hiệu riêng của standalone (`word-pdf.ts`, `office-runtime-config.ts`, `pdf-annotations.ts`).
- Chuỗi kiểm tra bắt buộc trước khi publish: `npm run generate:i18n && npm run typecheck && npm run build && npm test && npm run test:part-coverage && npm run test:entry && npm run pack:test`.

`qa-pdf-viewer.mjs` kiểm:
- 3 fixture text/image/multipage + scan + encrypted.
- Canvas thực sự có pixel, text layer tiếng Việt, search/next, zoom, fit width, rotate, annotation + localStorage.
- Download giữ nguyên SHA-256 bytes gốc.
- In/toàn màn hình, thumbnail, lazy canvas ≤ 3.
- Mobile 390×844 và 844×390: overflow 0, touch ≥ 40 px, page/zoom/search/thumbnail/swipe.
- 0 `console.error`.

Báo cáo: `docs/sprints/sprint_12_office_webapp/08_testing/evidence/task-477-pdf-qa.json`.

---

## 4. Thêm fixture PDF

Đặt tệp trong `plugins/office-webapp/web/samples/` và tham chiếu qua `/samples/<tên>` trong QA script. Với PDF scan, tạo ảnh XObject không có toán tử text; với PDF mã hóa, thêm `/Encrypt` vào trailer.

Kiểm tra nhanh parser:

```bash
node scripts/run-office-smoke.mjs
```

Các ca `pdf reader *` sẽ báo page tree, page size, text runs, rotate, encrypted.

---

## 5. Debug

| Hiện tượng | Kiểm tra |
| :--- | :--- |
| Trang trắng | `reader.textPages()` có text? Kiểm tra `/Contents`, filter, `MediaBox` |
| Text lệch | So `PdfTextRun.x/y/fontSize` với toạ độ PDF; kiểm tra `Tz`, `Tm`, rise |
| Ảnh không hiện | Filter cuối là DCT/JPX? `createImageBitmap` lỗi? SMask/ColorSpace? |
| Search 0 kết quả | PDF scan (không ToUnicode) → thông báo “không có lớp văn bản” |
| Mobile tràn ngang | Canvas phải nằm trong `.op-mv-pdf-scroll` có `overflow:auto`; kiểm `scrollWidth` |

Không dùng `fetch()` trực tiếp hay thư viện PDF bên thứ ba; mọi thao tác qua `ClientPdfReader`.
