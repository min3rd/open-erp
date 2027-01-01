import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface ApiEnvelope<T> {
  success: boolean;
  code: string;
  message: string;
  data: T;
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

@Injectable({ providedIn: 'root' })
export class PurchasingApiService {
  private http = inject(HttpClient);
  private readonly base = '/api/v1/purchasing';

  get<T>(path: string, query?: Record<string, string | number | undefined>): Observable<ApiEnvelope<T>> {
    let params = new HttpParams();
    if (query) {
      for (const [k, v] of Object.entries(query)) {
        if (v !== undefined && v !== null && v !== '') {
          params = params.set(k, String(v));
        }
      }
    }
    return this.http.get<ApiEnvelope<T>>(`${this.base}${path}`, { params });
  }

  post<T>(path: string, body: unknown = {}): Observable<ApiEnvelope<T>> {
    return this.http.post<ApiEnvelope<T>>(`${this.base}${path}`, body);
  }

  put<T>(path: string, body: unknown = {}): Observable<ApiEnvelope<T>> {
    return this.http.put<ApiEnvelope<T>>(`${this.base}${path}`, body);
  }
}
