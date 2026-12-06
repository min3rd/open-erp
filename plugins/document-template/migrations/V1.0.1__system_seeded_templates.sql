-- =====================================================================
-- Sprint 16 - Two SYSTEM seeded templates (Q-S16-25)
-- Runs inside the tenant schema; tenant_id comes from the tenant_plugins
-- ledger row that owns this schema. Idempotent.
-- =====================================================================
DO $$
DECLARE
    v_tenant UUID;
BEGIN
    -- During install the ledger's storage_schema may not be written yet; the
    -- schema name itself carries the first 8 hex chars of the tenant UUID.
    SELECT id INTO v_tenant
      FROM public.tenants
     WHERE replace(id::text, '-', '')
           LIKE substring(current_schema() from '^tenant_([0-9a-f]{8})') || '%'
     LIMIT 1;
    IF v_tenant IS NULL THEN
        SELECT tenant_id INTO v_tenant
          FROM public.tenant_plugins
         WHERE plugin_key = 'document-template' AND storage_schema = current_schema()
         LIMIT 1;
    END IF;
    IF v_tenant IS NULL THEN
        RAISE EXCEPTION 'DOCTPL_TENANT_LEDGER_NOT_FOUND: cannot resolve tenant for schema %', current_schema();
    END IF;

    INSERT INTO plg_doctpl_templates (
        id, tenant_id, template_code, name, module_code, entity_type, scope_level, lang,
        designer_mode, paper_preset, is_system_readonly, status, created_by, updated_at
    ) VALUES
        ('11111111-1111-4111-8111-111111111111'::uuid, v_tenant, 'HR_LABOR_CONTRACT',
         'Hợp đồng lao động & Quyết định nhân sự', 'employee', 'employee', 'SYSTEM', 'vi',
         'OFFICE_FILE', 'A4', TRUE, 'ACTIVE', '00000000-0000-0000-0000-000000000000'::uuid, NOW()),
        ('22222222-2222-4222-8222-222222222221'::uuid, v_tenant, 'FORM_DYNAMIC_REQUEST',
         'Phiếu đề xuất động tổng quát', 'form', 'form_response', 'SYSTEM', 'vi',
         'VISUAL_PRINT', 'A4', TRUE, 'ACTIVE', '00000000-0000-0000-0000-000000000000'::uuid, NOW())
    ON CONFLICT (id) DO NOTHING;

    INSERT INTO plg_doctpl_template_versions (
        id, tenant_id, template_id, version_number, version_status, source_format, visual_layout,
        paper_config, signature_config, watermark_policy, email_template_config, merge_fields_used,
        validation_errors, block_editable_export_on_draft, track_reprint_copy, enable_qr_verification,
        change_note, is_locked_immutable, is_system_readonly, created_by, approved_by, published_at, updated_at
    ) VALUES
        ('11111111-1111-4111-8111-111111111112'::uuid, v_tenant, '11111111-1111-4111-8111-111111111111'::uuid, 1, 'PUBLISHED',
         'DOCX', '{"version":1,"page":{"preset":"A4","widthMm":210,"heightMm":297,"orientation":"portrait","marginMm":{"top":14,"right":14,"bottom":14,"left":14}},"bands":[{"id":"header","type":"HEADER","heightMm":34,"repeatOnEveryPage":true,"elements":[{"id":"h-logo","type":"IMAGE","binding":"{{branch.logo_url}}","xMm":0,"yMm":0,"widthMm":28,"heightMm":20,"align":"left"},{"id":"h-company","type":"TEXT","xMm":32,"yMm":0,"widthMm":150,"heightMm":8,"text":"{{branch.name}}","fontSizePt":13,"bold":true,"align":"left"},{"id":"h-address","type":"TEXT","xMm":32,"yMm":8,"widthMm":150,"heightMm":6,"text":"{{branch.address}} · {{branch.phone}}","fontSizePt":9,"align":"left"},{"id":"h-code","type":"TEXT","xMm":136,"yMm":20,"widthMm":46,"heightMm":6,"text":"Số: {{doc.code}}","fontSizePt":9,"align":"right"},{"id":"h-line","type":"LINE","xMm":0,"yMm":30,"widthMm":182,"heightMm":0.4}]},{"id":"body","type":"BODY","heightMm":0,"repeatOnEveryPage":false,"elements":[{"id":"b-title","type":"TEXT","xMm":0,"yMm":0,"widthMm":182,"heightMm":12,"text":"HỢP ĐỒNG LAO ĐỘNG","fontSizePt":18,"bold":true,"align":"center"},{"id":"b-sub","type":"TEXT","xMm":0,"yMm":12,"widthMm":182,"heightMm":8,"text":"Số {{doc.code}} — Ngày {{doc.issued_date | formatDate}}","fontSizePt":10,"align":"center"},{"id":"b-intro","type":"TEXT","xMm":0,"yMm":24,"widthMm":182,"heightMm":20,"text":"Căn cứ Bộ luật Lao động số 45/2019/QH14, hai bên thống nhất ký kết Hợp đồng lao động với các điều khoản sau:","fontSizePt":10,"align":"left"},{"id":"b-party-a","type":"TEXT","xMm":0,"yMm":48,"widthMm":182,"heightMm":28,"text":"BÊN A — NGƯỜI SỬ DỤNG LAO ĐỘNG\n{{branch.name}}\nĐịa chỉ: {{branch.address}}\nMã số: {{branch.code}}","fontSizePt":10,"bold":false,"align":"left"},{"id":"b-party-b","type":"TEXT","xMm":0,"yMm":80,"widthMm":182,"heightMm":34,"text":"BÊN B — NGƯỜI LAO ĐỘNG\nHọ và tên: {{employee.full_name}}\nMã nhân viên: {{employee.employee_code}}\nNgày sinh: {{employee.date_of_birth | formatDate}}\nĐịa chỉ: {{employee.current_address}}\nĐiện thoại: {{employee.phone}}","fontSizePt":10,"align":"left"},{"id":"b-terms","type":"TEXT","xMm":0,"yMm":118,"widthMm":182,"heightMm":34,"text":"Điều 1. Vị trí công việc: {{employee.job_title}}\nĐiều 2. Mức lương: {{doc.salary | formatCurrency}} VNĐ/tháng\nĐiều 3. Thời hạn hợp đồng: 12 tháng kể từ ngày ký.\nĐiều 4. Hai bên cam kết thực hiện đầy đủ các quyền và nghĩa vụ theo pháp luật.","fontSizePt":10,"align":"left"},{"id":"b-assign","type":"TABLE","binding":"employee_assignments","xMm":0,"yMm":158,"widthMm":182,"headerRepeat":true,"columns":[{"field":"job_title","label":"Chức danh","widthMm":80,"align":"left"},{"field":"valid_from","label":"Từ ngày","widthMm":46,"align":"center","format":"formatDate"},{"field":"valid_to","label":"Đến ngày","widthMm":46,"align":"center","format":"formatDate"}],"rowHeightMm":7},{"id":"b-sign","type":"SIGNATURE","xMm":0,"yMm":0,"widthMm":182,"heightMm":34,"keepTogether":true,"columns":[{"title":"ĐẠI DIỆN BÊN A","subtitle":"Người sử dụng lao động"},{"title":"ĐẠI DIỆN BÊN B","subtitle":"Người lao động"}]}]},{"id":"footer","type":"FOOTER","heightMm":12,"repeatOnEveryPage":true,"elements":[{"id":"f-note","type":"TEXT","xMm":0,"yMm":0,"widthMm":120,"heightMm":6,"text":"Mã xác thực: {{doc.verify_code}}","fontSizePt":8,"align":"left","color":"#64748b"},{"id":"f-page","type":"PAGE_NUMBER","xMm":122,"yMm":0,"widthMm":60,"heightMm":6,"text":"Trang {{page}} / {{pages}}","fontSizePt":8,"align":"right","color":"#64748b"},{"id":"f-qr","type":"BARCODE","symbology":"QR","binding":"{{doc.verify_url}}","xMm":168,"yMm":0,"widthMm":14,"heightMm":14}]}]}'::jsonb, '{"preset":"A4","widthMm":210,"heightMm":297,"orientation":"portrait","marginMm":{"top":14,"right":14,"bottom":14,"left":14}}'::jsonb, '{}'::jsonb,
         '{"draft":true,"pending":true,"cancelled":true,"copyNumber":true}'::jsonb, '{"subject":"{{branch.name}} — {{doc.template_name}} {{doc.code}}","bodyHtml":"<p>Kính gửi Quý khách,</p><p>Vui lòng xem tệp đính kèm cho {{doc.template_name}} số <strong>{{doc.code}}</strong>.</p><p>Trân trọng,<br/>{{branch.name}}</p>"}'::jsonb,
         '[]'::jsonb, '[]'::jsonb, TRUE, TRUE, TRUE, 'System seed HR_LABOR_CONTRACT', TRUE, TRUE,
         '00000000-0000-0000-0000-000000000000'::uuid, '00000000-0000-0000-0000-000000000000'::uuid, NOW(), NOW()),
        ('22222222-2222-4222-8222-222222222222'::uuid, v_tenant, '22222222-2222-4222-8222-222222222221'::uuid, 1, 'PUBLISHED',
         'HTML_DSL', '{"version":1,"page":{"preset":"A4","widthMm":210,"heightMm":297,"orientation":"portrait","marginMm":{"top":14,"right":14,"bottom":14,"left":14}},"bands":[{"id":"header","type":"HEADER","heightMm":30,"repeatOnEveryPage":true,"elements":[{"id":"h-logo","type":"IMAGE","binding":"{{branch.logo_url}}","xMm":0,"yMm":0,"widthMm":24,"heightMm":18},{"id":"h-org","type":"TEXT","xMm":28,"yMm":0,"widthMm":154,"heightMm":7,"text":"{{branch.name}}","fontSizePt":12,"bold":true},{"id":"h-addr","type":"TEXT","xMm":28,"yMm":7,"widthMm":154,"heightMm":6,"text":"{{branch.address}}","fontSizePt":9},{"id":"h-line","type":"LINE","xMm":0,"yMm":26,"widthMm":182,"heightMm":0.4}]},{"id":"body","type":"BODY","heightMm":0,"elements":[{"id":"b-title","type":"TEXT","xMm":0,"yMm":0,"widthMm":182,"heightMm":10,"text":"PHIẾU ĐỀ XUẤT ĐỘNG","fontSizePt":17,"bold":true,"align":"center"},{"id":"b-code","type":"TEXT","xMm":0,"yMm":10,"widthMm":182,"heightMm":7,"text":"Mã phiếu: {{form_response.id}} · Ngày gửi: {{form_response.submitted_at | formatDate}}","fontSizePt":9,"align":"center","color":"#475569"},{"id":"b-meta","type":"FIELD","xMm":0,"yMm":22,"widthMm":182,"heightMm":18,"label":"Người gửi","binding":"{{form_response.responder_email}}","fontSizePt":10},{"id":"b-answers","type":"TABLE","binding":"form_answers","xMm":0,"yMm":44,"widthMm":182,"headerRepeat":true,"columns":[{"field":"label","label":"Nội dung đề xuất","widthMm":112,"align":"left"},{"field":"value","label":"Giá trị","widthMm":70,"align":"left"}],"rowHeightMm":7},{"id":"b-files","type":"TABLE","binding":"form_files","xMm":0,"yMm":95,"widthMm":182,"headerRepeat":true,"columns":[{"field":"original_name","label":"Tệp đính kèm","widthMm":112,"align":"left"},{"field":"size_bytes","label":"Dung lượng","widthMm":36,"align":"right","format":"formatBytes"},{"field":"scan_status","label":"Kiểm tra","widthMm":34,"align":"center"}],"rowHeightMm":7},{"id":"b-approval","type":"TABLE","binding":"approval","xMm":0,"yMm":128,"widthMm":182,"headerRepeat":true,"columns":[{"field":"step_name","label":"Bước duyệt","widthMm":112,"align":"left"},{"field":"completed_at","label":"Hoàn tất","widthMm":70,"align":"center","format":"formatDate"}],"rowHeightMm":7},{"id":"b-sign","type":"SIGNATURE","xMm":0,"yMm":210,"widthMm":182,"heightMm":32,"keepTogether":true,"columns":[{"title":"NGƯỜI ĐỀ XUẤT","subtitle":"Ký, ghi rõ họ tên"},{"title":"NGƯỜI DUYỆT","subtitle":"Ký, ghi rõ họ tên"},{"title":"THỦ TRƯỞNG ĐƠN VỊ","subtitle":"Ký, ghi rõ họ tên"}]}]},{"id":"footer","type":"FOOTER","heightMm":10,"repeatOnEveryPage":true,"elements":[{"id":"f-page","type":"PAGE_NUMBER","xMm":0,"yMm":0,"widthMm":120,"heightMm":6,"text":"Trang {{page}} / {{pages}}","fontSizePt":8,"align":"left","color":"#64748b"},{"id":"f-qr","type":"BARCODE","symbology":"QR","binding":"{{doc.verify_url}}","xMm":168,"yMm":0,"widthMm":14,"heightMm":14}]}]}'::jsonb, '{"preset":"A4","widthMm":210,"heightMm":297,"orientation":"portrait","marginMm":{"top":14,"right":14,"bottom":14,"left":14}}'::jsonb, '{}'::jsonb,
         '{"draft":true,"pending":true,"cancelled":true,"copyNumber":true}'::jsonb, '{"subject":"{{branch.name}} — {{doc.template_name}} {{doc.code}}","bodyHtml":"<p>Kính gửi Quý khách,</p><p>Vui lòng xem tệp đính kèm cho {{doc.template_name}} số <strong>{{doc.code}}</strong>.</p><p>Trân trọng,<br/>{{branch.name}}</p>"}'::jsonb,
         '[]'::jsonb, '[]'::jsonb, TRUE, TRUE, TRUE, 'System seed FORM_DYNAMIC_REQUEST', TRUE, TRUE,
         '00000000-0000-0000-0000-000000000000'::uuid, '00000000-0000-0000-0000-000000000000'::uuid, NOW(), NOW())
    ON CONFLICT (id) DO NOTHING;

    UPDATE plg_doctpl_templates SET active_version_id = '11111111-1111-4111-8111-111111111112'::uuid
        WHERE id = '11111111-1111-4111-8111-111111111111'::uuid AND active_version_id IS NULL;
    UPDATE plg_doctpl_templates SET active_version_id = '22222222-2222-4222-8222-222222222222'::uuid
        WHERE id = '22222222-2222-4222-8222-222222222221'::uuid AND active_version_id IS NULL;
END $$;

-- Data source bindings for the two seeds (schema hashes cover the field registry)
INSERT INTO plg_doctpl_data_sources (
    id, tenant_id, template_id, template_version_id, source_key, source_kind, plugin_key, entity_type,
    named_query_id, query_version, schema_hash, cardinality, join_type, join_path, field_aliases,
    field_schema, default_sort, max_rows, timeout_ms, is_required, on_missing, status,
    validation_errors, provenance_policy, is_system_readonly, row_version, created_by, updated_at
) SELECT
    '11111111-1111-4111-8111-111111111121'::uuid, t.tenant_id, '11111111-1111-4111-8111-111111111111'::uuid, '11111111-1111-4111-8111-111111111112'::uuid,
    'employee', 'ENTITY', 'employee', 'Employee',
    'employee.get', 1, '286f6b918939a1838d38efa770a68c7ea4479de7afb547a029ae366d2bdc12c0', 'ONE', NULL,
    '[]'::jsonb, '{}'::jsonb, '[{"fieldId":"employee.full_name","sourceKey":"employee","alias":"full_name","fieldPath":"full_name","fieldType":"STRING","cardinality":"ONE","nullable":true,"sensitivity":"PII","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"employee.employee_code","sourceKey":"employee","alias":"employee_code","fieldPath":"employee_code","fieldType":"STRING","cardinality":"ONE","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"employee.job_title","sourceKey":"employee","alias":"job_title","fieldPath":"job_title","fieldType":"STRING","cardinality":"ONE","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"employee.department_name","sourceKey":"employee","alias":"department_name","fieldPath":"department_name","fieldType":"STRING","cardinality":"ONE","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"employee.hire_date","sourceKey":"employee","alias":"hire_date","fieldPath":"hire_date","fieldType":"DATE","cardinality":"ONE","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"employee.work_email","sourceKey":"employee","alias":"work_email","fieldPath":"work_email","fieldType":"STRING","cardinality":"ONE","nullable":true,"sensitivity":"PII","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"employee.phone","sourceKey":"employee","alias":"phone","fieldPath":"phone","fieldType":"STRING","cardinality":"ONE","nullable":true,"sensitivity":"PII","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"employee.date_of_birth","sourceKey":"employee","alias":"date_of_birth","fieldPath":"date_of_birth","fieldType":"DATE","cardinality":"ONE","nullable":true,"sensitivity":"PII","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"employee.national_id","sourceKey":"employee","alias":"national_id","fieldPath":"national_id","fieldType":"STRING","cardinality":"ONE","nullable":true,"sensitivity":"PII","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"employee.current_address","sourceKey":"employee","alias":"current_address","fieldPath":"current_address","fieldType":"STRING","cardinality":"ONE","nullable":true,"sensitivity":"PII","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false}]'::jsonb, '[]'::jsonb,
    1, 5000, true, 'FAIL', 'VALIDATED',
    '[]'::jsonb, '{"includeRecordIds":true,"includeRowCounts":true,"fingerprintFields":[]}'::jsonb,
    TRUE, 0, '00000000-0000-0000-0000-000000000000'::uuid, NOW()
FROM plg_doctpl_templates t WHERE t.id = '11111111-1111-4111-8111-111111111111'::uuid
ON CONFLICT (tenant_id, template_version_id, source_key) DO NOTHING;
INSERT INTO plg_doctpl_data_sources (
    id, tenant_id, template_id, template_version_id, source_key, source_kind, plugin_key, entity_type,
    named_query_id, query_version, schema_hash, cardinality, join_type, join_path, field_aliases,
    field_schema, default_sort, max_rows, timeout_ms, is_required, on_missing, status,
    validation_errors, provenance_policy, is_system_readonly, row_version, created_by, updated_at
) SELECT
    '11111111-1111-4111-8111-111111111122'::uuid, t.tenant_id, '11111111-1111-4111-8111-111111111111'::uuid, '11111111-1111-4111-8111-111111111112'::uuid,
    'branch', 'ENTITY', 'org-structure', 'Branch',
    'org-structure.branch.list', 1, '1cb8ba7d62be3f93383522b5b651b503005871be58efb2e6fe69aff69470995d', 'ONE', NULL,
    '[]'::jsonb, '{}'::jsonb, '[{"fieldId":"branch.name","sourceKey":"branch","alias":"name","fieldPath":"name","fieldType":"STRING","cardinality":"ONE","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"branch.code","sourceKey":"branch","alias":"code","fieldPath":"code","fieldType":"STRING","cardinality":"ONE","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"branch.phone","sourceKey":"branch","alias":"phone","fieldPath":"phone","fieldType":"STRING","cardinality":"ONE","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"branch.address","sourceKey":"branch","alias":"address","fieldPath":"address","fieldType":"STRING","cardinality":"ONE","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"branch.logo_url","sourceKey":"branch","alias":"logo_url","fieldPath":"logo_url","fieldType":"IMAGE","cardinality":"ONE","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false}]'::jsonb, '[]'::jsonb,
    1, 5000, true, 'EMPTY', 'VALIDATED',
    '[]'::jsonb, '{"includeRecordIds":true,"includeRowCounts":true,"fingerprintFields":[]}'::jsonb,
    TRUE, 0, '00000000-0000-0000-0000-000000000000'::uuid, NOW()
FROM plg_doctpl_templates t WHERE t.id = '11111111-1111-4111-8111-111111111111'::uuid
ON CONFLICT (tenant_id, template_version_id, source_key) DO NOTHING;
INSERT INTO plg_doctpl_data_sources (
    id, tenant_id, template_id, template_version_id, source_key, source_kind, plugin_key, entity_type,
    named_query_id, query_version, schema_hash, cardinality, join_type, join_path, field_aliases,
    field_schema, default_sort, max_rows, timeout_ms, is_required, on_missing, status,
    validation_errors, provenance_policy, is_system_readonly, row_version, created_by, updated_at
) SELECT
    '11111111-1111-4111-8111-111111111123'::uuid, t.tenant_id, '11111111-1111-4111-8111-111111111111'::uuid, '11111111-1111-4111-8111-111111111112'::uuid,
    'employee_assignments', 'ENTITY', 'employee', 'EmployeeAssignment',
    'employee.assignment.list', 1, '807f21fe7af26b8078ba21e73d9792cdad15ec78a3592c7f38cb21cd9406fcf4', 'MANY', 'LEFT',
    '[{"from":"employee_assignments.source_ref","to":"doc.record_id"}]'::jsonb, '{}'::jsonb, '[{"fieldId":"employee_assignments.job_title","sourceKey":"employee_assignments","alias":"job_title","fieldPath":"job_title","fieldType":"STRING","cardinality":"MANY","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"employee_assignments.valid_from","sourceKey":"employee_assignments","alias":"valid_from","fieldPath":"valid_from","fieldType":"DATE","cardinality":"MANY","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"employee_assignments.valid_to","sourceKey":"employee_assignments","alias":"valid_to","fieldPath":"valid_to","fieldType":"DATE","cardinality":"MANY","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"employee_assignments.branch_id","sourceKey":"employee_assignments","alias":"branch_id","fieldPath":"branch_id","fieldType":"STRING","cardinality":"MANY","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false}]'::jsonb, '[{"field":"valid_from","direction":"DESC"}]'::jsonb,
    100, 5000, false, 'EMPTY', 'VALIDATED',
    '[]'::jsonb, '{"includeRecordIds":true,"includeRowCounts":true,"fingerprintFields":[]}'::jsonb,
    TRUE, 0, '00000000-0000-0000-0000-000000000000'::uuid, NOW()
FROM plg_doctpl_templates t WHERE t.id = '11111111-1111-4111-8111-111111111111'::uuid
ON CONFLICT (tenant_id, template_version_id, source_key) DO NOTHING;
INSERT INTO plg_doctpl_data_sources (
    id, tenant_id, template_id, template_version_id, source_key, source_kind, plugin_key, entity_type,
    named_query_id, query_version, schema_hash, cardinality, join_type, join_path, field_aliases,
    field_schema, default_sort, max_rows, timeout_ms, is_required, on_missing, status,
    validation_errors, provenance_policy, is_system_readonly, row_version, created_by, updated_at
) SELECT
    '22222222-2222-4222-8222-222222222231'::uuid, t.tenant_id, '22222222-2222-4222-8222-222222222221'::uuid, '22222222-2222-4222-8222-222222222222'::uuid,
    'form_response', 'FORM', 'form', 'FormResponse',
    'form.response.get', 1, '36384c3230c75fde24588bab80edeede9dc521315e03271b09aea98429552fb5', 'ONE', NULL,
    '[]'::jsonb, '{}'::jsonb, '[{"fieldId":"form_response.id","sourceKey":"form_response","alias":"id","fieldPath":"id","fieldType":"STRING","cardinality":"ONE","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"form_response.form_version","sourceKey":"form_response","alias":"form_version","fieldPath":"form_version","fieldType":"NUMBER","cardinality":"ONE","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"form_response.responder_email","sourceKey":"form_response","alias":"responder_email","fieldPath":"responder_email","fieldType":"STRING","cardinality":"ONE","nullable":true,"sensitivity":"PII","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"form_response.submitted_at","sourceKey":"form_response","alias":"submitted_at","fieldPath":"submitted_at","fieldType":"DATETIME","cardinality":"ONE","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"form_response.status","sourceKey":"form_response","alias":"status","fieldPath":"status","fieldType":"STRING","cardinality":"ONE","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"form_response.answers","sourceKey":"form_response","alias":"answers","fieldPath":"answers","fieldType":"GRID","cardinality":"ONE","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false}]'::jsonb, '[]'::jsonb,
    1, 5000, true, 'FAIL', 'VALIDATED',
    '[]'::jsonb, '{"includeRecordIds":true,"includeRowCounts":true,"fingerprintFields":[]}'::jsonb,
    TRUE, 0, '00000000-0000-0000-0000-000000000000'::uuid, NOW()
FROM plg_doctpl_templates t WHERE t.id = '22222222-2222-4222-8222-222222222221'::uuid
ON CONFLICT (tenant_id, template_version_id, source_key) DO NOTHING;
INSERT INTO plg_doctpl_data_sources (
    id, tenant_id, template_id, template_version_id, source_key, source_kind, plugin_key, entity_type,
    named_query_id, query_version, schema_hash, cardinality, join_type, join_path, field_aliases,
    field_schema, default_sort, max_rows, timeout_ms, is_required, on_missing, status,
    validation_errors, provenance_policy, is_system_readonly, row_version, created_by, updated_at
) SELECT
    '22222222-2222-4222-8222-222222222232'::uuid, t.tenant_id, '22222222-2222-4222-8222-222222222221'::uuid, '22222222-2222-4222-8222-222222222222'::uuid,
    'form_files', 'FORM', 'form', 'FormFile',
    'form.file.get', 1, '00034604f05b061ef0ca191deab40afecf447a5244a4112d5d4d167537a4cce5', 'MANY', 'LEFT',
    '[{"from":"form_files.source_ref","to":"doc.record_id"}]'::jsonb, '{}'::jsonb, '[{"fieldId":"form_files.original_name","sourceKey":"form_files","alias":"original_name","fieldPath":"original_name","fieldType":"STRING","cardinality":"MANY","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"form_files.content_type","sourceKey":"form_files","alias":"content_type","fieldPath":"content_type","fieldType":"STRING","cardinality":"MANY","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"form_files.size_bytes","sourceKey":"form_files","alias":"size_bytes","fieldPath":"size_bytes","fieldType":"NUMBER","cardinality":"MANY","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"form_files.scan_status","sourceKey":"form_files","alias":"scan_status","fieldPath":"scan_status","fieldType":"STRING","cardinality":"MANY","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false}]'::jsonb, '[{"field":"created_at","direction":"ASC"}]'::jsonb,
    100, 5000, false, 'EMPTY', 'VALIDATED',
    '[]'::jsonb, '{"includeRecordIds":true,"includeRowCounts":true,"fingerprintFields":[]}'::jsonb,
    TRUE, 0, '00000000-0000-0000-0000-000000000000'::uuid, NOW()
FROM plg_doctpl_templates t WHERE t.id = '22222222-2222-4222-8222-222222222221'::uuid
ON CONFLICT (tenant_id, template_version_id, source_key) DO NOTHING;
INSERT INTO plg_doctpl_data_sources (
    id, tenant_id, template_id, template_version_id, source_key, source_kind, plugin_key, entity_type,
    named_query_id, query_version, schema_hash, cardinality, join_type, join_path, field_aliases,
    field_schema, default_sort, max_rows, timeout_ms, is_required, on_missing, status,
    validation_errors, provenance_policy, is_system_readonly, row_version, created_by, updated_at
) SELECT
    '22222222-2222-4222-8222-222222222233'::uuid, t.tenant_id, '22222222-2222-4222-8222-222222222221'::uuid, '22222222-2222-4222-8222-222222222222'::uuid,
    'approval', 'WORKFLOW', 'workflow', 'WorkflowInstance',
    'instance.list', 1, 'd31dc43356f39f2958a9339073c3457e7761611082e8e3dbe1b518f306619d36', 'MANY', 'LEFT',
    '[{"from":"approval.source_ref","to":"doc.record_id"}]'::jsonb, '{}'::jsonb, '[{"fieldId":"approval.status","sourceKey":"approval","alias":"status","fieldPath":"status","fieldType":"STRING","cardinality":"MANY","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"approval.completed_at","sourceKey":"approval","alias":"completed_at","fieldPath":"completed_at","fieldType":"DATETIME","cardinality":"MANY","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false},{"fieldId":"approval.step_name","sourceKey":"approval","alias":"step_name","fieldPath":"step_name","fieldType":"STRING","cardinality":"MANY","nullable":true,"sensitivity":"INTERNAL","permission":"doctpl:template:read","formatter":null,"formatterParamsSchema":null,"deprecated":false}]'::jsonb, '[]'::jsonb,
    100, 5000, false, 'EMPTY', 'VALIDATED',
    '[]'::jsonb, '{"includeRecordIds":true,"includeRowCounts":true,"fingerprintFields":[]}'::jsonb,
    TRUE, 0, '00000000-0000-0000-0000-000000000000'::uuid, NOW()
FROM plg_doctpl_templates t WHERE t.id = '22222222-2222-4222-8222-222222222221'::uuid
ON CONFLICT (tenant_id, template_version_id, source_key) DO NOTHING;

-- Tenant policy default (SoD enforced)
INSERT INTO plg_doctpl_tenant_policies (
    tenant_id, sod_mode, mask_public_verify, default_watermark_policy, updated_by, updated_at
)
SELECT tp.tenant_id, 'ENFORCED', FALSE,
       '{"draft":true,"pending":true,"cancelled":true,"copyNumber":true}'::jsonb,
       '00000000-0000-0000-0000-000000000000'::uuid, NOW()
FROM plg_doctpl_templates tp
WHERE tp.id = '11111111-1111-4111-8111-111111111111'::uuid
ON CONFLICT (tenant_id) DO NOTHING;
