# [BUG-741] Drawer kiểm kê hiển thị raw i18n key `inventory.stocktake.scope.FULL` cho "Phạm vi"

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-741 / Bug / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **Medium** / **Verified — Done** — QA retest FIX1 trên baseline 6.0 Pass có bằng chứng (TR-S13-001 6.0 §13); QA không tự ký thay PM/khách hàng; customer acceptance Pending. |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 5.0 §12) / sdlc-developer (web/UI `TASK-769`, `inventory-stocktake-drawer.component.ts` `scopeLabel()`) — đề xuất, PM điều phối |
| AC / flow / mức | AC-S13-004-12, AC-S13-004-17, AC-S13-004-18, AC-S13-004-20 · R4-F08 — Kiểm kê (OPS-4) · **Medium** |
| Cập nhật / input version | 2026-12-18 / TR-S13-001 5.0 §12 · TP-S13-001 4.0 · CONF-S13-004 0.1 · evidence rework4-2026-12-18/ |
| Input / baseline | Baseline 5.0: branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 chưa commit (không commit/push); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (không migration mới); QA không reset DB/Redis, không restart container. Bằng chứng: `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework4-2026-12-18/` (220 ảnh + results/log) và `TR-S13-001` 5.0 §12. |
| depends / blocks / parent | depends: `TASK-769` · blocks: điều kiện nền i18n (0 raw key) cho AC-12 + hiển thị AC-17/18/20 · parent: [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md), [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Vấn đề

Drawer kiểm kê (DRAFT/COUNTING/REVIEWING/POSTED) ở phần "Phạm vi" hiển thị literal `inventory.stocktake.scope.FULL` thay vì nhãn tiếng Việt (`Toàn kho` từ `enum.inventory.scope_type.FULL` / `inventory.stocktake.field.scope`). `scopeLabel()` tạo key `inventory.stocktake.scope.${scope}` nhưng i18n vi/en không có các key này.

## 2. Kỳ vọng (Expected)

Nhãn phạm vi được dịch qua i18n (ví dụ `enum.inventory.scope_type.FULL` → "Toàn kho"), 0 raw key ở mọi màn/trạng thái kiểm kê (desktop + mobile).

## 3. Thực tế (Actual)

OPS-4 metrics (desktop): `rawKeys=["inventory.stocktake.scope.FULL"]`; drawer DRAFT/COUNTING/REVIEWING/POSTED `innerText` chứa literal key. Ứng viên ghi nhận cả trên mobile; metrics mobile của OPS-4 ghi `rawKeys=[]` tại bước đo — QA xác nhận tối thiểu desktop, giữ ảnh mobile làm bối cảnh cùng drawer. i18n JSON không có `inventory.stocktake.scope.*`.

## 4. Bước tái hiện

1. V4 mở `/settings/apps/inventory/stocktakes` → tạo phiên FULL blind tại `QA4-W2` → Save → mở drawer DRAFT.
2. Đọc "Phạm vi": thấy raw key `inventory.stocktake.scope.FULL`.
3. Start → COUNTING, review → REVIEWING, approve → POSTED: kiểm tra lại nhãn phạm vi trong header/detail; cùng lỗi.
4. Kiểm tra mobile 390×844 drawer kiểm kê (bối cảnh) và metrics rawKeys.

## 5. Bằng chứng (evidence)

Nguồn kết quả: [`ops/qa-ops-results.json`](../08_testing/evidence/rework4-2026-12-18/ops/qa-ops-results.json); (OPS-4 metrics desktop rawKeys; bugCandidates BUG-CAND-OPS4-STOCKTAKE-SCOPE-RAWKEY) · TR canonical: [TR-S13-001 5.0 §12](../08_testing/01_TR-S13-001_inventory_acceptance.md).

- [`ops-4-draft-desktop-draft-start.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-4-draft-desktop-draft-start.png) — OPS-4/desktop/1440×1000 — drawer DRAFT hiển thị raw key "Phạm vi: inventory.stocktake.scope.FULL"
- [`ops-4-counting-desktop-blind-counting.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-4-counting-desktop-blind-counting.png) — OPS-4/desktop/1440×1000 — COUNTING header cùng raw key
- [`ops-4-counting-mobile-blind-counting-mobile.png`](../08_testing/evidence/rework4-2026-12-18/ops/mobile/ops-4-counting-mobile-blind-counting-mobile.png) — OPS-4/mobile/390×844 — drawer kiểm kê blind mobile (bối cảnh; metrics mobile rawKeys=[] tại bước đo)

![BUG-741 — OPS-4/desktop/1440×1000 — drawer DRAFT hiển thị raw key "Phạm vi: inventory.stocktake.scope.FULL"](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-4-draft-desktop-draft-start.png)

Hình — OPS-4/desktop/1440×1000 — drawer DRAFT hiển thị raw key "Phạm vi: inventory.stocktake.scope.FULL".

![BUG-741 — OPS-4/desktop/1440×1000 — COUNTING header cùng raw key](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-4-counting-desktop-blind-counting.png)

Hình — OPS-4/desktop/1440×1000 — COUNTING header cùng raw key.

![BUG-741 — OPS-4/mobile/390×844 — drawer kiểm kê blind mobile (bối cảnh; metrics mobile rawKeys=[] tại bước đo)](../08_testing/evidence/rework4-2026-12-18/ops/mobile/ops-4-counting-mobile-blind-counting-mobile.png)

Hình — OPS-4/mobile/390×844 — drawer kiểm kê blind mobile (bối cảnh; metrics mobile rawKeys=[] tại bước đo).

## 6. Đề xuất xử lý & tiêu chí retest

- **Owner đề xuất:** sdlc-developer (web/UI `TASK-769`, `inventory-stocktake-drawer.component.ts` `scopeLabel()`); PM điều phối qua work order fix/retest (không tự đổi item khác).
- **Hướng xử lý đề xuất:** Dùng key i18n đã có (`enum.inventory.scope_type.<FULL|CYCLE>` hoặc `inventory.stocktake.field.scope`) trong `scopeLabel()`; không thêm key trùng nếu đã có enum; đảm bảo parity 4 file i18n.
- **Retest (QA, cùng TR canonical):** Chạy lại OPS-4 các trạng thái DRAFT/COUNTING/REVIEWING/POSTED desktop+mobile: 0 raw key (`rawKeys=[]`), nhãn tiếng Việt có dấu đúng; cập nhật cùng TR-S13-001.
- **Không chấp nhận:** sửa ngoài write scope, đổi AC/scope, hoặc ghi Pass khi chưa có evidence/ảnh mới.

## 7. Triển khai Developer (2026-12-18 — `TASK-769`, fix round 1 FIX1, chờ QA retest)

- **Nguyên nhân gốc:** `scopeLabel()` trả key không tồn tại `inventory.stocktake.scope.${scope}` → `| translate` hiển thị raw key `inventory.stocktake.scope.FULL`.
- **Cách sửa (tận gốc):** `scopeLabel()` chuẩn hóa `scope_type` và trả key enum hiện có `enum.inventory.scope_type.FULL`/`enum.inventory.scope_type.CYCLE` (vi: `Toàn kho`/`Kiểm kê chọn lọc`; en: `Full`/`Cycle`); không thêm/đổi key i18n (parity 4 file + mirror giữ 996 key).
- **File sửa:** `plugins/inventory/web/src/app/components/inventory-stocktake-drawer.component.ts`.
- **Kiểm chứng thật:** Desktop + Mobile — **10/10 check PASS**: mở drawer kiểm kê POSTED `?drawer=stocktake&id=<id>&step=3` → nhãn phạm vi hiển thị `Toàn kho`, không còn raw key `inventory.stocktake.scope.FULL`/`enum.inventory.*`; 0 `console.error`; i18n parity 6 file 996 key giữ nguyên. Bằng chứng: log/json + ảnh `BUG-741-*`.
- **Giới hạn:** chưa QA retest; stocktake hiện có đều `scope_type=FULL` — nhánh `CYCLE` được map tương ứng và key `enum.inventory.scope_type.CYCLE` có đủ vi/en (không có fixture CYCLE để thao tác browser); không tự Done/Verified.


## 8. QA retest FIX1 (2026-12-18 — `TASK-770`, TR-S13-001 6.0 §13)

- **Baseline:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 chưa commit; 4 container healthy (không reset/restart DB/Redis/volume/container); tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration, không đổi); Desktop `1440×1000` + Mobile emulation `390×844` (selector `#id`, full-viewport); thời điểm 2026-12-18.
- **Flow retest:** `BUG-741` — **Pass** (10/10 bước Pass; nguồn `retest1/qa-bugs-results.json`).
- **Kết luận QA:** **Verified — Done** trên phạm vi defect này (Medium) — hành vi đúng expected có bằng chứng ảnh/API mới; **không** thay chữ ký PM/khách hàng; PM gate `TASK-771`/`REV-S13-005` và customer acceptance vẫn Pending.

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V4 creates FULL blind stocktake at fresh QA4-RT1-STK-<run> warehouse (one bin stocked 5) -> DRAFT drawer "Phạm vi" | DRAFT drawer shows i18n scope label "Toàn kho" (enum.inventory.scope_type.FULL); 0 raw key inventory.stocktake.scope.* / enum.inventory.*; status DRAFT, scope FULL, blind true | id=6e8fc03b-5a89-4ab7-9c44-b30a82c64b26; session={status:DRAFT,scope:FULL,blind:true}; scopeSelect=FULL; blindToggleBefore=true; draftHasRawKey=false; draftShowsToanKho=true | **Pass** |
| s2 | desktop/UI+API | V4 starts stocktake -> COUNTING: inspect blind notice, line rows, API /lines keys, scope label | Status COUNTING; blind notice visible; line rows & GET /lines do NOT expose system_qty/variance while COUNTING; 0 raw key in visible text (scope row is rendered in DRAFT/REVIEWING step 3/POS… | status=COUNTING; lineRows=1 ["QA4-SKU-NONE - Hàng QA4 không lô CAI Lô: Không có lô Ô/Kệ: B1 Số đếm"]; blindNotice=true; blindApiHasSystemOrVariance=false; countingRawKey=false countingShowsToanKho=false | **Pass** |
| s3 | desktop/UI | Open COUNTING drawer with lineSize=1 (1 lines) to exercise pageThrough | UI requests page=0..n-1 with size=1 and accumulates all lines with unique IDs | rows=1/1; unique=1; requests=["?page=0&size=1"] | **Pass** |
| s4 | mobile/UI | V4 mobile opens COUNTING blind drawer (lineSize=20) | Blind notice; rows with count inputs only (no system/variance text); 0 raw key; 0 overflow; touch >=40; 0 app console.error | rows=1; scopeLabelOk=false; rawKeyPresent=false; rowHasSystemVariance=false; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |
| s5 | desktop/UI | COUNTING: set counted_qty=3 on stocked QA4-SKU-NONE line (system hidden, later revealed 5 -> variance -2) -> save count | Save succeeds; GET /lines shows counted_qty=3 on that line | lineId=5b918cdd-cd90-450a-86ef-224899cd224b; countedAfter=3; allLines=[{"id":"5b918cdd","sku":"QA4-SKU-NONE","counted":3}] | **Pass** |
| s6 | desktop/UI+API | V4 reviews stocktake -> REVIEWING: reveal system/variance, check V4 no approve, V4 API approve | Status REVIEWING; variance visible (system 5, counted 3, variance -2); 0 raw key in REVIEWING step 2 & step 3 (scope row rendered in DRAFT/POSTED by template, verified there); V4 has no appr… | status=REVIEWING; none={sys:5,counted:3,var:-2}; rawKeyStep2=false rawKeyStep3=false; v4ApproveBtn=false; v4ApproveApi=403 IAM_PERMISSION_DENIED_FUNCTIONAL | **Pass** |
| s7 | desktop/UI | Runtime metrics BUG-741 desktop | 0 app console.error; 0 overflow; 0 raw keys | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[] | **Pass** |
| s8 | desktop/UI+API | V3 (≠creator V4) opens REVIEWING -> approve with threshold_check=true (422) -> toggle threshold_check=0 -> approve -> POSTED | V3 sees approve button; approve threshold -> 422 INV_VARIANCE_THRESHOLD inline (i18n, no UUID/raw key), stays REVIEWING; URL threshold_check=0; approve -> POSTED; STOCKTAKE_LOSS voucher POST… | v3ApproveBtn=true; reviewingScopeOk=false rawKey=false; thresholdBad=422 /api/v1/inventory/stocktakes/6e8fc03b-5a89-4ab7-9c44-b30a82c64b26/approve?threshold_check=true; thresholdError="Chênh lệch vượt ngưỡng cho phép"; statusAfterThreshold=REVIEWING; urlThresh… | **Pass** |
| s9 | mobile/UI | V3 mobile opens POSTED stocktake drawer step 3 | Scope label "Toàn kho" 0 raw key; 0 overflow; touch plugin-owned >=40; 0 app console.error | scopeOk=true; rawKey=false; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |
| s10 | desktop/API | SoD: V3 creates own stocktake at fresh QA4-RT1-STK-<run> via API -> start -> review -> approve?threshold_check=false | 403 SOD_VIOLATION (actor = creator); session stays REVIEWING, no stock change | {"id":"29228a70-35fd-499b-b133-08ae5ccee6fb","approveStatus":403,"code":"SOD_VIOLATION"} | **Pass** |

![BUG-741 — QA retest FIX1 Desktop 1440×1000 — bug-741-01-create-full-blind-form.png](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/bug-741-01-create-full-blind-form.png)

Hình — BUG-741 QA retest FIX1: `retest1/desktop/bug-741-01-create-full-blind-form.png` (Desktop 1440×1000).

![BUG-741 — QA retest FIX1 Desktop 1440×1000 — bug-741-02-posted-mobile-scope-label-toan-kho.png](../08_testing/evidence/rework4-2026-12-18/retest1/mobile/bug-741-02-posted-mobile-scope-label-toan-kho.png)

Hình — BUG-741 QA retest FIX1: `retest1/mobile/bug-741-02-posted-mobile-scope-label-toan-kho.png` (Desktop 1440×1000).


## 9. Lịch sử / retest

| Version | Ngày | Người | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-qa` | **Open** | Phát hiện trong QA Rework 4, ghi tại TR-S13-001 5.0 §12; chưa retest |
| 0.2 | 2026-12-18 | `sdlc-developer` | **Fixed — chờ QA retest** | `TASK-769` fix round 1 FIX1: 10/10 check PASS browser Desktop+Mobile; build EXIT 0; static sạch; chờ QA `TASK-770` retest |
| 0.3 | 2026-12-18 | `sdlc-qa` | **Verified — Done** | QA retest FIX1 (`TASK-770`, TR-S13-001 6.0 §13): flow `BUG-741` Pass (10/10 bước); Medium có bằng chứng mới `retest1/`; QA không tự ký PM/khách hàng |
