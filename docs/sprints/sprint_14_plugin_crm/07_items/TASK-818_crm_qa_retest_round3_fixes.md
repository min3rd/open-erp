# [TASK-818] Sửa findings QA retest vòng 3 — `BUG-828` (High, Finding A) + `BUG-829` (Medium, Finding B) + hoàn tất `BUG-827` (Sprint 14 — `FEAT-88`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-818` / Task sửa defect sau QA retest vòng 3 (Bước 07) / Sprint 14 — `sprint_14_plugin_crm` |
| Severity / trạng thái | **High** / **In Progress — dispatched `sdlc-developer` 2026-12-23** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` retest cùng `TR-S14-001` (1.4+) / independent reviewer xác nhận lại; PM verify |
| Ngày / input version | 2026-12-23 / `TR-S14-001` **1.3** (`Fail`, Finding A High + Finding B Medium); `BUG-828` High; `BUG-829` Medium; `BUG-827` Medium Open; baseline `origin/develop` `73cf7c4f` (PR #185 merged) |
| depends_on / blocks | depends_on: `TASK-817` (PR #185), `TR-S14-001` 1.3; blocks: QA retest `TR-S14-001` 1.4 → independent reviewer xác nhận → PM Gate DoD/closure; parent [`FEAT-88`](./FEAT-88_crm_module_11_inprocess.md) |
| Write scope | `plugins/crm/src/main/java/...` (role defaults/approval endpoints/DTO/service), `plugins/crm/src/test/java/...`, `plugins/crm/web/src/app/...` (drawer/approval UI + i18n nếu cần), `src/backend/src/main/java/...` chỉ khi thật cần; docs `BUG-827`, `BUG-828`, `BUG-829`, `TASK-818`; **không** sửa migration cũ/AGENTS/rules/`.spec.ts`/`TR-S14-001`/docs PM-QA; không commit/push; không reset/rebuild container/volume dùng chung |

## 1. Mục tiêu & phạm vi

Sửa findings QA retest vòng 3 trên `origin/develop` `73cf7c4f`:
- **`BUG-828` / Finding A (High, bắt buộc):** sau fix `IR-02`, `CREDIT_OVERRIDE`/`CREDIT_LIMIT_CHANGE` (assignee `CFO`) và `CUSTOMER_MERGE` (assignee `CRM_ADMIN`) không còn actor nào duyệt được qua HTTP/UI: role holder thiếu `workflow:task:action` (`403 IAM_PERMISSION_DENIED_FUNCTIONAL`), `admin`/`admin2` `403 WORKFLOW_TASK_NOT_ASSIGNEE`, CRM không có approval-action cho 3 workflow; UI drawer đơn `SO-00019` tab Phê duyệt `approveButtons=0`. Yêu cầu: role holder nghiệp vụ duyệt được end-to-end cho cả 3 workflow (HTTP; UI drawer đơn hàng ít nhất cho `CREDIT_OVERRIDE`, và UI/đường duyệt phù hợp cho credit limit/merge nếu khả thi), callback/outbox áp dụng trạng thái cuối đúng (`CONFIRMED`/hạn mức cập nhật/`MERGED`), SoD/self-approval và fallback `TENANT_ADMIN`/`TENANT_OWNER` giữ nguyên; permission vẫn kiểm đúng vai trò (không mở quyền tràn lan ngoài vai trò nghiệp vụ/approver), test PostgreSQL/Redis thật cho `CFO`/`CRM_ADMIN` + `admin2` 403 + fallback; UI desktop/mobile nếu có nút duyệt.
- **`BUG-829` / Finding B (Medium, bắt buộc):** `ContractDetailDto`/`SalesReturnDetailDto` thiếu `approval_task_id` → drawer Hợp đồng/RMA pending báo "Chưa có công việc phê duyệt đang chờ…" (`unavailable=1`, `submitBtn=0`). Yêu cầu: trả `approval_task_id` của task đang mở (theo contract `CrmResponseKey.Json.APPROVAL_TASK_ID` snake_case như Quotation), drawer hiển thị nút Duyệt/Từ chối và duyệt được end-to-end desktop + mobile `390×844` (0 `console.error`, stable ID, i18n, không hồi quy); test PostgreSQL/Redis thật.
- **`BUG-827` (Medium):** hoàn tất các phần còn Open sau `BUG-828`/`BUG-829` (3/8 workflow duyệt được + UI Hợp đồng/RMA); giữ các phần đã đạt (gán role holder 8/8, fallback, `listUsersByRole`).
- **Không sửa Low** `IR-04`/`IR-05`/`IR-06`, không sửa `BUG-815` (deferred), không mở scope mới.

## 2. Kiểm chứng / đầu ra

- Test backend thật PostgreSQL 16 + Redis 7 (DB/Redis riêng, ví dụ `openerp_test_s14_818_crm` + Redis index trống; override `-Dcrm.test.db`/`-Dcrm.test.redis.index`; không đụng DB/Redis QA/người khác), không H2/mock DB; ghi rõ lệnh + kết quả thật.
- Test UI/i18n/static (không `.spec.ts`): `ng build crm-plugin`, `i18n:check`, `audit:shared-ids` (nếu đổi UI), parity.
- Cập nhật `BUG-827`/`BUG-828`/`BUG-829` (Fixed — chờ QA retest + hàng fix/evidence), `TASK-818` §4/§4B/lịch sử; `git diff --check` sạch; `check-docs.mjs` 0 lỗi; không commit/push.
- Báo cáo: file sửa, phương án chọn (permission/endpoint/UI), test đã chạy + kết quả, giới hạn/blocker, xác nhận trạng thái bug.

## 4. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-23 | `sdlc-pm` | Tạo task sau `TR-S14-001` 1.3 Fail (Finding A High `BUG-828`, Finding B Medium `BUG-829`, `BUG-827` Open); dispatch `sdlc-developer`; baseline `73cf7c4f`; không commit/push | **In Progress — dispatched `sdlc-developer` 2026-12-23** |
