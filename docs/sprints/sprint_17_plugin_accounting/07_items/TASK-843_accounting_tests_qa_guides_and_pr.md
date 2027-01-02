# [TASK-843] Accounting PG16/Redis7 Tests, Docker SME Deploy, `TR-S17-001`, Review, Guides & PR

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-843` / Task / Sprint 17 (`sprint_17_plugin_accounting`) |
| GitHub Issue | #240 (https://github.com/min3rd/open-erp/issues/240) |
| Severity / trạng thái | **High** / **Done** |
| Parent / depends_on | `FEAT-90` / `TASK-837..842` |
| Owner / reviewer | `sdlc-qa` + `sdlc-pm` / Independent Reviewer |
| Write scope | `plugins/accounting/src/test/**`, `docs/sprints/sprint_17_plugin_accounting/{08_testing,09_review}/**`, `docs/06_user_guides/sprint_17_accounting_user_guide.md`, `docs/07_deployment_guides/accounting_deployment_guide.md`, `docs/08_developer_guides/accounting_developer_guide.md`, `docs/system/entity_registry/README.md`, `docs/project_management/*.md` |

## 1. Mục tiêu
- Kiểm thử `AccountingIntegrationTest` trên **PostgreSQL 16 + Redis 7 thật** (0 H2), `ModuleBoundaryArchitectureTest`, `ModuleRegistryTest`.
- Rebuild & redeploy Docker SME `backend` + `web`, xác nhận `served == local`, `Cache-Control: no-cache`, `openerp-build-token`.
- Live API QA + Dual-Mode Browser QA (Desktop VI/EN/JA/ZH-CN/AR-RTL, `1366x768`, `840x700`, Mobile `390x844`, alignment drawers, warm-cache) -> **một TR canonical `TR-S17-001`** nhúng đủ ảnh nghiệm thu.
- Independent read-only review `REV-S17-002` + sửa hết Critical/High, 3 Guides (`UG`/`DEP`/`DEV`), `REV-S17-001`, `check-docs.mjs` exit 0, đóng GitHub Issues sau khi Done, tạo PR về `develop` (không tự merge).

## 2. Tiêu chí kiểm chứng
- 0 Critical / 0 High mở; `TR-S17-001` PASS; `check-docs.mjs` exit 0; PR URL hợp lệ.

## Kết quả nghiệm thu
- Trạng thái cuối: **Done** (2027-01-02).
- Kiểm chứng: [TR-S17-001](../08_testing/01_TR-S17-001_accounting_acceptance.md) (v1.1 PASS — `AccountingIntegrationTest` 4/4 PG16+Redis7, Arch/Registry 12/12, API 52/52, Browser R2 34/34) & [REV-S17-002](../09_review/02_REV-S17-002_independent_review.md) (0 Critical / 0 High mở).
