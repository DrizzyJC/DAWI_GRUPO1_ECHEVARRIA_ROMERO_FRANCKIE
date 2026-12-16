import { HttpErrorResponse, HttpInterceptorFn, HttpRequest, HttpResponse } from '@angular/common/http';
import { catchError, from, switchMap, throwError, timer } from 'rxjs';
import { ahoraLocal, hoyLocal } from '../fechas';
import { aplicarFiltroMasivo } from '../filtros';
import { r2 } from '../formato';
import { API_URL } from '../http-utils';
import {
  CajaPago,
  DeudaPuesto,
  DeudaRequest,
  DeudaResponse,
  DeudaSocio,
  ErrorCarga,
  ErrorFila,
  Estado,
  EstadoCuenta,
  EstadoItem,
  FiltroMasivo,
  ItemDeuda,
  LoginResponse,
  LoteResponse,
  MasivaRequest,
  MedioPago,
  MotivoCobro,
  MotivoCobroRequest,
  Page,
  PagoRequest,
  PagoResponse,
  Puesto,
  PuestoRequest,
  ReporteCaja,
  ReporteDeudas,
  Rol,
  Socio,
  SocioRequest,
  TipoPropietario,
  Titular,
  Usuario,
  UsuarioRequest,
} from '../models';
import { Db, DeudaRow, ItemRow, LoteRow, PagoRow, PuestoRow, SocioRow, UsuarioRow, db, guardarDb, siguienteId } from './mock-db';

class Falla extends Error {
  constructor(
    readonly estado: number,
    readonly cuerpo: unknown,
  ) {
    super(typeof cuerpo === 'string' ? cuerpo : 'Error simulado');
  }
}
const error400 = (mensaje: string): Falla => new Falla(400, mensaje);
const error404 = (mensaje: string): Falla => new Falla(404, mensaje);
const error409 = (mensaje: string): Falla => new Falla(409, mensaje);

const norm = (t: string): string => t.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();
const texto = (v: unknown): string => (typeof v === 'string' ? v.trim() : '');
const opcional = (v: unknown): string | null => texto(v) || null;
const porNombre = (a: string, b: string): number => a.localeCompare(b, 'es', { numeric: true });

function paginar<T>(filas: T[], q: URLSearchParams): Page<T> {
  const size = Math.max(1, Number(q.get('size')) || 10);
  const number = Math.max(0, Number(q.get('page')) || 0);
  return {
    content: filas.slice(number * size, (number + 1) * size),
    totalElements: filas.length,
    totalPages: Math.ceil(filas.length / size),
    number,
    size,
  };
}

interface Contexto {
  req: HttpRequest<unknown>;
  base: Db;
  params: string[];
  q: URLSearchParams;
  usuario: UsuarioRow | null;
}
interface Respuesta {
  estado?: number;
  cuerpo: unknown;
}
type Manejador = (c: Contexto) => Respuesta | Promise<Respuesta>;

const cuerpoDe = <T>(c: Contexto): T => (c.req.body ?? {}) as T;
const idDe = (c: Contexto): number => Number(c.params[0]);
const usuarioActual = (c: Contexto): UsuarioRow => {
  if (!c.usuario) throw new Falla(401, 'Debe iniciar sesión.');
  return c.usuario;
};

function fakeJwt(u: UsuarioRow): string {
  const b64 = (o: object): string => btoa(JSON.stringify(o)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  const exp = Math.floor(Date.now() / 1000) + 60 * 60;
  return `${b64({ alg: 'none', typ: 'JWT' })}.${b64({ sub: u.username, uid: u.id, rol: u.rol, exp })}.demo`;
}

function usuarioDelToken(req: HttpRequest<unknown>, base: Db): UsuarioRow | null {
  const cabecera = req.headers.get('Authorization');
  if (!cabecera?.startsWith('Bearer ')) return null;
  try {
    const carga = cabecera.slice(7).split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const { uid, exp } = JSON.parse(atob(carga)) as { uid: number; exp: number };
    if (exp * 1000 < Date.now()) return null;
    return base.usuarios.find((u) => u.id === uid && u.activo) ?? null;
  } catch {
    return null;
  }
}

const TITULAR_ASOCIACION: Titular = { tipo: TipoPropietario.ASOCIACION, socioId: null, nombre: 'Asociación', dni: null };

const titularDeSocio = (s: SocioRow): Titular => ({
  tipo: TipoPropietario.SOCIO,
  socioId: s.id,
  nombre: `${s.nombres} ${s.apellidos}`,
  dni: s.dni,
});

function titularDePuesto(base: Db, p: PuestoRow): Titular {
  if (p.tipoPropietario === TipoPropietario.ASOCIACION) return TITULAR_ASOCIACION;
  const socio = base.socios.find((s) => s.id === p.socioId);
  return socio ? titularDeSocio(socio) : TITULAR_ASOCIACION;
}

const usuarioDto = (u: UsuarioRow): Usuario => ({
  id: u.id,
  username: u.username,
  nombreCompleto: u.nombreCompleto,
  activo: u.activo,
  rol: u.rol,
});

const socioDto = (base: Db, s: SocioRow): Socio => ({
  ...s,
  cantidadPuestos: base.puestos.filter((p) => p.socioId === s.id).length,
});

function puestoDto(base: Db, p: PuestoRow): Puesto {
  const socio = p.socioId === null ? undefined : base.socios.find((s) => s.id === p.socioId);
  return { ...p, socioNombre: socio ? `${socio.nombres} ${socio.apellidos}` : null, socioDni: socio?.dni ?? null };
}

function puestoDeItem(base: Db, item: ItemRow): PuestoRow {
  const deuda = base.deudas.find((d) => d.id === item.deudaId);
  const puesto = base.puestos.find((p) => p.id === deuda?.puestoId);
  if (!puesto) throw new Falla(500, 'Dato inconsistente en la base de demostración.');
  return puesto;
}

function itemDto(base: Db, item: ItemRow): ItemDeuda {
  const deuda = base.deudas.find((d) => d.id === item.deudaId);
  const motivo = base.motivos.find((m) => m.id === item.motivoCobroId);
  const puesto = puestoDeItem(base, item);
  const pagoItem = base.pagoItems.find((x) => x.itemDeudaId === item.id);
  return {
    id: item.id,
    deudaId: item.deudaId,
    puestoId: puesto.id,
    puestoCodigo: puesto.codigo,
    motivoCobroId: item.motivoCobroId,
    motivo: motivo?.nombre ?? '',
    descripcion: item.descripcion,
    importe: item.importe,
    estado: item.estado,
    fechaEmision: deuda?.fechaEmision ?? '',
    pagoId: pagoItem?.pagoId ?? null,
  };
}

function estadoCuentaDe(base: Db, titular: Titular): EstadoCuenta {
  const esDelTitular = (p: PuestoRow): boolean =>
    titular.tipo === TipoPropietario.ASOCIACION
      ? p.tipoPropietario === TipoPropietario.ASOCIACION
      : p.tipoPropietario === TipoPropietario.SOCIO && p.socioId === titular.socioId;
  const idsPuestos = new Set(base.puestos.filter(esDelTitular).map((p) => p.id));
  const idsDeudas = new Set(base.deudas.filter((d) => idsPuestos.has(d.puestoId)).map((d) => d.id));
  const items = base.items
    .filter((i) => idsDeudas.has(i.deudaId))
    .map((i) => itemDto(base, i))
    .sort((a, b) => b.fechaEmision.localeCompare(a.fechaEmision) || porNombre(a.puestoCodigo, b.puestoCodigo) || a.id - b.id);
  const suma = (estado: EstadoItem): number => r2(items.filter((i) => i.estado === estado).reduce((s, i) => s + i.importe, 0));
  return { titular, items, totalPendiente: suma(EstadoItem.PENDIENTE), totalPagado: suma(EstadoItem.PAGADO) };
}

function pagoDto(base: Db, p: PagoRow): PagoResponse {
  const detalle = base.pagoItems
    .filter((x) => x.pagoId === p.id)
    .map((x) => {
      const item = base.items.find((i) => i.id === x.itemDeudaId);
      if (!item) throw new Falla(500, 'Dato inconsistente en la base de demostración.');
      const dto = itemDto(base, item);
      return { itemId: item.id, puestoCodigo: dto.puestoCodigo, motivo: dto.motivo, descripcion: item.descripcion, importePagado: x.importePagado };
    });
  const socio = p.socioId === null ? undefined : base.socios.find((s) => s.id === p.socioId);
  return {
    id: p.id,
    fechaHora: p.fechaHora,
    total: p.total,
    medioPago: p.medioPago,
    nroOperacion: p.nroOperacion,
    titular: socio ? titularDeSocio(socio) : TITULAR_ASOCIACION,
    usuario: base.usuarios.find((u) => u.id === p.usuarioId)?.nombreCompleto ?? '',
    detalle,
  };
}

const login: Manejador = (c) => {
  const { username, password } = cuerpoDe<{ username?: string; password?: string }>(c);
  const u = c.base.usuarios.find((x) => x.username.toLowerCase() === texto(username).toLowerCase());
  if (!u || u.password !== password) throw new Falla(401, 'Usuario o contraseña incorrectos.');
  if (!u.activo) throw new Falla(401, 'El usuario está desactivado. Consulte con el administrador.');
  const cuerpo: LoginResponse = { token: fakeJwt(u), username: u.username, nombreCompleto: u.nombreCompleto, rol: u.rol };
  return { cuerpo };
};

const cambiarPassword: Manejador = (c) => {
  const { actual, nueva } = cuerpoDe<{ actual?: string; nueva?: string }>(c);
  const u = usuarioActual(c);
  if (u.password !== actual) throw error400('La contraseña actual no es correcta.');
  if (!nueva || nueva.length < 8) throw error400('La nueva contraseña debe tener al menos 8 caracteres.');
  u.password = nueva;
  return { cuerpo: 'Contraseña actualizada.' };
};

const listarUsuarios: Manejador = (c) => ({
  cuerpo: [...c.base.usuarios].sort((a, b) => porNombre(a.nombreCompleto, b.nombreCompleto)).map(usuarioDto),
});

const crearUsuario: Manejador = (c) => {
  const b = cuerpoDe<UsuarioRequest>(c);
  const username = texto(b.username).toLowerCase();
  if (!/^[a-z0-9._-]{3,40}$/.test(username)) {
    throw error400('El usuario debe tener de 3 a 40 caracteres: letras minúsculas, números, punto, guion o guion bajo.');
  }
  const nombre = texto(b.nombreCompleto);
  if (!nombre) throw error400('El nombre completo es obligatorio.');
  if (!Object.values(Rol).includes(b.rol)) throw error400('Elija el rol del usuario.');
  if (!b.password || b.password.length < 8) throw error400('La contraseña debe tener al menos 8 caracteres.');
  if (c.base.usuarios.some((u) => u.username === username)) throw error409(`Ya existe el usuario «${username}».`);
  const nuevo: UsuarioRow = {
    id: siguienteId(c.base, 'usuario'),
    username,
    password: b.password,
    nombreCompleto: nombre,
    activo: true,
    rol: b.rol,
  };
  c.base.usuarios.push(nuevo);
  return { estado: 201, cuerpo: usuarioDto(nuevo) };
};

const editarUsuario: Manejador = (c) => {
  const u = c.base.usuarios.find((x) => x.id === idDe(c));
  if (!u) throw error404('El usuario no existe.');
  const b = cuerpoDe<UsuarioRequest>(c);
  const nombre = texto(b.nombreCompleto);
  if (!nombre) throw error400('El nombre completo es obligatorio.');
  if (!Object.values(Rol).includes(b.rol)) throw error400('Elija el rol del usuario.');
  const propio = u.id === usuarioActual(c).id;
  if (propio && b.activo === false) throw error409('No puede desactivar su propio usuario.');
  if (propio && b.rol !== Rol.ADMINISTRADOR) throw error409('No puede quitarse a sí mismo el rol de administrador.');
  if (b.password) {
    if (b.password.length < 8) throw error400('La contraseña debe tener al menos 8 caracteres.');
    u.password = b.password;
  }
  u.nombreCompleto = nombre;
  u.rol = b.rol;
  u.activo = b.activo ?? u.activo;
  return { cuerpo: usuarioDto(u) };
};

function leerSocio(base: Db, b: SocioRequest, idActual: number | null) {
  const dni = texto(b.dni);
  const nombres = texto(b.nombres);
  const apellidos = texto(b.apellidos);
  if (!/^\d{8}$/.test(dni)) throw error400('El DNI debe tener 8 dígitos.');
  if (!nombres) throw error400('Los nombres son obligatorios.');
  if (!apellidos) throw error400('Los apellidos son obligatorios.');
  const correo = opcional(b.correo);
  if (correo && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(correo)) throw error400('El correo no tiene un formato válido.');
  const telefono = opcional(b.telefono);
  if (telefono && !/^[0-9+() -]{6,15}$/.test(telefono)) throw error400('El teléfono no es válido.');
  if (base.socios.some((s) => s.dni === dni && s.id !== idActual)) throw error409(`Ya existe un socio con el DNI ${dni}.`);
  return { dni, nombres, apellidos, telefono, correo, direccion: opcional(b.direccion) };
}

const listarSocios: Manejador = (c) => {
  const q = norm(c.q.get('q') ?? '').trim();
  const estado = c.q.get('estado');
  const filas = c.base.socios
    .filter((s) => (!estado || s.estado === estado) && (!q || norm(`${s.dni} ${s.nombres} ${s.apellidos}`).includes(q)))
    .sort((a, b) => porNombre(a.apellidos, b.apellidos) || porNombre(a.nombres, b.nombres));
  return { cuerpo: paginar(filas.map((s) => socioDto(c.base, s)), c.q) };
};

const crearSocio: Manejador = (c) => {
  const datos = leerSocio(c.base, cuerpoDe<SocioRequest>(c), null);
  const nuevo: SocioRow = { id: siguienteId(c.base, 'socio'), ...datos, estado: Estado.ACTIVO, fechaRegistro: ahoraLocal() };
  c.base.socios.push(nuevo);
  return { estado: 201, cuerpo: socioDto(c.base, nuevo) };
};

const editarSocio: Manejador = (c) => {
  const socio = c.base.socios.find((s) => s.id === idDe(c));
  if (!socio) throw error404('El socio no existe.');
  const b = cuerpoDe<SocioRequest>(c);
  Object.assign(socio, leerSocio(c.base, b, socio.id));
  if (b.estado && Object.values(Estado).includes(b.estado)) socio.estado = b.estado;
  return { cuerpo: socioDto(c.base, socio) };
};

const cuentaSocio: Manejador = (c) => {
  const socio = c.base.socios.find((s) => s.id === idDe(c));
  if (!socio) throw error404('El socio no existe.');
  return { cuerpo: estadoCuentaDe(c.base, titularDeSocio(socio)) };
};

const cuentaAsociacion: Manejador = (c) => ({ cuerpo: estadoCuentaDe(c.base, TITULAR_ASOCIACION) });

function siguienteCodigo(base: Db, sector: string): string {
  const inicial = norm(sector).charAt(0).toUpperCase();
  const prefijo = /[A-Z]/.test(inicial) ? inicial : 'P';
  const mayor = base.puestos
    .filter((p) => p.codigo.startsWith(`${prefijo}-`))
    .reduce((m, p) => Math.max(m, Number(p.codigo.slice(prefijo.length + 1)) || 0), 0);
  return `${prefijo}-${String(mayor + 1).padStart(3, '0')}`;
}

function leerPuesto(base: Db, b: PuestoRequest) {
  const tipo = b.tipoPropietario;
  if (!Object.values(TipoPropietario).includes(tipo)) throw error400('Indique si el dueño del puesto es un socio o la asociación.');
  const socioId = b.socioId ?? null;
  if (tipo === TipoPropietario.SOCIO && socioId === null) throw error400('Un puesto de socio debe indicar quién es el socio dueño.');
  if (tipo === TipoPropietario.ASOCIACION && socioId !== null) throw error400('Un puesto de la asociación no puede tener un socio asignado.');
  if (socioId !== null && !base.socios.some((s) => s.id === socioId)) throw error400('El socio indicado no existe.');
  const sector = texto(b.sector);
  if (!sector) throw error400('El sector es obligatorio.');
  const area = b.areaM2 === null || b.areaM2 === undefined || (b.areaM2 as unknown) === '' ? null : Number(b.areaM2);
  if (area !== null && !(area > 0)) throw error400('El área debe ser mayor que cero.');
  const estado = b.estado ?? Estado.ACTIVO;
  if (!Object.values(Estado).includes(estado)) throw error400('El estado del puesto no es válido.');
  return { tipo, socioId, sector, rubro: opcional(b.rubro), area, estado };
}

const listarPuestos: Manejador = (c) => {
  const q = norm(c.q.get('q') ?? '').trim();
  const socioId = c.q.get('socioId');
  const tipo = c.q.get('tipo');
  const estado = c.q.get('estado');
  const filas = c.base.puestos
    .map((p) => puestoDto(c.base, p))
    .filter(
      (p) =>
        (!socioId || p.socioId === Number(socioId)) &&
        (!tipo || p.tipoPropietario === tipo) &&
        (!estado || p.estado === estado) &&
        (!q || norm(`${p.codigo} ${p.sector} ${p.rubro ?? ''} ${p.socioNombre ?? 'asociacion'} ${p.socioDni ?? ''}`).includes(q)),
    )
    .sort((a, b) => porNombre(a.codigo, b.codigo));
  return { cuerpo: paginar(filas, c.q) };
};

const crearPuesto: Manejador = (c) => {
  const b = cuerpoDe<PuestoRequest>(c);
  const d = leerPuesto(c.base, b);
  let codigo = texto(b.codigo).toUpperCase();
  if (codigo === '') {
    codigo = siguienteCodigo(c.base, d.sector);
  } else if (!/^[A-Z0-9][A-Z0-9-]{0,19}$/.test(codigo)) {
    throw error400('El código solo admite letras, números y guion (hasta 20 caracteres).');
  }
  if (c.base.puestos.some((p) => p.codigo === codigo)) throw error409(`Ya existe un puesto con el código ${codigo}.`);
  const nuevo: PuestoRow = {
    id: siguienteId(c.base, 'puesto'),
    codigo,
    sector: d.sector,
    rubro: d.rubro,
    areaM2: d.area,
    estado: d.estado,
    tipoPropietario: d.tipo,
    socioId: d.socioId,
  };
  c.base.puestos.push(nuevo);
  return { estado: 201, cuerpo: puestoDto(c.base, nuevo) };
};

const editarPuesto: Manejador = (c) => {
  const puesto = c.base.puestos.find((p) => p.id === idDe(c));
  if (!puesto) throw error404('El puesto no existe.');
  const d = leerPuesto(c.base, cuerpoDe<PuestoRequest>(c));
  Object.assign(puesto, { sector: d.sector, rubro: d.rubro, areaM2: d.area, estado: d.estado, tipoPropietario: d.tipo, socioId: d.socioId });
  return { cuerpo: puestoDto(c.base, puesto) };
};

function leerMotivo(base: Db, b: MotivoCobroRequest, idActual: number | null) {
  const nombre = texto(b.nombre);
  if (!nombre) throw error400('El nombre del motivo es obligatorio.');
  if (nombre.length > 80) throw error400('El nombre del motivo admite hasta 80 caracteres.');
  if (base.motivos.some((m) => norm(m.nombre) === norm(nombre) && m.id !== idActual)) {
    throw error409(`Ya existe un motivo llamado «${nombre}».`);
  }
  const descripcion = opcional(b.descripcion);
  if (descripcion && descripcion.length > 200) throw error400('La descripción admite hasta 200 caracteres.');
  return { nombre, descripcion };
}

const listarMotivos: Manejador = (c) => {
  const soloActivos = c.q.get('soloActivos') === 'true';
  const filas = c.base.motivos.filter((m) => !soloActivos || m.activo).sort((a, b) => porNombre(a.nombre, b.nombre));
  return { cuerpo: filas as MotivoCobro[] };
};

const crearMotivo: Manejador = (c) => {
  const datos = leerMotivo(c.base, cuerpoDe<MotivoCobroRequest>(c), null);
  const nuevo = { id: siguienteId(c.base, 'motivo'), ...datos, activo: true };
  c.base.motivos.push(nuevo);
  return { estado: 201, cuerpo: nuevo };
};

const editarMotivo: Manejador = (c) => {
  const motivo = c.base.motivos.find((m) => m.id === idDe(c));
  if (!motivo) throw error404('El motivo de cobro no existe.');
  const b = cuerpoDe<MotivoCobroRequest>(c);
  Object.assign(motivo, leerMotivo(c.base, b, motivo.id));
  motivo.activo = b.activo ?? motivo.activo;
  return { cuerpo: motivo };
};

function leerFecha(valor: unknown): string {
  const fecha = texto(valor);
  if (fecha === '') return hoyLocal();
  if (!/^\d{4}-\d{2}-\d{2}$/.test(fecha)) throw error400('La fecha de emisión no es válida.');
  return fecha;
}

function leerImporte(valor: unknown, etiqueta = ''): number {
  const n = typeof valor === 'number' ? valor : Number(valor);
  const inicio = etiqueta ? `${etiqueta}: el` : 'El';
  if (!Number.isFinite(n) || n <= 0) throw error400(`${inicio} importe debe ser mayor que cero.`);
  if (Math.abs(n * 100 - Math.round(n * 100)) > 1e-6) throw error400(`${inicio} importe admite como máximo dos decimales.`);
  return r2(n);
}

interface ItemNuevo {
  motivoCobroId: number;
  descripcion: string | null;
  importe: number;
}

function agregarItems(base: Db, deudaId: number, items: ItemNuevo[]): void {
  for (const it of items) {
    base.items.push({
      id: siguienteId(base, 'item'),
      deudaId,
      motivoCobroId: it.motivoCobroId,
      descripcion: it.descripcion,
      importe: it.importe,
      estado: EstadoItem.PENDIENTE,
      version: 0,
    });
  }
}

function agregarDeuda(base: Db, puestoId: number, fecha: string, observacion: string | null, loteId: number | null, usuarioId: number): DeudaRow {
  const deuda: DeudaRow = { id: siguienteId(base, 'deuda'), puestoId, fechaEmision: fecha, observacion, loteId, usuarioId };
  base.deudas.push(deuda);
  return deuda;
}

function agregarLote(base: Db, tipo: LoteRow['tipo'], archivo: string | null, items: number, importe: number, usuarioId: number): LoteRow {
  const lote: LoteRow = {
    id: siguienteId(base, 'lote'),
    tipo,
    nombreArchivo: archivo,
    fechaHora: ahoraLocal(),
    totalItems: items,
    totalImporte: r2(importe),
    usuarioId,
  };
  base.lotes.push(lote);
  return lote;
}

const crearDeuda: Manejador = (c) => {
  const b = cuerpoDe<DeudaRequest>(c);
  const puesto = c.base.puestos.find((p) => p.id === b.puestoId);
  if (!puesto) throw error404('El puesto indicado no existe.');
  if (puesto.estado !== Estado.ACTIVO) throw error409(`El puesto ${puesto.codigo} está inactivo. Actívelo para generarle deudas.`);
  if (!Array.isArray(b.items) || b.items.length === 0) throw error400('Agregue al menos un ítem a la deuda.');
  const fecha = leerFecha(b.fechaEmision);
  const nuevos: ItemNuevo[] = b.items.map((it, i) => {
    const etiqueta = `Ítem ${i + 1}`;
    const motivo = c.base.motivos.find((m) => m.id === it.motivoCobroId);
    if (!motivo) throw error400(`${etiqueta}: el motivo de cobro no existe.`);
    if (!motivo.activo) throw error409(`${etiqueta}: el motivo «${motivo.nombre}» está desactivado.`);
    return { motivoCobroId: motivo.id, descripcion: opcional(it.descripcion), importe: leerImporte(it.importe, etiqueta) };
  });
  const deuda = agregarDeuda(c.base, puesto.id, fecha, opcional(b.observacion), null, usuarioActual(c).id);
  agregarItems(c.base, deuda.id, nuevos);
  const cuerpo: DeudaResponse = {
    deudaId: deuda.id,
    puestoCodigo: puesto.codigo,
    totalItems: nuevos.length,
    totalImporte: r2(nuevos.reduce((s, i) => s + i.importe, 0)),
  };
  return { estado: 201, cuerpo };
};

const generarMasiva: Manejador = (c) => {
  const b = cuerpoDe<MasivaRequest>(c);
  const motivo = c.base.motivos.find((m) => m.id === b.motivoCobroId);
  if (!motivo) throw error400('Elija un motivo de cobro.');
  if (!motivo.activo) throw error409(`El motivo «${motivo.nombre}» está desactivado.`);
  const importe = leerImporte(b.importe);
  const fecha = leerFecha(b.fechaEmision);
  if (!Object.values(FiltroMasivo).includes(b.filtro)) throw error400('Elija a qué puestos se aplicará la deuda.');
  const alcance = aplicarFiltroMasivo(c.base.puestos, b);
  if (alcance.length === 0) throw error409('Ningún puesto activo cumple el criterio elegido.');
  const usuarioId = usuarioActual(c).id;
  const lote = agregarLote(c.base, 'MASIVA', null, alcance.length, alcance.length * importe, usuarioId);
  const descripcion = opcional(b.descripcion);
  for (const puesto of alcance) {
    const deuda = agregarDeuda(c.base, puesto.id, fecha, null, lote.id, usuarioId);
    agregarItems(c.base, deuda.id, [{ motivoCobroId: motivo.id, descripcion, importe }]);
  }
  const cuerpo: LoteResponse = { loteId: lote.id, totalItems: lote.totalItems, totalImporte: lote.totalImporte };
  return { estado: 201, cuerpo };
};

function leerCsv(contenido: string): string[][] {
  const limpio = contenido.replace(/^\uFEFF/, '');
  const primera = limpio.split(/\r?\n/, 1)[0] ?? '';
  const separador = (primera.match(/;/g)?.length ?? 0) > (primera.match(/,/g)?.length ?? 0) ? ';' : ',';
  const filas: string[][] = [];
  let fila: string[] = [];
  let campo = '';
  let entreComillas = false;
  for (let i = 0; i < limpio.length; i++) {
    const ch = limpio[i];
    if (entreComillas) {
      if (ch === '"') {
        if (limpio[i + 1] === '"') {
          campo += '"';
          i++;
        } else {
          entreComillas = false;
        }
      } else {
        campo += ch;
      }
    } else if (ch === '"') {
      entreComillas = true;
    } else if (ch === separador) {
      fila.push(campo);
      campo = '';
    } else if (ch === '\n' || ch === '\r') {
      if (ch === '\r' && limpio[i + 1] === '\n') i++;
      fila.push(campo);
      filas.push(fila);
      fila = [];
      campo = '';
    } else {
      campo += ch;
    }
  }
  if (campo !== '' || fila.length > 0) {
    fila.push(campo);
    filas.push(fila);
  }
  return filas;
}

function importeDeTexto(bruto: string): number | null {
  let t = bruto.replace(/S\/\.?/i, '').replace(/\s/g, '');
  t = t.includes(',') && !t.includes('.') ? t.replace(',', '.') : t.replace(/,/g, '');
  if (!/^\d+(\.\d{1,2})?$/.test(t)) return null;
  const n = Number(t);
  return n > 0 ? n : null;
}

const cargarArchivo: Manejador = async (c) => {
  const formulario = c.req.body;
  const archivo = formulario instanceof FormData ? formulario.get('archivo') : null;
  if (!(archivo instanceof File)) throw error400('Adjunte un archivo CSV con las deudas.');
  if (!/\.csv$/i.test(archivo.name)) {
    throw error400('En el modo de demostración solo se leen archivos CSV. El servidor real también acepta Excel (.xlsx).');
  }
  const filas = leerCsv(await archivo.text());
  const cabecera = (filas[0] ?? []).map((t) => norm(t.trim()));
  const columna = (...alias: string[]): number => cabecera.findIndex((t) => alias.includes(t));
  const iPuesto = columna('puesto', 'codigo');
  const iMotivo = columna('motivo');
  const iDescripcion = columna('descripcion');
  const iImporte = columna('importe', 'monto');
  if (iPuesto < 0 || iMotivo < 0 || iImporte < 0) {
    const cuerpo: ErrorCarga = {
      mensaje: 'La primera fila del archivo debe tener las columnas: puesto, motivo, descripcion, importe.',
      errores: [],
    };
    throw new Falla(400, cuerpo);
  }

  const errores: ErrorFila[] = [];
  const validas: { puesto: PuestoRow; item: ItemNuevo }[] = [];
  filas.slice(1).forEach((celdas, i) => {
    const fila = i + 2;
    if (celdas.every((t) => t.trim() === '')) return;
    const antes = errores.length;
    const codigo = (celdas[iPuesto] ?? '').trim().toUpperCase();
    const nombreMotivo = (celdas[iMotivo] ?? '').trim();
    const importeBruto = (celdas[iImporte] ?? '').trim();
    const puesto = c.base.puestos.find((p) => p.codigo === codigo);
    const motivo = c.base.motivos.find((m) => norm(m.nombre) === norm(nombreMotivo));
    const importe = importeDeTexto(importeBruto);
    if (!codigo) errores.push({ fila, mensaje: 'Falta el código del puesto.' });
    else if (!puesto) errores.push({ fila, mensaje: `El puesto «${codigo}» no existe.` });
    else if (puesto.estado !== Estado.ACTIVO) errores.push({ fila, mensaje: `El puesto «${codigo}» está inactivo.` });
    if (!nombreMotivo) errores.push({ fila, mensaje: 'Falta el motivo de cobro.' });
    else if (!motivo) errores.push({ fila, mensaje: `El motivo «${nombreMotivo}» no existe.` });
    else if (!motivo.activo) errores.push({ fila, mensaje: `El motivo «${nombreMotivo}» está desactivado.` });
    if (importe === null) errores.push({ fila, mensaje: `El importe «${importeBruto}» no es válido (mayor que cero, máximo dos decimales).` });
    if (errores.length === antes && puesto && motivo && importe !== null) {
      const descripcion = iDescripcion >= 0 ? opcional(celdas[iDescripcion]) : null;
      validas.push({ puesto, item: { motivoCobroId: motivo.id, descripcion, importe: r2(importe) } });
    }
  });

  if (errores.length > 0) {
    const cuerpo: ErrorCarga = {
      mensaje: `No se registró ninguna deuda: el archivo tiene ${errores.length} ${errores.length === 1 ? 'error' : 'errores'}. Corríjalos y vuelva a cargarlo.`,
      errores,
    };
    throw new Falla(400, cuerpo);
  }
  if (validas.length === 0) {
    const cuerpo: ErrorCarga = { mensaje: 'El archivo no tiene filas con deudas para registrar.', errores: [] };
    throw new Falla(400, cuerpo);
  }

  const usuarioId = usuarioActual(c).id;
  const total = validas.reduce((s, v) => s + v.item.importe, 0);
  const lote = agregarLote(c.base, 'CARGA', archivo.name, validas.length, total, usuarioId);
  const porPuesto = new Map<number, ItemNuevo[]>();
  for (const v of validas) porPuesto.set(v.puesto.id, [...(porPuesto.get(v.puesto.id) ?? []), v.item]);
  const fecha = hoyLocal();
  for (const [puestoId, items] of porPuesto) {
    const deuda = agregarDeuda(c.base, puestoId, fecha, null, lote.id, usuarioId);
    agregarItems(c.base, deuda.id, items);
  }
  const cuerpo: LoteResponse = {
    loteId: lote.id,
    totalItems: lote.totalItems,
    totalImporte: lote.totalImporte,
    nombreArchivo: archivo.name,
  };
  return { estado: 201, cuerpo };
};

const anularItem: Manejador = (c) => {
  const item = c.base.items.find((i) => i.id === idDe(c));
  if (!item) throw error404('El ítem no existe.');
  if (item.estado !== EstadoItem.PENDIENTE) {
    throw error409(`Solo se pueden anular ítems pendientes; este ítem está ${item.estado.toLowerCase()}.`);
  }
  item.estado = EstadoItem.ANULADO;
  item.version += 1;
  return { cuerpo: itemDto(c.base, item) };
};

const registrarPago: Manejador = (c) => {
  const b = cuerpoDe<PagoRequest>(c);
  const ids = Array.isArray(b.itemIds) ? [...new Set(b.itemIds.map(Number))] : [];
  if (ids.length === 0) throw error400('Seleccione al menos un ítem para pagar.');
  if (!Object.values(MedioPago).includes(b.medioPago)) throw error400('Elija el medio de pago.');
  const nroOperacion = opcional(b.nroOperacion);
  if (nroOperacion && nroOperacion.length > 30) throw error400('El número de operación admite hasta 30 caracteres.');

  const items = ids.map((id) => {
    const item = c.base.items.find((i) => i.id === id);
    if (!item) throw error404(`El ítem ${id} no existe.`);
    return item;
  });
  for (const item of items) {
    if (item.estado !== EstadoItem.PENDIENTE) {
      const dto = itemDto(c.base, item);
      throw error409(`El ítem «${dto.motivo}» del puesto ${dto.puestoCodigo} ya no está pendiente (${item.estado.toLowerCase()}).`);
    }
  }
  const titulares = new Set(items.map((i) => titularDePuesto(c.base, puestoDeItem(c.base, i)).socioId ?? 0));
  if (titulares.size > 1) throw error409('Los ítems de un mismo pago deben ser de un solo titular (un socio o la asociación).');

  const titular = titularDePuesto(c.base, puestoDeItem(c.base, items[0]));
  const total = r2(items.reduce((s, i) => s + i.importe, 0));
  const pago: PagoRow = {
    id: siguienteId(c.base, 'pago'),
    fechaHora: ahoraLocal(),
    total,
    medioPago: b.medioPago,
    nroOperacion,
    socioId: titular.socioId,
    usuarioId: usuarioActual(c).id,
  };
  c.base.pagos.push(pago);
  for (const item of items) {
    c.base.pagoItems.push({ id: siguienteId(c.base, 'pagoItem'), pagoId: pago.id, itemDeudaId: item.id, importePagado: item.importe });
    item.estado = EstadoItem.PAGADO;
    item.version += 1;
  }
  return { estado: 201, cuerpo: pagoDto(c.base, pago) };
};

const reporteCaja: Manejador = (c) => {
  const fecha = c.q.get('fecha') || hoyLocal();
  const delDia = c.base.pagos.filter((p) => p.fechaHora.startsWith(fecha)).sort((a, b) => a.fechaHora.localeCompare(b.fechaHora));
  const pagos: CajaPago[] = delDia.map((p) => {
    const dto = pagoDto(c.base, p);
    return {
      id: p.id,
      hora: p.fechaHora.slice(11, 19),
      titular: dto.titular.nombre,
      medioPago: p.medioPago,
      total: p.total,
      cantidadItems: dto.detalle.length,
      usuario: dto.usuario,
    };
  });
  const suma = (lista: CajaPago[]): number => r2(lista.reduce((s, p) => s + p.total, 0));
  const porMedioPago = Object.values(MedioPago)
    .map((medioPago) => {
      const lista = pagos.filter((p) => p.medioPago === medioPago);
      return { medioPago, cantidad: lista.length, total: suma(lista) };
    })
    .filter((m) => m.cantidad > 0);
  const porUsuario = [...new Set(pagos.map((p) => p.usuario))].sort(porNombre).map((usuario) => {
    const lista = pagos.filter((p) => p.usuario === usuario);
    return { usuario, cantidad: lista.length, total: suma(lista) };
  });
  const cuerpo: ReporteCaja = { fecha, pagos, porMedioPago, porUsuario, cantidadPagos: pagos.length, totalGeneral: suma(pagos) };
  return { cuerpo };
};

const reporteDeudas: Manejador = (c) => {
  const filtroSocio = c.q.get('socioId');
  const pendientes = c.base.items
    .filter((i) => i.estado === EstadoItem.PENDIENTE)
    .map((i) => itemDto(c.base, i))
    .sort((a, b) => a.fechaEmision.localeCompare(b.fechaEmision) || a.id - b.id);

  const grupos = new Map<string, DeudaSocio>();
  let cantidadItems = 0;
  for (const item of pendientes) {
    const puesto = c.base.puestos.find((p) => p.id === item.puestoId);
    if (!puesto) continue;
    const titular = titularDePuesto(c.base, puesto);
    if (filtroSocio && String(titular.socioId) !== filtroSocio) continue;
    const clave = titular.socioId === null ? 'asociacion' : `socio-${titular.socioId}`;
    const grupo = grupos.get(clave) ?? { titular, puestos: [], subtotal: 0 };
    grupos.set(clave, grupo);
    let bloque = grupo.puestos.find((p) => p.puestoCodigo === item.puestoCodigo);
    if (!bloque) {
      bloque = { puestoCodigo: item.puestoCodigo, items: [], subtotal: 0 };
      grupo.puestos.push(bloque);
    }
    bloque.items.push({ itemId: item.id, motivo: item.motivo, descripcion: item.descripcion, fechaEmision: item.fechaEmision, importe: item.importe });
    bloque.subtotal = r2(bloque.subtotal + item.importe);
    grupo.subtotal = r2(grupo.subtotal + item.importe);
    cantidadItems++;
  }
  const socios = [...grupos.values()]
    .map((g) => ({ ...g, puestos: g.puestos.sort((a: DeudaPuesto, b: DeudaPuesto) => porNombre(a.puestoCodigo, b.puestoCodigo)) }))
    .sort((a, b) => {
      if (a.titular.socioId === null) return 1;
      if (b.titular.socioId === null) return -1;
      return porNombre(a.titular.nombre, b.titular.nombre);
    });
  const cuerpo: ReporteDeudas = {
    generadoEn: ahoraLocal(),
    socios,
    cantidadItems,
    totalGeneral: r2(socios.reduce((s, g) => s + g.subtotal, 0)),
  };
  return { cuerpo };
};

interface Ruta {
  metodo: string;
  patron: RegExp;
  roles: Rol[] | null;
  manejar: Manejador;
}

const ADMIN = [Rol.ADMINISTRADOR];
const AMBOS = [Rol.ADMINISTRADOR, Rol.CAJERO];

const rutas: Ruta[] = [
  { metodo: 'POST', patron: /^\/auth\/login$/, roles: null, manejar: login },
  { metodo: 'PUT', patron: /^\/auth\/password$/, roles: AMBOS, manejar: cambiarPassword },
  { metodo: 'GET', patron: /^\/usuarios$/, roles: ADMIN, manejar: listarUsuarios },
  { metodo: 'POST', patron: /^\/usuarios$/, roles: ADMIN, manejar: crearUsuario },
  { metodo: 'PUT', patron: /^\/usuarios\/(\d+)$/, roles: ADMIN, manejar: editarUsuario },
  { metodo: 'GET', patron: /^\/socios$/, roles: AMBOS, manejar: listarSocios },
  { metodo: 'POST', patron: /^\/socios$/, roles: ADMIN, manejar: crearSocio },
  { metodo: 'PUT', patron: /^\/socios\/(\d+)$/, roles: ADMIN, manejar: editarSocio },
  { metodo: 'GET', patron: /^\/socios\/(\d+)\/deudas$/, roles: AMBOS, manejar: cuentaSocio },
  { metodo: 'GET', patron: /^\/asociacion\/deudas$/, roles: AMBOS, manejar: cuentaAsociacion },
  { metodo: 'GET', patron: /^\/puestos$/, roles: AMBOS, manejar: listarPuestos },
  { metodo: 'POST', patron: /^\/puestos$/, roles: ADMIN, manejar: crearPuesto },
  { metodo: 'PUT', patron: /^\/puestos\/(\d+)$/, roles: ADMIN, manejar: editarPuesto },
  { metodo: 'GET', patron: /^\/motivos-cobro$/, roles: AMBOS, manejar: listarMotivos },
  { metodo: 'POST', patron: /^\/motivos-cobro$/, roles: ADMIN, manejar: crearMotivo },
  { metodo: 'PUT', patron: /^\/motivos-cobro\/(\d+)$/, roles: ADMIN, manejar: editarMotivo },
  { metodo: 'POST', patron: /^\/deudas$/, roles: ADMIN, manejar: crearDeuda },
  { metodo: 'POST', patron: /^\/deudas\/masivas$/, roles: ADMIN, manejar: generarMasiva },
  { metodo: 'POST', patron: /^\/deudas\/carga$/, roles: ADMIN, manejar: cargarArchivo },
  { metodo: 'PATCH', patron: /^\/items-deuda\/(\d+)\/anular$/, roles: ADMIN, manejar: anularItem },
  { metodo: 'POST', patron: /^\/pagos$/, roles: AMBOS, manejar: registrarPago },
  { metodo: 'GET', patron: /^\/reportes\/caja-diario$/, roles: AMBOS, manejar: reporteCaja },
  { metodo: 'GET', patron: /^\/reportes\/deudas-por-socio$/, roles: AMBOS, manejar: reporteDeudas },
];

function aErrorHttp(e: unknown, url: string): HttpErrorResponse {
  if (e instanceof Falla) {
    return new HttpErrorResponse({ status: e.estado, statusText: 'Error', url, error: e.cuerpo });
  }
  console.error('Error en el servidor simulado', e);
  return new HttpErrorResponse({ status: 500, statusText: 'Error interno', url, error: 'Error interno del servidor simulado.' });
}

export const fakeBackendInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith(`${API_URL}/`)) return next(req);

  const url = new URL(req.urlWithParams, location.origin);
  const ruta = url.pathname.slice(API_URL.length);

  const ejecutar = async (): Promise<HttpResponse<unknown>> => {
    const base = db();
    let coincidencia: RegExpExecArray | null = null;
    const definida = rutas.find((r) => {
      if (r.metodo !== req.method) return false;
      coincidencia = r.patron.exec(ruta);
      return coincidencia !== null;
    });
    if (!definida || !coincidencia) throw new Falla(404, `Servicio no disponible en el modo de demostración: ${req.method} ${ruta}`);

    const usuario = usuarioDelToken(req, base);
    if (definida.roles !== null) {
      if (!usuario) throw new Falla(401, 'Debe iniciar sesión.');
      if (!definida.roles.includes(usuario.rol)) throw new Falla(403, 'No tiene permisos para realizar esta operación.');
    }
    const params = (coincidencia as RegExpExecArray).slice(1);
    const respuesta = await definida.manejar({ req, base, params, q: url.searchParams, usuario });
    if (req.method !== 'GET') guardarDb();
    return new HttpResponse({ status: respuesta.estado ?? 200, body: respuesta.cuerpo, url: req.url });
  };

  return timer(180).pipe(
    switchMap(() => from(ejecutar())),
    catchError((e: unknown) => throwError(() => aErrorHttp(e, req.url))),
  );
};
