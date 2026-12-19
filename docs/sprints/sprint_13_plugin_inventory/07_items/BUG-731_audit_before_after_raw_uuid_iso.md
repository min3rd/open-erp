# [BUG-731] Audit detail + tab "Thay đổi trước/sau" (diff): before/after lộ raw UUID và raw ISO timestamp

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-731 / Bug / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **High** / **Verified — Done** — QA retest FIX1 trên baseline 6.0 Pass có bằng chứng (TR-S13-001 6.0 §13); QA không tự ký thay PM/khách hàng; customer acceptance Pending. |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 5.0 §12) / sdlc-developer (web/UI `TASK-769`, component audit JSON/detail) — đề xuất, PM điều phối |
| AC / flow / mức | AC-S13-004-17, AC-S13-004-18, AC-S13-004-22 (phần audit detail, P1) · R4-F13 — Audit & truy vết (ADM-9, OPS-1) · **High** |
| Cập nhật / input version | 2026-12-18 / TR-S13-001 5.0 §12 · TP-S13-001 4.0 · CONF-S13-004 0.1 · evidence rework4-2026-12-18/ |
| Input / baseline | Baseline 5.0: branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 chưa commit (không commit/push); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (không migration mới); QA không reset DB/Redis, không restart container. Bằng chứng: `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework4-2026-12-18/` (220 ảnh + results/log) và `TR-S13-001` 5.0 §12. |
| depends / blocks / parent | depends: `TASK-769`; đối chiếu `DES-UI-S13-002` §8/§10 (mask UUID/ISO) · blocks: nghiệm thu P0 AC-17/AC-18 (hiển thị 0 UUID/ISO thô); phần audit detail của AC-22 (P1) không tính Pass P0 · parent: [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md), [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Vấn đề

Audit detail drawer (`?drawer=detail&id=83`) và tab diff "Thay đổi trước/sau" trong audit drawer của phiếu hiển thị nguyên `before_value`/`after_value` dạng JSON: raw UUID (`a4d00000-0000-4000-8000-000000000001`, `a4d00000-0000-4000-8000-000000000004`, `5adefac1-616e-446a-a1c1-b241165a9f0a`) và raw ISO-8601 (`2026-12-18T12:34:29.483700790Z`, `2026-12-18T11:23:27.717798Z`). Trong khi đó khối JSON/lineage khác đã mask UUID bằng `inventory.audit.id_hidden`. Vi phạm bất biến hiển thị 0 UUID thô / 0 ISO raw (ngày `dd/MM/yyyy HH:mm`).

## 2. Kỳ vọng (Expected)

Mọi text hiển thị (audit detail, diff tab, mobile) không chứa raw UUID/ISO; UUID được mask theo `inventory.audit.id_hidden`, thời gian định dạng `dd/MM/yyyy HH:mm`; giữ F5/URL drawer `drawer=detail&id=83`, nội dung before/after vẫn đọc được và đúng dữ liệu.

## 3. Thực tế (Actual)

ADM-9 s4 (desktop): `detailOpen=true`, `url=…/audit?drawer=detail&id=83`, `hasRawUuid=true`, `uuidLeaks=["a4d00000-0000-4000-8000-000000000001"]`, `isoLeaks=["2026-12-18T12:34:29.483700790Z"]`, `maskedMarkers=true`, `f5Open=true`, `f5Content=true` → bước Fail. Metrics ADM-9 desktop + mobile: `uuids=1`, `isoDates=1`. OPS-1 s10 / audit diff (V3): tab diff innerText lộ `posted_by`, `warehouse_id`, `posting_at` raw JSON; metrics OPS-1 desktop + mobile: `uuids=["a4d00000-…-0004","5adefac1-…-f0a"]`, `isoDates=["2026-12-18T11:23:27.717798Z"]`. Gộp 2 ứng viên trùng gốc `BUG-CAND-ADM9-AUDIT-DETAIL` (High) + `BUG-CAND-OPS1-AUDIT-DIFF-RAW` (Medium) thành một defect.

## 4. Bước tái hiện

1. Đăng nhập V2 (`QA4_V2_WAREHOUSE_ADMIN`) → `/settings/apps/inventory/audit` (hoặc V3 mở phiếu POSTED R1 → `#inventory-receipt-btn-audit`).
2. Mở row/detail drawer audit `?drawer=detail&id=83` (ADM-9 s4) → quan sát khối "GIÁ TRỊ TRƯỚC/SAU"; hoặc mở audit drawer 3 tab của phiếu và chọn tab "Thay đổi trước/sau" (`#inventory-audit-tab-diff`).
3. Đọc innerText: thấy raw UUID và raw ISO; bấm F5 URL `drawer=detail&id=83` vẫn giữ drawer và vẫn lộ raw.
4. Đối chiếu khối JSON/lineage đã mask UUID (`inventory.audit.id_hidden`) — không nhất quán.

## 5. Bằng chứng (evidence)

Nguồn kết quả: [`admin/qa-admin-results.json`](../08_testing/evidence/rework4-2026-12-18/admin/qa-admin-results.json); (ADM-9 s4), ops/qa-ops-results.json (OPS-1 s10 + metrics OPS-1) · TR canonical: [TR-S13-001 5.0 §12](../08_testing/01_TR-S13-001_inventory_acceptance.md).

- [`audit-03-detail-drawer.png`](../08_testing/evidence/rework4-2026-12-18/admin/desktop/audit-03-detail-drawer.png) — ADM-9/desktop/1440×1000 — audit detail drawer lộ raw UUID/ISO (Fail bước s4)
- [`audit-04-detail-drawer-f5.png`](../08_testing/evidence/rework4-2026-12-18/admin/desktop/audit-04-detail-drawer-f5.png) — ADM-9/desktop/1440×1000 — F5 giữ drawer `drawer=detail&id=83`, raw UUID/ISO vẫn hiện
- [`ops-1-audit-desktop-v3-tab-diff.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-audit-desktop-v3-tab-diff.png) — OPS-1/desktop/1440×1000 — tab diff "Thay đổi trước/sau" của phiếu R1 (V3)
- [`ops-1-audit-mobile-mobile-diff.png`](../08_testing/evidence/rework4-2026-12-18/ops/mobile/ops-1-audit-mobile-mobile-diff.png) — OPS-1/mobile/390×844 — cùng defect trên audit diff mobile

![BUG-731 — ADM-9/desktop/1440×1000 — audit detail drawer lộ raw UUID/ISO (Fail bước s4)](../08_testing/evidence/rework4-2026-12-18/admin/desktop/audit-03-detail-drawer.png)

Hình — ADM-9/desktop/1440×1000 — audit detail drawer lộ raw UUID/ISO (Fail bước s4).

![BUG-731 — ADM-9/desktop/1440×1000 — F5 giữ drawer `drawer=detail&id=83`, raw UUID/ISO vẫn hiện](../08_testing/evidence/rework4-2026-12-18/admin/desktop/audit-04-detail-drawer-f5.png)

Hình — ADM-9/desktop/1440×1000 — F5 giữ drawer `drawer=detail&id=83`, raw UUID/ISO vẫn hiện.

![BUG-731 — OPS-1/desktop/1440×1000 — tab diff "Thay đổi trước/sau" của phiếu R1 (V3)](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-1-audit-desktop-v3-tab-diff.png)

Hình — OPS-1/desktop/1440×1000 — tab diff "Thay đổi trước/sau" của phiếu R1 (V3).

![BUG-731 — OPS-1/mobile/390×844 — cùng defect trên audit diff mobile](../08_testing/evidence/rework4-2026-12-18/ops/mobile/ops-1-audit-mobile-mobile-diff.png)

Hình — OPS-1/mobile/390×844 — cùng defect trên audit diff mobile.

## 6. Đề xuất xử lý & tiêu chí retest

- **Owner đề xuất:** sdlc-developer (web/UI `TASK-769`, component audit JSON/detail); PM điều phối qua work order fix/retest (không tự đổi item khác).
- **Hướng xử lý đề xuất:** Rà `inventory-audit-json`/detail renderer: áp cùng mask UUID (`inventory.audit.id_hidden`) và format ngày `dd/MM/yyyy HH:mm` cho `before_value`/`after_value` trong cả detail drawer và diff tab (không thay đổi dữ liệu API gốc).
- **Retest (QA, cùng TR canonical):** Chạy lại ADM-9 s4 + OPS-1 audit diff trên Desktop `1440×1000` và Mobile `390×844`: `hasRawUuid=false`, `isoLeaks=[]`, text before/after vẫn đủ, F5 giữ drawer; cập nhật cùng TR-S13-001 (tăng version, giữ lần Fail 5.0).
- **Không chấp nhận:** sửa ngoài write scope, đổi AC/scope, hoặc ghi Pass khi chưa có evidence/ảnh mới.

## 7. Triển khai Developer (2026-12-18 — `TASK-769`, fix round 1 FIX1, chờ QA retest)

- **Nguyên nhân gốc:** audit detail render thẳng `detail.before_value`/`after_value`; tab diff của `app-inventory-audit-drawer` render thẳng `event.before_value`/`after_value` (JSON string) nên raw UUID và raw ISO lọt ra text; formatter cũ chỉ chạy cho `before_data`/`after_data` nên không che phần text.
- **Cách sửa (tận gốc):** tạo util dùng chung `inventory-audit-format.util.ts` (`formatAuditValue`/`formatAuditScalar`/`formatAuditText`): mask mọi UUID bằng key `inventory.audit.id_hidden`, đổi ISO instant → `dd/MM/yyyy HH:mm` (`formatDate`), date-only → `dd/MM/yyyy`, JSON string/object → chuỗi `{ key: value; ... }` đệ quy, boolean → `COMMON_YES/NO`, enum → key `enum.inventory.*` nếu tồn tại (fallback giữ text); áp dụng cho detail `before_value`/`after_value`, tab diff (`beforeText`/`afterText`/`diffField`) và `inventory-audit-json` (nested). Không đổi API/DTO/route/ID; giữ F5 `?drawer=detail&id=83` và `auditTab=diff`.
- **File sửa:** `plugins/inventory/web/src/app/core/inventory-audit-format.util.ts` (mới), `app/components/inventory-audit-json.component.ts`, `app/components/inventory-audit-drawer.component.ts` + `.html`, `app/screens/inventory-audit-screen.component.ts` + `.html`.
- **Kiểm chứng thật:** Desktop `1440×1000` + Mobile `390×844` — **18/18 check PASS**: detail `?drawer=detail&id=83` mask UUID (`Mã kỹ thuật đã được ẩn`), format `dd/MM/yyyy HH:mm`, 0 raw UUID/ISO; F5 giữ drawer + nội dung; stacked audit drawer phiếu R1 (tab approval + diff `#inventory-audit-tab-diff`) sạch raw UUID/ISO và F5 giữ `auditTab=diff`; 0 `console.error`/pageerror. Bằng chứng: `.tmp/s13-rework4-fix1-web-verify.log`/`.json`, ảnh `.tmp/s13-rework4-fix1-web-shots/BUG-731-*`.
- **Giới hạn:** chưa QA retest; không sửa API; không tự Done/Verified.


## 8. QA retest FIX1 (2026-12-18 — `TASK-770`, TR-S13-001 6.0 §13)

- **Baseline:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 chưa commit; 4 container healthy (không reset/restart DB/Redis/volume/container); tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration, không đổi); Desktop `1440×1000` + Mobile emulation `390×844` (selector `#id`, full-viewport); thời điểm 2026-12-18.
- **Flow retest:** `BUG-731` — **Pass** (5/5 bước Pass; nguồn `retest1/qa-bugs-results.json`).
- **Kết luận QA:** **Verified — Done** trên phạm vi defect này (High) — hành vi đúng expected có bằng chứng ảnh/API mới; **không** thay chữ ký PM/khách hàng; PM gate `TASK-771`/`REV-S13-005` và customer acceptance vẫn Pending.

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s1 | desktop/UI | V2 opens /audit?drawer=detail&id=251; inspect before/after; F5 reload; open from row click | Detail drawer renders before/after without raw UUID/ISO (mask inventory.audit.id_hidden, dates dd/MM/yyyy HH:mm), F5 keeps drawer + content; row click opens same drawer URL | event={"id":251,"entity_type":"VOUCHER","action":"POST","hasRawBefore":false,"hasRawAfter":true}; drawerTextLen=545; rawUuids=[]; isoInstants=[]; rawIsoDates=[]; maskedMarker=true; beforeAfter=true; f5Open=true f5Content=true f5Uuids=[]; url=/settings/apps/inv… | **Pass** |
| s2 | desktop/UI | Audit list row click opens detail drawer with drawer=detail&id=... (URL state) | Row click opens #inventory-audit-detail-drawer-panel and URL drawer=detail&id | rowKey=inventory-audit-list-table-row-251; clickedOpen=true; url=/settings/apps/inventory/audit?drawer=detail&id=251 | **Pass** |
| s3 | desktop/UI | V3 opens POSTED receipt R731 -> #inventory-receipt-btn-audit -> #inventory-audit-tab-diff -> F5 | Diff tab shows formatted/masked before/after (0 raw UUID/ISO, dates dd/MM/yyyy), URL auditTab=diff survives F5, content retained | diffUrl=/settings/apps/inventory/receipts?drawer=audit&id=8bc0d1a1-1f68-4eb1-b063-6ec57bc32ab7&step=3&auditTab=diff&auditEntityType=VOUCHER&auditParent=receipt; diffTextLen=399; rawUuids=[]; isoInstants=[]; rawIsoDates=[]; snippet="LỊCH SỬ DUYỆT & TRUY VẾT LỊC… | **Pass** |
| s4 | mobile/UI | V2 mobile 390x844 opens audit detail drawer + F5 | 0 raw UUID/ISO in detail drawer; F5 keeps drawer; 0 overflow; touch plugin-owned >=40px; 0 app console.error | textLen=545; uuids=[]; iso=[]; f5Open=true; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |
| s5 | mobile/UI | V3 mobile opens receipt audit drawer diff tab | 0 raw UUID/ISO in diff tab; 0 overflow; touch >=40; 0 app console.error | textLen=399; uuids=[]; iso=[]; overflowMax=0; touchUnder40=0; appConsoleErrors=0 | **Pass** |

![BUG-731 — QA retest FIX1 Desktop 1440×1000 — bug-731-01-detail-drawer-open.png](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/bug-731-01-detail-drawer-open.png)

Hình — BUG-731 QA retest FIX1: `retest1/desktop/bug-731-01-detail-drawer-open.png` (Desktop 1440×1000).

![BUG-731 — QA retest FIX1 Desktop 1440×1000 — bug-731-03-receipt-audit-mobile-diff-tab.png](../08_testing/evidence/rework4-2026-12-18/retest1/mobile/bug-731-03-receipt-audit-mobile-diff-tab.png)

Hình — BUG-731 QA retest FIX1: `retest1/mobile/bug-731-03-receipt-audit-mobile-diff-tab.png` (Desktop 1440×1000).


## 9. Lịch sử / retest

| Version | Ngày | Người | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-qa` | **Open** | Phát hiện trong QA Rework 4, ghi tại TR-S13-001 5.0 §12; chưa retest |
| 0.2 | 2026-12-18 | `sdlc-developer` | **Fixed — chờ QA retest** | `TASK-769` fix round 1 FIX1: 18/18 check PASS browser Desktop+Mobile; build EXIT 0; static sạch; chờ QA `TASK-770` retest |
| 0.3 | 2026-12-18 | `sdlc-qa` | **Verified — Done** | QA retest FIX1 (`TASK-770`, TR-S13-001 6.0 §13): flow `BUG-731` Pass (5/5 bước); High có bằng chứng mới `retest1/`; QA không tự ký PM/khách hàng |
