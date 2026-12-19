| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | UG-TEMPLATE-001 / Template (mẫu canonical) / mọi Sprint |
| Trạng thái / phiên bản / cập nhật | Active / **1.3** / 2026-12-19 (1.1: multi-role + ngữ cảnh kho/stepper/toast/picker/date; 1.2: checklist bắt buộc ảnh thật cho mỗi vai; **1.3**: bổ sung yêu cầu Rework 4 — luồng theo vai nhân sự thực tế + vai phủ định, task inbox theo quyền, focus lỗi đầu/inline, ID dòng duy nhất khi dữ liệu trùng, ảnh from TR canonical bản mới nhất) |
| Owner / reviewer | `sdlc-pm` / Self-reviewed (mẫu là quy ước viết, không tạo approval sản phẩm) |
| Đầu vào | [Chuẩn tài liệu](../../.agents/rules/documentation_standards.md) §4–§5 · [UI/UX](../../.agents/rules/ui_ux_standards.md) §8 · TR canonical của Sprint được viết guide |
| Đọc trước / đọc tiếp | [Docs index](../README.md) → chọn Sprint → [TR canonical](../sprints/) · mỗi Sprint copy mẫu này thành `<slug>_user_guide.md` |

# Mẫu hướng dẫn sử dụng theo luồng nghiệp vụ

Hướng dẫn sử dụng là **luồng nghiệp vụ thực tế, chia từng bước, mỗi bước có ảnh màn hình thật và khung đỏ đúng vùng cần thao tác**. Không viết hướng dẫn bằng đoạn văn mô tả chức năng ("wall-of-text"); người đọc phải nhìn ảnh là thao tác được ngay. Mọi luồng trình bày phải có bằng chứng trong TR canonical của Sprint; luồng chưa làm/chưa QA ghi rõ trạng thái ở mục riêng, không trình bày như đã xong.

---

## 1. Thông tin cơ bản

| Trường | Nội dung bắt buộc |
| :--- | :--- |
| Phiên bản guide | `1.0`, ngày cập nhật ISO, trạng thái (Draft/Reviewed/Approved theo nguồn thật) |
| Đối tượng sử dụng | Vai trò nghiệp vụ cụ thể (Thủ kho, Quản trị kho, Kế toán kho...) |
| Vai trò người thực hiện | Bắt buộc ghi rõ cho **từng luồng** (xem §2/§3); ảnh phải chụp bằng user có quyền thật của vai đó, không dùng chung một tài khoản admin cho mọi luồng |
| Prerequisite | Đăng nhập, permission/module cần có, route vào module, kiến thức cần trước |
| Tenant / CSDL | Tenant/domain áp dụng; môi trường lấy ảnh (tenant QA, DB thật); **không** lộ token/mật khẩu |
| Tài khoản mẫu | Email/role dùng để chụp ảnh nếu có; chỉ ghi định danh, không ghi mật khẩu |
| Nền tảng | Desktop `>= 1280px` và Mobile `390x844` (ghi rõ luồng nào có trên mobile) |
| Nguồn ảnh | Một TR canonical duy nhất + thư mục evidence; ảnh copy vào `assets/sprint_XX_<slug>/`, không di chuyển bản gốc |

---

## 2. Danh sách luồng nghiệp vụ

Mỗi luồng là một mục độc lập, tên là một nghiệp vụ hoàn chỉnh (không phải "Bước 1, Bước 2" của QA).

| STT | Luồng nghiệp vụ | Vai người thực hiện | Mục đích ngắn | Điều kiện trước | Bằng chứng | Mục chi tiết |
| :-- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | `<Tên nghiệp vụ, ví dụ: Nhập kho thực nhận một phần>` | `<Thủ kho>` | `<1 câu>` | `<1 câu>` | `<TR-ID> v<version> / <flow-id>` | Mục 3, luồng 1 |
| 2 | `<Tên nghiệp vụ tiếp theo>` | `<Checker / Kế toán / Quản trị kho>` | `<1 câu>` | `<1 câu>` | `<TR-ID> v<version> / <flow-id>` | Mục 3, luồng 2 |

Quy tắc vai: mỗi luồng gắn đúng một vai nghiệp vụ có permission tương ứng (SoD: người tạo khác người duyệt); nếu ảnh chụp bằng `TENANT_ADMIN` cho tất cả luồng thì guide **chưa đạt**, dù luồng chạy đúng.

---

## 3. Chi tiết từng luồng

### 3. Luồng 1 — `<Tên nghiệp vụ>`

- **Vai người thực hiện:** `<vai trò cụ thể + permission, ví dụ: Thủ kho — inventory:voucher:manage>`.
- **Mục đích:** `<1 câu: người dùng làm được gì sau luồng này>`.
- **Điều kiện trước:** `<dữ liệu/permission/route/kho cần có>`.
- **Bằng chứng:** `<TR-ID>` bản `<version>`, flow `<FL-XX>`, `<n>` bước Pass; ảnh nguồn tại `<evidence/>`.

1. **`<Động từ> <đối tượng> tại <nơi thao tác>`.**
   `<image>` — caption: `<luồng> bước 1 — <hành động> (Desktop 1440×1000)`.
   - Kết quả: `<1 câu ngắn: hệ thống phản hồi gì>`.
   - ID: `#<module>-<screen>-<element>[-<key>]` (chỉ ghi ID có thật trong source; màn hình quản trị module dùng prefix `module-admin-*`, `platform-modules-*`, `platform-tenant-modules-*`).
2. **`<Động từ> <đối tượng> tại <nơi thao tác>`.**
   `<image>` — caption: `<luồng> bước 2 — <hành động> (Desktop 1440×1000)`.
   - Kết quả: `<1 câu ngắn>`.
   - ID: `#<...>`.

Quy tắc cho mỗi bước (bắt buộc, đúng thứ tự): một câu mô tả bắt đầu bằng động từ, nêu rõ đối tượng và nơi thao tác; ảnh ngay dưới câu; caption gồm tên luồng + số bước + chế độ + viewport; một câu kết quả mong đợi; ID ổn định nếu có. Không gộp nhiều bước vào một ảnh, không chèn emoji, không lặp lại nội dung TR.

Ví dụ cấu trúc ảnh (thay thế bằng link ảnh thật khi áp dụng cho Sprint):

```markdown
![Luồng 1 bước 1 — mở Danh mục kho (Desktop 1440×1000)](assets/sprint_XX_<slug>/FL-01-step-01-annot.png)

*Kết quả:* bảng danh mục kho hiện dữ liệu, tab `Danh mục kho` được chọn. ID: `#inventory-navbar-tab-warehouses`.
```

---

## 4. Quy tắc ảnh và chú thích đỏ

- Ảnh **thật chụp từ phần mềm** (TR/evidence của Sprint). Cấm tự vẽ, tự dựng màn hình, chụp ảnh chức năng rời rạc thay cho luồng.
- Chú thích bằng **khung/viền/mũi tên màu đỏ đậm**, độ dày đủ nhìn rõ (khoảng 5–6 px trên ảnh `1440×1000`), bao quanh **đúng phần tử cần click/nhập/quan sát**. Mỗi bước chỉ bôi đỏ vùng thao tác của bước đó.
- Ảnh đủ phân giải để đọc nhãn (Desktop `>= 1280px`, thực tế `1440×1000`; Mobile `390x844`); không crop mất header/footer của bảng.
- Caption gõ rõ `<luồng>/bước <n>/<mode>/<viewport>`; nhãn trong ảnh và văn bản phải khớp 100% từ điển i18n (`vi.json`, `en.json`) của module: có dấu tiếng Việt, không raw key, không emoji.
- Copy ảnh gốc sang `assets/sprint_XX_<slug>/` theo quy ước repo, đặt tên `<flow>-step-<NN>-<slug>-<mode>-annot.png`; **không di chuyển/xóa bản gốc**, không sửa TR (TR vẫn là bản canonical duy nhất).
- Không nhúng token, mật khẩu, dữ liệu cá nhân thật vào ảnh/chú thích.
- Với bản cải tiến giao diện, chụp **before/after cùng viewport/cùng route/cùng dữ liệu**, khung đỏ chỉ vùng thay đổi; không dùng ảnh before có nhãn sai quy ước để nhận Pass.

## 4.1. Ngữ cảnh nghiệp vụ phải nhìn thấy trong ảnh (bắt buộc)

- Luồng nhập/xuất/chuyển/kiểm kê: ảnh phải cho thấy **đang thao tác trên kho nào** (`mã - tên kho`, không phải UUID), phân biệt kho nguồn/đích; nếu có stepper, ảnh phải cho thấy **bước hiện tại đang là số mấy**.
- Ảnh không được lộ UUID thay cho tên/code nghiệp vụ; ngày giờ phải là `dd/MM/yyyy HH:mm`; ô chọn hàng hóa phải là picker từ danh mục, không phải ô nhập mã tự do.
- Thông báo success/error/warning phải ở vị trí gần vùng thao tác (góc trên phải hoặc inline trong drawer), **không** nằm dưới chân bảng đè footer/phân trang; nếu có nhiều vai, caption/ảnh phải thể hiện đúng vai đang thao tác.

---

## 5. Hướng dẫn Dual-Mode

### 5.1. Desktop (`>= 1280px`)

- Luồng chính; ảnh chụp full-viewport `1440×1000`. Bảng dùng chung: Header/Footer cố định, chỉ vùng dữ liệu cuộn; nếu bước cần lọc/sort/ẩn cột/đổi thứ tự cột/phân trang hoặc context menu, phải có ảnh riêng cho bước đó.
- Ghi rõ URL/deep-link nếu trạng thái (tab, filter, sort, page, drawer) được lưu trên URL và giữ sau F5/Back/Forward.

### 5.2. Mobile (`390x844`)

- Chỉ trình bày luồng có evidence mobile thật (Ionic device emulation của host hoặc shell Ionic riêng). Nếu luồng không có trên mobile, ghi `N/A — <lý do>` thay vì bỏ trống.
- Ảnh mobile phải thể hiện tab vu tới cuối không cắt chữ, badge một dòng, `overflow = 0`, điều khiển plugin-owned hitbox `>= 40px`, safe-area; ghi rõ nếu nút chỉ thấy sau khi cuộn.

### 5.3. Ảnh phải là luồng end-to-end

Mỗi luồng là chuỗi bước liên tiếp trên cùng một dữ liệu thật (mở màn hình → thao tác → xác nhận kết quả). Không ghép ảnh của nhiều phiên/chức năng rời rạc thành một luồng; không dùng ảnh đối chứng/baseline/historical làm ảnh hướng dẫn.

---

## 6. Checklist tự kiểm tra (đạt / chưa)

| # | Tiêu chí | Đạt | Chưa |
| :-- | :--- | :---: | :---: |
| 1 | Mỗi luồng có tên nghiệp vụ rõ, mục đích và điều kiện trước | [ ] | [ ] |
| 2 | Mỗi bước có đúng một câu mô tả (động từ + đối tượng + nơi thao tác) | [ ] | [ ] |
| 3 | Mỗi bước có ảnh màn hình thật, không có bước nào chỉ có chữ | [ ] | [ ] |
| 4 | Ảnh có khung đỏ đậm đúng vùng cần thao tác, không phải frame trống | [ ] | [ ] |
| 5 | Ảnh đủ phân giải, caption ghi luồng/bước/mode | [ ] | [ ] |
| 6 | Ảnh là luồng end-to-end, không phải ảnh chức năng rời rạc | [ ] | [ ] |
| 7 | Nhãn khớp i18n vi/en, không raw key, không emoji | [ ] | [ ] |
| 8 | Có mục Dual-Mode desktop/mobile hoặc `N/A` có lý do | [ ] | [ ] |
| 9 | ID phần tử ghi đúng source (`#id` ổn định), không bịa | [ ] | [ ] |
| 10 | Không wall-of-text, không lặp TR, có mục luồng chưa QA/giới hạn | [ ] | [ ] |
| 11 | Link ảnh tồn tại; chạy `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` không lỗi | [ ] | [ ] |
| 12 | Mỗi luồng có "vai người thực hiện"; có ít nhất một ảnh thật cho mỗi vai được nêu (topbar hiển thị user thật), không phải một admin chung cho mọi luồng | [ ] | [ ] |
| 13 | Luồng nhập/xuất/chuyển/kiểm kê thấy mã - tên kho (không UUID), đúng nguồn/đích | [ ] | [ ] |
| 14 | 0 UUID trong văn bản/ảnh; mọi ngày giờ là `dd/MM/yyyy HH:mm` | [ ] | [ ] |
| 15 | Có stepper đánh số, bước hiện tại rõ, đồng bộ URL nếu có | [ ] | [ ] |
| 16 | Thông báo không nằm dưới chân bảng/không chắn footer; có phân loại + tự ẩn | [ ] | [ ] |
| 17 | Chọn hàng qua picker danh mục, không nhập tay mã tự do | [ ] | [ ] |
| 18 | Có ảnh before/after cùng viewport cho cải tiến giao diện | [ ] | [ ] |
| 19 | Luồng chia theo vai nhân sự thực tế (tối thiểu các vai được scope chốt, ví dụ Rework 4: V1 Quản trị hệ thống, V2 Quản trị kho, V3 Quản lý vận hành kho, V4 Nhân sự vận hành kho) và có ảnh/bước cho vai phủ định (không quyền) khi scope yêu cầu | [ ] | [ ] |
| 20 | Bảng điều phối việc cần làm (task inbox)/landing theo permission: ảnh chứng minh mỗi vai chỉ thấy việc/ thao tác được phép, không hardcode role | [ ] | [ ] |
| 21 | Kiểm lỗi form: ảnh lỗi inline + focus trường lỗi đầu, giữ dữ liệu, 0 request; có ảnh cho cả trường hợp thiếu nhiều trường | [ ] | [ ] |
| 22 | Bảng có dữ liệu trùng nội dung (nhiều kho cùng SKU/lô/bucket/số lượng): ảnh chứng minh mọi dòng có `#id` duy nhất và context menu thao tác đúng dòng | [ ] | [ ] |
| 23 | Mọi ảnh lấy từ TR canonical **phiên bản mới nhất** (không dùng ảnh lịch sử làm luồng hướng dẫn); ghi rõ phiên bản TR + thư mục evidence và ghi chú P1/Not Run nếu có | [ ] | [ ] |
