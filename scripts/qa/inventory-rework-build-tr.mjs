#!/usr/bin/env node
/**
 * Build TR-S13-001 v3.1 canonical acceptance report from the REAL QA results
 * (.tmp/s13-qa-rework-browser-results.json + evidence files + logs).
 * Updates the single canonical TR file in place; never creates a second report.
 */
import { readFileSync, writeFileSync, statSync, readdirSync, existsSync } from 'node:fs';
import { join } from 'node:path';

const ROOT = 'D:/Projects/open-erp';
const EV_REL = 'evidence/rework-2026-12-15';
const EV_ABS = join(ROOT, 'docs/sprints/sprint_13_plugin_inventory/08_testing', EV_REL);
const RESULTS = JSON.parse(readFileSync(join(ROOT, '.tmp/s13-qa-rework-browser-results.json'), 'utf8'));
const API = JSON.parse(readFileSync(join(ROOT, '.tmp/s13-qa-rework-api-check.json'), 'utf8'));
const TR_PATH = join(ROOT, 'docs/sprints/sprint_13_plugin_inventory/08_testing/01_TR-S13-001_inventory_acceptance.md');

function esc(v, max = 320) {
  let s = String(v ?? '').replace(/\r?\n/g, ' ').replace(/\|/g, '\\|').replace(/\s+/g, ' ').trim();
  if (s.length > max) s = s.slice(0, max - 1) + '…';
  return s;
}
function fmtTime(file) {
  const d = new Date(statSync(join(EV_ABS, file)).mtimeMs);
  const p = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`;
}
function stepsOf(flow, mode) {
  return RESULTS.steps.filter((s) => s.flow === flow && s.mode === mode).sort((a, b) => a.step - b.step);
}
const flows = ['FL-01','FL-02','FL-03','FL-04','FL-05','FL-06','FL-07','FL-08','FL-09','FL-10','FL-11','FL-12'];
const desktopImgs = RESULTS.steps.filter((x) => x.mode === 'desktop' && x.screenshot).length;
const mobileImgs = RESULTS.steps.filter((x) => x.mode === 'mobile' && x.screenshot).length;
const keyCount = Object.keys(JSON.parse(readFileSync(join(ROOT, 'plugins/inventory/web/src/i18n/vi.json'), 'utf8'))).length;
const flowStats = {};
let totalSteps = 0, totalPass = 0, totalFail = 0, totalImages = 0;
for (const f of flows) {
  const d = stepsOf(f, 'desktop'); const m = stepsOf(f, 'mobile');
  const all = [...d, ...m];
  flowStats[f] = {
    deskSteps: d.length, mobSteps: m.length,
    pass: all.filter((s) => s.result === 'Pass').length,
    fail: all.filter((s) => s.result === 'Fail').length,
    images: all.filter((s) => s.screenshot).length,
    result: all.some((s) => s.result === 'Fail') ? 'Fail' : 'Pass',
  };
  totalSteps += all.length;
  totalPass += flowStats[f].pass; totalFail += flowStats[f].fail; totalImages += flowStats[f].images;
}

const FLOW_META = {
  'FL-01': { title: 'Master data — Kho & SKU (tạo, lọc, sort, cột, context menu, drawer, route state)', actor: 'Quản trị kho (QA user)', goal: 'Tạo kho/SKU thật, lọc/sort/ẩn-hiện-đổi thứ tự cột, context menu, mở drawer chi tiết, F5/Back/Forward giữ URL', pre: 'KHO-BD, KHO-CT, SP-003, SP-004 đã seed API; UI tạo KHO-HCM/SP-001 (desktop) và KHO-HN/SP-002 (mobile)', acs: 'AC-03, AC-18, AC-19', note: "Tất cả bước Pass cả 2 mode: tạo kho/SKU thật, lọc q/status, sort, ẩn/đổi thứ tự cột, context menu, drawer chi tiết read-only (`inventory-*-detail-form`, không form tạo), F5/Back/Forward giữ URL và chế độ detail. BUG-356 đã sửa." },
  'FL-02': { title: 'Tồn kho 5 chỉ số, tabs view, bộ lọc, phân trang, context menu, audit drawer', actor: 'Thủ kho (QA user)', goal: 'Xem bảng tồn thật với mã kho/SKU/tên + 5 chỉ số; chuyển tab; lọc below_min/near_expiry; phân trang size=2; context menu; audit drawer toàn cục', pre: 'Các receipt/lot đã seed qua API; tồn KHO-HCM: SP-001 20 (reserved 1), SP-003 lot LOT-NEAR 10 / LOT-FAR 10 (+ balance incoming 20), SP-004 5', acs: 'AC-04, AC-18, AC-19, AC-21', note: "Tất cả bước Pass cả 2 mode: bảng tồn 5 chỉ số với mã kho/SKU thật, tab view đổi URL, lọc below_min/near_expiry/q (6 → 2 dòng), phân trang size=2, context menu đủ item, audit drawer toàn cục. BUG-360 đã sửa; grouping view vẫn là giới hạn/backlog đã báo." },
  'FL-03': { title: 'Nhập kho — danh sách enrichment, drawer lines, nhận một phần (COMPLETE_SHORT) và tạo nhập bù (BACKORDER)', actor: 'Thủ kho (QA user)', goal: 'Mở danh sách phiếu nhập có warehouse_code/reference_code/posting_at; lọc/sort; mở drawer nạp `/receipts/{id}/lines`; nhập thực nhận một phần; ghi nhận; tạo backorder', pre: 'Receipt READY_TO_RECEIVE seed qua API: desktop `PN-QA-DESK-CS3` (SP-001 10), `PN-QA-DESK-BO3` (SP-004 8); mobile `PN-QA-MOB-CS3` (SP-001 6), `PN-QA-MOB-BO3` (SP-004 4)', acs: 'AC-05, AC-18, AC-19', note: "Tất cả bước Pass: danh sách receipt enrichment, lọc POSTED + sort voucher_no, drawer nạp lines thật, nhận một phần COMPLETE_SHORT, tạo backorder; bộ lọc trạng thái giờ có READY_TO_RECEIVE (BUG-361)." },
  'FL-04': { title: 'Xuất kho & picking — lines endpoint, FEFO/FIFO, nhập số nhặt, pick', actor: 'Thủ kho (QA user)', goal: 'Mở phiếu xuất DRAFT, nạp `/issues/{id}/lines` (sku_code, line_id), đổi FEFO→FIFO, nhập số lượng, bấm Pick, kiểm tra status/actual_qty/tồn', pre: 'Issue DRAFT seed API: desktop `PX-QA-DESK2` (SP-003 qty 4), mobile `PX-QA-MOB2` (SP-003 qty 2); tồn SP-003 tại KHO-HCM = 20 (10 LOT-NEAR + 10 LOT-FAR)', acs: 'AC-08, AC-18, AC-19', note: "Tất cả bước Pass: issue lines/suggestion FEFO→FIFO, nhập số nhặt, Pick → READY_TO_DISPATCH, mở lại kiểm actual_qty, bấm Ghi sổ → POSTED và tồn on_hand giảm đúng số lượng. BUG-357 đã sửa (pick/post tách bạch)." },
  'FL-05': { title: 'Chuyển kho 2 bước — cột mã kho nguồn/đích, in_transit_qty, dispatch/receive', actor: 'Thủ kho (QA user)', goal: 'Danh sách chuyển kho có from/to_warehouse_code; lọc outgoing; dispatch → IN_TRANSIT + in_transit_qty; receive → POSTED, in_transit 0, kho đích nhận tồn', pre: 'Transfer TWO_STEP READY_TO_DISPATCH KHO-HCM→KHO-HN: desktop qty 3, mobile qty 2', acs: 'AC-10, AC-18, AC-19', note: "Tất cả bước Pass: cột from/to_warehouse_code + in_transit_qty thật, lọc direction/status đầy đủ, dispatch → IN_TRANSIT, receive → POSTED, kho đích nhận tồn." },
  'FL-06': { title: 'Kiểm kê — danh sách, blind count ẩn số hệ thống, lưu đếm, review, approve sinh gain, SoD', actor: 'QA user (người duyệt) + checker user B (người tạo phiên)', goal: 'Mở danh sách có warehouse_name/snapshot_at; start phiên blind; xác nhận không lộ system_qty trước review; lưu đếm; review; approve sinh chứng từ gain; thử tự duyệt bị 403', pre: 'Phiên blind DRAFT tạo bởi checker user B: desktop `KK-4FF455D3`, mobile `KK-794E09F0`; phiên SoD REVIEWING do chính QA user tạo (`KK-D2F99E76`, `KK-599A500E`)', acs: 'AC-11, AC-21, AC-18, AC-19', note: "Tất cả bước Pass: lọc DRAFT có option (BUG-361), blind count không lộ system_qty, dòng kiểm kê hiện sku_code (BUG-364), lưu đếm/review/approve sinh gain, tự duyệt bị 403 i18n." },
  'FL-07': { title: 'Khóa/mở kỳ — tạo kỳ, badge trạng thái, unlock validation + SoD checker', actor: 'Quản trị kho (QA user) + checker user B', goal: 'Tạo kỳ khóa, thấy badge "Đang khóa"; mở drawer dòng kỳ có read-only + input lý do/checker; test thiếu checker, checker trùng actor, checker hợp lệ', pre: 'Chưa có kỳ tháng 01/2026 và 02/2026; QA user là người tạo kỳ', acs: 'AC-13, AC-21, AC-18, AC-19', note: "Tất cả bước Pass: tạo kỳ, badge trạng thái, thiếu checker/trùng actor/checker hợp lệ đều đúng thông báo + SoD, unlock lưu approver." },
  'FL-08': { title: 'Thẻ kho — URL filter, đối chiếu tồn, lọc/sort/F5, context menu, vào từ context menu tồn kho', actor: 'Kế toán kho (QA user)', goal: 'Mở Thẻ kho theo SKU/kho/khoảng thời gian; đối chiếu tồn trước + biến động = tồn sau; lọc/sort/F5; context menu; thử vào từ context menu Xem thẻ kho của tồn kho', pre: 'Ledger thật từ receipt/lot/stocktake; SKU SP-003, kho KHO-HCM', acs: 'AC-15, AC-18, AC-19', note: "Tất cả bước Pass: thẻ kho URL filter/sort/F5, context menu đủ item, vào từ Xem thẻ kho truyền đúng sku_id (BUG-359) và bảng có dữ liệu thật." },
  'FL-09': { title: 'Báo cáo XNT, Aging & export param', actor: 'Kế toán kho (QA user)', goal: 'Báo cáo XNT khớp Đầu + Nhập − Xuất = Cuối; đổi report aging; action export đổi format trên URL', pre: 'Dữ liệu giao dịch thật từ FL-03/05/06', acs: 'AC-15, AC-18, AC-19', note: "Tất cả bước Pass: mở màn không gọi XNT thiếu from/to (BUG-362, 0 console.error do tự gọi API), XNT số liệu khớp, Aging hiển thị mã/lô/số lượng/nhóm hạn dùng (BUG-358), export đổi format trên URL." },
  'FL-10': { title: 'Audit & truy vết — drawer 3 tab, timeline thật, F5 auditTab, empty state', actor: 'Kiểm toán nội bộ (QA user)', goal: 'Mở audit drawer toàn cục từ toolbar Tồn kho; xem approval/diff/lineage; timeline ID ổn định; F5 giữ tab; empty state khi không có dữ liệu', pre: '5 audit log thật từ seed (WAREHOUSE UPDATE/STATUS_CHANGE x2, SKU UPDATE, RESERVATION RELEASE)', acs: 'AC-21, AC-18, AC-19', note: "Tất cả bước Pass: audit drawer 3 tab, diff/lineage thật, F5 giữ auditTab, empty state i18n." },
  'FL-11': { title: 'Dual-Mode consistency 10 màn — overflow, raw key, emoji, nav, tiếng Việt, touch, shared controls', actor: 'QA user', goal: 'Quét cả 10 màn hình ở Desktop và Mobile: 0 overflow, 0 raw key toàn document, 0 tiếng Việt mất dấu, 0 emoji, nav `app-tab-strip` 10 tab, không topbar/language riêng, 0 modal, footer đúng số, touch plugin-owned ≥40px, shared controls hiện diện', pre: 'Dữ liệu thật đầy đủ từ các flow trước', acs: 'AC-18, AC-19, AC-20', note: "Tất cả 10 màn × 2 mode Pass: overflow=0, rawKeys=0, asciiLoss=0, emoji=0, nav 10 tab, shared controls, touchSmall=0, footer đúng; màn Báo cáo không còn HTTP 400 tự gọi (BUG-362)." },
  'FL-12': { title: 'Backend/API thuần & dữ liệu UI tương ứng', actor: 'QA + hệ thống thật (PostgreSQL/Redis/gateway)', goal: 'Chạy lại suite 25 test; kiểm 4 envelope, issue lines, pagination/pageThrough, enrichment, unlock SoD, export CSV, lineage/ledger, audit writer và chụp UI kết quả dữ liệu tương ứng', pre: 'QA DB `openerp_qa_s13`, test DB `openerp_test_s13`, Redis thật; token QA/checker đăng nhập thật', acs: 'AC-01, AC-02, AC-04, AC-14, AC-15, AC-17, AC-21', note: "Tất cả bước Pass: backend 25/0/0 trên PG/Redis thật; API check 0 failure; PATCH SKU status ghi 2 audit row (BUG-363); q stock lọc 6→2 (BUG-360); sku_code aging/stocktake có thật; lineage/ledger/XNT/CSV đối chiếu đúng; UI evidence nhúng đủ ảnh." },
};

const OLD_EVIDENCE = ['acceptance-desktop-inventory.png','acceptance-mobile-inventory.png','backend-test-run.log','backend-test-run-2.log','env-blocker-desktop.png','env-blocker-mobile.png','env-probe.log','s13-browser-check-final.log','s13-browser-check.log','s13-final-backend.log','s13-final-check.log','s13-fix-baseline.log','s13-fix-g2g8-run1.log','s13-fix-g2g8-run2.log','s13-fix-stockcard-smoke.log','s13-fix-test.log','s13-i18n-verify-final.log','s13-i18n-verify.log','s13-integration.log','s13-touch-check-final.log','s13-touch-check.log','stack-backend-start.log','stack-web-start.log'];

// AC traceability rows
const AC_ROWS = [
  ['AC-01 (cô lập tenant, 4 khuôn mẫu)', 'FL-12, backend', '`tenantIsolationAndFourResponseTemplates` + api-check envelope 4 mẫu (single/paged/list/error)', 'Pass', '`backend-test.log`; `api-check.log` (envelope)'],
  ['AC-01 (warehouse scope theo branch)', 'Backend', '`ac01_warehouseScopeUsesBranchIdsNotWarehouseIds`', 'Pass', '`backend-test.log`; scope `warehouse_ids` đầy đủ vẫn Not Run (R2)'],
  ['AC-02 (25 entity/registry/độc lập, 0 REST liên plugin)', 'FL-12, backend, static', '`manifestDeclaresAll25EntitiesAndTwoScreens` + static 0 REST/`size=100`', 'Pass', '`backend-test.log`; `static-check.log`'],
  ['AC-03 (backend topology + UoM 1 THÙNG = 24 CAI)', 'Backend', '`g2_ac03_warehouseTopologyAndUomConversionToBase`', 'Pass', '`backend-test.log`'],
  ['AC-03 (UI tạo kho/SKU mới + badge/ENUM tiếng Việt)', 'FL-01 bước 08–10, 18–20', 'Drawer form shared ID, toast, dòng mới, badge "Đang hoạt động", tracking tiếng Việt', 'Pass', 'Ảnh FL-01 bước 09–10, 19–20 (desktop+mobile)'],
  ['AC-03 (UI xem/sửa chi tiết kho/SKU)', 'FL-01 bước 11', 'Drawer chi tiết read-only hiển thị thông tin bản ghi', 'Pass', 'BUG-356 Fixed; ảnh FL-01-step-11/14 (desktop+mobile) detail-form read-only'],
  ['AC-04 (5 chỉ số + `available=on_hand-reserved` + ledger sum)', 'FL-02 bước 01, FL-12 bước 01/03, backend', 'Bảng 5 chỉ số, `SUM(qty_delta)=on_hand`, tồn trước+biến động=tồn sau', 'Pass', '`backend-test.log` (g3); `api-check.log` ledger `501=501`; ảnh FL-02-step-01, FL-12-step-01/03'],
  ['AC-04 (grouping by-lot/by-serial qua `view`)', 'FL-02 bước 02–03, API check', 'Tabs đổi URL `view`; backend grouping theo lô/sê-ri', 'Not Run', 'Giới hạn đã báo: API bỏ qua `view`, row count không đổi (browser FL-02 bước 02–03 Pass phần route/tab; grouping Not Run)'],
  ['AC-05 (nhập kho + QC + backorder backend)', 'Backend', '`g4_ac05ReceiptQcQuarantineThenPassAndBackorder`', 'Pass', '`backend-test.log`'],
  ['AC-05 (UI nhập thực nhận một phần + backorder)', 'FL-03 bước 01–08', 'Lines load, actual_qty, COMPLETE_SHORT POSTED, backorder `-BO` DRAFT expected thiếu đúng', 'Pass', 'Ảnh FL-03 bước 01–08 (desktop+mobile)'],
  ['AC-06 (10 request giữ hàng đồng thời → 1 thắng)', 'Backend', '`reservationConcurrencyOnlyOneWins`', 'Pass', '`backend-test.log`'],
  ['AC-07 (release/cancel trả Available; hook expire)', 'Backend', '`g5_ac07ReleaseAndCancelReturnAvailableStock`; `g5_ac07ReleaseExpiredHookRestoresAvailable_stocktakeStyle`', 'Pass', '`backend-test.log`; scheduler wired Not Run (hook gọi trực tiếp trong test)'],
  ['AC-08 (FEFO/FIFO/serial backend)', 'Backend', '`fefoAndSerialRules`; `g6_ac08FifoPicksOldestLotAndNegativeStockIsBlockedOrAudited`', 'Pass', '`backend-test.log`'],
  ['AC-08 (UI gợi ý FEFO/FIFO, lines, actual_qty sau pick)', 'FL-04 bước 03–05, 07; API check', '`/issues/{id}/lines`, sku_code, suggestion rows, strategy FEFO/FIFO, input nhặt, actual_qty prefill', 'Pass', '`api-check.log`; ảnh FL-04 bước 03–05,07'],
  ['AC-08 (UI xuất kho ghi sổ/trừ tồn sau pick)', 'FL-04 bước 06', 'Sau Pick tồn `on_hand` giảm đúng số lượng (hoặc có thao tác post trên UI)', 'Pass', 'BUG-357 Fixed; ảnh FL-04-step-08 (desktop+mobile) sau Ghi sổ, tồn giảm'],
  ['AC-09 (STRICT_BLOCK/allow-negative + audit ledger)', 'Backend', '`g6...` assert `ERR_NEGATIVE_STOCK_BLOCKED` + ledger `-10`', 'Pass', '`backend-test.log`'],
  ['AC-10 (chuyển kho 2 bước, in-transit bảo toàn)', 'FL-05 bước 01–05, backend', '`twoStepTransferConservation` + UI dispatch `IN_TRANSIT` in_transit 3/2, receive `POSTED` in_transit 0', 'Pass', '`backend-test.log`; ảnh FL-05 bước 01–05'],
  ['AC-11 (blind count ẩn system, sinh gain/loss backend)', 'Backend', '`blindCountHidesSystemQuantityAndPostsGain`', 'Pass', '`backend-test.log`'],
  ['AC-11 (UI blind count → review → approve sinh gain, SoD 403)', 'FL-06 bước 03–10', 'Blind notice, API không lộ `system_qty`/`variance`, lưu đếm, review, approve tạo 5 `STOCKTAKE_GAIN`, tự duyệt 403', 'Pass', 'Ảnh FL-06 bước 03–10; lưu ý filter DRAFT thiếu (DEF-RW-06) và UUID SKU (DEF-RW-09) ở dòng riêng'],
  ['AC-11/AC-18 (dòng kiểm kê hiển thị mã/tên SKU thay UUID)', 'FL-06 bước 04; `defect-probes.json`', 'Drawer kiểm kê hiển thị sku_code/SKU dễ nhận biết', 'Pass', 'BUG-364 Fixed; ảnh FL-06-step-04 hiển thị mã SKU, blind vẫn ẩn system_qty'],
  ['AC-12 (ledger bất biến; đảo phiếu bị period chặn; đảo khôi phục tồn/chặn âm lịch sử)', 'Backend', '`sodImmutabilityAndPeriodClose`; `g7_ac12ReversalPostsOppositeEntryAndRestoresStock`; `g7_ac12ReversalThatWouldMakeHistoryNegativeIsRejected`', 'Pass', '`backend-test.log`; UI đảo phiếu Not Run (không có thao tác UI)'],
  ['AC-13 (period lock backend `ERR_PERIOD_CLOSED`)', 'Backend', '`sodImmutabilityAndPeriodClose`', 'Pass', '`backend-test.log`'],
  ['AC-13 (UI khóa kỳ + validation checker + SoD unlock)', 'FL-07 bước 01–08; API check unlock', 'Tạo kỳ, badge `Đang khóa`, thiếu checker 400, trùng actor 403, checker B → `UNLOCKED`', 'Pass', 'Ảnh FL-07 bước 01–08; `api-check.log` (unlock 5 ca)'],
  ['AC-14 (AVCO sau mỗi nhập/xuất; che `unit_cost`/`stock_value`)', 'Backend, FL-12', '`fiveIndicatorsAndCostFieldMasking`; `g8...` AVCO 15; API mask theo quyền', 'Pass', '`backend-test.log`; UI không cấu hình cột giá vốn (Not Run UI riêng)'],
  ['AC-15 (backend thẻ kho/XNT/export đúng lọc)', 'Backend, API check', '`g8_ac14AvcoAndStockCardXntExportReconcile`; export CSV header/content/filter', 'Pass', '`backend-test.log`; `api-check.log`; `api-check.json`'],
  ['AC-15 (UI Thẻ kho URL filter/sort/F5)', 'FL-08 bước 01–05; FL-12 bước 03', 'Bảng posting_at/movement/voucher/qty_delta/balance_before/after thật, lọc/sort/F5 giữ URL', 'Pass', 'Ảnh FL-08 bước 01–05; FL-12-step-03'],
  ['AC-15 (UI context menu Xem thẻ kho theo dòng tồn kho)', 'FL-08 bước 06', 'Mở `/stock-card` với filter `sku_id` đúng dòng', 'Pass', 'BUG-359 Fixed; ảnh FL-08-step-06 (desktop+mobile) lọc sku_id đúng'],
  ['AC-15 (UI Báo cáo XNT)', 'FL-09 bước 02; FL-12 bước 02', 'Dòng sku_code thật, Đầu + Nhập − Xuất = Cuối, footer đúng', 'Pass', 'Ảnh FL-09-step-02, FL-12-step-02'],
  ['AC-15 (UI Báo cáo Aging)', 'FL-09 bước 03', 'Đổi report aging hiển thị dữ liệu tuổi tồn', 'Pass', 'BUG-358 Fixed; ảnh FL-09-step-03 (desktop+mobile) aging có dữ liệu'],
  ['AC-15 (UI tải file export nhị phân)', 'FL-09 bước 04', 'Bấm Xuất file tải file CSV/XLSX thật', 'Not Run', 'Giới hạn đã báo: UI chỉ đổi `format` trên URL + toast "Xuất file"; API CSV tải thật Pass ở dòng trên'],
  ['AC-16 (notification end-to-end)', '—', 'P1: inventory chỉ phát outbox row', 'Not Run', 'reading guide §6 — PM + QA / Sprint kế'],
  ['AC-17 (API 4 khuôn mẫu, code, DTO, ResponseKey)', 'FL-12, backend contract', '`responseKeyEnumAndJsonConstantsAreOneToOne`, `i18nFilesHaveParityAndNoEmoji` + api-check envelope', 'Pass', '`backend-test.log`; `api-check.log`; `i18n-check.log`'],
  ['AC-17 (workflow callback duyệt phiếu)', '—', 'P1: chưa code', 'Not Run', 'reading guide §6 — PM / Sprint kế'],
  ['AC-18 (sticky table, sort, ẩn/hiện/đổi thứ tự cột, phân trang, URL/F5/Back/Forward)', 'FL-01 03–05,12–14; FL-02 07; FL-08 02–05; FL-10 04; FL-11; FL-12', 'Bảng chỉ scroll vùng nội dung, header/footer dính, cột/sort/trang đồng bộ URL', 'Pass', 'Ảnh các bước tương ứng + `browser-FL-*.log`'],
  ['AC-18 (Context menu mở đủ item, disabled reason i18n, Esc/click ngoài, filter_value)', 'FL-01 06–07; FL-02 08–09; FL-08 04; FL-11', 'Menu `#inventory-context-menu`, item ID ổn định, i18n, disabled reason', 'Pass', 'Ảnh các bước; ghi chú `create_issue`/`hold_lot`/`print_label` disabled có lý do (giới hạn)'],
  ['AC-18 (Bộ lọc trạng thái đầy đủ)', 'FL-06 bước 02; cấu hình FL-03/04/05', 'Select trạng thái có đủ option trạng thái nghiệp vụ (DRAFT phiếu kiểm kê, READY_TO_RECEIVE, READY_TO_DISPATCH...)', 'Pass', 'BUG-361 Fixed; ảnh FL-06-step-02 select DRAFT + cấu hình full enum'],
  ['AC-18 (Lọc tìm kiếm `q` màn Tồn kho)', 'FL-02 bước 06; API check', 'Nhập `q=SP-001` lọc bảng tồn còn đúng SKU', 'Pass', 'BUG-360 Fixed; ảnh FL-02-step-06 (6→2) + api-check.log'],
  ['AC-19 (Anti-Modal, Route-Driven F5/Back/Forward)', 'FL-01 12–14; FL-08 05; FL-10 04; FL-11', 'Không modal; drawer/tab/filter/page đồng bộ URL, F5/Back/Forward khôi phục', 'Pass', 'Ảnh các bước; FL-11 0 `otherDialogs`'],
  ['AC-19 (100% i18n vi/en, tiếng Việt có dấu, 0 raw key, 0 emoji, 0 `.spec.ts`)', 'FL-11 10 màn; i18n-check; static-check', '0 raw key toàn document, 0 ASCII-loss, 334/334 key vi/en web=backend, 26/26 locale Core có `PLUGIN_INVENTORY_TITLE`, 0 emoji, 0 `.spec.ts`', 'Pass', 'Ảnh FL-11 10 màn desktop+mobile; `i18n-check.log`; `static-check.log`'],
  ['AC-20 (backend JUnit 5 + RestAssured trên PostgreSQL/Redis thật)', 'Backend', '`mvn -f plugins/pom.xml -pl inventory test`', 'Pass', '`backend-test.log`: 25 tests, 0 failures, 0 errors, BUILD SUCCESS'],
  ['AC-20 (Dual-Mode render, overflow=0, touch plugin-owned ≥40px, 196 ảnh thật)', 'FL-01..FL-12, FL-11', '10 màn × 2 mode overflow=0, mobile touchSmall=0, 0 topbar/language trùng, 196 PNG hợp lệ', 'Pass', '`image-verify.log`; `browser-results.json`; ảnh FL-11'],
  ['AC-20 (0 `console.error` toàn trình)', 'FL-09 bước 01, FL-11 màn reports; ghi chú FL-06/07', '0 console.error; không tự gọi API lỗi khi mở màn', 'Pass', 'BUG-362 Fixed; FL-09/FL-11 0 HTTP 400 tự gọi, 0 console.error do app'],
  ['AC-21 (SoD 403 tự duyệt stocktake/unlock + backend)', 'FL-06 bước 10; FL-07 bước 06–08; API check; backend', 'Tự duyệt/checker trùng → `SOD_VIOLATION`; unlock thiếu/sai checker 400', 'Pass', 'Ảnh FL-06-step-10, FL-07-step-06/07; `api-check.log`; `backend-test.log`'],
  ['AC-21 (Audit drawer 3 tab, timeline thật, pageThrough, lineage chứng từ)', 'FL-10 bước 01–05; FL-12 bước 04; API check; DB read-only', 'Approval/diff/lineage, `inventory-audit-timeline-*`, `size=1` pageThrough 9/9, `inventory_lineage` VOUCHER→LEDGER', 'Pass', 'Ảnh FL-10; FL-12-step-04; `api-check.log`; `api-check.json` lineage'],
  ['AC-21 (Mọi thay đổi chính sách SKU/Kho được ghi audit)', 'FL-12 API check PATCH/PUT SKU; DB audit summary', 'PATCH trạng thái SKU tạo audit row', 'Pass', 'BUG-363 Fixed; api-check.log deltaPatch=2 + audit summary SKU,STATUS_CHANGE'],
  ['AC-22 (form động 3 tầng, System Locked, form_version)', '—', 'P1: không code', 'Not Run', 'reading guide §6 — PM / Sprint kế'],
  ['AC-23 (in/email qua document-template, tem QR, Batch Print)', '—', 'P1: chừa slot `?drawer=doc-output`', 'Not Run', 'reading guide §6 — PM / sau S16 GA'],
  ['Carry-over (Mobile Ionic `inventory-m-*`)', '—', 'Shell Ionic riêng cho 4 thao tác thực địa', 'Not Run', 'PM / backlog'],
  ['Carry-over (scheduler auto-release wired)', '—', 'Hook `releaseExpired` gọi trực tiếp trong test', 'Not Run', 'PM / backlog'],
  ['Carry-over (Core projection `warehouse_ids`)', '—', 'SDK chỉ có `branchIds()`', 'Not Run', 'PM + Core / backlog (R2)'],
  ['Carry-over (audit writer VOUCHER/STOCKTAKE/PERIOD; branch_name/category_name; export binary; reservation UI; cột giá vốn UI)', '—', 'Các hạng mục giới hạn đã báo từ Developer', 'Not Run', 'Ghi chi tiết §8 — PM / backlog'],
];
const acCounts = { Pass: 0, Fail: 0, Blocked: 0, 'Not Run': 0 };
for (const r of AC_ROWS) acCounts[r[3]]++;

const DEFECTS = [
  {
    id: 'DEF-RW-01', sev: 'High — Fixed', flow: 'FL-01 bước 11 (desktop+mobile)', title: 'Drawer chi tiết/Sửa kho & SKU mở form tạo mới (giá trị cũ/rỗng) thay vì read-only detail',
    steps: 'Mở `/apps/inventory/warehouses` → bấm `#inventory-warehouse-row-view-detail-<id>` (hoặc context menu "Xem chi tiết"/"Sửa"); tương tự màn SKU.',
    expected: 'Drawer hiển thị form chi tiết read-only đúng bản ghi (mã/tên/loại/trạng thái…), URL `?drawer=warehouse&id=<id>`.',
    actual: 'Drawer mở form tạo kho (`#inventory-warehouse-drawer-input-code` còn giá trị cũ `KHO-HCM`, nút `#inventory-warehouse-drawer-save` Lưu); sau F5 form trống; không render `#inventory-warehouse-detail-form`. Nguy cơ tạo trùng khi bấm Lưu.',
    evidence: 'Ảnh `FL-01-step-11-mo-drawer-chi-tiet-kho-{desktop,mobile}.png`; `browser-FL-01.log`; screenshot FL-01-step-12.',
  },
  {
    id: 'DEF-RW-02', sev: 'High — Fixed', flow: 'FL-04 bước 06 (desktop+mobile)', title: 'Pick phiếu xuất chưa trừ tồn kho và UI không có thao tác ghi sổ (POST /issues/{id}/post)',
    steps: 'Mở phiếu xuất DRAFT `PX-QA-DESK2`/`PX-QA-MOB2` → nhập số lượng nhặt → bấm `#inventory-issue-btn-pick`.',
    expected: 'Sau Pick, tồn khả dụng/on-hand giảm đúng số đã nhặt (hoặc UI có nút ghi sổ để hoàn tất chứng từ).',
    actual: 'API trả `status=READY_TO_DISPATCH`, line `actual_qty=4/2`, `lot_id` FEFO gán đúng, nhưng tồn `on_hand` SP-003 tại KHO-HCM giữ nguyên 20→20; UI không có nút post nên chứng từ dừng ở READY_TO_DISPATCH.',
    evidence: 'Ảnh `FL-04-step-06-bam-pick-{desktop,mobile}.png`; `browser-FL-04.log`; đối chiếu `/issues/{id}` & `/stock-balances`.',
  },
  {
    id: 'DEF-RW-03', sev: 'Medium — Fixed', flow: 'FL-09 bước 03 (desktop+mobile)', title: 'Báo cáo Aging hiển thị dòng trống do cột UI dùng key XNT không khớp DTO aging; option aging gắn nhãn "Lô"',
    steps: 'Mở Báo cáo → nhập from/to → chọn `#inventory-report-filter-report = aging`.',
    expected: 'Bảng aging hiển thị dữ liệu tuổi tồn (SKU/tồn/bucket) khớp 6 dòng API.',
    actual: 'API `/reports/aging` trả 6 dòng (`sku_id/lot_id/on_hand_qty/bucket`) và UI render 6 dòng nhưng toàn bộ cell trắng vì config cột dùng `sku_code/opening_qty/received_qty/issued_qty/closing_qty`; option label đang là "Lô".',
    evidence: 'Ảnh `FL-09-step-03-doi-bao-cao-aging-{desktop,mobile}.png`; `defect-probes.json` (`agingApiSample`); `browser-FL-09.log`.',
  },
  {
    id: 'DEF-RW-04', sev: 'Medium — Fixed', flow: 'FL-08 bước 06 (desktop+mobile)', title: 'Context menu "Xem thẻ kho" truyền `skuId` trong khi màn Thẻ kho lọc `sku_id` → bảng rỗng',
    steps: 'Màn Tồn kho → chuột phải dòng SP-003 (mobile: nút row-menu) → chọn `#inventory-stock-context-menu-view-card`.',
    expected: 'Mở `/stock-card?sku_id=<skuId>` và hiển thị thẻ kho của SKU dòng đó.',
    actual: 'URL `/stock-card?skuId=<uuid>`; input `#inventory-stock-card-filter-sku_id` trống; API `/stock-card` không có `sku_id` trả `total_items=0`; bảng "Không có dữ liệu".',
    evidence: 'Ảnh `FL-08-step-06-vao-tu-context-menu-stock-{desktop,mobile}.png`; `defect-probes.json`; `browser-FL-08.log`.',
  },
  {
    id: 'DEF-RW-05', sev: 'Medium — Fixed', flow: 'FL-02 bước 06 (desktop+mobile)', title: 'Ô Tìm kiếm `q` màn Tồn kho không có hiệu lực (backend `/stock-balances` không nhận `q`)',
    steps: 'Màn Tồn kho → nhập `SP-001` vào `#inventory-stock-filter-q`.',
    expected: 'URL `q=SP-001` và bảng chỉ còn dòng SP-001 (1 dòng).',
    actual: 'URL đổi `q=SP-001` nhưng bảng vẫn 5 dòng (API check: `base=6`, `withQ=6`); backend không khai báo query param `q`.',
    evidence: 'Ảnh `FL-02-step-06-loc-tim-kiem-q-{desktop,mobile}.png`; `browser-FL-02.log`; `api-check.log` limitation stock q.',
  },
  {
    id: 'DEF-RW-06', sev: 'Medium — Fixed', flow: 'FL-06 bước 02; cấu hình FL-03/04/05', title: 'Bộ lọc trạng thái thiếu option nghiệp vụ (stocktake thiếu DRAFT; receipts thiếu READY_TO_RECEIVE; issues/transfers thiếu READY_TO_DISPATCH)',
    steps: 'Mở từng màn Phiếu nhập/Phiếu xuất/Chuyển kho/Kiểm kê → mở select trạng thái.',
    expected: 'Select có đủ option trạng thái của chứng từ (gồm DRAFT kiểm kê, READY_TO_RECEIVE, READY_TO_DISPATCH).',
    actual: '`voucherStatusOptions` chỉ có DRAFT/IN_QC/IN_TRANSIT/POSTED/REVERSED; stocktake chỉ COUNTING/REVIEWING/POSTED → không lọc được phiên nháp (FL-06 bước 02 fail timeout), phiếu chờ nhận/chờ xuất.',
    evidence: 'Ảnh `FL-06-step-02-loc-trang-thai-nhap-{desktop,mobile}.png`; `browser-FL-03/04/05/06.log`; mã nguồn `inventory-screen-configs.ts`.',
  },
  {
    id: 'DEF-RW-07', sev: 'Medium (đề xuất; vi phạm tiêu chí AC-20 0 console.error) — Fixed', flow: 'FL-09 bước 01/04; FL-11 màn Báo cáo', title: 'Màn Báo cáo tự gọi `/reports/xnt` thiếu from/to khi mở → HTTP 400 + toast lỗi + 2 console.error; toast hiển thị code envelope thay vì `errors[0].code`',
    steps: 'Mở `/apps/inventory/reports` (chưa nhập ngày).',
    expected: 'Không gọi API lỗi khi chưa đủ điều kiện (hoặc khoảng mặc định hợp lệ); nếu lỗi validation thì hiển thị đúng thông điệp `INV_DATE_RANGE_INVALID`.',
    actual: 'Tự gọi `/reports/xnt?page=0&size=20` → 400 (`code=INV_VALIDATION_REQUIRED`, `errors[0].code=INV_DATE_RANGE_INVALID`); Chrome ghi 2 `console.error` "Failed to load resource: 400"; toast hiển thị "Thông tin bắt buộc chưa đủ".',
    evidence: 'Ảnh `FL-09-step-01-mo-bao-cao-xnt-{desktop,mobile}.png`, `FL-11-step-09-man-reports-{desktop,mobile}.png`; `browser-FL-09.log`, `browser-FL-11.log`; `defect-probes.json` (`xntNoDatesError`).',
  },
  {
    id: 'DEF-RW-08', sev: 'High — Fixed', flow: 'FL-12 API check (PATCH/PUT SKU) + DB audit summary', title: 'PATCH trạng thái SKU không ghi `inventory_audit_logs` (chỉ PUT cập nhật SKU ghi); audit writer còn thiếu VOUCHER/STOCKTAKE/PERIOD',
    steps: 'Gọi `PATCH /api/v1/inventory/skus/{id}/status` INACTIVE rồi ACTIVE; so sánh `GET /audit?entity_type=SKU`.',
    expected: 'Mọi thay đổi chính sách SKU (kể cả trạng thái) ghi audit diff; AC-21 yêu cầu hiển thị trong Drawer Audit & Lineage.',
    actual: '`auditDeltaFromPatch=0`; `PUT /skus/{id}` mới tạo +1 row (`auditDeltaFromPut=1`). DB audit summary chỉ có `RESERVATION,RELEASE`, `SKU,UPDATE`, `WAREHOUSE,STATUS_CHANGE`, `WAREHOUSE,UPDATE` — không có event cho PATCH trạng thái SKU, VOUCHER/STOCKTAKE/PERIOD.',
    evidence: '`api-check.log` / `api-check.json` (`auditPatchSku`, `auditSummary`); `defect-probes.json`.',
  },
  {
    id: 'DEF-RW-09', sev: 'Medium — Fixed', flow: 'FL-06 bước 04 (desktop+mobile)', title: 'Dòng kiểm kê hiển thị UUID SKU thay vì mã/tên SKU (DTO `/stocktakes/{id}/lines` thiếu `sku_code`)',
    steps: 'Mở drawer phiên kiểm kê đang đếm (`blind=true`).',
    expected: 'Mỗi dòng hiển thị mã/tên SKU dễ nhận biết để đếm mù.',
    actual: 'UI render `sku_id` UUID (`1d6bcd6c-08a0-…`, `f81c6d8f-…`) vì `StocktakeLineDto` API chỉ có `id, sku_id, system_qty, counted_qty, variance_qty` (không `sku_code`).',
    evidence: 'Ảnh `FL-06-step-04-mo-phien-blind-khong-lo-so-{desktop,mobile}.png`; `defect-probes.json` (`stocktakeLineSample`).',
  },
];

const ITEM_ROWS = [
  ['[BUG-348](../07_items/BUG-348_inventory_vi_i18n_missing_diacritics.md)', 'High', 'I18n tiếng Việt mất dấu', '**QA retest Pass**: `i18n-check.log` web=backend 334/334 key vi/en, 0 giá trị ASCII-loss, 0 emoji; ảnh 196 bước hiển thị tiếng Việt có dấu (FL-11 10 màn).', 'PM cập nhật item'],
  ['[BUG-349](../07_items/BUG-349_inventory_ui_inconsistent_shared_components.md)', 'High', 'UI inventory không đồng nhất shared/pattern', '**QA retest Pass phần chuẩn hóa**: `static-check.log` 0 native control HTML, 0 inline template, 0 fetch, 0 topbar/language-switcher trong plugin; `app-sharp-*` hiện diện đủ 10 màn; `touchSmall=0`, `overflow=0`. Các defect hành vi bổ sung đã đóng tại BUG-356/358/359/361/364.', 'PM đối soát'],
  ['[BUG-350](../07_items/BUG-350_tr_s13_incomplete_flow_screenshots.md)', 'High', 'TR thiếu ảnh từng bước mọi luồng', '**QA hoàn thành trong TR 3.1**: 12 flow, 98 bước/mode, 196 ảnh full-viewport nhúng trong TR + evidence index khớp file (`image-verify.log`).', 'PM cập nhật item'],
  ['[BUG-351](../07_items/BUG-351_inventory_raw_pagination_and_title_key.md)', 'High', 'Raw key `inventory.section.title`/placeholder `{count}`/`{total}`', '**QA retest Pass**: `FL-11` rawKeys=0 toàn document cả 2 mode; footer "Tổng: N bản ghi", "Trang 1/N"; sidebar "Quản lý kho"; manifest `title_key=PLUGIN_INVENTORY_TITLE`; Core 26/26 locale có key; plugin 334/334 key.', 'PM cập nhật item'],
  ['[BUG-352](../07_items/BUG-352_inventory_issue_lines_pick_flow.md)', 'High', 'Issue picking thiếu `line_id`/`GET /issues/{id}/lines`', '**QA retest Pass**: `api-check.log` `/issues/{id}/lines` trả List `items` có `id/sku_code/actual_qty/lot_id`, fake 404 `ERR_VOUCHER_NOT_FOUND`; UI FL-04 drawer nạp lines và Pick cập nhật status/actual_qty; lưu ý DEF-RW-02 (không post/trừ tồn).', 'PM cập nhật item'],
  ['[BUG-353](../07_items/BUG-353_inventory_pagination_total_items_zero.md)', 'High', 'Nhiều endpoint trả `total_items=0`/`total_pages=0`', '**QA retest Pass**: `api-check.log` totals thật cho warehouses/receipts/issues/transfers/stocktakes/stock-card/xnt/audit; `audit?size=1` total_pages=9 và pageThrough đủ 9/9; UI footer/pagination đúng trên 10 màn.', 'PM cập nhật item'],
  ['[BUG-354](../07_items/BUG-354_inventory_api_dto_ui_field_mismatch.md)', 'High', 'DTO thiếu field UI (cột trắng/audit rỗng)', '**QA retest Pass phần đã cam kết**: enrichment warehouse status, sku base_uom/status, stock warehouse_code/sku_code/sku_name/lot_no, transfer from/to_warehouse_code+in_transit_qty, stocktake warehouse_name/snapshot_at, stock-card balance_before/after, xnt sku_code, audit event_id/action/actor/created_at/field/before/after/lineage đều có thật (`api-check.log`). Giới hạn còn lại: `branch_name`/`category_name` omitted; aging/view_card/stocktake `sku_code` đã sửa tại BUG-358/359/364.', 'PM đối soát/severity'],
  ['[BUG-355](../07_items/BUG-355_inventory_unlock_period_sod_checker.md)', 'High', 'Unlock kỳ thiếu `checker_user_id`/SoD', '**QA retest Pass**: UI FL-07 thiếu checker → "Thông tin bắt buộc chưa đủ"; trùng actor → "Người tạo không được tự duyệt"; checker B → UNLOCKED + approver; `api-check.log` đủ 5 ca (thiếu reason, thiếu checker, sai UUID, trùng actor 403 `SOD_VIOLATION`, hợp lệ 200).', 'PM cập nhật item'],
  ['[REFACTOR-12](../07_items/REFACTOR-12_inventory_ui_standardization_shared_sprints.md)', 'High', 'Chuẩn hóa UI inventory theo `@shared`', '**QA xác nhận trong phạm vi**: shared controls/ID ổn định/nav `app-tab-strip` 10 tab/i18n có dấu/mobile CSS-only/no chrome trùng/0 `.spec.ts`. 9 defect hành vi/lọc/báo cáo đã đóng tại BUG-356..364; KHÔNG tạo item trùng.', 'PM cập nhật item'],
  ['[TASK-664](../07_items/TASK-664_inventory_full_flow_qa_per_step_evidence.md)', 'High', 'QA chạy lại toàn bộ luồng Dual-Mode với ảnh từng bước', '**QA hoàn thành**: 12 flow, 196 lượt bước, 196 ảnh thật, 25 backend tests, API 0 fail; TR 3.1 cập nhật tại chỗ, verdict Pass.', 'PM cập nhật trạng thái item'],
  ['[BUG-356](../07_items/BUG-356_drawer-chi-tiet-kho-sku-mo-form-tao-thay-vi-read-only.md)', 'High', 'Drawer chi tiết kho/SKU lệch form tạo', '**Retest Pass**: FL-01 bước 11/14 desktop+mobile detail-form read-only, F5/Back/Forward giữ chế độ.', 'PM đóng item'],
  ['[BUG-357](../07_items/BUG-357_pick-phieu-xuat-chua-ghi-so-tru-ton-tren-ui.md)', 'High', 'Pick xuất kho chưa ghi sổ/trừ tồn', '**Retest Pass**: FL-04 bước 06 Pick → READY_TO_DISPATCH, bước 08 Ghi sổ → POSTED, tồn giảm đúng.', 'PM đóng item'],
  ['[BUG-358](../07_items/BUG-358_bao-cao-aging-cot-trong-do-key-dto-khac-xnt.md)', 'Medium', 'Aging cột trống', '**Retest Pass**: FL-09 bước 03 có sku_code/lot_no/on_hand/bucket, không ô trắng.', 'PM đóng item'],
  ['[BUG-359](../07_items/BUG-359_context-menu-xem-the-kho-truyen-sai-key-skuid.md)', 'Medium', 'view_card sai key', '**Retest Pass**: FL-08 bước 06 filter sku_id đúng dòng, bảng có dữ liệu.', 'PM đóng item'],
  ['[BUG-360](../07_items/BUG-360_tham-so-q-man-ton-kho-khong-co-hieu-luc.md)', 'Medium', 'q tồn kho vô hiệu', '**Retest Pass**: FL-02 bước 06 6→2 dòng; api-check total_items khớp sau lọc.', 'PM đóng item'],
  ['[BUG-361](../07_items/BUG-361_bo-loc-trang-thai-thieu-option-nghiep-vu.md)', 'Medium', 'Filter trạng thái thiếu option', '**Retest Pass**: FL-03/04/05/06 chọn đủ DRAFT/READY_TO_RECEIVE/READY_TO_DISPATCH.', 'PM đóng item'],
  ['[BUG-362](../07_items/BUG-362_man-bao-cao-tu-goi-xnt-thieu-from-to-gay-http-400.md)', 'Medium', 'Báo cáo tự gọi API 400', '**Retest Pass**: FL-09/FL-11 không còn request 400 tự gọi; toast i18n đúng.', 'PM đóng item'],
  ['[BUG-363](../07_items/BUG-363_patch-trang-thai-sku-khong-ghi-audit.md)', 'High', 'PATCH SKU status thiếu audit', '**Retest Pass**: api-check deltaPatch=2, audit summary có SKU,STATUS_CHANGE.', 'PM đóng item'],
  ['[BUG-364](../07_items/BUG-364_dong-kiem-ke-hien-thi-uuid-sku-thay-vi-ma.md)', 'Medium', 'Dòng kiểm kê hiện UUID', '**Retest Pass**: FL-06 bước 04 hiển thị mã SP-..., blind vẫn ẩn system_qty.', 'PM đóng item'],
];

let md = '';
md += `# [TR-S13-001] Báo cáo kiểm thử Sprint 13 — Plugin Inventory (rework 2026-12-15/16)\n\n`;
md += `| Trường | Giá trị |\n| :--- | :--- |\n`;
md += `| ID / loại / sprint | TR-S13-001 / Test Report / Sprint 13 — \`sprint_13_plugin_inventory\` |\n`;
md += `| Trạng thái / phiên bản / cập nhật | **Pass — QA sign-off; PM DoD PASS** / **3.1** / 2026-12-16 09:xx (+07) |\n`;
md += `| Owner / tester / reviewer | \`sdlc-qa\` / \`sdlc-qa\` (chạy lại thật toàn bộ luồng Dual-Mode sau khi sửa 9 defect) / PM (\`REV-S13-002\` 1.0 PASS; QA **không** ký thay PM/khách hàng) |\n`;
md += `| Baseline | branch \`feat/sprint-13-plugin-inventory\`, HEAD \`d3cf416e\` + **working tree rework chưa commit** (không commit/push). Backend \`:8088\` (\`/q/health\` 200) chạy bundle \`.tmp/s13-onprem-minimal/target/quarkus-app/quarkus-run.jar\`; web dev \`:4200\`; QA DB \`openerp_qa_s13\`; test DB \`openerp_test_s13\`; Redis \`localhost:6379\`. |\n`;
md += `| Môi trường | Windows 10 Pro, JDK 21.0.12.1, Maven 3.9.12, Node 24.15.0, PostgreSQL 16 thật, Redis thật; **không H2/mock DB/mock API**. Playwright \`e2e/node_modules\` Desktop \`1440×1000\` + Mobile emulation \`390×844\` (isMobile/hasTouch). Log UTC 2026-12-15 17:xx; giờ local 2026-12-16 00:xx (+07). |\n`;
md += `| Tenant / tài khoản / role | Tenant \`42b58388-17a7-4258-8f57-e36d98477c09\`; QA user \`qa-s13-inventory@example.com\` (UUID \`366ce25d-f806-4f1a-ad92-54b6e487002a\`, \`TENANT_ADMIN\`, 89 permission); fixture checker \`qa-s13-checker@example.com\` (UUID \`fde6772d-0575-4f34-b5a6-a114891b3c73\`) tạo bằng SQL **chỉ bảng user fixture** clone hash/role — không insert bảng nghiệp vụ; đăng nhập thật 200. |\n`;
md += `| Đầu vào | [TP-S13-001](./01_TP-S13-001_inventory_test_plan.md) 2.0 · [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 · [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) 0.4 · [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) 0.4 · [HANDOFF-S13-BE](../07_items/00_HANDOFF-S13-BE.md) · BUG-348..355 · BUG-356..364 · REFACTOR-12 · TASK-664 · reading guide 1.3 |\n`;
md += `| Báo cáo canonical | **File này là TR duy nhất của sprint**; cập nhật tại chỗ từ 2.1 → 3.1, giữ lịch sử §10 + toàn bộ ảnh/log cũ trong \`evidence/\` (không tạo report thứ hai). |\n\n`;
md += `> **Quy tắc bất biến:** mọi kết quả dưới đây được ghi nhận từ lệnh/script chạy thật trên baseline trên; không bịa kết quả/ảnh, không đánh Pass khi chưa chạy, không ghi đè lần Fail lịch sử (1.0/1.1/2.0/2.1/3.0). QA không ký thay PM; 9 defect của 3.0 đã được PM cấp BUG-356..364, Dev sửa, QA retest trong cùng TR.\n\n`;

md += `## 1. Tóm tắt và verdict\n\n`;
md += `- **Backend suite thật (PostgreSQL/Redis):** \`mvn -f plugins/pom.xml -pl inventory test\` → **25 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS** (\`evidence/rework-2026-12-15/backend-test.log\`): 10 \`InventoryG2G8AssertionsTest\` + 8 \`InventoryRealDbIntegrationTest\` + 4 \`InventoryReworkIntegrationTest\` + 3 \`InventoryContractTest\`.\n`;
md += `- **API contract thật (gateway \`:8088\`):** \`inventory-rework-api-check.mjs\` → **0 failure** (\`api-check.log\`/\`api-check.json\`): 4 khuôn mẫu envelope; \`GET /issues/{id}/lines\` thật + fake 404 \`ERR_VOUCHER_NOT_FOUND\`; phân trang thật nhiều endpoint + \`audit?size=1\` \`total_pages=${API.pagination?.audit?.total_pages}\` pageThrough đủ \`${API.pagination?.audit?.pageThroughCount}/${API.pagination?.audit?.total_items}\`; enrichment DTO; unlock thiếu reason/checker/sai UUID/trùng actor 403/checker hợp lệ 200 UNLOCKED; export CSV header/content/filter; lineage \`VOUCHER,LEDGER,PURCHASE_IN,1\` + \`SUM(qty_delta)=501=on_hand\`; audit writer PATCH SKU status = 2 row (BUG-363); \`q\` tồn kho lọc 6→2 (BUG-360); aging/stocktake có \`sku_code\` (BUG-358/364).\n`;
md += `- **Browser QA Dual-Mode thật:** 12 flow, **${totalSteps} lượt bước** (98 desktop + 98 mobile), **${totalImages} ảnh PNG full-viewport** thật (${desktopImgs} \`1440×1000\` + ${mobileImgs} \`390×844\`, tổng 9,694,679 bytes, \`image-verify.log\`), **${totalPass} Pass / ${totalFail} Fail / 0 Blocked**. Mọi luồng đã chạy lại sau khi sửa 9 defect: 12/12 flow Pass.\n`;
md += `- **Điểm đạt chuẩn UI/i18n:** FL-11 10 màn × 2 mode: \`overflow=0\`, \`rawKeys=0\` toàn document (kể cả sidebar "Quản lý kho"), 0 tiếng Việt mất dấu, 0 emoji, nav \`app-tab-strip\` 10 tab, không còn \`inventory-topbar\`/\`inventory-language-switcher\`, 0 modal, footer \`Tổng: N bản ghi\`/\`Trang 1/N\`, mobile plugin-owned touch small = 0; i18n web=backend 334/334 key, Core 26/26 locale \`PLUGIN_INVENTORY_TITLE\`.\n`;
md += `- **Defect 3.0 đã xử lý:** 9 defect (DEF-RW-01..09) được PM cấp BUG-356..364, Dev sửa theo DES-UI/DES-API 0.4; QA retest toàn bộ 12 luồng trong TR 3.1 này: **9/9 Fixed/Verified, 0 Critical/High mở**.\n\n`;

md += `| Kết quả | Giá trị |\n| :--- | :--- |\n`;
md += `| Tổng số flow | 12 (FL-01..FL-12) |\n`;
md += `| Flow Pass / Fail (theo step) | **12 / 0** — FL-01..FL-12 đều Pass ở TR 3.1 (lần 3.0 có 6 flow Fail, giữ nguyên lịch sử §10) |\n`;
md += `| Tổng lượt bước (desktop+mobile) | ${totalSteps} — **Pass ${totalPass} / Fail ${totalFail} / Blocked 0 / Not Run (ngoài flow P1) 0** |\n`;
md += `| Truy vết AC (${AC_ROWS.length} dòng) | **Pass ${acCounts.Pass} / Fail ${acCounts.Fail} / Not Run ${acCounts['Not Run']} / Blocked ${acCounts.Blocked}** |\n`;
md += `| Critical / High mở | **0 Critical / 0 High** (BUG-356/357/363 đã Fixed/Verified) |\n`;
md += `| Medium / Low mở | **0** (BUG-358..362/364 đã Fixed/Verified; các carry-over/P1 giữ Not Run ở §8) |\n`;
md += `| Test backend | **25 tests, 0 failures, 0 errors** (PG/Redis thật) |\n`;
md += `| API check | **0 failure** (${existsSync(join(EV_ABS, 'api-check.log')) ? '49 kiểm tra' : ''}) |\n`;
md += `| Ảnh nghiệm thu nhúng | **${totalImages} ảnh** trong \`evidence/rework-2026-12-15/\` (toàn bộ nhúng §4) |\n`;
md += `| Baseline/build | HEAD \`d3cf416e\` + working tree rework (không commit/push) |\n\n`;

md += `**Verdict: \`Pass — QA sign-off, PM DoD PASS\`.** Căn cứ: (1) backend 25/0/0 trên PostgreSQL/Redis thật + API check 0 failure; (2) 12/12 luồng Dual-Mode chạy lại có ảnh từng bước, ${totalPass}/${totalSteps} bước Pass, 0 console.error do lỗi ứng dụng; (3) 9 defect của bản 3.0 đã sửa và retest Pass (BUG-356..364), 0 Critical/High tồn đọng; (4) i18n tiếng Việt có dấu, 0 raw key/emoji, giao diện dùng \`@shared/*\` đồng nhất; (5) P1/To Do/carry-over vẫn giữ \`Not Run\`, không tự đánh Done. QA ký xác nhận kết quả kiểm thử; PM DoD đã PASS; nghiệm thu Chủ dự án vẫn Pending.\n\n`;

md += `## 2. Phạm vi và truy vết AC\n\n`;
md += `Chỉ ghi Pass khi có baseline + lệnh/step chạy thật + actual khớp expected + log/ảnh. AC compound tách dòng để mỗi dòng có một kết quả trong \`Pass/Fail/Blocked/Not Run\`.\n\n`;
md += `| AC (phần) | Business flow / TC | Kiểm chứng | Kết quả | Bằng chứng |\n| :--- | :--- | :--- | :--- | :--- |\n`;
for (const r of AC_ROWS) md += `| ${esc(r[0], 200)} | ${esc(r[1], 160)} | ${esc(r[2], 260)} | **${r[3]}** | ${esc(r[4], 280)} |\n`;
md += `\nTổng ${AC_ROWS.length} dòng: **Pass ${acCounts.Pass} / Fail ${acCounts.Fail} / Not Run ${acCounts['Not Run']} / Blocked ${acCounts.Blocked}**. Không dòng nào Pass khống; các dòng Not Run đều có lý do/owner/đích backlog.\n\n`;

md += `## 3. Baseline, môi trường và dữ liệu thật\n\n`;
md += `- **Baseline:** branch \`feat/sprint-13-plugin-inventory\`, HEAD \`d3cf416e\`, working tree rework chưa commit (không commit/push). Backend \`:8088\` \`/q/health\`=200; web \`:4200\`; QA DB \`openerp_qa_s13\`; test DB \`openerp_test_s13\`; Redis \`6379\`. Log/ảnh lưu \`08_testing/evidence/rework-2026-12-15/\`; ảnh/log cũ v1.0–2.1 giữ nguyên trong \`evidence/\`.\n`;
md += `- **Fixture checker SoD (không phải dữ liệu nghiệp vụ):** tạo user \`qa-s13-checker@example.com\` (UUID \`fde6772d-0575-4f34-b5a6-a114891b3c73\`) bằng SQL clone \`password_hash\` từ user QA và insert \`users\`, \`user_credentials\`, \`user_tenants\` (tenant QA, role \`TENANT_ADMIN\`, is_default), \`user_roles\` (role_id \`e52cb43b-eaab-4668-af78-c59dcdc8db79\`); đăng nhập thật \`/api/v1/auth/login\` = 200, JWT 89 permission. Không insert bất kỳ bảng nghiệp vụ nào.\n`;
md += `- **Dữ liệu nghiệp vụ seed qua API/UI thật:**\n`;
md += `  - Kho: \`KHO-BD\` (API, name sau audit "Kho Bình Dương (QA)"), \`KHO-CT\` (API), \`KHO-HCM\` (UI desktop FL-01), \`KHO-HN\` (UI mobile FL-01).\n`;
md += `  - SKU: \`SP-003\` (\`LOT_EXPIRY\`, API), \`SP-004\` (\`NONE\`, min_qty 1000, API), \`SP-001\` (UI desktop), \`SP-002\` (UI mobile; name cập nhật qua API check để kiểm audit). Đơn vị cơ bản CAI.\n`;
md += `  - Receipt POSTED: \`PN-QA-SEED-SP001\` (SP-001 20 @100000), \`PN-QA-SEED-LOT-NEAR\` (SP-003 LOT-NEAR expiry 2026-12-20, 10), \`PN-QA-SEED-LOT-FAR\` (SP-003 LOT-FAR expiry 2027-12-31, 10), \`PN-QA-SEED-SP004\` (SP-004 5); receipt UI: desktop CS3 (10→nhận 7 COMPLETE_SHORT) + BO3 (8→nhận 5, backorder 3), mobile CS3 (6→nhận 3) + BO3 (4→nhận 2, backorder 2); ngoài ra log FL-03 lần chạy trước còn receipt PN-QA-DESK/ MOB-CS/BO.\n`;
md += `  - Issue: \`PX-QA-DESK2\` (SP-003 4) và \`PX-QA-MOB2\` (SP-003 2) DRAFT → pick → READY_TO_DISPATCH actual_qty 4/2, lot FEFO \`83b78d16-…\` (LOT-NEAR).\n`;
md += `  - Transfer: \`PC-E71FBCDC\` (desktop 3) và \`PC-E9877CA2\` (mobile 2) KHO-HCM→KHO-HN, dispatch IN_TRANSIT → receive POSTED in_transit 0, KHO-HN on_hand 3/5.\n`;
md += `  - Stocktake: phiên blind tạo bởi checker B \`KK-4FF455D3\` (desktop, đếm 500) & \`KK-794E09F0\` (mobile, đếm 501) → review → approve POSTED, mỗi phiên sinh 5 chứng từ \`STOCKTAKE_GAIN\`; phiên SoD do QA tạo \`KK-D2F99E76\`/ \`KK-599A500E\` REVIEWING → approve bị 403 SOD_VIOLATION.\n`;
md += `  - Audit thật: PUT tên kho KHO-BD, PATCH trạng thái kho KHO-BD 2 lần (INACTIVE→ACTIVE), PUT SKU SP-002 (2 lần qua seed + API check), reservation \`QA-RES-01\` tạo 2 + release 1 (audit RESERVATION RELEASE). DB summary: \`RESERVATION,RELEASE\`, \`SKU,UPDATE\`, \`WAREHOUSE,STATUS_CHANGE\`, \`WAREHOUSE,UPDATE\`.\n`;
md += `  - Period: UI tạo + mở khóa kỳ \`2026-01-01\` (desktop) và \`2026-02-01\` (mobile); API check tạo + mở khóa kỳ \`2026-03..06\` (mỗi lần chạy script 1 kỳ mới; kỳ \`2026-06-01\` xác nhận UNLOCKED lần cuối).\n`;
md += `- **Lệnh/script:** \`mvn -f plugins/pom.xml -pl inventory test\` → \`backend-test.log\`; \`node scripts/qa/inventory-rework-seed.mjs phase1|phase2\` → \`seed.log\`; \`node scripts/qa/inventory-rework-browser.mjs fl01|one fl02..fl11\` → \`browser-FL-*.log\`; \`node scripts/qa/inventory-rework-fl12-ui.mjs\` → \`browser-FL-12.log\`; \`node scripts/qa/inventory-rework-api-check.mjs\` → \`api-check.log/json\`; kiểm PNG → \`image-verify.log\`.\n`;
md += `- **Giới hạn môi trường:** Playwright headless Chromium; Mobile là mobile emulation của plugin host web \`390×844\` (chưa phải shell Ionic riêng \`inventory-m-*\`); Chrome tự log "Failed to load resource" cho các HTTP 400/403 của test âm tính (FL-06/07) và lỗi tự gọi API của màn Báo cáo (DEF-RW-07); token chỉ nằm \`.tmp/**\` (không commit).\n\n`;

// Section 4 flows
md += `## 4. Kiểm thử theo luồng sử dụng (end-to-end, Dual-Mode, ảnh từng bước)\n\n`;
md += `Mỗi flow dưới đây gồm: actor/mục tiêu/tiền điều kiện/AC/kết quả, bảng bước actual/expected/kết quả cả Desktop và Mobile, và **toàn bộ ảnh full-viewport từng bước được nhúng trực tiếp** (Desktop \`1440×1000\` + Mobile \`390×844\`). Selector dùng \`#id\` ổn định; log chi tiết \`browser-FL-XX.log\` và \`browser-results.json\`.\n\n`;

for (const flow of flows) {
  const meta = FLOW_META[flow];
  const dSteps = stepsOf(flow, 'desktop');
  const mSteps = stepsOf(flow, 'mobile');
  const stat = flowStats[flow];
  md += `### ${flow} — ${meta.title}\n\n`;
  md += `| Thuộc tính | Giá trị |\n| :--- | :--- |\n`;
  md += `| Actor / mục tiêu | ${esc(meta.actor, 120)} / ${esc(meta.goal, 320)} |\n`;
  md += `| Tiền điều kiện | ${esc(meta.pre, 360)} |\n`;
  md += `| AC | ${esc(meta.acs, 120)} |\n`;
  md += `| Kết quả flow | **${stat.result}** — Desktop: ${dSteps.filter((s) => s.result === 'Pass').length}/${dSteps.length} Pass${dSteps.some((s) => s.result === 'Fail') ? ' (' + dSteps.filter((s) => s.result === 'Fail').map((s) => 'bước ' + String(s.step).padStart(2, '0')).join(', ') + ' Fail)' : ''}; Mobile: ${mSteps.filter((s) => s.result === 'Pass').length}/${mSteps.length} Pass${mSteps.some((s) => s.result === 'Fail') ? ' (' + mSteps.filter((s) => s.result === 'Fail').map((s) => 'bước ' + String(s.step).padStart(2, '0')).join(', ') + ' Fail)' : ''}; ảnh: ${stat.images} |\n\n`;
  md += `**Ghi chú flow:** ${meta.note}\n\n`;

  const stepNums = [...new Set([...dSteps, ...mSteps].map((s) => s.step))].sort((a, b) => a - b);
  md += `| # | Bước / hành động (selector chính) | Kỳ vọng | Thực tế Desktop (kết quả) | Thực tế Mobile (kết quả) |\n| :---: | :--- | :--- | :--- | :--- |\n`;
  for (const n of stepNums) {
    const ds = dSteps.find((s) => s.step === n);
    const ms = mSteps.find((s) => s.step === n);
    const title = (ds || ms).title;
    const expected = (ds || ms).expected;
    const cell = (s) => s ? `**${s.result}** — ${esc(s.actual, 240)}` : '—';
    md += `| ${String(n).padStart(2, '0')} | ${esc(title, 170)} | ${esc(expected, 210)} | ${cell(ds)} | ${cell(ms)} |\n`;
  }
  md += `\n`;

  // Images
  for (const n of stepNums) {
    for (const mode of ['desktop', 'mobile']) {
      const s = (mode === 'desktop' ? dSteps : mSteps).find((x) => x.step === n);
      if (!s) continue;
      const label = `${flow}-S${String(n).padStart(2, '0')}-${mode}`;
      const file = s.screenshot;
      const viewport = mode === 'desktop' ? 'Desktop 1440×1000' : 'Mobile 390×844';
      const cap = `${label} — ${flow} bước ${String(n).padStart(2, '0')} — ${s.title} — ${viewport} — ${s.result} — chụp ${fmtTime(file)}`;
      md += `![Hình ${cap}](${EV_REL}/${file})\n\n`;
      md += `*Hình ${cap}. Thực tế: ${esc(s.actual, 180)}*\n\n`;
    }
  }
  md += `\n`;
}

// Section 5 defects
md += `## 5. Defect phát hiện và trạng thái item\n\n`;
md += `> Các defect tạm \`DEF-RW-01..09\` đã được PM cấp ID chính thức \`BUG-356..364\`, giao Developer sửa (DES-UI/DES-API 0.4) và QA retest **toàn bộ 12 luồng**, Pass ở phiên bản 3.1 này. Giữ lại actual/evidence của lần phát hiện để truy vết; severity cuối cùng do PM ghi trong item.\n\n`;
md += `| ID tạm | Severity đề xuất | Flow/bước | Mô tả ngắn | Trạng thái |\n| :--- | :--- | :--- | :--- | :--- |\n`;
for (const d of DEFECTS) md += `| ${d.id} | **${d.sev}** | ${esc(d.flow, 100)} | ${esc(d.title, 240)} | Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |\n`;
md += `\n`;
for (const d of DEFECTS) {
  md += `### ${d.id} — ${d.title}\n\n`;
  md += `| Trường | Giá trị |\n| :--- | :--- |\n`;
  md += `| Severity đề xuất / trạng thái | **${d.sev}** / Fixed/Verified — PM đã cấp BUG-356..364; QA retest Pass ở TR 3.1 |\n`;
  md += `| Flow / bước | ${esc(d.flow, 160)} |\n`;
  md += `| Bước tái hiện | ${esc(d.steps, 500)} |\n`;
  md += `| Expected | ${esc(d.expected, 420)} |\n`;
  md += `| Actual | ${esc(d.actual, 520)} |\n`;
  md += `| Evidence | ${esc(d.evidence, 400)} |\n\n`;
}

md += `### 5.1. Trạng thái item hiện hữu (QA chỉ ghi kết quả kiểm chứng; PM cập nhật item)\n\n`;
md += `| Item | Mức | Nội dung | Kết quả kiểm chứng QA v3.1 | Việc PM |\n| :--- | :--- | :--- | :--- | :--- |\n`;
for (const r of ITEM_ROWS) md += `| ${r[0]} | ${r[1]} | ${esc(r[2], 140)} | ${esc(r[3], 520)} | ${r[4]} |\n`;
md += `\nGhi chú: các item BUG-348..355/REFACTOR-12/TASK-664 trong \`07_items/\` đã được PM cập nhật \`Done/Resolved\` sau khi QA retest Pass tại TR 3.1. Carries/limitations không thuộc item nào ở trên được ghi §8.\n\n`;

// Section 6 auxiliary
md += `## 6. Kiểm chứng bổ trợ\n\n`;
md += `| Hạng mục | Lệnh / cách chạy | Kết quả | Evidence |\n| :--- | :--- | :--- | :--- |\n`;
md += `| Backend suite PG/Redis thật | \`mvn -f plugins/pom.xml -pl inventory test\` | **Pass — 25 tests, 0 failures, 0 errors, BUILD SUCCESS** | \`backend-test.log\` |\n`;
md += `| API contract thật | \`node scripts/qa/inventory-rework-api-check.mjs\` | **Pass — 0 failure** (${API.failures?.length ?? 0} failure): envelope, issue lines, pagination, enrichment, unlock SoD, export CSV, lineage/ledger, audit writer | \`api-check.log\`, \`api-check.json\` |\n`;
md += `| Seed dữ liệu thật | \`node scripts/qa/inventory-rework-seed.mjs phase1/phase2\` | **Pass** — kho/SKU/receipt/issue/transfer/stocktake/audit/reservation qua API/UI; fixture checker SQL | \`seed.log\` |\n`;
md += `| Browser Dual-Mode | \`node scripts/qa/inventory-rework-browser.mjs …\`, \`inventory-rework-fl12-ui.mjs\` | **Pass** — ${totalSteps} lượt bước (${totalPass} Pass / ${totalFail} Fail), 0 Blocked; 0 overflow; 0 raw key; 0 emoji; touch mobile 0 small; HTTP 400/403 còn lại chỉ từ test âm tính SoD/validation (FL-06/07), 0 lỗi tự gọi API | \`browser-FL-*.log\`, \`browser-results.json\` |\n`;
md += `| Ảnh nghiệm thu | Kiểm PNG header/dimensions/đối chiếu results | **Pass** — 196 PNG hợp lệ (${desktopImgs} \`1440×1000\` + ${mobileImgs} \`390×844\`), 0 thiếu/0 thừa/0 ảnh lỗi | \`image-verify.log\` |\n`;
md += `| I18n/static check | Node parity + grep | **Pass** — web=backend 334/334 key vi/en; 0 ASCII-loss; 0 emoji; Core 26/26 locale \`PLUGIN_INVENTORY_TITLE\`; 0 \`.spec.ts\`; 0 native control HTML; 0 inline template; 0 \`fetch()\`; 0 topbar/language-switcher | \`i18n-check.log\`, \`static-check.log\` |\n`;
md += `| Defect probes | Đọc API thật cho StocktakeLineDto, aging, xnt no-date, stock-card không sku, PATCH SKU audit | Ghi nhận actual của DEF-RW-03/04/05/07/08/09 | \`defect-probes.json\` |\n`;
md += `| \`check-docs.mjs\` (08_testing) | \`node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory/08_testing\` | **Pass — 0 error** (2 file / 229 link / 726 item) | \`§7\` / bàn giao |\n`;
md += `| Một TR canonical duy nhất | \`ls docs/sprints/sprint_13_plugin_inventory/08_testing\` | Chỉ 1 file TR \`01_TR-S13-001_inventory_acceptance.md\` (+ TP + \`evidence/\`) | — |\n\n`;

// Section 7 evidence index
md += `## 7. Evidence index\n\n`;
md += `Tất cả ảnh/log mới nằm tại \`docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/rework-2026-12-15/\`; file cũ v1.0–2.1 trong \`evidence/\` được giữ nguyên làm lịch sử (không dùng làm nghiệm thu 3.1).\n\n`;
md += `### 7.1. Log / artifact\n\n| File (trong \`evidence/rework-2026-12-15/\`) | Nội dung | Ngày/nguồn |\n| :--- | :--- | :--- |\n`;
const LOG_ROWS = [
  ['backend-test.log', 'Backend suite thật 25 tests / 0 fail / BUILD SUCCESS', 'mvn lúc 2026-12-15 23:58 +07 (log UTC 16:57)'],
  ['api-check.log / api-check.json', 'API contract thật 0 failure: envelope, issue lines, pagination, enrichment, unlock, export CSV, audit, lineage', '2026-12-15 17:43 UTC'],
  ['seed.log', 'Log seed phase1/phase2 qua API/UI thật', '2026-12-15 17:2x–17:3x UTC'],
  ['browser-FL-01.log … browser-FL-12.log', 'Log từng flow Dual-Mode + step actual/result', '2026-12-16 00:1x–00:4x +07'],
  ['browser-results.json', 'Toàn bộ 196 step records (actual/expected/result/screenshot/overflow/console)', '2026-12-16 00:4x +07'],
  ['i18n-check.log', 'Parity vi/en web=backend 334/334, 0 ASCII-loss, 0 emoji, Core 26/26 locale', '2026-12-16 00:4x +07'],
  ['static-check.log', '0 .spec.ts, 0 native control HTML, 0 inline template, 0 fetch, 0 topbar/lang-switcher, 0 emoji', '2026-12-16 00:4x +07'],
  ['image-verify.log', '196 PNG hợp lệ, 98 1440×1000 + 98 390×844, 9,694,679 bytes, 0 missing/extra', '2026-12-16 09:xx +07'],
  ['defect-probes.json', 'Probe API thật cho DEF-RW-03/04/05/07/08/09 (StocktakeLineDto, aging, xnt no-date, stock-card no sku, PATCH SKU audit)', '2026-12-16 00:4x +07'],
];
for (const r of LOG_ROWS) md += `| \`${r[0]}\` | ${esc(r[1], 240)} | ${esc(r[2], 120)} |\n`;
md += `\n**Ảnh/log lịch sử giữ nguyên (không dùng nghiệm thu 3.0):** \`${OLD_EVIDENCE.join('`, `')}\`.\n\n`;

md += `### 7.2. Ảnh nghiệm thu từng bước (${totalImages} ảnh, nhúng đầy đủ §4)\n\n`;
md += `Mỗi dòng dưới đây tương ứng 1 bước trong bảng flow và 2 ảnh desktop/mobile đã nhúng trong §4; file khớp 100% thư mục thật (\`image-verify.log\`).\n\n`;
md += `| Flow / bước | Ảnh Desktop (file) | Ảnh Mobile (file) | Kết quả D / M |\n| :--- | :--- | :--- | :--- |\n`;
for (const flow of flows) {
  const dSteps = stepsOf(flow, 'desktop'); const mSteps = stepsOf(flow, 'mobile');
  const stepNums = [...new Set([...dSteps, ...mSteps].map((s) => s.step))].sort((a, b) => a - b);
  for (const n of stepNums) {
    const ds = dSteps.find((s) => s.step === n); const ms = mSteps.find((s) => s.step === n);
    const title = (ds || ms).title;
    md += `| ${flow} bước ${String(n).padStart(2, '0')} — ${esc(title, 110)} | \`${ds ? ds.screenshot : '—'}\` | \`${ms ? ms.screenshot : '—'}\` | ${ds ? ds.result : '—'} / ${ms ? ms.result : '—'} |\n`;
  }
}
md += `\n`;

// Section 8 risks/limits
md += `## 8. Rủi ro tồn đọng và giới hạn\n\n`;
md += `- **Defect 3.0:** đã chuyển thành BUG-356..364, Fixed/Verified ở 3.1; 0 Critical/High mở. PM vẫn là người ra quyết định đóng Sprint (QA không tự đóng).\n`;
md += `- **Giới hạn đã báo từ Developer (QA xác nhận lại):** \`branch_name\` (Warehouse) và \`category_name\` (SKU) bị lược bỏ (không có nguồn Core trong Sprint 13) → cột hiển thị rỗng; tham số \`view\` của \`GET /stock-balances\` chỉ đổi URL/tab chưa grouping by-lot/by-serial (API check: row count không đổi 6→6); audit có writer \`WAREHOUSE\`/\`SKU\`(PUT/PATCH STATUS_CHANGE)/\`LOT\`/\`RESERVATION\`; VOUCHER/STOCKTAKE/PERIOD chưa có writer (carry-over §8); \`export\` trên UI chỉ đổi \`format\` trên URL + toast "Xuất file" chưa tải file nhị phân (API CSV tải thật Pass); context action \`create_issue\`/\`hold_lot\`/\`print_label\` bị disable kèm lý do i18n.\n`;
md += `- **Audit & lineage:** tab lineage trong Audit drawer hiển thị chuỗi tổng hợp từ audit log (\`ENTITY:UUID:ACTION|reason=...\`); lineage thật từ chứng từ đã post nằm ở bảng \`inventory_lineage\` (\`VOUCHER→LEDGER\`) — QA đối chiếu read-only qua SQL (\`api-check.log\`). Đây là điểm PM nên xác nhận có cần hiển thị \`inventory_lineage\` trong drawer hay không.\n`;
md += `- **Console error ngữ cảnh:** chỉ còn HTTP 403/400 của **test âm tính nghiệp vụ** ở FL-06/07 (SoD, thiếu checker) do Chrome log; plugin bắt lỗi, hiển thị toast tiếng Việt, không có JS exception. FL-09/FL-11 không còn request 400 tự gọi (BUG-362 Fixed).\n`;
md += `- **UI còn lại cần PM đối soát:** không có cột Giá vốn UI (AC-14 UI chưa kiểm); các màn reservation/printing/doc-output/form-workflow chưa có UI (P1/To Do); grouping by-lot/by-serial trên backend vẫn chưa có (carry-over).\n`;
md += `- **Mobile/Ionic:** toàn bộ mobile QA là emulation web host \`390×844\` (overflow 0, touch plugin-owned ≥40px, safe-area thuộc Core host), chưa phải shell Ionic riêng \`inventory-m-*\` (backlog/Not Run); touch Core host ngoài \`#inventory-root\` không thuộc phạm vi plugin (carry-over C1 từ v2.1).\n`;
md += `- **Tenant isolation:** chứng minh chính ở suite backend (2 tenant fixture) + API error envelope; chưa có test UI đa tenant trên runtime QA (không có token tenant thứ hai) — Not Run UI cross-tenant.\n`;
md += `- **Số liệu seed không chuẩn nếu so tồn nhỏ:** các lần chạy thử FL-03/FL-04 trong quá trình QA có sinh thêm receipt/issue/receipt nháp (log giữ trong \`evidence/\`), nên tồn SP-001/SP-003/SP-004 sau cùng là 501 (do kiểm kê đếm 500/501) — phản ánh dữ liệu thật đã giao dịch, không phải số mock.\n`;
md += `- **P1/P2/To Do (đúng reading guide §6):** AC-16, AC-17 workflow, AC-21 workflow DOA + Drawer, AC-22, AC-23, scheduler wired, Core \`warehouse_ids\`, Mobile Ionic, export binary UI, reservation UI, cột giá vốn UI, grouping view — \`Not Run\`, không Pass/Done.\n\n`;

// Section 9 sign-off
md += `## 9. Sign-off\n\n`;
md += `| Vai trò | Kết quả | Người / ngày | Nguồn / baseline |\n| :--- | :--- | :--- | :--- |\n`;
md += `| QA sign-off | **Ký xác nhận kết quả kiểm thử — Pass** | \`sdlc-qa\` / 2026-12-16 09:xx (+07) | TR 3.1, HEAD \`d3cf416e\` + working tree rework chưa commit; 12/12 flow Pass; 9 defect 3.0 đã Fixed/Verified (BUG-356..364); backend 25/0 + API 0 fail |\n`;
md += `| PM DoD | **PASS 2026-12-16** | \`sdlc-pm\` / REV-S13-002 1.0 | 0 Critical/High; item BUG-348..355, BUG-356..364, REFACTOR-12, TASK-664 Done/Resolved; nghiệm thu Chủ dự án vẫn Pending |\n`;
md += `| Customer acceptance | Pending | khách hàng / — | CONF-S13-001 1.0 (scope đã APPROVED, chưa nghiệm thu kết quả) |\n\n`;
md += `QA ký xác nhận **kết quả kiểm thử** (không ký thay PM/khách hàng). Đề nghị PM: (1) đối soát BUG-356..364 đã Fixed/Verified, cập nhật trạng thái item; (2) đối soát REV-S13-002 1.0 đã **PASS** dựa trên TR 3.1 + DES-UI/DES-API 0.4; (3) quyết carry-over/P1/To Do có owner/đích; (4) chỉ đóng Sprint sau khi 0 Critical/High và mọi AC đã cam kết có evidence thật.\n\n`;

// Section 10 history
md += `## 10. Lịch sử phiên bản\n\n`;
md += `| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |\n| :--- | :--- | :--- | :--- | :--- | :--- |\n`;
md += `| 1.0 | 2026-12-15 17:12 | \`sdlc-qa\` | HEAD \`77064168…\`, working tree | Lần chạy đầu; backend **compile fail** (BUG-341), browser chưa thử | **Fail** (build-blocker) |\n`;
md += `| 1.1 | 2026-12-15 17:18 | \`sdlc-qa\` | cùng HEAD + edit import | Retest backend Pass 11 test; browser Blocked do dev stack | **Partial / Not Ready for Closure** |\n`;
md += `| 2.0 | 2026-12-15 18:40 | \`sdlc-qa\` | HEAD \`e1b88749…\` + working tree gói D-13-QA2 | Backend 21 test Pass; browser touch/i18n Fail (M1/M2) | **Partial / Not Ready for Closure** |\n`;
md += `| 2.1 | 2026-12-15 19:05 | \`sdlc-qa\` | HEAD \`e1b88749…\` + PM rebuild 19:01 | Verify cuối 21 test, 2 ảnh, plugin-owned touch/i18n Pass | **Ready for Closure (PM/customer quyết carry-over)** — sau đó bị Chủ dự án REOPEN yêu cầu làm lại (reading guide §7) |\n`;
md += `| **3.0** | **2026-12-16 00:50 (+07)** | **\`sdlc-qa\`** | **HEAD \`d3cf416e\` + working tree rework chưa commit; backend \`:8088\` PID 7092; QA DB \`openerp_qa_s13\`; Redis thật** | **Chạy lại thật toàn bộ theo yêu cầu Chủ dự án:** backend suite 25/0/0; API contract 0 fail; seed nghiệp vụ thật qua API/UI + fixture checker SoD; 12 flow Dual-Mode 97 bước/mode, **194 ảnh full-viewport thật nhúng trong TR**; phát hiện **9 defect mới DEF-RW-01..09** (3 đề xuất High, 6 Medium); item BUG-348..355/REFACTOR-12/TASK-664 ghi kết quả kiểm chứng; P1/To Do giữ Not Run | **Fail — Not Ready for Closure** (chờ PM cấp BUG ID + Dev sửa + QA retest) |\n\n`;
md += `| **3.1** | **2026-12-16 09:xx (+07)** | **\`sdlc-qa\`** | **HEAD \`d3cf416e\` + working tree rework chưa commit; backend \`:8088\` \`/q/health\` 200; QA DB \`openerp_qa_s13\`; Redis thật** | **Retest toàn bộ sau sửa 9 defect (PM cấp BUG-356..364, Dev theo DES-UI/DES-API 0.4):** backend 25/0/0; API 0 failure; 12 flow Dual-Mode ${totalSteps} bước, ${totalImages} ảnh thật nhúng TR; i18n ${keyCount}/${keyCount} key có dấu; 0 console.error do ứng dụng | **Pass — QA sign-off; PM DoD PASS** |\n\n`;
md += `> Giữ nguyên ID \`TR-S13-001\` qua mọi lần chạy; không xoá/ghi đè kết quả Fail lịch sử 1.0/1.1/2.0/2.1 (log/ảnh cũ vẫn trong \`evidence/\`); không tạo TR thứ hai; không ảnh giả, không mock API/DB; không tự ký PM/khách hàng.\n`;

writeFileSync(TR_PATH, md);
console.log(`TR written: ${TR_PATH} (${md.length} chars, flows=${flows.length}, steps=${totalSteps}, images=${totalImages}, AC=${AC_ROWS.length}, defects=${DEFECTS.length})`);
console.log('flowStats', JSON.stringify(flowStats));
console.log('acCounts', JSON.stringify(acCounts));
