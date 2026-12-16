import { DestroyRef, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Observable, Subject, catchError, of, switchMap, tap } from 'rxjs';
import { mensajeError } from './http-utils';
import { Page } from './models';

export class Listado<T, F extends object> {
  readonly pagina = signal<Page<T> | null>(null);
  readonly cargando = signal(false);
  readonly error = signal<string | null>(null);

  private filtro: F;
  private numero = 0;
  private readonly orden$ = new Subject<void>();

  constructor(
    filtroInicial: F,
    private readonly consultar: (filtro: F, pagina: number, tamano: number) => Observable<Page<T>>,
    destroyRef: DestroyRef,
    private readonly tamano = 10,
  ) {
    this.filtro = filtroInicial;
    this.orden$
      .pipe(
        tap(() => {
          this.cargando.set(true);
          this.error.set(null);
        }),
        switchMap(() =>
          this.consultar(this.filtro, this.numero, this.tamano).pipe(
            catchError((e: unknown) => {
              this.error.set(mensajeError(e));
              return of(null);
            }),
          ),
        ),
        takeUntilDestroyed(destroyRef),
      )
      .subscribe((resultado) => {
        if (resultado) this.pagina.set(resultado);
        this.cargando.set(false);
      });
    this.orden$.next();
  }

  filtrar(cambios: Partial<F>): void {
    this.filtro = { ...this.filtro, ...cambios };
    this.numero = 0;
    this.orden$.next();
  }

  irA(pagina: number): void {
    this.numero = pagina;
    this.orden$.next();
  }

  recargar(): void {
    this.orden$.next();
  }
}
