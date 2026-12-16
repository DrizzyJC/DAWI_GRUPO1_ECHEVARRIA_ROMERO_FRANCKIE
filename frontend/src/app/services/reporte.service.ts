import { HttpClient, HttpResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL, toParams } from '../core/http-utils';
import { ReporteCaja, ReporteDeudas } from '../core/models';

export type TipoReporte = 'caja-diario' | 'deudas-por-socio';
export type FormatoExportacion = 'pdf' | 'excel';

@Injectable({ providedIn: 'root' })
export class ReporteService {
  private readonly http = inject(HttpClient);

  cajaDiario(fecha: string): Observable<ReporteCaja> {
    return this.http.get<ReporteCaja>(`${API_URL}/reportes/caja-diario`, { params: toParams({ fecha }) });
  }

  deudasPorSocio(socioId?: number): Observable<ReporteDeudas> {
    return this.http.get<ReporteDeudas>(`${API_URL}/reportes/deudas-por-socio`, { params: toParams({ socioId }) });
  }

  exportar(
    tipo: TipoReporte,
    formato: FormatoExportacion,
    filtros: { fecha?: string; socioId?: number },
  ): Observable<HttpResponse<Blob>> {
    return this.http.get(`${API_URL}/reportes/${tipo}/exportar`, {
      params: toParams({ formato, ...filtros }),
      responseType: 'blob',
      observe: 'response',
    });
  }
}
