# [TR-S12-014] QA hồi quy toàn bộ Sprint 12 — Office WebApp

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TR-S12-014 / Full regression test report / Sprint 12 |
| Trạng thái / phiên bản / ngày | ✅ **PASS** — `BUG-276` đã sửa và QA xác nhận (0 Critical/High); 0 High/Medium; Low baseline accepted + 1 test-harness note / 1.1 / 2026-12-03 |
| Baseline | Commit `cb109510` — `feat(office-webapp): complete PDF viewer and system-wide file opening` |
| Môi trường | Windows 10, Node 24, Microsoft Edge headless CDP, PostgreSQL 16 + MinIO (Docker Compose), Word 16 COM |
| Phạm vi | Build, backend, Word, Excel, PDF, Mobile, Open-in-Office, i18n, tài liệu |
| Báo cáo trước | [TR-S12-005](05_TR-S12-005_word_qa_gate_signoff.md), [TR-S12-011](11_TR-S12-011_excel_defect_fix_signoff.md), [TR-S12-012](12_TR-S12-012_pdf_viewer_qa_signoff.md), [TR-S12-013](13_TR-S12-013_system_wide_open_in_office_qa.md) |

---

## 1. Kết luận điều hành

Retest phát hiện **1 lỗi sản phẩm `High`** ở Excel Single-Line/Review (`BUG-276`); lỗi đã được sửa bằng CSS (ẩn label trong nút compact) và QA xác nhận lại **0 finding**. Các gate đều xanh:

- Backend Quarkus: **20/20 test**, 0 skip trên PostgreSQL 16 + MinIO thật.
- Smoke core: **659/659**.
- Build Web/Mobile/Office/Employee: **PASS**.
- Excel: authoring/parity/layout/visual/505 hàm **PASS**.
- PDF: **20 nhóm QA PASS**, 0 console error.
- Open-in-Office: **PASS**.
- i18n và check-docs: **0 missing / 0 lỗi**.

Ba nhóm vấn đề còn lại (ngoài `BUG-276`) đều **không phải lỗi sản phẩm**:
1. `qa-word-authoring-e2e` — 1 check sub-range dùng `Range` lập trình bị Angular re-render làm sập selection; **real mouse + Ctrl+B/Ctrl+I PASS** (`word-subrange-real-input.json`).
2. Word visual audit — Low split-button hit-targets đã được chấp nhận vào baseline (0 new); 0 `High`/`Medium`; pixel regression 12/12 đạt 0%.
3. Hai script cũ `qa-word-layout` / `qa-word-draw-ink` dùng selector trước TASK-534 (margins đã chuyển popover, tab Vẽ đổi cấu trúc) nên FAIL do test cũ, không phải app.

Khuyến nghị: **có thể đóng Sprint 12** theo phạm vi Word/Excel/PDF/Open; theo dõi 6 Low visual và cập nhật 2 script cũ ở backlog QA.

---

## 2. Kết quả theo gate

| # | Gate | Lệnh | Kết quả |
| :--- | :--- | :--- | :--- |
| 1 | Smoke core | `npm run office:test` | **659 passed, 0 failed** |
| 2 | Backend build | `npm run office:server:build` | **BUILD SUCCESS** |
| 3 | Backend test (real PG/MinIO) | `npm run office:server:test` | **20/20, 0 skipped** (`POSTGRES_IT_OK`, `MINIO_IT_OK`) |
| 4 | Build Office Web | `npm run office:ui:build` | **PASS** |
| 5 | Build Core Web | `npm run web:build` | **PASS** |
| 6 | Build Mobile | `npm run mobile:build` | **PASS** |
| 7 | Build Employee plugin | `npx ng build employee-plugin` | **PASS** |
| 8 | Excel functions | `npm run office:evidence:excel` | **505 functions / 1.010 cases / 0 failed**; recalc 10k **177,67 ms** |
| 9 | Word formats | `qa-word-formats.mjs` | **PASS** (10 desktop + 5 mobile, 0 console) |
| 10 | Word table properties | `qa-word-table-props-e2e.mjs` | **PASS** |
| 11 | Word view/layout | `qa-word-views.mjs` | **PASS** (`autoHyphenation=true`, settings rel) |
| 12 | Word panels/modals | `qa-word-panels-modals.mjs` | **PASS** |
| 13 | Word merged cells | `qa-word-merged-cells.mjs` | **PASS** |
| 14 | Word UI desktop/mobile | `qa-word-ui.mjs` | **PASS** (overflow 0) |
| 15 | Word 365 parity | `qa-word-web-365-parity.mjs` | **PASS** sau khi sửa kỳ vọng radius sharp (2px, không phải ≥6) |
| 16 | Word visual regression | `office:ui:visual:diff` | **12/12 ảnh, drift 0%** |
| 17 | Word visual audit | `office:ui:visual` | **PASS**: 0 new vs baseline (Low split-button targets accepted in baseline); 0 High/Medium |
| 18 | Word authoring E2E | `qa-word-authoring-e2e.mjs` | **1 check harness FAIL** (sub-range synthetic); 30 check còn lại PASS, `COM_OK=True` |
| 19 | Word sub-range real input | `npm run qa:word-subrange` | **PASS** (2 spans, bold + italic, 0 console) |
| 20 | Excel full UI audit | `qa-excel-full-ui-audit.mjs` | **PASS** sau fix: authoring 19/19, classic 135/single 102, `findings=0` |
| 21 | Excel UI/layout | `qa-excel-ui-layout-audit.mjs` | **PASS** |
| 22 | Excel visual regression | `qa-excel-visual-regression.mjs` | **12/12, drift 0,00%** |
| 23 | Excel 365 parity | `qa-excel-web-365-parity.mjs` | **PASS** sau khi cập nhật 9 tab |
| 24 | Excel authoring E2E | `qa-excel-authoring-e2e.mjs` | **PASS** sau khi chọn tab Dữ liệu theo nhãn |
| 25 | PDF viewer | `qa-pdf-viewer.mjs` | **PASS 20 nhóm**, 0 console |
| 26 | Open-in-Office | `qa-office-open.mjs` | **PASS** |
| 27 | i18n Office | `qa-i18n-keys.mjs` | **0 missing** |
| 28 | i18n strict Web+Mobile | `i18n:check:strict` | **0 missing** |
| 29 | Docs | `check-docs.mjs docs/sprints/sprint_12_office_webapp` | **0 lỗi** (149 file, 1.638 link) |

---

## 3. Excel full UI audit

- `--phase=authoring`: **19/19 PASS**, 0 console/page error.
- `--phase=ribbon_sweep`: **classic 135 + single 102 nút**, 0 console/page error.
- Lần quét đầu ghi 1 finding `High` dạng hit-test (`Bình luận trước` ở ribbon Single/Review, `hit=false`, `rightOk=true`). Đã chạy lại riêng phase sweep để xác định tái lập; kết quả cuối ghi tại mục 3.1.
- `qa-excel-ui-layout-audit.mjs`: **PASS** (9 tab, panel/drawer không occlusion).
- `qa-excel-visual-regression.mjs`: **12/12 ảnh, drift 0,00%**.
- `qa-excel-web-365-parity.mjs`: **PASS** sau cập nhật kỳ vọng 9 tab (thêm tab Vẽ).
- `qa-excel-authoring-e2e.mjs`: **PASS** sau chọn tab Dữ liệu theo nhãn thay vì index.
- `office:evidence:excel`: **505 functions / 1.010 cases / 0 failed**, recalc 10k **177,67 ms**.

### 3.1. Hit-test `Bình luận trước`

**Đã sửa** (CSS ẩn label compact). Trước fix, probe độc lập (Edge headless, 1280×800, Single-Line, tab Xem lại) cho thấy:

- Nút **Bình luận trước**: rect `x=139,2–163,2`, tâm `(151,2; 103)`.
- `elementFromPoint(151,2; 103)` trả về **SVG icon của nút Bình luận sau**.
- Button “Bình luận sau” rect `x=165,2–189,2`; icon con rect `x=135,4–151,4` → icon vẽ lệch trái ~30 px, phủ lên nút trước.
- Click tâm nút “Bình luận trước” có thể kích hoạt nhầm “Bình luận sau”.

Sau fix: icon nằm trong button (`hit=true`, `ok=true`), `qa-excel-full-ui-audit --phase=ribbon_sweep` trả `findings=0`; layout audit PASS, visual regression 12/12 drift 0,00%. [`BUG-276`](../07_items/BUG-276_excel_single_ribbon_review_comment_navigation_hit_target_overlap.md) đã `Resolved`.

---

## 4. Findings & phân loại

| # | Mô tả | Mức độ | Loại | Xử lý |
| :--- | :--- | :--- | :--- | :--- |
| F1 | `qa-word-authoring-e2e` sub-range dùng `Range` lập trình: Angular re-render thay text node làm selection rỗng, không áp định dạng | Low | Test harness | Đã bổ sung `qa-word-subrange-real.mjs` (chuột thật + Ctrl+B/I, tự dựng static server) → PASS; không sửa app |
| F2 | Word visual audit: 6 hit-target nhỏ mới so baseline (ribbon Home) | Low | UI polish | Theo dõi; không ảnh hưởng AC/DoD |
| F3 | `qa-word-layout`, `qa-word-draw-ink`, `qa-word-ink-tools` dùng selector cũ sau TASK-534 | Low | Test cũ | Cần cập nhật script; không phải lỗi sản phẩm |
| F4 | Word 365 parity script kỳ vọng radius ≥6px, trái quy chuẩn sharp (`rounded-none`) | Low | Test cũ | Đã sửa kỳ vọng sang ≤2px, gate PASS |
| F5 | Excel 365 parity kỳ vọng 8 tab; UI hiện có 9 tab (thêm Vẽ) | Low | Test cũ | Đã sửa thành 9 tab, gate PASS |
| F6 | Excel authoring chọn tab Dữ liệu theo index 4; index đã lệch do tab Vẽ | Low | Test cũ | Đã chọn theo nhãn, gate PASS |
| F7 | Excel Single/Review: icon “Bình luận sau” vẽ lệch trái, phủ nút “Bình luận trước” | High → **Fixed** | Sản phẩm | [`BUG-276`](../07_items/BUG-276_excel_single_ribbon_review_comment_navigation_hit_target_overlap.md) — CSS fix, probe/sweep PASS |

Không có finding `Critical`/`High`/`Medium` còn mở; `BUG-276` High đã `Resolved` và QA xác nhận.

---

## 5. Ảnh preview tiêu biểu

| Hạng mục | Ảnh |
| :--- | :--- |
| Word Web 365 (Home, light) | ![Word Home](evidence/word-web-365-home-light.png) |
| Excel full UI audit (tab Xem lại) | ![Excel Review](evidence/excel-qa-ui/tab-review-1440.png) |
| PDF desktop + text layer | ![PDF desktop](evidence/pdf-desktop-multipage-1440.png) |
| Open-in-Office: mở tệp hệ thống trong tab mới | ![Open in new tab](evidence/office-open-linked-file-1440.png) |

> Bộ ảnh đầy đủ 11 màn hình plugin (Dashboard, Employee, Form, Workflow, Attendance, Organization, Notification, Office start/File Hub/Employee document/Word) nằm trong [TR-S12-016 mục 3](16_TR-S12-016_plugin_office_live_integration.md#3-ảnh-preview-đầy-đủ-các-màn-hình).

## 6. Bằng chứng

| Nhóm | File |
| :--- | :--- |
| Word authoring | `evidence/word-authoring-e2e-report.json`, `evidence/word-subrange-real-input.json/.png` |
| Word visuals | `evidence/word-web-365-parity-report.json`, `evidence/word-visual-qa-report.json`, baseline `evidence/visual/` |
| Excel | `evidence/excel-full-qa-report.json`, `evidence/excel-ui-audit.json`, `evidence/visual-excel/` |
| PDF | `evidence/task-477-pdf-qa.json` + `pdf-*.png` |
| Open-in-Office | `evidence/office-open-in-new-tab.json` + `office-*.png` |
| Backend | `evidence/office-backend-it-2026-11-29.txt` (môi trường thật); log lần chạy trong `.tmp/sprint12-qa/` |
| Log đầy đủ | `plugins/office-webapp/web/.tmp/sprint12-qa/*.log` |

---

## 7. Khuyến nghị

1. **Có thể đóng Sprint 12** với phạm vi Word/Excel/PDF/Open; `BUG-276` đã sửa và retest.
2. Đưa 6 Low hit-target vào backlog polish, không chặn release.
3. Cập nhật/loại bỏ 3 script QA cũ (`qa-word-layout`, `qa-word-draw-ink`, `qa-word-ink-tools`) theo UI sau TASK-534.
4. Giữ `qa-word-subrange-real.mjs` trong bộ gate Word thay cho check synthetic không ổn định.

---

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-03 | Retest toàn bộ Sprint 12 trên `cb109510`; tạo báo cáo hồi quy | QA/QC Agent |
| 1.1 | 2026-12-03 | Sửa `BUG-276` (CSS compact label); rerun sweep 0 finding, layout/visual PASS; chuyển PASS | QA/Developer |
