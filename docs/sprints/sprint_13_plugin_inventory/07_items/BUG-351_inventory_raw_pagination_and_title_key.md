# [BUG-351] Raw i18n key `{count}`/`{total}` ở phân trang và `inventory.section.title` ở sidebar Core

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / sprint nguồn | BUG-351 / Sprint 13 (reopen 2026-12-15) / Sprint 13 (`feat/sprint-13-plugin-inventory`) |
| Severity / trạng thái | **High** (100% màn hình hiển thị raw placeholder/key; AC-19) / **Done — QA retest Pass tại TR-S13-001 3.1; PM đối soát 2026-12-16** |
| Reporter / owner-agent | `sdlc-pm` / `sdlc-developer` |
| AC / dependency | AC-19 (100% i18n), AC-18 (footer bảng) / BUG-348, DES-UI 0.2 |
| Môi trường | Runtime Web `:4200` → backend `:8088`, `openerp_lang=vi`, Desktop/Mobile |

## 1. Hiện tượng và bằng chứng

Ảnh/evidence v2.1 vẫn cho thấy:

1. **Footer bảng/phân trang:** hiển thị `"Tong {count} ban ghi"` và `"Trang 1 / {total}"`.
   - Nguyên nhân: `InventoryI18nService.t()` ưu tiên dictionary plugin cho mọi key, nên `COMMON_TOTAL_ITEMS`/`COMMON_PAGE_OF` của plugin (`{count}`/`{total}`) đè Core dictionary. `app-pagination` (`@shared`) truyền `{ total: totalItems() }` và `{ page, total_pages }`, nên `${count}`/`{total}` không được thay. `InventoryDataViewComponent` truyền `{ count: totalItems() }` nên footer riêng hiện `"Tong {count} ban ghi"` vì truyền ngược param.
2. **Core sidebar:** `nav#settings-layout-nav-2` hiển thị raw key `inventory.section.title`.
   - Nguyên nhân: `plugins/inventory/plugin.json` `ui_manifest.screens[].title_key = "inventory.section.title"`, nhưng Core dictionary `src/frontend/web/public/i18n/{vi,en}.json` không có key này. Các plugin khác dùng key dạng `PLUGIN_<NAME>_TITLE`/`<MODULE>_SECTION_TITLE` đã có trong Core dictionary (verify: catalog/employee/attendance/workflow/organization/office-webapp/document-template đều `true`; inventory `false`).

## 2. Expected / Actual

- **Expected:** Không còn raw key/placeholder ở bất kỳ vị trí nào (plugin hoặc Core shell): footer `Tổng: N bản ghi` / `Trang 1/1`; sidebar hiển thị `Quản lý kho` (hoặc nhãn tiếng Việt có dấu tương ứng).
- **Actual:** Footer hiển thị `{count}`/`{total}` thô; sidebar hiển thị `inventory.section.title`.

## 3. Phạm vi sửa (write scope)

- `plugins/inventory/web/src/i18n/{vi,en}.json` + `InventoryDataViewComponent`/`InventoryI18nService`: dùng đúng param `{total}`/`{total_pages}` như Core; hoặc bỏ override các key `COMMON_*` thuộc Core (khuyến nghị: chỉ giữ key plugin, để Core lo key chung; nếu giữ thì copy đúng giá trị/param Core).
- `plugins/inventory/plugin.json` + Core dictionaries `src/frontend/web/public/i18n/*.json` và `src/frontend/mobile/public/i18n/*.json` (nếu dùng key mới `PLUGIN_INVENTORY_TITLE`): thêm key đồng bộ đủ 13 locale để không phá parity script; cập nhật plugin web dictionary tương ứng.
- Rebuild bundle backend + web; QA xác nhận DOM không còn raw key.

## 4. Cách kiểm chứng / điều kiện Done

- DOM desktop + mobile: `RAW_KEY_COUNT=0` toàn document (kể cả sidebar Core) trong `#inventory-root` và ngoài; footer/pagination hiển thị đúng số liệu; screenshot chứng minh.
- QA retest Pass trong `TR-S13-001` canonical; PM đối soát gate 09.
