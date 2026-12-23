# [TASK-819] Sửa observations QA retest vòng 4 — `BUG-830` (Medium, OBS-01 workflow inbox 403) + `BUG-831` (Low, OBS-02 TopBar role raw) (Sprint 14 — `FEAT-88`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | `TASK-819` / Task sửa defect sau QA retest vòng 4 (Bước 07) / Sprint 14 — `sprint_14_plugin_crm` |
| Severity / trạng thái | **Medium** / **In Progress — dispatched `sdlc-developer` 2026-12-23** |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` retest cùng `TR-S14-001` (1.5+) / independent reviewer xác nhận lại; PM verify |
| Ngày / input version | 2026-12-23 / `TR-S14-001` **1.4** (`CONDITIONAL`; `BUG-827`/`BUG-828`/`BUG-829` Verified; 0 Critical/High; OBS-01 Medium + OBS-02 Low); baseline `origin/develop` `a275a6cd` |
| depends_on / blocks | depends_on: `TASK-818` (PR #187), `TR-S14-001` 1.4; blocks: QA retest `TR-S14-001` 1.5 → independent reviewer xác nhận → PM Gate DoD/closure; parent [`FEAT-88`](./FEAT-88_crm_module_11_inprocess.md) |
| Write scope | `plugins/workflow/web/src/app/**`, `plugins/workflow/src/main/java/**` (chỉ read-only permission/contract nếu cần), `plugins/crm/src/main/java/.../bootstrap/CrmRolePermissionMatrix.java`/`CrmRolePermissionSeeder.java` nếu cần grant read-only, `src/frontend/shared/components/topbar/**`, `src/frontend/shared/components/mobile-nav-drawer/**`, i18n `src/frontend/web/public/i18n/{vi,en}.json`, `src/frontend/mobile/public/i18n/{vi,en}.json`, `plugins/crm/web/src/i18n/{vi,en}.json`; test liên quan; docs `BUG-830`, `BUG-831`, `TASK-819`; **không** sửa migration cũ/AGENTS/rules/`.spec.ts`/`TR-S14-001`/docs PM-QA/REV/READ; không commit/push; không reset/rebuild container/volume dùng chung |

## 1. Mục tiêu & phạm vi

Sửa observations QA retest vòng 4 trên `origin/develop` `a275a6cd`:
- **`BUG-830` / OBS-01 (Medium):** role holder `CFO`/`CRM_ADMIN` (chỉ `workflow:task:action`) mở `/apps/workflow` gây 6 HTTP 403 + 8 `console.error` + banner "Không tải được lượt chạy." do màn inbox gọi eager `GET /workflow/definitions`, `/workflow/instances`, `/form/forms`, `/iam/users`, `/iam/roles`, `/workflow/instances/{id}`. Yêu cầu: gate theo permission hoặc cấp read-only permission phù hợp (không cấp `workflow:definition:manage` cho role nghiệp vụ); role holder mở inbox thấy task + duyệt được với **0 `console.error`**, không banner lỗi, không 403; admin giữ đủ tab/flow/builder/runs/reports; i18n/Zero-Emoji/stable ID; test/build + browser QA retest desktop/mobile.
- **`BUG-831` / OBS-02 (Low):** TopBar badge role raw `CRM_ADMIN` không qua i18n; thêm nhãn i18n `vi/en` cho role code (tối thiểu các role hiện hành + fallback an toàn), 0 raw key TopBar desktop/mobile, không vỡ layout/overflow, stable ID, parity `vi/en` pass.
- Không sửa `BUG-815` (deferred), Low `IR-04`/`IR-05`/`IR-06`, scope mới ngoài 2 observation.

## 2. Kiểm chứng / đầu ra

- Build/test thật: `ng build workflow-plugin`, `ng build crm-plugin` (và web/mobile nếu sửa shared/i18n), `npm run i18n:check`, `npm run audit:shared-ids`, parity `vi/en`; backend tests nếu đổi permission/seeder trên PostgreSQL 16 + Redis 7 thật (DB/Redis riêng, không đụng DB QA/người khác), không H2/mock DB; ghi rõ lệnh + kết quả thật.
- Cập nhật `BUG-830`/`BUG-831` (`Fixed — chờ QA retest` + hàng fix/evidence), `TASK-819` §4/§4B/lịch sử; `git diff --check` sạch; `check-docs.mjs` 0 lỗi; không commit/push.
- Báo cáo: file sửa, phương án permission/UI, test đã chạy + kết quả, giới hạn/blocker, xác nhận trạng thái bug/task.

## 4. Lịch sử

| Phiên bản | Ngày | Owner | Nội dung | Trạng thái |
| :--- | :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-23 | `sdlc-pm` | Tạo task sau `TR-S14-001` 1.4 CONDITIONAL (OBS-01 Medium `BUG-830`, OBS-02 Low `BUG-831`); dispatch `sdlc-developer`; baseline `a275a6cd`; không commit/push | **In Progress — dispatched `sdlc-developer` 2026-12-23** |
