import { Component, computed, input, output } from '@angular/core';
import { Page } from '../core/models';

@Component({
  selector: 'app-pager',
  template: `
    @if (datos(); as d) {
      @if (d.totalElements > 0) {
        <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mt-3 no-print">
          <span class="text-body-secondary small">Mostrando {{ desde() }} a {{ hasta() }} de {{ d.totalElements }}</span>
          @if (d.totalPages > 1) {
            <nav aria-label="Paginación">
              <ul class="pagination pagination-sm mb-0">
                <li class="page-item" [class.disabled]="d.number === 0">
                  <button type="button" class="page-link" (click)="ir(d.number - 1)">Anterior</button>
                </li>
                @for (n of visibles(); track n) {
                  <li class="page-item" [class.active]="n === d.number">
                    <button type="button" class="page-link" (click)="ir(n)">{{ n + 1 }}</button>
                  </li>
                }
                <li class="page-item" [class.disabled]="d.number >= d.totalPages - 1">
                  <button type="button" class="page-link" (click)="ir(d.number + 1)">Siguiente</button>
                </li>
              </ul>
            </nav>
          }
        </div>
      }
    }
  `,
})
export class Pager {
  readonly datos = input<Page<unknown> | null>(null);
  readonly cambio = output<number>();

  protected readonly desde = computed(() => {
    const d = this.datos();
    return d ? d.number * d.size + 1 : 0;
  });
  protected readonly hasta = computed(() => {
    const d = this.datos();
    return d ? Math.min((d.number + 1) * d.size, d.totalElements) : 0;
  });
  protected readonly visibles = computed(() => {
    const d = this.datos();
    if (!d) return [];
    const inicio = Math.max(0, Math.min(d.number - 2, d.totalPages - 5));
    const fin = Math.min(d.totalPages, inicio + 5);
    return Array.from({ length: fin - inicio }, (_, i) => inicio + i);
  });

  protected ir(pagina: number): void {
    const d = this.datos();
    if (d && pagina >= 0 && pagina < d.totalPages && pagina !== d.number) this.cambio.emit(pagina);
  }
}
