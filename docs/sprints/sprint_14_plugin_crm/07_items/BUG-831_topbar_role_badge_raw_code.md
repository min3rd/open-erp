# [BUG-831] TopBar hiển thị badge role raw code `CRM_ADMIN` (không qua i18n) (`OBS-02`, Low)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `BUG-831` / Bug i18n shared TopBar (`OBS-02`) / Sprint 14 — `sprint_14_plugin_crm` (2026-12-23) |
| Severity / trạng thái | **Low** / **Open** — QA retest vòng 4 (`TR-S14-001` 1.4) trên baseline `origin/develop` `a275a6cd` (PR #187); chờ `sdlc-developer` fix |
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

## 5. Liên kết

- QA: [`TR-S14-001`](../08_testing/01_TR-S14-001_crm_module_acceptance.md) 1.4 OBS-02.
- Liên quan: [`BUG-830`](./BUG-830_workflow_inbox_403_console_errors_for_role_holders.md) (`OBS-01`), [`TASK-819`](./TASK-819_crm_qa_retest_round4_fixes.md).
