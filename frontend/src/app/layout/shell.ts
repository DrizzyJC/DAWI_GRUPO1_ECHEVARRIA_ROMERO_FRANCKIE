import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { environment } from '../../environments/environment';
import { AuthService } from '../core/auth.service';
import { ConfirmService } from '../core/confirm.service';
import { restablecerDb } from '../core/mock/mock-db';
import { ETIQUETA_ROL, Rol } from '../core/models';
import { CambiarPassword } from './cambiar-password';

interface Enlace {
  ruta: string;
  texto: string;
  icono: string;
  roles: Rol[];
}

interface Grupo {
  titulo: string;
  enlaces: Enlace[];
}

const ADMIN = [Rol.ADMINISTRADOR];
const AMBOS = [Rol.ADMINISTRADOR, Rol.CAJERO];

const GRUPOS: Grupo[] = [
  { titulo: '', enlaces: [{ ruta: '/', texto: 'Inicio', icono: 'bi-house-door', roles: AMBOS }] },
  {
    titulo: 'Caja',
    enlaces: [
      { ruta: '/pagos', texto: 'Registrar pago', icono: 'bi-cash-coin', roles: AMBOS },
      { ruta: '/cuentas', texto: 'Estado de cuenta', icono: 'bi-journal-text', roles: AMBOS },
      { ruta: '/reportes', texto: 'Reportes', icono: 'bi-clipboard-data', roles: AMBOS },
    ],
  },
  {
    titulo: 'Cobranza',
    enlaces: [
      { ruta: '/deudas', texto: 'Generar deudas', icono: 'bi-receipt', roles: ADMIN },
      { ruta: '/motivos', texto: 'Motivos de cobro', icono: 'bi-tags', roles: ADMIN },
    ],
  },
  {
    titulo: 'Padrón',
    enlaces: [
      { ruta: '/socios', texto: 'Socios', icono: 'bi-people', roles: ADMIN },
      { ruta: '/puestos', texto: 'Puestos', icono: 'bi-shop', roles: ADMIN },
    ],
  },
  { titulo: 'Sistema', enlaces: [{ ruta: '/usuarios', texto: 'Usuarios', icono: 'bi-person-gear', roles: ADMIN }] },
];

@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, CambiarPassword],
  templateUrl: './shell.html',
})
export class Shell {
  protected readonly auth = inject(AuthService);
  private readonly confirm = inject(ConfirmService);

  protected readonly demo = environment.useMock;
  protected readonly etiquetaRol = ETIQUETA_ROL;
  protected readonly menuAbierto = signal(false);
  protected readonly menuUsuario = signal(false);
  protected readonly cambiandoClave = signal(false);

  protected readonly grupos = computed(() => {
    const rol = this.auth.sesion()?.rol;
    return GRUPOS.map((g) => ({ titulo: g.titulo, enlaces: g.enlaces.filter((e) => !!rol && e.roles.includes(rol)) })).filter(
      (g) => g.enlaces.length > 0,
    );
  });

  protected salir(): void {
    this.menuUsuario.set(false);
    this.auth.logout();
  }

  protected abrirClave(): void {
    this.menuUsuario.set(false);
    this.cambiandoClave.set(true);
  }

  protected async restablecer(): Promise<void> {
    const acepta = await this.confirm.pedir({
      titulo: 'Restablecer datos de demostración',
      mensaje: 'Se borrarán los socios, deudas y pagos que registró en este navegador y volverán los datos de ejemplo.',
      confirmar: 'Restablecer datos',
      peligro: true,
    });
    if (!acepta) return;
    restablecerDb();
    this.auth.logout();
    location.reload();
  }
}
