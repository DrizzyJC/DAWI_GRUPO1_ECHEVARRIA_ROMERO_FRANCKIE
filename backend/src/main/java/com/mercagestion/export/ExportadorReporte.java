package com.mercagestion.export;

import com.mercagestion.dto.ReporteCajaResponse;
import com.mercagestion.dto.ReporteDeudasResponse;
import com.mercagestion.enums.FormatoExportacion;

public interface ExportadorReporte {

    FormatoExportacion formato();

    String contentType();

    String extension();

    byte[] exportarCajaDiario(ReporteCajaResponse reporte);

    byte[] exportarDeudasPorSocio(ReporteDeudasResponse reporte);
}
