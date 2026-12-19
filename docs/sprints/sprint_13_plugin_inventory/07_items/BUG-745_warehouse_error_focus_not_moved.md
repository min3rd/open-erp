# [BUG-745] Drawer tạo kho không chuyển focus về trường lỗi đầu tiên khi validation thất bại

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-745 / Bug / Sprint 13 — Rework 4 retest FIX1 (2026-12-18) |
| Severity / trạng thái | **Medium** / **Verified — Done** — QA retest FIX2 (`TASK-770`, TR-S13-001 7.0 §15.4) **Pass thật 8/8 bước** Desktop `1440×1000` + Mobile `390×844` có evidence `retest2/` (Save rỗng → focus `code`; thiếu `name` → focus `name`; giữ dữ liệu; 0 request; tạo kho hợp lệ 1 POST 201; edit thiếu name → focus `name`, 0 PUT; spot-check policy/period/location/create; mobile full-width, overflow 0, touch<40 = 0); phát hiện trong QA retest FIX1 (`TR-S13-001` 6.0 §13); `sdlc-developer` đã sửa tận gốc trong FIX2 (2026-12-19); PM gate `TASK-771`/`REV-S13-005` + khách hàng/reviewer **Pending** (QA không tự ký thay). |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 6.0 §13, flow `AC-18`) / đề xuất `sdlc-developer` (web plugin `plugins/inventory/web/src/app/components/inventory-warehouse-drawer.component.ts` — bổ sung focus trường lỗi đầu sau validate như SKU/receipt/transfer drawer) — PM điều phối |
| AC / flow / mức | AC-S13-004-18 (Fail tiêu chí con focus trường lỗi đầu), AC-S13-004-05 · flow `AC-18` s1 · **Medium** |
| Cập nhật / input version | 2026-12-18 / TR-S13-001 6.0 §13 · TP-S13-001 4.1 · evidence `rework4-2026-12-18/retest1/` |
| Input / baseline | Branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 chưa commit (không commit/push); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (79 migration, không đổi); QA không reset DB/Redis/volume/container. |
| depends / blocks / parent | blocks: AC-S13-004-18 (tiêu chí con focus) · parent: [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md), [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Vấn đề

Theo AC-S13-004-18, khi form ghi gặp lỗi validation phải hiển thị lỗi cạnh ô + **focus trường lỗi đầu** + giữ dữ liệu đã nhập. Trên drawer tạo kho (`/settings/apps/inventory/warehouses?drawer=create`, `inventory-warehouse-drawer`), khi Save rỗng: lỗi inline `code`/`name` hiển thị đúng, dữ liệu đã nhập được giữ, `[drawer-footer]` sạch — **nhưng focus vẫn nằm ở nút Lưu** (`inventory-warehouse-drawer-save`), không chuyển về `inventory-warehouse-drawer-input-code`.

Trong khi đó các form khác đã có focus management (`inventory-sku-drawer.component.ts` dòng 215 gọi `element.focus()`; receipt/transfer/scan/home có `.focus()`). Warehouse drawer không có bước focus sau validate (grep code không thấy `.focus()` trong `inventory-warehouse-drawer.component.ts`).

## 2. Kỳ vọng (Expected)

- Sau khi Submit/Save drawer tạo kho với trường bắt buộc rỗng: `document.activeElement.id === 'inventory-warehouse-drawer-input-code'` (trường lỗi đầu theo thứ tự form); lỗi inline vẫn hiển thị; dữ liệu giữ; không gửi request.

## 3. Thực tế (Actual)

- QA retest flow `AC-18` s1 (Desktop `1440×1000`): mở `/warehouses?drawer=create` → click `#inventory-warehouse-drawer-save` rỗng → `codeError="Trường bắt buộc"`, `nameError="Trường bắt buộc"`, `retained` giữ nguyên sau khi nhập mã, `footer` không có `bg-*`/`border-t` — nhưng `focusAfterErr="inventory-warehouse-drawer-save"` ≠ `inventory-warehouse-drawer-input-code`.
- Flow AC-18 kết quả **Fail** (1/4 bước Fail); AC-S13-004-18 ghi **Fail** (BUG-745 Medium).

## 4. Bước tái hiện

1. Đăng nhập V2 (`QA4_V2_WAREHOUSE_ADMIN`), mở `/settings/apps/inventory/warehouses?drawer=create` (hoặc bấm nút Tạo kho).
2. Không nhập gì, bấm `#inventory-warehouse-drawer-save` (hoặc nhập chỉ mã rồi Save).
3. Kiểm tra `document.activeElement.id` → `inventory-warehouse-drawer-save` (nút Lưu), không phải `inventory-warehouse-drawer-input-code`.
4. Quan sát lỗi inline vẫn hiển thị và dữ liệu đã nhập không mất.

## 5. Bằng chứng (evidence)

Nguồn kết quả: [`retest1/qa-ac-results.json`](../08_testing/evidence/rework4-2026-12-18/retest1/qa-ac-results.json) (flow `AC-18` s1: `focusAfterErr="inventory-warehouse-drawer-save"`, `retained="QA4-RT1-RETAIN"`, `footer` sạch); TR canonical: [TR-S13-001 6.0 §13](../08_testing/01_TR-S13-001_inventory_acceptance.md).

- [`desktop/ac-18-01-validation-inline-focus-retain.png`](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/ac-18-01-validation-inline-focus-retain.png) — AC-18/desktop/1440×1000 — drawer tạo kho sau Save rỗng: lỗi inline `code`/`name`, dữ liệu giữ, focus ở nút Lưu (không vào ô code).
- [`desktop/ac-05-01-create-required-validation.png`](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/ac-05-01-create-required-validation.png) — AC-05/desktop/1440×1000 — cùng drawer validation rỗng (bối cảnh).

![BUG-745 — AC-18/desktop/1440×1000 — drawer tạo kho validation rỗng, focus không chuyển về trường lỗi đầu](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/ac-18-01-validation-inline-focus-retain.png)

Hình — BUG-745 — AC-18/desktop/1440×1000 — drawer tạo kho sau Save rỗng: lỗi inline + giữ dữ liệu đúng, nhưng focus vẫn ở nút Lưu.

## 6. Đề xuất xử lý & tiêu chí retest

- **Hướng xử lý đề xuất:** trong `inventory-warehouse-drawer.component.ts` sau khi validate lỗi, focus phần tử lỗi đầu tiên (`inventory-warehouse-drawer-input-code` nếu lỗi code, kế đến name, …) tương tự `inventory-sku-drawer`/`inventory-transfer-drawer`; rà soát các drawer tạo/sửa khác (issue/receipt/chính sách/kỳ) đảm bảo cùng hành vi.
- **Retest (QA, cùng TR canonical):** Desktop + Mobile drawer tạo kho Save rỗng và Save thiếu 1 trường → `activeElement` là trường lỗi đầu, lỗi inline + giữ dữ liệu, không gửi request; AC-18 đạt lại; cập nhật `TR-S13-001`.
- **Không chấp nhận:** sửa ngoài write scope, đổi AC/scope, hoặc đóng bug khi chưa có evidence mới.

## 7. Triển khai Developer (FIX2 — 2026-12-19)

- **Trạng thái sau triển khai:** `Fixed — chờ QA retest` (không Done/Verified; QA `TASK-770` retest là bước quyết định). Handoff: [00_HANDOFF-S13-REWORK4-FIX2-WEB.md](./00_HANDOFF-S13-REWORK4-FIX2-WEB.md) 0.1.
- **Nguyên nhân gốc xác nhận lại:** `createWarehouse()`/`updateWarehouse()` và `applyError()` trong `plugins/inventory/web/src/app/components/inventory-warehouse-drawer.component.ts` chỉ `fieldErrors.set(...)` rồi return/toast, không gọi focus sau khi lỗi inline render; nút Save giữ focus (`document.activeElement.id === 'inventory-warehouse-drawer-save'`).
- **Bản sửa tận gốc:**
  - Bổ sung helper dùng chung `focusFirstInventoryField(fields, order)` trong `plugins/inventory/web/src/app/core/inventory-confirm-escape.ts` (tái dùng `focusInventoryElement` có retry sau render, `scrollIntoView({block:'nearest'})` + `focus()`).
  - `inventory-warehouse-drawer.component.ts`: thứ tự focus lỗi đầu theo form `code → name → name_en → branch_id → warehouse_type → bin_mode`; gọi sau validate thất bại của `createWarehouse()` (rỗng → `inventory-warehouse-drawer-input-code`; chỉ thiếu name → `inventory-warehouse-drawer-input-name`) và sau `applyError()` (lỗi field từ API); vẫn giữ dữ liệu, lỗi inline, không gửi request, không đổi Esc/confirm/drawer.
  - **Rà nhanh các form/drawer khác (trong scope web, sửa nhỏ cùng mẫu):** `inventory-issue-drawer.component.ts` (focus lỗi dòng đầu trong `validatePickLines` + lỗi dòng API), `inventory-receipt-drawer.component.ts` (focus lỗi dòng đầu trong `validateReceiveLines` + lỗi dòng API), `inventory-policy-screen.component.ts` (focus `near_expiry_days`/`stale_transit_days`), `inventory-period-drawer.component.ts` (focus `period_month`/`closed_until`; `unlock-reason`/`checker-user-id`), `inventory-create-drawer.component.ts` (focus warehouse/to-warehouse/voucher_type/reference/scope/bin hoặc dòng lỗi đầu), `inventory-location-drawer.component.ts` (code → name → zone → rack), `inventory-bin-freeze-drawer.component.ts` (`inventory-bin-freeze-input-reason`), `inventory-lot-drawer.component.ts` (`inventory-lot-hold-input-reason`), `inventory-reverse-drawer.component.ts` (`reason` → `posting_at`). `inventory-sku-drawer.component.ts` và `inventory-transfer-drawer.component.ts` đã có focus-first-error từ trước (giữ nguyên).
- **Kiểm chứng thật (browser Playwright Desktop `1440×1000` + Mobile `390×844`, selector `#id`; log `.tmp/s13-rework4-fix2-verify.log`/`.json`, ảnh `.tmp/s13-rework4-fix2-shots/` — không phải evidence QA):**
  - **BUG-745 Desktop 14/14 PASS, Mobile 16/16 PASS.**
  - V2 `/settings/apps/inventory/warehouses?drawer=create` Save rỗng: lỗi inline `code`/`name` = "Trường bắt buộc"; `document.activeElement.id === 'inventory-warehouse-drawer-input-code'`; 0 request non-GET; drawer mở; `[drawer-footer]` sạch; `dupIds=[]`, overflow 0; Mobile touch plugin-owned <40px = 0 (41 phần tử kiểm).
  - Nhập `code` (giữ dữ liệu) rồi Save thiếu `name`: `activeElement.id === 'inventory-warehouse-drawer-input-name'`; lỗi `code` đã xóa, lỗi `name` hiển thị, `code` giữ nguyên; 0 request non-GET.
  - Nhập `name` hợp lệ → Save: đúng 1 `POST /api/v1/inventory/warehouses` thành công (Desktop tạo `QA4F2D-RBVH` id `ff47d457-479b-44b9-9ba6-5c2de2e5cc2b`; Mobile tạo `QA4F2M-RBVH` id `e1fadaff-6216-4381-a62d-f377d081f0d2`); URL chuyển `drawer=warehouse&id=<id>&tab=info`, detail hiển thị code; Mobile overflow 0, touch <40 = 0, `dupIds=[]`.
  - Spot-check các form sửa thêm (Desktop): policy range sai → focus `inventory-policy-input-near-expiry-days`, lỗi inline 2 trường, không confirm/PUT; period create rỗng → focus `inventory-period-input-month`, lỗi inline 2 trường, không POST; location drawer rỗng → focus `inventory-location-input-code`, lỗi inline code/name, không POST; create voucher drawer (V4) rỗng → focus `inventory-create-input-warehouse`, lỗi inline, không POST; tất cả 0 `console.error`/pageerror/failed request/overflow.
  - Build/contract/i18n/docker-web/static đạt (xem handoff `-FIX2-WEB` 0.1 §4).
- **Giới hạn/ghi chú:** đã sửa thêm focus-first-error cho các form có cùng lỗi; browser spot-check trực tiếp policy/period/location/create (4/4 PASS), các form issue/receipt/bin-freeze/lot/reverse đã qua rà soát mã + TypeScript build nhưng chưa browser-test trực tiếp từng validation (QA retest AC-08..AC-14 sẽ xác nhận). Không sửa backend.

## 8. QA retest FIX2 (2026-12-19 — `TASK-770`, TR-S13-001 7.0 §15.4)

- **Kết quả retest FIX2:** flow `BUG-745` **Pass** — 8/8 bước Pass, 0 Fail; Desktop `1440×1000` + Mobile `390×844`; selector `#id`; 0 app `console.error`, 0 pageerror, overflow 0, mobile touch plugin-owned <40 = 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad.
- **Trạng thái QA:** **Verified — Done** (retest Pass thật có bằng chứng mới trong `retest2/`); giữ lịch sử Developer 0.1–0.2; QA không tự ký PM/khách hàng (PM gate `TASK-771`/`REV-S13-005` + khách hàng/reviewer Pending).

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /warehouses?drawer=create -> Save rong: kiem tra activeElement, loi inline code/name, giu drawer, 0 request, drawer-footer sach | document.activeElement.id == inventory-warehouse-drawer-input-code; loi inline code + name; khong gui request non-GET; drawer mo; [drawer-footer] khong bg-*/border-t | codeError="Trường bắt buộc"; nameError="Trường bắt buộc"; activeElement="inventory-warehouse-drawer-input-code"; nonGetRequests=0; drawerOpen=true; footerBad=0 | **Pass** |
| s2 | desktop/UI | Nhap code -> Save thieu name: kiem tra activeElement, loi inline, giu code, 0 request | activeElement == inventory-warehouse-drawer-input-name; loi code da xoa; loi name hien; code giu nguyen; 0 request non-GET | activeElement="inventory-warehouse-drawer-input-name"; codeError=""; nameError="Trường bắt buộc"; codeKept="QA4-RT2-WHD-PU9Q"; nonGetRequests=0 | **Pass** |
| s3 | desktop/UI+API | Nhap name hop le -> Save: tao kho that qua UI; kiem tra POST count/response, URL detail, API DTO, hien thi code | Dung 1 POST /api/v1/inventory/warehouses thanh cong; URL drawer=warehouse&id=<id>&tab=info; API tra code khop; detail hien code; 0 app console.error | createdId=7857bce8-cc6f-4a6b-b569-80947f06c7e3; code=QA4-RT2-WHD-PU9Q; exactPosts=1; postStatuses=[201]; url=/settings/apps/inventory/warehouses?drawer=warehouse&id=7857bce8-cc6f-4a6b-b569-80947f06c7e3&tab=info; detailHasCode=true; appConsoleErrors=0 | **Pass** |
| s4 | desktop/UI | Mo edit kho vua tao (?edit=1) -> xoa name -> Save: kiem tra focus loi dau, loi inline, 0 PUT | activeElement == inventory-warehouse-drawer-input-name; loi inline name; 0 request PUT/PATCH | activeElement="inventory-warehouse-drawer-input-name"; nameError="Trường bắt buộc"; putRequests=0->0 | **Pass** |
| s5 | desktop/UI | Rà nhanh focus-first-error các form khác (policy range sai, period create rong, location add-zone rong) | policy -> activeElement near_expiry_days, loi inline 2 truong, khong confirm/PUT; period -> month, loi inline, 0 POST; location -> code, loi inline, 0 POST; 0 app console.error | {"policy":{"active":"inventory-policy-input-near-expiry-days","errNear":"Ngưỡng cận hạn phải là số nguyên từ 0 đến 365","errStale":"Ngưỡng chuyển treo phải là số nguyên từ 1 đến 365","confirm":false,"put":0},"period":{"active":"inventory-period-input-month","errMonth":"Trường bắt buộc","errClosed":"Trường bắt buộc","post":0},"location":{"whCode":"QA4-RT1-STK","active":"inventory-location-input-code","errCode":"Trường bắt buộc","errName":"Trường bắt buộc","post":0,"shot":"desktop/bug-745-07-spot-location-focus-code.png"}} | **Pass** |
| s6 | desktop/UI | Metrics BUG-745 desktop | 0 app console.error; 0 pageerror; overflow 0; 0 raw key/UUID/ISO/emoji/dupId/footerBad | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[]; footerBad=[] | **Pass** |
| s7 | desktop/UI | V4 quick action tao phieu nhap -> Save khi rong: kiem tra focus-first-error header warehouse | activeElement == inventory-create-input-warehouse; loi inline/warehouse + form error; 0 POST /receipts | activeElement="inventory-create-input-warehouse"; warehouseError="Trường bắt buộc"; formError="Cần ít nhất một dòng hàng"; receiptPosts=0->0 | **Pass** |
| s8 | mobile/UI | V2 mobile 390x844 /warehouses?drawer=create: Save rong -> dien code -> Save -> dien hop le -> tao kho that | Save rong: activeElement code, loi inline code/name, 0 request; thieu name: activeElement name, code giu, 0 request; hop le: 1 POST thanh cong, URL drawer=warehouse&id&tab=info, detail hien code; drawer full-width; overflow 0; touch plugin-owned <40 = 0; 0 app console.error/pageerror | panelRect={"x":0,"y":0,"w":390,"h":844,"vw":390,"vh":844}; empty: focus="inventory-warehouse-drawer-input-code" codeErr="Trường bắt buộc" nameErr="Trường bắt buộc" reqs=0; missingName: focus="inventory-warehouse-drawer-input-name" nameErr="Trường bắt buộc" codeKept="QA4-RT2-WHM-PU9Q" reqs=0; created: id=0cc5cf36-dfb1-4b00-9aef-b02e4365c22e code=QA4-RT2-WHM-PU9Q posts=1 statuses=[201] url=/settings/apps/inventory/warehouses?drawer=warehouse&id=0cc5cf36-dfb1-4b00-9aef-b02e4365c22e&tab=info detailHasCode=true; overflowMax=0; touchUnder40=0 []; appConsoleErrors=0; pageErrors=0 | **Pass** |

![BUG-745 QA retest FIX2 — Desktop 1440×1000 — bug-745-01-warehouse-drawer-empty-focus-code.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-745-01-warehouse-drawer-empty-focus-code.png)

Hình 1 — BUG-745 QA retest FIX2 / Desktop 1440×1000 / bug-745-01-warehouse-drawer-empty-focus-code.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![BUG-745 QA retest FIX2 — Desktop 1440×1000 — bug-745-02-warehouse-drawer-missing-name-focus-name.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-745-02-warehouse-drawer-missing-name-focus-name.png)

Hình 2 — BUG-745 QA retest FIX2 / Desktop 1440×1000 / bug-745-02-warehouse-drawer-missing-name-focus-name.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![BUG-745 QA retest FIX2 — Desktop 1440×1000 — bug-745-03-warehouse-drawer-created-detail-info.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-745-03-warehouse-drawer-created-detail-info.png)

Hình 3 — BUG-745 QA retest FIX2 / Desktop 1440×1000 / bug-745-03-warehouse-drawer-created-detail-info.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=7857bce8-cc6f-4a6b-b569-80947f06c7e3&tab=info`, overflow=0px.

![BUG-745 QA retest FIX2 — Desktop 1440×1000 — bug-745-04-warehouse-edit-empty-name-focus-name.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-745-04-warehouse-edit-empty-name-focus-name.png)

Hình 4 — BUG-745 QA retest FIX2 / Desktop 1440×1000 / bug-745-04-warehouse-edit-empty-name-focus-name.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=7857bce8-cc6f-4a6b-b569-80947f06c7e3&tab=info&edit=1`, overflow=0px.

![BUG-745 QA retest FIX2 — Desktop 1440×1000 — bug-745-05-spot-policy-focus-near-expiry.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-745-05-spot-policy-focus-near-expiry.png)

Hình 5 — BUG-745 QA retest FIX2 / Desktop 1440×1000 / bug-745-05-spot-policy-focus-near-expiry.png — đường dẫn `/settings/apps/inventory/policy`, overflow=0px.

![BUG-745 QA retest FIX2 — Desktop 1440×1000 — bug-745-06-spot-period-focus-month.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-745-06-spot-period-focus-month.png)

Hình 6 — BUG-745 QA retest FIX2 / Desktop 1440×1000 / bug-745-06-spot-period-focus-month.png — đường dẫn `/settings/apps/inventory/period-locks?drawer=period-create`, overflow=0px.

![BUG-745 QA retest FIX2 — Desktop 1440×1000 — bug-745-07-spot-location-focus-code.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-745-07-spot-location-focus-code.png)

Hình 7 — BUG-745 QA retest FIX2 / Desktop 1440×1000 / bug-745-07-spot-location-focus-code.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=71270261-c414-4522-8966-da75fbeafdfd&tab=locations`, overflow=0px.

![BUG-745 QA retest FIX2 — Desktop 1440×1000 — bug-745-08-spot-create-voucher-focus-warehouse.png](../08_testing/evidence/rework4-2026-12-18/retest2/desktop/bug-745-08-spot-create-voucher-focus-warehouse.png)

Hình 8 — BUG-745 QA retest FIX2 / Desktop 1440×1000 / bug-745-08-spot-create-voucher-focus-warehouse.png — đường dẫn `/settings/apps/inventory/receipts?drawer=create&kind=receipt`, overflow=0px.

![BUG-745 QA retest FIX2 — Mobile 390×844 — bug-745-01-warehouse-drawer-mobile-empty-focus-code.png](../08_testing/evidence/rework4-2026-12-18/retest2/mobile/bug-745-01-warehouse-drawer-mobile-empty-focus-code.png)

Hình 9 — BUG-745 QA retest FIX2 / Mobile 390×844 / bug-745-01-warehouse-drawer-mobile-empty-focus-code.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![BUG-745 QA retest FIX2 — Mobile 390×844 — bug-745-02-warehouse-drawer-mobile-missing-name-focus-name.png](../08_testing/evidence/rework4-2026-12-18/retest2/mobile/bug-745-02-warehouse-drawer-mobile-missing-name-focus-name.png)

Hình 10 — BUG-745 QA retest FIX2 / Mobile 390×844 / bug-745-02-warehouse-drawer-mobile-missing-name-focus-name.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=create`, overflow=0px.

![BUG-745 QA retest FIX2 — Mobile 390×844 — bug-745-03-warehouse-drawer-mobile-created-detail-info.png](../08_testing/evidence/rework4-2026-12-18/retest2/mobile/bug-745-03-warehouse-drawer-mobile-created-detail-info.png)

Hình 11 — BUG-745 QA retest FIX2 / Mobile 390×844 / bug-745-03-warehouse-drawer-mobile-created-detail-info.png — đường dẫn `/settings/apps/inventory/warehouses?drawer=warehouse&id=0cc5cf36-dfb1-4b00-9aef-b02e4365c22e&tab=info`, overflow=0px.

## 9. Lịch sử

| Version | Ngày | Người | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-qa` | **Open** | Phát hiện trong QA retest FIX1 (TR-S13-001 6.0 §13, flow `AC-18` s1: `focusAfterErr="inventory-warehouse-drawer-save"`); chưa fix/retest |
| 0.2 | 2026-12-19 | `sdlc-developer` | **Fixed — chờ QA retest** | Thêm `focusFirstInventoryField` + focus-first-error cho warehouse drawer (create/update/applyError) và rà nhanh/sửa nhỏ cho issue, receipt, policy, period, create, location, bin-freeze, lot, reverse; browser Desktop+Mobile BUG-745 30/30 check PASS (activeElement code/name đúng, 0 request khi lỗi, tạo kho hợp lệ, 0 console.error/overflow/touch<40), spot-check 4 form khác PASS; build/contract/i18n/docker-web/static đạt; không sửa backend; chưa QA retest, không Done/Verified |
| 0.3 | 2026-12-19 | `sdlc-qa` | **Verified — Done** | QA retest FIX2 (`TASK-770`, TR-S13-001 7.0 §15.4): flow `BUG-745` Pass 8/8 bước Desktop+Mobile — Save rỗng `activeElement=inventory-warehouse-drawer-input-code`, lỗi inline `code`/`name`, 0 request; nhập code Save thiếu name `activeElement=inventory-warehouse-drawer-input-name`, code giữ, 0 request; nhập hợp lệ tạo kho `QA4-RT2-WHD-PU9Q`/`QA4-RT2-WHM-PU9Q` (1 POST 201, URL `drawer=warehouse&id&tab=info`, hiển thị code); edit thiếu name focus `name`, 0 PUT; spot-check policy/period/location (`QA4-RT1-STK`)/create voucher đúng focus lỗi đầu, 0 request/POST; mobile panel `390×844`, overflow 0, touch<40 = 0; 0 app `console.error`; `retest2/` evidence; không tự ký PM/khách hàng |
