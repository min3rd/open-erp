# [BUG-784] Bản đồ kho trắng/xám do tile/geocoder OSM không truy cập được; link attribution mở OpenStreetMap ngoài

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-784 / Bug integration/map provider — inventory warehouse map / Sprint 13 — follow-up 2 (2026-12-21) |
| Severity / trạng thái | **High** / **Verified — Done** (QA retest browser thật Pass 2026-12-21 — TR 8.3 §22.4.4) |
| Reporter / owner-agent | Chủ dự án phản hồi trực tiếp 2026-12-21 (*"thêm lỗi chọn vị trí trên bản đồ thì dùng leaflet để chọn thẳng trên ứng dụng, lại còn phải mở openstreetmap làm gì?"*); PM điều tra DNS/HTTP 2026-12-21 / `sdlc-developer` sửa; `sdlc-qa` retest browser tiles thật |
| AC / flow / mức | `AC-S13-005-03` (bản đồ Leaflet chọn vị trí; `CONF-S13-005`), `ADR-S13-008` D1–D3; flow `R5-F03` · **High** (bản đồ offline/không chọn được bằng tile; geocoder chết; link attribution dẫn OSM ngoài chết) |
| Cập nhật / input version | 2026-12-21 / [TR-S13-001 **8.2**](../08_testing/01_TR-S13-001_inventory_acceptance.md) §19.9 (OSM online Not Run/Blocked do DNS) · [ADR-S13-008](../05_solutions/11_ADR-S13-008_map_grid_migration_and_third_party.md) 0.1 · [HANDOFF-S13-FOLLOWUP2B-DEV](./00_HANDOFF-S13-FOLLOWUP2B-DEV.md) 0.1 · [TR-S13-001 **8.3 §22.4.4**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (QA retest Pass 2026-12-21) · [HANDOFF-S13-FOLLOWUP2-QA](./00_HANDOFF-S13-FOLLOWUP2-QA.md) 0.1 |
| Input / baseline | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree follow-up 2 (layout/footer) + fix map chưa commit; 4 container healthy; máy hiện tại **không resolve** `tile.openstreetmap.org` và `nominatim.openstreetmap.org` (ENOTFOUND/curl 000) |
| depends / blocks / parent | parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md); liên quan [BUG-782](./BUG-782_settings_layout_menu_missing_768_1023.md) · blocks: QA retest `TASK-787` |

## 1. Vấn đề

Mạng/máy QA hiện tại không resolve `tile.openstreetmap.org` và `nominatim.openstreetmap.org` (`dns.lookup` ENOTFOUND, `curl` 000). Vì vậy bản đồ Leaflet trong app bị trắng/xám/offline; người dùng không thấy bản đồ để chọn vị trí; geocoder Nominatim chết; link attribution `Nguồn bản đồ` trỏ `https://www.openstreetmap.org/copyright` cũng chết và mở tab ngoài → đúng phản ánh "lại còn phải mở openstreetmap làm gì". Code Leaflet hiện đã có click map + kéo marker (hoạt động ở create/edit V2) nhưng tile không tải nên vô hình; V1 read-only chỉ có `warehouse:read` (theo `CONF-S13-005`, không pick được).

## 2. Kỳ vọng (Expected)

- Bản đồ Leaflet hiển thị tile thật ngay trong app (không cần mở OSM/external site); người dùng có quyền `inventory:warehouse:manage` chọn vị trí trực tiếp: bấm trên bản đồ hoặc kéo ghim → cập nhật lat/lng + marker; tìm địa điểm hoạt động; lưu/F5 giữ tọa độ.
- Không đẩy người dùng mở OpenStreetMap: bỏ link `<a target="_blank" href="...openstreetmap...">` ở attribution; chỉ hiển thị text attribution theo provider mới (có thể link trang bản quyền provider reachable nhưng không bắt buộc mở để chọn vị trí).
- Chế độ read-only (V1, thiếu `warehouse:manage`): hiển thị bản đồ/hint i18n rõ "chỉ xem — cần quyền `warehouse:manage` để chọn vị trí"; không đổi ma trận quyền `CONF-S13-005`.
- Giữ config-driven (`/workspace/map-config`, env `INVENTORY_MAP_TILE_URL*`/`_ATTRIBUTION*`/`_GEOCODER_URL`/`_MAX_ZOOM`), Leaflet same-origin (không CDN), rate limit/không autocomplete/timeout 8s, i18n status, fallback offline khi provider thật sự không truy cập (banner + retry thủ công; không `console.error` do app).

## 3. Thực tế & hướng sửa (đã kiểm chứng host thay thế từ máy này)

- Host reachable (2026-12-21): ArcGIS `https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}` → HTTP 200 `image/jpeg`; Carto `https://a.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}.png` → 200; Photon geocoder `https://photon.komoot.io/api/?q=...&limit=5` → 200 CORS `*`, GeoJSON `features[].geometry.coordinates [lon,lat]`, `properties.name/street/city/country`. Nominatim/OSM DNS vẫn chết.
- **Backend defaults/config:** đổi `DEFAULT_TILE_URL` + `@ConfigProperty defaultValue` trong `InventoryWorkspaceService.java` (tile URL, tile attribution text/URL, max-zoom phù hợp provider), `plugins/inventory/src/main/resources/application.properties` và `src/backend/src/main/resources/application.properties` (`openerp.inventory.map.tile-url-default`, `tile-url-template`, `tile-attribution`, `tile-attribution-url`, `max-zoom`, `geocoder-url`) sang provider mới (đề xuất ArcGIS World Street Map + Photon; hoặc Carto Voyager + Photon — Dev chọn, ghi rõ), đúng placeholder `{z}/{y}/{x}` của ArcGIS (Leaflet hỗ trợ `{y}`; `maxZoom` phù hợp). Cập nhật test `InventoryWarehouseLocationTest` (đang assert URL OSM) + `MapConfigOverrideTest` nếu liên quan.
- **Frontend `inventory-warehouse-map.component.ts`/`.html`:** đổi default geocoder sang Photon và mở rộng `runSearch()` parse **cả** GeoJSON Photon (`features`) lẫn mảng Nominatim (giữ tương thích config cũ); bỏ query `format=jsonv2` với Photon (chỉ dùng cho Nominatim); bỏ `<a target="_blank" href="...openstreetmap...">` ở attribution (chỉ text attribution config hoặc link provider mới, không mở OSM); cập nhật hint i18n khi map tải được ("Bấm trên bản đồ hoặc kéo ghim để chọn vị trí") + hint read-only cho V1; giữ fallback offline banner + nhập tay.
- **Docs:** `ADR-S13-008` addendum thay đổi provider mặc định (giữ Leaflet same-origin, config env); deployment guide §8 (host/URL mới thay OSM, CSP `img-src`/`connect-src`); developer guide; user guide §3B mục 3; `CONF-S13-005` addendum nguồn Owner-directed 2026-12-21 giữ nguyên AC (map Leaflet pick tìm vị trí). PM/Architect/docs cập nhật — Dev ghi rõ thay đổi config/API; nếu cần thay đổi contract ngoài additive/config, báo PM.
- **Rebuild backend + web:** đổi default backend config nên phải `docker compose build backend web && docker compose up -d backend web` (giữ volumes/DB/Redis; xác minh `/api/v1/inventory/workspace/map-config` trả tile/geocoder mới, md5 bundle mới, 4 container healthy).

## 4. Bước tái hiện

1. Đăng nhập V2 (`qa4-v2@example.com`, có `inventory:warehouse:manage`) trên Web local; mở drawer sửa/tạo kho có bản đồ (`/settings/apps/inventory/warehouses`).
2. Quan sát: khung bản đồ trắng/xám do tile OSM không tải; tìm địa điểm lỗi; attribution mở link OSM chết/tab ngoài.
3. So sánh: click/kéo marker vẫn đổi lat/lng về logic nhưng người dùng không thấy bản đồ.

## 5. Tiêu chí retest QA (browser thật)

- `img.leaflet-tile` load thật (`complete=true`/`naturalWidth>0`, số tile >0; không ERR_NAME_NOT_RESOLVED/`console.error` do app) ở Desktop `1440×1000` + Mobile `390×844`; chụp ảnh bản đồ hiển thị thật (thay ảnh offline cũ).
- Click map + kéo marker đổi lat/lng + marker; tìm địa điểm Photon ra kết quả chọn được (cập nhật lat/lng/address nếu có); lưu/F5 giữ tọa độ; V1 read-only thấy hint chỉ xem, không pick; không còn link mở OSM trong UI.
- `GET /workspace/map-config` trả tile/geocoder mới; backend test liên quan Pass PG/Redis thật (hoặc test phù hợp); bundle served md5 == local; 4 container healthy; consumer không hồi quy.

## 6. Triển khai Developer

**Người thực hiện / ngày:** `sdlc-developer` / 2026-12-21. **Baseline:** nhánh `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree follow-up 2 chưa commit (không commit/push).

### 6.1 Nguyên nhân

- Máy QA không resolve `tile.openstreetmap.org`/`nominatim.openstreetmap.org` (ENOTFOUND) → tile trắng/xám, geocoder chết.
- `InventoryWorkspaceService.java` và hai file `application.properties` để mặc định OSM/Nominatim; `tile_attribution_url` trỏ `https://www.openstreetmap.org/copyright` và UI render `<a target="_blank">` mở OSM ngoài.
- `inventory-warehouse-map.component.ts` hardcode `format=jsonv2` cho mọi geocoder và chỉ parse mảng Nominatim. Đồng thời `firstValueFrom(this.httpBackend.handle(request))` lấy **`SentEvent` đầu tiên** (body `undefined`) rồi unsubscribe/abort XHR → tìm kiếm luôn trả rỗng (`net::ERR_ABORTED`) dù host trả `200` GeoJSON (lỗi ẩn trước đây do OSM/Nominatim DNS chết).

### 6.2 Thay đổi

**Provider chọn:** **Esri ArcGIS World Street Map** — `https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}` (cache `{z}/{y}/{x}`, `max_zoom=19`, attribution chính thức của service) + **Photon** — `https://photon.komoot.io/api/` (GeoJSON `features[].geometry.coordinates = [lon, lat]`, `properties.name/street/city/country`). Lý do: cả hai host reachable từ máy QA (`curl` tile z5/z19 → `200 image/jpeg`, service `?f=json` → `200` lods 0–23; Photon → `200`, CORS `*`, 5 features); không cần template `{s}`/subdomain; tránh attribution bắt buộc OSM của Carto (`© OpenStreetMap contributors © CARTO`).

| File | Thay đổi |
| :--- | :--- |
| `plugins/inventory/src/main/java/.../service/InventoryWorkspaceService.java` | `DEFAULT_TILE_URL` + `@ConfigProperty` defaultValue của `tile-url-template`, `tile-attribution`, `tile-attribution-url`, `geocoder-url` sang Esri ArcGIS World Street Map + Photon; giữ `max-zoom=19`, `geocoder-enabled=true`, giữ nguyên cơ chế env override (`INVENTORY_MAP_TILE_URL_TEMPLATE`, `_ATTRIBUTION`, `_ATTRIBUTION_URL`, `_MAX_ZOOM`, `_GEOCODER_URL`, `_GEOCODER_ENABLED`); không đổi contract `/workspace/map-config`. |
| `plugins/inventory/src/main/resources/application.properties`, `src/backend/src/main/resources/application.properties` | Cập nhật cùng bộ default (tile URL `{z}/{y}/{x}` đặt trên dòng riêng vì SmallRye cắt braces trong `${...:default}`), attribution/attribution URL Esri + Photon geocoder; env override giữ nguyên. |
| `plugins/inventory/src/test/java/.../InventoryWarehouseLocationTest.java` | Cập nhật assertion `mapConfigPermissionsAndTenantIsolation` sang default mới (`tile_url_template`, `tile_attribution` chứa `Esri`, `tile_attribution_url`, `max_zoom=19`, `geocoder_url=https://photon.komoot.io/api/`). `InventoryMapConfigOverrideTest`/`MapConfigOverrideProfile` không cần sửa (vẫn chứng minh config-driven). |
| `plugins/inventory/web/src/app/components/inventory-warehouse-map.component.ts` | `runSearch()`: Photon không gửi `format=jsonv2` (chỉ giữ cho geocoder kiểu cũ); `parseSearchResults()` parse **cả** GeoJSON Photon (`features[]`) lẫn mảng cũ `[{lat,lon,display_name}]`; dựng `display_name` Photon từ `name/street/housenumber/postcode/city/state/country` (fallback tọa độ); cache kết quả theo query trong bộ nhớ phiên (tối đa 50); sửa lỗi lấy `SentEvent`: lọc `HttpEventType.Response` trước `timeout(8000)`. Giữ rate limit ≥1s, không autocomplete, timeout 8s, i18n status, fallback offline/retry/nhập tay; Leaflet vẫn bundle same-origin. |
| `plugins/inventory/web/src/app/components/inventory-warehouse-map.component.html` | Bỏ hoàn toàn `<a target="_blank" href="...">` ở attribution — chỉ hiển thị text `tile_attribution` từ config; thêm `id="inventory-warehouse-map-pick-hint"` cho hint chọn vị trí (vi: "Bấm trên bản đồ hoặc kéo ghim để chọn vị trí."); thêm nhánh read-only `id="inventory-warehouse-map-readonly-hint"` khi `editable=false`. |
| `plugins/inventory/web/src/i18n/{vi,en}.json` (+ `src/frontend/web/public/i18n-inventory/{vi,en}.json` sync) | Thêm key `inventory.warehouse.map.read_only_hint` (vi: "Chỉ xem — cần quyền warehouse:manage để chọn vị trí."; en: "View only — warehouse:manage permission is required to pick a location."). Không thêm emoji, không đổi CSS/selector `#id`. |

Rà grep UI (`plugins/inventory/web/src`, `src/frontend`): **0** `openstreetmap`/`nominatim` trong `plugins/inventory/web/src`; `target="_blank"` còn lại chỉ ở màn core/mobile ngoài phạm vi (`sample-record-list`, `office-viewer`). Ma trận quyền `CONF-S13-005` không đổi (V1 `warehouse:read` chỉ xem, V2 có `warehouse:manage` chọn vị trí).

### 6.3 Kiểm chứng thật

| Lệnh / kiểm tra | Kết quả | Bằng chứng |
| :--- | :--- | :--- |
| Backend test liên quan (targeted) | `mvn -f plugins/pom.xml -pl inventory test -Dtest=InventoryWarehouseLocationTest,InventoryMapConfigOverrideTest` → **EXIT 0**, `Tests run: 4, Failures: 0, Errors: 0, Skipped: 0` (PG/Redis thật, DB test riêng `openerp_test_s13_r4`). | `.tmp/s13-followup2b-dev-backend-test-targeted.log` |
| Backend test toàn module inventory | `mvn -f plugins/pom.xml -pl inventory test` → **EXIT 0**, `Tests run: 49, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` (5:36). | `.tmp/s13-followup2b-dev-backend-test-full.log` |
| Host build | `npm run inventory:ui:build` **EXIT 0** (lần cuối sau khi sửa HttpBackend: 229.8s; lần đầu 34.9s); `npm run web:build` **EXIT 0** (308.2s, 10 module bundles) trước khi sửa HttpBackend; sau đó chỉ plugin inventory đổi nên chạy lại `inventory:ui:build` và merge `dist/modules/inventory` → `dist/web/browser/modules/inventory` đúng bước `cpSync` của `build-web-sme`. Static: 0 `.spec.ts` mới, 0 inline template, 0 emoji mới, 0 selector `#id` CSS mới. | `.tmp/s13-followup2b-dev-inventory-ui-build2.log`, `.tmp/s13-followup2b-dev-web-build.log` |
| i18n parity | `npm run i18n:check` → **EXIT 0** (`vi` 100%, `missing=0 extra=0`); các locale khác thiếu key sẵn có ngoài phạm vi inventory. | `.tmp/s13-followup2b-dev-i18n-check.log` |
| Rebuild/redeploy Docker | `docker compose build backend` **EXIT 0**; `docker compose build web` **EXIT 0** (lần cuối sau sửa HttpBackend); `docker compose up -d --no-deps backend` **EXIT 0**; `docker compose up -d --no-deps web` **EXIT 0** (không `down -v`, không reset volume/DB/Redis); 4 container healthy (`openerp-web`, `openerp-backend`, `openerp-postgres-primary`, `openerp-redis`); `GET http://localhost:8080/healthz` = 200, `GET http://localhost:8088/q/health/ready` = 200. | `.tmp/s13-followup2b-dev-docker-build-backend.log`, `.tmp/s13-followup2b-dev-docker-build-web2.log`, `.tmp/s13-followup2b-dev-docker-up-backend.log`, `.tmp/s13-followup2b-dev-docker-up-web2.log` |
| `GET /api/v1/inventory/workspace/map-config` thật (role V2) | HTTP 200 `success=true` `code=INV_MAP_CONFIG_SUCCESS`; `tile_url_template=https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}`; `tile_attribution` = chuỗi chính thức Esri (chứa `Tiles © Esri — Esri, HERE, Garmin, USGS, ... GIS User Community`); `tile_attribution_url=https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer`; `max_zoom=19`; `geocoder_enabled=true`; `geocoder_url=https://photon.komoot.io/api/`. Probe: tile `200 image/jpeg`, Photon `200` `FeatureCollection` `features=5` (first `[105.854041, 21.0283334]`, name `Hà Nội`). | `.tmp/s13-followup2b-dev-verify-api.json` |
| Đối chiếu bundle served | `/modules/inventory/main.js` served md5 `0cea61c562eddf13f273eb983ee01fad` (1,168,238 bytes) = local `src/frontend/web/dist/web/browser/modules/inventory/main.js`; bundle chứa marker `inventory-warehouse-map-readonly-hint`, `inventory-warehouse-map-pick-hint`, `inventory.warehouse.map.read_only_hint`, `parseSearchResults`, `/photon/i`, `format=jsonv2`; served `/modules/inventory/i18n/{vi,en}.json` có key `read_only_hint`; 0 `openstreetmap.org/copyright`. `styles.css` served md5 `ec27c5c042ba65bc85953ce486526dea` khác local `7af1080c97ea47b99eaf567b1875efff` do quét Tailwind (như gói follow-up 2 `BUG-783`; lần này không sửa CSS). | `.tmp/s13-followup2b-dev-served-compare.json` |
| Playwright self-check trên bundle served (`localhost:8080`, Desktop `1440×1000`, V2 + V1) | Tiles ArcGIS thật: `img.leaflet-tile` `total=6, loaded=6` (z5 World_Street_Map), `offline=false`; attribution `anchors=0`, `target_blank=0`; hint chọn vị trí hiển thị; V1 read-only thấy "Chỉ xem — cần quyền warehouse:manage để chọn vị trí.", ẩn nút tìm/chọn. Click map đổi lat/lng `""` → `17.83695, 102.963867`. Tìm "Hà Nội" bằng Photon: `5` kết quả (first "Hà Nội, Việt Nam"), chọn kết quả đổi tọa độ; 0 `console.error`/`pageerror`/`failedRequests`/`badResponses`. | `.tmp/s13-followup2b-dev-verify-browser.log`, `.tmp/s13-followup2b-dev-verify-browser.json` |

### 6.4 Giới hạn / rủi ro

- Provider công khai Esri/Photon không SLA, cần Internet; nếu bị chặn vẫn còn banner offline + nút thử lại + nhập tay (không đổi). Có thể đổi tile/geocoder qua env (`INVENTORY_MAP_*`) hoặc self-host.
- Attribution là chuỗi chính thức của service Esri (có liệt kê nguồn dữ liệu `OpenStreetMap contributors`); UI chỉ hiển thị text, **không có link/tab ngoài**, không mở OSM.
- Chưa chạy bộ retest QA chính thức (browser desktop + mobile `390×844`, chụp ảnh mới, F5/Back-Forward); self-check Developer chỉ Desktop `1440×1000`. Chưa test lưu/F5 giữ tọa độ trên browser (script không ghi dữ liệu QA) — QA retest `TASK-787`.
- **Docs chưa cập nhật (ngoài write scope Dev):** `ADR-S13-008` addendum provider mặc định/attribution; deployment guide env default mới + CSP `img-src https://server.arcgisonline.com`, `connect-src https://photon.komoot.io`; developer guide/user guide §3B; `CONF-S13-005` addendum nguồn Owner-directed. PM/Architect cập nhật sau.

## 7. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-21 | `sdlc-pm` | **To Do** | Cấp ID theo phản hồi trực tiếp Chủ dự án 2026-12-21; chẩn đoán OSM/Nominatim không resolve + link OSM ngoài; giao `sdlc-developer` (`HANDOFF-S13-FOLLOWUP2B-DEV` 0.1) |
| 0.2 | 2026-12-21 | `sdlc-developer` | **Fixed — chờ QA retest** | Đổi default backend sang Esri ArcGIS World Street Map (`{z}/{y}/{x}`, max zoom 19) + Photon geocoder (giữ env override); frontend parse cả Photon GeoJSON lẫn mảng cũ, bỏ `format=jsonv2` với Photon, cache query, sửa lỗi `HttpBackend` lấy `SentEvent` (lọc `HttpEventType.Response`); bỏ link/`target="_blank"` OSM ở attribution, thêm hint chọn vị trí + hint read-only i18n vi/en, sync i18n; tests PG/Redis thật full module **49 PASS**/0 fail (EXIT 0), build `inventory:ui:build`/`web:build`/`i18n:check` EXIT 0; rebuild+redeploy backend/web EXIT 0, 4 container healthy, `/healthz` 200, `/q/health/ready` 200; `map-config` trả provider mới; served `modules/inventory/main.js` md5 `0cea61c562eddf13f273eb983ee01fad` = local; Playwright self-check served xác nhận tile Esri 6/6 load, click map + Photon 5 kết quả hoạt động, V1 hint read-only, 0 lỗi console; chờ QA retest `TASK-787` |
| 1.0 | 2026-12-21 | `sdlc-qa` | **Verified — Done** | Retest follow-up 2 theo [TR-S13-001 **8.3 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (§22.4.4, ảnh §22.9.3): QA browser thật Dual-Mode trên bundle served md5 `0cea61c5…` == local — Pass; evidence mới 100% `08_testing/evidence/followup2-2026-12-21/`; không sửa code; xem §9. |

## 8. Kết quả QA retest (2026-12-21 — follow-up 2) — **Pass → Verified — Done**

- **Thời điểm/baseline:** 2026-12-21, branch `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree fix gói 1+2 chưa commit; 4 container healthy; tenant `qa-s22-demo`; md5 served==local inventory `main.js` `0cea61c562eddf13f273eb983ee01fad`; không reset DB/Redis/volume; QA không sửa code.
- **Nguồn:** [TR-S13-001 **8.3 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — §22.4.4 (kết quả retest từng bug) và §22.9.3 (ảnh nhúng đầy đủ); evidence `08_testing/evidence/followup2-2026-12-21/` (149 ảnh mới 100%).
- **Expected:** giữ nguyên kỳ vọng §2 của bug này.
- **Actual:** Desktop 1440×1000: `img.leaflet-tile` Esri (`server.arcgisonline.com`) load 6/6 (create) và 12/12 (sau chọn/lưu/F5); attribution text, 0 anchor, 0 `target_blank`, 0 link OSM; click map → 17.821916, 102.963867 + marker; kéo ghim → 15.792254, 106.040039 (marker dời 989,624 → 1059,672); Photon "Hà Nội" → 5 kết quả, chọn → 21.028333, 105.854041, địa chỉ "Hà Nội, Việt Nam"; lưu kho `QA6-MAP-F2D-202612210500` (list request 3→4 refresh đúng); F5 giữ mã/tọa độ/địa chỉ + API GET 200 `latitude=21.028333, longitude=105.854041`; V1: hint "Chỉ xem — cần quyền warehouse:manage để chọn vị trí.", ẩn nút tìm/chọn/sửa, `markerDraggable=false`, click map không đổi tọa độ; mô phỏng offline (chặn tile): banner "Không tải được bản đồ (tile/mạng). Bạn vẫn có thể nhập tọa độ thủ công và lưu. Thử lại" + nút Thử lại + nhập tay 21.027764, 105.834160; app console error 0. Mobile 390×844: tile 3/3 (create) / 2/2 (sau chọn/lưu/F5); touch map → 16.758523, 106.303711; kéo ghim → 15.072124, 108.720703; Photon 5 kết quả → 21.028333, 105.854041; lưu `QA6-MAP-F2M-202612210500`; F5 giữ; V1 read-only; overflow 0; console 0. `GET /api/v1/inventory/workspace/map-config` trả tile Esri ArcGIS + Photon (`max_zoom=19`, `geocoder_enabled=true`). Ghi chú OBS-4: chuỗi attribution Esri có chữ "OpenStreetMap contributors" như text nguồn dữ liệu của Esri — UI không link, không mở OSM.
- **Kết luận:** **Pass → Verified — Done** (High); QA không sửa code; không tự ký thay PM/khách hàng.

![BUG-784 — 1440×1000 — drawer tạo kho: tile Esri thật 6/6 + hint chọn vị trí — ../08_testing/evidence/followup2-2026-12-21/f03-warehouse-map/1440x1000/02-create-drawer-map-tiles.png](../08_testing/evidence/followup2-2026-12-21/f03-warehouse-map/1440x1000/02-create-drawer-map-tiles.png)

*Hình 784.1 — 1440×1000 — drawer tạo kho: tile Esri thật 6/6 + hint chọn vị trí.*

![BUG-784 — 1440×1000 — Photon trả 5 kết quả cho "Hà Nội" — ../08_testing/evidence/followup2-2026-12-21/f03-warehouse-map/1440x1000/05-photon-search-results.png](../08_testing/evidence/followup2-2026-12-21/f03-warehouse-map/1440x1000/05-photon-search-results.png)

*Hình 784.2 — 1440×1000 — Photon trả 5 kết quả cho "Hà Nội".*

![BUG-784 — 1440×1000 — F5 giữ tọa độ/địa chỉ/mã kho — ../08_testing/evidence/followup2-2026-12-21/f03-warehouse-map/1440x1000/08-after-f5-coords-persisted.png](../08_testing/evidence/followup2-2026-12-21/f03-warehouse-map/1440x1000/08-after-f5-coords-persisted.png)

*Hình 784.3 — 1440×1000 — F5 giữ tọa độ/địa chỉ/mã kho.*

![BUG-784 — 1440×1000 — V1 read-only hint, không có nút chọn/tìm — ../08_testing/evidence/followup2-2026-12-21/f03-warehouse-map/1440x1000/09-v1-readonly-map.png](../08_testing/evidence/followup2-2026-12-21/f03-warehouse-map/1440x1000/09-v1-readonly-map.png)

*Hình 784.4 — 1440×1000 — V1 read-only hint, không có nút chọn/tìm.*

![BUG-784 — 390×844 — mobile: tile Esri thật 3/3 — ../08_testing/evidence/followup2-2026-12-21/f03-warehouse-map/390x844/02-create-drawer-map-tiles-mobile.png](../08_testing/evidence/followup2-2026-12-21/f03-warehouse-map/390x844/02-create-drawer-map-tiles-mobile.png)

*Hình 784.5 — 390×844 — mobile: tile Esri thật 3/3.*

![BUG-784 — 390×844 — chạm bản đồ đổi tọa độ + marker — ../08_testing/evidence/followup2-2026-12-21/f03-warehouse-map/390x844/03-map-tap-coords-mobile.png](../08_testing/evidence/followup2-2026-12-21/f03-warehouse-map/390x844/03-map-tap-coords-mobile.png)

*Hình 784.6 — 390×844 — chạm bản đồ đổi tọa độ + marker.*

![BUG-784 — 1440×1000 — offline: banner + nhập tọa độ thủ công — ../08_testing/evidence/followup2-2026-12-21/f03-warehouse-map/1440x1000/10-offline-fallback-manual-entry.png](../08_testing/evidence/followup2-2026-12-21/f03-warehouse-map/1440x1000/10-offline-fallback-manual-entry.png)

*Hình 784.7 — 1440×1000 — offline: banner + nhập tọa độ thủ công.*

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.3 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (toàn bộ viewport, số đếm request, ảnh 149 mới); bug không còn mở.
- **Bổ sung 8.4 (2026-12-21, QA — chạy lại + chụp lại ảnh trên bundle cuối):** baseline bundle cuối `modules/inventory/main.js` md5 `e402d8f6950677a31ccc25fa029ea2f7` (served == local), 4 container healthy, 6/6 login 200; bug **giữ Verified — Done** (0 hồi quy). F03 chạy lại trên bundle cuối: 17 Pass / 0 Fail; tile Esri 6/6→12/12 desktop, 3/3→2/2 mobile; Photon 5 kết quả; click/chạm + kéo ghim + lưu/F5 + V1 read-only + offline nhập tay Pass; additive 8.4 `QA6-MAP-F2D-202612210619` (`68119f0b-7dd2-4f6b-a812-b694cd09ff20`) / `QA6-MAP-F2M-202612210619` (`2fb772f9-8615-4251-8a85-687775d59a99`) — tổng kho 46, audit 690; không reset/xóa DB/Redis/volume. Toàn bộ 157 ảnh evidence follow-up 2 ngày 2026-12-21 được chụp lại mới 100% trên bundle cuối (thay 12 ảnh trùng md5 evidence cũ bằng trạng thái UI hợp lệ khác biệt; **cross-dir md5 overlap = 0**; 157 PNG / 142 md5 duy nhất); xem [TR-S13-001 **8.4 §22**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (đã cập nhật/chụp lại) + §23 (addendum retest `BUG-786` + chụp lại ảnh).

- **Bổ sung 8.5 (2026-12-21, QA — regression trên bundle cuối):** baseline bundle cuối `index.html` `ba0f7cc00b2a60848536811d73e9e02b`, `workflow/main.js` `05a8d322…`, `form/main.js` `f6166014…`, `inventory/main.js` `e402d8f6…` (served==local), 4 container healthy, 6/6 login 200; bug **giữ Verified — Done** (0 hồi quy). Trên bundle cuối: drawer Tạo kho mới 1440×1000 (không lưu): tile Esri thật **6/6** (`server.arcgisonline.com`), `offline=false`, attribution `anchors=0`, `drawerTargetBlank=0`, `osmLinks=0`; map-config Esri ArcGIS + Photon; ảnh f08 19; xem [TR-S13-001 **8.5 §24**](../08_testing/01_TR-S13-001_inventory_acceptance.md) (§24.6 regression, §22.9.8 22 ảnh f08) + [TR-S13-001 **8.5 §22.9**](../08_testing/01_TR-S13-001_inventory_acceptance.md).
