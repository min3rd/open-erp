# Quy trình SDLC và điều kiện chuyển bước

Có 9 bước nghiệp vụ `01–09`; `00` là bản đồ đọc/điều phối. Đọc cùng [phối hợp agent](agent_collaboration.md) và [chuẩn tài liệu](documentation_standards.md).

## 1. Phạm vi và nguồn quyết định

- Tính năng mới phải có phân tích, khách hàng xác nhận scope/AC và thiết kế trước code. Xác nhận qua chat hợp lệ nếu lưu người, thời điểm, nội dung/nguồn và phiên bản được duyệt vào CONF; agent không ký thay khách hàng.
- Review, sửa link, chuẩn hóa docs/quy trình theo yêu cầu không cần mở gate sản phẩm. Sửa lỗi trong scope đã duyệt dùng gate hiện có. Đổi scope/AC/hành vi cam kết phải xác nhận phần thay đổi.
- Nguồn chính: scope tại `04_confirmation/`; contract tại `06_designs/`; trạng thái công việc tại file item; QA tại TR canonical duy nhất có bằng chứng; closure tại `09_review/`. Reading guide/task board tổng hợp bằng link, không tạo quyết định mới.
- Mâu thuẫn nguồn: ghi xung đột, tìm bằng chứng gốc, làm phần độc lập. File mới sửa hoặc checkbox không tự chứng minh approval.

## 2. Sprint-Pack và Definition of Ready

Mỗi sprint tại `docs/sprints/sprint_XX_<slug>/`. Tài liệu sprint nằm trong pack; kiến trúc/hướng dẫn dùng chung đặt toàn cục, dẫn về sprint nguồn.

| Bước | Đầu ra | Owner | Điều kiện nhận việc |
| :--- | :--- | :--- | :--- |
| 00 | Reading guide, sprint plan | PM + BA | Mục tiêu, thứ tự đọc, owner, trạng thái, danh mục ID |
| 01 | 01_raw_notes/ | BA | Nguồn yêu cầu, tách lời khách hàng và diễn giải |
| 02 | 02_analysis/ | BA | Stories, scope, rules, câu hỏi/giả định |
| 03 | 03_benchmarks/ | BA | Nguồn, bài học áp dụng, lý do |
| 04 | 04_confirmation/ | BA + khách hàng | Scope/AC/Desktop-Mobile được duyệt có nguồn |
| 05 | 05_solutions/ | Architect | Phương án, trade-off, quyết định, dependency |
| 06 | 06_designs/ (architecture/DB/API/UI) | Architect | Contract, tenant/security, lỗi, migration, truy vết AC đủ code; review kỹ thuật có kết quả |
| 07 | 07_items/, code | Developer | File item riêng, dependency, input và write scope; đủ bước 04–06 trước code |
| 08 | 08_testing/ | QA | Baseline, môi trường/dữ liệu/cách tái hiện; một TR canonical cập nhật version, test theo luồng, ảnh nhúng đủ; có dev handoff |
| 09 | 09_review/ | PM | QA có bằng chứng, guides liên quan đủ, DoD đối soát |

- Với thay đổi UI/web hoặc tích hợp API, AC/DES phải nêu tiêu chí phi chức năng đo được ngay từ đầu (không để QA phát hiện muộn): chính sách static cache/cache-bust và cách verify served==local; 1 `<h1>`/màn, copy nghiệp vụ, component shared; metric căn chỉnh filter/form (32±1px desktop, ≥40px mobile), footer/scroll reachability; context continuity (tenant+user, URL-first, alias route); URL state + stable ID; JSON naming API↔UI; enum filter 200/400; viewport mobile 390×844/rail 840px/low; ma trận 10 module + core settings khi chạm shared. Chi tiết: [ui_ux_standards.md](ui_ux_standards.md) §7.3/§9–§13, [api_standards.md](api_standards.md) §6, [agent_ba.md](agent_ba.md) §5, [agent_architect.md](agent_architect.md) §2.9.

Thay đổi chỉ có tài liệu kiểm tra phần liên quan; ghi N/A có lý do cho phần không áp dụng. Không tạo ERD/API hoặc browser result giả cho thay đổi chính sách.

## 3. Item và trạng thái

Mọi task/bug/feature/refactor quản lý độc lập có file trong `07_items/`. FEAT link task con; không dùng mã TASK chỉ trong checkbox rồi tính như file item Done. Task inline lịch sử giữ dấu vết; việc còn mở phải tách file trước phân công mới.

| Trạng thái | Ý nghĩa/quyền chuyển |
| :--- | :--- |
| To Do | Có scope/owner, chưa bắt đầu |
| In Progress | Owner đang làm |
| In Review / Testing | Owner bàn giao triển khai/bằng chứng, chờ reviewer/QA |
| Done | Reviewer/QA xác nhận tiêu chí bằng bằng chứng; docs dùng document review |
| Deferred | Chỉ Medium/Low; có lý do, đích backlog/sprint, owner nhận |
| Blocked | Blocker, người xử lý, điều kiện tiếp tục; không tính Done |

Resolved/Fixed/In Review/Testing trong tài liệu cũ không tự quy đổi thành Done; đối chiếu QA từng item. Mỗi item một severity hiện hành; tách phần scope khác mức độ, lưu lịch sử khi đổi severity. Critical: tê liệt/mất dữ liệu/rò rỉ nghiêm trọng. High: chức năng quan trọng sai/bị chặn không workaround. Medium: ảnh hưởng một phần có workaround hoặc cải tiến. Low: lỗi nhỏ. Thứ tự ưu tiên thực hiện ghi riêng nếu cần.

Trước review/closure phải quét toàn bộ item file: mỗi file có severity và trạng thái hiện hành, không có giá trị rỗng/`****`/mất severity; trạng thái cũ (`In Review`, `Testing`, `To Do`, `Blocked`) phải đối soát theo nguồn TR/REV/code và ghi chú reconciliation có nguồn, giữ lịch sử (không xoá/viết lại). Item lịch sử đã có kết luận không được để mất severity khi chuẩn hóa.

### 3.1. Đồng bộ Ticket hai chiều với GitHub Issues qua GitHub CLI (`gh`)

Mọi ticket/item (`FEAT-<n>`, `TASK-<n>`, `BUG-<n>`, `REFACTOR-<n>`) trong `07_items/` bắt buộc phải được **tạo và cập nhật đồng bộ trên GitHub Issues thông qua GitHub CLI (`gh`)**:

- **Tạo song song khi mở ticket:** ngay khi tạo file `07_items/<ID>_<slug>.md`, agent phụ trách tạo GitHub Issue tương ứng bằng `gh issue create --title "[<ID>] <tiêu đề ngắn>" --body-file <file_utf8> --label "<type>,<severity>,<sprint>"` (bỏ label chưa tồn tại hoặc tạo trước nếu có quyền) và ghi trường `GitHub Issue: #<number> (<URL>)` vào bảng metadata của file item.
- **Cập nhật đồng bộ theo vòng đời:**
  - Khi chuyển trạng thái (`In Progress`, `In Review / Testing`, `Blocked`, `Deferred`), đổi severity, cập nhật baseline/PR link hoặc kết quả QA retest: cập nhật `gh issue edit <number>` (label/title/body) và thêm nhận xét tiến độ bằng `gh issue comment <number> --body-file <file_utf8>`.
  - Chỉ chạy `gh issue close <number> --comment "..."` khi ticket thực sự đạt **`Done`** (đã có xác nhận bằng chứng của QA/Reviewer — cấm Developer tự close khi mới `Fixed`/`Resolved`/`In Review`).
  - Khi QA retest `Fail` hoặc phát sinh hồi quy: chạy `gh issue reopen <number> --comment "..."`.
- **Quy ước kỹ thuật & bảo mật:**
  - Tiêu đề Issue bắt buộc mở đầu bằng `[<ID>] ` (ví dụ `[TASK-820] ...`, `[BUG-832] ...`).
  - Trên Windows PowerShell, ưu tiên `--body-file` mã hóa UTF-8 để giữ nguyên dấu tiếng Việt; nếu `gh` chưa nằm trong `PATH`, kiểm tra đường dẫn chuẩn `C:\Program Files\GitHub CLI\gh.exe`.
  - Cấm đưa JWT/token/mật khẩu/bí mật/PII vào tiêu đề, nội dung hoặc comment Issue. Trong PR body dùng `Refs #<number>`; chỉ dùng `Closes #<number>` khi PR đáp ứng DoD hoàn chỉnh.
- **Xử lý khi chưa xác thực `gh` hoặc mất mạng (`Fail-Visible`):** chạy `gh auth status` trước khi đồng bộ; nếu chưa đăng nhập (`gh auth login`) hoặc bị chặn mạng, **cấm bỏ qua im lặng hay bịa số Issue** — ghi rõ `Pending Sync (<lý do>)` tại trường `GitHub Issue` của file item và báo người dùng đồng bộ sau.

## 4. DoD và closure

PM chỉ ghi Closed sau khi có bằng chứng cho mọi điều kiện:

- Không có Critical/High khác Done, kể cả Blocked/Deferred trái quy tắc/task con cam kết.
- Một TR canonical duy nhất trong `08_testing/`: giữ nguyên ID qua các lần chạy, version/lịch sử cập nhật, test theo luồng nghiệp vụ end-to-end và toàn bộ ảnh nghiệm thu được nhúng trong TR; không có report thứ hai.
- AC cam kết đã QA Pass: backend tests/suite yêu cầu trên PostgreSQL/Redis thật; Desktop và Ionic emulation cho UI. Build/static review không thay browser QA.
- Not Run/Blocked/thiếu ảnh-log/baseline chưa rõ không đánh Pass. N/A có lý do/reviewer, không bỏ kiểm tra bắt buộc.
- Medium/Low còn lại có lý do, owner, đích cụ thể. Chưa có sprint tiếp: bảng backlog tại review sprint nguồn; không chỉ ghi “để sprint sau”.
- User guide có ảnh, deployment/developer guides liên quan đồng bộ; link/truy vết đủ.
- Review ghi số item thực tế, QA nguồn, quyết định PM và xác nhận khách hàng riêng biệt.
- Đối soát toàn bộ item (kể cả lịch sử) trước khi ghi review/closure: đủ severity + trạng thái hiện hành, không còn trạng thái cũ trái nguồn, không `****`/rỗng; reconciliation dẫn nguồn TR/REV/code và giữ lịch sử. Review phải ghi số item thực tế.
- Bằng chứng QA mới cho từng build/lượt: không tái sử dụng ảnh/file cũ, cross-dir md5 overlap 0 (trừ deviation được ghi rõ), nhúng đủ ảnh vào TR canonical; trước browser QA đối chiếu bundle served == local dist (md5/token/10 module `main.js`) và kiểm cả fresh + warm/persistent + old-cache; Not Run/Blocked không Pass.
- `Ready for Closure` ≠ `Closed`: chỉ ghi `Closed` sau Owner/customer acceptance (ghi nguồn/ngày/nguyên văn, tách PM DoD/Owner/reviewer độc lập); PR phải được merge/verify vào đích hoặc ghi rõ trạng thái pending — PM không tự merge/force-push nếu chưa có chỉ thị; verify remote==local, working tree sạch.

PM đủ DoD dùng Ready for Closure; Closed sau xác nhận nghiệm thu khách hàng theo checklist sprint và xác nhận PR merge/trạng thái merge. Lịch sử ghi đóng nhưng thiếu xác nhận phải nêu khác biệt, không hồi tố chữ ký/tự mở hoặc đóng lại. Bug mới từ sprint đã đóng theo dõi trong sprint hiện hành, dẫn sprint nguồn.

## 5. Sprint 13 Lessons Learned — Recurring Defect Prevention (2026-12-22)

> Nguồn: Owner-directed 2026-12-22 — *"để tránh các lỗi đã gặp ở sprint 13 thì thêm vào rule cho các agent tránh và tạo PR đi nhé"*. Áp dụng từ 2026-12-22 cho mọi sprint/agent; đây là cập nhật quy trình sau đóng Sprint 13 (không mở lại Sprint 13). Chi tiết đo được tại [ui_ux_standards.md](ui_ux_standards.md) §7.2–§13, [api_standards.md](api_standards.md) §6, [agent_developer.md](agent_developer.md), [agent_qa.md](agent_qa.md) §2.5–§2.6, [agent_pm.md](agent_pm.md) §2–§3.

1. **Static cache & deploy (BUG-789):** `index.html` + SPA fallback/deep link `no-cache`; root hash `immutable`; `/modules/**` + asset không hash `no-cache`; `styles.css?v=<build-token>`; rebuild/redeploy đúng container; verify served `index.html`/token/module md5 == local + header thật; QA test fresh + warm/persistent + old-cache.
2. **Screen header & copy (BUG-790/791):** 1 `<h1>`/màn; không lặp title/subtitle/section-bar/breadcrumb/workspace-label; info/tooltip chỉ nghiệp vụ, cấm lộ kiến trúc/rule lập trình/route/permission key/UUID/XML; copy vi/en parity.
3. **Filter/form/table/scroll (BUG-781/783/792..802):** dùng `@shared` (`page-header`, `filter-toolbar`, `form-*`, `input-group`, `info-tooltip`); desktop 32±1px, mobile ≥40px; input-group cùng hàng; footer phụ→chính không che field cuối; mobile filter gọn (`?filters=1`, bảng ≥200px); drawer mobile trọn viewport; footer bảng trọn trái–phải; header actions không mất khi refactor; Scroll Reachability (không `overflow-hidden` cắt nội dung).
4. **Context Continuity & Minimal Actions (FEAT-87, BUG-803..809):** key `openerp.ctx.v1.<module>.<tenantId>.<userId>`, envelope rõ, whitelist, ≤2048 byte, không dữ liệu nhạy cảm; URL-first replace; validate quyền/tồn tại, fallback retry 1 lần, chip + clear, prefill form, continue-create/quick actions, giữ filter/sort/page; entry alias (`/apps/<key>`, `/apps/<key>/`, `/apps/<key>/home`, `/settings/apps/<key>`, trailing slash) hydrate replace, 1 request, Back đúng.
5. **Route-driven state & Stable ID (BUG-799/800):** tab/filter/search/pagination/drawer/stepper/master-detail đồng bộ URL trên 10 module + core settings (kể cả Employee/Workflow/Form/Organization); mọi phần tử tương tác có ID ổn định ASCII kebab duy nhất, kể cả tab/field trong drawer; không phá ID khi refactor.
6. **API↔UI contract & backend robustness (BUG-795/797/806):** DTO JSON `@JsonProperty` snake_case khớp model UI; mọi list/detail endpoint kể cả subresource (`documents`) có integration test PostgreSQL/Redis thật dữ liệu seeded, 200/4xx đúng khuôn mẫu không 500; enum/filter two-way valid 200/invalid 400; UI contract với dữ liệu thật.
7. **QA/evidence/regression:** trước test đối chiếu bundle served == local; evidence mới 100% mỗi build, cross-dir md5 overlap 0, nhúng đủ TR canonical; không Pass Not Run/Blocked; đo bounding box/DOM/network thật; regression bug đã Verified khi chạm shared/Router/context/module host/API/CSS/i18n; matrix 10 module + core settings khi chạm shared.
8. **Closure/PM/delivery:** Ready for Closure ≠ Closed; chỉ Closed sau Owner/customer acceptance + xác nhận PR merge/trạng thái merge; đối soát item lịch sử (không stale status/mất severity); rollover chỉ Medium/Low có owner/đích; cập nhật PR title/body, verify remote==local/working tree sạch, không tự merge/force-push; phiên bị ngắt phải ghi trạng thái/file/lệnh/việc tiếp.
