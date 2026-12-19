# [HANDOFF-S13-REWORK4-FIX1] Work order PM → `sdlc-developer` (BE trước, Web sau) & `sdlc-qa` retest: Fix round 1 Rework 4 Sprint 13 (13 defect `BUG-731..743`)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S13-REWORK4-FIX1 / Sprint 13 — Rework 4 fix round 1 (2026-12-18) / **0.1** |
| Trạng thái tài liệu / handoff | Draft (PM lập) / **Issued — Ready for `sdlc-developer` (`TASK-768` backend trước → `TASK-769` web sau) và `sdlc-qa` retest (`TASK-770`) sau khi có đủ hai handoff Dev**; người nhận Accepted/Returned Pending |
| Ngày giao / người giao / người nhận | 2026-12-18 / `sdlc-pm` / `sdlc-developer` (`TASK-768`, `TASK-769`) → `sdlc-qa` (`TASK-770`); kết quả QA báo PM (`TASK-771` / `REV-S13-005`) |
| Item liên quan | [TASK-768](./TASK-768_dev_backend_rework4.md) (backend) · [TASK-769](./TASK-769_dev_web_ui_rework4.md) (web/UI) · [TASK-770](./TASK-770_qa_tr_canonical_rework4_fullflow.md) (QA retest) · [TASK-771](./TASK-771_pm_user_guide_2_0_template_and_rev_s13_005.md) (PM, chờ QA retest) · [BUG-731..743](./BUG-731_audit_before_after_raw_uuid_iso.md) · [FEAT-85](./FEAT-85_inventory_rework4_business_roles_ux.md) |
| Nguồn quyết định | Chủ dự án trực tiếp 2026-12-18 ([READ-S13-001](../00_READING_GUIDE.md) §10.1, §10.10) — **Owner-directed**; PM gate QA Rework 4 `TR-S13-001` **5.0 Not Accepted — Fail**; nghiệm thu khách hàng/reviewer độc lập **Pending** (PM/Dev/QA không tự ký thay) |
| Input bắt buộc (đọc trước khi sửa/test) | [READ-S13-001](../00_READING_GUIDE.md) **2.0 §10.9–§10.10** · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 · [DES-UI-S13-002](../06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.2 (§8 stable ID, §9 QA hooks, §10.6 fallback) · [DES-API-S13-003](../06_designs/api/03_DES-API-S13-003_inventory_rework4_api_delta.md) 0.3 · [DES-ARCH-S13-002](../06_designs/architecture/02_DES-ARCH-S13-002_inventory_rework4_architecture.md) 0.2 · [DES-DB-S13-003](../06_designs/db/03_DES-DB-S13-003_inventory_rework4_db_delta.md) 0.2 · [ADR-S13-005](../05_solutions/07_ADR-S13-005_permission_matrix_landing_and_read_access.md) 0.2 · [ADR-S13-006](../05_solutions/08_ADR-S13-006_transfer_read_contract_idempotency_and_audit.md) 0.2 · [ADR-S13-007](../05_solutions/09_ADR-S13-007_policy_store_and_no_schema_migration.md) 0.2 · [00_HANDOFF-S13-REWORK4-QA.md](./00_HANDOFF-S13-REWORK4-QA.md) 0.1 · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **5.0 §12** · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) 4.0 · 13 bug files `BUG-731..743` |
| Quy tắc bắt buộc | [AGENTS.md](../../../../AGENTS.md) · [core_sdlc.md](../../../../.agents/rules/core_sdlc.md) · [agent_collaboration.md](../../../../.agents/rules/agent_collaboration.md) · [documentation_standards.md](../../../../.agents/rules/documentation_standards.md) · [agent_developer.md](../../../../.agents/rules/agent_developer.md) · [agent_qa.md](../../../../.agents/rules/agent_qa.md) · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) · [api_standards.md](../../../../.agents/rules/api_standards.md) |

> **Tính chất:** đây là work order **fix round 1** sau khi QA Rework 4 `TR-S13-001` 5.0 verdict **Fail** (P0 10 Pass / 10 Fail; P1 4 Not Run khung; 13 defect mới `BUG-731..743`: 7 High / 5 Medium / 1 Low — tất cả `Open`). **Không bỏ bug nào**; Dev sửa tuần tự BE → Web, QA retest toàn bộ 13 bug + regression AC ảnh hưởng, cập nhật **cùng một `TR-S13-001` canonical** lên **6.0** (giữ toàn bộ lịch sử 1.0–5.0), evidence mới tại `08_testing/evidence/rework4-2026-12-18/retest1/`. Không tự ký `Done`/`Verified`/`Closed`/`Approved`; PM không mở `TASK-771`/`REV-S13-005` ở bước này; khách hàng/reviewer độc lập **Pending**.

---

## 1. Mục tiêu, baseline và phạm vi

1. Sửa **toàn bộ 13 defect** phát hiện tại QA Rework 4 (`BUG-731..743`), gồm **7 High bắt buộc** (`BUG-731..737`) và **5 Medium + 1 Low sửa luôn cùng đợt** (`BUG-738..743`) để đủ điều kiện đóng các tiêu chí AC P0.
2. Thứ tự thực thi bắt buộc: **Gói 1 `TASK-768` backend trước** → bàn giao `In Review` + handoff BE → **Gói 2 `TASK-769` web/UI sau** (bám contract backend đã chốt) → bàn giao `In Review` + handoff WEB → **QA `TASK-770` retest** toàn bộ 13 bug Dual-Mode Desktop `1440×1000` + Mobile `390×844`, regression các AC ảnh hưởng (`06, 08, 09, 11, 12, 13, 17, 18, 20, 24` + các AC đã Pass trước đó nếu liên quan), chạy lại backend test + static + `check-docs.mjs`, cập nhật `TR-S13-001` **5.0 → 6.0** (giữ lịch sử 1.0–5.0), cập nhật bug files + `TASK-770`.
3. **Baseline:** branch `develop`, HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + QA artifacts **chưa commit** (không commit/push); 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088 `/q/health/ready` 200, `openerp-web` :8080 login 200); tenant QA `qa-s22-demo` (`28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78`, 10/10 `tenant_modules` ACTIVE gồm `inventory`); Flyway `V12.12.0` (79 migration, **không tạo migration mới**); `TR-S13-001` hiện hành **5.0 Fail**; DB `openerp` không reset/xoá; không restart/xoá `openerp-postgres-primary`/`openerp-redis`/volume.
4. **Fixtures/dữ liệu QA hiện có (không reset):** V1 `QA4_V1_SYSADMIN` (`…0001`), V2 `QA4_V2_WAREHOUSE_ADMIN` (`…0002`), V3 `QA4_V3_OPS_MANAGER` (`…0003`), V4 `QA4_V4_OPS_STAFF` (`…0004`), NEG `QA4_NEG_STOCK_WRITE` (`…0005`); kho `QA4-W1` (`require_qc=true`, bin NONE), `QA4-W2` (FULL_TREE bins `QA4-B1` default, `QA4-B2`), `QA4-W3` (FULL_TREE), `QA4-W4` (FULL_TREE `QA4-Z1`/`QA4-R1`/`QA4-B1`); SKU `QA4-SKU-NONE`, `QA4-SKU-LOT`, `QA4-SKU-SERIAL`, `QA4-SKU-W4`, `QA4-SKU-W4B`; lô `QA4-LOT-01/02`; các phiếu/kiểm kê/kỳ từ QA cũ; admin fixture `.tmp/qa-s22-r3-creds.json` (hoạt động), `.tmp/qa-s22-creds.json` 401 **không dùng**. **Không in/copy password/token/JWT/hash/secret vào docs/evidence/log/script deliverable.**
5. **Ngoài phạm vi:** không đổi scope/AC (`CONF-S13-004` 0.1 giữ nguyên); không mở `FEAT-76`/item `Blocked`; không sửa Core/shared/module khác/BA/CONF/design/guide/reading guide/TR/TP/docs PM trong gói Dev; không tạo TR thứ hai; không đóng Sprint.

---

## 2. Danh sách 13 bug phải sửa (không bỏ bug nào)

### 2.1. Backend — gói 1 `TASK-768` (3 bug; làm trước)

| Bug | Mức | AC/flow | Yêu cầu sửa cụ thể | Kiểm chứng bắt buộc |
| :--- | :---: | :--- | :--- | :--- |
| [BUG-733](./BUG-733_receipt_backorder_missing_for_qc_lot_line.md) | **High** | AC-08, AC-07 · OPS-1 | `ReceiptService.receive()` nhánh `lotQc` đang `continue` bỏ qua block tạo BACKORDER → partial BACKORDER trên dòng lô cần QC không sinh phiếu con `PURCHASE_IN` DRAFT `voucher_no=<parent>-BO`, `parent_voucher_id`/`backorder_voucher_id` null, `incoming_qty` sai. Sửa cho **cả dòng cần QC và dòng không QC**; giữ nguyên luồng QC (`IN_QC` → QC → `POSTED`). | Test backend: receipt tại kho `require_qc=true` có dòng LOT `actual < expected` + `partial_action=BACKORDER`: phiếu con `-BO` DRAFT tồn tại, `parent_voucher_id`/`backorder_voucher_id` set, `incoming_qty` đúng; thêm regression dòng non-QC. |
| [BUG-734](./BUG-734_qc_confirm_extra_non_qc_line_409.md) (phần backend) | **High** | AC-09, AC-18, AC-20 · OPS-1 | `ReceiptService.qc()` set `v.status=POSTED` ngay lần QC đầu nên phiếu có >1 dòng cần QC hoặc mixed bị `409 ERR_VOUCHER_INVALID_STATE` ở dòng kế tiếp. Sửa state machine `IN_QC`: chỉ chuyển `POSTED` khi **tất cả dòng `PENDING` QC đã xử lý**; mỗi dòng post pass qty/incoming/serials **đúng 1 lần**; dòng không QC (`qc_status null`) gọi `/qc` bị **từ chối rõ ràng** (4xx có kiểm soát, không phá phiếu); ghi rõ contract cuối trong handoff BE để web bám theo. | Test backend multi-line QC + mixed (LOT `PENDING` + NONE `qc_status=null`): các POST `/qc` hợp lệ trả 200, phiếu chỉ `POSTED` sau dòng PENDING cuối, không double-post qty/incoming/serials, `/qc` trên dòng non-QC bị từ chối rõ ràng và phiếu không hỏng. |
| [BUG-736](./BUG-736_reversal_issue_negative_sign.md) | **High** | AC-13, AC-04 · OPS-5 | `ReversalService.reverse()` đảo phiếu xuất: `source.baseQty` dương nên `l.baseQty = source.baseQty.negate()` post âm lần nữa → tồn W1 LOT 4 → 0 thay vì 8, ledger `REVERSAL -4`. Sửa dấu theo **chiều voucher inbound/outbound** (đảo phiếu xuất phải ghi bút toán `+qty`); sửa/giữ đúng check `ERR_REVERSAL_WOULD_NEGATIVE`; giữ đảo phiếu nhập đúng. | Test backend đảo phiếu xuất (tồn khôi phục 4 → 8, ledger `REVERSAL +4`) + regression đảo phiếu nhập + check chặn âm lịch sử; `mvn -f plugins/pom.xml -pl inventory test` trên PostgreSQL `openerp_test_s13_r4` + Redis thật. |

### 2.2. Web/UI — gói 2 `TASK-769` (11 bug; sau khi có handoff BE)

| Bug | Mức | AC/flow | Yêu cầu sửa cụ thể | Kiểm chứng bắt buộc |
| :--- | :---: | :--- | :--- | :--- |
| [BUG-731](./BUG-731_audit_before_after_raw_uuid_iso.md) | **High** | AC-17, AC-18, AC-22(P1) · ADM-9, OPS-1 | Audit detail screen render `detail.before_value`/`after_value` raw UUID/ISO; tab "Thay đổi trước/sau" của audit drawer render `event.before_value`/`after_value` raw. Mask UUID (`inventory.audit.id_hidden`) + format ngày `dd/MM/yyyy HH:mm` + format JSON/enum như `inventory-audit-json`; giữ F5 drawer (`?drawer=detail&id=83`), không đổi API. | Đối chiếu ảnh/JSON ADM-9 s4 + OPS-1 audit diff desktop + mobile: 0 raw UUID/ISO, nội dung before/after vẫn đọc được, F5 giữ drawer. |
| [BUG-732](./BUG-732_qc_stale_sum_error_blocks_next.md) | **High** | AC-09, AC-18 · OPS-1 | Receipt drawer `qcError()` ưu tiên cache `qcLineError` cũ trước khi tính live; `setRecord()` không xóa cache; `onStepChange()` đọc stale → lỗi tổng QC cũ dính, Next khóa tới F5. Tính live từ record hiện tại + clear cache khi record đổi. | OPS-1 s7 desktop (+ mobile nếu bổ sung): sửa `pass_qty=8` thì lỗi inline mất ngay, Next mở bước 2 confirm không cần F5; 0 `console.error`. |
| [BUG-734](./BUG-734_qc_confirm_extra_non_qc_line_409.md) (phần web) | **High** | AC-09, AC-18, AC-20 · OPS-1 | `qcPendingLines()` coi `qc_status` null/`''` là pending nên confirm loop gửi `POST /qc` thừa cho dòng non-QC sau khi phiếu đã `POSTED` → 409 + `console.error` + toast lỗi. Chỉ lọc `qc_status === 'PENDING'`; confirm loop chỉ gửi dòng pending; phối hợp contract backend mới (BE gói 1). | OPS-1 desktop + mobile: mọi `POST /qc` trả 200, phiếu `POSTED` đúng, 0 toast lỗi/0 `console.error` sau QC thành công (probe âm tính được phân loại riêng). |
| [BUG-735](./BUG-735_transfer_receive_validation_silent.md) | **High** | AC-11, AC-18, AC-20 · OPS-3, OPS-3b | Transfer receive validation ghi key `<lineId>:received_qty`/`<lineId>:damaged_qty`/`<lineId>:reason_code` nhưng template chỉ hiển thị general → Next chặn im lặng. Render lỗi inline đúng trường (hoặc map general có thông điệp i18n), focus lỗi đầu, giữ dữ liệu đã nhập. | OPS-3 s2 + OPS-3b s1 desktop + mobile: Next rỗng hiện lỗi inline bắt buộc; thiếu lý do hiện lỗi i18n tương ứng; dữ liệu giữ nguyên; 0 `console.error`. |
| [BUG-737](./BUG-737_dataview_columns_hide_reorder_not_applied.md) | **High** | AC-17 · ADM-10 | Data-view `tableColumns()` bỏ qua `hiddenColumns`/`columnOrder` → ẩn/đổi thứ tự cột chỉ ghi URL/localStorage, bảng không đổi. Áp dụng thật vào columns/header/cell; giữ actions ở cuối; reset/F5/Back/Forward đúng URL; giữ stable ID cột. | ADM-10 s2 desktop + mobile: `hiddenImmediate=true`, cột ẩn ngay và giữ sau F5; header order khớp `order=…`; reset trả mặc định; 0 `console.error`. |
| [BUG-738](./BUG-738_sku_duplicate_code_only_toast_no_inline.md) | Medium | AC-06, AC-18 · ADM-5 | Tạo SKU trùng mã 409 `INV_SKU_CODE_EXISTS` chỉ toast, không lỗi inline tại trường `sku_code`. Map `errors[].field=sku_code`/`INV_SKU_CODE_EXISTS` → inline error `sku_code` (component field-error chung), giữ dữ liệu, clear khi sửa; focus trường lỗi đầu. | ADM-5 s5 desktop + mobile: lỗi inline tại `sku_code`, giữ dữ liệu, có thể kèm toast. |
| [BUG-739](./BUG-739_reports_xnt_columns_not_sortable.md) | Medium | AC-17 · ADM-10 | Báo cáo XNT: cột `opening_qty`/`received_qty`/`issued_qty`/`closing_qty` (và cột số liệu liên quan) không sortable. Đánh dấu `sortable` + nối header sort → URL `sort=…&direction=…` + `aria-sort` + F5; client sort đúng field; giữ ID. | ADM-10 s7 desktop (+ mobile): click header đổi `aria-sort`/URL `sort=closing_qty&direction=…`, F5 giữ sort, thứ tự dòng đổi đúng. |
| [BUG-740](./BUG-740_escape_not_cancel_inline_confirm.md) | Medium | AC-18, AC-20 · ADM-12 | Esc không hủy confirm block inline (ví dụ confirm lưu policy vẫn mở). Ưu tiên Esc hủy confirm trước, không gọi API, giữ trang/giá trị chưa lưu, không vỡ Esc drawer/nav. | ADM-12 s5 desktop + mobile: `confirmAfterEsc=false`, trang còn, giá trị chưa lưu giữ, không có PUT; Esc drawer/nav vẫn hoạt động. |
| [BUG-741](./BUG-741_stocktake_scope_raw_i18n_key.md) | Medium | AC-12, AC-17, AC-18, AC-20 · OPS-4 | Stocktake drawer `scopeLabel()` trả raw key `inventory.stocktake.scope.FULL`. Dùng key i18n hiện có (`enum.inventory.scope_type.FULL`/`CYCLE` hoặc `inventory.stocktake.field.scope`); giữ parity 4 file i18n (và mirror public nếu đổi key). | OPS-4 các trạng thái DRAFT/COUNTING/REVIEWING/POSTED desktop + mobile: 0 raw key (`rawKeys=[]`), nhãn tiếng Việt có dấu đúng. |
| [BUG-742](./BUG-742_reverse_confirm_summary_raw_iso_date.md) | Medium | AC-13, AC-17, AC-18 · OPS-4/5 | Reverse drawer `confirmLines()` truyền `postingAt()` dạng ISO → confirm hiển thị `2026-12-18`. Format `dd/MM/yyyy` cho text hiển thị; payload gửi API giữ ISO. | OPS-5 s2/s3 + OPS-4 s8 confirm desktop + mobile: confirm hiển thị `dd/MM/yyyy`, `isoDates=[]` ở phần confirm, payload không đổi. |
| [BUG-743](./BUG-743_mobile_lot_tab_touch_target_33x40.md) | Low | AC-20 · ADM-5 s11 | Mobile tab lô `#inventory-lot-tab-lots` chỉ `33×40px` (<40px chiều rộng). Tăng `min-width`/padding để hitbox ≥40×40 bằng CSS class-based trong `plugins/inventory/web/src/styles.css` (**không dùng `#id` trong CSS**); không tràn ngang, không đổi nhãn/ID. | ADM-5 s11 mobile `390×844`: `touchUnder40=0` tại tab lô (và quét các màn mobile plugin-owned); không tràn ngang. |

> **Ghi chú phối hợp BUG-734:** bug gốc chung backend + web. Gói 1 `TASK-768` chốt contract state machine `IN_QC` → `POSTED` và ghi rõ trong handoff BE; gói 2 `TASK-769` cập nhật `qcPendingLines()`/confirm loop theo contract đó. Trạng thái bug chỉ chuyển `Fixed — chờ QA retest` khi cả hai phần được Dev bàn giao và QA xác nhận lại; không tự `Done`/`Verified`.

---

## 3. Ràng buộc thực thi (write scope & bất biến)

1. **Write scope Dev:** `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/**`, `plugins/inventory/src/test/**`, `plugins/inventory/web/src/**`; i18n 4 file plugin `plugins/inventory/web/src/i18n/{vi,en}.json` + `plugins/inventory/src/main/resources/META-INF/resources/i18n/{vi,en}.json` và mirror `src/frontend/web/public/i18n-inventory/{vi,en}.json` **chỉ** qua `node scripts/sync-inventory-i18n.mjs` nếu đổi key; cập nhật item/bug/handoff được giao.
2. **Không được sửa:** migration/DDL/entity schema (Flyway giữ `V12.12.0`, 79 file, **0 migration mới**); `src/backend/**`; `src/frontend/shared/**`; module khác; `.agents/**`; BA/CONF/design/guide/reading guide/`TR-S13-001`/`TP-S13-001`/`docs/project_management/**`; các file TASK/BUG ngoài phần được giao; không tạo `.spec.ts`; không thêm thư viện UI/test/dependency mới; không dùng `#id` trong CSS; không thêm dịch vụ nặng.
3. **Bất biến sản phẩm:** 100% i18n vi/en parity 4 file plugin (không raw key, không hardcode chuỗi, không emoji); stable ID ASCII `kebab-case` (selector QA bằng `#id`); không raw UUID/không ISO trên UI; 4 khuôn mẫu API; DTO `record` định kiểu (cấm `Map<String,Object>`); `ResponseKey`; 15 quyền hiệu lực, **không guard `inventory:stock:write` (legacy)**; route/drawer state sống qua F5/Back/Forward; touch mobile plugin-owned ≥40px; 0 `console.error` do app; 0 overflow.
4. **Môi trường & container:** chỉ **được rebuild/restart app container** `openerp-backend` / `openerp-web` khi thực sự cần (ghi baseline/thời điểm/lý do vào handoff); **tuyệt đối không chạm/restart/reset/xoá** `openerp-postgres-primary`, `openerp-redis`, DB `openerp`, volume; test backend dùng PostgreSQL `openerp_test_s13_r4` + Redis thật (`mvn -f plugins/pom.xml -pl inventory test`), cấm H2/mock DB.
5. **Build/test tối thiểu:** backend `mvn -f plugins/pom.xml -pl inventory test` (0 failures/0 errors/0 skipped) + `InventoryContractTest`; web `npm run inventory:ui:build` + `npm run web:build` EXIT 0; static invariants giữ (0 `.spec.ts`, 0 migration mới, 0 forbidden paths, parity 4 file, 0 `stock:write` guard); `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` sau khi cập nhật docs trong scope.
6. **Secret hygiene:** không ghi password/token/JWT/hash/secret vào docs/evidence/log/script deliverable; script/log/state mới đặt tại `.tmp/s13-rework4-fix1-*` (Dev) và `.tmp/s13-qa-rework4-retest1*` (QA), **không commit**; chỉ đọc credential fixture trong shell; không in giá trị.
7. **Git / writer:** không `git commit`/`git push`; single writer mỗi file tại một thời điểm; mỗi agent chỉ ghi đúng write scope; báo PM ngay nếu phát hiện blocker/sai lệch contract (không bịa input/approval).

---

## 4. Quy trình bàn giao (3 chặng tuần tự)

### 4.1. Chặng 1 — `sdlc-developer` backend (`TASK-768`)

- Sửa `BUG-733`, `BUG-734` (phần backend), `BUG-736` + bổ sung/điều chỉnh test backend trên PostgreSQL + Redis thật; đảm bảo contract state machine QC được ghi rõ.
- Build/package + test thật; chỉ rebuild/restart `openerp-backend` nếu cần (không chạm postgres/redis/volume); kiểm `/q/health/ready` 200.
- Cập nhật [TASK-768](./TASK-768_dev_backend_rework4.md) (thêm mục Triển khai Developer, version mới) và **BUG-733/734/736** (thêm mục Triển khai Developer; header trạng thái **`Fixed — chờ QA retest`**, **không** `Done`/`Verified`); tạo handoff `00_HANDOFF-S13-REWORK4-FIX1-BE.md` 0.1 (file, lệnh thật, test counts, contract QC, file đổi, giới hạn/chưa chạy, md5/container).
- **Điều kiện chuyển gói 2:** TASK-768 `In Review` + handoff BE 0.1 có đủ contract QC + test PASS thật.

### 4.2. Chặng 2 — `sdlc-developer` web/UI (`TASK-769`)

- Sau handoff BE, sửa **11 bug**: `BUG-731`, `BUG-732`, `BUG-734` (phần web), `BUG-735`, `BUG-737`, `BUG-738`, `BUG-739`, `BUG-740`, `BUG-741`, `BUG-742`, `BUG-743`; giữ parity i18n 4 file + mirror public nếu đổi key (`node scripts/sync-inventory-i18n.mjs`).
- `npm run inventory:ui:build` + `npm run web:build` EXIT 0; rebuild/restart chỉ `openerp-web` nếu cần; smoke nhanh `/apps/inventory` → `/settings/apps/inventory/home`; ghi rõ giới hạn.
- Cập nhật [TASK-769](./TASK-769_dev_web_ui_rework4.md) + các bug file web (731, 732, 734, 735, 737, 738, 739, 740, 741, 742, 743): thêm mục Triển khai Developer; header trạng thái **`Fixed — chờ QA retest`** (không `Done`/`Verified`); tạo handoff `00_HANDOFF-S13-REWORK4-FIX1-WEB.md` 0.1 (file đổi, build log, static self-check, giới hạn/chưa chạy).
- **Điều kiện chuyển QA:** cả `TASK-768` và `TASK-769` `In Review` + đủ hai handoff BE/WEB; PM xác nhận đủ input (không thay QA).

### 4.3. Chặng 3 — `sdlc-qa` retest (`TASK-770`)

- Retest **toàn bộ 13 bug** `BUG-731..743` trên Desktop `1440×1000` + Mobile `390×844` (Playwright emulation, selector `#id`, 0 `console.error` do app, overflow=0, 0 raw key/UUID/ISO, touch plugin-owned ≥40px); regression các AC ảnh hưởng: **06, 08, 09, 11, 12, 13, 17, 18, 20, 24** + các AC đã Pass trước đó nếu liên quan (01–05, 07, 10, 14, 16, 19).
- Chạy lại backend test (`mvn -f plugins/pom.xml -pl inventory test`, PostgreSQL/Redis thật) + static check + `check-docs.mjs`.
- Cập nhật **cùng một `TR-S13-001` canonical** từ **5.0 → 6.0** (giữ nguyên lịch sử 1.0–5.0 và §1–§12 lịch sử; thêm mục bản 6.0 với baseline/lệnh/kết quả thật, ảnh mới nhúng đủ); cập nhật các bug file `BUG-731..743` (kết quả retest/trạng thái trung thực) và `TASK-770`.
- Evidence mới chỉ trong `08_testing/evidence/rework4-2026-12-18/retest1/` — **không sửa/xoá 228 file cũ** của Rework 4; script/log mới tại `.tmp/s13-qa-rework4-retest1*` (không commit).
- **Không** tự ký `Done`/`Verified`/`Closed`/`Approved`/`PASS` khi còn `Critical`/`High`/`Fail` hoặc thiếu bằng chứng; nếu còn High/Fail → verdict **Fail**, PM không đóng; QA báo PM kết quả + danh sách item còn mở để PM quyết định bước tiếp (`TASK-771`/`REV-S13-005` chỉ mở sau khi QA retest đạt).
- **Ghi chú đối soát tài liệu (PM phát hiện khi kiểm độc lập):** evidence thật 228 file = 220 PNG + 8 dữ liệu; 220 ảnh nhúng đủ trong `TR 5.0 §12.4`; ảnh đúng viewport (156 Desktop `1440×1000`, 64 Mobile `390×844`); `admin/qa-admin-results.json#evidenceCounts` ghi 82 (62 desktop + 20 mobile) trong khi thực tế có 111 ảnh admin (84 desktop + 27 mobile), và `TR 5.0 §12.6` ghi "204 ảnh tham chiếu JSON + 16 extra snapshot" trong khi PM đếm 220 PNG đều được tham chiếu trong JSON flows. QA đối chiếu và ghi rõ con số đúng khi cập nhật bản 6.0 (không sửa lịch sử 5.0).

---

## 5. Tiêu chí chấp nhận fix round 1

1. **13/13 bug** `BUG-731..743` được QA retest **Pass** với bằng chứng Desktop + Mobile trong `TR-S13-001` 6.0 (hoặc trung thực ghi `Fail`/`Blocked` kèm lý do nếu chưa đạt; không Pass khống).
2. **0 bug `Critical`/`High` mở** (hiện có 7 High mới: `BUG-731..737`); 5 Medium + 1 Low được sửa cùng đợt hoặc ghi rõ nếu Fail/Deferred có owner/đích.
3. Các AC P0 từng Fail (`06, 08, 09, 11, 12, 13, 17, 18, 20, 24`) được kiểm lại và **Pass** khi đủ điều kiện; không hạ AC/không đổi `CONF-S13-004` 0.1.
4. Backend tests: **0 failures / 0 errors / 0 skipped** trên PostgreSQL + Redis thật; build web EXIT 0.
5. Static invariants giữ: **0 `.spec.ts`**, **0 migration mới** (Flyway `V12.12.0`), **0 forbidden paths** (không sửa shared/Core/module khác/`.agents`), i18n 4 file parity + mirror public, **0 guard `inventory:stock:write`**, 0 emoji, 0 raw key/UUID/ISO trên UI.
6. `check-docs.mjs docs/sprints/sprint_13_plugin_inventory` **0 lỗi** (EXIT 0).
7. **0 secret** trong evidence/docs mới.
8. Scope thay đổi chỉ trong allowed write scope; không commit/push; không reset/xoá DB/Redis/container postgres/redis/volume.
9. Khách hàng/reviewer độc lập vẫn **Pending**; PM gate `TASK-771`/`REV-S13-005` chưa mở ở bước này.

---

## 6. Mốc bàn giao & phản hồi

| Chặng / Owner | Deliverable bắt buộc | Điều kiện chuyển tiếp |
| :--- | :--- | :--- |
| 1 · `sdlc-developer` (`TASK-768`, BE) | Code + test `BUG-733`, `BUG-734` (BE), `BUG-736`; `TASK-768` In Review; bug files header `Fixed — chờ QA retest`; `00_HANDOFF-S13-REWORK4-FIX1-BE.md` 0.1 | `mvn -f plugins/pom.xml -pl inventory test` 0 fail/0 error/0 skip trên PG `openerp_test_s13_r4` + Redis thật; contract QC ghi rõ; `openerp-backend` healthy (nếu rebuild) |
| 2 · `sdlc-developer` (`TASK-769`, Web) | Code + build 11 bug web; `TASK-769` In Review; bug files web header `Fixed — chờ QA retest`; `00_HANDOFF-S13-REWORK4-FIX1-WEB.md` 0.1 | `inventory:ui:build` + `web:build` EXIT 0; parity 4 file i18n + mirror public; static self-check sạch; `openerp-web` healthy (nếu rebuild) |
| 3 · `sdlc-qa` (`TASK-770`, Retest) | `TR-S13-001` **6.0** (giữ lịch sử 1.0–5.0); bug files + `TASK-770` cập nhật; evidence `retest1/`; script/log `.tmp/s13-qa-rework4-retest1*` | 13/13 bug retest + regression AC + backend test + static + `check-docs` thật; verdict trung thực; không tự ký Done/Approved |
| 4 · `sdlc-pm` (`TASK-771` / `REV-S13-005` — chưa mở) | PM gate sau khi QA retest đạt: đối soát DoD, guide 2.0, `REV-S13-005` | Chỉ mở khi 0 Critical/High mở và đủ evidence; khách hàng/reviewer độc lập Pending |

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| `sdlc-developer` (`TASK-768` → `TASK-769`) | — | Pending | Nhận work order; thực thi backend trước, web sau; báo PM nếu blocker |
| `sdlc-qa` (`TASK-770`) | — | Pending | Nhận sau hai handoff Dev; retest 13 bug + regression, cập nhật `TR-S13-001` 6.0 |

---

## 7. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | `sdlc-pm` | Lập work order fix round 1 sau PM gate QA Rework 4 `TR-S13-001` 5.0 **Not Accepted — Fail**: 13 bug `BUG-731..743` (7 High + 5 Medium + 1 Low), tuần tự BE `TASK-768` → Web `TASK-769` → QA retest `TASK-770` (TR canonical 5.0 → 6.0, evidence `retest1/`), write scope/bất biến/secret hygiene, tiêu chí chấp nhận, phản hồi | **Issued — Ready for `sdlc-developer` và `sdlc-qa` retest** |
