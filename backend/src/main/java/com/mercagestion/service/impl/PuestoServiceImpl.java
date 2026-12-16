package com.mercagestion.service.impl;

import com.mercagestion.dto.PageResponse;
import com.mercagestion.dto.PuestoRequest;
import com.mercagestion.dto.PuestoResponse;
import com.mercagestion.entity.Puesto;
import com.mercagestion.entity.Socio;
import com.mercagestion.enums.Estado;
import com.mercagestion.enums.TipoPropietario;
import com.mercagestion.exception.RecursoNoEncontradoException;
import com.mercagestion.exception.ReglaNegocioException;
import com.mercagestion.exception.SolicitudInvalidaException;
import com.mercagestion.mapper.PuestoMapper;
import com.mercagestion.repository.PuestoRepository;
import com.mercagestion.repository.SocioRepository;
import com.mercagestion.service.PuestoService;
import com.mercagestion.util.Paginas;
import com.mercagestion.util.Texto;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PuestoServiceImpl implements PuestoService {

    private final PuestoRepository puestoRepository;
    private final SocioRepository socioRepository;
    private final PuestoMapper puestoMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PuestoResponse> buscar(String q, Long socioId, TipoPropietario tipo, Estado estado, int page, int size) {
        Pageable pageable = PageRequest.of(Paginas.numero(page), Paginas.tamano(size), Sort.by("codigo"));
        Page<Puesto> pagina = puestoRepository.buscar(Texto.patronBusqueda(q),
                socioId == null ? 0L : socioId,
                tipo != null, tipo == null ? TipoPropietario.SOCIO : tipo,
                estado != null, estado == null ? Estado.ACTIVO : estado,
                pageable);
        List<PuestoResponse> contenido = pagina.getContent().stream().map(puestoMapper::toResponse).toList();
        return Paginas.de(pagina, contenido);
    }

    @Override
    @Transactional
    public PuestoResponse crear(PuestoRequest request) {
        Socio socio = validarDueno(request);
        String sector = request.sector().trim();
        String codigo = Texto.vacioANulo(request.codigo()) == null
                ? siguienteCodigo(sector)
                : request.codigo().trim().toUpperCase(Locale.ROOT);
        if (puestoRepository.existsByCodigo(codigo)) {
            throw new ReglaNegocioException("Ya existe un puesto con el código " + codigo + ".");
        }
        Puesto puesto = Puesto.builder()
                .codigo(codigo)
                .sector(sector)
                .rubro(Texto.vacioANulo(request.rubro()))
                .areaM2(request.areaM2())
                .estado(request.estado() == null ? Estado.ACTIVO : request.estado())
                .tipoPropietario(request.tipoPropietario())
                .socio(socio)
                .build();
        return puestoMapper.toResponse(puestoRepository.save(puesto));
    }

    @Override
    @Transactional
    public PuestoResponse editar(Long id, PuestoRequest request) {
        Puesto puesto = puestoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El puesto no existe."));
        Socio socio = validarDueno(request);
        puesto.setSector(request.sector().trim());
        puesto.setRubro(Texto.vacioANulo(request.rubro()));
        puesto.setAreaM2(request.areaM2());
        if (request.estado() != null) {
            puesto.setEstado(request.estado());
        }
        puesto.setTipoPropietario(request.tipoPropietario());
        puesto.setSocio(socio);
        return puestoMapper.toResponse(puestoRepository.save(puesto));
    }

    private Socio validarDueno(PuestoRequest request) {
        if (request.tipoPropietario() == TipoPropietario.SOCIO) {
            if (request.socioId() == null) {
                throw new SolicitudInvalidaException("Un puesto de tipo SOCIO debe indicar el socio dueño (RN-01).");
            }
            return socioRepository.findById(request.socioId())
                    .orElseThrow(() -> new SolicitudInvalidaException("El socio indicado no existe."));
        }
        if (request.socioId() != null) {
            throw new SolicitudInvalidaException("Un puesto de tipo ASOCIACION no puede tener un socio asignado (RN-01).");
        }
        return null;
    }

    private String siguienteCodigo(String sector) {
        String inicial = Texto.normalizar(sector).substring(0, 1).toUpperCase(Locale.ROOT);
        String prefijo = Character.isLetter(inicial.charAt(0)) ? inicial : "P";
        int mayor = 0;
        for (String codigo : puestoRepository.codigosConPrefijo(prefijo + "-%")) {
            try {
                mayor = Math.max(mayor, Integer.parseInt(codigo.substring(prefijo.length() + 1)));
            } catch (NumberFormatException e) {
            }
        }
        return String.format("%s-%03d", prefijo, mayor + 1);
    }
}
