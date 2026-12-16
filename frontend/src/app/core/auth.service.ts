import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, map, tap } from 'rxjs';
import { API_URL } from './http-utils';
import { LoginResponse, Rol } from './models';

export interface Sesion {
  token: string;
  username: string;
  nombreCompleto: string;
  rol: Rol;
  expira: number;
}

const CLAVE_SESION = 'mercagestion.sesion';

function vencimientoDe(token: string): number {
  try {
    const carga = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const datos = JSON.parse(atob(carga)) as { exp?: number };
    if (typeof datos.exp === 'number') return datos.exp * 1000;
  } catch {
  }
  return Date.now() + 60 * 60 * 1000;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly _sesion = signal<Sesion | null>(this.leerSesion());

  readonly sesion = this._sesion.asReadonly();
  readonly esAdministrador = computed(() => this._sesion()?.rol === Rol.ADMINISTRADOR);

  login(username: string, password: string): Observable<Sesion> {
    return this.http.post<LoginResponse>(`${API_URL}/auth/login`, { username, password }).pipe(
      map((r) => ({
        token: r.token,
        username: r.username,
        nombreCompleto: r.nombreCompleto,
        rol: r.rol,
        expira: vencimientoDe(r.token),
      })),
      tap((sesion) => {
        sessionStorage.setItem(CLAVE_SESION, JSON.stringify(sesion));
        this._sesion.set(sesion);
      }),
    );
  }

  cambiarPassword(actual: string, nueva: string): Observable<string> {
    return this.http.put(`${API_URL}/auth/password`, { actual, nueva }, { responseType: 'text' });
  }

  logout(): void {
    sessionStorage.removeItem(CLAVE_SESION);
    this._sesion.set(null);
    void this.router.navigateByUrl('/login');
  }

  token(): string | null {
    const sesion = this._sesion();
    return sesion && sesion.expira > Date.now() ? sesion.token : null;
  }

  vigente(): boolean {
    return this.token() !== null;
  }

  tieneRol(...roles: Rol[]): boolean {
    const sesion = this._sesion();
    return !!sesion && roles.includes(sesion.rol);
  }

  private leerSesion(): Sesion | null {
    try {
      const texto = sessionStorage.getItem(CLAVE_SESION);
      return texto ? (JSON.parse(texto) as Sesion) : null;
    } catch {
      return null;
    }
  }
}
