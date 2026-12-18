# [BUG-382] Dòng nghiệp vụ bắt nhập tay mã SKU, không có picker/autocomplete danh mục hàng hóa

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-382 / Sprint 13 — scope delta 2026-12-16 |
| Severity / trạng thái | **High** / **Verified/Done** — QA TR 4.5 §10.7: AC-28 Pass (gợi ý mã/tên/UoM/tracking, bàn phím, mã lạ bị chặn, hitbox >=40px) |
| Reporter / owner-agent | Yêu cầu trực tiếp người dùng 2026-12-16 ("danh mục hàng hóa đâu? mỗi lần bắt người dùng nhập tay hết à") / `sdlc-developer` |
| AC / dependency | `CONF-S13-002` **AC-28** · `DES-UI-S13-001` 0.6 · block TASK-669 |

## 1. Vấn đề
Các drawer receipt/issue/transfer/stocktake hiển thị dòng SKU dưới dạng text (`sku_code || sku_id`) hoặc ô số lượng, không có control chọn hàng từ `Danh mục hàng hóa lưu kho` (`/skus`, plugin-owned). Người dùng phải nhập/biết mã tay.

## 2. Kỳ vọng
- Picker/autocomplete trên mỗi dòng nhập/xuất/chuyển/kiểm kê: tìm theo mã **hoặc** tên, hiển thị `mã + tên + đơn vị tính gốc + chế độ truy xuất` (đã dịch i18n), debounce ~250ms, điều khiển bằng bàn phím, mobile hitbox >=40px.
- Chọn SKU từ dữ liệu plugin qua Entity/Repository đã đăng ký Entity Registry (typed), **không** SQL chuỗi, **không** REST liên plugin, **không** fix cứng `size=100` — phải `pageThrough`/limit có ý nghĩa.
- Cấm nhập tay mã tự do (invalid code bị chặn + thông báo i18n); stable id `inventory-<screen>-sku-picker-<lineId>`.

## 3. Điều kiện Done
- Build EXIT 0; test trên PostgreSQL/Redis thật (không H2); QA retest picker trong TR bản mới cả Desktop/Mobile kèm ảnh; guide v1.1 có bước chọn SKU.

## 4. Triển khai Developer (2026-12-16)
- **Baseline:** branch `feat/sprint-13-plugin-inventory`, HEAD thực tế `453e9017` (gói việc ghi `f5bbe582`); không dùng `app-catalog-picker` (gọi CatalogService), không đụng shared.
- **Thay đổi:** component plugin-owned `inventory-sku-picker` (`.ts`/`.html` riêng), input `inputId` (không có input `id`) forward đúng 1 `<input>`; ID `inventory-<prefix>-sku-picker-<lineId>`, list `-list`, option `-option-<skuId>`; tìm `q` theo mã/tên, debounce 250 ms, `ArrowDown/Up/Enter/Escape/Tab`, gợi lý `mã - tên - ĐVT - chế độ truy xuất` đã dịch; gõ mã lạ bị reject (`inventory.error.INV_SKU_NOT_FOUND`), không phát text tự do làm khóa; "tải thêm" `pageThrough` theo `total_pages` (không fix `size=100`); nguồn `InventoryApiService.listSkus()` typed, tenant-scoped, ZERO SQL string/ZERO REST liên plugin; line có sẵn được prefill mã thật (`SP-001`, `SP-003` — browser xác nhận `inputValue`).
- Kiểm chứng: `mvn -f plugins/pom.xml -pl inventory test` 27/0 (PostgreSQL/Redis thật); build EXIT 0; static-check `fetch=0`, `spec.ts=0`, emoji=0; browser self-check 4 drawer: picker hiện trên mọi dòng (receipt 1, issue 1, stocktake 5), 0 `console.error`. Chưa đánh Done/Pass; QA đo debounce/hitbox 40px và thao tác bàn phím trong TR bản mới.

## 5. Kết quả kiểm chứng QA (2026-12-16, TR-S13-001 4.5)

- **Verification status: QA verified — chờ PM; KHÔNG tự Done.** (QA tự chạy backend suite: **26 test / 0 fail / 0 error** — Dev báo 27, số QA đếm được là 26 theo 4 class; ghi đúng thực tế trong TR.)
- **AC-28 Pass:** gõ `SP-0` → option `SP-003 - Sản phẩm theo lô & hạn dùng - CAI - Theo lô & hạn sử dụng`; debounce đo được `356ms` (ngưỡng 250ms + render); ArrowDown đổi highlight (index 1), Enter chọn `SP-004` và đóng listbox, Escape đóng listbox (đồng thời drawer đóng theo Escape chung — QA mở lại drawer cho ca âm tính); mã lạ `ZZ-KHONG-TON-TAI-999` bị reject, input xoá, toast i18n, 0 raw key.
- **Hitbox mobile** picker input `327×40` (>=40px); desktop `128×26` là high-density, N/A theo BUG-377.
- **Static (script `inventory-scope-delta-api.mjs`):** 0 cross-plugin REST/`app-catalog-picker`/`fetch()`/SQL string/`size=100` trong source sau khi bỏ comment; 0 H2 dependency; repo dùng typed `InventoryApiService.listSkus()` + Entity Registry.
- **Ghi chú ID:** option `#id` chứa SKU UUID là hợp lệ theo DES §14.1; chỉ text hiển thị bị cấm UUID. QA không đánh Fail vì điều này.


- **Retest 4.6 (full-flow v2):** picker dùng trong luồng xuất/nhập (FL-03/04), gợi ý mã/tên đúng; hitbox mobile >=40px; 0 REST liên plugin. Xem TR 4.6 §11.
