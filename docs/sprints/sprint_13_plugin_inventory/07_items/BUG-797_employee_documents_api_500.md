# [BUG-797] Employee: `GET /api/v1/employee/employees/{id}/documents` trả 500 `INTERNAL_SERVER_ERROR` khi mở drawer nhân viên (mọi tab)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-797 / Bug backend API 500 (employee documents) / Sprint 13 — follow-up 4 (2026-12-21) |
| Severity / trạng thái | **High** / **Verified — Done** (2026-12-21; QA retest 8.8 trên bundle follow-up 4C — xem §5; đã QA Verified) |
| Reporter / owner-agent | `sdlc-qa` (mở employee drawer/tabs theo D, HANDOFF-S13-FOLLOWUP4-QA 0.1); đề nghị `sdlc-developer` điều tra API documents |
| AC / flow / mức | 0 `console.error`/API 500 (DES-UI-S13-004 §6.4 "0 console.error"); drawer/tab Tài liệu nhân viên hoạt động · **High** (API 500 lặp lại mỗi lần mở drawer + mọi lần chuyển tab; danh sách tài liệu không tải được) |
| Cập nhật / input version | 2026-12-21 / [TR-S13-001 8.7 §26](../08_testing/01_TR-S13-001_inventory_acceptance.md) · baseline `bbd53771` + working tree follow-up 4 |
| depends_on / blocks / parent | phát hiện trong đợt follow-up 4 (Dev xác nhận baseline); parent: [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Hiện tượng

- Mở `/settings/apps/employee` → bấm nút sửa dòng nhân viên `employee-list-row-edit-526cec43-72a4-44f7-82bc-c5615080af19` → drawer "SỬA NHÂN VIÊN" mở; Network gọi `GET /api/v1/employee/employees/526cec43-72a4-44f7-82bc-c5615080af19/documents` → **HTTP 500** `{"success":false,"code":"INTERNAL_SERVER_ERROR","message":"An unexpected internal error occurred","params":{},"errors":[],"timestamp":"..."}`; `console.error` "Failed to load resource: 500" xuất hiện ở mọi tab Hồ sơ/Phân công/Hợp đồng/Tài liệu (drawer gọi documents khi mở).
- Gọi trực tiếp API bằng admin token cũng trả 500 (repro 100%, không phụ thuộc UI).
- Tab "Tài liệu" hiển thị "Chưa có tài liệu." trong khi request list lỗi 500 → không phân biệt được rỗng thật hay lỗi tải.

## 2. Kết quả mong đợi

- API trả 200 (danh sách tài liệu, rỗng nếu chưa có) hoặc lỗi nghiệp vụ 4xx có `code` chuẩn nếu thiếu quyền; không 500; drawer mở không phát sinh `console.error`; tab Tài liệu hiển thị đúng dữ liệu/empty state.

## 3. Bước tái hiện & evidence

1. Admin → `/settings/apps/employee` (1440×1000) → click `#employee-list-row-edit-526cec43-72a4-44f7-82bc-c5615080af19`.
2. Quan sát Network/Console: `GET /api/v1/employee/employees/526cec43-72a4-44f7-82bc-c5615080af19/documents` → 500; lặp lại khi chuyển 4 tab drawer (`employee-tabs-profile/assignments/contracts/documents`).
3. `curl`/fetch API với Bearer admin → 500 body như trên.
- Evidence: `08_testing/evidence/followup4-2026-12-21/data/api-defect-probes.json` (`employeeDocuments`), `data/d-extra.json` (4 tab rows `consoleErrors`/`badResponses`), `data/forms-d.json` (`employee-detail-drawer` 1440/390); ảnh `f03-forms-d/1440x1000/017-employee-detail-drawer.png`, `f03-forms-d/extra/1440x1000/employee-drawer-documents.png`.

## 4. Dev xử lý 4C (2026-12-21) — Fixed — chờ QA retest

- **Root cause:** `EmployeeDocumentEntity` thiếu mapping cột `created_at`, trong khi `EmployeeQueries` `DOCUMENT_LIST` dùng `ORDER BY e.createdAt DESC` và `DocumentResponse` map `created_at` → Hibernate JPQL property resolution lỗi → HTTP 500 `INTERNAL_SERVER_ERROR` mỗi lần mở drawer/chuyển tab (drawer gọi documents).
- **Sửa:** thêm `@Column(name = "created_at") public Instant createdAt` + mapping `from(row)`/`toRowMap()`/`ALLOWED_FIELDS` trong `plugins/employee/src/main/java/com/vn9melody/openerp/plugins/employee/entity/EmployeeDocumentEntity.java`. Cột `created_at` đã có trong migration `V12.3.0__employee_module_schema.sql` nên **không cần migration mới**.
- **Test:** tạo `src/backend/src/test/java/com/vn9melody/openerp/core/module/S13Followup4cIntegrationTest.java` (JUnit 5 + RestAssured trên PostgreSQL 16 + Redis thật): tạo nhân viên → `GET /documents` 200 rỗng → `POST` document → `GET /documents` 200 có `created_at`; **PASS** (2/2 test của class). `S2IamTestProfile` được nâng cấp nhỏ: đọc env `OPENERP_TEST_REDIS_HOSTS` nếu có (mặc định giữ nguyên URL test cũ), không chứa secret trong code.
- **Kiểm chứng thực tế:** API deployed `GET /api/v1/employee/employees/526cec43-72a4-44f7-82bc-c5615080af19/documents` → **200** `EMPLOYEE_DOCUMENT_LIST_SUCCESS`; UI shadow DOM drawer: 4 tab IDs `employee-drawer-tab-profile/assignments/contracts/documents`, tab Tài liệu hiển thị empty state "Chưa có tài liệu" đúng dữ liệu; 0 response 500; console chỉ còn 404 `/api/v1/employee/me` là lỗi baseline pre-existing đã ghi QA TR 8.7 matrix A (ngoài phạm vi BUG-797).

## 5. QA retest 8.8 (2026-12-21) — **Pass → Verified — Done**

- **Baseline:** branch `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3+4B+4C chưa commit (QA không sửa code/config/nginx/loader/DB; không commit/push); 4 container healthy; served `index.html` md5 `d901572470c90ed68f10cf0c4e6d9f5e`; token served == recompute 10 styles (mask trong evidence); 10/10 module `main.js` served==local; tenant `qa-s22-demo`; QA read-only 0 write. Chi tiết + ảnh: [TR-S13-001 8.8 §27](../08_testing/01_TR-S13-001_inventory_acceptance.md).
- **Đo thật (`docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/data/bugs-a.json` `api.employeeDocuments`, `employee`; ảnh `docs/sprints/sprint_13_plugin_inventory/08_testing/evidence/followup4d-2026-12-21/f06-bug-verify/1440x1000/797-800-employee-drawer-documents.png`, `390x844/797-employee-drawer-documents.png`):** `GET /api/v1/employee/employees/526cec43-72a4-44f7-82bc-c5615080af19/documents` = **200** `EMPLOYEE_DOCUMENT_LIST_SUCCESS` (`items=0`); drawer 4 tab 1440×1000 và 390×844: GET documents chỉ trả 200, **0 lỗi 500**; tab Tài liệu hiển thị empty state; `docResponses` không có 5xx; 0 console/page/bad trong luồng drawer (baseline 404 `/api/v1/employee/me` đã biết được lọc khỏi tracker như các kỳ trước).
- **Kết luận:** `BUG-797` **Pass → Verified — Done** (đóng); giữ lịch sử Reopened 8.7.
