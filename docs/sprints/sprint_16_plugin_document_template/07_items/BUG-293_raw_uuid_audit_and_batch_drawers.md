# BUG-293: UUID kỹ thuật vẫn hiển thị trong drawer Kiểm toán và drawer Lỗi lô

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-293` |
| **Sprint** | Sprint 16 — `document-template` |
| **Loại** | UI / Readable content (R6 — UUID/ID kỹ thuật) |
| **Mức độ** | `High` — vi phạm trực tiếp bất biến "không hiển thị UUID thô" của yêu cầu Chủ dự án 2026-12-06; người dùng không đọc được ai thực hiện / chứng từ nào lỗi |
| **Trạng thái** | `Done (QA)` — retest TR-S16-001 4.1 Pass phần audit (4 tab, `—` + tooltip mask + copy) và hết UUID text ở batch error; tàn dư cột "CHỨNG TỪ" tách sang `BUG-298`, tooltip Job ID tách sang `BUG-299` |
| **Owner** | Developer Agent |
| **Phát hiện** | QA retest TR-S16-001 4.0 (baseline working tree 2026-12-06 + plugin image rebuild) |
| **Bằng chứng** | `08_testing/evidence/bug-293-audit-actor-uuid.png`, `08_testing/evidence/flow-10b-batch-errors.png` |
| **Liên quan** | `BUG-292` (còn mở), `TASK-551` §4.1 |

## 1. Hiện tượng (tái hiện được)

Hai drawer vẫn render UUID đầy đủ ở nội dung người dùng đọc:

1. **Drawer Kiểm toán & Nguồn gốc** (màn Kho mẫu → dòng → Kiểm toán):
   `Người thực hiện: 4c69522b-826a-4c14-8aa0-fd33a4992116` ở cả 4 tab `lineage/approval/diff/print-log`.
   - Nguồn: `pages/template-registry.component.html` dòng 423 render `{{ item.actor }}`; API `GET /audit/lineage` chỉ trả `actor` (UUID), không có `display_name`.
   - Kỳ vọng R6: tên người thực hiện đọc hiểu; nếu API không có tên thì `doctpl.common.none` + tooltip mã rút gọn 8 ký tự; UUID đầy đủ chỉ qua "Sao chép ID kỹ thuật".
2. **Drawer Lỗi trong lô** (Hàng loạt → job `THẤT BẠI` → chuột phải → Xem lỗi):
   Cột "CHỨNG TỪ" hiển thị `6faa0712-03ad-4b52-99ba-66a240957bee`.
   - Nguồn: `pages/batch-jobs.component.html` dòng 146 render `{{ item.key }}`; `error_items[].record_id` là UUID.
   - Kỳ vọng thiết kế §4.5: cột hiển thị **record code** đọc hiểu; nếu chỉ có record_id thì mask 8 ký tự + tooltip, không in UUID.

## 2. Bước tái hiện

1. Đăng nhập `integration@example.com` / tenant `integration-office`, mở `/settings/apps/document-template/templates`.
2. Click dòng `HR_LABOR_CONTRACT (QA Tenant)` → drawer chi tiết → "Xem kiểm toán" → tab bất kỳ.
   - Quan sát dòng "Người thực hiện" → UUID đầy đủ.
3. Mở `/batch-jobs` → dòng `52d4ee02…` (`THẤT BẠI`) → chuột phải → "Xem lỗi".
   - Quan sát cột "CHỨNG TỪ" → UUID đầy đủ.

## 3. Kỳ vọng / Thực tế

| Vị trí | Kỳ vọng | Thực tế |
| :--- | :--- | :--- |
| Audit "Người thực hiện" | Tên đọc hiểu hoặc `—` + tooltip mã rút gọn | `4c69522b-826a-4c14-8aa0-fd33a4992116` |
| Batch error "CHỨNG TỪ" | Record code hoặc mã rút gọn + tooltip | `6faa0712-03ad-4b52-99ba-66a240957bee` |

## 4. Ảnh hưởng

- Không có workaround đọc hiểu: người dùng không biết ai đã duyệt/in và chứng từ nào lỗi nếu không đối chiếu DB.
- Là tàn dư của `BUG-292` (High) nên không thể đóng `BUG-292`/`TASK-551`.

## 5. Hướng sửa

- Audit: bổ sung `actor_display_name` từ Core (hoặc map user id → tên qua Core internal proxy) và render tên; fallback `doctpl.common.none` + tooltip `maskId(item.actor)`; raw UUID chỉ trong tooltip/copy.
- Batch error: ưu tiên `record_code`/`source_doc_code`; nếu chỉ có `record_id` thì dùng helper `maskId()` + tooltip, thêm nút "Sao chép ID kỹ thuật".
- Bổ sung test QA/automation chặn UUID trong text node của 2 drawer.

## 6. Kiểm chứng sau sửa

- Mở 2 drawer ở `vi` và `en`, không còn chuỗi UUID trong text node; tooltip chỉ chứa 8 ký tự.
- QA retest cập nhật TR-S16-001 (cùng file) và đóng bug khi Pass.

## 7. Bàn giao triển khai (Developer 2026-12-06)

- `doctpl-display.util.ts`: thêm `isUuid()`; dùng chung `maskId()` (8 ký tự) cho tooltip.
- Audit drawer (`template-registry.component.html|ts`): actor UUID hiển thị `doctpl.common.none`, tooltip `maskId(actor)`, icon info với `doctpl.tooltip.audit.actor`, nút copy ID kỹ thuật (`doctpl.common.copyTechnicalId`, ID `doctpl-templates-audit-copy-actor-<index>`); actor dạng tên đọc hiểu vẫn hiển thị nguyên.
- Batch error drawer (`batch-jobs.component.html|ts`): ưu tiên `record_code`/`source_doc_code`/`code`/`label` đọc hiểu; nếu chỉ UUID thì hiển thị `doctpl.common.none`, tooltip `maskId(record_id)`, icon info + nút copy ID kỹ thuật (`doctpl-batch-errors-copy-record-<index>`). JSON thô vẫn chỉ trong disclosure.
- i18n: thêm `doctpl.common.copyTechnicalId`, `doctpl.tooltip.audit.actor`, `doctpl.tooltip.batch.record` vào plugin vi/en + 13 locale Core (giữ parity 100%).
- Kiểm chứng: `document-template:ui:build` PASS; `document-template:ui:audit` PASS; `i18n:check`/`:strict` PASS; `document-template:validate` PASS; `document-template:server:test` 8/8 PASS; `web:build` PASS. Chưa chạy browser live (QA retest).

## 8. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | QA retest 4.0 phát hiện UUID thô ở audit + batch error; tạo bug `High` | QA/QC |
| 0.2 | 2026-12-06 | Developer mask actor/record, thêm copy ID kỹ thuật và i18n; `Fixed (dev)` chờ QA retest | Developer |
| 0.3 | 2026-12-06 | QA retest 4.1: audit 4 tab `—` + tooltip 8 ký tự + copy toast Pass; batch error text không còn UUID. Tàn dư cột chứng từ in mã lỗi thô → `BUG-298` (Medium); tooltip Job ID full UUID → `BUG-299` (Low). Đóng `BUG-293` | QA/QC |
