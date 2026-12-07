# ADR-S19-004 — List State `@shared` và Payload `op:route-change` v2

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S19-004 / Architecture Decision Record / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Accepted (Self-reviewed, owner-directed) / 1.0 / 2026-12-06 |
| Owner / reviewer | `sdlc-architect` / Reviewer kỹ thuật + plugin owner chưa xác nhận |
| Đầu vào | [RAW-S19-001](../01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md) mục 2.6; [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md) US-S19-06/BR-S19-13,14; [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) AC-S19-20..21; baseline `e6be3e9d` |
| Đọc trước / đọc tiếp | [SOL-S19-001](./01_SOL-S19-001_platform_hardening_solution.md) / [DES-UI-S19-001](../06_designs/ui/01_DES-UI-S19-001_shared_list_state_route_change.md) |

> [!IMPORTANT]
> **Lịch sử 0.1 — Proposed, không phải quyết định đã duyệt.** Chờ `CONF-S19-001` được ký, Q14 (phạm vi Mobile) có câu trả lời và reviewer kỹ thuật chấp thuận. Nội dung là **Đề xuất**; hành vi cụ thể của plugin hiện có cần được kiểm chứng khi triển khai.

> Implementation baseline: [IMP-S19-001](./07_IMPLEMENTATION_BASELINE-S19-001.md)
> Bản 1.0 chuyển theo owner direction 2026-12-06; các mục "điều kiện chuyển Accepted"/"gate" bên dưới giữ làm lịch sử 0.1; reviewer độc lập vẫn Pending.

## 1. Bối cảnh

### 1.1. Hiện trạng

| Thành phần | Hiện trạng | Đường dẫn |
| :--- | :--- | :--- |
| List State | `PathListState` với `filter/sort/pageSize/page/id/mode`; `parsePathListState`, `buildPathListCommands`, `PathListStateService.bind/set/current/listKey` | `src/frontend/shared/utils/path-list-state.ts` |
| Encoding | 6 segment trên path + query `q`; `set()` dùng `replaceUrl: true` | Cùng file, khoảng dòng 39–84 |
| Độ phủ | 10 file Web + 1 plugin catalog; 0 file Mobile | `src/frontend/web/src/app/features/**`, `plugins/catalog/web/src/app/features/catalog/catalog-admin.component.ts` |
| `op:route-change` | Chỉ đọc `detail.path`; không có version/pluginKey/query/params | `src/frontend/shared/plugin-host/web-component-loader/web-component-loader.component.ts` khoảng dòng 127–132 |
| Host xử lý | `onRouteChange` ghép base `/settings/apps/<pluginKey>`, giữ query hiện tại nếu path không có `?`, `navigateByUrl(target, { replaceUrl: true })` | `src/frontend/web/src/app/features/apps/plugin-screen-host.component.ts` khoảng dòng 77–99 |
| SDK | Chưa có helper phát route-change chuẩn | `plugins/sdk` (không có API route-change) |

### 1.2. Vấn đề

- **Mobile không có List State**: mất trạng thái khi F5/Back; mỗi màn hình tự giữ `signal()` cục bộ.
- **Plugin thiếu metadata**: host không biết plugin nào phát, phiên bản payload, query/params; workaround dấu `?` do path và query bị trộn.
- **Back/Forward không đúng**: `replaceUrl: true` thay lịch sử, nên Back không quay lại trạng thái filter/page trước đó.
- **Không có validate**: plugin có thể phát path ngoài phạm vi, query không hợp lệ, hoặc payload không phiên bản.
- **Stable ID chưa đủ** cho control danh sách (xem DES-UI mục 7).

### 1.3. Ràng buộc

- **Quy định:** URL là nguồn sự thật cho tab/filter/sort/page/drawer/stepper/master-detail; cấm giữ thuần `signal()` cục bộ.
- **Quy định:** không tạo cơ chế list state thứ hai; không thêm thư viện UI/test frontend.
- **Quy định:** stable ID `<plugin|module>-<screen>-<element>[-<key>]`.
- **Ràng buộc tương thích:** 10 màn hình Web đang dùng encoding path; plugin đang gửi `{ path }`; không được phá ngay.

## 2. Quyết định

### 2.1. Mở rộng `PathListStateService` hiện có

Không tạo service mới. Bổ sung vào `src/frontend/shared/utils/path-list-state.ts`:

```ts
export interface ListState extends PathListState {
  q: string;                 // từ khóa tìm kiếm
  tab: string | null;
  drawer: string | null;     // vd: 'new', 'detail'
  step: number | null;
  columns: string[] | null;  // cột hiển thị; null = mặc định
  columnOrder: string[] | null;
}

export type ListStateEncoding = 'path' | 'query';

export interface ListStateOptions {
  encoding?: ListStateEncoding;   // mặc định 'path' cho Web hiện hữu
  history?: 'push' | 'replace';   // mặc định 'push' cho hành động rời rạc
  defaults?: Partial<ListState>;
}
```

- `PathListState` giữ nguyên để không phá 10 màn hình Web; `ListState` mở rộng nó.
- `parsePathListState` giữ hành vi cũ; thêm `parseListState(params, query, options)` chuẩn hóa cả hai encoding.
- `PathListStateService.bind/set` nhận `options`; `set` trả `Promise<boolean>` và mặc định `push` cho hành động rời rạc (page, sort, tab, drawer, step, pageSize, filter chip), `replace` cho chuẩn hóa URL/khôi phục mặc định và cho ô tìm kiếm sau debounce.
- Lý do đổi `replaceUrl`: AC-20 yêu cầu Back/Forward giữ trạng thái; `replaceUrl: true` hiện tại làm Back nhảy khỏi màn hình.

### 2.2. Canonical URL keys

| Trường | Key URL | Kiểu | Mặc định | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| `filter` | `filter` | string | `all` | Segment 1 (encoding path) |
| `sort` | `sort` | string | `-` | `-` = none; `<field>` = ASC; `-<field>` = DESC |
| `pageSize` | `pageSize` | int > 0 | 20 | Segment 3; API map sang `size` |
| `page` | `page` | int ≥ 1 | 1 | Segment 4; API map sang `page - 1` (0-based) |
| `id` | `id` | string \| null | null | Segment 5; `-` = không chọn |
| `mode` | `mode` | string | `list` | Segment 6; `list`, `card`, `compact` |
| `q` | `q` | string | `''` | Query; debounce trước khi ghi |
| `tab` | `tab` | string \| null | null | Query |
| `drawer` | `drawer` | string \| null | null | Query; stacked drawer dùng `<parent>.<child>` |
| `step` | `step` | int \| null | null | Query |
| `columns` | `cols` | CSV | null | Chỉ mirror khi màn hình cần chia sẻ layout; mặc định lưu localStorage |
| `columnOrder` | `colOrder` | CSV | null | Như trên |

- `page` trên URL là 1-based; API chuẩn dùng `page` 0-based — chuyển đổi tại service, không đổi API.
- `size` (API) và `pageSize` (URL) là hai tên cho cùng khái niệm; ghi rõ trong code để tránh nhầm.
- Không đưa dữ liệu nhạy cảm/PII vào URL; `q` chỉ chứa từ khóa người dùng nhập.

### 2.3. Hai encoding, một hợp đồng

| Encoding | Dùng cho | Ví dụ |
| :--- | :--- | :--- |
| `path` | 10 màn hình Web hiện hữu (giữ nguyên URL) | `/platform/tenants/all/-/20/1/-/list?q=acme` |
| `query` | Mobile, plugin, màn hình mới | `/settings/roles?filter=all&sort=-&pageSize=20&page=1&mode=list&q=admin` |

- Cùng một model `ListState`, cùng parse/validate/default; chỉ khác serializer.
- `columns`/`columnOrder` mặc định lưu `localStorage` theo `screenId` (theo UI/UX 7.1), không bắt buộc lên URL; nếu màn hình cần chia sẻ layout thì mirror `cols`/`colOrder`.
- `screenId` là prefix ID ổn định của màn hình (xem Mục 2.6).

### 2.4. `op:route-change` v2

Payload đề xuất:

```ts
export interface PluginRouteChangeV2 {
  version: 2;
  pluginKey: string;
  path: string;                                  // bắt đầu '/', không chứa '?', không scheme
  query?: Record<string, string | number | boolean | null>;
  params?: Record<string, string>;               // reserved cho route param
  source?: 'web-component' | 'module-federation' | 'sdk';
  history?: 'push' | 'replace';                  // mặc định 'push'
}
```

- `version`: bắt buộc với v2; vắng mặt được hiểu là v1.
- `pluginKey`: host đối chiếu với plugin đang mount; lệch → từ chối.
- `path`: tách khỏi `query` để hết workaround dấu `?`.
- `query`: undefined = giữ query hiện tại (tương thích v1); có mặt (kể cả `{}`) = thay thế query.
- `params`: reserved; host hiện dùng wildcard route nên **chưa substitute** trong Tranh 1; validate và giữ trong event nội bộ. Ghi rõ để plugin không phụ thuộc.
- `source`: giúp log/metric và chọn adapter; không dùng để quyết định bảo mật.
- `history`: cho phép plugin chọn push/replace; mặc định push để Back/Forward hoạt động.

### 2.5. Host validate/allowlist và tương thích v1

Thứ tự xử lý tại host:

1. Đọc `detail`; nếu không phải object → bỏ qua, log.
2. `version` vắng mặt hoặc `1`: coi là v1, đọc `path` (có thể chứa `?`), tách path/query, `pluginKey` lấy từ host, `source` suy ra từ loader.
3. `version === 2`: validate theo Mục 2.4.
4. `version > 2`: từ chối, phát mã `PLUGIN_ROUTE_PAYLOAD_UNSUPPORTED`, không điều hướng.
5. `pluginKey` khác plugin đang mount → `PLUGIN_ROUTE_PLUGIN_MISMATCH`.
6. `path` không hợp lệ → `PLUGIN_ROUTE_PATH_FORBIDDEN`.
7. `query` không hợp lệ → `PLUGIN_ROUTE_PAYLOAD_INVALID`.
8. Ghép URL: base `/settings/apps/<pluginKey>` + path + query; `navigateByUrl(target, { replaceUrl: history !== 'push' })`.
9. Nếu URL không đổi → no-op.

Quy tắc validate:

| Trường | Quy tắc | Vi phạm |
| :--- | :--- | :--- |
| `path` | Bắt đầu `/`; không `//`, `\`, `://`, `..`; không ký tự điều khiển; ≤ 512 ký tự; không `javascript:`/`data:` | `PLUGIN_ROUTE_PATH_FORBIDDEN` |
| `query` | ≤ 32 key; key `^[a-z][a-z0-9_]{0,63}$`; value string/number/boolean/null; tổng query string ≤ 2048 ký tự; `null` bị bỏ | `PLUGIN_ROUTE_PAYLOAD_INVALID` |
| `params` | key `^[a-z][a-zA-Z0-9_]{0,63}$`; value string ≤ 256; ≤ 16 key | `PLUGIN_ROUTE_PAYLOAD_INVALID` |
| `pluginKey` | Khớp plugin đang mount | `PLUGIN_ROUTE_PLUGIN_MISMATCH` |
| `version` | 1 hoặc 2 | `PLUGIN_ROUTE_PAYLOAD_UNSUPPORTED` |

Allowlist: path phải nằm trong phạm vi plugin (không thoát base); plugin không được phát điều hướng sang app Core khác qua `op:route-change` — việc đó thuộc `op:navigate` và vẫn giữ hành vi hiện tại. Ghi rõ để tránh lạm dụng.

### 2.6. Plugin adapter/SDK và stable ID

- Cung cấp helper trong SDK/plugin host (TypeScript) để phát v2 đúng schema, ví dụ `emitRouteChange(hostElement, { path, query, params, history })`; helper tự điền `version`, `pluginKey`, `source`.
- Helper không bắt buộc plugin nâng cấp ngay; plugin cũ phát `{ path }` vẫn chạy.
- Stable ID cho control danh sách theo khuôn mẫu; chi tiết inventory tại [DES-UI-S19-001](../06_designs/ui/01_DES-UI-S19-001_shared_list_state_route_change.md) mục 7. Tóm tắt:
  - `<scope>-screen`, `<scope>-table`, `<scope>-row-<id>`, `<scope>-col-<key>`;
  - `<scope>-filter-<key>`, `<scope>-search`, `<scope>-sort-<key>`;
  - `<scope>-pagination`, `<scope>-page-size`, `<scope>-page-<n>`;
  - `<scope>-drawer`, `<scope>-drawer-<id>-save`, `<scope>-context-menu-<action>`;
  - `<scope>-empty`, `<scope>-skeleton`, `<scope>-error`, `<scope>-toast`.
- Shared component nhận id chuyên biệt (`inputId`, `buttonId`, `panelId`, `paginationId`, `tableId`) và forward đúng một phần tử native; không khai báo input tên `id`.

### 2.7. Deprecation v1

- v1 được chấp nhận trong toàn bộ Tranche 1 và 2; log WARN một lần mỗi plugin khi gặp v1.
- Chỉ bỏ v1 sau khi: tất cả plugin trong repo phát v2, có test hồi quy, và PM/Chủ dự án xác nhận. Không đặt mốc thời gian khi chưa có dữ liệu.

## 3. Phương án đã cân nhắc

| Phương án | Mô tả | Ưu điểm | Nhược điểm | Kết luận |
| :--- | :--- | :--- | :--- | :--- |
| **A. Mở rộng service hiện có + hai encoding + v2 tương thích** | Như Mục 2 | Không phá Web/plugin; một model; test được | Phải duy trì hai serializer; thay đổi history mặc định | **Chọn** |
| B. Giữ payload cũ `{ path }` | Không đổi | Không rủi ro | Không có version/query/params; workaround `?` tiếp tục; không đạt AC-21 | Loại |
| C. v2-only, bỏ v1 | Phá plugin cũ ngay | Sạch | Plugin đang chạy hỏng; không có cửa sổ chuyển tiếp | Loại |
| D. State cục bộ (`signal`) | Mỗi màn hình tự giữ | Nhanh | Mất F5/Back; trái Route-Driven State; trùng lặp | Loại |
| E. Query-only cho mọi màn hình | Đổi 10 màn hình Web | Một encoding | Phá URL hiện hữu/SEO/bookmark; rủi ro hồi quy cao | Loại cho Tranche 1 |

## 4. Hệ quả

### 4.1. Tương thích

- Web: URL path giữ nguyên; hành vi history đổi từ replace sang push cho hành động rời rạc — cần QA hồi quy 10 màn hình.
- Mobile: dùng encoding query; chưa có màn hình nào dùng, nên không phá hiện trạng.
- Plugin: v1 vẫn chạy; host có thêm validate nên một số payload lỗi trước đây "may mắn chạy" sẽ bị chặn — cần test plugin hiện có.

### 4.2. Cửa sổ tương thích và rollback

| Thay đổi | Cửa sổ | Rollback |
| :--- | :--- | :--- |
| History push thay replace | Toàn Tranche 1, có QA hồi quy | Cờ `history: 'replace'` toàn cục |
| route-change v2 | Chấp nhận v1 đến hết Tranche 2 | Host bỏ nhánh v2, quay lại đọc `path` |
| Validate payload | Bật sau khi test plugin hiện có | Tắt validate nghiêm ngặt, giữ log |
| Stable ID | Tăng dần theo màn hình | Giữ ID cũ trong một sprint nếu QA cần |

### 4.3. Kiểm thử

- Browser QA Desktop ≥1280px và Mobile 390x844px; 0 `console.error`.
- F5, Back, Forward trên Web và Mobile: filter/sort/page/tab/drawer/step khôi phục đúng.
- Plugin: phát v1, v2, payload lỗi, plugin mismatch; kiểm host không điều hướng sai.
- Không viết `.spec.ts`; dùng Playwright/QA browser theo luồng (Tranche 3 có Playwright; Tranche 1 QA thủ công có ảnh trong TR).

## 5. Verification và truy vết AC

| AC | Kịch bản kiểm | Kỳ vọng |
| :--- | :--- | :--- |
| AC-S19-20 | Web + Mobile: đổi filter/sort/page/tab/drawer; F5/Back/Forward | URL là nguồn sự thật; trạng thái khôi phục; 0 `console.error` |
| AC-S19-20 (Mobile) | Màn hình đại diện Mobile (đề xuất `settings/roles`, chờ Q14) | Dùng cùng service; không tràn ngang; touch ≥ 40px |
| AC-S19-21 | Plugin phát v1 `{path}`, v2 đủ trường, path lạ, plugin mismatch, version > 2 | v1 chấp nhận; v2 validate; path lạ/mismatch bị chặn có mã lỗi; không điều hướng ngoài phạm vi |
| AC-S19-21 (query) | Plugin phát query và path có `?` | Path/query tách đúng; không còn workaround `?` |

## 6. Điều kiện chuyển Accepted

1. `CONF-S19-001` được ký; Q14 trả lời phạm vi Mobile.
2. Reviewer kỹ thuật và plugin owner chấp thuận schema v2 + hành vi `query` undefined/có mặt.
3. QA hồi quy 10 màn hình Web với history push; plugin hiện có chạy v1 không lỗi.

## 7. Tham chiếu

- [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) mục 3 (Route-Driven State) và mục 8 (Stable Element ID).
- [DES-UI-S19-001](../06_designs/ui/01_DES-UI-S19-001_shared_list_state_route_change.md).
- [BENCH-S19-001](../03_benchmarks/01_BENCH-S19-001_platform_hardening_benchmarks.md) mục 3.7 (Playwright/selector).

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Khởi tạo ADR Proposed: mở rộng List State, hai encoding, route-change v2 + tương thích v1, stable ID | `sdlc-architect` soạn; chưa review độc lập; chưa Accepted |
| 1.0 | 2026-12-06 | Chuyển sang Accepted (Self-reviewed, owner-directed) theo owner direction 2026-12-06; tham chiếu IMP-S19-001; reviewer độc lập/QA vẫn Pending | `sdlc-architect` self-review; không phải chữ ký khách hàng |
