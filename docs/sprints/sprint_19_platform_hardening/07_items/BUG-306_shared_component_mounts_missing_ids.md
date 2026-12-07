# BUG-306: 1.220 mount shared component chưa truyền `#id` tường minh

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-306` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Frontend / Stable Element ID / REFACTOR-3 |
| **Mức độ** | `Medium` — component API đã đạt; consumer thiếu ID làm script QA không định vị được một phần màn hình |
| **Trạng thái** | `Resolved (QA retest)` — TR-S19-001 1.5: strict audit **1.398 mount / 0 thiếu ID, exit 0**; codemod idempotent 0/0/0; web/mobile/9 plugin build exit 0; DOM audit 8 web + 3 Ionic màn hình 0 trùng ID (2026-12-07) |
| **Owner** | Developer frontend/shared (`REFACTOR-3`) |
| **Phát hiện** | `node scripts/audit-shared-ids.mjs --strict` |
| **Liên quan** | `FEAT-62`, `REFACTOR-3`, `TASK-552`; AC-S19-23, NFR-S19-10 |
| **Bằng chứng** | [s19-tr15-qa-audit-20261207-1150.log](../08_testing/evidence/s19-tr15-qa-audit-20261207-1150.log): 1.398 mounts, 0 thiếu id, codemod 0/0/0; [s19-tr15-audit-strict-final.log](../08_testing/evidence/s19-tr15-audit-strict-final.log); [s19-tr15-codemod-apply.log](../08_testing/evidence/s19-tr15-codemod-apply.log), [s19-tr15-codemod-idempotent.log](../08_testing/evidence/s19-tr15-codemod-idempotent.log); [s19-tr15-qa-dom-20261207-1155.log](../08_testing/evidence/s19-tr15-qa-dom-20261207-1155.log); build logs [build-logs/](../08_testing/evidence/build-logs/) |

## 1. Hiện tượng

Chạy:

```bash
node scripts/audit-shared-ids.mjs --strict
```

Kết quả:

```text
Consumers: 1398 mounts, 1220 without an explicit id input.
Shared-ID audit FAILED (strict): 1220 consumer mount(s) miss an explicit id.
```

Mức component API PASS 39/39 (component đã có `buttonId`/`panelId`/`inputId`/`hostId`), nhưng nhiều consumer vẫn mount không truyền ID. Các nhóm lớn:

- `app-sharp-button`: 304 mount
- `app-sharp-input`: 174
- `app-sharp-select`: 76
- `app-sharp-toggle`: 36
- `app-table`: 12
- `app-skeleton-table`: 6
- nhiều component khác.

## 2. Kỳ vọng

- 100% consumer mount shared component trong luồng nghiệp vụ truyền `#id` tường minh theo khuôn mẫu `<plugin|module>-<screen>-<element>[-<key>]`.
- `audit-shared-ids.mjs --strict` exit 0.
- QA/Playwright chọn được filter, sort, pager, row, drawer, context menu, form, submit và toast bằng `#id` trên Desktop/Mobile.

## 3. Thực tế

- Strict audit fail 1.220 mount; chưa thể khẳng định 100% màn hình AC có ID ổn định.
- Harness E2E dùng `#id` đầy đủ (12 PASS) nhưng harness là static, không đại diện toàn bộ consumer thật.
- Một số màn hình có thể vẫn dùng text/class hoặc không có ID cho phần tử AC; cần inventory theo màn hình.

## 4. Cách tái hiện

1. Chạy `node scripts/audit-shared-ids.mjs --strict`.
2. Quan sát exit 1 và 1.220 mount thiếu ID.
3. Đối chiếu danh sách consumer trong log; chọn màn hình AC-S19-23 và kiểm tra template.

## 5. Đề xuất xử lý

- Ưu tiên các màn hình thuộc luồng AC (list/table/filter/drawer/context menu) trước; sau đó phủ toàn bộ.
- Không dùng `id` ngẫu nhiên hoặc text hiển thị làm selector; giữ input API chuyên biệt.
- Đưa `audit:shared-ids --strict` vào CI khi đạt 0; cập nhật TR retest.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | QA xác nhận strict audit 1.274/1.398 mount thiếu ID | QA/QC |
| 0.2 | 2026-12-07 | Bổ sung ID cho login, root shell, plugin host, catalog admin/table/filter/drawer, employee, catalog; strict audit còn 1.220/1.398 | Developer frontend; PM đối soát |
| 0.3 | 2026-12-07 | QA retest TR-S19-001 1.2: G8 login/plugin host/catalog list/filter/sort/drawer chọn được bằng `#id`; strict audit vẫn 1.220/1.398 mount thiếu ID; giữ `Open` Medium, owner `REFACTOR-3`, backlog Sprint 20 | QA/QC; evidence `s19-shared-ids-strict-closeout-20261207-0416.log`, `s19-real-app-catalog-journey-20261207-0430.log` |
| 0.4 | 2026-12-07 | QA TR-S19-001 1.3: catalog/PDF E2E 2/2 chọn phần tử bằng `#id`; strict audit không đổi 1.220/1.398; giữ `Open` Medium, owner `REFACTOR-3`, đích Sprint 20 — không chặn DoD 0 Critical/High | QA/QC; `s19-tr13-qa-catalog-e2e-clean-20261207-0737.log`, `s19-tr13-qa-pdf-e2e-20261207-0735.log` |
| 0.5 | 2026-12-07 | QA TR-S19-001 1.4 xác nhận E2E vẫn chọn được bằng `#id`, strict audit 1.220/1.398 không đổi; giữ `Open` Medium, owner `REFACTOR-3`, Sprint 20 | QA/QC; `s19-tr14-otel/qa-trace-e1b2-run.log`, `s19-tr14-full-suite-20261207.log` |
| 0.6 | 2026-12-07 | Developer chạy codemod 98 file/1.205 mount/1.212 attribute (15 binding giữ nguyên); strict audit **1.398 mount, 0 thiếu ID, exit 0**; QA TR-S19-001 1.5 tự chạy lại strict audit 0 thiếu, codemod dry-run 0/0/0, build web/mobile/9 plugin exit 0, DOM audit 8 màn web + 3 màn Ionic 0 trùng ID → `Resolved (QA retest)` | Developer frontend; QA/QC; [s19-tr15-qa-audit-20261207-1150.log](../08_testing/evidence/s19-tr15-qa-audit-20261207-1150.log), [s19-tr15-qa-dom-20261207-1155.log](../08_testing/evidence/s19-tr15-qa-dom-20261207-1155.log), [build-logs/](../08_testing/evidence/build-logs/) |

## 7. Kết quả close-out 2026-12-07 (lịch sử 1.2–1.4)

- Đã bổ sung/forward `#id` cho các màn hình thuộc luồng nghiệm thu S19: `#openerp-web-root`, `#auth-login-*`, plugin host `*-root-mount`, catalog admin (`#catalog-admin-screen`, `#catalog-admin-table`, `#catalog-admin-search`, `#catalog-admin-filter-status`, `#catalog-admin-table-col-*`, `#catalog-admin-row-*`, drawer `#catalog-admin-drawer-item-detail`), employee và catalog picker.
- Shared table header đã có `tableId-col-<key>`; drawer có `panelId`/`panelId-close`; filter inputs dùng `inputId` chuyên biệt.
- Strict audit sau sửa: **1.398 mounts, 1.220 thiếu id** (giảm 54 so với 1.274); component API 39/39 PASS. Toàn bộ 1.220 còn lại nằm ngoài luồng nghiệm thu S19 tối thiểu (platform admin, form builder, workflow, attendance, office), chưa thể sửa an toàn hàng loạt trong close-out.
- Không hạ mức độ: giữ `Medium`, owner `REFACTOR-3`/frontend, đích backlog Sprint 20; điều kiện đóng là strict audit exit 0 và QA chọn được toàn bộ luồng AC bằng `#id`.
- Trạng thái tại thời điểm 1.4 (lịch sử): `Open` (Medium, backlog có owner) — không chặn DoD 0 Critical/High nhưng phải ghi trong TR/REV; đã `Resolved (QA retest)` ở 1.5.
- QA retest TR-S19-001 1.2 (2026-12-07): các màn hình thuộc luồng nghiệm thu S19 (login, plugin host, catalog list/filter/sort/drawer, employee) đã được G8 E2E chọn bằng `#id`; component API 39/39 PASS. Strict audit toàn cục vẫn **1.220/1.398 mount thiếu ID** ngoài luồng S19, nên bug giữ `Open` Medium, owner `REFACTOR-3`, đích Sprint 20; không hạ mức độ.

## 8. Kết quả retest TR-S19-001 1.5 (2026-12-07)

| Hạng mục | Lệnh / cách chạy | Kết quả | Bằng chứng |
| :--- | :--- | :--- | :--- |
| Strict audit | `node scripts/audit-shared-ids.mjs --strict` | **PASS: 1.398 consumer mounts, 0 thiếu id; exit 0** (giảm 1.220 → 0) | [s19-tr15-qa-audit-20261207-1150.log](../08_testing/evidence/s19-tr15-qa-audit-20261207-1150.log), [s19-tr15-audit-strict-final.log](../08_testing/evidence/s19-tr15-audit-strict-final.log) |
| Codemod idempotent | `node scripts/codemod-shared-ids.mjs --dry-run` | **0 file, 0 mount, 0 attribute, 0 conversion**; exit 0; apply ghi 98 file/1.205 mount/1.212 attribute, 15 binding giữ nguyên | [s19-tr15-qa-audit-20261207-1150.log](../08_testing/evidence/s19-tr15-qa-audit-20261207-1150.log), [s19-tr15-codemod-dry-run.log](../08_testing/evidence/s19-tr15-codemod-dry-run.log), [s19-tr15-codemod-apply.log](../08_testing/evidence/s19-tr15-codemod-apply.log), [s19-tr15-codemod-idempotent.log](../08_testing/evidence/s19-tr15-codemod-idempotent.log) |
| Build regression | Web, Mobile và 9 plugin `ng build` | **11/11 exit 0**; chỉ còn bundle-budget warning có sẵn | [build-logs/](../08_testing/evidence/build-logs/) (`s19-tr15-qa-build-*.log`) |
| DOM thật Desktop 1440×900 + Mobile 390×844 | `node e2e/scripts/dom-id-audit.mjs --base-url http://localhost:4200` | **8 màn (login/dashboard/catalog/settings × 2 viewport), duplicate=0, shadow duplicate=0, exit 0** | [s19-tr15-qa-dom-20261207-1155.log](../08_testing/evidence/s19-tr15-qa-dom-20261207-1155.log), [summary.json](../08_testing/evidence/s19-tr15-qa-dom-20261207-1155/summary.json) |
| DOM Ionic mobile 390×844 | `node e2e/scripts/dom-id-audit-mobile.mjs --base-url http://localhost:8100` (dev server 8100 đã tắt; dùng evidence đã lưu, không rerun) | **3 màn (login/dashboard/account-detail), duplicate=0, shadow duplicate=0, console_errors=[]** | [s19-tr15-dom-audit-mobile.log](../08_testing/evidence/s19-tr15-dom-audit-mobile.log), [summary.json](../08_testing/evidence/s19-tr15-dom-mobile-app/summary.json) |

**Kết luận retest:** điều kiện đóng của BUG-306 (strict audit exit 0 + QA chọn được luồng AC bằng `#id` trên Desktop/Mobile) đã đạt; chuyển `Resolved (QA retest)`. Severity lịch sử giữ `Medium`; không hạ mức độ trước khi có fix. Không còn bug Medium mở trong Sprint 19.
