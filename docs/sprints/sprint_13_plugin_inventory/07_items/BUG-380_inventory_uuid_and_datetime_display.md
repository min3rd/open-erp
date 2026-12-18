# [BUG-380] Hiện UUID thô và ngày giờ ISO thay vì mã/tên + `dd/MM/yyyy HH:mm`

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-380 / Sprint 13 — scope delta 2026-12-16 |
| Severity / trạng thái | **High** / **Verified/Done** — QA TR 4.5 §10.5: AC-26(a)(b)(d) Pass, 0 UUID thô, ngày `dd/MM/yyyy HH:mm` vi/en; PM đóng 2026-12-16 |
| Reporter / owner-agent | Yêu cầu trực tiếp người dùng 2026-12-16 / `sdlc-developer` (+ architect nếu thiếu field DTO) |
| AC / dependency | `CONF-S13-002` **AC-26(a)(b)(d)** · `DES-UI-S13-001` 0.6 · block TASK-669 |

## 1. Bằng chứng trong code/ảnh
- `inventory-list-screen.component.html`: dòng 110 `drawerId()` (UUID) trong band; các dòng 125/174/236 `sku_code || sku_id` (rơi về UUID); dòng 195 `suggestion.sku_id / suggestion.lot_id`; audit hiển thị actor UUID.
- Ảnh TR 4.4 `FL-10-step-01/03` cho thấy `SKU:<uuid>`, `WAREHOUSE:<uuid>`; `FL-08`/`FL-09` hiện ngày ISO `2026-12-01T00:00:00Z`.

## 2. Kỳ vọng
- Mọi chỗ hiển thị: bảng, drawer, audit, toast, suggestion → dùng `code + name` / số phiếu / `lot_no` từ DTO có sẵn (`warehouseCode`, `warehouseName`, `fromWarehouseCode`, `toWarehouseCode`, `skuCode`, `postingAt`). Nếu field thiếu, báo architect bổ sung DTO additive (không đổi contract, không `Map<String,Object>`).
- Ngày giờ thống nhất `dd/MM/yyyy HH:mm` theo locale vi/en qua i18n/DatePipe; 0 raw ISO; 0 emoji; 100% i18n.
- Giữ chuẩn UI/UX: high-density, `rounded-none`/`rounded-sm`, border neutral, SVG icon, sticky header/footer + filter/sort/columns/context menu, stable `#id`. Ảnh before/after cùng viewport.

## 3. Điều kiện Done
- Grep/kiểm chứng 0 fallback UUID trong template; static check + i18n check sạch; QA chụp before/after trong TR bản mới; 0 console.error/overflow=0.

## 4. Triển khai Developer (2026-12-16)
- **Baseline:** branch `feat/sprint-13-plugin-inventory`, HEAD thực tế `453e9017` (gói việc ghi `f5bbe582`); không restart/reset infra.
- **7 vị trí UUID (DES §14.3.1):** bỏ `sku_code || sku_id` ở 3 dòng; suggestion dùng field additive `sku_code/sku_name/lot_no/bin_code` (`PickingSuggestionDto` + `InventoryDtoEnricher.enrichSuggestions()` tenant-scoped); drawer band dùng `drawerLabel()` (số phiếu/đợt/mã) thay `drawerId()`; period dùng `unlock_approver_name` (null → ô trống có nhãn `inventory.col.actor`); audit drawer bỏ band `entityId()`, ẩn actor/lineage dạng UUID.
- **Ngày:** `formatDate()` trong `inventory-display.util.ts` trả deterministic `dd/MM/yyyy HH:mm` cho cả vi/en, invalid/empty → ô trống (không trả ISO); thêm `inventory.format.datetime` vào 2 dictionary web (build đồng bộ sang resource backend).
- Kiểm chứng: `mvn -f plugins/pom.xml -pl inventory test` 27/0; static-check 0 emoji/0 raw-pattern/spec.ts=0/fetch=0/inline-template=0; browser self-check 4 drawer: 0 UUID trong `innerText`, 0 `console.error`; ảnh `.tmp/scope-delta-*.png`. Chưa đánh Done/Pass.
- **Hạn chế:** runtime backend chưa nạp DTO enrichment (không restart) nên suggestion tên/lô và `unlock_approver_name` chưa có giá trị trên app đang chạy; code + test PG/Redis đã sẵn sàng, QA cần backend redeploy. `unlock_approver_name` luôn null do plugin không có user-directory Core — dependency PM nếu muốn tên thật.

## 5. Kết quả kiểm chứng QA (2026-12-16, TR-S13-001 4.5)

- **Verification status: QA verified — chờ PM; KHÔNG tự Done.** Backend đã redeploy (PID 13328) nên enrichment có thật trên runtime; QA không kế thừa Pass từ Dev.
- **AC-26(a) Pass:** 7 vị trí UUID được so DOM: drawer band dùng số phiếu (`PN-...`) thay `drawerId()`; dòng receipt/issue/stocktake có `skuCode`; dòng kho trong drawer hiện `KHO-HCM - Kho Hồ Chí Minh`; suggestion issue (step 2) hiện `SP-003 - Sản phẩm theo lô & hạn dùng - LOT-NEAR - SL gợi ý...`, 0 UUID trong text hiển thị; audit actor là tên. ID mang UUID là hợp lệ theo DES §14.1 (chỉ cấm UUID làm text).
- **AC-26(b) Pass:** mọi ô ngày đo được khớp `dd/MM/yyyy HH:mm`; chạy thêm chế độ `lang=en` (`node scripts/qa/inventory-scope-delta-browser.mjs en`) — cùng pattern, 0 ISO thô.
- **AC-26(d) Pass:** 0 emoji/raw key, 0 duplicate id, overflow=0, `[drawer-footer]` chỉ `flex items-center gap-2`, sticky/filter/sort/columns/context-menu giữ nguyên.
- **Dependency:** `unlockApproverName` vẫn null do plugin không có Core user-directory; UI hiện ô trống có nhãn i18n `inventory.col.actor` đúng DES §14.3.1, **không** đánh Fail AC-26(a) chỉ vì ô này. Owner: Core/IAM (PM quyết).


- **Retest 4.6 (full-flow v2):** 10 luồng Dual-Mode 0 UUID thô, 0 raw ISO, 0 emoji/raw key; không phản hồi. Xem TR 4.6 §11.
