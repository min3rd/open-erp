# [TP-S13-001] Kế hoạch kiểm thử `plugins/inventory` — Sprint 13

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TP-S13-001 / Test Plan (Bước 08) / Sprint 13 — `sprint_13_plugin_inventory` |
| Trạng thái / phiên bản / cập nhật | Reviewed (Self-reviewed) / 1.0 / 2026-12-15 |
| Owner / reviewer | `sdlc-qa` / PM (nhận kết quả) |
| Đầu vào | [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) v1.0 (`AC-01`..`AC-23`) · [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) 0.1 · [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) 0.1 · [TRACE-S13-001](../06_designs/01_TRACE-S13-001_ac_traceability.md) 0.1 · [HANDOFF-S13-BE](../07_items/00_HANDOFF-S13-BE.md) |
| Đọc trước / đọc tiếp | Handoff/dev items / **TR-S13-001** (một TR canonical, cập nhật version) |

> Kế hoạch này mô tả cách kiểm chứng, **không phải kết quả**. Kết quả thực nằm trong [TR-S13-001](./01_TR-S13-001_inventory_acceptance.md).

## 1. Baseline, môi trường, dữ liệu

- **Baseline:** branch `feat/sprint-13-plugin-inventory`, HEAD `770641682f81822c5be150496b80cb8ee7dc7d93`, working tree **bẩn** đúng như handoff (9 file 05/06, `plugins/inventory/**`, `plugins/pom.xml`, `package.json`, `scripts/link-plugin-node-modules.mjs`, `src/frontend/web/angular.json`, `docs/system/entity_registry/README.md`, 11 item `07_items/`). Không commit/push. Ghi chú: trong lúc QA có edit đồng thời của Developer vào `plugins/inventory/**` (xem TR §10); TR ghi rõ baseline từng lần chạy.
- **Hạ tầng thật:** PostgreSQL `localhost:5432/openerp_test_s13` (user `openerp`), Redis `localhost:6379`; JDK 21.0.12.1, Maven 3.9.12, Node 24.15.0. Dev stack qua `docker compose --profile dev` (PG/Redis/PG-primary đã chạy). Không H2, không mock DB.
- **Dữ liệu seed:** 7 migration `plugins/inventory/migrations/V1.0.*.sql` + fixture JDBC trong `InventoryRealDbIntegrationTest` (2 tenant `a1000000…0001` / `b2000000…0002`, 2 warehouse code `WH1` chồng, SKU `NONE/LOT_EXPIRY/SERIAL`, lô gần/ xa hạn, `Available=1` cho concurrency). Schema tạo/drop trong `@BeforeAll/@AfterAll`.
- **Tài khoản/tenant (test):** JWT giả qua header `X-Tenant-Id`, `X-User-Id`, `X-User-Permissions`, `X-User-Roles` trong RestAssured; actor `MAKER` / `CHECKER`; bộ quyền `ALL_PERMISSIONS` và `NO_COST_PERMISSIONS`.
- **Công cụ browser:** Playwright (`e2e/node_modules/playwright`), Desktop `1440×1000` (≥1280px), Mobile Ionic `390×844`, selector `#id`, assert `0 console.error`, `scrollWidth <= innerWidth`, touch `>=40px`. Script: `scripts/qa/inventory-env-probe.mjs`.

## 2. Phạm vi kiểm chứng

| Mức | AC | Cách kiểm | Kết quả ghi trong TR |
| :--- | :--- | :--- | :--- |
| **P0 — code thật** | AC-01..15, AC-17 (API contract), AC-20 (backend), AC-21 (SoD + 4 bảng audit) | `mvn -f plugins/pom.xml -pl inventory test` trên PG/Redis thật + kiểm chứng tĩnh | Pass/Fail/Blocked/Not Run theo bằng chứng |
| **P1 — KHÔNG code** | AC-16 (end-to-end notification), AC-17 (workflow callback), AC-21 (workflow DOA + Drawer UI đầy đủ), AC-22 (form resolve 3 tầng), AC-23 (document-template render/email) | Đối chiếu handoff + status item | `Not Run`/`To Do`, kèm lý do; **không** Pass/Done |
| **UI To Do** | Mobile Ionic, export nhị phân, cột Giá vốn cho vai trò có quyền, bảng reservation riêng, Dispatch/Receive mutation | Đối chiếu TASK-660/661 §5 | `To Do`/`Not Run`, không Pass |

## 3. Ma trận AC → flow → TC

| AC | Flow | TC (nguồn) | Tiêu chí Pass |
| :--- | :--- | :--- | :--- |
| AC-01 | F-01 | BE-IT `tenantIsolationAndFourResponseTemplates` | A không thấy warehouse của B; trả `404 INV_WAREHOUSE_NOT_FOUND`; message không tiếng Việt |
| AC-02 | F-01 | Contract `manifestDeclaresAll25EntitiesAndTwoScreens` + static | 25 `@RegisterEntity`/manifest/registry; 0 REST liên plugin; 0 `size=100` |
| AC-03 | F-01 | Seed master data + static | Warehouse/Zone/Rack/Bin, 3 tracking mode; **UoM conversion chưa có assert executable** → ghi giới hạn |
| AC-04 | F-02 | BE-IT `fiveIndicatorsAndCostFieldMasking` | 5 chỉ số khớp seed 24/5/19/0/0; `available = on_hand - reserved` |
| AC-05 | F-03 | (không có test receive/QC/backorder) | `Not Run` — thiếu thực thi |
| AC-06 | F-04 | BE-IT `reservationConcurrencyOnlyOneWins` | 10 request → đúng 1×201, 9×`ERR_INSUFFICIENT_AVAILABLE_STOCK`, reserved=1/available=0 |
| AC-07 | F-04 | (không có test release/cancel/scheduler) | `Not Run` cho auto-release; concurrency Pass |
| AC-08 | F-05 | BE-IT `fefoAndSerialRules` | FEFO chọn lô hạn gần nhất; serial sai kho → `ERR_SERIAL_WRONG_WAREHOUSE` |
| AC-09 | F-05 | (một phần) | `ERR_NEGATIVE_STOCK_BLOCKED`/allow-negative **chưa test riêng** → ghi giới hạn |
| AC-10 | F-06 | BE-IT `twoStepTransferConservation` | `Δon_hand + Δin_transit = 0`; nhận xong target on_hand=2/in_transit=0 |
| AC-11 | F-07 | BE-IT `blindCountHidesSystemQuantityAndPostsGain` | payload không có `system_qty`/`variance`; duyệt sinh gain voucher |
| AC-12 | F-08 | BE-IT `sodImmutabilityAndPeriodClose` | UPDATE ledger bị chặn; reverse bị period chặn; **đảo dương chưa test riêng** |
| AC-13 | F-08 | BE-IT `sodImmutabilityAndPeriodClose` | post/reverse `posting_at<=T` → `ERR_PERIOD_CLOSED`; unlock một mắt → `SOD_VIOLATION` |
| AC-14 | F-02 | BE-IT `fiveIndicatorsAndCostFieldMasking` | user có `cost:view` nhận field; user không có thì không nhận; **AVCO computation chưa assert riêng** |
| AC-15 | F-09 | (không có test stock-card/XNT/export) | `Not Run` |
| AC-16 | F-11 | chỉ có outbox row | `Not Run` (P1) |
| AC-17 (API) | F-01 | BE-IT `tenantIsolation…` + Contract `responseKeyEnumAndJsonConstantsAreOneToOne`, `i18nFilesHaveParityAndNoEmoji` | 4 template, `UPPER_SNAKE_CASE`, DTO record, 0 `Map` response, message không tiếng Việt |
| AC-17 (workflow) | F-11 | — | `Not Run` (P1) |
| AC-18 | F-10 | Browser Desktop + static ID | Sticky header/footer, lọc/sort/ẩn-cột/đổi-cột/trang, URL sync, Context Menu; Mobile fallback ≥40px |
| AC-19 | F-10 | Browser Dual-Mode + static | F5/Back giữ state, Drawer xếp chồng, 0 emoji, 100% vi/en, 0 `.spec.ts` |
| AC-20 | F-10 | BE-IT + Browser | Backend 11 tests Pass trên PG/Redis; Desktop+Mobile `overflow=0`, `>=40px`, `0 console.error`, ảnh |
| AC-21 (SoD+audit) | F-08 | BE-IT `sodImmutability…` + static 4 bảng | `403 SOD_VIOLATION`; 4 bảng audit có bản ghi |
| AC-21 (workflow+drawer) | F-11 | — | `Not Run` (P1) |
| AC-22 | F-11 | — | `Not Run` (P1) |
| AC-23 | F-11 | — | `Not Run` (P1) |

## 4. Điều kiện kết quả

- **Pass:** có baseline + lệnh chạy thật + log/ảnh tương ứng, actual == expected. Không Pass khi thiếu bằng chứng.
- **Fail:** actual != expected trên baseline đang kiểm (kèm log thật). Dev sửa → retest trong **cùng TR**, tăng version, giữ lần Fail cũ.
- **Blocked:** môi trường/thành phần phụ thuộc không chạy được (ghi lệnh + error thật).
- **Not Run:** chưa/chắc chắn không thực thi trong gói việc (P1, To Do, thiếu fixture) — kèm lý do.
- Không đánh Done/Pass/Approved thay PM/khách hàng; không đóng Sprint khi còn Critical/High mở.
