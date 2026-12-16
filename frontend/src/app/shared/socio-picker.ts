import { Component, ElementRef, inject, input, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Subject, catchError, debounceTime, distinctUntilChanged, of, switchMap } from 'rxjs';
import { Estado, Socio, TipoPropietario, Titular } from '../core/models';
import { SocioService } from '../services/socio.service';

@Component({
  selector: 'app-socio-picker',
  host: { '(document:click)': 'alClicGlobal($event)' },
  template: `
    @if (seleccionado(); as s) {
      <div class="seleccion">
        <div>
          <div class="fw-semibold">{{ s.nombre }}</div>
          <div class="small text-body-secondary">
            {{ s.tipo === TipoPropietario.SOCIO ? 'DNI ' + s.dni : 'Puestos propios de la asociación' }}
          </div>
        </div>
        <button type="button" class="btn btn-sm btn-outline-secondary" (click)="limpiar.emit()">Cambiar</button>
      </div>
    } @else {
      <div class="position-relative">
        <input
          #caja
          type="search"
          class="form-control"
          autocomplete="off"
          [placeholder]="conAsociacion() ? 'Buscar socio por DNI o nombre, o elegir la asociación' : 'Buscar socio por DNI o nombre'"
          aria-label="Buscar socio"
          [value]="texto()"
          (input)="escribir(caja.value)"
          (focus)="abierto.set(true)"
        />
        @if (abierto() && (conAsociacion() || texto().trim().length >= 2)) {
          <div class="list-group picker-lista">
            @if (conAsociacion()) {
              <button type="button" class="list-group-item list-group-item-action" (click)="elegirAsociacion()">
                <span class="fw-semibold">Asociación</span>
                <span class="text-body-secondary ms-2">puestos propios</span>
              </button>
            }
            @for (s of resultados(); track s.id) {
              <button type="button" class="list-group-item list-group-item-action" (click)="elegir(s)">
                <span class="fw-semibold">{{ s.nombres }} {{ s.apellidos }}</span>
                <span class="text-body-secondary ms-2">DNI {{ s.dni }}</span>
                @if (s.estado === Estado.INACTIVO) {
                  <span class="estado estado-inactivo ms-2">inactivo</span>
                }
              </button>
            } @empty {
              @if (!cargando() && texto().trim().length >= 2) {
                <div class="list-group-item text-body-secondary">No hay socios que coincidan con la búsqueda.</div>
              }
            }
            @if (cargando()) {
              <div class="list-group-item text-body-secondary">Buscando…</div>
            }
          </div>
        }
      </div>
    }
  `,
})
export class SocioPicker {
  private readonly api = inject(SocioService);
  private readonly elemento = inject<ElementRef<HTMLElement>>(ElementRef);

  readonly seleccionado = input<Titular | null>(null);
  readonly conAsociacion = input(false);
  readonly soloActivos = input(true);

  readonly elegido = output<Titular>();
  readonly limpiar = output<void>();

  protected readonly Estado = Estado;
  protected readonly TipoPropietario = TipoPropietario;
  protected readonly abierto = signal(false);
  protected readonly cargando = signal(false);
  protected readonly texto = signal('');
  protected readonly resultados = signal<Socio[]>([]);

  private readonly escritura$ = new Subject<string>();

  constructor() {
    this.escritura$
      .pipe(
        debounceTime(250),
        distinctUntilChanged(),
        switchMap((t) => {
          if (t.trim().length < 2) {
            this.cargando.set(false);
            return of(null);
          }
          this.cargando.set(true);
          return this.api
            .listar({ q: t.trim(), estado: this.soloActivos() ? Estado.ACTIVO : '', size: 8 })
            .pipe(catchError(() => of(null)));
        }),
        takeUntilDestroyed(),
      )
      .subscribe((pagina) => {
        this.resultados.set(pagina?.content ?? []);
        this.cargando.set(false);
      });
  }

  protected escribir(valor: string): void {
    this.texto.set(valor);
    this.abierto.set(true);
    this.escritura$.next(valor);
  }

  protected elegir(socio: Socio): void {
    this.reiniciar();
    this.elegido.emit({ tipo: TipoPropietario.SOCIO, socioId: socio.id, nombre: `${socio.nombres} ${socio.apellidos}`, dni: socio.dni });
  }

  protected elegirAsociacion(): void {
    this.reiniciar();
    this.elegido.emit({ tipo: TipoPropietario.ASOCIACION, socioId: null, nombre: 'Asociación', dni: null });
  }

  protected alClicGlobal(evento: Event): void {
    if (!this.elemento.nativeElement.contains(evento.target as Node)) this.abierto.set(false);
  }

  private reiniciar(): void {
    this.texto.set('');
    this.resultados.set([]);
    this.abierto.set(false);
  }
}
