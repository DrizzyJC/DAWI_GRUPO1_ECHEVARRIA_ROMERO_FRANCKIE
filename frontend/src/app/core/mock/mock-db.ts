import { ahoraLocal } from '../fechas';
import { Estado, EstadoItem, MedioPago, Rol, TipoPropietario } from '../models';

export interface UsuarioRow {
  id: number;
  username: string;
  password: string;
  nombreCompleto: string;
  activo: boolean;
  rol: Rol;
}

export interface SocioRow {
  id: number;
  dni: string;
  nombres: string;
  apellidos: string;
  telefono: string | null;
  correo: string | null;
  direccion: string | null;
  estado: Estado;
  fechaRegistro: string;
}

export interface PuestoRow {
  id: number;
  codigo: string;
  sector: string;
  rubro: string | null;
  areaM2: number | null;
  estado: Estado;
  tipoPropietario: TipoPropietario;
  socioId: number | null;
}

export interface MotivoRow {
  id: number;
  nombre: string;
  descripcion: string | null;
  activo: boolean;
}

export interface LoteRow {
  id: number;
  tipo: 'MASIVA' | 'CARGA';
  nombreArchivo: string | null;
  fechaHora: string;
  totalItems: number;
  totalImporte: number;
  usuarioId: number;
}

export interface DeudaRow {
  id: number;
  puestoId: number;
  fechaEmision: string;
  observacion: string | null;
  loteId: number | null;
  usuarioId: number;
}

export interface ItemRow {
  id: number;
  deudaId: number;
  motivoCobroId: number;
  descripcion: string | null;
  importe: number;
  estado: EstadoItem;
  version: number;
}

export interface PagoRow {
  id: number;
  fechaHora: string;
  total: number;
  medioPago: MedioPago;
  nroOperacion: string | null;
  socioId: number | null;
  usuarioId: number;
}

export interface PagoItemRow {
  id: number;
  pagoId: number;
  itemDeudaId: number;
  importePagado: number;
}

export interface Db {
  seq: {
    usuario: number;
    socio: number;
    puesto: number;
    motivo: number;
    lote: number;
    deuda: number;
    item: number;
    pago: number;
    pagoItem: number;
  };
  usuarios: UsuarioRow[];
  socios: SocioRow[];
  puestos: PuestoRow[];
  motivos: MotivoRow[];
  lotes: LoteRow[];
  deudas: DeudaRow[];
  items: ItemRow[];
  pagos: PagoRow[];
  pagoItems: PagoItemRow[];
}

const CLAVE_DB = 'mercagestion.demo.v1';
let cache: Db | null = null;

function semilla(): Db {
  const ahora = ahoraLocal();
  const filasSocios: [string, string, string, string | null, string | null][] = [
    ['40125874', 'Rosa Elena', 'Quispe Huamán', '987654321', 'Jr. Los Naranjos 245'],
    ['41876320', 'Julio César', 'Mamani Condori', '956321478', null],
    ['09452178', 'Elena Marisol', 'Ccori Flores', '945781236', 'Av. Las Flores 1020'],
    ['43310927', 'Víctor Hugo', 'Paredes Salas', '912457896', null],
    ['10873345', 'Marlene Soledad', 'Ramos Vega', '998745123', null],
    ['45201688', 'Pedro Pablo', 'Huanca Mendoza', '987123654', 'Mz. B Lt. 7, Villa Sur'],
    ['07219954', 'Carmen Rosa', 'Aliaga Torres', '965478231', null],
    ['46738105', 'Luis Alberto', 'Cárdenas Ruiz', null, null],
  ];
  const socios: SocioRow[] = filasSocios.map(([dni, nombres, apellidos, telefono, direccion], i) => ({
    id: i + 1,
    dni,
    nombres,
    apellidos,
    telefono,
    correo: null,
    direccion,
    estado: i === 7 ? Estado.INACTIVO : Estado.ACTIVO,
    fechaRegistro: ahora,
  }));

  const filasPuestos: [string, string, string, number, number | null][] = [
    ['A-001', 'Abarrotes', 'Abarrotes y bodega', 6, 1],
    ['A-002', 'Abarrotes', 'Menestras y granos', 4.5, 1],
    ['A-003', 'Abarrotes', 'Huevos y lácteos', 4, 2],
    ['A-004', 'Abarrotes', 'Local comunal (alquiler)', 12, null],
    ['F-001', 'Frutas', 'Frutas de estación', 5, 3],
    ['F-002', 'Frutas', 'Jugos y refrescos', 3.5, 3],
    ['F-003', 'Frutas', 'Frutas selectas', 5, 4],
    ['V-001', 'Verduras', 'Verduras y hortalizas', 6, 5],
    ['V-002', 'Verduras', 'Hierbas y condimentos', 3, 5],
    ['V-003', 'Verduras', 'Tubérculos', 6.5, 6],
    ['C-001', 'Carnes', 'Pollo y menudencias', 7, 7],
    ['C-002', 'Carnes', 'Carne de res', 7, 6],
    ['C-003', 'Carnes', 'Embutidos', 4, 2],
    ['P-001', 'Pescados', 'Pescados y mariscos', 6, 4],
    ['P-002', 'Pescados', 'Cámara frigorífica comunal', 10, null],
  ];
  const puestos: PuestoRow[] = filasPuestos.map(([codigo, sector, rubro, areaM2, socioId], i) => ({
    id: i + 1,
    codigo,
    sector,
    rubro,
    areaM2,
    estado: Estado.ACTIVO,
    tipoPropietario: socioId === null ? TipoPropietario.ASOCIACION : TipoPropietario.SOCIO,
    socioId,
  }));

  return {
    seq: { usuario: 2, socio: socios.length, puesto: puestos.length, motivo: 0, lote: 0, deuda: 0, item: 0, pago: 0, pagoItem: 0 },
    usuarios: [
      { id: 1, username: 'admin', password: 'admin123', nombreCompleto: 'Administrador del sistema', activo: true, rol: Rol.ADMINISTRADOR },
      { id: 2, username: 'cajero', password: 'cajero123', nombreCompleto: 'Cajero de turno', activo: true, rol: Rol.CAJERO },
    ],
    socios,
    puestos,
    motivos: [],
    lotes: [],
    deudas: [],
    items: [],
    pagos: [],
    pagoItems: [],
  };
}

export function db(): Db {
  if (!cache) {
    try {
      const guardado = localStorage.getItem(CLAVE_DB);
      cache = guardado ? (JSON.parse(guardado) as Db) : semilla();
    } catch {
      cache = semilla();
    }
  }
  return cache;
}

export function guardarDb(): void {
  try {
    localStorage.setItem(CLAVE_DB, JSON.stringify(cache));
  } catch {
  }
}

export function restablecerDb(): void {
  cache = null;
  try {
    localStorage.removeItem(CLAVE_DB);
  } catch {
  }
}

export function siguienteId(base: Db, tabla: keyof Db['seq']): number {
  base.seq[tabla] += 1;
  return base.seq[tabla];
}
