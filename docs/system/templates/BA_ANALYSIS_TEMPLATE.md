# [ANL-SXX-NNN] Phân Tích Nghiệp Vụ Chi Tiết Theo Từng Thao Tác — <Tên Phân Hệ / Tính Năng>

> Copy vào `02_analysis/<NN>_ANL-S<XX>-<NNN>_<slug>.md` theo [chuẩn tài liệu](../../../.agents/rules/documentation_standards.md). Thay toàn bộ nội dung trong `<...>` trước khi gửi review.
> **Điểm Review 1 của Chủ dự án / Khách hàng:** Tài liệu này là **một trong hai điểm review trọng tâm** (cùng [SA_UI_DESIGN_TEMPLATE.md](./SA_UI_DESIGN_TEMPLATE.md)). BA bắt buộc mô tả **chi tiết từng luồng nghiệp vụ theo từng thao tác cụ thể (`FLxx-Syy`)** để SA ánh xạ 1-1 sang từng màn hình và từng nút bấm mà không phải suy đoán.

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `ANL-SXX-NNN` / Phân tích nghiệp vụ (BA — Điểm Review 1) / Sprint XX (`sprint_XX_<slug>`) |
| Trạng thái / phiên bản / cập nhật | Draft / 0.1 / YYYY-MM-DD |
| Owner / reviewer | `sdlc-ba` (<tên cụ thể>) / Chưa review |
| Đầu vào | `../01_raw_notes/01_RAW-SXX-001_<slug>.md` (v0.1), `../03_benchmarks/01_BENCH-SXX-001_<slug>.md` (v0.1) |
| Đọc trước / đọc tiếp | Đọc trước: `00_READING_GUIDE.md` → `RAW-SXX-001` / Đọc tiếp: `CONF-SXX-001` → `DES-UI-SXX-001` (Điểm Review 2) |

---

## 1. Bối Cảnh, Phạm Vi, Vai Trò & Mô Hình Trạng Thái

### 1.1. Bối cảnh & Mục tiêu Nghiệp vụ
- Bài toán thực tế cần giải quyết và nhóm hình thái doanh nghiệp áp dụng (ví dụ: Sản xuất, Thương mại, Dịch vụ).
- Kết quả người dùng đạt được sau khi đọc và duyệt tài liệu này.
- Phân tách rõ: **Trong phạm vi (`In-Scope`)** và **Ngoài phạm vi (`Out-of-Scope`)**.

### 1.2. Ma Trận Vai Trò, Quyền Hạn & Phạm Vi Dữ Liệu (`Actors & Data Scope`)

| Vai trò (Actor) | Mã vai trò / nhóm quyền | Phạm vi dữ liệu (`OWN / TEAM / BRANCH / ALL`) | Thao tác chính được phép | Giới hạn / Bất kiêm nhiệm (`SoD`) |
| :--- | :--- | :--- | :--- | :--- |
| `<Vai trò 1>` | `<role_code>` | `<OWN / BRANCH / ALL>` | `<Xem / Tạo / Gửi duyệt / ...>` | `<Ví dụ: không tự duyệt chứng từ do mình lập>` |

### 1.3. Ranh Giới Tích Hợp Liên Module (`Modular Monolith SME — In-Process`)
- Mọi giao tiếp đồng bộ liên module dùng interface CDI công bố trong package `api/` (DTO `record`, không lộ entity nội bộ); sự kiện bất đồng bộ dùng `ModuleEventPublisher` / `module_outbox_events` (idempotent theo `event_id`). Cấm REST nội bộ, gRPC hay Kafka giữa các module.

| Module / Nền tảng | Dữ liệu / Trách nhiệm do module đó sở hữu | Chiều tích hợp với module này | Xử lý khi module đích đang tắt (`INACTIVE`) |
| :--- | :--- | :--- | :--- |
| Core (`IAM / Org / Module Registry`) | Xác thực `tenant_id`, RBAC, Data Scope, bật/tắt module | `<Đọc context / kiểm quyền>` | Nền tảng luôn bật |
| `<module_khac>` | `<Dữ liệu gốc / sự kiện>` | `<Đọc CDI api / Phát-Nghe outbox>` | `<Chặn thao tác / cảnh báo nghiệp vụ rõ ràng>` |

### 1.4. Mô Hình Trạng Thái Chứng Từ (`Entity State Machines`)

| Đối tượng | Danh sách trạng thái (Enum + Nhãn nghiệp vụ) | Chuyển trạng thái hợp lệ (`Từ -> Tới`) | Điều kiện & Ai được thực hiện | Có thể sửa/xóa không? |
| :--- | :--- | :--- | :--- | :--- |
| `<Thực thể>` | `DRAFT` (Nháp) → `PENDING` (Chờ duyệt) → `APPROVED` (Đã duyệt) → `CANCELLED` (Đã hủy) | `<Chi tiết từng cạnh chuyển>` | `<Vai trò, quy tắc BR-*, SoD>` | `<Chỉ sửa ở Nháp; cấm xóa bản đã duyệt>` |

---

## 2. Danh Mục Luồng Nghiệp Vụ (`Business Flow Index`)

> Liệt kê toàn bộ luồng nghiệp vụ (`FL01`, `FL02`, ...). Mỗi `FLxx` bắt buộc có một mục chi tiết tại Phần 3 kèm bảng thao tác `FLxx-Syy` đầy đủ.

| Mã luồng | Tên luồng nghiệp vụ | Vai trò chính | Điều kiện kích hoạt / Bắt đầu | Kết quả sau luồng | Nền tảng | Liên kết `US / BR / AC` |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL01` | `<Tên luồng 1>` | `<Actor>` | `<Sự kiện / điều kiện>` | `<Trạng thái / dữ liệu tạo ra>` | Desktop / Mobile | `US-01`, `BR-01`, `AC-01` |

---

## 3. Đặc Tả Chi Tiết Từng Luồng Theo Từng Thao Tác (`Step-by-Step Operational Flows`)

> **Quy tắc bắt buộc (chống mô tả mơ hồ):**
> 1. Mỗi bước phải có **`Mã thao tác (OP ID)` duy nhất** dạng `FLxx-Syy` (ví dụ `FL01-S01`, `FL01-S02`). Mã này **không đổi** khi sửa câu chữ và được SA dùng làm khóa ánh xạ 1-1 sang `SCR-SXX-NN / ACT-SXX-NNN / #id` trong `DES-UI`.
> 2. Cấm viết chung chung kiểu "người dùng quản lý đơn hàng" hay "hệ thống xử lý". Phải ghi rõ: **đang đứng ở đâu → nhập trường nào → bấm đúng nút/menu nào → hệ thống kiểm tra/tính gì → UI đổi ra sao → lỗi gì nếu sai**.
> 3. Phải bao phủ cả **nhánh lỗi, quyền/SoD, trùng lặp, xung đột đồng thời, trạng thái rỗng** và **nền tảng Mobile** nếu có.

### 3.1. `FL01` — `<Tên Luồng Nghiệp Vụ>`

- **Mục tiêu:** `<Mục đích nghiệp vụ cụ thể>`
- **Điều kiện tiên quyết (`Pre-conditions`):** `<Quyền, dữ liệu danh mục, trạng thái module, trạng thái chứng từ>`
- **Kết quả sau luồng (`Post-conditions`):** `<Dữ liệu được lưu, trạng thái mới, thông báo, sự kiện phát ra>`
- **Liên kết:** `US-*`, `BR-*`, `EC-*`, `AC-*`

```mermaid
flowchart LR
    S01["FL01-S01: Mở danh sách"] --> S02["FL01-S02: Nhập thông tin"]
    S02 --> Check{"Kiểm tra BR-*"}
    Check -->|"Hợp lệ"| S03["FL01-S03: Lưu & Trình duyệt"]
    Check -->|"Sai/Thiếu"| Err["Báo lỗi tại trường nhập"]
```

**Bảng Thao Tác Chi Tiết (`FL01`):**

| Mã thao tác (OP ID) | Vai trò & Nền tảng | Điểm vào / Ngữ cảnh màn hình | Thao tác cụ thể của người dùng | Dữ liệu đầu vào & Ràng buộc nghiệp vụ | Xử lý hệ thống & Tích hợp | Kết quả hiển thị & Trạng thái sau thao tác | Nhánh lỗi & Ngoại lệ |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `FL01-S01` | `<Vai trò>` · Desktop | `<Menu / Danh sách nào>` | `<Mở màn hình, lọc/tìm kiếm, bấm nút nào>` | `<Bộ lọc, quyền, BR-*>` | `<Truy vấn theo tenant_id + data scope, đồng bộ URL>` | `<Bảng/thẻ hiển thị, trạng thái rỗng nếu chưa có dữ liệu>` | `<Thiếu quyền -> ẩn/403; module tắt -> thông báo ngừng kích hoạt>` |
| `FL01-S02` | `<Vai trò>` · Desktop | `<Drawer / Split-view / Form nào>` | `<Nhập từng trường cụ thể, chọn từ danh mục, bấm nút lưu/xác nhận>` | `<Trường bắt buộc/tùy chọn, format, rule trùng lặp, SoD>` | `<Validate, khóa đồng thời nếu có, ghi audit log, gọi CDI api/outbox>` | `<Toast thành công nghiệp vụ, cập nhật dòng/badge, giữ filter URL, chuyển trạng thái>` | `<Lỗi inline đúng 1 nơi dưới trường lỗi; trùng mã -> 409; tự duyệt -> 403 SoD>` |

*(Lặp lại đúng cấu trúc 3.x cho mọi `FL02`, `FL03`, ... đến hết danh mục ở Phần 2.)*

---

## 4. Bộ Quy Tắc Nghiệp Vụ (`BR-*`), Tình Huống Biên (`EC-*`) & User Stories (`US-*`)

### 4.1. Quy tắc nghiệp vụ (`BR-*`)
| Mã BR | Tên quy tắc | Mô tả chi tiết & điều kiện kiểm tra | Luồng `FLxx-Syy` áp dụng |
| :--- | :--- | :--- | :--- |
| `BR-01` | `<Tên>` | `<Công thức / điều kiện / giới hạn>` | `FL01-S02` |

### 4.2. Tình huống biên (`EC-*`)
| Mã EC | Tình huống biên | Kỳ vọng xử lý nghiệp vụ | Luồng liên quan |
| :--- | :--- | :--- | :--- |
| `EC-01` | `<Tình huống đồng thời / dữ liệu lệch / hủy giữa chừng>` | `<Cách hệ thống bảo toàn dữ liệu>` | `FL01-S02` |

### 4.3. Danh sách User Stories (`US-*`)
- **`US-SXX-01`** (*`<Vai trò>`*): As a `<role>`, I want `<action>` so that `<benefit>`. (Ánh xạ: `FL01`, `BR-01`, `RAW-SXX-001`).

---

## 5. Yêu Cầu Giao Diện, Copy Nghiệp Vụ & Tiêu Chí Phi Chức Năng (`NFR Upfront`)

Tuân thủ [agent_ba.md](../../../.agents/rules/agent_ba.md) §4–§5 và [ui_ux_standards.md](../../../.agents/rules/ui_ux_standards.md) §7–§13:
1. **Copy thuần nghiệp vụ:** mọi nhãn, placeholder, tooltip, lỗi, thông báo rỗng/thành công dùng ngôn ngữ người dùng cuối (`vi`/`en` parity 100%, 0 emoji Unicode, 0 thuật ngữ kỹ thuật như route, permission key, UUID, DB/cache/SQL/API/XML/JSON).
2. **Header, Alignment & Data View:** mỗi màn 1 `<h1>`; không lặp tiêu đề/phụ đề/breadcrumb; control desktop 32±1px, mobile ≥40px; footer không che trường cuối; bảng cố định header/footer, mặc định 100 dòng/trang, ẩn/hiện & đổi thứ tự cột, menu chuột phải (fallback mobile ≥40px).
3. **Liên tục ngữ cảnh, URL & Static Cache:** giữ ngữ cảnh theo `tenant + user` (URL-first, `replaceUrl`, 1 request dữ liệu); đồng bộ tab/filter/sort/page/drawer lên URL; ID ổn định duy nhất; `index.html` & `/modules/**` `no-cache`, root asset hash `immutable`, served == local.
4. **Ma trận thao tác Desktop Web vs. Mobile Ionic (`390×844`):**

| Nhóm luồng / thao tác | Desktop (`1440×1000`, `1366×768`, `840×700`) | Mobile (`390×844`, low `911×433`) | Ghi chú phạm vi |
| :--- | :---: | :---: | :--- |
| `<FL01>` | Đầy đủ | `<Đầy đủ / Rút gọn / Không đưa lên mobile>` | `<Lý do nếu rút gọn>` |

### Ghi chú kỹ thuật (không hiển thị UI)
- `<Ghi chú dành riêng cho SA/Dev: migration, lock đồng thời, tích hợp CDI/outbox; không đưa vào copy người dùng cuối.>`

---

## 6. Checklist Cổng Review Điểm 1 (BA Operational Flow Gate)

- [ ] Mọi luồng nghiệp vụ có mã `FLxx` trong Danh mục (Phần 2) và bảng thao tác 8 cột đầy đủ (Phần 3).
- [ ] Mọi bước thao tác có `OP ID` duy nhất (`FLxx-Syy`), ghi rõ người làm, màn hình, trường nhập, nút bấm, xử lý hệ thống, kết quả và nhánh lỗi (0 bước mơ hồ).
- [ ] Đủ quy tắc `BR-*`, tình huống biên `EC-*`, ràng buộc phân quyền/SoD, lưu vết audit, và tách rõ Desktop vs Mobile.
- [ ] Đủ tiêu chí NFR upfront (copy nghiệp vụ, 1 `<h1>`, alignment, Context Continuity, URL state, static cache, viewport matrix).
- [ ] 0 emoji Unicode; 0 từ kỹ thuật trong copy nghiệp vụ đề xuất; sẵn sàng bàn giao 1-1 cho SA (`DES-UI`).

---

## 7. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Thay đổi | Người thực hiện / Trạng thái review |
| :--- | :--- | :--- | :--- |
| 0.1 | YYYY-MM-DD | Khởi tạo theo chuẩn BA_ANALYSIS_TEMPLATE | `sdlc-ba` / Draft |
