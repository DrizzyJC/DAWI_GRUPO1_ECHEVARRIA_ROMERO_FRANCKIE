package com.mercagestion.service;

import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface LectorArchivo {

    List<List<String>> leerFilas(MultipartFile archivo);
}
