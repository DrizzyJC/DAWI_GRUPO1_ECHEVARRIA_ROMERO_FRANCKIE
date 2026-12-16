import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { AuthService } from '../../core/auth.service';
import { hoyLocal } from '../../core/fechas';
import { mensajeError } from '../../core/http-utils';
import { Estado } from '../../core/models';
import { MotivoCobroService } from '../../services/motivo-cobro.service';
import { PuestoService } from '../../services/puesto.service';
import { ReporteService } from '../../services/reporte.service';
import { SocioService } from '../../services/socio.service';

interface Resumen {
  cobradoHoy: number;
  pagosHoy: number;
  deudaPendiente: number;
  itemsPendientes: number;
  sociosActivos: number;
  puestosActivos: number;
  motivos: number;
}

interface Paso {
  ruta: string;
  icono: string;
  titulo: string;
  detalle: string;
}

@Component({
  selector: 'app-inicio',
  imports: [CurrencyPipe, DatePipe, RouterLink],
  templateUrl: './inicio.html',
})
export class Inicio {
  private readonly auth = inject(AuthService);

  protected readonly hoy = new Date();
  protected readonly resumen = signal<Resumen | null>(null);
  protected readonly error = signal<string | null>(null);

  protected readonly saludo = (() => {
    const hora = new Date().getHours();
    return hora < 12 ? 'Buenos días' : hora < 19 ? 'Buenas tardes' : 'Buenas noches';
  })();

  protected readonly primerNombre = computed(() => (this.auth.sesion()?.nombreCompleto ?? '').split(' ')[0]);

  protected readonly pasos = computed<Paso[]>(() => {
    const pasos: Paso[] = [];
    if (this.auth.esAdministrador()) {
      if (this.resumen()?.motivos === 0) {
        pasos.push({
          ruta: '/motivos',
          icono: 'bi-tags',
          titulo: 'Cree su primer motivo de cobro',
          detalle: 'Cuota ordinaria, vigilancia, limpieza… Sin motivos no se pueden generar deudas.',
        });
      }
      pasos.push({
        ruta: '/deudas',
        icono: 'bi-receipt',
        titulo: 'Generar deudas',
        detalle: 'Una deuda individual, un cargo para varios puestos o un archivo con muchas deudas.',
      });
    }
    pasos.push(
      { ruta: '/pagos', icono: 'bi-cash-coin', titulo: 'Registrar un pago', detalle: 'Busque al socio, marque lo que paga y entregue la constancia.' },
      { ruta: '/cuentas', icono: 'bi-journal-text', titulo: 'Consultar un estado de cuenta', detalle: 'Qué debe y qué pagó un socio, puesto por puesto.' },
      { ruta: '/reportes', icono: 'bi-clipboard-data', titulo: 'Emitir un reporte', detalle: 'Caja del día y deudas por socio, listos para imprimir o exportar.' },
    );
    return pasos;
  });

  constructor() {
    const reportes = inject(ReporteService);
    const socios = inject(SocioService);
    const puestos = inject(PuestoService);
    const motivos = inject(MotivoCobroService);

    forkJoin({
      caja: reportes.cajaDiario(hoyLocal()),
      deudas: reportes.deudasPorSocio(),
      socios: socios.listar({ estado: Estado.ACTIVO, size: 1 }),
      puestos: puestos.listar({ estado: Estado.ACTIVO, size: 1 }),
      motivos: motivos.listar(),
    }).subscribe({
      next: (r) =>
        this.resumen.set({
          cobradoHoy: r.caja.totalGeneral,
          pagosHoy: r.caja.cantidadPagos,
          deudaPendiente: r.deudas.totalGeneral,
          itemsPendientes: r.deudas.cantidadItems,
          sociosActivos: r.socios.totalElements,
          puestosActivos: r.puestos.totalElements,
          motivos: r.motivos.length,
        }),
      error: (e: unknown) => this.error.set(mensajeError(e)),
    });
  }
}
