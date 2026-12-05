# [ADR-S16-002] Kế Thừa 3 Tầng, Hợp Nhất Biến Trộn Đa Nguồn & Hợp Đồng Liên Plugin

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | ADR-S16-002 / Quyết định kiến trúc (ADR) / Sprint 16 |
| Trạng thái / phiên bản / cập nhật | Design Ready — Pending Owner Approval (Self-reviewed; `DR-S16-09` đã đóng ở mức tài liệu, chờ review độc lập) / 0.4 / 2026-12-05 |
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
- **Khóa mẫu hệ thống (`SYSTEM`)**: Bản ghi có `scope_level = 'SYSTEM'` và `is_system_readonly = true` (nằm trong schema tenant, `tenant_id` của chính tenant) không thể `PUT/PATCH/DELETE` từ Tenant UI; Tenant/Branch chỉ gọi `POST /templates/{id}/clone-override` để nhân bản thành phiên bản riêng ở cấp `TENANT` hoặc `BRANCH`. Không dùng UUID system xuyên schema.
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

### 2.2a. Field Registry, Merge Semantics & Provenance (`DR-S16-09` — Closed)

#### A. Field descriptor bất biến

Mỗi field trong `MergeFieldTreeDto`/`field_schema` là một descriptor có khóa ổn định:

```json
{
  "field_id": "employee.profile.full_name",
  "source_key": "employee",
  "alias": "employee",
  "field_path": "profile.full_name",
  "field_type": "STRING",
  "cardinality": "ONE",
  "nullable": false,
  "sensitivity": "PII",
  "permission": "employee:profile:read",
  "formatter": "text",
  "formatter_params_schema": {},
  "deprecated": false,
  "schema_hash": "9b7c...e1"
}
```

Quy tắc: `field_id = <source_key>.<field_path>` là duy nhất trong một `template_version` và **không đổi khi alias đổi**; alias chỉ là namespace hiển thị trong cú pháp template (`source_key.alias.field_path`). Field `deprecated` vẫn render được từ snapshot cũ nhưng bị đánh dấu trong UI và không được dùng cho Publish mới nếu `schema_hash` không khớp.

#### B. Namespace & field type chuẩn

| Namespace | Nguồn | Ví dụ field | Ghi chú |
| :--- | :--- | :--- | :--- |
| `org.*` | `org-structure` | `org.branch_name`, `org.tax_code`, `org.logo_url` | 3 tầng Tenant/Branch; không chứa PII nhân sự |
| `doc.*` | Entity Registry của consumer | `doc.code`, `doc.partner.name`, `doc.totals.grand_total` | Chỉ field `public_fields`; `doc.lines` là `MANY` mặc định của consumer |
| `custom.*` | `plugins/form` | `custom.fields.delivery_note`, `custom.fields.grid_items[].amount`, `custom.fields.customer_signature` | 32 loại trường; `GRID` → block lặp; `IMAGE_UPLOAD/SIGNATURE` → `IMAGE`/`SIGNATURE` |
| `approval.*` | `plugins/workflow` | `approval.outcome`, `approval.steps[].approver_name`, `approval.steps[].signature_url` | Chỉ đọc; không cho sửa lịch sử duyệt |
| `params.*` | Runtime Parameter Form 3 tầng | `params.reprint_reason`, `params.acting_signer` | Bắt buộc khai báo trong form tham số; không lưu PII quá thời hạn |
| `<source_key>.*` | Consumer bổ sung (S13–S15) | `po.lines[].quantity`, `po.supplier.name` | Khai báo qua `plg_doctpl_data_sources`; alias không trùng namespace hệ thống |

`MergeFieldType` ∈ `STRING|NUMBER|DECIMAL|BOOLEAN|DATE|DATETIME|ENUM|IMAGE|SIGNATURE|GRID|JSON`. `MergeSensitivityLevel` ∈ `PUBLIC|INTERNAL|PII|FINANCIAL|SECRET`; `SECRET` không bao giờ được đưa vào field registry (chặn tại ingest). Formatter allowlist: `text`, `num2words_vi`, `num2words_en`, `formatCurrency`, `formatDate`, `formatDateTime`, `upper`, `lower`, `vietQr`, `barcode1d`, `qrVerify`. Không evaluate expression/biểu thức tùy ý từ template.

#### C. Precedence & merge semantics

| Tình huống | Quy tắc |
| :--- | :--- |
| Cùng `entity_type/template_code/lang` ở nhiều tầng | `BRANCH` > `TENANT` > `SYSTEM`; nếu tầng đó không có đúng `lang`, tìm `lang` yêu cầu ở tầng thấp hơn trước khi fallback `vi` (theo `ADR-S16-002` §2.1). |
| Cùng field từ nhiều source | **Không** tự override; mỗi source giữ namespace riêng. Muốn “một field thắng” phải khai báo `COMPUTED` source có `precedence` tường minh và được Validate. |
| `ONE` | Render scalar/object; thiếu field nullable ⇒ chuỗi rỗng sạch; thiếu field non-nullable ⇒ `MISSING_REQUIRED_FIELD` (FAIL nếu source bắt buộc). |
| `MANY` | Render block lặp; bắt buộc `default_sort`, `max_rows`, `join_path`; thứ tự deterministic; rỗng ⇒ block rỗng (không in header lặp vô nghĩa nếu template dùng `{{#if}}`). |
| Partial failure | Chỉ chấp nhận khi `on_missing = EMPTY` hoặc request policy cho phép; output phải mang watermark/diagnostic `PARTIAL_FAILURE`; **không** Publish chính thức nếu thiếu source bắt buộc. |
| Locale/timezone | `vi` mặc định `Asia/Ho_Chi_Minh`, `en` mặc định `UTC`; formatter nhận `locale`/`timezone` từ template version, không lấy từ client. |
| Escaping | DOCX/XLSX escape XML; HTML escape entity; PDF dùng text run đã chuẩn hóa NFC; URL/QR dùng base64url an toàn. Không render HTML thô từ field. |

#### C2. Cú pháp merge chuẩn (dùng chung cho merge engine & Copy Tag)

| Mẫu | Cú pháp | Ghi chú |
| :--- | :--- | :--- |
| Scalar | `{{source_key.field_path}}` hoặc `{{source_key.alias.field_path}}` nếu alias khác source_key | Ví dụ `{{order.code}}`, `{{employee.profile.full_name}}` |
| Object lồng | `{{source_key.a.b.c}}` | Tối đa 3 cấp sau source; field phải có trong `field_schema` |
| Block `MANY` | `{{#each lines}} ... {{/each}}`; bên trong dùng `{{lines.item_code}}` | Chỉ mở cho source `cardinality = MANY`; lồng nhau tối đa 2 cấp; block phải đóng đúng |
| Điều kiện | `{{#if order.partner.tax_code}} ... {{/if}}` (hỗ trợ `{{else}}`) | Chỉ truthy/falsy trên field đã khai báo, không biểu thức tùy ý |
| Formatter | `{{doc.totals.grand_total \| num2words_vi}}`; tham số `{{doc.doc_date \| formatDate:"dd/MM/yyyy"}}` | Formatter allowlist; tham số kiểu chuỗi/số/bool, không eval |
| Param | `{{params.acting_signer}}` | Từ Runtime Parameter Form; không fallback sang field khác nếu thiếu |
| Ảnh/chữ ký | `{{custom.fields.customer_signature}}` trong run ảnh hoặc placeholder ảnh | Render theo `field_type`; không chèn base64 thô vào XML text |
| Escape | `{{'{{'}}` / `{{'}}'}}` khi cần in ký tự literal | Validator hiểu escape, không báo lỗi block |

`TemplateTagValidator` kiểm tra cân bằng block, loại source (`ONE` không được `#each`), formatter allowlist và field tồn tại; lỗi trả theo `field_id`/`source_key` để UI highlight đúng vị trí. Cú pháp này là hợp đồng bắt buộc cho Merge Field Picker (Copy Tag) và `DocxRunCoalescer`.

#### D. Validation diagnostics (typed)

| Mã | Khi nào | Mức | Hành vi |
| :--- | :--- | :---: | :--- |
| `MISSING_REQUIRED_FIELD` | Field non-nullable không có trong schema/record | FAIL | Chặn Publish/preview chính thức |
| `UNKNOWN_FIELD` | Template dùng field không có trong registry | FAIL | Chặn Publish; gợi ý field gần đúng |
| `DEPRECATED_FIELD` | Field còn trong snapshot cũ nhưng đã deprecate | WARN | Cho preview; chặn Publish mới |
| `SOURCE_EMPTY` | Nguồn optional không có dòng | INFO | Render rỗng có provenance |
| `SOURCE_TIMEOUT` / `SOURCE_FORBIDDEN` | Timeout hoặc thiếu quyền | FAIL nếu required, EMPTY nếu optional | Diagnostic theo source; không lộ dữ liệu |
| `SOURCE_SCHEMA_MISMATCH` | `schema_hash` khác manifest | FAIL | `STALE`, buộc validate lại |
| `PARTIAL_FAILURE` | Một phần nguồn lỗi | WARN/FAIL theo policy | Không phát hành output chính thức nếu FAIL |

#### E. Provenance manifest & snapshot consistency

```json
{
  "as_of": "2026-12-05T09:30:00Z",
  "plan_hash": "sha256:5d0c…",
  "query_manifest_version": "2026-12-05.1",
  "template_version_id": "0b6d…0001",
  "sources": [
    { "source_key": "employee", "query_version": 4, "schema_hash": "9b7c…e1", "row_count": 1,
      "record_ids": ["e1…"], "fingerprint_sha256": "aa…01", "status": "OK" },
    { "source_key": "lines", "query_version": 5, "schema_hash": "3ad0…77", "row_count": 12,
      "record_ids": ["l1…","l2…"], "fingerprint_sha256": "bb…02", "status": "OK" }
  ]
}
```

- Manifest được ghi **cùng transaction** với `output_snapshots`; append-only; là nguồn duy nhất để giải thích lineage và QR `STALE_MODIFIED`.
- `source_fingerprint_sha256` của snapshot được tính từ các field cốt lõi + manifest hash; QR verify so sánh fingerprint hiện tại với manifest, không đọc lại toàn bộ template.
- Preview/render/email trong cùng một request dùng cùng `as_of`, `plan_hash` và source versions; nếu một nguồn thay đổi giữa chừng, request fail với `DOCTPL_DATA_SOURCE_SCHEMA_MISMATCH` thay vì trộn dữ liệu.
- Không cache payload nguồn chứa PII; chỉ cache descriptor/plan theo tenant. Snapshot cũ render lại từ bytes đã lưu, không truy vấn lại source trừ khi người dùng yêu cầu kiểm tra độ tươi.

### 2.3. Chuẩn `pageThrough` qua `PluginDataServiceGrpc` (`AC-15`)

Mọi truy vấn dữ liệu nhiều bản ghi qua `PluginDataClient` (danh sách dòng chi tiết chứng từ, danh sách nhân sự/chi nhánh, lịch sử `form.version.list`, `workflow` tasks/events, danh sách chứng từ trong Batch Print) **bắt buộc** dùng helper `GrpcPageThroughHelper`:
- Gọi lặp từng trang bằng `page`/`size` cấu hình trong execution plan (không hardcode `size = 100`) tới khi số phần tử trả về `< requested_size` hoặc đạt `total_rows`.
- Có giới hạn an toàn `maxPages` theo cấu hình (`doctpl.grpc.max-pages = 200`, giới hạn tổng theo `maxExportRows` của `PluginDataExecutor`), ném lỗi `DOCTPL_DATA_FETCH_LIMIT_EXCEEDED` nếu vượt ngưỡng thay vì cắt cụt dữ liệu âm thầm.
- Cursor/page request phải giữ deterministic ordering; retry không được nhân bản record và phải hủy khi timeout/circuit-breaker/cancellation.

### 2.4. Tích hợp `plugins/form` theo đúng `form_version` (`EC-01`, `AC-03`, `AC-14`)

- Plugin `form` đã công bố các gRPC queries chuẩn trong `plugins/form/plugin.json`: `form.get`, `form.version.list`, `form.response.get`, `form.response.list` (cùng bảng `plg_form_definitions_versions` và `plg_form_files`).
- Khi dựng **Cây Biến Trộn** cho một `form_id`:
  1. Nạp bản `FormDefinitionVersion` mới nhất để ánh xạ toàn bộ **32 loại trường** vào cây `custom.fields.<field_key>`, đặc biệt phân tách kiểu `GRID` thành nút lặp `{{#each custom.fields.<grid_key>}}` với các cột con, và gắn metadata ảnh cho `IMAGE_UPLOAD` / `SIGNATURE`.
- Khi **Render chứng từ lịch sử** có `(form_id, form_version)` cũ (VD: `form_version = 1` trong khi hiện tại là `v3`):
  1. Gọi `form.version.list` qua `GrpcPageThroughHelper` lọc đúng `version == form_version` trên chứng từ.
  2. Ánh xạ `answers` (`JSONB`) theo đúng schema `v1` để giữ nguyên nhãn cột `GRID`, lựa chọn enum, và file đính kèm trên `plg_form_files`. Trường không có trong mẫu mới render rỗng sạch (`BR-D11`).

- **Ảnh & chữ ký từ `plugins/form` (`IMAGE_UPLOAD`, `SIGNATURE`)**: `form.file.get` chỉ trả metadata (`file_id`, `file_name`, `mime_type`, `size_bytes`, `checksum_sha256`); bytes lấy qua **Core `InternalPluginFileProxyResource`** (`/api/v1/internal/plugin-files/form/{fileId}`) với service token + tenant đã xác thực. Không đọc trực tiếp bucket của `form`, không gọi REST chéo, không nhận storage key từ client. Proxy giới hạn `10 MB/file`, allowlist `image/png|jpeg|webp`, trả `checksum_sha256` để S16 đối chiếu manifest; ảnh vượt hạn mức bị `ImageResizer` xử lý sau khi tải, không cắt âm thầm.

### 2.5. Hợp đồng đóng góp Seed & Nguồn Dữ liệu cho Consumer (`Q-S16-25`, `F-04`)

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
  - Test field registry: mỗi namespace có ít nhất 1 fixture; `UNKNOWN_FIELD`, `MISSING_REQUIRED_FIELD`, `DEPRECATED_FIELD`, `PARTIAL_FAILURE` trả đúng mã; hai request preview/render liên tiếp dùng cùng `plan_hash`/`as_of` cho cùng provenance manifest.
  - Test snapshot consistency: sửa source record sau khi snapshot đã phát hành không làm thay đổi bytes/manifest cũ; QR verify báo `STALE_MODIFIED` khi fingerprint hiện tại lệch manifest.
  - Test escaping: field chứa `<script>` trong DOCX/XLSX/HTML/PDF không tạo markup/không phá XML; formatter không nhận expression tùy ý.

---

## 4. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-11-27 | Chốt cơ chế phân giải 3 tầng, Merge Context 5 lớp và hợp đồng `pageThrough` | Solution Architect |
| 0.2 | 2026-11-27 | Cập nhật theo `OPENQ-S16-001` 1.0: `form_version`, 2 seed, `GrpcPageThroughHelper`, hợp đồng consumer | Solution Architect |
| 0.3 | 2026-12-05 | Bổ sung field registry, merge semantics, formatter/escaping, provenance manifest và pageThrough theo size cấu hình; loại bỏ hardcode `size = 100` | Solution Architect |
| 0.4 | 2026-12-05 | Đóng `DR-S16-09`: đặc tả field descriptor/namespace/type/sensitivity, precedence, bảng diagnostics, provenance manifest và snapshot consistency + test bắt buộc | Solution Architect |
