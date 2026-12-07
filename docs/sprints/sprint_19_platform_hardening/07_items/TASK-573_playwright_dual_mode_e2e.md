# TASK-573: Playwright E2E song chế độ Desktop và Mobile 390×844 dựa trên `#id`

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `TASK-573` |
| **Thuộc Feature** | [FEAT-64](./FEAT-64_e2e_ci_observability.md) |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Test automation / E2E |
| **Mức độ** | `High` |
| **Trạng thái** | `Done (QA)` — TR-S19-001 1.3 PASS; harness 10/10 + catalog 2/2 + PDF 2/2 desktop/mobile; BUG-309/307 Resolved (2026-12-07) |
| **Tranche** | 3 |
| **Owner** | Developer Agent (QA tooling) khi mở khóa |
| **Reviewer** | QA/QC; Architect; PM |
| **Nguồn** | [FEAT-64](./FEAT-64_e2e_ci_observability.md); [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) |
| **Depends on** | `FEAT-64`; `REFACTOR-3` stable ID |
| **Blocks** | Hồi quy tự động khi plugin tăng |

## 1. Mục tiêu

Dựng harness Playwright chạy Desktop (>= 1280px) và Mobile (390×844) dựa trên `#id`, phục vụ hồi quy end-to-end; không thay thế browser QA thủ công của QA agent.

## 2. Phạm vi dự kiến

| Đường dẫn | Nội dung |
| :--- | :--- |
| `e2e/` hoặc `tests/e2e/` | Config Playwright, fixtures, Page Objects |
| `scripts/` | Lệnh chạy local/CI |
| `.github/workflows/` hoặc CI | Job E2E |
| `docs/08_developer_guides/` | Hướng dẫn chạy/viết test |

## 3. Tiêu chí hoàn thành

- [ ] Chạy được 2 project/viewport; assert bằng `#id`, không text/class.
- [ ] Có fixture đăng nhập/tenant/dữ liệu test; không dùng dữ liệu thật.
- [ ] Luồng chính chạy end-to-end; fail có screenshot/trace.
- [ ] Không viết `.spec.ts` Angular; đây là E2E hạ tầng.
- [ ] CI chạy ổn định, có retry hợp lý; thời gian trong ngưỡng.
- [ ] Tài liệu cập nhật; QA dùng được kết quả.

## 4. Kiểm chứng

- Chạy local 2 viewport; chạy CI; kiểm tra artifact khi fail.
- Ghi baseline/lệnh/kết quả; không che flaky bằng retry vô hạn.

## 5. Ghi chú

- Cần stable ID từ REFACTOR-3; nếu thiếu, ghi defect thay vì dùng selector text.
- Không đưa credential thật vào test.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | PM tạo task roadmap từ FEAT-64 | PM |
| 0.2 | 2026-12-07 | Harness 10/10 + real-app login 6/6 + catalog journey 2/2; BUG-309 Medium | PM/QA |
| 0.3 | 2026-12-07 | QA TR-S19-001 1.3: catalog E2E 2/2 idle (aria-sort/F5/Back/Forward), PDF E2E 2/2; BUG-307/309 Resolved; `Done (QA)` | QA/QC; `s19-tr13-qa-catalog-e2e-clean-20261207-0737.log`, `s19-tr13-qa-pdf-e2e-20261207-0735.log` |

## 7. Kết quả close-out 2026-12-07

- Harness dual-mode: `npm run test:runtime` **10/10 PASS** (2 project desktop 1440×900/mobile 390×844, 2 plugin, shared Angular runtime, Open Shadow DOM, CSS vars, Light DOM rollback, 0 console error, overflow 0).
- Real-app: `s19-real-app-e2e-20261207-0346.log` **6/6 PASS** login + authenticated shell; `s19-real-app-catalog-journey-20261207-0430.log` **2/2 PASS** catalog list/filter/sort URL/detail drawer via `#id`.
- Ảnh nghiệm thu nhúng trong TR 1.2: `evidence/assets/s19-g8-*.png` (login/list/drawer, desktop/mobile).
- `BUG-309` Medium đã được fix và QA retest TR 1.3: `aria-sort` ascending/descending, F5 giữ URL/state, Back/Forward đúng; catalog E2E 2/2 trên stack idle. `BUG-307` PDF cũng Resolved qua PDF E2E 2/2.
- Không viết `.spec.ts` Angular; test nằm trong `e2e/` (`*.e2e.ts`).
- Không tuyên bố CI production; mới chạy local/staging thật.
