import { Component, DestroyRef, ElementRef, afterNextRender, inject, input, output } from '@angular/core';

@Component({
  selector: 'app-modal',
  host: { '(document:keydown.escape)': 'cerrar.emit()' },
  template: `
    <div class="modal-backdrop fade show"></div>
    <div class="modal d-block" tabindex="-1" role="dialog" aria-modal="true" [attr.aria-label]="titulo()" (mousedown)="alFondo($event)">
      <div class="modal-dialog modal-dialog-centered modal-dialog-scrollable" [class.modal-lg]="ancho() === 'lg'">
        <div class="modal-content">
          <div class="modal-header">
            <h2 class="modal-title">{{ titulo() }}</h2>
            <button type="button" class="btn-close" aria-label="Cerrar" (click)="cerrar.emit()"></button>
          </div>
          <div class="modal-body"><ng-content /></div>
          <div class="modal-footer"><ng-content select="[pie]" /></div>
        </div>
      </div>
    </div>
  `,
})
export class Modal {
  readonly titulo = input.required<string>();
  readonly ancho = input<'md' | 'lg'>('md');
  readonly cerrar = output<void>();

  private readonly elemento = inject<ElementRef<HTMLElement>>(ElementRef);

  constructor() {
    document.body.classList.add('modal-open');
    inject(DestroyRef).onDestroy(() => document.body.classList.remove('modal-open'));
    afterNextRender(() => {
      this.elemento.nativeElement
        .querySelector<HTMLElement>('.modal-body input:not([type=hidden]):not([disabled]), .modal-body select, .modal-body textarea')
        ?.focus();
    });
  }

  protected alFondo(evento: MouseEvent): void {
    if ((evento.target as HTMLElement).classList.contains('modal')) this.cerrar.emit();
  }
}
