import { Injectable, computed, signal } from '@angular/core';
import { isValidWorkingContextId } from '@shared';

/** Runtime values supplied by the Core host when it mounts the web component. */
@Injectable({ providedIn: 'root' })
export class InventoryRuntimeService {
  readonly readOnly = signal(false);
  /** Screen key supplied by the host route (route data wins when absent). */
  readonly screenKey = signal('');
  /** Empty when the host proxies `/api` on the same origin. */
  readonly apiBaseUrl = signal('');
  /** Effective session identity used to scope the working context store. */
  readonly tenantId = signal('');
  readonly userId = signal('');
  readonly identityReady = computed(
    () => isValidWorkingContextId(this.tenantId()) && isValidWorkingContextId(this.userId()),
  );
}
