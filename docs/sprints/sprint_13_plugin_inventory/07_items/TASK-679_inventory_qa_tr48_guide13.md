# [TASK-679] QA retest AC-29..33 trong TR canonical 4.8 + guide 1.3/TEMPLATE 1.3

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-679 / Sprint 13 — scope 2026-12-16 |
| Severity / trạng thái | **High** / **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | PM / `sdlc-qa` (TR) + `sdlc-pm` (guide/template) |
| AC / dependency | `CONF-S13-002` 2.0 AC-29..33 · `DES-UI-S13-001` 0.7 · TR-S13-001 4.7 |
| Input / baseline | HEAD `453e9017` + working tree; DB `openerp_qa_s13`; web :4200/backend :8088 đang chạy |

## 1. Nhiệm vụ
QA chạy lại các luồng bị ảnh hưởng (footer, action row/context menu, submenu 10 màn, 4 drawer lô/HSD/serial, form SKU min/max, picker/unlock) Dual-Mode 1440×1000 + 390×844; 0 console.error, overflow=0, i18n parity, stable ID không trùng; **một TR canonical** `01_TR-S13-001` tăng 4.7 → 4.8, giữ lịch sử, ảnh nhúng TR, before/after cùng viewport; KHÔNG TR thứ hai.

PM sau đó cập nhật `UG-S13-INV-001` → **1.3** (thay ảnh bằng evidence mới, giữ lịch sử 1.0→1.2) và `TEMPLATE.md` → **1.3** nếu cần rule submenu/aria-label/footer. `check-docs.mjs` 0 lỗi.

## 2. Điều kiện Done
TR 4.8 có verdict thật từng AC; guide/template version mới; 0 item Critical/High do đợt này mở; không sign-off/đóng Sprint khi `TASK-666` High còn Blocked hoặc khách hàng chưa duyệt CONF-S13-003.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). Phạm vi thay thế: TR canonical đã tiếp tục 7.0 → 8.11 qua các gate `REV-S13-005..011`; user guide **3.5** + `TEMPLATE.md` 1.3; các AC 29..33 cũ được thay bởi AC-S13-004/005/006 đã QA Pass.
