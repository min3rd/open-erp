# [TASK-685] Blocked — contract danh mục user IAM cho user-picker mở kỳ (ý 6)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-685 / Backend Core/IAM — **Blocked** |
| Severity / trạng thái | **Medium** / **Blocked (Medium) — rollover backlog** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | Architect phát hiện / Core + IAM owner |
| AC / dependency | `CONF-S13-002` 2.0 **AC-33(d)** · block phần user-picker của TASK-675 |
| Input / baseline | `inventory-list-screen.component.html:682-697` bắt dán UUID checker; plugin không có Core user-directory; rule 24 cấm REST liên plugin mang dữ liệu |

## 1. Blocker cụ thể
Không có `core_read.*` view hoặc gRPC IAM để liệt kê user có quyền mở kỳ, lọc tenant, audit, pageThrough. Không được gọi REST Core lấy danh sách user, không dán UUID tay làm giải pháp chính.

## 2. Đề xuất cho Core/IAM
(a) gRPC `iam_user_lookup_v1` có mTLS + tenant context; hoặc (b) DB-level read view `core_read.active_users_v` do Core sở hữu, lọc `session_user`, audit, pageThrough. Trả `user_id + display_name + role_code` để plugin lọc người đủ quyền và loại trừ maker (SoD).

## 3. Điều kiện Done
Có contract → mở TASK-675 phần user-picker, QA retest SoD trong TR 4.8. Trước đó giữ Blocked, báo PM/user.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Blocked (Medium) — rollover backlog. Rollover Sprint 13 review: owner Core/IAM cung cấp contract đọc danh mục user; đích backlog follow-up 6/backlog; workaround hiện tại theo DES P0: không nhập UUID, actor filter chỉ API (`TR 7.0/8.11` ghi rõ Not Run user-picker). Không phải lỗi committed AC.
