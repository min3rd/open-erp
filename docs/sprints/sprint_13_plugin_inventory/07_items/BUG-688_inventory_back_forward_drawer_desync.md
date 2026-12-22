# [BUG-688] Back/Forward: URL bỏ drawer nhưng drawer vẫn mở (route-state desync)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-688 / Sprint 13 — phát hiện khi self-check AC-32 (ý 4) |
| Severity / trạng thái | **Medium** / **Verified — Done (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | `sdlc-developer` / `sdlc-developer` |
| AC / dependency | `CONF-S13-001` **AC-19** (route-driven state) · `DES-UI-S13-001` 0.7 §15.4 · block QA TR 4.8 assertion đầy đủ |
| Input / baseline | `.tmp/s13-dev-ac29-31-32-selfcheck.mjs` (reproduce trên bundle cũ): sau nút Back URL mất `drawer=` nhưng panel vẫn mở; luồng host Core ↔ web component/plugin list-screen |

## 1. Vấn đề
Route-driven state không đồng bộ hai chiều chiều ngược: Back/Forward thay đổi query param nhưng component không đóng/mở drawer theo param mới. Ảnh hưởng cả luồng chi tiết (AC-19), không chỉ action row.

## 2. Kỳ vọng
Sau Back: bỏ `drawer=&id=` thì drawer đóng; Forward: khôi phục param thì drawer mở đúng bản ghi; F5 giữ nguyên. Áp dụng cho drawer chi tiết và stepper, không dùng Modal, giữ mọi ID.

## 3. Điều kiện Done
QA chạy chuỗi navigate→Back→Forward→F5 trong TR 4.8 cả 2 mode; 0 console.error, URL và DOM khớp; item này không tự đóng khi chưa có evidence.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Verified — Done (historical). QA `TR-S13-001` 7.0 AC-17 Pass có bước kiểm plugin-owned drawer F5/Back/Forward (`BUG-688 plugin check`, Pass); follow-up 4/5 tiếp tục regression drawer/URL Pass (TR 8.9/8.11).
