# [BUG-369] Select FEFO/FIFO dùng label thô và chiến lược pick không đồng bộ URL

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | BUG-369 / Sprint 13 — rework 2 (2026-12-16) |
| Severity / trạng thái | **Medium** / **Verified — Done (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | `sdlc-pm` / `sdlc-developer` |
| AC / dependency | AC-17, AC-19 / `DES-UI-S13-001` bản mới · `DES-API` không đổi |
| Input | `plugins/inventory/web/src/app/screens/inventory-list-screen.component.ts:195-199` (`label: 'FEFO'/'FIFO'`), `:589-595` (`changeStrategy` chỉ `signal.set()`); `src/frontend/shared/components/sharp-select/sharp-select.component.html:29` ưu tiên `label` khi thiếu `labelKey`; `:168` fallback ID `unknown-<index>`; chuẩn `.agents/rules/ui_ux_standards.md:28-38,54-59,112-128` |

## 1. Yêu cầu sửa

- Option chiến lược dùng `labelKey` i18n (`inventory.enum.strategy.FEFO`/`FIFO`, vi/en có dấu/đúng ngôn ngữ), không dùng `label` ASCII thô; enum Java/TS đồng bộ.
- `strategy` đưa vào query param, load từ URL và giữ qua F5/Back/Forward (Route-Driven State); không thuần `signal()` cục bộ.
- Row/cell fallback ID: thay `unknown-<index>` bằng khóa nghiệp vụ ổn định hoặc bỏ row nếu không có khóa; không vi phạm Stable Element ID.

## 2. Điều kiện Done

- QA kiểm select hiển thị tiếng Việt có dấu/không raw enum; đổi strategy → URL đổi → F5/Back/Forward giữ; ID không trùng/không dạng index; ghi vào `TR-S13-001` bản mới.

## 4. Triển khai Developer (2026-12-16)

- Trạng thái: **In Review** — đã sửa code/build, chờ QA; KHÔNG tự đánh Pass/Done.
- Baseline: HEAD `f5bbe582` + working tree rework 2 (chưa commit). Input: `DES-UI-S13-001` 0.5, `.tmp/s13-ui-diagnosis-metrics.json`.
- File đã sửa: `inventory.enum.ts` thêm `PickingStrategy`; `inventory-list-screen.component.ts` dùng `labelKey` + `pickingStrategy` là `computed` đọc/ghi query param `?strategy=`; 4 file dictionary thêm 2 key; `inventory-data-view.component.ts` bỏ fallback ID theo index, row không có khóa thì không render.
- Kiểm chứng đã chạy: `npm run inventory:ui:build` EXIT 0 (log `.tmp/s13-rework2-build.log`); static self-check 0 native control / 0 inline template / 0 `fetch(` / 0 emoji / 0 `unknown-` / 0 raw FEFO-FIFO label (log `.tmp/s13-rework2-static-check.log`).
- Chưa chạy: QA Dual-Mode browser, sticky đo thật, ảnh nghiệm thu — thuộc `TASK-665` / `sdlc-qa`.
- Ghi chú: DES-API giữ 0.4; `pickingSuggestions(id, strategy)` đã nhận strategy qua query param hiện hữu. AC-17 workflow callback vẫn backlog.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Verified — Done (historical). `REV-S13-004` 1.0 PASS phạm vi P0 ghi `BUG-365..376`/`REFACTOR-13` Verified/Done; `TR-S13-001` 4.4 Pass 198/198; UI sau đó được tái chuẩn hóa bởi Rework 4/5.
