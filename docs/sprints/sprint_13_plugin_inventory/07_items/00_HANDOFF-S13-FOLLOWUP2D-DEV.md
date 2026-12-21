# [HANDOFF-S13-FOLLOWUP2D-DEV] Work order PM → `sdlc-developer`: sửa `BUG-787` (màn module bị cắt nội dung không scroll), audit toàn bộ module/settings, rebuild/redeploy web

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S13-FOLLOWUP2D-DEV / Sprint 13 — follow-up 2 (2026-12-21) / **0.1** |
| Trạng thái tài liệu / handoff | Draft (PM lập) / **Issued — Ready for `sdlc-developer`** |
| Ngày giao / người giao / người nhận | 2026-12-21 / `sdlc-pm` / `sdlc-developer`; kết quả báo PM (`TASK-788`, `REV-S13-008`) |
| Nguồn quyết định | Phản hồi trực tiếp Chủ dự án 2026-12-21: *"rất nhiều màn nội dung bị che khuất nhưng không cho scroll thì dùng kiểu gì, sao có QA rồi mà kết quả đầu ra toàn lỗi vậy?"* — PM tái hiện Playwright trên bundle `e402d8f6…`; yêu cầu sửa tất cả màn bị cắt nội dung không cuộn được |
| Input bắt buộc đọc | [BUG-787](./BUG-787_module_screens_content_clipped_without_scroll.md) 0.1 · [AGENTS.md](../../../../AGENTS.md) · `.agents/rules/agent_developer.md` · `.agents/rules/ui_ux_standards.md` · `src/frontend/web/src/app/features/apps/module-screen-host.component.html` · `src/frontend/shared/module-host/module-web-component-loader/*` |
| Baseline kỹ thuật | Nhánh `feat/sprint-13-rework4-inventory`, HEAD `a68f7244` + working tree follow-up 2 (chưa commit; ĐÃ có fix `BUG-781..786` + docs PM/Architect/QA + evidence 157 ảnh). Docker Desktop chạy, 4 container healthy; app `http://localhost:8080`; backend không đổi; bundle served hiện tại `modules/inventory/main.js` md5 `e402d8f6950677a31ccc25fa029ea2f7`. **Không reset/xóa DB/Redis/volume/container**; không in password/JWT/token; không sửa code ngoài phạm vi bug. |

## 1. Mục tiêu / AC

- Sửa gốc `BUG-787` (High): mọi màn trong **10 module** (employee, attendance, form, workflow, catalog, document-template, in-app-notification, org-structure, office-webapp, inventory) và **core settings** (roles/modules/system/sample-records, dashboard nếu liên quan) phải cuộn được khi nội dung vượt viewport, không bị cắt im lặng bởi ancestor `overflow-hidden`; áp dụng tối thiểu tại module host + chỉnh các module screen còn kẹt.
- Kiểm chứng thật bằng Playwright ở tối thiểu các viewport: `1440×1000`, `1366×768`, `840×700` (rail `md`), `840×560` (viewport thấp), `390×844` (mobile); tài khoản admin tenant (và V2 cho inventory), **không ghi dữ liệu** (chỉ đọc/đóng drawer không lưu).
- Không hồi quy `BUG-781` (footer trái–phải), `BUG-782` (rail/menu 768–1023px), `BUG-783` (footer không cắt viewport thấp), `BUG-784` (map Esri/Photon + Leaflet pick, không link OSM), `BUG-785` (0 request list khi tab/view/zone/ô/wizard/đóng drawer), `BUG-786` (context menu nút `...`/chuột phải giữ mở, đúng vị trí); giữ sticky header/footer bảng, mobile touch ≥40px, 0 `console.error` do app.

## 2. Hướng điều tra & hướng sửa gợi ý (Dev xác nhận lại bằng số đo)

1. **Module host (ưu tiên số 1):** PM đã thử inject `#module-screen-host-mount { overflow: auto }` trên bundle hiện tại: `employee` lập tức có vùng cuộn (mount `632/706` tại 840×700, wheel cuộn 74px; `735/827` tại 390×844, cuộn 92px); inventory giữ nguyên inner scroll/footer (mount `632/632`). Xem xét đổi `#host`/`#module-screen-host-mount` trong `module-web-component-loader.component.html` từ `overflow-hidden` → `overflow-auto` (hoặc `overflow-y:auto overflow-x:auto`) + bảo đảm `min-h-0 min-w-0 flex-1`, không phá layout sticky/footer của inventory và các màn tự quản scroll. Kiểm cả Shadow DOM (`employee`) và Light DOM.
2. **Rà từng màn module ở các viewport trên** bằng script đo:
   - Đếm `scrollHeight > clientHeight` của mount/root; liệt kê phần tử có `overflow: hidden` mà `scrollHeight > clientHeight`; kiểm wheel/touch có cuộn tới phần cuối không; kiểm `scrollWidth > clientWidth` có cuộn ngang được không (hoặc wrap).
   - Các ca PM đã thấy lỗi: `employee` (840×700, 390×844 – không scroll), `office-webapp` (840×700: mount 632/700, ngang 867>558, không scroll; "Sẵn sàng"/"Thông tin" bị cắt), `workflow` (840×560: vùng cuộn trong `#workflow-screen-scroll-1` chỉ còn 17px). Rà thêm `in-app-notification`, `catalog`, `document-template`, `organization`, `attendance`, `form` và các tab/subpage của chúng (click tab trong màn để kiểm, không lưu dữ liệu); rà `inventory` các màn + drawers/tabs/context menu (regression).
   - Sửa tối thiểu từng màn còn cắt: thường là root `overflow-hidden` thiếu vùng cuộn, wrapper `md:overflow-hidden` chặn ở 768–1023px, hoặc `min-h-0`/`flex-1` làm vùng cuộn co còn quá nhỏ; ưu tiên để nội dung cuộn ở cấp màn/khối phù hợp, giữ header/tab/footer cố định khi cần; tránh double scrollbar; không ẩn nội dung bằng CSS để né tràn.
   - Core settings: kiểm `/settings/roles`, `/settings/modules`, `/settings/system`, `/settings/sample-records`; sửa nếu cắt không scroll.
   - Platform screens không có credential platform-admin local → ghi rõ Not Run/không kiểm, không tự claim.
3. **Ràng buộc:** dùng shared UI/`@shared` hiện có, không thêm thư viện, không `.spec.ts`, không inline template, không CSS selector `#id`, không emoji/raw i18n; không đổi backend/API/DB/migration/Flyway; giữ stable ID/URL contract; không sửa file docs ngoài `BUG-787` + handoff này; không commit/push.

## 3. Build / redeploy / kiểm chứng

- `npm run web:build` **EXIT 0** (10 module bundles); `npm run i18n:check` **EXIT 0**; static: 0 `.spec.ts` mới, 0 inline template mới, 0 emoji mới, 0 selector `#id` CSS mới.
- `docker compose build web` + `docker compose up -d --no-deps web` **EXIT 0** (không reset volume/DB/Redis; backend không đổi); 4 container healthy; `/healthz` 200; `/q/health/ready` 200; served md5 **tất cả** bundle (`modules/*/main.js`, `index.html`, core CSS/chunk) == local dist; ghi md5 mới vào báo cáo + BUG-787.
- Self-check Playwright thật trên bundle served: matrix screen × viewport (ghi rõ trước/sau: mount/root ch/sh/sw/cw, wheel scroll delta, còn `overflow-hidden` cắt nội dung nào không); regression nhanh inventory `BUG-781..786` (footer 911×433, layout 840×700, map tiles/Photon, drawer tab zero-reload, context menu `...`) và consumer `app-pagination`; 0 `console.error`/`pageerror`; không ghi dữ liệu DB.
- Cập nhật `BUG-787` (kết quả, trạng thái **Fixed — chờ QA retest**, không tự Verified/Done) + file này §5; log/script tạm `.tmp/s13-followup2d-dev-*` (không commit).
- Báo PM: danh sách file sửa, nguyên nhân từng màn lỗi, matrix trước/sau, lệnh/build/docker/md5, regression, giới hạn/Not Run.

## 4. Phản hồi người nhận

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| `sdlc-developer` | 2026-12-21 | Accepted — đã triển khai & tự kiểm chứng (chờ QA retest) | Đã sửa 6 file frontend/scroll; build + deploy web EXIT 0; 140 dòng matrix clean, subpages clean, edgecases 11/11, regression BUG-781..786 17/17; chi tiết §5 + [BUG-787](./BUG-787_module_screens_content_clipped_without_scroll.md) §4 |

## 5. Kết quả triển khai (developer)

- **Trạng thái:** `BUG-787` **Fixed — chờ QA retest** (không tự Verified/Done). Không sửa backend/API/DB/migration; không commit/push.
- **File sửa (6):** `src/frontend/shared/module-host/module-web-component-loader/module-web-component-loader.component.html`, `plugins/office-webapp/web/src/styles.css`, `plugins/workflow/web/src/app/workflow-screen.component.html`, `plugins/workflow/web/src/styles.css`, `plugins/form/web/src/app/form-screen.component.html`, `plugins/form/web/src/styles.css` (chi tiết nguyên nhân + thay đổi tại [BUG-787](./BUG-787_module_screens_content_clipped_without_scroll.md) §4.1–§4.2).
- **Build/deploy:** `npm run web:build` EXIT 0 (350.5s, 10 bundles); `npm run i18n:check` EXIT 0; static check PASS (0 inline template/emoji/CSS `#id`/`.spec.ts`); `docker compose build web` EXIT 0; `docker compose up -d --no-deps web` EXIT 0; 4 container healthy; `/healthz` 200; `/q/health/ready` 200. Không `down -v`, không reset DB/Redis/volume.
- **Bundle served mới:** `index.html` `ba0f7cc00b2a60848536811d73e9e02b`; core `main-RMW7C3Q5.js` `b6deed455cbc76696164fc9225e330f7`; core `styles-SY2HTSRP.css` `6c2c848a577e17b2b7ae8bf1f3ae91b7`; `workflow/main.js` `05a8d322d27d7fc2c78e2a3d57a2cc66`; `form/main.js` `f6166014f5c91f2300b7975714fd4bf6`; `inventory/main.js` giữ `e402d8f6950677a31ccc25fa029ea2f7` (nguồn không đổi); toàn bộ 10 module `main.js` + 57 root chunk khớp local dist. Lưu ý minh bạch: 10 `modules/*/styles.css` served khác local dist do Tailwind quét thêm `docs/`/`scripts/qa` trên máy dev (bị `.dockerignore` loại; served là tập con, 0 selector app bị thiếu, đủ selector BUG-787) — chi tiết [BUG-787](./BUG-787_module_screens_content_clipped_without_scroll.md) §4.3.
- **Tự kiểm chứng trên bundle served (Playwright, read-only, không ghi DB):** matrix 28 màn × 5 viewport = 140 dòng: 0 clip không chủ đích, 0 vùng cuộn `tiny`, 0 `beyondX/beyondY`, 0 wheel lỗi; subpages 19 tổ hợp/138 bước sạch (17 selector vắng do responsive tab desktop/mobile); edgecases 11/11; regression `BUG-781..786` 17/17; 0 `pageerror`; còn 1 console `404` có sẵn `GET /api/v1/employee/me` trên admin (backend ngoài phạm vi). Platform screens: **Not Run** (không có credential platform-admin); `/settings/apps/form` @ `390×844` là `module-screen-forbidden` theo manifest desktop-only (Not Applicable).
- **Log/script tạm:** `.tmp/s13-followup2d-dev/` (matrix.json, after-a/b.json, subpages-final.json, regression.json, edgecases.json, deploy-verify.json, build/docker logs, shots/). Không commit.
- **Việc tiếp theo (PM → QA):** QA retest thật trên bundle served `ba0f7cc0…`, xác nhận `BUG-787` (đặc biệt employee 840×700/840×560/390×844, office-webapp 840×700/840×560 + ngang, workflow/form 840×560, builder 840×700), chụp ảnh luồng end-to-end theo TR canonical, cập nhật `TR-S13-001` bản kế tiếp + trạng thái Verified/Done nếu đạt; theo dõi 404 `/api/v1/employee/me` nếu cần.
