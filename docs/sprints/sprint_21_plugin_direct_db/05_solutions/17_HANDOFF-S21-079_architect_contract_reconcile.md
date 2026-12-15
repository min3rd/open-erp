# HANDOFF-S21-079 — Architect: reconcile contract (B3 proto fields) + B4 token-only quyết định

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-079 / Work order (PM → Architect) / Sprint 21 |
| Trạng thái / phiên bản / cập nhật | **Dispatched 1.0 / 2026-12-15** |
| Owner / reviewer | `sdlc-pm` giao / `sdlc-architect` nhận; `sdlc-qa` verify |
| Nguồn | `HANDOFF-S21-076` (B3/B4) risks #1/#2; `ADR-S21-004` 1.5 V-S21-100 "contract unchanged"; coordinator drive-to-PASS 2026-12-14 |

## 1. B3 — proto contract đổi (xung đột V-S21-100)
B3 (public verify compatibility) đã thêm 4 field vào `DocumentVerifyResult`: `source_status`, `issued_at_epoch_ms`, `masked_fields`, `warnings` (trong `plugins/sdk/src/main/proto/cross_plugin_v1.proto`), map từ entity thật qua `VerifyResponseMapper`, test 22/22 PASS. Điều này **xung đột** với ADR-S21-004 1.5 V-S21-100 "Contract unchanged (không object/contract mới)". Cần Architect:
- Cập nhật ADR-S21-004 → **1.6** + DELIVERY → 1.6 + DES-API nếu cần: ghi rõ 4 field mới là **phục hồi contract public edge cũ** (không phải contract nghiệp vụ mới), nguồn = blocker B3 QA TR 2.1 + coordinator drive-to-PASS; cập nhật V-S21-100 thành "contract changes limited to restoring 4 public-verify fields, test asserted". **Không hạ AC**, không tự duyệt thay khách hàng.
- Nếu đổi contract thực sự cần reviewer re-check → nêu rõ; nếu chỉ là khôi phục field cũ đã từng có → nêu căn cứ.

## 2. B4 — service-token over plaintext vs mTLS
B4 implement `x-service-token` metadata (constant-time, fail-closed 2 chiều, secret scan 0) — **không có mTLS** (usePlaintext vẫn còn, không cert/trust-store). Cần Architect quyết định + ghi ADR:
- Chấp nhận token-over-plaintext cho scope này (có căn cứ: không có cert/mesh provision trong repo, token fail-closed, production deploy token env-driven) → ghi rõ "B4 = service-token, KHÔNG mTLS; mTLS là backlog hạ tầng có owner" để QA không đọc nhầm; HOẶC
- Nếu production bắt buộc mTLS → nêu blocker + owner + item đề xuất (không tự mở rộng scope trong lượt này).
- Không tuyên bố mTLS khi chưa có evidence.

## 3. Write scope / output
- Bump `10_ADR-S21-004` → 1.6 (§14.1.9 contract reconcile + B4 decision), `11_DELIVERY-S21-004` → 1.6, `06_designs/api/01_DES-API-*` → 1.8 nếu cần mô tả field; giữ lịch sử. Không đụng `09_review/**`, `07_items/**`, `08_testing/**`, code, proto, POM, rules, reading guide, PM index.
- check-docs 0 error; history đầy đủ; không PASS/Approved self-declared.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 | PM giao Architect reconcile B3 contract + B4 token/mTLS | HANDOFF-076 risks; ADR 1.5; coordinator |
