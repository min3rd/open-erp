# [REV-S13-001] Review & Đóng Sprint 13 — `plugins/inventory`

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / trạng thái / phiên bản | REV-S13-001 / Sprint 13 — `sprint_13_plugin_inventory` / **CLOSED 2026-12-15** / 1.0 |
| Cập nhật / owner / reviewer | 2026-12-15 / `sdlc-pm` / Reviewer độc lập `Pending`; nghiệm thu ghi nhận từ chỉ thị trực tiếp của Chủ dự án |
| Input / đọc trước / đọc tiếp | `CONF-S13-001` 1.0 APPROVED · `TR-S13-001` 2.1 (Ready for Closure) · `TRACE-S13-001` 0.1 · `ADR-S13-004` 0.2 (PM chốt) / reading guide §5–§6 / backlog tại §3 |

> Đây là quyết định **PM**, không phải chữ ký khách hàng tự tạo. PM ghi nguồn nghiệm thu là yêu cầu trực tiếp của Chủ dự án trong phiên chính ngày 2026-12-15 (được điều phối viên chuyển tiếp lại cùng ngày); PM **không** tự ký thay khách hàng và **không** suy chữ ký từ checkbox hay số test.

---

## 1. Mục tiêu và đối chiếu kết quả

Sprint 13 cam kết 23 AC tại `CONF-S13-001` 1.0 (đã APPROVED trước khi code). Phân rã P0/P1/P2 tại `TRACE-S13-001` §2 là sequencing nội bộ, **không đổi scope/AC**. Đối chiếu thực tế trên baseline cuối:

- **P0 trong phạm vi `plugins/inventory`**: code xong, có bằng chứng backend thật và browser thật; BUG-341…347 đã retest Pass, PM đối soát `Done` tại `07_items/`.
- **P1/C1–C3**: giữ carry-over có owner/đích (§3), **không** đánh `Done`/QA `Pass`.
- **Gate QA**: `TR-S13-001` 2.1 verdict `Ready for Closure (PM/customer quyết phần carry-over)`; 0 `Blocked`, 0 `Fail`.

Baseline đóng: HEAD `e1b88749…` cộng toàn bộ thay đổi trong working tree ngày 2026-12-15 (design bổ sung, fix 7 bug, test G2G8, manifest/i18n, QA evidence, guides và biên bản này); CSDL QA riêng `openerp_qa_s13` (Flyway sạch 66 migration), backend inprocess `:8088`, web `:4200`. Không đụng CSDL dùng chung `openerp_dev`.

---

## 2. DoD có bằng chứng

| Điều kiện | Số/kết quả thực tế | Bằng chứng / baseline | Đánh giá |
| :--- | :--- | :--- | :--- |
| Critical chưa Done | **0** | `TR-S13-001` 2.1; item BUG-341/342/343 đã Done | Đạt |
| High chưa Done (kể cả task con) | **0** — BUG-341, 342, 343 retest Pass, PM đối soát Done | `07_items/BUG-341…343`; `TR-S13-001` 2.1 | Đạt |
| Backend tests PostgreSQL/Redis thật | **21 tests / 0 failures / 0 errors / BUILD SUCCESS** (8 IT + 3 contract + 10 G2G8); PM tự chạy lại | `.tmp/s13-fix-test.log`; `evidence/`; không H2/mock repo | Đạt |
| Browser Web Desktop / Mobile Ionic emulation | **Pass** cả 2 viewport (1440×1000, 390×844): `#inventory-root`, 44 stable ID, sticky table, `overflow=0`, `0 console.error`, plugin-owned touch `>=40px`, nhãn tiếng Việt | `TR-S13-001` 2.1; `evidence/acceptance-desktop-inventory.png`, `acceptance-mobile-inventory.png`, log final | Đạt |
| Một TR canonical, version hiện hành, ảnh luồng nhúng đủ | **Một file** `01_TR-S13-001_inventory_acceptance.md` v2.1; lịch sử 1.0 Fail / 1.1 Partial-Blocked / 2.0 / 2.1 giữ nguyên; 2 ảnh nghiệm thu nhúng trong TR | `08_testing/` (1 TR), `evidence/` (ảnh + log thật) | Đạt |
| AC coverage | 44 dòng truy vết: **Pass 31 / Fail 0 / Not Run 13 / Blocked 0**; 14 flow: Pass 13 / Not Run 1; mọi AC P0 trong phạm vi plugin có evidence | `TR-S13-001` 2.1 §2, §4 | Đạt (phạm vi plugin) |
| User guide có ảnh, deployment/developer guide đồng bộ | `docs/06_user_guides/sprint_13_inventory_user_guide.md` v0.2 kèm 2 ảnh nghiệm thu; `inventory_deployment_guide.md`, `inventory_developer_guide.md`; entity registry cập nhật 25 entity | `docs/06_user_guides/`, `docs/07_deployment_guides/`, `docs/08_developer_guides/` | Đạt |
| Docs link/ID/item trùng | `check-docs.mjs` → **0 error** (sprint pack + toàn repo); TR evidence link resolve đúng | lệnh `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` | Đạt |
| Medium/Low chuyển tiếp có owner/đích | C1/C2/C3 + P1/P2 + hạng mục Not Run đều có owner/đích tại §3 và reading guide §6 | reading guide §6; `TR-S13-001` 2.1 carry-over | Đạt |

Kết luận DoD: **đạt cho phạm vi Sprint 13 đã code và kiểm chứng**. Không tự ghi QA sign-off hay customer signature.

---

## 3. Backlog chuyển tiếp

| ID / nguồn | Mức | Lý do | Owner nhận | Đích cụ thể | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **C1** — Core host chrome (nút thu gọn 28×28, sidebar 32px, user menu 26px) | Medium | Ngoài `#inventory-root`, thuộc `SectionNavComponent` Core | Core/shared UI owner | Backlog Core/shared UI | Carry-over |
| **C2** — raw key `inventory.section.title` ở settings sidebar Core | Medium | Core render `title_key` từ manifest, dictionary Core thiếu key | Core/shared UI owner | Backlog Core/shared UI | Carry-over |
| **C3** — pagination `{count}`/`{total}` chưa interpolate | Medium | Component/dictionary `@shared/components/pagination` của Core | Core/shared i18n owner | Backlog Core/shared i18n | Carry-over |
| `AC-16` notification end-to-end | P1 | Inventory chỉ phát outbox event | PM + QA | Sprint kế | Backlog |
| `AC-17` workflow callback, `AC-21` workflow DOA + Drawer Audit 3 tab | P1 | Chờ callback `plugins/workflow` + slot drawer | PM | Sprint kế | Backlog |
| `AC-22` form resolve 3 tầng | P1 | Chờ `api_form_response_v` ổn định | PM | Sprint kế | Backlog |
| `AC-23` in/tem/email qua `document-template` | P1 | Chờ slot `op-doctpl-output-drawer` S16 GA | PM | Sau S16 GA | Backlog |
| P2 FIFO theo lô, mobile offline hardening, aging nâng cao | P2 | Q5 chốt AVCO trước; EC-10 hardening | PM | Backlog | Backlog |
| F5/Back/Forward, bấm Context Menu thật, warehouse-screen ID, scheduler expiry, Core projection `warehouse_ids`, Mobile Ionic `inventory-m-*`, export XLSX, cột Giá vốn, bảng reservation riêng, Dispatch/Receive UI | Not Run / To Do | Bảng QA rỗng; script/kịch bản chưa sẵn; scope Core cho `warehouse_ids` | PM (+ Core cho `warehouse_ids`) | Sprint kế / backlog | Not Run / To Do |

Giữ ID khi rollover; không tạo item trùng. C1–C3 là trách nhiệm host/Core, **không** phải AC Fail của `plugins/inventory`.

---

## 4. Quyết định và xác nhận

| Quyết định | Trạng thái | Người / ngày / nguồn |
| :--- | :--- | :--- |
| QA sign-off | QA trả verdict `Ready for Closure`; **không tự ký** | `sdlc-qa`, 2026-12-15, `TR-S13-001` 2.1 |
| PM DoD | **Đạt / PASS** — đối soát bảng §2, 0 Critical/High mở | `sdlc-pm`, 2026-12-15, biên bản này |
| Customer acceptance | **Ghi nhận từ chỉ thị trực tiếp của Chủ dự án trong phiên chính 2026-12-15** — yêu cầu "hoàn thành sprint 13 và tạo PR lên Github" và lệnh tiếp nối yêu cầu đóng sau khi hết blocker; PM không tự ký thay khách hàng | Chủ dự án / 2026-12-15 (điều phối viên chuyển tiếp) |
| Sprint closure | **CLOSED 2026-12-15** | `sdlc-pm`, nguồn nêu trên; carry-over có owner/đích tại §3 |

> Phân biệt rõ: QA verdict ≠ chữ ký QA độc lập; PM DoD ≠ nghiệm thu khách hàng. Nguồn nghiệm thu ở đây là chỉ thị trực tiếp của Chủ dự án, không phải suy từ checkbox hay tự ký.

---

## 5. Retrospective

- Điểm tốt: gate `CONF` APPROVED được tận dụng đúng, không xin lại scope; thiết kế 05–06 truy vết 23/23 AC; phân rã P0/P1/P2 sớm; 4 bug sản phẩm và 2 defect UI được phát hiện bằng test/đo thật thay vì giả lập; QA giữ lại mọi lần Fail/Blocked trong cùng TR canonical; môi trường QA tách biệt giúp browser chạy thật.
- Vấn đề: baseline working tree thay đổi trong lúc QA (BUG-341, sau đó BUG-342..347) cần PM freeze; CSDL dùng chung `openerp_dev` có lịch sử Flyway lệch; build UI/backend ghi cùng `META-INF/resources/i18n` gây mất khóa (đã hợp nhất); dictionary host đè dictionary plugin (đã có `InventoryI18nService`); thiết kế DES-API §8 mâu thuẫn `chk_ledger_qty_nonzero` (đã có ADR-S13-004).
- Hành động/carry-over: C1–C3 giao Core/shared; P1/P2 giao PM theo reading guide §6; đưa test `/stock-card` thường trực vào suite thay smoke tạm; mở rộng script browser để bấm Context Menu thật và đo F5/Back/Forward, navigate warehouse-screen; chuyển enum domain lên `@shared` khi làm Mobile.

## 6. Lịch sử phiên bản

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-15 | Draft — Not Ready for Closure; browser Blocked, TR 1.1 | `TR-S13-001` 1.1 |
| 1.0 | 2026-12-15 | **CLOSED** sau hết blocker: TR 2.1, 21 test PASS, dual-mode Pass, 0 Critical/High, carry-over có owner | `TR-S13-001` 2.1; chỉ thị Chủ dự án 2026-12-15 |
