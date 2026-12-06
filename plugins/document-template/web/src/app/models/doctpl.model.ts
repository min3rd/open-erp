/** Sprint 16 document-template models. JSON is snake_case (ApiResponse contract). */

export const TEMPLATE_SCOPE_LEVELS = ['SYSTEM', 'TENANT', 'BRANCH'] as const;
export type TemplateScopeLevel = (typeof TEMPLATE_SCOPE_LEVELS)[number];

export const TEMPLATE_DESIGNER_MODES = ['OFFICE_FILE', 'VISUAL_PRINT', 'VISUAL_LABEL'] as const;
export type TemplateDesignerMode = (typeof TEMPLATE_DESIGNER_MODES)[number];

export const TEMPLATE_VERSION_STATUSES = ['DRAFT', 'PENDING_APPROVAL', 'PUBLISHED', 'REJECTED', 'ARCHIVED'] as const;
export type TemplateVersionStatus = (typeof TEMPLATE_VERSION_STATUSES)[number];

export const PAPER_PRESETS = ['A4', 'A5', 'K80', 'K58', 'LABEL_MM'] as const;
export type PaperPreset = (typeof PAPER_PRESETS)[number];

export const DOCUMENT_FORMATS = ['PDF', 'DOCX', 'XLSX', 'HTML'] as const;
export type DocumentFormat = (typeof DOCUMENT_FORMATS)[number];

export const MERGE_SOURCE_KINDS = ['ENTITY', 'FORM', 'WORKFLOW', 'PARAM', 'COMPUTED'] as const;
export type MergeSourceKind = (typeof MERGE_SOURCE_KINDS)[number];

export const MERGE_CARDINALITIES = ['ONE', 'MANY'] as const;
export type MergeCardinality = (typeof MERGE_CARDINALITIES)[number];

export const MERGE_JOIN_TYPES = ['INNER', 'LEFT'] as const;
export type MergeJoinType = (typeof MERGE_JOIN_TYPES)[number];

export const MERGE_MISSING_POLICIES = ['FAIL', 'EMPTY'] as const;
export type MergeMissingPolicy = (typeof MERGE_MISSING_POLICIES)[number];

export const MERGE_DATA_SOURCE_STATUSES = ['DRAFT', 'VALIDATED', 'STALE', 'DISABLED'] as const;
export type MergeDataSourceStatus = (typeof MERGE_DATA_SOURCE_STATUSES)[number];

export const MERGE_FIELD_TYPES = [
  'STRING', 'NUMBER', 'DECIMAL', 'BOOLEAN', 'DATE', 'DATETIME', 'ENUM',
  'IMAGE', 'SIGNATURE', 'GRID', 'JSON',
] as const;
export type MergeFieldType = (typeof MERGE_FIELD_TYPES)[number];

export const MERGE_SENSITIVITY_LEVELS = ['PUBLIC', 'INTERNAL', 'PII', 'FINANCIAL', 'SECRET'] as const;
export type MergeSensitivityLevel = (typeof MERGE_SENSITIVITY_LEVELS)[number];

export const EMAIL_DELIVERY_STATUSES = [
  'QUEUED', 'SENDING', 'SENT', 'DELIVERED', 'FAILED', 'BOUNCED', 'COMPLAINT',
] as const;
export type EmailDeliveryStatus = (typeof EMAIL_DELIVERY_STATUSES)[number];

export const BATCH_JOB_STATUSES = ['QUEUED', 'PROCESSING', 'COMPLETED', 'PARTIAL_FAILED', 'FAILED'] as const;
export type BatchJobStatus = (typeof BATCH_JOB_STATUSES)[number];

export const BATCH_JOB_TYPES = ['MERGED_PDF', 'BULK_ZIP'] as const;
export type BatchJobType = (typeof BATCH_JOB_TYPES)[number];

export const MAIL_PROVIDER_TYPES = ['SYSTEM_DEFAULT', 'SMTP', 'SENDGRID', 'AWS_SES', 'MAILGUN', 'POSTMARK'] as const;
export type MailProviderType = (typeof MAIL_PROVIDER_TYPES)[number];

export const WATERMARK_TYPES = ['NONE', 'DRAFT', 'PENDING_APPROVAL', 'CANCELLED', 'COPY_N'] as const;
export type WatermarkType = (typeof WATERMARK_TYPES)[number];

export type VisualElementType =
  | 'TEXT'
  | 'FIELD'
  | 'TABLE'
  | 'IMAGE'
  | 'SIGNATURE'
  | 'BARCODE'
  | 'LINE'
  | 'BOX'
  | 'PAGE_NUMBER'
  | 'PAGE_BREAK';

export interface VisualColumn {
  field: string;
  label: string;
  widthMm: number;
  align: 'left' | 'center' | 'right';
  format?: string;
}

export interface VisualSignatureColumn {
  title: string;
  subtitle: string;
}

export interface VisualElement {
  id: string;
  type: VisualElementType;
  xMm: number;
  yMm: number;
  widthMm: number;
  heightMm: number;
  text?: string;
  label?: string;
  binding?: string;
  fontSizePt?: number;
  bold?: boolean;
  italic?: boolean;
  align?: 'left' | 'center' | 'right';
  color?: string;
  columns?: VisualColumn[] | VisualSignatureColumn[];
  headerRepeat?: boolean;
  showHeader?: boolean;
  rowHeightMm?: number;
  keepTogether?: boolean;
  symbology?: 'CODE_128' | 'CODE_39' | 'EAN_13' | 'QR' | 'VIETQR';
}

export interface VisualBand {
  id: string;
  type: 'HEADER' | 'BODY' | 'FOOTER';
  heightMm: number;
  repeatOnEveryPage?: boolean;
  elements: VisualElement[];
}

export interface VisualPageConfig {
  preset: PaperPreset;
  widthMm: number;
  heightMm: number;
  orientation: 'portrait' | 'landscape';
  marginMm: { top: number; right: number; bottom: number; left: number };
}

export interface VisualLayout {
  version: number;
  page: VisualPageConfig;
  bands: VisualBand[];
}

export interface TemplateSummary {
  template_id: string;
  template_code: string;
  name: string;
  module_code: string;
  entity_type: string;
  form_id?: string | null;
  scope_level: TemplateScopeLevel;
  branch_id?: string | null;
  branch_name?: string | null;
  lang: string;
  designer_mode: TemplateDesignerMode;
  paper_preset: PaperPreset;
  active_version_id?: string | null;
  active_version_number?: number | null;
  version_status?: TemplateVersionStatus | null;
  source_format?: string | null;
  system_readonly?: boolean;
  status: string;
  updated_at?: string | null;
}

export interface TemplateVersion {
  version_id: string;
  template_id: string;
  version_number: number;
  version_status: TemplateVersionStatus;
  source_format?: string | null;
  source_sha256?: string | null;
  linked_office_doc_id?: string | null;
  linked_office_doc_version?: number | null;
  visual_layout?: VisualLayout | null;
  paper_config?: VisualPageConfig | null;
  signature_config?: Record<string, unknown> | null;
  watermark_policy?: Record<string, unknown> | null;
  email_template_config?: EmailTemplateConfig | null;
  merge_fields_used?: string[] | null;
  validation_errors?: Diagnostic[] | null;
  published_at?: string | null;
  updated_at?: string | null;
}

export interface TemplateDetail {
  summary: TemplateSummary;
  versions: TemplateVersion[];
  overrides?: TemplateVersion[];
  resolved_from?: string | null;
  capabilities?: string[];
}

export interface EmailTemplateConfig {
  subject?: string;
  bodyHtml?: string;
}

export interface Diagnostic {
  code: string;
  source_key?: string | null;
  field_path?: string | null;
  severity?: string;
  params?: Record<string, unknown> | null;
}

export interface MergeFieldDescriptor {
  field_id: string;
  source_key: string;
  alias: string;
  field_path: string;
  field_type: MergeFieldType;
  cardinality: MergeCardinality;
  nullable: boolean;
  sensitivity: MergeSensitivityLevel;
  permission: string;
  formatter?: string | null;
  formatter_params_schema?: Record<string, unknown> | null;
  deprecated: boolean;
}

export interface MergeFieldGroup {
  source_key: string;
  source_kind: MergeSourceKind;
  plugin_key: string;
  entity_type: string;
  named_query_id: string;
  query_version: number;
  schema_hash: string;
  cardinality: MergeCardinality;
  status: MergeDataSourceStatus;
  fields: MergeFieldDescriptor[];
}

export interface FormatterDescriptor {
  code: string;
  label_key: string;
  params_schema?: Record<string, unknown> | null;
}

export interface MergeFieldTree {
  sources: MergeFieldGroup[];
  formatters: FormatterDescriptor[];
  diagnostics: Diagnostic[];
}

export interface JoinPathStep {
  from: string;
  to: string;
}

export interface SortSpec {
  field: string;
  direction: 'ASC' | 'DESC';
}

export interface ProvenancePolicy {
  include_record_ids?: boolean;
  include_row_counts?: boolean;
  fingerprint_fields?: string[];
}

export interface MergeDataSourceDescriptor {
  id: string;
  template_version_id: string;
  source_key: string;
  source_kind: MergeSourceKind;
  plugin_key: string;
  entity_type: string;
  named_query_id: string;
  query_version: number;
  schema_hash: string;
  cardinality: MergeCardinality;
  join_type?: MergeJoinType | null;
  join_path: JoinPathStep[];
  field_aliases: Record<string, string>;
  field_schema: MergeFieldDescriptor[];
  default_sort: SortSpec[];
  max_rows: number;
  timeout_ms: number;
  required: boolean;
  on_missing: MergeMissingPolicy;
  status: MergeDataSourceStatus;
  validation_errors: Diagnostic[];
  provenance_policy?: ProvenancePolicy | null;
  row_version: number;
  updated_at?: string | null;
}

export interface DataSourceCatalogItem {
  plugin_key: string;
  entity_type: string;
  display_name: string;
  named_query_id: string;
  query_version: number;
  schema_hash: string;
  cardinality_hint: MergeCardinality;
  source_kind: MergeSourceKind;
  required_permissions: string[];
  available: boolean;
  unavailable_reason?: string | null;
  fields: MergeFieldDescriptor[];
}

export interface DataSourcePreview {
  source_key: string;
  fields: MergeFieldDescriptor[];
  row_count: number;
  sample_rows: Array<Record<string, unknown>>;
  provenance?: Record<string, unknown> | null;
  diagnostics: Diagnostic[];
}

export interface ExecutionPlan {
  plan_id: string;
  template_version_id: string;
  as_of: string;
  query_manifest_version: string;
  sources: unknown[];
  total_row_budget: number;
  plan_hash: string;
  diagnostics: Diagnostic[];
  valid: boolean;
}

export interface OutputSnapshot {
  snapshot_id: string;
  source_doc_code?: string | null;
  source_entity_type: string;
  source_record_id: string;
  template_id: string;
  template_code?: string | null;
  template_version_number: number;
  output_format: DocumentFormat;
  action_mode: string;
  watermark_applied: WatermarkType;
  copy_number: number;
  official_original: boolean;
  page_count: number;
  sha256_hash: string;
  signed_download_url?: string | null;
  provenance_manifest?: Record<string, unknown> | null;
  created_at?: string | null;
  created_by_name?: string | null;
}

export interface SignedUrl {
  url: string;
  expires_at: string;
  expires_in_seconds: number;
  sha256_hash: string;
}

export interface EmailLog {
  email_log_id: string;
  snapshot_id: string;
  trigger_mode: string;
  source_entity_type: string;
  source_record_id: string;
  to_addresses: string[];
  cc_addresses: string[];
  subject: string;
  body_html: string;
  status: EmailDeliveryStatus;
  retry_count: number;
  provider_message_id?: string | null;
  error_code?: string | null;
  error_detail?: string | null;
  bounce_type?: string | null;
  bounce_reason?: string | null;
  sent_at?: string | null;
  delivered_at?: string | null;
  created_at?: string | null;
}

export interface BatchJob {
  job_id: string;
  job_type: BatchJobType;
  entity_type: string;
  template_code?: string | null;
  output_format: string;
  total_count: number;
  processed_count: number;
  failed_count: number;
  status: BatchJobStatus;
  duplex_padding: boolean;
  error_items?: unknown[] | null;
  signed_download_url?: string | null;
  expires_at?: string | null;
  created_at?: string | null;
}

export interface Policy {
  sod_mode: 'ENFORCED' | 'RELAXED_SINGLE_APPROVER';
  active_approver_count: number;
  can_relax_sod: boolean;
  sod_relaxed_reason?: string | null;
  mask_public_verify: boolean;
  updated_at?: string | null;
}

export interface MailChannel {
  id: string;
  scope_level: TemplateScopeLevel;
  branch_id?: string | null;
  provider_type: MailProviderType;
  webhook_url?: string | null;
  supports_bounce_webhook: boolean;
  has_secret: boolean;
  sender_name: string;
  sender_email: string;
  status: string;
  updated_at?: string | null;
}

export interface BrandAsset {
  id: string;
  scope_level: TemplateScopeLevel;
  branch_id?: string | null;
  asset_type: 'LOGO' | 'STAMP' | 'SIGNATURE';
  name: string;
  sha256_hash: string;
  mime_type: string;
  status: string;
  signed_url?: string | null;
  created_at?: string | null;
}

export interface RuntimeParamBinding {
  id: string;
  template_code: string;
  entity_type: string;
  scope_level: TemplateScopeLevel;
  branch_id?: string | null;
  form_id: string;
  pinned_form_version?: number | null;
  system_locked_fields?: unknown[] | null;
  active: boolean;
  updated_at?: string | null;
}

export interface AuditLineageItem {
  event_type: string;
  occurred_at: string;
  actor?: string | null;
  snapshot_id?: string | null;
  sha256_hash?: string | null;
  metadata?: Record<string, unknown> | null;
}

export interface QrVerifyResult {
  status: 'VALID' | 'STALE_MODIFIED' | 'SOURCE_CANCELLED' | 'REVOKED' | 'INVALID_TOKEN';
  document_code?: string | null;
  source_status?: string | null;
  issued_at?: string | null;
  verified_at?: string | null;
  masked_fields?: Record<string, unknown> | null;
  warnings?: string[];
}

export interface PagedData<T> {
  items: T[];
  page: number;
  size: number;
  total_items: number;
  total_pages: number;
}

export interface ListData<T> {
  items: T[];
}

export interface PreviewSample {
  sources: Record<string, unknown>;
  provenance?: Record<string, unknown>;
  diagnostics: Diagnostic[];
}

export const PAPER_DIMENSIONS: Record<PaperPreset, { widthMm: number; heightMm: number }> = {
  A4: { widthMm: 210, heightMm: 297 },
  A5: { widthMm: 148, heightMm: 210 },
  K80: { widthMm: 80, heightMm: 200 },
  K58: { widthMm: 58, heightMm: 200 },
  LABEL_MM: { widthMm: 100, heightMm: 80 },
};
