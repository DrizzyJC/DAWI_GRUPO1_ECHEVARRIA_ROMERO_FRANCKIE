import { Component, inject, output, signal } from '@angular/core';
import { AbstractControl, NonNullableFormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { AuthService } from '../core/auth.service';
import { invalido } from '../core/formularios';
import { mensajeError } from '../core/http-utils';
import { ToastService } from '../core/toast.service';
import { Modal } from '../shared/modal';

const coinciden = (grupo: AbstractControl): ValidationErrors | null =>
  grupo.get('nueva')?.value === grupo.get('confirmar')?.value ? null : { noCoincide: true };

@Component({
  selector: 'app-cambiar-password',
  imports: [ReactiveFormsModule, Modal],
  template: `
    <app-modal titulo="Cambiar contraseña" (cerrar)="cerrar.emit()">
      <form id="form-clave" [formGroup]="form" (ngSubmit)="guardar()" novalidate>
        @if (error(); as e) {
          <div class="alert alert-danger" role="alert">{{ e }}</div>
        }
        <div class="mb-3">
          <label class="form-label" for="clave-actual">Contraseña actual</label>
          <input id="clave-actual" type="password" class="form-control" formControlName="actual" autocomplete="current-password" [class.is-invalid]="malo('actual')" />
          <div class="invalid-feedback">Escriba su contraseña actual.</div>
        </div>
        <div class="mb-3">
          <label class="form-label" for="clave-nueva">Contraseña nueva</label>
          <input id="clave-nueva" type="password" class="form-control" formControlName="nueva" autocomplete="new-password" [class.is-invalid]="malo('nueva')" />
          <div class="invalid-feedback">Use al menos 8 caracteres.</div>
        </div>
        <div class="mb-1">
          <label class="form-label" for="clave-confirmar">Repita la contraseña nueva</label>
          <input id="clave-confirmar" type="password" class="form-control" formControlName="confirmar" autocomplete="new-password" [class.is-invalid]="malo('confirmar') || (form.errors?.['noCoincide'] && form.controls.confirmar.dirty)" />
          <div class="invalid-feedback">Las dos contraseñas deben ser iguales.</div>
        </div>
      </form>
      <div pie>
        <button type="button" class="btn btn-outline-secondary" (click)="cerrar.emit()">Cancelar</button>
        <button type="submit" form="form-clave" class="btn btn-primary" [disabled]="enviando()">Guardar contraseña</button>
      </div>
    </app-modal>
  `,
})
export class CambiarPassword {
  private readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);
  private readonly fb = inject(NonNullableFormBuilder);

  readonly cerrar = output<void>();
  protected readonly enviando = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly form = this.fb.group(
    {
      actual: ['', Validators.required],
      nueva: ['', [Validators.required, Validators.minLength(8)]],
      confirmar: ['', Validators.required],
    },
    { validators: coinciden },
  );

  protected malo(campo: string): boolean {
    return invalido(this.form, campo);
  }

  protected guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { actual, nueva } = this.form.getRawValue();
    this.enviando.set(true);
    this.error.set(null);
    this.auth.cambiarPassword(actual, nueva).subscribe({
      next: () => {
        this.toast.ok('Su contraseña se cambió correctamente.');
        this.cerrar.emit();
      },
      error: (e: unknown) => {
        this.error.set(mensajeError(e));
        this.enviando.set(false);
      },
    });
  }
}
