package com.mercagestion.repository;

import com.mercagestion.entity.Socio;
import com.mercagestion.enums.Estado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SocioRepository extends JpaRepository<Socio, Long> {

    boolean existsByDni(String dni);

    boolean existsByDniAndIdNot(String dni, Long id);

    @Query("select s from Socio s "
            + "where (:filtrarEstado = false or s.estado = :estado) "
            + "and (lower(s.dni) like :patron or lower(s.nombres) like :patron or lower(s.apellidos) like :patron "
            + "or lower(concat(s.nombres, ' ', s.apellidos)) like :patron)")
    Page<Socio> buscar(@Param("patron") String patron,
                       @Param("filtrarEstado") boolean filtrarEstado,
                       @Param("estado") Estado estado,
                       Pageable pageable);
}
