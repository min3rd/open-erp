# [BUG-770] Wizard lưới khu/kệ/ô lưu khu mới thành công nhưng URL/lưới quay về khu cũ, không chọn khu vừa tạo

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-770 / Bug UI/state (plugin inventory — location grid wizard) / Sprint 13 — Rework 5 (2026-12-19) |
| Severity / trạng thái | **Medium** / **Verified — Done** — `sdlc-qa` retest FIX1 2026-12-19 ([TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md), evidence `08_testing/evidence/rework5-fix1-2026-12-19/`): đạt toàn bộ tiêu chí retest; QA xác nhận Pass, không sửa code (nguồn: QA phát hiện Rework 5; `sdlc-developer` sửa FIX1) |
| Reporter / owner-agent | `sdlc-qa` (TR-S13-001 8.0 §18, flow `R5-F04`) / đề xuất `sdlc-developer` (`inventory-location-grid.component.ts` effect chọn zone theo `zones()` + `onWizardSaved` trong `inventory-location-grid-wizard.component.ts`/grid) |
| AC / flow / mức | AC-S13-005-04(b) · flow `R5-F04` (s14) · **Medium** |
| Cập nhật / input version | 2026-12-19 / TR-S13-001 **8.0** §18 · TP-S13-001 5.0 · evidence `rework5-2026-12-19/` · [HANDOFF-S13-REWORK5-QA](./00_HANDOFF-S13-REWORK5-QA.md) 0.1 · [HANDOFF-S13-REWORK5-FIX1](./00_HANDOFF-S13-REWORK5-FIX1.md) Gói A · QA retest FIX1 TR-S13-001 **8.1 §19** (2026-12-19, evidence `rework5-fix1-2026-12-19/`) |
| Input / baseline | Branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 chưa commit; `openerp-web` :8080 (inventory md5 `a12284b5039699c5fe4dea0bd17ecb3f`); `openerp-backend` :8088; tenant `qa-s22-demo`; kho test `QA5-GRID-780132` (`4ef33425-d3ef-4675-866b-338f96690f24`). · **Retest baseline FIX1:** `openerp-web` md5 inventory `95abe96f2afa64f2764146e454d55c7a`, `openerp-backend` FIX1 healthy Flyway `V12.13.0`, 4 container healthy, tenant QA `qa-s22-demo`. |
| depends / blocks / parent | blocks: AC-S13-005-04(b) · parent: [TASK-781](./TASK-781_qa_tr_canonical_rework5.md), [TASK-778](./TASK-778_inventory_location_grid_config.md), [FEAT-86](./FEAT-86_inventory_feedback_2026_12_19_rework5.md) |

## 1. Vấn đề

Sau khi wizard tạo mới khu/kệ/ô trả thành công (POST bulk locations) và đóng wizard, lưới phải chuyển sang khu vừa tạo (URL `?view=grid&zone=<newZoneId>`), hiển thị đúng kệ × ô và giữ qua F5/Back/Forward (AC-S13-005-04(b)). Thực tế dữ liệu đã tạo đúng nhưng URL/lưới quay lại khu cũ; người dùng phải tự chọn lại khu trong bộ lọc zone mới thấy lưới mới.

## 2. Kỳ vọng (Expected)

- Sau khi lưu wizard khu mới: POST bulk locations 201; wizard đóng; URL đổi sang `zone=<newZoneId>`; lưới hiển thị đúng zone mới (3 racks × 2 bins/rack = 6 ô) với mã/trạng thái mặc định; F5 giữ zone mới.
- Không tạo dở dang/trùng; không mất lựa chọn zone cũ khi người dùng chủ động đổi.

## 3. Thực tế (Actual)

`R5-F04` s14 desktop (kho `QA5-GRID-780132`): wizard tạo khu mới `QA5-WZ-13007` / `Khu QA5 Wizard 13007`:
- `bulkReq=/api/v1/inventory/warehouses/4ef33425-d3ef-4675-866b-338f96690f24/locations/bulk`; `bodyZone={"code":"QA5-WZ-13007","name":"Khu QA5 Wizard 13007","sort_order":0}`; `racks=3; bins=6; idem=true; wizardGone=true` (khu/kệ/ô được tạo thành công trong DB).
- Tuy nhiên URL/lưới không ở zone mới; URL/lưới rơi về khu cũ (quan sát `zone=4f18bbfc-e73c-4368-bd08-eee6fe77fdce`/khu cũ với các ô cũ). Chọn thủ công khu mới trong bộ lọc zone thì lưới hiển thị đủ 6 ô mới (`12b-grid-new-zone-selected-from-filter.png`), sau F5 giữ đúng.
- Nguyên nhân nghi vấn (đọc mã): `onWizardSaved` set zone mới vào query, nhưng effect/constructor của `inventory-location-grid` thấy danh sách `zones()` chưa chứa zone mới (chưa refetch xong) nên reset về zone fallback/first.

## 4. Bước tái hiện

1. Đăng nhập user có `warehouse:manage`, mở tab Vị trí của kho `QA5-GRID-780132`: `/settings/apps/inventory/warehouses?drawer=warehouse&id=4ef33425-d3ef-4675-866b-338f96690f24&tab=locations&view=grid&zone=bc559ce2-3d83-4be5-8d89-d8cf7e5e3260`.
2. Bấm mở wizard tạo khu/kệ/ô, nhập khu mới (ví dụ mã `QA5-WZ-<stamp>`, 1 khu × 3 kệ × 2 ô/kệ), xem trước hợp lệ → Lưu.
3. Quan sát network POST bulk 201 và wizard đóng.
4. Kiểm URL `zone=` và các ô lưới hiển thị → là khu cũ, không phải khu vừa tạo.
5. Mở bộ lọc zone chọn khu mới → lưới hiển thị 6 ô mới.

## 5. Bằng chứng (evidence)

- `08_testing/evidence/rework5-2026-12-19/qa-rework5-results.json` — `R5-F04` s14 (`bulkReq`, `bodyZone`, `racks=3`, `bins=6`, `idem=true`, `wizardGone=true`, URL sau lưu).
- [`12-grid-wizard-saved-old-zone-reverted.png`](../08_testing/evidence/rework5-2026-12-19/R5-F04/desktop/12-grid-wizard-saved-old-zone-reverted.png) — R5-F04/desktop/1440×1000 — sau khi lưu wizard, lưới/URL vẫn khu cũ.
- [`12b-grid-new-zone-selected-from-filter.png`](../08_testing/evidence/rework5-2026-12-19/R5-F04/desktop/12b-grid-new-zone-selected-from-filter.png) — R5-F04/desktop/1440×1000 — chọn thủ công khu mới từ bộ lọc thấy đủ 6 ô mới.

![BUG-770 — R5-F04/desktop/1440×1000 — sau lưu wizard, lưới quay về khu cũ](../08_testing/evidence/rework5-2026-12-19/R5-F04/desktop/12-grid-wizard-saved-old-zone-reverted.png)

Hình — BUG-770 — R5-F04/desktop/1440×1000 — POST bulk 201 tạo khu mới nhưng URL/lưới vẫn hiển thị khu cũ.

## 6. Đề xuất xử lý & tiêu chí retest

- Sau khi wizard lưu thành công: refetch zones trước hoặc chọn zone mới bằng signal/param ưu tiên (không để effect fallback ghi đè khi zone mới chưa có trong list); đảm bảo URL `zone=<newId>` được giữ và F5/Back/Forward khôi phục.
- Retest: chạy lại wizard tạo khu mới duy nhất → URL đổi đúng `zone=<newId>`, lưới hiện đúng 3 kệ × 2 ô = 6 ô, F5 giữ nguyên, không thấy ô của khu cũ; các bước R5-F04 còn lại (chọn ô, khóa/mở khóa, mặc định, filter zone, legacy fallback, V1 readonly, mobile) vẫn Pass.

## 7. Triển khai Developer (2026-12-19 — FIX1 Rework 5, `HANDOFF-S13-REWORK5-FIX1` Gói A, chờ QA retest)

- **Nguyên nhân:** effect trong `inventory-location-grid.component.ts` thấy `zones()` cũ chưa chứa zone mới (listZones đang refetch sau khi wizard lưu) nên reset `zone` về fallback/first, ghi đè `zone=<newId>` vừa set từ `onWizardSaved`.
- **Sửa:** effect chỉ tự chọn fallback khi URL **chưa có** param `zone`; không ghi đè zone explicit khi list zone đang refresh. `onWizardSaved`/wizard/bulk API/F5 giữ nguyên; `activeZone` vẫn fallback hiển thị tạm khi zone chưa có trong list và tự chọn zone mới ngay khi listZones trả về.
- **Smoke browser/UI thật (`s13-fix1-web-smoke.log`):** V2 desktop kho `QA5-GRID-780132` (`4ef33425-…`), wizard tạo khu mới `QA5-FIX1-WZ-458321` / `Khu QA5 Fix1 458321` (3 kệ × 2 ô, additive trong tenant QA local, không xóa fixture QA5): `POST /api/v1/inventory/warehouses/4ef33425-…/locations/bulk` **201**; wizard đóng; URL `…&tab=locations&zone=938b4565-d82e-4972-a7ff-020c67d160e2` (zone mới); select zone hiển thị đúng khu mới; lưới **6 ô**; F5 giữ `zone=<newId>` + 6 ô.
- **Ghi chú dữ liệu:** zone mới `QA5-FIX1-WZ-458321` (`938b4565-d82e-4972-a7ff-020c67d160e2`) là dữ liệu test additive hợp lệ qua API app; không xóa/không reset DB theo ràng buộc; QA retest dùng mã riêng khi tạo lại wizard. Chưa test các nhánh chọn ô/khóa/mặc định/legacy/mobile (không đổi, QA retest AC-04(b)).
- **Kiểm chứng chung:** **Kiểm chứng chung (thật, log `.tmp/s13-rework5-fix1-web-*.log`):** `npm run inventory:ui:build` **EXIT 0** (73.7s; `modules/inventory/main.js` 1.166.734 bytes, md5 `95abe96f2afa64f2764146e454d55c7a`); `npm run web:build` **EXIT 0** (323.2s, 10 module bundles, dist 51MB); `npm run mobile:build` **EXIT 0** (54.9s, còn cảnh báo budget có sẵn); `npm run i18n:check` **EXIT 0**; parity inventory vi/en 1099/1099 (plugin = mirror), core 5011/5011, mobile 3782/3782 (0 thiếu); static: 0 `.spec.ts`, 0 inline template, 0 native `fetch()`, 0 `console.error` mới, 0 emoji, 0 selector `#id` mới, 0 `/api/v1/organization` còn sót. Chỉ rebuild/restart `openerp-web`: `docker compose build web` EXIT 0; `docker compose up -d web` EXIT 0 — `openerp-web` id mới `8955b42a908d5a6429750b551ff4ee55b13e8383da791c44f01cea17eab003de` healthy; `openerp-backend` (`0bd13950b413…`), `openerp-postgres-primary` (`32cec72a0ad1…`), `openerp-redis` (`16dfcf31d94a…`) giữ nguyên id/không chạm; HTTP `/` + 7 module `main.js` 200, `served_md5 == local_md5` (inventory `95abe96f2afa64f2764146e454d55c7a`), 7 module `styles.css` + `i18n-inventory/{vi,en}.json` 200.
- **Trạng thái / owner:** `sdlc-developer`; **Fixed — chờ QA retest** (không tự Done/Verified/Closed); chi tiết bàn giao [00_HANDOFF-S13-REWORK5-FIX1-WEB.md](./00_HANDOFF-S13-REWORK5-FIX1-WEB.md) 0.1. Không commit/push; không sửa backend/TR/TP/evidence/guide/rules.

## 8. Lịch sử / retest

| Phiên bản | Ngày | Người cập nhật | Trạng thái | Nội dung |
| :--- | :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-19 | `sdlc-qa` | **Open** | Phát hiện Rework 5 `TR-S13-001` 8.0 §18 (BUG-770); QA không sửa/retest |
| 0.2 | 2026-12-19 | `sdlc-developer` | **Fixed — chờ QA retest** | `HANDOFF-S13-REWORK5-FIX1` Gói A: sửa nguyên nhân gốc + kiểm chứng thật (§7); build inventory/web/mobile/i18n EXIT 0; chỉ rebuild/restart `openerp-web` healthy, md5 served == local; smoke 19/19 PASS; chờ QA retest `TR-S13-001` 8.1 |
| 1.0 | 2026-12-19 | `sdlc-qa` | **Verified — Done** | Retest FIX1 theo [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md): FIX1 effect chỉ fallback khi URL chưa có `zone` — wizard giữ `zone=<newId>`; `R5-F04` s14–s15 (desktop 1440×1000, kho `QA5-GRID-780132`), `R5-F04` s21 (mobile F5) — tất cả bước liên quan Pass (chi tiết §9); evidence `08_testing/evidence/rework5-fix1-2026-12-19/`; QA không sửa code. |

## 9. Kiểm chứng QA retest (2026-12-19 — FIX1, TR-S13-001 8.1 §19)

- **Kết quả:** **Verified — Done** (Pass) — đủ toàn bộ tiêu chí retest tại §6/§7. QA không sửa code; `sdlc-developer` giữ trạng thái bàn giao, QA xác nhận bằng bằng chứng mới.
- **Baseline retest:** branch `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 + FIX1 chưa commit (không commit/push); `openerp-web` :8080 md5 inventory `95abe96f2afa64f2764146e454d55c7a` (= local), `openerp-backend` :8088 FIX1 healthy Flyway `V12.13.0`; tenant QA `qa-s22-demo`; không reset DB/Redis/volume.
- **Kịch bản / bước (thật, Playwright Dual-Mode):** `R5-F04` s14–s15 (desktop 1440×1000, kho `QA5-GRID-780132`), `R5-F04` s21 (mobile F5).
- **Kết quả đo (actual):** F04 s14: wizard tạo khu mới `QA5-WZ-75115` / `Khu QA5 Wizard 75115` (3 kệ × 2 ô, additive trong tenant QA local); `POST /api/v1/inventory/warehouses/4ef33425-d3ef-4675-866b-338f96690f24/locations/bulk`; `racks=3`, `bins=6`, `idem=true`, `wizardGone=true`; URL `…&tab=locations&zone=75a8d6f8-e18e-4323-a034-f38cb81839eb` (khu mới); `cellsAfter=6`, `newZoneId=75a8d6f8-…`, `apiBinsInNewZone=6`, `zoneOptionExists=true`. F04 s15: F5 giữ `zone=75a8d6f8-…`, `zoneValue=75a8d6f8-…`, `cells=6`.
- **Kiểm chứng mở rộng trong đợt:** Không có regression trong các flow liên quan.
- **Ảnh nghiệm thu full-viewport (nhúng dưới đây; bản gốc trong `08_testing/evidence/rework5-fix1-2026-12-19/`):**

![BUG-770 — R5-F04/desktop/1440×1000 — sau lưu wizard, URL/lưới chọn khu mới 6 ô](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F04/desktop/12-grid-wizard-saved-new-zone-selected.png)

Hình 770.1 — BUG-770 — R5-F04/desktop/1440×1000 — sau lưu wizard, URL/lưới chọn khu mới 6 ô.

![BUG-770 — R5-F04/desktop/1440×1000 — F5 giữ khu mới 6 ô](../08_testing/evidence/rework5-fix1-2026-12-19/R5-F04/desktop/13-grid-new-zone-f5.png)

Hình 770.2 — BUG-770 — R5-F04/desktop/1440×1000 — F5 giữ khu mới 6 ô.

- **Tham chiếu đầy đủ:** [TR-S13-001 **8.1 §19**](../08_testing/01_TR-S13-001_inventory_acceptance.md) — kết quả từng bước, evidence index toàn bộ 149 ảnh và bảng AC-S13-005; bug không còn mở.
