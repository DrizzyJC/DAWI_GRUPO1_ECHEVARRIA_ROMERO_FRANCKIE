package com.mercagestion.service;

import com.mercagestion.dto.LoteResponse;
import com.mercagestion.dto.MasivaRequest;
import org.springframework.web.multipart.MultipartFile;

public interface CargaMasivaService {

    LoteResponse generarMasiva(MasivaRequest request);

    LoteResponse cargarArchivo(MultipartFile archivo);
}
