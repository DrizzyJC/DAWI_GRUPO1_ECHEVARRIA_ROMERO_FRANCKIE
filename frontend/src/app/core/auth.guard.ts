import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { Rol } from './models';
import { ToastService } from './toast.service';

export const authGuard: CanActivateFn = (_ruta, estado) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.vigente() ? true : router.createUrlTree(['/login'], { queryParams: { volver: estado.url } });
};

export const sinSesionGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.vigente() ? router.createUrlTree(['/']) : true;
};

export const rolGuard =
  (...roles: Rol[]): CanActivateFn =>
  () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    const toast = inject(ToastService);
    if (auth.tieneRol(...roles)) return true;
    toast.error('Su rol no tiene acceso a esa sección.');
    return router.createUrlTree(['/']);
  };
