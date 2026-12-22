# [TASK-674] Bổ sung ô lô/HSD/serial vào 4 drawer và min/max/safety_stock vào form SKU

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-674 / Sprint 13 — scope 2026-12-16 (ý 6, một phần) |
| Severity / trạng thái | **Medium** / **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | Yêu cầu trực tiếp người dùng 2026-12-16 / `sdlc-developer` |
| AC / dependency | `CONF-S13-002` 2.0 **AC-33** · `DES-UI-S13-001` 0.7 · block TASK-679 |
| Input / baseline | `inventory-list-screen.component.html:273-301,349-379,427-457,502-524`; `inventory-screen-configs.ts:194`; code DTO đã có `lot_no/expiry_date/serial_ids`; schema min/max/safety_stock đã có |

## 1. Vấn đề
Lô/HSD/serial đã chốt Q2/AC-08 và có trong DTO nhưng bốn drawer không có ô nhập; form SKU không thu thập min/max/safety_stock dù schema/event có sẵn.

## 2. Kỳ vọng
- Drawer nhập/xuất/chuyển/kiểm kê có ô nhập/chọn lô, HSD, serial theo chế độ truy xuất của SKU (`NONE`/`LOT_EXPIRY`/`SERIAL`); gợi ý FEFO không đổi contract API.
- Form SKU thu thập min/max/safety_stock, lưu qua repository typed/Entity Registry; không DDL runtime.
- 100% i18n (vi/en), stable ID, mobile hitbox >=40px, 0 emoji; ngày `dd/MM/yyyy HH:mm`.

## 3. Điều kiện Done
Backend test PG/Redis thật nếu đổi mapper; QA retest 4 luồng trong TR 4.8 kèm ảnh; không dùng AC-22 form động làm chỗ chứa tạm.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). Đã đối soát 2026-12-22: Rework 4/5 triển khai master data SKU `safety_stock`/min-max, lô/HSD/serial (`inventory-lot-drawer`, `inventory-serial-input`, picker lô); QA `TR-S13-001` 7.0/8.9/8.11 kiểm luồng master data/lô-HSD/serial Pass.
