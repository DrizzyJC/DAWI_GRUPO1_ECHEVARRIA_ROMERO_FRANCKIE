import { Injectable, signal } from '@angular/core';

export interface Aviso {
  id: number;
  tipo: 'ok' | 'error';
  texto: string;
}

@Injectable({ providedIn: 'root' })
export class ToastService {
  readonly avisos = signal<Aviso[]>([]);
  private secuencia = 0;

  ok(texto: string): void {
    this.mostrar('ok', texto, 5000);
  }

  error(texto: string): void {
    this.mostrar('error', texto, 9000);
  }

  cerrar(id: number): void {
    this.avisos.update((lista) => lista.filter((a) => a.id !== id));
  }

  private mostrar(tipo: Aviso['tipo'], texto: string, milisegundos: number): void {
    const id = ++this.secuencia;
    this.avisos.update((lista) => [...lista, { id, tipo, texto }]);
    setTimeout(() => this.cerrar(id), milisegundos);
  }
}
