# [TASK-675] Thay free-text bằng picker cho warehouse/SKU/user mở kỳ + danh mục lý do

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-675 / Sprint 13 — scope 2026-12-16 (ý 6) |
| Severity / trạng thái | **Medium** / **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | Yêu cầu trực tiếp người dùng 2026-12-16 / `sdlc-developer` |
| AC / dependency | `CONF-S13-002` 2.0 **AC-33** · `DES-UI-S13-001` 0.7 · block TASK-679; **UoM/category/partner → TASK-683 (Blocked)**; **user-picker mở kỳ → TASK-685 (Blocked)** |
| Input / baseline | `inventory-screen-configs.ts:193,229,306,333,371` (filter `warehouse_id`/`sku_id` text); `inventory-list-screen.component.html:615-621` + `.ts:925-941` (sinh UUID ngẫu nhiên client — phải bỏ); `html:682-697`, `vi.json:332-333` (dán UUID checker + gõ lý do) |

## 1. Vấn đề
Form/filter bắt gõ mã tự do, có chỗ tự sinh UUID ngẫu nhiên trên client, unlock kỳ bắt dán UUID người duyệt và gõ lý do.

## 2. Kỳ vọng
- Picker kho/SKU plugin-owned (đã nghiêm thu AC-28), tìm theo mã/tên, hiển thị mã+tên+ĐVT/trạng thái, không nhập mã lạ.
- Unlock kỳ: user-picker lọc role có quyền và **loại trừ maker** (SoD), không dán UUID; lý do chọn từ danh mục có option "Khác" (khi "Khác" mới cho nhập có giới hạn/kiểm chứng).
- Không tạo UUID random ở client; mọi khóa nghiệp vụ lấy từ repository/API; 0 REST liên plugin; `app-catalog-picker` (`catalog-picker.component.ts:42-47`) không dùng nguyên dạng.

## 3. Điều kiện Done
QA retest picker + SoD trong TR 4.8; static check 0 random UUID/REST/SQL string; i18n parity; mobile hitbox >=40px.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). Đã đối soát 2026-12-22: Rework 4/5 triển khai picker kho/SKU/lô/bin (`inventory-*-picker`, `app-catalog-picker`), lý do/ghi chú đúng i18n; QA `TR-S13-001` 7.0/8.9/8.11 kiểm picker/form Pass.
