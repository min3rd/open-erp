# [BUG-383] Báo cáo Aging: 70 dòng chỉ 4 `#id` duy nhất (trùng khóa `sku_id`)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-383 / Sprint 13 — phát hiện khi QA full-flow UI mới 2026-12-16 |
| Severity / trạng thái | **High** / **Verified/Done** — PM cấp ID 2026-12-16; Developer sửa xong; QA retest Pass bản 4.7 (2026-12-16). Không tự ký PM/khách hàng. |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 4.6 §11) / `sdlc-developer` |
| AC / dependency | AC-18 + [UI/UX Mục 8](../../../../.agents/rules/ui_ux_standards.md) (Stable Element ID Invariant) · block TASK-669 retest bản 4.7, TASK-670 guide v1.2 |
| Input / baseline | HEAD `453e9017` + working tree scope delta; `.tmp/s13-fullflow-v2-results.json` (FL-09 s03 Fail cả 2 mode); ảnh `evidence/full-flow-ui-v2-2026-12-16/FL-09-AC-18-s03-duplicate-id-aging-accountant-{desktop,mobile}.png` |

## 1. Vấn đề
`InventoryDataViewComponent.rowKey()` lấy `config().rowIdKey` (`reports` → `sku_id`). Báo cáo `?report=aging` có nhiều dòng cùng SKU (lô/bucket khác nhau) → mọi dòng trùng `#inventory-report-list-table-row-<sku_id>`. QA đo: **70 dòng / 4 `sku_id`, `duplicate #id=10`, `uniqueRows=4/70`** (cả Desktop và Mobile). Vi phạm nghiêm cấm #35 (ID trùng) và UI/UX §8.3 (duy nhất/khóa nghiệp vụ).

## 2. Kỳ vọng
Khóa nghiệp vụ **composite** cho dòng Aging: `<sku_id>-<lot_id>-<bucket>` (slug ASCII, không index, không random). Mọi row/cell/badge/action ID (`rowElementId`, `cellId`, `badgeId`, `rowActionId`) phải duy nhất trong DOM; giữ nguyên ID của các màn khác (warehouse/stock/receipt/issue/transfer/stocktake/period/XNT). Không DDL, không đổi API contract, không `.spec.ts`, không inline HTML.

## 3. Điều kiện Done
- Developer: sửa `rowKey()`/config, build EXIT 0, static/id check 0 duplicate; ghi mục triển khai vào item này (không tự Pass).
- QA: retest FL-09 Aging cả 2 mode trong **cùng TR canonical** bản **4.7** (giữ 1.0..4.6), `uniqueRows = rowCount`, 0 duplicate `#id`, 0 console.error/overflow; 0 Critical/High mở mới.

## 4. Triển khai Developer (2026-12-16 — chờ QA retest, KHÔNG tự Pass/Done)

**Cơ chế:** bổ sung `rowKeyFields?: string[]` trên `InventoryScreenConfig` (generic, fallback `rowIdKey` như cũ, bỏ phần tử rỗng), set `rowKeyFields: ['sku_id', 'lot_id', 'bucket']` cho `reports`. Mọi ID (`rowElementId`/`cellId`/`badgeId`/`rowActionId` + nút row-menu) đều đi qua `rowKey()` nên auto duy nhất.

**Quy tắc ID hiện dùng:** khóa dòng = các field khóa nghiệp vụ nối bằng `-`, mỗi phần slug ASCII (`[^A-Za-z0-9_-] → -`, bỏ dấu `-` đầu/cuối), bỏ phần null/empty. Aging = `<sku_id>-<lot_id>-<bucket>` → `inventory-report-list-table-row-<sku>-<lot>-<bucket>`; XNT không có lot/bucket → phần rỗng bị bỏ → vẫn `<sku_id>` (giữ nguyên ID cũ). Khi 2 dòng trùng đúng 3 phần (dataset hiện có 1 cặp: cùng SKU, không lot, cùng bucket `NO_EXPIRY`, khác `on_hand_qty`), dòng thứ 2 trở đi nhận hậu tố hash FNV-1a **xác định từ chính giá trị của dòng đó** (không index, không random), áp dụng riêng cho màn có `rowKeyFields`; màn khác giữ ID byte-for-byte.

**File sửa:** `plugins/inventory/web/src/app/core/inventory-screen-configs.ts`, `plugins/inventory/web/src/app/components/inventory-data-view.component.ts` (không sửa `.html`, không API/DDL/i18n; ngoài write scope: artifact build trong `src/main/resources/META-INF/resources/{main.js,styles.css}` + bản copy đã thử vào `target/classes`). Ghi chú/kiểm chứng/trigger script nằm `.tmp/` (`dev-bug383-browser-selfcheck.mjs`, `dev-bug383-selfcheck-{default,size200}.json`, ảnh `dev-bug383-aging-{desktop,mobile}-{default,size200}.png`).

**Lệnh đã chạy & kết quả thật:**
- `npm run inventory:ui:build` → **EXIT 0** (11.76s; cảnh báo budget 911.71 kB > 900 kB, không chặn).
- `node scripts/qa/inventory-rework2-static-check.mjs` → **EXIT 0** (parity 358/358; `native-controls=0`, `fetch=0`, `inline-template=0`, `emoji=0`, `spec.ts=0`; dòng `legacy {count}/{total} placeholders=1` là key có sẵn, không phải thay đổi của item này).
- Playwright self-check trên `:4200`, user `qa-s13-accountant@example.com` (password fixture `QaS13!2026`), intercept `/api/v1/plugins/runtime/inventory/main.js` trả bundle vừa build (backend đang serve jar cũ, không restart infra theo lệnh giao việc):
  - `?report=aging` (20 dòng, đúng DOM FL-09 s03): **Desktop & Mobile: rowCount=20, uniqueRowIds=20, duplicate=0; 185/185 #id trong bảng duy nhất; overflow=0; pageerror=0**.
  - `?report=aging&size=200` (70 dòng = apiRows QA): **Desktop & Mobile: rowCount=70, uniqueRowIds=70, duplicate=0; 635/635 #id trong bảng duy nhất; overflow=0; pageerror=0**.
  - Sample ID: `inventory-report-list-table-row-69493a63-...-628872e0-...-OVER_90`.
  - Regression: XNT giữ `<sku_id>`; warehouses/stock giữ ID cũ.
- **console.error=1 ở cả 2 mode**, nguồn: `GET .../inventory/warehouses?page=0&size=20` → **403** (role Kế toán không có quyền liệt kê kho, mã nguồn scope-delta AC-24 gọi endpoint này). Confirm trực tiếp: warehouses 403 / reports/aging 200 cùng token. **Ngoài scope BUG-383**, không sửa; PM/QA xử lý riêng nếu TR 4.7 yêu cầu 0 console.error tuyệt đối.

**Chưa kiểm chứng / bàn giao QA:** chưa chạy TR; chưa tự đánh Pass/Done. Backend `:8088` đang serve bundle cũ từ `quarkus-app` jar → QA phải **rebuild/restart artifact inventory để serve main.js mới** trước khi retest (không phải lỗi code); nếu quên, DOM vẫn trùng ID như baseline. Retest FL-09 s03 bản **4.7** trong TR-S13-001 canonical, kỳ vọng `uniqueRows=rowCount`, 0 duplicate `#id`. Nếu QA giữ tiêu chí `console.error=0`, cần PM chốt xử lý 403 warehouses (dependency ngoài item này).

## 5. Retest QA — Verified/Done (2026-12-16, TR-S13-001 **4.7 §11.9**)

- PM decision 1 thực thi: stop PID 13328 (verify cmdline) → `mvn -q -f .../s13-onprem-minimal/pom.xml -DskipTests package` **EXIT 0** → restart cùng jar QA env PID 21344, health/login 200; served `main.js` md5 `e512169d978ea7e126cc5c88491aa89f` **≠** `09fbaa1c…` (cũ) = source, có `rowKeyFields`; PG/Redis/web :4200/CDP :9223 untouched.
- PM decision 2 (ngoài scope code item, PM/QA xử lý): `PUT /api/v1/iam/roles/{id}/permissions` thêm duy nhất `inventory:warehouse:read` cho Checker/Accountant → hết HTTP 403 `/warehouses` (nguồn console.error cũ). Seed 49/49 Pass, SoD nguyên vẹn.
- `node scripts/qa/inventory-aging-retest.mjs` (log `.tmp/s13-tr47-aging-retest.log`, results `.tmp/s13-tr47-aging-retest-results.json`), **user thật** `qa-s13-accountant@example.com`, bundle thật (không route-intercept):
  - Desktop 1440×1000: `?report=aging` **20/20 dòng, unique 20, 185/185 `#id` duy nhất, dup=0**; `&size=200` **70/70 dòng, unique 70, 635/635 `#id` duy nhất, dup=0**; console.error=0, pageerror=0, overflow=0, emoji=0, raw key=0.
  - Mobile 390×844: cùng số đo **20/20 & 70/70, dup=0, 185/185 & 635/635 ID duy nhất**, console.error=0, overflow=0.
  - Regression: XNT 19 dòng vẫn `<sku_id>` (không bucket suffix); warehouses 20/20, stock 72/72, receipts 200/200 ID duy nhất giữ tiền tố cũ (cả 2 mode).
- Ảnh after (4 aging + 12 SoD) nhúng TR §11.9.5, folder `08_testing/evidence/aging-fix-2026-12-16/`, 16 SHA riêng.
- **Kết luận QA: Pass → Verified/Done.** Trạng thái cuối do PM đối soát; QA không sửa code, không tự đóng Sprint (còn `TASK-666` High Blocked).
