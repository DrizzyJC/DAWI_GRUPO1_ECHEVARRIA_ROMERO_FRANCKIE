import { CurrencyPipe, DatePipe, LowerCasePipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { ConfirmService } from '../../core/confirm.service';
import { CuentaTitular } from '../../core/cuenta-titular';
import { soles } from '../../core/formato';
import { mensajeError } from '../../core/http-utils';
import { EstadoItem, ItemDeuda } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { DeudaService } from '../../services/deuda.service';
import { SocioPicker } from '../../shared/socio-picker';

type FiltroItems = 'TODOS' | EstadoItem;

@Component({
  selector: 'app-cuentas',
  imports: [CurrencyPipe, DatePipe, LowerCasePipe, RouterLink, SocioPicker],
  templateUrl: './cuentas.html',
})
export class Cuentas {
  private readonly deudas = inject(DeudaService);
  private readonly toast = inject(ToastService);
  private readonly confirm = inject(ConfirmService);
  protected readonly auth = inject(AuthService);

  readonly titular = input<string>();

  protected readonly EstadoItem = EstadoItem;
  protected readonly cuentaTitular = new CuentaTitular(this.deudas, inject(Router));
  protected readonly parametro = CuentaTitular.parametro;
  protected readonly filtro = signal<FiltroItems>(EstadoItem.PENDIENTE);

  protected readonly items = computed(() => {
    const cuenta = this.cuentaTitular.cuenta();
    const filtro = this.filtro();
    return cuenta ? cuenta.items.filter((i) => filtro === 'TODOS' || i.estado === filtro) : [];
  });

  constructor() {
    effect(() => {
      const parametro = this.titular();
      untracked(() => this.cuentaTitular.cargar(parametro));
    });
  }

  protected cambiarFiltro(valor: string): void {
    this.filtro.set(valor as FiltroItems);
  }

  protected async anular(item: ItemDeuda): Promise<void> {
    const acepta = await this.confirm.pedir({
      titulo: 'Anular ítem',
      mensaje: `Se anulará «${item.motivo}» del puesto ${item.puestoCodigo} por ${soles(item.importe)}. Un ítem anulado ya no se puede cobrar.`,
      confirmar: 'Anular ítem',
      peligro: true,
    });
    if (!acepta) return;
    this.deudas.anularItem(item.id).subscribe({
      next: () => {
        this.toast.ok(`Se anuló «${item.motivo}» del puesto ${item.puestoCodigo}.`);
        this.cuentaTitular.recargar();
      },
      error: (e: unknown) => {
        this.toast.error(mensajeError(e));
        this.cuentaTitular.recargar();
      },
    });
  }
}
