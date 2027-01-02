# Báo Cáo Kiểm Thử Nghiệm Thu Sprint 17 — Module Thu Chi & Kế Toán (`accounting`, Module #13 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | `TR-S17-001` (báo cáo kiểm thử **canonical duy nhất** cho Sprint 17) |
| Phiên bản | `1.1` (cập nhật sau sửa route prefix, 13 ngôn ngữ & khắc phục `REV-S17-002`) |
| Ngày thực hiện | `2027-01-02` |
| Sprint / Scope | Sprint 17 — `sprint_17_plugin_accounting` (`FEAT-90`, `TASK-837..843`, `AC-01..31`) |
| Nhánh / Baseline | `feat/sprint-17-accounting` (tách từ `origin/develop` `5c3f2cf8`) |
| Docker Images | `openerp/openerp-web:sme-local` (`sha256:ecdb4a1af30afdb182784bac6e0d173c04ab182931a5c1d578868d6b120e1bef`) · `openerp/openerp-backend:sme-local` (`sha256:4f443e4810d9eba0e349220db7050fd01e703698e09076b4922f0ec0559116b9`) |
| Kết luận QA | **PASS** — `0` Critical / `0` High mở; `AccountingIntegrationTest` **4/4 PASS** (PG16 + Redis 7 thật); Arch & Registry **12/12 PASS**; Live API **52/52 PASS**; Dual-Mode Browser R2 **34/34 PASS (`0` console/page errors, `maxTopDelta=0px`, `leakedPnL=false`, `25` ảnh)** |

---

## 1. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Nội dung | Kết quả |
| :--- | :--- | :--- | :--- |
| `1.0` (R1) | `2027-01-02` | API `52/52 PASS`; Browser R1 `31/34` — phát hiện route prefix `/settings/apps/accounting/...` và 150 key fallback tiếng Anh trên 11 locale ngoài VI/EN. | Reworked UI & i18n |
| **`1.1` (R2, canonical)** | **`2027-01-02`** | Sửa route parser (`OnChanges` + preserve prefix) + dịch bản ngữ đủ 150 key cho 11 locale; khắc phục toàn bộ `1 Critical + 9 High` từ [`REV-S17-002`](../09_review/02_REV-S17-002_independent_review.md) (`V12.20.0`, Storno GL, state guards, period unlock 4 mắt, real GL lines, fail-closed doc-output, CSV formula guard, non-plugged B01/B03). Backend **4/4 + 12/12 PASS**, Browser R2 **34/34 PASS (`25` ảnh mới)**. | **PASS** |

---

## 2. Kiểm Thử Backend & Kiến Trúc (PostgreSQL 16 + Redis 7 Thật, Cấm H2)

| Bộ kiểm thử | Môi trường | Kết quả | Chi tiết xác minh |
| :--- | :--- | :--- | :--- |
| `AccountingIntegrationTest` | PostgreSQL 16 (`openerp_test_s17`) + Redis 7 (`/10`) | **4/4 PASS** | `schemaAndRlsInvariants` (50 bảng `acc_*`, 50/50 `ENABLE+FORCE RLS`, 61 quyền idempotent); `endToEndAccountingAndStarterPack` (Lớp A/B Minh An, reset `XOA DEMO` giữ dữ liệu thật, SoD `403`, downgrade `409`, opening balance cân bằng, bank `tx_hash` dedup, VAT dedup `409`, FS `B01`/`B03`/`30` notes, EPS `9000/7200`, TT96 triggers, IPO cap `409`, outbox idempotency, form/doc fail-closed); `cashLiquidityConcurrencyLock` (5 luồng song song `SELECT FOR UPDATE`: 1 duyệt, 4 từ chối `409`); `hardeningSecurityAndLifecycleInvariants` (cô lập chéo tenant RLS, `fn_acc_delete_demo_append_only` từ chối tenant khác, append-only trigger chặn `DELETE`, double-approve `409`, `HARD_LOCKED -> OPEN` `409`, opening balance sinh `AccJournalLines`, EPS `0` shares `400`). |
| `ModuleBoundaryArchitectureTest` | JUnit 5 ArchUnit / AST | **6/6 PASS** | 13 modules, 240 entities (50 accounting `@RegisterEntity`), 5 JAX-RS resources accounting, allowlist CDI `api/` sạch. |
| `ModuleRegistryTest` | JUnit 5 | **6/6 PASS** | 13 modules, 254 module + 2 core = 256 quyền duy nhất, không trùng route/menu key. |
| Flyway live DB | `openerp-postgres-primary` | **PASS** | `V12.18.0`, `V12.19.0`, `V12.20.0` applied; 50/50 bảng `acc_*` `ENABLE+FORCE RLS`; 61 quyền `accounting:*`; 3/3 tenant `accounting = ACTIVE`. |

---

## 3. Kiểm Thử API Live, Manifest & Static Cache (`results-api.json`)

Nguồn bằng chứng: [`evidence/qa-2027-01-02-r1/results-api.json`](./evidence/qa-2027-01-02-r1/results-api.json) — **52/52 PASS, 0 FAIL**.

- Xác thực `POST /api/v1/auth/login` (`qa-admin@example.com`): **PASS**.
- `GET /api/v1/modules/ui-manifest`: có `accounting` (`13` modules active).
- Static cache & 13 locale JSON: `index.html` (`Cache-Control: no-cache`, `openerp-build-token=d2653d3906fcd720`), `/modules/accounting/main.js` (`200 OK`, `Cache-Control: no-cache`, served==local SHA256), `/modules/accounting/styles.css` (`200 OK`), `/modules/accounting/i18n/*.json` (**13/13 HTTP 200 OK**).
- Toàn bộ 37 endpoint GET + `bootstrap-defaults` + `demo-data/seed` + kiểm tra lỗi âm tính (`invalid_enum_400`, `form_schema_400`, `doc_render_type_400`, `doc_render_missing_404`, `doc_email_400`, `audit_voucher`): **PASS**.

---

## 4. Audit 13 Ngôn Ngữ Bản Ngữ, Zero-Emoji & Icon (`plugins/accounting/web`)

- **13/13 locales (`vi, en, zh-CN, ja, ko, es, fr, de, pt-BR, ru, ar, th, id`)**, mỗi file **`248` keys** (`228` merged), `missing=0`, `extra=0`, `empty=0`.
- **Số key trùng EN (chỉ gồm placeholder/từ đồng nguyên tự nhiên):** `vi=0`, `ar=1`, `ja=1`, `ko=1`, `ru=1`, `th=1`, `zh-CN=1`, `es=1`, `pt-BR=1`, `de=5`, `id=5`, `fr=7`.
- **Zero-Emoji, Icon & `.spec.ts`:** `spec=0`, `emoji=0`, `usedIcons=35`, `badIcons=[]`.

---

## 5. Kiểm Thử Trình Duyệt Dual-Mode R2 (`results-browser.json`)

Nguồn bằng chứng: [`evidence/qa-2027-01-02-r1/results-browser.json`](./evidence/qa-2027-01-02-r1/results-browser.json) — **34/34 PASS, 0 FAIL, 0 `console.error`, 0 `pageerror`**.

| Viewport | Ngôn ngữ (`dir`) | Phạm vi kiểm tra | `h1` | Overflow | Raw keys | Leaked EN | Kết quả |
| :--- | :---: | :--- | :---: | :---: | :---: | :---: | :---: |
| `1440×1000` | `vi` (`ltr`) | 19 màn hình (`home`..`settings`), mỗi màn có tiêu đề `<h1>` phân biệt | `1` | `0` | `0` | — | **19/19 PASS** |
| `1440×1000` | `vi` (`ltr`) | Căn chỉnh pixel 3 drawer (`requests`, `treasury-setup`, `vat`) | — | `0` | `0` | — | **3/3 PASS (`maxTopDelta=0px`, `32px`)** |
| `1440×1000` | `vi` (`ltr`) | Context menu chuột phải Sổ quỹ + F5 giữ URL (`?q=DEMO&size=50`) | — | `0` | `0` | — | **2/2 PASS** |
| `1366×768`, `840×700` | `vi` (`ltr`) | Responsive desktop `home` | `1` | `0` | `0` | — | **2/2 PASS** |
| `1440×1000` | `en`, `ja`, `zh-CN`, `ar` (`rtl`) | `home` đa ngôn ngữ & RTL | `1` | `0` | `0` | `false` | **4/4 PASS** |
| `390×844` (Mobile) | `vi` (`ltr`) | `home`, `cashbook` (`menuH=40px`) | `1` | `0` | `0` | — | **2/2 PASS** |
| Runtime | Tất cả | `console.error` & `pageerror` | — | — | — | — | **2/2 PASS (`0`/`0`)** |

### Ảnh Nghiệm Thu R2 (Đủ 25 Ảnh Nhúng Từ `evidence/qa-2027-01-02-r1/`)

1. ![Tổng quan VI](./evidence/qa-2027-01-02-r1/01_home_vi_1440x1000.png)
2. ![Hệ thống tài khoản VI](./evidence/qa-2027-01-02-r1/02_setup_coa_vi_1440x1000.png)
3. ![Quỹ & Ngân hàng VI](./evidence/qa-2027-01-02-r1/03_treasury_setup_vi_1440x1000.png)
4. ![Đề nghị Thu/Chi VI](./evidence/qa-2027-01-02-r1/04_requests_vi_1440x1000.png)
5. ![Sổ quỹ & Phiếu VI](./evidence/qa-2027-01-02-r1/05_cashbook_vi_1440x1000.png)
6. ![Đối soát ngân hàng VI](./evidence/qa-2027-01-02-r1/06_bank_recon_vi_1440x1000.png)
7. ![Công nợ AR/AP VI](./evidence/qa-2027-01-02-r1/07_ar_ap_vi_1440x1000.png)
8. ![Sổ cái & Bút toán VI](./evidence/qa-2027-01-02-r1/08_gl_vi_1440x1000.png)
9. ![TSCĐ & 242 VI](./evidence/qa-2027-01-02-r1/09_assets_vi_1440x1000.png)
10. ![Sổ thuế GTGT VI](./evidence/qa-2027-01-02-r1/10_vat_vi_1440x1000.png)
11. ![Đóng sổ & Khóa kỳ VI](./evidence/qa-2027-01-02-r1/11_closing_vi_1440x1000.png)
12. ![Hồ sơ BCTC VI](./evidence/qa-2027-01-02-r1/12_fs_dossiers_vi_1440x1000.png)
13. ![Cài đặt & Chính sách VI](./evidence/qa-2027-01-02-r1/13_settings_policy_vi_1440x1000.png)
14. ![Vốn cổ phần & IPO VI](./evidence/qa-2027-01-02-r1/14_equity_ipo_vi_1440x1000.png)
15. ![Bên liên quan & CBTT VI](./evidence/qa-2027-01-02-r1/15_rpt_disclosure_vi_1440x1000.png)
16. ![Hợp nhất & IFRS VI](./evidence/qa-2027-01-02-r1/16_consolidation_vi_1440x1000.png)
17. ![Drawer tạo Đề nghị VI](./evidence/qa-2027-01-02-r1/17_drawer_request_create_1440x1000.png)
18. ![Drawer tạo Hóa đơn GTGT VI](./evidence/qa-2027-01-02-r1/18_drawer_vat_create_1440x1000.png)
19. ![Context Menu Sổ quỹ VI](./evidence/qa-2027-01-02-r1/19_cashbook_context_menu_1440x1000.png)
20. ![Tổng quan EN](./evidence/qa-2027-01-02-r1/20_home_en_1440x1000.png)
21. ![Tổng quan JA](./evidence/qa-2027-01-02-r1/21_home_ja_1440x1000.png)
22. ![Tổng quan ZH-CN](./evidence/qa-2027-01-02-r1/22_home_zh_1440x1000.png)
23. ![Tổng quan AR RTL](./evidence/qa-2027-01-02-r1/23_home_ar_rtl_1440x1000.png)
24. ![Mobile Tổng quan 390x844](./evidence/qa-2027-01-02-r1/24_mobile_home_390x844.png)
25. ![Mobile Sổ quỹ 390x844](./evidence/qa-2027-01-02-r1/25_mobile_cashbook_390x844.png)

---

## 6. Ma Trận Nghiệm Thu `AC-01` – `AC-31`

| Nhóm AC | Tiêu chí | Bằng chứng | Kết quả |
| :--- | :--- | :--- | :---: |
| `AC-01`..`AC-05` | Dual-mode + COA, Số dư đầu kỳ (có `AccJournalLines`), 5 KPI thanh khoản, Tách quỹ 2 bước & chặn âm, Chuyển quỹ nội bộ | `AccountingIntegrationTest`, `qa_api_s17.mjs`, ảnh 01–05 | **PASS** |
| `AC-06`..`AC-10` | Tạm ứng 141 & Hoàn ứng, Sao kê ngân hàng `tx_hash`, Đa tiền tệ FX, AR/AP Offset (`ar != ap`, GL `331`/`131`), Payment Run (CSV formula safe) | `AccountingIntegrationTest`, `AccountingBankAndArApService`, ảnh 06–07 | **PASS** |
| `AC-11`..`AC-15` | Outbox idempotency, Giá thành 154, TSCĐ & khấu hao (trừ `salvageValue`), VAT dedup `409`, Đóng sổ 8 bước & khóa kỳ 4 mắt | `AccountingIntegrationTest`, `V12.20.0`, ảnh 08–11 | **PASS** |
| `AC-16`..`AC-18` | BCTC `B01`/`B02`/`B03`/`B09` (tính từ GL thật) + `AJE`, EPS `VAS 30`, RPT `VAS 26`, Hợp nhất `TT202`, `TT96`, IPO cap, IFRS | `AccountingIntegrationTest`, `AccountingFsAndIpoService`, ảnh 12, 14–16 | **PASS** |
| `AC-19`..`AC-20` | SoD `403`, Storno GL bất biến, append-only trigger chặn `DELETE`, audit 4 tầng | `AccountingIntegrationTest` (`hardeningSecurityAndLifecycleInvariants`), `api.audit_voucher` | **PASS** |
| `AC-21`..`AC-24` | Form schema + Doc output fail-closed, Sticky Scroll Table + Context Menu + URL persistence, RLS cô lập chéo tenant, 13 locales & Zero-Emoji | `qa_api_s17.mjs` (52/52), `qa_browser_s17.mjs` (34/34), `audit_acc_fe.mjs` | **PASS** |
| `AC-25`..`AC-27` | Kiểm toán định lượng `BigDecimal`, Backend test PG16 + Redis 7 thật (0 H2), Frontend 0 `.spec.ts` + Dual-Mode Browser QA | `AccountingIntegrationTest` (4/4), `ModuleBoundaryArchitectureTest` (6/6), `ModuleRegistryTest` (6/6) | **PASS** |
| `AC-28`..`AC-31` | Gói khởi tạo Lớp A (`8` forms, `10` workflows, `18` posting rules, COA) & Lớp B (`Công ty Minh An`) + reset `XOA DEMO` giữ dữ liệu thật & `SECURITY DEFINER` tenant check | `AccountingIntegrationTest`, `V12.20.0`, ảnh 13 | **PASS** |
