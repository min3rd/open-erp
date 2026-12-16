# [REV-S13-002] Review & DoD Gate Sau Rework — Sprint 13 `plugins/inventory`

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / trạng thái / phiên bản | REV-S13-002 / Sprint 13 — `sprint_13_plugin_inventory` / **PASS — DoD đạt cho phạm vi rework 2026-12-16; nghiệm thu Chủ dự án vẫn Pending** / 1.0 |
| Cập nhật / owner / reviewer | 2026-12-16 / `sdlc-pm` (phiên chính, **Self-reviewed** — agent nền bị giới hạn API monthly 429 nên PM thực hiện tuần tự các vai trò, không giả lập review độc lập) / QA do `sdlc-qa` chạy thật bằng script trong `scripts/qa/`; khách hàng **không** tự ký thay |
| Input / đọc trước / đọc tiếp | [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **3.1 Pass** · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) 2.0 · [CONF-S13-001](../04_confirmation/01_CONF-S13-001_sprint_13_scope_and_ac.md) 1.0 (scope/AC không đổi) · [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) 0.4 · [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) 0.4 · [READ-S13-001](../00_READING_GUIDE.md) 1.3 / carry-over tại §3 |

> `REV-S13-001` 1.0 ** chỉ còn là lịch sử**: Chủ dự án yêu cầu làm lại ngày 2026-12-15 (giao diện không đồng nhất, tiếng Việt mất dấu, TR thiếu ảnh từng bước). Biên bản này đánh giá riêng kết quả rework trên **cùng một TR canonical** `TR-S13-001`, không tạo báo cáo thứ hai.

---

## 1. Nguồn yêu cầu và đối chiếu kết quả

- **Nguồn:** yêu cầu trực tiếp của Chủ dự án trong phiên chính 2026-12-15 (điều phối viên chuyển tiếp): "Sprint 13 chưa đạt, giao diện chưa đồng nhất với các sprint khác và tiếng Việt đang không có dấu. Yêu cầu làm lại và làm thật kỹ, test report phải đủ tất cả các luồng, các luồng đủ tất cả các ảnh từng bước test."
- **Không đổi scope/AC:** `CONF-S13-001` 1.0 giữ nguyên; yêu cầu làm lại là tiêu chí nghiệm thu bổ sung cho AC-18/19/20, ghi rõ tại reading guide §7 và DES-UI/DES-API 0.4. Không tự tạo gate/phê duyệt sản phẩm mới.
- **Baseline đánh giá:** HEAD `d3cf416e`, branch `feat/sprint-13-plugin-inventory`, working tree rework **chưa commit** (không tự commit/push); PostgreSQL thật `openerp_qa_s13` / `openerp_test_s13`, Redis thật `:6379`, backend inprocess `:8088` (`/q/health` 200), web dev `:4200`.

| Tiêu chí Chủ dự án | Kết quả thực tế | Bằng chứng |
| :--- | :--- | :--- |
| Giao diện đồng nhất các sprint | `@shared/app-sharp-*`, `app-tab-strip`, drawer route-driven, 0 topbar/ngôn ngữ trùng Core, 0 control native, 0 inline template, 0 `fetch()`, 0 emoji; mobile `390×844` `touchSmall=0`, `overflow=0` | `TR-S13-001` 3.1 §4 FL-01/FL-11, `static-check.log` |
| Tiếng Việt có dấu | web=backend i18n `334/334` key, `vi.json` 0 ASCII-loss, 0 emoji, 26/26 locale Core có `PLUGIN_INVENTORY_TITLE`, mọi nhãn/status/badge/params đi qua i18n | `TR-S13-001` §4 FL-11, `i18n-check.log` |
| TR đủ tất cả luồng | 12 flow Dual-Mode (FL-01…FL-12), **196/196 bước Pass**, 0 Blocked, 0 Fail | `TR-S13-001` 3.1 §2/§4, `browser-results.json` |
| Mỗi luồng đủ ảnh từng bước | **196 ảnh PNG thật nhúng trong TR** (98 desktop `1440×1000` + 98 mobile `390×844`), 0 thiếu/0 thừa/0 ảnh lỗi, tổng 9,694,679 bytes; ảnh lưu cùng evidence, không tách ra ngoài TR | `TR-S13-001` §4/§7, `image-verify.log` |
| Kiểm thử thật, không mock | Backend JUnit 5 + RestAssured **25/0/0** trên PostgreSQL/Redis thật; API contract **0 failure**; seed nghiệp vụ qua API thật + fixture checker; 0 `.spec.ts`, không H2 | `backend-test.log`, `api-check.log/json`, `seed.log`, `static-check.log` |

---

## 2. DoD gate

| Điều kiện | Số/kết quả thực tế | Bằng chứng / baseline | Đánh giá |
| :--- | :--- | :--- | :--- |
| Critical / High tồn đọng | **0 Critical / 0 High** — BUG-348/349/350/351/352/353/354/355, REFACTOR-12, BUG-356/357/363 đã xử lý, QA retest Pass | `07_items/`; `TR-S13-001` 3.1 §5 | Đạt |
| Medium/Low phát sinh khi retest | **0 mở** — BUG-358…362/364 Fixed/Verified; P1/carry-over giữ `Not Run`, có owner/đích | `TR-S13-001` 3.1 §5/§8 | Đạt |
| Một TR canonical, version mới, lịch sử giữ nguyên | **Một file** `01_TR-S13-001_inventory_acceptance.md` **3.1**; 1.0/1.1/2.0/2.1/3.0 không bị ghi đè; 196 ảnh nhúng đầy đủ | `08_testing/` (1 TR), `evidence/rework-2026-12-15/` | Đạt |
| Truy vết AC | 51 dòng: **Pass 41 / Fail 0 / Blocked 0 / Not Run 10** (P1/carry-over, không phải AC P0 đã cam kết) | `TR-S13-001` 3.1 §2 | Đạt cho phạm vi P0 |
| Backend QA thực dụng | 25 tests / 0 failures / 0 errors, PG16 + Redis thật, BUILD SUCCESS | `backend-test.log` | Đạt |
| Dual-Mode Web Desktop + Mobile emulation | 12/12 flow Pass, 196/196 bước, 0 overflow/raw key/emoji, touch ≥40px, HTTP 400/403 còn lại chỉ từ test âm tính SoD/validation, **0 console.error do ứng dụng** | `TR-S13-001` 3.1 §4, `browser-FL-*.log` | Đạt |
| Docs link/ID/item | `check-docs.mjs` Sprint 13 `08_testing`: **0 error** (2 markdown / 229 link / 726 item); 1 TR duy nhất | lệnh `check-docs.mjs`, `TR` §6 | Đạt |
| Thiết kế trước code | `DES-UI-S13-001` 0.4 + `DES-API-S13-001` 0.4 cập nhật trước khi sửa; scope/AC `CONF-S13-001` 1.0 không đổi | design docs §0.4 | Đạt |
| Độc lập vai trò | QA chạy/ký kết quả test bằng script thật (`sdlc-qa`); PM **Self-reviewed** do agent nền lỗi 429; không giả lập review/approval khách hàng | work log 2026-12-16; TR §9 | Trung thực, có ghi chú |

**Kết luận DoD: PASS** cho toàn bộ phạm vi rework Sprint 13 đã cam kết (`plugins/inventory`, UI Web + mobile emulation, API/i18n, QA 12 luồng có ảnh từng bước). PM **không** tự ký nghiệm thu sản phẩm; trạng thái "Pending" của khách hàng được giữ nguyên.

---

## 3. Backlog chuyển tiếp (giữ ID, không tự đánh Done)

| ID / nguồn | Mức | Lý do | Owner | Đích | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| C1 — Core host chrome 28×28/32px | Medium | Ngoài `#inventory-root`, thuộc Core/shared | Core/shared UI owner | Backlog Core/shared UI | Carry-over |
| AC-16 notification end-to-end | P1 | Inventory chỉ phát outbox row | PM + QA | Sprint kế | Not Run |
| AC-17 workflow callback; AC-21 workflow DOA | P1 | Chờ `plugins/workflow` | PM | Sprint kế | Not Run |
| AC-22 form động 3 tầng; AC-23 in/tem/email | P1/P2 | Chờ document-template/form API ổn định | PM | Sau S16 GA | Not Run |
| Scheduler auto-release wired; Core projection `warehouse_ids`; Mobile Ionic `inventory-m-*`; export nhị phân UI; reservation UI; cột Giá vốn UI; grouping by-lot/by-serial; audit writer VOUCHER/STOCKTAKE/PERIOD | Not Run / To Do | Ngoài phạm vi P0 đã code/đã kiểm; có ghi rõ giới hạn trong TR §8 | PM (+ Core cho `warehouse_ids`) | Sprint kế / backlog | Not Run |
| Nghiệm thu Chủ dự án | — | PM không tự ký thay khách hàng | Chủ dự án | Sau khi xem TR-S13-001 3.1 + 196 ảnh | Pending |

---

## 4. Quyết định của PM

1. Chuyển `REV-S13-001` 1.0 thành lịch sử; trạng thái hiện hành của Sprint 13 là **PASS sau rework** theo `REV-S13-002` này.
2. Đóng các item BUG-348…355, REFACTOR-12, BUG-356…364, TASK-664 dựa trên `TR-S13-001` 3.1; không mở item trùng cho các defect đã Fixed/Verified.
3. Giữ `TR-S13-001` là TR duy nhất; mọi lần kiểm lại tiếp theo chỉ tăng version trong cùng file.
4. Không commit/push tự ý; không tự merge PR; không tự ký customer acceptance.
5. Các mục `Not Run`/P1/carry-over ở §3 giữ nguyên và có owner/đích, không tính là Done của Sprint 13.
