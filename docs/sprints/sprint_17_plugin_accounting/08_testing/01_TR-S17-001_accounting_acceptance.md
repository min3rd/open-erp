# Báo Cáo Kiểm Thử Nghiệm Thu Sprint 17 — Module Thu Chi & Kế Toán (`accounting`, Module #13 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | `TR-S17-001` (báo cáo kiểm thử **canonical duy nhất** cho Sprint 17) |
| Phiên bản | `2.0` (cập nhật sau nâng cấp liên kết 11 module, xem trực tiếp Office WebApp, UI nghiệp vụ sâu, 348 keys × 13 locales & khắc phục `REV-S17-002 v2.0`) |
| Ngày thực hiện | `2027-01-02` |
| Sprint / Scope | Sprint 17 — `sprint_17_plugin_accounting` (`FEAT-90`, `TASK-837..843`, `AC-01..31`) |
| Nhánh / Baseline | `feat/sprint-17-accounting` (tách từ `origin/develop` `5c3f2cf8`, PR `#241`) |
| Docker Images | `openerp/openerp-web:sme-local` (`sha256:ecfca2747c8b5583b4160677e57c5dd172289e552c6ec5932811b565eb5e11bf`) · `openerp/openerp-backend:sme-local` (`sha256:4c5904491003fa82773fa549aea7fad30a1b6eed1160f05976c18cafed6e43dc`) |
| Build Token / Bundle | `openerp-build-token=aed72007dfdd1dc7` · `/modules/accounting/main.js` (`706.1 kB` / `723,065` bytes served SHA256 `eb83e14e6a175500`) |
| Kết luận QA | **PASS** — `0` Critical / `0` High mở; `AccountingIntegrationTest` **4/4 PASS** (PG16 + Redis 7 thật); Arch & Registry **12/12 PASS**; Live API v2 **28/28 PASS**; Dual-Mode Browser v2 **15/15 PASS (`0` console/page/bad-API errors, xem trực tiếp PDF không watermark `"NONE"` & CSV Univer grid trong Office WebApp, `12` ảnh r2)** |

---

## 1. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Nội dung | Kết quả |
| :--- | :--- | :--- | :--- |
| `1.0` (R1) | `2027-01-02` | API `52/52 PASS`; Browser R1 `31/34` — phát hiện route prefix `/settings/apps/accounting/...` và 150 key fallback tiếng Anh trên 11 locale ngoài VI/EN. | Reworked UI & i18n |
| `1.1` (R2 baseline) | `2027-01-02` | Sửa route parser + dịch bản ngữ 13 locale (`248` keys); khắc phục `1 Critical + 9 High` từ `REV-S17-002 v1.1` (`V12.20.0`, Storno GL, state guards, period unlock 4 mắt, real GL lines, fail-closed doc-output, CSV formula guard, non-plugged B01/B03). Backend **4/4 + 12/12 PASS**, Browser R2 **34/34 PASS (`25` ảnh r1)**. | PASS |
| **`2.0` (R3 canonical — hiện hành)** | **`2027-01-02`** | Nâng cấp liên kết thực tế **11 module hiện hữu** (`office-webapp`, `document-template`, `workflow`, `form`, `crm`, `purchasing`, `inventory`, `employee`, `org-structure`, `catalog`, `in-app-notification`), **xem trực tiếp PDF/DOCX/XLSX & CSV trên Office WebApp** (`@shared/office`), giao diện ERP giàu nghiệp vụ trên 20 màn hình (`SCR-S17-00..19`), **348 keys × 13 ngôn ngữ**, và khắc phục triệt để các phát hiện Round 2 từ [`REV-S17-002 v2.0`](../09_review/02_REV-S17-002_independent_review.md) (authenticated Blob download, `QuarkusTransaction.requiringNew()` cho outbox inbox, xóa lỗi watermark `"NONE"` trên PDF & định dạng tiền `%,.0f`, phân trang trọn vẹn, tenant guard notification, stable `#id`s). | **PASS** |

---

## 2. Kiểm Thử Backend & Kiến Trúc (PostgreSQL 16 + Redis 7 Thật, Cấm H2)

| Bộ kiểm thử | Môi trường | Kết quả | Chi tiết xác minh |
| :--- | :--- | :---: | :--- |
| `AccountingIntegrationTest` | PostgreSQL 16 (`openerp_test_s17`) + Redis 7 (`/10`) | **4/4 PASS** (`104.7s`) | `schemaAndRlsInvariants` (50 bảng `acc_*`, 50/50 `ENABLE+FORCE RLS`, 61 quyền idempotent); `endToEndAccountingAndStarterPack` (Lớp A/B Minh An, reset `XOA DEMO`, SoD `403`, downgrade `409`, opening balance cân bằng, bank `tx_hash`, VAT dedup `409`, FS `B01`/`B03`/`30` notes, EPS, TT96, IPO cap `409`, outbox idempotency); `cashLiquidityConcurrencyLock` (5 luồng song song `SELECT FOR UPDATE`); `hardeningSecurityAndLifecycleInvariants` (RLS chéo tenant, `SECURITY DEFINER`, append-only trigger, double-approve `409`, `HARD_LOCKED -> OPEN` `409`). |
| `ModuleBoundaryArchitectureTest` | JUnit 5 ArchUnit / AST | **6/6 PASS** (`2.918s`) | 13 modules, 240 entities (50 accounting `@RegisterEntity`), **7** JAX-RS resources accounting (gồm `AccountingLookupResource` & `AccountingExportResource`), allowlist CDI `api/` sạch (`document-template`, `form`, `workflow`, `crm`, `purchasing`). |
| `ModuleRegistryTest` | JUnit 5 | **6/6 PASS** (`0.061s`) | 13 modules, 254 module + 2 core = 256 quyền duy nhất, không trùng route/menu key. |
| Flyway live DB | `openerp-postgres-primary` | **PASS** | `V12.18.0`, `V12.19.0`, `V12.20.0` applied; 50/50 bảng `acc_*` `ENABLE+FORCE RLS`; 61 quyền `accounting:*`; tenant `accounting = ACTIVE`. |

---

## 3. Kiểm Thử API Live, Static Parity, Cross-Module & Exports (`results-api.json`)

Nguồn bằng chứng: [`evidence/qa-2027-01-02-r2/results-api.json`](./evidence/qa-2027-01-02-r2/results-api.json) — **28/28 PASS, 0 FAIL** (bổ sung cho baseline `52/52` ở [`evidence/qa-2027-01-02-r1/results-api.json`](./evidence/qa-2027-01-02-r1/results-api.json)).

- **Static parity & Cache:** `served_equals_container_dist` (`container=eb83e14e6a175500 == served=eb83e14e6a175500`, `723,065` bytes); `13/13` locale JSON HTTP 200 (`>= 340` keys/locale).
- **Bootstrap & Auto-seeding:** `POST /api/v1/accounting/settings/bootstrap-defaults` -> `status=200`, `tpl=10`, `wf=10`; `demo-data/seed` idempotent (`ALREADY_PRESENT`).
- **Liên kết 11 module:** `GET /lookups/module-links` (`count=11`), `/lookups/partners` (`count=5`), `/lookups/employees` (`count=1`), `/lookups/branches` (`count=5`), `/lookups/departments` (`count=1`), `/lookups/catalog/CURRENCY` (`200`), `POST /ar-ap/sync-sources` (`200`), `GET /inbox-events` (`count=2`).
- **Workflow thật:** `POST /payment-requests` + `POST /payment-requests/{id}/submit` -> `status=PENDING_APPROVAL`, mở `workflow_instance_id` thật (`f1b1c4ab-ab33-42d7-a3d4-1c6e2e3d49c5`).
- **Kết xuất thật PDF/DOCX/XLSX & lịch sử:** `render_PDF` (`24,126` bytes, `%PDF`), `render_DOCX` (`2,988` bytes, `PK`), `render_XLSX` (`3,876` bytes, `PK`), `doc.render_history` (`count=3`).
- **5 Export CSV UTF-8 BOM (chống formula injection):** `trial-balance.csv` (`217B`), `pnl.csv` (`230B`), `ar-ap-aging.csv` (`424B`), `vat-register.csv` (`230B`), `fs-dossier/{id}.csv` (`216B`) — tất cả HTTP `200`, `text/csv; charset=utf-8`.

---

## 4. Audit 13 Ngôn Ngữ Bản Ngữ, Zero-Emoji & Icon (`plugins/accounting/web`)

- `audit_acc_fe.mjs`: **`spec=0`, `emoji=0`, `usedIcons=38`, `badIcons=[]`, `i18nErr=0`, `hostErr=0`, `keys=348`** (`328` key merge vào bundle sau khi loại key menu đã có ở host).
- 13/13 locales đầy đủ (`vi, en, zh-CN, ja, ko, es, fr, de, pt-BR, ru, ar, th, id`), `missing=0`, `extra=0`, `empty=0`.

---

## 5. Kiểm Thử Trình Duyệt Dual-Mode v2 (`results-browser.json`)

Nguồn bằng chứng: [`evidence/qa-2027-01-02-r2/results-browser.json`](./evidence/qa-2027-01-02-r2/results-browser.json) — **15/15 PASS, 0 FAIL, `0` `console.error`, `0` `pageerror`, `0` `badApiCalls`**.

| Nhóm kiểm thử | Viewport | Kết quả | Chi tiết xác minh |
| :--- | :---: | :---: | :--- |
| Home + 11 Module Links + Office Quick Reports | `1440×900` | **PASS** | `links=11`, `h1Count=1`, `overflowPx=0`, `rawKeys=[]` |
| Rich Payment Request Drawer (`EntityPicker` + Org) | `1440×900` | **PASS** | `hasPartnerPicker=1`, `hasBranch=1`, `hasDept=1` |
| Render PDF + Nút Mở Office WebApp + Nút Tải Authenticated | `1440×900` | **PASS** | `officeHref` trỏ `/settings/apps/office-webapp?fileUrl=...`; `doc.download_button_http_200` (`status=200`, không `401`) |
| **Xem trực tiếp PDF trong Office WebApp** | `1440×900` | **PASS** | `DEMO-PC-001.pdf`, `officeHasError=false`, `canvasCount=1`, **0 watermark `"NONE"`**, định dạng tiền `12,500,000 VND` |
| **Xem trực tiếp CSV trong Office WebApp (Univer Excel)** | `1440×900` | **PASS** | `trial-balance.csv`, `csvErr=false`, `hasAccountHeader=true`, `canvasCount=3`, `csvStatus=200`, `csvHasRealNumbers=true` (`1121`/`511`, `500000000`) |
| Split-View Bank Recon, Posting Matrix Inbox, Closing 8 bước, FS Detail Drawer (B09 + AJE) | `1440×900` | **4/4 PASS** | `splitVisible=1`, `inboxVisible=2`, `clVisible=1`, `fsOpen=1` |
| Mobile `home` & `cashbook` | `390×844` | **2/2 PASS** | `h1Count=1`, `overflowPx=0`, `rawKeys=[]` |
| Runtime cleanliness | Tất cả | **3/3 PASS** | `consoleErrors=[]`, `pageErrors=[]`, `badApiCalls=[]` |

### Ảnh Nghiệm Thu v2 (Đủ 12 Ảnh Nhúng Từ `evidence/qa-2027-01-02-r2/`)

1. ![Tổng quan 5 KPI, báo cáo Office nhanh & 11 module liên kết](./evidence/qa-2027-01-02-r2/s17_v2_home_links.png)
2. ![Drawer Đề nghị Thu/Chi liên kết CRM/Purchasing & Org](./evidence/qa-2027-01-02-r2/s17_v2_req_picker_drawer.png)
3. ![Drawer Kết xuất chứng từ với nút Mở Office WebApp & Lịch sử](./evidence/qa-2027-01-02-r2/s17_v2_doc_drawer_office.png)
4. ![Xem trực tiếp chứng từ PDF DEMO-PC-001.pdf trong Office WebApp (không watermark NONE)](./evidence/qa-2027-01-02-r2/s17_v2_office_preview_pdf.png)
5. ![Xem trực tiếp Trial Balance CSV trong Office WebApp Univer Excel Grid](./evidence/qa-2027-01-02-r2/s17_v2_office_preview_csv.png)
6. ![Đối soát ngân hàng Split-View](./evidence/qa-2027-01-02-r2/s17_v2_bank_recon_split.png)
7. ![Ma trận định khoản & Hộp thư Outbox liên module](./evidence/qa-2027-01-02-r2/s17_v2_posting_inbox.png)
8. ![Sổ cái GL, Bút toán nhiều dòng & Export Office](./evidence/qa-2027-01-02-r2/s17_v2_gl_journal_tb.png)
9. ![Checklist đóng sổ 8 bước tương tác](./evidence/qa-2027-01-02-r2/s17_v2_closing_8step.png)
10. ![Chi tiết Hồ sơ BCTC: Thuyết minh B09, AJE/RJE & nút Office](./evidence/qa-2027-01-02-r2/s17_v2_fs_detail_b09.png)
11. ![Mobile 390x844 Tổng quan](./evidence/qa-2027-01-02-r2/s17_v2_mobile_home.png)
12. ![Mobile 390x844 Sổ quỹ](./evidence/qa-2027-01-02-r2/s17_v2_mobile_cashbook.png)

*(Ghi chú: 25 ảnh regression baseline v1.1 vẫn lưu nguyên tại `evidence/qa-2027-01-02-r1/` và đã đạt 34/34 PASS trên Desktop 1440×1000, 1366×768, 840×700, 4 ngôn ngữ EN/JA/ZH-CN/AR RTL và Mobile 390×844.)*

---

## 6. Ma Trận Nghiệm Thu `AC-01` – `AC-31`

| Nhóm AC | Tiêu chí | Bằng chứng | Kết quả |
| :--- | :--- | :--- | :---: |
| `AC-01`..`AC-05` | Dual-mode + COA, Số dư đầu kỳ, 5 KPI thanh khoản, Tách quỹ 2 bước & chặn âm, Chuyển quỹ nội bộ | `AccountingIntegrationTest`, `results-api.json`, ảnh r2 #1, #2, #12 | **PASS** |
| `AC-06`..`AC-10` | Tạm ứng 141 & Hoàn ứng, Sao kê ngân hàng Split-View `tx_hash`, FX, AR/AP Sync & Offset, Payment Run CSV | `AccountingIntegrationTest`, `results-api.json`, ảnh r2 #6 | **PASS** |
| `AC-11`..`AC-15` | Outbox idempotency (`QuarkusTransaction.requiringNew`), Giá thành 154, TSCĐ, VAT dedup `409`, Đóng sổ 8 bước & khóa kỳ 4 mắt | `AccountingIntegrationTest`, `AccountingOutboxEventHandler`, ảnh r2 #7–#9 | **PASS** |
| `AC-16`..`AC-18` | BCTC `B01`/`B02`/`B03`/`B09` (tính từ GL thật) + `AJE`, EPS `VAS 30`, RPT `VAS 26`, Hợp nhất `TT202`, `TT96`, IPO cap, IFRS | `AccountingIntegrationTest`, `AccountingFsAndIpoService`, ảnh r2 #10 | **PASS** |
| `AC-19`..`AC-20` | SoD `403`, Storno GL bất biến, append-only trigger chặn `DELETE`, audit 4 tầng | `AccountingIntegrationTest`, `V12.20.0`, `REV-S17-002 v2.0` | **PASS** |
| `AC-21`..`AC-24` | Form schema + **Doc output & CSV xem trực tiếp trên Office WebApp**, Authenticated download HTTP 200, 11 module links, 13 locales (`348` keys) & Zero-Emoji | `results-api.json` (28/28), `results-browser.json` (15/15), `audit_acc_fe.mjs`, ảnh r2 #3–#5 | **PASS** |
| `AC-25`..`AC-27` | Kiểm toán định lượng `BigDecimal`, Backend PG16 + Redis 7 thật (0 H2), Frontend 0 `.spec.ts` + Dual-Mode Browser QA | `AccountingIntegrationTest` (4/4), `ModuleBoundaryArchitectureTest` (6/6), `ModuleRegistryTest` (6/6) | **PASS** |
| `AC-28`..`AC-31` | Gói khởi tạo Lớp A (`8` forms, `10` templates, `10` workflows, `18` posting rules, COA) & Lớp B (`Công ty Minh An`) + reset `XOA DEMO` & `SECURITY DEFINER` tenant check | `AccountingIntegrationTest`, `V12.20.0`, `api.bootstrap_defaults` (`tpl=10 wf=10`) | **PASS** |
