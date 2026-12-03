# [TR-S12-012] QA Sign-off — Trình xem PDF thuần TypeScript, Text Layer, Search, Annotation & Mobile

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S12-012 / Test report — QA gate / Sprint 12 |
| Trạng thái / phiên bản / cập nhật | **ĐẠT GATE PDF** / 1.0 / 2026-12-03 |
| Baseline | Branch `fix/office-excel-sort-filter` + working tree 2026-12-03; bundle `office-webapp` build 11:00 ICT |
| Owner / reviewer | QA/QC Agent / PM & Chủ dự án |
| Phạm vi | `TASK-477`, phần PDF của `TASK-478`, `FEAT-51` |
| Bằng chứng | [`task-477-pdf-qa.json`](evidence/task-477-pdf-qa.json), [`task-477-pdf-search.md`](evidence/task-477-pdf-search.md), ảnh `pdf-*.png` |
| Script | [`qa-pdf-viewer.mjs`](../../../../plugins/office-webapp/web/scripts/qa-pdf-viewer.mjs) |

---

## 1. Kết luận

**PDF ĐẠT GATE.** Trình xem PDF đã được chuyển từ `<iframe>` trình duyệt sang **renderer thuần TypeScript + Canvas** theo đặc tả `TASK-477`:

- Parser PDF tự xây: object/xref stream, object stream, page tree kế thừa, Flate/LZW/ASCIIHex/ASCII85/RunLength + predictor.
- Font Type1/TrueType/Type0, `/Widths`/`/W`, `ToUnicode` CMap → text layer tiếng Việt đúng vị trí, copy được.
- Render path/fill/stroke/clip, text, ảnh JPEG/Flate/Indexed/ImageMask/SMask, form XObject, inline image, ExtGState alpha.
- Lazy render 1 canvas/trang; thumbnail dạng `<img>` dữ liệu, tải theo nhu cầu; 0 thư viện bên thứ ba.
- Mobile 390×844 dùng lại core, canvas scroll trong khung, overflow 0, touch ≥ 40 px, search + thumbnail drawer + swipe.

**0 finding `Critical`/`High`/`Medium`/`Low`.** 0 `console.error` trên toàn bộ 19 ca desktop + mobile.

---

## 2. Kết quả thực thi

| Hạng mục | Lệnh / ca | Kết quả |
| :--- | :--- | :--- |
| Smoke core | `npm run office:test` | **652 passed, 0 failed** (gồm 8 ca PDF mới: page tree, page size, text runs, search, Flate, rotate, encrypted) |
| Web build | `npm run office:ui:build` | **PASS** (3.09 MB initial — warning budget có từ trước, không phải lỗi) |
| Mobile build | `npm run mobile:build` | **PASS** (lazy `office-viewer-page` 422.72 kB) |
| i18n | `qa-i18n-keys.mjs` / `i18n:check:strict` | 0 missing (xem mục 6) |
| PDF QA desktop | `qa-pdf-viewer.mjs` | **PASS** 11 nhóm |
| PDF QA mobile | `qa-pdf-viewer.mjs` | **PASS** 8 nhóm |
| Console | CDP `Runtime.consoleAPICalled` + `Log.entryAdded` | **0 error / 0 exception** |
| Canvas budget | Desktop text/multipage | **1 canvas** DOM (≤ 3 theo AC-477-09) |

### 2.1. Desktop 1440×1000

| Ca | Kết quả đo |
| :--- | :--- |
| Text fixture `pdf-qa-text.pdf` | 2 trang; 816×1056 canvas; text `Open-ERP Office WebApp - Page 1`; 1 run; non-white pixels > 0; 2 thumbnail |
| Chuyển trang | Trang 2 đúng nội dung; URL `?page=2` |
| Tìm “Page” | `1 / 2` → next `2 / 2`; mark trên trang; “zzz” → `0 kết quả` |
| Zoom | 100% → 200% (816 → 1632 px), canvas backing store theo kịp; **Vừa chiều rộng** 1240 px ≤ vùng đọc |
| Xoay | 90° đổi 816×1056 → 1056×816; text run angle `1.57 rad`; xoay đủ 4 lần trở về 0° |
| Annotation | Highlight tạo 1 shape; localStorage có key `office.pdf.annotations.*`; nút **Xuất kèm chú thích** bật |
| In / Toàn màn hình | Gọi `window.print()` và `requestFullscreen()` |
| Tải xuống | `pdf-qa-text.pdf` 933 B; **SHA-256 trùng bytes gốc** `8072e919…c5ded7` |
| Ảnh + tiếng Việt | `pdf-qa-image.pdf`: text layer `Ảnh & Markup ABC Đoạn văn bản thường.`, pixel ảnh > 500 |
| Multipage | `pdf-qa-multipage.pdf`: 2 trang, 9 run, `Báo cáo Sprint 12`, bảng “Hạng mục/Trạng thái” |
| Mã hóa | `OFFICE_ENCRYPTED_FILE_UNSUPPORTED`, có nút mở tệp khác |
| Scan | Ảnh đỏ Flate hiển thị; tìm kiếm báo “Tài liệu không có lớp văn bản” |

### 2.2. Mobile Ionic

| Ca | Kết quả đo |
| :--- | :--- |
| 390×844 portrait | `scrollWidth = innerWidth = 390`, `overflowX = 0`; 0 nút < 40×40; 9 run tiếng Việt; pager `1 / 2` |
| Chuyển trang + zoom | Trang `2 / 2`, URL `?page=2`; zoom 100→150%, canvas 366→549 px, overflow vẫn 0 |
| Tìm kiếm | `1/1`, mark trên trang |
| Thumbnail drawer | 2 ảnh thumbnail, bấm nhảy trang |
| Swipe ngang | Vuốt trái đổi trang 1 → 2 |
| Tải xuống | `pdf-qa-multipage.pdf` 140.840 B; SHA-256 trùng bytes gốc |
| 844×390 landscape | `overflowX = 0`, canvas và top bar giữ nguyên |
| PDF mã hóa / scan | Báo đúng mã lỗi; scan báo “không có lớp văn bản” |
| Console | 0 error sau toàn bộ luồng |

---

## 3. Đối chiếu Acceptance Criteria `TASK-477`

| AC | Nội dung | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- |
| AC-477-01 | 3 fixture text/image/multipage đúng trang, zoom 50/100/200 | **PASS** | `report.desktop.text/image/multipage`, `zoom` |
| AC-477-02 | Copy giữ dấu tiếng Việt; search “tài liệu” highlight | **PASS** | `task-477-pdf-search.md`, text layer `Ảnh/Đoạn văn bản/Báo cáo` |
| AC-477-03 | PDF mã hóa báo đúng mã, không treo | **PASS** | `report.desktop.encrypted`, `mobile.encrypted` |
| AC-477-04 | Mobile 4 định dạng `scrollWidth ≤ innerWidth` | **PASS** (PDF 390/390; Word/Excel/PPT đã ký trước) | `report.mobile.portrait/landscape` |
| AC-477-05 | Touch target ≥ 40 px | **PASS** (`smallTouchCount = 0`) | `report.mobile.portrait` |
| AC-477-06 | Mobile chuyển trang bằng nút và swipe | **PASS** | `report.mobile.nextZoom`, `swipe` |
| AC-477-07 | Mobile 844×390 không tràn | **PASS** | `report.mobile.landscape` |
| AC-477-08 | Mobile tải file + fallback | **PASS** (nút tải top bar; fallback anchor có sẵn) | `office-viewer.page.ts#download` |
| AC-477-09 | Desktop chỉ render trang trong viewport (canvas ≤ 3) | **PASS** (1 canvas) | `report.desktop.text.canvases` |
| AC-477-10 | 0 `console.error` cả 2 chế độ | **PASS** | `consoleErrors = 0` |
| AC-477-11 | Rotate 90/180/270 + fullscreen + thumbnail | **PASS** | `report.desktop.rotate`, thumbnails, fullscreen |
| AC-477-12 | Annotation lưu/mở lại; xuất bản sao kèm annotation | **PASS** | `report.desktop.annotation`, `exportPdfAnnotated` |
| AC-477-13 | Mobile xoay ngang + search + thumbnail drawer | **PASS** | `report.mobile.search/thumbnails/landscape` |

---

## 4. Đối chiếu FR chính

| Nhóm FR | Nội dung | Bằng chứng |
| :--- | :--- | :--- |
| 477-F01/F02 | Render `MediaBox`/`Rotate`, scale theo DPR; chỉ trang hiện tại | `pdf-render.ts#render`, 1 canvas |
| 477-F03 | Toolbar trang/zoom/fit/download/print | Ảnh desktop, `qa-pdf-viewer.mjs` |
| 477-F04 | Text layer định vị, copy tiếng Việt | `PdfTextRun`, `.op-pdf-textrun` |
| 477-F05 | Search + next/prev + 0 kết quả | `report.desktop.search` |
| 477-F06/F07 | Mã hóa / scan | `report.desktop.encrypted/scan` |
| 477-F08 | Tải xuống giữ bytes gốc | SHA-256 khớp |
| 477-F09 | Print | `window.print()` + `@media print` |
| 477-F10–F19 | Mobile read-only, top bar, zoom, swipe, touch, overflow, download, dùng chung core | `report.mobile.*`, alias mobile |
| 477-F20/F21 | Rotate/fullscreen/thumbnail | `report.desktop.rotate`, thumbnails |
| 477-F22 | Highlight/ink/note/eraser lưu + xuất bản sao | `report.desktop.annotation` |
| 477-F23 | Mobile search + thumbnail drawer | `report.mobile.search/thumbnails` |

---

## 5. Thay đổi mã chính

| File | Nội dung |
| :--- | :--- |
| `core/office/pdf-objects.ts` | Parser object/xref/object stream, page tree, filters, predictor |
| `core/office/pdf-fonts.ts` | Simple/Type0 font, ToUnicode CMap, widths, glyph names |
| `core/office/pdf-render.ts` | Content interpreter → Canvas + `PdfTextRun[]`; ảnh, clip, XObject |
| `core/office/pdf.ts` | `ClientPdfReader` façade; sửa `MediaBox` width/height |
| `office-webapp.component.*` | Canvas + text layer, fit/fullscreen/print, search highlight, annotation, URL `page/rot`, download bytes gốc, nút xuất kèm chú thích |
| `mobile/office-viewer.page.*` | Canvas PDF, search, thumbnail drawer, swipe, zoom |
| `styles.css`, mobile css | Canvas/text layer/thumbnails/print/fullscreen |

---

## 6. i18n & tuân thủ

- Thêm khóa `office.pdf.fitWidth`, `office.pdf.noTextLayer`, `office.pdf.thumbnails`, `office.pdf.exportAnnotated` vào **13 locale** Web + Mobile + dictionary plugin (`vi`/`en`).
- Không emoji; nhãn qua `TranslatePipe`; icon SVG tái dùng (`page_fit`, `print`).
- Không thêm thư viện PDF/Canvas bên thứ ba.
- Mobile không copy parser; dùng alias `@plugins/office-webapp/office/*`.

Chạy lại:

```bash
node plugins/office-webapp/web/scripts/qa-i18n-keys.mjs
npm run i18n:check:strict
```

---

## 7. Tồn đọng & ngoài phạm vi

| Mục | Trạng thái |
| :--- | :--- |
| PowerPoint (`TASK-476`, QA/tài liệu PPT) | Tạm dừng theo yêu cầu chủ dự án 2026-12-03; ngoài phạm vi đóng Sprint 12 |
| PDF form/ký số, chỉnh sửa PDF gốc, OCR | Ngoài đặc tả `TASK-477` mục 6 |
| Safari/Firefox | Ngoài phạm vi Chromium/Edge của Sprint |
| Shading gradient phức tạp | Renderer bỏ qua `sh` (không thuộc phạm vi text + ảnh cơ bản) |

Không có bug `Critical`/`High`/`Medium`/`Low` mở cho PDF tại thời điểm ký.

---

## 8. Kết luận gate

- `TASK-477`: **Done**.
- Phần PDF của `TASK-478` và `FEAT-51`: **Done**; phần PowerPoint chuyển sang backlog `TASK-548`.
- Điều kiện DoD Sprint 12: **0 item `Critical`/`High` tồn đọng**; PDF không còn `Open`; PowerPoint ngoài phạm vi đóng.

QA/QC Agent — 2026-12-03.
