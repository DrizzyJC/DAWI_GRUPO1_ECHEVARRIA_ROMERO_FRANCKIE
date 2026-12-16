import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL, toParams } from '../core/http-utils';
import { FiltroSocios, Page, Socio, SocioRequest } from '../core/models';

@Injectable({ providedIn: 'root' })
export class SocioService {
  private readonly http = inject(HttpClient);

  listar(filtro: FiltroSocios): Observable<Page<Socio>> {
    return this.http.get<Page<Socio>>(`${API_URL}/socios`, { params: toParams(filtro) });
  }

  crear(datos: SocioRequest): Observable<Socio> {
    return this.http.post<Socio>(`${API_URL}/socios`, datos);
  }

  editar(id: number, datos: SocioRequest): Observable<Socio> {
    return this.http.put<Socio>(`${API_URL}/socios/${id}`, datos);
  }
}
