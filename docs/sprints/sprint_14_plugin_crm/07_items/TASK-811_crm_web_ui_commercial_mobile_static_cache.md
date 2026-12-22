# [TASK-811] CRM Web UI remaining — Orders/AR/RMA/Tickets/CSAT/Reports/Settings/DocOutput/Audit/Forms, Mobile Ionic & static cache (Sprint 14 — `FEAT-88`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-811` / Task triển khai (Bước 07) / Sprint 14 — `sprint_14_plugin_crm` |
| Severity / trạng thái | **High** / **Blocked — chờ TASK-810 (PM chưa dispatch Dev)** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` (kiểm sau handoff) / PM Gate DoD; independent reviewer **Pending** |
| Ngày / input version | 2026-12-22 / `READ-S14-001` 2.1; `CONF-S14-001` 3.0; `SOL-S14-001` 1.1; `ADR-S14-001` 1.1; `ADR-S14-002` 1.1; `DES-ARCH/DB/API/UI-S14-001` 1.1; `TRACE-S14-001` 1.1; `REV-S14-002` 1.0 (PM Gate DES PASS có điều kiện); baseline code `origin/develop` `2df114d8` (chưa gồm tài liệu Sprint 14; chốt commit sau khi PR #178/#179 merge) |
| depends_on / blocks | depends_on: `TASK-810` · blocks: `TASK-812` · parent: [`FEAT-88`](./FEAT-88_crm_module_11_inprocess.md) |
| Write scope (dự kiến) | Chỉ các đường dẫn dưới đây + cập nhật chính file item này và handoff/bằng chứng Dev theo quy định; **không** sửa ngoài scope, không sửa migration cũ, không `.spec.ts`, không H2/mock DB |

## 1. Mục tiêu & phạm vi

Hoàn thiện UI các màn giao dịch và cấu hình theo `DES-UI-S14-001` 1.1: Sales Orders/Pre-order/Credit check, Contracts/AR/Aging/Receipts, RMA 3 hình thức/restocking, Tickets/SLA/CSAT, Reports, Drawer DocOutput/Email, Drawer Audit & Lineage, Form Studio/Schema render, Settings/Tenant config US-24; Mobile Ionic 390×844, shared tables/context menu/stable IDs/Context Continuity/i18n/theo rule; static cache/build-token config nếu cần (phối hợp TASK-812).

**Nguồn & hợp đồng:** [CONF-S14-001 3.0](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) (AC `AC-09..AC-16, AC-18..AC-23, AC-25..AC-28, AC-30..AC-33`), [DES-ARCH/DB/API/UI](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1, [REV-S14-002](../09_review/02_REV-S14-002_design_gate.md) 1.0, `AGENTS.md` + rule hiện hành; docs-only hiện tại, **chưa dispatch Dev** (chờ chỉ thị triển khai).

**Write scope đường dẫn cụ thể:**

- `plugins/crm/web/** (các màn/service/model/i18n còn lại; không sửa lại cấu trúc core của TASK-810 trừ khi cần tích hợp và ghi rõ)`
- `src/frontend/shared/components/** (chỉ additive nếu cần; ghi rõ)`
- `src/frontend/mobile/** (chỉ nếu module host mobile yêu cầu; ghi rõ thay đổi + regression)`
- `deployments/** (chỉ nginx/static cache config nếu cần; không đổi hạ tầng SME ngoài phạm vi)`
- `docs/sprints/sprint_14_plugin_crm/07_items/TASK-811_crm_web_ui_commercial_mobile_static_cache.md`

## 2. Deliverables / Output cần bàn giao

- Đầy đủ màn desktop/mobile theo `DES-UI` §3: Orders (bao gồm trạng thái BACKORDER, credit check), Contracts/AR/Aging, RMA variants/restocking fee, Tickets/SLA/CSAT, Reports, Drawer `doc-output`, Drawer `audit`, Forms schema render, Settings Tenant config (validate/audit, các toggle Pre-order/CSAT/credit override), mọi bảng dùng `@shared` table mặc định 100/context menu/sticky/scroll reachability.
- Mobile Ionic: 390×844, overflow 0, touch ≥40px, safe-area, menu off-canvas, filter collapse `?filters=1` bảng ≥200px, drawer trọn viewport, ID host light-DOM/shadow selector; 0 `.spec.ts`.
- Static cache: `/modules/crm/**` `no-cache`, SPA/index `no-cache`, asset hash immutable, `styles.css?v=<build-token>`, meta build-token, 11/11 module build; phối hợp TASK-812 validate served==local (Dev pre-check, QA verify).
- i18n parity vi/en đầy đủ (kể cả Referral/Tenant config/error code), Zero-Emoji, stable ID inventory §6.2 đầy đủ, Context Continuity giữ filter/sort/page/cột; cập nhật item.

## 3. Cách kiểm chứng & điều kiện hoàn thành (DoD task)

- Build CRM/web + i18n check pass; kiểm bundle `/modules/crm/main.js` tồn tại sau build; không `.spec.ts`, không native fetch, không thư viện ngoài.
- Smoke UI local (nếu môi trường cho phép): các màn chính, context menu, drawer, form validate, mobile viewport 390×844 overflow 0, 0 console.error; ghi kết quả thực tế, không tuyên bố QA Pass.
- Kiểm stable ID theo `DES-UI` §6.2 + 0 trùng trong phạm vi; Referral hiển thị tên+mã/fallback; không có khu vực/công thức hoa hồng.
- Kiểm static cache header/md5 served==local pre-check nếu deploy local; ghi lệnh/kết quả; QA sẽ xác minh lại độc lập ở TASK-813.

- Ghi rõ lệnh đã chạy/chưa chạy, môi trường (PostgreSQL/Redis thật, schema/DB test riêng, không reset dữ liệu chung), kết quả thực tế; cập nhật trạng thái item + handoff; không tuyên bố QA Done/Closed thay QA/Owner.
- Không commit/push/PR nếu chưa có chỉ thị rõ ràng của người dùng/PM.

## 4. Lưu ý & giới hạn

- Làm sau TASK-810 (cùng thư mục UI, tuần tự); không sửa backend; nếu phát hiện API/contract thiếu ghi blocker thay vì tự mock/đổi contract.
- Không chạy QA chính thức/không tạo TR; mọi screenshot QA/evidence độc lập thuộc TASK-813; không ghi đè evidence cũ.
- Quy tắc chung: tenant `tenant_id` từ phiên đã xác thực + RLS fail-closed dưới `openerp_app`; không import internal module khác; API 4 khuôn mẫu + `code` UPPER_SNAKE_CASE + `ResponseKey` + DTO record + `@JsonProperty` snake_case; 100% i18n/Zero-Emoji; stable ID; không `.spec.ts`; test PostgreSQL/Redis thật; không sửa code/DB ngoài phạm vi.
- `REV-S14-002` là **PM Gate DES PASS có điều kiện**; independent reviewer **Pending**; điều kiện Gate phải được giữ trong handoff/QA/closure.

## 5. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` | Tạo item sau Owner confirmation 2026-12-22 + PM Gate DES `REV-S14-002`; xác định scope/dependency/output/kiểm chứng; **chưa dispatch Dev** | **Blocked — chờ TASK-810 (PM chưa dispatch Dev)** |
