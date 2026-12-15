# Thiết Kế UI — Quản Trị Connection/Credential Plugin (N/A)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | DES-UI-S21-001 / Design (UI) / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Draft (Proposed) — N/A có lý do; 0.9.1 chỉ metadata (F-08): giữ N/A, đồng bộ nhãn input; 0.9 reopen xác nhận rework entity/repository, zero-REST gRPC/Kafka, primary/replica fail-closed và phép thử scale-out đều không phát sinh UI; Design ready NOT READY** / 0.9.1 / 2026-12-14 |
| Owner / reviewer | `sdlc-architect` / `sdlc-pm` đối soát; reviewer kỹ thuật/UI **Pending re-check `REV-S21-003` 1.1**; Design ready **Pending** |
| Đầu vào | [CONF-S21-001](../../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4 AC-S21-16/17/18/19/20; [DES-API-S21-001](../api/01_DES-API-S21-001_plugin_connection_contract.md) 0.8 (bản trước reopen, giữ lịch sử; hiện hành 1.6); [DES-DB-S21-001](../db/01_DES-DB-S21-001_plugin_connection_schema_rls.md) 0.8 (trước reopen; hiện hành 0.14); [ADR-S21-002](../../05_solutions/03_ADR-S21-002_credential_migration_ownership.md) 0.8 (trước reopen; hiện hành 1.0); [REV-S21-001](../../09_review/01_REV-S21-001_independent_design_review.md) 1.3 + evidence M-06 `evidence_rev_1_2/02_m06_restore_drill_output.log` + evidence S-26 `06_designs/db/evidence_0_8/01_s26_audit_action.log`; [HANDOFF-S21-009](../../05_solutions/07_HANDOFF-S21-009_architect_0_8_s25_s26.md) 1.0; [HANDOFF-S21-004](../../05_solutions/05_HANDOFF-S21-004_architect_0_6_remediation.md) 1.2; [HANDOFF-S21-002](../../05_solutions/00_HANDOFF-S21-002_sdlc_architect_work_order.md) 1.9 (lịch sử); [ui_ux_standards.md](../../../../../.agents/rules/ui_ux_standards.md); baseline `develop` `86198b68` |
| Đọc trước / đọc tiếp | [DES-API-S21-001](../api/01_DES-API-S21-001_plugin_connection_contract.md) / [READ-S21-001](../../00_READING_GUIDE.md) |

> [!IMPORTANT]
> **N/A có lý do, không phải UI đã thiết kế.** Sprint 21 không phát sinh màn hình mới; AC-S21-16 chỉ áp dụng **nếu** PM/khách mở UI cấu hình/health. Q13/Q14 **không tạo UI**: backup/restore/health được vận hành qua API/CLI/control plane và health aggregate; không có màn hình backup/restore trong Sprint 21. Nếu PM mở UI sau, phải làm design riêng và tuân thủ đầy đủ UI/UX standards; không dùng tài liệu này để code UI.

> **Bản 0.9 (2026-12-14, reopen amendment):** chỉ thị người dùng đảo Q6/Q7 và yêu cầu bằng chứng scale-out ([RAW-S21-002](../../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1; [CONF-S21-001](../../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4 AC-S21-18/19/20). Công việc reopen là backend/hạ tầng: Entity/Repository, gRPC/Kafka thay REST data, routing primary/replica fail-closed, stateless/pool, phép thử tải. **Không màn hình/route/drawer/column/i18n ID mới**; phép thử scale-out chạy bằng CLI/metrics/log và nhúng evidence vào `TR-S21-001`, không có UI để chụp. AC-S21-16 vẫn **N/A**; nếu PM mở UI sau phải tạo DES-UI riêng (mục 4 giữ nguyên, kể cả inventory `#id` mẫu). Không tuyên bố QA Pass/Design ready.

> **Bản 0.9.1 (2026-12-14, F-08 metadata only):** chỉ gắn nhãn "bản trước reopen, giữ lịch sử" cho các input còn trỏ version tiền-reopen và cập nhật trạng thái chờ re-check `REV-S21-003`. **Không đổi nội dung N/A, màn hình, route, `#id`, i18n hay AC.** Không tuyên bố Design ready/QA Pass.

## 1. Kết luận

**Không có ảnh hưởng UI trong phạm vi Sprint 21.** Không tạo màn hình, route, drawer, component, i18n key hoặc inventory `id` mới. Các thay đổi là backend/hạ tầng: credential, role/schema/view, migration, protocol, dual-mode, backup/restore/health control plane.

## 2. Lý do

1. Q1–Q14 và AC-S21-01 đến AC-S21-17 là backend/hạ tầng; không có yêu cầu màn hình quản trị connection/credential/backup/restore/health.
2. AC-S21-16 ghi rõ chỉ áp dụng **nếu** có UI cấu hình/health; hiện chưa có yêu cầu. AC-S21-17 là QA E2E/TR, không phải UI.
3. Ops có thể dùng API/CLI tại [DES-API-S21-001](../api/01_DES-API-S21-001_plugin_connection_contract.md): issue/revoke/rotate/mode/status; backup run/proof; restore/drill; health. Không cần UI để đạt AC.
4. Tránh mở rộng scope trái CONF; UI riêng cần PM/khách chốt và design mới.
5. Các màn hình plugin hiện hữu không đổi contract dữ liệu nghiệp vụ; không cần sửa để Sprint 21 hoạt động. Health/backup aggregate có thể hiển thị sau nếu PM mở, nhưng không thuộc Sprint 21.

## 3. Ảnh hưởng UI hiện có

| Khu vực | Ảnh hưởng | Ghi chú |
| :--- | :--- | :--- |
| Plugin marketplace/detail | Không bắt buộc | Có thể hiển thị `data_access_mode` nếu PM mở; hiện không yêu cầu. |
| Tenant plugin settings | Không bắt buộc | Tenant chỉ cần trạng thái; API `GET /api/v1/tenant/plugins/{pluginKey}/database` sẵn sàng (đã có backup/health additive). |
| Plugin UI nghiệp vụ | Không đổi | Direct DB không đổi API plugin/UI. |
| Core admin | Không đổi | Platform API/CLI đủ cho ops; backup/restore/health qua control plane API, không có màn hình Sprint 21. |
| Backup/restore/health | **N/A** | Q13 không tạo màn hình; ops dùng API/CLI, alert/metrics. Nếu PM mở sau, cần DES-UI mới với route `?tab=backups|restore-drills|health`. |

## 4. Nếu PM mở UI sau — điều kiện bắt buộc

Khi có yêu cầu UI, phải tạo `DES-UI-S21-00X` riêng và tuân thủ:

### 4.1. Route và URL state

| Hạng mục | Yêu cầu |
| :--- | :--- |
| Route đề xuất | `/settings/plugins/:pluginKey/database` (platform admin) hoặc `/settings/plugins/:pluginKey/database` (tenant read-only). |
| Query state | `?tab=connection|health|credentials`, `?tenant=<id>`, `?status=ACTIVE`, `?page=0`, `?size=20`, `?sort=expires_at,asc`, `?drawer=rotate|revoke`. |
| Đồng bộ 2 chiều | Tab/filter/page/sort/drawer phải lên URL; F5/Back/Forward giữ trạng thái; cấm giữ thuần `signal()`. |
| Drawer | Dùng stacked drawer cho rotate/revoke; không modal. |
| Master-detail | Nếu có danh sách tenant/credential, dùng nested route/split-screen; không modal. |

### 4.2. Bảng dữ liệu (nếu có)

- Bộ lọc, sắp xếp, ẩn/hiện cột, số hàng/trang, thứ tự cột; đồng bộ URL.
- Sticky header/footer; chỉ scroll content.
- Context menu chuột phải đầy đủ (rotate, revoke, copy role name, xem audit); fallback Mobile ≥40px.
- Không hiển thị password/secret; chỉ trạng thái, role, generation, expiry, health.
- Empty/loading/error state có i18n; không banner mô tả dài.

### 4.3. `id` ổn định

- Root: `core-plugin-db-root`.
- Tab: `core-plugin-db-tab-connection`, `core-plugin-db-tab-health`, `core-plugin-db-tab-credentials`.
- Bảng: `core-plugin-db-credential-table`.
- Dòng: `core-plugin-db-credential-row-<credentialId>`.
- Nút: `core-plugin-db-rotate-button`, `core-plugin-db-revoke-button`, `core-plugin-db-refresh-button`.
- Drawer: `core-plugin-db-rotate-drawer`, `core-plugin-db-revoke-drawer`.
- Empty/error/toast: `core-plugin-db-empty`, `core-plugin-db-error`, `core-plugin-db-toast`.
- Shared component dùng `inputId`/`buttonId`/`panelId`, không input tên `id`; forward đúng một phần tử native.
- Không dùng text hiển thị/class làm selector; ID ASCII kebab-case, duy nhất.

### 4.4. i18n, Zero-Emoji, Design Token

- 100% nhãn/placeholder/tooltip/`aria-label`/trạng thái enum qua `TranslateDirective`/`TranslatePipe`; `vi.json`/`en.json`.
- Không emoji; icon SVG/icon component.
- Dùng `ColorVariant`/`SizeVariant`/`ShapeVariant` từ `@shared/enums`; không tạo enum variant riêng.
- High-density/sharp: `text-xs`/`text-sm`, `p-1`/`p-2`, `gap-1`, `space-y-1.5`, `rounded-none`/`rounded-sm`; không `rounded-xl`/`rounded-full`.
- Dùng shared component `@shared/*`; không thư viện UI ngoài.

### 4.5. Desktop/Mobile

- Desktop ≥1280px; Mobile Ionic 390x844, `overflow=0`, touch target ≥40px, safe-area padding.
- 0 `console.error`.
- QA chụp ảnh luồng E2E, nhúng trong `TR-S21-001`; không chụp chức năng rời rạc.
- Không viết `.spec.ts` frontend.

### 4.6. API dùng

- Platform: `GET /api/v1/platform/plugins/{pluginKey}/db-credentials`; `POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/db-credentials/rotate`; `POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/db-credentials/revoke`; `POST /api/v1/platform/plugins/{pluginKey}/tenants/{tenantId}/data-access-mode`; `GET /api/v1/platform/plugins/{pluginKey}/db-health`; `GET /api/v1/platform/plugins/{pluginKey}/db-backups`; `GET /api/v1/platform/plugins/{pluginKey}/db-restore-runs`.
- Tenant: `GET /api/v1/tenant/plugins/{pluginKey}/database`.
- Không hiển thị password/secret/upload credential/decryption key; không gọi endpoint internal issue/backup/restore từ browser.
- Mọi lỗi map `code`/`params` sang i18n; không hardcode message.

## 5. Kiểm chứng

| Hạng mục | Kết quả |
| :--- | :--- |
| AC-S21-16 | **N/A** — không có UI trong Sprint 21; ghi rõ trong TR. |
| AC-S21-17 | **N/A cho UI** — QA E2E/security evidence và `TR-S21-001`; không có screenshot UI Sprint 21. |
| UI regression | Không có thay đổi UI; không cần browser test mới cho Sprint 21. |
| Nếu PM mở UI | Phải có DES-UI riêng, QA Desktop/Mobile, 0 console.error, #id, i18n; không dùng N/A này thay design. |
| AC-S21-18/19/20 (reopen) | **N/A cho UI** — zero-REST, entity/repository, scale-out là backend/hạ tầng; bằng chứng là grep/build/log/phép thử tải nhúng trong TR canonical, không có screenshot UI. |

## 6. Câu hỏi mở

1. PM/khách có yêu cầu UI quản trị connection/credential trong Sprint 21 không? Hiện **không**.
2. Nếu có, ưu tiên platform admin hay tenant read-only? Cần CONF/AC riêng.
3. Có cần hiển thị `data_access_mode` trên plugin detail hiện hữu? Có thể là thay đổi nhỏ, nhưng chưa được yêu cầu; không tự mở scope.

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-08 | Ghi N/A có lý do; điều kiện nếu PM mở UI sau; không tạo screen/ID/i18n | `sdlc-architect` theo HANDOFF-S21-002 1.2; Self-reviewed; chưa Design ready |
| 0.2 | 2026-12-08 | PM review: giữ N/A; đồng bộ phiên bản input DES-API/ADR; không thay đổi phạm vi UI | PM review tại READ-S21-001 0.4 §10.3; Self-reviewed |
| 0.3 | 2026-12-08 | Q13/Q14: giữ N/A; ghi rõ backup/restore/health không tạo UI, chỉ API/CLI/alert; AC-S21-16/17 N/A cho UI; bổ sung API đọc aggregate nếu PM mở sau | `sdlc-architect` theo HANDOFF-S21-002 1.5; Self-reviewed; chưa Design ready/Approved |
| 0.4 | 2026-12-08 | Remediation REV-S21-001: giữ N/A; không phát sinh UI cho `settings_status`/DBA settings; trạng thái `PENDING`/lỗi hiển thị qua API/alert nếu PM mở UI sau; đồng bộ input 0.4 | `sdlc-architect` theo HANDOFF-S21-002 1.6; REV-S21-001 1.0; Self-reviewed; **chưa Design ready/Approved** |
| 0.5 | 2026-12-08 | **Consistency pass REV-S21-001 1.1; giữ N/A, không phát sinh màn hình/route/ID/i18n.** Đồng bộ input DES-API 0.5/ADR-002 0.5/REV 1.1/HANDOFF 1.8/baseline `86198b68`; nếu PM mở UI sau, màn hình backup/restore phải phản ánh M-06 (target pre-provisioned, drill no `--clean`) và M-07 (proof token nội bộ, không hiển thị token/secret) qua API/CLI | `sdlc-architect` theo HANDOFF-S21-002 1.8; REV-S21-001 1.1; Self-reviewed; **chưa Design ready/Approved** |
| 0.6 | 2026-12-08 | **Giữ N/A, không phát sinh UI.** Đồng bộ input DES-API 0.6/ADR-002 0.6/REV 1.1 + evidence M-06/HANDOFF-S21-004 1.0; nếu PM mở UI sau, màn hình restore/drill phải hiển thị `--role`/owner/preflight/contract view/post-restore grant theo DES-API 0.6 nhưng không hiển thị secret/token/checksum thô. | `sdlc-architect` theo HANDOFF-S21-004 1.0; REV-S21-001 1.1 + `09_review/evidence_rev_1_2/02_m06_restore_drill_output.log`; Self-reviewed; **chưa Design ready/Approved** |
| 0.8 | 2026-12-08 | **Giữ N/A, không phát sinh UI/route/ID/i18n.** S-25: đồng bộ input DES-API 0.8/DES-DB 0.8/ADR-002 0.8/REV 1.3/HANDOFF-004 1.2; HANDOFF-002 1.9 chỉ lịch sử. S-26: nếu PM mở UI sau, trạng thái drop/reprovision contract view lấy từ action/audit API (không hiển thị secret/token/SQL); không thêm màn hình trong Sprint 21. | `sdlc-architect` theo HANDOFF-S21-009 1.0; REV-S21-001 1.3 §0.9.8; Self-reviewed; **chưa Design ready/Approved/Closed** |
| 0.9 | 2026-12-14 | **Reopen amendment — giữ N/A:** xác nhận rework entity/repository, zero-REST gRPC/Kafka, primary/replica fail-closed và phép thử scale-out đều không phát sinh màn hình; AC-S21-18/19/20 N/A cho UI, evidence là grep/build/log/load test trong TR canonical. Inventory `#id` mục 4 chỉ là điều kiện nếu PM mở UI riêng. | Chỉ thị người dùng 2026-12-14 ([RAW-S21-002](../../01_raw_notes/03_RAW-S21-002_reopen_directive_2026_12_14.md) mục 1); [CONF-S21-001](../../04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) 1.4; [ADR-S21-004](../../05_solutions/10_ADR-S21-004_rework_entity_repository_and_protocol.md) 1.0; Self-reviewed; **Draft/Proposed, Pending** |
| 0.9.1 | 2026-12-14 | **F-08 (metadata only):** gắn nhãn "bản trước reopen, giữ lịch sử" cho input DES-API/DES-DB/ADR-002, đồng bộ CONF 1.4 + trạng thái chờ re-check `REV-S21-003`; giữ nguyên N/A/màn hình/`#id`/i18n/AC. | `REV-S21-003` 1.0 F-08; [HANDOFF-S21-042](../../05_solutions/12_HANDOFF-S21-042_architect_review_remediation.md) 1.0; `sdlc-architect` Self-reviewed; **Draft/Proposed, Pending re-check** |
