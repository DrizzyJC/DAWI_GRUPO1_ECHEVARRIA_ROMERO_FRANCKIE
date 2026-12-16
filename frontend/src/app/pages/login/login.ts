import { Component, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { environment } from '../../../environments/environment';
import { AuthService } from '../../core/auth.service';
import { invalido } from '../../core/formularios';
import { mensajeError } from '../../core/http-utils';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule],
  templateUrl: './login.html',
})
export class Login {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly fb = inject(NonNullableFormBuilder);

  readonly volver = input<string>();

  protected readonly demo = environment.useMock;
  protected readonly enviando = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly verClave = signal(false);
  protected readonly muestras = ['A-001', 'F-012', 'C-004', 'V-023', 'P-007'];

  protected readonly form = this.fb.group({
    username: ['', Validators.required],
    password: ['', Validators.required],
  });

  protected malo(campo: string): boolean {
    return invalido(this.form, campo);
  }

  protected usar(username: string, password: string): void {
    this.form.setValue({ username, password });
  }

  protected entrar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { username, password } = this.form.getRawValue();
    this.enviando.set(true);
    this.error.set(null);
    this.auth.login(username.trim(), password).subscribe({
      next: () => {
        const destino = this.volver();
        const segura = destino && destino.startsWith('/') && !destino.startsWith('//') ? destino : '/';
        void this.router.navigateByUrl(segura);
      },
      error: (e: unknown) => {
        this.error.set(mensajeError(e));
        this.enviando.set(false);
      },
    });
  }
}
