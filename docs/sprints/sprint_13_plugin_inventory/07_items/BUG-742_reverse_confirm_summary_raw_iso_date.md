# [BUG-742] Confirm đảo chứng từ hiển thị ngày ISO thô `2026-12-18` ("Thời điểm ghi sổ") thay vì `dd/MM/yyyy`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-742 / Bug / Sprint 13 — Rework 4 (2026-12-18) |
| Severity / trạng thái | **Medium** / **Verified — Done** — QA retest FIX1 trên baseline 6.0 Pass có bằng chứng (TR-S13-001 6.0 §13); QA không tự ký thay PM/khách hàng; customer acceptance Pending. |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 5.0 §12) / sdlc-developer (web/UI `TASK-769`, `inventory-reverse-drawer.component.ts` `confirmLines()` truyền `postingAt()` ISO) — đề xuất, PM điều phối |
| AC / flow / mức | AC-S13-004-13, AC-S13-004-17, AC-S13-004-18 · R4-F09 — Đảo chứng từ (OPS-4 SoD probe + OPS-5) · **Medium** |
| Cập nhật / input version | 2026-12-18 / TR-S13-001 5.0 §12 · TP-S13-001 4.0 · CONF-S13-004 0.1 · evidence rework4-2026-12-18/ |
| Input / baseline | Baseline 5.0: branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 chưa commit (không commit/push); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088, `openerp-web` :8080); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`); Flyway `V12.12.0` (không migration mới); QA không reset DB/Redis, không restart container. Bằng chứng: `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework4-2026-12-18/` (220 ảnh + results/log) và `TR-S13-001` 5.0 §12. |
| depends / blocks / parent | depends: `TASK-769` · blocks: điều kiện nền hiển thị ngày `dd/MM/yyyy HH:mm` (0 ISO raw) cho AC-13/17/18 · parent: [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md), [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |

## 1. Vấn đề

Khối xác nhận đảo chứng từ (reverse drawer confirm block) hiển thị dòng "Thời điểm ghi sổ: 2026-12-18" dạng ISO yyyy-MM-dd, trong khi date input cùng drawer hiển thị `18/12/2026`. `confirmLines()` truyền `value: this.postingAt()` (ISO) không formatDate.

## 2. Kỳ vọng (Expected)

Mọi ngày trên UI (kể cả confirm summary) định dạng `dd/MM/yyyy` (hoặc `dd/MM/yyyy HH:mm` khi có giờ); 0 ISO raw trong visible text; khớp date input.

## 3. Thực tế (Actual)

OPS-4 s8 (probe SoD đảo voucher kiểm kê) và OPS-5 confirm desktop: metrics `isoDates=["2026-12-18"]`; confirm summary innerText chứa `2026-12-18`. Ảnh confirm đảo phiếu xuất/nhập thể hiện cùng khối confirm.

## 4. Bước tái hiện

1. V3 mở phiếu POSTED (receipt/issue) → nút Đảo chứng từ (`#inventory-receipt-action-reverse` / `#inventory-issue-action-reverse`) → nhập lý do.
2. Mở khối xác nhận `#inventory-reverse-confirm`: xem dòng "Thời điểm ghi sổ" hiển thị `2026-12-18` (ISO).
3. So sánh date input cùng drawer hiển thị `18/12/2026` → không nhất quán.

## 5. Bằng chứng (evidence)

Nguồn kết quả: [`ops/qa-ops-results.json`](../08_testing/evidence/rework4-2026-12-18/ops/qa-ops-results.json); (OPS-4 s8 + metrics isoDates; OPS-5 metrics isoDates; bugCandidates BUG-CAND-OPS4-REVERSE-CONFIRM-RAW-ISO) · TR canonical: [TR-S13-001 5.0 §12](../08_testing/01_TR-S13-001_inventory_acceptance.md).

- [`ops-4-sod-desktop-v3-reverse-own-voucher-sod.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-4-sod-desktop-v3-reverse-own-voucher-sod.png) — OPS-4/desktop/1440×1000 — confirm đảo voucher (SoD probe) lộ ngày ISO `2026-12-18` (metrics OPS-4 isoDates)
- [`ops-5-issue-reverse-desktop-confirm-block.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-5-issue-reverse-desktop-confirm-block.png) — OPS-5/desktop/1440×1000 — confirm đảo phiếu xuất I1
- [`ops-5-receipt-reverse-desktop-confirm-block.png`](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-5-receipt-reverse-desktop-confirm-block.png) — OPS-5/desktop/1440×1000 — confirm đảo phiếu nhập R2

![BUG-742 — OPS-4/desktop/1440×1000 — confirm đảo voucher (SoD probe) lộ ngày ISO `2026-12-18` (metrics OPS-4 isoDates)](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-4-sod-desktop-v3-reverse-own-voucher-sod.png)

Hình — OPS-4/desktop/1440×1000 — confirm đảo voucher (SoD probe) lộ ngày ISO `2026-12-18` (metrics OPS-4 isoDates).

![BUG-742 — OPS-5/desktop/1440×1000 — confirm đảo phiếu xuất I1](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-5-issue-reverse-desktop-confirm-block.png)

Hình — OPS-5/desktop/1440×1000 — confirm đảo phiếu xuất I1.

![BUG-742 — OPS-5/desktop/1440×1000 — confirm đảo phiếu nhập R2](../08_testing/evidence/rework4-2026-12-18/ops/desktop/ops-5-receipt-reverse-desktop-confirm-block.png)

Hình — OPS-5/desktop/1440×1000 — confirm đảo phiếu nhập R2.

## 6. Đề xuất xử lý & tiêu chí retest

- **Owner đề xuất:** sdlc-developer (web/UI `TASK-769`, `inventory-reverse-drawer.component.ts` `confirmLines()` truyền `postingAt()` ISO); PM điều phối qua work order fix/retest (không tự đổi item khác).
- **Hướng xử lý đề xuất:** Format `postingAt` qua util hiển thị ngày dd/MM/yyyy trong `confirmLines()` (hoặc dùng `displayDate`), không đưa ISO string vào text confirm.
- **Retest (QA, cùng TR canonical):** Chạy lại OPS-5 s2/s3 + confirm đảo desktop+mobile: confirm hiển thị `dd/MM/yyyy`, `isoDates=[]` (cho phần confirm), không đổi payload gửi API; cập nhật cùng TR-S13-001.
- **Không chấp nhận:** sửa ngoài write scope, đổi AC/scope, hoặc ghi Pass khi chưa có evidence/ảnh mới.

## 7. Triển khai Developer (2026-12-18 — `TASK-769`, fix round 1 FIX1, chờ QA retest)

- **Nguyên nhân gốc:** `confirmLines()` truyền `postingAt()` dạng `yyyy-MM-dd` (raw ISO date) làm value dòng xác nhận → confirm hiển thị `2026-12-18`; payload API vẫn cần ISO instant.
- **Cách sửa (tận gốc):** value confirm dùng `formatDateOnly(this.postingAt())` → `dd/MM/yyyy` (hiển thị), giữ nguyên `submit()` gửi `toEndOfDayInstant(posting)` dạng ISO (`...T23:59:59.999Z`); đồng thời format `closed_until` của period-close confirm bằng `formatDateOnly` cho nhất quán.
- **File sửa:** `plugins/inventory/web/src/app/components/inventory-reverse-drawer.component.ts`, `app/components/inventory-period-drawer.component.ts`.
- **Kiểm chứng thật:** Desktop + Mobile — **13/13 check PASS**: Desktop reverse confirm phiếu nhập POSTED hiển thị `18/12/2026`, 0 ISO/raw date; submit gửi request với `posting_at="2026-12-18T23:59:59.999Z"` (ISO) và phiếu chuyển `REVERSED`; Mobile mở reverse drawer phiếu R1 confirm hiển thị `18/12/2026`, không raw ISO, overflow=0; 0 `console.error`. Bằng chứng: log/json + ảnh `BUG-742-*`.
- **Giới hạn:** chưa QA retest; payload giữ nguyên contract API cũ; không tự Done/Verified.


## 8. QA retest FIX1 (2026-12-18 — `TASK-770`, TR-S13-001 6.0 §13)

- **Baseline:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 chưa commit; 4 container healthy (không reset/restart DB/Redis/volume/container); tenant `qa-s22-demo`; Flyway `V12.12.0` (79 migration, không đổi); Desktop `1440×1000` + Mobile emulation `390×844` (selector `#id`, full-viewport); thời điểm 2026-12-18.
- **Flow retest:** `BUG-736` (gồm BUG-736 + BUG-742) — **Pass** (6/6 bước Pass; nguồn `retest1/qa-bugs-results.json`).
- **Kết luận QA:** **Verified — Done** trên phạm vi defect này (Medium) — hành vi đúng expected có bằng chứng ảnh/API mới; **không** thay chữ ký PM/khách hàng; PM gate `TASK-771`/`REV-S13-005` và customer acceptance vẫn Pending.

| Bước | Mode/UI | Hành động | Expected | Actual | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :---: |
| s2 | desktop/UI+API | V3 (≠creator V4) opens POSTED issue I -> #inventory-issue-action-reverse -> missing reason (inline) -> reason -> confirm -> submit | Missing reason inline + no POST; confirm shows dd/MM/yyyy (BUG-742) and no raw ISO; payload posting_at is ISO instant; issue REVERSED; reversal voucher POSTED REVERSAL reversal_of_id=I; lot … | revBtn=true; reasonError="Thông tin bắt buộc chưa đủ"; confirmDDMM=true confirmRawISO=false; payloadPostingAt="2026-12-18T23:59:59.999Z"; issueStatus=REVERSED; reversal={id:12c53392-ca9d-4f54-8f12-650fa0fa1793,no:REV-12C53392,type:REVERSAL,status:POSTED,revers… | **Pass** |
| s3 | desktop/UI+API | Regression: V3 reverses POSTED receipt B at W2 (LOT 5) via UI | Confirm dd/MM/yyyy; receipt REVERSED; reversal POSTED REVERSAL; on_hand 5 -> 0; stock-card REVERSAL -5; reversal line base_qty negative | reverseBtn=true; confirmDDMM=true confirmRawISO=false; status=REVERSED; reversal={no:REV-C06CD8E9,type:REVERSAL,status:POSTED,reversalOf:16dd9ce3-0092-4873-9afa-934b9e658b0c}; revLine=[{"qty":-5,"base":-5}]; onHand 5->0; revEntries=[{"t":"REVERSAL","d":-5,"aft… | **Pass** |
| s5 | desktop/UI | Runtime metrics BUG-736 desktop | 0 app console.error; 0 overflow; 0 raw key/UUID; ISO dates only in confirm? none in visible text | appConsoleErrors=0; pageErrors=0; overflowMax=0; rawKeys=[]; uuids=[]; isoDates=[]; dupIds=[] | **Pass** |

![BUG-742 — QA retest FIX1 Desktop 1440×1000 — bug-736-05-issue-reverse-confirm-dd-mm-yyyy.png](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/bug-736-05-issue-reverse-confirm-dd-mm-yyyy.png)

Hình — BUG-742 QA retest FIX1: `retest1/desktop/bug-736-05-issue-reverse-confirm-dd-mm-yyyy.png` (Desktop 1440×1000).

![BUG-742 — QA retest FIX1 Desktop 1440×1000 — bug-736-08-receipt-reverse-after-submit.png](../08_testing/evidence/rework4-2026-12-18/retest1/desktop/bug-736-08-receipt-reverse-after-submit.png)

Hình — BUG-742 QA retest FIX1: `retest1/desktop/bug-736-08-receipt-reverse-after-submit.png` (Desktop 1440×1000).


## 9. Lịch sử / retest

| Version | Ngày | Người | Trạng thái | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-qa` | **Open** | Phát hiện trong QA Rework 4, ghi tại TR-S13-001 5.0 §12; chưa retest |
| 0.2 | 2026-12-18 | `sdlc-developer` | **Fixed — chờ QA retest** | `TASK-769` fix round 1 FIX1: 13/13 check PASS browser Desktop+Mobile; build EXIT 0; static sạch; chờ QA `TASK-770` retest |
| 0.3 | 2026-12-18 | `sdlc-qa` | **Verified — Done** | QA retest FIX1 (`TASK-770`, TR-S13-001 6.0 §13): flow `BUG-736` Pass (6/6 bước); Medium có bằng chứng mới `retest1/`; QA không tự ký PM/khách hàng |
