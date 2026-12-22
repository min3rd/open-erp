# [TASK-686] UI-manifest backend: forward children/icon cho submenu inventory (AC-31)

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint | TASK-686 / Sprint 13 — backend contract (ý 3) |
| Severity / trạng thái | **High** / **Done — Verified (historical)** — PM reconciliation 2026-12-22 (xem ghi chú cuối file) |
| Reporter / owner-agent | `sdlc-developer` (dev work order 1) / `sdlc-developer` (backend) |
| AC / dependency | `CONF-S13-002` 2.0 **AC-31** · `DES-UI-S13-001` 0.7 §15.3 · `TASK-672`/`TASK-673` (front-end đã xong) |
| Input / baseline | HEAD `453e9017` + working tree; `PluginResponses.UiScreen`, `PluginUiManifestService` (backend Java); `GET /api/v1/plugins/ui-manifest` hiện trả 2 screen inventory, thiếu `children`/`icon`; `plugin.json` đã có `children[]` 10 màn + `itemId` |

## 1. Vấn đề
Front-end Core đã đọc children nhưng API không trả field → self-check `0/10` menu item; submenu chưa hoạt động dù manifest plugin đã khai báo đúng.

## 2. Kỳ vọng
`UiScreen` DTO mở rộng **additive** `children`/`icon`/`itemId` (typed record, ResponseKey, không Map), mapper đọc từ manifest plugin, giữ nguyên 4 response template/ID cũ và plugin khác không hồi quy; tenant/permission từ JWT; test RestAssured trên PG/Redis thật. Không REST liên plugin, không DDL runtime.

## 3. Điều kiện Done
`GET /api/v1/plugins/ui-manifest` trả 10 children inventory có `itemId`/`icon`/`labelKey`/`permission`; QA assert 10 `#inventory-menu-<screenKey>` trong TR 4.8.

## PM reconciliation 2026-12-22 — Sprint 13 closure readiness

- **Trạng thái hiện hành:** Done — Verified (historical). Phạm vi thay thế bởi Module Registry: endpoint `/api/v1/plugins/ui-manifest` đã bỏ theo `ADR-S22-001` 1.0; `/api/v1/modules/ui-manifest` (`ModuleUiManifestDto`) trả `screens`; QA follow-up 4/5 kiểm module UI/nav Pass (TR 8.9/8.11).
