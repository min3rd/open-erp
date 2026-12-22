# REV-S14-002 — Biên Bản PM Gate DES (Bước 06) Sprint 14 — Module `crm` (Module Thứ 11 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `REV-S14-002` / PM Gate DES (Step 06 — Design Review Gate; mở `07_items`/`08_testing`; **không** phải Gate DoD/closure) / Sprint 14 — `sprint_14_plugin_crm` |
| Trạng thái / phiên bản / ngày | **PASS CÓ ĐIỀU KIỆN — PM Gate DES (2026-12-22)** / `1.0` / `2026-12-22` |
| Owner / reviewer | `sdlc-pm` (quyết định gate theo quy trình) / Chủ dự án — Owner confirmation delta 2026-12-22 (`CONF-S14-001` 3.0); **independent design reviewer Pending** (chưa có review độc lập; PM không ký thay reviewer) |
| Đầu vào chính | [READ-S14-001](../00_READING_GUIDE.md) 2.1 · [CONF-S14-001](../04_confirmation/01_CONF-S14-001_sprint_14_scope_and_ac.md) 3.0 · [ANL-S14-001](../02_analysis/01_ANL-S14-001_crm_customer_workflows.md) 1.1 · [SOL-S14-001](../05_solutions/01_SOL-S14-001_crm_module_solution.md) 1.1 · [ADR-S14-001](../05_solutions/02_ADR-S14-001_crm_module_11_modular_monolith.md) 1.1 · [ADR-S14-002](../05_solutions/03_ADR-S14-002_crm_inprocess_integration_contracts.md) 1.1 · [DES-ARCH-S14-001](../06_designs/architecture/01_DES-ARCH-S14-001_crm_module_architecture.md) 1.1 · [DES-DB-S14-001](../06_designs/db/01_DES-DB-S14-001_crm_database_design.md) 1.1 · [DES-API-S14-001](../06_designs/api/01_DES-API-S14-001_crm_api_design.md) 1.1 · [DES-UI-S14-001](../06_designs/ui/01_DES-UI-S14-001_crm_ui_design.md) 1.1 · [TRACE-S14-001](../06_designs/01_TRACE-S14-001_crm_traceability.md) 1.1 · [REV-S14-001](./01_REV-S14-001_sprint_14_analysis_design_review.md) 1.1 |
| Baseline | Nhánh `docs/sprint-14-crm-monolith-rework`, docs-only; code baseline `origin/develop` `2df114d8` (10 module; chưa có code/migration/UI CRM). Gate này chỉ review tài liệu thiết kế; không chạy build/test sản phẩm/QA browser |
| Đầu ra / liên kết | [FEAT-88](../07_items/FEAT-88_crm_module_11_inprocess.md) + [TASK-804..813](../07_items/TASK-804_module_11_platform_registry_permissions_build.md) · [TP-S14-001](../08_testing/01_TP-S14-001_crm_module_test_plan.md) 1.0 |

---

## 1. Mục Tiêu & Phạm Vi Gate DES

Xác định bộ thiết kế 05–06 (`SOL/ADR/ARCH/DB/API/UI/TRACE`) sau rework có **đủ để mở `07_items/` và `08_testing/`** (chưa phải để đóng Sprint hay coi là QA Pass), đối chiếu:
1. `CONF-S14-001` 3.0 — Owner confirmation delta AC/NFR 2026-12-22 (interactive 4 lựa chọn), gồm Q1–Q14, `AC-01..AC-34`, Referral chỉ lưu người giới thiệu, 3 vai trò mới + Tenant config US-24.
2. Rule hiện hành trên `develop` sau PR #177 (AGENTS điều cấm, `core_sdlc`, `agent_architect`, `agent_developer`, `agent_qa` §2.6, `api_standards` §6, `ui_ux_standards` §1–§13, `documentation_standards`).
3. Tính nhất quán chéo: DB ↔ API ↔ UI ↔ ARCH ↔ TRACE ↔ AC/US/BR/EC; không mâu thuẫn, không khoảng trống chặn code/QA.

**Không thuộc phạm vi gate này:** code/migration/ModuleKey/ModuleRegistry/tests thực tế, build, QA browser/API run, evidence, product acceptance, DoD closure (thuộc item/QA/Owner sau này).

---

## 2. Kết Quả Kiểm Tra Gate (Checklist)

| # | Tiêu chí Gate DES | Kết quả | Bằng chứng / ghi chú |
| :---: | :--- | :---: | :--- |
| 1 | Owner xác nhận scope/AC delta có nguồn, phiên bản rõ | **ĐẠT** | `CONF-S14-001` 3.0 `APPROVED` delta bởi Owner interactive 2026-12-22: TẤT CẢ gap Q1/Q5 (A+B)/RMA/CSAT; Referral "Chỉ lưu người giới thiệu"; 3 vai trò + US-24; xác nhận toàn bộ delta `AC-24..AC-33` + AC sửa + `AC-34`; lịch sử 1.0/2.0/3.0 giữ nguyên |
| 2 | Scope in/out, Q&A và AC đo lường được, truy vết được | **ĐẠT** | Q1–Q14; 34 AC (`AC-01..AC-34`); 32 US; 24 BR; 13 EC; 10 flow; Appendix A + `TRACE` 1.1 0 mồ côi; Out-of-Scope chỉ tính/thu chi hoa hồng (không công thức/phiếu/ledger) |
| 3 | Thiết kế đủ DB/API/UI/ARCH để code | **ĐẠT (sau sửa G-01..G-08)** | 41 bảng `crm_*` + RLS/FORCE/grant/append-only; 149 entity/151 RLS; 63 permission/157/159; API 16 nhóm; UI route/ID/table/context/static cache; in-process contracts `PROPOSED` có chủ đích và task riêng |
| 4 | Kiến trúc Modular Monolith in-process, không plugin/REST nội bộ/RPC/broker | **ĐẠT** | CRM module #11; CDI `api/` + outbox `module_outbox_events`; không có runtime/container riêng, không token/endpoint plugin cũ, không `/api/v1/internal/*`, không giao thức/hàng đợi nội bộ; không import internal module khác |
| 5 | Multi-tenant/RLS/RBAC/Data Scope/SoD/Audit | **ĐẠT (sau sửa G-02, G-04)** | `tenant_id` + GUC transaction-local + RLS FORCE dưới `openerp_app`; ma trận 9 vai trò × permission × scope tại `DES-API` §1.5; 3 vai trò mới seed `CFO`/`BRANCH_MANAGER`/`AUDITOR`; `CrmSodGuard`; audit 4 tầng append-only |
| 6 | Danh mục ID, item, dependency, write scope, kiểm chứng | **ĐẠT** | `FEAT-88` Open; `TASK-804..813` 10 task file riêng, scope/dependency/output/DoD rõ; `TASK-813` QA; `TP-S14-001` 1.0; `TR-S14-001` reserved (chưa tạo) |
| 7 | API standards: 4 khuôn mẫu, `code`, `ResponseKey`, DTO record, `@JsonProperty`, enum Java↔TS, test PG/Redis thật | **ĐẠT (sau sửa G-01, G-03)** | `DES-API` 1.1 §1–§7; DTO Referral/enum `ReferrerType`; error Referral 400/403/422; filter enum 200/400; test class roles/referral; không H2/mock DB |
| 8 | UI/UX standards: shared UI, 1 `<h1>`, copy nghiệp vụ, alignment 32±1/≥40px, URL-driven, anti-modal, table 100/sticky/context menu, stable ID, Context Continuity, static cache, Dual-Mode | **ĐẠT (sau sửa G-01, G-07)** | `DES-UI` 1.1 §1–§9 + `ANL` §6; Referral fields/IDs/i18n/fallback; viewport matrix đủ; no `.spec.ts`; no native fetch; no emoji |
| 9 | Nhất quán DB↔API↔UI↔TRACE↔AC (kể cả Referral 6 cột, convert copy/keep, role seed, tenant config) | **ĐẠT (sau sửa G-01..G-08)** | Đã sửa trong đợt gate; xem §3; kiểm chéo lại 34 AC/32 US/24 BR/13 EC; 41 bảng không đổi |
| 10 | Tài liệu/version/status nhất quán; lịch sử được giữ; không ghi đè lịch sử | **ĐẠT** | RAW/ANL/BENCH 1.1; CONF 3.0 giữ 1.0/2.0; SOL/ADR/DES/TRACE 1.1 giữ 1.0; REV-001 addendum 1.1; REV-002 1.0 |
| 11 | Không còn blocker Critical/High trong thiết kế | **ĐẠT** | 0 blocker thiết kế còn mở; các `PROPOSED` contracts/independent reviewer/QA Not Run được ghi điều kiện, không che giấu |
| 12 | Independent reviewer review độc lập | **PENDING** | Chưa có reviewer độc lập; PM Gate xác nhận giới hạn này, không ghi đã review độc lập |

---

## 3. Phát Hiện Trong Gate & Sửa Trước Khi PASS

| Mã | Phát hiện (trước sửa) | Mức | Cách xử lý trong đợt gate |
| :--- | :--- | :---: | :--- |
| `G-01` | Owner đã xác nhận Referral "chỉ lưu người giới thiệu" nhưng DB/API/UI/ARCH chưa có cột/DTO/field/validate/test tương ứng | High | Bổ sung `referrer_type` + 5 cột trên `crm_leads`/`crm_accounts` (`DES-DB` §2.2/§3.2/§3.4, FK/check/index, không bảng hoa hồng); `ReferrerType`/DTO/mã lỗi/filter/convert rule (`DES-API`); form/hiển thị/stable ID/i18n (`DES-UI`); `CrmReferrerService`/security (`DES-ARCH`); `AC-34`, `BR-C24`, `US-32`, `EC-13`, test `TC-S14-034` (`CONF`/`ANL`/`TRACE`) |
| `G-02` | Ma trận 3 vai trò mới + data scope chỉ ghi "đề xuất bổ sung ở implementation"; chưa đủ rõ permission/default/seed cho Gate DES | High | Thêm `DES-API` §1.5 ma trận 9 vai trò × permission × data scope; `ADR-001` `D-140-15` + role seed; `DES-ARCH` §5.1; `DES-DB` §8.1; test `CrmRolePermissionIntegrationTest`; `TASK-804` giao seed 3 role `CFO`/`BRANCH_MANAGER`/`AUDITOR` + mapping an toàn |
| `G-03` | `UpdateSettingsRequest` thiếu `credit_override_enabled` (có trong DB) | Low | Bổ sung vào `DES-API` §5.14; US-24 vẫn bao phủ discount/credit/SLA/DOA/Pre-order/CSAT |
| `G-04` | SoD còn câu "người hưởng hoa hồng không tự duyệt" dù không có hoa hồng trong scope → mâu thuẫn Referral partial | Medium | Sửa `ANL` (Luồng 8/BR-C15) và `ADR-S14-002` §4 thành "người tạo/người đề xuất/sales phụ trách không tự duyệt"; `DES-API` tương ứng; giữ SoD self-approval |
| `G-05` | FK `referrer_account_id` trên `crm_leads` trong khi mẫu tạo `crm_leads` trước `crm_accounts` → rủi ro migration fail | Medium | Ghi rõ thứ tự tạo bảng/`ALTER TABLE` FK trong `DES-DB` §2.2; account self-FK + check `referrer_account_id <> id`; TASK-805 lưu ý |
| `G-06` | Chưa rõ Convert Lead xử lý Referral thế nào (copy hay gộp Account đã có referrer) | Medium | Chốt `CREATE_ACCOUNT` copy `referrer_*`; `MERGE_ACCOUNT` giữ referrer hiện hữu, chỉ điền khi trống + audit (`ANL` BR-C24, `DES-API` §5.2) |
| `G-07` | TRACE/status còn nhãn Pending Owner confirmation; số AC/US/BR/EC cũ (33/31/23/12); thiếu test Referral/role | High | Cập nhật `TRACE` 1.1: 34/32/24/13, 0 mồ côi, thêm `AC-34`/`US-32`/`BR-C24`/`EC-13`, test plan; design docs 1.1 bỏ nhãn Pending; giữ lịch sử |
| `G-08` | Danh mục test API chưa có test role/data scope riêng và test Referral fallback; `TASK-804` chưa nêu rõ role seed/kiểm chứng | Medium | Bổ sung `CrmRolePermissionIntegrationTest`, test Referral vào `DES-API` §7.1/TRACE, `TASK-804` deliverable/checks; `TP-S14-001` §3 |
| `G-09` | Independent reviewer chưa review | Ghi nhận | Không chặn mở item/TP nhưng **Pending** trong Gate, reading guide, TASK 804+; không ghi nhận đã review độc lập |

Không phát hiện blocker Critical/High mới nào còn mở sau sửa G-01..G-08 trong phạm vi thiết kế.

---

## 4. Quyết Định Gate DES

> **PM Gate DES: PASS CÓ ĐIỀU KIỆN (2026-12-22)** — bộ thiết kế 05–06 phiên bản 1.1 đủ điều kiện mở `07_items/` (`FEAT-88`, `TASK-804..813`) và `08_testing/` (`TP-S14-001`; `TR-S14-001` reserved, **chưa tạo**). **Không** phải QA Pass, **không** phải DoD/Closed, **không** thay thế independent reviewer/Owner acceptance.

**Điều kiện đi kèm (phải giữ trong implementation/QA/closure):**
1. **`C-01` — Independent reviewer Pending:** chưa có review độc lập cho thiết kế; ghi rõ trong reading guide/item/QA/closure cho tới khi có reviewer thật.
2. **`C-02` — Chưa triển khai code/DB/UI:** đợt này docs-only; implementation phải theo `TASK-804..813`, không sửa ngoài scope/gate; không tự sửa ModuleKey/Registry/tests/AGENTS/rules ở bước docs.
3. **`C-03` — Test/QA Not Run:** `TP-S14-001` 1.0 mới là kế hoạch; QA chỉ chạy sau Dev handoff `TASK-812`; **một** TR canonical `TR-S14-001`; evidence mới 100%/cross-dir md5 0; không Pass Not Run/Blocked.
4. **`C-04` — Contracts `PROPOSED`:** `inventory` (3 API + payload event additive) thuộc `TASK-806`; `document-template`/`in-app-notification`/`workflow`/`form` thuộc `TASK-807`; phải triển khai thật, không stub/mock DB, fail-closed module tắt; nếu contract thiếu phải quay lại PM/Architect.
5. **`C-05` — Role/Tenant config/Referral:** seed 3 vai trò mới + mapping 9 vai trò; Tenant config US-24; Referral chỉ lưu thông tin, **không** công thức/phiếu/ledger hoa hồng; test trên PostgreSQL/Redis thật (không H2/mock).
6. **`C-06` — Gate DoD/closure riêng:** QA Pass + 0 Critical/High + 3 bộ tài liệu + Owner acceptance + PR merge mới đủ điều kiện đóng FEAT/Sprint; PM không tự ký thay khách hàng/reviewer.

---

## 5. Việc Tiếp Theo

1. Cập nhật `READ-S14-001` 2.1, `REV-S14-001` 1.1 addendum, `TASK-802`, `work_log`/`changelog`/`task_board`; commit docs-only + cập nhật PR #178 (không force-push; không đụng PR #179).
2. Chờ chỉ thị người dùng/PM: merge PR #178 (và PR #179 nếu được duyệt) rồi dispatch Dev theo thứ tự `TASK-804` → `805/806/807` → `808` → `809`/`810` → `811` → `812` → QA `TASK-813`.
3. **Không dispatch Dev/QA trong bước này**; không tuyên bố Done/Pass/Approved/Closed cho sản phẩm; independent reviewer **Pending**.

---

## 6. Lịch Sử Phiên Bản

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-22 | `sdlc-pm` (PM Gate DES) | Review 05/06 1.1 sau Owner confirmation 2026-12-22 (`CONF` 3.0); phát hiện G-01..G-09, sửa G-01..G-08 trước PASS; mở `FEAT-88`/`TASK-804..813` + `TP-S14-001`; điều kiện C-01..C-06; independent reviewer Pending | **PASS CÓ ĐIỀU KIỆN — PM Gate DES (2026-12-22)** |
