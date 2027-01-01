# [TR-S14-001] Báo cáo kiểm thử Sprint 14 — Module CRM #11 in-process (`sprint_14_plugin_crm`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TR-S14-001` / Test Report / Sprint 14 — `sprint_14_plugin_crm` |
| Trạng thái / phiên bản / cập nhật | **PASS — QA retest carry-over Sprint 14→15 ở lượt vòng 11 (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12):** fix `BUG-842`/`TASK-829` (shared PageHeader `min-w-24` + `max-w-full`) + 5 ticket carry-over **Verified** — `BUG-842` High (CRM Receivables mobile `390×844`: h1 **144×20/1 dòng** "Công nợ phải thu", header **81px**, footer **725–835** visible, overflow 0, 1 visible h1, touch 81/0 bad, 0 console.error), `BUG-835` Low (Leads mobile 85×60/3 dòng, desktop 186×20, rail 840×700 150×40 — không hồi quy), `BUG-815` Medium (bin-aware SIMPLE/FULL_TREE/NONE; API live 35/35; r10 backend inventory 19 class / 60 test kế thừa — backend source diff 0), `BUG-832` Medium (parallel aging 5 vòng/burst 12 request 200, 1 processed/outbox per account, 0 duplicate/500; browser fresh/warm; API 11/11), `BUG-836` Low (docs-only cross-check 6/6, code diff 0), `BUG-837` Low (host==image==served 435/435, token `d4c0b063f94a0b0e`, selector parity 834/834 + 11 module 0 diff); browser **95/95** (0 app console.error; 18 màn × 4 viewport + 840×560 + employee/roles/core/inventory); API targeted 47/47; static 37/37; cache 9/9; 26 ảnh mới + 8 JSON/TXT + manifest (md5 unique/cross-dir overlap 0); **QA sign-off retest carry-over PASS**; Sprint 14 closure 1.10 giữ nguyên lịch sử; TR vẫn là TR canonical duy nhất / `1.12` / `2026-12-28` |
| Owner / tester / reviewer | `sdlc-qa` / `sdlc-qa` / PM Gate DoD **Pending** (Sprint 14 đã Closed theo `REV-S14-003` 3.0/`REV-S14-007` 1.0/`TR-S14-001` 1.10 — giữ nguyên lịch sử; QA retest vòng 11 carry-over Sprint 14→15 ngày 2026-12-28 theo work order PM trên baseline `0f9a9ed0`, `TR-S14-001` 1.12; kết quả retest carry-over **PASS — PM verified 2026-12-28; GitHub Closed; PR #221 open**; QA không đóng issue/không commit/push; QA không ký thay Owner/khách hàng) |
| Baseline | HEAD `0f9a9ed0bb36699044e64106f86f0ea6a4b043b1` branch `fix/sprint-14-carryover-bugs` (commit "fix(shared-ui): prevent PageHeader title collapse on mobile with action buttons (BUG-842/TASK-829)", parent `3259917d`), working tree `STATUS_LINES=0` (`00-baseline-before-deploy.txt`); diff r10 `c6d55568..0f9a9ed0` 42 file: **code sản phẩm duy nhất** `src/frontend/shared/components/page-header/page-header.component.html` (2 dòng: title `min-w-0` → `min-w-24`, action wrapper thêm `max-w-full`); docs/items/evidence r10 + `BUG-842`/`TASK-829` + trạng thái item; **backend/migration/inventory/CRM source 0 file thay đổi**; host rebuild `node scripts/build-web-sme.mjs` exit 0 **191.3s** 11 module bundles; web image `openerp/openerp-web:sme-local` **`6f131b91b6d6`** (digest `sha256:6f131b91b6d6bc794192b71655162768577554f9df5bbe55fdf9df74932f34f3`, container start `2026-12-28T14:41:41Z` healthy) rebuild từ HEAD giữ nguyên PostgreSQL 16/Redis 7.2/volume; backend image **giữ `434312fe9ab4`** (source không đổi, container start `13:07:16Z` healthy); Flyway `V12.15.1`; token served **`d4c0b063f94a0b0e`** = host = image = sha256(11 module styles); index md5 `48f7d108ccc702268eda711a7a8605e9`; 4/4 SME healthy |
| Môi trường | Windows 10 Pro, Node 24, Java 21, Maven 3.9.12; PostgreSQL 16 (`openerp-postgres-primary` :5432, không reset), Redis 7.2 (`openerp-redis` :6379, không reset), `openerp-backend` :8088 (healthy), `openerp-web` :8080 (healthy) — 4/4 container SME healthy; Playwright chromium headless qua `e2e/node_modules/playwright`; log r11 `.tmp/qa-s14-r11/logs/` (`04-host-web-build.log` `HOST_WEB_BUILD_EXIT=0`, `01-docker-build-web.log` `BUILD_EXIT=0`, `02-compose-up.log` `UP_EXIT=0`, `03-deploy-check.txt`, `static-check-r11.log`, `api-r11.log`, `browser-r11.log`, `cache-check-r11.log`, `bug836-crosscheck-r11.log`, `evidence-md5-r11.log`, `i18n-check.log`, `audit-shared-ids.log`); r11 **không tạo DB/Redis test mới** (backend kế thừa r10 QA10 `openerp_test_s14_qa10_*` + `qa10-redis`); API/browser/cache r11 chạy trên live DB `openerp` tenant `qa-s14-crm` + Redis thật; không H2/mock DB |
| Tenant / tài khoản / role | Tenant QA riêng `qa-s14-crm` (`5e14c0de-0000-4000-8000-000000000001`), 11 user `qa-s14-*@example.com` (TENANT_ADMIN ×2, TELESALES, SALES_REP, SALES_MANAGER, BRANCH_MANAGER, AR_ACCOUNTANT, CFO, CS_STAFF, AUDITOR, CRM_ADMIN); 11/11 module ACTIVE; 7 role có `workflow:task:action` (5 role nghiệp vụ + `TENANT_ADMIN`/`TENANT_OWNER`; 4 role non-approver=0); **r7: global role `AR_ACCOUNTANT` về seed 27 permission (26 `crm:*` + `workflow:task:action`) sau khôi phục của Dev; live AR = 27 (JWT + SQL); `GET /api/v1/auth/me` không tồn tại (404 `NOT_FOUND`) — quyền đo từ JWT + SQL; tenant `qa-s22-demo` admin `qa-admin@example.com` dùng kiểm chứng cross-tenant (chỉ PUT bị 409, không ghi dữ liệu)**; credential QA chỉ lưu `.tmp/qa-s14*/state.json` + `.tmp/qa-s14-r7/state.json` + `.tmp/qa-s14-r8/state.json` + `.tmp/qa-s14-r9/state.json` + `.tmp/qa-s22-r3-creds.json` (không ghi vào TR/log/ảnh); **r8:** 11/11 login 200 — admin/admin2 183/63, telesales 10/10, salesrep 35/35, salesmgr 43/42, branchmgr 49/48, **ar 27/26** (26 `crm:*` + `workflow:task:action`), cfo 34/33, cs 19/19, auditor 25/25, crmadmin 64/63; global role `AR_ACCOUNTANT` 27; role tenant tạm `QA8_REVOKE_*`/`QA8_TENANT_ROLE_*` tạo rồi xoá sạch cuối flow; **r9:** 11/11 login 200 — admin/admin2 183/63, telesales 10/10, salesrep 35/35, salesmgr 43/42, branchmgr 49/48, **ar 27/26** (26 `crm:*` + `workflow:task:action`), cfo 34/33, cs 19/19, auditor 25/25, crmadmin 64/63; global role `AR_ACCOUNTANT` 27; role tenant tạm `QA9_REVOKE_*`/`QA8_TENANT_ROLE_*` tạo rồi xoá sạch cuối flow; inbox admin ALL 44 = SQL 44 pending |
| Báo cáo canonical | **File này là TR duy nhất của Sprint 14**; mọi retest cập nhật cùng file, tăng version, giữ lịch sử (1.0–1.11 lưu trong §10); `TR-S15-001` vẫn Reserved |
| Đọc trước / đọc tiếp | `CONF-S14-001` 3.1 (`AC-01..AC-34`), `TP-S14-001` 1.7, `TRACE-S14-001` 1.3, `DES-ARCH/DB-S14-001` 1.3, `DES-API-S14-001` 1.4 §5.3/§5.18/§5.19, `DES-UI-S14-001` 1.2, `ADR-S14-002` 1.4, `DEP-CRM-001` 1.7, `00_HANDOFF-S14-DEV.md` 1.0, `TASK-824..829` (#214–#220), `BUG-815` (#212), `BUG-832` (#213), `BUG-835` (#200), `BUG-836` (#201), `BUG-837` (#202), `BUG-842` (#219), `REV-S14-007` 1.0, `BUG-810..841`, `TR-S14-001` 1.11 (lịch sử) |

> **Quy tắc bất biến (theo [agent_qa.md](../../../../.agents/rules/agent_qa.md) §2):** mỗi sprint chỉ có một TR canonical. Mọi lần chạy lại, retest, sửa bug, bổ sung ảnh hoặc QA lại UI đều cập nhật **file này**, tăng version và ghi lịch sử; không tạo report thứ hai. Kết quả chỉ dùng `Pass`/`Fail`/`Blocked`/`Not Run`; không Pass cho `Not Run`/`Blocked`; không sign-off khi còn `Critical`/`High` mở.

## 0. Tài khoản test và dữ liệu test (đọc trước khi test)

### 0.1. Môi trường truy cập

| Hạng mục | Giá trị |
| :--- | :--- |
| Ứng dụng / URL | Web `http://localhost:8080` (SPA same-origin, API `/api/v1` qua nginx → backend :8088); đăng nhập `http://localhost:8080/login`; backend health `http://localhost:8088` |
| Tenant | `QA S14 CRM` — slug `qa-s14-crm`, UUID `5e14c0de-0000-4000-8000-000000000001` (tenant QA riêng, additive; không đụng tenant khác) |
| Module / phân hệ ACTIVE | 11/11: `catalog`, `org-structure`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`, `inventory`, `crm` |
| Hạ tầng / baseline | Stack SME local 4 container (`openerp-web`, `openerp-backend`, `openerp-postgres-primary`, `openerp-redis`); r9 rebuild từ baseline `dbc7256b`: backend image `7658f25155ab` + web image `1980cdac4640` (2026-12-28 16:02–16:04 +07); PostgreSQL 16 + Redis 7.2 thật, giữ nguyên volume `openerp-pgdata`/`openerp-storage` (không reset; PG/Redis started 2026-12-28T02:19:57Z) |
| Cảnh báo phạm vi | Repo public — **không** ghi token/mật khẩu/JWT/secret vào TR/log/ảnh; credential QA chỉ lưu cục bộ trong `.tmp/qa-s14/state.json`, `.tmp/qa-s14-r3/state.json`, `.tmp/qa-s14-r4/state.json`, `.tmp/qa-s14-r5/state.json`, `.tmp/qa-s14-r7/state.json`, `.tmp/qa-s14-r8/state.json`, `.tmp/qa-s14-r9/state.json` + `.tmp/qa-s22-r3-creds.json` (gitignored, không commit); chỉ dùng cho local QA |

### 0.2. Tài khoản test

| # | Email | Nguồn cấp credential | Role claim | Vai trò | Permission chính (đếm từ `GET /api/v1/auth/me` sau đăng nhập) | Đăng nhập đã xác nhận |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | `qa-s14-admin@example.com` | Mật khẩu QA local sinh ngẫu nhiên, lưu `.tmp/qa-s14/state.json` (không ghi vào TR) | `TENANT_ADMIN` | Quản trị tenant (all) | 183 permission, 63 `crm:*` | HTTP 200 |
| 2 | `qa-s14-admin2@example.com` | Như trên | `TENANT_ADMIN` | Quản trị tenant thứ 2 (SoD maker-checker: duyệt template, đảo phiếu thu, approver khác cho SoD) | 183 / 63 `crm:*` | HTTP 200 |
| 3 | `qa-s14-telesales@example.com` | Như trên | `TELESALES` | Telesales (Lead only) | 10 / 10 `crm:*` | HTTP 200 |
| 4 | `qa-s14-salesrep@example.com` | Như trên | `SALES_REP` | Nhân viên bán hàng (data scope `OWN`) | 35 / 35 `crm:*` | HTTP 200 |
| 5 | `qa-s14-salesmgr@example.com` | Như trên | `SALES_MANAGER` | Trưởng nhóm (`TEAM`) | 43 / 42 `crm:*` | HTTP 200 |
| 6 | `qa-s14-branchmgr@example.com` | Như trên | `BRANCH_MANAGER` | Quản lý chi nhánh (`BRANCH`) | 49 / 48 `crm:*` | HTTP 200 |
| 7 | `qa-s14-ar@example.com` | Như trên | `AR_ACCOUNTANT` | Kế toán công nợ | 27 / 26 `crm:*` | HTTP 200 |
| 8 | `qa-s14-cfo@example.com` | Như trên | `CFO` | Giám đốc tài chính | 34 / 33 `crm:*` | HTTP 200 |
| 9 | `qa-s14-cs@example.com` | Như trên | `CS_STAFF` | Chăm sóc khách hàng (Ticket) | 19 / 19 `crm:*` | HTTP 200 |
| 10 | `qa-s14-auditor@example.com` | Như trên | `AUDITOR` | Kiểm toán chỉ đọc + export | 25 / 25 `crm:*` | HTTP 200 |
| 11 | `qa-s14-crmadmin@example.com` | Như trên | `CRM_ADMIN` | Quản trị cấu hình CRM | 64 / 63 `crm:*` | HTTP 200 |

- User ID QA: `5e14c000-0000-4000-8000-000000000001` … `…0011` (admin → admin2), gán trong bảng `user_roles` theo role code hệ thống (`roles.tenant_id IS NULL`).
- Không ghi JWT/refresh token/mật khẩu/hash vào TR, ảnh hay log; script QA đọc credential từ `.tmp/` lúc chạy.
- **Bổ sung lượt retest vòng 3 (IR-02):** quan sát `GET /api/v1/auth/me` trên baseline `73cf7c4f`: 6 vai trò nghiệp vụ (`CFO`, `AR_ACCOUNTANT`, `CRM_ADMIN`, `SALES_MANAGER`, `BRANCH_MANAGER`, `AUDITOR`) có `crm:audit:read=true` nhưng **`workflow:task:action=false`**; `admin`/`admin2` (`TENANT_ADMIN`) có `workflow:task:action=true`. Tenant fallback riêng `qa-s14-fb` (`5e14fb00-0000-4000-8000-000000000001`): `qa-s14-fb-admin@example.com` (`TENANT_ADMIN`), `qa-s14-fb-owner@example.com` (`OWNER` trong `user_tenants`), `qa-s14-fb-cfo-inactive@example.com` (`CFO`, `users.status='INACTIVE'`) — dùng cho kịch bản fallback `TENANT_ADMIN`/`TENANT_OWNER` và lọc inactive/tenant-scoped; không ghi mật khẩu vào TR.
- **Bổ sung lượt retest vòng 4 (`TASK-818`):** sau deploy baseline `a275a6cd`, seeder CRM cấp `workflow:task:action` cho 5 vai trò nghiệp vụ `SALES_MANAGER`/`BRANCH_MANAGER`/`AR_ACCOUNTANT`/`CFO`/`CRM_ADMIN` + `TENANT_OWNER`/`TENANT_ADMIN` (SQL `role_permissions` =1; 4 role `TELESALES`/`SALES_REP`/`CS_STAFF`/`AUDITOR` =0) và xóa 11 key `sec:ctx:*` cũ. Tổng permission tăng +1 ở 5 vai trò nghiệp vụ (43/42, 49/48, 27/26, 34/33, 64/63); số `crm:*` **không đổi**; 4 role không approver giữ nguyên (10, 35, 19, 25) và `admin`/`admin2` 183/63. Token cũ trước deploy (JWT không có `workflow:task:action`) vẫn gọi inbox 200 nhờ context dựng lại từ PostgreSQL; `salesrep` 403; login mới có permission đúng.
- **Bổ sung lượt retest vòng 5 (`TASK-819`):** permission/seeder không đổi so với r4 (5 role nghiệp vụ +1 `workflow:task:action`; `crm:*` không đổi; `CFO` 34/33, `CRM_ADMIN` 64/63, `SALES_MANAGER` 43/42, `BRANCH_MANAGER` 49/48, `AR_ACCOUNTANT` 27/26; 4 role non-approver không cấp; `admin`/`admin2` 183/63). API r5 xác nhận `CFO`/`CRM_ADMIN` vẫn 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` cho `/workflow/definitions`, `/workflow/instances`, `/form/forms`, `/iam/users`, `/iam/roles` và `inbox` 200; admin 5/5 endpoint 200; 5 role nghiệp vụ chỉ có `workflow:task:action` (không có `workflow:definition:manage`/`workflow:instance:read`).
- **Bổ sung lượt retest vòng 6 (`TASK-820`/`BUG-833`/`BUG-834`, additive, không xóa dữ liệu cũ):** fixture UI r6 (`fixtures-r6.mjs`, `ui-fixtures.json`): `cfoApproveDesktop` CLD 5.000.000 (account `fb76e964-a5c9-4658-b925-1b7c69368c3e`, task `c0596f53-67a0-439c-9c95-b7de1569d8df`), `cfoApproveMobile` CLM 3.000.000 (account `55618b6b-58ba-47a8-901c-b04ecbb068f7`, task `3d23905d-cae7-45bf-85f9-3c1d6ed96f3e`), `mergeApprove` MGD (source `4f5fb404-4357-438b-94aa-e33ee6733bf4`, task `25caff82-e490-4343-b52b-a68c6a0873f1`, assignee CRM_ADMIN), `orderApprove` ODA (order `a68e60d3-d60b-4218-9934-827d9a062a0d`, task `a2bbcbc6-929f-4e82-a5a4-019df8c66ed5`), `orderReject` ODR (order `12125d41-18bd-4ee7-ad16-560db193f49a`, task `8be05cbe-4d97-454d-8f93-728e4d5fd84f`); fixture API r6 T1..T4 (credit-limit/credit-override/merge/credit-limit reassign, additive trong tenant `qa-s14-crm`, task T1/T2/T3/T4 đã xử lý trong test API); `credit_override_enabled` bật tạm rồi restore về `false`. Không xóa dữ liệu cũ/không đụng tenant khác. **Ghi chú drift ngoài QA (`BUG-838`):** global role `AR_ACCOUNTANT` trên DB `openerp` bị đổi bởi tenant `qa-s22-demo` lúc 03:50:59 UTC thành 30 permission (26 `crm:*` + 4 `workflow:*`) — QA không sửa dữ liệu global role; fresh test DB `openerp_test_s14_qa6_crm` seed từ HEAD = 27 (`workflow:task:action` only).
- **Bổ sung lượt retest vòng 7 (`TASK-821`/`BUG-838`/`BUG-839`, baseline `1a831c67`):** permission về seed chuẩn: `ar` 27 (26 `crm:*` + `workflow:task:action`; 0 workflow admin), global role `AR_ACCOUNTANT` 27; 11/11 login 200; `admin`/`admin2` 183/63; `CFO` 34/33; `CRM_ADMIN` 64/63; `SALES_MANAGER` 43/42; `BRANCH_MANAGER` 49/48; 5 role nghiệp vụ có `workflow:task:action`, 4 role non-approver không. Quyền hiệu lực đo bằng JWT `permissions` claim khi login + SQL `role_permissions` vì **`GET /api/v1/auth/me` không tồn tại trên baseline (404 `NOT_FOUND`)** — ghi chú lịch sử ghi nguồn `/auth/me` là nhãn sai (§6.2). Tenant `qa-s22-demo` admin `qa-admin@example.com` dùng cho kiểm chứng cross-tenant IAM (chỉ PUT global role bị 409; không sửa dữ liệu tenant này).
- **Bổ sung lượt retest vòng 8 (`TASK-822`/`BUG-840`, baseline `a4a98b5f`, additive):** permission/role không đổi so với r7 — 11/11 login 200; `ar` 27 (26 `crm:*` + `workflow:task:action`), global role `AR_ACCOUNTANT` 27; admin/admin2 183/63, cfo 34/33, crmadmin 64/63, salesmgr 43/42, branchmgr 49/48, telesales 10/10, salesrep 35/35, cs 19/19, auditor 25/25; 5 role nghiệp vụ có `workflow:task:action`, 4 role non-approver không; quyền đo bằng JWT `permissions` claim + SQL (không dùng `/auth/me`). Role tenant tạm `QA8_REVOKE_*` (real API 403) và role tenant-owned `QA8_TENANT_ROLE_*` được tạo và xoá sạch cuối flow (`IAM_ROLE_DELETED`); CFO trở về 34 permission (`workflow:instance:read=false`).
- **Bổ sung lượt retest vòng 9 (`BUG-841`/`TASK-823` `IR-09`, baseline `dbc7256b`, additive):** permission/role không đổi so với r8 — 11/11 login 200; `ar` 27 (26 `crm:*` + `workflow:task:action`), global role `AR_ACCOUNTANT` 27; admin/admin2 183/63, cfo 34/33, crmadmin 64/63, salesmgr 43/42, branchmgr 49/48, telesales 10/10, salesrep 35/35, cs 19/19, auditor 25/25; 5 role nghiệp vụ có `workflow:task:action`, 4 role non-approver không; quyền đo bằng JWT `permissions` claim + SQL (không dùng `/auth/me` — 404 `NOT_FOUND`, ghi nhận ở `observations.authMeProbe`). Role tenant tạm `QA9_REVOKE_*` (real API 403) cấp rồi thu hồi `workflow:instance:read` và xoá sạch cuối flow (`IAM_ROLE_DELETED`), CFO trở về 34 permission (`workflow:instance:read=false`). Inbox admin ALL đếm được 44 task = SQL 44 pending tại thời điểm chạy. Credential r9 chỉ lưu cục bộ `.tmp/qa-s14-r9/state.json` (không ghi vào TR/log/ảnh).

### 0.3. Dữ liệu test / fixture

| Fixture | ID / mã | Tên / thuộc tính chính | Nguồn / seed |
| :--- | :--- | :--- | :--- |
| Chi nhánh | `8021677a-7475-450a-99e6-65a425b75258` (CN-HN) · `7cd0eeb5-7c74-4ef6-9605-add1a5281538` (CN-HCM) | Chi nhánh Hà Nội / Hồ Chí Minh | `setup-tenant.mjs` (SQL fixture) |
| Kho QA | `WH-QA-HN` `0cfe1cc7-1d77-423e-8f9c-f72856eb315a` · `WH-QA-HCM` `2470f186-09cc-4855-9b6b-dc2228a66e96` | Kho vật lý, `bin_mode=NONE` (workaround `BUG-815`; kho bin SIMPLE `WH-S14-*`/`WH-QA-BIN-*` chỉ dùng tái hiện) | `seed.mjs` (API) |
| SKU | `SKU-S14-001` `609e2d41-b444-416d-93fa-ca86b470219e` · `SKU-S14-002` `753659bf-f94a-46ae-a5dc-cf8756c2d80e` | Có tồn kho thật qua phiếu nhập `PURCHASE_IN` đã post | `seed.mjs` |
| Khách hàng | `ACC-S14-001` `026e299b-ab4d-40f5-98bd-bee1e1caf060` (Công ty Cổ phần Minh Phát, CN-HN, hạn mức 50.000.000) · `ACC-S14-002` `5f12fa1c-2ccd-4198-8666-eda3d22b6956` (Khách lẻ Nguyễn Lan — account của báo giá q3) · `ACC-S14-003`…`ACC-S14-005` | B2B/B2C, công nợ, hạn mức, địa chỉ, contact | `seed.mjs` |
| Lead | Seed `l1..l5` + lead additive; tổng **58** lead tại cuối lượt retest 2 (additive do các probe scope/referral/SoD/settings) | Đủ trạng thái, referrer 4 loại + referrer inactive fallback (Đỗ Văn Sơn) | `seed.mjs` + `api-retest.mjs` |
| Pipeline / Price list / SLA | `QA_SALES` `9884dba8-df8d-459d-8a52-4c394bcfa55b` (OPEN/NEGOTIATION/WON/LOST) · bảng giá QA · SLA HIGH | Dùng cho Kanban/guardrails/forecast | `seed.mjs` |
| Cơ hội | `direct` `986aed7b…`, `neg` `07e81b7b…`, `converted` `a4b7c0d5…` | Direct Q1, đàm phán, convert từ Lead | `seed.mjs` |
| Báo giá | `q1` `73388ca2…` (CONVERTED) · `q2` `622f1608…` (PENDING_APPROVAL, task `54c14851…`) · `q3` `e18034b2-ef8f-44e7-9ff8-0d13217bdd82` (báo giá có lịch sử link `template_code` UUID cũ `6ada41f1…`) · `q4` `f6eccd0e…` (APPROVED) + báo giá SoD additive mỗi lượt | Versioning, duyệt chiết khấu, watermark; tổng **15** báo giá cuối lượt | `seed.mjs` + `api-retest.mjs` |
| Đơn hàng | `SO-00001` `f8edac8a-c9f0-4762-8e05-7d928a9b9b11` (DELIVERED) · backorder `bac496bb…` (`SO-00004`) · cancel `acc21708…` · thiếu hàng `f655c827…` · vượt hạn mức `19cbe16b…` · merge SoD additive; tổng **12** đơn cuối lượt | SO confirm/reserve/delivery/backorder/cancel | `seed.mjs` + `api-retest.mjs` |
| Hợp đồng / Phiếu thu | HĐ `29aef3ca-fc7e-402a-b2ba-3514b3b9af98` (2 milestone, gắn SO1) · phiếu thu `e554bd31…`, `e3c3bf99…` · HĐ SoD additive; tổng **6** hợp đồng cuối lượt | AR ledger, allocation, aging | `seed.mjs` + `api-retest.mjs` |
| RMA | `RMA-00001` `de91d509…` (PENDING_APPROVAL, `CREDIT_NOTE`), `RMA-00002` `98a4ed95…` (`REFUND`), `RMA-00003` `a209ecb2…` | 3 hình thức, restocking fee, RETURN_IN | `seed.mjs` |
| Ticket | `TKT-00001` `28596a07…` (NEW), `TKT-00002` `ce7975ee…` + ticket additive; tổng **7** ticket cuối lượt | SLA summary, CSAT | `seed.mjs` + `api-retest.mjs` |
| Công nợ | 5 dòng receivable (aging `TRONG HẠN 2.500.000 {5} khách hàng`, outstanding 2.500.000) | AR aging 5 rổ | `seed.mjs` + `api-retest.mjs` |
| Mẫu chứng từ | `QA_BAO_GIA` `6ada41f1…` · `QA_DON_HANG` `7dc4b6a8…` · `QA_HOP_DONG` `948757fe…` · `QA_PHIEU_RMA` `3b8a79a9…` | Đã publish + approve (admin tạo, admin2 duyệt — SoD) | `seed.mjs` |
| Form động | `qa-lead-tenant` (CRM_LEAD, TENANT) + `qa-lead-branch-hn` (CRM_LEAD, BRANCH CN-HN) + 7 form TENANT `qa-crm-{account,opportunity,quotation,sales-order,contract,rma,ticket}-tenant` | 8 entity `CRM_*` đã publish; 3 tầng, system locked fields, render form động ở drawer | `api-retest.mjs` (publish qua API) |
| Email/outbox (retest vòng 2) | `crm_email_logs` **25** dòng; `crm_activities` **18** `EMAIL`/`EMAIL_SENT`; outbox `doctpl.email.sent`: 7 dòng lịch sử `source_module='core'` (không backfill, trước fix) + **18** dòng mới `source_module='document-template'` `DELIVERED`; `doctpl.output.issued`: 42 lịch sử `core` + **26** mới `document-template` `DELIVERED`; `crm_processed_events`: 18 `doctpl.email.sent` + 26 `doctpl.output.issued` | Mail mock `OPENERP_MAIL_MOCK=true`; gửi từ drawer UI + API + probe replay | `api-retest.mjs`, `probe-824.mjs`, `probe-825.mjs`, `browser-flows.mjs` |
| Nhân viên | `EMP-S14-001`…`EMP-S14-014` (gồm `EMP-S14-014` gắn manager `empSalesMgr` cho test SoD; `empInactive` cho fallback referrer) | Data scope OWN/TEAM/BRANCH, referrer | `setup-tenant.mjs` + `seed.mjs` |

- **Cách seed lại (script QA tạm, không commit, nằm trong `.tmp/qa-s14/`):** `node .tmp/qa-s14/setup-tenant.mjs` → `node .tmp/qa-s14/seed.mjs`. Dữ liệu QA **additive** trên tenant `qa-s14-crm`; không xóa/reset dữ liệu tenant khác; không reset volume PostgreSQL/Redis. Lượt retest vòng 2 chỉ bổ sung fixture additive (email/activity/outbox, báo giá/hợp đồng/account merge SoD, lead/ticket do probe scope) — không xóa dữ liệu cũ.
- **Bổ sung lượt retest vòng 3 (IR-01/IR-02, additive, không xóa dữ liệu cũ):** account HCM sẵn có `ACC-S14-003` (Công ty HCM Đối Tác, CN-HCM) + lead HCM mới (`QA r3 HCM lead …`), hợp đồng HCM (`QA r3 HCM Contract …`) và hợp đồng CN-HN (`UI CFO …`) chờ duyệt, báo giá chờ duyệt `QUO-00023`/`QUO-00022`, RMA chờ duyệt `RMA-00009`, đơn vượt hạn mức `SO-00019` (credit override), account credit-limit 0 (`QA r3 Credit Limit …`), cặp account merge nguồn/đích (`QA r3 Merge Source/Target …`, đơn `SO-00018` DELIVERED + receivable mở), lead additive `QA r3…`; tenant fallback `qa-s14-fb` (§0.2). Số dòng danh sách tại thời điểm chạy r3: Leads **63**, Orders **20**, Contracts **19**, RMA **9**, Quotations **23**; không xóa tenant `qa-s14-fb`/dữ liệu cũ.
- **Bổ sung lượt retest vòng 4 (`TASK-818`, additive, không xóa dữ liệu cũ):** 2 phiếu nhập `PURCHASE_IN` bổ sung **40** SKU-S14-002 vào kho `WH-QA-HN` (`bin_mode=NONE`) để phục hồi tồn khả dụng sau các reservation ACTIVE tồn đọng của đơn DELIVERED cũ (không reset dữ liệu); báo giá/hợp đồng/RMA/đơn credit-override/credit-limit/merge additive mới cho API và UI fixture: đơn UI desktop `SO-00033`, đơn UI mobile retest `SO-00038`, đơn reject `SO-00035`, hợp đồng `CTR-00026`/`CTR-00027`, RMA `RMA-00012`/`RMA-00013`, account credit-limit UI `QA r4 UI Credit Limit …`, cặp merge UI `QA r4 Merge Source/Target …`; đơn/account phục vụ API r4 (OVAP/OVRJ/credit-limit/merge) và tenant fallback `qa-s14-fb`; `credit_override_enabled` bật tạm khi tạo fixture rồi **restore** về giá trị trước (`false`). Tổng dòng tại thời điểm chạy r4: Leads **63** (mobile filter `?status=NEW` 62), Orders **38**, Contracts **27**, RMA **13**; không xóa tenant `qa-s14-fb`/dữ liệu cũ, không reset volume.
- **Bổ sung lượt retest vòng 5 (`TASK-819`, additive, không xóa dữ liệu cũ):** fixture UI r5 (`api-r5.mjs` + `fixtures-r5b.mjs`): 3 account yêu cầu tăng hạn mức (`QA r5b Credit Limit UICLA/UICLR/UICLM` — duyệt desktop 5.000.000, từ chối desktop giữ 0, duyệt mobile 3.000.000), 2 cặp account merge nguồn/đích có receivable mở (`QA r5b Merge Source/Target UIMGA` duyệt desktop, `UIMGR` từ chối mobile), đơn vượt hạn mức `SO-0004x` (drawer order regression), hợp đồng `QA r5b UI UCD`, RMA `QA r5b UI RMA URD`, cùng fixture API regression r5 (quotation/contract/RMA/reversal/credit override/credit limit/merge/fallback); 2 đơn OBS-03/`BUG-832` repro `SO-00049`/`SO-00050` (account `ACC-OBS3-*`, `expected_delivery_date=2026-12-20`, đã DELIVERED) cho tái hiện race receivables. Số dòng sau r5 (trước OBS-03 repro): Leads **63**, Orders **48**, Contracts **31**, RMA **17**, Quotations **26**, Accounts **86**; sau OBS-03 repro +2 account/order. Không xóa tenant `qa-s14-fb`/dữ liệu cũ, không reset volume.
- **Bổ sung lượt retest vòng 7 (`TASK-821`, additive, không xóa dữ liệu cũ):** fixture UI r7 (`fixtures-r7.mjs`, `ui-fixtures.json`, chạy 2 lần additive): `cfoApproveDesktop` CLD 5.000.000 (account `fec38187-0ec4-4423-ba90-bb883289b6f8`, task `44f08a71-fb20-47f6-a412-fb3c50147b28`, instance `b9e4cc77-a1ff-4267-ae38-75aa9a836e14`), `cfoApproveMobile` CLM 3.000.000 (account `9405769a-b451-4690-a290-25559a19a42a`, task `56339c79-f8c7-4564-a221-3ed4f0779589`, instance `17670bcb-e42b-4548-9d83-a185ce0325d3`), `mergeApprove` MGD (source `ee82e22e-580f-43a9-b82b-381f5260b50f`, target `adf1a116-70dd-4a61-9907-6f7832ee39c5`, task `bc6fecc5-fb36-4a04-ba49-196339cf8415`, instance `6d72136f-1ae0-49eb-af77-affab6ad4d61`), `orderApprove` ODA (order `bce60d88-f2db-4438-81fb-7beb734e82e0`, account `6efc74ab-4177-4c92-b632-3ffdffb74624`, task `e44f83b4-8768-4d3f-a451-e49258047fa0`, instance `d0d694af-28a2-4a34-b43d-8eaed01e9924`), `orderReject` ODR (order `7432b6b1-fcf0-4214-b367-e307396d509c`, account `2328a43e-43cc-4f62-9060-4027b08aa9ad`, task `43f67e05-9ecd-4200-8d0e-b0f4c65878e2`, instance `a810f9da-7cf0-4cd6-8092-71cf3f4c8ef5`); fixture API r7 T1–T4 (credit-limit T1 `e572430a-…`/task `9fd03dbb-…`, T2 `fd35e669-…`/task `e72e5e5a-…`; merge T3 source `653fdc6e-…` target `351239f1-…`/task `37f0aec8-…`; T4 `845be282-…`/task `f9b60345-…` reassign→admin2) đã xử lý trong test API; `credit_override_enabled` bật tạm rồi restore `false`; role tenant tạm `QA7_PROBE_REVOKE_*` (`731784e6-…`) cho real API 403 tạo rồi xoá sạch (`IAM_ROLE_DELETED`). Không xóa dữ liệu cũ/không đụng tenant khác. **Ghi chú:** global role `AR_ACCOUNTANT` trên live DB đã được Dev khôi phục 27 permission trước r7 (audit SUCCESS lịch sử 1 row `0784c36c…` giữ nguyên).
- **Bổ sung lượt retest vòng 8 (`TASK-822`, additive, không xóa dữ liệu cũ):** fixture UI r8 (`fixtures-r8.mjs`, `ui-fixtures.json`): `cfoApproveDesktop` CLD 5.000.000 (account `6e5207e6-4e43-4aee-a14d-adfefd70666b`, task `1480ad67-dd55-405a-b7fd-3cc00cf36448`, instance `f8cc394c-4213-44fc-b5b7-6857538fbee3`), `cfoApproveMobile` CLM 3.000.000 (account `18f76e8c-12e2-4cc3-89d3-a79da067071e`, task `bdd14335-eb71-4c1c-97e0-abec1f468161`, instance `0b12d503-a644-4698-9d3e-56ee81a7d875`), `mergeApprove` MGD (source `e35b2c06-1a34-4962-b501-f1d0881fab21`, target `4cbe2dda-0fb3-4083-beff-4ba097c37748`, task `65acb5fc-3492-4c3c-a76a-3502f4d60792`, instance `c5701f02-cdf0-47a8-a242-be019f88aa7f`), `orderApprove` ODA (order `7139d6fb-58f0-461b-9930-75747abf9dc4`, account `ec93db76-6d52-4f21-8b9e-f76ae364fc96`, task `ebf75be7-fe3b-434c-935e-178aacc17e2e`, instance `ce23274e-9577-4658-88d6-9b533b04b3cc`), `orderReject` ODR (order `95cd7ae5-93fb-4ed7-8e0b-151c3ac4caf9`, account `1593edb9-fa3c-4ee3-87d6-af9bc1d20ada`, task `0e5d840e-3875-4c63-8753-3109f9226bb1`, instance `05a45de6-84c1-4862-a47d-aadeaa745c94`); fixture API r8 T1–T4 (credit-limit T1 `5810cde6-…`/task `5fe347f4-…`, T2 `f1732b1a-…`/task `b05f3516-…`; merge T3 source `dd2790d7-…` target `167dc69b-…`/task `82154371-…`; T4 `55c74e82-…`/task `37c3051c-…` reassign→admin2) đã xử lý trong test API; top-up tồn kho `PURCHASE_IN` +20 `SKU-S14-002` mỗi kho `WH-QA-HN` (receipt `fa8ecb5b-9212-4fb7-b637-57a445490070`) + `WH-QA-HCM` (`b372519b-f883-44c9-92d9-4aa8de30cf87`) do run1 API T3 gặp `CRM_ORDER_INSUFFICIENT_STOCK` (probe xác nhận available=0); probe SO-00069 draft (account `1e79c2e0-…`, additive, harmless); recapture fixture merge `R83` (source `3bcdb47e-b858-4710-a2b7-bd79f0717bc8`, target `2e9ac208-9dba-45ca-9906-3c29afcd3468`, task `86ddb413-d3a3-4dde-80ef-51f60fc297a4`, instance `df7d6d57-70f9-4a18-a7a5-21cfec26e2ac`); role tenant tạm `QA8_REVOKE_*` (`11bcd1f1-…` desktop, `fe97dc8b-…` mobile) + role tenant-owned `QA8_TENANT_ROLE_*` (`7885a00a-…`) tạo rồi xoá sạch; `credit_override_enabled` restore `false`; không xóa dữ liệu cũ/không đụng tenant khác.
- **Bổ sung lượt retest vòng 9 (`BUG-841`/`TASK-823` `IR-09`, baseline `dbc7256b`, additive, không xóa dữ liệu cũ):** fixture API IR-09 (script `api-r9.mjs`, `results-ir09.json`, tenant `qa-s14-crm`): hợp đồng `C1` `a062b87f-b508-4bd9-a7bc-a981663d5b6e` (instance `82d1e181-e1da-4c7a-bb50-0d5eb6b07e00`, task `05d5746b-d4fb-4f33-b78f-41651826f9e4`, assignee CFO), `C2` `b9c24892-e7c4-4bfa-93a8-4d31872382ce` (instance `70e50d2b-a0b9-410e-9bfa-7b626dfe70d7`, task `6ee43faa-b83b-4f9d-aba3-74496a0d5f8d`, assignee CFO), hợp đồng không open link `CL` `ac8d8514-0730-4279-9cff-365ea24b8f20` (task `a72159f6-4317-4154-acaf-ae665a986900`, link `CANCELLED` bằng fixture SQL rồi khôi phục `OPEN`); báo giá `Q1` `4ca03e3b-6a38-4fc9-967c-d9d76809fcb2` (instance `73f7e7be-7b29-4b91-b125-7e7e807ec651`, task `b3409ac3-cae5-4a98-a214-884a059aa065`, assignee SALES_MANAGER), `Q2` `32fa0a87-5048-4e4f-a6b0-8a8f447071cd` (instance `c456ffb8-1fb5-4ea3-8519-2b8ed2c085a3`, task `7e41371c-1f23-4f30-b4fb-d426ad6098f4`); RMA `R1` `196478c3-9942-4686-b7a9-6e56709d5d33` (instance `94ec2b8e-5311-40f2-b4e7-258662674c7a`, task `63686c51-6e4d-4c92-974f-892b7534e554`, assignee BRANCH_MANAGER), `R2` `8e126fbe-dc20-4757-a3e8-5198322e2345` (instance `f12bda6a-d170-4ab3-ac31-1aa8134fadbd`, task `02c1e107-ad18-49ff-b2c9-ecbecc1e4ee2`); phiếu thu đảo `P1` `a9aa88ff-0894-4840-b281-be2b1076ecf7` (instance `d8149826-42ae-47c3-b2e7-28bb5fb19123`, task `f6dfe928-8547-4ea7-b446-5d0536b31a8c`, assignee CFO), `P2` `c6e7e93c-9496-4316-95c9-55624838a014` (instance `bab0bde8-3ac0-4aeb-8279-2649910650dc`, task `dc5e9b87-4ed8-491c-b86a-832acbeded8b`). Fixture UI r9 (`fixtures-r9.mjs`, `ui-fixtures.json`): `cfoApproveDesktop` CLD 5.000.000 (account `99f5adf7-8bf0-4eac-8a9a-f2db2b7cc982`, task `1d0d03f5-040f-40d5-8fdc-a39ec31f1309`, instance `1baccbae-67c0-4bd2-a45a-18ebb1bdea4a`), `cfoApproveMobile` CLM 3.000.000 (account `d1ce4443-c493-4da8-bb81-902fa1feabc3`, task `1cbdb2e6-1c8d-4f03-a7af-92880ed07bac`, instance `5c3a61e5-500f-4d45-a45f-9154fcc076b5`), `mergeApprove` MGD (source `35674fe8-b152-45d5-897e-5d80e3591de5`, target `374061af-f38f-4750-a2ee-03729085f55b`, task `6272ce3c-698c-403e-a0b3-12f92bd5216d`, instance `05a1de8f-db88-440e-9a43-c9d799539b9c`), `orderApprove` ODA (order `443960d6-5753-4566-8b22-59c18e9e435e`, account `bb9c07dc-5417-4d13-927a-26ddc37db270`, task `70cb55d9-d5a9-4390-9449-5388476653cc`), `orderReject` ODR (order `9fd8798c-13e0-4a17-b2c4-8fce42d13c31`, account `dedac945-af34-43e7-8dc2-77e5666a324c`, task `6fc4e4f4-fe74-41f8-b96c-c0af004ec6b2`); `credit_override_enabled` bật tạm rồi restore `false`; fixture API r9 T1–T4 (credit-limit T1 `128f81f1-4314-4bb0-9271-b85f75b97360`/task `9bc9b1b0-8de4-427c-a20f-7918150371c9`, T2 `2419a039-0e89-46ea-9f9e-31307f521237`/task `7d0558c2-bb7c-4317-976a-5cd0a888e351`, merge T3 source `126298a7-6efa-4b30-b55f-17cb7f5e8e83`/target `8cc04094-e0dc-455e-9db7-5b2287173e59`/task `fadcf68d-2028-4fa9-9252-2e3a10c9590a`, T4 `96c449f0-57b4-4431-acad-9f8bf46042a3`/task `e4bccf11-1e73-44d5-ae6b-763c67a365b6`). Không xóa dữ liệu cũ/không đụng tenant khác; không reset volume.
- **Bổ sung lượt retest vòng 10 (carry-over Sprint 15, baseline `c6d55568`, additive, không xóa dữ liệu cũ):** fixture API/DB r10 (script `api-r10.mjs`, tenant `qa-s14-crm`): 3 kho test mới + SKU + 2 bin mỗi kho `WH-00-BIN10-r10my7as3ma`/`WH-00-TREE10-r10my7as3ma`/`WH-00-NONE10-r10my7as3ma` (bin A/B `BIN10-*`; SKU `SKU-QA10-BIN-r10my7as3ma`, `SKU-QA10-TREE-r10my7as3ma`, `SKU-QA10-NONE-r10my7as3ma`), account `ACC-QA10-OD-A-r10my7as3ma` (`73c81770-7087-446b-a010-0d4ab2adb867`, SO-00093, DELIVERED + ledger) + `ACC-QA10-OD-B-r10my7as3ma` (`2ea1eeb4-4f30-4b0e-8a40-d4af73782e65`, SO-00094) cho API BUG-832; fixture UI browser `ACC-QA10-OD-C-r10my7as3ma` (`cfe6a4a0-316f-419e-bea2-fb85a642a34b`, SO-00095) + `ACC-QA10-OD-D-r10my7as3ma` (`e141d788-ac22-4e6b-ba15-ceb570cbaa6b`, SO-00096) cho fresh/warm cache (`results-ui-fixtures.json`); account BUG-815 `48ce4752-6d72-479f-8d1d-e7343e2670b2` (SIMPLE), `0c4711ce-0c71-4bc0-8c9a-933d1a000791` (FULL_TREE), `a4fb8618-d8ac-49ca-9327-b494f3599829` (NONE). Không xóa dữ liệu cũ/không đụng tenant khác; không reset volume.
- **Bổ sung lượt retest vòng 11 (`BUG-842`/`TASK-829` + carry-over, baseline `0f9a9ed0`, additive, không xóa dữ liệu cũ):** fixture API r11 (script `api-r11.mjs`, tenant `qa-s14-crm`): 3 bộ kho bin (`WH-00-BIN11-r11my7e357u`/`WH-00-TREE11-r11my7e357u`/`WH-00-NONE11-r11my7e357u`, bin `BIN11-A/B`, SKU `SKU-QA11-BIN/TREE/NONE-r11my7e357u`, đơn `SO-00097`/`SO-00099`/`SO-00101`) + account quá hạn `ACC-QA11-OD-A/B-r11my7e357u` (`SO-00103`/`SO-00104`) + browser fixtures `ACC-QA11-OD-C/D-r11my7e357u` (`SO-00105`/`SO-00106`); cache fixtures pass 1 `ACC-QA11-OD-E/F-r11cmy7ei61c` (`SO-00107`/`SO-00108`), pass 2 (final) `ACC-QA11-OD-G/H-r11cmy7emkqx` (`SO-00111`/`SO-00112`, sau top-up `PURCHASE_IN` +12 SKU-S14-002 vào `WH-QA-HN`); 2 đơn DRAFT `SO-00109`/`SO-00110` (cặp G/H lần đầu do tồn khả dụng 0, không xóa); không đụng tenant khác/không reset volume.
- **Ghi chú dữ liệu QA:** (1) kho QA dùng `bin_mode=NONE` để tránh `BUG-815` (kho `bin_mode=SIMPLE` tái hiện riêng, giữ Open-Deferred); (2) `EMP-S14-014` được thêm để test SoD duyệt báo giá q4; (3) `WH-S14-HN/HCM` cũ đã đảo phiếu nhập bằng `admin2` (SoD) trước khi chuyển sang kho QA; (4) số dòng danh sách tăng do fixture additive (Leads 58, Quotations 15, Orders 12, Contracts 6, Receivables 5, Tickets 7, Email logs 25) — mọi so sánh trong TR dùng số đo thật tại thời điểm chạy; (5) 7 dòng outbox `doctpl.email.sent` và 42 dòng `doctpl.output.issued` lịch sử vẫn `source_module='core'` (không backfill theo `TASK-816`); các dòng mới sau rebuild có `source_module='document-template'`; (6) để kiểm replay idempotent, QA cập nhật tạm 1 dòng outbox của tenant QA (`status='PENDING'`, `attempts=0`, `processed_at=null`) rồi chờ relay drain lại — không đụng tenant khác.

## 1. Tóm tắt và verdict

**Verdict QA 1.12: `PASS` — QA sign-off retest carry-over Sprint 14→15 ở lượt vòng 11 (baseline `0f9a9ed0`, 2026-12-28).** Trong 6 ticket carry-over/fix: **6 Verified** — `BUG-842` High (fix shared PageHeader `min-w-24` + `max-w-full`; CRM Receivables mobile `390×844` h1 **144×20/1 dòng** "Công nợ phải thu", header **81px**, footer `#crm-receivable-list-footer` **725–835** trong viewport 844, overflow 0, 1 visible h1, stable `titleId`, touch 81/0 bad, 0 console.error), `BUG-835` Low (Leads mobile `85×60/3 dòng`, desktop `186×20/1 dòng`, rail `840×700` `150×40/2 dòng` — không hồi quy), `BUG-815` Medium (bin-aware SIMPLE/FULL_TREE/NONE; API live **35/35**; r10 backend inventory 19 class / 60 test kế thừa — backend source diff 0), `BUG-832` Medium (parallel aging 5 vòng/burst **12 request 200**, processed 2/outbox 2/dup 0; browser fresh/warm; API **11/11**; r10 backend CRM 28 class / 102 test kế thừa), `BUG-836` Low (docs-only cross-check **6/6**, code diff 0), `BUG-837` Low (host==image==served **435/435**, token `d4c0b063f94a0b0e`, index md5 `48f7d108ccc702268eda711a7a8605e9`, selector parity **834/834** + 11 module 0 diff; static **37/37**, cache **9/9**). Browser Dual-Mode **95/95 Pass** (0 app `console.error`/pageerror; 0 overflow; 0 raw key/emoji; touch 0 bad; 18 màn × 4 viewport + 840×560 + employee/roles/core/inventory) — §4.23 R-27…R-31. Evidence r11 **26 ảnh mới + 8 JSON/TXT + manifest** (`qa-2026-12-28-r11`, 34/34 md5 duy nhất, cross-dir overlap 0 với 5783 file docs khác), nhúng đủ Hình 287–312. **QA sign-off retest carry-over PASS PM verified 2026-12-28; GitHub Closed; PR #221 open** (QA không đóng issue/không commit); **Sprint 14 closure 1.10 giữ nguyên lịch sử**; `TR-S14-001` vẫn là TR canonical duy nhất, `TR-S15-001` vẫn Reserved.

**Tổng hợp 1.12 (retest vòng 11):**

| Kết quả | Giá trị |
| :--- | :--- |
| Verdict QA (1.12) | **PASS — QA retest vòng 11 carry-over** (baseline `0f9a9ed0`): 6/6 Verified (`BUG-842`, `BUG-835`, `BUG-815`, `BUG-832`, `BUG-836`, `BUG-837`); 0 Critical/High mở; Sprint 14 closure 1.10 giữ nguyên lịch sử |
| Tổng số flow retest vòng 11 | 5 (R-27, R-28, R-29, R-30, R-31) |
| Pass / Fail / Blocked / Not Run (flow r11) | **5 / 0 / 0 / 0** — R-27 (BUG-842/835) Pass, R-28 (regression Dual-Mode) Pass, R-29 (BUG-815) Pass, R-30 (BUG-832) Pass, R-31 (BUG-836/837) Pass |
| AC Pass / Fail / Blocked / Not Run (hiện hành) | **34 / 0 / 0 / 0** — AC-30 Pass trở lại (Receivables mobile fixed); AC-09/13/21/33 Pass r11; lịch sử 33/1 r10 giữ nguyên |
| Critical / High mở | **0 Critical / 0 High mở** — `BUG-842` High Verified r11; `BUG-841`/`BUG-838`/`BUG-833` Verified lịch sử giữ nguyên |
| Medium / Low mở | **0 mở** — `BUG-815`/`BUG-832` Medium + `BUG-835`/`BUG-836`/`BUG-837` Low Verified r11 (lịch sử Deferred/Fail r10 giữ nguyên) |
| Backend tests (PostgreSQL + Redis thật) | r11 kế thừa r10 (backend source diff 0): inventory **19 class / 60 test** + CRM **28 class / 102 test** = **162 test Pass**, 0 Fail/Error/Skipped; không chạy lại full suite r11 theo work order — §6.1 |
| API checks | r11 targeted **47/47 Pass** (BUG-815 35 + BUG-832 11 + login 1); BUG-836 cross-check 6/6 + code diff 0 |
| Static cache / served==local | static **37/37 Pass** (host==image==served 435/435; token `d4c0b063f94a0b0e`; selector parity 834/834 + 11 module 0 diff; `min-w-24`/`max-w-full` có trong CSS served root + 11 module); cache **9/9 Pass** |
| Browser Dual-Mode | r11: **95/95 Pass** (0 Fail; 0 app `console.error`; 0 overflow; touch 0 bad; 23 ảnh browser + 3 ảnh cache) |
| Ảnh nghiệm thu | **26 ảnh mới** trong `08_testing/evidence/qa-2026-12-28-r11/` (26/26 md5 duy nhất; cross-dir overlap 0 với 5287 ảnh PNG docs khác), nhúng đủ Hình 287–312 + 8 JSON/TXT + manifest |
| Baseline/build đã kiểm | HEAD `0f9a9ed0bb36699044e64106f86f0ea6a4b043b1`; image backend `434312fe9ab4` (giữ) / web `6f131b91b6d6` (rebuild từ HEAD); token `d4c0b063f94a0b0e` |

**Lịch sử 1.11 (giữ nguyên — QA retest vòng 10 FAIL/không sign-off retest carry-over):**

**Verdict QA 1.11: `FAIL` cho phạm vi retest carry-over Sprint 14→15 (baseline `c6d55568`, 2026-12-28).** Trong 5 ticket: **4 Verified** — `BUG-815` Medium (bin-aware availability/reservation SIMPLE/FULL_TREE/NONE, migration `V12.15.1`; inventory full **19 class / 60 test Pass**; API live **35/35**; RLS/Entity Registry verified), `BUG-832` Medium (race receivables aging — khóa pessimistic; API 5 vòng song song/burst **12 request 200**, processed 2/outbox 2/dup 0; browser fresh/warm 0 console/0 duplicate/500; `CrmReceivablesAgingConcurrencyIntegrationTest` 1/1), `BUG-836` Low (docs-only AC-21/CONF 3.1 ↔ DES-API 1.4 §5.3/§5.19.3 ↔ TRACE 1.3 §7.5 ↔ code `CrmAccountService.java:703-727`, code diff 0) và `BUG-837` Low deviation (Tailwind explicit content scope; host==image==served **435/435**, token `eaaea3ae5f4fdd25`, selector parity 833/833 + 11 module 0 diff, headers/cache **9/9**); **1 Fail** — `BUG-835` Low (PageHeader mobile h1) chỉ đạt trên Leads (`Khách hàng tiềm năng` đủ 3 dòng, w85/h60) nhưng fix gây **hồi quy High mới trên CRM Receivables mobile `390×844`**: h1 `#crm-receivable-header-title` width 0/cao 260px (13 dòng chữ dọc), header 273px, footer `#crm-receivable-list-footer` 875–985 > viewport 844, trang không cuộn tới được; tiêm CSS `truncate` cũ (runtime-only) khôi phục header 53px/footer 725–835 → **đề xuất PM tạo `BUG-842` (High) + `TASK-829`**, QA không sign-off retest carry-over. Backend: inventory 19 class / 60 test + CRM full 28 class / 102 test Pass; API targeted **47/47**; static **36/36**; cache **9/9**; browser **42/43** (0 app `console.error`, 0 overflow, touch 0 bad; 1 Fail `browser.390x844.crm-receivables`); evidence r10 **16 ảnh mới** + 9 JSON/TXT + manifest, md5 duy nhất/cross-dir overlap 0. **Sprint 14 closure ở 1.10 giữ nguyên lịch sử**; không mở lại phạm vi Sprint 14; các ticket carry-over chờ PM quyết định theo kết quả r10.

**Lịch sử 1.10 (giữ nguyên — QA sign-off phạm vi Sprint 14):**

**Verdict QA 1.10: `PASS` — QA sign-off phạm vi Sprint 14 ở lượt retest vòng 9 (baseline `dbc7256b`, 2026-12-28).** `BUG-841` (High, 4 endpoint approval-action CRM tin `task_id` client — task thuộc workflow khác vẫn được chấp nhận, đổi trạng thái chéo 2 entity; `IR-09`/`REV-S14-006` 1.0 — GitHub #208, `TASK-823` #209) **Verified** trên build mới: `CrmWorkflowSupport.requireOpenLinkTask(link, taskId)` fail-closed được gọi sau khi có open link và trước `workflows.act` ở `CrmContractService.approvalAction`, `CrmQuotationService.approvalAction`, `CrmRmaService.approvalAction`, `CrmReceivableService.reversalAction` — API live `api-r9` **170/170** (124 check regression giống r8 + **46/46 IR-09**): 15 negative mismatch (cùng role + cross-role `BRANCH_MANAGER`/`CFO`/`SALES_MANAGER`) → **400 `CRM_VALIDATION_FAILED`** `errors[0].field="task_id"` `code="VALIDATION_INVALID"` và snapshot task/instance/entity/link/approval_history/field_diffs/processed_events/outbox **không đổi** (`unchanged=true` 15/15); 8 thiếu `task_id` → 400 `VALIDATION_REQUIRED`; 4 task `COMPLETED` → 400 `VALIDATION_INVALID`; 8 happy path task đúng → 200 (`ACTIVE`/`APPROVED`/`APPROVED_WAIT_INVENTORY`/`REVERSED`); 1 entity không open link → 409 `CRM_WORKFLOW_LINK_NOT_FOUND`; backend full CRM **26 class / 100 test Pass** (gồm `CrmApprovalTaskBindingIntegrationTest` 7/7) + `WorkflowCrmContractsIntegrationTest` 8/8 + `GlobalRolePermissionIsolationApiTest` 3/3 trên DB/Redis QA9 mới; **0 Critical/High mở**; **AC 34/34 Pass**; browser r9 **156/156** (0 app console.error, 7 mock-console HTTP 403 dự kiến); static **71/71**; cache **7/7**; fixtures **8/8**; **28 ảnh r9 mới** md5 duy nhất/cross-dir overlap 0 nhúng đủ.

- **`BUG-841` High → Verified (GitHub #208):** source fix baseline `dbc7256b` (`CrmWorkflowSupport.requireOpenLinkTask` +43 dòng; 4 service gọi helper +1 dòng mỗi file; test mới `CrmApprovalTaskBindingIntegrationTest` 7 test + `CrmTestEnv823`) có trong backend image `7658f25155ab` rebuild từ HEAD (diff `4190a05c..dbc7256b` chỉ 5 service CRM + 2 test CRM + docs contract/items/review — không backend/UI nào khác); API live 4 endpoint thật xác nhận binding: same-role 8 negative + cross-role 7 negative → 400 `task_id`/`VALIDATION_INVALID` không mutate; thiếu `task_id` 8 → 400 `VALIDATION_REQUIRED`; task `COMPLETED` 4 → 400 `VALIDATION_INVALID`; happy path 8 → 200 đúng trạng thái (`C1`/`C2` `ACTIVE`, `Q1`/`Q2` `APPROVED`, `R1`/`R2` `APPROVED_WAIT_INVENTORY`, `P1`/`P2` `REVERSED`; link `APPROVED`, task `COMPLETED`); `CL` không open link → 409 `CRM_WORKFLOW_LINK_NOT_FOUND` `params.contract_id`, link khôi phục `OPEN` — §4.21 R-19; backend full CRM `CrmApprovalTaskBindingIntegrationTest` **7/7** + full suite 26 class / 100 test + workflow 8/8 + IAM 3/3 — §4.21 R-21, §6.1.
- **Regression r8 green + browser/static/cache r9 (R-20):** API **124/124** với cùng tập check ID r8 (`baselineIdsMatchR8=true`: AR JWT+SQL 27, 5 role `scope=ALL` 403 `WORKFLOW_SCOPE_FORBIDDEN`, invalid 400, admin/admin2 ALL 200 44=SQL, cross-tenant `qa-s22-demo` + `qa-s14-crm` admin PUT global `AR_ACCOUNTANT` payload 30 → 409 `IAM_SYSTEM_ROLE_IMMUTABLE`, global role 27→27, audit SUCCESS 1→1, tenant-owned role 201/PUT 200/read/delete 200, spoof 403 `WORKFLOW_ACTOR_MISMATCH`, non-assignee 403, T1–T4 OK, boundary 403/200, settings restore `false`); browser **156/156** trên fixture r9 mới (admin ALL 200 `cfoTask=1`/`crmTask=1` desktop+mobile, CRM_ADMIN mobile/desktop chỉ inbox + duyệt merge source `INACTIVE`/link `APPROVED`, CFO desktop/mobile duyệt `CREDIT_LIMIT_CHANGE` `5000000`/`3000000`, order drawer approve `CONFIRMED`/reject `DRAFT` không `actor_user_id`, success banner `#workflow-screen-btn-close-success` 67.8×32 desktop / 67.8×40 mobile, close error/success 67.8×32/67.3×32 desktop + 67.8×40 mobile, mock 403 vi/en + fallback + **real API 403** desktop+mobile `restoredTasks=27`, cleanup role 200 CFO về 34, touch 0 bad mọi luồng mobile, overflow 0, 1 `<h1>`, 0 app console.error); static **71/71** (served==image 100%, token `c7c511cb9cb9192e`, 11/11 module `main.js` + styles + 4 i18n, 404 module không SPA, old-cache 200/304); cache **7/7** (fresh/warm/old-token/persistent + warm workflow fixture state r9 `05a1de8f`/`COMPLETED`); fixtures **8/8** — §4.21 R-20.
- **Backend QA9 (R-21):** full CRM suite `Crm*IntegrationTest` **26 class / 100 test Pass** trên `openerp_test_s14_qa9_crm` (+ `_qa9_append`/`_qa9_backfill`/`_qa9_rls`) + Redis `/9` (gồm `CrmApprovalTaskBindingIntegrationTest` 7/7), `WorkflowCrmContractsIntegrationTest` **8/8** trên `openerp_test_s14_qa9_wf` + Redis `/10`, `GlobalRolePermissionIsolationApiTest` **3/3** trên `openerp_test_s14_qa9_iam` + Redis `/12` — tổng **111 test Pass**, 0 Fail/Error/Skipped, BUILD SUCCESS, PostgreSQL 16 + Redis 7 thật; không dùng DB Dev `openerp_test_s14_823_crm`/QA8/live — §6.1.
- **Bug/trạng thái:** **Verified (27):** `BUG-810..814`, `BUG-816..831`, `BUG-833`, `BUG-834`, `BUG-838`, `BUG-839`, `BUG-840`, `BUG-841`; **Open-Deferred:** `BUG-815`/`BUG-832` Medium + `BUG-835`/`BUG-836`/`BUG-837` Low (PM decision 2026-12-28; owner/đích/workaround đã ghi); **Open mới r9: 0**; **0 Critical/High mở**.
- **AC:** cập nhật r9 — AC-08/12/14/17/19/20/21/30/32/33 cập nhật kết quả r9 kèm ghi chú; các AC khác giữ Pass lịch sử. Tổng hiện hành: **34 Pass / 0 Fail / 0 Blocked / 0 Not Run**.

**Lịch sử 1.11 — Tổng hợp 1.11 (retest vòng 10, giữ nguyên):**

| Kết quả | Giá trị |
| :--- | :--- |
| Verdict QA (1.11) | **FAIL — retest carry-over Sprint 15**: 4/5 Verified (`BUG-815`, `BUG-832`, `BUG-836`, `BUG-837`); `BUG-835` Fail + hồi quy mới đề xuất `BUG-842` High/`TASK-829`; Sprint 14 closure 1.10 giữ nguyên lịch sử |
| Tổng số flow retest vòng 10 | 5 (R-22, R-23, R-24, R-25, R-26) |
| Pass / Fail / Blocked / Not Run (flow r10) | **4 / 1 / 0 / 0** — R-22 (BUG-815) Pass, R-23 (BUG-832) Pass, R-24 (BUG-835 + regression) **Fail**, R-25 (BUG-836) Pass, R-26 (BUG-837) Pass |
| AC Pass / Fail / Blocked / Not Run (hiện hành) | **33 / 1 / 0 / 0** — AC-30 **Fail** trong phạm vi retest r10 (mobile `390×844` CRM Receivables); AC-09/13/21/33 cập nhật Pass r10; lịch sử **34/34 Pass** r9 giữ nguyên ở 1.10 |
| Critical / High mở | **0 Critical / 0 High đã cấp ID**; **1 High đề xuất `BUG-842`** (chưa có ID/file — chờ PM cấp) từ regression `BUG-835`; `BUG-841`/`BUG-838`/`BUG-833` Verified lịch sử giữ nguyên |
| Medium / Low mở | `BUG-835` Low **Fail retest r10** (owner `sdlc-developer`, `TASK-826`); `BUG-815`/`BUG-832` Medium + `BUG-836`/`BUG-837` Low **Verified r10**; không còn Deferred đối với 5 ticket carry-over |
| Backend tests (PostgreSQL + Redis thật) | r10 DB/Redis QA10 mới: inventory full **19 class / 60 test Pass**; CRM full **28 class / 102 test Pass**; 0 Fail/Error/Skipped, BUILD SUCCESS |
| API checks | r10 targeted **47/47 Pass** (BUG-815 35 + BUG-832 11 + login 1); BUG-836 cross-check 6/6 + code diff 0 |
| Static cache / served==local | static **36/36 Pass** (host==image==served 435/435; token `eaaea3ae5f4fdd25`; selector parity 833/833 + 11 module 0 diff); cache **9/9 Pass** |
| Browser Dual-Mode | r10: **42/43 Pass** (1 Fail `browser.390x844.crm-receivables`; 0 app `console.error`; 0 overflow; touch 0 bad; 13 ảnh browser + 3 ảnh cache) |
| Ảnh nghiệm thu | **16 ảnh mới** trong `08_testing/evidence/qa-2026-12-28-r10/` (16/16 md5 duy nhất; cross-dir md5 overlap 0 với 5271 ảnh PNG docs khác), nhúng đủ Hình 271–286 + 9 JSON/TXT + manifest |
| Baseline/build đã kiểm | HEAD `c6d55568280b05d2a075560797084096938c99d3`; image backend `434312fe9ab4` / web `498f3b72076d`; token `eaaea3ae5f4fdd25` |

**Tổng hợp 1.10 (lịch sử, giữ nguyên):**

| Kết quả | Giá trị |
| :--- | :--- |
| Verdict QA (1.10) | **PASS — QA sign-off phạm vi Sprint 14 ở lượt r9** (0 Critical/High mở; `BUG-841` Verified; `BUG-838`/`BUG-839`/`BUG-833`/`BUG-834`/`BUG-840` Verified giữ nguyên; `BUG-815`/`BUG-832` Medium + `BUG-835`/`836`/`837` Low Open-Deferred theo PM decision 2026-12-28) |
| Tổng số flow retest vòng 9 | 3 (R-19, R-20, R-21) |
| Pass / Fail / Blocked / Not Run (flow r9) | **3 / 0 / 0 / 0** — R-19 (IR-09 API binding 4 endpoint + regression API 124) Pass, R-20 (browser Dual-Mode 156 + static 71 + cache 7 + fixtures 8 + evidence) Pass, R-21 (backend full CRM 26/100 + workflow 8/8 + IAM 3/3 trên DB/Redis QA9) Pass |
| Flow lịch sử F-01…F-10 (1.2), R-01…R-03 (1.3), R-04…R-06 (1.4), R-07…R-09 (1.5), R-10…R-12 (1.7), R-13…R-15 (1.8), R-16…R-18 (1.9) | 10 + 3 + 3 + 3 + 3 + 3 + 3 lịch sử — không chạy lại toàn bộ ở r9 (r9 chạy R-19…R-21 + regression browser R-10…R-12/R-16 = 156/156 + API regression 124/124) |
| AC Pass / Fail / Blocked / Not Run | **34 / 0 / 0 / 0** |
| Critical / High mở | **0 Critical / 0 High mở** — `BUG-841` High Verified (r9); `BUG-838` High Verified (r7, regression r8/r9); `BUG-833` High Verified (r6, regression r6–r9) |
| Medium / Low mở | `BUG-815`/`BUG-832` Medium Open-Deferred, `BUG-835`/`BUG-836`/`BUG-837` Low Open-Deferred (PM decision 2026-12-28; owner/đích/workaround đã ghi); `BUG-840` Medium Verified r8 (regression r9) |
| Backend tests (PostgreSQL + Redis thật) | r9 trên DB/Redis QA9 mới: full CRM **26 class / 100 test Pass** + `WorkflowCrmContractsIntegrationTest` **8/8** + `GlobalRolePermissionIsolationApiTest` **3/3** = **111 test Pass**, 0 Fail/Error/Skipped |
| API checks | **170/170** (124 regression giống r8 + 46 IR-09) |
| Static cache / served==local | **71/71 Pass**; cache browser fresh/warm/old-token/persistent **7/7**; fixtures **8/8** |
| Browser Dual-Mode | r9: **156/156** (0 Fail; 0 app `console.error`; 7 mock-console entries HTTP 403 dự kiến); 25 ảnh browser + 3 cache |
| Ảnh nghiệm thu | **28 ảnh mới** trong `08_testing/evidence/qa-2026-12-28-r9/` (28/28 md5 duy nhất; cross-dir md5 overlap 0 với 5243 ảnh PNG docs khác), nhúng đủ Hình 243–270 + 7 JSON |
| Baseline/build đã kiểm | HEAD `dbc7256b0b7a23373012d6358f99c0f0eb0fee78`; image backend `7658f25155ab` / web `1980cdac4640`; token `c7c511cb9cb9192e` |


## 2. Phạm vi và truy vết AC

> **Cập nhật 1.12 (2026-12-28, retest vòng 11 carry-over sau fix `BUG-842`/`TASK-829`, baseline `0f9a9ed0`):** `BUG-842` High + `BUG-835` Low + `BUG-815`/`BUG-832` Medium + `BUG-836`/`BUG-837` Low **Verified**; **AC-30 chuyển Fail → Pass**; AC-09/13/21/33 cập nhật Pass r11; lịch sử 33/1 r10 giữ nguyên. Tổng hiện hành: **34 Pass / 0 Fail / 0 Blocked / 0 Not Run**.
>
> **Cập nhật 1.11 (2026-12-28, retest vòng 10 carry-over, baseline `c6d55568`):** 4 ticket carry-over **Verified** (`BUG-815`, `BUG-832`, `BUG-836`, `BUG-837`); `BUG-835` **Fail** do hồi quy mới trên mobile `390×844` CRM Receivables (đề xuất `BUG-842` High/`TASK-829`) → **AC-30 Fail** trong phạm vi retest; AC-09/13/21/33 cập nhật Pass r10; lịch sử **34/34 Pass** r9 giữ nguyên. Tổng hiện hành: **33 Pass / 1 Fail / 0 Blocked / 0 Not Run**.
>
> **Cập nhật 1.10 (2026-12-28, retest vòng 9, baseline `dbc7256b`):** `BUG-841` High **Verified** (`IR-09`: 4 endpoint approval-action CRM bind `task_id` vào open workflow link của entity trước `workflows.act`; API live 46/46 check IR-09 + 124/124 regression, backend `CrmApprovalTaskBindingIntegrationTest` 7/7 trong full CRM 26 class / 100 test); **0 Critical/High mở**; AC-08/12/14/17/19/20/21/30/32/33 cập nhật kết quả r9 kèm ghi chú; các AC khác giữ Pass lịch sử (§4.21, §6). Tổng: **34 Pass / 0 Fail / 0 Blocked / 0 Not Run**.
>

> **Phạm vi cập nhật 1.5:** PR #190 (`TASK-819`) sửa UI permission gating workflow inbox + `RoleLabelPipe`/TopBar/mobile nav/i18n (backend Java không đổi); web image `a11a8a7c188c`, token `c7c511cb9cb9192e`, static `67/67`. Các AC không ghi chú r5 giữ kết quả 1.2–1.4 (bằng chứng lịch sử trong §4), được phủ hồi quy bởi API 123/123 + browser R-09 + backend lịch sử; các AC có ghi chú r5: `AC-08`, `AC-10`, `AC-12`, `AC-14`, `AC-19`, `AC-20`, `AC-21`, `AC-30`, `AC-33`.
>
> **Cập nhật 1.6 (2026-12-28):** không chạy lại kiểm thử; PM cấp `BUG-832` cho OBS-03 (Medium, `Open — Deferred`, owner `sdlc-developer`, đích Sprint 15 backlog + Architect, workaround reload, không chặn QA Pass theo DoD) và xác nhận `BUG-830`/`BUG-831` Verified. Bảng AC giữ nguyên kết quả r5 (34/34 Pass); các ghi chú OBS-03 trong bảng đã đối chiếu `BUG-832`.

> **Cập nhật 1.9 (2026-12-28, retest vòng 8, baseline `a4a98b5f`):** `BUG-840` Medium **Verified** (nút đóng banner error/success stable ID + touch ≥40×40 mobile + desktop 32±1 + đóng xóa banner + i18n vi/en; mock 403 vi/en desktop+mobile, fallback admin desktop+mobile, real API 403 desktop+mobile, success banner en mock + CRM_ADMIN/CFO thật vi); **0 Critical/High mở**; **AC-20 chuyển Fail → Pass**; AC-01/08/10/12/14/19/21/30/32/33 cập nhật kết quả r8 kèm ghi chú; các AC khác giữ Pass lịch sử (§4.20, §6). Tổng: **34 Pass / 0 Fail / 0 Blocked / 0 Not Run**.
>
> **Cập nhật 1.8 (2026-12-28, retest vòng 7, baseline `1a831c67`):** `BUG-838` High + `BUG-839` Medium **Verified**; **0 Critical/High mở**; phát sinh `BUG-840` Medium (nút đóng banner `/apps/workflow` mobile 52×15px + thiếu `id`) làm **1 check browser Fail** → **AC-20 Fail**; `AC-01` chuyển Fail → **Pass**; AC-08/10/12/14/19/21/30/32/33 cập nhật kết quả r7 kèm ghi chú `BUG-840`; các AC khác giữ Pass lịch sử (§4.19, §6). Tổng: **33 Pass / 1 Fail (AC-20)**.

| AC | Business flow | Kịch bản/TC | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- | :--- |
| AC-01 | Multi-tenant & Data Scope | `CrmRlsIntegrationTest` 6/6, `UnifiedSchemaRlsTest` 11/11, `CrmOwnDataScopeIntegrationTest` 2/2, `CrmAuditApiIntegrationTest` 5/5; API scope 11 user/9 role (OWN salesrep/telesales/CS, TEAM, BRANCH, ALL); **r3 audit scope (`BUG-826` Verified):** 3 role scoped (`SALES_MANAGER` TEAM, `BRANCH_MANAGER`/`AR_ACCOUNTANT` BRANCH) × 11 check lọc scope + ngoài scope 404 `CRM_ENTITY_NOT_FOUND`/0 dòng; 5 role ALL × 7 check giữ hành vi cũ; `SALES_REP` 403 ×6; token export issuer-only + Redis actor-scoped TTL 900s; UI F8 salesrep/CS + r3 `BRANCH_MANAGER`/`AUDITOR` audit drawer + export; **r4 regression:** `AUDITOR` audit ALL cũ 200/155, `BUG-826` checks Pass (branchmgr HCM lineage 404 `CRM_ENTITY_NOT_FOUND`, auditor HCM lineage 200, salesrep audit 403), `CrmRlsIntegrationTest` 6/6 + `CrmAuditApiIntegrationTest` 5/5 ; **r6 (baseline `aaeca824`):** các test RLS/scope lịch sử giữ nguyên (không chạy lại ngoài targeted/full suite §6.1); **Fail do `BUG-838` High** — live global role `AR_ACCOUNTANT` bị tenant `qa-s22-demo` sửa permission (30 quyền) ảnh hưởng tenant `qa-s14-crm`: AR `inbox?scope=ALL` 200 31 task, `/workflow/instances` 200 100 item, `/workflow/definitions` 200 9 item; audit `IAM_ROLE_PERMISSION_UPDATE` 2026-12-28 03:50:59 UTC; fresh test DB seed đúng 27 quyền; **r7 (baseline `1a831c67`):** live cross-tenant IAM — tenant `qa-s22-demo` admin + `qa-s14-crm` admin PUT global `AR_ACCOUNTANT` → 409 `IAM_SYSTEM_ROLE_IMMUTABLE`, global role 27→27 identical, AR 27 (JWT+SQL), `inbox?scope=ALL` 403 `WORKFLOW_SCOPE_FORBIDDEN` params đúng, instances/definitions 403, audit SUCCESS không tăng, tenant-owned role PUT 200; backend `GlobalRolePermissionIsolationApiTest` 3/3 + IAM regression 16/16 + full CRM suite (RLS/scope) §6.1; **r8:** live cross-tenant PUT global `AR_ACCOUNTANT` → 409 `IAM_SYSTEM_ROLE_IMMUTABLE`, global role 27→27, AR 27, audit SUCCESS 1→1, tenant-owned role 201/PUT 200/delete 200; backend smoke r8 `GlobalRolePermissionIsolationApiTest` 3/3 (DB/Redis QA8 mới) + reference full CRM r7 §6.1 | **Pass** (r8 — `BUG-838` Verified giữ nguyên; lịch sử Fail r6 giữ nguyên ở §4.18/§10) | `results-api.json` r3 `scope.*` 15/15 + `audit.*` + r4 `regression.bug826.*`/`regression.audit-all-old`; `f24`, `f24b`; `r3-01`–`r3-05`; log `02-crm-suite` r4 ; r6 `results-probe-ar-drift.json`, `results-api.json` (2 Fail), `BUG-838`, §4.18 R-10/§8; r7 `results-api.json` `iam.live.*`/`auth.ar.*`/`perm.roles.*`, log `04-iam-global-role-isolation.log`/`05-iam-role-regression.log`/`02-crm-full-suite.log`, §4.19 R-13; r8 §4.20 R-17/R-18, log `07-iam-global-role-isolation.log` |
| AC-02 | Ranh giới & Entity Registry | `ModuleBoundaryArchitectureTest` 6/6, `ModuleRegistryTest` 6/6, `ModuleFoundationIntegrationTest` 4/4, manifest 11 module | **Pass** | Log `08-boundary-registry`, `09-foundation`; static `served.module.crm.main.js` |
| AC-03 | Lead & Duplicate Guard | `CrmLeadApiIntegrationTest` 8/8; F-01 leads (58 dòng), filter referrer, context menu 9 mục | **Pass** | Log `02-crm-suite`; `f01`, `f02`, `f03` |
| AC-04 | Convert Lead 3-trong-1 | `CrmLeadApiIntegrationTest` (convert 3-trong-1), seed `convertedLead2`, F-01 Customer 360 | **Pass** | Log `02-crm-suite`; `f05` |
| AC-05 | Customer 360 & Contacts | `CrmAccountApiIntegrationTest` 7/7; F-01 nested route + tab URL `/orders`, `/debt`, 4 KPI, 5 rổ tuổi nợ dịch đúng + 5 ID duy nhất | **Pass** | Log `02-crm-suite`; `f05`, `f06`; `F1.customer360.ar-buckets` |
| AC-06 | Pipeline Kanban & Guardrails | `CrmOpportunityApiIntegrationTest` 2/2; F-02 Kanban `?view=kanban`, stage filter `?stage=…&view=table` | **Pass** | Log `02-crm-suite`; `f07`–`f10` |
| AC-07 | Bảng giá & Báo giá Versioning | `CrmQuotationApiIntegrationTest` 3/3; F-03 quotations (15 dòng), drawer q2, banner immutable `border-accent/40` | **Pass** | Log `02-crm-suite`; `f11`, `f12`, `f12b` |
| AC-08 | Duyệt Chiết khấu `workflow` | `CrmQuotationApiIntegrationTest` 3/3, `CrmRolePermissionIntegrationTest` 5/5; SoD API: maker 403 `SOD_VIOLATION`, salesmgr 200 `APPROVED`; owner≠creator 403, approver khác 200; **r3:** `DISCOUNT_APPROVAL` gán `SALES_MANAGER` (role holder), maker 403 `SOD_VIOLATION`, salesmgr 200 `APPROVED` qua CRM approval-action; UI drawer duyệt được desktop + mobile `390×844` (overflow 0, 1 `<h1>`, touch 92/0 bad); **r4 regression:** `wf.discount.assigned-salesmgr`, maker 403 `SOD_VIOLATION`, salesmgr 200 `APPROVED`, `regression.salesmgr-old-approval` 200; **r5 regression:** API `wf.discount` salesmgr 200 `APPROVED`, maker 403 `SOD_VIOLATION` ; **r6 (`BUG-833` Verified):** API spoof `actor_user_id` CFO→admin/crmadmin, CRM_ADMIN→CFO/admin đều 403 `WORKFLOW_ACTOR_MISMATCH`; non-assignee 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; payload UI không `actor_user_id`; backend `CrmQaRetestRound3IntegrationTest` 6/6 + `CrmWorkflowActorScopeIntegrationTest` 4/4 (không chạy lại UI drawer discount r6 — giữ r5); **r7 regression:** API spoof 8/8 403 `WORKFLOW_ACTOR_MISMATCH`, non-assignee 403, reassign/claim 200; UI payload không `actor_user_id`, duyệt CFO/CRM_ADMIN desktop+mobile 200; backend full CRM suite + `WorkflowCrmContractsIntegrationTest` 8/8 (UI drawer discount không chạy lại r7 — giữ r5); **r8:** API spoof 8/8 403 `WORKFLOW_ACTOR_MISMATCH`, non-assignee 403, task snapshot y hệt, reassign/claim 200; UI payload không `actor_user_id`, duyệt desktop+mobile 200 | **Pass** (r8 — actor binding API/UI + backend smoke 4/4; UI discount giữ r5) | Log `02-crm-suite`; API r3 `sod.*` 18/18 + r4 `wf.discount.*`/`regression.salesmgr-old-approval`; `f12`; `r3-12`–`r3-15` ; r6 `results-api.json` `ir07.*`, log `02-crm-targeted.log`, §4.18 R-11; r7 `results-api.json` `ir07.*`, `results-browser.json` `R10/R11.*`, §4.19 R-14; r8 §4.20 R-17/R-18, log `08-crm-actor-scope.log`; r9 §4.21 R-19/R-21, `results-ir09.json` 46/46 (quotation negative + happy path), log `02-crm-full-suite.log`, `03-workflow-contracts.log` — `BUG-841` Verified |
| AC-09 | Sales Order & Kho (`inventory`) | `CrmSalesOrderApiIntegrationTest` 3/3, `InventoryInProcessApiIntegrationTest` 5/5; SO1 DELIVERED, reserve/delivery, 422 `CRM_ORDER_INSUFFICIENT_STOCK`; merge SO DELIVERED qua kho `WH-QA-HCM` | **Pass** (r10 — `BUG-815` **Verified**: bin-aware SIMPLE/FULL_TREE/NONE, migration `V12.15.1`; lịch sử workaround `bin_mode=NONE` giữ nguyên) | Log `02-crm-suite`, `03-inventory-inprocess`; `f13`, `f14`; API `sod.merge.*` ; r10 §4.22 R-22: inventory full 19 class / 60 test Pass, API bug815 35/35, Flyway/RLS/registry `results-api.json`/`results-deploy-check.txt`, `results-backend.json` |
| AC-10 | Hạn mức Công nợ & Concurrency | `CrmCreditConcurrencyIntegrationTest` 1/1; credit 422 `CRM_CREDIT_LIMIT_EXCEEDED`; **r3:** đơn vượt hạn mức `SO-00019` và yêu cầu tăng hạn mức tạo `PENDING_APPROVAL` + gán CFO, nhưng không có đường duyệt HTTP/UI cho role holder (Finding A — ghi tại AC-21; concurrency vẫn 1/1 Pass); **r4 (`BUG-828` Verified):** `CFO` duyệt `CREDIT_OVERRIDE` qua workflow API 200 → đơn `CONFIRMED`, link `APPROVED`; reject 200 → `DRAFT`, link `REJECTED`; `CFO` duyệt `CREDIT_LIMIT_CHANGE` 200 → `credit_limit=5000000`/`NET45`/pending `null`; reject 200 → hạn mức giữ nguyên `0`; `admin`/`admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; UI order drawer desktop + mobile `390×844` duyệt/reject Pass; inbox `/apps/workflow` duyệt `CREDIT_LIMIT_CHANGE` Pass (OBS-01 console); **r5 regression:** API credit-override cfo 200 `CONFIRMED`; credit-limit cfo 200 `5000000`/reject `0`; inbox CFO duyệt/từ chối `CREDIT_LIMIT_CHANGE` desktop+mobile Pass, 0 console/403; order drawer CFO duyệt → `CONFIRMED` ; **r6 (`BUG-833` Verified):** API live CFO duyệt `CREDIT_LIMIT_CHANGE` không actor 200 `credit_limit=4000000`/pending null/link APPROVED; fixture `CREDIT_OVERRIDE` order duyệt 200 `CONFIRMED`/từ chối 200 `DRAFT`; browser CFO duyệt credit-limit desktop (5000000)/mobile (3000000), order drawer duyệt/reject payload không `actor_user_id`, 200, 0 console; backend regression 6/6 + 4/4 + 3/3; **r7 regression:** API credit-limit T1 4.000.000/T2 4.500.000/T4 3.500.000 sau reassign, order fixture; UI CFO duyệt credit-limit desktop 5.000.000/mobile 3.000.000, order drawer duyệt CONFIRMED/`ĐÃ XÁC NHẬN` + từ chối DRAFT/`NHÁP` (inline validation, payload không `actor_user_id`), 0 console; **r8:** API credit-limit T1–T4 4.000.000/4.500.000/3.500.000 + order fixture; UI CFO duyệt credit-limit desktop 5.000.000/mobile 3.000.000, order duyệt CONFIRMED/`ĐÃ XÁC NHẬN` + từ chối DRAFT/`NHÁP`, payload không `actor_user_id`; success banner close btn ổn định | **Pass** (r8 — API/UI credit-limit/order + backend smoke; `BUG-840` Verified) | Log `02-crm-suite`; API r4 `wf.credit-override.*`, `wf.credit-limit.*`; browser `R4.order.*`, `R4.inbox.credit-limit.*`; ảnh `r4-01`–`r4-08` ; r6 `results-api.json` `ir07.assignee.*`, `results-browser.json` `R10.cfo.*`/`R11.cfo.*`/`R11.order.*`, ảnh `r6-07`–`r6-15`; §4.18; r7 `results-browser.json` `R11.cfo.*`/`R11.order.*`, ảnh `r7-07`–`r7-15`, §4.19 R-14; r8 §4.20 R-16/R-17 |
| AC-11 | Hủy Đơn Nhả Giữ Hàng | `CrmSalesOrderApiIntegrationTest` 3/3; cancel `CANCELLED`, backorder không giữ ảo | **Pass** | Log `02-crm-suite`; F-03 backorder row `SO-00004` |
| AC-12 | Hợp đồng & Milestones | `CrmContractArApiIntegrationTest` 2/2, `CrmNotificationEventHandlerIntegrationTest` 5/5; F-04 2 milestone/1 order; **r3:** `CONTRACT_APPROVAL` gán `CFO` (admin2 403 `WORKFLOW_TASK_NOT_ASSIGNEE`), CFO duyệt 200 `ACTIVE` qua CRM approval-action; UI drawer Hợp đồng báo chưa có công việc phê duyệt (Finding B); **r4 (`BUG-829` Verified):** detail draft `approval_task_id=null`, pending = task id, sau duyệt `null` (snake_case); `CFO` duyệt qua drawer desktop + mobile `390×844`: dialog `unavailable=0`/`submitBtn=1`, 200 `ACTIVE`, UI `ĐANG HIỆU LỰC`, nút duyệt biến mất, overflow 0/1 `<h1>`/touch 109-0 bad/0 raw key/0 `console.error`; `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; **r5 regression:** API contract cfo 200 `ACTIVE`; drawer contract CFO desktop duyệt → `ACTIVE`/`ĐANG HIỆU LỰC`, 0 console ; **r6 regression backend:** `WorkflowCrmContractsIntegrationTest` 8/8 + `CrmContractArApiIntegrationTest` trong full CRM suite (§6.1); UI drawer Hợp đồng không chạy lại r6 — giữ r5 (`BUG-829` Verified); **r7 regression backend:** `WorkflowCrmContractsIntegrationTest` 8/8 + full CRM suite (`CrmContractArApiIntegrationTest`); UI drawer Hợp đồng không chạy lại r7 — giữ r5 (`BUG-829` Verified); **r8:** backend smoke `WorkflowCrmContractsIntegrationTest` 8/8 + reference full CRM r7 (UI drawer Hợp đồng giữ r5 — `BUG-829` Verified) | **Pass** (r8 backend smoke 8/8; UI giữ r5) | Log `02-crm-suite`; API r4 `bug829.contract.*`, `wf.contract.*`; browser `R5.contract.*`; `f15`; `r4-12`–`r4-14`; `r3-06`–`r3-08` ; r6 log `03-workflow-contracts.log`, full suite §6.1, §4.18; r7 log `03-workflow-contracts.log`, full suite §6.1, §4.19 R-13/R-15; r8 §4.20 R-18, log `09-workflow-contracts.log`; r9 §4.21 R-19/R-21, `results-ir09.json` (contract negative/happy/409), `CrmApprovalTaskBindingIntegrationTest` 7/7, log `02-crm-full-suite.log`/`03-workflow-contracts.log` — `BUG-841` Verified |
| AC-13 | Phiếu Thu, AR Ledger & Tuổi nợ | `CrmContractArApiIntegrationTest` 2/2, `CrmAppendOnlyIntegrationTest` 3/3; F-04 aging 5 rổ, outstanding 2.500.000 | **Pass** | Log `02-crm-suite`; `f16` ; r10 §4.22 R-23: `BUG-832` **Verified** — API bug832 11/11 (5 vòng song song + burst 12 request 200, 1 processed/outbox per account), browser fresh/warm 9/9, `CrmReceivablesAgingConcurrencyIntegrationTest` 1/1, full CRM suite `results-api.json`/`results-cache.json`/`results-backend.json` |
| AC-14 | Đổi / Trả Hàng (`RMA`) Khép Kín | `CrmRmaApiIntegrationTest` 2/2, `CrmOutboxIdempotencyIntegrationTest` 4/4; RMA1 PENDING_APPROVAL, `RETURN_IN`; **r3:** `RMA_APPROVAL` gán `BRANCH_MANAGER` (owner không manager vẫn gán), branchmgr duyệt 200 `APPROVED_WAIT_INVENTORY` qua CRM approval-action; UI drawer RMA báo chưa có công việc phê duyệt (Finding B); **r4 (`BUG-829` Verified):** detail draft `approval_task_id=null`, pending = task id, sau duyệt `null`; `BRANCH_MANAGER` duyệt qua drawer desktop + mobile `390×844`: dialog `unavailable=0`/`submitBtn=1`, 200 `APPROVED_WAIT_INVENTORY`, UI `CHỜ NHẬP KHO`, nút duyệt biến mất, overflow 0/1 `<h1>`/touch 78-0 bad/0 raw key/0 `console.error`; owner `empSalesRep` manager `NULL` vẫn gán branchmgr; **r5 regression:** API RMA branchmgr 200 `APPROVED_WAIT_INVENTORY`; drawer RMA desktop duyệt → `CHỜ NHẬP KHO`, 0 console ; **r6 regression backend:** `WorkflowCrmContractsIntegrationTest` 8/8 + `CrmRmaApiIntegrationTest`/`CrmOutboxIdempotencyIntegrationTest` trong full CRM suite (§6.1); UI drawer RMA không chạy lại r6 — giữ r5 (`BUG-829` Verified); **r7 regression backend:** `WorkflowCrmContractsIntegrationTest` 8/8 + full CRM suite (`CrmRmaApiIntegrationTest`); UI drawer RMA không chạy lại r7 — giữ r5 (`BUG-829` Verified); **r8:** backend smoke `WorkflowCrmContractsIntegrationTest` 8/8 + reference full CRM r7 (UI drawer RMA giữ r5 — `BUG-829` Verified) | **Pass** (r8 backend smoke 8/8; UI giữ r5) | Log `02-crm-suite`; API r4 `bug829.rma.*`, `wf.rma.*`; browser `R5.rma.*`; `f17`, `f18`; `r4-15`–`r4-17`; `r3-09`–`r3-11` ; r6 log `03-workflow-contracts.log`, full suite §6.1, §4.18; r7 log `03-workflow-contracts.log`, full suite §6.1, §4.19 R-13/R-15; r8 §4.20 R-18, log `09-workflow-contracts.log`; r9 §4.21 R-19/R-21, `results-ir09.json` (RMA negative same-role + cross-role CFO), log `02-crm-full-suite.log`/`03-workflow-contracts.log` — `BUG-841` Verified |
| AC-15 | Ticket `SLA` & Tạm Dừng | `CrmTicketApiIntegrationTest` 2/2; F-06 SLA summary + CSAT section | **Pass** | Log `02-crm-suite`; `f19`, `f20`, `f20b` |
| AC-16 | Báo cáo & Thống kê | `CrmReportApiIntegrationTest` 1/1; F-10 reports 6 metric node | **Pass** | Log `02-crm-suite`; `f29` |
| AC-17 | API Contract & Code Quality | `CrmApiContractIntegrationTest` 6/6; API contract checks 5/5 (envelope, error 404 + errors/timestamp, page-size 400, enum 400, no-auth 401); **r4:** DTO mới `approval_task_id` serialize snake_case (contract/RMA/order detail), `CrmApiContractIntegrationTest` 6/6 + `CrmQaRetestRound3IntegrationTest` 6/6 | **Pass** | Log `02-crm-suite` r4; API `bug829.*approval-task-id`, `wf.credit-override.order-approval-task-id`; r9 §4.21 R-19: `CRM_VALIDATION_FAILED` `errors[0].field=task_id`/`VALIDATION_INVALID`/`VALIDATION_REQUIRED`, `CRM_WORKFLOW_LINK_NOT_FOUND` 409 `params.contract_id`; log `02-crm-full-suite.log` (26 class / 100 test) |
| AC-18 | Data View, Sticky Table & Context Menu | F-10 default 100/20-50-100-200, sticky header, ẩn/hiện cột + reset, sort/size URL, context menu 9 item; viewport matrix **169/169**: `390×844` `?filters=1` toolbar 169px tự cuộn, vùng cuộn **206px**, cuộn tới dòng cuối OK, footer **725–835 ≤ 844**, touch 172/0 bad; `840×700` toggle hiển thị, toolbar thu gọn, vùng cuộn **467px** mặc định / **406px** filters-open, footer 645–687; `911×433` 200/139, `840×560` 327/266, `1366×768` 304, `1440×1000` 536; mọi viewport footer trong viewport, chỉ content cuộn, overflow 0 | **Pass** | `vp.390x844.filters-open.*`, `vp.840x700.*`, `probe-840x700-leads.png`, `probe-390x844-filters-open.png`, `vp-390x844-filters-open.png`, `vp-840x700-leads-filters-open.png`, `f02`, `f30`, `f31`; **`BUG-823`, `BUG-822` Verified** |
| AC-19 | Anti-Modal, Route-State, i18n & Zero-Emoji | Nested route/drawer URL/F5/Back/Forward đạt; 0 emoji; 0 `.spec.ts`; shared component; scan 22 màn 0 raw key; host + crm i18n parity (5028/5028, 6625/6625 r4); **r4:** URL drawer `?drawer=order&id=…&tab=approval`/`?drawer=contract&id=…`/`?drawer=rma&id=…` giữ state; 0 emoji, 0 raw key trên order/contract/RMA; workflow inbox merge có rawKey `CRM_ADMIN` từ badge role TopBar → **OBS-02** (Low đề xuất, báo PM); `npm run i18n:check` exit 0; **r5:** `BUG-831` Verified — TopBar desktop + mobile nav drawer nhãn role i18n vi/en cho 5 role `_`, chuyển ngôn ngữ UI vi↔en, 0 raw key/emoji; workflow inbox role holder 0 raw key/emoji; `i18n:check` exit 0 (web 5045/mobile 3800, vi 100%); **r7:** i18n 403 fallback vi `Bạn không có quyền xem toàn bộ công việc.` / en `You do not have permission to view all tasks.` hiển thị đúng không raw key; en actor mismatch đúng; dict host 5060/5060, workflow 5060/5060, crm 6657/6657; `i18n:check` exit 0; 0 raw key/emoji trên admin/CFO/CRM_ADMIN + fallback + order drawer; `audit:shared-ids` exit 0; **r8:** banner lỗi/thành công workflow i18n vi/en đúng (`Đóng (Esc)`/`Close (Esc)`), 0 raw key/emoji, 0 ID trùng, 1 `<h1>`/màn, overflow 0; `i18n:check` exit 0; `audit:shared-ids` exit 0 | **Pass** (r8 — i18n banner close vi/en + 0 raw key/emoji/ID trùng) | `results-id-scan.json`; `results-browser-routes.json`; r4 `results-browser-r4.json`; `logs/i18n-check.log`; ảnh `r4-01`–`r4-17`; r5 `results-browser-r5.json`; ảnh `r5-01`–`r5-24`; r7 `results-browser.json` (`R12.i18n.*`), `results-static-check.json` `i18n.*`, log `i18n-check.log`/`audit-shared-ids.log`; ảnh `r7-17`, `r7-18`, `r7-23`; r8 `results-browser.json` `R16.*`/`R12.*`, log `i18n-check.log`/`audit-shared-ids.log`, ảnh `r8-17`, `r8-18`, `r8-23`, `r8-27`; r9 §4.21 R-20: browser 156/156 (R10/R11/R12/R16), i18n vi/en nút đóng 67.8×32/67.3×32, 0 raw key/emoji, `i18n:check` exit 0, `audit:shared-ids` exit 0 |
| AC-20 | Kiểm thử Thực dụng & Dual-Mode QA | **r4:** backend CRM **89/89** Pass trên PG/Redis thật (`_qa5_crm` + Redis `/9`, 24 class; 65 test còn lại r3 lịch sử 148/148); API **106/106** effective Pass (`api-r4` 105/106 + `api-perm-recheck` 1/1); browser `browser-r4` 44/48 + `fix-mobile-order` 8/8 + `recapture-r4` 3/3 + `cache-check-r4` 5/5; 0 `console.error` toàn bộ luồng CRM/order/contract/RMA/regression/cache; 3 Fail còn lại = OBS-01 (2 console-zero inbox `/apps/workflow`) + OBS-02 (1 rawKey role badge) — **quan sát mới ngoài CRM, báo PM**; desktop `1440×1000` + mobile `390×844` overflow 0/touch ≥40; static 58/58; **30 ảnh mới unique** (cross-dir overlap 0); 1 TR; served==local; regression R-06 Pass; **r5:** API **123/123** Pass trên PG/Redis thật; browser `browser-r5` **117/117** + `cache-check-r5` **5/5**; static **67/67**; 37 ảnh mới unique; 0 `console.error` trên toàn bộ luồng R-07…R-09/cache route sạch; OBS-03 → `BUG-832` (Medium Open-Deferred PM decision 2026-12-28; 500 receivables aging, 1 console.error) ghi §5/§8 — ngoài phạm vi `TASK-819`; backend suite không chạy lại (Java diff 0; lịch sử r4 89/89); **r7:** backend 120 Pass trên PG/Redis thật (CRM full 25 class / 93 test Pass + workflow 8/8 + IAM 3/3 + IAM regression 16/16; DB/Redis QA7 riêng); API 124/124; static 71/71; cache 6/6; fixtures 8/8; browser 103/104 (0 app console.error; **1 Fail `R12.i18n.scope-forbidden.fallback-mobile-layout`** `overflow=0 h1=1 touch=54/bad=1` — nút đóng banner `/apps/workflow` mobile 52×15px + thiếu `id` → `BUG-840` Medium mới); 25 ảnh mới unique/cross-dir 0; **r8:** backend smoke **15/15** trên PG 16/Redis 7 thật DB/Redis QA8 mới (`GlobalRolePermissionIsolationApiTest` 3/3 + `CrmWorkflowActorScopeIntegrationTest` 4/4 + `WorkflowCrmContractsIntegrationTest` 8/8; reference full CRM r7 25 class / 93 test Pass trên cùng backend source `1a831c67`, backend không đổi ở `a4a98b5f`); API 124/124; static 71/71 (served==image 100%, token `c7c511cb9cb9192e`); cache 6/6; fixtures 8/8; top-up 2/2; recapture 7/7; browser **156/156** (0 app console.error; 7 mock-console HTTP 403 dự kiến); **28 ảnh mới** md5 duy nhất/cross-dir overlap 0 nhúng đủ | **Pass** (r8 — `BUG-840` Verified: touch 0 bad, ID ổn định, close button mobile 67.8×40/desktop 32±1; AC-20 Fail r7 đã khắc phục) | `results-api.json` r4, `results-browser-r4.json`, `results-mobile-order-fix.json`, `results-recapture-r4.json`, `results-cache-r4.json`, `static-check-results.json`; §6; r5 `results-api.json` 123/123, `results-browser-r5.json` 117/117, `results-cache-r5.json` 5/5, `static-check-results.json` 67/67, `evidence-md5.json`; §4.17; r7 `results-browser.json` (1 Fail), `results-api.json`, `results-static-check.json`, `results-cache.json`, `results-fixtures.json`, `results-evidence-md5.json`, ảnh `r7-24`, §4.19 R-14; r8 `results-{api,browser,static-check,cache,fixtures,evidence-md5,recapture-r8-03}.json`, log `.tmp/qa-s14-r8/logs/`, §4.20 R-16/R-17/R-18; r9 §4.21 R-19/R-20/R-21: backend full CRM 26 class / 100 test + workflow 8/8 + IAM 3/3 (DB/Redis QA9 mới), API 170/170, browser 156/156 (0 app console.error), static 71/71, cache 7/7, fixtures 8/8, evidence 28 ảnh r9 unique/cross-dir 0 nhúng đủ; host dist stale r6 ghi §8 |
| AC-21 | Phê duyệt `SoD` & Lưu vết 4 Tầng | `CrmAuditApiIntegrationTest` 5/5, `CrmRolePermissionIntegrationTest` 5/5, `CrmSodGuardIntegrationTest` 5/5, `CrmQaRetestRound3IntegrationTest` 6/6; SoD 403 `SOD_VIOLATION` (quotation/contract/merge/reassign); audit scope 4 tầng + audit drawer diff + lineage Pass (`BUG-826` Verified không hồi quy); **r3 role-based DOA (`BUG-827` Open):** 8/8 workflow gán đúng role holder, fallback `TENANT_ADMIN`+`TENANT_OWNER` đúng, 4/8 workflow duyệt được; **r4 (`BUG-827`/`BUG-828`/`BUG-829` Verified):** 7/7 workflow có trigger HTTP duyệt được bởi role holder — `DISCOUNT_APPROVAL` salesmgr 200 `APPROVED`; `CONTRACT_APPROVAL` cfo 200 `ACTIVE` (drawer desktop+mobile); `RMA_APPROVAL` branchmgr 200 `APPROVED_WAIT_INVENTORY` (drawer desktop+mobile); `PAYMENT_REVERSAL` cfo 200 `REVERSED`; `CREDIT_OVERRIDE` cfo 200 → `CONFIRMED`/reject `DRAFT` (drawer desktop+mobile); `CREDIT_LIMIT_CHANGE` cfo 200 → `5000000`/reject giữ nguyên (inbox); `CUSTOMER_MERGE` crmadmin 200 → source `INACTIVE` merged/target `ACTIVE`/reject tách riêng (inbox); `admin`/`admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; fallback `qa-s14-fb` owner 200 → contract `ACTIVE`; `OWNER_REASSIGN` vẫn không trigger HTTP (quan sát C); OBS-01/OBS-02 mới trên inbox/topbar báo PM; **r5 (`BUG-830`/`BUG-831` Verified):** `CFO`/`CRM_ADMIN` duyệt/từ chối `CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE` từ inbox desktop+mobile (0 403/console/banner, chỉ gọi inbox); admin 5 tab + flows/builder/runs/reports; role holder vẫn 403 5 endpoint admin (không nới quyền); fallback `qa-s14-fb` owner 200 → contract `ACTIVE`; `BUG-827`/`BUG-828`/`BUG-829` regression API+browser Pass ; **r6 (`BUG-833` Verified, `BUG-834` phần server/UI Verified):** actor binding 5 role CRM + admin/admin2 backend 4/4; API spoof 403 mismatch, non-assignee 403, task unchanged snapshot/event count, valid reassign/claim 200, cross-tenant 404; UI payload không `actor_user_id`, 0 console, role holder inbox chỉ MINE, admin ALL 200; **phát hiện mới `BUG-838` High** (tenant admin sửa global role `AR_ACCOUNTANT` ảnh hưởng tenant khác — chặn sign-off) + **`BUG-839` Medium** (UI 403 `WORKFLOW_SCOPE_FORBIDDEN` generic/no-MINE fallback); **r7:** `BUG-838`/`BUG-839` Verified; IAM global role cross-tenant 409, AR 27 + 403; UI role holder không `#workflow-screen-btn-4`/chỉ MINE, admin ALL 200; real API 403 (role tạm thu hồi `instance:read`) → reset MINE + reload 200 + i18n vi; actor spoof 403, non-assignee 403, task unchanged; boundary 5 endpoint CFO/CRM_ADMIN 403, admin 200; `BUG-833`/`BUG-834`/`TASK-820` giữ Verified; ghi chú `BUG-840` Medium (banner close button); **r8:** real API 403 desktop+mobile (role tenant tạm cấp rồi thu hồi `workflow:instance:read`) → reset MINE + reload 200 + alert vi + `restoredTasks=23`; cleanup role 200, CFO về 34; success banner close button; `BUG-840` Verified | **Pass** (r8 — `BUG-838`/`BUG-839` giữ Verified; `BUG-840` Verified) | Log `02-crm-suite` r4; API r4 `wf.*`, `fallback.*`, `perm.*`, `regression.*`; browser `R4.*`, `R5.*`; ảnh `r4-01`–`r4-17`; r5 API `wf.*`/`perm.boundary.*`/`fallback.*`; browser `R7.*`/`R9.*`; ảnh `r5-01`–`r5-16`, `r5-25`–`r5-30` ; r6 `results-api.json`/`results-browser.json`, ảnh `r6-01`–`r6-19`, §4.18 R-10/R-11/R-12, §5; r7 `results-api.json`, `results-browser.json` `R10/R11/R12.*`, ảnh `r7-01`–`r7-19`, `r7-23`–`r7-25`, §4.19 R-13/R-14; r8 `results-browser.json` `R12.real403.*`, ảnh `r8-25`, `r8-28`, §4.20 R-16/R-17; r9 §4.21 R-19/R-21: `BUG-841` Verified — 15 negative same-role/cross-role 400 `CRM_VALIDATION_FAILED` `task_id`/`VALIDATION_INVALID` không mutate, 8 thiếu `task_id` 400 `VALIDATION_REQUIRED`, 4 task `COMPLETED` 400 `VALIDATION_INVALID`, 8 happy path 200, 409 `CRM_WORKFLOW_LINK_NOT_FOUND`; `CrmApprovalTaskBindingIntegrationTest` 7/7 ; r10 §4.22 R-25: `BUG-836` **Verified** docs-only — AC-21/CONF 3.1 ↔ DES-API 1.4 §5.3/§5.19.3 ↔ TRACE 1.3 §7.5 ↔ code `CrmAccountService.java:703-727`, code diff 0, `results-bug836-crosscheck.json` |
| AC-22 | Tích hợp Dynamic Form Builder | `CrmFormIntegrationTest` 2/2, `FormDefinitionQueryContractsIntegrationTest` 5/5; schema TENANT/BRANCH + system locked + snapshot; UI 7 drawer form động, schema `CRM_*` 200, 0 console.error | **Pass** | API `form.*`; `F1..F6.drawer-form-schema`; `F10.form-schema.all-200-CRM`; `f12b` |
| AC-23 | Kết xuất Báo giá, Hợp đồng, `VietQR` & Email | PDF 4 loại 200 + watermark + glyph dấu 11/11 + DejaVuSans Type0; signed URL 200; lỗi 401/403/404; 410 expired Pass; email drawer 200 + history + email row 22; gửi email mới qua drawer ghi outbox `doctpl.email.sent` `source_module='document-template'` → `crm_processed_events` + `crm_email_logs` + activity `EMAIL`/`EMAIL_SENT` trong API + Customer 360 Activity Timeline, replay idempotent; `doctpl.output.issued` render mới ghi document link + processed event; drawer không tự chọn/không hiển thị UUID, default/`templateId`/mã `QA_BAO_GIA` đều 200, 0 `console.error` | **Pass** | API `document.*` 25/25, `signed.*` 6/6, `email.*` 7/7, `render.*` 2/2; probe-824 15/15, probe-825 10/10; `f28`, `f33`–`f35`, `bug824-r2-*`, `bug825-r2-*`, `pdf-*-page1.png`; **`BUG-824`, `BUG-825` Verified**; ghi chú DOCX/HTML/VietQR visual — §8 |
| AC-24 | Module #11 in-process & Lifecycle | `ModuleRegistryTest` 6/6 (11 module, 183 permission/63 `crm:*`), boundary 6/6, foundation 4/4; toggle off → 403 `MODULE_DISABLED_FOR_TENANT` (leads/overview), manifest/menu ẩn, UI báo module tắt; bật lại dữ liệu còn (API total 58; UI rows 58) | **Pass** | API `module.*` 9/9; `module-toggle-ui.mjs` 8/8; log `08`, `09`; `module-toggle-*.png` |
| AC-25 | Direct Sales Path (Q1) & Pre-order/Backorder (Q5) | Seed direct opp/quote/SO, Q1 audit; backorder `CONFIRMED_BACKORDER` không reserve; thiếu hàng 422 + alternatives; cancel release | **Pass** | Log `02-crm-suite`; F-02/F-03; `f13` |
| AC-26 | RMA Variants (Credit Note / Refund / Exchange / Restocking Fee) | `CrmRmaApiIntegrationTest` 2/2; RMA-00001/2/3 đủ 3 hình thức; state machine; `RETURN_IN` | **Pass** | Log `02-crm-suite`; `f17`, `f18` |
| AC-27 | CSAT Sau Đóng Ticket | `CrmTicketApiIntegrationTest` 2/2; F-06 CSAT section; tắt CSAT theo tenant | **Pass** | Log `02-crm-suite`; `f20b` |
| AC-28 | Tenant Configuration (US-24) | `CrmSettingsApiIntegrationTest` 5/5; API settings 9/9: 422 `CRM_SETTINGS_INVALID`, 403 salesrep, crmadmin cập nhật (lead_sla_hours=48, pct=20), audit 472, restore | **Pass** | Log `02-crm-suite`; API `settings.*`; `f23`, `f26` |
| AC-29 | Context Continuity & Minimal Actions | Key/scope/212 byte/whitelist/no PII/URL-first/3 records giảm 100%/isolation Pass; forget xóa URL + `context` + `filters.branch_id`, màn sau không tái áp dụng; branch/pipeline không hợp lệ bị bỏ qua im lặng, 0 request sai, memory dọn sạch | **Pass** | `results-browser-routes.json` `ctx.*`; §4.12 |
| AC-30 | Screen Header, Info Copy, Filter/Toolbar & Form/Drawer | 1 `<h1>`/màn (0 màn lỗi/22 màn scan), control desktop 32/40, drawer footer không che field cuối, validation 1 nơi, 0 raw key/emoji/console.error; **r4:** order/contract/RMA drawer desktop + mobile `390×844` 1 `<h1>`, overflow 0, touch ≥40 (order 126/0, contract 109/0, RMA 78/0 bad), reject thiếu lý do hiển thị 1 lỗi inline + `aria-invalid=true`; 0 raw key/emoji/console.error trên toàn bộ màn CRM; OBS-02 badge role `CRM_ADMIN` TopBar (workflow inbox); **r5:** role badge TopBar desktop + mobile nav drawer localized vi/en (5 role `_`), 0 raw key/emoji; workflow inbox role holder + admin 1 `<h1>`, overflow 0, touch ≥40 (44/0, 54/0, 57/0, 32/0, 42/0, 45/0 bad), 0 `console.error`; OBS-02 → `BUG-831` Verified ; **r6:** workflow inbox role holder/admin desktop+mobile 1 `<h1>`, overflow 0, touch ≥40 (32/0, 45/0, 88/0 bad), 0 raw key/emoji, 0 `console.error`; i18n 403 mock hiển thị translated-generic "Không tải được hộp thư việc." (không raw key) nhưng sai thông điệp cụ thể/không fallback → `BUG-839` Medium; order drawer h1=1/0 console; **r7:** workflow inbox admin/CFO/CRM_ADMIN desktop+mobile overflow 0, 1 `<h1>`, 0 raw key/emoji, 0 app `console.error`; touch admin 88/0, CFO 45/0, CRM_ADMIN 32/0, CFO drawer 34/0; **banner 403 fallback mobile: nút đóng `Đóng (Esc)` 52×15px + `id=null` → `BUG-840` Medium (touch 54/1 bad)**; order drawer + regression orders/customers 1 `<h1>`, footer visible, overflow 0; **r8:** banner close button error/success có stable ID, mobile 67.8×40px, desktop 67.8×32/67.3×32px, touch bad=0 mọi luồng, click đóng xóa banner, overflow 0, 1 `<h1>`, 0 raw key/emoji/console.error; `BUG-840` Verified | **Fail** (r10 — hồi quy mới mobile `390×844` CRM Receivables từ fix `BUG-835`: h1 width 0/cao 260px 13 dòng, header 273px, footer 875–985 > viewport 844; đề xuất `BUG-842` High; lịch sử Pass r8 giữ nguyên) | `results-id-scan.json`; `results-browser-viewports.json`; `results-browser-r4.json`; `results-mobile-order-fix.json`; ảnh `r4-01`–`r4-24`; r5 `results-browser-r5.json`; ảnh `r5-01`–`r5-37` ; r6 `results-browser.json`, ảnh `r6-01`–`r6-19`, §4.18, §6.5; r7 `results-browser.json`, ảnh `r7-24`, `r7-16`, §4.19 R-14/R-15; r8 `results-browser.json`, ảnh `r8-17`–`r8-19`, `r8-23`–`r8-28`, §4.20 R-16; r9 §4.21 R-20: touch 0 bad (admin 94/0, CRM_ADMIN 32/0, CFO 49/0 + drawer 34/0 + success 24/0, fallback 54/0 & 50/0, real403 28/0), overflow 0, 1 h1, 0 raw key/emoji/console ; r10 §4.22 R-24: `browser.390x844.crm-receivables` Fail, 42/43 browser check, `results-browser.json`/`results-new-finding.json`, `r10-06` |
| AC-31 | URL-Driven State & Route Alias | 4 root/alias hydrate `/settings/apps/crm/home` replace, **overview=1**, push=0, không loop; `/apps/crm/settings` → `/settings/apps/crm/settings` replace=1; F5/Back/Forward đạt; deep link thắng bộ nhớ | **Pass** | `results-browser-routes.json` `route.*`; §4.12 |
| AC-32 | Stable Element ID | 22 màn/**9076 ID** (7646 `crm-*`), 0 ID trùng, 0 raw key, 5 bucket ID duy nhất; quan sát snake_case cột/UUID cell (§8); **r7:** không phát hiện ID trùng mới trên các màn workflow/order/CRM kiểm; ghi nhận nút đóng banner error/success workflow (`workflow-screen.component.html:85,94`) không có `id` → `BUG-840` Medium; **r8:** `#workflow-screen-banner-error`/`-success`, `#workflow-screen-btn-close-error`/`-success` duy nhất, chọn bằng `#id`, 0 ID trùng; `BUG-840` Verified | **Pass** (r8 — `BUG-840` Verified; 0 ID trùng) | `results-id-scan.json`; `F1.customer360.ar-buckets`; r7 `results-browser.json`, `BUG-840`, §4.19 R-14; r8 `results-browser.json`, §4.20 R-16; r9 §4.21 R-20: `#workflow-screen-btn-close-error`/`-success` unique mọi luồng, `#workflow-screen-btn-4` ẩn role holder, 0 ID trùng mới, `audit:shared-ids` exit 0 |
| AC-33 | Static Cache, Build-Token & Served==Local | **r4:** `static-check-r4.mjs` 58/58 Pass — served==image dist md5 `index.html` `da61048471c7987d2db93934045b845e` + 11/11 `main.js` (crm `42f630b8044903f1d47766edf8675ad8`) + 11 styles + crm i18n `vi` `03eab2c5613fadb5876cf67b9191f591`/`en` `ee9d661f7f40310c7ce8190a260106b3`; token served `c7c511cb9cb9192e`; 1 `Cache-Control`; no-cache/immutable; 404 module không SPA; old-cache/revalidate Pass; host dist rebuild khớp image crm `main.js`/i18n; `cache-check-r4.mjs` fresh/warm/old-token/persistent 5/5 (0 console.error); **r5:** `static-check-r5.mjs` **67/67** Pass — served==image dist md5 `index.html` `394ed13d97d929b11b5bc646ec35cf36`, workflow/crm `main.js` `b4ecf8d0a59c79596d0126106b2a573b`/`c378bb218e0ef5acff704cf7918b7d11`, crm/workflow i18n; token served `c7c511cb9cb9192e`; host dist rebuild khớp image (host token `87d8c2df8df42cf7`); headers no-cache/immutable; 404 module không SPA; old-cache/revalidate Pass; `cache-check-r5` fresh/warm/old-token/persistent **5/5** trên route sạch (`BUG-832` receivables tách riêng, Open-Deferred) ; **r6:** `static-check-r6.mjs` **71/71** — served==image dist md5 `index.html` `394ed13d97d929b11b5bc646ec35cf36` (11 main.js + 11 styles + 4 i18n + root assets khớp); token served `c7c511cb9cb9192e` == sha256(11 styles); host dist main.js 11/11 + i18n 4/4 == served, host token `87d8c2df8df42cf7` khác do Tailwind (hostOnlySelectors=80, imageOnlySelectors=0 — `BUG-837` Low Deferred giữ nguyên); headers no-cache/immutable; 404 module không SPA; old-cache/revalidate Pass; `cache-check-r6` **6/6** (fresh customers, warm reload + workflow bundle, old-token 200 121959 no-cache + i18n new keys, persistent reopen workflow ALL 0 console); **r7:** `static-check-r7` 71/71 — served==image 100% (index `394ed13d…`; 11/11 `main.js` + 11/11 styles + 4 i18n + root assets; workflow `main.js` `09ab4196…`/styles `d4aa74c6…`, crm `main.js` `759465b1…`/styles `9f1e7df1…`); token served `c7c511cb9cb9192e` == sha256(11 styles); headers no-cache/immutable; 404 module không SPA; old-cache 200/304; host dist không rebuild r7 (stale r6 — host workflow main.js hostMatch=false, crm main.js hostMatch=true; `BUG-837` Low Deferred giữ nguyên); `cache-check-r7` 6/6 (fresh customers, warm reload + workflow, old-token len 121959 no-cache + i18n keys, persistent reopen workflow 0 console); **r8:** `static-check-r8` **71/71** — served==image 100% (index `394ed13d…`; 11/11 main.js + 11/11 styles + 4 i18n + root assets; workflow `main.js` `389d1de8…`/styles `d4aa74c6…`, crm `main.js` `759465b1…`/styles `9f1e7df1…`); token served `c7c511cb9cb9192e` == sha256(11 styles); headers no-cache/immutable; 404 module không SPA; old-cache 200/304; host dist không rebuild r8 (stale r6 `87d8c2df8df42cf7`, host workflow `main.js` stale — `BUG-837` Low Deferred); `cache-check-r8` **6/6** (fresh customers, warm workflow, old-token 200 len 121959 no-cache, persistent workflow 0 console) | **Pass** (r10 — `BUG-837` **Verified**: host==image==served 435/435, token `eaaea3ae5f4fdd25`, selector parity 833/833 + 11 module 0 diff, static 36/36, cache 9/9) | `static-check-results.json` r4; `results-cache-r4.json`; ảnh `r4-22`–`r4-24`; §6.3; r5 `static-check-results.json`; `results-cache-r5.json`; ảnh `r5-35`–`r5-37`; §6.3 ; r6 `results-static-check.json`, `results-cache.json`, ảnh `r6-20`–`r6-22`, §6.3; r7 `results-static-check.json`, `results-cache.json`, ảnh `r7-20`–`r7-22`, §6.3; r8 `results-static-check.json`, `results-cache.json`, ảnh `r8-20`–`r8-22`, §6.3; r9 §4.21 R-20: `static-check-r9` 71/71 served==image 100% (`index` `394ed13d…`, workflow `389d1de8…`, crm `759465b1…`, token `c7c511cb9cb9192e`), cache 7/7 (fresh/warm/old-token/persistent + warm fixture `05a1de8f`/`COMPLETED`), host stale r6 ghi §8 ; r10 §4.22 R-26: host rebuild 531.0s, `results-static-check.json` 36/36, `results-cache.json` 9/9, `r10-cache-01..03` |
| AC-34 | Referral — Lưu Người Giới Thiệu | API 14/14 (4 loại, inactive/not-found, missing name, invalid type, none shape, self-ref 422, out-of-scope 403, no commission endpoint/field, fallback `Đỗ Văn Sơn` inactive); audit diff referrer | **Pass** | API `referral.*`; `f03`, `f04`; log `02-crm-suite` |

Chỉ ghi `Pass` khi có baseline, actual/expected và ảnh/log tương ứng. `Not Run`/`Blocked` không thay `Pass`.

## 3. Môi trường, baseline và dữ liệu

- **Baseline r11:** HEAD `0f9a9ed0bb36699044e64106f86f0ea6a4b043b1` branch `fix/sprint-14-carryover-bugs` (commit "fix(shared-ui): prevent PageHeader title collapse on mobile with action buttons (BUG-842/TASK-829)", parent `3259917d`), working tree `STATUS_LINES=0` (`00-baseline-before-deploy.txt`); diff r10 `c6d55568..0f9a9ed0` 42 file / +5161 −51: **code sản phẩm duy nhất** `src/frontend/shared/components/page-header/page-header.component.html` (2 dòng: title `min-w-0` → `min-w-24`, action wrapper thêm `max-w-full`); docs/items/evidence r10 + `BUG-842`/`TASK-829` + trạng thái item; **backend/migration/inventory/CRM source 0 file thay đổi** (`results-backend-carryforward.json` — `backendSourceIdentical=true`, `backendChangedFiles=[]`).
- **Rebuild/redeploy r11:** host `node scripts/build-web-sme.mjs` exit 0 **191.3s**, 11 module bundles, token **`d4c0b063f94a0b0e`** (`04-host-web-build.log`); `docker compose build web` exit 0 (`01-docker-build-web.log`, BuildKit dùng cache layer cho build stage vì source context giống hệt Dev build pre-commit cùng 2 dòng PageHeader; image `openerp/openerp-web:sme-local` **`6f131b91b6d6`** digest `sha256:6f131b91b6d6bc794192b71655162768577554f9df5bbe55fdf9df74932f34f3`); `docker compose up -d --no-deps web` recreate container start `2026-12-28T14:41:41Z` healthy (`02-compose-up.log`, `UP_EXIT=0`); backend image **giữ `434312fe9ab4`** (source không đổi từ r10), container start `13:07:16Z` healthy; 4/4 SME healthy; PostgreSQL 16/Redis 7.2/volume `openerp-pgdata`/`openerp-storage` giữ nguyên, không reset; Flyway **`V12.15.1`** applied giữ nguyên; `deploy-check-r11.sh` xác nhận `bin_allocations jsonb` nullable, `chk_res_bin_allocations_array`, RLS `t|t` + 1 policy + grants, `sys_entity_registry` `inventory|StockReservation|stock_reservations|t`, tenant `qa-s14-crm` 11 module ACTIVE (`results-deploy-check.txt`).
- **Static served==local r11:** host == image dist == served **435/435 file** md5; token cả 3 **`d4c0b063f94a0b0e`**; index md5 **`48f7d108ccc702268eda711a7a8605e9`**; root `styles-75Q3FL5R.css` 74,638B selectors **834/834/834** (hostOnly 0/imageOnly 0/servedVsImage 0); 11/11 module main+styles khớp + selector diff 0; token served == sha256(11 module styles); utility `min-w-24`/`max-w-full` có ở root + 11 module, 4 utility cũ giữ nguyên — §6.3.
- **Hạ tầng/dữ liệu r11:** không tạo DB/Redis test mới (backend kế thừa r10 QA10); API/browser/cache r11 chạy trên live DB `openerp` tenant `qa-s14-crm` + Redis thật; fixtures additive mới: 3 bộ kho/SKU `WH-00-{BIN,TREE,NONE}11-r11my7e357u` (`SO-00097`/`SO-00099`/`SO-00101`), các cặp account quá hạn A–H (`SO-00103`–`SO-00112`, trong đó 2 đơn DRAFT `SO-00109`/`SO-00110` do thiếu tồn trước top-up) + 1 phiếu nhập top-up `PURCHASE_IN` +12 SKU-S14-002 (`INV_RECEIPT_POSTED`) cho kho `WH-QA-HN`; không xóa dữ liệu cũ/không đụng tenant khác, không reset volume.
- **Baseline r10:** HEAD `c6d55568280b05d2a075560797084096938c99d3` branch `fix/sprint-14-carryover-bugs` (commit "fix(sprint-15): resolve Sprint 14 carry-over bugs BUG-815/832/835/836/837", parent `a74c95c6`); `STATUS_LINES=0` tại thời điểm deploy 20:08 +07 (`03-deploy-check.txt`); diff `a74c95c6..c6d55568` 43 file: code inventory (V12.15.1, `StockReservation`, `ReservationService`, `InventoryInProcessSupport`, `InventoryPostingService`, 2 test), CRM (`CrmSlaService` + 2 test mới `CrmReceivablesAgingConcurrencyIntegrationTest`/`CrmSalesOrderBinModeIntegrationTest` + 2 support `CrmTestEnv824/825`), shared `page-header.component.html`, `src/frontend/web/src/styles.css` + 11 module `styles.css`; docs 18 file (CONF 3.1, DES-API 1.4, TRACE 1.3, DES-ARCH/DB 1.3, ADR-S14-002 1.4, DEP-CRM-001 1.7, 5 BUG, 5 TASK + reading guide Sprint 15) — **`CrmAccountService.java` diff 0**; working tree sau QA: sửa `TR-S14-001` 1.10→1.11, `TP-S14-001` 1.5→1.6, 5 `BUG-815/832/835/836/837`, 5 `TASK-824..828`; tạo mới `evidence/qa-2026-12-28-r10/`; **chưa commit/push**.
- **Image/container r10:** `docker compose build backend web` → `docker compose up -d --no-deps backend web` giữ nguyên PostgreSQL/Redis/volume (`openerp-pgdata`, `openerp-storage`): backend `openerp/openerp-backend:sme-local` **`434312fe9ab4`** (digest `sha256:434312fe9ab4c9e208a167bd2ffb889b3686dc8acd6dd34527505bf4acfce49f`, created 2026-12-28T13:04:40Z, container start 13:07:16Z), web `openerp/openerp-web:sme-local` **`498f3b72076d`** (digest `sha256:498f3b72076d70d7f8263567c7aea94807ecdf977a1f8ea0e10c79b518c302a2`, created 13:06:22Z, container start 13:08:05Z); 4/4 container SME `(healthy)` (PG/Redis started 2026-12-28T02:19:57Z, không reset); container QA `qa10-redis` port 16379; log `.tmp/qa-s14-r10/logs/01-docker-build.log` (`BUILD_EXIT=0`), `02-compose-up.log` (`UP_EXIT=0`), `03-deploy-check.txt`; `/q/health/ready` 200, `/healthz` 200; host dist rebuild `node scripts/build-web-sme.mjs` exit 0 (531.0s, 11 module bundles merged, token injected `eaaea3ae5f4fdd25`; log `04-host-web-build.log`).
- **Schema/migration r10:** Flyway trên `openerp`: `12.15.1 inventory reservation bin allocations` success=`t` (mới); `12.15.0`, `12.14.0`… giữ nguyên; migration `V12.15.1__inventory_reservation_bin_allocations.sql` thêm cột nullable `stock_reservations.bin_allocations JSONB` + constraint `chk_res_bin_allocations_array` (`bin_allocations IS NULL OR jsonb_typeof(bin_allocations) = 'array'`); RLS flags `relrowsecurity|relforcerowsecurity = t|t`, policy count 1, grants `openerp_app` DELETE/INSERT/SELECT/UPDATE, column privileges INSERT/SELECT/UPDATE; `sys_entity_registry` row `inventory|StockReservation|stock_reservations|t` (fields có `binAllocations`); tenant `qa-s14-crm` 11/11 module ACTIVE; tenant `qa-s14-fb` giữ nguyên; `results-deploy-check.txt`.
- **Hạ tầng thật r10:** PostgreSQL 16-alpine + Redis 7.2-alpine; DB/Redis test QA10 mới (QA sở hữu, không dùng DB Dev/QA9/live): `openerp_test_s14_qa10_crm` (+ `_qa10_append`/`_qa10_backfill`/`_qa10_rls`) + Redis `/9`, `openerp_test_s14_qa10_inv` + Redis `/10` trên container `qa10-redis` port 16379; API r10 chạy trên DB `openerp` tenant `qa-s14-crm` + Redis thật; PG snapshot `PG_VERSION` before/after `00-pgversion-before-all.txt`/`00-pgversion-after-all.txt`; không H2/mock DB.
- **Dữ liệu r10:** additive tenant `qa-s14-crm` (§0.3): 3 kho/SKU bin `WH-00-BIN10-r10my7as3ma`/`WH-00-TREE10-r10my7as3ma`/`WH-00-NONE10-r10my7as3ma`, 4 account quá hạn A/B/C/D (`SO-00093`–`SO-00096`) + 3 account BUG-815; không xóa dữ liệu cũ/không đụng tenant khác, không reset volume; browser fixtures C/D mới trước fresh cache + API A/B mới trước parallel rounds; QA không sửa global role/tenant khác.
- **Công cụ r10:** Playwright chromium headless qua `e2e/node_modules/playwright`; script QA tạm `.tmp/qa-s14-r10/{backend-r10.sh,lib.mjs,pwlib.mjs,api-r10.mjs,static-check-r10.mjs,cache-check-r10.mjs,browser-r10.mjs,bug836-crosscheck-r10.mjs,evidence-md5-r10.mjs,parse-backend-r10.mjs}`; kết quả `evidence/qa-2026-12-28-r10/results-*.json` + log `.tmp/qa-s14-r10/logs/`; selector theo `#id` (UI/UX Mục 8); `npm run audit:shared-ids` exit 0; `npm run i18n:check` exit 0; `check-docs.mjs` 0 lỗi; `git diff --check` 0.
- **Giới hạn môi trường r10:** (1) Redis container `qa10-redis` riêng port 16379, DB `/9` CRM + `/10` inventory (không shared `openerp-redis`); (2) không SMTP thật — mail mock; (3) host dist r10 **đã rebuild** và khớp image/served 435/435 (khắc phục stale r9); (4) API r10 chỉ targeted 47/47 + BUG-836 docs cross-check, không chạy lại 170/124 regression/permission matrix r9; (5) browser r10 **43 check** Dual-Mode trên CRM/inventory/core/employee/roles (không chạy lại 156 check r9); (6) optional core tests (`ModuleBoundaryArchitectureTest`, `ModuleRegistryTest`, `ModuleFoundationIntegrationTest`) **Not Run** r10; (7) locales ngoài `vi`/`en` missing 86 non-strict; (8) PDF/signed URL/410/XLSX/DOCX/Ionic thật không chạy lại r10 (lịch sử).

> **Lịch sử các mục dưới đây là lượt r9 (`1.10`, baseline `dbc7256b`) — giữ nguyên:**

- **Baseline:** HEAD `dbc7256b0b7a23373012d6358f99c0f0eb0fee78` branch `docs/sprint-14-tr-1-6-closure` (commit "fix(crm): bind approval-action task_id to entity open workflow link (IR-09/BUG-841, TASK-823)"); working tree sạch trước QA (`STATUS_COUNT=0`, log `00-baseline-before-deploy.txt`); diff `4190a05c..dbc7256b` gồm 13 file: code chỉ 5 service CRM (`CrmWorkflowSupport` +43 dòng, `CrmContractService`/`CrmQuotationService`/`CrmRmaService`/`CrmReceivableService` +1 dòng mỗi file) + 2 test CRM (`CrmApprovalTaskBindingIntegrationTest` 618 dòng, `CrmTestEnv823` 29 dòng); docs `ADR-S14-002` 1.3, `ADR-S14-003` 1.1, `DES-API-S14-001` 1.3, `BUG-841`, `TASK-823`, `REV-S14-006` 1.0 — **không backend/UI nào khác, web source không đổi**; working tree sau QA: sửa `TR-S14-001` 1.9→1.10, `TP-S14-001` 1.4→1.5, `BUG-841`, `TASK-823`, `TASK-813`; tạo mới `evidence/qa-2026-12-28-r9/` (28 PNG + 7 JSON); **không commit/push**.
- **Image/container:** `docker compose build backend web` → `docker compose up -d --no-deps backend web` giữ nguyên PostgreSQL/Redis/volume (`openerp-pgdata`, `openerp-storage`): backend `openerp/openerp-backend:sme-local` `7658f25155ab` (digest `sha256:7658f25155abce30855930215de2d6a17486d07606ba826da05b929ead175773`, created 2026-12-28T09:02:07Z, container start 09:04:24Z), web `openerp/openerp-web:sme-local` `1980cdac4640` (digest `sha256:1980cdac4640070a642a1f173b27c11e7f8ebe06c224dc8bb8b217659674d7ff`, created 2026-12-28T07:14:56Z — layer cache vì web source không đổi, container start 09:04:47Z); 4/4 container `Up … (healthy)` (PG/Redis started 2026-12-28T02:19:57Z, không reset); không `down -v`; log `.tmp/qa-s14-r9/logs/01-docker-build.log` (`BUILD_EXIT=0`), `02-compose-up.log` (`UP_EXIT=0`), `03-deploy-check.txt`; `/q/health/ready` 200, `/healthz` 200.
- **Schema/migration:** Flyway trên `openerp`: `12.15.0 crm module seed`, `12.14.0 crm module schema`, `12.13.0`… success=`t` giữ nguyên (không có migration mới); tenant `qa-s14-crm` 11/11 module ACTIVE; tenant `qa-s14-fb` giữ nguyên; global role `AR_ACCOUNTANT` 27 quyền chuẩn (26 `crm:*` + `workflow:task:action`); audit SUCCESS lịch sử 1 row giữ nguyên.
- **Hạ tầng thật:** PostgreSQL 16-alpine + Redis 7.2-alpine; DB/Redis test r9 tạo riêng (QA9, tên mới): `openerp_test_s14_qa9_crm` (+ `_qa9_append`/`_qa9_backfill`/`_qa9_rls`) + Redis `/9`, `openerp_test_s14_qa9_wf` + Redis `/10`, `openerp_test_s14_qa9_iam` + Redis `/12`; **không** dùng DB Dev `openerp_test_s14_823_crm`/DB QA8/QA7/live; không dùng H2/mock DB; API r9 chạy trên DB `openerp` tenant `qa-s14-crm` + Redis thật; PG snapshot `PG_VERSION` before/after `00-pgversion-before-all.txt`/`00-pgversion-after-all.txt` (chi tiết §6.1); Redis `/9` 0→0, `/10` 0→0, `/12` 0→10 (flush về 0 trước IAM, log `06-redis-flush12.log`, `00-summary-r9.txt`).
- **Dữ liệu:** seed additive tenant `qa-s14-crm` + fixture r9 (§0.3); không sửa/xóa tenant khác, không reset volume, không xóa tenant `qa-s14-fb`; QA không sửa dữ liệu global role; role tenant tạm `QA9_REVOKE_*` được xoá sạch cuối test; `credit_override_enabled` restore `false`; link `CL` của hợp đồng `ac8d8514-…` chuyển tạm `CANCELLED` bằng fixture SQL rồi khôi phục `OPEN` (`openCount=1`).
- **Công cụ:** Playwright chromium headless qua `e2e/node_modules/playwright`; script QA tạm `.tmp/qa-s14-r9/{backend-r9.sh,lib.mjs,pwlib.mjs,static-check-r9.mjs,cache-check-r9.mjs,fixtures-r9.mjs,api-r9.mjs,browser-r9.mjs,evidence-md5.mjs,parse-backend.mjs}`; kết quả `evidence/qa-2026-12-28-r9/results-*.json` + log `.tmp/qa-s14-r9/logs/`; selector theo `#id` (UI/UX Mục 8); kiểm tài liệu bằng `check-docs.mjs`; `git diff --check` (kết quả cuối ghi trong báo cáo QA/PM và §8).
- **Giới hạn môi trường:** (1) Redis 7 chỉ 16 DB (0–15): `/9`,`/10`,`/12` dùng cho QA9; (2) không có SMTP/Mailpit thật — mail mock (`OPENERP_MAIL_MOCK=true`); (3) **host dist `src/frontend/web/dist/web/browser` không rebuild ở r9** (còn từ r6: token `87d8c2df8df42cf7`, host workflow `main.js` `6ae46a3e716306906a219acdb2403131` chưa có fix `BUG-839`/`BUG-840` → `hostMatch=false`; host crm `main.js` `hostMatch=true`; `hostOnlySelectors=80`, `imageOnlySelectors=0` — `BUG-837` Low Deferred); served==**image dist** 100% (71/71) là bằng chứng served==local theo work order; (4) **`GET /api/v1/auth/me` không tồn tại trên baseline → 404 `NOT_FOUND`** — quyền đo bằng JWT + SQL (§6.2); (5) browser r9 không chạy lại F-01…F-10/4.11–4.19/R-01…R-15 (lịch sử), r9 chạy R-19…R-21 + regression browser R-10…R-12/R-16; (6) `BUG-815`/`832` Medium + `BUG-835`/`836`/`837` Low Open-Deferred theo PM decision 2026-12-28 giữ nguyên; (7) locale khác `vi`/`en` missing 86 non-strict; (8) PDF/signed URL/410 không chạy lại r9 (lịch sử 1.2–1.4).
## 4. Kiểm thử theo luồng sử dụng

> **Lịch sử 1.2/1.3/1.4:** các flow F-01…F-10, 4.11 viewport, 4.12 route/cache, 4.13 regression 10 module, 4.14 module toggle, R-01…R-03 (§4.15) và R-04…R-06 (§4.16) được chạy trên baseline 1.2/1.3/1.4 — giữ nguyên làm bằng chứng lịch sử. **Lượt retest vòng 5 (baseline `71fb4c78`, image web `a11a8a7c188c` + backend `552c856d2e11`, token `c7c511cb9cb9192e`) chạy 3 flow R-07…R-09 tại §4.17**, kèm regression API 123/123 + cache trong R-09; không chạy lại toàn bộ F-01…F-10, 4.11–4.14, R-01…R-06 (API 123/123 + browser R-09 + backend lịch sử phủ hồi quy).
>
> **Lượt retest vòng 8 (baseline `a4a98b5f`, image web `100523df1343` + backend `15de0cfab7e3`, token `c7c511cb9cb9192e`) chạy 3 flow R-16…R-18 tại §4.20**, kèm regression browser R-10…R-15 (156/156) + API 124/124 + cache 6/6 + static 71/71 + fixtures 8/8; không chạy lại toàn bộ F-01…F-10, 4.11–4.19, R-01…R-15 (lịch sử).
>
> **Lượt retest vòng 9 (baseline `dbc7256b`, image backend `7658f25155ab` + web `1980cdac4640`, token `c7c511cb9cb9192e`) chạy 3 flow R-19…R-21 tại §4.21**, kèm regression API 124/124 + browser R-10…R-12/R-16 (156/156) + static 71/71 + cache 7/7 + fixtures 8/8 + backend full CRM 26 class / 100 test + workflow 8/8 + IAM 3/3 trên DB/Redis QA9 mới; không chạy lại toàn bộ F-01…F-10, 4.11–4.20, R-01…R-18 (lịch sử).
>
> **Lượt retest vòng 10 (baseline `c6d55568`, image backend `434312fe9ab4` + web `498f3b72076d`, token `eaaea3ae5f4fdd25`) chạy 5 flow R-22…R-26 tại §4.22**, kèm API targeted 47/47 + static 36/36 + cache 9/9 + backend inventory full 19 class / 60 test + CRM full 28 class / 102 test trên DB/Redis QA10 mới; không chạy lại toàn bộ F-01…F-10, 4.11–4.21, R-01…R-21 (lịch sử). Kết quả carry-over: 4 Pass / 1 Fail (R-24 `BUG-835` + hồi quy mới `BUG-842` đề xuất).
>
> Script 1.2: `browser-flows.mjs`, `browser-viewports.mjs`, `browser-routes.mjs`, `api-retest.mjs`, `scan-ids.mjs`, `module-toggle-ui.mjs`, `smoke-old-modules.mjs`, `probe-824.mjs`, `probe-825.mjs`, `probe-822.mjs`, `recapture-dups.mjs`, `recapture-mobile2.mjs` (`.tmp/qa-s14-r2/`).
>
> **Cập nhật 1.6 (2026-12-28):** không chạy lại flow; toàn bộ nội dung §4 giữ nguyên từ 1.5 (bằng chứng lịch sử).

### F-01 — Lead → Customer 360 → Referral (EC-13)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` (`qa-s14-admin`) / Quản lý Lead, xem Customer 360, kiểm Referral 4 loại + fallback + validate |
| Tiền điều kiện | Lead additive (58 dòng tại thời điểm chạy), Account `ACC-S14-001` có HĐ/SO/phiếu thu, referrer inactive `Đỗ Văn Sơn`, 4 user role khác đã đăng nhập |
| AC liên quan | AC-03, AC-04, AC-05, AC-19, AC-30, AC-32, AC-34 |
| Kết quả | **Pass** (0 `console.error`, 0 raw key, 0 emoji) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/settings/apps/crm/leads` | Bảng đầy đủ, 1 `<h1>` `Khách hàng tiềm năng` (`#crm-lead-header-title`), footer `#crm-lead-list-footer` trong viewport, overflow 0, 0 raw key/emoji | `rows=58`, `h1=1`, footer 929–987 ≤ 1000, `overflowPx=0`, `raw=[]`, `emoji=[]` | Pass |
| 2 | Chuột phải dòng Lead | Context menu `#crm-lead-context-menu` đủ mục, đóng bằng Esc/click ngoài | 9 item có `id`; ảnh `f02` | Pass |
| 3 | Lọc `?referrer_type=EMPLOYEE` | Danh sách lọc theo referrer, badge "Không còn hiệu lực" cho referrer inactive | 10 dòng, 1 badge inactive; URL giữ filter | Pass |
| 4 | Mở drawer lead `?drawer=lead&id=cbca1e3a…` rồi Esc | Drawer URL-driven, form động `CRM_LEAD` render, phần Người giới thiệu hiển thị tên + trạng thái; Esc đóng và trả URL | URL `…?referrer_type=EMPLOYEE&drawer=lead&id=…`; schema `CRM_LEAD` 200; "Đỗ Văn Sơn - Không còn hiệu lực"; Esc → URL bỏ `drawer`/`id` | Pass |
| 5 | Mở Customer 360 `/settings/apps/crm/customers/026e299b…/overview`, đổi tab Đơn hàng/Công nợ | Nested route, 1 `<h1>` `Hồ sơ khách hàng`, 4 KPI, 5 rổ tuổi nợ dịch đúng + 5 ID duy nhất, tab URL `/orders`, `/debt` | `h1=1`, `kpis=4`, 5 bucket ID `crm-customer-detail-ar-bucket-current/-days_1_30/-days_31_60/-days_61_90/-over_90`, 0 raw key; URL `/orders` và `/debt` đúng | Pass |
| 6 | Referral EC-13 qua API (14 check) | `EMPLOYEE`/`CUSTOMER`/`OTHER` hợp lệ 200; inactive/not-found/missing-name/invalid-type/none-shape 400 `CRM_REFERRER_INVALID`; self-ref 422; out-of-scope 403; không endpoint/công thức hoa hồng; fallback | 14/14 Pass; `referral.no-commission-endpoint` 404 `NOT_FOUND`; `referral.fallback.inactive-referrer` display `Đỗ Văn Sơn active=false` | Pass |

**Bằng chứng**

![Hình 1 — F-01 — Danh sách Lead admin 58 dòng, 1 h1, footer trong viewport, 0 raw key](evidence/qa-2026-12-23-r2/f01-leads-list-admin.png)

*Hình 1 — F-01 — `#crm-lead-list-root` admin: 58 bản ghi (additive), footer 929–987 trong viewport 1000; sidebar không raw key.*

![Hình 2 — F-01 — Context menu chuột phải trên dòng Lead (9 mục)](evidence/qa-2026-12-23-r2/f02-lead-context-menu.png)

*Hình 2 — F-01 — Context menu `#crm-lead-context-menu` 9 mục có `id`, không tràn viewport.*

![Hình 3 — F-01 — Lọc Lead theo referrer EMPLOYEE, badge Không còn hiệu lực](evidence/qa-2026-12-23-r2/f03-leads-referrer-filter.png)

*Hình 3 — F-01 — `?referrer_type=EMPLOYEE`: 10 dòng, badge "Không còn hiệu lực" cho referrer inactive.*

![Hình 4 — F-01 — Drawer Lead với Referral fallback Đỗ Văn Sơn (Không còn hiệu lực) và form động](evidence/qa-2026-12-23-r2/f04-lead-drawer-referrer-fallback.png)

*Hình 4 — F-01 — Drawer `?drawer=lead&id=…`: form động `CRM_LEAD` render (schema 200) và section Người giới thiệu fallback.*

![Hình 5 — F-01 — Customer 360 overview: 4 KPI, 5 rổ tuổi nợ dịch đúng, ID duy nhất](evidence/qa-2026-12-23-r2/f05-customer-360-overview.png)

*Hình 5 — F-01 — Customer 360 `/customers/026e299b…/overview`: 1 `<h1>` "Hồ sơ khách hàng", 4 KPI; 5 rổ công nợ nhãn tiếng Việt, 5 ID duy nhất.*

![Hình 6 — F-01 — Customer 360 tab Đơn hàng đồng bộ URL /orders](evidence/qa-2026-12-23-r2/f06-customer-360-orders-tab.png)

*Hình 6 — F-01 — Tab Đơn hàng của Customer 360: URL `/customers/026e299b…/orders`.*

### F-02 — Direct Sales Path (Q1) & Pipeline

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` / Tạo trực tiếp cơ hội cho khách hiện hữu, chuyển Kanban/Table có URL state |
| Tiền điều kiện | Pipeline `QA_SALES` (OPEN/NEGOTIATION/WON/LOST), 3 cơ hội `direct`/`neg`/`converted` |
| AC liên quan | AC-06, AC-19, AC-25, AC-31 |
| Kết quả | **Pass** (0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/settings/apps/crm/opportunities` | Bảng 3 cơ hội, 1 `<h1>` | `rows=3` | Pass |
| 2 | Bấm `#crm-opportunity-view-toggle-kanban` | Board `#crm-opportunity-board` hiển thị, URL `?view=kanban` | `board=true`, URL `…/opportunities?view=kanban` | Pass |
| 3 | Chuyển Table + lọc `?stage=59cf9c64…` | Bảng lọc theo stage, URL giữ `stage` + `view=table` | `rows=1`, URL `?stage=59cf9c64…&view=table` | Pass |
| 4 | Mở drawer `?drawer=opportunity&id=986aed7b…` | Drawer URL-driven hiển thị mã cơ hội + form động `CRM_OPPORTUNITY` | `code=OPP-00002`; schema `CRM_OPPORTUNITY` 200, form render; 0 console.error | Pass |

**Bằng chứng**

![Hình 7 — F-02 — Danh sách Cơ hội 3 bản ghi](evidence/qa-2026-12-23-r2/f07-opportunities-list.png)

*Hình 7 — F-02 — `/settings/apps/crm/opportunities` dạng bảng, 3 cơ hội.*

![Hình 8 — F-02 — Kanban Cơ hội với URL ?view=kanban](evidence/qa-2026-12-23-r2/f08-opportunity-kanban.png)

*Hình 8 — F-02 — Board Kanban `#crm-opportunity-board`, URL `?view=kanban`.*

![Hình 9 — F-02 — Lọc Cơ hội theo stage, URL ?stage=…&view=table](evidence/qa-2026-12-23-r2/f09-opportunity-stage-filter.png)

*Hình 9 — F-02 — Lọc stage NEGOTIATION: 1 dòng, URL 2 chiều.*

![Hình 10 — F-02 — Drawer Cơ hội OPP-00002](evidence/qa-2026-12-23-r2/f10-opportunity-drawer.png)

*Hình 10 — F-02 — Drawer `?drawer=opportunity&id=…`: mã `OPP-00002`, form động `CRM_OPPORTUNITY`.*

### F-03 — Price/Quotation → Sales Order (Q5)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` (maker) + `SALES_MANAGER`/`BRANCH_MANAGER`/`admin2` (approver) / Duyệt chiết khấu SoD, xác nhận SO giữ hàng thật, thiếu hàng chặn, backorder, cancel |
| Tiền điều kiện | Báo giá q2 PENDING_APPROVAL, q4 APPROVED, SoD quotation additive; SO1 DELIVERED, backorder `SO-00004`, cancel, thiếu hàng 422, merge SO DELIVERED; tồn kho thật `WH-QA-HN/HCM` |
| AC liên quan | AC-07, AC-08, AC-09, AC-10, AC-11, AC-21, AC-25 |
| Kết quả | **Pass** (ghi chú `BUG-815` Medium Open — Deferred; 0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/quotations` | Danh sách báo giá, 1 `<h1>` | `rows=15` (additive) | Pass |
| 2 | Drawer q2 `?drawer=quotation&id=622f1608…` + tab Phê duyệt | Dòng báo giá 1 dòng, panel "Chờ duyệt" + người phụ trách + nút Duyệt/Từ chối; banner immutable viền `border-accent/40`; form động `CRM_QUOTATION` | `lines=1`; panel "Trạng thái Chờ duyệt / Người phụ trách Nguyễn Văn An (EMP-S14-001) / Ý kiến duyệt Duyệt Từ chối"; banner `border-accent/40` computed `oklab(…/0.4)`; schema `CRM_QUOTATION` 200 | Pass |
| 3 | Mở `/orders` | Danh sách đơn, dòng backorder `SO-00004` hiển thị `CHỜ HÀNG` | `rows=12`; `backorderRow=SO-00004 … CHỜ HÀNG … 15.000.000 0 VND` | Pass |
| 4 | Drawer SO1 `?drawer=order&id=f8edac8a…` + tab Giữ hàng/Giao hàng | Tổng 2.000.000; 1 reservation, 1 delivery; form động `CRM_SALES_ORDER` | `grand=2.000.000`, `reservations=1`, `deliveries=1`, `reservationRows=1`, `deliveryRows=1`; schema `CRM_SALES_ORDER` 200 | Pass |
| 5 | API SoD + Q5 | Maker tự duyệt 403 `SOD_VIOLATION`; owner ≠ creator quotation/contract/merge 403 `SOD_VIOLATION`, reassign self 403; approver khác 200; thiếu hàng 422 kèm `alternatives`; backorder không giữ; cancel `CANCELLED`; vượt hạn mức 422 | `sod.*` 18/18: quotation owner 403 `QUOTATION_APPROVE`, contract owner 403 `CONTRACT_APPROVE`, merge owner 403 `ACCOUNT_MERGE`, reassign self 403 `ACCOUNT_REASSIGN`; `admin2` duyệt 200 `APPROVED`/`ACTIVE`; `ordersExtra.*` đúng | Pass |

**Bằng chứng**

![Hình 11 — F-03 — Danh sách Báo giá](evidence/qa-2026-12-23-r2/f11-quotations-list.png)

*Hình 11 — F-03 — `/settings/apps/crm/quotations`, 15 báo giá (additive).*

![Hình 12 — F-03 — Drawer Báo giá q2 chờ duyệt với panel phê duyệt](evidence/qa-2026-12-23-r2/f12-quotation-drawer-pending-approval.png)

*Hình 12 — F-03 — Drawer q2 `PENDING_APPROVAL`: tab Phê duyệt hiển thị panel duyệt và người phụ trách.*

![Hình 12b — F-03 — Drawer Báo giá: form động CRM_QUOTATION render (schema 200)](evidence/qa-2026-12-23-r2/f12b-quotation-drawer-form-schema.png)

*Hình 12b — F-03 — Drawer báo giá với form động `CRM_QUOTATION` (trường động từ form TENANT `qa-crm-quotation-tenant`).*

![Hình 13 — F-03 — Danh sách Đơn hàng gồm backorder SO-00004](evidence/qa-2026-12-23-r2/f13-orders-list.png)

*Hình 13 — F-03 — `/settings/apps/crm/orders`: 12 đơn, gồm `SO-00004` trạng thái chờ hàng.*

![Hình 14 — F-03 — Drawer đơn SO-00001 đã giao: tổng, giữ hàng, giao hàng](evidence/qa-2026-12-23-r2/f14-order-drawer-delivered.png)

*Hình 14 — F-03 — Drawer `SO-00001` DELIVERED: tổng 2.000.000, tab Giữ hàng 1 dòng, tab Giao hàng 1 dòng.*

### F-04 — Hợp đồng → AR → Aging

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` / Xem hợp đồng - milestones - đơn gắn kèm, công nợ và báo cáo tuổi nợ |
| Tiền điều kiện | HĐ `29aef3ca…` (2 milestone, gắn SO1), HĐ SoD additive, phiếu thu, receivable |
| AC liên quan | AC-12, AC-13 |
| Kết quả | **Pass** (0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/contracts` | Danh sách hợp đồng, 1 `<h1>` | `rows=6` (additive) | Pass |
| 2 | Drawer `?drawer=contract&id=29aef3ca…` + tab Milestones/Đơn hàng | 2 milestone, 1 đơn gắn kèm; form động `CRM_CONTRACT` | `milestoneRows=2`, `orderRows=1`; schema `CRM_CONTRACT` 200 | Pass |
| 3 | Mở `/receivables` | Aging 5 rổ đúng, outstanding | `rows=5`; aging `TRONG HẠN 2.500.000 {5} khách hàng`, 4 rổ còn lại 0, `outstanding=2.500.000` | Pass |

**Bằng chứng**

![Hình 15 — F-04 — Drawer Hợp đồng tab Milestones 2 đợt thanh toán](evidence/qa-2026-12-23-r2/f15-contract-drawer-milestones.png)

*Hình 15 — F-04 — Drawer hợp đồng `29aef3ca…`: tab Milestones 2 dòng, tab Đơn hàng 1 dòng, form động `CRM_CONTRACT`.*

![Hình 16 — F-04 — Màn Công nợ: báo cáo tuổi nợ 5 rổ, tổng dư nợ 2.500.000](evidence/qa-2026-12-23-r2/f16-receivables-aging.png)

*Hình 16 — F-04 — `/settings/apps/crm/receivables`: 5 dòng, aging 5 rổ, tổng outstanding 2.500.000.*

### F-05 — RMA khép kín

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` / Kiểm RMA 3 hình thức, thông tin trả hàng, trạng thái chờ duyệt |
| Tiền điều kiện | `RMA-00001` PENDING_APPROVAL (`CREDIT_NOTE`), `RMA-00002` (`REFUND`), `RMA-00003` |
| AC liên quan | AC-14, AC-26 |
| Kết quả | **Pass** (0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/returns` | 3 RMA, 1 `<h1>` | `rows=3` | Pass |
| 2 | Drawer `?drawer=rma&id=de91d509…` | Khách hàng, giá trị chấp nhận trả, phương thức "Ghi có", settlements; form động `CRM_RMA` | `info=Khách hàng Công ty Cổ phần Minh Phát (ACC-S14-001) / Giá trị chấp nhận trả 390.000 / Phiếu nhập kho — / Thời điểm nhận hàng —`; `method=Ghi có`; `settlements=0`; schema `CRM_RMA` 200 | Pass |
| 3 | Drawer `?drawer=rma&id=98a4ed95…` | Phương thức "Hoàn tiền" | `method=Hoàn tiền` | Pass |

**Bằng chứng**

![Hình 17 — F-05 — Danh sách RMA 3 bản ghi](evidence/qa-2026-12-23-r2/f17-rmas-list.png)

*Hình 17 — F-05 — `/settings/apps/crm/returns`: 3 RMA (`RMA-00001`…`RMA-00003`).*

![Hình 18 — F-05 — Drawer RMA-00001 chờ duyệt, phương thức Ghi có](evidence/qa-2026-12-23-r2/f18-rma-drawer-pending.png)

*Hình 18 — F-05 — Drawer `RMA-00001` PENDING_APPROVAL: thông tin trả hàng và phương thức `Ghi có`.*

### F-06 — Ticket SLA → CSAT

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` / Xem Ticket, SLA summary và bảng CSAT |
| Tiền điều kiện | `TKT-00001` (NEW), `TKT-00002` + ticket additive (7 ticket) |
| AC liên quan | AC-15, AC-27 |
| Kết quả | **Pass** (0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/tickets` | Danh sách ticket, 1 `<h1>` | `rows=7` (additive) | Pass |
| 2 | Drawer `?drawer=ticket&id=28596a07…` + tab SLA | Tóm tắt hạn phản hồi/xử lý, trạng thái SLA; form động `CRM_TICKET` | `sla=Hạn phản hồi đầu tiên 23/12/2026 01:06 / Hạn xử lý xong 23/12/2026 21:06 / Thời gian tạm dừng (phút) — / Trạng thái SLA Quá hạn`; schema `CRM_TICKET` 200 | Pass |
| 3 | Tab CSAT | Bảng CSAT hiển thị | `csatTable=1` | Pass |

**Bằng chứng**

![Hình 19 — F-06 — Danh sách Ticket](evidence/qa-2026-12-23-r2/f19-tickets-list.png)

*Hình 19 — F-06 — `/settings/apps/crm/tickets`: 7 ticket (additive).*

![Hình 20 — F-06 — Drawer Ticket tab SLA summary](evidence/qa-2026-12-23-r2/f20-ticket-drawer-sla.png)

*Hình 20 — F-06 — Drawer ticket `TKT-00001`: tab SLA hiển thị hạn phản hồi, hạn xử lý, trạng thái SLA.*

![Hình 20b — F-06 — Drawer Ticket tab CSAT](evidence/qa-2026-12-23-r2/f20b-ticket-drawer-csat.png)

*Hình 20b — F-06 — Tab CSAT của drawer ticket: bảng CSAT.*

### F-07 — Audit 4 tầng & Drawer

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` + `AUDITOR` / Xem kiểm toán - truy vết, xuất bằng chứng, kiểm auditor chỉ đọc |
| Tiền điều kiện | SO1 có field diff (delivery) và lineage; auditor có quyền export |
| AC liên quan | AC-21, AC-16 |
| Kết quả | **Pass** |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/orders?drawer=audit&entity=SALES_ORDER&id=f8edac8a…&auditTab=diff` | Drawer kiểm toán tab Thay đổi hiển thị bảng diff cũ/mới | Panel "KIỂM TOÁN & TRUY VẾT / Phê duyệt / Thay đổi / Truy vết / Đối tượng: Đơn hàng / Xuất dữ liệu"; dòng diff `delivery — {"amount":20…` | Pass |
| 2 | Bấm tab Truy vết (`lineage`) | URL giữ `auditTab=lineage`, bảng lineage | URL `…&auditTab=lineage` | Pass |
| 3 | API auditor: export + ghi | Export 200 `CRM_AUDIT_EXPORT_SUCCESS`; tạo Lead 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` | Đúng | Pass |

**Bằng chứng**

![Hình 21 — F-07 — Drawer kiểm toán tab Thay đổi (Before/After Diff)](evidence/qa-2026-12-23-r2/f21-audit-drawer-diff.png)

*Hình 21 — F-07 — Drawer `?drawer=audit…&auditTab=diff`: bảng diff trường `delivery`.*

![Hình 22 — F-07 — Drawer kiểm toán tab Truy vết (lineage) đồng bộ URL](evidence/qa-2026-12-23-r2/f22-audit-drawer-lineage.png)

*Hình 22 — F-07 — Tab Truy vết: URL `…&auditTab=lineage`, bảng lineage.*

### F-08 — Tenant config & 9 vai trò

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN`, `CRM_ADMIN`, `SALES_REP`, `CS_STAFF`, `AUDITOR`, `AR_ACCOUNTANT` / Kiểm cấu hình tenant (US-24) và phân quyền/data scope từng vai trò |
| Tiền điều kiện | 11 user QA đăng nhập được; settings version 37; lead additive 58; 5 receivable |
| AC liên quan | AC-01, AC-21, AC-28, AC-30 |
| Kết quả | **Pass** (`BUG-810`, `BUG-813` không hồi quy; mỗi role 0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Admin mở `/settings/apps/crm/settings` | Form cấu hình, version hiện hành, 6 nút | `version=37`, `buttons=6` | Pass |
| 2 | `SALES_REP` mở `/leads` | Thấy lead do chính mình tạo/được giao (data scope `OWN`) | `rows=37`, "Tổng: 37 bản ghi", console 0; API `scope.own.salesrep-created-lead-visible` list 34 chỉ owner salesrep, GET own 200; foreign GET 404 | Pass |
| 3 | `CS_STAFF` mở `/tickets` | Thấy ticket được giao (OWN) | `rows=2`, console 0; API total 2, GET own 200, foreign ticket 404 | Pass |
| 4 | `AUDITOR` mở `/leads` | Đọc danh sách, không nút tạo | `rows=58`, `createBtn=0`, console 0 | Pass |
| 5 | `CRM_ADMIN` mở `/settings/apps/crm/settings`; `AR_ACCOUNTANT` mở `/receivables` | Thấy màn cấu hình / công nợ | `settingsRoot=1`; `rows=5`; console 0 | Pass |
| 6 | API US-24 | `discount_pct=150`/`sla_hours=0` → 422 `CRM_SETTINGS_INVALID`; salesrep → 403; crmadmin cập nhật `lead_sla_hours=48`, `discount_pct=20` persisted; audit ghi; restore VND | `settings.*` 9/9 Pass (`settings.audit.recorded` total=472) | Pass |

**Bằng chứng**

![Hình 23 — F-08 — Cấu hình CRM admin version 37](evidence/qa-2026-12-23-r2/f23-settings-admin.png)

*Hình 23 — F-08 — `/settings/apps/crm/settings` admin: version 37, 6 hành động.*

![Hình 24 — F-08 — Sales Rep thấy 37 lead của mình (BUG-810 không hồi quy)](evidence/qa-2026-12-23-r2/f24-role-salesrep-leads-own.png)

*Hình 24 — F-08 — `SALES_REP` mở `/leads`: 37 bản ghi (lead do salesrep tạo/được giao).*

![Hình 24b — F-08 — CS Staff thấy ticket được giao](evidence/qa-2026-12-23-r2/f24b-role-cs-tickets-own.png)

*Hình 24b — F-08 — `CS_STAFF` mở `/tickets`: 2 ticket được giao, 0 console.error.*

![Hình 25 — F-08 — Auditor chỉ đọc, không nút tạo](evidence/qa-2026-12-23-r2/f25-role-auditor-readonly.png)

*Hình 25 — F-08 — `AUDITOR` xem được danh sách lead (58), không có nút tạo.*

![Hình 26 — F-08 — CRM Admin mở màn cấu hình](evidence/qa-2026-12-23-r2/f26-role-crmadmin-settings.png)

*Hình 26 — F-08 — `CRM_ADMIN` mở `/settings/apps/crm/settings`.*

![Hình 27 — F-08 — AR Accountant mở Công nợ](evidence/qa-2026-12-23-r2/f27-role-ar-receivables.png)

*Hình 27 — F-08 — `AR_ACCOUNTANT` mở `/receivables`: 5 dòng công nợ.*

### F-09 — Form động & Document/Email

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` + `TELESALES`/`AUDITOR` (negative) / Kiểm form 3 tầng, render PDF tiếng Việt, watermark, signed URL, gửi email qua drawer + Activity Timeline, template UUID |
| Tiền điều kiện | Template `QA_BAO_GIA`/`QA_DON_HANG`/`QA_HOP_DONG`/`QA_PHIEU_RMA` approved; 8 form `CRM_*` đã publish (§0.3); tài liệu q3/SO1/HĐ/RMA; mail mock; q3 còn link lịch sử `template_code` UUID cũ `6ada41f1…` |
| AC liên quan | AC-22, AC-23, AC-19 |
| Kết quả | **Pass** (schema/form động/PDF/signed/410/email timeline/`templateId`/mã mẫu đều đạt; `BUG-824`, `BUG-825` Verified; 0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | API form schema 8 entity `CRM_*` + short name + unpublished | `CRM_*` 200; short `LEAD` 400 `CRM_INVALID_ENUM`; `CRM_CSAT` 404 `CRM_FORM_NOT_FOUND` | 8/8 schema 200 (`CRM_FORM_SCHEMA_SUCCESS`, scope TENANT/BRANCH); short name 400; `CRM_CSAT` 404; snapshot 200 | Pass |
| 2 | Mở 7 drawer Lead/Cơ hội/Báo giá/Đơn/HĐ/RMA/Ticket | UI gọi schema `CRM_*` 200, form động render, 0 `console.error` | 7/7 drawer có `crm-*-drawer-form-field-*`, schema `CRM_*` 200; `F10.form-schema.all-200-CRM`; `F10.console.zero` 0 | Pass |
| 3 | Mở `?drawer=doc-output&entity=QUOTATION&id=e18034b2…&templateId=6ada41f1…` | Drawer xem trước chứng từ, watermark bản nháp; nhãn template không lộ raw UUID | `formVisible=true`; preview "XEM TRƯỚC CHỨNG TỪ CÓ DẤU BẢN NHÁP (CHỜ DUYỆT). Mã chứng từ QA_BAO_GIA-E18034B2"; select nhãn "Không hiển thị mã hệ thống" | Pass |
| 4 | Lịch sử email trong drawer `doc-output` | `GET /crm/emails?…&size=20` 200, lịch sử email + document render, 0 `console.error` | `/crm/emails?size=20` 200 `CRM_EMAIL_LIST_SUCCESS`; `historyRendered=true`, `emailRows=22`; `size=10` vẫn 400 (contract allowlist) | Pass |
| 5 | API render/download 4 loại + signed URL + lỗi + hết hạn | 4/4 render 200; glyph dấu 11/11; DejaVuSans Type0; signed 200 `%PDF`; 401/403/404; 410 expired | 4/4 render/download 200 `%PDF` 21–22 KB, watermark `DRAFT_PENDING_APPROVAL` cho q/HĐ/RMA, `NONE` cho SO; glyph 11/11, 0 U+FFFD, font `DejaVuSans` Type0; signed: no-auth 401, tampered sig/exp 401 `DOCTPL_SIGNED_URL_INVALID`, unknown token 401, invalid bearer 401, telesales 403, random doc 404, auditor render 403; **410 expired** sau TTL 300s+20s → `DOCTPL_SIGNED_URL_EXPIRED` | Pass |
| 6 | Gửi **email mới** qua drawer `doc-output` (chọn `QA_BAO_GIA`) → kiểm outbox/processed/Activity Timeline + replay | 200 `CRM_DOCUMENT_EMAIL_SUCCESS` `SENT`; outbox `doctpl.email.sent` `source_module='document-template'` `DELIVERED`; `crm_processed_events` ghi `doctpl.email.sent`; `crm_email_logs` `SENT`; activity `EMAIL`/`EMAIL_SENT` xuất hiện API + Customer 360 Activity Timeline; replay/idempotent không trùng; `doctpl.output.issued` render mới ghi document link + processed event | Email 200 `SENT`; outbox `document-template` `DELIVERED` (event `98cbfd1a…`), processed 1 dòng, activity 1 dòng `EMAIL`/`EMAIL_SENT`; API `total=13` có EMAIL; Customer 360 account timeline `emailCount=13` + UI 15 dòng có EMAIL; replay outbox re-queue → activity/log/processed không tăng (`11/18/1` trước = sau); duplicate idempotency key → cùng `email_log_id`, chỉ 1 log mới; render mới → outbox `doctpl.output.issued` `document-template` `DELIVERED`, processed 1 dòng, document link `template_code=QA_BAO_GIA` (không UUID) — **BUG-824 Verified** | Pass |
| 7 | Drawer `doc-output` với lịch sử còn link UUID cũ: mở không `templateId`, gửi mặc định; `?templateId=<uuid>` render + gửi; chọn mã `QA_BAO_GIA` | Không tự chọn UUID, dropdown không hiện raw UUID; mặc định `template_code:null`+`template_id:null` → 200; `?templateId=<uuid>` gửi `template_code:null`+`template_id:<uuid>` → 200; chọn mã `QA_BAO_GIA` → 200; 0 `console.error` | Auto-select `QA_BAO_GIA` (mã hợp lệ), option chỉ `Mẫu mặc định`/`QA_BAO_GIA`, 0 nhãn UUID; mặc định gửi 200 payload `{template_code:null,template_id:null}`; `?templateId=<uuid>` nhãn "Không hiển thị mã hệ thống", render 200 + email 200 payload `{template_code:null,template_id:"6ada41f1…"}`; mã `QA_BAO_GIA` 200 payload `{template_code:"QA_BAO_GIA",template_id:null}`; 0 `console.error` — **BUG-825 Verified** | Pass |

**Bằng chứng**

![Hình 28 — F-09 — Drawer doc-output xem trước báo giá có dấu bản nháp](evidence/qa-2026-12-23-r2/f28-doc-output-drawer-preview.png)

*Hình 28 — F-09 — Drawer `?drawer=doc-output…`: preview báo giá `QA_BAO_GIA-E18034B2` với dấu "BẢN NHÁP (CHỜ DUYỆT)".*

![Hình 29 — F-09 — PDF Báo giá trang 1 tiếng Việt có dấu](evidence/qa-2026-12-23-r2/pdf-quotation-page1.png)

*Hình 29 — F-09 — PDF Báo giá (`QA_BAO_GIA-E18034B2`) trang 1: tiếng Việt có dấu, font DejaVuSans Type0.*

![Hình 30 — F-09 — PDF Đơn hàng trang 1 tiếng Việt có dấu](evidence/qa-2026-12-23-r2/pdf-sales-order-page1.png)

*Hình 30 — F-09 — PDF Đơn hàng (`QA_DON_HANG-F8EDAC8A`) trang 1.*

![Hình 31 — F-09 — PDF Hợp đồng trang 1 tiếng Việt có dấu](evidence/qa-2026-12-23-r2/pdf-contract-page1.png)

*Hình 31 — F-09 — PDF Hợp đồng (`QA_HOP_DONG-29AEF3CA`) trang 1.*

![Hình 32 — F-09 — PDF Phiếu RMA trang 1 tiếng Việt có dấu](evidence/qa-2026-12-23-r2/pdf-rma-page1.png)

*Hình 32 — F-09 — PDF Phiếu RMA (`QA_PHIEU_RMA-98A4ED95`) trang 1.*

![Hình 33 — F-09 — Gửi email qua drawer doc-output thành công (SENT)](evidence/qa-2026-12-23-r2/f33-doc-output-email-sent.png)

*Hình 33 — F-09 — Drawer `doc-output` (`?templateId=<uuid>`): gửi email 200 `CRM_DOCUMENT_EMAIL_SUCCESS`, section kết quả `SENT`.*

![Hình 34 — F-09 — Customer 360 Activity Timeline có activity EMAIL sau khi gửi email](evidence/qa-2026-12-23-r2/f34-customer360-activity-email.png)

*Hình 34 — F-09 — Customer 360 tab Hoạt động của account báo giá: dòng `EMAIL`/`EMAIL_SENT` xuất hiện sau khi outbox `doctpl.email.sent` được xử lý (`BUG-824` Verified).*

![Hình 35 — F-09 — Drawer doc-output mở không templateId: không tự chọn UUID, gửi mặc định 200](evidence/qa-2026-12-23-r2/f35-doc-output-default-template-ok.png)

*Hình 35 — F-09 — Drawer mở không `templateId`: chọn `Mẫu mặc định` (không mẫu) → gửi email 200 `SENT`, không hiển thị raw UUID (`BUG-825` Verified).*

![Hình 36 — F-09 — Gửi email mới qua drawer: kết quả SENT](evidence/qa-2026-12-23-r2/bug824-r2-doc-output-email-sent.png)

*Hình 36 — F-09 — Probe `BUG-824`: gửi email mới qua drawer `doc-output` (chọn `QA_BAO_GIA`) → 200 `SENT`.*

![Hình 37 — F-09 — Customer 360 Activity Timeline hiển thị activity EMAIL (probe BUG-824)](evidence/qa-2026-12-23-r2/bug824-r2-customer360-activities-email.png)

*Hình 37 — F-09 — Probe `BUG-824`: Customer 360 account timeline hiển thị 13 dòng `EMAIL`/`EMAIL_SENT` bên cạnh `DIRECT_SALES`.*

![Hình 38 — F-09 — Drawer doc-output mở từ lịch sử UUID: dropdown không hiển thị raw UUID](evidence/qa-2026-12-23-r2/bug825-r2-doc-output-default-no-uuid.png)

*Hình 38 — F-09 — Probe `BUG-825`: drawer mở không `templateId` sau khi có link UUID cũ — dropdown chỉ `Mẫu mặc định`/`QA_BAO_GIA`, không raw UUID.*

![Hình 39 — F-09 — Drawer doc-output gửi mặc định (không mẫu) thành công](evidence/qa-2026-12-23-r2/bug825-r2-doc-output-default-send-ok.png)

*Hình 39 — F-09 — Probe `BUG-825`: gửi email với `template_code:null` + `template_id:null` → 200 `SENT`.*

![Hình 40 — F-09 — Drawer doc-output với ?templateId=<uuid>: nhãn ẩn, gửi template_id thành công](evidence/qa-2026-12-23-r2/bug825-r2-templateid-uuid-send-ok.png)

*Hình 40 — F-09 — Probe `BUG-825`: `?templateId=<uuid>` hiển thị nhãn "Không hiển thị mã hệ thống", render/email gửi `template_code:null` + `template_id:<uuid>` → 200.*

### F-10 — Báo cáo & Data View chuẩn

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` / Kiểm Reports, Data View mặc định 100/20-50-100-200, sticky header/footer, ẩn/hiện cột, sort/size URL, context menu filter |
| Tiền điều kiện | Lead additive; bảng `@shared` |
| AC liên quan | AC-16, AC-18, AC-31, AC-32 |
| Kết quả | **Pass** (0 `console.error`, 0 raw key) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mở `/reports` | Màn báo cáo hiển thị, 6 metric node | `rootVisible=true`, `metricNodes=6` | Pass |
| 2 | Kiểm mặc định bảng Leads | `size=100`, options `20/50/100/200` | `default=100`, `options=20,50,100,200` | Pass |
| 3 | Cuộn bảng, kiểm sticky header + footer | Header cố định, footer hiển thị đủ sau cuộn | `sticky=true` (thead top 393 trước/sau), footer 929–987 trong viewport 1000 | Pass |
| 4 | Đổi size=50, sort `lead_code asc` | URL đồng bộ `size=50`, `sort=lead_code&direction=asc` | URL `…?referrer_type=EMPLOYEE&size=50&sort=lead_code&direction=asc` | Pass |
| 5 | Ẩn cột phone, rồi Khôi phục mặc định | URL `columns=…` không có `phone`; reset trả lại `phone` | `phoneColumn=0` + URL columns; reset `phoneColumn=1` | Pass |
| 6 | Context menu → Lọc nhanh theo trạng thái | URL thêm `status=CONVERTED` | URL `…&status=CONVERTED`; 0 console.error, 0 CRM API 4xx/5xx | Pass |

**Bằng chứng**

![Hình 41 — F-10 — Màn Báo cáo 6 metric](evidence/qa-2026-12-23-r2/f29-reports-screen.png)

*Hình 41 — F-10 — `/settings/apps/crm/reports`: 6 metric node.*

![Hình 42 — F-10 — Ẩn cột phone trên bảng Leads, URL columns đồng bộ](evidence/qa-2026-12-23-r2/f30-leads-dataview-hidden-column.png)

*Hình 42 — F-10 — Bảng Leads sau khi ẩn cột phone: URL `columns=…` không chứa `phone`.*

![Hình 43 — F-10 — Lọc nhanh từ context menu áp status=CONVERTED](evidence/qa-2026-12-23-r2/f31-leads-context-filter-applied.png)

*Hình 43 — F-10 — Sau Lọc nhanh từ context menu: URL thêm `status=CONVERTED`, bảng lọc theo trạng thái.*

### 4.11. Viewport matrix (Dual-Mode)

Chạy `browser-viewports.mjs`: mỗi viewport mở `home`, `leads`, `orders`, `customers/…/overview`, `settings`, `reports`, drawer đơn (`?drawer=order&id=SO1`) và mobile thêm nav/filter/touch; viewport thấp (`height ≤ 720`) thêm trạng thái mở/đóng filters (`#crm-*-filters-toggle`). Kết quả tổng: **169/169 check Pass**, 0 Fail, 0 `console.error` tại mọi viewport. `BUG-823`/`BUG-822` Verified: `390×844` `?filters=1` scroller **206px** (scrollH 2638), cuộn tới dòng cuối `lastRowVisible=true`, footer **725–835 ≤ 844**; `840×700` toggle hiển thị, toolbar thu gọn (`toolbarH=0`), scroller **467px** mặc định / **406px** filters-open, footer **645–687**.

| Viewport | overflow | 1 `<h1>`/màn | Footer bảng | Vùng cuộn bảng | Sticky | Control | Drawer (field cuối + footer) | Touch ≥40px | Console.error | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `1440×1000` | 0 mọi màn | 1 | visible (929–987 ≤ 1000) | 536px | true | 32,32,32,40 | field cuối tới được, footer 946–978 ≤ 1000 | — | 0 | Pass |
| `1366×768` | 0 | 1 | visible (697–755 ≤ 768) | 304px | true | 32,32,32,40 | tới được, footer 714–746 ≤ 768 | — | 0 | Pass |
| `840×700` | 0 | 1 | visible (645–687 ≤ 700) | **467px** mặc định; filters-open 406px (toolbar 61px, toggle hiển thị) | true | 32 | tới được, footer 646–678 ≤ 700 | — | 0 | **Pass** (`BUG-822` Verified) |
| `840×560` | 0 | 1 | visible (505–547 ≤ 560) | 327px; filters-open 266px | true | 32 | tới được, footer 506–538 ≤ 560 | — | 0 | Pass |
| `911×433` | 0 | 1 | visible (378–420 ≤ 433) | 200px; filters-open 139px | true | 32 | tới được, footer 379–411 ≤ 433 | — | 0 | Pass |
| `390×844` | 0 | 1 | mặc định visible (725–835 ≤ 844, cao 110); **filters-open visible (725–835 ≤ 844)** | mặc định 375px; **filters-open 206px** (toolbar 169px tự cuộn, scroll tới dòng cuối OK) | true | min 40 | tới được, footer 786–826 ≤ 844 | 172 control, 0 bad | 0 | **Pass** (`BUG-823` Verified) |

- `840×700`: height 700 ≤ 720 → `shortViewport=true`; toggle `#crm-lead-filters-toggle` hiển thị, toolbar thu gọn mặc định (`toolbarH=0`, scroller 467px), mở filters toolbar 61px (scroller 406px), footer 645–687, `docScrollH=700=innerH` (chỉ content cuộn), `overflowPx=0`; không hồi quy `911×433`/`840×560`/`1366×768`/`1440×1000`/`390×844` mặc định.
- `390×844` filters-open: toolbar 169px (tự cuộn, `max-height: min(11rem, 20dvh)`), scroller 206px (scrollH 2638), cuộn tới cuối `scrollTop=2432` + `lastRowVisible=true`, footer 725–835 trong viewport cả trước/sau cuộn, toggle 40px, touch 172/0 bad, overflow 0; đóng filters → URL bỏ `filters=1`, footer 725–835, scroller 375px.

![Hình 44 — 4.11 — 1440×1000 Home](evidence/qa-2026-12-23-r2/vp-1440x1000-home.png)

*Hình 44 — 4.11 — `1440×1000` — Home CRM.*

![Hình 45 — 4.11 — 1440×1000 Leads](evidence/qa-2026-12-23-r2/vp-1440x1000-leads.png)

*Hình 45 — 4.11 — `1440×1000` — Leads: footer 929–987 hiển thị đủ, vùng cuộn 536px, sticky header.*

![Hình 46 — 4.11 — 1440×1000 Drawer đơn](evidence/qa-2026-12-23-r2/vp-1440x1000-order-drawer.png)

*Hình 46 — 4.11 — `1440×1000` — Drawer đơn: field cuối tới được, footer drawer 946–978 không che.*

![Hình 47 — 4.11 — 1366×768 Home](evidence/qa-2026-12-23-r2/vp-1366x768-home.png)

*Hình 47 — 4.11 — `1366×768` — Home CRM.*

![Hình 48 — 4.11 — 1366×768 Leads](evidence/qa-2026-12-23-r2/vp-1366x768-leads.png)

*Hình 48 — 4.11 — `1366×768` — Leads, footer 697–755 trong viewport, vùng cuộn 304px.*

![Hình 49 — 4.11 — 1366×768 Drawer đơn](evidence/qa-2026-12-23-r2/vp-1366x768-order-drawer.png)

*Hình 49 — 4.11 — `1366×768` — Drawer đơn.*

![Hình 50 — 4.11 — 840×700 Home](evidence/qa-2026-12-23-r2/vp-840x700-home.png)

*Hình 50 — 4.11 — `840×700` — Home CRM.*

![Hình 51 — 4.11 — 840×700 Leads: toggle hiển thị, toolbar thu gọn, vùng cuộn 467px (BUG-822 Verified)](evidence/qa-2026-12-23-r2/vp-840x700-leads.png)

*Hình 51 — 4.11 — `840×700` — Leads mặc định: toggle hiển thị, toolbar thu gọn, vùng cuộn 467px, footer 645–687 — `BUG-822` Verified.*

![Hình 52 — 4.11 — 840×700 Leads mở filters: toolbar 61px, vùng cuộn 406px, footer trong viewport](evidence/qa-2026-12-23-r2/vp-840x700-leads-filters-open.png)

*Hình 52 — 4.11 — `840×700` — Leads filters-open: toolbar 61px, vùng cuộn 406px, footer 645–687.*

![Hình 53 — 4.11 — 840×700 Orders mở filters](evidence/qa-2026-12-23-r2/vp-840x700-orders-filters-open.png)

*Hình 53 — 4.11 — `840×700` — Orders filters-open: vùng cuộn 406px, footer trong viewport.*

![Hình 54 — 4.11 — 840×700 Drawer đơn](evidence/qa-2026-12-23-r2/vp-840x700-order-drawer.png)

*Hình 54 — 4.11 — `840×700` — Drawer đơn: field cuối tới được, footer 646–678.*

![Hình 55 — 4.11 — Probe 840×700: toolbar 0, scroller 467px, toggle hiển thị](evidence/qa-2026-12-23-r2/probe-840x700-leads.png)

*Hình 55 — 4.11 — Probe `840×700` Leads: toolbar 0px (thu gọn), scroller 467px, footer 645–687, toggle hiển thị — `BUG-822` Verified.*

![Hình 56 — 4.11 — 840×560 Home](evidence/qa-2026-12-23-r2/vp-840x560-home.png)

*Hình 56 — 4.11 — `840×560` — Home CRM.*

![Hình 57 — 4.11 — 840×560 Leads: footer trong viewport, vùng cuộn 327px](evidence/qa-2026-12-23-r2/vp-840x560-leads.png)

*Hình 57 — 4.11 — `840×560` — Leads: footer 505–547 trong viewport 560, vùng cuộn 327px.*

![Hình 58 — 4.11 — 840×560 Drawer đơn](evidence/qa-2026-12-23-r2/vp-840x560-order-drawer.png)

*Hình 58 — 4.11 — `840×560` — Drawer đơn: field cuối và footer drawer 506–538 vẫn tới được.*

![Hình 59 — 4.11 — 840×560 Leads mở filters: vùng cuộn 266px, footer trong viewport](evidence/qa-2026-12-23-r2/vp-840x560-leads-filters-open.png)

*Hình 59 — 4.11 — `840×560` — Leads filters-open: toolbar 61px, vùng cuộn 266px, footer 505–547 trong viewport.*

![Hình 60 — 4.11 — 840×560 Orders mở filters](evidence/qa-2026-12-23-r2/vp-840x560-orders-filters-open.png)

*Hình 60 — 4.11 — `840×560` — Orders filters-open: vùng cuộn 266px, footer trong viewport.*

![Hình 61 — 4.11 — 911×433 Home](evidence/qa-2026-12-23-r2/vp-911x433-home.png)

*Hình 61 — 4.11 — `911×433` — Home CRM.*

![Hình 62 — 4.11 — 911×433 Leads: footer 378–420 trong viewport, vùng cuộn 200px](evidence/qa-2026-12-23-r2/vp-911x433-leads.png)

*Hình 62 — 4.11 — `911×433` — Leads: footer 378–420 trong viewport 433, vùng cuộn 200px.*

![Hình 63 — 4.11 — 911×433 Drawer đơn](evidence/qa-2026-12-23-r2/vp-911x433-order-drawer.png)

*Hình 63 — 4.11 — `911×433` — Drawer đơn: footer 379–411.*

![Hình 64 — 4.11 — 911×433 Leads mở filters: vùng cuộn 139px, footer vẫn trong viewport](evidence/qa-2026-12-23-r2/vp-911x433-leads-filters-open.png)

*Hình 64 — 4.11 — `911×433` — Leads filters-open: toolbar 61px, vùng cuộn 139px, footer 378–420.*

![Hình 65 — 4.11 — 911×433 Orders mở filters](evidence/qa-2026-12-23-r2/vp-911x433-orders-filters-open.png)

*Hình 65 — 4.11 — `911×433` — Orders filters-open.*

![Hình 66 — 4.11 — 390×844 Home](evidence/qa-2026-12-23-r2/vp-390x844-home.png)

*Hình 66 — 4.11 — `390×844` — Home CRM mobile.*

![Hình 67 — 4.11 — 390×844 Leads mặc định: footer 725–835 hiển thị đủ, vùng cuộn 375px](evidence/qa-2026-12-23-r2/vp-390x844-leads.png)

*Hình 67 — 4.11 — `390×844` — Leads mặc định (filters thu gọn): footer 110px hiển thị đủ, vùng cuộn 375px, overflow 0.*

![Hình 68 — 4.11 — 390×844 kiểm touch target](evidence/qa-2026-12-23-r2/vp-390x844-leads-touch.png)

*Hình 68 — 4.11 — `390×844` — Kiểm touch target: 172 control, 0 control < 40px.*

![Hình 69 — 4.11 — 390×844 menu mobile off-canvas (nhóm đã thu gọn)](evidence/qa-2026-12-23-r2/vp-390x844-mobile-nav-open.png)

*Hình 69 — 4.11 — `390×844` — Menu mobile mở dạng off-canvas (panel 320×735), không đẩy nội dung; bấm toggle nhóm thu gọn hoạt động.*

![Hình 70 — 4.11 — 390×844 Drawer đơn](evidence/qa-2026-12-23-r2/vp-390x844-order-drawer.png)

*Hình 70 — 4.11 — `390×844` — Drawer đơn: field cuối tới được, footer drawer 786–826 ≤ 844.*

![Hình 71 — 4.11 — 390×844 mở filters (?filters=1): toolbar 169px, scroller 206px, footer 725–835 (BUG-823 Verified)](evidence/qa-2026-12-23-r2/vp-390x844-filters-open.png)

*Hình 71 — 4.11 — `390×844` — Filters mở: toolbar 169px tự cuộn, scroller 206px, footer 725–835 hiển thị đủ, overflow 0 — `BUG-823` Verified.*

![Hình 72 — 4.11 — Probe 390×844 filters-open: scroller 206px, cuộn tới dòng cuối được](evidence/qa-2026-12-23-r2/probe-390x844-filters-open.png)

*Hình 72 — 4.11 — Probe `390×844` `?filters=1`: toolbar 169px, scroller 206px (scrollH 2638), footer 725–835, cuộn tới dòng cuối OK, đóng filters scroller 375px.*

### 4.12. Route alias, URL state, Context Continuity và static cache (browser)

Chạy `browser-routes.mjs` (**38/38 Pass**) và `static-check-v2.mjs` (**58/58 Pass**):

| Nhóm | Kết quả thực tế | Kết luận |
| :--- | :--- | :--- |
| Alias `/apps/crm`, `/apps/crm/`, `/settings/apps/crm`, `/settings/apps/crm/` | Về `/settings/apps/crm/home`, `push=0`, `replace=2`, **`overview=1`**, `h1=1`, không loop | Pass |
| Alias `/apps/crm/home` | Về `/settings/apps/crm/home`, `push=0`, `replace=1`, `overview=1` | Pass |
| `/apps/crm/settings` (alias) + `/settings/apps/crm/settings` (đích) | Về `/settings/apps/crm/settings`, `replace=1`, `overview=0` | Pass |
| Query/child route | `/apps/crm/leads?status=NEW&size=20` giữ query; Customer 360 mặc định `/overview`, con `/orders`; `/apps/crm/lead` → `/leads`; `/apps/crm/unknown-screen` → `/home` | Pass |
| F5 / Back / Forward | F5 drawer còn nguyên; F5 tab `/orders` còn; Back đóng drawer, Forward mở lại; `historyDelta=1` | Pass |
| Console route | 0 error | Pass |
| Context key/envelope | `openerp.ctx.v1.crm.<tenantId>.<userId>` 212 byte ≤ 2048, schema `crm.context.v1`, `v:1`, không PII/`q`; URL-first; propagate sang Orders; 3 bản ghi liên tiếp `reselects=0`, giảm 100%; isolation admin có key / salesmgr `null`, URL/selector sạch | Pass |
| Forget | URL bỏ context + `q`, `context=null`, `filters=null`; mở `/orders` kế tiếp URL sạch, không tái áp `?branch=` | Pass |
| Context không hợp lệ | `branch=00000000-0000-4000-8000-000000000999` bị bỏ qua im lặng, rows=58, URL sạch, `badReqs=[]`, memory `null`, 0 console.error; pipeline sai tương tự (rows=3) | Pass |
| Fresh/Warm/Persistent/Old-cache | Fresh meta `c7c511cb9cb9192e`, link `/modules/crm/styles.css?v=c7c511cb9cb9192e`, DCL 57ms/load 122ms; warm reload DCL 50ms/load 51ms (asset 304); persistent reopen home DCL 114ms/load 116ms, 0 console.error; old-token `?v=0000000000000000` 200 md5 hiện hành len 126867; old ETag index 200 md5 hiện hành; revalidate 304 | Pass |

![Hình 73 — 4.12 — Fresh cache Home CRM, meta build-token c7c511cb9cb9192e](evidence/qa-2026-12-23-r2/cache-fresh-home.png)

*Hình 73 — 4.12 — Home CRM tải fresh: meta `openerp-build-token=c7c511cb9cb9192e`, link styles `?v=c7c511cb9cb9192e`.*

![Hình 74 — 4.12 — Warm reload: Customer 360 tab Hoạt động sau reload](evidence/qa-2026-12-23-r2/cache-warm-activities.png)

*Hình 74 — 4.12 — Warm reload (DCL 50ms) rồi điều hướng Customer 360 tab Hoạt động — tải bình thường, 0 console.error.*

![Hình 75 — 4.12 — Persistent profile mở lại: Customer 360 tab Liên hệ](evidence/qa-2026-12-23-r2/cache-persistent-contacts.png)

*Hình 75 — 4.12 — Persistent profile mở lại (DCL 114ms): home render rồi Customer 360 tab Liên hệ — 0 console.error.*

### 4.13. Regression 10 module cũ + core settings (smoke UI)

Chạy `smoke-old-modules.mjs` (sau rebuild, 1366×768): 13 màn (`/settings/apps/<key>` cho 10 module + `/settings/modules`, `/platform/modules`, `/settings`): **overflow 0 mọi màn**, **0 màn nhiều hơn 1 `<h1>`**, 0 request legacy `/api/v1/plugins/*`/`plugin_token`, 10/10 module load đúng bundle `/modules/<key>/main.js`. Ghi chú: `/settings/apps/employee` với admin (chưa gắn hồ sơ nhân viên trong tenant QA) trả `GET /api/v1/employee/me` 404 (1 console) — đăng nhập `salesrep` (có hồ sơ `EMP-S14-001`) màn tải bình thường → **không phải hồi quy sản phẩm**. Backend regression: `DocumentTemplateContractsIntegrationTest` 9/9, `FormDefinitionQueryContractsIntegrationTest` 5/5, `WorkflowCrmContractsIntegrationTest` 8/8, `CrmNotificationEventHandlerIntegrationTest` 5/5, `InventoryInProcessApiIntegrationTest` 5/5, `ModuleFoundationIntegrationTest` 4/4, `UnifiedSchemaRlsTest` 11/11 Pass. **Chưa chạy** browser regression sâu các màn 10 module cũ (chỉ smoke 13 màn) — ghi §8.

![Hình 76 — 4.13 — Core /settings/modules sau rebuild](evidence/qa-2026-12-23-r2/reg-1366-core-settings-modules.png)

*Hình 76 — 4.13 — `/settings/modules` (1366×768): tải bình thường, 0 overflow, 0 console.error.*

![Hình 77 — 4.13 — Module inventory host sau rebuild](evidence/qa-2026-12-23-r2/reg-1366-module-inventory.png)

*Hình 77 — 4.13 — `/settings/apps/inventory`: 1 `<h1>`, 0 overflow, 0 console.error.*

![Hình 78 — 4.13 — Module catalog host sau rebuild](evidence/qa-2026-12-23-r2/reg-1366-module-catalog.png)

*Hình 78 — 4.13 — `/settings/apps/catalog`: 1 `<h1>`, 0 overflow, 0 console.error.*

### 4.14. Module toggle off/on (UI + API)

`module-toggle-ui.mjs` **8/8 Pass** + `api-retest.mjs` `module.*` 9/9: CRM ACTIVE v1.0.0; PUT `/tenant/modules/crm` `INACTIVE` → 200 `MODULE_DISABLED_SUCCESS`; API `/crm/leads` và `/crm/overview` → 403 `MODULE_DISABLED_FOR_TENANT`; manifest ẩn CRM, menu CRM ẩn (`crmLinks:0`), UI route CRM hiển thị thông báo "Phân hệ này đang tắt..." và không gọi API CRM; bật lại `ACTIVE` → 200 `MODULE_ENABLED_SUCCESS`, dữ liệu còn (API total 58; UI rows 58, `crmLinks:11`), manifest trở lại, 0 console.error.

![Hình 79 — 4.14 — CRM tắt: menu ẩn, route hiển thị thông báo phân hệ đang tắt](evidence/qa-2026-12-23-r2/module-toggle-off-403.png)

*Hình 79 — 4.14 — Module CRM INACTIVE: menu/manifest ẩn, route `/settings/apps/crm/leads` báo "Phân hệ này đang tắt...", API CRM trả 403 `MODULE_DISABLED_FOR_TENANT`.*

![Hình 80 — 4.14 — CRM bật lại: menu + dữ liệu khôi phục](evidence/qa-2026-12-23-r2/module-toggle-on-restored.png)

*Hình 80 — 4.14 — Bật lại CRM ACTIVE: menu CRM trở lại, danh sách Leads hiển thị dữ liệu cũ (58 dòng), 0 console.error.*

### 4.15. QA Retest vòng 3 — IR-01 (`BUG-826`) & IR-02 (`BUG-827`) trên baseline `73cf7c4f`

Chạy trên stack rebuild từ baseline `73cf7c4f` (image backend `2cd240a16994`, web `89e4e732e2b6`, token served `c7c511cb9cb9192e`), tenant `qa-s14-crm` + tenant fallback `qa-s14-fb`: `.tmp/qa-s14-r3/api-r3.mjs` (**143 check: 140 Pass / 3 Fail** — 3 Fail đều thuộc Finding A), `.tmp/qa-s14-r3/browser-r3.mjs` (**40 check: 38 Pass / 2 Fail** — 2 Fail thuộc Finding B; **0 `console.error`**; **20 ảnh**), `.tmp/qa-s14-r3/static-check-v3.mjs` (**58/58 Pass**, token `c7c511cb9cb9192e`, md5 bundle giống 1.2). Log `.tmp/qa-s14-r3/logs/{api-r3,browser-r3,static-check}.log`; kết quả thô `.tmp/qa-s14-r3/results-{api,browser-r3}.json`.

#### R-01 — Audit data scope theo vai trò & token export (`BUG-826` / IR-01)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `SALES_MANAGER` (TEAM), `BRANCH_MANAGER` (BRANCH), `AR_ACCOUNTANT` (BRANCH), `SALES_REP` (không quyền), `AUDITOR`/`CFO`/`CRM_ADMIN`/`TENANT_ADMIN` ×2 (ALL) / Chỉ thấy audit/lineage/bundle/export trong scope; ngoài scope 404 hoặc 0 dòng; token export chỉ issuer tải được |
| Tiền điều kiện | Account HCM `ACC-S14-003`, lead HCM mới, hợp đồng HCM + hợp đồng HN chờ duyệt; SO1/ACC-S14-001 CN-HN có diff; 11 user QA; Redis thật |
| AC liên quan | AC-01, AC-21, AC-16 |
| Kết quả | **Pass** (`BUG-826` **Verified**; 0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Đăng nhập 11 user + `GET /auth/me` | 11/11 200; 6 vai trò nghiệp vụ có `crm:audit:read=true`, `SALES_REP` false; `workflow:task:action` chỉ `admin`/`admin2` | 11/11 200; `auditRead=true` cho auditor/cfo/crmadmin/salesmgr/branchmgr/ar, `salesrep=false`; `workflowTaskAction` chỉ admin/admin2 | Pass |
| 2 | `SALES_MANAGER`/`BRANCH_MANAGER`/`AR_ACCOUNTANT` gọi 6 endpoint audit (approvals, field-diffs, lineage, entities, export, download) | Chỉ dữ liệu trong scope; ngoài scope 404/0 dòng; export lọc theo scope | 3 role × 11 check: approvals 200 total 73 có HĐ HN, không HCM; diffs 200 total 545 có `ACC-S14-001`, không HCM; filter entity ngoài scope `total=0` (approvals/diffs/lead); lineage in-scope 200 nodes 2 edges 2; lineage ngoài scope 404 `CRM_ENTITY_NOT_FOUND`; bundle in-scope 200; bundle ACCOUNT/CONTRACT/LEAD ngoài scope 404 `CRM_ENTITY_NOT_FOUND`; bundle unknown 404 fail-closed; export toàn bộ 200 rowCount 626 không chứa HCM, có HN; export entity ngoài scope 200 chỉ header 0 dòng dữ liệu; download 200 | Pass |
| 3 | `AUDITOR`/`CFO`/`CRM_ADMIN`/`admin`/`admin2` (ALL) gọi lại 6 endpoint | Giữ hành vi cũ: thấy cả HCM + HN | 5 role × 7 check: approvals 200 total 83 có HCM+HN; diffs 200 total 673 + lọc HCM account/lead + HN account; lineage/bundle ngoài scope 200; bundle unknown 200; export 200 rowCount 825 có HCM+HN | Pass |
| 4 | `SALES_REP` gọi 6 endpoint audit | 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` | 6/6 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` | Pass |
| 5 | Token export: `AUDITOR` export account HCM → tải bằng issuer / actor khác / không auth; kiểm header + Redis | Issuer 200 CSV `text/csv` `no-store`; actor khác 404 `CRM_EXPORT_NOT_FOUND`; no-auth 401; key Redis actor-scoped TTL ≤900s, key cũ `tenant:token` không tồn tại | Issuer 200 CSV 326 byte có `ACC-S14-003`; headers `cache-control=no-store`, `content-type=text/csv`; `admin2`/`salesmgr`/`cfo`/`crmadmin` 404 `CRM_EXPORT_NOT_FOUND`; no-auth 401 `UNAUTHORIZED`; key `crm:audit:export:<tenant>:<actor>:<token>` TTL 900s, `oldKeyExists=0` | Pass |
| 6 | UI `BRANCH_MANAGER` mở `/settings/apps/crm/orders?drawer=audit&entity=SALES_ORDER&id=SO1&auditTab=diff` → lineage → export | Drawer audit URL-driven, diff/lineage trong scope, export CSV tải được, 1 `<h1>`, overflow 0, 0 raw key/emoji, 0 console.error | diffRows=6, h1=1, overflow=0, rawKey=[], emoji=[]; URL giữ `drawer=audit…&auditTab=diff`; lineage nodes=2 edges=2, URL `auditTab=lineage`; nút Xuất dữ liệu → tải `crm-audit-sales_order.csv`; 0 console.error | Pass |
| 7 | UI `AUDITOR` mở audit account HCM (ALL) → export | Thấy diff HCM (ALL), export CSV, 0 console.error | diffRows=1 entityType "Khách hàng"; export tải `crm-audit-account.csv`; 0 console.error | Pass |

- **Bổ sung `TENANT_OWNER` (ALL):** `extra-owner-audit.mjs` 9/9 Pass trên tenant `qa-s14-fb` — approvals 200 total 5, field-diffs 200 total 13, lineage 200 nodes 1, bundle 200, export+download 200 rowCount 1; cross-tenant id trả 200 rỗng 0 dữ liệu (§6.2).

**Bằng chứng**

![Hình 81 — R-01 — BRANCH_MANAGER audit drawer tab Thay đổi trong scope (SO-00001)](evidence/qa-2026-12-23-r3/r3-01-branchmgr-audit-diff-in-scope.png)

*Hình 81 — R-01 — `BRANCH_MANAGER` mở drawer Kiểm toán & Truy vết cho `SO-00001` (CN-HN, trong scope): 6 dòng diff, 1 `<h1>`, overflow 0, 0 raw key/emoji.*

![Hình 82 — R-01 — BRANCH_MANAGER audit tab Truy vết (lineage) đồng bộ URL auditTab=lineage](evidence/qa-2026-12-23-r3/r3-02-branchmgr-audit-lineage.png)

*Hình 82 — R-01 — Tab Truy vết: 2 node/2 cạnh, URL `…&auditTab=lineage`.*

![Hình 83 — R-01 — BRANCH_MANAGER xuất dữ liệu audit CSV thành công](evidence/qa-2026-12-23-r3/r3-03-branchmgr-audit-export-ready.png)

*Hình 83 — R-01 — Panel xuất dữ liệu sẵn sàng; bấm tải xuống tạo file `crm-audit-sales_order.csv`.*

![Hình 84 — R-01 — AUDITOR (ALL) xem audit account HCM ngoài scope chi nhánh](evidence/qa-2026-12-23-r3/r3-04-auditor-audit-hcm-all.png)

*Hình 84 — R-01 — `AUDITOR` (ALL) thấy diff account HCM `ACC-S14-003` (giữ hành vi cũ).*

![Hình 85 — R-01 — AUDITOR xuất dữ liệu audit account HCM](evidence/qa-2026-12-23-r3/r3-05-auditor-audit-export-hcm.png)

*Hình 85 — R-01 — `AUDITOR` xuất CSV audit account HCM thành công (`crm-audit-account.csv`).*

#### R-02 — Gán & duyệt workflow theo role nghiệp vụ (`BUG-827` / IR-02) + Finding A/B/C

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `SALES_MANAGER`, `CFO`, `BRANCH_MANAGER`, `CRM_ADMIN`, `AR_ACCOUNTANT`, `TENANT_ADMIN`/`TENANT_OWNER` (fallback) / Task duyệt gán đúng role holder, role holder duyệt được end-to-end, fallback đúng khi không có role holder |
| Tiền điều kiện | 8 workflow CRM (`DISCOUNT_APPROVAL`, `CONTRACT_APPROVAL`, `RMA_APPROVAL`, `PAYMENT_REVERSAL`, `CREDIT_OVERRIDE`, `CREDIT_LIMIT_CHANGE`, `CUSTOMER_MERGE`, `OWNER_REASSIGN`); fixture additive r3; tenant fallback `qa-s14-fb` |
| AC liên quan | AC-08, AC-10, AC-12, AC-14, AC-21, AC-26 |
| Kết quả | **Fail** (`BUG-827` **Open** — đạt gán role holder + 4/8 workflow duyệt được; 3/8 workflow không có đường duyệt HTTP/UI → **Finding A** = `BUG-828`; UI duyệt Hợp đồng/RMA không khả dụng → **Finding B** = `BUG-829`; 0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Đối chiếu `IamDirectoryPortImpl.listUsersByRole` trên backend thật + SQL trực tiếp `user_roles`/`roles`/`users` | 5 role trả đúng user active trong tenant | SQL khớp API: `SALES_MANAGER`→uid `…0004`, `CFO`→`…0007`, `BRANCH_MANAGER`→`…0005`, `CRM_ADMIN`→`…0010`, `AR_ACCOUNTANT`→`…0006` | Pass |
| 2 | Tạo task cho 8 workflow, đọc `assignees` | Gán role holder; không còn `admin`/`admin2`; owner không manager vẫn gán role holder | 8/8 assignee đúng role holder (`DISCOUNT`→salesmgr, `CONTRACT`/`PAYMENT_REVERSAL`/`CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE`→cfo, `RMA`→branchmgr, `CUSTOMER_MERGE`→crmadmin, `OWNER_REASSIGN`→salesmgr), không chứa admin/admin2; `empSalesRep.manager_employee_id=NULL` vẫn gán branchmgr | Pass |
| 3 | Tenant fallback `qa-s14-fb` (không có role holder active): tạo/submit hợp đồng → đọc assignees → `TENANT_OWNER` duyệt qua workflow API | Assignees gồm `TENANT_ADMIN` + `TENANT_OWNER`; loại CFO inactive + CFO tenant QA; owner duyệt 200 → hợp đồng ACTIVE | Assignees `["…fb-admin","…fb-owner"]`; không chứa `qa-s14-fb-cfo-inactive` hay CFO tenant QA; `fb-owner` 200 `WORKFLOW_TASK_ACTION_SUCCESS`; hợp đồng `ACTIVE` | Pass |
| 4 | `DISCOUNT_APPROVAL`: maker tự duyệt → salesmgr duyệt qua CRM approval-action; UI desktop + mobile | Maker 403 `SOD_VIOLATION`; salesmgr 200 `APPROVED`; UI drawer pending → nút Duyệt/Từ chối hoạt động → ĐÃ DUYỆT; mobile overflow 0, 1 `<h1>`, touch ≥40, 0 console.error | maker 403 `SOD_VIOLATION`; salesmgr 200 `CRM_QUOTATION_APPROVAL_ACTION_SUCCESS` `APPROVED`; UI `QUO-00022` pending → duyệt → `ĐÃ DUYỆT`, nút duyệt biến mất; mobile `390×844` overflow 0, h1=1, touch 92/0 bad; 0 console.error | Pass |
| 5 | `CONTRACT_APPROVAL`: `admin2` thử duyệt → `CFO` duyệt qua CRM approval-action; UI drawer trước/sau duyệt | `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE` (fallback chỉ khi không có role holder); CFO 200 `ACTIVE`; UI có nút duyệt; sau duyệt hiển thị ĐANG HIỆU LỰC | `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; CFO 200 `CRM_CONTRACT_APPROVAL_ACTION_SUCCESS` `ACTIVE`; UI drawer pending hiển thị panel "PHÊ DUYỆT HỢP ĐỒNG / Chưa có công việc phê duyệt đang chờ cho hợp đồng này." (`unavailable=1`, `submitBtn=0`) → **Finding B Fail**; sau API duyệt UI `ĐANG HIỆU LỰC`, nút duyệt biến mất; 0 console.error | **Fail** (Finding B) |
| 6 | `RMA_APPROVAL`: `BRANCH_MANAGER` duyệt qua CRM approval-action; UI drawer trước/sau duyệt | Branchmgr 200 `APPROVED_WAIT_INVENTORY`; UI có nút duyệt; sau duyệt CHỜ NHẬP KHO | Branchmgr 200 `CRM_RMA_APPROVAL_ACTION_SUCCESS` `APPROVED_WAIT_INVENTORY`; UI drawer `RMA-00009` pending hiển thị "Chưa có công việc phê duyệt đang chờ cho phiếu trả hàng này." (`unavailable=1`, `submitBtn=0`) → **Finding B Fail**; sau API duyệt UI `CHỜ NHẬP KHO`; 0 console.error | **Fail** (Finding B) |
| 7 | `PAYMENT_REVERSAL`: `CFO` duyệt qua CRM reversal-action | CFO 200 `REVERSED` | CFO 200 `CRM_PAYMENT_RECEIPT_REVERSAL_ACTION_SUCCESS` `REVERSED` | Pass |
| 8 | `CREDIT_OVERRIDE`: đơn vượt hạn mức `SO-00019` PENDING_APPROVAL; `CFO` / `admin2` / `admin` thử duyệt qua workflow API; UI drawer đơn tab Phê duyệt | CFO (role holder) duyệt được 200; UI có nút duyệt | CFO 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` (thiếu `workflow:task:action`); `admin2`/`admin` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; CRM không có endpoint approval-action cho credit override; UI tab Phê duyệt chỉ có bước "GỬI DUYỆT", `approveButtons=0` → task kẹt | **Fail** (Finding A) |
| 9 | `CREDIT_LIMIT_CHANGE`: yêu cầu tăng hạn mức PENDING_APPROVAL; `CFO` / `admin2` thử duyệt workflow API | CFO duyệt được 200 | CFO 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; không có endpoint approval-action → task kẹt | **Fail** (Finding A) |
| 10 | `CUSTOMER_MERGE`: merge account nguồn có receivable mở → PENDING_APPROVAL; `CRM_ADMIN` / `admin2` thử duyệt workflow API | CRM_ADMIN duyệt được 200 | `crmadmin` 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; không có endpoint approval-action → task kẹt | **Fail** (Finding A) |
| 11 | `OWNER_REASSIGN`: gọi `POST /accounts/{id}/reassign` | Quan sát đường kích hoạt HTTP | Reassign trực tiếp 200 `CRM_ACCOUNT_REASSIGNED`; không có trigger HTTP mở workflow `OWNER_REASSIGN` (chỉ có trong integration test) — **quan sát C** | Pass (quan sát) |

**Bằng chứng**

![Hình 86 — R-02 — CFO mở drawer Hợp đồng chờ duyệt](evidence/qa-2026-12-23-r3/r3-06-cfo-contract-pending.png)

*Hình 86 — R-02 — `CFO` mở drawer hợp đồng `CTR-00019` trạng thái CHỜ DUYỆT.*

![Hình 87 — R-02 — Drawer Hợp đồng báo chưa có công việc phê duyệt (Finding B)](evidence/qa-2026-12-23-r3/r3-07-cfo-contract-ui-approval-unavailable.png)

*Hình 87 — R-02 — Tab Phê duyệt của drawer Hợp đồng: "Chưa có công việc phê duyệt đang chờ cho hợp đồng này." — không có nút Duyệt/Từ chối (Finding B).*

![Hình 88 — R-02 — Hợp đồng ACTIVE sau khi CFO duyệt qua API](evidence/qa-2026-12-23-r3/r3-08-cfo-contract-approved-api.png)

*Hình 88 — R-02 — Sau khi `CFO` duyệt qua CRM approval-action (200), drawer hiển thị ĐANG HIỆU LỰC, nút duyệt biến mất.*

![Hình 89 — R-02 — BRANCH_MANAGER mở drawer RMA-00009 chờ duyệt](evidence/qa-2026-12-23-r3/r3-09-branchmgr-rma-pending.png)

*Hình 89 — R-02 — `BRANCH_MANAGER` mở drawer `RMA-00009` trạng thái CHỜ DUYỆT.*

![Hình 90 — R-02 — Drawer RMA báo chưa có công việc phê duyệt (Finding B)](evidence/qa-2026-12-23-r3/r3-10-branchmgr-rma-ui-approval-unavailable.png)

*Hình 90 — R-02 — Tab Phê duyệt của drawer RMA: "Chưa có công việc phê duyệt đang chờ cho phiếu trả hàng này." — không có nút Duyệt/Từ chối (Finding B).*

![Hình 91 — R-02 — RMA chuyển CHỜ NHẬP KHO sau khi BRANCH_MANAGER duyệt qua API](evidence/qa-2026-12-23-r3/r3-11-branchmgr-rma-approved-api.png)

*Hình 91 — R-02 — Sau khi `BRANCH_MANAGER` duyệt qua CRM approval-action (200), drawer hiển thị CHỜ NHẬP KHO.*

![Hình 92 — R-02 — SALES_MANAGER mở drawer báo giá chờ duyệt QUO-00022](evidence/qa-2026-12-23-r3/r3-12-salesmgr-quotation-pending.png)

*Hình 92 — R-02 — `SALES_MANAGER` mở drawer báo giá `QUO-00022` CHỜ DUYỆT: tab Duyệt có nút Duyệt/Từ chối.*

![Hình 93 — R-02 — SALES_MANAGER duyệt báo giá thành công trên UI (ĐÃ DUYỆT)](evidence/qa-2026-12-23-r3/r3-13-salesmgr-quotation-approved.png)

*Hình 93 — R-02 — Sau khi `SALES_MANAGER` duyệt trên drawer: trạng thái ĐÃ DUYỆT, nút duyệt biến mất.*

![Hình 94 — R-02 — Mobile 390×844: SALES_MANAGER mở báo giá chờ duyệt](evidence/qa-2026-12-23-r3/r3-14-mobile-salesmgr-quotation-pending.png)

*Hình 94 — R-02 — Mobile `390×844`: drawer báo giá chờ duyệt có nút Duyệt/Từ chối, overflow 0, 1 `<h1>`, touch 92/0 bad.*

![Hình 95 — R-02 — Mobile 390×844: báo giá ĐÃ DUYỆT sau thao tác duyệt](evidence/qa-2026-12-23-r3/r3-15-mobile-salesmgr-quotation-approved.png)

*Hình 95 — R-02 — Mobile `390×844`: sau khi duyệt, báo giá hiển thị ĐÃ DUYỆT, 0 console.error.*

![Hình 96 — R-02 — Đơn SO-00019 chờ duyệt credit override: tab Phê duyệt không có nút duyệt (Finding A)](evidence/qa-2026-12-23-r3/r3-20-order-credit-override-pending-no-approval.png)

*Hình 96 — R-02 — `TENANT_ADMIN` mở `SO-00019` CHỜ DUYỆT (credit override): tab Phê duyệt chỉ có bước GỬI DUYỆT, không có nút duyệt (`approveButtons=0`) — Finding A.*

#### R-03 — Regression smoke sau fix IR-01/IR-02

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN`, `AUDITOR`, mobile `390×844` / Xác nhận luồng chính CRM không hồi quy sau PR #185 |
| Tiền điều kiện | Baseline `73cf7c4f`, tenant `qa-s14-crm`, fixture additive r3 |
| AC liên quan | AC-03, AC-05, AC-19, AC-20, AC-30, AC-33 |
| Kết quả | **Pass** (0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Đăng nhập 11 user + permission matrix; API regression (`settings` restore, main CRM API, audit ALL cũ, salesmgr duyệt quotation cũ) | 11/11 200; 4/4 regression check Pass | 11/11 200; `regression.settings.restored`, `regression.main-crm-api`, `regression.audit-all-old`, `regression.salesmgr-old-approval` Pass | Pass |
| 2 | Admin mở `/settings/apps/crm/leads` | 63 dòng (additive), 1 `<h1>`, footer trong viewport, overflow 0, 0 raw key/emoji, nút tạo hiển thị | rows=63, h1=1, footerVisible=true, overflow=0, rawKey=[], emoji=[], createBtn=1 | Pass |
| 3 | Admin mở Customer 360 `ACC-S14-001` | 4 KPI, 5 rổ tuổi nợ | kpi=4, buckets=[true,true,true,true,true] | Pass |
| 4 | `AUDITOR` mở `/leads` | Đọc được danh sách, không nút tạo | rows=63, createBtn=0 | Pass |
| 5 | Mobile `390×844` mở `/leads` | 63 dòng, 1 `<h1>`, footer visible, overflow 0, touch ≥40 | rows=63, h1=1, footerVisible=true, overflow=0, touch=182/0 bad | Pass |
| 6 | Static cache/served==local (`static-check-v3.mjs`) | 58/58 Pass, token `c7c511cb9cb9192e`, served==image dist | 58/58 Pass; index md5 `da61048471c7987d2db93934045b845e`; 11/11 `main.js` + styles + crm i18n khớp artifact; token `c7c511cb9cb9192e`; `hostOnlySelectors=80`, `imageOnlySelectors=0` | Pass |

**Bằng chứng**

![Hình 97 — R-03 — Admin Leads 63 dòng sau rebuild baseline 73cf7c4f](evidence/qa-2026-12-23-r3/r3-16-admin-leads-regression.png)

*Hình 97 — R-03 — Admin `/settings/apps/crm/leads`: 63 dòng (additive), 1 `<h1>`, footer trong viewport, 0 raw key/emoji.*

![Hình 98 — R-03 — Customer 360 ACC-S14-001: 4 KPI, 5 rổ tuổi nợ](evidence/qa-2026-12-23-r3/r3-17-admin-customer360-regression.png)

*Hình 98 — R-03 — Customer 360 `ACC-S14-001`: 4 KPI, 5 rổ tuổi nợ hiển thị đúng.*

![Hình 99 — R-03 — AUDITOR chỉ đọc danh sách Leads, không nút tạo](evidence/qa-2026-12-23-r3/r3-18-auditor-leads-readonly.png)

*Hình 99 — R-03 — `AUDITOR` mở `/leads`: 63 dòng, không nút tạo.*

![Hình 100 — R-03 — Mobile 390×844 Leads: footer hiển thị, overflow 0, touch 182/0 bad](evidence/qa-2026-12-23-r3/r3-19-mobile-leads-regression.png)

*Hình 100 — R-03 — Mobile `390×844` `/leads`: 63 dòng, 1 `<h1>`, footer trong viewport, overflow 0, touch 182 control/0 bad.*

### 4.16. Retest vòng 4 — `TASK-818` (`BUG-827`, `BUG-828`, `BUG-829`), baseline `a275a6cd`

> Lượt retest vòng 4 (baseline `a275a6cd`, image backend `552c856d2e11` + web `6c8bd25d66e4`, token served `c7c511cb9cb9192e`) chạy 3 flow R-04…R-06; F-01…F-10/4.11–4.14/R-01…R-03 giữ bằng chứng lịch sử; regression smoke + cache ở R-06 và backend CRM full suite §6.1. Script: `.tmp/qa-s14-r4/{postdeploy-check.mjs,api-r4.mjs,api-perm-recheck.mjs,browser-r4.mjs,fix-mobile-order.mjs,recapture-r4.mjs,cache-check-r4.mjs,static-check-r4.mjs,backend-r4.sh}`; kết quả thô `.tmp/qa-s14-r4/results-*.json`; log `.tmp/qa-s14-r4/logs/`.

#### R-04 — Duyệt `CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE` theo role holder (`BUG-828`, `BUG-827`)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `CFO` (role holder) duyệt/từ chối `CREDIT_OVERRIDE` qua drawer đơn hàng desktop + mobile `390×844` và duyệt `CREDIT_LIMIT_CHANGE` qua workflow inbox `/apps/workflow`; `CRM_ADMIN` duyệt `CUSTOMER_MERGE` qua inbox; `admin`/`admin2` thử duyệt; tenant fallback `qa-s14-fb` (`TENANT_ADMIN`/`TENANT_OWNER`) |
| Tiền điều kiện | Baseline `a275a6cd` deploy lại giữ PostgreSQL/Redis/volume; 11 key `sec:ctx:*` cũ bị xóa; 5 role nghiệp vụ + `TENANT_ADMIN`/`TENANT_OWNER` có `workflow:task:action`; fixture additive r4 (order `SO-00033`/`SO-00038`/`SO-00035`, credit-limit, merge); kho `WH-QA-HN` được nhập bổ sung 40 SKU-S14-002 |
| AC liên quan | AC-08, AC-10, AC-12, AC-14, AC-20, AC-21 |
| Kết quả | **Pass** (nghiệp vụ `BUG-828`/`BUG-827` Verified; bước 11 `console.error` inbox Fail = **`BUG-830`** Medium + **`BUG-831`** Low Open — PM đã cấp, `TASK-819` In Progress; verdict tổng `CONDITIONAL`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Post-deploy: quét Redis `sec:ctx:*`; gọi inbox bằng token cũ trước deploy (CFO/CRM_ADMIN/admin2/salesrep); đăng nhập mới 11 user; SQL `role_permissions` | Key cũ bị xóa; token cũ role holder inbox 200 (context dựng lại từ DB dù JWT cũ thiếu quyền); salesrep 403; login mới đúng ma trận; 7 role approver/fallback=1, 4 role non-approver=0 | `postdeploy-check.mjs` **11/11 Pass**: `sec:ctx` before 11 → after 0; token cũ CFO/CRM_ADMIN/admin2 inbox 200, salesrep 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; JWT CFO cũ `workflow:task:action=false`; login mới CFO 34/33, CRM_ADMIN 64/63, salesmgr 43/42, branchmgr 49/48, ar 27/26, salesrep 35/35; SQL grants 7=1/4=0; log seeder `CRM role seed invalidated 11 cached security context(s)`, `5 row(s) inserted` | Pass |
| 2 | `CREDIT_OVERRIDE`: đơn vượt hạn mức `PENDING_APPROVAL` gán CFO; `admin2`/`admin` thử duyệt; `CFO` gọi `POST /api/v1/workflow/tasks/{id}/actions`; kiểm callback; nhánh reject | `admin2`/`admin` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; CFO 200; đơn `CONFIRMED`/`CONFIRMED_BACKORDER`, link `APPROVED`, `approval_task_id=null`; reject 200 → `DRAFT`, link `REJECTED` | assignee CFO; `admin2`/`admin` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; CFO 200 `WORKFLOW_TASK_ACTION_SUCCESS`; callback `CONFIRMED`, link `APPROVED`, `approval_task_id=null`; reject 200 → `DRAFT`, link `REJECTED` | Pass |
| 3 | `CREDIT_LIMIT_CHANGE`: yêu cầu tăng hạn mức `PENDING_APPROVAL` gán CFO; `admin2` thử duyệt; `CFO` duyệt; nhánh reject | `admin2` 403; CFO 200 → `credit_limit=5000000`, `NET45`, pending `null`, link `APPROVED`; reject → giữ nguyên `0`, pending `null`, link `REJECTED` | `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; CFO 200; `credit_limit=5000000`, `payment_term=NET45`, `credit_limit_pending=null`, link `APPROVED`; reject 200 → `credit_limit=0`, pending `null`, link `REJECTED` | Pass |
| 4 | `CUSTOMER_MERGE`: `admin2` tạo yêu cầu merge account nguồn có receivable mở; `admin2` thử duyệt; `CRM_ADMIN` duyệt; nhánh reject | Assignee `CRM_ADMIN`; `admin2` 403; CRM_ADMIN 200 → source `INACTIVE`, `merged_into=target`, `archived_at`, target `ACTIVE`, link `APPROVED`; reject → source `ACTIVE` tách riêng, link `REJECTED` | assignee `…0010`; `admin2` 403; CRM_ADMIN 200; source `INACTIVE`/`merged_into=target`/`archived=true`, target `ACTIVE`, link `APPROVED`; reject 200 → source `ACTIVE`, `merged_into=null`, `archived=null`, link `REJECTED` | Pass |
| 5 | Fallback tenant `qa-s14-fb`: submit hợp đồng; đọc assignees; `fb-owner` duyệt workflow API | Chỉ `TENANT_ADMIN`+`TENANT_OWNER` của `qa-s14-fb`; owner duyệt 200 → hợp đồng `ACTIVE` | Assignees chỉ `…fb-admin` + `…fb-owner` (loại CFO inactive + CFO tenant QA); `fb-owner` 200 `WORKFLOW_TASK_ACTION_SUCCESS`; hợp đồng `ACTIVE` | Pass |
| 6 | Order drawer UI desktop `1440×1000` — `CFO` mở `SO-00033` tab Phê duyệt; duyệt; mở lại drawer | Panel duyệt + nút Duyệt/Từ chối (`unavailable=0`); duyệt → `CONFIRMED`/`ĐÃ XÁC NHẬN`, nút duyệt biến mất, `idle=1`; overflow 0, 1 `<h1>`, 0 raw key/emoji, 0 `console.error` | `panel=1 approveBtn=1 rejectBtn=1 unavailable=0 status="Chờ duyệt" approve="Duyệt" reject="Từ chối"`; approve → `CONFIRMED`, `approval_task_id=null`; final UI `ĐÃ XÁC NHẬN`, `approveBtn=0`, `idle=1`; overflow 0, h1=1, rawKey=[], emoji=[], consoleErrors=0 | Pass |
| 7 | Order drawer UI mobile `390×844` — `CFO` mở `SO-00038` tab Phê duyệt; duyệt; mở lại drawer | Panel + nút; overflow 0, 1 `<h1>`, touch ≥40; duyệt → `CONFIRMED`/`ĐÃ XÁC NHẬN` | `panel=1 overflow=0 h1=1 touch=126/bad=0 rawKey=[] emoji=[] status="Chờ duyệt" approveBtn=1 rejectBtn=1`; approve → `CONFIRMED`, `approval_task_id=null`; final `ĐÃ XÁC NHẬN`, `approveBtn=0`, `idle=1`, overflow 0, h1=1, consoleErrors=0 (`fix-mobile-order.mjs` 8/8 Pass) | Pass |
| 8 | Order drawer UI desktop — `CFO` reject `SO-00035`: bấm Từ chối không nhập lý do; nhập lý do rồi xác nhận | Lỗi inline 1 nơi `Vui lòng nhập lý do từ chối.` + `aria-invalid=true`; reject → `DRAFT`/`NHÁP`, nút duyệt biến mất, 0 console | `errorText="Vui lòng nhập lý do từ chối." aria-invalid=true`; reject → `DRAFT`, `approval_task_id=null`; UI `NHÁP`, `approveBtn=0`; consoleErrors=0 | Pass |
| 9 | Workflow inbox `/apps/workflow` — `CFO` mở task `CREDIT_LIMIT_CHANGE`, xem drawer, bấm "Đồng ý"; kiểm account | Task hiện trong "Việc của tôi"; drawer có nút Đồng ý/Từ chối; duyệt → `credit_limit=5000000`, pending `null` | `openBtn=1`, drawer `#workflow-screen-drw-1` có `approveBtn=1`/`rejectBtn=1`; bấm Đồng ý → account `credit_limit=5000000`, `credit_limit_pending=null`; overflow 0, h1=1, rawKey=[], emoji=[]; **consoleErrors=8** (OBS-01) | Pass (nghiệp vụ; OBS-01) |
| 10 | Workflow inbox `/apps/workflow` — `CRM_ADMIN` mở task `CUSTOMER_MERGE`, xem drawer, bấm "Đồng ý"; kiểm account | Task hiện trong inbox; drawer có nút; duyệt → source `INACTIVE` merged, target `ACTIVE` | `openBtn=1`, overflow 0, h1=1, emoji=[]; drawer `approveBtn=1`/`rejectBtn=1`; duyệt → source `INACTIVE`/`merged_into=target`/`archived=true`, target `ACTIVE`; rawKey `["CRM_ADMIN"]` từ badge role TopBar (OBS-02); **consoleErrors=8** (OBS-01) | Pass (nghiệp vụ; OBS-01/OBS-02) |
| 11 | Kiểm tra `console.error`/UI inbox cho cả 2 lượt (CFO + CRM_ADMIN) | 0 `console.error`, không banner lỗi | **Fail** — 8 `console.error`/lượt: 403 `/workflow/definitions`, `/workflow/instances`, `/form/forms`, `/iam/users`, `/iam/roles`, `/workflow/instances/{id}` + 2 app error log; banner đỏ "Không tải được lượt chạy." trên đầu tab Việc của tôi → **OBS-01 = `BUG-830`** (Medium, Open; `TASK-819` In Progress); badge `CRM_ADMIN` raw code → **OBS-02 = `BUG-831`** (Low, Open; `TASK-819` In Progress) | **Fail** (OBS-01/OBS-02 → `BUG-830`/`BUG-831` Open) |

**Bằng chứng**

![Hình 101 — R-04 — CFO mở drawer đơn SO-00033 chờ duyệt: panel duyệt + nút Duyệt/Từ chối](evidence/qa-2026-12-23-r4/r4-01-cfo-order-pending-approval-desktop.png)

*Hình 101 — R-04 — `CFO` mở drawer đơn `SO-00033` (credit override) tab Phê duyệt: trạng thái "Chờ duyệt", panel ý kiến, nút `#crm-order-drawer-btn-approve` "Duyệt" + `#crm-order-drawer-btn-reject` "Từ chối"; desktop 1440×1000, 1 `<h1>`, overflow 0.*

![Hình 102 — R-04 — Đơn SO-00033 sau khi CFO duyệt: ĐÃ XÁC NHẬN](evidence/qa-2026-12-23-r4/r4-02-cfo-order-approved-final-desktop.png)

*Hình 102 — R-04 — Sau khi `CFO` duyệt trên drawer: trạng thái `ĐÃ XÁC NHẬN` + `ĐÃ GIỮ TỒN KHO`, nút duyệt biến mất, thông báo "Đơn hàng chưa ở trạng thái chờ duyệt."*

![Hình 103 — R-04 — Mobile 390×844: CFO mở drawer đơn SO-00038 chờ duyệt](evidence/qa-2026-12-23-r4/r4-03-mobile-cfo-order-pending-approval.png)

*Hình 103 — R-04 — Mobile `390×844`: drawer đơn `SO-00038` "CHỜ DUYỆT" có nút Duyệt/Từ chối, overflow 0, 1 `<h1>`, touch 126/0 bad.*

![Hình 104 — R-04 — Mobile 390×844: đơn SO-00038 ĐÃ XÁC NHẬN sau khi CFO duyệt](evidence/qa-2026-12-23-r4/r4-04-mobile-cfo-order-approved-final.png)

*Hình 104 — R-04 — Mobile `390×844`: sau khi `CFO` bấm Duyệt, đơn `SO-00038` hiển thị `ĐÃ XÁC NHẬN`/`ĐÃ GIỮ TỒN KHO`, nút duyệt biến mất, 0 `console.error`.*

![Hình 105 — R-04 — Đơn SO-00035 sau khi CFO từ chối có lý do: NHÁP](evidence/qa-2026-12-23-r4/r4-05-cfo-order-rejected-draft-desktop.png)

*Hình 105 — R-04 — Reject có lý do: đơn `SO-00035` chuyển `NHÁP` (DRAFT), nút duyệt biến mất; trước đó reject thiếu lý do hiển thị lỗi inline "Vui lòng nhập lý do từ chối." + `aria-invalid=true`.*

![Hình 106 — R-04 — CFO mở workflow inbox /apps/workflow: task CREDIT_LIMIT_CHANGE](evidence/qa-2026-12-23-r4/r4-06-cfo-workflow-inbox-credit-limit.png)

*Hình 106 — R-04 — `CFO` mở `/apps/workflow` "Việc của tôi" (20 task): task credit-limit hiển thị, 1 `<h1>`, overflow 0, 0 raw key/emoji; banner đỏ "Không tải được lượt chạy." + 8 `console.error` 403 (OBS-01).*

![Hình 107 — R-04 — Drawer task CREDIT_LIMIT_CHANGE của CFO với nút Đồng ý/Từ chối](evidence/qa-2026-12-23-r4/r4-07-cfo-workflow-task-drawer-credit-limit.png)

*Hình 107 — R-04 — Drawer `#workflow-screen-drw-1` task `CREDIT_LIMIT_CHANGE`: nút "Đồng ý" (`#workflow-screen-btn-30`) + "Từ chối" (`#workflow-screen-btn-29`).*

![Hình 108 — R-04 — Workflow inbox CFO sau khi duyệt credit limit](evidence/qa-2026-12-23-r4/r4-08-cfo-workflow-inbox-after-credit-limit.png)

*Hình 108 — R-04 — Sau khi `CFO` bấm Đồng ý: task biến mất khỏi inbox (19 task), account `credit_limit=5000000`, pending `null`.*

![Hình 109 — R-04 — CRM_ADMIN mở workflow inbox: task CUSTOMER_MERGE](evidence/qa-2026-12-23-r4/r4-09-crmadmin-workflow-inbox-merge.png)

*Hình 109 — R-04 — `CRM_ADMIN` mở `/apps/workflow` (8 task): task merge hiển thị, 1 `<h1>`, overflow 0; badge role `CRM_ADMIN` trên TopBar là raw code (OBS-02); banner lỗi + 8 `console.error` (OBS-01).*

![Hình 110 — R-04 — Drawer task CUSTOMER_MERGE của CRM_ADMIN](evidence/qa-2026-12-23-r4/r4-10-crmadmin-workflow-task-drawer-merge.png)

*Hình 110 — R-04 — Drawer task `CUSTOMER_MERGE`: nút Đồng ý/Từ chối; `CRM_ADMIN` là assignee.*

![Hình 111 — R-04 — Workflow inbox CRM_ADMIN sau khi duyệt merge](evidence/qa-2026-12-23-r4/r4-11-crmadmin-workflow-inbox-after-merge.png)

*Hình 111 — R-04 — Sau khi `CRM_ADMIN` bấm Đồng ý: task biến mất khỏi inbox; account nguồn `INACTIVE` merged vào target `ACTIVE`.*

#### R-05 — Duyệt Hợp đồng/RMA từ drawer (`BUG-829`)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `CFO` duyệt Hợp đồng, `BRANCH_MANAGER` duyệt RMA qua drawer trên desktop `1440×1000` + mobile `390×844`; API detail trả `approval_task_id` |
| Tiền điều kiện | Baseline `a275a6cd`; hợp đồng `CTR-00026` (desktop)/`CTR-00027` (mobile) `PENDING_APPROVAL` gán CFO; RMA `RMA-00012` (desktop)/`RMA-00013` (mobile) `PENDING_APPROVAL` gán BRANCH_MANAGER |
| AC liên quan | AC-12, AC-14, AC-17, AC-20, AC-21 |
| Kết quả | **Pass** (`BUG-829` Verified; 0 `console.error`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | API detail Hợp đồng draft → submit → pending → CFO `POST /crm/contracts/{id}/approval-action` → detail sau duyệt | `approval_task_id=null` khi draft, = task id khi pending (snake_case), `null` sau duyệt; CFO 200 `ACTIVE`; `admin2` 403 | draft `approval_task_id=null` snakeKey=true; pending = task id; `admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; CFO 200 `CRM_CONTRACT_APPROVAL_ACTION_SUCCESS` `ACTIVE`; sau duyệt `approval_task_id=null` | Pass |
| 2 | API detail RMA draft → submit → pending → BRANCH_MANAGER `POST /crm/sales-returns/{id}/approval-action` → detail sau duyệt | `approval_task_id=null` khi draft, = task id khi pending, `null` sau duyệt; branchmgr 200 `APPROVED_WAIT_INVENTORY`; owner `empSalesRep` manager `NULL` vẫn gán branchmgr | draft `approval_task_id=null`; pending = task id; `empSalesRep.manager_employee_id=NULL` vẫn gán `…0005`; branchmgr 200 `CRM_RMA_APPROVAL_ACTION_SUCCESS` `APPROVED_WAIT_INVENTORY`; sau duyệt `null` | Pass |
| 3 | UI Hợp đồng desktop — CFO mở `CTR-00026`, bấm Duyệt, submit dialog, mở lại drawer | Pending `CHỜ DUYỆT`, nút Duyệt/Từ chối, overflow 0, 1 `<h1>`, 0 raw key; dialog `unavailable=0`/`submitBtn=1`; duyệt → `ACTIVE`/`ĐANG HIỆU LỰC`, nút duyệt mất, 0 console | `status="CHỜ DUYỆT" approveBtn=1 rejectBtn=1 overflow=0 h1=1 rawKey=[]`; dialog `unavailable=0 submitBtn=1`; approve → `ACTIVE`, `approval_task_id=null`; final `ĐANG HIỆU LỰC`, `approveBtn=0`, overflow 0; consoleErrors=0 | Pass |
| 4 | UI RMA desktop — BRANCH_MANAGER mở `RMA-00012`, duyệt, mở lại drawer | Pending `CHỜ DUYỆT`, nút; dialog khả dụng; duyệt → `APPROVED_WAIT_INVENTORY`/`CHỜ NHẬP KHO`, 0 console | `status="CHỜ DUYỆT" approveBtn=1 rejectBtn=1 overflow=0 h1=1 rawKey=[]`; dialog `unavailable=0 submitBtn=1`; approve → `APPROVED_WAIT_INVENTORY`, `approval_task_id=null`; final `CHỜ NHẬP KHO`, `approveBtn=0`; consoleErrors=0 | Pass |
| 5 | UI Hợp đồng mobile `390×844` — CFO mở `CTR-00027`, duyệt | Overflow 0, 1 `<h1>`, touch ≥40, 0 raw key; dialog khả dụng; duyệt → `ACTIVE`/`ĐANG HIỆU LỰC`, 0 console | `status="CHỜ DUYỆT" approveBtn=1 rejectBtn=1 overflow=0 h1=1 touch=109/bad=0 rawKey=[]`; dialog `unavailable=0 submitBtn=1`; approve → `ACTIVE`, `approval_task_id=null`; final `ĐANG HIỆU LỰC`, `approveBtn=0`, overflow 0; consoleErrors=0 | Pass |
| 6 | UI RMA mobile `390×844` — BRANCH_MANAGER mở `RMA-00013`, duyệt | Overflow 0, 1 `<h1>`, touch ≥40, 0 raw key; dialog khả dụng; duyệt → `APPROVED_WAIT_INVENTORY`/`CHỜ NHẬP KHO`, 0 console | `status="CHỜ DUYỆT" approveBtn=1 rejectBtn=1 overflow=0 h1=1 touch=78/bad=0 rawKey=[]`; dialog `unavailable=0 submitBtn=1`; approve → `APPROVED_WAIT_INVENTORY`, `approval_task_id=null`; final `CHỜ NHẬP KHO`, `approveBtn=0`; consoleErrors=0 | Pass |

**Bằng chứng**

![Hình 112 — R-05 — Desktop: CFO mở drawer Hợp đồng CTR-00026 chờ duyệt](evidence/qa-2026-12-23-r4/r4-12-cfo-contract-pending-desktop.png)

*Hình 112 — R-05 — Desktop `1440×1000`: drawer hợp đồng `CTR-00026` "CHỜ DUYỆT", nút Duyệt/Từ chối, overflow 0, 1 `<h1>`.*

![Hình 113 — R-05 — Mobile 390×844: CFO mở drawer Hợp đồng CTR-00027 chờ duyệt](evidence/qa-2026-12-23-r4/r4-12-cfo-contract-pending-mobile.png)

*Hình 113 — R-05 — Mobile `390×844`: drawer hợp đồng `CTR-00027` "CHỜ DUYỆT" có nút Duyệt/Từ chối, overflow 0, touch 109/0 bad.*

![Hình 114 — R-05 — Desktop: dialog Phê duyệt Hợp đồng khả dụng](evidence/qa-2026-12-23-r4/r4-13-cfo-contract-approval-dialog-desktop.png)

*Hình 114 — R-05 — Dialog `#crm-contract-drawer-approval-dialog`: `unavailable=0`, nút submit Duyệt hiển thị, không còn thông báo "Chưa có công việc phê duyệt…".*

![Hình 115 — R-05 — Mobile 390×844: dialog Phê duyệt Hợp đồng khả dụng](evidence/qa-2026-12-23-r4/r4-13-cfo-contract-approval-dialog-mobile.png)

*Hình 115 — R-05 — Mobile `390×844`: dialog Phê duyệt Hợp đồng có nút Duyệt, overflow 0, touch ≥40.*

![Hình 116 — R-05 — Desktop: Hợp đồng CTR-00026 ACTIVE sau khi CFO duyệt](evidence/qa-2026-12-23-r4/r4-14-cfo-contract-approved-desktop.png)

*Hình 116 — R-05 — Desktop: sau khi duyệt, hợp đồng `CTR-00026` hiển thị `ĐANG HIỆU LỰC`, nút duyệt biến mất, `approval_task_id=null`.*

![Hình 117 — R-05 — Mobile 390×844: Hợp đồng CTR-00027 ACTIVE sau khi CFO duyệt](evidence/qa-2026-12-23-r4/r4-14-cfo-contract-approved-mobile.png)

*Hình 117 — R-05 — Mobile `390×844`: hợp đồng `CTR-00027` `ĐANG HIỆU LỰC`, nút duyệt biến mất, 0 `console.error`.*

![Hình 118 — R-05 — Desktop: BRANCH_MANAGER mở drawer RMA-00012 chờ duyệt](evidence/qa-2026-12-23-r4/r4-15-branchmgr-rma-pending-desktop.png)

*Hình 118 — R-05 — Desktop `1440×1000`: drawer RMA `RMA-00012` "CHỜ DUYỆT", nút Duyệt/Từ chối, overflow 0, 1 `<h1>`.*

![Hình 119 — R-05 — Mobile 390×844: BRANCH_MANAGER mở drawer RMA-00013 chờ duyệt](evidence/qa-2026-12-23-r4/r4-15-branchmgr-rma-pending-mobile.png)

*Hình 119 — R-05 — Mobile `390×844`: drawer RMA `RMA-00013` "CHỜ DUYỆT" có nút Duyệt/Từ chối, overflow 0, touch 78/0 bad.*

![Hình 120 — R-05 — Desktop: dialog Phê duyệt Trả hàng khả dụng](evidence/qa-2026-12-23-r4/r4-16-branchmgr-rma-approval-dialog-desktop.png)

*Hình 120 — R-05 — Dialog `#crm-rma-drawer-approval-dialog`: `unavailable=0`, nút submit Duyệt hiển thị.*

![Hình 121 — R-05 — Mobile 390×844: dialog Phê duyệt Trả hàng khả dụng](evidence/qa-2026-12-23-r4/r4-16-branchmgr-rma-approval-dialog-mobile.png)

*Hình 121 — R-05 — Mobile `390×844`: dialog Phê duyệt Trả hàng có nút Duyệt, overflow 0, touch ≥40.*

![Hình 122 — R-05 — Desktop: RMA-00012 CHỜ NHẬP KHO sau khi BRANCH_MANAGER duyệt](evidence/qa-2026-12-23-r4/r4-17-branchmgr-rma-approved-desktop.png)

*Hình 122 — R-05 — Desktop: sau khi duyệt, RMA `RMA-00012` hiển thị `CHỜ NHẬP KHO`, nút duyệt biến mất, `approval_task_id=null`.*

![Hình 123 — R-05 — Mobile 390×844: RMA-00013 CHỜ NHẬP KHO sau khi BRANCH_MANAGER duyệt](evidence/qa-2026-12-23-r4/r4-17-branchmgr-rma-approved-mobile.png)

*Hình 123 — R-05 — Mobile `390×844`: RMA `RMA-00013` `CHỜ NHẬP KHO`, nút duyệt biến mất, 0 `console.error`.*

#### R-06 — Regression smoke, static cache & warm/persistent cache

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` (`admin`), `AUDITOR`, mobile `390×844`; static-check + cache browser / Xác nhận luồng CRM/static không hồi quy sau `TASK-818` |
| Tiền điều kiện | Baseline `a275a6cd`, image `552c856d2e11`/`6c8bd25d66e4`, token served `c7c511cb9cb9192e`; host dist đã rebuild |
| AC liên quan | AC-01, AC-03, AC-05, AC-08, AC-19, AC-20, AC-30, AC-33 |
| Kết quả | **Pass** (0 `console.error`; 0 raw key/emoji; 3 ảnh recapture ngữ cảnh mới) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | API regression: settings restore, main CRM API, audit ALL cũ, salesmgr duyệt quotation cũ, `BUG-826` checks | Tất cả 200, dữ liệu cũ giữ nguyên, quyền audit scope không hồi quy | `regression.settings.restored` 200; leads/accounts/orders 200; auditor approvals 200/155; branchmgr HCM lineage 404 `CRM_ENTITY_NOT_FOUND`; auditor HCM lineage 200; salesrep audit 403; salesmgr approval 200 | Pass |
| 2 | Admin mở `/settings/apps/crm/leads` | 63 dòng, 1 `<h1>`, footer visible, overflow 0, 0 raw key/emoji, nút tạo hiển thị, 0 console | `rows=63 h1=1 footerVisible=true overflow=0 rawKey=[] createBtn=1`; consoleErrors=0 | Pass |
| 3 | Admin mở Customer 360 `ACC-S14-002` overview | 4 KPI, 5 rổ tuổi nợ, overflow 0, 1 `<h1>`, 0 raw key/emoji/console | `kpi=4 buckets=[true,true,true,true,true] overflow=0 h1=1 rawKey=[] emoji=[] consoleErrors=0` | Pass |
| 4 | `AUDITOR` mở `/leads` | Đọc được danh sách, không nút tạo, 0 console | `rows=63 createBtn=0`; consoleErrors=0 | Pass |
| 5 | Mobile `390×844` admin mở `/leads?status=NEW` | Danh sách lọc còn dòng, 1 `<h1>`, footer visible, overflow 0, touch ≥40, 0 console | `filter=status:NEW rows=62 h1=1 footerVisible=true overflow=0 touch=180/bad=0 consoleErrors=0` | Pass |
| 6 | Static `static-check-r4.mjs` | 58/58 Pass; served==image dist; token `c7c511cb9cb9192e`; headers/cache đúng; 404 module không SPA; old-cache/revalidate | **58/58 Pass**; index md5 `da61048471c7987d2db93934045b845e`; crm `main.js` `42f630b8044903f1d47766edf8675ad8`; crm i18n vi `03eab2c5613fadb5876cf67b9191f591`/en `ee9d661f7f40310c7ce8190a260106b3`; hostMatch true; token served `c7c511cb9cb9192e`; host token `87d8c2df8df42cf7` (deviation Tailwind); `hostOnlySelectors=80`, `imageOnlySelectors=0` | Pass |
| 7 | Cache browser `cache-check-r4.mjs`: fresh, warm reload, old-token styles, persistent profile reopen | Meta token == served; styles `?v=<token>`; warm assets 304; old token 200 `no-cache`; persistent reopen renders, 0 console | fresh meta `c7c511cb9cb9192e` links `styles.css?v=c7c511cb9cb9192e` DCL 77ms/load 109ms; warm DCL 91ms/load 92ms, `/modules/crm/main.js` 304 `no-cache`, root hashed `immutable`; old-token 200 len 126867 `no-cache`; persistent home DCL 109ms/load 111ms, contacts `ACC-S14-002` visible, overflow 0, h1=1; **5/5 Pass**, consoleErrors=0 | Pass |

**Bằng chứng**

![Hình 124 — R-06 — Admin Leads 63 dòng sau rebuild baseline a275a6cd](evidence/qa-2026-12-23-r4/r4-18-admin-leads-regression.png)

*Hình 124 — R-06 — Admin `/settings/apps/crm/leads`: 63 dòng, 1 `<h1>`, footer trong viewport, overflow 0, 0 raw key/emoji, 0 `console.error`.*

![Hình 125 — R-06 — Customer 360 ACC-S14-002: 4 KPI, 5 rổ tuổi nợ](evidence/qa-2026-12-23-r4/r4-19-admin-customer360-regression.png)

*Hình 125 — R-06 — Customer 360 `ACC-S14-002` (ngữ cảnh mới, tránh trùng ảnh r3): 4 KPI, 5 rổ tuổi nợ, overflow 0, 1 `<h1>`, 0 raw key/emoji/console.*

![Hình 126 — R-06 — AUDITOR chỉ đọc danh sách Leads, không nút tạo](evidence/qa-2026-12-23-r4/r4-20-auditor-leads-readonly.png)

*Hình 126 — R-06 — `AUDITOR` mở `/leads`: 63 dòng, không nút tạo, 0 `console.error`.*

![Hình 127 — R-06 — Mobile 390×844 Leads lọc ?status=NEW: footer hiển thị, overflow 0, touch 180/0 bad](evidence/qa-2026-12-23-r4/r4-21-mobile-leads-regression.png)

*Hình 127 — R-06 — Mobile `390×844` `/leads?status=NEW` (ngữ cảnh lọc mới): 62 dòng, 1 `<h1>`, footer trong viewport, overflow 0, touch 180/0 bad, 0 `console.error`.*

![Hình 128 — R-06 — Cache fresh: trang chủ CRM với meta build token và styles ?v=token](evidence/qa-2026-12-23-r4/r4-22-cache-fresh-home.png)

*Hình 128 — R-06 — Fresh load `/settings/apps/crm/home`: meta `openerp-build-token=c7c511cb9cb9192e`, link `styles.css?v=c7c511cb9cb9192e`, 0 `console.error`.*

![Hình 129 — R-06 — Cache warm: tab Hoạt động khách hàng sau reload](evidence/qa-2026-12-23-r4/r4-23-cache-warm-activities.png)

*Hình 129 — R-06 — Warm reload → Customer 360 tab Hoạt động; asset CRM revalidate 304 `no-cache`, root hashed `immutable`.*

![Hình 130 — R-06 — Persistent profile reopen: tab Liên hệ khách hàng ACC-S14-002](evidence/qa-2026-12-23-r4/r4-24-cache-persistent-contacts.png)

*Hình 130 — R-06 — Đóng/mở lại cùng browser profile: CRM render bình thường, token khớp served, tab Liên hệ `ACC-S14-002` hiển thị, overflow 0, 1 `<h1>`, 0 `console.error`.*

### 4.17. Retest vòng 5 — `TASK-819` (`BUG-830`, `BUG-831`), baseline `71fb4c78`

> Lượt retest vòng 5 (baseline `origin/develop` `71fb4c78`, local HEAD `82a09249` tree trùng, image web `a11a8a7c188c` + backend `552c856d2e11` không đổi, token served `c7c511cb9cb9192e`) chạy 3 flow R-07…R-09; F-01…F-10/4.11–4.14/R-01…R-06 giữ bằng chứng lịch sử; regression API 123/123 + browser R-09 + cache R-09. Script: `.tmp/qa-s14-r5/{static-check-r5.mjs,api-r5.mjs,fixtures-r5b.mjs,browser-r5.mjs,cache-check-r5.mjs,repro-obs03b.mjs,evidence-md5.mjs}`; kết quả thô `.tmp/qa-s14-r5/results-*.json`, `static-check-results.json`, `evidence-md5.json`; log `.tmp/qa-s14-r5/logs/`.

#### R-07 — Workflow inbox role holder (`BUG-830`)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `CFO`, `CRM_ADMIN` (chỉ `workflow:task:action`) mở `/apps/workflow` desktop `1440×1000` + mobile `390×844`; duyệt/từ chối `CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE`; `TENANT_ADMIN` đối chứng |
| Tiền điều kiện | Baseline `71fb4c78`; web image `a11a8a7c188c`; fixture additive r5: 3 yêu cầu tăng hạn mức (duyệt desktop 5.000.000, từ chối desktop giữ 0, duyệt mobile 3.000.000), 2 cặp merge nguồn/đích (duyệt desktop, từ chối mobile); 7 role có `workflow:task:action`, role holder không có `workflow:definition:manage`/`workflow:instance:read` |
| AC liên quan | AC-08, AC-10, AC-14, AC-19, AC-20, AC-21, AC-30, AC-32 |
| Kết quả | **Pass** (`BUG-830` Verified; 0 HTTP 403, 0 `console.error`, 0 banner lỗi, 0 raw key/emoji) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `CFO` desktop mở `/apps/workflow`; theo dõi network + console + banner + tab | Chỉ gọi `GET /workflow/tasks/inbox?scope=MINE`; 0 request admin; 0 HTTP 403; 0 `console.error`; 0 banner lỗi; chỉ tab inbox; 1 `<h1>`; overflow 0; role badge "Giám đốc tài chính" | `requests=["GET /api/v1/workflow/tasks/inbox?scope=MINE"] adminCalls=[] bad=[]`; `tabs=["workflow-screen-tab-inbox"]`; `alert=null`; `overflow=0 h1=1 rawKey=[] emoji=[]`; badge `#core-topbar-role-badge`="GIÁM ĐỐC TÀI CHÍNH"; `consoleErrors=0 pageErrors=0` | Pass |
| 2 | `CFO` mở task `CREDIT_LIMIT_CHANGE` (drawer) → Duyệt; F5 reload | Drawer `#workflow-screen-drw-1` có nút `#workflow-screen-btn-30`/`-29`; mở drawer không gọi definitions/instances/{id}; duyệt → `credit_limit=5000000`, pending `null`, link `APPROVED`; task rời inbox; success banner; F5 vẫn inbox-only | `approveBtn=1 rejectBtn=1 adminCalls=[] bad=[]`; sau duyệt `credit_limit=5000000 pending=null link=APPROVED`; `openBtn=0 status="Đã xử lý." alert=null`; 1 POST action; F5 reload inbox-only, 0 lỗi | Pass |
| 3 | `CFO` mở task `CREDIT_LIMIT_CHANGE` (fixture từ chối) → Từ chối thiếu lý do → nhập lý do → Từ chối | Thiếu lý do: banner dịch "Từ chối phải có lý do.", 0 POST action; có lý do: reject 200 → `credit_limit` giữ `0`, pending `null`, link `REJECTED`, task rời inbox | `alert="Từ chối phải có lý do." actions=[]`; sau nhập lý do: `credit_limit=0 pending=null link=REJECTED`; `openBtn=0 alert=null actions=["POST .../actions"]`; 0 admin calls/4xx | Pass |
| 4 | `CRM_ADMIN` desktop mở `/apps/workflow` → mở task `CUSTOMER_MERGE` → Duyệt | Như bước 1 (role badge "Quản trị CRM", không raw `CRM_ADMIN`); duyệt → source `INACTIVE`/`merged_into=target`/`archived_at`, target `ACTIVE`, link `APPROVED`; task rời inbox | `requests=[inbox] adminCalls=[] bad=[]`; `tabs=[inbox] alert=null`; badge "QUẢN TRỊ CRM"; `source=INACTIVE/<target> archived=true target=ACTIVE link=APPROVED`; `openBtn=0`; consoleErrors=0 | Pass |
| 5 | `CFO` mobile `390×844` mở `/apps/workflow`; mở mobile nav; duyệt `CREDIT_LIMIT_CHANGE` | Overflow 0; 1 `<h1>`; touch ≥40; inbox-only; mobile nav badge `#core-mobile-nav-role-badge` vi/en ("Giám đốc tài chính"/"Chief Financial Officer"), đóng bằng Escape; duyệt → `credit_limit=3000000` | inbox `touch=44/bad=0`; nav badge vi "GIÁM ĐỐC TÀI CHÍNH"/en "CHIEF FINANCIAL OFFICER", `touch=57/bad=0`, `panelOpen=false`; drawer `touch=54/bad=0`; `credit_limit=3000000 pending=null link=APPROVED`; `overflow=0 h1=1 rawKey=[] emoji=[]`; consoleErrors=0 | Pass |
| 6 | `CRM_ADMIN` mobile `390×844` mở `/apps/workflow`; mở mobile nav (vi→en→vi); mở task `CUSTOMER_MERGE` → Từ chối có lý do | Overflow 0; 1 `<h1>`; touch ≥40; nav badge vi "Quản trị CRM"/en "CRM Administrator"; reject → source `ACTIVE` tách riêng, `merged_into=null`, `archived=null`, link `REJECTED` | `tabs=[inbox] alert=null touch=32/bad=0`; nav badge vi/en đúng, `touch=45/bad=0`; drawer `touch=42/bad=0`; `source=ACTIVE merged_into=null archived=null link=REJECTED`; `openBtn=0`; consoleErrors=0 | Pass |
| 7 | API boundary role holder (PostgreSQL/Redis thật) | `CFO`/`CRM_ADMIN` vẫn 403 `IAM_PERMISSION_DENIED_FUNCTIONAL` cho definitions/instances/form/forms/iam users/iam roles; inbox 200; 5 role nghiệp vụ chỉ có `workflow:task:action`; admin 5/5 200 | `perm.boundary.cfo.*` 5/5 403 + inbox 200; `perm.boundary.crmadmin.*` 5/5 403 + inbox 200; `perm.boundary.admin.*` 5/5 200; `role-holders-no-admin-workflow-perms=true` | Pass |

**Bằng chứng** (Hình 131–146)

![Hình 131 — R-07 — CFO mở workflow inbox desktop: chỉ tab inbox, chỉ gọi inbox, 0 banner lỗi, role badge "Giám đốc tài chính"](evidence/qa-2026-12-23-r5/r5-01-cfo-workflow-inbox-credit-limit-desktop.png)

*Hình 131 — R-07 — CFO mở workflow inbox desktop: chỉ tab inbox, chỉ gọi inbox, 0 banner lỗi, role badge "Giám đốc tài chính".*

![Hình 132 — R-07 — CFO mở drawer task CREDIT_LIMIT_CHANGE: nút Đồng ý/Từ chối, không gọi definitions/instances/{id}](evidence/qa-2026-12-23-r5/r5-02-cfo-workflow-task-drawer-credit-limit-desktop.png)

*Hình 132 — R-07 — CFO mở drawer task CREDIT_LIMIT_CHANGE: nút Đồng ý/Từ chối, không gọi definitions/instances/{id}.*

![Hình 133 — R-07 — CFO duyệt credit limit desktop: task rời inbox, success banner, credit_limit=5000000](evidence/qa-2026-12-23-r5/r5-03-cfo-workflow-inbox-after-credit-limit-approve-desktop.png)

*Hình 133 — R-07 — CFO duyệt credit limit desktop: task rời inbox, success banner, credit_limit=5000000.*

![Hình 134 — R-07 — CFO reject thiếu lý do: banner dịch "Từ chối phải có lý do.", không gọi API action](evidence/qa-2026-12-23-r5/r5-04-cfo-workflow-task-reject-validation-desktop.png)

*Hình 134 — R-07 — CFO reject thiếu lý do: banner dịch "Từ chối phải có lý do.", không gọi API action.*

![Hình 135 — R-07 — CFO từ chối credit limit desktop: task rời inbox, credit_limit giữ 0, link REJECTED](evidence/qa-2026-12-23-r5/r5-05-cfo-workflow-inbox-after-credit-limit-reject-desktop.png)

*Hình 135 — R-07 — CFO từ chối credit limit desktop: task rời inbox, credit_limit giữ 0, link REJECTED.*

![Hình 136 — R-07 — CRM_ADMIN mở workflow inbox desktop: task CUSTOMER_MERGE, role badge "Quản trị CRM" (không raw CRM_ADMIN)](evidence/qa-2026-12-23-r5/r5-06-crmadmin-workflow-inbox-merge-desktop.png)

*Hình 136 — R-07 — CRM_ADMIN mở workflow inbox desktop: task CUSTOMER_MERGE, role badge "Quản trị CRM" (không raw CRM_ADMIN).*

![Hình 137 — R-07 — CRM_ADMIN mở drawer task CUSTOMER_MERGE: nút Đồng ý/Từ chối](evidence/qa-2026-12-23-r5/r5-07-crmadmin-workflow-task-drawer-merge-desktop.png)

*Hình 137 — R-07 — CRM_ADMIN mở drawer task CUSTOMER_MERGE: nút Đồng ý/Từ chối.*

![Hình 138 — R-07 — CRM_ADMIN duyệt merge desktop: task rời inbox, source INACTIVE merged vào target ACTIVE](evidence/qa-2026-12-23-r5/r5-08-crmadmin-workflow-inbox-after-merge-approve-desktop.png)

*Hình 138 — R-07 — CRM_ADMIN duyệt merge desktop: task rời inbox, source INACTIVE merged vào target ACTIVE.*

![Hình 139 — R-07 — Mobile 390×844: CFO mở workflow inbox, chỉ tab inbox, overflow 0, 1 h1, touch ≥40](evidence/qa-2026-12-23-r5/r5-09-mobile-cfo-workflow-inbox-credit-limit.png)

*Hình 139 — R-07 — Mobile 390×844: CFO mở workflow inbox, chỉ tab inbox, overflow 0, 1 h1, touch ≥40.*

![Hình 140 — R-07 — Mobile 390×844: mobile nav drawer CFO (en) badge "Chief Financial Officer", overflow 0, touch ≥40](evidence/qa-2026-12-23-r5/r5-10-mobile-cfo-nav-role-badge-en.png)

*Hình 140 — R-07 — Mobile 390×844: mobile nav drawer CFO (en) badge "Chief Financial Officer", overflow 0, touch ≥40.*

![Hình 141 — R-07 — Mobile 390×844: CFO mở drawer task CREDIT_LIMIT_CHANGE, nút Đồng ý/Từ chối, overflow 0, touch ≥40](evidence/qa-2026-12-23-r5/r5-11-mobile-cfo-workflow-task-drawer-credit-limit.png)

*Hình 141 — R-07 — Mobile 390×844: CFO mở drawer task CREDIT_LIMIT_CHANGE, nút Đồng ý/Từ chối, overflow 0, touch ≥40.*

![Hình 142 — R-07 — Mobile 390×844: CFO duyệt credit limit mobile: task rời inbox, credit_limit=3000000, 0 console.error](evidence/qa-2026-12-23-r5/r5-12-mobile-cfo-workflow-inbox-after-credit-limit-approve.png)

*Hình 142 — R-07 — Mobile 390×844: CFO duyệt credit limit mobile: task rời inbox, credit_limit=3000000, 0 console.error.*

![Hình 143 — R-07 — Mobile 390×844: CRM_ADMIN mở workflow inbox merge, chỉ tab inbox, overflow 0, touch ≥40](evidence/qa-2026-12-23-r5/r5-13-mobile-crmadmin-workflow-inbox-merge.png)

*Hình 143 — R-07 — Mobile 390×844: CRM_ADMIN mở workflow inbox merge, chỉ tab inbox, overflow 0, touch ≥40.*

![Hình 144 — R-07 — Mobile 390×844: mobile nav drawer CRM_ADMIN (en) badge "CRM Administrator", overflow 0, touch ≥40](evidence/qa-2026-12-23-r5/r5-14-mobile-crmadmin-nav-role-badge-en.png)

*Hình 144 — R-07 — Mobile 390×844: mobile nav drawer CRM_ADMIN (en) badge "CRM Administrator", overflow 0, touch ≥40.*

![Hình 145 — R-07 — Mobile 390×844: CRM_ADMIN mở drawer task CUSTOMER_MERGE, nhập lý do từ chối](evidence/qa-2026-12-23-r5/r5-15-mobile-crmadmin-workflow-task-drawer-merge.png)

*Hình 145 — R-07 — Mobile 390×844: CRM_ADMIN mở drawer task CUSTOMER_MERGE, nhập lý do từ chối.*

![Hình 146 — R-07 — Mobile 390×844: CRM_ADMIN từ chối merge: task rời inbox, source ACTIVE tách riêng, link REJECTED](evidence/qa-2026-12-23-r5/r5-16-mobile-crmadmin-workflow-inbox-after-merge-reject.png)

*Hình 146 — R-07 — Mobile 390×844: CRM_ADMIN từ chối merge: task rời inbox, source ACTIVE tách riêng, link REJECTED.*

#### R-08 — Nhãn role i18n (`BUG-831`) & admin workflow 5 tab

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | 5 role có dấu `_` (`CRM_ADMIN`, `BRANCH_MANAGER`, `SALES_MANAGER`, `AR_ACCOUNTANT`, `TENANT_ADMIN`) kiểm TopBar desktop vi/en; `TENANT_ADMIN` kiểm `/apps/workflow` đủ 5 tab + flows/builder/runs/reports |
| Tiền điều kiện | Baseline `71fb4c78`, web image `a11a8a7c188c`; 17 key `ROLE_*` vi/en host+mobile; bundle served chứa `core-topbar-role-badge`/`core-mobile-nav-role-badge`/`RoleLabelPipe` (`chunk-CMWeJaur.js`) |
| AC liên quan | AC-19, AC-20, AC-21, AC-30, AC-32, AC-33 |
| Kết quả | **Pass** (`BUG-831` Verified; 0 raw key/emoji/console.error) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `CRM_ADMIN` desktop `/settings/apps/crm/home`: đọc `#core-topbar-role-badge`; mở user menu chuyển en → vi | Badge vi "Quản trị CRM" (không raw `CRM_ADMIN`), en "CRM Administrator"; overflow 0; 1 `<h1>`; 0 raw key/emoji/console | vi "QUẢN TRỊ CRM" → en "CRM ADMINISTRATOR" → vi "QUẢN TRỊ CRM"; `overflow=0 h1=1 rawKey=[] emoji=[]`; consoleErrors=0 | Pass |
| 2 | `BRANCH_MANAGER`, `SALES_MANAGER`, `AR_ACCOUNTANT`, `TENANT_ADMIN` desktop: vi → en → vi | Nhãn vi/en tương ứng "Giám đốc chi nhánh"/"Branch Manager", "Trưởng nhóm kinh doanh"/"Sales Manager", "Kế toán công nợ"/"AR Accountant", "Quản trị viên khách thuê"/"Tenant Administrator"; layout sạch | 4/4 role badge vi/en khớp; overflow 0; h1 1; rawKey/emoji 0; consoleErrors=0 | Pass |
| 3 | Mobile nav drawer `CRM_ADMIN`/`CFO` vi→en→vi (chi tiết R-07 bước 5–6) | Badge `#core-mobile-nav-role-badge` localized vi/en; overflow 0; touch ≥40; đóng Escape | "Quản trị CRM"/"CRM Administrator" + "Giám đốc tài chính"/"Chief Financial Officer"; overflow 0; touch 45/0 bad; panel closed | Pass |
| 4 | `TENANT_ADMIN` mở `/apps/workflow`: 5 tab; chuyển Flows → Runs (mở run) → Builder → Reports | 5 tab inbox/flows/builder/runs/reports; admin gọi đủ definitions/instances/iam users/iam roles/form forms 200; flows có dữ liệu; runs mở progress; builder canvas + save; reports metrics; 0 banner/console | `tabs=[inbox,flows,builder,runs,reports]`; `adminCalls` 5 endpoint 200; flows 9 edit; runs 100 + `runDetail=true`; builder canvas 2/save 1; reports text 483; alert=null; consoleErrors=0; overflow=0 h1=1 | Pass |

**Bằng chứng** (Hình 147–154)

![Hình 147 — R-08 — Desktop TopBar BRANCH_MANAGER: badge "Giám đốc chi nhánh" (vi), 0 raw key/emoji](evidence/qa-2026-12-23-r5/r5-17-branchmgr-topbar-role-vi-desktop.png)

*Hình 147 — R-08 — Desktop TopBar BRANCH_MANAGER: badge "Giám đốc chi nhánh" (vi), 0 raw key/emoji.*

![Hình 148 — R-08 — Desktop TopBar AR_ACCOUNTANT: badge "Kế toán công nợ" (vi), 0 raw key/emoji](evidence/qa-2026-12-23-r5/r5-18-ar-accountant-topbar-role-vi-desktop.png)

*Hình 148 — R-08 — Desktop TopBar AR_ACCOUNTANT: badge "Kế toán công nợ" (vi), 0 raw key/emoji.*

![Hình 149 — R-08 — Desktop TopBar CRM_ADMIN (en): badge "CRM Administrator" sau chuyển ngôn ngữ qua user menu](evidence/qa-2026-12-23-r5/r5-19-crmadmin-topbar-role-en-desktop.png)

*Hình 149 — R-08 — Desktop TopBar CRM_ADMIN (en): badge "CRM Administrator" sau chuyển ngôn ngữ qua user menu.*

![Hình 150 — R-08 — Admin TENANT_ADMIN mở workflow inbox: đủ 5 tab, 0 banner lỗi, 0 console.error](evidence/qa-2026-12-23-r5/r5-20-admin-workflow-inbox-5tabs-desktop.png)

*Hình 150 — R-08 — Admin TENANT_ADMIN mở workflow inbox: đủ 5 tab, 0 banner lỗi, 0 console.error.*

![Hình 151 — R-08 — Admin workflow tab Flows: danh sách 9 definition + nút Edit, 0 lỗi](evidence/qa-2026-12-23-r5/r5-21-admin-workflow-flows-desktop.png)

*Hình 151 — R-08 — Admin workflow tab Flows: danh sách 9 definition + nút Edit, 0 lỗi.*

![Hình 152 — R-08 — Admin workflow tab Runs: danh sách instance + mở run có progress/timeline, 0 lỗi](evidence/qa-2026-12-23-r5/r5-22-admin-workflow-runs-desktop.png)

*Hình 152 — R-08 — Admin workflow tab Runs: danh sách instance + mở run có progress/timeline, 0 lỗi.*

![Hình 153 — R-08 — Admin workflow tab Builder: canvas + form node + nút lưu, 0 lỗi](evidence/qa-2026-12-23-r5/r5-23-admin-workflow-builder-desktop.png)

*Hình 153 — R-08 — Admin workflow tab Builder: canvas + form node + nút lưu, 0 lỗi.*

![Hình 154 — R-08 — Admin workflow tab Reports: metrics/report render, 0 lỗi](evidence/qa-2026-12-23-r5/r5-24-admin-workflow-reports-desktop.png)

*Hình 154 — R-08 — Admin workflow tab Reports: metrics/report render, 0 lỗi.*

#### R-09 — Regression `BUG-827`/`BUG-828`/`BUG-829`, CRM UI & cache

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `CFO`, `BRANCH_MANAGER`, `TENANT_ADMIN`, `AUDITOR`; order/contract/RMA drawer approvals; Leads/Customer 360; cache fresh/warm/old-token/persistent |
| Tiền điều kiện | Baseline `71fb4c78`, image web `a11a8a7c188c`/backend `552c856d2e11`, token `c7c511cb9cb9192e`; fixture additive r5 order/contract/RMA; host dist rebuild |
| AC liên quan | AC-01, AC-03, AC-05, AC-08, AC-10, AC-12, AC-14, AC-17, AC-20, AC-30, AC-33 |
| Kết quả | **Pass** (0 `console.error`; cache 5/5) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | API regression r5 (PostgreSQL/Redis thật) | Login/perm/SQL/workflow/bug829/fallback/regression đạt | `api-r5.mjs` **123/123 Pass**: login 11, perm/boundary 34, SQL `listUsersByRole` 5, workflow 33, `bug829` 6, fallback 8, regression 7, fixture/ui-fixture 19 | Pass |
| 2 | `CFO` mở drawer đơn `SO-0004x` tab Phê duyệt → Duyệt → mở lại | Panel + nút Duyệt/Từ chối; duyệt → `CONFIRMED`/`ĐÃ XÁC NHẬN`, `approval_task_id=null`, nút duyệt biến mất; overflow 0/1 h1/0 raw key/console | `panel=1 approveBtn=1 rejectBtn=1 unavailable=0`; approve → `CONFIRMED`, `approval_task_id=null`; final `ĐÃ XÁC NHẬN approveBtn=0 idle=1`; consoleErrors=0 | Pass |
| 3 | `CFO` mở drawer Hợp đồng chờ duyệt → Duyệt dialog → mở lại | Dialog `unavailable=0 submitBtn=1`; duyệt → `ACTIVE`/`ĐANG HIỆU LỰC`, `approval_task_id=null`; 0 console | `status="CHỜ DUYỆT"`; dialog `unavailable=0 submitBtn=1`; `ACTIVE`, `approval_task_id=null`; final `ĐANG HIỆU LỰC approveBtn=0`; consoleErrors=0 | Pass |
| 4 | `BRANCH_MANAGER` mở drawer RMA chờ duyệt → Duyệt dialog → mở lại | Dialog khả dụng; duyệt → `APPROVED_WAIT_INVENTORY`/`CHỜ NHẬP KHO`, `approval_task_id=null`; 0 console | `status="CHỜ DUYỆT"`; dialog `unavailable=0 submitBtn=1`; `APPROVED_WAIT_INVENTORY`, `approval_task_id=null`; final `CHỜ NHẬP KHO approveBtn=0`; consoleErrors=0 | Pass |
| 5 | Admin Leads `?size=20`; Customer 360 `ACC-S14-003`; Auditor Leads `?status=NEW`; mobile Leads `?status=NEW&size=20` | Leads 20 dòng, 1 h1, footer visible, overflow 0, 0 raw key; Customer 360 4 KPI + 5 rổ; auditor 62 dòng readonly; mobile 20 dòng/footer visible/overflow 0/touch ≥40; 0 console | `rows=20 h1=1 footerVisible=true overflow=0 rawKey=[] createBtn=1`; `kpi=4 buckets=[true×5]`; `rows=62 createBtn=0`; mobile `rows=20 footerVisible=true overflow=0 touch=96/bad=0`; consoleErrors=0 | Pass |
| 6 | Static served==local; cache browser fresh/warm/old-token/persistent | `static-check-r5` 67/67; cache 5/5; token/meta/styles `?v=`; asset 304 no-cache; root immutable; old-token 200 no-cache; persistent render, 0 console | static **67/67**; `cache-check-r5` **5/5**: fresh contracts meta `c7c511cb9cb9192e`, warm orders 304 no-cache, old-token 200 len 126867 no-cache, persistent orders `?size=20` DCL 98ms/load 100ms token khớp, consoleErrors=0 | Pass |
| 7 | OBS-03 → `BUG-832` (ghi chú): cache fresh receivables lần đầu | Ghi nhận riêng, không che | Fail 1/5 (`consoleErrors=1`, HTTP 500 `aging/customers`) → §5 `BUG-832`; chạy lại route sạch `contracts`/`orders` 5/5 | Pass (cache mechanics; `BUG-832` Medium Open-Deferred riêng) |

**Bằng chứng** (Hình 155–167)

![Hình 155 — R-09 — Regression BUG-828: CFO mở drawer đơn chờ duyệt (panel + Duyệt/Từ chối, unavailable=0)](evidence/qa-2026-12-23-r5/r5-25-cfo-order-pending-approval-desktop.png)

*Hình 155 — R-09 — Regression BUG-828: CFO mở drawer đơn chờ duyệt (panel + Duyệt/Từ chối, unavailable=0).*

![Hình 156 — R-09 — Regression BUG-828: CFO duyệt đơn → ĐÃ XÁC NHẬN, nút duyệt biến mất](evidence/qa-2026-12-23-r5/r5-26-cfo-order-approved-desktop.png)

*Hình 156 — R-09 — Regression BUG-828: CFO duyệt đơn → ĐÃ XÁC NHẬN, nút duyệt biến mất.*

![Hình 157 — R-09 — Regression BUG-829: CFO mở drawer Hợp đồng chờ duyệt (CHỜ DUYỆT, Duyệt/Từ chối)](evidence/qa-2026-12-23-r5/r5-27-cfo-contract-pending-desktop.png)

*Hình 157 — R-09 — Regression BUG-829: CFO mở drawer Hợp đồng chờ duyệt (CHỜ DUYỆT, Duyệt/Từ chối).*

![Hình 158 — R-09 — Regression BUG-829: CFO duyệt Hợp đồng → ĐANG HIỆU LỰC, nút duyệt biến mất](evidence/qa-2026-12-23-r5/r5-28-cfo-contract-approved-desktop.png)

*Hình 158 — R-09 — Regression BUG-829: CFO duyệt Hợp đồng → ĐANG HIỆU LỰC, nút duyệt biến mất.*

![Hình 159 — R-09 — Regression BUG-829: BRANCH_MANAGER mở drawer RMA chờ duyệt (CHỜ DUYỆT, Duyệt/Từ chối)](evidence/qa-2026-12-23-r5/r5-29-branchmgr-rma-pending-desktop.png)

*Hình 159 — R-09 — Regression BUG-829: BRANCH_MANAGER mở drawer RMA chờ duyệt (CHỜ DUYỆT, Duyệt/Từ chối).*

![Hình 160 — R-09 — Regression BUG-829: BRANCH_MANAGER duyệt RMA → CHỜ NHẬP KHO, nút duyệt biến mất](evidence/qa-2026-12-23-r5/r5-30-branchmgr-rma-approved-desktop.png)

*Hình 160 — R-09 — Regression BUG-829: BRANCH_MANAGER duyệt RMA → CHỜ NHẬP KHO, nút duyệt biến mất.*

![Hình 161 — R-09 — Regression CRM: Admin Leads ?size=20 — 20 dòng, 1 h1, footer trong viewport, overflow 0](evidence/qa-2026-12-23-r5/r5-31-admin-leads-size20-desktop.png)

*Hình 161 — R-09 — Regression CRM: Admin Leads ?size=20 — 20 dòng, 1 h1, footer trong viewport, overflow 0.*

![Hình 162 — R-09 — Regression CRM: Customer 360 ACC-S14-003 overview — 4 KPI, 5 rổ tuổi nợ, 0 raw key](evidence/qa-2026-12-23-r5/r5-32-admin-customer360-a3-overview-desktop.png)

*Hình 162 — R-09 — Regression CRM: Customer 360 ACC-S14-003 overview — 4 KPI, 5 rổ tuổi nợ, 0 raw key.*

![Hình 163 — R-09 — Regression CRM: AUDITOR mở Leads ?status=NEW — 62 dòng, không nút tạo, 0 console.error](evidence/qa-2026-12-23-r5/r5-33-auditor-leads-status-new-desktop.png)

*Hình 163 — R-09 — Regression CRM: AUDITOR mở Leads ?status=NEW — 62 dòng, không nút tạo, 0 console.error.*

![Hình 164 — R-09 — Regression mobile 390×844: Admin Leads ?status=NEW&size=20 — 20 dòng, footer hiển thị, touch 96/0 bad](evidence/qa-2026-12-23-r5/r5-34-mobile-leads-status-new-size20.png)

*Hình 164 — R-09 — Regression mobile 390×844: Admin Leads ?status=NEW&size=20 — 20 dòng, footer hiển thị, touch 96/0 bad.*

![Hình 165 — R-09 — Cache fresh: /settings/apps/crm/contracts — meta build token, styles.css?v=token, 0 console.error](evidence/qa-2026-12-23-r5/r5-35-cache-fresh-contracts.png)

*Hình 165 — R-09 — Cache fresh: /settings/apps/crm/contracts — meta build token, styles.css?v=token, 0 console.error.*

![Hình 166 — R-09 — Cache warm reload + /settings/apps/crm/orders — asset CRM 304 no-cache, root hashed immutable](evidence/qa-2026-12-23-r5/r5-36-cache-warm-orders.png)

*Hình 166 — R-09 — Cache warm reload + /settings/apps/crm/orders — asset CRM 304 no-cache, root hashed immutable.*

![Hình 167 — R-09 — Cache persistent profile reopen: /settings/apps/crm/orders?size=20 — render, token khớp, 0 console.error](evidence/qa-2026-12-23-r5/r5-37-cache-persistent-orders-size20.png)

*Hình 167 — R-09 — Cache persistent profile reopen: /settings/apps/crm/orders?size=20 — render, token khớp, 0 console.error.*

### 4.18. Retest vòng 6 — `TASK-820` (`BUG-833` `IR-07`, `BUG-834` `IR-08`), baseline `aaeca824`

> Lượt retest vòng 6 (baseline HEAD `aaeca824`, branch `docs/sprint-14-tr-1-6-closure`, image backend `32e393e3c814` / web `e478fb3fdb43`, token served `c7c511cb9cb9192e`, PostgreSQL 16 + Redis 7 thật giữ volume) chạy 3 flow R-10…R-12; F-01…F-10/4.11–4.17/R-01…R-09 giữ bằng chứng lịch sử. Script QA tạm: `.tmp/qa-s14-r6/{static-check-r6.mjs,api-r6.mjs,fixtures-r6.mjs,browser-r6.mjs,cache-check-r6.mjs,probe-ar-drift.mjs,evidence-md5.mjs}`; kết quả JSON trong evidence r6 `08_testing/evidence/qa-2026-12-28-r6/results-*.json` (bản thô + log `.tmp/qa-s14-r6/logs/`; không chứa token/mật khẩu/JWT). **Verdict r6: FAIL — QA không sign-off** (`BUG-833`/`BUG-834` Verified; `BUG-838` High mới + `BUG-839` Medium mới).

#### R-10 — Workflow inbox `scope` & UI ẩn "Tất cả" (`BUG-834`/`IR-08`)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN` (`qa-s14-admin`), `admin2`, `CFO`, `CRM_ADMIN`, `SALES_MANAGER`, `BRANCH_MANAGER`, `AR_ACCOUNTANT`; API inbox scope ALL/MINE/CANDIDATE/invalid; browser desktop `1440×1000` + mobile `390×844` `/apps/workflow` |
| Tiền điều kiện | Baseline `aaeca824`; image backend `32e393e3c814` / web `e478fb3fdb43`; token `c7c511cb9cb9192e`; tenant `qa-s14-crm` 31 task PENDING/IN_PROGRESS; fixture additive r6 (§0.3) |
| AC liên quan | AC-01, AC-20, AC-21, AC-30, AC-32, AC-33 |
| Kết quả | **Fail một phần** — server scope gate + UI role holder/admin Pass; `AR_ACCOUNTANT` live `scope=ALL` 200 do permission drift global role → `BUG-838` High; UI 403 `WORKFLOW_SCOPE_FORBIDDEN` generic/không fallback → `BUG-839` Medium |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | API `scope=ALL`: CFO/CRM_ADMIN/SALES_MANAGER/BRANCH_MANAGER + admin/admin2; invalid `scope=NOT_A_SCOPE`; MINE/CANDIDATE/default/blank; so SQL; no-auth; salesrep | 4 role holder 403 `WORKFLOW_SCOPE_FORBIDDEN` params `scope=ALL`, `required_permission=workflow:instance:read`, errors field `scope`; invalid 400 `WORKFLOW_SCOPE_INVALID`; MINE/CANDIDATE đúng SQL không rò; admin/admin2 200 31=SQL; no-auth 401; salesrep 403 | `cfo/crmadmin/salesmgr/branchmgr` 403 đúng params/errors; `NOT_A_SCOPE` 400 `WORKFLOW_SCOPE_INVALID` `params.scope=NOT_A_SCOPE`; `MINE` CFO 17/CRM_ADMIN 7/admin 4 = SQL, no leak; `CANDIDATE` 17/7/4; default/blank=17; admin/admin2 ALL 200 31=SQL 31, thấy task CFO+CRM_ADMIN; no-auth 401; salesrep 403; **AR_ACCOUNTANT ALL 200 31 item** (do 30 quyền — `BUG-838`) | **Fail** (phần AR) |
| 2 | Browser desktop `1440×1000` + mobile `390×844`: CFO/CRM_ADMIN `/apps/workflow` | Chỉ tab inbox; không `#workflow-screen-btn-4` "Tất cả"; có `#workflow-screen-btn-3` "Của tôi"; chỉ gọi `GET /workflow/tasks/inbox?scope=MINE`; 0 request scope=ALL/admin/4xx; 0 console/pageerror; 0 banner; 1 `<h1>`; overflow 0; touch ≥40; 0 raw key/emoji | Mọi check `R10.cfo.*`/`R10.crmadmin.*` desktop+mobile Pass; `tabs=["workflow-screen-tab-inbox"]`, `btn4=false`, `btn3="Của tôi"`, `requests=["GET /api/v1/workflow/tasks/inbox?scope=MINE"]`, `adminCalls=[]`, `bad=[]`, `consoleErrors=0 pageErrors=0`, `overflow=0 h1=1 rawKey=[] emoji=[]`, touch 32/0 (CRM_ADMIN mobile) và 45/0 (CFO mobile) bad; badge vai trò i18n "Giám đốc tài chính"/"Quản trị CRM" | Pass |
| 3 | Browser admin `TENANT_ADMIN` `/apps/workflow` desktop+mobile: 5 tab; mặc định MINE không thấy task người khác; bấm `#workflow-screen-btn-4` "Tất cả" | Có `#workflow-screen-btn-3`+`#workflow-screen-btn-4` + 5 tab; MINE không chứa task CFO/CRM_ADMIN; click → `GET /workflow/tasks/inbox?scope=ALL` 200; thấy task CFO+CRM_ADMIN; 0 lỗi | `tabs=[inbox,flows,builder,runs,reports] btn3=true btn4=true`; MINE cfoTask=0 crmTask=0; click ALL 200, cfoTask=1 crmTask=1, `alert=null`, overflow 0/rawKey=[]; mobile touch 88/0 bad; 0 console/4xx | Pass |
| 4 | Mock 403 `WORKFLOW_SCOPE_FORBIDDEN` (role holder vi + admin fallback): click "Tất cả" | Banner i18n `WORKFLOW_SCOPE_FORBIDDEN` "Bạn không có quyền xem toàn bộ công việc."; reset scope MINE + reload inbox; 0 raw key/app console.error | Banner generic "Không tải được hộp thư việc." (`PLUGIN_WORKFLOW_ERROR_INBOX`); `allResp=403`, `mineBefore=1`, `mineAfter=1` (không reload MINE); `translated-no-raw` Pass; 0 raw key/app console | **Fail** (`BUG-839`) |

**Bằng chứng R-10** (Hình 168–179, 184, 186)

![Hình 168 — R-10 — Admin TENANT_ADMIN /apps/workflow desktop: 5 tab, nút "Tất cả" (#workflow-screen-btn-4) + bảng task sau khi gọi scope=ALL 200, 0 lỗi](evidence/qa-2026-12-28-r6/r6-01-admin-workflow-inbox-all-desktop.png)

*Hình 168 — R-10 — Admin TENANT_ADMIN /apps/workflow desktop: 5 tab, nút "Tất cả" (#workflow-screen-btn-4) + bảng task sau khi gọi scope=ALL 200, 0 lỗi.*

![Hình 169 — R-10 — Admin TENANT_ADMIN /apps/workflow mobile 390×844: 5 tab, "Tất cả" hiển thị, scope=ALL 200, overflow 0, touch ≥40](evidence/qa-2026-12-28-r6/r6-02-admin-workflow-inbox-all-mobile.png)

*Hình 169 — R-10 — Admin TENANT_ADMIN /apps/workflow mobile 390×844: 5 tab, "Tất cả" hiển thị, scope=ALL 200, overflow 0, touch ≥40.*

![Hình 170 — R-10 — CRM_ADMIN mobile 390×844: chỉ tab inbox, không nút "Tất cả", chỉ gọi scope=MINE, 0 lỗi](evidence/qa-2026-12-28-r6/r6-03-crmadmin-workflow-inbox-mobile.png)

*Hình 170 — R-10 — CRM_ADMIN mobile 390×844: chỉ tab inbox, không nút "Tất cả", chỉ gọi scope=MINE, 0 lỗi.*

![Hình 171 — R-10 — CRM_ADMIN desktop: chỉ tab inbox, không nút "Tất cả", chỉ gọi inbox?scope=MINE, badge "Quản trị CRM"](evidence/qa-2026-12-28-r6/r6-04-crmadmin-workflow-inbox-desktop.png)

*Hình 171 — R-10 — CRM_ADMIN desktop: chỉ tab inbox, không nút "Tất cả", chỉ gọi inbox?scope=MINE, badge "Quản trị CRM".*

![Hình 172 — R-10/R-11 — CRM_ADMIN mở drawer task CUSTOMER_MERGE: nút Đồng ý/Từ chối, không gọi endpoint admin](evidence/qa-2026-12-28-r6/r6-05-crmadmin-workflow-task-drawer-desktop.png)

*Hình 172 — R-10/R-11 — CRM_ADMIN mở drawer task CUSTOMER_MERGE: nút Đồng ý/Từ chối, không gọi endpoint admin.*

![Hình 173 — R-10/R-11 — CRM_ADMIN duyệt merge: task rời inbox, source INACTIVE merged vào target ACTIVE, payload không actor_user_id](evidence/qa-2026-12-28-r6/r6-06-crmadmin-workflow-inbox-after-approve-desktop.png)

*Hình 173 — R-10/R-11 — CRM_ADMIN duyệt merge: task rời inbox, source INACTIVE merged vào target ACTIVE, payload không actor_user_id.*

![Hình 174 — R-10 — CFO desktop: chỉ tab inbox, không nút "Tất cả", chỉ gọi inbox?scope=MINE, 0 banner lỗi](evidence/qa-2026-12-28-r6/r6-07-cfo-workflow-inbox-desktop.png)

*Hình 174 — R-10 — CFO desktop: chỉ tab inbox, không nút "Tất cả", chỉ gọi inbox?scope=MINE, 0 banner lỗi.*

![Hình 175 — R-10/R-11 — CFO mở drawer task CREDIT_LIMIT_CHANGE: nút Đồng ý/Từ chối](evidence/qa-2026-12-28-r6/r6-08-cfo-workflow-task-drawer-desktop.png)

*Hình 175 — R-10/R-11 — CFO mở drawer task CREDIT_LIMIT_CHANGE: nút Đồng ý/Từ chối.*

![Hình 176 — R-10/R-11 — CFO duyệt credit-limit desktop: task rời inbox, credit_limit=5000000, link APPROVED](evidence/qa-2026-12-28-r6/r6-09-cfo-workflow-inbox-after-approve-desktop.png)

*Hình 176 — R-10/R-11 — CFO duyệt credit-limit desktop: task rời inbox, credit_limit=5000000, link APPROVED.*

![Hình 177 — R-10 — CFO mobile 390×844: chỉ tab inbox, không nút "Tất cả", chỉ gọi scope=MINE, overflow 0, touch ≥40](evidence/qa-2026-12-28-r6/r6-10-cfo-workflow-inbox-mobile.png)

*Hình 177 — R-10 — CFO mobile 390×844: chỉ tab inbox, không nút "Tất cả", chỉ gọi scope=MINE, overflow 0, touch ≥40.*

![Hình 178 — R-10/R-11 — CFO mobile: drawer task CREDIT_LIMIT_CHANGE với nút Đồng ý/Từ chối, touch ≥40](evidence/qa-2026-12-28-r6/r6-11-cfo-workflow-task-drawer-mobile.png)

*Hình 178 — R-10/R-11 — CFO mobile: drawer task CREDIT_LIMIT_CHANGE với nút Đồng ý/Từ chối, touch ≥40.*

![Hình 179 — R-10/R-11 — CFO mobile duyệt credit-limit: task rời inbox, credit_limit=3000000, 0 console.error](evidence/qa-2026-12-28-r6/r6-12-cfo-workflow-inbox-after-approve-mobile.png)

*Hình 179 — R-10/R-11 — CFO mobile duyệt credit-limit: task rời inbox, credit_limit=3000000, 0 console.error.*

![Hình 184 — R-10/R-12 — Mock 403 WORKFLOW_SCOPE_FORBIDDEN (vi): banner dịch generic "Không tải được hộp thư việc." (không raw key) thay vì "Bạn không có quyền xem toàn bộ công việc." — BUG-839](evidence/qa-2026-12-28-r6/r6-17-i18n-vi-scope-forbidden-mock.png)

*Hình 184 — R-10/R-12 — Mock 403 WORKFLOW_SCOPE_FORBIDDEN (vi): banner dịch generic "Không tải được hộp thư việc." (không raw key) thay vì "Bạn không có quyền xem toàn bộ công việc." — BUG-839.*

![Hình 186 — R-10/R-12 — Mock 403 scope=ALL trên admin: allResp=403, mineBefore=1/mineAfter=1 (không reset MINE/reload), banner generic — BUG-839](evidence/qa-2026-12-28-r6/r6-19-i18n-scope-forbidden-fallback-mock.png)

*Hình 186 — R-10/R-12 — Mock 403 scope=ALL trên admin: allResp=403, mineBefore=1/mineAfter=1 (không reset MINE/reload), banner generic — BUG-839.*


#### R-11 — Actor binding `BUG-833`/`IR-07`, payload UI & CRM order drawer

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `CFO`, `CRM_ADMIN`, `admin`, `admin2`; API spoof/non-assignee/reassign/claim/validation; UI workflow desktop+mobile; order drawer CFO duyệt/từ chối |
| Tiền điều kiện | Baseline `aaeca824`; image backend `32e393e3c814` / web `e478fb3fdb43`; fixture additive r6 (§0.3); backend PG16/Redis7 thật DB/Redis riêng `_qa6_crm` `/10`, `_qa6_wf` `/9` |
| AC liên quan | AC-08, AC-10, AC-21, AC-30 |
| Kết quả | **Pass** (`BUG-833` Verified; 0 `console.error`; 0 raw key) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | API spoof actor (CFO gửi actor admin/crmadmin/admin2; CRM_ADMIN gửi actor CFO/admin; admin gửi actor CFO/crmadmin; admin2 REASSIGN actor CFO) | 403 `WORKFLOW_ACTOR_MISMATCH`, task không đổi `status`/`assignees`/`action_votes`/event | 8/8 spoof → 403 `WORKFLOW_ACTOR_MISMATCH` (`errors[0].field=actor_user_id`); snapshot task T1 trước/sau: `PENDING|[...]|events=1|taskCount=125` y hệt; không thêm event | Pass |
| 2 | API non-assignee (CRM_ADMIN/admin/admin2/CFO với actor=self hoặc không actor) & `REASSIGN`/`CLAIM` | 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; `REASSIGN` non-assignee 403, thiếu target 400 `REASSIGN_TARGET_REQUIRED`; `CLAIM` assignee-only 403/candidate 200; `REASSIGN` assignee+target hợp lệ 200 | `ir07.non-assignee.*` 10+ check 403; `reassign-no-target` 400; `candidate-only-403`; `assignee-only-403`; `reassign.assignee-valid-200` 200 `IN_PROGRESS|assignees=[admin2]|candidates giữ`; `claim.candidate-valid-200` 200; task unchanged sau validation 400 | Pass |
| 3 | API đúng assignee duyệt không gửi `actor_user_id` / legacy actor=self; callback CRM | 200 `WORKFLOW_TASK_ACTION_SUCCESS`; callback đúng | CFO approve 200 `credit_limit=4000000`/`pending=null`/`link=APPROVED`; legacy tool 200; CRM_ADMIN merge 200 source `INACTIVE`/`merged_into=target`/`archived=true`; admin2 target sau reassign duyệt 200 `credit_limit=3500000`; no-auth 401; cross-tenant task 404 | Pass |
| 4 | Browser workflow role holder desktop+mobile duyệt task (CRM_ADMIN merge MGD desktop; CFO CLD desktop + CLM mobile) | POST `/workflow/tasks/{id}/actions` body chỉ `{action, comment}` (không `actor_user_id`); 200; task rời inbox; callback đúng; 0 console | 3 POST đều `keys=["action","comment"]`, `body={"action":"APPROVE","comment":""}`; HTTP 200; `openBtn=0`; CRM_ADMIN merge source INACTIVE/archived; CFO credit_limit 5.000.000 desktop / 3.000.000 mobile, pending null, link APPROVED; 0 console/4xx | Pass |
| 5 | Browser CFO order drawer desktop: pending → duyệt; pending → từ chối thiếu lý do → nhập lý do → từ chối | Panel duyệt, 0 unavailable; payload không `actor_user_id`; duyệt → CONFIRMED/`ĐÃ XÁC NHẬN`; reject thiếu lý do inline `Vui lòng nhập lý do từ chối.`/`aria-invalid=true`/0 POST; reject có lý do → DRAFT/`NHÁP`; 0 console | `R11.order.approve.*`: `body={"action":"APPROVE","comment":null}`, 200, final `CONFIRMED`/`ĐÃ XÁC NHẬN`, approveBtn=0; `R11.order.reject.*`: inline error + `aria-invalid=true` + 0 POST; payload `{"action":"REJECT","comment":"QA r6 từ chối ngoại lệ hạn mức"}`, 200, `DRAFT`/`NHÁP`, 0 console/4xx | Pass |
| 6 | i18n en mock 403 `WORKFLOW_ACTOR_MISMATCH` trong drawer workflow | Banner "You cannot act on behalf of another user."; 0 raw key; task vẫn PENDING; 0 app console.error | `R12.i18n.en.actor-mismatch.translated` Pass ("You cannot act on behalf of another user."), `task-still-pending=true`, 0 app console | Pass |
| 7 | Backend PG 16 + Redis 7 thật: targeted + regression | 0 Fail/Error/Skipped | `CrmWorkflowActorScopeIntegrationTest` **4/4**, `CrmQaRetestRound3IntegrationTest` **6/6**, `CrmWorkflowRoleUsersIntegrationTest` **3/3** = **13/13**; `WorkflowCrmContractsIntegrationTest` **8/8**; full CRM suite §6.1 | Pass |

**Bằng chứng R-11** (Hình 172–183, 185)

![Hình 180 — R-11 — CFO mở drawer đơn chờ duyệt desktop: panel Phê duyệt + nút Duyệt/Từ chối, unavailable=0](evidence/qa-2026-12-28-r6/r6-13-cfo-order-approval-pending-desktop.png)

*Hình 180 — R-11 — CFO mở drawer đơn chờ duyệt desktop: panel Phê duyệt + nút Duyệt/Từ chối, unavailable=0.*

![Hình 181 — R-11 — CFO duyệt đơn: payload không actor_user_id, 200, trạng thái ĐÃ XÁC NHẬN, nút duyệt biến mất](evidence/qa-2026-12-28-r6/r6-14-cfo-order-approved-desktop.png)

*Hình 181 — R-11 — CFO duyệt đơn: payload không actor_user_id, 200, trạng thái ĐÃ XÁC NHẬN, nút duyệt biến mất.*

![Hình 182 — R-11 — CFO từ chối đơn có lý do: payload REJECT không actor_user_id, 200, trạng thái NHÁP](evidence/qa-2026-12-28-r6/r6-15-cfo-order-rejected-desktop.png)

*Hình 182 — R-11 — CFO từ chối đơn có lý do: payload REJECT không actor_user_id, 200, trạng thái NHÁP.*

![Hình 185 — R-11/R-12 — Mock 403 WORKFLOW_ACTOR_MISMATCH (en): banner dịch "You cannot act on behalf of another user.", 0 raw key, task vẫn PENDING](evidence/qa-2026-12-28-r6/r6-18-i18n-en-actor-mismatch-mock.png)

*Hình 185 — R-11/R-12 — Mock 403 WORKFLOW_ACTOR_MISMATCH (en): banner dịch "You cannot act on behalf of another user.", 0 raw key, task vẫn PENDING.*


#### R-12 — i18n 403, regression CRM/workflow, static cache & warm/persistent

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN`, `CFO`, `CRM_ADMIN`; i18n vi/en mock; regression CRM lists + workflow admin/role holder; static served==local; cache fresh/warm/old-token/persistent |
| Tiền điều kiện | Baseline `aaeca824`, image backend `32e393e3c814` / web `e478fb3fdb43`, token `c7c511cb9cb9192e`; host dist rebuild exit 0; fixture additive r6 |
| AC liên quan | AC-10, AC-19, AC-21, AC-30, AC-32, AC-33 |
| Kết quả | **Pass phần regression/static/cache/i18n raw key; Fail 2 check i18n 403 thuộc `BUG-839`** |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | i18n vi mock 403 `WORKFLOW_SCOPE_FORBIDDEN`; en mock `WORKFLOW_ACTOR_MISMATCH`; dict vi/en host+workflow+crm | Không raw key; banner dịch thông điệp cụ thể; 0 app console.error | vi 403: `translated-no-raw` Pass nhưng `specific-message` Fail ("Không tải được hộp thư việc."), `fallback` Fail (`mineBefore=1`/`mineAfter=1`); en actor mismatch Pass; dict host vi/en 5060/5060 parity 0 lệch; workflow vi/en 5060/5060; crm 6657/6657; 3 key lỗi mới đúng giá trị hợp đồng | **Fail** (`BUG-839`; i18n dict Pass) |
| 2 | API regression: CRM sales-orders/accounts/leads; admin workflow instances/detail; boundary 5 endpoint × CFO/CRM_ADMIN/admin; settings restore | 200/403 đúng; role holder 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; admin 200; settings restore 200 | CRM lists 200 20 item; admin instances 200 100, detail 200 `WORKFLOW_INSTANCE_PROGRESS`; CFO/CRM_ADMIN × 5 endpoint 403; admin × 5 200; settings restore 200 | Pass |
| 3 | Browser regression admin: orders `?size=20`, customers `?size=20` | 20 dòng, 1 `<h1>`, footer visible, overflow 0, 0 raw key/console/4xx | `R12.regression.admin.orders`: rows=20 h1=1 footerVisible=true overflow=0 rawKey=[]; customers rows=20 overflow=0; consoleErrors=0; apiErrors=[] | Pass |
| 4 | Static: served vs image dist (index, 11 main.js, 11 styles, 4 i18n, root assets); token; headers; 404 module; SPA; old-cache/revalidate; host dist | 71/71; served==image 100%; token = sha256; no-cache/immutable; 404 không SPA; host main.js/i18n == image; host styles deviation `BUG-837` ghi nhận | `static-check-r6.mjs` **71/71**: served==image; token `c7c511cb9cb9192e` == sha256; host main.js 11/11 + i18n 4/4 match; host token `87d8c2df8df42cf7`, hostOnlySelectors=80/imageOnlySelectors=0 (`BUG-837` Low Deferred); 1 header no-cache/immutable; old-cache token cũ 200 md5 hiện hành no-cache; ETag cũ 200, current 304; 404 module 404 text/html 153B; SPA deep 200; bundle CRM 0 literal `actor_user_id`, workflow không assignment pattern; btn3/btn4/scope-forbidden literal + 3 i18n key có | Pass |
| 5 | Cache browser: fresh `/settings/apps/crm/customers?size=20`; warm reload + `/apps/workflow`; old-token fetch; persistent profile reopen `/apps/workflow` (bấm "Tất cả") | 6/6; meta token == served; styles `?v=token`; warm asset 304/no-cache; persistent render token khớp; 0 console | `cache-check-r6.mjs` **6/6**: fresh meta `c7c511cb9cb9192e`, link `/modules/crm/styles.css?v=c7c511cb9cb9192e`; warm reload + workflow bundle btn4=true; old-token styles 200 len 121959 no-cache + i18n new keys true; persistent workflow visible/token/meta/0 console; 3 ảnh | Pass |

**Bằng chứng R-12** (Hình 183, 187–189)

![Hình 183 — R-12 — Regression CRM: Admin mở /settings/apps/crm/orders?size=20 — 20 dòng, 1 h1, footer visible, overflow 0](evidence/qa-2026-12-28-r6/r6-16-regression-admin-orders-desktop.png)

*Hình 183 — R-12 — Regression CRM: Admin mở /settings/apps/crm/orders?size=20 — 20 dòng, 1 h1, footer visible, overflow 0.*

![Hình 187 — R-12 — Cache fresh: /settings/apps/crm/customers?size=20 — meta token c7c511cb9cb9192e, styles.css?v=token, 0 console.error](evidence/qa-2026-12-28-r6/r6-20-cache-fresh-customers.png)

*Hình 187 — R-12 — Cache fresh: /settings/apps/crm/customers?size=20 — meta token c7c511cb9cb9192e, styles.css?v=token, 0 console.error.*

![Hình 188 — R-12 — Cache warm reload + /apps/workflow: workflow bundle từ token hiện hành, admin thấy tab inbox + nút "Tất cả", 0 lỗi](evidence/qa-2026-12-28-r6/r6-21-cache-warm-workflow.png)

*Hình 188 — R-12 — Cache warm reload + /apps/workflow: workflow bundle từ token hiện hành, admin thấy tab inbox + nút "Tất cả", 0 lỗi.*

![Hình 189 — R-12 — Cache persistent profile reopen: /apps/workflow, bấm "Tất cả" → scope=ALL 200, 0 console.error](evidence/qa-2026-12-28-r6/r6-22-cache-persistent-workflow-all.png)

*Hình 189 — R-12 — Cache persistent profile reopen: /apps/workflow, bấm "Tất cả" → scope=ALL 200, 0 console.error.*


### 4.19. Retest vòng 7 — `TASK-821` (`BUG-838` High, `BUG-839` Medium), baseline `1a831c67`

> Lượt retest vòng 7 (baseline HEAD `1a831c67e7db6ae6f899603d99ca634c3085ad36`, branch `docs/sprint-14-tr-1-6-closure`, commit "fix(iam,workflow): block tenant mutation of global role permissions and inbox 403 fallback"; image backend `801d7391a029` / web `2c16545223f1`, token served `c7c511cb9cb9192e`, PostgreSQL 16 + Redis 7 thật giữ volume) chạy 3 flow R-13…R-15; F-01…F-10/4.11–4.18/R-01…R-12 giữ bằng chứng lịch sử. Script QA tạm: `.tmp/qa-s14-r7/{backend-r7.sh,static-check-r7.mjs,api-r7.mjs,fixtures-r7.mjs,browser-r7.mjs,cache-check-r7.mjs,evidence-md5.mjs}`; kết quả JSON trong evidence r7 `08_testing/evidence/qa-2026-12-28-r7/results-*.json` (bản thô + log `.tmp/qa-s14-r7/logs/`; không chứa token/mật khẩu/JWT). **Verdict r7: FAIL — QA không sign-off** (`BUG-838`/`BUG-839` Verified; 0 Critical/High mở; `BUG-840` Medium mới + 1 check browser Fail).

#### R-13 — Cross-tenant IAM global role permission isolation (`BUG-838`)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | Tenant admin `qa-s22-demo` (`qa-admin@example.com`, `TENANT_ADMIN`), tenant admin `qa-s14-crm` (`qa-s14-admin`); `qa-s14-ar@example.com` (`AR_ACCOUNTANT`); API live `PUT /api/v1/iam/roles/{id}/permissions`; backend `GlobalRolePermissionIsolationApiTest` + IAM role regression |
| Tiền điều kiện | Baseline `1a831c67`; image backend `801d7391a029` / web `2c16545223f1`; token `c7c511cb9cb9192e`; global role `AR_ACCOUNTANT` `08f893a2-40cd-44e7-af13-8f4f1349c0e0` 27 permission; DB/Redis QA7 riêng `openerp_test_s14_qa7_iam` `/12`; tenant `qa-s14-crm` |
| AC liên quan | AC-01, AC-08, AC-20, AC-21 |
| Kết quả | **Pass** — `BUG-838` Verified; 0 Critical/High mở |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | API đối chiếu trước: login 11 user; `AR` quyền; global role permissions; audit SUCCESS | AR 27 (26 `crm:*` + `workflow:task:action`), 0 workflow admin; global role 27; audit SUCCESS lịch sử 1 row | 11/11 login 200; AR JWT `total=27 crm=26 workflow=["workflow:task:action"]`; SQL global role 27; audit SUCCESS 1 (row lịch sử `0784c36c…`) | Pass |
| 2 | Live cross-tenant: `qa-admin@example.com` (tenant `qa-s22-demo`) PUT `/api/v1/iam/roles/08f893a2-…/permissions` payload 30 permission (26 crm + 4 workflow) | 4xx/409 chặn; global role giữ 27; không audit SUCCESS mới; AR vẫn 27 + ALL 403 | **409 `IAM_SYSTEM_ROLE_IMMUTABLE`** message `"System roles cannot be modified or deleted"`; global role sau 27 `identical=true`; `qa-s14-crm` admin PUT cùng role 409; AR effective 27; `inbox?scope=ALL` 403 `WORKFLOW_SCOPE_FORBIDDEN` params scope ALL/required workflow:instance:read; instances/definitions 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; audit total/success 1→1 `newRows=[]`; read global role perms 200 27 | Pass |
| 3 | Tenant-owned role: tạo role `QA7_TENANT_ROLE_*` (201), PUT permission 2 (200 `IAM_ROLE_PERMISSIONS_UPDATED granted=2`), đọc 2, xoá role 200 | role tenant riêng vẫn sửa được; audit ghi nhận; dọn sạch | create 201 `IAM_ROLE_CREATED` `ae5343e3-…`; PUT 200 granted 2; read 200 items 2; delete 200 `IAM_ROLE_DELETED` | Pass |
| 4 | Backend PostgreSQL 16 + Redis 7 thật (DB/Redis QA7 riêng): `GlobalRolePermissionIsolationApiTest`; regression `RoleApiTest,RolePermissionApiTest,UserRoleApiTest,DataPolicyApiTest`; `WorkflowCrmContractsIntegrationTest`; full CRM suite | 0 Fail/Error/Skipped | `GlobalRolePermissionIsolationApiTest` **3/3** (log `04-iam-global-role-isolation.log`); regression **16/16** (5+3+4+4; `05-iam-role-regression.log`); workflow **8/8**; CRM full 25 class / 93 test Pass | Pass |
| 5 | Regression API: CRM list (orders/accounts/leads), admin workflow instances/detail, boundary 5 endpoint × CFO/CRM_ADMIN/admin, settings restore; login permission matrix; AR endpoints | 200/403 đúng; AR 27; boundary giữ nguyên; settings restore 200 | orders/accounts/leads 200 20 item; admin instances 200 100 + detail `WORKFLOW_INSTANCE_PROGRESS`; CFO/CRM_ADMIN × 5 endpoint 403; admin × 5 200; settings restore 200; AR inbox MINE/default 200 0=SQL; invalid scope 400 `WORKFLOW_SCOPE_INVALID`; admin/admin2 ALL 200 34=SQL; salesrep 403; no-auth 401 | Pass |

**Bằng chứng R-13:** `results-api.json` (124/124), log `.tmp/qa-s14-r7/logs/03-workflow-contracts.log`, `04-iam-global-role-isolation.log`, `05-iam-role-regression.log`, `02-crm-full-suite.log`; kiểm chứng IAM là API live + DB audit + backend test (không có ảnh riêng cho IAM).

#### R-14 — Workflow inbox 403 fallback (`BUG-839`) & nút đóng banner (`BUG-840`)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `qa-s14-admin` (`TENANT_ADMIN`), `qa-s14-cfo` (`CFO`), `qa-s14-crmadmin` (`CRM_ADMIN`); mock 403 + real API 403 `WORKFLOW_SCOPE_FORBIDDEN`; browser desktop `1440×1000` + mobile `390×844`; i18n vi/en |
| Tiền điều kiện | Baseline `1a831c67`, image `801d7391a029`/`2c16545223f1`, token `c7c511cb9cb9192e`; fixture additive r7 (§0.2/§0.3); tenant `qa-s14-crm` |
| AC liên quan | AC-19, AC-20, AC-21, AC-30, AC-32 |
| Kết quả | **Fail một phần** — toàn bộ chức năng Pass (`BUG-839` Verified); check mobile layout Fail do **`BUG-840` Medium** mới (nút đóng banner 52×15px + thiếu `id`) |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mock 403 `WORKFLOW_SCOPE_FORBIDDEN` role holder (`CFO`) vi + en: click "Tất cả" | Banner i18n vi `Bạn không có quyền xem toàn bộ công việc.` / en `You do not have permission to view all tasks.`; 0 raw key; 0 app console.error | vi alert đúng + "Đóng (Esc)"; en alert `You do not have permission to view all tasks. Close (Esc)`; rawKey `[]`; app console 0/pageerror 0 | Pass |
| 2 | Mock 403 trên admin desktop: click `#workflow-screen-btn-4` | request ALL 403 → reset `MINE` + reload `inbox?scope=MINE` 200 → task list khôi phục + alert i18n; 0 raw key/console | `allResp 403`; `mineBefore=1`, `mineAfter=2`; `mineResponses` 2×200; `restoredTasks=4`; alert `"Bạn không có quyền xem toàn bộ công việc."`; rawKey `[]`; app console 0 | Pass |
| 3 | Mock 403 trên mobile `390×844` (fallback): click "Tất cả" | như bước 2 + overflow 0, 1 `<h1>`, touch targets ≥40px, 0 raw key/console | `allResp 403`; `mineAfter=2`; `lastMine 200`; alert i18n; overflow=0; h1=1; app console 0; **touch=54/bad=1** — nút đóng banner `Đóng (Esc)` `class="underline"` `52×15px` `id=null` → **Fail `BUG-840`** | **Fail** (layout check; `BUG-840`) |
| 4 | **Real API 403** (không mock): tạo role tenant tạm `QA7_PROBE_REVOKE_*` với `workflow:instance:read` + `workflow:task:action`, gán CFO; login CFO thấy btn4; admin thu hồi `instance:read` (200); click "Tất cả" trong same session | CFO JWT có `workflow:instance:read` → thấy nút; sau thu hồi: server 403 thật; UI reset MINE + reload 200 + alert i18n; 0 app console; cleanup | create 201 role `731784e6-468c-4ca4-b79c-f22fa26926c6`; grant 200 granted=2; assign 200; CFO JWT total 35 instanceRead=true; btn4=true, tabs inbox/runs/reports; revoke 200 granted=1; click ALL → allResp **403**; mineAfter=2 lastMine 200; restoredTasks=23; alert vi; app console 0; layout overflow 0 h1=1; cleanup delete 200 `IAM_ROLE_DELETED`; CFO về 34 instanceRead=false | Pass |
| 5 | i18n en mock 403 `WORKFLOW_ACTOR_MISMATCH` trong drawer task | Banner "You cannot act on behalf of another user."; 0 raw key; task vẫn PENDING; 0 app console | alert `"You cannot act on behalf of another user. Close (Esc)"`; rawKey `[]`; task still PENDING; app console 0 | Pass |
| 6 | Role holder UI (CFO/CRM_ADMIN) desktop+mobile: không `#workflow-screen-btn-4`, chỉ `scope=MINE`; admin ALL 200 | Không nút ALL, chỉ inbox tab, chỉ request MINE; admin đủ 5 tab, ALL 200 | `R10.*` 56 checks Pass (admin + CRM_ADMIN + CFO): btn4=false cho role holder, tabs=[inbox], requests=[inbox?scope=MINE], adminCalls=[]; admin 5 tab, ALL 200 200, cfoTask=1 crmTask=1; mobile touch 32/0, 45/0 bad; 0 console | Pass |
| 7 | Regression r6 (`R10`/`R11`): CRM_ADMIN duyệt merge desktop; CFO duyệt credit-limit desktop+mobile; CFO order drawer approve/reject; i18n badges role | 200, payload không `actor_user_id`, callback đúng, UI state đúng, 0 console/4xx | `R11.cfo.desktop` credit_limit 5000000 link APPROVED; `R11.cfo.mobile` credit_limit 3000000; `R10.crmadmin` merge source INACTIVE/archived; `R11.order.approve` body `{action: APPROVE, comment: null}` → CONFIRMED/`ĐÃ XÁC NHẬN`; `R11.order.reject` inline validation → payload REJECT → DRAFT/`NHÁP`; 4 POST payload `keys=["action","comment"]` (không `actor_user_id`) | Pass |

#### R-15 — Regression r6, static/cache, fixtures & evidence r7

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN`/`CFO`/`CRM_ADMIN`; static served==image; cache fresh/warm/old-token/persistent; fixtures additive; evidence md5 |
| Tiền điều kiện | Baseline `1a831c67`; backend `801d7391a029` / web `2c16545223f1`; token `c7c511cb9cb9192e` |
| AC liên quan | AC-08, AC-10, AC-12, AC-14, AC-19, AC-20, AC-21, AC-30, AC-33 |
| Kết quả | **Pass** |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Backend: workflow contracts + CRM full suite + IAM (R-13) | 0 Fail/Error/Skipped | CRM full 25 class / 93 test Pass; workflow 8/8; IAM 3/3 + 16/16; 5/5 bước EXIT=0 | Pass |
| 2 | Static: served vs image dist (index, 11 main.js, 11 styles, 4 i18n, root assets); token; headers; 404 module; SPA; old-cache; CSS; bundle; i18n; host | 71/71; served==image 100%; token=sha256(11 styles); no-cache/immutable | `static-check-r7` **71/71**: index `394ed13d…`; token `c7c511cb9cb9192e`; workflow main.js `09ab4196…` 386978B; crm main.js `759465b1…` 263085B; workflow styles `d4aa74c6…` 121959B; crm styles `9f1e7df1…` 126867B; root `main-VPIJLCFV.js` `6c0c8faa…`, `styles-7HG2JV2N.css` `b1e4387c…`; headers `/` `/index.html` `/modules/**` no-cache, root hashed immutable; 404 module 404 text/html 153B; SPA 200; old-cache 200 md5 hiện hành no-cache; ETag hiện hành 304; i18n host 5060/5060, workflow 5060/5060, crm 6657/6657; 3 key lỗi đủ vi/en; host token `87d8c2df8df42cf7`, crm main.js hostMatch true, workflow main.js hostMatch false (host stale r6 — §8), hostOnlySelectors=80/imageOnly=0 | Pass |
| 3 | Cache browser: fresh `/settings/apps/crm/customers?size=20`; warm reload + `/apps/workflow`; old-token; persistent reopen `/apps/workflow` | 6/6; meta token == served; warm workflow render; persistent 0 console | `cache-check-r7` **6/6**: fresh meta `c7c511cb9cb9192e` + link `/modules/crm/styles.css?v=…` DCL 59ms/load 102ms; warm DCL 96/100ms, exit asset 304/no-cache + workflow `btn4=true`; old-token 200 len 121959 no-cache + i18n new keys true; persistent reopen visible, DCL 165/167ms, 0 console; 3 ảnh | Pass |
| 4 | Fixtures additive r7 + evidence md5 | 8/8; `credit_override_enabled` restore false; 25 ảnh unique; cross-dir 0 | `fixtures-r7` 8/8 (UI 5 fixture + API T1–T4); settings before/after `credit_override_enabled=false`; evidence 25 ảnh, 25 md5 duy nhất, cross-dir overlap 0 vs 5190 PNG docs khác; 6 JSON | Pass |
| 5 | Regression browser admin orders/customers | 20 dòng, 1 h1, footer visible, overflow 0, 0 raw key/console/4xx | `R12.regression.admin.orders` rows=20 h1=1 footerVisible=true overflow=0; accounts rows=20 overflow=0; consoleErrors=0; apiErrors=[] | Pass |

**Bằng chứng R-13/R-14/R-15** (Hình 190–214 — toàn bộ 25 ảnh mới r7, nhúng đủ)

![Hình 190 — R-14/R-15 — Admin TENANT_ADMIN /apps/workflow desktop: 5 tab, lọc inbox theo instance fixture merge, click "Tất cả" → scope=ALL 200, task hiển thị, 0 lỗi](evidence/qa-2026-12-28-r7/r7-01-admin-workflow-inbox-all-desktop.png)

*Hình 190 — R-14/R-15 — Admin TENANT_ADMIN /apps/workflow desktop: 5 tab, lọc inbox theo instance fixture merge, click "Tất cả" → scope=ALL 200, task hiển thị, 0 lỗi.*

![Hình 191 — R-14/R-15 — Admin TENANT_ADMIN /apps/workflow mobile 390×844: 5 tab, "Tất cả" scope=ALL 200, overflow 0, touch 88/0 bad](evidence/qa-2026-12-28-r7/r7-02-admin-workflow-inbox-all-mobile.png)

*Hình 191 — R-14/R-15 — Admin TENANT_ADMIN /apps/workflow mobile 390×844: 5 tab, "Tất cả" scope=ALL 200, overflow 0, touch 88/0 bad.*

![Hình 192 — R-14 — CRM_ADMIN mobile 390×844: chỉ tab inbox, không nút "Tất cả", chỉ gọi scope=MINE, touch 32/0 bad, 0 lỗi](evidence/qa-2026-12-28-r7/r7-03-crmadmin-workflow-inbox-mobile.png)

*Hình 192 — R-14 — CRM_ADMIN mobile 390×844: chỉ tab inbox, không nút "Tất cả", chỉ gọi scope=MINE, touch 32/0 bad, 0 lỗi.*

![Hình 193 — R-14 — CRM_ADMIN desktop: chỉ tab inbox, không nút "Tất cả", chỉ gọi inbox?scope=MINE, badge "Quản trị CRM"](evidence/qa-2026-12-28-r7/r7-04-crmadmin-workflow-inbox-desktop.png)

*Hình 193 — R-14 — CRM_ADMIN desktop: chỉ tab inbox, không nút "Tất cả", chỉ gọi inbox?scope=MINE, badge "Quản trị CRM".*

![Hình 194 — R-14 — CRM_ADMIN mở drawer task CUSTOMER_MERGE: nút Đồng ý/Từ chối, không gọi endpoint admin](evidence/qa-2026-12-28-r7/r7-05-crmadmin-workflow-task-drawer-desktop.png)

*Hình 194 — R-14 — CRM_ADMIN mở drawer task CUSTOMER_MERGE: nút Đồng ý/Từ chối, không gọi endpoint admin.*

![Hình 195 — R-14 — CRM_ADMIN duyệt merge: task rời inbox, source INACTIVE/archived, payload không actor_user_id, filter PENDING](evidence/qa-2026-12-28-r7/r7-06-crmadmin-workflow-inbox-after-approve-desktop.png)

*Hình 195 — R-14 — CRM_ADMIN duyệt merge: task rời inbox, source INACTIVE/archived, payload không actor_user_id, filter PENDING.*

![Hình 196 — R-14 — CFO desktop: chỉ tab inbox, không nút "Tất cả", lọc theo instance credit-limit fixture, chỉ gọi inbox?scope=MINE](evidence/qa-2026-12-28-r7/r7-07-cfo-workflow-inbox-desktop.png)

*Hình 196 — R-14 — CFO desktop: chỉ tab inbox, không nút "Tất cả", lọc theo instance credit-limit fixture, chỉ gọi inbox?scope=MINE.*

![Hình 197 — R-14 — CFO mở drawer task CREDIT_LIMIT_CHANGE: nút Đồng ý/Từ chối](evidence/qa-2026-12-28-r7/r7-08-cfo-workflow-task-drawer-desktop.png)

*Hình 197 — R-14 — CFO mở drawer task CREDIT_LIMIT_CHANGE: nút Đồng ý/Từ chối.*

![Hình 198 — R-14 — CFO duyệt credit-limit desktop: task rời inbox, credit_limit=5000000, link APPROVED, filter PENDING](evidence/qa-2026-12-28-r7/r7-09-cfo-workflow-inbox-after-approve-desktop.png)

*Hình 198 — R-14 — CFO duyệt credit-limit desktop: task rời inbox, credit_limit=5000000, link APPROVED, filter PENDING.*

![Hình 199 — R-14 — CFO mobile 390×844: chỉ tab inbox, không nút "Tất cả", chỉ gọi scope=MINE, overflow 0, touch 45/0 bad](evidence/qa-2026-12-28-r7/r7-10-cfo-workflow-inbox-mobile.png)

*Hình 199 — R-14 — CFO mobile 390×844: chỉ tab inbox, không nút "Tất cả", chỉ gọi scope=MINE, overflow 0, touch 45/0 bad.*

![Hình 200 — R-14 — CFO mobile: drawer task CREDIT_LIMIT_CHANGE với nút Đồng ý/Từ chối, touch 34/0 bad](evidence/qa-2026-12-28-r7/r7-11-cfo-workflow-task-drawer-mobile.png)

*Hình 200 — R-14 — CFO mobile: drawer task CREDIT_LIMIT_CHANGE với nút Đồng ý/Từ chối, touch 34/0 bad.*

![Hình 201 — R-14 — CFO mobile duyệt credit-limit: task rời inbox, credit_limit=3000000, 0 console.error](evidence/qa-2026-12-28-r7/r7-12-cfo-workflow-inbox-after-approve-mobile.png)

*Hình 201 — R-14 — CFO mobile duyệt credit-limit: task rời inbox, credit_limit=3000000, 0 console.error.*

![Hình 202 — R-14 — CFO mở drawer đơn chờ duyệt desktop: panel Phê duyệt + nút Duyệt/Từ chối, unavailable=0](evidence/qa-2026-12-28-r7/r7-13-cfo-order-approval-pending-desktop.png)

*Hình 202 — R-14 — CFO mở drawer đơn chờ duyệt desktop: panel Phê duyệt + nút Duyệt/Từ chối, unavailable=0.*

![Hình 203 — R-14 — CFO duyệt đơn: payload không actor_user_id, 200, trạng thái ĐÃ XÁC NHẬN, nút duyệt biến mất](evidence/qa-2026-12-28-r7/r7-14-cfo-order-approved-desktop.png)

*Hình 203 — R-14 — CFO duyệt đơn: payload không actor_user_id, 200, trạng thái ĐÃ XÁC NHẬN, nút duyệt biến mất.*

![Hình 204 — R-14 — CFO từ chối đơn có lý do: payload REJECT không actor_user_id, 200, trạng thái NHÁP](evidence/qa-2026-12-28-r7/r7-15-cfo-order-rejected-desktop.png)

*Hình 204 — R-14 — CFO từ chối đơn có lý do: payload REJECT không actor_user_id, 200, trạng thái NHÁP.*

![Hình 205 — R-14/R-15 — Regression CRM: Admin mở /settings/apps/crm/orders?size=20 — 20 dòng, 1 h1, footer visible, overflow 0](evidence/qa-2026-12-28-r7/r7-16-regression-admin-orders-desktop.png)

*Hình 205 — R-14/R-15 — Regression CRM: Admin mở /settings/apps/crm/orders?size=20 — 20 dòng, 1 h1, footer visible, overflow 0.*

![Hình 206 — R-14 — Mock 403 WORKFLOW_SCOPE_FORBIDDEN (vi) role holder CFO: banner i18n "Bạn không có quyền xem toàn bộ công việc." (BUG-839 Verified), 0 raw key](evidence/qa-2026-12-28-r7/r7-17-i18n-vi-scope-forbidden-mock.png)

*Hình 206 — R-14 — Mock 403 WORKFLOW_SCOPE_FORBIDDEN (vi) role holder CFO: banner i18n "Bạn không có quyền xem toàn bộ công việc." (BUG-839 Verified), 0 raw key.*

![Hình 207 — R-14 — Mock 403 WORKFLOW_ACTOR_MISMATCH (en): banner "You cannot act on behalf of another user.", task vẫn PENDING](evidence/qa-2026-12-28-r7/r7-18-i18n-en-actor-mismatch-mock.png)

*Hình 207 — R-14 — Mock 403 WORKFLOW_ACTOR_MISMATCH (en): banner "You cannot act on behalf of another user.", task vẫn PENDING.*

![Hình 208 — R-14 — Mock 403 fallback trên admin desktop: allResp=403, mineBefore=1/mineAfter=2, alert i18n đúng, task list khôi phục (restoredTasks=4)](evidence/qa-2026-12-28-r7/r7-19-i18n-scope-forbidden-fallback-mock.png)

*Hình 208 — R-14 — Mock 403 fallback trên admin desktop: allResp=403, mineBefore=1/mineAfter=2, alert i18n đúng, task list khôi phục (restoredTasks=4).*

![Hình 209 — R-15 — Cache fresh: /settings/apps/crm/customers?size=20 — meta token c7c511cb9cb9192e, styles.css?v=token, 0 console.error](evidence/qa-2026-12-28-r7/r7-20-cache-fresh-customers.png)

*Hình 209 — R-15 — Cache fresh: /settings/apps/crm/customers?size=20 — meta token c7c511cb9cb9192e, styles.css?v=token, 0 console.error.*

![Hình 210 — R-15 — Cache warm reload + /apps/workflow (filter PENDING): bundle token hiện hành, admin 5 tab, 0 lỗi](evidence/qa-2026-12-28-r7/r7-21-cache-warm-workflow.png)

*Hình 210 — R-15 — Cache warm reload + /apps/workflow (filter PENDING): bundle token hiện hành, admin 5 tab, 0 lỗi.*

![Hình 211 — R-15 — Cache persistent profile reopen: /apps/workflow (filter PENDING), token khớp, 0 console.error](evidence/qa-2026-12-28-r7/r7-22-cache-persistent-workflow-all.png)

*Hình 211 — R-15 — Cache persistent profile reopen: /apps/workflow (filter PENDING), token khớp, 0 console.error.*

![Hình 212 — R-14 — Mock 403 WORKFLOW_SCOPE_FORBIDDEN (en): banner "You do not have permission to view all tasks.", 0 raw key](evidence/qa-2026-12-28-r7/r7-23-i18n-en-scope-forbidden-mock.png)

*Hình 212 — R-14 — Mock 403 WORKFLOW_SCOPE_FORBIDDEN (en): banner "You do not have permission to view all tasks.", 0 raw key.*

![Hình 213 — R-14 — Mock 403 fallback mobile 390×844: banner i18n + nút "Đóng (Esc)" 52×15px/no id (BUG-840), reset MINE + reload 200, overflow 0 — check layout Fail](evidence/qa-2026-12-28-r7/r7-24-scope-forbidden-fallback-mobile.png)

*Hình 213 — R-14 — Mock 403 fallback mobile 390×844: banner i18n + nút "Đóng (Esc)" 52×15px/no id (BUG-840), reset MINE + reload 200, overflow 0 — check layout Fail.*

![Hình 214 — R-14 — Real API 403 (role tenant tạm bị thu hồi workflow:instance:read): click "Tất cả" → 403 thật → reset MINE + reload 200 + alert vi, restoredTasks=23, 0 app console.error](evidence/qa-2026-12-28-r7/r7-25-real-api-403-scope-forbidden-desktop.png)

*Hình 214 — R-14 — Real API 403 (role tenant tạm bị thu hồi workflow:instance:read): click "Tất cả" → 403 thật → reset MINE + reload 200 + alert vi, restoredTasks=23, 0 app console.error.*

### 4.20. Retest vòng 8 — `TASK-822` (`BUG-840` Medium), baseline `a4a98b5f`

> Lượt retest vòng 8 (baseline HEAD `a4a98b5fc724e5617b8312fbc15ac5ded48fb88e`, branch `docs/sprint-14-tr-1-6-closure`, commit "fix(workflow): add mobile 40px touch targets and stable IDs for banner close buttons"; image backend `15de0cfab7e3` / web `100523df1343`, token served `c7c511cb9cb9192e`, PostgreSQL 16 + Redis 7 thật giữ volume) chạy 3 flow R-16…R-18. Diff `1a831c67..a4a98b5f` chỉ gồm `plugins/workflow/web/src/app/workflow-screen.component.html` (2 banner + 2 nút đóng thêm stable ID `workflow-screen-banner-error/success`, `workflow-screen-btn-close-error/success`, class touch target `min-h-10 min-w-10 ... sm:min-h-8 sm:min-w-8`) + docs QA/evidence r7; **backend source không đổi** so với `1a831c67` đã QA verify full ở r7. Script QA tạm: `.tmp/qa-s14-r8/{backend-r8.sh,static-check-r8.mjs,api-r8.mjs,fixtures-r8.mjs,topup-r8.mjs,recapture-r8-03.mjs,browser-r8.mjs,cache-check-r8.mjs,evidence-md5.mjs}`; kết quả JSON trong evidence r8 `08_testing/evidence/qa-2026-12-28-r8/results-*.json` (bản thô + log `.tmp/qa-s14-r8/logs/`; không chứa token/mật khẩu/JWT). **Verdict r8: PASS — QA sign-off phạm vi Sprint 14** (`BUG-840` Verified; 0 Critical/High mở; mọi check r8 Pass).

#### R-16 — `BUG-840`: nút đóng banner error/success (ID ổn định, touch ≥40px, đóng banner, i18n vi/en)

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `qa-s14-admin` (`TENANT_ADMIN`), `qa-s14-cfo` (`CFO`), `qa-s14-crmadmin` (`CRM_ADMIN`); desktop `1440×1000` + mobile `390×844`; mock 403 `WORKFLOW_SCOPE_FORBIDDEN` vi/en; **real API 403** (role tenant tạm thu hồi `workflow:instance:read`) desktop + mobile; success banner `role="status"` (mock APPROVE 200 en + action APPROVE thật vi CRM_ADMIN/CFO desktop & mobile) |
| Tiền điều kiện | Baseline `a4a98b5f`; image backend `15de0cfab7e3` / web `100523df1343`; token served `c7c511cb9cb9192e`; served==image 71/71; bundle workflow `main.js` `389d1de811e0832b034040d13dd0bef3` chứa đúng 1 lần mỗi ID `workflow-screen-banner-error`, `workflow-screen-banner-success`, `workflow-screen-btn-close-error`, `workflow-screen-btn-close-success`; fixture additive r8 (§0.3); tenant `qa-s14-crm` |
| AC liên quan | AC-19, AC-20, AC-30, AC-32 |
| Kết quả | **Pass** — `BUG-840` Verified; không còn check Fail |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Mock 403 `WORKFLOW_SCOPE_FORBIDDEN` vi desktop (`CFO`): click/nạp inbox → banner error; đo nút đóng; click nút đóng | `#workflow-screen-banner-error` `role=alert`; `#workflow-screen-btn-close-error` unique, text `Đóng (Esc)`, desktop cao 32±1px; click xóa banner; 0 raw key/console; overflow 0; 1 `<h1>` | `bannerCount=1 role=alert`; `count=1` text `Đóng (Esc)` rect **67.8×32**; layout `overflow=0 h1=1`; click → `btnCount=0 bannerCount=0`; rawKey `[]`; app console/pageerror 0 | Pass |
| 2 | Mock 403 en desktop (`CFO`): banner error i18n en; đo/click nút đóng | text `Close (Esc)`; rect desktop 32±1; click xóa banner; 0 raw key/console | `bannerCount=1 role=alert`; `count=1` text `Close (Esc)` rect **67.3×32**; click → `btnCount=0 bannerCount=0`; 0 app console/pageerror | Pass |
| 3 | Mock 403 fallback admin desktop: click `#workflow-screen-btn-4`; đo/click nút đóng | `allResp=403`; reset MINE + reload 200; `#workflow-screen-btn-close-error` unique rect 67.8×32; click xóa; overflow 0 h1=1 | `mineBefore=1 mineAfter=2` 2×200 MINE `restoredTasks=4`; `count=1` rect **67.8×32**; `overflow=0 h1=1`; click → banner/btn 0; 0 app console | Pass |
| 4 | Mock 403 fallback admin mobile `390×844`: click "Tất cả"; đo nút đóng, touch audit, click đóng | rect mobile ≥ **40×40**; `touchAudit` bad=0; click xóa banner; overflow 0; 1 `<h1>`; 0 raw key | `count=1` rect **67.8×40**; `touch=54/bad=0` (sau lọc tìm kiếm `50/bad=0`); click → `btnCount=0 bannerCount=0`; `overflow=0 h1=1`; ảnh sau đóng cũng xác nhận banner mất; 0 app console | Pass |
| 5 | **Real API 403 desktop** (không mock): tạo role tenant tạm (`QA8_REVOKE_*`) cấp `workflow:instance:read` + `workflow:task:action`, gán CFO; CFO thấy `#workflow-screen-btn-4`; admin thu hồi `instance:read`; click "Tất cả" cùng session | 403 thật → reset MINE + reload 200 + alert vi; `#workflow-screen-btn-close-error` unique rect desktop 32±1; click xóa; 0 app console; cleanup role/CFO về trạng thái ban đầu | role `11bcd1f1-…` create 201/grant 2/assign 200; CFO JWT total 35 `instanceRead=true`; btn4=true; revoke 200 granted=1; click ALL → allResp **403**; `mineBefore=1 mineAfter=2` `lastMine 200` `restoredTasks=23`; alert vi; close `count=1` rect **67.8×32**; click → `btnCount=0 bannerCount=0`; `overflow=0 h1=1`; cleanup delete 200 `IAM_ROLE_DELETED`; CFO về **34** (`instanceRead=false`) | Pass |
| 6 | **Real API 403 mobile `390×844`** (không mock): kịch bản như bước 5 ở mobile | 403 thật → reset MINE + reload 200 + alert vi; close btn rect mobile ≥40×40; `touchAudit` bad=0; click xóa; overflow 0 h1=1 | role `fe97dc8b-…` setup/revoke như trên; allResp **403**; `mineAfter=2` `restoredTasks=23`; close `count=1` rect **67.8×40**; `touch=28/bad=0`; click → banner/btn 0; `overflow=0 h1=1`; cleanup delete 200; CFO về **34** | Pass |
| 7 | Actor-mismatch mock en (drawer task): banner error i18n en + nút đóng | `Close (Esc)`; rect desktop 32±1; 0 raw key; task vẫn PENDING; 0 app console | alert `You cannot act on behalf of another user.`; close `count=1` text `Close (Esc)` rect **67.3×32**; task stillPending=true; 0 app console | Pass |
| 8 | **Success banner en mock** (`POST actions` 200 `WORKFLOW_TASK_ACTION_SUCCESS`): banner `role="status"`; đo/click nút đóng success | status `Action applied.`; `#workflow-screen-btn-close-success` unique text `Close (Esc)` rect desktop 32±1; click xóa; 0 raw key/console; overflow 0 h1=1 | statusText `Action applied.`; `count=1 role=status` rect **67.3×32**; layout `overflow=0 h1=1`; click → `btnCount=0 bannerCount=0`; 0 app console/pageerror | Pass |
| 9 | **Success banner vi thật** (APPROVE thật): CRM_ADMIN desktop (merge), CFO desktop + mobile (credit-limit) | `#workflow-screen-btn-close-success` unique; text `Đóng (Esc)`; desktop 32±1, mobile ≥40×40 + touch 0 bad; click xóa banner; 0 console/4xx | CRM_ADMIN desktop rect **67.8×32**; CFO desktop rect **67.8×32**; CFO mobile rect **67.8×40**, `touch=24/bad=0`; cả 3 click → `btnCount=0 bannerCount=0`; 0 app console/pageerror/4xx | Pass |
| 10 | Tổng hợp `BUG-840`: kiểm `touchAudit` toàn bộ luồng mobile r8 + stable ID | 0 bad trên mọi màn; không ID trùng; `#workflow-screen-btn-close-error`/`-success` chọn bằng `#id` | admin mobile 88/0, CRM_ADMIN mobile 32/0 (recapture 24/0), CFO mobile 45/0, CFO drawer 34/0, success mobile 24/0, real403 mobile 28/0; 0 ID trùng; `workflow-screen.component.html` thêm 4 ID mới | Pass |

#### R-17 — Regression Dual-Mode r7 (R-10…R-15), API, static/cache/fixtures & evidence r8

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | `TENANT_ADMIN`/`CFO`/`CRM_ADMIN`; API live PostgreSQL/Redis thật; static served==image; cache fresh/warm/old-token/persistent; fixtures additive; evidence md5 |
| Tiền điều kiện | Baseline `a4a98b5f`; backend `15de0cfab7e3` / web `100523df1343`; token `c7c511cb9cb9192e`; DB `openerp` + Redis thật; fixture r8 |
| AC liên quan | AC-01, AC-08, AC-10, AC-12, AC-14, AC-19, AC-20, AC-21, AC-30, AC-32, AC-33 |
| Kết quả | **Pass** |

**Các bước**

| # | Thao tác | Kỳ vọng | Thực tế | Kết quả |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Browser regression R-10…R-15 (`browser-r8.mjs`): admin ALL inbox 200, role holder ẩn nút ALL/chỉ MINE, drawer duyệt merge/credit-limit/order, payload không `actor_user_id`, order approve/reject, regression CRM | Toàn bộ check Pass; 0 app console.error; 0 HTTP 4xx/5xx ngoài mock/real 403 dự kiến | **156/156 Pass** (R10 66, R11 19, R12 65, R16 6); `consoleErrorTotal=0`; 7 mock-console entries là HTTP 403 dự kiến của các mock 403; admin ALL 200 cfoTask=1 crmTask=1; merge source INACTIVE archived link APPROVED; credit-limit desktop 5000000/mobile 3000000; order APPROVE `{action,comment}` không `actor_user_id` → CONFIRMED/`ĐÃ XÁC NHẬN`; REJECT có lý do → DRAFT/`NHÁP`; regression orders rows=20 h1=1 footer visible overflow=0; accounts rows=20 | Pass |
| 2 | API live (`api-r8.mjs`) — tái chạy bộ r7 trên build r8 | 124/124; AR 27; `inbox?scope=ALL` 403; instances/definitions 403; cross-tenant PUT global role 409 `IAM_SYSTEM_ROLE_IMMUTABLE`; global role 27→27; tenant-owned role 200; regression/boundary | **124/124 Pass**: login 11/11 200 (AR 27/26; CFO 34/33; CRM_ADMIN 64/63; admin/admin2 183/63); AR JWT+SQL 27 (26 `crm:*` + `workflow:task:action`); 5 role `scope=ALL` 403 `WORKFLOW_SCOPE_FORBIDDEN` params đúng; invalid 400; MINE/CANDIDATE/default/blank khớp SQL không rò; admin/admin2 ALL 200 39=SQL; `qa-s22-demo` + `qa-s14-crm` admin PUT global `AR_ACCOUNTANT` (payload 30) → **409 `IAM_SYSTEM_ROLE_IMMUTABLE`**, global 27→27 identical, AR 27 same, audit SUCCESS 1→1 `newRows=[]`; tenant-owned role create 201 (`7885a00a-…`)/PUT 200 granted 2/read 2/delete 200; fixtures T1–T4 (credit-limit 4000000/4500000/3500000, merge CRM_ADMIN, reassign/claim) Pass; boundary 5 endpoint CFO/CRM_ADMIN 403, admin 200; settings restore false | Pass |
| 3 | Fixtures + top-up additive r8: `fixtures-r8.mjs` (5 UI fixture), top-up tồn kho SKU-S14-002, thu hồi sau khi phát hiện hết available (API run1 T3 merge không tạo được phiếu giao do 0 available) | Fixtures 8/8; top-up 2/2; rerun API 124/124; settings restore false | `fixtures-r8` **8/8** (CLD/CLM/MGD/ODA/ODR + assignees CFO/CRM_ADMIN), `credit_override_enabled=false`; `topup-r8` **2/2** receipt `fa8ecb5b-…` (WH-QA-HN) + `b372519b-…` (WH-QA-HCM) mỗi kho +20 SKU-S14-002, available 20/20 (trước 0/0 do reservation); API run2 **124/124** (run1 116/118 giữ log `.tmp/qa-s14-r8/logs/api-r8-run1.log`, không dùng làm evidence); `credit_override_enabled=false` | Pass |
| 4 | Static served==image (`static-check-r8.mjs`) | 71/71; served==image 100%; token == sha256(11 styles); headers no-cache/immutable; 404 module không SPA; old-cache 200/304; bundle mới chứa ID BUG-840 | **71/71 Pass**: index `394ed13d97d929b11b5bc646ec35cf36` served==image; 11/11 `main.js` + 11/11 styles khớp (workflow `main.js` `389d1de811e0832b034040d13dd0bef3` 387446B, styles `d4aa74c6ddf93047d1807a110822fcc9` 121959B; crm `main.js` `759465b1e8358d94e46bee895f8376a0` 263085B, styles `9f1e7df1d11a3b664b0d6ecb69e0444c` 126867B); 4 i18n crm/workflow khớp; root assets hash ok; token `c7c511cb9cb9192e` == sha256(11 styles); 18 header checks 1 `Cache-Control` no-cache/immutable; 404 module 404 không SPA; old-cache/ETag revalidate Pass; host dist không rebuild r8 — stale r6 (`87d8c2df8df42cf7`, host workflow `main.js` `6ae46a3e…` không có fix BUG-840, `hostMatch=false`; crm `main.js` hostMatch=true; `hostOnlySelectors=80/imageOnlySelectors=0`, `BUG-837` Low Deferred) — deviation ghi §8; bundle workflow có `workflow:task:action`/`definition:manage`/`instance:read`, `#workflow-screen-btn-3`/`-4`, `WORKFLOW_SCOPE_FORBIDDEN`, 0 assignment `actor_user_id`; CRM 0 literal `actor_user_id`; i18n host/workflow 5060/5060, crm 6657/6657 | Pass |
| 5 | Cache browser (`cache-check-r8.mjs`): fresh customers, warm reload + workflow, old-token, persistent reopen | 6/6; meta == served; old-token 200 no-cache; persistent 0 console | **6/6 Pass**: fresh `/settings/apps/crm/customers?size=20` meta `c7c511cb9cb9192e` + link `/modules/crm/styles.css?v=c7c511cb9cb9192e` DCL 108ms/load 171ms; warm reload DCL 44/46ms asset `no-cache`/root `immutable` + `/apps/workflow` meta khớp inboxTab/btn4 true; old-token `/modules/workflow/styles.css?v=0000000000000000` 200 len 121959 `no-cache` + host i18n có 3 key lỗi; persistent reopen workflow visible meta khớp DCL 289/292ms 0 console | Pass |
| 6 | Evidence r8 mới 100% + recapture | 28 ảnh unique; cross-dir overlap 0; ảnh nhúng đủ; 0 secret | 25 ảnh browser + 3 ảnh cache = **28 PNG**; lần đầu `r8-03-crmadmin-workflow-inbox-mobile.png` trùng md5 `043bb403…` với `r7-03` (cùng trạng thái tĩnh) → QA tạo merge fixture additive mới (`R83`, source `3bcdb47e-…`, task `86ddb413-…`, instance `df7d6d57-…`), recapture mobile với filter instance `df7d6d57` + verify 7/7 (`results-recapture-r8-03.json`, md5 mới `8c88563c5e7faab438ac2694c93d1fca`), không tái dùng ảnh r7; **28/28 md5 duy nhất, cross-dir overlap 0** với 5215 PNG docs khác; 7 JSON (`results-{api,browser,fixtures,cache,static-check,evidence-md5,recapture-r8-03}.json`) | Pass |

#### R-18 — Backend smoke r8 trên DB/Redis QA8 mới + đối chiếu full suite r7

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA `sdlc-qa` chạy Maven JUnit 5 + RestAssured trên PostgreSQL 16 + Redis 7 thật; chứng minh backend image rebuild từ HEAD `a4a98b5f` khớp nguồn |
| Tiền điều kiện | Baseline `a4a98b5f`; backend source trùng `1a831c67` (diff chỉ `workflow-screen.component.html` + docs); DB/Redis QA8 mới: `openerp_test_s14_qa8_iam` + Redis `/12` (dbsize 0 sau flush key QA7 tồn dư), `openerp_test_s14_qa8_crm_actor` + `/9` (0), `openerp_test_s14_qa8_wf` + `/10` (0); không dùng DB QA7/Dev/live |
| AC liên quan | AC-01, AC-08, AC-20, AC-21 |
| Kết quả | **Pass** — 15/15 smoke r8; reference r7 full CRM suite 25 class / 93 test Pass trên cùng backend source |

**Các bước**

| # | Lệnh / test | DB/Redis | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `GlobalRolePermissionIsolationApiTest` (Core IAM) | `openerp_test_s14_qa8_iam` + Redis `/12` | **3/3 Pass**, 0 Fail/Error/Skipped, 155.2s, BUILD SUCCESS | `.tmp/qa-s14-r8/logs/07-iam-global-role-isolation.log`; DB tạo mới QA sở hữu, không dùng `openerp_test_s14_821_iam`/`_qa7_iam` |
| 2 | `CrmWorkflowActorScopeIntegrationTest` (plugin CRM) | `openerp_test_s14_qa8_crm_actor` + Redis `/9` | **4/4 Pass**, 0 Fail/Error/Skipped, 128.0s, BUILD SUCCESS | log `08-crm-actor-scope.log` |
| 3 | `WorkflowCrmContractsIntegrationTest` (plugin workflow) | `openerp_test_s14_qa8_wf` + Redis `/10` | **8/8 Pass**, 0 Fail/Error/Skipped, 79.72s, BUILD SUCCESS | log `09-workflow-contracts.log` |
| 4 | Reference r7 full CRM suite (không chạy lại): `Crm*IntegrationTest` trên `openerp_test_s14_qa7_crm` (+ `_qa7_append`/`_qa7_backfill`/`_qa7_rls`) + Redis `/9` | QA7 (r7) | **25 class / 93 test Pass** ở r7, 0 Fail/Error/Skipped | Backend source giống hệt `1a831c67` (git diff xác nhận chỉ file workflow web HTML + docs); IAM regression 16/16 r7 giữ nguyên; không chạy lại 44 phút |

**Bằng chứng R-16/R-17/R-18** (Hình 215–242 — toàn bộ 28 ảnh mới r8, nhúng đủ)

![Hình 215 — R-17 — Admin TENANT_ADMIN /apps/workflow desktop: 5 tab, lọc theo instance fixture merge r8, click "Tất cả" → scope=ALL 200, task hiển thị](evidence/qa-2026-12-28-r8/r8-01-admin-workflow-inbox-all-desktop.png)

*Hình 215 — R-17 — Admin TENANT_ADMIN /apps/workflow desktop: 5 tab, lọc theo instance fixture merge r8, click "Tất cả" → scope=ALL 200, task hiển thị.*

![Hình 216 — R-17 — Admin TENANT_ADMIN /apps/workflow mobile 390×844: 5 tab, "Tất cả" scope=ALL 200, overflow 0, touch 88/0 bad](evidence/qa-2026-12-28-r8/r8-02-admin-workflow-inbox-all-mobile.png)

*Hình 216 — R-17 — Admin TENANT_ADMIN /apps/workflow mobile 390×844: 5 tab, "Tất cả" scope=ALL 200, overflow 0, touch 88/0 bad.*

![Hình 217 — R-17 — CRM_ADMIN mobile 390×844 (recapture): chỉ tab inbox, không nút "Tất cả", filter instance merge r8 `df7d6d57`, touch 24/0 bad, 0 lỗi](evidence/qa-2026-12-28-r8/r8-03-crmadmin-workflow-inbox-mobile.png)

*Hình 217 — R-17 — CRM_ADMIN mobile 390×844 (recapture): chỉ tab inbox, không nút "Tất cả", filter instance merge r8 `df7d6d57`, touch 24/0 bad, 0 lỗi.*

![Hình 218 — R-17 — CRM_ADMIN desktop: chỉ tab inbox, không nút "Tất cả", chỉ gọi inbox?scope=MINE, badge "Quản trị CRM"](evidence/qa-2026-12-28-r8/r8-04-crmadmin-workflow-inbox-desktop.png)

*Hình 218 — R-17 — CRM_ADMIN desktop: chỉ tab inbox, không nút "Tất cả", chỉ gọi inbox?scope=MINE, badge "Quản trị CRM".*

![Hình 219 — R-17 — CRM_ADMIN mở drawer task CUSTOMER_MERGE (fixture r8): nút Đồng ý/Từ chối, không gọi endpoint admin](evidence/qa-2026-12-28-r8/r8-05-crmadmin-workflow-task-drawer-desktop.png)

*Hình 219 — R-17 — CRM_ADMIN mở drawer task CUSTOMER_MERGE (fixture r8): nút Đồng ý/Từ chối, không gọi endpoint admin.*

![Hình 220 — R-16/R-17 — CRM_ADMIN duyệt merge: task rời inbox, success banner có `#workflow-screen-btn-close-success` 67.8×32px, source INACTIVE/archived, payload không actor_user_id](evidence/qa-2026-12-28-r8/r8-06-crmadmin-workflow-inbox-after-approve-desktop.png)

*Hình 220 — R-16/R-17 — CRM_ADMIN duyệt merge: task rời inbox, success banner có `#workflow-screen-btn-close-success` 67.8×32px, source INACTIVE/archived, payload không actor_user_id.*

![Hình 221 — R-17 — CFO desktop: chỉ tab inbox, không nút "Tất cả", lọc theo instance credit-limit fixture r8, chỉ gọi inbox?scope=MINE](evidence/qa-2026-12-28-r8/r8-07-cfo-workflow-inbox-desktop.png)

*Hình 221 — R-17 — CFO desktop: chỉ tab inbox, không nút "Tất cả", lọc theo instance credit-limit fixture r8, chỉ gọi inbox?scope=MINE.*

![Hình 222 — R-17 — CFO mở drawer task CREDIT_LIMIT_CHANGE: nút Đồng ý/Từ chối](evidence/qa-2026-12-28-r8/r8-08-cfo-workflow-task-drawer-desktop.png)

*Hình 222 — R-17 — CFO mở drawer task CREDIT_LIMIT_CHANGE: nút Đồng ý/Từ chối.*

![Hình 223 — R-16/R-17 — CFO duyệt credit-limit desktop: success banner `#workflow-screen-btn-close-success` 67.8×32px, credit_limit=5000000, link APPROVED](evidence/qa-2026-12-28-r8/r8-09-cfo-workflow-inbox-after-approve-desktop.png)

*Hình 223 — R-16/R-17 — CFO duyệt credit-limit desktop: success banner `#workflow-screen-btn-close-success` 67.8×32px, credit_limit=5000000, link APPROVED.*

![Hình 224 — R-17 — CFO mobile 390×844: chỉ tab inbox, không nút "Tất cả", chỉ gọi scope=MINE, overflow 0, touch 45/0 bad](evidence/qa-2026-12-28-r8/r8-10-cfo-workflow-inbox-mobile.png)

*Hình 224 — R-17 — CFO mobile 390×844: chỉ tab inbox, không nút "Tất cả", chỉ gọi scope=MINE, overflow 0, touch 45/0 bad.*

![Hình 225 — R-17 — CFO mobile: drawer task CREDIT_LIMIT_CHANGE với nút Đồng ý/Từ chối, touch 34/0 bad](evidence/qa-2026-12-28-r8/r8-11-cfo-workflow-task-drawer-mobile.png)

*Hình 225 — R-17 — CFO mobile: drawer task CREDIT_LIMIT_CHANGE với nút Đồng ý/Từ chối, touch 34/0 bad.*

![Hình 226 — R-16/R-17 — CFO mobile duyệt credit-limit: success banner `#workflow-screen-btn-close-success` 67.8×40px, touch 24/0 bad, credit_limit=3000000, 0 console.error](evidence/qa-2026-12-28-r8/r8-12-cfo-workflow-inbox-after-approve-mobile.png)

*Hình 226 — R-16/R-17 — CFO mobile duyệt credit-limit: success banner `#workflow-screen-btn-close-success` 67.8×40px, touch 24/0 bad, credit_limit=3000000, 0 console.error.*

![Hình 227 — R-17 — CFO mở drawer đơn chờ duyệt desktop (fixture r8): panel Phê duyệt + nút Duyệt/Từ chối, unavailable=0](evidence/qa-2026-12-28-r8/r8-13-cfo-order-approval-pending-desktop.png)

*Hình 227 — R-17 — CFO mở drawer đơn chờ duyệt desktop (fixture r8): panel Phê duyệt + nút Duyệt/Từ chối, unavailable=0.*

![Hình 228 — R-17 — CFO duyệt đơn: payload không actor_user_id, 200, trạng thái ĐÃ XÁC NHẬN, nút duyệt biến mất](evidence/qa-2026-12-28-r8/r8-14-cfo-order-approved-desktop.png)

*Hình 228 — R-17 — CFO duyệt đơn: payload không actor_user_id, 200, trạng thái ĐÃ XÁC NHẬN, nút duyệt biến mất.*

![Hình 229 — R-17 — CFO từ chối đơn có lý do: payload REJECT không actor_user_id, 200, trạng thái NHÁP](evidence/qa-2026-12-28-r8/r8-15-cfo-order-rejected-desktop.png)

*Hình 229 — R-17 — CFO từ chối đơn có lý do: payload REJECT không actor_user_id, 200, trạng thái NHÁP.*

![Hình 230 — R-17 — Regression CRM: Admin mở /settings/apps/crm/orders?size=20 — 20 dòng, 1 h1, footer visible, overflow 0](evidence/qa-2026-12-28-r8/r8-16-regression-admin-orders-desktop.png)

*Hình 230 — R-17 — Regression CRM: Admin mở /settings/apps/crm/orders?size=20 — 20 dòng, 1 h1, footer visible, overflow 0.*

![Hình 231 — R-16 — Mock 403 WORKFLOW_SCOPE_FORBIDDEN (vi) desktop: banner i18n, `#workflow-screen-btn-close-error` 67.8×32px unique, click đóng xóa banner](evidence/qa-2026-12-28-r8/r8-17-i18n-vi-scope-forbidden-mock.png)

*Hình 231 — R-16 — Mock 403 WORKFLOW_SCOPE_FORBIDDEN (vi) desktop: banner i18n, `#workflow-screen-btn-close-error` 67.8×32px unique, click đóng xóa banner.*

![Hình 232 — R-16 — Mock 403 WORKFLOW_ACTOR_MISMATCH (en): banner "You cannot act on behalf of another user.", nút đóng `Close (Esc)` 67.3×32px, task vẫn PENDING](evidence/qa-2026-12-28-r8/r8-18-i18n-en-actor-mismatch-mock.png)

*Hình 232 — R-16 — Mock 403 WORKFLOW_ACTOR_MISMATCH (en): banner "You cannot act on behalf of another user.", nút đóng `Close (Esc)` 67.3×32px, task vẫn PENDING.*

![Hình 233 — R-16 — Mock 403 fallback admin desktop: allResp=403, mineBefore=1/mineAfter=2, restoredTasks=4, nút đóng `#workflow-screen-btn-close-error` 67.8×32px](evidence/qa-2026-12-28-r8/r8-19-i18n-scope-forbidden-fallback-mock.png)

*Hình 233 — R-16 — Mock 403 fallback admin desktop: allResp=403, mineBefore=1/mineAfter=2, restoredTasks=4, nút đóng `#workflow-screen-btn-close-error` 67.8×32px.*

![Hình 234 — R-17 — Cache fresh: /settings/apps/crm/customers?size=20 — meta token c7c511cb9cb9192e, styles.css?v=token, 0 console.error](evidence/qa-2026-12-28-r8/r8-20-cache-fresh-customers.png)

*Hình 234 — R-17 — Cache fresh: /settings/apps/crm/customers?size=20 — meta token c7c511cb9cb9192e, styles.css?v=token, 0 console.error.*

![Hình 235 — R-17 — Cache warm reload + /apps/workflow (filter COMPLETED): bundle token hiện hành, admin 5 tab, 0 lỗi](evidence/qa-2026-12-28-r8/r8-21-cache-warm-workflow.png)

*Hình 235 — R-17 — Cache warm reload + /apps/workflow (filter COMPLETED): bundle token hiện hành, admin 5 tab, 0 lỗi.*

![Hình 236 — R-17 — Cache persistent profile reopen: /apps/workflow ALL (filter CANCELLED), token khớp, 0 console.error](evidence/qa-2026-12-28-r8/r8-22-cache-persistent-workflow-all.png)

*Hình 236 — R-17 — Cache persistent profile reopen: /apps/workflow ALL (filter CANCELLED), token khớp, 0 console.error.*

![Hình 237 — R-16 — Mock 403 WORKFLOW_SCOPE_FORBIDDEN (en) desktop: banner "You do not have permission to view all tasks.", nút đóng `Close (Esc)` 67.3×32px, click xóa](evidence/qa-2026-12-28-r8/r8-23-i18n-en-scope-forbidden-mock.png)

*Hình 237 — R-16 — Mock 403 WORKFLOW_SCOPE_FORBIDDEN (en) desktop: banner "You do not have permission to view all tasks.", nút đóng `Close (Esc)` 67.3×32px, click xóa.*

![Hình 238 — R-16 — Mock 403 fallback mobile 390×844: nút `#workflow-screen-btn-close-error` **67.8×40px** (BUG-840 fixed), touch 54/0 bad, reset MINE + reload 200](evidence/qa-2026-12-28-r8/r8-24-scope-forbidden-fallback-mobile.png)

*Hình 238 — R-16 — Mock 403 fallback mobile 390×844: nút `#workflow-screen-btn-close-error` **67.8×40px** (BUG-840 fixed), touch 54/0 bad, reset MINE + reload 200.*

![Hình 239 — R-16 — Real API 403 desktop (role tenant tạm bị thu hồi workflow:instance:read): 403 thật → reset MINE + reload 200 + alert vi, nút đóng 67.8×32px, restoredTasks=23](evidence/qa-2026-12-28-r8/r8-25-real-api-403-scope-forbidden-desktop.png)

*Hình 239 — R-16 — Real API 403 desktop (role tenant tạm bị thu hồi workflow:instance:read): 403 thật → reset MINE + reload 200 + alert vi, nút đóng 67.8×32px, restoredTasks=23.*

![Hình 240 — R-16 — Sau khi click `#workflow-screen-btn-close-error` trên mobile fallback: banner lỗi và nút đóng đã xóa (bannerCount=0/btnCount=0)](evidence/qa-2026-12-28-r8/r8-26-scope-forbidden-fallback-mobile-closed.png)

*Hình 240 — R-16 — Sau khi click `#workflow-screen-btn-close-error` trên mobile fallback: banner lỗi và nút đóng đã xóa (bannerCount=0/btnCount=0).*

![Hình 241 — R-16 — Success banner en mock desktop: `role="status"` "Action applied.", `#workflow-screen-btn-close-success` 67.3×32px unique, click đóng xóa banner](evidence/qa-2026-12-28-r8/r8-27-bug840-success-banner-en-mock-desktop.png)

*Hình 241 — R-16 — Success banner en mock desktop: `role="status"` "Action applied.", `#workflow-screen-btn-close-success` 67.3×32px unique, click đóng xóa banner.*

![Hình 242 — R-16 — Real API 403 mobile 390×844: 403 thật → reset MINE + reload 200, nút đóng `#workflow-screen-btn-close-error` 67.8×40px, touch 28/0 bad, restoredTasks=23](evidence/qa-2026-12-28-r8/r8-28-real-api-403-scope-forbidden-mobile.png)

*Hình 242 — R-16 — Real API 403 mobile 390×844: 403 thật → reset MINE + reload 200, nút đóng `#workflow-screen-btn-close-error` 67.8×40px, touch 28/0 bad, restoredTasks=23.*

### 4.21. Retest vòng 9 — `TASK-823` (`BUG-841` High, `IR-09`), baseline `dbc7256b`

> **Bối cảnh:** `REV-S14-006` 1.0 (baseline `4190a05c`) FAIL với 1 High mới `IR-09`: 4 endpoint approval-action CRM tin `task_id` client — task thuộc workflow khác vẫn được chấp nhận → đổi trạng thái chéo 2 entity (`BUG-841` #208, `TASK-823` #209). Dev fix tại `dbc7256b` bằng `CrmWorkflowSupport.requireOpenLinkTask(link, taskId)` (fail-closed) gọi sau khi có open link và trước `workflows.act` ở `CrmContractService.approvalAction`, `CrmQuotationService.approvalAction`, `CrmRmaService.approvalAction`, `CrmReceivableService.reversalAction`; contract `DES-API-S14-001` 1.3 §5.18, `ADR-S14-002` 1.3 §4.4, `ADR-S14-003` 1.1 D-05. QA retest độc lập trên image rebuild từ HEAD `dbc7256b` (backend `7658f25155ab`, web `1980cdac4640`).

#### R-19 — `BUG-841`/`IR-09`: binding `task_id` vào open workflow link của entity (API live 4 endpoint) + regression API

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA `sdlc-qa` gọi API live trên stack đã deploy image `7658f25155ab`/`1980cdac4640`; chứng minh 4 endpoint contract/quotation/RMA/payment-reversal từ chối `task_id` không thuộc open link của entity và không mutate gì |
| Tiền điều kiện | Baseline `dbc7256b`; tenant `qa-s14-crm` + fixture IR-09 r9 (§0.3) tạo additive: C1/C2/CL (contract), Q1/Q2 (quotation discount 30%), R1/R2 (RMA), P1/P2 (phiếu thu `REVERSAL_PENDING`); 124 check regression r8 chạy lại nguyên bộ; credentials đọc từ `.tmp/qa-s14-r9/state.json` (không ghi vào evidence) |
| AC liên quan | AC-08, AC-12, AC-14, AC-17, AC-21 |
| Kết quả | **Pass** — `results-api.json` **170/170** (baseline 124/124 giống r8 + IR-09 **46/46**), 0 Fail, 0 lỗi script; `results-ir09.json` chứa request/response/snapshot before-after cho từng check |

**Các bước**

| # | Kịch bản / check | Actual / expected | Kết quả |
| :--- | :--- | :--- | :--- |
| 1 | Fixture IR-09 (§0.3) | 8 entity submit 200 → `PENDING_APPROVAL`/`REVERSAL_PENDING`, link `OPEN`, task `PENDING` assignee đúng role holder (CFO cho C1/C2/P1/P2, SALES_MANAGER cho Q1/Q2, BRANCH_MANAGER cho R1/R2); `CL` link `CANCELLED` bằng SQL rồi khôi phục `OPEN`; check `ir09.fixture.*` 9 + `ir09.fixture.returnable-lines` 1 | Pass |
| 2 | **Negative cùng role (APPROVE + REJECT)** — CFO gửi task hợp đồng C2 cho C1; SALES_MANAGER gửi task Q2 cho Q1; BRANCH_MANAGER gửi task R2 cho R1; CFO gửi task phiếu thu P2 cho P1 | 400 `CRM_VALIDATION_FAILED`, `errors[0].field="task_id"`, `errors[0].code="VALIDATION_INVALID"`; snapshot before==after: task target/other (`status\|assignees\|candidates\|action_votes\|claimed_by\|completed_at\|events`), entity (`status`/`linkOpen`/`links`/`approvalHistory`/`fieldDiffs`), instance events, `processed_events`, `outbox_events` y hệt (`unchanged=true`) — 8 check | Pass |
| 3 | **Negative cross-role (APPROVE + REJECT)** — `BRANCH_MANAGER` dùng task RMA R1 của mình gọi `POST /api/v1/crm/contracts/{C1}/approval-action`; `CFO` dùng task contract C2 gọi `POST /api/v1/crm/sales-returns/{R1}/approval-action`; bổ sung `CFO` dùng task contract C2 cho `/crm/quotations/{Q1}/approval-action` và `/crm/payment-receipts/{P1}/reversal-action`; `SALES_MANAGER`/`BRANCH_MANAGER` dùng task chéo cho quotation | 400 `CRM_VALIDATION_FAILED` `task_id`/`VALIDATION_INVALID`, snapshot không đổi — 7 check (`ir09.contract.APPROVE/REJECT.cross-role-branchmgr-rma-task-*`, `ir09.rma.APPROVE/REJECT.cross-role-cfo-contract-task-*`, `ir09.quotation.APPROVE.cross-role-cfo-contract-task-approve`, `ir09.quotation.APPROVE.cross-role-branchmgr-rma-task-approve`, `ir09.receipt.APPROVE.cross-role-cfo-contract-task-approve`) | Pass |
| 4 | **Thiếu `task_id`** (bỏ field + `null`) trên 4 endpoint × 2 biến thể | 400 `CRM_VALIDATION_FAILED` `errors[0].field="task_id"` `code="VALIDATION_REQUIRED"`, snapshot không đổi — 8 check | Pass |
| 5 | **Task `COMPLETED`** (dùng lại task C1 vừa duyệt cho C2, Q1 cho Q2, R1 cho R2, P1 cho P2) | 400 `CRM_VALIDATION_FAILED` `task_id`/`VALIDATION_INVALID`, snapshot không đổi — 4 check | Pass |
| 6 | **Happy path task đúng** — C1/Q1/R1/P1 (task UUID uppercase) + C2/Q2/R2/P2 (lowercase) APPROVE | 200 `CRM_CONTRACT_APPROVAL_ACTION_SUCCESS`/`CRM_QUOTATION_APPROVAL_ACTION_SUCCESS`/`CRM_RMA_APPROVAL_ACTION_SUCCESS`/`CRM_PAYMENT_RECEIPT_REVERSAL_ACTION_SUCCESS`; C1/C2 `ACTIVE`, Q1/Q2 `APPROVED`, R1/R2 `APPROVED_WAIT_INVENTORY`, P1/P2 `REVERSED`; link `APPROVED`, task `COMPLETED` — 8 check | Pass |
| 7 | **Không có open link** — `CL` link `CANCELLED` bằng SQL, gửi task đúng `a72159f6-…` | 409 `CRM_WORKFLOW_LINK_NOT_FOUND` `params={"contract_id":"ac8d8514-0730-4279-9cff-365ea24b8f20"}`, task/contract/link/audit không đổi; khôi phục link `OPEN` (`restore.restoredLink="OPEN:"`, `openCount=1`) — 1 check | Pass |
| 8 | **Regression API r8 (124 check, cùng bộ ID)** | Login 11/11 200 (admin/admin2 183/63, ar 27/26, cfo 34/33, crmadmin 64/63…); `ir08.*` 33 (5 role `scope=ALL` 403 `WORKFLOW_SCOPE_FORBIDDEN`, invalid 400, admin/admin2 ALL 200 44=SQL 44, MINE/CANDIDATE khớp SQL); `ir07.*` 34 (spoof 403 `WORKFLOW_ACTOR_MISMATCH`, non-assignee 403, task snapshot y hệt, reassign/claim 200); `iam.*` 15 (cross-tenant `qa-s22-demo` + `qa-s14-crm` admin PUT global `AR_ACCOUNTANT` payload 30 → 409 `IAM_SYSTEM_ROLE_IMMUTABLE`, global role 27→27 `identical=true`, AR 27, audit SUCCESS 1→1 `newRows=[]`, tenant-owned role 201/200/200); `perm.*` 3; `auth.*` 3; `fixture.*` 5 (T1 `128f81f1-…` credit_limit 4000000, T2 `2419a039-…` 4500000, T3 source `126298a7-…` → target `8cc04094-…` source `INACTIVE`, T4 `96c449f0-…` reassign→admin2/claim/3500000); `regression.*` 20 — **124/124**, `baselineIdsMatchR8=true`, `fixtures.settingsBefore.credit_override_enabled=false` | Pass |

**Bằng chứng JSON:** `evidence/qa-2026-12-28-r9/results-api.json` (170 check; `summary.total=170/pass=170/fail=0`; `sections.ir09` tóm tắt; `fixtures.ir09`; `observations.authMeProbe` = 404 `NOT_FOUND`) và `results-ir09.json` (9 fixture + 15 negative + 8 missingTask + 4 completedTask + 8 happyPath + 1 missingLink; mỗi negative/missing/completed kèm snapshot before/after `unchanged=true`; không chứa token/mật khẩu/JWT). Log `.tmp/qa-s14-r9/logs/api-r9.log`; artifact lần chạy đầu giữ `.tmp/qa-s14-r9/logs/api-r9-run1.log` + `results-api-run1.json`/`results-ir09-run1.json` (166/170 do lỗi idempotency key trùng của script QA — không phải lỗi sản phẩm, không dùng làm evidence; ghi §8).

#### R-20 — Browser Dual-Mode r9 (regression R-10…R-12/R-16 trên fixture r9), static/cache/fixtures/evidence & ảnh mới

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA `sdlc-qa` chạy lại bộ browser Dual-Mode r8 trên fixture mới r9 (desktop `1440×1000`, mobile `390×844`) + kiểm static/cache/fixtures/evidence |
| Tiền điều kiện | Fixture UI r9 §0.3 (CLD/CLM/MGD/ODA/ODR) `fixtures-r9.mjs` **8/8 Pass**; image `7658f25155ab`/`1980cdac4640`; token `c7c511cb9cb9192e`; host dist stale r6 (`BUG-837` Low Deferred) |
| AC liên quan | AC-19, AC-20, AC-30, AC-32, AC-33 |
| Kết quả | **Pass** — `results-browser.json` **156/156** (0 Fail; 0 app `console.error`; 7 mock-console HTTP 403 dự kiến; 25 ảnh); `results-static-check.json` **71/71**; `results-cache.json` **7/7**; `results-fixtures.json` **8/8**; `results-evidence-md5.json` 28 PNG unique/cross-dir 0 |

**Các bước**

| # | Kịch bản / check | Actual / expected | Kết quả |
| :--- | :--- | :--- | :--- |
| 1 | **Fixture UI r9** — CLD 5.000.000 (account `99f5adf7-…`), CLM 3.000.000 (account `d1ce4443-…`), MGD (source `35674fe8-…` → target `374061af-…`), ODA (`443960d6-…`), ODR (`9fd8798c-…`); `credit_override_enabled` restore `false` | 5 task `PENDING`, assignee đúng role holder (CFO/CRM_ADMIN); `fixtures-r9` 8/8; `results-fixtures.json` | Pass |
| 2 | **Workflow inbox admin/CRM_ADMIN/CFO desktop + mobile (R-10/R-11/R-12)** — admin ALL 200, role holder chỉ inbox `scope=MINE`, ẩn nút "Tất cả", duyệt merge/credit-limit | admin desktop+mobile: `allResp` 200 `cfoTask=1`/`crmTask=1`, touch mobile 94/0 bad; CRM_ADMIN mobile touch 32/0 bad, desktop không `#workflow-screen-btn-4`; CRM_ADMIN duyệt merge → source `INACTIVE`/archived, target `374061af-f38f-4750-a2ee-03729085f55b`, link `APPROVED`, success banner `Đã xử lý.` + nút đóng `#workflow-screen-btn-close-success` 67.8×32 unique; CFO desktop duyệt credit-limit → `credit_limit=5000000`, pending `null`, link `APPROVED`; CFO mobile → `3000000`, touch 49/0 + success touch 24/0, nút đóng 67.8×40; 0 raw key/emoji, 1 `<h1>`, overflow 0 | Pass |
| 3 | **Order approval drawer CFO (R-11)** — fixture ODA/ODR | pending: panel duyệt `approveBtn=1`/`rejectBtn=1`/`unavailable=0`; payload approve `keys=["action","comment"]`, `hasActorField=false`, 200 `WORKFLOW_TASK_ACTION_SUCCESS` → API `CONFIRMED`/`approval_task_id=null`, UI `ĐÃ XÁC NHẬN`, nút duyệt biến mất; reject thiếu lý do → inline `Vui lòng nhập lý do từ chối.` + `ariaInvalid=true`, không POST; reject có lý do payload không `actor_user_id`, 200 → API `DRAFT`, UI `NHÁP`; 0 console.error | Pass |
| 4 | **i18n 403 + fallback + real API 403 (R-12)** — mock vi/en `WORKFLOW_SCOPE_FORBIDDEN`/`WORKFLOW_ACTOR_MISMATCH`, fallback admin desktop+mobile, real API 403 desktop+mobile (role tenant tạm `QA9_REVOKE_*` cấp rồi thu hồi `workflow:instance:read`) | vi banner `Đóng (Esc)` 67.8×32 unique, en `Close (Esc)` 67.3×32, click đóng → `bannerCount=0`/`btnCount=0`; fallback: `allResp` 403, `mineBefore=1`→`mineAfter=2`, `restoredTasks=4`, alert `"Bạn không có quyền xem toàn bộ công việc."`, mobile overflow 0/h1=1/touch 54/0 & 50/0; real API 403 desktop+mobile: role tạm `66841624-…` (desktop)/`11996660-…` (mobile) 201 → grant 200 → CFO 35 quyền thấy btn4 → revoke 200 → click ALL → 403 thật → reset MINE + reload 200 + alert vi, `restoredTasks=27`, nút đóng 67.8×32 desktop / 67.8×40 mobile, touch 28/0; cleanup role 200 `IAM_ROLE_DELETED`, CFO về 34 quyền (`instanceRead=false`); 0 app console.error | Pass |
| 5 | **Success banner en mock (R-16) + regression CRM (R-12)** | success banner `role="status"` `"Action applied."` + `Close (Esc)` 67.3×32 unique, click đóng → `roleCount=0`; regression admin `/settings/apps/crm/orders?size=20` rows=20, h1=1, footerVisible=true, overflow 0, rawKey=[]; accounts rows=20 overflow 0; 0 console.error/4xx-5xx | Pass |
| 6 | **Static served==image (71/71)** | `static-check-r9.mjs` **71/71**: served==image dist 100% (index `394ed13d97d929b11b5bc646ec35cf36`; 11/11 module `main.js` + 11/11 `styles.css` + 4 i18n crm/workflow + root `main-VPIJLCFV.js`/`styles-7HG2JV2N.css`; workflow `main.js` `389d1de811e0832b034040d13dd0bef3` 387446B, crm `759465b1e8358d94e46bee895f8376a0` 263085B; token served `c7c511cb9cb9192e` == sha256(11 styles) == meta; header no-cache/immutable; 404 module không SPA; old-cache 200/304; i18n host 5060/5060, workflow 5060/5060, crm 6657/6657; host stale r6) | Pass |
| 7 | **Cache browser fresh/warm/old-token/persistent (7/7)** | `cache-check-r9.mjs` **7/7**: fresh `customers?size=20` meta `c7c511cb9cb9192e` + `/modules/crm/styles.css?v=c7c511cb9cb9192e` (DCL 178ms/load 252ms); warm reload DCL 99/107ms asset `no-cache`/root hashed `immutable` + `/apps/workflow` bundle token hiện hành (`inboxTab=true`, `btn4=true`) + fixture state r9 (`05a1de8f`, `COMPLETED`, taskCount 0); old-token `/modules/workflow/styles.css?v=0000000000000000` 200 len 121959 `no-cache` + host i18n có key lỗi; persistent profile reopen `/apps/workflow` visible, meta `c7c511cb9cb9192e`, DCL 631/635ms, 0 console error | Pass |
| 8 | **Evidence md5** | `evidence-md5.mjs`: 28 PNG r9, 28 md5 duy nhất, `dupWithin=0`, cross-dir overlap 0 với 5243 PNG docs khác; 28/28 nhúng trong §4.21 Hình 243–270 + bảng md5 §7; 7 JSON trong thư mục evidence | Pass |

#### R-21 — Backend QA9: full CRM suite + `CrmApprovalTaskBindingIntegrationTest` + workflow contracts + IAM global role trên PostgreSQL 16 + Redis 7 thật

| Thuộc tính | Giá trị |
| :--- | :--- |
| Actor / mục tiêu | QA `sdlc-qa` chạy Maven JUnit 5 + RestAssured trên PostgreSQL 16 + Redis 7 thật, DB/Redis QA9 mới; chứng minh backend image rebuild từ HEAD `dbc7256b` hoạt động đúng toàn bộ và fix `IR-09` có test thật |
| Tiền điều kiện | Baseline `dbc7256b`; DB/Redis QA9 mới: `openerp_test_s14_qa9_crm` (+ `_qa9_append`/`_qa9_backfill`/`_qa9_rls`) + Redis `/9`, `openerp_test_s14_qa9_wf` + Redis `/10`, `openerp_test_s14_qa9_iam` + Redis `/12`; **không** dùng DB Dev `openerp_test_s14_823_crm`/QA8/QA7/live; không H2/mock DB |
| AC liên quan | AC-01, AC-08, AC-12, AC-14, AC-20, AC-21 |
| Kết quả | **Pass** — 3 nhóm test, tổng **111 test Pass** (CRM 100 + workflow 8 + IAM 3), 0 Fail/Error/Skipped, BUILD SUCCESS |

**Các bước**

| # | Lệnh / test | DB/Redis | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `mvn -B -f plugins/pom.xml -pl crm -Dtest='Crm*IntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_qa9_crm -Dcrm.test.redis.index=9 -Dcrm.db.append=openerp_test_s14_qa9_append -Dcrm.db.backfill=openerp_test_s14_qa9_backfill -Dcrm.db.rls=openerp_test_s14_qa9_rls test` | `openerp_test_s14_qa9_crm` (+`_qa9_append`/`_qa9_backfill`/`_qa9_rls`) + Redis `/9` | **26 class / 100 test Pass**, 0 Fail/Error/Skipped, BUILD SUCCESS, 48:50 min (16:17:32–17:06:22 +07) | log `02-crm-full-suite.log`; chạy trọn vẹn không dừng giữa chừng; gồm `CrmApprovalTaskBindingIntegrationTest` **7/7 Pass** (134.6 s) |
| 2 | `mvn -B -f plugins/pom.xml -pl workflow -Dtest='WorkflowCrmContractsIntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC -Dworkflow.test.db=openerp_test_s14_qa9_wf -Dworkflow.test.redis.index=10 test` | `openerp_test_s14_qa9_wf` + Redis `/10` | **8/8 Pass**, 0 Fail/Error/Skipped, BUILD SUCCESS, 52.65 s | log `03-workflow-contracts.log` |
| 3 | `GlobalRolePermissionIsolationApiTest` (env `QUARKUS_DATASOURCE_JDBC_URL` → `openerp_test_s14_qa9_iam`, `OPENERP_TEST_REDIS_HOSTS` → `/12`) | `openerp_test_s14_qa9_iam` + Redis `/12` | **3/3 Pass**, 0 Fail/Error/Skipped, BUILD SUCCESS, 89.1 s | log `07-iam-global-role-isolation.log`; DB tạo mới QA sở hữu (`DROP DATABASE IF EXISTS … WITH (FORCE); CREATE DATABASE … OWNER openerp`, log `05-iam-db-create.log`); Redis `/12` QA8 tồn dư flush về 0 trước IAM (log `06-redis-flush12.log`) |
| 4 | PG snapshot `PG_VERSION` before/after + Redis sizes | `postgres`/Redis | chỉ thêm 3 DB QA9 (openerp_test_s14_qa9_crm, openerp_test_s14_qa9_iam, openerp_test_s14_qa9_wf), 0 DB khác thay đổi/removed (DB phụ `_qa9_append`/`_qa9_backfill`/`_qa9_rls` do test tạo và tự xóa trong lúc chạy, không tồn lưu); Redis `/9` 0→0, `/10` 0→0, `/12` 0→10 | `00-pgversion-before-all.txt`/`00-pgversion-after-all.txt`; `00-summary-r9.txt`; protected DB không đổi |
| 5 | `git diff --stat 4190a05c..dbc7256b` | — | 13 file: 5 service CRM + 2 test CRM + 6 docs (ADR/DES/items/REV) | chỉ file CRM + docs; không backend/UI khác, web source không đổi; jar trong container `openerp-backend` (`/app/lib/main/com.vn9melody.openerp.plugins.plugin-crm-1.0.0-lib.jar` 1.219.628 byte) chứa `CrmWorkflowSupport.requireOpenLinkTask` (+ `CRM_WORKFLOW_LINK_NOT_FOUND`/`VALIDATION_INVALID`) và 4 service tham chiếu `requireOpenLinkTask` ×1 — log `01b-container-jar-check.log` |

**Bằng chứng R-19/R-20/R-21** (Hình 243–270 — toàn bộ 28 ảnh mới r9, nhúng đủ)

![Hình 243 — R-20 — Admin TENANT_ADMIN /apps/workflow desktop: 5 tab, lọc instance fixture merge r9 05a1de8f, click "Tất cả" → scope=ALL 200, task CFO + CRM_ADMIN hiển thị (cfoTask=1/crmTask=1)](evidence/qa-2026-12-28-r9/r9-01-admin-workflow-inbox-all-desktop.png)

*Hình 243 — R-20 — Admin TENANT_ADMIN /apps/workflow desktop: 5 tab, lọc instance fixture merge r9 05a1de8f, click "Tất cả" → scope=ALL 200, task CFO + CRM_ADMIN hiển thị (cfoTask=1/crmTask=1).*

![Hình 244 — R-20 — Admin TENANT_ADMIN /apps/workflow mobile 390×844: lọc instance merge r9 05a1de8f, "Tất cả" scope=ALL 200, cfoTask=1/crmTask=1, overflow 0, touch 94/0 bad](evidence/qa-2026-12-28-r9/r9-02-admin-workflow-inbox-all-mobile.png)

*Hình 244 — R-20 — Admin TENANT_ADMIN /apps/workflow mobile 390×844: lọc instance merge r9 05a1de8f, "Tất cả" scope=ALL 200, cfoTask=1/crmTask=1, overflow 0, touch 94/0 bad.*

![Hình 245 — R-20 — CRM_ADMIN mobile 390×844: chỉ tab inbox, không nút "Tất cả", lọc instance merge r9 05a1de8f, touch 32/0 bad, overflow 0](evidence/qa-2026-12-28-r9/r9-03-crmadmin-workflow-inbox-mobile.png)

*Hình 245 — R-20 — CRM_ADMIN mobile 390×844: chỉ tab inbox, không nút "Tất cả", lọc instance merge r9 05a1de8f, touch 32/0 bad, overflow 0.*

![Hình 246 — R-20 — CRM_ADMIN desktop: chỉ tab inbox, không nút "Tất cả", chỉ gọi inbox?scope=MINE, lọc instance merge r9 05a1de8f](evidence/qa-2026-12-28-r9/r9-04-crmadmin-workflow-inbox-desktop.png)

*Hình 246 — R-20 — CRM_ADMIN desktop: chỉ tab inbox, không nút "Tất cả", chỉ gọi inbox?scope=MINE, lọc instance merge r9 05a1de8f.*

![Hình 247 — R-20 — CRM_ADMIN mở drawer task CUSTOMER_MERGE (fixture r9 6272ce3c): nút Đồng ý/Từ chối, không gọi endpoint admin](evidence/qa-2026-12-28-r9/r9-05-crmadmin-workflow-task-drawer-desktop.png)

*Hình 247 — R-20 — CRM_ADMIN mở drawer task CUSTOMER_MERGE (fixture r9 6272ce3c): nút Đồng ý/Từ chối, không gọi endpoint admin.*

![Hình 248 — R-20 — CRM_ADMIN duyệt merge: task rời inbox, success banner có #workflow-screen-btn-close-success 67.8×32px, source INACTIVE/target 374061af-…, link APPROVED](evidence/qa-2026-12-28-r9/r9-06-crmadmin-workflow-inbox-after-approve-desktop.png)

*Hình 248 — R-20 — CRM_ADMIN duyệt merge: task rời inbox, success banner có #workflow-screen-btn-close-success 67.8×32px, source INACTIVE/target 374061af-…, link APPROVED.*

![Hình 249 — R-20 — CFO desktop: chỉ tab inbox, không nút "Tất cả", lọc instance credit-limit r9 1baccbae, chỉ gọi inbox?scope=MINE](evidence/qa-2026-12-28-r9/r9-07-cfo-workflow-inbox-desktop.png)

*Hình 249 — R-20 — CFO desktop: chỉ tab inbox, không nút "Tất cả", lọc instance credit-limit r9 1baccbae, chỉ gọi inbox?scope=MINE.*

![Hình 250 — R-20 — CFO mở drawer task CREDIT_LIMIT_CHANGE: nút Đồng ý/Từ chối](evidence/qa-2026-12-28-r9/r9-08-cfo-workflow-task-drawer-desktop.png)

*Hình 250 — R-20 — CFO mở drawer task CREDIT_LIMIT_CHANGE: nút Đồng ý/Từ chối.*

![Hình 251 — R-20 — CFO duyệt credit-limit desktop: success banner #workflow-screen-btn-close-success 67.8×32px, credit_limit=5000000, pending null, link APPROVED](evidence/qa-2026-12-28-r9/r9-09-cfo-workflow-inbox-after-approve-desktop.png)

*Hình 251 — R-20 — CFO duyệt credit-limit desktop: success banner #workflow-screen-btn-close-success 67.8×32px, credit_limit=5000000, pending null, link APPROVED.*

![Hình 252 — R-20 — CFO mobile 390×844: chỉ tab inbox, lọc instance credit-limit r9 5c3a61e5, chỉ gọi scope=MINE, overflow 0, touch 49/0 bad](evidence/qa-2026-12-28-r9/r9-10-cfo-workflow-inbox-mobile.png)

*Hình 252 — R-20 — CFO mobile 390×844: chỉ tab inbox, lọc instance credit-limit r9 5c3a61e5, chỉ gọi scope=MINE, overflow 0, touch 49/0 bad.*

![Hình 253 — R-20 — CFO mobile: drawer task CREDIT_LIMIT_CHANGE với nút Đồng ý/Từ chối, touch 34/0 bad](evidence/qa-2026-12-28-r9/r9-11-cfo-workflow-task-drawer-mobile.png)

*Hình 253 — R-20 — CFO mobile: drawer task CREDIT_LIMIT_CHANGE với nút Đồng ý/Từ chối, touch 34/0 bad.*

![Hình 254 — R-20 — CFO mobile duyệt credit-limit: success banner #workflow-screen-btn-close-success 67.8×40px, touch 24/0 bad, credit_limit=3000000, 0 console.error](evidence/qa-2026-12-28-r9/r9-12-cfo-workflow-inbox-after-approve-mobile.png)

*Hình 254 — R-20 — CFO mobile duyệt credit-limit: success banner #workflow-screen-btn-close-success 67.8×40px, touch 24/0 bad, credit_limit=3000000, 0 console.error.*

![Hình 255 — R-20 — CFO mở drawer đơn chờ duyệt desktop (fixture r9): panel Phê duyệt + nút Duyệt/Từ chối, unavailable=0](evidence/qa-2026-12-28-r9/r9-13-cfo-order-approval-pending-desktop.png)

*Hình 255 — R-20 — CFO mở drawer đơn chờ duyệt desktop (fixture r9): panel Phê duyệt + nút Duyệt/Từ chối, unavailable=0.*

![Hình 256 — R-20 — CFO duyệt đơn: payload không actor_user_id, 200, trạng thái ĐÃ XÁC NHẬN, approval_task_id=null, nút duyệt biến mất](evidence/qa-2026-12-28-r9/r9-14-cfo-order-approved-desktop.png)

*Hình 256 — R-20 — CFO duyệt đơn: payload không actor_user_id, 200, trạng thái ĐÃ XÁC NHẬN, approval_task_id=null, nút duyệt biến mất.*

![Hình 257 — R-20 — CFO từ chối đơn có lý do: payload REJECT không actor_user_id, 200, trạng thái NHÁP](evidence/qa-2026-12-28-r9/r9-15-cfo-order-rejected-desktop.png)

*Hình 257 — R-20 — CFO từ chối đơn có lý do: payload REJECT không actor_user_id, 200, trạng thái NHÁP.*

![Hình 258 — R-20 — Regression CRM: Admin mở /settings/apps/crm/orders?size=20 — 20 dòng, 1 h1, footer visible, overflow 0](evidence/qa-2026-12-28-r9/r9-16-regression-admin-orders-desktop.png)

*Hình 258 — R-20 — Regression CRM: Admin mở /settings/apps/crm/orders?size=20 — 20 dòng, 1 h1, footer visible, overflow 0.*

![Hình 259 — R-20 — Mock 403 WORKFLOW_SCOPE_FORBIDDEN (vi) desktop: banner i18n, #workflow-screen-btn-close-error 67.8×32px unique, click đóng xóa banner](evidence/qa-2026-12-28-r9/r9-17-i18n-vi-scope-forbidden-mock.png)

*Hình 259 — R-20 — Mock 403 WORKFLOW_SCOPE_FORBIDDEN (vi) desktop: banner i18n, #workflow-screen-btn-close-error 67.8×32px unique, click đóng xóa banner.*

![Hình 260 — R-20 — Mock 403 WORKFLOW_ACTOR_MISMATCH (en): banner "You cannot act on behalf of another user.", nút đóng Close (Esc) 67.3×32px, task vẫn PENDING](evidence/qa-2026-12-28-r9/r9-18-i18n-en-actor-mismatch-mock.png)

*Hình 260 — R-20 — Mock 403 WORKFLOW_ACTOR_MISMATCH (en): banner "You cannot act on behalf of another user.", nút đóng Close (Esc) 67.3×32px, task vẫn PENDING.*

![Hình 261 — R-20 — Mock 403 fallback admin desktop: allResp=403, mineBefore=1/mineAfter=2, restoredTasks=4, nút đóng #workflow-screen-btn-close-error 67.8×32px](evidence/qa-2026-12-28-r9/r9-19-i18n-scope-forbidden-fallback-mock.png)

*Hình 261 — R-20 — Mock 403 fallback admin desktop: allResp=403, mineBefore=1/mineAfter=2, restoredTasks=4, nút đóng #workflow-screen-btn-close-error 67.8×32px.*

![Hình 262 — R-20 — Cache fresh: /settings/apps/crm/customers?size=20 — meta token c7c511cb9cb9192e, styles.css?v=token, 0 console.error, DCL 178ms/load 252ms](evidence/qa-2026-12-28-r9/r9-20-cache-fresh-customers.png)

*Hình 262 — R-20 — Cache fresh: /settings/apps/crm/customers?size=20 — meta token c7c511cb9cb9192e, styles.css?v=token, 0 console.error, DCL 178ms/load 252ms.*

![Hình 263 — R-20 — Cache warm reload + /apps/workflow lọc instance merge r9 05a1de8f + trạng thái COMPLETED: bundle token hiện hành, admin 5 tab, 0 lỗi](evidence/qa-2026-12-28-r9/r9-21-cache-warm-workflow.png)

*Hình 263 — R-20 — Cache warm reload + /apps/workflow lọc instance merge r9 05a1de8f + trạng thái COMPLETED: bundle token hiện hành, admin 5 tab, 0 lỗi.*

![Hình 264 — R-20 — Cache persistent profile reopen: /apps/workflow ALL (filter CANCELLED), token khớp, DCL 631/635ms, 0 console.error](evidence/qa-2026-12-28-r9/r9-22-cache-persistent-workflow-all.png)

*Hình 264 — R-20 — Cache persistent profile reopen: /apps/workflow ALL (filter CANCELLED), token khớp, DCL 631/635ms, 0 console.error.*

![Hình 265 — R-20 — Mock 403 WORKFLOW_SCOPE_FORBIDDEN (en) desktop: banner "You do not have permission to view all tasks.", nút đóng Close (Esc) 67.3×32px, click xóa](evidence/qa-2026-12-28-r9/r9-23-i18n-en-scope-forbidden-mock.png)

*Hình 265 — R-20 — Mock 403 WORKFLOW_SCOPE_FORBIDDEN (en) desktop: banner "You do not have permission to view all tasks.", nút đóng Close (Esc) 67.3×32px, click xóa.*

![Hình 266 — R-20 — Mock 403 fallback mobile 390×844: nút #workflow-screen-btn-close-error 67.8×40px, touch 54/0 bad, reset MINE + reload 200](evidence/qa-2026-12-28-r9/r9-24-scope-forbidden-fallback-mobile.png)

*Hình 266 — R-20 — Mock 403 fallback mobile 390×844: nút #workflow-screen-btn-close-error 67.8×40px, touch 54/0 bad, reset MINE + reload 200.*

![Hình 267 — R-20 — Real API 403 desktop (role tenant tạm QA9_REVOKE_* bị thu hồi workflow:instance:read): 403 thật → reset MINE + reload 200 + alert vi, nút đóng 67.8×32px, restoredTasks=27](evidence/qa-2026-12-28-r9/r9-25-real-api-403-scope-forbidden-desktop.png)

*Hình 267 — R-20 — Real API 403 desktop (role tenant tạm QA9_REVOKE_* bị thu hồi workflow:instance:read): 403 thật → reset MINE + reload 200 + alert vi, nút đóng 67.8×32px, restoredTasks=27.*

![Hình 268 — R-20 — Sau khi click #workflow-screen-btn-close-error trên mobile fallback: banner lỗi và nút đóng đã xóa (bannerCount=0/btnCount=0)](evidence/qa-2026-12-28-r9/r9-26-scope-forbidden-fallback-mobile-closed.png)

*Hình 268 — R-20 — Sau khi click #workflow-screen-btn-close-error trên mobile fallback: banner lỗi và nút đóng đã xóa (bannerCount=0/btnCount=0).*

![Hình 269 — R-20 — Success banner en mock desktop: role="status" "Action applied.", #workflow-screen-btn-close-success 67.3×32px unique, click đóng xóa banner](evidence/qa-2026-12-28-r9/r9-27-bug840-success-banner-en-mock-desktop.png)

*Hình 269 — R-20 — Success banner en mock desktop: role="status" "Action applied.", #workflow-screen-btn-close-success 67.3×32px unique, click đóng xóa banner.*

![Hình 270 — R-20 — Real API 403 mobile 390×844: 403 thật → reset MINE + reload 200, nút đóng #workflow-screen-btn-close-error 67.8×40px, touch 28/0 bad, restoredTasks=27](evidence/qa-2026-12-28-r9/r9-28-real-api-403-scope-forbidden-mobile.png)

*Hình 270 — R-20 — Real API 403 mobile 390×844: 403 thật → reset MINE + reload 200, nút đóng #workflow-screen-btn-close-error 67.8×40px, touch 28/0 bad, restoredTasks=27.*


### 4.22. Retest vòng 10 — carry-over Sprint 14→15 (`BUG-815`/`832`/`835`/`836`/`837`, `TASK-824..828`), baseline `c6d55568`

**Baseline/môi trường:** HEAD `c6d55568280b05d2a075560797084096938c99d3` branch `fix/sprint-14-carryover-bugs`; backend image `434312fe9ab4` + web image `498f3b72076d` (rebuild từ HEAD, giữ nguyên PostgreSQL 16/Redis 7.2/volume, 4/4 SME healthy; `qa10-redis` port 16379); token `eaaea3ae5f4fdd25`; host dist rebuild `node scripts/build-web-sme.mjs` exit 0 (531.0s) → host == image == served 435/435; Flyway `V12.15.1`; DB/Redis QA10 mới (`openerp_test_s14_qa10_inv` + `/10`, `openerp_test_s14_qa10_crm` + `_qa10_append`/`_qa10_backfill`/`_qa10_rls` + `/9`); API live tenant `qa-s14-crm`; không H2/mock DB, không sửa code sản phẩm/không commit/push.

| Flow | Nội dung | Kết quả | Bằng chứng chính |
| :--- | :--- | :--- | :--- |
| R-22 | `BUG-815` — bin-aware availability/reservation SIMPLE/FULL_TREE/NONE + migration/RLS/Entity Registry + inventory full suite | **Pass** | §4.22.1; `results-api.json` 35/35; `results-backend.json`; `results-deploy-check.txt`; Hình 271–286 (regression) |
| R-23 | `BUG-832` — receivables aging race: parallel summary/customers + outbox/processed + browser fresh/warm | **Pass** | §4.22.2; `results-api.json` 11/11; `results-cache.json` 9/9; `results-backend.json`; Hình 284–286 |
| R-24 | `BUG-835` — PageHeader mobile h1 đủ tiêu đề Leads + regression shared header/CRM/Inventory/Core/Employee; **phát hiện hồi quy mới mobile Receivables** | **Fail** | §4.22.3; `results-browser.json` 42/43 (`browser.390x844.crm-receivables` Fail); `results-new-finding.json`; Hình 271–283 |
| R-25 | `BUG-836` — docs-only AC-21/CONF 3.1 ↔ DES-API 1.4 ↔ TRACE 1.3 ↔ code, code diff 0, version history | **Pass** | §4.22.4; `results-bug836-crosscheck.json`; `check-docs` 0 lỗi |
| R-26 | `BUG-837` — Tailwind explicit content scope: host rebuild == image == served, token/selector/CSS utilities, cache headers, fresh/warm/old-token/persistent | **Pass** | §4.22.5; `results-static-check.json` 36/36; `results-cache.json` 9/9; Hình 284–286 |

#### 4.22.1. R-22 — `BUG-815` bin-aware availability/reservation (Pass)

- **Backend (PostgreSQL 16 + Redis 7 thật, QA10):** inventory full suite **19 class / 60 test Pass**, 0 Fail/Error/Skipped, BUILD SUCCESS 6:07 min (`19:53:42–19:59:52 +07`, log `01-inventory-full-suite.log`); gồm `InventoryBinReservationIntegrationTest` **6/6** (133.9s: availability/reserve/allocation/shortage across bins; one ReservedLine per request line in order; release replay/conflict/cancel/partial; expire/consume buckets; concurrent reserve shared bin exactly one; receipt without bin on SIMPLE + NONE legacy) — DB `openerp_test_s14_qa10_inv` + `qa10-redis` `/10`.
- **Migration/RLS/Registry (live DB):** `V12.15.1|inventory reservation bin allocations|t`; `stock_reservations.bin_allocations` `jsonb` nullable; `chk_res_bin_allocations_array` check `bin_allocations IS NULL OR jsonb_typeof(bin_allocations) = 'array'`; RLS `t|t` + 1 policy + grants/column privileges cho `openerp_app`; `sys_entity_registry` `inventory|StockReservation|stock_reservations|t` (có `binAllocations`); 11 module ACTIVE — `results-deploy-check.txt`.
- **API live (`api-r10`, 35/35):**
  - `SIMPLE`: kho bin + 2 bin nhập 3 + 2 → availability `on_hand=5 reserved=0 available=5`; confirm SO qty 4 → **200 `CRM_SALES_ORDER_CONFIRMED`** `CONFIRMED/STOCK_RESERVED`, 1 reservation line; `bin_allocations` array count 2 total 4 (`A:3`, `B:1`); balances `A 3/3/0`, `B 2/1/1`; cancel → **200 `CRM_SALES_ORDER_CANCELLED`** `CANCELLED/RELEASED released=4`, bucket về `reserved=0 available=3/2`, availability 5; confirm qty 6 → **422 `CRM_ORDER_INSUFFICIENT_STOCK`** `params.available=5 requested=6`, đơn giữ `DRAFT`, không tạo reservation.
  - `FULL_TREE`: cùng kết quả (availability 5; qty 4 confirm 200 allocation `A:3,B:1`; balances `3/3/0` và `2/1/1`; cancel 200 release 4 về available 3/2; qty 6 422 `available=5 requested=6` DRAFT).
  - `NONE` (regression): confirm qty 4 → 200 `CONFIRMED/STOCK_RESERVED`, `bin_allocations=null`, balances `NULL 5/4/1`; cancel 200 release 4 về `5/0/5`; qty 6 → 422 `available=5 requested=6`; không hồi quy hành vi cũ.

#### 4.22.2. R-23 — `BUG-832` receivables aging race (Pass)

- **Backend:** `CrmReceivablesAgingConcurrencyIntegrationTest` **1/1** (71.74s, test `concurrentAgingRequestsAreIdempotentAcrossRounds`) trong CRM full suite; `CrmSlaService.evaluateReceivables` khóa dòng `CrmAccount` `PESSIMISTIC_WRITE` theo thứ tự UUID trước khi check/ghi `crm_processed_events` + outbox.
- **API live (`api-r10`, 11/11):** tạo mới 2 account quá hạn A/B (`SO-00093`/`SO-00094` DELIVERED + ledger; chưa có processed/outbox); chạy **5 vòng song song** (vòng 1–4 mỗi vòng 1 cặp `aging/summary` + `aging/customers`; vòng 5 burst 2 cặp) = **12 request**, tất cả **200** với code `CRM_RECEIVABLE_AGING_SUMMARY_SUCCESS` / `CRM_RECEIVABLE_AGING_CUSTOMERS_SUCCESS` (latency ~178–816ms, trung bình ~489ms); `crm_processed_events` **2** (1/account), outbox **2** (1/account), `dupProcessed=0`, `dupOutbox=0`; sequential reload 4 request đều 200, summary/customers ổn định; backend log window 13:13:08Z 65 dòng: `duplicateKey=0`, `errors=0`; kiểm độc lập log từ 13:10:00Z (392 dòng): 0 `duplicate key`/`uq_crm_processed_events`/`ERROR`/`500`.
- **Browser fresh/warm (`cache-check-r10`, 9/9):** fixture C/D (`SO-00095`/`SO-00096`) chưa có processed/outbox; fresh mở `/settings/apps/crm/receivables` lần đầu → cả `aging/summary` + `aging/customers` **200** (parallel), rows 43, h1=1, overflow 0, 0 app `console.error`/pageerror, meta token + styles `?v=`; sau đó processed 2 (1/account), outbox 2, dup 0; backend log 36 dòng `dupCount=0`; warm reload cả 2 aging 200, footer visible, 0 console; persistent profile reopen `/settings/apps/crm/contracts` meta token hiện hành, DCL 174ms, h1=1, overflow 0, 0 console; ảnh `r10-cache-01..03` (Hình 284–286).

#### 4.22.3. R-24 — `BUG-835` PageHeader mobile + regression (Fail)

- **Phần đạt (`BUG-835` trên Leads):** `src/frontend/shared/components/page-header/page-header.component.html` bỏ `truncate`, dùng `whitespace-normal break-words text-sm ... leading-5`; mobile `390×844` `/settings/apps/crm/leads`: `<h1 id="crm-lead-header-title">` **"Khách hàng tiềm năng"** đủ chữ, `rect 85×60`, 3 line rects, `whiteSpace=normal`, `overflow=visible`, `textOverflow=clip`, `fullyVisible=true`; footer `#crm-lead-list-footer` 725–835 trong viewport; overflow 0; touch 96/0 bad; desktop `1440×1000` 1 dòng 186×20; rail `840×700` 2 dòng 150×40 footer 645–687 — Hình 271–273.
- **Regression các màn khác:** browser r10 quét 4 viewport (`1440×1000`, `1366×768`, `840×700`, `390×844`): CRM leads/customers/orders, inventory home/stock, core `/settings/modules`, employee (shadow DOM), roles; mọi màn đạt overflow 0, 1 `<h1>` (trừ Receivables mobile), footer trong viewport, 0 raw key/emoji/uuid/tech, 0 app console error, touch 0 bad (leads 96, customers 97, orders 98, receivables 81, inventory-home 92, inventory-stock 75, core-modules 66, employee 3) — Hình 274–283.
- **Phần FAIL — hồi quy mới:** mobile `390×844` `/settings/apps/crm/receivables`: `<h1 id="crm-receivable-header-title">` **"Công nợ phải thu"** bị ép `clientWidth=0`/`scrollWidth=11`, `height=260` (13 line rects, mỗi dòng 1 ký tự dọc), header cao **273px**; footer `#crm-receivable-list-footer` rect `top=875 bottom=985` > viewport `844`, `visible=false`; `docScrollH=844 == innerH=844`, `scrollable=false` → bảng/footer không cuộn tới được; `browser.390x844.crm-receivables` **Fail** (expected: 1 h1 + stable titleId + footer visible; actual `h1:0`, footerVisible false, overflow 0, touchBad 0). Tiêm runtime-only CSS `truncate` cũ (không sửa source): title height 20, header **53px**, footer **725–835** visible → xác nhận hồi quy do fix `BUG-835` gây ra trên màn có nhiều nút action cạnh h1 — `results-new-finding.json`, ảnh `r10-06` (Hình 276). **Kết luận:** `BUG-835` **Fail**; 10 màn mobile đo bổ sung chỉ Receivables lỗi, 9 màn còn lại title 20–60px/footer 725–835; đề xuất PM cấp **`BUG-842` (High)** + **`TASK-829`** cho Developer; không sign-off retest carry-over.

#### 4.22.4. R-25 — `BUG-836` docs-only reconciliation (Pass)

- **Code không đổi:** `git diff a74c95c6..c6d55568 -- plugins/crm/src/main/java/com/vn9melody/openerp/plugins/crm/service/CrmAccountService.java` = **0 byte**; điều kiện code `CrmAccountService.java:703-727`: `if (sourceOpen.signum() > 0 && approvedLink == null) { ... open workflow / PENDING_APPROVAL ... }`.
- **Văn bản đồng bộ:** `CONF-S14-001` **3.1** `AC-21`: "`Customer Merge` vào SoD/workflow `crm.customer_merge` khi có công nợ mở và chưa có phê duyệt workflow (không tự gộp nếu có công nợ mở khi chưa duyệt)"; `DES-API-S14-001` **1.4** §5.3 + §5.19.3 nêu `sourceOpen.signum() > 0 && approvedLink == null`; `TRACE-S14-001` **1.3** §7.5 khớp; `DES-ARCH-S14-001` **1.3**, `DES-DB-S14-001` **1.3**, `ADR-S14-002` **1.4**, `DEP-CRM-001` **1.7** giữ lịch sử version; không đổi scope/AC/hành vi, không tạo approval mới.
- **Kiểm chứng:** `results-bug836-crosscheck.json` — 6/6 `docChecks` true (`confAc21Matches`, `desApi53Matches`, `desApi5193Matches`, `trace75Matches`, `codeConditionMatches`, `noCodeDiffFromParent`), `allChecksPass=true`; version histories giữ nguyên 1.0–bản hiện hành; `check-docs.mjs` 0 lỗi (log `.tmp/qa-s14-r10/logs/check-docs-after.log`).

#### 4.22.5. R-26 — `BUG-837` Tailwind content scope / host == image == served (Pass)

- **Host rebuild:** `node scripts/build-web-sme.mjs` exit 0, 531.0s, 11 module bundles merged, inject `openerp-build-token=eaaea3ae5f4fdd25` (`04-host-web-build.log`).
- **Static (`static-check-r10`, 36/36):** image dist trích từ `openerp/openerp-web:sme-local` (`50x.html` stock nginx ngoài dist, loại trừ minh bạch); host vs image **435/435 file** khớp (hostOnly 0/imageOnly 0/md5Mismatch 0); token host == image == served **`eaaea3ae5f4fdd25`**; index md5 **`800be1464f0eb9f606002d79db9e09b4`** cả 3 nơi; served all 435/435 == image; root `styles-3RB5BEOW.css` 74,592 bytes, selectors **833/833**, hostOnly **0**, imageOnly **0**, servedVsImage **0**; 11/11 module `main.js` + `styles.css` served == host == image, selector diff 0 (crm `main.js` `e1f773f29bfcc9b54ce24a4f0abf9237` 263,085B / `styles.css` `72dc8203cc4dc54322abd2688212e518` 82,778B; inventory main `8d12a56caf27e80701454cd95377961a` 1,236,548B / styles `caba76fd37fe3c9d5bf43aa7990cef10` 96,857B; workflow main `a739a662aa9ef06054124cda68845112` 387,469B / styles `df5cca8ddf1e0124ca9520c841005e4a` 79,921B); 4 utility bắt buộc có mặt (`text-[11px]`, `max-h-[520px]`, `w-[140px]`, `xl:grid-cols-[260px_360px_minmax(0,1fr)]`); token served == sha256(served module styles); 17 endpoint kiểm header `Cache-Control: no-cache` (root/index/SPA deep-link/module main/styles kể cả `?v=0000000000000000`/i18n/favicon), `/main-7YTUWRQ6.js` `public, max-age=31536000, immutable`; stale ETag index → 200 `no-cache` md5 hiện hành; old-token CRM styles → 200 md5 `72dc8203cc4dc54322abd2688212e518` `no-cache`; current ETag → 304 `no-cache`; 404 module `text/html` 153B không SPA; SPA deep link 200 md5 index; i18n parity host 5060/5060, crm 6657/6657, workflow 5060/5060.
- **Browser/cache:** `bug837.browser.*` Pass — meta token == expected; CSS link `/modules/crm/styles.css?v=eaaea3ae5f4fdd25` + in-app-notification; computed `text-[11px]` trên button "Tổng quan" = **11px**; CSSOM có đủ 4 utility; `/settings/roles` desktop computed `gridTemplateColumns="260px 360px 524px"`, `maxHeight="520px"`; 0 console/page error; cache `9/9` (fresh/warm/old-token/stale-ETag/persistent DCL 174ms, root resources transfer 0, 0 app console) — Hình 284–286.


**Ảnh nghiệm thu r10 (16 ảnh nhúng đủ — Hình 271–286):**

![Hình 271 — R-24 (BUG-835) — Leads mobile 390×844: h1 đủ "Khách hàng tiềm năng" 3 dòng 85×60, footer 725–835, overflow 0](evidence/qa-2026-12-28-r10/r10-01-bug835-leads-mobile.png)

*Hình 271 — R-24 (BUG-835) — Leads mobile 390×844: h1 đủ "Khách hàng tiềm năng" 3 dòng 85×60, footer 725–835, overflow 0.*


![Hình 272 — R-24 (BUG-835) — Leads desktop 1440×1000: h1 1 dòng 186×20, footer 929–987](evidence/qa-2026-12-28-r10/r10-02-bug835-leads-desktop.png)

*Hình 272 — R-24 (BUG-835) — Leads desktop 1440×1000: h1 1 dòng 186×20, footer 929–987.*


![Hình 273 — R-24 (BUG-835) — Leads rail 840×700: h1 2 dòng 150×40, footer 645–687](evidence/qa-2026-12-28-r10/r10-03-bug835-leads-840x700.png)

*Hình 273 — R-24 (BUG-835) — Leads rail 840×700: h1 2 dòng 150×40, footer 645–687.*


![Hình 274 — R-24 regression — CRM Customers mobile 390×844: h1 78×40, footer 725–835, touch 97/0 bad](evidence/qa-2026-12-28-r10/r10-04-reg-crm-customers-mobile.png)

*Hình 274 — R-24 regression — CRM Customers mobile 390×844: h1 78×40, footer 725–835, touch 97/0 bad.*


![Hình 275 — R-24 regression — CRM Orders desktop 1440×1000: h1 1, footer 929–987, overflow 0](evidence/qa-2026-12-28-r10/r10-05-reg-crm-orders-desktop.png)

*Hình 275 — R-24 regression — CRM Orders desktop 1440×1000: h1 1, footer 929–987, overflow 0.*


![Hình 276 — R-24 regression FAIL — CRM Receivables mobile 390×844: h1 dọc width 0/cao 260px 13 dòng, header 273px, footer 875–985 ngoài viewport 844 (đề xuất BUG-842 High)](evidence/qa-2026-12-28-r10/r10-06-reg-crm-receivables-mobile.png)

*Hình 276 — R-24 regression FAIL — CRM Receivables mobile 390×844: h1 dọc width 0/cao 260px 13 dòng, header 273px, footer 875–985 ngoài viewport 844 (đề xuất BUG-842 High).*


![Hình 277 — R-24 regression — Inventory Stock desktop 1440×1000: h1 1, footer 929–987, overflow 0](evidence/qa-2026-12-28-r10/r10-07-reg-inventory-stock-desktop.png)

*Hình 277 — R-24 regression — Inventory Stock desktop 1440×1000: h1 1, footer 929–987, overflow 0.*


![Hình 278 — R-24 regression — Inventory Home mobile 390×844: h1 93×40, overflow 0, touch 92/0 bad](evidence/qa-2026-12-28-r10/r10-08-reg-inventory-home-mobile.png)

*Hình 278 — R-24 regression — Inventory Home mobile 390×844: h1 93×40, overflow 0, touch 92/0 bad.*


![Hình 279 — R-24 regression — Employee (shadow DOM) desktop 1440×1000: h1 #employee-screen-title "Nhân sự", 0 console](evidence/qa-2026-12-28-r10/r10-09-reg-employee-desktop.png)

*Hình 279 — R-24 regression — Employee (shadow DOM) desktop 1440×1000: h1 #employee-screen-title "Nhân sự", 0 console.*


![Hình 280 — R-24 regression — Employee (shadow DOM) mobile 390×844: h1 1, touch 3/0 bad, overflow 0](evidence/qa-2026-12-28-r10/r10-10-reg-employee-mobile.png)

*Hình 280 — R-24 regression — Employee (shadow DOM) mobile 390×844: h1 1, touch 3/0 bad, overflow 0.*


![Hình 281 — R-24 regression — Core /settings/modules desktop 1440×1000: h1 1, overflow 0](evidence/qa-2026-12-28-r10/r10-11-reg-core-modules-desktop.png)

*Hình 281 — R-24 regression — Core /settings/modules desktop 1440×1000: h1 1, overflow 0.*


![Hình 282 — R-24 regression — Core /settings/modules mobile 390×844: h1 1, touch 66/0 bad, overflow 0](evidence/qa-2026-12-28-r10/r10-12-reg-core-modules-mobile.png)

*Hình 282 — R-24 regression — Core /settings/modules mobile 390×844: h1 1, touch 66/0 bad, overflow 0.*


![Hình 283 — R-26 (BUG-837) — Core /settings/roles desktop 1440×1000: grid computed 260px 360px 524px, maxHeight 520px, CSS utilities](evidence/qa-2026-12-28-r10/r10-13-reg-core-roles-utilities-desktop.png)

*Hình 283 — R-26 (BUG-837) — Core /settings/roles desktop 1440×1000: grid computed 260px 360px 524px, maxHeight 520px, CSS utilities.*


![Hình 284 — R-23/R-26 cache fresh — Receivables first open: parallel aging 200/200, rows 43, h1 1, overflow 0, 0 app console, token meta/styles ?v=](evidence/qa-2026-12-28-r10/r10-cache-01-fresh-receivables.png)

*Hình 284 — R-23/R-26 cache fresh — Receivables first open: parallel aging 200/200, rows 43, h1 1, overflow 0, 0 app console, token meta/styles ?v=.*


![Hình 285 — R-23/R-26 cache warm — Receivables reload: aging 200/200, footer visible, 0 console, events 1/account](evidence/qa-2026-12-28-r10/r10-cache-02-warm-receivables.png)

*Hình 285 — R-23/R-26 cache warm — Receivables reload: aging 200/200, footer visible, 0 console, events 1/account.*


![Hình 286 — R-26 cache persistent — profile reopen /settings/apps/crm/contracts: visible, meta token, DCL 174ms, overflow 0, 0 console](evidence/qa-2026-12-28-r10/r10-cache-03-persistent-contracts.png)

*Hình 286 — R-26 cache persistent — profile reopen /settings/apps/crm/contracts: visible, meta token, DCL 174ms, overflow 0, 0 console.*



### 4.23. Retest vòng 11 — carry-over Sprint 14→15 sau fix `BUG-842`/`TASK-829` (`BUG-815`/`832`/`835`/`836`/`837` + `BUG-842`, `TASK-824..829`), baseline `0f9a9ed0`

**Baseline/môi trường:** HEAD `0f9a9ed0bb36699044e64106f86f0ea6a4b043b1` branch `fix/sprint-14-carryover-bugs`; working tree `STATUS_LINES=0`; diff từ r10 `c6d55568` 42 file — **code sản phẩm duy nhất** `src/frontend/shared/components/page-header/page-header.component.html` (2 dòng: title container `min-w-0` → `min-w-24`, action wrapper thêm `max-w-full`); docs/items/evidence r10 + `BUG-842`/`TASK-829`; **backend/migration/inventory/CRM source 0 file đổi**. Host rebuild `node scripts/build-web-sme.mjs` exit 0 (191.3s, 11 module bundles) token **`d4c0b063f94a0b0e`**; web image `openerp/openerp-web:sme-local` **`6f131b91b6d6`** rebuild từ HEAD (`docker compose build web` → `up -d --no-deps web` recreate container healthy), backend image **giữ `434312fe9ab4`** (source không đổi); 4/4 SME healthy; Flyway `V12.15.1`; giữ nguyên PostgreSQL 16/Redis 7.2/volume (không reset); không H2/mock DB; không sửa code sản phẩm/không commit/push.

| Flow | Nội dung | Kết quả | Bằng chứng chính |
| :--- | :--- | :--- | :--- |
| R-27 | `BUG-842`/`BUG-835` — PageHeader mobile Receivables **fixed** (h1 144×20/1 dòng, header 81px, footer 725–835, overflow 0) + Leads mobile/desktop/rail/840×560 không hồi quy | **Pass** | §4.23.1; `results-browser.json` (bug842 4/4, bug835 3/3); Hình 287–290, 309 |
| R-28 | Regression Dual-Mode 18 màn (14 CRM + inventory 2 + core modules/roles) × 4 viewport + 840×560 + employee shadow DOM 2 viewport + 1 redirect mobile: 1 h1 + stable titleId, footer visible, overflow 0, touch ≥40, 0 raw key/emoji, 0 console.error | **Pass** | §4.23.2; `results-browser.json` 95/95; Hình 291–308 |
| R-29 | `BUG-815` — bin-aware availability/reservation SIMPLE/FULL_TREE/NONE live API r11 (fixture mới) + r10 backend carry-forward diff proof | **Pass** | §4.23.3; `results-api.json` bug815 35/35; `results-backend-carryforward.json`; `results-deploy-check.txt` |
| R-30 | `BUG-832` — parallel aging summary/customers nhiều vòng (fixture A/B mới) + browser fresh/warm G/H (parallel 200, 1 processed/outbox/account, 0 dup/500) | **Pass** | §4.23.4; `results-api.json` bug832 11/11; `results-cache.json` 9/9; `results-backend-carryforward.json`; Hình 310–311 |
| R-31 | `BUG-836` docs cross-check 6/6 + `BUG-837` served==host==image 435/435, token/selector/utility/cache headers, browser CSSOM/grid/max-h, fresh/warm/persistent | **Pass** | §4.23.5; `results-bug836-crosscheck.json`; `results-static-check.json` 37/37; `results-cache.json` 9/9; Hình 306, 310–312 |

#### 4.23.1. R-27 — `BUG-842`/`BUG-835` PageHeader mobile (Pass)

- **Receivables mobile `390×844` (Fixed):** `#crm-receivable-header-title` "Công nợ phải thu" **144×20 / 1 dòng** (`lineCount=1`, `clientWidth=scrollWidth=144`, `whiteSpace=normal`, `overflow=visible`, `textOverflow=clip`, `fullyVisible=true`, `sameIdElements=1`); header `#crm-receivable-header` **374×81** (r10: 273px); footer `#crm-receivable-list-footer` `top=725 bottom=835 left=9 right=381` trong viewport `390×844` (`visible=true`); `overflowPx=0`; `h1` visible **1**; touch audit **81/0 bad**; **0 `console.error`**; stable `titleId` giữ nguyên — ảnh r11-01 (Hình 287).
- **Receivables desktop `1440×1000`:** h1 144×20/1 dòng, header 1160×45, footer visible, overflow 0, 0 console — `bug842.desktop.no-regression` Pass (Hình 291).
- **Leads `BUG-835` không hồi quy:** mobile `390×844` `#crm-lead-header-title` "Khách hàng tiềm năng" đủ **85×60 / 3 dòng**, `fullyVisible=true`, không ellipsis/clip, footer 725–835, overflow 0, touch 96/0; desktop `1440×1000` **186×20 / 1 dòng**; rail `840×700` **150×40 / 2 dòng** — Hình 288–290.
- **Low viewport `840×560`:** Leads + Receivables 1 `<h1>`, footer `505–547` trong viewport 560, overflow 0, 0 console — `browser.840x560.*` 3/3 Pass; ảnh r11-23 (Hình 309).

#### 4.23.2. R-28 — Regression Dual-Mode 18 màn × 4 viewport + employee/core (Pass)

- **Ma trận 18 màn** (`crm-leads/customers/opportunities/quotations/orders/contracts/returns/tickets/receivables/reports/price-lists/activities/home/settings` + `inventory-home/stock` + `core-modules` + `core-roles`) × `1440×1000`, `1366×768`, `840×700`, `390×844`: tất cả **overflow 0**, **1 visible `<h1>`** với stable `titleId` đúng tiền tố (`#crm-*-header-title`, `#crm-home-title`, `#crm-settings-header-title`, `#inventory-*-title`, `#module-admin-title`, `#settings-roles-title`), footer visible trên 14 màn danh sách (mobile **725–835**, inventory-stock **729–835**; desktop visible), 0 raw key/emoji, 0 `console.error`/pageerror; touch mobile **0 bad** — leads 96, customers 97, opportunities 65, quotations 97, orders 98, contracts 97, returns 96, tickets 71, receivables 81, reports 73, price-lists 56, activities 103, home 47, inventory-home 92, inventory-stock 80, core-modules 66. `crm-settings` trên mobile `390×844` redirect `/settings/apps/crm/settings` → `/settings/apps/crm/home` theo thiết kế (desktop-only screen, `crm-settings-screen.ts` <768px): 1 visible h1 `crm-home-title`, overflow 0, 0 console — `browser.390x844.crm-settings-redirect-home` Pass.
- **Core modules:** desktop `1440×1000` + mobile `390×844` (`/settings/modules?q=CRM` trong ảnh filter state): 1 h1 `#module-admin-title`, overflow 0, 0 raw key/emoji, touch 66/0, 0 console — Hình 304–305.
- **Core roles/utilities:** `/settings/roles` 4 viewport: 1 h1 `#settings-roles-title`, overflow 0, 0 console, grid computed 3 cột `260px 360px 524px` + `maxHeight=520px`; ghi nhận baseline đã biết: raw role code `CRM_ADMIN` và touch mobile **56/283 bad (<40px)** — pre-existing, không hồi quy do PageHeader, r10 không assert scan/touch trên roles (ghi §8) — Hình 306.
- **Employee shadow DOM:** desktop `1366×768` h1 `#employee-screen-title` "Nhân sự" 68×20, header 1086×45, `sameIdElements=1`, overflow 0, 0 raw key/emoji, 0 console — Hình 307; mobile `390×844` mặc định vi "Nhân sự" 1 h1/overflow 0/console 0, ảnh chụp lại ở trạng thái i18n vi→en qua `#core-mobile-nav-language` (h1 "Employees" 82×20, `browser.390x844.employee-locale-en` Pass, touch 3/0 bad, overflow 0, 0 console) — Hình 308.
- **Console-zero:** 6/6 nhóm context (`1440×1000`, `1366×768`, `840×700`, `390×844`, `840×560`, bug837) `consoleErrors=0 pageErrors=0`; tổng `results-browser.json` **95/95 Pass, 0 Fail**.

#### 4.23.3. R-29 — `BUG-815` bin-aware availability/reservation (Pass)

- **Backend carry-forward:** backend/migration/inventory/CRM source diff 0 từ r10 (`results-backend-carryforward.json` — `backendSourceIdentical=true`); kế thừa r10 inventory full **19 class / 60 test Pass** (gồm `InventoryBinReservationIntegrationTest` 6/6 trên PostgreSQL 16 + Redis 7 QA10 thật); image backend giữ `434312fe9ab4`.
- **Migration/RLS/Registry (live DB):** Flyway `V12.15.1` applied; `stock_reservations.bin_allocations` `jsonb` nullable; `chk_res_bin_allocations_array`; RLS `t|t` + 1 policy + grants/column privileges; `sys_entity_registry` `inventory|StockReservation|stock_reservations|t`; 11 module ACTIVE — `results-deploy-check.txt`.
- **API live (`api-r11`, 35/35 — fixture mới):** 3 bộ kho/SKU `WH-00-BIN11-r11my7e357u` (bin `BIN11-SIMPLE-A/B`), `WH-00-TREE11-r11my7e357u` (bin `BIN11-TREE-A/B`), `WH-00-NONE11-r11my7e357u`:
  - `SIMPLE`: availability `on_hand=5 reserved=0 available=5`; confirm SO qty 4 → **200 `CRM_SALES_ORDER_CONFIRMED`** `CONFIRMED/STOCK_RESERVED`, 1 reservation line; `bin_allocations` 2 phần tử total 4 (`A:3`, `B:1`); balances `A 3/3/0`, `B 2/1/1`; cancel → **200 `CRM_SALES_ORDER_CANCELLED`** `CANCELLED/RELEASED released=4`, buckets `A 3/0/3`, `B 2/0/2`, availability 5; confirm qty 6 → **422 `CRM_ORDER_INSUFFICIENT_STOCK`** `params.available=5 requested=6`, đơn `DRAFT`, không reservation.
  - `FULL_TREE`: cùng kết quả (availability 5; qty 4 confirm 200 allocation `A:3,B:1`; balances `3/3/0` & `2/1/1`; cancel 200 release 4 về available 3/2; qty 6 422 `available=5 requested=6` DRAFT).
  - `NONE` (regression): confirm qty 4 → 200 `CONFIRMED/STOCK_RESERVED`, `bin_allocations=null`, balances `NULL 5/4/1`; cancel 200 release 4 về `5/0/5`; qty 6 → 422 `available=5 requested=6`.

#### 4.23.4. R-30 — `BUG-832` receivables aging race (Pass)

- **Backend carry-forward:** CRM full **28 class / 102 test Pass** r10 (gồm `CrmReceivablesAgingConcurrencyIntegrationTest` 1/1) kế thừa — CRM source diff 0.
- **API live (`api-r11`, 11/11):** fixture mới A/B `ACC-QA11-OD-A/B-r11my7e357u` (`SO-00103`/`SO-00104` DELIVERED + ledger; trước chạy `processed=0 outbox=0`); **5 vòng song song** (vòng 1–4 mỗi vòng 1 cặp `aging/summary` + `aging/customers`; vòng 5 burst 2 cặp) = **12 request**, tất cả **200** `CRM_RECEIVABLE_AGING_SUMMARY_SUCCESS` / `CRM_RECEIVABLE_AGING_CUSTOMERS_SUCCESS` (latency 97–823ms, trung bình **305ms**); `crm_processed_events` **2** (1/account), outbox **2** (1/account), `dupProcessed=0`, `dupOutbox=0`; sequential reload 4 request đều 200, summary/customers ổn định; backend log window 57 dòng `duplicateKey=0 errors=0`.
- **Browser fresh/warm (`cache-check-r11`, 9/9):** fixture G/H mới (`ACC-QA11-OD-G/H-r11cmy7emkqx`, `SO-00111`/`SO-00112`, chưa có processed/outbox); fresh mở `/settings/apps/crm/receivables` lần đầu → cả `aging/summary` + `aging/customers` **200** (parallel), **rows 51**, h1=1, overflow 0, 0 app `console.error`/pageerror, meta token + styles `?v=`; sau đó `processed=2` (1/account), outbox 2, dup 0; backend log 36 dòng `dupCount=0`; warm reload cả 2 aging 200, footer visible, 0 console; persistent profile reopen `/settings/apps/crm/orders?size=20` meta token hiện hành, DCL **110ms**/load 113ms, h1=1, overflow 0, 0 console; ảnh r11-cache-01..03 (Hình 310–312).

#### 4.23.5. R-31 — `BUG-836` docs reconciliation + `BUG-837` host==image==served (Pass)

- **`BUG-836` docs-only cross-check:** `results-bug836-crosscheck.json` `allChecksPass=true` (**6/6** `docChecks` true): `CONF-S14-001` 3.1 `AC-21` ↔ `DES-API-S14-001` 1.4 §5.3/§5.19.3 ↔ `TRACE-S14-001` 1.3 §7.5 ↔ code `CrmAccountService.java:703-727` (`sourceOpen.signum() > 0 && approvedLink == null`); `git diff a74c95c6..0f9a9ed0 -- CrmAccountService.java` = **0 byte**; version history giữ nguyên (CONF 3.1, DES-API 1.4, TRACE 1.3, DES-ARCH 1.3, DES-DB 1.3, ADR-S14-002 1.4, DEP-CRM-001 1.7).
- **`BUG-837` static/cache:** host rebuild `node scripts/build-web-sme.mjs` exit 0, **191.3s**, 11 module bundles, token **`d4c0b063f94a0b0e`**; `static-check-r11` **37/37 Pass**: host == image == served **435/435 file** (hostOnly 0/imageOnly 0/md5Mismatch 0); index md5 **`48f7d108ccc702268eda711a7a8605e9`** cả 3 nơi; root `styles-75Q3FL5R.css` **74,638B**, selectors **834/834/834** hostOnly 0/imageOnly 0/servedVsImage 0; 11/11 module main+styles + selector diff 0 (crm `main.js` `89cbd406c85879b2ff5fa45a9e75b307` 263,085B / `styles.css` `eec1f00e631f5c3575046ccd9074f9ac` 82,824B selectors 901; inventory main `b28dd821fb0b9351c35dd6cd36ff5c0c` / styles `07ae19670d6c5c9df01e6b021c6cce3c` 96,903B selectors 1025; workflow main `f4be8f41eae6a3111873e7f185ecff31` / styles `9be779f758cca10762fc68819f4f2264` 79,967B selectors 914; employee main `ea0c155cf1732bc753daef32379a5c20` / styles `98b43b5c19406a81341c031e57786812` 78,376B selectors 891); token served == sha256(11 module styles); utility bắt buộc có đủ 6: 4 utility shared cũ + **`min-w-24` + `max-w-full`** (root + cả 11 module); 18 endpoint header `Cache-Control: no-cache` + root `/main-YVYVRZY6.js` `public, max-age=31536000, immutable`; stale ETag index → 200 md5 hiện hành `no-cache`; old-token CRM styles → 200 md5 `eec1f00e631f5c3575046ccd9074f9ac` 82,824B `no-cache`; current ETag → 304 `no-cache`; 404 module `text/html` 153B không SPA; SPA deep link 200 md5 index; i18n parity host 5060/5060, crm 6657/6657, workflow 5060/5060.
- **`BUG-837` browser:** `bug837.browser.*` Pass — meta token == expected, module CSS links `/modules/in-app-notification/styles.css?v=d4c0b063f94a0b0e` + `/modules/crm/styles.css?v=d4c0b063f94a0b0e`; CSSOM có đủ 6 utility (kể cả `.min-w-24`, `.max-w-full`); computed `text-[11px]` trên button "Tổng quan" = **11px**; `/settings/roles` desktop computed grid 3 cột `260px 360px 524px`, `maxHeight=520px`; 0 console/page error; cache fresh/warm/old-token/stale-ETag/persistent 9/9 — Hình 306, 310–312.

**Ảnh nghiệm thu r11 (26 ảnh nhúng đủ — Hình 287–312):**

![Hình 287 — R-27 (BUG-842/BUG-835) — CRM Receivables mobile 390×844: h1 144×20/1 dòng "Công nợ phải thu", header 81px, footer 725–835, overflow 0, touch 81/0 bad](evidence/qa-2026-12-28-r11/r11-01-bug842-receivables-mobile.png)

*Hình 287 — R-27 (BUG-842/BUG-835) — CRM Receivables mobile 390×844: h1 144×20/1 dòng "Công nợ phải thu", header 81px, footer 725–835, overflow 0, touch 81/0 bad.*

![Hình 288 — R-27 (BUG-835) — Leads mobile 390×844 (?filters=1): h1 "Khách hàng tiềm năng" 85×60/3 dòng, footer 725–835, overflow 0](evidence/qa-2026-12-28-r11/r11-02-bug835-leads-mobile.png)

*Hình 288 — R-27 (BUG-835) — Leads mobile 390×844 (?filters=1): h1 "Khách hàng tiềm năng" 85×60/3 dòng, footer 725–835, overflow 0.*

![Hình 289 — R-27 (BUG-835) — Leads desktop 1440×1000 (?size=50): h1 1 dòng 186×20, footer visible, overflow 0](evidence/qa-2026-12-28-r11/r11-03-bug835-leads-desktop.png)

*Hình 289 — R-27 (BUG-835) — Leads desktop 1440×1000 (?size=50): h1 1 dòng 186×20, footer visible, overflow 0.*

![Hình 290 — R-27 (BUG-835) — Leads rail 840×700 (?filters=1): h1 2 dòng 150×40, footer visible, overflow 0](evidence/qa-2026-12-28-r11/r11-04-bug835-leads-840x700.png)

*Hình 290 — R-27 (BUG-835) — Leads rail 840×700 (?filters=1): h1 2 dòng 150×40, footer visible, overflow 0.*

![Hình 291 — R-28 regression — CRM Receivables desktop 1440×1000: h1 1 dòng 144×20, header 45px, footer visible, overflow 0](evidence/qa-2026-12-28-r11/r11-05-reg-crm-receivables-desktop.png)

*Hình 291 — R-28 regression — CRM Receivables desktop 1440×1000: h1 1 dòng 144×20, header 45px, footer visible, overflow 0.*

![Hình 292 — R-28 regression — CRM Customers mobile 390×844: h1 78×40, footer 725–835, touch 97/0 bad, overflow 0](evidence/qa-2026-12-28-r11/r11-06-reg-crm-customers-mobile.png)

*Hình 292 — R-28 regression — CRM Customers mobile 390×844: h1 78×40, footer 725–835, touch 97/0 bad, overflow 0.*

![Hình 293 — R-28 regression — CRM Orders desktop 1440×1000: h1 1, footer visible, overflow 0](evidence/qa-2026-12-28-r11/r11-07-reg-crm-orders-desktop.png)

*Hình 293 — R-28 regression — CRM Orders desktop 1440×1000: h1 1, footer visible, overflow 0.*

![Hình 294 — R-28 regression — CRM Opportunities desktop 1440×1000: h1 1, footer visible, overflow 0](evidence/qa-2026-12-28-r11/r11-08-reg-crm-opportunities-desktop.png)

*Hình 294 — R-28 regression — CRM Opportunities desktop 1440×1000: h1 1, footer visible, overflow 0.*

![Hình 295 — R-28 regression — CRM Quotations desktop 1440×1000: h1 1, footer visible, overflow 0](evidence/qa-2026-12-28-r11/r11-09-reg-crm-quotations-desktop.png)

*Hình 295 — R-28 regression — CRM Quotations desktop 1440×1000: h1 1, footer visible, overflow 0.*

![Hình 296 — R-28 regression — CRM Contracts mobile 390×844: h1 80×20, footer 725–835, touch 97/0 bad, overflow 0](evidence/qa-2026-12-28-r11/r11-10-reg-crm-contracts-mobile.png)

*Hình 296 — R-28 regression — CRM Contracts mobile 390×844: h1 80×20, footer 725–835, touch 97/0 bad, overflow 0.*

![Hình 297 — R-28 regression — CRM Returns mobile 390×844: h1 75×20, footer 725–835, touch 96/0 bad, overflow 0](evidence/qa-2026-12-28-r11/r11-11-reg-crm-returns-mobile.png)

*Hình 297 — R-28 regression — CRM Returns mobile 390×844: h1 75×20, footer 725–835, touch 96/0 bad, overflow 0.*

![Hình 298 — R-28 regression — CRM Tickets desktop 1440×1000: h1 1, footer visible, overflow 0](evidence/qa-2026-12-28-r11/r11-12-reg-crm-tickets-desktop.png)

*Hình 298 — R-28 regression — CRM Tickets desktop 1440×1000: h1 1, footer visible, overflow 0.*

![Hình 299 — R-28 regression — CRM Reports mobile 390×844: h1 66×20, footer 725–835, touch 73/0 bad, overflow 0](evidence/qa-2026-12-28-r11/r11-13-reg-crm-reports-mobile.png)

*Hình 299 — R-28 regression — CRM Reports mobile 390×844: h1 66×20, footer 725–835, touch 73/0 bad, overflow 0.*

![Hình 300 — R-28 regression — CRM Home mobile 390×844: h1 192×20, touch 47/0 bad, overflow 0](evidence/qa-2026-12-28-r11/r11-14-reg-crm-home-mobile.png)

*Hình 300 — R-28 regression — CRM Home mobile 390×844: h1 192×20, touch 47/0 bad, overflow 0.*

![Hình 301 — R-28 regression — CRM Settings desktop 1440×1000: h1 176×20, overflow 0](evidence/qa-2026-12-28-r11/r11-15-reg-crm-settings-desktop.png)

*Hình 301 — R-28 regression — CRM Settings desktop 1440×1000: h1 176×20, overflow 0.*

![Hình 302 — R-28 regression — Inventory Stock desktop 1440×1000: h1 1, footer visible, overflow 0](evidence/qa-2026-12-28-r11/r11-16-reg-inventory-stock-desktop.png)

*Hình 302 — R-28 regression — Inventory Stock desktop 1440×1000: h1 1, footer visible, overflow 0.*

![Hình 303 — R-28 regression — Inventory Home mobile 390×844: h1 93×40, touch 92/0 bad, overflow 0](evidence/qa-2026-12-28-r11/r11-17-reg-inventory-home-mobile.png)

*Hình 303 — R-28 regression — Inventory Home mobile 390×844: h1 93×40, touch 92/0 bad, overflow 0.*

![Hình 304 — R-28 regression — Core /settings/modules desktop 1440×1000 (?q=CRM): h1 1, overflow 0](evidence/qa-2026-12-28-r11/r11-18-reg-core-modules-desktop.png)

*Hình 304 — R-28 regression — Core /settings/modules desktop 1440×1000 (?q=CRM): h1 1, overflow 0.*

![Hình 305 — R-28 regression — Core /settings/modules mobile 390×844 (?q=CRM): h1 133×20, touch 66/0 bad, overflow 0](evidence/qa-2026-12-28-r11/r11-19-reg-core-modules-mobile.png)

*Hình 305 — R-28 regression — Core /settings/modules mobile 390×844 (?q=CRM): h1 133×20, touch 66/0 bad, overflow 0.*

![Hình 306 — R-31 (BUG-837) — Core /settings/roles desktop 1366×768: grid computed 3 cột, maxHeight 520px, CSS utilities (baseline raw role code CRM_ADMIN ghi chú §8)](evidence/qa-2026-12-28-r11/r11-20-reg-core-roles-utilities-desktop.png)

*Hình 306 — R-31 (BUG-837) — Core /settings/roles desktop 1366×768: grid computed 3 cột, maxHeight 520px, CSS utilities (baseline raw role code CRM_ADMIN ghi chú §8).*

![Hình 307 — R-28 regression — Employee (shadow DOM) desktop 1366×768: h1 #employee-screen-title "Nhân sự" 68×20, header 1086×45, 0 console](evidence/qa-2026-12-28-r11/r11-21-reg-employee-desktop.png)

*Hình 307 — R-28 regression — Employee (shadow DOM) desktop 1366×768: h1 #employee-screen-title "Nhân sự" 68×20, header 1086×45, 0 console.*

![Hình 308 — R-28 regression — Employee (shadow DOM) mobile 390×844 locale en (vi→en qua #core-mobile-nav-language): h1 "Employees" 82×20, touch 3/0 bad, overflow 0, 0 console](evidence/qa-2026-12-28-r11/r11-22-reg-employee-mobile.png)

*Hình 308 — R-28 regression — Employee (shadow DOM) mobile 390×844 locale en (vi→en qua #core-mobile-nav-language): h1 "Employees" 82×20, touch 3/0 bad, overflow 0, 0 console.*

![Hình 309 — R-27/R-28 low viewport — Receivables low viewport 840×560: 1 h1, footer 505–547 visible, overflow 0](evidence/qa-2026-12-28-r11/r11-23-low-840x560-receivables.png)

*Hình 309 — R-27/R-28 low viewport — Receivables low viewport 840×560: 1 h1, footer 505–547 visible, overflow 0.*

![Hình 310 — R-30/R-31 cache fresh — Receivables fresh first open 1440×1000: parallel aging 200/200, rows 51, h1 1, overflow 0, 0 app console, token meta/styles ?v=](evidence/qa-2026-12-28-r11/r11-cache-01-fresh-receivables.png)

*Hình 310 — R-30/R-31 cache fresh — Receivables fresh first open 1440×1000: parallel aging 200/200, rows 51, h1 1, overflow 0, 0 app console, token meta/styles ?v=.*

![Hình 311 — R-30/R-31 cache warm — Receivables warm reload 1440×1000: aging 200/200, rows 51, footer visible, bảng cuộn 160px, 0 console](evidence/qa-2026-12-28-r11/r11-cache-02-warm-receivables.png)

*Hình 311 — R-30/R-31 cache warm — Receivables warm reload 1440×1000: aging 200/200, rows 51, footer visible, bảng cuộn 160px, 0 console.*

![Hình 312 — R-31 cache persistent — Persistent profile reopen CRM Orders 1440×1000: visible, meta token, DCL 110ms, root transfer 0, h1 1, overflow 0, 0 console](evidence/qa-2026-12-28-r11/r11-cache-03-persistent-orders.png)

*Hình 312 — R-31 cache persistent — Persistent profile reopen CRM Orders 1440×1000: visible, meta token, DCL 110ms, root transfer 0, h1 1, overflow 0, 0 console.*


## 5. Defect phát hiện

| ID | Severity | Mô tả | Bước tái hiện | Expected / Actual | Trạng thái | Retest |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| [`BUG-810`](../07_items/BUG-810_crm_own_data_scope_user_id_vs_employee_id.md) | **High** | Data scope `OWN` so sánh user id với `owner_employee_id` → Sales Rep/CS không thấy bản ghi của chính mình | Login `salesrep`, tạo lead → `/leads` 0 dòng; GET own 404; `cs` tickets 0 | Expected: thấy bản ghi của mình; Actual: 0/404 | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: scope 15/15 + UI F8 rows 37/2; `CrmOwnDataScopeIntegrationTest` 2/2) |
| [`BUG-811`](../07_items/BUG-811_crm_form_schema_ui_entity_type_400.md) | **High** | UI gọi form schema bằng short name → 400 `CRM_INVALID_ENUM`, form động rỗng, 8 `console.error` | Mở drawer CRM | Expected: 200 schema + form động; Actual: 400 | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: schema 8/8 `CRM_*` 200, 7 drawer form động, 0 console.error) |
| [`BUG-812`](../07_items/BUG-812_crm_doc_output_email_history_size10_400.md) | **High** | Drawer `doc-output` gọi email list `size=10` → 400 `CRM_INVALID_PAGE_SIZE`, lịch sử email không tải | Mở drawer `doc-output` | Expected: size hợp lệ 200 + lịch sử; Actual: 400 | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: `/crm/emails?size=20` 200, emailRows=22, 0 console.error) |
| [`BUG-813`](../07_items/BUG-813_crm_sidebar_raw_i18n_keys.md) | Medium | Sidebar Core hiển thị raw key `CRM_SCREEN_TITLE`, `CRM_MENU_*` | Mở bất kỳ màn CRM | Expected: nhãn dịch; Actual: raw key | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: host vi/en có CRM keys, scan 22 màn `rawKeyScreens=[]`) |
| [`BUG-814`](../07_items/BUG-814_crm_short_viewport_table_footer_unreachable.md) | **High** | `911×433`/`840×560`: toolbar 301px → vùng cuộn 0, footer ngoài viewport, trang không cuộn | Mở `/leads`, `/orders` ở viewport thấp | Expected: footer trong viewport, vùng cuộn ≥200px; Actual: footer 569/598, scroller 0 | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: 911×433 scroller 200/139, footer 378–420; 840×560 327/266, footer 505–547; viewport matrix 169/169; `BUG-822`/`BUG-823` Verified) |
|  [`BUG-815`](../07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md) | Medium | Kho `bin_mode=SIMPLE`: availability 5 vs reservation 0 → CRM confirm 422; workaround `bin_mode=NONE` | Tạo kho bin SIMPLE + nhập 5 SKU + confirm SO → 422 | Expected: confirm được/khớp availability; Actual: 422 | **Verified — QA retest vòng 11** (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12; lịch sử: QA retest r10 Verified, PM decision 2026-12-23 defer Sprint 15 workaround `bin_mode=NONE`, owner `sdlc-architect` + `sdlc-developer`) | **QA retest vòng 10 (`TR-S14-001` 1.11, baseline `c6d55568`, image backend `434312fe9ab4`/web `498f3b72076d`, token `eaaea3ae5f4fdd25`):** migration `V12.15.1` applied (`bin_allocations JSONB` nullable, `chk_res_bin_allocations_array`, RLS t/t + policy 1 + grants, Entity Registry `binAllocations`); backend inventory full **19 class / 60 test Pass** gồm `InventoryBinReservationIntegrationTest` 6/6 trên DB/Redis QA10 mới; API live **35/35** — SIMPLE/FULL_TREE (bin 3+2): availability 5, confirm qty 4 → 200 `CONFIRMED/STOCK_RESERVED` 1 reservation, `bin_allocations` A:3/B:1, balances `3/3/0` & `2/1/1`, cancel 200 `CANCELLED/RELEASED` release 4 về available 3/2, qty 6 → 422 `CRM_ORDER_INSUFFICIENT_STOCK` `available=5 requested=6` DRAFT không reservation; `NONE` regression `bin_allocations=null`, confirm/cancel 200, balances `5/4/1`→`5/0/5`, qty 6 422 — §4.22 R-22, `results-api.json`, `results-backend.json`, `results-deploy-check.txt`; lịch sử: không retest sửa theo PM decision 2026-12-23; SO merge retest 2 dùng `WH-QA-HCM` `bin_mode=NONE` thành công ; **QA retest vòng 11 (`TR-S14-001` 1.12, baseline `0f9a9ed0`):** backend/migration/inventory source diff 0 từ r10 (inventory full 19 class / 60 test kế thừa — `results-backend-carryforward.json`); API live r11 **35/35** fixture mới 3 bộ kho/SKU (`WH-00-BIN11`/`TREE11`/`NONE11`): SIMPLE/FULL_TREE availability 5, confirm qty 4 → 200 `CONFIRMED/STOCK_RESERVED` 1 reservation `bin_allocations` A:3/B:1, balances `3/3/0` & `2/1/1`, cancel 200 `RELEASED` release 4 → available 5, qty 6 → 422 `available=5 requested=6` DRAFT; `NONE` `bin_allocations=null`, `5/4/1`→`5/0/5`; `V12.15.1`/RLS/registry verified — §4.23 R-29, `results-api.json`, `results-deploy-check.txt` |
| [`BUG-816`](../07_items/BUG-816_crm_forget_context_branch_reapplied.md) | Medium | Forget xóa `context` + URL nhưng giữ `filters.branch_id` → màn kế tiếp tái áp chi nhánh | `/leads?branch=<CN-HCM>` → `#crm-context-btn-forget` → `/orders` | Expected: không còn branch; Actual: `?branch=` | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: `ctx.forget*` Pass) |
| [`BUG-817`](../07_items/BUG-817_crm_invalid_remembered_context_not_validated.md) | Medium | Ngữ cảnh nhớ chứa chi nhánh không tồn tại vẫn áp vào URL + request (0 dòng), không dọn | Gán `context.branch_id=…999`, mở `/leads` | Expected: bỏ qua, 0 request sai, dọn memory; Actual: áp `?branch=…999`, rows 0 | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: invalid branch/pipeline fallback Pass, rows 58/3, `badReqs=[]`, memory sạch) |
| [`BUG-818`](../07_items/BUG-818_crm_root_alias_hydration_two_overview_requests.md) | Medium | Root/alias hydrate `/home` replace nhưng gọi 2× `GET /crm/overview` | Mở từng URL trong tab mới | Expected: 1 overview, 0 push; Actual: 2 overview | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: overview=1, push=0, replace đúng) |
| [`BUG-819`](../07_items/BUG-819_crm_info_banner_border_info_utility_missing.md) | Low | Utility `border-info/40` không sinh do thiếu token `--color-info`; banner viền mặc định | Đối chiếu CSS serve | Expected: selector tồn tại; Actual: 0 selector `border-info` | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: CSS serve có `border-accent\/40`, 0 `border-info`; banner computed border đúng) |
| [`BUG-820`](../07_items/BUG-820_crm_customer360_ar_bucket_raw_key_duplicate_id.md) | Medium | Customer 360 AR bucket đọc `bucket.bucket` → 5 raw key + 5 ID trùng; số tiền đúng | Mở Customer 360 overview | Expected: 5 nhãn dịch, ID duy nhất; Actual: raw key ×5, ID trùng ×5 | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: 5 nhãn dịch, 5 ID duy nhất, 0 raw key, 0 ID trùng) |
| [`BUG-821`](../07_items/BUG-821_crm_sod_guard_user_id_vs_employee_id.md) | **High** | SoD guard so user id với employee id → owner ≠ creator vẫn tự duyệt được quotation/contract/merge/reassign | Owner (≠ creator) tự duyệt; reassign về chính mình | Expected: 403 `SOD_VIOLATION`; Actual: cho phép | **Verified** | 2026-12-23 (1.1) + **không hồi quy** (1.2: `CrmSodGuardIntegrationTest` 5/5; API `sod.*` 18/18) |
| [`BUG-822`](../07_items/BUG-822_crm_840x700_table_scroll_region_below_200px.md) | Medium | `840×700`: toolbar 301px, toggle ẩn → vùng cuộn bảng 89px (< 200px) trên Leads/Orders | Mở `/leads` hoặc `/orders` ở `840×700` | Expected: vùng cuộn ≥200px mặc định; Actual: 89px | **Verified** | **QA retest vòng 2 2026-12-23 (`TR-S14-001` 1.2)** — image `d5e1542ae1a9`/`8b7d34223576`, token `c7c511cb9cb9192e`: toggle hiển thị, toolbar 0, scroller **467px** mặc định / **406px** filters-open, footer 645–687; viewport matrix 169/169; `vp-840x700-leads.png`, `vp-840x700-leads-filters-open.png`, `probe-840x700-leads.png` |
| [`BUG-823`](../07_items/BUG-823_crm_mobile_filters_open_footer_clipped_scroller_zero.md) | **High** | Mobile `390×844` mở filters (`?filters=1`): footer 757–867 bị cắt, scroller 0, bảng 2278px không cuộn tới được | Mở `/leads?filters=1` ở `390×844` | Expected: footer hiển thị đủ + bảng cuộn được; Actual: footer cắt 23px, scroller 0 | **Verified** | **QA retest vòng 2 2026-12-23 (`TR-S14-001` 1.2)** — `390×844` `?filters=1`: toolbar 169px tự cuộn, scroller **206px** (scrollH 2638), cuộn tới dòng cuối `scrollTop=2432` `lastRowVisible=true`, footer **725–835 ≤ 844**, overflow 0, touch 172/0 bad, 0 console.error; default 390×844 footer 725–835/scroller 375; `vp-390x844-filters-open.png`, `probe-390x844-filters-open.png` |
| [`BUG-824`](../07_items/BUG-824_crm_email_outbox_timeline_activity_missing.md) | Medium | Gửi email qua drawer không ghi Customer 360 Activity Timeline: outbox `doctpl.email.sent` có `source_module='core'` → `CrmDoctplEventHandler.supports()` false; `crm_activities` 0 `EMAIL` | Gửi email qua drawer → mở Customer 360 tab Hoạt động | Expected: activity `EMAIL`/`EMAIL_SENT`; Actual: `total=0`, outbox DELIVERED nhưng CRM không xử lý | **Verified** | **QA retest vòng 2 2026-12-23 (`TR-S14-001` 1.2)** — email mới qua drawer → outbox `source_module='document-template'` `DELIVERED`, `crm_processed_events` 1 dòng, `crm_email_logs` `SENT`, activity `EMAIL`/`EMAIL_SENT` API + Customer 360 UI; replay idempotent (11/18/1 trước=sau); duplicate idempotency key cùng log; `doctpl.output.issued` render mới → processed + link `template_code=QA_BAO_GIA`; Core `ModuleOutboxDispatcherTest` 3/3 + CRM `CrmOutboxIdempotencyIntegrationTest` 4/4; `bug824-r2-*.png`, `f34` |
| [`BUG-825`](../07_items/BUG-825_crm_doc_output_drawer_uuid_template_code_422.md) | Medium | Drawer `doc-output` tự chọn `template_code` UUID từ lịch sử → gửi email 422 `CRM_DOCUMENT_TEMPLATE_UNAVAILABLE`; dropdown hiện UUID | Mở drawer không `templateId` sau khi có link lịch sử UUID → Gửi Email | Expected: chọn mã mẫu hợp lệ/gửi `template_id`, 200; Actual: 422, chọn `QA_BAO_GIA` mới 200 | **Verified** | **QA retest vòng 2 2026-12-23 (`TR-S14-001` 1.2)** — không tự chọn/không hiển thị raw UUID; mặc định `template_code:null`+`template_id:null` → 200; `?templateId=<uuid>` nhãn ẩn, render/email `template_code:null`+`template_id:<uuid>` → 200; mã `QA_BAO_GIA` → 200; 0 console.error; probe-825 10/10; `CrmDocumentApiIntegrationTest` 4/4; `bug825-r2-*.png`, `f35` |
| [`BUG-826`](../07_items/BUG-826_crm_audit_api_missing_data_scope.md) | **High** | Audit API không áp Data Scope: vai trò scoped đọc/export được audit ngoài team/branch; token export không gắn actor (`IR-01`, `REV-S14-004`) | User `SALES_MANAGER`/`BRANCH_MANAGER`/`AR_ACCOUNTANT` gọi 6 endpoint audit cho entity ngoài scope; tải token export bằng user khác | Expected: scope theo caller, ngoài scope 404/0 dòng, token issuer-only; Actual (trước fix): dữ liệu ngoài scope, token dùng chung | **Verified** | **QA retest vòng 3 2026-12-23 (`TR-S14-001` 1.3)** — baseline `73cf7c4f`, image `2cd240a16994`/`89e4e732e2b6`: 3 role scoped × 11 check Pass (approvals/diffs lọc scope, ngoài scope 404 `CRM_ENTITY_NOT_FOUND` hoặc 0 dòng, export lọc scope); 5 role ALL × 7 check Pass giữ hành vi cũ; `SALES_REP` 403 ×6; token issuer-only (4 actor khác 404 `CRM_EXPORT_NOT_FOUND`, no-auth 401), Redis key actor-scoped TTL 900s, old key absent, `no-store`/`text/csv`; UI branchmgr/auditor audit + export Pass; `CrmAuditApiIntegrationTest` 5/5; ảnh `r3-01`–`r3-05` |
| [`BUG-827`](../07_items/BUG-827_crm_workflow_role_users_missing_roles.md) | Medium | Gán người duyệt workflow theo role không tới user giữ role thực tế (CFO/AR_ACCOUNTANT/CRM_ADMIN/BRANCH_MANAGER) (`IR-02`, `REV-S14-004`) | Tenant có user giữ role nghiệp vụ; tạo task duyệt; role holder duyệt | Expected: role holder là assignee/candidate và duyệt được; fallback `TENANT_ADMIN`/`TENANT_OWNER` chỉ khi không có role holder; Actual (trước fix): role users rỗng, chỉ tenant admin duyệt được | **Verified** — QA retest vòng 4 trên baseline `a275a6cd`, image `552c856d2e11`/`6c8bd25d66e4`: giữ `listUsersByRole` thật 5/5 role khớp SQL; 8/8 workflow gán đúng role holder (không admin/admin2; owner không manager vẫn gán branchmgr); fallback `qa-s14-fb` chỉ `TENANT_ADMIN`+`TENANT_OWNER`, owner duyệt 200 → contract `ACTIVE`; **7/7 workflow có trigger HTTP duyệt được bởi role holder:** `DISCOUNT_APPROVAL` salesmgr 200 `APPROVED`; `CONTRACT_APPROVAL` cfo 200 `ACTIVE` (drawer desktop+mobile); `RMA_APPROVAL` branchmgr 200 `APPROVED_WAIT_INVENTORY` (drawer desktop+mobile); `PAYMENT_REVERSAL` cfo 200 `REVERSED`; `CREDIT_OVERRIDE` cfo 200 → `CONFIRMED`/reject `DRAFT` (drawer desktop+mobile); `CREDIT_LIMIT_CHANGE` cfo 200 → `5000000`/reject giữ nguyên (inbox); `CUSTOMER_MERGE` crmadmin 200 → source `INACTIVE` merged/target `ACTIVE`/reject tách riêng (inbox); `admin`/`admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; `OWNER_REASSIGN` vẫn không có trigger HTTP (quan sát C); OBS-01/OBS-02 mới trên inbox/topbar báo PM (không chặn nghiệp vụ); `CrmWorkflowRoleUsersIntegrationTest` 3/3 + `CrmQaRetestRound3IntegrationTest` 6/6 | **QA retest vòng 4 2026-12-23 (`TR-S14-001` 1.4)** — API `perm.*`/`sql.listUsersByRole.*`/`wf.*`/`fallback.*` Pass; browser `R4.order.*`/`R4.inbox.*`/`R5.*` Pass (ghi chú OBS-01/OBS-02); ảnh `r4-01`–`r4-17`; lịch sử r3 giữ nguyên: 3 API Fail + 2 browser Fail, `r3-06`–`r3-14`, `r3-20` |
| [`BUG-828`](../07_items/BUG-828_crm_workflow_credit_merge_no_approval_path.md) (`Finding A`) | **High** | Sau fix IR-02, `CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE` (CFO) và `CUSTOMER_MERGE` (CRM_ADMIN) gán đúng role holder nhưng role holder thiếu `workflow:task:action`, CRM không có endpoint approval-action cho 3 workflow này, `admin`/`admin2` không còn là assignee → không actor nào duyệt được task qua HTTP/UI (trên 1.2 admin/admin2 duyệt được qua workflow API) | Tạo đơn vượt hạn mức → `SO-00019` PENDING_APPROVAL / yêu cầu tăng hạn mức / merge account; CFO/CRM_ADMIN gọi `POST /workflow/tasks/{id}/actions`; admin2 gọi tương tự; mở drawer đơn tab Phê duyệt | Expected: role holder duyệt được 200; Actual (trước fix): CFO/CRM_ADMIN 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`, admin2 403 `WORKFLOW_TASK_NOT_ASSIGNEE`, UI `approveButtons=0` | **Verified** — QA retest vòng 4 trên baseline `a275a6cd`, image `552c856d2e11`/`6c8bd25d66e4`: CFO duyệt `CREDIT_OVERRIDE` 200 → `CONFIRMED` (reject → `DRAFT`); CFO duyệt `CREDIT_LIMIT_CHANGE` 200 → `credit_limit=5000000`/`NET45`/pending `null` (reject giữ nguyên `0`); CRM_ADMIN duyệt `CUSTOMER_MERGE` 200 → source `INACTIVE` merged/target `ACTIVE` (reject tách riêng); `admin`/`admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; fallback `qa-s14-fb` owner 200 → contract `ACTIVE`; seeder xóa 11 `sec:ctx:*`, token cũ role holder inbox 200; UI order drawer desktop + mobile `SO-00033`/`SO-00038` duyệt/reject Pass, 0 console; inbox `/apps/workflow` duyệt được `CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE` (nghiệp vụ Pass; **OBS-01/OBS-02** mới trên inbox/topbar báo PM); `CrmQaRetestRound3IntegrationTest` 6/6 | **QA retest vòng 4 2026-12-23 (`TR-S14-001` 1.4)** — baseline `a275a6cd`, image `552c856d2e11`/`6c8bd25d66e4`, token `c7c511cb9cb9192e`: `postdeploy-check` 11/11; API `wf.credit-override.*`/`wf.credit-limit.*`/`wf.merge.*`/`fallback.*` Pass; browser `R4.order.*`/`R4.inbox.*` (nghiệp vụ Pass; OBS-01/OBS-02); ảnh `r4-01`–`r4-11`; lịch sử Fail r3 giữ nguyên: `r3-20`, `results-api.json` 3 Fail |
| [`BUG-829`](../07_items/BUG-829_crm_contract_rma_ui_approval_missing_task_id.md) (`Finding B`) | Medium | Drawer Hợp đồng/RMA không hiển thị nút Duyệt/Từ chối khi có task chờ duyệt: `ContractDetailDto`/`SalesReturnDetailDto` thiếu `approval_task_id` (Quotation có) → panel "Chưa có công việc phê duyệt đang chờ…"; role holder nghiệp vụ không có `workflow:task:action` nên không duyệt được từ UI | Role holder mở drawer Hợp đồng/RMA đang PENDING_APPROVAL, xem tab Phê duyệt | Expected: panel duyệt + nút Duyệt/Từ chối; Actual (trước fix): "Chưa có công việc phê duyệt đang chờ cho hợp đồng/phiếu trả hàng này.", `submitBtn=0` | **Verified** — QA retest vòng 4 trên baseline `a275a6cd`, image `552c856d2e11`/`6c8bd25d66e4`: API detail Hợp đồng/RMA trả `approval_task_id` = task id khi pending, `null` khi draft/sau duyệt (snake_case); CFO duyệt drawer Hợp đồng desktop (`CTR-00026`) + mobile (`CTR-00027`) → `ACTIVE`/`ĐANG HIỆU LỰC`; BRANCH_MANAGER duyệt drawer RMA desktop (`RMA-00012`) + mobile (`RMA-00013`) → `APPROVED_WAIT_INVENTORY`/`CHỜ NHẬP KHO`; dialog `unavailable=0`/`submitBtn=1`, overflow 0, 1 `<h1>`, touch 109/0 và 78/0 bad, 0 raw key/emoji, 0 `console.error`; `CrmQaRetestRound3IntegrationTest` 6/6 | **QA retest vòng 4 2026-12-23 (`TR-S14-001` 1.4)** — API `bug829.contract.*`/`bug829.rma.*`, browser `R5.*` 24/24 Pass, ảnh `r4-12`–`r4-17`; lịch sử Fail r3 giữ nguyên: `r3-07`, `r3-10` |
| Quan sát C — *không tạo bug* | — | `OWNER_REASSIGN` không có trigger HTTP: `POST /crm/accounts/{id}/reassign` thực hiện reassign trực tiếp 200 `CRM_ACCOUNT_REASSIGNED`, không mở workflow; workflow `OWNER_REASSIGN` chỉ được mở qua test nội bộ | Gọi reassign endpoint | Expected (theo quan sát): ghi nhận đường kích hoạt; Actual: reassign trực tiếp 200 | Quan sát — ghi §8 | Baseline `73cf7c4f`; `wf.owner-reassign.http-trigger-absent`; `CrmWorkflowRoleUsersIntegrationTest` |

| [`BUG-830`](../07_items/BUG-830_workflow_inbox_403_console_errors_for_role_holders.md) (`OBS-01`) | Medium (PM cấp) | Workflow inbox `/apps/workflow` cho role holder nghiệp vụ (`CFO`/`CRM_ADMIN`): màn gọi eager các endpoint admin-only → 6 HTTP 403 + 2 app error log = **8 `console.error`/lượt**, banner đỏ "Không tải được lượt chạy."; task vẫn hiển thị và duyệt thành công | `CFO` hoặc `CRM_ADMIN` đăng nhập → mở `/apps/workflow` → xem banner/console; mở task credit-limit/merge → Đồng ý | Expected: 0 `console.error`, không banner lỗi, không gọi endpoint admin ngoài quyền; admin giữ đủ tab/flow/builder/runs/reports; Actual (trước fix): 8 `console.error` 403 (`/workflow/definitions`, `/workflow/instances`, `/form/forms`, `/iam/users`, `/iam/roles`, `/workflow/instances/{id}`) + banner lỗi; duyệt vẫn 200 | **Verified** — QA retest vòng 5 trên baseline `71fb4c78`, web image `a11a8a7c188c`, token `c7c511cb9cb9192e`: `CFO`/`CRM_ADMIN` inbox desktop+mobile chỉ gọi `GET /workflow/tasks/inbox?scope=MINE` (+ `POST /workflow/tasks/{id}/actions`), 0 admin endpoint, 0 HTTP 403, 0 `console.error`, 0 banner, chỉ tab inbox, 1 `<h1>`, overflow 0, touch ≥40, 0 raw key/emoji; duyệt/từ chối `CREDIT_LIMIT_CHANGE` (`5000000`/`0`, pending null, link `APPROVED`/`REJECTED`) + `CUSTOMER_MERGE` (`INACTIVE` merged/`ACTIVE` tách riêng) desktop+mobile; admin 5 tab + flows 9/builder/runs 100+progress/reports, 0 console; role holder vẫn 403 5 endpoint admin (không nới quyền) | QA retest vòng 5 2026-12-23 (`TR-S14-001` 1.5) — `api-r5` `perm.boundary.*` 17/17; `browser-r5` `R7.*` 56/56 Pass; ảnh `r5-01`–`r5-16`; 0 console/403; lịch sử Fail r4 giữ nguyên: 2 browser check `R4.inbox.*.console-zero`, ảnh `r4-06`, `r4-09` |
| [`BUG-831`](../07_items/BUG-831_topbar_role_badge_raw_code.md) (`OBS-02`) | Low (PM cấp) | TopBar hiển thị badge role dạng raw code `CRM_ADMIN` (không qua i18n) khi role có dấu `_` | `CRM_ADMIN` mở `/apps/workflow` | Expected: nhãn role i18n vi/en cho mọi role code, 0 raw key trên TopBar desktop/mobile; Actual (trước fix): badge `CRM_ADMIN` → `scanText` rawKey `["CRM_ADMIN"]` | **Verified** — QA retest vòng 5 trên baseline `71fb4c78`, web image `a11a8a7c188c`, token `c7c511cb9cb9192e`: TopBar desktop (`#core-topbar-role-badge`) + mobile nav drawer (`#core-mobile-nav-role-badge`) hiển thị nhãn i18n vi/en cho 5 role `_` (`CRM_ADMIN`, `BRANCH_MANAGER`, `SALES_MANAGER`, `AR_ACCOUNTANT`, `TENANT_ADMIN`), chuyển ngôn ngữ qua `#core-user-menu-language`/`#core-mobile-nav-language` cập nhật ngay và quay lại vi; 0 raw key/emoji, 0 console, overflow 0, 1 `<h1>`, stable ID; 17 key `ROLE_*` vi/en host+mobile parity (`i18n:check` exit 0) | QA retest vòng 5 2026-12-23 (`TR-S14-001` 1.5) — `browser-r5` `R8.role.*` + `R7.*.mobile-nav-role-*`; `static-check-r5` `i18n.*.role-labels` + `bundle.host.role-badge-fix` + `source.role-badge-templates`; ảnh `r5-10`, `r5-14`, `r5-17`–`r5-19`; lịch sử Fail r4 giữ nguyên: `R4.inbox.merge.inbox-visible` rawKey `CRM_ADMIN`, ảnh `r4-09` |

|  [`BUG-832`](../07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md) (`OBS-03`) | Medium (PM cấp 2026-12-28) | Race `CrmSlaService.evaluateReceivables` ghi `crm_processed_events` trùng `uq_crm_processed_events` khi UI Receivables gọi song song `aging/summary` + `aging/customers` lần đầu có khoản quá hạn → `aging/customers` HTTP 500 + 1 `console.error` | `TENANT_ADMIN` mở `/settings/apps/crm/receivables` lần đầu sau khi có khoản quá hạn (hoặc 2 request song song summary/customers); xem network/console/backend log | Expected: 200, 0 `console.error`; Actual (trước fix): `GET /api/v1/crm/receivables/aging/customers?...` → HTTP 500, backend `duplicate key value violates unique constraint "uq_crm_processed_events"`; reload 200; tái hiện thêm 2 constraint violation | **Verified — QA retest vòng 11** (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12; lịch sử: QA retest r10 Verified, Open — Deferred PM decision 2026-12-28 owner `sdlc-developer`) | **QA retest vòng 10 (`TR-S14-001` 1.11, baseline `c6d55568`):** `CrmSlaService.evaluateReceivables` khóa `CrmAccount` `PESSIMISTIC_WRITE` theo UUID trước processed/outbox; backend `CrmReceivablesAgingConcurrencyIntegrationTest` **1/1** trong CRM full suite; API live `bug832` **11/11** — 2 account quá hạn mới A/B, **5 vòng song song** (12 request, gồm burst 2 cặp vòng 5) tất cả **200** `CRM_RECEIVABLE_AGING_SUMMARY_SUCCESS`/`CRM_RECEIVABLE_AGING_CUSTOMERS_SUCCESS` (~489ms trung bình), `processed=2` (1/account), outbox=2 (1/account), dup=0; reload tuần tự 200 ổn định; backend log 0 duplicate key/ERROR/500; browser fresh/warm C/D: parallel aging đều 200, rows 43, h1=1, overflow 0, 0 app console, processed 2/outbox 2/dup 0 sau fresh, 0 duplicate log — §4.22 R-23, `results-api.json`, `results-cache.json`, `results-backend.json`; lịch sử: baseline `71fb4c78`; `.tmp/qa-s14-r5/results-cache-r5-receivables-500.json`, `results-obs03-repro.json`, `logs/repro-obs03b.log` ; **QA retest vòng 11 (`TR-S14-001` 1.12, baseline `0f9a9ed0`):** backend source diff 0 (CRM full 28 class / 102 test kế thừa gồm `CrmReceivablesAgingConcurrencyIntegrationTest` 1/1); API live r11 **11/11** — fixture mới A/B, **5 vòng song song** (12 request, burst vòng 5) tất cả 200 (~305ms trung bình), `processed=2` (1/account), outbox=2 (1/account), dup=0, sequential reload 4×200 ổn định, backend log 57 dòng `duplicateKey=0 errors=0`; browser fresh/warm G/H (`SO-00111`/`SO-00112`): fresh parallel aging 200/200 **rows 51** h1=1 overflow 0 0 app console, processed 2/outbox 2/dup 0, log 36 dòng dup 0; warm reload 200/200 footer visible; persistent orders DCL 110ms — §4.23 R-30, `results-api.json`, `results-cache.json` |
| [`BUG-833`](../07_items/BUG-833_workflow_task_action_actor_user_id_spoofing.md) | **High** | Workflow task action tin `actor_user_id` client — giả danh assignee, vượt DOA/SoD (`IR-07`, `REV-S14-005`) | Role holder gửi `actor_user_id` của assignee khác khi APPROVE/REJECT/RETURN/REASSIGN | Expected: 403 `WORKFLOW_ACTOR_MISMATCH`, task không đổi; Actual (trước fix): cho phép giả danh | **Verified** | **QA retest vòng 6 (`TR-S14-001` 1.7, 2026-12-28, baseline `aaeca824`)** — backend `CrmWorkflowActorScopeIntegrationTest` 4/4 + regression 6/6 + 3/3; API spoof 8/8 403 `WORKFLOW_ACTOR_MISMATCH`, non-assignee 403, task unchanged, reassign/claim đúng, assignee 200; UI payload không `actor_user_id`, duyệt desktop+mobile/order drawer 200, 0 console; i18n en actor-mismatch đúng; ảnh `r6-03`–`r6-15`, `r6-18` |
| [`BUG-834`](../07_items/BUG-834_workflow_inbox_scope_all_role_holder.md) | Medium | Workflow inbox `scope=ALL` trả toàn bộ task cho role chỉ có `workflow:task:action` (`IR-08`, `REV-S14-005`) | CFO/CRM_ADMIN gọi `GET /workflow/tasks/inbox?scope=ALL` / UI bấm "Tất cả" | Expected: 403 `WORKFLOW_SCOPE_FORBIDDEN`; invalid 400; MINE/CANDIDATE lọc đúng; UI ẩn nút; Actual (trước fix): trả toàn bộ task | **Verified** (phần server gate/UI ẩn nút; 2 tồn tại mới tách `BUG-838`/`BUG-839`) | **QA retest vòng 6 (`TR-S14-001` 1.7)** — 4 role holder API 403 đúng params/errors; invalid 400; admin/admin2 ALL 200 31=SQL; MINE/CANDIDATE đúng; UI CFO/CRM_ADMIN desktop+mobile không `#workflow-screen-btn-4`, chỉ MINE; admin thấy nút+ALL 200; backend 4/4 + 8/8; **AR live 200 do drift global role → `BUG-838` High; UI 403 mock generic/no-MINE fallback → `BUG-839` Medium**; ảnh `r6-01`–`r6-12`, `r6-17`, `r6-19` |
|  [`BUG-835`](../07_items/BUG-835_page_header_mobile_h1_truncated.md) | Low (PM cấp) | PageHeader `<h1>` mobile `390×844` bị `truncate` (`IR-04`, `REV-S14-005`) | Mở màn tiêu đề dài ở mobile | Expected: hiển thị đủ; Actual: `KHÁCH H...` | **Verified — QA retest vòng 11** (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12); lịch sử: **Fail** QA retest r10 (2026-12-28, baseline `c6d55568`, `TR-S14-001` 1.11 — fix đạt Leads mobile nhưng gây hồi quy High mới `BUG-842` trên CRM Receivables mobile; đề xuất `BUG-842`/`TASK-829`); trước đó Open — Deferred PM decision 2026-12-28 (owner `sdlc-developer`; `TASK-826` #216) | **QA retest vòng 10 (`TR-S14-001` 1.11, baseline `c6d55568`):** Leads mobile `390×844` **đạt** — `#crm-lead-header-title` "Khách hàng tiềm năng" đủ 3 dòng (85×60, fullyVisible), footer 725–835; desktop 1 dòng 186×20; rail `840×700` 2 dòng 150×40 — **nhưng** mobile `390×844` `/settings/apps/crm/receivables` **Fail**: `#crm-receivable-header-title` "Công nợ phải thu" `clientWidth=0`, `height=260` (13 dòng chữ dọc), header **273px**, footer `#crm-receivable-list-footer` 875–985 > viewport 844, `docScrollH=844`, không cuộn tới được → `browser.390x844.crm-receivables` Fail (42/43); tiêm CSS `truncate` cũ runtime-only khôi phục header 53px/footer 725–835 → hồi quy do fix `BUG-835` trên màn có action buttons — §4.22 R-24, `results-browser.json`, `results-new-finding.json`, ảnh `r10-01`–`r10-06`; **đề xuất PM cấp `BUG-842` High + `TASK-829`; không sign-off retest carry-over** ; **QA retest vòng 11 (`TR-S14-001` 1.12, baseline `0f9a9ed0`, sau fix bổ sung `BUG-842`/`TASK-829`):** Leads mobile `390×844` `#crm-lead-header-title` "Khách hàng tiềm năng" đủ **85×60/3 dòng** fullyVisible (no truncate/ellipsis), footer 725–835; desktop `1440×1000` 1 dòng **186×20**; rail `840×700` 2 dòng **150×40**; `browser-r11` **95/95** (0 app console.error, overflow 0, touch 0 bad) — §4.23 R-27, `results-browser.json`, Hình 288–290 |
|  [`BUG-836`](../07_items/BUG-836_ac21_account_merge_wording_reconciliation.md) | Low (PM cấp) | AC-21/DES-API wording account merge — SoD/workflow chỉ khi có công nợ mở (`IR-05`, `REV-S14-005`) | Đối chiếu văn bản AC-21/DES-API/code | Expected: AC-21 khớp DES-API/code; Actual: AC rộng hơn | **Verified — QA retest vòng 11** (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12, docs-only; lịch sử: QA retest r10 Verified, Open — Deferred PM decision 2026-12-28 owner `sdlc-ba` + `sdlc-architect`) | **QA retest vòng 10 (`TR-S14-001` 1.11, baseline `c6d55568`):** `CONF-S14-001` 3.1 `AC-21` ↔ `DES-API-S14-001` 1.4 §5.3/§5.19.3 ↔ `TRACE-S14-001` 1.3 §7.5 ↔ code `CrmAccountService.java:703-727` (`sourceOpen.signum() > 0 && approvedLink == null`) khớp hoàn toàn; `git diff a74c95c6..c6d55568 -- CrmAccountService.java` **0 byte** (không đổi code/hành vi/scope); version history các tài liệu giữ nguyên (CONF 3.1, DES-API 1.4, TRACE 1.3, DES-ARCH 1.3, DES-DB 1.3, ADR-S14-002 1.4, DEP-CRM-001 1.7); `results-bug836-crosscheck.json` `allChecksPass=true` (6/6), `check-docs.mjs` 0 lỗi — §4.22 R-25; lịch sử: không retest r6 (bug tài liệu Low) ; **QA retest vòng 11 (`TR-S14-001` 1.12, baseline `0f9a9ed0`):** docs cross-check lại — `CONF-S14-001` 3.1 `AC-21` ↔ `DES-API-S14-001` 1.4 §5.3/§5.19.3 ↔ `TRACE-S14-001` 1.3 §7.5 ↔ code `CrmAccountService.java:703-727` (`sourceOpen.signum() > 0 && approvedLink == null`) khớp; `git diff a74c95c6..0f9a9ed0 -- CrmAccountService.java` = **0 byte**; version history giữ nguyên; `results-bug836-crosscheck.json` `allChecksPass=true` **6/6** — §4.23 R-31 |
|  [`BUG-837`](../07_items/BUG-837_host_dist_tailwind_deviation.md) | Low (PM cấp, deviation) | Host dist `index.html`/`styles.css` khác image/served do phạm vi Tailwind (`IR-06`, `REV-S14-005`) | Build host vs image/served | Expected: host == image; Actual: host token `87d8c2df8df42cf7` vs served `c7c511cb9cb9192e`; hostOnly 80/imageOnly 0; served==image 100% | **Verified — QA retest vòng 11** (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12; lịch sử: QA retest r10 Verified, Open — Deferred PM decision 2026-12-28 owner `sdlc-developer` + `sdlc-architect`) | **QA retest vòng 10 (`TR-S14-001` 1.11, baseline `c6d55568`):** Tailwind content scope tường minh (`source(none)` + `@source` core/shared/module); host rebuild `node scripts/build-web-sme.mjs` exit 0 (531.0s, 11 module bundles) → host == image == served **435/435 file**, token cả 3 **`eaaea3ae5f4fdd25`**, index md5 `800be1464f0eb9f606002d79db9e09b4`; root styles 74,592B selectors **833/833** hostOnly=0/imageOnly=0/servedVsImage=0; 11/11 module main+styles khớp + selector diff 0; đủ 4 utility shared (`text-[11px]`, `max-h-[520px]`, `w-[140px]`, `xl:grid-cols-[260px_360px_minmax(0,1fr)]`); `static-check-r10` **36/36**, browser computed CSSOM/grid/maxHeight đúng, cache **9/9** (fresh/warm/old-token/stale-ETag/persistent), headers no-cache/immutable, 404 module không SPA — §4.22 R-26, `results-static-check.json`, `results-cache.json`, ảnh `r10-cache-01..03`; lịch sử r6/r9 host stale ghi §10/1.10 ; **QA retest vòng 11 (`TR-S14-001` 1.12, baseline `0f9a9ed0`):** host rebuild exit 0 (191.3s, 11 module bundles) token `d4c0b063f94a0b0e`; host==image==served **435/435**, index md5 `48f7d108…`; root styles 74,638B selectors **834/834** 0 diff; 11 module 0 diff; 6 utility gồm **`min-w-24`/`max-w-full`** root + 11 module; `static-check-r11` **37/37**; browser CSSOM 6 utility + computed 11px + roles grid/max-h; cache **9/9** fresh/warm/persistent (DCL 110ms) — §4.23 R-31, `results-static-check.json`, `results-cache.json` |
| [`BUG-838`](../07_items/BUG-838_cross_tenant_global_role_permission_mutation.md) | **High** (mới r6) | Tenant admin sửa được permission global system role `AR_ACCOUNTANT` (`roles.tenant_id IS NULL`) → ảnh hưởng tenant khác; live `qa-s14-crm` AR có 30 quyền (thêm 3 workflow admin), `inbox?scope=ALL` 200 31 task, `/workflow/instances` 200 100, `/workflow/definitions` 200 9; audit `IAM_ROLE_PERMISSION_UPDATE` bởi `qa-admin@example.com` tenant `qa-s22-demo` 2026-12-28 03:50:59 UTC | Tenant `qa-s22-demo` admin gọi `PUT /iam/roles/{globalRoleId}/permissions`; sau đó login `qa-s14-ar@example.com` kiểm quyền + `inbox?scope=ALL` | Expected: tenant-scoped không sửa được global role, AR chỉ 27 quyền (`workflow:task:action`), ALL 403; Actual (trước fix): global role 30 quyền, ALL 200 31 task/instances 200/definitions 200; fresh test DB seed đúng 27 | **Verified** — QA retest vòng 7 | **QA retest vòng 7 (`TR-S14-001` 1.8, 2026-12-28, baseline `1a831c67`, image `801d7391a029`/`2c16545223f1`, token `c7c511cb9cb9192e`):** live cross-tenant `qa-s22-demo` admin + `qa-s14-crm` admin PUT global `AR_ACCOUNTANT` (payload 30) → **409 `IAM_SYSTEM_ROLE_IMMUTABLE`**; global role 27→27 identical (26 `crm:*` + `workflow:task:action`); AR effective 27 (JWT+SQL); `inbox?scope=ALL` 403 params scope/required_permission; instances/definitions 403; audit SUCCESS 1→1 `newRows=[]`; tenant-owned role 201/PUT 200/read/delete 200; backend `GlobalRolePermissionIsolationApiTest` **3/3** + IAM regression **16/16** (`openerp_test_s14_qa7_iam` + Redis `/12`); `results-api.json` 124/124; ảnh `r7-01`–`r7-16` (regression workflow/CRM), §4.19 R-13 |
| [`BUG-839`](../07_items/BUG-839_workflow_inbox_403_generic_message_no_mine_fallback.md) | Medium (mới r6) | Workflow inbox 403 `WORKFLOW_SCOPE_FORBIDDEN` hiển thị banner generic "Không tải được hộp thư việc." (`PLUGIN_WORKFLOW_ERROR_INBOX`), không reset `MINE`/reload; dead branch `scope==='ALL' && code==='WORKFLOW_SCOPE_FORBIDDEN'` (DES-API-S08-001 0.3 §4.1.3) | Mock 403 `WORKFLOW_SCOPE_FORBIDDEN` trên `scope=ALL` (admin hoặc role holder); click "Tất cả" | Expected: i18n `WORKFLOW_SCOPE_FORBIDDEN` "Bạn không có quyền xem toàn bộ công việc.", reset MINE + reload; Actual (trước fix): generic "Không tải được hộp thư việc.", `mineBefore=1`/`mineAfter=1` | **Verified** — QA retest vòng 7 | **QA retest vòng 7 (`TR-S14-001` 1.8, baseline `1a831c67`):** mock 403 vi alert `"Bạn không có quyền xem toàn bộ công việc."`, en `"You do not have permission to view all tasks."`; admin fallback desktop `allResp=403`, `mineBefore=1`/`mineAfter=2`, 2×200 MINE, `restoredTasks=4`; mobile fallback tương tự (i18n đúng); **real API 403** (role tenant tạm cấp rồi thu hồi `workflow:instance:read`): btn4 hiện → click → 403 thật → reset MINE + reload 200 + alert vi + `restoredTasks=23`; cleanup role 200, CFO về 34; 0 raw key/app console.error; **phát sinh `BUG-840` Medium** (nút đóng banner mobile 52×15px + thiếu id); `results-browser.json` 103/104; ảnh `r7-17`, `r7-19`, `r7-23`, `r7-24`, `r7-25`, §4.19 R-14 |
| [`BUG-840`](../07_items/BUG-840_workflow_banner_close_button_mobile_touch_target_missing_id.md) | Medium (mới r7) | Nút đóng banner `/apps/workflow` (error `role="alert"` + success `role="status"`) là `<button type="button" class="underline">` không `id`, không padding → mobile `390×844` đo được **52×15 px** (<40px), `id=null`; `touchAudit` 54/1 bad; check `R12.i18n.scope-forbidden.fallback-mobile-layout` Fail | Mobile `390×844`, admin `/apps/workflow`, mock/real 403 `WORKFLOW_SCOPE_FORBIDDEN`, banner lỗi hiện ra; đo nút "Đóng (Esc)" | Expected: touch ≥40×40px + `id` ổn định (`workflow-screen-btn-close-error`/`-success`); Actual: 52×15px, `id=null` | **Verified** — QA retest vòng 8 | **QA retest vòng 8 (`TR-S14-001` 1.9, 2026-12-28, baseline `a4a98b5f`, image `15de0cfab7e3`/`100523df1343`, token `c7c511cb9cb9192e`):** nút đóng banner error/success có `id` ổn định duy nhất `workflow-screen-btn-close-error`/`-success` (banner `workflow-screen-banner-error`/`-success`), chọn bằng `#id`; mobile `390×844` rect **67.8×40px** (≥40×40), `touchAudit` **bad=0** trên mọi luồng (fallback 54/0 & 50/0, real403 28/0, success mobile 24/0); desktop `1440×1000` rect **67.8×32**/`67.3×32` (32±1); click đóng xóa banner (error/success); i18n vi/en đúng; mock 403 vi/en desktop+mobile, fallback admin desktop+mobile, **real API 403 desktop+mobile**, success banner en mock + CRM_ADMIN/CFO thật vi; 0 raw key, 0 app `console.error`/`pageerror`, overflow 0, 1 `<h1>`; `results-browser.json` 156/156; ảnh `r8-17`–`r8-19`, `r8-23`–`r8-28`, §4.20 R-16 |
| [`BUG-841`](../07_items/BUG-841_crm_approval_action_task_id_not_bound_to_link.md) | **High** (mới r9) | 4 CRM approval-action endpoint tin `task_id` client — task thuộc workflow khác vẫn được chấp nhận, đổi trạng thái chéo 2 entity (`IR-09`, `REV-S14-006`) | Caller có permission duyệt + task hợp lệ của workflow khác (vd. `BRANCH_MANAGER` có task RMA) gửi `task_id` đó cho `POST /crm/contracts/{id}/approval-action`; tương tự quotation/RMA/payment-reversal | Expected: 400 validation `task_id` `VALIDATION_INVALID`, không mutate task/entity/link/event/audit; Actual (trước fix): task workflow khác được chấp nhận, 2 entity bị đổi trạng thái | **Verified** — QA retest vòng 9 | **QA retest vòng 9 (`TR-S14-001` 1.10, 2026-12-28, baseline `dbc7256b`, image `7658f25155ab`/`1980cdac4640`, token `c7c511cb9cb9192e`):** `CrmWorkflowSupport.requireOpenLinkTask` chạy sau open link + trước `workflows.act` ở 4 service; API live `api-r9` **170/170** (124 regression giống r8 + **46/46 IR-09**) — 15 negative mismatch cùng role + cross-role (`BRANCH_MANAGER` dùng task RMA gọi contract; `CFO` dùng task contract gọi RMA/quotation/payment-reversal; `SALES_MANAGER`/`BRANCH_MANAGER` chéo quotation) → **400 `CRM_VALIDATION_FAILED`** `errors[0].field="task_id"` `code="VALIDATION_INVALID"`, snapshot task/assignees/candidates/action_votes/claimed_by/completed_at/events + entity status/linkOpen/links/approval_history/field_diffs + instanceEvents/processedEvents/outboxEvents **không đổi** (15/15 `unchanged=true`); 8 thiếu `task_id` → 400 `VALIDATION_REQUIRED`; 4 task `COMPLETED` → 400 `VALIDATION_INVALID`; 8 happy path task đúng → 200 (`ACTIVE`/`APPROVED`/`APPROVED_WAIT_INVENTORY`/`REVERSED`); 1 không open link → 409 `CRM_WORKFLOW_LINK_NOT_FOUND` `params.contract_id`, link khôi phục `OPEN`; backend full CRM `Crm*IntegrationTest` **26 class / 100 test Pass** (gồm `CrmApprovalTaskBindingIntegrationTest` 7/7) trên `openerp_test_s14_qa9_crm` + Redis `/9`; `WorkflowCrmContractsIntegrationTest` 8/8; `GlobalRolePermissionIsolationApiTest` 3/3; evidence `results-api.json`, `results-ir09.json` §4.21 R-19/R-21 |
| [`BUG-842`](../07_items/BUG-842_mobile_receivables_page_header_h1_collapsed_regression.md) | **High** | Hồi quy mới từ fix `BUG-835`: PageHeader mobile `390×844` tại CRM Receivables ép `<h1>` width 0/cao 260px (13 dòng chữ dọc), header 273px, footer `#crm-receivable-list-footer` 875–985 > viewport 844, trang không cuộn được → không tới được footer/bảng | Mở `/settings/apps/crm/receivables` ở mobile `390×844` sau khi có khoản quá hạn; đo `#crm-receivable-header-title`, `#crm-receivable-list-footer`, `documentElement.scrollHeight` | Expected: 1 `<h1>` visible đủ tiêu đề (wrap trong bề rộng còn lại), footer trong viewport, cuộn tới bảng/footer; Actual: h1 width 0/height 260 (13 dòng), header 273px, footer 875–985 (`visible=false`), `docScrollH=844` không cuộn; tiêm CSS `truncate` cũ runtime-only → header 53px/footer 725–835 | **Verified — QA retest vòng 11** (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12; lịch sử: Open — High phát hiện QA r10 → PM cấp ID `BUG-842`/`TASK-829` 2026-12-28 → Developer Fixed) | **QA retest vòng 10 (`TR-S14-001` 1.11, baseline `c6d55568`):** `browser.390x844.crm-receivables` Fail — h1 width 0/cao 260 13 dòng, header 273px, footer 875–985 > 844, không cuộn; tiêm CSS truncate cũ runtime-only → header 53/footer 725–835; `results-new-finding.json`, ảnh r10-06, §4.22 R-24; **QA retest vòng 11 (`TR-S14-001` 1.12, baseline `0f9a9ed0`):** CRM Receivables mobile `390×844` **đạt** — `#crm-receivable-header-title` "Công nợ phải thu" **144×20/1 dòng** (`lineCount=1`, `clientWidth=scrollWidth=144`, `fullyVisible`), header `#crm-receivable-header` **81px**, footer `#crm-receivable-list-footer` **725–835** trong viewport 844 (`visible=true`), overflow 0, 1 visible h1, stable `titleId`, touch 81/0 bad, 0 console.error; desktop 1440 h1 144×20 1 dòng/header 45px/footer visible; `browser-r11` **95/95** — §4.23 R-27, `results-browser.json`, Hình 287, 291, 309 |

Không đóng Sprint khi còn Critical/High. Giữ lịch sử Fail/Blocked cũ khi retest. **Lượt retest vòng 9 (`1.10`, baseline `dbc7256b`, giữ lịch sử 1.0–1.9): `BUG-841` High → Verified; 0 Critical/High mở; 0 check Fail; AC 34/34 Pass; `BUG-833`/`BUG-834`/`BUG-838`/`BUG-839`/`BUG-840` giữ Verified; `BUG-815`/`BUG-832` Medium + `BUG-835`/`BUG-836`/`BUG-837` Low Open-Deferred theo PM decision 2026-12-28 → QA sign-off PASS phạm vi Sprint 14; PM Gate DoD và independent reviewer xác nhận lại `REV-S14-006` (`IR-09`) vẫn Pending; Owner acceptance đã ghi nhận ACCEPTED 2026-12-28 trong `REV-S14-006` 1.0 (QA không ký thay).** Liên kết: [`BUG-833`](../07_items/BUG-833_workflow_task_action_actor_user_id_spoofing.md), [`BUG-834`](../07_items/BUG-834_workflow_inbox_scope_all_role_holder.md), [`BUG-838`](../07_items/BUG-838_cross_tenant_global_role_permission_mutation.md), [`BUG-839`](../07_items/BUG-839_workflow_inbox_403_generic_message_no_mine_fallback.md), [`BUG-840`](../07_items/BUG-840_workflow_banner_close_button_mobile_touch_target_missing_id.md), [`BUG-841`](../07_items/BUG-841_crm_approval_action_task_id_not_bound_to_link.md). PM Gate DoD và independent reviewer `REV-S14-006` xác nhận lại `IR-09` vẫn **Pending**; Owner acceptance ghi nhận ACCEPTED 2026-12-28 trong `REV-S14-006` 1.0.


**Lượt retest vòng 11 (`1.12`, baseline `0f9a9ed0`, carry-over Sprint 14→15 sau fix `BUG-842`/`TASK-829`, giữ lịch sử 1.0–1.11):** `BUG-842` High, `BUG-835` Low, `BUG-815` Medium, `BUG-832` Medium, `BUG-836` Low, `BUG-837` Low → **Verified**; **0 Critical/High mở**; **0 ticket carry-over mở**; API targeted 47/47; static 37/37; cache 9/9; browser 95/95 (0 app console.error); backend r10 162 test kế thừa (backend source diff 0); 26 ảnh r11 mới 100% md5 duy nhất/cross-dir overlap 0 nhúng đủ Hình 287–312; **QA sign-off retest carry-over PASS**; Sprint 14 closure 1.10 giữ nguyên lịch sử; không sửa code sản phẩm/không commit/push; PM verified 2026-12-28; GitHub Closed; PR #221 open.

Liên kết: [`BUG-842`](../07_items/BUG-842_mobile_receivables_page_header_h1_collapsed_regression.md), [`TASK-829`](../../sprint_15_plugin_purchasing/07_items/TASK-829_fix_bug_842_page_header_mobile_action_buttons.md), [`BUG-835`](../07_items/BUG-835_page_header_mobile_h1_truncated.md), [`TASK-826`](../../sprint_15_plugin_purchasing/07_items/TASK-826_fix_bug_835_page_header_mobile_h1_truncate.md), [`BUG-815`](../07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md), [`BUG-832`](../07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md), [`BUG-836`](../07_items/BUG-836_ac21_account_merge_wording_reconciliation.md), [`BUG-837`](../07_items/BUG-837_host_dist_tailwind_deviation.md), [`TASK-824`](../../sprint_15_plugin_purchasing/07_items/TASK-824_fix_bug_815_inventory_bin_aware_availability_reservation.md), [`TASK-825`](../../sprint_15_plugin_purchasing/07_items/TASK-825_fix_bug_832_receivables_aging_processed_events_race.md), [`TASK-827`](../../sprint_15_plugin_purchasing/07_items/TASK-827_reconcile_bug_836_ac21_des_api_trace_wording.md), [`TASK-828`](../../sprint_15_plugin_purchasing/07_items/TASK-828_fix_bug_837_tailwind_content_scope_host_image.md).

**Lượt retest vòng 10 (`1.11`, baseline `c6d55568`, carry-over Sprint 14→15, giữ lịch sử 1.0–1.10):** `BUG-815`/`BUG-832`/`BUG-836`/`BUG-837` → **Verified**; `BUG-835` → **Fail** (fix đạt Leads mobile nhưng gây hồi quy High mới trên mobile Receivables; đề xuất `BUG-842`/`TASK-829`); 0 Critical/High đã cấp ID mới nhưng **1 High đề xuất chờ PM**; 4/5 ticket Verified; API targeted 47/47; static 36/36; cache 9/9; browser 42/43; backend inventory 19 class / 60 test + CRM full 28 class / 102 test Pass; evidence 16 ảnh mới; **QA KHÔNG sign-off retest carry-over**; Sprint 14 closure 1.10 giữ nguyên lịch sử; không sửa code sản phẩm/không commit/push.

Liên kết: [`BUG-815`](../07_items/BUG-815_inventory_bin_mode_availability_reservation_mismatch.md), [`BUG-832`](../07_items/BUG-832_crm_receivables_aging_race_processed_events_500.md), [`BUG-835`](../07_items/BUG-835_page_header_mobile_h1_truncated.md), [`BUG-836`](../07_items/BUG-836_ac21_account_merge_wording_reconciliation.md), [`BUG-837`](../07_items/BUG-837_host_dist_tailwind_deviation.md), [`TASK-824`](../../sprint_15_plugin_purchasing/07_items/TASK-824_fix_bug_815_inventory_bin_aware_availability_reservation.md), [`TASK-825`](../../sprint_15_plugin_purchasing/07_items/TASK-825_fix_bug_832_receivables_aging_processed_events_race.md), [`TASK-826`](../../sprint_15_plugin_purchasing/07_items/TASK-826_fix_bug_835_page_header_mobile_h1_truncate.md), [`TASK-827`](../../sprint_15_plugin_purchasing/07_items/TASK-827_reconcile_bug_836_ac21_des_api_trace_wording.md), [`TASK-828`](../../sprint_15_plugin_purchasing/07_items/TASK-828_fix_bug_837_tailwind_content_scope_host_image.md).


## 6. Kiểm chứng bổ trợ

### 6.1. Backend tests — PostgreSQL 16 + Redis 7 thật (không H2/mock DB)

**Lượt retest vòng 11 (`1.12`, baseline `0f9a9ed0`):** **Kế thừa kết quả backend r10 (không chạy lại full suite theo work order)** — diff `c6d55568..0f9a9ed0` có **0 file backend/migration/inventory/CRM source** thay đổi (code sản phẩm duy nhất `src/frontend/shared/components/page-header/page-header.component.html`); `results-backend-carryforward.json` ghi `backendSourceIdentical=true`, `backendChangedFiles=[]`, `pageHeaderDiffText` 2 dòng, git tree object hash các nhánh; r10 QA10 (PostgreSQL 16 + Redis 7 thật, `openerp_test_s14_qa10_*` + `qa10-redis`) đã chạy **inventory 19 class / 60 test + CRM 28 class / 102 test = 162 test Pass**, 0 Fail/Error/Skipped (chi tiết bảng dưới giữ nguyên lịch sử r10); r11 **không** tạo DB/Redis test mới, không dùng H2/mock DB; image backend giữ `434312fe9ab4` (container start 13:07:16Z healthy). Web/image rebuild r11 chỉ tác động frontend đã kiểm ở §6.3.

**Lượt retest vòng 10 (`1.11`, baseline `c6d55568`):** rebuild/redeploy từ HEAD `c6d55568` giữ PostgreSQL 16/Redis 7/volume: backend `openerp/openerp-backend:sme-local` `434312fe9ab4` (created 2026-12-28T13:04:40Z, container start 13:07:16Z) + web `openerp/openerp-web:sme-local` `498f3b72076d` (created 13:06:22Z, container start 13:08:05Z); 4/4 SME healthy; Flyway `V12.15.1` applied; log `.tmp/qa-s14-r10/logs/01-docker-build.log` (`BUILD_EXIT=0`), `02-compose-up.log` (`UP_EXIT=0`), `03-deploy-check.txt`. DB/Redis test **QA10 mới (QA sở hữu, container Redis riêng `qa10-redis` port 16379)** — không dùng DB Dev/QA9/live, không H2/mock DB.

| Bước | Lệnh (rút gọn) | DB PostgreSQL / Redis | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 00 | `docker compose build backend web && docker compose up -d --no-deps backend web` | giữ DB `openerp` + volume; PG/Redis started 02:19:57Z | BUILD SUCCESS; 4/4 healthy; host dist rebuild exit 0 (531.0s) | image backend `434312fe9ab4`, web `498f3b72076d`; token `eaaea3ae5f4fdd25` |
| 01 | `bash .tmp/qa-s14-r10/backend-r10.sh all` → `mvn -B -f plugins/pom.xml -pl inventory -Duser.timezone=UTC -Dinv.test.db=openerp_test_s14_qa10_inv -Dinv.test.redis.index=10 test` | `openerp_test_s14_qa10_inv` + `qa10-redis` `/10` | **19 class / 60 test Pass**, 0 Fail/Error/Skipped, BUILD SUCCESS, 6:07 min (19:53:42–19:59:52 +07) | log `01-inventory-full-suite.log`; gồm `InventoryBinReservationIntegrationTest` **6/6** (133.9s) |
| 02 | `mvn -B -f plugins/pom.xml -pl crm -Dtest='Crm*IntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_qa10_crm -Dcrm.test.redis.index=9 -Dcrm.db.append=openerp_test_s14_qa10_append -Dcrm.db.backfill=openerp_test_s14_qa10_backfill -Dcrm.db.rls=openerp_test_s14_qa10_rls test` | `openerp_test_s14_qa10_crm` (+`_qa10_append`/`_qa10_backfill`/`_qa10_rls`) + `qa10-redis` `/9` | **28 class / 102 test Pass**, 0 Fail/Error/Skipped, BUILD SUCCESS, 51:41 min (19:59:53–20:51:40 +07) | log `02-crm-full-suite.log`; chạy trọn vẹn; gồm `CrmSalesOrderBinModeIntegrationTest` 1/1 (87.13s), `CrmReceivablesAgingConcurrencyIntegrationTest` 1/1 (71.74s) |
| 03 | `docker exec` kiểm schema/RLS/grants/registry + Flyway (`deploy-check-r10.sh`) | live DB `openerp` | Pass: `V12.15.1` applied; `bin_allocations jsonb` nullable; constraint `chk_res_bin_allocations_array`; RLS `t|t`, policy 1, grants/column privileges; `sys_entity_registry` `inventory|StockReservation|stock_reservations|t` | log `03-deploy-check.txt` → evidence `results-deploy-check.txt` |

- Tổng r10: **162 test Pass** (19 class inventory + 28 class CRM); 0 Fail/Error/Skipped; không H2/mock DB. Optional core tests (`ModuleBoundaryArchitectureTest`, `ModuleRegistryTest`, `ModuleFoundationIntegrationTest`) **Not Run** r10 (tùy chọn; ghi §8).
- Danh sách class inventory (19 class / 60 test):

| Class | Tests | Time (s) |
| :--- | ---: | ---: |
| `InventoryBinReservationIntegrationTest` | 6 | 133.9 |
| `InventoryConfigExportAuditRework4Test` | 4 | 8.5 |
| `InventoryContractTest` | 4 | 1.5 |
| `InventoryDtoNameEnrichmentTest` | 2 | 5.7 |
| `InventoryHarnessSmokeTest` | 1 | 0.1 |
| `InventoryInProcessApiIntegrationTest` | 5 | 9.4 |
| `InventoryIssueRework4Test` | 3 | 4.9 |
| `InventoryLocationBulkTest` | 3 | 6.1 |
| `InventoryMapConfigOverrideTest` | 1 | 130.8 |
| `InventoryMasterDataRework4Test` | 3 | 5.8 |
| `InventoryPageSizeContractTest` | 1 | 0.6 |
| `InventoryPermissionRework4Test` | 4 | 1.7 |
| `InventoryReceiptRework4Test` | 6 | 11.5 |
| `InventoryReversalPeriodRework4Test` | 4 | 9.0 |
| `InventoryScanAndBranchesTest` | 3 | 3.8 |
| `InventoryStocktakeRework4Test` | 3 | 5.4 |
| `InventoryTransferRework4Test` | 2 | 7.1 |
| `InventoryWarehouseLocationTest` | 3 | 2.2 |
| `InventoryWorkspaceOverviewTest` | 2 | 5.7 |

- Danh sách class CRM (28 class / 102 test):

| Class | Tests | Time (s) |
| :--- | ---: | ---: |
| `CrmAccountApiIntegrationTest` | 7 | 163.1 |
| `CrmApiContractIntegrationTest` | 6 | 187.2 |
| `CrmApprovalTaskBindingIntegrationTest` | 7 | 234.0 |
| `CrmAuditApiIntegrationTest` | 5 | 105.7 |
| `CrmContractArApiIntegrationTest` | 2 | 114.5 |
| `CrmCreditConcurrencyIntegrationTest` | 1 | 106.6 |
| `CrmDocumentApiIntegrationTest` | 4 | 112.1 |
| `CrmFormIntegrationTest` | 2 | 81.0 |
| `CrmLeadApiIntegrationTest` | 8 | 82.5 |
| `CrmOpportunityApiIntegrationTest` | 2 | 71.9 |
| `CrmOutboxIdempotencyIntegrationTest` | 4 | 134.5 |
| `CrmOwnDataScopeIntegrationTest` | 2 | 118.4 |
| `CrmQaRetestRound3IntegrationTest` | 6 | 118.7 |
| `CrmQuotationApiIntegrationTest` | 3 | 114.6 |
| `CrmReceivablesAgingConcurrencyIntegrationTest` | 1 | 71.7 |
| `CrmReportApiIntegrationTest` | 1 | 115.4 |
| `CrmRmaApiIntegrationTest` | 2 | 124.4 |
| `CrmRolePermissionIntegrationTest` | 5 | 144.7 |
| `CrmSalesOrderApiIntegrationTest` | 3 | 126.3 |
| `CrmSalesOrderBinModeIntegrationTest` | 1 | 87.1 |
| `CrmSettingsApiIntegrationTest` | 5 | 84.0 |
| `CrmSodGuardIntegrationTest` | 5 | 80.0 |
| `CrmTicketApiIntegrationTest` | 2 | 77.6 |
| `CrmWorkflowActorScopeIntegrationTest` | 4 | 81.0 |
| `CrmWorkflowRoleUsersIntegrationTest` | 3 | 78.8 |
| `db.CrmAppendOnlyIntegrationTest` | 3 | 66.7 |
| `db.CrmMigrationBackfillIntegrationTest` | 2 | 112.5 |
| `db.CrmRlsIntegrationTest` | 6 | 65.7 |

> **Lượt retest vòng 9 (`1.10`, baseline `dbc7256b`):** rebuild/redeploy từ HEAD `dbc7256b` giữ PostgreSQL 16/Redis 7/volume (`openerp-pgdata`, `openerp-storage`): backend `openerp/openerp-backend:sme-local` `7658f25155ab` (digest `sha256:7658f25155abce30855930215de2d6a17486d07606ba826da05b929ead175773`, created 2026-12-28T09:02:07Z, container start 09:04:24Z) + web `openerp/openerp-web:sme-local` `1980cdac4640` (digest `sha256:1980cdac4640070a642a1f173b27c11e7f8ebe06c224dc8bb8b217659674d7ff`, created 07:14:56Z, container start 09:04:47Z) bằng `docker compose build backend web && docker compose up -d --no-deps backend web`; 4/4 container healthy; Flyway `V12.15.0`/`V12.14.0` giữ nguyên; log `.tmp/qa-s14-r9/logs/01-docker-build.log` (`BUILD_EXIT=0`), `02-compose-up.log` (`UP_EXIT=0`), `03-deploy-check.txt`. Diff `4190a05c..dbc7256b` chỉ gồm 5 service CRM + 2 test CRM (`CrmApprovalTaskBindingIntegrationTest`, `CrmTestEnv823`) + docs contract/items/review — **web source không đổi**.
>
> | Bước | Lệnh (rút gọn) | DB PostgreSQL / Redis | Kết quả | Ghi chú |
> | :--- | :--- | :--- | :--- | :--- |
> | 00 | `docker compose build backend web && docker compose up -d --no-deps backend web` | giữ DB `openerp` + volume | BUILD SUCCESS; 4/4 healthy; container start 09:04:24Z/09:04:47Z | image backend `7658f25155ab`, web `1980cdac4640` |
> | 01 | `bash .tmp/qa-s14-r9/backend-r9.sh all` → `mvn -B -f plugins/pom.xml -pl crm -Dtest='Crm*IntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_qa9_crm -Dcrm.test.redis.index=9 -Dcrm.db.append=openerp_test_s14_qa9_append -Dcrm.db.backfill=openerp_test_s14_qa9_backfill -Dcrm.db.rls=openerp_test_s14_qa9_rls test` | `openerp_test_s14_qa9_crm` (+`_qa9_append`/`_qa9_backfill`/`_qa9_rls`) + Redis `/9` | **26 class / 100 test Pass**, 0 Fail/Error/Skipped, BUILD SUCCESS, 48:50 min (16:17:32–17:06:22 +07) | log `02-crm-full-suite.log`; chạy trọn vẹn không dừng giữa chừng; gồm `CrmApprovalTaskBindingIntegrationTest` **7/7 Pass** (134.6 s) |
> | 02 | `mvn -B -f plugins/pom.xml -pl workflow -Dtest='WorkflowCrmContractsIntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC -Dworkflow.test.db=openerp_test_s14_qa9_wf -Dworkflow.test.redis.index=10 test` | `openerp_test_s14_qa9_wf` + Redis `/10` | **8/8 Pass**, 0 Fail/Error/Skipped, BUILD SUCCESS, 52.65 s | log `03-workflow-contracts.log` |
> | 03 | `mvn -B -f src/backend/pom.xml test -Dtest='GlobalRolePermissionIsolationApiTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC` (env DB `openerp_test_s14_qa9_iam`, Redis `/12`) | `openerp_test_s14_qa9_iam` + Redis `/12` | **3/3 Pass**, 0 Fail/Error/Skipped, BUILD SUCCESS, 89.1 s | log `07-iam-global-role-isolation.log`; DB tạo mới QA sở hữu; Redis `/12` QA8 tồn dư flush về 0 trước khi chạy |
>
> - Tổng r9: **111** (CRM full 26 class / 100 test + workflow 8 + IAM global role 3); 0 Fail/Error/Skipped; không H2/mock DB.
> - Danh sách class CRM (26 class / 100 test):
>
> > | `CrmAccountApiIntegrationTest` | 7 | 210.4 |
> | `CrmApiContractIntegrationTest` | 6 | 139.3 |
> | `CrmApprovalTaskBindingIntegrationTest` | 7 | 134.6 |
> | `CrmAuditApiIntegrationTest` | 5 | 115.3 |
> | `CrmContractArApiIntegrationTest` | 2 | 75.1 |
> | `CrmCreditConcurrencyIntegrationTest` | 1 | 102.5 |
> | `CrmDocumentApiIntegrationTest` | 4 | 115.9 |
> | `CrmFormIntegrationTest` | 2 | 98.9 |
> | `CrmLeadApiIntegrationTest` | 8 | 89.8 |
> | `CrmOpportunityApiIntegrationTest` | 2 | 111.6 |
> | `CrmOutboxIdempotencyIntegrationTest` | 4 | 118.5 |
> | `CrmOwnDataScopeIntegrationTest` | 2 | 100.5 |
> | `CrmQaRetestRound3IntegrationTest` | 6 | 126.6 |
> | `CrmQuotationApiIntegrationTest` | 3 | 125.4 |
> | `CrmReportApiIntegrationTest` | 1 | 77.8 |
> | `CrmRmaApiIntegrationTest` | 2 | 114.4 |
> | `CrmRolePermissionIntegrationTest` | 5 | 107.5 |
> | `CrmSalesOrderApiIntegrationTest` | 3 | 112.6 |
> | `CrmSettingsApiIntegrationTest` | 5 | 73.3 |
> | `CrmSodGuardIntegrationTest` | 5 | 103.5 |
> | `CrmTicketApiIntegrationTest` | 2 | 113.5 |
> | `CrmWorkflowActorScopeIntegrationTest` | 4 | 125.1 |
> | `CrmWorkflowRoleUsersIntegrationTest` | 3 | 117.3 |
> | `db.CrmAppendOnlyIntegrationTest` | 3 | 83.4 |
> | `db.CrmMigrationBackfillIntegrationTest` | 2 | 123.4 |
> | `db.CrmRlsIntegrationTest` | 6 | 64.2 |
>
> - Protected DB check: so khớp snapshot `PG_VERSION` `00-pgversion-before-all.txt`/`00-pgversion-after-all.txt` — chỉ thêm 3 DB QA9 (openerp_test_s14_qa9_crm, openerp_test_s14_qa9_iam, openerp_test_s14_qa9_wf), 0 DB khác thay đổi/removed (DB phụ `_qa9_append`/`_qa9_backfill`/`_qa9_rls` do test tạo và tự xóa trong lúc chạy, không tồn lưu); Redis `/9` 0→0, `/10` 0→0, `/12` 0→10; log tổng `.tmp/qa-s14-r9/logs/00-summary-r9.txt`; driver log `.tmp/qa-s14-r9/logs/backend-r9-driver.log` (kết quả cuối `BACKEND_R9_EXIT=0`).
>
> - Image evidence: container `openerp-backend` (image `sha256:7658f25155ab…`) chứa `/app/lib/main/com.vn9melody.openerp.plugins.plugin-crm-1.0.0-lib.jar` 1.219.628 byte; `CrmWorkflowSupport.class` có `requireOpenLinkTask`/`CRM_WORKFLOW_LINK_NOT_FOUND`/`VALIDATION_INVALID`; `CrmContractService`/`CrmQuotationService`/`CrmRmaService`/`CrmReceivableService` mỗi class tham chiếu `requireOpenLinkTask` ×1 — log `.tmp/qa-s14-r9/logs/01b-container-jar-check.log`.
>

> **Lượt retest vòng 8 (`1.9`, baseline `a4a98b5f`):** rebuild/redeploy từ HEAD `a4a98b5f` giữ PostgreSQL 16/Redis 7/volume (`openerp-pgdata`, `openerp-storage`): backend `openerp/openerp-backend:sme-local` `15de0cfab7e3` (digest `sha256:15de0cfab7e32ef01031d226ab84e9692802b34e3117c937e7681c095bab8059`, created 2026-12-28T07:13:07Z, container start 07:15:36Z) + web `openerp/openerp-web:sme-local` `100523df1343` (digest `sha256:100523df1343d9e9cebd10b4b23bdb47c229371db65bc758013fcbe9ad8e2793`, created 07:14:56Z, container start 07:15:59Z) bằng `docker compose build backend web && docker compose up -d --no-deps backend web`; 4/4 container healthy; Flyway `V12.15.0`/`V12.14.0` giữ nguyên; log `.tmp/qa-s14-r8/logs/01-docker-build.log` (`BUILD_EXIT=0`), `02-compose-up.log` (`UP_EXIT=0`), `03-deploy-check.txt`. Diff `1a831c67..a4a98b5f` chỉ gồm `plugins/workflow/web/src/app/workflow-screen.component.html` + docs QA/evidence r7 → **backend source giống hệt `1a831c67`**.
>
> | Bước | Lệnh (rút gọn) | DB PostgreSQL / Redis | Kết quả | Ghi chú |
> | :--- | :--- | :--- | :--- | :--- |
> | 00 | `docker compose build backend web && docker compose up -d --no-deps backend web` | giữ DB `openerp` + volume | BUILD SUCCESS; 4/4 healthy; container start 07:15:36Z/07:15:59Z | image backend `15de0cfab7e3`, web `100523df1343` |
> | 01 | `bash .tmp/qa-s14-r8/backend-r8.sh smoke8` → `mvn -B -f src/backend/pom.xml test -Dtest='GlobalRolePermissionIsolationApiTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC` (env DB `openerp_test_s14_qa8_iam`, Redis `/12`) | `openerp_test_s14_qa8_iam` + Redis `/12` | **3/3 Pass**, 0 Fail/Error/Skipped, 155.2s, BUILD SUCCESS | log `07-iam-global-role-isolation.log`; DB tạo mới QA sở hữu (không dùng `openerp_test_s14_821_iam`/`_qa7_iam`); Redis `/12` QA7 tồn dư 39 key (TTL) flush về 0 trước khi chạy |
> | 02 | `mvn -B -f plugins/pom.xml -pl crm -Dtest='CrmWorkflowActorScopeIntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_qa8_crm_actor -Dcrm.test.redis.index=9 test` | `openerp_test_s14_qa8_crm_actor` + Redis `/9` | **4/4 Pass**, 0 Fail/Error/Skipped, 128.0s, BUILD SUCCESS | log `08-crm-actor-scope.log` |
> | 03 | `mvn -B -f plugins/pom.xml -pl workflow -Dtest='WorkflowCrmContractsIntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC -Dworkflow.test.db=openerp_test_s14_qa8_wf -Dworkflow.test.redis.index=10 test` | `openerp_test_s14_qa8_wf` + Redis `/10` | **8/8 Pass**, 0 Fail/Error/Skipped, 79.72s, BUILD SUCCESS | log `09-workflow-contracts.log` |
> | 04 | Không chạy lại full CRM suite r8 (backend source không đổi) — reference r7 | `openerp_test_s14_qa7_crm` (+`_qa7_append`/`_qa7_backfill`/`_qa7_rls`) + Redis `/9` | r7 **25 class / 93 test Pass**, 0 Fail/Error/Skipped; IAM regression r7 16/16 | §6.1 lịch sử r7; xác nhận `git diff 1a831c67..a4a98b5f` chỉ `workflow-screen.component.html` + docs |
>
> - Tổng r8 smoke: **15** (IAM 3 + CRM actor/scope 4 + workflow 8), 0 Fail/Error/Skipped; không H2/mock DB.
> - Protected DB check: so khớp snapshot `PG_VERSION` `00-pgversion-before-smoke8.txt`/`00-pgversion-after-smoke8.txt` — chỉ thêm 3 DB QA8 (`openerp_test_s14_qa8_iam`, `_qa8_crm_actor`, `_qa8_wf`), **0 DB khác thay đổi**; Redis `/9`: 0→0, `/10`: 0→0, `/12`: 0→10 sau IAM (key QA8 riêng, TTL); log tổng `.tmp/qa-s14-r8/logs/00-summary-r8.txt`.
>

> **Lượt retest vòng 7 (`1.8`, baseline `1a831c67`):** rebuild/redeploy từ HEAD `1a831c67` giữ PostgreSQL 16/Redis 7/volume (`openerp-pgdata`, `openerp-storage`): backend `openerp/openerp-backend:sme-local` `801d7391a029` (digest `sha256:801d7391a02952ed196fcda23f4889bb19b3b3f2dc7fea3f1ad2268c4772a2cf`, created 2026-12-28T05:45:33Z, container start 05:47:21Z) + web `openerp/openerp-web:sme-local` `2c16545223f1` (digest `sha256:2c16545223f15ad9da55f6e08ce67592c5f1ceb52b31331e9f2f0d6d08e776de`, created 05:46:49Z, container start 05:47:55Z) bằng `docker compose build backend web && docker compose up -d --no-deps backend web`; 4/4 container healthy; Flyway `V12.15.0`/`V12.14.0` success giữ nguyên; log `.tmp/qa-s14-r7/logs/01-docker-build.log` (`BUILD_EXIT=0`), `02-compose-up.log` (`UP_EXIT=0`), `03-deploy-check.txt`.
>
> | Bước | Lệnh (rút gọn) | DB PostgreSQL / Redis | Kết quả | Ghi chú |
> | :--- | :--- | :--- | :--- | :--- |
> | 00 | `docker compose build backend web && docker compose up -d --no-deps backend web` | giữ DB `openerp` + volume | BUILD SUCCESS; 4/4 healthy; container start 05:47:21Z/05:47:55Z | image backend `801d7391a029`, web `2c16545223f1` |
> | 01 | `bash .tmp/qa-s14-r7/backend-r7.sh wf` → `mvn -B -f plugins/pom.xml -pl workflow -Dtest='WorkflowCrmContractsIntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC -Dworkflow.test.db=openerp_test_s14_qa7_wf -Dworkflow.test.redis.index=10 test` | `openerp_test_s14_qa7_wf` + Redis `/10` | **8/8 Pass**, 0 Fail/Error/Skipped, BUILD SUCCESS, 98.75s (13:03:13–13:05:20 +07) | log `03-workflow-contracts.log` |
> | 02 | `bash .tmp/qa-s14-r7/backend-r7.sh iam` → `GlobalRolePermissionIsolationApiTest` (DB tạo mới QA sở hữu) | `openerp_test_s14_qa7_iam` + Redis `/12` | **3/3 Pass**, BUILD SUCCESS, 192.4s (13:05:33–13:09:27 +07) | log `04-iam-global-role-isolation.log`; **không** dùng `openerp_test_s14_821_iam` của Dev |
> | 03 | `... -Dtest='RoleApiTest,RolePermissionApiTest,UserRoleApiTest,DataPolicyApiTest'` | `openerp_test_s14_qa7_iam` + Redis `/12` | **16/16 Pass** (DataPolicy 5 + RoleApi 3 + RolePermission 4 + UserRole 4), BUILD SUCCESS, 2:44 (13:09:27–13:12:16 +07) | log `05-iam-role-regression.log` |
> | 04 | `bash .tmp/qa-s14-r7/backend-r7.sh crm` → `mvn -B -f plugins/pom.xml -pl crm -Dtest='Crm*IntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_qa7_crm -Dcrm.test.redis.index=9 -Dcrm.db.append=openerp_test_s14_qa7_append -Dcrm.db.backfill=openerp_test_s14_qa7_backfill -Dcrm.db.rls=openerp_test_s14_qa7_rls test` | `openerp_test_s14_qa7_crm` (+`_qa7_append`/`_qa7_backfill`/`_qa7_rls`) + Redis `/9` | **25 class / 93 test Pass**, 0 Fail/Error/Skipped, BUILD SUCCESS, 44:27 min (13:13:36–13:58:08 +07) | log `02-crm-full-suite.log`; chạy trọn vẹn không dừng giữa chừng |
>
> - Tổng r7: **120** (CRM full 25 class / 93 test Pass + workflow 8 + IAM global role 3 + IAM regression 16); 0 Fail/Error/Skipped; không H2/mock DB.
> - Danh sách class CRM (25 class / 93 test):
>
> | Class | Tests | Time (s) |
> | :--- | :--- | :--- |
> | `CrmAccountApiIntegrationTest` | 7 | 168.6 |
> | `CrmApiContractIntegrationTest` | 6 | 108.3 |
> | `CrmAuditApiIntegrationTest` | 5 | 110.5 |
> | `CrmContractArApiIntegrationTest` | 2 | 110.3 |
> | `CrmCreditConcurrencyIntegrationTest` | 1 | 138.5 |
> | `CrmDocumentApiIntegrationTest` | 4 | 204.2 |
> | `CrmFormIntegrationTest` | 2 | 145.1 |
> | `CrmLeadApiIntegrationTest` | 8 | 117.0 |
> | `CrmOpportunityApiIntegrationTest` | 2 | 77.3 |
> | `CrmOutboxIdempotencyIntegrationTest` | 4 | 106.5 |
> | `CrmOwnDataScopeIntegrationTest` | 2 | 102.8 |
> | `CrmQaRetestRound3IntegrationTest` | 6 | 107.8 |
> | `CrmQuotationApiIntegrationTest` | 3 | 101.9 |
> | `CrmReportApiIntegrationTest` | 1 | 96.2 |
> | `CrmRmaApiIntegrationTest` | 2 | 96.1 |
> | `CrmRolePermissionIntegrationTest` | 5 | 79.6 |
> | `CrmSalesOrderApiIntegrationTest` | 3 | 94.9 |
> | `CrmSettingsApiIntegrationTest` | 5 | 79.8 |
> | `CrmSodGuardIntegrationTest` | 5 | 81.7 |
> | `CrmTicketApiIntegrationTest` | 2 | 83.2 |
> | `CrmWorkflowActorScopeIntegrationTest` | 4 | 85.2 |
> | `CrmWorkflowRoleUsersIntegrationTest` | 3 | 85.0 |
> | `db.CrmAppendOnlyIntegrationTest` | 3 | 70.0 |
> | `db.CrmMigrationBackfillIntegrationTest` | 2 | 118.8 |
> | `db.CrmRlsIntegrationTest` | 6 | 56.8 |
>
> - Protected DB check: so khớp snapshot `PG_VERSION` `00-pgversion-before-crm.txt` / `00-pgversion-after-crm.txt` (và before/after wf, iam) — không đổi ở DB protected khác (chỉ DB QA7 `_qa7_*` được tạo/ghi); Redis `/9`: 0 → 0, `/10`: 0 → 0, `/12`: 0 → 55 sau IAM (còn 39 cuối phiên do key TTL hết hạn) — dữ liệu QA7 riêng, không flush; log tổng `.tmp/qa-s14-r7/logs/00-summary.txt`.
>
>
> **Lượt retest vòng 6 (`1.7`, baseline `aaeca824`):** rebuild/redeploy backend `openerp/openerp-backend:sme-local` `32e393e3c814` (digest `sha256:32e393e3c81470319d560d4323c04412065a193a5cc91958c79297d1e573b894`, start 2026-12-28T04:11:31Z) + web `openerp/openerp-web:sme-local` `e478fb3fdb43` (digest `sha256:e478fb3fdb43980d1639bb9cc6f45b53b770d53b2dd7db3cdb2cb531fc60ef9a`, start 04:11:54Z) bằng `docker compose build backend web && docker compose up -d --no-deps backend web`; giữ nguyên PostgreSQL 16/Redis 7.2/volume (`openerp-pgdata`, `openerp-storage`), 4/4 container healthy; host dist rebuild `node scripts/build-web-sme.mjs` exit 0 (`HOST_WEB_BUILD_EXIT=0`, 1327.6s, 11 module bundles). DB/Redis test riêng: `openerp_test_s14_qa6_crm` + Redis `/10`, `openerp_test_s14_qa6_wf` + Redis `/9`, `_qa6_append/_qa6_backfill/_qa6_rls`; đối chiếu Redis DB index `/9`,`/10`,`/12` trống trước khi chạy, `/13`,`/14`,`/15` có sẵn key (không dùng) — không đụng DB/Redis QA khác. Log `.tmp/qa-s14-r6/logs/00-*.txt`, `01-docker-build.log` (`BUILD_SUCCESS`), `02-compose-up.log`, `01-workflow-crm-install.log` (`BUILD SUCCESS`), `02-crm-targeted.log`, `03-workflow-contracts.log`, `04-crm-full-suite.log`, `host-web-build.log`.
>
> | Bước | Lệnh (rút gọn) | DB PostgreSQL / Redis | Kết quả | Ghi chú |
> | :--- | :--- | :--- | :--- | :--- |
> | 00 | `docker compose build backend web && docker compose up -d --no-deps backend web` | giữ DB `openerp` + volume | BUILD SUCCESS; 4/4 healthy; container start 04:11:31Z/04:11:54Z | image backend `32e393e3c814`, web `e478fb3fdb43`; Flyway 12.14/12.15 không đổi |
> | 01 | `mvn -B -f plugins/pom.xml -pl workflow,crm -am -DskipTests install` | — | BUILD SUCCESS | cài reactor từ HEAD `aaeca824` |
> | 02 | `mvn -B -f plugins/pom.xml -pl crm -Dtest='CrmWorkflowActorScopeIntegrationTest,CrmQaRetestRound3IntegrationTest,CrmWorkflowRoleUsersIntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_qa6_crm -Dcrm.test.redis.index=10 test` | `openerp_test_s14_qa6_crm` + Redis `/10` | **13/13 Pass** — `CrmQaRetestRound3IntegrationTest` 6/6, `CrmWorkflowActorScopeIntegrationTest` 4/4, `CrmWorkflowRoleUsersIntegrationTest` 3/3; 0 Fail/Error/Skipped; BUILD SUCCESS | log `02-crm-targeted.log`; `-Duser.timezone=UTC` |
> | 03 | `mvn -B -f plugins/pom.xml -pl workflow -Dtest='WorkflowCrmContractsIntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC -Dworkflow.test.db=openerp_test_s14_qa6_wf -Dworkflow.test.redis.index=9 test` | `openerp_test_s14_qa6_wf` + Redis `/9` | **8/8 Pass** — 0 Fail/Error/Skipped; BUILD SUCCESS | log `03-workflow-contracts.log` |
> | 04 | `mvn -B -f plugins/pom.xml -pl crm -Dtest='Crm*IntegrationTest' -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_qa6_crm -Dcrm.test.redis.index=10 -Dcrm.db.append=openerp_test_s14_qa6_append -Dcrm.db.backfill=openerp_test_s14_qa6_backfill -Dcrm.db.rls=openerp_test_s14_qa6_rls test` | `openerp_test_s14_qa6_crm` + `_qa6_append/_backfill/_rls` + Redis `/10` | **14/25 class, 53 test Pass — 0 Fail/Error/Skipped** (dừng chủ động khi đang chạy `CrmRmaApiIntegrationTest`; EXIT=1 do kill, không phải test fail); **11 class còn lại Not Run** | log `04-crm-full-suite.log`; chạy bổ sung ngoài gói bắt buộc |
>
> - Tổng bắt buộc r6: **21/21 Pass** (CRM targeted 13 + workflow 8); 0 Fail/Error/Skipped; không H2/mock DB.
>
> **Lượt retest vòng 6 (`1.7`):** **22 ảnh mới 100%** trong `docs/sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-28-r6/` (chụp từ baseline `aaeca824`, backend image `32e393e3c814`, web image `e478fb3fdb43`, token `c7c511cb9cb9192e`, ngày 2026-12-28 11:33–11:48 +07, viewport full-page=false; **22/22 md5 duy nhất; cross-dir md5 overlap 0** so với 5168 ảnh PNG docs khác — `results-evidence-md5.json`). Kèm **7 JSON kết quả** trong cùng thư mục: `results-api.json`, `results-browser.json`, `results-fixtures.json`, `results-cache.json`, `results-static-check.json`, `results-probe-ar-drift.json`, `results-evidence-md5.json` (đã quét 0 token/mật khẩu/JWT/Bearer; log thô `.tmp/qa-s14-r6/logs/`). Tổng dung lượng thư mục 2.7 MB.

| Hình | File | Flow / mục | Viewport | md5 |
| :--- | :--- | :--- | :--- | :--- |
| 168 | `evidence/qa-2026-12-28-r6/r6-01-admin-workflow-inbox-all-desktop.png` | R-10 | 1440×1000 | `5a380ae987ce993f685dc6486cde4955` |
| 169 | `evidence/qa-2026-12-28-r6/r6-02-admin-workflow-inbox-all-mobile.png` | R-10 | 390×844 | `f39838aed0ff2de4943817efc6f6f4bc` |
| 170 | `evidence/qa-2026-12-28-r6/r6-03-crmadmin-workflow-inbox-mobile.png` | R-10 | 390×844 | `b473e8d6e7f3db14a7a97bcb37c1b3db` |
| 171 | `evidence/qa-2026-12-28-r6/r6-04-crmadmin-workflow-inbox-desktop.png` | R-10 | 1440×1000 | `6d35410af2e67ddb47e107f3866635a5` |
| 172 | `evidence/qa-2026-12-28-r6/r6-05-crmadmin-workflow-task-drawer-desktop.png` | R-10/R-11 | 1440×1000 | `303bc177a5ab131bc1c59a3259bb46e3` |
| 173 | `evidence/qa-2026-12-28-r6/r6-06-crmadmin-workflow-inbox-after-approve-desktop.png` | R-10/R-11 | 1440×1000 | `b2b0f30df8ecec2f158ac954dfb4bd1f` |
| 174 | `evidence/qa-2026-12-28-r6/r6-07-cfo-workflow-inbox-desktop.png` | R-10 | 1440×1000 | `13b3dcc8f3c1b96d8ce51b44926648ac` |
| 175 | `evidence/qa-2026-12-28-r6/r6-08-cfo-workflow-task-drawer-desktop.png` | R-10/R-11 | 1440×1000 | `a7c381f324ffa1729b4446684f3584c8` |
| 176 | `evidence/qa-2026-12-28-r6/r6-09-cfo-workflow-inbox-after-approve-desktop.png` | R-10/R-11 | 1440×1000 | `18b3f96a40a63df24dba1eaebd956525` |
| 177 | `evidence/qa-2026-12-28-r6/r6-10-cfo-workflow-inbox-mobile.png` | R-10 | 390×844 | `464d14375bfb8c316b2e6876ae893512` |
| 178 | `evidence/qa-2026-12-28-r6/r6-11-cfo-workflow-task-drawer-mobile.png` | R-10/R-11 | 390×844 | `b8f87079c087c4c8a6d5781fd0d6e965` |
| 179 | `evidence/qa-2026-12-28-r6/r6-12-cfo-workflow-inbox-after-approve-mobile.png` | R-10/R-11 | 390×844 | `40b7d743b5717da328be460564e0a1b4` |
| 180 | `evidence/qa-2026-12-28-r6/r6-13-cfo-order-approval-pending-desktop.png` | R-11 | 1440×1000 | `35275850588e1aeb4cfaccb71724f6f4` |
| 181 | `evidence/qa-2026-12-28-r6/r6-14-cfo-order-approved-desktop.png` | R-11 | 1440×1000 | `d4a49b03288fca390ea35c8d720dd01a` |
| 182 | `evidence/qa-2026-12-28-r6/r6-15-cfo-order-rejected-desktop.png` | R-11 | 1440×1000 | `817310ab8599adab3385f5f0deba50fc` |
| 183 | `evidence/qa-2026-12-28-r6/r6-16-regression-admin-orders-desktop.png` | R-12 | 1440×1000 | `f5881e23475392c4b68bd231d4919df4` |
| 184 | `evidence/qa-2026-12-28-r6/r6-17-i18n-vi-scope-forbidden-mock.png` | R-10/R-12 | 1440×1000 | `0a6d8ca0e2e3b66754b01705ba646cce` |
| 185 | `evidence/qa-2026-12-28-r6/r6-18-i18n-en-actor-mismatch-mock.png` | R-11/R-12 | 1440×1000 | `39f8f15c26ed6391c84d52171cef6c34` |
| 186 | `evidence/qa-2026-12-28-r6/r6-19-i18n-scope-forbidden-fallback-mock.png` | R-10/R-12 | 1440×1000 | `47a895b052786fdaaf754a6baa4ea134` |
| 187 | `evidence/qa-2026-12-28-r6/r6-20-cache-fresh-customers.png` | R-12 | 1440×1000 | `b844806747c8ea62f19d692195f5206c` |
| 188 | `evidence/qa-2026-12-28-r6/r6-21-cache-warm-workflow.png` | R-12 | 1440×1000 | `270189ed303a0a19c80fe2fae09c4a93` |
| 189 | `evidence/qa-2026-12-28-r6/r6-22-cache-persistent-workflow-all.png` | R-12 | 1440×1000 | `57bcb3352e2a82aec664213129ef2ebb` |

**Lượt retest vòng 5 (`1.5`):** backend artifact/Java **không đổi** so với r4 (`git diff a275a6cd..71fb4c78` chỉ gồm frontend workflow/shared/i18n + docs; image backend `552c856d2e11` giữ nguyên, container start 2026-12-23T05:23:47Z) → **không chạy lại CRM full suite ở r5** (lịch sử r4 **89/89 Pass** trên `openerp_test_s14_qa5_crm` + Redis `/9`, 24 class); r5 chạy API **123/123 Pass** trên stack thật PostgreSQL 16 + Redis 7.2 (DB `openerp`, tenant QA) — không tạo DB test mới, không đụng DB protected/khác; đối chiếu DB list `.tmp/qa-s14-r5/logs/db-list.txt` không thêm DB nào (`_qa5_crm` từ r4 còn nguyên). Flyway `12.15.0`/`12.14.0` success=`t` (`logs/flyway-check.txt`); tenant `qa-s14-crm` 11/11 module ACTIVE, `qa-s14-fb` 11/11 (`logs/tenant-modules.txt`). Không dùng H2/mock DB.
>
> **Lịch sử r4 (giữ nguyên):**

Môi trường: PostgreSQL 16 `openerp-postgres-primary` + Redis 7.2 `openerp-redis`; DB/Redis QA5 riêng của lượt retest vòng 4 (`openerp_test_s14_qa5_crm` + Redis `/9`; các property `crm.db.append/backfill/rls` trỏ `_qa5_*` cho test `db.*`, sau chạy chỉ còn `_qa5_crm`). Không đụng DB test của task khác: đối chiếu `PG_VERSION` tại `.tmp/qa-s14-r4/logs/pgversion-check.txt` — trong cửa sổ chạy 05:16–06:04 UTC chỉ `openerp_test_s14_qa5_crm` (05:58:43 UTC); các DB protected (`_s13_r4`, `_804`, `_807_*`, `_808`, `_809`, `_812_*`, `_814_*`, `_815_*`, `_816_*`, `_817_*`, `_818_*`, `_qa_*`, `_qa2_*`, `_qa3_*`, `_qa4_*`) có `PG_VERSION` ≤ 2026-12-23 05:04:37 UTC (trước khi suite bắt đầu 05:16 UTC). Log: `.tmp/qa-s14-r4/logs/01-plugins-install.log`, `02-crm-suite.log`, `00-summary.txt`, `pgversion-check.txt`, `backend-r4-driver.log`.

| Bước | Lệnh (rút gọn) | DB PostgreSQL / Redis | Kết quả | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| 01 | `mvn -B -f plugins/pom.xml -DskipTests install` | — | BUILD SUCCESS | Cài reactor module từ baseline `a275a6cd` (12:16:08–12:24:07 +07) |
| 02 | `mvn -B -f plugins/pom.xml -pl crm -Dtest='Crm*IntegrationTest' -Dsurefire.failIfNoSpecifiedTests=false -Duser.timezone=UTC -Dcrm.test.db=openerp_test_s14_qa5_crm -Dcrm.test.redis.index=9 -Dcrm.db.append=openerp_test_s14_qa5_append -Dcrm.db.backfill=openerp_test_s14_qa5_backfill -Dcrm.db.rls=openerp_test_s14_qa5_rls test` | `openerp_test_s14_qa5_crm` (+ `_qa5_append`/`_qa5_backfill`/`_qa5_rls` tự tạo-drop) + Redis `/9` | **89/89 Pass** — 24 class, 0 Fail/Error/Skipped (39:51) | Breakdown bên dưới; gồm `CrmQaRetestRound3IntegrationTest` **6/6**, `CrmWorkflowRoleUsersIntegrationTest` **3/3**, `CrmRolePermissionIntegrationTest` **5/5**, `CrmAuditApiIntegrationTest` **5/5**, `CrmContractArApiIntegrationTest` **2/2**, `CrmRmaApiIntegrationTest` **2/2**, `CrmSalesOrderApiIntegrationTest` **3/3**; `-Duser.timezone=UTC`, không flake; `BUILD SUCCESS` |
| 03–11 | Không chạy lại ở r4: inventory 5, doctpl 9, form 5, workflow 8, notification 5, boundary+registry 12, foundation 4, UnifiedSchemaRls 11, Core event 6 | Lịch sử r3 (`openerp_test_s14_qa4_*` + Redis `/3`, `/8`, `_807_*`) | **65/65 Pass** (r3) | PR #187 chỉ sửa CRM/DTO/UI; CRM suite r4 phủ hồi quy CRM; không chạy lại 9 bước này để tránh recreate DB protected |
| — | **Tổng r4 (CRM)** | — | **89/89 Pass — 0 Fail / 0 Error / 0 Skipped** | 2/2 bước `EXIT=0` (`logs/00-summary.txt`, 12:16:08–13:04:02 +07); lịch sử r3 tổng 148/148 |

- **CRM 24 class / 89 test** (`logs/02-crm-suite.log`): `CrmAccountApiIntegrationTest` 7, `CrmApiContractIntegrationTest` 6, `CrmAuditApiIntegrationTest` 5, `CrmContractArApiIntegrationTest` 2, `CrmCreditConcurrencyIntegrationTest` 1, `CrmDocumentApiIntegrationTest` 4, `CrmFormIntegrationTest` 2, `CrmLeadApiIntegrationTest` 8, `CrmOpportunityApiIntegrationTest` 2, `CrmOutboxIdempotencyIntegrationTest` 4, `CrmOwnDataScopeIntegrationTest` 2, `CrmQaRetestRound3IntegrationTest` **6**, `CrmQuotationApiIntegrationTest` 3, `CrmReportApiIntegrationTest` 1, `CrmRmaApiIntegrationTest` 2, `CrmRolePermissionIntegrationTest` 5, `CrmSalesOrderApiIntegrationTest` 3, `CrmSettingsApiIntegrationTest` 5, `CrmSodGuardIntegrationTest` 5, `CrmTicketApiIntegrationTest` 2, `CrmWorkflowRoleUsersIntegrationTest` 3, `db.CrmAppendOnlyIntegrationTest` 3, `db.CrmMigrationBackfillIntegrationTest` 2, `db.CrmRlsIntegrationTest` 6. So với r3 (23 class/83 test): +1 class/+6 test `CrmQaRetestRound3IntegrationTest`.
- Script điều phối: `.tmp/qa-s14-r4/backend-r4.sh`; log `.tmp/qa-s14-r4/logs/01-plugins-install.log`, `02-crm-suite.log`, `00-summary.txt`, `backend-r4-driver.log`; quét `BUILD FAILURE|Failures: [1-9]|Errors: [1-9]` trên log suite = không có; `02-crm-suite EXIT=0`, `BACKEND_R4_EXIT=0`.
- **Lưu ý `CrmWorkflowRoleUsersIntegrationTest` 3/3 Pass:** test này duyệt bằng `workflowPort.act(...)` + handler; đường HTTP/UI thật được kiểm riêng ở §6.2/§4.16 (`CrmQaRetestRound3IntegrationTest` 6/6 + `api-r4.mjs` + `browser-r4.mjs`).
- **Protected DB check:** script snapshot `00-protected-dbs-before/after.txt` ban đầu ghi rỗng do lỗi câu query heredoc (không dùng làm bằng chứng); QA thay bằng truy vấn `PG_VERSION` trực tiếp lúc 13:05 +07 (`pgversion-check.txt`) — không có DB protected nào có `PG_VERSION` trong cửa sổ 05:16–06:04 UTC; chỉ DB QA5 của lượt này bị tạo/ghi. Không dùng H2/mock DB.
- **Timezone:** CRM suite chạy `-Duser.timezone=UTC` để tránh flake `CrmAuditApiIntegrationTest` dùng `LocalDate.now()` local vs ngày UTC.

### 6.2. API checks (stack đã deploy, tenant `qa-s14-crm` + `qa-s14-fb`)

**Lượt retest vòng 11 (`1.12`, baseline `0f9a9ed0`):** `node .tmp/qa-s14-r11/api-r11.mjs` → evidence `results-api.json`: **47/47 Pass, 0 Fail** (login admin 1 + `bug815` 35 + `bug832` 11; log `.tmp/qa-s14-r11/logs/api-r11.log`); fixture additive mới hoàn toàn (không dùng lại fixture r10); API r11 là **targeted** theo work order, không chạy lại bộ 170/124 regression/permission r9 (lịch sử §6.2 dưới giữ nguyên); không ghi credential/JWT vào evidence.

- **`BUG-815` — bin-aware availability/reservation (35/35):** 3 bộ kho/SKU mới `WH-00-BIN11-r11my7e357u` / `WH-00-TREE11-r11my7e357u` / `WH-00-NONE11-r11my7e357u` (`BIN11-*` A/B; SKU `SKU-QA11-*`); `SIMPLE`: availability `on_hand=5 reserved=0 available=5`; confirm qty 4 → **200** `CRM_SALES_ORDER_CONFIRMED` `CONFIRMED/STOCK_RESERVED` 1 reservation line; `bin_allocations` 2 phần tử total 4 (`A:3`, `B:1`); balances `A 3/3/0`, `B 2/1/1`; cancel → **200** `CRM_SALES_ORDER_CANCELLED` `CANCELLED/RELEASED released=4`, buckets `A 3/0/3`, `B 2/0/2`, availability 5; qty 6 → **422** `CRM_ORDER_INSUFFICIENT_STOCK` `params.available=5 requested=6`, đơn `DRAFT`, không reservation. `FULL_TREE` cùng kết quả (3+1 allocation, `3/3/0`+`2/1/1`, release 4, 422 `available=5 requested=6`). `NONE` regression: confirm 200 `bin_allocations=null`, balances `NULL 5/4/1`, cancel 200 release 4 → `NULL 5/0/5`, qty 6 422 — §4.23 R-29.
- **`BUG-832` — parallel aging race (11/11):** fixture mới A/B quá hạn `ACC-QA11-OD-A/B-r11my7e357u` (`SO-00103`/`SO-00104` DELIVERED + ledger), trước chạy processed=0/outbox=0; **5 vòng song song** (2+2+2+2+4 = **12 request**) tất cả **200** `CRM_RECEIVABLE_AGING_SUMMARY_SUCCESS`/`CRM_RECEIVABLE_AGING_CUSTOMERS_SUCCESS` (latency 97–823ms, trung bình **305ms**); `processed=2` (1/account), outbox=2 (1/account), `dupProcessed=0`, `dupOutbox=0`; sequential reload 4×200 summary/customers ổn định; backend log window 57 dòng `duplicateKey=0 errors=0` — §4.23 R-30.
- **`BUG-836` — docs-only cross-check (6/6 + code diff 0):** `bug836-crosscheck-r11.mjs` → `results-bug836-crosscheck.json` — `CONF-S14-001` 3.1 `AC-21` ↔ `DES-API-S14-001` 1.4 §5.3/§5.19.3 ↔ `TRACE-S14-001` 1.3 §7.5 ↔ code `CrmAccountService.java:703-727` (`sourceOpen.signum() > 0 && approvedLink == null`); `git diff a74c95c6..0f9a9ed0 -- CrmAccountService.java` = 0 byte; version history giữ nguyên (CONF 3.1, DES-API 1.4, TRACE 1.3, DES-ARCH 1.3, DES-DB 1.3, ADR-S14-002 1.4, DEP-CRM-001 1.7); `allChecksPass=true` — §4.23 R-31.
- **Browser API:** fresh/warm Receivables parallel aging 200/200 (rows 51, h1=1, overflow 0, 0 app console) — `results-cache.json` §6.3.

**Lượt retest vòng 10 (`1.11`, baseline `c6d55568`):** `node .tmp/qa-s14-r10/api-r10.mjs` → evidence `results-api.json`: **47/47 Pass, 0 Fail** (login admin 1 + `bug815` 35 + `bug832` 11; log `.tmp/qa-s14-r10/logs/api-r10.log`, chạy 20:12–20:13 +07). Lần chạy đầu QA kỳ vọng tạo account trả 201 nhưng API trả 200 thành công; QA sửa assertion chấp nhận 200/201 rồi chạy lại 47/47 (artifact run1 không dùng làm evidence). API r10 là **targeted** theo work order carry-over, không chạy lại bộ 170/124 regression/permission r9 (lịch sử §6.2 dưới); không ghi credential/JWT vào evidence.

- **`BUG-815` — bin-aware availability/reservation (35/35):** 3 bộ kho test mới `SIMPLE`/`FULL_TREE`/`NONE` (mỗi kho 2 bin nhập 3+2; account/order riêng). `SIMPLE` + `FULL_TREE`: availability `on_hand=5 reserved=0 available=5`; confirm SO qty 4 → **200** `CRM_SALES_ORDER_CONFIRMED` `CONFIRMED/STOCK_RESERVED`, 1 reservation line; `bin_allocations` array count 2 total 4 (`A:3`, `B:1`); balances `A 3/3/0`, `B 2/1/1`; cancel → **200** `CRM_SALES_ORDER_CANCELLED` `CANCELLED/RELEASED released=4`, bucket restored `reserved=0 available=3/2`; availability 5; confirm qty 6 → **422** `CRM_ORDER_INSUFFICIENT_STOCK` `params.available=5 requested=6`, order `DRAFT`, không reservation. `NONE` regression: confirm qty 4 200 `CONFIRMED/STOCK_RESERVED`, `bin_allocations=null`, balances `NULL 5/4/1`, cancel 200 release 4 → `NULL 5/0/5`, qty 6 → 422 `available=5 requested=6` — chi tiết §4.22 R-22.
- **`BUG-832` — parallel aging race (11/11):** fixture A/B mới quá hạn (`ACC-QA10-OD-A/B-r10my7as3ma`, `SO-00093`/`SO-00094`), `processed=0 outbox=0` trước chạy; **5 vòng song song** (vòng 1–4 mỗi vòng 1 cặp; vòng 5 burst 2 cặp) = **12 request**, mọi request **200** (`CRM_RECEIVABLE_AGING_SUMMARY_SUCCESS` / `CRM_RECEIVABLE_AGING_CUSTOMERS_SUCCESS`), latency 178–816ms (trung bình ~489ms); events `processed=2` (1/account), outbox=2 (1/account), `dupProcessed=0`, `dupOutbox=0`; sequential reload 4/4 200, summary/customers stable; backend log window 65 dòng `duplicateKey=0 errors=0` + log độc lập từ 13:10:00Z 392 dòng 0 duplicate/ERROR/500 — chi tiết §4.22 R-23.
- **`BUG-836` — docs-only cross-check (6/6 + code diff 0):** `bug836-crosscheck-r10.mjs` → `results-bug836-crosscheck.json` — `CONF-S14-001` 3.1 `AC-21` ↔ `DES-API-S14-001` 1.4 §5.3/§5.19.3 ↔ `TRACE-S14-001` 1.3 §7.5 ↔ code `CrmAccountService.java:703-727`; `sourceOpen.signum() > 0 && approvedLink == null`; `git diff a74c95c6..c6d55568 -- CrmAccountService.java` = 0 byte; các version DES-ARCH 1.3, DES-DB 1.3, ADR-S14-002 1.4, DEP-CRM-001 1.7 giữ lịch sử; `allChecksPass=true` — chi tiết §4.22 R-25.
- **Regression/browser API:** fresh/warm `/settings/apps/crm/receivables` gọi song song `aging/summary` + `aging/customers` đều 200 (rows 43, 0 app console) — `results-cache.json` §6.3; `BUG-815` API dùng kho bin mới không đụng dữ liệu cũ.

**Lượt retest vòng 9 (`1.10`, baseline `dbc7256b`):** `node .tmp/qa-s14-r9/api-r9.mjs` → `results-api.json` + `results-ir09.json` (evidence r9): **170/170 Pass, 0 Fail** (124 check regression giống bộ r8 + 46 check IR-09; 0 lỗi script); `fixtures-r9.mjs` **8/8 Pass** (evidence r9 `results-fixtures.json`); log `.tmp/qa-s14-r9/logs/api-r9.log`, `fixtures-r9.log`. Run1 API **166/170** — 4 Fail `ir09.{contract,quotation,rma,receipt}.happy-path` do script QA dùng trùng `idempotency_key` cho 2 entity (lần gọi thứ 2 replay idempotent trả 200 không mutate — hành vi đúng của service, đã kiểm `idempotency_key` replay giữ nguyên); QA sửa key theo entity id (`r9-ir09-ok-${kind}-${fx.id}`), chạy lại run2 **170/170**; artifact run1 giữ `.tmp/qa-s14-r9/logs/api-r9-run1.log` + `results-api-run1.json`/`results-ir09-run1.json` (không dùng làm evidence).

- **Login 11 user:** 11/11 HTTP 200; permission đếm từ JWT `permissions` claim (đối chiếu SQL): admin 183/63, admin2 183/63, telesales 10/10, salesrep 35/35, salesmgr 43/42, branchmgr 49/48, **ar 27/26**, cfo 34/33, cs 19/19, auditor 25/25, crmadmin 64/63; `workflow:task:action` true cho admin/admin2 + 5 role nghiệp vụ, false cho telesales/salesrep/cs/auditor; `workflow:instance:read` false cho 9 role trừ admin/admin2; `perm.roles.no-crm-permission-widening` Pass.
- **IR-09 / `BUG-841` (mới r9 — 46/46):** 9 fixture IR-09 (+ `returnable-lines`) tạo mới; **15 negative** gửi `task_id` của workflow khác (8 same-role + 7 cross-role: `BRANCH_MANAGER` dùng task RMA cho contract, `CFO` dùng task contract cho RMA/quotation/payment-reversal, `SALES_MANAGER`/`BRANCH_MANAGER` chéo quotation) → **400 `CRM_VALIDATION_FAILED`** `errors[0].field="task_id"` `code="VALIDATION_INVALID"`, snapshot before==after (`unchanged=true`): task target/other, entity status/linkOpen/links/approval_history/field_diffs, instance events, processed_events, outbox_events; **8 thiếu `task_id`** (omitted + null × 4 endpoint) → 400 `VALIDATION_REQUIRED`; **4 task `COMPLETED`** dùng lại → 400 `VALIDATION_INVALID`; **8 happy path** task đúng → 200 (`C1`/`C2` `ACTIVE`, `Q1`/`Q2` `APPROVED`, `R1`/`R2` `APPROVED_WAIT_INVENTORY`, `P1`/`P2` `REVERSED`; link `APPROVED`, task `COMPLETED`); **1 không open link** (`CL` link `CANCELLED` SQL) → 409 `CRM_WORKFLOW_LINK_NOT_FOUND` `params.contract_id`, unchanged, link khôi phục `OPEN`.
- **`BUG-838`/IAM live (regression):** AR JWT+SQL 27 (26 `crm:*` + `workflow:task:action`); global role `08f893a2-40cd-44e7-af13-8f4f1349c0e0` trước/sau 27 `identical=true`; `qa-admin@example.com` (`qa-s22-demo`) + `qa-s14-crm` admin PUT global role payload 30 → **409 `IAM_SYSTEM_ROLE_IMMUTABLE`**; AR effective 27; `inbox?scope=ALL` 403 `WORKFLOW_SCOPE_FORBIDDEN`; instances/definitions 403; audit `IAM_ROLE_PERMISSION_UPDATE` SUCCESS 1→1 `newRows=[]`; tenant-owned role create 201/PUT 200/read 200/delete 200; read global role perms 200 27.
- **IR-08 / inbox scope (`BUG-834` regression):** 5 role (`cfo`, `crmadmin`, `salesmgr`, `branchmgr`, `ar`) `scope=ALL` → 403 `WORKFLOW_SCOPE_FORBIDDEN` params scope/required_permission + `errors[0].field=scope`; lowercase `all` → 403; invalid `NOT_A_SCOPE` → 400 `WORKFLOW_SCOPE_INVALID`; MINE/CANDIDATE/default/blank khớp SQL không rò; admin/admin2 ALL 200 **44=SQL 44 pending**; `salesrep` 403; no-auth 401.
- **IR-07 / actor binding (`BUG-833` regression):** spoof `actor_user_id` 8/8 → 403 `WORKFLOW_ACTOR_MISMATCH` `errors[0].field=actor_user_id`; non-assignee 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; task snapshot trước/sau y hệt; validation 400; reassign/claim 200; cross-tenant 404; no-auth 401.
- **Fixture API r9 (additive, tenant `qa-s14-crm`):** T1 account `128f81f1-…` task `9bc9b1b0-…` credit-limit duyệt 200 `credit_limit=4000000` link `APPROVED`; T2 `2419a039-…`/task `7d0558c2-…` duyệt 200 `4500000`; T3 source `126298a7-…` target `8cc04094-…` task `fadcf68d-…` merge CRM_ADMIN 200 source `INACTIVE` link `APPROVED`; T4 `96c449f0-…`/task `e4bccf11-…` reassign → admin2, claim 200, duyệt 200 `3500000`; `credit_override_enabled` restore `false`.
- **Regression:** CRM `sales-orders`/`accounts`/`leads` 200 20 item; admin `workflow/instances` 200 100 + detail 200; CFO/CRM_ADMIN × 5 endpoint admin → 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; admin × 5 → 200; settings restore 200.

**Lượt retest vòng 8 (`1.9`, baseline `a4a98b5f`):** `node .tmp/qa-s14-r8/api-r8.mjs` → `results-api.json` (evidence r8): **124/124 Pass, 0 Fail** (0 lỗi script). `fixtures-r8.mjs` **8/8 Pass** (evidence r8 `results-fixtures.json`); `topup-r8.mjs` **2/2 Pass** (log `topup-r8.log`, `results-topup.json`); log `.tmp/qa-s14-r8/logs/api-r8.log`, `fixtures-r8.log`. Run1 API **116/118** (2 Fail `fixture.T3.merge-pending-crmadmin` + skip `ir07.assignee.crmadmin-approve-merge-200`) do SKU-S14-002 available=0 (`422 CRM_ORDER_INSUFFICIENT_STOCK`, probe xác nhận); QA bổ sung 2 receipt `PURCHASE_IN` +20/kho `WH-QA-HN`/`WH-QA-HCM` rồi chạy lại run2 sạch; artifact run1 giữ `.tmp/qa-s14-r8/logs/api-r8-run1.log` + `results-api-run1.json` (không dùng làm evidence).

- **Login 11 user:** 11/11 HTTP 200; permission đếm từ JWT `permissions` claim (đối chiếu SQL): admin 183/63, admin2 183/63, telesales 10/10, salesrep 35/35, salesmgr 43/42, branchmgr 49/48, **ar 27/26**, cfo 34/33, cs 19/19, auditor 25/25, crmadmin 64/63; `workflow:task:action` true cho admin/admin2 + 5 role nghiệp vụ, false cho telesales/salesrep/cs/auditor; `workflow:instance:read` false cho 9 role trừ admin/admin2; `perm.roles.no-crm-permission-widening` Pass.
- **`BUG-838`/IAM live:** AR JWT+SQL 27 (26 `crm:*` + `workflow:task:action`); global role `08f893a2-40cd-44e7-af13-8f4f1349c0e0` trước/sau 27; `qa-admin@example.com` (`qa-s22-demo`) + `qa-s14-crm` admin PUT global role payload 30 → **409 `IAM_SYSTEM_ROLE_IMMUTABLE`** message `"System roles cannot be modified or deleted"`; global role after 27 `identical=true`; AR effective 27 same; `inbox?scope=ALL` 403 `WORKFLOW_SCOPE_FORBIDDEN` params `{"scope":"ALL","required_permission":"workflow:instance:read"}`; instances/definitions 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; audit `IAM_ROLE_PERMISSION_UPDATE` SUCCESS 1→1 `newRows=[]`; tenant-owned role `QA8_TENANT_ROLE_*` create 201 `IAM_ROLE_CREATED` (`7885a00a-30d0-4c1f-815f-95aa0c2dbefd`), PUT 200 granted=2, read 200 items=2, delete 200 `IAM_ROLE_DELETED`; read global role perms 200 27.
- **IR-08 / inbox scope (`BUG-834` regression):** 5 role (`cfo`, `crmadmin`, `salesmgr`, `branchmgr`, `ar`) `scope=ALL` → 403 `WORKFLOW_SCOPE_FORBIDDEN` params scope/required_permission + `errors[0].field=scope`; lowercase `all` → 403; invalid `NOT_A_SCOPE` → 400 `WORKFLOW_SCOPE_INVALID`; MINE/CANDIDATE/default/blank khớp SQL không rò; admin/admin2 ALL 200 39=SQL 39 pending, thấy task CFO+CRM_ADMIN; `salesrep` 403; no-auth 401.
- **IR-07 / actor binding (`BUG-833` regression):** spoof `actor_user_id` 8/8 → 403 `WORKFLOW_ACTOR_MISMATCH` `errors[0].field=actor_user_id`; non-assignee 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; task snapshot trước/sau y hệt (`taskCount=161`); validation 400; reassign/claim 200; cross-tenant 404; no-auth 401.
- **Fixture API r8 (additive, tenant `qa-s14-crm`):** T1 account `5810cde6-…` task `5fe347f4-…` credit-limit duyệt 200 `credit_limit=4000000` link `APPROVED`; T2 `f1732b1a-…`/task `b05f3516-…` duyệt 200 `4500000`; T3 source `dd2790d7-…` target `167dc69b-…` task `82154371-…` merge CRM_ADMIN 200 source `INACTIVE` link `APPROVED`; T4 `55c74e82-…`/task `37c3051c-…` reassign → admin2, claim 200, duyệt 200 `3500000`; `credit_override_enabled` restore `false`.
- **Regression:** CRM `sales-orders`/`accounts`/`leads` 200 20 item; admin `workflow/instances` 200 100 + detail 200; CFO/CRM_ADMIN × 5 endpoint admin → 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; admin × 5 → 200; settings restore 200.

**Lịch sử r7 (giữ nguyên):**

**Lượt retest vòng 7 (`1.8`, baseline `1a831c67`):** `node .tmp/qa-s14-r7/api-r7.mjs` → `results-api.json` (evidence r7): **124/124 Pass, 0 Fail** (0 lỗi script). `fixtures-r7.mjs` **8/8 Pass** (evidence r7 `results-fixtures.json`); log `.tmp/qa-s14-r7/logs/api-r7.log`, `fixtures-r7.log`.

- **Login 11 user:** 11/11 HTTP 200; permission đếm từ JWT `permissions` claim (đối chiếu SQL): admin 183/63, admin2 183/63, telesales 10/10, salesrep 35/35, salesmgr 43/42, branchmgr 49/48, **ar 27/26**, cfo 34/33, cs 19/19, auditor 25/25, crmadmin 64/63; `workflow:task:action` true cho admin/admin2 + 5 role nghiệp vụ, false cho telesales/salesrep/cs/auditor; `workflow:instance:read` false cho 9 role trừ admin/admin2; `perm.roles.no-crm-permission-widening` admin=183/63 cfo=34/33 crmadmin=64/63.
- **Đính chính nguồn permission (`auth/me` 404 observation):** `GET /api/v1/auth/me` không tồn tại trên baseline → **404 `NOT_FOUND`** (probe trực tiếp :8080 và :8088 + các path `/iam/me`… đều 404). Quyền hiệu lực được đo bằng `permissions` claim trong JWT trả về khi login + SQL `role_permissions`; ghi chú lịch sử trong TR/TP ghi nguồn `/auth/me` là **nhãn sai** — số liệu các lượt trước khớp JWT/SQL hiện tại. Ghi `observations.authMeProbe` trong `results-api.json`.
- **`BUG-838`/IAM live:** `auth.ar.jwt-permissions-27` `total=27 crm=26 workflow=["workflow:task:action"]`; `auth.ar.sql-global-role-27` 27; `iam.live.global-role-before-27` id `08f893a2-…` 27; `qa-admin@example.com` (`qa-s22-demo`) PUT global role payload 30 → **409 `IAM_SYSTEM_ROLE_IMMUTABLE`** message `"System roles cannot be modified or deleted"`; `qa-s14-crm` admin PUT → 409; global role after 27 `identical=true`; AR effective 27 same; `inbox?scope=ALL` 403 `WORKFLOW_SCOPE_FORBIDDEN` params `{"scope":"ALL","required_permission":"workflow:instance:read"}`; instances/definitions 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; audit `IAM_ROLE_PERMISSION_UPDATE` total/success 1→1 `newRows=[]`; tenant-owned role create 201 `IAM_ROLE_CREATED` (`ae5343e3-…`), PUT 200 `IAM_ROLE_PERMISSIONS_UPDATED` granted=2, read 200 items=2, delete 200 `IAM_ROLE_DELETED`; read global role perms 200 27.
- **IR-08 / inbox scope (`BUG-834` regression):** 5 role (`cfo`, `crmadmin`, `salesmgr`, `branchmgr`, `ar`) `scope=ALL` → 403 `WORKFLOW_SCOPE_FORBIDDEN` params scope/required_permission + `errors[0].field=scope`; lowercase `all` → 403; invalid `NOT_A_SCOPE` (admin/cfo/crmadmin/salesmgr) → 400 `WORKFLOW_SCOPE_INVALID` `params.scope=NOT_A_SCOPE`; MINE/CANDIDATE/default/blank khớp SQL không rò (cfo 19, crmadmin 8, admin 4; `noLeak=true`; task người khác không có trong MINE); admin/admin2 ALL 200 34=SQL 34 pending, thấy task CFO+CRM_ADMIN; `salesrep` 403; no-auth 401.
- **IR-07 / actor binding (`BUG-833` regression):** spoof `actor_user_id` (CFO→admin/crmadmin, CRM_ADMIN→CFO, admin→CFO, admin2 REASSIGN→CFO) → 403 `WORKFLOW_ACTOR_MISMATCH` `errors[0].field=actor_user_id`; non-assignee 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; task snapshot trước/sau T1 `PENDING|[...]|events=1|taskCount=149` y hệt; `reassign-no-target` 400; candidate-only/assignee-only 403; `reassign` assignee+target hợp lệ 200 `IN_PROGRESS`; `claim` candidate 200; valid approve 200; no-auth 401; cross-tenant task 404.
- **Fixture API r7 (additive, trong tenant `qa-s14-crm`):** T1 account `e572430a-…` task `9fd03dbb-…` credit-limit duyệt 200 `credit_limit=4000000` link `APPROVED` (negative snapshot trước/sau không đổi); T2 account `fd35e669-…` task `e72e5e5a-…` duyệt 200 `4500000`; T3 source `653fdc6e-…` target `351239f1-…` task `37f0aec8-…` merge 200 source `INACTIVE` link `APPROVED`; T4 account `845be282-…` task `f9b60345-…` reassign → admin2 (`IN_PROGRESS|assignees=[admin2]|candidates giữ`), claim admin2 200, duyệt 200 `credit_limit=3500000`; `credit_override_enabled` bật tạm rồi restore `false`.
- **Regression:** CRM `sales-orders`/`accounts`/`leads` 200 20 item; admin `workflow/instances` 200 100 + detail 200 `WORKFLOW_INSTANCE_PROGRESS`; CFO/CRM_ADMIN × 5 endpoint admin (`workflow/instances`, `workflow/definitions`, `form/forms`, `iam/users`, `iam/roles`) → 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; admin × 5 → 200; settings restore 200.

**Lịch sử r6 (giữ nguyên):**

`node .tmp/qa-s14-r6/api-r6.mjs` → `.tmp/qa-s14-r6/results-api.json` (evidence r6 `results-api.json`): **100/102 Pass, 2 Fail** (0 lỗi script; 2 Fail đều thuộc `BUG-838`). Log `.tmp/qa-s14-r6/logs/api-r6.log`; fixture bổ sung `fixtures-r6.mjs` **8/8 Pass** (`results-fixtures.json`).

- **Login 11 user:** 11/11 HTTP 200; permission đếm từ `/auth/me`: admin 183/63, admin2 183/63, telesales 10/10, salesrep 35/35, salesmgr 43/42, branchmgr 49/48, **ar 30/26** (drift — `BUG-838`), cfo 34/33, cs 19/19, auditor 25/25, crmadmin 64/63; `workflow:task:action` true cho admin/admin2 + 5 role nghiệp vụ; `perm.roles.no-crm-permission-widening` Pass (admin 183/63, cfo 34/33, crmadmin 64/63).
- **IR-08 / inbox scope (`BUG-834`):** `CFO`, `CRM_ADMIN`, `SALES_MANAGER`, `BRANCH_MANAGER` gọi `GET /workflow/tasks/inbox?scope=ALL` → **403 `WORKFLOW_SCOPE_FORBIDDEN`** với `params={"scope":"ALL","required_permission":"workflow:instance:read"}`, `errors[0].field="scope"`, `code=WORKFLOW_SCOPE_FORBIDDEN`; lowercase `scope=all` CFO 403; `scope=NOT_A_SCOPE` (admin/cfo/crmadmin/salesmgr) → **400 `WORKFLOW_SCOPE_INVALID`** `params.scope=NOT_A_SCOPE`; `MINE`/`default`/`blank` = SQL (CFO 17, CRM_ADMIN 7, admin 4), không lộ task người khác (`otherTask ... inMine=false`); `CANDIDATE` = 17/7/4 khớp SQL, no leak; `admin`/`admin2` (có `workflow:instance:read`) `scope=ALL` → **200 `WORKFLOW_INBOX_SUCCESS` 31 item = SQL 31**, thấy task CFO+CRM_ADMIN; `salesrep` inbox → 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; không auth → 401 `UNAUTHORIZED`. **Fail:** `perm.roles.workflow-instance-read-matrix` (ar.instanceRead=true) và `ir08.inbox.all-forbidden.ar` → AR `scope=ALL` **200 31 item** — xem `BUG-838`.
- **IR-07 / actor binding (`BUG-833`):** spoof `actor_user_id` — CFO→admin/crmadmin/admin2, CRM_ADMIN→CFO/admin, admin→CFO/crmadmin, admin2 REASSIGN→CFO đều **403 `WORKFLOW_ACTOR_MISMATCH`** (8/8); non-assignee — CRM_ADMIN/admin/admin2/CFO approve/reject/reassign (kể cả actor=self) → **403 `WORKFLOW_TASK_NOT_ASSIGNEE`** (10+); task snapshot trước/sau các lần âm tính: `PENDING|assignees|candidates|action_votes|completed_at|null` y hệt, `events=1`, `taskCount=125` không đổi; validation: action rác → 400 `TASK_ACTION_INVALID`, reject thiếu lý do → 400 `WORKFLOW_REJECT_REASON_REQUIRED`, reassign thiếu target → 400 `REASSIGN_TARGET_REQUIRED`, task không đổi; assignee CFO approve không gửi `actor_user_id` → **200 `WORKFLOW_TASK_ACTION_SUCCESS`**, `credit_limit=4000000`, `pending=null`, link `APPROVED`; legacy gửi actor=self → 200 (`credit_limit=4500000`); CRM_ADMIN approve merge không actor → **200**, source `INACTIVE`/`merged_into=target`/`archived=true`; `REASSIGN` assignee+target hợp lệ → 200 `IN_PROGRESS | assignees=[admin2] | candidates giữ`; candidate-only `REASSIGN` → 403; assignee-only `CLAIM` → 403; candidate CFO `CLAIM` → 200; sau reassign target `admin2` approve → 200 `credit_limit=3500000`; không auth → 401; cross-tenant task → 404 `TASK_NOT_FOUND`.
- **Regression:** CRM `sales-orders` 200 20 item, `accounts` 200 20, `leads` 200 20; admin `workflow/instances` 200 100 + detail 200 `WORKFLOW_INSTANCE_PROGRESS`; CFO/CRM_ADMIN × 5 endpoint admin (`workflow/instances`, `workflow/definitions`, `form/forms`, `iam/users`, `iam/roles`) → 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; admin × 5 → 200; `settings.restored` → 200.
- **Probe drift riêng `probe-ar-drift.mjs`** (`results-probe-ar-drift.json`): live AR 30 perms (26 crm + 4 workflow: `workflow:definition:manage`, `workflow:instance:read`, `workflow:report:read`, `workflow:task:action`); `inbox?scope=ALL` 200 31=SQL 31; `/workflow/instances` 200 100; `/workflow/definitions` 200 9; DB test sạch `openerp_test_s14_qa6_crm` AR 27, workflow chỉ `workflow:task:action`; `role_permissions` 4 workflow granted_at `2026-12-28 03:50:59`; audit `IAM_ROLE_PERMISSION_UPDATE` id `0784c36c-7af6-45c6-bb72-82542ba15f3f` actor `qa-admin@example.com` tenant `28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78` (`qa-s22-demo`). Chi tiết `BUG-838`.

**Lịch sử r5 (giữ nguyên):**

`node .tmp/qa-s14-r5/api-r5.mjs` → `.tmp/qa-s14-r5/results-api.json`: **123/123 Pass, 0 Fail** (login 11, permission/boundary 34, SQL `listUsersByRole` 5, fixture 11, workflow 33, `bug829` 6, fallback 8, regression 7, ui-fixture 8). Log `.tmp/qa-s14-r5/logs/api-r5.log`. Script fixture bổ sung `.tmp/qa-s14-r5/fixtures-r5b.mjs` **8/8 Pass** (`.tmp/qa-s14-r5/results-fixtures-b.json`).

- Login 11 user: 11/11 200; permission/`crm:*`: admin 183/63, admin2 183/63, telesales 10/10, salesrep 35/35, salesmgr 43/42, branchmgr 49/48, ar 27/26, cfo 34/33, cs 19/19, auditor 25/25, crmadmin 64/63; `workflow:task:action` true cho admin/admin2 + 5 role nghiệp vụ, false cho telesales/salesrep/cs/auditor; `crm:audit:read` matrix đúng.
- Boundary BUG-830/831: `CFO`/`CRM_ADMIN` inbox 200 nhưng 5/5 endpoint admin (`/workflow/definitions`, `/workflow/instances`, `/form/forms`, `/iam/users`, `/iam/roles`) 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; admin 5/5 200; 5 role nghiệp vụ chỉ `workflow:task:action` (không `workflow:definition:manage`/`workflow:instance:read`).
- Workflow role holders (`BUG-827`/`BUG-828`/`BUG-829` regression): `sql.listUsersByRole.*` 5/5 khớp SQL; 8/8 assignees đúng role holder; `DISCOUNT_APPROVAL` salesmgr 200 `APPROVED`; `CONTRACT_APPROVAL` cfo 200 `ACTIVE`; `RMA_APPROVAL` branchmgr 200 `APPROVED_WAIT_INVENTORY`; `PAYMENT_REVERSAL` cfo 200 `REVERSED`; `CREDIT_OVERRIDE` cfo 200 `CONFIRMED` (reject `DRAFT`); `CREDIT_LIMIT_CHANGE` cfo 200 `5000000`/`NET45`/pending `null` (reject `0`); `CUSTOMER_MERGE` crmadmin 200 source `INACTIVE`/`merged_into=target`/`archived=true` target `ACTIVE` (reject source `ACTIVE`); `admin`/`admin2` 403 `WORKFLOW_TASK_NOT_ASSIGNEE`; `OWNER_REASSIGN` không trigger HTTP (quan sát).
- `BUG-829` detail/API: contract draft `approval_task_id=null`, pending = task id, CFO approval-action 200 `ACTIVE`, sau duyệt `null`; RMA draft `null`, pending = task id, branchmgr 200 `APPROVED_WAIT_INVENTORY`, sau duyệt `null`.
- Fallback `qa-s14-fb` 8/8: login admin/owner 200 + `workflowTaskAction=true`; bootstrap/account 200; contract submit `PENDING_APPROVAL`; assignees chỉ `fb TENANT_ADMIN` + `fb TENANT_OWNER`; owner duyệt workflow API 200 → contract `ACTIVE`.
- Regression 7/7: `regression.settings.restored` 200; main CRM API leads/accounts/orders 200; `regression.audit-all-old` auditor approvals 200/194; `regression.bug826.branchmgr-hcm-lineage-404`; `auditor-hcm-lineage-200`; `salesrep-audit-403`.
- Fixture UI r5 additive: 3 credit-limit (`UICLA/UICLR/UICLM`), 2 merge (`UIMGA/UIMGR`), order/contract/RMA desktop; `ui-fixture.*` 8/8 Pass; `credit_override_enabled` bật tạm và restore.
- OBS-03: `repro-obs03b.mjs` tạo 2 account/đơn quá hạn `SO-00049`/`SO-00050` (`expected_delivery_date=2026-12-20`) và gọi song song `aging/summary` + `aging/customers`; backend log ghi thêm 2 vi phạm `uq_crm_processed_events`/rollback commit (06:46:56Z, 06:47:01Z); HTTP lần này 200 (lỗi phát sinh lúc commit) — xem §5 `BUG-832`.

### 6.3. Static cache, build-token, served==local

**Lượt retest vòng 11 (`1.12`, baseline `0f9a9ed0`):** host dist rebuild mới `node scripts/build-web-sme.mjs` → `HOST_WEB_BUILD_EXIT=0`, **191.3s**, 11 module bundles merged, inject token **`d4c0b063f94a0b0e`** (`04-host-web-build.log`); web image rebuild `docker compose build web` → `BUILD_EXIT=0`, image `6f131b91b6d6` (BuildKit dùng cache layer cho build stage vì source context giống hệt Dev build pre-commit cùng 2 dòng PageHeader; image dist xác nhận khớp host 435/435); `docker compose up -d --no-deps web` → `UP_EXIT=0` recreate start `2026-12-28T14:41:41Z` healthy; `static-check-r11.mjs` → `results-static-check.json`: **37/37 Pass**; `cache-check-r11.mjs` → `results-cache.json`: **9/9 Pass** (log `static-check-r11.log`, `cache-check-r11.log`). Image dist trích từ `openerp/openerp-web:sme-local` `6f131b91b6d6` (`50x.html` stock nginx ngoài dist — loại trừ minh bạch `ignoredImageFiles`).

| Hạng mục | Kết quả thật |
| :--- | :--- |
| Host == image == served | **435/435 file** khớp md5 (hostOnly 0, imageOnly 0, md5Mismatch 0); served all 435/435 == image; index md5 **`48f7d108ccc702268eda711a7a8605e9`** cả 3 nơi; 11/11 module `main.js` + `styles.css` khớp; i18n crm/workflow + root i18n khớp |
| Build-token | host == image == served **`d4c0b063f94a0b0e`** == sha256(11 module styles); browser meta token == expected, CSS links `/modules/in-app-notification/styles.css?v=d4c0b063f94a0b0e` + `/modules/crm/styles.css?v=d4c0b063f94a0b0e` |
| Tailwind selector parity | root `styles-75Q3FL5R.css` **74,638 bytes**, selectors **834/834/834** — hostOnly **0**, imageOnly **0**, servedVsImage **0**; 11/11 module styles selector diff 0 (crm 901/901/901, inventory 1025/1025/1025, workflow 914/914/914, employee 891/891/891); 6 utility bắt buộc đều có: 4 utility shared cũ + **`min-w-24` / `max-w-full`** (root + cả 11 module) |
| Module hashes | crm `main.js` `89cbd406c85879b2ff5fa45a9e75b307` 263,085B / `styles.css` `eec1f00e631f5c3575046ccd9074f9ac` 82,824B; inventory main `b28dd821fb0b9351c35dd6cd36ff5c0c` 1,236,562B / styles `07ae19670d6c5c9df01e6b021c6cce3c` 96,903B; workflow main `f4be8f41eae6a3111873e7f185ecff31` 387,483B / styles `9be779f758cca10762fc68819f4f2264` 79,967B; employee main `ea0c155cf1732bc753daef32379a5c20` 416,710B / styles `98b43b5c19406a81341c031e57786812` 78,376B |
| Header cache (đúng 1 header `Cache-Control`) | 18 endpoint: `/`, `/index.html`, deep-link `/apps/crm/home`, `/settings/apps/crm/leads?status=NEW&size=20`, `/settings/apps/crm/receivables`, `/settings/apps/inventory/stock`, `/settings/apps/crm`, module crm/inventory `main.js` + `styles.css?v=d4c0b063f94a0b0e` + old-token `?v=0000000000000000`, i18n crm/workflow `{vi,en}`, `/i18n/vi.json`, `/favicon.ico` → `no-cache`; root `/main-YVYVRZY6.js` → `public, max-age=31536000, immutable` |
| Old-cache / revalidate / fallback | stale ETag index → 200 md5 `48f7d108…` `no-cache`; old-token `/modules/crm/styles.css?v=0000000000000000` → 200 md5 `eec1f00e…` 82,824B `no-cache`; current ETag → 304 `no-cache`; `/modules/not-found/main.js` → 404 `text/html` 153B không SPA; deep link `/settings/apps/crm/leads?status=NEW&size=20` → 200 md5 index |
| Browser computed CSS | `text-[11px]` trên button "Tổng quan" = **11px**; CSSOM có đủ 6 utility (4 cũ + `min-w-24` + `max-w-full`); `/settings/roles` desktop computed grid 3 cột `260px 360px 524px`, `maxHeight="520px"`; leads header 1160×45, title 186×20; 0 console/page error |
| Fresh / warm / old-token / persistent | `cache-check-r11` **9/9**: fixture G/H mới (`ACC-QA11-OD-G/H-r11cmy7emkqx`, `SO-00111`/`SO-00112`); before events 0/0; fresh Receivables parallel aging cả 2 **200**, **rows 51**, h1=1, overflow 0, 0 app console, meta token + style `?v=`; warm reload 200/200, rows 51, footer visible, 0 console (ảnh warm chụp sau khi cuộn bảng `scrollTop=160` để khác ảnh fresh — xem §8); old-token fetch 200 len 82,824 `no-cache` có utility; stale ETag index 200 `no-cache` token hiện hành; after events processed 2 (1/account), outbox 2, dup 0; backend log 36 dòng `dupCount=0`; persistent reopen `/settings/apps/crm/orders?size=20` visible, meta token, DCL **110ms**/load 113ms, root resources transfer 0, h1=1, overflow 0, 0 console; ảnh `r11-cache-01..03` |

**Lượt retest vòng 10 (`1.11`, baseline `c6d55568`):** host dist rebuild mới `node scripts/build-web-sme.mjs` → `HOST_WEB_BUILD_EXIT=0`, 531.0s, 11 module bundles merged, inject token `eaaea3ae5f4fdd25` (log `04-host-web-build.log`); `static-check-r10.mjs` → `results-static-check.json`: **36/36 Pass**; `cache-check-r10.mjs` → `results-cache.json`: **9/9 Pass** (log `static-check-r10.log`, `cache-check-r10.log`). Image dist trích từ `openerp/openerp-web:sme-local` `498f3b72076d` (`50x.html` stock nginx ngoài dist — loại trừ minh bạch trong `ignoredImageFiles`). **Không còn host stale r9.**

| Hạng mục | Kết quả thật |
| :--- | :--- |
| Host == image == served | **435/435 file** khớp md5 (hostOnly 0, imageOnly 0, md5Mismatch 0); served all 435/435 == image; index md5 **`800be1464f0eb9f606002d79db9e09b4`** cả 3 nơi; 11/11 module `main.js` + `styles.css` khớp; 4 i18n crm/workflow + root i18n khớp (`results-static-check.json`) |
| Build-token | host == image == served **`eaaea3ae5f4fdd25`** == sha256(11 module styles); browser meta token == expected, CSS link `/modules/crm/styles.css?v=eaaea3ae5f4fdd25` + in-app-notification |
| Tailwind selector parity | root `styles-3RB5BEOW.css` 74,592 bytes, selectors **833/833/833** — hostOnly **0**, imageOnly **0**, servedVsImage **0**; 11/11 module styles selector diff 0 (crm 900/900/900, inventory 1024/1024/1024, workflow 913/913/913); 4 utility bắt buộc đều có (`text-[11px]`, `max-h-[520px]`, `w-[140px]`, `xl:grid-cols-[260px_360px_minmax(0,1fr)]`) |
| Module hashes | crm `main.js` `e1f773f29bfcc9b54ce24a4f0abf9237` 263,085B / `styles.css` `72dc8203cc4dc54322abd2688212e518` 82,778B; inventory main `8d12a56caf27e80701454cd95377961a` 1,236,548B / styles `caba76fd37fe3c9d5bf43aa7990cef10` 96,857B; workflow main `a739a662aa9ef06054124cda68845112` 387,469B / styles `df5cca8ddf1e0124ca9520c841005e4a` 79,921B |
| Header cache (đúng 1 header `Cache-Control`) | 17 endpoint: `/`, `/index.html`, deep-link CRM `/apps/crm/home`, `/settings/apps/crm/leads?status=NEW&size=20`, `/settings/apps/crm/receivables`, `/settings/apps/inventory/stock`, `/settings/apps/crm`, module crm/inventory `main.js` + `styles.css?v=eaaea3ae5f4fdd25` + old-token `?v=0000000000000000`, i18n crm/workflow `{vi,en}`, `/i18n/vi.json`, `/favicon.ico` → `no-cache`; `/main-7YTUWRQ6.js` → `public, max-age=31536000, immutable` |
| Old-cache / revalidate / fallback | stale ETag index → 200 md5 `800be146…` `no-cache`; old-token `/modules/crm/styles.css?v=0000000000000000` → 200 md5 `72dc8203…` `no-cache`; current ETag → 304 `no-cache`; `/modules/not-found/main.js` → 404 `text/html` 153B không SPA; deep link `/settings/apps/crm/leads?status=NEW&size=20` → 200 md5 index |
| Browser computed CSS | `text-[11px]` trên button "Tổng quan" = **11px**; CSSOM có đủ 4 utility; `/settings/roles` desktop computed `gridTemplateColumns="260px 360px 524px"`, `maxHeight="520px"`; 0 console/page error |
| Fresh / warm / old-token / persistent | `cache-check-r10` **9/9**: `bug832` before events 0/0; fresh Receivables parallel aging cả 2 **200**, rows 43, h1=1, overflow 0, 0 app console, meta token + style `?v=`; warm reload 200/200, footer visible, 0 console; old-token fetch 200 len 82,778 `no-cache` có utility; stale ETag index 200 `no-cache` token hiện hành; after events processed 2 (1/account), outbox 2, dup 0; backend log 36 dòng `dupCount=0`; persistent reopen `/settings/apps/crm/contracts` visible, meta token, DCL 174ms, h1=1, overflow 0, 0 console, root resource transfer 0; ảnh `r10-cache-01..03` |

**Lượt retest vòng 9 (`1.10`, baseline `dbc7256b`):** `node .tmp/qa-s14-r9/static-check-r9.mjs` → `results-static-check.json`: **71/71 Pass** trên baseline `dbc7256b` (image backend `7658f25155ab` / web `1980cdac4640`, token served `c7c511cb9cb9192e`); log `.tmp/qa-s14-r9/logs/static-check-r9.log`; đối tượng "local dist" là **image dist** trích từ `openerp/openerp-web:sme-local` (`.tmp/qa-s14-r9/image-dist`); host dist `src/frontend/web/dist/web/browser` **không rebuild r9** (còn từ r6: token `87d8c2df8df42cf7`, host workflow `main.js` `6ae46a3e…` — stale, `hostMatch=false` cho workflow `main.js`; ghi §8).

| Hạng mục | Kết quả thật |
| :--- | :--- |
| Served == Docker image dist | md5 `index.html` `394ed13d97d929b11b5bc646ec35cf36` (served == artifact); 11/11 module `main.js` khớp (workflow `389d1de811e0832b034040d13dd0bef3` 387446B, crm `759465b1e8358d94e46bee895f8376a0` 263085B); 11/11 module `styles.css` khớp (workflow `d4aa74c6ddf93047d1807a110822fcc9` 121959B, crm `9f1e7df1d11a3b664b0d6ecb69e0444c` 126867B); 4 i18n crm/workflow `vi`/`en` khớp; root `main-VPIJLCFV.js` `6c0c8faa5558eabcceb081fd0a87c3d2`, `styles-7HG2JV2N.css` `b1e4387c84195afd69af048da560aa9a` |
| Build-token | Meta `openerp-build-token=c7c511cb9cb9192e` == `styles.css?v=c7c511cb9cb9192e` == sha256(11 module styles) `c7c511cb9cb9192e`; host token `87d8c2df8df42cf7` (host dist stale r6); host crm `main.js` hostMatch=true, host workflow `main.js` `6ae46a3e716306906a219acdb2403131` hostMatch=false (stale — chưa có fix `BUG-839`/`BUG-840`); `hostOnlySelectors=80`, `imageOnlySelectors=0` (`BUG-837` Low Deferred giữ nguyên) |
| Header cache (đúng 1 header `Cache-Control`) | `/`, `/index.html`, `/apps/workflow`, `/modules/crm/main.js`, `/modules/crm/styles.css?v=…` (kể cả token cũ `?v=0000000000000000`), `/modules/workflow/main.js`, `/modules/workflow/styles.css?v=…`, `/modules/*/i18n/{vi,en}.json`, `/i18n/vi.json`: `no-cache`; root hashed `main-VPIJLCFV.js`: `public, max-age=31536000, immutable` |
| 404 module | `/modules/not-found/main.js` → 404 `text/html` 153 byte (không SPA fallback) |
| SPA fallback | `/apps/crm/leads?status=NEW`, `/apps/workflow` → 200 md5 `394ed13d97d929b11b5bc646ec35cf36` |
| Old-cache / revalidate | ETag cũ index → 200 md5 hiện hành `no-cache`; token cũ styles (`?v=0000000000000000`) → 200 md5 hiện hành `no-cache`; ETag hiện hành → 304 `no-cache` |
| Bundle checks | workflow: `workflow:task:action`/`workflow:definition:manage`/`workflow:instance:read`, `#workflow-screen-btn-3`/`#workflow-screen-btn-4`, `#workflow-screen-banner-error`/`#workflow-screen-banner-success`, `#workflow-screen-btn-close-error`/`#workflow-screen-btn-close-success` (mỗi ID đúng 1 lần), literal `WORKFLOW_SCOPE_FORBIDDEN`, `no-actor-user-id` assignmentPattern=false; crm: 0 literal `actor_user_id`; CSS crm: `border-accent\/40` có, 0 selector `border-info` |
| i18n | host `vi/en` 5060/5060 parity 0 lệch; workflow `vi/en` 5060/5060; crm `vi/en` 6657/6657; 3 key lỗi workflow đủ vi/en đúng giá trị hợp đồng (`WORKFLOW_SCOPE_FORBIDDEN`, `WORKFLOW_ACTOR_MISMATCH`, `WORKFLOW_SCOPE_INVALID`); 5 nhãn aging bucket đủ |
| Fresh / warm / old-token / persistent | `cache-check-r9.mjs` **7/7 Pass** (log `cache-check-r9.log`): fresh `/settings/apps/crm/customers?size=20` meta `c7c511cb9cb9192e` + link `/modules/crm/styles.css?v=c7c511cb9cb9192e` (DCL 178ms/load 252ms); warm reload DCL 99/107ms asset exit `no-cache`/root hashed `immutable` + `/apps/workflow` bundle token hiện hành (meta `c7c511cb9cb9192e`, inboxTab=true, btn4=true) + fixture state r9 (ô tìm kiếm `05a1de8f`, chọn `COMPLETED`, taskCount 0); old-token fetch `/modules/workflow/styles.css?v=0000000000000000` 200 len 121959 `no-cache` + host i18n có 3 key lỗi mới; persistent profile reopen `/apps/workflow` visible, meta `c7c511cb9cb9192e`, DCL 631/635ms, 0 console error; 3 ảnh `r9-20`–`r9-22` |

**Lượt retest vòng 8 (`1.9`, baseline `a4a98b5f`):** `node .tmp/qa-s14-r8/static-check-r8.mjs` → `results-static-check.json`: **71/71 Pass** trên baseline `a4a98b5f` (image backend `15de0cfab7e3` / web `100523df1343`, token served `c7c511cb9cb9192e`); log `.tmp/qa-s14-r8/logs/static-check-r8.log`; đối tượng "local dist" là **image dist** trích từ `openerp/openerp-web:sme-local` (`.tmp/qa-s14-r8/image-dist`); host dist `src/frontend/web/dist/web/browser` **không rebuild r8** (còn từ r6: token `87d8c2df8df42cf7`, host workflow `main.js` `6ae46a3e…` — stale, `hostMatch=false` cho workflow `main.js`; ghi §8).

| Hạng mục | Kết quả thật |
| :--- | :--- |
| Served == Docker image dist | md5 `index.html` `394ed13d97d929b11b5bc646ec35cf36` (served == artifact); 11/11 module `main.js` khớp (workflow `389d1de811e0832b034040d13dd0bef3` 387446B, crm `759465b1e8358d94e46bee895f8376a0` 263085B); 11/11 module `styles.css` khớp (workflow `d4aa74c6ddf93047d1807a110822fcc9` 121959B, crm `9f1e7df1d11a3b664b0d6ecb69e0444c` 126867B); 4 i18n crm/workflow `vi`/`en` khớp; root `main-VPIJLCFV.js` `6c0c8faa5558eabcceb081fd0a87c3d2`, `styles-7HG2JV2N.css` `b1e4387c84195afd69af048da560aa9a` |
| Build-token | Meta `openerp-build-token=c7c511cb9cb9192e` == `styles.css?v=c7c511cb9cb9192e` == sha256(11 module styles) `c7c511cb9cb9192e`; host token `87d8c2df8df42cf7` (host dist stale r6); host crm `main.js` hostMatch=true, host workflow `main.js` `6ae46a3e716306906a219acdb2403131` hostMatch=false (stale — chưa có fix `BUG-840`); `hostOnlySelectors=80`, `imageOnlySelectors=0` (`BUG-837` Low Deferred giữ nguyên) |
| Header cache (đúng 1 header `Cache-Control`) | `/`, `/index.html`, `/apps/workflow`, `/modules/crm/main.js`, `/modules/crm/styles.css?v=…` (kể cả token cũ `?v=0000000000000000`), `/modules/workflow/main.js`, `/modules/workflow/styles.css?v=…`, `/modules/*/i18n/{vi,en}.json`, `/i18n/vi.json`: `no-cache`; root hashed `main-VPIJLCFV.js`: `public, max-age=31536000, immutable` |
| 404 module | `/modules/not-found/main.js` → 404 `text/html` 153 byte (không SPA fallback) |
| SPA fallback | `/apps/crm/leads?status=NEW`, `/apps/workflow` → 200 md5 `394ed13d97d929b11b5bc646ec35cf36` |
| Old-cache / revalidate | ETag cũ index → 200 md5 hiện hành `no-cache`; token cũ styles (`?v=0000000000000000`) → 200 md5 hiện hành `no-cache`; ETag hiện hành → 304 `no-cache` |
| Bundle checks | workflow: `workflow:task:action`/`workflow:definition:manage`/`workflow:instance:read`, `#workflow-screen-btn-3`/`#workflow-screen-btn-4`, `#workflow-screen-banner-error`/`#workflow-screen-banner-success`, `#workflow-screen-btn-close-error`/`#workflow-screen-btn-close-success` (mỗi ID đúng 1 lần), literal `WORKFLOW_SCOPE_FORBIDDEN`, `no-actor-user-id` assignmentPattern=false; crm: 0 literal `actor_user_id`; CSS crm: `border-accent\/40` có, 0 selector `border-info` |
| i18n | host `vi/en` 5060/5060 parity 0 lệch; workflow `vi/en` 5060/5060; crm `vi/en` 6657/6657; 3 key lỗi workflow đủ vi/en đúng giá trị hợp đồng (`WORKFLOW_SCOPE_FORBIDDEN`, `WORKFLOW_ACTOR_MISMATCH`, `WORKFLOW_SCOPE_INVALID`); 5 nhãn aging bucket đủ |
| Fresh / warm / old-token / persistent | `cache-check-r8.mjs` **6/6 Pass** (log `cache-check-r8.log`): fresh `/settings/apps/crm/customers?size=20` meta `c7c511cb9cb9192e` + link `/modules/crm/styles.css?v=c7c511cb9cb9192e` (DCL 108ms/load 171ms); warm reload DCL 44/46ms asset exit `no-cache`/root hashed `immutable` + `/apps/workflow` bundle token hiện hành (meta `c7c511cb9cb9192e`, inboxTab=true, btn4=true); old-token fetch `/modules/workflow/styles.css?v=0000000000000000` 200 len 121959 `no-cache` + host i18n có 3 key lỗi mới; persistent profile reopen `/apps/workflow` visible, meta `c7c511cb9cb9192e`, DCL 289/292ms, 0 console error; 3 ảnh `r8-20`–`r8-22` |

**Lịch sử r7 (giữ nguyên):**

**Lượt retest vòng 7 (`1.8`, baseline `1a831c67`):** `node .tmp/qa-s14-r7/static-check-r7.mjs` → `results-static-check.json`: **71/71 Pass** trên baseline `1a831c67` (image backend `801d7391a029` / web `2c16545223f1`, token served `c7c511cb9cb9192e`); log `.tmp/qa-s14-r7/logs/static-check-r7.log`; đối tượng "local dist" là **image dist** trích từ `openerp/openerp-web:sme-local` (`.tmp/qa-s14-r7/image-dist`); host dist `src/frontend/web/dist/web/browser` **không rebuild r7** (còn từ r6: token `87d8c2df8df42cf7`, host workflow `main.js` `6ae46a3e…` — stale, `hostMatch=false` cho workflow `main.js`; ghi §8).

| Hạng mục | Kết quả thật |
| :--- | :--- |
| Served == Docker image dist | md5 `index.html` `394ed13d97d929b11b5bc646ec35cf36` (served == artifact); 11/11 module `main.js` khớp (workflow `09ab4196dc3e623157bd90b33028fb5c` 386978B, crm `759465b1e8358d94e46bee895f8376a0` 263085B); 11/11 module `styles.css` khớp (workflow `d4aa74c6ddf93047d1807a110822fcc9` 121959B, crm `9f1e7df1d11a3b664b0d6ecb69e0444c` 126867B); 4 i18n crm/workflow `vi`/`en` khớp; root `main-VPIJLCFV.js` `6c0c8faa5558eabcceb081fd0a87c3d2`, `styles-7HG2JV2N.css` `b1e4387c84195afd69af048da560aa9a` |
| Build-token | Meta `openerp-build-token=c7c511cb9cb9192e` == `styles.css?v=c7c511cb9cb9192e` == sha256(11 module styles) `c7c511cb9cb9192e`; host token `87d8c2df8df42cf7` (host dist stale r6); host crm `main.js` hostMatch=true, host workflow `main.js` hostMatch=false (stale); `host-vs-image.crm-styles` hostBytes 132997/imageBytes 126867, hostOnlySelectors=80, imageOnlySelectors=0 (`BUG-837` Low Deferred giữ nguyên) |
| Header cache (đúng 1 header `Cache-Control`) | `/`, `/index.html`, `/apps/workflow`, `/modules/crm/main.js`, `/modules/crm/styles.css?v=…` (kể cả token cũ `?v=0000000000000000`), `/modules/workflow/main.js`, `/modules/workflow/styles.css?v=…`, `/modules/*/i18n/{vi,en}.json`, `/i18n/vi.json`: `no-cache`; root hashed `main-VPIJLCFV.js`: `public, max-age=31536000, immutable` |
| 404 module | `/modules/not-found/main.js` → 404 `text/html` 153 byte (không SPA fallback) |
| SPA fallback | `/apps/crm/leads?status=NEW`, `/apps/workflow` → 200 md5 `394ed13d97d929b11b5bc646ec35cf36` |
| Old-cache / revalidate | ETag cũ index → 200 md5 hiện hành `no-cache`; token cũ styles (`?v=0000000000000000`) → 200 md5 hiện hành `no-cache`; ETag hiện hành → 304 `no-cache` |
| Bundle checks | workflow: `workflow:task:action`/`workflow:definition:manage`/`workflow:instance:read`, `#workflow-screen-btn-3`/`#workflow-screen-btn-4`, literal `WORKFLOW_SCOPE_FORBIDDEN`, `no-actor-user-id` assignmentPattern=false; crm: 0 literal `actor_user_id`; CSS crm: `border-accent\/40` có, 0 selector `border-info` |
| i18n | host `vi/en` 5060/5060 parity 0 lệch; workflow `vi/en` 5060/5060; crm `vi/en` 6657/6657; 3 key lỗi workflow đủ vi/en đúng giá trị hợp đồng (`WORKFLOW_SCOPE_FORBIDDEN` vi "Bạn không có quyền xem toàn bộ công việc." / en "You do not have permission to view all tasks."; `WORKFLOW_ACTOR_MISMATCH`; `WORKFLOW_SCOPE_INVALID`); 5 nhãn aging bucket đủ |
| Fresh / warm / old-token / persistent | `cache-check-r7.mjs` **6/6 Pass** (log `cache-check-r7.log`): fresh `/settings/apps/crm/customers?size=20` meta `c7c511cb9cb9192e` + link `/modules/crm/styles.css?v=c7c511cb9cb9192e` (DCL 59ms/load 102ms); warm reload DCL 96/100ms asset exit `no-cache`/root hashed `immutable` + `/apps/workflow` bundle token hiện hành (meta `c7c511cb9cb9192e`, inboxTab=true, btn4=true); old-token fetch `/modules/workflow/styles.css?v=0000000000000000` 200 len 121959 `no-cache` + host i18n có 3 key lỗi mới; persistent profile reopen `/apps/workflow` visible, meta `c7c511cb9cb9192e`, DCL 165/167ms, 0 console error; 3 ảnh `r7-20`–`r7-22` |

**Lịch sử r6 (giữ nguyên):**

`node .tmp/qa-s14-r6/static-check-r6.mjs` → `results-static-check.json`: **71/71 Pass** trên baseline `aaeca824` (image backend `32e393e3c814` / web `e478fb3fdb43`); log `.tmp/qa-s14-r6/logs/static-check-r6.log`; host dist rebuild `node scripts/build-web-sme.mjs` exit 0 (`HOST_WEB_BUILD_EXIT=0`, log `host-web-build.log`).

| Hạng mục | Kết quả thật |
| :--- | :--- |
| Served == Docker image dist | md5 `index.html` `394ed13d97d929b11b5bc646ec35cf36` (served == artifact); 11/11 module `main.js` khớp (workflow `6ae46a3e716306906a219acdb2403131` 386960B, crm `759465b1e8358d94e46bee895f8376a0` 263085B) + host 11/11 khớp; 11/11 styles khớp (workflow `d4aa74c6ddf93047d1807a110822fcc9` 121959B, crm `9f1e7df1d11a3b664b0d6ecb69e0444c` 126867B); `/modules/crm/i18n/vi.json` `423ae264df295b72abf901dbcc303919`, `en.json` `d82bd98264e68388a8b66400a81e9628`; `/modules/workflow/i18n/vi.json` `7c346305cd4960b21b58674093ad3b78`, `en.json` `30e68f08648ea0b9110821052cb98522` (served==image==host); root hashed `main-VPIJLCFV.js` `6c0c8faa5558eabcceb081fd0a87c3d2`, `styles-7HG2JV2N.css` `b1e4387c84195afd69af048da560aa9a` |
| Build-token | Meta `openerp-build-token=c7c511cb9cb9192e` == `styles.css?v=c7c511cb9cb9192e` == sha256(11 module styles) `c7c511cb9cb9192e`; **host token `87d8c2df8df42cf7`** (known deviation `BUG-837` Low Deferred: host styles +6130B/module, hostOnlySelectors=80, imageOnlySelectors=0; host main.js 11/11 + i18n 4/4 vẫn match image) |
| Header cache (đúng 1 header `Cache-Control`) | `/`, `/index.html`, `/apps/crm/home`, `/settings/apps/crm/leads?status=NEW`, `/apps/workflow`, `/settings/apps/crm`, `/modules/crm/main.js`, `/modules/crm/styles.css?v=…` (kể cả token cũ `?v=0000000000000000`), `/modules/workflow/main.js`, `/modules/workflow/styles.css?v=…`, `/modules/{crm,workflow}/i18n/{vi,en}.json`, `/i18n/vi.json`, `/favicon.ico`: `no-cache`; root hashed `main-VPIJLCFV.js`: `public, max-age=31536000, immutable` |
| 404 module | `/modules/not-found/main.js` → 404 `text/html` 153 byte (không SPA fallback) |
| SPA fallback | `/apps/crm/leads?status=NEW`, `/apps/workflow` → 200 md5 `index.html` `394ed13d97d929b11b5bc646ec35cf36` |
| Old-cache / revalidate | ETag cũ index → 200 md5 hiện hành `no-cache`; token cũ styles → 200 md5 hiện hành `no-cache`; ETag hiện hành → 304 `no-cache` |
| Bundle checks | workflow có `workflow:task:action`/`workflow:definition:manage`/`workflow:instance:read`, `#workflow-screen-btn-3`/`#workflow-screen-btn-4`, literal `WORKFLOW_SCOPE_FORBIDDEN` (nhánh fallback; 2 mã còn lại dịch qua i18n dict — chú thích trong script đã sửa nhận diện đúng `BUG-839`); workflow không có assignment `actor_user_id`; CRM không chứa literal `actor_user_id`; CSS CRM có `border-accent\/40`, 0 `border-info` |
| i18n | host `vi/en` 5060/5060 parity 0 lệch; workflow `vi/en` 5060/5060; crm `vi/en` 6657/6657; 3 key lỗi workflow đủ vi/en đúng giá trị hợp đồng; 5 nhãn aging bucket đủ |
| Fresh / warm / old-token / persistent | `cache-check-r6.mjs` **6/6 Pass** (log `cache-check-r6.log`): fresh `/settings/apps/crm/customers?size=20` meta `c7c511cb9cb9192e` + link `/modules/crm/styles.css?v=c7c511cb9cb9192e` (DCL 54ms/load 86ms); warm reload assets `no-cache`/root `immutable` + `/apps/workflow` bundle token khớp, admin thấy `#workflow-screen-btn-4`; old-token fetch 200 len 121959 `no-cache` + host `/i18n/vi.json` có 3 key mới; persistent profile reopen `/apps/workflow` (bấm "Tất cả") token khớp, workflow render, 0 `console.error` |

**Lịch sử r5 (giữ nguyên):**

`node .tmp/qa-s14-r5/static-check-r5.mjs` → `.tmp/qa-s14-r5/static-check-results.json`: **67/67 Pass** trên baseline `71fb4c78` (web image `a11a8a7c188c`); host dist rebuild `node scripts/build-web-sme.mjs` (`logs/host-web-build.log`, `HOST_WEB_BUILD_EXIT=0`) khớp image `workflow`/`crm` `main.js` + i18n; token served `c7c511cb9cb9192e` (không đổi). Log `.tmp/qa-s14-r5/logs/static-check.log`.

| Hạng mục | Kết quả thật |
| :--- | :--- |
| Served == Docker image dist | md5 `index.html` `394ed13d97d929b11b5bc646ec35cf36` (served == artifact); 11/11 module `main.js` khớp (workflow `b4ecf8d0a59c79596d0126106b2a573b` hostMatch=true, crm `c378bb218e0ef5acff704cf7918b7d11` hostMatch=true); 11/11 module `styles.css` khớp (crm `9f1e7df1d11a3b664b0d6ecb69e0444c`, workflow `d4aa74c6ddf93047d1807a110822fcc9`); `/modules/crm/i18n/vi.json` `e6ef4a5fb42123da60938219bd40951f`, `en.json` `8e3a2eb2e7e34363af62410ffeaca32d`; `/modules/workflow/i18n/vi.json` `d2a2bfabf1cfebd25f2471b4f27ec502`, `en.json` `f172b8746f4ac9f5578b2bdcc4cc1e04` (served==artifact==host); root hashed `main-VPIJLCFV.js` `6c0c8faa5558eabcceb081fd0a87c3d2`, `styles-7HG2JV2N.css` `b1e4387c84195afd69af048da560aa9a` |
| Build-token | Meta `openerp-build-token=c7c511cb9cb9192e` == `styles.css?v=c7c511cb9cb9192e` == sha256(11 module styles) `c7c511cb9cb9192e`; host local dist token `87d8c2df8df42cf7` (khác token image do Tailwind base — xem dòng dưới) |
| Header cache (đúng 1 header `Cache-Control`) | `/`, `/index.html`, deep link `/apps/crm/home`, `/settings/apps/crm/leads?status=NEW`, `/apps/crm/customers/…/overview`, `/settings/apps/crm`: `no-cache`; `/modules/crm/main.js`, `/modules/crm/styles.css?v=…` (kể cả token cũ `?v=0000000000000000`), `/modules/crm/i18n/{vi,en}.json`, `/i18n/vi.json`, `/favicon.ico`: `no-cache`; root hashed `main-VPIJLCFV.js`: `public, max-age=31536000, immutable` |
| 404 module | `/modules/not-found/main.js` → 404 (không SPA fallback), content-type `text/html`, 153 byte |
| SPA fallback deep link | `/apps/crm/leads?status=NEW`, `/settings/apps/crm/settings` → 200 md5 `index.html` `394ed13d97d929b11b5bc646ec35cf36` |
| Old-cache | ETag cũ index → 200 md5 hiện hành `394ed13d97d929b11b5bc646ec35cf36` `no-cache`; token cũ styles → 200 md5 hiện hành `9f1e7df1d11a3b664b0d6ecb69e0444c`; revalidate ETag hiện hành → 304 `no-cache` |
| Fresh / warm / persistent (browser) | `cache-check-r5.mjs` **5/5 Pass**: fresh `/settings/apps/crm/contracts` meta `c7c511cb9cb9192e`, link `styles.css?v=c7c511cb9cb9192e`, DCL 53ms/load 80ms; warm reload DCL 53ms/load 56ms (`/modules/crm/main.js` 304 `no-cache`, root hashed `immutable`) + `/settings/apps/crm/orders`; old-token fetch 200 len 126867 `no-cache`; persistent reopen `/settings/apps/crm/orders?size=20` DCL 98ms/load 100ms, token khớp, overflow 0, 1 `<h1>`, 0 `console.error` |
| Served vs host dist (giải trình) | Host dist token `87d8c2df8df42cf7`, workflow/crm `main.js` + i18n host==image; crm `styles.css` host 132997 byte / image 126867 byte; `hostOnlySelectors=80`, `imageOnlySelectors=0`; served == Docker image dist 100%; không selector nào trong bundle serve bị thiếu so với host — deviation giải trình (như 1.0–1.4), không phải defect |
| OBS-03 → `BUG-832` & cache | Lần chạy cache fresh đầu tiên trên `/settings/apps/crm/receivables` gặp **HTTP 500** `aging/customers` + 1 `console.error` do race OBS-03 → `BUG-832` (Medium, Open-Deferred, §5); retry 200; chạy lại trên route sạch `contracts`/`orders` đạt **5/5 Pass**, 0 `console.error` |

### 6.4. PDF tiếng Việt, signed URL & 410 expired (backend container rebuild)

> **Lượt retest vòng 11:** không chạy lại PDF/signed URL/410 expired (diff `c6d55568..0f9a9ed0` chỉ shared `page-header.component.html` + docs/items/evidence; backend/document-template không đổi); giữ kết quả lịch sử 1.2–1.4.
>
> **Lượt retest vòng 9:** không chạy lại PDF/signed URL/410 expired (thay đổi `dbc7256b` chỉ 5 service CRM + 2 test CRM + docs contract/items/review; không đổi pipeline document-template/PDF); giữ kết quả lịch sử 1.2–1.4.
>
> **Lượt retest vòng 8:** không chạy lại PDF/signed URL/410 expired (thay đổi `a4a98b5f` chỉ ở `workflow-screen.component.html` + docs QA/evidence; backend không đổi so với `1a831c67`); giữ kết quả lịch sử 1.2–1.4.
>

> **Lượt retest vòng 7:** không chạy lại PDF/signed URL/410 expired (thay đổi `TASK-821` ở workflow UI + IAM service + test, không đổi pipeline document-template/PDF); giữ kết quả lịch sử 1.2–1.4.
>
> **Lượt retest vòng 6:** không chạy lại PDF/signed URL (thay đổi `TASK-820` ở workflow/CRM UI + backend workflow, không đổi pipeline document-template/PDF); giữ kết quả lịch sử 1.2–1.4.

> Số đo dưới đây từ lượt 1.2; lượt r4 không chạy lại (PR #187 chỉ sửa role permission/DTO/UI drawer + test, không đổi pipeline document-template; CRM full suite r4 vẫn phủ `CrmDocumentApiIntegrationTest` 4/4 và contract tests).

- Render `POST /api/v1/crm/documents/render` 4 loại: Báo giá (`QA_BAO_GIA-E18034B2`, watermark `DRAFT_PENDING_APPROVAL`), Đơn hàng (`QA_DON_HANG-F8EDAC8A`, `NONE`), Hợp đồng (`QA_HOP_DONG-29AEF3CA`, watermark), RMA (`QA_PHIEU_RMA-98A4ED95`, watermark) — 4/4 HTTP 200.
- `POST /api/v1/crm/documents/{id}/download-url` 4/4 200 → `GET /api/v1/doctpl/signed-documents/<token>?sig=&exp=` với Bearer 4/4 200 `%PDF` 21–22 KB, `Cache-Control: private, no-store`; 4/4 glyph dấu tiếng Việt **11/11 token** (kể cả `ă â đ ê ô ơ ư`), 0 U+FFFD, font nhúng `DejaVuSans` Type0 (PyMuPDF).
- Signed URL lỗi: không Bearer 401 `UNAUTHORIZED`; sửa `sig` 401 `DOCTPL_SIGNED_URL_INVALID`; sửa `exp` 401 `DOCTPL_SIGNED_URL_INVALID`; token lạ 401; invalid bearer 401; tài liệu ngẫu nhiên 404 `CRM_DOCUMENT_NOT_FOUND`; telesales download-url 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`; render telesales/auditor 403.
- **410 expired (đã kiểm thật trên build mới):** `signed-expiry.mjs` — render 200, download-url 200 (`expires_at` = +300s), GET ngay 200 `%PDF`; chờ 320s, GET lại → **410 `DOCTPL_SIGNED_URL_EXPIRED`** (`results-signed-expiry.json`).

### 6.5. Stable Element ID, i18n, Zero-Emoji, chất lượng tĩnh

> **Lượt retest vòng 11 (`1.12`):** `npm run i18n:check` exit 0 (vi 100% missing 0; zh-CN 97.7% missing 86 non-strict, log `i18n-check.log`); `npm run audit:shared-ids` exit 0 PASS (log `audit-shared-ids.log`); static parser parity host 5060/5060, crm 6657/6657, workflow 5060/5060; browser r11 **95/95** — 0 raw key/emoji/uuid/tech trên 18 màn × 4 viewport (trừ baseline đã biết `/settings/roles` raw role code `CRM_ADMIN` + touch mobile 56/283 bad <40px — pre-existing, r10 không assert scan/touch trên roles; ghi §8), 1 `<h1>`/màn + stable titleId, overflow 0, 0 app `console.error`/pageerror (6 nhóm console-zero); touch mobile **0 bad** trên toàn bộ màn CRM/inventory/core modules/employee (leads 96, customers 97, opportunities 65, quotations 97, orders 98, contracts 97, returns 96, tickets 71, receivables 81, reports 73, price-lists 56, activities 103, home 47, inventory-home 92, inventory-stock 80, core-modules 66, employee 3); stable ID dùng `#crm-receivable-header-title`, `#crm-receivable-header`, `#crm-receivable-list-footer`, `#crm-lead-header-title`, `#crm-*-header-title`/`#crm-*-list-footer`, `#inventory-*-title`/`#inventory-stock-footer`, `#module-admin-title`, `#settings-roles-title`, `#employee-screen-title` (shadow DOM, sameIdElements=1), `#employee-list-search`; role i18n locale en `#core-mobile-nav-language` → h1 "Employees"; 0 file `.spec.ts`; `BUG-842`/`BUG-835` verified; lịch sử scan 22 màn/9076 ID (r2) giữ nguyên.
>
> **Lượt retest vòng 10 (`1.11`):** `npm run i18n:check` exit 0 (vi 100% missing 0; locale khác `zh-CN` 97.7% missing 86 non-strict, log `i18n-check.log`); `npm run audit:shared-ids` exit 0 PASS (log `audit-shared-ids.log`); static parser parity host 5060/5060, crm 6657/6657, workflow 5060/5060; browser r10 scan raw key/emoji/uuid/tech = 0 trên các màn CRM leads/customers/orders/receivables, inventory home/stock, core modules, employee; 1 `<h1>`/màn (trừ Receivables mobile h1 width 0 — regression `BUG-835`/đề xuất `BUG-842`), overflow 0, 0 app `console.error`/pageerror; touch audit mobile **0 bad** (leads 96, customers 97, orders 98, receivables 81, inventory-home 92, inventory-stock 75, core-modules 66, employee 3); stable ID đã dùng `#crm-lead-header-title`, `#crm-receivable-header-title`, `#crm-receivable-list-footer`, `#inventory-stock-title`, `#module-admin-title`, `#employee-screen-title` (shadow DOM, `sameIdElements=1`), `#settings-roles-screen`; `BUG-835` regression mới trên Receivables mobile báo §4.22 R-24/§5; lịch sử scan 22 màn/9076 ID (r2) giữ nguyên; 0 file `.spec.ts`.
>
> **Lượt retest vòng 9 (`1.10`):** `npm run i18n:check` exit 0 (vi 100% missing 0; locale khác 97.7% missing 86 non-strict, log `.tmp/qa-s14-r9/logs/i18n-check.log`); `npm run audit:shared-ids` exit 0 PASS (log `audit-shared-ids.log`); static dict parity host 5060/5060, workflow 5060/5060, crm 6657/6657, 3 key lỗi workflow đủ vi/en; browser r9 scan raw key/emoji 0 trên mọi luồng kiểm (admin/CRM_ADMIN/CFO inbox desktop+mobile, fallback 403, real API 403 desktop+mobile, success banner en mock, order drawer, regression orders/accounts), 1 `<h1>`/màn, overflow 0; **touch audit 0 bad toàn bộ**: admin mobile 94/0, CRM_ADMIN mobile 32/0, CFO mobile 49/0 + drawer 34/0 + success 24/0, fallback mobile 54/0 & 50/0, real403 mobile 28/0; banner close IDs `#workflow-screen-btn-close-error`/`-success` unique + click xóa banner (desktop 67.8×32/67.3×32, mobile 67.8×40); 0 app `console.error`/`pageerror`; `BUG-840` Verified giữ nguyên; lịch sử scan 22 màn/9076 ID (r2) giữ nguyên; 0 file `.spec.ts`.
>
> **Lượt retest vòng 8 (`1.9`):** `npm run i18n:check` exit 0 (vi 100% missing 0; locale khác 97.7% missing 86 non-strict, log `.tmp/qa-s14-r8/logs/i18n-check.log`); `npm run audit:shared-ids` exit 0 PASS (log `audit-shared-ids.log`); static dict parity host 5060/5060, workflow 5060/5060, crm 6657/6657, 3 key lỗi workflow đủ vi/en; browser r8 scan raw key/emoji 0 trên mọi luồng kiểm (admin/CFO/CRM_ADMIN, fallback 403, real API 403 desktop+mobile, success banner en mock), 1 `<h1>`/màn, overflow 0; **touch audit 0 bad toàn bộ**: admin mobile 88/0, CRM_ADMIN 32/0 (recapture 24/0), CFO mobile 45/0, CFO drawer 34/0, success banner mobile 24/0, fallback 54/0 & 50/0, real403 mobile 28/0; banner close IDs mới `#workflow-screen-btn-close-error`/`-success` unique + click xóa banner; 0 app `console.error`/`pageerror`; `BUG-840` **Verified**; lịch sử scan 22 màn/9076 ID (r2) giữ nguyên.
>
>

> **Lượt retest vòng 7 (`1.8`):** `npm run i18n:check` exit 0 (vi 100% missing 0; locale khác 97.7% missing 86 non-strict, log `.tmp/qa-s14-r7/logs/i18n-check.log`); `npm run audit:shared-ids` exit 0 PASS (log `audit-shared-ids.log`); static dict parity host 5060/5060, workflow 5060/5060, crm 6657/6657, 3 key lỗi workflow đủ vi/en đúng giá trị; browser r7 scan raw key/emoji trên admin/CFO/CRM_ADMIN + fallback 403 + order drawer + regression CRM = 0 raw key, 0 emoji; 1 `<h1>`/màn, overflow 0; **touch audit phát hiện 1 bad**: nút đóng banner `/apps/workflow` mobile `52×15px` `id=null` → `BUG-840` Medium (các màn khác touch 0 bad: admin mobile 88/0, CFO mobile 45/0, CFO drawer mobile 34/0, CRM_ADMIN mobile 32/0); app console.error 0; lịch sử scan 22 màn/9076 ID (r2) giữ nguyên.
>
>
> **Lượt retest vòng 6 (`1.7`):** `npm run i18n:check` exit 0 (vi 100% missing 0; zh-CN 97.7% missing 86 non-strict, log `.tmp/qa-s14-r6/logs/i18n-check.log`); `npm run audit:shared-ids` exit 0 PASS (log `audit-shared-ids.log`); static dict parity host 5060/5060, workflow 5060/5060, crm 6657/6657, 3 key lỗi workflow đủ vi/en đúng hợp đồng; browser r6 0 raw key/emoji trên mọi màn đã kiểm, 1 `<h1>`/màn, overflow 0; mock 403 `WORKFLOW_SCOPE_FORBIDDEN` hiển thị translated-generic "Không tải được hộp thư việc." (không raw key) nhưng sai thông điệp cụ thể/không reset MINE — `BUG-839`; 22 ảnh mới r6. Stable ID r6 dùng: `#workflow-screen-tab-inbox`, `#workflow-screen-btn-3`, `#workflow-screen-btn-4`, `#workflow-screen-btn-open-<taskId>`, `#workflow-screen-drw-1`, `#workflow-screen-btn-30`/`-29`, `#core-topbar-role-badge`, `#crm-order-drawer-*`, `#crm-order-list-root`, `#crm-order-list-footer`, `#crm-customer-list-root`; không thêm ID mới, 0 trùng.
>
> Lượt r5: kiểm bổ sung stable ID/i18n/raw key/emoji/overflow trên workflow inbox role holder + admin 5 tab + role badge desktop/mobile + regression CRM; `npm run i18n:check` exit 0; `npm run audit:shared-ids` exit 0; 37 ảnh mới. Lịch sử 1.2 (scan 22 màn/9076 ID) giữ nguyên.

- `scan-ids.mjs` (22 màn/drawer CRM, 1.2): **9076 ID, 7646 ID prefix `crm-*`**; **0 ID trùng**; 0 màn có hơn 1 `<h1>`; `rawKeyScreens=[]`; 0 emoji; console.error 0.
- **r5 stable ID đã dùng:** workflow `#workflow-screen-header`, `#workflow-screen-tab-inbox`/`-flows`/`-builder`/`-runs`/`-reports`, `#workflow-screen-btn-open-<taskId>`, `#workflow-screen-drw-1`, `#workflow-screen-btn-30`/`-29`, `#workflow-screen-txt-2`, `#workflow-screen-btn-1`/`-2`, `#workflow-screen-btn-edit-<defId>`, `#workflow-screen-badge-12`, `#workflow-screen-inp-3`; role badge `#core-topbar-role-badge`, `#core-mobile-nav-role-badge`, `#core-topbar-mobile-menu-btn`, `#mobile-nav-drawer-panel`, `#mobile-nav-drawer-panel-close`, `#core-user-menu-btn`, `#core-user-menu-panel`, `#core-user-menu-language`, `#core-mobile-nav-language`; regression `#crm-order-drawer-*`, `#crm-contract-drawer-*`, `#crm-rma-drawer-*`, `#crm-lead-list-root`, `#crm-lead-list-footer`, `#crm-customer-detail-*`.
- **r5 i18n:** host `/i18n/vi.json` 5045 key, `en.json` 5045 key parity 0 lệch; 17 key `ROLE_*` đủ vi/en host + mobile (`TENANT_OWNER`, `TENANT_ADMIN`, `GENERAL_MANAGER`, `STAFF`, `VIEWER`, `TELESALES`, `SALES_REP`, `SALES_MANAGER`, `BRANCH_MANAGER`, `AR_ACCOUNTANT`, `CFO`, `CS_STAFF`, `AUDITOR`, `CRM_ADMIN`, `MEMBER`, `SUPER_ADMIN`, `SUPPORT_ENGINEER`); crm `vi/en` 6642 key parity; workflow `vi/en` 198 key; `npm run i18n:check` exit 0 (web 5045/mobile 3800, `vi` 100% missing 0; locale khác 97.7% missing 86 = 69 pre-existing + 17 `ROLE_*`, non-strict); `npm run audit:shared-ids` exit 0 PASS; 0 file `.spec.ts`; 0 native `fetch(` trong `plugins/crm/web/src`.
- 5 bucket ID Customer 360 duy nhất: `crm-customer-detail-ar-bucket-current`, `-days_1_30`, `-days_31_60`, `-days_61_90`, `-over_90`; nhãn dịch `enum.crm.aging_bucket.*` đủ 5.
- Quan sát (không tạo bug): ID chứa khóa cột snake_case / UUID cell (§1.2); Ionic mobile app raw role badge (Dev handoff `TASK-819` §4B giới hạn 4, ngoài web TopBar); OBS-03 race receivables aging → `BUG-832` Medium Open-Deferred (§5).
- CSS: selector `border-accent\/40` có trong CSS serve; 0 selector `border-info`.
- Regression 10 module cũ: xem §4.13 lịch sử; r5 chỉ smoke CRM R-09 + API/backend lịch sử.

## 7. Evidence index

**Lượt retest vòng 11 (`1.12`):** **26 ảnh mới 100%** trong `docs/sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-28-r11/` (chụp từ baseline `0f9a9ed0`, backend image `434312fe9ab4`, web image `6f131b91b6d6`, token `d4c0b063f94a0b0e`, ngày 2026-12-28; **26/26 md5 duy nhất; cross-dir md5 overlap 0** với 5783 file docs khác (5287 PNG); manifest `results-evidence-md5.json`: 34 file (26 PNG + 8 JSON/TXT) `uniqueMd5=34`, `dupWithin=[]`, `crossDirOverlap=[]`); không chứa token/mật khẩu/JWT/PII (raw token masked `<build-token>` trong JSON/TXT; quét `eyJ`/`Bearer`/`password`/`refresh_token`/`access_token` = 0); nhúng đủ trong §4.23 Hình 287–312.

| Hình | File | Flow / mục | Viewport | md5 |
| :--- | :--- | :--- | :--- | :--- |
| 287 | `evidence/qa-2026-12-28-r11/r11-01-bug842-receivables-mobile.png` | R-27 (BUG-842/BUG-835) — CRM Receivables mobile 390×844: h1 144×20/1 dòng "Công nợ phải thu", header 81px, footer 725–835, overflow 0, touch 81/0 bad | 390×844 | `26d362274956664bc5faba6d59048300` |
| 288 | `evidence/qa-2026-12-28-r11/r11-02-bug835-leads-mobile.png` | R-27 (BUG-835) — Leads mobile 390×844 (?filters=1): h1 "Khách hàng tiềm năng" 85×60/3 dòng, footer 725–835, overflow 0 | 390×844 | `38610dfb766849718d628cf5d9799334` |
| 289 | `evidence/qa-2026-12-28-r11/r11-03-bug835-leads-desktop.png` | R-27 (BUG-835) — Leads desktop 1440×1000 (?size=50): h1 1 dòng 186×20, footer visible, overflow 0 | 1440×1000 | `95b87e416db20509b50ec60c691d4727` |
| 290 | `evidence/qa-2026-12-28-r11/r11-04-bug835-leads-840x700.png` | R-27 (BUG-835) — Leads rail 840×700 (?filters=1): h1 2 dòng 150×40, footer visible, overflow 0 | 840×700 | `21ece4c4cecb8f21cb82d493a293509f` |
| 291 | `evidence/qa-2026-12-28-r11/r11-05-reg-crm-receivables-desktop.png` | R-28 regression — CRM Receivables desktop 1440×1000: h1 1 dòng 144×20, header 45px, footer visible, overflow 0 | 1440×1000 | `91fd62c657118d36191b6728eb43955b` |
| 292 | `evidence/qa-2026-12-28-r11/r11-06-reg-crm-customers-mobile.png` | R-28 regression — CRM Customers mobile 390×844: h1 78×40, footer 725–835, touch 97/0 bad, overflow 0 | 390×844 | `ac15a8cb6044f8107609734b95f0c3bb` |
| 293 | `evidence/qa-2026-12-28-r11/r11-07-reg-crm-orders-desktop.png` | R-28 regression — CRM Orders desktop 1440×1000: h1 1, footer visible, overflow 0 | 1440×1000 | `3507703082dcbb0e41c874037c83a49b` |
| 294 | `evidence/qa-2026-12-28-r11/r11-08-reg-crm-opportunities-desktop.png` | R-28 regression — CRM Opportunities desktop 1440×1000: h1 1, footer visible, overflow 0 | 1440×1000 | `bccc4791fbe3665e86b702fd02dbfcae` |
| 295 | `evidence/qa-2026-12-28-r11/r11-09-reg-crm-quotations-desktop.png` | R-28 regression — CRM Quotations desktop 1440×1000: h1 1, footer visible, overflow 0 | 1440×1000 | `310185ae1b93acb7f0b3a78a3d336089` |
| 296 | `evidence/qa-2026-12-28-r11/r11-10-reg-crm-contracts-mobile.png` | R-28 regression — CRM Contracts mobile 390×844: h1 80×20, footer 725–835, touch 97/0 bad, overflow 0 | 390×844 | `e6e56e90303f14ca91d17aefa235e99d` |
| 297 | `evidence/qa-2026-12-28-r11/r11-11-reg-crm-returns-mobile.png` | R-28 regression — CRM Returns mobile 390×844: h1 75×20, footer 725–835, touch 96/0 bad, overflow 0 | 390×844 | `ddea65f433a1105bd2474f91c10bd521` |
| 298 | `evidence/qa-2026-12-28-r11/r11-12-reg-crm-tickets-desktop.png` | R-28 regression — CRM Tickets desktop 1440×1000: h1 1, footer visible, overflow 0 | 1440×1000 | `2953eea5347ea4e36f10a74507626ec3` |
| 299 | `evidence/qa-2026-12-28-r11/r11-13-reg-crm-reports-mobile.png` | R-28 regression — CRM Reports mobile 390×844: h1 66×20, footer 725–835, touch 73/0 bad, overflow 0 | 390×844 | `ae9ea713f7f1eb0c08545b9be54e99bd` |
| 300 | `evidence/qa-2026-12-28-r11/r11-14-reg-crm-home-mobile.png` | R-28 regression — CRM Home mobile 390×844: h1 192×20, touch 47/0 bad, overflow 0 | 390×844 | `d483f518cbeb83a940a188dd1cee8c8e` |
| 301 | `evidence/qa-2026-12-28-r11/r11-15-reg-crm-settings-desktop.png` | R-28 regression — CRM Settings desktop 1440×1000: h1 176×20, overflow 0 | 1440×1000 | `655389a16cd66395cbc26def704e177e` |
| 302 | `evidence/qa-2026-12-28-r11/r11-16-reg-inventory-stock-desktop.png` | R-28 regression — Inventory Stock desktop 1440×1000: h1 1, footer visible, overflow 0 | 1440×1000 | `7abfdc9f216b9b6f5b7871b15bff66f5` |
| 303 | `evidence/qa-2026-12-28-r11/r11-17-reg-inventory-home-mobile.png` | R-28 regression — Inventory Home mobile 390×844: h1 93×40, touch 92/0 bad, overflow 0 | 390×844 | `8ef6950a63cba972a4f05b1a4d3e411c` |
| 304 | `evidence/qa-2026-12-28-r11/r11-18-reg-core-modules-desktop.png` | R-28 regression — Core /settings/modules desktop 1440×1000 (?q=CRM): h1 1, overflow 0 | 1440×1000 | `80f9b9af276d61de8905b8e0bc57330b` |
| 305 | `evidence/qa-2026-12-28-r11/r11-19-reg-core-modules-mobile.png` | R-28 regression — Core /settings/modules mobile 390×844 (?q=CRM): h1 133×20, touch 66/0 bad, overflow 0 | 390×844 | `ce4821eddb8793d194e1ea19c22d5d0e` |
| 306 | `evidence/qa-2026-12-28-r11/r11-20-reg-core-roles-utilities-desktop.png` | R-31 (BUG-837) — Core /settings/roles desktop 1366×768: grid computed 3 cột, maxHeight 520px, CSS utilities (baseline raw role code CRM_ADMIN ghi chú §8) | 1366×768 | `73427eff123f255a015a33d5e4364efb` |
| 307 | `evidence/qa-2026-12-28-r11/r11-21-reg-employee-desktop.png` | R-28 regression — Employee (shadow DOM) desktop 1366×768: h1 #employee-screen-title "Nhân sự" 68×20, header 1086×45, 0 console | 1366×768 | `45b3ad4a7126318a3cb6fa36cd753c4d` |
| 308 | `evidence/qa-2026-12-28-r11/r11-22-reg-employee-mobile.png` | R-28 regression — Employee (shadow DOM) mobile 390×844 locale en (vi→en qua #core-mobile-nav-language): h1 "Employees" 82×20, touch 3/0 bad, overflow 0, 0 console | 390×844 | `5aa6c6d6e7255e3bb25499cf4ae38821` |
| 309 | `evidence/qa-2026-12-28-r11/r11-23-low-840x560-receivables.png` | R-27/R-28 low viewport — Receivables low viewport 840×560: 1 h1, footer 505–547 visible, overflow 0 | 840×560 | `ea2dcccc18d91b7933e6d6b7ae342b98` |
| 310 | `evidence/qa-2026-12-28-r11/r11-cache-01-fresh-receivables.png` | R-30/R-31 cache fresh — Receivables fresh first open 1440×1000: parallel aging 200/200, rows 51, h1 1, overflow 0, 0 app console, token meta/styles ?v= | 1440×1000 | `25404ffffa0fd9238e33d3c5a38af23d` |
| 311 | `evidence/qa-2026-12-28-r11/r11-cache-02-warm-receivables.png` | R-30/R-31 cache warm — Receivables warm reload 1440×1000: aging 200/200, rows 51, footer visible, bảng cuộn 160px, 0 console | 1440×1000 | `78f91df0392baa52e97429ad7cb9d181` |
| 312 | `evidence/qa-2026-12-28-r11/r11-cache-03-persistent-orders.png` | R-31 cache persistent — Persistent profile reopen CRM Orders 1440×1000: visible, meta token, DCL 110ms, root transfer 0, h1 1, overflow 0, 0 console | 1440×1000 | `d38c01324e4cddfdae110f4da1389640` |

**8 JSON/TXT evidence r11 (md5):** `results-api.json` `2064a68d0bf11a77f3a6eea9b45ca5f8`, `results-backend-carryforward.json` `432f685aff8afd3fba6c52c8b66a178d`, `results-browser.json` `b2a7714836292e82d5819a417048cf9c`, `results-bug836-crosscheck.json` `a112edf15973b9660bbde7b9fec846c1`, `results-cache.json` `9681d1eecba005f783d1cdc465ad72db`, `results-deploy-check.txt` `3538eb9a8d82e9096bc2d4343f15163f`, `results-static-check.json` `316e62ea90e4ba48de2f5091850e69d0`, `results-ui-fixtures.json` `b0751e2d42030d7a3c875b5ac99635f4`.

**Lượt retest vòng 10 (`1.11`):** **16 ảnh mới 100%** trong `docs/sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-28-r10/` (chụp từ baseline `c6d55568`, backend image `434312fe9ab4`, web image `498f3b72076d`, token `eaaea3ae5f4fdd25`, ngày 2026-12-28 20:18–20:29 +07; **16/16 md5 duy nhất; cross-dir md5 overlap 0** với 5271 ảnh PNG docs khác — đối chiếu cả JSON/TXT; nhúng đủ trong §4.22 Hình 271–286; kèm **9 JSON/TXT** trong cùng thư mục: `results-{api,browser,cache,static-check,backend,new-finding,bug836-crosscheck,ui-fixtures}.json` + `results-deploy-check.txt`, và manifest `results-evidence-md5.json` (tự loại chính nó, `count=25`, `uniqueMd5=25`, `dupWithin=0`, `crossDirOverlap=0`); **không chứa token/mật khẩu/JWT** — build token được mask `<build-token>` trong bản evidence JSON/TXT (token build ghi trong TR như tiền lệ r9); script `.tmp/qa-s14-r10/evidence-md5-r10.mjs`).

| Hình | File | Flow / mục | Viewport | md5 |
| :--- | :--- | :--- | :--- | :--- |
| 271 | `evidence/qa-2026-12-28-r10/r10-01-bug835-leads-mobile.png` | R-24 (BUG-835) — Leads mobile 390×844: h1 đủ "Khách hàng tiềm năng" 3 dòng 85×60, footer 725–835, overflow 0 | 390×844 | `08ee1463f0b84093ad933b2542be5bad` |
| 272 | `evidence/qa-2026-12-28-r10/r10-02-bug835-leads-desktop.png` | R-24 (BUG-835) — Leads desktop 1440×1000: h1 1 dòng 186×20, footer 929–987 | 1440×1000 | `e49bf2cd00184dbd75d4e7695ddc4648` |
| 273 | `evidence/qa-2026-12-28-r10/r10-03-bug835-leads-840x700.png` | R-24 (BUG-835) — Leads rail 840×700: h1 2 dòng 150×40, footer 645–687 | 840×700 | `3307b8cefb428f650ff81f7cb4b6590a` |
| 274 | `evidence/qa-2026-12-28-r10/r10-04-reg-crm-customers-mobile.png` | R-24 regression — CRM Customers mobile 390×844: h1 78×40, footer 725–835, touch 97/0 bad | 390×844 | `67cf302f2b3b787fbfc6e76d4f143fad` |
| 275 | `evidence/qa-2026-12-28-r10/r10-05-reg-crm-orders-desktop.png` | R-24 regression — CRM Orders desktop 1440×1000: h1 1, footer 929–987, overflow 0 | 1440×1000 | `b894612d50b26492919c604b279fadc4` |
| 276 | `evidence/qa-2026-12-28-r10/r10-06-reg-crm-receivables-mobile.png` | R-24 regression FAIL — CRM Receivables mobile 390×844: h1 dọc width 0/cao 260px 13 dòng, header 273px, footer 875–985 ngoài viewport 844 (đề xuất BUG-842 High) | 390×844 | `c7d74dd14715988f4c932d1b6da44e30` |
| 277 | `evidence/qa-2026-12-28-r10/r10-07-reg-inventory-stock-desktop.png` | R-24 regression — Inventory Stock desktop 1440×1000: h1 1, footer 929–987, overflow 0 | 1440×1000 | `e6d828ddbf07e68575291cce2960949a` |
| 278 | `evidence/qa-2026-12-28-r10/r10-08-reg-inventory-home-mobile.png` | R-24 regression — Inventory Home mobile 390×844: h1 93×40, overflow 0, touch 92/0 bad | 390×844 | `451d5a587462409cdf5da6c68d4acae9` |
| 279 | `evidence/qa-2026-12-28-r10/r10-09-reg-employee-desktop.png` | R-24 regression — Employee (shadow DOM) desktop 1440×1000: h1 #employee-screen-title "Nhân sự", 0 console | 1440×1000 | `8b2b4e53f58009f2a776bf8b13a50ccd` |
| 280 | `evidence/qa-2026-12-28-r10/r10-10-reg-employee-mobile.png` | R-24 regression — Employee (shadow DOM) mobile 390×844: h1 1, touch 3/0 bad, overflow 0 | 390×844 | `c76b81d50572c914f7efd1528b63932c` |
| 281 | `evidence/qa-2026-12-28-r10/r10-11-reg-core-modules-desktop.png` | R-24 regression — Core /settings/modules desktop 1440×1000: h1 1, overflow 0 | 1440×1000 | `8894e3efca0fd0c2447dd47078eb1bfc` |
| 282 | `evidence/qa-2026-12-28-r10/r10-12-reg-core-modules-mobile.png` | R-24 regression — Core /settings/modules mobile 390×844: h1 1, touch 66/0 bad, overflow 0 | 390×844 | `998467d86395f263016c9a0f2c17fe0a` |
| 283 | `evidence/qa-2026-12-28-r10/r10-13-reg-core-roles-utilities-desktop.png` | R-26 (BUG-837) — Core /settings/roles desktop 1440×1000: grid computed 260px 360px 524px, maxHeight 520px, CSS utilities | 1440×1000 | `9485768bfdfc40d7da5804a2f058204b` |
| 284 | `evidence/qa-2026-12-28-r10/r10-cache-01-fresh-receivables.png` | R-23/R-26 cache fresh — Receivables first open: parallel aging 200/200, rows 43, h1 1, overflow 0, 0 app console, token meta/styles ?v= | 1440×1000 | `1c1e1b38b9eabe2b957dd3b69c8659ff` |
| 285 | `evidence/qa-2026-12-28-r10/r10-cache-02-warm-receivables.png` | R-23/R-26 cache warm — Receivables reload: aging 200/200, footer visible, 0 console, events 1/account | 1440×1000 | `3899419a90b2a9cae2b4aed1621a4a7b` |
| 286 | `evidence/qa-2026-12-28-r10/r10-cache-03-persistent-contracts.png` | R-26 cache persistent — profile reopen /settings/apps/crm/contracts: visible, meta token, DCL 174ms, overflow 0, 0 console | 1440×1000 | `7def8e2551af80ec1e35c0d85049559a` |

**Lượt retest vòng 9 (`1.10`):** **28 ảnh mới 100%** trong `docs/sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-28-r9/` (chụp từ baseline `dbc7256b`, backend image `7658f25155ab`, web image `1980cdac4640`, token `c7c511cb9cb9192e`, ngày 2026-12-28 16:12–16:18 +07; **28/28 md5 duy nhất; cross-dir md5 overlap 0** với 5243 ảnh PNG docs khác; nhúng đủ trong §4.21 Hình 243–270; 7 JSON `results-{api,ir09,browser,static-check,cache,fixtures,evidence-md5}.json` trong cùng thư mục — không chứa token/mật khẩu/JWT; `results-evidence-md5.json` = danh sách md5 của 28 PNG, kiểm lại sau cùng khớp 28/28; script `.tmp/qa-s14-r9/evidence-md5.mjs`; ảnh `r9-21` được chụp lại với trạng thái warm r9 riêng sau khi lần đầu trùng md5 `r8-21`, xem §8).

| Hình | File | Flow / mục | Viewport | md5 |
| :--- | :--- | :--- | :--- | :--- |
| 243 | `evidence/qa-2026-12-28-r9/r9-01-admin-workflow-inbox-all-desktop.png` | R-20 | 1440×1000 | `bae1fc18fd4279ed679132035486d879` |
| 244 | `evidence/qa-2026-12-28-r9/r9-02-admin-workflow-inbox-all-mobile.png` | R-20 | 390×844 | `d088f70cff0f66b9b16d7978813f25e8` |
| 245 | `evidence/qa-2026-12-28-r9/r9-03-crmadmin-workflow-inbox-mobile.png` | R-20 | 390×844 | `2fe1afcf70413cb2c0cadc08eb8b03b5` |
| 246 | `evidence/qa-2026-12-28-r9/r9-04-crmadmin-workflow-inbox-desktop.png` | R-20 | 1440×1000 | `35ee46f46f7e6eb3f1dc8ba40cbc6139` |
| 247 | `evidence/qa-2026-12-28-r9/r9-05-crmadmin-workflow-task-drawer-desktop.png` | R-20 | 1440×1000 | `afe27b005f402c449111e5909cf1ccdd` |
| 248 | `evidence/qa-2026-12-28-r9/r9-06-crmadmin-workflow-inbox-after-approve-desktop.png` | R-20 | 1440×1000 | `3cc6919d53f7359e148f598246d3a97f` |
| 249 | `evidence/qa-2026-12-28-r9/r9-07-cfo-workflow-inbox-desktop.png` | R-20 | 1440×1000 | `2531111b7f2c090f3ed757091a5a7194` |
| 250 | `evidence/qa-2026-12-28-r9/r9-08-cfo-workflow-task-drawer-desktop.png` | R-20 | 1440×1000 | `57937de05ce02bdea516f3c9849f5a12` |
| 251 | `evidence/qa-2026-12-28-r9/r9-09-cfo-workflow-inbox-after-approve-desktop.png` | R-20 | 1440×1000 | `2f9638b10413c1df1435b48a3aa16dda` |
| 252 | `evidence/qa-2026-12-28-r9/r9-10-cfo-workflow-inbox-mobile.png` | R-20 | 390×844 | `fbc681e836b340665e30ec9ec7e8131e` |
| 253 | `evidence/qa-2026-12-28-r9/r9-11-cfo-workflow-task-drawer-mobile.png` | R-20 | 390×844 | `3b91485de276abb093de5088d68f02b2` |
| 254 | `evidence/qa-2026-12-28-r9/r9-12-cfo-workflow-inbox-after-approve-mobile.png` | R-20 | 390×844 | `84137ee504a69cfd6013c68963c7b1fa` |
| 255 | `evidence/qa-2026-12-28-r9/r9-13-cfo-order-approval-pending-desktop.png` | R-20 | 1440×1000 | `fede9869179e2f224b3ee1191498969e` |
| 256 | `evidence/qa-2026-12-28-r9/r9-14-cfo-order-approved-desktop.png` | R-20 | 1440×1000 | `e8842605cc7934e27b0ab1716fa62468` |
| 257 | `evidence/qa-2026-12-28-r9/r9-15-cfo-order-rejected-desktop.png` | R-20 | 1440×1000 | `db4899bcebf2df4eaf356643522e0b3d` |
| 258 | `evidence/qa-2026-12-28-r9/r9-16-regression-admin-orders-desktop.png` | R-20 | 1440×1000 | `e9faf637605938f469dde933ca9d4c31` |
| 259 | `evidence/qa-2026-12-28-r9/r9-17-i18n-vi-scope-forbidden-mock.png` | R-20 | 1440×1000 | `fbb0b4798a0eb33185f174dca304bac3` |
| 260 | `evidence/qa-2026-12-28-r9/r9-18-i18n-en-actor-mismatch-mock.png` | R-20 | 1440×1000 | `ba14caa65a36c57d57dbe947b69a45d5` |
| 261 | `evidence/qa-2026-12-28-r9/r9-19-i18n-scope-forbidden-fallback-mock.png` | R-20 | 1440×1000 | `a60288ee26a6e5181a3bf0a6894bdf0e` |
| 262 | `evidence/qa-2026-12-28-r9/r9-20-cache-fresh-customers.png` | R-20 | 1440×1000 | `871821a9ab52d33dabca5eceaa2b7c93` |
| 263 | `evidence/qa-2026-12-28-r9/r9-21-cache-warm-workflow.png` | R-20 | 1440×1000 | `1e5215776a054d70aaac54d740eed1c3` |
| 264 | `evidence/qa-2026-12-28-r9/r9-22-cache-persistent-workflow-all.png` | R-20 | 1440×1000 | `9c2a685c0fbbf007fd8ee44786f635c3` |
| 265 | `evidence/qa-2026-12-28-r9/r9-23-i18n-en-scope-forbidden-mock.png` | R-20 | 1440×1000 | `9d2cba9e582a0485d548cf68f4590f7d` |
| 266 | `evidence/qa-2026-12-28-r9/r9-24-scope-forbidden-fallback-mobile.png` | R-20 | 390×844 | `61fa98584274771d57930533b1c4b164` |
| 267 | `evidence/qa-2026-12-28-r9/r9-25-real-api-403-scope-forbidden-desktop.png` | R-20 | 1440×1000 | `05a616ddfb178b4fb4f58d75ed9f4394` |
| 268 | `evidence/qa-2026-12-28-r9/r9-26-scope-forbidden-fallback-mobile-closed.png` | R-20 | 390×844 | `e6535041301bdc619740096625f477b3` |
| 269 | `evidence/qa-2026-12-28-r9/r9-27-bug840-success-banner-en-mock-desktop.png` | R-20 | 1440×1000 | `b55ef2e661c2b4e2f26009aa5416171c` |
| 270 | `evidence/qa-2026-12-28-r9/r9-28-real-api-403-scope-forbidden-mobile.png` | R-20 | 390×844 | `ee4737d42556e9ee2a9ee6c48dba7acd` |

**Lượt retest vòng 8 (`1.9`):** **28 ảnh mới 100%** trong `docs/sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-28-r8/` (chụp từ baseline `a4a98b5f`, backend image `15de0cfab7e3`, web image `100523df1343`, token `c7c511cb9cb9192e`, ngày 2026-12-28 14:20–14:27 +07; **28/28 md5 duy nhất; cross-dir md5 overlap 0** với 5215 ảnh PNG docs khác; nhúng đủ trong §4.20 Hình 215–242; 7 JSON `results-{api,browser,fixtures,cache,static-check,evidence-md5,recapture-r8-03}.json` trong cùng thư mục — không chứa token/mật khẩu/JWT; `results-evidence-md5.json` = danh sách md5 của 28 PNG, kiểm lại sau cùng khớp 28/28; script `.tmp/qa-s14-r8/evidence-md5.mjs`).

| Hình | File | Flow / mục | Viewport | md5 |
| :--- | :--- | :--- | :--- | :--- |
| 215 | `evidence/qa-2026-12-28-r8/r8-01-admin-workflow-inbox-all-desktop.png` | R-17 | 1440×1000 | `886d6974955b4b7e1f64b14c3e244053` |
| 216 | `evidence/qa-2026-12-28-r8/r8-02-admin-workflow-inbox-all-mobile.png` | R-17 | 390×844 | `832133f6bfefe6a70836e99624c5b4ba` |
| 217 | `evidence/qa-2026-12-28-r8/r8-03-crmadmin-workflow-inbox-mobile.png` | R-17 | 390×844 | `8c88563c5e7faab438ac2694c93d1fca` |
| 218 | `evidence/qa-2026-12-28-r8/r8-04-crmadmin-workflow-inbox-desktop.png` | R-17 | 1440×1000 | `164b8df6fde35fce5d1dc30efd226343` |
| 219 | `evidence/qa-2026-12-28-r8/r8-05-crmadmin-workflow-task-drawer-desktop.png` | R-17 | 1440×1000 | `ac4c5c57f752ae943dc01de26dd34611` |
| 220 | `evidence/qa-2026-12-28-r8/r8-06-crmadmin-workflow-inbox-after-approve-desktop.png` | R-16/R-17 | 1440×1000 | `c7debd44f61611170e13b9d29fd9ac6a` |
| 221 | `evidence/qa-2026-12-28-r8/r8-07-cfo-workflow-inbox-desktop.png` | R-17 | 1440×1000 | `35d19604e2fb60d82cea63e9ca817001` |
| 222 | `evidence/qa-2026-12-28-r8/r8-08-cfo-workflow-task-drawer-desktop.png` | R-17 | 1440×1000 | `1f68555977f773049dee1b2f73b77213` |
| 223 | `evidence/qa-2026-12-28-r8/r8-09-cfo-workflow-inbox-after-approve-desktop.png` | R-16/R-17 | 1440×1000 | `c103873ddc777c0a00a1fb07e1ab2f68` |
| 224 | `evidence/qa-2026-12-28-r8/r8-10-cfo-workflow-inbox-mobile.png` | R-17 | 390×844 | `6228e938b1559355839102409d25d96c` |
| 225 | `evidence/qa-2026-12-28-r8/r8-11-cfo-workflow-task-drawer-mobile.png` | R-17 | 390×844 | `d2a7360c0ed1837fde4fd353ddca3827` |
| 226 | `evidence/qa-2026-12-28-r8/r8-12-cfo-workflow-inbox-after-approve-mobile.png` | R-16/R-17 | 390×844 | `52e66818ce409b9cc6e7959706b16bd6` |
| 227 | `evidence/qa-2026-12-28-r8/r8-13-cfo-order-approval-pending-desktop.png` | R-17 | 1440×1000 | `2451b84195a07940b86f1d10d96a037b` |
| 228 | `evidence/qa-2026-12-28-r8/r8-14-cfo-order-approved-desktop.png` | R-17 | 1440×1000 | `93584eee7522da854f5f554561a65eb0` |
| 229 | `evidence/qa-2026-12-28-r8/r8-15-cfo-order-rejected-desktop.png` | R-17 | 1440×1000 | `bdbef62a8b18f8e6238b8ef47b9060da` |
| 230 | `evidence/qa-2026-12-28-r8/r8-16-regression-admin-orders-desktop.png` | R-17 | 1440×1000 | `227a5780e48ecd6718d1088134fed169` |
| 231 | `evidence/qa-2026-12-28-r8/r8-17-i18n-vi-scope-forbidden-mock.png` | R-16 | 1440×1000 | `9892776b63368746c395b54fe3b54ae3` |
| 232 | `evidence/qa-2026-12-28-r8/r8-18-i18n-en-actor-mismatch-mock.png` | R-16 | 1440×1000 | `8ec926b577e100403947f1770eef6f71` |
| 233 | `evidence/qa-2026-12-28-r8/r8-19-i18n-scope-forbidden-fallback-mock.png` | R-16 | 1440×1000 | `95e69e276dfbd6d055fe07312587db87` |
| 234 | `evidence/qa-2026-12-28-r8/r8-20-cache-fresh-customers.png` | R-17 | 1440×1000 | `d0354a8bc1a252094a30e44da6a7b55e` |
| 235 | `evidence/qa-2026-12-28-r8/r8-21-cache-warm-workflow.png` | R-17 | 1440×1000 | `fcd3ec3ef35ca210ee501af579b3745b` |
| 236 | `evidence/qa-2026-12-28-r8/r8-22-cache-persistent-workflow-all.png` | R-17 | 1440×1000 | `b9a143ba96ded4e02b29a774447200e9` |
| 237 | `evidence/qa-2026-12-28-r8/r8-23-i18n-en-scope-forbidden-mock.png` | R-16 | 1440×1000 | `653ec8cacd790091bbd54207e41531bd` |
| 238 | `evidence/qa-2026-12-28-r8/r8-24-scope-forbidden-fallback-mobile.png` | R-16 | 390×844 | `8b0e85040dfd42f0585310a6019f9fac` |
| 239 | `evidence/qa-2026-12-28-r8/r8-25-real-api-403-scope-forbidden-desktop.png` | R-16 | 1440×1000 | `46846e503da9833f90644d54adc47731` |
| 240 | `evidence/qa-2026-12-28-r8/r8-26-scope-forbidden-fallback-mobile-closed.png` | R-16 | 390×844 | `081f348f1d9a8ddbeb60e9ad909573ab` |
| 241 | `evidence/qa-2026-12-28-r8/r8-27-bug840-success-banner-en-mock-desktop.png` | R-16 | 1440×1000 | `6a1c28b090b5cd29bb0351fd2acede70` |
| 242 | `evidence/qa-2026-12-28-r8/r8-28-real-api-403-scope-forbidden-mobile.png` | R-16 | 390×844 | `9aca2c0079ffb717bb963d92f6feafc5` |

**Lượt retest vòng 7 (`1.8`):** **25 ảnh mới 100%** trong `docs/sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-28-r7/` (chụp từ baseline `1a831c67`, backend image `801d7391a029`, web image `2c16545223f1`, token `c7c511cb9cb9192e`, ngày 2026-12-28 12:50–13:01 +07; **25/25 md5 duy nhất; cross-dir md5 overlap 0** với 5190 ảnh PNG docs khác; nhúng đủ trong §4.19 Hình 190–214; 6 JSON `results-{api,browser,fixtures,cache,static-check,evidence-md5}.json` trong cùng thư mục — không chứa token/mật khẩu/JWT; `results-evidence-md5.json` = danh sách md5 của 25 PNG, kiểm lại sau cùng khớp 25/25; script `.tmp/qa-s14-r7/evidence-md5.mjs`).

| Hình | File | Flow / mục | Viewport | md5 |
| :--- | :--- | :--- | :--- | :--- |
| 190 | `evidence/qa-2026-12-28-r7/r7-01-admin-workflow-inbox-all-desktop.png` | R-14/R-15 | 1440×1000 | `51996c39d12644557b79d2c4a9eeb672` |
| 191 | `evidence/qa-2026-12-28-r7/r7-02-admin-workflow-inbox-all-mobile.png` | R-14/R-15 | 390×844 | `53569793d484a8e570932ab5fa6ba3fd` |
| 192 | `evidence/qa-2026-12-28-r7/r7-03-crmadmin-workflow-inbox-mobile.png` | R-14 | 390×844 | `043bb40311310e7578fdd77d1965ab28` |
| 193 | `evidence/qa-2026-12-28-r7/r7-04-crmadmin-workflow-inbox-desktop.png` | R-14 | 1440×1000 | `058c7a16d9c0717fdf13440af8e93dab` |
| 194 | `evidence/qa-2026-12-28-r7/r7-05-crmadmin-workflow-task-drawer-desktop.png` | R-14 | 1440×1000 | `8ba969dac1d73d6d89b91dd3fb56a7eb` |
| 195 | `evidence/qa-2026-12-28-r7/r7-06-crmadmin-workflow-inbox-after-approve-desktop.png` | R-14 | 1440×1000 | `0d9decb498b1b57c0d25ceaf2bb1b194` |
| 196 | `evidence/qa-2026-12-28-r7/r7-07-cfo-workflow-inbox-desktop.png` | R-14 | 1440×1000 | `104c6971e8a302cb9b0c5bd4c3eda26d` |
| 197 | `evidence/qa-2026-12-28-r7/r7-08-cfo-workflow-task-drawer-desktop.png` | R-14 | 1440×1000 | `0c86f77ff51abc6f9765bdaa6e7714fc` |
| 198 | `evidence/qa-2026-12-28-r7/r7-09-cfo-workflow-inbox-after-approve-desktop.png` | R-14 | 1440×1000 | `f0d938127b1a43b00f1c731a41430716` |
| 199 | `evidence/qa-2026-12-28-r7/r7-10-cfo-workflow-inbox-mobile.png` | R-14 | 390×844 | `4e31739ad47271472172272c647ca757` |
| 200 | `evidence/qa-2026-12-28-r7/r7-11-cfo-workflow-task-drawer-mobile.png` | R-14 | 390×844 | `dd38bf76a6d640b2280307d03b3341f5` |
| 201 | `evidence/qa-2026-12-28-r7/r7-12-cfo-workflow-inbox-after-approve-mobile.png` | R-14 | 390×844 | `59d103ec4a921f4bf179780c359c3373` |
| 202 | `evidence/qa-2026-12-28-r7/r7-13-cfo-order-approval-pending-desktop.png` | R-14 | 1440×1000 | `1924ad90737bc87bd17eb3434db8c5d2` |
| 203 | `evidence/qa-2026-12-28-r7/r7-14-cfo-order-approved-desktop.png` | R-14 | 1440×1000 | `aaa627a16f3f9087fb25b7a0667e9f44` |
| 204 | `evidence/qa-2026-12-28-r7/r7-15-cfo-order-rejected-desktop.png` | R-14 | 1440×1000 | `5acc4cc65eeee9289c3b22c68b5916ce` |
| 205 | `evidence/qa-2026-12-28-r7/r7-16-regression-admin-orders-desktop.png` | R-14/R-15 | 1440×1000 | `dc05d2c50da3d4a94753490b81da069d` |
| 206 | `evidence/qa-2026-12-28-r7/r7-17-i18n-vi-scope-forbidden-mock.png` | R-14 | 1440×1000 | `6ee3d8e61499db91289c062e289bc658` |
| 207 | `evidence/qa-2026-12-28-r7/r7-18-i18n-en-actor-mismatch-mock.png` | R-14 | 1440×1000 | `c7a1acb5bd74aed16ddfc89888a939c9` |
| 208 | `evidence/qa-2026-12-28-r7/r7-19-i18n-scope-forbidden-fallback-mock.png` | R-14 | 1440×1000 | `c33ec2e41b1a4bd3afa32d793da67e2c` |
| 209 | `evidence/qa-2026-12-28-r7/r7-20-cache-fresh-customers.png` | R-15 | 1440×1000 | `e4223333eba133c84c34d0c9ac60af72` |
| 210 | `evidence/qa-2026-12-28-r7/r7-21-cache-warm-workflow.png` | R-15 | 1440×1000 | `fde528ae28b8efb561a543b499b3c27f` |
| 211 | `evidence/qa-2026-12-28-r7/r7-22-cache-persistent-workflow-all.png` | R-15 | 1440×1000 | `f21918e8899305c2620cb8fcab4d98c4` |
| 212 | `evidence/qa-2026-12-28-r7/r7-23-i18n-en-scope-forbidden-mock.png` | R-14 | 1440×1000 | `35141de75a69e74cdc458643d1e675ef` |
| 213 | `evidence/qa-2026-12-28-r7/r7-24-scope-forbidden-fallback-mobile.png` | R-14 (BUG-840) | 390×844 | `66619784285ad8971ed4f10a6f3a1412` |
| 214 | `evidence/qa-2026-12-28-r7/r7-25-real-api-403-scope-forbidden-desktop.png` | R-14 | 1440×1000 | `9ae33c88f5dd16b95bf92c8c4e8dd22b` |

**Lượt retest vòng 5 (`1.5`):** **37 ảnh mới 100%** trong `docs/sprints/sprint_14_plugin_crm/08_testing/evidence/qa-2026-12-23-r5/` (chụp từ baseline `71fb4c78`, web image `a11a8a7c188c`, backend `552c856d2e11`, ngày 2026-12-23 13:39–13:54 +07, viewport full-page=false; **37/37 md5 duy nhất; cross-dir md5 overlap 0** so với 5131 ảnh PNG khác trong `docs/` — đối chiếu `.tmp/qa-s14-r5/evidence-md5.json`); tất cả đã nhúng trong §4.17 (Hình 131–167). **Tái kiểm 1.6 (2026-12-28):** QA kiểm lại bằng md5 — 37 ảnh, 37/37 md5 duy nhất, 37/37 được tham chiếu trong TR (0 thiếu/0 thừa), cross-dir md5 overlap 0 với 5131 ảnh PNG khác trong `docs/`, 37/37 md5 bảng §7 khớp file thật; baseline tree `82a09249` == `71fb4c78` == `fcd2ad9b…`.

| Hình | File | Flow / mục | Viewport | md5 |
| :--- | :--- | :--- | :--- | :--- |
| 131 | `evidence/qa-2026-12-23-r5/r5-01-cfo-workflow-inbox-credit-limit-desktop.png` | R-07 | 1440×1000 | `1cbaf15cbb05eb15d9cc1cdb0a8aa16e` |
| 132 | `evidence/qa-2026-12-23-r5/r5-02-cfo-workflow-task-drawer-credit-limit-desktop.png` | R-07 | 1440×1000 | `f6b768e844980de7c3e11f525453afba` |
| 133 | `evidence/qa-2026-12-23-r5/r5-03-cfo-workflow-inbox-after-credit-limit-approve-desktop.png` | R-07 | 1440×1000 | `23fe39fab1fc8ceb1e54b5c3520fb2e5` |
| 134 | `evidence/qa-2026-12-23-r5/r5-04-cfo-workflow-task-reject-validation-desktop.png` | R-07 | 1440×1000 | `621e37fd4a59975196f8da552ccf050f` |
| 135 | `evidence/qa-2026-12-23-r5/r5-05-cfo-workflow-inbox-after-credit-limit-reject-desktop.png` | R-07 | 1440×1000 | `68170ac0944c5ce6f736c35f2969d0d3` |
| 136 | `evidence/qa-2026-12-23-r5/r5-06-crmadmin-workflow-inbox-merge-desktop.png` | R-07 | 1440×1000 | `47fb6156ca861a34a2dba442e3475155` |
| 137 | `evidence/qa-2026-12-23-r5/r5-07-crmadmin-workflow-task-drawer-merge-desktop.png` | R-07 | 1440×1000 | `15231693026662586a6fe5fc3131c345` |
| 138 | `evidence/qa-2026-12-23-r5/r5-08-crmadmin-workflow-inbox-after-merge-approve-desktop.png` | R-07 | 1440×1000 | `0696cf0c2d7921ae84b1bdb0456f7954` |
| 139 | `evidence/qa-2026-12-23-r5/r5-09-mobile-cfo-workflow-inbox-credit-limit.png` | R-07 | 390×844 | `b4b62391ed90bf1c647d3ccdb5b38416` |
| 140 | `evidence/qa-2026-12-23-r5/r5-10-mobile-cfo-nav-role-badge-en.png` | R-07 | 390×844 | `009a36abb2c3a5aeb718a057556bdea2` |
| 141 | `evidence/qa-2026-12-23-r5/r5-11-mobile-cfo-workflow-task-drawer-credit-limit.png` | R-07 | 390×844 | `0b84e2dc2c2c352d47c17e50766f8b34` |
| 142 | `evidence/qa-2026-12-23-r5/r5-12-mobile-cfo-workflow-inbox-after-credit-limit-approve.png` | R-07 | 390×844 | `19f60de5c2d76f9aedaba447d2f09e2f` |
| 143 | `evidence/qa-2026-12-23-r5/r5-13-mobile-crmadmin-workflow-inbox-merge.png` | R-07 | 390×844 | `19644936c13f7c5392eebea41b1d4f64` |
| 144 | `evidence/qa-2026-12-23-r5/r5-14-mobile-crmadmin-nav-role-badge-en.png` | R-07 | 390×844 | `733e01d8dbfded6742c33f1632daeb4e` |
| 145 | `evidence/qa-2026-12-23-r5/r5-15-mobile-crmadmin-workflow-task-drawer-merge.png` | R-07 | 390×844 | `c310206f8f8fecb7d64d566587815df8` |
| 146 | `evidence/qa-2026-12-23-r5/r5-16-mobile-crmadmin-workflow-inbox-after-merge-reject.png` | R-07 | 390×844 | `30f87dab7a07bbbcaf238a77a6c62352` |
| 147 | `evidence/qa-2026-12-23-r5/r5-17-branchmgr-topbar-role-vi-desktop.png` | R-08 | 1440×1000 | `6aa9c842e0f7773964b125f0842dd972` |
| 148 | `evidence/qa-2026-12-23-r5/r5-18-ar-accountant-topbar-role-vi-desktop.png` | R-08 | 1440×1000 | `87ee617f8bd676a6576e9e667e373137` |
| 149 | `evidence/qa-2026-12-23-r5/r5-19-crmadmin-topbar-role-en-desktop.png` | R-08 | 1440×1000 | `383c7621d666c8189bbae249e45a6ad8` |
| 150 | `evidence/qa-2026-12-23-r5/r5-20-admin-workflow-inbox-5tabs-desktop.png` | R-08 | 1440×1000 | `2a94538819dafcab2b0891a486495a76` |
| 151 | `evidence/qa-2026-12-23-r5/r5-21-admin-workflow-flows-desktop.png` | R-08 | 1440×1000 | `3193267ae111908cb388ec6d4f44da46` |
| 152 | `evidence/qa-2026-12-23-r5/r5-22-admin-workflow-runs-desktop.png` | R-08 | 1440×1000 | `5575daa4b5d08df6f5c0174c7cede9f3` |
| 153 | `evidence/qa-2026-12-23-r5/r5-23-admin-workflow-builder-desktop.png` | R-08 | 1440×1000 | `6d40bba7ca7ef5743ade97d9342da67f` |
| 154 | `evidence/qa-2026-12-23-r5/r5-24-admin-workflow-reports-desktop.png` | R-08 | 1440×1000 | `2ca7fc71cf7c075be0a12d8a8f9edf50` |
| 155 | `evidence/qa-2026-12-23-r5/r5-25-cfo-order-pending-approval-desktop.png` | R-09 | 1440×1000 | `73a9ed3c81cd7e0b2882ddb7a521b4c0` |
| 156 | `evidence/qa-2026-12-23-r5/r5-26-cfo-order-approved-desktop.png` | R-09 | 1440×1000 | `4d5133faabfec5b36b5a82982d5f8dcf` |
| 157 | `evidence/qa-2026-12-23-r5/r5-27-cfo-contract-pending-desktop.png` | R-09 | 1440×1000 | `bf60c3bd9721a5bfc4fef9e1c0b8c03a` |
| 158 | `evidence/qa-2026-12-23-r5/r5-28-cfo-contract-approved-desktop.png` | R-09 | 1440×1000 | `4c1cd05543af8e2e8eb7ecca515564bd` |
| 159 | `evidence/qa-2026-12-23-r5/r5-29-branchmgr-rma-pending-desktop.png` | R-09 | 1440×1000 | `98f39892dfa08d00e777019628f9c732` |
| 160 | `evidence/qa-2026-12-23-r5/r5-30-branchmgr-rma-approved-desktop.png` | R-09 | 1440×1000 | `28aaeb5278a017815fcdc01b9ad9b331` |
| 161 | `evidence/qa-2026-12-23-r5/r5-31-admin-leads-size20-desktop.png` | R-09 | 1440×1000 | `87440727f192010f4e787908ac08be93` |
| 162 | `evidence/qa-2026-12-23-r5/r5-32-admin-customer360-a3-overview-desktop.png` | R-09 | 1440×1000 | `5da7f86555ac6e1133c977a0b18a6c23` |
| 163 | `evidence/qa-2026-12-23-r5/r5-33-auditor-leads-status-new-desktop.png` | R-09 | 1440×1000 | `e5c2bbd1069aadfc1253b6919c076123` |
| 164 | `evidence/qa-2026-12-23-r5/r5-34-mobile-leads-status-new-size20.png` | R-09 | 390×844 | `d7d7ca2c9d9a436e805bd8920de7298b` |
| 165 | `evidence/qa-2026-12-23-r5/r5-35-cache-fresh-contracts.png` | R-09 | 1440×1000 | `9f7a2cb295477c850d56ecace5a44169` |
| 166 | `evidence/qa-2026-12-23-r5/r5-36-cache-warm-orders.png` | R-09 | 1440×1000 | `c6259b7f5f30ce94feb4ea9b15d0138b` |
| 167 | `evidence/qa-2026-12-23-r5/r5-37-cache-persistent-orders-size20.png` | R-09 | 1440×1000 | `4989c2aa5c8448c96e25eb4b8ca4cbad` |

**Lịch sử 1.4 — 30 ảnh trong `qa-2026-12-23-r4/` (30/30 md5 duy nhất, cross-dir overlap 0 tại thời điểm 1.4; nhúng §4.16 Hình 101–130):**

| Hình | File | Flow / mục | Viewport | md5 |
| :--- | :--- | :--- | :--- | :--- |
| 101 | `evidence/qa-2026-12-23-r4/r4-01-cfo-order-pending-approval-desktop.png` | R-04 | 1440×1000 | `ad77c85b7648e557f3b00aba536a9f55` |
| 102 | `evidence/qa-2026-12-23-r4/r4-02-cfo-order-approved-final-desktop.png` | R-04 | 1440×1000 | `f9cf5c67f7b89e46b3f0458e97bcb5c9` |
| 103 | `evidence/qa-2026-12-23-r4/r4-03-mobile-cfo-order-pending-approval.png` | R-04 | 390×844 | `f23607fbccca6ff63d4b3ac8ffdc2c64` |
| 104 | `evidence/qa-2026-12-23-r4/r4-04-mobile-cfo-order-approved-final.png` | R-04 | 390×844 | `8e0ea6a61d0ba802452109abece6004c` |
| 105 | `evidence/qa-2026-12-23-r4/r4-05-cfo-order-rejected-draft-desktop.png` | R-04 | 1440×1000 | `882703f3121eb4c6a574cb3f63f5398a` |
| 106 | `evidence/qa-2026-12-23-r4/r4-06-cfo-workflow-inbox-credit-limit.png` | R-04 (OBS-01) | 1440×1000 | `6630ed6ce831f59430e17b9e1b7f51c5` |
| 107 | `evidence/qa-2026-12-23-r4/r4-07-cfo-workflow-task-drawer-credit-limit.png` | R-04 | 1440×1000 | `5fca68151be84ddd535f0f35d8172f18` |
| 108 | `evidence/qa-2026-12-23-r4/r4-08-cfo-workflow-inbox-after-credit-limit.png` | R-04 | 1440×1000 | `68be22ca8d440aaa0cafa3033e050ae7` |
| 109 | `evidence/qa-2026-12-23-r4/r4-09-crmadmin-workflow-inbox-merge.png` | R-04 (OBS-01/02) | 1440×1000 | `b6294e6e6c361875e051ef27039621ac` |
| 110 | `evidence/qa-2026-12-23-r4/r4-10-crmadmin-workflow-task-drawer-merge.png` | R-04 | 1440×1000 | `60f134748f88859c03711b234756e8b6` |
| 111 | `evidence/qa-2026-12-23-r4/r4-11-crmadmin-workflow-inbox-after-merge.png` | R-04 | 1440×1000 | `e4adece15a717270bdbcce5e0bb5bb42` |
| 112 | `evidence/qa-2026-12-23-r4/r4-12-cfo-contract-pending-desktop.png` | R-05 | 1440×1000 | `a2236635b4a8eaa44178a4ab8412e11a` |
| 113 | `evidence/qa-2026-12-23-r4/r4-12-cfo-contract-pending-mobile.png` | R-05 | 390×844 | `8d0256b694322933fe0171ffe85a8877` |
| 114 | `evidence/qa-2026-12-23-r4/r4-13-cfo-contract-approval-dialog-desktop.png` | R-05 | 1440×1000 | `550c2ee05c6bc0290110868066ee8087` |
| 115 | `evidence/qa-2026-12-23-r4/r4-13-cfo-contract-approval-dialog-mobile.png` | R-05 | 390×844 | `0da1898b0e6ed9a993a07fda801d69aa` |
| 116 | `evidence/qa-2026-12-23-r4/r4-14-cfo-contract-approved-desktop.png` | R-05 | 1440×1000 | `3e61ec988ed0838b02fdd8e2c5e3f39f` |
| 117 | `evidence/qa-2026-12-23-r4/r4-14-cfo-contract-approved-mobile.png` | R-05 | 390×844 | `80473feda299c0b50aef36975306b441` |
| 118 | `evidence/qa-2026-12-23-r4/r4-15-branchmgr-rma-pending-desktop.png` | R-05 | 1440×1000 | `0a2369ebe4f77c818b6bf360ee5dfc6b` |
| 119 | `evidence/qa-2026-12-23-r4/r4-15-branchmgr-rma-pending-mobile.png` | R-05 | 390×844 | `150013b1083e55088f021a97db53df87` |
| 120 | `evidence/qa-2026-12-23-r4/r4-16-branchmgr-rma-approval-dialog-desktop.png` | R-05 | 1440×1000 | `89650e32d85fc93d430531b8314fd756` |
| 121 | `evidence/qa-2026-12-23-r4/r4-16-branchmgr-rma-approval-dialog-mobile.png` | R-05 | 390×844 | `fdd315e434534441204deea18f77ba7d` |
| 122 | `evidence/qa-2026-12-23-r4/r4-17-branchmgr-rma-approved-desktop.png` | R-05 | 1440×1000 | `1e31cd4bcae2b511722f630ce47321e1` |
| 123 | `evidence/qa-2026-12-23-r4/r4-17-branchmgr-rma-approved-mobile.png` | R-05 | 390×844 | `de8ca9bd69aaed63bfff6758d890c6ec` |
| 124 | `evidence/qa-2026-12-23-r4/r4-18-admin-leads-regression.png` | R-06 | 1440×1000 | `15cbf82b42d96459fba5d0ca51f5c563` |
| 125 | `evidence/qa-2026-12-23-r4/r4-19-admin-customer360-regression.png` | R-06 | 1440×1000 | `13525a23f0c2a4ef728163172b963af1` |
| 126 | `evidence/qa-2026-12-23-r4/r4-20-auditor-leads-readonly.png` | R-06 | 1440×1000 | `8435e577683afd4b842d90626e354e2c` |
| 127 | `evidence/qa-2026-12-23-r4/r4-21-mobile-leads-regression.png` | R-06 | 390×844 | `081c64b60bebf3da38b8055c570d82cd` |
| 128 | `evidence/qa-2026-12-23-r4/r4-22-cache-fresh-home.png` | R-06 (cache) | 1440×1000 | `1c10d12db331683683b65c1e4341406a` |
| 129 | `evidence/qa-2026-12-23-r4/r4-23-cache-warm-activities.png` | R-06 (cache) | 1440×1000 | `a7370fa848d05d5d7eb5d6effb471bcf` |
| 130 | `evidence/qa-2026-12-23-r4/r4-24-cache-persistent-contacts.png` | R-06 (cache) | 1440×1000 | `d3211a5366cec301287744de0e0225fc` |

**Lịch sử 1.3 — 20 ảnh trong `qa-2026-12-23-r3/` (20/20 md5 duy nhất, cross-dir overlap 0 tại thời điểm 1.3; nhúng §4.15 Hình 81–100):**

| Hình | File | Flow / mục | Viewport | md5 |
| :--- | :--- | :--- | :--- | :--- |
| 81 | `evidence/qa-2026-12-23-r3/r3-01-branchmgr-audit-diff-in-scope.png` | R-01 | 1440×1000 | `cf9b4a93723398e6c48d18fe183bc375` |
| 82 | `evidence/qa-2026-12-23-r3/r3-02-branchmgr-audit-lineage.png` | R-01 | 1440×1000 | `c6cfe383865f0cba2f421e153c2615a2` |
| 83 | `evidence/qa-2026-12-23-r3/r3-03-branchmgr-audit-export-ready.png` | R-01 | 1440×1000 | `8c6020208f130e1e0182f0e58f330f88` |
| 84 | `evidence/qa-2026-12-23-r3/r3-04-auditor-audit-hcm-all.png` | R-01 | 1440×1000 | `cdf380fb7b892cdb939a692f61a9663d` |
| 85 | `evidence/qa-2026-12-23-r3/r3-05-auditor-audit-export-hcm.png` | R-01 | 1440×1000 | `a3452ae491552c80604a4905bddaca71` |
| 86 | `evidence/qa-2026-12-23-r3/r3-06-cfo-contract-pending.png` | R-02 | 1440×1000 | `dd18c21a02f08c7bc6f44cd8820e0891` |
| 87 | `evidence/qa-2026-12-23-r3/r3-07-cfo-contract-ui-approval-unavailable.png` | R-02 (Finding B) | 1440×1000 | `48777fb542b4d355b6151c3669da4034` |
| 88 | `evidence/qa-2026-12-23-r3/r3-08-cfo-contract-approved-api.png` | R-02 | 1440×1000 | `f9e62d2dd3e3011a139e4487c8ce32c7` |
| 89 | `evidence/qa-2026-12-23-r3/r3-09-branchmgr-rma-pending.png` | R-02 | 1440×1000 | `9e891b745d0478a6cc40cf167d5566b6` |
| 90 | `evidence/qa-2026-12-23-r3/r3-10-branchmgr-rma-ui-approval-unavailable.png` | R-02 (Finding B) | 1440×1000 | `d7860f9bbeafd6cc101a8afe215c0ff7` |
| 91 | `evidence/qa-2026-12-23-r3/r3-11-branchmgr-rma-approved-api.png` | R-02 | 1440×1000 | `dc9fec6fb5fdc645b2f1fde4c9231fc8` |
| 92 | `evidence/qa-2026-12-23-r3/r3-12-salesmgr-quotation-pending.png` | R-02 | 1440×1000 | `57bccf081df4e029828f35f9174b996a` |
| 93 | `evidence/qa-2026-12-23-r3/r3-13-salesmgr-quotation-approved.png` | R-02 | 1440×1000 | `0c218a5f5c3ee49b692faf58b07b26b5` |
| 94 | `evidence/qa-2026-12-23-r3/r3-14-mobile-salesmgr-quotation-pending.png` | R-02 | 390×844 | `56b5bace4e9781ee9fed6076f5e915d5` |
| 95 | `evidence/qa-2026-12-23-r3/r3-15-mobile-salesmgr-quotation-approved.png` | R-02 | 390×844 | `259163519fdc46277db839a27e7a4b0a` |
| 96 | `evidence/qa-2026-12-23-r3/r3-20-order-credit-override-pending-no-approval.png` | R-02 (Finding A) | 1440×1000 | `daa7f539abe225c3c32b0bd5504ecc2d` |
| 97 | `evidence/qa-2026-12-23-r3/r3-16-admin-leads-regression.png` | R-03 | 1440×1000 | `51840a8f778ce18f5e47c1d8ad31b6d3` |
| 98 | `evidence/qa-2026-12-23-r3/r3-17-admin-customer360-regression.png` | R-03 | 1440×1000 | `db1832fea70531fe924e8f853d4bf912` |
| 99 | `evidence/qa-2026-12-23-r3/r3-18-auditor-leads-readonly.png` | R-03 | 1440×1000 | `173282641ccae3e1342bc18abc94d2d5` |
| 100 | `evidence/qa-2026-12-23-r3/r3-19-mobile-leads-regression.png` | R-03 | 390×844 | `b8aea7adbb94bad3176dce6bb2201fe5` |

**Lịch sử 1.2 — 83 ảnh trong `qa-2026-12-23-r2/`:**

| Hình | File | Flow / mục | Viewport | md5 |
| :--- | :--- | :--- | :--- | :--- |

| Hình | File | Flow / mục | Viewport | md5 |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `evidence/qa-2026-12-23-r2/f01-leads-list-admin.png` | F-01 | 1440×1000 | `c2e2c9980c70106b1dc56aa4689af082` |
| 2 | `evidence/qa-2026-12-23-r2/f02-lead-context-menu.png` | F-01 | 1440×1000 | `68829e8bc8f127eee8e6714ab1ae1d6d` |
| 3 | `evidence/qa-2026-12-23-r2/f03-leads-referrer-filter.png` | F-01 | 1440×1000 | `896103d19bdae14b0f77daff0d6a6edd` |
| 4 | `evidence/qa-2026-12-23-r2/f04-lead-drawer-referrer-fallback.png` | F-01 | 1440×1000 | `d939e614fe228f027b3e3579163c692c` |
| 5 | `evidence/qa-2026-12-23-r2/f05-customer-360-overview.png` | F-01 | 1440×1000 | `2db132f5579366b315161aeef76c671a` |
| 6 | `evidence/qa-2026-12-23-r2/f06-customer-360-orders-tab.png` | F-01 | 1440×1000 | `7bfc1d5abf35fd2e982a3d347193d8fe` |
| 7 | `evidence/qa-2026-12-23-r2/f07-opportunities-list.png` | F-02 | 1440×1000 | `dbb8370c21a66b3faf9cae5dae08102c` |
| 8 | `evidence/qa-2026-12-23-r2/f08-opportunity-kanban.png` | F-02 | 1440×1000 | `da23988caadd90719576206b526ebec5` |
| 9 | `evidence/qa-2026-12-23-r2/f09-opportunity-stage-filter.png` | F-02 | 1440×1000 | `abe784f2408137c9a295fe492711fb0f` |
| 10 | `evidence/qa-2026-12-23-r2/f10-opportunity-drawer.png` | F-02 | 1440×1000 | `89da6904f0362ac968f5efa012fe5c0c` |
| 11 | `evidence/qa-2026-12-23-r2/f11-quotations-list.png` | F-03 | 1440×1000 | `6ac9601dcc4b6366f8d672f24927f79d` |
| 12 | `evidence/qa-2026-12-23-r2/f12-quotation-drawer-pending-approval.png` | F-03 | 1440×1000 | `00d5ebb9c18e78b3925197c1662c88db` |
| 12b | `evidence/qa-2026-12-23-r2/f12b-quotation-drawer-form-schema.png` | F-03 | 1440×1000 | `14d4dfecf59e7fba24a57e8e29fe327e` |
| 13 | `evidence/qa-2026-12-23-r2/f13-orders-list.png` | F-03 | 1440×1000 | `3eba7db010f355fbbd2a30ef11b69797` |
| 14 | `evidence/qa-2026-12-23-r2/f14-order-drawer-delivered.png` | F-03 | 1440×1000 | `c50810a5eba22a5414fcbd2ae0981944` |
| 15 | `evidence/qa-2026-12-23-r2/f15-contract-drawer-milestones.png` | F-04 | 1440×1000 | `14a0543a299dcfcdcf5859de39179259` |
| 16 | `evidence/qa-2026-12-23-r2/f16-receivables-aging.png` | F-04 | 1440×1000 | `11155e9ec2a60201518c397f72cf97f4` |
| 17 | `evidence/qa-2026-12-23-r2/f17-rmas-list.png` | F-05 | 1440×1000 | `9cb2cb6bf80ffced47bfe29c32110537` |
| 18 | `evidence/qa-2026-12-23-r2/f18-rma-drawer-pending.png` | F-05 | 1440×1000 | `640dfe70d260fe112e3fa019cd406b17` |
| 19 | `evidence/qa-2026-12-23-r2/f19-tickets-list.png` | F-06 | 1440×1000 | `853aa3334a59678e566e5e8203822a5c` |
| 20 | `evidence/qa-2026-12-23-r2/f20-ticket-drawer-sla.png` | F-06 | 1440×1000 | `039cfce8c2c4d597e35de63dac946e50` |
| 20b | `evidence/qa-2026-12-23-r2/f20b-ticket-drawer-csat.png` | F-06 | 1440×1000 | `bb87b75c3b621c7b8c763f9aa89b0056` |
| 21 | `evidence/qa-2026-12-23-r2/f21-audit-drawer-diff.png` | F-07 | 1440×1000 | `64f041e1d816e5e47ede248cceb3ed56` |
| 22 | `evidence/qa-2026-12-23-r2/f22-audit-drawer-lineage.png` | F-07 | 1440×1000 | `3229d734ab39ea75d7c3e2acbae26ca6` |
| 23 | `evidence/qa-2026-12-23-r2/f23-settings-admin.png` | F-08 | 1440×1000 | `ca1a5ac0e5002c722b95cca1fb3c936e` |
| 24 | `evidence/qa-2026-12-23-r2/f24-role-salesrep-leads-own.png` | F-08 | 1440×1000 | `4d68fe431b51ffd0674d48950ff8732b` |
| 24b | `evidence/qa-2026-12-23-r2/f24b-role-cs-tickets-own.png` | F-08 | 1440×1000 | `5d6d6f98ea5fc70da833775419466415` |
| 25 | `evidence/qa-2026-12-23-r2/f25-role-auditor-readonly.png` | F-08 | 1440×1000 | `bbaa8a47a3cd8c4a7f6dfac98ee6e2bc` |
| 26 | `evidence/qa-2026-12-23-r2/f26-role-crmadmin-settings.png` | F-08 | 1440×1000 | `30c2eda633c80b5afd9ce1ff1f42710c` |
| 27 | `evidence/qa-2026-12-23-r2/f27-role-ar-receivables.png` | F-08 | 1440×1000 | `268c445eda45d5dbc128df48f299ced8` |
| 28 | `evidence/qa-2026-12-23-r2/f28-doc-output-drawer-preview.png` | F-09 | 1440×1000 | `7c4f9bfec9cc852df314a78ab97c7e96` |
| 29 | `evidence/qa-2026-12-23-r2/pdf-quotation-page1.png` | F-09 | PDF A4 | `c6a6b9f9bf98b144b998ccb129876ebb` |
| 30 | `evidence/qa-2026-12-23-r2/pdf-sales-order-page1.png` | F-09 | PDF A4 | `ba634a961a55707fb1d8a1ee0faf3132` |
| 31 | `evidence/qa-2026-12-23-r2/pdf-contract-page1.png` | F-09 | PDF A4 | `d73039d4362ec12c06f0648136f28eba` |
| 32 | `evidence/qa-2026-12-23-r2/pdf-rma-page1.png` | F-09 | PDF A4 | `d8173fbbe759ed18f3051a39acf392f9` |
| 33 | `evidence/qa-2026-12-23-r2/f33-doc-output-email-sent.png` | F-09 | 1440×1000 | `009239925ef6308e2737616682621631` |
| 34 | `evidence/qa-2026-12-23-r2/f34-customer360-activity-email.png` | F-09 | 1440×1000 | `281338864ba269d227dfbba4196f10f5` |
| 35 | `evidence/qa-2026-12-23-r2/f35-doc-output-default-template-ok.png` | F-09 | 1440×1000 | `d79c1e3da953c9c8cb53bc2d4411ea69` |
| 36 | `evidence/qa-2026-12-23-r2/bug824-r2-doc-output-email-sent.png` | F-09 | 1440×1000 | `a1a06079d11c93c654d77f07cac9a616` |
| 37 | `evidence/qa-2026-12-23-r2/bug824-r2-customer360-activities-email.png` | F-09 | 1440×1000 | `a4d1d78ed25a489baf2063bf97b4b608` |
| 38 | `evidence/qa-2026-12-23-r2/bug825-r2-doc-output-default-no-uuid.png` | F-09 | 1440×1000 | `700e5de3c0103bb6a79f926cf72fab8a` |
| 39 | `evidence/qa-2026-12-23-r2/bug825-r2-doc-output-default-send-ok.png` | F-09 | 1440×1000 | `50135369595e66dc167f9f1009ecadd6` |
| 40 | `evidence/qa-2026-12-23-r2/bug825-r2-templateid-uuid-send-ok.png` | F-09 | 1440×1000 | `d7e3ec0d97c75ac28b4030f0048b24e9` |
| 41 | `evidence/qa-2026-12-23-r2/f29-reports-screen.png` | F-10 | 1440×1000 | `a633f042792a0c9d4f18620e28a22c77` |
| 42 | `evidence/qa-2026-12-23-r2/f30-leads-dataview-hidden-column.png` | F-10 | 1440×1000 | `50497ecfa2dac9840c670c77c1df5f18` |
| 43 | `evidence/qa-2026-12-23-r2/f31-leads-context-filter-applied.png` | F-10 | 1440×1000 | `d93be46ae4690708ec79bbc14e7cd3a0` |
| 44 | `evidence/qa-2026-12-23-r2/vp-1440x1000-home.png` | 4.11 | 1440×1000 | `3075c7d0c469269f36c5f5fd00341f62` |
| 45 | `evidence/qa-2026-12-23-r2/vp-1440x1000-leads.png` | 4.11 | 1440×1000 | `1931b99aa6dfe90e24d75b2a40b02cc1` |
| 46 | `evidence/qa-2026-12-23-r2/vp-1440x1000-order-drawer.png` | 4.11 | 1440×1000 | `75ad62130e82f0f535be80520b9f9a97` |
| 47 | `evidence/qa-2026-12-23-r2/vp-1366x768-home.png` | 4.11 | 1366×768 | `5f674b039ded2aa014f5596b8320302e` |
| 48 | `evidence/qa-2026-12-23-r2/vp-1366x768-leads.png` | 4.11 | 1366×768 | `e91c92167cf011c18e61a031ce754838` |
| 49 | `evidence/qa-2026-12-23-r2/vp-1366x768-order-drawer.png` | 4.11 | 1366×768 | `ca1a587741573cc93060a7d4023c23a1` |
| 50 | `evidence/qa-2026-12-23-r2/vp-840x700-home.png` | 4.11 | 840×700 | `365ba87a3cadd5e8eac3fd314ac6e333` |
| 51 | `evidence/qa-2026-12-23-r2/vp-840x700-leads.png` | 4.11 | 840×700 | `1f34e18c2355e667cfb5b404006a9475` |
| 52 | `evidence/qa-2026-12-23-r2/vp-840x700-leads-filters-open.png` | 4.11 | 840×700 | `816649d9e8450f73f5393395ad95bae3` |
| 53 | `evidence/qa-2026-12-23-r2/vp-840x700-orders-filters-open.png` | 4.11 | 840×700 | `0f3b92ac325f417abc25e42d71ed7df0` |
| 54 | `evidence/qa-2026-12-23-r2/vp-840x700-order-drawer.png` | 4.11 | 840×700 | `8a05d5c872cc044c055396fb3fa5488c` |
| 55 | `evidence/qa-2026-12-23-r2/probe-840x700-leads.png` | 4.11 | 840×700 | `a7d771f4d9d25cfafb61969f80031f41` |
| 56 | `evidence/qa-2026-12-23-r2/vp-840x560-home.png` | 4.11 | 840×560 | `fc6bd6bf7f46c4845324b0fd4d26e599` |
| 57 | `evidence/qa-2026-12-23-r2/vp-840x560-leads.png` | 4.11 | 840×560 | `314f25d81af99351831ef9bd59268bbe` |
| 58 | `evidence/qa-2026-12-23-r2/vp-840x560-order-drawer.png` | 4.11 | 840×560 | `5dc5110e4d9da7b96d837b46894e205b` |
| 59 | `evidence/qa-2026-12-23-r2/vp-840x560-leads-filters-open.png` | 4.11 | 840×560 | `90b19967a647f76f0f9ab3280856f52f` |
| 60 | `evidence/qa-2026-12-23-r2/vp-840x560-orders-filters-open.png` | 4.11 | 840×560 | `9de1d58668be5f087340355fbdb5a2e4` |
| 61 | `evidence/qa-2026-12-23-r2/vp-911x433-home.png` | 4.11 | 911×433 | `00f66bb28a52177764bfffaf7b293a1f` |
| 62 | `evidence/qa-2026-12-23-r2/vp-911x433-leads.png` | 4.11 | 911×433 | `607273453efb71c0b9b6e4a26c65e009` |
| 63 | `evidence/qa-2026-12-23-r2/vp-911x433-order-drawer.png` | 4.11 | 911×433 | `50b39c88d348175ac8b3fe87e4abcd93` |
| 64 | `evidence/qa-2026-12-23-r2/vp-911x433-leads-filters-open.png` | 4.11 | 911×433 | `738f5ff5d17ec0f3c836fa44e59d1cb4` |
| 65 | `evidence/qa-2026-12-23-r2/vp-911x433-orders-filters-open.png` | 4.11 | 911×433 | `1ff622eff6fceab3570ed38cc56d5291` |
| 66 | `evidence/qa-2026-12-23-r2/vp-390x844-home.png` | 4.11 | 390×844 | `28531c95c9ecdef5328d805060342ce5` |
| 67 | `evidence/qa-2026-12-23-r2/vp-390x844-leads.png` | 4.11 | 390×844 | `d06312d568892eed73a21a8168c71c8e` |
| 68 | `evidence/qa-2026-12-23-r2/vp-390x844-leads-touch.png` | 4.11 | 390×844 | `92b7bbd83b663514124af7e54ebb8406` |
| 69 | `evidence/qa-2026-12-23-r2/vp-390x844-mobile-nav-open.png` | 4.11 | 390×844 | `03adc244acf6113011921edc91630207` |
| 70 | `evidence/qa-2026-12-23-r2/vp-390x844-order-drawer.png` | 4.11 | 390×844 | `d765041f278bfd7ac3322225846a4c1d` |
| 71 | `evidence/qa-2026-12-23-r2/vp-390x844-filters-open.png` | 4.11 | 390×844 | `708a940e997e80b06f6d212425ed6124` |
| 72 | `evidence/qa-2026-12-23-r2/probe-390x844-filters-open.png` | 4.11 | 390×844 | `9252ff1775def72706bcd54890d79cf2` |
| 73 | `evidence/qa-2026-12-23-r2/cache-fresh-home.png` | 4.12 | 1440×1000 | `a8351d22d3902ff204c2f3042f922801` |
| 74 | `evidence/qa-2026-12-23-r2/cache-warm-activities.png` | 4.12 | 1440×1000 | `737cf371cd54ecb76ad26107c11fdf9e` |
| 75 | `evidence/qa-2026-12-23-r2/cache-persistent-contacts.png` | 4.12 | 1440×1000 | `a95677307faed7ce801dc5e9b49b60c2` |
| 76 | `evidence/qa-2026-12-23-r2/reg-1366-core-settings-modules.png` | 4.13 | 1366×768 | `d022ed2d9de94526cdfeecb330f13779` |
| 77 | `evidence/qa-2026-12-23-r2/reg-1366-module-inventory.png` | 4.13 | 1366×768 | `5e0f4802b00eb8e747af663c190873b8` |
| 78 | `evidence/qa-2026-12-23-r2/reg-1366-module-catalog.png` | 4.13 | 1366×768 | `461311205dd8d04a113e9dc8aaca11f0` |
| 79 | `evidence/qa-2026-12-23-r2/module-toggle-off-403.png` | 4.14 | 1440×1000 | `85a477a7d8b0ec75b0370364c7c44649` |
| 80 | `evidence/qa-2026-12-23-r2/module-toggle-on-restored.png` | 4.14 | 1440×1000 | `ecfd483fdbe8ec6b6edd39ee9c64d4b7` |

## 8. Rủi ro tồn đọng và giới hạn

- **Verdict QA 1.12 `PASS` — QA sign-off retest carry-over Sprint 14→15 ở lượt vòng 11 (2026-12-28, baseline `0f9a9ed0`).** 6/6 ticket **Verified** (`BUG-842` High, `BUG-835` Low, `BUG-815` Medium, `BUG-832` Medium, `BUG-836` Low, `BUG-837` Low); **0 Critical/High mở**; **0 ticket carry-over mở**; AC hiện hành **34/34 Pass** (AC-30 Fail r10 → Pass); flows R-27…R-31 **5/5 Pass**; browser **95/95**; API targeted **47/47**; static **37/37**; cache **9/9**; backend r10 **162 test Pass** kế thừa (backend source diff 0); evidence r11 **26 ảnh + 8 JSON/TXT + manifest** md5 unique/cross-dir overlap 0 nhúng đủ Hình 287–312; **Sprint 14 closure 1.10 giữ nguyên lịch sử**; PM Gate DoD/REV/Owner không thay đổi bởi QA; `TR-S15-001` vẫn Reserved.
- **Trạng thái carry-over sau r11:** `BUG-842` High **Verified** (r11 — Receivables mobile h1 144×20/1 dòng, header 81px, footer 725–835, overflow 0, touch 81/0, 0 console); `BUG-835` Low **Verified** (r11 — Leads mobile 85×60/3 dòng, desktop 186×20, rail 150×40); `BUG-815` Medium **Verified** (r11 — API 35/35 fixture mới + r10 inventory 19 class / 60 test carried); `BUG-832` Medium **Verified** (r11 — API 11/11 + browser cache G/H + r10 CRM 28 class / 102 test carried); `BUG-836` Low **Verified** (r11 — docs cross-check 6/6, code diff 0); `BUG-837` Low **Verified** (r11 — host==image==served 435/435, token `d4c0b063f94a0b0e`, selector 834/834, cache 9/9). Lịch sử PM decision 2026-12-28 Deferred + r10 Fail giữ nguyên; các bug Verified cũ (`BUG-810..814`, `BUG-816..831`, `BUG-833`, `BUG-834`, `BUG-838`–`BUG-841`) giữ nguyên.
- **Đã Verified (33):** `BUG-810..814`, `BUG-816..831`, `BUG-833`, `BUG-834`, `BUG-838`, `BUG-839`, `BUG-840`, `BUG-841` + `BUG-815`, `BUG-832`, `BUG-835`, `BUG-836`, `BUG-837`, `BUG-842`; **Open mới r11: 0**; **Critical/High mở: 0**.
- **Not Run r11 (chưa kiểm, không Pass):**
  1. **Full backend suite r11** — không chạy lại theo work order; kế thừa r10 162 test Pass + diff proof backend source 0 file (`results-backend-carryforward.json`); optional core tests (`ModuleBoundaryArchitectureTest`, `ModuleRegistryTest`, `ModuleFoundationIntegrationTest`) Not Run r11 (lịch sử r1–r9 Pass).
  2. **API regression đầy đủ 170/124 check r9/r10** — r11 chỉ targeted 47/47 (BUG-815 35 + BUG-832 11 + login) + BUG-836 docs cross-check 6/6; lịch sử r9/r10 giữ nguyên.
  3. **F-01…F-10, 4.11 viewport matrix, 4.12 route/cache, 4.13 smoke 10 module, 4.14 module toggle, R-01…R-26** — không chạy lại r11; r11 chạy R-27…R-31 + regression Dual-Mode 95 check.
  4. **UI drawers/PDF/signed URL/410/XLSX/DOCX/Ionic thật/SMTP** — không chạy lại r11; lịch sử r1–r10 giữ nguyên; ngoài phạm vi carry-over.
  5. **`GET /api/v1/auth/me`** 404 baseline giữ nguyên; quyền đo JWT + SQL.
  6. **Các locale ngoài `vi`/`en`** — `i18n:check` non-strict exit 0; vi 100% missing 0; zh-CN 97.7% missing 86 (pre-existing); browser locale en kiểm employee mobile (`Employees`).
- **Deviation/ghi nhận r11:**
  - **Screenshot evidence adjustments (minh bạch):** (a) ảnh employee mobile mặc định vi `r11-22` lần đầu trùng md5 `c76b81d50572c914f7efd1528b63932c` với `r10-10` (cùng màn salesrep chưa liên kết — UI không đổi) → QA chuyển sang trạng thái i18n hợp lệ vi→en qua `#core-mobile-nav-language` (h1 "Employees" 82×20, overflow 0, touch 3/0, 0 console), thêm check `browser.390x844.employee-locale-en`, chụp lại `r11-22` md5 `5aa6c6d6e7255e3bb25499cf4ae38821`; (b) ảnh cache fresh/warm lần 1 (E/F) trùng md5 nhau (`a050f36f94ee280f44cea12f9c619ebe`) → QA tạo fixture G/H mới + cuộn bảng warm `scrollTop=160` (state hợp lệ), chạy lại cache **9/9**, ảnh `r11-cache-01..03` md5 khác nhau (`25404ffffa0fd9238e33d3c5a38af23d`, `78f91df0392baa52e97429ad7cb9d181`, `d38c01324e4cddfdae110f4da1389640`); (c) cặp account G/H tạo lần đầu (`SO-00109`/`SO-00110` DRAFT) do tồn khả dụng SKU-S14-002=0 → QA tạo phiếu nhập additive `PURCHASE_IN` +12 (`INV_RECEIPT_POSTED`) cho `WH-QA-HN` rồi tạo lại cặp G/H `SO-00111`/`SO-00112` DELIVERED; không xóa/reset dữ liệu; (d) `/settings/roles` giữ baseline đã biết: raw role code `CRM_ADMIN` + touch mobile 56/283 bad (<40px) pre-existing (r10 không assert scan/touch trên roles) — không tạo finding mới, không hồi quy do PageHeader; (e) `crm-settings` mobile `390×844` redirect `/settings/apps/crm/home` theo thiết kế (desktop-only, `crm-settings-screen.ts` <768px) → check ghi nhận redirect + 1 h1 `crm-home-title`, overflow 0, 0 console.
  - **Build/image r11:** host rebuild 191.3s (`04-host-web-build.log`); `docker compose build web` dùng BuildKit cache layer vì source context giống hệt Dev build pre-commit (cùng 2 dòng PageHeader) — image mới `6f131b91b6d6`; host/image/served 435/435 + token + selector khớp xác nhận bundle đúng baseline `0f9a9ed0`; backend image giữ `434312fe9ab4` (source 0 diff); 4/4 SME healthy.
  - **Evidence r11:** 26 ảnh + 8 JSON/TXT + manifest trong `evidence/qa-2026-12-28-r11/`; 26/26 PNG md5 duy nhất; cross-dir overlap 0 với 5783 file docs khác (5287 PNG); không chứa token/mật khẩu/JWT (`eyJ`/`Bearer`/`password`/`refresh_token`/`access_token`/raw token = 0; token `d4c0b063f94a0b0e` mask `<build-token>` trong evidence JSON/TXT); ảnh nhúng đủ §4.23 Hình 287–312 + §7.
  - **Fixture r11 additive:** xem §0.3; không xóa dữ liệu cũ/không đụng tenant khác/không reset volume.
  - **Kiểm tài liệu / git r11:** `check-docs.mjs` EXIT 0 — 0 lỗi (log `.tmp/qa-s14-r11/logs/check-docs-after.log`); `git diff --check` exit 0 sạch (log `git-diff-check.log`); `npm run i18n:check` exit 0; `npm run audit:shared-ids` exit 0 PASS; **0 file `.spec.ts`**; **không commit/push/merge**; không tạo/comment/đóng GitHub issue (PM xử lý sau xác minh — đề xuất PM đóng #219/#220/#200/#216 + #212–#215/#217/#218 sau khi xác minh).

- **Lịch sử 1.11 (giữ nguyên):** **Verdict QA 1.11 `FAIL` — retest carry-over Sprint 14→15 ở lượt vòng 10 (2026-12-28, baseline `c6d55568`).** 4/5 ticket **Verified** (`BUG-815`, `BUG-832`, `BUG-836`, `BUG-837`); `BUG-835` **Fail** do fix gây hồi quy **High mới** trên CRM Receivables mobile `390×844` (title width 0/cao 260px, header 273px, footer 875–985 ngoài viewport 844, không cuộn; tiêm CSS truncate cũ runtime-only → header 53px/footer 725–835) — đề xuất PM tạo **`BUG-842` High + `TASK-829`**; **QA không sign-off retest carry-over**; **Sprint 14 closure 1.10 giữ nguyên lịch sử**; PM Gate DoD/REV/Owner không thay đổi bởi QA.
- **Lịch sử 1.10 (giữ nguyên):** Verdict QA 1.10 `PASS` — QA sign-off phạm vi Sprint 14 ở lượt retest vòng 9 (2026-12-28, baseline `dbc7256b`). `BUG-841` High **Verified** (`IR-09`: 4 endpoint approval-action CRM bind `task_id` vào open workflow link của entity trước `workflows.act`; 46/46 check IR-09 live, backend `CrmApprovalTaskBindingIntegrationTest` 7/7 trong full CRM 26 class / 100 test); **0 Critical/High mở**; **AC 34/34 Pass**; **0 check r9 Fail**; `BUG-838`/`BUG-839`/`BUG-833`/`BUG-834`/`BUG-840` Verified giữ nguyên; `BUG-815`/`BUG-832` Medium + `BUG-835`/`BUG-836`/`BUG-837` Low Open-Deferred theo PM decision 2026-12-28. PM Gate DoD và independent reviewer xác nhận lại `REV-S14-006` (`IR-09`) vẫn **Pending**; Owner acceptance đã ghi nhận ACCEPTED 2026-12-28 trong `REV-S14-006` 1.0 (QA không ký thay).
- **Trạng thái carry-over sau r10:** `BUG-815` Medium **Verified** (QA r10 — bin-aware SIMPLE/FULL_TREE/NONE, migration V12.15.1); `BUG-832` Medium **Verified** (QA r10 — parallel aging 5 rounds/burst, 1 processed/outbox per account, browser fresh/warm); `BUG-836` Low **Verified** (QA r10 — docs-only, code diff 0); `BUG-837` Low deviation **Verified** (QA r10 — host==image==served 435/435, selector parity, cache 9/9); `BUG-835` Low **Fail** (QA r10 — Leads đạt nhưng regression mobile Receivables; đề xuất `BUG-842` High + `TASK-829`); **1 High đề xuất chờ PM cấp ID/file**. Lịch sử PM decision 2026-12-28 Deferred cho 5 ticket giữ trong §10/1.10; các bug Verified cũ (`BUG-810..814`, `BUG-816..831`, `BUG-833`, `BUG-834`, `BUG-838..841`) giữ nguyên.
- **Đã Verified (27):** `BUG-810..814`, `BUG-816..831`, `BUG-833`, `BUG-834`, `BUG-838`, `BUG-839`, `BUG-840`, `BUG-841`. **Bổ sung carry-over Verified r10 (4):** `BUG-815`, `BUG-832`, `BUG-836`, `BUG-837`; `BUG-835` **Fail** r10 (đề xuất `BUG-842` High). `BUG-841` Verified trên baseline `dbc7256b` (r9); `BUG-840` Verified r8 + regression r9 (browser 156/156); `BUG-838`/`BUG-839` Verified r7 + regression r8/r9 (API 124/124, browser 156/156); `BUG-833`/`BUG-834`/`TASK-820` giữ Verified qua r6 + r7 + r8 + r9 backend/API/UI regression; `BUG-826`/`827`/`828`/`829`/`830`/`831` giữ Verified qua lịch sử r3–r5 + r6–r9 backend/API/UI regression; `BUG-832` không retest sửa (Open-Deferred).
- **Not Run (chưa kiểm, không Pass):**
  1. **Toàn bộ F-01…F-10, 4.11 viewport matrix, 4.12 route/cache, 4.13 smoke 10 module, 4.14 module toggle, R-01…R-18 không chạy lại ở r9** — r9 chạy R-19…R-21 + regression browser R-10…R-12/R-16 (156/156) + API regression 124/124 + static 71/71 + cache 7/7 + fixtures 8/8 + backend full CRM 26 class / 100 test + workflow 8/8 + IAM 3/3.
  2. **UI drawer Hợp đồng/RMA/discount/PAYMENT_REVERSAL ở r9** — không chạy lại browser; phủ bởi `WorkflowCrmContractsIntegrationTest` 8/8 + `CrmApprovalTaskBindingIntegrationTest` 7/7 + `CrmContractArApiIntegrationTest`/`CrmQuotationApiIntegrationTest`/`CrmRmaApiIntegrationTest` trong full CRM r9 + lịch sử r4/r5.
  3. **PDF/signed URL/410 expired** — không chạy lại r9 (không đổi pipeline document-template; lịch sử 1.2–1.4 Pass).
  4. **XLSX export** — `Not Run/Deviation` theo quyết định PM (CSV-only).
  5. **DOCX/HTML & VietQR visual của `AC-23`** — chưa kiểm (như 1.2).
  6. **Browser regression sâu 10 module cũ** — chỉ smoke CRM R-20 + API/backend lịch sử.
  7. **Cross-tenant UI/RLS trên browser với tenant thứ 2** — không chạy trên browser; cross-tenant IAM kiểm live API/audit (R-19); RLS backend full suite r9 (`db.CrmRlsIntegrationTest`).
  8. **Thiết bị Ionic thật** — chỉ emulation Chromium `390×844`; Ionic app raw role badge chưa kiểm (quan sát lịch sử).
  9. **Email thật qua SMTP** — chỉ mail mock (`OPENERP_MAIL_MOCK=true`).
  10. **`GET /api/v1/auth/me`** — không tồn tại trên baseline (404 `NOT_FOUND`); quyền hiệu lực đo bằng JWT `permissions` claim của login + SQL `role_permissions` (§6.2).
  11. **Host dist rebuild r10** — r10 **đã** rebuild `node scripts/build-web-sme.mjs` exit 0 (531.0s), host == image == served 435/435, token `eaaea3ae5f4fdd25`, selector parity 0 diff; `BUG-837` **Verified** r10. Lịch sử r9 host stale `87d8c2df8df42cf7` ghi §10/1.10.
  12. **Tenant tắt module `workflow` trên nhánh approval-action** — `CrmWorkflowSupport.progress()` catch RuntimeException trả null → helper trả 409 `CRM_WORKFLOW_LINK_NOT_FOUND` fail-closed (theo `DES-API-S14-001` 1.3 §5.18); chưa có test HTTP riêng cho nhánh này (Dev ghi trong `TASK-823` §3.1) — ghi nhận, không chặn.
  13. **Các locale ngoài `vi`/`en`** — `i18n:check` non-strict exit 0; `vi` 100% missing 0; `zh-CN` 97.7% missing 86 (pre-existing + key mới theo pattern hiện hành).
- **Not Run r10 (chưa kiểm, không Pass):**
  14. **Optional core tests r10** — `ModuleBoundaryArchitectureTest`, `ModuleRegistryTest`, `ModuleFoundationIntegrationTest` **Not Run** (tùy chọn theo work order; lịch sử r1–r9 Pass, không có thay đổi code core ngoài shared PageHeader/CSS).
  15. **API regression đầy đủ r10** — không chạy lại 170/124 check r9/permission matrix; r10 chỉ targeted 47/47 + BUG-836 docs; lịch sử r9 170/170 giữ nguyên.
  16. **Browser full regression r10** — không chạy lại 156 check r9; r10 chạy 43 check Dual-Mode + 3 ảnh cache; lịch sử r9 giữ nguyên.
  17. **UI drawers/PDF/signed URL/410/XLSX/DOCX/Ionic thật/SMTP** — không chạy lại r10; lịch sử r1–r9 giữ nguyên; ngoài phạm vi carry-over.

- **Deviation/ghi nhận môi trường:**
- **Baseline/rebuild r10:** HEAD `c6d55568` working tree `STATUS_LINES=0` tại deploy 20:08 +07 (`03-deploy-check.txt`); `docker compose build backend web && docker compose up -d --no-deps backend web` giữ PostgreSQL/Redis/volume (PG/Redis started 2026-12-28T02:19:57Z, không reset; 4/4 SME healthy); image backend `434312fe9ab4` (created 13:04:40Z, start 13:07:16Z, digest `sha256:434312fe9ab4c9e208a167bd2ffb889b3686dc8acd6dd34527505bf4acfce49f`) / web `498f3b72076d` (created 13:06:22Z, start 13:08:05Z, digest `sha256:498f3b72076d70d7f8263567c7aea94807ecdf977a1f8ea0e10c79b518c302a2`); Flyway `V12.15.1` mới; host rebuild 531.0s.
- **DB/Redis QA10 riêng:** `openerp_test_s14_qa10_crm` (+ `_qa10_append`/`_qa10_backfill`/`_qa10_rls`) + `qa10-redis` `/9`; `openerp_test_s14_qa10_inv` + `qa10-redis` `/10`; container `qa10-redis` (`redis:7.2-alpine`, port 16379) riêng, **không dùng** DB Dev/QA9/live hoặc Redis shared; PG snapshot before/after trong `00-pgversion-before-all.txt`/`00-pgversion-after-all.txt` — chỉ thêm 2 DB QA10 (`openerp_test_s14_qa10_crm`, `openerp_test_s14_qa10_inv`), 0 DB khác thay đổi/removed; Redis `/9` 0→0, `/10` 0→3 (artifact test inventory); không H2/mock DB.
- **Evidence r10:** 16 ảnh + 9 JSON/TXT + manifest trong `evidence/qa-2026-12-28-r10/`; 16/16 PNG md5 duy nhất; cross-dir overlap 0 với 5271 PNG docs khác (cả JSON/TXT); không chứa token/mật khẩu/JWT (`eyJ`/`Bearer`/`password`/`refresh_token`/`access_token` = 0; token `eaaea3ae5f4fdd25` được mask `<build-token>` trong bản evidence JSON/TXT; token build ghi trong TR); ảnh nhúng đủ §4.22 Hình 271–286 + §7.
- **Script QA r10:** lần chạy API đầu 3 Fail `bug815.*.account-create` do script kỳ vọng HTTP 201 trong khi API trả 200 thành công; QA sửa assertion chấp nhận 200/201, chạy lại **47/47**; artifact run1 không dùng làm evidence. `new-finding-r10.json`: so sánh runtime-only tiêm CSS `truncate` cũ (không sửa source) để chứng minh hồi quy do fix `BUG-835`.
- **Fixture r10 additive:** xem §0.3; API/r10 tạo 3 kho bin + 3 SKU + 4 account quá hạn A/B/C/D + 3 account BUG-815; không xóa dữ liệu cũ/không đụng tenant khác/không reset volume; `credit_override_enabled` không đổi.
- **Kiểm tài liệu / git r10:** `check-docs.mjs` **EXIT 0** — 93 markdown, 1291 link, 980 item, 32 document ID, `errors: []` (log `.tmp/qa-s14-r10/logs/check-docs-after.log`); `git diff --check` **exit 0 / sạch** (log `git-diff-check.log`); `npm run i18n:check` exit 0; `npm run audit:shared-ids` exit 0; **không commit/push/merge**.
- **GitHub r10:** không tạo/comment/đóng issue nào (theo work order — PM xử lý sau khi xác minh); đề xuất PM tạo `BUG-842`/`TASK-829` và cập nhật #200/#212–#218 sau khi quyết định.
- **Lịch sử deviation r9 (giữ nguyên):**
  - **Baseline/rebuild:** working tree sạch tại HEAD `dbc7256b` trước QA (`STATUS_COUNT=0`, `00-baseline-before-deploy.txt`); `docker compose build backend web && docker compose up -d --no-deps backend web` giữ nguyên PostgreSQL/Redis/volume (PG/Redis started 2026-12-28T02:19:57Z, không reset; 4/4 healthy); không reset DB/volume; Flyway `V12.15.0`/`V12.14.0` giữ nguyên; image backend `7658f25155ab` (created 2026-12-28T09:02:07Z, container start 09:04:24Z, digest `sha256:7658f25155abce30855930215de2d6a17486d07606ba826da05b929ead175773`) / web `1980cdac4640` (created 07:14:56Z — layer cache vì web source không đổi, container start 09:04:47Z, digest `sha256:1980cdac4640070a642a1f173b27c11e7f8ebe06c224dc8bb8b217659674d7ff`).
  - **DB/Redis QA9 riêng:** `openerp_test_s14_qa9_crm` (+ `_qa9_append`/`_qa9_backfill`/`_qa9_rls`) + Redis `/9`; `openerp_test_s14_qa9_wf` + Redis `/10`; `openerp_test_s14_qa9_iam` + Redis `/12` (DB IAM `DROP … WITH (FORCE); CREATE … OWNER openerp` QA sở hữu, log `05-iam-db-create.log`); **không** dùng DB Dev `openerp_test_s14_823_crm`/DB QA8/QA7/live; `PG_VERSION` snapshot before/after `00-pgversion-before-all.txt`/`00-pgversion-after-all.txt` — chỉ thêm 3 DB QA9 (openerp_test_s14_qa9_crm, openerp_test_s14_qa9_iam, openerp_test_s14_qa9_wf), 0 DB khác thay đổi/removed (DB phụ `_qa9_append`/`_qa9_backfill`/`_qa9_rls` do test tạo và tự xóa trong lúc chạy, không tồn lưu); Redis `/9` 0→0, `/10` 0→0, `/12` 0→10 (QA8 tồn dư flush về 0 trước IAM, log `06-redis-flush12.log`); không dùng H2/mock DB.
  - **API live cross-tenant:** `qa-admin@example.com` (`TENANT_ADMIN`, tenant `qa-s22-demo`) + `qa-s14-crm` admin chỉ dùng để chứng minh PUT global role bị 409 `IAM_SYSTEM_ROLE_IMMUTABLE`; payload 30 permission là dữ liệu test (không phải secret); không sửa dữ liệu `qa-s22-demo`/global role; audit SUCCESS 1→1 `newRows=[]`; tenant-owned role `QA8_TENANT_ROLE_*` (`42c9cc68-…`) tạo/put/đọc/xoá sạch.
  - **Real API 403 flow r9:** role tenant tạm `QA9_REVOKE_*` (`66841624-cc50-4993-8625-09306c7ceb40` desktop, `11996660-0788-4d8c-8a69-ab3f3d2dcabe` mobile) cấp `workflow:instance:read` + `workflow:task:action` cho CFO rồi thu hồi `instance:read`, cuối flow xoá sạch (`IAM_ROLE_DELETED`), CFO trở về 34 permission (`instanceRead=false`); không để lại dữ liệu.
  - **Fixture r9 additive:** fixture IR-09 C1/C2/CL/Q1/Q2/R1/R2/P1/P2 (§0.3, `results-ir09.json`), fixture API T1–T4 (credit-limit `128f81f1-…`/`2419a039-…`, merge `126298a7-…`→`8cc04094-…`, reassign/claim `96c449f0-…`), fixture UI r9 CLD/CLM/MGD/ODA/ODR (§0.3, `ui-fixtures.json`); `credit_override_enabled` restore `false`; link `CL` `ac8d8514-…` chuyển tạm `CANCELLED` bằng SQL rồi khôi phục `OPEN` (`openCount=1`); không xoá dữ liệu cũ/không đụng tenant khác.
  - **Script QA r9:** lần chạy API đầu (run1) 166/170 — 4 Fail `ir09.{contract,quotation,rma,receipt}.happy-path` do script dùng trùng `idempotency_key` cho 2 entity (lần gọi thứ 2 replay idempotent trả 200 không mutate — hành vi đúng của service); QA sửa key theo entity id, chạy lại run2 **170/170**; artifact run1 giữ `.tmp/qa-s14-r9/logs/api-r9-run1.log` + `results-api-run1.json`/`results-ir09-run1.json` (không dùng làm evidence). Evidence lần đầu `r9-21-cache-warm-workflow.png` trùng md5 `fcd3ec3ef35ca210ee501af579b3745b` với `r8-21` (cùng trạng thái tĩnh COMPLETED) → QA bổ sung trạng thái warm r9 riêng (ô tìm kiếm `05a1de8f` = tiền tố instance merge r9, chọn `COMPLETED`, taskCount 0; `cache.warm.workflow-fixture-state`), chụp lại `r9-21` md5 `1e5215776a054d70aaac54d740eed1c3`, cache-check **7/7**; quét lại md5: 28 PNG, 28 duy nhất, cross-dir overlap 0.
  - **Evidence:** 28 ảnh + 7 JSON trong `evidence/qa-2026-12-28-r9/`; 28/28 md5 duy nhất, cross-dir overlap 0 với 5243 PNG docs; không chứa token/mật khẩu/JWT (quét `eyJ`/`Bearer`/`password`/`refresh_token`/`access_token` = 0 — chuỗi `jwt` duy nhất là tên check `auth.ar.jwt-permissions-27`); 28 ảnh nhúng đủ trong TR (§4.21 Hình 243–270 + §7 index); JSON tham chiếu §6.
  - **Kiểm tài liệu / git:** node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_14_plugin_crm docs/project_management → **EXIT 0** — 82 markdown, 1457 link, 975 item, 30 document ID, `errors: []` (log `.tmp/qa-s14-r9/logs/check-docs-after.log`); `git diff --check` → **exit 0 / sạch** (log `.tmp/qa-s14-r9/logs/git-diff-check.log`); `npm run i18n:check` exit 0; `npm run audit:shared-ids` exit 0; không commit/push.
  - **GitHub:** đã comment kết quả retest r9 lên #208 (`BUG-841` Verified — https://github.com/min3rd/open-erp/issues/208#issuecomment-8146830453), #209 (`TASK-823` QA verified — https://github.com/min3rd/open-erp/issues/209#issuecomment-8146831155), #203 (`BUG-838` Verified giữ nguyên — https://github.com/min3rd/open-erp/issues/203#issuecomment-8146831782), #204 (`BUG-839` Verified giữ nguyên — https://github.com/min3rd/open-erp/issues/204#issuecomment-8146832437), #205 (`TASK-821` QA verified giữ nguyên — https://github.com/min3rd/open-erp/issues/205#issuecomment-8146833318) — tất cả giữ mở, không đóng; chờ independent reviewer xác nhận lại `IR-09` (`REV-S14-006`), PM Gate DoD/closure.
- **Điều kiện vào QA/Deviation r11:** đã hoàn tất — fix `BUG-842`/`TASK-829` + QA retest vòng 11 **PASS** (6/6 Verified, 0 Critical/High mở); PM đã xác minh/đồng bộ/đóng GitHub issue, cập nhật guides/reading guide/logs, commit/PR #221 (QA không commit/push/close issue).
- **Điều kiện vào QA/Deviation r10:** hoàn tất sau khi PM cấp `BUG-842`/`TASK-829` + Developer fix, QA retest lại mobile `390×844` CRM Receivables toàn bộ shared header screens; các điều kiện lịch sử dưới đây giữ nguyên.
- **Điều kiện vào QA/Deviation:** `DEV-S14-ROUTE-01` giữ nguyên; `REV-S14-002` Gate DES PASS có điều kiện `C-01..C-06` giữ nguyên; `REV-S14-005` 1.0 FAIL (`IR-07`/`IR-08`) → `REV-S14-006` 1.0 xác nhận `IR-07`/`IR-08` đã đóng, `BUG-838`/`BUG-839`/`BUG-840` Verified, phát hiện `IR-09` High (`BUG-841`) → đã fix tại `dbc7256b` + QA Verified r9, chờ independent reviewer xác nhận lại.
- **Quan sát r10:** (a) `browser.390x844.crm-receivables` `h1Count=0` do `h1Info` chỉ đếm h1 có bề rộng >0; DOM vẫn có 1 h1 (`h1Total=1`, `#crm-receivable-header-title`) nhưng width 0/height 260 → ghi actual chính xác; (b) API targeted 47/47 không thay bộ regression r9 (Not Run mục 15); (c) optional core tests Not Run (mục 14); (d) không có bug mới khác ngoài regression BUG-835 → `BUG-842` đề xuất.
- **Quan sát không tạo bug mới:** (a) `GET /api/v1/auth/me` 404 (đính chính nguồn permission — không phải bug); (b) `idempotency_key` replay trả 200 trước khi kiểm trạng thái/link (thiết kế idempotency hiện hữu, ghi nhận hành vi; không phải bug — QA dùng key riêng cho từng entity); (c) audit/outbox không tăng khi request bị 400/409 (đúng kỳ vọng); (d) `results-api-run1` (166/170) và ảnh `r9-21` trùng md5 lần đầu giữ trong `.tmp/qa-s14-r9/` làm lịch sử quy trình — không dùng evidence; (e) nhánh tenant tắt module `workflow` trên approval-action trả 409 fail-closed theo contract (chưa có test riêng — Not Run mục 12).

## 9. Sign-off

| Vai trò | Kết quả | Người/ngày | Nguồn/baseline |
| :--- | :--- | :--- | :--- |
| QA sign-off (r11 carry-over retest) | **PASS — QA sign-off retest carry-over Sprint 14→15 ở lượt vòng 11** (2026-12-28, baseline `0f9a9ed0`, `TR-S14-001` 1.12): 6/6 Verified (`BUG-842` High, `BUG-835` Low, `BUG-815`/`BUG-832` Medium, `BUG-836`/`BUG-837` Low); **0 Critical/High mở**; AC 34/34 Pass; flows R-27…R-31 5/5 Pass; API targeted 47/47; static 37/37; cache 9/9; browser 95/95 (0 app console.error; 0 overflow; touch 0 bad); backend r10 162 test kế thừa (backend source diff 0); evidence 26 ảnh + 8 JSON/TXT + manifest mới unique/cross-dir overlap 0 nhúng đủ; Sprint 14 closure 1.10 giữ nguyên lịch sử; PM verified 2026-12-28; GitHub Closed; PR #221 open (QA không đóng issue/không commit) | `sdlc-qa` / 2026-12-28 | Baseline HEAD `0f9a9ed0…`; image `434312fe9ab4`/`6f131b91b6d6`; token `d4c0b063f94a0b0e`; `TR-S14-001` 1.12; evidence `qa-2026-12-28-r11/` |
| QA sign-off (r10 carry-over retest) | **FAIL — retest carry-over Sprint 14→15 ở lượt vòng 10** (2026-12-28, baseline `c6d55568`, `TR-S14-001` 1.11): 4/5 Verified (`BUG-815`, `BUG-832`, `BUG-836`, `BUG-837`); `BUG-835` **Fail** + hồi quy mới mobile Receivables (đề xuất `BUG-842` High/`TASK-829`); API targeted 47/47; static 36/36; cache 9/9; browser 42/43; backend inventory 19 class / 60 test + CRM 28 class / 102 test Pass; evidence 16 ảnh mới unique/cross-dir 0 nhúng đủ; **không sign-off retest carry-over**; Sprint 14 closure 1.10 giữ nguyên lịch sử | `sdlc-qa` / 2026-12-28 | Baseline HEAD `c6d55568…`; image `434312fe9ab4`/`498f3b72076d`; token `eaaea3ae5f4fdd25`; `TR-S14-001` 1.11; evidence `qa-2026-12-28-r10/` |
| QA sign-off | **PASS — QA sign-off phạm vi Sprint 14 ở lượt retest vòng 9** (2026-12-28, baseline `dbc7256b`, `TR-S14-001` 1.10): `BUG-841` High **Verified**; **0 Critical/High mở**; AC 34/34 Pass; flows r9 R-19/R-20/R-21 Pass; API 170/170 (124 regression + 46 IR-09); browser 156/156 (0 app console.error); static 71/71; cache 7/7; fixtures 8/8; backend 111 test Pass trên PostgreSQL 16 + Redis 7 thật (CRM full 26 class / 100 test + workflow 8/8 + IAM 3/3, DB/Redis QA9 mới); evidence r9 28 ảnh unique/cross-dir 0 nhúng đủ; `BUG-815`/`BUG-832` Medium + `BUG-835`/`BUG-836`/`BUG-837` Low Open-Deferred theo PM decision 2026-12-28 | `sdlc-qa` / 2026-12-28 | Baseline HEAD `dbc7256b…`; image `7658f25155ab`/`1980cdac4640`; token `c7c511cb9cb9192e`; `TR-S14-001` 1.10; evidence `qa-2026-12-28-r9/` |
| PM Gate DoD | Pending | `sdlc-pm` / — | Chờ PM Gate DoD/closure trên `TR-S14-001` 1.10 (QA sign-off Pass; `BUG-815`/`832` Medium + `BUG-835`/`836`/`837` Low Deferred giữ nguyên theo PM decision 2026-12-28) |
| Independent reviewer | Pending | — / — | `REV-S14-006` 1.0 FAIL (`IR-09` High) — đã fix tại `dbc7256b` + QA Verified r9; chờ independent reviewer xác nhận lại `IR-09` |
| Customer acceptance | Pending (Owner acceptance ACCEPTED 2026-12-28) | Khách hàng / — | Owner acceptance ghi nhận ACCEPTED 2026-12-28 trong `REV-S14-006` 1.0; QA không ký thay; chưa có xác nhận mới sau r9 |

## 10. Lịch sử phiên bản

| Version | Ngày | Tester | Baseline | Thay đổi | Kết quả |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-qa` | HEAD `9bf01cbb` + working tree Phase 1/2A/2B/2C; image `e8e13ef71031`/`0bc8494d6dda`; token `712be611c889c00a` | Lần chạy đầu: backend 128 test (PostgreSQL/Redis thật, DB/Redis QA riêng), API 104 check (102 Pass), static/served==local 51 check, browser Dual-Mode 6 viewport/10 flow/60 ảnh mới (`qa-2026-12-22`), ID scan 22 màn, regression smoke 13 màn; phát hiện 11 bug `BUG-810..820` (4 High, 6 Medium, 1 Low); AC 24 Pass/10 Fail; verdict **Fail** | **Fail** (4 High, 6 Medium, 1 Low mở) |
| 1.1 | 2026-12-23 | `sdlc-qa` | HEAD `9bf01cbb` + working tree + QA + `TASK-814` + `TASK-815`; image rebuild `c353167ad755`/`5a25aaa82588`; token `3a3e73eae15a5e18` | QA Retest theo `TASK-813` §4C: rebuild/redeploy giữ volume; backend 135 test trên DB/Redis QA riêng mới (`_qa2_crm`+`/3`, `_qa2_inv`+`/10`, `_qa2_be`+`/6`, `UnifiedSchemaRlsTest`; 4 contract harness `_807_*` deviation; 1 class audit chạy lại UTC 3/3); static/served==local 58/58; PDF 4 loại glyph 11/11 + signed 200/401/403/404 + **410 expired Pass**; API 129/130; browser flows 78/78 (0 console.error), viewports 154/157, routes 38/38, ID scan 22 màn/7825 ID (0 trùng/0 raw key), module toggle 8/8, smoke 13 màn; **75 ảnh mới 100%** (`qa-2026-12-23`, 75/75 md5 duy nhất, cross-dir overlap 0) nhúng đủ; **11 bug Verified** (`BUG-810..814`, `BUG-816..821`), `BUG-815` Open-Deferred theo PM decision; **4 bug mới** `BUG-822` Medium, `BUG-823` **High**, `BUG-824` Medium, `BUG-825` Medium; AC 32 Pass / 2 Fail (`AC-18`, `AC-23`); 10 flow 9 Pass / 1 Fail (F-09); verdict **Fail** | **Fail** (1 High mới + 2 AC Fail; 0 Critical/High cũ) |
| 1.2 | 2026-12-23 | `sdlc-qa` | HEAD `9bf01cbb` + working tree + QA + `TASK-814` + `TASK-815` + `TASK-816`; image rebuild `d5e1542ae1a9`/`8b7d34223576`; token `c7c511cb9cb9192e` | QA Retest vòng 2 theo `TASK-813` §4E: rebuild/redeploy backend+web giữ PostgreSQL/Redis/volume (4 container healthy); backend 143 test trên DB/Redis QA riêng mới (`_qa3_crm`+`/3`, `_qa3_inv`+`/10`, `_qa3_be`+`/4`, `_qa3_core`+`/5`, `UnifiedSchemaRlsTest`, 4 contract harness `_807_*` deviation, `-Duser.timezone=UTC`); static/served==local 58/58 token `c7c511cb9cb9192e`; PDF 4 loại glyph 11/11 + signed 200/401/403/404 + 410 expired; API 136/136; browser flows 84/84 (0 console.error), viewports 169/169, routes 38/38, ID scan 22 màn/9076 ID (0 trùng/0 raw key), module toggle 8/8, smoke 13 màn; probe-824 15/15, probe-825 10/10; **83 ảnh mới 100%** (`qa-2026-12-23-r2`, 83/83 md5 duy nhất, cross-dir overlap 0) nhúng đủ; **`BUG-822..825` Verified**, 11 bug cũ Verified không hồi quy, `BUG-815` Open-Deferred theo PM decision; AC 34/34 Pass; 10 flow 10 Pass; verdict **Pass** | **Pass** (0 Critical/High mở; PM Gate DoD/Owner acceptance Pending) |
| 1.3 | 2026-12-23 | `sdlc-qa` | `origin/develop` `73cf7c4f` (merge PR #185 — `TASK-817`, `BUG-826`, `BUG-827`); image rebuild `2cd240a16994`/`89e4e732e2b6`; token `c7c511cb9cb9192e` | QA Retest vòng 3 theo `TASK-817` §4B: rebuild/redeploy backend+web giữ PostgreSQL/Redis/volume (4 container healthy); backend **148 test** trên DB/Redis QA4 riêng mới (`_qa4_crm`+`/3`, `_qa4_inv`+`/8`, `_qa4_be`+`/3`, `_qa4_core`+`/8`, `UnifiedSchemaRlsTest`, 4 contract harness `_807_*` deviation, `-Duser.timezone=UTC`); static/served==local 58/58 token `c7c511cb9cb9192e`; API 140/143 (3 Fail Finding A) + bổ sung `TENANT_OWNER` 9/9; browser 38/40 (2 Fail Finding B), 0 console.error, desktop `1440×1000` + mobile `390×844`; **20 ảnh mới 100%** (`qa-2026-12-23-r3`, 20/20 md5 duy nhất, cross-dir overlap 0) nhúng đủ; **`BUG-826` Verified**; **`BUG-827` Open** (đạt một phần: gán role holder 8/8 + fallback + 4/8 workflow duyệt được); phát hiện **Finding A** (High — hồi quy duyệt `CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE`) + **Finding B** (UI duyệt Hợp đồng/RMA không khả dụng, đề xuất Medium); PM đã cấp `BUG-828`/`BUG-829` + `TASK-818` (Dev fix `02ee7f33` chờ QA retest 1.4+); AC 33 Pass / 1 Fail (`AC-21`); 3 flow r3: 2 Pass / 1 Fail (R-02); verdict **Fail** | **Fail** (1 High mới `BUG-828` + `BUG-827` Medium Open; `BUG-826` Verified) |
| 1.4 | 2026-12-23 | `sdlc-qa` | `origin/develop` `a275a6cd` (merge PR #187 — `TASK-818`, `BUG-827`/`BUG-828`/`BUG-829`; local `802beffe`, tree trùng `205bbad6`); image rebuild `552c856d2e11`/`6c8bd25d66e4`; token `c7c511cb9cb9192e` | QA Retest vòng 4 theo work order PM: rebuild/redeploy backend+web giữ PostgreSQL/Redis/volume (4 container healthy, uptime 39h); `postdeploy-check` 11/11 (`sec:ctx` 11→0, token cũ role holder inbox 200, salesrep 403, SQL grant 7/1-4/0); backend CRM full suite **89/89 Pass** trên `openerp_test_s14_qa5_crm` + Redis `/9` (24 class gồm `CrmQaRetestRound3IntegrationTest` 6/6, `CrmWorkflowRoleUsersIntegrationTest` 3/3, `CrmRolePermissionIntegrationTest` 5/5, `CrmAuditApiIntegrationTest` 5/5, `CrmContractArApiIntegrationTest` 2/2, `CrmRmaApiIntegrationTest` 2/2); API **106/106 effective Pass** (105/106 + `api-perm-recheck` 1/1); static/served==local 58/58 token `c7c511cb9cb9192e` (host dist rebuild khớp image `crm main.js` `42f630b8…`, i18n `03eab2…`/`ee9d66…`); cache browser 5/5; browser `browser-r4` 44/48 + `fix-mobile-order` 8/8 + `recapture-r4` 3/3; **30 ảnh mới 100%** (`qa-2026-12-23-r4`, 30/30 md5 duy nhất, cross-dir overlap 0) nhúng đủ; **`BUG-827`/`BUG-828`/`BUG-829` Verified**, `BUG-826` + `BUG-810..814`/`BUG-816..825` không hồi quy, `BUG-815` Open-Deferred; phát hiện **OBS-01** → PM cấp **`BUG-830`** (workflow inbox 8×403 console.error/banner, Medium, Open) + **OBS-02** → **`BUG-831`** (badge role `CRM_ADMIN` raw code TopBar, Low, Open) + **`TASK-819`** (`In Progress`, dispatched Dev); AC 34/34 Pass; 3 flow R-04…R-06 Pass; verdict **CONDITIONAL** | **CONDITIONAL** (phạm vi retest Pass; 0 Critical/High mở; `BUG-830`/`BUG-831` Open + `TASK-819` In Progress) |
| 1.5 | 2026-12-23 | `sdlc-qa` | `origin/develop` `71fb4c78` (merge PR #190 — `TASK-819`, `BUG-830`/`BUG-831`; local `82a09249`, tree trùng `fcd2ad9b`); image web rebuild `a11a8a7c188c`, backend giữ `552c856d2e11`; token `c7c511cb9cb9192e` | QA Retest vòng 5 theo work order PM: rebuild/redeploy web giữ PostgreSQL/Redis/volume (4 container healthy, uptime 41h); `static-check-r5` **67/67 Pass** (served==image, host dist rebuild khớp, token `c7c511cb9cb9192e`, 404/SPA/old-cache, `ROLE_*` vi/en host+mobile); cache browser **5/5 Pass** trên route sạch (`contracts`/`orders`); API **123/123 Pass** trên PostgreSQL/Redis thật (login 11, permission/boundary 34, workflow 33, bug829 6, fallback 8, regression 7, fixture/ui-fixture 19); browser `browser-r5` **117/117 Pass** (0 `console.error`, 34 ảnh) — `BUG-830` Verified (inbox role holder chỉ gọi inbox, 0 403/console/banner, chỉ tab inbox, duyệt/từ chối `CREDIT_LIMIT_CHANGE`/`CUSTOMER_MERGE` desktop+mobile, admin 5 tab + flows/builder/runs/reports); `BUG-831` Verified (TopBar desktop + mobile nav drawer nhãn role i18n vi/en cho 5 role `_`, chuyển ngôn ngữ UI, 17 key `ROLE_*`, stable ID); regression `BUG-827`/`BUG-828`/`BUG-829` + order/contract/RMA drawer + Leads/Customer360/auditor/mobile Pass; **37 ảnh mới 100%** (`qa-2026-12-23-r5`, 37/37 md5 duy nhất, cross-dir overlap 0) nhúng đủ; phát hiện **OBS-03** (đề xuất Medium, PM chưa cấp ID — race `CrmSlaService.evaluateReceivables` → HTTP 500 `aging/customers` + 1 console.error lần đầu có khoản quá hạn; tái hiện 2 constraint violation; ngoài phạm vi `TASK-819`, workaround reload); `BUG-815` Open-Deferred; AC 34/34 Pass (ghi chú OBS-03); 3 flow R-07…R-09 Pass; verdict **CONDITIONAL** | **CONDITIONAL** (phạm vi `TASK-819` Pass; 0 Critical/High mở; OBS-03 chờ PM cấp ID/quyết định) |
| 1.6 | 2026-12-28 | `sdlc-qa` | `origin/develop` `71fb4c78` (local `82a09249`, tree trùng `fcd2ad9b`); working tree `TR-S14-001` modified (1.5 → 1.6), `BUG-832` + `evidence/qa-2026-12-23-r5/` untracked, chưa commit/push; không rebuild/redeploy, không chạy lại backend/browser | Cập nhật verdict sau PM decision 2026-12-28 (cấp `BUG-832` Medium `Open — Deferred` cho OBS-03: owner `sdlc-developer`, đích Sprint 15 backlog + Architect, workaround reload, không chặn QA Pass theo DoD; xác nhận `BUG-830`/`BUG-831` Verified): thay tham chiếu OBS-03 → `BUG-832` (§1/§5/§8/§9), cập nhật `BUG-830`/`BUG-831` sang Verified, giữ nguyên lịch sử 1.0–1.5 và toàn bộ bằng chứng; QA tự đối chiếu điều kiện Pass (0 Critical/High mở; AC 34/34 Pass; 3 flow R-07…R-09 Pass; evidence r5 37 ảnh nhúng đủ — tái kiểm md5: 37/37 duy nhất, 37/37 được tham chiếu, cross-dir overlap 0; 1 TR canonical) → **QA sign-off Pass**; `BUG-815` + `BUG-832` Medium Open-Deferred | **PASS** (QA sign-off phạm vi Sprint 14; 0 Critical/High mở; 2 Medium Open-Deferred có owner/đích/workaround) |
| 1.7 | 2026-12-28 | `sdlc-qa` | HEAD `aaeca82475bee8c435f787d2b87918aeaee9ceef` (branch `docs/sprint-14-tr-1-6-closure`); image backend `32e393e3c814` (digest sha256:32e3…) / web `e478fb3fdb43` (digest sha256:e478…); token served `c7c511cb9cb9192e`; host token `87d8c2df8df42cf7` (BUG-837 Low Deferred); working tree: TR 1.7, TP 1.2, BUG-833/834/838/839, TASK-820/813 + evidence r6, chưa commit/push | **QA retest vòng 6 theo work order PM (`TASK-820`/`BUG-833`/`BUG-834`):** rebuild/redeploy backend+web giữ PostgreSQL/Redis/volume (4 container healthy); host dist rebuild `HOST_WEB_BUILD_EXIT=0`; backend PG16/Redis7 thật bắt buộc `CrmWorkflowActorScopeIntegrationTest` 4/4 + `CrmQaRetestRound3IntegrationTest` 6/6 + `CrmWorkflowRoleUsersIntegrationTest` 3/3 = **13/13**, `WorkflowCrmContractsIntegrationTest` **8/8** (DB/Redis riêng `_qa6_crm` `/10`, `_qa6_wf` `/9`); full CRM suite `Crm*IntegrationTest` chạy bổ sung (§6.1); API **100/102**, browser **85/87**, static **71/71**, cache **6/6**; 22 ảnh r6 mới 22/22 md5 duy nhất/cross-dir overlap 0 nhúng đủ; **`BUG-833` + `BUG-834` Verified** (actor binding/không actor_user_id + scope gate/UI ẩn nút); **phát hiện mới `BUG-838` High** (tenant admin sửa global role `AR_ACCOUNTANT` ảnh hưởng tenant khác; live AR `scope=ALL` 200 31 task/instances 200/definitions 200; audit `IAM_ROLE_PERMISSION_UPDATE` bởi `qa-admin@example.com` tenant `qa-s22-demo`; GitHub #203) + **`BUG-839` Medium** (UI inbox 403 `WORKFLOW_SCOPE_FORBIDDEN` generic/no-MINE fallback; GitHub #204); `BUG-835`/`836`/`837` Low Deferred giữ nguyên; **verdict FAIL — QA KHÔNG sign-off**, AC 33 Pass/1 Fail (AC-01), closure BLOCKED; không sửa code sản phẩm/global role, không commit/push | **FAIL — QA không sign-off (còn 1 High `BUG-838` + 1 Medium `BUG-839` mới; `BUG-833`/`834` Verified)** |
| 1.8 | 2026-12-28 | `sdlc-qa` | HEAD `1a831c67e7db6ae6f899603d99ca634c3085ad36` (branch `docs/sprint-14-tr-1-6-closure`, "fix(iam,workflow): block tenant mutation of global role permissions and inbox 403 fallback"); image backend `801d7391a029` / web `2c16545223f1` (rebuild từ HEAD, giữ PostgreSQL/Redis/volume); token served `c7c511cb9cb9192e`; host dist không rebuild r7 (stale r6 `87d8c2df8df42cf7`) | QA retest vòng 7 theo work order PM sau `TASK-821`/`BUG-838`/`BUG-839` (Fixed — chờ QA retest) trên baseline `1a831c67`: backend PG 16/Redis 7 thật DB/Redis QA7 riêng — `GlobalRolePermissionIsolationApiTest` 3/3 + IAM regression 16/16 (`openerp_test_s14_qa7_iam` + Redis `/12`), `WorkflowCrmContractsIntegrationTest` 8/8 (`_qa7_wf` + `/10`), full CRM suite `Crm*IntegrationTest` 25 class / 93 test Pass (`_qa7_crm` + `_qa7_append/_qa7_backfill/_qa7_rls` + `/9`), 0 Fail/Error/Skipped, không dừng giữa chừng; API `api-r7` **124/124** (AR 27 JWT+SQL, `inbox?scope=ALL` 403 params đúng, instances/definitions 403, invalid 400, admin/admin2 ALL 200 34=SQL, 4 role holder 403; **live cross-tenant** `qa-s22-demo` admin + `qa-s14-crm` admin PUT global `AR_ACCOUNTANT` → 409 `IAM_SYSTEM_ROLE_IMMUTABLE`, global role 27→27, AR 27, audit SUCCESS không tăng, tenant-owned role 201/PUT 200/delete 200; `auth/me` 404 observation); browser `browser-r7` **103/104** (0 app console.error; `BUG-839` Verified — mock vi/en, admin desktop fallback `mineBefore=1`/`mineAfter=2` `restoredTasks=4`, mobile fallback, **real API 403** role tenant tạm revoke `instance:read` → reset MINE + reload 200 + alert vi; role holder ẩn btn4/chỉ MINE; admin ALL 200; regression R10/R11 56+19 checks; **1 Fail** `R12.i18n.scope-forbidden.fallback-mobile-layout` `touch=54/bad=1` → **`BUG-840` Medium mới** nút đóng banner 52×15px + thiếu `id`, GitHub #206, PM tạo `TASK-822` #207); static `static-check-r7` **71/71** (served==image 100%, index `394ed13d…`, token `c7c511cb9cb9192e`, headers no-cache/immutable, 404 module không SPA, old-cache 200/304, i18n host/workflow 5060/5060 crm 6657/6657; host workflow `main.js` stale); cache **6/6**; fixtures **8/8**; evidence r7 25 ảnh mới 100% md5 duy nhất/cross-dir overlap 0 nhúng đủ §4.19 Hình 190–214 + 6 JSON; `BUG-838`/`BUG-839` **Verified**, `BUG-833`/`BUG-834`/`TASK-820` giữ Verified; `BUG-840` Open-Medium; verdict **FAIL — QA không sign-off** (0 Critical/High mở nhưng còn 1 check Fail + `BUG-840`; AC 33 Pass / 1 Fail AC-20); không sửa code sản phẩm, không commit/push | **QA retest vòng 7 FAIL/không sign-off — `BUG-838`/`BUG-839` Verified; 0 Critical/High mở; còn `BUG-840` Medium mới + 1 check Fail; `TR-S14-001` 1.8** |
| 1.9 | 2026-12-28 | `sdlc-qa` | HEAD `a4a98b5fc724e5617b8312fbc15ac5ded48fb88e` (branch `docs/sprint-14-tr-1-6-closure`, "fix(workflow): add mobile 40px touch targets and stable IDs for banner close buttons"); image backend `15de0cfab7e3` / web `100523df1343` (rebuild từ HEAD, giữ PostgreSQL/Redis/volume); token served `c7c511cb9cb9192e`; host dist không rebuild r8 (stale r6 `87d8c2df8df42cf7`) | QA retest vòng 8 theo work order PM sau `TASK-822`/`BUG-840` (Fixed — chờ QA retest) trên baseline `a4a98b5f`: rebuild/redeploy backend+web giữ PostgreSQL/Redis/volume (4/4 healthy); backend PG 16/Redis 7 thật DB/Redis QA8 mới — `GlobalRolePermissionIsolationApiTest` 3/3 (`openerp_test_s14_qa8_iam` + Redis `/12`), `CrmWorkflowActorScopeIntegrationTest` 4/4 (`_qa8_crm_actor` + `/9`), `WorkflowCrmContractsIntegrationTest` 8/8 (`_qa8_wf` + `/10`) = **15/15** 0 Fail/Error/Skipped, reference full CRM suite r7 25 class / 93 test Pass + IAM regression 16/16 giữ nguyên (backend source giống hệt `1a831c67`); API `api-r8` **124/124** (AR 27 JWT+SQL, `inbox?scope=ALL` 403 params đúng, instances/definitions 403, invalid 400, admin/admin2 ALL 200 39=SQL, cross-tenant PUT global `AR_ACCOUNTANT` 409 `IAM_SYSTEM_ROLE_IMMUTABLE`, global role 27→27, audit SUCCESS 1→1, tenant-owned role 201/PUT 200/delete 200, spoof 403, non-assignee 403, T1–T4 OK, boundary 403/200, settings restore false; fixtures **8/8**, top-up **2/2**); browser `browser-r8` **156/156** (0 app console.error; 7 mock-console HTTP 403 dự kiến) — **`BUG-840` Verified**: `#workflow-screen-btn-close-error`/`-success` unique chọn bằng `#id`, mobile `67.8×40px` (≥40×40, `touchAudit` 0 bad mọi luồng), desktop `67.8×32`/`67.3×32`, click đóng xóa banner, i18n vi/en đúng, mock 403 vi/en desktop+mobile, fallback admin desktop+mobile, **real API 403 desktop+mobile** (role tạm `QA8_REVOKE_*` cấp rồi thu hồi `workflow:instance:read` → reset MINE + reload 200 + alert vi `restoredTasks=23`, cleanup role 200 CFO về 34), success banner en mock + CRM_ADMIN/CFO thật vi; regression R-10…R-15 (admin ALL 200, role holder ẩn btn4/chỉ MINE, merge/credit-limit/order approve/reject payload không `actor_user_id`, regression CRM); static `static-check-r8` **71/71** (served==image 100%, workflow `main.js` `389d1de8…`/crm `759465b1…`, token `c7c511cb9cb9192e`, headers no-cache/immutable, 404 module không SPA, old-cache 200/304; host stale r6 ghi §8); cache **6/6**; evidence r8 **28 ảnh mới** 100% md5 duy nhất/cross-dir overlap 0 vs 5215 PNG docs + 7 JSON nhúng đủ §4.20 Hình 215–242; `BUG-840` **Verified**, `BUG-838`/`BUG-839`/`BUG-833`/`BUG-834`/`TASK-820`/`TASK-821` Verified giữ nguyên; `BUG-815`/`832` Medium + `BUG-835`/`836`/`837` Low Open-Deferred giữ nguyên; verdict **PASS — QA sign-off phạm vi Sprint 14** (0 Critical/High mở; AC 34/34 Pass); không sửa code sản phẩm, không commit/push | **QA retest vòng 8 PASS — QA sign-off phạm vi Sprint 14 (0 Critical/High mở; AC 34/34 Pass; `BUG-840` Verified; Medium/Low Deferred theo PM decision); `TR-S14-001` 1.9** |
| 1.10 | 2026-12-28 | `sdlc-qa` | HEAD `dbc7256b0b7a23373012d6358f99c0f0eb0fee78` (branch `docs/sprint-14-tr-1-6-closure`, "fix(crm): bind approval-action task_id to entity open workflow link (IR-09/BUG-841, TASK-823)"); image backend `7658f25155ab` / web `1980cdac4640` (rebuild từ HEAD, giữ PostgreSQL/Redis/volume); token served `c7c511cb9cb9192e`; host dist không rebuild r9 (stale r6 `87d8c2df8df42cf7`) | QA retest vòng 9 theo work order PM sau `TASK-823`/`BUG-841` (Fixed — chờ QA retest) trên baseline `dbc7256b`: rebuild/redeploy backend+web giữ PostgreSQL/Redis/volume (4/4 healthy); diff `4190a05c..dbc7256b` chỉ 5 service CRM + 2 test CRM + docs ADR/DES/items/review; backend PG 16/Redis 7 thật DB/Redis QA9 mới — full CRM `Crm*IntegrationTest` **26 class / 100 test Pass** (gồm `CrmApprovalTaskBindingIntegrationTest` 7/7) trên `openerp_test_s14_qa9_crm` + `_qa9_append`/`_qa9_backfill`/`_qa9_rls` + Redis `/9`, `WorkflowCrmContractsIntegrationTest` **8/8** trên `_qa9_wf` + `/10`, `GlobalRolePermissionIsolationApiTest` **3/3** trên `_qa9_iam` + `/12`, 0 Fail/Error/Skipped, BUILD SUCCESS; API `api-r9` **170/170** (124 regression giống r8 + **46/46 IR-09**: 15 negative same-role/cross-role → 400 `CRM_VALIDATION_FAILED` `task_id`/`VALIDATION_INVALID` snapshot không đổi, 8 thiếu `task_id` → 400 `VALIDATION_REQUIRED`, 4 task `COMPLETED` → 400 `VALIDATION_INVALID`, 8 happy path → 200 `ACTIVE`/`APPROVED`/`APPROVED_WAIT_INVENTORY`/`REVERSED`, 1 không open link → 409 `CRM_WORKFLOW_LINK_NOT_FOUND` link khôi phục `OPEN`); browser `browser-r9` **156/156** (0 app console.error; 7 mock-console 403 dự kiến; fixture UI r9 mới 8/8); static `static-check-r9` **71/71** (served==image 100%, token `c7c511cb9cb9192e`, 11/11 main+styles, 4 i18n, headers, 404 module, old-cache); cache `cache-check-r9` **7/7** (fresh/warm/old-token/persistent + warm fixture state r9 `05a1de8f`/`COMPLETED`); evidence r9 **28 ảnh mới** 100% md5 duy nhất/cross-dir overlap 0 vs 5243 PNG docs + 7 JSON nhúng đủ §4.21 Hình 243–270; `BUG-841` **Verified**, `BUG-838`/`BUG-839`/`BUG-833`/`BUG-834`/`BUG-840`/`TASK-820`/`TASK-821` Verified giữ nguyên; `BUG-815`/`832` Medium + `BUG-835`/`836`/`837` Low Open-Deferred giữ nguyên; verdict **PASS — QA sign-off phạm vi Sprint 14** (0 Critical/High mở; AC 34/34 Pass; R-19/R-20/R-21 Pass); không sửa code sản phẩm, không commit/push | **QA retest vòng 9 PASS — QA sign-off phạm vi Sprint 14 (0 Critical/High mở; AC 34/34 Pass; `BUG-841` Verified; Medium/Low Deferred theo PM decision); `TR-S14-001` 1.10** |

| 1.11 | 2026-12-28 | `sdlc-qa` | HEAD `c6d55568280b05d2a075560797084096938c99d3` (branch `fix/sprint-14-carryover-bugs`, "fix(sprint-15): resolve Sprint 14 carry-over bugs BUG-815/832/835/836/837"); image backend `434312fe9ab4` / web `498f3b72076d` (rebuild từ HEAD, giữ PostgreSQL/Redis/volume, host rebuild mới 531.0s); token `eaaea3ae5f4fdd25`; Flyway `V12.15.1`; DB/Redis QA10 mới (container `qa10-redis` riêng) | QA retest vòng 10 carry-over Sprint 14→15 theo work order PM: rebuild/redeploy backend+web giữ PostgreSQL/Redis/volume; host rebuild `node scripts/build-web-sme.mjs` exit 0; migration/RLS/Entity Registry V12.15.1 verified (`bin_allocations jsonb` nullable, `chk_res_bin_allocations_array`, RLS t/t + policy 1 + grants, `binAllocations`); backend PG 16/Redis 7 thật QA10 mới — inventory full **19 class / 60 test Pass** (gồm `InventoryBinReservationIntegrationTest` 6/6) + CRM full **28 class / 102 test Pass** (gồm `CrmSalesOrderBinModeIntegrationTest` 1/1, `CrmReceivablesAgingConcurrencyIntegrationTest` 1/1), 0 Fail/Error/Skipped, BUILD SUCCESS; API targeted `api-r10` **47/47** (BUG-815 35: SIMPLE/FULL_TREE/NONE availability 5, confirm qty4 200 CONFIRMED/STOCK_RESERVED + `bin_allocations` A:3/B:1, cancel 200 CANCELLED/RELEASED buckets, qty6 422 `available=5 requested=6` DRAFT; NONE regression `bin_allocations=null` 200; BUG-832 11: 5 vòng song song/burst 12 request 200, processed 2/outbox 2/dup 0, 0 duplicate/ERROR/500 log, reload ổn định; login 1); BUG-836 docs cross-check 6/6 + code diff 0; static `static-check-r10` **36/36** (image dist vs host vs served 435/435, token `eaaea3ae5f4fdd25`, index md5 `800be146…`, root selectors 833/833 hostOnly=0/imageOnly=0, 11/11 module main+styles + selector diff 0, 4 utility shared, headers no-cache/immutable, old-cache/404/SPA); cache `cache-check-r10` **9/9** (fresh Receivables parallel aging 200/200 rows 43, warm reload, old-token 200 len 82778, stale ETag 200, persistent contracts DCL 174ms, BUG-832 C/D processed 2/outbox 2/dup 0); browser `browser-r10` **42/43** (1440×1000/1366×768/840×700/390×844; CRM leads/customers/orders/receivables + inventory home/stock + core modules + employee shadow DOM + roles; 0 app console.error, overflow 0, touch 0 bad; **1 Fail `browser.390x844.crm-receivables`** — h1 width 0/cao 260 13 dòng, header 273px, footer 875–985 >844, non-scrollable; old truncate CSS runtime-only header 53/footer 725–835); evidence r10 **16 ảnh mới** 100% md5 duy nhất/cross-dir overlap 0 vs 5271 PNG docs + 9 JSON/TXT + manifest nhúng đủ §4.22 Hình 271–286; `BUG-815`/`BUG-832`/`BUG-836`/`BUG-837` **Verified**, `BUG-835` **Fail** + regression mới đề xuất `BUG-842` High/`TASK-829`; 4/5 ticket Verified; **verdict FAIL — QA không sign-off retest carry-over**; Sprint 14 closure 1.10 giữ nguyên; không sửa code sản phẩm/không commit/push | **QA retest vòng 10 FAIL/không sign-off retest carry-over — 4/5 Verified (`BUG-815`, `BUG-832`, `BUG-836`, `BUG-837`); `BUG-835` Fail + regression High đề xuất `BUG-842`/`TASK-829`; `TR-S14-001` 1.11** |
| 1.12 | 2026-12-28 | `sdlc-qa` | HEAD `0f9a9ed0bb36699044e64106f86f0ea6a4b043b1` (branch `fix/sprint-14-carryover-bugs`, "fix(shared-ui): prevent PageHeader title collapse on mobile with action buttons (BUG-842/TASK-829)"); image backend `434312fe9ab4` / web `6f131b91b6d6` (web rebuild từ HEAD; backend giữ nguyên source 0 diff); token `d4c0b063f94a0b0e`; host rebuild 191.3s; Flyway `V12.15.1` | QA retest vòng 11 carry-over Sprint 14→15 theo work order PM sau fix `BUG-842`/`TASK-829` (baseline `0f9a9ed0`, giữ lịch sử 1.0–1.11): diff `c6d55568..0f9a9ed0` 42 file, code sản phẩm duy nhất `page-header.component.html` (2 dòng `min-w-24` + `max-w-full`), backend source 0 file đổi; rebuild/redeploy web (host 191.3s + image `6f131b91b6d6`) giữ PostgreSQL 16/Redis 7.2/volume (4/4 healthy; Flyway `V12.15.1`); backend r10 162 test kế thừa (`results-backend-carryforward.json`); API targeted `api-r11` **47/47** (login 1 + BUG-815 35 fixture mới SIMPLE/FULL_TREE/NONE + BUG-832 11 parallel 5 vòng/burst 12 request 200 ~305ms, processed 2/outbox 2/dup 0, 0 duplicate/500; BUG-836 docs cross-check 6/6 + code diff 0); static `static-check-r11` **37/37** (host==image==served 435/435, token `d4c0b063f94a0b0e`, index md5 `48f7d108…`, root styles 74,638B selectors 834/834 0 diff, 11 module 0 diff, 6 utility gồm `min-w-24`/`max-w-full` root+11 module, headers no-cache/immutable, old-cache/304/404/SPA, i18n parity 5060/5060 + 6657/6657); cache `cache-check-r11` **9/9** (fresh G/H parallel 200/200 rows 51, warm scrolled state, old-token 82,824B, stale ETag, persistent orders DCL 110ms, processed 2/outbox 2/dup 0, log dup 0); browser `browser-r11` **95/95** (18 màn × 4 viewport = 14 CRM + inventory 2 + core modules/roles, 840×560 2, employee 2 + locale-en, mobile settings redirect; 0 app console.error, overflow 0, touch 0 bad, 0 raw key/emoji); **`BUG-842` High Verified** (Receivables mobile `390×844` h1 144×20/1 dòng "Công nợ phải thu", header 81px, footer 725–835 visible, overflow 0, touch 81/0, 0 console); **`BUG-835` Low Verified** (Leads mobile 85×60/3 dòng, desktop 186×20, rail 840×700 150×40); `BUG-815`/`BUG-832`/`BUG-836`/`BUG-837` Verified giữ; evidence r11 **26 ảnh mới** + 8 JSON/TXT + manifest (26/26 PNG md5 duy nhất, 34/34 file unique, cross-dir overlap 0 vs 5783 file docs) nhúng đủ §4.23 Hình 287–312; 0 Critical/High mở; **verdict PASS — QA sign-off retest carry-over PASS** (PM verified 2026-12-28; GitHub Closed; PR #221 open; không sửa code sản phẩm/không commit/push); Sprint 14 closure 1.10 giữ nguyên; `TR-S15-001` vẫn Reserved | **QA retest vòng 11 PASS — QA sign-off retest carry-over PASS (6/6 Verified; 0 Critical/High mở; AC 34/34; `TR-S14-001` 1.12)** |
