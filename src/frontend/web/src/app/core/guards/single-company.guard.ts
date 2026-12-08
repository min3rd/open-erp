import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { map } from 'rxjs';
import { DeploymentService } from '@shared';

/** Sprint 20 / DES-UI-S20-001 §3.3: tenant selection is SaaS-only. */
export const singleCompanyGuard: CanActivateFn = () => {
  const deployment = inject(DeploymentService);
  const router = inject(Router);
  return deployment.load().pipe(
    map((context) => context.single_company
      ? router.createUrlTree(['/dashboard'])
      : true)
  );
};
