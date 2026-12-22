# [TASK-683] Blocked — contract gRPC/DB read-view cho UoM/category/partner (ý 6)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-683 / Backend liên plugin — **Blocked** |
| Severity / trạng thái | **Medium** / **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | PM / Core + catalog owner |
| AC / dependency | `CONF-S13-002` 2.0 AC-33 (phần ngoài master data plugin) |
| Input / baseline | `app-catalog-picker` gọi REST `/catalog/lookup` (`catalog-picker.component.ts:42-47`) — rule 24 cấm dùng nguyên dạng cho dữ liệu liên plugin |

## 1. Blocker cụ thể
Không có contract gRPC mTLS hoặc DB-level read view có tenant filter/audit/pageThrough cho UoM/category/partner. Không được tự kéo catalog bằng REST, không tự sinh UUID hay gõ tay.

## 2. Đề xuất cho Core/catalog owner
Cung cấp một trong: (a) `catalog_lookup_v1` gRPC có mTLS + tenant context từ JWT; hoặc (b) read view `api_catalog_*_v` do Core sở hữu, lọc `session_user`, audit, pageThrough. Khi có contract, mở lại item và giao Developer; trước đó giữ Blocked và báo PM/user.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). Blocker gRPC/DB read-view cũ không còn áp dụng sau Modular Monolith (`ADR-S22-001` 1.0): catalog là module in-process, inventory dùng `app-catalog-picker` + catalog API; QA follow-up 4/5 catalog-picker/catalog regression Pass (TR 8.9/8.11).
