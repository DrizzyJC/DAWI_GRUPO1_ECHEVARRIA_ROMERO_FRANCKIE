const formateadorSoles = new Intl.NumberFormat('es-PE', { style: 'currency', currency: 'PEN' });

export const soles = (importe: number): string => formateadorSoles.format(importe);

export const r2 = (n: number): number => Math.round(n * 100) / 100;
