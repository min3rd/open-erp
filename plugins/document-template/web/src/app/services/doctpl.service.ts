import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL, ApiResponse, ApiService } from '@shared';
import {
  AuditLineageItem,
  BatchJob,
  BrandAsset,
  DataSourceCatalogItem,
  DataSourcePreview,
  EmailLog,
  ExecutionPlan,
  ListData,
  MailChannel,
  MergeDataSourceDescriptor,
  MergeFieldTree,
  OutputSnapshot,
  PagedData,
  Policy,
  QrVerifyResult,
  RuntimeParamBinding,
  TemplateDetail,
  TemplateSummary,
  TemplateVersion,
} from '../models/doctpl.model';

const RUNTIME_PREFIX = '/api/v1/plugins/runtime/document-template';
const API_PREFIX = '/api/v1/doctpl';

@Injectable({ providedIn: 'root' })
export class DoctplService {
  private api = inject(ApiService);
  private http = inject(HttpClient);
  private staticBase = inject(API_BASE_URL);
  private runtimeOrigin = '';

  setRuntimeOrigin(origin: string): void {
    this.runtimeOrigin = (origin ?? '').replace(/\/$/, '');
  }

  private url(path: string): string {
    const root = this.staticBase
      ? `${this.staticBase}${RUNTIME_PREFIX}`
      : `${this.runtimeOrigin}${RUNTIME_PREFIX}`;
    return `${root}${API_PREFIX}${path}`;
  }

  // -------------------------------------------------------------- templates

  listTemplates(params: Record<string, string | number>): Observable<ApiResponse<PagedData<TemplateSummary>>> {
    return this.api.get<PagedData<TemplateSummary>>(this.url(`/templates${this.query(params)}`));
  }

  getTemplate(id: string, versionId?: string): Observable<ApiResponse<TemplateDetail>> {
    return this.api.get<TemplateDetail>(
      this.url(`/templates/${id}${versionId ? `?version_id=${encodeURIComponent(versionId)}` : ''}`),
    );
  }

  createTemplate(payload: Record<string, unknown>): Observable<ApiResponse<TemplateDetail>> {
    return this.api.post<TemplateDetail>(this.url('/templates'), payload);
  }

  updateTemplate(id: string, payload: Record<string, unknown>): Observable<ApiResponse<TemplateDetail>> {
    return this.api.put<TemplateDetail>(this.url(`/templates/${id}`), payload);
  }

  cloneOverride(id: string, payload: Record<string, unknown>): Observable<ApiResponse<TemplateDetail>> {
    return this.api.post<TemplateDetail>(this.url(`/templates/${id}/clone-override`), payload);
  }

  archiveTemplate(id: string, reason: string): Observable<ApiResponse<TemplateDetail>> {
    return this.api.post<TemplateDetail>(this.url(`/templates/${id}/archive`), { reason });
  }

  createVersion(id: string, payload: Record<string, unknown>): Observable<ApiResponse<TemplateVersion>> {
    return this.api.post<TemplateVersion>(this.url(`/templates/${id}/versions`), payload);
  }

  updateVersion(id: string, versionId: string, payload: Record<string, unknown>): Observable<ApiResponse<TemplateVersion>> {
    return this.api.put<TemplateVersion>(this.url(`/templates/${id}/versions/${versionId}`), payload);
  }

  uploadOffice(id: string, versionId: string, file: File, changeNote = ''): Observable<ApiResponse<unknown>> {
    const body = new FormData();
    body.append('file', file, file.name);
    body.append('change_note', changeNote);
    return this.api.postForm<unknown>(this.url(`/templates/${id}/versions/${versionId}/upload-office`), body);
  }

  officeSession(id: string, versionId: string, payload: Record<string, unknown>): Observable<ApiResponse<unknown>> {
    return this.api.post<unknown>(this.url(`/templates/${id}/versions/${versionId}/office-session`), payload);
  }

  syncFromOffice(id: string, versionId: string, payload: Record<string, unknown>): Observable<ApiResponse<unknown>> {
    return this.api.post<unknown>(this.url(`/templates/${id}/versions/${versionId}/sync-from-office`), payload);
  }

  validateVersion(id: string, versionId: string): Observable<ApiResponse<{ valid: boolean; unresolved_tags: string[]; source_diagnostics: unknown[] }>> {
    return this.api.post(this.url(`/templates/${id}/versions/${versionId}/validate`), {});
  }

  submitVersion(id: string, versionId: string, comment = ''): Observable<ApiResponse<unknown>> {
    return this.api.post<unknown>(this.url(`/templates/${id}/versions/${versionId}/submit`), { comment });
  }

  diffTemplate(id: string, fromVersionId?: string, toVersionId?: string): Observable<ApiResponse<unknown>> {
    return this.api.get<unknown>(this.url(
      `/templates/${id}/diff${this.query({ from_version_id: fromVersionId ?? '', to_version_id: toVersionId ?? '' })}`,
    ));
  }

  // ------------------------------------------------------------ merge fields

  mergeFields(versionId?: string, entityType?: string): Observable<ApiResponse<MergeFieldTree>> {
    return this.api.get<MergeFieldTree>(
      this.url(`/merge-fields${this.query({ template_version_id: versionId ?? '', entity_type: entityType ?? '' })}`),
    );
  }

  // ------------------------------------------------------------ data sources

  dataSourceCatalog(params: Record<string, string | number> = {}): Observable<ApiResponse<PagedData<DataSourceCatalogItem>>> {
    return this.api.get<PagedData<DataSourceCatalogItem>>(this.url(`/data-source-catalog${this.query(params)}`));
  }

  listDataSources(templateId: string, versionId: string): Observable<ApiResponse<PagedData<MergeDataSourceDescriptor>>> {
    return this.api.get<PagedData<MergeDataSourceDescriptor>>(
      this.url(`/templates/${templateId}/versions/${versionId}/data-sources?size=200`),
    );
  }

  createDataSource(templateId: string, versionId: string, payload: Record<string, unknown>): Observable<ApiResponse<MergeDataSourceDescriptor>> {
    return this.api.post<MergeDataSourceDescriptor>(
      this.url(`/templates/${templateId}/versions/${versionId}/data-sources`), payload,
    );
  }

  updateDataSource(templateId: string, versionId: string, sourceKey: string, payload: Record<string, unknown>): Observable<ApiResponse<MergeDataSourceDescriptor>> {
    return this.api.put<MergeDataSourceDescriptor>(
      this.url(`/templates/${templateId}/versions/${versionId}/data-sources/${sourceKey}`), payload,
    );
  }

  deleteDataSource(templateId: string, versionId: string, sourceKey: string): Observable<ApiResponse<unknown>> {
    return this.api.delete<unknown>(
      this.url(`/templates/${templateId}/versions/${versionId}/data-sources/${sourceKey}`),
    );
  }

  validateDataSources(templateId: string, versionId: string): Observable<ApiResponse<ExecutionPlan>> {
    return this.api.post<ExecutionPlan>(
      this.url(`/templates/${templateId}/versions/${versionId}/data-sources/validate`), {},
    );
  }

  previewDataSource(templateId: string, versionId: string, payload: Record<string, unknown>): Observable<ApiResponse<DataSourcePreview>> {
    return this.api.post<DataSourcePreview>(
      this.url(`/templates/${templateId}/versions/${versionId}/data-sources/preview`), payload,
    );
  }

  // --------------------------------------------------------------- preview

  previewDocument(templateId: string, versionId: string, payload: Record<string, unknown>): Observable<Blob> {
    return this.http.post(this.url(`/templates/${templateId}/versions/${versionId}/preview`), payload, {
      responseType: 'blob',
    });
  }

  // --------------------------------------------------------------- outputs

  renderOutput(payload: Record<string, unknown>): Observable<ApiResponse<OutputSnapshot>> {
    return this.api.post<OutputSnapshot>(this.url('/outputs/render'), payload);
  }

  listOutputs(params: Record<string, string | number>): Observable<ApiResponse<PagedData<OutputSnapshot>>> {
    return this.api.get<PagedData<OutputSnapshot>>(this.url(`/outputs${this.query(params)}`));
  }

  getOutput(snapshotId: string): Observable<ApiResponse<OutputSnapshot>> {
    return this.api.get<OutputSnapshot>(this.url(`/outputs/${snapshotId}`));
  }

  downloadUrl(snapshotId: string): Observable<ApiResponse<{ url: string; expires_at: string; sha256_hash: string }>> {
    return this.api.post(this.url(`/outputs/${snapshotId}/download-url`), { reason: 'UI download' });
  }

  revokeOutput(snapshotId: string, reason: string): Observable<ApiResponse<unknown>> {
    return this.api.post<unknown>(this.url(`/outputs/${snapshotId}/revoke`), { reason });
  }

  requestReprint(payload: Record<string, unknown>): Observable<ApiResponse<unknown>> {
    return this.api.post<unknown>(this.url('/outputs/reprint-override'), payload);
  }

  listReprints(): Observable<ApiResponse<PagedData<unknown>>> {
    return this.api.get<PagedData<unknown>>(this.url('/reprint-overrides?size=100'));
  }

  verifyToken(token: string): Observable<ApiResponse<QrVerifyResult>> {
    return this.api.get<QrVerifyResult>(this.url(`/verify/${encodeURIComponent(token)}`));
  }

  // ----------------------------------------------------------------- email

  previewEmail(payload: Record<string, unknown>): Observable<ApiResponse<{ subject: string; body_html: string; attachments: string[] }>> {
    return this.api.post(this.url('/emails/preview'), payload);
  }

  sendEmail(payload: Record<string, unknown>): Observable<ApiResponse<EmailLog>> {
    return this.api.post<EmailLog>(this.url('/emails/send'), payload);
  }

  listEmails(params: Record<string, string | number>): Observable<ApiResponse<PagedData<EmailLog>>> {
    return this.api.get<PagedData<EmailLog>>(this.url(`/emails${this.query(params)}`));
  }

  resendEmail(id: string, payload: Record<string, unknown> = {}): Observable<ApiResponse<EmailLog>> {
    return this.api.post<EmailLog>(this.url(`/emails/${id}/resend`), payload);
  }

  // ----------------------------------------------------------------- batch

  createBatch(payload: Record<string, unknown>): Observable<ApiResponse<BatchJob>> {
    return this.api.post<BatchJob>(this.url('/batch-jobs'), payload);
  }

  listBatches(params: Record<string, string | number> = {}): Observable<ApiResponse<PagedData<BatchJob>>> {
    return this.api.get<PagedData<BatchJob>>(this.url(`/batch-jobs${this.query(params)}`));
  }

  retryBatch(id: string): Observable<ApiResponse<BatchJob>> {
    return this.api.post<BatchJob>(this.url(`/batch-jobs/${id}/retry`), {});
  }

  // ------------------------------------------------------------- approvals

  decideVersion(id: string, decision: 'APPROVE' | 'REJECT', comment = ''): Observable<ApiResponse<unknown>> {
    return this.api.post<unknown>(this.url(`/approvals/template-version/${id}/decide`), { decision, comment });
  }

  decideReprint(id: string, decision: 'APPROVE' | 'REJECT', comment = ''): Observable<ApiResponse<unknown>> {
    return this.api.post<unknown>(this.url(`/approvals/reprint-override/${id}/decide`), { decision, comment });
  }

  // ---------------------------------------------------------------- audit

  auditLineage(params: Record<string, string | number>): Observable<ApiResponse<PagedData<AuditLineageItem>>> {
    return this.api.get<PagedData<AuditLineageItem>>(this.url(`/audit/lineage${this.query(params)}`));
  }

  // -------------------------------------------------------------- settings

  mailChannels(): Observable<ApiResponse<ListData<MailChannel>>> {
    return this.api.get<ListData<MailChannel>>(this.url('/mail-channels'));
  }

  saveMailChannel(payload: Record<string, unknown>, id?: string): Observable<ApiResponse<MailChannel>> {
    return id
      ? this.api.put<MailChannel>(this.url(`/mail-channels/${id}`), payload)
      : this.api.post<MailChannel>(this.url('/mail-channels'), payload);
  }

  policy(): Observable<ApiResponse<Policy>> {
    return this.api.get<Policy>(this.url('/settings/policy'));
  }

  updateSodPolicy(payload: Record<string, unknown>): Observable<ApiResponse<Policy>> {
    return this.api.put<Policy>(this.url('/settings/policy/sod'), payload);
  }

  brandAssets(): Observable<ApiResponse<ListData<BrandAsset>>> {
    return this.api.get<ListData<BrandAsset>>(this.url('/brand-assets'));
  }

  uploadBrandAsset(file: File, assetType: string, scopeLevel: string, branchId = '', name = ''): Observable<ApiResponse<BrandAsset>> {
    const body = new FormData();
    body.append('file', file, file.name);
    body.append('asset_type', assetType);
    body.append('scope_level', scopeLevel);
    body.append('branch_id', branchId);
    body.append('name', name || file.name);
    return this.api.postForm<BrandAsset>(this.url('/brand-assets'), body);
  }

  paramBindings(): Observable<ApiResponse<ListData<RuntimeParamBinding>>> {
    return this.api.get<ListData<RuntimeParamBinding>>(this.url('/runtime-param-bindings'));
  }

  saveParamBinding(payload: Record<string, unknown>): Observable<ApiResponse<RuntimeParamBinding>> {
    return this.api.put<RuntimeParamBinding>(this.url('/runtime-param-bindings'), payload);
  }

  private query(params: Record<string, string | number>): string {
    const entries = Object.entries(params)
      .filter(([, value]) => value !== undefined && value !== null && `${value}` !== '');
    if (!entries.length) return '';
    return `?${entries.map(([key, value]) => `${encodeURIComponent(key)}=${encodeURIComponent(String(value))}`).join('&')}`;
  }
}
