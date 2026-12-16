import { Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ConfirmService } from './core/confirm.service';
import { ToastService } from './core/toast.service';
import { Modal } from './shared/modal';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, Modal],
  template: `
    <router-outlet />

    <div class="toast-container position-fixed bottom-0 end-0 p-3 no-print" aria-live="polite">
      @for (a of toast.avisos(); track a.id) {
        <div class="toast show aviso" [class.aviso-ok]="a.tipo === 'ok'" [class.aviso-error]="a.tipo === 'error'" [attr.role]="a.tipo === 'error' ? 'alert' : 'status'">
          <div class="d-flex">
            <div class="toast-body">{{ a.texto }}</div>
            <button type="button" class="btn-close me-2 m-auto" aria-label="Cerrar aviso" (click)="toast.cerrar(a.id)"></button>
          </div>
        </div>
      }
    </div>

    @if (confirm.pedido(); as p) {
      <app-modal [titulo]="p.titulo" (cerrar)="confirm.responder(false)">
        <p class="mb-0">{{ p.mensaje }}</p>
        <div pie>
          <button type="button" class="btn btn-outline-secondary" (click)="confirm.responder(false)">Cancelar</button>
          <button type="button" class="btn" [class.btn-danger]="p.peligro" [class.btn-primary]="!p.peligro" (click)="confirm.responder(true)">
            {{ p.confirmar }}
          </button>
        </div>
      </app-modal>
    }
  `,
})
export class App {
  protected readonly toast = inject(ToastService);
  protected readonly confirm = inject(ConfirmService);
}
