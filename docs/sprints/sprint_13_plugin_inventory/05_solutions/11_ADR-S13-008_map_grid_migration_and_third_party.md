# [ADR-S13-008] Quyết Định Bản Đồ Kho (Leaflet/OSM/Nominatim), Lưới Khu/Kệ/Ô, Migration `V12.13.0` & Ngoại Lệ Thư Viện Thứ 3

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint hoặc phạm vi | ADR-S13-008 / Quyết định kiến trúc (Bước 05) / Sprint 13 — `sprint_13_plugin_inventory`, Rework 5 (2026-12-19); module `inventory` (map vị trí kho, lưới khu/kệ/ô, migration, API bulk), shared/web build, deployment |
| Trạng thái / phiên bản / cập nhật | **Draft — Proposed (In Review)** (`Self-reviewed`; quyết định nền Owner-directed `Q-R5-05..10` 2026-12-19; Addendum A1 provider bản đồ/geocoder Owner-directed 2026-12-21; PM gate DES `TASK-774` phần 2 Pending; khách hàng/reviewer độc lập Pending) / **0.2** / 2026-12-21 |
| Owner / reviewer | Solution Architect (`sdlc-architect`) / Self-reviewed; PM gate [TASK-774](../07_items/TASK-774_pm_gate_conf_des_rework5.md) 0.1 Pending; khách hàng/reviewer độc lập Pending |
| Đầu vào | [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 §4.2–§4.3/§8 · [HANDOFF-S13-REWORK5-ARCH](../07_items/00_HANDOFF-S13-REWORK5-ARCH.md) 0.1 §2 · [ANL-S13-008](../02_analysis/08_ANL-S13-008_warehouse_map_and_location_grid.md) 0.1 · [BENCH-S13-003](../03_benchmarks/03_BENCH-S13-003_inventory_feedback_benchmarks.md) 0.1 · [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) 0.1 · [DES-DB-S13-004](../06_designs/db/04_DES-DB-S13-004_inventory_feedback_db.md) 0.1 · [DES-API-S13-004](../06_designs/api/04_DES-API-S13-004_inventory_feedback_api.md) 0.1 · [DES-UI-S13-003](../06_designs/ui/03_DES-UI-S13-003_inventory_feedback_ui.md) 0.1 · [SOL-S13-003](./10_SOL-S13-003_inventory_feedback_solution.md) 0.1 · [ADR-S22-001](../../sprint_22_modular_monolith/05_solutions/02_ADR-S22-001_supersede_plugin_microservice_to_modular_monolith.md) 1.0 · [BUG-784](../07_items/BUG-784_map_provider_osm_unreachable_and_external_link.md) 0.2 · [HANDOFF-S13-FOLLOWUP2B-DEV](../07_items/00_HANDOFF-S13-FOLLOWUP2B-DEV.md) 0.1 · chỉ đạo trực tiếp Chủ dự án 2026-12-21 (ghi nguồn tại BUG-784 0.1/0.2) · [AGENTS.md](../../../../AGENTS.md) · [agent_architect.md](../../../../.agents/rules/agent_architect.md) · [api_standards.md](../../../../.agents/rules/api_standards.md) · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) · code baseline `486e18f5` (chỉ đọc) + working tree follow-up 2 ngày 2026-12-21 (chưa commit) |
| Đọc trước / đọc tiếp | Đọc trước: [SOL-S13-003](./10_SOL-S13-003_inventory_feedback_solution.md), [ANL-S13-008](../02_analysis/08_ANL-S13-008_warehouse_map_and_location_grid.md), [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md), [HANDOFF-S13-REWORK5-ARCH](../07_items/00_HANDOFF-S13-REWORK5-ARCH.md), [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md), [api_standards.md](../../../../.agents/rules/api_standards.md). Đọc tiếp: [DES-DB-S13-004](../06_designs/db/04_DES-DB-S13-004_inventory_feedback_db.md), [DES-API-S13-004](../06_designs/api/04_DES-API-S13-004_inventory_feedback_api.md), [DES-UI-S13-003](../06_designs/ui/03_DES-UI-S13-003_inventory_feedback_ui.md) |

> **Trạng thái quyết định:** Các lựa chọn Leaflet/OSM/Nominatim, cột nullable, 3 bảng zone/rack/bin và bulk API đã được PM chốt theo chỉ đạo trực tiếp Chủ dự án 2026-12-19 (`HANDOFF-S13-REWORK5-ARCH` §2 `Q-R5-05..10`, Owner-directed). ADR này ghi chi tiết kỹ thuật, phương án bị loại, rủi ro và điểm còn chờ khách hàng xác nhận; **không** thay chữ ký nghiệm thu khách hàng và **không** phải `Approved` cho tới khi PM gate DES.
>
> **Bản 0.2 (Addendum A1, 2026-12-21):** Cập nhật provider tile/geocoder mặc định và bỏ link mở OpenStreetMap ngoài theo chỉ đạo trực tiếp Chủ dự án 2026-12-21 (nguồn: [BUG-784](../07_items/BUG-784_map_provider_osm_unreachable_and_external_link.md) 0.1/0.2). Toàn bộ nội dung 0.1 và các quyết định D1–D7 được giữ nguyên làm lịch sử; **D2 và D3** là quyết định gốc được thay thế/bổ sung bởi Addendum A1 (xem §10), không xóa nội dung cũ.

---

## 1. Bối cảnh & tóm tắt quyết định

### 1.1. Bối cảnh (đã kiểm chứng code baseline `486e18f5`)

- `warehouses` có `code, name, name_en, warehouse_type, bin_mode, is_active, allow_negative_stock, require_qc, *_prefix, custom_fields_data, form_version, created_at/by, updated_at/by`; **không có** tọa độ/địa chỉ (`Warehouse.java`:26-95; [V12.10.0__inventory_module_schema.sql](../../../../src/backend/src/main/resources/db/migration/V12.10.0__inventory_module_schema.sql):12-37).
- `warehouse_zones` → `warehouse_racks` → `warehouse_bins` đã tồn tại với unique `(tenant_id, warehouse_id, code)` (zone/bin), `(tenant_id, zone_id, code)` (rack); bin **không có** `sort_order`/tọa độ lưới; zone/rack có `sort_order` (`V12.10.0`:39-75).
- Web deps chỉ Angular/RxJS/qrcode/tslib, **chưa có** `leaflet` (`src/frontend/web/package.json`:12-23); module inventory build thành custom element `/modules/inventory/main.js` (`plugins/inventory/web/src/plugin-main.ts`:62-109; `scripts/build-web-sme.mjs`).
- nginx web **chưa đặt CSP** (`deployments/docker/web/nginx.conf`:1-53).
- PM kiểm môi trường 2026-12-19: `npm view leaflet version` → `1.9.4` (cài được); `tile.openstreetmap.org` và `nominatim.openstreetmap.org` **không resolve** từ shell hiện tại (`curl` exit 6) → thiết kế bắt buộc fallback offline/không tile và QA phải kiểm cả đường không có bản đồ.
- RLS module: `V12.11.0__module_rls_and_grants.sql` đã `ENABLE + FORCE ROW LEVEL SECURITY` và policy `pol_<table>_tenant` cho `warehouses`, `warehouse_zones/racks/bins`, cùng grant table-level cho `openerp_app`; `openerp_app` là `NOSUPERUSER NOBYPASSRLS`, không owner.

### 1.2. Tóm tắt quyết định

| mã | Quyết định | Hệ quả chính |
| :---: | :--- | :--- |
| **D1** | Duyệt **Leaflet 1.9.x** (khóa phiên bản `1.9.4`/`^1.9.4`) làm ngoại lệ thư viện thứ 3, bundle same-origin trong `/modules/inventory/main.js` + CSS project, **không CDN** | Thêm `leaflet` + `@types/leaflet` (dev) vào `src/frontend/web/package.json`; nâng budget `inventory-plugin`; `divIcon` SVG/CSS marker không dùng asset PNG |
| **D2** | *(Quyết định gốc 0.1 — **thay thế bởi Addendum A1 2026-12-21, §10**: mặc định Esri ArcGIS World Street Map)* Tile mặc định **OpenStreetMap raster** (`https://tile.openstreetmap.org/{z}/{x}/{y}.png`, max zoom 19, attribution bắt buộc) + **cấu hình runtime** qua endpoint `/workspace/map-config` đọc `application.properties`/env; fallback offline bắt buộc | Không hardcode URL tile/geocoder ở frontend; không offline/prefetch/scrape tile; `tileerror` → banner i18n + ô nhập tay vẫn lưu được; `errorTileUrl` same-origin |
| **D3** | *(Quyết định gốc 0.1 — **thay thế/bổ sung bởi Addendum A1 2026-12-21, §10**: mặc định Photon, parse cả Photon GeoJSON lẫn mảng Nominatim)* Tìm vị trí bằng **Nominatim thủ công** (chỉ gọi khi bấm nút, không autocomplete, ≤1 req/s, timeout 8s, tối đa 5 kết quả, có attribution) + nhập tay lat/lng | Không gửi PII; URL geocoder cấu hình được; lỗi/rỗng/429/timeout báo i18n, không tự gửi lại |
| **D4** | **CSP:** Rework 5 không bật CSP trong nginx; ghi rõ host/directive cần thiết trong deployment guide; nếu bật phải cho phép `img-src` tile host, `connect-src` geocoder host, `style-src` phù hợp Leaflet inline style | Không phá app hiện hữu; rủi ro triển khai được tài liệu hóa; QA kiểm chế độ chặn network |
| **D5** | `warehouses` thêm cột nullable `latitude NUMERIC(9,6)`, `longitude NUMERIC(9,6)`, `address VARCHAR(512)`; API **mở rộng additive POST/PUT `/warehouses`** (không thêm endpoint location riêng) với `clear_location`; migration mới `V12.13.0__inventory_feedback_columns.sql`; Entity Registry + RLS giữ nguyên | Lưu tọa độ 1 request atomic/1 audit; dữ liệu cũ NULL; không sửa `V12.10.0`; không DDL runtime; rollback = drop cột (mất dữ liệu mới) hoặc backup |
| **D6** | Lưới 2 chiều trong khu dùng đúng `warehouse_zones/racks/bins`; thêm nullable `warehouse_racks.grid_row`, `warehouse_bins.grid_row/grid_col/grid_level` + CHECK + unique partial index; không bảng mới, không JSON zone, không thêm `sort_order` bin | Bản ghi cũ `NULL` fallback danh sách phẳng theo `code`; giữ unique/audit/API hiện có; không tạo entity vị trí song song |
| **D7** | **Bulk API** `POST /api/v1/inventory/warehouses/{id}/locations/bulk` transaction all-or-nothing, giới hạn `racks<=100`, `bins<=2000`, lỗi từng item trong `errors[]`, idempotency Redis 24h (`idempotency_key`), chuẩn hóa `createZone` JSON body (fallback query) | Không tạo dở dang/cắt im lặng; Redis mất key vẫn chặn trùng bằng unique DB; audit per entity; UI dùng `pageThrough` để dựng lưới |

---

## 2. D1 — Duyệt Leaflet 1.9.x, bundle same-origin & ngoại lệ thư viện thứ 3

### 2.1. Quyết định

- **Thư viện:** `leaflet` phiên bản `1.9.4` (khóa `^1.9.4` trong `dependencies` của `src/frontend/web/package.json`; `@types/leaflet` trong `devDependencies`). Giấy phép BSD-2-Clause; không dùng plugin Leaflet bên thứ 3 (marker cluster, geocoder plugin, draw plugin...). Không dùng ArcGIS Maps SDK/Google Maps SDK (cần API key/khóa nhà cung cấp, nặng hơn, không đáp ứng “hạn chế tối đa thư viện thứ 3”).
- **Ngoại lệ rule:** [AGENTS.md](../../../../AGENTS.md) quy định hạn chế tối đa thư viện UI thứ 3 và không cài thư viện ngoài vào shared table; Leaflet là ngoại lệ **hẹp, có thời hạn đợt Rework 5**, chỉ dùng trong plugin `inventory` cho mục 3 vì yêu cầu trực tiếp người dùng nêu Leaflet/OSM. PM cập nhật rule/AGENTS (ghi rõ ngoại lệ Leaflet cho bản đồ kho) tại `TASK-782`; không đưa Leaflet vào `@shared` để tránh lan truyền dependency (trừ khi sau này module khác có yêu cầu riêng qua ADR mới).
- **Bundle same-origin:** Leaflet được import tĩnh trong plugin inventory (`inventory-warehouse-map.component.ts`) và build cùng `/modules/inventory/main.js` (không CDN, không `<script src>` ngoài, không gọi mạng tới unpkg/jsdelivr). CSS: thêm `leaflet/dist/leaflet.css` vào nguồn style toàn project `inventory-plugin` (ví dụ `@import "leaflet/dist/leaflet.css";` cuối `plugins/inventory/web/src/styles.css` hoặc thêm vào `styles` array trong `src/frontend/web/angular.json` project `inventory-plugin`) — **bắt buộc global**, không đặt trong `styleUrls` component, vì Leaflet chèn DOM động (`leaflet-pane`, `leaflet-control`) không nhận thuộc tính encapsulation của Angular và sẽ mất style.
- **Marker/icon:** không dùng PNG mặc định (`marker-icon.png`, `marker-shadow.png`) vì đường dẫn asset tương đối dễ vỡ trong bundle/custom element; dùng `L.divIcon({ className: 'inventory-map-marker', html: '<span class="inventory-map-marker-dot"></span>', iconSize: [18, 24], iconAnchor: [9, 24] })` với CSS plugin (hình vuông sắc cạnh theo `ShapeVariant.SHARP`, màu token accent/border; **không** dùng emoji/Unicode trong HTML/CSS; không dùng `rounded-full`).
- **Shadow DOM:** module hiện mount `op-inventory-app` bằng `createCustomElement` không cấu hình shadow (light DOM) — giữ nguyên; nếu tương lai bật shadow phải kiểm lại Leaflet CSS/selector (ghi chú rủi ro). Không dùng `closed shadow root` cho phần tử AC.
- **Budget & kích thước:** cập nhật budget `initial` trong `angular.json` project `inventory-plugin` từ `900kB` warning / `1.5MB` error lên dự kiến `1400kB` warning / `2MB` error (Leaflet JS ~145KB min + CSS ~15KB; đo bundle thật sau build, ghi số vào TR). Không lazy-load động `import('leaflet')` trong R5 để tránh rủi ro chunk/deployUrl phức tạp; nếu Dev chọn lazy import phải đảm bảo chunk phục vụ same-origin dưới `/modules/inventory/` và QA xác minh, mặc định static import.
- **Khởi tạo theo nhu cầu:** chỉ `import 'leaflet'`/khởi tạo map trong component bản đồ khi drawer kho tab `info` (có hoặc vào chế độ chọn vị trí) được mở — không tạo map ở danh sách kho, không gọi tile từ màn danh sách.

### 2.2. Phương án bị loại

| Phương án | Lý do loại |
| :--- | :--- |
| ArcGIS Maps SDK for JavaScript / Google Maps JS API | Nặng, cần API key/tài khoản nhà cung cấp, phức tạp CSP/chi phí; người dùng cho phép chọn Leaflet/OSM |
| Leaflet từ CDN (unpkg/jsdelivr) | Phụ thuộc mạng ngoài, CSP phức tạp, không kiểm soát phiên bản/SRI nội bộ, vi phạm tinh thần same-origin |
| Tự viết canvas/SVG map | Không đáp ứng tile OSM/attribution/pan-zoom chuẩn, chi phí cao |
| Leaflet plugin thứ 3 (geocoder/draw/cluster) | Tăng bề mặt thư viện ngoài; nhu cầu chỉ 1 marker + click/drag + tìm kiếm thủ công → tự gọi `fetch` + `L.marker`/`map.on('click')` đủ |

---

## 3. D2 — Tile OSM, cấu hình runtime & fallback offline *(quyết định gốc 0.1 — thay thế bởi Addendum A1 §10)*

### 3.1. Cấu hình phía backend (nguồn duy nhất, không hardcode frontend)

Thêm vào `src/backend/src/main/resources/application.properties` (mặc định OSM, override bằng env/docker-compose):

```properties
# inventory map (Rework 5, ADR-S13-008)
openerp.inventory.map.tile-url-template=${INVENTORY_MAP_TILE_URL_TEMPLATE:https://tile.openstreetmap.org/{z}/{x}/{y}.png}
openerp.inventory.map.tile-attribution=${INVENTORY_MAP_TILE_ATTRIBUTION:© OpenStreetMap contributors}
openerp.inventory.map.tile-attribution-url=${INVENTORY_MAP_TILE_ATTRIBUTION_URL:https://www.openstreetmap.org/copyright}
openerp.inventory.map.max-zoom=${INVENTORY_MAP_MAX_ZOOM:19}
openerp.inventory.map.geocoder-url=${INVENTORY_MAP_GEOCODER_URL:https://nominatim.openstreetmap.org/search}
openerp.inventory.map.geocoder-enabled=${INVENTORY_MAP_GEOCODER_ENABLED:true}
```

- Endpoint `GET /api/v1/inventory/workspace/map-config` (`inventory:warehouse:read`, Single `INV_MAP_CONFIG_SUCCESS`) trả đúng các field trên (DTO `MapConfigDto`, `ResponseKey` tương ứng). Không chứa PII/secret; không cần tenant data nhưng vẫn đi qua auth + module active + tenant context chuẩn. Không lưu DB.
- Frontend **không** có hằng URL tile/geocoder mặc định trong code; khi mở bản đồ gọi `map-config` (cache trong bộ nhớ phiên UI hoặc lưu signal; lỗi → dialog/banner i18n + vẫn cho nhập tay tọa độ). Khi đổi provider (ArcGIS/tự host) chỉ đổi env và restart backend (hoặc cấu hình runtime tương đương); không build lại frontend.
- Attribution: Leaflet `attributionControl` lấy `tile_attribution` + link `tile_attribution_url` (mở tab mới `rel="noopener noreferrer"`). Đây là chuỗi pháp lý đúng tên nhà cung cấp, không phải nhãn UI thường — vẫn hiển thị từ config, không viết cứng trong template/TS; thêm link/aria-label i18n nếu cần mô tả. Luôn hiển thị khi bản đồ tải được; không ẩn attribution. *(Bổ sung Addendum A1 §10.3: **bỏ hoàn toàn link `<a target="_blank">` mở site ngoài**, chỉ hiển thị text attribution từ config.)*
- Không lưu cache tile/offline, không prefetch toàn bộ tile, không scrape/reverse geocode hàng loạt (tuân thủ OSM Tile Usage Policy / Nominatim Usage Policy). Chỉ tile vùng nhìn thấy do Leaflet tải.

### 3.2. Fallback offline/không tile (bắt buộc)

- Tile layer phát sự kiện Leaflet `tileerror`: đếm lỗi trong cửa sổ ngắn (ví dụ ≥2 lỗi trong 5s đầu, hoặc tất cả tile yêu cầu lỗi) → chuyển trạng thái `offline` (không spam `console.error` từ app; không ghi token/PII):
  - Hiển thị banner i18n `inventory.warehouse.map.offline_hint` trong khung bản đồ (`inventory-warehouse-map-offline`), dừng tải tile (không tự retry vòng lặp; nút `inventory-warehouse-map-btn-retry` cho phép thử lại thủ công một lần khi người dùng bấm).
  - **Không** khóa ô nhập `latitude`/`longitude`/`address`, nút lưu/validate vẫn hoạt động bình thường; thông báo rỗng/bản đồ có địa chỉ vẫn hiển thị.
  - `errorTileUrl` trỏ asset same-origin `/modules/inventory/map-tile-offline.svg` (file tĩnh nhỏ trong `plugins/inventory/web/src/assets/` hoặc asset config của project `inventory-plugin`) để tile lỗi không hiện icon ảnh vỡ/không gây lỗi mạng lặp; CSS ẩn opacity/viền phù hợp.
- Nếu `/workspace/map-config` lỗi (mạng/500/403): hiển thị trạng thái lỗi `inventory-warehouse-map-error` + nút thử lại `inventory-warehouse-map-btn-retry`; không thử tải script ngoài; ô nhập tay vẫn dùng được.
- Geocoder lỗi/timeout/429/rỗng: thông báo i18n tại `inventory-warehouse-map-geocoder-status`, không tự gửi lại; người dùng nhập tay hoặc bấm tìm lại sau ≥1s.
- Không báo lỗi giả; QA bắt buộc kiểm bằng cách chặn domain tile/geocoder (network block) và xác nhận lưu tọa độ thành công + 0 `console.error` do app.

---

## 4. D3 — Tìm vị trí thủ công bằng Nominatim *(quyết định gốc 0.1 — thay thế/bổ sung bởi Addendum A1 §10)*

- Thao tác: người dùng nhập chuỗi địa điểm (`inventory-warehouse-map-input-search`) và **bấm nút** `inventory-warehouse-map-btn-search` (Enter tương đương). Không gọi khi gõ phím/autocomplete/dropdown gợi ý trực tuyến — tuân thủ Nominatim policy.
- Request: `GET <geocoder_url>?format=jsonv2&limit=5&q=<encoded>` (có thể thêm `accept-language` theo ngôn ngữ UI `vi`/`en`, `addressdetails=1` nếu cần hiển thị tên ngắn). Không gửi tên người dùng/email/PII; trình duyệt tự gửi `Referer` same-origin (không set header cấm như `User-Agent` qua fetch; tài liệu ghi rõ giới hạn browser-based attribution/Referer).
- Rate limit client: tối thiểu 1 giây giữa 2 request tìm kiếm; chống gửi lặp khi đang in-flight (disable nút + trạng thái loading); timeout 8s bằng `AbortController`; cache kết quả theo query trong bộ nhớ phiên (không gọi lại cùng chuỗi ngay).
- Kết quả: danh sách tối đa 5 dòng `inventory-warehouse-map-result-<index>` hiển thị `display_name` (fallback `lat, lon`), chọn → đặt marker, cập nhật ô tọa độ + địa chỉ (nếu người dùng chọn), pan/zoom tới điểm.
- Nhập tay: ô `latitude`/`longitude` (`step="0.000001"`, `inputmode="decimal"`), `address` (textarea/input max 512). Sửa tay tọa độ hop lệ → di chuyển marker; chọn trên bản đồ/kéo marker → cập nhật ô (làm tròn 6 chữ số thập phân). Nút `inventory-warehouse-map-btn-clear` xóa marker + ô tọa độ/địa chỉ (frontend gửi `clear_location=true` khi lưu sửa).
- Quyền: chỉ người có `inventory:warehouse:manage` và đang ở chế độ tạo/sửa mới tương tác chọn/kéo/tìm/xóa; người chỉ có `warehouse:read` thấy bản đồ read-only (nếu có tọa độ) hoặc trạng thái rỗng; không gọi API ghi.
- Không dùng reverse geocoding tự động khi click/kéo (tránh gọi Nominatim mỗi thao tác); `address` chỉ điền khi chọn kết quả tìm kiếm hoặc người dùng nhập tay (ghi rõ trong UI).

---

## 5. D4 — CSP & triển khai

- **Quyết định Rework 5:** **không thêm header CSP** vào `deployments/docker/web/nginx.conf` / `nginx-tls.conf` (hiện chưa có CSP; thêm CSP sẽ ảnh hưởng toàn bộ app/module UI/script hiện hữu ngoài phạm vi kiểm chứng QA của đợt này). PM cập nhật `docs/07_deployment_guides/inventory_deployment_guide.md` (và deployment guide liên quan) ở `TASK-782` với hướng dẫn bật CSP tối thiểu:
  - `img-src 'self' <tile-origin>` (mặc định `https://tile.openstreetmap.org`; nếu dùng `errorTileUrl` same-origin + tile host; nếu dùng data URI cần `data:` — thiết kế tránh data URI);
  - `connect-src 'self' <geocoder-origin>` (mặc định `https://nominatim.openstreetmap.org`; nếu chỉ nhập tay/luồng không geocoder vẫn cần `connect-src 'self'` cho API nội bộ);
  - `style-src 'self' 'unsafe-inline'` (Leaflet đặt inline style transform/position cho pane/marker; có thể thay bằng hash/nonce khó hơn trong SPA — tài liệu hóa đánh đổi);
  - `script-src 'self'` (Leaflet nằm trong bundle same-origin); `font-src 'self'` (nếu CSS Leaflet không dùng font ngoài; `leaflet.css` không tải font ngoài);
  - Lưu ý nếu sau này proxy tile/geocoder same-origin (`/map-tiles/`, `/geocoder/`) thì CSP và Referer/lộ IP được cải thiện; ngoài scope Rework 5.
  - *(Bổ sung Addendum A1 §10.5: host mặc định mới là `https://server.arcgisonline.com` cho `img-src` và `https://photon.komoot.io` cho `connect-src`.)*
- Không tải script/CSS/font từ CDN ở bất kỳ đâu; `plugin-main.ts` giữ import same-origin. Docker build cần `npm install` có `leaflet` (root `package.json`/web workspace khóa phiên bản; Docker build hiện dùng npm ci/package lock — Dev cập nhật lockfile tương ứng khi cài, không commit/push ngoài chỉ thị).
- Không cần thêm biến môi trường vào docker-compose mặc định (mặc định OSM nằm trong `application.properties`); môi trường on-prem không ra Internet vẫn chạy được với fallback nhập tay hoặc cấu hình tile tự host (chỉ cấu hình URL, không tự host trong R5).
- Ghi rõ giới hạn: tile/geocoder công khai OSM/Nominatim **không có SLA**, phụ thuộc chính sách sử dụng, có thể bị chặn/mất mạng (đã quan sát từ shell PM); khách hàng cần ngoài chính sách phải chọn provider khác/tự host (cấu hình URL, ngoài scope triển khai mặc định).

---

## 6. D5 — Schema vị trí kho, migration & hợp đồng API

### 6.1. Quyết định schema/migration

- Migration mới duy nhất: **`src/backend/src/main/resources/db/migration/V12.13.0__inventory_feedback_columns.sql`** (Flyway một nguồn; thứ tự sau `V12.12.0__tenant_modules_backfill.sql`; **không sửa** `V12.10.0`; không DDL runtime).
- Bảng `warehouses` thêm cột **nullable additive**:
  - `latitude NUMERIC(9,6) NULL` — độ chính xác ~0.11m, đủ 3 chữ số phần nguyên + 6 thập phân (đến 180.000000).
  - `longitude NUMERIC(9,6) NULL`.
  - `address VARCHAR(512) NULL`.
- Ràng buộc: `chk_wh_latitude_range` (`-90..90`), `chk_wh_longitude_range` (`-180..180`), `chk_wh_coord_pair` (`(latitude IS NULL) = (longitude IS NULL)`), `chk_wh_address_length` (`char_length <= 512`; cột đã giới hạn nhưng giữ CHECK tường minh). Không index (không truy vấn theo tọa độ trong R5).
- Entity `Warehouse` thêm `BigDecimal latitude`, `BigDecimal longitude`, `String address` (cột `latitude/longitude/address`), cập nhật `@RegisterEntity(fields=...)` thêm `"latitude","longitude","address"`. Không tạo entity/bảng mới.
- RLS/tenant/grants: bảng `warehouses` đã ENABLE+FORCE RLS + policy `pol_warehouses_tenant` (`tenant_id = op_current_tenant()`) và grant table-level cho `openerp_app` (`V12.11.0`); cột mới tự động thuộc policy/grant bảng, không cần sửa `V12.11.0`, không mở quyền mới. GUC tenant vẫn đặt transaction-local qua `InventoryTx`/`pu-inventory`.
- Audit: `warehouseAuditMap` + map after của create/update bổ sung `latitude`, `longitude`, `address` (before/after); không ghi PII/secret.
- Dữ liệu cũ: toàn bộ `NULL` (kho chưa có vị trí vẫn đọc/ghi/hoạt động bình thường); không backfill.

### 6.2. Quyết định API (không thêm endpoint `/location`)

- **POST `/api/v1/inventory/warehouses`** (`inventory:warehouse:manage`): thêm optional `latitude`, `longitude`, `address` vào `CreateWarehouseRequest` (additive; client cũ không gửi vẫn hợp lệ). Validate: chỉ khi có tọa độ mới nhận address? Quyết định: `address` chỉ hợp lệ khi có đủ cặp tọa độ (tránh địa chỉ mồ côi); nếu chỉ gửi address mà không có tọa độ → 400 field `address` `INV_COORDINATES_PAIR_REQUIRED`; đủ cặp → validate miền; address <=512.
- **PUT `/api/v1/inventory/warehouses/{id}`** (`inventory:warehouse:manage`): thêm optional `latitude`, `longitude`, `address`, `clear_location` vào `UpdateWarehouseRequest` (additive, giữ semantics partial hiện tại cho các field cũ):
  - `clear_location = true` → đặt `latitude=null`, `longitude=null`, `address=null` (nếu đồng thời gửi tọa độ → 400 field `clear_location` `INV_VALIDATION_REQUIRED` hoặc ưu tiên từ chối xung đột; chốt: 400 `INV_VALIDATION_REQUIRED` field `clear_location` params `{conflict:"coordinates"}`).
  - Không có `clear_location` và cả hai `latitude`/`longitude` null/vắng → giữ nguyên vị trí hiện có; `address` non-null khi không có cặp tọa độ mới cũng bị từ chối (không thể đặt địa chỉ không có tọa độ) trừ khi vị trí hiện tại đã có cặp (khi đó cho đổi address kèm cặp hiện có? chốt đơn giản: đổi address độc lập cho phép nếu kho hiện có tọa độ; nếu kho chưa có tọa độ → phải gửi cặp tọa độ mới).
  - Chỉ gửi đúng 1 trong 2 tọa độ → 400 field `latitude`/`longitude` `INV_COORDINATES_PAIR_REQUIRED` params `{missing:"latitude"|"longitude"}`.
  - Ngoài miền → 400 field tương ứng `INV_COORDINATES_OUT_OF_RANGE` params `{min,max,value}`.
  - Address >512 → 400 field `address` `INV_ADDRESS_TOO_LONG` params `{max:512}`.
  - Hợp lệ → cập nhật trong cùng transaction, audit `WAREHOUSE/UPDATE` before/after gồm 3 field (null khi xóa); trả `WarehouseDto` cập nhật.
- **GET `/warehouses` / GET `/warehouses/{id}`:** `WarehouseDto` thêm `latitude` (BigDecimal nullable), `longitude`, `address` (`@JsonInclude(NON_NULL)` nên vắng khi null); không thay đổi field cũ.
- **Lý do không dùng `PATCH /warehouses/{id}/location`:** (1) form tạo/sửa kho có 1 nút Lưu — gọi 2 endpoint rời (PUT thông tin + PATCH vị trí) dễ lưu nửa vời khi 1 request lỗi; (2) partial PUT cũ không có cách biểu diễn “xóa về null” nếu không thêm cờ — `clear_location` giải quyết rõ ràng; (3) giảm bề mặt endpoint/permission/audit/test; (4) additive hoàn toàn với client cũ. Endpoint `PATCH /warehouses/{id}/status` giữ nguyên.
- DTO/ResponseKey/ErrorCode chi tiết tại [DES-API-S13-004](../06_designs/api/04_DES-API-S13-004_inventory_feedback_api.md); DDL/CHECK/rollback chi tiết tại [DES-DB-S13-004](../06_designs/db/04_DES-DB-S13-004_inventory_feedback_db.md).

---

## 7. D6 — Lưới khu/kệ/ô trên nền `warehouse_zones/racks/bins`

### 7.1. Mô hình & semantics

```
warehouses
 └─ warehouse_zones (khu: code, name, sort_order)
     └─ warehouse_racks (kệ/dãy: code, name, sort_order, grid_row NULL)
         └─ warehouse_bins (ô/tầng: code, name, is_default, is_frozen, is_active,
                            grid_row NULL, grid_col NULL, grid_level NULL)
```

- Lưới v1 là **2 chiều trong từng khu**: hàng = kệ/dãy (`grid_row` 1..R; `warehouse_racks.grid_row` lưu thứ tự hàng của kệ), cột = ô/tầng trong kệ (`warehouse_bins.grid_col` 1..C); `warehouse_bins.grid_row` lặp lại hàng của kệ để dựng lưới trực tiếp từ bins (kể cả khi kệ thiếu/legacy); `grid_level` dành cho tầng 3 chiều tương lai, R5 luôn `NULL`, không hiển thị nhập liệu.
- Không tạo bảng/entity/khái niệm vị trí song song; không lưu JSON bố cục trong zone (khó ràng buộc/unique/index, dễ lệch với bins); không thêm `sort_order` cho bin (fallback danh sách phẳng sắp theo `code`, giữ hiện trạng).
- Cột nullable additive cùng migration `V12.13.0__inventory_feedback_columns.sql`:
  - `warehouse_racks.grid_row INT NULL` + CHECK `grid_row IS NULL OR grid_row >= 1`; unique partial `uq_rack_grid_row (tenant_id, zone_id, grid_row) WHERE grid_row IS NOT NULL`.
  - `warehouse_bins.grid_row INT NULL`, `grid_col INT NULL`, `grid_level INT NULL`; CHECK từng cột `NULL OR >= 1`; `(grid_row IS NULL) = (grid_col IS NULL)`; `grid_level IS NULL OR (grid_row IS NOT NULL AND grid_col IS NOT NULL)`; unique partial `uq_bin_grid_slot (tenant_id, zone_id, grid_row, grid_col, COALESCE(grid_level,0)) WHERE grid_row IS NOT NULL AND grid_col IS NOT NULL AND zone_id IS NOT NULL`; index `idx_bin_grid_zone (tenant_id, warehouse_id, zone_id, grid_row, grid_col) WHERE grid_row IS NOT NULL`.
- Entity `WarehouseRack` thêm `Integer gridRow`; `WarehouseBin` thêm `Integer gridRow`, `Integer gridCol`, `Integer gridLevel`; cập nhật `@RegisterEntity(fields=...)` tương ứng; `module_key="inventory"`; không entity mới.
- Ràng buộc nghiệp vụ: bin có tọa độ lưới phải thuộc kệ/khu thuộc đúng kho (`rack_id`/`zone_id` không null và khớp `warehouse_id`; service kiểm tra như `createBin` hiện có + bulk kiểm tra), `grid_row` của bin khớp `rack.grid_row` khi kệ có `grid_row` (nếu lệch → 400 field `bins[i].grid_row`); mã bin/rack/zone vẫn unique theo ràng buộc DB hiện có.
- Bản ghi cũ: mọi cột lưới `NULL`; `GET /warehouses/{id}/bins` vẫn trả đủ (BinDto thêm field nullable), UI không đưa vào lưới mà hiển thị ở danh sách phẳng; không sửa/xóa dữ liệu cũ khi tạo lưới mới (nếu trùng mã → báo lỗi/chặn, không ghi đè).
- Không xóa cứng bin có tồn/đang dùng: R5 không thêm API xóa; khóa/mở/đặt mặc định dùng `PATCH /bins/{id}/freeze` (bắt buộc lý do) và `PATCH /bins/{id}/default` hiện có.

### 7.2. Sinh lưới & API bulk

- Endpoint: `POST /api/v1/inventory/warehouses/{warehouseId}/locations/bulk` (`inventory:warehouse:manage`, HTTP 201, Single `INV_LOCATION_BULK_CREATED`).
- Request (DTO `BulkLocationRequest`, snake_case):
  - `idempotency_key` (String, bắt buộc, trimmed 1..120; client sinh UUID mỗi lần submit, **không** dùng làm entity ID).
  - `zone_id` (UUID nullable — khu hiện có) **hoặc** `zone` (`{code, name, sort_order}` — tạo khu mới); bắt buộc đúng một trong hai; cả hai null → 400 field `zone` `INV_VALIDATION_REQUIRED`; cả hai cùng có → 400 field `zone` `INV_VALIDATION_REQUIRED` params `{conflict:"zone"}`.
  - `racks[]` (1..100 phần tử; mỗi phần tử `{code, name?, sort_order?, grid_row?}`; `grid_row` nếu có 1..1000; `name` tùy chọn; `code` trim 1..64).
  - `bins[]` (1..2000 phần tử; mỗi phần tử `{rack_code? | rack_id?, code, name?, grid_row, grid_col, grid_level?}`; bắt buộc có `rack_id` (kệ hiện có) hoặc `rack_code` (kệ trong `racks[]` của cùng request); bin không thuộc kệ nào → 400 field `bins[i].rack_code`; `code` trim 1..64; `grid_row` 1..1000, `grid_col` 1..1000, `grid_level` null/1..1000; nếu request có `racks[]` và bin tham chiếu `rack_code` thì `grid_row` bin phải bằng `racks[j].grid_row` nếu rack có `grid_row`).
- Transaction **all-or-nothing** trong `tx.run(tenantId, ...)`: (1) load warehouse + zone/racks hiện có theo tenant/warehouse; (2) validate toàn bộ (rỗng, độ dài, giới hạn, trùng mã trong request, trùng DB, trùng vị trí lưới trong request và DB, zone-rack-bin khớp kho/khu, `grid_*` hợp lệ); (3) nếu có lỗi → ném `ApiException` 400/409 kèm `errors[]` (tối đa 50 phần tử, mỗi phần tử `field` là đường dẫn item như `bins[12].code`, `code` là mã lỗi chuẩn, `params` gồm `code`/`grid_row`/`grid_col`...) — **không persist bất kỳ bản ghi nào**; (4) nếu hợp lệ → persist zone (nếu tạo), racks, bins (UUID server sinh); ghi audit per entity (`WAREHOUSE_ZONE/CREATE`, `WAREHOUSE_RACK/CREATE`, `WAREHOUSE_BIN/CREATE`) như API lẻ; (5) trả response.
- Giới hạn: `racks <= 100`, `bins <= 2000`; vượt → 400 field `racks`/`bins` `INV_LOCATION_BULK_LIMIT_EXCEEDED` params `{max_racks:100, max_bins:2000}`; request rỗng `racks` và `bins` → 400 field `racks` `INV_VALIDATION_REQUIRED`. Không cắt im lặng.
- Response (Single): `{ zone: ZoneDto, racks: RackDto[], racks_created: int, bins_created: int }` (không trả 2000 BinDto để tránh payload phình; UI tải lại lưới bằng `GET /bins` `pageThrough`; response kèm `zone.id` + `racks` để UI chọn khu vừa tạo).
- **Idempotency:** Redis key `inv:bulk-loc:<tenantId>:<warehouseId>:<idempotency_key>` (TTL mặc định 24h, cấu hình `inventory.bulk-location.idempotency-ttl-seconds=${INVENTORY_BULK_LOCATION_IDEMPOTENCY_TTL_SECONDS:86400}`) lưu JSON `{requestHash, response}`; `SET NX`/Lua trước khi chạy:
  - Key tồn tại + `requestHash` trùng → trả lại response thành công đã lưu (200, `INV_LOCATION_BULK_CREATED`, không ghi thêm); key tồn tại + hash khác → 409 `INV_IDEMPOTENCY_CONFLICT` params `{idempotency_key}`.
  - Key chưa có → thực thi transaction; thành công ghi kết quả vào Redis (best-effort: nếu Redis lỗi sau commit, vẫn trả 201 và ghi log; retry sau đó unique DB chặn trùng → 409 `INV_BIN_CODE_EXISTS`/`INV_RACK_CODE_EXISTS`, không tạo trùng); thất bại validation → xóa key (hoặc không ghi) để người dùng sửa và gửi lại cùng key hợp lệ (chốt: không cache lỗi; key chỉ giữ khi thành công; nếu Redis lỗi hoàn toàn, unique DB là lớp chặn cuối).
- Chuẩn hóa `createZone`: `POST /warehouses/{id}/zones` đọc JSON body `CreateZoneRequest` nếu có (`code`, `name`, `sort_order`); nếu body null/thiếu field thì fallback query params `code/name/sort_order` như cũ (backward compatible); web client chuyển sang gửi JSON body. `CreateRackRequest` thêm `grid_row` optional; `CreateBinRequest` thêm `grid_row/grid_col/grid_level` optional; DTO `ZoneDto` thêm `warehouse_id`? (không bắt buộc — giữ nguyên + `RackDto` thêm `sort_order`, `grid_row`; `BinDto` thêm `zone_name`, `rack_name`, `is_active`, `grid_row`, `grid_col`, `grid_level`).
- Audit: per entity như hiện tại; không cần bảng audit mới; nếu bulk 2000 bins, các bản ghi audit nằm trong cùng transaction (test hiệu năng; giới hạn 2000 đã chặn trần). Nếu hiệu năng vượt kỳ vọng, Dev có thể batch persist qua EntityManager nhưng giữ nội dung audit từng bin.

### 7.3. Phương án bị loại (grid)

| Phương án | Lý do loại |
| :--- | :--- |
| Bảng mới `warehouse_grid_layout`/`warehouse_cells` | Tạo khái niệm vị trí song song, phá unique/audit/API zone-rack-bin hiện có; tốn migration/RLS/registry |
| Lưu JSON bố cục trong `warehouse_zones` | Không ràng buộc unique/CHECK theo ô, dễ lệch với bins thực, khó truy vấn/lọc; Entity Registry không phản ánh cột |
| Không lưu lưới, chỉ sinh mã theo pattern để suy ngược | Không tái dựng đáng tin cậy khi người dùng sửa mã/đặt tay; F5 không giữ bố cục nếu khác pattern |
| Dùng chuỗi API lẻ (`POST zones/racks/bins`) | Lỗi giữa chừng để lại dữ liệu rác, không rollback, chậm; không idempotent |
| Lưu idempotency bằng bảng mới | Thêm bảng/entity/RLS/registry không cần thiết; Redis sẵn có + unique DB chặn cuối |

---

## 8. Hậu quả, phụ thuộc & xác minh

### 8.1. Phụ thuộc & consumer

- **Build/web:** `src/frontend/web/package.json` (+lockfile khi Dev cài), `src/frontend/web/angular.json` project `inventory-plugin` (styles Leaflet, budget, asset `map-tile-offline.svg`), `plugins/inventory/web/src/styles.css` (CSS bản đồ/marker/lưới/grid cell), `plugins/inventory/web/src/plugin-main.ts` (không cần đổi trừ khi thêm provider).
- **Backend:** migration `V12.13.0__inventory_feedback_columns.sql`; `Warehouse/WarehouseRack/WarehouseBin`; `MasterDataService`/`InventoryMasterDataResource`; service bulk mới (ví dụ `LocationGridService`); `InventoryWorkspaceResource` (map-config); `InventoryRequestDtos`/`InventoryResponseDtos`/`InventoryResponseKey`/`InventoryErrorCode`; `InventoryDtoEnricher` (tên + grid fields); Redis idempotency helper; `application.properties`.
- **UI:** drawer kho (`info` tab thêm mục bản đồ; `locations` tab thêm lưới/wizard); component mới `inventory-warehouse-map.component.*`, `inventory-location-grid.component.*`, `inventory-location-grid-wizard.component.*`; `inventory-api.service.ts` model/endpoint; `inventory-screen-configs.ts` nếu thêm cột hiển thị tọa độ? (không bắt buộc cột danh sách kho; giữ drawer).
- **QA:** kiểm cả có tile (nếu mạng cho phép) và bị chặn tile/geocoder; kiểm fallback nhập tay/lưu; kiểm 403/RLS 2 tenant; kiểm bulk thành công/trùng/limit/idempotency; kiểm F5/Back/Forward lưới; kiểm mobile `390×844` `overflow=0`, touch `>=40px`, 0 `console.error`.

### 8.2. Test dự kiến (PostgreSQL/Redis thật, không H2)

- `InventoryWarehouseLocationTest` (JUnit 5 + RestAssured): POST/PUT có/không tọa độ, clear_location, validation cặp/ngoài miền/address dài, audit before/after, 403 thiếu `warehouse:manage`, RLS cô lập tenant (tenant A không thấy/sửa kho tenant B), `GET /workspace/map-config` trả config/env override.
- `InventoryLocationBulkTest`: tạo khu mới + kệ + ô, tạo vào khu hiện có, trùng mã/trùng vị trí/khoảng lưới/lệch kho, vượt limit, rỗng, idempotency replay cùng key cùng payload → không nhân đôi; cùng key khác payload → 409; unique DB vẫn chặn khi xóa Redis key; 403; RLS cô lập tenant; audit per entity; `GET /bins` `pageThrough` trả đủ.
- Frontend: không `.spec.ts`; QA Dual-Mode browser; static grep không CDN Leaflet/không URL tile hardcode trong TS/HTML.

### 8.3. Điểm cần khách hàng/PM xác nhận sau

1. Provider tile/geocoder thật (giữ OSM/Nominatim công khai hay cấu hình ArcGIS/tự host) — mặc định OSM/Nominatim theo Owner-directed; đổi bằng env, không sửa code. *(Đã chốt tại Addendum A1 §10, 2026-12-21: mặc định Esri ArcGIS World Street Map + Photon, vẫn đổi bằng env.)*
2. Mẫu mã lưới mặc định (`R{index:2}`, `{zone}-{rack}-{index:2}`) và giới hạn `100 kệ / 2000 ô` mỗi lần — có thể chỉnh template trên UI; giới hạn cần xác nhận nếu kho thực tế lớn hơn.
3. Có cần bật CSP production ngay đợt này không — mặc định chỉ ghi hướng dẫn; nếu bật, PM/DevOps kiểm lại mọi script/asset.
4. Có cần lưu `address` không — thiết kế đã chọn có (nullable 512) để hiển thị kết quả tìm kiếm; có thể bỏ trống.

---

## 9. Tuân thủ & lịch sử

- **Bất biến giữ nguyên:** Modular Monolith SME (một backend artifact, một web dist same-origin, một schema `public` + RLS fail-closed, một Redis); không REST/gRPC/Kafka nội bộ; không plugin runtime; Entity Registry `module_key="inventory"`; Flyway một nguồn; 4 khuôn mẫu API/DTO record/`ResponseKey`/`UPPER_SNAKE_CASE`; 100% i18n/Zero-Emoji/stable ID; không `.spec.ts`; không H2/mock DB.
- **Ngoại lệ duy nhất:** thư viện UI thứ 3 `leaflet` 1.9.x cho module `inventory` (D1), có nguồn duyệt Owner-directed `Q-R5-05`; PM cập nhật rule/AGENTS at `TASK-782`.

### 9.1. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-architect` | Quyết định Leaflet 1.9.x same-origin, OSM tile + Nominatim thủ công + cấu hình runtime + fallback offline/CSP, migration `V12.13.0`, cột vị trí kho & lưới nullable, bulk API all-or-nothing + idempotency Redis, chuẩn hóa createZone, Entity Registry/RLS | Draft — Proposed (In Review, `Self-reviewed`; PM gate DES `TASK-774` phần 2 Pending; khách hàng/reviewer độc lập Pending) |
| 0.2 | 2026-12-21 | `sdlc-architect` | **Addendum A1** — Addendum provider bản đồ/geocoder theo Owner-directed 2026-12-21 ([BUG-784](../07_items/BUG-784_map_provider_osm_unreachable_and_external_link.md)): mặc định tile **Esri ArcGIS World Street Map** `{z}/{y}/{x}` (max zoom 19, attribution chính thức Esri) + geocoder **Photon** GeoJSON (parse cả mảng Nominatim cũ), bỏ link `<a target="_blank">` mở OpenStreetMap ở attribution, thêm hint chọn vị trí/read-only i18n; giữ config env `INVENTORY_MAP_*`, API `/workspace/map-config`, DB/migration, RLS và Leaflet same-origin; ghi nhận Dev đã triển khai working tree (chưa commit), QA retest `TASK-787` Pending | Draft — Proposed (In Review, `Self-reviewed`; addendum Owner-directed; PM gate DES `TASK-774` phần 2 và QA retest Pending) |

---

## 10. Addendum A1 — 2026-12-21: Provider bản đồ/geocoder mặc định (Esri ArcGIS World Street Map + Photon) & bỏ link mở OpenStreetMap ngoài

### 10.1. Bối cảnh & nguồn quyết định

- **Nguồn:** chỉ đạo trực tiếp Chủ dự án ngày 2026-12-21 trên phiên chính (*"thêm lỗi chọn vị trí trên bản đồ thì dùng leaflet để chọn thẳng trên ứng dụng, lại còn phải mở openstreetmap làm gì?"*, ghi tại [BUG-784](../07_items/BUG-784_map_provider_osm_unreachable_and_external_link.md) 0.1); [HANDOFF-S13-FOLLOWUP2B-DEV](../07_items/00_HANDOFF-S13-FOLLOWUP2B-DEV.md) 0.1. Đây là addendum kỹ thuật theo Owner-directed; **không** thay chữ ký nghiệm thu khách hàng, không phải `Approved` cho tới PM gate DES, không đổi scope/AC/ma trận quyền [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md).
- **Sự cố:** môi trường QA/mạng hiện tại **không truy cập được** `tile.openstreetmap.org` và `nominatim.openstreetmap.org` (không resolve DNS — `ERR_NAME_NOT_RESOLVED`/`ENOTFOUND`, `curl` exit 6/000; ghi tại [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) 8.2 §19.9) → bản đồ Leaflet trắng/xám, geocoder Nominatim chết, người dùng không thấy bản đồ để chọn vị trí.
- **Link ngoài trái yêu cầu:** UI còn render `<a target="_blank" href="...openstreetmap...">` ở attribution (mở `openstreetmap.org` ngoài ứng dụng) → trái yêu cầu "dùng Leaflet chọn trực tiếp trên ứng dụng".
- **Host thay thế đã kiểm chứng (2026-12-21):** Esri ArcGIS tile `https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}` → HTTP 200 `image/jpeg`; Photon `https://photon.komoot.io/api/?q=...&limit=5` → HTTP 200, CORS `*`, GeoJSON `FeatureCollection` `features[].geometry.coordinates = [lon, lat]`.
- **Phạm vi thay đổi:** chỉ default provider tile/geocoder + hành vi attribution/hint frontend + ghi nhận config; giữ nguyên Leaflet same-origin, API contract, DB/migration, RLS/tenant, quyền.

### 10.2. Quyết định thay thế/bổ sung D2, D3

| Mã | Quyết định gốc 0.1 (lịch sử) | Quyết định hiệu hành từ 2026-12-21 (Addendum A1) |
| :---: | :--- | :--- |
| **D2** | Tile OSM raster `https://tile.openstreetmap.org/{z}/{x}/{y}.png` | **Esri ArcGIS World Street Map** `https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}`; `max-zoom=19`; attribution text chính thức Esri; attribution URL `https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer`; giữ config runtime qua `/workspace/map-config`, env override, fallback offline + retry + nhập tay |
| **D3** | Nominatim thủ công `https://nominatim.openstreetmap.org/search` | **Photon** `https://photon.komoot.io/api/` (GeoJSON `features[].geometry.coordinates = [lon, lat]`); frontend `runSearch()`/`parseSearchResults()` parse **cả** Photon GeoJSON lẫn mảng Nominatim cũ để giữ khả năng override; giữ thủ công khi bấm nút, không autocomplete, rate limit >= 1s, timeout 8s, tối đa 5 kết quả, không gửi PII |

- **D2' (tile layer):**
  - Template `{z}/{y}/{x}` đúng thứ tự cache ArcGIS REST (Leaflet hỗ trợ `{y}`); `maxZoom` lấy từ `map-config` = 19.
  - Attribution mặc định (chuỗi chính thức của service): `Tiles © Esri — Esri, HERE, Garmin, USGS, Intermap, INCREMENT P, NRCan, Esri Japan, METI, Esri China (Hong Kong), Esri Korea, Esri (Thailand), NGCC, OpenStreetMap contributors, and the GIS User Community`; UI hiển thị text từ config, **không** có link mở ngoài.
  - Không dùng API key/secret; không đổi cơ chế `tileerror` → trạng thái offline (`#inventory-warehouse-map-offline`), nút retry thủ công (`#inventory-warehouse-map-btn-retry`), `errorTileUrl` same-origin.
- **D3' (geocoder):**
  - Photon không nhận `format=jsonv2`; frontend chỉ gửi `format=jsonv2` cho geocoder kiểu cũ (không phải Photon); request: `GET <geocoder_url>?limit=5&q=<encoded>`.
  - Parse Photon: `features[]` lấy `geometry.coordinates [lon, lat]` → `{lat, lon}`; dựng `display_name` từ `properties.name`, `street`/`housenumber`, `postcode`/`city`/`district`, `state`, `country` (fallback `lat, lon`). Parse kiểu cũ: mảng `[{lat, lon, display_name}]` (giữ để operator override sang Nominatim/geocoder khác không cần sửa code).
  - Cache kết quả theo query trong bộ nhớ phiên (tối đa 50 mục); sửa lỗi ẩn `HttpBackend` lấy `SentEvent` đầu tiên thay vì response → lọc `HttpEventType.Response` trước `timeout(8000)` để tìm kiếm thực sự trả kết quả.
- **Giữ nguyên D1:** Leaflet 1.9.x bundle same-origin trong `/modules/inventory/main.js`, không CDN, **không thêm thư viện mới** (không đổi ngoại lệ thư viện thứ 3).

### 10.3. UI, attribution, hint & phân quyền

- **Attribution:** bỏ hoàn toàn `<a target="_blank" ...>`/link mở `openstreetmap.org` khỏi UI; `#inventory-warehouse-map-attribution` chỉ hiển thị text `tile_attribution` từ config (`cfg.tile_attribution`), giữ `aria-label` i18n (`inventory.warehouse.map.attribution_label`). Không mở tab ngoài để chọn vị trí — người dùng chọn trực tiếp trên bản đồ Leaflet trong ứng dụng (click map/kéo ghim/tìm kiếm/nhập tay).
- **Hint chọn vị trí:** `#inventory-warehouse-map-pick-hint` (i18n `inventory.warehouse.map.pick_hint`, vi: "Bấm trên bản đồ hoặc kéo ghim để chọn vị trí.") hiển thị khi `editable=true`.
- **Hint read-only (V1):** `#inventory-warehouse-map-readonly-hint` (i18n `inventory.warehouse.map.read_only_hint`, vi: "Chỉ xem — cần quyền warehouse:manage để chọn vị trí.") hiển thị khi `editable=false`; ẩn ô tìm kiếm/nút chọn/xóa.
- **Ma trận quyền [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) giữ nguyên:** V1 (`inventory:warehouse:read`) chỉ xem bản đồ/vị trí; V2 có `inventory:warehouse:manage` mới được chọn vị trí (click/kéo/tìm/nhập/xóa); không thêm/bớt permission hay endpoint.
- **i18n:** key mới `inventory.warehouse.map.read_only_hint` đồng bộ `plugins/inventory/web/src/i18n/{vi,en}.json` và `src/frontend/web/public/i18n-inventory/{vi,en}.json`; 100% i18n, Zero-Emoji, không thêm selector `#id` CSS mới.
- **Stable element ID** (giữ/khẳng định cho QA): `inventory-warehouse-map-section`, `inventory-warehouse-map-canvas`, `inventory-warehouse-map-attribution`, `inventory-warehouse-map-pick-hint`, `inventory-warehouse-map-readonly-hint`, `inventory-warehouse-map-offline`, `inventory-warehouse-map-error`, `inventory-warehouse-map-loading`, `inventory-warehouse-map-empty`, `inventory-warehouse-map-status`, `inventory-warehouse-map-btn-retry`, `inventory-warehouse-map-input-search`, `inventory-warehouse-map-btn-search`, `inventory-warehouse-map-btn-clear`, `inventory-warehouse-map-geocoder-status`, `inventory-warehouse-map-results`, `inventory-warehouse-map-result-<index>` (0-based).

### 10.4. Config-driven (giữ nguyên key/env, đổi default)

| Key `openerp.inventory.map.*` | Env override | Default mới 0.2 |
| :--- | :--- | :--- |
| `tile-url-default` | — (nội bộ, được `tile-url-template` tham chiếu) | `https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}` |
| `tile-url-template` | `INVENTORY_MAP_TILE_URL_TEMPLATE` | `${INVENTORY_MAP_TILE_URL_TEMPLATE:${openerp.inventory.map.tile-url-default}}` |
| `tile-attribution` | `INVENTORY_MAP_TILE_ATTRIBUTION` | chuỗi chính thức Esri (xem §10.2) |
| `tile-attribution-url` | `INVENTORY_MAP_TILE_ATTRIBUTION_URL` | `https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer` |
| `max-zoom` | `INVENTORY_MAP_MAX_ZOOM` | `19` |
| `geocoder-url` | `INVENTORY_MAP_GEOCODER_URL` | `https://photon.komoot.io/api/` |
| `geocoder-enabled` | `INVENTORY_MAP_GEOCODER_ENABLED` | `true` |

- Cập nhật đồng thời: `InventoryWorkspaceService` (`DEFAULT_TILE_URL` + `@ConfigProperty defaultValue`), `plugins/inventory/src/main/resources/application.properties`, `src/backend/src/main/resources/application.properties`.
- Lưu ý SmallRye: URL tile chứa `{z}/{y}/{x}` bị cắt braces nếu để trong `${...:default}` → default đặt trên dòng `tile-url-default` riêng; env override vẫn thắng.
- Operator override sang provider/self-host khác: đổi env `INVENTORY_MAP_*` + restart backend, không build lại frontend. Geocoder URL Photon tự nhận diện để bỏ `format=jsonv2`; URL kiểu Nominatim dùng lại parse mảng cũ.
- **Không đổi:** API contract `GET /api/v1/inventory/workspace/map-config` (cùng field `tile_url_template`, `tile_attribution`, `tile_attribution_url`, `max_zoom`, `geocoder_url`, `geocoder_enabled`; DTO `MapConfigDto`, Single `INV_MAP_CONFIG_SUCCESS`, quyền `inventory:warehouse:read`, auth/module active/tenant context chuẩn); **không đổi DB/migration** (vẫn `V12.13.0__inventory_feedback_columns.sql`), không lưu secret/PII, không đổi tenant isolation/RLS/Entity Registry.

### 10.5. Giới hạn & vận hành

- Esri ArcGIS World Street Map và Photon là **dịch vụ công khai không SLA**, cần Internet; có thể bị chặn/giới hạn tần suất/thay đổi chính sách. Không có API key/secret mặc định.
- Attribution Esri là chuỗi pháp lý chính thức của service (có nhắc `OpenStreetMap contributors` trong text) nhưng UI **không** tạo link/tab ngoài; attribution luôn hiển thị khi bản đồ tải được, không ẩn.
- Cần offline/self-host: dùng env override trỏ tile server/geocoder nội bộ; **không bắt buộc dịch vụ mới** trong 4 container mặc định (`postgres-primary`, `redis`, `backend`, `web`); fallback offline + retry thủ công + nhập tay lat/lng/address vẫn hoạt động và lưu được.
- Nếu bật CSP (D4) sau này: cần `img-src 'self' https://server.arcgisonline.com`, `connect-src 'self' https://photon.komoot.io` (deployment guide cập nhật ở task docs tương ứng, ngoài write scope addendum).
- QA retest chính thức theo [BUG-784](../07_items/BUG-784_map_provider_osm_unreachable_and_external_link.md) §5 (`TASK-787` Pending): browser thật Desktop `1440×1000` + Mobile `390×844`, `img.leaflet-tile` load thật, click map/kéo marker đổi lat/lng, Photon tìm kiếm chọn được, lưu/F5 giữ tọa độ, V1 read-only hint + không pick, không còn link mở OSM, 0 `console.error`.

### 10.6. Trạng thái triển khai & kiểm chứng (ghi nhận, chưa QA Pass)

- **Đã triển khai (working tree, chưa commit):** nhánh `feat/sprint-13-rework4-inventory` trên HEAD `a68f7244`; chi tiết file thay đổi và kiểm chứng tại [BUG-784](../07_items/BUG-784_map_provider_osm_unreachable_and_external_link.md) 0.2 §6 và [HANDOFF-S13-FOLLOWUP2B-DEV](../07_items/00_HANDOFF-S13-FOLLOWUP2B-DEV.md) 0.1 §5.
- **Dev tự kiểm chứng:** backend test module `inventory` trên PostgreSQL/Redis thật 49 test PASS/0 fail (EXIT 0); `inventory:ui:build`, `web:build`, `i18n:check` EXIT 0; `GET /workspace/map-config` trả provider mới; Playwright self-check Desktop xác nhận tile Esri load, click map đổi tọa độ, Photon 5 kết quả, V1 hint read-only, 0 `console.error` (evidence `.tmp/s13-followup2b-dev-*`).
- **Chưa kiểm chứng/ghi nhận:** chưa QA retest chính thức browser Desktop + Mobile `390×844`, chưa chụp ảnh nghiệm thu mới, chưa test lưu/F5 trên browser QA → chờ `TASK-787`; docs deployment/developer/user guide và `CONF-S13-005` addendum do PM/Architect cập nhật ở task docs tương ứng. Trạng thái này là **Đã triển khai + Dev self-check**, không phải QA Pass hay Design Approved.
- **Không ảnh hưởng:** D1 (Leaflet same-origin), D4 (trừ ghi chú host CSP), D5–D7 (schema/migration/grid/bulk API), module khác, consumer API. Trạng thái tài liệu vẫn Draft — Proposed (In Review); reviewer/khách hàng xác nhận sau.
