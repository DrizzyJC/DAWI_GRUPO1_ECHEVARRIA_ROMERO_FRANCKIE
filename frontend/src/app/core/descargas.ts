export function descargarBlob(blob: Blob, nombre: string): void {
  const url = URL.createObjectURL(blob);
  const enlace = document.createElement('a');
  enlace.href = url;
  enlace.download = nombre;
  document.body.appendChild(enlace);
  enlace.click();
  enlace.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

type Celda = string | number | null | undefined;

const celda = (valor: Celda): string => {
  const texto = valor === null || valor === undefined ? '' : String(valor);
  return /[",\r\n]/.test(texto) ? `"${texto.replace(/"/g, '""')}"` : texto;
};

export function descargarCsv(filas: Celda[][], nombre: string): void {
  const texto = filas.map((fila) => fila.map(celda).join(',')).join('\r\n');
  descargarBlob(new Blob(['\uFEFF' + texto], { type: 'text/csv;charset=utf-8' }), nombre);
}
