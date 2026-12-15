# HANDOFF-S21-043 — Work order Architect: sửa hẹp F-01 (REV-S21-003 1.1)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-043 / Work order (PM → Architect) / Sprint 21 |
| Trạng thái / phiên bản / cập nhật | **Dispatched 1.0 / 2026-12-14** |
| Owner / reviewer | `sdlc-pm` giao / `sdlc-architect` nhận; reviewer `sdlc-qa` re-check → `REV-S21-003` 1.2 |
| Nguồn | `REV-S21-003` **1.1 FAIL** — F-02…F-08 Fixed, **chỉ F-01 High mở**; chỉ thị người dùng 2026-12-14 (zero REST cross-plugin) |

## 1. Mục tiêu
Đóng **F-01 duy nhất** để AC-S21-18 (`grep=0` REST data call-site) khả thi, đưa `REV-S21-003` → PASS. Không đụng F-02…F-08 (đã Fixed), không đổi scope/AC, không tạo file review/item/code, không tự ký khách hàng.

## 2. Input
- `09_review/05_REV-S21-003_independent_design_recheck.md` **1.1** §Re-check — F-01 evidence: `PluginFanoutService.java:70-116` → `/internal/system-catalog/{snapshot,sync,tenant-sync}`, receiver `SystemCatalogSyncResource.java:29,43-71`, trigger `PlatformPluginAdminResource /catalog/fanout|.../sync`; 9 resource `*/tenant/bootstrap` trong A7 chưa gọi tên.
- `09_review/evidence_reopen/00_code_inventory_2026_12_14.md` 0.1 — "Bổ sung theo REV-S21-003 1.1 F-01": danh mục đầy đủ mọi resource/outbound còn lại (Core + 9 plugin) mang business data, cộng danh sách HTTP hạ tầng (MinIO/Vault/OCI/Captcha) phải ghi rõ **không** tính vào AC-S21-18.
- ADR-S21-004 **1.1** §4.2/§4.3/§5.2; DES-API **1.6** §20.2/§20.3; DES-ARCH **0.14** §19.1; `cross_plugin_v1.proto` canonical.

## 3. Write scope
- ADR-S21-004 → **1.2** (§4.2.1 map bổ sung, §4.3 deletion list, §5.2 allowlist A1–A9, V-S21-81/83 grep resource+path).
- DES-API → **1.7** (§20.2/§20.3 deletion/allowlist), DES-ARCH → **0.15** (§19.1), `11_DELIVERY-S21-004` → **1.2** (dòng F-01 fixed).
- **Không ghi:** `09_review/**`, F-02…F-08 sections ngoài cần thiết, `07_items/**`, `08_testing/**`, rules, reading guide, PM index, code.

## 4. Yêu cầu cụ thể
- Map từng resource data còn lại sang gRPC typed (rpc/message trong `cross_plugin_v1.proto`) hoặc Kafka/outbox (event/topic/idempotency); hoặc đưa vào allowlist control-plane **có tên** kèm chứng minh payload không mang business data (field cụ thể).
- Đặc biệt xử lý: `PluginFanoutService` + `SystemCatalogSyncResource` + trigger platform; `WorkflowInternalResource` (3 path), `InternalPluginTenantsResource`, `PublicDocumentVerifyResource`, event receiver employee/attendance/workflow, `ScopeProjectionResource`, `SupportSessionResource`, `InternalPluginTenantsResource`, 9 `*/tenant/bootstrap`, 4 plugin-DB control client (giữ control-plane có tên).
- Ghi rõ dịch vụ ngoài (MinIO/Vault/OCI/Captcha) là HTTP hạ tầng, miễn trừ có lý do, không tính cross-plugin data.
- Cập nhật V-S21-81/83: grep phải quét **cả resource @Path lẫn path string**, kỳ vọng 0 call-site data còn lại.
- Giữ mọi lịch sử; không xoá FAIL 1.0/1.1.

## 5. Kiểm chứng
- `check-docs.mjs` 0 lỗi; metadata/version/history đúng; `REV-S21-003` 1.2 do reviewer ghi (PM không sửa).
- Design ready vẫn Pending đến khi reviewer PASS.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | PM giao sửa hẹp F-01 còn mở sau re-check 1.1 | REV-S21-003 1.1; chỉ thị 2026-12-14 |
