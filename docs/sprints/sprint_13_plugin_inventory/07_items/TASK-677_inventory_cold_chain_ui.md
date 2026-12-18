# [TASK-677] UI thuộc tính nhiệt/shelf-life và số ngày còn lại trên 4 luồng

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-677 / Sprint 13 — scope mới, task con FEAT-76 |
| Severity / trạng thái | **Medium** / Blocked — chờ TASK-676 + approval CONF-S13-003 |
| Reporter / owner-agent | `sdlc-developer` |
| AC / dependency | `CONF-S13-003` AC-003-01/02 · `DES-UI` bản mới (sau 0.7) · TASK-674 (ô lô/HSD/serial) |
| Input / baseline | `inventory-list-screen.component.html` 4 drawer; `inventory-screen-configs.ts`; `i18n/{vi,en}.json` chưa có "best-before" |

## 1. Nhiệm vụ
Form kho/SKU thu thập storage class + khoảng nhiệt; dòng hàng hiển thị HSD derive từ `mfg_date`, best-before vs expiry cứng, số ngày còn lại theo ngưỡng đã cấu hình; icon/tooltip thay vì banner dài; 100% i18n, high-density, stable ID, mobile hitbox >=40px.

## 2. Ràng buộc
Không code trước gate; 0 emoji; không Modal; không thay AC-22 form động; ảnh before/after cùng viewport.

## 3. Điều kiện Done
QA Dual-Mode retest trong TR canonical; 0 console.error/overflow; i18n parity.
