# Báo Cáo Đánh Giá Độc Lập — Sprint 17 (`accounting`, Module #13 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | `REV-S17-002` |
| Phiên bản | `1.1` (đã khắc phục toàn bộ Critical/High & kiểm chứng lại) |
| Ngày | `2027-01-02` |
| Người thực hiện | Subagent `research` độc lập (`Independent Code & QA Reviewer`, conversation `f0a3d3dd-1e5a-44d1-9154-874236adbc2a`) |
| Phạm vi | Flyway `V12.18.0`/`V12.19.0`/`V12.20.0`, `plugins/accounting/**`, Core registry, `plugins/accounting/web/**`, 13 locales, `AccountingIntegrationTest`, `ModuleBoundaryArchitectureTest`, `ModuleRegistryTest` |
| Kết luận cuối | **PASS (0 Critical / 0 High mở)** — toàn bộ `1 Critical` + `9 High` đã được khắc phục và kiểm chứng trên PostgreSQL 16 + Redis 7 thật (`AccountingIntegrationTest` **4/4 PASS**, `ModuleBoundaryArchitectureTest` **6/6 PASS**, `ModuleRegistryTest` **6/6 PASS**); một số cải tiến Medium/Low UI ghi nhận backlog minh bạch |

---

## 1. Bảng Phát Hiện & Kết Quả Khắc Phục

| # | Mức độ | Vị trí | Mô tả phát hiện | Trạng thái khắc phục |
| :---: | :---: | :--- | :--- | :--- |
| 1 | **Critical** | `V12.18.0__accounting_module_schema.sql:1115–1141` | `fn_acc_delete_demo_append_only(p_tenant uuid)` (`SECURITY DEFINER`) đặt `app.current_tenant_id`/`app.tenant_id` theo tham số caller mà không kiểm tra `p_tenant = public.op_current_tenant()` và chưa `REVOKE ALL FROM PUBLIC`. | **FIXED & VERIFIED** — forward migration `V12.20.0__accounting_hardening.sql` (giữ nguyên checksum `V12.18.0`): kiểm tra `p_tenant IS DISTINCT FROM public.op_current_tenant()`, bỏ ghi đè GUC tenant, bọc reset `app.acc_demo_reset` trong `EXCEPTION`, `REVOKE ALL FROM PUBLIC`. Đã test chối cross-tenant trong `hardeningSecurityAndLifecycleInvariants()`. |
| 2 | **High** | `AccountingSetupAndTreasuryService.java:646` | `reverseVoucher` không tạo bút toán Storno GL khi `orig.journalEntryId != null`, thiếu `PESSIMISTIC_WRITE` và SoD check. | **FIXED & VERIFIED** — khóa `PESSIMISTIC_WRITE`, check SoD, tạo `AccJournalEntries` `REVERSAL` + đảo dòng `AccJournalLines` cân bằng, đánh dấu `origJe.status = 'REVERSED'`. |
| 3 | **High** | `AccountingSetupAndTreasuryService.java` | Thiếu guard trạng thái chuyển tiếp ở `decideAccount`, `submitPaymentRequest`, `decidePaymentRequest`, `decideVoucher`, `decideAdvance`, `disburseAdvance`, `settleClaim`. | **FIXED & VERIFIED** — bổ sung guard `409 INVALID_STATE` + khóa `PESSIMISTIC_WRITE` + period/liquidity check. Đã test double-approve voucher `409`. |
| 4 | **High** | `AccountingSetupAndTreasuryService.java:207,244` | `lockPeriod` cho phép chuyển trực tiếp `HARD_LOCKED -> OPEN`; `decideUnlock` bỏ qua SoD khi `unlockMakerUserId == null`. | **FIXED & VERIFIED** — cấm `HARD_LOCKED -> OPEN/SOFT_LOCKED` (`409 PERIOD_LOCKED`), bắt buộc có yêu cầu mở khóa pending trước `decideUnlock`. Đã test `HARD_LOCKED -> OPEN` `409`. |
| 5 | **High** | `AccountingSetupAndTreasuryService.java:311`, `AccountingStarterPackService.java:182` | `postOpeningBalance` và `upgradeMode` tạo `AccJournalEntries` `POSTED` nhưng thiếu `AccJournalLines`; thiếu `assertPeriodOpen` và guard chống chốt trùng. | **FIXED & VERIFIED** — sinh đủ `AccJournalLines` cân bằng cho cả opening balance và retroactive mode upgrade; thêm `assertPeriodOpen` + chặn chốt trùng `409`. Đã test `getTrialBalance` có dòng GL sau opening. |
| 6 | **High** | `AccountingBankAndArApService.java:151,266,301,333` | `quickCreateRuleMatch` thiếu guard `MATCHED`; `allocate` thiếu check `>=0` & lock `openItems`; `createOffset` thiếu check `AR`/`AP`; `decideOffset` thiếu guard `PENDING_APPROVAL`, lock, period check & GL entry. | **FIXED & VERIFIED** — bổ sung đầy đủ lock, validation `>0`/`>=0`, check `AR`/`AP`, `ar != ap`, period check, và bút toán GL `331`/`131`. |
| 7 | **High** | `AccountingBankAndArApService.java:399` | `exportPaymentRun` có nguy cơ CSV formula injection, cho phép export khi chưa duyệt và chưa cập nhật `EXPORTED`. | **FIXED & VERIFIED** — hàm `csvSafe(...)` RFC-4180 trung hòa `=+-@\t\r`, chỉ cho export khi `APPROVED`/`EXPORTED`, chuyển trạng thái `EXPORTED`. |
| 8 | **High** | `AccountingGlAssetVatClosingService.java` | `getTrialBalance`, `getPnl`, `postCostAllocation154` bỏ qua `periodKey` và tính cả bút toán chưa `POSTED`; `closePeriod911` đặt `CLOSED/8` không kiểm tra điều kiện; thiếu GL entries cho cost/depr/vat/provision/cit/close911. | **FIXED & VERIFIED** — `postedLines(tenantId, periodKey)` lọc `POSTED`/`REVERSED` + kỳ; `postSimpleGl(...)` sinh bút toán cân bằng cho mọi run; `closePeriod911` kiểm tra bước 1–7 pass trước khi đóng kỳ. |
| 9 | **High** | `AccountingStarterPackService.java:514–559` | `emailDocument` không gọi `docEmailApi` (fake `sent=true`); `renderDocument` nuốt exception và trả UUID giả (vi phạm fail-closed). | **FIXED & VERIFIED** — bỏ fallback UUID giả, trả `404` fail-closed khi provider không khả dụng, delegate thật sang `docEmailApi.get().send(...)`. |
| 10 | **High** | `AccountingFsAndIpoService.java:176,479` | `compareAudit` gán cứng `pre = 1_000_000_000`; `toDossierDto` gán bù `equity = totalAssets - ap` và `cfDiff = 0`. | **FIXED & VERIFIED** — xóa giá trị giả `1_000_000_000`, tính `B01`/`B02`/`B03` thật từ `getTrialBalance(periodKey)` để `balanceDiff`/`cfDiff` phản ánh trung thực. |
| 11 | **Medium** | `AccountingSetupAndTreasuryService.java`, `AccountingBankAndArApService.java` | Nối chuỗi JPQL cho `status`/`matchStatus`; bỏ qua `q` ở `listPaymentRequests`. | **FIXED** — chuyển sang bind parameter `?2`/`?3` và lọc `q`. |
| 12 | **Medium** | `V12.20.0__accounting_hardening.sql` | `acc_inbox_events` thiếu unique `(tenant_id, event_id)`. | **FIXED** — `uq_acc_inbox_tenant_event`. (Ghi nhận wiring subscriber outbox liên module là follow-up.) |
| 13 | **Medium** | `AccountingSetupAndTreasuryService.java:376` | RPT check chọn bản ghi đầu tiên thay vì khớp `req.partnerId()`. | **FIXED** — lọc đúng `partnerId` / tên đối tác. |
| 14 | **Medium** | `AccountingSetupAndTreasuryService.java:704` | `createTransfer` chưa sắp xếp thứ tự UUID khóa chống deadlock, thiếu `assertPeriodOpen`. | **FIXED** — sắp xếp UUID tăng dần trước `PESSIMISTIC_WRITE` + `assertPeriodOpen`. |
| 15 | **Medium** | `AccountingBankAndArApService.java:181` | `runFxRevaluation` thiếu check `rate > 0`, `assertPeriodOpen`, và GL entry. | **FIXED** — kiểm tra `rate > 0`, `assertPeriodOpen`, sinh bút toán `FX_REVAL` (`4131`). |
| 16 | **Medium** | `AccountingGlAssetVatClosingService.java` | `decideJournal`/`decidePostingRule` thiếu guard `PENDING_APPROVAL`; `postDepreciation` chưa trừ `salvageValue`. | **FIXED** — bổ sung guard + khấu hao trên `(originalCost - salvageValue)`. |
| 17 | **Medium** | `AccountingFsAndIpoService.java` | `approveDossier` thiếu SoD; `createAuditAdj` chưa kiểm tra `dossierId` thuộc tenant; `calculateEps` kẹp `shares` thành `1L`. | **FIXED** — `requireNotAuditor`, verify tenant `dossierId`, validate `weightedAvgShares > 0` (`400`). |
| 18 | **Medium** | `V12.20.0__accounting_hardening.sql` | Thiếu covering indexes và check `ar_item_id <> ap_item_id` trên `acc_ar_ap_offset_lines`. | **FIXED** — thêm 3 covering indexes và constraint `chk_acc_offset_diff_items`. |
| 19 | **Medium** | `AccountingStarterPackService.java:126,425` | `savePolicy` chưa validate range `citRateDefault`/ngưỡng/ISO currency; `resetDemoData` chưa xóa `acc_fiscal_periods` demo. | **FIXED** — validate đầy đủ và dọn demo `acc_fiscal_periods`. |
| 20 | **Medium** | `AccountingIntegrationTest.java` | Bổ sung test RLS chéo tenant, append-only trigger, cross-tenant `SECURITY DEFINER`, double-approve, `HARD_LOCKED -> OPEN`, opening balance GL lines. | **FIXED & VERIFIED** (`4/4 PASS` trên PG16 + Redis 7 thật). |
| 21–22 | **Medium** | `accounting-plugin-shell.component.ts`, `accounting-data-view.component.ts` | Custom fields payload, server-side search `q`, và nút sắp xếp thứ tự cột trực tiếp. | Follow-up backlog Sprint sau (không ảnh hưởng bảo mật/toàn vẹn dữ liệu). |
| 23 | **Low** | `AccountingSupport.java:127` | `genCode(prefix)` chỉ dùng 6 hex chars. | **FIXED** — tăng lên 12 hex chars. |
| 24–27 | **Low** | Nhiều file | N+1 mapper, `formatMoney` locale, label tiếng Việt trong DTO B01–B03, comment cũ "11 modules". | Follow-up backlog. |
| 28 | **Low** | `AccountingStarterPackService.java:474` | `getAudit` thiếu null check trên `entityType`. | **FIXED** — dùng `AccountingSupport.requireText`. |

---

## 2. Điểm Mạnh Đã Xác Minh
- 50/50 bảng `acc_*` bật `ENABLE + FORCE ROW LEVEL SECURITY`, policy tenant, least-privilege `openerp_app` trên 5 bảng append-only, `V12.20.0` gia cố hàm `SECURITY DEFINER`.
- Ranh giới liên module sạch 100% (`ModuleBoundaryArchitectureTest` **6/6 PASS**, `ModuleRegistryTest` **6/6 PASS**, 61 permission `accounting:*:*` khớp 1-1).
- Frontend: `0` `.spec.ts`, `0` emoji, `0` inline template, `0` native `fetch()`, 13/13 ngôn ngữ bản ngữ parity 100% (`248` keys/locale), RTL-safe logical CSS, stable `#id`s, Browser QA R2 **34/34 PASS**.
