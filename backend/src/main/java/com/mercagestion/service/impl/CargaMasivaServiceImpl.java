package com.mercagestion.service.impl;

import lombok.Builder;
import com.mercagestion.dto.ErrorFila;
import com.mercagestion.dto.LoteResponse;
import com.mercagestion.dto.MasivaRequest;
import com.mercagestion.entity.Deuda;
import com.mercagestion.entity.ItemDeuda;
import com.mercagestion.entity.LoteCarga;
import com.mercagestion.entity.MotivoCobro;
import com.mercagestion.entity.Puesto;
import com.mercagestion.entity.Usuario;
import com.mercagestion.enums.Estado;
import com.mercagestion.enums.TipoLote;
import com.mercagestion.enums.TipoPropietario;
import com.mercagestion.exception.CargaInvalidaException;
import com.mercagestion.exception.ReglaNegocioException;
import com.mercagestion.exception.SolicitudInvalidaException;
import com.mercagestion.repository.DeudaRepository;
import com.mercagestion.repository.LoteCargaRepository;
import com.mercagestion.repository.MotivoCobroRepository;
import com.mercagestion.repository.PuestoRepository;
import com.mercagestion.security.UsuarioActual;
import com.mercagestion.service.CargaMasivaService;
import com.mercagestion.service.LectorArchivo;
import com.mercagestion.util.Dinero;
import com.mercagestion.util.Texto;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class CargaMasivaServiceImpl implements CargaMasivaService {

    private static final int MAXIMO_FILAS = 5000;
    private static final int LONGITUD_NOMBRE_ARCHIVO = 150;
    private static final int LONGITUD_DESCRIPCION = 150;
    private static final BigDecimal IMPORTE_MAXIMO = new BigDecimal("99999999.99");

    private final PuestoRepository puestoRepository;
    private final MotivoCobroRepository motivoCobroRepository;
    private final DeudaRepository deudaRepository;
    private final LoteCargaRepository loteCargaRepository;
    private final LectorArchivo lectorArchivo;
    private final UsuarioActual usuarioActual;
    private final Clock clock;

    @Builder
    private record FilaValida(Puesto puesto, MotivoCobro motivo, String descripcion, BigDecimal importe) {
    }

    @Override
    @Transactional
    public LoteResponse generarMasiva(MasivaRequest request) {
        MotivoCobro motivo = motivoCobroRepository.findById(request.motivoCobroId())
                .orElseThrow(() -> new SolicitudInvalidaException("El motivo de cobro no existe."));
        if (!motivo.isActivo()) {
            throw new ReglaNegocioException("El motivo «" + motivo.getNombre() + "» está desactivado.");
        }
        validarCriterio(request);
        List<Puesto> alcance = filtrarPuestos(puestoRepository.listarPorEstado(Estado.ACTIVO), request);
        if (alcance.isEmpty()) {
            throw new ReglaNegocioException("Ningún puesto activo cumple el criterio elegido.");
        }

        BigDecimal importe = Dinero.escala(request.importe());
        Usuario usuario = usuarioActual.obtener();
        LocalDate fecha = request.fechaEmision() == null ? LocalDate.now(clock) : request.fechaEmision();
        String descripcion = Texto.vacioANulo(request.descripcion());

        LoteCarga lote = loteCargaRepository.save(LoteCarga.builder()
                .tipo(TipoLote.MASIVA)
                .fechaHora(ahora())
                .totalItems(alcance.size())
                .totalImporte(importe.multiply(BigDecimal.valueOf(alcance.size())))
                .usuario(usuario)
                .build());

        List<Deuda> deudas = new ArrayList<>();
        for (Puesto puesto : alcance) {
            Deuda deuda = Deuda.builder().puesto(puesto).fechaEmision(fecha).lote(lote).usuario(usuario).build();
            deuda.agregarItem(ItemDeuda.builder().motivoCobro(motivo).descripcion(descripcion).importe(importe).build());
            deudas.add(deuda);
        }
        deudaRepository.saveAll(deudas);
        return LoteResponse.builder()
                .loteId(lote.getId())
                .totalItems(lote.getTotalItems())
                .totalImporte(lote.getTotalImporte())
                .nombreArchivo(null)
                .build();
    }

    @Override
    @Transactional
    public LoteResponse cargarArchivo(MultipartFile archivo) {
        List<List<String>> filas = lectorArchivo.leerFilas(archivo);
        if (filas.isEmpty()) {
            throw new CargaInvalidaException("El archivo está vacío.", List.of());
        }
        if (filas.size() > MAXIMO_FILAS + 1) {
            throw new SolicitudInvalidaException("El archivo admite hasta " + MAXIMO_FILAS + " filas de deudas.");
        }
        List<String> titulos = filas.get(0).stream().map(Texto::normalizar).toList();
        int columnaPuesto = columna(titulos, "puesto", "codigo");
        int columnaMotivo = columna(titulos, "motivo");
        int columnaDescripcion = columna(titulos, "descripcion");
        int columnaImporte = columna(titulos, "importe", "monto");
        if (columnaPuesto < 0 || columnaMotivo < 0 || columnaImporte < 0) {
            throw new CargaInvalidaException(
                    "La primera fila del archivo debe tener las columnas: puesto, motivo, descripcion, importe.", List.of());
        }

        Map<String, Puesto> puestos = new HashMap<>();
        for (Puesto puesto : puestoRepository.findAll()) {
            puestos.put(puesto.getCodigo().toUpperCase(Locale.ROOT), puesto);
        }
        Map<String, MotivoCobro> motivos = new HashMap<>();
        for (MotivoCobro motivo : motivoCobroRepository.findAll()) {
            motivos.put(Texto.normalizar(motivo.getNombre()), motivo);
        }

        List<ErrorFila> errores = new ArrayList<>();
        List<FilaValida> validas = new ArrayList<>();
        for (int i = 1; i < filas.size(); i++) {
            List<String> celdas = filas.get(i);
            if (celdas.stream().allMatch(c -> c == null || c.isBlank())) {
                continue;
            }
            int numeroFila = i + 1;
            int erroresAntes = errores.size();

            String codigo = celda(celdas, columnaPuesto).toUpperCase(Locale.ROOT);
            Puesto puesto = puestos.get(codigo);
            if (codigo.isEmpty()) {
                errores.add(new ErrorFila(numeroFila, "Falta el código del puesto."));
            } else if (puesto == null) {
                errores.add(new ErrorFila(numeroFila, "El puesto «" + codigo + "» no existe."));
            } else if (puesto.getEstado() != Estado.ACTIVO) {
                errores.add(new ErrorFila(numeroFila, "El puesto «" + codigo + "» está inactivo."));
            }

            String nombreMotivo = celda(celdas, columnaMotivo);
            MotivoCobro motivo = motivos.get(Texto.normalizar(nombreMotivo));
            if (nombreMotivo.isEmpty()) {
                errores.add(new ErrorFila(numeroFila, "Falta el motivo de cobro."));
            } else if (motivo == null) {
                errores.add(new ErrorFila(numeroFila, "El motivo «" + nombreMotivo + "» no existe."));
            } else if (!motivo.isActivo()) {
                errores.add(new ErrorFila(numeroFila, "El motivo «" + nombreMotivo + "» está desactivado."));
            }

            String importeTexto = celda(celdas, columnaImporte);
            BigDecimal importe = leerImporte(importeTexto);
            if (importe == null) {
                errores.add(new ErrorFila(numeroFila,
                        "El importe «" + importeTexto + "» no es válido (mayor que cero, con máximo dos decimales)."));
            }

            String descripcion = columnaDescripcion >= 0 ? Texto.vacioANulo(celda(celdas, columnaDescripcion)) : null;
            if (descripcion != null && descripcion.length() > LONGITUD_DESCRIPCION) {
                errores.add(new ErrorFila(numeroFila, "La descripción admite hasta " + LONGITUD_DESCRIPCION + " caracteres."));
            }

            if (errores.size() == erroresAntes) {
                validas.add(FilaValida.builder()
                        .puesto(puesto)
                        .motivo(motivo)
                        .descripcion(descripcion)
                        .importe(importe)
                        .build());
            }
        }

        if (!errores.isEmpty()) {
            throw new CargaInvalidaException("No se registró ninguna deuda: el archivo tiene " + errores.size()
                    + (errores.size() == 1 ? " error" : " errores") + ". Corríjalos y vuelva a cargarlo.", errores);
        }
        if (validas.isEmpty()) {
            throw new CargaInvalidaException("El archivo no tiene filas con deudas para registrar.", List.of());
        }
        return registrarCarga(archivo, validas);
    }

    private LoteResponse registrarCarga(MultipartFile archivo, List<FilaValida> validas) {
        Usuario usuario = usuarioActual.obtener();
        LocalDate hoy = LocalDate.now(clock);
        BigDecimal total = validas.stream().map(FilaValida::importe).reduce(Dinero.cero(), BigDecimal::add);
        String nombreArchivo = nombreDe(archivo);

        LoteCarga lote = loteCargaRepository.save(LoteCarga.builder()
                .tipo(TipoLote.CARGA)
                .nombreArchivo(nombreArchivo)
                .fechaHora(ahora())
                .totalItems(validas.size())
                .totalImporte(total)
                .usuario(usuario)
                .build());

        Map<Long, Deuda> deudasPorPuesto = new LinkedHashMap<>();
        for (FilaValida fila : validas) {
            Deuda deuda = deudasPorPuesto.get(fila.puesto().getId());
            if (deuda == null) {
                deuda = Deuda.builder().puesto(fila.puesto()).fechaEmision(hoy).lote(lote).usuario(usuario).build();
                deudasPorPuesto.put(fila.puesto().getId(), deuda);
            }
            deuda.agregarItem(ItemDeuda.builder()
                    .motivoCobro(fila.motivo())
                    .descripcion(fila.descripcion())
                    .importe(fila.importe())
                    .build());
        }
        deudaRepository.saveAll(deudasPorPuesto.values());
        return LoteResponse.builder()
                .loteId(lote.getId())
                .totalItems(lote.getTotalItems())
                .totalImporte(lote.getTotalImporte())
                .nombreArchivo(nombreArchivo)
                .build();
    }

    private void validarCriterio(MasivaRequest request) {
        switch (request.filtro()) {
            case SECTOR -> {
                if (Texto.vacioANulo(request.sector()) == null) {
                    throw new SolicitudInvalidaException("Indique el sector al que se aplicará el cargo.");
                }
            }
            case SOCIO -> {
                if (request.socioId() == null) {
                    throw new SolicitudInvalidaException("Indique el socio al que se aplicará el cargo.");
                }
            }
            case SELECCION -> {
                if (request.puestoIds() == null || request.puestoIds().isEmpty()) {
                    throw new SolicitudInvalidaException("Elija al menos un puesto.");
                }
            }
            default -> {
            }
        }
    }

    private List<Puesto> filtrarPuestos(List<Puesto> activos, MasivaRequest request) {
        return switch (request.filtro()) {
            case TODOS -> activos;
            case SECTOR -> activos.stream()
                    .filter(p -> p.getSector() != null && p.getSector().equalsIgnoreCase(request.sector().trim()))
                    .toList();
            case SOCIO -> activos.stream()
                    .filter(p -> p.getTipoPropietario() == TipoPropietario.SOCIO && p.getSocio() != null
                            && request.socioId().equals(p.getSocio().getId()))
                    .toList();
            case ASOCIACION -> activos.stream()
                    .filter(p -> p.getTipoPropietario() == TipoPropietario.ASOCIACION)
                    .toList();
            case SOLO_SOCIOS -> activos.stream()
                    .filter(p -> p.getTipoPropietario() == TipoPropietario.SOCIO)
                    .toList();
            case SELECCION -> {
                Set<Long> elegidos = new HashSet<>(request.puestoIds());
                yield activos.stream().filter(p -> elegidos.contains(p.getId())).toList();
            }
        };
    }

    private int columna(List<String> titulos, String... alias) {
        for (int i = 0; i < titulos.size(); i++) {
            for (String nombre : alias) {
                if (titulos.get(i).equals(nombre)) {
                    return i;
                }
            }
        }
        return -1;
    }

    private String celda(List<String> celdas, int indice) {
        if (indice < 0 || indice >= celdas.size() || celdas.get(indice) == null) {
            return "";
        }
        return celdas.get(indice).trim();
    }

    private BigDecimal leerImporte(String texto) {
        String limpio = texto.replaceAll("(?i)S/\\.?", "").replaceAll("\\s", "");
        limpio = limpio.contains(",") && !limpio.contains(".") ? limpio.replace(',', '.') : limpio.replace(",", "");
        if (!limpio.matches("\\d+(\\.\\d{1,2})?")) {
            return null;
        }
        BigDecimal valor = new BigDecimal(limpio);
        if (valor.signum() <= 0 || valor.compareTo(IMPORTE_MAXIMO) > 0) {
            return null;
        }
        return Dinero.escala(valor);
    }

    private String nombreDe(MultipartFile archivo) {
        String nombre = archivo.getOriginalFilename() == null ? "archivo" : archivo.getOriginalFilename();
        return nombre.length() > LONGITUD_NOMBRE_ARCHIVO ? nombre.substring(0, LONGITUD_NOMBRE_ARCHIVO) : nombre;
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
