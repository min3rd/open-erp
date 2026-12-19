# [BUG-744] Aging report trùng `#id` dòng khi nhiều kho có cùng SKU/lô/bucket và cùng số lượng

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-744 / Bug / Sprint 13 — Rework 4 retest FIX1 (2026-12-18) |
| Severity / trạng thái | **High** / **Verified — Done** — QA retest FIX2 (`TASK-770`, TR-S13-001 7.0 §15.3) **Pass thật 8/8 bước** Desktop `1440×1000` + Mobile `390×844` có evidence `retest2/` (row/cell/row-menu ID duy nhất 0 trùng, bucket `NO_EXPIRY` 10 dòng/10 unique, sort/F5/Back/Forward, context menu 2 dòng trùng nội dung, canonical ID regression); phát hiện trong QA retest FIX1 (`TR-S13-001` 6.0 §13); `sdlc-developer` đã sửa tận gốc trong FIX2 (2026-12-19); PM gate `TASK-771`/`REV-S13-005` + khách hàng/reviewer **Pending** (QA không tự ký thay). |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 6.0 §13, flow `AC-19`) / đề xuất `sdlc-developer` (web plugin `plugins/inventory/web/src/app/components/inventory-data-view.component.ts` `rowFingerprint`/`compositeRowKeys`; có thể bổ sung warehouse/on_hand hoặc index vào fingerprint/rowKey) — PM điều phối |
| AC / flow / mức | AC-S13-004-19 (Fail), AC-S13-004-20 (Fail stable-ID invariant) · flow `AC-19` (s4/s6) · **High** |
| Cập nhật / input version | 2026-12-18 / TR-S13-001 6.0 §13 · TP-S13-001 4.1 · evidence `rework4-2026-12-18/retest1/` |
| Input / baseline | Branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 chưa commit (không commit/push); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (79 migration, không đổi); QA không reset DB/Redis/volume/container. |
| depends / blocks / parent | blocks: AC-S13-004-19 + AC-S13-004-20 + AC-S13-004-24 (điều kiện 0 High mở) · parent: [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md), [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Vấn đề

Trên màn báo cáo Aging (`/settings/apps/inventory/reports?report=aging`), khi nhiều kho vật lý có cùng `sku_id`, cùng `lot_id` (null) và cùng `bucket=NO_EXPIRY` **và** cùng `on_hand_qty`, các dòng dữ liệu API có nội dung giống hệt nhau nên `rowFingerprint` (hash nội dung row sau `sku_id/lot_id/bucket`) trùng nhau → **nhiều phần tử DOM dùng cùng `id`** cho row/cell/action. Điều này vi phạm trực tiếp AC-S13-004-19 ("Aging đủ cột, **không trùng `#id` dòng**") và AC-S13-004-20 ("ID ổn định cho mọi phần tử tương tác").

Nguyên nhân gốc trong code hiện hành (`inventory-data-view.component.ts` dòng 340–368): `compositeRowKeys()` chỉ thêm hậu tố `${rowFingerprint(row)}` khi `base = rowKeyFields ['sku_id','lot_id','bucket']` bị trùng; nhưng `rowFingerprint` băm các field của row (`sku_id, lot_id, sku_code, lot_no, on_hand_qty, bucket`) — hai row khác kho chỉ khác nhau ở `on_hand_qty`; khi `on_hand_qty` bằng nhau (ví dụ 3 kho cùng tồn 3) thì fingerprint giống nhau → cùng `id` (`…-NO_EXPIRY-1hwss5g`, thêm nhóm `…-5kqnfe` khi có ≥2 cặp/nhóm trùng).

## 2. Kỳ vọng (Expected)

- Mọi dòng Aging (kể cả các dòng có cùng SKU/lô/bucket/số lượng ở các kho khác nhau) có `#id` duy nhất; `rowCount == uniqueRowIds`; không có `dupIds` trong DOM bảng.
- AC-S13-004-19 và tiêu chí stable ID của AC-S13-004-20 đạt lại sau fix.

## 3. Thực tế (Actual)

- API `GET /api/v1/inventory/reports/aging?page=0&size=20` trả `total_items=28`, trang 1 có 20 dòng; nhiều dòng `QA4-SKU-NONE`, `lot_no` rỗng, `bucket=NO_EXPIRY`, `on_hand_qty=3` (các kho khác nhau: `QA4-W2`, `QA4-RT1-STK-*`, kho retest).
- DOM màn Aging: **3 phần tử** cùng `id="inventory-report-list-table-row-2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g"` (3 dòng text giống nhau `QA4-SKU-NONE | Không có lô | 3 | Không có hạn dùng`); kèm cell/action `inventory-report-list-table-cell-*` và `inventory-report-row-menu-…` cùng hậu tố trùng; thêm nhóm trùng `…-NO_EXPIRY-5kqnfe` sau khi dữ liệu retest tăng.
- QA `AC-19` s6 metrics: `dupIds=[…list…]`; flow AC-19 Fail. QA quick probe độc lập xác nhận `count=20`, `dup=["inventory-report-list-table-row-2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g"]`, 3 dòng cùng text.

## 4. Bước tái hiện

1. Tenant có ≥2 kho vật lý cùng giữ một SKU `NONE` (không lô) với **cùng số lượng tồn** (ví dụ 3) — hiện tại `QA4-W2` và các kho `QA4-RT1-STK-*` sau retest.
2. V2 mở `/settings/apps/inventory/reports` → chọn report `aging` (hoặc URL `?report=aging`).
3. Quan sát/đếm `document.querySelectorAll('[id^="inventory-report-list-table-row-"]')`: 20 dòng, 3 dòng trùng `id` `…-NO_EXPIRY-1hwss5g`.
4. (Tùy chọn) mở context menu/click dòng: selector `#inventory-report-list-table-row-2231d362-…-1hwss5g` không định vị duy nhất được 1 dòng (vi phạm Stable Element ID Invariant).

## 5. Bằng chứng (evidence)

Nguồn kết quả: [`retest1/qa-ac-results.json`](../08_testing/evidence/rework4-2026-12-18/retest1/qa-ac-results.json) (flow `AC-19`, bước s4/s6; `dupIds` trong metrics desktop); TR canonical: [TR-S13-001 6.0 §13](../08_testing/01_TR-S13-001_inventory_acceptance.md).

- [`desktop/ac-19-04-aging-desktop-table.png`](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/ac-19-04-aging-desktop-table.png) — AC-19/desktop/1440×1000 — bảng Aging hiển thị 20 dòng (có 3 dòng `QA4-SKU-NONE` tồn 3 giống nhau).
- [`desktop/ac-19-05-aging-desktop-bucket-filter.png`](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/ac-19-05-aging-desktop-bucket-filter.png) — AC-19/desktop/1440×1000 — lọc bucket `NO_EXPIRY` (các dòng trùng vẫn hiển thị).

![BUG-744 — AC-19/desktop/1440×1000 — bảng Aging có 3 dòng trùng #id](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/ac-19-04-aging-desktop-table.png)

Hình — BUG-744 — AC-19/desktop/1440×1000 — bảng Aging (20 dòng; 3 dòng `QA4-SKU-NONE` tồn 3 trùng `#id` `…-NO_EXPIRY-1hwss5g`).

![BUG-744 — AC-19/desktop/1440×1000 — lọc bucket NO_EXPIRY](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/ac-19-05-aging-desktop-bucket-filter.png)

Hình — BUG-744 — AC-19/desktop/1440×1000 — lọc bucket `NO_EXPIRY` (dòng trùng vẫn hiện).

## 6. Đề xuất xử lý & tiêu chí retest

- **Hướng xử lý đề xuất:** đảm bảo `rowKey` duy nhất tuyệt đối cho Aging: thêm **index dòng** hoặc `warehouse_id`/`warehouse_code` (nếu backend trả) hoặc `on_hand_qty`+kho vào fingerprint/composite key; hoặc đảm bảo `rowFingerprint` bao gồm toàn bộ row **+ số thứ tự trùng** (counter) để không va chạm khi nội dung trùng. Kiểm tra thêm row menu/cell ID sinh từ `rowKey` cũng duy nhất.
- **Retest (QA, cùng TR canonical):** mở Aging default + bucket `NO_EXPIRY` Desktop `1440×1000` + Mobile `390×844`; `rowCount == uniqueRowIds`, `dupIds=[]` (đặc biệt với nhiều kho cùng SKU/lô/bucket/số lượng); XNT/warehouse/stock IDs canonical không đổi; AC-19 và AC-20 đạt lại; cập nhật cùng `TR-S13-001`.
- **Không chấp nhận:** sửa ngoài write scope, đổi AC/scope, hoặc đóng bug khi chưa có evidence mới.

## 7. Triển khai Developer (FIX2 — 2026-12-19)

- **Trạng thái sau triển khai:** `Fixed — chờ QA retest` (không Done/Verified; QA `TASK-770` retest là bước quyết định). Handoff: [00_HANDOFF-S13-REWORK4-FIX2-WEB.md](./00_HANDOFF-S13-REWORK4-FIX2-WEB.md) 0.1.
- **Nguyên nhân gốc xác nhận lại:** API thật `GET /api/v1/inventory/reports/aging?page=0&size=20` chỉ trả các khóa `sku_id`, `sku_code`, `on_hand_qty`, `bucket` (và `lot_id`/`lot_no` khi có) — **không trả** `warehouse_id`/`warehouse_code`/`warehouse_name` (DTO `AgingRowDto` backend không đổi trong vòng web-only này). Vì vậy các dòng cùng SKU/lô/bucket/số lượng ở các kho khác nhau có payload giống hệt nhau: `rowFingerprint` băm toàn bộ field nên trùng fingerprint; `compositeRowKeys` gán `${base}-${fingerprint}` cho mọi dòng trùng base thứ 2 trở đi nên nhiều dòng (row/cell/badge/row-menu/action lấy từ `rowKey()`) dùng chung `#id`.
- **Bản sửa tận gốc (`plugins/inventory/web/src/app/components/inventory-data-view.component.ts`):**
  - `compositeRowKeys` gom dòng theo base key; base chỉ xuất hiện một lần giữ nguyên canonical `<base>` (XNT vẫn `<sku_id>`, warehouses/stock/receipts/rows khác giữ ID byte-for-byte).
  - Với base trùng: gom nhóm theo `rowFingerprint` (đã băm toàn bộ field của row nên nếu API bổ sung trường kho sau này sẽ tự phân biệt), sắp thứ tự nhóm theo fingerprint **xác định theo nội dung (không theo thứ tự sort UI)**. Nhóm nội dung đầu giữ canonical `base` cho dòng đầu; các nhóm nội dung khác nhận `base-fingerprint`; nhiều dòng trùng nội dung hoàn toàn nhận thêm hậu tố thứ tự xác định `-2`, `-3`... Mọi key cuối được đối chiếu tập key đã cấp trên trang (`claim`) nên không thể trùng kể cả khi va chạm hash; row/cell/badge/action/row-menu kế thừa `rowKey()` nên duy nhất tuyệt đối.
  - ID ổn định: cùng dữ liệu/URL cho cùng ID; đổi sort đổi thứ tự hiển thị nhưng nhóm fingerprint xác định theo nội dung và thứ tự tương đối các dòng trùng nội dung được giữ (sort ổn định) nên tập ID không đổi; F5/Back/Forward giữ ID; lọc bucket NO_EXPIRY giữ ID cho nhóm hiển thị. Không sửa backend/schema/config `rowKeyFields` (`['sku_id','lot_id','bucket']`).
- **Kiểm chứng thật (browser Playwright Desktop `1440×1000` + Mobile `390×844`, selector `#id`; log `.tmp/s13-rework4-fix2-verify.log`/`.json`, ảnh `.tmp/s13-rework4-fix2-shots/` — không phải evidence QA):**
  - **BUG-744 Desktop 22/22 PASS, Mobile 23/23 PASS.**
  - Mặc định `/settings/apps/inventory/reports?report=aging`: 20 dòng, `rowCount == uniqueRowIds` = 20, `dupIds=[]` toàn document; row 20 unique, cell 100 unique, row-menu 20 unique; 3 dòng `QA4-SKU-NONE`/`NO_EXPIRY`/tồn 3 có ID khác nhau `…-NO_EXPIRY`, `…-NO_EXPIRY-1hwss5g`, `…-NO_EXPIRY-1hwss5g-2` (không còn phần tử trùng `#id`).
  - Lọc bucket `NO_EXPIRY`: 8 dòng khớp API `bucket=NO_EXPIRY&page=0&size=20`; nhóm 4 dòng trùng nội dung có ID `…-NO_EXPIRY`, `…-1hwss5g`, `…-1hwss5g-2`, `…-1hwss5g-3`; nhóm 2 dòng `…-5kqnfe`, `…-5kqnfe-2`; `dupIds=[]`.
  - F5 giữ nguyên thứ tự + ID; sort `on_hand_qty` asc/desc cập nhật URL/aria-sort/thứ tự đúng, tập ID không đổi, `dupIds=[]`; Back/Forward khôi phục đúng trạng thái sort/bucket; row-menu/right-click context menu hoạt động trên từng dòng trùng, 0 trùng ID; click dòng không rời màn báo cáo.
  - Regression canonical ID (Desktop + Mobile): XNT 8 dòng khớp API `<sku_id>` không hậu tố; warehouses 18 dòng khớp API `<id>`; stock 20 dòng khớp composite canonical `warehouse_id-bin_id-sku_id-lot_id` từ API, không hậu tố; receipts 20 dòng khớp API `<id>`; click row mở đúng drawer tương ứng; 0 app `console.error`, 0 pageerror, 0 failed request, overflow 0; Mobile touch plugin-owned <40px = 0.
  - Build `npm run inventory:ui:build` EXIT 0; `npm run web:build` EXIT 0 (`modules/inventory/main.js` 924,650 bytes, md5 `6c3802a4c0625764a6c1e8775c699c01`); chỉ rebuild/restart `openerp-web` (healthy, container `5db707c78602…`, image `sha256:cef40f5d…`), served `/modules/inventory/main.js` md5 khớp local dist; i18n 6 file 996 key/file parity (không đổi key; md5 vi `fd2de32d…`, en `1c0c43d9…`); `InventoryContractTest` 4/0/0/0; static self-check sạch.
- **Giới hạn/ghi chú:** không có trường kho trong payload Aging nên các dòng trùng nội dung hoàn toàn chỉ được phân biệt bằng thứ tự xác định trong tập dòng trả về; nếu lọc phía server làm mất một phần nhóm trùng nội dung thì hậu tố thứ tự của các dòng còn lại có thể đánh lại từ đầu (vẫn xác định theo URL/dữ liệu và không trùng). Đề xuất Architect cân nhắc bổ sung `warehouse_id`/`warehouse_code` vào `AgingRowDto` ở vòng sau (không tự sửa backend ngoài write scope). QA retest vẫn cần xác nhận độc lập.

## 8. QA retest FIX2 (2026-12-19 — `TASK-770`, TR-S13-001 7.0 §15.3)

- **Kết quả retest FIX2:** flow `BUG-744` **Pass** — 8/8 bước Pass, 0 Fail; Desktop `1440×1000` + Mobile `390×844`; selector `#id`; 0 app `console.error`, 0 pageerror, overflow 0, mobile touch plugin-owned <40 = 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad.
- **Trạng thái QA:** **Verified — Done** (retest Pass thật có bằng chứng mới trong `retest2/`); giữ lịch sử Developer 0.1–0.2; QA không tự ký PM/khách hàng (PM gate `TASK-771`/`REV-S13-005` + khách hàng/reviewer Pending).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI+API | V2 /settings/apps/inventory/reports?report=aging: doi chieu bang Aging mac dinh voi API page 0 size 20; dem row/cell/row-menu ID trung; cac dong QA4-SKU-NONE/NO_EXPIRY/ton 3 tren trang co ID duy nhat | rowCount == uniqueRowIds == API rows (20); dupRows/dupCells/dupMenus/dupAll rong; noneRows khop API; moi dong QA4-SKU-NONE ton 3 tren trang co ID khac nhau dang 2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY[...] (khong trung); 0 console.error | apiRows=20 apiTotal=41; rowCount=20 unique=20; dupRows=[]; dupCells=0; dupMenus=0; dupAll=[]; noneRows=4 apiNone=4; qty3Rows=2; qty3Keys=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g"]; allQty3UnderBase=true; noneKeys=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1qyhd4u","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-svouor"] | **Pass** |
| s2 | desktop/UI+API | Loc bucket=NO_EXPIRY tren Aging (URL bucket=NO_EXPIRY); doi chieu API bucket NO_EXPIRY page 0 size 20 | URL bucket=NO_EXPIRY; rowCount khop API bucket; 0 ID trung (row/cell/row-menu/toan trang); nhom dong QA4-SKU-NONE/ton 3 trung noi dung gom >= 4 dong voi ID khac nhau, co du ["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO… | url=/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY; apiBucketRows=10 apiBQty3=5; rowCount=10 unique=10; dupRows=[]; dupCells=0; dupMenus=0; dupAll=[]; qty3Count=5; qty3Keys=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-2","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-3","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-4"]; requiredPresent=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a… | **Pass** |
| s3 | desktop/UI+API | Loc bucket=OVER_90 roi bo loc (tat ca) tren Aging | URL bucket=OVER_90 -> rowCount khop API bucket; bo loc -> ve day du; 0 ID trung o ca hai trang thai | overUrl=/settings/apps/inventory/reports?report=aging&bucket=OVER_90; apiOver=20; overRows=20 unique=20 dupAll=0; clearedUrl=/settings/apps/inventory/reports?report=aging; allRows=20 unique=20 dupAll=0 | **Pass** |
| s4 | desktop/UI | Sort cot on_hand_qty asc -> desc -> F5 -> Back -> Forward tren Aging | Click header: URL sort=on_hand_qty&direction=asc/desc + aria-sort ascending/descending + thu tu gia tri dung; F5 giu sort/ID; Back ve asc, Forward ve desc; 0 ID trung moi trang thai; tap ID on dinh qua F5 | defRows=20 unique=20; ascUrl=/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=asc aria=ascending rows=20 unique=20 ordered=true; descUrl=/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=desc aria=descending rows=20 unique=20 ordered=true; f5Url=/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=desc aria=descending sameIds=true dupAll=0; backUrl=/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=asc ariaBack=ascending sameIdsBack=true dupAll=0; fwdUrl=/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction… | **Pass** |
| s5 | desktop/UI | Tac dong 2 dong trung noi dung khac nhau bang #id trong bucket NO_EXPIRY: keyA=2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY / keyB=2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g; row-menu + chuot phai + click dong | Hai dong ton 3 trung noi dung co ID khac nhau; row-menu mo context menu dung dong (#inventory-context-menu + #inventory-report-context-menu-columns); Esc dong menu; chuot phai dong thu 2 mo menu; click tung dong giu man bao cao (URL bucket=NO_EXPIRY), 0 loi; 0 app console.error | ctxQty3=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-2","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-3","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-4"]; hasA=true hasB=true; hasMenuA=true hasMenuB=true; ctxOnA=true itemsA=["inventory-report-context-menu-columns"] closedA=true; ctxOnB=true itemsB=["inventory-report-context-menu-columns"] closedB=true; urlAfterA=/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY; urlAfterB=/settings/apps/inventory/reports?report=ag… | **Pass** |
| s6 | desktop/UI+API | Regression canonical ID: XNT (<sku_id>), warehouses (<id>), stock (composite warehouse_id-bin_id-sku_id-lot_id), receipts (<id>); click dong stock mo drawer dung dong | XNT row ID == <sku_id>; warehouses/receipts row ID == <id> API khong hau to; stock row ID == composite canonical tu API khong hau to; click dong stock mo drawer dung ban ghi (id = balance id cua row, text chua sku_code); 0 trung ID; 0 app console.error | xnt={"dom":["15d4f840-507e-424b-a1a8-1123251298bd","2231d362-041e-4e4c-9a56-1b75305f86dc","60975053-b77a-438f-a9d2-99e8a348af94","7195ddf1-a6d1-422a-a91d-3df03d29dc55","741ab8d9-a1eb-4856-aadc-efa036ae6e75","c52777c2-d08b-4b22-86c7-325397de5253","ced4c437-9120-4747-bba7-17c56c7e9c31","dec5cc23-f8df-4fab; warehouses={"dom":["03a2f684-f8b4-40c9-b35f-533d324d2413","0391b4a7-31ad-456c-a1f8-200914af60b1","71270261-c414-4522-8966-da75fbeafdfd","151f8039-6330-448a-b705-3d3f2782a73b","868ea5a1-a59e-4be2-9ef7-190007daa3d4","ee14fa84-2f79-4229-9c49-3ddfbbfa38a0","ae56f510-28b6-4895-8c44-cf69ec94cd69","0423bdef-1c7b-45b9; s… | **Pass** |
| s7 | desktop/UI | Metrics BUG-744 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; emojis=[]; dupIds=[]; footerBad=[] | **Pass** |
| s8 | mobile/UI | V2 mobile 390x844 /reports?report=aging: mac dinh, bucket NO_EXPIRY, F5, nut 3 cham dong trung noi dung, sort | rowCount == uniqueRowIds; 0 ID trung (row/cell/row-menu/toan trang) o mac dinh/bucket/F5/sort; mac dinh co dong QA4-SKU-NONE ton 3 ID duy nhat; bucket NO_EXPIRY co cung nhom dong ton 3 trung noi dung nhu desktop (>= 4 dong, gom ["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_E… | default: rows=20 unique=20 dupAll=0 qty3=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g"]; bucket: url=/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY rows=10 unique=10 dupAll=0 qty3=["2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-2","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-3","2231d362-041e-4e4c-9a56-1b75305f86dc-NO_EXPIRY-1hwss5g-4"] sameAsDesktop=true; f5: url=/settings/apps/inventory/reports?report=aging&buck… | **Pass** |

![BUG-744 QA retest FIX2 — Desktop 1440×1000 — bug-744-01-aging-default-unique-row-ids.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-744-01-aging-default-unique-row-ids.png)

Hình 1 — BUG-744 QA retest FIX2 / Desktop 1440×1000 / bug-744-01-aging-default-unique-row-ids.png — đường dẫn `/settings/apps/inventory/reports?report=aging`, overflow=0px.

![BUG-744 QA retest FIX2 — Desktop 1440×1000 — bug-744-02-aging-bucket-no-expiry-unique-row-ids.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-744-02-aging-bucket-no-expiry-unique-row-ids.png)

Hình 2 — BUG-744 QA retest FIX2 / Desktop 1440×1000 / bug-744-02-aging-bucket-no-expiry-unique-row-ids.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY`, overflow=0px.

![BUG-744 QA retest FIX2 — Desktop 1440×1000 — bug-744-03-aging-bucket-over-90-unique-row-ids.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-744-03-aging-bucket-over-90-unique-row-ids.png)

Hình 3 — BUG-744 QA retest FIX2 / Desktop 1440×1000 / bug-744-03-aging-bucket-over-90-unique-row-ids.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=OVER_90`, overflow=0px.

![BUG-744 QA retest FIX2 — Desktop 1440×1000 — bug-744-04-aging-sort-on-hand-asc.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-744-04-aging-sort-on-hand-asc.png)

Hình 4 — BUG-744 QA retest FIX2 / Desktop 1440×1000 / bug-744-04-aging-sort-on-hand-asc.png — đường dẫn `/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=asc`, overflow=0px.

![BUG-744 QA retest FIX2 — Desktop 1440×1000 — bug-744-05-aging-sort-on-hand-desc.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-744-05-aging-sort-on-hand-desc.png)

Hình 5 — BUG-744 QA retest FIX2 / Desktop 1440×1000 / bug-744-05-aging-sort-on-hand-desc.png — đường dẫn `/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=desc`, overflow=0px.

![BUG-744 QA retest FIX2 — Desktop 1440×1000 — bug-744-06-aging-sort-desc-f5.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-744-06-aging-sort-desc-f5.png)

Hình 6 — BUG-744 QA retest FIX2 / Desktop 1440×1000 / bug-744-06-aging-sort-desc-f5.png — đường dẫn `/settings/apps/inventory/reports?report=aging&sort=on_hand_qty&direction=desc`, overflow=0px.

![BUG-744 QA retest FIX2 — Desktop 1440×1000 — bug-744-07-aging-dup-rows-context-menu-second-row.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-744-07-aging-dup-rows-context-menu-second-row.png)

Hình 7 — BUG-744 QA retest FIX2 / Desktop 1440×1000 / bug-744-07-aging-dup-rows-context-menu-second-row.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY`, overflow=0px.

![BUG-744 QA retest FIX2 — Desktop 1440×1000 — bug-744-08-regression-xnt-canonical-sku-id.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-744-08-regression-xnt-canonical-sku-id.png)

Hình 8 — BUG-744 QA retest FIX2 / Desktop 1440×1000 / bug-744-08-regression-xnt-canonical-sku-id.png — đường dẫn `/settings/apps/inventory/reports?report=xnt&from=2026-12-01&to=2026-12-18`, overflow=0px.

![BUG-744 QA retest FIX2 — Desktop 1440×1000 — bug-744-09-regression-warehouses-canonical-id.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-744-09-regression-warehouses-canonical-id.png)

Hình 9 — BUG-744 QA retest FIX2 / Desktop 1440×1000 / bug-744-09-regression-warehouses-canonical-id.png — đường dẫn `/settings/apps/inventory/warehouses`, overflow=0px.

![BUG-744 QA retest FIX2 — Desktop 1440×1000 — bug-744-10-regression-stock-canonical-composite-id.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-744-10-regression-stock-canonical-composite-id.png)

Hình 10 — BUG-744 QA retest FIX2 / Desktop 1440×1000 / bug-744-10-regression-stock-canonical-composite-id.png — đường dẫn `/settings/apps/inventory/stock`, overflow=0px.

![BUG-744 QA retest FIX2 — Desktop 1440×1000 — bug-744-11-regression-receipts-canonical-id.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-744-11-regression-receipts-canonical-id.png)

Hình 11 — BUG-744 QA retest FIX2 / Desktop 1440×1000 / bug-744-11-regression-receipts-canonical-id.png — đường dẫn `/settings/apps/inventory/receipts`, overflow=0px.

![BUG-744 QA retest FIX2 — Desktop 1440×1000 — bug-744-12-regression-stock-row-drawer-matches-key.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-744-12-regression-stock-row-drawer-matches-key.png)

Hình 12 — BUG-744 QA retest FIX2 / Desktop 1440×1000 / bug-744-12-regression-stock-row-drawer-matches-key.png — đường dẫn `/settings/apps/inventory/stock?drawer=stock&id=0dc18f1f-0ddb-41ef-a1af-120d3987049e`, overflow=0px.

![BUG-744 QA retest FIX2 — Mobile 390×844 — bug-744-01-aging-mobile-default-unique-row-ids.png](../08_testing/evidence/rework4-2026-12-18/retest2/mobile/bug-744-01-aging-mobile-default-unique-row-ids.png)

Hình 13 — BUG-744 QA retest FIX2 / Mobile 390×844 / bug-744-01-aging-mobile-default-unique-row-ids.png — đường dẫn `/settings/apps/inventory/reports?report=aging`, overflow=0px.

![BUG-744 QA retest FIX2 — Mobile 390×844 — bug-744-02-aging-mobile-bucket-no-expiry.png](../08_testing/evidence/rework4-2026-12-18/retest2/mobile/bug-744-02-aging-mobile-bucket-no-expiry.png)

Hình 14 — BUG-744 QA retest FIX2 / Mobile 390×844 / bug-744-02-aging-mobile-bucket-no-expiry.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY`, overflow=0px.

![BUG-744 QA retest FIX2 — Mobile 390×844 — bug-744-03-aging-mobile-bucket-f5.png](../08_testing/evidence/rework4-2026-12-18/retest2/mobile/bug-744-03-aging-mobile-bucket-f5.png)

Hình 15 — BUG-744 QA retest FIX2 / Mobile 390×844 / bug-744-03-aging-mobile-bucket-f5.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY`, overflow=0px.

![BUG-744 QA retest FIX2 — Mobile 390×844 — bug-744-04-aging-mobile-row-menu-context-menu-duplicate-row.png](../08_testing/evidence/rework4-2026-12-18/retest2/mobile/bug-744-04-aging-mobile-row-menu-context-menu-duplicate-row.png)

Hình 16 — BUG-744 QA retest FIX2 / Mobile 390×844 / bug-744-04-aging-mobile-row-menu-context-menu-duplicate-row.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY`, overflow=0px.

![BUG-744 QA retest FIX2 — Mobile 390×844 — bug-744-05-aging-mobile-sort-on-hand-asc.png](../08_testing/evidence/rework4-2026-12-18/retest2/mobile/bug-744-05-aging-mobile-sort-on-hand-asc.png)

Hình 17 — BUG-744 QA retest FIX2 / Mobile 390×844 / bug-744-05-aging-mobile-sort-on-hand-asc.png — đường dẫn `/settings/apps/inventory/reports?report=aging&bucket=NO_EXPIRY&sort=on_hand_qty&direction=asc`, overflow=0px.

## 9. Lịch sử

| Version | Ngày | Người | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-qa` | **Open** | Phát hiện trong QA retest FIX1 (TR-S13-001 6.0 §13, flow `AC-19` s6 metrics `dupIds`); chưa fix/retest; ảnh `retest1/desktop/ac-19-04-*`, `ac-19-05-*` |
| 0.2 | 2026-12-19 | `sdlc-developer` | **Fixed — chờ QA retest** | Sửa tận gốc `compositeRowKeys` trong `inventory-data-view.component.ts` (nhóm theo fingerprint xác định theo nội dung + hậu tố thứ tự cho dòng trùng nội dung + chống trùng tuyệt đối); browser Desktop+Mobile BUG-744 45/45 check PASS (22 desktop + 23 mobile), `dupIds=[]`, F5/sort/bucket/Back/Forward/context menu đúng; regression canonical XNT/warehouse/stock/receipts đạt; build/contract/i18n/docker-web/static đạt; handoff `-FIX2-WEB` 0.1; không sửa backend; chưa QA retest, không Done/Verified |
| 0.3 | 2026-12-19 | `sdlc-qa` | **Verified — Done** | QA retest FIX2 (`TASK-770`, TR-S13-001 7.0 §15.3): flow `BUG-744` Pass 8/8 bước Desktop+Mobile — Aging mặc định 20 dòng/20 ID duy nhất (`apiTotal=41`; 4 dòng `QA4-SKU-NONE`, 2 dòng tồn 3 trên trang: `…-NO_EXPIRY`, `…-NO_EXPIRY-1hwss5g`), bucket `NO_EXPIRY` 10 dòng/10 unique (nhóm tồn 3 trùng nội dung 5 dòng: `…-NO_EXPIRY`, `…-1hwss5g`, `…-1hwss5g-2`, `…-1hwss5g-3`, `…-1hwss5g-4`; API bucket 10 dòng/5 dòng tồn 3), `dupIds=[]` toàn trang, sort/F5/Back/Forward giữ URL+ID (`sameIds=true`), row-menu/chuột phải 2 dòng tồn 3 khác nhau (`…-NO_EXPIRY` và `…-NO_EXPIRY-1hwss5g`) mở đúng menu, click giữ URL bucket, canonical ID XNT (`<sku_id>`)/warehouses/stock/receipts không đổi + drawer stock khớp đúng bản ghi (id balance + sku_code); 0 app `console.error`/overflow/touch<40; `retest2/` evidence; không tự ký PM/khách hàng |
