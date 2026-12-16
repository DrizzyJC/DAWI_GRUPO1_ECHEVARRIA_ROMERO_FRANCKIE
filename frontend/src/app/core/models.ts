export enum Rol {
  ADMINISTRADOR = 'ADMINISTRADOR',
  CAJERO = 'CAJERO',
}

export enum Estado {
  ACTIVO = 'ACTIVO',
  INACTIVO = 'INACTIVO',
}

export enum TipoPropietario {
  SOCIO = 'SOCIO',
  ASOCIACION = 'ASOCIACION',
}

export enum EstadoItem {
  PENDIENTE = 'PENDIENTE',
  PAGADO = 'PAGADO',
  ANULADO = 'ANULADO',
}

export enum MedioPago {
  EFECTIVO = 'EFECTIVO',
  BILLETERA = 'BILLETERA',
  TRANSFERENCIA = 'TRANSFERENCIA',
}

export enum FiltroMasivo {
  TODOS = 'TODOS',
  SECTOR = 'SECTOR',
  SOCIO = 'SOCIO',
  ASOCIACION = 'ASOCIACION',
  SOLO_SOCIOS = 'SOLO_SOCIOS',
  SELECCION = 'SELECCION',
}

export const ETIQUETA_ROL: Record<Rol, string> = {
  [Rol.ADMINISTRADOR]: 'Administrador',
  [Rol.CAJERO]: 'Cajero',
};

export const ETIQUETA_MEDIO_PAGO: Record<MedioPago, string> = {
  [MedioPago.EFECTIVO]: 'Efectivo',
  [MedioPago.BILLETERA]: 'Billetera digital (Yape, Plin)',
  [MedioPago.TRANSFERENCIA]: 'Transferencia',
};

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface LoginResponse {
  token: string;
  username: string;
  nombreCompleto: string;
  rol: Rol;
}

export interface Usuario {
  id: number;
  username: string;
  nombreCompleto: string;
  activo: boolean;
  rol: Rol;
}

export interface UsuarioRequest {
  username: string;
  password?: string;
  nombreCompleto: string;
  rol: Rol;
  activo?: boolean;
}

export interface Socio {
  id: number;
  dni: string;
  nombres: string;
  apellidos: string;
  telefono: string | null;
  correo: string | null;
  direccion: string | null;
  estado: Estado;
  fechaRegistro: string;
  cantidadPuestos: number;
}

export interface SocioRequest {
  dni: string;
  nombres: string;
  apellidos: string;
  telefono?: string | null;
  correo?: string | null;
  direccion?: string | null;
  estado?: Estado;
}

export interface FiltroSocios {
  q?: string;
  estado?: Estado | '';
  page?: number;
  size?: number;
}

export interface Puesto {
  id: number;
  codigo: string;
  sector: string;
  rubro: string | null;
  areaM2: number | null;
  estado: Estado;
  tipoPropietario: TipoPropietario;
  socioId: number | null;
  socioNombre: string | null;
  socioDni: string | null;
}

export interface PuestoRequest {
  codigo?: string | null;
  sector: string;
  rubro?: string | null;
  areaM2?: number | null;
  estado?: Estado;
  tipoPropietario: TipoPropietario;
  socioId: number | null;
}

export interface FiltroPuestos {
  q?: string;
  socioId?: number;
  tipo?: TipoPropietario | '';
  estado?: Estado | '';
  page?: number;
  size?: number;
}

export interface MotivoCobro {
  id: number;
  nombre: string;
  descripcion: string | null;
  activo: boolean;
}

export interface MotivoCobroRequest {
  nombre: string;
  descripcion?: string | null;
  activo?: boolean;
}

export interface ItemDeudaRequest {
  motivoCobroId: number;
  descripcion?: string | null;
  importe: number;
}

export interface DeudaRequest {
  puestoId: number;
  fechaEmision?: string;
  observacion?: string | null;
  items: ItemDeudaRequest[];
}

export interface DeudaResponse {
  deudaId: number;
  puestoCodigo: string;
  totalItems: number;
  totalImporte: number;
}

export interface MasivaRequest {
  motivoCobroId: number;
  importe: number;
  descripcion?: string | null;
  fechaEmision?: string;
  filtro: FiltroMasivo;
  sector?: string | null;
  socioId?: number | null;
  puestoIds?: number[];
}

export interface LoteResponse {
  loteId: number;
  totalItems: number;
  totalImporte: number;
  nombreArchivo?: string | null;
}

export interface ErrorFila {
  fila: number;
  mensaje: string;
}

export interface ErrorCarga {
  mensaje: string;
  errores: ErrorFila[];
}

export interface Titular {
  tipo: TipoPropietario;
  socioId: number | null;
  nombre: string;
  dni?: string | null;
}

export interface ItemDeuda {
  id: number;
  deudaId: number;
  puestoId: number;
  puestoCodigo: string;
  motivoCobroId: number;
  motivo: string;
  descripcion: string | null;
  importe: number;
  estado: EstadoItem;
  fechaEmision: string;
  pagoId: number | null;
}

export interface EstadoCuenta {
  titular: Titular;
  items: ItemDeuda[];
  totalPendiente: number;
  totalPagado: number;
}

export interface PagoRequest {
  itemIds: number[];
  medioPago: MedioPago;
  nroOperacion?: string | null;
}

export interface PagoDetalle {
  itemId: number;
  puestoCodigo: string;
  motivo: string;
  descripcion: string | null;
  importePagado: number;
}

export interface PagoResponse {
  id: number;
  fechaHora: string;
  total: number;
  medioPago: MedioPago;
  nroOperacion: string | null;
  titular: Titular;
  usuario: string;
  detalle: PagoDetalle[];
}

export interface CajaPago {
  id: number;
  hora: string;
  titular: string;
  medioPago: MedioPago;
  total: number;
  cantidadItems: number;
  usuario: string;
}

export interface TotalPorMedio {
  medioPago: MedioPago;
  cantidad: number;
  total: number;
}

export interface TotalPorUsuario {
  usuario: string;
  cantidad: number;
  total: number;
}

export interface ReporteCaja {
  fecha: string;
  pagos: CajaPago[];
  porMedioPago: TotalPorMedio[];
  porUsuario: TotalPorUsuario[];
  cantidadPagos: number;
  totalGeneral: number;
}

export interface DeudaPuestoItem {
  itemId: number;
  motivo: string;
  descripcion: string | null;
  fechaEmision: string;
  importe: number;
}

export interface DeudaPuesto {
  puestoCodigo: string;
  items: DeudaPuestoItem[];
  subtotal: number;
}

export interface DeudaSocio {
  titular: Titular;
  puestos: DeudaPuesto[];
  subtotal: number;
}

export interface ReporteDeudas {
  generadoEn: string;
  socios: DeudaSocio[];
  cantidadItems: number;
  totalGeneral: number;
}
