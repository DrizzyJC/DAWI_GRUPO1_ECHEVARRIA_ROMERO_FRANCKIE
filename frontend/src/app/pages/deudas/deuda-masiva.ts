import { Component, computed, inject, input, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ConfirmService } from '../../core/confirm.service';
import { hoyLocal } from '../../core/fechas';
import { aplicarFiltroMasivo } from '../../core/filtros';
import { invalido } from '../../core/formularios';
import { r2, soles } from '../../core/formato';
import { mensajeError } from '../../core/http-utils';
import { FiltroMasivo, MotivoCobro, Puesto, Titular } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { DeudaService } from '../../services/deuda.service';
import { SocioPicker } from '../../shared/socio-picker';

@Component({
  selector: 'app-deuda-masiva',
  imports: [ReactiveFormsModule, SocioPicker],
  templateUrl: './deuda-masiva.html',
})
export class DeudaMasiva {
  readonly motivos = input.required<MotivoCobro[]>();
  readonly puestos = input.required<Puesto[]>();

  private readonly fb = inject(NonNullableFormBuilder);
  private readonly api = inject(DeudaService);
  private readonly toast = inject(ToastService);
  private readonly confirm = inject(ConfirmService);

  protected readonly FiltroMasivo = FiltroMasivo;
  protected readonly hoy = hoyLocal();
  protected readonly socioSel = signal<Titular | null>(null);
  protected readonly seleccion = signal<ReadonlySet<number>>(new Set<number>());
  protected readonly intentado = signal(false);
  protected readonly enviando = signal(false);
  protected readonly errorForm = signal<string | null>(null);

  protected readonly form = this.fb.group({
    motivoCobroId: [0, Validators.min(1)],
    importe: this.fb.control<number | null>(null, [Validators.required, Validators.min(0.01)]),
    descripcion: ['', Validators.maxLength(150)],
    fechaEmision: [hoyLocal(), Validators.required],
    filtro: [FiltroMasivo.TODOS as FiltroMasivo],
    sector: [''],
  });
  private readonly cambios = toSignal(this.form.valueChanges, { initialValue: this.form.getRawValue() });

  protected readonly sectores = computed(() => [...new Set(this.puestos().map((p) => p.sector))].sort((a, b) => a.localeCompare(b, 'es')));

  protected readonly alcance = computed(() => {
    void this.cambios();
    const v = this.form.getRawValue();
    return aplicarFiltroMasivo(this.puestos(), {
      filtro: v.filtro,
      sector: v.sector,
      socioId: this.socioSel()?.socioId ?? null,
      puestoIds: [...this.seleccion()],
    });
  });

  protected readonly totalPrevisto = computed(() => {
    void this.cambios();
    return r2(this.alcance().length * (this.form.controls.importe.value ?? 0));
  });

  protected malo(campo: string): boolean {
    return invalido(this.form, campo);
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
    this.seleccion.set(marcar ? new Set(this.puestos().map((p) => p.id)) : new Set<number>());
  }

  protected async generar(): Promise<void> {
    const v = this.form.getRawValue();
    this.intentado.set(true);
    const sinSocio = v.filtro === FiltroMasivo.SOCIO && !this.socioSel();
    const sinSector = v.filtro === FiltroMasivo.SECTOR && !v.sector;
    if (this.form.invalid || sinSocio || sinSector) {
      this.form.markAllAsTouched();
      return;
    }
    const cantidad = this.alcance().length;
    if (cantidad === 0) {
      this.errorForm.set('Ningún puesto activo cumple el criterio elegido.');
      return;
    }
    const motivo = this.motivos().find((m) => m.id === v.motivoCobroId);
    const acepta = await this.confirm.pedir({
      titulo: 'Generar el cargo',
      mensaje:
        `Se generarán ${cantidad} ${cantidad === 1 ? 'cargo' : 'cargos'} de «${motivo?.nombre}» por ${soles(v.importe ?? 0)} cada uno, ` +
        `en total ${soles(this.totalPrevisto())}. Si se equivoca, deberá anular los ítems de uno en uno.`,
      confirmar: 'Generar cargos',
    });
    if (!acepta) return;

    this.enviando.set(true);
    this.errorForm.set(null);
    this.api
      .generarMasiva({
        motivoCobroId: v.motivoCobroId,
        importe: v.importe ?? 0,
        descripcion: v.descripcion.trim() || null,
        fechaEmision: v.fechaEmision,
        filtro: v.filtro,
        sector: v.filtro === FiltroMasivo.SECTOR ? v.sector : null,
        socioId: v.filtro === FiltroMasivo.SOCIO ? (this.socioSel()?.socioId ?? null) : null,
        puestoIds: v.filtro === FiltroMasivo.SELECCION ? [...this.seleccion()] : undefined,
      })
      .subscribe({
        next: (lote) => {
          this.toast.ok(`Se generaron ${lote.totalItems} ${lote.totalItems === 1 ? 'cargo' : 'cargos'} por ${soles(lote.totalImporte)} (lote ${lote.loteId}).`);
          this.enviando.set(false);
          this.intentado.set(false);
          this.form.controls.importe.reset(null);
          this.form.controls.descripcion.reset('');
          this.form.markAsUntouched();
        },
        error: (e: unknown) => {
          this.errorForm.set(mensajeError(e));
          this.enviando.set(false);
        },
      });
  }
}
