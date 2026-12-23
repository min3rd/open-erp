# [BUG-820] Customer 360 — mục Công nợ hiển thị raw key `enum.crm.aging_bucket.` ×5 và trùng ID `crm-customer-detail-ar-bucket-` (API trả `buckets`, UI đọc `bucket.bucket`)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-820 / Bug UI↔API JSON contract + i18n raw key + stable ID trùng / Sprint 14 (2026-12-22) |
| Severity / trạng thái | **Medium** / **Verified** (QA retest 2026-12-23 — `TR-S14-001` 1.1) (owner `sdlc-developer`; QA phát hiện ở scan stable ID + đối chiếu ảnh Customer 360; ảnh hưởng nhãn 5 rổ tuổi nợ trên Customer 360, số tiền vẫn đúng; màn Công nợ `/receivables` hiển thị đúng — workaround) |
| Reporter / owner-agent / reviewer | `sdlc-qa` / `sdlc-developer` / QA |
| Cập nhật / baseline / môi trường | 2026-12-22 / branch `docs/sprint-14-crm-monolith-rework`, HEAD `9bf01cbb6ab0f1c474667f99cd3f981122a8c735` + working tree (96 file code/docs) / stack QA local (`openerp-web` :8080, `openerp-backend` :8088 image rebuild), tenant `qa-s14-crm`, admin, 1440×1000 |
| Input / dependency / write scope | `CONF-S14-001` 3.0 (`AC-19` 0 raw key, `AC-30` 0 raw key, `AC-32` 0 ID trùng, `AC-13` aging 5 rổ), `AGENTS.md` điều 41 (Backend↔frontend JSON naming lệch), `DES-UI-S14-001` §4.2/§6.2, `DES-API-S14-001` §2 (Customer 360 overview); write scope gợi ý: `plugins/crm/web/src/app/screens/crm-customer-overview-tab.component.ts` (`bucket.bucket` → `bucket.buckets` hoặc đổi `@JsonProperty` trong `CrmAccountDtos.AgingBucketAmountDto`) |

## 1. Hiện tượng và hệ quả

`GET /api/v1/crm/accounts/{id}/overview` trả `receivable_summary.aging_buckets[]` với mỗi phần tử có field JSON **`buckets`** (theo `CrmAccountDtos.AgingBucketAmountDto`: `@JsonProperty(CrmResponseKey.Json.BUCKETS) String bucket`, `CrmResponseKey.BUCKETS = "buckets"`, giá trị `bucket.name()` = `CURRENT`/`DAYS_1_30`/…). UI Customer 360 đọc **`bucket.bucket`** (số ít) → luôn `undefined` → `key = ''`:

- `labelKey = crmEnumKey('aging_bucket', '')` → `enum.crm.aging_bucket.` → hiển thị **raw key** `enum.crm.aging_bucket.` cho cả 5 rổ (đã có key i18n `enum.crm.aging_bucket.current/days_1_30/days_31_60/days_61_90/over_90` trong `vi.json`/`en.json`).
- `[id]="'crm-customer-detail-ar-bucket-' + bucket.key.toLowerCase()"` → 5 phần tử cùng ID **`crm-customer-detail-ar-bucket-`** (trùng ID, key rỗng).
- Số tiền vẫn hiển thị đúng (500.000 / 0 / 0 / 0 / 0) vì `amount` đọc đúng field.

Màn `/settings/apps/crm/receivables` (`#crm-receivable-aging-summary`) vẫn hiển thị đúng 5 rổ tiếng Việt (F4 Pass) → workaround đọc tuổi nợ ở màn Công nợ.

## 2. Tái hiện

1. Đăng nhập admin tenant `qa-s14-crm`, mở `/settings/apps/crm/customers/026e299b-ab4d-40f5-98bd-bee1e1caf060/overview`.
2. Xem mục **CÔNG NỢ**: 5 dòng có nhãn `enum.crm.aging_bucket.` (thay vì "Trong hạn", "Quá hạn 1 đến 30 ngày", …).
3. Kiểm DOM: `[...document.querySelectorAll('[id^="crm-customer-detail-ar-bucket"]')]` → 5 phần tử cùng `id="crm-customer-detail-ar-bucket-"`.
4. Hoặc chạy `node .tmp/qa-s14/scan-ids.mjs` → `customer-360: dups ["crm-customer-detail-ar-bucket- x5"]`; `node .tmp/qa-s14/probe-bucket.mjs` → 5 item `{id:"crm-customer-detail-ar-bucket-", text:"enum.crm.aging_bucket. 500.000"}`.

## 3. Actual và expected

- **Actual:** 5 nhãn raw key `enum.crm.aging_bucket.`; 5 ID trùng `crm-customer-detail-ar-bucket-`; field `buckets` của API không được UI đọc.
- **Expected:** UI đọc đúng field (`buckets` hoặc DTO/JSON thống nhất một tên), nhãn 5 rổ hiển thị bản dịch `enum.crm.aging_bucket.current/days_1_30/days_31_60/days_61_90/over_90`, ID duy nhất `crm-customer-detail-ar-bucket-current`, `…-days_1_30`, …; 0 raw key, 0 ID trùng.
- **Evidence:** ảnh `evidence/qa-2026-12-22/f05-customer-360-overview.png` (mục CÔNG NỢ 5 dòng `enum.crm.aging_bucket.`), `.tmp/qa-s14/results-id-scan.json` (`customer-360` dup), output `probe-bucket.mjs`, code refs `crm-customer-overview-tab.component.ts:115-135` & `crm-customer-overview-tab.component.html:146` & `CrmAccountDtos.java:268-271` & `CrmResponseKey.java:160`.

## 4. Sửa và re-test

| Lần / baseline / môi trường / lệnh-bước | Actual / expected | Kết quả | Evidence / QA / ngày |
| :--- | :--- | :--- | :--- |
| Lần 1 / HEAD `9bf01cbb` + working tree / stack QA local / `scan-ids.mjs` + `probe-bucket.mjs` + ảnh f05 | Raw key `enum.crm.aging_bucket.` ×5, ID trùng ×5 / nhãn dịch đúng 5 rổ, ID duy nhất | **Fail** | `results-id-scan.json`, `f05-customer-360-overview.png` / `sdlc-qa` / 2026-12-22 |
| Fix vòng 1 / HEAD `9bf01cbb` + working tree (2026-12-22) / build local `ng build crm-plugin` + `build-web-sme` + probe Playwright local dist Customer 360 account a1 | Trước: UI đọc `aging_buckets`/`bucket.bucket` → raw key ×5 + ID trùng. Sau: `crmAgingBucketRows()` đọc `aging_buckets` (fallback `buckets`), item key `buckets ?? bucket`, chuẩn hóa 5 rổ canonical dùng chung cho overview + sublist; probe DOM: 5 ID duy nhất `crm-customer-detail-ar-bucket-current`, `…-days_1_30`, `…-days_31_60`, `…-days_61_90`, `…-over_90`; nhãn `Trong hạn`, `Quá hạn 1 đến 30 ngày`, …; 0 raw key `enum.crm.aging_bucket.*` | **Fixed — chờ QA retest** (probe local dist; build exit 0; không đổi JSON contract backend) | `.tmp/dev-814/probe2.log` / `sdlc-developer` / 2026-12-22 |
| QA retest 2026-12-23 (`TR-S14-001` 1.1) / HEAD `9bf01cbb` + working tree + `TASK-814`/`TASK-815`; image backend `c353167ad755`, web `5a25aaa82588`; token `3a3e73eae15a5e18`; tenant `qa-s14-crm`; `api-retest.mjs`; `browser-flows.mjs` F1; `scan-ids.mjs` | API AR buckets 5 khóa, open 500.000; Customer 360 overview: 5 nhãn dịch đúng, 5 ID duy nhất `crm-customer-detail-ar-bucket-current/-days_1_30/-days_31_60/-days_61_90/-over_90`, 0 raw key `enum.crm.aging_bucket.`, 0 ID trùng; scan 22 màn `dupScreens=[]`, `rawKeyScreens=[]` / kỳ vọng 5 nhãn dịch, 5 ID duy nhất, 0 raw key, 0 ID trùng | **Verified** | `results-api.json` `customer.ar-buckets-api`, `results-browser-flows.json` `F1.customer360.ar-buckets`, `results-id-scan.json` / `sdlc-qa` / 2026-12-23 |

## 5. Bàn giao

- Chuyển `sdlc-developer` thống nhất tên field `buckets`/`bucket` giữa `AgingBucketAmountDto` và `crm-customer-overview-tab.component.ts` (ưu tiên đọc `buckets` theo API hiện tại; nếu đổi JSON phải cập nhật `@JsonProperty` + test contract), xác nhận `crmEnumKey` sinh đúng 5 key i18n và ID duy nhất theo rổ.
- **Fix vòng 1 (2026-12-22) — `sdlc-developer`:** thêm `crmAgingBucketRows()` trong `plugins/crm/web/src/app/core/crm-display.util.ts`, cập nhật `crm.model.ts` (`CrmReceivableAgingBucket.buckets?`), `crm-customer-overview-tab.component.ts` và `crm-customer-sublist-tab.component.ts` dùng chung helper; đọc `buckets` theo API hiện tại, fallback `aging_buckets`/`bucket` để tương thích; giữ nguyên contract backend. QA retest: `scan-ids.mjs` (0 dup, 0 raw key), `probe-bucket.mjs` (5 nhãn tiếng Việt), ảnh Customer 360 mới; cập nhật cùng `TR-S14-001`.
- QA re-test: `scan-ids.mjs` (0 dup, 0 raw key), `probe-bucket.mjs` (5 nhãn tiếng Việt), ảnh Customer 360 mới; cập nhật cùng `TR-S14-001`.
