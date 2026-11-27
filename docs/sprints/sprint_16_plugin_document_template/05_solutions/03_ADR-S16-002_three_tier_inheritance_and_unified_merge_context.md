# [ADR-S16-002] Kế Thừa 3 Tầng, Hợp Nhất Biến Trộn Đa Nguồn & Hợp Đồng Liên Plugin

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S16-002 / Quyết định kiến trúc (ADR) / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | In Review (Self-reviewed — đã cập nhật theo OPENQ-S16-001 1.0, chờ Chủ dự án duyệt Design Ready) / 0.2 / 2026-11-27 |
| Owner / reviewer | Solution Architect / Self-reviewed (chờ Chủ dự án duyệt) |
| Đầu vào | [CONF-S16-001](../04_confirmation/01_CONF-S16-001_sprint_16_scope_and_ac.md) 1.1 (`Q3`, `Q4`, `Q12`, `AC-02`, `AC-03`, `AC-13`, `AC-14`, `AC-15`, `AC-22`); [OPENQ-S16-001](../04_confirmation/02_OPENQ-S16-001_pre_solution_gap_analysis.md) 1.0 (`Q-S16-19`, `Q-S16-25`, `F-04`) |
| Đọc trước / đọc tiếp | [ADR-S16-001](./02_ADR-S16-001_dual_render_engine_and_vietnamese_pdf.md) / [DES-ARCH-S16-001](../06_designs/arch/01_DES-ARCH-S16-001_components_and_flows.md) |

---

## 1. Bối cảnh và ràng buộc

1. Hệ thống phải hỗ trợ tùy biến mẫu tài liệu và form tham số kết xuất theo **3 tầng kế thừa**: `System Default` → `Tenant Override` → `Branch Override` (`branch_id` thuộc `org-structure`).
2. Cây Biến Trộn (`Merge Field Picker`) và pipeline lấy dữ liệu trộn phải kết nối tự động tới **Trường lõi (`Entity Registry`)**, **32 loại trường động của `plugins/form`** (gồm `custom_fields_data` JSONB, bảng lặp `GRID`, `IMAGE_UPLOAD`, `SIGNATURE`), **`plugins/workflow`** (lịch sử & chữ ký duyệt), **`org-structure`**, **`employee`**, **`catalog`**, và các phân hệ consumer tương lai (`inventory` S13, `crm` S14, `purchasing` S15).
3. Theo `AGENTS.md` #24, #25 và `agent_architect.md` §2.7–2.8:
   - Tuyệt đối cấm truy vấn SQL chéo bảng giữa các plugin hoặc gọi REST API chéo trực tiếp.
   - Mọi đọc dữ liệu liên plugin qua `PluginDataServiceGrpc` (`PluginDataClient`), **nghiêm cấm hardcode `size = 100` hoặc chỉ đọc trang 1** — phải dùng cơ chế `pageThrough`.
4. Theo `OPENQ-S16-001` (`Q-S16-19`, `Q-S16-25`, `F-04`): **Sprint 16 chỉ seed 2 mẫu chuẩn thuộc các plugin đã có trong hệ thống (`employee`, `form`)**; Sprint 13, 14, 15 tự đóng góp mẫu chuẩn của mình trong sprint tương ứng.

---

## 2. Quyết định kiến trúc

### 2.1. Thuật toán phân giải 3 tầng (`3-Tier Template & Param-Form Resolution`)

Khi nhận yêu cầu phân giải mẫu cho `(tenant_id, branch_id, entity_type, template_code, lang)`:

```mermaid
flowchart TD
    IN["Input: tenant_id, branch_id, entity_type, template_code, lang"] --> C{"Kiem tra Redis Cache"}
    C -->|"Hit"| HIT["Tra TemplateVersion PUBLISHED"]
    C -->|"Miss"| B{"branch_id != NULL & co Branch PUBLISHED?"}
    B -->|"Co"| SEL_B["Chon T3: BRANCH Override (lang -> fallback vi)"]
    B -->|"Khong"| T{"Co Tenant PUBLISHED (branch_id IS NULL)?"}
    T -->|"Co"| SEL_T["Chon T2: TENANT Override (lang -> fallback vi)"]
    T -->|"Khong"| S{"Co System Seed PUBLISHED?"}
    S -->|"Co"| SEL_S["Chon T1: SYSTEM Default (lang -> fallback vi)"]
    S -->|"Khong"| ERR["404 DOCTPL_TEMPLATE_NOT_FOUND"]
    SEL_B & SEL_T & SEL_S --> W["Ghi Redis Cache TTL 10m + Tra ket qua"]
```

- **Quy tắc bảo toàn ngôn ngữ (`lang` Fallback)**: Tại mỗi tầng, ưu tiên tìm `lang` khớp yêu cầu (`vi` hoặc `en`); nếu tầng `BRANCH` không có bản `en` riêng nhưng có bản `vi` ở `BRANCH`, hệ thống ưu tiên đúng ngôn ngữ `en` ở tầng `BRANCH -> TENANT -> SYSTEM` trước khi fallback về `default_lang` để tránh trộn nhầm mẫu ngôn ngữ khác.
- **Khóa mẫu hệ thống (`SYSTEM`)**: Bản ghi có `scope_level = 'SYSTEM'` (tenant chuẩn hệ thống `00000000-0000-0000-0000-000000000001` hoặc `is_system_readonly = true`) không thể `PUT/PATCH/DELETE` từ Tenant UI; Tenant/Branch chỉ gọi `POST /templates/{id}/clone-override` để nhân bản thành phiên bản riêng ở cấp `TENANT` hoặc `BRANCH`.
- **Cache Invalidation**: Khóa Redis `doctpl:resolve:{tenantId}:{branchId|none}:{entityType}:{templateCode}:{lang}` có TTL `600s` và bị xóa ngay khi có thao tác `Publish`, `Archive`, hoặc `Clone` mới trên `template_code` đó.
- **Áp dụng đồng nhất cho `Runtime Parameter Form` (`AC-22`)**: Bảng `plg_doctpl_runtime_param_bindings` lưu ánh xạ `(scope_level, branch_id, template_code) -> (form_id, pinned_form_version | null)` và được phân giải theo đúng cùng thứ tự 3 tầng.

### 2.2. Kiến trúc `Unified Merge Context Graph` (5 lớp dữ liệu)

```json
{
  "org": { "tenant_name": "...", "branch_code": "...", "branch_name": "...", "tax_code": "...", "address": "...", "phone": "...", "bank_account": "...", "logo_url": "...", "stamp_url": "..." },
  "doc": { "id": "...", "code": "PO-2026-001", "status": "APPROVED", "doc_date": "2026-11-27", "partner": { ... }, "lines": [ ... ], "totals": { "subtotal": 1000000, "tax": 100000, "grand_total": 1100000 } },
  "custom": { "form_id": "...", "form_version": 1, "fields": { "delivery_note": "...", "site_photos": [ ... ], "grid_items": [ ... ], "customer_signature": "..." } },
  "approval": { "instance_id": "...", "outcome": "APPROVED", "steps": [ { "node_id": "...", "approver_name": "...", "job_title": "...", "action": "APPROVE", "acted_at": "...", "signature_url": "..." } ] },
  "params": { "reprint_reason": "...", "acting_signer": "...", "hide_unit_price": false }
}
```

### 2.3. Chuẩn `pageThrough` qua `PluginDataServiceGrpc` (`AC-15`)

Mọi truy vấn dữ liệu nhiều bản ghi qua `PluginDataClient` (danh sách dòng chi tiết chứng từ, danh sách nhân sự/chi nhánh, lịch sử `form.version.list`, `workflow` tasks/events, danh sách chứng từ trong Batch Print) **bắt buộc** dùng helper `GrpcPageThroughHelper`:
- Gọi lặp từng trang (`page = 0, 1, 2...`, `size = 100`) tới khi số phần tử trả về `< size` hoặc đạt `total_rows`.
- Có giới hạn an toàn `maxPages` theo cấu hình (`doctpl.grpc.max-pages = 200`, tức tối đa `20.000` dòng/lần nạp tương ứng `maxExportRows` của `PluginDataExecutor`), ném lỗi `DOCTPL_DATA_FETCH_LIMIT_EXCEEDED` nếu vượt ngưỡng thay vì cắt cụt dữ liệu âm thầm.

### 2.4. Tích hợp `plugins/form` theo đúng `form_version` (`EC-01`, `AC-03`, `AC-14`)

- Plugin `form` đã công bố các gRPC queries chuẩn trong `plugins/form/plugin.json`: `form.get`, `form.version.list`, `form.response.get`, `form.response.list` (cùng bảng `plg_form_definitions_versions` và `plg_form_files`).
- Khi dựng **Cây Biến Trộn** cho một `form_id`:
  1. Nạp bản `FormDefinitionVersion` mới nhất để ánh xạ toàn bộ **32 loại trường** vào cây `custom.fields.<field_key>`, đặc biệt phân tách kiểu `GRID` thành nút lặp `{{#each custom.fields.<grid_key>}}` với các cột con, và gắn metadata ảnh cho `IMAGE_UPLOAD` / `SIGNATURE`.
- Khi **Render chứng từ lịch sử** có `(form_id, form_version)` cũ (VD: `form_version = 1` trong khi hiện tại là `v3`):
  1. Gọi `form.version.list` qua `GrpcPageThroughHelper` lọc đúng `version == form_version` trên chứng từ.
  2. Ánh xạ `answers` (`JSONB`) theo đúng schema `v1` để giữ nguyên nhãn cột `GRID`, lựa chọn enum, và file đính kèm trên `plg_form_files`. Trường không có trong mẫu mới render rỗng sạch (`BR-D11`).

### 2.5. Hợp đồng đóng góp Seed & Nguồn Dữ Liệu cho Consumer (`Q-S16-25`, `F-04`)

1. **Giới hạn Seed tại Sprint 16**: Migration `V1.0.1__system_seeded_templates.sql` của Sprint 16 **chỉ seed 2 mẫu** cho 2 plugin đã có sẵn trong repo (`HR_LABOR_CONTRACT` cho `employee` và `FORM_DYNAMIC_REQUEST` cho `form`).
2. **Cơ chế đóng góp của Sprint 13 (`inventory`), Sprint 14 (`crm`), Sprint 15 (`purchasing`)**:
   - Mỗi Consumer plugin khi triển khai sẽ tự khai báo READ queries trong `plugin.json` của chính nó (`purchasing.po.get`, `purchasing.po.lines.list`, `inventory.gr.get`...).
   - Đăng ký cấu hình nguồn trộn vào `plg_doctpl_data_sources` (qua API quản trị/internal bootstrap) kèm bộ mẫu `System Seed` thuộc phân hệ đó thông qua migration/seed hook của chính Sprint 13/14/15.
   - Nhờ vậy, `document-template` không tạo dữ liệu giả cho các entity chưa tồn tại trong Sprint 16, đồng thời 3 sprint sau cắm thẳng vào engine mà không sửa code lõi.

---

## 3. Hệ quả và kiểm chứng

- **Ưu điểm**: Tách biệt hoàn toàn ranh giới plugin, không seed mẫu mồ côi cho plugin chưa tồn tại, giải quyết triệt để `EC-01` (lệch `form_version`) và `EC-08` (đa chi nhánh).
- **Kiểm chứng**:
  - Test phân giải 3 tầng đủ 4 trường hợp: có `BRANCH`, không có `BRANCH` rơi về `TENANT`, chỉ có `SYSTEM`, khác ngôn ngữ `en/vi`.
  - Test `GrpcPageThroughHelper` với tập dữ liệu `> 250` bản ghi (vượt mốc `size = 100` nhiều trang) đảm bảo không sót dòng nào.
  - Test render bản ghi thật từ `employee` và `form` (gắn `form_version = 1` sau khi Form đã publish `v2` xóa bớt cột).

---

## 4. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Chốt cơ chế phân giải 3 tầng, Merge Context 5 lớp và hợp đồng `pageThrough` | Solution Architect |
| 0.2 | 2026-11-27 | Cập nhật theo `Q-S16-19`/`Q-S16-25`: chỉ seed 2 mẫu `employee`/`form` trong Sprint 16, S13–S15 tự đóng góp seed khi triển khai | Solution Architect |
