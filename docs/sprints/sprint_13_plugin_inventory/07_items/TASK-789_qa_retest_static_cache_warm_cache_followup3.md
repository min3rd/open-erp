# [TASK-789] QA — Retest static cache headers + warm-cache (`BUG-789`), cập nhật TR canonical 8.5 → 8.6, bổ sung rule QA

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-789 / Task QA retest follow-up 3 / Sprint 13 — follow-up 3 (2026-12-21) |
| Severity / trạng thái | **High** (theo `BUG-789` High) / **Done — Verified** (QA 2026-12-21 — TR-S13-001 8.6 §25; `BUG-789` Verified — Done) |
| Owner/agent / reviewer | `sdlc-qa` / PM gate `REV-S13-009` sau QA |
| Cập nhật / input version | **2026-12-21 — QA hoàn tất: TR-S13-001 8.6 §25, `BUG-789` Verified — Done, 13 ảnh mới `followup3-2026-12-21/`, rule `agent_qa.md` §2.6 bổ sung**; trước đó 2026-12-21 / [BUG-789](./BUG-789_static_cache_stale_index_and_immutable_module_styles.md) 0.1 · [HANDOFF-S13-FOLLOWUP3-DEV](./00_HANDOFF-S13-FOLLOWUP3-DEV.md) 0.1 · [TR-S13-001 8.5](../08_testing/01_TR-S13-001_inventory_acceptance.md) |
| depends_on / blocks / parent | depends: Dev handoff follow-up 3 · blocks: gate `REV-S13-009` / commit/push/PR; không đổi scope/AC/kiến trúc/API/DB; giữ nguyên 8.5 + 7 bug Verified — Done |

## 1. Phạm vi

- Thực hiện độc lập theo [HANDOFF-S13-FOLLOWUP3-QA](./00_HANDOFF-S13-FOLLOWUP3-QA.md) (PM phát sau khi Dev bàn giao): kiểm chứng cache headers thật bằng curl + browser; kiểm warm-cache/persistent context cho `BUG-789`; giữ nguyên kết quả 8.5/7 bug Verified — Done; retest nhanh hồi quy UI chính (login, rail 840×700, footer 911×433, map Esri, module scroll) trên bundle mới.
- Cập nhật **một TR canonical duy nhất** `08_testing/01_TR-S13-001_inventory_acceptance.md` 8.5 → **8.6** (giữ lịch sử 1.0–8.5/§1–§24; thêm mục mới cho cache headers/warm-cache/evidence; đầu TR nêu rõ ảnh mới nhất đợt follow-up 3); cập nhật TP nếu cần; ghi bằng chứng mới trong `08_testing/evidence/followup3-2026-12-21/` (không tái sử dụng/sửa ảnh cũ; ảnh mới full viewport, không token/password/lỗi).
- Cập nhật [BUG-789](./BUG-789_static_cache_stale_index_and_immutable_module_styles.md): `Verified — Done` chỉ khi tất cả tiêu chí cache/warm-cache Pass thật; nếu còn lỗi giữ trạng thái thực tế (không Pass khống).
- Bổ sung rule QA `.agents/rules/agent_qa.md` §2.6: khi thay đổi shared layout/module host/CSS toàn cục/theme/static cache/deploy web phải kiểm cache headers thật (`index.html`/SPA no-cache; root hashed immutable; `/modules/**` và root non-hash no-cache), URL styles versioned và test warm-cache/persistent context (không chỉ fresh context); ghi rõ giới hạn hard-refresh 1 lần cho client đã cache `index.html`/asset cũ.
- Không sửa code/config/nginx/loader; không commit/push; không xóa/reset DB/Redis/volume; không in token/password.

## 2. Acceptance Criteria

- Header curl thật cho đủ URL (theo handoff QA) khớp chính sách; `index.html` + `/` + deep link no-cache; root hashed immutable; `/modules/**` no-cache; `/modules/inventory/styles.css` có URL versioned thực tế được loader/public dùng; không còn `immutable` cho styles.css không hash.
- Warm-cache/persistent context test thật ghi rõ phương pháp, kết quả đo được, giới hạn `index.html` cũ + hướng dẫn Ctrl+Shift+R 1 lần; ảnh mới chụp UI sau deploy (và bằng chứng header/network nếu khả thi).
- TR 8.6 cập nhật tại chỗ, giữ lịch sử, 1 TR canonical; evidence mới trong `followup3-2026-12-21/`, không trùng md5 với evidence cũ (kiểm chứng); check-docs 0 lỗi; rule QA bổ sung; 7 bug `BUG-781..787` vẫn Verified — Done, `BUG-789` Verified — Done nếu Pass; 0 Critical/High mở (trừ nếu phát hiện bug mới ghi rõ).
- Bàn giao QA xong trước khi PM tạo REV-S13-009/commit/push/PR #176.


## 3. Kết quả thực hiện QA (2026-12-21 — `sdlc-qa`)

- **Trạng thái:** **Done — Verified**. Baseline branch `feat/sprint-13-rework4-inventory`, HEAD `bbd537719d81b50a68de4eb83bb8dd563f85c012` + working tree follow-up 3; 4 container healthy; không sửa code/nginx/loader; không commit/push; không reset DB/Redis/volume/container.
- **Kết quả chính:** header curl thật 23 URL + bulk **57/57 root hashed** `immutable` (md5 served==local) + **306/306 `/modules/**`** `no-cache` (0 immutable) + **19/19 root non-hash** `no-cache` + `/modules/nonexistent/styles.css` 404 không SPA fallback + đúng 1 `Cache-Control`/response + `/healthz`/API proxy 200 + access log path-only; build token served `3c5e34933c9c6bf3` == meta == recompute từ 10 `styles.css` served; `nginx -t` OK ×4, TLS/ingress không override, smoke policy == web; **warm-cache/persistent context** thật Pass (styles versioned `?v=<token>`, 0 request không version, document 200 `no-cache`, 15/15 root hashed disk cache, module assets reload 14/14 → 304, 0 console.error/pageerror/4xx); **old-cache simulation** đo đúng giới hạn: client cache cũ còn `OLD-INDEX` (0 request) → hard refresh 1 lần nhận `NEW-INDEX-1` + `?v=tok1` → deploy sau tự cập nhật; **regression** 10/10 check chính Pass + SPA public form Pass; **13 ảnh mới** (`followup3-2026-12-21/`), cross-dir md5 overlap 0; `BUG-789` **Verified — Done** (8/8 bug `BUG-781..787`, `BUG-789` Verified — Done); `PublicFormPageResource.java` backend hardcode unversioned styles ghi OBS-9/limitation (ngoài scope); public kiosk runtime Not Run (thiếu device token); 0 write; backend/i18n/static 8.3 giữ nguyên; check-docs đạt; verdict **Pass phạm vi follow-up 3** (TR-S13-001 8.6 §25).
- **File đã cập nhật:** `TR-S13-001` (8.5 → 8.6, §25, §7.5, metadata, lịch sử version), `TP-S13-001` (5.4 → 5.5, §19), `BUG-789` (Verified — Done), `TASK-789` (Done — Verified), `.agents/rules/agent_qa.md` §2.6 (checklist cache headers/versioned URL/warm-cache + hard-refresh), evidence mới `followup3-2026-12-21/`; script/log tạm `.tmp/s13-followup3-qa/`.
