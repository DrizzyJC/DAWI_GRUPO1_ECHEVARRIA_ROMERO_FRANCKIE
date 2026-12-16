import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL, toParams } from '../core/http-utils';
import { FiltroPuestos, Page, Puesto, PuestoRequest } from '../core/models';

@Injectable({ providedIn: 'root' })
export class PuestoService {
  private readonly http = inject(HttpClient);

  listar(filtro: FiltroPuestos): Observable<Page<Puesto>> {
    return this.http.get<Page<Puesto>>(`${API_URL}/puestos`, { params: toParams(filtro) });
  }

  crear(datos: PuestoRequest): Observable<Puesto> {
    return this.http.post<Puesto>(`${API_URL}/puestos`, datos);
  }

  editar(id: number, datos: PuestoRequest): Observable<Puesto> {
    return this.http.put<Puesto>(`${API_URL}/puestos/${id}`, datos);
  }
}
