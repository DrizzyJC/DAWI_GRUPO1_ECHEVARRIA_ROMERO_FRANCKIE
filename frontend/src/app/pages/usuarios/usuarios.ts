import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { invalido } from '../../core/formularios';
import { mensajeError } from '../../core/http-utils';
import { ETIQUETA_ROL, Rol, Usuario, UsuarioRequest } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { UsuarioService } from '../../services/usuario.service';
import { Modal } from '../../shared/modal';

@Component({
  selector: 'app-usuarios',
  imports: [ReactiveFormsModule, Modal],
  templateUrl: './usuarios.html',
})
export class Usuarios {
  private readonly api = inject(UsuarioService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly toast = inject(ToastService);

  protected readonly Rol = Rol;
  protected readonly etiquetaRol = ETIQUETA_ROL;
  protected readonly roles = Object.values(Rol);
  protected readonly usuarios = signal<Usuario[]>([]);
  protected readonly cargando = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly editando = signal<Usuario | 'nuevo' | null>(null);
  protected readonly guardando = signal(false);
  protected readonly errorForm = signal<string | null>(null);

  protected readonly form = this.fb.group({
    username: ['', [Validators.required, Validators.pattern(/^[a-z0-9._-]{3,40}$/)]],
    nombreCompleto: ['', [Validators.required, Validators.maxLength(120)]],
    rol: [Rol.CAJERO as Rol, Validators.required],
    password: [''],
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
        this.usuarios.set(lista);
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
    this.form.controls.username.enable();
    this.form.controls.password.setValidators([Validators.required, Validators.minLength(8)]);
    this.form.controls.password.updateValueAndValidity();
    this.errorForm.set(null);
    this.editando.set('nuevo');
  }

  protected editar(u: Usuario): void {
    this.form.reset({ username: u.username, nombreCompleto: u.nombreCompleto, rol: u.rol, password: '' });
    this.form.controls.username.disable();
    this.form.controls.password.setValidators([Validators.minLength(8)]);
    this.form.controls.password.updateValueAndValidity();
    this.errorForm.set(null);
    this.editando.set(u);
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
    const datos: UsuarioRequest = {
      username: v.username.trim(),
      nombreCompleto: v.nombreCompleto.trim(),
      rol: v.rol,
      ...(v.password ? { password: v.password } : {}),
    };
    this.guardando.set(true);
    this.errorForm.set(null);
    const llamada = actual === 'nuevo' ? this.api.crear(datos) : this.api.editar(actual.id, { ...datos, activo: actual.activo });
    llamada.subscribe({
      next: (usuario) => {
        this.toast.ok(actual === 'nuevo' ? `Se creó el usuario «${usuario.username}».` : 'Se guardaron los cambios del usuario.');
        this.cerrar();
        this.cargar();
      },
      error: (e: unknown) => {
        this.errorForm.set(mensajeError(e));
        this.guardando.set(false);
      },
    });
  }

  protected cambiarEstado(u: Usuario): void {
    this.api.editar(u.id, { username: u.username, nombreCompleto: u.nombreCompleto, rol: u.rol, activo: !u.activo }).subscribe({
      next: () => {
        this.toast.ok(u.activo ? `El usuario «${u.username}» quedó desactivado.` : `El usuario «${u.username}» volvió a estar activo.`);
        this.cargar();
      },
      error: (e: unknown) => this.toast.error(mensajeError(e)),
    });
  }
}
