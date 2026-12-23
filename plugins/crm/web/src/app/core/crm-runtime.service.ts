import { Injectable, computed, signal } from '@angular/core';
import { isValidWorkingContextId } from '@shared';

/** Runtime values supplied by the Core host when it mounts the web component. */
@Injectable({ providedIn: 'root' })
export class CrmRuntimeService {
  readonly readOnly = signal(false);
  /** Screen key derived from the host route (used by the nav). */
  readonly screenKey = signal('');
  /** Empty when the host proxies `/api` on the same origin. */
  readonly apiBaseUrl = signal('');
  /** Effective session identity used to scope the working context store. */
  readonly tenantId = signal('');
  readonly userId = signal('');
  /** Permissions supplied by the host context (optional; JWT is the fallback). */
  readonly hostPermissions = signal<string[] | null>(null);
  readonly identityReady = computed(
    () => isValidWorkingContextId(this.tenantId()) && isValidWorkingContextId(this.userId()),
  );
}
