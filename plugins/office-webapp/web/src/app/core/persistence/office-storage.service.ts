import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { API_BASE_URL } from '@shared';
import { Observable, map } from 'rxjs';

export interface OfficeDocumentMeta {
  id: string;
  title: string;
  original_filename: string;
  file_extension: string;
  doc_type: string;
  mime_type: string;
  size_bytes: number;
  checksum_sha256?: string;
  current_version: number;
  status: string;
  created_by?: string;
  updated_by?: string;
  created_at?: string;
  updated_at?: string;
  deleted_at?: string | null;
}

export interface OfficeDocumentVersion {
  id: string;
  document_id: string;
  version_number: number;
  size_bytes: number;
  checksum_sha256: string;
  change_note?: string | null;
  created_by?: string;
  created_at?: string;
}

export interface OfficeDocumentPermission {
  id: string;
  document_id: string;
  subject_type: string;
  subject_id: string;
  permission: string;
  created_at?: string;
}

export interface PagedData<T> {
  items: T[];
  page: number;
  size: number;
  total_items: number;
  total_pages: number;
}

interface Envelope<T> {
  success: boolean;
  code: string;
  data: T;
}

interface ListData<T> {
  items: T[];
}

@Injectable({ providedIn: 'root' })
export class OfficeStorageService {
  private readonly http = inject(HttpClient);
  private readonly apiBase = inject(API_BASE_URL, { optional: true }) ?? '';

  private url(path = ''): string {
    const cleanBase = this.apiBase.replace(/\/$/, '');
    const prefix = cleanBase
      ? `${cleanBase}/api/v1/plugins/runtime/office-webapp`
      : '/api/v1/plugins/runtime/office-webapp';
    return `${prefix}/api/v1/office/documents${path}`;
  }

  listPage(options?: {
    page?: number;
    size?: number;
    doc_type?: string;
    search?: string;
  }): Observable<PagedData<OfficeDocumentMeta>> {
    let params = new HttpParams()
      .set('page', String(options?.page ?? 0))
      .set('size', String(options?.size ?? 20));
    if (options?.doc_type) params = params.set('doc_type', options.doc_type);
    if (options?.search) params = params.set('search', options.search);
    return this.http.get<Envelope<PagedData<OfficeDocumentMeta>>>(this.url(), { params })
      .pipe(map((response) => response.data ?? { items: [], page: 0, size: 20, total_items: 0, total_pages: 0 }));
  }

  list(): Observable<OfficeDocumentMeta[]> {
    return this.listPage({ page: 0, size: 100 }).pipe(map((page) => page.items ?? []));
  }

  get(id: string): Observable<OfficeDocumentMeta> {
    return this.http.get<Envelope<OfficeDocumentMeta>>(this.url(`/${encodeURIComponent(id)}`))
      .pipe(map((response) => response.data));
  }

  versions(id: string): Observable<OfficeDocumentVersion[]> {
    return this.http.get<Envelope<ListData<OfficeDocumentVersion>>>(this.url(`/${encodeURIComponent(id)}/versions`))
      .pipe(map((response) => response.data?.items ?? []));
  }

  content(id: string, version?: number): Observable<ArrayBuffer> {
    let params = new HttpParams();
    if (version !== undefined && version !== null) params = params.set('version', version);
    return this.http.get(this.url(`/${encodeURIComponent(id)}/content`), {
      params,
      responseType: 'arraybuffer',
    });
  }

  create(meta: Partial<OfficeDocumentMeta>): Observable<OfficeDocumentMeta> {
    return this.http.post<Envelope<OfficeDocumentMeta>>(this.url(), meta)
      .pipe(map((response) => response.data));
  }

  update(id: string, patch: { title?: string; status?: string }): Observable<OfficeDocumentMeta> {
    return this.http.patch<Envelope<OfficeDocumentMeta>>(this.url(`/${encodeURIComponent(id)}`), patch)
      .pipe(map((response) => response.data));
  }

  delete(id: string): Observable<OfficeDocumentMeta> {
    return this.http.delete<Envelope<OfficeDocumentMeta>>(this.url(`/${encodeURIComponent(id)}`))
      .pipe(map((response) => response.data));
  }

  saveContent(id: string, bytes: Uint8Array, fileName: string, expectedVersion: number): Observable<OfficeDocumentMeta> {
    const form = new FormData();
    form.append('file', new Blob([bytes as BlobPart]), fileName);
    form.append('expected_version', String(expectedVersion));
    return this.http.put<Envelope<OfficeDocumentMeta>>(this.url(`/${encodeURIComponent(id)}/content`), form)
      .pipe(map((response) => response.data));
  }

  permissions(id: string): Observable<OfficeDocumentPermission[]> {
    return this.http.get<Envelope<ListData<OfficeDocumentPermission>>>(
      this.url(`/${encodeURIComponent(id)}/permissions`))
      .pipe(map((response) => response.data?.items ?? []));
  }

  share(id: string, subjectId: string, permission: string, subjectType = 'USER'): Observable<OfficeDocumentPermission> {
    return this.http.post<Envelope<OfficeDocumentPermission>>(
      this.url(`/${encodeURIComponent(id)}/permissions`),
      {
        subject_type: subjectType,
        subject_id: subjectId,
        permission,
      },
    ).pipe(map((response) => response.data));
  }

  revoke(id: string, permissionId: string): Observable<{ id: string; revoked: boolean }> {
    return this.http.delete<Envelope<{ id: string; revoked: boolean }>>(
      this.url(`/${encodeURIComponent(id)}/permissions/${encodeURIComponent(permissionId)}`))
      .pipe(map((response) => response.data));
  }
}
