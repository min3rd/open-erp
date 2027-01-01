# Biên Bản Review & Đánh Giá DoD Sprint 15 — Module Mua Hàng & Cung Ứng (`purchasing`)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | `REV-S15-001` |
| Phiên bản | `2.0` |
| Ngày | `2027-01-01` |
| Sprint | Sprint 15 — `sprint_15_plugin_purchasing` (`FEAT-89`, `TASK-830..836`) |
| Nhánh / Baseline | `feat/sprint-15-purchasing` (tách từ `origin/develop` `bc70675a`, cập nhật PR #230) |
| Nguồn ủy quyền | Chỉ thị người dùng `2027-01-01`: *"/goal hoàn thiện sprint 15 và tạo PR đi nhé"* + *"vẫn thiếu i18n cho các ngôn ngữ khác. nhiều modal các field bị lệch. hoàn thành các mục mở rộng sâu đi rồi đóng sprint"* |
| Independent Review | [`REV-S15-002`](./02_REV-S15-002_independent_review.md) (`research` read-only — `0` Critical, `0` High; các mục `M-02`/`M-03`/`M-04(a)`/`L-02`/`L-03` đã sửa & kiểm chứng lại) |
| Trạng thái Sprint | **`CLOSED` (`2027-01-01`)** — **PR #230: Open — Pending Owner merge to `develop`** *(không tự động merge)* |

---

## 1. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- |
| `1.0` | `2027-01-01` | Bản bàn giao đầu (API `31/31`, Browser R2 `32/32`, VI/EN, PR #230 mở). | `Ready for Closure` |
| **`2.0`** | **`2027-01-01`** | Hoàn tất 13 ngôn ngữ bản ngữ (`439` key × 13), căn chỉnh 13 drawer/form (`maxTopDelta=0px`), hoàn thành 4 mục mở rộng sâu, review độc lập `REV-S15-002`, sửa `M-02`/`M-03`/`M-04(a)`/`L-02`/`L-03`, kiểm chứng R3 API **35/35** & Browser **39/39** (`TR-S15-001` v2.0). | **`CLOSED`** *(PR #230 Open — Pending merge)* |

---

## 2. Tổng Kết Deliverables

| Item | GitHub Issue | Nội dung | Trạng thái |
| :--- | :---: | :--- | :--- |
| `FEAT-89` | [#222](https://github.com/min3rd/open-erp/issues/222) | Module `purchasing` #12 in-process (P2P end-to-end) | **Done** |
| `TASK-830` | [#223](https://github.com/min3rd/open-erp/issues/223) | `ModuleKey.PURCHASING`, `ModuleRegistry` (12 module, 36 permissions, icons chuẩn `ICON_DATA`), `pu-purchasing`, Flyway `V12.16.0` (41 bảng `pur_*` + RLS + append-only + `fn_pur_delete_demo_append_only`) & `V12.17.0` | **Done** |
| `TASK-831` | [#224](https://github.com/min3rd/open-erp/issues/224) | Cross-module CDI contracts (`InventoryPurchasingApi`, `CrmBackToBackDemandApi`, `FormDefinitionQueryApiImpl`, `WorkflowPurchasingDefinitions`) | **Done** |
| `TASK-832` | [#225](https://github.com/min3rd/open-erp/issues/225) | 41 `@Entity` (`@RegisterEntity`) + 41 repositories (`@PersistenceUnit("pu-purchasing")`), tenancy, `PurSodGuard`, RBAC seeder & `docs/system/entity_registry/README.md` | **Done** |
| `TASK-833` | [#226](https://github.com/min3rd/open-erp/issues/226) | Backend Supplier 360/Maker-Checker, AVL/Pricelist, Budgets (`SELECT FOR UPDATE`), PR, RFQ/Bid Matrix/BAFO, Blanket & PO | **Done** |
| `TASK-834` | [#227](https://github.com/min3rd/open-erp/issues/227) | Backend GR Sync, SES (`po_id` ownership fixed per `M-03`), Landed Cost, 3-Way Match, Payments/AP/Aging/Reports, Returns/Debit Notes, Audit 4 tầng, Starter Pack/Demo Data, Form Schema + Doc Render/Email/Download URL (hardened per `M-02`) | **Done** |
| `TASK-835` | [#228](https://github.com/min3rd/open-erp/issues/228) | Frontend `plugins/purchasing/web` đồng bộ `@shared/*` & `plugins/crm/web`, **13/13 ngôn ngữ bản ngữ (`439` key/locale)**, host Web+Mobile **13/13 × 18 key**, căn chỉnh pixel-perfect **13 drawer/form (`maxTopDelta=0px`)**, secondary drawers, `purchasing-form-schema`, `purchasing-doc-output-drawer` (13 ngôn ngữ từ `LANGUAGES`, default `currentLang()`), `purchasing-proof-capture` | **Done** |
| `TASK-836` | [#229](https://github.com/min3rd/open-erp/issues/229) | PG16/Redis7 tests, Docker SME images R3, `TR-S15-001` v2.0 (15 ảnh R3), `REV-S15-002` + remediation, 3 bộ Guides (`UG`/`DEP`/`DEV`), `REV-S15-001` v2.0 `CLOSED`, validate docs & cập nhật PR #230 | **Done** |

---

## 3. Kiểm Tra Cổng Chất Lượng (PM DoD Gate — `CLOSED`)

| Hạng mục kiểm tra | Trạng thái | Bằng chứng |
| :--- | :---: | :--- |
| 0 item `Critical` / `High` còn mở | **PASS** | `REV-S15-002`: **0 Critical, 0 High** |
| Kiểm thử backend PostgreSQL 16 + Redis 7 thật (không H2) | **PASS** | `PurchasingIntegrationTest` **3/3 PASS** (`PUR_TEST_EXIT=0`), `ModuleBoundaryArchitectureTest` **6/6 PASS**, `ModuleRegistryTest` **6/6 PASS** |
| API, 13 locale JSON & static cache | **PASS** | Live API QA R3 **35/35 PASS** (gồm 13/13 locale `200`, `M-02` `400`/`404`); `main.js` `755510` bytes, `Cache-Control: no-cache`, `openerp-build-token=6c987043fe8f45d9` |
| Dual-Mode Browser QA R3 (VI/EN/JA/ZH-CN/AR-RTL/Mobile) | **PASS** | `TR-S15-001` v2.0: **39/39 PASS**, `0` console/page errors, `0` overflow, `0` raw keys, `0` leaked EN, `h1=1`, **`maxTopDelta=0px` trên 13 drawer/form** |
| 13-locale i18n bản ngữ, Zero-Emoji, không `.spec.ts` | **PASS** | `439` key × 13 locale (`sameAsEn`: 0–8), host Web+Mobile 13×18 key, 0 emoji, 0 `.spec.ts`, 37/37 icon hợp lệ |
| Bộ 3 tài liệu (`User Guide` kèm ảnh, `Deployment Guide`, `Developer Guide`) | **PASS** | Cập nhật đồng bộ R3 trong `docs/06_user_guides/`, `docs/07_deployment_guides/`, `docs/08_developer_guides/` |
| Independent Reviewer | **PASS (with backlog)** | [`REV-S15-002`](./02_REV-S15-002_independent_review.md) — sửa xong `M-02`/`M-03`/`M-04(a)`/`L-02`/`L-03`; Medium/Low còn lại chuyển backlog minh bạch |
| Owner / Closure Directive | **RECORDED** | Chỉ thị trực tiếp `2027-01-01`: *"vẫn thiếu i18n cho các ngôn ngữ khác. nhiều modal các field bị lệch. hoàn thành các mục mở rộng sâu đi rồi đóng sprint"* |
| PR Merge vào `develop` | **Open — Pending Owner merge** | **PR #230** (`https://github.com/min3rd/open-erp/pull/230`) từ `feat/sprint-15-purchasing` -> `develop` — **không tự động merge** |

---

## 4. Backlog Theo Dõi Sau Đóng Sprint (`0` Critical / `0` High)

Xem chi tiết tại [`REV-S15-002`](./02_REV-S15-002_independent_review.md) và [`TR-S15-001` §6](../08_testing/01_TR-S15-001_purchasing_acceptance.md#6-khoảng-trống-độ-sâu--backlog-theo-dõi-rev-s15-002--0-critical--0-high-mở):
- `M-01` (Medium, `sdlc-developer`): persistence backend cho ảnh/chữ ký proof capture & `custom_fields_data`.
- `M-04(b)` (Medium, `sdlc-developer`): bộ chọn `po_line_id` trong Return create drawer.
- `M-05` (Medium, `sdlc-developer` Host): 11-locale parity cho các key host ngoài purchasing (`168` web, `86` mobile).
- `M-06` (Medium, `sdlc-qa`): E2E SMTP/Mailpit email, form schema fixture đã publish, browser spot-check 8 locale còn lại + `1366×768`/`840×700`.
- `L-01`, `L-03` (label), `L-04`, `L-05` (Low, hardening backlog).

## 5. Kết Luận

- **Trạng thái Sprint 15:** **`CLOSED` (`2027-01-01`)** theo chỉ thị trực tiếp Chủ dự án và DoD Gate **PASS** (`0` Critical / `0` High mở).
- **Trạng thái PR:** **PR #230 Open — Pending Owner merge to `develop`** (chưa merge tự động).
