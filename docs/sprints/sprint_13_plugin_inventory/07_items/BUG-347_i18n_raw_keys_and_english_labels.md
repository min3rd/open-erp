# [BUG-347] Raw i18n key `inventory.section.title` và nhãn tiếng Anh dù `openerp_lang=vi`

| Trường | Giá trị |
| :--- | :--- |
| ID / sprint / sprint nguồn | BUG-347 / Sprint 13 / Sprint 13 (`feat/sprint-13-plugin-inventory`) |
| Severity / trạng thái | **Medium** / **Done (phạm vi plugin)** — QA retest Pass tại `TR-S13-001` 2.1: 0 raw key trong `#inventory-root`; 1 raw key ở Core sidebar chuyển backlog C2 |
| Reporter / owner-agent | TR-S13-001 v2.0 finding M2 (§5, §8) / `sdlc-developer` — gói `D-13-DEV-M1M2` |
| AC / dependency | AC-19 (100% i18n `vi/en`) / TR-S13-001 v2.0, DES-UI §6, `plugins/catalog/web/**`, `src/frontend/shared/i18n/**` |
| Môi trường | Web `:4200`, backend Quarkus inprocess `:8088` QA DB `openerp_qa_s13`, Playwright Chromium Desktop + Mobile, `openerp_lang=vi`, Windows 10 |

## 1. Hiện tượng và bằng chứng (baseline QA v2.0)

`LANG stored=vi` nhưng full-body quét (`scripts/qa/inventory-touch-check.mjs`) thấy:

- `RAW_I18N_KEYS=["inventory.section.title"]`.
- `LABELS … INVENTORY MANAGEMENT=true | Warehouses=true | By SKU=true | Audit and lineage=true` (tiếng Anh), trong khi `Theo SKU=false`, `Lich su & truy vet=false`.

Bằng chứng: `08_testing/evidence/s13-touch-check.log` (E9), `08_testing/evidence/s13-i18n-verify.log` (E8). Dictionary parity lúc đó đã đúng 318/318 nhưng **không** chứng minh label rendered (TR §6).

## 2. Nguyên nhân (đã truy vết bằng probe runtime)

DOM probe (`.tmp/s13-i18n-dom-probe.mjs`) cho thấy:

- Raw key `inventory.section.title` nằm ở **Core shell** `nav#settings-layout-nav-2` → `app-section-nav` của `settings-layout.component.ts` (dùng `screen.title_key` từ manifest làm `labelKey`), **ngoài `#inventory-root`** → nằm ngoài write scope `plugins/inventory/web/**` / i18n plugin.
- Các nhãn tiếng Anh nằm **trong** `#inventory-root` (`nav#inventory-navbar`, `#inventory-stock-title`, `#inventory-stock-tab-by-sku`, `#inventory-stock-btn-audit`).

Net probe (`.tmp/s13-i18n-net-probe.mjs`) thấy request `GET /i18n/vi.json?_t=…` — tức `I18nService.t()` rơi vào nhánh `triggerStaleDictionaryRefresh` (BUG-182) vì gặp key uppercase bị thiếu. Key đó là **`COMMON_LANGUAGE_SHORT`**, do `app-language-switcher` của `@shared` render bên trong shell plugin nhưng **không có trong dictionary plugin**. Khi refresh, dictionary `vi` của plugin bị thay bằng dictionary host (`/i18n/vi.json`, 4857 key, **không có** key `inventory.*`); `t()` sau đó fallback sang dictionary `en` của plugin → toàn bộ nhãn inventory hiện tiếng Anh dù `lang=vi`.

## 3. Fix (write scope i18n của plugin)

- `web/src/i18n/vi.json`: thêm `COMMON_LANGUAGE_SHORT` = `Ngon ngu:`, `MENU_COLLAPSE` = `Thu gon menu`, `MENU_EXPAND` = `Mo rong menu` (đồng bộ 3 key uppercase thường dùng bởi `@shared` components; giữ quy ước transliteration ASCII đã có trong file, không emoji).
- `web/src/i18n/en.json`: thêm tương ứng `LANG:`, `Collapse menu`, `Expand menu`.
- Rebuild bundle: `npm run inventory:ui:build` (EXIT=0) → dictionary nhúng trong `main.js`.
- Hợp nhất UI + backend-only: `.tmp/s13-merge-i18n2.mjs` → `META-INF/resources/i18n/{vi,en}.json` **321/321 key** (320 UI + 1 `inventory.common.empty`), key sets identical. Không xoá key; contract test `i18nFilesHaveParityAndNoEmoji` chỉ yêu cầu parity + >=100 key.

Không đụng `plugin.json`, Core shell, shared component, TR/evidence hay script QA gốc.

**Ghi chú đồng thời (concurrency):** trong lúc gói này chạy, một writer khác đã sửa `web/src/plugin-main.ts` (18:50) và thêm `web/src/app/core/inventory-i18n.service.ts` (18:49) — lớp `InventoryI18nService extends I18nService` ưu tiên dictionary nhúng của plugin trước khi fallback. Developer gói này **không** tạo/sửa 2 file đó, không ghi đè; bản build cuối (18:52) bao gồm cả hai thay đổi. Cơ chế này cũng loại bỏ được stale-refresh, nên fix thêm key ở trên là defense-in-depth. PM cần đối chiếu ownership hai cách fix trước gate 09 để tránh nhân đôi công việc.

## 4. Kiểm chứng

| Lần / lệnh (2026-12-15) | Kết quả | Log |
| :--- | :--- | :--- |
| Baseline `scripts/qa/inventory-touch-check.mjs` | `RAW_I18N_KEYS=["inventory.section.title"]`, 4 nhãn Anh | evidence `s13-touch-check.log` |
| Sau rebuild, `scripts/qa/inventory-touch-check.mjs` (server-served) | RAW key vẫn `["inventory.section.title"]` (host); `INVENTORY MANAGEMENT=false`, `Warehouses=false`, `By SKU=false`, `Audit and lineage=false`; `Theo SKU=true`, `Lich su & truy vet=true` | `.tmp/s13-touch-fix.log` |
| `.tmp/s13-browser-check.mjs` desktop + mobile | `ROOT visible=true`, body text `QUAN LY KHO Danh muc kho Hang hoa luu kho Ton kho Phieu nhap kho …`, `OVERFLOW_PX=0`, `CONSOLE_ERRORS=0` | `.tmp/s13-browser-check-final.log`, ảnh `.tmp/s13-inventory-*.png` |
| `.tmp/s13-i18n-verify.mjs` | `RAW_KEY_COUNT=0` (trong `#inventory-root`), text tiếng Việt, 0 console.error | `.tmp/s13-i18n-verify-final.log` |
| Fresh bundle override (đối chiếu mã nguồn đã rebuild) | Cùng kết quả; `RAW_KEYS=["inventory.section.title"]` (host-only), `pluginUnder40=0` | `.tmp/s13-verify-fresh-assets.log` |
| `mvn -f plugins/pom.xml -pl inventory test -Dtest=InventoryContractTest` | **3 tests, 0 failures/errors, BUILD SUCCESS** | `.tmp/s13-touch-fix-contract-test.log` |
| Parity i18n `vi/en` | 321/321, key sets identical | `.tmp/s13-touch-i18n-merge2.log` |

## 5. Residual / cần PM quyết

- Raw key `inventory.section.title` **vẫn còn 1** ở Core settings sidebar (`settings-layout.component.ts` dùng `screen.title_key` từ `plugin.json`; dictionary Core `src/frontend/web/public/i18n/{vi,en}.json` không có key này). Muốn hết raw key toàn body cần PM giao owner Core shell (thêm key vào dictionary Core **hoặc** đổi `title_key` trong manifest) — **ngoài write scope gói này**, không tự sửa.
- QA script v2.0 kiểm chuỗi `"Quản lý kho"` (có dấu) trong khi dictionary `vi` của plugin dùng transliteration ASCII `"Quan ly kho"`/uppercase `QUAN LY KHO` từ trước gói này; mục tiêu "không còn nhãn tiếng Anh" đã đạt, nhưng QA nên đối chiếu lại expectation này khi retest.
- Không tự đánh QA Pass/Done; chờ QA cập nhật TR-S13-001 (một TR canonical, tăng version).
