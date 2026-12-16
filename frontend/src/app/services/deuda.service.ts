import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../core/http-utils';
import { DeudaRequest, DeudaResponse, EstadoCuenta, ItemDeuda, LoteResponse, MasivaRequest } from '../core/models';

@Injectable({ providedIn: 'root' })
export class DeudaService {
  private readonly http = inject(HttpClient);

  crear(datos: DeudaRequest): Observable<DeudaResponse> {
    return this.http.post<DeudaResponse>(`${API_URL}/deudas`, datos);
  }

  generarMasiva(datos: MasivaRequest): Observable<LoteResponse> {
    return this.http.post<LoteResponse>(`${API_URL}/deudas/masivas`, datos);
  }

  cargarArchivo(archivo: File): Observable<LoteResponse> {
    const formulario = new FormData();
    formulario.append('archivo', archivo, archivo.name);
    return this.http.post<LoteResponse>(`${API_URL}/deudas/carga`, formulario);
  }

  anularItem(id: number): Observable<ItemDeuda> {
    return this.http.patch<ItemDeuda>(`${API_URL}/items-deuda/${id}/anular`, {});
  }

  estadoCuentaSocio(socioId: number): Observable<EstadoCuenta> {
    return this.http.get<EstadoCuenta>(`${API_URL}/socios/${socioId}/deudas`);
  }

  estadoCuentaAsociacion(): Observable<EstadoCuenta> {
    return this.http.get<EstadoCuenta>(`${API_URL}/asociacion/deudas`);
  }
}
