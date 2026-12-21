# [ANL-S13-008] Phân Tích Mục 3–4 (Rework 5) — Vị Trí Kho Trên Bản Đồ (Leaflet/OSM) & Lưới Cấu Hình Khu/Kệ/Ô

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | ANL-S13-008 / Phân tích yêu cầu (Bước 02) / Sprint 13 — `sprint_13_plugin_inventory`, Rework 5 (2026-12-19), mục 3–4 của 10 yêu cầu người dùng; module `inventory` trên Modular Monolith SME |
| Trạng thái / phiên bản / cập nhật | **Draft 0.1 — Ba nguồn, chờ `sdlc-pm` gate (`TASK-774`)**; khách hàng/reviewer độc lập **Pending** / 0.1 / 2026-12-19 |
| Owner / reviewer | `sdlc-ba` / `sdlc-pm` (gate `TASK-774`); người dùng là nguồn yêu cầu (**Owner-directed 2026-12-19**), BA không tự ký thay |
| Nguồn yêu cầu | Nguyên văn mục 3–4 tại [READ-S13-001](../00_READING_GUIDE.md) §11.1 = [FEAT-86](../07_items/FEAT-86_inventory_feedback_2026_12_19_rework5.md) §1 = [HANDOFF-S13-REWORK5](../07_items/00_HANDOFF-S13-REWORK5.md) §1 |
| Đầu vào | [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) 0.1 · [HANDOFF-S13-REWORK5](../07_items/00_HANDOFF-S13-REWORK5.md) 0.1 · [TASK-777](../07_items/TASK-777_inventory_warehouse_map_location.md) · [TASK-778](../07_items/TASK-778_inventory_location_grid_config.md) · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 · [ANL-S13-003](./03_ANL-S13-003_warehouse_admin_workflows.md) 0.1 · [BENCH-S13-003](../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md) 0.1 · [DES-UI-S13-002](../06_designs/ui/02_DES-UI-S13-002_inventory_rework4_ux_ui.md) 0.1 · [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 · code đọc trực tiếp (chỉ đọc) baseline `486e18f5`: `Warehouse.java`, `WarehouseZone.java`, `WarehouseRack.java`, `WarehouseBin.java`, `V12.10.0__inventory_module_schema.sql`, `MasterDataService.java`, `InventoryMasterDataResource.java`, `InventoryRequestDtos.java`, `inventory-warehouse-drawer.component.*`, `inventory-location-drawer.component.*`, `inventory-api.service.ts`, `plugins/inventory/web/src/plugin-main.ts`, `src/frontend/web/package.json`, `deployments/docker/web/nginx.conf` |
| Đọc trước / đọc tiếp | Đọc trước: [AGENTS.md](../../../../AGENTS.md), [agent_ba.md](../../../../.agents/rules/agent_ba.md), [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md), [api_standards.md](../../../../.agents/rules/api_standards.md), [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md), [BENCH-S13-003](../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md). Đọc tiếp: [ANL-S13-007](./07_ANL-S13-007_navigation_and_role_home.md), [ANL-S13-009](./09_ANL-S13-009_shared_ux_table_form_session_mobile.md), [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md); sau gate PM: `sdlc-architect` (`TASK-773`) → `DES-DB/API-S13-004`, `DES-UI-S13-003` |

> **Quy ước:** **Đã kiểm chứng** = đọc code/tài liệu cục bộ có `file:line`; **Chưa kiểm chứng** = chưa chạy runtime/network/browser; **Đề xuất** = phân tích/AC đề xuất của BA, chưa phải thiết kế chốt hay approval. Tài liệu **không** thay `CONF-S13-005`, không đổi trạng thái item, không tự ký approval/QA.

---

## 1. Mục tiêu, phạm vi & hiện trạng

### 1.1. Mục tiêu & phân loại

- **Mục 3** (nguyên văn): “Thông tin kho thêm option vị trí trên bản đồ, dùng leaflet, arcgis, open street map để hiển thị và pick vị trí hoặc tìm vị trí” → **tính năng mới**, đổi scope/AC (`TASK-777`), cần migration additive + API + UI bản đồ.
- **Mục 4** (nguyên văn): “Thêm ô grid để cầu hình khu/ô/kệ cho kho cho tường mình” → **tính năng mới**, đổi scope/AC (`TASK-778`), xây trên nền `warehouse_zones`/`warehouse_racks`/`warehouse_bins` hiện có, cần thiết kế lưới + cơ chế lưu.

### 1.2. Hiện trạng đã kiểm chứng

| Hạng mục | Hiện trạng | Dẫn chứng |
| :--- | :--- | :--- |
| Entity/DB kho | `warehouses` có `branch_id, code, name, name_en, warehouse_type, bin_mode, is_active, allow_negative_stock, require_qc, *_prefix, custom_fields_data, form_version, created_at/by, updated_at/by`; **không có** `latitude/longitude/address` | `Warehouse.java:26-95`; `V12.10.0__inventory_module_schema.sql:12-37` |
| API kho | `GET/POST /warehouses`, `GET/PUT /warehouses/{id}`, `PATCH /warehouses/{id}/status`; `CreateWarehouseRequest`/`UpdateWarehouseRequest`/`WarehouseDto` không có trường tọa độ/địa chỉ | `InventoryMasterDataResource.java:45-97`; `InventoryRequestDtos.java:17-23`; `InventoryResponseDtos.java:34-48` |
| UI kho | Drawer tạo/sửa kho có code/name/name_en/branch/type/bin_mode/toggle negative/QC; tab `info` chi tiết chỉ các trường trên; **không có** mục bản đồ/địa chỉ/tọa độ | `inventory-warehouse-drawer.component.html:12-170`; `inventory-warehouse-drawer.component.ts:314-322` (payload tạo) |
| Thư viện/bundle | Web deps chỉ Angular/RxJS/qrcode/tslib; **không có** `leaflet`; module inventory build thành custom element đăng ký qua `createApplication` + `/modules/inventory/main.js` | `src/frontend/web/package.json:12-23`; `plugins/inventory/web/src/plugin-main.ts:62-109`; `scripts/build-web-sme.mjs:40-51` |
| CSP/network | `deployments/docker/web/nginx.conf` không đặt CSP (chỉ `Cache-Control`, `Content-Type`); không thấy CSP trong `src/backend/src/main/resources`/`deployments`; ADR cũ chỉ nhắc nguyên tắc CSP cho runtime plugin (lịch sử) | `deployments/docker/web/nginx.conf:1-53`; `deployments/docker/web/nginx-tls.conf:1-26` |
| Entity/DB vị trí | `warehouse_zones(id,tenant_id,warehouse_id,code,name,sort_order,created_at)` unique `(tenant_id,warehouse_id,code)`; `warehouse_racks(id,tenant_id,warehouse_id,zone_id,code,name,sort_order,created_at)` unique `(tenant_id,zone_id,code)`; `warehouse_bins(id,tenant_id,warehouse_id,zone_id,rack_id,code,name,is_default,is_frozen,is_active,created_at)` unique `(tenant_id,warehouse_id,code)`; bin **không có** `sort_order`/tọa độ lưới | `V12.10.0__inventory_module_schema.sql:39-75`; `WarehouseZone.java:19`; `WarehouseRack.java:19`; `WarehouseBin.java:19` |
| API vị trí | `GET/POST /warehouses/{id}/zones` (POST nhận **query params** `code,name,sort_order`; `CreateZoneRequest` record không dùng), `GET /warehouses/{id}/racks`, `POST /zones/{id}/racks` (JSON `CreateRackRequest`), `GET/POST /warehouses/{id}/bins` (JSON `CreateBinRequest`; GET phân trang mặc định 20, lọc `zone_id/rack_id/is_frozen`), `PATCH /bins/{id}/freeze`, `PATCH /bins/{id}/default` | `InventoryMasterDataResource.java:99-160`; `InventoryRequestDtos.java:30-34`; `inventory-api.service.ts:570-609` |
| Service vị trí | `createZone/createRack/createBin` tạo lẻ, sinh UUID server, kiểm trùng mã (`INV_ZONE_CODE_EXISTS`/`INV_RACK_CODE_EXISTS`/`INV_BIN_CODE_EXISTS`), kiểm zone/rack thuộc kho/zone (`INV_ZONE_WAREHOUSE_MISMATCH`, `INV_RACK_WAREHOUSE_MISMATCH`, `INV_RACK_ZONE_MISMATCH`), ghi audit `WAREHOUSE_ZONE/RACK/BIN`; chưa có bulk | `MasterDataService.java:287-460` |
| UI vị trí | Tab “Vị trí” trong drawer kho là danh sách phẳng zones → racks → bins, nút thêm lẻ từng zone/rack/bin (`inventory-warehouse-btn-add-zone`, `-btn-add-bin`, `inventory-zone-btn-add-rack-*`, `inventory-zone-btn-add-bin-*`, `inventory-rack-btn-add-bin-*`); drawer `inventory-location-drawer` tạo 1 bản ghi | `inventory-warehouse-drawer.component.html:189-315`; `inventory-location-drawer.component.{html,ts}` |

### 1.3. Trong phạm vi / ngoài phạm vi (đề xuất)

- **Trong phạm vi mục 3:** lưu tọa độ/địa chỉ cho kho (nullable); hiển thị bản đồ trong drawer kho (chế độ xem + chế độ tạo/sửa); chọn vị trí bằng click/kéo marker; tìm vị trí theo địa điểm/tọa độ; xóa vị trí; validate; phân quyền; audit; fallback khi không tải được tile/mất mạng; tài liệu CSP/provider config; test backend PostgreSQL/Redis thật + browser desktop/mobile.
- **Trong phạm vi mục 4:** lưới cấu hình khu/kệ/ô trên nền 3 entity hiện có; tạo/sinh hàng loạt theo mẫu với xem trước; kiểm trùng/giới hạn; lưu và hiển thị lại lưới sau F5; thao tác với bin hiện có (xem/freeze/mở khóa/default) từ ô lưới; phân quyền `warehouse:manage`; audit; URL state; desktop/mobile; test backend thật + browser.
- **Ngoài phạm vi (đề xuất):** bản đồ 3D/indoor map của kho; theo dõi GPS realtime; chỉ đường; nhiều marker/đa kho trên một bản đồ; tự host tile server/geocoder (chỉ cấu hình URL); kéo-thả sắp xếp vật lý kệ/ô nâng cao (P1 nếu khách hàng muốn); nhập/xuất file layout; đồng bộ sang module khác; thêm dịch vụ ngoài (Kafka/MongoDB/MinIO…).

---

## 2. Mục 3 — Vị trí kho trên bản đồ

### 2.1. User stories

| Mã | User story | Vai | Trace |
| :--- | :--- | :--- | :--- |
| `US-R5-03a` | As a quản trị kho (V2), I want chọn vị trí kho trên bản đồ bằng click/kéo marker hoặc tìm theo địa điểm/tọa độ và lưu lại, so that thông tin kho có vị trí địa lý rõ ràng cho vận hành/giao nhận. | V2 | Mục 3; `TASK-777`; `AC-S13-005-03` |
| `US-R5-03b` | As a người xem kho (V1/V3/V4 có `warehouse:read`), I want xem vị trí kho trên bản đồ (hoặc trạng thái “chưa có vị trí”/“không tải được bản đồ”), so that tôi biết kho ở đâu mà không cần quyền sửa. | V1–V4 (đọc) | Mục 3; `AC-S13-005-03` |
| `US-R5-03c` | As a người dùng mất mạng/không tải được tile, I want vẫn nhập/lưu được tọa độ bằng text và thấy thông báo rõ, so that không bị chặn nghiệp vụ bởi dịch vụ bản đồ ngoài. | V2 | Mục 3; `AC-S13-005-03` |

### 2.2. Quyết định công nghệ đề xuất (chờ Architect/khách hàng chốt)

| Hạng mục | Đề xuất BA | Lý do | Rủi ro / cần Architect chốt |
| :--- | :--- | :--- | :--- |
| Thư viện bản đồ | **Leaflet** (BSD-2-Clause), bundle vào `/modules/inventory/main.js` (không CDN) hoặc shared nếu Architect muốn dùng chung; CSS Leaflet nhập cùng bundle module | Người dùng nêu Leaflet/ArcGIS/OSM; Leaflet nhẹ, không cần API key, phù hợp “hạn chế tối đa thư viện thứ 3” hơn ArcGIS SDK | Cần Architect duyệt dependency mới (`Q-R5-05`); kích thước bundle tăng; marker icon asset path trong bundle/shadow DOM; phải cấu hình `leaflet` trong angular.json/build |
| Tile mặc định | **OpenStreetMap** raster tile (`https://tile.openstreetmap.org/{z}/{x}/{y}.png`), `maxZoom` theo chính sách (ví dụ 19), attribution bắt buộc “© OpenStreetMap contributors” + link copyright | Có sẵn, miễn phí; đã kiểm chứng tài liệu Leaflet + OSM tile policy (xem `BENCH-S13-003`) | **Không** cho phép offline/prefetch/scrape tile (OSM policy); nếu cần offline/ổn định phải đổi provider/tự host; cấu hình URL để đổi sang ArcGIS/nhà cung cấp khác |
| Tìm kiếm địa điểm | Nhập tọa độ trực tiếp + nút “Tìm” gọi **Nominatim** (hoặc URL geocoder cấu hình) **chỉ khi người dùng bấm** (không autocomplete), giới hạn 1 request/giây, gửi header/Referer định danh ứng dụng, cache kết quả | Nominatim policy cấm autocomplete, yêu cầu 1 req/s, cache, định danh | Cần URL cấu hình `@ConfigProperty`/env hoặc cấu hình frontend runtime; không gửi dữ liệu cá nhân; lỗi/timeout phải báo i18n; nếu khách hàng không muốn gọi dịch vụ ngoài thì chỉ nhập tọa độ |
| Lưu dữ liệu | `warehouses`: thêm cột **nullable** `latitude NUMERIC(9,6)`, `longitude NUMERIC(9,6)`, `address VARCHAR(512)` (tên/kiểu cột chờ `DES-DB-S13-004`); migration Flyway mới additive, không sửa `V12.10.0`; cập nhật `@RegisterEntity(fields=...)` cho `Warehouse`; DTO request/response + `InventoryResponseKey`/`Json` additive | Giữ dữ liệu cũ; kho chưa có vị trí vẫn hợp lệ | Kiểu số/độ chính xác, ràng buộc CHECK (-90..90, -180..180), cột địa chỉ có cần không (`Q-R5-06`); RLS/Entity Registry |
| API | Mở rộng `CreateWarehouseRequest`/`UpdateWarehouseRequest`/`WarehouseDto` thêm trường tọa độ/địa chỉ (additive, `@JsonProperty` snake_case) **hoặc** endpoint riêng `PATCH /warehouses/{id}/location` — Architect chọn theo khuôn mẫu 4 API; quyền `inventory:warehouse:manage` cho ghi, `warehouse:read` cho đọc; audit before/after | Đúng 4 khuôn mẫu, không phá contract cũ | Validation field errors (`errors[].field/code/params`) i18n; lỗi ngoài miền; cặp lat/lng nửa vời; không nhận UUID/tenant từ client |
| Cấu hình/CSP | Không hardcode URL tile/geocoder trong code; cấu hình qua biến môi trường/`@ConfigProperty` hoặc cấu hình runtime phía web; nếu bật CSP sau này phải cho phép `img-src` tile host + `connect-src` geocoder host (và style/font Leaflet nếu cần); ghi vào deployment guide | Không khóa nhà cung cấp; deploy SME/on-prem | **Architect chốt** cơ chế cấu hình (env/API/config file), CSP header hay không, có cần proxy same-origin để tránh CSP/lộ Referer không; ghi rõ trong `deployment_guide` |
| Fallback offline | Bản đồ là lớp phụ: nếu tile/script không tải được → hiện thông báo i18n + ô nhập lat/lng vẫn dùng được; không chặn submit; không tự gọi lại liên tục; không lưu cache tile để dùng offline | OSM policy cấm offline; nghiệp vụ không phụ thuộc bản đồ | Cần test chặn mạng và tile lỗi; giới hạn retry |

### 2.3. Quy tắc nghiệp vụ (`BR-R5-17..`)

| Mã | Quy tắc đề xuất |
| :--- | :--- |
| `BR-R5-17` | **Tọa độ hợp lệ:** `latitude ∈ [-90, 90]`, `longitude ∈ [-180, 180]`; chỉ chấp nhận cặp đủ cả hai hoặc đều rỗng; `address` tối đa 512 ký tự (nếu dùng); lỗi trả field error i18n (`INV_VALIDATION_REQUIRED`/`INV_LAT_LNG_INVALID` hoặc mã mới do Architect chốt), giữ dữ liệu form, focus trường lỗi đầu. |
| `BR-R5-18` | **Quyền & tenant/RLS:** đọc vị trí theo `warehouse:read` + phạm vi tenant/branch; ghi theo `warehouse:manage`; trái quyền 403 i18n, không đổi dữ liệu; API không trả tọa độ kho ngoài phạm vi; validate branch như hiện có. |
| `BR-R5-19` | **Audit & lịch sử:** tạo/sửa/xóa tọa độ ghi audit `WAREHOUSE` (before/after tối thiểu lat/lng/address) bằng writer hiện có; không ghi PII/secret; có thể xem qua audit drawer. |
| `BR-R5-20` | **Hiển thị & tương tác bản đồ:** chỉ khởi tạo bản đồ khi mở drawer/mục bản đồ (không nạp tile ở danh sách); có marker tại vị trí đã lưu; click bản đồ hoặc kéo marker cập nhật lat/lng (định dạng 6 chữ số thập phân hoặc theo thiết kế) vào ô nhập; nút “Xóa vị trí”; tìm kiếm trả danh sách kết quả ngắn gọn (không autocomplete) để chọn; attribution OSM hiển thị luôn thấy khi bản đồ tải được. |
| `BR-R5-21` | **Không chặn nghiệp vụ khi lỗi bản đồ:** tile/geocoder lỗi/phản hồi chậm/không có mạng → thông báo i18n + vẫn nhập tay tọa độ/lưu bình thường; không gọi lại quá giới hạn (retry thủ công); không ẩn nút Lưu. |
| `BR-R5-22` | **Kho không có vị trí:** hiển thị trạng thái rỗng rõ (“Chưa có vị trí trên bản đồ” + nút thêm nếu có quyền), không hiện bản đồ tọa độ mặc định gây hiểu nhầm; bản đồ chỉ hiện khi có tọa độ hoặc khi vào chế độ chọn. |
| `BR-R5-23` | **Không phá vỡ dữ liệu/contract:** trường mới nullable; API/DTO cũ vẫn đọc được; không sửa migration cũ; không DDL runtime; không sinh UUID client cho entity; giữ ID canonical hiện có, ID mới theo `inventory-warehouse-map-*`/`inventory-warehouse-input-lat/lng/address` do DES chốt. |
| `BR-R5-24` | **i18n/Zero-Emoji/accessibility:** tên địa điểm/tọa độ/ lỗi/ nút/ aria-label/tooltip đều qua `vi`/`en`; bản đồ có mô tả trợ năng (`aria-label`/text tọa độ thay thế); điều khiển bàn phím cho ô nhập, nút tìm/chọn/xóa; không chỉ dựa vào màu; Mobile `390×844` vùng chạm `>=40px`, `overflow=0`, bản đồ cao cố định/hợp lý không đẩy footer ngoài viewport. |

### 2.4. Luồng chính & nhánh lỗi

**A. Tạo kho có vị trí (V2, `warehouse:manage`, mode create)**
1. Mở drawer tạo kho → cuộn tới mục “Vị trí trên bản đồ”.
2. Chọn vị trí: click bản đồ / kéo marker / nhập lat-lng / tìm theo địa điểm rồi chọn kết quả; nút dùng vị trí hiện tại (nếu Architect duyệt, cần quyền trình duyệt) là tùy chọn.
3. Lưu kho → `POST /warehouses` kèm `latitude/longitude/address`; 201 → đóng/mở chi tiết kho thấy bản đồ đúng vị trí; lỗi field → inline 1 nơi, giữ dữ liệu.

**B. Xem/sửa vị trí kho hiện có**
1. Mở chi tiết kho tab `info` → thấy mục vị trí: nếu có tọa độ → bản đồ read-only + tọa độ/địa chỉ; nếu chưa có → trạng thái rỗng.
2. Bấm Sửa (`inventory-warehouse-btn-edit`) → bản đồ chuyển chế độ chọn; sửa; Lưu → `PUT /warehouses/{id}` (hoặc endpoint location) → cập nhật + audit; F5 giữ drawer/tab/giá trị đã lưu.

**C. Nhánh lỗi/rỗng**
- Không tải được tile/script Leaflet: thông báo i18n, ô nhập tọa độ vẫn hoạt động, Lưu không bị chặn.
- Geocoder trả rỗng/lỗi/timeout/429: thông báo i18n, không tự động gửi lại; người dùng có thể nhập tay.
- Tọa độ sai miền / thiếu một trong hai: lỗi field tương ứng, focus trường đầu, giữ dữ liệu.
- Người dùng chỉ có `warehouse:read`: không thấy nút Sửa/chọn vị trí; gọi API ghi trả 403 i18n.
- Kho ngoài phạm vi tenant/branch: 403/ẩn như hiện hành.

### 2.5. AC đề xuất cho mục 3 (`AC-S13-005-03`)

**Given** kho có/không có tọa độ và người dùng có quyền theo vai, **When** mở drawer kho (xem/tạo/sửa) và thao tác vị trí bản đồ, **Then**:
- (a) **Dữ liệu & API:** `Warehouse` có cột nullable `latitude/longitude/address` qua migration Flyway mới additive (không sửa migration cũ), Entity Registry cập nhật; API đọc/ghi đúng 4 khuôn mẫu, DTO định kiểu + `ResponseKey`/`@JsonProperty`; lưu rồi đọc lại/F5 khôi phục đúng; kho chưa có tọa độ vẫn tạo/đọc/sửa bình thường; tenant/RLS cách ly; audit before/after; backend test PostgreSQL/Redis thật (happy path + validation + 403 + tenant cô lập).
- (b) **Chọn/tìm vị trí:** click bản đồ, kéo marker, nhập tay lat/lng, tìm theo địa điểm (không autocomplete, tôn trọng giới hạn nhà cung cấp) hoặc tọa độ đều cập nhật ô tọa độ; nút xóa vị trí hoạt động; attribution OSM hiển thị.
- (c) **Validate/quyền:** lat/lng ngoài miền, thiếu cặp → lỗi field i18n 1 nơi, giữ dữ liệu, focus trường lỗi đầu; thiếu `warehouse:manage` → không thấy/không sửa được, gọi API trực tiếp 403 i18n; `warehouse:read` xem được bản đồ/trạng thái rỗng.
- (d) **Fallback offline/CSP:** chặn tile/network → vẫn nhập/lưu tọa độ được, thông báo lỗi i18n rõ, không `console.error` do app; URL tile/geocoder cấu hình được (không hardcode); CSP/deployment guide ghi rõ host cần cho phép + rủi ro tile ngoài; không offline/prefetch tile trái OSM policy.
- (e) **UI/UX:** Desktop `1440×1000` + Mobile `390×844`: bản đồ nằm trong drawer, không tràn ngang (`overflow=0`), touch `>=40px`, trạng thái loading/rỗng/lỗi đủ, 0 raww key/emoji, i18n 4 file parity, stable ID `inventory-warehouse-map-*` (DES chốt), 0 `console.error`.
- **Truy vết:** `RAW-S13-003` mục 3 (`D-R5-03`, `A-R5-04/05`, `GAP-R5-03`); `TASK-777`; `BL-R5-01/02` (BENCH-S13-003).

### 2.6. Câu hỏi mở cho mục 3

`Q-R5-05` (thư viện/dependency), `Q-R5-06` (geocoder/địa chỉ), `Q-R5-07` (fallback offline UI). Chi tiết tại [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) §1.4. Các điểm **Architect bắt buộc chốt** trong `DES-*-S13-004`/`ADR-S13-008`: cơ chế cấu hình tile/geocoder; CSP header (có/không, giá trị); cách bundle Leaflet trong `/modules/inventory/main.js` (CSS/icon asset/shadow DOM); endpoint/field contract; migration; test cách ly tenant; rủi ro tải tile ngoài/offline được ghi trong deployment guide.

---

## 3. Mục 4 — Lưới cấu hình khu/kệ/ô

### 3.1. User story

| Mã | User story | Vai | Trace |
| :--- | :--- | :--- | :--- |
| `US-R5-04a` | As a quản trị kho (V2), I want cấu hình khu/kệ/ô theo **lưới trực quan** (chọn khu, số kệ/dãy, số tầng/ô, mẫu mã, xem trước) và lưu hàng loạt, so that tôi tạo cấu trúc vị trí kho nhanh, rõ ràng, không phải thêm từng ô một. | V2 | Mục 4; `TASK-778`; `AC-S13-005-04` |
| `US-R5-04b` | As a người dùng có quyền xem kho (`warehouse:read`), I want xem lưới vị trí hiện có (kệ × ô) và trạng thái ô (mặc định/khóa/trống), bấm ô để xem/khóa/mở khóa ô nếu có quyền, so that tôi hiểu bố cục kho và thao tác nhanh. | V2/V3/V4 (đọc; V2 ghi) | Mục 4; `AC-S13-005-04` |
| `US-R5-04c` | As a quản trị kho, I want sửa/xóa hoặc đổi vị trí lưới (nếu được phép) được kiểm soát, không phá mã hoặc dữ liệu tồn hiện có, so that lưới luôn khớp dữ liệu vị trí thực tế. | V2 | Mục 4; `AC-S13-005-04`; `Q-R5-09` |

### 3.2. Thiết kế nghiệp vụ đề xuất trên nền hiện có

**Mô hình khái niệm (đề xuất, chờ `DES-DB-S13-004`):**

```
Kho (warehouses)
 └─ Khu (warehouse_zones: code, name, sort_order)
     └─ Kệ/Dãy (warehouse_racks: code, name, sort_order, zone_id)
         └─ Ô/Tầng (warehouse_bins: code, name, rack_id, zone_id, is_default, is_frozen, is_active)
```

- **Lưới 2 chiều trong mỗi khu (đề xuất):** hàng = kệ/dãy (rack), cột = tầng/ô (bin) hoặc ngược lại tùy `DES-UI`; người dùng nhập:
  - Khu: chọn/tạo khu (`code`, `name`, `sort_order`).
  - Kệ: số kệ (hoặc danh sách mã kệ), mã/prefix kệ, tên tự sinh nếu cần.
  - Ô: số tầng/ô mỗi kệ (hoặc số cột), mẫu mã ghép có tham số `{zone}/{rack}/{level}/{bin}` (ví dụ `A-R01-L1` hoặc `A-01-01`), độ đệm số (`padStart`), bước số, tên tự sinh (`Khu A - Kệ 01 - Ô 01` hoặc tùy chọn).
  - **Xem trước (preview):** bảng/lưới hiển thị các mã sẽ tạo, đánh dấu trùng mã với dữ liệu hiện có, cảnh báo vượt giới hạn trước khi lưu.
- **Cơ chế lưu dự kiến (đề xuất):**
  1. **Sinh mã phía client để xem trước, không phải nguồn sự thật:** server kiểm trùng/validate lại toàn bộ; không tin mã client làm khóa (idempotency/bulk semantics do `DES-API`).
  2. **Dùng 3 entity hiện có** (`warehouse_zones`, `warehouse_racks`, `warehouse_bins`) — không tạo bảng mới tách rời.
  3. **Bố cục lưới lâu dài:** đề xuất bổ sung cột **nullable** additive vào `warehouse_bins` (và/hoặc `warehouse_racks`) để tái dựng lưới sau F5: ví dụ `grid_row INT`, `grid_col INT`, `grid_level INT` (tên/kiểu do `DES-DB-S13-004` chốt), hoặc lưu trong `warehouse_zones.custom`-like JSON nếu Architect muốn tránh thêm cột — nhưng **đề xuất cột tường minh** vì truy vấn/lọc/sắp xếp dễ và đúng Entity Registry; bản ghi cũ `NULL` → fallback hiển thị danh sách phẳng theo `code`/`sort_order`. `warehouse_bins` hiện không có `sort_order` (chỉ zone/rack có) — có thể dùng `grid_*`/bổ sung `sort_order` nullable.
  4. **API lưu (đề xuất):** một trong hai phương án — Architect chọn trong `DES-API-S13-004`:
     - **Phương án 1 (ưu tiên):** API bulk mới (ví dụ `POST /api/v1/inventory/warehouses/{id}/locations/bulk` hoặc `/zones/{id}/racks/bulk`) nhận mô tả lưới/khu/kệ/ô + `idempotency_key` do client/UI gửi (UUID idempotency do server/thiết kế, không dùng làm entity ID), thực hiện trong một transaction tenant: validate toàn bộ → tạo zone/rack/bin còn thiếu → trả kết quả từng phần/tổng số; lỗi trùng/không hợp lệ trả 409/400 field errors rõ; giới hạn số lượng (ví dụ `zones <= 50`, `racks/khu <= 100`, `bins/lần <= 2000` — chờ chốt) và trả lỗi rõ nếu vượt, không cắt im lặng.
     - **Phương án 2:** dùng API hiện có `POST /warehouses/{id}/zones`, `/zones/{id}/racks`, `/warehouses/{id}/bins` gọi tuần tự theo lô nhỏ; cần sửa/chuẩn hóa `createZone` nhận JSON body (`CreateZoneRequest` hiện chưa dùng, đang query params) và có thể cần thêm `sort_order`/`grid_*` vào DTO; lỗi giữa chừng phải báo rõ bản ghi nào đã tạo (không rollback được nếu gọi rời) → kém an toàn hơn phương án 1.
  5. **Không cho xóa cứng bản ghi đang có tồn/đang dùng** (nếu phạm vi cho xóa); tắt/không tạo ô trùng mã; giữ `is_default/is_frozen/is_active` nguyên trạng; thao tác khóa/mở khóa bin dùng `PATCH /bins/{id}/freeze` hiện có; đặt mặc định dùng `PATCH /bins/{id}/default` hiện có.
  6. **Audit:** mỗi zone/rack/bin tạo mới ghi audit như hiện tại; nếu bulk thì ghi audit tổng hợp/liên kết theo `DES-DB` (tối thiểu đủ truy vết người/thời điểm/đối tượng).
  7. **Ràng buộc dữ liệu:** unique hiện có `(tenant_id, warehouse_id, code)` cho zone/bin, `(tenant_id, zone_id, code)` cho rack; `grid_*` nullable; không đổi dữ liệu cũ; migration additive mới, không sửa `V12.10.0`.

### 3.3. Quy tắc nghiệp vụ (`BR-R5-25..`)

| Mã | Quy tắc đề xuất |
| :--- | :--- |
| `BR-R5-25` | **Lưới trên nền 3 tầng hiện có:** không tạo khái niệm vị trí song song; khu = `WarehouseZone`, kệ = `WarehouseRack`, ô = `WarehouseBin`; giữ API/route/entity/audit hiện có; mọi thao tác qua `warehouse:manage` (ghi) / `warehouse:read` (xem). |
| `BR-R5-26` | **Sinh hàng loạt có xem trước & kiểm soát:** người dùng xem trước danh sách mã sẽ tạo; mã trùng với hiện có bị chặn/cảnh báo rõ (`INV_ZONE_CODE_EXISTS`/`INV_RACK_CODE_EXISTS`/`INV_BIN_CODE_EXISTS` hoặc lỗi bulk tương ứng); vượt giới hạn kích thước/thời gian → lỗi rõ, không tạo dở dang nếu dùng bulk transaction; bỏ trống ô không hợp lệ. |
| `BR-R5-27` | **Mã hóa/định dạng nhất quán:** mẫu mã hỗ trợ trường `zone/rack/level/bin` (hoặc tương đương), độ đệm số; hiển thị `mã - tên`; không sinh ký tự lạ/ID trùng; mã là ASCII không dấu nếu quy ước hiện hành yêu cầu (validate theo backend hiện có). |
| `BR-R5-28` | **Hiển thị lưới & tương tác:** lưới hiển thị ô có mã, trạng thái (mặc định/khóa/hoạt động), bấm/chọn ô mở chi tiết hoặc thao tác nhanh (khóa/mở khóa/mặc định nếu có quyền); ô đã có dữ liệu không bị ghi đè khi tạo lưới mới (bỏ qua/cảnh báo/không tạo trùng theo lựa chọn người dùng + chặn server); lưới cuộn trong khung trên mobile, không tràn trang. |
| `BR-R5-29` | **URL state & F5:** chế độ lưới/tab lưu trên URL (ví dụ `?tab=locations&view=grid&zone=<id>` hoặc param tương đương do DES chốt), F5/Back/Forward giữ chế độ lưới/khu đang chọn; đóng/mở drawer không mất trạng thái; không dùng `signal()` thuần. |
| `BR-R5-30` | **Chất lượng i18n/ID/a11y:** 100% nhãn/placeholder/lỗi/tooltip/aria-label qua `vi`/`en` parity; Zero-Emoji; lưới có semantic/`role` phù hợp, điều hướng bàn phím giữa ô, tiêu đề cột/hàng, focus rõ; touch `>=40px` mobile; `overflow=0`; 0 `console.error`. |
| `BR-R5-31` | **Không phá vỡ dữ liệu:** bản ghi hiện có vẫn đọc/sửa/khóa bình thường; `grid_*` null fallback danh sách phẳng; không migration phá dữ liệu/không DDL runtime; không tự sinh UUID client cho entity; giữ ID canonical `inventory-warehouse-locations`, `inventory-zone-row-*`, `inventory-bin-list-*` (hoặc mapping do DES chốt). |

### 3.4. Luồng chính & nhánh lỗi

**A. Tạo lưới (V2, `warehouse:manage`)**
1. Mở chi tiết kho → tab “Vị trí” → bấm “Tạo lưới” (ID mới theo DES).
2. Chọn khu (hiện có hoặc tạo mới), nhập số kệ/dãy, mã kệ/mẫu, số tầng/ô mỗi kệ, mẫu mã ô, độ đệm → bấm “Xem trước”.
3. Preview hiển thị lưới/mã dự kiến, đánh dấu số lượng + mã trùng (nếu có). Bấm “Lưu” → gọi API bulk (hoặc lô API hiện có theo quyết định) → thành công: đóng wizard, tải lại zones/racks/bins, lưới hiển thị các ô vừa tạo, toast thành công, audit.
4. Lỗi: vượt giới hạn/trùng/không hợp lệ → hiển thị lỗi 1 nơi, giữ dữ liệu nhập, không tạo bản ghi rác; 403/thiếu quyền → thông báo i18n.

**B. Xem/thao tác lưới hiện có**
1. Tab “Vị trí” mặc định có thể là lưới hoặc danh sách (DES chốt); chọn khu → lưới kệ × ô; bấm ô → mở chi tiết/quick action (khóa/mở khóa/mặc định nếu đủ quyền, dùng API hiện có + xác nhận/lý do nếu cần).
2. URL giữ `tab=locations&view=grid&zone=...`; F5/Back/Forward khôi phục; ô đang chọn highlight.
3. Kho `bin_mode=NONE`: giữ thông báo hiện có (`inventory-warehouse-none-note`) hoặc ẩn lưới nếu không dùng bin (DES chốt); `SIMPLE`/`FULL_TREE` hiển thị lưới/danh sách.

**C. Nhánh rỗng/lỗi:** chưa có khu/kệ/ô → empty state + nút tạo lưới (nếu có quyền); lỗi tải → error + retry; chỉ đọc → không thấy nút tạo/sửa/khóa.

### 3.5. AC đề xuất cho mục 4 (`AC-S13-005-04`)

**Given** kho có `bin_mode` phù hợp và người dùng `warehouse:manage` (ghi) hoặc `warehouse:read` (xem), **When** mở tab “Vị trí”/lưới và tạo hoặc thao tác lưới khu/kệ/ô, **Then**:
- (a) **Cấu hình lưới:** nhập khu/kệ/số tầng-ô/mẫu mã → xem trước đúng số lượng + mã + cảnh báo trùng; lưu thành công tạo đúng `warehouse_zones`/`warehouse_racks`/`warehouse_bins` (hoặc bulk API được duyệt), trả kết quả rõ; không tạo bản ghi trùng; mã/unique/zone-rack-thuộc-kho đúng ràng buộc hiện có; giới hạn vượt → lỗi rõ, không tạo dở dang/cắt im lặng.
- (b) **Hiển thị & tái dựng lưới:** sau lưu/F5/Back/Forward lưới hiển thị đúng kệ × ô, mã + trạng thái (mặc định/khóa/hoạt động), bấm ô xem/khóa/mở khóa/đặt mặc định theo quyền (dùng API hiện có); bản ghi cũ không có tọa độ lưới vẫn hiển thị (fallback danh sách phẳng) và không bị mất/sửa; URL state giữ chế độ lưới/khu.
- (c) **Dữ liệu/tenant/quyền:** migration additive mới (nếu có cột lưới) nullable, không sửa migration cũ, Entity Registry cập nhật, RLS/tenant đúng; thiếu quyền → ẩn/disable + 403 i18n trực tiếp API, không đổi dữ liệu; audit ghi nhận tạo/sửa; backend test PostgreSQL/Redis thật (bulk thành công, trùng mã, vượt giới hạn, 403, tenant cô lập).
- (d) **UI/UX:** Desktop `1440×1000` + Mobile `390×844`: lưới cuộn trong khung (không tràn trang, `overflow=0`), touch ô/nút `>=40px`, bàn phím chọn ô được, loading/empty/error/retry đủ, lỗi field 1 nơi không xô lệch; i18n 4 file, Zero-Emoji, stable ID `inventory-warehouse-locations-*`/`inventory-location-grid-*` (DES chốt), 0 `console.error`.
- **Truy vết:** `RAW-S13-003` mục 4 (`D-R5-04`, `A-R5-06`, `GAP-R5-04`); `TASK-778`; `BL-R5-03` (BENCH-S13-003); `AC-S13-004-05` (nền vị trí).

### 3.6. Câu hỏi mở cho mục 4

`Q-R5-08` (ý nghĩa lưới/mẫu mã), `Q-R5-09` (sinh mới hay sửa/xóa, có lưu vị trí lưới không), `Q-R5-10` (giới hạn/API bulk). Chi tiết tại [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) §1.4.

---

## 4. Truy vết & bàn giao Architect

| AC đề xuất | Nguồn RAW | Item | Design bắt buộc chốt (`TASK-773`) |
| :--- | :--- | :--- | :--- |
| `AC-S13-005-03` | `RAW-S13-003` mục 3 | `TASK-777` | `DES-DB-S13-004` (cột nullable, migration mới, CHECK, Entity Registry); `DES-API-S13-004` (endpoint/4 khuôn mẫu/DTO/`ResponseKey`/mã lỗi i18n/audit); `DES-UI-S13-003` (vị trí bản đồ trong drawer, ID, i18n key, trạng thái rỗng/lỗi/offline); `DES-ARCH-S13-003`/ADR (Leaflet bundle, cấu hình tile/geocoder, CSP, fallback, network policy, rủi ro) |
| `AC-S13-005-04` | `RAW-S13-003` mục 4 | `TASK-778` | `DES-DB-S13-004` (cột lưới nullable nếu cần, giữ 3 bảng hiện có); `DES-API-S13-004` (bulk vs dùng API hiện có, chuẩn hóa `createZone` body/query, idempotency, giới hạn, lỗi, audit); `DES-UI-S13-003` (màn lưới, wizard xem trước, ID, URL state, mobile, i18n key); `TRACE-S13-001` cập nhật |

**Rủi ro cần Architect/PM ghi rõ trước code:** (1) thêm dependency Leaflet/bundle size/asset path/shadow DOM; (2) tải tile/geocoder ngoài khi triển khai on-prem/offline → fallback + tài liệu CSP/network; (3) OSM/Nominatim usage policy (không autocomplete, 1 req/s, attribution, không offline/scrape) — nếu khách hàng cần ngoài giới hạn phải chọn provider/tự host; (4) migration additive/cột lưới + dữ liệu cũ; (5) khối lượng bản ghi lớn khi bulk (giới hạn + transaction + test); (6) `createZone` hiện dùng query params/`CreateZoneRequest` chưa dùng → thống nhất contract.
