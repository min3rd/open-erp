# [FEAT-89] Module Mua Hàng & Cung Ứng (`purchasing`, Module #12 In-Process)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `FEAT-89` / Feature / Sprint 15 (`sprint_15_plugin_purchasing`) |
| GitHub Issue | #222 (https://github.com/min3rd/open-erp/issues/222) |
| Severity / trạng thái | **High** / **Ready for Closure (Self-reviewed — PR Open Pending Merge)** |
| Owner / reviewer | `sdlc-pm` + `sdlc-architect` + `sdlc-developer` / `sdlc-qa` |
| Cập nhật / baseline | 2027-01-01 / nhánh `feat/sprint-15-purchasing` từ `origin/develop` `bc70675a` |
| Nguồn / xác nhận | [CONF-S15-001](../04_confirmation/01_CONF-S15-001_sprint_15_scope_and_ac.md) v1.0 APPROVED (2026-11-15) + Delta v1.1 (`AC-24..27`); chỉ thị người dùng `2027-01-01` ("/goal hoàn thiện sprint 15 và tạo PR đi nhé") |

## 1. Mục tiêu

Xây dựng trọn vẹn **Module Quản Lý Mua Hàng & Cung Ứng (`purchasing`, Module #12 in-process)** theo chu trình **Procure-to-Pay (`P2P`)** trên kiến trúc **Modular Monolith SME (`ADR-S22-001` 1.0)** — 41 bảng `pur_*` schema `public` + RLS fail-closed, 6 seeder Lớp A/B (`SME Starter Pack` + `Công ty Minh An`), giao tiếp liên module in-process qua `api/` + outbox, và giao diện web/mobile same-origin `/modules/purchasing/main.js` phủ `SCR-S15-00..16`.

## 2. Danh sách Task Con

- [`TASK-830`](./TASK-830_purchasing_core_registry_and_flyway_schema.md) — Core registry (`ModuleKey.PURCHASING`), `pu-purchasing`, Flyway `V12.16.0` (41 bảng `pur_*` + RLS + append-only) & `V12.17.0`
- [`TASK-831`](./TASK-831_purchasing_cross_module_inprocess_contracts.md) — Hợp đồng in-process `api/` & seeders (`inventory`, `crm`, `form`, `workflow`, `document-template`, `catalog`, `in-app-notification`)
- [`TASK-832`](./TASK-832_purchasing_backend_foundation_entities_seeders.md) — Nền tảng `plugins/purchasing`: Enums/ErrorCodes/ResponseKeys, 41 entities `@RegisterEntity`, 41 repositories, tenancy, `PurSodGuard`, audit writer, RBAC & 6 seeders Lớp A/B
- [`TASK-833`](./TASK-833_purchasing_backend_sourcing_and_orders.md) — Backend dịch vụ & API: Supplier 360/Maker-Checker/KYC, AVL/Pricelist/Scorecard, Budgets (`SELECT FOR UPDATE`), PR/Consolidation, RFQ/Bid Matrix/BAFO, Blanket/Release PO, PO/Change Order/Schedules
- [`TASK-834`](./TASK-834_purchasing_backend_execution_ap_returns_settings.md) — Backend dịch vụ & API: GR Sync handler, SES (`SoD`), Landed Cost, Vendor Bill/3-Way Match/Override, Payments/Offset/Reversal, AP Ledger/Aging/Reports, Returns/Debit Notes/Refund, Audit 4 tầng, Settings/Starter Pack/Demo Data
- [`TASK-835`](./TASK-835_purchasing_frontend_web_mobile_ui.md) — Frontend `plugins/purchasing/web` (`op-purchasing-app`, `SCR-S15-00..16`, `@shared/*`, 100% i18n `vi`/`en`, Zero-Emoji, stable IDs, `build-web-sme.mjs`)
- [`TASK-836`](./TASK-836_purchasing_tests_qa_guides_and_pr.md) — Integration tests PostgreSQL/Redis thật, Docker SME build, Dual-Mode Browser QA (`TR-S15-001` canonical), Guides, `REV-S15-001` & PR
