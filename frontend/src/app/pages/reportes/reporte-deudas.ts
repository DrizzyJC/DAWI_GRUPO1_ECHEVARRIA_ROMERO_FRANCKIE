import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, ElementRef, inject, signal, viewChild } from '@angular/core';
import { environment } from '../../../environments/environment';
import { descargarBlob, descargarCsv } from '../../core/descargas';
import { imprimirElemento } from '../../core/imprimir';
import { mensajeError } from '../../core/http-utils';
import { ReporteDeudas, Titular } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { FormatoExportacion, ReporteService } from '../../services/reporte.service';
import { SocioPicker } from '../../shared/socio-picker';

@Component({
  selector: 'app-reporte-deudas',
  imports: [CurrencyPipe, DatePipe, SocioPicker],
  templateUrl: './reporte-deudas.html',
})
export class ReporteDeudasPorSocio {
  private readonly reportes = inject(ReporteService);
  private readonly toast = inject(ToastService);

  protected readonly demo = environment.useMock;
  protected readonly socioSel = signal<Titular | null>(null);
  protected readonly datos = signal<ReporteDeudas | null>(null);
  protected readonly cargando = signal(false);
  protected readonly error = signal<string | null>(null);
  private readonly area = viewChild<ElementRef<HTMLElement>>('area');
  private turno = 0;

  constructor() {
    this.consultar();
  }

  protected elegir(titular: Titular): void {
    this.socioSel.set(titular);
    this.consultar();
  }

  protected limpiar(): void {
    this.socioSel.set(null);
    this.consultar();
  }

  private consultar(): void {
    const turno = ++this.turno;
    this.cargando.set(true);
    this.error.set(null);
    this.reportes.deudasPorSocio(this.socioSel()?.socioId ?? undefined).subscribe({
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
    const sufijo = datos.generadoEn.slice(0, 10);
    if (this.demo) {
      if (formato === 'pdf') {
        const elemento = this.area()?.nativeElement;
        if (elemento) imprimirElemento(elemento, `Deudas por socio ${sufijo}`);
      } else {
        descargarCsv(this.filasCsv(datos), `deudas-por-socio-${sufijo}.csv`);
      }
      return;
    }
    this.reportes.exportar('deudas-por-socio', formato, { socioId: this.socioSel()?.socioId ?? undefined }).subscribe({
      next: (respuesta) => {
        if (respuesta.body) descargarBlob(respuesta.body, `deudas-por-socio-${sufijo}.${formato === 'pdf' ? 'pdf' : 'xlsx'}`);
      },
      error: (e: unknown) => this.toast.error(mensajeError(e)),
    });
  }

  private filasCsv(d: ReporteDeudas): (string | number)[][] {
    const filas: (string | number)[][] = [['Socio', 'DNI', 'Puesto', 'Motivo', 'Descripción', 'Fecha de emisión', 'Importe (S/)']];
    for (const socio of d.socios) {
      for (const puesto of socio.puestos) {
        for (const item of puesto.items) {
          filas.push([socio.titular.nombre, socio.titular.dni ?? '', puesto.puestoCodigo, item.motivo, item.descripcion ?? '', item.fechaEmision, item.importe.toFixed(2)]);
        }
      }
    }
    filas.push([], ['Total pendiente', '', '', '', '', '', d.totalGeneral.toFixed(2)]);
    return filas;
  }
}
