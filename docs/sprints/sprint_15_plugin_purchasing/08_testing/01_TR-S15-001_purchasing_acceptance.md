# Báo Cáo Kiểm Thử Nghiệm Thu Sprint 15 — Module Mua Hàng & Cung Ứng (`purchasing`, Module #12 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | `TR-S15-001` (báo cáo kiểm thử **canonical duy nhất** cho Sprint 15) |
| Phiên bản | `1.0` |
| Ngày thực hiện | `2027-01-01` |
| Sprint / Scope | Sprint 15 — `sprint_15_plugin_purchasing` (`FEAT-89`, `TASK-830..836`) |
| Nhánh / Baseline | `feat/sprint-15-purchasing` (tách từ `origin/develop` `bc70675a`, đã merge PR #221) |
| Người thực hiện | `sdlc-qa` (`Self-reviewed`; kiểm thử thực tế trên cụm Docker SME PostgreSQL 16 + Redis 7 thật) |
| Docker Images | `openerp/openerp-backend:sme-local` (`sha256:d4a92feecf1bfaecf346daa65c3978cf8ca3e2c58605c8c7d43dab9bb92ba73c`) · `openerp/openerp-web:sme-local` (`sha256:0688bd267845fe9783c4365372e71c2f77f541d3a7c6980d4e186378891d768f`, manifest `sha256:84d7585bca27f2e4cb877a9daa9ee8fdfa74a5be1a0a6cdb492d06eb4e97d8ec`) |
| Build Token / Static | `openerp-build-token=94db07e7a38079de` · `/modules/purchasing/main.js` `430054` bytes (`200 OK`, `Cache-Control: no-cache`) |
| Kết luận QA | **PASS (phạm vi triển khai SME hiện tại)** — `0` Critical/High mở; ghi nhận trung thực các hạng mục độ sâu hoãn lại tại §6 |

---

## 1. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Nội dung | Kết quả |
| :--- | :--- | :--- | :--- |
| `0.1` (nội bộ) | `2027-01-01` | Vòng 1 API (`31/31`) & Browser (`24/24`). Qua rà ảnh phát hiện thiếu đồng bộ layout `@shared/*`, token CSS `bg-primary`, slot `page-header-actions`, một số key/typo i18n (`PUR_LCV_TITLE`/`PUR_RPT_TITLE`), 6 tên icon sidebar trong `ModuleRegistry.java`. | Reworked UI |
| `0.2` (nội bộ) | `2027-01-01` | Rebuild toàn bộ `plugins/purchasing/web` theo mẫu `plugins/crm/web` + sửa icon `ModuleRegistry.java`. Vòng 2 đầu phát hiện `31/32` (`FAIL` duy nhất: Supplier 360 gọi `/suppliers/{id}/360` 404 và lệch vài field DTO như `payment_hold` vs `payment_hold_pending_bank`, `grand_total`, `invoice_series`/`invoice_number`). | Reworked API↔DTO |
| **`1.0` (canonical)** | **`2027-01-01`** | Đồng bộ 100% contract DTO/endpoint + thêm 9 key i18n (`322` key merged VI/EN) + căn thẳng hàng thanh nút `XOA DEMO`. Rebuild `openerp-web`, xác minh lại API **31/31 PASS** và Dual-Mode Browser R2 **32/32 PASS, 0 console/page errors, 0 raw i18n keys**. | **PASS** |

---

## 2. Kiểm Thử Backend & Kiến Trúc (PostgreSQL 16 + Redis 7 Thật, Cấm H2)

| Bộ kiểm thử | Môi trường | Kết quả | Chi tiết xác minh |
| :--- | :--- | :--- | :--- |
| `PurchasingIntegrationTest` | PostgreSQL 16 (`openerp_test_s15`) + Redis 7 (`/9`) | **3/3 PASS** | `schemaAndRlsInvariants` (41 bảng `pur_*`, `tenant_id`, RLS `ENABLE/FORCE`, 6 bảng append-only); `endToEndPurchasingAndStarterPack` (seed/reset `XOA DEMO` bảo toàn NCC thật, chống trùng MST `409`, tạm khóa đổi STK `409`, đối chiếu 3 chiều `BLOCKED_MISMATCH`, chống trùng hóa đơn `409`, phân bổ Landed Cost `100%`); `budgetConcurrencyLock` (5 luồng song song `SELECT ... FOR UPDATE`: 1 thành công, 4 từ chối `409`). |
| `ModuleBoundaryArchitectureTest` | JUnit 5 ArchUnit / AST | **6/6 PASS** | 12 modules, 190 entities (41 purchasing entities `@RegisterEntity`), 4 JAX-RS resources purchasing, `CROSS_MODULE_ALLOWLIST` sạch (chỉ CDI `api/` công bố). |
| `ModuleRegistryTest` | JUnit 5 | **6/6 PASS** | 12 module đăng ký đúng, 193 module / 195 tổng permission duy nhất, không trùng route/menu key. |
| Flyway live DB | `openerp-postgres-primary` | **PASS** | `V12.16.0` & `V12.17.0` applied; 41 bảng `pur_*`; 3 tenant có `purchasing = ACTIVE`; 36 permission `purchasing:*`; `GET /api/v1/setup/status` -> `12/12 active`, `0 pending`, `0 failed`. |

*(Ghi chú trung thực: `ModuleRegistry.java` sau đó chỉ cập nhật 6 tên icon chuỗi cho sidebar trái, đã rebuild Fast-JAR `mvn -f src/backend/pom.xml package -DskipTests -q` EXIT 0 và rebuild image `openerp-backend` healthy.)*

---

## 3. Kiểm Thử API Live, Manifest & Static Cache (`results-api.json`)

Nguồn bằng chứng: [`evidence/qa-2027-01-01-r2/results-api.json`](./evidence/qa-2027-01-01-r2/results-api.json) — **31/31 PASS, 0 FAIL**.

- Xác thực `POST /api/v1/auth/login` (`qa-admin@example.com`): **PASS**; truy cập `/api/v1/purchasing/overview` không token trả `401`.
- `GET /api/v1/modules/ui-manifest`: có module `purchasing` và bundle `/modules/purchasing/main.js` (`200 OK`).
- Static cache & build token:
  - `/modules/purchasing/main.js`: `HTTP/1.1 200 OK`, `Content-Length: 430054`, `Cache-Control: no-cache`.
  - `/modules/purchasing/styles.css`: `200 OK`.
  - `index.html`: có `<meta name="openerp-build-token" content="94db07e7a38079de">`, `Cache-Control: no-cache`.
- Nghiệp vụ live:
  - `GET /overview` -> `200 PURCHASING_OVERVIEW_SUCCESS`.
  - `GET /settings/readiness` -> `wf=9`.
  - `POST /settings/bootstrap-defaults` -> `200`.
  - `GET /suppliers?status=INVALID_ENUM_XYZ` -> `400 PURCHASING_INVALID_FILTER_ENUM` (không lỗi 500).
  - `POST /settings/demo-data/seed` -> `200` (`ALREADY_PRESENT` do đã seed dữ liệu mẫu Minh An).
  - Đủ 17 endpoint danh sách/báo cáo (`suppliers`, `avl`, `pricelists`, `budgets`, `requisitions`, `rfqs`, `blanket-orders`, `orders`, `ses`, `landed-costs`, `bills`, `payments`, `ap/ledger`, `ap/aging`, `returns`, `debit-notes`, `reports/spend`): **17/17 HTTP 200**.
  - Chi tiết & liên thông: `GET /suppliers/{id}` (Supplier 360), `GET /audit/SUPPLIER/{id}` (4 tầng), `GET /bills/{id}/three-way-match` (`BLOCKED_BOTH`), `GET /orders/{id}/revisions`: **4/4 PASS**.

---

## 4. Audit i18n, Zero-Emoji & Icon (`plugins/purchasing/web`)

- Key sử dụng trong `.ts`/`.html`: **278 key**; thiếu VI: `0`; thiếu EN: `0`; lệch parity VI↔EN: `0`.
- Key module merged vào served `/modules/purchasing/i18n/{vi,en}.json`: **322 key**.
- Chuỗi tiếng Việt hardcode trong template/TS: `0` (trừ ký tự nhân `×`).
- Emoji Unicode: `0`.
- Icon Feather sử dụng: **32/32** tồn tại trong `ICON_DATA` (gồm 6 icon sidebar trái đã sửa trong `ModuleRegistry.java`).

---

## 5. Kiểm Thử Trình Duyệt Dual-Mode End-to-End (`results-browser.json`)

Nguồn bằng chứng: [`evidence/qa-2027-01-01-r2/results-browser.json`](./evidence/qa-2027-01-01-r2/results-browser.json) — **32/32 PASS, 0 FAIL, 0 `console.error`, 0 `pageerror`**.

| Viewport | Ngôn ngữ | Phạm vi kiểm tra | `h1` | Overflow | Raw i18n keys | Lỗi console/page | Kết quả |
| :--- | :---: | :--- | :---: | :---: | :---: | :---: | :---: |
| `1440×1000` | `vi` | 15 màn hình (`home`, `suppliers`, `budgets`, `requisitions`, `orders`, `bills`, `settings`, `avl`, `rfqs`, `blanket-orders`, `ses`, `landed-costs`, `ap`, `returns`, `reports`) | `1` | `0` | `0` | `0` | **15/15 PASS** |
| `1440×1000` | `vi` | Tương tác: Context Menu NCC (`#purchasing-suppliers-context-menu`), Drawer Supplier 360 (`#purchasing-drawer-panel`), Drawer Đối chiếu 3 chiều (`#purchasing-drawer-panel`) | — | `0` | `0` | `0` | **3/3 PASS** |
| `1440×1000` | `en` | `home`, `suppliers`, `bills`, `settings` | `1` | `0` | `0` | `0` | **4/4 PASS** |
| `390×844` (Mobile) | `vi` | `home`, `suppliers`, `orders`, `settings` + Off-canvas nav drawer (`#purchasing-navbar-mobile-panel`) | `1` | `0` | `0` | `0` | **5/5 PASS** |
| `1366×768` | `vi` | `home`, `suppliers`, `orders` | `1` | `0` | `0` | `0` | **3/3 PASS** |
| `840×700` | `vi` | `home`, `suppliers` | `1` | `0` | `0` | `0` | **2/2 PASS** |

### Ảnh Nghiệm Thu (Đã Nhúng Đầy Đủ Từ `evidence/qa-2027-01-01-r2/`)

1. **Tổng quan Mua hàng (`1440×1000`, VI):**
   ![Tổng quan Mua hàng VI](./evidence/qa-2027-01-01-r2/01_home_1440x1000.png)
2. **Nhà cung cấp (`1440×1000`, VI — điểm/xếp loại `92.5 (A)`, badge trạng thái & `TẠM KHÓA CHI`, pagination footer cố định):**
   ![Nhà cung cấp VI](./evidence/qa-2027-01-01-r2/02_suppliers_1440x1000.png)
3. **Menu chuột phải `app-context-menu` trên bảng Nhà cung cấp (`1440×1000`, VI):**
   ![Context menu NCC](./evidence/qa-2027-01-01-r2/03_suppliers_context_menu_1440x1000.png)
4. **Đơn đặt hàng (`1440×1000`, VI):**
   ![Đơn đặt hàng VI](./evidence/qa-2027-01-01-r2/04_orders_1440x1000.png)
5. **Hóa đơn NCC & Đối chiếu 3 chiều (`1440×1000`, VI — `1C26TMA / 000088`, `21.120.000`, badge `BỊ KHÓA DO LỆCH`):**
   ![Hóa đơn NCC VI](./evidence/qa-2027-01-01-r2/05_bills_1440x1000.png)
6. **Thiết lập & Gói khởi tạo DN nhỏ (`1440×1000`, VI — `7/7`, `6/6`, `9/9`, thanh nút `XOA DEMO` căn thẳng hàng):**
   ![Thiết lập SME Starter Pack](./evidence/qa-2027-01-01-r2/06_settings_starter_1440x1000.png)
7. **Drawer Đối chiếu 3 chiều (`1440×1000`, VI — `BỊ KHÓA DO LỆCH`, `LỆCH CẢ GIÁ & SỐ LƯỢNG`, `VƯỢT GIÁ & SỐ LƯỢNG`):**
   ![Drawer Đối chiếu 3 chiều](./evidence/qa-2027-01-01-r2/07_three_way_match_drawer_1440x1000.png)
8. **Drawer Hồ sơ Nhà cung cấp 360 (`1440×1000`, VI — thông tin chung, đề xuất đổi STK, danh sách chờ duyệt):**
   ![Drawer Supplier 360](./evidence/qa-2027-01-01-r2/08_supplier_360_drawer_1440x1000.png)
9. **Tổng quan Mua hàng (`1440×1000`, EN):**
   ![Tổng quan Mua hàng EN](./evidence/qa-2027-01-01-r2/09_home_en_1440x1000.png)
10. **Nhà cung cấp (`1440×1000`, EN):**
    ![Nhà cung cấp EN](./evidence/qa-2027-01-01-r2/09b_suppliers_en_1440x1000.png)
11. **Mobile Tổng quan (`390×844`, VI):**
    ![Mobile Tổng quan](./evidence/qa-2027-01-01-r2/10_mobile_home_390x844.png)
12. **Mobile Nhà cung cấp (`390×844`, VI):**
    ![Mobile Nhà cung cấp](./evidence/qa-2027-01-01-r2/11_mobile_suppliers_390x844.png)
13. **Mobile Off-Canvas Nav Drawer (`390×844`, VI):**
    ![Mobile Nav Drawer](./evidence/qa-2027-01-01-r2/12_mobile_nav_drawer_390x844.png)

---

## 6. Hạng Mục Hoãn Lại / Khoảng Trống Độ Sâu (Ghi Nhận Trung Thực)

Không có lỗi mức `Critical` hoặc `High` còn mở. Các mục mở rộng độ sâu dưới đây chưa được kiểm thử tự động trong đợt này và giữ ở backlog nâng cấp tiếp theo:
- Runtime renderer biểu mẫu động `form` (3 tầng + `GRID` + chữ ký/upload) gắn trực tiếp trong drawer tạo chứng từ purchasing.
- Gửi email mail-merge thật qua SMTP/Mailpit cho thư mời báo giá `RFQ` và `PO` (đã có API render/hợp đồng `DocumentEmailApi`, chưa chạy SMTP thật).
- Capture ảnh nghiệm thu/chữ ký native trên ứng dụng Ionic Mobile (`src/frontend/mobile`).
- Các form tạo chi tiết cho `Budget`, `RFQ`, `Blanket Order`, `SES`, `Landed Cost`, `Bill`, `Payment`, `Return` trên UI (backend API đã đầy đủ và kiểm thử qua API QA + integration test; UI hiện ưu tiên màn danh sách, lọc, cột, context menu, drawer tạo nhanh `Supplier`/`PR`/`PO`, `Supplier 360`, `3-Way Match`, `Bid Matrix`, `Audit 4 tầng`, `Settings/Starter Pack`).
- Kiểm tra chéo bởi Independent Reviewer độc lập và nghiệm thu khách hàng (Customer Acceptance) vẫn ở trạng thái **Pending**.
