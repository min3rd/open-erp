# [REV-S13-003] Review & DoD Gate — Rework 2 Sprint 13 `plugins/inventory`

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / trạng thái / phiên bản | REV-S13-003 / Sprint 13 — rework 2 / **NOT PASS — Pending** (TR 4.0 Fail, còn High mở) / 0.1 |
| Cập nhật / owner / reviewer | 2026-12-16 / `sdlc-pm` (**Self-reviewed**: QA nền bị kẹt vòng retry, PM dùng script QA đã chuẩn bị để tổng hợp TR 4.0 từ số liệu thật; không giả lập QA sign-off) / QA sign-off **không ký**; khách hàng **không tự ký** |
| Input | [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **4.0 Fail** · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) 3.0 · [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) **0.5** (§11.1–§11.9, §12) · [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) 0.4 (giữ) · [HANDOFF-S13-REWORK2](../07_items/00_HANDOFF-S13-REWORK2.md) · [READ-S13-001](../00_READING_GUIDE.md) 1.4 §8 · BUG-365..372 / REFACTOR-13 / TASK-665 / TASK-666 |
| Lịch sử | `REV-S13-001` 1.0 CLOSED và `REV-S13-002` 1.0 PASS **giữ nguyên**, chỉ là lịch sử — Chủ dự án đã ghi đè đánh giá PASS đó. Không hồi tố chữ ký, không ghi đè biên bản cũ. |

---

## 1. Nguồn yêu cầu và chẩn đoán thực tế

- **Nguồn:** Chủ dự án 2026-12-16: "giao diện sprint 13 hoàn toàn chưa đạt. test và làm lại cho kỹ vào" — ghi đè `TR-S13-001` 3.1 / `REV-S13-002` 1.0.
- **Không đổi scope/AC:** `CONF-S13-001` 1.0 giữ nguyên; yêu cầu là tiêu chí nghiệm thu bổ sung cho AC-18/19/20.
- **Chẩn đoán bằng browser thật** (không tin log cũ; ảnh `08_testing/evidence/diagnosis-2026-12-16/*.png`, số đo `.tmp/s13-ui-diagnosis-metrics.json`):
  - Badge "ĐANG HOẠT ĐỘNG" gập 2 dòng Desktop / 3–4 dòng Mobile (7 ô desktop, 28 ô mobile).
  - Mobile tab strip cắt ngang `scrollWidth=972/clientWidth=374`, nghe tới "Phiếu nhập kh..." là mất.
  - Mobile sidebar mở full-width `390×218`, bảng bắt đầu `y≈506–639`; bảng `w=679` trên khung 390, cột "THAO TÁC" nằm ngoài màn.
  - Sticky mobile thất bại: cuộn `206px` → header/footer đều trôi `-206px`, scroll container là `MAIN` của host.
  - Deep-link `/warehouse` (số ít) âm thầm render màn `Tồn kho`; script QA cũ assert `includes('warehouse')` lỏng → Pass giả.
  - Touch target Core 28×28 / nhãn filter không `id` (C1 + plugin).
  - **Hiệu chỉnh trung thực:** font 16/12/10px, `border-radius=0`, nền `#f5f5f5` và khoảng trống dưới nội dung là đặc điểm chung của Core host (`comparison-core-roles-desktop.png` trống 722px) — KHÔNG kết luận là lỗi riêng inventory. Ảnh TR 3.1 là ảnh thật/đúng route, vô hiệu vì assertion lỏng + QA bỏ qua dữ liệu đã hiện trên ảnh, không phải ảnh giả.
- **So sánh sprint chuẩn:** catalog/employee/office **không được cài trong tenant QA** (live trả "Plugin không khả dụng"); dùng màn Core live `/settings/roles`, `/settings/plugins` + ảnh lịch sử S05/S07/S12 có nhãn rõ (một số ảnh sai tên kích thước: `desktop-catalog-1400px.png` thật `1309×848`, `excel-365-mobile.png` thật `780×1688` @2x).

## 2. Đối soát DoD gate

| Điều kiện | Thực tế rework 2 | Kết luận |
| :--- | :--- | :--- |
| Thiết kế trước code | `DES-UI` **0.5** (§11.1–§11.9 + §12) hoàn tất trước/song song gói code; `DES-API` 0.4 giữ nguyên, scope/AC không đổi | Đạt (có Self-reviewed; reviewer độc lập Pending) |
| Code + build | Developer sửa `BUG-365..372`/`REFACTOR-13`; `npm run inventory:ui:build` **EXIT 0**; 6 file i18n 338 key parity, static 0 native/0 inline/0 `fetch`/0 raw FEFO | Đạt ở mức build/tĩnh; **không thay browser QA** |
| Runtime phục vụ đúng bundle | Lần QA đầu chụp ảnh vẫn giống baseline vì backend `:8088` serve artifact cũ (md5 `cf58…`). PM rebuild `mvn -f .tmp/s13-onprem-minimal/pom.xml -DskipTests package` + restart; asset md5 `29c2…` khớp bundle mới; `/q/health`=200, login 200 | Đạt sau khi sửa blocker; lần QA giữa restart bị vô hiệu, đã chạy lại sạch |
| Một TR canonical, version mới, lịch sử giữ nguyên | **Một file** `01_TR-S13-001_inventory_acceptance.md` **4.0 Fail**; 1.0/1.1/2.0/2.1/3.0/3.1 giữ nguyên; **200 PNG nhúng** (198 step + 2 sticky-before), không TR thứ hai | Đạt về hình thức; **không đạt về kết quả** |
| Backend thật | 25 tests / 0 failures / 0 errors, PostgreSQL + Redis thật; API 46 PASS / 0 FAIL | Đạt |
| Browser Dual-Mode | 13 flow, **198 bước / 200 PNG** (198 ảnh step + 2 sticky-before), **Pass 183 / Fail 15 / Not Run FL-12**; Fail tập trung mobile row-menu/row-action (FL-01/02/03/08), FL-06 lưu đếm một phần, FL-13 resize/touch | **Không đạt** — QA không sign-off |
| AC trọng tâm | AC-18 Fail (mobile thao tác hàng + vùng cuộn), AC-19 Fail (touch measurement cần phân loại; desktop 51 phần tử <40px là high-density có chủ đích), AC-20 Fail (có 15 bước Fail) | **Không đạt** |
| 0 Critical/High tồn đọng | **`TASK-666` High/Blocked** (`inventory` ACTIVE trong `openerp_qa_s13`, **vắng mặt trong `openerp_dev`** — chờ xác nhận môi trường); **`BUG-373/374/375/376` High/Open** + `BUG-377` Medium/Open do QA phát hiện ở TR 4.0; 9 item `BUG-365..372`/`REFACTOR-13` **In Review**, chưa Done | **Không đạt** |
| Medium/Low còn lại có owner/đích | C1 (sidebar 218px, nút 28×28, `viewport-fit=cover` khi nhúng Core), icon/count `app-tab-strip`, stat-card/shared drawer hook — đã ghi dependency/đích backlog | Đạt ở mức ghi nhận |
| User/Deployment/Developer guide đồng bộ | **Chưa** — `docs/06_user_guides/sprint_13_inventory_user_guide.md` vẫn nhúng `acceptance-*-inventory.png` cũ (ảnh có raw key `{count}`/`inventory.section.title`); deployment/developer guide chưa cập nhật ảnh mới | **Chưa đạt**, cần làm sau khi QA Pass |
| Link/ID/docs | `check-docs.mjs` phạm vi `08_testing`: 2 markdown / 241 link / 737 item / **0 error** | Đạt |
| Độc lập vai trò | QA không ký sign-off; PM Self-reviewed phần tổng hợp do agent nền kẹt; **không** tự ký khách hàng | Trung thực |

**Kết luận DoD: NOT PASS.** Lý do đủ để không đóng: (1) TR 4.0 có 15 bước Fail; (2) `TASK-666` High/Blocked; (3) 9 item In Review chưa có QA xác nhận Done; (4) user guide còn ảnh cũ. Không ghi `PASS`, không `Closed`.

## 3. Việc tiếp theo (có owner/đích)

| Việc | Owner | Điều kiện |
| :--- | :--- | :--- |
| [BUG-373](../07_items/BUG-373_inventory_mobile_context_menu_unclickable.md) — mobile row-menu không bấm được (FL-01/02/08) | `sdlc-developer` | QA retest cả 2 mode, ảnh + log |
| [BUG-375](../07_items/BUG-375_inventory_stocktake_counts_only_first_page.md) — FL-06 chỉ tải 20/36 dòng, lưu đếm ghi 0 (kiểm tra pageThrough + `rowKey()`) | `sdlc-developer` / `sdlc-architect` | blind invariant vẫn giữ, QA retest |
| [BUG-374](../07_items/BUG-374_inventory_mobile_stock_scroll_region_collapses.md) — mobile vùng cuộn 45→0px | `sdlc-developer` | QA retest số đo FL-13 |
| [BUG-376](../07_items/BUG-376_inventory_mobile_drawer_footer_button_blocked.md) — mobile nút footer drawer bị chặn | `sdlc-developer` | QA retest drawer cả 2 mode |
| [BUG-377](../07_items/BUG-377_inventory_mobile_touch_labels_and_button_font.md) — nhãn/touch/font mobile (Medium) | `sdlc-developer` | QA retest FL-13 |
| FL-13 resize mobile `45→0` (stat cards + filter chiếm hết cao) và phân loại `touchUnder40` theo đúng phạm vi mobile-only | `sdlc-architect` (điều chỉnh tiêu chí) + `sdlc-developer` + QA | Số đo mới trong TR bản kế; không tự chuyển Fail thành Pass |
| Xác nhận môi trường Chủ dự án đang xem (TASK-666) | Chủ dự án + PM/Developer | Nếu thiếu plugin: cài/activate qua migration có backup theo quy trình, có chỉ thị riêng |
| Cập nhật user guide với ảnh nghiệm thu mới | PM/BA | Sau khi QA 4.x Pass |
| QA chạy lại các luồng Fail, cập nhật **cùng TR** `TR-S13-001` bản 4.1 (giữ lịch sử) | `sdlc-qa` | 0 Fail/0 Blocked, ảnh từng bước nhúng TR |

## 4. Quyết định của PM

- **Không** tự đánh `Done`/`PASS`/`Approved`/`Closed`; nghiệm thu Chủ dự án vẫn Pending.
- `REV-S13-002` 1.0 chỉ còn là lịch sử; yêu cầu 2026-12-16 được ghi tại reading guide §8/§8.1 và DES-UI 0.5.
- Không commit/push (Chủ dự án chưa yêu cầu). Baseline bàn giao: HEAD `f5bbe582` + working tree rework 2 (code/build/docs/evidence như trong git status), backend đã restart trên `:8088` với bundle mới.
- Nếu Chủ dự án chỉ muốn dừng ở mức "đã sửa và đã đo" thì vẫn phải ghi rõ: **giao diện đã cải thiện có đo được (badge 1 dòng, th 12px, sticky thật, footer dính, stat cards, breadcrumb), nhưng QA chưa Pass và gate chưa đạt**.
