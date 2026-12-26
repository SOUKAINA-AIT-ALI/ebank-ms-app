import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth';

export const roleGuard = (...roles: ('CLIENT' | 'ADVISOR')[]): CanActivateFn => async () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  await auth.initialize();
  if (!auth.authenticated()) {
    if (auth.error()) return false;
    await auth.login();
    return false;
  }
  return roles.some((role) => auth.hasRole(role)) || router.createUrlTree(['/forbidden']);
};
