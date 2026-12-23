# [BUG-831] TopBar hiển thị badge role raw code `CRM_ADMIN` (không qua i18n) (`OBS-02`, Low)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-831` / Bug i18n shared TopBar (`OBS-02`) / Sprint 14 — `sprint_14_plugin_crm` (2026-12-23) |
| Severity / trạng thái | **Low** / **Fixed — chờ QA retest** — `sdlc-developer` hoàn tất fix shared role label + i18n trên working tree nhánh `fix/sprint-14-r4-830-831` (base `origin/develop` `84e51fb7`, code baseline `a275a6cd`, 2026-12-23); chưa commit/push; chờ `sdlc-qa` retest `TR-S14-001` 1.5+ |
| Reporter / owner-agent / reviewer | `sdlc-qa` (QA retest vòng 4, `OBS-02`) / `sdlc-developer` / `sdlc-qa` retest cùng `TR-S14-001` (1.5+) |
| Cập nhật / baseline / môi trường | 2026-12-23 / `origin/develop` `a275a6cd` / PostgreSQL 16 + Redis 7 thật, stack QA local; image backend `552c856d2e11`, web `6c8bd25d66e4` |
| Input / dependency / write scope | `TR-S14-001` 1.4 §5 OBS-02; `CONF-S14-001` 3.0 `AC-19`; `ui_ux_standards.md` 100% i18n; write scope (dự kiến): `src/frontend/shared/components/topbar/**`, `src/frontend/shared/components/mobile-nav-drawer/**`, `src/frontend/web/public/i18n/{vi,en}.json`, `src/frontend/mobile/public/i18n/{vi,en}.json` (hoặc shared i18n), `plugins/crm/web/src/i18n/{vi,en}.json` nếu cần; không sửa migration cũ/AGENTS/rules/`.spec.ts` |

## 1. Hiện tượng và hệ quả

TopBar hiển thị badge role trực tiếp từ `auth.user()?.rbac_role || auth.user()?.role` (`topbar.component.html:15` `{{ role() || 'MEMBER' }}`) không qua i18n. Với role có dấu `_` như `CRM_ADMIN`, QA `scanText` bắt `rawKey=["CRM_ADMIN"]` trên ảnh `r4-09` (workflow inbox của `CRM_ADMIN`); `CFO`/`BRANCH_MANAGER` không bị (không có dấu `_` trong từ điển raw-key scan). Vi phạm 100% i18n; là hành vi sẵn có của shared TopBar, lộ ra khi role nghiệp vụ mới có dấu `_`.

## 2. Tái hiện (theo `TR-S14-001` 1.4 §5 OBS-02)

1. Đăng nhập user có role `CRM_ADMIN` (hoặc role code có dấu `_`).
2. Mở bất kỳ màn có TopBar (ví dụ `/apps/workflow`) → badge role hiển thị `CRM_ADMIN` raw.

## 3. Actual và expected

- **Actual:** badge role raw code `CRM_ADMIN`; `rawKey=["CRM_ADMIN"]`; ảnh `r4-09`.
- **Expected:** badge role hiển thị nhãn i18n `vi/en` cho mọi role code (tối thiểu các role hệ thống/tenant hiện hành: `TENANT_OWNER`, `TENANT_ADMIN`, `GENERAL_MANAGER`, `STAFF`, `VIEWER`, `TELESALES`, `SALES_REP`, `SALES_MANAGER`, `BRANCH_MANAGER`, `AR_ACCOUNTANT`, `CFO`, `CS_STAFF`, `AUDITOR`, `CRM_ADMIN`, `MEMBER`, role khác fallback an toàn), 0 raw key trên TopBar desktop/mobile; không vỡ layout/overflow; giữ stable ID; `i18n:check` + parity `vi/en` pass.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Phát hiện — `TR-S14-001` 1.4 (`OBS-02`, Low) trên `a275a6cd`, image `552c856d2e11`/`6c8bd25d66e4` | TopBar badge `CRM_ADMIN` raw; `rawKey=["CRM_ADMIN"]` | **Open** — QA verdict `CONDITIONAL`, chờ `sdlc-developer` fix + QA retest | `TR-S14-001` 1.4 §5 OBS-02; `results-browser-r4.json` `R4.inbox.merge.inbox-visible`; ảnh `r4-09`; `topbar.component.html:15`; `dashboard.component.html:6`; `settings-layout.component.html:5` |
| Fix Dev — `TASK-819` 1.0, baseline `origin/develop` `84e51fb7` (code `a275a6cd`) + working tree nhánh `fix/sprint-14-r4-830-831`; lệnh: `ng build web` (exit 0), `npm --prefix src/frontend/mobile run build` (exit 0), `npm run i18n:check` (exit 0, web/mobile `vi` 100% missing 0), `npm run audit:shared-ids` (PASS), `.tmp/dev-819-verify/verify-role-labels.mjs` (14/14) | Kỳ vọng: badge role trên TopBar desktop + mobile nav drawer hiển thị nhãn i18n `vi/en` cho mọi role code hiện hành (`TENANT_OWNER`, `TENANT_ADMIN`, `GENERAL_MANAGER`, `STAFF`, `VIEWER`, `TELESALES`, `SALES_REP`, `SALES_MANAGER`, `BRANCH_MANAGER`, `AR_ACCOUNTANT`, `CFO`, `CS_STAFF`, `AUDITOR`, `CRM_ADMIN`, `MEMBER`, thêm `SUPER_ADMIN`/`SUPPORT_ENGINEER`), fallback an toàn cho role custom không có key (không hiển thị raw code có `_`); 0 raw key trên TopBar desktop/mobile; giữ layout/overflow; stable ID | **Fixed — chờ QA retest** — (1) thêm `RoleLabelPipe` (`src/frontend/shared/i18n/role-label.pipe.ts`, export qua `@shared/i18n`) dịch key `ROLE_<CODE>` qua `I18nService.hasTranslation()`; key thiếu → humanize (`WAREHOUSE_KEEPER` → `Warehouse Keeper`), role rỗng → `ROLE_MEMBER`, không bao giờ render raw `UPPER_SNAKE`; (2) `TopbarComponent` (`topbar.component.html`) và `MobileNavDrawerComponent` (`mobile-nav-drawer.component.html`) dùng `{{ role() | roleLabel }}`, thêm stable ID `core-topbar-role-badge` / `core-mobile-nav-role-badge`; (3) thêm 17 key `ROLE_*` vào `src/frontend/web/public/i18n/{vi,en}.json` và `src/frontend/mobile/public/i18n/{vi,en}.json` (vi/en parity 100%, `i18n:check` exit 0); (4) kiểm chứng tĩnh: 17/17 role code có nhãn vi/en không chứa `_`, template không còn `role() || 'MEMBER'`, fallback humanize PASS | Files: `src/frontend/shared/i18n/role-label.pipe.ts` (mới), `src/frontend/shared/i18n/i18n.service.ts`, `src/frontend/shared/i18n/index.ts`, `src/frontend/shared/components/topbar/topbar.component.{ts,html}`, `src/frontend/shared/components/mobile-nav-drawer/mobile-nav-drawer.component.{ts,html}`, `src/frontend/web/public/i18n/{vi,en}.json`, `src/frontend/mobile/public/i18n/{vi,en}.json`; harness `.tmp/dev-819-verify/verify-role-labels.mjs`; báo cáo Dev `TASK-819` §4/§4B — 2026-12-23 |

## 5. Liên kết

- QA: [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.4 OBS-02.
- Liên quan: [`BUG-830`](./BUG-830_workflow_inbox_403_console_errors_for_role_holders.md) (`OBS-01`), [`TASK-819`](./TASK-819_crm_qa_retest_round4_fixes.md).
