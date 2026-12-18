import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL, ApiResponse, ApiService, ListData } from '@shared';
import { FormDefinition, FormResponse, FormSummary } from './form.model';

@Injectable({ providedIn: 'root' })
export class FormService {
  private api = inject(ApiService);
  private http = inject(HttpClient);
  private staticBase = inject(API_BASE_URL);
  /** API origin supplied by the host when the module runs cross-origin (mobile). */
  private runtimeOrigin = signal('');

  setRuntimeOrigin(origin: string): void {
    this.runtimeOrigin.set((origin ?? '').replace(/\/$/, ''));
  }

  private apiBase(): string {
    return (this.staticBase || this.runtimeOrigin() || '').replace(/\/$/, '');
  }

  private url(path: string): string {
    return `${this.apiBase()}${path}`;
  }

  private bearerHeaders(token: string): HttpHeaders {
    return new HttpHeaders({ Authorization: `Bearer ${token}` });
  }

  list(): Observable<ApiResponse<ListData<FormDefinition>>> {
    return this.api.get<ListData<FormDefinition>>(this.url('/api/v1/form/forms'));
  }

  get(id: string): Observable<ApiResponse<FormDefinition>> {
    return this.api.get<FormDefinition>(this.url(`/api/v1/form/forms/${id}`));
  }

  create(payload: Record<string, unknown>): Observable<ApiResponse<FormDefinition>> {
    return this.api.post<FormDefinition>(this.url('/api/v1/form/forms'), payload);
  }

  update(id: string, payload: Record<string, unknown>): Observable<ApiResponse<FormDefinition>> {
    return this.api.put<FormDefinition>(this.url(`/api/v1/form/forms/${id}`), payload);
  }

  publish(
    id: string,
    options: { captcha?: string; close_at?: string; response_limit?: number } = {},
  ): Observable<ApiResponse<FormDefinition>> {
    const params = new URLSearchParams();
    if (options.captcha) params.set('captcha', options.captcha);
    if (options.close_at) params.set('close_at', options.close_at);
    if (options.response_limit != null) {
      params.set('response_limit', String(options.response_limit));
    }
    const query = params.toString();
    return this.api.post<FormDefinition>(
      this.url(`/api/v1/form/forms/${id}/publish${query ? `?${query}` : ''}`),
      {},
    );
  }

  close(id: string): Observable<ApiResponse<FormDefinition>> {
    return this.api.post<FormDefinition>(this.url(`/api/v1/form/forms/${id}/close`), {});
  }

  responses(formId: string): Observable<ApiResponse<ListData<FormResponse>>> {
    return this.api.get<ListData<FormResponse>>(
      this.url(`/api/v1/form/forms/${formId}/responses`),
    );
  }

  summary(formId: string): Observable<ApiResponse<FormSummary>> {
    return this.api.get<FormSummary>(this.url(`/api/v1/form/forms/${formId}/summary`));
  }

  exportCsv(formId: string): Observable<Blob> {
    return this.http.get(this.url(`/api/v1/form/forms/${formId}/responses/export`), {
      responseType: 'blob',
    });
  }

  getCatalogTypes(): Observable<ApiResponse<ListData<{ code: string; name: string }>>> {
    return this.api.get<ListData<{ code: string; name: string }>>(
      this.url('/api/v1/form/catalog/types'),
    );
  }

  getCatalogOptions(
    type: string,
    token?: string,
  ): Observable<ApiResponse<ListData<{ code: string; name: string; name_en?: string; parent_code?: string }>>> {
    if (token) {
      return this.http.get<ApiResponse<ListData<{ code: string; name: string; name_en?: string; parent_code?: string }>>>(
        `${this.apiBase()}/api/v1/form/public/catalog/options/${encodeURIComponent(type)}`,
        { headers: this.bearerHeaders(token) },
      );
    }
    return this.api.get<ListData<{ code: string; name: string; name_en?: string; parent_code?: string }>>(
      this.url(`/api/v1/form/catalog/options/${encodeURIComponent(type)}`),
    );
  }

  testExternalApi(url: string, method = 'GET'): Observable<unknown> {
    return this.http.request(method, url);
  }

  // ---- Public (anonymous) fill surface ---------------------------------

  publicView(slug: string, token: string): Observable<ApiResponse<Record<string, unknown>>> {
    return this.http.get<ApiResponse<Record<string, unknown>>>(
      `${this.apiBase()}/api/v1/form/public/forms/${encodeURIComponent(slug)}`,
      { headers: this.bearerHeaders(token) },
    );
  }

  publicSubmit(
    slug: string,
    token: string,
    payload: { answers: Record<string, unknown>; responder_email?: string; idempotency_key: string },
  ): Observable<ApiResponse<FormResponse>> {
    return this.http.post<ApiResponse<FormResponse>>(
      `${this.apiBase()}/api/v1/form/public/forms/${encodeURIComponent(slug)}/responses`,
      payload,
      { headers: this.bearerHeaders(token) },
    );
  }

  publicUpload(
    slug: string,
    token: string,
    file: File,
  ): Observable<ApiResponse<{ file_id: string; url: string; original_name: string }>> {
    const body = new FormData();
    body.append('file', file, file.name);
    body.append('file_name', file.name);
    body.append('content_type', file.type || 'application/octet-stream');
    return this.http.post<ApiResponse<{ file_id: string; url: string; original_name: string }>>(
      `${this.apiBase()}/api/v1/form/public/forms/${encodeURIComponent(slug)}/files`,
      body,
      { headers: this.bearerHeaders(token) },
    );
  }
}
