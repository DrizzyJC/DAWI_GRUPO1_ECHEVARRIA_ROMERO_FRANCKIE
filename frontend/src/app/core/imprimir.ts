export function imprimirElemento(elemento: HTMLElement, titulo: string): void {
  const marco = document.createElement('iframe');
  marco.setAttribute('aria-hidden', 'true');
  marco.style.cssText = 'position:fixed;right:0;bottom:0;width:0;height:0;border:0';
  document.body.appendChild(marco);

  const doc = marco.contentDocument;
  const ventana = marco.contentWindow;
  if (!doc || !ventana) {
    marco.remove();
    return;
  }

  const estilos = Array.from(document.querySelectorAll('link[rel="stylesheet"], style'))
    .map((nodo) => nodo.outerHTML)
    .join('');

  doc.open();
  doc.write(
    `<!doctype html><html lang="es"><head><meta charset="utf-8"><title>${titulo}</title>` +
      `<base href="${document.baseURI}">${estilos}</head>` +
      `<body class="impresion">${elemento.outerHTML}</body></html>`,
  );
  doc.close();

  setTimeout(() => {
    ventana.focus();
    ventana.print();
    setTimeout(() => marco.remove(), 1500);
  }, 450);
}
