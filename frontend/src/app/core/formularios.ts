import { AbstractControl } from '@angular/forms';

export function invalido(formulario: AbstractControl, ruta: string): boolean {
  const control = formulario.get(ruta);
  return !!control && control.invalid && (control.touched || control.dirty);
}
