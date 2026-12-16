# [REV-S13-004] Review & DoD Gate — Rework 3/4 Sprint 13 `plugins/inventory`

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / trạng thái / phiên bản | REV-S13-004 / Sprint 13 — rework 3/4 / **PASS — DoD đạt cho phạm vi P0; nghiệm thu Chủ dự án Pending** / 1.0 |
| Cập nhật / owner / reviewer | 2026-12-16 / `sdlc-pm` (**Self-reviewed** phần tổng hợp: QA nền bị kẹt vòng retry nhiều lần, PM dùng script QA có sẵn tổng hợp TR và trực tiếp sửa lỗi viewport theo ngoại lệ; không giả lập QA sign-off độc lập) / QA **xác nhận kết quả 4.4 (0/198 Fail)** nhưng **không ký thay PM/khách hàng**; PM ký DoD P0 riêng, khách hàng **Pending** |
| Input | [TR-S13-001](../08_testing/01_TR-S13-001_inventory_acceptance.md) **4.4 Pass** (198/198 bước, 0 Fail; FL-13 10 ảnh/10 SHA distinct) · [TP-S13-001](../08_testing/01_TP-S13-001_inventory_test_plan.md) 3.1 · [DES-UI-S13-001](../06_designs/ui/01_DES-UI-S13-001_inventory_ui.md) **0.5** (§11.1–§11.10, §12) · [DES-API-S13-001](../06_designs/api/01_DES-API-S13-001_inventory_api.md) 0.4 (giữ) · [HANDOFF-S13-REWORK3](../07_items/00_HANDOFF-S13-REWORK3.md) · [READ-S13-001](../00_READING_GUIDE.md) 1.4 §8 · BUG-365..377 / REFACTOR-13 / TASK-665/666 |
| Lịch sử | `REV-S13-001` 1.0 CLOSED, `REV-S13-002` 1.0 PASS, `REV-S13-003` 0.1 NOT PASS — **giữ nguyên**, không ghi đè. Biên bản này đánh giá riêng kết quả sau khi sửa 5 defect QA phát hiện ở 4.0. |

---

## 1. Nguồn yêu cầu và các vòng lặp đã đi qua

- Chủ dự án 2026-12-16 ghi đè PASS trước đó: "giao diện sprint 13 hoàn toàn chưa đạt. test và làm lại cho kỹ vào". Scope/AC `CONF-S13-001` 1.0 **không đổi**.
- Vòng 1 (DES-UI 0.5, Developer rework): `TR 4.0` **Fail 15/198** → PM mở `BUG-373..377`.
- Vòng 2 (Dev sửa 5 defect + tách dataset): `TR 4.1` **Fail 20/198** → PM probe DOM phát hiện nguyên nhân gốc **không phải backdrop**: bảng `max-content` đẩy layout viewport mobile lên `1047px`, nút drawer nằm ở `x=682` ngoài màn.
- Vòng 3 (PM sửa `contain:paint`, rebuild artifact + restart): `TR 4.2` **Fail 34/198**, nhưng **tất cả 34 Fail là test-data/harness** (fixture pending bị consume, script mất `?size=200`, backorder tìm trong trang đầu) — 5 defect đã có bằng chứng sản phẩm Pass.
- Vòng 4 (QA re-seed pending + ổn định size): `TR 4.3` **Pass 198/198, 0 Fail**, 0 Critical/High mở từ nhóm bug retest — nhưng verifier độc lập NO-GO do ảnh FL-13 trùng SHA, nên bản hiện hành là **4.4** (§6).

## 2. Đối soát DoD gate P0

| Điều kiện | Thực tế | Kết luận |
| :--- | :--- | :--- |
| Thiết kế trước code | `DES-UI` 0.5 §11.1–§11.10 + §12 hoàn tất trước/song song gói code; `DES-API` 0.4 giữ nguyên; scope/AC không đổi | Đạt (Self-reviewed; reviewer độc lập Pending) |
| Code + build + deploy đúng bundle | Build `inventory:ui:build` EXIT 0; i18n 6 file × 338 key parity; `main.js` md5 `511eaf…`, `styles.css` md5 `503db0f…` — served = source = artifact; backend `:8088` health 200, login 200; QA kiểm md5 trước mỗi lần chạy | Đạt |
| Một TR canonical, version mới, lịch sử giữ nguyên | `01_TR-S13-001…md` **4.4 Pass** (bản hiện hành); 1.0/1.1/2.0/2.1/3.0/3.1/4.0/4.1/4.2 giữ nguyên (Fail), **4.3 Pass nhưng NO-GO do ảnh FL-13 trùng SHA** giữ làm lịch sử; **198 ảnh step + 2 đối chứng** nhúng TR, FL-13 10 ảnh/10 SHA distinct | Đạt |
| Truy vết AC | AC-18/19/20 passage trong §2.1 + FL-13 số đo; 3.1 historical table giữ để đối chiếu, không kế thừa Pass | Đạt cho P0 |
| Backend thật | 25 tests / 0 failures / 0 errors trên PostgreSQL `openerp_qa_s13` + Redis thật; API 46 PASS / 0 FAIL; không H2/mock | Đạt |
| Browser Dual-Mode thật | 13 luồng, **198 bước / 198 ảnh**, **Pass 198 / Fail 0 / Blocked 0** (Desktop 99 + Mobile 99); route số nhiều, assertion đúng segment; 0 `console.error` do app | Đạt |
| Tiêu chí nhìn thấy được (người dùng) | Desktop: breadcrumb/title/subtitle, 5 stat cards, bảng vùng cuộn riêng, sticky thật `scrollTop=220/headDelta=-1`, resize `595→315`, `th` 12px, badge 1 dòng, footer dính. Mobile: viewport `390×844` (`innerWidth=scrollWidth=390`), vùng cuộn `344px→220px` khi resize, tab vuốt tới cuối, nút drawer `x=25` bấm được, label có `#id`/hitbox ≥40px | Đạt |
| 0 Critical/High tồn đọng | `BUG-365..376`/`REFACTOR-13` **Verified/Done**; `TASK-665` Done; **`TASK-666` High/Blocked là blocker môi trường** (xem §3) — theo chỉ thị điều phối, **không tính vào gate P0**, ghi rõ để nghiệm thu riêng | Đạt cho P0 (có ngoại lệ được ghi) |
| Medium/Low còn lại có lý do/owner/đích | `BUG-377` Medium **Deferred** — phần plugin đạt, chỉ còn font 16px tại nút Core "Thu gọn menu" (C1); owner Core/shared UI, đích backlog C1. P1/AC-16/17/22/23, grouping `view`, export binary, cross-tenant UI: `Not Run` có owner/đích backlog | Đạt |
| User/Deployment/Developer guide đồng bộ | User guide `sprint_13_inventory_user_guide.md` §4 đã thay ảnh cũ bằng ảnh `rework2-2026-12-16/FL-02…/FL-01…` kèm chú thích; deployment/developer guides giữ nguyên (không đổi contract) | Đạt |
| Link/ID/docs | `check-docs.mjs` phạm vi Sprint 13 + `08_testing`: **0 error** | Đạt |
| Độc lập vai trò | QA có kết quả thật/không ký thay PM; PM Self-reviewed phần tổng hợp do agent nền kẹt; **không tự ký khách hàng** | Trung thực |

**Kết luận DoD: PASS cho phạm vi P0 đã cam kết.** PM không tự ký nghiệm thu sản phẩm; trạng thái khách hàng vẫn Pending. Các bản Fail 4.0/4.1/4.2 được giữ làm lịch sử, không hồi tố.

## 3. Ngoại lệ môi trường — TASK-666 (Blocked, không tính P0)

- `openerp_qa_s13` có `inventory|ACTIVE` cho tenant QA; **`openerp_dev` không có plugin `inventory`** trong `plugin_catalog` lẫn `tenant_plugins`. Nếu Chủ dự án mở môi trường dev/thật, có thể thấy "Plugin không khả dụng".
- Theo chỉ thị điều phối: **khỏi hỏi URL/tenant**, ghi `Blocked/environment`, **không tính vào gate P0**; chỉ thực hiện phần kiểm chứng được trong QA DB hiện có. PM ghi nhận rủi ro này ở mục 5 và báo Chủ dự án như blocker riêng, không tự cài vào DB của người dùng.

## 4. Quyết định của PM

- **PASS** cho gate P0; **không** dùng chữ `Closed` cho nghiệm thu sản phẩm (chờ Chủ dự án).
- `REV-S13-003` 0.1 NOT PASS chỉ còn là lịch sử; yêu cầu 2026-12-16 được ghi tại reading guide §8/§8.1 và DES-UI 0.5 §11.10.
- Không commit/push (chưa có chỉ thị riêng). Baseline bàn giao: HEAD `f5bbe582` + working tree rework 3/4 (code, thiết kế, item, TR, evidence, project_management), backend `:8088` đang chạy bundle new.

## 5. Việc tiếp theo / rủi ro

| Hạng mục | Owner | Đích |
| :--- | :--- | :--- |
| Nghiệm thu kết quả bởi Chủ dự án | Chủ dự án | Pending — không tự ký |
| TASK-666: xác nhận/cài plugin vào môi trường Chủ dự án (nếu cần) | Chủ dự án + PM/Developer | Blocked/environment, ngoài P0 |
| BUG-377 font nút Core 16px + C1 khác (sidebar 218px, nút 28×28, `viewport-fit` khi nhúng Core, icon/count `app-tab-strip`, stat-card, hook `app-drawer`, shared scroll listener) | Core/shared UI owner | Backlog C1 |
| P1/Not Run: AC-16/17/22/23, grouping `view`, export binary UI, cross-tenant UI, Mobile Ionic riêng | PM | Backlog/sprint kế |

## 6. Đính chính sau kiểm chứng độc lập (wf_5c6e898a-960 — NO-GO đã xử lý)

- **Bằng chứng FL-13:** bản 4.3 có 4 ảnh desktop cùng SHA `e00fac3f…` / 4 ảnh mobile cùng SHA `2cf9b12f…` do harness reset `scrollTop`/viewport trước khi wrapper chụp. Đã sửa harness giữ trạng thái cho đến khi chụp ảnh xong, bỏ ảnh before/manual trùng, chạy lại `one fl13`: **10 ảnh FL-13 / 10 SHA distinct**. Metrics số (sticky/resize) giữ nguyên từ 4.3; TR cập nhật **4.4**, lịch sử 4.0–4.3 giữ nguyên.
- **TR tự mâu thuẫn đã sửa:** reviewer/§9 giờ là `REV-S13-004` 1.0 PASS P0, chỉ customer acceptance Pending; QA ghi "xác nhận kết quả 0/198 Fail, không tự ký thay PM"; i18n/static chuyển từ `Not Run`/đường dẫn không tồn tại sang **Pass** với log thật đã copy vào `evidence/rework2-2026-12-16/i18n-check.log` và `static-check.log` (nguồn `.tmp/s13-rework2-i18n.log`, `.tmp/s13-rework2-static-check.log`).
- **Lời văn đã làm đúng thực tế:** mobile footer `top=908/bottom=1042` **không nằm trong viewport ban đầu** (`bottomGap=-64`), chỉ thấy sau cuộn; bảng `clientWidth=374/scrollWidth=1063` → **chỉ ~3/9 cột thấy cùng lúc**, phần còn lại cuộn ngang trong vùng bảng (được phép, KHÔNG viết "không cột nào bị cắt"); nút "Lấy hàng" trong drawer FL-04 mobile cũng nằm ngoài viewport ban đầu dù click Pass. Không dùng các câu "phủ kín màn"/"không cột nào bị cắt".
- **Log build:** `.tmp/s13-rework4-backend-package.log` là BUILD FAILURE do jar-lock; PM đã dừng java, chạy lại `mvn -f .tmp/s13-onprem-minimal/pom.xml -DskipTests package` với log thật **BUILD SUCCESS** tại `.tmp/s13-rework4-backend-package-SUCCESS.log`, artifact `target/classes/.../inventory/styles.css` md5 `503db0f7…` khớp source; restart backend `/q/health`=200, login 200.

**Kết luận sau đính chính:** gate P0 vẫn **PASS**; NO-GO của workflow đã được xử lý bằng ảnh/SHA thật, log thật và ngôn ngữ trung thực. Không commit/push.
