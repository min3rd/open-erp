# [BUG-379] Nhập/xuất/chuyển/kiểm kê mất ngữ cảnh kho (chỉ thấy UUID/thiếu tên kho)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-379 / Sprint 13 — scope delta 2026-12-16 |
| Severity / trạng thái | **High** / **Verified/Done** — QA `TR-S13-001` 4.5 §10.3: AC-24 Pass (10 ảnh Dual-Mode, đổi kho/F5/Back/Forward, từng dòng code - tên); PM đóng 2026-12-16. Không có chữ ký khách hàng |
| Reporter / owner-agent | Yêu cầu trực tiếp người dùng 2026-12-16 / `sdlc-developer` |
| AC / dependency | `CONF-S13-002` **AC-24** · `DES-UI-S13-001` 0.6 · block TASK-669 (QA retest), TASK-670 (guide) |
| Input / baseline | HEAD `f5bbe582` + working tree rework 4; local app `:4200`/`:8088`, DB `openerp_qa_s13`; TR-S13-001 4.4 (FL-03/04/05/06) |

## 1. Nguồn và vấn đề
Người dùng: "nhập kho, xuất kho biết nhập từ kho nào, không biết đang xử lý dữ liệu cho kho nào?". Ảnh FL-03/04/05/06 trong TR 4.4 cho thấy drawer chỉ có UUID bản ghi ở band (`inventory-<screen>-drawer-band`) và dòng hàng `sku_code || sku_id`; không có mã+tên kho, không phân biệt kho nguồn/đích.

## 2. Kỳ vọng (đo được)
- Header drawer và mỗi dòng hàng của phiếu nhập/xuất/chuyển/kiểm kê hiển thị `<mã kho> - <tên kho>`; **không** hiển thị UUID thay cho tên.
- Phiếu xuất/chuyển: kho nguồn; phiếu nhập: kho đích; kiểm kê: kho đang đếm. Chưa chọn kho thì hiện picker, đổi được, đồng bộ `?warehouse=<code>` và sống sau F5/Back/Forward; mọi dòng lọc theo đúng kho đã chọn.
- Stable ID theo DES-UI 0.6; 0 console.error; Dual-Mode Desktop 1440×1000 + Mobile 390×844.

## 3. Điều kiện Done
- Code theo DES-UI 0.6, build EXIT 0, static/i18n check sạch; QA retest trong **một TR canonical** bản mới với ảnh before/after đúng luồng; guide v1.1 có bước chọn/đổi kho kèm ảnh bôi đỏ.

## 4. Ghi chú
Không tự sửa dữ liệu production; không dùng UUID làm selector; không Modal thay Drawer. Không đóng item khi QA chưa Pass.

## 5. Triển khai Developer (2026-12-16)
- **Baseline ghi nhận:** branch `feat/sprint-13-plugin-inventory`; HEAD thực tế lúc bắt đầu `453e9017` (rework 4 đã được commit; gói việc ghi `f5bbe582` + working tree rework 4 — chênh 1 commit, không tự sửa lịch sử). Cây `plugins/inventory/**` sạch trước khi sửa; DB `openerp_qa_s13`, tenant `42b58388-17a7-4258-8f57-e36d98477c09`; không restart/không reset infra.
- **Backend additive:** `InventoryResponseKey` thêm 4 key (`to_warehouse_name`, `from_warehouse_name`, `bin_code`, `unlock_approver_name`) + hằng số `Json`; `VoucherDto` thêm `toWarehouseName`/`fromWarehouseName`, `StocktakeSessionDto` thêm `warehouseCode`; `InventoryDtoEnricher` điền tenant-scoped qua `warehousesById()`.
- **Frontend:** thanh `inventory-<prefix>-warehouse-context` + picker `inventory-<prefix>-warehouse-picker` trên 4 màn chứng từ; `?warehouse=<code>` đọc/ghi qua `InventoryListStateService`, map code→id cho `warehouse_id` trong `buildQuery()` (DES-API vẫn 0.4); kho không thuộc danh sách được cấp → i18n `inventory.warehouse.forbidden`, không âm thầm hiện hết; dòng `inventory-<prefix>-line-warehouse-<lineId>`; chuyển kho có 2 band from/to riêng (`inventory-transfer-warehouse-context-to`, `-drawer-warehouse-from/-to`) và chặn dispatch khi trùng kho.
- Kiểm chứng: backend `mvn -f plugins/pom.xml -pl inventory test` → 27 test, 0 fail/error; `npm run inventory:ui:build` EXIT 0; static-check parity 358/358. Browser self-check 4 drawer Desktop 1440×1000: 0 UUID trong text nhìn thấy, band/stepper dòng kho hiện diện, transfer `KHO-HCM`/`KHO-HN` khác nhau; ảnh `.tmp/scope-delta-{receipts,issues,transfers,stocktakes}-desktop.png`.
- **Hạn chế/blocked:** backend `:8088` đang chạy bundle/DTO cũ (không restart theo chỉ thị) nên API runtime chưa trả field tên kho mới; QA retest cần backend redeploy/restart để có bằng chứng `code - name` đầy đủ. Chưa đánh Done/Pass; chờ TR canonical bản mới.
- **Gap ID cần PM/Architect chốt:** `app-sharp-select` của shared không sinh `id` cho từng `<option>` (chỉ forward `inputId` tới `<select>`), nên ID `inventory-<prefix>-warehouse-picker-option-<warehouseId>` trong DES §14.7 không thể có mà không sửa `src/frontend/shared/**` (cấm). QA chọn option qua giá trị `value=<warehouse code>` trên `#inventory-<prefix>-warehouse-picker`; PM/Architect cần đối soát doc hoặc cho phép component picker plugin-owned riêng.

## 6. Kết quả kiểm chứng QA (2026-12-16, TR-S13-001 4.5)

- **Verification status: QA verified — chờ PM quyết đóng; KHÔNG tự Done.** Chạy trên backend đã redeploy (PID 13328), API thật trả `to_warehouse_name` / `from_warehouse_name` / `warehouse_code` (trước redeploy: thiếu — `.tmp/s13-scope-delta-api-before.json`).
- **AC-24 Pass (browser + API):** 4 drawer deep-link `?warehouse=KHO-HCM` đều hiện `KHO-HCM - Kho Hồ Chí Minh`, 0 UUID làm tên; đổi picker sang `KHO-HN` cập nhật URL, F5/Back/Forward khôi phục; mọi trang lọc đúng kho (`receipts` 242 dòng / 3 trang, 0 dòng kho khác); `pageThrough` picker có >20 option; chuyển kho drawer band from=`KHO-HCM - Kho Hồ Chí Minh`, to=`KHO-HN - Kho Hà Nội` (khác kho).
- **Ngoại lệ selector (PM decision 2):** native `<select>` không gắn `#id` per-option; QA chọn bằng `value=<mã kho>` trên `#inventory-<prefix>-warehouse-picker`, đã ghi rõ trong TR. Không sửa `src/frontend/shared/**`.
- **Giới hạn trung thực:** dòng bảng danh sách receipt của chứng từ hệ thống `STOCKTAKE_GAIN` có `from_warehouse_code` nhưng không có cột `warehouse_code`, nên ô bảng trống mã kho (API vẫn lọc đúng kho). Drawer line (`inventory-receipt-line-warehouse-<lineId>`) hiển thị đúng `code - name`. Không đánh Fail AC-24 vì §14.2 yêu cầu mã+tên ở band/dòng drawer; ghi rõ để PM cân nhắc cột bảng ở backlog.


- **Retest 4.6 (full-flow v2):** FL-01/03/04/05 (Quản trị kho/Thủ kho) chạy lại trên UI mới, 12/12 bước Pass; band kho `KHO-HCM - Kho Hồ Chí Minh` vẫn đúng, 0 UUID; không phản hồi. Xem TR 4.6 §11.
