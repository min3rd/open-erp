# [BUG-805] Kết quả quét "Tìm trong tất cả kho" trùng `id` DOM giữa nhiều kho (cùng mã ô kệ) — vi phạm stable ID duy nhất

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-805 / Bug stable element ID (inventory scan box) / Sprint 13 — follow-up 5 (2026-12-21) |
| Severity / trạng thái | **Medium** / **Verified — Done** (owner `sdlc-developer`; QA phát hiện TR 8.10; sửa xong 2026-12-22; QA retest TR 8.11 §30 ngày 2026-12-22 — Pass thật) |
| Reporter / owner-agent | `sdlc-qa` (HANDOFF-S13-FOLLOWUP5-QA 0.3, AC-S13-006-05(d)/(f), stable ID); đề nghị `sdlc-developer` sửa `plugins/inventory/web/src/app/components/inventory-scan-box.component.ts` |
| AC / flow / mức | `AC-S13-006-03`(e) stable ID duy nhất, không trùng; `AC-S13-006-05`(d) home/scan dùng ngữ cảnh + "Tìm trong tất cả kho", (f) chất lượng stable ID cho control mới; AGENTS.md điều 35 (Stable Element ID Invariant) · **Medium** (người dùng bấm chuột vẫn điều hướng được đúng dòng; nhưng `id` trùng khiến script/QA không định vị được dòng theo kho bằng `#id` — phải chọn theo text/DOM index; 6 nút trùng id cùng lúc) |
| Cập nhật / input version | 2026-12-22 / [TR-S13-001 8.11 §30](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [TR-S13-001 8.10 §29](../08_testing/01_TR-S13-001_inventory_acceptance.md) · DES-UI-S13-005 0.1 §4.3 |
| depends_on / blocks / parent | parent: [FEAT-87](./FEAT-87_context_continuity_minimal_actions.md); liên quan `TASK-797`; đối chứng quét context A/B & `scan.ALL_uses_item_warehouse` đạt (xem TR §29) |

## 1. Hiện tượng (đo thật 1440×1000, V4, context A rồi chọn ALL)

- Context A = `QA4-W1`; trên home quét mã ô kệ `QA4-B1` → không có trong A → hiện hint `Không có kết quả trong kho đang thao tác QA4-W1` + nút `#inventory-home-scan-btn-all` (đạt).
- Bấm "Tìm trong tất cả kho" → 6 kết quả cùng `match_type=BIN_CODE`, mã `QA4-B1` thuộc 6 kho khác nhau (`QA4-W3`, `QA4-W4`, `QA4-W2`, `QA4-RT2-WBQIF`, `QA4-RT1-W8U48`, `QA4-RT1-WKLSW`).
- **DOM: cả 6 nút đều có cùng `id="inventory-home-scan-result-BIN_CODE-QA4-B1"`** (6 phần tử trùng 1 id). Không có thành phần id nào phân biệt theo kho/dòng.
- Hậu quả:
  - `document.querySelectorAll('#inventory-home-scan-result-BIN_CODE-QA4-B1')` trả 6 phần tử; selector `#id` (chuẩn QA/automation) không chọn được dòng của kho mong muốn — script phải bấm theo DOM index `.nth(i)` (QA dùng tạm để kiểm chứng điều hướng).
  - `@for (... track item.match_type + '-' + resultRowId(item))` cũng trùng track key; HTML invalid (duplicate id).
- Chức năng điều hướng (đối chứng): bấm dòng `QA4-W2` (index 2) → `/settings/apps/inventory/warehouses?drawer=warehouse&tab=locations&id=<W2>&highlight=…&warehouse=QA4-W2&zone=…`, picker `QA4-W2`, memory cập nhật `QA4-W2` — đạt; chọn ALL rồi quét → dòng đầu `QA4-W3` điều hướng đúng `warehouse=QA4-W3` — đạt.

## 2. Kết quả mong đợi

- Mỗi dòng kết quả quét có `id` **duy nhất, ổn định** theo khuôn `<hostId>-scan-result-<match_type>-<key>` trong đó `<key>` phân biệt từng kết quả (ví dụ thêm mã kho/`warehouse_code` hoặc `item.id`/`bin_id`); track key duy nhất theo id mới.
- Giữ nguyên ID các control đã chốt (`#inventory-home-scan-input`, `-scan-submit`, `-scan-empty-context-hint`, `-scan-btn-all`, `-scan-scope-all`, `-scan-result-*` giữ prefix); điều hướng giữ nguyên.

## 3. Bước tái hiện & evidence

1. V4 đăng nhập, context `QA4-W1`; ở home nhập `QA4-B1` vào `#inventory-home-scan-input` → `#inventory-home-scan-submit` → hint + nút "Tìm trong tất cả kho".
2. Bấm `#inventory-home-scan-btn-all` → 6 kết quả; kiểm tra id các nút kết quả: cả 6 trùng `inventory-home-scan-result-BIN_CODE-QA4-B1`.
3. Bấm dòng `Kho: QA4-W2` (phải chọn theo DOM index) → điều hướng đúng kho W2 (chức năng đạt; chỉ stable ID lỗi).

- Evidence: `08_testing/evidence/followup5-2026-12-21/data/home-scan-row.json` — check `scan.result_row_ids_unique_in_dom` (`dupIds: [["inventory-home-scan-result-BIN_CODE-QA4-B1", 6]]`, `count: 6`), `scan.search_all_finds_warehouse_B_bin`, `scan.search_all_result_navigates_with_item_warehouse_B`, `scan.ALL_uses_item_warehouse`; ảnh `f06-home-scan/1440x1000/02-scan-search-all-warehouses-result.png`, `03-scan-all-result-warehouse-context-B.png`.

## 4. Phân tích kỹ thuật gợi ý (QA đọc code, không sửa)

- `inventory-scan-box.component.ts`: `resultRowId(item)` = `${hostId}-scan-result-${item.match_type}-${slugKey(item.sku_code || lot_no || serial_no || bin_code || sku_id || ...)}` — với `BIN_CODE` chỉ dùng `bin_code`, không có `warehouse_code`/`bin_id` → cùng mã ô kệ ở nhiều kho trùng id.
- `inventory-scan-box.component.html`: `@for (item of shownResults(); track item.match_type + '-' + resultRowId(item))` cũng trùng key.
- Đề xuất: đưa định danh duy nhất của dòng (ví dụ `item.id`/`bin_id`/`warehouse_code`) vào `resultKey` (vẫn giữ slug an toàn, ASCII, không phụ thuộc index/ngẫu nhiên); cập nhật track key.

## 5. Lịch sử

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-21 | `sdlc-qa` | **Open** | QA follow-up 5 phát hiện 6 kết quả quét ALL trùng `id` do thiếu định danh kho/dòng; chức năng điều hướng đạt khi chọn theo index; evidence JSON + ảnh |
| 0.2 | 2026-12-22 | `sdlc-developer` | **Fixed — chờ QA retest** | Thêm định danh kho/dòng vào key kết quả quét và track key; smoke Dev 6 ID duy nhất + điều hướng đúng; chờ QA retest TR 8.11 |
| 0.3 | 2026-12-22 | `sdlc-qa` | **Verified — Done** | QA retest TR 8.11 §30 trên bundle served 5B: quét ALL 6 kết quả cùng mã → 6 ID duy nhất theo kho, 0 DOM dup, click từng `#id` đúng kho, track key duy nhất, control ID giữ, mobile 390 overflow 0; 7/7 check Pass |

## 6. Fix Dev (2026-12-22) — Fixed, chờ QA retest

- **Nguyên nhân:** `resultRowId(item)` với `match_type=BIN_CODE` chỉ dùng `bin_code`, nên cùng mã ô kệ ở nhiều kho tạo cùng `id`; `@for` track key `match_type + '-' + resultRowId(item)` cũng trùng.
- **Sửa:** thêm `resultKey(item)` phân biệt theo dòng/kho: `BIN_CODE` gồm `bin_code` + `warehouse_code` (fallback id khi thiếu), `LOT_NO`/`SERIAL_NO` gồm mã + id tương ứng khi có, `SKU_CODE`/`BARCODE` giữ key cũ; template track theo `resultRowId(item)` duy nhất; giữ nguyên prefix/id các control đã chốt (`-scan-input`, `-scan-submit`, `-scan-empty-context-hint`, `-scan-btn-all`, `-scan-scope-all`, `-scan-result-*`).
- **File:** `plugins/inventory/web/src/app/components/inventory-scan-box.component.ts`, `plugins/inventory/web/src/app/components/inventory-scan-box.component.html`.
- **Kiểm chứng Dev (Playwright/Chromium trên bundle served, không phải QA Pass):** quét ALL `QA4-B1` trả 6 dòng ID duy nhất `inventory-home-scan-result-BIN_CODE-QA4-B1-<warehouse>` (0 trùng), click `#...-QA4-W2` điều hướng `/inventory/warehouses?...&warehouse=QA4-W2`, picker `QA4-W2`; 0 `console.error`/`pageerror`. Chi tiết: `00_HANDOFF-S13-FOLLOWUP5B-DEV.md` 0.2 §6.5.

## 7. QA retest (TR-S13-001 8.11 §30 — 2026-12-22) — Verified — Done

- **Kết quả:** **Pass 7/7** — `data/bug-805.json`; ảnh Hình 30-36..30-38 (`f04-bug805-scan-all/1440x1000/01-scan-all-6-unique-result-ids.png`, `02-click-result-QA4-W2-by-id-navigated.png`, `390x844/03-mobile-scan-all-6-unique-results.png`).
- **Đo thực:** quét ALL `QA4-B1` → 6 kết quả 6 kho `QA4-W3`, `QA4-W4`, `QA4-W2`, `QA4-RT2-WBQIF`, `QA4-RT1-W8U48`, `QA4-RT1-WKLSW`; ID `inventory-home-scan-result-BIN_CODE-QA4-B1-<warehouseCode>`; `dupIds:[]`, `dupDom:[]`; click lần lượt từng `#id` → drawer kho đúng `warehouse_code` (`QA4-W2` → `/settings/apps/inventory/warehouses?drawer=warehouse&tab=locations&id=fdaf3ae7-691a-4153-8440-3d1439243190&highlight=…&warehouse=QA4-W2`); track key duy nhất; control ID giữ (`input`, `submit`, `emptyHint`, `btnAll`, `scopeAll`); mobile `390×844`: 6 kết quả, 6 ID duy nhất, overflow 0 (`390=390`), 0 console.
