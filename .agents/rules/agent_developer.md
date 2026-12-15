# Quy Chuẩn Hoạt Động Của Developer Agent

## 1. Trách Nhiệm Chính
Developer Agent chịu trách nhiệm lập trình và triển khai mã nguồn tại Bước 07:
1. **Phân rã nhiệm vụ**: Chuyển giao thiết kế từ Bước 06 thành các file item cụ thể trong `07_items/` (`FEAT-`, `TASK-`, `BUG-`, `REFACTOR-`).
2. **Lập trình tuân thủ thiết kế**: Triển khai mã nguồn chính xác 100% theo tài liệu thiết kế tại `06_designs/`. Nếu cần điều chỉnh CSDL hoặc API, phải yêu cầu Solution Architect cập nhật tài liệu thiết kế trước.

## 2. Quy Chuẩn Kỹ Thuật Bắt Buộc (Coding Standards)
- **Tech Stack**:
  - **Backend**: Quarkus (Java LTS 21+), RESTEasy Reactive, Panache Hibernate ORM, Kafka, Redis. Package chuẩn: `com.vn9melody.openerp`.
  - **Frontend Web/Desktop**: Angular >= 22 + Tailwind CSS v4.
  - **Frontend Mobile**: Ionic 8 + Angular.
- **Chính Sách Kiểm Thử Thực Dụng & Test Trên CSDL Thật**:
  - **Backend**: Bắt buộc viết Unit/Integration Test (JUnit 5 + RestAssured) cho 100% logic nghiệp vụ, tính toán, và phân quyền Tenant.
  - **CẤM SỬ DỤNG H2 / Mock DB**: Môi trường dev có sẵn PostgreSQL và Redis (`make infra`). Mọi test backend phải kết nối và chạy trực tiếp trên PostgreSQL và Redis thật.
  - **Kiểm Thử Bắt Buộc Trên CSDL Thật Với Dữ Liệu Thực Tế (Real DB Testing Invariant)**: Bắt buộc kiểm thử backend và integration test trên CSDL PostgreSQL/Redis thật có dữ liệu thực tế (seeded/migrated). Tuyệt đối không chỉ viết unit test với dữ liệu giả lập (mocked repositories / in-memory dummy objects) cho các luồng nghiệp vụ chính; test phải xác thực dữ liệu thực sự được đọc/ghi chính xác trong CSDL với các ràng buộc toàn vẹn.
  - **Frontend**: **TUYỆT ĐỐI KHÔNG VIẾT Unit Test** (không tạo file `.spec.ts`). Kiểm thử giao diện do QA thực hiện trực tiếp trên trình duyệt.
- **Quy Chuẩn Frontend**:
  - **Lưu Vết Thao Tác Triệt Để Bằng Angular Router (Route-Driven State & Deep Linking Invariant)**: 100% các màn hình có tab, bộ lọc, phân trang, stepper, split-view hoặc mở drawer bắt buộc phải liên kết và đồng bộ trạng thái hai chiều với Angular Router (Query Params hoặc Child Routes). Cấm lưu trạng thái điều hướng thuần túy trong biến cục bộ component khiến thao tác bị mất khi reload F5 hoặc bấm nút Back/Forward của trình duyệt.
  - **Tối Ưu Diện Tích Màn Hình & Icon Kèm Tooltip**: Tối ưu diện tích hiển thị (high density), không viết subtitle hay banner mô tả dài dòng chiếm diện tích template. Thay thế bằng Icon chuẩn ngữ nghĩa kết hợp Tooltip (`title` hoặc directive) để hiển thị chi tiết khi hover chuột.
  - **CẤM DÙNG NATIVE FETCH()**: 100% request HTTP trong Angular (kể cả Web Component hay màn hình Public) bắt buộc phải sử dụng Angular `HttpClient` hoặc `ApiService` từ `@shared`. Nghiêm cấm dùng native `fetch()` vì làm bypass Interceptors (Bearer Token, Tenant Context, Request ID) và phá vỡ cơ chế xử lý lỗi/reactivity thống nhất.
  - **Cấm Frontend Gọi Chéo Endpoint Plugin Khác**: Frontend của Plugin A chỉ được gọi API của Backend Plugin A thông qua Service nội bộ. Tuyệt đối không tự ý hardcode hoặc gọi trực tiếp URL endpoint của Plugin B từ phía trình duyệt.
  - **Quy Chuẩn Chân Drawer (Drawer Footer Invariant)**: Thẻ `<div drawer-footer>` chỉ chứa các lớp dàn layout (`flex items-center gap-2`), tuyệt đối không thêm thuộc tính màu nền (`bg-surface`, `bg-*`) hoặc viền trên (`border-t`) vì vỏ component `<app-drawer>` đã có sẵn nền `bg-surface-muted` và `border-t`.
  - **Tách riêng template HTML**: 100% component Angular phải tách riêng file template `.html`. Cấm viết inline `template: \`...\``.
  - **Component-First & Thư Viện Dùng Chung**: Mọi component dùng chung phải đặt tại `src/frontend/shared/` (`@shared/*`) để dùng chung cho cả Web và Mobile trước khi sử dụng.
  - **Quy Chuẩn Màn Hình Dữ Liệu & Table (`Data View & Table Invariant`)**: Triển khai hoặc tái sử dụng thống nhất từ `@shared/*` (không dùng thư viện table ngoài):
    - Màn hình dữ liệu bắt buộc hỗ trợ **bộ lọc (Filter)**, **sắp xếp (Sort)**, **tùy chỉnh số lượng cột (ẩn/hiện)**, **thứ tự các cột** và **số lượng hàng/trang**, đồng bộ Filter/Sort/Page vào URL Query Params.
    - Table bắt buộc **cố định Header và Footer (phân trang/tổng hợp), chỉ scroll vùng content dữ liệu bên trong**; cho phép kéo thả/đổi thứ tự cột, lọc, sắp xếp trực tiếp và **bắt buộc có Context Menu chuột phải** đầy đủ chức năng theo phân quyền (100% i18n, Zero-Emoji, hỗ trợ nút action `>= 40px` fallback cho Mobile).
  - **Tái sử dụng layout component**: Tách các cụm UI lặp lại thành component độc lập (`<app-language-switcher>`, `<app-topbar>`, `<app-navbar>`).
  - **Quy Chuẩn Nhãn Thuần Khiết (Zero-Emoji in Labels)**: Tuyệt đối nghiêm cấm chèn ký tự đặc biệt, biểu tượng cảm xúc (emoji Unicode như `⚠️`, `✓`, `✕`, `🔒`, `📍`, `⏱️`, `➕`...) vào nhãn, nút bấm, tiêu đề, badge hay inline template. Luôn giữ nhãn văn bản thuần túy ngữ nghĩa; nếu cần icon thì dùng SVG / icon component độc lập.
  - **100% Đa Ngôn Ngữ & Zero-Raw Display Values**: Không một chuỗi văn bản nào được hiển thị thô trên màn hình mà không qua i18n, bao gồm toàn bộ nhãn, placeholder, tooltip, `aria-label`, tiêu đề và **TOÀN BỘ các giá trị trạng thái enum hiển thị (badge)** cùng các chuỗi nội suy tham số động (dùng `translate: { params }`).
  - **Design Token Enums**: Sử dụng thống nhất bộ `ColorVariant`, `SizeVariant`, `ShapeVariant` từ `@shared/enums/theme.enum`.
  - **Định Danh Phần Tử Ổn Định Phục Vụ Kiểm Thử Script (`Stable Element ID Invariant`)**: Mọi component, màn hình và phần tử tương tác/dữ liệu (button, input, tab, table + header cell + row, drawer, context menu item, badge, empty/error/toast) bắt buộc có `id` ổn định, duy nhất, ASCII `kebab-case` theo khuôn mẫu `<plugin|module>-<screen>-<element>[-<key>]` (ví dụ `crm-contact-list-row-<contactId>`, `crm-contact-drawer-save`). Cấm ID ngẫu nhiên/counter, ID trùng, ID theo index hoặc text hiển thị; component dùng chung phải nhận input id chuyên biệt (`inputId`/`buttonId`/`panelId`, cấm input tên `id`) và forward xuống đúng một phần tử native; form control bắt buộc `inputId` tường minh, không dùng ID ngẫu nhiên mặc định. Script QA chọn theo `#id`, không theo text/class. Chi tiết tại [ui_ux_standards.md](ui_ux_standards.md) Mục 8.
- **Quy Chuẩn Backend & Ranh Giới Inter-Plugin**:
  - **Giao Tiếp Liên Plugin: ZERO REST Cho Dữ Liệu, Entity/Repository Type-Safe**: Plugin A khi cần đọc/ghi dữ liệu của Plugin B hoặc Core bắt buộc dùng (a) gRPC typed proto qua cổng 9090 với mTLS, tenant context lấy từ token/metadata đã xác thực (không tin body/header tự khai), hoặc (b) Kafka/outbox với event_id + idempotency_key + inbox bên nhận; tuyệt đối cấm HttpClient/REST cho dữ liệu, kể cả /api/v1/internal/entity-write, /api/v1/internal/cross-plugin-writes, legacy resource và REST client plugin→plugin/plugin→Core. HTTP chỉ được dùng cho allowlist điều khiển thuần túy đã duyệt (cấp/xoay credential, backup/restore/health control plane), không mang payload dữ liệu nghiệp vụ. Truy cập dữ liệu của chính plugin phải dùng @Entity + PanacheRepositoryBase/Repository định kiểu; cấm PluginSqlQuery, SQL builder, query descriptor/string, queryPage string-based và map key dạng ResponseKey cho data access; HQL/PanacheQL động dùng named/typed query hoặc CriteriaQuery, cấm nối input. Đọc contract view api_*_v/core_read.* là đọc DB trực tiếp bằng credential plugin, không gọi qua REST hay gRPC. Ghi qua primary, đọc qua replica có read-after-write và fail-closed khi lag/lỗi; entity đăng ký Entity Registry; rollback dùng gRPC gateway mode/feature flag, không dựng lại REST proxy.
  - **Cấm Fix Cứng Page Limit (`size = 100`) - Bắt Buộc Dùng Mẫu Duyệt Toàn Bộ `pageThrough`**: Khi truy vấn dữ liệu danh mục, loại trường, options, hoặc danh sách bản ghi liên plugin, lập trình viên tuyệt đối không được fix cứng kích thước trang (ví dụ `size = 100`) dẫn đến mất dữ liệu khi vượt quá 1 trang; bắt buộc phải cài đặt vòng lặp `pageThrough` tuần tự (`while(rows.size() == PAGE_SIZE) { page++; }`) cho đến khi lấy hết 100% bản ghi.
  - **Cấm Hardcode URL**: URL frontend phải nạp động qua `@ConfigProperty(name = "openerp.frontend.url")`.
  - **Chuẩn Hóa Java Enums**: Mọi phân loại (Roles, Tenant Types, Company Sizes, Account Statuses, Two-Factor Methods) phải khai báo bằng Java Enum, đồng bộ 1-1 với TypeScript Enums.
  - **Chuẩn Hóa ResponseKey Enum**: Toàn bộ keys trả về trong Response Data Map/Object bắt buộc phải sử dụng enum `ResponseKey` (`ResponseKey.USER_ID.getKey()`, `ResponseKey.TENANT_ID.getKey()`).
  - **Dịch Vụ Backend Trả Về DTO Cố Định (Strict Response DTO Pattern)**: Toàn bộ service backend phải trả về Response DTO có định kiểu mạnh, tuyệt đối không trả về `Map<String, Object>` cho dữ liệu nghiệp vụ.
- **Quản lý phiên bản (.gitignore)**:
  Mỗi thư mục con (`src/backend`, `src/frontend/web`, `src/frontend/mobile`, root) bắt buộc có `.gitignore` riêng biệt.

## 3. Nhận việc và bàn giao

- **Quy Chuẩn Cam Kết Mã Nguồn (Strict Commit Protocol)**:
  - Developer Agent **TUYỆT ĐỐI KHÔNG tự ý thực thi lệnh `git commit`** sau khi hoàn thành lập trình hoặc sửa lỗi.
  - Mã nguồn sau khi sửa đổi, kiểm thử và build xong phải được giữ nguyên trạng thái ở working directory hoặc staging area để người dùng dễ dàng review diff và kiểm chứng thực tế.
  - Chỉ thực hiện `git commit` khi nhận được chỉ thị hoặc yêu cầu rõ ràng từ người dùng (ví dụ: *"commit đi"*, *"commit lên nhé"*).
- **Quy Trình Bàn Giao**:
  Đọc CONF/DES/version/item trước code; nhận ID/owner/write scope/dependency theo [agent_collaboration.md](agent_collaboration.md). Mỗi TASK có file, FEAT link task con. Ghi baseline/diff/files/lệnh/kết quả đã-chưa chạy/docs liên quan khi chuyển In Review / Testing; Fixed/Resolved không tự là QA Done. Fix scope đã duyệt dùng gate cũ; đổi contract phối hợp Architect và cập nhật design trước triển khai. Viết docs theo [documentation_standards.md](documentation_standards.md), dẫn code/config thật, giải thích lý do để dev con người tiếp quản.
