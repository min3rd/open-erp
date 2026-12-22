# [TASK-661] Inventory Web — Màn Hình Nghiệp Vụ, Drawer, Enum & i18n

- **Mã Công Việc**: TASK-661
- **Phân Loại**: Technical Task
- **Mức Độ Ưu Tiên**: [x] Critical / [ ] High / [ ] Medium / [ ] Low
- **Người Phụ Trách (Assignee)**: sdlc-developer
- **Reviewer**: PM (Self-reviewed) · QA kiểm chứng Dual-Mode sau bàn giao
- **Thuộc Sprint**: Sprint 13 — Plugin Inventory
- **Trạng Thái**: [ ] To Do / [ ] In Progress / [ ] In Review / [ ] Testing / [x] **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file)
- **AC phủ**: AC-03, AC-04, AC-05, AC-08, AC-10, AC-11, AC-14 (một phần), AC-15 (một phần), AC-19, AC-21 (Drawer UI)
- **Baseline**: branch `feat/sprint-13-plugin-inventory` @ `770641682f81822c5be150496b80cb8ee7dc7d93`
- **Input**: DES-UI-S13-001 0.1 §2/§3/§4.2/§4.3/§6/§7 · DES-API-S13-001 0.1 §2/§3/§5/§6 · TRACE-S13-001 §2

---

## 1. Màn Hình Đã Dựng (route con `/apps/inventory/...`)

| Route | Màn hình | Trạng thái | Query state chính |
| :--- | :--- | :--- | :--- |
| `/warehouses` | Kho + form tạo kho (Drawer) | Xong UI | `q`, `status`, `page`, `size`, `sort`, `drawer=create|warehouse`, `id` |
| `/skus` | SKU + form tạo SKU (Drawer) | Xong UI | `q`, `tracking_mode`, `drawer=create|sku`, `id` |
| `/stock` | Tồn 5 chỉ số + 3 tab view + context menu + Drawer Audit | Xong UI | `warehouse_id`, `view=by-sku\|by-lot\|by-serial`, `below_min`, `near_expiry`, `sort`, `drawer=audit`, `auditTab` |
| `/receipts` | Nhập kho Split-View: dòng thực nhận, Backorder | Xong UI (gọi API `receive`) | `status`, `voucher_type`, `warehouse_id`, `drawer=receipt`, `id` |
| `/issues` | Xuất kho: picking FEFO/FIFO/Serial, lệnh giữ hàng | Xong UI picking + `pick`; reservation list API có sẵn, chưa gắn bảng riêng | `status`, `voucher_type`, `drawer=issue`, `id` |
| `/transfers` | Chuyển kho 1/2 bước + nút Dispatch/Receive | Xong UI + context; **Dispatch/Receive trả toast "chức năng bản tiếp theo"** (chưa gọi mutation) | `direction`, `status`, `drawer=transfer`, `id` |
| `/stocktakes` | Kiểm kê + Blind Count toggle + đếm/review/approve | Xong UI + gọi API start/counts/review/approve | `stocktakeId` (dùng `id`), `blind=true`, `drawer=stocktake` |
| `/stock-card` | Thẻ kho / lịch sử biến động | Xong UI | `from`, `to`, `sku_id`, `warehouse_id`, `page`, `size` |
| `/reports` | XNT/Aging + nút Export | Xong UI list; export binary To Do | `report=xnt\|aging`, `from`, `to`, `warehouse_id`, `format` |
| `/period-locks` | Khóa kỳ + mở khóa | Xong UI + gọi API close/unlock | `drawer=period`, `id` |
| Drawer chồng `Audit & Lineage` | 3 tab approval/diff/lineage, timeline, pageThrough | Xong UI | `drawer=audit`, `auditTab=approval\|diff\|lineage`, `entityType`, `entityId` |

Ưu tiên gói việc `(2)+(1)+(3)+(4)` đã hoàn thành; `(5)(6)(7)` được dựng ở mức UI đọc/gọi API tương ứng như bảng trên.

## 2. File Đã Đổi / Tạo (đường dẫn tuyệt đối)

- `D:\Projects\open-erp\plugins\inventory\web\src\app\screens\inventory-list-screen.component.ts` / `.html`
- `D:\Projects\open-erp\plugins\inventory\web\src\app\components\inventory-audit-drawer.component.ts` / `.html`
- `D:\Projects\open-erp\plugins\inventory\web\src\app\core\inventory-api.service.ts` (DTO `record`-like interface, 24 endpoint theo DES-API §2, `buildQuery`, `ApiService`; không `fetch()`)
- `D:\Projects\open-erp\plugins\inventory\web\src\app\core\inventory.enum.ts` (13 enum 1-1 DES-API §5)
- `D:\Projects\open-erp\plugins\inventory\web\src\i18n\vi.json` / `en.json` (317 key, parity 100%)
- `D:\Projects\open-erp\plugins\inventory\web\src\plugin-main.ts` (đăng ký từ điển vào `I18nService`)

## 3. i18n & Enum

- 317 key `vi`/`en`, **0 emoji Unicode**, 0 hardcode text tĩnh trong template: mọi nhãn/placeholder/`aria-label`/tooltip/badge enum/params đều qua `TranslatePipe` hoặc `I18nService.t`.
- Enum TypeScript: `InventoryWarehouseType`, `InventoryBinMode`, `InventoryTrackingMode`, `InventoryLotQcStatus`, `InventorySerialStatus`, `InventoryVoucherType`, `InventoryVoucherStatus`, `InventoryMovementType`, `InventoryReservationStatus`, `InventoryStocktakeStatus`, `InventoryCostStatus`, `InventoryDiscrepancyResolution`, `InventoryAuditEvent` — khớp 1-1 DES-API §5.
- Mã lỗi: mọi `code` UPPER_SNAKE_CASE từ response được tra `inventory.error.<CODE>` + `params`; 58 mã §6 và 5 alias §2.1/§2.4 đều có key.
- Drawer footer: `<div drawer-footer class="flex items-center gap-2">` — không `bg-*`/`border-t`/`p-*` (đúng Drawer Footer Invariant).

## 4. Cách Kiểm Chứng Đã Chạy

| Lệnh | Kết quả |
| :--- | :--- |
| `npm run inventory:ui:build` | **PASS** — bundle complete 15.35s; initial 863.91 kB < 1.5 MB budget; output `plugins/inventory/src/main/resources/META-INF/resources` |
| `find plugins/inventory/web -name '*.spec.ts'` | rỗng |
| `grep -rn "fetch(" / "template:" / "console.error" plugins/inventory/web/src` | 0 / 0 / 0 |
| Quét emoji Unicode | 0 |
| Kiểm tra `templateUrl` | 4/4 component `.ts` trỏ file `.html` riêng |
| Parity `vi.json`/`en.json` plugin | 317/317 key, 0 thiếu 2 chiều |
| So sánh enum TS ↔ Java backend đang có trên working tree | 13/13 enum 1-1 (đối chiếu file `plugins/inventory/src/main/java/.../api/Inventory*Type.java`… do agent Backend tạo) |
| `npm run i18n:check` | exit 0; `vi/en` 100%, các locale khác có 6 key thiếu có từ trước (không thuộc scope) |

## 5. Phần Chưa Làm (To Do — ghi rõ, không giả lập xong)

- **P1 AC-22 Form Studio** (`?entity=...&formVersion=...`) — KHÔNG code theo gói việc.
- **P1 AC-23 document-template drawer** (`?drawer=doc-output`, `op-doctpl-output-drawer`, in tem/Batch Print/Email NCC) — KHÔNG code; query param `doc-output` được giữ nguyên, không bị component xóa.
- **P1 AC-16 notifications** end-to-end — KHÔNG code UI riêng (inventory chỉ phát event).
- **Mobile Ionic 390x844** (`inventory-m-scan-screen`, `inventory-m-receiving-*`, `inventory-m-picking-*`, `inventory-m-count-*`, `inventory-m-action-sheet`) — ngoài gói Web; chưa có.
- Transfer Dispatch/Receive, Export file nhị phân, cột Giá vốn cho vai trò có quyền — xem chi tiết TASK-660 §5.
- Reservation UI: API đã có `listReservations`/`releaseReservation` nhưng chưa dựng bảng `inventory-reservation-list-table` riêng (đang xem chung trong màn Xuất kho). Cần gói bổ sung nếu QA yêu cầu assert ID `inventory-reservation-row-<id>`.

## 6. Rủi Ro / Blocker

- Backend đang được agent khác tạo song song (`plugins/inventory/pom.xml`, `plugin.json`, `migrations/**`, `src/**`). UI gọi endpoint theo DES-API §2; **chưa có integration test chạy thật** với backend — rủi ro mismatch path/field khi tích hợp. PM cần scheduling verify contract sau khi backend build.
- `plugins/pom.xml` có thay đổi của agent Backend trong working tree; developer KHÔNG đụng file này.
- Build artifacts Angular nằm trong `plugins/inventory/src/main/resources/META-INF/resources` (đúng outputPath giao) — trùng thư mục source backend, cần phối hợp đóng gói.
- Enum đặt plugin-local do write scope; nếu QA/Architect require `@shared/enums/inventory.enum.ts`, PM phải mở rộng scope trước khi di chuyển.

## 7. Việc Tiếp Theo Cho QA (qua PM)

1. End-to-end: Kho → tạo kho (Drawer, `[id=inventory-warehouse-drawer-input-code]`) → Lưu → toast/row; Tồn → lọc kho → đổi tab → context menu "Xem thẻ kho"/"Tạo phiếu xuất" → URL đổi; Nhập → mở phiếu → sửa thực nhận → Ghi nhận → toast.
2. Blind count: bật `?blind=true`, assert payload UI **không** hiển thị `system_qty`/`variance`.
3. Audit Drawer: mở `?drawer=audit&auditTab=diff`, assert timeline IDs `inventory-audit-timeline-<eventId>`.
4. Dual-Mode theo CONF §4; ảnh nhúng **TR-S13-001** (một file canonical).
5. Không tự đánh Done/Pass; giữ `In Review` tới gate QA/PM.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). Lịch sử v1.0: `TR-S13-001` 2.1/3.1 + `REV-S13-001` 1.0 CLOSED 2026-12-15 (Owner-directed; P0 31 Pass/0 Fail, backend 21 test PG/Redis thật); AC/UI sau đó được tái chuẩn hóa bởi Rework 4/5 (`FEAT-85/86/87`, TR 7.0/8.9/8.11). File từng ghi In Review/Testing — đã đối soát theo nguồn TR/REV.
