import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { map } from 'rxjs';
import { DeploymentService } from '@shared';

/** Sprint 20 / DES-UI-S20-001 §3.3: hide/block registration in SINGLE_COMPANY. */
export const registrationEnabledGuard: CanActivateFn = () => {
  const deployment = inject(DeploymentService);
  const router = inject(Router);
  return deployment.load().pipe(
    map((context) => context.registration_enabled
      ? true
      : router.createUrlTree(['/login'], { queryParams: { notice: 'registration_disabled' } }))
  );
};
