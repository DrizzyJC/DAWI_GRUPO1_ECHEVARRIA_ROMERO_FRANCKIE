import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../core/http-utils';
import { PagoRequest, PagoResponse } from '../core/models';

@Injectable({ providedIn: 'root' })
export class PagoService {
  private readonly http = inject(HttpClient);

  registrar(datos: PagoRequest): Observable<PagoResponse> {
    return this.http.post<PagoResponse>(`${API_URL}/pagos`, datos);
  }
}
