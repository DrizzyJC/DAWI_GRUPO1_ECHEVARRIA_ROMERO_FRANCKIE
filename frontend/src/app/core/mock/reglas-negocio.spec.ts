import { HttpErrorResponse, provideHttpClient, withInterceptors } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Observable, firstValueFrom } from 'rxjs';
import { AuthService } from '../auth.service';
import { authInterceptor } from '../auth.interceptor';
import { EstadoItem, FiltroMasivo, MedioPago, TipoPropietario } from '../models';
import { DeudaService } from '../../services/deuda.service';
import { MotivoCobroService } from '../../services/motivo-cobro.service';
import { PagoService } from '../../services/pago.service';
import { PuestoService } from '../../services/puesto.service';
import { SocioService } from '../../services/socio.service';
import { fakeBackendInterceptor } from './fake-backend.interceptor';
import { restablecerDb } from './mock-db';

const esperar = <T>(llamada: Observable<T>): Promise<T> => firstValueFrom(llamada);

async function estado(llamada: Observable<unknown>): Promise<number> {
  try {
    await esperar(llamada);
    return 200;
  } catch (e) {
    return (e as HttpErrorResponse).status;
  }
}

describe('Reglas de negocio (servidor simulado)', () => {
  const dar = <T>(token: new (...args: never[]) => T): T => TestBed.inject(token);

  beforeEach(async () => {
    localStorage.clear();
    sessionStorage.clear();
    restablecerDb();
    TestBed.configureTestingModule({
      providers: [provideRouter([{ path: 'login', children: [] }]), provideHttpClient(withInterceptors([authInterceptor, fakeBackendInterceptor]))],
    });
    await esperar(dar(AuthService).login('admin', 'admin123'));
  });

  const crearMotivo = async (nombre = 'Cuota ordinaria'): Promise<number> =>
    (await esperar(dar(MotivoCobroService).crear({ nombre }))).id;

  it('inicia sin motivos de cobro precargados (RN-08)', async () => {
    expect(await esperar(dar(MotivoCobroService).listar())).toHaveLength(0);
  });

  it('rechaza un DNI repetido con 409 y uno mal escrito con 400', async () => {
    const socios = dar(SocioService);
    expect(await estado(socios.crear({ dni: '40125874', nombres: 'Ana', apellidos: 'Repetida' }))).toBe(409);
    expect(await estado(socios.crear({ dni: '123', nombres: 'Ana', apellidos: 'Corta' }))).toBe(400);
    expect(await estado(socios.crear({ dni: '12345678', nombres: 'Ana', apellidos: 'Nueva' }))).toBe(200);
  });

  it('todo puesto tiene un dueño: socio o asociación, nunca ambos (RN-01)', async () => {
    const puestos = dar(PuestoService);
    const base = { sector: 'Frutas', socioId: null };
    expect(await estado(puestos.crear({ ...base, tipoPropietario: TipoPropietario.SOCIO }))).toBe(400);
    expect(await estado(puestos.crear({ ...base, tipoPropietario: TipoPropietario.ASOCIACION, socioId: 1 }))).toBe(400);
    const creado = await esperar(puestos.crear({ ...base, tipoPropietario: TipoPropietario.SOCIO, socioId: 1 }));
    expect(creado.codigo).toBe('F-004');
  });

  it('una deuda con tres motivos genera tres ítems pendientes', async () => {
    const motivos = dar(MotivoCobroService);
    const ids = [await crearMotivo('Cuota'), await crearMotivo('Vigilancia'), await crearMotivo('Limpieza')];
    expect(ids).toHaveLength(3);
    await esperar(motivos.listar());
    const respuesta = await esperar(
      dar(DeudaService).crear({ puestoId: 1, items: ids.map((motivoCobroId) => ({ motivoCobroId, importe: 10 })) }),
    );
    expect(respuesta.totalItems).toBe(3);
    const cuenta = await esperar(dar(DeudaService).estadoCuentaSocio(1));
    expect(cuenta.items.filter((i) => i.estado === EstadoItem.PENDIENTE)).toHaveLength(3);
    expect(cuenta.totalPendiente).toBe(30);
  });

  it('los importes deben ser mayores que cero y de hasta dos decimales (RN-09)', async () => {
    const motivoCobroId = await crearMotivo();
    const deudas = dar(DeudaService);
    expect(await estado(deudas.crear({ puestoId: 1, items: [{ motivoCobroId, importe: 0 }] }))).toBe(400);
    expect(await estado(deudas.crear({ puestoId: 1, items: [{ motivoCobroId, importe: 10.555 }] }))).toBe(400);
    expect(await estado(deudas.crear({ puestoId: 1, items: [{ motivoCobroId, importe: 10.5 }] }))).toBe(200);
  });

  it('la generación masiva crea un ítem por cada puesto activo', async () => {
    const motivoCobroId = await crearMotivo();
    const lote = await esperar(dar(DeudaService).generarMasiva({ motivoCobroId, importe: 30, filtro: FiltroMasivo.TODOS }));
    expect(lote.totalItems).toBe(15);
    expect(lote.totalImporte).toBe(450);
  });

  it('el pago cobra el total de los ítems elegidos y los deja pagados (RN-04)', async () => {
    const motivoCobroId = await crearMotivo();
    await esperar(dar(DeudaService).crear({ puestoId: 1, items: [{ motivoCobroId, importe: 30 }, { motivoCobroId, importe: 12.5 }] }));
    const cuenta = await esperar(dar(DeudaService).estadoCuentaSocio(1));
    const pago = await esperar(dar(PagoService).registrar({ itemIds: cuenta.items.map((i) => i.id), medioPago: MedioPago.EFECTIVO }));
    expect(pago.total).toBe(42.5);
    const despues = await esperar(dar(DeudaService).estadoCuentaSocio(1));
    expect(despues.totalPendiente).toBe(0);
    expect(despues.totalPagado).toBe(42.5);
  });

  it('un ítem no se paga dos veces (RN-05)', async () => {
    const motivoCobroId = await crearMotivo();
    await esperar(dar(DeudaService).crear({ puestoId: 1, items: [{ motivoCobroId, importe: 20 }] }));
    const [item] = (await esperar(dar(DeudaService).estadoCuentaSocio(1))).items;
    const pagos = dar(PagoService);
    await esperar(pagos.registrar({ itemIds: [item.id], medioPago: MedioPago.EFECTIVO }));
    expect(await estado(pagos.registrar({ itemIds: [item.id], medioPago: MedioPago.TRANSFERENCIA }))).toBe(409);
  });

  it('un mismo pago no mezcla ítems de titulares distintos (RN-06)', async () => {
    const motivoCobroId = await crearMotivo();
    const deudas = dar(DeudaService);
    await esperar(deudas.crear({ puestoId: 1, items: [{ motivoCobroId, importe: 10 }] }));
    await esperar(deudas.crear({ puestoId: 3, items: [{ motivoCobroId, importe: 10 }] }));
    const a = (await esperar(deudas.estadoCuentaSocio(1))).items[0];
    const b = (await esperar(deudas.estadoCuentaSocio(2))).items[0];
    expect(await estado(dar(PagoService).registrar({ itemIds: [a.id, b.id], medioPago: MedioPago.EFECTIVO }))).toBe(409);
  });

  it('solo se anulan ítems pendientes (RN-14)', async () => {
    const motivoCobroId = await crearMotivo();
    const deudas = dar(DeudaService);
    await esperar(deudas.crear({ puestoId: 1, items: [{ motivoCobroId, importe: 10 }, { motivoCobroId, importe: 20 }] }));
    const [a, b] = (await esperar(deudas.estadoCuentaSocio(1))).items;
    await esperar(dar(PagoService).registrar({ itemIds: [a.id], medioPago: MedioPago.EFECTIVO }));
    expect(await estado(deudas.anularItem(a.id))).toBe(409);
    expect(await estado(deudas.anularItem(b.id))).toBe(200);
  });

  it('el cajero no puede registrar socios (RN-10)', async () => {
    dar(AuthService).logout();
    await esperar(dar(AuthService).login('cajero', 'cajero123'));
    expect(await estado(dar(SocioService).crear({ dni: '87654321', nombres: 'Ana', apellidos: 'Cajera' }))).toBe(403);
    expect(await estado(dar(SocioService).listar({}))).toBe(200);
  });

  it('sin sesión, la API responde 401', async () => {
    dar(AuthService).logout();
    expect(await estado(dar(SocioService).listar({}))).toBe(401);
  });
});
