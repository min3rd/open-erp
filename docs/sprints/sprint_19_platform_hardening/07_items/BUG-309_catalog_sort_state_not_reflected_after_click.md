# BUG-309: Catalog sort cập nhật URL nhưng header/table không phản ánh trạng thái sau click

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-309` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Frontend / List State / Plugin host |
| **Mức độ** | `Medium` — luồng list/filter/drawer vẫn chạy; sort URL đúng nhưng UI không cập nhật `aria-sort` và reload mất state |
| **Trạng thái** | `Resolved (QA retest)` — QA rerun catalog E2E 1.3 **2/2 PASS**: `aria-sort` ascending/descending, F5 giữ URL/state, Back/Forward đúng, 0 console/overflow; AC-S19-20 Pass (2026-12-07) |
| **Owner** | Developer frontend/shared (`FEAT-60`, `REFACTOR-2`, plugin host) |
| **Phát hiện** | Playwright `catalog-journey.e2e.ts` + kiểm tra URL/aria-sort trên backend/web thật |
| **Liên quan** | `FEAT-60`, `REFACTOR-2`, `TASK-568`; AC-S19-20, AC-S19-21 |
| **Bằng chứng** | `evidence/s19-real-app-catalog-journey-20261207-0425.log`; `evidence/s19-real-app-catalog-journey-20261207-0430.log`; QA retest 1.3 `evidence/s19-tr13-qa-catalog-e2e-clean-20261207-0737.log`, `s19-tr13-qa-catalog-e2e-summary-20261207.json` |

## 1. Hiện tượng

Trong catalog plugin (tenant thật, plugin ACTIVE):

1. Mở `/settings/apps/catalog`, chọn loại `COMMUNE`.
2. Click header `#catalog-admin-table-col-name`.
3. URL đổi thành `/settings/apps/catalog/COMMUNE/name-asc/20/1/-/list?view=list`.
4. `#catalog-admin-table-col-name` vẫn không có `aria-sort` (null); click lần hai không đổi sang `name-desc`.
5. Mở lại trực tiếp URL có `COMMUNE/name-desc/...` bị chuẩn hóa về `all/-/20/1/-/list`, mất filter/sort.

Luồng list, filter, drawer vẫn PASS; chỉ sort state/UI và reload state sai.

## 2. Kỳ vọng

- Sort là một phần List State 2 chiều: click header cập nhật URL **và** signal `sortField`/`sortDirection` để header có `aria-sort`, icon và thứ tự dòng đúng.
- F5/Back/Forward giữ filter/sort/page.
- Không dùng state nội bộ thuần `signal()` tách rời URL.

## 3. Thực tế

- `syncState` ghi URL đúng (`name-asc`) nhưng `applyState` không được áp lại cho plugin host sau navigation, nên `sortField()` vẫn rỗng.
- Reload URL nhiều segment trong plugin host rơi về default `all/-`.
- Đây là lỗi plugin host/List State, không phải lỗi catalog data.

## 4. Cách tái hiện

1. Chạy backend + web + catalog plugin ACTIVE; đăng nhập tenant admin.
2. Mở `/settings/apps/catalog`, chọn một loại có item.
3. Click header tên; quan sát URL và `aria-sort`.
4. F5 URL `.../COMMUNE/name-desc/...`; quan sát URL bị đổi về `all/-`.

## 5. Đề xuất xử lý

- Đảm bảo plugin host phát lại route params cho plugin sau mỗi navigation (kể cả khi Core route tái sử dụng component).
- Bind sort vào cùng `ListState` signal mà table đọc; không chỉ ghi URL.
- Bổ sung test Playwright: click sort 2 lần, F5, Back/Forward, kiểm `aria-sort` và thứ tự dòng.
- Giữ mức `Medium`; đích Sprint 20 nếu không kịp trong close-out.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | QA/PM ghi nhận từ G8 catalog E2E; URL sort đúng nhưng UI/reload sai | QA + PM đối soát |
| 0.2 | 2026-12-07 | QA retest TR-S19-001 1.2: catalog journey 2/2 PASS cho list/filter/sort URL/drawer; xác nhận `aria-sort` null và F5 mất filter/sort; giữ `Open` Medium, owner frontend/plugin host, backlog Sprint 20 | QA/QC; evidence `s19-real-app-catalog-journey-20261207-0425.log`, `s19-real-app-catalog-journey-20261207-0430.log` |
| 0.3 | 2026-12-07 | QA retest TR-S19-001 1.3: catalog journey **2/2 PASS** trên stack idle; sort `name-asc`/`name-desc` cập nhật `aria-sort`, F5 giữ URL/state, Back/Forward đúng, drawer OK, 0 console/overflow; **Resolved (QA retest)**, AC-S19-20 Pass | QA/QC; evidence `s19-tr13-qa-catalog-e2e-clean-20261207-0737.log`, `s19-tr13-qa-catalog-e2e-summary-20261207.json` |

## 7. QA retest 1.3 — đóng bug (2026-12-07)

- QA chạy lại độc lập `npx playwright test tests/catalog-journey.e2e.ts --project=desktop-chromium --project=mobile-chromium --workers=1` với `E2E_BASE_URL=http://localhost:4200`, tenant QA local (fixture), catalog plugin ACTIVE: **2/2 PASS** (40,7 s; desktop 23,6 s, mobile 13,6 s).
- Luồng kiểm: login `#auth-login-*` → `/settings/apps/catalog` → chọn loại → filter `Alpha` → click `#catalog-admin-table-col-name` lần 1 (URL `name-asc`, `aria-sort=ascending`, dòng đầu Alpha) → lần 2 (URL `name-desc`, `aria-sort=descending`, thứ tự đảo) → F5 (URL và `aria-sort`/thứ tự giữ nguyên) → Back (`name-asc`) → Forward (`name-desc`) → mở/đóng drawer `#catalog-admin-drawer-item-detail`.
- Fixture E2E tự động fail nếu có `console.error`/`pageerror`; kết quả 0; overflow ngang 0.
- Lưu ý: hai lần chạy trước dưới tải full suite fail tại `#catalog-admin-type-row-*` do plugin-runtime timeout; lần idle 2/2 PASS là nghiệm thu, log fail giữ lịch sử.
- Evidence: `08_testing/evidence/s19-tr13-qa-catalog-e2e-clean-20261207-0737.log`, `s19-tr13-qa-catalog-e2e-summary-20261207.json`.
- **Kết luận:** bug đã được fix và QA xác nhận; chuyển `Resolved (QA retest)`, AC-S19-20 Pass, không còn mở.
