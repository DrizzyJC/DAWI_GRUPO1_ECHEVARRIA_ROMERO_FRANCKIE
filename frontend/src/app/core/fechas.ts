const dos = (n: number): string => String(n).padStart(2, '0');

export function hoyLocal(fecha: Date = new Date()): string {
  return `${fecha.getFullYear()}-${dos(fecha.getMonth() + 1)}-${dos(fecha.getDate())}`;
}

export function ahoraLocal(fecha: Date = new Date()): string {
  return `${hoyLocal(fecha)}T${dos(fecha.getHours())}:${dos(fecha.getMinutes())}:${dos(fecha.getSeconds())}`;
}
