package com.mercagestion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mercagestion.dto.LoteResponse;
import com.mercagestion.dto.MasivaRequest;
import com.mercagestion.entity.Deuda;
import com.mercagestion.entity.LoteCarga;
import com.mercagestion.entity.MotivoCobro;
import com.mercagestion.entity.Puesto;
import com.mercagestion.entity.Socio;
import com.mercagestion.enums.Estado;
import com.mercagestion.enums.FiltroMasivo;
import com.mercagestion.exception.CargaInvalidaException;
import com.mercagestion.exception.ReglaNegocioException;
import com.mercagestion.repository.DeudaRepository;
import com.mercagestion.repository.LoteCargaRepository;
import com.mercagestion.repository.MotivoCobroRepository;
import com.mercagestion.repository.PuestoRepository;
import com.mercagestion.security.UsuarioActual;
import com.mercagestion.service.impl.CargaMasivaServiceImpl;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.multipart.MultipartFile;

class CargaMasivaServiceImplTest {

    private final PuestoRepository puestoRepository = mock(PuestoRepository.class);
    private final MotivoCobroRepository motivoCobroRepository = mock(MotivoCobroRepository.class);
    private final DeudaRepository deudaRepository = mock(DeudaRepository.class);
    private final LoteCargaRepository loteCargaRepository = mock(LoteCargaRepository.class);
    private final LectorArchivo lectorArchivo = mock(LectorArchivo.class);
    private final UsuarioActual usuarioActual = mock(UsuarioActual.class);
    private final CargaMasivaServiceImpl servicio = new CargaMasivaServiceImpl(puestoRepository, motivoCobroRepository,
            deudaRepository, loteCargaRepository, lectorArchivo, usuarioActual, Datos.RELOJ);

    private final Socio rosa = Datos.socio(1L, "40125874", "Rosa", "Quispe");
    private final Puesto a1 = Datos.puestoDeSocio(1L, "A-001", "Abarrotes", rosa);
    private final Puesto a2 = Datos.puestoDeSocio(2L, "A-002", "Abarrotes", rosa);
    private final Puesto f1 = Datos.puestoDeSocio(3L, "F-001", "Frutas", Datos.socio(2L, "41876320", "Julio", "Mamani"));
    private final Puesto comunal = Datos.puestoDeAsociacion(4L, "A-004", "Abarrotes");
    private final MotivoCobro cuota = Datos.motivo(1L, "Cuota ordinaria");
    private final List<Deuda> deudasGuardadas = new ArrayList<>();

    @BeforeEach
    void preparar() {
        when(usuarioActual.obtener()).thenReturn(Datos.administrador());
        when(motivoCobroRepository.findById(1L)).thenReturn(Optional.of(cuota));
        when(motivoCobroRepository.findAll()).thenReturn(List.of(cuota));
        when(puestoRepository.listarPorEstado(Estado.ACTIVO)).thenReturn(List.of(a1, a2, f1, comunal));
        when(puestoRepository.findAll()).thenReturn(List.of(a1, a2, f1, comunal));
        when(loteCargaRepository.save(any(LoteCarga.class))).thenAnswer(inv -> {
            LoteCarga lote = inv.getArgument(0);
            lote.setId(7L);
            return lote;
        });
        when(deudaRepository.saveAll(any())).thenAnswer(inv -> {
            Iterable<Deuda> recibidas = inv.getArgument(0);
            recibidas.forEach(deudasGuardadas::add);
            return deudasGuardadas;
        });
    }

    private MasivaRequest masiva(FiltroMasivo filtro, String sector, Long socioId, List<Long> puestoIds) {
        return new MasivaRequest(1L, new BigDecimal("30"), "Cuota de marzo", null, filtro, sector, socioId, puestoIds);
    }

    @Test
    void laGeneracionMasivaCreaUnItemPorPuestoActivo() {
        LoteResponse lote = servicio.generarMasiva(masiva(FiltroMasivo.TODOS, null, null, null));

        assertEquals(4, lote.totalItems());
        assertEquals(new BigDecimal("120.00"), lote.totalImporte());
        assertEquals(4, deudasGuardadas.size());
        assertTrue(deudasGuardadas.stream().allMatch(d -> d.getItems().size() == 1));
        assertEquals(new BigDecimal("30.00"), deudasGuardadas.get(0).getItems().get(0).getImporte());
    }

    @Test
    void laGeneracionMasivaPuedeLimitarseAUnSector() {
        LoteResponse lote = servicio.generarMasiva(masiva(FiltroMasivo.SECTOR, "frutas", null, null));
        assertEquals(1, lote.totalItems());
    }

    @Test
    void laGeneracionMasivaPuedeLimitarseAUnSocioOALaAsociacion() {
        assertEquals(2, servicio.generarMasiva(masiva(FiltroMasivo.SOCIO, null, 1L, null)).totalItems());
        assertEquals(1, servicio.generarMasiva(masiva(FiltroMasivo.ASOCIACION, null, null, null)).totalItems());
        assertEquals(3, servicio.generarMasiva(masiva(FiltroMasivo.SOLO_SOCIOS, null, null, null)).totalItems());
    }

    @Test
    void laGeneracionMasivaSinPuestosQueCumplanElCriterioSeRechaza() {
        assertThrows(ReglaNegocioException.class,
                () -> servicio.generarMasiva(masiva(FiltroMasivo.SECTOR, "Pescados", null, null)));
        verify(deudaRepository, never()).saveAll(any());
    }

    private MultipartFile archivo(List<List<String>> filas) {
        MultipartFile archivo = mock(MultipartFile.class);
        when(archivo.getOriginalFilename()).thenReturn("deudas-marzo.csv");
        when(lectorArchivo.leerFilas(archivo)).thenReturn(filas);
        return archivo;
    }

    @Test
    void unArchivoConUnaFilaInvalidaNoRegistraNada() {
        MultipartFile archivo = archivo(List.of(
                List.of("puesto", "motivo", "descripcion", "importe"),
                List.of("A-001", "Cuota ordinaria", "Marzo", "30.00"),
                List.of("Z-999", "Cuota ordinaria", "", "30.00"),
                List.of("A-002", "Cuota ordinaria", "", "0")));

        CargaInvalidaException error = assertThrows(CargaInvalidaException.class, () -> servicio.cargarArchivo(archivo));

        assertEquals(2, error.getErrores().size());
        assertEquals(3, error.getErrores().get(0).fila());
        assertTrue(error.getErrores().get(0).mensaje().contains("Z-999"));
        assertEquals(4, error.getErrores().get(1).fila());
        verify(loteCargaRepository, never()).save(any(LoteCarga.class));
        verify(deudaRepository, never()).saveAll(any());
    }

    @Test
    void unArchivoValidoRegistraUnaDeudaPorPuestoConSusItems() {
        MultipartFile archivo = archivo(List.of(
                List.of("Puesto", "Motivo", "Descripción", "Importe"),
                List.of("a-001", "CUOTA ORDINARIA", "Marzo", "30,50"),
                List.of("A-001", "Cuota ordinaria", "Extra", "S/ 1,250.00"),
                List.of("", "", "", ""),
                List.of("F-001", "Cuota ordinaria", "", "12")));

        LoteResponse lote = servicio.cargarArchivo(archivo);

        assertEquals(3, lote.totalItems());
        assertEquals(new BigDecimal("1292.50"), lote.totalImporte());
        assertEquals("deudas-marzo.csv", lote.nombreArchivo());
        assertEquals(2, deudasGuardadas.size());
        assertEquals(2, deudasGuardadas.get(0).getItems().size());
    }

    @Test
    void unArchivoSinLasColumnasEsperadasSeRechaza() {
        MultipartFile archivo = archivo(List.of(List.of("codigo", "monto"), List.of("A-001", "10")));
        assertThrows(CargaInvalidaException.class, () -> servicio.cargarArchivo(archivo));
    }
}
