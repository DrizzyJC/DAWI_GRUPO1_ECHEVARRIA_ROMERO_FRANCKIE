import { Injectable, signal } from '@angular/core';

export interface PedidoConfirmacion {
  titulo: string;
  mensaje: string;
  confirmar: string;
  peligro?: boolean;
  resolver: (acepta: boolean) => void;
}

@Injectable({ providedIn: 'root' })
export class ConfirmService {
  readonly pedido = signal<PedidoConfirmacion | null>(null);

  pedir(datos: Omit<PedidoConfirmacion, 'resolver'>): Promise<boolean> {
    return new Promise<boolean>((resolver) => this.pedido.set({ ...datos, resolver }));
  }

  responder(acepta: boolean): void {
    const actual = this.pedido();
    this.pedido.set(null);
    actual?.resolver(acepta);
  }
}
