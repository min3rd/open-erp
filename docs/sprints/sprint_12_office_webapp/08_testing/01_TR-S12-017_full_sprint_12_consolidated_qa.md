# [TR-S12-017] QA tổng hợp toàn bộ Sprint 12 — Plugin Office WebApp

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S12-017 / Test report tổng hợp / Sprint 12 |
| Trạng thái / phiên bản / cập nhật | **PASS** — 0 `Critical`/`High`/`Medium` còn mở; `BUG-279`..`BUG-285` đã `Resolved` & retest 2026-12-04 / 1.2 / 2026-12-04 |
| Baseline | Commit `cc88a8d8` (`fix/office-excel-sort-filter`); Office bundle rebuild `2026-12-04 16:33 ICT` (`main.js` 2.781.799 B); lượt 1.0 không sửa mã sản phẩm. Hậu QA 2026-12-04 sửa `BUG-279`..`BUG-285` và retest trên bundle mới |
| Môi trường | Windows 10 Pro 19045, Node v24.15.0, Microsoft Edge headless CDP; backend Quarkus 3.15.1/Java 21 (`openerp-backend-dev`:8088), PostgreSQL 16, Redis 7, MinIO, Core Web dev `:4200`, 8 plugin containers trên network `openerp-net` |
| Tenant / user | `integration-office` (`815326cf-1a59-4c18-bb70-605399d6c6d8`) / `integration@example.com` |
| Phạm vi | Word, Excel, PDF, Shell, ERP Storage/Share, Mobile, i18n, Open-in-Office, tích hợp 8 plugin, hiệu năng file lớn; PowerPoint ngoài phạm vi đóng |
| Báo cáo bị thay thế | TR-S12-SLICE, TR-S12-002 … TR-S12-016 — đã gom và xoá theo chỉ đạo `2026-12-04`; toàn bộ JSON/ảnh/log bằng chứng giữ nguyên trong `evidence/` |

---

## 1. Kết luận điều hành

Lượt retest chạy lại toàn bộ gate chức năng trên bundle HEAD, backend thật (PostgreSQL 16 + Redis 7 + MinIO) và stack 8 plugin đang `ACTIVE`:

- **Word, Excel, PDF, Shell, ERP Storage, Open-in-Office và tích hợp plugin đều vượt qua** các gate tự động/browser.
- **0 finding `Critical`/`High`.** Phát hiện **2 hồi quy `Medium`**:
  1. [`BUG-279`](../07_items/BUG-279_office_standalone_dark_url_state_overridden_by_host_theme.md) — `?dark=1` ở chế độ standalone bị effect theme host ghi đè khi nạp mới/F5.
  2. [`BUG-280`](../07_items/BUG-280_excel_context_menu_bottom_right_overflow.md) — Context Menu Excel ở góc phải-dưới tràn 11 px khỏi viewport, item “Ghi chú ô” bị cắt 6 px.
- Các hồi quy cũ **`BUG-276`** (Excel hit-target), **`BUG-277`** (Office theo theme Core), **`BUG-278`** (File Hub mở tab mới) đã được kiểm chứng lại và vẫn `Resolved`.
- **PowerPoint** vẫn ngoài phạm vi đóng theo `CONF-S12-001` 1.3; `TASK-476`/`TASK-548` giữ `Open` trong backlog.

Kết luận QA: **ĐẠT phạm vi chức năng đóng Sprint 12**, đủ điều kiện DoD “0 `Critical`/`High`”; 2 `Medium` mới cần được đưa backlog hoặc sửa trước bàn giao khách hàng.

---

## 2. Môi trường & dữ liệu kiểm thử

| Thành phần | Giá trị |
| :--- | :--- |
| Backend | Docker `openerp-backend-dev`, Quarkus 3.15.1, health `UP`; PostgreSQL/Redis health `UP` |
| Hạ tầng | `openerp-postgres-primary` (16-alpine), `openerp-redis` (7.2-alpine), `openerp-minio` |
| Plugin runtime | 8 container: catalog 1.0.0, org-structure 1.1.3, employee 1.2.2, form 1.0.8, workflow 1.0.13, attendance 1.0.0, in-app-notification 1.0.10, office-webapp 1.0.0 — tất cả `ACTIVE` |
| Core Web | Angular dev server `http://localhost:4200` (compile 54,3 s) |
| Office bundle | `office:ui:build` PASS; plugin container office-webapp được cập nhật bundle mới (kiểm tra `main.js` phục vụ = 2.781.799 B, có `op-host-dark`) |
| Employee bundle | Build lại `employee-plugin` PASS (`main.js` 464,14 kB); hash trùng bundle container đang chạy |
| Dữ liệu | Tenant integration 8 plugin ACTIVE; Employee `INT-001`; 2 employee documents `sample.docx` (`d7602732…` v2, `33d7c0ca…` v1); Office doc QA `qa-retest.docx` (v2, 895 B) |
| Baseline mã | `cc88a8d8`; chỉ sửa test-harness (`qa-excel-full-ui-audit.mjs`, `qa-office-open.mjs`, screenshot scripts), không sửa mã sản phẩm |

---

## 3. Ma trận gate

| # | Gate | Lệnh / driver | Kết quả |
| :-: | :--- | :--- | :--- |
| 1 | Manifest + smoke core | `npm run office:test` | **659/659 PASS** |
| 2 | Office UI build | `npm run office:ui:build` | **PASS** (3,10 MB initial; cảnh báo budget có từ trước) |
| 3 | Office server build | `npm run office:server:build` | **BUILD SUCCESS** |
| 4 | Backend test thật | `npm run office:server:test` | **20/20 PASS, 0 skip**; `POSTGRES_IT_OK`, `MINIO_IT_OK` |
| 5 | Core Web build | `npm run web:build` | **PASS** (20,8 s) |
| 6 | Mobile build | `npm run mobile:build` | **PASS** (36,8 s; cảnh báo CSS `office-viewer.page.css` 7,66 kB > 4 kB có từ trước) |
| 7 | Employee plugin build | `ng build employee-plugin` | **PASS** (`main.js` 464,14 kB) |
| 8 | Word formats | `qa-word-formats.mjs` | **PASS** — 10 desktop + 5 mobile, 0 console |
| 9 | Word table properties | `qa-word-table-props-e2e.mjs` | **PASS** — Table Properties, Split Table, nested merge |
| 10 | Word views/layout | `qa-word-views.mjs` | **PASS** — autoHyphenation, settings rel, download |
| 11 | Word panels/modals | `qa-word-panels-modals.mjs` | **PASS** — 50 panel, overlay/stacking/mobile, merge 4 bước |
| 12 | Word merged cells | `qa-word-merged-cells.mjs` | **PASS** — tài liệu 546 trang giữ rowspan/colspan |
| 13 | Word UI dual-mode | `qa-word-ui.mjs` | **PASS** — mobile `overflow=0`, page width 377,97 px |
| 14 | Word 365 parity | `qa-word-web-365-parity.mjs` | **PASS (exit 0)** — `urlHydrateCheck = { dark: true, shellDark: true, nativeSpellcheck: "false" }`; 0 console |
| 15 | Word subrange real input | `npm run qa:word-subrange` | **PASS** — 2 span, bold + italic bằng chuột/phím thật |
| 16 | Word authoring E2E | `qa-word-authoring-e2e.mjs` | **PASS (exit 0)** — `COM_OK=True paras=14 tables=1`, 0 console; `subRangeCheck` synthetic đã bỏ khỏi điều kiện gate (xem F3) |
| 17 | Word visual regression | `office:ui:visual:diff` | **12/12 trong ngưỡng** — pixel lệch tối đa 0,1% (mean 0,05), còn lại 0% |
| 18 | Word visual audit | `office:ui:visual` | **PASS** — 116 surface, 167 vi phạm `Low` (spacing 105, hit-target 62), **0 High/Medium**, 0 new vs baseline |
| 19 | Excel inventory + authoring | `qa-excel-full-ui-audit.mjs --phase=inventory,authoring` | **19/19 PASS**, 0 finding, 0 console |
| 20 | Excel ribbon sweep | `--phase=ribbon_sweep` | **135 classic + 102 single-line PASS**, 0 finding, 0 console |
| 21 | Excel layout/occlusion | `qa-excel-ui-layout-audit.mjs` | **PASS** — 9 tab × 1440/1280/1024 + single-line: 0 group label bị che, 0 caret occlusion, 0 control bị cắt; 9/9 panel, 3 shared drawer không occlusion; 0 console |
| 22 | Excel visual regression | `qa-excel-visual-regression.mjs` | **12/12 ảnh, drift 0,00%** |
| 23 | Excel 365 parity | `qa-excel-web-365-parity.mjs` | **PASS** — classic 48/31/102/32/32/26, 9 tab, single-line, mobile overflow 0, touch 40 |
| 24 | Excel authoring E2E | `qa-excel-authoring-e2e.mjs` | **PASS** — autocomplete/hint/F4, spill, fill handle, paste, `.xlsx` 4.587 B, DV dropdown |
| 25 | Excel function matrix | `npm run office:evidence:excel` + `npm run qa:excel-oracle` | **155 case kỳ vọng độc lập PASS, 0 FAIL**; **649 công thức scalar (635 đánh giá, 0 lệch) + 38 công thức array/spill (0 lệch), phủ 500/505 hàm**; 505 hàm đăng ký; **5 hàm còn lại chưa kiểm chứng** (FORECAST.ETS×4, TBILLEQ); 12 hàm volatile/định nghĩa/ODDL/ODDF đã test; 746 probe tên `UNVERIFIED`; recalc 10k **~93-101 ms** |
| 26 | Excel persistence | `--phase=persist` | **PASS** — `.xlsx` 4.214 B, 3 sheet trước/sau, `E2 =SUM(B2:B3)` giữ, CSV BOM, blank export 1 sheet `BlankSaveTest` |
| 27 | PDF viewer | `npm run qa:pdf` | **PASS 20 nhóm** (11 desktop + 9 mobile), 0 console |
| 28 | Open-in-Office | `npm run qa:office-open` | **PASS** — `fileUrl`, File Hub mở tại chỗ, `docId` deep link |
| 29 | Plugin integration | `qa-plugin-office-integration.mjs` | **PASS** — 8 plugin ACTIVE, 7 UI screen, Employee→Office, 0 console, 0 plugin-data warning |
| 30 | Theme Core → Office | `qa-plugin-office-theme.mjs` | **PASS** — start/File Hub/Word light↔dark, `sameDocument=true`, 0 console |
| 31 | File Hub mở tại chỗ | `qa-office-filehub-inplace.mjs` | **PASS** — `inPlace=true`, `newTabAction=true`, 0 console |
| 32 | Plugin screenshots | `qa-plugin-office-screenshots.mjs` + mobile | **PASS** — 11 desktop + 9 mobile screen; 84 warning console từ plugin khác (attendance), 0 lỗi scope Office |
| 33 | Hiệu năng file lớn | `npm run office:bench:large` | **PASS** — PDF 546 trang open 1.228,4 ms, text trang đầu 18,3 ms, toàn bộ 5.578,1 ms, cache 0,3 ms; DOCX 1,2 MB 1.085,4 ms; RAM sau 370,45 MB |
| 34 | i18n Office | `qa-i18n-keys.mjs` | **PASS** — 13 locale, 1.550 key, 0 missing |
| 35 | i18n strict Web+Mobile | `npm run i18n:check:strict` | **PASS** — 100%, 0 missing/extra |
| 36 | Docs link/ID | `check-docs.mjs docs/sprints/sprint_12_office_webapp` | **PASS** — 143 file, 1.197 link, 516 item, 19 document ID, 0 lỗi sau hợp nhất |

---

## 4. Phủ sóng chức năng

### 4.1. Shell & điều hướng — 6/6 nhóm client

- Title bar `48`, tab `31`, ribbon classic `102`, single-line `44`, formula bar `32`, status bar `26` (±1 px) — đo trong Word parity và Excel parity.
- Menu `File`: Mới/Mở/Lưu/Lưu ERP/Tải bản sao/Xuất/In/Chia sẻ; `Alt+Q`, context menu chuột phải, mini toolbar, command search, status bar, dark/light.
- Route-driven state: `?tab=`, `?drawer=`, `?nav=`, `?zoom=`, `?ribbon=`, `?dark=`, `?mode=`; Back/Forward, F5 và toggle trong phiên đều PASS (`BUG-279` đã sửa; shell tối được khôi phục cùng trang).
- Excel route params `?tab=view&formulabar=0&gridlines=0&headings=0` được ghi khi toggle; sau F5 không có tài liệu mở nên app trở về start screen (hành vi kiến trúc đã ghi nhận, không phải lỗi mới).

### 4.2. Word — 21/21 nhóm client

| Nhóm | Kiểm chứng chính | Kết quả |
| :--- | :--- | :--- |
| Ribbon 10 tab (Home → Help) | Word 365 parity, ribbon overflow, command search | PASS |
| Trang & phân trang | `qa-word-merged-cells` 546 trang; views/layout; visual diff | PASS |
| Bảng, gộp/tách ô, bảng lồng | table-props E2E, merged-cells E2E, authoring E2E | PASS |
| Định dạng ký tự/đoạn, style | authoring E2E, visual audit | PASS |
| Find/Replace, navigation pane | parity, panels, authoring | PASS |
| Comment, track changes | authoring E2E, parity | PASS |
| Header/footer, page number, TOC | formats rich fixture, authoring E2E | PASS |
| Ảnh/object/equation/chart | formats rich, round-trip, visual | PASS (phạm vi client) |
| Đa định dạng `.docx/.doc/.rtf/.odt/.dotx/.xml/.docm` | formats E2E | PASS; `.docm` chặn đúng `OFFICE_MACRO_FILE_UNSUPPORTED` |
| Xuất `.docx`/PDF/Markdown | authoring E2E, Word COM | PASS (`COM_OK=True`) |
| Mobile 390×844 | formats mobile, UI, parity mobile | PASS — overflow 0, touch 40 |

### 4.3. Excel — 29/29 nhóm client

| Nhóm | Kiểm chứng chính | Kết quả |
| :--- | :--- | :--- |
| 9 tab ribbon classic + single-line | ribbon sweep 135 + 102 control; layout audit | PASS |
| Canvas grid, formula bar, IME, Alt+Enter, `Ctrl+;`, `Ctrl+Enter` | authoring 19 bước | PASS |
| 505 hàm Excel Web đăng ký, autocomplete, hint, F4, spill, fill handle | **155 case có kỳ vọng độc lập PASS, 0 FAIL**; 746 probe tên hàm `UNVERIFIED`; authoring E2E PASS |
| CF 5 nhóm, DV 3 tab, AutoFilter/Sort/Data tools | authoring E2E, ribbon sweep | PASS |
| Table/Slicer/Pivot/Chart/Picture/Shape/Hyperlink | ribbon sweep, layout panel, function evidence | PASS |
| Page Layout, Print Area, Breaks, RTL, `.xls` legacy | ribbon sweep, persist | PASS |
| Review, threaded comments, protection, spelling/a11y | shell/modes, ribbon sweep | PASS |
| View/Sheet Views/Ink/Draw | ribbon sweep, visual/mobile | PASS |
| Export `.xlsx`/`.csv`, blank workbook | persist | PASS (3 sheet, công thức giữ, CSV BOM, blank 1 sheet) |
| Mobile 390×844 | full UI visual/mobile | PASS — overflow 0, target ≥ 40 |
| Context menu chuột phải | shell phase | PASS — 17 mục, clamp viewport, Dán đặc biệt mở popover |

> Layout audit đo 15 popover: 7 mở trực tiếp trong lượt đo, 8 mục còn lại được phủ bởi ribbon sweep 237 control (click thật + kiểm tra state); 0 `console.error`.

### 4.4. PDF — 3/3 nhóm client

- Renderer thuần TypeScript + Canvas, text layer tiếng Việt, search/next, zoom/fit, rotate, annotation lưu/mở lại, thumbnail, download giữ bytes gốc, print/fullscreen; PDF mã hóa/scan báo đúng mã.
- Desktop 1440×1000: 11 nhóm PASS, 1 canvas/trang.
- Mobile 390×844 + 844×390: 9 nhóm PASS, overflow 0, touch ≥ 40, search/thumbnail/swipe/download.
- 0 `console.error`.

### 4.5. Mobile Ionic

- Word: 5 định dạng, overflow 0, touch ≥ 40.
- Excel: mobile 390×844 overflow 0, small targets 0; parity mobile 19 control, min height 40.
- PDF: mobile 9 nhóm PASS.
- `mobile:build` PASS; lazy `office-viewer-page` vẫn là chunk riêng.

### 4.6. PowerPoint — 0/19 nhóm trong phạm vi đóng

- `TASK-476` (stage/SVG overlay/slideshow/transition/animation) và `TASK-548` (QA/ảnh/User Guide PPT) giữ **`Open` backlog** theo `CONF-S12-001` 1.3; không tính `Done`/`Deferred` và không đánh giá trong báo cáo này.

### 4.7. ERP Storage, Share & API

- `POST /api/v1/plugins/runtime/office-webapp/api/v1/office/documents` → tạo document `qa-retest.docx`.
- `PUT .../{id}/content` multipart `sample.docx` 895 B → **version 2**, checksum `5b425e779a88b8dadeaf15715393d9065749c2df10954776dcb0b9ead8e62d75`.
- `GET .../{id}/content` → 895 B, SHA-256 trùng bytes gửi; header `ETag`, `X-Document-Version: 2`.
- Không token → `401`; document không tồn tại → `404`.
- Backend thật: `OfficeAccessPolicyTest` 6, `OfficeDocumentServicePostgresTest` 2, `OfficeDocumentResourceGatewayTest` 1, `OfficeBlobStoreMinioTest` 1, `OfficeBlobStoreTest` 4, `OfficeDocumentValidationTest` 3, `OfficeDocumentDtoTest` 2, `PluginManifestContractTest` 1 — tổng **20/20**.
- ACL/share và cô lập tenant được kiểm chứng bằng policy tests trên PostgreSQL thật; không phát hiện bypass trong phạm vi gate.

---

## 5. Tích hợp với các plugin khác

### 5.1. Trạng thái plugin & UI manifest

| Plugin | Version | Ledger | UI screen |
| :--- | :--- | :--- | :--- |
| `catalog` | 1.0.0 | **ACTIVE** | (không có screen; quản trị core) |
| `org-structure` | 1.1.3 | **ACTIVE** | `/apps/organization` |
| `employee` | 1.2.2 | **ACTIVE** | `/apps/employee` |
| `form` | 1.0.8 | **ACTIVE** | `/apps/form` |
| `workflow` | 1.0.13 | **ACTIVE** | `/apps/workflow` |
| `attendance` | 1.0.0 | **ACTIVE** | `/apps/attendance` |
| `in-app-notification` | 1.0.10 | **ACTIVE** | `/apps/in-app-notification` |
| `office-webapp` | 1.0.0 | **ACTIVE** | `/apps/office` |

`GET /api/v1/plugins/ui-manifest` trả **7 screen** cho tenant, gồm `office-webapp`; tất cả screen mount thành công trên Core Web, 0 `console.error` trong luồng Office.

### 5.2. Employee → Office (live browser)

1. Upload `sample.docx` 895 B vào hồ sơ `INT-001` qua Employee plugin.
2. Employee API tạo signed URL (TTL ngắn), tải trực tiếp 200, bytes 895.
3. Mở `/settings/apps/employee` → hồ sơ → tab **Tài liệu** → nút icon **Mở bằng Office** (tooltip, component dùng chung `app-file-row`).
4. Nút mở tab mới tới `/settings/apps/office-webapp?fileUrl=<signed-url>&fileName=sample.docx`.
5. Office hiển thị đúng nội dung Word: `Báo cáo Sprint 12`, tiếng Việt, bảng `Hạng mục/Trạng thái`; `result=PASS`, `errors=[]`.

### 5.3. Theme, File Hub & shared file row

| Hạng mục | Kết quả |
| :--- | :--- |
| Core light → Office start | `hostDark=false`, surface `#f3f2f1`; ảnh `integration-office-theme-start-light-1440.png` |
| Core dark → Office start | `hostDark=true`, surface `rgb(20,20,20)`; ảnh `integration-office-theme-start-dark-1440.png` |
| Core dark → File Hub | nền `rgb(37,36,35)`, chữ `rgb(230,230,230)`; ảnh `integration-office-theme-file-hub-dark-1440.png` |
| Word đang mở, dark→light→dark | page `rgb(41,41,41)` → `rgb(255,255,255)` → `rgb(41,41,41)`, `sameDocument=true`; 3 ảnh tương ứng |
| File Hub `?drawer=erp` → bấm dòng | nạp vào editor hiện tại, đóng drawer, `window.open=0`, URL bỏ `drawer=erp`; ảnh `integration-office-filehub-opened-in-place-1440.png` |
| Context Menu → “Mở trong tab mới” | tạo đúng 1 tab `?docId=…&version=2` |
| Employee tab Tài liệu | dùng `<app-file-row>`: nút mở Office và tải xuống icon-only + tooltip; meta `Hợp đồng lao động · vN` |

### 5.4. Ảnh nghiệm thu tích hợp

| Màn hình | Preview |
| :--- | :--- |
| Dashboard | ![Dashboard](evidence/integration-screen-dashboard-1440.png) |
| Employee | ![Employee](evidence/integration-screen-employee-1440.png) |
| Form | ![Form](evidence/integration-screen-form-1440.png) |
| Workflow | ![Workflow](evidence/integration-screen-workflow-1440.png) |
| Attendance | ![Attendance](evidence/integration-screen-attendance-1440.png) |
| Organization | ![Organization](evidence/integration-screen-org-structure-1440.png) |
| In-app Notification | ![Notification](evidence/integration-screen-in-app-notification-1440.png) |
| Office start | ![Office start](evidence/integration-screen-office-start-1440.png) |
| Office File Hub | ![Office File Hub](evidence/integration-screen-office-file-hub-1440.png) |
| Employee documents + nút Office | ![Employee docs](evidence/integration-screen-employee-documents-1440.png) |
| Office mở tài liệu Employee | ![Office employee doc](evidence/integration-screen-office-employee-doc-1440.png) |

> Bộ ảnh Mobile `390×844` cho 9 screen nằm tại `evidence/integration-screen-*-390.png` (danh mục `plugin-office-screenshots-mobile.json`). Harness ảnh ghi nhận **84 console warning** từ các plugin khác (attendance API nền), **0 lỗi thuộc scope Office**; luồng live integration trên `ng-serve` ghi nhận 0 `console.error`.

---

## 6. Findings & phân loại

| # | Mô tả | Mức độ | Loại | Xử lý |
| :-: | :--- | :--- | :--- | :--- |
| F1 | `?dark=1` standalone bị effect `hostTheme` ghi đè khi nạp mới/F5; URL mất `dark` | Medium | Sản phẩm | [`BUG-279`](../07_items/BUG-279_office_standalone_dark_url_state_overridden_by_host_theme.md) — **`Resolved` 2026-12-04**, parity gate PASS |
| F2 | Context Menu Excel góc phải-dưới tràn 11 px; item “Ghi chú ô” bị cắt 6 px | Medium | Sản phẩm | [`BUG-280`](../07_items/BUG-280_excel_context_menu_bottom_right_overflow.md) — **`Resolved` 2026-12-04**, clamp theo rect thật + 17 mục, shell gate PASS |
| F3 | `qa-word-authoring-e2e` sub-range synthetic dùng `Range` bị Angular re-render làm mất selection | Low | Test harness | Đã bỏ khỏi điều kiện pass/fail của authoring E2E; đường thật `qa:word-subrange` (chuột + Ctrl+B/I) **PASS** và vẫn là gate riêng |
| F4 | Word visual audit: 167 vi phạm `Low` (spacing 105, hit-target 62) | Low | UI polish | Baseline accepted; 0 new, 0 High/Medium |
| F5 | Screenshot harness: 84 console warning từ `attendance` | Low | Môi trường/harness | Tách `warnings`; 0 lỗi scope Office |
| F6 | Full Excel audit lần đầu báo 6 `tab_switch_failed` High và 1 blank-export Critical | Low | Test harness | Đã xác minh false positive bằng probe độc lập; reload giữa classic/single + chờ sheet tab → rerun 0 finding (trừ `BUG-280`) |

Không còn finding `Critical`/`High`/`Medium` mở. `BUG-279` và `BUG-280` đã được sửa và retest ngày 2026-12-04; chi tiết bản sửa nằm trong từng item và §9.

---

## 7. Item & hồi quy

| Item | Trạng thái sau retest |
| :--- | :--- |
| `BUG-276` Excel Single/Review hit-target | `Resolved` — sweep 135 + 102 control hit-test PASS |
| `BUG-277` Office theme Core | `Resolved` — theme PASS, `sameDocument=true` |
| `BUG-278` File Hub mở tab mới | `Resolved` — in-place PASS, context menu new-tab PASS |
| `BUG-279` standalone dark URL | **`Resolved`** — parity gate exit 0, `dark/shellDark = true` |
| `BUG-280` context menu overflow | **`Resolved`** — `ctxClamped=true`, 17 mục, paste-special mở được |
| `BUG-281` formula engine lệch Office | `Resolved` — 155 case kỳ vọng độc lập PASS, 0 FAIL |
| `BUG-282` table gallery alias/audit | `Resolved` — 60/60 preset; audit 0 missing dispatch |
| `BUG-283` native spellcheck gạch sai | `Resolved` — `spellcheck=false`, parity assert PASS |
| `BUG-284` Shift+Click vùng ô bảng | `Resolved` — `qa-word-table-props-e2e` PASS, chọn 4 ô |
| `BUG-285` thiếu phím tắt Excel | `Resolved` — `Ctrl+Space`/`Shift+Space`/`Ctrl+Shift+L` + định dạng số; authoring E2E PASS |
| `BUG-286` thiếu drag-move vùng ô | `Resolved` — kéo viền vùng chọn, cập nhật công thức tham chiếu; E2E `DRAG_MOVE` + `DRAG_MOVE_FORMULA` PASS |
| `TASK-476` / `TASK-548` PowerPoint | `Open` backlog, ngoài phạm vi đóng Sprint 12 |
| Word 47/47 item | Giữ `Done`; gate Word PASS, `BUG-279` Resolved |
| Excel 26/26 item | Giữ `Resolved`/`Done`; gate Excel PASS, `BUG-280` Resolved |
| PDF `TASK-477` 13/13 AC | Giữ `Done`; gate PDF PASS |

---

## 8. Bằng chứng & cách tái lập

### 8.1. Lệnh chính

```bash
npm run office:test
npm run office:ui:build
npm run office:server:build
npm run office:server:test
npm run web:build
npm run mobile:build
npm --prefix src/frontend/web exec ng build employee-plugin
npm run office:evidence:excel
npm run qa:excel-oracle
npm run qa:excel-array-oracle
npm run office:ui:visual:diff
npm run office:ui:visual
npm run qa:pdf
npm run qa:office-open
npm run qa:word-subrange
npm run office:bench:large
npm run i18n:check:strict
node plugins/office-webapp/web/scripts/qa-word-formats.mjs
node plugins/office-webapp/web/scripts/qa-word-table-props-e2e.mjs
node plugins/office-webapp/web/scripts/qa-word-views.mjs
node plugins/office-webapp/web/scripts/qa-word-panels-modals.mjs
node plugins/office-webapp/web/scripts/qa-word-merged-cells.mjs
node plugins/office-webapp/web/scripts/qa-word-ui.mjs
node plugins/office-webapp/web/scripts/qa-word-web-365-parity.mjs
node plugins/office-webapp/web/scripts/qa-word-authoring-e2e.mjs
node plugins/office-webapp/web/scripts/qa-excel-full-ui-audit.mjs --phase=inventory,authoring
node plugins/office-webapp/web/scripts/qa-excel-full-ui-audit.mjs --phase=ribbon_sweep
node plugins/office-webapp/web/scripts/qa-excel-full-ui-audit.mjs --phase=shell_and_modes,persist,visual_mobile_dark
node plugins/office-webapp/web/scripts/qa-excel-ui-layout-audit.mjs
node plugins/office-webapp/web/scripts/qa-excel-visual-regression.mjs
node plugins/office-webapp/web/scripts/qa-excel-web-365-parity.mjs
node plugins/office-webapp/web/scripts/qa-excel-authoring-e2e.mjs
node plugins/office-webapp/web/scripts/qa-plugin-office-integration.mjs
node plugins/office-webapp/web/scripts/qa-plugin-office-theme.mjs
node plugins/office-webapp/web/scripts/qa-office-filehub-inplace.mjs
node plugins/office-webapp/web/scripts/qa-plugin-office-screenshots.mjs
node plugins/office-webapp/web/scripts/qa-plugin-office-screenshots-mobile.mjs
node plugins/office-webapp/web/scripts/qa-i18n-keys.mjs
node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_12_office_webapp
```

### 8.2. Artifact chính

| Nhóm | File |
| :--- | :--- |
| Word authoring/parity | `evidence/word-authoring-e2e-report.json`, `evidence/word-web-365-parity-report.json`, `evidence/word-subrange-real-input.json` |
| Word formats/table/merge | `evidence/qa-word-formats-evidence.json`, `evidence/word-table-props-e2e-report.json`, `evidence/word-merged-cells-report.json`, `evidence/word-command-audit.json` (309 item, 0 missing dispatch, i18n 0 missing) |
| Word visuals | `evidence/word-visual-qa-report.json`, `evidence/visual/` (baseline 12 ảnh) |
| Excel | `evidence/excel-full-qa-report.json`, `evidence/excel-ui-audit.json`, `evidence/task-475-functions.csv`, `evidence/task-475-functions-summary.json`, `evidence/task-475-perf.json`, `evidence/visual-excel/` |
| PDF/Open | `evidence/task-477-pdf-qa.json`, `evidence/office-open-in-new-tab.json`, ảnh `pdf-*.png`, `office-*.png` |
| Integration/theme/File Hub | `evidence/plugin-office-integration-report.json`, `evidence/plugin-office-theme-report.json`, `evidence/office-filehub-inplace-report.json`, ảnh `integration-*.png` |
| Perf | `evidence/office-large-file-bench.json` |
| Logs lượt chạy | `evidence/qa-2026-12-04/*.log` |

---

## 8.2. Hậu QA 2026-12-04 — sửa lỗi & kiểm chứng lại

| Hạng mục | Trước | Sau |
| :--- | :--- | :--- |
| `BUG-279` dark URL standalone | F5 mất `?dark=1`, shell sáng | `hostThemeProvided` chỉ bật khi Core truyền theme; standalone khôi phục `wordDark` + `wordChromeDark`; parity `dark=true`, `shellDark=true` |
| `BUG-280` context menu | tràn 11 px, cắt item cuối | clamp theo `getBoundingClientRect()` thật; 17 mục; Dán đặc biệt/Chèn ô/Xóa ô/Xóa mở popover thật; `ctxClamped=true` |
| Native spellcheck | Edge gạch đỏ từ tiếng Việt đúng | `spellcheck="false"` trên stage/header/footer; proofing riêng của app vẫn bật |
| Function matrix | 1.010 case “PASS” chỉ vì không trả `#NAME?` | 155 case có kỳ vọng độc lập; **649 scalar/635 đánh giá/0 lệch + 38 array/0 lệch, phủ 486 hàm**; 746 probe tên hàm `UNVERIFIED` |
| Formula đúng sai | — | Sửa `ISBLANK("")`, `WEEKDAY(...,2)`, `ROUND/ROUNDUP/ROUNDDOWN` âm, `MOD` dấu số chia, `EDATE` cuối tháng, `TEXT("%"/#,##0)`, `NUMBERVALUE`, `YEARFRAC` 30/360, `TRUNC` digits, `ODD`, `N`, `ROWS/COLUMNS`, `QUARTILE.EXC`, `DB`, `IPMT/PPMT`, `TIMEVALUE`, `AND/OR` text, `PRODUCT()`; smoke **679/679**; Excel COM oracle 635/0 lệch + array 38/0 (500 hàm) |
| Word table gallery | 60 lệnh style chỉ khớp regex, 1 preset resolve nhầm alias | Smoke áp **60/60** preset import; `tableStylePresetOf` ưu tiên preset gallery hơn alias cũ |
| Word table Shift+Click | Mousedown reset anchor → chỉ chọn 1 ô | Giữ anchor khi Shift; gate chuột thật chọn **4 ô**, 4 đoạn thân còn nguyên |
| Excel drag-move | Không kéo được viền vùng chọn | Thêm pointer drag trên viền, `moveRange` handler, cập nhật ref công thức ngoài vùng; E2E A1:B2 → D4:E5 và B1 → D1 PASS |
| QA honesty | Authoring E2E exit `1` nhưng báo cáo ghi PASS; Excel audit exit `0` dù có finding High | Authoring gate exit `0` (sub-range synthetic chuyển sang gate chuột thật); Excel audit exit `1` khi còn finding Medium+ / console error |
| Excel audit harness | Tab click theo index lệch khi contextual tab xuất hiện; route test chạy trên single-line thiếu 2 toggle | Click tab theo nhãn; reload classic + mở sample trước route test; full audit **135 classic/102 single, 0 finding** |

---

## 9. Kết luận

- **QA PASS phạm vi chức năng đóng Sprint 12**: Word, Excel, PDF, Shell, ERP Storage, Mobile, Open-in-Office và tích hợp 8 plugin đều chạy thật trên stack đầy đủ; **0 `Critical`/`High`**.
- **Bản sửa hậu QA 2026-12-04**: `BUG-279` (dark URL standalone + shell chrome) và `BUG-280` (context menu clamp + bổ sung mục Office-like) đã `Resolved`, retest PASS. Không còn `Critical`/`High`/`Medium` mở.
- **PowerPoint** không được tính `Done`: tạm dừng theo `CONF-S12-001` 1.3, giữ `Open` backlog.
- Bộ 16 báo cáo cũ đã được thay thế bằng báo cáo tổng hợp này; mọi bằng chứng JSON/ảnh/log vẫn giữ trong `08_testing/evidence/`.

QA/QC Agent — 2026-12-04.

---

## 10. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-04 | QA retest toàn Sprint 12 trên `cc88a8d8`; hợp nhất TR-S12-SLICE/002…016; mở `BUG-279`, `BUG-280` Medium | QA/QC Agent |
| 1.1 | 2026-12-04 | Sửa & retest `BUG-279`/`BUG-280`; tắt native spellcheck để dùng proofing riêng như Office Web; correction function matrix: 155 case có kỳ vọng độc lập (trước đây 1.010 case chỉ kiểm tra tên hàm không trả `#NAME?`); sửa ISBLANK/WEEKDAY/ROUND/EDATE/TEXT/NUMBERVALUE/YEARFRAC; authoring E2E exit 0 | Developer + QA/QC |
| 1.2 | 2026-12-04 | Bổ sung `BUG-281`..`BUG-285`: formula engine (ROUNDUP/ROUNDDOWN/MOD/PRODUCT/AND/OR/XOR), table gallery 60/60, Shift+Click ô bảng, native spellcheck, phím tắt Excel; smoke **679/679** | Developer + QA/QC |
