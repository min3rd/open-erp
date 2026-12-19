# [BUG-740] Phím Escape không hủy confirm block inline (confirm lưu policy vẫn mở sau Esc)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-740 / Bug / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **Medium** / **Verified — Done** — QA retest FIX1 trên baseline 6.0 Pass có bằng chứng (TR-S13-001 6.0 §13); QA không tự ký thay PM/khách hàng; customer acceptance Pending. |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 5.0 §12) / sdlc-developer (web/UI `TASK-769`, confirm blocks thiếu handler Escape; drawer/nav đã có Esc) — đề xuất, PM điều phối |
| AC / flow / mức | AC-S13-004-18, AC-S13-004-20 · R4-F13 — Keyboard/a11y (ADM-12 s5) · **Medium** |
| Cập nhật / input version | 2026-12-18 / TR-S13-001 5.0 §12 · TP-S13-001 4.0 · CONF-S13-004 0.1 · evidence rework4-2026-12-18/ |
| Input / baseline | Baseline 5.0: branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 chưa commit (không commit/push); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (không migration mới); QA không reset DB/Redis, không restart container. Bằng chứng: `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework4-2026-12-18/` (220 ảnh + results/log) và `TR-S13-001` 5.0 §12. |
| depends / blocks / parent | depends: `TASK-769` · blocks: điều kiện con AC-18 (xác nhận drawer/route + phím Esc) + AC-20 (bàn phím) · parent: [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md), [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Vấn đề

Trên màn Chính sách kho (`/policy`), sửa `near_expiry_days` rồi bấm Save mở confirm block inline; bấm Escape **không** hủy confirm (vẫn mở). Hành vi đúng yêu cầu: Esc phải hủy confirm trước tiên (không phải Modal), giữ trang và giá trị chưa lưu; reload mới hủy thay đổi.

## 2. Kỳ vọng (Expected)

Esc đóng/hủy confirm block inline trước (không gọi PUT), giữ form/giá trị chưa lưu; các drawer/nav khác vẫn Esc như cũ; focus không mất.

## 3. Thực tế (Actual)

ADM-12 s5 Fail: `confirmBefore=true; confirmAfterEsc=true; valueKept=8; reloadDiscarded=true`. Không có document keydown handler cho confirm blocks (drawer/nav đã có).

## 4. Bước tái hiện

1. V2 mở `/settings/apps/inventory/policy` (desktop) → đổi `near_expiry_days` từ 7 thành 8 → bấm Save → confirm block mở.
2. Bấm Escape → confirm vẫn còn mở (không bị hủy).
3. Reload trang → thay đổi chưa lưu bị hủy (đúng); nhưng Esc phải làm việc này ngay.

## 5. Bằng chứng (evidence)

Nguồn kết quả: [`admin/qa-admin-results.json`](../08_testing/evidence/rework4-2026-12-18/admin/qa-admin-results.json); (ADM-12 s5 fail; bugCandidates BUG-CAND-ADM12-ESC-CONFIRM) · TR canonical: [TR-S13-001 5.0 §12](../08_testing/01_TR-S13-001_inventory_acceptance.md).

- [`responsive-07-policy-esc-confirm.png`](../08_testing/evidence/rework4-2026-12-18/admin/desktop/responsive-07-policy-esc-confirm.png) — ADM-12/desktop/1440×1000 — confirm lưu policy vẫn mở sau khi bấm Esc (Fail s5)

![BUG-740 — ADM-12/desktop/1440×1000 — confirm lưu policy vẫn mở sau khi bấm Esc (Fail s5)](../08_testing/evidence/rework4-2026-12-18/admin/desktop/responsive-07-policy-esc-confirm.png)

Hình — ADM-12/desktop/1440×1000 — confirm lưu policy vẫn mở sau khi bấm Esc (Fail s5).

## 6. Đề xuất xử lý & tiêu chí retest

- **Owner đề xuất:** sdlc-developer (web/UI `TASK-769`, confirm blocks thiếu handler Escape; drawer/nav đã có Esc); PM điều phối qua work order fix/retest (không tự đổi item khác).
- **Hướng xử lý đề xuất:** Bổ sung handler Escape trên confirm block inline (ưu tiên đóng confirm trước drawer/nav), dọn state confirm, không gọi API; giữ focus hợp lý.
- **Retest (QA, cùng TR canonical):** Chạy lại ADM-12 s5 desktop+mobile: `confirmAfterEsc=false`, trang còn, giá trị chưa lưu giữ, không có PUT; cập nhật cùng TR-S13-001.
- **Không chấp nhận:** sửa ngoài write scope, đổi AC/scope, hoặc ghi Pass khi chưa có evidence/ảnh mới.

## 7. Triển khai Developer (2026-12-18 — `TASK-769`, fix round 1 FIX1, chờ QA retest)

- **Nguyên nhân gốc:** các confirm block inline (policy save, reverse, stocktake review/approve, warehouse status/default-bin, sku status, period close/unlock, create discard) lưu state/URL nhưng không có handler Escape; shared Drawer chỉ nghe Escape bubble để đóng drawer → Esc không hủy confirm (hoặc đóng nhầm drawer).
- **Cách sửa (tận gốc):** tạo helper `bindConfirmEscape(isOpen, cancel, destroyRef)` gắn `document` `keydown` capture phase: nếu confirm đang mở thì `preventDefault`/`stopPropagation`/`stopImmediatePropagation` + gọi cancel (không gọi API), ngược lại để event bubble cho drawer/nav Esc bình thường; gắn cho policy screen, reverse drawer, stocktake drawer, warehouse drawer, period drawer, sku drawer, create drawer; `focusInventoryElement(id)` retry tìm element (fix focus nút confirm hiện lại sau khi confirm đóng) và trả focus; cancel giữ nguyên form/unsaved values.
- **File sửa:** `plugins/inventory/web/src/app/core/inventory-confirm-escape.ts` (mới), `app/screens/inventory-policy-screen.component.ts`, `app/components/inventory-reverse-drawer.component.ts`, `inventory-stocktake-drawer.component.ts`, `inventory-warehouse-drawer.component.ts`, `inventory-period-drawer.component.ts`, `inventory-sku-drawer.component.ts`, `inventory-create-drawer.component.ts`.
- **Kiểm chứng thật:** Desktop + Mobile — **28/28 check PASS**: policy sửa `near_expiry_days` → Save mở confirm → Esc đóng confirm, trang còn, giá trị chưa lưu giữ, URL bỏ `confirm`, không PUT, focus về `#inventory-policy-btn-save`; reload trả giá trị gốc; drawer Esc vẫn đóng drawer; reverse drawer confirm Esc → confirm mất, drawer còn, không POST `/vouchers/.../reverse`, focus về `#inventory-reverse-btn-confirm`; Esc lần 2 đóng drawer; 0 `console.error`/pageerror. Bằng chứng: log/json + ảnh `BUG-740-*`.
- **Giới hạn:** chưa QA retest; không tự Done/Verified; các confirm block cùng helper được bind (chỉ policy + reverse + drawer được kiểm browser trực tiếp).


## 8. QA retest FIX1 (2026-12-18 — `TASK-770`, TR-S13-001 6.0 §13)

- **Baseline:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 chưa commit; 4 container healthy (không reset/restart DB/Redis/volume/container); tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration, không đổi); Desktop `1440×1000` + Mobile emulation `390×844` (selector `#id`, full-viewport); thời điểm 2026-12-18.
- **Flow retest:** `BUG-740` — **Pass** (4/4 bước Pass; nguồn `retest1/qa-bugs-results.json`).
- **Kết luận QA:** **Verified — Done** trên phạm vi defect này (Medium) — hành vi đúng expected có bằng chứng ảnh/API mới; **không** thay chữ ký PM/khách hàng; PM gate `TASK-771`/`REV-S13-005` và customer acceptance vẫn Pending.

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 /policy: change near_expiry_days -> Save opens confirm -> press Escape -> observe -> reload | Confirm block opens; Esc cancels confirm (not page), page stays, unsaved value kept, URL confirm param removed, no PUT /config; reload returns original value; 0 app console.error; 0 overflow | confirmBefore=true; confirmAfterEsc=false; valueKept=8; putRequests=0->0; urlAfterEsc=/settings/apps/inventory/policy; reloadVal=7 (orig 7); appConsoleErrors=0; pageErrors=0; overflowMax=0 | **Pass** |
| s2 | desktop/UI | Open warehouse create drawer (?drawer=create) -> press Escape (no inline confirm open) | Esc closes drawer and removes drawer param (normal drawer behavior preserved) | openBefore=true; closed=true; urlAfter=/settings/apps/inventory/warehouses | **Pass** |
| s3 | desktop/UI | V3 opens POSTED receipt reverse drawer -> reason -> confirm -> Esc (cancel confirm) -> Esc again (close drawer) | First Esc cancels confirm only (confirm gone, drawer stays, no POST /reverse); second Esc closes drawer | revBtn=true; confirmOpen=true; confirmAfterEsc=false; drawerStillOpen=true; reverseRequests=0->0; drawerClosedAfterSecondEsc=true | **Pass** |
| s4 | mobile/UI | V2 mobile /policy: change near_expiry_days -> Save -> Esc cancels confirm, value kept, no PUT | confirmBefore true; confirmAfterEsc false; value kept; no PUT; 0 overflow; touch plugin-owned >=40; 0 app console.error | confirmBefore=true; confirmAfterEsc=false; valueKept=8; putRequests=0->0; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |

![BUG-740 — QA retest FIX1 Desktop 1440×1000 — bug-740-01-policy-confirm-open.png](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/bug-740-01-policy-confirm-open.png)

Hình — BUG-740 QA retest FIX1: `retest1/desktop/bug-740-01-policy-confirm-open.png` (Desktop 1440×1000).

![BUG-740 — QA retest FIX1 Desktop 1440×1000 — bug-740-01-policy-mobile-confirm-cancelled-by-esc.png](../08_testing/evidence/rework4-2026-12-18/retest1/mobile/bug-740-01-policy-mobile-confirm-cancelled-by-esc.png)

Hình — BUG-740 QA retest FIX1: `retest1/mobile/bug-740-01-policy-mobile-confirm-cancelled-by-esc.png` (Desktop 1440×1000).


## 9. Lịch sử / retest

| Version | Ngày | Người | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-qa` | **Open** | Phát hiện trong QA Rework 4, ghi tại TR-S13-001 5.0 §12; chưa retest |
| 0.2 | 2026-12-18 | `sdlc-developer` | **Fixed — chờ QA retest** | `TASK-769` fix round 1 FIX1: 28/28 check PASS browser Desktop+Mobile; build EXIT 0; static sạch; chờ QA `TASK-770` retest |
| 0.3 | 2026-12-18 | `sdlc-qa` | **Verified — Done** | QA retest FIX1 (`TASK-770`, TR-S13-001 6.0 §13): flow `BUG-740` Pass (4/4 bước); Medium có bằng chứng mới `retest1/`; QA không tự ký PM/khách hàng |
