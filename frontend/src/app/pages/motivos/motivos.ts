import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { invalido } from '../../core/formularios';
import { mensajeError } from '../../core/http-utils';
import { MotivoCobro } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { MotivoCobroService } from '../../services/motivo-cobro.service';
import { Modal } from '../../shared/modal';

@Component({
  selector: 'app-motivos',
  imports: [ReactiveFormsModule, Modal],
  templateUrl: './motivos.html',
})
export class Motivos {
  private readonly api = inject(MotivoCobroService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly toast = inject(ToastService);

  protected readonly motivos = signal<MotivoCobro[]>([]);
  protected readonly cargando = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly editando = signal<MotivoCobro | 'nuevo' | null>(null);
  protected readonly guardando = signal(false);
  protected readonly errorForm = signal<string | null>(null);

  protected readonly form = this.fb.group({
    nombre: ['', [Validators.required, Validators.maxLength(80)]],
    descripcion: ['', Validators.maxLength(200)],
  });

  constructor() {
    this.cargar();
  }

  protected malo(campo: string): boolean {
    return invalido(this.form, campo);
  }

  private cargar(): void {
    this.api.listar().subscribe({
      next: (lista) => {
        this.motivos.set(lista);
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.error.set(mensajeError(e));
        this.cargando.set(false);
      },
    });
  }

  protected nuevo(): void {
    this.form.reset();
    this.errorForm.set(null);
    this.editando.set('nuevo');
  }

  protected editar(m: MotivoCobro): void {
    this.form.reset({ nombre: m.nombre, descripcion: m.descripcion ?? '' });
    this.errorForm.set(null);
    this.editando.set(m);
  }

  protected cerrar(): void {
    this.editando.set(null);
    this.guardando.set(false);
  }

  protected guardar(): void {
    const actual = this.editando();
    if (!actual) return;
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const datos = { nombre: v.nombre.trim(), descripcion: v.descripcion.trim() || null };
    this.guardando.set(true);
    this.errorForm.set(null);
    const llamada = actual === 'nuevo' ? this.api.crear(datos) : this.api.editar(actual.id, { ...datos, activo: actual.activo });
    llamada.subscribe({
      next: (motivo) => {
        this.toast.ok(actual === 'nuevo' ? `Se creó el motivo «${motivo.nombre}».` : 'Se guardaron los cambios del motivo.');
        this.cerrar();
        this.cargar();
      },
      error: (e: unknown) => {
        this.errorForm.set(mensajeError(e));
        this.guardando.set(false);
      },
    });
  }

  protected cambiarEstado(m: MotivoCobro): void {
    this.api.editar(m.id, { nombre: m.nombre, descripcion: m.descripcion, activo: !m.activo }).subscribe({
      next: () => {
        this.toast.ok(m.activo ? `El motivo «${m.nombre}» quedó desactivado.` : `El motivo «${m.nombre}» volvió a estar activo.`);
        this.cargar();
      },
      error: (e: unknown) => this.toast.error(mensajeError(e)),
    });
  }
}
