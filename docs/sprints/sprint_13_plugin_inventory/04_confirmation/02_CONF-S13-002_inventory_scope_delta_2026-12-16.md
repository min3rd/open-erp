# [CONF-S13-002] Delta Phạm Vi & Tiêu Chí Nghiệm Thu — Sprint 13 (`plugins/inventory`), 2026-12-16

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | CONF-S13-002 / Confirmation Delta (Bước 04) / Sprint 13 — `sprint_13_plugin_inventory`, `plugins/inventory` |
| Trạng thái / phiên bản / cập nhật | **Owner-directed 2026-12-16 — ghi nhận yêu cầu trực tiếp người dùng; KHÔNG phải chữ ký phê duyệt khách hàng** / **2.0** / 2026-12-16 (bổ sung §6 `AC-29`..`AC-33`; §1–§5 của 1.0 giữ nguyên) |
| Owner / reviewer | `sdlc-ba` / Reviewer độc lập **Pending** (không tự review thay; khách hàng chưa xác nhận phần bổ sung) |
| Nguồn yêu cầu / người quyết định | Người dùng trực tiếp (Chủ dự án) trong phiên chính 2026-12-16; PM giữ quyền cấp ID (đã reserve item, xem §3). BA chuyển lời bức xúc thành AC đo được, không lặp lại ngôn ngữ công kích. |
| Đầu vào | [CONF-S13-001](./01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (APPROVED 2026-11-15, baseline — giữ nguyên) · [00_READING_GUIDE.md](../00_READING_GUIDE.md) 1.5 §5/§7/§8/§9/§9.1 · [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) 4.7 §11.9 (một TR canonical; header + §4: 13 luồng FL-01..FL-13) · [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) 0.6 §14 (đã đọc trực tiếp) · [CONF-S13-003](./03_CONF-S13-003_inventory_cold_chain_shelf_life_2026-12-16.md) 1.0 (Draft, approval Pending — ranh giới nghiệp vụ mới) · [TEMPLATE hướng dẫn sử dụng](../../../06_user_guides/TEMPLATE.md) 1.2 · [agent_ba.md](../../../../.agents/rules/agent_ba.md) · [documentation_standards.md](../../../../.agents/rules/documentation_standards.md) · [ui_ux_standards.md](../../../../.agents/rules/ui_ux_standards.md) · **nguồn code đã đọc trực tiếp cho §6**: `src/frontend/shared/components/pagination/pagination.component.html:1-4`, `plugins/inventory/web/src/app/components/inventory-data-view.component.html:274-292`, `plugins/inventory/web/src/app/screens/inventory-list-screen.component.{html,ts}`, `plugins/inventory/web/src/app/core/inventory-screen-configs.ts`, `scripts/qa/inventory-rework-browser.mjs:553,584,619,1462`, `src/frontend/shared/components/index.ts:1-45`, `src/frontend/shared/components/sharp-button/sharp-button.component.ts:12-24`, `src/frontend/web/src/app/features/settings/settings-layout.component.ts:120-139`, `src/frontend/shared/components/section-nav/section-nav.component.ts:9-17`, `src/frontend/web/src/app/app.routes.ts:249-259`, `plugins/inventory/web/src/app/inventory-plugin-shell.component.ts:15-51,178-186,205-221` |
| Đọc trước / đọc tiếp | Đọc trước: CONF-S13-001 1.0, reading guide §5/§7/§8/§9/§9.1, TR-S13-001 4.7 §11.9, DES-UI 0.6 §14, CONF-S13-003 1.0 (để tách ranh giới), TEMPLATE 1.2. Đọc tiếp (qua PM, không giao thẳng): Architect cập nhật DES-UI/DES-API trước khi code → Developer → QA cập nhật **một TR canonical** bản mới → PM gate `REV-S13-*`. Nghiệp vụ kho lạnh/hạn dùng mới nằm ở CONF-S13-003, **không** chứa trong AC-29..AC-33. |

> [!IMPORTANT]
> Tài liệu này **ghi nhận** yêu cầu trực tiếp của người dùng ngày 2026-12-16 và đề xuất 5 AC bổ sung. Nó **không** là chữ ký phê duyệt sản phẩm, không thay đổi kết luận `APPROVED 1.0` của CONF-S13-001, và không cho phép code/QA/Done khi khách hàng chưa xác nhận riêng phần bổ sung.

---

## 1. Nguồn & baseline

| Hạng mục | Nội dung |
| :--- | :--- |
| Nguồn yêu cầu | Người dùng trực tiếp (Chủ dự án), phiên chính 2026-12-16. Năm nhóm yêu cầu được ghi nhận nguyên vẹn về mặt nghiệp vụ, chuyển sang ngôn ngữ đo được tại §3; không giữ lại lời lẽ công kích, không phòng thủ kết quả cũ. |
| Người quyết định / phạm vi quyền | Người dùng trực tiếp 2026-12-16 là nguồn yêu cầu; PM là người giữ quyền cấp/reserve ID (`BUG-379`, `TASK-668`, `BUG-380`, `TASK-667`, `BUG-381`, `BUG-382`); BA chỉ ghi nhận và truy vết, **không tự ký duyệt** thay khách hàng. Reviewer độc lập Pending. |
| Baseline kỹ thuật | Branch `feat/sprint-13-plugin-inventory`, HEAD `f5bbe582` + working tree rework 4. `TR-S13-001` **4.4**: Pass 13 luồng / 198 bước / 198 ảnh, 0 Fail, khách hàng chưa ký. DES-UI 0.5 (thiết kế mục tiêu, reviewer độc lập Pending). QA DB `openerp_qa_s13` (PostgreSQL thật) + Redis thật; tenant `42b58388-17a7-4258-8f57-e36d98477c09`. |
| Baseline scope | `CONF-S13-001` 1.0 (`Q1`–`Q13`, `AC-01`–`AC-23`) **giữ nguyên**. Delta này chỉ **bổ sung** `AC-24`..`AC-28` và ma trận vai trò §2; không xóa/sửa AC cũ, không dùng approval 1.0 để duyệt phần bổ sung. |
| Truy vết | Mỗi AC mới bắt nguồn từ một mục trong năm yêu cầu trực tiếp 2026-12-16, nối tiếp các luồng/AC baseline: nhập `FL-03`/`AC-05`, xuất `FL-04`/`AC-08`, chuyển `FL-05`/`AC-10`, kiểm kê `FL-06`/`AC-11`; ngữ cảnh kho và chất lượng giao diện nối `AC-18`/`AC-19`/`AC-20`; chi phí nối `AC-14`; phân quyền nối `AC-01`. Chi tiết US/BR tham chiếu `RAW-S13-001`/`ANL-S13-001` (không tạo file RAW/ANL mới trong gói việc này). |
| Điều kiện mở khóa | Phần bổ sung ở trạng thái chờ xác nhận. Chuyển sang `Approved` chỉ khi có nguồn xác nhận khách hàng cụ thể (người/time/nội dung/phiên bản); trong lúc chờ, mọi item liên quan giữ trạng thái thiết kế/chưa kiểm chứng. |

---

## 2. Ma trận vai trò nghiệp vụ (bắt buộc cho guide và QA)

Yêu cầu: guide/QA không được chỉ dùng một vai admin. Phải kiểm tra permission có sẵn trong hệ thống và user QA trong `openerp_qa_s13`. Nếu thiếu quyền/user thì **seed có tài liệu** (script, ID, nguồn, Thủ kho/Checker/Kế toán/Quản trị kho), không sửa production và không giả quyền trong ảnh (không dùng token `TENANT_ADMIN` để đóng vai nghiệp vụ rồi chụp). Kiểm chứng quyền bằng JWT permission + kết quả thao tác, không bằng nhãn giao diện.

| Vai trò nghiệp vụ | Trách nhiệm trong luồng | Quyền cần kiểm chứng (đối soát key có sẵn; thiếu thì seed có tài liệu) | Tài khoản QA trong `openerp_qa_s13` | Trạng thái kiểm chứng |
| :--- | :--- | :--- | :--- | :--- |
| Thủ kho | Tạo phiếu nhập, nhận thực nhận/Backorder, soạn và pick phiếu xuất | Tạo/sửa `PN`/`PX` trong phạm vi `warehouse_ids` được cấp; đọc số lượng; **không** có `INVENTORY_VIEW_COST` | Cần user QA riêng, không phải `qa-s13-inventory@example.com` (hiện là `TENANT_ADMIN`) | Pending — chưa seed/xác nhận |
| Checker (Kiểm kê) | Review/approve phiếu kiểm kê, thực hiện SoD (không duyệt phiếu tự tạo) | Duyệt `KK`, rule SoD `SOD_VIOLATION` khi trùng actor; hiện tại chỉ có fixture clone `qa-s13-checker@example.com` (vai `TENANT_ADMIN`, chỉ bảng user) | Cần user QA có vai Checker thật, không phải fixture clone | Pending — fixture hiện tại chưa đạt |
| Kế toán kho | Xem báo cáo `XNT`/Thẻ kho/Aging và cột Giá vốn | Có `INVENTORY_VIEW_COST` (`AC-14`), xem báo cáo; **không** tạo/sửa phiếu | Cần user QA riêng | Pending — chưa seed/xác nhận |
| Quản trị kho | Quản trị master data Kho/SKU, khóa kỳ và mở kỳ | Quản trị master data; `Period Lock`/unlock với checker khác maker (`AC-13`/`AC-21`) | Có thể dùng user quản trị QA, nhưng phải ghi rõ vai và không lẫn với Thủ kho | Pending — chưa seed/xác nhận |

> Ghi chú: TR 4.4 dùng `qa-s13-inventory@example.com` (`TENANT_ADMIN`) cho đa số luồng; điều đó **không** chứng minh đủ bốn vai. Khi seed user/permission mới, ghi nguồn và script vào TR bản mới; ảnh nghiệm thu phải đúng vai tương ứng.

---

## 3. Năm AC bổ sung (`AC-24`..`AC-28`)

Quy ước đọc mỗi AC: **Expected** là tiêu chí đo được; **Thực tế hiện tại** là vấn đề người dùng nêu 2026-12-16 (trước sửa); **Evidence** là bằng chứng QA phải nộp trong TR bản mới; **Mode** luôn gồm Desktop và Mobile; **Stable ID** áp dụng khi có phần tử giao diện. Mọi ID theo mẫu `inventory-<screen>-<element>[-<key>]`, ASCII `kebab-case`.

### AC-24 — Ngữ cảnh kho trên luồng Nhập/Xuất/Chuyển/Kiểm kê (item PM: `BUG-379`)

| Thuộc tính | Nội dung đo được |
| :--- | :--- |
| Expected | Trên header drawer và trên mỗi dòng hàng của bốn luồng (`PN`, `PX`, `PC`, `KK`) hiển thị `<mã kho> - <tên kho>` (ví dụ `KHO-HCM - Kho Hồ Chí Minh`), **không phải UUID**. Kho nguồn/đích đúng loại phiếu: nhập/kiểm kê = kho đích; xuất = kho nguồn; chuyển = nguồn và đích, bắt buộc khác kho. Chưa chọn kho thì hiện picker bắt chọn; đổi được kho trước khi ghi sổ. `?warehouse=<code>` đồng bộ 2 chiều và sống sau F5/Back/Forward. Chỉ chọn được kho trong `warehouse_ids`/branch được cấp, lọc `tenant_id` từ JWT. |
| Thực tế hiện tại (2026-12-16) | Bốn luồng mất ngữ cảnh kho; dòng/header hiện UUID hoặc không rõ kho nguồn/đích; chưa có picker/đổi kho; query `warehouse` không bền sau F5/Back. |
| Evidence | Ảnh before/after từng luồng (Desktop `1440×1000` + Mobile `390×844`); browser log thao tác chọn/đổi kho và F5/Back; DOM assert nội dung header/dòng chứa mã+tên và **0 UUID**; assert URL `?warehouse=<code>` sau F5/Back; backend test cô lập tenant. |
| Mode | Desktop + Mobile |
| Stable ID | `inventory-<screen>-warehouse-picker`, `inventory-<screen>-header-warehouse`, `inventory-<screen>-row-warehouse-<key>`; riêng chuyển kho: `inventory-transfer-header-warehouse-from`, `inventory-transfer-header-warehouse-to` |
| Nguồn / truy vết | Yêu cầu trực tiếp mục 1 → `ANL-S13-001` luồng Nhập/Xuất/Chuyển/Kiểm kê → `CONF-S13-001/AC-05,AC-08,AC-10,AC-11,AC-18,AC-19` → `CONF-S13-002/AC-24` |

### AC-25 — Vai trò nghiệp vụ thật trong guide và QA (item PM: `TASK-668`)

| Thuộc tính | Nội dung đo được |
| :--- | :--- |
| Expected | Guide và QA dùng đủ bốn vai theo §2. Có bản kiểm tra permission có sẵn và danh sách user QA trong `openerp_qa_s13` kèm nguồn; nếu thiếu thì seed có tài liệu (script/ID/người/time), không sửa production, không giả quyền trong ảnh. Mỗi luồng nghiệp vụ trong guide gắn đúng vai thực hiện, ảnh chụp bằng user của vai đó. |
| Thực tế hiện tại (2026-12-16) | Guide/QA chỉ dùng một vai admin; checker là fixture clone, không phải vai nghiệp vụ; thiếu phân vai trong ảnh và tài liệu. |
| Evidence | Bảng vai đã kiểm chứng (§2 cập nhật trạng thái thật); output query permission/user QA có ID; script seed có tài liệu; ảnh QA theo từng vai kèm email/role (không mật khẩu, không token); TR ghi rõ từng luồng dùng user nào. |
| Mode | Desktop + Mobile (guides trình bày luồng nào trên thiết bị nào; luồng không có mobile ghi `N/A` có lý do) |
| Stable ID | Không áp dụng (đây là quyền/dữ liệu); kiểm chứng bằng JWT permission và kết quả thao tác |
| Nguồn / truy vết | Yêu cầu trực tiếp mục 2 → `ANL-S13-001` phân vai → `CONF-S13-001/AC-01,AC-14,AC-21` → `CONF-S13-002/AC-25` |

### AC-26 — Định dạng hiển thị, stepper và chuẩn UI/UX (items PM: `BUG-380` + `TASK-667`)

| Thuộc tính | Nội dung đo được |
| :--- | :--- |
| Expected | (a) 0 UUID tại bảng/drawer/audit/toast — thay bằng mã+tên (SKU, kho), `lot_no`, serial. (b) Ngày giờ hiển thị `dd/MM/yyyy HH:mm` theo locale `vi`/`en`, không raw ISO. (c) Bốn luồng nhập/xuất/chuyển/kiểm kê có stepper 1-2-3 và `?step=` đồng bộ URL, sống sau F5/Back/Forward. (d) Giữ chuẩn UI/UX dự án: high-density (`text-xs`/`text-sm`, `p-1`/`p-2`), `rounded-none`/`rounded-sm`, icon SVG (không emoji), 100% i18n, sticky table với filter/sort/ẩn-hiện-đổi thứ tự cột/context menu, stable `#id`. |
| Thực tế hiện tại (2026-12-16) | UUID hiện ở bảng/drawer/audit/toast; ngày giờ raw ISO; luồng không có stepper/`?step=`; một số nét lệch chuẩn UI/UX. |
| Evidence | Ảnh before/after từng màn (Desktop + Mobile); DOM assert 0 chuỗi UUID dạng text và 0 chuỗi ISO raw, assert regex `dd/MM/yyyy HH:mm`; URL assert `?step=` qua F5/Back; log i18n 0 raw key/0 emoji, static check 0 `.spec.ts`; ảnh context menu và sticky đo bằng cuộn thật. |
| Mode | Desktop + Mobile |
| Stable ID | `inventory-<screen>-stepper`, `inventory-<screen>-stepper-step-<n>` (ví dụ `inventory-receipt-stepper`, `inventory-issue-stepper-step-2`); cột/dòng giữ ID ổn định hiện có |
| Nguồn / truy vết | Yêu cầu trực tiếp mục 3 → `DES-UI-S13-001` 0.5 §2, §11–§12 → `CONF-S13-001/AC-18,AC-19,AC-20` → `CONF-S13-002/AC-26` |

### AC-27 — Vị trí và hành vi toast/info (item PM: `BUG-381`)

| Thuộc tính | Nội dung đo được |
| :--- | :--- |
| Expected | Toast/info đặt ở góc trên phải hoặc inline theo ngữ cảnh trong drawer; có đủ success/error/warning; tự ẩn; 100% i18n; có stable ID; **không chắn footer/phân trang**; **không gán `bg-surface` hay `border-t` vào `<div drawer-footer>`** (tránh hai lớp nền/viền lồng nhau). |
| Thực tế hiện tại (2026-12-16) | Toast/info đặt dưới chân bảng, chắn footer/phân trang; drawer-footer có nền/viền lồng nhau. |
| Evidence | Ảnh before/after Desktop + Mobile; DOM assert vị trí toast (top/right) hoặc inline trong drawer; assert drawer-footer không mang class `bg-surface`/`border-t`; assert tự ẩn sau ngưỡng ghi rõ trong DES-UI; assert 3 loại thông báo dùng key i18n, không hardcode tiếng Việt. |
| Mode | Desktop + Mobile |
| Stable ID | `inventory-toast`, `inventory-toast-success`, `inventory-toast-error`, `inventory-toast-warning` (giữ `inventory-toast-error` hiện có) hoặc `inventory-<screen>-inline-notice` |
| Nguồn / truy vết | Yêu cầu trực tiếp mục 4 → `ui_ux_standards.md`/`DES-UI-S13-001` 0.5 → `CONF-S13-001/AC-18,AC-19` → `CONF-S13-002/AC-27` |

### AC-28 — Chọn hàng hóa cho dòng nghiệp vụ (item PM: `BUG-382`)

| Thuộc tính | Nội dung đo được |
| :--- | :--- |
| Expected | Mỗi dòng của bốn luồng có picker/autocomplete SKU, tìm theo **mã hoặc tên**, gợi ý hiển thị `<mã> - <tên> - <ĐVT> - <chế độ truy xuất>` (`NONE`/`LOT_EXPIRY`/`SERIAL`); debounce có ngưỡng ghi rõ; điều khiển bằng bàn phím (mũi tên/Enter/Esc); mobile hitbox `>= 40px`. **Cấm nhập tay mã tự do**: mã không tồn tại trong danh mục bị từ chối. Dùng repository/Entity Registry của plugin (không SQL chuỗi, không REST liên plugin, không fix cứng `size=100` — phải `pageThrough`). |
| Thực tế hiện tại (2026-12-16) | Dòng nghiệp vụ nhập tay mã tự do, không có picker/autocomplete, không hiển thị ĐVT/chế độ truy xuất. |
| Evidence | Ảnh before/after Desktop + Mobile; browser log gõ mã/tên → gợi ý đúng → chọn → dòng có mã+tên+ĐVT+chế độ; assert mã lạ bị chặn; đo debounce; assert mobile hitbox `>= 40px`; static check 0 REST liên plugin/0 SQL chuỗi; code review xác nhận repository/Entity Registry. |
| Mode | Desktop + Mobile |
| Stable ID | `inventory-<screen>-sku-picker-<lineKey>`, `inventory-<screen>-sku-option-<skuCode>` (ví dụ `inventory-receipt-sku-picker-1`) |
| Nguồn / truy vết | Yêu cầu trực tiếp mục 5 → `ANL-S13-001` danh mục SKU/Multi-UoM → `CONF-S13-001/AC-03,AC-05,AC-08,AC-10,AC-11,AC-02` → `CONF-S13-002/AC-28` |

### Ánh xạ item PM đã reserve

| AC mới | ID item PM | Ghi chú |
| :--- | :--- | :--- |
| AC-24 | `BUG-379` | Ngữ cảnh kho, UUID, kho nguồn/đích, `?warehouse=<code>` |
| AC-25 | `TASK-668` | Seed/kiểm chứng bốn vai nghiệp vụ và user QA |
| AC-26 | `BUG-380` + `TASK-667` | UUID/định dạng ngày (bug) + stepper `?step=` và chuẩn UI/UX (task) |
| AC-27 | `BUG-381` | Vị trí/hành vi toast-info |
| AC-28 | `BUG-382` | Picker/autocomplete SKU cho dòng nghiệp vụ |

---

## 4. Bằng chứng & DoD (điều kiện để xác nhận phần bổ sung)

| # | Yêu cầu kiểm chứng | Trạng thái |
| :-- | :--- | :--- |
| 1 | **Một TR canonical duy nhất**: cập nhật tại chỗ `TR-S13-001` từ 4.4 lên bản mới, giữ nguyên lịch sử; **không tạo TR thứ hai**, không dùng file/report mới thay thế. TR bản mới ghi baseline/HEAD/lệnh/thời điểm và kiểm chứng đủ 5 AC. | Pending |
| 2 | **0 item Critical/High còn mở**: `BUG-379`, `BUG-380`, `BUG-381`, `BUG-382`, `TASK-667`, `TASK-668` phải Verified/Done có evidence. `BUG-377` Medium/Deferred (C1, Core/shared) và `TASK-666` Blocked/environment giữ nguyên, không tính gate delta trừ khi đổi mức có xác nhận. | Pending |
| 3 | **Ảnh before/after** cho mỗi AC (5 AC), là luồng end-to-end trên dữ liệu thật, nhúng trong TR; không ảnh chức năng rời rạc, không ảnh đối chứng/lịch sử làm ảnh nghiệm thu. | Pending |
| 4 | **Dual-Mode**: Desktop `1440×1000` và Mobile Ionic emulation `390×844`; `overflow = 0`, touch plugin-owned `>= 40px`, safe-area; ghi rõ nút chỉ thấy sau cuộn nếu có. | Pending |
| 5 | **0 `console.error`** do app (không tính dòng Chrome log cho HTTP 400/403 của test âm tính, phải ghi rõ), backend JUnit 5 + RestAssured trên PostgreSQL/Redis thật. | Pending |
| 6 | **0 emoji Unicode, 0 raw i18n key** (vi/en, including trim placeholder), **0 file `.spec.ts`**, **không H2/in-memory mock DB**. | Pending |
| 7 | **0 REST liên plugin** mang dữ liệu; dùng repository/Entity Registry, gRPC/Kafka theo hợp đồng; không SQL chuỗi, không fix cứng `size = 100` (phải `pageThrough`). | Pending |
| 8 | Giữ chuẩn UI/UX: high-density, `rounded-none`/`rounded-sm`, icon SVG, sticky table + filter/sort/columns/context menu, stable `#id`; drawer-footer không `bg-surface`/`border-t`. | Pending |
| 9 | Guide người dùng cập nhật theo `TEMPLATE.md` với đủ bốn vai, ảnh lấy từ TR bản mới (copy vào `assets/sprint_13_inventory/`, không sửa TR, không di chuyển ảnh gốc). | Pending — ngoài write scope của BA |
| 10 | **Không tự ký duyệt**: merge/đóng gate chỉ khi có nguồn xác nhận khách hàng (người/time/nội dung/phiên bản). Trạng thái hiện tại là Owner-directed, reviewer độc lập Pending. | Pending |

> Chưa có nội dung nào trong §4 được đánh Pass. Đây là yêu cầu, không phải kết quả kiểm thử hay approval.

---

## 5. Lịch sử phiên bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-16 | `sdlc-ba` | Ghi nhận yêu cầu trực tiếp người dùng 2026-12-16 thành 5 AC (`AC-24`..`AC-28`), ma trận bốn vai nghiệp vụ, ánh xạ item PM (`BUG-379`, `TASK-668`, `BUG-380`+`TASK-667`, `BUG-381`, `BUG-382`) và yêu cầu bằng chứng/DoD. Baseline `CONF-S13-001` 1.0 giữ nguyên. | Owner-directed; reviewer độc lập Pending; khách hàng chưa xác nhận phần bổ sung. |
| 2.0 | 2026-12-16 | `sdlc-ba` | Bổ sung §6 "Delta 2.0 — UI alignment & input intelligence": 5 AC đo được `AC-29`..`AC-33` (footer dùng `app-pagination` canonical, convention toast plugin-owned, submenu 10 màn trong Core settings, action row/3-dot/`aria-label`, input intelligence + trường lô/kèo theo hướng dẫn người dùng). Baseline khai thác lại là **yêu cầu trực tiếp người dùng 2026-12-16**; **không mở rộng scope** ngoài `CONF-S13-001` 1.0 / `CONF-S13-002` 1.0. §1–§5 của 1.0 giữ nguyên; nghiệp vụ kho lạnh/hạn dùng mới tách sang `CONF-S13-003` 1.0 (Draft). | Owner-directed; reviewer độc lập Pending; khách hàng chưa xác nhận phần bổ sung. |

---

## 6. Delta 2.0 — UI alignment & input intelligence (2026-12-16)

> [!IMPORTANT]
> §6 là **bổ sung đo được cho các item đã nằm trong scope** `CONF-S13-001` 1.0 / `CONF-S13-002` 1.0. Baseline là **yêu cầu trực tiếp người dùng 2026-12-16** (đã ghi nhận ở §1), không phải nguồn approval mới. Tài liệu này **vẫn không** là chữ ký phê duyệt sản phẩm; reviewer độc lập và khách hàng chưa xác nhận riêng phần 2.0. Không dùng `APPROVED 1.0` của `CONF-S13-001` để duyệt §6. Nghiệp vụ mới (thuộc tính nhiệt kho, thời hạn bảo quản, chính sách cận hạn theo SKU/nhóm) **không** nằm ở đây mà nằm ở [CONF-S13-003](./03_CONF-S13-003_inventory_cold_chain_shelf_life_2026-12-16.md) 1.0, đang `Draft — approval Pending`.

### 6.1. Phạm vi & ranh giới Delta 2.0

| Hạng mục | Nội dung |
| :--- | :--- |
| Trong phạm vi (In-Scope, item có sẵn) | Căn chỉnh footer/pagination về component dùng chung (AC-29); chốt convention toast plugin-owned đã triển khai (AC-30); đưa 10 màn inventory vào submenu Core settings (AC-31); hành vi click dòng/action row + 3-dot + `aria-label` cho nút icon-only (AC-32); bổ sung ô nhập lô/hạn/serial và picker cho các field đang nhập tự do, kèm sửa UUID ngẫu nhiên phía client (AC-33). Tất cả nằm trong AC-18/19/20/24/26/27/28 đã có. |
| Ngoài phạm vi (Out-of-Scope) | Sửa cùng lỗi footer của `plugins/document-template` (cùng defect nhưng sprint khác — **backlog only**, không mở item trong sprint này); đổi/đưa toast vào `src/frontend/shared/` hoặc sửa attendance/notification center; thêm business rule nhiệt độ/hạn dùng/quét cận hạn (→ `CONF-S13-003`, chờ approval); fallback bàn phím đầy đủ cho context menu (→ backlog); Implement 3 context item `create_issue`/`hold_lot`/`print_label` (vẫn ẩn, không viết nghiệp vụ mới); dùng `app-catalog-picker` REST `/catalog/lookup` (vi phạm NGHIÊM CẤM #24). |
| Không đổi | `CONF-S13-001` 1.0 (`Q1`–`Q13`, `AC-01`–`AC-23`), `CONF-S13-002` 1.0 (`AC-24`..`AC-28`), ma trận vai §2, ID reservation §5; không đổi DDL/migration, không đổi contract API (DES-API giữ 0.4), không đổi route config, không tạo TR thứ hai. Bộ stable ID canonical vẫn theo quyết định PM tại reading guide §9 (DES-UI 0.6 §14.7). |
| Quy ước đọc AC | **Expected** = tiêu chí đo được; **Thực tế hiện tại** = hiện trạng nguồn 2026-12-16; **Evidence** = bằng chứng QA nộp trong **một TR canonical**; **Mode** = Desktop + Mobile; **Stable ID** = ASCII `kebab-case`, mẫu `inventory-<screen>-<element>[-<key>]`; **Nguồn/truy vết** = `RAW/ANL → CONF → DES → item` (không AC mồ côi). |

### 6.2. Năm AC bổ sung (`AC-29`..`AC-33`)

#### AC-29 — Footer/pagination dùng component dùng chung `app-pagination`

| Thuộc tính | Nội dung đo được |
| :--- | :--- |
| Expected | Footer của mọi data view inventory render bằng shared `app-pagination`, kế thừa nguyên class canonical `border border-t-0 border-default bg-surface-muted px-2 py-1.5 text-[11px]` (`src/frontend/shared/components/pagination/pagination.component.html:1-4`) — **không** tự bọc `bg-surface` + `border-t`, **không** tự render span tổng số trùng lặp. Bổ sung input dùng chung `totalId` (truyền `#id` ổn định xuống span tổng) và `showTotal` (boolean, mặc định giữ hành vi hiện tại) trên `app-pagination`; mọi data view truyền `{ total: totalItems() }` đúng param. Giữ nguyên các QA ID đang dùng tại `scripts/qa/inventory-rework-browser.mjs:553,584,619,1462`. `border-t-0` xóa viền đôi với bảng; footer vẫn cố định, chỉ vùng nội dung cuộn (AC-18). |
| Thực tế hiện tại (2026-12-16) | `inventory-data-view.component.html:274-292` bọc footer bằng `bg-surface` + `border-t` riêng, tạo 2 lớp nền/viền lồng nhau và lệch so với `app-pagination` canonical; `:279-281` có span tổng số thứ hai cạnh span của shared. Cùng defect tồn tại ở `plugins/document-template` nhưng **ngoài sprint này**. |
| Evidence | Ảnh before/after cùng viewport (Desktop `1440×1000`, Mobile `390×844`) tại mọi màn có data view; DOM assert footer có đúng class canonical, **0** class `bg-surface`/`border-t` do inventory thêm, **chỉ 1** span tổng; assert 4 QA ID tại mjs vẫn định vị được (`#id` không đổi); browser log cuộn thật chứng minh Header/Footer cố định; static check 0 inline template, 100% i18n cho `COMMON_TOTAL_ITEMS`. |
| Mode | Desktop + Mobile |
| Stable ID | Giữ nguyên 4 ID hiện có tại `scripts/qa/inventory-rework-browser.mjs:553,584,619,1462`; thêm `totalId` trên `app-pagination` theo mẫu `inventory-<screen>-list-footer-total`. |
| Nguồn / truy vết | Yêu cầu trực tiếp 2026-12-16 (căn chỉnh giao diện với sprint chuẩn) → `ANL-S13-001` chuẩn UI → `CONF-S13-001/AC-18,AC-19` → `CONF-S13-002/1.0 AC-26(d)` → **2.0 AC-29** → `DES-UI 0.6 §14.3.4/§11.1`. |

#### AC-30 — Convention toast: plugin-owned, không đụng shared

| Thuộc tính | Nội dung đo được |
| :--- | :--- |
| Expected | Chốt convention: toast inventory là **plugin-owned**, đặt stack cố định góc trên phải `z-40` + bản rút gọn inline trong drawer, 3 biến thể `success`/`error`/`warning`, auto-hide, 100% i18n, không đè footer/phân trang, `<div drawer-footer>` không mang `bg-surface`/`border-t` (xác nhận lại AC-27). Không thêm component toast vào `src/frontend/shared/` (`index.ts:1-45` xác nhận **không có** toast/notification dùng chung), không sửa attendance/notification center, không cài thư viện thứ 3. **Rủi ro được ghi nhận mà không đổi selector**: các ID tĩnh `inventory-toast-{success|error|warning}` chỉ đúng khi có **một instance mounted**; nếu sau này mount 2 toast cùng loại thì ID trùng — QA/script hiện tại vẫn dùng ID cũ, rủi ro để lại backlog shared toast do Core/shared owner quyết (PM). |
| Thực tế hiện tại (2026-12-16) | Toast đã chuyển theo AC-27 nhưng convention chưa được chốt thành quy ước dùng chung; nguy cơ một người sửa shared toast làm lệch các plugin khác; ID tĩnh chưa có ghi chú rủi ro. |
| Evidence | Ảnh toast ở góc trên phải + inline drawer (Desktop + Mobile) kèm thao tác gây toast trong luồng thật; DOM assert vị trí/đ/class i18n/auto-hide; assert `[drawer-footer]` không có `bg-surface`/`border-t`; code review xác nhận 0 file mới trong `src/frontend/shared/`, 0 đổi attendance/notification; TR ghi rõ rủi ro ID tĩnh và backlog item tương ứng. |
| Mode | Desktop + Mobile |
| Stable ID | `inventory-toast-stack`, `inventory-toast-{success|error|warning}`, `inventory-<screen>-drawer-toast-{type}` — **giữ nguyên**, không đổi selector. |
| Nguồn / truy vết | Yêu cầu trực tiếp 2026-12-16 mục 4 → `CONF-S13-002/1.0 AC-27` → `DES-UI 0.6 §14.4` → `src/frontend/shared/components/index.ts:1-45` → **2.0 AC-30**. |

#### AC-31 — Submenu 10 màn inventory trong Core settings

| Thuộc tính | Nội dung đo được |
| :--- | :--- |
| Expected | `plugins/inventory` khai báo đủ **10 màn hình** trong `ui_manifest`/`plugin.json` dưới dạng `children` của mục Settings. Core settings menu **ngừng dedupe theo `plugin_key`** và cho phép render `children` từ `SectionNavItem` (`settings-layout.component.ts:120-139`, `section-nav.component.ts:9-17`) để 10 màn con hiện ra thay vì gộp thành 1 link. Giữ nguyên tab strip của plugin shell (`inventory-plugin-shell.component.ts:15-51,178-186,205-221`) làm điều hướng nội bộ: deep-link, F5, Back/Forward vẫn khôi phục đúng màn/con. Core wildcard route `/settings/apps/:pluginKey/**` (`app.routes.ts:249-259`) đã sẵn, không đổi route config. **Không** dùng query param `view` trong menu (truth nằm ở child route). Ghi rõ tradeoff hai cấp điều hướng: menu Core (cấp 1, entry point) + tab strip plugin (cấp 2, state) — trùng chức năng điều hướng nhưng có chủ đích, không gọi là bug. |
| Thực tế hiện tại (2026-12-16) | Core settings gộp plugin thành một mục theo `plugin_key` nên 10 màn inventory không lộ ra submenu; người dùng phải vào shell rồi bấm tab strip; chưa có tài liệu giải thích tại sao có 2 cấp điều hướng. |
| Evidence | Ảnh menu Core settings mở rộng hiển thị đủ 10 màn con (Desktop + Mobile), ảnh tab strip sau khi click từ menu; DOM/route log click từng child → đúng URL `/settings/apps/inventory/<screen>`, F5/Back/Forward giữ màn; assert `plugin.json` có 10 entry và Core không còn dedupe theo `plugin_key`; assert URL menu **không** có `?view=`; TR ghi tradeoff hai cấp điều hướng và dependency Core (PM phối hợp owner Core). |
| Mode | Desktop + Mobile |
| Stable ID | ID menu Core theo chuẩn Core (`SectionNavItem`), ID tab strip giữ nguyên `inventory-*` hiện có; không tự đặt `view` query param. |
| Nguồn / truy vết | Yêu cầu trực tiếp 2026-12-16 (điều hướng/khó tìm màn) → `CONF-S13-001/AC-18,AC-19` → `DES-UI 0.6 §14.1` → Core `settings-layout.component.ts:120-139` / `section-nav.component.ts:9-17` / `app.routes.ts:249-259` → **2.0 AC-31**. Dependency Core (ngoài write scope plugin) — PM điều phối, không tự sửa Core. |

#### AC-32 — Action row: click dòng mở drawer, 3-dot, `aria-label`

| Thuộc tính | Nội dung đo được |
| :--- | :--- |
| Expected | Click vào **dòng** (bên ngoài cột action) mở drawer chi tiết read-only; cột action **bỏ nhãn "Xem chi tiết"**, chỉ giữ biểu tượng/nút cần thiết. Sửa (`edit`) và các tác vụ phụ chỉ qua **context menu chuột phải / nút 3-dot** fallback mobile (`>= 40px`); nút tạo chính (primary create) **giữ nguyên nhãn chữ**. Mọi nút icon-only có `aria-label` **đã dịch** qua i18n: `sharp-button.component.ts:12-24` **không** có input `ariaLabel`, nên dùng `[attr.aria-label]` trên native button được render — ưu tiên template nơi có thể, hoặc plugin-level after-render hook; **không sửa shared component trong sprint này**. Ẩn hoàn toàn 3 context item đang disabled `create_issue`/`hold_lot`/`print_label` (`inventory-screen-configs.ts:118-123`) — không render, không implement nghiệp vụ mới. Fallback bàn phím đầy đủ cho context menu → **backlog**. |
| Thực tế hiện tại (2026-12-16) | Cột action có nhãn "Xem chi tiết" cạnh biểu tượng; click dòng chưa mở drawer; nút icon-only thiếu `aria-label`; 3 item `create_issue`/`hold_lot`/`print_label` hiện disabled nhưng vẫn xuất hiện (gây nhiễu). |
| Evidence | Ảnh click dòng → drawer mở (Desktop + Mobile); DOM assert cột action **không** có text "Xem chi tiết", nút tạo vẫn có nhãn; assert mọi `<button>` icon-only có `[attr.aria-label]` là key i18n đã dịch (vi/en), 0 raw key/emoji; assert 3 context item không có trong DOM; fallback 3-dot mobile hitbox `>=40px`; code review xác nhận 0 đổi `src/frontend/shared/`; TR ghi backlog keyboard fallback. |
| Mode | Desktop + Mobile |
| Stable ID | Giữ ID dòng/context menu/3-dot hiện có (`inventory-<screen>-list-*`, `<screen>-context-menu-*`); không đổi selector QA. |
| Nguồn / truy vết | Yêu cầu trực tiếp 2026-12-16 (thao tác/chú thích nút) → `CONF-S13-001/AC-18,AC-19` → `CONF-S13-002/1.0 AC-26(d)` → `DES-UI 0.6 §14.3.4` → `sharp-button.component.ts:12-24`, `inventory-screen-configs.ts:118-123` → **2.0 AC-32**. |

#### AC-33 — Input intelligence & trường lô/hạn/serial

| Thuộc tính | Nội dung đo được |
| :--- | :--- |
| Expected | Bổ sung ô nhập **lô/hạn/serial** (`lot_no`/`expiry_date`/`serial`) vào 4 drawer `receipt`/`issue`/`transfer`/`stocktake` (`inventory-list-screen.component.html:273-301,349-379,427-457,502-524`), đồng bộ URL state, i18n vi/en. Form SKU thu thập `min_qty`/`max_qty`/`safety_stock` (schema đã tồn tại, cấu hình tại `inventory-screen-configs.ts:194`) — **không** dùng `AC-22` form động làm nơi chứa tạm. Thay ô nhập tự do `warehouse_id` (5 màn) và `sku_id` trên thẻ kho (`inventory-screen-configs.ts:193,229,306,333,371`) bằng **picker do plugin sở hữu** (tenant-scoped, `pageThrough`, DTO typed, Entity Registry). Mở khóa kỳ dùng **user-picker lọc theo vai đủ điều kiện, loại trừ chính maker** + catalog lý do có option **"Khác"** (`inventory-list-screen.component.html:682-697`, `vi.json:332-333`); SoD vẫn chặn ở backend. **Cấm sinh UUID ngẫu nhiên phía client** (`inventory-list-screen.component.html:615-621`, `.component.ts:925-941` phải sửa) — mọi ID đến từ server. **Cấm REST liên plugin**: không dùng `app-catalog-picker` (component đó gọi `/catalog/lookup`, vi phạm NGHIÊM CẤM #24); dùng repository/plugin-owned hoặc gRPC/Kafka theo hợp đồng. Giữ nguyên nguyên tắc "không tin tenant/client gửi cho mutation". |
| Thực tế hiện tại (2026-12-16) | Drawer chưa có ô lô/hạn/serial theo chế độ truy xuất; `warehouse_id` và `sku_id` thẻ kho vẫn nhập tự do dạng UUID/text; mở khóa kỳ nhập tay `checker_user_id` + lý do tự do; client có đoạn sinh UUID ngẫu nhiên (`:615-621`, `.ts:925-941`); chưa có picker plugin-owned. |
| Evidence | Ảnh 4 drawer có ô lô/hạn/serial đúng `tracking_mode` (`NONE`/`LOT_EXPIRY`/`SERIAL`) (Desktop + Mobile); DOM assert form SKU có 3 field định mức; assert picker thay thế ô text trên 5 màn + thẻ kho, `pageThrough` (không `size=100`); assert user-picker chỉ trả vai eligible và loại trừ maker, catalog lý do có "Khác"; static check **0** `crypto.randomUUID`/UUID sinh client, **0** REST `/catalog/lookup` hoặc call-site liên plugin, **0** SQL chuỗi; JUnit5+RestAssured trên PG/Redis thật cho mutation; backend SoD trả 403 khi trùng maker. |
| Mode | Desktop + Mobile |
| Stable ID | `inventory-<screen>-input-lot-no-<lineId>`, `-input-expiry-date-<lineId>`, `-input-serial-<lineId>`, `inventory-warehouse-picker`, `inventory-stock-card-sku-picker`, `inventory-period-input-checker-user-id`, `inventory-period-input-unlock-reason`, `inventory-period-user-picker` (ASCII `kebab-case`). |
| Nguồn / truy vết | Yêu cầu trực tiếp 2026-12-16 (điền liệu/phân quyền) → `ANL-S13-001` (`tracking_mode`, định mức Min/Max) → `CONF-S13-001/AC-02,AC-03,AC-05,AC-08,AC-10,AC-11,AC-13,AC-21` → `CONF-S13-002/1.0 AC-24,AC-26,AC-28` → `DES-UI 0.6 §14.2/§14.3/§14.5` → **2.0 AC-33**. Ranh giới: thuộc tính nhiệt/hạn bảo quản/chính sách cận hạn → `CONF-S13-003` (chờ approval), **không** gộp vào AC này. |

### 6.3. Ánh xạ item & nguồn xác nhận

| AC 2.0 | Item/đối tượng liên quan | Nguồn xác nhận hiện có |
| :--- | :--- | :--- |
| AC-29 | `app-pagination` shared + data view inventory; defect tương tự `document-template` = **backlog** | Yêu cầu trực tiếp 2026-12-16; code `pagination.component.html:1-4`, `inventory-data-view.component.html:274-292`; QA script `inventory-rework-browser.mjs:553,584,619,1462` |
| AC-30 | `BUG-381` (AC-27) — convention đã triển khai; backlog shared toast do Core/shared owner | `DES-UI 0.6 §14.4`, `index.ts:1-45`, TR 4.7 (toast Pass) |
| AC-31 | `ui_manifest`/`plugin.json` + Core settings menu (dependency Core) | Yêu cầu trực tiếp 2026-12-16; `settings-layout.component.ts:120-139`, `section-nav.component.ts:9-17`, `app.routes.ts:249-259`, `inventory-plugin-shell.component.ts:15-51,178-186,205-221` |
| AC-32 | Action row + `sharp-button` (không sửa shared) + screen configs | Yêu cầu trực tiếp 2026-12-16; `sharp-button.component.ts:12-24`, `inventory-screen-configs.ts:118-123` |
| AC-33 | 4 drawer + form SKU + picker 5 màn/thẻ kho + period unlock | Yêu cầu trực tiếp 2026-12-16; `inventory-list-screen.component.{html,ts}`, `inventory-screen-configs.ts:193,194,229,306,333,371`, `vi.json:332-333` |

> Không reserve ID item mới trong bản 2.0. Mọi item liên quan đã có reservation tại §5; phần phát sinh Core/shared hoặc backlog chỉ ghi dependency cho PM, **không tự cấp ID** và **không tự giao cho Developer/QA**.

### 6.4. Giả định, rủi ro & câu hỏi mở (không tự quyết thay khách hàng)

| # | Nội dung | Xử lý |
| :--- | :--- | :--- |
| 1 | Core settings menu là write scope của Core/shared, không phải `plugins/inventory`. AC-31 cần Core bỏ dedupe `plugin_key` và render `children`. | Ghi dependency/backlog cho PM; inventory chỉ khai báo manifest. Không tự sửa `src/frontend/`. |
| 2 | `sharp-button` thiếu input `ariaLabel`; `[attr.aria-label]` qua after-render hook là giải pháp tạm. | Chấp nhận trong sprint; backlog: thêm input `ariaLabel` chính thức vào shared do Core/shared owner quyết. |
| 3 | ID toast tĩnh chỉ an toàn với một instance mounted. | Ghi rõ rủi ro (AC-30); **không đổi selector** trong sprint; backlog shared toast. |
| 4 | Hai cấp điều hướng (menu Core + tab strip plugin) trùng chức năng. | Ghi tradeoff có chủ đích (AC-31); không gọi là bug, không bỏ tab strip (mất F5/Back state). |
| 5 | `app-catalog-picker` dùng REST `/catalog/lookup`. | Cấm dùng (NGHIÊM CẤM #24); thay bằng picker plugin-owned/`pageThrough`; nếu cần dữ liệu catalog phải qua gRPC/outbox có hợp đồng. |
| 6 | Sinh UUID client (`html:615-621`, `.ts:925-941`). | Phải sửa trong AC-33; đây là lỗi dữ liệu, không phải lựa chọn thiết kế. |
| 7 | Nghiệp vụ nhiệt kho / thời hạn bảo quản / cận hạn chưa có approval. | Tách sang `CONF-S13-003` 1.0 `Draft`; DESIGN được làm dạng Draft/Proposed, **CODE bị BLOCKED** đến khi khách hàng xác nhận. |

### 6.5. Điều kiện kiểm chứng Delta 2.0

| # | Yêu cầu | Trạng thái |
| :-- | :--- | :--- |
| 1 | Mỗi AC-29..AC-33 có Evidence trong **một TR canonical** `TR-S13-001` bản mới (giữ lịch sử 4.7), ảnh before/after cùng viewport, luồng end-to-end. | Pending |
| 2 | Dual-Mode Desktop `1440×1000` / Mobile `390×844`, `overflow=0`, touch plugin-owned `>=40px`, 0 `console.error`, 0 emoji/raw key, 0 `.spec.ts`. | Pending |
| 3 | 0 đổi trái phép: `src/frontend/shared/` (ngoài input `totalId`/`showTotal` đã duyệt ở AC-29), Core settings (ngoài dependency AC-31), DDL/migration, contract API, REST liên plugin, UUID sinh client. | Pending |
| 4 | Không mở rộng scope: AC-29..AC-33 chỉ bám item có sẵn; nghiệp vụ mới nằm ở `CONF-S13-003` và bị chặn code. | Pending |
| 5 | Không tự ký: chuyển `Approved` chỉ khi có nguồn xác nhận khách hàng (người/time/nội dung/phiên bản). Hiện tại Owner-directed, reviewer độc lập Pending. | Pending |

> Chưa có nội dung §6 được đánh Pass. Đây là yêu cầu đo được, không phải kết quả kiểm thử hay approval.
