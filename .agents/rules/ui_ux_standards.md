# Quy Chuẩn Thiết Kế UI/UX ERP (High-Density, Sharp & Anti-Modal)

## 1. Mật Độ Thông Tin Cao (High-Density & Compact Design)
- **Typography nhỏ gọn**:
  - Font chữ chuẩn cho nội dung bảng và form: `text-xs` (12px) hoặc `text-sm` (13px).
  - Tiêu đề nhóm / Section headers: `text-sm font-semibold uppercase tracking-wider`.
- **Khoảng cách & Lề thu gọn (Tight Spacing)**:
  - Sử dụng padding và margin nhỏ: `p-1`, `p-1.5`, `p-2`, `gap-1`, `space-y-1.5`.
  - Hạn chế tối đa các khoảng trắng dư thừa (empty whitespace).
  - **Màn xem chi tiết/drawer chi tiết**: label và giá trị phải tách biệt rõ ràng theo chuẩn dùng chung (tối thiểu `gap-2`/`12px` hoặc grid label–value có chiều rộng cột cố định); cấm để label dính sát giá trị kiểu `gap-0.5` hoặc `label: value` một dấu cách; giá trị dài phải wrap/tooltip, không tràn ngang trên mobile.
- **Hiển thị tham chiếu & dữ liệu**: mọi tham chiếu thực thể (kho, khu/kệ/ô, SKU, lô, phiếu, người dùng...) hiển thị **tên/mô tả kèm mã** theo format thống nhất (không chỉ mã); tên rỗng fallback mã; cấm UUID thô.
- **Validation & lỗi form**: mỗi lỗi chỉ hiển thị **một nơi** (lỗi field → inline dưới field; lỗi chung → vùng lỗi form), không đồng thời inline + label form + toast; vùng lỗi phải **có chiều cao dự phòng/không làm xô lệch layout** khi xuất hiện/biến mất; đảm bảo `aria-invalid`/`aria-describedby`, focus trường lỗi đầu, dữ liệu nhập còn nguyên.
- **Điều hướng & tab phân tầng**: điều hướng/tab phải phân nhóm rõ theo tác vụ/cấp bậc (nhóm cấp 1 + mục cấp 2 chỉ mở khi chọn; tab nội màn có `role=tab`/`aria-selected`, bàn phím Arrow/Home/End); không dàn phẳng quá nhiều nút trong một dải. Trên mobile, menu layout phải **ẩn mặc định**, mở dạng off-canvas/drawer bằng nút `>=40px`, không đẩy nội dung xuống dưới.
- **Bảng dữ liệu đậm đặc (Dense Data Tables)**:
  - Chiều cao dòng chuẩn: `28px` đến `34px`.
  - Căn số sang phải, text sang trái, badge trạng thái nhỏ gọn.
  - Cấu trúc cuộn tối ưu: **cố định Header (`thead`) và Footer (`tfoot` / thanh phân trang - tổng hợp)**, chỉ cuộn phần nội dung dữ liệu (`tbody`) bên trong khung bảng (chi tiết tại Mục 7).

## 2. Thiết Kế Vuông Vắn & Hiện Đại (Sharp / Squared Aesthetic)
- **Góc cạnh sắc nét**:
  - Mặc định (và **bắt buộc cho giao diện mặc định**) sử dụng `rounded-none` hoặc tối đa `rounded-sm` (1px - 2px).
  - Nghiêm cấm phong cách bo tròn lớn (`rounded-xl`, `rounded-full`).
  - **Ngoại lệ theo theme**: từ Sprint 04, các theme thay thế (không phải mặc định) được phép dùng hình dạng bo góc khác qua bộ token dùng chung `ShapeVariant` (ví dụ `SOFT` với `rounded-md`), miễn **không dùng bo tròn lớn kiểu consumer** và **vẫn giữ mật độ thông tin cao**. Theme mặc định luôn là `SHARP`.
- **Đường viền mỏng tinh tế**:
  - Sử dụng viền sắc nét: `border border-neutral-200 dark:border-neutral-800`.
  - Tương phản rõ ràng giữa nền và viền.

## 3. Triết Lý Điều Hướng Không Dùng Modal & Lưu Vết Thao Tác (Route-Driven State)
- **Nghiêm cấm lạm dụng Modal popup che khuất màn hình**. Thay thế 100% bằng 3 giải pháp:
  1. **Angular Router (Nested Routes / Child Outlets & Query Params)**:
     - **Nguyên tắc lưu vết thao tác (Route-Driven State Invariant)**: Code Frontend bắt buộc phải sử dụng triệt để Angular Router để lưu vết mọi thao tác của người dùng.
     - **Các trạng thái bắt buộc phản ánh lên URL**:
       - Chọn Tab nghiệp vụ (ví dụ: `?tab=records`, `?tab=approvals`, `?tab=shifts`).
       - Phân trang & kích thước trang (ví dụ: `?page=2&size=20`).
       - Bộ lọc & tìm kiếm (ví dụ: `?type=LEAVE&status=PENDING&q=Nguyen`).
       - Mở Drawer biểu mẫu/chi tiết (ví dụ: `?drawer=new-request` hoặc route con `/requests/new`).
       - Bản ghi đang chọn trong Master-Detail / Split-view (ví dụ: `?selected_id=req-123` hoặc route con `/approvals/:id`).
       - Bước trong quy trình đóng công / Stepper (ví dụ: `?step=3`).
     - **Đồng bộ hai chiều (Bidirectional Sync)**:
       - Khi người dùng click tab, đổi filter, mở drawer: cập nhật URL qua `router.navigate([], { queryParams: { ... }, queryParamsHandling: 'merge' })`.
       - Khi người dùng F5 reload, dán deep-link hoặc bấm nút Back/Forward của trình duyệt: component đọc query params / route params từ `ActivatedRoute` để khôi phục chính xác 100% trạng thái giao diện.
       - Cấm lưu trạng thái điều hướng thuần túy trong biến component nội bộ (`signal()` cục bộ) mà URL không đổi.
     - **Phạm vi bao phủ:** quy tắc URL-driven áp dụng cho toàn bộ màn có tab/filter/search/pagination/drawer/stepper/master-detail trong 10 module + core settings/platform/employee/workflow/form/organization — không chỉ module đang sửa; khi sửa shared/router phải rà lại các màn từng thiếu (BUG-799) và giữ URL khi F5/Back/Forward.
     - **Route entry alias & history:** entry alias `/apps/<key>`, `/apps/<key>/`, `/apps/<key>/home`, `/settings/apps/<key>`, trailing slash và route mặc định của module phải hydrate context bằng `replace` (không push), tối đa 1 request overview/dữ liệu scoped, Back/F5 đúng; query-only edit/click không gây reload/remount ngoài ý muốn (BUG-803/809).
  2. **Drawer (Side Sheet / Slide-over trượt từ cạnh phải)**:
     - Dùng xem nhanh chi tiết hoặc nhập biểu mẫu mà vẫn giữ trọn vẹn ngữ cảnh bảng danh sách bên trái.
     - Hỗ trợ **xếp chồng đa tầng (Stacked Drawers)**.
     - **Quy chuẩn chân Drawer (Drawer Footer Invariant)**: Thùng chứa footer của component `app-drawer` đã có sẵn style nền và viền chuẩn (`px-4 py-2.5 border-t border-default bg-surface-muted flex justify-end gap-2`). Thẻ chiếu nội dung `<div drawer-footer>` bắt buộc phải trong suốt (`bg-transparent`), chỉ chứa các lớp bố cục (`flex items-center gap-2`). **Tuyệt đối cấm gán thêm `bg-surface`, `bg-*`, `border-t`, `p-*`** bên trong `[drawer-footer]` vì sẽ tạo ra khối hộp màu đen/2 lớp viền lồng nhau kỳ dị xung quanh nút bấm.
  3. **Chia Màn Hình Đa Phần (Split-Screen / Multi-Pane Layout)**:
     - Chia màn hình thành các cột hiển thị song song (Master-Detail).

## 4. Quy Chuẩn Nhãn Thuần Khiết & Tách Biệt Biểu Tượng (Pure Semantic Labels & Icon Separation)
- **Cấm Emoji Unicode trong chuỗi văn bản**:
  - Tuyệt đối không nhúng các ký tự emoji (`⚠️`, `✓`, `✕`, `🔒`, `📍`, `⏱️`, `➕`, `📌`, `💡`...) vào bên trong chuỗi nhãn (label), văn bản nút bấm, thẻ form, tiêu đề hoặc badge.
  - Chuỗi văn bản hiển thị phải trang trọng, cô đọng, đúng chuẩn ngôn ngữ nghiệp vụ ERP sắc nét.
- **Biểu tượng (Icon) phải tách biệt hoàn toàn**:
  - Khi cần biểu tượng minh họa cạnh nhãn (ví dụ icon xác nhận, cảnh báo, vị trí, khóa), bắt buộc phải sử dụng icon component hoặc SVG độc lập, được định kiểu kích thước và màu sắc qua Design Tokens (`inline-flex items-center gap-1.5`).
  - Biểu tượng đồ họa không bao giờ được nằm lẫn bên trong chuỗi dịch i18n hoặc ghép thủ công cạnh chuỗi i18n trong template.

## 5. 100% Đa Ngôn Ngữ Cho Toàn Bộ Nhãn & Mọi Giá Trị Hiển Thị (Zero-Raw Display Values)
- **Nguyên tắc không có ngoại lệ (Zero Exceptions)**:
  - 100% nhãn nút bấm, nhãn input, tiêu đề cột của bảng, tab menu.
  - **100% giá trị trạng thái enum hiển thị**: Tạo mapping từ điển cho từng trạng thái (`enum.order_status.pending`, `enum.timesheet_status.locked`, `attendance.status.in_office`). Tuyệt đối không để text tiếng Anh thô như `LOCKED`, `ACTIVE`.
  - **100% chuỗi nội suy tham số**: Đưa toàn bộ định dạng chuỗi vào từ điển kèm `{param}` (ví dụ: `attendance.gps.outside_with_distance`), không dùng phép cộng chuỗi hoặc ghép text cứng trong template HTML / component TypeScript.
  - **100% thuộc tính ngữ cảnh & trợ năng**: `aria-label`, `title`, tooltip, placeholder và thông báo xác nhận (confirm popup).

## 6. Tối Giản Nhãn Mô Tả, Tối Ưu Diện Tích & Ưu Tiên Icon Kèm Tooltip (High-Density Tooltip Guidance)

- **Tối ưu hóa tối đa diện tích màn hình hiển thị (Screen Real Estate)**:
  - Giảm thiểu tối đa khoảng cách đệm và khoảng trắng không cần thiết, hiển thị nhiều dữ liệu nghiệp vụ nhất trên một khung nhìn mà không cần cuộn trang.
- **Hạn chế nhãn phụ, cấm subtitle/description dài dòng mặc định**:
  - Mỗi màn hình hoặc panel chỉ giữ **một tiêu đề ngắn gọn** và tối đa **một dòng mục đích** nếu thực sự cần.
  - Nghiêm cấm đặt các khối card/banner mô tả chính sách dài, các đoạn giải thích quy trình hoặc nhiều lớp subtitle chiếm hàng chục pixel quý giá trên thanh header/toolbar.
- **Chuyển toàn bộ mô tả chi tiết & hướng dẫn vào Tooltip khi hover chuột**:
  - Sử dụng các **Icon trực quan, chuẩn ngữ nghĩa** (`info`, `help-circle`, `shield`, `clock`, `calendar`, `filter`, `settings`...) đặt cạnh tiêu đề hoặc trường dữ liệu.
  - Khi người dùng hover chuột vào icon hoặc phần tử, hiển thị **Tooltip** (`title` hoặc tooltip component/directive) chứa đầy đủ nội dung giải thích, hướng dẫn, SLA hoặc điều kiện nghiệp vụ.
  - Chuỗi văn bản trong tooltip phải được dịch 100% qua file từ điển i18n (`{{ 'KEY' | translate }}`).
- **Bảng cấu hình phải dùng cột dữ liệu**:
  - Loại đơn, các cấp duyệt, SLA, trạng thái, hành động — không dùng mô tả dài trong từng dòng.
- **Kiosk / màn hình cảm ứng**:
  - Ưu tiên icon + `aria-label`, nhãn chữ ngắn; không hiển thị badge/notice kỹ thuật không cần thiết.
  - Tối ưu diện tích chạm, tránh card quá lớn hoặc khoảng trống dư thừa.

## 7. Quy Chuẩn Màn Hình Dữ Liệu & Bảng ERP Toàn Diện (Data View & Table Invariant)

Mọi màn hình hiển thị danh sách/dữ liệu nghiệp vụ và component bảng dùng chung (`@shared/*`) **bắt buộc** đáp ứng đồng bộ 2 nhóm tiêu chuẩn sau (tuyệt đối không cài thư viện table bên thứ 3):

### 7.1. Màn hình hiển thị dữ liệu (Configurable Data Views)
- **Lọc & Sắp xếp tùy biến (Filter & Sort)**:
  - Mọi màn hình dữ liệu đều phải có thanh/bộ lọc nhiều tiêu chí (tìm kiếm nhanh, lọc theo trạng thái/khoảng thời gian/loại...) và cơ chế sắp xếp (`ASC`/`DESC`) theo cột.
  - Mọi trạng thái lọc, sắp xếp, trang và kích thước trang **bắt buộc đồng bộ hai chiều lên URL** qua Angular Router (theo Mục 3 — Route-Driven State).
- **Tùy chỉnh hiển thị cột & số lượng hàng**:
  - Hỗ trợ người dùng **bật/tắt ẩn-hiện các cột** (kiểm soát số lượng cột hiển thị).
  - Hỗ trợ người dùng **thay đổi thứ tự các cột** hiển thị (kéo thả trực tiếp trên header cột hoặc sắp xếp lại thứ tự trong bảng cấu hình cột + nút **Khôi phục mặc định**).
  - **Mặc định hiển thị `100` bản ghi/trang** cho mọi màn danh sách/bảng dữ liệu (khi mở màn không có query `size`, UI dùng `size=100` và gửi `size` tường minh lên API); cho phép chọn `20 / 50 / 100 / 200` dòng/trang phù hợp mật độ màn hình và đồng bộ `size`/`page` lên URL. **Phân biệt:** quy tắc này là mặc định UI; **cấm** fix cứng `size = 100` trong service/API khi nạp dữ liệu liên module hoặc danh sách (phải `pageThrough`/phân trang chuẩn theo `AGENTS.md` điều 25); backend vẫn nhận `size` động và không cắt im lặng.
  - Lưu bền vững cấu hình cột/mật độ theo màn hình/người dùng (`localStorage` hoặc user preference) để giữ nguyên thiết lập khi quay lại.

### 7.2. Thành phần Table (`@shared/*` Data Table Architecture)
- **Cố định Header & Footer — Chỉ Scroll Content bên trong**:
  - Khung bảng phải thiết kế `flex-col` / vùng cuộn độc lập sao cho **Header cột (`thead`) luôn cố định phía trên (`sticky top-0 z-10`)** và **Footer (`tfoot` tổng hợp / thanh phân trang - đếm bản ghi) luôn cố định phía dưới**.
  - **Chỉ vùng nội dung các dòng dữ liệu (`tbody` / container nội bộ)** được phép cuộn dọc (và cuộn ngang có kiểm soát khi vượt bề rộng), tuyệt đối không để cuộn cả trang làm trôi mất Header hoặc thanh phân trang.
  - **Footer không bao giờ bị che**: footer phân trang/tổng hợp (kể cả khi đặt ngoài `<table>` dưới dạng thanh phân trang dùng chung) phải là phần tử cố định cuối khung flex, luôn hiển thị đủ trong viewport trên mọi màn và cả mobile `390×844`; không để layout cha (`main`/`h-screen`/overflow) che, cắt hoặc đẩy footer ra ngoài.
  - **Footer trọn vẹn trái–phải:** thanh phân trang/tổng hợp phải hiển thị đủ mọi phần (trái–phải) và không bị cắt trên desktop/mobile; nếu bố cục dùng flex/grid, kiểm `rect.left/right` trong viewport và không che/không đẩy lệch mép bảng.
- **Đổi thứ tự cột, Lọc & Sắp xếp trực tiếp trên Table**:
  - Cho phép click header cột để chuyển trạng thái sắp xếp (`NONE` → `ASC` → `DESC`), mở bộ lọc cột hoặc đồng bộ thanh filter, và đổi thứ tự cột trực tiếp.
- **Context Menu Bắt Buộc (Right-Click Row / Cell / Header Menu)**:
  - Mọi bảng dữ liệu nghiệp vụ bắt buộc hỗ trợ **Context Menu (`contextmenu`)** cung cấp đầy đủ các chức năng thao tác khả dụng (theo quyền của người dùng), bao gồm tối thiểu: Xem chi tiết / Mở Drawer, Sửa, Sao chép giá trị/mã, Thao tác nghiệp vụ (Duyệt/Từ chối/Khóa/Mở khóa...), Xóa/Lưu trữ, Lọc nhanh theo giá trị ô đang chọn, Sắp xếp, Cấu hình cột.
  - Context Menu phải tuân thủ **Zero-Emoji**, icon SVG độc lập, **100% i18n**, đóng bằng `Esc` hoặc click ra ngoài, tự định vị không tràn mép viewport; trên Mobile (`390x844px`) phải có nút hành động/menu chạm tối thiểu `>= 40px` thay thế thao tác chuột phải mà vẫn không tràn ngang (`overflow = 0`).

### 7.3. Khả Năng Cuộn Tới Nội Dung (Scroll Reachability — bổ sung 2026-12-21)
- Mọi màn hình/module UI trong shell (kể cả module host, Shadow DOM/Light DOM) phải bảo đảm nội dung vượt chiều cao hoặc chiều ngang đều tới được bằng cuộn (wheel/touch/scrollbar). **Cấm cắt nội dung bằng `overflow: hidden`/`clip` mà không có vùng cuộn thay thế** ở bất kỳ ancestor nào (module host, root screen, wrapper grid/flex).
- Vùng cuộn phải đủ lớn để sử dụng (không bị bóp còn vài px khi viewport thấp do header/tab/filter chiếm hết chiều cao); không tạo double scrollbar vô ích; header/tab/footer cố định khi cần nhưng không được chặn nội dung cuộn tới cuối.
- Kiểm tối thiểu ở Desktop `>= 1280px` (1440×1000, 1366×768), dải rail `768–1023px` (840×700), Mobile `390×844` và viewport thấp (`~840×560`); áp dụng cho cả 10 module và core settings, không chỉ module vừa sửa.

## 8. Định Danh Phần Tử Bắt Buộc Cho Kiểm Thử Script (Stable Element ID Invariant)

Mọi component và phần tử giao diện phải có `id` ổn định để QA/automation chọn trực tiếp bằng selector `#id`. Không dùng text hiển thị (đổi theo i18n), class Tailwind (đổi theo style) hoặc cấu trúc DOM (đổi khi refactor) làm selector kiểm thử.

### 8.1. Phạm Vi Bắt Buộc
- Root của mỗi component/màn hình: `id="<scope>-root"` hoặc `id="<scope>-screen"`.
- 100% phần tử tương tác: button, input/select/textarea, checkbox/radio, tab, menu item, context menu item, phân trang, filter chip, icon-button và link điều hướng.
- 100% phần tử dữ liệu/trạng thái cần assert: bảng, header cell của từng cột, row, ô hành động, drawer, form, badge trạng thái, empty state, skeleton loading, error/toast.
- Phần tử trong Drawer (kể cả stacked drawer), context menu, popover, dropdown phải có ID duy nhất tại cùng thời điểm trong DOM.

### 8.2. Quy Tắc Đặt Tên
- `kebab-case`, ASCII thường, không dấu tiếng Việt, không khoảng trắng, không emoji; bắt đầu bằng chữ cái.
- Khuôn mẫu: `<module>-<screen>-<element>[-<key>]`; `<key>` là khóa bản ghi (`<contactId>`, UUID) hoặc vai trò phần tử (`save`, `create`, `status`).
- Ví dụ: `crm-contact-list-table`, `crm-contact-list-row-<contactId>`, `crm-contact-list-btn-create`, `crm-contact-list-col-status`, `crm-contact-filter-status`, `crm-contact-drawer-save`, `crm-contact-context-menu-edit`.
- Màn hình module bắt buộc prefix mã module (`catalog`, `org-structure`, `employee`, `form`, `workflow`, `attendance`, `document-template`, `in-app-notification`, `office-webapp`, `inventory`) để tránh trùng ID khi render trong shell; Core dùng mã module. Màn hình quản trị module bắt buộc prefix `module-admin-*` (`/settings/modules`), `platform-modules-*` (`/platform/modules`), `platform-tenant-modules-*` (tenant detail); module host dùng `module-screen-host`, `module-screen-loading`, `module-screen-empty`, `module-screen-forbidden`, `module-screen-disabled`, `module-screen-not-found`.
- Cấm: `btn1`, `save`, `submit`, `nut-luu` (có dấu), ID trùng cho nhiều phần tử, hoặc ID theo index mảng (`row-0`) khi đã có khóa nghiệp vụ.

### 8.3. Ổn Định & Duy Nhất
- ID không đổi giữa các lần render, reload, đổi ngôn ngữ/theme, đổi filter/sort/page; dùng khóa nghiệp vụ (`id`, `code`, UUID) thay vì thứ tự mảng hoặc nhãn hiển thị.
- ID duy nhất trong toàn document; component render nhiều lần phải nhận scope/`idPrefix` từ consumer (ví dụ stacked drawer: `crm-contact-drawer-<contactId>-save`).
- Cấm dùng ID sinh ngẫu nhiên/counter theo lần render (`Math.random()`, `uuid()` mỗi render) làm selector kiểm thử. Form control và phần tử thuộc luồng AC không được dùng ID ngẫu nhiên, kể cả cho `label[for]`/`aria-*`; consumer phải truyền ID tường minh.
- Khóa nghiệp vụ chứa ký tự không an toàn phải chuẩn hóa slug ASCII hoặc dùng UUID; không đưa text người dùng nhập/bản dịch vào ID.
- **Không mất ID khi refactor & drawer nhiều ngữ cảnh:** giữ nguyên stable ID đã dùng trong script/TR trừ khi có migration ghi rõ; mọi tab/field/nút trong drawer (kể cả drawer mở từ nhiều màn, stacked drawer) có ID duy nhất, không trùng với wrapper/instance khác trong DOM tại cùng thời điểm (BUG-800).

### 8.4. Triển Khai Angular & Ionic
- Static dùng `id="crm-contact-filter-status"`; động dùng `[id]="'crm-contact-list-row-' + row.id"`.
- Component dùng chung phải khai báo **đúng một input id chuyên biệt** và forward xuống đúng một phần tử native: form control dùng `inputId` (`app-sharp-input/select/textarea`), nút dùng `buttonId`, drawer/dialog dùng `panelId`, container root dùng `hostId`. **Cấm khai báo input tên `id`** vì `id="..."` tĩnh trên host vừa gắn vào host vừa binding vào input, tạo hai phần tử trùng ID; consumer bind `[inputId]="'...'"`/`[buttonId]`, không truyền `id` tĩnh cho component có forward.
- Form control dùng chung bắt buộc nhận `inputId` tường minh; cấm giá trị ngẫu nhiên mặc định (`input-<rand>`). Thiếu `inputId` là lỗi dev (throw/console error), không âm thầm sinh ID.
- Giữ đồng bộ `id` với `label[for]`, `aria-labelledby`, `aria-describedby`, `aria-controls`.
- Ionic: đặt `id` trên host light-DOM làm locator QA (`<ion-button id="...">`, `<ion-input id="...">`). Với `ion-input/ion-textarea/ion-select/ion-searchbar/ion-toggle/ion-checkbox/ion-datetime`, không fill/type trực tiếp lên host; dùng selector xuyên shadow mở neo theo id (`#<host-id> input`, `#<host-id> textarea`) hoặc `getInputElement()`/inner selector do Ionic quy định, và ghi selector vào test script.
- ID chỉ dùng cho automation/anchor/a11y; cấm CSS/Tailwind target `#id` (style qua class/token). `data-testid` chỉ là bổ sung, không thay thế `id`.

### 8.5. Kiểm Thử Script & Nghiệm Thu
- Script QA/browser automation bắt buộc chọn phần tử bằng `#id`; dùng role/text/class chỉ là fallback có ghi lý do.
- Mỗi luồng AC chính phải có bộ ID đủ thao tác end-to-end: mở màn hình → lọc/sắp xếp → mở drawer → nhập liệu → submit → xác nhận toast/row mới.
- Thiếu `id` ở phần tử thuộc luồng AC khiến script không định vị được là defect; QA ghi BUG mức `High` nếu chặn luồng chính, `Medium`/`Low` cho phần tử phụ.
- Có ít nhất một luồng form Ionic được script end-to-end (mở form → nhập → submit → toast/row) để xác nhận selector xuyên shadow hoạt động.

### 8.6. Module UI Host Tĩnh Same-Origin & Shadow DOM
- Kiến trúc UI hiện hành là **một web dist same-origin**: `@shared/module-host` đọc manifest tĩnh từ `GET /api/v1/modules/ui-manifest` (nguồn `ModuleRegistry`, lọc `tenant_modules` ACTIVE + permission) và nạp bundle tĩnh `/modules/<key>/main.js` (không phải `/api/v1/plugins/runtime/*`, không `plugin_token`, không query token trong asset URL; không còn Module Federation/plugin gateway).
- Root custom element/host do Core mount có `id` ổn định: `<module_key>-root` hoặc `<module_key>-<screen>-root`; phần tử bên trong dùng `<module_key>-<screen>-<element>[-<key>]`.
- Màn hình thuộc luồng AC phải render light DOM hoặc **open shadow root** với selector được ghi trong design/TR; cấm closed shadow root cho phần tử AC vì QA không thể chọn bằng `#id`.
- Module mount nhiều lần nhận `idPrefix`/scope từ Core/host; Core gán `id` ổn định cho host element theo route/screen (`module-screen-host`); module không còn khai báo `ui_manifest`/`plugin.json` runtime mà metadata UI khai báo tĩnh trong `ModuleRegistry` (xem DES-UI-S22-001).
- Contribution/slot tĩnh từ manifest: giữ slot `core.layout.header.actions`, `core.layout.user-menu.items`, `core.document.print-actions`, `core.settings.system.tabs`, `core.settings.sections`, `core.dashboard.widgets`; contribution id giữ nguyên (`employee-menu-item`, `workflow-my-tasks-item`, `attendance-my-status-item`, `doctpl-output-drawer`, `notification-bell`, `notification-settings`); contribution ẩn khi module tắt hoặc thiếu permission.
- Public form/kiosk dùng Public surface Bearer cấp từ `POST /api/v1/public/session/{form,kiosk}` (không đưa token vào URL/history/log); route giữ `/apps/:moduleKey`, `/public/forms/:tenantSlug/:formSlug`, `/public/kiosk/:tenantSlug/:deviceCode`.
- Chi tiết đóng gói/host tại [create_new_module_guide.md](../../docs/08_developer_guides/create_new_module_guide.md) và [shared_ui_contribution_guide.md](../../docs/08_developer_guides/shared_ui_contribution_guide.md).

## 9. Quy Chuẩn Header Màn Hình (Screen Header Rule — bổ sung 2026-12-21, BUG-790)

Mục tiêu: mỗi màn hình chỉ có **một** tiêu đề cấp trang duy nhất, không lặp title/subtitle/section-bar/breadcrumb/workspace-label; vẫn giữ phân tầng điều hướng tab/sub-tab và mật độ thông tin cao. Contract component và danh sách áp dụng: [DES-UI-S13-004](../../docs/sprints/sprint_13_plugin_inventory/06_designs/ui/04_DES-UI-S13-004_shared_screen_header_filter_toolbar_form_layout.md).

### 9.1. Quy định bắt buộc
- **Một `<h1>` duy nhất:** mỗi màn hình cấp trang (route trong shell ERP: 10 module + core settings/platform/dashboard/setup/forbidden; màn public/auth không có shell cũng vậy) có đúng **một** `<h1>` hiển thị tiêu đề trang. Tiêu đề nhóm/khu vực/section-bar dùng `<h2>`/`<h3>`; drawer dùng `<h2>` của `app-drawer` (không tính là `<h1>` của màn). Cấm `<h1>` lặp trong component con (ví dụ `org-screen` + `org-structure`).
- **Tối đa một phụ đề hoặc một tooltip:** ngay dưới/cạnh `<h1>` chỉ được dùng **một** trong hai: một dòng subtitle ngắn (hiển thị 1 dòng ở desktop và mobile, có `title` nếu dài) HOẶC một icon `info` kèm tooltip nghiệp vụ ngắn. Không đồng thời subtitle + tooltip cùng mục đích; không subtitle/section-bar mô tả lại title.
- **Cấm trùng nội dung hiển thị:** trong cùng màn đang hiển thị không được có hai thành phần sau trùng chuỗi (so sau `trim`, không phân biệt hoa thường, bỏ dấu câu cuối dòng): `<h1>`, subtitle, workspace-label, breadcrumb, section-bar, nhãn tab đang active. Breadcrumb/workspace-label chỉ giữ khi thêm ngữ cảnh thật khác tên nav/title/module nav; nếu trùng → bỏ.
- **Bỏ section-bar lặp:** không render dải section-bar/subtitle thứ hai dưới header (ví dụ nhánh `@else` lặp `subtitleText()`); bỏ icon `info` chỉ chứa rule giao diện (xem Mục 10).
- **Component dùng chung bắt buộc:** mọi header màn hình dùng `app-page-header` (`@shared/components/page-header/`, tách `.html`/`.ts`, không inline template). Input ổn định: `hostId`, `titleId` (bắt buộc, forward xuống `<h1>`), `titleKey` hoặc `titleText`, `subtitleId`/`subtitleKey`/`subtitleText` (tùy chọn, tối đa 1), `infoTooltipId`/`infoTooltipKey` (tùy chọn, chỉ khi không có subtitle), slot `[page-header-actions]`. Không input tên `id`; không sinh ID ngẫu nhiên. Màn public/auth dùng markup riêng vẫn phải đủ 1 `<h1>` + tối đa 1 phụ đề.
- **Giữ phân tầng điều hướng:** header không thay thế nav; giữ module tabs/sub-tabs/tab con (`app-tab-strip`, `app-section-nav`) phân tầng, `role=tab`/`aria-selected`, `aria-current`, route-driven state (URL/F5/Back/Forward), active rõ không chỉ bằng màu.
- **Kích thước & mật độ:** `h1` high-density thống nhất `text-sm font-semibold uppercase tracking-wider leading-5`; subtitle `text-[11px] leading-4 text-muted truncate`; header không chứa banner/đoạn mô tả dài; nút hành động trong `[page-header-actions]` dùng `app-sharp-button size="sm" shape="sharp"`, cùng chiều cao `h-8` desktop (32px) / vùng chạm ≥40px mobile, wrap gọn không đẩy lệch title.
- **i18n & Zero-Emoji:** 100% tiêu đề/phụ đề/tooltip qua i18n `vi`/`en` (và locale đang phát hành khác); không emoji; icon qua `app-icon`.
- **Bảo toàn header actions khi refactor:** không làm mất/ẩn nhầm nút hành động trong `[page-header-actions]` khi bọc shared component; wrapper giữ tĩnh (không `@if` làm mất projection), nút render theo quyền, khi drawer mở dùng `hideActions()`/trạng thái tương đương để không trùng ID/hành động; click mở đúng drawer/export/khóa kỳ; kiểm lại 8 màn inventory + màn khác khi sửa shared page-header (BUG-801).

### 9.2. Tiêu chí QA đo được
- Trên từng màn trong danh sách DES-UI-S13-004, ở Desktop `1440×1000` và Mobile `390×844`: số `<h1>` đang hiển thị (không tính drawer overlay) = **1**; `<h1>` có text không rỗng và `id` ổn định.
- Đối chiếu text (normalize `trim`/lowercase/bỏ dấu câu cuối) giữa `<h1>`, subtitle, workspace-label, breadcrumb, section-bar, tab active: **0 cặp trùng**.
- Không còn section-bar/breadcrumb/workspace-label lặp title/subtitle; số subtitle + số info icon trong header ≤ 1; subtitle không vượt 1 dòng (`getBoundingClientRect().height <= lineHeight + 2px`, desktop) và có `title` nếu bị truncate.
- Tab/nav phân tầng còn đủ `role=tab`/`aria-selected`, route state giữ nguyên sau F5/Back/Forward; 0 raw i18n key, 0 emoji, 0 `console.error`, `overflow = 0`.

## 10. Quy Chuẩn Nội Dung Thông Tin Người Dùng (Information Copy Rule — bổ sung 2026-12-21, BUG-791)

### 10.1. Phạm vi
Mọi chuỗi người dùng thấy hoặc đọc được: label, placeholder, hint, tooltip, `title`, `aria-label`, `aria-describedby`, subtitle, thông báo lỗi/thành công/empty/confirm/toast, badge/trạng thái, nội dung icon info; áp dụng cho toàn bộ key i18n (`tooltip`, `hint`, `note`, `desc`, `description`, `subtitle`, `about`, `help`, `info`, label/placeholder/aria) của 10 module + core web/mobile + mọi dictionary build (`public/i18n*`, `plugins/*/web/src/i18n`, `META-INF/resources/i18n`) và cả chuỗi hardcode trong template/backend public page.

### 10.2. Nguyên tắc "chỉ nghiệp vụ người dùng cuối"
- Tooltip/info/hint trả lời: "Người dùng cần biết gì để làm đúng việc này?" — ý nghĩa trường/màn, điều kiện nghiệp vụ, hệ quả thao tác, bước tiếp theo.
- Ngắn gọn: 1 câu, khuyến nghị ≤ 140 ký tự; không đoạn văn, không lặp label, không mô tả quy tắc giao diện (cuộn/header/footer/cột/nút).
- Không hiển thị mã lỗi kỹ thuật, UUID hoặc URL thô trong UI; lỗi map qua i18n theo `code` (không đưa tên bảng/route/permission key vào message).

### 10.3. Danh sách khái niệm cấm (không phân biệt hoa thường, mọi locale)
Cấm trong label/placeholder/hint/tooltip/title/aria-label/subtitle/empty/error/toast:
- **Hạ tầng/DB/cache:** Redis, PostgreSQL/Postgres, DB, database, cơ sở dữ liệu, SQL, backup, bản sao lưu, snapshot, restore, khôi phục, migration, P1/P0/backlog, cache, queue, outbox, gRPC, Kafka, MinIO, Vault, ClamAV, registry, RLS, `tenant_id`.
- **API/kỹ thuật:** endpoint, REST, API, `/api/...`, `/settings/...`, route/path/URL, HTTP, status code, JSON, XML, OOXML, VML, `styles.xml`, `document.xml`, `notesSlide.xml`, `customXml`, `webVideoPr`, `wpg:wgp`, `wps:wsp`, `entity`, named query, schema, hash, giải thích thuật toán `SHA-256` (dùng "Mã đối chiếu tệp"), UUID, GUID, ID kỹ thuật, permission key (`inventory:*`, `core:*`, `*:read`...), plugin/plugin key, Core Proxy, webhook, token, session storage.
- **Ngôn ngữ lập trình/UI/QA:** component, state, scroll, DOM, CSS, Tailwind, viewport, immutable, "header/footer cố định", "chỉ cuộn phần dữ liệu", "mã định danh kỹ thuật", "kiểm thử", "test", "E2E", "QA", "seed", "plugin mẫu", tên kỹ thuật của module/plugin trong tooltip nghiệp vụ.
- **Mô tả nội bộ:** đường dẫn menu cấu hình, tên bảng/cột, quy tắc phân quyền kỹ thuật, ghi chú backlog/P1.

### 10.4. Xử lý chuỗi vi phạm
- Icon `info`/tooltip chỉ chứa rule giao diện (ví dụ `inventory.tooltip.sticky`) → **xóa icon + xóa key** (cả vi/en, locale khác, dictionary build), không thay bằng tooltip vô nghĩa.
- Placeholder lỗi/ghép từ khóa kỹ thuật (ví dụ `inventory.warehouse.field.immutable_hint`) → xóa hoặc viết lại một câu nghiệp vụ thật (ví dụ loại kho không đổi sau khi tạo nếu đúng nghiệp vụ).
- Hint mô tả mã enum kỹ thuật (ví dụ `bin_mode_hint` nói `NONE/SIMPLE/FULL_TREE`) → viết lại theo nhãn nghiệp vụ ("Không chia vị trí / Chia kệ / Chia ô chi tiết").
- Ghi chú kiến trúc (Redis/backup/P1, Core Proxy, endpoint) → chuyển sang developer/deployment guide hoặc màn platform admin phù hợp; không để ở màn nghiệp vụ.
- Giữ thông tin nghiệp vụ hữu ích (ví dụ "Để trống để hệ thống tự chọn lô theo FEFO", "Nhập số lượng thực nhận cho từng dòng") nhưng rút gọn, thuần nghiệp vụ.
- Platform admin được hiển thị mã module/tenant slug như dữ liệu cột ("Mã module", "Mã doanh nghiệp"); cấm đặt giải thích kiến trúc/route/permission key vào tooltip/hint/subtitle.

### 10.5. i18n parity & quy trình
- Sửa/xóa/thêm key đồng bộ `vi` + `en`; với core web/mobile cập nhật đủ các locale đang phát hành để không còn bản dịch chứa nội dung kỹ thuật cũ; `npm run i18n:check` (và `i18n:check:strict` khi release) phải đạt 100% key parity.
- Key của module phải cập nhật đúng nguồn sinh build: `plugins/<key>/web/src/i18n/*.json`, host dictionary `src/frontend/web/public/i18n*` (build module chỉ merge key thiếu, **không** override key đã có trong host dictionary), `META-INF/resources/i18n/*` nơi module có; inventory chạy sync `public/i18n-inventory`.
- Không bỏ key còn được tham chiếu; không để key mồ côi sau khi xóa icon; 0 raw key/0 giá trị rỗng.
- BA/Dev rà cặp `vi`/`en` trước bàn giao; QA quét visible text + `title`/`aria-label`/`placeholder` toàn màn theo danh sách từ cấm.

### 10.6. Tiêu chí QA đo được
- Quét static toàn bộ JSON i18n đang phát hành (mọi locale) theo regex từ cấm Mục 10.3: 0 kết quả (trừ allowlist dữ liệu cột platform admin ghi trong DES-UI-S13-004).
- Browser: mở mỗi màn chính + drawer/form (Desktop `1440×1000` & Mobile `390×844`), thu thập `innerText` + `[title]` + `[aria-label]` + `[placeholder]` → 0 chuỗi vi phạm; 0 info icon chỉ mô tả rule giao diện; 0 placeholder rỗng/nghĩa lỗi.
- Chuyển `vi`/`en`: mọi tooltip/hint/subtitle/placeholder đổi ngôn ngữ đúng, không raw key; parity check Pass.

## 11. Quy Chuẩn Bộ Lọc & Thanh Công Cụ (Filter & Toolbar Alignment — bổ sung 2026-12-21, BUG-792)

### 11.1. Component dùng chung bắt buộc
- `app-filter-toolbar` (`@shared/components/filter-toolbar/`): khung toolbar (root `hostId`, nhãn trợ năng `ariaLabelKey`, lưới field responsive, slot `[filter-actions]`) — mọi màn có bộ lọc/tìm kiếm dùng component này; cấm copy-paste markup filter/label riêng.
- `app-filter-field` (`@shared/components/filter-field/`): field lọc chuẩn (label row cố định, control slot, dòng thông điệp cố định 18px) — dùng cho mọi control trong toolbar (kể cả toggle/checkbox, date, picker).
- Control chuẩn hóa: `app-sharp-input`, `app-sharp-select`, `app-date-field`, `app-month-field`, `app-catalog-picker`, `app-sharp-toggle`; picker plugin phải cùng khuôn hình field (label row/control/error slot) và cùng chiều cao. Trong `app-filter-field`, control bên trong truyền `[reserveErrorSpace]="false"` và **không** truyền `label`/`error` (tránh lặp label/error); lỗi/hint lọc hiển thị ở dòng thông điệp của `app-filter-field`.
- `app-filter-strip` tiếp tục dùng cho dải chip lọc nhanh 1 dòng (không thay toolbar field); nút chip phải đạt vùng chạm ≥40px mobile.
- Cấm `<input>`/`<select>` native hoặc label ngoài tự chế trong toolbar; cấm mỗi module một kiểu markup.

### 11.2. Kích thước & căn chỉnh (đo được)
- **Desktop (≥ 640px):** mọi control nhập/chọn/ngày/tháng/picker cao đúng `h-8` = 32px (±1px); label row cao cố định `h-4` = 16px; khoảng cách label–control `gap-1` = 4px; dòng thông điệp cố định `h-[18px]`; tổng field = 74px (±1px) khi không có lỗi; lỗi/hint không làm đổi chiều cao field.
- **Mobile (< 640px):** control/button/nút icon có vùng chạm ≥40×40px (`h-10`/`min-h-10` cho control; nút icon ≥40×40), vẫn 1 cột gọn.
- **Gap & căn cột:** gap giữa các field và giữa field–actions `gap-1.5` = 6px theo cả 2 chiều; field `min-w-0`; label cùng hàng thẳng cột (top ±1px); control cùng hàng thẳng cột (top ±1px, chiều cao ±1px).
- **Toggle/checkbox:** dùng `app-filter-field` với label row phía trên (hoặc block riêng chiếm full row có tiêu đề rõ), toggle nằm trong control row `min-h-10 sm:h-8` cùng baseline/hàng với control khác; cấm toggle lửng lơ không label row.
- **Nút hành động:** `app-sharp-button size="sm" shape="sharp"` trong slot `[filter-actions]`; chiều cao `h-8` desktop (32px ±1px) và ≥40px mobile; căn theo **control row** (không tính label/error): top nút = top control (±1px) hoặc bottom nút = bottom control (±1px); cùng hàng với input/select khi đủ chỗ; không nút nào cao/thấp hơn control quá 1px.
- **Responsive grid:** mobile 1 cột (field xếp dọc, actions xuống hàng riêng `justify-end` hoặc full-width); `sm` (≥640) 2 cột; `lg` (≥1024) 3 cột; `xl` (≥1280) 4 cột (hoặc số cột cố định 1/2/3/4 theo input `columns`). Field rộng (ô tìm kiếm) được phép `span 2` cột nếu ghi rõ; cấm field tràn cột.
- **Không tràn ngang:** `document.documentElement.scrollWidth <= window.innerWidth` (`overflow = 0`); mọi phần tử trong toolbar có `right <= toolbar.right + 1px`; toolbar không bị cắt bởi ancestor `overflow-hidden` không có vùng cuộn thay thế (Mục 7.3).
- **Mobile filter gọn (không ép bảng):** với toolbar nhiều filter trên mobile, mặc định thu gọn bằng nút toggle có ID ổn định + trạng thái URL (`?filters=1`) nếu cần; khi mở controls vẫn ≥40px/thẳng cột/overflow 0; khi gọn vùng bảng/dữ liệu phải còn tối thiểu 200px chiều cao, desktop filter luôn hiển thị hoặc toggle rõ ràng (BUG-802).

### 11.3. Giữ hành vi & ID
- Giữ stable ID hiện có của control/filter (`<space>-filter-<key>`, `-filter-<key>-field`, `-filter-<key>-label`...) và ID toolbar (`<space>-filters`); nút mới có `buttonId` ổn định; không ID trùng.
- Filter/search vẫn đồng bộ URL (Mục 3), 100% i18n cho label/placeholder/aria/title, tooltip/aria-label đúng, focus ring rõ, 0 `console.error`.

### 11.4. Tiêu chí QA đo được
- Với mọi màn có filter/search trong danh sách DES-UI-S13-004, đo bounding box control cùng hàng ở `1440×1000` & `840×700`: `height` 32±1px desktop, `top` control ±1px cùng hàng; label `top` ±1px; nút actions `height` 32±1px và căn control ±1px; gap 6px ±1px.
- Mobile `390×844`: mọi control/button/nút icon có `rect.height >= 40` (nút icon `width >= 40`, `height >= 40`); `scrollWidth <= innerWidth`; không phần tử nào bị cắt (`rect.right <= viewportWidth`).
- Không còn `<input>/<select>` native không qua shared control trong toolbar; không còn duplicate label/error; filter state giữ F5/Back/Forward; 0 `console.error`; ảnh trước–sau cập nhật TR canonical.

## 12. Quy Chuẩn Bố Cục Form & Căn Chỉnh Trường (Form Layout & Field Alignment — bổ sung 2026-12-21, BUG-793)

### 12.1. Component dùng chung
- `app-form-grid` (`@shared/components/form-grid/`): lưới field chuẩn; cột 1/2/3 theo breakpoint (`1`; `2` = `grid-cols-1 sm:grid-cols-2`; `3` = `grid-cols-1 sm:grid-cols-2 lg:grid-cols-3`), `gap-1.5` cả 2 chiều, `items-start` (cấm trộn `items-center`/`items-end` tùy chọn); field full-width/`span` khai báo rõ bằng class `sm:col-span-2`/`lg:col-span-3` trên phần tử con.
- `app-form-section` (`form-section/`): khối nhóm field có tiêu đề `<h3>` high-density (`text-[11px] font-semibold uppercase tracking-wider text-muted`) + info tooltip nghiệp vụ tùy chọn; không dùng `<h1>`.
- `app-form-field` (`form-field/`): field chuẩn cho nội dung phức hợp/tùy chỉnh (nhóm toggle/radio, cặp read-only, nội dung ngoài control) gồm label row cố định + control slot + dòng lỗi/hint cố định 18px; **không** bọc thêm quanh control đã tự render field (`app-sharp-input/select/textarea/date-field/month-field/toggle/catalog-picker` có `[label]`).
- Control chuẩn hóa dùng chung: `app-sharp-input`, `app-sharp-select`, `app-sharp-textarea`, `app-date-field`, `app-month-field`, `app-sharp-toggle`, `app-catalog-picker`; picker plugin (warehouse/SKU/lot/bin) theo cùng khuôn field.
- `app-input-group` (`input-group/`): hàng control + nút hành động inline (ví dụ "Tìm vị trí", "Thêm đơn vị", "Thêm UoM"); nút cùng chiều cao/control row, không rớt xuống dưới/không bị cắt trên desktop; mobile xếp control dọc, nút full-width ≥40px (hoặc giữ hàng nếu đủ rộng và ghi rõ).
- `app-form-actions` (`form-actions/`): layout nút footer (không nền/viền/padding — giữ `Drawer Footer Invariant` Mục 3), thứ tự nút thống nhất: hành động phụ/Hủy/Đóng trước, hành động chính/Lưu/Đồng ý cuối (bên phải); chỉ một nút primary trong footer.
- Footer drawer dùng `[drawer-footer]` của `app-drawer`; vùng thân drawer/`overflow-y-auto` phải có padding-bottom đủ lớn (≥ 24px + safe-area) hoặc `scroll-padding-bottom` để field/nút cuối luôn cuộn tới và không bị footer che/cắt.

### 12.2. Cấu trúc field thống nhất (đo được)
Mọi field (kể cả trong grid) có cùng giải phẫu từ trên xuống:
1. **Label row** cố định cao `h-4` (16px): `<label [for]="controlId">` `truncate text-[11px] font-medium leading-4 text-ink`; dấu bắt buộc `*` màu danger ngay sau label (không xuống dòng); info tooltip (nếu có) đặt sau label trong cùng hàng; hint ngắn (nếu còn dùng) tối đa 1 dòng `truncate max-w-[55%]` phía phải kèm `title` — cấm hint wrap làm lệch hàng; hint dài chuyển thành info tooltip nghiệp vụ (Mục 10).
2. **Khoảng cách label–control** `gap-1` = 4px.
3. **Control row** cao `h-8` = 32px (±1px) desktop; mobile vùng chạm ≥40px (`h-10`/`min-h-10`); padding ngang thống nhất; disabled/readonly cùng style (opacity/muted, vẫn đủ tương phản), readonly không mở picker/sửa.
4. **Dòng lỗi/hint cố định** `h-[18px]` (`leading-[18px] text-[11px] truncate`): luôn dự trữ khi `reserveErrorSpace=true` mặc định form; lỗi hiển thị text danger + `role="alert"`, `aria-invalid="true"`, `aria-describedby` trỏ ID lỗi; khi lỗi xuất hiện/biến mất, `getBoundingClientRect()` của field và các field khác **không đổi** (±1px).
5. **Accessibility:** label `for` đúng control ID (hoặc `aria-labelledby` cho nhóm); `aria-invalid`/`aria-describedby`; focus trường lỗi đầu; không ID trùng; stable ID giữ nguyên.

### 12.3. Toggle/checkbox, input-group, footer
- **Toggle/checkbox** chiếm một field chuẩn: label row phía trên + control row `min-h-10 sm:h-8` cùng baseline/hàng với field sibling (hoặc block full-row có tiêu đề rõ); vùng chạm toggle ≥40×40px mobile; text trạng thái không lặp lại label trong cùng hàng; không đặt lửng lơ giữa cột.
- **Input-group:** control và nút trong **cùng một hàng** (desktop `sm:flex-nowrap`), top/bottom control và nút lệch ≤1px, chiều cao nút = chiều cao control ±1px (`h-8` desktop, ≥40px mobile); nút không rớt xuống dòng dưới, không bị footer/khung cắt; tổng bề rộng nằm trong cột (control `min-w-0 flex-1`, nút `shrink-0`); mobile control xếp dọc, nút full-width ≥40px (không đẩy tràn ngang).
- **Footer/nút cuối:** nút footer cùng chiều cao `h-8` desktop (≥40px mobile), `gap-1.5`; thứ tự phụ trước–chính sau; footer không che field/nút cuối: cuộn tới cuối, field/nút cuối `bottom <= footer.top - 4px` (hoặc nằm trọn trong vùng cuộn hiển thị); không double border/nền ở `[drawer-footer]`.
- **Drawer mobile & panel:** panel drawer nằm trọn viewport (không lệch mép `-8px`, không tràn trái/phải/dưới), tôn trọng safe-area; thân drawer cuộn tới được field/nút cuối, footer không che; kiểm cả viewport `390×844` và thấp `~840×560` (BUG-798/781).

### 12.4. Form động, builder, stepper, dialog
- Form nhiều bước/stepper, form builder/document-template studio, workflow advanced, form động (section lồng, bảng dòng động), dialog/public form, core settings/platform forms: áp dụng cùng giải phẫu field/grid/section/input-group/footer; bảng dòng động dùng header + ô + nút căn cột và cùng chiều cao control trong hàng; nút thêm/xóa dòng cùng `h-8` desktop/≥40px mobile.
- Không dùng modal tràn lan (Mục 3); validation chỉ hiển thị một nơi (inline dưới field hoặc vùng lỗi form, không trùng toast/label); giữ stable ID, i18n, Zero-Emoji, route state.

### 12.5. Tiêu chí QA đo được
- Mọi form/drawer/dialog/builder/stepper trong danh sách DES-UI-S13-004, ở `1440×1000`, `840×700`, `390×844`:
  - Field cùng hàng: control `height` 32±1px desktop, ≥40px mobile; label row `top` ±1px; control `top` ±1px; `gap` 6px ±1px; không field nào lệch cột/tràn cột.
  - Toggle đủ label row + control row, cùng `top`/`height` với field cùng hàng (±1px), vùng chạm ≥40×40px mobile.
  - Input-group: nút và control cùng `top`/`height` ±1px desktop, không rớt dòng, không `bottom > scrollContainer.bottom` (không bị cắt/che).
  - Lỗi field: bật/tắt lỗi → `getBoundingClientRect()` các field không đổi (±1px); lỗi chỉ 1 nơi; `aria-invalid`/`aria-describedby` đúng; focus field lỗi đầu.
  - Footer: nút cùng height ±1px, thứ tự phụ→chính; cuộn hết danh sách, field/nút cuối hiển thị đầy đủ phía trên footer (`bottom <= footer.top - 4px`), không bị khuất.
  - `document.documentElement.scrollWidth <= innerWidth` (`overflow = 0`), 0 `console.error`, stable `#id` đủ, F5/Back/Forward giữ `?drawer=`/`?tab=`/`?step=`, ảnh trước–sau nhúng TR canonical.

## 13. Quy Chuẩn Liên Tục Ngữ Cảnh & Tối Giản Thao Tác (Context Continuity & Minimal Actions — bổ sung 2026-12-21, FEAT-87)

Mục tiêu: người dùng chọn ngữ cảnh làm việc một lần (ví dụ kho A, tab/bộ lọc/kỳ báo cáo an toàn) thì hệ thống ghi nhớ theo đúng tenant và người dùng, hiển thị rõ và tái sử dụng trên các màn/biểu mẫu tiếp theo; URL luôn thắng bộ nhớ; giảm tối đa thao tác chọn lại.

### 13.1. Nguyên tắc bắt buộc
- **Phạm vi lưu:** ngữ cảnh làm việc (kho đang thao tác, tab/bộ lọc/kỳ an toàn của màn, mặc định form tạo mới an toàn) được lưu cục bộ theo `tenant_id + user_id` hiệu lực của phiên đã xác thực; không nhận danh tính từ URL/body client; không dùng bộ nhớ làm nguồn phân quyền — server luôn là lớp chặn cuối.
- **Dữ liệu tối thiểu & an toàn:** key theo dạng `openerp.ctx.v1.<module>.<tenantId>.<userId>`, envelope có version/schema rõ, whitelist trường và giới hạn kích thước (≤2048 byte UTF-8); **cấm** lưu token/mật khẩu/session, PII (họ tên, email, điện thoại, địa chỉ), tên kho/chi nhánh, số lượng, giá/cost, lý do, serial, lô, số tham chiếu, dòng SKU/chứng từ, nội dung tìm kiếm hoặc dữ liệu nghiệp vụ nhạy cảm. Storage bị chặn/đầy/dữ liệu hỏng/sai version phải suy giảm im lặng, không chặn màn, 0 `console.error`, không xóa dữ liệu khác của người dùng.
- **URL-first:** mọi tham số URL (deep link, query param, path segment) là nguồn cao nhất; chỉ áp bộ nhớ cho khóa URL không khai báo. Khi bổ sung URL từ bộ nhớ phải dùng `replaceUrl`/history replace để không tạo history thừa, không nháy dữ liệu cũ; không gọi API dữ liệu nghiệp vụ trước khi xác thực/resolve xong ngữ cảnh; F5, Back/Forward, deep link phải giữ đúng trạng thái và không kẹt vòng redirect.
- **Entry alias & route mặc định:** mọi alias `/apps/<key>`, `/apps/<key>/`, `/apps/<key>/home`, `/settings/apps/<key>`, `/settings/apps/<key>/` và route mặc định phải hydrate bằng replace (0 push thừa, +1 history), đúng 1 request overview/dữ liệu scoped, Back về trang trước đúng; route không nằm trong menu vẫn phải xử lý (BUG-803/809).
- **Hiển thị rõ & xóa được:** mọi màn sử dụng ngữ cảnh phải hiển thị nhãn + giá trị thực (tên/mô tả kèm mã theo Mục 1; trạng thái "Tất cả kho" phân biệt rõ) và có hành động đổi + bỏ chọn (quên) ngữ cảnh. Màn không có ngữ nghĩa lọc theo ngữ cảnh chỉ hiển thị chip + đổi + bỏ chọn, **không** âm thầm lọc dữ liệu. "Tất cả" là lựa chọn tường minh được ghi nhớ, không bị kho cũ tự áp lại sau đó.
- **Không bắt chọn lại cùng ngữ cảnh:** chuyển màn trong module, rời module/settings rồi quay lại, F5/Back/Forward, đăng xuất và đăng nhập lại cùng tài khoản/tenant trên cùng trình duyệt vẫn giữ ngữ cảnh nếu còn hợp lệ. Người dùng/tenant khác dùng chung trình duyệt không được thấy chip/lọc/URL/request hoặc đọc được ngữ cảnh của người trước; đổi tenant/impersonation dùng đúng danh tính hiệu lực của phiên.
- **Xác thực trước khi áp & fallback sạch:** chỉ áp ngữ cảnh nhớ khi người dùng còn quyền, ngữ cảnh còn tồn tại/khả dụng và thuộc phạm vi được phép; giá trị sai/không quyền thì bỏ qua im lặng và dùng URL/mặc định. Nếu backend trả `INV_WAREHOUSE_FORBIDDEN` (hoặc lỗi tương đương) do ngữ cảnh nhớ (ví dụ ngoài phạm vi chi nhánh) thì xóa ngữ cảnh nhớ, bỏ tham số URL, fallback "Tất cả kho"/yêu cầu chọn, tự retry tối đa 1 lần và **không hiển thị lỗi forbidden do bộ nhớ**. Deep link URL không hợp lệ vẫn giữ thông báo forbidden + nút reset hiện có nhưng không tự chuyển sang ngữ cảnh nhớ; không nới quyền/RLS.
- **Form tạo mới prefill ngữ cảnh hợp lệ:** nhớ và prefill lại các lựa chọn nghiệp vụ an toàn theo whitelist (kho, loại phiếu, kho đích chuyển kho, loại/chế độ kho, chi nhánh theo kho, đơn vị cơ bản, kỳ báo cáo) sau khi validate lại theo danh mục/quyền hiện tại; lưu sau khi tạo thành công; giá trị sai fallback mặc định im lặng; người dùng luôn đổi được. Trường ngày chứng từ mặc định ngày hôm nay tươi, **không** lưu ngày trong bộ nhớ; không lưu số lượng/giá/lý do/serial/lô/reference/dòng SKU.
- **Tối giản thao tác liên tiếp:** sau lưu/ghi sổ có hành động một chạm tạo mới cùng ngữ cảnh (form sạch, không mang dữ liệu cũ, chống double-submit, chỉ hiện khi có quyền); chi tiết thực thể có quick action theo quyền (ẩn hoàn toàn khi thiếu quyền, không nút chết); dòng dữ liệu mở màn liên quan giữ đúng tham chiếu (ví dụ SKU + kho); đóng/lưu drawer hoặc tạo tiếp không làm mất filter/sort/page/cột của danh sách.
- **Không đổi contract & chất lượng:** giữ route canonical, URL contract, stable ID hiện có (ID mới theo Mục 8), 100% i18n `vi`/`en` parity, Zero-Emoji, copy nghiệp vụ (Mục 10), Desktop `>= 1280px` và Mobile `390×844` `overflow=0`, touch `>= 40px`, 0 `console.error`; không đổi API/DB/DTO/migration/permission trừ khi có thiết kế và duyệt riêng.

### 13.2. Hợp đồng kỹ thuật tham chiếu
- Key/schema/whitelist store dùng chung, luồng URL-first/precedence/hydrate, fallback `INV_WAREHOUSE_FORBIDDEN`, smart defaults, quick actions, P1 quick wins, danh mục stable ID và kịch bản QA: [DES-UI-S13-005](../../docs/sprints/sprint_13_plugin_inventory/06_designs/ui/05_DES-UI-S13-005_context_continuity_minimal_actions.md).

### 13.3. Tiêu chí QA đo được
- Chọn ngữ cảnh A một lần, sau đó đi qua tối thiểu 4 màn/nhóm màn, rời module rồi quay lại, F5, Back/Forward, đăng nhập lại cùng tài khoản/tenant trên cùng trình duyệt: **0 lần chọn lại A**; nhãn "Kho đang thao tác" + `CODE - Tên` hiển thị trên mọi màn có quyền; URL màn có lọc kho có `?warehouse=A`; hydrate không thêm history entry (Back không kẹt vòng).
- Deep link `?warehouse=B` khi bộ nhớ là A: màn hiển thị/tải dữ liệu B ngay, không nháy A, không có request dữ liệu với A, đúng 1 lần tải B; F5 giữ B; bộ nhớ cập nhật B; deep link không hợp lệ giữ banner forbidden hiện có và reset không tái áp A.
- Chọn "Tất cả kho": lưu tường minh; đổi màn/quay lại không tự áp A; bỏ chọn (quên) ngữ cảnh xóa cả tham số URL và bộ nhớ; quay lại là mặc định.
- Kho nhớ bị xóa/ngưng/thu hồi quyền/ngoài chi nhánh: 0 request dữ liệu nghiệp vụ với kho không hợp lệ, 0 thông báo forbidden do bộ nhớ, fallback sạch, retry tối đa 1 lần, 0 `console.error`. User khác cùng tenant/tenant khác cùng trình duyệt không thấy chip/URL/request mang ngữ cảnh người trước.
- Rà localStorage sau khi tạo phiếu/kho/SKU/đổi kho: chỉ có key đúng scope `tenant_id + user_id`, đúng schema version, chỉ trường whitelist, **0** token/PII/số lượng/giá/lý do/serial/lô/reference/dòng SKU; dữ liệu hỏng/quota/storage bị chặn không crash, 0 `console.error`.
- Form tạo mới prefill đúng kho/loại phiếu/kho đích/loại-chế độ kho/chi nhánh/UoM; tạo 3 bản ghi liên tiếp giảm `>= 60%` số lần chọn lại; "Tạo phiếu mới cùng kho" một chạm mở form sạch giữ filter/sort/page/cột; quick action chi tiết kho đi thẳng đích kèm `warehouse`; dòng SKU/lô/tồn mở thẻ kho/tạo phiếu giữ SKU + kho.
- P1 module/core: tab/bộ lọc/kỳ hợp lệ được nhớ khi URL không khai báo; quay lại/F5 giữ trạng thái; URL/deep link rõ ràng thắng bộ nhớ; giảm `>= 50%` thao tác chọn lại; không phá route/ID/script QA hiện có; phần chưa làm ghi Not Run rõ, không tự đánh Done.
- Chất lượng chung: Desktop `1440×1000` + Mobile `390×844` đạt `overflow=0`, touch `>= 40px`, 0 raw key/emoji, parity i18n, copy nghiệp vụ, stable ID duy nhất, 0 diff API/DB/migration/permission, backend suite trên PostgreSQL/Redis thật pass, một TR canonical duy nhất của sprint nhúng ảnh luồng E2E.
