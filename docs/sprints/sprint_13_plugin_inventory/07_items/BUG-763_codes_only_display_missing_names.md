# [BUG-763] (Mục 7) Nhiều dữ liệu chỉ hiển thị mã, thiếu tên/mô tả

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-763 / Bug hiển thị (trong scope đã duyệt) / Sprint 13 — đợt bổ sung 2026-12-19 |
| Severity / trạng thái | **High** / **Verified — Done** — QA `TR-S13-001` 8.0/8.1 `R5-F08` 16/16 Pass + backend DTO enrichment (PM gate `REV-S13-006` Owner-directed) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-qa` |
| Cập nhật / input version | 2026-12-19 / [READ-S13-001](../00_READING_GUIDE.md) 2.6 §11 · [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) · [HANDOFF-S13-REWORK5](./00_HANDOFF-S13-REWORK5.md) 0.1 · baseline `486e18f5` |
| depends_on / blocks / parent | `TASK-773`/`TASK-774` / `TASK-779`/`TASK-780`, `TASK-781` / `FEAT-86` |

## 1. Mô tả (nguyên văn người dùng)

> “Nhiều dữ liệu chỉ hiển thị mỗi mã, người dùng có hiểu được không”

Hiện trạng cần BA/Architect rà toàn bộ các cột/ô hiển thị `warehouse_code`, `sku_code`, `zone/rack/bin code`, `product/name`, mã phiếu, người dùng... trong danh sách, drawer, picker, báo cáo, audit; bổ sung tên/mô tả đi kèm qua lookup/DTO enrichment có sẵn hoặc additive (không chỉ mã). Giữ 100% i18n, không hiển thị UUID thô; không phá contract cũ; ưu tiên dữ liệu đã có trong DTO hoặc join an toàn theo `tenant_id`/RLS.

## 2. Kiểm chứng

Theo `DES-UI/API-S13-003/004`; QA kiểm các màn chính (kho, SKU, vị trí, nhập/xuất/chuyển/kiểm kê, tồn/thẻ kho/báo cáo, drawer chi tiết, picker) xác nhận cột/ô hiển thị có tên/mô tả bên cạnh mã, vẫn gọn trong density 12px và không overflow mobile; xác nhận trong `TASK-781`.


## PM closure — 2026-12-19

- QA `TR-S13-001` 8.0/8.1 `R5-F08` 16/16 Pass + backend DTO enrichment. PM gate `REV-S13-006` 1.0 PASS phạm vi Rework 5 (Owner-directed; khách hàng/reviewer Pending); không commit/push.
