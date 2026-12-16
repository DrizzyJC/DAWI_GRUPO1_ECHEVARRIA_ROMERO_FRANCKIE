package com.mercagestion.service.impl;

import com.mercagestion.dto.PageResponse;
import com.mercagestion.dto.SocioRequest;
import com.mercagestion.dto.SocioResponse;
import com.mercagestion.entity.Socio;
import com.mercagestion.enums.Estado;
import com.mercagestion.exception.RecursoNoEncontradoException;
import com.mercagestion.exception.ReglaNegocioException;
import com.mercagestion.mapper.SocioMapper;
import com.mercagestion.repository.ConteoPuestos;
import com.mercagestion.repository.PuestoRepository;
import com.mercagestion.repository.SocioRepository;
import com.mercagestion.service.SocioService;
import com.mercagestion.util.Paginas;
import com.mercagestion.util.Texto;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SocioServiceImpl implements SocioService {

    private final SocioRepository socioRepository;
    private final PuestoRepository puestoRepository;
    private final SocioMapper socioMapper;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<SocioResponse> buscar(String q, Estado estado, int page, int size) {
        Pageable pageable = PageRequest.of(Paginas.numero(page), Paginas.tamano(size), Sort.by("apellidos", "nombres"));
        Page<Socio> pagina = socioRepository.buscar(Texto.patronBusqueda(q), estado != null,
                estado == null ? Estado.ACTIVO : estado, pageable);
        Map<Long, Long> conteo = contarPuestos(pagina.getContent());
        List<SocioResponse> contenido = pagina.getContent().stream()
                .map(socio -> socioMapper.toResponse(socio, conteo.getOrDefault(socio.getId(), 0L)))
                .toList();
        return Paginas.de(pagina, contenido);
    }

    @Override
    @Transactional
    public SocioResponse crear(SocioRequest request) {
        String dni = request.dni().trim();
        if (socioRepository.existsByDni(dni)) {
            throw new ReglaNegocioException("Ya existe un socio con el DNI " + dni + ".");
        }
        Socio socio = Socio.builder()
                .dni(dni)
                .nombres(request.nombres().trim())
                .apellidos(request.apellidos().trim())
                .telefono(Texto.vacioANulo(request.telefono()))
                .correo(Texto.vacioANulo(request.correo()))
                .direccion(Texto.vacioANulo(request.direccion()))
                .estado(Estado.ACTIVO)
                .fechaRegistro(LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS))
                .build();
        return socioMapper.toResponse(socioRepository.save(socio), 0L);
    }

    @Override
    @Transactional
    public SocioResponse editar(Long id, SocioRequest request) {
        Socio socio = socioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El socio no existe."));
        String dni = request.dni().trim();
        if (socioRepository.existsByDniAndIdNot(dni, id)) {
            throw new ReglaNegocioException("Ya existe un socio con el DNI " + dni + ".");
        }
        socio.setDni(dni);
        socio.setNombres(request.nombres().trim());
        socio.setApellidos(request.apellidos().trim());
        socio.setTelefono(Texto.vacioANulo(request.telefono()));
        socio.setCorreo(Texto.vacioANulo(request.correo()));
        socio.setDireccion(Texto.vacioANulo(request.direccion()));
        if (request.estado() != null) {
            socio.setEstado(request.estado());
        }
        Socio guardado = socioRepository.save(socio);
        long puestos = contarPuestos(List.of(guardado)).getOrDefault(guardado.getId(), 0L);
        return socioMapper.toResponse(guardado, puestos);
    }

    private Map<Long, Long> contarPuestos(List<Socio> socios) {
        Map<Long, Long> conteo = new HashMap<>();
        if (socios.isEmpty()) {
            return conteo;
        }
        List<Long> ids = socios.stream().map(Socio::getId).toList();
        for (ConteoPuestos fila : puestoRepository.contarPorSocios(ids)) {
            conteo.put(fila.getSocioId(), fila.getTotal());
        }
        return conteo;
    }
}
