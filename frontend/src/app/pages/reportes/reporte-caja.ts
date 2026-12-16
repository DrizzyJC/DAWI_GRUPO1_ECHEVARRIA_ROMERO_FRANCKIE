import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, ElementRef, inject, signal, viewChild } from '@angular/core';
import { environment } from '../../../environments/environment';
import { descargarBlob, descargarCsv } from '../../core/descargas';
import { hoyLocal } from '../../core/fechas';
import { imprimirElemento } from '../../core/imprimir';
import { mensajeError } from '../../core/http-utils';
import { ETIQUETA_MEDIO_PAGO, ReporteCaja } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { FormatoExportacion, ReporteService } from '../../services/reporte.service';

@Component({
  selector: 'app-reporte-caja',
  imports: [CurrencyPipe, DatePipe],
  templateUrl: './reporte-caja.html',
})
export class ReporteCajaDiario {
  private readonly reportes = inject(ReporteService);
  private readonly toast = inject(ToastService);

  protected readonly demo = environment.useMock;
  protected readonly hoy = hoyLocal();
  protected readonly etiquetaMedio = ETIQUETA_MEDIO_PAGO;
  protected readonly fecha = signal(hoyLocal());
  protected readonly datos = signal<ReporteCaja | null>(null);
  protected readonly cargando = signal(false);
  protected readonly error = signal<string | null>(null);
  private readonly area = viewChild<ElementRef<HTMLElement>>('area');
  private turno = 0;

  constructor() {
    this.consultar();
  }

  protected cambiarFecha(valor: string): void {
    if (!valor) return;
    this.fecha.set(valor);
    this.consultar();
  }

  private consultar(): void {
    const turno = ++this.turno;
    this.cargando.set(true);
    this.error.set(null);
    this.reportes.cajaDiario(this.fecha()).subscribe({
      next: (datos) => {
        if (turno !== this.turno) return;
        this.datos.set(datos);
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        if (turno !== this.turno) return;
        this.error.set(mensajeError(e));
        this.cargando.set(false);
      },
    });
  }

  protected exportar(formato: FormatoExportacion): void {
    const datos = this.datos();
    if (!datos) return;
    if (this.demo) {
      if (formato === 'pdf') {
        const elemento = this.area()?.nativeElement;
        if (elemento) imprimirElemento(elemento, `Caja del día ${datos.fecha}`);
      } else {
        descargarCsv(this.filasCsv(datos), `caja-diario-${datos.fecha}.csv`);
      }
      return;
    }
    this.reportes.exportar('caja-diario', formato, { fecha: datos.fecha }).subscribe({
      next: (respuesta) => {
        if (respuesta.body) descargarBlob(respuesta.body, `caja-diario-${datos.fecha}.${formato === 'pdf' ? 'pdf' : 'xlsx'}`);
      },
      error: (e: unknown) => this.toast.error(mensajeError(e)),
    });
  }

  private filasCsv(d: ReporteCaja): (string | number)[][] {
    return [
      ['Caja del día', d.fecha],
      [],
      ['Hora', 'Titular', 'Medio de pago', 'Ítems', 'Cajero', 'Total (S/)'],
      ...d.pagos.map((p) => [p.hora, p.titular, ETIQUETA_MEDIO_PAGO[p.medioPago], p.cantidadItems, p.usuario, p.total.toFixed(2)]),
      [],
      ['Total del día', '', '', '', '', d.totalGeneral.toFixed(2)],
      [],
      ['Por medio de pago', 'Pagos', 'Total (S/)'],
      ...d.porMedioPago.map((m) => [ETIQUETA_MEDIO_PAGO[m.medioPago], m.cantidad, m.total.toFixed(2)]),
      [],
      ['Por cajero', 'Pagos', 'Total (S/)'],
      ...d.porUsuario.map((u) => [u.usuario, u.cantidad, u.total.toFixed(2)]),
    ];
  }
}
