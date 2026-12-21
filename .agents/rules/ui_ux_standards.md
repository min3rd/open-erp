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
