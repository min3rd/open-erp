# [TASK-836] Integration Tests (PG/Redis thật), Dual-Mode Browser QA (`TR-S15-001`), Guides & PR

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-836` / Task / Sprint 15 (`sprint_15_plugin_purchasing`) |
| GitHub Issue | #229 (https://github.com/min3rd/open-erp/issues/229) |
| Severity / trạng thái | **High** / **Done (`CLOSED` — PR #230 Open, Pending Owner merge)** |
| Parent / depends_on | `FEAT-89` / `TASK-830..835` |
| Owner / reviewer | `sdlc-qa` + `sdlc-pm` / Owner |
| Write scope | `plugins/purchasing/src/test/**`, `docs/sprints/sprint_15_plugin_purchasing/08_testing/**`, `09_review/**`, `00_READING_GUIDE.md`, `docs/06_user_guides/**`, `docs/07_deployment_guides/**`, `docs/08_developer_guides/**`, `docs/project_management/**`, `docs/system/entity_registry/README.md` |

## 1. Mục tiêu
- JUnit 5 + RestAssured integration tests trên **PostgreSQL 16 + Redis 7 thật** (cấm H2): RLS tenant isolation, append-only triggers, module disabled 403, concurrency Budget & Blanket Cap (`>= 5` luồng song song), SoD (`userId != employeeId`), 3-Way Match & duplicate invoice, Demo Data seed/reset giữ dữ liệu thật, API contracts & invalid enum 400.
- Build Docker images SME (`backend`, `web`), deploy local, kiểm chứng `served == local`.
- Chạy Dual-Mode Browser QA (`1440×1000`, `1366×768`, `840×700`, `390×844`) end-to-end luồng P2P, chụp ảnh nghiệm thu, 0 `console.error`, 0 overflow, touch `>= 40px`.
- Xuất một TR canonical `TR-S15-001` nhúng ảnh, cập nhật User/Deployment/Developer guides, `REV-S15-001` (`Ready for Closure`), đồng bộ GitHub Issues và tạo PR về `develop`.

## 2. Tiêu chí kiểm chứng
- 100% test backend PASS, `ModuleBoundaryArchitectureTest` + `ModuleRegistryTest` + `TenantRlsCoverageTest` PASS, Dual-Mode QA PASS, `check-docs.mjs` 0 lỗi, PR mở sạch từ `feat/sprint-15-purchasing`.

## 3. Bằng chứng hoàn thành (2027-01-01)
- `PurchasingIntegrationTest` 3/3 PASS (PG16 + Redis 7 thật), `ModuleBoundaryArchitectureTest` 6/6 PASS, `ModuleRegistryTest` 6/6 PASS.
- Live API QA: **31/31 PASS** (`results-api.json`); Dual-Mode Browser QA R2: **32/32 PASS, 0 console/page errors, 0 raw i18n keys** (`results-browser.json`).
- Docker images: `openerp/openerp-backend:sme-local` (`sha256:d4a92feecf1bfaecf346daa65c3978cf8ca3e2c58605c8c7d43dab9bb92ba73c`), `openerp/openerp-web:sme-local` (`sha256:0688bd267845fe9783c4365372e71c2f77f541d3a7c6980d4e186378891d768f`).
- Tài liệu: [`TR-S15-001`](../08_testing/01_TR-S15-001_purchasing_acceptance.md) (13 ảnh nhúng), [`REV-S15-001`](../09_review/01_REV-S15-001_sprint_review.md) (`Ready for Closure`), User/Deployment/Developer guides đầy đủ.
- Cập nhật R3 & Closure (`2027-01-01`): [`REV-S15-002`](../09_review/02_REV-S15-002_independent_review.md) (`0` Crit/High, đã sửa `M-02`/`M-03`/`M-04(a)`/`L-02`/`L-03`), `PurchasingIntegrationTest` 3/3 PASS, Docker images R3 (`backend` `sha256:f0aa3ca3...`, `web` `sha256:4f578085...`), Live API QA R3 **35/35 PASS**, Browser QA R3 **39/39 PASS** (15 ảnh nhúng trong `TR-S15-001` v2.0), `REV-S15-001` v2.0 **`CLOSED`** (PR #230 Open — Pending Owner merge), cập nhật 3 bộ guides.
