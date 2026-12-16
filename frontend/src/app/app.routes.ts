import { Routes } from '@angular/router';
import { authGuard, rolGuard, sinSesionGuard } from './core/auth.guard';
import { Rol } from './core/models';
import { Shell } from './layout/shell';

const soloAdministrador = [rolGuard(Rol.ADMINISTRADOR)];

export const routes: Routes = [
  {
    path: 'login',
    title: 'Ingresar - MercaGestión',
    canActivate: [sinSesionGuard],
    loadComponent: () => import('./pages/login/login').then((m) => m.Login),
  },
  {
    path: '',
    component: Shell,
    canActivate: [authGuard],
    children: [
      {
        path: '',
        pathMatch: 'full',
        title: 'Inicio - MercaGestión',
        loadComponent: () => import('./pages/inicio/inicio').then((m) => m.Inicio),
      },
      {
        path: 'cuentas',
        title: 'Estado de cuenta - MercaGestión',
        loadComponent: () => import('./pages/cuentas/cuentas').then((m) => m.Cuentas),
      },
      {
        path: 'pagos',
        title: 'Registrar pago - MercaGestión',
        loadComponent: () => import('./pages/pagos/pagos').then((m) => m.Pagos),
      },
      {
        path: 'reportes',
        title: 'Reportes - MercaGestión',
        loadComponent: () => import('./pages/reportes/reportes').then((m) => m.Reportes),
      },
      {
        path: 'deudas',
        title: 'Generar deudas - MercaGestión',
        canActivate: soloAdministrador,
        loadComponent: () => import('./pages/deudas/deudas').then((m) => m.Deudas),
      },
      {
        path: 'socios',
        title: 'Socios - MercaGestión',
        canActivate: soloAdministrador,
        loadComponent: () => import('./pages/socios/socios').then((m) => m.Socios),
      },
      {
        path: 'puestos',
        title: 'Puestos - MercaGestión',
        canActivate: soloAdministrador,
        loadComponent: () => import('./pages/puestos/puestos').then((m) => m.Puestos),
      },
      {
        path: 'motivos',
        title: 'Motivos de cobro - MercaGestión',
        canActivate: soloAdministrador,
        loadComponent: () => import('./pages/motivos/motivos').then((m) => m.Motivos),
      },
      {
        path: 'usuarios',
        title: 'Usuarios - MercaGestión',
        canActivate: soloAdministrador,
        loadComponent: () => import('./pages/usuarios/usuarios').then((m) => m.Usuarios),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
