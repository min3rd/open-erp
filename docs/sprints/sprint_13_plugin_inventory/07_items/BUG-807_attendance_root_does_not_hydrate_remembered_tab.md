# [BUG-807] Attendance route gốc `/settings/apps/attendance` không áp tab đã nhớ: về `?tab=self` và push history

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-807 / Bug P1-A URL-first hydration — attendance tab memory / Sprint 13 — follow-up 5 (2026-12-21) |
| Severity / trạng thái | **Medium** / **Verified — Done** (owner `sdlc-developer`; QA phát hiện TR 8.10; sửa xong 2026-12-22; QA retest TR 8.11 §30 ngày 2026-12-22 — Pass thật) |
| Reporter / owner-agent | `sdlc-qa` (HANDOFF-S13-FOLLOWUP5-QA 0.3, P1-A attendance); đề nghị `sdlc-developer` sửa `plugins/attendance/web/src/app/attendance-screen.component.ts` |
| AC / flow / mức | `AC-S13-006-07` (P1-A attendance: nhớ tab; "rời module rồi quay lại hoặc mở lại app khi URL không khai báo → hydrate replace từ bộ nhớ"); DES-UI-S13-005 §5.2 "Khi URL không khai báo tab (route root/empty/không có path tab) ... set activeTab, emit `history:'replace'`"; `S-F87-13` · **Medium** (chỉ P1; tab nhớ được ghi nhưng không áp lại khi vào route gốc; deep link có tab ở path vẫn đạt; workaround vào bằng path tab) |
| Cập nhật / input version | 2026-12-22 / [TR-S13-001 8.11 §30](../08_testing/01_TR-S13-001_inventory_acceptance.md) · [TR-S13-001 8.10 §29](../08_testing/01_TR-S13-001_inventory_acceptance.md) · DES-UI-S13-005 §5.2 |
| depends_on / blocks / parent | parent: [FEAT-87](./FEAT-87_context_continuity_minimal_actions.md); liên quan `TASK-798` |

## 1. Hiện tượng (đo thật 1440×1000, admin, tenant T1 — user duy nhất có quyền attendance trong fixture)

- Mở `/settings/apps/attendance/requests`: tab `requests` active; memory `openerp.ctx.v1.attendance.<T1>.<adminUserId>` = `{"v":1,"sections":{"state":{"tab":"requests"}}}` (đạt).
- Mở `/settings/apps/attendance` (route gốc, URL không khai báo tab):
  - URL cuối: `/settings/apps/attendance?tab=self&page=0&size=100`; tab active `tab-self` ("Chấm công của tôi"), **không** phải `requests`.
  - History: `replace` `/settings/apps/attendance` rồi **`push`** `/settings/apps/attendance` (không phải replace).
  - Memory vẫn là `tab: "requests"` (không bị ghi đè) nhưng không được áp dụng.
- Lặp lại sau khi memory là `my-timesheet` (sau khi vào `/my-timesheet`, kể cả qua kiosk): route gốc vẫn ra `?tab=self` + push, không áp `my-timesheet`.
- Đối chứng đạt: deep link path `/settings/apps/attendance/approvals` và `/admin/timesheets?...` active đúng tab, ghi memory; `ty`/`ts` trên admin-timesheets hydrate từ memory bằng replace (Pass trong TR §29); kiosk không đọc/ghi memory (Pass).

## 2. Kết quả mong đợi

- Vào `/settings/apps/attendance` (không khai báo tab) khi memory có tab hợp lệ theo `screenTabs()` → active tab theo memory (ví dụ `requests`/`my-timesheet`), URL phản ánh tab đó bằng **replace** (không push), F5 giữ; không ghi đè memory.
- Hành vi khi localStorage trống giữ nguyên (`self` mặc định); deep link path/`tab` thắng bộ nhớ; kiosk vẫn không đọc/ghi memory.

## 3. Bước tái hiện & evidence

1. (Admin) vào `/settings/apps/attendance/requests` → xác nhận memory `state.tab="requests"`.
2. Mở `/settings/apps/attendance` → quan sát URL `?tab=self&page=0&size=100`, tab `self` active, history có `push`.
3. (Tùy chọn) Vào `/my-timesheet` (memory `tab="my-timesheet"`) → lặp lại bước 2 → vẫn `self`.

- Evidence: `08_testing/evidence/followup5-2026-12-21/data/p1-quickwins.json` — check `attendance.root_hydrates_requests_replace` (detail `url: /settings/apps/attendance?tab=self&page=0&size=100`, `active: Chấm công của tôi`, `hist: [replace /settings/apps/attendance, push /settings/apps/attendance]`, `state: {tab: requests}`), `attendance.after_kiosk_root_applies_remembered_tab` (`expected: my-timesheet from memory`, actual `tab-self`), đối chứng `attendance.deeplink_approvals_wins_url_first`, `attendance.admin_timesheets_hydrates_ty_ts_replace`, `attendance.kiosk_no_memory_read_or_write`; ảnh `f07-p1-quickwins/1440x1000/01-attendance-root-hydration-actual-self.png`.

## 4. Phân tích kỹ thuật gợi ý (QA đọc code, không sửa)

- `attendance-screen.component.ts` `handleRoute()` nhánh không có `declaredTab`: `readAttendanceMemory()` cần identity tenant/user từ runtime; nếu host gọi `route` setter trước khi `tenant/user` context được set thì memory đọc rỗng → giữ mặc định `self`, `pendingHistory` mặc định `push`; sau đó không có lần resolve lại khi identity sẵn sàng → effect emit `/self?...` push.
- Đề xuất: lưu/đọc lại memory sau khi identity sẵn sàng (effect theo `tenantId/userId` hoặc gọi lại `handleRoute` khi có identity) và đảm bảo lần emit hydrate dùng `replace`; thêm kiểm tra URL root sau khi identity load.

## 5. Lịch sử

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-21 | `sdlc-qa` | **Open** | QA follow-up 5 (P1-A attendance) phát hiện route gốc không áp tab đã nhớ, về self + push; deep link/ty-ts/kiosk đạt; evidence JSON + ảnh |
| 0.2 | 2026-12-22 | `sdlc-developer` | **Fixed — chờ QA retest** | Xử lý route gốc rỗng + retry theo identity, hydrate tab nhớ bằng replace; smoke Dev root/F5/deep link/kiosk/after-kiosk Pass; chờ QA retest TR 8.11 |
| 0.3 | 2026-12-22 | `sdlc-qa` | **Verified — Done** | QA retest TR 8.11 §30 trên bundle served 5B: root attendance hydrate tab nhớ bằng replace 0 push, F5 giữ, memory không ghi đè, empty → self, deep link thắng, kiosk không đọc/ghi memory; 14/14 check Pass |

## 6. Fix Dev (2026-12-22) — Fixed, chờ QA retest

- **Nguyên nhân:** `route`/`initialRoute` setter bỏ qua chuỗi rỗng nên route gốc `/settings/apps/attendance` không chạy `handleRoute()` đọc memory; memory đọc trước khi identity tenant/user sẵn sàng và không resolve lại sau khi identity có; lần emit mặc định dùng push.
- **Sửa:** setter `route`/`initialRoute` chấp nhận route rỗng và luôn gọi `handleRoute`; khi route gốc không khai báo tab và chưa có identity, đánh dấu chờ rồi tự resolve lại một lần khi `context` identity sẵn sàng (nếu người dùng chưa tự chọn tab); hydrate tab hợp lệ theo `screenTabs()` và emit URL bằng `replace`; giữ deep link thắng memory, kiosk không đọc/ghi memory.
- **File:** `plugins/attendance/web/src/app/attendance-screen.component.ts`.
- **Kiểm chứng Dev (Playwright/Chromium trên bundle served, không phải QA Pass):** memory `state.tab="requests"` → mở `/settings/apps/attendance` ra `/settings/apps/attendance/requests?tab=requests&page=0&size=100`, active `tab-requests`, 0 push / replace, F5 giữ, memory không bị ghi đè; deep link `/approvals` thắng và cập nhật memory; kiosk không ghi memory; rời kiosk vào route gốc áp lại `approvals` bằng replace; 0 `console.error`/`pageerror`. Chi tiết: `00_HANDOFF-S13-FOLLOWUP5B-DEV.md` 0.2 §6.5.

## 7. QA retest (TR-S13-001 8.11 §30 — 2026-12-22) — Verified — Done

- **Kết quả:** **Pass 14/14** — `data/bug-807.json`; ảnh Hình 30-45..30-47 (`f05-bug807-attendance-root/1366x768/01-attendance-root-hydrates-requests-tab-1366x768.png`, `1440x1000/02-attendance-after-kiosk-remembered-tab.png`, `375x812/03-mobile-attendance-root-requests-hydrated-375x812.png`).
- **Đo thực:** memory `{"state":{"tab":"requests"}}` (47 B, chỉ key `tab`) → `/settings/apps/attendance` hydrate `/settings/apps/attendance/requests?tab=requests&page=0&size=100`, active `tab-requests`, history chỉ `replace` (0 push), memory không ghi đè; F5 giữ; memory `my-timesheet` → root `/my-timesheet?tab=my-timesheet` replace; kiosk **không đọc/ghi memory** (trước/sau giữ nguyên, 0 request kiosk); rời kiosk về root áp `my-timesheet` bằng replace 0 push; deep link `/approvals` thắng URL-first + cập nhật memory `approvals`; localStorage rỗng → `?tab=self&page=0&size=100` (memory null); mobile `375×812` hydrate requests, overflow 0 (`375=375`), 0 console/pageerror (1 `GET /api/v1/account/ui-preferences net::ERR_ABORTED` khi rời trang — request bị hủy do điều hướng, không phải app error).
