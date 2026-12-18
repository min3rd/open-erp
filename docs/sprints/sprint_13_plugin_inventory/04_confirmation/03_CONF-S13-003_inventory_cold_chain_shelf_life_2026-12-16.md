# [CONF-S13-003] Đề Xuất Phạm Vi & Tiêu Chí Nghiệm Thu — Kho Lạnh, Thời Hạn Bảo Quản & Cận Hạn (`plugins/inventory`), 2026-12-16

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | CONF-S13-003 / Confirmation — đề xuất scope mới (Bước 04) / Sprint-Pack `sprint_13_plugin_inventory`, `plugins/inventory` |
| Trạng thái / phiên bản / cập nhật | **Draft — nguồn yêu cầu trực tiếp người dùng 2026-12-16; approval khách hàng Pending; PM không tự ký** / **1.0** / 2026-12-16 |
| Owner / reviewer | `sdlc-ba` (ghi nhận & truy vết) / Reviewer độc lập **Pending**; khách hàng **chưa xác nhận**; PM giữ quyền reserve ID và quyết gate |
| Nguồn yêu cầu / người quyết định | Người dùng trực tiếp (Chủ dự án) trong phiên chính 2026-12-16. BA ghi nhận thành AC đo được; **không** tự ký duyệt, **không** coi đề xuất này là cam kết đã chốt. |
| Đầu vào | [00_READING_GUIDE.md](../00_READING_GUIDE.md) 1.5 §6/§9/§9.1 · [CONF-S13-001](./01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (APPROVED 2026-11-15, baseline — giữ nguyên; `AC-16` hiện **Not Run**) · [CONF-S13-002](./02_CONF-S13-002_inventory_scope_delta_2026-12-16.md) 2.0 (Owner-directed, ranh giới UI/input; §6.4 mục 7) · [ANL-S13-001](../02_analysis/01_ANL-S13-001_inventory_workflows.md) 0.6 **dòng 319** (ý tưởng duy nhất: "Nhiệt độ/Độ ẩm kho lạnh (`NUMBER`)" trong cột tùy biến động của `Warehouse / Bin & SKU Master`) · [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) 0.6 §14 (không có nội dung kho lạnh/hạn dùng) · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) 4.7 §11.9 · **code đã đọc trực tiếp**: `plugins/inventory/src/main/java/com/vn9melody/openerp/plugins/inventory/service/InventoryPostingService.java:360-367`, `.../service/ReportService.java:141-147,530,556-557` · [agent_ba.md](../../../../.agents/rules/agent_ba.md) · [documentation_standards.md](../../../../.agents/rules/documentation_standards.md) |
| Đọc trước / đọc tiếp | Đọc trước: `CONF-S13-001` 1.0 (đặc biệt `AC-05`, `AC-08`, `AC-16`, `AC-22`), `CONF-S13-002` 2.0 §6.1/§6.4, `ANL-S13-001` dòng 319, reading guide §6/§9.1. Đọc tiếp (đều đi qua PM, không giao thẳng): PM reserve/xác nhận ID `FEAT-76` + `TASK-676/677/678` → Architect lập `DES-*` dạng **Draft/Proposed** → **khách hàng xác nhận scope mới** → Developer code → QA cập nhật **một TR canonical** `TR-S13-001` bản mới → PM gate `REV-S13-*`. |

> [!IMPORTANT]
> Đây là **đề xuất scope mới**, không phải chữ ký phê duyệt sản phẩm. Trạng thái là `Draft`, approval khách hàng `Pending`. Nghiệm thu `CONF-S13-001` 1.0 (`APPROVED`) chỉ áp dụng cho `Q1`–`Q13`/`AC-01`..`AC-23`, **không** tự động duyệt nội dung trong tệp này. Theo nguyên tắc dự án, nghiêm cấm chuyển sang code khi Confirmation Checklist chưa được khách hàng phê duyệt rõ ràng: **DESIGN được phép tiến hành dạng Draft/Proposed; CODE bị BLOCKED** cho đến khi có nguồn xác nhận cụ thể (người / thời điểm / nội dung / phiên bản). PM không tự ký thay khách hàng.

---

## 1. Nguồn, baseline & khoảng trống hiện tại

| Hạng mục | Nội dung |
| :--- | :--- |
| Nguồn yêu cầu trực tiếp | Người dùng (Chủ dự án), phiên chính 2026-12-16: cần quản trị **thuộc tính nhiệt của kho** (ambient/chilled/frozen + khoảng nhiệt độ) và cảnh báo khi nhận/ghi sổ ngoài khoảng; **thời hạn bảo quản theo SKU/nhóm hàng** với ngày hết hạn suy từ ngày sản xuất, phân biệt best-before và hard expiry, hiển thị số ngày còn lại; **cảnh báo cận hạn theo SKU/nhóm** với quét định kỳ thay vì phát mỗi lần ghi sổ. |
| Mức độ hiện có trong tài liệu | `ANL-S13-001` dòng 319 chỉ nêu một ví dụ tùy biến động: "Nhiệt độ/Độ ẩm kho lạnh (`NUMBER`)" trong bảng `Warehouse / Bin & SKU Master`. `CONF-S13-001` 1.0, `CONF-S13-002` 1.0/2.0, `DES-UI` 0.6 §14 và mã nguồn **chưa có** quy tắc nghiệp vụ nào cho ba nhóm trên. |
| Hiện trạng code (đã đọc, không kế thừa summary) | `InventoryPostingService.java:360-367`: mỗi lần ghi sổ có `lot.expiryDate` đều publish `LOT_NEAR_EXPIRY` — **không theo ngưỡng cấu hình, không quét định kỳ, có khả năng phát nhiều lần cho cùng một lô**. `ReportService.java:141-147`: lọc cận hạn bằng `plusDays(7)` **hardcode**, trong khi cấu hình `nearExpiryDays` đã hiện diện ở `:530` và `:556-557` (mảng `near_expiry_days`) → giá trị cấu hình không được dùng thực tế. |
| Baseline scope | `CONF-S13-001` 1.0 (`Q1`–`Q13`, `AC-01`..`AC-23`) **giữ nguyên**; `CONF-S13-002` 1.0/2.0 (`AC-24`..`AC-33`) **giữ nguyên**; bản này **đề xuất bổ sung** `AC-S13-003-01`..`03` và không xóa/sửa AC cũ. `AC-16` (cảnh báo `in-app-notification`) hiện **Not Run** theo reading guide §6 — `AC-S13-003-03` yêu cầu **nghiệm thu lại AC-16** trong luồng cận hạn. |
| Baseline kỹ thuật | Branch `feat/sprint-13-plugin-inventory`; `TR-S13-001` 4.7 §11.9 là verdict hiện hành; DB QA `openerp_qa_s13` (PostgreSQL thật) + Redis thật, tenant `42b58388-17a7-4258-8f57-e36d98477c09`. Không restart/reset DB, không tạo TR thứ hai. |
| Ranh giới với `CONF-S13-002` 2.0 | AC-29..AC-33 chỉ là căn chỉnh UI/input trên item đã có; **không** dùng để chứa tạm nghiệp vụ kho lạnh/hạn dùng. Mọi rule nhiệt độ/hạn trong tệp này là scope mới, chờ approval. |

---

## 2. Phạm vi đề xuất

### 2.1. Đề xuất đưa vào scope (khi được khách hàng xác nhận)

1. **Thuộc tính nhiệt của kho**: phân loại `AMBIENT`/`CHILLED`/`FROZEN` trên master data Kho kèm khoảng nhiệt độ (min/max, đơn vị °C) do cấu hình tenant; kiểm tra khi nhận hàng và khi ghi sổ, phát cảnh báo/ từ chối theo quy tắc được chốt.
2. **Thời hạn bảo quản theo SKU/nhóm hàng**: chính sách `shelf_life` (số ngày/tháng) gắn SKU hoặc nhóm; suy `expiry_date` từ `mfg_date`; phân biệt **best-before** (gợi ý FEFO, không chặn) và **hard expiry** (chặn xuất/giao sau hạn); hiển thị số ngày còn lại trên bảng/drawer.
3. **Cảnh báo cận hạn theo SKU/nhóm**: ngưỡng `near_expiry_days` cấu hình được (theo SKU/nhóm, có giá trị mặc định do khách hàng chốt), **quét định kỳ** (scheduler) thay vì phát theo từng lần ghi sổ; sự kiện outbox → `in-app-notification`, có idempotency để không nhân đôi; **nghiệm thu lại `AC-16`**.

### 2.2. Không nằm trong đề xuất này

- Dùng **biểu mẫu động `plugins/form` / `AC-22` làm nơi chứa tạm** các trường nhiệt độ, `mfg_date`, `shelf_life`, `best_before`/`hard_expiry`, `near_expiry_days`. Đây là dữ liệu lõi cần schema/entity đăng ký Entity Registry và quy tắc backend, không phải custom field tùy biến; nghiêm cấm lạm dụng AC-22 (đang ở backlog theo reading guide §6).
- Thiết bị/IoT cảm biến nhiệt thực tế, giám sát nhiệt độ liên tục theo thời gian (logging thời gian thực) — chỉ xử lý giá trị nhiệt đo được tại thời điểm nhận/ghi sổ.
- Tự động hủy/hủy sổ lô hết hạn, bút toán GL/hóa đơn, hoặc luồng kiểm định y tế/dược đi kèm (nếu cần mở item riêng, không gộp).
- Mở rộng sang Core/shared toast, notification center (không đổi attendance/notification), hoặc REST liên plugin (NGHIÊM CẤM #24).

---

## 3. Ba tiêu chí đề xuất (`AC-S13-003-01`..`03`)

Quy ước: **Expected** là tiêu chí đo được sau approval; **Hiện trạng** là cơ sở từ nguồn/code 2026-12-16; **Evidence** là bằng chứng QA phải nộp trong **một TR canonical**; **Mode** luôn gồm Desktop và Mobile khi có giao diện; **Owner** là item PM reserve dự kiến (chưa giao trực tiếp). Mọi giá trị ngưỡng đánh dấu `[CẦN XÁC NHẬN]` phải do khách hàng chốt, BA không tự quyết.

### AC-S13-003-01 — Thuộc tính nhiệt kho & cảnh báo nhận/ghi sổ ngoài khoảng (đề xuất item `TASK-676`)

| Thuộc tính | Nội dung |
| :--- | :--- |
| Expected | Master Kho có thuộc tính phân loại `storage_temperature_class` = `AMBIENT`/`CHILLED`/`FROZEN` kèm khoảng nhiệt độ `[min °C, max °C]` (enum Java đồng bộ 1-1 enum TS, giá trị/đơn vị `[CẦN XÁC NHẬN]`), lưu theo tenant, đăng ký Entity Registry, không DDL runtime. Khi nhận hàng và khi ghi sổ phiếu (`PN`/`PX`/`PC`/`KK`), giá trị nhiệt đo được so với khoảng: ngoài khoảng → phát thông báo qua outbox với mã `code` `UPPER_SNAKE_CASE` (hành vi chặn hay chỉ cảnh báo `[CẦN XÁC NHẬN]`), kèm `params` i18n; có `audit` thay đổi cấu hình nhiệt. Không tin khoảng/tenant do client gửi cho mutation. |
| Hiện trạng (2026-12-16) | Chỉ có một ý tưởng ở `ANL-S13-001:319` ("Nhiệt độ/Độ ẩm kho lạnh (`NUMBER`)") trong cột tùy biến động; `CONF`/`DES`/code không có entity, enum, rule hay thông báo nào. |
| Evidence | Ảnh form master kho có phân loại + khoảng (Desktop + Mobile); JUnit5+RestAssured trên PG/Redis thật: lưu đúng tenant, enum parity, so sánh trong/ngoài khoảng, mutation gửi khoảng giả bị từ chối; outbox event + notification có `code`/`params` i18n; audit log thay đổi cấu hình; 0 emoji/raw key, 0 `.spec.ts`. |
| Mode | Desktop + Mobile (đọc/cấu hình kho trên mobile ở mức tra cứu; thao tác ghi sổ theo luồng hiện có) |
| Owner | `TASK-676` (dự kiến, PM reserve); Architect thiết kế `DES-DB/DES-API/DES-UI` dạng **Draft/Proposed**; Developer/QA chỉ sau approval. |
| Nguồn / truy vết | Yêu cầu trực tiếp 2026-12-16 → `ANL-S13-001:319` → `CONF-S13-001/AC-03,AC-05,AC-16` → **CONF-S13-003/AC-S13-003-01**. |

### AC-S13-003-02 — Thời hạn bảo quản, suy hạn từ `mfg_date`, phân biệt best-before/hard expiry (đề xuất item `TASK-677`)

| Thuộc tính | Nội dung |
| :--- | :--- |
| Expected | SKU hoặc nhóm hàng có chính sách `shelf_life` (số ngày/tháng `[CẦN XÁC NHẬN]`) và loại hạn `BEST_BEFORE`/`HARD_EXPIRY` (enum Java↔TS 1-1, i18n 100%). Nhập lô có `mfg_date` → hệ thống **suy** `expiry_date` theo chính sách (cho phép ghi đè có lý do/audit `[CẦN XÁC NHẬN]`); `BEST_BEFORE` chỉ ưu tiên FEFO, **không chặn** xuất; `HARD_EXPIRY` **chặn** xuất/giao khi quá hạn với mã lỗi `UPPER_SNAKE_CASE`. Bảng/drawer hiển thị số ngày còn lại (`remaining_days`) theo định dạng/i18n, không UUID thô. **Không** lưu các trường này qua `AC-22` form động. |
| Hiện trạng (2026-12-16) | `expiry_date` đã tồn tại trên lô và FEFO dùng ngày này, nhưng không có `mfg_date → expiry_date` derivation, không phân biệt best-before/hard expiry, không hiển thị số ngày còn lại; `ANL-S13-001:319` chỉ nhắc "hạn sử dụng" như ví dụ tùy biến. |
| Evidence | Ảnh form SKU/nhóm có `shelf_life` + loại hạn và dòng lô hiển thị `remaining_days` (Desktop + Mobile); test backend suy hạn đúng từ `mfg_date`, FEFO ưu tiên best-before, chặn hard expiry quá hạn, ghi đè có audit; DOM assert 0 UUID thô/emoji/raw key; static check 0 dùng `AC-22` làm nơi chứa; JUnit5+RestAssured PG/Redis thật. |
| Mode | Desktop + Mobile |
| Owner | `TASK-677` (dự kiến, PM reserve); Architect thiết kế dạng **Draft/Proposed**; code sau approval. |
| Nguồn / truy vết | Yêu cầu trực tiếp 2026-12-16 → `ANL-S13-001:319` → `CONF-S13-001/AC-03,AC-08,AC-11,AC-15,AC-22` (ranh giới: **không** dùng form động) → **CONF-S13-003/AC-S13-003-02**. |

### AC-S13-003-03 — Ngưỡng `near_expiry_days` theo SKU/nhóm, quét định kỳ, outbox → notification, nghiệm thu lại `AC-16` (đề xuất item `TASK-678`)

| Thuộc tính | Nội dung |
| :--- | :--- |
| Expected | Cấu hình `near_expiry_days` áp dụng **theo SKU hoặc nhóm hàng** (giá trị mặc định do khách hàng chốt `[CẦN XÁC NHẬN]`), thay cho `plusDays(7)` hardcode. Cơ chế **quét định kỳ** (scheduler theo chu kỳ `[CẦN XÁC NHẬN]`) đánh giá lô cận hạn; **không** publish `LOT_NEAR_EXPIRY` ở mỗi lần ghi sổ (`InventoryPostingService.java:360-367` phải bỏ/bớt phát). Sự kiện qua outbox → `in-app-notification`, có idempotency (không nhân đôi cho cùng lô/ngày), `code` `UPPER_SNAKE_CASE` + `params` i18n, tenant-scoped. **`AC-16` phải được nghiệm thu lại** (hiện `Not Run`) trong luồng cận hạn này; giữ nguyên các luồng cảnh báo khác của `AC-16` (tồn dưới `Min`, chuyển kho `In-Transit` quá hạn) nếu QA chạy lại. |
| Hiện trạng (2026-12-16) | `InventoryPostingService.java:360-367`: phát `LOT_NEAR_EXPIRY` cho **mọi** lô có `expiryDate` khi ghi sổ (không ngưỡng, không định kỳ, dễ trùng). `ReportService.java:141-147`: lọc cận hạn bằng `plusDays(7)` cứng bất chấp `nearExpiryDays` đã có ở `:530` / mảng `near_expiry_days` ở `:556-557`. `AC-16` = `Not Run`. |
| Evidence | Ảnh cấu hình ngưỡng theo SKU/nhóm + notification nhận được (Desktop + Mobile); test PG/Redis thật: thay ngưỡng → danh sách cận hạn đổi đúng, chạy scheduler 2 lần không nhân đôi event, bỏ phát theo từng posting; API 4 khuôn mẫu, `code`/`params` i18n; TR canonical ghi verdict `AC-16` **Pass/Blocked** kèm ảnh luồng thật; 0 REST liên plugin, 0 SQL chuỗi, không H2. |
| Mode | Desktop + Mobile (cấu hình/xem cảnh báo; mobile tối giản theo `AC-16`) |
| Owner | `TASK-678` (dự kiến, PM reserve); Architect thiết kế dạng **Draft/Proposed**; code sau approval. |
| Nguồn / truy vết | Yêu cầu trực tiếp 2026-12-16 → `InventoryPostingService.java:360-367`, `ReportService.java:141-147,530,556-557` → `CONF-S13-001/AC-16` (Not Run) → **CONF-S13-003/AC-S13-003-03**. Dependency: plugin `in-app-notification` fixture/đối tác (PM điều phối), tương tự backlog `AC-16` tại reading guide §6. |

---

## 4. Ánh xạ item, cổng & điều kiện triển khai

| AC đề xuất | Item PM reserve dự kiến | Ghi chú |
| :--- | :--- | :--- |
| `AC-S13-003-01` | `TASK-676` | Thuộc tính nhiệt kho + khoảng + cảnh báo nhận/ghi sổ |
| `AC-S13-003-02` | `TASK-677` | Shelf-life, suy hạn từ `mfg_date`, best-before vs hard expiry, remaining days |
| `AC-S13-003-03` | `TASK-678` | `near_expiry_days` theo SKU/nhóm, quét định kỳ, outbox→notification, retest `AC-16` |
| Tổng thể | `FEAT-76` | Feature tổng; dẫn link 3 task con, **không tự tính Done** khi task con chưa xong |

> Các ID `FEAT-76` / `TASK-676` / `TASK-677` / `TASK-678` là ** reservation dự kiến của PM** cho scope mới; tại thời điểm viết chưa có file tương ứng trong `07_items/`. BA **không tự tạo item**, **không tự cấp số** và **không giao thẳng** cho Developer/QA — mọi handoff đi qua PM.

| Cổng | Quyết định |
| :--- | :--- |
| Thiết kế | Architect **được phép** lập `DES-DB/DES-API/DES-UI` dạng **Draft/Proposed** để làm rõ field, enum, rule và trade-off; không đánh `Approved`, không tự duyệt thay khách hàng. |
| Code | **BLOCKED**. Không sửa `src/`, không migration/DDL, không đổi API spec/UI design đã chốt cho đến khi có nguồn xác nhận khách hàng (người / thời điểm / nội dung / phiên bản) ghi trong mục xác nhận bên dưới. |
| Kiểm thử | Chưa `Not Run` cho AC mới. Khi được mở, QA cập nhật **một TR canonical** `TR-S13-001` bản mới (giữ lịch sử 4.7), ảnh luồng end-to-end, Dual-Mode, PG/Redis thật; nghiệm thu lại `AC-16`. |
| Đóng Sprint | Không đóng Sprint khi còn item `Critical`/`High` mở; scope mới chưa approval → không tính Done, không tự ký. |

### Mục xác nhận khách hàng (để trống cho đến khi có nguồn thật)

| Người xác nhận | Thời điểm | Nội dung xác nhận | Phiên bản/ID | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| — chưa có — | — | Chưa có nguồn xác nhận cho `AC-S13-003-01..03` | — | **Pending** (không tự điền, không tự ký) |

---

## 5. Giả định, câu hỏi mở & rủi ro (chờ khách hàng, BA không tự quyết)

| # | Câu hỏi / rủi ro | Tác động | Hướng xử lý |
| :-- | :--- | :--- | :--- |
| 1 | Khoảng nhiệt độ cụ thể cho `AMBIENT`/`CHILLED`/`FROZEN` là bao nhiêu, đơn vị/độ lệch cho phép? | `AC-S13-003-01` | Để `[CẦN XÁC NHẬN]`; Designer đề xuất cấu hình theo tenant, không hardcode số. |
| 2 | Ngoài khoảng thì **chặn ghi sổ** hay **chỉ cảnh báo**? Ai được phép override? | `AC-S13-003-01` | Chờ quyết định; mặc định thiết kế nghiêng về cảnh báo + audit, không tự chặn nghiệp vụ. |
| 3 | `shelf_life` tính theo ngày hay tháng; có cho phép ghi đè `expiry_date` khi nhập lô không? | `AC-S13-003-02` | Chờ quyết định; nếu ghi đè thì bắt buộc lý do + audit. |
| 4 | Phân loại `BEST_BEFORE` vs `HARD_EXPIRY` áp dụng cho SKU hay nhóm, ưu tiên khi cả hai cùng đặt? | `AC-S13-003-02` | Chờ quyết định; thiết kế hỗ trợ override SKU lên nhóm. |
| 5 | Ngưỡng `near_expiry_days` mặc định và chu kỳ quét định kỳ là bao nhiêu (giờ/ngày)? | `AC-S13-003-03` | Chờ quyết định; thay `plusDays(7)` hardcode bằng cấu hình. |
| 6 | Fixture `in-app-notification` và đối tác nhận notification sẵn sàng chưa (tương tự backlog `AC-16`)? | `AC-S13-003-03` | Dependency Core/PM; nếu thiếu ghi Blocked, không đánh Pass khống. |
| 7 | Dữ liệu lô cũ (đã có `expiry_date`, thiếu `mfg_date`) xử lý ra sao khi áp dụng derivation? | `AC-S13-003-02` | Chờ quyết định migration/backfill; không DDL runtime, không mất dữ liệu tenant. |
| 8 | Việc bỏ phát `LOT_NEAR_EXPIRY` theo posting có ảnh hưởng luồng/outbox consumer nào hiện có không? | `AC-S13-003-03` | Architect rà soát consumer trong thiết kế Draft; ghi rõ compatibility. |

---

## 6. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-16 | `sdlc-ba` | Ghi nhận yêu cầu trực tiếp người dùng 2026-12-16 thành 3 AC đề xuất (`AC-S13-003-01`..`03`): thuộc tính nhiệt kho + cảnh báo nhận/ghi sổ; shelf-life/suy hạn/best-before vs hard expiry; ngưỡng cận hạn theo SKU/nhóm + quét định kỳ + outbox→notification + retest `AC-16`. Ánh xạ item dự kiến `FEAT-76` + `TASK-676/677/678`; khẳng định không dùng `AC-22` làm nơi chứa tạm; ghi gate DESIGN Draft/Proposed được phép, CODE BLOCKED đến khi khách hàng xác nhận. | **Draft — approval khách hàng Pending; PM không tự ký.** |

---

## 7. Đọc trước / đọc tiếp

- **Đọc trước:** `CONF-S13-001` 1.0 (`AC-05`, `AC-08`, `AC-16`, `AC-22`), `CONF-S13-002` 2.0 §6.1/§6.4 (ranh giới UI/input), `ANL-S13-001:319`, `00_READING_GUIDE.md` §6/§9.1, `InventoryPostingService.java:360-367`, `ReportService.java:141-147,530,556-557`.
- **Đọc tiếp (qua PM):** PM reserve/xác nhận `FEAT-76` + `TASK-676/677/678` và cập nhật `00_READING_GUIDE.md` §5/§9 → Architect lập `DES-DB/DES-API/DES-UI` dạng **Draft/Proposed** → **khách hàng xác nhận scope (mục xác nhận §4)** → Developer code (chỉ sau approval) → QA cập nhật **một TR canonical** `TR-S13-001` bản mới, retest `AC-16` → PM `REV-S13-*` gate. Không tạo TR thứ hai, không tự ký approval/QA.
