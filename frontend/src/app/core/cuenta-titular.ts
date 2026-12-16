import { signal } from '@angular/core';
import { Router } from '@angular/router';
import { DeudaService } from '../services/deuda.service';
import { mensajeError } from './http-utils';
import { EstadoCuenta, Titular } from './models';

export class CuentaTitular {
  readonly cuenta = signal<EstadoCuenta | null>(null);
  readonly cargando = signal(false);
  readonly error = signal<string | null>(null);

  private actual?: string;
  private turno = 0;

  constructor(
    private readonly deudas: DeudaService,
    private readonly router: Router,
  ) {}

  static parametro(titular: Titular): string {
    return titular.socioId === null ? 'asociacion' : String(titular.socioId);
  }

  elegir(titular: Titular): void {
    void this.router.navigate([], { queryParams: { titular: CuentaTitular.parametro(titular) }, queryParamsHandling: 'merge' });
  }

  limpiar(): void {
    void this.router.navigate([], { queryParams: { titular: null }, queryParamsHandling: 'merge' });
  }

  cargar(parametro: string | undefined): void {
    this.actual = parametro;
    this.error.set(null);
    if (!parametro) {
      this.cuenta.set(null);
      return;
    }
    if (parametro !== 'asociacion' && !/^\d+$/.test(parametro)) {
      this.cuenta.set(null);
      this.error.set('El titular indicado no es válido.');
      return;
    }
    const llamada = parametro === 'asociacion' ? this.deudas.estadoCuentaAsociacion() : this.deudas.estadoCuentaSocio(Number(parametro));
    const turno = ++this.turno;
    this.cargando.set(true);
    llamada.subscribe({
      next: (cuenta) => {
        if (turno !== this.turno) return;
        this.cuenta.set(cuenta);
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        if (turno !== this.turno) return;
        this.cuenta.set(null);
        this.error.set(mensajeError(e));
        this.cargando.set(false);
      },
    });
  }

  recargar(): void {
    this.cargar(this.actual);
  }
}
