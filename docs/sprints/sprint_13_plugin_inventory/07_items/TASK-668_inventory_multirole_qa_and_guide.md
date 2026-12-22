# [TASK-668] Hướng dẫn và QA phải thể hiện nhiều vai nghiệp vụ thật (không chỉ TENANT_ADMIN)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-668 / Sprint 13 — scope delta 2026-12-16 |
| Severity / trạng thái | **Medium** / **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | Yêu cầu trực tiếp người dùng 2026-12-16 / `sdlc-qa` + `sdlc-pm` |
| AC / dependency | `CONF-S13-002` **AC-25** · `DES-UI-S13-001` 0.6 ma trận vai · block TASK-670 |
| Input / baseline | Core IAM/RBAC permissions trong source; user fixture trong `openerp_qa_s13`; TR-S13-001 4.4 (mọi ảnh dùng một user `qa-s13-inventory@example.com`) |

## 1. Vấn đề
Người dùng: "chỉ có 1 role admin à, hướng dẫn phải làm ở nhiều vai khác nhau chứ". TR 4.4 chụp mọi luồng bằng `qa-s13-inventory@example.com` (TENANT_ADMIN); guide v1.0 không ghi "vai người thực hiện".

## 2. Kỳ vọng
Ma trận bốn vai có bằng chứng thật trên app: Quản trị kho (tạo master data/khóa kỳ), Thủ kho (nhập/xuất/chuyển), Checker (duyệt kiểm kê/mở kỳ — SoD, khác người tạo), Kế toán (xem báo cáo/cột giá vốn nếu có `INVENTORY_VIEW_COST`). Guide có cột "vai người thực hiện" cho mỗi luồng; TEMPLATE.md có yêu cầu multi-role.

## 3. Ràng buộc
- Chỉ dùng permission/role có sẵn trong Core IAM/RBAC; kiểm tra tên cụ thể trong code trước khi ghi. Nếu user/role fixture chưa có, tạo **qua script seed có tài liệu** trong `scripts/qa/` (chỉ bảng fixture user/credentials/user_tenants/user_roles, không bảng nghiệp vụ), ghi rõ lệnh chạy và log.
- Không sửa DB production, không giả quyền trong screenshot, không tự ký approval.

## 4. Điều kiện Done
- Ma trận vai đối soát source + fixture; TR bản mới có ít nhất ảnh luồng do Checker và do Thủ kho thực hiện (role hiển thị trên topbar); guide v1.1 + TEMPLATE cập nhật; 0 item High mở.

## 5. Kết quả kiểm chứng QA (2026-12-16, TR-S13-001 4.5)

- **Đã chạy thật:** `node scripts/qa/inventory-scope-delta-api.mjs` (log `.tmp/s13-scope-delta-api.log`, kết quả `.tmp/s13-scope-delta-api-results.json`): 18 Pass / 0 Fail / 3 Blocked.
- **Permission có thật:** `plugin.json` khai báo 16 key `inventory:*`; DB `permissions` (`domain='inventory'`) có đúng 16 key, bao gồm `inventory:voucher:manage/post/approve`, `inventory:stocktake:manage`, `inventory:cost:view`, `inventory:period:manage`, `inventory:audit:read`. Không bịa key.
- **User fixture thật trong `openerp_qa_s13`:** `qa-s13-inventory@example.com` = `Tenant Administrator`, `qa-s13-checker@example.com` = `Tenant Administrator` (fixture clone, KHÔNG phải vai Checker nghiệp vụ). Ảnh QA vẫn hiện `TENANT_ADMIN` trên topbar; QA không gán nhãn vai khác cho ảnh này.
- **Seed fixture có tài liệu (chỉ 4 bảng user, không bảng nghiệp vụ):** script `scripts/qa/inventory-scope-delta-api.mjs` (đoạn `ac25.seed.fixture`) tạo `qa-s13-staff@example.com`, role `Staff` hệ thống; lệnh SQL được ghi nguyên văn trong `.tmp/s13-scope-delta-api.log`. Login thật 200, JWT có 0 permission `inventory:*`, gọi `GET /receipts` trả **403** — chứng minh chặn quyền là hành vi backend thật, không phải nhãn UI.
- **Blocked (không fake):** `roles` trong `openerp_qa_s13` — `General Manager=0`, `Staff=0`, `Viewer=0`, chỉ `Tenant Administrator=16` và `Tenant Owner=16` permission inventory. Không có role nghiệp vụ Thủ kho/Checker/Kế toán để chụp luồng tương ứng. Tạo role/role_permission nằm ngoài write scope seed được phép (chỉ `users/user_credentials/user_tenants/user_roles`), nên QA **không** tự cấp quyền và **không** dùng token `TENANT_ADMIN` đóng vai nghiệp vụ.
- **Owner để mở khóa:** Core/IAM (tạo role nghiệp vụ + map permission) do PM quyết; sau khi seed role thật QA chạy lại flow Thủ kho/Checker trong cùng TR 4.x.
- **Kết luận (4.5, lịch sử):** Partial/Blocked — **không Done**. SoD (maker≠checker) vẫn có bằng chứng backend test + TR 4.4 FL-06/FL-07, nhưng "Checker là vai nghiệp vụ" chưa kiểm chứng được.

## 6. Kết quả kiểm chứng QA bổ sung (2026-12-16, TR-S13-001 4.6 — mở khóa AC-25)

**Cơ chế dùng đúng tài liệu (không SQL vào bảng IAM, không grant wildcard, không JWT giả, không sửa Core):**
- Script: `scripts/qa/inventory-iam-roles-seed.mjs`; lệnh `node scripts/qa/inventory-iam-roles-seed.mjs`; log `.tmp/s13-iam-roles-seed.log`, kết quả `.tmp/s13-iam-roles-results.json` (**49 Pass / 0 Fail / 0 Blocked**). Chỉ dùng REST IAM `POST /roles`, `PUT /roles/{id}/permissions`, `POST /roles/{id}/users`, `GET /roles/{id}/permissions|users` + pattern fixture user TR §3 (clone `password_hash`, insert **duy nhất** `users`/`user_credentials`/`user_tenants` tenant QA, gán role qua API — **không** insert `user_roles` bằng SQL).

**Ba role tenant-scoped thật (least-privilege, permission IDs lấy từ `GET /api/v1/iam/permissions`):**

| Role (mã / id) | User QA / id | Permission `inventory:*` được cấp | Bị chặn |
| :--- | :--- | :--- | :--- |
| `INV_WAREHOUSE_STAFF` / `ebd17582-9b91-4802-92f8-ad180cc2a4e3` | `qa-s13-warehouse@example.com` / `b1a7c002-0000-4000-8000-000000000001` | warehouse:read, sku:read, stock:read, stock:write, voucher:read, voucher:manage, voucher:post, stocktake:manage, reservation:manage (9) | voucher:approve, period:manage |
| `INV_CHECKER` / `19d6c190-48b8-42fe-b6f5-f0b89816d6fc` | `qa-s13-checker-role@example.com` / `b1a7c002-0000-4000-8000-000000000002` | voucher:read, voucher:approve, stocktake:manage, period:manage, audit:read, stock:read (6) | voucher:manage (SoD) |
| `INV_ACCOUNTANT` / `5a9c11a0-8eb5-4e30-9e6d-d3f03e496120` | `qa-s13-accountant@example.com` / `b1a7c002-0000-4000-8000-000000000003` | stock:read, voucher:read, cost:view, audit:read, period:manage (5) | voucher:manage |

**JWT decode thật (không lưu token vào docs):** mỗi user login 200, payload `permissions` đúng tập cấp — STAFF 9, CHECKER 6, ACCOUNTANT 5 inventory code, `extra=none`, `missing=none`, **0 permission `core:*`** (không cần bổ sung core để login/UI). `role` claim = `MEMBER` (từ `user_tenants`), RBAC role hiển thị đúng `INV_*` trên topbar.

**Hành vi API thật theo role:** Thủ kho `POST /receipts` 201, `POST approve` 403, `GET period-locks` 403; Checker `POST /receipts` 403 (`IAM_PERMISSION_DENIED_FUNCTIONAL`), approve stocktake do admin tạo 200, unlock kỳ maker=admin/checker_user_id=accountant (3 bên khác nhau) 200; Kế toán `POST /receipts` 403, `/stock-balances` có `unit_cost`/`stock_value`, Thủ kho không có. Topbar các ảnh full-flow v2 hiện đúng email + RBAC role.

**Kết luận:** **Done (có evidence thật)**. Role/user thật, permission khớp JWT, 403/200 đúng SoD, ảnh Dual-Mode gắn đúng vai trong `TR-S13-001` 4.6 §11. Không đụng production/DB khác; reviewer độc lập/khách hàng vẫn Pending (QA không tự ký).

## 7. Bổ sung permission delta 4.7 (PM decision 2 — warehouse context cho AC-24)

Lý do: AC-24 cần catalog kho để render `code - name`; trước đó `INV_CHECKER`/`INV_ACCOUNTANT` gọi `GET /warehouses` → 403 (console.error thật). Cấp **duy nhất** `inventory:warehouse:read` qua `PUT /api/v1/iam/roles/{id}/permissions` với full `permissionIds` list (script `scripts/qa/inventory-iam-roles-seed.mjs` cập nhật, chạy `S13_RUN_TAG=s13-tr47` → `.tmp/s13-tr47-iam-seed-run.log`, `.tmp/s13-tr47-results.json`, **49 Pass/0 Fail**). Không `core:*`, không wildcard, không tạo permission mới, không SQL grant. Before/after + JWT decode: `.tmp/s13-tr47-permissions-{before,after}.json`; đối chiếu trong `TR-S13-001` 4.7 §11.9.2.

| Role (id) | Trước | Sau | Delta | JWT sau |
| :--- | :--- | :--- | :--- | :--- |
| `INV_WAREHOUSE_STAFF` (`ebd17582-9b91-4802-92f8-ad180cc2a4e3`) | 9 (đã có `warehouse:read`) | 9 | không đổi | 9 `inventory:*`, 0 `core:*` |
| `INV_CHECKER` (`19d6c190-48b8-42fe-b6f5-f0b89816d6fc`) | 6 | 7 | `+inventory:warehouse:read` | 7, `extra=none`, `missing=none`, 0 `core:*` |
| `INV_ACCOUNTANT` (`5a9c11a0-8eb5-4e30-9e6d-d3f03e496120`) | 5 | 6 | `+inventory:warehouse:read` | 6, `extra=none`, `missing=none`, 0 `core:*` |

`role` claim vẫn `MEMBER`, topbar hiện đúng `INV_*`. SoD sau grant: Checker `POST /receipts` **403**, Thủ kho `POST approve`/`GET period-locks` **403**, Checker approve stocktake 200, Checker unlock kỳ 200; re-run full flow FL-06 (Checker) + FL-03 (Thủ kho) 6/6 + 6/6 Pass, `chromeHttpLogs=0` (hết 403). Trạng thái item giữ **Done**; bản 4.7 chỉ bổ sung evidence, không mở lại scope.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). QA `TR-S13-001` 4.6/§11 + 5.x ghi `TASK-668` Done có evidence (4 vai thật); sau đó Rework 4 xác nhận lại 4 vai V1–V4 thật tại `TR-S13-001` 7.0 và follow-up 5 tại 8.11. File từng ghi Blocked — đã đối soát theo nguồn TR.
