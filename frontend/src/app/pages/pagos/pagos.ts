import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, ElementRef, computed, effect, inject, input, signal, untracked, viewChild } from '@angular/core';
import { Router } from '@angular/router';
import { CuentaTitular } from '../../core/cuenta-titular';
import { imprimirElemento } from '../../core/imprimir';
import { soles, r2 } from '../../core/formato';
import { mensajeError } from '../../core/http-utils';
import { ETIQUETA_MEDIO_PAGO, EstadoItem, MedioPago, PagoResponse } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { DeudaService } from '../../services/deuda.service';
import { PagoService } from '../../services/pago.service';
import { Modal } from '../../shared/modal';
import { SocioPicker } from '../../shared/socio-picker';

@Component({
  selector: 'app-pagos',
  imports: [CurrencyPipe, DatePipe, Modal, SocioPicker],
  templateUrl: './pagos.html',
})
export class Pagos {
  private readonly api = inject(PagoService);
  private readonly toast = inject(ToastService);

  readonly titular = input<string>();

  protected readonly cuentaTitular = new CuentaTitular(inject(DeudaService), inject(Router));
  protected readonly medios = Object.values(MedioPago);
  protected readonly MedioPago = MedioPago;
  protected readonly etiquetaMedio = ETIQUETA_MEDIO_PAGO;
  protected readonly etiquetaCorta: Record<MedioPago, string> = {
    [MedioPago.EFECTIVO]: 'Efectivo',
    [MedioPago.BILLETERA]: 'Billetera',
    [MedioPago.TRANSFERENCIA]: 'Transferencia',
  };

  protected readonly seleccion = signal<ReadonlySet<number>>(new Set<number>());
  protected readonly medio = signal<MedioPago>(MedioPago.EFECTIVO);
  protected readonly nroOperacion = signal('');
  protected readonly registrando = signal(false);
  protected readonly constancia = signal<PagoResponse | null>(null);
  private readonly constanciaEl = viewChild<ElementRef<HTMLElement>>('constanciaEl');

  protected readonly pendientes = computed(
    () => this.cuentaTitular.cuenta()?.items.filter((i) => i.estado === EstadoItem.PENDIENTE) ?? [],
  );
  protected readonly elegidos = computed(() => this.pendientes().filter((i) => this.seleccion().has(i.id)));
  protected readonly total = computed(() => r2(this.elegidos().reduce((suma, i) => suma + i.importe, 0)));
  protected readonly todosMarcados = computed(() => this.pendientes().length > 0 && this.elegidos().length === this.pendientes().length);

  constructor() {
    effect(() => {
      const parametro = this.titular();
      untracked(() => {
        this.seleccion.set(new Set<number>());
        this.cuentaTitular.cargar(parametro);
      });
    });
  }

  protected alternar(id: number): void {
    this.seleccion.update((actual) => {
      const nuevo = new Set(actual);
      if (nuevo.has(id)) nuevo.delete(id);
      else nuevo.add(id);
      return nuevo;
    });
  }

  protected marcarTodos(marcar: boolean): void {
    this.seleccion.set(marcar ? new Set(this.pendientes().map((i) => i.id)) : new Set<number>());
  }

  protected registrar(): void {
    const ids = this.elegidos().map((i) => i.id);
    if (ids.length === 0 || this.registrando()) return;
    this.registrando.set(true);
    this.api
      .registrar({
        itemIds: ids,
        medioPago: this.medio(),
        nroOperacion: this.medio() === MedioPago.EFECTIVO ? null : this.nroOperacion().trim() || null,
      })
      .subscribe({
        next: (pago) => {
          this.registrando.set(false);
          this.constancia.set(pago);
          this.seleccion.set(new Set<number>());
          this.nroOperacion.set('');
          this.cuentaTitular.recargar();
          this.toast.ok(`Pago registrado por ${soles(pago.total)}.`);
        },
        error: (e: unknown) => {
          this.registrando.set(false);
          this.seleccion.set(new Set<number>());
          this.cuentaTitular.recargar();
          this.toast.error(mensajeError(e));
        },
      });
  }

  protected numeroConstancia(pago: PagoResponse): string {
    return String(pago.id).padStart(6, '0');
  }

  protected imprimir(pago: PagoResponse): void {
    const elemento = this.constanciaEl()?.nativeElement;
    if (elemento) imprimirElemento(elemento, `Constancia de pago ${this.numeroConstancia(pago)}`);
  }
}
