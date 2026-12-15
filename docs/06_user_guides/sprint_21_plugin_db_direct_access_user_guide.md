# Hướng Dẫn Người Dùng — Plugin DB Direct Access (Sprint 21)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / phạm vi | USER-PLUGINDB-001 / User guide / Sprint 21 — plugin direct DB |
| Trạng thái / phiên bản / cập nhật | **N/A có lý do — giữ qua closure Sprint 21 2026-12-15** / 0.2 / 2026-12-15 |
| Owner / reviewer | `sdlc-developer` / `sdlc-pm` + QA |
| Đầu vào | [DES-UI-S21-001](../sprints/sprint_21_plugin_direct_db/06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) **0.9.1**; [CONF-S21-001](../sprints/sprint_21_plugin_direct_db/04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md) **1.4** (AC-S21-16/17, AC-S21-18/19/20); [TR-S21-001](../sprints/sprint_21_plugin_direct_db/08_testing/02_TR-S21-001_plugin_direct_db_qa.md) **3.0**; [REV-S21-002](../sprints/sprint_21_plugin_direct_db/09_review/02_REV-S21-002_pm_dod_gate.md) **5.0 CLOSED** |

> [!IMPORTANT]
> **Không có nội dung hướng dẫn người dùng cho Sprint 21 — N/A có lý do.** Rework 2026-12-14 là công việc backend/hạ tầng: Entity/Repository định kiểu trong `pu-<plugin>`, cross-plugin data qua gRPC/Kafka (ZERO REST), ghi primary/đọc replica fail-closed, stateless/pool và phép thử scale-out. Không phát sinh màn hình, route, drawer, cột, component, i18n key hay `id` mới nào để hướng dẫn hoặc chụp ảnh nghiệm thu.

## 1. Lý do N/A

1. [DES-UI-S21-001](../sprints/sprint_21_plugin_direct_db/06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) 0.9.1 giữ kết luận **N/A**: Sprint 21 không tạo UI quản trị connection/credential/backup/restore/health. AC-S21-16 chỉ áp dụng **nếu** PM/khách mở UI; hiện không có yêu cầu đó.
2. Backup/restore/health do plugin vận hành qua API/CLI/control plane; tenant xem trạng thái qua API. Không có thao tác người dùng cuối nào cần hướng dẫn bằng ảnh.
3. Bằng chứng nghiệm thu của rework là grep/build/log/phép thử tải nhúng trong **một** `TR-S21-001` canonical, không phải screenshot UI. AC-S21-17, AC-S21-18/19/20 N/A cho UI.
4. Không tạo ảnh giả, không cải tiến/gán `id` cho màn hình hiện hữu nhân danh Sprint 21.

## 2. Khi nào cần user guide thật

Nếu PM/khách sau này mở UI cấu hình/health connection, phải có `DES-UI` riêng rồi mới viết user guide kèm ảnh research/flow, tuân thủ đầy đủ chuẩn UI/UX: template `.html` tách riêng, 100% i18n (`vi`/`en`), Zero-Emoji, `id` ổn định `<plugin>-<screen>-<element>`, Desktop ≥1280px + Mobile 390×844, 0 `console.error`. Không dùng tài liệu N/A này làm thiết kế hay giấy phép code UI.

## 3. Tham chiếu

- [DES-UI-S21-001 0.9.1](../sprints/sprint_21_plugin_direct_db/06_designs/ui/01_DES-UI-S21-001_plugin_db_admin_ui.md) · [CONF-S21-001 1.4](../sprints/sprint_21_plugin_direct_db/04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md).
- Hướng dẫn kỹ thuật: [plugin_db_direct_access_guide.md](../08_developer_guides/plugin_db_direct_access_guide.md); vận hành: [plugin_db_direct_access_deployment_guide.md](../07_deployment_guides/plugin_db_direct_access_deployment_guide.md).
