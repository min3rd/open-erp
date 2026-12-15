# TASK-624 — Form UI/model hiển thị entity_write_status PENDING

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-624 / Task / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Severity / trạng thái | **Low** / **Deferred (PM closure reconciliation 2026-12-15)** — model/UI PENDING + 13 locale i18n + Stable ID đã build PASS (HANDOFF-S21-030), nhưng Dual-Mode Browser Testing/QA chưa chạy trong Sprint 21 vì AC-S21-16 N/A (DES-UI 0.9.1, không UI mới); lý do không chặn đóng (Low), owner sdlc-developer/Frontend, đích backlog Sprint 22 |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-pm` + QA/reviewer độc lập |
| Cập nhật / input version | 2026-12-12 / [CONF-S21-001](../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.3**; [HANDOFF-S21-030](00_HANDOFF-S21-030_stage07_wave1.md) **1.0**; [TASK-621](TASK-621_form_plugin_outbox_producer_target_consumer.md) 0.7; [DES-ARCH](../06_designs/architecture/01_DES-ARCH-S21-001_plugin_db_runtime_and_flow.md) 0.12 §16.10 #7; [DES-API](../06_designs/api/01_DES-API-S21-001_plugin_connection_contract.md) 1.4 §3.2–3.4 |
| depends_on / blocks / parent | TASK-621, TASK-622 / không chặn runtime direct / FEAT-74 |
| Write scope / baseline | `plugins/form/web/**` (kèm output build `plugins/form/src/main/resources/META-INF/resources/**` do `npm run form:ui:build` sinh), `TASK-624` item file; không `.spec.ts` / nhánh `feat/sprint-21-plugin-direct-db` + working tree Sprint 21 |

## 1. Mục tiêu

Bổ sung trạng thái `PENDING`/`UNKNOWN` vào model/UI form và đủ 13 file i18n (`plugins/form/web/src/i18n/*.json`) cho màn hình Responses hiển thị `entity_write_status`; giữ 100% i18n, Zero-Emoji, Stable Element ID (`form-responses-entity-write-status-<key>`), High Density & Sharp, không thêm modal, không viết `.spec.ts`.

## 2. Kết quả triển khai (2026-12-12 — W1-C)

### 2.1. Thay đổi mã nguồn
- [form.model.ts](../../../../plugins/form/web/src/app/form.model.ts): bổ sung type `FormEntityWriteStatus = 'PENDING' | 'OK' | 'FAILED' | 'SKIPPED' | 'UNKNOWN'` và các trường khớp `FormResponseDto` (`entity_write_error?: string | null`, `entity_write_event_id?: string | null`, `submitted_by_user_id?: string | null`).
- [form-screen.component.ts](../../../../plugins/form/web/src/app/form-screen.component.ts):
  - Thêm `normalizeEntityWriteStatus()`, `entityWriteStatusKey()`, `entityWriteStatusHintKey()`, `isEntityWritePending()`, `responseIdSlug()`.
  - Cập nhật `entityVariant()` ánh xạ `PENDING -> ColorVariant.WARNING`, `OK -> ColorVariant.SUCCESS`, `FAILED -> ColorVariant.DANGER`, `SKIPPED`/`UNKNOWN -> ColorVariant.DEFAULT` (tương thích light & dark mode qua CSS design tokens `--op-warning`/`--op-success`/`--op-danger`).
  - Cập nhật `loadResponses()` đồng bộ lại `selectedResponse` theo `id` sau khi bấm Refresh để trạng thái `PENDING -> OK/FAILED` cập nhật đồng thời ở bảng và panel chi tiết.
  - Cập nhật `filteredResponses()` cho phép tìm kiếm theo cả mã trạng thái lẫn nhãn i18n đã dịch.
- [form-screen.component.html](../../../../plugins/form/web/src/app/form-screen.component.html):
  - Thay raw `{{ response['entity_write_status'] }}` bằng `{{ entityWriteStatusKey(...) | translate }}` (100% i18n, Zero-Raw Display Values).
  - Bổ sung `<app-icon name="clock" size="xs" [decorative]="true" />` (SVG chuẩn, Zero-Emoji) và tooltip `title` i18n cho badge `PENDING`; thêm icon `info` kèm tooltip giải thích xử lý bất đồng bộ + dòng `entity_write_event_id` gọn trong panel chi tiết khi có event ID.
  - Chuẩn hóa Stable Element ID duy nhất theo từng bản ghi (sửa lỗi cũ trùng `form-screen-badge-10` trên mọi dòng): `form-responses-row-<id>`, `form-responses-entity-write-status-<id>`, `form-responses-entity-write-status-icon-<id>`, `form-responses-detail-panel`, `form-responses-entity-write-status-detail-<id>`, `form-responses-entity-write-status-detail-icon-<id>`, `form-responses-entity-write-pending-hint-<id>`, `form-responses-entity-write-pending-info-icon-<id>`, `form-responses-entity-write-error-<id>`, `form-responses-entity-write-event-id-<id>`.
  - Xác nhận `form-fill.component.*` không hiển thị `entity_write_status` trên màn hình xác nhận công khai nên giữ nguyên, không lộ trạng thái ghi nội bộ ra người điền ẩn danh.
- `plugins/form/web/src/i18n/{ar,de,en,es,fr,id,ja,ko,pt-BR,ru,th,vi,zh-CN}.json`: bổ sung đồng bộ 11 key mới (`PLUGIN_FORM_RESPONSE_ENTITY_EVENT`, `PLUGIN_FORM_ENTITY_WRITE_STATUS_{PENDING,OK,FAILED,SKIPPED,UNKNOWN}`, `PLUGIN_FORM_ENTITY_WRITE_STATUS_{PENDING,OK,FAILED,SKIPPED,UNKNOWN}_HINT`) đầy đủ cả 13 locale (tổng 328 key/file, 0 key thiếu/thừa, 0 emoji).
- Build bundle output sinh tự động bởi `npm run form:ui:build`: `plugins/form/src/main/resources/META-INF/resources/{main.js,styles.css,i18n/*.json}`.

### 2.2. Bằng chứng kiểm chứng (đã chạy thật)
1. `npm run form:ui:build` (Windows PowerShell 5.1, root `D:\Projects\open-erp`) -> **PASS** (`EXIT_CODE=0`, 0 errors; chỉ có warning budget có sẵn `main.js` 887.85 kB / initial 1.01 MB vs budget 900.00 kB).
2. Script Node kiểm chứng 13 file locale + Zero-Emoji + Stable IDs + 0 `.spec.ts` -> **PASS** (`VERIFY_EXIT=0`, 13/13 locale đủ 328 key, 11/11 key mới có giá trị không rỗng & 0 emoji, 0 trùng ID, 0 file `.spec.ts`).
3. `node scripts/audit-shared-ids.mjs` -> **PASS** (`AUDIT_EXIT=0`, 0 thiếu ID trong `plugins/form/web`).

### 2.3. Phần chưa chạy & Note cho QA (Chặng 08)
- Chưa chạy Dual-Mode Browser Testing trực tiếp trên trình duyệt (Desktop `>= 1280px` & Mobile `390x844`, Light & Dark mode, 0 `console.error`, `overflow = 0`) — bàn giao QA độc lập kiểm chứng trong `TR-S21-001` khi chạy luồng submit Form OUTBOX tạo bản ghi `PENDING` rồi Refresh sang `OK`/`FAILED`.
- Selector khuyến nghị cho QA script: `#form-responses-row-<responseId>`, `#form-responses-entity-write-status-<responseId>`, `#form-responses-detail-panel`, `#form-responses-entity-write-status-detail-<responseId>`, `#form-responses-entity-write-event-id-<responseId>`, `#form-responses-entity-write-error-<responseId>`.

## 3. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-09 | PM tách item UI nhỏ theo bàn giao Architect; để backlog, chưa chặn DoD kỹ thuật | DES-ARCH 0.9; DES-API 1.2; TASK-621 0.2 |
| 0.2 | 2026-12-12 | PM kiểm tra `plugins/form/web`: xác nhận `form.model.ts` và `form-screen.component.html` đang hiển thị `entity_write_status` thiếu `'PENDING'` và i18n; chuyển **To Do** trong gói 100% (`A3`) | CONF-S21-001 1.3; `plugins/form/web/src/` |
| 0.3 | 2026-12-12 | Developer (`W1-C`) triển khai model/UI `PENDING`, 13 file locale i18n, Stable Element ID, Zero-Emoji; build `npm run form:ui:build` PASS; chuyển **In Review** | HANDOFF-S21-030 1.0; `plugins/form/web/src/` |
