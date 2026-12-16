import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL, toParams } from '../core/http-utils';
import { MotivoCobro, MotivoCobroRequest } from '../core/models';

@Injectable({ providedIn: 'root' })
export class MotivoCobroService {
  private readonly http = inject(HttpClient);

  listar(soloActivos = false): Observable<MotivoCobro[]> {
    return this.http.get<MotivoCobro[]>(`${API_URL}/motivos-cobro`, {
      params: toParams({ soloActivos: soloActivos ? true : undefined }),
    });
  }

  crear(datos: MotivoCobroRequest): Observable<MotivoCobro> {
    return this.http.post<MotivoCobro>(`${API_URL}/motivos-cobro`, datos);
  }

  editar(id: number, datos: MotivoCobroRequest): Observable<MotivoCobro> {
    return this.http.put<MotivoCobro>(`${API_URL}/motivos-cobro/${id}`, datos);
  }
}
