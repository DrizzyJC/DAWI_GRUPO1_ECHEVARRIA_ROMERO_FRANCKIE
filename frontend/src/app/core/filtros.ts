import { Estado, FiltroMasivo, TipoPropietario } from './models';

export interface PuestoFiltrable {
  id: number;
  sector: string;
  estado: Estado;
  tipoPropietario: TipoPropietario;
  socioId: number | null;
}

export interface CriterioMasivo {
  filtro: FiltroMasivo;
  sector?: string | null;
  socioId?: number | null;
  puestoIds?: number[];
}

export function aplicarFiltroMasivo<T extends PuestoFiltrable>(puestos: T[], criterio: CriterioMasivo): T[] {
  const activos = puestos.filter((p) => p.estado === Estado.ACTIVO);
  switch (criterio.filtro) {
    case FiltroMasivo.TODOS:
      return activos;
    case FiltroMasivo.SECTOR:
      return activos.filter((p) => p.sector === criterio.sector);
    case FiltroMasivo.SOCIO:
      return activos.filter((p) => p.tipoPropietario === TipoPropietario.SOCIO && p.socioId === criterio.socioId);
    case FiltroMasivo.ASOCIACION:
      return activos.filter((p) => p.tipoPropietario === TipoPropietario.ASOCIACION);
    case FiltroMasivo.SOLO_SOCIOS:
      return activos.filter((p) => p.tipoPropietario === TipoPropietario.SOCIO);
    case FiltroMasivo.SELECCION: {
      const elegidos = new Set(criterio.puestoIds ?? []);
      return activos.filter((p) => elegidos.has(p.id));
    }
    default:
      return [];
  }
}
