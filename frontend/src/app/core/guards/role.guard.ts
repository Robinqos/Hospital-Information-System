import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthService } from '../services/auth.service';
import { Role } from '../../shared/models/auth.model';

export const roleGuard: CanActivateFn = (route) => {

  const authService = inject(AuthService);
  const router = inject(Router);

  const currentRole = authService.role();
  const allowedRoles = route.data['roles'] as Role[] | undefined;

  if (!authService.isAuthenticated()) {
    return router.createUrlTree(['/login']);
  }

  if (currentRole && allowedRoles?.includes(currentRole)) {
    return true;
  }

  return router.createUrlTree(['/dashboard']);
};
