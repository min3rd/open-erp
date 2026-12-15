# HANDOFF-S21-055 — Work order QA: retest scope mở lại vào MỘT TR canonical

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-055 / Work order (PM → QA) / Sprint 21 |
| Trạng thái / phiên bản / cập nhật | **Prepared 0.1 / 2026-12-14 — dispatch sau khi code waves xong** |
| Owner / reviewer | `sdlc-pm` giao / `sdlc-qa` nhận |

## 1. Điều kiện dispatch (chưa đạt)
- TASK-643 foundation + re-issue TASK-634/635/636 (Panache `@Entity`) + TASK-640/641 + TASK-637 + TASK-638/639 bàn giao; full backend suite chạy **tuần tự** (không dùng kết quả isolated-copy); baseline working tree ghi rõ.

## 2. Nhiệm vụ
Cập nhật **duy nhất** `08_testing/02_TR-S21-001_plugin_direct_db_qa.md` từ 1.6 → **version mới (2.0 hoặc 1.7+)**, giữ toàn bộ lịch sử 1.0…1.6; KHÔNG tạo TR/report thứ hai; ảnh nhúng trong TR. Dùng `TP-S21-001` 1.1 (17 TC mới TC-S21-24…40) làm plan. Chạy end-to-end theo luồng nghiệp vụ, trên hạ tầng thật (PostgreSQL primary + replica, Redis, Kafka, MinIO, Vault), cấm H2, cấm `.spec.ts`.

## 3. Bằng chứng bắt buộc (theo AC mới)
- **AC-S21-18 zero-REST:** grep `@Path` resource **lẫn** path-string call-site trên `src/backend`/`plugins`/`src/plugin-gateway`/`src/frontend` = **0 data call-site**; đối chiếu deletion list + allowlist A1–A9 + exemption §5.3; negative 404/410; log `S21-053_*`.
- **AC-S21-19 Entity/Repository:** 9 plugin dùng `@Entity` + `PanacheRepositoryBase`/`@RegisterEntity` (KHÔNG phải `@PluginEntity` typed-JDBC — đó là foundation cũ bị ADR 1.3 loại); grep string table/column = 0; build PASS; PoC schema resolver 2×2 interleave; Entity Registry; injection AC-08 giữ; ghi rõ HQL động là named/typed/Criteria.
- **AC-S21-10 primary/replica:** write→primary, read→replica, read-after-write (L1/L2/strong), fail-closed lag/error/unknown (V-S21-88 a–d) trên replica thật — **bật profile replica** (container hiện Created, port 5433 đóng trong lần trước); enum/i18n sync 6 mã.
- **AC-S21-20 scale-out:** trả lời **CÓ/KHÔNG** + evidence. Mặc hiện tại = **KHÔNG, chưa chứng minh** (TASK-637: interleave PASS nhưng load N>1 + consumer scale Not Run, 2 cache process-local). Nếu PM/SRE bổ sung load data thật thì cập nhật; nếu không, ghi KHÔNG + blocker/owner. Không bịa số; ngưỡng N=2/4/lag 5s/TTL 2s đề xuất chờ O-R21-05.
- **Regression:** AC-S21-01…07/09/11/12/14…17 (tenant isolation, credential, migration/backup proof, health/audit, 9-plugin dual-mode flag gRPC + Kafka A1 M-12 B, SAAS + SINGLE_COMPANY, docs/check-docs, AC-16 N/A nếu không UI, AC-17 một TR + ảnh). Browser desktop ≥1280 + mobile 390×844 nếu có UI, 0 console.error, stable `#id`.
- **Bug:** tạo file `07_items/BUG-330+` riêng cho mỗi defect, severity thật; PM cấp ID. Không sign-off nếu còn Critical/High.

## 4. Output
TR canonical version mới với verdict PASS/FAIL/Blocked thật; evidence index + ảnh nhúng; bảng AC→TC→kết quả; lịch sử version; handoff `00_HANDOFF-S21-056_qa_retest.md`. Không đánh Done/PASS thay PM DoD/khách hàng.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM chuẩn bị work order retest canonical, dispatch sau code waves | Chỉ thị 2026-12-14; CONF 1.4; TP 1.1; TASK-637/636 handoff |
