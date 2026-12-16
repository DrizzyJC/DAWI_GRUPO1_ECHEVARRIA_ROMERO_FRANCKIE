import { HttpErrorResponse, HttpParams } from '@angular/common/http';
import { environment } from '../../environments/environment';

export const API_URL = environment.apiUrl;

export function toParams(filtros: object): HttpParams {
  let params = new HttpParams();
  for (const [clave, valor] of Object.entries(filtros)) {
    if (valor !== undefined && valor !== null && valor !== '') {
      params = params.set(clave, String(valor));
    }
  }
  return params;
}

export function mensajeError(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    const cuerpo: unknown = error.error;
    if (typeof cuerpo === 'string' && cuerpo.trim() !== '') {
      return cuerpo;
    }
    if (cuerpo !== null && typeof cuerpo === 'object') {
      const { mensaje, message } = cuerpo as { mensaje?: unknown; message?: unknown };
      if (typeof mensaje === 'string') return mensaje;
      if (typeof message === 'string') return message;
    }
    switch (error.status) {
      case 0:
        return 'No se pudo conectar con el servidor. Revise la conexión o que el backend esté en ejecución.';
      case 401:
        return 'Su sesión no es válida o ya venció. Ingrese nuevamente.';
      case 403:
        return 'No tiene permisos para realizar esta operación.';
      case 404:
        return 'No se encontró lo que se solicitó.';
      default:
        return `El servidor respondió con un error (${error.status}).`;
    }
  }
  return 'Ocurrió un error inesperado. Intente nuevamente.';
}
