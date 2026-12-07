# Thiết Kế UI — List State `@shared`, `op:route-change` v2 và Stable ID

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-UI-S19-001 / Design (UI) / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Implementation Baseline (Self-reviewed) / 1.0 / 2026-12-06 |
| Owner / reviewer | `sdlc-architect` / Reviewer kỹ thuật + QA chưa review; phụ thuộc `CONF-S19-001`, Q14 |
| Đầu vào | [ADR-S19-004](../../05_solutions/06_ADR-S19-004_shared_list_state_route_change.md); [CONF-S19-001](../../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) AC-S19-20..21; [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md) mục 3, 7, 8; baseline `e6be3e9d` |
| Đọc trước / đọc tiếp | [ADR-S19-004](../../05_solutions/06_ADR-S19-004_shared_list_state_route_change.md) / [DES-ARCH-S19-001](../architecture/01_DES-ARCH-S19-001_tranche_1_runtime_and_dataflow.md) · [DES-API-S19-001](../api/01_DES-API-S19-001_error_code_enum_contract.md) |

> [!IMPORTANT]
> **Lịch sử 0.1 — Draft (Provisional), không phải Design ready.** `CONF-S19-001` chưa được ký; Q14 (phạm vi Mobile) chưa trả lời. Tài liệu không dùng để mở code. Hành vi `replaceUrl: true` hiện tại sẽ đổi thành push cho hành động rời rạc — cần QA hồi quy 10 màn hình Web.

> Implementation baseline: [IMP-S19-001](../../05_solutions/07_IMPLEMENTATION_BASELINE-S19-001.md)
> Bản 1.0 chuyển theo owner direction 2026-12-06; các mục "điều kiện chuyển Accepted"/"gate" bên dưới giữ làm lịch sử 0.1; reviewer độc lập vẫn Pending.

> [!NOTE]
> Nhãn: **Đã triển khai** = có tại baseline; **Đề xuất** = chưa có; **Chưa kiểm chứng** = cần QA/đo. Mọi ID trong tài liệu là ví dụ theo khuôn mẫu, không phải ID đã có trong source.

## 1. Mục đích và phạm vi

Chốt:

1. Model `ListState` dùng chung và canonical URL keys;
2. Serialize/parse/default/validate; URL là nguồn sự thật;
3. Ma trận áp dụng Web/Mobile/plugin;
4. Payload `op:route-change` v2, validate/allowlist, tương thích v1;
5. Inventory stable ID cho màn hình danh sách;
6. Trạng thái loading/empty/error và tiêu chí Desktop/Mobile;
7. Cách QA kiểm chứng (browser, không `.spec.ts`).

Ngoài phạm vi: thiết kế lại giao diện nghiệp vụ; thêm component mới ngoài `@shared`; thay đổi API phân trang.

## 2. Model `ListState`

### 2.1. Interface

```ts
export type ListStateEncoding = 'path' | 'query';

export interface ListState {
  filter: string;                 // 'all' mặc định
  sort: string;                   // '-' | '<field>' | '-<field>'
  pageSize: number;               // > 0, mặc định 20
  page: number;                   // >= 1 (URL 1-based)
  id: string | null;              // bản ghi đang chọn; null nếu không
  mode: string;                   // 'list' mặc định
  q: string;                      // từ khóa; '' mặc định
  tab: string | null;
  drawer: string | null;          // 'new' | 'detail' | '<parent>.<child>'
  step: number | null;            // >= 1
  columns: string[] | null;       // cột hiển thị; null = mặc định
  columnOrder: string[] | null;   // thứ tự cột; null = mặc định
}
```

- Kế thừa `PathListState` hiện có (6 trường đầu) để không phá 10 màn hình Web.
- `columns`/`columnOrder` nằm trong model nhưng **mặc định lưu `localStorage`** theo `screenId` (UI/UX 7.1); chỉ mirror lên URL khi màn hình cần chia sẻ layout.
- Không đưa PII/nội dung tài liệu vào URL.

### 2.2. Canonical URL keys

| Trường | Key | Kiểu | Mặc định | Validate | Ghi chú |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `filter` | `filter` | string | `all` | `^[a-zA-Z0-9_-]{1,64}$` | Segment 1 (path) |
| `sort` | `sort` | string | `-` | `^-?[a-zA-Z0-9_.]{1,64}$` | `-` none; `field` ASC; `-field` DESC |
| `pageSize` | `pageSize` | int | 20 | 1..200 | Segment 3; API map `size` |
| `page` | `page` | int | 1 | >= 1 | Segment 4; API map `page - 1` |
| `id` | `id` | string | null | `^[a-zA-Z0-9_-]{1,64}$` hoặc UUID | Segment 5; `-` = null |
| `mode` | `mode` | string | `list` | `list|card|compact` | Segment 6 |
| `q` | `q` | string | `''` | <= 120 ký tự | Query; debounce 250–400ms |
| `tab` | `tab` | string | null | `^[a-z0-9_-]{1,32}$` | Query |
| `drawer` | `drawer` | string | null | `^[a-z0-9_.-]{1,64}$` | Query |
| `step` | `step` | int | null | 1..20 | Query |
| `columns` | `cols` | CSV | null | mỗi key `^[a-z0-9_]{1,32}$` | Chỉ khi mirror |
| `columnOrder` | `colOrder` | CSV | null | như trên | Chỉ khi mirror |

- `pageSize` (URL) ≠ `size` (API): service chuyển đổi; không đổi API.
- `page` URL 1-based, API 0-based: chuyển đổi tại service.
- Sort grammar dùng dấu `-` đã có trong default hiện tại; không thêm key `sort_dir`.

### 2.3. Serialize/parse/default

| Hàm | Trách nhiệm |
| :--- | :--- |
| `parseListState(params, query, options)` | Chuẩn hóa, áp default, bỏ giá trị sai; không throw |
| `buildListStateCommands(basePath, state, options)` | Sinh commands cho encoding `path` |
| `buildListStateQuery(state, options)` | Sinh query params cho encoding `query` |
| `PathListStateService.bind(basePath, apply, options)` | Subscribe route + query; gọi `apply(state, q)` |
| `PathListStateService.set(patch, options)` | Cập nhật URL với `push`/`replace` theo `options.history` |
| `PathListStateService.current()` | Đọc state từ snapshot (dùng cho action không subscribe) |
| `listKey(state)` | Khóa cache/refetch; giữ tương thích hiện tại |

Quy tắc:

- Giá trị thiếu/sai → default, **không** `console.error`, không throw.
- `page < 1` → 1; `pageSize` ngoài 1..200 → 20; `id = '-'` → null; `step` sai → null.
- `q` trim; rỗng → bỏ khỏi URL.
- Khi parse URL có tham số lạ: giữ nguyên (không xóa) để không phá plugin khác; chỉ chuẩn hóa khi `set`.
- `history` mặc định `push` cho hành động rời rạc (page, sort, tab, drawer, step, pageSize, filter chip); `replace` cho chuẩn hóa URL và search debounce.

### 2.4. URL là nguồn sự thật

```mermaid
flowchart LR
    A["User action"] --> B["PathListStateService.set()"]
    B --> C["Router (push/replace)"]
    C --> D["URL"]
    D --> E["bind() → parseListState()"]
    E --> F["Component apply(state)"]
    F --> G["API + render"]
    H["F5 / Back / Forward"] --> D
```

- Không giữ filter/sort/page/tab/drawer/step thuần trong `signal()` cục bộ.
- State phụ (selection tạm, hover) được phép cục bộ; state điều hướng thì không.

## 3. Ma trận áp dụng

| Khu vực | Hiện trạng (Đã kiểm chứng) | Việc làm Tranche 1 |
| :--- | :--- | :--- |
| Web — 10 màn hình | Dùng `PathListStateService`, encoding path, `replaceUrl: true` | Giữ encoding; đổi history push/replace theo hành động; bổ sung sort/page URL sync; thêm stable ID |
| Web — màn hình chưa dùng | Có thể đang giữ `signal()` cục bộ | Chuyển sang service nếu thuộc luồng AC; không mở rộng ngoài phạm vi |
| Plugin catalog | Dùng `PathListStateService` | Giữ; thêm stable ID; dùng route-change v2 khi phát route |
| Mobile | 0 file dùng List State | Áp dụng encoding query cho **1 màn hình đại diện** (đề xuất `settings/roles`), chờ Q14 |
| Shared components | `table` (`tableId`), `pagination` (`paginationId`), `filter-strip` (`idPrefix`), `context-menu`/`tab-strip` chưa có id input | Bổ sung `buttonId`/`panelId`/`hostId` theo REFACTOR-3; không đổi tên input hiện có |

- Không tạo service thứ hai; không copy logic parse sang Mobile/plugin.
- Màn hình Mobile đại diện phải có filter/search + page + drawer (nếu có) để chứng minh F5/Back/Forward.

## 4. Hành vi kỳ vọng theo tương tác

| Tương tác | URL thay đổi | History | Ghi chú |
| :--- | :--- | :--- | :--- |
| Đổi filter chip | `filter`, reset `page=1`, `id=null` | push | Mỗi lần chọn là một bước |
| Gõ search | `q` (debounce) | replace | Tránh mỗi ký tự một history |
| Đổi sort | `sort` | push | |
| Đổi page | `page` | push | Back quay lại trang trước |
| Đổi pageSize | `pageSize`, reset `page=1` | push | |
| Mở drawer | `drawer` | push | Đóng drawer = bỏ `drawer` (push hoặc replace theo UX) |
| Stacked drawer | `drawer=parent.child` | push | Mỗi tầng một bước |
| Đổi tab | `tab` | push | |
| Stepper | `step` | push | |
| F5 | Không đổi | — | Khôi phục đúng state |
| Back/Forward | Theo history | — | Khôi phục đúng state, không refetch sai |

## 5. `op:route-change` v2

### 5.1. Payload

```ts
export interface PluginRouteChangeV2 {
  version: 2;
  pluginKey: string;
  path: string;
  query?: Record<string, string | number | boolean | null>;
  params?: Record<string, string>;
  source?: 'web-component' | 'module-federation' | 'sdk';
  history?: 'push' | 'replace';
}
```

| Trường | Bắt buộc | Ý nghĩa | Ghi chú |
| :--- | :--- | :--- | :--- |
| `version` | Có (v2) | Phiên bản payload | Vắng mặt = v1 |
| `pluginKey` | Có | Plugin phát route | Host đối chiếu |
| `path` | Có | Đường dẫn trong plugin | Bắt đầu `/`, không `?` |
| `query` | Không | Query của plugin | Undefined = giữ query hiện tại; có mặt = thay thế |
| `params` | Không | Route params | Reserved; host chưa substitute trong Tranche 1 |
| `source` | Không | Nguồn phát | Log/metric |
| `history` | Không | `push`/`replace` | Mặc định `push` |

### 5.2. Sequence host/plugin

```mermaid
sequenceDiagram
    participant PL as Plugin UI
    participant L as Loader (WC/MF)
    participant H as PluginScreenHost
    participant R as Router

    PL->>L: op:route-change {version:2, pluginKey, path, query}
    L->>H: routeChange(payload)
    H->>H: validate version → pluginKey → path → query/params
    alt Hợp lệ
        H->>R: navigateByUrl(base + path + query, history)
        R-->>PL: route input cập nhật
    else Không hợp lệ
        H->>H: mã lỗi i18n, không điều hướng
    end
```

### 5.3. Validate/allowlist

| Kiểm tra | Quy tắc | Mã lỗi |
| :--- | :--- | :--- |
| `version` | 1 hoặc 2 | `PLUGIN_ROUTE_PAYLOAD_UNSUPPORTED` |
| `pluginKey` | Khớp plugin đang mount | `PLUGIN_ROUTE_PLUGIN_MISMATCH` |
| `path` | Bắt đầu `/`; không `//`, `\`, `..`, `://`, ký tự điều khiển; <= 512; không `javascript:`/`data:` | `PLUGIN_ROUTE_PATH_FORBIDDEN` |
| `query` | <= 32 key; key `^[a-z][a-z0-9_]{0,63}$`; value string/number/boolean/null; query string <= 2048 | `PLUGIN_ROUTE_PAYLOAD_INVALID` |
| `params` | <= 16 key; key `^[a-z][a-zA-Z0-9_]{0,63}$`; value <= 256 | `PLUGIN_ROUTE_PAYLOAD_INVALID` |
| `history` | `push`/`replace` | Mặc định `push` |

- Path phải nằm trong phạm vi plugin; `op:route-change` không dùng để điều hướng sang app Core khác (việc đó thuộc `op:navigate`, giữ nguyên hành vi hiện tại).
- Payload lỗi: không điều hướng, hiển thị toast i18n (nếu phù hợp), log có `pluginKey` (không PII).

### 5.4. Tương thích v1 và deprecation

```ts
// v1
element.dispatchEvent(new CustomEvent('op:route-change', { detail: { path: '/orders?status=new' } }));
```

- v1: đọc `path`, tách `?` thành query; `pluginKey` lấy từ host; `source` suy ra từ loader.
- v2: ưu tiên; nếu `query` undefined, giữ query hiện tại như v1.
- Log WARN một lần mỗi plugin khi gặp v1; chỉ bỏ v1 sau khi tất cả plugin phát v2 và có xác nhận PM (không đặt mốc thời gian khi chưa có dữ liệu).
- Không đổi `op:navigate` trong Tranche 1; ghi nhận là điểm mở.

## 6. Stable ID

### 6.1. Khuôn mẫu

`<plugin|module>-<screen>-<element>[-<key>]`, ASCII `kebab-case`, bắt đầu bằng chữ cái; key là khóa nghiệp vụ (UUID/code) hoặc vai trò (`save`, `create`).

### 6.2. Inventory mẫu cho màn hình danh sách

Ví dụ scope `platform-tenant-list` (module `platform`, screen `tenant-list`):

| Thành phần | ID | Ghi chú |
| :--- | :--- | :--- |
| Root màn hình | `platform-tenant-list-screen` | `id` tĩnh trên host |
| Toolbar | `platform-tenant-list-toolbar` | |
| Nút tạo | `platform-tenant-list-btn-create` | `buttonId` |
| Ô tìm kiếm | `platform-tenant-list-search` | `inputId` |
| Filter trạng thái | `platform-tenant-list-filter-status` | `inputId`/`buttonId` |
| Chip filter | `platform-tenant-list-filter-chip-<key>` | |
| Bảng | `platform-tenant-list-table` | `tableId`; header cell `platform-tenant-list-col-<key>` |
| Dòng | `platform-tenant-list-row-<id>` | Khóa nghiệp vụ, không index |
| Sort header | `platform-tenant-list-sort-<key>` | |
| Phân trang | `platform-tenant-list-pagination` | `paginationId` |
| Số dòng/trang | `platform-tenant-list-page-size` | `inputId` |
| Trang trước/sau | `platform-tenant-list-page-prev` / `-page-next` | |
| Nút cột | `platform-tenant-list-columns-btn` | `buttonId` |
| Panel cột | `platform-tenant-list-columns-panel` | `panelId` |
| Drawer | `platform-tenant-list-drawer` | `panelId` |
| Drawer theo bản ghi | `platform-tenant-list-drawer-<id>` | Stacked |
| Nút lưu drawer | `platform-tenant-list-drawer-<id>-save` | `buttonId` |
| Context menu | `platform-tenant-list-context-menu` | `panelId` |
| Item context menu | `platform-tenant-list-context-menu-edit`… | `buttonId` |
| Empty | `platform-tenant-list-empty` | |
| Skeleton | `platform-tenant-list-skeleton` | |
| Error | `platform-tenant-list-error` | |
| Toast | `platform-tenant-list-toast` | |
| Menu Mobile | `platform-tenant-list-mobile-menu` | Touch >= 40px |

- Component dùng chung nhận `inputId`/`buttonId`/`panelId`/`paginationId`/`tableId`/`hostId`; **cấm** input tên `id`.
- Không dùng text hiển thị/class/index mảng làm selector.
- ID không đổi khi đổi ngôn ngữ/theme/filter/sort/page.

### 6.3. Liên kết TASK-552/REFACTOR-3

- `TASK-552` (Sprint 16 backlog) theo dõi stable ID shared UI; `REFACTOR-3` kế thừa và hoàn thiện, **không tái sử dụng ID**.
- Tranche 1 chỉ yêu cầu ID cho phần tử thuộc luồng AC-20/21; retrofit toàn bộ component thuộc REFACTOR-3/Tranche 2.

## 7. Trạng thái UI và i18n

| Trạng thái | Hiển thị | Key i18n (ví dụ) | Ghi chú |
| :--- | :--- | :--- | :--- |
| Loading | Skeleton/bảng mờ | `COMMON_LOADING` | Không nhảy layout |
| Empty — không có dữ liệu | Empty state | `COMMON_NO_DATA` | Phân biệt với không khớp filter |
| Empty — không khớp filter | Empty + nút xóa filter | `COMMON_NO_RESULTS` (đề xuất) | Không dùng `COMMON_NO_DATA` |
| Error | Thông báo + retry | `COMMON_ERROR_GENERIC` (đề xuất), `COMMON_RETRY` | Giữ filter hiện tại |
| Route payload lỗi | Toast | `PLUGIN_ROUTE_PAYLOAD_INVALID`… | Không điều hướng |
| Thiếu tenant context | Toast/redirect | `TENANT_CONTEXT_REQUIRED`… | Theo luồng auth |

- 100% nhãn/placeholder/tooltip/`aria-label` qua i18n; Zero-Emoji; icon SVG độc lập.
- Không banner/subtitle mô tả dài; dùng icon + tooltip.
- Enum trạng thái hiển thị qua key `enum.*` (không hiển thị text thô).

## 8. Tiêu chí Desktop và Mobile

| Tiêu chí | Desktop | Mobile |
| :--- | :--- | :--- |
| Viewport | >= 1280px | 390x844px (Ionic emulation) |
| Tràn ngang | Không | `overflow = 0` |
| Touch target | — | >= 40px |
| Safe area | — | Có padding |
| Table | Sticky header/footer, scroll trong content | Cuộn ngang có kiểm soát hoặc card list |
| Context menu | Chuột phải đầy đủ | Nút menu >= 40px thay thế |
| Console | 0 `console.error` | 0 `console.error` |
| Drawer | Stacked, route-driven | Full-screen/route-driven, đóng được |
| i18n | 100% | 100% |

## 9. Cách QA kiểm chứng

- Browser QA thủ công (Tranche 1) và Playwright (Tranche 3) theo **luồng nghiệp vụ end-to-end**, không kiểm chức năng rời rạc.
- Luồng tối thiểu: mở màn hình → lọc/sort → đổi page/pageSize → mở drawer → nhập → submit → toast/row mới → F5 → Back → Forward.
- Chọn phần tử bằng `#id`; ghi selector vào TR.
- Ảnh nghiệm thu nhúng trong `TR-S19-001` (chưa tạo); không tạo TR thứ hai.
- **Không** viết `.spec.ts`; không thêm thư viện test frontend.
- Báo cáo lỗi theo BUG với severity: thiếu ID chặn luồng chính = High.

## 10. Truy vết AC

| AC | Mục thiết kế | Cách kiểm |
| :--- | :--- | :--- |
| AC-S19-20 | Mục 2–4, 8–9 | Browser Desktop + Mobile: URL sync, F5/Back/Forward, 0 `console.error` |
| AC-S19-21 | Mục 5 | Plugin phát v1/v2/lỗi; host validate; không điều hướng sai |

## 11. Điểm mở

| Mã | Điểm mở | Điều kiện chốt |
| :--- | :--- | :--- |
| O1 | Màn hình Mobile đại diện | Q14 |
| O2 | `params` có được host substitute trong Tranche 1 không | Đề xuất: chưa; xác nhận plugin owner |
| O3 | Có mirror `cols`/`colOrder` lên URL không | Theo màn hình; mặc định localStorage |
| O4 | Bỏ v1 khi nào | Sau khi tất cả plugin phát v2 + PM xác nhận |
| O5 | Danh sách component ưu tiên `#id` | REFACTOR-3 + QA |

## 12. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Khởi tạo thiết kế UI: ListState, URL keys, ma trận áp dụng, route-change v2, stable ID, trạng thái, Desktop/Mobile | `sdlc-architect` soạn từ ADR-004/ui_ux_standards; chưa review độc lập; gate Pending |
| 1.0 | 2026-12-06 | Chuyển sang Implementation Baseline (Self-reviewed) theo owner direction 2026-12-06; tham chiếu IMP-S19-001; reviewer độc lập/QA vẫn Pending | `sdlc-architect` self-review; không phải chữ ký khách hàng |
