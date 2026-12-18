# [BUG-700] URL màn hình inventory bị nhân đôi `/apps/inventory` (`/settings/apps/inventory/apps/inventory/<screen>`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-700 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **Medium** / **Verified/Done (QA retest Pass tại TR-S22-001 1.1, 2026-12-17)** — QA retest Pass trên baseline fix; PM đối soát đóng item |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.0) / `sdlc-developer` — Inventory module shell (`inventory-plugin-shell.component.ts`) + Core module host (`module-screen-host.component.ts`) |
| AC / dependency | AC-S22-05 — [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md); [TASK-697](TASK-697_W10_monolith_tests_arch_static_qa_handoff.md) |
| Component / write scope đề xuất | Inventory module UI route ↔ Core URL sync — QA chỉ đọc, không sửa code |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10, JDK 21 / Quarkus `quarkus-run.jar` `:8090`, PostgreSQL 16 `openerp-postgres-primary` DB `openerp_qa_s22`, Redis `openerp-redis`, web dist `src/frontend/web/dist/web/browser` qua nginx `:4200`, Playwright Chromium Desktop `1440x1000` / Mobile `390x844` |

## 1. Hiện tượng và bằng chứng

Mở `/settings/apps/inventory` → URL thành `/settings/apps/inventory/apps/inventory/stock`; mở `/settings/apps/inventory/warehouses` → `/settings/apps/inventory/apps/inventory/warehouses`; `/settings/apps/inventory/skus` → `/settings/apps/inventory/apps/inventory/skus`. Nội dung warehouse/SKU vẫn hiển thị đúng (QA-S22-WH, QA-S22-SKU) nhưng URL sai/canonical không đúng.

Bằng chứng: [bug-700-inventory-url-duplicated.log](../08_testing/evidence/s22-qa-2026-12-17/bug-700-inventory-url-duplicated.log) · [f10-inventory-warehouses-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/f10-inventory-warehouses-desktop.png) · [f10-inventory-skus-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/f10-inventory-skus-desktop.png) · [f06-inventory-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/f06-inventory-desktop.png).

## 2. Các bước tái hiện

1. Đăng nhập web app `:4200`, mở `/settings/apps/inventory` → quan sát URL bị thay thành `/settings/apps/inventory/apps/inventory/stock`.
2. Mở `/settings/apps/inventory/warehouses` → URL `/settings/apps/inventory/apps/inventory/warehouses`, dữ liệu `QA-S22-WH` hiển thị.
3. Mở `/settings/apps/inventory/skus` → URL `/settings/apps/inventory/apps/inventory/skus`, dữ liệu `QA-S22-SKU` hiển thị.
4. Đối chiếu mã nguồn (chỉ đọc): `inventory-plugin-shell.emitRoute` phát `path: "/apps/inventory/..."`; Core host `buildModuleRouteUrl` ghép base `/settings/apps/inventory` + path → nhân đôi đoạn `/apps/inventory`.

## 3. Expected / Actual

- **Expected:** URL canonical không nhân đôi, ví dụ `/settings/apps/inventory` → `/settings/apps/inventory/stock` hoặc `/settings/apps/inventory/warehouses`; F5/Back/Forward/deep link đúng và sạch.
- **Actual:** URL nhân đôi `/apps/inventory`; vẫn tải được màn hình nhờ logic cắt prefix ở host/shell nhưng bookmark/link và URL state bị sai chuẩn.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** Vi phạm AC-S22-05 route-driven URL/deep-link hợp lý; ảnh hưởng script/QA selector URL và bookmark người dùng; chức năng hiển thị dữ liệu vẫn chạy nên Medium.
- **Đề xuất:** Thống nhất contract `op:route-change`: Inventory shell phát path tương đối theo module base (ví dụ `/stock`, `/warehouses`) hoặc Core host bỏ prefix `/apps/<key>` trước khi ghép base; thêm test URL sync F5/Back/Forward cho inventory.
- **QA/PM gate:** QA không tự sửa code/không tự đóng bug; chuyển PM giao owner, sau khi fix phải retest trên đúng baseline và cập nhật cùng TR-S22-001 (giữ lịch sử Fail cũ).

## 5. Fix

> Trạng thái fix: **In Review** — Developer đã triển khai và kiểm chứng cục bộ; chờ QA retest và cập nhật TR-S22-001. Bug chưa được đóng/Verified.

### 5.1 Nguyên nhân gốc

`InventoryPluginShellComponent.emitRoute` ghép thêm tiền tố `HOST_PREFIX` (`/apps/inventory`) vào path trước khi phát `op:route-change`; Core module screen host cũng prefix module base route nên URL bị nhân đôi thành `/settings/apps/inventory/apps/inventory/<screen>`.

### 5.2 Thay đổi đã thực hiện

- `plugins/inventory/web/src/app/inventory-plugin-shell.component.ts`: `emitRoute` phát path tương đối (đảm bảo bắt đầu bằng `/` nhưng không còn ghép `HOST_PREFIX`); giữ logic strip prefix khi nhận route từ host để tương thích.

### 5.3 Kiểm chứng

- Build frontend: `npm --prefix src/frontend/web run build -- --configuration production` → exit 0 (chỉ còn cảnh báo budget bundle sẵn có 886.02 kB > 800 kB); `node scripts/build-web-sme.mjs` → exit 0 (10 module bundle + dist web, 270.1s).
- `node scripts/check-i18n-parity.mjs` → exit 0; các key form mới hiện diện đủ 14 locale (kiểm tra riêng file JSON).
- Static scan file frontend đã sửa: không `console.error`, không native `fetch(`, không emoji, không tạo `.spec.ts`.
- Chưa chạy Playwright smoke trong môi trường fix; QA retest giao diện trên baseline mới theo TR-S22-001.
- Rà soát logic: route con phát ra `/warehouses`/`/items/...` (không còn `/apps/inventory/...`), host ghép base `/settings/apps/inventory` một lần.

### 5.4 Ghi chú bàn giao

- Chỉ sửa đúng lỗi route của shell inventory (theo ràng buộc không revert thay đổi Sprint 13); không sửa UI/nghiệp vụ inventory khác.
- QA retest điều hướng giữa các màn hình inventory, F5 và Back/Forward: URL chỉ có một `/apps/inventory`, không lặp.

## 6. QA retest TR-S22-001 1.1 (2026-12-17) — Pass / Verified/Done

**Baseline retest:** branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree fix round (uncommitted), QA backend jar `:8090` + PostgreSQL `openerp_qa_s22` + Redis + web dist same-origin `:4200`; tenant `qa-s22-demo` seed qua API chính thức (`scripts/qa/s22-api-seed.mjs` 53 Pass/0 Fail/7 Info). Kết quả tổng: API 54 Pass/2 Fail (2 Fail do BUG-704), Browser 30 Pass/1 Fail (1 Fail do BUG-705). Chi tiết TR-S22-001 1.1.

- **UI Desktop:** `F06-700-1` Pass — vào `/settings/apps/inventory` redirect sạch sang `/settings/apps/inventory/stock`, shell + dữ liệu hiển thị (không còn `/settings/apps/inventory/apps/inventory/...`); `F06-700-2` Pass — `/settings/apps/inventory/warehouses` URL sạch, hiển thị `QA-S22-WH`, F5 giữ URL/dữ liệu; `F06-700-3` Pass — tab navbar inventory (có `id`) chuyển `skus`/`warehouses` với URL sạch, Back về đúng; `F06-700-4` Pass — deep link `/settings/apps/inventory/stock` URL sạch; `F06-700-5` Pass — desktop page 0 `console.error`, 0 page error, 0 plugin runtime, 0 API 5xx — [qa-retest-browser.log](../08_testing/evidence/s22-qa-2026-12-17/retest/qa-retest-browser.log).
- Ảnh: [retest-f06-inventory-stock-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-inventory-stock-desktop.png), [retest-f06-inventory-warehouses-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-inventory-warehouses-desktop.png), [retest-f06-inventory-skus-desktop.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-inventory-skus-desktop.png), [retest-f06-inventory-mobile.png](../08_testing/evidence/s22-qa-2026-12-17/retest/retest-f06-inventory-mobile.png).
- **Kết luận:** URL inventory không còn lặp `apps/inventory`, F5/Back/navbar tab ổn định — **Verified/Done**.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | QA tạo bug từ kết quả chạy thật TR-S22-001 1.0; trạng thái Open | QA run 2026-12-17; evidence `../08_testing/evidence/s22-qa-2026-12-17/` |
| 0.2 | 2026-12-17 | Developer fix theo work order PM; thêm mục 5 Fix, chuyển trạng thái **In Review** (chờ QA retest) | Developer fix Sprint 22 — xem mục 5 |
| 0.3 | 2026-12-17 | QA retest trên baseline fix (TR-S22-001 1.1): Pass phần lỗi gốc — chuyển trạng thái **Verified/Done** (PM tự quyết đóng item) | QA retest 2026-12-17; TR-S22-001 1.1; evidence `../08_testing/evidence/s22-qa-2026-12-17/retest/` |
