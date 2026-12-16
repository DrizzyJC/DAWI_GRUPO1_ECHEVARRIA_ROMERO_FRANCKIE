import { LowerCasePipe } from '@angular/common';
import { Component, DestroyRef, effect, inject, input, signal, untracked } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ConfirmService } from '../../core/confirm.service';
import { invalido } from '../../core/formularios';
import { mensajeError } from '../../core/http-utils';
import { Listado } from '../../core/listado';
import { Estado, FiltroPuestos, Puesto, PuestoRequest, TipoPropietario, Titular } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { PuestoService } from '../../services/puesto.service';
import { Modal } from '../../shared/modal';
import { Pager } from '../../shared/pager';
import { SocioPicker } from '../../shared/socio-picker';

@Component({
  selector: 'app-puestos',
  imports: [ReactiveFormsModule, RouterLink, LowerCasePipe, Modal, Pager, SocioPicker],
  templateUrl: './puestos.html',
})
export class Puestos {
  private readonly api = inject(PuestoService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly toast = inject(ToastService);
  private readonly confirm = inject(ConfirmService);

  readonly socioId = input<string>();

  protected readonly Estado = Estado;
  protected readonly TipoPropietario = TipoPropietario;
  protected readonly lista = new Listado<Puesto, FiltroPuestos>(
    { q: '', tipo: '', estado: '' },
    (filtro, page, size) => this.api.listar({ ...filtro, page, size }),
    inject(DestroyRef),
  );

  protected readonly sectores = signal<string[]>([]);
  protected readonly editando = signal<Puesto | 'nuevo' | null>(null);
  protected readonly socioSel = signal<Titular | null>(null);
  protected readonly intentado = signal(false);
  protected readonly guardando = signal(false);
  protected readonly errorForm = signal<string | null>(null);
  private temporizador?: ReturnType<typeof setTimeout>;

  protected readonly form = this.fb.group({
    codigo: [''],
    tipoPropietario: [TipoPropietario.SOCIO as TipoPropietario],
    sector: ['', [Validators.required, Validators.maxLength(40)]],
    rubro: ['', Validators.maxLength(60)],
    areaM2: this.fb.control<number | null>(null, [Validators.min(0.01), Validators.max(9999.99)]),
    estado: [Estado.ACTIVO as Estado],
  });
  protected readonly tipo = toSignal(this.form.controls.tipoPropietario.valueChanges, { initialValue: TipoPropietario.SOCIO });

  constructor() {
    effect(() => {
      const id = this.socioId();
      untracked(() => this.lista.filtrar({ socioId: id ? Number(id) : undefined }));
    });
    this.cargarSectores();
  }

  protected malo(campo: string): boolean {
    return invalido(this.form, campo);
  }

  private cargarSectores(): void {
    this.api.listar({ size: 1000 }).subscribe({
      next: (p) => this.sectores.set([...new Set(p.content.map((x) => x.sector))].sort((a, b) => a.localeCompare(b, 'es'))),
      error: () => this.sectores.set([]),
    });
  }

  protected buscar(q: string): void {
    clearTimeout(this.temporizador);
    this.temporizador = setTimeout(() => this.lista.filtrar({ q }), 300);
  }

  protected filtrarTipo(valor: string): void {
    this.lista.filtrar({ tipo: valor as TipoPropietario | '' });
  }

  protected filtrarEstado(valor: string): void {
    this.lista.filtrar({ estado: valor as Estado | '' });
  }

  protected nuevo(): void {
    this.form.reset();
    this.form.controls.codigo.enable();
    this.socioSel.set(null);
    this.intentado.set(false);
    this.errorForm.set(null);
    this.editando.set('nuevo');
  }

  protected editar(p: Puesto): void {
    this.form.reset({
      codigo: p.codigo,
      tipoPropietario: p.tipoPropietario,
      sector: p.sector,
      rubro: p.rubro ?? '',
      areaM2: p.areaM2,
      estado: p.estado,
    });
    this.form.controls.codigo.disable();
    this.socioSel.set(
      p.socioId === null ? null : { tipo: TipoPropietario.SOCIO, socioId: p.socioId, nombre: p.socioNombre ?? '', dni: p.socioDni },
    );
    this.intentado.set(false);
    this.errorForm.set(null);
    this.editando.set(p);
  }

  protected cerrar(): void {
    this.editando.set(null);
    this.guardando.set(false);
  }

  protected guardar(): void {
    const actual = this.editando();
    if (!actual) return;
    this.intentado.set(true);
    const v = this.form.getRawValue();
    const faltaSocio = v.tipoPropietario === TipoPropietario.SOCIO && !this.socioSel();
    if (this.form.invalid || faltaSocio) {
      this.form.markAllAsTouched();
      return;
    }
    const datos: PuestoRequest = {
      codigo: v.codigo.trim() || null,
      sector: v.sector.trim(),
      rubro: v.rubro.trim() || null,
      areaM2: v.areaM2,
      estado: v.estado,
      tipoPropietario: v.tipoPropietario,
      socioId: v.tipoPropietario === TipoPropietario.SOCIO ? (this.socioSel()?.socioId ?? null) : null,
    };
    this.guardando.set(true);
    this.errorForm.set(null);
    const llamada = actual === 'nuevo' ? this.api.crear(datos) : this.api.editar(actual.id, datos);
    llamada.subscribe({
      next: (puesto) => {
        this.toast.ok(actual === 'nuevo' ? `Se registró el puesto ${puesto.codigo}.` : `Se guardaron los cambios del puesto ${puesto.codigo}.`);
        this.cerrar();
        this.lista.recargar();
        this.cargarSectores();
      },
      error: (e: unknown) => {
        this.errorForm.set(mensajeError(e));
        this.guardando.set(false);
      },
    });
  }

  protected async cambiarEstado(p: Puesto): Promise<void> {
    const desactivar = p.estado === Estado.ACTIVO;
    if (desactivar) {
      const acepta = await this.confirm.pedir({
        titulo: 'Desactivar puesto',
        mensaje: `El puesto ${p.codigo} no recibirá nuevas deudas mientras esté inactivo. Sus deudas y pagos anteriores se conservan.`,
        confirmar: 'Desactivar puesto',
        peligro: true,
      });
      if (!acepta) return;
    }
    this.api
      .editar(p.id, {
        sector: p.sector,
        rubro: p.rubro,
        areaM2: p.areaM2,
        tipoPropietario: p.tipoPropietario,
        socioId: p.socioId,
        estado: desactivar ? Estado.INACTIVO : Estado.ACTIVO,
      })
      .subscribe({
        next: () => {
          this.toast.ok(desactivar ? `El puesto ${p.codigo} quedó inactivo.` : `El puesto ${p.codigo} volvió a estar activo.`);
          this.lista.recargar();
        },
        error: (e: unknown) => this.toast.error(mensajeError(e)),
      });
  }
}
