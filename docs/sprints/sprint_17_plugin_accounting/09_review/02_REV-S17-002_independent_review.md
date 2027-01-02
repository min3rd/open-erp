# Báo Cáo Đánh Giá Độc Lập — Sprint 17 (`accounting`, Module #13 In-Process)

| Thuộc tính | Giá trị |
| :--- | :--- |
| ID | `REV-S17-002` |
| Phiên bản | `2.0` (Round 2: đánh giá tích hợp 11 module, Office WebApp direct preview, UI nâng cấp & re-verification PASS) |
| Ngày | `2027-01-02` |
| Người thực hiện | Subagent `research` độc lập (`f0a3d3dd-1e5a-44d1-9154-874236adbc2a` Round 1 · `9035f829-4d4f-4f8e-b62c-f5672fbb8caf` Round 2) |
| Phạm vi | Flyway `V12.18.0`/`V12.19.0`/`V12.20.0`, `plugins/accounting/**`, cross-module `api/` (`document-template`, `workflow`, `crm`, `purchasing`, `in-app-notification`), `auth-header.interceptor.ts`, `plugins/accounting/web/**`, 13 locales (`348` keys), tests & QA evidence `r2` |
| Kết luận cuối | **PASS (`Critical: 0` \| `High: 0` \| `Medium: 3` \| `Low: 5`)** — toàn bộ `1 Critical + 9 High` (Round 1) và `2 High` + lỗi watermark `"NONE"` (Round 2) đã được khắc phục và kiểm chứng trên Docker SME + PostgreSQL 16 + Redis 7 thật |

---

## 1. Round 1 (v1.1) — Tóm Tắt Khắc Phục `1 Critical + 9 High`

Toàn bộ `1 Critical` (`V12.20.0` gia cố `SECURITY DEFINER fn_acc_delete_demo_append_only`) và `9 High` (Storno GL, state transition guards, `HARD_LOCKED -> OPEN` 4 mắt, opening/upgrade `AccJournalLines`, AR/AP offset lock/GL, CSV formula guard, GL `postedLines` + `closePeriod911`, fail-closed `docEmailApi`/`docOutputApi`, non-plugged `B01`/`B03`) đã được sửa và kiểm chứng (`AccountingIntegrationTest` **4/4 PASS**). Chi tiết lịch sử xem commit trước của file này.

---

## 2. Round 2 (v2.0) — Phát Hiện & Kết Quả Re-Verification Độc Lập (`9035f829-4d4f-4f8e-b62c-f5672fbb8caf`)

| # | Mức độ | Vị trí | Mô tả phát hiện | Trạng thái khắc phục |
| :---: | :---: | :--- | :--- | :--- |
| R2-1 | **High** | `accounting-doc-output-drawer.component.ts:146-163` | Nút tải chứng từ PDF/DOCX/XLSX gây `401` khi mở URL trực tiếp không mang header JWT. | **FIXED & VERIFIED** — chuyển sang `this.http.get(abs, { responseType: 'blob' })` + `URL.createObjectURL(blob)` (revoke sau 5s) + `extractApiError`. Live QA: `doc.download_button_http_200` (`status=200`). |
| R2-2 | **High** | `AccountingOutboxEventHandler.java:89-135` | Rollback transaction chung khi lỗi DB làm mất luôn bản ghi `acc_inbox_events` trạng thái `FAILED`. | **FIXED & VERIFIED** — tách 3 block `QuarkusTransaction.requiringNew()` bên trong `TenantContextBridge.withTenant(tenantId, ...)`. Ngoại lệ DB chỉ rollback bước nghiệp vụ; bước 3 lưu bền vững `status = "FAILED"` + `errorCode`. |
| R2-3 | **Visual Bug** | `PdfLayoutEngine.java:518`, `DocumentRenderService.java:84`, `AccountingStarterPackService.java:744,749,826` | Chuỗi `"NONE"` từ `OutputService.watermarkFor` bị vẽ chéo lên PDF sạch; `amount_formatted` chưa có dấu phẩy hàng nghìn. | **FIXED & VERIFIED** — bỏ vẽ watermark khi `"NONE".equalsIgnoreCase(watermark.trim())`; thêm `formatPlainMoney` (`%,.0f`). Kiểm chứng trực quan `s17_v2_office_preview_pdf.png` (`DEMO-PC-001.pdf`): **0 watermark `"NONE"`**, hiển thị `12,500,000 VND`. |
| R2-4 | **Medium** | `AccountingLookupService.syncOpenItemsFromSources()`, `AccountingExportResource` | Nguy cơ cắt im lặng trang 1 khi đồng bộ AR/AP hoặc xuất CSV. | **PARTIALLY FIXED** — đã bổ sung vòng lặp `while (true)` phân trang trọn vẹn tại `syncOpenItemsFromSources`, `exportAgingCsv`, `exportVatCsv`. *(Follow-up: các lookup phụ `size=50/100/500`.)* |
| R2-5 | **Medium** | `AccountingSetupAndTreasuryService.java:505`, `AccountingStarterPackService.java:716` | Catch nuốt exception im lặng. | **PARTIALLY FIXED** — đã thay bằng `LOG.warnf(...)` tại luồng workflow `openInstance` và history URL signing. *(Follow-up: 4 dòng `catch (RuntimeException ignored)` ở `bootstrapDefaults`/`seedDemoData`.)* |
| R2-6 | **Medium** | `AccountingNotificationEventHandler.java:61-70` | Thiếu guard fail-closed khi lệch `tenantId`. | **FIXED & VERIFIED** — trả về ngay + `LOG.warnf` khi `context.tenantId() != null && !current.equals(tenantId)`. |
| R2-7 | **Low** | `src/frontend/shared/services/auth-header.interceptor.ts:47` | Guard `X-Session-Id` khi caller đã tự truyền auth header. | **FIXED & VERIFIED** — bổ sung `!callerProvidedAuth`. |
| R2-8 | **Low** | `accounting-home.component.html`, `accounting-data-view.component.html` | Thiếu stable `#id` cho 4 nút queue ở Home và checkbox ẩn/hiện cột DataView. | **FIXED & VERIFIED** — thêm `accounting-home-q-{requests,bank,advances,fs}` và `[id]="'accounting-' + screen().key + '-col-chk-' + col.key"`. |

---

## 3. Backlog Follow-Up (Không Chặn Release — `0 Critical / 0 High`)

- **Medium (3):**
  1. Mở rộng phân trang trọn vẹn cho các lookup phụ (`size=50/100/500`) tại `AccountingLookupService` / `AccountingTemplateBootstrapApiImpl` và đẩy lọc/cắt trang xuống DB tại `CrmAccountingLookupApiImpl` / `PurchasingAccountingLookupApiImpl`.
  2. Thay 4 dòng `catch (RuntimeException ignored) {}` còn lại tại `AccountingStarterPackService.java:312,316,542,545` bằng `LOG.warnf`.
  3. Bổ sung dữ liệu seed CRM SO / Purchasing bill & catalog currency trong bộ QA regression kế tiếp để kiểm chứng `arap.sync_sources` khác `0/0` và `lookups.catalog_currency > 0`.
- **Low (5):**
  1. Dọn một số nhãn tĩnh nhỏ còn sót trong template HTML (`accounting-home`, `accounting-gl-fs-panel`, `accounting-treasury-ops-panel`).
  2. Tránh ghi trạng thái `EXPORTED` trên request `GET /exports/payment-runs/{id}/bank.csv` (chuyển sang `POST` action rõ ràng).
  3. Bỏ fallback `UUID.randomUUID()` / `makerUserId = 0` trong `AccountingOutboxEventHandler`.
  4. Bắt xung đột unique khi double-sync đồng thời trong `syncOpenItemsFromSources`.
  5. Dọn helper `triggerDownload()` không dùng trong `accounting-office-helper.ts` và rà soát extra persistence units.

---

## 4. Điểm Mạnh Đã Xác Minh
- **50/50** bảng `acc_*` bật `ENABLE + FORCE RLS`, policy tenant fail-closed, `V12.20.0` gia cố hàm `SECURITY DEFINER`.
- **Ranh giới liên module sạch 100%:** `ModuleBoundaryArchitectureTest` **6/6 PASS**, `ModuleRegistryTest` **6/6 PASS**, **7** JAX-RS resources accounting, allowlist CDI `api/` sạch.
- **Tích hợp thật & Office WebApp:** xem trực tiếp PDF (`DEMO-PC-001.pdf`, 0 watermark `"NONE"`) và CSV (`trial-balance.csv`, Univer Excel grid) ngay trong `/settings/apps/office-webapp`, authenticated download HTTP `200`, `workflow_instance_id` thật, notification bell badge `1`.
- **Frontend sạch:** `spec=0`, `emoji=0`, `badIcons=[]`, `i18nErr=0`, `hostErr=0`, `348` keys × **13/13** ngôn ngữ bản ngữ, Browser QA v2 **15/15 PASS** (`0` console/page/bad-API errors).
