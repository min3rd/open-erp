# [HANDOFF-S13-REWORK4-FIX1-QA] Work order PM → `sdlc-qa`: Retest fix round 1 Rework 4 Sprint 13 (`TASK-770`, `TR-S13-001` 5.0 → 6.0)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | `HANDOFF-S13-REWORK4-FIX1-QA` / Sprint 13 — Rework 4 retest fix round 1 (2026-12-18) / **0.1** |
| Trạng thái tài liệu / handoff | Draft (PM lập) / **Issued — Ready for `sdlc-qa`**; người nhận Accepted/Returned Pending |
| Ngày giao / người giao / người nhận | 2026-12-18 / `sdlc-pm` / `sdlc-qa` (`TASK-770`); kết quả QA báo PM (`TASK-771` / `REV-S13-005`) |
| Item liên quan | [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md) (QA retest) · [TASK-768](./TASK-768_dev_backend_rework4.md) (BE — In Review) · [TASK-769](./TASK-769_dev_web_ui_rework4.md) (Web — In Review) · [TASK-771](./TASK-771_pm_user_guide_2_0_template_and_rev_s13_005.md) (PM, sau QA) · [BUG-731..743](./BUG-731_audit_before_after_raw_uuid_iso.md) (13 bug, `Fixed — chờ QA retest`) · [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |
| Nguồn quyết định | Chủ dự án trực tiếp 2026-12-18 ([READ-S13-001](../00_READING_GUIDE.md) §10.1, §10.10–§10.11) — **Owner-directed**; PM gate QA Rework 4 `TR-S13-001` **5.0 Not Accepted — Fail**; PM chấp nhận kết quả Dev FIX1 (PM review OK cho BE + WEB); nghiệm thu khách hàng/reviewer độc lập **Pending** (PM/Dev/QA không tự ký thay) |
| Input bắt buộc (đọc trước khi test) | [READ-S13-001](../00_READING_GUIDE.md) **2.1 §10.10–§10.11** · [00_HANDOFF-S13-REWORK4-FIX1.md](./00_HANDOFF-S13-REWORK4-FIX1.md) 0.1 · [00_HANDOFF-S13-REWORK4-FIX1-BE.md](./00_HANDOFF-S13-REWORK4-FIX1-BE.md) 0.1 (§3.2 contract QC cuối) · [00_HANDOFF-S13-REWORK4-FIX1-WEB.md](./00_HANDOFF-S13-REWORK4-FIX1-WEB.md) 0.1 (§2–§5) · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **5.0** (§12) · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) 4.0 · 13 bug file `BUG-731..743` · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 · [DES-UI-S13-002](../06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2 (§8 stable ID, §9 QA hooks) · [DES-API-S13-003](../06_designs/api/03_DES-API-S13-003_inventory_rework4_api_delta.md) 0.3 · [DES-ARCH-S13-002](../06_designs/architecture/02_DES-ARCH-S13-002_inventory_rework4_architecture.md) 0.2 · [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) 0.2 · [00_HANDOFF-S13-REWORK4-QA.md](./00_HANDOFF-S13-REWORK4-QA.md) 0.1 |
| Quy tắc bắt buộc | [AGENTS.md](../../../../AGENTS.md) · [core_sdlc.md](../../../../.agents/rules/core_sdlc.md) · [agent_collaboration.md](../../../../.agents/rules/agent_collaboration.md) · [documentation_standards.md](../../../../.agents/rules/documentation_standards.md) · [agent_qa.md](../../../../.agents/rules/agent_qa.md) · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) · [api_standards.md](../../../../.agents/rules/api_standards.md) |

> **Tính chất:** work order **QA retest** sau khi Dev FIX1 (BE `TASK-768` + Web `TASK-769`) bàn giao đủ hai handoff 0.1 và PM đã kiểm chứng/chấp nhận. QA retest **toàn bộ 13 bug** `BUG-731..743` + **toàn bộ 20 AC P0** + trạng thái **4 AC P1** khung/Not Run theo luồng end-to-end 4 vai + vai phủ định, Dual-Mode Desktop `1440×1000` + Mobile `390×844`; cập nhật **cùng một `TR-S13-001` canonical** từ **5.0 → 6.0** (giữ toàn bộ lịch sử 1.0–5.0/§1–§12), evidence mới **chỉ** tại `08_testing/evidence/rework4-2026-12-18/retest1/` (không sửa/xóa 228 file cũ). QA không tự ký `Done`/`Verified`/`Closed`/`Approved`/`PASS` khi còn `Critical`/`High`/`Fail` hoặc thiếu bằng chứng; khách hàng/reviewer độc lập **Pending**; PM `TASK-771`/`REV-S13-005` chỉ mở sau khi QA retest đạt thật.

---

## 1. Mục tiêu, phạm vi và baseline

1. Retest **13/13 bug** `BUG-731..743` (7 High `731..737`, 5 Medium `738..742`, 1 Low `743`) theo đúng tiêu chí retest trong từng bug file + `00_HANDOFF-S13-REWORK4-FIX1.md` §2 + handoff BE §3.2 / WEB §3; xác nhận bản sửa tận gốc, không chỉ kiểm bề mặt; ghi kết quả `Verified/Done` có bằng chứng nếu Pass hoặc giữ `Open/Fail` và mở bug mới nếu còn lỗi.
2. Retest **toàn bộ 20 AC P0** (`AC-S13-004-01..14`, `16..20`, `24`) theo luồng end-to-end 4 vai thật: V1 Quản trị hệ thống, V2 Quản trị kho, V3 Quản lý vận hành kho, V4 Nhân sự vận hành kho + vai phủ định NEG (chỉ `inventory:stock:write` legacy) theo ma trận `CONF-S13-004` §1.4 / fixture QA 5.0; ghi trạng thái **4 AC P1** (`15, 21, 22, 23`) là `Not Run` khung/giới hạn rõ ràng (không Pass P0).
3. Kiểm trực quan tiêu chí **“giao diện hoàn thiện, thân thiện với người dùng”**: landing/task inbox theo quyền từng vai; form validation inline tại đúng trường + giữ dữ liệu + focus; drawer thao tác đầy đủ, footer không lồng nền/viền; data-view ẩn/hiện/đổi thứ tự cột áp dụng thật + reset + F5/Back/Forward; sort/filter/page đồng bộ URL; toast góc trên phải đúng ngữ cảnh; 0 raw i18n key, 0 UUID/ISO thô trên UI, 100% tiếng Việt có dấu; mobile ergonomics (overflow 0, touch target plugin-owned ≥40px, safe-area/full-screen drawer, tab route-driven); 0 `console.error` do app; 0 emoji.
4. Chạy lại kiểm chứng bổ trợ: backend test `mvn -f plugins/pom.xml -pl inventory test` trên PostgreSQL `openerp_test_s13_r4` + Redis thật (kỳ vọng **39 tests / 0 failures / 0 errors / 0 skipped**); static invariants (0 `.spec.ts`, 0 migration mới/đổi — 79 file `V12.12.0`, 0 guard `inventory:stock:write`, i18n 4 file plugin + mirror public 996 key parity, 0 emoji, 0 file ngoài write scope); `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` 0 lỗi.
5. Cập nhật **cùng một `TR-S13-001` canonical lên 6.0** (không tạo TR thứ hai), `TP-S13-001` lên bản mới (4.1 hoặc tương ứng) nếu cần; cập nhật 13 bug file + `TASK-770`; tạo bug file mới trong dải `BUG-744..760` nếu phát hiện defect (PM đã reserve bổ sung `BUG-751..760` tại `READ-S13-001` §5.1).
6. **Baseline:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 BE/WEB **chưa commit** (không commit/push); 4 container healthy: `openerp-postgres-primary` `32cec72a0ad1…`, `openerp-redis` `16dfcf31d94a…`, `openerp-backend` `3a6a2a92…` (image FIX1 `sha256:d62020a7…`, `/q/health/ready` 200, overview không token 401), `openerp-web` `60b3059a1275…` (image FIX1 `sha256:5641030f…`, `/modules/inventory/main.js` md5 `c266459465d168dc5945c5eef139d0f1`, `/i18n-inventory/{vi,en}.json` 200); tenant `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`, 10/10 module ACTIVE gồm `inventory`); Flyway `V12.12.0` (79 migration, **không tạo/sửa migration**); **không reset/xóa/restart** DB `openerp`, Redis, volume hay container `openerp-postgres-primary`/`openerp-redis`/`openerp-backend`/`openerp-web` (đã là runtime FIX1 cuối; nếu buộc phải thao tác, chỉ app container và ghi baseline/lý do vào TR).
7. **Fixtures/dữ liệu QA hiện có (không reset):** fixture 5 role/users V1–V4 + NEG (`QA4_*`, credential đọc từ `.tmp/qa-s22-r3-creds.json`, state `.tmp/s13-qa-rework4-state.json`); kho `QA4-W1..W4`, SKU/lô/phiếu/kiểm kê/kỳ của QA 5.0; Dev FIX1 tạo thêm phiếu/transfer `QA4-FIX1-*` (danh sách ở `00_HANDOFF-S13-REWORK4-FIX1-WEB.md` §5: receipt `4d85c214…`, `d750ddd3…`, `8e1afe49…`; transfer `edab9fd2…`; một số trung gian). **QA nên tạo phiếu/transfer/kiểm kê mới** cho retest, ghi rõ fixture IDs trong TR 6.0; **không in/copy password/token/JWT/hash/secret vào docs/evidence/log/script deliverable**; script/log mới đặt tại `.tmp/s13-qa-rework4-retest1*` (không commit).
8. **Ngoài phạm vi:** không đổi scope/AC (`CONF-S13-004` 0.1 giữ nguyên); không mở `FEAT-76`/item `Blocked`; không sửa code/design/BA/CONF/guide/reading guide/`docs/project_management/**`/`.agents/**`/`TASK-768/769/771`/`FEAT-85`/`BUG-731..743` ngoài phần cập nhật kết quả retest; không đóng Sprint; không tạo TR thứ hai; không tuyên bố nghiệm thu khách hàng.

---

## 2. Đối tượng retest cụ thể

### 2.1. 13 bug `BUG-731..743` (tất cả `Fixed — chờ QA retest`)

| Bug | Mức | Phần sửa | Điểm QA phải retest thật (Desktop + Mobile theo bug file) |
| :--- | :---: | :--- | :--- |
| [BUG-731](./BUG-731_audit_before_after_raw_uuid_iso.md) | High | Web `TASK-769` | Audit detail + diff tab before/after: 0 raw UUID/ISO, mask `inventory.audit.id_hidden`, ngày `dd/MM/yyyy HH:mm`, JSON/enum đọc được; F5 giữ drawer `?drawer=detail&id=83`; mở từ audit drawer + audit screen (ADM-9, OPS-1 audit). |
| [BUG-732](./BUG-732_qc_stale_sum_error_blocks_next.md) | High | Web `TASK-769` | OPS-1 QC: pass=5 báo lỗi inline + chặn Next; sửa pass=8 lỗi mất ngay, Next mở bước 2 confirm không cần F5; 0 `console.error`. |
| [BUG-733](./BUG-733_receipt_backorder_missing_for_qc_lot_line.md) | High | BE `TASK-768` | Receipt tại kho `require_qc=true` có dòng LOT `actual < expected` + `partial_action=BACKORDER`: sinh phiếu con `PURCHASE_IN` DRAFT `<parent>-BO`, `parent_voucher_id`/`backorder_voucher_id` set, `incoming_qty` đúng; giữ luồng `IN_QC → QC → POSTED`; regression dòng non-QC. |
| [BUG-734](./BUG-734_qc_confirm_extra_non_qc_line_409.md) | High | BE `TASK-768` + Web `TASK-769` | QC phiếu mixed (LOT `PENDING` + NONE `qc_status=null`) và multi-line LOT: chỉ gửi `/qc` cho dòng `PENDING`; mỗi POST 200; phiếu chỉ `POSTED` khi dòng `PENDING` cuối xử lý; `/qc` dòng non-QC/đã QC bị từ chối `409 ERR_VOUCHER_INVALID_STATE` có `params.line_id`/`qc_status` không phá phiếu; UI 0 toast lỗi/0 `console.error` sau QC thành công; stale 409 → reload im lặng không retry. |
| [BUG-735](./BUG-735_transfer_receive_validation_silent.md) | High | Web `TASK-769` | OPS-3/OPS-3b: Next rỗng hiện lỗi inline đúng trường received/damaged/reason (hoặc summary i18n), focus lỗi đầu, giữ dữ liệu; thiếu lý do hiện lỗi i18n; 0 `console.error`. |
| [BUG-736](./BUG-736_reversal_issue_negative_sign.md) | High | BE `TASK-768` | OPS-5: đảo phiếu xuất khôi phục tồn (4 → 8), ledger/bút toán `REVERSAL +4`, phiếu gốc `REVERSED`; regression đảo phiếu nhập đúng (`REVERSAL -qty`); check `ERR_REVERSAL_WOULD_NEGATIVE` chặn lịch sử âm. |
| [BUG-737](./BUG-737_dataview_columns_hide_reorder_not_applied.md) | High | Web `TASK-769` | ADM-10 s2: tắt cột tùy chọn → cột ẩn ngay + giữ sau F5; đổi thứ tự cột → header/cells đổi đúng URL `order`; reset trả mặc định; Back/Forward đúng; actions ở cuối; stable ID cột giữ; 0 `console.error`. |
| [BUG-738](./BUG-738_sku_duplicate_code_only_toast_no_inline.md) | Medium | Web `TASK-769` | ADM-5: tạo SKU trùng mã `409 INV_SKU_CODE_EXISTS` → lỗi inline tại `sku_code` (component field-error), giữ dữ liệu, focus trường lỗi, clear khi sửa; toast có thể kèm. |
| [BUG-739](./BUG-739_reports_xnt_columns_not_sortable.md) | Medium | Web `TASK-769` | ADM-10 s7: các cột `opening_qty`/`received_qty`/`issued_qty`/`closing_qty` (và cột số liên quan) sortable; click header đổi `aria-sort`/URL `sort=…&direction=…`, F5 giữ sort, thứ tự dòng đổi đúng. |
| [BUG-740](./BUG-740_escape_not_cancel_inline_confirm.md) | Medium | Web `TASK-769` | ADM-12: Esc hủy confirm inline (policy save…), không gọi API, giữ trang/giá trị chưa lưu; Esc không có confirm vẫn đóng drawer/nav bình thường; kiểm thêm confirm stocktake/warehouse/period/sku/create/reverse nếu có. |
| [BUG-741](./BUG-741_stocktake_scope_raw_i18n_key.md) | Medium | Web `TASK-769` | OPS-4: drawer kiểm kê các trạng thái DRAFT/COUNTING/REVIEWING/POSTED hiển thị nhãn phạm vi tiếng Việt có dấu (key `enum.inventory.scope_type.*`), 0 raw key toàn document. |
| [BUG-742](./BUG-742_reverse_confirm_summary_raw_iso_date.md) | Medium | Web `TASK-769` | OPS-4/5: confirm đảo phiếu hiển thị ngày `dd/MM/yyyy` (không ISO), payload gửi API vẫn ISO đúng; period close confirm nếu có cũng `dd/MM/yyyy`. |
| [BUG-743](./BUG-743_mobile_lot_tab_touch_target_33x40.md) | Low | Web `TASK-769` | ADM-5 s11 mobile `390×844`: `#inventory-lot-tab-lots` ≥40×40 (và quét các touch target plugin-owned khác ≥40px), không tràn ngang, nhãn/ID giữ nguyên, tab route-driven. |

### 2.2. 20 AC P0 + 4 AC P1 (theo `CONF-S13-004` 0.1)

- **P0 (phải Pass có bằng chứng):** `AC-S13-004-01..14`, `16..20`, `24` — chạy lại theo luồng end-to-end 4 vai + NEG; đặc biệt các AC từng Fail ở 5.0: `06, 08, 09, 11, 12, 13, 17, 18, 20, 24`; các AC đã Pass (`01, 02, 03, 04, 05, 07, 10, 14, 16, 19`) kiểm regression, không kế thừa Pass 5.0.
- **P1 (khung/Not Run rõ ràng, không Pass P0):** `AC-S13-004-15` (reservation UI), `21` (notification/KPI), `22` (workflow/ủy quyền/audit đầy đủ), `23` (báo cáo chất lượng dữ liệu/putaway/XLSX/camera QR/Ionic/offline).
- Ghi rõ giới hạn/Not Run/Blocked kế thừa hợp lệ (413 UI nếu vẫn không seed 20k; Redis 503/policy backup; full backend/Core suite; Mobile emulation; tiêu chí con chưa có bước browser riêng theo TR 5.0 §12.7; dependency Core/shared ngoài scope giữ nguyên trạng thái).

---

## 3. Ràng buộc thực thi (write scope & bất biến)

1. **Write scope QA:** `08_testing/**` (`01_TR-S13-001_inventory_acceptance.md` bản 6.0, `01_TP-S13-001_inventory_test_plan.md` bản mới nếu cần, `evidence/rework4-2026-12-18/retest1/**` mới); `07_items/TASK-770`; `07_items/BUG-731..743` (cập nhật kết quả retest + lịch sử, giữ lịch sử Dev); file bug mới `07_items/BUG-744..760`; script/log/state tại `.tmp/s13-qa-rework4-retest1*` (**không commit**).
2. **Không được sửa:** code `plugins/inventory/**` (Java/web/tests/pom), `src/backend/**`, `src/frontend/**`, migration/DDL/entity, `plugin.json`, `.agents/**`, BA/CONF/design/guide/reading guide/`docs/project_management/**`, `TASK-768/769/771`, `FEAT-85`, item khác; **không sửa/xóa 228 file evidence cũ** `08_testing/evidence/rework4-2026-12-18/{setup,ops,admin}`; không tạo TR thứ hai; không sửa lịch sử 5.0.
3. **Một TR canonical:** cập nhật tại chỗ `01_TR-S13-001_inventory_acceptance.md` 5.0 → **6.0**: giữ nguyên toàn bộ §1–§12 và lịch sử 1.0–5.0; thêm mục nội dung bản 6.0 mới (ví dụ `## 13. Retest FIX1 ... (bản 6.0)`) và đổi mục lịch sử phiên bản hiện tại thành `## 14. Lịch sử phiên bản` (thêm dòng 6.0; cập nhật anchor/link nếu có; `check-docs.mjs` phải 0 lỗi); cập nhật metadata đầu trang + ghi chú "Cập nhật bản 6.0 (HIỆN HÀNH — xem §13)" giữ ghi chú 5.0 làm lịch sử.
4. **Ảnh/evidence:** mọi ảnh nghiệm thu bản 6.0 chỉ ở `08_testing/evidence/rework4-2026-12-18/retest1/` (Desktop `1440×1000`, Mobile `390×844`, selector `#id`, full-viewport, tên file rõ flow/bước/mode); nhúng **toàn bộ** ảnh vào TR 6.0 theo luồng end-to-end (không ảnh chức năng rời rạc, không tách ảnh ra ngoài TR); không dùng/không sửa ảnh 5.0 cũ.
5. **Trung thực số liệu:** khi viết TR 6.0, QA đối chiếu và ghi rõ con số đúng của evidence 5.0 (admin `qa-admin-results.json#evidenceCounts` ghi 82 = 62+20 trong khi thực tế admin có 111 PNG = 84+27; TR 5.0 §12.6 ghi "204 ảnh tham chiếu JSON + 16 extra snapshot" trong khi PM đếm 220 PNG đều tham chiếu trong 2 JSON results) trong mục đính chính/đối soát của bản 6.0 — **không sửa nội dung lịch sử 5.0**; với bản 6.0 tự kiểm số ảnh/claims trước khi ghi.
6. **Môi trường:** PostgreSQL 16 + Redis thật (không H2/mock DB); backend test dùng DB riêng `openerp_test_s13_r4` + Redis index 1; không reset/xóa DB `openerp`/volume; không restart container postgres/redis/backend/web (runtime đã là FIX1 cuối); không commit/push; không in/copy secret vào docs/evidence/log/script deliverable; `.tmp` script/state chứa credential local — không nằm trong repo/evidence/TR và không commit.
7. **Tính độc lập:** QA tự chạy lại lệnh/browser thật trên runtime FIX1; không kế thừa số liệu Dev/PM làm bằng chứng QA (có thể đối chiếu); không tự ký PM/khách hàng; không hạ mức bug/không đóng khống; không Pass khống phần Not Run.

---

## 4. Quy trình bàn giao

1. Nhận work order, đọc input (nhất là FIX1-BE §3.2, FIX1-WEB §3–§5, bug files); xác nhận baseline container/md5/fixture; ghi nhận vào `TASK-770` bản mới (Accepted/Returned nếu có blocker).
2. Chuẩn bị/kiểm fixture + 5 role/user V1–V4 + NEG (đã có từ 5.0), tạo phiếu/transfer/kiểm kê/kỳ mới cho retest; chạy backend test + static + setup/matrix (nếu cần).
3. Chạy Dual-Mode Desktop `1440×1000` + Mobile `390×844` đầy đủ: 13 bug retest + luồng end-to-end 4 vai + vai phủ định + AC P0/P1; thu ảnh/log/JSON tại `retest1/` + `.tmp/s13-qa-rework4-retest1*`.
4. Cập nhật TR canonical **6.0** (giữ lịch sử), TP nếu cần, bug files `BUG-731..743` (kết quả trung thực: `Verified/Done` nếu Pass có evidence; nếu Fail ghi rõ + bug mới `BUG-744..760`), `TASK-770` (bản mới, trạng thái `In Review — QA retest đã thực thi, chờ PM gate`; không Done/Closed/Approved).
5. Chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → 0 lỗi (ghi vào TR 6.0 + báo PM); scope check `git status --short -uall`.
6. Báo PM kết quả trung thực: verdict, số bug đóng/còn mở, AC Pass/Fail/Not Run, số flow/bước/ảnh, evidence, file cập nhật, giới hạn/Not Run, blocker. Nếu Pass thật: PM sẽ rà soát BA và làm `TASK-771`; nếu Fail: PM quyết định vòng fix tiếp. QA **không** tự đóng Sprint/không tự ký `REV-S13-005`.

---

## 5. Tiêu chí chấp nhận retest

1. **13/13 bug** `BUG-731..743` được QA retest **Pass** có bằng chứng Desktop + Mobile trong `TR-S13-001` 6.0 (hoặc ghi trung thực `Fail`/`Blocked` kèm bug mới; không Pass khống).
2. **0 bug `Critical`/`High` mở** (mới hoặc cũ trong phạm vi Rework 4); Medium/Low còn lại phải có lý do/owner/đích rõ (nếu Fail/Deferred).
3. **20/20 AC P0 Pass** có bằng chứng luồng end-to-end 4 vai + hệ thống/phủ định; 4 AC P1 ghi `Not Run` khung rõ ràng; mọi AC từng Fail đều được kiểm lại.
4. Backend tests **0 failures / 0 errors / 0 skipped** trên PostgreSQL + Redis thật; build/static invariants giữ (0 `.spec.ts`, 0 migration mới `V12.12.0`, 0 forbidden paths, i18n 4 file plugin + mirror public 996 key parity, 0 guard `inventory:stock:write`, 0 emoji); 0 raw key/UUID/ISO trên UI; 0 app `console.error`; Dual-Mode overflow 0; touch mobile plugin-owned ≥40px.
5. Một TR canonical duy nhất (`TR-S13-001` 6.0, giữ lịch sử 1.0–5.0), ảnh bản 6.0 nhúng đủ, `check-docs.mjs` 0 lỗi, scope check sạch, 0 secret.
6. Khách hàng/reviewer độc lập vẫn **Pending**; PM `TASK-771`/`REV-S13-005` mở sau khi QA retest đạt thật.

---

## 6. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-pm` | Lập work order QA retest `TASK-770` sau khi Dev FIX1 BE+WEB bàn giao đủ hai handoff 0.1 và PM kiểm chứng/chấp nhận: 13 bug `BUG-731..743` (`Fixed — chờ QA retest`), 20 AC P0 + 4 AC P1 khung/Not Run, 4 vai + NEG, Dual-Mode, `TR-S13-001` 5.0 → 6.0, evidence `retest1/`, bug mới `BUG-744..760`, write scope/bất biến/kiểm chứng | **Issued — Ready for `sdlc-qa`** |
