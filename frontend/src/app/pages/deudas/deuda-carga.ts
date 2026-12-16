import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { descargarCsv } from '../../core/descargas';
import { soles } from '../../core/formato';
import { mensajeError } from '../../core/http-utils';
import { ErrorCarga, LoteResponse } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { DeudaService } from '../../services/deuda.service';

const esErrorCarga = (cuerpo: unknown): cuerpo is ErrorCarga =>
  typeof cuerpo === 'object' && cuerpo !== null && Array.isArray((cuerpo as ErrorCarga).errores);

@Component({
  selector: 'app-deuda-carga',
  templateUrl: './deuda-carga.html',
})
export class DeudaCarga {
  private readonly api = inject(DeudaService);
  private readonly toast = inject(ToastService);

  protected readonly archivo = signal<File | null>(null);
  protected readonly subiendo = signal(false);
  protected readonly resultado = signal<LoteResponse | null>(null);
  protected readonly fallo = signal<ErrorCarga | null>(null);
  protected readonly soles = soles;

  protected elegir(evento: Event): void {
    const entrada = evento.target as HTMLInputElement;
    this.archivo.set(entrada.files?.[0] ?? null);
    this.resultado.set(null);
    this.fallo.set(null);
  }

  protected descargarPlantilla(): void {
    descargarCsv(
      [
        ['puesto', 'motivo', 'descripcion', 'importe'],
        ['A-001', 'Cuota ordinaria', 'Cuota de enero', '30.00'],
        ['A-002', 'Vigilancia', 'Vigilancia de enero', '15.50'],
      ],
      'plantilla-carga-deudas.csv',
    );
  }

  protected cargar(): void {
    const archivo = this.archivo();
    if (!archivo) return;
    this.subiendo.set(true);
    this.resultado.set(null);
    this.fallo.set(null);
    this.api.cargarArchivo(archivo).subscribe({
      next: (lote) => {
        this.resultado.set(lote);
        this.subiendo.set(false);
        this.toast.ok(`Se registraron ${lote.totalItems} ${lote.totalItems === 1 ? 'cargo' : 'cargos'} por ${soles(lote.totalImporte)}.`);
      },
      error: (e: unknown) => {
        this.subiendo.set(false);
        this.fallo.set(
          e instanceof HttpErrorResponse && esErrorCarga(e.error) ? e.error : { mensaje: mensajeError(e), errores: [] },
        );
      },
    });
  }
}
