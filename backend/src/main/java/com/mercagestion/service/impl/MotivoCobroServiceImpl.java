package com.mercagestion.service.impl;

import com.mercagestion.dto.MotivoCobroRequest;
import com.mercagestion.dto.MotivoCobroResponse;
import com.mercagestion.entity.MotivoCobro;
import com.mercagestion.exception.RecursoNoEncontradoException;
import com.mercagestion.exception.ReglaNegocioException;
import com.mercagestion.mapper.MotivoCobroMapper;
import com.mercagestion.repository.MotivoCobroRepository;
import com.mercagestion.service.MotivoCobroService;
import com.mercagestion.util.Texto;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MotivoCobroServiceImpl implements MotivoCobroService {

    private final MotivoCobroRepository motivoCobroRepository;
    private final MotivoCobroMapper motivoCobroMapper;

    @Override
    @Transactional(readOnly = true)
    public List<MotivoCobroResponse> listar(boolean soloActivos) {
        List<MotivoCobro> motivos = soloActivos
                ? motivoCobroRepository.findByActivoTrueOrderByNombreAsc()
                : motivoCobroRepository.findAllByOrderByNombreAsc();
        return motivos.stream().map(motivoCobroMapper::toResponse).toList();
    }

    @Override
    @Transactional
    public MotivoCobroResponse crear(MotivoCobroRequest request) {
        String nombre = request.nombre().trim();
        if (motivoCobroRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ReglaNegocioException("Ya existe un motivo llamado «" + nombre + "».");
        }
        MotivoCobro motivo = MotivoCobro.builder()
                .nombre(nombre)
                .descripcion(Texto.vacioANulo(request.descripcion()))
                .activo(true)
                .build();
        return motivoCobroMapper.toResponse(motivoCobroRepository.save(motivo));
    }

    @Override
    @Transactional
    public MotivoCobroResponse editar(Long id, MotivoCobroRequest request) {
        MotivoCobro motivo = motivoCobroRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El motivo de cobro no existe."));
        String nombre = request.nombre().trim();
        if (motivoCobroRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ReglaNegocioException("Ya existe un motivo llamado «" + nombre + "».");
        }
        motivo.setNombre(nombre);
        motivo.setDescripcion(Texto.vacioANulo(request.descripcion()));
        if (request.activo() != null) {
            motivo.setActivo(request.activo());
        }
        return motivoCobroMapper.toResponse(motivoCobroRepository.save(motivo));
    }
}
