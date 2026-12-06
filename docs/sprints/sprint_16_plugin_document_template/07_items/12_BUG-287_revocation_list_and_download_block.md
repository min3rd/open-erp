# BUG-287: Danh sách thu hồi lỗi và bản đã thu hồi vẫn tải được

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-287` |
| **Sprint** | Sprint 16 — `document-template` |
| **Loại** | Backend / Security / Revocation |
| **Mức độ** | `High` — bản đã thu hồi vẫn phát hành signed URL |
| **Trạng thái** | `Resolved` — sửa và retest `2026-12-06` |
| **Owner** | Developer Agent |
| **Phát hiện** | QA live TR-S16-001 3.0 |
| **Bằng chứng** | Log plugin `column t.created_at does not exist`; API trước/sau sửa |

## 1. Hiện tượng

`GET /outputs` gọi query `doctpl.revocation.list` và nhận lỗi:

```text
plugin-data execution failed query=doctpl.revocation.list:
ERROR: column t.created_at does not exist
```

Do `OutputService.isRevoked()` bắt exception và trả `false`, bản đã thu hồi vẫn được cấp signed URL:

- Trước sửa: `POST /outputs/{snapshot}/download-url` sau revoke trả `200 DOCTPL_SIGNED_URL_ISSUED`.
- Sau sửa: trả `403 DOCTPL_OUTPUT_REVOKED`.

## 2. Nguyên nhân

Bảng `plg_doctpl_output_revocations` trong `V1.0.0__document_template_schema.sql` thiếu cột hệ thống `created_at`, trong khi `PluginManifest` luôn thêm `created_at` cho mọi entity.

## 3. Bản sửa

- Thêm `created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()` vào bảng revocations trong migration `V1.0.0`.
- Cập nhật checksum migration trong `plugins/document-template/plugin.json`.
- Áp dụng `ALTER TABLE ... ADD COLUMN IF NOT EXISTS created_at` và cập nhật checksum lịch sử schema trên tenant QA.

## 4. Kiểm chứng

| Bước | Kết quả |
| :--- | :--- |
| `GET /outputs?size=1` | `200`, total 35 |
| `POST /outputs/{revoked}/download-url` | `403 DOCTPL_OUTPUT_REVOKED` |
| Log `doctpl.revocation.list` | Không còn lỗi `created_at` |

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Phát hiện, sửa schema, retest | QA live + Developer |
