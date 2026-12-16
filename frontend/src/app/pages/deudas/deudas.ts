import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { mensajeError } from '../../core/http-utils';
import { Estado, MotivoCobro, Puesto } from '../../core/models';
import { MotivoCobroService } from '../../services/motivo-cobro.service';
import { PuestoService } from '../../services/puesto.service';
import { DeudaCarga } from './deuda-carga';
import { DeudaIndividual } from './deuda-individual';
import { DeudaMasiva } from './deuda-masiva';

type Pestana = 'individual' | 'masiva' | 'carga';

@Component({
  selector: 'app-deudas',
  imports: [RouterLink, DeudaIndividual, DeudaMasiva, DeudaCarga],
  templateUrl: './deudas.html',
})
export class Deudas {
  protected readonly pestana = signal<Pestana>('individual');
  protected readonly motivos = signal<MotivoCobro[]>([]);
  protected readonly puestos = signal<Puesto[]>([]);
  protected readonly cargando = signal(true);
  protected readonly error = signal<string | null>(null);

  constructor() {
    forkJoin({
      motivos: inject(MotivoCobroService).listar(true),
      puestos: inject(PuestoService).listar({ estado: Estado.ACTIVO, size: 1000 }),
    }).subscribe({
      next: (r) => {
        this.motivos.set(r.motivos);
        this.puestos.set(r.puestos.content);
        this.cargando.set(false);
      },
      error: (e: unknown) => {
        this.error.set(mensajeError(e));
        this.cargando.set(false);
      },
    });
  }
}
