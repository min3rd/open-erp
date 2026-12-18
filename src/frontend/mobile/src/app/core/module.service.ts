import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';
import {
  ApiResponse,
  ListData,
  ModulePlatform,
  ModuleSummary,
  ModuleUiManifest,
} from '@shared';

@Injectable({
  providedIn: 'root'
})
export class ModuleService {
  private api = inject(ApiService);

  /** `GET /api/v1/modules` — tenant module discovery list (10 modules). */
  list(): Observable<ApiResponse<ListData<ModuleSummary>>> {
    return this.api.get<ListData<ModuleSummary>>('/api/v1/modules');
  }

  /** `GET /api/v1/modules/ui-manifest` — active modules/screens/slots for mobile. */
  uiManifest(platform: ModulePlatform = 'mobile'): Observable<ApiResponse<ModuleUiManifest>> {
    return this.api.get<ModuleUiManifest>(`/api/v1/modules/ui-manifest?platform=${platform}`);
  }
}
