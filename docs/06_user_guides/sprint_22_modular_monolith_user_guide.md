| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | UG-S22-001 / User Guide / Sprint 22 (`sprint_22_modular_monolith`) / theo [TEMPLATE](TEMPLATE.md) 1.2 |
| Trạng thái / phiên bản / cập nhật | Final theo **TR-S22-001 1.3** (QA verdict PASS; 0 Critical/High; còn 1 Low Reopened `BUG-712` → Sprint 23/backlog; AC-S22-01…10 10/10 Pass; F-09 Blocked baseline BUG-186; QR valid Not Run browser) và **REV-S22-001 1.1** (PM DoD PASS — đủ điều kiện đóng Sprint theo DoD gate; nghiệm thu người dùng/A-S22/Q-S22 Pending) / **1.1** / 2026-12-18 |
| Owner / reviewer | `sdlc-pm` / **Self-reviewed** (không ký thay QA/khách hàng) |
| Đầu vào | [TR-S22-001 1.3](../sprints/sprint_22_modular_monolith/08_testing/02_TR-S22-001_modular_monolith_acceptance.md) · [CONF-S22-001](../sprints/sprint_22_modular_monolith/04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) · [SYSTEM_BLUEPRINT](../system/architecture/SYSTEM_BLUEPRINT.md) 2.0 · [REV-S22-001 1.1](../sprints/sprint_22_modular_monolith/09_review/01_REV-S22-001_modular_monolith_dod_review.md) |
| Đọc trước / đọc tiếp | [TEMPLATE.md](TEMPLATE.md) · [docs/README.md](../README.md) → [Sprint 22 reading guide](../sprints/sprint_22_modular_monolith/00_READING_GUIDE.md) |

# Hướng dẫn sử dụng open-erp — Modular Monolith cho doanh nghiệp vừa và nhỏ (Sprint 22)

> Phạm vi: cách sử dụng hệ thống sau khi chuyển từ kiến trúc plugin/microservice sang **modular monolith**: một web app duy nhất, 10 module nghiệp vụ in-process, quản trị phân hệ tại `/settings/modules`, không còn Plugin Manager/plugin container/plugin token.
> **Lưu ý trung thực:** ảnh và kết quả luồng dưới đây lấy từ các lần QA thật trên tenant `qa-s22-demo` (PostgreSQL + Redis thật, Desktop `1440×1000`, Mobile `390×844`; ảnh trong guide copy từ TR-S22-001 1.1, các luồng đã được QA retest hồi quy ở TR 1.2/1.3). Trạng thái hiện hành: QA verdict **PASS** cho **TR-S22-001 1.3** (0 Critical/High; AC-S22-01…10 10/10 Pass; còn **`BUG-712` Low Reopened** — trùng id `workflow-screen-icon-13` ở tab Luồng, chuyển Sprint 23/backlog; F-09/TC-S22-013 Blocked do baseline `BUG-186`; QR `dtv1` valid chưa kiểm đường browser), **`AC-S22-07` Pass** bằng chạy thật `npm run sme:up` trên volume sạch (4/4 container healthy, `sme:doctor` 13/13, backup→restore, đo RAM/startup thật); PM DoD **REV-S22-001 1.1 PASS — đủ điều kiện đóng Sprint theo DoD gate**, nhưng nghiệm thu người dùng/khách hàng và xác nhận A-S22/Q-S22 vẫn **Pending** (PM không ký thay).

## 1. Thông tin cơ bản

| Trường | Nội dung |
| :--- | :--- |
| Phiên bản guide | 1.1 / 2026-12-18 (Final theo TR-S22-001 1.3 + REV-S22-001 1.1) |
| Đối tượng sử dụng | Quản trị doanh nghiệp (`TENANT_ADMIN`), nhân viên nghiệp vụ dùng các module, người điền form công khai |
| Prerequisite | Đã cài đặt open-erp (xem [local_setup_guide](../07_deployment_guides/local_setup_guide.md) hoặc [docker_deployment_guide](../07_deployment_guides/docker_deployment_guide.md)); đăng nhập tài khoản tenant; module tương ứng đang **ACTIVE**. Với cụm SME 4 container: chạy `npm run sme:up`, rồi hoàn tất first-run tại `/setup` bằng bootstrap secret trong `.env` (không chia sẻ giá trị secret) |
| Tenant / CSDL | Ảnh chụp từ tenant QA `qa-s22-demo` trên DB sạch (Flyway V1–V12.12.0, schema `public` + `tenant_id` + RLS fail-closed), Redis thật; sản phẩm thực tế dùng tenant/domain của doanh nghiệp |
| Tài khoản mẫu | `qa-admin@example.com` (`TENANT_ADMIN`); mật khẩu chỉ truyền khi tạo/đăng nhập, **không** ghi trong tài liệu/ảnh |
| Nền tảng | Desktop `>= 1280px` (chính) và Mobile `390×844` (menu drawer, bảng/drawer module, public form) |
| Nguồn ảnh | Copy từ `08_testing/evidence/s22-qa-2026-12-17/` (1.0 + `retest/`) vào [`assets/sprint_22/`](assets/sprint_22/); bản gốc nằm trong TR-S22-001 canonical |

## 2. Danh sách luồng nghiệp vụ

| STT | Luồng nghiệp vụ | Vai người thực hiện | Mục đích ngắn | Bằng chứng |
| :-- | :--- | :--- | :--- | :--- |
| 1 | Đăng nhập và mở bảng điều khiển | `TENANT_ADMIN` | Xác nhận hệ thống một web app, 10 phân hệ sẵn sàng | TR-S22-001 1.3 / F-02 |
| 2 | Quản trị phân hệ: xem, lọc, sắp xếp, bật/tắt module | `TENANT_ADMIN` | Thay thế Plugin Manager bằng `ModuleRegistry` + `tenant_modules` | TR-S22-001 1.3 / F-03, F-04 |
| 3 | Mở module nghiệp vụ và deep link | `TENANT_ADMIN` | Route `/apps/<module>` và bundle tĩnh same-origin `/modules/<key>/main.js` | TR-S22-001 1.3 / F-06 |
| 4 | Dùng module nghiệp vụ tiêu biểu (Kho, Biểu mẫu, Quy trình, Nhân sự) | `TENANT_ADMIN` / vai nghiệp vụ | Kiểm chứng dữ liệu thật trên schema thống nhất | TR-S22-001 1.3 / F-06, F-10, F-12 |
| 5 | Gửi biểu mẫu công khai và tự động mở quy trình | Người điền form (không cần đăng nhập) | Public Surface Bearer + outbox in-process → workflow instance | TR-S22-001 1.3 / F-07, F-08 |
| 6 | Giao diện tiếng Anh, chế độ tối và menu mobile | `TENANT_ADMIN` | 100% i18n, theme switcher, drawer mobile với ID ổn định | TR-S22-001 1.3 / F-16 |

## 3. Chi tiết từng luồng

### 3.1. Luồng 1 — Đăng nhập và bảng điều khiển

1. Mở `http://<domain>/login`, nhập email và mật khẩu tài khoản tenant.
2. Sau khi đăng nhập, hệ thống chuyển về `/dashboard`. Sidebar hiển thị mục **Quản lý phân hệ** (route `/settings/modules`) thay cho mục Plugin Manager cũ.

![Đăng nhập open-erp trên Desktop](assets/sprint_22/retest-f02-login-desktop.png)

![Bảng điều khiển sau đăng nhập](assets/sprint_22/retest-f02-dashboard-desktop.png)

### 3.2. Luồng 2 — Quản trị phân hệ tại `/settings/modules`

1. Mở **Quản lý phân hệ** (`/settings/modules`). Bảng liệt kê 10 module in-process (`catalog`, `org-structure`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`, `inventory`) kèm trạng thái, nền tảng, tìm kiếm/lọc/sắp xếp, ẩn/hiện cột, đổi thứ tự cột và số dòng/trang. Mọi trạng thái (q, status, platform, sort, page, size, cols, colOrder) đồng bộ lên URL, giữ nguyên khi F5/Back/Forward.
2. Bấm chuột phải một dòng (Desktop) hoặc nút thao tác dòng (Mobile) để mở context menu: Xem chi tiết, Bật/Tắt, Sao chép mã, Tải lại.
3. Mở drawer chi tiết (`?drawer=detail&module=<key>`) để xem mô tả, phụ thuộc, quyền và trạng thái. Mở drawer xác nhận (`?drawer=toggle&module=<key>`) để bật/tắt.

![Danh sách 10 phân hệ trên Desktop](assets/sprint_22/retest-f03-module-admin-list-desktop.png)

![Context menu chuột phải trên bảng phân hệ](assets/sprint_22/f03-context-menu-desktop.png)

![Danh sách phân hệ trên Mobile 390x844](assets/sprint_22/f04-module-admin-list-mobile.png)

4. **Khi tắt module có module phụ thuộc đang bật** (ví dụ `org-structure`): hệ thống trả lỗi 409 `MODULE_DEPENDENCY_CONFLICT`, hiển thị thông báo đã nội suy tên phân hệ phụ thuộc và **không** đổi trạng thái.
5. **Khi tắt module lá** (ví dụ `inventory`): xác nhận thành công, trạng thái chuyển `INACTIVE`, menu phân hệ bị ẩn, gọi API của module trả `403 MODULE_DISABLED_FOR_TENANT` (`params.module = inventory`). Bật lại để menu và API hoạt động trở lại.

![Xác nhận tắt phân hệ có phụ thuộc — lỗi 409](assets/sprint_22/retest-f03-dependency-409-desktop.png)

![Phân hệ inventory đã tắt trong danh sách](assets/sprint_22/retest-f03-inventory-disabled-list-desktop.png)

![Bật lại phân hệ inventory](assets/sprint_22/retest-f03-inventory-reenabled-desktop.png)

> Lưu ý: API `GET/PUT /api/v1/tenant/modules[/{key}]` dùng `expected_version` để chống ghi đè đồng thời và ghi audit; platform admin xem danh mục tại `/platform/modules` và bật/tắt theo tenant qua `/platform/tenants` → drawer “Cấu hình hạn mức khách thuê” hoặc API `GET/PUT /api/v1/platform/tenants/{tenantId}/modules[/{key}]`. QA đã kiểm thực tế F-05 ở TR-S22-001 1.3 (25/25 Pass: UI Desktop + Mobile, API 200, audit `PLATFORM_MODULE_DISABLE/ENABLE`, DB `source=PLATFORM`, cleanup `platform_super_admins=0` sau test). Tài khoản platform tạm được tạo theo cơ chế `admin-cli bootstrap` + support session audited và cần được dọn sau khi kiểm tra.

### 3.3. Luồng 3 — Mở module nghiệp vụ và deep link

1. Mở một phân hệ từ sidebar hoặc trực tiếp `/apps/<module-key>` (ví dụ `/apps/org-structure`, `/apps/office-webapp`, `/apps/inventory`). Host chuyển tới `/settings/apps/<module-key>` và nạp bundle tĩnh `/modules/<module-key>/main.js` (cùng origin, không còn `/api/v1/plugins/runtime` hay `plugin_token`).
2. Các đường dẫn cũ `/apps/organization` → tự chuyển `/settings/apps/org-structure`; `/apps/office` → `/settings/apps/office-webapp`.
3. Trong module Inventory, URL canonical không còn nhân đôi `/apps/inventory` (ví dụ `/settings/apps/inventory/warehouses`, `/settings/apps/inventory/skus`, `/settings/apps/inventory/stock`).

![Deep link phân hệ org-structure trên Desktop](assets/sprint_22/retest-f06-org-structure-deeplink-desktop.png)

### 3.4. Luồng 4 — Module nghiệp vụ tiêu biểu

- **Kho (`inventory`)**: xem danh sách kho, SKU, tồn kho; dữ liệu tạo mới qua API/UI hiển thị đúng trên UI Sprint 13 đã chuẩn hóa.

![Danh sách kho Inventory trên Desktop](assets/sprint_22/retest-f06-inventory-warehouses-desktop.png)

![Phân hệ Inventory trên Mobile](assets/sprint_22/retest-f06-inventory-mobile.png)

- **Biểu mẫu (`form`)**: tab **Câu trả lời** hiển thị các response đã nộp (từ form công khai hoặc nhập liệu).
- **Quy trình (`workflow`)**: tab **Lượt chạy** hiển thị các instance được tạo tự động từ sự kiện `form.response.submitted`; bấm **Mở** trên một dòng (selector ổn định `#workflow-screen-btn-open-<runId>`) để xem tiến trình chi tiết. (Đã sửa `BUG-704` — `GET /api/v1/workflow/triggers` và `/instances/{id}` trả JSON hợp lệ, không còn field Hibernate `$$_hibernate_*`; QA TR 1.2/1.3 Verified. Lưu ý còn `BUG-712` Low: id icon sửa `workflow-screen-icon-13` trùng giữa các dòng tab Luồng — không ảnh hưởng thao tác tay.)
- **Nhân sự (`employee`)**: danh sách nhân viên, cập nhật hồ sơ, cấu hình trường, campaign/onboarding/privacy đã hoạt động trở lại sau fix Sprint 22.

![Danh sách lượt chạy quy trình](assets/sprint_22/retest-f06-workflow-runs-desktop.png)

![Danh sách câu trả lời biểu mẫu](assets/sprint_22/retest-f06-form-responses-desktop.png)

### 3.5. Luồng 5 — Form công khai và tự động mở quy trình

1. Quản trị viên tạo biểu mẫu và bấm **Công bố** (`POST /api/v1/form/forms/{id}/publish`). Trạng thái lưu thật vào DB (`PUBLISHED`).
2. Chia sẻ link công khai `http://<domain>/public/forms/<tenant-slug>/<form-slug>` (không cần đăng nhập, không có `plugin_token` trên URL).
3. Trang công khai tải bundle `/modules/form/main.js` + `/modules/form/styles.css`, gọi `POST /api/v1/public/session/form` để nhận Public Surface Bearer (15 phút), rồi tải form qua `GET /api/v1/form/public/forms/<slug>`.
4. Người dùng điền và gửi form. Response được lưu trong schema thống nhất (`tenant_id` + RLS); sự kiện `form.response.submitted` được ghi vào `module_outbox_events` trong cùng transaction.
5. Relay in-process (mặc định mỗi 5 giây) phân phối sự kiện tới subscriber Workflow; nếu có trigger khớp, workflow instance được mở tự động (idempotent theo `event_id`). QA đã xác nhận end-to-end: submit trên browser (Desktop + Mobile) → outbox `DELIVERED` → instance `COMPLETED`.
6. **Thông báo lỗi/trạng thái đã Việt hóa đầy đủ (sau fix BUG-705, QA TR 1.2/1.3 Verified):** form nháp hiển thị “Biểu mẫu chưa được phát hành hoặc hiện không khả dụng.”; slug không tồn tại hiển thị “Không tìm thấy biểu mẫu.”; cột trạng thái ghi form hiển thị `Bỏ qua` cho `SKIPPED` (dictionary `/modules/form/i18n/{vi,en}.json` đủ 5006 key, khớp nguồn).

![Form công khai hiển thị thành công trên Desktop](assets/sprint_22/retest-f07-public-form-success-desktop.png)

![Form công khai trên Mobile](assets/sprint_22/retest-f07-public-form-success-mobile.png)

### 3.6. Luồng 6 — Ngôn ngữ, giao diện tối và menu mobile

1. Mở menu người dùng (góc trên phải, `#core-user-menu-btn`): đổi ngôn ngữ (Vi/En) và chế độ giao diện (System/Light/Dark). Các control có ID ổn định (`#core-user-menu-language`, `#core-user-menu-theme-mode-dark`, ...).
2. Trên Mobile `390×844`, mở nút menu để dùng navigation drawer: điều hướng trang, đổi ngôn ngữ/theme, đăng xuất; các nút theme/language trong drawer cũng có ID ổn định, không trùng với menu desktop.

![Chế độ tối trên Desktop](assets/sprint_22/retest-f16-theme-dark-desktop.png)

![Navigation drawer trên Mobile](assets/sprint_22/retest-f16-mobile-nav-drawer-mobile.png)

## 4. Vận hành & lưu ý đã biết

- **Kiến trúc**: một backend Quarkus (`src/backend` gồm Core + 10 module lib in-process), một web dist (`src/frontend/web/dist/web/browser` + `dist/modules/<key>`), một PostgreSQL (schema `public` + `tenant_id` + RLS fail-closed), một Redis. Hạ tầng SME gồm **4 container** (`postgres-primary`, `redis`, `backend`, `web`) qua `docker-compose.yml` + `scripts/sme/*`.
- **Khởi chạy cụm SME & first-run**: chạy `npm run sme:up` (alias `make up`) — lần đầu script tự sinh `.env` (gồm `OPENERP_DEPLOYMENT_MODE=SINGLE_COMPANY` và `OPENERP_BOOTSTRAP_SECRET` 48 ký tự hex; file gitignored, không in secret ra log) và cặp khóa JWT local; sau khi 4 container healthy, mở `http://localhost:8080/setup`, nhập bootstrap secret đọc từ `.env` (hoặc dùng header `X-OPENERP-BOOTSTRAP-SECRET` với API `POST /api/v1/setup/first-run`), hoàn tất tạo doanh nghiệp + tài khoản quản trị → `/api/v1/setup/status` đạt `READY` 10/10 module → đăng nhập bình thường. Kiểm tra sức khỏe: `npm run sme:status`, `npm run sme:doctor`; sao lưu: `npm run sme:backup`; khôi phục: `npm run sme:restore -- backups/<file>.dump --yes` (vào DB sạch).
- **Trạng thái hạ tầng SME (AC-S22-07 — Pass, TR-S22-001 1.3)**: `npm run sme:up` thật trên volume Postgres sạch **exit 0 (218s), 4/4 container healthy**, `sme:status` yes, `sme:doctor` **13/13 PASS**; Flyway 79 migration → `v12.12.0` + đủ 5 role control-plane; `/q/health/ready` 200 UP (DB primary/read + Redis); first-run 16/16 → READY 10/10; backup dump 817.586 B → restore vào DB sạch **155 bảng/818 dòng** khớp nguồn + negative `TARGET_NOT_EMPTY`; RAM static limit 3,375 GiB ≤ 4 GB, RSS steady ~581,4 MiB; cold boot lần đầu app `started in 134,280s` / backend healthy ≤145,3s (advisory vượt mục tiêu đề xuất 60s/120s trên máy dev Windows/Docker Desktop), warm restart 9,874s / ready 11,06s / healthy 11,78s.
- **Bug đã đóng & còn mở**: `BUG-704` (TypedStore lộ field Hibernate), `BUG-705` (form i18n 13 key), `BUG-706` (stable ID topbar/drawer/tab/form rows), `BUG-707` (env onboarding/bootstrap secret/frontend URL/healthcheck), `BUG-708` (web image build `@angular/core`), `BUG-709` (thiếu role control-plane trên DB sạch), `BUG-710` (read datasource readiness DOWN), `BUG-711` (storage dir doctpl/form trong container), `BUG-713` (platform tenant modules API 404) đều **Verified/Done** (cùng 15 bug `BUG-689…703` vòng 1). Còn **1 bug Low mở**: `BUG-712` — id `workflow-screen-icon-13` trùng giữa các dòng tab Luồng workflow (owner `sdlc-developer`, đích Sprint 23/backlog, không chặn chức năng).
- **Hạn chế đã biết khác**: log Hibernate metadata probe ERROR cho 10 PU lúc boot (đã chấp nhận D-S22-PM-02, ứng dụng vẫn boot và health UP); `plugins/*/src/main/resources/META-INF/resources/**` là build output legacy không được phục vụ runtime; **F-09/TC-S22-013** chấm công punch E2E còn Blocked do baseline `BUG-186` (`plg_attendance_employee_refs` chưa có sync — kiosk device/session/scope/token đã Pass); QR `dtv1` valid chưa kiểm đường browser (invalid token 404 + signed download Pass, backend test W10 bổ trợ); platform admin UI đã QA kiểm thực tế F-05 (cần `admin-cli bootstrap` + support session audited, dọn tài khoản/support session sau khi dùng); F-13 permission-negative đã Pass trên backend SAAS tạm cô lập vì cụm SME mặc định `SINGLE_COMPANY` không có API đăng ký/tạo user mới.
- **Xác nhận người dùng**: các giả định `A-S22-01…10` và câu hỏi `Q-S22-01…13` trong CONF-S22-001 vẫn **Pending**; nghiệm thu khách hàng **Pending** — xem [REV-S22-001 1.1](../sprints/sprint_22_modular_monolith/09_review/01_REV-S22-001_modular_monolith_dod_review.md) trước khi chốt phạm vi sản phẩm.
