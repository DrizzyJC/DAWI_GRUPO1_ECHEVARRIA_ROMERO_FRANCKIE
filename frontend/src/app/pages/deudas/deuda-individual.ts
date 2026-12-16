import { Component, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { hoyLocal } from '../../core/fechas';
import { invalido } from '../../core/formularios';
import { r2, soles } from '../../core/formato';
import { mensajeError } from '../../core/http-utils';
import { DeudaRequest, MotivoCobro, Puesto } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { DeudaService } from '../../services/deuda.service';

@Component({
  selector: 'app-deuda-individual',
  imports: [ReactiveFormsModule],
  templateUrl: './deuda-individual.html',
})
export class DeudaIndividual {
  readonly motivos = input.required<MotivoCobro[]>();
  readonly puestos = input.required<Puesto[]>();

  private readonly fb = inject(NonNullableFormBuilder);
  private readonly api = inject(DeudaService);
  private readonly toast = inject(ToastService);

  protected readonly enviando = signal(false);
  protected readonly errorForm = signal<string | null>(null);
  protected readonly hoy = hoyLocal();

  protected readonly form = this.fb.group({
    puesto: ['', Validators.required],
    fechaEmision: [hoyLocal(), Validators.required],
    observacion: ['', Validators.maxLength(200)],
    items: this.fb.array([this.nuevoItem()]),
  });
  protected readonly items = this.form.controls.items;

  private nuevoItem() {
    return this.fb.group({
      motivoCobroId: [0, Validators.min(1)],
      descripcion: ['', Validators.maxLength(150)],
      importe: this.fb.control<number | null>(null, [Validators.required, Validators.min(0.01)]),
    });
  }

  protected malo(ruta: string): boolean {
    return invalido(this.form, ruta);
  }

  protected maloItem(grupo: ReturnType<DeudaIndividual['nuevoItem']>, campo: string): boolean {
    return invalido(grupo, campo);
  }

  protected agregarItem(): void {
    this.items.push(this.nuevoItem());
  }

  protected quitarItem(indice: number): void {
    if (this.items.length > 1) this.items.removeAt(indice);
  }

  protected total(): number {
    return r2(this.items.controls.reduce((suma, g) => suma + (g.controls.importe.value ?? 0), 0));
  }

  protected puestoElegido(): Puesto | undefined {
    const codigo = this.form.controls.puesto.value.trim().toUpperCase();
    return codigo ? this.puestos().find((p) => p.codigo.toUpperCase() === codigo) : undefined;
  }

  protected etiquetaPuesto(p: Puesto): string {
    return `${p.sector}, ${p.socioNombre ?? 'Asociación'}`;
  }

  protected generar(): void {
    const puesto = this.puestoElegido();
    if (this.form.invalid || !puesto) {
      this.form.markAllAsTouched();
      this.form.controls.puesto.markAsDirty();
      return;
    }
    const v = this.form.getRawValue();
    const datos: DeudaRequest = {
      puestoId: puesto.id,
      fechaEmision: v.fechaEmision,
      observacion: v.observacion.trim() || null,
      items: v.items.map((i) => ({
        motivoCobroId: i.motivoCobroId,
        descripcion: i.descripcion.trim() || null,
        importe: i.importe ?? 0,
      })),
    };
    this.enviando.set(true);
    this.errorForm.set(null);
    this.api.crear(datos).subscribe({
      next: (r) => {
        this.toast.ok(`Se generó la deuda del puesto ${r.puestoCodigo}: ${r.totalItems} ${r.totalItems === 1 ? 'ítem' : 'ítems'} por ${soles(r.totalImporte)}.`);
        this.reiniciar();
        this.enviando.set(false);
      },
      error: (e: unknown) => {
        this.errorForm.set(mensajeError(e));
        this.enviando.set(false);
      },
    });
  }

  private reiniciar(): void {
    this.form.controls.puesto.reset('');
    this.form.controls.observacion.reset('');
    this.form.controls.fechaEmision.reset(hoyLocal());
    this.items.clear();
    this.items.push(this.nuevoItem());
    this.form.markAsPristine();
    this.form.markAsUntouched();
  }
}
