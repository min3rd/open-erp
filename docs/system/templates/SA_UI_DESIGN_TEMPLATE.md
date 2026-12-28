# [DES-UI-SXX-NNN] Thiết Kế Chi Tiết Từng Màn Hình & Từng Nút Bấm — <Tên Module / Tính Năng>

> Copy vào `06_designs/ui/<NN>_DES-UI-S<XX>-<NNN>_<slug>.md` theo [chuẩn tài liệu](../../../.agents/rules/documentation_standards.md). Thay toàn bộ `<...>` trước khi gửi review.
> **Điểm Review 2 của Chủ dự án / Khách hàng:** Tài liệu này là **một trong hai điểm review trọng tâm** (cùng [BA_ANALYSIS_TEMPLATE.md](./BA_ANALYSIS_TEMPLATE.md)). SA bắt buộc thiết kế **từng màn hình, từng trường/cột và từng nút bấm / menu ngữ cảnh / hành động** ánh xạ **1-1 theo mọi `OP ID (FLxx-Syy)`** do BA phân tích tại `ANL`. Chủ dự án chỉ cần review Điểm 1 (`ANL`) và Điểm 2 (`DES-UI`).

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `DES-UI-SXX-NNN` / Thiết kế UI/UX màn hình & nút bấm (SA — Điểm Review 2) / Sprint XX (`sprint_XX_<slug>`) |
| Trạng thái / phiên bản / cập nhật | Draft / 0.1 / YYYY-MM-DD |
| Owner / reviewer | `sdlc-architect` (<tên cụ thể>) / Chưa review |
| Đầu vào | `../../02_analysis/01_ANL-SXX-001_<slug>.md` (v1.0), `../../04_confirmation/01_CONF-SXX-001_<slug>.md` (v1.0), `../api/01_DES-API-SXX-001_<slug>.md` (v0.1), [ui_ux_standards.md](../../../.agents/rules/ui_ux_standards.md) §1–§13 |
| Đọc trước / đọc tiếp | Đọc trước: `ANL-SXX-001` (Điểm Review 1) → `DES-API-SXX-001` / Đọc tiếp: `TRACE-SXX-001` → `07_items/` |

---

## 1. Bất Biến UI/UX & Kiến Trúc Frontend Bắt Buộc

- **Đóng gói same-origin (`@shared/module-host`):** bundle tĩnh `/modules/<moduleKey>/main.js`, `/modules/<moduleKey>/styles.css?v=<build-token>`, `/modules/<moduleKey>/i18n/{vi,en}.json`; manifest từ `GET /api/v1/modules/ui-manifest` (lọc `ACTIVE` + quyền); gọi trực tiếp `/api/v1/<module-path>` qua `@shared` (`HttpClient`/`ApiService`, cấm `fetch()`).
- **High-Density & Sharp + Anti-Modal + Route-Driven State:** `text-xs`/`text-sm`, `rounded-none`/`rounded-sm`, cấm `rounded-xl`/`rounded-full`; thay modal bằng Nested Routes, Split-View, Stacked Drawers (`?drawer=...`); đồng bộ tab/filter/sort/page/size/columns/drawer/stepper lên URL 2 chiều.
- **Chuẩn Sprint 13/14 (`ui_ux_standards.md` §9–§13):**
  - 1 `<h1>`/màn qua `app-page-header` (không lặp title/subtitle/section-bar/breadcrumb); tối đa 1 subtitle HOẶC 1 `app-info-tooltip`.
  - **Copy thuần nghiệp vụ (§10):** 0 từ kỹ thuật (route, permission key, UUID, DB/Redis/SQL/API/JSON/XML/outbox/module key) trong mọi label/placeholder/tooltip/error/empty/toast; parity `vi`/`en` 100%; Zero-Emoji.
  - **Alignment (§11–§12):** `app-filter-toolbar` + `app-filter-field` (desktop `32±1px`, mobile `≥40px`, thu gọn `?filters=1` giữ bảng `≥200px`); `app-form-grid`/`app-form-section`/`app-form-field`/`app-input-group`/`app-form-actions` (footer phụ→chính, không che field cuối, không gán `bg-*`/`border-t` vào `[drawer-footer]`).
  - **Context Continuity (§13):** key `openerp.ctx.v1.<module>.<tenantId>.<userId>`, whitelist trường không nhạy cảm `≤2048 byte`, URL-first `replaceUrl`, 1 request scoped.
  - **Data View Table (§7):** `app-table` cố định header/footer chỉ cuộn content, mặc định `100` dòng/trang (`20/50/100/200`), ẩn/hiện & đổi thứ tự cột (`app-table-columns`), `ContextMenuService` chuột phải (fallback mobile `≥40px`).
  - **Stable Element ID (§8):** `<module>-<screen>-<element>[-<key>]` ASCII `kebab-case`; shared component dùng `hostId`/`titleId`/`inputId`/`buttonId`/`panelId` (cấm input tên `id`); cấm ID ngẫu nhiên/trùng.
  - **Static Cache & Viewport Matrix:** `index.html`/SPA fallback & `/modules/**` `no-cache`, root asset hash `immutable`, served == local; kiểm chứng ở `1440×1000`, `1366×768`, `840×700`, `390×844`, `911×433`; 0 file `.spec.ts`.

---

## 2. Bảng Ánh Xạ 1-1 BA → SA (`Master BA Operation → Screen & Button Map`)

> **Bắt buộc phủ 100% mọi `FLxx-Syy` trong `ANL-SXX-001`.** Không được bỏ sót thao tác nào; mọi thao tác không có nút bấm trực tiếp (ví dụ: sự kiện tự động từ module khác hoặc xử lý hệ thống) vẫn phải có dòng ánh xạ tới trạng thái/màn hình phản ánh kết quả.

| Mã thao tác BA (OP ID) | Tóm tắt thao tác BA | Màn hình / Drawer (`SCR ID`) | Route / Query URL | Mã hành động / Nút (`ACT ID`) | Nhãn nghiệp vụ & Vị trí nút | Stable Element `#id` | API / Event gọi | Desktop / Mobile & AC |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL01-S01` | `<Tóm tắt bước 1>` | `SCR-SXX-01` | `/apps/<module>/<path>` | `ACT-SXX-001` | `<Nhãn>` (`Menu / Header`) | `<module>-<screen>-btn-<action>` | `GET /api/v1/<module>/...` | Desktop & Mobile · `AC-01` |
| `FL01-S02` | `<Tóm tắt bước 2>` | `SCR-SXX-01` | `?drawer=<name>&id=<id>` | `ACT-SXX-002` | `<Lưu>` (`Drawer Footer`) | `<module>-<screen>-btn-save` | `POST /api/v1/<module>/...` | Desktop · `AC-02` |

---

## 3. Danh Mục Màn Hình, Route Canonical, Alias Matrix & Đồng Bộ URL

### 3.1. Danh mục màn hình (`SCR-SXX-NN`)

| Mã màn hình | Tên màn hình | Loại (Page / Nested / Split-View / Drawer / Mobile) | Route canonical & Query keys | Root ID (`hostId`) | Title key (`<h1>`) | Component `@shared/*` chính | Desktop | Mobile `390×844` |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :---: | :---: |
| `SCR-SXX-00` | `<App Shell / Tổng quan>` | Page | `/apps/<module>/home` | `<module>-home-root` | `<module>.home.title` | `app-page-header`, `app-tab-strip`, `app-skeleton-card` | Đầy đủ | Rút gọn `≥40px` |

### 3.2. Ma trận Entry Alias & Context Continuity

| Entry URL | Xử lý (`replaceUrl`) | History | Số request ban đầu | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| `/apps/<module>` | `replaceUrl` → `/apps/<module>/home` | 0 push thừa; Back đúng | 1 request overview scoped | Không vòng lặp |
| `/apps/<module>/` | `replaceUrl` → `/apps/<module>/home` | 0 push thừa | 1 request overview scoped | Bỏ trailing slash |
| `/apps/<module>/home/` | `replaceUrl` → `/apps/<module>/home` | 0 push thừa | 1 request overview scoped | Canonical |
| `/settings/apps/<module>` | Canonical (desktop) / alias theo host guard | Ổn định | 1 request settings scoped | Ghi rõ nếu host rewrite |

- **Context Continuity key:** `openerp.ctx.v1.<module>.<tenantId>.<userId>` — whitelist trường an toàn (ví dụ `branchId`, `period`, `activeTab`; cấm token/PII/tiền/lượng/search text).

---

## 4. Thiết Kế Chi Tiết Từng Màn Hình & Từng Nút Bấm (`Screen-by-Screen & Button-by-Button`)

*(Lặp lại đúng cấu trúc 4.x.1 → 4.x.4 cho MỖI `SCR-SXX-NN` trong Phần 3.1.)*

### 4.1. `SCR-SXX-01` — `<Tên Màn Hình>`

#### 4.1.1. Thông tin chung & Wireframe mật độ cao
- **Mục đích:** `<Người dùng làm được gì trên màn này>`
- **Route / Query URL:** `/apps/<module>/<path>?q=&status=&page=&size=&sort=&dir=&drawer=&id=`
- **Quyền truy cập:** `<module>:<resource>:read` (và quyền thao tác tương ứng ở bảng nút bấm bên dưới)
- **Phục vụ thao tác BA:** `FL01-S01`, `FL01-S02`
- **Header (`app-page-header`):** `<h1>` = `<module>.<screen>.title` (ID: `<module>-<screen>-title`); 1 `app-info-tooltip` nghiệp vụ = `<module>.<screen>.info` (không thêm subtitle trùng).

```text
+---------------------------------------------------------------------------------+
| [H1] <Tên màn hình> (i)              [Phụ: Xuất tệp]  [Chính: + Tạo mới]        |
+---------------------------------------------------------------------------------+
| [Tìm kiếm]  [Trạng thái v]  [Thời gian]              [Xóa lọc] [Cột]            |
+---------------------------------------------------------------------------------+
| Header cố định: Mã | Tên | Trạng thái | Ngày cập nhật | ...                     |
| Dòng dữ liệu (cuộn dọc trong khung bảng; chuột phải mở Context Menu)            |
+---------------------------------------------------------------------------------+
| Footer cố định: Tổng X bản ghi | 100/trang v | < 1 2 >                          |
+---------------------------------------------------------------------------------+
```

#### 4.1.2. Danh mục Trường dữ liệu / Cột bảng / Bộ lọc

| Nhóm (Filter / Column / Form) | Nhãn nghiệp vụ (`i18n` key) | Component `@shared/*` | Kiểu / Enum / Validation | Sort / Filter / Ẩn-hiện / Mặc định | Stable `#id` (`inputId` / `hostId`) |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Filter | `<module>.<screen>.filter.q` | `app-filter-field` + `app-sharp-input` | Chuỗi tìm kiếm (không lưu ctx) | Lọc URL `?q=` | `<module>-<screen>-filter-q` |
| Column | `<module>.<screen>.col.status` | `app-badge` | Enum qua `enum.<module>_status.*` | Sort ASC/DESC; hiện mặc định | `<module>-<screen>-col-status` |
| Form | `<module>.<screen>.field.name` | `app-sharp-input` | Bắt buộc, tối đa 200 ký tự | Lỗi inline dưới trường, 1 nơi | `<module>-<screen>-field-name` |

#### 4.1.3. Bảng Thiết Kế Chi Tiết Từng Nút Bấm, Context Menu & Hành Động (`Button & Action Catalog`)

| Mã hành động (`ACT ID`) | Ánh xạ BA (`OP ID`) | Vị trí | Nhãn i18n (`vi`) & Icon SVG (Zero-Emoji) | Token Style (`Color / Size / Shape`) | Stable Element `#id` (`buttonId`) | Điều kiện Hiện / Bật / Khóa (RBAC, Trạng thái, SoD) | Hành vi khi bấm → URL / API / Event → Phản hồi UI & Xử lý lỗi | Desktop vs Mobile |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `ACT-SXX-001` | `FL01-S01` | Header actions | `<Tạo mới>` (`plus`) | `PRIMARY / SM / SHARP` | `<module>-<screen>-btn-create` | Hiện khi có quyền `create`; ẩn nếu thiếu quyền | Cập nhật URL `?drawer=create` (replace/merge) → mở Drawer nhập liệu; lỗi module tắt → chặn `403` | Desktop `h-8`; Mobile icon+nhãn hoặc nút `≥40px` |
| `ACT-SXX-002` | `FL01-S02` | Drawer Footer (phải) | `<Lưu>` (`save`) | `PRIMARY / SM / SHARP` | `<module>-<screen>-btn-save` | Bật khi form hợp lệ và không đang gửi; khóa chống double-submit | Gọi `POST /api/v1/<module>/...` → 200: đóng drawer, reload bảng giữ filter/page, toast nghiệp vụ; 400: hiển thị lỗi inline đúng 1 nơi dưới trường lỗi | Desktop `h-8`; Mobile full-width `≥40px` |
| `ACT-SXX-003` | `FL01-S02` | Context Menu dòng | `<Xem chi tiết>` (`eye`) | Context Menu item | `<module>-<screen>-ctx-view` | Hiện khi có quyền `read` | Mở `?drawer=detail&id=<rowId>` | Desktop chuột phải; Mobile Action Sheet `...` `≥40px` |

#### 4.1.4. Trạng thái Giao diện & Responsive
- **Loading:** `app-skeleton-table` / `app-skeleton-card` (`#<module>-<screen>-loading`).
- **Empty:** thông báo nghiệp vụ + nút CTA tạo mới (nếu có quyền) (`#<module>-<screen>-empty`).
- **Error / Forbidden / Module Disabled:** banner lỗi theo `code` + nút thử lại (`#<module>-<screen>-error`); 403 hiển thị trạng thái không có quyền; module tắt hiển thị trạng thái ngừng kích hoạt (0 request dữ liệu).
- **Responsive:** `390×844` thu gọn bộ lọc mặc định (`?filters=1`), bảng `≥200px`, nút/control `≥40×40px`, `overflow=0`; `840×700` & `911×433` cuộn tới được trường và nút cuối phía trên footer.

---

## 5. Tổng Hợp Stable Element ID Inventory, Từ Điển i18n, Static Cache & Viewport Matrix

### 5.1. Tổng hợp quy tắc ID & từ điển `vi.json` / `en.json`
- Prefix module: `<module>-<screen>-<element>[-<key>]`. Không trùng ID trong cùng DOM; không dùng ID ngẫu nhiên; không đặt input tên `id` trên shared component.
- Bảng nhóm enum bắt buộc ánh xạ qua từ điển (cấm hiển thị mã enum thô, UUID hay boolean `true/false`).

### 5.2. Chính sách Static Cache & Kiểm Chứng `served == local`
| Tài nguyên | `Cache-Control` | Ghi chú |
| :--- | :--- | :--- |
| `/index.html`, SPA fallback/deep link | `no-cache` | Không cache dài để nhận build-token mới |
| Asset root có hash (`main-*.js`, ...) | `public, max-age=31536000, immutable` | Đổi hash mỗi bản build |
| `/modules/<module>/**` (không hash) | `no-cache` | `styles.css?v=<build-token>` khớp meta `openerp-build-token` |

### 5.3. Ma trận Viewport kiểm chứng
- Desktop: `1440×1000`, `1366×768`; Rail/Tablet: `840×700`; Mobile: `390×844`; Low viewport: `911×433`.

---

## 6. Checklist Cổng Review Điểm 2 (SA Screen & Button Gate)

- [ ] Bảng ánh xạ Phần 2 phủ **100%** mọi `FLxx-Syy` trong `ANL-SXX-001` (0 thiếu, 0 mồ côi).
- [ ] Mọi `SCR-SXX-NN` có đủ: Wireframe, bảng trường/cột/filter, **bảng nút bấm/context menu/hành động chi tiết** (`ACT-*`, `#id`, quyền/SoD, API, lỗi, Desktop/Mobile), và trạng thái Loading/Empty/Error/Responsive.
- [ ] 100% component dùng thật từ `@shared/components/index.ts`; 0 Modal popup thay thế được bằng Drawer/Split-View/Nested Route; 0 emoji Unicode; 0 từ kỹ thuật trong copy người dùng cuối.
- [ ] Đủ quy chuẩn Sprint 13/14 (1 `<h1>`, alignment 32±1px/≥40px, Context Continuity, URL state, static cache, viewport matrix).
- [ ] Sẵn sàng bàn giao để Chủ dự án review Điểm 2 trước khi tách `07_items/` và lập trình.

---

## 7. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái review |
| :--- | :--- | :--- | :--- |
| 0.1 | YYYY-MM-DD | Khởi tạo theo chuẩn SA_UI_DESIGN_TEMPLATE | `sdlc-architect` / Draft |
