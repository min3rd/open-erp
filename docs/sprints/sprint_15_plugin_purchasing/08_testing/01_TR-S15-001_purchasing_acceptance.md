# Báo Cáo Kiểm Thử Nghiệm Thu Sprint 15 — Module Mua Hàng & Cung Ứng (`purchasing`, Module #12 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | `TR-S15-001` (báo cáo kiểm thử **canonical duy nhất** cho Sprint 15) |
| Phiên bản | `2.0` |
| Ngày thực hiện | `2027-01-01` |
| Sprint / Scope | Sprint 15 — `sprint_15_plugin_purchasing` (`FEAT-89`, `TASK-830..836`, R3 13-locale i18n + aligned deep drawers + deep extensions) |
| Nhánh / Baseline | `feat/sprint-15-purchasing` (tách từ `origin/develop` `bc70675a`, cập nhật PR #230) |
| Người thực hiện | `sdlc-qa` (kiểm thử thực tế trên cụm Docker SME PostgreSQL 16 + Redis 7 thật) + review độc lập [`REV-S15-002`](../09_review/02_REV-S15-002_independent_review.md) |
| Docker Images (R3 final) | `openerp/openerp-backend:sme-local` (`sha256:f0aa3ca34e62d9d34e34d60204f00820d8df93b74fd1a5da7d1c05ea042032e6`) · `openerp/openerp-web:sme-local` (`sha256:4f5780852f99edf8da0e89868ede15d3c2b6e404935be3780e39ae095d0e10b7`) |
| Build Token / Static | `openerp-build-token=6c987043fe8f45d9` · `/modules/purchasing/main.js` `755510` bytes (`200 OK`, `Cache-Control: no-cache`) |
| Kết luận QA | **PASS (phạm vi đóng Sprint 15)** — `0` Critical / `0` High mở; API **35/35 PASS**, Browser R3 **39/39 PASS (`0` console/page errors, `maxTopDelta=0px`, `leakedEn=0`)**; Medium/Low follow-up ghi nhận trung thực tại §6 |

---

## 1. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Nội dung | Kết quả |
| :--- | :--- | :--- | :--- |
| `0.1` (nội bộ) | `2027-01-01` | Vòng 1 API (`31/31`) & Browser (`24/24`). Phát hiện thiếu đồng bộ layout `@shared/*`, token CSS, slot `page-header-actions`, vài key/typo i18n, 6 tên icon sidebar trong `ModuleRegistry.java`. | Reworked UI |
| `0.2` (nội bộ) | `2027-01-01` | Rebuild toàn bộ `plugins/purchasing/web` theo mẫu `plugins/crm/web` + sửa icon `ModuleRegistry.java`. Vòng 2 đầu `31/32` (Supplier 360 URL & lệch field DTO). | Reworked API↔DTO |
| `1.0` | `2027-01-01` | Đồng bộ 100% contract DTO/endpoint + 322 key merged VI/EN + thanh nút `XOA DEMO`. API `31/31 PASS`, Browser R2 `32/32 PASS` (13 ảnh `qa-2027-01-01-r2/`). | PASS (PR #230) |
| **`2.0` (canonical)** | **`2027-01-01`** | Bổ sung **13/13 ngôn ngữ bản ngữ (`439` key/locale)**, căn chỉnh pixel-perfect **13 drawer/form (`maxTopDelta=0px`)**, hoàn thành 4 mục mở rộng sâu (secondary entity drawers, `form` schema endpoint/component, `doc-output` & email drawer, `proof-capture` photo/signature pad), sửa finding **`REV-S15-002`** (`M-02`, `M-03`, `M-04(a)`, `L-02`, `L-03`), rebuild cả 2 image Docker. API **35/35 PASS**, Browser R3 **39/39 PASS** (15 ảnh mới `qa-2027-01-01-r3/`). | **PASS** |

---

## 2. Kiểm Thử Backend & Kiến Trúc (PostgreSQL 16 + Redis 7 Thật, Cấm H2)

| Bộ kiểm thử | Môi trường | Kết quả | Chi tiết xác minh |
| :--- | :--- | :--- | :--- |
| `PurchasingIntegrationTest` | PostgreSQL 16 (`openerp_test_s15`) + Redis 7 (`/9`) | **3/3 PASS** | `schemaAndRlsInvariants` (41 bảng `pur_*`, `tenant_id`, RLS `ENABLE/FORCE`, 6 bảng append-only); `endToEndPurchasingAndStarterPack` (seed/reset `XOA DEMO`, MST trùng `409`, bank hold `409`, 3-way match `BLOCKED_MISMATCH`, hóa đơn trùng `409`, phân bổ Landed Cost `100%`, `getFormSchema("PUR_PO", null)`, invalid entity `400`, invalid email `400`); `budgetConcurrencyLock` (5 luồng song song `SELECT FOR UPDATE`: 1 thành công, 4 từ chối `409`). Đã chạy lại PASS sau sửa `M-02`/`M-03`/`L-02`/`L-03` (`PUR_TEST_EXIT=0`). |
| `ModuleBoundaryArchitectureTest` | JUnit 5 ArchUnit / AST | **6/6 PASS** | 12 modules, 190 entities (41 purchasing entities `@RegisterEntity`), 4 JAX-RS resources purchasing, allowlist CDI `api/` sạch (gồm `purchasing -> form` cho `FormDefinitionQueryApi`). |
| `ModuleRegistryTest` | JUnit 5 | **6/6 PASS** | 12 module đăng ký đúng, 193 module / 195 tổng permission duy nhất, không trùng route/menu key. |
| Flyway live DB | `openerp-postgres-primary` | **PASS** | `V12.16.0` & `V12.17.0` applied; 41 bảng `pur_*`; 3 tenant có `purchasing = ACTIVE`; 36 permission `purchasing:*`; `12/12 active`, `0 pending`, `0 failed`. |

---

## 3. Kiểm Thử API Live, Manifest & Static Cache (`results-api.json`)

Nguồn bằng chứng: [`evidence/qa-2027-01-01-r3/results-api.json`](./evidence/qa-2027-01-01-r3/results-api.json) — **35/35 PASS, 0 FAIL**.

- Xác thực `POST /api/v1/auth/login` (`qa-admin@example.com`): **PASS**.
- `GET /api/v1/modules/ui-manifest`: có module `purchasing` và `/modules/purchasing/main.js` (`200 OK`).
- Static cache & 13 locale JSON:
  - `/modules/purchasing/main.js`: `200 OK`, **`755510` bytes**, `Cache-Control: no-cache`.
  - `/modules/purchasing/styles.css`: `200 OK`.
  - `index.html`: có `openerp-build-token=6c987043fe8f45d9`, `Cache-Control: no-cache`.
  - `/modules/purchasing/i18n/{vi,en,zh-CN,ja,ko,es,fr,de,pt-BR,ru,ar,th,id}.json`: **13/13 HTTP 200 OK**.
- Nghiệp vụ live & kiểm tra sửa `REV-S15-002`:
  - `GET /overview` -> `200 PURCHASING_OVERVIEW_SUCCESS`.
  - `GET /settings/readiness` -> `200`, `wf=9`.
  - `GET /suppliers?status=INVALID_ENUM_XYZ` -> `400 PURCHASING_INVALID_FILTER_ENUM`.
  - `GET /forms/PUR_PO/schema` -> `200` (`scope=NONE` khi chưa xuất bản schema tùy chỉnh); `GET /forms/INVALID_ENTITY/schema` -> `400`.
  - Đủ 17 endpoint danh sách/báo cáo (`suppliers`, `avl`, `pricelists`, `budgets`, `requisitions`, `rfqs`, `blanket-orders`, `orders`, `ses`, `landed-costs`, `bills`, `payments`, `ap/ledger`, `ap/aging`, `returns`, `debit-notes`, `reports/spend`): **17/17 HTTP 200**.
  - Chi tiết: `GET /suppliers/{id}` (Supplier 360), `GET /audit/SUPPLIER/{id}` (4 tầng), `GET /bills/{id}/three-way-match` (`BLOCKED_QTY_MISMATCH`), `GET /orders/{id}/revisions`: **4/4 PASS**.
  - Kiểm tra `M-02`: `POST /documents/PO/{id}/email` email sai -> `400`; `POST /documents/BOGUS_TYPE/{id}/render` -> `400`; `POST /documents/PO/00000000-0000-0000-0000-000000000000/render` -> `404` (fail-closed, không trả fake success).

---

## 4. Audit 13 Ngôn Ngữ Bản Ngữ, Zero-Emoji & Icon (`plugins/purchasing/web`)

- **Module (`plugins/purchasing/web/src/i18n/*.json`):** **13/13 locales**, mỗi file đúng **`439` keys**, `missing=0`, `extra=0`, `placeholderMismatches=0`, `emojis=0`, `empty=0`.
- **Số key trùng EN (`sameAsEn`, chỉ gồm từ đồng nguyên tự nhiên):** `ar=0`, `ja=0`, `ko=0`, `ru=0`, `th=0`, `zh-CN=0`, `vi=1`, `de=3`, `es=4`, `fr=4`, `id=6`, `pt-BR=8`.
- **Host Web & Mobile (`src/frontend/{web,mobile}/public/i18n/*.json`):** **13/13 locales × 18 key purchasing** (`MODULE_PURCHASING_*` / `PUR_*`), `missing=0`. *(Lưu ý: `build-web-sme` merge `424` key module do 15 key `PUR_MENU_*` đã có sẵn trong host.)*
- **Zero-Emoji & `.spec.ts`:** `0` emoji; `0` file `.spec.ts` dưới `plugins/purchasing/web/` và `src/frontend/`; **37/37** icon hợp lệ trong `ICON_DATA`.

---

## 5. Kiểm Thử Trình Duyệt Dual-Mode R3 (`results-browser.json`)

Nguồn bằng chứng: [`evidence/qa-2027-01-01-r3/results-browser.json`](./evidence/qa-2027-01-01-r3/results-browser.json) — **39/39 PASS, 0 FAIL, 0 `console.error`, 0 `pageerror`**.

| Viewport | Ngôn ngữ (`dir`) | Phạm vi kiểm tra | `h1` | Overflow | Raw keys | Leaked EN | Lỗi console/page | Kết quả |
| :--- | :---: | :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| `1440×1000` | `vi` (`ltr`) | 15 màn hình (`home`, `suppliers`, `budgets`, `requisitions`, `rfqs`, `blanket-orders`, `orders`, `ses`, `landed-costs`, `bills`, `ap`, `returns`, `reports`, `avl`, `settings`) | `1` | `0` | `0` | — | `0` | **15/15 PASS** |
| `1440×1000` | `vi` (`ltr`) | Căn chỉnh pixel 13 drawer/form (`supplier_create`, `budget_create`, `pr_create`, `rfq_create`, `blanket_create`, `po_create`, `ses_create`, `lcv_create`, `bill_create`, `payment_create`, `return_create`, `doc_output`, `settings_policy`) + `proof_capture_ses` | — | `0` | `0` | — | `0` | **14/14 PASS (`maxTopDelta=0px`, height `30..34px`)** |
| `1440×1000` | `en` (`ltr`) | `home`, `suppliers` | `1` | `0` | `0` | — | `0` | **2/2 PASS** |
| `1440×1000` | `ja` (`ltr`) | `home`, `suppliers` | `1` | `0` | `0` | `0` | `0` | **2/2 PASS** |
| `1440×1000` | `zh-CN` (`ltr`) | `home` | `1` | `0` | `0` | `0` | `0` | **1/1 PASS** |
| `1440×1000` | `ar` (`rtl`) | `home`, `suppliers` | `1` | `0` | `0` | `0` | `0` | **2/2 PASS** |
| `390×844` (Mobile) | `vi` (`ltr`) | `home`, `suppliers`, `mobile_ses_proof_drawer` | `1` | `0` | `0` | — | `0` | **3/3 PASS** |

### Ảnh Nghiệm Thu R3 (Đủ 15 Ảnh Nhúng Từ `evidence/qa-2027-01-01-r3/`)

1. **Tổng quan Mua hàng (`1440×1000`, VI):**
   ![Tổng quan Mua hàng VI](./evidence/qa-2027-01-01-r3/01_home_vi_1440x1000.png)
2. **Nhà cung cấp (`1440×1000`, VI):**
   ![Nhà cung cấp VI](./evidence/qa-2027-01-01-r3/02_suppliers_vi_1440x1000.png)
3. **Thiết lập & Chính sách (`1440×1000`, VI — toggle full-width, `maxTopDelta=0px`):**
   ![Thiết lập chính sách](./evidence/qa-2027-01-01-r3/03_settings_policy_1440x1000.png)
4. **Drawer Tạo Nhà cung cấp (`1440×1000`, VI — `maxTopDelta=0px`):**
   ![Drawer tạo NCC](./evidence/qa-2027-01-01-r3/04_drawer_supplier_create_1440x1000.png)
5. **Drawer Tạo Ngân sách (`1440×1000`, VI — `maxTopDelta=0px`):**
   ![Drawer tạo Ngân sách](./evidence/qa-2027-01-01-r3/05_drawer_budget_create_1440x1000.png)
6. **Drawer Nghiệm thu Dịch vụ SES + Photo/Signature Proof Capture (`1440×1000`, VI):**
   ![Drawer SES Proof Capture](./evidence/qa-2027-01-01-r3/06_drawer_ses_proof_1440x1000.png)
7. **Drawer Tạo Hóa đơn NCC (`1440×1000`, VI — `maxTopDelta=0px`):**
   ![Drawer tạo Hóa đơn](./evidence/qa-2027-01-01-r3/07_drawer_bill_create_1440x1000.png)
8. **Drawer In & Gửi Tài liệu qua Email (`1440×1000`, VI — 13 ngôn ngữ, `maxTopDelta=0px`):**
   ![Drawer In & Gửi tài liệu](./evidence/qa-2027-01-01-r3/08_drawer_doc_output_1440x1000.png)
9. **Tổng quan Mua hàng (`1440×1000`, EN):**
   ![Tổng quan Mua hàng EN](./evidence/qa-2027-01-01-r3/09_home_en_1440x1000.png)
10. **Tổng quan Mua hàng (`1440×1000`, JA — 100% tiếng Nhật bản ngữ):**
    ![Tổng quan Mua hàng JA](./evidence/qa-2027-01-01-r3/10_home_ja_1440x1000.png)
11. **Nhà cung cấp (`1440×1000`, JA):**
    ![Nhà cung cấp JA](./evidence/qa-2027-01-01-r3/10b_suppliers_ja_1440x1000.png)
12. **Tổng quan Mua hàng (`1440×1000`, ZH-CN — 100% tiếng Trung giản thể):**
    ![Tổng quan Mua hàng ZH-CN](./evidence/qa-2027-01-01-r3/11_home_zh_1440x1000.png)
13. **Tổng quan Mua hàng (`1440×1000`, AR RTL — 100% tiếng Ả Rập, không cắt cụt KPI):**
    ![Tổng quan Mua hàng AR RTL](./evidence/qa-2027-01-01-r3/12_home_ar_rtl_1440x1000.png)
14. **Mobile SES Proof Capture (`390×844`, VI):**
    ![Mobile SES Proof Capture](./evidence/qa-2027-01-01-r3/13_mobile_ses_proof_390x844.png)
15. **Mobile Tổng quan (`390×844`, VI):**
    ![Mobile Tổng quan](./evidence/qa-2027-01-01-r3/14_mobile_home_390x844.png)

*(Bằng chứng lịch sử R2 `evidence/qa-2027-01-01-r2/` vẫn được giữ nguyên trong repo để đối chiếu lịch sử.)*

---

## 6. Khoảng Trống Độ Sâu & Backlog Theo Dõi (`REV-S15-002` — 0 Critical / 0 High Mở)

Không có lỗi mức `Critical` hoặc `High` còn mở. Các mục `Medium`/`Low` được chấp nhận chuyển backlog theo dõi minh bạch:
- **`M-01` (Medium — `sdlc-developer`):** Lưu trữ backend hoàn chỉnh cho ảnh/chữ ký proof capture và `custom_fields_data` / `form_version` trên các DTO tạo chứng từ (UI đã thu thập & reset sạch khi đổi drawer, chưa ghi DB/object-storage).
- **`M-04(b)` (Medium — `sdlc-developer`):** Bổ sung bộ chọn `po_line_id` trong drawer tạo phiếu trả hàng (`Return`).
- **`M-05` (Medium — `sdlc-developer` Host):** Nợ kỹ thuật i18n có sẵn của **host ngoài purchasing** ở 11 ngôn ngữ (`168` key Web, `86` key Mobile; toàn bộ `18/18` key purchasing đã đủ 13/13 locale).
- **`M-06` (Medium — `sdlc-qa`):** Kiểm thử E2E happy-path render → download → email SMTP/Mailpit, fixture form schema `PUR_PO` đã publish, chụp thêm 8 locale còn lại (`ko`, `es`, `fr`, `de`, `pt-BR`, `ru`, `th`, `id`) và viewport `1366×768`/`840×700`.
- **`L-01`, `L-03` (label), `L-04`, `L-05` (Low — hardening backlog):** Mã response riêng cho 3 endpoint mới, `ResponseKey` constants, injected `ObjectMapper` dòng 183, nhãn mẫu in thân thiện, cập nhật javadoc `ModuleBoundaryArchitectureTest` (12 module / 190 entities), RestAssured HTTP/JWT/`403 MODULE_DISABLED_FOR_TENANT` & test đồng thời Blanket Cap.
