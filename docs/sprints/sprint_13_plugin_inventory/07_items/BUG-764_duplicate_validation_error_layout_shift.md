# [BUG-764] (Mục 8) Lỗi validation hiển thị trùng (inline + form/label) làm xô lệch form

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-764 / Bug form/validation shared (trong scope đã duyệt) / Sprint 13 — đợt bổ sung 2026-12-19 |
| Severity / trạng thái | **High** / **Verified — Done** — QA `TR-S13-001` 8.0/8.1 `R5-F09` 7/7 Pass (slot 18px, không xô lệch, 1 nơi) (PM gate `REV-S13-006` Owner-directed) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.6 §11 · [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) · [HANDOFF-S13-REWORK5](./00_HANDOFF-S13-REWORK5.md) 0.1 · baseline `486e18f5` |
| depends_on / blocks / parent | `TASK-773`/`TASK-774` / `TASK-780`, `TASK-781` / `FEAT-86` |

## 1. Mô tả (nguyên văn người dùng)

> “Hiển thị lỗi trung nhau vừa thông báo inline vừa ở label form. Hiển thị ở form thì làm xô lệch cả form”

Hiện trạng đã đọc sơ bộ: `app-sharp-input` (`src/frontend/shared/components/sharp-input/sharp-input.component.html`) có input `error` render `<p>` dưới field; inventory forms vừa dùng `[error]` (một số drawer confirm) vừa dùng `app-inventory-field-error` (54 chỗ) và có nơi trùng ID/message (ví dụ `inventory-sku-drawer.component.html` lặp `inventory-sku-drawer-input-name-error` ở 2 vị trí, `base_uom` lặp 2 error component); lỗi xuất hiện ở cả field inline và khu vực form/confirm làm nhảy/chô lệch bố cục. Cần BA/Architect chốt chuẩn hiển thị lỗi **một nơi cố định** (dưới field hoặc tooltip/aria, reserve chiều cao không shift layout) trên shared + inventory + các form liên quan; không phá a11y (`role=alert`, error id stable, focus lỗi đầu tiên).

## 2. Kiểm chứng

Theo `DES-UI-S13-003`; QA kiểm các form (tạo/sửa kho, SKU, kỳ, phiếu, kiểm kê, đăng nhập/tenant nếu trong shared): mỗi lỗi chỉ hiển thị 1 nơi, không trùng, không xô lệch layout (đo vị trí field/panel trước-sau khi submit rỗng), focus chuyển tới field lỗi đầu, desktop + mobile 390×844, 0 raw key. Xác nhận trong `TASK-781`.


## PM closure — 2026-12-19

- QA `TR-S13-001` 8.0/8.1 `R5-F09` 7/7 Pass (slot 18px, không xô lệch, 1 nơi). PM gate `REV-S13-006` 1.0 PASS phạm vi Rework 5 (Owner-directed; khách hàng/reviewer Pending); không commit/push.
