package com.mercagestion.service;

import com.mercagestion.dto.ArchivoExportado;
import com.mercagestion.dto.ReporteCajaResponse;
import com.mercagestion.dto.ReporteDeudasResponse;
import com.mercagestion.enums.FormatoExportacion;
import com.mercagestion.enums.TipoReporte;
import java.time.LocalDate;

public interface ReporteService {

    ReporteCajaResponse cajaDiario(LocalDate fecha);

    ReporteDeudasResponse deudasPorSocio(Long socioId);

    ArchivoExportado exportar(TipoReporte tipo, FormatoExportacion formato, LocalDate fecha, Long socioId);
}
