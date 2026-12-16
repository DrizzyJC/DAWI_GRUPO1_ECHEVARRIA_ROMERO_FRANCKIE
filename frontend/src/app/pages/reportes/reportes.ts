import { Component, signal } from '@angular/core';
import { ReporteCajaDiario } from './reporte-caja';
import { ReporteDeudasPorSocio } from './reporte-deudas';

type Pestana = 'caja' | 'deudas';

@Component({
  selector: 'app-reportes',
  imports: [ReporteCajaDiario, ReporteDeudasPorSocio],
  template: `
    <header class="pagina-cabecera no-print">
      <div>
        <h1>Reportes</h1>
        <p class="text-body-secondary mb-0">Se pueden imprimir, guardar como PDF o abrir en Excel.</p>
      </div>
    </header>

    <ul class="nav nav-tabs mb-3 no-print" role="tablist">
      <li class="nav-item" role="presentation">
        <button type="button" class="nav-link" role="tab" [class.active]="pestana() === 'caja'" [attr.aria-selected]="pestana() === 'caja'" (click)="pestana.set('caja')">
          Caja del día
        </button>
      </li>
      <li class="nav-item" role="presentation">
        <button type="button" class="nav-link" role="tab" [class.active]="pestana() === 'deudas'" [attr.aria-selected]="pestana() === 'deudas'" (click)="pestana.set('deudas')">
          Deudas por socio
        </button>
      </li>
    </ul>

    @switch (pestana()) {
      @case ('caja') {
        <app-reporte-caja />
      }
      @case ('deudas') {
        <app-reporte-deudas />
      }
    }
  `,
})
export class Reportes {
  protected readonly pestana = signal<Pestana>('caja');
}
