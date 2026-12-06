# Document Template Plugin (Sprint 16)

Plugin thiết kế & kết xuất tài liệu: Visual Studio kéo-thả, Data Source Designer đa nguồn, live preview và render PDF/DOCX/XLSX/HTML.

## Chạy nhanh

```bash
npm run document-template:validate
npm run document-template:server:test
npm run document-template:server:build
npm run document-template:ui:build
```

## Thành phần

- `plugin.json` — 16 entity, 51 query descriptor, 13 permission, screen `/apps/document-template` + contribution `core.document.print-actions`.
- `migrations/V1.0.0` — 16 bảng, RLS, append-only audit; `V1.0.1` — 2 mẫu SYSTEM + data source + tenant policy.
- `src/main/java/.../doctpl` — registry, merge context, renderer PDFBox/POI, output/email/batch/settings/audit.
- `web` — `<op-document-template-app>` + `<op-doctpl-output-drawer>`; build vào `src/main/resources/META-INF/resources`.
- Core: `V9.1.0__document_template_slot.sql`, `PublicDocumentVerifyResource`.

## Tài liệu

- [Developer guide](../../docs/08_developer_guides/document_template_developer_guide.md)
- [User guide](../../docs/06_user_guides/sprint_16_document_template_user_guide.md)
- [Deployment guide](../../docs/07_deployment_guides/document_template_deployment_guide.md)
- [QA report](../../docs/sprints/sprint_16_plugin_document_template/08_testing/01_TR-S16-001_sprint_16_qa.md)
