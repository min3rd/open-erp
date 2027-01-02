# [FEAT-90] Module Thu Chi & Kế Toán Doanh Nghiệp (`accounting`, Module #13 In-Process)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `FEAT-90` / Feature / Sprint 17 (`sprint_17_plugin_accounting`) |
| GitHub Issue | #233 (https://github.com/min3rd/open-erp/issues/233) |
| Severity / trạng thái | **High** / **Done** |
| Owner / reviewer | `sdlc-pm` + `sdlc-architect` + `sdlc-developer` / `sdlc-qa` |
| Cập nhật / baseline | 2027-01-02 / nhánh `feat/sprint-17-accounting` từ `origin/develop` `5c3f2cf8` |
| Nguồn / xác nhận | [CONF-S17-001](../04_confirmation/01_CONF-S17-001_sprint_17_scope_and_ac.md) v1.0 APPROVED (2026-11-15) + Delta v1.1 (`AC-28..31`); chỉ thị người dùng `2027-01-02` ("/goal hoàn thiện sprint 17 và tạo PR đi nhé") |

## 1. Mục tiêu

Xây dựng trọn vẹn **Module Quản Lý Thu Chi, Ngân Quỹ & Kế Toán Doanh Nghiệp (`accounting`, Module #13 in-process)** trên kiến trúc **Modular Monolith SME (`ADR-S22-001` 1.0)** — **50 bảng `acc_*`** schema `public` + RLS fail-closed, 7 seeders Lớp A/B (`SME Starter Pack` + `Công ty Minh An`), giao tiếp liên module in-process qua `api/` + outbox, và giao diện web/mobile same-origin `/modules/accounting/main.js` phủ `SCR-S17-00..19` + 13 ngôn ngữ bản ngữ.

## 2. Danh sách Task Con

- [`TASK-837`](./TASK-837_accounting_core_registry_and_flyway_schema.md) — Core registry (`ModuleKey.ACCOUNTING`), `pu-accounting`, Flyway `V12.18.0` (50 bảng `acc_*` + RLS + append-only) & `V12.19.0`, `@shared/module-host`, enums & build pipeline
- [`TASK-838`](./TASK-838_accounting_cross_module_inprocess_contracts.md) — Hợp đồng in-process `api/` & outbox (`form` 8 `ACC_*` entity types, `workflow` 10 `accounting.*` keys, outbox consumer/publisher)
- [`TASK-839`](./TASK-839_accounting_backend_foundation_entities_seeders.md) — Nền tảng `plugins/accounting`: Enums/ErrorCodes/ResponseKeys/DTOs, 50 entities `@RegisterEntity`, 50 repositories, tenancy, `AccSodGuard`, audit 4 tầng, RBAC & 7 seeders Lớp A/B
- [`TASK-840`](./TASK-840_accounting_backend_treasury_advances_bank_arap.md) — Backend dịch vụ & API `FL01`–`FL05`: CFO Cockpit, Dual-Mode, COA, Quỹ/NH `VietQR`, Kỳ, Đầu kỳ, Thu/Chi 2 bước + `Storno`, Chuyển quỹ, Tạm ứng `141` / Hoàn ứng `GRID`, Sao kê `Split-View` / `FX`, `AR/AP` / `Offset` / `Payment Run`
- [`TASK-841`](./TASK-841_accounting_backend_gl_assets_vat_closing_fs_ipo.md) — Backend dịch vụ & API `FL06`–`FL14`: `Auto-Posting Matrix` / Inbox, `GL` / `Cost 154`, TSCĐ / `242`, `VAT`, Đóng sổ 8 bước / `229/352` / `CIT 243/347` / `911`, Hồ sơ BCTC `B01..B09` + `AJE/RJE`, Vốn / `EPS` / `RPT` / `TT202` / `TT96` / `IPO` / `IFRS`, Form & Doc Output fail-closed
- [`TASK-842`](./TASK-842_accounting_frontend_web_mobile_ui.md) — Frontend `plugins/accounting/web` (`op-accounting-app`, `SCR-S17-00..19`, `@shared/*`, 13/13 ngôn ngữ bản ngữ module + host Web/Mobile, Zero-Emoji, `0 .spec.ts`, stable IDs, `maxTopDelta=0px`)
- [`TASK-843`](./TASK-843_accounting_tests_qa_guides_and_pr.md) — Integration tests PostgreSQL 16/Redis 7 thật, Docker SME deploy, Live API + Dual-Mode Browser QA (`TR-S17-001` canonical), independent review `REV-S17-002`, 3 Guides, `REV-S17-001` & PR

## Kết quả nghiệm thu
- Trạng thái cuối: **Done** (2027-01-02).
- Kiểm chứng: [TR-S17-001](../08_testing/01_TR-S17-001_accounting_acceptance.md) (v1.1 PASS — `AccountingIntegrationTest` 4/4 PG16+Redis7, Arch/Registry 12/12, API 52/52, Browser R2 34/34) & [REV-S17-002](../09_review/02_REV-S17-002_independent_review.md) (0 Critical / 0 High mở).
