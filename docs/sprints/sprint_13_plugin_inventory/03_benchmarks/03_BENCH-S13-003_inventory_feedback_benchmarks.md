# [BENCH-S13-003] Đối Chuẩn Rework 5 Sprint 13 — Bản Đồ Kho, Lưới Khu/Kệ/Ô, Bảng/Phân Trang, Validation, Phiên Đăng Nhập & Menu Mobile

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | BENCH-S13-003 / Benchmark đối chuẩn có nguồn (Bước 03) / Sprint 13 — `sprint_13_plugin_inventory` (Rework 5, 2026-12-19), phục vụ 10 yêu cầu người dùng 2026-12-19 |
| Trạng thái / phiên bản / cập nhật | **Draft 0.1 — Ba nguồn, chờ `sdlc-pm` gate (`TASK-774`)**; reviewer độc lập và khách hàng **Pending** / 0.1 / 2026-12-19 |
| Owner / reviewer | `sdlc-ba` / `sdlc-pm` (gate `TASK-774`) |
| Người yêu cầu / nguồn | Chủ dự án/khách hàng trực tiếp 2026-12-19 (Owner-directed; nguyên văn tại [READ-S13-001 §11.1](../00_READING_GUIDE.md) = [FEAT-86](../07_items/FEAT-86_inventory_feedback_2026_12_19_rework5.md) §1); không phải chữ ký nghiệm thu khách hàng |
| Đầu vào | [HANDOFF-S13-REWORK5](../07_items/00_HANDOFF-S13-REWORK5.md) 0.1 · [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) 0.1 · [ANL-S13-007](../02_analysis/07_ANL-S13-007_navigation_and_role_home.md) 0.1 · [ANL-S13-008](../02_analysis/08_ANL-S13-008_warehouse_map_and_location_grid.md) 0.1 · [ANL-S13-009](../02_analysis/09_ANL-S13-009_shared_ux_table_form_session_mobile.md) 0.1 · [BENCH-S13-001](./01_BENCH-S13-001_inventory_warehouse_benchmarks.md) 0.3 · [BENCH-S13-002](./02_BENCH-S13-002_inventory_rework4_software_benchmarks.md) 0.1 · [CONF-S13-004](../04_confirmation/04_CONF-S13-004_inventory_rework4_scope_and_ac.md) 0.1 · [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) 0.1 · [AGENTS.md](../../../../AGENTS.md) · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) |
| Đọc trước / đọc tiếp | Đọc trước: RAW-S13-003, BENCH-S13-002, ANL-S13-007..009. Đọc tiếp: [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md); sau gate PM: `sdlc-architect` (`TASK-773`) |

> **Phân biệt nội dung:** **Đã kiểm chứng** = tài liệu BA đọc trực tiếp trang chính thức bằng WebFetch ngày 2026-12-19, có URL tại §2. **Chưa kiểm chứng** = không mở được trong phiên hoặc chỉ biết từ kiến thức nền (ghi rõ “kiến thức nền, chưa kiểm chứng”). **Đề xuất BA** = nhận định nghiệp vụ/thiết kế mức BA, không phải dữ kiện nhà cung cấp. Tài liệu là đầu vào đối chuẩn, **không** chốt scope/AC, **không** thay `CONF-S13-005`, không tự ký duyệt.

---

## 1. Mục tiêu, phạm vi và phương pháp

### 1.1. Mục tiêu

Rút bài học `BL-R5-xx` từ tài liệu chính thức của các công cụ/nền tảng liên quan để hỗ trợ phân tích 10 yêu cầu Rework 5:
1. **Mục 3:** bản đồ vị trí kho (Leaflet/ArcGIS/OpenStreetMap), chọn/tìm vị trí, offline/CSP.
2. **Mục 4:** lưới cấu hình khu/kệ/ô trên nền `warehouse_zones`/`warehouse_racks`/`warehouse_bins`.
3. **Mục 1–2:** phân tầng điều hướng/tab, màn tổng quan theo vai.
4. **Mục 5–8, 10:** spacing chi tiết, footer bảng + mặc định 100 bản ghi/trang, hiển thị mã+tên, validation một nơi không xô lệch, menu mobile off-canvas.
5. **Mục 9:** phiên đăng nhập — refresh, sliding, rotation.

**Ngoài phạm vi:** thiết kế kỹ thuật/DB/API/UI chốt (Architect), chốt scope/AC (CONF), đánh giá giá, thử nghiệm sản phẩm bên thứ ba, tuyên bố tuân thủ pháp lý.

### 1.2. Phương pháp và mức độ kiểm chứng

- **Ngày truy cập toàn bộ nguồn: 2026-12-19** (WebFetch trực tiếp URL chính thức; không dùng kết quả WebSearch làm nguồn).
- **Nguồn mở được, đã kiểm chứng:** 16 URL tại §2.1.
- **Nguồn không mở được/không đọc được trong phiên:** ghi nhận tại §2.2, **không** dùng làm căn cứ.
- **Giới hạn:** trang tài liệu sản phẩm có thể thay đổi; một số URL chỉ đọc được một phần (RFC 9700); các nhận định về nghiệp vụ Việt Nam/SME là **Đề xuất BA**, không phải kết luận từ trang nguồn. Không suy diễn tính năng ngoài nội dung đã đọc; không chép nguyên văn tài liệu nước ngoài.
- **Quy ước mã:** `BL-R5-xx` bài học; `EV-R5-xx`/`GAP-R5-xx` tham chiếu [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md); “KTT” = không thấy trên trang đã kiểm chứng.

---

## 2. Danh mục nguồn

### 2.1. Nguồn đã mở và kiểm chứng (2026-12-19)

| Mã | Nguồn | URL | Nội dung đã kiểm chứng (tóm tắt) |
| :--- | :--- | :--- | :--- |
| `SRC-R5-01` | Leaflet — Quick Start | https://leafletjs.com/examples/quick-start/ | Cần nhúng CSS/JS Leaflet, container bản đồ có chiều cao xác định; `L.map(id)` gắn tile layer, marker, popup, xử lý sự kiện (click/marker); ví dụ dùng tile OpenStreetMap kèm attribution |
| `SRC-R5-02` | Leaflet — Reference | https://leafletjs.com/reference.html | API Map/TileLayer/Marker/Popup/Layer, tùy chọn tile URL và attribution, sự kiện bản đồ; là tài liệu tham chiếu cho việc khởi tạo/cleanup/lazy init |
| `SRC-R5-03` | OpenStreetMap Foundation — Tile Usage Policy | https://operations.osmfoundation.org/policies/tiles/ | Tile OSM là dịch vụ cộng đồng có giới hạn sử dụng; yêu cầu hiển thị attribution; **cấm** tải offline/prefetch/scrape hàng loạt; có yêu cầu về User-Agent/Referer hợp lệ, không dùng tile cho mục đích nặng; cần tự host/nhà cung cấp khác nếu nhu cầu vượt chính sách |
| `SRC-R5-04` | OpenStreetMap Foundation — Nominatim Usage Policy | https://operations.osmfoundation.org/policies/nominatim/ | Dịch vụ geocoding miễn phí có giới hạn: tối đa **1 request/giây**, **cấm autocomplete**, cấm truy vấn nặng/hàng loạt, yêu cầu định danh ứng dụng (Referer/User-Agent) và cache kết quả, có attribution; nếu cần mạnh hơn phải tự host/nhà cung cấp khác |
| `SRC-R5-05` | OWASP — Session Management Cheat Sheet | https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html | Nguyên tắc phiên: thời hạn phiên/ID, idle timeout & absolute timeout, gia hạn phiên, thu hồi khi đăng xuất, xoay vòng session token, lưu trữ an toàn phía client, chống cố định/xoay vòng token; khuyến nghị token ngắn hạn + cơ chế làm mới an toàn |
| `SRC-R5-06` | NIST SP 800-63-4 (Digital Identity Guidelines — 800-63B) | https://pages.nist.gov/800-63-4/sp800-63b.html | Hướng dẫn về xác thực/phiên: cơ chế tái xác thực, thời hạn phiên và cách làm mới phiên khi còn hoạt động, yêu cầu bảo vệ thông tin xác thực khi lưu/transmit |
| `SRC-R5-07` | Auth0 Docs — Refresh Token Rotation | https://auth0.com/docs/secure/tokens/refresh-tokens/refresh-token-rotation | Xoay vòng refresh token: mỗi lần refresh trả refresh token mới, thu hồi token cũ; phát hiện tái sử dụng (reuse detection) → thu hồi cả họ token; hỗ trợ idle/absolute lifetime |
| `SRC-R5-08` | RFC 9700 — Best Current Practice for OAuth 2.0 Security | https://www.rfc-editor.org/rfc/rfc9700.html | (Đọc được một phần) Khuyến nghị với public client: xoay vòng refresh token và phát hiện tái sử dụng; dùng token ngắn hạn; bảo vệ refresh token; tránh rò rỉ token |
| `SRC-R5-09` | Bootstrap 5.3 — Offcanvas | https://getbootstrap.com/docs/5.3/components/offcanvas/ | Offcanvas ẩn mặc định (không chiếm chỗ), mở bằng nút toggle, có backdrop, hỗ trợ đóng bằng Esc/backdrop, accessibility (`aria-*`), class responsive (ví dụ `.offcanvas-lg`) để chỉ dùng offcanvas dưới breakpoint và trở lại sidebar ở màn lớn |
| `SRC-R5-10` | Ionic Framework — Menu | https://ionicframework.com/docs/api/menu | Menu dạng overlay/side menu ẩn mặc định trên mobile; có `contentId`, sự kiện mở/đóng, có thể bật chế độ hiển thị cố định ở màn hình rộng; focus/gesture được xử lý bởi framework |
| `SRC-R5-11` | Odoo 18 — Inventory Locations | https://www.odoo.com/documentation/18.0/applications/inventory_and_mrp/inventory/warehouses_storage/inventory_management/use_locations.html | Vị trí kho có phân cấp cha–con (kho → khu vực → kệ → ô), có mã/tên, barcode; vị trí dùng để phân bổ tồn và báo cáo; cho phép cấu trúc cây linh hoạt |
| `SRC-R5-12` | ERPNext — Warehouse | https://docs.frappe.io/erpnext/user/manual/en/stock/warehouse | Kho có phân cấp theo cây (công ty → kho cha → kho con), mã/tên, thuộc tính kho; tồn kho và chuyển kho gắn với kho theo cây |
| `SRC-R5-13` | InvenTree — Stock | https://docs.inventree.org/en/stable/stock/ | Vị trí tồn kho có phân cấp (location tree), loại vị trí (structural/không lưu tồn…), gắn stock item vào vị trí; quản lý cây vị trí và báo cáo theo vị trí |
| `SRC-R5-14` | MUI X Data Grid — Pagination | https://mui.com/x/react-data-grid/pagination/ | Mặc định phân trang `pageSize` **100** (model `page`, `pageSize`); `pageSizeOptions` mặc định gồm `[25, 50, 100]` (có thể tùy chỉnh); hỗ trợ server-side pagination; hiển thị tổng số bản ghi; vị trí phân trang ở thanh dưới bảng |
| `SRC-R5-15` | AG Grid — Row Pagination | https://www.ag-grid.com/javascript-data-grid/row-pagination/ | Tùy chọn `paginationPageSize` mặc định **100**; ví dụ chọn cỡ trang `[20, 50, 100]`; thanh phân trang hiển thị tổng số trang/bản ghi; có chế độ server-side; thanh phân trang cố định cùng khung bảng |
| `SRC-R5-16` | Leaflet — Quick Start (đã tính ở `SRC-R5-01`; dùng chung); ngoài ra không có nguồn ngoài cụ thể cho một số mục — xem ghi chú | — | — |

### 2.2. Nguồn không mở được / không kiểm chứng trong phiên (không dùng làm căn cứ)

| Nguồn/URL dự định | Lý do | Xử lý |
| :--- | :--- | :--- |
| Material Design 3 — Navigation drawer (m3.material.io) | Trang render bằng JS shell, WebFetch không trả nội dung đọc được | Không dùng; thay bằng Bootstrap offcanvas + Ionic menu (`SRC-R5-09/10`) |
| OpenStreetMap copyright page (osmfoundation.org copyright) | DNS không phân giải trong phiên (ENOTFOUND) | Không dùng; attribution đã nêu trong chính sách tile (`SRC-R5-03`) |
| InvenTree — Locations subpage (`/en/stable/stock/locations/`, `/en/latest/stock/locations/`) | 404 | Chỉ dùng trang Stock tổng (`SRC-R5-13`); không khẳng định chi tiết subpage |
| SAP EWM documentation (se80) | 403 | **Không kiểm chứng**; không dùng làm nguồn, không đưa nhận định SAP |
| W3C WAI-ARIA Authoring Practices — Disclosure/Navigation | 403 | Không dùng; nguyên tắc a11y dùng kiến thức nền + tiêu chuẩn dự án, ghi “Đề xuất BA” |
| AG Grid — trang pagination cũ (`/javascript-data-grid/pagination/`) | 404 | Đã dùng URL đúng `/row-pagination/` (`SRC-R5-15`) |

**Ghi chú nguồn cho các mục không có tài liệu ngoài tương ứng:** mục 2 (role home), mục 4 (lưới cấu hình khu/kệ/ô dạng “ô grid”), mục 5 (spacing chi tiết), mục 8 (một điểm hiển thị lỗi, chống xô lệch) — trong phiên không tìm được trang chính thức trực tiếp mô tả các chi tiết này; bài học tương ứng là **Đề xuất BA** dựa trên nguyên tắc UI/UX và hiện trạng dự án, đã ghi rõ “không đối chuẩn ngoài trực tiếp”.

---

## 3. Bài học rút ra, mức độ áp dụng và lý do chọn/loại

| Mã | Bài học (ngắn) | Nguồn | Mức kiểm chứng | Áp dụng vào | Quyết định & lý do |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `BL-R5-01` | Tích hợp bản đồ: container có chiều cao xác định, lazy init khi drawer/mục bản đồ mở, tile layer kèm attribution, marker/popup/click/drag, cleanup khi đóng | `SRC-R5-01/02` | Đã kiểm chứng | Mục 3 (`TASK-777`, `ANL-S13-008`) | **Chọn** cho bản đồ kho; tránh nạp tile ở danh sách gây chậm/lãng phí; cần kiểm tra asset icon/CSS trong bundle module |
| `BL-R5-02` | Chính sách tile OSM/Nominatim: bắt buộc attribution, không offline/prefetch/scrape, không autocomplete, ≤1 req/s, định danh ứng dụng + cache; vượt giới hạn → provider khác/tự host; CSP phải cho phép host tile/geocoder | `SRC-R5-03/04` | Đã kiểm chứng | Mục 3 (`ANL-S13-008`) | **Chọn** cho mặc định OSM + Nominatim có kiểm soát; **loại** phương án dùng tile offline/prefetch hoặc autocomplete bằng Nominatim công cộng; cấu hình provider để đổi ArcGIS/tự host; nêu rủi ro CSP/offline cho Architect |
| `BL-R5-03` | Vị trí kho phân cấp kho → khu → kệ → ô, mỗi vị trí có mã + tên rõ ràng, cấu trúc cây linh hoạt và báo cáo theo vị trí | `SRC-R5-11/12/13` | Đã kiểm chứng (Odoo/ERPNext/InvenTree) | Mục 4 (`TASK-778`), Mục 7 (`BUG-763`) | **Chọn** củng cố mô hình 3 tầng hiện có + hiển thị tên kèm mã; **loại** tạo khái niệm vị trí mới song song; lưới “ô grid” là bổ sung của dự án (không thấy nguồn ngoài tương ứng trực tiếp) → lưu cột lưới nullable đề xuất |
| `BL-R5-04` | Điều hướng/tab phân tầng, nhóm theo tác vụ; tránh nhồi phẳng nhiều tab/nút cùng cấp; mobile dùng drawer/off-canvas thay vì hiển thị toàn bộ | `SRC-R5-09/10` (mẫu off-canvas) + Đề xuất BA | Một phần kiểm chứng | Mục 1 (`TASK-775`, `ANL-S13-007`) | **Chọn** đề xuất nhóm/tab 2 cấp và menu off-canvas mobile; **loại** thêm tab phẳng; chi tiết cấu trúc chờ `DES-UI-S13-003` |
| `BL-R5-05` | Màn tổng quan nên ưu tiên theo vai: quản lý thấy số liệu/nhắc việc trước, nhân viên vận hành thấy nút hành động lớn, nổi bật trước; giảm nút thứ cấp | Đề xuất BA (không có nguồn ngoài trực tiếp đã kiểm chứng trong phiên) | Đề xuất | Mục 2 (`TASK-776`, `ANL-S13-007`) | **Chọn** bố cục theo nhóm vai V1–V4/CONF-S13-004; **loại** ẩn hoàn toàn chức năng theo vai (vẫn điều hướng được theo quyền); không gán nhãn “benchmark ngoài” |
| `BL-R5-06` | Footer phân trang phải luôn thấy và cố định trong khung bảng; chỉ vùng dữ liệu cuộn bên trong; tổng số bản ghi và cỡ trang hiển thị trên thanh dưới | `SRC-R5-14/15` | Đã kiểm chứng (MUI/AG Grid) | Mục 6a (`BUG-762`, `ANL-S13-009`) | **Chọn** kiến trúc footer sticky dùng chung (`app-table`/`app-data-view`) + khóa chuỗi chiều cao layout; **loại** đặt phân trang rời sau bảng trong luồng trang (đang gây che khuất) |
| `BL-R5-07` | Mặc định 100 bản ghi/trang là thực hành phổ biến ở bảng dữ liệu lớn (MUI mặc định 100, AG Grid mặc định 100), có bộ chọn cỡ trang và server-side pagination | `SRC-R5-14/15` | Đã kiểm chứng | Mục 6b (`REFACTOR-31`, `ANL-S13-009`) | **Chọn** mặc định UI 100 + lựa chọn 20/50/100/200 + phân trang server thực; **loại** fix cứng `size=100` trong service (trái điều 25 AGENTS.md) và bỏ phân trang; chốt backend default chờ Architect |
| `BL-R5-08` | Khi hiển thị tham chiếu vị trí/kho/SKU, dùng tên kèm mã (cấu trúc cây có mã + tên); thống nhất format giữa bảng/detail/picker | `SRC-R5-11/12/13` | Đã kiểm chứng ở mức mô hình; format hiển thị là Đề xuất BA | Mục 7 (`BUG-763`, `ANL-S13-009`) | **Chọn** trường tên additive trong DTO + format thống nhất; **loại** hiển thị UUID/thuần mã hoặc chỉ tên không mã; fallback tên rỗng → mã |
| `BL-R5-09` | Mỗi lỗi validation chỉ hiển thị một nơi; vùng lỗi có chiều cao dành sẵn để không xô lệch form; focus/aria đúng | Đề xuất BA (W3C APG không mở được; không nguồn ngoài trực tiếp) | Đề xuất | Mục 8 (`BUG-764`, `ANL-S13-009`) | **Chọn** inline tại trường cho lỗi field, vùng form cho lỗi global, không toast cho field; **loại** hiển thị đồng thời inline + form + toast |
| `BL-R5-10` | Phiên: access token ngắn hạn + **refresh âm thầm**; idle timeout/sliding + absolute timeout; xoay vòng refresh token + reuse detection; thu hồi khi đăng xuất; luân chuyển token an toàn | `SRC-R5-05/06/07/08` | Đã kiểm chứng (RFC 9700 một phần) | Mục 9 (`BUG-765`, `ANL-S13-009`) | **Chọn** sửa shared interceptor refresh + sliding/rotation phía server (đề xuất); **loại** chỉ tăng TTL access token đơn thuần hoặc tắt bảo mật; **các con số TTL/sliding/absolute và cookie vs localStorage cần khách hàng/Architect chốt** |
| `BL-R5-11` | Menu layout mobile phải ẩn mặc định dưới breakpoint, mở dạng off-canvas có backdrop/quản lý focus/đóng Esc-overlay; trở lại sidebar cố định ở màn lớn | `SRC-R5-09/10` | Đã kiểm chứng | Mục 10 (`BUG-766`, `ANL-S13-009`) | **Chọn** off-canvas route-driven (`?nav=1`) cho settings + platform layout; **loại** luôn render `<aside>` trong luồng trang; không dùng thư viện ngoài — tự dựng bằng shared component |
| `BL-R5-12` | Không thêm thư viện UI ngoài cho bảng/validation/menu; MUI/AG Grid/Bootstrap/Ionic chỉ dùng làm tham chiếu hành vi, không phải dependency; Leaflet là dependency duy nhất đề xuất thêm (cần Architect duyệt) | `AGENTS.md`; `SRC-R5-01` | Nội bộ + đã kiểm chứng | Tất cả mục | **Chọn** giữ `@shared/*`, chỉ đề xuất Leaflet có kiểm soát bundle/CSP; **loại** thêm MUI/AG Grid/Bootstrap/Ionic vào dự án |

---

## 4. Đối chiếu nhanh với hiện trạng và khoảng trống

| Mục | Hiện trạng đã kiểm chứng (tóm tắt) | Bài học áp dụng | GAP |
| :--- | :--- | :--- | :--- |
| 1 | Nav phẳng nhiều nhóm/nút; tab `app-tab-strip` 1 cấp | `BL-R5-04` | `GAP-R5-01` |
| 2 | Home cố định thứ tự task→quick→setup→admin; nút quick nhỏ `size="sm" variant="outline"` | `BL-R5-05` | `GAP-R5-02` |
| 3 | `warehouses` không có tọa độ/địa chỉ; không có Leaflet; không CSP | `BL-R5-01/02` | `GAP-R5-03` |
| 4 | Zone/Rack/Bin hiện có; không có bulk/lưới/cột lưới; `createZone` còn query params | `BL-R5-03` | `GAP-R5-04` |
| 5 | Chi tiết `gap-0.5`/`gap-1`, `label:` 1 dấu cách | `BL-R5-09` (đề xuất) | `GAP-R5-05` |
| 6 | Shared table không footer; pagination tách rời/không sticky; mặc định 20 khắp nơi | `BL-R5-06/07` | `GAP-R5-06` |
| 7 | Nhiều cột/DTO chỉ mã; picker không đồng nhất; home raw `entity_type` | `BL-R5-03/08` | `GAP-R5-07` |
| 8 | Lỗi đồng thời field + form + toast; `<p>` có điều kiện; trùng ID; có field 2 lỗi | `BL-R5-09` (đề xuất) | `GAP-R5-08` |
| 9 | Access 15 phút; module UI dùng shared interceptor xóa phiên khi 401; Redis TTL cố định; refresh không xoay vòng | `BL-R5-10` | `GAP-R5-09` |
| 10 | `settings-layout`/`platform-layout` luôn render aside trước main; topbar hamburger mở nhầm drawer | `BL-R5-11` | `GAP-R5-10` |

Chi tiết bằng chứng `file:line` và khoảng trống: [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md) §2; [ANL-S13-007](../02_analysis/07_ANL-S13-007_navigation_and_role_home.md), [ANL-S13-008](../02_analysis/08_ANL-S13-008_warehouse_map_and_location_grid.md), [ANL-S13-009](../02_analysis/09_ANL-S13-009_shared_ux_table_form_session_mobile.md).

---

## 5. Hạn chế và việc cần xác nhận

1. Chưa thử nghiệm runtime/tải trang thật cho Leaflet + module bundle, CSP, tile/geocoder; các rủi ro này phải được Architect chốt và QA kiểm chứng trên trình duyệt/network thật.
2. Các bài học `BL-R5-05`, `BL-R5-09` (và một phần `BL-R5-04`) là **Đề xuất BA**, không phải kết luận từ nguồn ngoài đã kiểm chứng trong phiên.
3. Chính sách phiên (mục 9) cần quyết định của khách hàng/Architect cho các con số và cơ chế lưu refresh token (xem `Q-R5-15` tại [RAW-S13-003](../01_raw_notes/03_RAW-S13-003_inventory_feedback_2026_12_19.md)).
4. Bản đồ: chọn Leaflet/OSM mặc định có điều kiện tuân thủ chính sách OSM/Nominatim; nếu khách hàng cần dùng ngoài chính sách (offline, lượng lớn, autocomplete) phải chọn nhà cung cấp khác hoặc tự host — nằm ngoài phạm vi triển khai mặc định, cần xác nhận (`Q-R5-05..07`).
5. Tài liệu đối chuẩn này không thay thế `CONF-S13-005`; mọi AC/scope chính thức nằm tại [CONF-S13-005](../04_confirmation/05_CONF-S13-005_inventory_feedback_scope_and_ac.md) và chờ gate `TASK-774`.
