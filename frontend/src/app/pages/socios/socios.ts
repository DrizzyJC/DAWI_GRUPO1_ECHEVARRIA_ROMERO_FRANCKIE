import { LowerCasePipe } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ConfirmService } from '../../core/confirm.service';
import { invalido } from '../../core/formularios';
import { mensajeError } from '../../core/http-utils';
import { Listado } from '../../core/listado';
import { Estado, FiltroSocios, Socio, SocioRequest } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { SocioService } from '../../services/socio.service';
import { Modal } from '../../shared/modal';
import { Pager } from '../../shared/pager';

@Component({
  selector: 'app-socios',
  imports: [ReactiveFormsModule, RouterLink, LowerCasePipe, Modal, Pager],
  templateUrl: './socios.html',
})
export class Socios {
  private readonly api = inject(SocioService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly toast = inject(ToastService);
  private readonly confirm = inject(ConfirmService);

  protected readonly Estado = Estado;
  protected readonly lista = new Listado<Socio, FiltroSocios>(
    { q: '', estado: '' },
    (filtro, page, size) => this.api.listar({ ...filtro, page, size }),
    inject(DestroyRef),
  );

  protected readonly editando = signal<Socio | 'nuevo' | null>(null);
  protected readonly guardando = signal(false);
  protected readonly errorForm = signal<string | null>(null);
  private temporizador?: ReturnType<typeof setTimeout>;

  protected readonly form = this.fb.group({
    dni: ['', [Validators.required, Validators.pattern(/^\d{8}$/)]],
    nombres: ['', [Validators.required, Validators.maxLength(80)]],
    apellidos: ['', [Validators.required, Validators.maxLength(80)]],
    telefono: ['', Validators.pattern(/^[0-9+() -]{6,15}$/)],
    correo: ['', [Validators.email, Validators.maxLength(100)]],
    direccion: ['', Validators.maxLength(150)],
  });

  protected malo(campo: string): boolean {
    return invalido(this.form, campo);
  }

  protected buscar(q: string): void {
    clearTimeout(this.temporizador);
    this.temporizador = setTimeout(() => this.lista.filtrar({ q }), 300);
  }

  protected filtrarEstado(estado: string): void {
    this.lista.filtrar({ estado: estado as Estado | '' });
  }

  protected nuevo(): void {
    this.form.reset();
    this.errorForm.set(null);
    this.editando.set('nuevo');
  }

  protected editar(s: Socio): void {
    this.form.reset({
      dni: s.dni,
      nombres: s.nombres,
      apellidos: s.apellidos,
      telefono: s.telefono ?? '',
      correo: s.correo ?? '',
      direccion: s.direccion ?? '',
    });
    this.errorForm.set(null);
    this.editando.set(s);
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
    const datos: SocioRequest = {
      dni: v.dni.trim(),
      nombres: v.nombres.trim(),
      apellidos: v.apellidos.trim(),
      telefono: v.telefono.trim() || null,
      correo: v.correo.trim() || null,
      direccion: v.direccion.trim() || null,
    };
    this.guardando.set(true);
    this.errorForm.set(null);
    const llamada = actual === 'nuevo' ? this.api.crear(datos) : this.api.editar(actual.id, { ...datos, estado: actual.estado });
    llamada.subscribe({
      next: (socio) => {
        this.toast.ok(actual === 'nuevo' ? `Se registró a ${socio.nombres} ${socio.apellidos}.` : 'Se guardaron los cambios del socio.');
        this.cerrar();
        this.lista.recargar();
      },
      error: (e: unknown) => {
        this.errorForm.set(mensajeError(e));
        this.guardando.set(false);
      },
    });
  }

  protected async cambiarEstado(s: Socio): Promise<void> {
    const desactivar = s.estado === Estado.ACTIVO;
    if (desactivar) {
      const acepta = await this.confirm.pedir({
        titulo: 'Desactivar socio',
        mensaje: `${s.nombres} ${s.apellidos} dejará de aparecer al elegir un socio nuevo, pero conserva sus puestos y su historial de deudas y pagos.`,
        confirmar: 'Desactivar socio',
        peligro: true,
      });
      if (!acepta) return;
    }
    this.api
      .editar(s.id, {
        dni: s.dni,
        nombres: s.nombres,
        apellidos: s.apellidos,
        telefono: s.telefono,
        correo: s.correo,
        direccion: s.direccion,
        estado: desactivar ? Estado.INACTIVO : Estado.ACTIVO,
      })
      .subscribe({
        next: () => {
          this.toast.ok(desactivar ? `${s.nombres} ${s.apellidos} quedó inactivo.` : `${s.nombres} ${s.apellidos} volvió a estar activo.`);
          this.lista.recargar();
        },
        error: (e: unknown) => this.toast.error(mensajeError(e)),
      });
  }
}
