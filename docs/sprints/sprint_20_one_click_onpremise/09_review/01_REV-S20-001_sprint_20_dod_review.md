# REV-S20-001 — Review và quyết định đóng Sprint 20 (One-click On-Premise)

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / trạng thái / phiên bản | REV-S20-001 / Sprint 20 / **NOT READY FOR CLOSURE — In Review** / 1.1 |
| Cập nhật / owner / reviewer | 2026-12-08 / `sdlc-pm` / Chưa review độc lập |
| Input / đọc trước / đọc tiếp | `CONF-S20-001` 1.1; `TP-S20-001` 1.1; `TR-S20-001` 1.1; `ADR/DES` 1.1; items `FEAT-65…70`, `TASK-584…595`, `BUG-311…323` / [TR-S20-001](../08_testing/02_TR-S20-001_sprint_20_qa.md) / retest trong cùng TR; backlog tại mục 3 |

## 1. Mục tiêu và kết quả

Sprint 20 nhằm bàn giao gói on-premise một lệnh cho một công ty, plugin in-process trong một backend runner, `SINGLE_COMPANY`, backup/restore/upgrade và tài liệu vận hành, đồng thời giữ SaaS multi-tenant.

Kết quả sau D1 + D2 + QA retest 1.1: **chưa đạt**. QA canonical `TR-S20-001` **1.1** vẫn **FAIL**, **QA sign-off withheld**; **0/12 AC Pass** (4 Fail, 6 Blocked, 2 Not Run). D2 đã sửa đúng **8/9 bug cũ** (`BUG-311/312/313/314/315/317/318/319` → Done QA), nhưng còn **`BUG-316` High In Review** và **2 High mới** (`BUG-320`, `BUG-321`) + 1 Medium (`BUG-322`) + 1 Low (`BUG-323`). Các AC nền tảng VM/air-gap/HTTPS/upgrade/browser vẫn `Blocked/Not Run`.

## 2. DoD có bằng chứng

| Điều kiện | Số/kết quả thực tế | Bằng chứng/baseline | Đánh giá |
| :--- | :--- | :--- | :--- |
| Critical chưa Done | **0 mở** — `BUG-311`/`BUG-314` đã `Done (QA)` sau retest 1.1 | TR 1.1 §1, §6; bug files | **Đạt** |
| High chưa Done (kể cả task con) | **3 mở**: `BUG-316` In Review (auto-bootstrap bị chặn bởi BUG-320), `BUG-320` Open (password policy first-run), `BUG-321` Open (4/9 plugin `NOT_INSTALLED`, install 500) | TR 1.1 §1, §6; BUG-316/320/321 | **Fail** |
| Medium/Low | `BUG-322` Medium, `BUG-323` Low — chưa Done | TR 1.1 §6 | Còn mở, có owner/đích |
| Backend tests PostgreSQL/Redis thật | Targeted 14/14 Pass (D2) + QA retest độc lập; full suite chưa chạy | TR 1.1 §4; `logs/s20qa2/` | **Partial** |
| Browser Web Desktop / Mobile Ionic | **Blocked/Not Run** — không có browser automation/VM; không ảnh nghiệm thu | TR 1.1 §7 | **Fail/Blocked** |
| Một TR canonical, version hiện hành, ảnh luồng nhúng đủ | Đúng **một** `TR-S20-001` **1.1**, giữ lịch sử 1.0; **không ảnh** vì không flow UI Pass | `08_testing/02_TR-S20-001_sprint_20_qa.md` | TR canonical **Đạt**; ảnh **N/A có lý do** |
| AC coverage, guides có ảnh, docs/link | 0/12 AC Pass; deployment/operator/developer guide có; user guide first-run **thiếu ảnh**; `check-docs` exit 0 | TR 1.1 §2, §7 | **Fail** |
| Medium/Low chuyển tiếp có owner/đích | `BUG-322` Medium, `BUG-323` Low — owner Developer, đích retest Sprint 20 | TR 1.1 §6 | Có owner/đích |

**Kết luận DoD:** không đủ điều kiện. PM **không** chuyển Ready for Closure.

## 3. Backlog chuyển tiếp (giữ nguyên ID)

| ID/link nguồn | Severity | Lý do | Owner nhận | Đích cụ thể | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- |
| [BUG-316](../07_items/BUG-316_single_company_not_enforced.md) | High | Enforcement/API Pass nhưng auto-bootstrap bị chặn bởi BUG-320; audit pre-first-run thiếu (BUG-323) | `sdlc-developer` | Retest `TR-S20-001` 1.2 | In Review |
| [BUG-320](../07_items/BUG-320_onprem_installer_admin_password_policy.md) | High | Mật khẩu admin `base64url` có thể thiếu ký tự đặc biệt → first-run fail; DB còn tenant SYSTEM, 0 user | `sdlc-developer` | Retest `TR-S20-001` 1.2 | Open |
| [BUG-321](../07_items/BUG-321_onprem_optional_plugins_install_migration_permission.md) | High | 4/9 plugin trong bundle ở `NOT_INSTALLED`; install 500 do `permission denied` schema tenant; retry no-op | `sdlc-developer` | Retest `TR-S20-001` 1.2 | Open |
| [BUG-322](../07_items/BUG-322_onprem_preflight_missing_checks.md) | Medium | Preflight thiếu disk/port/clock/DNS | `sdlc-developer` | Retest `TR-S20-001` 1.2 | Open |
| [BUG-323](../07_items/BUG-323_onprem_prefirstrun_denial_not_audited.md) | Low | Denial trước first-run không audit | `sdlc-developer` | Retest `TR-S20-001` 1.2 | Open |
| `TASK-587`, `TASK-594` | High | HTTPS/domain và upgrade N-1→N/rollback phụ thuộc VM/domain | `sdlc-developer` + QA | Sprint 20 (tiếp) | Blocked — Not Run |
| AC-S20-03/08/09/10/11/12 phần VM/air-gap/browser/SaaS | — | Thiếu môi trường Linux 16 GiB, air-gap, domain/HTTPS, browser automation | QA + PM xin môi trường | Sprint 20 (tiếp) | Blocked/Not Run |

Không mục Critical/High nào được `Deferred`. Không tái sử dụng ID; retest cập nhật cùng `TR-S20-001`.

## 4. Quyết định và xác nhận

| Quyết định | Trạng thái | Người/ngày/nguồn |
| :--- | :--- | :--- |
| Scope approval | Approved 1.1 | Người dùng phiên chính, 2026-12-07; `CONF-S20-001` 1.1 |
| Design ready | Ready for implementation (conditional) | PM, 2026-12-07; ADR/DES 1.1; B-02 Not Run, B-06 reviewer Pending |
| QA sign-off | **Withheld — FAIL 1.1** | `sdlc-qa`, 2026-12-08; `TR-S20-001` 1.1 |
| PM DoD | **NOT MET** | PM, 2026-12-08; 3 High mở (BUG-316/320/321) |
| Customer acceptance | Pending | Chưa có; không thể nghiệm thu khi QA Fail |
| Sprint closure | **Not closed** | PM; chỉ xem xét sau retest Pass + nghiệm thu khách hàng |

## 5. Điểm tốt, vấn đề và hành động

**Điểm tốt có bằng chứng:** D2 sửa đúng 8/9 bug cũ, QA độc lập xác nhận `BUG-311` (không PEM/guard), `BUG-312/313/318` (không default secret, `*_FILE`, 14 secret, inspect sạch), `BUG-314` (glibc, Argon2 register/login 200, UID 10001), `BUG-315` (health 200, read UP), `BUG-317` (Bearer 200/401/plugin token 200), `BUG-319` (doctor 10.3.3, DB-ahead exit 60); restore DB tách Pass; offline bundle 383 MB verify/tamper/missing; docs + `check-docs` Pass; backend isolation 14/14 trên PostgreSQL/Redis thật; không H2.

**Vấn đề chính:**
1. `BUG-320`: installer sinh mật khẩu admin có thể không đạt policy → first-run fail, không đăng nhập được. Cần sinh mật khẩu đảm bảo policy + retry/repair idempotent.
2. `BUG-321`: 4/9 plugin trong bundle không cài được (500, permission schema tenant); retry no-op. Cần sửa role/grant/migration executor cho in-process, hoặc tạm chỉ bundle plugin đã chứng minh.
3. `BUG-316` chưa Done vì auto-bootstrap phụ thuộc BUG-320; audit pre-first-run (BUG-323).
4. Preflight thiếu disk/port/clock/DNS (BUG-322).
5. Chưa có VM Linux 8 vCPU/16 GiB, air-gap, HTTPS/domain, browser Desktop/Mobile, upgrade N-1→N, clean-VM restore, SaaS 9-plugin/2-tenant E2E, 25-session RAM.

**Hành động tiếp theo:** giao `sdlc-developer` D3 sửa `BUG-320`, `BUG-321`, hoàn tất `BUG-316`, `BUG-322`, `BUG-323`; QA retest trong **cùng `TR-S20-001`** lên 1.2; PM chỉ xem xét DoD khi 0 Critical/High và có bằng chứng VM/browser/guide; xin người dùng môi trường VM/air-gap/domain để đóng các AC `Blocked/Not Run`.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | Đối soát DoD sau `TR-S20-001` 1.0: QA FAIL, 0/12 AC Pass, 2 Critical + 6 High + 1 Medium mở; không đóng Sprint | PM |
| 1.1 | 2026-12-08 | Sau D2 + QA retest `TR-S20-001` **1.1**: 8/9 bug cũ Done (0 Critical mở), còn 3 High (`BUG-316` In Review, `BUG-320`, `BUG-321`), `BUG-322` Medium, `BUG-323` Low; AC 0 Pass/4 Fail/6 Blocked/2 Not Run; DoD vẫn **NOT MET**, Sprint **chưa đóng** | PM |
